package silong.gay;
import android.app.Activity;
public final class SilongDawnUi {
    private SilongDawnUi() {}
    public static void showLoading(Activity a) { HotRuntime.callStatic("SilongDawnUi", "showLoading", a); }
    public static void hideLoading(Activity a) { HotRuntime.callStatic("SilongDawnUi", "hideLoading", a); }
    public static void updateLoading(Activity a, int percent) { HotRuntime.callStatic("SilongDawnUi", "updateLoading", a, percent); }
    public static boolean openBestBrowser(Activity a, String url) { return (Boolean) HotRuntime.callStatic("SilongDawnUi", "openBestBrowser", a, url); }
}
