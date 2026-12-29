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
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 11.1.0 巳泷酒馆语音引擎（热更层）：
 * - Edge TTS：支持 10+ 中文/方言/外语音色与自定义语速；
 * - 本地 VITS（sherpa-onnx，vits-zh-ll 五音色）：直连基础包内真实 OfflineTts，支持 sid 切换与语速；
 * - 所有播报结束通过 __tavernEvent('ttsDone') 回传前端，供逐句朗读与通话续听。
 * 该类只调用基础运行时的稳定类，不修改内核，因此可随 DEX 热更下发。
 */
public final class VoiceTts {
    private VoiceTts() {}

    private static final Object LOCK = new Object();
    private static final AtomicInteger GEN = new AtomicInteger(0);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static OfflineTts vitsTts;
    private static String vitsKey = "";
    private static MediaPlayer player;
    private static volatile boolean synthesizing = false;
    private static volatile String lastError = "";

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
                return out.toString();
            }
            if ("tts_model_status".equals(act)) {
                String modelId = req.optString("modelId", "vits-zh-ll");
                File dir = new File(new File(ctx.getFilesDir(), "models/tts"), modelId);
                JSONObject st = inspectModel(dir);
                st.put("ok", true);
                st.put("modelId", modelId);
                st.put("dir", dir.getAbsolutePath());
                return st.toString();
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

    private static void speakEdge(final Context ctx, final String text, String voice, float rate, final String jobId) {
        final int gen = GEN.incrementAndGet();
        stopPlayerOnly();
        try { EdgeTtsClient.stop(); } catch (Throwable ignore) {}
        EdgeTtsCore.Preset p = null;
        try { p = EdgeTtsClient.byKey(voice); } catch (Throwable ignore) {}
        if (p == null) { try { p = EdgeTtsClient.byKey("yunxi"); } catch (Throwable ignore) {} }
        if (p == null) { emit(ctx, "ttsDone", false, "edge", jobId, "未找到音色：" + voice); return; }
        synthesizing = true; lastError = "";
        try {
            EdgeTtsClient.play(ctx, text, p, rate, new EdgeTtsClient.Listener() {
                @Override public void onDone(boolean ok, String msg) {
                    synthesizing = false;
                    if (gen != GEN.get()) return;
                    if (!ok) lastError = msg == null ? "Edge TTS 播报失败" : msg;
                    emit(ctx, "ttsDone", ok, "edge", jobId, msg == null ? "" : msg);
                }
            });
        } catch (Throwable t) {
            synthesizing = false;
            lastError = String.valueOf(t.getMessage());
            emit(ctx, "ttsDone", false, "edge", jobId, lastError);
        }
    }

    private static void speakVits(final Context ctx, final String text, final String modelId, final int sid, final float speed, final String jobId) {
        final int gen = GEN.incrementAndGet();
        stopPlayerOnly();
        try { EdgeTtsClient.stop(); } catch (Throwable ignore) {}
        synthesizing = true; lastError = "";
        Thread th = new Thread(new Runnable() {
            @Override public void run() {
                File wav = null;
                try {
                    File dir = new File(new File(ctx.getFilesDir(), "models/tts"), sanitize(modelId));
                    JSONObject st = inspectModel(dir);
                    if (!st.optBoolean("ready", false)) {
                        throw new Exception("离线语音模型未就绪，缺少：" + st.optString("missing", "model.onnx/tokens.txt/lexicon.txt"));
                    }
                    OfflineTts tts = ensureVits(dir);
                    int speakers = 1;
                    try { speakers = tts.numSpeakers(); } catch (Throwable ignore) {}
                    int useSid = speakers > 1 ? Math.max(0, Math.min(speakers - 1, sid)) : 0;
                    GeneratedAudio audio = tts.generate(text, useSid, speed);
                    if (audio == null) throw new Exception("语音合成失败（generate 返回空）");
                    File cache = new File(ctx.getCacheDir(), "silong_tts");
                    if (!cache.exists()) cache.mkdirs();
                    wav = new File(cache, "vits_" + System.currentTimeMillis() + "_" + gen + ".wav");
                    boolean saved = audio.save(wav.getAbsolutePath());
                    if (!saved || !wav.isFile() || wav.length() < 100) throw new Exception("语音文件保存失败");
                    if (gen != GEN.get()) { wav.delete(); synthesizing = false; return; }
                    final File playFile = wav;
                    MAIN.post(new Runnable() {
                        @Override public void run() {
                            if (gen != GEN.get()) { synthesizing = false; playFile.delete(); return; }
                            playFile(ctx, playFile, gen, "vits", jobId);
                        }
                    });
                } catch (Throwable t) {
                    synthesizing = false;
                    lastError = String.valueOf(t.getMessage());
                    if (wav != null) { try { wav.delete(); } catch (Throwable ignore) {} }
                    if (gen == GEN.get()) emit(ctx, "ttsDone", false, "vits", jobId, lastError);
                }
            }
        }, "silong-vits-tts");
        th.setDaemon(true);
        th.start();
    }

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
                    if (gen == GEN.get()) emit(ctx, "ttsDone", true, engine, jobId, "");
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override public boolean onError(MediaPlayer m, int what, int extra) {
                    releasePlayer(m);
                    try { file.delete(); } catch (Throwable ignore) {}
                    synthesizing = false;
                    lastError = "音频播放失败 " + what + "/" + extra;
                    if (gen == GEN.get()) emit(ctx, "ttsDone", false, engine, jobId, lastError);
                    return true;
                }
            });
            mp.prepare();
            mp.start();
            synthesizing = false;
        } catch (Throwable t) {
            stopPlayerOnly();
            synthesizing = false;
            lastError = String.valueOf(t.getMessage());
            if (gen == GEN.get()) emit(ctx, "ttsDone", false, engine, jobId, lastError);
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
        try { if (EdgeTtsClient.isPlaying()) return true; } catch (Throwable ignore) {}
        try { return player != null && player.isPlaying(); } catch (Throwable ignore) { return false; }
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
                        Method m = TavernActivity.class.getDeclaredMethod("evalJs", String.class);
                        m.setAccessible(true);
                        m.invoke(ctx, js);
                    } catch (Throwable ignore) {}
                }
            });
        } catch (Throwable ignore) {}
    }
}
