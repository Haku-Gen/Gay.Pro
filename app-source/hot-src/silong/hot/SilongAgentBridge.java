package silong.hot;
import silong.gay.*;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.net.Uri;
import android.provider.AlarmClock;
import android.provider.CalendarContract;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.util.Base64;
import android.util.DisplayMetrics;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.json.JSONTokener;

/**
 * 10.9.0 巳泷酒馆智能体设备桥：
 * 参考 skyphone 的「无障碍 + 截图 + 工具调用」思路，为本地/远程大模型提供手机操控、文件读写、
 * 应用安装、屏幕截取与命令执行能力。所有敏感操作必须先由前端权限面板逐项开启并经过 5 秒风险确认。
 */
public final class SilongAgentBridge {
    private SilongAgentBridge() {}
    private static final Object OBS_LOCK = new Object();
    private static int screenSeq = 0;
    private static String currentScreenId = "";
    private static String currentScreenPkg = "";
    private static final Map<String, Rect> REF_RECTS = new HashMap<String, Rect>();
    private static final Map<String, String> REF_LABELS = new HashMap<String, String>();

    // ------------------------------------------------------------------ 屏幕 / 设备操控

    public static String deviceAction(Context ctx, String jsonStr) {
        JSONObject out = new JSONObject();
        try {
            JSONObject req = new JSONObject(jsonStr == null || jsonStr.trim().isEmpty() ? "{}" : jsonStr);
            String act = req.optString("action", "status");
            if (act.startsWith("tts_")) return VoiceTts.deviceAction(ctx, req);
            DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
            final int sw = dm.widthPixels, sh = dm.heightPixels;
            if ("status".equals(act) || "info".equals(act)) {
                out.put("ok", true);
                out.put("native", true);
                out.put("accessibility", SilongControlService.isReady());
                out.put("w", sw);
                out.put("h", sh);
                out.put("sdk", Build.VERSION.SDK_INT);
                out.put("package", SilongControlService.currentPackageName());
                out.put("device", Build.MANUFACTURER + " " + Build.MODEL);
                return out.toString();
            }
            if ("screenshot".equals(act)) {
                byte[] jpg = SilongControlService.captureJpeg(4500);
                if (jpg == null) {
                    out.put("ok", false);
                    out.put("error", SilongControlService.isReady() ? "截屏失败（系统可能禁止当前页面截屏）" : "请先开启无障碍服务（设置 → 无障碍 → 巳泷资源库）");
                    return out.toString();
                }
                out.put("ok", true);
                out.put("dataUrl", "data:image/jpeg;base64," + Base64.encodeToString(jpg, Base64.NO_WRAP));
                out.put("w", sw);
                out.put("h", sh);
                return out.toString();
            }
            if ("ui".equals(act)) {
                return SilongControlService.uiSnapshot(req.optInt("limit", 140));
            }
            if ("apps".equals(act)) {
                String q = req.optString("query", "").trim().toLowerCase(Locale.ROOT);
                String raw = listApps(ctx);
                if (q.isEmpty()) return raw;
                try {
                    JSONObject all = new JSONObject(raw);
                    JSONArray src = all.optJSONArray("apps");
                    JSONArray hit = new JSONArray();
                    if (src != null) for (int i = 0; i < src.length(); i++) {
                        JSONObject o = src.optJSONObject(i); if (o == null) continue;
                        if (o.optString("name").toLowerCase(Locale.ROOT).contains(q) || o.optString("package").toLowerCase(Locale.ROOT).contains(q)) hit.put(o);
                    }
                    JSONObject res = new JSONObject();
                    res.put("ok", true); res.put("apps", hit); res.put("count", hit.length()); res.put("query", q);
                    return res.toString();
                } catch (Throwable ignore) { return raw; }
            }
            if ("observe".equals(act) || "screen".equals(act) || "snapshot".equals(act)) {
                return observe(req.optInt("limit", 120)).toString();
            }
            if ("diagnostics".equals(act)) {
                JSONObject d = new JSONObject();
                d.put("ok", true);
                d.put("accessibility", SilongControlService.isReady());
                d.put("w", sw); d.put("h", sh);
                d.put("sdk", Build.VERSION.SDK_INT);
                d.put("package", SilongControlService.currentPackageName());
                d.put("screen", currentScreenId);
                d.put("knownRefs", REF_RECTS.size());
                d.put("device", Build.MANUFACTURER + " " + Build.MODEL);
                d.put("time", System.currentTimeMillis());
                return d.toString();
            }
            if ("clipboard".equals(act)) {
                ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm == null) { out.put("ok", false); out.put("error", "系统剪贴板不可用"); return out.toString(); }
                String op = req.optString("op", "get");
                if ("set".equals(op) || "write".equals(op)) {
                    cm.setPrimaryClip(ClipData.newPlainText("silong", req.optString("text", "")));
                    out.put("ok", true); out.put("set", true);
                } else {
                    String val = "";
                    try {
                        if (cm.hasPrimaryClip() && cm.getPrimaryClip() != null && cm.getPrimaryClip().getItemCount() > 0) {
                            CharSequence cs = cm.getPrimaryClip().getItemAt(0).coerceToText(ctx);
                            val = cs == null ? "" : cs.toString();
                        }
                    } catch (Throwable ignore) {}
                    out.put("ok", true); out.put("text", val);
                }
                return out.toString();
            }
            if ("intent".equals(act)) return handleIntent(ctx, req).toString();
            if ("wait".equals(act)) return waitFor(req).toString();
            if ("open_url".equals(act)) {
                String url = req.optString("url", "");
                if (!(url.startsWith("http://") || url.startsWith("https://"))) {
                    out.put("ok", false); out.put("error", "只允许打开 http/https 链接"); return out.toString();
                }
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
                out.put("ok", true); out.put("url", url);
                return out.toString();
            }
            if (!SilongControlService.isReady()) {
                out.put("ok", false);
                out.put("needAccessibility", true);
                out.put("error", "请先开启无障碍服务（设置 → 无障碍 → 巳泷资源库），再回到酒馆重试");
                return out.toString();
            }
            if ("tap_ref".equals(act) || "click_ref".equals(act)) {
                String sid = req.optString("screen", "");
                String ref = String.valueOf(req.opt("ref") == null ? req.opt("id") : req.opt("ref"));
                if (!sid.isEmpty() && !currentScreenId.isEmpty() && !sid.equals(currentScreenId)) {
                    out.put("ok", false); out.put("error", "屏幕快照已过期（当前为 " + currentScreenId + "），请先重新 observe"); out.put("stale_screen", true);
                    return out.toString();
                }
                Rect r = null; String label = "";
                synchronized (OBS_LOCK) {
                    r = REF_RECTS.get(currentScreenId + ":" + ref);
                    if (r == null) r = REF_RECTS.get(ref);
                    label = REF_LABELS.get(currentScreenId + ":" + ref);
                }
                if (r == null) { out.put("ok", false); out.put("error", "找不到编号元素 [" + ref + "]，请重新 observe"); return out.toString(); }
                float cx = r.exactCenterX(), cy = r.exactCenterY();
                boolean ok;
                if (req.optBoolean("long", false) || req.optLong("duration", 0) > 0) ok = SilongControlService.longPress(cx, cy, (long) req.optDouble("duration", 650d));
                else ok = SilongControlService.tap(cx, cy);
                out.put("ok", ok); out.put("ref", ref); out.put("label", label == null ? "" : label); out.put("x", cx); out.put("y", cy);
                if (!ok) out.put("error", "点击被系统拒绝");
                return out.toString();
            }
            if ("run".equals(act) || "batch".equals(act)) return handleBatch(ctx, req).toString();
            if ("scroll_to_text".equals(act) || "find_scroll".equals(act)) return scrollToText(ctx, req, sw, sh).toString();
            if ("open".equals(act)) {
                if (!req.optString("url", "").trim().isEmpty()) {
                    JSONObject r2 = new JSONObject(); r2.put("action", "open_url"); r2.put("url", req.optString("url"));
                    return deviceAction(ctx, r2.toString());
                }
                return launchApp(ctx, req.optString("package", ""), req.optString("app", req.optString("name", "")));
            }
            if ("tap_xy".equals(act)) {
                JSONObject r2 = new JSONObject(); r2.put("action", "tap"); r2.put("x", req.optDouble("x", 500)); r2.put("y", req.optDouble("y", 500));
                return deviceAction(ctx, r2.toString());
            }
            if ("tap".equals(act) || "click".equals(act)) {
                float x = normToPx((float) req.optDouble("x", 500d), sw, req.optBoolean("px", false));
                float y = normToPx((float) req.optDouble("y", 500d), sh, req.optBoolean("px", false));
                boolean ok = SilongControlService.tap(x, y);
                out.put("ok", ok);
                out.put("x", x); out.put("y", y);
                if (!ok) out.put("error", "系统拒绝触摸注入");
                return out.toString();
            }
            if ("longpress".equals(act) || "long_press".equals(act)) {
                float x = normToPx((float) req.optDouble("x", 500d), sw, req.optBoolean("px", false));
                float y = normToPx((float) req.optDouble("y", 500d), sh, req.optBoolean("px", false));
                boolean ok = SilongControlService.longPress(x, y, (long) req.optDouble("duration", 650d));
                out.put("ok", ok);
                if (!ok) out.put("error", "长按失败");
                return out.toString();
            }
            if ("swipe".equals(act) || "scroll".equals(act)) {
                String dir = req.optString("direction", "");
                float x1, y1, x2, y2;
                if (!dir.isEmpty()) {
                    // 普通滚动限制在屏幕中部，避开系统手势区域（参考 skyphone）
                    float cx = sw / 2f, cy = sh / 2f;
                    float dx = sw * 0.30f, dy = sh * 0.30f;
                    x1 = cx; y1 = cy; x2 = cx; y2 = cy;
                    if ("up".equals(dir) || "down_list".equals(dir)) { y1 = cy + dy; y2 = cy - dy; }
                    else if ("down".equals(dir) || "up_list".equals(dir)) { y1 = cy - dy; y2 = cy + dy; }
                    else if ("left".equals(dir)) { x1 = cx + dx; x2 = cx - dx; }
                    else if ("right".equals(dir)) { x1 = cx - dx; x2 = cx + dx; }
                    else { out.put("ok", false); out.put("error", "direction 只能是 up/down/left/right"); return out.toString(); }
                } else {
                    x1 = normToPx((float) req.optDouble("x1", 500d), sw, req.optBoolean("px", false));
                    y1 = normToPx((float) req.optDouble("y1", 700d), sh, req.optBoolean("px", false));
                    x2 = normToPx((float) req.optDouble("x2", 500d), sw, req.optBoolean("px", false));
                    y2 = normToPx((float) req.optDouble("y2", 300d), sh, req.optBoolean("px", false));
                }
                long dur = (long) req.optDouble("duration", 320d);
                boolean ok = SilongControlService.swipe(x1, y1, x2, y2, dur);
                out.put("ok", ok);
                if (!ok) out.put("error", "滑动失败");
                return out.toString();
            }
            if ("tap_text".equals(act) || "click_text".equals(act)) {
                String text = req.optString("text", "");
                if (text.trim().isEmpty()) { out.put("ok", false); out.put("error", "缺少 text"); return out.toString(); }
                return SilongControlService.clickByText(text, req.optBoolean("contains", true));
            }
            if ("input_text".equals(act) || "type".equals(act) || "set_text".equals(act)) {
                String text = req.optString("text", "");
                return SilongControlService.setTextInFocused(text);
            }
            if ("key".equals(act)) {
                String k = req.optString("name", req.optString("code", "")).toLowerCase(Locale.ROOT);
                boolean ok = false;
                if ("back".equals(k)) ok = SilongControlService.globalAction(AccessibilityAction.ACTION_BACK);
                else if ("home".equals(k)) ok = SilongControlService.globalAction(AccessibilityAction.ACTION_HOME);
                else if ("recents".equals(k) || "recent".equals(k)) ok = SilongControlService.globalAction(AccessibilityAction.ACTION_RECENTS);
                else if ("notifications".equals(k) || "shade".equals(k)) ok = SilongControlService.globalAction(AccessibilityAction.ACTION_NOTIFICATIONS);
                else { out.put("ok", false); out.put("error", "key 仅支持 back/home/recents/notifications"); return out.toString(); }
                out.put("ok", ok);
                return out.toString();
            }
            if ("launch_app".equals(act) || "open_app".equals(act)) {
                return launchApp(ctx, req.optString("package", ""), req.optString("name", ""));
            }
            out.put("ok", false);
            out.put("error", "未知设备动作：" + act);
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
        return out.toString();
    }

    private static float normToPx(double v, int size, boolean rawPx) {
        if (rawPx) return (float) Math.max(0, Math.min(size - 1, v));
        return (float) Math.max(0, Math.min(size - 1, v * size / 1000.0));
    }

    private static final class AccessibilityAction {
        static final int ACTION_BACK = 2;
        static final int ACTION_HOME = 3;
        static final int ACTION_NOTIFICATIONS = 4;
        static final int ACTION_RECENTS = 6;
    }

    private static JSONObject observe(int limit) {
        JSONObject out = new JSONObject();
        try {
            String raw = SilongControlService.uiSnapshot(limit);
            JSONObject ui = new JSONObject(raw);
            if (!ui.optBoolean("ok", false)) { ui.put("needAccessibility", false); return ui; }
            JSONArray nodes = ui.optJSONArray("nodes");
            List<JSONObject> items = new ArrayList<JSONObject>();
            if (nodes != null) for (int i = 0; i < nodes.length(); i++) { JSONObject n = nodes.optJSONObject(i); if (n != null) items.add(n); }
            Collections.sort(items, new Comparator<JSONObject>() {
                @Override public int compare(JSONObject a, JSONObject b) {
                    JSONArray ba = a.optJSONArray("bounds"), bb = b.optJSONArray("bounds");
                    int ay = ba != null && ba.length() >= 4 ? ba.optInt(1) : 0, by = bb != null && bb.length() >= 4 ? bb.optInt(1) : 0;
                    if (ay != by) return ay < by ? -1 : 1;
                    int ax = ba != null && ba.length() >= 4 ? ba.optInt(0) : 0, bx = bb != null && bb.length() >= 4 ? bb.optInt(0) : 0;
                    return ax < bx ? -1 : (ax == bx ? 0 : 1);
                }
            });
            String sid; String pkg = ui.optString("package", "");
            synchronized (OBS_LOCK) {
                sid = "s" + (++screenSeq);
                REF_RECTS.clear(); REF_LABELS.clear();
                JSONArray arr = new JSONArray();
                StringBuilder lines = new StringBuilder();
                int idx = 0;
                for (JSONObject n : items) {
                    if (idx >= Math.max(20, Math.min(200, limit <= 0 ? 120 : limit))) break;
                    JSONArray b = n.optJSONArray("bounds");
                    if (b == null || b.length() < 4) continue;
                    int l = b.optInt(0), t = b.optInt(1), r = b.optInt(2), bo = b.optInt(3);
                    if (r <= l || bo <= t) continue;
                    idx++;
                    String ref = String.valueOf(idx);
                    Rect rect = new Rect(l, t, r, bo);
                    REF_RECTS.put(sid + ":" + ref, rect); REF_RECTS.put(ref, rect);
                    String label = n.optString("text", "");
                    if (label.isEmpty()) label = n.optString("desc", "");
                    if (label.isEmpty()) label = n.optString("hint", "");
                    if (label.isEmpty()) label = n.optString("id", "");
                    REF_LABELS.put(sid + ":" + ref, label);
                    JSONObject o = new JSONObject();
                    o.put("ref", idx);
                    if (n.has("text")) o.put("text", n.optString("text"));
                    if (n.has("desc")) o.put("desc", n.optString("desc"));
                    if (n.has("hint")) o.put("hint", n.optString("hint"));
                    if (n.has("id")) o.put("id", n.optString("id"));
                    if (n.has("cls")) o.put("cls", n.optString("cls"));
                    o.put("bounds", b);
                    o.put("center", new JSONArray().put(rect.centerX()).put(rect.centerY()));
                    if (n.optBoolean("click", false)) o.put("click", true);
                    if (n.optBoolean("edit", false)) o.put("edit", true);
                    if (n.optBoolean("focus", false)) o.put("focus", true);
                    if (n.optBoolean("checkable", false)) o.put("checkable", true);
                    if (n.optBoolean("checked", false)) o.put("checked", true);
                    if (n.optBoolean("enabled", false)) o.put("enabled", true);
                    arr.put(o);
                    String role = n.optString("cls", "");
                    int dot = role.lastIndexOf('.');
                    if (dot >= 0 && dot + 1 < role.length()) role = role.substring(dot + 1);
                    lines.append("[").append(idx).append("] ").append(role.isEmpty() ? "元素" : role);
                    if (n.optBoolean("click", false)) lines.append(" 可点");
                    if (n.optBoolean("edit", false)) lines.append(" 可输入");
                    String show = n.optString("text", "");
                    if (show.isEmpty()) show = n.optString("desc", "");
                    if (show.isEmpty()) show = n.optString("hint", "");
                    if (!show.isEmpty()) lines.append("「").append(show.length() > 50 ? show.substring(0, 50) + "…" : show).append("」");
                    if (n.has("id") && !n.optString("id").isEmpty()) lines.append(" id=").append(n.optString("id"));
                    lines.append("\n");
                }
                currentScreenId = sid; currentScreenPkg = pkg;
                out.put("ok", true);
                out.put("screen", sid);
                out.put("package", pkg);
                out.put("w", ui.optInt("w", 0)); out.put("h", ui.optInt("h", 0));
                out.put("count", arr.length());
                out.put("nodes", arr);
                out.put("lines", lines.toString());
                out.put("summary", "屏幕 " + sid + " · " + (pkg.isEmpty() ? "未知应用" : pkg) + " · 共 " + arr.length() + " 项");
            }
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
        return out;
    }

    private static JSONObject waitFor(JSONObject req) {
        JSONObject out = new JSONObject();
        try {
            long ms = req.optLong("ms", 0);
            String text = req.optString("text", "").trim();
            String vid = req.optString("id", "").trim();
            boolean gone = req.optBoolean("gone", false);
            long timeout = Math.max(300, Math.min(20000, req.optLong("timeoutMs", req.optLong("timeout_ms", 5000))));
            if (ms > 0 && text.isEmpty() && vid.isEmpty()) {
                Thread.sleep(Math.min(ms, 15000));
                out.put("ok", true); out.put("waited", Math.min(ms, 15000)); return out;
            }
            if (text.isEmpty() && vid.isEmpty()) { out.put("ok", true); return out; }
            long start = System.currentTimeMillis();
            boolean matched = false;
            while (System.currentTimeMillis() - start < timeout) {
                String raw = SilongControlService.uiSnapshot(140);
                boolean present = false;
                try {
                    JSONObject ui = new JSONObject(raw);
                    JSONArray ns = ui.optJSONArray("nodes");
                    if (ns != null) for (int i = 0; i < ns.length(); i++) {
                        JSONObject n = ns.optJSONObject(i); if (n == null) continue;
                        String hay = (n.optString("text", "") + "\n" + n.optString("desc", "") + "\n" + n.optString("id", "") + "\n" + n.optString("hint", "")).toLowerCase(Locale.ROOT);
                        if (!text.isEmpty() && hay.contains(text.toLowerCase(Locale.ROOT))) { present = true; break; }
                        if (!vid.isEmpty() && n.optString("id", "").toLowerCase(Locale.ROOT).contains(vid.toLowerCase(Locale.ROOT))) { present = true; break; }
                    }
                } catch (Throwable ignore) {}
                matched = gone ? !present : present;
                if (matched) break;
                Thread.sleep(400);
            }
            out.put("ok", matched);
            out.put("matched", matched);
            out.put("elapsedMs", System.currentTimeMillis() - start);
            if (!matched) out.put("error", "等待超时：" + (gone ? "界面仍存在 " : "未出现 ") + (text.isEmpty() ? vid : text));
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
        return out;
    }

    private static JSONObject handleBatch(Context ctx, JSONObject req) {
        JSONObject out = new JSONObject();
        try {
            JSONArray steps = req.optJSONArray("steps");
            if (steps == null) steps = req.optJSONArray("actions");
            if (steps == null) { out.put("ok", false); out.put("error", "缺少 steps 数组"); return out; }
            JSONArray results = new JSONArray();
            boolean allOk = true;
            int max = Math.min(12, steps.length());
            for (int i = 0; i < max; i++) {
                JSONObject st = steps.optJSONObject(i);
                if (st == null) continue;
                String d = st.optString("do", st.optString("action", "")).toLowerCase(Locale.ROOT);
                boolean optional = st.optBoolean("optional", false);
                JSONObject r = new JSONObject();
                r.put("step", i + 1); r.put("do", d);
                try {
                    if ("expect".equals(d)) {
                        JSONObject wq = new JSONObject(st.toString());
                        wq.put("action", "wait");
                        r = waitFor(wq);
                        if (st.has("present")) { wq.put("gone", !st.optBoolean("present", true)); r = waitFor(wq); }
                    } else if ("wait".equals(d)) {
                        if (st.optLong("ms", 0) > 0) { Thread.sleep(Math.min(10000, st.optLong("ms"))); r.put("ok", true); r.put("waited", st.optLong("ms")); }
                        else { JSONObject wq = new JSONObject(st.toString()); wq.put("action", "wait"); r = waitFor(wq); }
                    } else if ("screen".equals(d) || "observe".equals(d)) {
                        r = observe(st.optInt("limit", 100));
                    } else {
                        JSONObject call = new JSONObject(st.toString());
                        String mapped = d;
                        if ("open_app".equals(d) || "launch".equals(d)) mapped = "launch_app";
                        else if ("open_url".equals(d)) mapped = "open_url";
                        else if ("scroll".equals(d) || "swipe".equals(d)) mapped = "swipe";
                        else if ("type".equals(d) || "input".equals(d) || "set_text".equals(d)) mapped = "input_text";
                        else if ("back".equals(d) || "home".equals(d) || "recents".equals(d) || "notifications".equals(d)) { mapped = "key"; call.put("name", d); }
                        else if ("tap_xy".equals(d) || "tap".equals(d)) mapped = "tap";
                        else if ("long".equals(d) || "longpress".equals(d)) mapped = "longpress";
                        else if ("intent".equals(d)) mapped = "intent";
                        else mapped = d;
                        call.put("action", mapped);
                        call.remove("do");
                        r = new JSONObject(deviceAction(ctx, call.toString()));
                    }
                } catch (Throwable se) {
                    r = new JSONObject(); r.put("ok", false); r.put("error", String.valueOf(se.getMessage())); r.put("step", i + 1); r.put("do", d);
                }
                boolean ok = r.optBoolean("ok", true);
                r.put("ok", ok);
                results.put(r);
                if (!ok && !optional) { allOk = false; break; }
            }
            out.put("ok", allOk);
            out.put("done", results.length());
            out.put("results", results);
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
        return out;
    }

    private static JSONObject scrollToText(Context ctx, JSONObject req, int sw, int sh) {
        JSONObject out = new JSONObject();
        try {
            String text = req.optString("text", "").trim();
            if (text.isEmpty()) { out.put("ok", false); out.put("error", "缺少 text"); return out; }
            String dir = req.optString("direction", "up").toLowerCase(Locale.ROOT);
            int maxPages = Math.max(1, Math.min(6, req.optInt("maxPages", req.optInt("max_pages", 3))));
            for (int p = 0; p <= maxPages; p++) {
                JSONObject ob = observe(140);
                JSONArray ns = ob.optJSONArray("nodes");
                if (ns != null) for (int i = 0; i < ns.length(); i++) {
                    JSONObject n = ns.optJSONObject(i); if (n == null) continue;
                    String hay = (n.optString("text", "") + "\n" + n.optString("desc", "")).toLowerCase(Locale.ROOT);
                    if (hay.contains(text.toLowerCase(Locale.ROOT))) {
                        out.put("ok", true); out.put("found", true); out.put("screen", ob.optString("screen"));
                        out.put("ref", n.optInt("ref")); out.put("node", n);
                        if (req.optBoolean("tap", false) || req.optBoolean("click", false)) {
                            JSONObject tq = new JSONObject(); tq.put("action", "tap_ref"); tq.put("ref", n.optInt("ref")); tq.put("screen", ob.optString("screen"));
                            out.put("tapped", new JSONObject(deviceAction(ctx, tq.toString())));
                        }
                        return out;
                    }
                }
                if (p < maxPages) {
                    float cx = sw / 2f, cy = sh / 2f, dx = sw * 0.28f, dy = sh * 0.28f;
                    float x1 = cx, y1 = cy, x2 = cx, y2 = cy;
                    if ("down".equals(dir)) { y1 = cy - dy; y2 = cy + dy; }
                    else if ("left".equals(dir)) { x1 = cx + dx; x2 = cx - dx; }
                    else if ("right".equals(dir)) { x1 = cx - dx; x2 = cx + dx; }
                    else { y1 = cy + dy; y2 = cy - dy; }
                    SilongControlService.swipe(x1, y1, x2, y2, 320);
                    Thread.sleep(650);
                }
            }
            out.put("ok", false); out.put("found", false); out.put("error", "翻页 " + maxPages + " 次后仍未找到「" + text + "」");
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
        return out;
    }

    private static JSONObject handleIntent(Context ctx, JSONObject req) {
        JSONObject out = new JSONObject();
        try {
            String kind = req.optString("kind", "").toLowerCase(Locale.ROOT);
            Intent i = null;
            if ("alarm".equals(kind)) {
                i = new Intent(AlarmClock.ACTION_SET_ALARM);
                i.putExtra(AlarmClock.EXTRA_HOUR, req.optInt("hour", req.optInt("hour_of_day", 7)));
                i.putExtra(AlarmClock.EXTRA_MINUTES, req.optInt("minutes", req.optInt("minute", 0)));
                String msg = req.optString("message", req.optString("label", ""));
                if (!msg.isEmpty()) i.putExtra(AlarmClock.EXTRA_MESSAGE, msg);
                i.putExtra(AlarmClock.EXTRA_SKIP_UI, false);
            } else if ("timer".equals(kind)) {
                i = new Intent(AlarmClock.ACTION_SET_TIMER);
                long sec = req.optLong("seconds", 0);
                if (sec <= 0 && req.has("minutes")) sec = req.optLong("minutes") * 60L;
                if (sec <= 0) sec = 300;
                i.putExtra(AlarmClock.EXTRA_LENGTH, (int) Math.min(86400, sec));
                String msg = req.optString("message", req.optString("label", ""));
                if (!msg.isEmpty()) i.putExtra(AlarmClock.EXTRA_MESSAGE, msg);
                i.putExtra(AlarmClock.EXTRA_SKIP_UI, false);
            } else if ("calendar".equals(kind) || "event".equals(kind)) {
                i = new Intent(Intent.ACTION_INSERT);
                i.setData(CalendarContract.Events.CONTENT_URI);
                String title = req.optString("title", req.optString("summary", ""));
                if (!title.isEmpty()) i.putExtra(CalendarContract.Events.TITLE, title);
                long begin = req.optLong("beginTime", req.optLong("start", 0));
                if (begin <= 0) begin = System.currentTimeMillis() + 3600000L;
                long end = req.optLong("endTime", req.optLong("end", 0));
                if (end <= begin) end = begin + Math.max(600000L, req.optLong("durationMin", 60) * 60000L);
                i.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin);
                i.putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end);
                String loc = req.optString("location", "");
                if (!loc.isEmpty()) i.putExtra(CalendarContract.Events.EVENT_LOCATION, loc);
            } else if ("dial".equals(kind) || "phone".equals(kind)) {
                String num = req.optString("number", req.optString("phone", ""));
                if (num.isEmpty()) { out.put("ok", false); out.put("error", "缺少 number"); return out; }
                i = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(num)));
            } else if ("sms_draft".equals(kind) || "sms".equals(kind)) {
                String num = req.optString("number", req.optString("phone", ""));
                if (num.isEmpty()) { out.put("ok", false); out.put("error", "缺少 number"); return out; }
                i = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(num)));
                i.putExtra("sms_body", req.optString("text", req.optString("message", "")));
            } else if ("share".equals(kind)) {
                i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, req.optString("text", ""));
                String title = req.optString("title", "");
                if (!title.isEmpty()) i.putExtra(Intent.EXTRA_SUBJECT, title);
            } else if ("navigate".equals(kind) || "map".equals(kind)) {
                String q = req.optString("query", req.optString("address", ""));
                double lat = req.optDouble("lat", Double.NaN), lng = req.optDouble("lng", Double.NaN);
                if (!q.isEmpty()) i = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(q)));
                else if (!Double.isNaN(lat) && !Double.isNaN(lng)) i = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:" + lat + "," + lng));
                else { out.put("ok", false); out.put("error", "缺少 query 或 lat/lng"); return out; }
            } else if ("settings".equals(kind)) {
                String sec = req.optString("section", "").toLowerCase(Locale.ROOT);
                String action = Settings.ACTION_SETTINGS;
                if ("wifi".equals(sec)) action = Settings.ACTION_WIFI_SETTINGS;
                else if ("bluetooth".equals(sec)) action = Settings.ACTION_BLUETOOTH_SETTINGS;
                else if ("sound".equals(sec)) action = Settings.ACTION_SOUND_SETTINGS;
                else if ("display".equals(sec)) action = Settings.ACTION_DISPLAY_SETTINGS;
                else if ("accessibility".equals(sec)) action = Settings.ACTION_ACCESSIBILITY_SETTINGS;
                else if ("apps".equals(sec) || "app".equals(sec)) {
                    action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS;
                    String pkg = req.optString("package", "");
                    i = pkg.isEmpty() ? new Intent(Settings.ACTION_APPLICATION_SETTINGS) : new Intent(action, Uri.parse("package:" + pkg));
                } else if ("storage".equals(sec)) action = Settings.ACTION_INTERNAL_STORAGE_SETTINGS;
                else if ("battery".equals(sec)) action = "android.settings.BATTERY_SAVER_SETTINGS";
                if (i == null) i = new Intent(action);
            } else {
                out.put("ok", false); out.put("error", "intent.kind 仅支持 alarm/timer/calendar/dial/sms_draft/share/navigate/settings");
                return out;
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            out.put("ok", true); out.put("started", true); out.put("kind", kind);
            out.put("note", "系统意图已拉起，部分系统应用会弹确认框，请 observe 查看并确认");
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", "拉起系统意图失败：" + t.getMessage()); } catch (Throwable ignore) {}
        }
        return out;
    }

    public static String listApps(Context ctx) {
        JSONObject out = new JSONObject();
        try {
            PackageManager pm = ctx.getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN, null);
            main.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> ris = pm.queryIntentActivities(main, 0);
            List<JSONObject> items = new ArrayList<JSONObject>();
            for (ResolveInfo ri : ris) {
                if (ri == null || ri.activityInfo == null) continue;
                JSONObject o = new JSONObject();
                String pkg = ri.activityInfo.packageName;
                String label = "";
                try { label = String.valueOf(ri.loadLabel(pm)); } catch (Throwable ignore) {}
                o.put("package", pkg);
                o.put("name", label.isEmpty() ? pkg : label);
                items.add(o);
            }
            Collections.sort(items, new Comparator<JSONObject>() {
                @Override public int compare(JSONObject a, JSONObject b) {
                    return a.optString("name").compareToIgnoreCase(b.optString("name"));
                }
            });
            JSONArray arr = new JSONArray();
            for (int i = 0; i < items.size() && i < 400; i++) arr.put(items.get(i));
            out.put("ok", true);
            out.put("apps", arr);
            out.put("count", arr.length());
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
        return out.toString();
    }

    public static String launchApp(Context ctx, String pkg, String name) {
        JSONObject out = new JSONObject();
        try {
            PackageManager pm = ctx.getPackageManager();
            String targetPkg = pkg == null ? "" : pkg.trim();
            String targetName = name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
            if (targetPkg.isEmpty()) {
                Intent main = new Intent(Intent.ACTION_MAIN, null);
                main.addCategory(Intent.CATEGORY_LAUNCHER);
                List<ResolveInfo> ris = pm.queryIntentActivities(main, 0);
                ResolveInfo hit = null;
                for (ResolveInfo ri : ris) {
                    if (ri == null || ri.activityInfo == null) continue;
                    String label = "";
                    try { label = String.valueOf(ri.loadLabel(pm)).toLowerCase(Locale.ROOT); } catch (Throwable ignore) {}
                    if (!targetName.isEmpty() && (label.equals(targetName) || label.contains(targetName) || targetName.contains(label))) { hit = ri; break; }
                }
                if (hit == null && !targetName.isEmpty()) {
                    for (ResolveInfo ri : ris) {
                        if (ri != null && ri.activityInfo != null && ri.activityInfo.packageName.toLowerCase(Locale.ROOT).contains(targetName)) { hit = ri; break; }
                    }
                }
                if (hit == null) {
                    out.put("ok", false);
                    out.put("error", "没有找到应用「" + (name == null ? "" : name) + "」，可先调用 apps 查看已安装应用");
                    return out.toString();
                }
                targetPkg = hit.activityInfo.packageName;
            }
            Intent launch = pm.getLaunchIntentForPackage(targetPkg);
            if (launch == null) {
                out.put("ok", false); out.put("error", "应用不可启动或未安装：" + targetPkg); return out.toString();
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(launch);
            out.put("ok", true);
            out.put("package", targetPkg);
            return out.toString();
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
        return out.toString();
    }

    // ------------------------------------------------------------------ 文件 / 命令 / APK 安装

    private static File workspaceDir(Context c) {
        File dir = new File(c.getExternalFilesDir(null), "agent_workspace");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private static File downloadsDir() {
        File d = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        if (d != null && !d.exists()) { try { d.mkdirs(); } catch (Throwable ignore) {} }
        return d;
    }

    private static boolean isUnder(File f, File root) {
        try {
            String p = f.getCanonicalPath();
            String r = root.getCanonicalPath();
            return p.equals(r) || p.startsWith(r + File.separator);
        } catch (Throwable t) { return false; }
    }

    private static File resolveSafe(Context ctx, String rawPath, boolean forWrite) throws Exception {
        File ws = workspaceDir(ctx);
        File dl = downloadsDir();
        String p = rawPath == null ? "" : rawPath.trim();
        if (p.isEmpty()) return ws;
        File f;
        if ("downloads".equalsIgnoreCase(p) || "下载".equals(p)) return dl;
        if (p.startsWith("downloads/") || p.startsWith("下载/")) f = new File(dl, p.substring(p.indexOf('/') + 1));
        else if (p.startsWith("/")) f = new File(p);
        else f = new File(ws, p);
        File canonical = f.getCanonicalFile();
        boolean ok = isUnder(canonical, ws) || isUnder(canonical, dl);
        if (!ok) {
            // 应用私有目录中的模型/插件文件也允许只读
            if (!forWrite && isUnder(canonical, ctx.getFilesDir().getParentFile())) ok = true;
        }
        if (!ok) throw new Exception("路径不在允许的读写目录内（仅支持酒馆工作区、下载目录与应用私有目录）");
        return canonical;
    }

    private static String relPath(Context ctx, File f) {
        try {
            String p = f.getCanonicalPath();
            String ws = workspaceDir(ctx).getCanonicalPath();
            String dl = downloadsDir().getCanonicalPath();
            if (p.startsWith(ws)) return "workspace/" + p.substring(ws.length()).replaceFirst("^/", "");
            if (p.startsWith(dl)) return "downloads/" + p.substring(dl.length()).replaceFirst("^/", "");
            return p;
        } catch (Throwable t) { return f.getAbsolutePath(); }
    }

    public static String fileAction(Context ctx, String jsonStr) {
        JSONObject out = new JSONObject();
        try {
            JSONObject req = new JSONObject(jsonStr == null || jsonStr.trim().isEmpty() ? "{}" : jsonStr);
            String act = req.optString("action", "list");
            if ("roots".equals(act)) {
                out.put("ok", true);
                out.put("workspace", workspaceDir(ctx).getAbsolutePath());
                out.put("downloads", downloadsDir().getAbsolutePath());
                out.put("note", "相对路径写入酒馆工作区；downloads/ 指向公共下载目录；支持 read/write/append/edit/delete/list/mkdir 与 install。");
                return out.toString();
            }
            if ("run".equals(act) || "shell".equals(act)) {
                String cmd = req.optString("command", req.optString("cmd", ""));
                return runShell(cmd, (long) req.optDouble("timeoutMs", 12000d));
            }
            if ("install".equals(act) || "install_apk".equals(act)) {
                File apk = resolveSafe(ctx, req.optString("path", ""), true);
                return installApk(ctx, apk);
            }
            if ("list".equals(act) || "ls".equals(act)) {
                File dir = resolveSafe(ctx, req.optString("path", ""), false);
                if (!dir.exists()) { out.put("ok", false); out.put("error", "目录不存在"); return out.toString(); }
                File[] fs = dir.listFiles();
                if (fs == null) fs = new File[0];
                List<File> files = new ArrayList<File>();
                for (File f : fs) files.add(f);
                Collections.sort(files, new Comparator<File>() {
                    @Override public int compare(File a, File b) {
                        if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
                        return a.getName().compareToIgnoreCase(b.getName());
                    }
                });
                JSONArray arr = new JSONArray();
                for (int i = 0; i < files.size() && i < 300; i++) {
                    File f = files.get(i);
                    JSONObject o = new JSONObject();
                    o.put("name", f.getName());
                    o.put("path", relPath(ctx, f));
                    o.put("dir", f.isDirectory());
                    o.put("size", f.length());
                    o.put("mtime", f.lastModified());
                    arr.put(o);
                }
                out.put("ok", true);
                out.put("path", relPath(ctx, dir));
                out.put("entries", arr);
                return out.toString();
            }
            if ("read".equals(act)) {
                File f = resolveSafe(ctx, req.optString("path", ""), false);
                if (!f.isFile()) { out.put("ok", false); out.put("error", "文件不存在"); return out.toString(); }
                int max = Math.max(1024, Math.min(400000, req.optInt("maxBytes", 180000)));
                byte[] data = readFileBytes(f);
                boolean truncated = data.length > max;
                byte[] use = truncated ? java.util.Arrays.copyOf(data, max) : data;
                boolean binary = false;
                for (int i = 0; i < Math.min(use.length, 4096); i++) if (use[i] == 0) { binary = true; break; }
                out.put("ok", true);
                out.put("path", relPath(ctx, f));
                out.put("size", f.length());
                out.put("truncated", truncated);
                if (binary) {
                    out.put("encoding", "base64");
                    out.put("content", Base64.encodeToString(use, Base64.NO_WRAP));
                } else {
                    out.put("encoding", "utf8");
                    out.put("content", new String(use, StandardCharsets.UTF_8));
                }
                return out.toString();
            }
            if ("write".equals(act) || "append".equals(act)) {
                File f = resolveSafe(ctx, req.optString("path", req.optString("name", "")), true);
                if (f == null || f.equals(workspaceDir(ctx))) { out.put("ok", false); out.put("error", "缺少目标文件名"); return out.toString(); }
                if (f.getParentFile() != null && !f.getParentFile().exists()) f.getParentFile().mkdirs();
                byte[] data;
                String b64 = req.optString("base64", "");
                if (!b64.isEmpty()) {
                    data = Base64.decode(b64, Base64.DEFAULT);
                } else {
                    data = req.optString("content", "").getBytes(StandardCharsets.UTF_8);
                }
                FileOutputStream fo = new FileOutputStream(f, "append".equals(act));
                try { fo.write(data); fo.flush(); } finally { try { fo.close(); } catch (Throwable ignore) {} }
                out.put("ok", true);
                out.put("path", relPath(ctx, f));
                out.put("bytes", data.length);
                out.put("appended", "append".equals(act));
                return out.toString();
            }
            if ("edit".equals(act)) {
                File f = resolveSafe(ctx, req.optString("path", ""), true);
                if (!f.isFile()) { out.put("ok", false); out.put("error", "文件不存在"); return out.toString(); }
                String old = new String(readFileBytes(f), StandardCharsets.UTF_8);
                String find = req.optString("find", req.optString("old", ""));
                String replace = req.optString("replace", req.optString("new", ""));
                if (find.isEmpty()) { out.put("ok", false); out.put("error", "缺少 find/旧文本"); return out.toString(); }
                boolean all = req.optBoolean("all", false);
                int count = 0;
                String next;
                if (all) {
                    StringBuilder sb = new StringBuilder(); int from = 0, idx;
                    while ((idx = old.indexOf(find, from)) >= 0) { sb.append(old, from, idx).append(replace); from = idx + find.length(); count++; }
                    sb.append(old.substring(from)); next = sb.toString();
                } else {
                    int idx = old.indexOf(find);
                    if (idx >= 0) { next = old.substring(0, idx) + replace + old.substring(idx + find.length()); count = 1; }
                    else next = old;
                }
                if (count == 0) { out.put("ok", false); out.put("error", "没有找到要替换的文本"); return out.toString(); }
                FileOutputStream fo = new FileOutputStream(f, false);
                try { fo.write(next.getBytes(StandardCharsets.UTF_8)); fo.flush(); } finally { try { fo.close(); } catch (Throwable ignore) {} }
                out.put("ok", true);
                out.put("path", relPath(ctx, f));
                out.put("replacements", count);
                return out.toString();
            }
            if ("delete".equals(act) || "rm".equals(act)) {
                File f = resolveSafe(ctx, req.optString("path", ""), true);
                if (f.equals(workspaceDir(ctx)) || f.equals(downloadsDir())) {
                    out.put("ok", false); out.put("error", "不允许删除根目录"); return out.toString();
                }
                if (!f.exists()) { out.put("ok", false); out.put("error", "文件不存在"); return out.toString(); }
                boolean ok = deleteTree(f);
                out.put("ok", ok);
                out.put("path", relPath(ctx, f));
                return out.toString();
            }
            if ("mkdir".equals(act)) {
                File dir = resolveSafe(ctx, req.optString("path", ""), true);
                boolean ok = dir.exists() || dir.mkdirs();
                out.put("ok", ok);
                out.put("path", relPath(ctx, dir));
                return out.toString();
            }
            out.put("ok", false);
            out.put("error", "未知文件动作：" + act);
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
        return out.toString();
    }

    private static byte[] readFileBytes(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[16384]; int r;
            while ((r = in.read(buf)) > 0) bo.write(buf, 0, r);
            return bo.toByteArray();
        } finally { try { in.close(); } catch (Throwable ignore) {} }
    }

    private static boolean deleteTree(File f) {
        if (f == null || !f.exists()) return true;
        if (f.isDirectory()) {
            File[] fs = f.listFiles();
            if (fs != null) for (File c : fs) if (!deleteTree(c)) return false;
        }
        return f.delete();
    }

    private static String runShell(String cmd, long timeoutMs) {
        JSONObject out = new JSONObject();
        try {
            if (cmd == null || cmd.trim().isEmpty()) { out.put("ok", false); out.put("error", "缺少命令"); return out.toString(); }
            ProcessBuilder pb = new ProcessBuilder("sh", "-c", cmd);
            pb.redirectErrorStream(true);
            final Process p = pb.start();
            final StringBuffer sb = new StringBuffer();
            Thread reader = new Thread(new Runnable() {
                @Override public void run() {
                    InputStream in = p.getInputStream();
                    try {
                        byte[] buf = new byte[4096]; int r;
                        while ((r = in.read(buf)) > 0) {
                            if (sb.length() < 20000) sb.append(new String(buf, 0, r, StandardCharsets.UTF_8));
                        }
                    } catch (Throwable ignore) {} finally { try { in.close(); } catch (Throwable ignore) {} }
                }
            }, "silong-agent-cmd");
            reader.setDaemon(true); reader.start();
            boolean done = p.waitFor(Math.max(500, Math.min(60000, timeoutMs)), TimeUnit.MILLISECONDS);
            if (!done) { try { p.destroyForcibly(); } catch (Throwable ignore) {} }
            try { reader.join(300); } catch (Throwable ignore) {}
            out.put("ok", done);
            out.put("code", done ? p.exitValue() : -1);
            out.put("output", sb.toString());
            if (!done) out.put("error", "命令超时，已终止");
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
        return out.toString();
    }

    private static String installApk(Context ctx, File apk) {
        JSONObject out = new JSONObject();
        try {
            if (apk == null || !apk.isFile()) { out.put("ok", false); out.put("error", "APK 文件不存在"); return out.toString(); }
            if (!apk.getName().toLowerCase(Locale.ROOT).endsWith(".apk")) { out.put("ok", false); out.put("error", "只能安装 .apk 文件"); return out.toString(); }
            if (Build.VERSION.SDK_INT >= 26 && !ctx.getPackageManager().canRequestPackageInstalls()) {
                try {
                    Intent s = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.getPackageName()));
                    s.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    ctx.startActivity(s);
                } catch (Throwable ignore) {}
                out.put("ok", false);
                out.put("needInstallPermission", true);
                out.put("error", "请先允许本应用「安装未知应用」，授权后重试安装");
                return out.toString();
            }
            Uri uri = null;
            try {
                Class<?> fp = Class.forName("androidx.core.content.FileProvider");
                Method m = fp.getMethod("getUriForFile", Context.class, String.class, File.class);
                uri = (Uri) m.invoke(null, ctx, "silong.gay.pro.fileprovider", apk);
            } catch (Throwable ignore) {}
            Intent i = new Intent(Intent.ACTION_VIEW);
            if (uri != null) i.setDataAndType(uri, "application/vnd.android.package-archive");
            else i.setDataAndType(Uri.fromFile(apk), "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            out.put("ok", true);
            out.put("path", apk.getAbsolutePath());
            out.put("message", "已打开系统安装确认页；是否安装由你在系统弹窗中决定");
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
        return out.toString();
    }
}