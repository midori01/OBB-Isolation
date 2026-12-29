package com.midori.obbisolation;

import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Log;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import io.github.libxposed.api.XposedModule;

/** Author: Midori. Runs exclusively in system_server with a fixed scope. */
public final class Entry extends XposedModule {
    private static final String TAG = "OBB Isolation";
    private final AtomicBoolean loggedFailure = new AtomicBoolean();
    private final AtomicBoolean loggedRestriction = new AtomicBoolean();

    @Override
    public void onSystemServerStarting(SystemServerStartingParam app) {
        try {
            ClassLoader loader = app.getClassLoader();
            Class<?> storage = Class.forName("com.android.server.StorageManagerService", false, loader);
            Class<?> modes = Class.forName("android.os.storage.StorageManager", false, loader);
            int installer = readMode(modes, "MOUNT_MODE_EXTERNAL_INSTALLER");
            int ordinary = readMode(modes, "MOUNT_MODE_EXTERNAL_DEFAULT");
            if (installer == ordinary) throw new IllegalStateException("Invalid mount modes");
            Field contextField = storage.getDeclaredField("mContext");
            contextField.setAccessible(true);
            Class<?> local = Class.forName(
                    "com.android.server.StorageManagerService$StorageManagerInternalImpl", false, loader);
            Method caller = local.getDeclaredMethod("getExternalStorageMountMode", int.class, String.class);
            Method internal = findMethod(storage, "getMountModeInternal", int.class, String.class);
            // One UI merges getMountModeInternal into its caller, so hook the caller there.
            Method resolve = internal != null ? internal : caller;
            Field outerField = internal != null ? null : local.getDeclaredField("this$0");
            if (outerField != null) outerField.setAccessible(true);
            if (resolve.getReturnType() != int.class) throw new NoSuchMethodException("Return type changed");
            resolve.setAccessible(true);

            // Calls through the local service must reach the hook even on optimized ROMs.
            deoptimize(caller);

            hook(resolve).intercept(chain -> {
                // Preserve the original exception, if any, before applying the storage-only policy.
                Object result = chain.proceed();
                List<Object> args = chain.getArgs();
                if (!(result instanceof Integer) || args.size() != 2
                        || !(args.get(0) instanceof Integer)) return result;
                int uid = (Integer) args.get(0);
                int original = (Integer) result;
                if (!MountPolicy.shouldRestrict(original, installer, uid, false)) return result;
                try {
                    Object service = chain.getThisObject();
                    if (outerField != null) service = outerField.get(service);
                    Context context = (Context) contextField.get(service);
                    // Preserve real INSTALL_PACKAGES holders, not apps that merely request installs.
                    boolean privileged = context.checkPermission(
                            "android.permission.INSTALL_PACKAGES", -1, uid)
                            == PackageManager.PERMISSION_GRANTED;
                    if (!MountPolicy.shouldRestrict(original, installer, uid, privileged)) return result;
                    if (loggedRestriction.compareAndSet(false, true)) {
                        log(Log.INFO, TAG, "restricted installer storage; uid=" + uid
                                + "; APK installation permission unchanged");
                    }
                    return ordinary;
                } catch (Throwable failure) {
                    // Do not destabilize system_server on unsupported ROMs.
                    logFailure(failure);
                    return result;
                }
            });
            log(Log.INFO, TAG, "enabled by Midori; ordinary installer storage "
                    + installer + " -> " + ordinary + "; privileged installers exempt");
        } catch (Throwable failure) {
            logFailure(failure);
        }
    }

    private static Method findMethod(Class<?> owner, String name, Class<?>... types) {
        try {
            return owner.getDeclaredMethod(name, types);
        } catch (NoSuchMethodException missing) {
            return null;
        }
    }

    private static int readMode(Class<?> owner, String name) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field.getInt(null);
    }

    private void logFailure(Throwable failure) {
        if (loggedFailure.compareAndSet(false, true)) {
            log(Log.ERROR, TAG, "hook unavailable; keeping original behavior", failure);
        }
    }
}
