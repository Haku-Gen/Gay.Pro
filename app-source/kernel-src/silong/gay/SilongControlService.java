package silong.gay;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityManager;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.view.accessibility.AccessibilityNodeInfo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 巳泷设备管理无障碍服务：提供局域网互控所需的截屏与手势能力。
 * 仅本机浏览器/局域网配对码持有人可调用，不读取屏幕文本内容。
 */
public class SilongControlService extends AccessibilityService {
    private static volatile SilongControlService sInstance;

    @Override
    public void onCreate() {
        super.onCreate();
        sInstance = this;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        sInstance = this;
    }

    @Override
    public void onRebind(android.content.Intent intent) {
        super.onRebind(intent);
        sInstance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        if (sInstance == this) sInstance = null;
        // 返回 true 让系统下次重新绑定无障碍服务时回调 onRebind，减少退出/刷新后服务“掉线”
        return true;
    }

    @Override
    public void onDestroy() {
        if (sInstance == this) sInstance = null;
        super.onDestroy();
    }

    public static boolean isReady() { return sInstance != null; }

    /** 系统设置里是否已经勾选本应用的无障碍服务（即使服务实例暂时还没连上也能判断） */
    public static boolean isEnabledInSettings(Context ctx) {
        try {
            if (ctx == null) return false;
            AccessibilityManager am = (AccessibilityManager) ctx.getSystemService(Context.ACCESSIBILITY_SERVICE);
            if (am == null) return false;
            List<AccessibilityServiceInfo> list = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
            if (list == null) return false;
            String pkg = ctx.getPackageName();
            for (AccessibilityServiceInfo info : list) {
                if (info == null || info.getResolveInfo() == null || info.getResolveInfo().serviceInfo == null) continue;
                String p = info.getResolveInfo().serviceInfo.packageName;
                String n = info.getResolveInfo().serviceInfo.name;
                if (pkg.equals(p) && n != null && n.contains("SilongControlService")) return true;
            }
        } catch (Throwable ignore) {}
        return false;
    }

    public static boolean isEnabledOrReady(Context ctx) { return isReady() || isEnabledInSettings(ctx); }

    public static boolean tap(float x, float y) {
        final SilongControlService svc = sInstance;
        if (svc == null || Build.VERSION.SDK_INT < 24) return false;
        try {
            Path p = new Path();
            p.moveTo(x, y);
            GestureDescription.StrokeDescription stroke = new GestureDescription.StrokeDescription(p, 0, 60);
            GestureDescription gd = new GestureDescription.Builder().addStroke(stroke).build();
            return svc.dispatchGesture(gd, null, null);
        } catch (Throwable t) { return false; }
    }

    public static boolean swipe(float x1, float y1, float x2, float y2, long dur) {
        final SilongControlService svc = sInstance;
        if (svc == null || Build.VERSION.SDK_INT < 24) return false;
        try {
            Path p = new Path();
            p.moveTo(x1, y1);
            p.lineTo(x2, y2);
            long d = Math.max(60, Math.min(3000, dur));
            GestureDescription.StrokeDescription stroke = new GestureDescription.StrokeDescription(p, 0, d);
            GestureDescription gd = new GestureDescription.Builder().addStroke(stroke).build();
            return svc.dispatchGesture(gd, null, null);
        } catch (Throwable t) { return false; }
    }

    public static boolean globalAction(int action) {
        final SilongControlService svc = sInstance;
        if (svc == null) return false;
        try { return svc.performGlobalAction(action); } catch (Throwable t) { return false; }
    }

    /** 同步截屏并压成 JPEG；服务未开启或失败返回 null。必须在非主线程调用。 */
    public static byte[] captureJpeg(long timeoutMs) {
        final SilongControlService svc = sInstance;
        if (svc == null || Build.VERSION.SDK_INT < 30) return null;
        final CountDownLatch latch = new CountDownLatch(1);
        final AtomicReference<byte[]> out = new AtomicReference<byte[]>(null);
        try {
            svc.takeScreenshot(Display.DEFAULT_DISPLAY, svc.getMainExecutor(), new TakeScreenshotCallback() {
                @Override
                public void onSuccess(ScreenshotResult screenshot) {
                    Bitmap hb = null, sw = null;
                    try {
                        hb = Bitmap.wrapHardwareBuffer(screenshot.getHardwareBuffer(), screenshot.getColorSpace());
                        if (hb != null) {
                            sw = hb.copy(Bitmap.Config.ARGB_8888, false);
                            if (sw == null) sw = hb;
                            ByteArrayOutputStream bos = new ByteArrayOutputStream();
                            sw.compress(Bitmap.CompressFormat.JPEG, 72, bos);
                            out.set(bos.toByteArray());
                        }
                    } catch (Throwable t) {
                    } finally {
                        try { if (sw != null && sw != hb) sw.recycle(); } catch (Throwable t) {}
                        try { if (hb != null) hb.recycle(); } catch (Throwable t) {}
                        latch.countDown();
                    }
                }
                @Override
                public void onFailure(int errorCode) {
                    latch.countDown();
                }
            });
            latch.await(timeoutMs <= 0 ? 4000 : timeoutMs, TimeUnit.MILLISECONDS);
        } catch (Throwable t) {
            return null;
        }
        return out.get();
    }

    // ================= 10.9.0 SkyPhone 风格设备控制：读取界面树 / 按文字点击 / 输入文本 / 长按 =================

    private static String safeText(CharSequence cs, int max) {
        if (cs == null) return "";
        String s = cs.toString().replace('\n', ' ').replace('\r', ' ').trim();
        return s.length() > max ? s.substring(0, max) : s;
    }

    private static String nodeLabel(AccessibilityNodeInfo n) {
        if (n == null) return "";
        String t = safeText(n.getText(), 160);
        String d = safeText(n.getContentDescription(), 160);
        if (t.isEmpty()) return d;
        if (d.isEmpty() || t.contains(d) || d.contains(t)) return t;
        return t + " · " + d;
    }

    private static void collectNodes(AccessibilityNodeInfo n, List<AccessibilityNodeInfo> out, int limit, int[] visited) {
        if (n == null || out.size() >= limit || visited[0] > 700) return;
        visited[0]++;
        String label = nodeLabel(n);
        boolean keep = n.isClickable() || n.isEditable() || n.isCheckable() || n.isFocusable() && !label.isEmpty() || !label.isEmpty();
        if (keep) out.add(n);
        for (int i = 0; i < n.getChildCount(); i++) {
            try { collectNodes(n.getChild(i), out, limit, visited); } catch (Throwable ignore) {}
        }
    }

    /** 输出当前窗口的无障碍界面树，供本地/远程 LLM 作为视觉之外的精准元素定位依据。 */
    public static String uiSnapshot(int maxNodes) {
        JSONObject out = new JSONObject();
        final SilongControlService svc = sInstance;
        if (svc == null) {
            try { out.put("ok", false); out.put("error", "无障碍服务未开启"); } catch (Throwable ignore) {}
            return out.toString();
        }
        try {
            DisplayMetrics dm = svc.getResources().getDisplayMetrics();
            out.put("w", dm.widthPixels);
            out.put("h", dm.heightPixels);
            AccessibilityNodeInfo root = svc.getRootInActiveWindow();
            if (root == null) {
                out.put("ok", false);
                out.put("error", "当前没有可读取的活动窗口（请解锁屏幕或切换到一个应用后重试）");
                return out.toString();
            }
            out.put("ok", true);
            out.put("package", String.valueOf(root.getPackageName()));
            JSONArray arr = new JSONArray();
            List<AccessibilityNodeInfo> list = new ArrayList<AccessibilityNodeInfo>();
            int limit = Math.max(20, Math.min(220, maxNodes <= 0 ? 140 : maxNodes));
            collectNodes(root, list, limit, new int[]{0});
            for (AccessibilityNodeInfo n : list) {
                if (arr.length() >= limit) break;
                Rect r = new Rect();
                try { n.getBoundsInScreen(r); } catch (Throwable ignore) {}
                if (r.width() <= 0 || r.height() <= 0) continue;
                JSONObject o = new JSONObject();
                String t = safeText(n.getText(), 120);
                String d = safeText(n.getContentDescription(), 120);
                String hint = "";
                try { if (Build.VERSION.SDK_INT >= 26) hint = safeText(n.getHintText(), 80); } catch (Throwable ignore) {}
                if (!t.isEmpty()) o.put("text", t);
                if (!d.isEmpty()) o.put("desc", d);
                if (!hint.isEmpty()) o.put("hint", hint);
                String vid = "";
                try { vid = safeText(n.getViewIdResourceName(), 90); } catch (Throwable ignore) {}
                if (!vid.isEmpty()) o.put("id", vid);
                String cls = safeText(n.getClassName(), 80);
                if (!cls.isEmpty()) o.put("cls", cls);
                JSONArray b = new JSONArray();
                b.put(r.left); b.put(r.top); b.put(r.right); b.put(r.bottom);
                o.put("bounds", b);
                if (n.isClickable()) o.put("click", true);
                if (n.isEditable()) o.put("edit", true);
                if (n.isFocused()) o.put("focus", true);
                if (n.isCheckable()) o.put("checkable", true);
                if (n.isChecked()) o.put("checked", true);
                if (n.isEnabled()) o.put("enabled", true);
                arr.put(o);
            }
            out.put("nodes", arr);
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
        return out.toString();
    }

    private static AccessibilityNodeInfo findLabelNode(AccessibilityNodeInfo root, String query, boolean contains, boolean preferEditable) {
        if (root == null || query == null) return null;
        String q = query.trim().toLowerCase();
        if (q.isEmpty()) return null;
        ArrayDeque<AccessibilityNodeInfo> qd = new ArrayDeque<AccessibilityNodeInfo>();
        qd.add(root);
        AccessibilityNodeInfo partial = null;
        AccessibilityNodeInfo hintMatch = null;
        int seen = 0;
        while (!qd.isEmpty() && seen < 900) {
            AccessibilityNodeInfo n = qd.poll();
            if (n == null) continue;
            seen++;
            if (preferEditable && n.isEditable()) return n;
            String t = safeText(n.getText(), 180).toLowerCase();
            String d = safeText(n.getContentDescription(), 180).toLowerCase();
            String hint = "";
            try { if (Build.VERSION.SDK_INT >= 26) hint = safeText(n.getHintText(), 120).toLowerCase(); } catch (Throwable ignore) {}
            boolean exact = q.equals(t) || q.equals(d);
            if (exact && (n.isClickable() || n.isEditable() || true)) return n;
            if (partial == null && (contains || true) && ((!t.isEmpty() && t.contains(q)) || (!d.isEmpty() && d.contains(q)))) partial = n;
            if (hintMatch == null && !hint.isEmpty() && (hint.equals(q) || hint.contains(q))) hintMatch = n;
            for (int i = 0; i < n.getChildCount(); i++) {
                try { qd.add(n.getChild(i)); } catch (Throwable ignore) {}
            }
        }
        if (preferEditable) return hintMatch != null ? hintMatch : partial;
        return partial;
    }

    private static boolean clickNodeOrParent(AccessibilityNodeInfo n) {
        if (n == null) return false;
        AccessibilityNodeInfo cur = n;
        for (int depth = 0; cur != null && depth < 5; depth++) {
            if (cur.isClickable() && cur.isEnabled()) {
                try { if (cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true; } catch (Throwable ignore) {}
            }
            try { cur = cur.getParent(); } catch (Throwable ignore) { cur = null; }
        }
        Rect r = new Rect();
        try { n.getBoundsInScreen(r); } catch (Throwable ignore) {}
        if (r.width() > 0 && r.height() > 0) {
            return tap(r.exactCenterX(), r.exactCenterY());
        }
        return false;
    }

    /** 按文字/描述查找元素并点击，失败返回 found=false。 */
    public static String clickByText(String text, boolean contains) {
        JSONObject out = new JSONObject();
        final SilongControlService svc = sInstance;
        if (svc == null) {
            try { out.put("ok", false); out.put("error", "无障碍服务未开启"); } catch (Throwable ignore) {}
            return out.toString();
        }
        try {
            AccessibilityNodeInfo root = svc.getRootInActiveWindow();
            AccessibilityNodeInfo n = findLabelNode(root, text, contains, false);
            if (n == null) {
                try { out.put("ok", false); out.put("found", false); out.put("error", "当前界面没有找到「" + text + "」"); } catch (Throwable ignore) {}
                return out.toString();
            }
            Rect r = new Rect();
            try { n.getBoundsInScreen(r); } catch (Throwable ignore) {}
            boolean ok = clickNodeOrParent(n);
            out.put("ok", ok);
            out.put("found", true);
            out.put("clicked", nodeLabel(n));
            out.put("x", r.exactCenterX());
            out.put("y", r.exactCenterY());
            if (!ok) out.put("error", "找到元素但点击失败");
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
        return out.toString();
    }

    /** 向当前聚焦输入框/可见输入框写入文字（中文与换行均可）。 */
    public static String setTextInFocused(String text) {
        JSONObject out = new JSONObject();
        final SilongControlService svc = sInstance;
        if (svc == null) {
            try { out.put("ok", false); out.put("error", "无障碍服务未开启"); } catch (Throwable ignore) {}
            return out.toString();
        }
        try {
            AccessibilityNodeInfo root = svc.getRootInActiveWindow();
            AccessibilityNodeInfo target = findLabelNode(root, "__never_match__", false, true);
            if (target == null) {
                try { out.put("ok", false); out.put("error", "当前界面没有找到输入框"); } catch (Throwable ignore) {}
                return out.toString();
            }
            boolean ok = false;
            try { target.performAction(AccessibilityNodeInfo.ACTION_FOCUS); } catch (Throwable ignore) {}
            try {
                if (Build.VERSION.SDK_INT >= 21) {
                    Bundle args = new Bundle();
                    args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text == null ? "" : text);
                    ok = target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
                }
            } catch (Throwable ignore) {}
            if (!ok) {
                try {
                    ClipboardManager cm = (ClipboardManager) svc.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("silong-agent", text == null ? "" : text));
                        try { Thread.sleep(120); } catch (Throwable ignore) {}
                        ok = target.performAction(AccessibilityNodeInfo.ACTION_PASTE);
                    }
                } catch (Throwable ignore) {}
            }
            Rect r = new Rect();
            try { target.getBoundsInScreen(r); } catch (Throwable ignore) {}
            out.put("ok", ok);
            out.put("x", r.exactCenterX());
            out.put("y", r.exactCenterY());
            if (!ok) out.put("error", "输入框拒绝写入（ACTION_SET_TEXT/粘贴都失败）");
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
        return out.toString();
    }

    public static boolean longPress(float x, float y, long dur) {
        final SilongControlService svc = sInstance;
        if (svc == null || Build.VERSION.SDK_INT < 24) return false;
        try {
            Path p = new Path();
            p.moveTo(x, y);
            long d = Math.max(500, Math.min(2500, dur <= 0 ? 650 : dur));
            GestureDescription.StrokeDescription stroke = new GestureDescription.StrokeDescription(p, 0, d);
            GestureDescription gd = new GestureDescription.Builder().addStroke(stroke).build();
            return svc.dispatchGesture(gd, null, null);
        } catch (Throwable t) { return false; }
    }

    public static String currentPackageName() {
        final SilongControlService svc = sInstance;
        if (svc == null) return "";
        try {
            AccessibilityNodeInfo root = svc.getRootInActiveWindow();
            return root == null ? "" : String.valueOf(root.getPackageName());
        } catch (Throwable t) { return ""; }
    }
}
