package silong.hot;
import silong.gay.*;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/**
 * 10.9.2 原生下载修复（只依赖标准 Android/Java API，通过反射对接 base classes2）：
 *  1. Twitter/X 视频先走 fxtwitter / vxtwitter 快速解析（并行、3.5s 上限），不再被 9 个慢源拖满 14 秒；
 *  2. Twitter/X 图片自动把 name=small/large/... 升级为 name=orig 原图，并补全 format / mime；
 *  3. 嗅探识别没有扩展名的 pbs.twimg.com / video.twimg.com 媒体地址。
 */
public final class SilongFix {
    private SilongFix() {}

    private static final ExecutorService POOL = Executors.newFixedThreadPool(4, new ThreadFactory() {
        @Override public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "silong-twitter-fast");
            t.setDaemon(true);
            return t;
        }
    });

    // ---------------------------------------------------------------- Twitter/X 视频快速解析

    /** 返回 TwitterMediaResolver.Resolved；如果快速源失败/无视频返回 null，调用方回退原有 9 源逻辑。 */
    public static Object fastTwitterResolve(final String tweetId) {
        if (tweetId == null) return null;
        final String id = tweetId.trim();
        if (id.isEmpty() || id.length() > 25) return null;
        for (int i = 0; i < id.length(); i++) {
            char c = id.charAt(i);
            if (c < '0' || c > '9') return null;
        }
        CompletionService<Object> cs = new ExecutorCompletionService<Object>(POOL);
        List<Future<Object>> futures = new ArrayList<Future<Object>>();
        futures.add(cs.submit(new java.util.concurrent.Callable<Object>() {
            @Override public Object call() { return fromFx("https://api.fxtwitter.com/status/" + id, "fxtwitter"); }
        }));
        futures.add(cs.submit(new java.util.concurrent.Callable<Object>() {
            @Override public Object call() { return fromFx("https://api.vxtwitter.com/Twitter/status/" + id, "vxtwitter"); }
        }));
        long deadline = System.currentTimeMillis() + 3600L;
        try {
            for (int i = 0; i < 2; i++) {
                long remain = deadline - System.currentTimeMillis();
                if (remain <= 0) break;
                Future<Object> f = cs.poll(remain, TimeUnit.MILLISECONDS);
                if (f == null) break;
                try {
                    Object r = f.get();
                    if (r != null) return r;
                } catch (Throwable ignore) {}
            }
        } catch (Throwable ignore) {
        } finally {
            for (Future<Object> f : futures) {
                try { f.cancel(true); } catch (Throwable ignore) {}
            }
        }
        return null;
    }

    private static Object fromFx(String api, String sourceName) {
        HttpURLConnection conn = null;
        InputStream in = null;
        try {
            URL u = new URL(api);
            conn = (HttpURLConnection) u.openConnection();
            conn.setInstanceFollowRedirects(true);
            conn.setConnectTimeout(2200);
            conn.setReadTimeout(3200);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("User-Agent", "SilongResource/10.9.2 (Android)");
            int code = conn.getResponseCode();
            if (code != 200) return null;
            in = conn.getInputStream();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n, total = 0;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > 1536 * 1024) return null;
                bo.write(buf, 0, n);
            }
            JSONObject root = new JSONObject(new String(bo.toByteArray(), "UTF-8"));
            return buildResolved(root, sourceName);
        } catch (Throwable ignore) {
            return null;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignore) {}
            try { if (conn != null) conn.disconnect(); } catch (Throwable ignore) {}
        }
    }

    private static Object buildResolved(JSONObject root, String sourceName) {
        try {
            if (root == null) return null;
            JSONObject tweet = root.optJSONObject("tweet");
            if (tweet == null) tweet = root;
            List<String> mp4s = new ArrayList<String>();
            List<String> hls = new ArrayList<String>();
            List<String> posters = new ArrayList<String>();
            // fxtwitter 的 media.videos / vxtwitter 的 mediaURLs / media_extended 都递归收集
            JSONObject media = tweet.optJSONObject("media");
            if (media != null) {
                collectMedia(media, mp4s, hls, posters);
                JSONObject all = media.optJSONObject("all");
                if (all == null) collectMedia(media, mp4s, hls, posters);
            }
            JSONArray mediaUrls = tweet.optJSONArray("mediaURLs");
            if (mediaUrls != null) {
                for (int i = 0; i < mediaUrls.length(); i++) {
                    String v = mediaUrls.optString(i, "");
                    classifyUrl(v, mp4s, hls);
                }
            }
            JSONArray ext = tweet.optJSONArray("media_extended");
            if (ext != null) {
                for (int i = 0; i < ext.length(); i++) {
                    JSONObject o = ext.optJSONObject(i);
                    if (o != null) collectMedia(o, mp4s, hls, posters);
                }
            }
            // 兼容 tweet.media.all（有的版本是数组）
            if (media != null) {
                JSONArray allArr = media.optJSONArray("all");
                if (allArr != null) collectMedia(allArr, mp4s, hls, posters);
            }
            if (mp4s.isEmpty() && hls.isEmpty()) return null;
            String poster = posters.isEmpty() ? "" : posters.get(0);
            String title = tweet.optString("text", "");
            title = title == null ? "" : title.replace('\n', ' ').replace('\r', ' ').trim();
            if (title.length() > 120) title = title.substring(0, 120) + "…";

            Class<?> cls = Class.forName("silong.gay.TwitterMediaResolver$Resolved");
            Constructor<?> ctor = cls.getDeclaredConstructor();
            ctor.setAccessible(true);
            Object obj = ctor.newInstance();
            Field fMp4 = cls.getDeclaredField("mp4s");
            Field fHls = cls.getDeclaredField("hls");
            fMp4.setAccessible(true); fHls.setAccessible(true);
            Object mObj = fMp4.get(obj);
            Object hObj = fHls.get(obj);
            if (mObj instanceof List) {
                @SuppressWarnings("unchecked") List<String> m = (List<String>) mObj;
                for (String s : mp4s) if (!m.contains(s)) m.add(s);
            }
            if (hObj instanceof List && hls.size() > 0 && (mObj instanceof List && ((List<?>) mObj).isEmpty())) {
                @SuppressWarnings("unchecked") List<String> h = (List<String>) hObj;
                for (String s : hls) if (!h.contains(s)) h.add(s);
            }
            try { Field f = cls.getDeclaredField("poster"); f.setAccessible(true); f.set(obj, poster); } catch (Throwable ignore) {}
            try { Field f = cls.getDeclaredField("title"); f.setAccessible(true); f.set(obj, title); } catch (Throwable ignore) {}
            try { Field f = cls.getDeclaredField("sourceSummary"); f.setAccessible(true); f.set(obj, sourceName); } catch (Throwable ignore) {}
            Method isEmpty = cls.getMethod("isEmpty");
            Object empty = isEmpty.invoke(obj);
            if (Boolean.TRUE.equals(empty)) return null;
            return obj;
        } catch (Throwable ignore) {
            return null;
        }
    }

    private static void collectMedia(Object node, List<String> mp4s, List<String> hls, List<String> posters) {
        if (node == null) return;
        if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            java.util.Iterator<String> it = o.keys();
            while (it.hasNext()) {
                String k = it.next();
                String kl = k == null ? "" : k.toLowerCase(Locale.US);
                Object v = o.opt(k);
                if (v instanceof String) {
                    String s = (String) v;
                    if (kl.contains("thumb") || kl.contains("poster")) {
                        if (s.startsWith("http") && posters.size() < 4) posters.add(s);
                    } else if (kl.equals("url") || kl.equals("src") || kl.contains("video") || kl.contains("media") || kl.equals("variants")) {
                        classifyUrl(s, mp4s, hls);
                    } else {
                        classifyUrl(s, mp4s, hls);
                    }
                } else if (v instanceof JSONObject || v instanceof JSONArray) {
                    collectMedia(v, mp4s, hls, posters);
                }
            }
        } else if (node instanceof JSONArray) {
            JSONArray a = (JSONArray) node;
            for (int i = 0; i < a.length(); i++) {
                Object v = a.opt(i);
                if (v instanceof String) classifyUrl((String) v, mp4s, hls);
                else if (v != null) collectMedia(v, mp4s, hls, posters);
            }
        }
    }

    private static void classifyUrl(String s, List<String> mp4s, List<String> hls) {
        if (s == null) return;
        String v = s.trim();
        if (!v.startsWith("http")) return;
        String low = v.toLowerCase(Locale.US);
        if (low.contains("init.mp4") || low.contains(".m4s") || low.contains(".vtt") || low.contains(".jpg") || low.contains(".jpeg") || low.contains(".png") || low.contains(".webp")) return;
        boolean twVideo = low.contains("video.twimg.com/");
        boolean m3u8 = low.contains(".m3u8") || (twVideo && low.contains("/pl/"));
        boolean mp4 = low.contains(".mp4") || (twVideo && !m3u8);
        if (m3u8) {
            if (!hls.contains(v)) hls.add(v);
        } else if (mp4) {
            if (!mp4s.contains(v)) mp4s.add(v);
        }
    }

    // ---------------------------------------------------------------- Twitter/X 图片原图升级 + 媒体识别

    private static String hostOf(String url) {
        try {
            URL u = new URL(url);
            String h = u.getHost();
            return h == null ? "" : h.toLowerCase(Locale.US);
        } catch (Throwable ignore) {
            try { return URI.create(url).getHost(); } catch (Throwable t) { return ""; }
        }
    }

    private static String pathOf(String url) {
        try {
            String p = new URL(url).getPath();
            return p == null ? "" : p.toLowerCase(Locale.US);
        } catch (Throwable ignore) {
            return url.toLowerCase(Locale.US);
        }
    }

    public static boolean isTwitterImageUrl(String url) {
        if (url == null) return false;
        String h = hostOf(url);
        if (!h.equals("pbs.twimg.com") && !h.endsWith(".pbs.twimg.com")) return false;
        String p = pathOf(url);
        return p.contains("/media/") || p.contains("/ext_tw_video_thumb/") || p.contains("/amplify_video_thumb/");
    }

    /** 把 pbs.twimg.com 的缩略图/大图参数改为 name=orig 并补全 format。 */
    public static String upgradeTwitterImageUrl(String url) {
        if (url == null || url.isEmpty()) return url;
        if (!isTwitterImageUrl(url)) return url;
        try {
            int hash = url.indexOf('#');
            String u = hash >= 0 ? url.substring(0, hash) : url;
            int q = u.indexOf('?');
            String path = q >= 0 ? u.substring(0, q) : u;
            String query = q >= 0 ? u.substring(q + 1) : "";
            StringBuilder nb = new StringBuilder();
            boolean hasFormat = false;
            final String[] exts = {".jpg", ".jpeg", ".png", ".webp", ".gif"};
            String plow = path.toLowerCase(Locale.US);
            boolean pathHasExt = false;
            for (String e : exts) if (plow.endsWith(e)) { pathHasExt = true; break; }
            if (pathHasExt && query.isEmpty()) return url;
            if (!query.isEmpty()) {
                for (String part : query.split("&")) {
                    if (part.isEmpty()) continue;
                    int eq = part.indexOf('=');
                    String k = (eq >= 0 ? part.substring(0, eq) : part).toLowerCase(Locale.US);
                    if (k.equals("name")) continue;
                    if (k.equals("format")) hasFormat = true;
                    if (nb.length() > 0) nb.append('&');
                    nb.append(part);
                }
            }
            if (nb.length() > 0) nb.append('&');
            nb.append("name=orig");
            if (!pathHasExt && !hasFormat) nb.append("&format=jpg");
            return path + "?" + nb.toString();
        } catch (Throwable ignore) {
            return url;
        }
    }

    private static String mimeForTwitterImage(String url) {
        String low = url == null ? "" : url.toLowerCase(Locale.US);
        if (low.contains("format=png") || low.endsWith(".png")) return "image/png";
        if (low.contains("format=webp") || low.endsWith(".webp")) return "image/webp";
        if (low.contains("format=gif") || low.endsWith(".gif")) return "image/gif";
        return "image/jpeg";
    }

    /** 下载保存前的最后一道修正：把 MediaItem 的 Twitter 图片地址升级为原图，并修正 type/mime。 */
    public static void prepareMediaItem(Object item) {
        if (item == null) return;
        try {
            Class<?> cls = item.getClass();
            Field fUrl = findField(cls, "url");
            Field fType = findField(cls, "type");
            Field fMime = findField(cls, "mime");
            Field fPoster = findField(cls, "poster");
            Field fName = findField(cls, "name");
            Field fSource = findField(cls, "source");
            String url = fUrl == null ? null : String.valueOf(fUrl.get(item));
            if (url == null || "null".equals(url)) return;
            String up = upgradeTwitterImageUrl(url);
            if (!up.equals(url) && fUrl != null) fUrl.set(item, up);
            if (fPoster != null) {
                Object p = fPoster.get(item);
                if (p instanceof String) {
                    String pu = upgradeTwitterImageUrl((String) p);
                    if (!pu.equals(p)) fPoster.set(item, pu);
                }
            }
            if (isTwitterImageUrl(up)) {
                if (fType != null) {
                    Object t = fType.get(item);
                    if (t == null || !(String.valueOf(t).toLowerCase(Locale.US).contains("video"))) fType.set(item, "image");
                }
                if (fMime != null) {
                    Object m = fMime.get(item);
                    if (m == null || String.valueOf(m).trim().isEmpty() || String.valueOf(m).startsWith("application/octet-stream")) fMime.set(item, mimeForTwitterImage(up));
                }
                if (fSource != null) {
                    Object s = fSource.get(item);
                    if (s == null || String.valueOf(s).trim().isEmpty()) fSource.set(item, "twitter_image");
                }
                if (fName != null) {
                    Object n = fName.get(item);
                    if (n instanceof String && ((String) n).trim().isEmpty()) {
                        String file = "twitter_" + (pathOf(up).replace('/', '_')) + (up.contains("format=png") ? ".png" : up.contains("format=webp") ? ".webp" : ".jpg");
                        fName.set(item, file);
                    }
                }
            } else if (hostOf(up).endsWith("video.twimg.com")) {
                if (fType != null) {
                    Object t = fType.get(item);
                    if (t == null || String.valueOf(t).trim().isEmpty()) fType.set(item, "video");
                }
                if (fMime != null) {
                    Object m = fMime.get(item);
                    if (m == null || String.valueOf(m).trim().isEmpty()) fMime.set(item, "video/mp4");
                }
            }
        } catch (Throwable ignore) {}
    }


    /** 旧原生设置弹窗 / 安装返回等入口统一改用实时下载管理器。 */
    public static void showDownloadManager(Context c) {
        try {
            if (c instanceof android.app.Activity) SilongDownloadManagerDialog.show((android.app.Activity) c);
        } catch (Throwable ignore) {}
    }

    /** 捕获资源（主页面资源嗅探）下载同样改走新引擎，避免旧 DownloadManager/自定义下载慢或报错。 */
    public static boolean startCapturedDownload(Context c, Object res) {
        if (c == null || res == null) return false;
        try {
            Field fUrl = findField(res.getClass(), "url");
            if (fUrl == null) return false;
            Object v = fUrl.get(res);
            String url = v == null ? "" : String.valueOf(v).trim();
            if (!url.toLowerCase(Locale.US).startsWith("http://") && !url.toLowerCase(Locale.US).startsWith("https://")) return false;
            return startMediaDownload(c, res, "", "", "", "");
        } catch (Throwable t) { return false; }
    }

    /** 10.9.x：嗅探/保存统一改走新的多线程下载引擎（进度回写下载管理、分片重试、自定义请求头）。 */
    public static boolean startMediaDownload(final Context c, Object item, String referer, String cookie, String fileName, String mimeType) {
        if (c == null || item == null) return false;
        try {
            Class<?> cls = item.getClass();
            Field fUrl = findField(cls, "url");
            Field fName = findField(cls, "name");
            Field fRef = findField(cls, "referer");
            Field fType = findField(cls, "type");
            String url = fUrl == null ? "" : String.valueOf(fUrl.get(item));
            if (url == null) url = "";
            url = url.trim();
            if (!url.toLowerCase(Locale.US).startsWith("http://") && !url.toLowerCase(Locale.US).startsWith("https://")) return false;
            String name = fileName == null ? "" : fileName.trim();
            if (name.isEmpty() && fName != null) name = String.valueOf(fName.get(item));
            if (name == null || "null".equals(name)) name = "";
            String ref = fRef == null ? "" : String.valueOf(fRef.get(item));
            if (ref == null || "null".equals(ref) || ref.trim().isEmpty()) ref = referer == null ? "" : referer;
            JSONObject headers = new JSONObject();
            if (ref != null && ref.startsWith("http")) headers.put("Referer", ref);
            if (cookie != null && !cookie.trim().isEmpty()) headers.put("Cookie", cookie.trim());
            String launch = SilongDownloadEngine.startHttpWithHeaders(c, url, name, headers.toString());
            JSONObject r = new JSONObject(launch);
            final boolean ok = r.optBoolean("ok", false);
            if (ok) {
                final String showName = name.isEmpty() ? "文件" : name;
                new Handler(Looper.getMainLooper()).post(new Runnable() { @Override public void run() {
                    try { Toast.makeText(c, "已开始下载：" + showName + "（可在下载管理查看）", Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {}
                }});
            }
            return ok;
        } catch (Throwable t) {
            return false;
        }
    }

    private static Field findField(Class<?> cls, String name) {
        try { Field f = cls.getField(name); f.setAccessible(true); return f; } catch (Throwable ignore) {}
        try { Field f = cls.getDeclaredField(name); f.setAccessible(true); return f; } catch (Throwable ignore) { return null; }
    }

    /** 让 MediaDownloadHelper.isMediaLikeUrl 识别没有扩展名的 X 媒体链接。 */
    public static boolean isMediaUrlExtra(String url) {
        if (url == null) return false;
        try {
            String u = url.trim();
            if (!u.startsWith("http")) return false;
            String h = hostOf(u);
            if (h.equals("pbs.twimg.com") || h.endsWith(".pbs.twimg.com")) return isTwitterImageUrl(u);
            if (h.equals("video.twimg.com") || h.endsWith(".video.twimg.com")) {
                String p = pathOf(u);
                return !p.isEmpty() && !p.endsWith(".jpg") && !p.endsWith(".webp");
            }
            return false;
        } catch (Throwable ignore) { return false; }
    }
}
