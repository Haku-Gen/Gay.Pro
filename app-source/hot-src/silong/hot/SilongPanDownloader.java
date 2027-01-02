package silong.hot;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 网盘直链解析（移植自 GeZi-downloader 的夸克 / UC 免转存协议，AGPL-3.0 思路与接口协议，重写为 Android Java）：
 * - 粘贴夸克 / UC 分享链接（或整段分享文案）→ 读取目录 / 文件列表 → 点击文件直接多线程下载；
 * - 也支持普通 http(s) 直链直接交给巳泷下载引擎；
 * - 登录 Cookie 通过内置 WebView 登录后自动读取，不经过任何第三方服务器；
 * - 已移除 GeZi 的 StarSea 远程口令解析与 PikPak IP 探测等外部上报点。
 */
public final class SilongPanDownloader {
    private static final String PREF = "silong_pan_auth";
    private static final String KEY_QUARK = "cookie_quark";
    private static final String KEY_UC = "cookie_uc";

    private static final String UA_QUARK =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) quark-cloud-drive/3.14.2 Chrome/112.0.5615.165 " +
            "Electron/24.1.3.8 Safari/537.36 Channel/pckk_other_ch";
    private static final String UA_UC =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) uc-cloud-drive/2.5.20 Chrome/100.0.4896.160 " +
            "Electron/18.3.5.4-b478491100 Safari/537.36 Channel/ucpan_other_ch";
    private static final String UA_BROWSER =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

    private static final String API_QUARK = "https://drive-pc.quark.cn";
    private static final String API_UC = "https://pc-api.uc.cn";
    private static final String CONFIG_QUARK = "https://drive-pc.quark.cn/1/clouddrive/config?pr=ucpro&fr=pc";
    private static final String CONFIG_UC = "https://pc-api.uc.cn/1/clouddrive/config?pr=UCBrowser&fr=pc";

    private static final int TIMEOUT_CONNECT = 15000;
    private static final int TIMEOUT_READ = 30000;

    private SilongPanDownloader() {}

    static class PanException extends Exception {
        final int code;
        final int http;
        final boolean needLogin;
        PanException(String msg, int code, int http, boolean needLogin) {
            super(msg);
            this.code = code;
            this.http = http;
            this.needLogin = needLogin;
        }
    }

    static class Resp {
        int code;
        String body = "";
        Map<String, List<String>> headers = new HashMap<String, List<String>>();
    }

    static class ShareRef {
        String kind = ""; // quark / uc / direct / unsupported
        String raw = "";
        String url = "";
        String shareId = "";
        String passcode = "";
        String startFid = "0";
        String host = "";
    }

    // ------------------------------------------------------------------ JS bridge 入口

    public static String parseShare(Context c, String input, String passcode, String pdirFid) {
        try {
            ShareRef ref = parseInput(input, passcode);
            if ("direct".equals(ref.kind)) {
                JSONObject out = baseOk("direct");
                JSONArray arr = new JSONArray();
                JSONObject f = new JSONObject();
                f.put("fid", "");
                f.put("name", safeName(guessName(ref.url)));
                f.put("size", 0);
                f.put("isDir", false);
                f.put("token", "");
                f.put("direct", true);
                f.put("url", ref.url);
                arr.put(f);
                out.put("files", arr);
                out.put("shareId", "");
                out.put("pdirFid", "0");
                out.put("kind", "direct");
                return out.toString();
            }
            if (!"quark".equals(ref.kind) && !"uc".equals(ref.kind)) {
                return err("暂只支持夸克 / UC 分享链接解析；其他网盘可复制文件直链后用「直链下载」");
            }
            String cookie = cookieFor(c, ref.kind);
            String stoken = getStoken(ref, cookie);
            String parent = (pdirFid != null && !pdirFid.trim().isEmpty()) ? pdirFid.trim() : ref.startFid;
            if (parent == null || parent.isEmpty()) parent = "0";
            JSONObject listed = listShare(ref, cookiesForApi(c, ref.kind), stoken, parent);
            JSONObject out = baseOk(ref.kind);
            out.put("shareId", ref.shareId);
            out.put("pdirFid", parent);
            out.put("passcode", ref.passcode == null ? "" : ref.passcode);
            out.put("title", listed.optString("title", ""));
            out.put("files", listed.optJSONArray("files"));
            out.put("hasCookie", hasCookieForKind(c, ref.kind));
            return out.toString();
        } catch (PanException pe) {
            return errJson(pe.getMessage(), pe.needLogin);
        } catch (Throwable t) {
            return err(String.valueOf(t.getMessage() == null ? t.toString() : t.getMessage()));
        }
    }

    public static String downloadShare(Context c, String input, String passcode, String pdirFid, String fid, String token, String name) {
        try {
            ShareRef ref = parseInput(input, passcode);
            if ("direct".equals(ref.kind)) {
                return startDirect(c, ref.url, name);
            }
            if (!"quark".equals(ref.kind) && !"uc".equals(ref.kind)) {
                return err("暂只支持夸克 / UC 分享链接解析；其他网盘可复制文件直链后下载");
            }
            if (fid == null || fid.trim().isEmpty()) return err("文件 ID 为空");
            String cookie = cookieFor(c, ref.kind);
            if (!hasCookieValue(cookie, "__puus")) {
                return errJson("请先登录" + ("uc".equals(ref.kind) ? " UC " : "夸克") + "账号，再点击下载", true);
            }
            String stoken = getStoken(ref, cookie);
            String url = null;
            String lastErr = null;
            boolean refreshed = false;
            for (int attempt = 0; attempt < 2 && url == null; attempt++) {
                if (attempt > 0) {
                    String fresh = refreshPuus(c, ref.kind, cookie);
                    if (fresh != null && !fresh.equals(cookie)) {
                        cookie = fresh;
                        refreshed = true;
                        stoken = getStoken(ref, cookie);
                    }
                }
                String[] queries = downloadQueries(ref.kind);
                for (String q : queries) {
                    try {
                        JSONObject body = new JSONObject();
                        JSONArray fids = new JSONArray();
                        fids.put(fid.trim());
                        body.put("fids", fids);
                        JSONArray tokens = new JSONArray();
                        tokens.put(token == null ? "" : token);
                        body.put("fids_token", tokens);
                        body.put("pwd_id", ref.shareId);
                        body.put("stoken", stoken);
                        String api = ("uc".equals(ref.kind) ? API_UC : API_QUARK) + "/1/clouddrive/file/download?" + q;
                        Resp r = httpJson(api, "POST", body.toString(), ref, cookie);
                        JSONObject obj = parseObj(r.body);
                        checkApi(r, obj, "获取分享直链");
                        List<String> urls = parseDownloadUrls(obj);
                        if (!urls.isEmpty()) {
                            url = pickBest(urls);
                            break;
                        }
                    } catch (PanException pe) {
                        lastErr = pe.getMessage();
                        if (pe.needLogin && !refreshed) break; // 外层刷新 Cookie 再试
                        if (pe.needLogin) throw pe;
                    } catch (Throwable t) {
                        lastErr = String.valueOf(t.getMessage());
                    }
                }
            }
            if (url == null) {
                if (lastErr != null && (lastErr.contains("登录") || lastErr.toLowerCase(Locale.ROOT).contains("login"))) {
                    return errJson("登录态已失效，请重新登录夸克 / UC 账号", true);
                }
                return errJson(lastErr == null ? "获取直链失败，分享可能已失效" : lastErr, false);
            }
            if (name == null || name.trim().isEmpty()) name = guessName(url);
            JSONObject headers = new JSONObject();
            headers.put("User-Agent", "uc".equals(ref.kind) ? UA_UC : UA_QUARK);
            headers.put("Referer", "uc".equals(ref.kind) ? "https://drive.uc.cn/" : "https://pan.quark.cn/");
            headers.put("Origin", "uc".equals(ref.kind) ? "https://drive.uc.cn" : "https://pan.quark.cn");
            headers.put("Cookie", cookie == null ? "" : cookie);
            if ("uc".equals(ref.kind)) headers.put("Sec-Ch-Ua", "\"Not=A?Brand\";v=\"99\", \"Chromium\";v=\"100\", \"Google Chrome\";v=\"100\"");
            String launch = SilongDownloadEngine.startHttpWithHeaders(c, url, name, headers.toString(), 32);
            JSONObject r = new JSONObject(launch);
            if (r.optBoolean("ok", false)) {
                r.put("kind", ref.kind);
                r.put("name", name);
                r.put("shareId", ref.shareId);
                r.put("fid", fid);
            }
            return r.toString();
        } catch (PanException pe) {
            return errJson(pe.getMessage(), pe.needLogin);
        } catch (Throwable t) {
            return err(String.valueOf(t.getMessage() == null ? t.toString() : t.getMessage()));
        }
    }

    public static String directDownload(Context c, String url, String name) {
        try {
            String u = extractFirstUrl(url);
            if (u == null || (!u.startsWith("http://") && !u.startsWith("https://"))) return err("请输入 http(s) 直链");
            return startDirect(c, u, name);
        } catch (Throwable t) {
            return err(String.valueOf(t.getMessage() == null ? t.toString() : t.getMessage()));
        }
    }

    private static String startDirect(Context c, String url, String name) {
        try {
            JSONObject headers = new JSONObject();
            String low = url == null ? "" : url.toLowerCase(Locale.ROOT);
            boolean ucHost = low.contains("uc.cn") || low.contains("ucdrive");
            boolean quarkHost = low.contains("quark.cn");
            if (ucHost) {
                headers.put("User-Agent", UA_UC);
                headers.put("Referer", "https://drive.uc.cn/");
                headers.put("Origin", "https://drive.uc.cn");
                try { String ck = cookieFor(c, "uc"); if (ck != null && !ck.isEmpty()) headers.put("Cookie", ck); } catch (Throwable ignore) {}
            } else if (quarkHost) {
                headers.put("User-Agent", UA_QUARK);
                headers.put("Referer", "https://pan.quark.cn/");
                headers.put("Origin", "https://pan.quark.cn");
                try { String ck = cookieFor(c, "quark"); if (ck != null && !ck.isEmpty()) headers.put("Cookie", ck); } catch (Throwable ignore) {}
            } else {
                headers.put("User-Agent", UA_BROWSER);
            }
            String launch = SilongDownloadEngine.startHttpWithHeaders(c, url, name, headers.toString(), 0);
            return launch;
        } catch (Throwable t) {
            return err(String.valueOf(t.getMessage() == null ? t.toString() : t.getMessage()));
        }
    }

    public static String authStatus(Context c) {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("quark", hasCookieForKind(c, "quark"));
            o.put("uc", hasCookieForKind(c, "uc"));
            String q = cookieFor(c, "quark");
            String u = cookieFor(c, "uc");
            o.put("quarkHint", hasCookieValue(q, "__puus") ? "已登录" : "未登录 / 需重新登录");
            o.put("ucHint", hasCookieValue(u, "__puus") ? "已登录" : "未登录 / 需重新登录");
            return o.toString();
        } catch (Throwable t) {
            return "{\"ok\":false}";
        }
    }

    public static String logout(Context c, String kind) {
        try {
            String k = normalizeKind(kind);
            c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove(keyFor(k)).apply();
            try {
                CookieManager cm = CookieManager.getInstance();
                if ("uc".equals(k)) {
                    cm.setCookie("https://drive.uc.cn/", "__puus=; Max-Age=0; path=/");
                    cm.setCookie("https://pc-api.uc.cn/", "__puus=; Max-Age=0; path=/");
                } else {
                    cm.setCookie("https://pan.quark.cn/", "__puus=; Max-Age=0; path=/");
                    cm.setCookie("https://drive-pc.quark.cn/", "__puus=; Max-Age=0; path=/");
                }
                cm.flush();
            } catch (Throwable ignore) {}
            return "{\"ok\":true}";
        } catch (Throwable t) {
            return err(String.valueOf(t.getMessage()));
        }
    }

    // ------------------------------------------------------------------ 登录

    public static String openLogin(final Activity act, String kind) {
        final String k = normalizeKind(kind);
        if (act == null) return err("当前没有界面上下文");
        try {
            act.runOnUiThread(new Runnable() {
                @Override public void run() {
                    try {
                        final Dialog d = new Dialog(act, android.R.style.Theme_DeviceDefault_Light_NoActionBar);
                        LinearLayout root = new LinearLayout(act);
                        root.setOrientation(LinearLayout.VERTICAL);
                        root.setBackgroundColor(Color.WHITE);

                        TextView title = new TextView(act);
                        title.setText("uc".equals(k) ? "登录 UC 网盘（登录后点下方按钮）" : "登录夸克网盘（登录后点下方按钮）");
                        title.setTextColor(Color.BLACK);
                        title.setTextSize(17f);
                        title.setPadding(36, 30, 36, 18);
                        root.addView(title, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                        final WebView wv = new WebView(act);
                        WebSettings st = wv.getSettings();
                        st.setJavaScriptEnabled(true);
                        st.setDomStorageEnabled(true);
                        st.setDatabaseEnabled(true);
                        st.setSupportMultipleWindows(false);
                        st.setLoadWithOverviewMode(true);
                        st.setUseWideViewPort(true);
                        wv.setWebViewClient(new WebViewClient());
                        wv.setWebChromeClient(new WebChromeClient());
                        try {
                            CookieManager cm = CookieManager.getInstance();
                            cm.setAcceptCookie(true);
                            cm.setAcceptThirdPartyCookies(wv, true);
                        } catch (Throwable ignore) {}
                        root.addView(wv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

                        Button done = new Button(act);
                        done.setText("我已登录，读取 Cookie");
                        done.setAllCaps(false);
                        done.setOnClickListener(new View.OnClickListener() {
                            @Override public void onClick(View v) {
                                try {
                                    String live = collectLiveCookies(k);
                                    String cookie = mergeCookies(cookieFor(act, k), live);
                                    if (!hasCookieValue(cookie, "__puus")) {
                                        Toast.makeText(act, "还没检测到登录 Cookie，请先在页面完成登录", Toast.LENGTH_SHORT).show();
                                        return;
                                    }
                                    saveCookie(act, k, cookie);
                                    Toast.makeText(act, "登录态已保存", Toast.LENGTH_SHORT).show();
                                    d.dismiss();
                                } catch (Throwable t) {
                                    Toast.makeText(act, "读取 Cookie 失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            }
                        });
                        root.addView(done, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                        Button cancel = new Button(act);
                        cancel.setText("关闭");
                        cancel.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { d.dismiss(); } });
                        root.addView(cancel, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                        d.setContentView(root);
                        Window w = d.getWindow();
                        if (w != null) {
                            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                        }
                        d.show();
                        if (w != null) {
                            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                        }
                        wv.loadUrl("uc".equals(k) ? "https://drive.uc.cn/" : "https://pan.quark.cn/");
                    } catch (Throwable t) {
                        try { Toast.makeText(act, "打开登录页失败：" + t.getMessage(), Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {}
                    }
                }
            });
            return "{\"ok\":true,\"opened\":true}";
        } catch (Throwable t) {
            return err(String.valueOf(t.getMessage()));
        }
    }

    // ------------------------------------------------------------------ 分享链接解析

    private static ShareRef parseInput(String input, String passcodeArg) {
        ShareRef ref = new ShareRef();
        String raw = input == null ? "" : input.trim();
        ref.raw = raw;
        String url = extractFirstUrl(raw);
        if (url == null) {
            // 没写协议头时按域名特征补一个
            String low = raw.toLowerCase(Locale.ROOT);
            if (low.contains("pan.quark.cn/s/") || low.contains("drive.uc.cn/s/") || low.contains("fast.uc.cn/s/")) {
                int p = low.indexOf("pan.quark.cn");
                if (p < 0) p = low.indexOf("drive.uc.cn");
                if (p < 0) p = low.indexOf("fast.uc.cn");
                if (p >= 0) {
                    url = "https://" + raw.substring(p);
                    int sp = url.indexOf(' ');
                    if (sp > 0) url = url.substring(0, sp);
                }
            }
        }
        if (url == null) return ref;
        ref.url = url;
        String host = "";
        String path = "";
        try {
            URL u = new URL(url);
            host = u.getHost() == null ? "" : u.getHost().toLowerCase(Locale.ROOT);
            path = u.getPath() == null ? "" : u.getPath();
        } catch (Throwable ignore) {}
        ref.host = host;

        String hostLow = host;
        boolean quark = hostLow.contains("quark.cn");
        boolean uc = hostLow.endsWith("uc.cn") || hostLow.contains(".uc.cn");
        boolean knownNetdisk = hostLow.contains("pan.baidu.com") || hostLow.contains("aliyundrive.com") || hostLow.contains("alipan.com")
                || hostLow.contains("xunlei.com") || hostLow.contains("115.com") || hostLow.contains("139.com")
                || hostLow.contains("189.cn") || hostLow.contains("pikpak.com") || hostLow.contains("123pan.com")
                || hostLow.contains("lanzou") || hostLow.contains("lanzn.com");
        if ((quark || uc) && path.contains("/s/")) {
            ref.kind = uc ? "uc" : "quark";
            Matcher m = Pattern.compile("/s/([A-Za-z0-9_-]{4,48})").matcher(path);
            if (m.find()) ref.shareId = m.group(1);
            ref.passcode = extractPasscode(raw, passcodeArg);
            ref.startFid = extractStartFid(url, path);
            return ref;
        }
        if (knownNetdisk && (path.contains("/s/") || hostLow.contains("pan.baidu.com/s/"))) {
            ref.kind = "unsupported";
            return ref;
        }
        ref.kind = "direct";
        return ref;
    }

    private static String extractPasscode(String raw, String arg) {
        if (arg != null && !arg.trim().isEmpty()) return arg.trim();
        String text = raw == null ? "" : raw;
        try {
            Matcher m = Pattern.compile("[?&]pwd=([A-Za-z0-9]{1,12})").matcher(text);
            if (m.find()) return m.group(1);
            m = Pattern.compile("(?:提取码|提取碼|密码|密碼|访问码|口令|pwd)\\s*[=:：]?\\s*([A-Za-z0-9]{1,12})", Pattern.CASE_INSENSITIVE).matcher(text);
            if (m.find()) return m.group(1);
        } catch (Throwable ignore) {}
        return "";
    }

    private static String extractStartFid(String url, String path) {
        try {
            Matcher m = Pattern.compile("/s/[A-Za-z0-9_-]+/([0-9a-fA-F]{32})").matcher(path);
            if (m.find()) return m.group(1);
            int hash = url.indexOf("#");
            if (hash >= 0) {
                String frag = url.substring(hash);
                m = Pattern.compile("/list/share/([0-9a-fA-F]{32})").matcher(frag);
                if (m.find()) return m.group(1);
            }
        } catch (Throwable ignore) {}
        return "0";
    }

    private static String getStoken(ShareRef ref, String cookie) throws Exception {
        String base = "uc".equals(ref.kind) ? API_UC : API_QUARK;
        String pr = "uc".equals(ref.kind) ? "UCBrowser" : "ucpro";
        String api = base + "/1/clouddrive/share/sharepage/token?pr=" + pr + "&fr=pc";
        JSONObject body = new JSONObject();
        body.put("pwd_id", ref.shareId);
        body.put("passcode", ref.passcode == null ? "" : ref.passcode);
        Resp r = httpJson(api, "POST", body.toString(), ref, cookie);
        JSONObject o = parseObj(r.body);
        checkApi(r, o, "读取分享信息");
        String stoken = o.optJSONObject("data") == null ? "" : o.optJSONObject("data").optString("stoken", "");
        if (stoken == null || stoken.isEmpty()) {
            if (o.optInt("code", 0) == 41008) throw new PanException("需要提取码或提取码错误", 41008, r.code, false);
            throw new PanException("分享链接无效或提取码错误（未取到分享凭证）", 0, r.code, false);
        }
        return stoken;
    }

    private static JSONObject listShare(ShareRef ref, String cookie, String stoken, String pdirFid) throws Exception {
        boolean uc = "uc".equals(ref.kind);
        String base = uc ? API_UC : API_QUARK;
        String pr = uc ? "UCBrowser" : "ucpro";
        List<JSONObject> all = new ArrayList<JSONObject>();
        String title = "";
        String curStoken = stoken;
        for (int page = 1; page <= 5; page++) {
            Resp r;
            if (uc) {
                String api = base + "/1/clouddrive/share/sharepage/v2/detail?pr=" + pr + "&fr=pc";
                JSONObject body = new JSONObject();
                body.put("pwd_id", ref.shareId);
                body.put("stoken", curStoken);
                body.put("pdir_fid", pdirFid == null ? "0" : pdirFid);
                body.put("force", 0);
                body.put("_page", page);
                body.put("_size", 50);
                body.put("_fetch_banner", 0);
                body.put("_fetch_share", 0);
                body.put("_fetch_total", 1);
                body.put("_sort", "file_type:asc,updated_at:desc");
                body.put("ver", 2);
                body.put("fetch_share_full_path", 0);
                r = httpJson(api, "POST", body.toString(), ref, cookie);
            } else {
                String api = base + "/1/clouddrive/share/sharepage/detail?pr=" + pr + "&fr=pc"
                        + "&pwd_id=" + enc(ref.shareId)
                        + "&stoken=" + enc(curStoken)
                        + "&pdir_fid=" + enc(pdirFid == null ? "0" : pdirFid)
                        + "&force=0&_page=" + page + "&_size=50"
                        + "&_fetch_banner=0&_fetch_share=0&_fetch_total=1"
                        + "&_sort=" + enc("file_type:asc,updated_at:desc")
                        + "&ver=2&fetch_share_full_path=0";
                r = httpJson(api, "GET", null, ref, cookie);
            }
            JSONObject o = parseObj(r.body);
            checkApi(r, o, "读取分享列表");
            JSONObject data = o.optJSONObject("data");
            if (data == null) break;
            if (title.isEmpty()) title = data.optString("title", "");
            JSONObject tokenInfo = data.optJSONObject("token_info");
            if (tokenInfo != null) {
                String ns = tokenInfo.optString("stoken", "");
                if (ns != null && !ns.isEmpty()) curStoken = ns;
                if (title.isEmpty()) {
                    JSONObject ti = tokenInfo.optJSONObject("detail_info");
                    if (ti != null) title = tokenInfo.optString("title", "");
                }
            }
            JSONArray list = data.optJSONArray("list");
            JSONObject detailInfo = data.optJSONObject("detail_info");
            if (list == null && detailInfo != null) list = detailInfo.optJSONArray("list");
            if (list == null && tokenInfo != null && tokenInfo.optJSONObject("detail_info") != null) {
                list = tokenInfo.optJSONObject("detail_info").optJSONArray("list");
            }
            int added = 0;
            if (list != null) {
                for (int i = 0; i < list.length(); i++) {
                    JSONObject it = list.optJSONObject(i);
                    if (it == null) continue;
                    JSONObject n = new JSONObject();
                    String fid = it.optString("fid", "");
                    String name = it.optString("file_name", "");
                    if (name == null || name.isEmpty()) name = it.optString("name", "");
                    int ft = it.optInt("file_type", -1);
                    boolean isDir = it.optBoolean("dir", false) || ft == 0;
                    long size = it.optLong("size", 0);
                    String tok = it.optString("share_fid_token", "");
                    if (tok == null || tok.isEmpty()) tok = it.optString("fid_token", "");
                    n.put("fid", fid);
                    n.put("name", name);
                    n.put("isDir", isDir);
                    n.put("size", size);
                    n.put("token", tok == null ? "" : tok);
                    n.put("pdirFid", it.optString("pdir_fid", pdirFid));
                    all.add(n);
                    added++;
                }
            }
            if (added == 0 || list == null || list.length() < 50) break;
            long total = 0;
            JSONObject meta = o.optJSONObject("metadata");
            if (meta != null) total = meta.optLong("_total", 0);
            if (total > 0 && all.size() >= total) break;
        }
        JSONObject out = new JSONObject();
        out.put("files", new JSONArray(all));
        out.put("title", title == null ? "" : title);
        return out;
    }

    private static String[] downloadQueries(String kind) {
        if ("uc".equals(kind)) {
            return new String[] {
                    "pr=UCBrowser&fr=pc&sys=win32&ve=1.8.8&entry=ft",
                    "pr=UCBrowser&fr=pc&sys=win32&ve=1.8.8&uc_param_str=",
                    "pr=UCBrowser&fr=pc&sys=win32&ve=1.8.8&uc_param_str=&fr=android"
            };
        }
        return new String[] {
                "pr=ucpro&fr=pc&sys=win32&ve=3.14.2&entry=ft",
                "pr=ucpro&fr=pc&sys=win32&ve=3.14.2",
                "pr=ucpro&fr=pc&sys=win32&ve=3.14.2&fr=android"
        };
    }

    private static List<String> parseDownloadUrls(JSONObject root) {
        List<String> urls = new ArrayList<String>();
        Object data = root.opt("data");
        JSONArray arr = null;
        if (data instanceof JSONArray) arr = (JSONArray) data;
        else if (data instanceof JSONObject) {
            JSONObject d = (JSONObject) data;
            if (d.optJSONArray("list") != null) arr = d.optJSONArray("list");
            else if (d.optJSONArray("files") != null) arr = d.optJSONArray("files");
            else arr = new JSONArray().put(d);
        }
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject it = arr.optJSONObject(i);
                if (it == null) continue;
                String u = it.optString("download_url", "");
                if (u == null || u.isEmpty()) u = it.optString("url", "");
                if (u != null && !u.isEmpty()) urls.add(u);
            }
        }
        return urls;
    }

    private static String pickBest(List<String> urls) {
        String best = urls.get(0);
        long bestScore = -1;
        for (String u : urls) {
            if (u == null || u.isEmpty()) continue;
            String low = u.toLowerCase(Locale.ROOT);
            long score = 0;
            if (low.contains("dl-pc") || low.contains("dl.") || low.contains("download")) score += 20;
            if (low.contains("drive.quark.cn") || low.contains("drive.uc.cn")) score += 5;
            if (low.contains("localhost") || low.contains("127.0.0.1")) score -= 100;
            if (low.startsWith("https://")) score += 10;
            // 有些链接带过期时间参数，尽量选更长的有效链接
            score += Math.min(20, low.length() / 80);
            if (score > bestScore) { bestScore = score; best = u; }
        }
        return best;
    }

    // ------------------------------------------------------------------ 登录态与 Cookie

    private static String normalizeKind(String kind) {
        return kind != null && kind.toLowerCase(Locale.ROOT).contains("uc") ? "uc" : "quark";
    }

    private static String keyFor(String kind) {
        return "uc".equals(kind) ? KEY_UC : KEY_QUARK;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    private static void saveCookie(Context c, String kind, String cookie) {
        try { prefs(c).edit().putString(keyFor(normalizeKind(kind)), cookie == null ? "" : cookie).apply(); } catch (Throwable ignore) {}
    }

    private static String cookieFor(Context c, String kind) {
        String k = normalizeKind(kind);
        String saved = "";
        try { saved = prefs(c).getString(keyFor(k), ""); } catch (Throwable ignore) {}
        String live = collectLiveCookies(k);
        String merged = mergeCookies(saved, live);
        if (!merged.equals(saved)) saveCookie(c, k, merged);
        return merged;
    }

    private static boolean hasCookieForKind(Context c, String kind) {
        return hasCookieValue(cookieFor(c, kind), "__puus");
    }

    private static String collectLiveCookies(String kind) {
        String[] urls;
        if ("uc".equals(kind)) {
            urls = new String[] { "https://drive.uc.cn/", "https://pc-api.uc.cn/", "https://uc.cn/" };
        } else {
            urls = new String[] { "https://pan.quark.cn/", "https://drive-pc.quark.cn/", "https://uop.quark.cn/" };
        }
        String out = "";
        try {
            CookieManager cm = CookieManager.getInstance();
            try { cm.flush(); } catch (Throwable ignore) {}
            for (String u : urls) {
                try {
                    String c = cm.getCookie(u);
                    if (c != null && !c.isEmpty()) out = mergeCookies(out, c);
                } catch (Throwable ignore) {}
            }
        } catch (Throwable ignore) {}
        return out;
    }

    private static String mergeCookies(String a, String b) {
        LinkedHashMap<String, String> map = new LinkedHashMap<String, String>();
        addCookies(map, a);
        addCookies(map, b);
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : map.entrySet()) {
            if (e.getKey() == null || e.getKey().isEmpty()) continue;
            if (e.getValue() == null) continue;
            if (sb.length() > 0) sb.append("; ");
            sb.append(e.getKey()).append('=').append(e.getValue());
        }
        return sb.toString();
    }

    private static void addCookies(Map<String, String> map, String cookie) {
        if (cookie == null || cookie.trim().isEmpty()) return;
        for (String part : cookie.split(";")) {
            String p = part.trim();
            int eq = p.indexOf('=');
            if (eq <= 0) continue;
            String k = p.substring(0, eq).trim();
            String v = p.substring(eq + 1).trim();
            if (!k.isEmpty()) map.put(k, v);
        }
    }

    private static boolean hasCookieValue(String cookie, String key) {
        if (cookie == null || cookie.isEmpty()) return false;
        for (String part : cookie.split(";")) {
            String p = part.trim();
            int eq = p.indexOf('=');
            if (eq <= 0) continue;
            if (p.substring(0, eq).trim().equalsIgnoreCase(key)) {
                String v = p.substring(eq + 1).trim();
                return !v.isEmpty();
            }
        }
        return false;
    }

    private static String removeCookie(String cookie, String key) {
        if (cookie == null) return "";
        StringBuilder sb = new StringBuilder();
        for (String part : cookie.split(";")) {
            String p = part.trim();
            if (p.isEmpty()) continue;
            int eq = p.indexOf('=');
            if (eq > 0 && p.substring(0, eq).trim().equalsIgnoreCase(key)) continue;
            if (sb.length() > 0) sb.append("; ");
            sb.append(p);
        }
        return sb.toString();
    }

    private static String cookiesForApi(Context c, String kind) {
        return cookieFor(c, kind);
    }

    /** 去掉 __puus 再访问 config 接口，让服务端重新下发新鲜的 __puus / __pus。 */
    private static String refreshPuus(Context c, String kind, String cookie) {
        try {
            if (!hasCookieValue(cookie, "__pus")) return cookie;
            String stripped = removeCookie(cookie, "__puus");
            if (stripped.isEmpty()) return cookie;
            ShareRef ref = new ShareRef();
            ref.kind = kind;
            String api = "uc".equals(kind) ? CONFIG_UC : CONFIG_QUARK;
            Resp r = httpJson(api, "GET", null, ref, stripped);
            Map<String, String> updates = new LinkedHashMap<String, String>();
            if (r.headers != null) {
                for (Map.Entry<String, List<String>> e : r.headers.entrySet()) {
                    if (e.getKey() == null || !e.getKey().equalsIgnoreCase("Set-Cookie")) continue;
                    if (e.getValue() == null) continue;
                    for (String line : e.getValue()) {
                        if (line == null) continue;
                        Matcher m = Pattern.compile("(?:^|[,\\s])(__puus|__pus)=([^;,\\s]+)").matcher(line);
                        while (m.find()) updates.put(m.group(1), m.group(2));
                    }
                }
            }
            String fresh = updates.get("__puus");
            if (fresh == null || fresh.isEmpty()) return cookie;
            String merged = mergeCookies(stripped, "__puus=" + fresh);
            if (updates.get("__pus") != null && !updates.get("__pus").isEmpty()) {
                merged = mergeCookies(merged, "__pus=" + updates.get("__pus"));
            }
            saveCookie(c, kind, merged);
            return merged;
        } catch (Throwable t) {
            return cookie;
        }
    }

    // ------------------------------------------------------------------ HTTP 工具

    private static Resp httpJson(String url, String method, String body, ShareRef ref, String cookie) throws Exception {
        boolean uc = "uc".equals(ref.kind);
        String ua = uc ? UA_UC : UA_QUARK;
        String referer = uc ? "https://drive.uc.cn/" : "https://pan.quark.cn/";
        String origin = uc ? "https://drive.uc.cn" : "https://pan.quark.cn";
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setRequestMethod(method == null ? "GET" : method);
            c.setInstanceFollowRedirects(true);
            c.setConnectTimeout(TIMEOUT_CONNECT);
            c.setReadTimeout(TIMEOUT_READ);
            c.setRequestProperty("User-Agent", ua);
            c.setRequestProperty("Accept", "application/json, text/plain, */*");
            c.setRequestProperty("Referer", referer);
            c.setRequestProperty("Origin", origin);
            c.setRequestProperty("DNT", "1");
            c.setRequestProperty("Connection", "close");
            if (uc) c.setRequestProperty("Sec-Ch-Ua", "\"Not=A?Brand\";v=\"99\", \"Chromium\";v=\"100\", \"Google Chrome\";v=\"100\"");
            if (cookie != null && !cookie.trim().isEmpty()) c.setRequestProperty("Cookie", cookie.trim());
            if (body != null) {
                byte[] data = body.getBytes(StandardCharsets.UTF_8);
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json;charset=UTF-8");
                c.setFixedLengthStreamingMode(data.length);
                OutputStream os = c.getOutputStream();
                os.write(data);
                os.close();
            }
            Resp resp = new Resp();
            resp.code = c.getResponseCode();
            resp.headers = c.getHeaderFields();
            InputStream in = null;
            try { in = resp.code >= 400 ? c.getErrorStream() : c.getInputStream(); } catch (Throwable ignore) {}
            if (in != null) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                in.close();
                resp.body = new String(bo.toByteArray(), StandardCharsets.UTF_8);
            }
            return resp;
        } finally {
            try { if (c != null) c.disconnect(); } catch (Throwable ignore) {}
        }
    }

    private static JSONObject parseObj(String body) {
        try { return new JSONObject(body == null ? "{}" : body); } catch (Throwable t) { return new JSONObject(); }
    }

    private static void checkApi(Resp r, JSONObject o, String action) throws PanException {
        int http = r == null ? 0 : r.code;
        int status = o.optInt("status", http);
        int code = o.optInt("code", 0);
        String msg = o.optString("message", "");
        String low = msg == null ? "" : msg.toLowerCase(Locale.ROOT);
        boolean needLogin = http == 401 || http == 412 || status == 401 || status == 412
                || code == 31001 || low.contains("require login") || low.contains("login") || msg.contains("登录");
        if (needLogin) {
            throw new PanException(msg == null || msg.isEmpty() ? "需要登录" : msg, code, http, true);
        }
        if (http >= 400 || status >= 400 || code != 0) {
            if (code == 41008 || msg.contains("提取码")) throw new PanException("需要提取码或提取码错误", code, http, false);
            if (code == 41006 || msg.contains("失效") || msg.contains("不存在")) throw new PanException("分享链接不存在或已失效", code, http, false);
            throw new PanException((msg == null || msg.isEmpty() ? (action + "失败") : msg), code, http, false);
        }
    }

    private static String enc(String s) {
        try { return URLEncoder.encode(s == null ? "" : s, "UTF-8"); } catch (Throwable t) { return s == null ? "" : s; }
    }

    private static String extractFirstUrl(String raw) {
        if (raw == null) return null;
        Matcher m = Pattern.compile("https?://[^\\s，,；;\\u4e00-\\u9fff]+", Pattern.CASE_INSENSITIVE).matcher(raw);
        if (m.find()) {
            String u = m.group();
            while (u.endsWith(")") || u.endsWith("]") || u.endsWith("。") || u.endsWith("!") || u.endsWith("！")) u = u.substring(0, u.length() - 1);
            return u;
        }
        return null;
    }

    private static String guessName(String url) {
        try {
            URL u = new URL(url);
            String p = u.getPath();
            String n = p == null ? "" : p.substring(p.lastIndexOf('/') + 1);
            if (n == null || n.isEmpty()) n = "download_" + System.currentTimeMillis();
            return safeName(n);
        } catch (Throwable t) {
            return "download_" + System.currentTimeMillis();
        }
    }

    private static String safeName(String name) {
        String n = name == null ? "" : name.trim();
        n = n.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_");
        if (n.isEmpty()) n = "download_" + System.currentTimeMillis();
        if (n.length() > 140) n = n.substring(n.length() - 140);
        return n;
    }

    private static JSONObject baseOk(String kind) {
        JSONObject o = new JSONObject();
        try {
            o.put("ok", true);
            o.put("kind", kind == null ? "" : kind);
        } catch (Throwable ignore) {}
        return o;
    }

    private static String errJson(String msg, boolean needLogin) {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", false);
            o.put("error", msg == null ? "解析失败" : msg);
            o.put("needLogin", needLogin);
            return o.toString();
        } catch (Throwable t) { return "{\"ok\":false}"; }
    }

    private static String err(String msg) {
        return errJson(msg, false);
    }
}
