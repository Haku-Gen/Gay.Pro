package silong.hot.sr;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** 超分结果保存：MediaStore 相册/视频库 + 公共下载目录，兼容 Android 7~15。 */
public final class SrSave {
    private SrSave() {}

    public static JSONObject saveBitmap(Context ctx, Bitmap bmp, String displayName, boolean png) throws Exception {
        String mime = png ? "image/png" : "image/jpeg";
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME, displayName);
            v.put(MediaStore.Images.Media.MIME_TYPE, mime);
            v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/巳泷超分");
            v.put(MediaStore.Images.Media.IS_PENDING, 1);
            ContentResolver cr = ctx.getContentResolver();
            Uri uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            if (uri == null) throw new Exception("无法写入相册");
            OutputStream out = cr.openOutputStream(uri);
            if (out == null) throw new Exception("无法打开相册输出流");
            boolean ok = bmp.compress(png ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, 95, out);
            out.flush(); out.close();
            v.clear(); v.put(MediaStore.Images.Media.IS_PENDING, 0);
            cr.update(uri, v, null, null);
            if (!ok) throw new Exception("图片编码失败");
            File pub = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "巳泷超分");
            JSONObject r = new JSONObject();
            r.put("uri", uri.toString()); r.put("mime", mime); r.put("name", displayName);
            r.put("path", new File(pub, displayName).getAbsolutePath());
            r.put("width", bmp.getWidth()); r.put("height", bmp.getHeight());
            return r;
        }
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "巳泷超分");
        if (!dir.isDirectory()) dir.mkdirs();
        File out = new File(dir, displayName);
        FileOutputStream fo = new FileOutputStream(out);
        boolean ok = bmp.compress(png ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, 95, fo);
        fo.flush(); fo.close();
        if (!ok) throw new Exception("图片编码失败");
        MediaScannerConnection.scanFile(ctx, new String[]{out.getAbsolutePath()}, new String[]{mime}, null);
        JSONObject r = new JSONObject();
        r.put("uri", Uri.fromFile(out).toString()); r.put("mime", mime); r.put("name", displayName);
        r.put("path", out.getAbsolutePath()); r.put("width", bmp.getWidth()); r.put("height", bmp.getHeight());
        return r;
    }

    public static JSONObject saveVideoFile(Context ctx, File src, String displayName) throws Exception {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Video.Media.DISPLAY_NAME, displayName);
            v.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            v.put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/巳泷超分");
            v.put(MediaStore.Video.Media.IS_PENDING, 1);
            ContentResolver cr = ctx.getContentResolver();
            Uri uri = cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v);
            if (uri == null) throw new Exception("无法写入视频库");
            InputStream in = new FileInputStream(src);
            OutputStream out = cr.openOutputStream(uri);
            if (out == null) { in.close(); throw new Exception("无法打开视频库输出流"); }
            byte[] buf = new byte[65536]; int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.flush(); out.close(); in.close();
            v.clear(); v.put(MediaStore.Video.Media.IS_PENDING, 0);
            cr.update(uri, v, null, null);
            JSONObject r = new JSONObject();
            r.put("uri", uri.toString()); r.put("mime", "video/mp4"); r.put("name", displayName);
            r.put("path", src.getAbsolutePath()); r.put("size", src.length());
            return r;
        }
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "巳泷超分");
        if (!dir.isDirectory()) dir.mkdirs();
        File dst = new File(dir, displayName);
        copy(src, dst);
        MediaScannerConnection.scanFile(ctx, new String[]{dst.getAbsolutePath()}, new String[]{"video/mp4"}, null);
        JSONObject r = new JSONObject();
        r.put("uri", Uri.fromFile(dst).toString()); r.put("mime", "video/mp4"); r.put("name", displayName);
        r.put("path", dst.getAbsolutePath()); r.put("size", dst.length());
        return r;
    }

    public static JSONObject exportToDownloads(Context ctx, File src, String displayName) throws Exception {
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "巳泷超分");
        if (!dir.isDirectory()) dir.mkdirs();
        File dst = new File(dir, displayName);
        if (!src.getCanonicalPath().equals(dst.getCanonicalPath())) copy(src, dst);
        String mime = displayName.toLowerCase(java.util.Locale.US).endsWith(".png") ? "image/png"
                : (displayName.toLowerCase(java.util.Locale.US).endsWith(".jpg") || displayName.toLowerCase(java.util.Locale.US).endsWith(".jpeg")) ? "image/jpeg" : "video/mp4";
        MediaScannerConnection.scanFile(ctx, new String[]{dst.getAbsolutePath()}, new String[]{mime}, null);
        JSONObject r = new JSONObject();
        r.put("path", dst.getAbsolutePath()); r.put("name", displayName); r.put("size", dst.length());
        r.put("uri", Uri.fromFile(dst).toString());
        return r;
    }

    public static String fileToBase64(File f, int maxBytes) {
        try {
            long len = f.length();
            if (len <= 0 || len > maxBytes) return null;
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream bo = new ByteArrayOutputStream((int) len);
            byte[] buf = new byte[65536]; int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            return Base64.encodeToString(bo.toByteArray(), Base64.NO_WRAP);
        } catch (Throwable t) { return null; }
    }

    public static void copy(File src, File dst) throws Exception {
        FileInputStream in = new FileInputStream(src);
        FileOutputStream out = new FileOutputStream(dst);
        byte[] buf = new byte[65536]; int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        out.flush(); out.close(); in.close();
    }
}
