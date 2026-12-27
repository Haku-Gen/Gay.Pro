package silong.gay;
public final class SilongFix {
    private SilongFix() {}
    public static String upgradeTwitterImageUrl(String u) { return (String) HotRuntime.callStatic("SilongFix", "upgradeTwitterImageUrl", u); }
    public static Object fastTwitterResolve(String id) { return HotRuntime.callStatic("SilongFix", "fastTwitterResolve", id); }
    public static boolean isMediaUrlExtra(String u) { return (Boolean) HotRuntime.callStatic("SilongFix", "isMediaUrlExtra", u); }
    public static void prepareMediaItem(Object item) { HotRuntime.callStatic("SilongFix", "prepareMediaItem", item); }
}
