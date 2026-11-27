package de.robv.android.xposed.callbacks;
public abstract class XC_LoadPackage extends XCallback {
    public static final class LoadPackageParam {
        public String packageName;
        public String processName;
        public ClassLoader classLoader;
    }
}
