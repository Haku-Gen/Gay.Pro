package silong.gay;
import android.webkit.WebView;
/** 内核门面：实际逻辑在可热更 DEX（silong.hot.LazyTabs）。 */
public final class LazyTabs {
    private LazyTabs() {}
    public static void load(WebView w, String url) { HotRuntime.callStatic("LazyTabs", "load", w, url); }
    public static void wake(WebView w) { HotRuntime.callStatic("LazyTabs", "wake", w); }
}
