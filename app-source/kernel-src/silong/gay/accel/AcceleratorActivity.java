package silong.gay.accel;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.VpnService;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 内置加速器主界面：节点选择、订阅更新、一键全局 VPN 连接。 */
public class AcceleratorActivity extends Activity {
    private static final int COL_BG = 0xFF0B0618;
    private static final int COL_CARD = 0xFF17102A;
    private static final int COL_CARD_2 = 0xFF1D1436;
    private static final int COL_LINE = 0xFF3D2F6E;
    private static final int COL_LINE_2 = 0xFF6F57C9;
    private static final int COL_ACCENT = 0xFF7C3AED;
    private static final int COL_ACCENT_LIGHT = 0xFFC4B5FD;
    private static final int COL_TEXT = 0xFFF5F3FF;
    private static final int COL_TEXT_2 = 0xFFC4B8E0;
    private static final int COL_TEXT_3 = 0xFF9488B4;
    private static final int COL_OK = 0xFF4ADE80;
    private static final int COL_WARN = 0xFFFBBF24;
    private static final int COL_ERR = 0xFFFB7185;
    private static final int REQ_VPN = 7601;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService pingPool = Executors.newFixedThreadPool(6);
    private final Map<String, Integer> latency = new HashMap<String, Integer>();
    private final Map<String, TextView> rowMeta = new HashMap<String, TextView>();
    private final Map<String, TextView> rowLatency = new HashMap<String, TextView>();

    private LinearLayout rootContent;
    private LinearLayout nodeListBox;
    private TextView statusDot, statusTitle, statusSub, connectLabel, summaryNodes, summarySelected;
    private TextView sourceInfo, updateBtn, customBtn, speedBtn;
    private TextView splitEntry, modeChip;
    private LinearLayout connectBtn;
    private ScrollView scroll;

    private List<AccelStore.Node> nodes = new ArrayList<AccelStore.Node>();
    private String selectedTag = AccelStore.AUTO_TAG;
    private boolean refreshing = false;
    private boolean pinging = false;
    private boolean autoTried = false;
    private boolean alive = true;
    private String pendingConfig = null;
    private String pendingTag = AccelStore.AUTO_TAG;
    private String lastPolledStatus = "";

    private final Runnable poller = new Runnable() {
        @Override public void run() {
            if (!alive) return;
            refreshStatusUi();
            ui.postDelayed(this, 650);
        }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window w = getWindow();
        w.setStatusBarColor(COL_BG);
        w.setNavigationBarColor(0xFF090513);
        try { w.getDecorView().setSystemUiVisibility(0); } catch (Throwable ignore) {}
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(COL_BG);
        scroll.setVerticalScrollBarEnabled(false);
        rootContent = new LinearLayout(this);
        rootContent.setOrientation(LinearLayout.VERTICAL);
        rootContent.setPadding(dp(16), dp(14), dp(16), dp(28));
        rootContent.setBackground(bgGradient(new int[]{0xFF100923, 0xFF171032, 0xFF090513}, 0, 0, 0));
        scroll.addView(rootContent, new ScrollView.LayoutParams(-1, -2));
        setContentView(scroll);

        buildHeader();
        buildHero();
        buildNodesSection();
        buildFooter();
        loadNodes();
        refreshStatusUi();
        maybeAutoRefresh();
    }

    // ------------------------------------------------------------ 顶部
    private void buildHeader() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextColor(COL_TEXT);
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        back.setGravity(Gravity.CENTER);
        back.setIncludeFontPadding(false);
        back.setBackground(ripple(bgSolid(COL_CARD, 13, COL_LINE_2, 1.4f)));
        back.setElevation(dp(3));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        row.addView(back, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
        tlp.setMargins(dp(12), 0, dp(8), 0);
        row.addView(titleBox, tlp);

        TextView title = new TextView(this);
        title.setText("开启VPN");
        title.setTextColor(COL_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setIncludeFontPadding(false);
        titleBox.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Sing-box 内核 · awesome-vpn");
        sub.setTextColor(COL_TEXT_3);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        sub.setIncludeFontPadding(false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-2, -2);
        slp.topMargin = dp(3);
        titleBox.addView(sub, slp);

        TextView ver = new TextView(this);
        String verName = "10.6.3";
        try { verName = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Throwable ignore) {}
        ver.setText(verName);
        ver.setTextColor(COL_ACCENT_LIGHT);
        ver.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        ver.setTypeface(Typeface.DEFAULT_BOLD);
        ver.setGravity(Gravity.CENTER);
        ver.setPadding(dp(9), dp(5), dp(9), dp(5));
        ver.setBackground(bgSolid(0xFF231845, 9, COL_LINE_2, 1.1f));
        row.addView(ver, new LinearLayout.LayoutParams(-2, -2));
        rootContent.addView(row);
    }

    // ------------------------------------------------------------ 连接主卡
    private void buildHero() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(bgGradient(new int[]{0xFF211640, 0xFF17102A}, 18, COL_LINE_2, 1.5f));
        card.setElevation(dp(6));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = dp(16);
        rootContent.addView(card, clp);

        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);

        statusDot = new TextView(this);
        statusDot.setText("●");
        statusDot.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        statusDot.setTextColor(COL_TEXT_3);
        statusDot.setIncludeFontPadding(false);
        statusRow.addView(statusDot, new LinearLayout.LayoutParams(dp(18), -2));

        statusTitle = new TextView(this);
        statusTitle.setText("未连接");
        statusTitle.setTextColor(COL_TEXT);
        statusTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        statusTitle.setTypeface(Typeface.DEFAULT_BOLD);
        statusTitle.setIncludeFontPadding(false);
        statusRow.addView(statusTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        modeChip = new TextView(this);
        modeChip.setText("全局 VPN");
        modeChip.setTextColor(COL_ACCENT_LIGHT);
        modeChip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        modeChip.setTypeface(Typeface.DEFAULT_BOLD);
        modeChip.setPadding(dp(8), dp(4), dp(8), dp(4));
        modeChip.setBackground(bgSolid(0xFF2A1D50, 8, COL_LINE_2, 1f));
        statusRow.addView(modeChip, new LinearLayout.LayoutParams(-2, -2));
        card.addView(statusRow);

        statusSub = new TextView(this);
        statusSub.setText("选择节点后点击启动，" + splitModeText());
        statusSub.setTextColor(COL_TEXT_2);
        statusSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        statusSub.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams sslp = new LinearLayout.LayoutParams(-1, -2);
        sslp.topMargin = dp(7);
        card.addView(statusSub, sslp);

        connectBtn = new LinearLayout(this);
        connectBtn.setOrientation(LinearLayout.HORIZONTAL);
        connectBtn.setGravity(Gravity.CENTER);
        connectBtn.setClickable(true);
        connectBtn.setFocusable(true);
        connectBtn.setBackground(ripple(bgGradient(new int[]{0xFF9B84F5, 0xFF6D28D9}, 14, 0xFFDDD6FE, 1.4f)));
        connectBtn.setElevation(dp(5));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, dp(56));
        blp.topMargin = dp(14);
        card.addView(connectBtn, blp);

        connectLabel = new TextView(this);
        connectLabel.setText("＋  启动加速");
        connectLabel.setTextColor(0xFFFFFFFF);
        connectLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        connectLabel.setTypeface(Typeface.DEFAULT_BOLD);
        connectLabel.setGravity(Gravity.CENTER);
        connectLabel.setIncludeFontPadding(false);
        connectBtn.addView(connectLabel);
        connectBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onConnectClick(); }
        });

        LinearLayout chipsRow = new LinearLayout(this);
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(-1, -2);
        crlp.topMargin = dp(11);
        card.addView(chipsRow, crlp);

        summaryNodes = makeSmallChip("节点 0 个");
        LinearLayout.LayoutParams s1 = new LinearLayout.LayoutParams(0, -2, 1f);
        s1.setMargins(0, 0, dp(5), 0);
        chipsRow.addView(summaryNodes, s1);

        summarySelected = makeSmallChip("已选 自动优选");
        LinearLayout.LayoutParams s2 = new LinearLayout.LayoutParams(0, -2, 1f);
        s2.setMargins(dp(5), 0, 0, 0);
        chipsRow.addView(summarySelected, s2);

        splitEntry = new TextView(this);
        splitEntry.setTextColor(COL_TEXT);
        splitEntry.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        splitEntry.setTypeface(Typeface.DEFAULT_BOLD);
        splitEntry.setGravity(Gravity.CENTER_VERTICAL);
        splitEntry.setSingleLine(true);
        splitEntry.setEllipsize(TextUtils.TruncateAt.END);
        splitEntry.setPadding(dp(12), 0, dp(12), 0);
        splitEntry.setBackground(ripple(bgSolid(0xFF140D2A, 11, COL_LINE_2, 1.2f)));
        splitEntry.setElevation(dp(2));
        LinearLayout.LayoutParams spl = new LinearLayout.LayoutParams(-1, dp(42));
        spl.topMargin = dp(10);
        card.addView(splitEntry, spl);
        splitEntry.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSplitTunnelDialog(); }
        });
        updateSplitEntry();
    }

    private void updateSplitEntry() {
        int n = AccelStore.getAllowApps(this).size();
        if (splitEntry != null) {
            splitEntry.setText(n == 0 ? "分流设置 · 未勾选（全局加速）  ›" : "分流设置 · 已选 " + n + " 个应用加速  ›");
        }
        if (modeChip != null) modeChip.setText(n == 0 ? "全局 VPN" : "分应用 " + n);
    }

    private String splitModeText() {
        int n = AccelStore.getAllowApps(this).size();
        return n == 0 ? "全局流量经 VPN 转发" : "仅勾选的 " + n + " 个应用走 VPN";
    }

    private TextView makeSmallChip(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(COL_TEXT_2);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setPadding(dp(8), dp(7), dp(8), dp(7));
        tv.setBackground(bgSolid(COL_CARD_2, 10, COL_LINE, 1.1f));
        return tv;
    }

    // ------------------------------------------------------------ 节点区
    private void buildNodesSection() {
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
        hlp.topMargin = dp(20);
        rootContent.addView(head, hlp);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        head.addView(titleCol, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView title = new TextView(this);
        title.setText("选择节点");
        title.setTextColor(COL_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setIncludeFontPadding(false);
        titleCol.addView(title);

        sourceInfo = new TextView(this);
        sourceInfo.setText("节点源：awesome-vpn · 内置快照");
        sourceInfo.setTextColor(COL_TEXT_3);
        sourceInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        sourceInfo.setSingleLine(true);
        sourceInfo.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams silp = new LinearLayout.LayoutParams(-1, -2);
        silp.topMargin = dp(3);
        titleCol.addView(sourceInfo, silp);

        speedBtn = smallAction("测速");
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(-2, dp(32));
        p1.setMargins(0, 0, dp(6), 0);
        head.addView(speedBtn, p1);
        speedBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runLatencyTest(); }
        });

        updateBtn = smallAction("更新订阅");
        head.addView(updateBtn, new LinearLayout.LayoutParams(-2, dp(32)));
        updateBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { refreshSubscription(true); }
        });

        customBtn = smallAction("自定义源");
        LinearLayout.LayoutParams p3 = new LinearLayout.LayoutParams(-2, dp(32));
        p3.setMargins(dp(6), 0, 0, 0);
        head.addView(customBtn, p3);
        customBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showCustomSourceDialog(); }
        });

        nodeListBox = new LinearLayout(this);
        nodeListBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
        nlp.topMargin = dp(10);
        rootContent.addView(nodeListBox, nlp);
    }

    private TextView smallAction(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(COL_ACCENT_LIGHT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setIncludeFontPadding(false);
        tv.setPadding(dp(9), 0, dp(9), 0);
        tv.setBackground(ripple(bgSolid(COL_CARD_2, 9, COL_LINE_2, 1.1f)));
        tv.setElevation(dp(2));
        return tv;
    }

    private void buildFooter() {
        TextView footer = new TextView(this);
        footer.setText("公共节点来自 awesome-vpn，每日更新；失效时请更新订阅或切换节点。");
        footer.setTextColor(COL_TEXT_3);
        footer.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        footer.setGravity(Gravity.CENTER);
        footer.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(16);
        lp.leftMargin = dp(4);
        lp.rightMargin = dp(4);
        rootContent.addView(footer, lp);
    }

    // ------------------------------------------------------------ 数据加载
    private void loadNodes() {
        nodes = AccelStore.parseNodes(AccelStore.readRaw(this));
        selectedTag = AccelStore.getSelectedTag(this);
        if (!AccelStore.AUTO_TAG.equals(selectedTag)) {
            boolean found = false;
            for (AccelStore.Node n : nodes) {
                if (selectedTag.equals(n.tag)) { found = true; break; }
            }
            if (!found) {
                selectedTag = AccelStore.AUTO_TAG;
                AccelStore.setSelectedTag(this, selectedTag);
            }
        }
        rebuildNodeList();
        updateSourceInfo();
        if (!nodes.isEmpty()) {
            latency.clear();
            ui.postDelayed(new Runnable() { @Override public void run() {
                if (alive) runLatencyTest();
            } }, 360);
        }
    }

    private void updateSourceInfo() {
        boolean custom = AccelStore.getCustomSource(this).length() > 0;
        long at = AccelStore.getUpdatedAt(this);
        String when = at > 0 ? "更新于 " + AccelStore.formatTime(at) : "内置快照";
        sourceInfo.setText("节点源：" + AccelStore.sourceLabel(this, custom) + " · " + when + " · " + nodes.size() + " 个节点");
        summaryNodes.setText("可用节点 " + nodes.size() + " 个");
        String sel = AccelStore.AUTO_TAG.equals(selectedTag) ? "自动优选" : selectedTag;
        for (AccelStore.Node n : nodes) if (n.tag.equals(selectedTag)) { sel = n.title; break; }
        summarySelected.setText("已选 " + sel);
    }

    private void rebuildNodeList() {
        nodeListBox.removeAllViews();
        rowMeta.clear();
        rowLatency.clear();
        nodeListBox.addView(buildAutoRow());
        for (int i = 0; i < nodes.size(); i++) {
            AccelStore.Node n = nodes.get(i);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(7);
            nodeListBox.addView(buildNodeRow(n, i), lp);
        }
        if (nodes.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("没有可用节点，请点击「更新订阅」拉取最新列表");
            empty.setTextColor(COL_WARN);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(12), dp(18), dp(12), dp(18));
            empty.setBackground(bgSolid(COL_CARD, 12, COL_LINE, 1.1f));
            nodeListBox.addView(empty);
        }
    }

    private LinearLayout baseRow(final boolean selected, final String tag) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(11), dp(10), dp(11), dp(10));
        row.setClickable(true);
        row.setFocusable(true);
        Drawable content = selected
                ? bgSolid(0xFF261A47, 13, 0xFF9B84F5, 1.5f)
                : bgSolid(COL_CARD, 13, COL_LINE, 1.1f);
        row.setBackground(ripple(content));
        row.setElevation(dp(selected ? 4 : 2));
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { selectNode(tag); }
        });
        return row;
    }

    private TextView radioMark(boolean selected) {
        TextView mark = new TextView(this);
        mark.setText(selected ? "✓" : "");
        mark.setTextColor(0xFFFFFFFF);
        mark.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        mark.setTypeface(Typeface.DEFAULT_BOLD);
        mark.setGravity(Gravity.CENTER);
        mark.setIncludeFontPadding(false);
        mark.setBackground(selected
                ? bgSolid(COL_ACCENT, 11, 0xFFDDD6FE, 1.2f)
                : bgSolid(0x00000000, 11, 0xFF6A58A8, 1.4f));
        return mark;
    }

    private LinearLayout buildAutoRow() {
        boolean selected = AccelStore.AUTO_TAG.equals(selectedTag);
        LinearLayout row = baseRow(selected, AccelStore.AUTO_TAG);
        TextView icon = codeBox("A", true);
        row.addView(icon, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.setMargins(dp(11), 0, dp(8), 0);
        row.addView(mid, mlp);

        TextView title = new TextView(this);
        title.setText("自动优选");
        title.setTextColor(COL_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setSingleLine(true);
        mid.addView(title);

        TextView sub = new TextView(this);
        sub.setText("urltest 实时测速 · 自动切换最快可用节点");
        sub.setTextColor(COL_TEXT_3);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(3);
        mid.addView(sub, slp);

        row.addView(radioMark(selected), new LinearLayout.LayoutParams(dp(22), dp(22)));
        return row;
    }

    private LinearLayout buildNodeRow(final AccelStore.Node n, int index) {
        boolean selected = n.tag.equals(selectedTag);
        LinearLayout row = baseRow(selected, n.tag);
        row.addView(codeBox(n.code, false), new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.setMargins(dp(11), 0, dp(8), 0);
        row.addView(mid, mlp);

        TextView title = new TextView(this);
        title.setText(n.title);
        title.setTextColor(COL_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        mid.addView(title);

        TextView sub = new TextView(this);
        sub.setText(n.type.toUpperCase() + " · " + n.server + ":" + n.port);
        sub.setTextColor(COL_TEXT_2);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(3);
        mid.addView(sub, slp);

        TextView meta = new TextView(this);
        meta.setText(metaText(n));
        meta.setTextColor(COL_TEXT_3);
        meta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
        meta.setSingleLine(true);
        meta.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams mlp2 = new LinearLayout.LayoutParams(-1, -2);
        mlp2.topMargin = dp(2);
        mid.addView(meta, mlp2);
        rowMeta.put(n.tag, meta);

        TextView lat = new TextView(this);
        lat.setGravity(Gravity.CENTER);
        lat.setIncludeFontPadding(false);
        lat.setSingleLine(true);
        lat.setElevation(dp(1.6f));
        styleLatencyBadge(lat, latency.get(n.tag));
        rowLatency.put(n.tag, lat);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(60), dp(26));
        llp.setMargins(0, 0, dp(8), 0);
        row.addView(lat, llp);

        row.addView(radioMark(selected), new LinearLayout.LayoutParams(dp(22), dp(22)));
        return row;
    }

    private void styleLatencyBadge(TextView tv, Integer ms) {
        if (tv == null) return;
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        if (ms == null) {
            tv.setText("测速…");
            tv.setTextColor(0xFFB9ABD9);
            tv.setBackground(bgSolid(0xFF1A132C, 8, 0xFF54447F, 1.1f));
            return;
        }
        if (ms < 0) {
            tv.setText("超时");
            tv.setTextColor(0xFFFF8FA3);
            tv.setBackground(bgSolid(0xFF351726, 8, 0xFF8A3A52, 1.2f));
        } else {
            tv.setText(ms + "ms");
            if (ms < 180) {
                tv.setTextColor(0xFF7DF0B8);
                tv.setBackground(bgSolid(0xFF103026, 8, 0xFF2C7A5B, 1.2f));
            } else if (ms < 420) {
                tv.setTextColor(0xFFC4B5FD);
                tv.setBackground(bgSolid(0xFF1E1838, 8, 0xFF6D5AA8, 1.2f));
            } else {
                tv.setTextColor(0xFFFFD08A);
                tv.setBackground(bgSolid(0xFF33260F, 8, 0xFF8A6528, 1.2f));
            }
        }
    }

    private String metaText(AccelStore.Node n) {
        String base = n.source == null || n.source.length() == 0 ? "公共节点" : n.source;
        Integer ms = latency.get(n.tag);
        if (ms == null) return base;
        return base + " · " + (ms < 0 ? "超时" : ms + "ms");
    }

    private TextView codeBox(String code, boolean auto) {
        TextView tv = new TextView(this);
        tv.setText(code == null || code.length() == 0 ? "NET" : code);
        tv.setTextColor(auto ? 0xFF1A1035 : 0xFFFFFFFF);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setIncludeFontPadding(false);
        if (auto) tv.setBackground(bgGradient(new int[]{0xFFDDD6FE, 0xFF9B84F5}, 10, 0xFFEDE9FE, 1.1f));
        else tv.setBackground(bgGradient(new int[]{0xFF5B3CC4, 0xFF2F5FC4}, 10, 0x99C4B5FD, 1f));
        tv.setElevation(dp(1.5f));
        return tv;
    }

    private void selectNode(String tag) {
        if (tag == null) return;
        if (tag.equals(selectedTag)) return;
        selectedTag = tag;
        AccelStore.setSelectedTag(this, selectedTag);
        rebuildNodeList();
        updateSourceInfo();
        if (SilongVpnService.isActive()) {
            toast("已切换节点，正在重连");
            connectWithSelected();
        }
    }

    // ------------------------------------------------------------ 连接 / 状态
    private void onConnectClick() {
        String st = SilongVpnService.getStatus();
        if (SilongVpnService.ST_RUNNING.equals(st) || SilongVpnService.ST_STARTING.equals(st)
                || SilongVpnService.ST_PREPARING.equals(st)) {
            SilongVpnService.stopAccel(this);
            toast("正在断开加速");
            ui.postDelayed(new Runnable() { @Override public void run() { refreshStatusUi(); } }, 250);
            return;
        }
        if (SilongVpnService.ST_STOPPING.equals(st)) return;
        connectWithSelected();
    }

    private void connectWithSelected() {
        if (nodes.isEmpty()) {
            toast("暂无可用节点，请先更新订阅");
            return;
        }
        String config;
        try {
            config = AccelStore.buildConfig(AccelStore.readRaw(this), selectedTag);
        } catch (Throwable t) {
            toast("生成配置失败：" + String.valueOf(t.getMessage()));
            return;
        }
        pendingConfig = config;
        pendingTag = selectedTag;
        Intent prep = VpnService.prepare(this);
        if (prep != null) {
            try { startActivityForResult(prep, REQ_VPN); }
            catch (Throwable t) { toast("无法打开 VPN 授权页"); }
        } else {
            launchPending();
        }
    }

    private void launchPending() {
        if (pendingConfig == null) return;
        try {
            AccelLog.log(this, "launchPending tag=" + pendingTag);
            SilongVpnService.startAccel(this, pendingConfig, pendingTag);
        } catch (Throwable t) {
            AccelLog.logStack(this, "launchPending", t);
            toast("启动加速服务失败：" + String.valueOf(t.getMessage()));
            try { rebuildNodeList(); } catch (Throwable ignore) {}
        }
        ui.postDelayed(new Runnable() { @Override public void run() { refreshStatusUi(); } }, 250);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VPN) {
            if (resultCode == RESULT_OK) launchPending();
            else toast("未授权系统 VPN，无法启动加速");
        }
    }

    private void refreshStatusUi() {
        if (statusTitle == null) return;
        String st = SilongVpnService.getStatus();
        String err = SilongVpnService.getError();
        String active = SilongVpnService.getActiveTag();
        if (SilongVpnService.ST_RUNNING.equals(st)) {
            statusDot.setTextColor(COL_OK);
            statusTitle.setText("已连接");
            String t = AccelStore.AUTO_TAG.equals(active) ? "自动优选" : active;
            for (AccelStore.Node n : nodes) if (n.tag.equals(active)) { t = n.title; break; }
            statusSub.setText("当前节点：" + t + " · " + splitModeText());
            connectLabel.setText("断开连接");
            connectBtn.setBackground(ripple(bgGradient(new int[]{0xFFB34A7C, 0xFF6D28D9}, 14, 0xFFFFD6E7, 1.4f)));
            connectBtn.setEnabled(true);
            connectBtn.setAlpha(1f);
        } else if (SilongVpnService.ST_PREPARING.equals(st) || SilongVpnService.ST_STARTING.equals(st)) {
            statusDot.setTextColor(COL_WARN);
            statusTitle.setText("正在连接");
            statusSub.setText("正在初始化 sing-box 并建立 VPN 隧道…");
            connectLabel.setText("取消连接");
            connectBtn.setBackground(ripple(bgGradient(new int[]{0xFF6A57B8, 0xFF452190}, 14, 0xFFC4B5FD, 1.2f)));
            connectBtn.setEnabled(true);
            connectBtn.setAlpha(1f);
        } else if (SilongVpnService.ST_STOPPING.equals(st)) {
            statusDot.setTextColor(COL_WARN);
            statusTitle.setText("正在断开");
            statusSub.setText("正在关闭隧道并释放资源…");
            connectLabel.setText("请稍候");
            connectBtn.setEnabled(false);
            connectBtn.setAlpha(0.6f);
        } else if (SilongVpnService.ST_ERROR.equals(st)) {
            statusDot.setTextColor(COL_ERR);
            statusTitle.setText("连接失败");
            statusSub.setText(err == null || err.length() == 0 ? "内核启动失败，请切换节点或更新订阅后重试" : err);
            connectLabel.setText("重新连接");
            connectBtn.setBackground(ripple(bgGradient(new int[]{0xFF9B84F5, 0xFF6D28D9}, 14, 0xFFDDD6FE, 1.4f)));
            connectBtn.setEnabled(true);
            connectBtn.setAlpha(1f);
        } else {
            statusDot.setTextColor(0xFF8D7BB8);
            statusTitle.setText("未连接");
            statusSub.setText("选择节点后点击启动，全局流量经 sing-box 转发");
            connectLabel.setText("＋  启动加速");
            connectBtn.setBackground(ripple(bgGradient(new int[]{0xFF9B84F5, 0xFF6D28D9}, 14, 0xFFDDD6FE, 1.4f)));
            connectBtn.setEnabled(true);
            connectBtn.setAlpha(1f);
        }
        lastPolledStatus = st;
    }

    // ------------------------------------------------------------ 订阅更新 / 自定义源
    private void maybeAutoRefresh() {
        if (autoTried) return;
        autoTried = true;
        long at = AccelStore.getUpdatedAt(this);
        if (at == 0 || System.currentTimeMillis() - at > 12L * 3600L * 1000L) {
            ui.postDelayed(new Runnable() {
                @Override public void run() { refreshSubscription(false); }
            }, 450);
        }
    }

    private void refreshSubscription(final boolean manual) {
        if (refreshing) return;
        refreshing = true;
        updateBtn.setText("更新中…");
        updateBtn.setAlpha(0.6f);
        sourceInfo.setText("正在从订阅源拉取最新节点…");
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    final String used = AccelStore.fetchCurrent(AcceleratorActivity.this);
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            refreshing = false;
                            updateBtn.setText("更新订阅");
                            updateBtn.setAlpha(1f);
                            loadNodes();
                            if (manual) toast("订阅已更新：" + nodes.size() + " 个可用节点");
                            if (SilongVpnService.isActive()) connectWithSelected();
                        }
                    });
                } catch (final Throwable t) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            refreshing = false;
                            updateBtn.setText("更新订阅");
                            updateBtn.setAlpha(1f);
                            updateSourceInfo();
                            if (manual) toast("更新失败：" + String.valueOf(t.getMessage()));
                        }
                    });
                }
            }
        }, "silong-accel-sub").start();
    }

    private static final class AppItem {
        final String pkg;
        final String label;
        final Drawable icon;
        AppItem(String pkg, String label, Drawable icon) { this.pkg = pkg; this.label = label; this.icon = icon; }
    }

    private List<AppItem> scanInstalledApps() {
        List<AppItem> out = new ArrayList<AppItem>();
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> infos = null;
        try { infos = pm.getInstalledApplications(PackageManager.GET_META_DATA); } catch (Throwable ignore) {}
        if (infos == null) return out;
        String self = getPackageName();
        for (ApplicationInfo ai : infos) {
            if (ai == null || ai.packageName == null || ai.packageName.equals(self)) continue;
            boolean system = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            boolean launchable = false;
            try { launchable = pm.getLaunchIntentForPackage(ai.packageName) != null; } catch (Throwable ignore) {}
            if (system && !launchable) continue;
            String label = ai.packageName;
            try { CharSequence cs = ai.loadLabel(pm); if (cs != null && cs.toString().trim().length() > 0) label = cs.toString().trim(); } catch (Throwable ignore) {}
            Drawable icon = null;
            try { icon = ai.loadIcon(pm); } catch (Throwable ignore) {}
            out.add(new AppItem(ai.packageName, label, icon));
        }
        Collections.sort(out, new Comparator<AppItem>() {
            @Override public int compare(AppItem a, AppItem b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        return out;
    }

    private void styleCheckBox(TextView check, LinearLayout row, boolean on) {
        check.setText(on ? "✓" : "");
        check.setTextColor(0xFFFFFFFF);
        check.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        check.setTypeface(Typeface.DEFAULT_BOLD);
        check.setGravity(Gravity.CENTER);
        check.setIncludeFontPadding(false);
        check.setBackground(bgSolid(on ? COL_ACCENT : 0xFF120B24, 7, on ? 0xFFDDD6FE : COL_LINE_2, 1.4f));
        row.setBackground(ripple(bgSolid(on ? 0xFF241846 : COL_CARD_2, 11, on ? COL_LINE_2 : COL_LINE, on ? 1.3f : 1.0f)));
    }

    /** 分流设置：扫描本机应用，勾选需要走 VPN 的应用；全部不勾选时保持全局加速。 */
    private void showSplitTunnelDialog() {
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(16), dp(16), dp(14));
        box.setBackground(bgSolid(COL_CARD, 18, COL_LINE_2, 1.5f));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("分流设置");
        title.setTextColor(COL_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView close = new TextView(this);
        close.setText("×");
        close.setTextColor(COL_TEXT_2);
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        close.setGravity(Gravity.CENTER);
        close.setIncludeFontPadding(false);
        close.setBackground(ripple(bgSolid(COL_CARD_2, 10, COL_LINE, 1.1f)));
        header.addView(close, new LinearLayout.LayoutParams(dp(36), dp(36)));
        close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { d.dismiss(); } });
        box.addView(header);

        TextView tip = new TextView(this);
        tip.setText("不勾选 = 全局加速；勾选后仅勾选的应用走加速");
        tip.setTextColor(COL_TEXT_2);
        tip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = dp(6);
        box.addView(tip, tlp);

        final EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setTextColor(COL_TEXT);
        search.setHintTextColor(0xFF7A6C9C);
        search.setHint("搜索应用");
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        search.setPadding(dp(11), dp(8), dp(11), dp(8));
        search.setBackground(bgSolid(0xFF120B24, 10, COL_LINE, 1.1f));
        LinearLayout.LayoutParams seplp = new LinearLayout.LayoutParams(-1, -2);
        seplp.topMargin = dp(10);
        box.addView(search, seplp);

        final LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams toolLp = new LinearLayout.LayoutParams(-1, -2);
        toolLp.topMargin = dp(8);
        box.addView(tools, toolLp);
        final TextView countLabel = new TextView(this);
        countLabel.setTextColor(COL_ACCENT_LIGHT);
        countLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        countLabel.setTypeface(Typeface.DEFAULT_BOLD);
        tools.addView(countLabel, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView allBtn = smallAction("全选");
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(54), dp(30));
        alp.setMargins(0, 0, dp(6), 0);
        tools.addView(allBtn, alp);
        TextView clearBtn = smallAction("清空");
        tools.addView(clearBtn, new LinearLayout.LayoutParams(dp(54), dp(30)));

        final ScrollView appScroll = new ScrollView(this);
        appScroll.setVerticalScrollBarEnabled(false);
        int listHeight = Math.min(dp(420), (int) (getResources().getDisplayMetrics().heightPixels * 0.46f));
        LinearLayout.LayoutParams sclp = new LinearLayout.LayoutParams(-1, listHeight);
        sclp.topMargin = dp(8);
        box.addView(appScroll, sclp);
        final LinearLayout listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        appScroll.addView(listBox, new LinearLayout.LayoutParams(-1, -2));
        TextView loading = new TextView(this);
        loading.setText("正在扫描本机应用…");
        loading.setTextColor(COL_TEXT_2);
        loading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        loading.setGravity(Gravity.CENTER);
        loading.setPadding(0, dp(30), 0, dp(30));
        listBox.addView(loading);

        final TextView save = dialogBtn("保存并应用", true);
        LinearLayout.LayoutParams savlp = new LinearLayout.LayoutParams(-1, dp(48));
        savlp.topMargin = dp(12);
        box.addView(save, savlp);

        final Set<String> selected = new LinkedHashSet<String>(AccelStore.getAllowApps(this));
        final List<AppItem> allApps = new ArrayList<AppItem>();
        final List<View> rowViews = new ArrayList<View>();
        final Map<View, String> rowKeys = new HashMap<View, String>();
        final List<Runnable> refreshers = new ArrayList<Runnable>();
        final Runnable updateCount = new Runnable() {
            @Override public void run() {
                countLabel.setText("已选 " + selected.size() + " 个" + (selected.isEmpty() ? " · 全局" : ""));
            }
        };
        updateCount.run();

        new Thread(new Runnable() {
            @Override public void run() {
                final List<AppItem> loaded = scanInstalledApps();
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (isFinishing() || d == null) return;
                        allApps.clear();
                        allApps.addAll(loaded);
                        listBox.removeAllViews();
                        rowViews.clear();
                        rowKeys.clear();
                        refreshers.clear();
                        if (allApps.isEmpty()) {
                            TextView empty = new TextView(AcceleratorActivity.this);
                            empty.setText("未扫描到可勾选的应用");
                            empty.setTextColor(COL_WARN);
                            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                            empty.setGravity(Gravity.CENTER);
                            empty.setPadding(0, dp(30), 0, dp(30));
                            listBox.addView(empty);
                        }
                        for (int i = 0; i < allApps.size(); i++) {
                            final AppItem item = allApps.get(i);
                            final LinearLayout row = new LinearLayout(AcceleratorActivity.this);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.setClickable(true);
                            row.setFocusable(true);
                            row.setPadding(dp(10), dp(8), dp(10), dp(8));
                            row.setElevation(dp(1.5f));
                            if (item.icon != null) {
                                ImageView iv = new ImageView(AcceleratorActivity.this);
                                iv.setImageDrawable(item.icon);
                                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                                row.addView(iv, new LinearLayout.LayoutParams(dp(34), dp(34)));
                            } else {
                                TextView ph = new TextView(AcceleratorActivity.this);
                                ph.setText(item.label.length() > 0 ? item.label.substring(0, 1) : "A");
                                ph.setTextColor(COL_ACCENT_LIGHT);
                                ph.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                                ph.setTypeface(Typeface.DEFAULT_BOLD);
                                ph.setGravity(Gravity.CENTER);
                                ph.setBackground(bgSolid(0xFF2A1D50, 9, COL_LINE_2, 1f));
                                row.addView(ph, new LinearLayout.LayoutParams(dp(34), dp(34)));
                            }
                            LinearLayout texts = new LinearLayout(AcceleratorActivity.this);
                            texts.setOrientation(LinearLayout.VERTICAL);
                            LinearLayout.LayoutParams tlp2 = new LinearLayout.LayoutParams(0, -2, 1f);
                            tlp2.setMargins(dp(10), 0, dp(8), 0);
                            row.addView(texts, tlp2);
                            TextView name = new TextView(AcceleratorActivity.this);
                            name.setText(item.label);
                            name.setTextColor(COL_TEXT);
                            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                            name.setTypeface(Typeface.DEFAULT_BOLD);
                            name.setSingleLine(true);
                            name.setEllipsize(TextUtils.TruncateAt.END);
                            texts.addView(name);
                            TextView pkg = new TextView(AcceleratorActivity.this);
                            pkg.setText(item.pkg);
                            pkg.setTextColor(COL_TEXT_3);
                            pkg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
                            pkg.setSingleLine(true);
                            pkg.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                            LinearLayout.LayoutParams plp2 = new LinearLayout.LayoutParams(-1, -2);
                            plp2.topMargin = dp(2);
                            texts.addView(pkg, plp2);
                            final TextView check = new TextView(AcceleratorActivity.this);
                            row.addView(check, new LinearLayout.LayoutParams(dp(26), dp(26)));
                            styleCheckBox(check, row, selected.contains(item.pkg));
                            final Runnable refresh = new Runnable() {
                                @Override public void run() { styleCheckBox(check, row, selected.contains(item.pkg)); }
                            };
                            refreshers.add(refresh);
                            row.setOnClickListener(new View.OnClickListener() {
                                @Override public void onClick(View v) {
                                    if (selected.contains(item.pkg)) selected.remove(item.pkg);
                                    else selected.add(item.pkg);
                                    refresh.run();
                                    updateCount.run();
                                }
                            });
                            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
                            rlp.topMargin = dp(5);
                            listBox.addView(row, rlp);
                            rowViews.add(row);
                            rowKeys.put(row, (item.label + " " + item.pkg).toLowerCase(Locale.US));
                            row.setTag(item.pkg);
                        }
                        TextWatcher watcher = new TextWatcher() {
                            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                            @Override public void afterTextChanged(Editable s) {
                                String q = s == null ? "" : s.toString().trim().toLowerCase(Locale.US);
                                for (View rv : rowViews) {
                                    String k = rowKeys.get(rv);
                                    rv.setVisibility(q.length() == 0 || (k != null && k.contains(q)) ? View.VISIBLE : View.GONE);
                                }
                            }
                        };
                        search.addTextChangedListener(watcher);
                    }
                });
            }
        }, "silong-split-scan").start();

        allBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                for (AppItem a : allApps) selected.add(a.pkg);
                for (Runnable r : refreshers) r.run();
                updateCount.run();
            }
        });
        clearBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                selected.clear();
                for (Runnable r : refreshers) r.run();
                updateCount.run();
            }
        });
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                AccelStore.setAllowApps(AcceleratorActivity.this, selected);
                updateSplitEntry();
                d.dismiss();
                if (SilongVpnService.isActive()) {
                    toast(selected.isEmpty() ? "已保存：全局加速，正在重连" : "已保存：" + selected.size() + " 个应用加速，正在重连");
                    ui.postDelayed(new Runnable() { @Override public void run() { connectWithSelected(); } }, 240);
                } else {
                    toast(selected.isEmpty() ? "已保存：未勾选，连接后全局加速" : "已保存：" + selected.size() + " 个应用，连接后生效");
                }
            }
        });

        d.setContentView(box);
        Window dw = d.getWindow();
        if (dw != null) {
            dw.setBackgroundDrawable(new ColorDrawable(0x00000000));
            dw.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams wlp = dw.getAttributes();
            wlp.width = Math.min(getResources().getDisplayMetrics().widthPixels - dp(24), dp(480));
            wlp.dimAmount = 0.62f;
            dw.setAttributes(wlp);
        }
        d.setCanceledOnTouchOutside(true);
        d.show();
    }

    private void showCustomSourceDialog() {
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(18), dp(18), dp(16));
        box.setBackground(bgSolid(COL_CARD, 18, COL_LINE_2, 1.5f));

        TextView title = new TextView(this);
        title.setText("自定义订阅源");
        title.setTextColor(COL_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);

        TextView tip = new TextView(this);
        tip.setText("填写 sing-box JSON 订阅地址，保存后立即拉取节点。");
        tip.setTextColor(COL_TEXT_2);
        tip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = dp(6);
        box.addView(tip, tlp);

        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setTextColor(COL_TEXT);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        input.setHintTextColor(0xFF7A6C9C);
        input.setHint("https://example.com/sing-box.json");
        String cur = AccelStore.getCustomSource(this);
        input.setText(cur.length() > 0 ? cur : AccelStore.DEFAULT_SOURCE);
        input.setSelection(input.getText().length());
        input.setPadding(dp(11), dp(10), dp(11), dp(10));
        input.setBackground(bgSolid(0xFF120B24, 11, COL_LINE_2, 1.2f));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, -2);
        ilp.topMargin = dp(12);
        box.addView(input, ilp);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams brlp = new LinearLayout.LayoutParams(-1, -2);
        brlp.topMargin = dp(15);
        box.addView(btnRow, brlp);

        TextView restore = dialogBtn("恢复内置", false);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, dp(42), 1f);
        rlp.setMargins(0, 0, dp(6), 0);
        btnRow.addView(restore, rlp);
        restore.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                AccelStore.setCustomSource(AcceleratorActivity.this, "");
                hideIme(input);
                d.dismiss();
                refreshSubscription(true);
            }
        });

        TextView cancel = dialogBtn("取消", false);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, dp(42), 1f);
        clp.setMargins(dp(3), 0, dp(3), 0);
        btnRow.addView(cancel, clp);
        cancel.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { d.dismiss(); } });

        TextView save = dialogBtn("保存并更新", true);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, dp(42), 1.2f);
        slp.setMargins(dp(6), 0, 0, 0);
        btnRow.addView(save, slp);
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String u = input.getText().toString().trim();
                if (!(u.startsWith("http://") || u.startsWith("https://"))) {
                    toast("请输入 http(s) 订阅地址");
                    return;
                }
                AccelStore.setCustomSource(AcceleratorActivity.this, u);
                hideIme(input);
                d.dismiss();
                refreshSubscription(true);
            }
        });

        d.setContentView(box);
        Window dw = d.getWindow();
        if (dw != null) {
            dw.setBackgroundDrawable(new ColorDrawable(0x00000000));
            dw.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams lp = dw.getAttributes();
            lp.width = getResources().getDisplayMetrics().widthPixels - dp(32);
            lp.dimAmount = 0.62f;
            dw.setAttributes(lp);
        }
        d.setCanceledOnTouchOutside(true);
        d.show();
    }

    private TextView dialogBtn(String text, boolean primary) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(primary ? 0xFFFFFFFF : COL_ACCENT_LIGHT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setBackground(ripple(primary
                ? bgGradient(new int[]{0xFF9B84F5, 0xFF6D28D9}, 11, 0xFFDDD6FE, 1.1f)
                : bgSolid(COL_CARD_2, 11, COL_LINE_2, 1.1f)));
        tv.setElevation(dp(2));
        return tv;
    }

    private void hideIme(View v) {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
        } catch (Throwable ignore) {}
    }

    // ------------------------------------------------------------ 节点测速（TCP 握手延迟）
    private void runLatencyTest() {
        if (pinging || nodes.isEmpty()) return;
        pinging = true;
        speedBtn.setText("测速中");
        speedBtn.setAlpha(0.6f);
        latency.clear();
        for (final AccelStore.Node n : nodes) {
            if (rowMeta.containsKey(n.tag)) {
                TextView tv = rowMeta.get(n.tag);
                tv.setText(metaText(n));
                tv.setTextColor(COL_TEXT_2);
            }
            if (rowLatency.containsKey(n.tag)) {
                styleLatencyBadge(rowLatency.get(n.tag), null);
            }
            pingPool.submit(new Runnable() {
                @Override public void run() {
                    long t0 = System.currentTimeMillis();
                    int ms = -1;
                    Socket s = new Socket();
                    try {
                        s.connect(new InetSocketAddress(n.server, n.port), 2500);
                        ms = (int) Math.max(1, System.currentTimeMillis() - t0);
                    } catch (Throwable t) {
                        ms = -1;
                    } finally {
                        try { s.close(); } catch (Throwable ignore) {}
                    }
                    final int result = ms;
                    latency.put(n.tag, result);
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            if (!alive) return;
                            TextView tv = rowMeta.get(n.tag);
                            if (tv != null) {
                                tv.setText(metaText(n));
                                tv.setTextColor(result < 0 ? COL_ERR : result < 260 ? COL_OK : COL_WARN);
                            }
                            styleLatencyBadge(rowLatency.get(n.tag), Integer.valueOf(result));
                        }
                    });
                }
            });
        }
        ui.postDelayed(new Runnable() {
            @Override public void run() {
                if (!alive) return;
                pinging = false;
                speedBtn.setText("测速");
                speedBtn.setAlpha(1f);
            }
        }, 2800);
    }

    private void toast(String s) {
        try { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {}
    }

    @Override protected void onResume() {
        super.onResume();
        alive = true;
        updateSplitEntry();
        refreshStatusUi();
        ui.removeCallbacks(poller);
        ui.post(poller);
    }

    @Override protected void onPause() {
        super.onPause();
        ui.removeCallbacks(poller);
    }

    @Override protected void onDestroy() {
        alive = false;
        ui.removeCallbacksAndMessages(null);
        try { pingPool.shutdownNow(); } catch (Throwable ignore) {}
        super.onDestroy();
    }

    // ------------------------------------------------------------ 绘制工具
    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private Drawable bgSolid(int fill, int radiusDp, int strokeColor, float strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) g.setStroke(Math.max(1, dp(strokeDp)), strokeColor);
        return g;
    }

    private Drawable bgGradient(int[] colors, int radiusDp, int strokeColor, float strokeDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) g.setStroke(Math.max(1, dp(strokeDp)), strokeColor);
        return g;
    }

    private Drawable ripple(Drawable content) {
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), content, null);
    }
}