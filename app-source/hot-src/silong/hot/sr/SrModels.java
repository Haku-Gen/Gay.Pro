package silong.hot.sr;

import android.content.Context;
import android.content.res.AssetManager;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** ALH Pro 1.1.3 的 8 种超分模型元数据与版本配置（不包含模型权重，权重按需下载）。 */
public final class SrModels {
    public static final class Variant {
        public final int runScale;
        public final String param;
        public final String bin;
        public final boolean residual;
        public final int prepad;
        public final int align;
        public Variant(int runScale, String param, String bin, boolean residual, int prepad, int align) {
            this.runScale = runScale; this.param = param; this.bin = bin;
            this.residual = residual; this.prepad = prepad; this.align = align;
        }
    }

    public static final class Model {
        public final String key;
        public final String label;
        public final String desc;
        public final boolean video;
        public final int[] scales;
        public final Map<Integer, Variant> variants = new LinkedHashMap<Integer, Variant>();
        Model(String key, String label, String desc, boolean video, int[] scales) {
            this.key = key; this.label = label; this.desc = desc; this.video = video; this.scales = scales;
        }
        Model v(int scale, int runScale, String param, String bin) {
            variants.put(scale, new Variant(runScale, param, bin, false, 0, 1)); return this;
        }
        Model v(int scale, int runScale, String param, String bin, boolean residual, int prepad, int align) {
            variants.put(scale, new Variant(runScale, param, bin, residual, prepad, align)); return this;
        }
        public Variant variant(int scale) { return variants.get(Integer.valueOf(scale)); }
        /** 该模型所有档位需要下载的文件（param + bin 去重）。 */
        public List<String> files() {
            List<String> out = new ArrayList<String>();
            for (Variant v : variants.values()) {
                if (v.param != null && !out.contains(v.param)) out.add(v.param);
                if (v.bin != null && !out.contains(v.bin)) out.add(v.bin);
            }
            return out;
        }
    }

    private static final List<Model> MODELS = new ArrayList<Model>();
    static {
        Model general = new Model("general-x4v3", "通用", "RealESR General x4v3，图片/视频通用，2×/3×/4× 均有独立参数", true, new int[]{2,3,4});
        general.v(2, 2, "realesr_general_x4v3_video_x2.ncnn.param", "realesr_general_x4v3.ncnn.bin");
        general.v(3, 3, "realesr_general_x4v3_video_x3.ncnn.param", "realesr_general_x4v3.ncnn.bin");
        general.v(4, 4, "realesr_general_x4v3.ncnn.param", "realesr_general_x4v3.ncnn.bin");
        MODELS.add(general);

        Model anime = new Model("animevideov3", "动漫", "Real-ESR AnimeVideo v3，动漫与视频通用，2×/3×/4×", true, new int[]{2,3,4});
        anime.v(2, 2, "realesr_animevideov3_x2.ncnn.param", "realesr_animevideov3_x4.ncnn.bin");
        anime.v(3, 3, "realesr_animevideov3_x3.ncnn.param", "realesr_animevideov3_x4.ncnn.bin");
        anime.v(4, 4, "realesr_animevideov3_x4.ncnn.param", "realesr_animevideov3_x4.ncnn.bin");
        MODELS.add(anime);

        Model lsdir = new Model("lsdir-r3", "细节", "LSDIR Compact r3，细节恢复，2×/3×/4×", true, new int[]{2,3,4});
        lsdir.v(2, 2, "lsdir_compact_r3_video_x2.ncnn.param", "lsdir_compact_r3_x4.ncnn.bin");
        lsdir.v(3, 3, "lsdir_compact_r3_video_x3.ncnn.param", "lsdir_compact_r3_x4.ncnn.bin");
        lsdir.v(4, 4, "lsdir_compact_r3_x4.ncnn.param", "lsdir_compact_r3_x4.ncnn.bin");
        MODELS.add(lsdir);

        Model cugan = new Model("cugan-up4x-denoise3x", "高清修改", "Real-CUGAN 4x denoise3x，动画降噪高清修复，2×/3×/4×", true, new int[]{2,3,4});
        cugan.v(2, 2, "realesr_cugan_up2x_denoise3x.ncnn.param", "realesr_cugan_up2x_denoise3x.ncnn.bin", true, 18, 2);
        cugan.v(3, 3, "realesr_cugan_up3x_denoise3x.ncnn.param", "realesr_cugan_up3x_denoise3x.ncnn.bin", true, 14, 4);
        cugan.v(4, 4, "realesr_cugan_up4x_denoise3x.ncnn.param", "realesr_cugan_up4x_denoise3x.ncnn.bin", true, 19, 2);
        MODELS.add(cugan);

        Model x4plus = new Model("realesrgan-x4plus", "超高清", "Real-ESRGAN x4plus（32MB），仅图片，2×/3×/4× 均由 4× 模型推理后缩放", false, new int[]{2,3,4});
        x4plus.v(2, 4, "realesrgan-x4plus.param", "realesrgan-x4plus.bin");
        x4plus.v(3, 4, "realesrgan-x4plus.param", "realesrgan-x4plus.bin");
        x4plus.v(4, 4, "realesrgan-x4plus.param", "realesrgan-x4plus.bin");
        MODELS.add(x4plus);

        Model art = new Model("artcnn-c4f32-ds", "动漫轻量", "ArtCNN C4F32 DS，体积小速度快，2×/4×（3× 由 4× 缩放）", true, new int[]{2,3,4});
        art.v(2, 2, "artcnn_c4f32_ds_x2.ncnn.param", "artcnn_c4f32_ds_x2.ncnn.bin");
        art.v(3, 4, "artcnn_c4f32_ds_x4.ncnn.param", "artcnn_c4f32_ds_x4.ncnn.bin");
        art.v(4, 4, "artcnn_c4f32_ds_x4.ncnn.param", "artcnn_c4f32_ds_x4.ncnn.bin");
        MODELS.add(art);

        Model span = new Model("nomosuni-span", "写实", "NomosUni SPAN，照片/实拍写实修复，2×/4×（3× 由 4× 缩放）", true, new int[]{2,3,4});
        span.v(2, 2, "nomosuni_span_x2.ncnn.param", "nomosuni_span_x2.ncnn.bin");
        span.v(3, 4, "nomosuni_span_x4.ncnn.param", "nomosuni_span_x4.ncnn.bin");
        span.v(4, 4, "nomosuni_span_x4.ncnn.param", "nomosuni_span_x4.ncnn.bin");
        MODELS.add(span);

        Model compact = new Model("nomosuni-compact", "实拍", "2x NomosUni Compact，实拍专用，仅支持 2×", true, new int[]{2});
        compact.v(2, 2, "nomosuni_compact_x2.ncnn.param", "nomosuni_compact_x2.ncnn.bin");
        MODELS.add(compact);
    }

    private SrModels() {}

    public static List<Model> all() { return MODELS; }

    public static Model find(String key) {
        if (key == null) return null;
        for (Model m : MODELS) if (m.key.equals(key)) return m;
        return null;
    }

    public static String indexJson(Context ctx) {
        try {
            AssetManager am = ctx.getAssets();
            InputStream in = am.open("sr_models/index.json");
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            return new String(bo.toByteArray(), "UTF-8");
        } catch (Throwable t) { return "{}"; }
    }

    public static String describe(Context ctx) {
        try {
            JSONObject idx = new JSONObject(indexJson(ctx));
            JSONObject files = idx.optJSONObject("files");
            JSONArray arr = new JSONArray();
            for (Model m : MODELS) {
                JSONObject o = new JSONObject();
                o.put("key", m.key); o.put("label", m.label); o.put("desc", m.desc); o.put("video", m.video);
                JSONArray sc = new JSONArray();
                for (int s : m.scales) sc.put(s);
                o.put("scales", sc);
                List<String> fl = m.files();
                long total = 0; int have = 0; long got = 0;
                for (String fn : fl) {
                    JSONObject fi = files != null ? files.optJSONObject(fn) : null;
                    long sz = fi != null ? fi.optLong("size", 0) : 0;
                    total += sz;
                    java.io.File f = SrModelStore.modelFile(ctx, fn);
                    if (f.isFile() && f.length() == sz && sz > 0) { have++; got += sz; }
                }
                o.put("files", fl.size());
                o.put("readyFiles", have);
                o.put("totalBytes", total);
                o.put("readyBytes", got);
                o.put("ready", have == fl.size() && fl.size() > 0);
                arr.put(o);
            }
            JSONObject root = new JSONObject();
            root.put("models", arr);
            return root.toString();
        } catch (Throwable t) {
            return "{\"models\":[],\"error\":\"" + t.getMessage() + "\"}";
        }
    }
}
