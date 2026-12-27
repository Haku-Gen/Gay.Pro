package silong.gay;
public final class LocalGuard {
    private LocalGuard() {}
    public static boolean originOk(String s) { return (Boolean) HotRuntime.callStatic("LocalGuard", "originOk", s); }
    public static boolean hostOk(String s) { return (Boolean) HotRuntime.callStatic("LocalGuard", "hostOk", s); }
    public static void checkHeader(String s) { HotRuntime.callStatic("LocalGuard", "checkHeader", s); }
}
