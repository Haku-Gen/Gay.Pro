package silong.hot.sr;

import android.content.Context;
import android.util.Base64;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** 超分任务管理：上传、URL 下载、队列、进度、取消、结果导出。 */
public final class SrJobs {
    public static final class Job {
        public String id, type, state = "queued", phase = "排队中", message = "等待开始";
        public int progress = 0;
        public long createdAt = System.currentTimeMillis(), startedAt, finishedAt;
        public String outputPath, outputName, mime, error = "";
        public JSONObject result;
        public volatile boolean cancelled;
        public volatile boolean paused;
        public Future<?> future;
        final Object lock = new Object();
    }

    private static final class Upload {
        String id, name, path;
        long expectSize, received;
        FileOutputStream out;
        boolean ended;
    }

    private static final Map<String, Job> JOBS = new ConcurrentHashMap<String, Job>();
    private static final Map<String, Upload> UPLOADS = new ConcurrentHashMap<String, Upload>();
    private static final ExecutorService INFER = Executors.newSingleThreadExecutor();
    private static final ExecutorService AUX = Executors.newFixedThreadPool(2);
    private static final int MAX_BASE64_RESULT = 20 * 1024 * 1024;

    private SrJobs() {}

    public static String modelsJson(Context ctx) { return SrModels.describe(ctx); }

    private static JSONObject ok() {
        try { return new JSONObject("{'ok':true}".replace('\'', '"')); } catch (Throwable t) { return new JSONObject(); }
    }
    private static String err(String msg) {
        try { JSONObject o = new JSONObject(); o.put("ok", false); o.put("error", msg == null ? "未知错误" : msg); return o.toString(); }
        catch (Throwable t) { return "{\"ok\":false,\"error\":\"未知错误\"}"; }
    }

    private static String safeName(String name, String def) {
        String s = name == null ? "" : name;
        int slash = Math.max(s.lastIndexOf('/'), s.lastIndexOf('\\'));
        if (slash >= 0) s = s.substring(slash + 1);
        s = s.replaceAll("[\\\\/:*?\"<>|\\r\\n\\x00-\\x1f]", "_").trim();
        if (s.isEmpty() || s.length() > 96) s = def;
        return s;
    }

    private static boolean isVideoName(String name) {
        String s = name == null ? "" : name.toLowerCase(java.util.Locale.US);
        return s.endsWith(".mp4") || s.endsWith(".mov") || s.endsWith(".mkv") || s.endsWith(".webm")
                || s.endsWith(".m4v") || s.endsWith(".3gp") || s.endsWith(".avi") || s.endsWith(".ts");
    }

    private static String mimeFor(String name) {
        String s = name == null ? "" : name.toLowerCase(java.util.Locale.US);
        if (s.endsWith(".png")) return "image/png";
        if (s.endsWith(".jpg") || s.endsWith(".jpeg")) return "image/jpeg";
        if (s.endsWith(".webp")) return "image/webp";
        return "video/mp4";
    }

    public static String downloadModel(Context ctx, String key) {
        try {
            SrModels.Model m = SrModels.find(key);
            if (m == null) return err("未知模型：" + key);
            final Job job = new Job();
            job.id = "m" + UUID.randomUUID().toString().substring(0, 8);
            job.type = "model";
            job.phase = "下载模型";
            job.message = m.label + " 准备下载…";
            JOBS.put(job.id, job);
            final Context app = ctx.getApplicationContext();
            job.future = AUX.submit(new Runnable() {
                @Override public void run() {
                    job.startedAt = System.currentTimeMillis();
                    job.state = "running";
                    try {
                        SrModelStore.ensureFiles(app, m.files(), new SrModelStore.Listener() {
                            @Override public void onProgress(int percent, String text) {
                                job.progress = Math.max(0, Math.min(100, percent));
                                job.message = text;
                                job.phase = "下载模型";
                            }
                        });
                        JSONObject r = new JSONObject();
                        r.put("key", m.key); r.put("label", m.label);
                        r.put("models", new JSONObject(SrModels.describe(app)).optJSONArray("models"));
                        job.result = r;
                        job.progress = 100; job.state = "done"; job.phase = "完成"; job.message = m.label + " 已下载并校验";
                        job.finishedAt = System.currentTimeMillis();
                    } catch (Throwable t) {
                        job.state = "error"; job.error = t.getMessage() == null ? t.toString() : t.getMessage();
                        job.message = "下载失败：" + job.error; job.finishedAt = System.currentTimeMillis();
                    }
                }
            });
            JSONObject r = ok(); r.put("id", job.id); r.put("jobId", job.id); return r.toString();
        } catch (Throwable t) { return err(t.getMessage()); }
    }

    public static String uploadBegin(Context ctx, String name, long size) {
        try {
            String id = "u" + UUID.randomUUID().toString().substring(0, 10);
            Upload u = new Upload();
            u.id = id; u.name = safeName(name, "input.bin"); u.expectSize = size;
            File d = new File(ctx.getCacheDir(), "sr_upload/" + id);
            if (!d.isDirectory()) d.mkdirs();
            u.path = new File(d, u.name).getAbsolutePath();
            u.out = new FileOutputStream(u.path, false);
            UPLOADS.put(id, u);
            JSONObject r = ok(); r.put("id", id); r.put("uploadId", id); r.put("path", u.path); return r.toString();
        } catch (Throwable t) { return err(t.getMessage()); }
    }

    public static String uploadChunk(String id, String base64) {
        try {
            Upload u = UPLOADS.get(id);
            if (u == null || u.ended) return err("上传会话不存在或已结束");
            byte[] data = Base64.decode(base64 == null ? "" : base64, Base64.DEFAULT);
            synchronized (u) {
                u.out.write(data);
                u.received += data.length;
                if (u.expectSize > 0 && u.received > u.expectSize + 4096) return err("上传超出声明大小");
            }
            JSONObject r = ok(); r.put("id", id); r.put("received", u.received); r.put("size", u.expectSize); return r.toString();
        } catch (Throwable t) { return err(t.getMessage()); }
    }

    public static String uploadEnd(String id) {
        try {
            Upload u = UPLOADS.get(id);
            if (u == null) return err("上传会话不存在");
            synchronized (u) {
                if (!u.ended) { u.out.flush(); u.out.close(); u.ended = true; }
                if (u.expectSize > 0 && u.received != u.expectSize) return err("上传大小不一致：" + u.received + "/" + u.expectSize);
            }
            JSONObject r = ok(); r.put("id", id); r.put("path", u.path); r.put("size", u.received); return r.toString();
        } catch (Throwable t) { return err(t.getMessage()); }
    }

    private static String newOutputName(String inputName, JSONObject params, boolean video) {
        String p = params.optString("outputName", "");
        if (!p.isEmpty()) {
            p = safeName(p, "SR_output");
            if (!p.toLowerCase(java.util.Locale.US).endsWith(video ? ".mp4" : (p.toLowerCase(java.util.Locale.US).endsWith(".jpg") || p.toLowerCase(java.util.Locale.US).endsWith(".jpeg") || p.toLowerCase(java.util.Locale.US).endsWith(".png") ? "" : ".png"))) {
                if (!video) {
                    String fmt = params.optString("format", "png").toLowerCase(java.util.Locale.US);
                    p = p + (fmt.equals("jpg") || fmt.equals("jpeg") ? ".jpg" : ".png");
                }
            }
            if (video && !p.toLowerCase(java.util.Locale.US).endsWith(".mp4")) p = p + ".mp4";
            return p;
        }
        String base = safeName(inputName, "input");
        int dot = base.lastIndexOf('.');
        if (dot > 0) base = base.substring(0, dot);
        String model = safeName(params.optString("model", "general-x4v3"), "model");
        int scale = params.optInt("scale", 2);
        String ext;
        if (video) ext = ".mp4";
        else {
            String fmt = params.optString("format", "png").toLowerCase(java.util.Locale.US);
            ext = (fmt.equals("jpg") || fmt.equals("jpeg")) ? ".jpg" : ".png";
        }
        return "SR_" + base + "_" + model + "_" + scale + "x_" + (System.currentTimeMillis() % 100000000L) + ext;
    }

    public static String startJob(Context ctx, String uploadId, String name, String paramsJson) {
        try {
            Upload u = UPLOADS.get(uploadId);
            if (u == null || !u.ended) return err("请先上传完整文件");
            File in = new File(u.path);
            if (!in.isFile() || in.length() <= 0) return err("上传文件不存在");
            return enqueue(ctx, in, name == null || name.isEmpty() ? u.name : name, paramsJson, null);
        } catch (Throwable t) { return err(t.getMessage()); }
    }

    public static String startUrl(Context ctx, String url, String name, String paramsJson) {
        try {
            if (url == null || !(url.startsWith("http://") || url.startsWith("https://"))) return err("只支持 http/https 链接");
            JSONObject params;
            try { params = new JSONObject(paramsJson == null ? "{}" : paramsJson); } catch (Throwable t) { return err("参数 JSON 错误"); }
            String nm = safeName(name, "");
            if (nm.isEmpty()) {
                try {
                    String p = new URL(url).getPath();
                    nm = safeName(p.substring(p.lastIndexOf('/') + 1), "remote_input");
                } catch (Throwable t) { nm = "remote_input"; }
                if (nm.isEmpty()) nm = "remote_input";
            }
            final Job job = new Job();
            job.id = "j" + UUID.randomUUID().toString().substring(0, 10);
            job.type = params.optString("type", "");
            job.outputName = newOutputName(nm, params, isVideoName(nm));
            job.mime = mimeFor(job.outputName);
            job.createdAt = System.currentTimeMillis();
            JOBS.put(job.id, job);
            final Context app = ctx.getApplicationContext();
            final String fname = nm;
            INFER.submit(new Runnable() {
                @Override public void run() {
                    try {
                        File dir = new File(app.getCacheDir(), "sr_upload/" + job.id);
                        if (!dir.isDirectory()) dir.mkdirs();
                        File dst = new File(dir, safeName(fname, "remote_input"));
                        job.state = "running"; job.startedAt = System.currentTimeMillis();
                        downloadUrlToFile(url, dst, job);
                        runJob(app, job, dst, fname, params);
                    } catch (Throwable t) {
                        if (t instanceof SrCancelledException || job.cancelled) {
                            job.state = "cancelled"; job.phase = "已取消"; job.message = "任务已取消";
                        } else {
                            job.state = "error"; job.error = t.getMessage() == null ? t.toString() : t.getMessage();
                            job.phase = "失败"; job.message = "失败：" + job.error;
                        }
                        job.finishedAt = System.currentTimeMillis();
                    }
                }
            });
            JSONObject r = ok(); r.put("id", job.id); r.put("jobId", job.id); return r.toString();
        } catch (Throwable t) { return err(t.getMessage()); }
    }

    private static void downloadUrlToFile(String urlStr, File dst, Job job) throws Exception {
        URL u = new URL(urlStr);
        HttpURLConnection conn = null;
        for (int redirect = 0; redirect < 6; redirect++) {
            conn = (HttpURLConnection) u.openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(20000); conn.setReadTimeout(60000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) SilongSR/11.0");
            int code = conn.getResponseCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String loc = conn.getHeaderField("Location");
                conn.disconnect();
                if (loc == null) throw new Exception("下载重定向无地址");
                if (loc.startsWith("/")) { URL prev = u; loc = prev.getProtocol() + "://" + prev.getHost() + loc; }
                u = new URL(loc); continue;
            }
            if (code != 200 && code != 206) { conn.disconnect(); throw new Exception("下载输入失败 HTTP " + code); }
            break;
        }
        if (conn == null) throw new Exception("无法连接输入链接");
        long total = conn.getContentLengthLong();
        InputStream in = conn.getInputStream();
        FileOutputStream out = new FileOutputStream(dst, false);
        byte[] buf = new byte[65536]; long got = 0; int n; long last = 0;
        job.phase = "下载原文件"; job.message = "正在下载原文件…";
        while ((n = in.read(buf)) > 0) {
            if (job.cancelled) { in.close(); out.close(); conn.disconnect(); throw new SrCancelledException(); }
            out.write(buf, 0, n); got += n;
            long now = System.currentTimeMillis();
            if (now - last > 200) {
                last = now;
                if (total > 0) job.progress = (int) Math.min(15, got * 15 / total);
                job.message = "下载原文件 " + (got / 1024 / 1024) + " MB" + (total > 0 ? " / " + (total / 1024 / 1024) + " MB" : "");
            }
        }
        out.flush(); out.close(); in.close(); conn.disconnect();
        if (got <= 0) throw new Exception("下载到的文件为空");
        job.progress = 15;
    }

    private static String enqueue(Context ctx, File in, String name, String paramsJson, Object unused) {
        try {
            JSONObject params;
            try { params = new JSONObject(paramsJson == null ? "{}" : paramsJson); } catch (Throwable t) { return err("参数 JSON 错误"); }
            final Job job = new Job();
            job.id = "j" + UUID.randomUUID().toString().substring(0, 10);
            String type = params.optString("type", "");
            if (type.isEmpty()) type = isVideoName(name) ? "video" : "image";
            boolean video = "video".equals(type);
            job.type = type;
            job.outputName = newOutputName(name, params, video);
            job.mime = mimeFor(job.outputName);
            job.createdAt = System.currentTimeMillis();
            JOBS.put(job.id, job);
            final Context app = ctx.getApplicationContext();
            final String fname = name;
            INFER.submit(new Runnable() {
                @Override public void run() {
                    job.startedAt = System.currentTimeMillis();
                    try { runJob(app, job, in, fname, params); }
                    catch (Throwable t) {
                        if (t instanceof SrCancelledException || job.cancelled) {
                            job.state = "cancelled"; job.phase = "已取消"; job.message = "任务已取消";
                        } else {
                            job.state = "error"; job.error = t.getMessage() == null ? t.toString() : t.getMessage();
                            job.phase = "失败"; job.message = "失败：" + job.error;
                        }
                        job.finishedAt = System.currentTimeMillis();
                    }
                }
            });
            JSONObject r = ok(); r.put("id", job.id); r.put("jobId", job.id); return r.toString();
        } catch (Throwable t) { return err(t.getMessage()); }
    }

    private static void runJob(Context app, final Job job, File in, String name, JSONObject params) throws Exception {
        job.state = "running";
        boolean video = "video".equals(job.type);
        if (video) {
            job.phase = "视频超分";
            JSONObject res = SrVideoUpscaler.upscale(app, in, params, new SrVideoUpscaler.Progress() {
                @Override public void onProgress(int percent, String text) {
                    if (percent < 0) { job.message = text; return; }
                    job.progress = Math.max(0, Math.min(99, percent));
                    job.message = text;
                    job.phase = percent < 7 ? "加载模型" : "视频超分";
                }
            }, new SrVideoUpscaler.Cancel() {
                @Override public boolean isCancelled() { return job.cancelled; }
                @Override public boolean isPaused() { return job.paused; }
            });
            File cacheFile = new File(res.optString("path"));
            if (!cacheFile.isFile()) throw new Exception("视频输出文件丢失");
            String savedName = job.outputName == null ? cacheFile.getName() : job.outputName;
            try {
                if (job.outputName != null) {
                    JSONObject g = SrSave.saveVideoFile(app, cacheFile, job.outputName);
                    res.put("galleryUri", g.optString("uri"));
                    res.put("gallerySaved", true);
                }
            } catch (Throwable t) { res.put("gallerySaved", false); res.put("galleryWarning", t.getMessage()); }
            job.outputName = savedName;
            res.put("name", savedName);
            job.outputPath = cacheFile.getAbsolutePath();
            job.result = res;
            job.progress = 100; job.state = "done"; job.phase = "完成"; job.message = "视频超分完成，已保存到相册" + (res.optBoolean("gallerySaved") ? "" : "（缓存可用）");
            job.finishedAt = System.currentTimeMillis();
        } else {
            job.phase = "图片超分";
            JSONObject res = SrImageUpscaler.upscale(app, in, params, new SrImageUpscaler.Progress() {
                @Override public void onProgress(int percent, String text) {
                    job.progress = Math.max(0, Math.min(99, percent));
                    job.message = text; job.phase = "图片超分";
                }
            });
            File out = new File(res.optString("cachePath", res.optString("path", "")));
            job.outputPath = out.getAbsolutePath();
            job.outputName = res.optString("name", job.outputName);
            job.result = res;
            job.progress = 100; job.state = "done"; job.phase = "完成"; job.message = "图片超分完成，已保存到相册";
            job.finishedAt = System.currentTimeMillis();
        }
    }

    public static String pauseJob(String jobId, boolean paused) {
        try {
            Job j = JOBS.get(jobId);
            if (j == null) return err("任务不存在");
            if (!"video".equals(j.type)) return err("仅视频超分支持暂停");
            if (!"running".equals(j.state)) return err("任务当前不可暂停");
            j.paused = paused;
            if (paused) { j.phase = "已暂停"; }
            JSONObject r = ok(); r.put("id", jobId); r.put("paused", paused); return r.toString();
        } catch (Throwable t) { return err(t.getMessage()); }
    }

    public static String cancelJob(String jobId) {
        try {
            Job j = JOBS.get(jobId);
            if (j == null) return err("任务不存在");
            j.cancelled = true;
            if ("queued".equals(j.state)) { j.state = "cancelled"; j.phase = "已取消"; j.message = "任务已取消"; }
            JSONObject r = ok(); r.put("id", jobId); r.put("cancelled", true); return r.toString();
        } catch (Throwable t) { return err(t.getMessage()); }
    }

    public static String statusJson(String jobId) {
        try {
            Job j = JOBS.get(jobId);
            if (j == null) return err("任务不存在或已过期");
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("id", j.id); o.put("type", j.type); o.put("state", j.state);
            o.put("phase", j.phase); o.put("message", j.message); o.put("progress", j.progress);
            o.put("error", j.error);
            o.put("outputPath", j.outputPath == null ? "" : j.outputPath);
            o.put("outputName", j.outputName == null ? "" : j.outputName);
            o.put("mime", j.mime == null ? "" : j.mime);
            o.put("paused", j.paused);
            o.put("elapsed", (j.startedAt > 0 ? ((j.finishedAt > 0 ? j.finishedAt : System.currentTimeMillis()) - j.startedAt) : 0));
            if (j.result != null) o.put("result", j.result);
            return o.toString();
        } catch (Throwable t) { return err(t.getMessage()); }
    }

    public static String exportResult(Context ctx, String jobId) {
        try {
            Job j = JOBS.get(jobId);
            if (j == null) return err("任务不存在或已过期");
            if (!"done".equals(j.state)) return err("任务尚未完成");
            File f = new File(j.outputPath == null ? "" : j.outputPath);
            if (!f.isFile() || f.length() <= 0) return err("结果文件不存在");
            String name = j.outputName == null || j.outputName.isEmpty() ? f.getName() : j.outputName;
            JSONObject r = SrSave.exportToDownloads(ctx, f, name);
            r.put("ok", true);
            return r.toString();
        } catch (Throwable t) { return err(t.getMessage()); }
    }

    public static String readResultBase64(String jobId) {
        try {
            Job j = JOBS.get(jobId);
            if (j == null) return err("任务不存在或已过期");
            if (!"done".equals(j.state)) return err("任务尚未完成");
            File f = new File(j.outputPath == null ? "" : j.outputPath);
            if (!f.isFile()) return err("结果文件不存在");
            String b64 = SrSave.fileToBase64(f, MAX_BASE64_RESULT);
            if (b64 == null) return err("结果文件过大，请使用“保存到下载目录”");
            JSONObject r = ok();
            r.put("base64", b64);
            r.put("mime", mimeFor(j.outputName == null ? f.getName() : j.outputName));
            r.put("name", j.outputName == null ? f.getName() : j.outputName);
            r.put("size", f.length());
            return r.toString();
        } catch (Throwable t) { return err(t.getMessage()); }
    }
}
