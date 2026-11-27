package de.robv.android.xposed;
public final class XposedBridge {
    public static void log(String text) {}
    public static void deoptimizeMethod(java.lang.reflect.Member m) {}
    public static Object invokeOriginalMethod(java.lang.reflect.Member m, Object thisObject, Object[] args) { return null; }
    public static XC_MethodHook.Unhook hookMethod(java.lang.reflect.Member m, XC_MethodHook cb) { return null; }
    public static java.util.Set<XC_MethodHook.Unhook> hookAllMethods(Class<?> c, String name, XC_MethodHook cb) { return null; }
}
