package silong.hot.sr;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;

/** 图片 AI 超分：EXIF 方向纠正、分块推理、边缘上下文裁剪、透明通道保留。 */
public final class SrImageUpscaler {
    public interface Progress { void onProgress(int percent, String text); }
    public static final int MAX_OUTPUT_PIXELS = 36000000;

    private SrImageUpscaler() {}

    private static InputStream openStream(Context ctx, Uri uri) throws Exception {
        if ("file".equalsIgnoreCase(uri.getScheme()) || uri.getScheme() == null) {
            String p = uri.getScheme() == null ? uri.getPath() : uri.getPath();
            return new FileInputStream(p);
        }
        InputStream in = ctx.getContentResolver().openInputStream(uri);
        if (in == null) throw new Exception("无法读取输入图片");
        return in;
    }

    private static int readOrientation(Context ctx, Uri uri) {
        InputStream in = null;
        try {
            in = openStream(ctx, uri);
            ExifInterface exif = new ExifInterface(in);
            return exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (Throwable t) { return ExifInterface.ORIENTATION_NORMAL; }
        finally { if (in != null) try { in.close(); } catch (Throwable ignore) {} }
    }

    private static Bitmap applyOrientation(Bitmap bmp, int orientation) {
        if (orientation == ExifInterface.ORIENTATION_NORMAL || orientation == ExifInterface.ORIENTATION_UNDEFINED) return bmp;
        Matrix m = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: m.setScale(-1, 1); break;
            case ExifInterface.ORIENTATION_ROTATE_180: m.setRotate(180); break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL: m.setScale(1, -1); break;
            case ExifInterface.ORIENTATION_TRANSPOSE: m.setRotate(90); m.postScale(-1, 1); break;
            case ExifInterface.ORIENTATION_ROTATE_90: m.setRotate(90); break;
            case ExifInterface.ORIENTATION_TRANSVERSE: m.setRotate(270); m.postScale(-1, 1); break;
            case ExifInterface.ORIENTATION_ROTATE_270: m.setRotate(270); break;
            default: return bmp;
        }
        try {
            Bitmap out = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
            if (out != bmp) bmp.recycle();
            return out;
        } catch (Throwable t) { return bmp; }
    }

    public static Bitmap decode(Context ctx, Uri uri) throws Exception {
        BitmapFactory.Options opt = new BitmapFactory.Options();
        opt.inJustDecodeBounds = true;
        InputStream in = openStream(ctx, uri);
        BitmapFactory.decodeStream(in, null, opt);
        in.close();
        if (opt.outWidth <= 0 || opt.outHeight <= 0) throw new Exception("无法解码图片");
        opt.inSampleSize = 1;
        opt.inPreferredConfig = Bitmap.Config.ARGB_8888;
        in = openStream(ctx, uri);
        Bitmap bmp = BitmapFactory.decodeStream(in, null, opt);
        in.close();
        if (bmp == null) throw new Exception("无法解码图片");
        int ori = readOrientation(ctx, uri);
        return applyOrientation(bmp, ori);
    }

    public static JSONObject upscale(Context ctx, File srcFile, JSONObject params, Progress cb) throws Exception {
        String modelKey = params.optString("model", "general-x4v3");
        int scale = params.optInt("scale", 2);
        String device = params.optString("device", "auto");
        int threads = params.optInt("threads", 0);
        String format = params.optString("format", "png").toLowerCase(java.util.Locale.US);
        String outName = params.optString("outputName", "");
        if (outName.isEmpty()) outName = "SR_" + System.currentTimeMillis() + (format.equals("jpg") || format.equals("jpeg") ? ".jpg" : ".png");
        Uri uri = Uri.fromFile(srcFile);
        Bitmap src = decode(ctx, uri);
        int w = src.getWidth(), h = src.getHeight();
        long outPix = (long) w * h * scale * scale;
        if (outPix > MAX_OUTPUT_PIXELS) {
            src.recycle();
            throw new Exception("输出图片 " + (w * scale) + "×" + (h * scale) + " 过大（超过 3600 万像素），建议降低倍率或先缩小原图");
        }
        if (cb != null) cb.onProgress(4, "启用模型 " + modelKey + " " + scale + "×…");
        SrEngine engine = SrEngine.open(ctx, modelKey, scale, false, device, threads);
        try {
            if (cb != null) cb.onProgress(8, "模型已加载：" + engine.deviceLabel());
            int outW = w * scale, outH = h * scale;
            boolean hasAlpha = src.hasAlpha();
            byte[] outRgb = new byte[outW * outH * 3];
            byte[] outAlpha = hasAlpha ? new byte[outW * outH] : null;
            int[] pixels = new int[w * h];
            src.getPixels(pixels, 0, w, 0, 0, w, h);
            int maxTile = modelKey.equals("realesrgan-x4plus") ? 160 : 256;
            int overlap = 24;
            int tilesX = (w + maxTile - 1) / maxTile;
            int tilesY = (h + maxTile - 1) / maxTile;
            int done = 0, total = tilesX * tilesY;
            for (int ty = 0; ty < tilesY; ty++) {
                for (int tx = 0; tx < tilesX; tx++) {
                    int coreX0 = tx * maxTile, coreY0 = ty * maxTile;
                    int coreX1 = Math.min(w, coreX0 + maxTile), coreY1 = Math.min(h, coreY0 + maxTile);
                    int tileX0 = Math.max(0, coreX0 - overlap), tileY0 = Math.max(0, coreY0 - overlap);
                    int tileX1 = Math.min(w, coreX1 + overlap), tileY1 = Math.min(h, coreY1 + overlap);
                    int tw = tileX1 - tileX0, th = tileY1 - tileY0;
                    byte[] tileIn = new byte[tw * th * 3];
                    for (int y = 0; y < th; y++) {
                        int sy = tileY0 + y;
                        for (int x = 0; x < tw; x++) {
                            int px = pixels[sy * w + tileX0 + x];
                            int o = (y * tw + x) * 3;
                            tileIn[o] = (byte) ((px >> 16) & 0xff);
                            tileIn[o + 1] = (byte) ((px >> 8) & 0xff);
                            tileIn[o + 2] = (byte) (px & 0xff);
                        }
                    }
                    byte[] tileOut = engine.upscale(tileIn, tw, th);
                    int outTileW = tw * scale;
                    int offCoreX = (coreX0 - tileX0) * scale;
                    int offCoreY = (coreY0 - tileY0) * scale;
                    int cw = (coreX1 - coreX0) * scale;
                    int ch = (coreY1 - coreY0) * scale;
                    for (int y = 0; y < ch; y++) {
                        int dy = coreY0 * scale + y;
                        int si = ((offCoreY + y) * outTileW + offCoreX) * 3;
                        int di = (dy * outW + coreX0 * scale) * 3;
                        System.arraycopy(tileOut, si, outRgb, di, cw * 3);
                    }
                    if (hasAlpha) {
                        for (int y = 0; y < coreY1 - coreY0; y++) {
                            int sy = coreY0 + y;
                            for (int x = 0; x < coreX1 - coreX0; x++) {
                                int a = (pixels[sy * w + coreX0 + x] >>> 24) & 0xff;
                                for (int dy = 0; dy < scale; dy++) {
                                    int off = ((sy * scale + dy) * outW + (coreX0 + x) * scale);
                                    for (int dx = 0; dx < scale; dx++) outAlpha[off + dx] = (byte) a;
                                }
                            }
                        }
                    }
                    done++;
                    if (cb != null) cb.onProgress(10 + (int) (done * 78.0 / total), "超分中 " + done + "/" + total + " 块");
                }
            }
            src.recycle();
            if (cb != null) cb.onProgress(90, "生成结果图片…");
            Bitmap out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
            int[] row = new int[outW];
            for (int y = 0; y < outH; y++) {
                int ro = y * outW;
                for (int x = 0; x < outW; x++) {
                    int o = (ro + x) * 3;
                    int a = outAlpha != null ? (outAlpha[ro + x] & 0xff) : 255;
                    row[x] = (a << 24) | ((outRgb[o] & 0xff) << 16) | ((outRgb[o + 1] & 0xff) << 8) | (outRgb[o + 2] & 0xff);
                }
                out.setPixels(row, 0, outW, 0, y, outW, 1);
            }
            boolean png = format.equals("png") || (hasAlpha && !format.equals("jpg") && !format.equals("jpeg"));
            if (png && !outName.toLowerCase(java.util.Locale.US).endsWith(".png")) outName = outName.substring(0, outName.lastIndexOf('.')) + ".png";
            if (!png && !outName.toLowerCase(java.util.Locale.US).endsWith(".jpg") && !outName.toLowerCase(java.util.Locale.US).endsWith(".jpeg")) outName = outName.substring(0, outName.lastIndexOf('.')) + ".jpg";
            JSONObject saved = SrSave.saveBitmap(ctx, out, outName, png);
            // 同时在应用缓存目录保留一份，供页面预览、下载导出与分享，避免系统相册 content:// 读回失败
            try {
                File cacheDir = new File(ctx.getCacheDir(), "sr_out");
                if (!cacheDir.isDirectory()) cacheDir.mkdirs();
                File cacheFile = new File(cacheDir, outName);
                FileOutputStream cfo = new FileOutputStream(cacheFile);
                out.compress(png ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, 95, cfo);
                cfo.flush(); cfo.close();
                saved.put("cachePath", cacheFile.getAbsolutePath());
                saved.put("size", cacheFile.length());
            } catch (Throwable ignore) {}
            out.recycle();
            saved.put("width", outW); saved.put("height", outH);
            saved.put("engine", engine.deviceLabel());
            saved.put("model", modelKey); saved.put("scale", scale);
            if (cb != null) cb.onProgress(100, "超分完成，已保存到相册");
            return saved;
        } finally {
            engine.close();
        }
    }
}
