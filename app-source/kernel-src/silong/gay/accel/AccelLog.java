package silong.gay.accel;

import android.content.Context;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** 加速器本地诊断日志：写入 files/libbox/accel.log，便于定位启动失败/闪退。 */
public final class AccelLog {
    private AccelLog() {}
    private static final Object LOCK = new Object();
    private static final int MAX_BYTES = 256 * 1024;

    public static void log(Context c, String msg) {
        if (c == null) return;
        try {
            synchronized (LOCK) {
                File dir = new File(c.getFilesDir(), "libbox");
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, "accel.log");
                if (f.exists() && f.length() > MAX_BYTES) {
                    File old = new File(dir, "accel.old.log");
                    if (old.exists()) old.delete();
                    f.renameTo(old);
                }
                String line = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(new Date())
                        + " [" + Build.VERSION.SDK_INT + "] " + (msg == null ? "" : msg) + "\n";
                FileOutputStream out = new FileOutputStream(f, true);
                try { out.write(line.getBytes(Charset.forName("UTF-8"))); out.flush(); }
                finally { try { out.close(); } catch (Throwable ignore) {} }
            }
        } catch (Throwable ignore) {}
    }

    public static void logStack(Context c, String tag, Throwable t) {
        if (t == null) { log(c, tag); return; }
        StringBuilder sb = new StringBuilder(tag).append(": ").append(t.getClass().getName()).append(": ").append(t.getMessage());
        StackTraceElement[] st = t.getStackTrace();
        if (st != null) {
            for (int i = 0; i < Math.min(st.length, 8); i++) sb.append("\n    at ").append(st[i]);
        }
        log(c, sb.toString());
    }
}
