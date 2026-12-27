package silong.hot;
import silong.gay.*;

import android.webkit.WebView;
import java.util.WeakHashMap;

/** 后台标签延迟加载：隐藏标签先记下目标 URL，真正切到前台时再 loadUrl。
 *  修复：后台标签若已经有一个旧 URL（非 about:blank），wake() 也必须导航到 pending 的新 URL。 */
public final class LazyTabs {
    private static final WeakHashMap<WebView, String> PENDING = new WeakHashMap<WebView, String>();

    public static void load(WebView wv, String url) {
        if (wv == null || url == null) return;
        if (wv.getVisibility() != 0) {
            synchronized (PENDING) { PENDING.put(wv, url); }
        } else {
            synchronized (PENDING) { PENDING.remove(wv); }
            try { wv.loadUrl(url); } catch (Throwable ignore) {}
        }
    }

    public static void wake(WebView wv) {
        if (wv == null) return;
        final String pending;
        synchronized (PENDING) { pending = PENDING.remove(wv); }
        if (pending == null || pending.isEmpty()) return;
        try {
            String cur = wv.getUrl();
            if (cur != null && cur.equals(pending)) return;
            wv.loadUrl(pending);
        } catch (Throwable ignore) {}
    }
}
