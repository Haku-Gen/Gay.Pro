package silong.gay;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.util.Base64;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;

/**
 * 11.3.0 实时屏幕共享服务：MediaProjection + VirtualDisplay + ImageReader，持续保留最新一帧 JPEG。
 * 支持系统录屏弹窗选择全屏或单个应用；APP 切后台/切到其他应用或游戏时仍持续采集。
 */
public class SilongScreenService extends Service {
    public static final String CHANNEL_ID = "silong_screen_share";
    public static final int NOTIFY_ID = 18890;

    private static volatile SilongScreenService sInstance;
    private static volatile byte[] sLatestJpeg;
    private static volatile long sLatestAt = 0L;
    private static volatile int sWidth = 0, sHeight = 0;
    private static volatile String sError = "";

    private MediaProjection projection;
    private VirtualDisplay virtualDisplay;
    private ImageReader imageReader;
    private HandlerThread workerThread;
    private Handler workerHandler;
    private long lastSaveAt = 0L;

    public static boolean isActive() { return sInstance != null && sLatestJpeg != null; }
    public static boolean isRunning() { return sInstance != null; }
    public static byte[] latestJpeg() { return sLatestJpeg; }
    public static long latestAt() { return sLatestAt; }
    public static int frameWidth() { return sWidth; }
    public static int frameHeight() { return sHeight; }
    public static String lastError() { return sError == null ? "" : sError; }

    public static String statusJson() {
        try {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("active", isActive());
            o.put("running", isRunning());
            o.put("w", sWidth);
            o.put("h", sHeight);
            o.put("ageMs", sLatestAt > 0 ? (System.currentTimeMillis() - sLatestAt) : -1);
            if (sError != null && !sError.isEmpty()) o.put("error", sError);
            return o.toString();
        } catch (Throwable t) { return "{\"active\":false,\"running\":false}"; }
    }

    public static String latestDataUrl() {
        byte[] jpg = sLatestJpeg;
        if (jpg == null || jpg.length == 0) return "";
        return "data:image/jpeg;base64," + Base64.encodeToString(jpg, Base64.NO_WRAP);
    }

    @Override public void onCreate() {
        super.onCreate();
        sInstance = this;
        sError = "";
        ensureChannel();
    }

    private void ensureChannel() {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                    NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "巳泷屏幕共享", NotificationManager.IMPORTANCE_LOW);
                    ch.setDescription("AI 实时看屏与操作其他应用时保持屏幕采集");
                    ch.setShowBadge(false);
                    nm.createNotificationChannel(ch);
                }
            }
        } catch (Throwable ignore) {}
    }

    private Notification buildNotification() {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) b = new Notification.Builder(this, CHANNEL_ID);
        else b = new Notification.Builder(this);
        b.setContentTitle("巳泷屏幕共享中")
                .setContentText("AI 正在实时看屏，可切到其他应用或游戏；回到酒馆可随时停止")
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setOngoing(true);
        if (Build.VERSION.SDK_INT >= 16) b.setPriority(Notification.PRIORITY_LOW);
        return b.build();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        try { startForeground(NOTIFY_ID, buildNotification()); } catch (Throwable ignore) {}
        if (intent != null) {
            int resultCode = intent.getIntExtra("resultCode", 0);
            Intent data = null;
            try { data = intent.getParcelableExtra("data"); } catch (Throwable ignore) {}
            if (resultCode != 0 && data != null) startProjection(resultCode, data);
            else if (projection == null && sLatestJpeg == null) sError = "缺少系统录屏授权";
        }
        return START_STICKY;
    }

    private void startProjection(int resultCode, Intent data) {
        try {
            releaseProjection();
            sLatestJpeg = null; sLatestAt = 0L; sError = "";
            MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            if (mpm == null) throw new RuntimeException("系统不支持屏幕录制");
            projection = mpm.getMediaProjection(resultCode, data);
            if (projection == null) throw new RuntimeException("系统未授予录屏权限");
            projection.registerCallback(new MediaProjection.Callback() {
                @Override public void onStop() {
                    try { releaseProjection(); } catch (Throwable ignore) {}
                }
            }, new Handler(getMainLooper()));

            DisplayMetrics dm = getResources().getDisplayMetrics();
            int realW = dm.widthPixels > 0 ? dm.widthPixels : 1080;
            int realH = dm.heightPixels > 0 ? dm.heightPixels : 1920;
            // 控制实时帧尺寸，既清晰又足够快（最长边 960）
            float scale = Math.min(1f, 960f / Math.max(realW, realH));
            final int w = Math.max(240, Math.round(realW * scale));
            final int h = Math.max(240, Math.round(realH * scale));
            final int density = dm.densityDpi > 0 ? dm.densityDpi : 320;
            sWidth = w; sHeight = h;

            workerThread = new HandlerThread("silong-screen");
            workerThread.start();
            workerHandler = new Handler(workerThread.getLooper());
            imageReader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2);
            imageReader.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
                @Override public void onImageAvailable(ImageReader reader) {
                    Image image = null;
                    try {
                        image = reader.acquireLatestImage();
                        if (image == null) return;
                        long now = System.currentTimeMillis();
                        // 约 3 帧/秒足够实时看屏，避免高刷屏把 CPU 拉满
                        if (now - lastSaveAt < 280L) return;
                        lastSaveAt = now;
                        ByteBuffer buffer = image.getPlanes()[0].getBuffer();
                        int pixelStride = image.getPlanes()[0].getPixelStride();
                        int rowStride = image.getPlanes()[0].getRowStride();
                        int rowPadding = rowStride - pixelStride * w;
                        int bw = w + Math.max(0, rowPadding / Math.max(1, pixelStride));
                        Bitmap raw = Bitmap.createBitmap(bw, h, Bitmap.Config.ARGB_8888);
                        raw.copyPixelsFromBuffer(buffer);
                        Bitmap crop = Bitmap.createBitmap(raw, 0, 0, Math.min(w, raw.getWidth()), Math.min(h, raw.getHeight()));
                        ByteArrayOutputStream bos = new ByteArrayOutputStream();
                        crop.compress(Bitmap.CompressFormat.JPEG, 68, bos);
                        sLatestJpeg = bos.toByteArray();
                        sLatestAt = System.currentTimeMillis();
                        sError = "";
                        try { raw.recycle(); } catch (Throwable ignore) {}
                        try { if (crop != raw) crop.recycle(); } catch (Throwable ignore) {}
                    } catch (Throwable t) {
                        sError = String.valueOf(t.getMessage());
                    } finally {
                        try { if (image != null) image.close(); } catch (Throwable ignore) {}
                    }
                }
            }, workerHandler);
            virtualDisplay = projection.createVirtualDisplay("silong-screen",
                    w, h, density,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    imageReader.getSurface(), null, workerHandler);
            if (virtualDisplay == null) throw new RuntimeException("创建虚拟屏幕失败");
        } catch (Throwable t) {
            sError = String.valueOf(t.getMessage() == null ? "屏幕共享启动失败" : t.getMessage());
            try { releaseProjection(); } catch (Throwable ignore) {}
        }
    }

    private void releaseProjection() {
        try { if (virtualDisplay != null) virtualDisplay.release(); } catch (Throwable ignore) {}
        virtualDisplay = null;
        try { if (imageReader != null) imageReader.close(); } catch (Throwable ignore) {}
        imageReader = null;
        try { if (projection != null) projection.stop(); } catch (Throwable ignore) {}
        projection = null;
        try { if (workerThread != null) workerThread.quitSafely(); } catch (Throwable ignore) {}
        workerThread = null; workerHandler = null;
    }

    @Override public void onTaskRemoved(Intent rootIntent) {
        // 切后台/划掉任务也不停止共享，直到用户在酒馆里点停止或系统回收前台服务
        super.onTaskRemoved(rootIntent);
    }

    @Override public void onDestroy() {
        sInstance = null;
        releaseProjection();
        sLatestJpeg = null;
        try { stopForeground(true); } catch (Throwable ignore) {}
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
