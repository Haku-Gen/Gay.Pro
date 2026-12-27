package silong.gay;
import android.app.Activity;
import android.webkit.WebView;
public final class SilongSecurity {
    private SilongSecurity() {}
    public static void attach(WebView w, Activity a) { HotRuntime.callStatic("SilongSecurity", "attach", w, a); }
    public static boolean interceptUrl(WebView w, String url) { return (Boolean) HotRuntime.callStatic("SilongSecurity", "interceptUrl", w, url); }
}
