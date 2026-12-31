package silong.hot;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.MimeTypeMap;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.text.Collator;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 11.3.16g 应用扫描：扫描设备上所有已安装应用，查看每个应用的目录、私有目录与下载文件，
 * 支持搜索、在应用目录中浏览、分享文件与导出到公共 Download 目录。
 * 只使用纯 Java + 现有 Manifest 权限（QUERY_ALL_PACKAGES / MANAGE_EXTERNAL_STORAGE / FileProvider）。
 */
public final class AppScanner {
    private static final String TAG = "SilongAppScanner";
    private static WeakReference<Session> sActive;
    private static boolean sRootChecked = false;
    private static String sRootBinary = null;
    private static volatile boolean sRootConfirmed = false;

    private static final int REQ_STORAGE_PERM = 0x5C01;
    private static final int MAX_DOWNLOADS = 300;
    private static final long SCAN_DEADLINE_MS = 5200L;
    private static final int MAX_SCAN_FILES = 9000;
    private static final int MAX_SCAN_DEPTH = 8;

    public static void open(Activity a) {
        if (a == null) return;
        try {
            Session old = sActive != null ? sActive.get() : null;
            if (old != null && old.dlg != null && old.dlg.isShowing()) {
                try { old.dlg.dismiss(); } catch (Throwable ignore) {}
            }
            Session s = new Session(a);
            sActive = new WeakReference<Session>(s);
            s.show();
        } catch (Throwable t) {
            toast(a, "应用扫描打开失败：" + t);
        }
    }

    /** 由 UiV2Helper.onMainResume 调用：从系统授权页/权限弹窗返回后自动刷新。 */
    public static void onMainResume(Activity a) {
        try {
            Session s = sActive != null ? sActive.get() : null;
            if (s != null && s.a == a && s.dlg != null && s.dlg.isShowing()) s.onResumed();
        } catch (Throwable ignore) {}
    }

    // ------------------------------------------------------------------ 数据模型
    private static final class AppItem {
        String label = "";
        String pkg = "";
        Drawable icon;
        boolean system;
        ApplicationInfo info;
    }

    private static final class RootInfo {
        String label;
        String path;
        boolean publicDir;
        RootInfo(String label, String path, boolean publicDir) {
            this.label = label; this.path = path; this.publicDir = publicDir;
        }
    }

    private static final class FsEntry {
        String name;
        String path;
        boolean dir;
        long size;
        long mtime;
        boolean rootShell;
        boolean media;
        String owner = "";
        FsEntry(String name, String path, boolean dir, long size, long mtime, boolean rootShell) {
            this.name = name; this.path = path; this.dir = dir; this.size = size; this.mtime = mtime; this.rootShell = rootShell;
        }
    }

    private static final class Row {
        int type; // 1 header, 2 root, 3 dir, 4 file, 5 up, 6 note
        String title;
        String subtitle;
        FsEntry entry;
        RootInfo root;
    }

    private static final class ListResult {
        boolean ok;
        boolean rootUsed;
        List<FsEntry> entries = new ArrayList<FsEntry>();
    }

    private static final class ExportResult {
        boolean ok;
        String error;
        String displayPath;
    }

    // ------------------------------------------------------------------ 主会话
    private static final class Session {
        final Activity a;
        Dialog dlg;
        LinearLayout root;
        int screen = 0; // 0 应用列表，1 应用详情

        // 应用列表
        List<AppItem> apps;
        boolean appsLoading = false;
        String lastQuery = "";
        EditText search;
        TextView listStatus;
        TextView permBanner;
        AppAdapter appAdapter;
        boolean lastPermOk = false;

        // 应用详情
        AppItem currentApp;
        DetailAdapter detailAdapter;
        TextView detailTitle;
        TextView detailSub;
        TextView detailPath;
        TextView detailStatus;
        TextView detailUpBtn;
        List<FsEntry> hubItems = new ArrayList<FsEntry>();
        boolean hubLoading = false;
        int hubToken = 0;
        String hubError = null;
        TextView hubStatus;
        int detailMode = 0; // 0 总览，1 浏览目录
        int detailScanToken = 0;
        int browseToken = 0;
        boolean detailScanning = false;
        List<RootInfo> roots = new ArrayList<RootInfo>();
        Map<String, String> rootStatus = new HashMap<String, String>();
        List<FsEntry> downloads = new ArrayList<FsEntry>();
        String curBrowsePath = null;
        RootInfo curBrowseRoot = null;
        List<FsEntry> curDirEntries = null;
        boolean curDirLoading = false;
        String curDirError = null;

        Session(Activity a) { this.a = a; }

        void show() {
            dlg = new Dialog(a);
            dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
            root = new LinearLayout(a);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(dp(16), dp(14), dp(16), dp(10));
            root.setBackground(UiGlass.roundedDrawable(a, 20f, true));
            dlg.setContentView(root);
            Window w = dlg.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(0));
                WindowManager.LayoutParams lp = w.getAttributes();
                int sw = a.getResources().getDisplayMetrics().widthPixels;
                int sh = a.getResources().getDisplayMetrics().heightPixels;
                lp.width = Math.min((int) (sw * 0.94f), dp(460));
                lp.height = Math.min((int) (sh * 0.86f), dp(780));
                lp.gravity = Gravity.CENTER;
                lp.dimAmount = 0.55f;
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                w.setAttributes(lp);
            }
            dlg.setOnKeyListener(new DialogInterface.OnKeyListener() {
                @Override public boolean onKey(DialogInterface d, int keyCode, KeyEvent event) {
                    if (keyCode == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_UP) {
                        navigateBack();
                        return true;
                    }
                    return false;
                }
            });
            dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override public void onDismiss(DialogInterface d) {
                    Session act = sActive != null ? sActive.get() : null;
                    if (act == Session.this) sActive = null;
                }
            });
            dlg.show();
            try { UiGlass.applyWindowBlur(dlg); } catch (Throwable ignore) {}
            lastPermOk = hasStorageAccess(a);
            showAppListScreen();
        }

        void onResumed() {
            boolean ok = hasStorageAccess(a);
            if (ok != lastPermOk) {
                lastPermOk = ok;
                updatePermBanner();
                if (ok && screen == 1 && detailMode == 0 && currentApp != null) {
                    startDetailScan();
                }
            }
        }

        // ---------------------------------------------------------- 应用列表界面
        void showAppListScreen() {
            screen = 0;
            detailScanToken++;
            browseToken++;
            currentApp = null;
            root.removeAllViews();

            LinearLayout head = new LinearLayout(a);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);
            TextView title = new TextView(a);
            title.setText("应用扫描");
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(UiGlass.textPrimary());
            head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView hubBtn = new TextView(a);
            hubBtn.setText("下载专区");
            hubBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            hubBtn.setTextColor(UiGlass.textPrimary());
            hubBtn.setPadding(dp(8), dp(6), dp(8), dp(6));
            hubBtn.setBackground(scanBoxBg());
            hubBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { hideSoftKeyboard(); showDownloadsHubScreen(); } });
            head.addView(hubBtn);
            TextView close = new TextView(a);
            close.setText("×");
            close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
            close.setTextColor(UiGlass.textPrimary());
            close.setPadding(dp(10), dp(2), dp(4), dp(2));
            close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } });
            head.addView(close);
            root.addView(head);

            permBanner = new TextView(a);
            permBanner.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            permBanner.setTextColor(UiGlass.textPrimary());
            permBanner.setPadding(dp(10), dp(8), dp(10), dp(8));
            permBanner.setBackground(scanBoxBg());
            permBanner.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { requestStorageAccess(); }
            });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            plp.topMargin = dp(8);
            root.addView(permBanner, plp);
            updatePermBanner();

            search = new EditText(a);
            search.setHint("搜索应用名称或包名");
            search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            search.setTextColor(UiGlass.textPrimary());
            search.setHintTextColor(UiGlass.textSecondary());
            search.setSingleLine(true);
            search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
            search.setBackground(scanBoxBg());
            search.setPadding(dp(12), dp(9), dp(12), dp(9));
            search.setText(lastQuery);
            if (lastQuery != null && lastQuery.length() > 0) search.setSelection(search.getText().length());
            search.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override public void afterTextChanged(Editable s) {
                    lastQuery = s == null ? "" : s.toString();
                    if (appAdapter != null) appAdapter.filter(lastQuery);
                    updateAppStatus();
                }
            });
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = dp(10);
            root.addView(search, slp);

            listStatus = new TextView(a);
            listStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            listStatus.setTextColor(UiGlass.textSecondary());
            listStatus.setPadding(dp(2), dp(7), dp(2), dp(5));
            root.addView(listStatus);

            ListView lv = new ListView(a);
            lv.setDivider(null);
            lv.setDividerHeight(0);
            lv.setSelector(new ColorDrawable(Color.TRANSPARENT));
            lv.setBackgroundColor(Color.TRANSPARENT);
            lv.setCacheColorHint(Color.TRANSPARENT);
            lv.setClipToPadding(false);
            lv.setPadding(0, 0, 0, dp(6));
            appAdapter = new AppAdapter(this);
            lv.setAdapter(appAdapter);
            lv.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
                @Override public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                    AppItem item = appAdapter.getItem(position);
                    if (item != null) {
                        hideSoftKeyboard();
                        showDetailScreen(item);
                    }
                }
            });
            root.addView(lv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            if (apps == null) {
                loadApps();
            } else {
                appAdapter.setItems(apps, lastQuery);
                updateAppStatus();
            }
        }

        void updatePermBanner() {
            if (permBanner == null) return;
            boolean ok = hasStorageAccess(a);
            permBanner.setVisibility(ok ? View.GONE : View.VISIBLE);
            if (!ok) {
                if (Build.VERSION.SDK_INT >= 30) {
                    permBanner.setText("未开启「所有文件访问权限」：可能看不到其他应用的私有目录与下载文件。点此去开启，返回后自动刷新");
                } else {
                    permBanner.setText("未授予存储读取权限：可能看不到其他应用的目录与下载文件。点此授权，返回后自动刷新");
                }
            }
        }

        void requestStorageAccess() {
            try {
                if (Build.VERSION.SDK_INT >= 30) {
                    Intent i;
                    try {
                        i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + a.getPackageName()));
                        a.startActivity(i);
                    } catch (Throwable t) {
                        a.startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                    }
                } else {
                    a.requestPermissions(new String[]{
                            android.Manifest.permission.READ_EXTERNAL_STORAGE,
                            android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                    }, REQ_STORAGE_PERM);
                    toast(a, "请允许存储权限，返回后会自动刷新");
                }
            } catch (Throwable t) {
                toast(a, "无法打开权限设置：" + t);
            }
        }

        void updateAppStatus() {
            if (listStatus == null || apps == null || appAdapter == null) return;
            int total = apps.size();
            int shown = appAdapter.getCount();
            String q = lastQuery == null ? "" : lastQuery.trim();
            if (q.length() > 0) listStatus.setText("共 " + total + " 个应用 · 匹配 " + shown + " 个 · 点应用查看目录与下载文件");
            else listStatus.setText("共 " + total + " 个应用 · 点应用查看目录、私有目录与下载文件");
        }

        void loadApps() {
            if (appsLoading) return;
            appsLoading = true;
            if (listStatus != null) listStatus.setText("正在扫描设备上的所有应用…");
            new Thread(new Runnable() {
                @Override public void run() {
                    final List<AppItem> loaded = scanInstalledApps(a);
                    runOnUi(new Runnable() {
                        @Override public void run() {
                            appsLoading = false;
                            if (!isAlive()) return;
                            apps = loaded;
                            if (appAdapter != null && screen == 0) {
                                appAdapter.setItems(apps, lastQuery);
                                updateAppStatus();
                            }
                        }
                    });
                }
            }, "silong-app-scan").start();
        }

        // ---------------------------------------------------------- 应用详情界面
        void showDetailScreen(AppItem app) {
            screen = 1;
            currentApp = app;
            detailMode = 0;
            curBrowsePath = null;
            curBrowseRoot = null;
            curDirEntries = null;
            curDirError = null;
            downloads = new ArrayList<FsEntry>();
            rootStatus = new HashMap<String, String>();
            roots = buildRoots(a, app);
            detailScanToken++;
            browseToken++;
            root.removeAllViews();

            LinearLayout head = new LinearLayout(a);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);

            TextView back = new TextView(a);
            back.setText("‹");
            back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f);
            back.setTextColor(UiGlass.textPrimary());
            back.setPadding(dp(4), 0, dp(8), dp(4));
            back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { navigateBack(); } });
            head.addView(back);

            ImageView icon = new ImageView(a);
            icon.setImageDrawable(app.icon);
            head.addView(icon, new LinearLayout.LayoutParams(dp(34), dp(34)));

            LinearLayout titleCol = new LinearLayout(a);
            titleCol.setOrientation(LinearLayout.VERTICAL);
            titleCol.setPadding(dp(9), 0, dp(4), 0);
            detailTitle = new TextView(a);
            detailTitle.setText(app.label);
            detailTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            detailTitle.setTypeface(Typeface.DEFAULT_BOLD);
            detailTitle.setTextColor(UiGlass.textPrimary());
            detailTitle.setSingleLine(true);
            detailTitle.setEllipsize(TextUtils.TruncateAt.END);
            titleCol.addView(detailTitle);
            detailSub = new TextView(a);
            String ver = "";
            try {
                PackageInfo pi = a.getPackageManager().getPackageInfo(app.pkg, 0);
                if (pi.versionName != null && pi.versionName.length() > 0) ver = " · " + pi.versionName;
            } catch (Throwable ignore) {}
            detailSub.setText(app.pkg + ver);
            detailSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            detailSub.setTextColor(UiGlass.textSecondary());
            detailSub.setSingleLine(true);
            detailSub.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            titleCol.addView(detailSub);
            head.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView refresh = new TextView(a);
            refresh.setText("刷新");
            refresh.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            refresh.setTextColor(UiGlass.textPrimary());
            refresh.setPadding(dp(8), dp(6), dp(8), dp(6));
            refresh.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (detailMode == 0) startDetailScan();
                    else if (curBrowsePath != null) browseDir(curBrowsePath, curBrowseRoot);
                }
            });
            head.addView(refresh);

            TextView close = new TextView(a);
            close.setText("×");
            close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
            close.setTextColor(UiGlass.textPrimary());
            close.setPadding(dp(8), 0, dp(2), dp(2));
            close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } });
            head.addView(close);
            root.addView(head);

            LinearLayout pathRow = new LinearLayout(a);
            pathRow.setOrientation(LinearLayout.HORIZONTAL);
            pathRow.setGravity(Gravity.CENTER_VERTICAL);
            pathRow.setPadding(0, dp(6), 0, dp(2));
            detailPath = new TextView(a);
            detailPath.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            detailPath.setTextColor(UiGlass.textSecondary());
            detailPath.setMaxLines(2);
            detailPath.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            pathRow.addView(detailPath, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            detailUpBtn = new TextView(a);
            detailUpBtn.setText("↑ 上级");
            detailUpBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            detailUpBtn.setTextColor(UiGlass.textPrimary());
            detailUpBtn.setPadding(dp(8), dp(4), dp(4), dp(4));
            detailUpBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { goParent(); }
            });
            pathRow.addView(detailUpBtn);
            root.addView(pathRow);

            detailStatus = new TextView(a);
            detailStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            detailStatus.setTextColor(UiGlass.textSecondary());
            detailStatus.setPadding(dp(2), dp(2), dp(2), dp(6));
            root.addView(detailStatus);

            ListView lv = new ListView(a);
            lv.setDivider(null);
            lv.setDividerHeight(0);
            lv.setSelector(new ColorDrawable(Color.TRANSPARENT));
            lv.setBackgroundColor(Color.TRANSPARENT);
            lv.setCacheColorHint(Color.TRANSPARENT);
            lv.setClipToPadding(false);
            lv.setPadding(0, 0, 0, dp(6));
            detailAdapter = new DetailAdapter(this);
            lv.setAdapter(detailAdapter);
            lv.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
                @Override public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                    if (detailAdapter == null) return;
                    Row r = detailAdapter.getItem(position);
                    if (r == null) return;
                    if (r.type == 2 && r.root != null) {
                        browseDir(r.root.path, r.root);
                    } else if (r.type == 3 && r.entry != null) {
                        browseDir(r.entry.path, curBrowseRoot);
                    } else if (r.type == 4 && r.entry != null) {
                        showFileActions(r.entry);
                    } else if (r.type == 5) {
                        goParent();
                    } else if (r.type == 7 && currentApp != null) {
                        try { ApkWorkbench.open(a, currentApp.label, currentApp.pkg, currentApp.info != null ? currentApp.info.sourceDir : null); }
                        catch (Throwable t) { toast(a, "APK 工坊打开失败：" + t); }
                    }
                }
            });
            root.addView(lv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            renderDetailOverview();
            startDetailScan();
        }

        void startDetailScan() {
            if (currentApp == null) return;
            final int token = ++detailScanToken;
            detailScanning = true;
            detailMode = (curBrowsePath == null) ? 0 : detailMode;
            if (detailMode == 0) {
                if (detailPath != null) detailPath.setText("总览 · 下载文件与应用目录");
                if (detailUpBtn != null) detailUpBtn.setVisibility(View.GONE);
                if (detailStatus != null) detailStatus.setText("正在扫描该应用的目录、私有目录和下载文件…");
                renderDetailOverview();
            }
            final Activity act = a;
            final AppItem app = currentApp;
            final List<RootInfo> rs = buildRoots(act, app);
            new Thread(new Runnable() {
                @Override public void run() {
                    final Map<String, String> statuses = new HashMap<String, String>();
                    for (RootInfo r : rs) {
                        if (!isAlive()) return;
                        statuses.put(r.path, probeRoot(act, r));
                        if (token != detailScanToken) return;
                    }
                    final List<FsEntry> dl = collectDownloads(act, app, rs, token);
                    runOnUi(new Runnable() {
                        @Override public void run() {
                            if (!isAlive() || currentApp != app || token != detailScanToken) return;
                            roots = rs;
                            rootStatus = statuses;
                            downloads = dl;
                            detailScanning = false;
                            if (detailMode == 0) {
                                renderDetailOverview();
                                if (detailStatus != null) {
                                    String msg = "点「下载文件」里的条目可打开查看、分享到 QQ/微信或保存到公共下载。";
                                    if (dl.isEmpty()) msg = "未发现可访问的下载文件；可点下方「应用下载目录/公共下载目录」逐级浏览，或检查存储权限" + (rootAvailable() ? "（已检测到 Root，可尝试读取私有目录）" : "") + "。";
                                    detailStatus.setText(msg);
                                }
                            }
                        }
                    });
                }
            }, "silong-app-detail-scan").start();
        }

        void renderDetailOverview() {
            detailMode = 0;
            curBrowsePath = null;
            curDirEntries = null;
            if (detailPath != null) detailPath.setText("总览 · 下载文件与应用目录");
            if (detailUpBtn != null) detailUpBtn.setVisibility(View.GONE);
            List<Row> rows = new ArrayList<Row>();

            Row h1 = header("下载文件" + (downloads != null && downloads.size() > 0 ? "（" + downloads.size() + "）" : ""));
            rows.add(h1);
            if (detailScanning && (downloads == null || downloads.isEmpty())) {
                rows.add(note("正在扫描应用的目录与下载文件…"));
            } else if (downloads == null || downloads.isEmpty()) {
                rows.add(note("未在这个应用的目录或公共 Download 里发现下载文件。若这是浏览器，请确认已开启「所有文件访问权限」；Android 11+ 其他应用私有目录仍需 Root 才能读取。"));
            } else {
                int n = Math.min(downloads.size(), MAX_DOWNLOADS);
                for (int i = 0; i < n; i++) rows.add(fileRow(downloads.get(i), true));
                if (downloads.size() > n) rows.add(note("还有 " + (downloads.size() - n) + " 个文件未显示，可在下方目录中浏览。"));
            }

            rows.add(header("应用目录（点击进入浏览）"));
            if (roots == null || roots.isEmpty()) {
                rows.add(note("未找到该应用的存储目录"));
            } else {
                for (RootInfo r : roots) {
                    Row rr = new Row();
                    rr.type = 2;
                    rr.root = r;
                    rr.title = r.label;
                    String st = rootStatus != null ? rootStatus.get(r.path) : null;
                    if (st == null) st = detailScanning ? "检测中…" : "点击查看";
                    rr.subtitle = r.path + "\n" + st;
                    rows.add(rr);
                }
            }

            rows.add(header("APK 工坊（查看包内文件 / 反编译 / 重打包）"));
            Row apkRow = new Row();
            apkRow.type = 7;
            apkRow.title = "APK 工坊：反编译 · 改版本号 · 加权限 · 重新打包签名";
            apkRow.subtitle = "无需私有目录权限即可浏览安装包内所有文件；支持解包 smali 与编辑后重新打包并签名";
            rows.add(apkRow);

            rows.add(header("说明"));
            rows.add(note("上方「下载文件」会列出该应用专属下载文件夹（如 Download/BaiduBrowser 等）、MediaStore 里属于该应用的文件，以及浏览器直接下到公共 Download 的图片/视频等。点文件可「打开查看」「分享（系统面板可选 QQ、微信）」「保存到公共下载」。Android 11+ 其他应用私有目录（data）未 Root 时系统禁止读取；查看安装包里的全部内容请用上方 APK 工坊。"));
            if (detailAdapter != null) detailAdapter.setRows(rows);
        }

        void browseDir(final String path, final RootInfo rootInfo) {
            if (path == null) return;
            final int token = ++browseToken;
            detailMode = 1;
            curBrowsePath = path;
            curBrowseRoot = rootInfo;
            curDirEntries = null;
            curDirError = null;
            curDirLoading = true;
            if (detailPath != null) {
                String label = rootInfo != null ? rootInfo.label : "目录";
                detailPath.setText(label + "\n" + path);
            }
            if (detailUpBtn != null) detailUpBtn.setVisibility(View.VISIBLE);
            if (detailStatus != null) detailStatus.setText("正在读取目录…");
            List<Row> loading = new ArrayList<Row>();
            loading.add(upRow());
            loading.add(note("正在读取目录…"));
            if (detailAdapter != null) detailAdapter.setRows(loading);
            new Thread(new Runnable() {
                @Override public void run() {
                    final ListResult res = listDir(a, path);
                    runOnUi(new Runnable() {
                        @Override public void run() {
                            if (!isAlive() || token != browseToken || detailMode != 1 || !path.equals(curBrowsePath)) return;
                            curDirLoading = false;
                            if (res.ok) {
                                curDirEntries = res.entries;
                                curDirError = null;
                                if (detailStatus != null) detailStatus.setText("共 " + res.entries.size() + " 项" + (res.rootUsed ? " · 通过 Root 读取" : ""));
                            } else {
                                curDirEntries = null;
                                curDirError = "无法读取该目录：无权限或不存在（Android 系统限制私有目录，未 Root 时请用 APK 工坊查看安装包内容）";
                                if (detailStatus != null) detailStatus.setText(curDirError);
                            }
                            renderBrowse();
                        }
                    });
                }
            }, "silong-app-browse").start();
        }

        void renderBrowse() {
            if (curBrowsePath == null) { renderDetailOverview(); return; }
            List<Row> rows = new ArrayList<Row>();
            rows.add(upRow());
            if (curDirLoading) {
                rows.add(note("正在读取目录…"));
            } else if (curDirError != null) {
                rows.add(note(curDirError));
            } else if (curDirEntries == null || curDirEntries.isEmpty()) {
                rows.add(note("此目录为空"));
            } else {
                for (FsEntry e : curDirEntries) {
                    rows.add(fileRow(e, false));
                }
            }
            if (detailAdapter != null) detailAdapter.setRows(rows);
        }

        Row upRow() {
            Row r = new Row();
            r.type = 5;
            r.title = "↑ 返回上级目录";
            String p = parentPath(curBrowsePath, curBrowseRoot != null ? curBrowseRoot.path : null);
            r.subtitle = p == null ? "返回总览" : p;
            return r;
        }

        void goParent() {
            if (detailMode != 1 || curBrowsePath == null) return;
            String rootPath = curBrowseRoot != null ? curBrowseRoot.path : null;
            String parent = parentPath(curBrowsePath, rootPath);
            if (parent == null) {
                browseToken++;
                renderDetailOverview();
                if (!detailScanning) {
                    if (detailStatus != null) detailStatus.setText("点文件可分享或导出；点目录可继续浏览。");
                }
            } else {
                browseDir(parent, curBrowseRoot);
            }
        }

        void navigateBack() {
            if (screen == 2) {
                screen = 0;
                hubToken++;
                showAppListScreen();
            } else if (screen == 1) {
                if (detailMode == 1) {
                    goParent();
                } else {
                    showAppListScreen();
                }
            } else {
                try { dlg.dismiss(); } catch (Throwable ignore) {}
            }
        }

        void hideSoftKeyboard() {
            try {
                View v = a.getCurrentFocus();
                if (v != null) {
                    android.view.inputmethod.InputMethodManager im = (android.view.inputmethod.InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (im != null) im.hideSoftInputFromWindow(v.getWindowToken(), 0);
                }
            } catch (Throwable ignore) {}
        }

        boolean isAlive() {
            return a != null && !a.isFinishing() && dlg != null && dlg.isShowing();
        }

        void runOnUi(Runnable r) {
            try { a.runOnUiThread(r); } catch (Throwable ignore) {}
        }

        // ---------------------------------------------------------- 下载专区
        void showDownloadsHubScreen() {
            screen = 2;
            root.removeAllViews();
            hubItems = new ArrayList<FsEntry>();
            hubLoading = false;
            hubError = null;
            LinearLayout head = new LinearLayout(a);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);
            TextView back = new TextView(a);
            back.setText("‹");
            back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f);
            back.setTextColor(UiGlass.textPrimary());
            back.setPadding(dp(4), 0, dp(8), dp(4));
            back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { hubToken++; showAppListScreen(); } });
            head.addView(back);
            TextView title = new TextView(a);
            title.setText("下载专区");
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(UiGlass.textPrimary());
            title.setPadding(dp(2), 0, 0, 0);
            head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView refresh = new TextView(a);
            refresh.setText("刷新");
            refresh.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            refresh.setTextColor(UiGlass.textPrimary());
            refresh.setPadding(dp(8), dp(6), dp(8), dp(6));
            refresh.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { startHubScan(); } });
            head.addView(refresh);
            TextView close = new TextView(a);
            close.setText("×");
            close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
            close.setTextColor(UiGlass.textPrimary());
            close.setPadding(dp(10), dp(2), dp(4), dp(2));
            close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } });
            head.addView(close);
            root.addView(head);

            hubStatus = new TextView(a);
            hubStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            hubStatus.setTextColor(UiGlass.textSecondary());
            hubStatus.setPadding(dp(2), dp(8), dp(2), dp(6));
            hubStatus.setText("全设备下载文件：公共下载目录、系统下载索引、各应用内外目录，点文件可打开查看、分享或导出。");
            root.addView(hubStatus);

            ListView lv = new ListView(a);
            lv.setDivider(null);
            lv.setDividerHeight(0);
            lv.setSelector(new ColorDrawable(Color.TRANSPARENT));
            lv.setBackgroundColor(Color.TRANSPARENT);
            lv.setCacheColorHint(Color.TRANSPARENT);
            lv.setClipToPadding(false);
            lv.setPadding(0, 0, 0, dp(6));
            detailAdapter = new DetailAdapter(this);
            lv.setAdapter(detailAdapter);
            lv.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
                @Override public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                    if (detailAdapter == null) return;
                    Row r = detailAdapter.getItem(position);
                    if (r != null && r.type == 4 && r.entry != null) showFileActions(r.entry);
                }
            });
            root.addView(lv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            startHubScan();
        }

        void startHubScan() {
            final int token = ++hubToken;
            hubLoading = true;
            hubError = null;
            if (hubStatus != null) hubStatus.setText("正在扫描全设备下载文件…");
            renderHubRows();
            final Activity act = a;
            new Thread(new Runnable() {
                @Override public void run() {
                    final List<FsEntry> list = collectHubDownloads(act, token);
                    runOnUi(new Runnable() {
                        @Override public void run() {
                            if (!isAlive() || screen != 2 || token != hubToken) return;
                            hubLoading = false;
                            hubItems = list;
                            if (list.isEmpty()) hubError = "未发现下载文件。可检查所有文件访问权限；应用内部私有下载需 Root；可到应用详情使用 APK 工坊。";
                            renderHubRows();
                            if (hubStatus != null) hubStatus.setText("共找到 " + list.size() + " 个下载文件 · 点文件可打开查看、分享或导出到公共下载目录");
                        }
                    });
                }
            }, "silong-downloads-hub").start();
        }

        void renderHubRows() {
            if (detailAdapter == null) return;
            List<Row> rows = new ArrayList<Row>();
            if (hubLoading && (hubItems == null || hubItems.isEmpty())) {
                rows.add(note("正在扫描全设备下载文件（公共 Download、系统索引、各应用目录）…"));
            } else if (hubItems == null || hubItems.isEmpty()) {
                rows.add(note(hubError == null ? "未发现下载文件" : hubError));
            } else {
                rows.add(header("下载文件（" + hubItems.size() + "）"));
                int n = Math.min(hubItems.size(), 300);
                for (int i = 0; i < n; i++) rows.add(fileRow(hubItems.get(i), true));
                if (hubItems.size() > n) rows.add(note("还有 " + (hubItems.size() - n) + " 个文件未显示，可到对应应用详情查看。"));
            }
            rows.add(header("说明"));
            rows.add(note("这里汇总公共下载目录、系统媒体库下载索引、各应用的 Android/data 与 Android/media 等可访问目录中的文件。点文件选「打开查看」可在本应用内直接阅读文本/查看图片，或「用其他应用打开」「分享」「导出」到 Download/应用扫描导出。私有目录（data）需 Root 才能访问。"));
            detailAdapter.setRows(rows);
        }

        // ---------------------------------------------------------- 打开查看文件
        void viewEntry(final FsEntry e) {
            if (e == null) return;
            final String lower = e.name == null ? "" : e.name.toLowerCase(Locale.ROOT);
            if (isImageName(lower)) {
                toast(a, "正在加载图片…");
                new Thread(new Runnable() {
                    @Override public void run() {
                        byte[] data = readEntryLimited(e, 24 * 1024 * 1024);
                        android.graphics.Bitmap bmp = null;
                        if (data != null) {
                            try { bmp = android.graphics.BitmapFactory.decodeByteArray(data, 0, data.length); } catch (Throwable ignore) {}
                        }
                        final android.graphics.Bitmap fb = bmp;
                        final boolean fdata = data != null;
                        runOnUi(new Runnable() {
                            @Override public void run() {
                                if (!isAlive()) return;
                                if (fb == null) {
                                    if (fdata) toast(a, "图片无法解码或文件过大，改用其他应用打开");
                                    else toast(a, "读取文件失败：无权限访问");
                                    if (fdata) openEntryExternal(e);
                                } else {
                                    showImageViewer(e, fb);
                                }
                            }
                        });
                    }
                }, "silong-view-img").start();
            } else if (isTextName(lower)) {
                toast(a, "正在读取文本…");
                new Thread(new Runnable() {
                    @Override public void run() {
                        final byte[] data = readEntryLimited(e, 900 * 1024);
                        final String text;
                        if (data == null) text = null;
                        else text = decodeText(data);
                        runOnUi(new Runnable() {
                            @Override public void run() {
                                if (!isAlive()) return;
                                if (text == null) {
                                    toast(a, "读取失败：无权限访问该文件，改用其他应用打开");
                                    openEntryExternal(e);
                                } else {
                                    showTextViewer(e, text + (e.size > data.length ? "\n\n…（仅显示前 " + formatSize(data.length) + "）" : ""));
                                }
                            }
                        });
                    }
                }, "silong-view-text").start();
            } else {
                openEntryExternal(e);
            }
        }

        void showTextViewer(final FsEntry e, String text) {
            final Dialog d = new Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(16), dp(14), dp(16), dp(10));
            box.setBackground(UiGlass.roundedDrawable(a, 20f, true));
            TextView title = new TextView(a);
            title.setText(e.name);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(UiGlass.textPrimary());
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            box.addView(title);
            TextView path = new TextView(a);
            path.setText(e.path);
            path.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            path.setTextColor(UiGlass.textSecondary());
            path.setPadding(0, dp(3), 0, dp(6));
            box.addView(path);
            android.widget.ScrollView sv = new android.widget.ScrollView(a);
            TextView body = new TextView(a);
            body.setText(text);
            body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            body.setTypeface(Typeface.MONOSPACE);
            body.setTextColor(UiGlass.textPrimary());
            body.setTextIsSelectable(true);
            body.setLineSpacing(dp(2), 1f);
            body.setPadding(dp(8), dp(8), dp(8), dp(8));
            body.setBackground(scanBoxBg());
            sv.addView(body);
            box.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            LinearLayout btns = new LinearLayout(a);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = dp(8);
            TextView ext = buildButton(a, "用其他应用打开", true, new Runnable() { @Override public void run() { d.dismiss(); openEntryExternal(e); } });
            btns.addView(ext, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView share = buildButton(a, "分享", false, new Runnable() { @Override public void run() { d.dismiss(); shareEntry(e); } });
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); slp.leftMargin = dp(8);
            btns.addView(share, slp);
            TextView close = buildButton(a, "关闭", false, new Runnable() { @Override public void run() { d.dismiss(); } });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); clp.leftMargin = dp(8);
            btns.addView(close, clp);
            box.addView(btns, blp);
            d.setContentView(box);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(0));
                WindowManager.LayoutParams lp = w.getAttributes();
                int sw = a.getResources().getDisplayMetrics().widthPixels;
                int sh = a.getResources().getDisplayMetrics().heightPixels;
                lp.width = Math.min((int) (sw * 0.94f), dp(460));
                lp.height = Math.min((int) (sh * 0.84f), dp(720));
                lp.gravity = Gravity.CENTER;
                lp.dimAmount = 0.5f;
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                w.setAttributes(lp);
            }
            d.show();
            try { UiGlass.applyWindowBlur(d); } catch (Throwable ignore) {}
        }

        void showImageViewer(final FsEntry e, android.graphics.Bitmap bmp) {
            final Dialog d = new Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(16), dp(14), dp(16), dp(10));
            box.setBackground(UiGlass.roundedDrawable(a, 20f, true));
            TextView title = new TextView(a);
            title.setText(e.name);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(UiGlass.textPrimary());
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            box.addView(title);
            TextView path = new TextView(a);
            path.setText(e.path);
            path.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            path.setTextColor(UiGlass.textSecondary());
            path.setPadding(0, dp(3), 0, dp(6));
            box.addView(path);
            android.widget.ScrollView sv = new android.widget.ScrollView(a);
            ImageView iv = new ImageView(a);
            iv.setAdjustViewBounds(true);
            iv.setImageBitmap(bmp);
            sv.addView(iv);
            box.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            LinearLayout btns = new LinearLayout(a);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = dp(8);
            TextView ext = buildButton(a, "用其他应用打开", true, new Runnable() { @Override public void run() { d.dismiss(); openEntryExternal(e); } });
            btns.addView(ext, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView share = buildButton(a, "分享", false, new Runnable() { @Override public void run() { d.dismiss(); shareEntry(e); } });
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); slp.leftMargin = dp(8);
            btns.addView(share, slp);
            TextView close = buildButton(a, "关闭", false, new Runnable() { @Override public void run() { d.dismiss(); } });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); clp.leftMargin = dp(8);
            btns.addView(close, clp);
            box.addView(btns, blp);
            d.setContentView(box);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(0));
                WindowManager.LayoutParams lp = w.getAttributes();
                int sw = a.getResources().getDisplayMetrics().widthPixels;
                int sh = a.getResources().getDisplayMetrics().heightPixels;
                lp.width = Math.min((int) (sw * 0.94f), dp(460));
                lp.height = Math.min((int) (sh * 0.84f), dp(720));
                lp.gravity = Gravity.CENTER;
                lp.dimAmount = 0.5f;
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                w.setAttributes(lp);
            }
            d.show();
            try { UiGlass.applyWindowBlur(d); } catch (Throwable ignore) {}
        }

        void openEntryExternal(final FsEntry e) {
            new Thread(new Runnable() {
                @Override public void run() {
                    Uri uri = null; String err = null;
                    try {
                        File direct = new File(e.path);
                        if (!e.rootShell && direct.isFile() && direct.canRead()) uri = fileProviderUri(a, direct);
                        if (uri == null) {
                            File dir = new File(a.getCacheDir(), "appscan_open");
                            if (!dir.exists()) dir.mkdirs();
                            File tmp = uniqueFile(dir, safeName(e.name));
                            if (copyEntryToFile(e, tmp)) uri = fileProviderUri(a, tmp);
                            else err = "读取失败：无权限访问该文件";
                        }
                    } catch (Throwable t) { err = "准备文件失败：" + t; }
                    final Uri furi = uri; final String ferr = err;
                    runOnUi(new Runnable() {
                        @Override public void run() {
                            if (!isAlive()) return;
                            if (ferr != null) { toast(a, ferr); return; }
                            if (furi == null) { toast(a, "无法生成文件链接"); return; }
                            try {
                                Intent i = new Intent(Intent.ACTION_VIEW);
                                i.setDataAndType(furi, mimeOf(e.name));
                                try { i.setClipData(ClipData.newUri(a.getContentResolver(), e.name, furi)); } catch (Throwable ignore) {}
                                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                a.startActivity(Intent.createChooser(i, "用其他应用打开"));
                            } catch (Throwable t) {
                                toast(a, "没有可打开此文件的应用，可改用分享/导出：" + t);
                            }
                        }
                    });
                }
            }, "silong-open-ext").start();
        }

        // ---------------------------------------------------------- 文件操作弹窗
        void showFileActions(final FsEntry e) {
            if (e == null) return;
            final Dialog d = new Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(18), dp(16), dp(18), dp(12));
            box.setBackground(UiGlass.roundedDrawable(a, 18f, true));

            TextView title = new TextView(a);
            title.setText(e.name);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(UiGlass.textPrimary());
            title.setMaxLines(2);
            title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            box.addView(title);

            TextView info = new TextView(a);
            info.setText(formatSize(e.size) + (e.mtime > 0 ? " · " + formatTime(e.mtime) : "") + "\n" + e.path + "\n分享会打开系统分享面板，可选 QQ、微信等；保存会写入公共 Download/应用扫描导出。");
            info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            info.setTextColor(UiGlass.textSecondary());
            info.setPadding(0, dp(6), 0, dp(10));
            info.setTextIsSelectable(true);
            box.addView(info);

            LinearLayout row0 = new LinearLayout(a);
            row0.setOrientation(LinearLayout.HORIZONTAL);
            TextView open = buildButton(a, "打开查看", true, new Runnable() {
                @Override public void run() { d.dismiss(); viewEntry(e); }
            });
            row0.addView(open, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView openExt = buildButton(a, "用其他应用打开", false, new Runnable() {
                @Override public void run() { d.dismiss(); openEntryExternal(e); }
            });
            LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            olp.leftMargin = dp(8);
            row0.addView(openExt, olp);
            box.addView(row0);

            LinearLayout row1 = new LinearLayout(a);
            row1.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams r1lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            r1lp.topMargin = dp(8);
            TextView share = buildButton(a, "分享", false, new Runnable() {
                @Override public void run() { d.dismiss(); shareEntry(e); }
            });
            row1.addView(share, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView exp = buildButton(a, "保存到公共下载", false, new Runnable() {
                @Override public void run() { d.dismiss(); exportEntry(e); }
            });
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            elp.leftMargin = dp(8);
            row1.addView(exp, elp);
            box.addView(row1, r1lp);

            LinearLayout row2 = new LinearLayout(a);
            row2.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams r2lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            r2lp.topMargin = dp(8);
            TextView copy = buildButton(a, "复制路径", false, new Runnable() {
                @Override public void run() {
                    try {
                        ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("path", e.path));
                        toast(a, "已复制文件路径");
                    } catch (Throwable t) { toast(a, "复制失败"); }
                    d.dismiss();
                }
            });
            row2.addView(copy, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView cancel = buildButton(a, "取消", false, new Runnable() {
                @Override public void run() { d.dismiss(); }
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            clp.leftMargin = dp(8);
            row2.addView(cancel, clp);
            box.addView(row2, r2lp);

            d.setContentView(box);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(0));
                WindowManager.LayoutParams lp = w.getAttributes();
                int sw = a.getResources().getDisplayMetrics().widthPixels;
                lp.width = Math.min((int) (sw * 0.9f), dp(420));
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                lp.gravity = Gravity.CENTER;
                lp.dimAmount = 0.5f;
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                w.setAttributes(lp);
            }
            d.show();
            try { UiGlass.applyWindowBlur(d); } catch (Throwable ignore) {}
        }

        void shareEntry(final FsEntry e) {
            toast(a, "正在准备分享…");
            new Thread(new Runnable() {
                @Override public void run() {
                    Uri uri = null;
                    String err = null;
                    try {
                        File direct = new File(e.path);
                        if (!e.rootShell && direct.isFile() && direct.canRead()) {
                            uri = fileProviderUri(a, direct);
                        }
                        if (uri == null) {
                            File dir = new File(a.getCacheDir(), "appscan_share");
                            if (!dir.exists()) dir.mkdirs();
                            File tmp = uniqueFile(dir, safeName(e.name));
                            if (copyEntryToFile(e, tmp)) {
                                uri = fileProviderUri(a, tmp);
                                if (uri == null) err = "生成分享链接失败";
                            } else {
                                err = "读取失败：没有权限访问该文件（可尝试开启所有文件访问权限或 Root）";
                            }
                        }
                    } catch (Throwable t) {
                        err = "分享准备失败：" + t;
                    }
                    final Uri furi = uri;
                    final String ferr = err;
                    runOnUi(new Runnable() {
                        @Override public void run() {
                            if (!isAlive()) return;
                            if (ferr != null) { toast(a, ferr); return; }
                            if (furi == null) { toast(a, "分享失败：无法生成文件链接"); return; }
                            try {
                                Intent i = new Intent(Intent.ACTION_SEND);
                                i.setType(mimeOf(e.name));
                                i.putExtra(Intent.EXTRA_STREAM, furi);
                                try { i.setClipData(ClipData.newUri(a.getContentResolver(), e.name, furi)); } catch (Throwable ignore) {}
                                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                a.startActivity(Intent.createChooser(i, "分享文件"));
                            } catch (Throwable t) {
                                toast(a, "无法打开系统分享：" + t);
                            }
                        }
                    });
                }
            }, "silong-app-share").start();
        }

        void exportEntry(final FsEntry e) {
            final String appLabel = currentApp != null ? currentApp.label : "应用";
            toast(a, "正在导出到公共下载目录…");
            new Thread(new Runnable() {
                @Override public void run() {
                    final ExportResult res = exportToPublic(a, e, appLabel);
                    runOnUi(new Runnable() {
                        @Override public void run() {
                            if (res.ok) toast(a, "已导出并刷新到文件管理：" + res.displayPath);
                            else toast(a, "导出失败：" + (res.error == null ? "未知错误" : res.error));
                        }
                    });
                }
            }, "silong-app-export").start();
        }
    }

    // ------------------------------------------------------------------ 应用列表适配器
    private static final class AppAdapter extends BaseAdapter {
        private final Session s;
        private final List<AppItem> all = new ArrayList<AppItem>();
        private final List<AppItem> shown = new ArrayList<AppItem>();
        private final Collator collator = Collator.getInstance(Locale.CHINA);
        AppAdapter(Session s) { this.s = s; }

        void setItems(List<AppItem> items, String query) {
            all.clear();
            if (items != null) all.addAll(items);
            filter(query);
        }

        void filter(String query) {
            shown.clear();
            String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
            for (AppItem it : all) {
                if (q.length() == 0 || (it.label != null && it.label.toLowerCase(Locale.ROOT).contains(q))
                        || (it.pkg != null && it.pkg.toLowerCase(Locale.ROOT).contains(q))) {
                    shown.add(it);
                }
            }
            notifyDataSetChanged();
        }

        @Override public int getCount() { return shown.size(); }
        @Override public AppItem getItem(int pos) { return pos >= 0 && pos < shown.size() ? shown.get(pos) : null; }
        @Override public long getItemId(int pos) { return pos; }

        @Override public View getView(int pos, View convertView, ViewGroup parent) {
            Holder h;
            if (convertView == null) {
                Activity a = s.a;
                LinearLayout ll = new LinearLayout(a);
                ll.setOrientation(LinearLayout.HORIZONTAL);
                ll.setGravity(Gravity.CENTER_VERTICAL);
                ll.setPadding(dp(4), dp(8), dp(4), dp(8));
                ll.setBackground(rowRippleBg());
                ImageView iv = new ImageView(a);
                ll.addView(iv, new LinearLayout.LayoutParams(dp(40), dp(40)));
                LinearLayout col = new LinearLayout(a);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setPadding(dp(11), 0, 0, 0);
                TextView name = new TextView(a);
                name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
                name.setTypeface(Typeface.DEFAULT_BOLD);
                name.setTextColor(UiGlass.textPrimary());
                name.setSingleLine(true);
                name.setEllipsize(TextUtils.TruncateAt.END);
                col.addView(name);
                TextView pkg = new TextView(a);
                pkg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                pkg.setTextColor(UiGlass.textSecondary());
                pkg.setSingleLine(true);
                pkg.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                col.addView(pkg);
                ll.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                convertView = ll;
                h = new Holder(iv, name, pkg);
                convertView.setTag(h);
            } else {
                h = (Holder) convertView.getTag();
            }
            AppItem it = shown.get(pos);
            h.icon.setImageDrawable(it.icon);
            h.name.setText(it.label);
            h.pkg.setText(it.system ? it.pkg + " · 系统应用" : it.pkg);
            return convertView;
        }

        static final class Holder {
            final ImageView icon; final TextView name, pkg;
            Holder(ImageView i, TextView n, TextView p) { icon = i; name = n; pkg = p; }
        }
    }

    // ------------------------------------------------------------------ 详情列表适配器
    private static final class DetailAdapter extends BaseAdapter {
        private final Session s;
        private final List<Row> rows = new ArrayList<Row>();
        DetailAdapter(Session s) { this.s = s; }
        void setRows(List<Row> list) {
            rows.clear();
            if (list != null) rows.addAll(list);
            notifyDataSetChanged();
        }
        @Override public int getCount() { return rows.size(); }
        @Override public Row getItem(int pos) { return pos >= 0 && pos < rows.size() ? rows.get(pos) : null; }
        @Override public long getItemId(int pos) { return pos; }
        @Override public boolean areAllItemsEnabled() { return false; }
        @Override public boolean isEnabled(int pos) {
            Row r = getItem(pos);
            return r != null && (r.type == 2 || r.type == 3 || r.type == 4 || r.type == 5 || r.type == 7);
        }

        @Override public View getView(int pos, View convertView, ViewGroup parent) {
            Activity a = s.a;
            Row r = rows.get(pos);
            LinearLayout ll = new LinearLayout(a);
            ll.setOrientation(LinearLayout.VERTICAL);
            if (r.type == 1) {
                ll.setPadding(dp(2), dp(10), dp(2), dp(3));
                TextView tv = new TextView(a);
                tv.setText(r.title);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                tv.setTypeface(Typeface.DEFAULT_BOLD);
                tv.setTextColor(UiGlass.textPrimary());
                ll.addView(tv);
                return ll;
            }
            if (r.type == 6) {
                ll.setPadding(dp(6), dp(8), dp(6), dp(8));
                TextView tv = new TextView(a);
                tv.setText(r.title);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                tv.setTextColor(UiGlass.textSecondary());
                tv.setLineSpacing(dp(2), 1f);
                ll.addView(tv);
                return ll;
            }
            // 可点击行
            ll.setPadding(dp(8), dp(7), dp(8), dp(7));
            ll.setBackground(rowRippleBg());
            TextView title = new TextView(a);
            title.setText(r.title);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(UiGlass.textPrimary());
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            if (r.type == 5) title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            ll.addView(title);
            if (r.subtitle != null && r.subtitle.length() > 0) {
                TextView sub = new TextView(a);
                sub.setText(r.subtitle);
                sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                sub.setTextColor(UiGlass.textSecondary());
                sub.setMaxLines(r.type == 2 ? 3 : 2);
                sub.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                sub.setPadding(0, dp(2), 0, 0);
                ll.addView(sub);
            }
            return ll;
        }
    }

    // ------------------------------------------------------------------ 扫描应用
    private static List<AppItem> scanInstalledApps(Activity a) {
        List<AppItem> out = new ArrayList<AppItem>();
        try {
            PackageManager pm = a.getPackageManager();
            List<ApplicationInfo> list = pm.getInstalledApplications(0);
            if (list == null) return out;
            for (ApplicationInfo ai : list) {
                if (ai == null || ai.packageName == null) continue;
                AppItem it = new AppItem();
                it.pkg = ai.packageName;
                it.info = ai;
                try {
                    CharSequence cs = ai.loadLabel(pm);
                    it.label = cs == null ? ai.packageName : cs.toString().trim();
                } catch (Throwable t) { it.label = ai.packageName; }
                if (it.label.length() == 0) it.label = ai.packageName;
                try { it.icon = ai.loadIcon(pm); } catch (Throwable t) { it.icon = null; }
                it.system = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                out.add(it);
            }
            final Collator col = Collator.getInstance(Locale.CHINA);
            Collections.sort(out, new Comparator<AppItem>() {
                @Override public int compare(AppItem x, AppItem y) {
                    int c = col.compare(x.label, y.label);
                    if (c != 0) return c;
                    return x.pkg.compareToIgnoreCase(y.pkg);
                }
            });
        } catch (Throwable ignore) {}
        return out;
    }

    // ------------------------------------------------------------------ 目录与下载收集
    private static List<RootInfo> buildRoots(Activity a, AppItem app) {
        List<RootInfo> rs = new ArrayList<RootInfo>();
        if (app == null) return rs;
        String pkg = app.pkg;
        Set<String> seen = new HashSet<String>();
        String dataDir = (app.info != null && app.info.dataDir != null) ? app.info.dataDir : ("/data/data/" + pkg);
        addRoot(rs, seen, "内部私有目录（data）", dataDir, false);
        File ext = Environment.getExternalStorageDirectory();
        addRoot(rs, seen, "外部私有目录（Android/data）", new File(ext, "Android/data/" + pkg).getAbsolutePath(), false);
        addRoot(rs, seen, "外部媒体目录（Android/media）", new File(ext, "Android/media/" + pkg).getAbsolutePath(), false);
        addRoot(rs, seen, "OBB 目录（Android/obb）", new File(ext, "Android/obb/" + pkg).getAbsolutePath(), false);
        if (app.info != null && app.info.sourceDir != null) {
            File par = new File(app.info.sourceDir).getParentFile();
            if (par != null) addRoot(rs, seen, "安装包所在目录", par.getAbsolutePath(), false);
        }
        if (app.info != null && app.info.nativeLibraryDir != null) {
            addRoot(rs, seen, "Native 库目录（lib）", app.info.nativeLibraryDir, false);
        }
        try {
            List<File> appDlDirs = findAppDownloadDirs(ext, app);
            for (File d : appDlDirs) {
                if (d != null && d.isDirectory()) addRoot(rs, seen, "应用下载目录（" + d.getName() + "）", d.getAbsolutePath(), false);
            }
        } catch (Throwable ignore) {}
        try {
            File dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            addRoot(rs, seen, "公共下载目录 Download（所有应用）", dl.getAbsolutePath(), true);
        } catch (Throwable ignore) {}
        return rs;
    }

    private static void addRoot(List<RootInfo> rs, Set<String> seen, String label, String path, boolean pub) {
        if (path == null || path.length() == 0) return;
        String norm = path;
        try { norm = new File(path).getCanonicalPath(); } catch (Throwable ignore) {}
        if (!seen.add(norm)) return;
        rs.add(new RootInfo(label, path, pub));
    }

    private static String probeRoot(Activity a, RootInfo r) {
        File f = new File(r.path);
        if (f.isDirectory()) {
            File[] ch = null;
            try { ch = f.listFiles(); } catch (Throwable ignore) {}
            if (ch != null) return "可读取 · " + ch.length + " 项";
        }
        if (sRootConfirmed) {
            ListResult lr = listDirRootOnly(r.path);
            if (lr.ok) return "可读取（Root）· " + lr.entries.size() + " 项";
        }
        boolean permOk = hasStorageAccess(a);
        if (!permOk && isExternalPath(r.path)) return "等待存储权限（点上方提示开启）";
        if (rootAvailable()) return "无权限或未创建（点击尝试 Root 读取）";
        return "无权限或未创建（点击尝试）";
    }

    private static ListResult listDir(Activity a, String path) {
        ListResult res = new ListResult();
        try {
            File dir = new File(path);
            File[] fs = null;
            try { fs = dir.listFiles(); } catch (Throwable ignore) {}
            if (fs != null) {
                res.ok = true;
                for (File f : fs) {
                    if (f == null) continue;
                    String name = f.getName();
                    if (name == null || name.equals(".") || name.equals("..")) continue;
                    res.entries.add(new FsEntry(name, f.getAbsolutePath(), f.isDirectory(), f.isDirectory() ? 0 : f.length(), f.lastModified(), false));
                }
                sortEntries(res.entries);
                return res;
            }
        } catch (Throwable ignore) {}
        // 直接读取失败：如果设备上有 su，尝试 Root 读取（首次会弹 Root 授权）
        ListResult rootRes = listDirRootOnly(path);
        if (rootRes.ok) {
            sRootConfirmed = true;
            return rootRes;
        }
        return res;
    }

    /** 仅尝试 Root 列目录，不直接读 File。 */
    private static ListResult listDirRootOnly(String path) {
        ListResult res = new ListResult();
        if (!rootAvailable()) return res;
        String out = execRoot("cd " + shq(path) + " 2>/dev/null && for f in * .[!.]* ..?*; do [ -e \"$f\" ] || continue; if [ -d \"$f\" ]; then printf 'D\\t0\\t%s\\n' \"$f\"; else sz=$(stat -c %s \"$f\" 2>/dev/null); printf 'F\\t%s\\t%s\\n' \"${sz:-0}\" \"$f\"; fi; done");
        if (out == null) return res;
        res.ok = true;
        res.rootUsed = true;
        String[] lines = out.split("\n");
        for (String line : lines) {
            if (line == null || line.length() < 3) continue;
            char type = line.charAt(0);
            if (type != 'D' && type != 'F') continue;
            if (line.length() < 2 || line.charAt(1) != '\t') continue;
            String[] parts = line.split("\t", 3);
            if (parts.length < 3) continue;
            String name = parts[2];
            if (name == null || name.length() == 0 || name.equals(".") || name.equals("..")) continue;
            boolean dir = parts[0].equals("D");
            long size = 0;
            try { size = Long.parseLong(parts[1]); } catch (Throwable ignore) {}
            String full = path.endsWith("/") ? path + name : path + "/" + name;
            res.entries.add(new FsEntry(name, full, dir, dir ? 0 : size, 0, true));
        }
        sortEntries(res.entries);
        return res;
    }

    private static ListResult listDirScan(String path) {
        ListResult res = new ListResult();
        try {
            File dir = new File(path);
            File[] fs = null;
            try { fs = dir.listFiles(); } catch (Throwable ignore) {}
            if (fs != null) {
                res.ok = true;
                for (File f : fs) {
                    if (f == null) continue;
                    String name = f.getName();
                    if (name == null || name.equals(".") || name.equals("..")) continue;
                    res.entries.add(new FsEntry(name, f.getAbsolutePath(), f.isDirectory(), f.isDirectory() ? 0 : f.length(), f.lastModified(), false));
                }
                return res;
            }
        } catch (Throwable ignore) {}
        if (sRootConfirmed) return listDirRootOnly(path);
        return res;
    }

    private static void sortEntries(List<FsEntry> list) {
        final Collator col = Collator.getInstance(Locale.CHINA);
        Collections.sort(list, new Comparator<FsEntry>() {
            @Override public int compare(FsEntry x, FsEntry y) {
                if (x.dir != y.dir) return x.dir ? -1 : 1;
                int c = col.compare(x.name, y.name);
                if (c != 0) return c;
                return x.name.compareToIgnoreCase(y.name);
            }
        });
    }

    private static List<FsEntry> collectDownloads(Activity a, AppItem app, List<RootInfo> roots, int token) {
        final long deadline = System.currentTimeMillis() + SCAN_DEADLINE_MS;
        final int[] budget = new int[]{0};
        final LinkedHashMap<String, FsEntry> map = new LinkedHashMap<String, FsEntry>();
        // 先扫公共 Download 与该应用专属下载文件夹（图片/视频/文档等），避免先扫应用私有目录把时间用光
        collectAppPublicDownloads(a, app, map, budget, deadline, token);
        // MediaStore：按 owner_package_name 找出该应用在公共存储里的文件
        queryMediaStore(a, app != null ? app.pkg : "", map);
        for (RootInfo r : roots) {
            if (r.publicDir) continue;
            if (System.currentTimeMillis() > deadline || budget[0] > MAX_SCAN_FILES) break;
            if (app != null && app.info != null && app.info.sourceDir != null && r.path.equals(new File(app.info.sourceDir).getParent())) {
                // 安装包目录只顺手捞一个 apk，不做深扫
                File sd = new File(app.info.sourceDir);
                if (sd.isFile()) putDownload(map, new FsEntry(sd.getName(), sd.getAbsolutePath(), false, sd.length(), sd.lastModified(), false), app.label, app.pkg);
                continue;
            }
            scanRecursive(r.path, 0, map, budget, deadline, token, app);
        }
        List<FsEntry> out = new ArrayList<FsEntry>(map.values());
        Collections.sort(out, new Comparator<FsEntry>() {
            @Override public int compare(FsEntry x, FsEntry y) {
                if (x.mtime != y.mtime) return x.mtime > y.mtime ? -1 : 1;
                return x.name.compareToIgnoreCase(y.name);
            }
        });
        return out;
    }

    private static void scanRecursive(String dirPath, int depth, LinkedHashMap<String, FsEntry> map, int[] budget, long deadline, int token, AppItem app) {
        if (depth > MAX_SCAN_DEPTH || budget[0] > MAX_SCAN_FILES || System.currentTimeMillis() > deadline || token != currentTokenSafe()) return;
        ListResult lr = listDirScan(dirPath);
        if (!lr.ok) return;
        for (FsEntry e : lr.entries) {
            if (budget[0] > MAX_SCAN_FILES || System.currentTimeMillis() > deadline) return;
            if (e.dir) {
                // 跳过明显不是下载的巨型目录，避免卡扫描
                String ln = e.name.toLowerCase(Locale.ROOT);
                if (ln.equals("lib") || ln.equals("oat") || ln.equals("app_webview") || ln.equals("code_cache") || ln.equals("databases") || ln.equals("shared_prefs")) continue;
                scanRecursive(e.path, depth + 1, map, budget, deadline, token, app);
            } else {
                budget[0]++;
                if (isDownloadCandidate(e)) putDownload(map, e, app != null ? app.label : "", app != null ? app.pkg : "");
            }
        }
    }

    private static int currentTokenSafe() {
        try {
            Session s = sActive != null ? sActive.get() : null;
            return s != null ? s.detailScanToken : -1;
        } catch (Throwable t) { return -1; }
    }

    private static void putDownload(LinkedHashMap<String, FsEntry> map, FsEntry e, String appLabel, String pkg) {
        if (e == null || e.path == null) return;
        if (map.containsKey(e.path)) return;
        if (e.owner == null || e.owner.length() == 0) e.owner = appLabel == null ? "" : appLabel;
        map.put(e.path, e);
    }

    // ------------------------------------------------------------------ 应用专属下载目录识别
    private static List<String> appMatchTokens(AppItem app) {
        List<String> out = new ArrayList<String>();
        if (app == null) return out;
        String label = app.label == null ? "" : app.label.toLowerCase(Locale.ROOT).trim();
        String pkg = app.pkg == null ? "" : app.pkg.toLowerCase(Locale.ROOT).trim();
        addToken(out, label);
        String simplified = label.replace("浏览器", "").replace("下载器", "").replace("下载", "")
                .replace("客户端", "").replace("手机版", "").replace("极速版", "").replace("国际版", "")
                .replace("hd", "").replace("pro", "").replace("app", "").trim();
        addToken(out, simplified);
        if (label.endsWith("浏览器") && label.length() > 3) addToken(out, label.substring(0, label.length() - 3).trim());
        String[] segs = pkg.split("[.]");
        for (String seg : segs) {
            if (seg.length() >= 3 && !seg.equals("com") && !seg.equals("org") && !seg.equals("net") && !seg.equals("cn")
                    && !seg.equals("android") && !seg.equals("mobile") && !seg.equals("app") && !seg.equals("apps")
                    && !seg.equals("client") && !seg.equals("phone") && !seg.equals("system") && !seg.equals("inc")
                    && !seg.equals("tencent") && !seg.equals("baidu")) {
                addToken(out, seg);
            }
        }
        // 常见浏览器/下载器品牌别名
        if (pkg.contains("baidu") || label.contains("百度")) { addToken(out, "baidu"); addToken(out, "百度"); }
        if (pkg.contains("tencent") || pkg.contains("mtt") || label.contains("qq")) { addToken(out, "qq"); addToken(out, "tencent"); addToken(out, "腾讯"); }
        if (pkg.contains("ucmobile") || pkg.contains("uc.") || pkg.contains("ucbrowser") || label.startsWith("uc")) { addToken(out, "uc"); addToken(out, "ucmobile"); }
        if (pkg.contains("quark") || label.contains("夸克")) { addToken(out, "quark"); addToken(out, "夸克"); }
        if (pkg.contains("chrome") || label.contains("chrome")) { addToken(out, "chrome"); }
        if (pkg.contains("firefox") || label.contains("firefox")) { addToken(out, "firefox"); }
        if (pkg.contains("opera") || label.contains("opera")) { addToken(out, "opera"); }
        if (pkg.contains("alook")) addToken(out, "alook");
        if (pkg.contains("via")) addToken(out, "via");
        if (pkg.contains("sogou") || label.contains("搜狗")) { addToken(out, "sogou"); addToken(out, "搜狗"); }
        if (pkg.contains("360") || label.contains("360")) { addToken(out, "360"); }
        if (pkg.contains("miui.browser") || pkg.contains("xiaomi")) { addToken(out, "miui"); addToken(out, "xiaomi"); }
        if (pkg.contains("huawei") || label.contains("华为")) { addToken(out, "huawei"); addToken(out, "华为"); }
        if (pkg.contains("edge") || label.contains("edge")) { addToken(out, "edge"); }
        if (pkg.contains("thunder") || pkg.contains("xunlei") || label.contains("迅雷")) { addToken(out, "thunder"); addToken(out, "xunlei"); addToken(out, "迅雷"); }
        if (pkg.contains("download") || label.contains("下载")) addToken(out, "download");
        return out;
    }

    private static void addToken(List<String> out, String t) {
        if (t == null) return;
        t = t.trim().toLowerCase(Locale.ROOT);
        if (t.length() < 2) return;
        if (t.equals("浏览器") || t.equals("下载") || t.equals("客户端") || t.equals("手机")) return;
        if (!out.contains(t)) out.add(t);
    }

    private static boolean isBrowserLikeApp(AppItem app) {
        if (app == null) return false;
        String label = app.label == null ? "" : app.label.toLowerCase(Locale.ROOT);
        String pkg = app.pkg == null ? "" : app.pkg.toLowerCase(Locale.ROOT);
        String all = label + " " + pkg;
        return all.contains("浏览器") || all.contains("browser") || all.contains("quark") || all.contains("夸克")
                || all.contains("download") || all.contains("下载") || all.contains("thunder") || all.contains("迅雷")
                || all.contains("ucmobile") || all.contains("ucbrowser") || all.contains("mtt")
                || all.contains("chrome") || all.contains("firefox") || all.contains("opera") || all.contains("alook")
                || all.contains("baidu.searchbox") || all.contains("via");
    }

    private static boolean folderMatchesApp(String folderName, List<String> tokens) {
        if (folderName == null) return false;
        String f = folderName.toLowerCase(Locale.ROOT);
        if (f.length() == 0) return false;
        for (String t : tokens) {
            if (t == null || t.length() < 2) continue;
            if (f.equals(t)) return true;
            if (t.length() >= 3 && f.contains(t)) return true;
            if (t.length() <= 3 && (f.startsWith(t) || f.endsWith(t) || f.contains("_" + t) || f.contains("-" + t))) return true;
        }
        return false;
    }

    private static List<File> findAppDownloadDirs(File extStorage, AppItem app) {
        List<File> out = new ArrayList<File>();
        if (app == null) return out;
        List<String> tokens = appMatchTokens(app);
        if (tokens.isEmpty()) return out;
        File pub = new File(extStorage, Environment.DIRECTORY_DOWNLOADS);
        File[] pubKids = null;
        try { pubKids = pub.listFiles(); } catch (Throwable ignore) {}
        if (pubKids != null) {
            for (File f : pubKids) {
                if (f != null && f.isDirectory() && folderMatchesApp(f.getName(), tokens)) {
                    if (!out.contains(f)) out.add(f);
                }
            }
        }
        File[] extKids = null;
        try { extKids = extStorage.listFiles(); } catch (Throwable ignore) {}
        if (extKids != null) {
            for (File f : extKids) {
                if (f == null || !f.isDirectory()) continue;
                String n = f.getName();
                if (n.equalsIgnoreCase(Environment.DIRECTORY_DOWNLOADS) || n.equalsIgnoreCase("Android")) continue;
                if (folderMatchesApp(n, tokens)) {
                    // 外部根目录只接受像下载/浏览器目录的，避免把整个应用数据根加进来
                    String ln = n.toLowerCase(Locale.ROOT);
                    if (ln.contains("download") || ln.contains("browser") || ln.contains("浏览器") || ln.contains("baidu")
                            || ln.contains("quark") || ln.contains("qq") || ln.contains("uc") || ln.contains("thunder")
                            || ln.contains("xunlei") || ln.contains("夸克") || ln.contains("迅雷")) {
                        if (!out.contains(f)) out.add(f);
                    }
                }
            }
        }
        return out;
    }

    private static void collectAppPublicDownloads(Activity a, AppItem app, LinkedHashMap<String, FsEntry> map, int[] budget, long deadline, int token) {
        if (app == null) return;
        File ext = Environment.getExternalStorageDirectory();
        File pub = new File(ext, Environment.DIRECTORY_DOWNLOADS);
        try {
            List<File> appDirs = findAppDownloadDirs(ext, app);
            for (File d : appDirs) {
                if (System.currentTimeMillis() > deadline || budget[0] > MAX_SCAN_FILES) break;
                scanPublicDir(d, 0, 4, map, budget, deadline, token, app.label + " 下载");
            }
        } catch (Throwable ignore) {}
        if (isBrowserLikeApp(app) && pub.isDirectory()) {
            scanPublicDir(pub, 0, 3, map, budget, deadline, token, "公共 Download");
        }
    }

    private static void scanPublicDir(File dir, int depth, int maxDepth, LinkedHashMap<String, FsEntry> map, int[] budget, long deadline, int token, String owner) {
        if (dir == null || !dir.isDirectory()) return;
        if (depth > maxDepth || budget[0] > MAX_SCAN_FILES || System.currentTimeMillis() > deadline || token != currentTokenSafe()) return;
        File[] fs = null;
        try { fs = dir.listFiles(); } catch (Throwable ignore) {}
        if (fs == null) return;
        List<File> kids = new ArrayList<File>();
        for (File f : fs) if (f != null) kids.add(f);
        Collections.sort(kids, new Comparator<File>() {
            @Override public int compare(File x, File y) {
                long a = x.isDirectory() ? x.lastModified() : x.lastModified();
                long b = y.isDirectory() ? y.lastModified() : y.lastModified();
                if (a != b) return a > b ? -1 : 1;
                return x.getName().compareToIgnoreCase(y.getName());
            }
        });
        for (File f : kids) {
            if (budget[0] > MAX_SCAN_FILES || System.currentTimeMillis() > deadline) return;
            String name = f.getName();
            if (name == null || name.startsWith(".")) continue;
            if (f.isDirectory()) {
                scanPublicDir(f, depth + 1, maxDepth, map, budget, deadline, token, owner);
            } else {
                budget[0]++;
                String path = f.getAbsolutePath();
                if (map.containsKey(path)) continue;
                FsEntry e = new FsEntry(name, path, false, f.length(), f.lastModified(), false);
                e.owner = owner == null ? "" : owner;
                map.put(path, e);
            }
        }
    }

    private static boolean isDownloadCandidate(FsEntry e) {
        String path = e.path == null ? "" : e.path.toLowerCase(Locale.ROOT);
        String name = e.name == null ? "" : e.name.toLowerCase(Locale.ROOT);
        boolean inDownload = path.contains("/download") || path.contains("/downloads") || path.contains("下载");
        if (inDownload) return true;
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) return false;
        String ext = name.substring(dot + 1);
        switch (ext) {
            case "apk": case "zip": case "rar": case "7z": case "tar": case "gz": case "xz":
            case "pdf": case "epub": case "mobi": case "doc": case "docx": case "xls": case "xlsx":
            case "ppt": case "pptx": case "txt": case "mp4": case "mkv": case "avi": case "mov":
            case "webm": case "flv": case "ts": case "m4v": case "3gp": case "wmv": case "rmvb":
            case "mp3": case "flac": case "wav": case "m4a": case "aac": case "ogg": case "opus": case "amr":
            case "ttf": case "otf": case "iso":
            case "jpg": case "jpeg": case "png": case "gif": case "webp": case "bmp": case "heic": case "heif": case "avif":
                return true;
            default:
                return false;
        }
    }

    private static void queryMediaStore(Activity a, String pkg, LinkedHashMap<String, FsEntry> map) {
        if (pkg == null || pkg.length() == 0 || Build.VERSION.SDK_INT < 29) return;
        Cursor cur = null;
        try {
            ContentResolver cr = a.getContentResolver();
            Uri uri = MediaStore.Files.getContentUri("external");
            String[] proj = new String[]{"_data", "_display_name", "_size", "date_modified", "owner_package_name", "relative_path"};
            cur = cr.query(uri, proj, "owner_package_name=?", new String[]{pkg}, null);
            if (cur == null) return;
            int idxData = cur.getColumnIndex("_data");
            int idxName = cur.getColumnIndex("_display_name");
            int idxSize = cur.getColumnIndex("_size");
            int idxDate = cur.getColumnIndex("date_modified");
            int idxRel = cur.getColumnIndex("relative_path");
            int guard = 0;
            while (cur.moveToNext() && guard < 500) {
                guard++;
                String data = idxData >= 0 ? cur.getString(idxData) : null;
                String name = idxName >= 0 ? cur.getString(idxName) : null;
                String rel = idxRel >= 0 ? cur.getString(idxRel) : null;
                long size = idxSize >= 0 ? cur.getLong(idxSize) : 0;
                long mtime = idxDate >= 0 ? cur.getLong(idxDate) * 1000L : 0;
                if ((data == null || data.length() == 0) && rel != null && name != null) {
                    try {
                        data = new File(Environment.getExternalStorageDirectory(), rel + name).getAbsolutePath();
                    } catch (Throwable ignore) {}
                }
                if (data == null || data.length() == 0) continue;
                if (name == null || name.length() == 0) name = new File(data).getName();
                if (map.containsKey(data)) continue;
                FsEntry e = new FsEntry(name, data, false, size, mtime, false);
                e.media = true;
                map.put(data, e);
            }
        } catch (Throwable ignore) {
        } finally {
            try { if (cur != null) cur.close(); } catch (Throwable ignore) {}
        }
    }

    // ------------------------------------------------------------------ 下载专区扫描
    private static boolean isImageName(String lower) {
        return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                || lower.endsWith(".webp") || lower.endsWith(".gif") || lower.endsWith(".bmp");
    }

    private static boolean isTextName(String lower) {
        if (lower.equals("readme") || lower.equals("license") || lower.equals("notice")) return true;
        String[] exts = new String[]{".txt", ".json", ".xml", ".html", ".htm", ".css", ".js", ".mjs", ".ts",
                ".md", ".log", ".ini", ".conf", ".cfg", ".yml", ".yaml", ".properties", ".csv", ".smali",
                ".java", ".kt", ".sh", ".py", ".php", ".sql", ".srt", ".ass", ".vtt", ".svg", ".nfo"};
        for (String x : exts) if (lower.endsWith(x)) return true;
        return false;
    }

    private static String decodeText(byte[] data) {
        if (data == null) return null;
        try {
            int off = 0;
            if (data.length >= 3 && (data[0] & 0xFF) == 0xEF && (data[1] & 0xFF) == 0xBB && (data[2] & 0xFF) == 0xBF) off = 3;
            String s = new String(data, off, data.length - off, "UTF-8");
            int bad = 0;
            for (int i = 0; i < s.length(); i++) if (s.charAt(i) == '\uFFFD') bad++;
            if (bad > 4) {
                try { return new String(data, off, data.length - off, "GB18030"); } catch (Throwable ignore) {}
            }
            return s;
        } catch (Throwable t) {
            return new String(data);
        }
    }

    private static byte[] readEntryLimited(FsEntry e, int max) {
        if (e == null) return null;
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        if (!e.rootShell) {
            FileInputStream fis = null;
            try {
                File f = new File(e.path);
                if (f.isFile() && f.canRead()) {
                    fis = new FileInputStream(f);
                    byte[] buf = new byte[64 * 1024];
                    int n;
                    while (bos.size() < max && (n = fis.read(buf, 0, Math.min(buf.length, max - bos.size()))) > 0) bos.write(buf, 0, n);
                    return bos.toByteArray();
                }
            } catch (Throwable ignore) {
            } finally {
                try { if (fis != null) fis.close(); } catch (Throwable ignore) {}
            }
        }
        if (!rootAvailable()) return null;
        Process p = null;
        try {
            p = new ProcessBuilder(sRootBinary, "-c", "cat -- " + shq(e.path)).start();
            InputStream in = p.getInputStream();
            final InputStream err = p.getErrorStream();
            Thread te = new Thread(new Runnable() { @Override public void run() { try { byte[] b = new byte[1024]; while (err.read(b) > 0) {} } catch (Throwable ignore) {} finally { try { err.close(); } catch (Throwable ignore) {} } } });
            te.setDaemon(true); te.start();
            byte[] buf = new byte[64 * 1024];
            int n;
            while (bos.size() < max && (n = in.read(buf, 0, Math.min(buf.length, max - bos.size()))) > 0) bos.write(buf, 0, n);
            try { in.close(); } catch (Throwable ignore) {}
            try { p.destroyForcibly(); } catch (Throwable ignore) {}
            sRootConfirmed = true;
            return bos.toByteArray();
        } catch (Throwable t) {
            if (p != null) try { p.destroyForcibly(); } catch (Throwable ignore) {}
            return null;
        }
    }

    private static List<FsEntry> collectHubDownloads(Activity a, int token) {
        final long deadline = System.currentTimeMillis() + 6800L;
        final int[] budget = new int[]{0};
        final LinkedHashMap<String, FsEntry> map = new LinkedHashMap<String, FsEntry>();
        PackageManager pm = a.getPackageManager();
        List<ApplicationInfo> ais = null;
        Map<String, String> labels = new HashMap<String, String>();
        try {
            ais = pm.getInstalledApplications(0);
            if (ais != null) for (ApplicationInfo ai : ais) {
                String lb = ai.packageName;
                try { CharSequence cs = ai.loadLabel(pm); if (cs != null) lb = cs.toString(); } catch (Throwable ignore) {}
                labels.put(ai.packageName, lb);
            }
        } catch (Throwable ignore) {}
        queryAllDownloadsMediaStore(a, labels, map);
        File ext = Environment.getExternalStorageDirectory();
        String[] pubNames = new String[]{"Download", "Downloads", "Documents", "Movies", "Pictures", "Music", "DCIM"};
        for (String n : pubNames) {
            if (System.currentTimeMillis() > deadline || budget[0] > 3000) break;
            File d = new File(ext, n);
            if (d.isDirectory()) scanHubDir(d, 0, n.toLowerCase(Locale.ROOT).startsWith("download") ? 3 : 2, map, budget, deadline, n.startsWith("Download") || n.startsWith("Downloads"), "");
        }
        // 本应用目录与外部应用目录
        try { scanHubDir(a.getFilesDir(), 0, 4, map, budget, deadline, false, "本应用"); } catch (Throwable ignore) {}
        try { File ef = a.getExternalFilesDir(null); if (ef != null) scanHubDir(ef, 0, 4, map, budget, deadline, false, "本应用"); } catch (Throwable ignore) {}
        if (ais != null) {
            for (ApplicationInfo ai : ais) {
                if (System.currentTimeMillis() > deadline || budget[0] > 3000) break;
                String pkg = ai.packageName;
                File ad = new File(ext, "Android/data/" + pkg);
                if (ad.isDirectory()) scanHubDir(ad, 0, 4, map, budget, deadline, false, labels.get(pkg));
                File am = new File(ext, "Android/media/" + pkg);
                if (am.isDirectory()) scanHubDir(am, 0, 3, map, budget, deadline, false, labels.get(pkg));
            }
        }
        List<FsEntry> out = new ArrayList<FsEntry>(map.values());
        Collections.sort(out, new Comparator<FsEntry>() {
            @Override public int compare(FsEntry x, FsEntry y) {
                if (x.mtime != y.mtime) return x.mtime > y.mtime ? -1 : 1;
                return x.name.compareToIgnoreCase(y.name);
            }
        });
        if (out.size() > 400) out = new ArrayList<FsEntry>(out.subList(0, 400));
        return out;
    }

    private static void queryAllDownloadsMediaStore(Activity a, Map<String, String> labels, LinkedHashMap<String, FsEntry> map) {
        if (Build.VERSION.SDK_INT < 29) return;
        Cursor cur = null;
        try {
            ContentResolver cr = a.getContentResolver();
            Uri uri = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
            String[] proj = new String[]{"_data", "_display_name", "_size", "date_modified", "owner_package_name", "relative_path"};
            cur = cr.query(uri, proj, null, null, "date_modified DESC");
            if (cur == null) return;
            int idxData = cur.getColumnIndex("_data");
            int idxName = cur.getColumnIndex("_display_name");
            int idxSize = cur.getColumnIndex("_size");
            int idxDate = cur.getColumnIndex("date_modified");
            int idxOwner = cur.getColumnIndex("owner_package_name");
            int idxRel = cur.getColumnIndex("relative_path");
            int guard = 0;
            while (cur.moveToNext() && guard < 900) {
                guard++;
                String data = idxData >= 0 ? cur.getString(idxData) : null;
                String name = idxName >= 0 ? cur.getString(idxName) : null;
                String rel = idxRel >= 0 ? cur.getString(idxRel) : null;
                String owner = idxOwner >= 0 ? cur.getString(idxOwner) : null;
                long size = idxSize >= 0 ? cur.getLong(idxSize) : 0;
                long mtime = idxDate >= 0 ? cur.getLong(idxDate) * 1000L : 0;
                if ((data == null || data.length() == 0) && rel != null && name != null) {
                    try { data = new File(Environment.getExternalStorageDirectory(), rel + name).getAbsolutePath(); } catch (Throwable ignore) {}
                }
                if (data == null || data.length() == 0) continue;
                if (name == null || name.length() == 0) name = new File(data).getName();
                if (map.containsKey(data)) continue;
                FsEntry e = new FsEntry(name, data, false, size, mtime, false);
                e.media = true;
                if (owner != null && owner.length() > 0) e.owner = labels.containsKey(owner) ? labels.get(owner) : owner;
                map.put(data, e);
            }
        } catch (Throwable ignore) {
        } finally {
            try { if (cur != null) cur.close(); } catch (Throwable ignore) {}
        }
    }

    private static void scanHubDir(File dir, int depth, int maxDepth, LinkedHashMap<String, FsEntry> map, int[] budget, long deadline, boolean allFiles, String owner) {
        if (dir == null || depth > maxDepth || budget[0] > 3000 || System.currentTimeMillis() > deadline) return;
        File[] fs = null;
        try { fs = dir.listFiles(); } catch (Throwable ignore) {}
        if (fs == null) return;
        for (File f : fs) {
            if (f == null) continue;
            if (budget[0] > 3000 || System.currentTimeMillis() > deadline) return;
            String name = f.getName();
            if (name == null || name.equals(".") || name.equals("..")) continue;
            if (f.isDirectory()) {
                String ln = name.toLowerCase(Locale.ROOT);
                if (ln.equals("lib") || ln.equals("oat") || ln.equals("code_cache") || ln.equals("databases") || ln.equals("shared_prefs") || ln.equals("app_webview") || ln.equals("cache") || ln.equals("no_backup")) continue;
                scanHubDir(f, depth + 1, maxDepth, map, budget, deadline, allFiles, owner);
            } else {
                budget[0]++;
                String path = f.getAbsolutePath();
                if (map.containsKey(path)) continue;
                FsEntry e = new FsEntry(name, path, false, f.length(), f.lastModified(), false);
                if (!allFiles && !isDownloadCandidate(e)) continue;
                e.owner = owner == null ? "" : owner;
                map.put(path, e);
            }
        }
    }

    // ------------------------------------------------------------------ Root 工具（可选）
    private static synchronized boolean rootAvailable() {
        if (sRootChecked) return sRootBinary != null;
        sRootChecked = true;
        String[] candidates = new String[]{
                "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
                "/debug_ramdisk/su", "/data/adb/magisk/su", "/system/sbin/su"
        };
        for (String c : candidates) {
            try {
                File f = new File(c);
                if (f.exists() && f.canExecute()) { sRootBinary = c; break; }
            } catch (Throwable ignore) {}
        }
        if (sRootBinary == null) {
            // 有些系统 su 不可 canExecute 但实际存在
            for (String c : candidates) {
                try { if (new File(c).exists()) { sRootBinary = c; break; } } catch (Throwable ignore) {}
            }
        }
        return sRootBinary != null;
    }

    private static String shq(String s) {
        if (s == null) return "''";
        return "'" + s.replace("'", "'\\''") + "'";
    }

    /** 执行 su -c 命令；不合并 stderr 到 stdout（避免污染解析）。失败/超时返回 null。 */
    private static String execRoot(String cmd) {
        if (!rootAvailable()) return null;
        Process p = null;
        try {
            p = new ProcessBuilder(sRootBinary, "-c", cmd).redirectErrorStream(false).start();
            final InputStream in = p.getInputStream();
            final InputStream err = p.getErrorStream();
            final ByteArrayOutputStream bos = new ByteArrayOutputStream();
            final ByteArrayOutputStream eos = new ByteArrayOutputStream();
            Thread t1 = new Thread(new Runnable() { @Override public void run() { copyQuiet(in, bos); } });
            Thread t2 = new Thread(new Runnable() { @Override public void run() { copyQuiet(err, eos); } });
            t1.setDaemon(true); t2.setDaemon(true);
            t1.start(); t2.start();
            boolean done;
            if (Build.VERSION.SDK_INT >= 26) done = p.waitFor(6000, TimeUnit.MILLISECONDS);
            else { p.waitFor(); done = true; }
            if (!done) {
                try { p.destroyForcibly(); } catch (Throwable ignore) {}
                try { t1.join(400); t2.join(400); } catch (Throwable ignore) {}
                return null;
            }
            try { t1.join(1200); t2.join(1200); } catch (Throwable ignore) {}
            if (p.exitValue() != 0) return null;
            return new String(bos.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            if (p != null) try { p.destroyForcibly(); } catch (Throwable ignore) {}
            return null;
        }
    }

    private static void copyQuiet(InputStream in, ByteArrayOutputStream bos) {
        try {
            byte[] b = new byte[4096];
            int n;
            while ((n = in.read(b)) > 0) bos.write(b, 0, n);
        } catch (Throwable ignore) {
        } finally { try { in.close(); } catch (Throwable ignore) {} }
    }

    // ------------------------------------------------------------------ 文件读取/分享/导出
    private static boolean copyEntryToFile(FsEntry e, File dst) {
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(dst);
            boolean ok = copyEntryToStream(e, fos);
            try { fos.flush(); } catch (Throwable ignore) {}
            try { fos.close(); } catch (Throwable ignore) {}
            fos = null;
            if (!ok) { try { dst.delete(); } catch (Throwable ignore) {} return false; }
            return true;
        } catch (Throwable t) {
            try { if (fos != null) fos.close(); } catch (Throwable ignore) {}
            try { dst.delete(); } catch (Throwable ignore) {}
            return false;
        }
    }

    private static boolean copyEntryToStream(FsEntry e, OutputStream out) {
        if (e == null) return false;
        // 先直接读
        if (!e.rootShell) {
            FileInputStream fis = null;
            try {
                File f = new File(e.path);
                if (f.isFile()) {
                    fis = new FileInputStream(f);
                    byte[] b = new byte[64 * 1024];
                    int n;
                    while ((n = fis.read(b)) > 0) out.write(b, 0, n);
                    return true;
                }
            } catch (Throwable ignore) {
            } finally {
                try { if (fis != null) fis.close(); } catch (Throwable ignore) {}
            }
        }
        // 回退 Root cat
        if (!rootAvailable()) return false;
        Process p = null;
        try {
            p = new ProcessBuilder(sRootBinary, "-c", "cat -- " + shq(e.path)).start();
            InputStream in = p.getInputStream();
            final InputStream err = p.getErrorStream();
            Thread te = new Thread(new Runnable() { @Override public void run() { try { byte[] b = new byte[1024]; while (err.read(b) > 0) {} } catch (Throwable ignore) {} finally { try { err.close(); } catch (Throwable ignore) {} } } });
            te.setDaemon(true); te.start();
            byte[] b = new byte[64 * 1024];
            int n;
            while ((n = in.read(b)) > 0) out.write(b, 0, n);
            try { in.close(); } catch (Throwable ignore) {}
            int code;
            if (Build.VERSION.SDK_INT >= 26) {
                if (!p.waitFor(15000, TimeUnit.MILLISECONDS)) {
                    try { p.destroyForcibly(); } catch (Throwable ignore) {}
                    return false;
                }
                code = p.exitValue();
            } else {
                p.waitFor();
                code = p.exitValue();
            }
            if (code == 0) { sRootConfirmed = true; return true; }
            return false;
        } catch (Throwable t) {
            if (p != null) try { p.destroyForcibly(); } catch (Throwable ignore) {}
            return false;
        }
    }

    private static Uri fileProviderUri(Context c, File f) {
        try {
            Class<?> fp = Class.forName("androidx.core.content.FileProvider");
            java.lang.reflect.Method m = fp.getMethod("getUriForFile", Context.class, String.class, File.class);
            return (Uri) m.invoke(null, c, c.getPackageName() + ".fileprovider", f);
        } catch (Throwable t) {
            return null;
        }
    }

    private static ExportResult exportToPublic(Activity a, FsEntry e, String appLabel) {
        ExportResult res = new ExportResult();
        String safeApp = safeName(appLabel == null || appLabel.trim().length() == 0 ? "应用" : appLabel.trim());
        String safeFile = safeName(e.name);
        String relDir = Environment.DIRECTORY_DOWNLOADS + "/应用扫描导出/" + safeApp;
        // 1) 先直接写公共 Download 目录（兼容所有版本，写入后通知媒体库扫描）
        try {
            File base = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            File dir = new File(base, "应用扫描导出/" + safeApp);
            if (dir.exists() || dir.mkdirs()) {
                File dst = uniqueFile(dir, safeFile);
                if (copyEntryToFile(e, dst)) {
                    try {
                        String mime = mimeOf(e.name);
                        MediaScannerConnection.scanFile(a, new String[]{dst.getAbsolutePath()}, new String[]{mime}, null);
                    } catch (Throwable ignore) {}
                    res.ok = true;
                    res.displayPath = "Download/应用扫描导出/" + safeApp + "/" + dst.getName();
                    return res;
                }
            }
        } catch (Throwable ignore) {}
        // 2) Android 10+ 通过 MediaStore.Downloads 写入（即使目录写入受限也能进入文件管理器）
        if (Build.VERSION.SDK_INT >= 29) {
            Uri uri = null;
            OutputStream os = null;
            try {
                ContentResolver cr = a.getContentResolver();
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, safeFile);
                cv.put(MediaStore.MediaColumns.MIME_TYPE, mimeOf(e.name));
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH, relDir);
                cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) {
                    res.error = "无法创建公共下载文件（请确认已开启所有文件访问权限）";
                    return res;
                }
                os = cr.openOutputStream(uri);
                if (os == null) throw new Exception("无法打开输出流");
                boolean ok = copyEntryToStream(e, os);
                try { os.flush(); } catch (Throwable ignore) {}
                try { os.close(); } catch (Throwable ignore) {}
                os = null;
                if (!ok) {
                    try { cr.delete(uri, null, null); } catch (Throwable ignore) {}
                    res.error = "读取源文件失败（可能无权限访问该目录）";
                    return res;
                }
                ContentValues done = new ContentValues();
                done.put(MediaStore.MediaColumns.IS_PENDING, 0);
                try { cr.update(uri, done, null, null); } catch (Throwable ignore) {}
                res.ok = true;
                res.displayPath = "Download/应用扫描导出/" + safeApp + "/" + safeFile;
                return res;
            } catch (Throwable t) {
                try { if (os != null) os.close(); } catch (Throwable ignore) {}
                if (uri != null) try { a.getContentResolver().delete(uri, null, null); } catch (Throwable ignore) {}
                res.error = String.valueOf(t.getMessage() == null ? t : t.getMessage());
                return res;
            }
        }
        if (res.error == null) res.error = "无法写入公共下载目录（请检查存储权限）";
        return res;
    }

    // ------------------------------------------------------------------ 通用工具
    private static boolean hasStorageAccess(Activity a) {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                return Environment.isExternalStorageManager();
            }
            if (Build.VERSION.SDK_INT >= 23) {
                return a.checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean isExternalPath(String path) {
        if (path == null) return false;
        return path.startsWith("/storage/") || path.startsWith("/sdcard") || path.startsWith("/mnt/");
    }

    private static String parentPath(String path, String rootPath) {
        if (path == null) return null;
        String normPath = path.endsWith("/") && path.length() > 1 ? path.substring(0, path.length() - 1) : path;
        String normRoot = rootPath == null ? null : (rootPath.endsWith("/") && rootPath.length() > 1 ? rootPath.substring(0, rootPath.length() - 1) : rootPath);
        if (normRoot != null && normPath.equals(normRoot)) return null;
        String p = new File(normPath).getParent();
        if (p == null) return null;
        if (normRoot != null && !p.startsWith(normRoot)) return null;
        if (normRoot != null && p.equals(normRoot)) return normRoot;
        if (p.length() < 2) return null;
        return p;
    }

    private static Row header(String title) {
        Row r = new Row();
        r.type = 1;
        r.title = title;
        return r;
    }

    private static Row note(String text) {
        Row r = new Row();
        r.type = 6;
        r.title = text;
        return r;
    }

    private static Row fileRow(FsEntry e, boolean downloadMode) {
        Row r = new Row();
        r.type = e.dir ? 3 : 4;
        r.entry = e;
        r.title = e.name;
        StringBuilder sb = new StringBuilder();
        if (e.dir) {
            sb.append("文件夹");
        } else {
            sb.append(formatSize(e.size));
            if (e.mtime > 0) sb.append(" · ").append(formatTime(e.mtime));
        }
        if (downloadMode) {
            String parent = new File(e.path).getParent();
            if (parent == null) parent = e.path;
            sb.append("\n");
            if (e.owner != null && e.owner.length() > 0) sb.append("来自：").append(e.owner).append(" · ");
            sb.append(parent);
            if (e.media) sb.append(" · 系统下载索引");
        }
        r.subtitle = sb.toString();
        return r;
    }

    private static String formatSize(long b) {
        if (b <= 0) return "0 B";
        double v = b;
        String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
        int i = 0;
        while (v >= 1024d && i < units.length - 1) { v /= 1024d; i++; }
        if (i == 0) return ((long) v) + " B";
        return String.format(Locale.US, "%.1f %s", v, units[i]);
    }

    private static String formatTime(long ms) {
        try {
            if (ms <= 0) return "";
            return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date(ms));
        } catch (Throwable t) { return ""; }
    }

    private static String mimeOf(String name) {
        try {
            String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
            int d = n.lastIndexOf('.');
            if (d >= 0 && d < n.length() - 1) {
                String ext = n.substring(d + 1);
                String m = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
                if (m != null && m.length() > 0) return m;
            }
        } catch (Throwable ignore) {}
        return "*/*";
    }

    private static String safeName(String name) {
        if (name == null) return "file";
        String s = name.replace('/', '_').replace('\\', '_').replace(':', '_').replace('*', '_')
                .replace('?', '_').replace('"', '_').replace('<', '_').replace('>', '_').replace('|', '_').trim();
        if (s.length() == 0) s = "file";
        if (s.equals(".") || s.equals("..")) s = "file";
        return s;
    }

    private static File uniqueFile(File dir, String name) {
        File f = new File(dir, name);
        if (!f.exists()) return f;
        String base = name;
        String ext = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0 && dot < name.length() - 1) { base = name.substring(0, dot); ext = name.substring(dot); }
        for (int i = 1; i < 10000; i++) {
            File n = new File(dir, base + " (" + i + ")" + ext);
            if (!n.exists()) return n;
        }
        return new File(dir, base + "_" + System.currentTimeMillis() + ext);
    }

    private static void toast(final Activity a, final String msg) {
        if (a == null || msg == null) return;
        try {
            a.runOnUiThread(new Runnable() {
                @Override public void run() {
                    try { Toast.makeText(a, msg, Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {}
                }
            });
        } catch (Throwable ignore) {}
    }

    private static int dp(Context c, float v) {
        return Math.max(1, Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics())));
    }

    private static int dp(float v) {
        return Math.max(1, Math.round(v * android.content.res.Resources.getSystem().getDisplayMetrics().density));
    }

    private static Drawable scanBoxBg() {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(13));
        g.setColor(UiGlass.isLightBase() ? 0x1F000000 : 0x1FFFFFFF);
        g.setStroke(dp(1), UiGlass.cardStrokeColor());
        return g;
    }

    private static Drawable rowRippleBg() {
        int ripple = UiGlass.isLightBase() ? 0x1F000000 : 0x26FFFFFF;
        return new RippleDrawable(ColorStateList.valueOf(ripple), null, null);
    }

    private static TextView buildButton(Activity a, String text, boolean bold, final Runnable action) {
        TextView tv = new TextView(a);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        tv.setTextColor(UiGlass.textPrimary());
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setPadding(dp(a, 10), dp(a, 10), dp(a, 10), dp(a, 10));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(a, 12));
        g.setColor(UiGlass.isLightBase() ? 0x1F000000 : 0x1FFFFFFF);
        g.setStroke(dp(a, 1), UiGlass.cardStrokeColor());
        tv.setBackground(g);
        tv.setClickable(true);
        tv.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { action.run(); } });
        return tv;
    }
}
