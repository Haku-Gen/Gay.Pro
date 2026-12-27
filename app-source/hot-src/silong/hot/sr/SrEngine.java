package silong.hot.sr;

import android.content.Context;

import java.io.Closeable;

/** 单个模型/倍率/设备的 ncnn 推理会话；内部处理 4× 模型降采样到 2×/3×。 */
public final class SrEngine implements Closeable {
    private long handle;
    private final SrModels.Variant variant;
    private final int targetScale;
    private final String paramPath;
    private final String binPath;
    private final int threads;
    private boolean vulkan;
    private boolean closed;
    private String deviceLabel;

    private SrEngine(long handle, SrModels.Variant variant, int targetScale, String paramPath, String binPath, int threads, boolean vulkan) {
        this.handle = handle; this.variant = variant; this.targetScale = targetScale;
        this.paramPath = paramPath; this.binPath = binPath; this.threads = threads;
        this.vulkan = vulkan;
        this.deviceLabel = vulkan ? "GPU(Vulkan)" : "CPU";
    }

    public static SrEngine open(Context ctx, String modelKey, int scale, boolean video, String device, int threads) throws Exception {
        SrModels.Model m = SrModels.find(modelKey);
        if (m == null) throw new Exception("未知超分模型：" + modelKey);
        if (video && !m.video) throw new Exception("模型「" + m.label + "」只支持图片超分");
        SrModels.Variant v = m.variant(scale);
        if (v == null) throw new Exception("模型「" + m.label + "」不支持 " + scale + "×");
        java.util.List<String> need = new java.util.ArrayList<String>();
        need.add(v.param); need.add(v.bin);
        SrModelStore.ensureFiles(ctx, need, null);
        String pp = SrModelStore.modelFile(ctx, v.param).getAbsolutePath();
        String bp = SrModelStore.modelFile(ctx, v.bin).getAbsolutePath();
        if (threads < 1) threads = Math.max(1, Math.min(6, Runtime.getRuntime().availableProcessors() - 1));
        String dev = device == null ? "auto" : device.toLowerCase(java.util.Locale.US);
        boolean wantGpu = !"cpu".equals(dev);
        long h = SrNative.nativeCreate(pp, bp, threads, wantGpu);
        boolean usedGpu = false;
        if (h != 0) usedGpu = SrNative.nativeIsVulkan(h) != 0;
        if (h == 0 && wantGpu) {
            h = SrNative.nativeCreate(pp, bp, threads, false);
            usedGpu = false;
        }
        if (h == 0) throw new Exception("模型加载失败：" + m.label + " " + scale + "×（文件损坏或设备 ABI 不匹配）");
        return new SrEngine(h, v, scale, pp, bp, threads, usedGpu);
    }

    public boolean isVulkan() { return vulkan; }
    public String deviceLabel() { return deviceLabel; }
    public int targetScale() { return targetScale; }
    public int runScale() { return variant.runScale; }

    private void reopenCpu() {
        try { if (handle != 0) SrNative.nativeDestroy(handle); } catch (Throwable ignore) {}
        handle = SrNative.nativeCreate(paramPath, binPath, threads, false);
        vulkan = false;
        deviceLabel = "CPU";
    }

    /** 输入 RGB888 紧凑字节（w*h*3），返回 targetScale 倍 RGB888 字节。 */
    public byte[] upscale(byte[] rgb, int w, int h) throws Exception {
        if (closed || handle == 0) throw new Exception("超分引擎已关闭");
        byte[] raw = SrNative.nativeUpscale(handle, rgb, w, h, variant.runScale, variant.residual, variant.prepad, variant.align);
        if (raw == null && vulkan) {
            reopenCpu();
            raw = SrNative.nativeUpscale(handle, rgb, w, h, variant.runScale, variant.residual, variant.prepad, variant.align);
        }
        if (raw == null) throw new Exception("模型推理失败（显存/内存不足或当前设备不支持该模型）");
        if (variant.runScale == targetScale) return raw;
        int srcW = w * variant.runScale, srcH = h * variant.runScale;
        int dstW = w * targetScale, dstH = h * targetScale;
        if (raw.length != srcW * srcH * 3) throw new Exception("推理结果尺寸异常");
        return downsampleBilinear(raw, srcW, srcH, dstW, dstH);
    }

    private static byte[] downsampleBilinear(byte[] src, int sw, int sh, int dw, int dh) {
        byte[] dst = new byte[dw * dh * 3];
        double rx = (double) sw / dw, ry = (double) sh / dh;
        for (int y = 0; y < dh; y++) {
            double fy = (y + 0.5) * ry - 0.5;
            int y0 = (int) Math.floor(fy); if (y0 < 0) y0 = 0; if (y0 > sh - 1) y0 = sh - 1;
            int y1 = Math.min(sh - 1, y0 + 1);
            double wy = fy - Math.floor(fy); if (wy < 0) wy = 0;
            for (int x = 0; x < dw; x++) {
                double fx = (x + 0.5) * rx - 0.5;
                int x0 = (int) Math.floor(fx); if (x0 < 0) x0 = 0; if (x0 > sw - 1) x0 = sw - 1;
                int x1 = Math.min(sw - 1, x0 + 1);
                double wx = fx - Math.floor(fx); if (wx < 0) wx = 0;
                int i00 = (y0 * sw + x0) * 3, i01 = (y0 * sw + x1) * 3;
                int i10 = (y1 * sw + x0) * 3, i11 = (y1 * sw + x1) * 3;
                int o = (y * dw + x) * 3;
                for (int c = 0; c < 3; c++) {
                    double top = (src[i00 + c] & 0xff) * (1 - wx) + (src[i01 + c] & 0xff) * wx;
                    double bot = (src[i10 + c] & 0xff) * (1 - wx) + (src[i11 + c] & 0xff) * wx;
                    int v = (int) Math.round(top * (1 - wy) + bot * wy);
                    if (v < 0) v = 0; if (v > 255) v = 255;
                    dst[o + c] = (byte) v;
                }
            }
        }
        return dst;
    }

    @Override public void close() {
        closed = true;
        if (handle != 0) {
            try { SrNative.nativeDestroy(handle); } catch (Throwable ignore) {}
            handle = 0;
        }
    }
}
