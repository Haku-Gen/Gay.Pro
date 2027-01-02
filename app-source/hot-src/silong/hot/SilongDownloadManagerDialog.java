package silong.hot;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * 热更版「下载管理器」：每 0.7 秒实时刷新原生下载引擎进度 / 速度 / 状态，
 * 解决旧版弹窗只读一次 SilongDownloadStore、下载进度永远停在 0% 的问题。
 */
public final class SilongDownloadManagerDialog {
    private SilongDownloadManagerDialog() {}

    public static void show(final Activity a) {
        if (a == null) return;
        a.runOnUiThread(new Runnable() {
            @Override public void run() {
                try {
                    final LinearLayout root = new LinearLayout(a);
                    root.setOrientation(LinearLayout.VERTICAL);
                    root.setPadding(dp(a, 18), dp(a, 12), dp(a, 18), dp(a, 8));

                    final TextView tip = new TextView(a);
                    tip.setText("实时进度 · 每 0.7 秒自动刷新");
                    tip.setTextSize(12f);
                    tip.setTextColor(Color.parseColor("#666666"));
                    root.addView(tip, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                    final ScrollView scroll = new ScrollView(a);
                    final LinearLayout list = new LinearLayout(a);
                    list.setOrientation(LinearLayout.VERTICAL);
                    scroll.addView(list, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                    root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 430)));

                    final AlertDialog dialog = new AlertDialog.Builder(a)
                            .setTitle("下载管理器")
                            .setView(root)
                            .setNegativeButton("关闭", null)
                            .create();

                    final Handler handler = new Handler(Looper.getMainLooper());
                    final Runnable[] tick = new Runnable[1];
                    tick[0] = new Runnable() {
                        @Override public void run() {
                            if (!dialog.isShowing()) return;
                            try {
                                int sy = scroll.getScrollY();
                                buildRows(a, list);
                                scroll.post(new Runnable() { @Override public void run() { scroll.setScrollY(sy); } });
                            } catch (Throwable ignore) {}
                            handler.postDelayed(this, 700L);
                        }
                    };
                    dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
                        @Override public void onDismiss(DialogInterface d) {
                            handler.removeCallbacks(tick[0]);
                        }
                    });
                    dialog.show();
                    buildRows(a, list);
                    handler.postDelayed(tick[0], 700L);
                } catch (Throwable t) {
                    try { Toast.makeText(a, "打开下载管理器失败：" + t.getMessage(), Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {}
                }
            }
        });
    }

    private static void buildRows(final Activity a, final LinearLayout list) {
        list.removeAllViews();
        Set<String> engineKeys = new HashSet<String>();
        int count = 0;

        // 1) 原生下载引擎任务（实时状态与速度）
        try {
            JSONObject all = new JSONObject(SilongDownloadEngine.listJson());
            JSONArray tasks = all.optJSONArray("tasks");
            if (tasks != null) {
                for (int i = 0; i < tasks.length(); i++) {
                    JSONObject t = tasks.optJSONObject(i);
                    if (t == null) continue;
                    String type = t.optString("type", "http");
                    String id = t.optString("id", "");
                    String name = t.optString("name", "未命名文件");
                    String status = t.optString("status", "");
                    int pct = t.optInt("percent", 0);
                    long size = t.optLong("size", 0), got = t.optLong("downloaded", 0);
                    double speed = t.optDouble("speed", 0);
                    String path = t.optString("path", "");
                    String err = t.optString("error", "");
                    String kind = t.optBoolean("external", false) ? "external" : ("bt".equals(type) ? "bt" : "http");
                    engineKeys.add(t.optLong("addedAt", 0) + "|" + name);
                    list.addView(row(a, id, name, status, pct, got, size, speed, path, err, kind));
                    count++;
                }
            }
        } catch (Throwable ignore) {}

        // 2) 其它下载记录（系统 DownloadManager / 旧自定义下载 / 已完成记录）
        try {
            SharedPreferences sp = a.getApplicationContext().getSharedPreferences("silong_download_store", Context.MODE_PRIVATE);
            JSONArray records = new JSONArray(sp.getString("records_v1", "[]"));
            int shownOther = 0;
            for (int i = 0; i < records.length() && shownOther < 30; i++) {
                JSONObject r = records.optJSONObject(i);
                if (r == null) continue;
                String fileName = r.optString("fileName", "未命名文件");
                long time = r.optLong("time", 0);
                if (engineKeys.contains(time + "|" + fileName)) continue;
                boolean completed = r.optBoolean("completed", false);
                boolean failed = r.optBoolean("failed", false);
                int pct = r.optInt("progress", 0);
                if (completed) pct = 100;
                String path = r.optString("localPath", "");
                String status = completed ? "done" : (failed ? "error" : "downloaded");
                list.addView(row(a, "", fileName, status, pct, 0, 0, 0, path, "", "record"));
                shownOther++;
                count++;
            }
        } catch (Throwable ignore) {}

        if (count == 0) {
            TextView empty = new TextView(a);
            empty.setText("暂无下载记录\n\n在网页里点击下载、解析网盘直链或推特图片，任务会实时显示在这里。");
            empty.setTextColor(Color.parseColor("#777777"));
            empty.setTextSize(14f);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(a, 12), dp(a, 60), dp(a, 12), dp(a, 60));
            list.addView(empty);
        }
    }

    private static View row(final Activity a, final String id, String name, String status, int pct,
                            long got, long size, double speed, String path, String err, String kind) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#F3F3F5"));
        bg.setCornerRadius(dp(a, 10));
        box.setBackground(bg);
        LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        boxLp.setMargins(0, dp(a, 5), 0, dp(a, 5));
        box.setLayoutParams(boxLp);

        TextView title = new TextView(a);
        title.setText(name == null ? "未命名文件" : name);
        title.setTextColor(Color.BLACK);
        title.setTextSize(15f);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        box.addView(title);

        boolean isBt = "bt".equals(kind);
        boolean isHttp = "http".equals(kind);
        String stLower = status == null ? "" : status.toLowerCase(Locale.ROOT);
        boolean runningLike = "running".equals(stLower) || "downloading".equals(stLower);
        boolean errorLike = "error".equals(stLower) || "failed".equals(stLower);
        String statusText;
        if (runningLike) statusText = (isBt ? "BT 下载中 " : "下载中 ") + pct + "%";
        else if ("metadata".equals(stLower)) statusText = "正在获取种子信息…";
        else if ("seeding".equals(stLower)) statusText = "做种中 · 已完成 100%";
        else if ("paused".equals(stLower)) statusText = "已暂停 " + pct + "%";
        else if ("done".equals(stLower)) statusText = "已完成 · 100%";
        else if (errorLike) statusText = "下载失败" + (err == null || err.isEmpty() ? "" : "：" + err);
        else if ("cancelled".equals(stLower)) statusText = "已取消";
        else statusText = "等待中 " + pct + "%";
        if (size > 0) statusText += "  " + SilongDownloadEngine.fmt(got) + " / " + SilongDownloadEngine.fmt(size);
        if (speed > 0) statusText += "  " + SilongDownloadEngine.fmt((long) speed) + "/s";
        TextView st = new TextView(a);
        st.setText(statusText);
        st.setTextColor(errorLike ? Color.parseColor("#C62828") : Color.parseColor("#555555"));
        st.setTextSize(12f);
        st.setPadding(0, dp(a, 4), 0, dp(a, 4));
        box.addView(st);

        ProgressBar pb = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setProgress(Math.max(0, Math.min(100, pct)));
        box.addView(pb, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (path != null && !path.isEmpty()) {
            TextView p = new TextView(a);
            p.setText(path);
            p.setTextColor(Color.parseColor("#888888"));
            p.setTextSize(11f);
            p.setSingleLine(true);
            p.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            p.setPadding(0, dp(a, 2), 0, 0);
            box.addView(p);
        }

        if ((isHttp || isBt) && id != null && !id.isEmpty()) {
            LinearLayout btns = new LinearLayout(a);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            btns.setPadding(0, dp(a, 4), 0, 0);
            boolean finished = "done".equals(stLower) || "seeding".equals(stLower);
            if (runningLike) {
                btns.addView(button(a, "暂停", new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (isBt) SilongTorrentEngine.pause(id); else SilongDownloadEngine.pause(id);
                    }
                }));
            } else if ("paused".equals(stLower)) {
                btns.addView(button(a, "继续", new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (isBt) SilongTorrentEngine.resume(id); else SilongDownloadEngine.resume(a, id);
                    }
                }));
            }
            if (!finished) {
                btns.addView(button(a, "删除", new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (isBt) SilongTorrentEngine.remove(id); else SilongDownloadEngine.remove(id);
                    }
                }));
            }
            if (btns.getChildCount() > 0) box.addView(btns);
        }
        return box;
    }

    private static Button button(Activity a, String text, View.OnClickListener l) {
        Button b = new Button(a);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(12f);
        b.setPadding(dp(a, 12), 0, dp(a, 12), 0);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(a, 36));
        lp.setMargins(0, 0, dp(a, 8), 0);
        b.setLayoutParams(lp);
        return b;
    }

    private static int dp(Context c, int v) {
        try { return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f); } catch (Throwable t) { return v; }
    }
}
