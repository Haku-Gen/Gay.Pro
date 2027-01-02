package silong.hot;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.MediaController;
import android.widget.VideoView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.android.apksig.ApkSigner;
import com.android.tools.smali.baksmali.Baksmali;
import com.android.tools.smali.baksmali.BaksmaliOptions;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.smali.Smali;
import com.android.tools.smali.smali.SmaliOptions;
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.reandroid.arsc.chunk.xml.AndroidManifestBlock;
import com.reandroid.arsc.chunk.xml.ResXmlElement;
import org.apache.commons.collections4.Predicate;
import silong.gay.HotRuntime;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * 11.3.16h APK 工坊：无需私有目录权限即可浏览安装包内全部文件；
 * 支持反编译 DEX 为 smali、浏览/编辑工程文本文件、修改版本号/包名/权限、
 * 重新汇编 smali、重打包 APK 并用内置测试证书签名。
 * 依赖开源库（随热更 dex 打包）：smali/baksmali (BSD-3)、ARSCLib/APKEditor (Apache-2.0)、apksig (Apache-2.0)。
 */
public final class ApkWorkbench {
    private static final String SIGN_STORE_REL = "silong-sign.p12";
    private static final String SIGN_PASS = "silong123";
    private static final String SIGN_ALIAS = "silong";

    public static void open(Activity a, String label, String pkg, String sourceDir) {
        if (a == null || pkg == null) return;
        try { new Session(a, label == null ? pkg : label, pkg, sourceDir).show(); }
        catch (Throwable t) { toast(a, "APK 工坊打开失败：" + t); }
    }

    private static final class Item {
        String name;
        String relPath;
        boolean dir;
        long size;
        Item(String name, String relPath, boolean dir, long size) {
            this.name = name; this.relPath = relPath; this.dir = dir; this.size = size;
        }
    }

    private static final class ManifestCfg {
        String versionName = "";
        int versionCode = -1;
        String packageName = "";
        int minSdk = -1;
        int targetSdk = -1;
        boolean permissionsEdited = false;
        List<String> permissions = new ArrayList<String>();
    }

    private static final class Session {
        final Activity a;
        final String label;
        final String pkg;
        final String sourceDir;
        Dialog dlg;
        LinearLayout root;
        File workDir;
        File baseApk;
        File projectDir;
        File markerFile;
        File configFile;
        boolean prepared = false;
        boolean preparing = false;
        boolean busy = false;
        String logText = "";
        String apkInfoText = "";
        TextView statusView;
        TextView infoView;
        TextView logView;
        int screen = 0; // 0 主界面，1 APK 包内容，2 工程文件
        String browseRel = "";
        List<Item> items = new ArrayList<Item>();
        ItemAdapter adapter;
        TextView pathView;
        TextView screenStatus;

        Session(Activity a, String label, String pkg, String sourceDir) {
            this.a = a; this.label = label; this.pkg = pkg; this.sourceDir = sourceDir;
        }

        void show() {
            File base = a.getExternalFilesDir(null);
            if (base == null) base = a.getFilesDir();
            workDir = new File(base, "silong_apk_tools/" + safeName(pkg));
            try { workDir.mkdirs(); } catch (Throwable ignore) {}
            baseApk = new File(workDir, "base.apk");
            projectDir = new File(workDir, "project");
            markerFile = new File(projectDir, ".decompile_marker");
            configFile = new File(workDir, "manifest_edit.json");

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
                lp.height = Math.min((int) (sh * 0.88f), dp(800));
                lp.gravity = Gravity.CENTER;
                lp.dimAmount = 0.55f;
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                w.setAttributes(lp);
            }
            dlg.setOnKeyListener(new DialogInterface.OnKeyListener() {
                @Override public boolean onKey(DialogInterface d, int keyCode, KeyEvent event) {
                    if (keyCode == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_UP) {
                        if (screen == 0) dlg.dismiss();
                        else if (screen == 1 || screen == 2) {
                            if (browseRel != null && browseRel.length() > 0) {
                                browseRel = parentRel(browseRel);
                                if (screen == 1) loadZipItems(); else loadProjectItems();
                            } else showMainScreen();
                        }
                        return true;
                    }
                    return false;
                }
            });
            dlg.show();
            try { UiGlass.applyWindowBlur(dlg); } catch (Throwable ignore) {}
            showMainScreen();
            ensureBaseApkAsync();
        }

        boolean hasDecompiled() {
            return projectDir != null && projectDir.isDirectory() && markerFile != null && markerFile.isFile();
        }

        boolean isAlive() {
            return a != null && !a.isFinishing() && dlg != null && dlg.isShowing();
        }

        void runOnUi(Runnable r) { try { a.runOnUiThread(r); } catch (Throwable ignore) {} }

        void bgLog(final String line) {
            runOnUi(new Runnable() { @Override public void run() { appendLog(line); } });
        }

        void appendLog(String line) {
            if (line == null) return;
            logText = logText + (logText.length() == 0 ? "" : "\n") + line;
            if (logText.length() > 12000) logText = logText.substring(logText.length() - 10000);
            if (logView != null) logView.setText(logText);
        }

        void setStatus(String s) {
            if (statusView != null) statusView.setText(s);
        }

        // ---------------------------------------------------------- 主界面
        void showMainScreen() {
            screen = 0;
            browseRel = "";
            root.removeAllViews();
            LinearLayout head = new LinearLayout(a);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);
            TextView title = new TextView(a);
            title.setText(label + " · APK 工坊");
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(UiGlass.textPrimary());
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView close = new TextView(a);
            close.setText("×");
            close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
            close.setTextColor(UiGlass.textPrimary());
            close.setPadding(dp(10), dp(2), dp(4), dp(2));
            close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } });
            head.addView(close);
            root.addView(head);

            TextView sub = new TextView(a);
            sub.setText(pkg + "\n查看安装包内所有文件（图片/视频/音频直接预览），反编译并编辑 smali/资源，勾选增删权限，AI 逆向助手改游戏参数，重新打包并签名。");
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            sub.setTextColor(UiGlass.textSecondary());
            sub.setPadding(dp(2), dp(6), dp(2), dp(8));
            root.addView(sub);

            infoView = new TextView(a);
            infoView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            infoView.setTextColor(UiGlass.textPrimary());
            infoView.setPadding(dp(10), dp(8), dp(10), dp(8));
            infoView.setBackground(boxBg());
            infoView.setText(apkInfoText.length() > 0 ? apkInfoText : "正在读取安装包信息…");
            root.addView(infoView);

            statusView = new TextView(a);
            statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            statusView.setTextColor(UiGlass.textSecondary());
            statusView.setPadding(dp(2), dp(8), dp(2), dp(4));
            statusView.setText(hasDecompiled() ? "工程已解包，可编辑后重新打包。" : "可直接查看 APK 包内文件；点「反编译 APK」后可编辑 smali 与重新打包。");
            root.addView(statusView);

            addAction("查看 APK 包内文件", new Runnable() {
                @Override public void run() {
                    if (!prepared) { toast(a, "安装包还未准备好，请稍候"); ensureBaseApkAsync(); return; }
                    showZipScreen();
                }
            });
            addAction("反编译 APK（解包 + smali）", new Runnable() {
                @Override public void run() { doDecompile(); }
            });
            addAction("浏览 / 编辑工程文件", new Runnable() {
                @Override public void run() {
                    if (!hasDecompiled()) { toast(a, "请先点「反编译 APK」解包工程"); return; }
                    browseRel = "";
                    showProjectScreen();
                }
            });
            addAction("编辑版本号 / 包名 / 权限", new Runnable() {
                @Override public void run() {
                    if (!prepared) { toast(a, "安装包还未准备好，请稍候"); ensureBaseApkAsync(); return; }
                    openManifestEditDialog();
                }
            });
            addAction("AI 逆向助手（REA 内置技能）", new Runnable() {
                @Override public void run() {
                    if (!prepared) { toast(a, "安装包还未准备好，请稍候"); ensureBaseApkAsync(); return; }
                    ApkAiAssistant.open(a, label, pkg, baseApk, workDir, projectDir,
                        new Runnable() { @Override public void run() {
                            if (isAlive() && screen == 0) { apkInfoText = buildApkInfo(); updateMainInfo(); }
                        } },
                        new Runnable() { @Override public void run() { doDecompile(); } },
                        new Runnable() { @Override public void run() { if (isAlive()) showMainScreen(); doRepack(); } });
                }
            });
            addAction("打包并签名 APK", new Runnable() {
                @Override public void run() { doRepack(); }
            });

            ScrollView sv = new ScrollView(a);
            logView = new TextView(a);
            logView.setText(logText);
            logView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            logView.setTypeface(Typeface.MONOSPACE);
            logView.setTextColor(UiGlass.textSecondary());
            logView.setPadding(dp(8), dp(8), dp(8), dp(8));
            logView.setBackground(boxBg());
            logView.setTextIsSelectable(true);
            sv.addView(logView);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            lp.topMargin = dp(8);
            root.addView(sv, lp);
        }

        void addAction(String text, final Runnable action) {
            TextView tv = new TextView(a);
            tv.setText(text);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setTextColor(UiGlass.textPrimary());
            tv.setPadding(dp(12), dp(10), dp(12), dp(10));
            tv.setBackground(boxBg());
            tv.setClickable(true);
            tv.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { action.run(); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(7);
            root.addView(tv, lp);
        }

        void updateMainInfo() {
            if (infoView != null) infoView.setText(apkInfoText);
        }

        // ---------------------------------------------------------- 准备 base.apk
        void ensureBaseApkAsync() {
            if (prepared || preparing) return;
            preparing = true;
            new Thread(new Runnable() {
                @Override public void run() {
                    String err = prepareBaseApkSync();
                    final String ferr = err;
                    runOnUi(new Runnable() {
                        @Override public void run() {
                            preparing = false;
                            if (!isAlive()) return;
                            if (ferr != null) {
                                appendLog("准备安装包失败：" + ferr);
                                if (infoView != null) infoView.setText("读取安装包失败：" + ferr);
                                toast(a, "读取安装包失败：" + ferr);
                            } else {
                                prepared = true;
                                updateMainInfo();
                                appendLog("安装包已准备：" + baseApk.getAbsolutePath());
                            }
                        }
                    });
                }
            }, "silong-apk-prepare").start();
        }

        /** 返回 null 表示成功，否则错误信息。 */
        String prepareBaseApkSync() {
            try {
                if (baseApk.isFile() && baseApk.length() > 0) {
                    if (apkInfoText.length() == 0) apkInfoText = buildApkInfo();
                    prepared = true;
                    return null;
                }
                String src = sourceDir;
                if (src == null || src.length() == 0) {
                    try {
                        ApplicationInfo ai = a.getPackageManager().getApplicationInfo(pkg, 0);
                        src = ai.sourceDir;
                    } catch (Throwable ignore) {}
                }
                if (src == null || src.length() == 0) return "找不到安装包路径";
                File s = new File(src);
                boolean ok = false;
                if (s.isFile() && s.canRead()) ok = copyFile(s, baseApk);
                if (!ok) ok = copyFileWithRoot(src, baseApk);
                if (!ok) { try { baseApk.delete(); } catch (Throwable ignore) {} return "无权读取安装包（" + src + "）"; }
                apkInfoText = buildApkInfo();
                prepared = true;
                return null;
            } catch (Throwable t) {
                return String.valueOf(t);
            }
        }

        String buildApkInfo() {
            StringBuilder sb = new StringBuilder();
            long size = baseApk.length();
            sb.append("安装包：").append(baseApk.getName()).append(" · ").append(formatSize(size));
            try {
                ZipFile zf = new ZipFile(baseApk);
                ZipEntry me = zf.getEntry("AndroidManifest.xml");
                if (me != null) {
                    InputStream in = zf.getInputStream(me);
                    AndroidManifestBlock m = AndroidManifestBlock.load(in);
                    in.close();
                    sb.append("\n包名：").append(m.getPackageName());
                    sb.append(" · 版本：").append(m.getVersionName()).append(" (").append(m.getVersionCode()).append(")");
                    int n = 0;
                    try { List raw = m.getUsesPermissions(); if (raw != null) n = raw.size(); } catch (Throwable ignore) {}
                    sb.append("\n权限：").append(n).append(" 项");
                    if (configFile.isFile()) sb.append(" · 已保存版本/权限修改");
                    if (hasDecompiled()) {
                        int smaliCount = countFiles(new File(projectDir, "smali"), ".smali");
                        sb.append("\n已解包：").append(smaliCount).append(" 个 smali 类");
                    }
                }
                zf.close();
            } catch (Throwable t) {
                sb.append("\n读取 Manifest 失败：").append(t);
            }
            return sb.toString();
        }

        // ---------------------------------------------------------- 查看 APK 包内容
        void showZipScreen() {
            screen = 1;
            browseRel = "";
            buildBrowserScreen("APK 包内容", false);
            loadZipItems();
        }

        void showProjectScreen() {
            screen = 2;
            browseRel = "";
            buildBrowserScreen("工程文件", true);
            loadProjectItems();
        }

        void buildBrowserScreen(String titleText, boolean project) {
            root.removeAllViews();
            LinearLayout head = new LinearLayout(a);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);
            TextView back = new TextView(a);
            back.setText("‹");
            back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f);
            back.setTextColor(UiGlass.textPrimary());
            back.setPadding(dp(4), 0, dp(8), dp(4));
            back.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (browseRel != null && browseRel.length() > 0) {
                        browseRel = parentRel(browseRel);
                        if (screen == 1) loadZipItems(); else loadProjectItems();
                    } else showMainScreen();
                }
            });
            head.addView(back);
            TextView title = new TextView(a);
            title.setText(titleText);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(UiGlass.textPrimary());
            head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView close = new TextView(a);
            close.setText("×");
            close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
            close.setTextColor(UiGlass.textPrimary());
            close.setPadding(dp(10), dp(2), dp(4), dp(2));
            close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } });
            head.addView(close);
            root.addView(head);

            pathView = new TextView(a);
            pathView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            pathView.setTextColor(UiGlass.textSecondary());
            pathView.setPadding(dp(2), dp(5), dp(2), dp(3));
            pathView.setSingleLine(true);
            pathView.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            root.addView(pathView);

            screenStatus = new TextView(a);
            screenStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            screenStatus.setTextColor(UiGlass.textSecondary());
            screenStatus.setPadding(dp(2), 0, dp(2), dp(4));
            root.addView(screenStatus);

            ListView lv = new ListView(a);
            lv.setDivider(null);
            lv.setDividerHeight(0);
            lv.setSelector(new ColorDrawable(Color.TRANSPARENT));
            lv.setBackgroundColor(Color.TRANSPARENT);
            lv.setCacheColorHint(Color.TRANSPARENT);
            lv.setPadding(0, 0, 0, dp(6));
            adapter = new ItemAdapter();
            lv.setAdapter(adapter);
            lv.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
                @Override public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                    if (position < 0 || position >= items.size()) return;
                    Item it = items.get(position);
                    if (it.dir) {
                        browseRel = it.relPath;
                        if (screen == 1) loadZipItems(); else loadProjectItems();
                    } else if (screen == 1) {
                        previewZipEntry(it.relPath, it.name);
                    } else {
                        File f = new File(projectDir, it.relPath);
                        if (it.name.equals("AndroidManifest.xml")) { previewLocalFile(f, it.name); }
                        else if (isTextFile(f)) openEditorDialog(f, it.relPath);
                        else previewLocalFile(f, it.name);
                    }
                }
            });
            root.addView(lv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        }

        void loadZipItems() {
            if (pathView != null) pathView.setText("/" + (browseRel == null ? "" : browseRel));
            items = new ArrayList<Item>();
            try {
                ZipFile zf = new ZipFile(baseApk);
                Enumeration<? extends ZipEntry> en = zf.entries();
                Map<String, Item> map = new HashMap<String, Item>();
                String prefix = (browseRel == null || browseRel.length() == 0) ? "" : (browseRel.endsWith("/") ? browseRel : browseRel + "/");
                while (en.hasMoreElements()) {
                    ZipEntry e = en.nextElement();
                    String name = e.getName();
                    if (name == null || !name.startsWith(prefix)) continue;
                    String rest = name.substring(prefix.length());
                    if (rest.length() == 0) continue;
                    int slash = rest.indexOf('/');
                    if (slash >= 0) {
                        String d = rest.substring(0, slash);
                        if (d.length() == 0) continue;
                        String rel = prefix + d;
                        if (!map.containsKey(rel)) map.put(rel, new Item(d, rel, true, 0));
                    } else if (!e.isDirectory()) {
                        String rel = prefix + rest;
                        if (!map.containsKey(rel)) map.put(rel, new Item(rest, rel, false, e.getSize() < 0 ? 0 : e.getSize()));
                    }
                }
                items = new ArrayList<Item>(map.values());
                sortItems(items);
                zf.close();
                if (screenStatus != null) screenStatus.setText("共 " + items.size() + " 项 · 图片/视频/音频直接预览，文本可预览或编辑，Manifest 可查看解码信息");
            } catch (Throwable t) {
                if (screenStatus != null) screenStatus.setText("读取 APK 失败：" + t);
            }
            if (adapter != null) adapter.notifyDataSetChanged();
        }

        void loadProjectItems() {
            if (pathView != null) pathView.setText("/" + (browseRel == null ? "" : browseRel));
            items = new ArrayList<Item>();
            File dir = (browseRel == null || browseRel.length() == 0) ? projectDir : new File(projectDir, browseRel);
            File[] fs = null;
            try { fs = dir.listFiles(); } catch (Throwable ignore) {}
            if (fs != null) {
                for (File f : fs) {
                    if (f == null) continue;
                    String name = f.getName();
                    if (name.equals(".decompile_marker")) continue;
                    String rel = (browseRel == null || browseRel.length() == 0) ? name : (browseRel + "/" + name);
                    items.add(new Item(name, rel, f.isDirectory(), f.isDirectory() ? 0 : f.length()));
                }
            }
            sortItems(items);
            if (screenStatus != null) screenStatus.setText("共 " + items.size() + " 项 · 文本/smali 点击直接编辑；图片/视频/音频点击直接预览；保存后重新打包生效");
            if (adapter != null) adapter.notifyDataSetChanged();
        }

        void sortItems(List<Item> list) {
            Collections.sort(list, new Comparator<Item>() {
                @Override public int compare(Item x, Item y) {
                    if (x.dir != y.dir) return x.dir ? -1 : 1;
                    return x.name.compareToIgnoreCase(y.name);
                }
            });
        }

        // ---------------------------------------------------------- 文件预览/编辑
        void previewZipEntry(String rel, String name) {
            ZipFile zf = null;
            try {
                zf = new ZipFile(baseApk);
                ZipEntry e = zf.getEntry(rel);
                if (e == null) { zf.close(); return; }
                String lower = name.toLowerCase(Locale.ROOT);
                if (rel.equals("AndroidManifest.xml")) {
                    byte[] data = readZipEntryLimited(zf, e, 700 * 1024);
                    zf.close(); zf = null;
                    showManifestPreview(data);
                    return;
                }
                if (isImageName(lower) || isVideoName(lower) || isAudioName(lower)) {
                    File cache = new File(workDir, "preview/" + safeName(rel.replace('/', '_')));
                    extractZipEntry(zf, e, cache);
                    zf.close(); zf = null;
                    previewLocalFile(cache, name);
                    return;
                }
                byte[] data = readZipEntryLimited(zf, e, 700 * 1024);
                zf.close(); zf = null;
                if (isTextName(lower) || (rel.startsWith("assets/") && looksText(data))) {
                    String txt = decodeText(data);
                    if (e.getSize() > data.length) txt += "\n\n…（仅显示前 " + formatSize(data.length) + "）";
                    final String frel = rel;
                    showTextDialogAction(name, rel, txt, "编辑此文件", new Runnable() { @Override public void run() { editZipEntry(frel); } });
                } else if (looksText(data) && data.length <= 200 * 1024) {
                    showTextDialogAction(name, rel, decodeText(data), "编辑此文件", new Runnable() { @Override public void run() { editZipEntry(rel); } });
                } else {
                    showTextDialog(name + "（二进制预览）", rel, "大小：" + formatSize(e.getSize() < 0 ? data.length : e.getSize()) + "\n\n" + hexPreview(data, 512) + "\n\n（只读：这是二进制文件；图片/视频/音频会自动预览。）");
                }
            } catch (Throwable t) {
                try { if (zf != null) zf.close(); } catch (Throwable ignore) {}
                toast(a, "预览失败：" + t);
            }
        }

        void editZipEntry(String rel) {
            ZipFile zf = null;
            try {
                if (!projectDir.exists()) projectDir.mkdirs();
                if (!markerFile.isFile()) {
                    FileOutputStream mf = new FileOutputStream(markerFile, false);
                    mf.write(String.valueOf(System.currentTimeMillis() - 60000L).getBytes("UTF-8"));
                    mf.close();
                    markerFile.setLastModified(System.currentTimeMillis() - 60000L);
                }
                zf = new ZipFile(baseApk);
                ZipEntry e = zf.getEntry(rel);
                if (e == null) { zf.close(); return; }
                File dst = new File(projectDir, rel);
                extractZipEntry(zf, e, dst);
                zf.close(); zf = null;
                dst.setLastModified(System.currentTimeMillis());
                openEditorDialog(dst, rel);
            } catch (Throwable t) {
                try { if (zf != null) zf.close(); } catch (Throwable ignore) {}
                toast(a, "提取编辑失败：" + t);
            }
        }

        void showManifestPreview(byte[] data) {
            String txt = manifestSummary(data);
            showTextDialogAction("AndroidManifest.xml（解码信息）", "AndroidManifest.xml", txt, "编辑版本号 / 包名 / 权限", new Runnable() {
                @Override public void run() { openManifestEditDialog(); }
            });
        }

        void previewLocalFile(File f, String name) {
            try {
                if (f == null || !f.isFile()) return;
                String lower = f.getName().toLowerCase(Locale.ROOT);
                if (isImageName(lower)) { showImageDialog(f, name); return; }
                if (isVideoName(lower)) { showVideoDialog(f, name); return; }
                if (isAudioName(lower)) { showAudioDialog(f, name); return; }
                if (f.getName().equals("AndroidManifest.xml")) {
                    byte[] data = readFileLimited(f, 700 * 1024);
                    showManifestPreview(data == null ? new byte[0] : data);
                    return;
                }
                byte[] headCheck = readFileLimited(f, 2048);
                boolean textLike = isTextFile(f) || (f.length() <= 2 * 1024 * 1024 && headCheck != null && looksText(headCheck));
                if (textLike) {
                    byte[] data = readFileLimited(f, 700 * 1024);
                    if (data != null) {
                        showTextDialogAction(name, relPath(f), decodeText(data), "编辑", new Runnable() { @Override public void run() { openEditorDialog(f, relPath(f)); } });
                        return;
                    }
                }
                byte[] data = readFileLimited(f, 700 * 1024);
                if (data == null) { toast(a, "读取失败"); return; }
                showTextDialog(name + "（二进制预览）", f.getName(), "大小：" + formatSize(f.length()) + "\n\n" + hexPreview(data, 512));
            } catch (Throwable t) { toast(a, "预览失败：" + t); }
        }

        String relPath(File f) {
            try {
                String root = projectDir.getAbsolutePath();
                String p = f.getAbsolutePath();
                if (p.startsWith(root)) {
                    String r = p.substring(root.length());
                    while (r.startsWith("/") || r.startsWith("\\")) r = r.substring(1);
                    if (r.length() > 0) return r;
                }
            } catch (Throwable ignore) {}
            return f.getName();
        }

        void showImageDialog(File f, String label) {
            try {
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
                int w = bounds.outWidth, h = bounds.outHeight;
                if (w <= 0 || h <= 0) {
                    byte[] data = readFileLimited(f, 128 * 1024);
                    showTextDialog(label + "（无法解码为图片）", f.getName(), "大小：" + formatSize(f.length()) + "\n\n" + hexPreview(data == null ? new byte[0] : data, 256));
                    return;
                }
                int sample = 1;
                while ((w / sample > 1800 || h / sample > 1800) && sample < 16) sample *= 2;
                BitmapFactory.Options opt = new BitmapFactory.Options();
                opt.inSampleSize = sample;
                Bitmap bm = BitmapFactory.decodeFile(f.getAbsolutePath(), opt);
                if (bm == null) { toast(a, "图片解码失败"); return; }
                final Dialog d = new Dialog(a);
                d.requestWindowFeature(Window.FEATURE_NO_TITLE);
                LinearLayout box = new LinearLayout(a);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(dp(14), dp(12), dp(14), dp(10));
                box.setBackground(UiGlass.roundedDrawable(a, 20f, true));
                TextView title = new TextView(a);
                title.setText(label);
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
                title.setTypeface(Typeface.DEFAULT_BOLD);
                title.setTextColor(UiGlass.textPrimary());
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                box.addView(title);
                TextView sub = new TextView(a);
                sub.setText(w + " × " + h + " · " + formatSize(f.length()) + " · " + f.getName());
                sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                sub.setTextColor(UiGlass.textSecondary());
                sub.setPadding(0, dp(3), 0, dp(6));
                box.addView(sub);
                ScrollView sv = new ScrollView(a);
                ImageView iv = new ImageView(a);
                iv.setAdjustViewBounds(true);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                iv.setBackgroundColor(0x33000000);
                iv.setImageBitmap(bm);
                sv.addView(iv, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                box.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
                LinearLayout btns = new LinearLayout(a);
                btns.setOrientation(LinearLayout.HORIZONTAL);
                TextView openExt = buildButton(a, "用其他应用打开", false, new Runnable() { @Override public void run() { openFileExternal(f); } });
                btns.addView(openExt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView close = buildButton(a, "关闭", true, new Runnable() { @Override public void run() { d.dismiss(); } });
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                clp.leftMargin = dp(8);
                btns.addView(close, clp);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                blp.topMargin = dp(8);
                box.addView(btns, blp);
                d.setContentView(box);
                sizeDialog(d, 0.94f, 0.86f);
                d.show();
                try { UiGlass.applyWindowBlur(d); } catch (Throwable ignore) {}
            } catch (Throwable t) { toast(a, "图片预览失败：" + t); }
        }

        void showVideoDialog(final File f, String label) {
            try {
                final Dialog d = new Dialog(a);
                d.requestWindowFeature(Window.FEATURE_NO_TITLE);
                LinearLayout box = new LinearLayout(a);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(dp(14), dp(12), dp(14), dp(10));
                box.setBackground(UiGlass.roundedDrawable(a, 20f, true));
                TextView title = new TextView(a);
                title.setText(label);
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
                title.setTypeface(Typeface.DEFAULT_BOLD);
                title.setTextColor(UiGlass.textPrimary());
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                box.addView(title);
                TextView sub = new TextView(a);
                sub.setText("视频 · " + formatSize(f.length()) + " · " + f.getName());
                sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                sub.setTextColor(UiGlass.textSecondary());
                sub.setPadding(0, dp(3), 0, dp(6));
                box.addView(sub);
                final VideoView vv = new VideoView(a);
                vv.setBackgroundColor(Color.BLACK);
                MediaController mc = new MediaController(a);
                mc.setAnchorView(vv);
                vv.setMediaController(mc);
                vv.setVideoPath(f.getAbsolutePath());
                vv.setOnPreparedListener(new android.media.MediaPlayer.OnPreparedListener() {
                    @Override public void onPrepared(MediaPlayer mp) { try { vv.start(); } catch (Throwable ignore) {} }
                });
                vv.setOnErrorListener(new android.media.MediaPlayer.OnErrorListener() {
                    @Override public boolean onError(MediaPlayer mp, int what, int extra) { toast(a, "视频无法播放（格式 " + what + "/" + extra + "）"); return true; }
                });
                LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
                vlp.topMargin = dp(4);
                box.addView(vv, vlp);
                LinearLayout btns = new LinearLayout(a);
                btns.setOrientation(LinearLayout.HORIZONTAL);
                TextView openExt = buildButton(a, "用其他应用打开", false, new Runnable() { @Override public void run() { openFileExternal(f); } });
                btns.addView(openExt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView close = buildButton(a, "关闭", true, new Runnable() { @Override public void run() { d.dismiss(); } });
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                clp.leftMargin = dp(8);
                btns.addView(close, clp);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                blp.topMargin = dp(8);
                box.addView(btns, blp);
                d.setContentView(box);
                d.setOnDismissListener(new DialogInterface.OnDismissListener() { @Override public void onDismiss(DialogInterface di) { try { vv.stopPlayback(); } catch (Throwable ignore) {} } });
                sizeDialog(d, 0.94f, 0.84f);
                d.show();
                try { UiGlass.applyWindowBlur(d); } catch (Throwable ignore) {}
            } catch (Throwable t) { toast(a, "视频打开失败：" + t); }
        }

        void showAudioDialog(final File f, String label) {
            try {
                final Dialog d = new Dialog(a);
                d.requestWindowFeature(Window.FEATURE_NO_TITLE);
                LinearLayout box = new LinearLayout(a);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(dp(16), dp(14), dp(16), dp(12));
                box.setBackground(UiGlass.roundedDrawable(a, 20f, true));
                TextView title = new TextView(a);
                title.setText(label);
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
                title.setTypeface(Typeface.DEFAULT_BOLD);
                title.setTextColor(UiGlass.textPrimary());
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                box.addView(title);
                final TextView sub = new TextView(a);
                sub.setText("音频 · " + formatSize(f.length()) + " · " + f.getName());
                sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                sub.setTextColor(UiGlass.textSecondary());
                sub.setPadding(0, dp(5), 0, dp(8));
                box.addView(sub);
                final MediaPlayer mp = new MediaPlayer();
                final boolean[] prepared = new boolean[]{false};
                final boolean[] playing = new boolean[]{false};
                try { mp.setDataSource(f.getAbsolutePath()); mp.prepare(); prepared[0] = true; } catch (Throwable te) { sub.setText("音频无法解码：" + te); }
                final TextView play = buildButton(a, "播放", true, new Runnable() { @Override public void run() {
                    try {
                        if (!prepared[0]) { toast(a, "音频无法播放"); return; }
                        if (playing[0]) { mp.pause(); playing[0] = false; } else { mp.start(); playing[0] = true; }
                    } catch (Throwable te) { toast(a, "播放失败：" + te); }
                } });
                box.addView(play, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                LinearLayout btns = new LinearLayout(a);
                btns.setOrientation(LinearLayout.HORIZONTAL);
                TextView openExt = buildButton(a, "用其他应用打开", false, new Runnable() { @Override public void run() { openFileExternal(f); } });
                btns.addView(openExt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView close = buildButton(a, "关闭", true, new Runnable() { @Override public void run() { d.dismiss(); } });
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                clp.leftMargin = dp(8);
                btns.addView(close, clp);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                blp.topMargin = dp(8);
                box.addView(btns, blp);
                d.setContentView(box);
                d.setOnDismissListener(new DialogInterface.OnDismissListener() { @Override public void onDismiss(DialogInterface di) { try { mp.release(); } catch (Throwable ignore) {} } });
                sizeDialog(d, 0.92f, 0.46f);
                d.show();
                try { UiGlass.applyWindowBlur(d); } catch (Throwable ignore) {}
            } catch (Throwable t) { toast(a, "音频打开失败：" + t); }
        }

        void openFileExternal(File f) {
            try {
                Uri u = fileProviderUri(a, f);
                if (u == null) { toast(a, "无法生成文件 URI，不能调用外部应用"); return; }
                Intent i = new Intent(Intent.ACTION_VIEW);
                i.setDataAndType(u, guessMime(f.getName()));
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
            } catch (Throwable t) { toast(a, "没有可用的其他应用：" + t); }
        }

        void showTextDialog(String titleText, String subText, String content) {
            showTextDialogAction(titleText, subText, content, null, null);
        }

        void showTextDialogAction(String titleText, String subText, String content, String actionLabel, final Runnable action) {
            final Dialog d = new Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(16), dp(14), dp(16), dp(10));
            box.setBackground(UiGlass.roundedDrawable(a, 20f, true));
            TextView title = new TextView(a);
            title.setText(titleText);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(UiGlass.textPrimary());
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            box.addView(title);
            TextView sub = new TextView(a);
            sub.setText(subText);
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            sub.setTextColor(UiGlass.textSecondary());
            sub.setPadding(0, dp(3), 0, dp(6));
            box.addView(sub);
            ScrollView sv = new ScrollView(a);
            TextView body = new TextView(a);
            body.setText(content);
            body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            body.setTypeface(Typeface.MONOSPACE);
            body.setTextColor(UiGlass.textPrimary());
            body.setTextIsSelectable(true);
            body.setPadding(dp(8), dp(8), dp(8), dp(8));
            body.setBackground(boxBg());
            sv.addView(body);
            box.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            LinearLayout btns = new LinearLayout(a);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            if (actionLabel != null && action != null) {
                TextView act = buildButton(a, actionLabel, true, new Runnable() { @Override public void run() { d.dismiss(); action.run(); } });
                btns.addView(act, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.35f));
            }
            TextView close = buildButton(a, "关闭", true, new Runnable() { @Override public void run() { d.dismiss(); } });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (btns.getChildCount() > 0) clp.leftMargin = dp(8);
            btns.addView(close, clp);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = dp(8);
            box.addView(btns, blp);
            d.setContentView(box);
            sizeDialog(d, 0.94f, 0.84f);
            d.show();
            try { UiGlass.applyWindowBlur(d); } catch (Throwable ignore) {}
        }

        void openEditorDialog(final File f, final String rel) {
            try {
                if (f.length() > 2 * 1024 * 1024) { toast(a, "文件超过 2MB，暂不编辑"); return; }
                byte[] data = readFileLimited(f, 2 * 1024 * 1024);
                if (data == null) { toast(a, "读取失败"); return; }
                final String original = decodeText(data);
                final Dialog d = new Dialog(a);
                d.requestWindowFeature(Window.FEATURE_NO_TITLE);
                LinearLayout box = new LinearLayout(a);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(dp(16), dp(14), dp(16), dp(10));
                box.setBackground(UiGlass.roundedDrawable(a, 20f, true));
                TextView title = new TextView(a);
                title.setText("编辑：" + rel);
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
                title.setTypeface(Typeface.DEFAULT_BOLD);
                title.setTextColor(UiGlass.textPrimary());
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                box.addView(title);
                final EditText edit = new EditText(a);
                edit.setText(original);
                edit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                edit.setTypeface(Typeface.MONOSPACE);
                edit.setTextColor(UiGlass.textPrimary());
                edit.setBackground(boxBg());
                edit.setPadding(dp(8), dp(8), dp(8), dp(8));
                edit.setGravity(Gravity.TOP | Gravity.START);
                edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
                box.addView(edit, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
                LinearLayout btns = new LinearLayout(a);
                btns.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                blp.topMargin = dp(8);
                TextView save = buildButton(a, "保存", true, new Runnable() {
                    @Override public void run() {
                        try {
                            String text = edit.getText().toString();
                            FileOutputStream fos = new FileOutputStream(f, false);
                            fos.write(text.getBytes("UTF-8"));
                            fos.close();
                            logText = logText + "\n已保存：" + rel;
                            toast(a, "已保存：" + rel + "（重新打包时生效）");
                            d.dismiss();
                            if (screen == 2 && isAlive()) loadProjectItems();
                        } catch (Throwable t) { toast(a, "保存失败：" + t); }
                    }
                });
                btns.addView(save, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView cancel = buildButton(a, "取消", false, new Runnable() { @Override public void run() { d.dismiss(); } });
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                clp.leftMargin = dp(8);
                btns.addView(cancel, clp);
                box.addView(btns, blp);
                d.setContentView(box);
                sizeDialog(d, 0.94f, 0.86f);
                d.show();
                try { UiGlass.applyWindowBlur(d); } catch (Throwable ignore) {}
            } catch (Throwable t) { toast(a, "打开编辑器失败：" + t); }
        }

        // ---------------------------------------------------------- 反编译
        void doDecompile() {
            if (busy) { toast(a, "当前正在处理，请稍候"); return; }
            busy = true;
            setStatus("正在反编译：解包 APK 并 baksmali classes*.dex …");
            appendLog("开始反编译 " + pkg);
            new Thread(new Runnable() {
                @Override public void run() {
                    try {
                        if (!prepared) {
                            String err = prepareBaseApkSync();
                            if (err != null) throw new Exception(err);
                        }
                        if (projectDir.exists()) deleteRec(projectDir);
                        projectDir.mkdirs();
                        File tmpDexDir = new File(workDir, ".tmpdex");
                        deleteRec(tmpDexDir);
                        tmpDexDir.mkdirs();
                        ZipFile zf = new ZipFile(baseApk);
                        Enumeration<? extends ZipEntry> en = zf.entries();
                        List<String> dexNames = new ArrayList<String>();
                        int extracted = 0;
                        while (en.hasMoreElements()) {
                            ZipEntry e = en.nextElement();
                            if (e.isDirectory()) continue;
                            String name = e.getName();
                            if (name == null || isSignatureFile(name)) continue;
                            if (isDexName(name)) { dexNames.add(name); continue; }
                            File dst = new File(projectDir, name);
                            extractZipEntry(zf, e, dst);
                            extracted++;
                        }
                        Collections.sort(dexNames);
                        int dexCount = 0;
                        for (String dexName : dexNames) {
                            ZipEntry de = zf.getEntry(dexName);
                            if (de == null) continue;
                            File dexTmp = new File(tmpDexDir, dexName);
                            extractZipEntry(zf, de, dexTmp);
                            String dirName = dexToSmaliDirName(dexName);
                            File smaliDir = new File(projectDir, dirName);
                            smaliDir.mkdirs();
                            bgLog("正在反编译 " + dexName + " → " + dirName + "/ …");
                            boolean ok = baksmaliDex(dexTmp, smaliDir);
                            if (!ok) throw new Exception("baksmali 失败：" + dexName);
                            dexCount++;
                            bgLog("已完成 " + dexName + " → " + dirName);
                        }
                        zf.close();
                        deleteRec(tmpDexDir);
                        long now = System.currentTimeMillis();
                        markerFile.getParentFile().mkdirs();
                        FileOutputStream mf = new FileOutputStream(markerFile, false);
                        mf.write(String.valueOf(now).getBytes("UTF-8"));
                        mf.close();
                        markerFile.setLastModified(now);
                        final int fe = extracted, fd = dexCount;
                        runOnUi(new Runnable() {
                            @Override public void run() {
                                busy = false;
                                if (!isAlive()) return;
                                appendLog("反编译完成：提取 " + fe + " 个文件，" + fd + " 个 dex 已转为 smali。");
                                toast(a, "反编译完成，可点「浏览/编辑工程文件」编辑 smali");
                                if (screen == 0) {
                                    apkInfoText = buildApkInfo();
                                    updateMainInfo();
                                    setStatus("工程已解包，可编辑后重新打包。");
                                }
                            }
                        });
                    } catch (Throwable t) {
                        final String msg = "反编译失败：" + t;
                        runOnUi(new Runnable() {
                            @Override public void run() {
                                busy = false;
                                appendLog(msg);
                                if (statusView != null) statusView.setText(msg);
                                toast(a, msg);
                            }
                        });
                    }
                }
            }, "silong-apk-decompile").start();
        }

        boolean baksmaliDex(File dexFile, File outDir) {
            DexBackedDexFile df = null;
            for (int api : new int[]{35, 34, 33, 30, 28, 26, 24, 21}) {
                try { df = DexFileFactory.loadDexFile(dexFile, Opcodes.forApi(api)); break; } catch (Throwable ignore) {}
            }
            if (df == null) return false;
            BaksmaliOptions opts = new BaksmaliOptions();
            opts.apiLevel = 24;
            try { return Baksmali.disassembleDexFile(df, outDir, 1, opts); } catch (Throwable t) { return false; }
        }

        // ---------------------------------------------------------- 版本号 / 权限编辑
        void openManifestEditDialog() {
            final ManifestCfg cfg;
            try { cfg = loadEffectiveCfg(false); } catch (Throwable t) { toast(a, "读取 Manifest 失败：" + t); return; }
            final Dialog d = new Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(16), dp(14), dp(16), dp(10));
            box.setBackground(UiGlass.roundedDrawable(a, 20f, true));
            TextView title = new TextView(a);
            title.setText("编辑版本号 / 包名 / 权限");
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(UiGlass.textPrimary());
            box.addView(title);
            TextView hint = new TextView(a);
            hint.setText("仅修改 AndroidManifest：打包时自动写入二进制 Manifest 并重新签名。包名修改有风险，建议只改版本号和权限。");
            hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            hint.setTextColor(UiGlass.textSecondary());
            hint.setPadding(0, dp(4), 0, dp(6));
            box.addView(hint);

            ScrollView sv = new ScrollView(a);
            LinearLayout form = new LinearLayout(a);
            form.setOrientation(LinearLayout.VERTICAL);
            final EditText edVerName = labeledInput(form, "版本名（versionName）", cfg.versionName, false);
            final EditText edVerCode = labeledInput(form, "版本号（versionCode，整数）", cfg.versionCode < 0 ? "" : String.valueOf(cfg.versionCode), false);
            edVerCode.setInputType(InputType.TYPE_CLASS_NUMBER);
            final EditText edPkg = labeledInput(form, "包名（package，留空/不改更安全）", cfg.packageName, false);
            final EditText edMin = labeledInput(form, "最低 SDK（minSdk，留空不改）", cfg.minSdk > 0 ? String.valueOf(cfg.minSdk) : "", false);
            edMin.setInputType(InputType.TYPE_CLASS_NUMBER);
            final EditText edTarget = labeledInput(form, "目标 SDK（targetSdk，留空不改）", cfg.targetSdk > 0 ? String.valueOf(cfg.targetSdk) : "", false);
            edTarget.setInputType(InputType.TYPE_CLASS_NUMBER);

            final TextView permCount = new TextView(a);
            permCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            permCount.setTextColor(UiGlass.textPrimary());
            permCount.setPadding(0, dp(10), 0, dp(4));
            form.addView(permCount);

            final java.util.LinkedHashMap<String, Boolean> permState = new java.util.LinkedHashMap<String, Boolean>();
            for (String p : cfg.permissions) if (p != null && p.trim().length() > 0) permState.put(p.trim(), Boolean.TRUE);
            final LinearLayout permList = new LinearLayout(a);
            permList.setOrientation(LinearLayout.VERTICAL);
            final Runnable updateCount = new Runnable() {
                @Override public void run() {
                    int n = 0;
                    for (Boolean b : permState.values()) if (Boolean.TRUE.equals(b)) n++;
                    permCount.setText("应用权限（勾选=添加/保留，取消=删除）· 当前选中 " + n + " 项");
                }
            };

            TextView exLabel = new TextView(a);
            exLabel.setText("① 当前 APK 已申请的权限（点一下即可取消/恢复）");
            exLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            exLabel.setTextColor(UiGlass.textSecondary());
            exLabel.setPadding(0, dp(6), 0, dp(4));
            form.addView(exLabel);
            final List<String> existingPerms = new ArrayList<String>(permState.keySet());
            if (existingPerms.isEmpty()) {
                TextView none = new TextView(a);
                none.setText("当前 APK 没有声明任何权限，可在下面勾选添加。");
                none.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                none.setTextColor(UiGlass.textSecondary());
                none.setPadding(dp(4), dp(4), dp(4), dp(4));
                form.addView(none);
            } else {
                for (String perm : existingPerms) addPermCheck(permList, perm, true, permState, updateCount);
            }

            TextView addLabel = new TextView(a);
            addLabel.setText("② 常用权限（未申请的勾选即添加）");
            addLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            addLabel.setTextColor(UiGlass.textSecondary());
            addLabel.setPadding(0, dp(10), 0, dp(4));
            form.addView(addLabel);
            String[] commonPerms = new String[]{
                    "android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE",
                    "android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE",
                    "android.permission.MANAGE_EXTERNAL_STORAGE", "android.permission.READ_MEDIA_IMAGES",
                    "android.permission.READ_MEDIA_VIDEO", "android.permission.CAMERA",
                    "android.permission.RECORD_AUDIO", "android.permission.ACCESS_FINE_LOCATION",
                    "android.permission.ACCESS_COARSE_LOCATION", "android.permission.POST_NOTIFICATIONS",
                    "android.permission.SYSTEM_ALERT_WINDOW", "android.permission.REQUEST_INSTALL_PACKAGES",
                    "android.permission.VIBRATE", "android.permission.WAKE_LOCK",
                    "android.permission.FOREGROUND_SERVICE", "android.permission.QUERY_ALL_PACKAGES",
                    "android.permission.READ_CONTACTS", "android.permission.READ_PHONE_STATE",
                    "android.permission.BLUETOOTH_CONNECT", "android.permission.WRITE_SETTINGS"
            };
            for (String perm : commonPerms) {
                if (!permState.containsKey(perm)) { permState.put(perm, Boolean.FALSE); addPermCheck(permList, perm, false, permState, updateCount); }
            }
            form.addView(permList, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            TextView customLabel = new TextView(a);
            customLabel.setText("③ 添加自定义权限（如 android.permission.Xxx）");
            customLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            customLabel.setTextColor(UiGlass.textSecondary());
            customLabel.setPadding(0, dp(10), 0, dp(4));
            form.addView(customLabel);
            LinearLayout customRow = new LinearLayout(a);
            customRow.setOrientation(LinearLayout.HORIZONTAL);
            final EditText edCustomPerm = new EditText(a);
            edCustomPerm.setHint("android.permission.XXX");
            edCustomPerm.setSingleLine(true);
            edCustomPerm.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            edCustomPerm.setTextColor(UiGlass.textPrimary());
            edCustomPerm.setBackground(boxBg());
            edCustomPerm.setPadding(dp(8), dp(8), dp(8), dp(8));
            customRow.addView(edCustomPerm, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView addCustom = buildButton(a, "＋ 勾选添加", false, new Runnable() {
                @Override public void run() {
                    String p = edCustomPerm.getText().toString().trim();
                    if (p.length() == 0) return;
                    if (!p.contains(".")) { toast(a, "权限格式不正确：" + p); return; }
                    if (permState.containsKey(p)) {
                        if (!Boolean.TRUE.equals(permState.get(p))) { permState.put(p, Boolean.TRUE); permList.addView(newPermCheck(p, true, permState, updateCount)); }
                        edCustomPerm.setText("");
                        updateCount.run();
                        return;
                    }
                    permState.put(p, Boolean.TRUE);
                    permList.addView(newPermCheck(p, true, permState, updateCount));
                    edCustomPerm.setText("");
                    updateCount.run();
                }
            });
            LinearLayout.LayoutParams aclp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            aclp.leftMargin = dp(6);
            customRow.addView(addCustom, aclp);
            form.addView(customRow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            updateCount.run();

            sv.addView(form);
            box.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            LinearLayout btns = new LinearLayout(a);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = dp(8);
            TextView save = buildButton(a, "保存配置", true, new Runnable() {
                @Override public void run() {
                    try {
                        ManifestCfg out = new ManifestCfg();
                        out.versionName = edVerName.getText().toString().trim();
                        String vc = edVerCode.getText().toString().trim();
                        if (vc.length() > 0) out.versionCode = Integer.parseInt(vc.replaceAll("[^0-9]", ""));
                        out.packageName = edPkg.getText().toString().trim();
                        String ms = edMin.getText().toString().trim();
                        if (ms.length() > 0) out.minSdk = Integer.parseInt(ms.replaceAll("[^0-9]", ""));
                        String ts = edTarget.getText().toString().trim();
                        if (ts.length() > 0) out.targetSdk = Integer.parseInt(ts.replaceAll("[^0-9]", ""));
                        out.permissionsEdited = true;
                        for (Map.Entry<String, Boolean> en : permState.entrySet()) {
                            if (Boolean.TRUE.equals(en.getValue())) out.permissions.add(en.getKey());
                        }
                        saveCfg(out);
                        appendLog("已保存版本/权限配置：versionName=" + out.versionName + " versionCode=" + out.versionCode + " 权限 " + out.permissions.size() + " 项");
                        toast(a, "配置已保存，点「打包并签名 APK」生效");
                        d.dismiss();
                        if (screen == 0) { apkInfoText = buildApkInfo(); updateMainInfo(); }
                    } catch (Throwable t) { toast(a, "保存失败：" + t); }
                }
            });
            btns.addView(save, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView cancel = buildButton(a, "取消", false, new Runnable() { @Override public void run() { d.dismiss(); } });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            clp.leftMargin = dp(8);
            btns.addView(cancel, clp);
            box.addView(btns, blp);
            d.setContentView(box);
            sizeDialog(d, 0.94f, 0.86f);
            d.show();
            try { UiGlass.applyWindowBlur(d); } catch (Throwable ignore) {}
        }

        CheckBox newPermCheck(final String perm, boolean checked, final java.util.LinkedHashMap<String, Boolean> state, final Runnable updateCount) {
            final CheckBox cb = new CheckBox(a);
            cb.setText(perm);
            cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            cb.setTextColor(UiGlass.textPrimary());
            cb.setChecked(checked);
            cb.setTag(perm);
            cb.setPadding(dp(4), dp(4), dp(4), dp(4));
            cb.setBackground(boxBg());
            cb.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                    state.put(perm, Boolean.valueOf(isChecked));
                    updateCount.run();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(4);
            cb.setLayoutParams(lp);
            return cb;
        }

        void addPermCheck(LinearLayout parent, final String perm, boolean checked, final java.util.LinkedHashMap<String, Boolean> state, final Runnable updateCount) {
            CheckBox cb = newPermCheck(perm, checked, state, updateCount);
            parent.addView(cb);
        }

        void addPermQuick(LinearLayout row, final EditText target, String label, final String[] perms) {
            TextView tv = buildButton(a, label, false, new Runnable() {
                @Override public void run() {
                    String cur = target.getText().toString();
                    StringBuilder sb = new StringBuilder(cur);
                    for (String p : perms) {
                        if (!cur.contains(p)) {
                            if (sb.length() > 0 && sb.charAt(sb.length() - 1) != '\n') sb.append("\n");
                            sb.append(p);
                            cur = sb.toString();
                        }
                    }
                    target.setText(sb.toString());
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = dp(4); lp.rightMargin = dp(4);
            row.addView(tv, lp);
        }

        EditText labeledInput(LinearLayout form, String label, String value, boolean multiline) {
            TextView tv = new TextView(a);
            tv.setText(label);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            tv.setTextColor(UiGlass.textSecondary());
            tv.setPadding(0, dp(8), 0, dp(4));
            form.addView(tv);
            EditText ed = new EditText(a);
            ed.setText(value == null ? "" : value);
            ed.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            ed.setTextColor(UiGlass.textPrimary());
            ed.setBackground(boxBg());
            ed.setPadding(dp(10), dp(8), dp(10), dp(8));
            ed.setSingleLine(!multiline);
            form.addView(ed, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return ed;
        }

        ManifestCfg loadEffectiveCfg(boolean forceOriginal) throws Exception {
            ManifestCfg orig = loadOriginalCfg();
            if (forceOriginal || !configFile.isFile()) return orig;
            try {
                String s = readSmallFile(configFile, 512 * 1024);
                JSONObject o = new JSONObject(s);
                ManifestCfg c = new ManifestCfg();
                c.versionName = o.optString("versionName", orig.versionName);
                c.versionCode = o.optInt("versionCode", orig.versionCode);
                c.packageName = o.optString("packageName", orig.packageName);
                c.minSdk = o.optInt("minSdk", orig.minSdk);
                c.targetSdk = o.optInt("targetSdk", orig.targetSdk);
                JSONArray arr = o.optJSONArray("permissions");
                c.permissionsEdited = o.optBoolean("permissionsEdited", arr != null);
                if (arr != null) for (int i = 0; i < arr.length(); i++) c.permissions.add(arr.optString(i, ""));
                if (!c.permissionsEdited) c.permissions.addAll(orig.permissions);
                return c;
            } catch (Throwable t) { return orig; }
        }

        ManifestCfg loadOriginalCfg() throws Exception {
            ManifestCfg c = new ManifestCfg();
            ZipFile zf = new ZipFile(baseApk);
            ZipEntry me = zf.getEntry("AndroidManifest.xml");
            if (me == null) { zf.close(); throw new Exception("APK 缺少 AndroidManifest.xml"); }
            InputStream in = zf.getInputStream(me);
            AndroidManifestBlock m = AndroidManifestBlock.load(in);
            in.close();
            zf.close();
            c.packageName = m.getPackageName() == null ? pkg : m.getPackageName();
            c.versionName = m.getVersionName() == null ? "" : m.getVersionName();
            Integer vc = m.getVersionCode();
            c.versionCode = vc == null ? -1 : vc;
            Integer ms = m.getMinSdkVersion(); c.minSdk = ms == null ? -1 : ms;
            Integer ts = m.getTargetSdkVersion(); c.targetSdk = ts == null ? -1 : ts;
            try {
                List<?> raw = m.getUsesPermissions();
                if (raw != null) for (Object o : raw) {
                    String p = String.valueOf(o).trim();
                    if (p.length() > 0 && !c.permissions.contains(p)) c.permissions.add(p);
                }
            } catch (Throwable ignore) {}
            return c;
        }

        void saveCfg(ManifestCfg c) throws Exception {
            JSONObject o = new JSONObject();
            o.put("versionName", c.versionName);
            o.put("versionCode", c.versionCode);
            o.put("packageName", c.packageName);
            o.put("minSdk", c.minSdk);
            o.put("targetSdk", c.targetSdk);
            JSONArray arr = new JSONArray();
            for (String p : c.permissions) arr.put(p);
            o.put("permissions", arr);
            o.put("permissionsEdited", c.permissionsEdited);
            FileOutputStream fos = new FileOutputStream(configFile, false);
            fos.write(o.toString(2).getBytes("UTF-8"));
            fos.close();
        }

        byte[] buildModifiedManifest(ManifestCfg c) throws Exception {
            ZipFile zf = new ZipFile(baseApk);
            ZipEntry me = zf.getEntry("AndroidManifest.xml");
            if (me == null) { zf.close(); throw new Exception("APK 缺少 AndroidManifest.xml"); }
            InputStream in = zf.getInputStream(me);
            AndroidManifestBlock m = AndroidManifestBlock.load(in);
            in.close();
            zf.close();
            String curPkg = m.getPackageName();
            if (c.packageName != null && c.packageName.length() > 0 && !c.packageName.equals(curPkg)) {
                m.setPackageName(c.packageName);
            }
            if (c.versionName != null && c.versionName.length() > 0) m.setVersionName(c.versionName);
            if (c.versionCode >= 0) m.setVersionCode(c.versionCode);
            if (c.minSdk > 0) m.setMinSdkVersion(c.minSdk);
            if (c.targetSdk > 0) m.setTargetSdkVersion(c.targetSdk);
            final Set<String> want = new HashSet<String>();
            for (String p : c.permissions) { if (p != null) { p = p.trim(); if (p.length() > 0) want.add(p); } }
            try {
                ResXmlElement manEl = m.getManifestElement();
                if (manEl != null) manEl.removeElementsIf(new Predicate<ResXmlElement>() {
                    @Override public boolean evaluate(ResXmlElement e) {
                        if (e == null || !e.equalsName("uses-permission")) return false;
                        String n = AndroidManifestBlock.getAndroidNameValue(e);
                        return n != null && !want.contains(n.trim());
                    }
                });
            } catch (Throwable ignore) {}
            Set<String> existing = new HashSet<String>();
            try {
                List<?> raw = m.getUsesPermissions();
                if (raw != null) for (Object o : raw) existing.add(String.valueOf(o).trim());
            } catch (Throwable ignore) {}
            for (String p : want) {
                if (p.length() > 0 && !existing.contains(p)) {
                    m.addUsesPermission(p);
                    existing.add(p);
                }
            }
            try { m.refreshFull(); } catch (Throwable ignore) {}
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            m.writeBytes(bos);
            byte[] out = bos.toByteArray();
            if (out == null || out.length < 8) throw new Exception("生成的 Manifest 为空");
            return out;
        }

        // ---------------------------------------------------------- 打包/签名
        void doRepack() {
            if (busy) { toast(a, "当前正在处理，请稍候"); return; }
            busy = true;
            setStatus("正在重新打包并签名…");
            appendLog("开始打包并签名 " + pkg);
            new Thread(new Runnable() {
                @Override public void run() {
                    File unsigned = new File(workDir, "unsigned.apk");
                    File signed = new File(workDir, "signed.apk");
                    try {
                        if (!prepared) {
                            String err = prepareBaseApkSync();
                            if (err != null) throw new Exception(err);
                        }
                        ManifestCfg cfg = loadEffectiveCfg(false);
                        byte[] manifestBytes = configFile.isFile() ? buildModifiedManifest(cfg) : null;
                        if (manifestBytes != null) bgLog("已生成修改后的 AndroidManifest.xml");
                        if (unsigned.exists()) unsigned.delete();
                        if (signed.exists()) signed.delete();

                        long marker = markerFile.isFile() ? markerFile.lastModified() : 0L;
                        Map<String, byte[]> replacedDex = new HashMap<String, byte[]>();
                        ZipFile baseZip = new ZipFile(baseApk);
                        if (marker > 0 && projectDir.isDirectory()) {
                            Enumeration<? extends ZipEntry> en = baseZip.entries();
                            File tmpDex = new File(workDir, ".assembled.dex");
                            while (en.hasMoreElements()) {
                                ZipEntry e = en.nextElement();
                                String name = e.getName();
                                if (name == null || !isDexName(name)) continue;
                                String dirName = dexToSmaliDirName(name);
                                File smaliDir = new File(projectDir, dirName);
                                if (smaliDir.isDirectory() && hasSmaliModifiedAfter(smaliDir, marker)) {
                                    bgLog("检测到 " + dirName + " 已修改，正在汇编 " + name + " …");
                                    if (tmpDex.exists()) tmpDex.delete();
                                    boolean ok = assembleSmaliDir(smaliDir, tmpDex);
                                    if (!ok || !tmpDex.isFile()) throw new Exception("smali 汇编失败：" + dirName);
                                    byte[] b = readFileLimited(tmpDex, 64 * 1024 * 1024);
                                    if (b == null) throw new Exception("读取汇编结果失败");
                                    replacedDex.put(name, b);
                                    bgLog("已汇编 " + name + "（" + formatSize(b.length) + "）");
                                }
                            }
                            if (tmpDex.exists()) tmpDex.delete();
                        }
                        bgLog("正在重写 APK 压缩包（保留原资源与原生库）…");
                        repackZip(baseZip, unsigned, manifestBytes, replacedDex, marker, projectDir);
                        baseZip.close();
                        if (!unsigned.isFile() || unsigned.length() == 0) throw new Exception("重打包输出为空");
                        bgLog("正在使用内置测试证书签名（v2）…");
                        signApk(unsigned, signed);
                        if (!signed.isFile() || signed.length() == 0) throw new Exception("签名输出为空");

                        String ver = cfg.versionName == null ? "" : cfg.versionName.trim();
                        File pubDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "应用扫描导出/APK工坊");
                        if (!pubDir.exists()) pubDir.mkdirs();
                        File outPub = uniqueFile(pubDir, safeName(label) + (ver.length() > 0 ? "_" + safeName(ver) : "") + "_signed.apk");
                        copyFile(signed, outPub);
                        try { MediaScannerConnection.scanFile(a, new String[]{outPub.getAbsolutePath()}, new String[]{"application/vnd.android.package-archive"}, null); } catch (Throwable ignore) {}
                        final File fOut = outPub;
                        final File fSigned = signed;
                        runOnUi(new Runnable() {
                            @Override public void run() {
                                busy = false;
                                if (!isAlive()) return;
                                appendLog("打包签名完成：" + fOut.getAbsolutePath());
                                if (statusView != null) statusView.setText("打包签名完成，可直接安装或分享。");
                                showSignedResultDialog(fOut, fSigned);
                            }
                        });
                    } catch (Throwable t) {
                        final String msg = "打包失败：" + t;
                        runOnUi(new Runnable() {
                            @Override public void run() {
                                busy = false;
                                appendLog(msg);
                                if (statusView != null) statusView.setText(msg);
                                toast(a, msg);
                            }
                        });
                    }
                }
            }, "silong-apk-repack").start();
        }

        boolean assembleSmaliDir(File smaliDir, File outDex) {
            List<String> files = new ArrayList<String>();
            collectFiles(smaliDir, ".smali", files);
            if (files.isEmpty()) return false;
            for (int api : new int[]{24, 28, 30}) {
                try {
                    if (outDex.exists()) outDex.delete();
                    SmaliOptions opt = new SmaliOptions();
                    opt.apiLevel = api;
                    opt.outputDexFile = outDex.getAbsolutePath();
                    opt.jobs = 1;
                    boolean ok = Smali.assemble(opt, files);
                    if (ok && outDex.isFile() && outDex.length() > 0) return true;
                } catch (Throwable ignore) {}
            }
            return false;
        }

        void repackZip(ZipFile baseZip, File outApk, byte[] manifestBytes, Map<String, byte[]> replacedDex, long marker, File projDir) throws Exception {
            CountingStream counter = new CountingStream(new BufferedOutputStream(new FileOutputStream(outApk), 64 * 1024));
            ZipOutputStream zos = new ZipOutputStream(counter);
            byte[] buf = new byte[64 * 1024];
            try {
                Enumeration<? extends ZipEntry> en = baseZip.entries();
                int count = 0;
                while (en.hasMoreElements()) {
                    ZipEntry orig = en.nextElement();
                    String name = orig.getName();
                    if (name == null) continue;
                    if (orig.isDirectory()) continue;
                    if (isSignatureFile(name)) continue;
                    byte[] replace = null;
                    if (name.equals("AndroidManifest.xml") && manifestBytes != null) replace = manifestBytes;
                    else if (replacedDex.containsKey(name)) replace = replacedDex.get(name);
                    else if (marker > 0 && projDir != null) {
                        File pf = new File(projDir, name);
                        if (pf.isFile() && pf.lastModified() > marker && isReplaceableProjectFile(name)) {
                            byte[] b = readFileLimited(pf, 4 * 1024 * 1024);
                            if (b != null) replace = b;
                        }
                    }
                    ZipEntry ne = new ZipEntry(name);
                    try { ne.setTime(orig.getTime()); } catch (Throwable ignore) {}
                    if (replace != null) {
                        ne.setMethod(ZipEntry.DEFLATED);
                        zos.putNextEntry(ne);
                        zos.write(replace);
                        zos.closeEntry();
                    } else if (orig.getMethod() == ZipEntry.STORED) {
                        ne.setMethod(ZipEntry.STORED);
                        long sz = orig.getSize();
                        long crc = orig.getCrc();
                        byte[] all = null;
                        if (sz < 0 || crc < 0) {
                            all = readZipEntryAll(baseZip, orig);
                            sz = all.length;
                            CRC32 c = new CRC32(); c.update(all); crc = c.getValue();
                        }
                        ne.setSize(sz);
                        ne.setCompressedSize(sz);
                        ne.setCrc(crc);
                        // 对齐 STORED 条目：.so 4KB 对齐，resource.arsc 等 4 字节对齐，避免 extractNativeLibs=false 安装失败
                        String lower = name.toLowerCase(Locale.ROOT);
                        int align = lower.endsWith(".so") ? 4096 : (lower.equals("resources.arsc") ? 4 : 0);
                        if (align > 0) {
                            int nameLen = name.getBytes("UTF-8").length;
                            long base = counter.count + 30L + nameLen + 4L;
                            int rem = (int) (base % align);
                            int padData = rem == 0 ? 0 : align - rem;
                            int extraLen = 4 + padData;
                            if (extraLen <= 65535) {
                                byte[] extra = new byte[extraLen];
                                // 自定义 padding extra field: id=0xD935, data size=padData
                                extra[0] = (byte) 0x35; extra[1] = (byte) 0xD9;
                                extra[2] = (byte) (padData & 0xFF); extra[3] = (byte) ((padData >> 8) & 0xFF);
                                ne.setExtra(extra);
                            }
                        }
                        zos.putNextEntry(ne);
                        if (all != null) zos.write(all);
                        else {
                            InputStream in = baseZip.getInputStream(orig);
                            int n;
                            while ((n = in.read(buf)) > 0) zos.write(buf, 0, n);
                            in.close();
                        }
                        zos.closeEntry();
                    } else {
                        ne.setMethod(ZipEntry.DEFLATED);
                        zos.putNextEntry(ne);
                        InputStream in = baseZip.getInputStream(orig);
                        int n;
                        while ((n = in.read(buf)) > 0) zos.write(buf, 0, n);
                        in.close();
                        zos.closeEntry();
                    }
                    count++;
                    if (count % 80 == 0) bgLog("已写入 " + count + " 个文件…");
                }
            } finally {
                try { zos.close(); } catch (Throwable ignore) {}
            }
        }

        final class CountingStream extends java.io.FilterOutputStream {
            long count = 0;
            CountingStream(OutputStream out) { super(out); }
            @Override public void write(int b) throws java.io.IOException { out.write(b); count++; }
            @Override public void write(byte[] b, int off, int len) throws java.io.IOException { out.write(b, off, len); count += len; }
        }

        void signApk(File inApk, File outApk) throws Exception {
            KeyStore ks = KeyStore.getInstance("PKCS12");
            InputStream kis = null;
            try {
                File kf = HotRuntime.uiOverrideFile(a, "assets/silong-sign.p12");
                if (kf != null && kf.isFile()) kis = new FileInputStream(kf);
                if (kis == null) {
                    try { kis = a.getAssets().open(SIGN_STORE_REL); } catch (Throwable ignore) {}
                }
                if (kis == null) {
                    try { kis = a.getAssets().open("home/assets/silong-sign.p12"); } catch (Throwable ignore) {}
                }
                if (kis == null) throw new Exception("签名证书资源缺失：" + SIGN_STORE_REL);
                ks.load(kis, SIGN_PASS.toCharArray());
            } finally {
                try { if (kis != null) kis.close(); } catch (Throwable ignore) {}
            }
            PrivateKey pk = (PrivateKey) ks.getKey(SIGN_ALIAS, SIGN_PASS.toCharArray());
            X509Certificate cert = (X509Certificate) ks.getCertificate(SIGN_ALIAS);
            if (pk == null || cert == null) throw new Exception("签名证书读取失败");
            List<X509Certificate> certs = new ArrayList<X509Certificate>();
            certs.add(cert);
            ApkSigner.SignerConfig sc = new ApkSigner.SignerConfig.Builder("SILONG", pk, certs).build();
            List<ApkSigner.SignerConfig> list = new ArrayList<ApkSigner.SignerConfig>();
            list.add(sc);
            new ApkSigner.Builder(list)
                    .setInputApk(inApk)
                    .setOutputApk(outApk)
                    .setV1SigningEnabled(false)
                    .setV2SigningEnabled(true)
                    .setV3SigningEnabled(false)
                    .setMinSdkVersion(24)
                    .build()
                    .sign();
        }

        void showSignedResultDialog(final File outPub, final File signedLocal) {
            if (outPub == null || !outPub.isFile()) { toast(a, "找不到签好的 APK"); return; }
            final Dialog d = new Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(18), dp(16), dp(18), dp(12));
            box.setBackground(UiGlass.roundedDrawable(a, 20f, true));
            TextView title = new TextView(a);
            title.setText("打包并签名完成");
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(UiGlass.textPrimary());
            box.addView(title);
            TextView info = new TextView(a);
            info.setText("已保存到公共下载目录：\nDownload/应用扫描导出/APK工坊/" + outPub.getName() + "\n大小：" + formatSize(outPub.length())
                    + "\n\n使用内置测试证书签名；若提示签名不一致，需要先卸载原应用再安装（卸载会清空原应用数据，请先备份）。");
            info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            info.setTextColor(UiGlass.textSecondary());
            info.setPadding(0, dp(8), 0, dp(10));
            info.setTextIsSelectable(true);
            box.addView(info);
            LinearLayout row1 = new LinearLayout(a);
            row1.setOrientation(LinearLayout.HORIZONTAL);
            TextView install = buildButton(a, "安装", true, new Runnable() {
                @Override public void run() { d.dismiss(); installApk(outPub); }
            });
            row1.addView(install, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView share = buildButton(a, "分享", false, new Runnable() {
                @Override public void run() { d.dismiss(); shareApk(outPub); }
            });
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); slp.leftMargin = dp(8);
            row1.addView(share, slp);
            box.addView(row1);
            LinearLayout row2 = new LinearLayout(a);
            row2.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams r2lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            r2lp.topMargin = dp(8);
            TextView copy = buildButton(a, "复制文件路径", false, new Runnable() {
                @Override public void run() {
                    try {
                        ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("apk", outPub.getAbsolutePath()));
                        toast(a, "已复制 APK 路径");
                    } catch (Throwable ignore) {}
                    d.dismiss();
                }
            });
            row2.addView(copy, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView close = buildButton(a, "关闭", false, new Runnable() { @Override public void run() { d.dismiss(); } });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); clp.leftMargin = dp(8);
            row2.addView(close, clp);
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

        void installApk(File apk) {
            try {
                if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) {
                    toast(a, "请先允许本应用「安装未知应用」，返回后再点安装");
                    try {
                        Intent s = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName()));
                        a.startActivity(s);
                    } catch (Throwable ignore) {}
                    return;
                }
                Uri uri = fileProviderUri(a, apk);
                if (uri == null) { toast(a, "无法生成安装链接"); return; }
                Intent i = new Intent(Intent.ACTION_VIEW);
                i.setDataAndType(uri, "application/vnd.android.package-archive");
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                try { i.setClipData(ClipData.newUri(a.getContentResolver(), apk.getName(), uri)); } catch (Throwable ignore) {}
                a.startActivity(i);
            } catch (Throwable t) { toast(a, "打开安装页失败：" + t); }
        }

        void shareApk(File apk) {
            try {
                Uri uri = fileProviderUri(a, apk);
                if (uri == null) { toast(a, "无法生成分享链接"); return; }
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("application/vnd.android.package-archive");
                i.putExtra(Intent.EXTRA_STREAM, uri);
                try { i.setClipData(ClipData.newUri(a.getContentResolver(), apk.getName(), uri)); } catch (Throwable ignore) {}
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                a.startActivity(Intent.createChooser(i, "分享已签名 APK"));
            } catch (Throwable t) { toast(a, "分享失败：" + t); }
        }

        void sizeDialog(Dialog d, float wf, float hf) {
            Window w = d.getWindow();
            if (w == null) return;
            w.setBackgroundDrawable(new ColorDrawable(0));
            WindowManager.LayoutParams lp = w.getAttributes();
            int sw = a.getResources().getDisplayMetrics().widthPixels;
            int sh = a.getResources().getDisplayMetrics().heightPixels;
            lp.width = Math.min((int) (sw * wf), dp(460));
            lp.height = Math.min((int) (sh * hf), dp(800));
            lp.gravity = Gravity.CENTER;
            lp.dimAmount = 0.55f;
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setAttributes(lp);
        }

        // ---------------------------------------------------------- 适配器
        final class ItemAdapter extends BaseAdapter {
            @Override public int getCount() { return items.size(); }
            @Override public Object getItem(int pos) { return items.get(pos); }
            @Override public long getItemId(int pos) { return pos; }
            @Override public View getView(int pos, View convertView, ViewGroup parent) {
                LinearLayout ll = new LinearLayout(a);
                ll.setOrientation(LinearLayout.VERTICAL);
                ll.setPadding(dp(8), dp(8), dp(8), dp(8));
                ll.setBackground(rippleBg());
                Item it = items.get(pos);
                TextView title = new TextView(a);
                title.setText(it.name + (it.dir ? "/" : ""));
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                title.setTypeface(Typeface.DEFAULT_BOLD);
                title.setTextColor(UiGlass.textPrimary());
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                ll.addView(title);
                TextView sub = new TextView(a);
                sub.setText(it.dir ? "文件夹" : formatSize(it.size));
                sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
                sub.setTextColor(UiGlass.textSecondary());
                ll.addView(sub);
                return ll;
            }
        }
    }

    // ------------------------------------------------------------------ 静态文件/文本工具
    private static String parentRel(String rel) {
        if (rel == null) return "";
        rel = rel.trim();
        if (rel.endsWith("/")) rel = rel.substring(0, rel.length() - 1);
        int i = rel.lastIndexOf('/');
        return i < 0 ? "" : rel.substring(0, i);
    }

    private static boolean isSignatureFile(String name) {
        if (name == null) return false;
        String up = name.toUpperCase(Locale.ROOT);
        if (!up.startsWith("META-INF/")) return false;
        return up.endsWith(".SF") || up.endsWith(".RSA") || up.endsWith(".DSA") || up.endsWith(".EC")
                || up.equals("META-INF/MANIFEST.MF");
    }

    private static boolean isDexName(String name) {
        if (name == null || !name.endsWith(".dex")) return false;
        if (name.equals("classes.dex")) return true;
        if (!name.startsWith("classes")) return false;
        String mid = name.substring(7, name.length() - 4);
        if (mid.length() == 0) return false;
        for (int i = 0; i < mid.length(); i++) if (!Character.isDigit(mid.charAt(i))) return false;
        return true;
    }

    private static String dexToSmaliDirName(String dexName) {
        if (dexName.equals("classes.dex")) return "smali";
        String mid = dexName.substring(7, dexName.length() - 4);
        return "smali_classes" + mid;
    }

    private static boolean isImageName(String lower) {
        return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".gif")
                || lower.endsWith(".webp") || lower.endsWith(".bmp") || lower.endsWith(".ico") || lower.endsWith(".heic") || lower.endsWith(".avif");
    }

    private static boolean isVideoName(String lower) {
        return lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".webm") || lower.endsWith(".3gp")
                || lower.endsWith(".avi") || lower.endsWith(".mov") || lower.endsWith(".m4v") || lower.endsWith(".flv") || lower.endsWith(".ts") || lower.endsWith(".mpg") || lower.endsWith(".mpeg");
    }

    private static boolean isAudioName(String lower) {
        return lower.endsWith(".mp3") || lower.endsWith(".wav") || lower.endsWith(".ogg") || lower.endsWith(".m4a")
                || lower.endsWith(".aac") || lower.endsWith(".flac") || lower.endsWith(".opus") || lower.endsWith(".mid") || lower.endsWith(".midi");
    }

    private static String guessMime(String name) {
        String l = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (isImageName(l)) return l.endsWith(".png") ? "image/png" : (l.endsWith(".gif") ? "image/gif" : (l.endsWith(".webp") ? "image/webp" : "image/jpeg"));
        if (isVideoName(l)) return "video/*";
        if (isAudioName(l)) return "audio/*";
        if (l.endsWith(".apk")) return "application/vnd.android.package-archive";
        if (l.endsWith(".pdf")) return "application/pdf";
        if (l.endsWith(".txt") || l.endsWith(".log") || l.endsWith(".md")) return "text/plain";
        if (l.endsWith(".html") || l.endsWith(".htm")) return "text/html";
        return "*/*";
    }

    private static boolean isTextName(String lower) {
        if (lower.equals("readme") || lower.equals("license") || lower.equals("notice")) return true;
        String[] exts = new String[]{".txt", ".json", ".xml", ".html", ".htm", ".css", ".js", ".mjs", ".ts",
                ".md", ".log", ".ini", ".conf", ".cfg", ".yml", ".yaml", ".properties", ".csv", ".smali",
                ".java", ".kt", ".sh", ".py", ".php", ".sql", ".srt", ".ass", ".vtt", ".svg", ".nfo"};
        for (String x : exts) if (lower.endsWith(x)) return true;
        return false;
    }

    private static boolean isReplaceableProjectFile(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.equals("androidmanifest.xml")) return false;
        if (isDexName(name)) return false;
        if (lower.startsWith("res/") && lower.endsWith(".xml")) return false;
        if (lower.endsWith(".so") || lower.endsWith(".arsc") || lower.endsWith(".dex")) return false;
        if (isTextName(lower) || lower.startsWith("assets/")) return true;
        return isImageName(lower) || isVideoName(lower) || isAudioName(lower) || lower.endsWith(".ttf") || lower.endsWith(".otf") || lower.endsWith(".woff") || lower.endsWith(".woff2");
    }

    private static boolean hasSmaliModifiedAfter(File dir, long marker) {
        File[] fs = null;
        try { fs = dir.listFiles(); } catch (Throwable ignore) {}
        if (fs == null) return false;
        for (File f : fs) {
            if (f == null) continue;
            if (f.isDirectory()) { if (hasSmaliModifiedAfter(f, marker)) return true; }
            else if (f.getName().endsWith(".smali") && f.lastModified() > marker) return true;
        }
        return false;
    }

    private static void collectFiles(File dir, String ext, List<String> out) {
        File[] fs = null;
        try { fs = dir.listFiles(); } catch (Throwable ignore) {}
        if (fs == null) return;
        for (File f : fs) {
            if (f == null) continue;
            if (f.isDirectory()) collectFiles(f, ext, out);
            else if (f.getName().endsWith(ext)) out.add(f.getAbsolutePath());
        }
    }

    private static int countFiles(File dir, String ext) {
        List<String> l = new ArrayList<String>();
        if (dir != null) collectFiles(dir, ext, l);
        return l.size();
    }

    private static void extractZipEntry(ZipFile zf, ZipEntry e, File dst) throws Exception {
        File parent = dst.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        InputStream in = zf.getInputStream(e);
        FileOutputStream fos = new FileOutputStream(dst);
        byte[] b = new byte[64 * 1024];
        int n;
        while ((n = in.read(b)) > 0) fos.write(b, 0, n);
        in.close();
        fos.close();
    }

    private static byte[] readZipEntryLimited(ZipFile zf, ZipEntry e, int max) throws Exception {
        InputStream in = zf.getInputStream(e);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] b = new byte[64 * 1024];
        int n;
        while (bos.size() < max && (n = in.read(b, 0, Math.min(b.length, max - bos.size()))) > 0) bos.write(b, 0, n);
        in.close();
        return bos.toByteArray();
    }

    private static byte[] readZipEntryAll(ZipFile zf, ZipEntry e) throws Exception {
        InputStream in = zf.getInputStream(e);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] b = new byte[64 * 1024];
        int n;
        while ((n = in.read(b)) > 0) bos.write(b, 0, n);
        in.close();
        return bos.toByteArray();
    }

    private static byte[] readFileLimited(File f, int max) {
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(f);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] b = new byte[64 * 1024];
            int n;
            while (bos.size() < max && (n = fis.read(b, 0, Math.min(b.length, max - bos.size()))) > 0) bos.write(b, 0, n);
            return bos.toByteArray();
        } catch (Throwable t) {
            return null;
        } finally {
            try { if (fis != null) fis.close(); } catch (Throwable ignore) {}
        }
    }

    private static String readSmallFile(File f, int max) {
        byte[] b = readFileLimited(f, max);
        if (b == null) return "";
        return decodeText(b);
    }

    private static boolean isTextFile(File f) {
        if (f == null || !f.isFile() || f.length() > 2 * 1024 * 1024) return false;
        String lower = f.getName().toLowerCase(Locale.ROOT);
        if (lower.equals("androidmanifest.xml")) return false;
        if (!isTextName(lower)) return false;
        byte[] head = readFileLimited(f, 1024);
        if (head == null) return false;
        if (head.length >= 4 && (head[0] & 0xFF) == 0x03 && (head[1] & 0xFF) == 0x00 && (head[2] & 0xFF) == 0x08 && (head[3] & 0xFF) == 0x00) return false;
        for (int i = 0; i < Math.min(head.length, 512); i++) if (head[i] == 0) return false;
        return true;
    }

    private static boolean looksText(byte[] data) {
        if (data == null || data.length == 0) return false;
        if (data.length >= 4 && (data[0] & 0xFF) == 0x03 && (data[1] & 0xFF) == 0x00 && (data[2] & 0xFF) == 0x08 && (data[3] & 0xFF) == 0x00) return false;
        for (int i = 0; i < Math.min(data.length, 512); i++) if (data[i] == 0) return false;
        return true;
    }

    private static String decodeText(byte[] data) {
        if (data == null) return "";
        try {
            int off = 0;
            if (data.length >= 3 && (data[0] & 0xFF) == 0xEF && (data[1] & 0xFF) == 0xBB && (data[2] & 0xFF) == 0xBF) off = 3;
            return new String(data, off, data.length - off, "UTF-8");
        } catch (Throwable t) { return new String(data); }
    }

    private static String hexPreview(byte[] data, int max) {
        if (data == null) return "";
        StringBuilder sb = new StringBuilder();
        int n = Math.min(data.length, max);
        for (int i = 0; i < n; i += 16) {
            StringBuilder hex = new StringBuilder();
            StringBuilder ascii = new StringBuilder();
            for (int j = 0; j < 16 && i + j < n; j++) {
                int v = data[i + j] & 0xFF;
                hex.append(String.format(Locale.US, "%02X ", v));
                ascii.append(v >= 32 && v < 127 ? (char) v : '.');
            }
            sb.append(String.format(Locale.US, "%08X  ", i)).append(hex).append(" ").append(ascii).append("\n");
        }
        if (data.length > max) sb.append("… 共 ").append(data.length).append(" 字节，仅显示前 ").append(max).append(" 字节");
        return sb.toString();
    }

    private static String manifestSummary(byte[] data) {
        try {
            AndroidManifestBlock m = AndroidManifestBlock.load(new ByteArrayInputStream(data));
            StringBuilder sb = new StringBuilder();
            sb.append("包名：").append(m.getPackageName()).append("\n");
            sb.append("版本名：").append(m.getVersionName()).append("\n");
            sb.append("版本号：").append(m.getVersionCode()).append("\n");
            sb.append("minSdk：").append(m.getMinSdkVersion()).append(" · targetSdk：").append(m.getTargetSdkVersion()).append("\n");
            sb.append("申请权限（").append(m.getUsesPermissions() == null ? 0 : m.getUsesPermissions().size()).append(" 项）：\n");
            List<?> raw = m.getUsesPermissions();
            if (raw != null) for (Object o : raw) sb.append("  ").append(o).append("\n");
            return sb.toString();
        } catch (Throwable t) {
            return "Manifest 解码失败：" + t + "\n\n" + hexPreview(data, 256);
        }
    }

    private static boolean copyFile(File src, File dst) {
        FileInputStream fis = null; FileOutputStream fos = null;
        try {
            fis = new FileInputStream(src);
            File parent = dst.getParentFile(); if (parent != null && !parent.exists()) parent.mkdirs();
            fos = new FileOutputStream(dst);
            byte[] b = new byte[64 * 1024]; int n;
            while ((n = fis.read(b)) > 0) fos.write(b, 0, n);
            fos.flush();
            return true;
        } catch (Throwable t) {
            try { dst.delete(); } catch (Throwable ignore) {}
            return false;
        } finally {
            try { if (fis != null) fis.close(); } catch (Throwable ignore) {}
            try { if (fos != null) fos.close(); } catch (Throwable ignore) {}
        }
    }

    private static boolean copyFileWithRoot(String srcPath, File dst) {
        String su = findSu();
        if (su == null) return false;
        Process p = null;
        try {
            p = new ProcessBuilder(su, "-c", "cat -- " + shq(srcPath)).start();
            InputStream in = p.getInputStream();
            final InputStream err = p.getErrorStream();
            Thread te = new Thread(new Runnable() { @Override public void run() { try { byte[] b = new byte[1024]; while (err.read(b) > 0) {} } catch (Throwable ignore) {} finally { try { err.close(); } catch (Throwable ignore) {} } } });
            te.setDaemon(true); te.start();
            File parent = dst.getParentFile(); if (parent != null && !parent.exists()) parent.mkdirs();
            FileOutputStream fos = new FileOutputStream(dst);
            byte[] b = new byte[64 * 1024]; int n;
            while ((n = in.read(b)) > 0) fos.write(b, 0, n);
            fos.close(); in.close();
            int code = p.waitFor();
            if (code == 0) return true;
            try { dst.delete(); } catch (Throwable ignore) {}
            return false;
        } catch (Throwable t) {
            if (p != null) try { p.destroyForcibly(); } catch (Throwable ignore) {}
            try { dst.delete(); } catch (Throwable ignore) {}
            return false;
        }
    }

    private static String findSu() {
        String[] cs = new String[]{"/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/debug_ramdisk/su", "/data/adb/magisk/su"};
        for (String c : cs) { try { if (new File(c).exists()) return c; } catch (Throwable ignore) {} }
        return null;
    }

    private static String shq(String s) {
        if (s == null) return "''";
        return "'" + s.replace("'", "'\\''") + "'";
    }

    private static void deleteRec(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] fs = null;
            try { fs = f.listFiles(); } catch (Throwable ignore) {}
            if (fs != null) for (File x : fs) deleteRec(x);
        }
        try { f.delete(); } catch (Throwable ignore) {}
    }

    private static Uri fileProviderUri(Context c, File f) {
        try {
            Class<?> fp = Class.forName("androidx.core.content.FileProvider");
            java.lang.reflect.Method m = fp.getMethod("getUriForFile", Context.class, String.class, File.class);
            return (Uri) m.invoke(null, c, c.getPackageName() + ".fileprovider", f);
        } catch (Throwable t) { return null; }
    }

    private static String formatSize(long b) {
        if (b <= 0) return "0 B";
        double v = b; String[] units = new String[]{"B", "KB", "MB", "GB"};
        int i = 0; while (v >= 1024d && i < units.length - 1) { v /= 1024d; i++; }
        if (i == 0) return ((long) v) + " B";
        return String.format(Locale.US, "%.1f %s", v, units[i]);
    }

    private static String safeName(String name) {
        if (name == null) return "app";
        String s = name.replace('/', '_').replace('\\', '_').replace(':', '_').replace('*', '_')
                .replace('?', '_').replace('"', '_').replace('<', '_').replace('>', '_').replace('|', '_').trim();
        if (s.length() == 0) s = "app";
        return s;
    }

    private static File uniqueFile(File dir, String name) {
        File f = new File(dir, name);
        if (!f.exists()) return f;
        String base = name, ext = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0 && dot < name.length() - 1) { base = name.substring(0, dot); ext = name.substring(dot); }
        for (int i = 1; i < 1000; i++) {
            File n = new File(dir, base + " (" + i + ")" + ext);
            if (!n.exists()) return n;
        }
        return new File(dir, base + "_" + System.currentTimeMillis() + ext);
    }

    private static void toast(final Activity a, final String msg) {
        if (a == null || msg == null) return;
        try {
            a.runOnUiThread(new Runnable() { @Override public void run() { try { Toast.makeText(a, msg, Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {} } });
        } catch (Throwable ignore) {}
    }

    private static int dp(Context c, float v) {
        return Math.max(1, Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics())));
    }

    private static int dp(float v) {
        return Math.max(1, Math.round(v * android.content.res.Resources.getSystem().getDisplayMetrics().density));
    }

    private static GradientDrawable boxBg() {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(12));
        g.setColor(UiGlass.isLightBase() ? 0x1F000000 : 0x1FFFFFFF);
        g.setStroke(dp(1), UiGlass.cardStrokeColor());
        return g;
    }

    private static android.graphics.drawable.Drawable rippleBg() {
        int ripple = UiGlass.isLightBase() ? 0x1F000000 : 0x26FFFFFF;
        return new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(ripple), null, null);
    }

    private static TextView buildButton(final Activity a, String text, boolean bold, final Runnable action) {
        TextView tv = new TextView(a);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        tv.setTextColor(UiGlass.textPrimary());
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setPadding(dp(a, 8), dp(a, 9), dp(a, 8), dp(a, 9));
        tv.setBackground(boxBg());
        tv.setClickable(true);
        tv.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { action.run(); } });
        return tv;
    }
}
