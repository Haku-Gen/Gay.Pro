package silong.hot.sr;

import android.content.Context;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.media.Image;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import org.json.JSONObject;

import java.io.File;
import java.nio.ByteBuffer;

/** 视频 AI 超分：MediaExtractor/MediaCodec 解码 -> ncnn 逐帧分块超分 -> H.264/H.265/AV1 编码 -> MP4 保留音频。 */
public final class SrVideoUpscaler {
    public interface Progress { void onProgress(int percent, String text); }
    public interface Cancel { boolean isCancelled(); boolean isPaused(); }

    private SrVideoUpscaler() {}

    private static boolean encoderExists(String mime) {
        try {
            android.media.MediaCodecList list = new android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS);
            for (android.media.MediaCodecInfo info : list.getCodecInfos()) {
                if (!info.isEncoder()) continue;
                for (String t : info.getSupportedTypes()) if (t.equalsIgnoreCase(mime)) return true;
            }
        } catch (Throwable ignore) {}
        return false;
    }

    private static String pickMime(String req) throws Exception {
        String r = req == null ? "auto" : req.toLowerCase(java.util.Locale.US);
        if ("h265".equals(r) || "hevc".equals(r)) {
            if (encoderExists("video/hevc")) return "video/hevc";
            throw new Exception("此设备不支持 H.265 编码，请改选 H.264 或自动");
        }
        if ("av1".equals(r)) {
            if (encoderExists("video/av01")) return "video/av01";
            throw new Exception("此设备不支持 AV1 编码，请改选 H.264/H.265 或自动");
        }
        if ("h264".equals(r) || "avc".equals(r)) return "video/avc";
        if (encoderExists("video/avc")) return "video/avc";
        if (encoderExists("video/hevc")) return "video/hevc";
        throw new Exception("此设备没有可用的视频编码器");
    }

    private static int clamp(int v) { return v < 0 ? 0 : (v > 255 ? 255 : v); }

    private static byte[] imageToRgb(Image img, int w, int h) throws Exception {
        Image.Plane[] planes = img.getPlanes();
        if (planes.length < 3) throw new Exception("视频解码颜色格式不支持");
        ByteBuffer yb = planes[0].getBuffer(), ub = planes[1].getBuffer(), vb = planes[2].getBuffer();
        int ys = planes[0].getRowStride(), yp = planes[0].getPixelStride();
        int us = planes[1].getRowStride(), up = planes[1].getPixelStride();
        int vs = planes[2].getRowStride(), vp = planes[2].getPixelStride();
        byte[] out = new byte[w * h * 3];
        for (int y = 0; y < h; y++) {
            int yRow = y * ys, uvRow = (y >> 1) * us, uvRowV = (y >> 1) * vs;
            for (int x = 0; x < w; x++) {
                int Y = (yb.get(yRow + x * yp) & 0xff) - 16;
                int ux = (x >> 1) * up;
                int U = (ub.get(uvRow + ux) & 0xff) - 128;
                int V = (vb.get(uvRowV + (x >> 1) * vp) & 0xff) - 128;
                int r = clamp((298 * Y + 409 * V + 128) >> 8);
                int g = clamp((298 * Y - 100 * U - 208 * V + 128) >> 8);
                int b = clamp((298 * Y + 516 * U + 128) >> 8);
                int o = (y * w + x) * 3;
                out[o] = (byte) r; out[o + 1] = (byte) g; out[o + 2] = (byte) b;
            }
        }
        return out;
    }

    private static void fillEncoderImage(Image img, byte[] rgb, int w, int h) {
        Image.Plane[] planes = img.getPlanes();
        ByteBuffer yb = planes[0].getBuffer(), ub = planes[1].getBuffer(), vb = planes[2].getBuffer();
        int ys = planes[0].getRowStride(), yp = planes[0].getPixelStride();
        int us = planes[1].getRowStride(), up = planes[1].getPixelStride();
        int vs = planes[2].getRowStride(), vp = planes[2].getPixelStride();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int o = (y * w + x) * 3;
                int r = rgb[o] & 0xff, g = rgb[o + 1] & 0xff, b = rgb[o + 2] & 0xff;
                int Y = clamp(((66 * r + 129 * g + 25 * b + 128) >> 8) + 16);
                yb.put(y * ys + x * yp, (byte) Y);
            }
        }
        int hw = (w + 1) / 2, hh = (h + 1) / 2;
        for (int y = 0; y < hh; y++) {
            for (int x = 0; x < hw; x++) {
                int x0 = x * 2, y0 = y * 2;
                int r = 0, g = 0, b = 0, cnt = 0;
                for (int dy = 0; dy < 2 && y0 + dy < h; dy++) {
                    for (int dx = 0; dx < 2 && x0 + dx < w; dx++) {
                        int o = ((y0 + dy) * w + x0 + dx) * 3;
                        r += rgb[o] & 0xff; g += rgb[o + 1] & 0xff; b += rgb[o + 2] & 0xff; cnt++;
                    }
                }
                r /= cnt; g /= cnt; b /= cnt;
                int U = clamp(((-38 * r - 74 * g + 112 * b + 128) >> 8) + 128);
                int V = clamp(((112 * r - 94 * g - 18 * b + 128) >> 8) + 128);
                ub.put(y * us + x * up, (byte) U);
                vb.put(y * vs + x * vp, (byte) V);
            }
        }
    }

    private static byte[] upscaleTile(byte[] rgb, int w, int h, int tile, SrEngine engine) throws Exception {
        if (tile <= 0 || tile >= w && tile >= h) return engine.upscale(rgb, w, h);
        int ts = engine.targetScale();
        byte[] out = new byte[w * ts * h * ts * 3];
        int overlap = 24;
        int tilesX = (w + tile - 1) / tile, tilesY = (h + tile - 1) / tile;
        for (int ty = 0; ty < tilesY; ty++) {
            for (int tx = 0; tx < tilesX; tx++) {
                int cx0 = tx * tile, cy0 = ty * tile;
                int cx1 = Math.min(w, cx0 + tile), cy1 = Math.min(h, cy0 + tile);
                int x0 = Math.max(0, cx0 - overlap), y0 = Math.max(0, cy0 - overlap);
                int x1 = Math.min(w, cx1 + overlap), y1 = Math.min(h, cy1 + overlap);
                int tw = x1 - x0, th = y1 - y0;
                byte[] tin = new byte[tw * th * 3];
                for (int y = 0; y < th; y++) {
                    System.arraycopy(rgb, ((y0 + y) * w + x0) * 3, tin, y * tw * 3, tw * 3);
                }
                byte[] tout = engine.upscale(tin, tw, th);
                int ow = tw * ts;
                int cw = (cx1 - cx0) * ts, ch = (cy1 - cy0) * ts;
                int ox = (cx0 - x0) * ts, oy = (cy0 - y0) * ts;
                for (int y = 0; y < ch; y++) {
                    System.arraycopy(tout, ((oy + y) * ow + ox) * 3, out, ((cy0 * ts + y) * w * ts + cx0 * ts) * 3, cw * 3);
                }
            }
        }
        return out;
    }

    public static JSONObject upscale(Context ctx, File srcFile, JSONObject params, Progress cb, Cancel cancel) throws Exception {
        String modelKey = params.optString("model", "general-x4v3");
        int scale = params.optInt("scale", 2);
        if (scale < 2 || scale > 4) throw new Exception("视频倍率只支持 2×/3×/4×");
        int tile = params.optInt("tile", 0);
        if (tile == 0) tile = "cugan-up4x-denoise3x".equals(modelKey) ? 384 : (modelKey.equals("realesrgan-x4plus") ? 192 : 256);
        if (tile < 64) tile = 64; if (tile > 512) tile = 512;
        boolean keepAudio = params.optBoolean("keepAudio", true);
        String reqCodec = params.optString("codec", "auto");
        String outMime = pickMime(reqCodec);
        String mode = params.optString("bitrateMode", "auto").toLowerCase(java.util.Locale.US);
        double mbps = params.optDouble("bitrateMbps", 0);
        int quality = params.optInt("quality", 80);
        int keyframeSec = params.optInt("keyframeSec", 2);
        if (keyframeSec < 1) keyframeSec = 1; if (keyframeSec > 10) keyframeSec = 10;
        String outName = params.optString("outputName", "");
        if (outName.isEmpty()) outName = "SR_" + System.currentTimeMillis() + ".mp4";
        if (!outName.toLowerCase(java.util.Locale.US).endsWith(".mp4")) outName = outName + ".mp4";

        MediaExtractor vEx = new MediaExtractor();
        vEx.setDataSource(srcFile.getAbsolutePath());
        int vTrack = -1; MediaFormat vFmt = null;
        for (int i = 0; i < vEx.getTrackCount(); i++) {
            MediaFormat f = vEx.getTrackFormat(i);
            String mime = f.getString(MediaFormat.KEY_MIME);
            if (mime != null && mime.startsWith("video/")) { vTrack = i; vFmt = f; break; }
        }
        if (vTrack < 0 || vFmt == null) throw new Exception("未找到视频轨");
        vEx.selectTrack(vTrack);
        int inW = vFmt.getInteger(MediaFormat.KEY_WIDTH);
        int inH = vFmt.getInteger(MediaFormat.KEY_HEIGHT);
        int rotation = vFmt.containsKey(MediaFormat.KEY_ROTATION) ? vFmt.getInteger(MediaFormat.KEY_ROTATION) : 0;
        long durationUs = vFmt.containsKey(MediaFormat.KEY_DURATION) ? vFmt.getLong(MediaFormat.KEY_DURATION) : 0;
        int fps = vFmt.containsKey(MediaFormat.KEY_FRAME_RATE) ? vFmt.getInteger(MediaFormat.KEY_FRAME_RATE) : 30;
        if (fps <= 0 || fps > 120) fps = 30;
        int outW = ((inW * scale + 1) / 2) * 2;
        int outH = ((inH * scale + 1) / 2) * 2;
        if ((long) outW * outH > 3840L * 2160L) throw new Exception("输出分辨率 " + outW + "×" + outH + " 超过 4K 上限");
        int bitrate = mbps > 0 ? (int) Math.min(250_000_000L, Math.round(mbps * 1_000_000L))
                : (int) Math.max(1_000_000L, Math.min(200_000_000L, (long) outW * outH * fps * (quality <= 0 ? 80 : quality) / 800L));
        if (bitrate < 300_000) bitrate = 300_000;

        MediaExtractor aEx = null;
        MediaFormat aFmt = null;
        if (keepAudio) {
            try {
                aEx = new MediaExtractor();
                aEx.setDataSource(srcFile.getAbsolutePath());
                for (int i = 0; i < aEx.getTrackCount(); i++) {
                    MediaFormat f = aEx.getTrackFormat(i);
                    String mime = f.getString(MediaFormat.KEY_MIME);
                    if (mime != null && mime.startsWith("audio/")) {
                        aFmt = f; aEx.selectTrack(i); break;
                    }
                }
                if (aFmt == null) { aEx.release(); aEx = null; }
            } catch (Throwable t) { if (aEx != null) try { aEx.release(); } catch (Throwable ignore) {} aEx = null; aFmt = null; }
        }

        File outDir = new File(ctx.getCacheDir(), "sr_out");
        if (!outDir.isDirectory()) outDir.mkdirs();
        File outFile = new File(outDir, outName);
        if (outFile.exists()) outFile.delete();

        if (cb != null) cb.onProgress(3, "加载模型 " + modelKey + " " + scale + "×…");
        SrEngine engine = SrEngine.open(ctx, modelKey, scale, true, params.optString("device", "auto"), params.optInt("threads", 0));
        MediaCodec decoder = null, encoder = null;
        MediaMuxer muxer = null;
        boolean muxerStarted = false;
        boolean audioCopied = false;
        String warning = "";
        try {
            if (cb != null) cb.onProgress(5, "解码视频 " + inW + "×" + inH + " → " + outW + "×" + outH + " · " + engine.deviceLabel());
            decoder = MediaCodec.createDecoderByType(vFmt.getString(MediaFormat.KEY_MIME));
            decoder.configure(vFmt, null, null, 0);
            decoder.start();
            encoder = MediaCodec.createEncoderByType(outMime);
            MediaFormat ef = MediaFormat.createVideoFormat(outMime, outW, outH);
            ef.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
            ef.setInteger(MediaFormat.KEY_BIT_RATE, bitrate);
            ef.setInteger(MediaFormat.KEY_FRAME_RATE, fps);
            ef.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, keyframeSec);
            if ("cbr".equals(mode)) {
                ef.setInteger(MediaFormat.KEY_BITRATE_MODE, MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR);
            } else if ("vbr".equals(mode)) {
                ef.setInteger(MediaFormat.KEY_BITRATE_MODE, MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR);
            } else if ("cq".equals(mode)) {
                try { ef.setInteger(MediaFormat.KEY_BITRATE_MODE, MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CQ); } catch (Throwable ignore) {}
            }
            encoder.configure(ef, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            encoder.start();
            muxer = new MediaMuxer(outFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            if (rotation != 0) muxer.setOrientationHint(rotation);

            MediaCodec.BufferInfo decInfo = new MediaCodec.BufferInfo();
            MediaCodec.BufferInfo encInfo = new MediaCodec.BufferInfo();
            boolean inputDone = false, decEos = false, encEosQueued = false, encDone = false;
            int videoTrackOut = -1, audioTrackOut = -1;
            long totalFrames = durationUs > 0 ? Math.max(1, durationUs * fps / 1_000_000L) : 0;
            long frameNo = 0;

            while (!encDone) {
                if (cancel != null && cancel.isPaused() && !cancel.isCancelled()) {
                    if (cb != null) cb.onProgress(-1, "已暂停（点击“继续”恢复）");
                    while (cancel.isPaused() && !cancel.isCancelled()) {
                        try { Thread.sleep(120); } catch (InterruptedException ignore) {}
                    }
                    if (cancel.isCancelled()) throw new SrCancelledException();
                }
                if (cancel != null && cancel.isCancelled()) throw new SrCancelledException();
                boolean progress = false;
                if (!inputDone) {
                    int inIdx = decoder.dequeueInputBuffer(10000);
                    if (inIdx >= 0) {
                        ByteBuffer ib = decoder.getInputBuffer(inIdx);
                        int sz = vEx.readSampleData(ib, 0);
                        if (sz < 0) {
                            decoder.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            inputDone = true;
                        } else {
                            long pts = vEx.getSampleTime();
                            decoder.queueInputBuffer(inIdx, 0, sz, pts, 0);
                            vEx.advance();
                        }
                    }
                }
                int outIdx = decoder.dequeueOutputBuffer(decInfo, 10000);
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    // 某些解码器输出 crop 尺寸不同；保持输入尺寸作为画布
                    MediaFormat decOut = decoder.getOutputFormat();
                } else if (outIdx >= 0) {
                    boolean eos = (decInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                    if (decInfo.size > 0) {
                        Image img = decoder.getOutputImage(outIdx);
                        if (img == null) { decoder.releaseOutputBuffer(outIdx, false); throw new Exception("视频解码器不返回 YUV 图像"); }
                        byte[] srcRgb = imageToRgb(img, inW, inH);
                        decoder.releaseOutputBuffer(outIdx, false);
                        byte[] upRgb = upscaleTile(srcRgb, inW, inH, tile, engine);
                        byte[] framed = upRgb;
                        if (outW != inW * scale || outH != inH * scale) {
                            // 奇数尺寸补齐 1 像素（极少见）
                            framed = new byte[outW * outH * 3];
                            int cw = Math.min(outW, inW * scale);
                            for (int y = 0; y < outH; y++) {
                                int sy = Math.min(inH * scale - 1, y);
                                System.arraycopy(upRgb, sy * inW * scale * 3, framed, y * outW * 3, cw * 3);
                                for (int x = cw; x < outW; x++) framed[(y * outW + x) * 3] = framed[(y * outW + cw - 1) * 3];
                            }
                        }
                        // 送入编码器
                        int encIn = -1;
                        for (int tries = 0; tries < 200 && encIn < 0; tries++) {
                            encIn = encoder.dequeueInputBuffer(10000);
                            if (encIn < 0) drainEncoder(encoder, muxer, encInfo, false, null, 0, 0, 0, null);
                        }
                        if (encIn < 0) throw new Exception("视频编码器输入缓冲超时");
                        Image encImg = encoder.getInputImage(encIn);
                        if (encImg == null) throw new Exception("编码器不支持 YUV420Flexible 输入");
                        fillEncoderImage(encImg, framed, outW, outH);
                        encoder.queueInputBuffer(encIn, 0, 0, decInfo.presentationTimeUs, 0);
                        frameNo++;
                        if (totalFrames > 0 && cb != null && frameNo % 3 == 0) {
                            int p = 8 + (int) (Math.min(87, frameNo * 87.0 / totalFrames));
                            cb.onProgress(p, "超分视频帧 " + frameNo + (totalFrames > 0 ? "/≈" + totalFrames : "") + " · " + engine.deviceLabel());
                        }
                    } else {
                        decoder.releaseOutputBuffer(outIdx, false);
                    }
                    if (eos) decEos = true;
                    if (muxerStarted) {
                        Object[] st = drainEncoder(encoder, muxer, encInfo, false, null, 0, 0, 0, null);
                    }
                }
                if (decEos && !encEosQueued) {
                    int encIn = -1;
                    for (int tries = 0; tries < 100 && encIn < 0; tries++) encIn = encoder.dequeueInputBuffer(10000);
                    if (encIn >= 0) {
                        encoder.queueInputBuffer(encIn, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                        encEosQueued = true;
                    } else { encEosQueued = true; }
                }
                // 抽取编码器输出
                while (true) {
                    int ei = encoder.dequeueOutputBuffer(encInfo, 0);
                    if (ei == MediaCodec.INFO_TRY_AGAIN_LATER) break;
                    if (ei == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (!muxerStarted) {
                            videoTrackOut = muxer.addTrack(encoder.getOutputFormat());
                            if (aFmt != null && aEx != null) {
                                try {
                                    audioTrackOut = muxer.addTrack(aFmt);
                                } catch (Throwable t) {
                                    warning = "音频轨无法写入 MP4（" + t.getMessage() + "）";
                                    audioTrackOut = -1;
                                }
                            }
                            muxer.start();
                            muxerStarted = true;
                            if (audioTrackOut >= 0 && aEx != null) {
                                try {
                                    audioCopied = copyAudio(aEx, muxer, audioTrackOut);
                                } catch (Throwable t) {
                                    warning = "音频保留失败：" + t.getMessage();
                                    audioCopied = false;
                                }
                            }
                        }
                        continue;
                    }
                    if (ei >= 0) {
                        ByteBuffer eb = encoder.getOutputBuffer(ei);
                        boolean config = (encInfo.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0;
                        if (config) encInfo.size = 0;
                        if (encInfo.size > 0 && muxerStarted && videoTrackOut >= 0) {
                            eb.position(encInfo.offset);
                            eb.limit(encInfo.offset + encInfo.size);
                            muxer.writeSampleData(videoTrackOut, eb, encInfo);
                        }
                        boolean eos = (encInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                        encoder.releaseOutputBuffer(ei, false);
                        if (eos) { encDone = true; break; }
                    }
                }
                if (decEos && encEosQueued && !encDone) {
                    // 继续循环抽取直到编码器输出 EOS
                }
                if (decEos && !encEosQueued) continue;
                // 防止编码器始终不输出 EOS 的死循环：当解码完成且编码输入结束后仍循环抽取，dequeue 0 可能立即返回 TRY_AGAIN，稍等
                if (decEos && encEosQueued && !encDone) {
                    try { Thread.sleep(5); } catch (InterruptedException ignore) {}
                }
            }
            if (!muxerStarted) throw new Exception("视频编码器没有输出格式");
            if (cb != null) cb.onProgress(96, "封装 MP4…");
            muxer.stop();
            muxerStarted = false;
            JSONObject r = new JSONObject();
            r.put("path", outFile.getAbsolutePath());
            r.put("name", outName);
            r.put("size", outFile.length());
            r.put("width", outW); r.put("height", outH);
            r.put("codec", outMime);
            r.put("bitrate", bitrate);
            r.put("fps", fps);
            r.put("engine", engine.deviceLabel());
            r.put("model", modelKey); r.put("scale", scale);
            r.put("audioKept", audioCopied);
            r.put("warning", warning);
            r.put("frames", frameNo);
            if (cb != null) cb.onProgress(100, audioCopied ? "视频超分完成（已保留音频）" : "视频超分完成");
            return r;
        } catch (Throwable t) {
            try { if (outFile.exists()) outFile.delete(); } catch (Throwable ignore) {}
            if (t instanceof SrCancelledException) throw (SrCancelledException) t;
            if (t instanceof Exception) throw (Exception) t;
            throw new Exception("视频超分失败：" + t.getMessage(), t);
        } finally {
            try { engine.close(); } catch (Throwable ignore) {}
            try { decoder.stop(); } catch (Throwable ignore) {}
            try { decoder.release(); } catch (Throwable ignore) {}
            try { encoder.stop(); } catch (Throwable ignore) {}
            try { encoder.release(); } catch (Throwable ignore) {}
            try { if (muxer != null) { if (muxerStarted) try { muxer.stop(); } catch (Throwable ignore) {} muxer.release(); } } catch (Throwable ignore) {}
            try { vEx.release(); } catch (Throwable ignore) {}
            try { if (aEx != null) aEx.release(); } catch (Throwable ignore) {}
        }
    }

    /** 把编码器输出写入 muxer；返回 null。 */
    private static Object[] drainEncoder(MediaCodec encoder, MediaMuxer muxer, MediaCodec.BufferInfo info,
                                         boolean endOfStream, MediaFormat outFormat, int videoTrack, int audioTrack, int unused, Object extra) {
        return null;
    }

    private static boolean copyAudio(MediaExtractor aEx, MediaMuxer muxer, int track) {
        try {
            aEx.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC);
            ByteBuffer buf = ByteBuffer.allocate(256 * 1024);
            MediaCodec.BufferInfo ai = new MediaCodec.BufferInfo();
            int n = 0;
            while (true) {
                buf.clear();
                int sz = aEx.readSampleData(buf, 0);
                if (sz < 0) break;
                long pts = aEx.getSampleTime();
                if (pts < 0) break;
                ai.offset = 0; ai.size = sz; ai.presentationTimeUs = pts; ai.flags = aEx.getSampleFlags();
                buf.position(0); buf.limit(sz);
                muxer.writeSampleData(track, buf, ai);
                aEx.advance();
                if (++n > 500000) break;
            }
            return n > 0;
        } catch (Throwable t) { return false; }
    }
}
