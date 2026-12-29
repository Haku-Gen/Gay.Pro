package silong.hot;

import android.content.Context;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import silong.gay.EdgeTtsClient;
import silong.gay.EdgeTtsCore;
import silong.gay.TavernActivity;

import com.k2fsa.sherpa.onnx.GeneratedAudio;
import com.k2fsa.sherpa.onnx.OfflineTts;
import com.k2fsa.sherpa.onnx.OfflineTtsConfig;
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig;
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 11.2.1 巳泷酒馆语音引擎（热更层）：
 * - 严格只使用用户当前选中的那一个音色/引擎，整条气泡一次性交给它读完；
 * - Edge 直接按所选音色合成，不允许静默回退到其他预设音色；
 * - 本地 VITS 一次任务内用同一个 sid 把整条气泡合成为一段 WAV 再播放；
 * - 上传/下载的本地模型长期驻留，服务启动与模型就绪后自动预热加载。
 */
public final class VoiceTts {
    private VoiceTts() {}

    private static final Object LOCK = new Object();
    private static final AtomicInteger GEN = new AtomicInteger(0);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static OfflineTts vitsTts;
    private static String vitsKey = "";
    private static volatile boolean vitsWarming = false;
    private static MediaPlayer player;
    private static volatile boolean synthesizing = false;
    private static volatile String lastError = "";
    private static volatile String lastJobId = "";
    private static volatile boolean lastJobOk = false;

    public static String deviceAction(Context ctx, JSONObject req) {
        JSONObject out = new JSONObject();
        try {
            String act = req.optString("action", "");
            if ("tts_speak".equals(act) || "tts_local_speak".equals(act)) {
                String engine = req.optString("engine", "tts_local_speak".equals(act) ? "vits" : "edge").toLowerCase(Locale.ROOT);
                if ("auto".equals(engine)) engine = req.optBoolean("preferLocal", false) ? "vits" : "edge";
                String text = req.optString("text", "").trim();
                if (text.isEmpty()) { out.put("ok", false); out.put("error", "朗读文本为空"); return out.toString(); }
                if (text.length() > 6000) text = text.substring(0, 6000);
                String jobId = req.optString("jobId", "");
                lastJobId = jobId; lastJobOk = false; lastError = "";
                if ("vits".equals(engine) || "local".equals(engine) || "offline".equals(engine)) {
                    String modelId = req.optString("modelId", req.optString("model", "vits-zh-ll"));
                    int sid = req.optInt("sid", 4);
                    float speed = (float) req.optDouble("speed", 1.0d);
                    if (speed < 0.4f) speed = 0.4f; if (speed > 2.2f) speed = 2.2f;
                    out.put("ok", true); out.put("engine", "vits"); out.put("modelId", modelId); out.put("sid", sid); out.put("jobId", jobId);
                    speakVits(ctx, text, modelId, sid, speed, jobId);
                    return out.toString();
                }
                String voice = req.optString("voice", "yunxi");
                float rate = (float) req.optDouble("rate", 1.0d);
                if (rate < 0.5f) rate = 0.5f; if (rate > 2.0f) rate = 2.0f;
                out.put("ok", true); out.put("engine", "edge"); out.put("voice", voice); out.put("jobId", jobId);
                speakEdge(ctx, text, voice, rate, jobId);
                return out.toString();
            }
            if ("tts_stop".equals(act)) {
                stop();
                out.put("ok", true);
                return out.toString();
            }
            if ("tts_status".equals(act)) {
                out.put("ok", true);
                out.put("playing", isSpeaking());
                out.put("synthesizing", synthesizing);
                out.put("error", lastError);
                out.put("lastJobId", lastJobId);
                out.put("lastJobOk", lastJobOk);
                out.put("loaded", vitsTts != null);
                out.put("warming", vitsWarming);
                return out.toString();
            }
            if ("tts_model_status".equals(act)) {
                String modelId = req.optString("modelId", "vits-zh-ll");
                File dir = modelDir(ctx, modelId);
                JSONObject st = inspectModel(dir);
                boolean ready = st.optBoolean("ready", false);
                st.put("ok", true);
                st.put("modelId", modelId);
                st.put("dir", dir.getAbsolutePath());
                st.put("loaded", vitsTts != null);
                st.put("warming", vitsWarming);
                if (ready && vitsTts == null && !vitsWarming) warmAsync(ctx, modelId);
                return st.toString();
            }
            if ("tts_warm".equals(act)) {
                String modelId = req.optString("modelId", "vits-zh-ll");
                File dir = modelDir(ctx, modelId);
                JSONObject st = inspectModel(dir);
                boolean ready = st.optBoolean("ready", false);
                if (ready) warmAsync(ctx, modelId);
                out.put("ok", true);
                out.put("ready", ready);
                out.put("loaded", vitsTts != null);
                out.put("warming", vitsWarming);
                out.put("dir", dir.getAbsolutePath());
                return out.toString();
            }
            if ("tts_voices".equals(act)) {
                JSONObject o = new JSONObject();
                o.put("ok", true);
                JSONArray labels = new JSONArray();
                try {
                    String[] ls = EdgeTtsClient.labels();
                    if (ls != null) for (String s : ls) labels.put(s == null ? "" : s);
                } catch (Throwable ignore) {}
                o.put("labels", labels);
                return o.toString();
            }
            out.put("ok", false); out.put("error", "未知语音动作：" + act);
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
        return out.toString();
    }

    public static void warmIfReady(Context ctx) {
        try {
            if (ctx == null) return;
            File dir = modelDir(ctx, "vits-zh-ll");
            if (inspectModel(dir).optBoolean("ready", false) && vitsTts == null && !vitsWarming) warmAsync(ctx, "vits-zh-ll");
        } catch (Throwable ignore) {}
    }

    private static void warmAsync(final Context ctx, final String modelId) {
        if (ctx == null || vitsWarming) return;
        if (vitsTts != null) return;
        vitsWarming = true;
        Thread th = new Thread(new Runnable() {
            @Override public void run() {
                try {
                    File dir = modelDir(ctx, modelId);
                    if (inspectModel(dir).optBoolean("ready", false)) ensureVits(dir);
                } catch (Throwable t) {
                    lastError = String.valueOf(t.getMessage());
                } finally {
                    vitsWarming = false;
                }
            }
        }, "silong-vits-warm");
        th.setDaemon(true);
        th.start();
    }

    private static File modelDir(Context ctx, String modelId) {
        return new File(new File(ctx.getFilesDir(), "models/tts"), sanitize(modelId == null || modelId.isEmpty() ? "vits-zh-ll" : modelId));
    }

    private static String edgeRateStr(float f) {
        if (f <= 0f) f = 1f;
        int r = Math.round((f - 1f) * 100f);
        return (r >= 0 ? "+" : "-") + Math.abs(r) + "%";
    }

    private static List<String> splitChunks(String text, int maxLen) {
        List<String> sentences = new ArrayList<String>();
        StringBuilder sb = new StringBuilder();
        String marks = "。！？!?；;\n";
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            sb.append(c);
            if (marks.indexOf(c) >= 0) {
                if (sb.toString().trim().length() > 0) sentences.add(sb.toString());
                sb.setLength(0);
            }
        }
        if (sb.toString().trim().length() > 0) sentences.add(sb.toString());
        List<String> chunks = new ArrayList<String>();
        StringBuilder cur = new StringBuilder();
        for (String part : sentences) {
            if (cur.length() + part.length() > maxLen && cur.length() > 0) {
                chunks.add(cur.toString());
                cur.setLength(0);
            }
            if (part.length() > maxLen) {
                if (cur.length() > 0) { chunks.add(cur.toString()); cur.setLength(0); }
                for (int i = 0; i < part.length(); i += maxLen) {
                    chunks.add(part.substring(i, Math.min(part.length(), i + maxLen)));
                }
            } else {
                cur.append(part);
            }
        }
        if (cur.toString().trim().length() > 0) chunks.add(cur.toString());
        if (chunks.isEmpty() && text.trim().length() > 0) chunks.add(text.trim());
        return chunks;
    }

    private static List<String> splitForVits(String text) {
        List<String> out = new ArrayList<String>();
        List<String> sentences = new ArrayList<String>();
        StringBuilder sb = new StringBuilder();
        String marks = "。！？!?；;\n";
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            sb.append(c);
            if (marks.indexOf(c) >= 0) {
                if (sb.toString().trim().length() > 0) sentences.add(sb.toString());
                sb.setLength(0);
            }
        }
        if (sb.toString().trim().length() > 0) sentences.add(sb.toString());
        for (String part : sentences) {
            if (part.length() <= 110) { out.add(part); continue; }
            for (int i = 0; i < part.length(); i += 110) out.add(part.substring(i, Math.min(part.length(), i + 110)));
        }
        if (out.isEmpty() && text.trim().length() > 0) out.add(text.trim());
        return out;
    }

    private static String md5(String s) {
        try {
            byte[] d = MessageDigest.getInstance("MD5").digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", Integer.valueOf(b & 255)));
            return sb.toString();
        } catch (Throwable t) { return String.valueOf(s.hashCode()); }
    }

    // ---------------- Edge: one selected voice only, no preset fallback ----------------

    private static void speakEdge(final Context ctx, final String text, String voice, final float rate, final String jobId) {
        final int gen = GEN.incrementAndGet();
        stopPlayerOnly();
        try { EdgeTtsClient.stop(); } catch (Throwable ignore) {}
        EdgeTtsCore.Preset p = null;
        try { p = EdgeTtsClient.byKey(voice); } catch (Throwable ignore) {}
        if (p == null) { synthesizing = false; lastError = "未找到音色：" + voice; finishJob(ctx, false, "edge", jobId, lastError); return; }
        final EdgeTtsCore.Preset preset = p;
        synthesizing = true; lastError = "";
        Thread th = new Thread(new Runnable() {
            @Override public void run() {
                List<File> parts = new ArrayList<File>();
                try {
                    List<String> chunks = splitChunks(text, 420);
                    if (chunks.isEmpty()) throw new Exception("朗读文本为空");
                    String rateStr = edgeRateStr(rate);
                    for (int i = 0; i < chunks.size(); i++) {
                        if (gen != GEN.get()) return;
                        parts.add(synthEdgeChunk(ctx, preset, rateStr, chunks.get(i)));
                    }
                    if (gen != GEN.get()) return;
                    final List<File> finalParts = parts;
                    MAIN.post(new Runnable() {
                        @Override public void run() {
                            if (gen != GEN.get()) return;
                            playEdgeParts(ctx, finalParts, 0, gen, "edge", jobId);
                        }
                    });
                } catch (Throwable t) {
                    synthesizing = false;
                    lastError = String.valueOf(t.getMessage());
                    if (gen == GEN.get()) finishJob(ctx, false, "edge", jobId, lastError);
                }
            }
        }, "silong-edge-tts");
        th.setDaemon(true);
        th.start();
    }

    private static File synthEdgeChunk(Context ctx, EdgeTtsCore.Preset preset, String rateStr, String chunk) throws Exception {
        File dir = new File(ctx.getCacheDir(), "edge_tts_silong");
        if (!dir.exists()) dir.mkdirs();
        File dst = new File(dir, md5(preset.voice + "|" + preset.pitch + "|" + rateStr + "|" + chunk) + ".mp3");
        if (dst.isFile() && dst.length() > 100) return dst;
        Throwable last = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                byte[] data = EdgeTtsCore.synth(preset.voice, preset.pitch, rateStr, chunk, 30000);
                if (data == null || data.length < 100) throw new Exception("语音合成返回空音频");
                File tmp = new File(dir, dst.getName() + ".tmp");
                FileOutputStream fos = new FileOutputStream(tmp);
                try { fos.write(data); fos.flush(); } finally { try { fos.close(); } catch (Throwable ignore) {} }
                if (!tmp.renameTo(dst)) { tmp.delete(); throw new Exception("缓存写入失败"); }
                return dst;
            } catch (Throwable t) {
                last = t;
                if (attempt == 0) { try { Thread.sleep(320); } catch (InterruptedException ignore) {} }
            }
        }
        throw new Exception("音色合成失败：" + (last == null ? "未知错误" : String.valueOf(last.getMessage())));
    }

    private static void playEdgeParts(final Context ctx, final List<File> parts, final int idx, final int gen, final String engine, final String jobId) {
        if (gen != GEN.get()) return;
        if (parts == null || idx >= parts.size()) {
            synthesizing = false;
            if (gen == GEN.get()) finishJob(ctx, true, engine, jobId, "");
            return;
        }
        try {
            final MediaPlayer mp = new MediaPlayer();
            player = mp;
            mp.setDataSource(parts.get(idx).getAbsolutePath());
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override public void onCompletion(MediaPlayer m) {
                    releasePlayer(m);
                    if (gen != GEN.get()) return;
                    playEdgeParts(ctx, parts, idx + 1, gen, engine, jobId);
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override public boolean onError(MediaPlayer m, int what, int extra) {
                    releasePlayer(m);
                    synthesizing = false;
                    lastError = "音频播放失败 " + what + "/" + extra;
                    if (gen == GEN.get()) finishJob(ctx, false, engine, jobId, lastError);
                    return true;
                }
            });
            mp.prepare();
            mp.start();
        } catch (Throwable t) {
            stopPlayerOnly();
            synthesizing = false;
            lastError = String.valueOf(t.getMessage());
            if (gen == GEN.get()) finishJob(ctx, false, engine, jobId, lastError);
        }
    }

    // ---------------- VITS: one job, same sid, full bubble ----------------

    private static void speakVits(final Context ctx, final String text, final String modelId, final int sid, final float speed, final String jobId) {
        final int gen = GEN.incrementAndGet();
        stopPlayerOnly();
        try { EdgeTtsClient.stop(); } catch (Throwable ignore) {}
        synthesizing = true; lastError = "";
        Thread th = new Thread(new Runnable() {
            @Override public void run() {
                File wav = null;
                try {
                    File dir = modelDir(ctx, modelId);
                    JSONObject st = inspectModel(dir);
                    if (!st.optBoolean("ready", false)) {
                        throw new Exception("离线语音模型未就绪，缺少：" + st.optString("missing", "model.onnx/tokens.txt/lexicon.txt"));
                    }
                    OfflineTts tts = ensureVits(dir);
                    int speakers = 1;
                    try { speakers = tts.numSpeakers(); } catch (Throwable ignore) {}
                    int useSid = speakers > 1 ? Math.max(0, Math.min(speakers - 1, sid)) : 0;
                    List<String> chunks = splitForVits(text);
                    if (chunks.isEmpty()) throw new Exception("朗读文本为空");
                    List<float[]> parts = new ArrayList<float[]>();
                    int sampleRate = 0;
                    int total = 0;
                    for (int i = 0; i < chunks.size(); i++) {
                        if (gen != GEN.get()) return;
                        GeneratedAudio audio = tts.generate(chunks.get(i), useSid, speed);
                        if (audio == null) throw new Exception("语音合成失败（generate 返回空）");
                        float[] samples = audio.getSamples();
                        if (samples == null) samples = new float[0];
                        if (samples.length == 0) continue;
                        if (sampleRate <= 0) {
                            try { sampleRate = audio.getSampleRate(); } catch (Throwable ignore) {}
                            if (sampleRate <= 0) { try { sampleRate = tts.sampleRate(); } catch (Throwable ignore) {} }
                            if (sampleRate <= 0) sampleRate = 22050;
                        }
                        parts.add(samples);
                        total += samples.length;
                        if (i < chunks.size() - 1) total += Math.max(1, sampleRate / 12);
                    }
                    if (total <= 0 || parts.isEmpty()) throw new Exception("语音合成失败（无音频采样）");
                    if (gen != GEN.get()) return;
                    float[] all = new float[total];
                    int pos = 0;
                    int gap = Math.max(1, sampleRate / 12);
                    for (int i = 0; i < parts.size(); i++) {
                        float[] sp = parts.get(i);
                        System.arraycopy(sp, 0, all, pos, sp.length);
                        pos += sp.length;
                        if (i < parts.size() - 1) pos += gap;
                    }
                    File cache = new File(ctx.getCacheDir(), "silong_tts");
                    if (!cache.exists()) cache.mkdirs();
                    wav = new File(cache, "vits_" + System.currentTimeMillis() + "_" + gen + ".wav");
                    writeWav(wav, all, sampleRate);
                    if (gen != GEN.get()) { wav.delete(); return; }
                    final File playFile = wav;
                    MAIN.post(new Runnable() {
                        @Override public void run() {
                            if (gen != GEN.get()) { playFile.delete(); return; }
                            playFile(ctx, playFile, gen, "vits", jobId);
                        }
                    });
                } catch (Throwable t) {
                    synthesizing = false;
                    lastError = String.valueOf(t.getMessage());
                    if (wav != null) { try { wav.delete(); } catch (Throwable ignore) {} }
                    if (gen == GEN.get()) finishJob(ctx, false, "vits", jobId, lastError);
                }
            }
        }, "silong-vits-tts");
        th.setDaemon(true);
        th.start();
    }

    private static void writeWav(File out, float[] samples, int sampleRate) throws IOException {
        int dataLen = samples.length * 2;
        FileOutputStream fos = new FileOutputStream(out);
        try {
            byte[] h = new byte[44];
            h[0] = 'R'; h[1] = 'I'; h[2] = 'F'; h[3] = 'F';
            putIntLE(h, 4, 36 + dataLen);
            h[8] = 'W'; h[9] = 'A'; h[10] = 'V'; h[11] = 'E';
            h[12] = 'f'; h[13] = 'm'; h[14] = 't'; h[15] = ' ';
            putIntLE(h, 16, 16);
            putShortLE(h, 20, 1);
            putShortLE(h, 22, 1);
            putIntLE(h, 24, sampleRate);
            putIntLE(h, 28, sampleRate * 2);
            putShortLE(h, 32, 2);
            putShortLE(h, 34, 16);
            h[36] = 'd'; h[37] = 'a'; h[38] = 't'; h[39] = 'a';
            putIntLE(h, 40, dataLen);
            fos.write(h);
            byte[] buf = new byte[8192];
            int bi = 0;
            for (int i = 0; i < samples.length; i++) {
                float f = samples[i];
                if (f > 1f) f = 1f; else if (f < -1f) f = -1f;
                int v = Math.round(f * 32767f);
                if (v > 32767) v = 32767; else if (v < -32768) v = -32768;
                buf[bi++] = (byte) (v & 255);
                buf[bi++] = (byte) ((v >> 8) & 255);
                if (bi >= buf.length) { fos.write(buf, 0, bi); bi = 0; }
            }
            if (bi > 0) fos.write(buf, 0, bi);
            fos.flush();
        } finally { try { fos.close(); } catch (Throwable ignore) {} }
    }
    private static void putIntLE(byte[] b, int off, int v) { b[off] = (byte)(v & 255); b[off+1] = (byte)((v>>8)&255); b[off+2] = (byte)((v>>16)&255); b[off+3] = (byte)((v>>24)&255); }
    private static void putShortLE(byte[] b, int off, int v) { b[off] = (byte)(v & 255); b[off+1] = (byte)((v>>8)&255); }

    private static void playFile(final Context ctx, final File file, final int gen, final String engine, final String jobId) {
        stopPlayerOnly();
        try {
            final MediaPlayer mp = new MediaPlayer();
            player = mp;
            mp.setDataSource(file.getAbsolutePath());
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override public void onCompletion(MediaPlayer m) {
                    releasePlayer(m);
                    try { file.delete(); } catch (Throwable ignore) {}
                    synthesizing = false;
                    if (gen == GEN.get()) finishJob(ctx, true, engine, jobId, "");
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override public boolean onError(MediaPlayer m, int what, int extra) {
                    releasePlayer(m);
                    try { file.delete(); } catch (Throwable ignore) {}
                    synthesizing = false;
                    lastError = "音频播放失败 " + what + "/" + extra;
                    if (gen == GEN.get()) finishJob(ctx, false, engine, jobId, lastError);
                    return true;
                }
            });
            mp.prepare();
            mp.start();
        } catch (Throwable t) {
            stopPlayerOnly();
            synthesizing = false;
            lastError = String.valueOf(t.getMessage());
            if (gen == GEN.get()) finishJob(ctx, false, engine, jobId, lastError);
        }
    }

    private static OfflineTts ensureVits(File dir) throws Exception {
        File onnx = null, tokens = null, lexicon = null, espeak = null, dict = null;
        List<File> fsts = new ArrayList<File>();
        File[] top = dir.listFiles();
        if (top != null) for (File f : top) {
            if (f == null) continue;
            String n = f.getName().toLowerCase(Locale.ROOT);
            if (f.isFile() && n.endsWith(".onnx")) { if (onnx == null || f.length() > onnx.length()) onnx = f; }
            else if (f.isFile() && n.equals("tokens.txt")) tokens = f;
            else if (f.isFile() && n.equals("lexicon.txt")) lexicon = f;
            else if (f.isDirectory() && n.equals("espeak-ng-data")) espeak = f;
            else if (f.isDirectory() && n.equals("dict")) dict = f;
            else if (f.isFile() && n.endsWith(".fst")) fsts.add(f);
        }
        if (onnx == null || tokens == null || lexicon == null) throw new Exception("模型目录缺少 model.onnx / tokens.txt / lexicon.txt");
        String key = onnx.getAbsolutePath() + "|" + onnx.lastModified() + "|" + onnx.length() + "|" + tokens.lastModified() + "|" + lexicon.lastModified();
        synchronized (LOCK) {
            if (vitsTts != null && key.equals(vitsKey)) return vitsTts;
            if (vitsTts != null) { try { vitsTts.free(); } catch (Throwable ignore) {} vitsTts = null; vitsKey = ""; }
            OfflineTtsVitsModelConfig vits = new OfflineTtsVitsModelConfig();
            vits.setModel(onnx.getAbsolutePath());
            vits.setTokens(tokens.getAbsolutePath());
            vits.setLexicon(lexicon.getAbsolutePath());
            if (espeak != null) vits.setDataDir(espeak.getAbsolutePath());
            if (dict != null) vits.setDictDir(dict.getAbsolutePath());
            OfflineTtsModelConfig mc = new OfflineTtsModelConfig();
            mc.setVits(vits);
            mc.setNumThreads(Math.max(2, Math.min(8, Runtime.getRuntime().availableProcessors())));
            mc.setDebug(false);
            mc.setProvider("cpu");
            OfflineTtsConfig cfg = new OfflineTtsConfig();
            cfg.setModel(mc);
            cfg.setMaxNumSentences(1);
            cfg.setSilenceScale(0.2f);
            if (!fsts.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (File f : fsts) {
                    String n = f.getName().toLowerCase(Locale.ROOT);
                    if (!(n.equals("phone.fst") || n.equals("date.fst") || n.equals("number.fst"))) continue;
                    if (sb.length() > 0) sb.append(",");
                    sb.append(f.getAbsolutePath());
                }
                if (sb.length() > 0) {
                    try { cfg.setRuleFsts(sb.toString()); } catch (Throwable ignore) {}
                }
            }
            vitsTts = new OfflineTts(null, cfg);
            vitsKey = key;
            return vitsTts;
        }
    }

    private static JSONObject inspectModel(File dir) {
        JSONObject o = new JSONObject();
        try {
            boolean hasOnnx = false, hasTokens = false, hasLexicon = false, hasDict = false, hasFst = false;
            long size = 0;
            File[] fs = dir.listFiles();
            if (fs != null) for (File f : fs) {
                if (f == null) continue;
                String n = f.getName().toLowerCase(Locale.ROOT);
                if (f.isFile() && n.endsWith(".onnx")) { hasOnnx = true; size += f.length(); }
                if (f.isFile() && n.equals("tokens.txt")) hasTokens = true;
                if (f.isFile() && n.equals("lexicon.txt")) hasLexicon = true;
                if (f.isDirectory() && n.equals("dict")) hasDict = true;
                if (f.isFile() && n.endsWith(".fst")) hasFst = true;
            }
            List<String> missing = new ArrayList<String>();
            if (!hasOnnx) missing.add("model.onnx");
            if (!hasTokens) missing.add("tokens.txt");
            if (!hasLexicon) missing.add("lexicon.txt");
            o.put("exists", dir.isDirectory());
            o.put("hasOnnx", hasOnnx); o.put("hasTokens", hasTokens); o.put("hasLexicon", hasLexicon);
            o.put("hasDict", hasDict); o.put("hasFst", hasFst);
            o.put("size", size);
            o.put("ready", missing.isEmpty());
            o.put("missing", join(missing, ", "));
            o.put("dir", dir.getAbsolutePath());
        } catch (Throwable ignore) {}
        return o;
    }

    private static String join(List<String> xs, String sep) {
        StringBuilder sb = new StringBuilder();
        for (String x : xs) { if (sb.length() > 0) sb.append(sep); sb.append(x); }
        return sb.toString();
    }

    private static String sanitize(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length() && sb.length() < 80; i++) {
            char c = s.charAt(i);
            if (Character.isLetterOrDigit(c) || c == '.' || c == '_' || c == '-') sb.append(c);
        }
        return sb.toString();
    }

    public static void stop() {
        GEN.incrementAndGet();
        synthesizing = false;
        try { EdgeTtsClient.stop(); } catch (Throwable ignore) {}
        MAIN.post(new Runnable() { @Override public void run() { stopPlayerOnly(); } });
    }

    private static void stopPlayerOnly() {
        try {
            if (player != null) {
                try { if (player.isPlaying()) player.stop(); } catch (Throwable ignore) {}
                releasePlayer(player);
                player = null;
            }
        } catch (Throwable ignore) {}
    }

    private static void releasePlayer(MediaPlayer mp) {
        if (mp == null) return;
        try { mp.reset(); } catch (Throwable ignore) {}
        try { mp.release(); } catch (Throwable ignore) {}
        if (player == mp) player = null;
    }

    private static boolean isSpeaking() {
        try { return player != null && player.isPlaying(); } catch (Throwable ignore) { return false; }
    }

    private static void finishJob(final Context ctx, final boolean ok, final String engine, final String jobId, final String message) {
        lastJobId = jobId == null ? "" : jobId;
        lastJobOk = ok;
        if (!ok && message != null && !message.isEmpty()) lastError = message;
        emit(ctx, "ttsDone", ok, engine, jobId, message);
    }

    private static void emit(final Context ctx, final String event, final boolean ok, final String engine, final String jobId, final String message) {
        try {
            JSONObject d = new JSONObject();
            d.put("ok", ok);
            d.put("engine", engine == null ? "" : engine);
            d.put("jobId", jobId == null ? "" : jobId);
            if (message != null && !message.isEmpty()) d.put("message", message);
            final String js = "window.__tavernEvent && window.__tavernEvent('" + event + "'," + d.toString() + ")";
            MAIN.post(new Runnable() {
                @Override public void run() {
                    try {
                        if (ctx instanceof android.app.Activity) {
                            Method m = ctx.getClass().getDeclaredMethod("evalJs", String.class);
                            m.setAccessible(true);
                            m.invoke(ctx, js);
                            return;
                        }
                        // TavernServer 持有的是 ApplicationContext，真正的 WebView 在栈顶 TavernActivity 中。
                        // 通过 ActivityThread.mActivities 找到当前酒馆 Activity 再调用 evalJs，确保 ttsDone 能回传前端。
                        Class<?> at = Class.forName("android.app.ActivityThread");
                        Object thread = at.getMethod("currentActivityThread").invoke(null);
                        java.lang.reflect.Field f = at.getDeclaredField("mActivities");
                        f.setAccessible(true);
                        Object map = f.get(thread);
                        if (!(map instanceof java.util.Map)) return;
                        for (Object rec : ((java.util.Map<?, ?>) map).values()) {
                            if (rec == null) continue;
                            Object act = null;
                            try {
                                java.lang.reflect.Field af = rec.getClass().getDeclaredField("activity");
                                af.setAccessible(true);
                                act = af.get(rec);
                            } catch (Throwable ignore) {}
                            if (act == null) continue;
                            try {
                                Method m = act.getClass().getDeclaredMethod("evalJs", String.class);
                                m.setAccessible(true);
                                m.invoke(act, js);
                                return;
                            } catch (Throwable ignore) {}
                        }
                    } catch (Throwable ignore) {}
                }
            });
        } catch (Throwable ignore) {}
    }
}
