package silong.gay;
public final class SilongFix {
    private SilongFix() {}
    public static String upgradeTwitterImageUrl(String u) { return (String) HotRuntime.callStatic("SilongFix", "upgradeTwitterImageUrl", u); }
    public static Object fastTwitterResolve(String id) { return HotRuntime.callStatic("SilongFix", "fastTwitterResolve", id); }
    public static boolean isMediaUrlExtra(String u) { return (Boolean) HotRuntime.callStatic("SilongFix", "isMediaUrlExtra", u); }
    public static void prepareMediaItem(Object item) { HotRuntime.callStatic("SilongFix", "prepareMediaItem", item); }
    public static void showDownloadManager(android.content.Context c) { HotRuntime.callStatic("SilongFix", "showDownloadManager", c); }
    public static boolean startCapturedDownload(android.content.Context c, Object res) {
        return ((Boolean) HotRuntime.callStatic("SilongFix", "startCapturedDownload", c, res)).booleanValue();
    }
    public static boolean startMediaDownload(android.content.Context c, Object item, String referer, String cookie, String fileName, String mimeType) {
        return ((Boolean) HotRuntime.callStatic("SilongFix", "startMediaDownload", c, item, referer, cookie, fileName, mimeType)).booleanValue();
    }
}
