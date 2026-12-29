package silong.hot;
import silong.gay.*;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;

import org.json.JSONObject;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 多引擎安全中心（原生侧）：
 * - 网站/文件两个独立开关（默认开启），由网页安全中心通过 SilongNative.setSecurity 同步；
 * - 遇到可执行文件/压缩包/脚本类下载或非 HTTPS 的可执行链接时拦截，提供三选项：
 *   「立即检测」「无视风险继续」「取消」；检测完成后再次确认「继续访问 / 取消」。
 */
public final class SilongSecurity {
    private static final String PREF = "app_prefs";
    private static final String KEY_WEB = "slx_guard_web";
    private static final String KEY_FILE = "slx_guard_file";
    private static final Pattern RISKY_EXT = Pattern.compile("\\.(apk|exe|msi|bat|cmd|com|scr|pif|vbs|vbe|js|jse|wsf|ps1|sh|jar|zip|rar|7z|tar|gz|dmg|pkg|deb|ipa)(\\?|#|$)", Pattern.CASE_INSENSITIVE);
    private static volatile boolean sDialogShowing = false;

    private SilongSecurity() {}

    public static boolean isWebEnabled(Context c) {
        try { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean(KEY_WEB, true); } catch (Throwable t) { return true; }
    }

    public static boolean isFileEnabled(Context c) {
        try { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean(KEY_FILE, true); } catch (Throwable t) { return true; }
    }

    public static void setEnabled(Context c, boolean web, boolean file) {
        try {
            c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean(KEY_WEB, web).putBoolean(KEY_FILE, file).apply();
        } catch (Throwable t) {}
    }

    /** 由网页安全中心调用：json 形如 {"web":true,"file":true} */
    public static void applyJson(Context c, String json) {
        try {
            JSONObject o = new JSONObject(json == null ? "{}" : json);
            boolean web = o.optBoolean("web", true), file = o.optBoolean("file", true);
            setEnabled(c, web, file);
        } catch (Throwable t) {}
    }

    public static String securityJson(Context c) {
        try {
            JSONObject o = new JSONObject();
            o.put("web", isWebEnabled(c));
            o.put("file", isFileEnabled(c));
            o.put("engine", "multi");
            return o.toString();
        } catch (Throwable t) { return "{\"web\":true,\"file\":true}"; }
    }

    private static boolean isRiskyUrl(String url) {
        if (url == null) return false;
        String u = url.trim().toLowerCase(Locale.ROOT);
        if (!u.startsWith("http://") && !u.startsWith("https://")) return false;
        return RISKY_EXT.matcher(u).find();
    }

    /** 挂载到 shouldOverrideUrlLoading 开头；返回 true 表示已拦截并处理。 */
    public static boolean interceptUrl(final WebView webView, final String url) {
        // 11.3.0：资源库内所有网站直接访问，不再用风险弹窗拦截跳转（安全检测仅保留在下载流程里手动使用）
        return false;
    }
    public static boolean interceptUrlLegacy(final WebView webView, final String url) {
        if (webView == null || !isRiskyUrl(url)) return false;
        final Context ctx = webView.getContext();
        if (!isWebEnabled(ctx)) return false;
        final Activity act = ctx instanceof Activity ? (Activity) ctx : null;
        if (act == null) return false;
        showRiskDialog(act, url, new Runnable() {
            @Override public void run() {
                try { webView.loadUrl(url); } catch (Throwable t) {}
            }
        });
        return true;
    }

    public static void showRiskDialog(final Activity act, final String url, final Runnable onContinue) {
        if (act == null || act.isFinishing()) { if (onContinue != null) onContinue.run(); return; }
        if (sDialogShowing) return;
        sDialogShowing = true;
        act.runOnUiThread(new Runnable() {
            @Override public void run() {
                try {
                    String shortUrl = url.length() > 96 ? url.substring(0, 96) + "…" : url;
                    new AlertDialog.Builder(act)
                        .setTitle("安全检测 · 发现风险链接")
                        .setMessage("目标地址可能下载可执行文件或压缩包：\n" + shortUrl + "\n\n可以先检测服务器返回的文件类型与大小，也可以无视风险继续或取消。")
                        .setPositiveButton("立即检测", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { sDialogShowing = false; scanThenConfirm(act, url, onContinue); }
                        })
                        .setNeutralButton("无视风险继续", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { sDialogShowing = false; if (onContinue != null) onContinue.run(); }
                        })
                        .setNegativeButton("取消", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { sDialogShowing = false; }
                        })
                        .setOnCancelListener(new DialogInterface.OnCancelListener() {
                            @Override public void onCancel(DialogInterface d) { sDialogShowing = false; }
                        })
                        .show();
                } catch (Throwable t) { sDialogShowing = false; if (onContinue != null) onContinue.run(); }
            }
        });
    }

    private static void scanThenConfirm(final Activity act, final String url, final Runnable onContinue) {
        new Thread(new Runnable() {
            @Override public void run() {
                final String report = scan(url);
                act.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (act.isFinishing()) return;
                        sDialogShowing = true;
                        new AlertDialog.Builder(act)
                            .setTitle("检测结果")
                            .setMessage(report + "\n\n是否继续访问？")
                            .setPositiveButton("继续访问", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d, int w) { sDialogShowing = false; if (onContinue != null) onContinue.run(); }
                            })
                            .setNegativeButton("取消", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d, int w) { sDialogShowing = false; }
                            })
                            .setOnCancelListener(new DialogInterface.OnCancelListener() {
                                @Override public void onCancel(DialogInterface d) { sDialogShowing = false; }
                            })
                            .show();
                    }
                });
            }
        }, "SilongSecurityScan").start();
    }

    private static String scan(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setInstanceFollowRedirects(true);
            c.setConnectTimeout(7000);
            c.setReadTimeout(7000);
            c.setRequestMethod("GET");
            c.setRequestProperty("Range", "bytes=0-2047");
            int code = c.getResponseCode();
            String ct = String.valueOf(c.getContentType());
            String cd = String.valueOf(c.getHeaderField("Content-Disposition"));
            long len = c.getContentLengthLong();
            byte[] buf = new byte[2048];
            int n = 0;
            try { java.io.InputStream in = c.getInputStream(); n = Math.max(0, in.read(buf)); in.close(); } catch (Throwable t) {}
            boolean exeMagic = n >= 2 && buf[0] == 'M' && buf[1] == 'Z';
            boolean zipMagic = n >= 2 && buf[0] == 'P' && buf[1] == 'K';
            boolean elfMagic = n >= 4 && buf[0] == 0x7f && buf[1] == 'E' && buf[2] == 'L' && buf[3] == 'F';
            boolean dexMagic = n >= 4 && buf[0] == 'd' && buf[1] == 'e' && buf[2] == 'x' && buf[3] == '\n';
            StringBuilder sb = new StringBuilder();
            sb.append("HTTP 状态：").append(code).append("\n");
            sb.append("文件类型：").append(ct).append("\n");
            if (!"null".equals(cd) && cd.length() > 0) sb.append("下载文件名：").append(cd).append("\n");
            if (len >= 0) sb.append("大小：").append(len >= 1048576 ? String.format(Locale.ROOT, "%.2f MB", len / 1048576.0) : len + " B").append("\n");
            sb.append("特征：").append(exeMagic ? "PE 可执行文件" : elfMagic ? "ELF 可执行文件" : dexMagic ? "DEX 程序" : zipMagic ? "ZIP/APK 压缩包" : "普通文件/网页");
            sb.append("\n引擎：扩展名规则 + 响应头 + 文件头魔数");
            return sb.toString();
        } catch (Throwable t) {
            return "检测失败：" + t.getClass().getSimpleName() + "（可无视风险继续或取消）";
        } finally {
            try { if (c != null) c.disconnect(); } catch (Throwable t) {}
        }
    }

    /** 初始化 WebView 安全设置与混合内容（HTTPS 页面访问局域网 HTTP 需要）。 */
    public static void attach(WebView webView, Activity act) {
        if (webView == null) return;
        try {
            WebSettings s = webView.getSettings();
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
            s.setAllowFileAccess(true);
            s.setAllowContentAccess(true);
            s.setJavaScriptEnabled(true);
        } catch (Throwable t) {}
    }
}
