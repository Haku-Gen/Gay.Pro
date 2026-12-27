package silong.gay.accel;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.nekohasekai.libbox.CommandServer;
import io.nekohasekai.libbox.CommandServerHandler;
import io.nekohasekai.libbox.Libbox;
import io.nekohasekai.libbox.OverrideOptions;
import io.nekohasekai.libbox.SetupOptions;
import io.nekohasekai.libbox.SystemProxyStatus;

/** 内置加速器 VPN 服务：libbox (sing-box 1.14) + VpnService 全局 tun。 */
public class SilongVpnService extends android.net.VpnService {
    public static final String ACTION_START = "silong.gay.accel.action.START";
    public static final String ACTION_STOP = "silong.gay.accel.action.STOP";
    public static final String EXTRA_CONFIG = "config";
    public static final String EXTRA_TAG = "tag";

    public static final String ST_IDLE = "idle";
    public static final String ST_PREPARING = "preparing";
    public static final String ST_STARTING = "starting";
    public static final String ST_RUNNING = "running";
    public static final String ST_STOPPING = "stopping";
    public static final String ST_ERROR = "error";

    private static final String CHANNEL_ID = "silong_accel";
    private static final int NOTIFY_ID = 10600;
    public static final String LOCAL_PROXY_URL = "http://127.0.0.1:20808";

    private static volatile String sStatus = ST_IDLE;
    private static volatile String sError = "";
    private static volatile String sActiveTag = "";

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Object serverLock = new Object();
    private CommandServer server;
    private AccelPlatform platform;
    private ParcelFileDescriptor tunFd;
    private volatile boolean destroyed = false;
    private volatile boolean running = false;
    private volatile boolean foregroundStarted = false;

    public static String getStatus() { return sStatus; }
    public static String getError() { return sError; }
    public static String getActiveTag() { return sActiveTag; }
    public static boolean isActive() { return ST_RUNNING.equals(sStatus) || ST_STARTING.equals(sStatus) || ST_PREPARING.equals(sStatus); }

    public static void startAccel(Context c, String config, String tag) {
        if (c == null) return;
        try {
            Intent i = new Intent(c, SilongVpnService.class);
            i.setAction(ACTION_START);
            i.putExtra(EXTRA_CONFIG, config);
            i.putExtra(EXTRA_TAG, tag == null ? "" : tag);
            sError = "";
            try {
                c.startService(i);
            } catch (Throwable se) {
                AccelLog.log(c, "startService failed, fallback startForegroundService: " + se);
                if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
                else throw se;
            }
        } catch (Throwable t) {
            sStatus = ST_ERROR;
            sError = "无法启动 VPN 服务：" + String.valueOf(t.getMessage());
            AccelLog.logStack(c, "startAccel", t);
        }
    }

    public static void stopAccel(Context c) {
        if (c == null) return;
        try {
            Intent i = new Intent(c, SilongVpnService.class);
            i.setAction(ACTION_STOP);
            c.startService(i);
        } catch (Throwable t) {
            try { c.stopService(new Intent(c, SilongVpnService.class)); } catch (Throwable ignore) {}
        }
    }

    @Override public void onCreate() {
        super.onCreate();
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26 && nm != null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "巳泷加速器", NotificationManager.IMPORTANCE_LOW);
                ch.setDescription("内置加速器连接状态");
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
        } catch (Throwable t) {
            AccelLog.logStack(this, "onCreate", t);
        }
    }

    @Override public IBinder onBind(Intent intent) {
        return super.onBind(intent);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            String action = intent == null ? null : intent.getAction();
            if (ACTION_STOP.equals(action)) {
                sStatus = ST_STOPPING;
                try {
                    worker.submit(new Runnable() {
                        @Override public void run() {
                            try { stopInternal(); } catch (Throwable ignore) {}
                            stopForegroundCompat();
                            stopSelf();
                        }
                    });
                } catch (Throwable t) {
                    stopInternal();
                    stopForegroundCompat();
                    stopSelf();
                }
                return START_NOT_STICKY;
            }
            if (ACTION_START.equals(action) || intent != null) {
                final String config = intent == null ? null : (intent.hasExtra(EXTRA_CONFIG) ? intent.getStringExtra(EXTRA_CONFIG) : null);
                final String tag = intent != null && intent.hasExtra(EXTRA_TAG) ? intent.getStringExtra(EXTRA_TAG) : "";
                if (config == null || config.length() < 10) {
                    sStatus = ST_ERROR;
                    sError = "缺少加速配置";
                    return START_NOT_STICKY;
                }
                sStatus = ST_PREPARING;
                sError = "";
                startForegroundCompat("正在准备加速…", tag);
                try {
                    worker.submit(new Runnable() {
                        @Override public void run() {
                            try {
                                startInternal(config, tag);
                            } catch (Throwable t) {
                                String msg = t.getMessage();
                                if (msg == null || msg.length() == 0) msg = t.getClass().getSimpleName();
                                sError = msg;
                                sStatus = ST_ERROR;
                                AccelLog.logStack(SilongVpnService.this, "startInternal", t);
                                try { stopInternal(); } catch (Throwable ignore) {}
                                setProxyEnabled(false);
                                updateNotification("启动失败：" + msg, tag);
                                stopForegroundCompat();
                                stopSelf();
                            }
                        }
                    });
                } catch (Throwable t) {
                    sStatus = ST_ERROR;
                    sError = "无法创建连接线程：" + String.valueOf(t.getMessage());
                    AccelLog.logStack(this, "submit", t);
                    stopForegroundCompat();
                    stopSelf();
                }
                return START_NOT_STICKY;
            }
        } catch (Throwable t) {
            sStatus = ST_ERROR;
            sError = "VPN 服务启动异常：" + String.valueOf(t.getMessage());
            AccelLog.logStack(this, "onStartCommand", t);
        }
        return START_NOT_STICKY;
    }

    private void startInternal(String config, String tag) throws Exception {
        sStatus = ST_STARTING;
        AccelLog.log(this, "startInternal begin, tag=" + tag);
        stopInternal();
        if (destroyed) return;

        File base = new File(getFilesDir(), "libbox");
        File tmp = new File(base, "tmp");
        if (!base.exists() && !base.mkdirs()) throw new Exception("无法创建 libbox 目录");
        if (!tmp.exists() && !tmp.mkdirs()) throw new Exception("无法创建临时目录");
        SetupOptions setup = new SetupOptions();
        setup.setBasePath(base.getAbsolutePath());
        setup.setWorkingPath(base.getAbsolutePath());
        setup.setTempPath(tmp.getAbsolutePath());
        setup.setFixAndroidStack(Build.VERSION.SDK_INT >= 28 || (Build.VERSION.SDK_INT >= 24 && Build.VERSION.SDK_INT <= 25));
        setup.setDebug(false);
        setup.setCrashReportSource("Application");
        setup.setAppVersion("10.6.3");
        Libbox.setup(setup);

        final AccelPlatform p = new AccelPlatform(this);
        CommandServerHandler handler = new CommandServerHandler() {
            @Override public int connectSSHAgent() { return -1; }
            @Override public SystemProxyStatus getSystemProxyStatus() {
                SystemProxyStatus st = new SystemProxyStatus();
                st.setAvailable(false);
                st.setEnabled(false);
                return st;
            }
            @Override public void serviceReload() {}
            @Override public void serviceStop() {
                sStatus = ST_STOPPING;
                try {
                    worker.submit(new Runnable() {
                        @Override public void run() {
                            try { stopInternal(); } catch (Throwable ignore) {}
                            stopForegroundCompat();
                            stopSelf();
                        }
                    });
                } catch (Throwable t) {
                    stopInternal();
                    stopForegroundCompat();
                    stopSelf();
                }
            }
            @Override public void setSystemProxyEnabled(boolean enabled) {}
            @Override public void triggerNativeCrash() {}
            @Override public void writeDebugMessage(String message) {
                AccelLog.log(SilongVpnService.this, "libbox: " + message);
            }
        };

        CommandServer cs = new CommandServer(handler, p);
        synchronized (serverLock) {
            platform = p;
            server = cs;
        }
        try {
            cs.start();
            AccelLog.log(this, "CommandServer started");
            // 与官方流程一致：先注册系统默认网络监听，再让 libbox 注册自己的 listener
            p.startDefaultNetworkMonitor();
            cs.startOrReloadService(config, new OverrideOptions());
        } catch (Throwable t) {
            AccelLog.logStack(this, "startOrReloadService", t);
            throw (t instanceof Exception) ? (Exception) t : new Exception(String.valueOf(t.getMessage()));
        }
        running = true;
        sActiveTag = tag == null ? "" : tag;
        sError = "";
        sStatus = ST_RUNNING;
        setProxyEnabled(true);
        AccelLog.log(this, "VPN running tag=" + tag);
        updateNotification("已连接 · " + displayTag(tag), tag);
    }

    private static void setProxyEnabled(boolean on) {
        try {
            Class<?> c = Class.forName("silong.gay.TempoRuntime");
            if (on) c.getMethod("setProxy", String.class).invoke(null, LOCAL_PROXY_URL);
            else c.getMethod("clear").invoke(null);
        } catch (Throwable ignore) {}
    }

    private void stopInternal() {
        running = false;
        setProxyEnabled(false);
        CommandServer cs;
        AccelPlatform p;
        synchronized (serverLock) {
            cs = server; server = null;
            p = platform; platform = null;
        }
        if (cs != null) {
            try { cs.closeService(); } catch (Throwable ignore) {}
            try { cs.close(); } catch (Throwable ignore) {}
        }
        if (p != null) {
            try { p.stop(); } catch (Throwable ignore) {}
        }
        synchronized (serverLock) {
            if (tunFd != null) {
                try { tunFd.close(); } catch (Throwable ignore) {}
                tunFd = null;
            }
        }
        if (!ST_ERROR.equals(sStatus)) sStatus = ST_IDLE;
    }

    public void setTunFd(ParcelFileDescriptor pfd) {
        synchronized (serverLock) {
            if (tunFd != null && tunFd != pfd) {
                try { tunFd.close(); } catch (Throwable ignore) {}
            }
            tunFd = pfd;
        }
    }

    public void protectSocket(int fd) {
        try { protect(fd); } catch (Throwable ignore) {}
    }

    @Override public void onRevoke() {
        sStatus = ST_STOPPING;
        try {
            worker.submit(new Runnable() {
                @Override public void run() {
                    try { stopInternal(); } catch (Throwable ignore) {}
                    stopForegroundCompat();
                    stopSelf();
                }
            });
        } catch (Throwable ignore) {
            stopInternal();
            stopForegroundCompat();
            stopSelf();
        }
        super.onRevoke();
    }

    @Override public void onDestroy() {
        destroyed = true;
        try { stopInternal(); } catch (Throwable ignore) {}
        stopForegroundCompat();
        try { worker.shutdownNow(); } catch (Throwable ignore) {}
        super.onDestroy();
    }

    private Notification buildNotification(String title, String tag) {
        Intent open = new Intent(this, AcceleratorActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) piFlags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent content = PendingIntent.getActivity(this, 0, open, piFlags);

        Intent stop = new Intent(this, SilongVpnService.class);
        stop.setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(this, 1, stop, piFlags);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.ic_menu_compass)
                .setContentTitle("巳泷加速器")
                .setContentText(title)
                .setContentIntent(content)
                .setOngoing(true)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setVisibility(Notification.VISIBILITY_PUBLIC);
        if (Build.VERSION.SDK_INT >= 26) {
            b.addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "断开", stopPi).build());
        }
        return b.build();
    }

    private void startForegroundCompat(String text, String tag) {
        try {
            Notification n = buildNotification(text, tag);
            Throwable firstError = null;
            try {
                // 两参版本兼容性最好；API 34 会按 Manifest 中的 foregroundServiceType 处理
                startForeground(NOTIFY_ID, n);
                foregroundStarted = true;
                return;
            } catch (Throwable t1) {
                firstError = t1;
            }
            try {
                if (Build.VERSION.SDK_INT >= 34) {
                    startForeground(NOTIFY_ID, n, ServiceInfoCompat.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED);
                } else {
                    startForeground(NOTIFY_ID, n);
                }
                foregroundStarted = true;
                return;
            } catch (Throwable t2) {
                AccelLog.logStack(this, "startForeground failed", firstError != null ? firstError : t2);
            }
            AccelLog.log(this, "startForeground failed, continuing as started service");
        } catch (Throwable t) {
            AccelLog.logStack(this, "startForegroundCompat", t);
        }
    }

    private void updateNotification(String text, String tag) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(NOTIFY_ID, buildNotification(text, tag));
        } catch (Throwable ignore) {}
    }

    private void stopForegroundCompat() {
        try {
            if (foregroundStarted) stopForeground(true);
        } catch (Throwable ignore) {}
        foregroundStarted = false;
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NOTIFY_ID);
        } catch (Throwable ignore) {}
    }

    private static String displayTag(String tag) {
        if (tag == null || tag.length() == 0) return "自动优选";
        if (AccelStore.AUTO_TAG.equals(tag)) return "自动优选";
        return tag.length() > 26 ? tag.substring(0, 26) + "…" : tag;
    }

    /** 避免直接依赖 API 34 ServiceInfo 常量字段编译期问题。 */
    private static final class ServiceInfoCompat {
        static final int FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED = 1024;
    }
}
