package silong.gay;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * 巳泷内置终端 v10.6.4
 * - 应用内 Shell 真正执行命令（Android 系统命令、ls/cat/getprop/ping 等）
 * - 内置 AI 桥接状态：TavernServer（libsilongllama 原生模型 + OpenAI 兼容 /v1）
 * - 一键打开最新版 巳泷酒馆（与网页版一致的 HakuGen Chat 界面）
 * - 需要完整 Linux 包时，可把命令交给 Termux 执行
 */
public class SilongTerminalActivity extends Activity {
    private static final String TERMINAL_VERSION = "10.8.1";
    private static final String CONNECT_CMD = "curl -fsSL \"https://haku-gen.github.io/Gay.Pro/llamachat/terminal-connect.sh?v=2026.12.24.1\" | bash";
    private TextView out;
    private TextView statusView;
    private EditText input;
    private ScrollView scroll;
    private LinearLayout root;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<String> history = new ArrayList<String>();
    private int historyIndex = 0;
    private boolean busy = false;

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable roundRect(int fill, int stroke, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radius));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setStatusBarColor(Color.parseColor("#08070D"));
        getWindow().setNavigationBarColor(Color.parseColor("#08070D"));
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        TavernServer.ensure(getApplicationContext());

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#08070D"));
        root.setPadding(dp(12), dp(10), dp(12), dp(10));

        // 顶栏
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("巳泷终端 · v" + TERMINAL_VERSION);
        title.setTextColor(Color.parseColor("#C9B8FF"));
        title.setTextSize(16f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button aiBtn = makeButton("巳泷酒馆", "#7C5CFF", Color.WHITE);
        top.addView(aiBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));
        Button closeBtn = makeButton("关闭", "#1B1828", Color.parseColor("#D9D4EA"));
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        closeLp.leftMargin = dp(6);
        top.addView(closeBtn, closeLp);
        root.addView(top);

        // 桥接状态条
        statusView = new TextView(this);
        statusView.setTextColor(Color.parseColor("#9AE6C8"));
        statusView.setTextSize(11.5f);
        statusView.setTypeface(Typeface.MONOSPACE);
        statusView.setPadding(dp(8), dp(6), dp(8), dp(6));
        statusView.setBackground(roundRect(Color.parseColor("#10101A"), Color.parseColor("#2A2742"), 8));
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.topMargin = dp(8);
        root.addView(statusView, stLp);

        // 输出区
        scroll = new ScrollView(this);
        scroll.setBackground(roundRect(Color.parseColor("#0E0D16"), Color.parseColor("#26243A"), 10));
        scroll.setPadding(dp(8), dp(8), dp(8), dp(8));
        out = new TextView(this);
        out.setTextColor(Color.parseColor("#E6E2F5"));
        out.setTextSize(12.5f);
        out.setTypeface(Typeface.MONOSPACE);
        out.setTextIsSelectable(true);
        out.setLineSpacing(dp(2), 1.0f);
        scroll.addView(out);
        LinearLayout.LayoutParams outLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        outLp.topMargin = dp(8);
        outLp.bottomMargin = dp(8);
        root.addView(scroll, outLp);

        // 快捷命令行
        LinearLayout quick = new LinearLayout(this);
        quick.setOrientation(LinearLayout.HORIZONTAL);
        quick.setGravity(Gravity.CENTER_VERTICAL);
        String[][] qs = new String[][]{{"bridge", "bridge"}, {"AI管家", "web"}, {"Termux", "__termux"}, {"清屏", "clear"}};
        for (int i = 0; i < qs.length; i++) {
            final String cmd = qs[i][1];
            Button qb = makeButton(qs[i][0], "#15131F", Color.parseColor("#C8C2E0"));
            qb.setTextSize(11.5f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(36), 1f);
            if (i > 0) lp.leftMargin = dp(6);
            quick.addView(qb, lp);
            qb.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if ("__termux".equals(cmd)) { sendToTermux(input.getText().toString().trim()); }
                    else { executeCommand(cmd); }
                }
            });
        }
        root.addView(quick);

        // 输入行
        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams inRowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        inRowLp.topMargin = dp(8);
        input = new EditText(this);
        input.setHint("输入命令（help 查看全部）…");
        input.setHintTextColor(Color.parseColor("#77708F"));
        input.setTextColor(Color.parseColor("#F0EDFF"));
        input.setBackground(roundRect(Color.parseColor("#13121D"), Color.parseColor("#34304D"), 8));
        input.setPadding(dp(10), dp(8), dp(10), dp(8));
        input.setSingleLine(true);
        input.setTextSize(13f);
        input.setTypeface(Typeface.MONOSPACE);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                executeCommand(input.getText().toString());
                return true;
            }
        });
        inputRow.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button runBtn = makeButton("执行", "#7C5CFF", Color.WHITE);
        LinearLayout.LayoutParams runLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40));
        runLp.leftMargin = dp(8);
        inputRow.addView(runBtn, runLp);
        root.addView(inputRow, inRowLp);
        try {
            LinearLayout nav = UiV2Helper.createTerminalNavBar(this);
            LinearLayout.LayoutParams navLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            navLp.topMargin = dp(8);
            root.addView(nav, navLp);
        } catch (Throwable ignore) {}

        setContentView(root);
        aiBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openTavern(); }
        });
        closeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        runBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { executeCommand(input.getText().toString()); }
        });

        String p = TavernServer.getPort() > 0 ? String.valueOf(TavernServer.getPort()) : "启动中…";
        append("巳泷内置终端 v" + TERMINAL_VERSION + " · 应用内 Shell + 本地 AI 桥接\n");
        append("输入 help 查看命令；bridge 查看 AI 桥接；web 打开 巳泷酒馆；termux 交给 Termux 执行。\n");
        append("当前端口：" + p + "\n");
    }

    private Button makeButton(String text, String bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(fg);
        b.setTextSize(12f);
        b.setPadding(dp(10), 0, dp(10), 0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setBackground(roundRect(Color.parseColor(bg), Color.parseColor("#3A3558"), 8));
        return b;
    }

    private void refreshStatus() {
        try {
            int port = TavernServer.getPort();
            if (port > 0) {
                String js = TavernServer.statusJsonText();
                statusView.setText("● 应用内本地桥接已就绪  http://127.0.0.1:" + port + "/v1  ·  Web 版 " + TavernServer.WEB_VERSION + "\n" + js);
            } else {
                statusView.setText("○ 本地桥接正在启动…（TavernServer 初始化中）");
            }
        } catch (Throwable e) {
            statusView.setText("○ 桥接状态读取失败：" + e);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        TavernServer.ensure(getApplicationContext());
        refreshStatus();
        ui.postDelayed(new Runnable() { @Override public void run() { refreshStatus(); } }, 800);
    }

    private void append(String s) {
        out.append(s == null ? "" : s);
        scroll.post(new Runnable() { @Override public void run() { scroll.fullScroll(View.FOCUS_DOWN); } });
    }

    private void toast(String s) {
        try { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {}
    }

    private void openTavern() {
        try {
            Intent i = new Intent(this, TavernActivity.class);
            startActivity(i);
        } catch (Throwable e) { toast("打开 巳泷酒馆失败：" + e.getMessage()); }
    }

    private void copyToClipboard(String text) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("silong-term", text));
        } catch (Throwable ignore) {}
    }

    private void sendToTermux(String command) {
        String cmd = command == null ? "" : command.trim();
        if (cmd.isEmpty() || "help".equals(cmd)) cmd = CONNECT_CMD;
        copyToClipboard(cmd);
        boolean hasTermux = false;
        try { hasTermux = getPackageManager().getLaunchIntentForPackage("com.termux") != null; } catch (Throwable ignore) {}
        if (!hasTermux) {
            append("\n[Termux] 未检测到 Termux，命令已复制到剪贴板：\n" + cmd + "\n");
            toast("未安装 Termux，命令已复制");
            return;
        }
        try {
            Intent i = new Intent("com.termux.RUN_COMMAND");
            i.setPackage("com.termux");
            i.putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash");
            i.putExtra("com.termux.RUN_COMMAND_ARGUMENTS", new String[]{"-lc", cmd});
            i.putExtra("com.termux.RUN_COMMAND_WORKDIR", "/sdcard");
            i.putExtra("com.termux.RUN_COMMAND_BACKGROUND", false);
            i.putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0");
            startActivity(i);
            append("\n[Termux] 已发送到 Termux 执行；若没有出现执行界面，请打开 Termux 粘贴剪贴板命令。\n");
            toast("已发送到 Termux");
            return;
        } catch (Throwable ignore) {}
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage("com.termux");
            if (launch != null) { launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(launch); }
        } catch (Throwable ignore) {}
        append("\n[Termux] 已打开 Termux 并复制命令（长按粘贴执行）\n");
        toast("已打开 Termux，命令已复制");
    }

    private void executeCommand(String raw) {
        final String cmd = raw == null ? "" : raw.trim();
        if (cmd.isEmpty() || busy) return;
        history.add(cmd);
        historyIndex = history.size();
        input.setText("");
        append("\n$ " + cmd + "\n");
        if ("help".equals(cmd)) {
            append("可用命令：\n" +
                    "  help                显示本帮助\n" +
                    "  bridge / ai         查看应用内本地 AI 桥接（端口、模型、/v1 地址）\n" +
                    "  web                 打开最新版 巳泷酒馆（与网页版一致，自动连接桥接）\n" +
                    "  termux [命令]       把命令交给 Termux 完整 Linux 环境执行（默认运行终端直连一键脚本）\n" +
                    "  clear               清屏\n" +
                    "  exit / quit         关闭终端\n" +
                    "其余任意命令直接在当前应用内 Shell 执行，例如：\n" +
                    "  ls /sdcard/Download | head\n" +
                    "  getprop ro.product.model\n" +
                    "  ping -c 2 127.0.0.1\n" +
                    "  cat /proc/cpuinfo | head\n");
            return;
        }
        if ("clear".equals(cmd)) { out.setText(""); append("巳泷内置终端 v" + TERMINAL_VERSION + "\n"); return; }
        if ("exit".equals(cmd) || "quit".equals(cmd)) { finish(); return; }
        if ("bridge".equals(cmd) || "ai".equals(cmd)) {
            TavernServer.ensure(getApplicationContext());
            refreshStatus();
            int port = TavernServer.getPort();
            append("\n应用内 AI 桥接：\n");
            if (port > 0) {
                append("  状态：运行中（原生 libsilongllama 引擎，无需 Termux）\n" +
                        "  网页版：http://127.0.0.1:" + port + "/\n" +
                        "  API：http://127.0.0.1:" + port + "/v1\n" +
                        "  详情：" + TavernServer.statusJsonText() + "\n");
            } else {
                append("  状态：正在启动，请稍等 1 秒后再输入 bridge 查看。\n");
            }
            return;
        }
        if ("web".equals(cmd)) { openTavern(); return; }
        if (cmd.startsWith("termux")) {
            String sub = cmd.length() > 6 ? cmd.substring(6).trim() : "";
            sendToTermux(sub);
            return;
        }
        busy = true;
        new Thread(new Runnable() {
            @Override public void run() {
                final StringBuilder sb = new StringBuilder();
                int code = 0;
                Process p = null;
                try {
                    ProcessBuilder pb = new ProcessBuilder("sh", "-c", cmd);
                    pb.redirectErrorStream(true);
                    try {
                        java.io.File work = getFilesDir();
                        pb.directory(work);
                        pb.environment().put("HOME", work.getAbsolutePath());
                        pb.environment().put("PATH", "/system/bin:/system/xbin:/vendor/bin:/product/bin:" + work.getAbsolutePath());
                    } catch (Throwable ignore) {}
                    p = pb.start();
                    final Process fp = p;
                    try {
                        ui.postDelayed(new Runnable() { @Override public void run() { try { fp.destroy(); } catch (Throwable ignore) {} } }, 25000);
                    } catch (Throwable ignore) {}
                    BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
                    String line;
                    while ((line = br.readLine()) != null) {
                        if (sb.length() < 200 * 1024) sb.append(line).append("\n");
                    }
                    br.close();
                    code = p.waitFor();
                } catch (Throwable e) {
                    sb.append("执行出错：").append(e).append("\n");
                    code = -1;
                }
                final String text = sb.toString();
                final int exit = code;
                final boolean notFound = exit == 127 || text.contains("not found") || text.contains("inaccessible or not found");
                ui.post(new Runnable() {
                    @Override public void run() {
                        busy = false;
                        append(text);
                        if (exit != 0 && exit != -1) append("[exit " + exit + "]\n");
                        if (notFound && !"help".equals(cmd)) {
                            append("提示：当前是应用内精简 Shell，没有 pkg / python / curl 等 Termux 工具。\n" +
                                    "应用内 AI 桥接已内置，不需要安装模型服务；需要完整 Linux 命令请点「Termux」或用：termux 你的命令\n");
                        }
                    }
                });
            }
        }, "silong-terminal-cmd").start();
    }
}
