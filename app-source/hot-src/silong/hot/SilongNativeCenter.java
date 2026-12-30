package silong.hot;
import silong.gay.*;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 原生设置 · 功能中心（10.7.1）：
 * 全部核心能力写进 Java 原生界面与 SharedPreferences，不再依赖网页：
 * 更新极速下载 / 原生下载引擎（HTTP 多线程 + 磁力 BT）/ 安全开关 / 局域网互控 / 本地模型调优。
 */
public final class SilongNativeCenter {
    private static final int COL_BG = 0xCC1A1A1A;
    private static final int COL_CARD = 0x661F1F1F;
    private static final int COL_LINE = 0x4DFFFFFF;
    private static final int COL_TEXT = 0xFFECECEC;
    private static final int COL_TXT2 = 0xFFB3B3B3;
    private static final int COL_ACCENT = 0xFFE6E6E6;
    private static final int COL_GREEN = 0xFF34D399;
    private static final int COL_RED = 0xFFFF6B81;
    private static final String UPDATE_URL = "https://haku-gen.github.io/Gay.Pro/update_config.xml";
    private static final String PREF_APP = "app_prefs";

    private SilongNativeCenter() {}

    private static int dp(Context c, int v) { return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f); }

    private static GradientDrawable round(int fill, int stroke, int radiusDp, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        if (stroke != 0) g.setStroke(dp(c, 1), stroke);
        return g;
    }

    private static TextView title(Activity a, String text, float sp, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setText(text);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(dp(a, 3), 1f);
        return t;
    }

    private static LinearLayout card(Activity a, LinearLayout parent, String heading) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(a, 14), dp(a, 13), dp(a, 14), dp(a, 14));
        box.setBackground(round(COL_CARD, COL_LINE, 16, a));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(a, 7), 0, dp(a, 7));
        box.setLayoutParams(lp);
        TextView h = title(a, heading, 15.5f, COL_ACCENT, true);
        h.setPadding(0, 0, 0, dp(a, 8));
        box.addView(h);
        parent.addView(box);
        return box;
    }

    private static Button button(Activity a, String text, boolean primary, View.OnClickListener l) {
        Button b = new Button(a);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        b.setTextColor(primary ? 0xFFFFFFFF : COL_TEXT);
        b.setPadding(dp(a, 12), dp(a, 7), dp(a, 12), dp(a, 7));
        b.setMinHeight(dp(a, 40));
        b.setMinWidth(0);
        b.setBackground(round(primary ? 0x4DFFFFFF : 0x331F1F1F, primary ? 0x66FFFFFF : COL_LINE, 11, a));
        b.setOnClickListener(l);
        return b;
    }

    private static LinearLayout row(Activity a) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(a, 4), 0, dp(a, 4));
        r.setLayoutParams(lp);
        return r;
    }

    private static void addWeighted(LinearLayout r, View v, float weight) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, weight);
        lp.setMargins(dp(r.getContext(), 3), 0, dp(r.getContext(), 3), 0);
        r.addView(v, lp);
    }

    private static EditText edit(Activity a, String value, int inputType, String hint) {
        EditText e = new EditText(a);
        e.setText(value == null ? "" : value);
        e.setHint(hint == null ? "" : hint);
        e.setTextColor(COL_TEXT);
        e.setHintTextColor(0xFF8F8F8F);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        e.setSingleLine(true);
        e.setInputType(inputType);
        e.setBackground(round(0x66101010, COL_LINE, 10, a));
        e.setPadding(dp(a, 10), dp(a, 8), dp(a, 10), dp(a, 8));
        return e;
    }

    private static TextView label(Activity a, String text) {
        TextView t = title(a, text, 12.5f, COL_TXT2, false);
        t.setPadding(dp(a, 2), dp(a, 4), 0, dp(a, 2));
        return t;
    }

    private static Switch toggle(Activity a, String text, boolean checked) {
        Switch s = new Switch(a);
        s.setText(text);
        s.setTextColor(COL_TEXT);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        s.setChecked(checked);
        s.setPadding(0, dp(a, 3), 0, dp(a, 3));
        return s;
    }

    private static int parseInt(EditText e, int def, int min, int max) {
        try {
            int v = Integer.parseInt(e.getText().toString().trim());
            return Math.max(min, Math.min(max, v));
        } catch (Throwable t) { return def; }
    }

    private static void toast(Activity a, String s) {
        try { Toast.makeText(a, s, Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {}
    }

    private static String versionName(Context c) {
        try { PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0); return pi.versionName == null ? "" : pi.versionName; }
        catch (Throwable t) { return ""; }
    }

    private static int[] verArr(String v) {
        if (v == null) return new int[0];
        String s = v.trim();
        if (s.startsWith("v") || s.startsWith("V")) s = s.substring(1);
        List<Integer> out = new ArrayList<Integer>();
        int cur = -1;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') { if (cur < 0) cur = 0; cur = cur * 10 + (ch - '0'); }
            else if (cur >= 0) { out.add(cur); cur = -1; }
        }
        if (cur >= 0) out.add(cur);
        int[] arr = new int[out.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = out.get(i);
        return arr;
    }

    private static int cmpVer(String a, String b) {
        int[] x = verArr(a), y = verArr(b);
        int n = Math.max(x.length, y.length);
        for (int i = 0; i < n; i++) {
            int p = i < x.length ? x[i] : 0, q = i < y.length ? y[i] : 0;
            if (p != q) return p > q ? 1 : -1;
        }
        return 0;
    }

    private static String pick(String xml, String tag) {
        try {
            Matcher m = Pattern.compile("<" + tag + ">([\\s\\S]*?)</" + tag + ">").matcher(xml);
            if (m.find()) return m.group(1).replace("<![CDATA[", "").replace("]]>", "").trim();
        } catch (Throwable ignore) {}
        return "";
    }

    public static void open(final Activity a) {
        try {
            final AlertDialog dlg = new AlertDialog.Builder(a).setView(build(a)).create();
            dlg.show();
            try {
                if (dlg.getWindow() != null) {
                    dlg.getWindow().setBackgroundDrawable(round(COL_BG, COL_LINE, 18, a));
                    dlg.getWindow().setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.94), -2);
                }
            } catch (Throwable ignore) {}
            try { UiV2Helper.styleVioletDialog(dlg); } catch (Throwable ignore) {}
        } catch (Throwable t) {
            toast(a, "原生设置打开失败：" + t.getMessage());
        }
    }

    private static View build(final Activity a) {
        final ScrollView sv = new ScrollView(a);
        sv.setBackgroundColor(0x00000000);
        sv.setFillViewport(true);
        final LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(a, 16), dp(a, 16), dp(a, 16), dp(a, 18));
        sv.addView(root);

        root.addView(title(a, "原生设置 · 功能中心", 20f, COL_ACCENT, true));
        TextView sub = title(a, "以下设置全部写入 Java 原生层并即时生效：极速更新、原生下载（HTTP 多线程 + 磁力/BT）、安全检测、局域网互控、本地模型调优。", 12f, COL_TXT2, false);
        sub.setPadding(0, dp(a, 5), 0, dp(a, 8));
        root.addView(sub);

        /* ---------------- 1. 更新下载 ---------------- */
        LinearLayout up = card(a, root, "① 更新下载（极速多线程 + 完整校验）");
        final TextView upInfo = title(a, "当前版本 " + versionName(a) + " · 更新引擎：多线程 Range 分片（与嗅探下载共用线程数）", 12.5f, COL_TXT2, false);
        up.addView(upInfo);
        TextView upNote = title(a, "下载完成自动校验 APK 的 ZIP 完整性/CRC、包名与签名一致性，校验通过后才唤起安装；安装包损坏会报错并删除。", 12f, COL_TXT2, false);
        upNote.setPadding(0, dp(a, 4), 0, dp(a, 6));
        up.addView(upNote);
        LinearLayout upRow = row(a);
        addWeighted(upRow, button(a, "检查更新", true, new View.OnClickListener() {
            @Override public void onClick(View v) { checkUpdate(a, upInfo); }
        }), 1f);
        addWeighted(upRow, button(a, "下载更新管理", false, new View.OnClickListener() {
            @Override public void onClick(View v) { openDownloadManager(a); }
        }), 1f);
        addWeighted(upRow, button(a, "打开下载目录", false, new View.OnClickListener() {
            @Override public void onClick(View v) { toast(a, "下载目录：" + SilongDownloadEngine.defaultDir(a).getAbsolutePath()); }
        }), 1f);
        up.addView(upRow);

        /* ---------------- 2. 原生下载引擎 ---------------- */
        LinearLayout dl = card(a, root, "② 原生下载引擎（Gopeed 同类能力 · Java 原生）");
        SharedPreferences eng = a.getSharedPreferences(SilongDownloadEngine.PREF_ENGINE, Context.MODE_PRIVATE);
        final EditText edThreads = edit(a, String.valueOf(SilongDownloadEngine.threads(a)), InputType.TYPE_CLASS_NUMBER, "2-12");
        final EditText edDir = edit(a, SilongDownloadEngine.defaultDir(a).getAbsolutePath(), InputType.TYPE_CLASS_TEXT, "保存目录");
        dl.addView(label(a, "多线程分片数（2-12，与嗅探/更新下载共用）"));
        dl.addView(edThreads);
        dl.addView(label(a, "下载保存目录"));
        dl.addView(edDir);
        dl.addView(button(a, "保存下载设置", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                int n = parseInt(edThreads, 6, 2, 12);
                edThreads.setText(String.valueOf(n));
                String j = SilongDownloadEngine.setConfig(a, n, edDir.getText().toString());
                String dir = SilongDownloadEngine.defaultDir(a).getAbsolutePath();
                edDir.setText(dir);
                toast(a, "已保存：线程 " + n + " · 目录 " + dir);
            }
        }));
        dl.addView(label(a, "粘贴链接（HTTP/HTTPS 直链 或 magnet 磁力 / .torrent 种子链接 / ed2k）"));
        final EditText edUrl = edit(a, "", InputType.TYPE_TEXT_VARIATION_URI, "magnet:?xt=urn:btih:... 或 https://...");
        dl.addView(edUrl);
        final TextView dlStatus = title(a, "暂无下载任务", 12f, COL_TXT2, false);
        dlStatus.setPadding(0, dp(a, 7), 0, 0);
        dlStatus.setLineSpacing(dp(a, 2), 1f);
        LinearLayout dlRow = row(a);
        addWeighted(dlRow, button(a, "开始下载", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                String u = edUrl.getText().toString().trim();
                if (u.isEmpty()) { toast(a, "请先粘贴链接"); return; }
                if (u.contains("\n")) u = u.trim().split("\\n+")[0].trim();
                String r = SilongDownloadEngine.startAny(a, u, "");
                try {
                    JSONObject o = new JSONObject(r);
                    if (o.optBoolean("ok")) { toast(a, "已加入原生下载队列"); edUrl.setText(""); refreshDl(dlStatus); }
                    else toast(a, "失败：" + o.optString("error")); 
                } catch (Throwable t) { toast(a, "失败：" + r); }
            }
        }), 1f);
        addWeighted(dlRow, button(a, "任务管理", false, new View.OnClickListener() {
            @Override public void onClick(View v) { openDownloadManager(a); }
        }), 1f);
        addWeighted(dlRow, button(a, "刷新", false, new View.OnClickListener() {
            @Override public void onClick(View v) { refreshDl(dlStatus); }
        }), 1f);
        dl.addView(dlRow);
        dl.addView(dlStatus);
        TextView btInfo = title(a, "磁力/BT 由内置 jlibtorrent 引擎（DHT + Tracker）下载" + (SilongTorrentEngine.isAvailable() ? "，当前可用。" : "，当前初始化失败：" + SilongTorrentEngine.initError()), 11.5f, SilongTorrentEngine.isAvailable() ? COL_GREEN : COL_RED, false);
        btInfo.setPadding(0, dp(a, 5), 0, 0);
        dl.addView(btInfo);

        /* ---------------- 3. 安全检测 ---------------- */
        LinearLayout sec = card(a, root, "③ 安全检测（原生拦截）");
        final Switch swWeb = toggle(a, "网站访问安全检测（默认开启）", SilongSecurity.isWebEnabled(a));
        final Switch swFile = toggle(a, "下载文件安全检测（默认开启）", SilongSecurity.isFileEnabled(a));
        swWeb.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            SilongSecurity.setEnabled(a, swWeb.isChecked(), swFile.isChecked());
            toast(a, "网站安全检测：" + (swWeb.isChecked() ? "已开启" : "已关闭"));
        }});
        swFile.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            SilongSecurity.setEnabled(a, swWeb.isChecked(), swFile.isChecked());
            toast(a, "文件下载检测：" + (swFile.isChecked() ? "已开启" : "已关闭"));
        }});
        sec.addView(swWeb);
        sec.addView(swFile);
        TextView secNote = title(a, "遇到可执行文件/压缩包/脚本类下载链接时原生拦截，弹窗提供三个选项：立即检测 / 无视风险继续 / 取消；检测后再次确认是否继续。", 11.5f, COL_TXT2, false);
        sec.addView(secNote);

        /* ---------------- 4. 局域网互控 ---------------- */
        LinearLayout lan = card(a, root, "④ 局域网互控（6 位配对码）");
        final TextView lanStatus = title(a, "正在读取…", 12f, COL_TXT2, false);
        lanStatus.setLineSpacing(dp(a, 2), 1f);
        lan.addView(lanStatus);
        final SilongNative nat = new SilongNative(a);
        LinearLayout lanRow = row(a);
        addWeighted(lanRow, button(a, "启动接收站", true, new View.OnClickListener() {
            @Override public void onClick(View v) { try { nat.startLanHub(); } catch (Throwable ignore) {} refreshLan(nat, lanStatus); toast(a, "互控接收站已启动"); }
        }), 1f);
        addWeighted(lanRow, button(a, "停止", false, new View.OnClickListener() {
            @Override public void onClick(View v) { try { nat.stopLanHub(); } catch (Throwable ignore) {} refreshLan(nat, lanStatus); toast(a, "已停止接收站"); }
        }), 1f);
        lan.addView(lanRow);
        LinearLayout lanRow2 = row(a);
        addWeighted(lanRow2, button(a, "无障碍授权", false, new View.OnClickListener() {
            @Override public void onClick(View v) { try { nat.openAccessibilitySettings(); } catch (Throwable ignore) {} }
        }), 1f);
        addWeighted(lanRow2, button(a, "刷新状态", false, new View.OnClickListener() {
            @Override public void onClick(View v) { refreshLan(nat, lanStatus); }
        }), 1f);
        lan.addView(lanRow2);
        TextView lanNote = title(a, "两台安装资源库的设备在同一局域网可互看屏幕、远程点击/滑动/返回，配对码只存本机；截屏与手势需要开启无障碍服务。", 11.5f, COL_TXT2, false);
        lanNote.setPadding(0, dp(a, 5), 0, 0);
        lan.addView(lanNote);

        /* ---------------- 5. 本地模型调优 ---------------- */
        LinearLayout llm = card(a, root, "⑤ 本地模型调优（写入酒馆原生参数）");
        SharedPreferences tp = a.getSharedPreferences("tavern_prefs", Context.MODE_PRIVATE);
        SharedPreferences ap = a.getSharedPreferences(PREF_APP, Context.MODE_PRIVATE);
        final EditText edCtx = edit(a, String.valueOf(tp.getInt("ctx", 1024)), InputType.TYPE_CLASS_NUMBER, "1024-8192");
        final EditText edCpu = edit(a, String.valueOf(tp.getInt("threads", 4)), InputType.TYPE_CLASS_NUMBER, "1-8");
        final EditText edMaxTok = edit(a, String.valueOf(tp.getInt("max_tokens", 0)), InputType.TYPE_CLASS_NUMBER, "0=无上限（自动）");
        final EditText edGpu = edit(a, String.valueOf(ap.getInt("slx_llm_gpu", -1)), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED, "-1=自动");
        final EditText edBatch = edit(a, String.valueOf(ap.getInt("slx_llm_batch", 256)), InputType.TYPE_CLASS_NUMBER, "默认 256");
        final EditText edKv = edit(a, ap.getString("slx_llm_kv", "f16"), InputType.TYPE_CLASS_TEXT, "f16 / q8_0 / stable");
        llm.addView(label(a, "上下文长度（ctx，默认 1024）"));
        llm.addView(edCtx);
        llm.addView(label(a, "CPU 核心数 / 线程数（默认 4）"));
        llm.addView(edCpu);
        llm.addView(label(a, "单次最大输出 tokens（默认 0 = 无上限，按剩余上下文自动判断）"));
        llm.addView(edMaxTok);
        llm.addView(label(a, "GPU 层数（-1 自动，0 纯 CPU）"));
        llm.addView(edGpu);
        llm.addView(label(a, "批处理大小（batch，默认 256）"));
        llm.addView(edBatch);
        llm.addView(label(a, "KV 缓存类型（f16 最稳定 / q8_0 / stable）"));
        llm.addView(edKv);
        llm.addView(button(a, "保存模型设置", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                int ctx = parseInt(edCtx, 1024, 1024, 8192);
                int cpu = parseInt(edCpu, 4, 1, 8);
                int maxTok = parseInt(edMaxTok, 0, 0, 8192);
                int gpu = -1;
                try { gpu = Integer.parseInt(edGpu.getText().toString().trim()); } catch (Throwable ignore) {}
                if (gpu < -1) gpu = -1;
                int batch = parseInt(edBatch, 256, 32, 2048);
                String kv = edKv.getText().toString().trim().toLowerCase(Locale.ROOT);
                if (!("stable".equals(kv) || "q8_0".equals(kv) || "f16".equals(kv))) kv = "f16";
                edCtx.setText(String.valueOf(ctx)); edCpu.setText(String.valueOf(cpu)); edMaxTok.setText(String.valueOf(maxTok)); edGpu.setText(String.valueOf(gpu));
                edBatch.setText(String.valueOf(batch)); edKv.setText(kv);
                SharedPreferences.Editor te = tp.edit();
                te.putInt("ctx", ctx).putInt("threads", cpu).putInt("max_tokens", maxTok).putBoolean("cfg_v13", true).putBoolean("cfg_v15", true).apply();
                SharedPreferences.Editor ae = ap.edit();
                ae.putInt("slx_llm_gpu", gpu).putInt("slx_llm_batch", batch).putString("slx_llm_kv", kv).apply();
                toast(a, "已保存：ctx " + ctx + " · 线程 " + cpu + " · 最大输出 " + (maxTok == 0 ? "无上限(自动)" : maxTok) + " · GPU " + gpu + " · batch " + batch + " · KV " + kv);
            }
        }));
        TextView llmNote = title(a, "默认：上下文 1024 · 线程 4 · 最大输出 0（无上限，UI 自动判断）· GPU 自动 · 批处理 256 · KV f16。以上参数与酒馆「设置 → 生成参数」双向同步；上下文/线程/GPU/批处理/缓存在下次重新加载模型后生效，最大输出立即用于下次生成。", 11.5f, COL_TXT2, false);
        llmNote.setPadding(0, dp(a, 5), 0, 0);
        llm.addView(llmNote);

        /* ---------------- 定时刷新 ---------------- */
        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable tick = new Runnable() {
            @Override public void run() {
                try { refreshDl(dlStatus); refreshLan(nat, lanStatus); } catch (Throwable ignore) {}
                h.postDelayed(this, 1300);
            }
        };
        sv.post(new Runnable() { @Override public void run() { h.post(tick); } });
        sv.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) {}
            @Override public void onViewDetachedFromWindow(View v) { try { h.removeCallbacks(tick); } catch (Throwable ignore) {} }
        });
        refreshDl(dlStatus);
        refreshLan(nat, lanStatus);
        return sv;
    }

    private static void refreshDl(TextView tv) {
        if (tv == null) return;
        try { tv.setText(SilongDownloadEngine.summaryText(tv.getContext())); } catch (Throwable ignore) {}
    }

    private static void refreshLan(SilongNative nat, TextView tv) {
        if (tv == null) return;
        try {
            JSONObject o = new JSONObject(nat.getLanInfo());
            StringBuilder sb = new StringBuilder();
            sb.append("接收站：").append(o.optBoolean("running", false) ? "运行中" : "未启动")
              .append(" · 配对码：").append(o.optString("code", "------")).append("\n")
              .append("本机地址：").append(o.optString("ip", "-")).append(":").append(o.optInt("port", SilongNative.HTTP_PORT))
              .append(" · 无障碍：").append(o.optBoolean("accessibility", false) ? "已开启" : "未开启").append("\n")
              .append("保存目录：").append(o.optString("shareDir", "-"));
            tv.setText(sb.toString());
        } catch (Throwable t) { tv.setText("读取局域网状态失败"); }
    }

    /** 原生任务管理：点击任务可暂停/继续/删除。 */
    public static void openDownloadManager(final Activity a) {
        try {
            JSONObject o = new JSONObject(SilongDownloadEngine.listJson());
            final JSONArray arr = o.optJSONArray("tasks");
            if (arr == null || arr.length() == 0) { toast(a, "暂无下载任务"); return; }
            final List<JSONObject> items = new ArrayList<JSONObject>();
            List<String> labels = new ArrayList<String>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject t = arr.optJSONObject(i);
                if (t == null) continue;
                items.add(t);
                String st = t.optString("status");
                String stName = "running".equals(st) ? "下载中" : "paused".equals(st) ? "已暂停" : "done".equals(st) ? "已完成" : ("error".equals(st) || "failed".equals(st)) ? "失败" : "metadata".equals(st) ? "获取种子信息" : st;
                labels.add("[" + t.optString("type").toUpperCase(Locale.ROOT) + "] " + t.optString("name") + "\n" + stName + " " + t.optInt("percent") + "%" + (t.optString("error").isEmpty() ? "" : " · " + t.optString("error")));
            }
            final String[] labelArr = labels.toArray(new String[0]);
            new AlertDialog.Builder(a).setTitle("原生下载任务（" + items.size() + "）")
                .setItems(labelArr, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        final JSONObject t = items.get(which);
                        final String id = t.optString("id");
                        final String st = t.optString("status");
                        final String type = t.optString("type");
                        String[] ops = ("paused".equals(st)) ? new String[]{"继续下载", "删除任务"} : ("running".equals(st) || "downloading".equals(st) || "metadata".equals(st)) ? new String[]{"暂停", "删除任务"} : new String[]{"删除任务"};
                        new AlertDialog.Builder(a).setTitle(t.optString("name"))
                            .setItems(ops, new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface dd, int w) {
                                    try {
                                        String op = ("paused".equals(st)) ? (w == 0 ? "resume" : "remove") : (("running".equals(st) || "downloading".equals(st) || "metadata".equals(st)) ? (w == 0 ? "pause" : "remove") : "remove");
                                        String r;
                                        if ("bt".equals(type)) {
                                            if ("pause".equals(op)) r = SilongTorrentEngine.pause(id);
                                            else if ("resume".equals(op)) r = SilongTorrentEngine.resume(id);
                                            else r = SilongTorrentEngine.remove(id);
                                        } else {
                                            if ("pause".equals(op)) r = SilongDownloadEngine.pause(id);
                                            else if ("resume".equals(op)) r = SilongDownloadEngine.resume(a, id);
                                            else r = SilongDownloadEngine.remove(id);
                                        }
                                        JSONObject jo = new JSONObject(r);
                                        toast(a, jo.optBoolean("ok") ? "操作完成" : ("操作失败：" + jo.optString("error")));
                                    } catch (Throwable e) { toast(a, "操作失败：" + e.getMessage()); }
                                }
                            }).setNegativeButton("取消", null).show();
                    }
                }).setNegativeButton("关闭", null).show();
        } catch (Throwable t) { toast(a, "读取任务失败：" + t.getMessage()); }
    }

    /** 检查更新并走原生三按钮强提示（立即更新 / 后台更新 / 暂不更新），默认弱提醒逻辑不变。 */
    public static void checkUpdate(final Activity a, final TextView statusView) {
        final String cur = versionName(a);
        if (statusView != null) statusView.setText("正在检查更新… 当前版本 " + cur);
        new Thread(new Runnable() {
            @Override public void run() {
                HttpURLConnection c = null;
                try {
                    c = (HttpURLConnection) new URL(UPDATE_URL + "?t=" + System.currentTimeMillis()).openConnection();
                    c.setConnectTimeout(15000); c.setReadTimeout(20000);
                    c.setRequestProperty("User-Agent", "SilongResource/" + cur);
                    c.setRequestProperty("Cache-Control", "no-cache");
                    BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder(); String line;
                    while ((line = br.readLine()) != null) sb.append(line).append('\n');
                    br.close();
                    String xml = sb.toString();
                    final String ver = pick(xml, "version");
                    final String log = pick(xml, "log");
                    final String url = pick(xml, "url");
                    if (ver.isEmpty() || url.isEmpty()) throw new Exception("更新配置格式错误");
                    final boolean newer = cmpVer(ver, cur) > 0;
                    a.runOnUiThread(new Runnable() {
                        @Override public void run() {
                            if (statusView != null) statusView.setText("当前版本 " + cur + " · 最新版本 " + ver + (newer ? "（可更新）" : "（已是最新）"));
                            SharedPreferences sp = a.getSharedPreferences(PREF_APP, Context.MODE_PRIVATE);
                            if (newer) {
                                sp.edit().putString("pref_pending_update_version", ver).apply();
                                try { SilongUpdateHelper.refreshBadge(a); } catch (Throwable ignore) {}
                                new AlertDialog.Builder(a)
                                    .setTitle("发现新版本 " + ver)
                                    .setMessage(log == null || log.isEmpty() ? "已检测到新版本，是否立即极速下载并校验安装？" : log)
                                    .setPositiveButton("立即更新", new DialogInterface.OnClickListener() {
                                        @Override public void onClick(DialogInterface d, int w) { startUpdateService(a, url, ver); }
                                    })
                                    .setNeutralButton("后台更新", new DialogInterface.OnClickListener() {
                                        @Override public void onClick(DialogInterface d, int w) { startUpdateService(a, url, ver); toast(a, "已在后台极速下载，完成后通知安装"); }
                                    })
                                    .setNegativeButton("暂不更新", new DialogInterface.OnClickListener() {
                                        @Override public void onClick(DialogInterface d, int w) { sp.edit().putString("pref_pending_update_version", ver).apply(); toast(a, "已设置弱提醒：设置按钮显示红点"); }
                                    }).show();
                            } else {
                                sp.edit().remove("pref_pending_update_version").apply();
                                try { SilongUpdateHelper.refreshBadge(a); } catch (Throwable ignore) {}
                                toast(a, "当前已是最新版本 " + cur);
                            }
                        }
                    });
                } catch (final Throwable e) {
                    a.runOnUiThread(new Runnable() { @Override public void run() {
                        if (statusView != null) statusView.setText("检查更新失败：" + e.getMessage());
                        toast(a, "检查更新失败：" + e.getMessage());
                    }});
                } finally { try { if (c != null) c.disconnect(); } catch (Throwable ignore) {} }
            }
        }, "SilongUpdateCheck").start();
    }

    public static void startUpdateService(Context c, String url, String version) {
        try {
            Intent i = new Intent();
            i.setClassName(c.getPackageName(), "silong.gay.MainActivity$BackgroundDownloadService");
            i.putExtra("downloadUrl", url);
            i.putExtra("version", version);
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
            SharedPreferences sp = c.getSharedPreferences(PREF_APP, Context.MODE_PRIVATE);
            sp.edit().putString("pref_pending_update_version", version).apply();
        } catch (Throwable t) {
            try { Toast.makeText(c, "启动更新下载失败：" + t.getMessage(), Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {}
        }
    }
}