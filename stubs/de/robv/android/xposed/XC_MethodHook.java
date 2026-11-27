package de.robv.android.xposed;
public abstract class XC_MethodHook extends de.robv.android.xposed.callbacks.XCallback {
    public XC_MethodHook() {}
    public XC_MethodHook(int priority) {}
    protected void beforeHookedMethod(MethodHookParam param) throws Throwable {}
    protected void afterHookedMethod(MethodHookParam param) throws Throwable {}
    public static final class MethodHookParam {
        public java.lang.reflect.Member method;
        public Object thisObject;
        public Object[] args;
        public Object getResult() { return null; }
        public void setResult(Object result) {}
        public boolean hasThrowable() { return false; }
    }
    public class Unhook {}
}
