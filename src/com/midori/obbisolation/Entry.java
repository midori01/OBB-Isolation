package com.midori.obbisolation;

import android.content.Context;
import android.content.pm.PackageManager;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/** Author: Midori. Runs exclusively in system_server. */
public final class Entry implements IXposedHookLoadPackage {
    private static final String TAG = "OBB Isolation: ";
    private static final AtomicBoolean loggedFailure = new AtomicBoolean();
    private static final AtomicBoolean loggedRestriction = new AtomicBoolean();

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam app) {
        if (!"android".equals(app.packageName) || !"android".equals(app.processName)) return;
        try {
            Class<?> storage = Class.forName("com.android.server.StorageManagerService",
                    false, app.classLoader);
            Class<?> modes = Class.forName("android.os.storage.StorageManager", false, app.classLoader);
            int installer = readMode(modes, "MOUNT_MODE_EXTERNAL_INSTALLER");
            int ordinary = readMode(modes, "MOUNT_MODE_EXTERNAL_DEFAULT");
            if (installer == ordinary) throw new IllegalStateException("Invalid mount modes");
            Field contextField = storage.getDeclaredField("mContext");
            contextField.setAccessible(true);
            Method resolve = storage.getDeclaredMethod("getMountModeInternal", int.class, String.class);
            if (resolve.getReturnType() != int.class) throw new NoSuchMethodException("Return type changed");
            resolve.setAccessible(true);

            // Calls through the local service must reach the hook even on optimized ROMs.
            Class<?> local = Class.forName(
                    "com.android.server.StorageManagerService$StorageManagerInternalImpl",
                    false, app.classLoader);
            Method caller = local.getDeclaredMethod("getExternalStorageMountMode", int.class, String.class);
            XposedBridge.deoptimizeMethod(caller);

            XposedBridge.hookMethod(resolve, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam call) {
                    if (call.hasThrowable() || !(call.getResult() instanceof Integer)
                            || call.args.length != 2 || !(call.args[0] instanceof Integer)) return;
                    int uid = (Integer) call.args[0];
                    int original = (Integer) call.getResult();
                    if (!MountPolicy.shouldRestrict(original, installer, uid, false)) return;
                    try {
                        Context context = (Context) contextField.get(call.thisObject);
                        // Preserve real INSTALL_PACKAGES holders, not apps that merely request installs.
                        boolean privileged = context.checkPermission(
                                "android.permission.INSTALL_PACKAGES", -1, uid)
                                == PackageManager.PERMISSION_GRANTED;
                        if (!MountPolicy.shouldRestrict(original, installer, uid, privileged)) return;
                        call.setResult(ordinary);
                        if (loggedRestriction.compareAndSet(false, true)) {
                            XposedBridge.log(TAG + "restricted installer storage; uid=" + uid
                                    + "; APK installation permission unchanged");
                        }
                    } catch (Throwable failure) {
                        // Do not destabilize system_server or replace existing errors on unsupported ROMs.
                        logFailure(failure);
                    }
                }
            });
            XposedBridge.log(TAG + "enabled by Midori; ordinary installer storage "
                    + installer + " -> " + ordinary + "; privileged installers exempt");
        } catch (Throwable failure) {
            logFailure(failure);
        }
    }

    private static int readMode(Class<?> owner, String name) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field.getInt(null);
    }

    private static void logFailure(Throwable failure) {
        if (loggedFailure.compareAndSet(false, true)) {
            XposedBridge.log(TAG + "hook unavailable; keeping original behavior: " + failure);
        }
    }
}
