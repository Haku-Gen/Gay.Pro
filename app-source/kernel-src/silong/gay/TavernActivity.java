package silong.gay;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ContentValues;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.media.projection.MediaProjectionManager;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Vibrator;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.File;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Locale;

/**
 * SillyTavern-style AI workspace Activity.
 * Hosts the local TavernServer UI with model scanning / upload / API / multimodal / terminal.
 */
public class TavernActivity extends Activity {
    private static volatile TavernActivity sCurrent;
    private static volatile String screenShareLastError = "";
    private static volatile String speechBridgeResult = "";
    private Object localTtsObj = null;
    private silong.gay.LocalTts localTts = null;
    private static final int REQ_FILE = 4101;
    private static final int REQ_MODEL = 4102;
    private static final int REQ_STORAGE = 4103;
    private static final int REQ_MIC = 4104;
    private static final int REQ_SCREEN = 4105;
    private static final int REQ_SPEECH_PROMPT = 4106;
    private SpeechRecognizer speechRecognizer;
    private boolean speechActive = false;
    private boolean pendingSpeechStart = false;
    private int speechErrors = 0;
    private final Handler speechHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingStartRunnable;
    private TextToSpeech systemTts;
    private boolean systemTtsReady = false;
    private String pendingSystemTtsText;
    private WebView webView;
    private LinearLayout browserOverlay;
    private WebView browserWebView;
    private TextView browserUrlText;
    private ValueCallback<Uri[]> filePathCallback;
    private volatile boolean pickingModel = false;
    private String initialMode = "native";
    private boolean usingRemote = false;
    private boolean pageFinishedOk = false;
    private boolean migrationProbeRunning = false;
    private String pendingRemoteUrl = "";
    private long loadSeq = 0;
    private final Runnable remoteTimeout = new Runnable() {
        @Override public void run() {
            try {
                if (!usingRemote || pageFinishedOk) return;
                usingRemote = false;
                toast("在线酒馆加载超时，已切回本地内置酒馆");
                loadLocal();
            } catch (Throwable ignore) {}
        }
    };
    private boolean wasBackgrounded = false;
    private int resumeProbeSeq = 0;
    private java.io.OutputStream saveStream = null;
    private Uri saveUri = null;
    private String saveDisplayPath = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sCurrent = this;
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setStatusBarColor(Color.parseColor("#08080A"));
        getWindow().setNavigationBarColor(Color.parseColor("#181327"));
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        try {
            SharedPreferences p = getSharedPreferences("hg_mode", Context.MODE_PRIVATE);
            initialMode = p.getString("mode", "native");
        } catch (Throwable ignore) {}
        if (getIntent() != null && getIntent().hasExtra("mode")) {
            initialMode = getIntent().getStringExtra("mode");
        }

        // 11.3.2：FrameLayout 叠放 —— WebView 铺满底层，果冻岛底栏悬浮在上层（不参与网页 DOM）
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#08080A"));
        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#08080A"));
        root.addView(webView, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        // 10.9.0：底栏与资源库主界面保持一致（收藏 / 菜单 / 首页 / 标签 / 设置），酒馆功能收进侧栏与设置
        try {
            LinearLayout tavernNav = UiV2Helper.createTavernNavBar(this);
            FrameLayout.LayoutParams navLp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
            root.addView(tavernNav, navLp);
        } catch (Throwable ignore) {}
        setContentView(root);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setTextZoom(100);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setUserAgentString(s.getUserAgentString() + " HakuTavern/" + TavernServer.VERSION);
        if (Build.VERSION.SDK_INT >= 21) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }
        if (Build.VERSION.SDK_INT >= 19) {
            WebView.setWebContentsDebuggingEnabled(true);
        }

        webView.addJavascriptInterface(new Bridge(), "Android");
        try { webView.addJavascriptInterface(new SilongNative(this), "SilongNative"); } catch (Throwable ignore) {}
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                }
                filePathCallback = callback;
                try {
                    Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("*/*");
                    i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, false);
                    startActivityForResult(Intent.createChooser(i, "选择文件"), REQ_FILE);
                    return true;
                } catch (Throwable e) {
                    filePathCallback = null;
                    toast("无法打开文件选择器：" + e.getMessage());
                    return false;
                }
            }
            @Override
            public boolean onJsAlert(WebView view, String url, String message, final android.webkit.JsResult result) {
                try {
                    new AlertDialog.Builder(TavernActivity.this).setMessage(message == null ? "" : message)
                        .setPositiveButton("确定", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) { result.confirm(); }
                        }).setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
                            @Override public void onCancel(android.content.DialogInterface d) { result.cancel(); }
                        }).show();
                    return true;
                } catch (Throwable e) { result.confirm(); return true; }
            }

            @Override
            public boolean onJsConfirm(WebView view, String url, String message, final android.webkit.JsResult result) {
                try {
                    new AlertDialog.Builder(TavernActivity.this).setMessage(message == null ? "" : message)
                        .setPositiveButton("确定", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) { result.confirm(); }
                        }).setNegativeButton("取消", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) { result.cancel(); }
                        }).setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
                            @Override public void onCancel(android.content.DialogInterface d) { result.cancel(); }
                        }).show();
                    return true;
                } catch (Throwable e) { result.cancel(); return true; }
            }

            @Override
            public boolean onJsPrompt(WebView view, String url, String message, String defaultValue, final android.webkit.JsPromptResult result) {
                try {
                    final android.widget.EditText et = new android.widget.EditText(TavernActivity.this);
                    et.setText(defaultValue == null ? "" : defaultValue);
                    et.setHint(message == null ? "" : message);
                    new AlertDialog.Builder(TavernActivity.this).setTitle(message == null ? "" : message).setView(et)
                        .setPositiveButton("确定", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) { result.confirm(et.getText().toString()); }
                        }).setNegativeButton("取消", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) { result.cancel(); }
                        }).setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
                            @Override public void onCancel(android.content.DialogInterface d) { result.cancel(); }
                        }).show();
                    return true;
                } catch (Throwable e) { result.cancel(); return true; }
            }
        });
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                try {
                    Uri uri = request.getUrl();
                    String url = uri.toString();
                    if (url.startsWith("http://127.0.0.1:") || url.startsWith("http://localhost:") || url.startsWith("https://haku-gen.github.io/") || url.startsWith("about:") || url.startsWith("javascript:")) return false;
                    openExternal(url);
                    return true;
                } catch (Throwable e) {
                    return false;
                }
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url == null) return false;
                if (url.startsWith("http://127.0.0.1:") || url.startsWith("http://localhost:") || url.startsWith("https://haku-gen.github.io/") || url.startsWith("about:") || url.startsWith("javascript:")) return false;
                openExternal(url);
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                try {
                    if (url != null && url.startsWith("https://haku-gen.github.io/")) {
                        pendingRemoteUrl = url;
                    }
                } catch (Throwable ignore) {}
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                try {
                    if (url == null) return;
                    if (url.startsWith("https://haku-gen.github.io/") || url.startsWith("http://127.0.0.1:") || url.startsWith("http://localhost:")) {
                        pageFinishedOk = true;
                        try { webView.removeCallbacks(remoteTimeout); } catch (Throwable ignore) {}
                        try { UiV2Helper.applyWebPadding(view); } catch (Throwable ignore) {}
                    }
                } catch (Throwable ignore) {}
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                try {
                    if (Build.VERSION.SDK_INT >= 23 && !request.isForMainFrame()) return;
                } catch (Throwable ignore) {}
                handleMainFrameError();
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                if (Build.VERSION.SDK_INT < 23) handleMainFrameError();
            }

            @Override
            public boolean onRenderProcessGone(WebView view, android.webkit.RenderProcessGoneDetail detail) {
                // 切后台后系统可能回收 WebView 渲染进程，回来会变黑屏；重建 Activity 并恢复上次聊天/页面。
                try {
                    wasBackgrounded = false;
                    toast("页面渲染进程已恢复，正在回到上次界面…");
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            try { recreate(); } catch (Throwable ignore) {}
                        }
                    });
                    return true;
                } catch (Throwable e) {
                    return false;
                }
            }
        });

        TavernServer.ensure(getApplicationContext());
        // 进入酒馆不弹文件权限窗：默认未连接，由用户手动下载/导入并加载模型
        int port = TavernServer.getPort();
        if (port <= 0) {
            // server bind may still be in progress; retry shortly
            webView.postDelayed(new Runnable() {
                @Override public void run() {
                    startTavernLoad();
                }
            }, 500);
        } else {
            startTavernLoad();
        }
    }

    private boolean storageOk() {
        try {
            if (Build.VERSION.SDK_INT >= 30) return Environment.isExternalStorageManager();
            return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable e) { return false; }
    }

    private void maybeAskStorage(boolean force) {
        if (storageOk()) {
            if (force) toast("已拥有存储访问权限，可以扫描设备上的 GGUF 模型");
            return;
        }
        try {
            SharedPreferences p = getSharedPreferences("tavern_prefs", Context.MODE_PRIVATE);
            if (!force && p.getBoolean("storage_asked", false)) return;
            p.edit().putBoolean("storage_asked", true).apply();
            if (Build.VERSION.SDK_INT >= 30) {
                new AlertDialog.Builder(this)
                        .setTitle("允许自动扫描本地模型")
                        .setMessage("为了自动找到 Download、Documents 等目录里的 .gguf 模型，需要授予「所有文件访问权限」。只在本机扫描，不会上传任何文件。")
                        .setPositiveButton("去授权", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) {
                                try {
                                    Intent i = new Intent("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION");
                                    i.setData(Uri.parse("package:" + getPackageName()));
                                    startActivity(i);
                                } catch (Throwable e) {
                                    try { startActivity(new Intent("android.settings.MANAGE_ALL_FILES_ACCESS_PERMISSION")); } catch (Throwable e2) { toast("无法打开授权页面，请到系统设置手动授予文件访问权限"); }
                                }
                            }
                        })
                        .setNegativeButton("稍后", null)
                        .show();
            } else if (Build.VERSION.SDK_INT >= 23) {
                requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, REQ_STORAGE);
            }
        } catch (Throwable ignore) {}
    }

    @Override
    protected void onPause() {
        wasBackgrounded = true;
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        try { HotRuntime.onForeground(this); } catch (Throwable ignore) {}
        boolean returning = wasBackgrounded;
        wasBackgrounded = false;
        if (returning) recoverWebViewFromBackground();
        // 回到前台后刷新原生桥状态，用户可继续聊天/下载，无需重载页面
        evalJs("window.__tavernEvent && window.__tavernEvent('storageChanged', {granted:" + (storageOk() ? "true" : "false") + "})");
        evalJs("window.dispatchEvent && window.dispatchEvent(new Event('focus'))");
    }

    /** 切后台返回后强制恢复 WebView 绘制：重绑 Surface、补一次重绘与 resize；渲染进程失效时重建并回到上次界面。 */
    private void recoverWebViewFromBackground() {
        final int seq = ++resumeProbeSeq;
        try {
            webView.setBackgroundColor(Color.parseColor("#0B0618"));
            webView.resumeTimers();
            webView.onResume();
            webView.setVisibility(View.INVISIBLE);
            webView.postDelayed(new Runnable() {
                @Override public void run() {
                    if (seq != resumeProbeSeq || webView == null) return;
                    try {
                        webView.setVisibility(View.VISIBLE);
                        webView.requestLayout();
                        webView.invalidate();
                        webView.postInvalidateOnAnimation();
                        webView.evaluateJavascript("(function(){try{window.dispatchEvent(new Event('resize'));window.dispatchEvent(new Event('pageshow'));var d=document.documentElement;if(d){d.style.transform='translateZ(0)';requestAnimationFrame(function(){d.style.transform='';});}}catch(e){}})();", null);
                    } catch (Throwable ignore) {}
                }
            }, 45);
            webView.postDelayed(new Runnable() {
                @Override public void run() {
                    if (seq != resumeProbeSeq || webView == null) return;
                    try {
                        webView.evaluateJavascript("(function(){try{return (document.readyState||'')+'|'+(document.body?document.body.innerText.length:-1)}catch(e){return 'ERR'}})()", new ValueCallback<String>() {
                            @Override public void onReceiveValue(String value) {
                                if (seq != resumeProbeSeq) return;
                                boolean bad = value == null || "null".equals(value) || value.contains("|0") || value.contains("|-1") || value.contains("ERR") || value.contains("undefined");
                                if (bad) {
                                    try {
                                        toast("正在恢复上次界面…");
                                        recreate();
                                    } catch (Throwable ignore) {}
                                }
                            }
                        });
                    } catch (Throwable ignore) {}
                }
            }, 900);
        } catch (Throwable e) {
            try { webView.setVisibility(View.VISIBLE); webView.invalidate(); } catch (Throwable ignore) {}
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_STORAGE) {
            boolean ok = grantResults != null && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (ok) toast("已获得存储权限");
            evalJs("window.__tavernEvent && window.__tavernEvent('storageChanged', {granted:" + (ok ? "true" : "false") + "})");
        } else if (requestCode == REQ_MIC) {
            boolean ok = grantResults != null && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (ok && pendingSpeechStart) {
                pendingSpeechStart = false;
                startVoiceListening();
            } else if (!ok) {
                pendingSpeechStart = false;
                evalJs("window.__tavernEvent && window.__tavernEvent('voiceError', {code:9, message:'没有麦克风权限，无法语音通话'})");
            }
        }
    }

    private void startTavernLoad() {
        try {
            int port = TavernServer.getPort();
            if (port <= 0) {
                webView.postDelayed(new Runnable() {
                    @Override public void run() { startTavernLoad(); }
                }, 250);
                return;
            }
            // 10.9.0：软件内直接加载随包同步的本地酒馆，秒开无黑屏；线上页面与本地使用同一套前端代码。
            loadLocal();
            // 一次性在后台探测 10.8.5 线上 origin 的旧数据并合并到本地 origin（不阻塞页面）
            probeRemoteMigrationOnce(port);
        } catch (Throwable t) {
            loadLocal();
        }
    }

    /** 10.9.0：后台一次性读取 10.8.5 线上域名残留的 localStorage，交给前端仅补齐本地缺失键。 */
    private void probeRemoteMigrationOnce(final int port) {
        try {
            SharedPreferences bp = getSharedPreferences("tavern_bridge", Context.MODE_PRIVATE);
            if (!bp.getBoolean("remote_migrated_v2", false) || bp.getBoolean("local_restored_v3", false)) return;
            final WebView probe = new WebView(this);
            probe.getSettings().setJavaScriptEnabled(true);
            probe.getSettings().setDomStorageEnabled(true);
            probe.setVisibility(View.INVISIBLE);
            final boolean[] done = new boolean[]{false};
            final Runnable finish = new Runnable() {
                @Override public void run() {
                    if (done[0]) return;
                    done[0] = true;
                    try { probe.stopLoading(); probe.destroy(); } catch (Throwable ignore) {}
                }
            };
            probe.setWebViewClient(new WebViewClient() {
                @Override public void onPageFinished(WebView view, String url) {
                    if (done[0]) return;
                    done[0] = true;
                    try {
                        view.evaluateJavascript("(function(){try{var o={};for(var i=0;i<localStorage.length;i++){var k=localStorage.key(i);o[k]=localStorage.getItem(k);}return JSON.stringify(o);}catch(e){return '{}';}})()", new ValueCallback<String>() {
                            @Override public void onReceiveValue(String value) {
                                try {
                                    String json = "{}";
                                    if (value != null && !"null".equals(value)) {
                                        try { json = new org.json.JSONTokener(value).nextValue().toString(); } catch (Throwable ignore) {}
                                    }
                                    getSharedPreferences("tavern_bridge", Context.MODE_PRIVATE).edit()
                                            .putString("remote_pending_ls", json)
                                            .putBoolean("local_restored_v3", true).apply();
                                    evalJs("window.__tavernEvent && window.__tavernEvent('remoteStorageReady', {})");
                                } catch (Throwable ignore) {}
                                try { probe.stopLoading(); probe.destroy(); } catch (Throwable ignore) {}
                            }
                        });
                    } catch (Throwable t) { try { probe.destroy(); } catch (Throwable ignore) {} }
                }
                @Override public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) { finish.run(); }
            });
            String url = "https://haku-gen.github.io/Gay.Pro/llamachat/index.html?probe=remote&v=" + System.currentTimeMillis();
            probe.loadUrl(url);
            webView.postDelayed(finish, 6500);
        } catch (Throwable ignore) {}
    }

    /** 10.8.5：入口直接访问线上酒馆，同时带上本地服务地址，模型接口/终端仍走手机本地。 */
    private void loadRemote(int port) {
        try {
            String localBase = "http://127.0.0.1:" + port;
            String url = "https://haku-gen.github.io/Gay.Pro/llamachat/index.html?mode=" + Uri.encode(initialMode)
                    + "&native=1&v=" + TavernServer.VERSION + "&local=" + Uri.encode(localBase)
                    + "&_=" + System.currentTimeMillis();
            loadSeq++;
            pageFinishedOk = false;
            usingRemote = true;
            pendingRemoteUrl = url;
            webView.loadUrl(url);
            webView.removeCallbacks(remoteTimeout);
            webView.postDelayed(remoteTimeout, 7000);
        } catch (Throwable t) {
            loadLocal();
        }
    }

    /** 首次从本地 origin 切到线上域名时，把旧 origin 的聊天记录/设置迁移到线上 origin（只迁缺失的键，不覆盖已有）。 */
    private void probeLocalStorageThenRemote(final int port) {
        migrationProbeRunning = true;
        try {
            final WebView probe = new WebView(this);
            probe.getSettings().setJavaScriptEnabled(true);
            probe.getSettings().setDomStorageEnabled(true);
            probe.setVisibility(View.INVISIBLE);
            probe.setWebViewClient(new WebViewClient() {
                boolean handled = false;
                @Override public void onPageFinished(WebView view, String url) {
                    if (handled) return;
                    handled = true;
                    try {
                        view.evaluateJavascript("(function(){try{var o={};for(var i=0;i<localStorage.length;i++){var k=localStorage.key(i);o[k]=localStorage.getItem(k);}return JSON.stringify(o);}catch(e){return '{}';}})()", new ValueCallback<String>() {
                            @Override public void onReceiveValue(String value) {
                                try {
                                    String json = "{}";
                                    if (value != null && !"null".equals(value)) {
                                        try { json = new org.json.JSONTokener(value).nextValue().toString(); } catch (Throwable ignore) {}
                                    }
                                    getSharedPreferences("tavern_bridge", Context.MODE_PRIVATE).edit()
                                            .putString("migrated_ls", json)
                                            .putBoolean("remote_migrated_v2", true).apply();
                                } catch (Throwable ignore) {}
                                try { probe.stopLoading(); probe.destroy(); } catch (Throwable ignore) {}
                                migrationProbeRunning = false;
                                loadRemote(port);
                            }
                        });
                    } catch (Throwable t) {
                        try { probe.destroy(); } catch (Throwable ignore) {}
                        migrationProbeRunning = false;
                        loadRemote(port);
                    }
                }
                @Override public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                    if (handled) return;
                    handled = true;
                    try { probe.destroy(); } catch (Throwable ignore) {}
                    migrationProbeRunning = false;
                    getSharedPreferences("tavern_bridge", Context.MODE_PRIVATE).edit().putBoolean("remote_migrated_v2", true).apply();
                    loadRemote(port);
                }
            });
            probe.loadUrl("http://127.0.0.1:" + port + "/?probe=1&v=" + TavernServer.VERSION);
            webView.postDelayed(new Runnable() {
                @Override public void run() {
                    if (!migrationProbeRunning) return;
                    try { probe.stopLoading(); probe.destroy(); } catch (Throwable ignore) {}
                    migrationProbeRunning = false;
                    loadRemote(port);
                }
            }, 3500);
        } catch (Throwable t) {
            migrationProbeRunning = false;
            loadRemote(port);
        }
    }

    private void handleMainFrameError() {
        if (usingRemote) {
            usingRemote = false;
            try { webView.removeCallbacks(remoteTimeout); } catch (Throwable ignore) {}
            toast("在线酒馆访问失败，已自动切回本地内置酒馆");
            loadLocal();
            return;
        }
        showNetworkHelpDialog();
    }

    private void loadLocal() {
        int port = TavernServer.getPort();
        if (port <= 0) {
            showNetworkHelpDialog();
            return;
        }
        usingRemote = false;
        try { webView.removeCallbacks(remoteTimeout); } catch (Throwable ignore) {}
        String url = "http://127.0.0.1:" + port + "/?mode=" + Uri.encode(initialMode) + "&native=1&v=" + TavernServer.VERSION + "&_=" + System.currentTimeMillis();
        webView.loadUrl(url);
    }

    private void showNetworkHelpDialog() {
        try {
            new AlertDialog.Builder(this)
                    .setTitle("页面访问失败")
                    .setMessage("本地聊天服务或远程资源加载失败。\n可以尝试开启内置加速器后重新加载；也可以先在主界面「设置 → 网络加速」里开启。")
                    .setPositiveButton("开启加速器", new android.content.DialogInterface.OnClickListener() {
                        @Override public void onClick(android.content.DialogInterface d, int w) {
                            openAccelerator();
                        }
                    })
                    .setNeutralButton("重新加载", new android.content.DialogInterface.OnClickListener() {
                        @Override public void onClick(android.content.DialogInterface d, int w) {
                            loadLocal();
                        }
                    })
                    .setNegativeButton("取消", null)
                    .show();
        } catch (Throwable ignore) {}
    }

    private void openExternal(String url) {
        // 10.6.7：彻底移除应用内嵌页，外链直接跳转；优先调用设备已安装的浏览器内核。
        try {
            if (url == null) return;
            if (!(url.startsWith("http://") || url.startsWith("https://"))) { openSystemExternal(url); return; }
            if (!SilongDawnUi.openBestBrowser(this, url)) openSystemExternal(url);
        } catch (Throwable e) { toast("无法打开链接：" + e.getMessage()); }
    }

    private void openEmbedded(String url) {
        openExternal(url);
    }

    private void closeEmbedded() {
        // 已移除内嵌浏览器覆盖层，保留空实现兼容旧调用。
    }

    private void closeEmbeddedOrBack() {
        closeEmbedded();
    }

    private void openSystemExternal(String url) {
        try {
            if (url == null) return;
            if (!SilongDawnUi.openBestBrowser(this, url)) {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            }
        } catch (Throwable e) {
            toast("无法打开链接：" + e.getMessage());
        }
    }

    private void openAccelerator() {
        try {
            Intent i = new Intent();
            i.setClassName(this, "silong.gay.MainActivity");
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
            toast("已打开主界面：设置 → 网络加速（默认关闭）");
        } catch (Throwable e) {
            toast("打开加速器失败：" + e.getMessage());
        }
    }

    private void toast(String s) {
        try { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {}
    }

    private void evalJs(final String js) {
        try {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    try { if (webView != null) webView.evaluateJavascript(js, null); } catch (Throwable ignore) {}
                }
            });
        } catch (Throwable ignore) {}
    }

    private static String q(String s) {
        return JSONObject.quote(s == null ? "" : s);
    }

    private static String safeDownloadName(String filename) {
        String safe = filename == null ? "sillang-file" : filename.replaceAll("[\\\\/:*?\"<>|]+", "_");
        return safe.isEmpty() ? "sillang-file" : safe;
    }

    private void closeSaveStream(boolean finalizeUri) {
        try { if (saveStream != null) { saveStream.flush(); saveStream.close(); } } catch (Throwable ignore) {}
        saveStream = null;
        if (finalizeUri && saveUri != null) {
            try {
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.Downloads.IS_PENDING, 0);
                    getContentResolver().update(saveUri, cv, null, null);
                }
            } catch (Throwable ignore) {}
            saveUri = null;
        }
    }

    private void pickModelFile() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, false);
            startActivityForResult(Intent.createChooser(i, "选择本地 GGUF 模型"), REQ_MODEL);
        } catch (Throwable e) {
            toast("打开文件选择器失败：" + e.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_SPEECH_PROMPT) {
            try {
                if (resultCode == RESULT_OK && data != null) {
                    ArrayList<String> list = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                    String text = (list != null && !list.isEmpty()) ? String.valueOf(list.get(0)) : "";
                    if (!text.trim().isEmpty()) {
                        speechErrors = 0;
                        JSONObject o = new JSONObject(); o.put("text", text); o.put("final", true); o.put("engine", "prompt");
                        try { JSONObject b = new JSONObject(); b.put("ok", true); b.put("final", true); b.put("text", text); storeSpeechBridge(b.toString()); } catch (Throwable ignore) {}
                        evalJs("window.__tavernEvent && window.__tavernEvent('voiceResult', " + o.toString() + ")");
                    } else {
                        storeSpeechBridge("{\"ok\":false,\"error\":7,\"message\":\"没有听清，请再说一次\"}");
                        evalJs("window.__tavernEvent && window.__tavernEvent('voiceError', {code:7, message:'没有听清，请再说一次'})");
                    }
                } else {
                    storeSpeechBridge("{\"ok\":false,\"canceled\":true,\"message\":\"已取消语音输入\"}");
                    evalJs("window.__tavernEvent && window.__tavernEvent('voiceError', {code:7, canceled:true, message:'已取消语音输入'})");
                }
            } catch (Throwable t) {
                evalJs("window.__tavernEvent && window.__tavernEvent('voiceError', {code:14, message:" + q(String.valueOf(t.getMessage())) + "})");
            }
            return;
        }
        if (requestCode == REQ_SCREEN) {
            try {
                if (resultCode == RESULT_OK && data != null) {
                    screenShareLastError = "";
                    Intent svc = new Intent(TavernActivity.this, SilongScreenService.class);
                    svc.putExtra("resultCode", resultCode);
                    svc.putExtra("data", data);
                    if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc); else startService(svc);
                    evalJs("window.__tavernEvent && window.__tavernEvent('screenShareState', {active:true})");
                    toast("屏幕共享已开启");
                } else {
                    screenShareLastError = "你取消了系统录屏授权";
                    evalJs("window.__tavernEvent && window.__tavernEvent('screenShareState', {active:false, error:'你取消了系统录屏授权'})");
                }
            } catch (Throwable t) {
                evalJs("window.__tavernEvent && window.__tavernEvent('screenShareState', {active:false, error:" + q(String.valueOf(t.getMessage())) + "})");
            }
            return;
        }
        if (requestCode == REQ_FILE) {
            Uri[] result = null;
            try {
                if (resultCode == RESULT_OK && data != null) {
                    result = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
                }
            } catch (Throwable ignore) {}
            if (filePathCallback != null) {
                try { filePathCallback.onReceiveValue(result); } catch (Throwable ignore) {}
                filePathCallback = null;
            }
            return;
        }
        if (requestCode == REQ_MODEL) {
            if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
            final Uri uri = data.getData();
            toast("正在复制模型到应用目录，请稍候…");
            evalJs("window.__tavernEvent && window.__tavernEvent('modelUploading', {})");
            new Thread(new Runnable() {
                @Override public void run() {
                    try {
                        File dir = LocalModelStore.llmDir(TavernActivity.this);
                        File f = LocalModelStore.copyUri(TavernActivity.this, uri, dir, null, null);
                        if (f == null) throw new RuntimeException("复制失败");
                        String js = "window.__tavernEvent && window.__tavernEvent('modelPicked', {ok:true,name:" + q(f.getName()) + ",size:" + f.length() + "})";
                        evalJs(js);
                    } catch (Throwable e) {
                        String js = "window.__tavernEvent && window.__tavernEvent('modelPicked', {ok:false,error:" + q(String.valueOf(e.getMessage())) + "})";
                        evalJs(js);
                    }
                }
            }, "tavern-copy-model").start();
            return;
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null) {
            webView.evaluateJavascript("(window.__tavernBack && window.__tavernBack()) || false", new ValueCallback<String>() {
                @Override public void onReceiveValue(String value) {
                    if ("true".equals(value)) return;
                    try {
                        if (webView.canGoBack()) { webView.goBack(); return; }
                    } catch (Throwable ignore) {}
                    finish();
                }
            });
            return;
        }
        super.onBackPressed();
    }

    // ================= 11.3.0 语音通话桥：常驻识别器 + 错误恢复 + 系统语音弹窗兜底 =================
    private static void storeSpeechBridge(String json) { speechBridgeResult = json; }
    public static boolean startSpeechFromBridge() {
        final TavernActivity a = sCurrent;
        if (a == null) return false;
        speechBridgeResult = "";
        a.runOnUiThread(new Runnable() { @Override public void run() { a.startVoiceListening(); } });
        return true;
    }
    public static String speechStatusFromBridge() {
        String r = speechBridgeResult;
        if (r != null && !r.isEmpty()) return r;
        return "{\"ok\":true,\"state\":\"idle\",\"active\":false}";
    }
    private boolean hasPromptSpeechActivity() {
        try {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            return i.resolveActivity(getPackageManager()) != null;
        } catch (Throwable t) { return false; }
    }
    private void startPromptSpeech() {
        try {
            speechActive = false;
            resetSpeechRecognizer();
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN");
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "zh-CN");
            i.putExtra(RecognizerIntent.EXTRA_PROMPT, "请说话，巳泷酒馆正在听…");
            i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
            startActivityForResult(i, REQ_SPEECH_PROMPT);
        } catch (Throwable t) {
            evalJs("window.__tavernEvent && window.__tavernEvent('voiceError', {code:13, message:" + q("系统语音识别不可用：" + String.valueOf(t.getMessage())) + "})");
        }
    }
    private void emitSpeechError(int error, String msg) {
        try {
            JSONObject o = new JSONObject();
            o.put("code", error); o.put("message", msg);
            evalJs("window.__tavernEvent && window.__tavernEvent('voiceError', " + o.toString() + ")");
        } catch (Throwable ignore) {}
    }
    private void startVoiceListening() {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                try {
                    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        pendingSpeechStart = true;
                        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
                        return;
                    }
                    if (pendingStartRunnable != null) { speechHandler.removeCallbacks(pendingStartRunnable); pendingStartRunnable = null; }
                    boolean available = false;
                    try { available = SpeechRecognizer.isRecognitionAvailable(TavernActivity.this); } catch (Throwable ignore) {}
                    // 11.3.0：系统没有可用 SpeechRecognizer（部分国产 ROM 没有 Google 语音服务）时，直接用系统语音识别弹窗兜底
                    if (!available && speechErrors >= 1) { startPromptSpeech(); return; }
                    if (!available && !hasPromptSpeechActivity()) {
                        emitSpeechError(13, "本机没有可用的语音识别服务，请安装/启用系统语音服务后再试");
                        return;
                    }
                    if (!available) { startPromptSpeech(); return; }
                    ensureSpeechRecognizer();
                    if (speechRecognizer == null) {
                        if (hasPromptSpeechActivity()) { startPromptSpeech(); return; }
                        emitSpeechError(13, "语音识别初始化失败，请在系统设置里启用语音识别服务");
                        return;
                    }
                    // 不每次销毁重建：先 cancel 再延迟 120ms 重新 start，避免刚 destroy 立刻 create 触发 ERROR_CLIENT / BUSY
                    try { speechRecognizer.cancel(); } catch (Throwable ignore) {}
                    pendingStartRunnable = new Runnable() {
                        @Override public void run() {
                            pendingStartRunnable = null;
                            try {
                                Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN");
                                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "zh-CN");
                                i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
                                i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
                                i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, getPackageName());
                                i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false);
                                try { i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1400L); } catch (Throwable ignore2) {}
                                try { i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 900L); } catch (Throwable ignore2) {}
                                speechActive = true;
                                speechRecognizer.startListening(i);
                            } catch (Throwable t) {
                                speechActive = false;
                                speechErrors++;
                                emitSpeechError(14, "启动语音识别失败：" + String.valueOf(t.getMessage()));
                            }
                        }
                    };
                    speechHandler.postDelayed(pendingStartRunnable, 120L);
                } catch (Throwable t) {
                    speechActive = false;
                    emitSpeechError(14, String.valueOf(t.getMessage()));
                }
            }
        });
    }

    private void ensureSpeechRecognizer() {
        if (speechRecognizer != null) return;
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                try {
                    if (SpeechRecognizer.isOnDeviceRecognitionAvailable(this)) {
                        speechRecognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
                    }
                } catch (Throwable ignore) {}
            }
            if (speechRecognizer == null) speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        } catch (Throwable t) { speechRecognizer = null; }
        if (speechRecognizer == null) return;
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) {
                speechErrors = 0;
                evalJs("window.__tavernEvent && window.__tavernEvent('speechState', {state:'listening'})");
            }
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() {
                evalJs("window.__tavernEvent && window.__tavernEvent('speechState', {state:'thinking'})");
            }
            @Override public void onError(int error) {
                speechActive = false;
                String msg = "语音识别失败（错误 " + error + "）";
                if (error == SpeechRecognizer.ERROR_NO_MATCH) msg = "没有听清，请再说一次";
                else if (error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) msg = "等待说话超时";
                else if (error == SpeechRecognizer.ERROR_AUDIO) msg = "麦克风录音失败";
                else if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) msg = "没有麦克风权限";
                else if (error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) msg = "系统语音识别服务网络错误";
                else if (error == SpeechRecognizer.ERROR_CLIENT) msg = "语音识别已停止";
                // 11.3.0：NO_MATCH/TIMEOUT 不销毁识别器；网络/客户端/音频错误累计 2 次后改用系统语音识别弹窗兜底
                if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    speechErrors = 0;
                    try { JSONObject b = new JSONObject(); b.put("ok", false); b.put("error", error); b.put("message", msg); storeSpeechBridge(b.toString()); } catch (Throwable ignore) {}
                    emitSpeechError(error, msg);
                    return;
                }
                speechErrors++;
                if (speechErrors >= 2 && hasPromptSpeechActivity()) {
                    speechErrors = 0;
                    try { resetSpeechRecognizer(); } catch (Throwable ignore) {}
                    startPromptSpeech();
                    return;
                }
                // 只销毁识别器，下一次 start 重建
                resetSpeechRecognizer();
                try { JSONObject b = new JSONObject(); b.put("ok", false); b.put("error", error); b.put("message", msg); storeSpeechBridge(b.toString()); } catch (Throwable ignore) {}
                emitSpeechError(error, msg);
            }
            @Override public void onResults(Bundle results) {
                speechActive = false; speechErrors = 0;
                try {
                    ArrayList<String> list = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    String text = (list != null && !list.isEmpty()) ? String.valueOf(list.get(0)) : "";
                    JSONObject o = new JSONObject();
                    o.put("text", text); o.put("final", true);
                    try { JSONObject b = new JSONObject(); b.put("ok", true); b.put("final", true); b.put("text", text); storeSpeechBridge(b.toString()); } catch (Throwable ignore) {}
                    evalJs("window.__tavernEvent && window.__tavernEvent('voiceResult', " + o.toString() + ")");
                } catch (Throwable ignore) {}
            }
            @Override public void onPartialResults(Bundle partialResults) {
                try {
                    ArrayList<String> list = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    String text = (list != null && !list.isEmpty()) ? String.valueOf(list.get(0)) : "";
                    if (!text.isEmpty()) {
                        JSONObject o = new JSONObject(); o.put("text", text); o.put("final", false);
                        evalJs("window.__tavernEvent && window.__tavernEvent('voiceResult', " + o.toString() + ")");
                    }
                } catch (Throwable ignore) {}
            }
            @Override public void onEvent(int eventType, Bundle params) {}
        });
    }

    private void resetSpeechRecognizer() {
        try { if (pendingStartRunnable != null) { speechHandler.removeCallbacks(pendingStartRunnable); pendingStartRunnable = null; } } catch (Throwable ignore) {}
        try { if (speechRecognizer != null) { speechRecognizer.cancel(); speechRecognizer.destroy(); } } catch (Throwable ignore) {}
        speechRecognizer = null;
    }

    private void stopVoiceListening() {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                speechActive = false;
                resetSpeechRecognizer();
            }
        });
    }

    // ================= 11.3.0 实时屏幕共享（MediaProjection，可选全屏 / 单应用） =================
    private void startScreenShareFlow(final String mode) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                try {
                    screenShareLastError = "";
                    MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
                    if (mpm == null) {
                        evalJs("window.__tavernEvent && window.__tavernEvent('screenShareState', {active:false, error:'本机系统不支持屏幕共享'})");
                        return;
                    }
                    Intent i;
                    boolean fullOnly = "full".equalsIgnoreCase(String.valueOf(mode));
                    if (Build.VERSION.SDK_INT >= 34 && fullOnly) {
                        try {
                            Class<?> cfgCls = Class.forName("android.media.projection.MediaProjectionConfig");
                            Object cfg = cfgCls.getMethod("createConfigForDefaultDisplay").invoke(null);
                            i = mpm.createScreenCaptureIntent((android.media.projection.MediaProjectionConfig) cfg);
                        } catch (Throwable t) { i = mpm.createScreenCaptureIntent(); }
                    } else {
                        i = mpm.createScreenCaptureIntent();
                    }
                    startActivityForResult(i, REQ_SCREEN);
                } catch (Throwable t) {
                    evalJs("window.__tavernEvent && window.__tavernEvent('screenShareState', {active:false, error:" + q(String.valueOf(t.getMessage())) + "})");
                }
            }
        });
    }
    private void stopScreenShareFlow() {
        screenShareLastError = "";
        try { stopService(new Intent(this, SilongScreenService.class)); } catch (Throwable ignore) {}
    }
    public static boolean requestScreenShareFromBridge(String mode) {
        final TavernActivity a = sCurrent;
        if (a == null) return false;
        a.startScreenShareFlow(mode);
        return true;
    }
    public static boolean stopScreenShareFromBridge() {
        final TavernActivity a = sCurrent;
        if (a == null) return false;
        a.stopScreenShareFlow();
        return true;
    }
    public static boolean screenShareSupported() {
        return Build.VERSION.SDK_INT >= 21;
    }

    private void speakSystemTts(final String text) {
        final String t = text == null ? "" : text.trim();
        if (t.isEmpty()) return;
        runOnUiThread(new Runnable() {
            @Override public void run() {
                try {
                    if (systemTts == null) {
                        pendingSystemTtsText = t;
                        systemTts = new TextToSpeech(TavernActivity.this, new TextToSpeech.OnInitListener() {
                            @Override public void onInit(int status) {
                                systemTtsReady = status == TextToSpeech.SUCCESS;
                                if (systemTtsReady) {
                                    try { systemTts.setLanguage(Locale.SIMPLIFIED_CHINESE); systemTts.setSpeechRate(1.0f); } catch (Throwable ignore) {}
                                    try {
                                        systemTts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                                            @Override public void onStart(String utteranceId) {}
                                            @Override public void onDone(String utteranceId) {
                                                evalJs("window.__tavernEvent && window.__tavernEvent('ttsDone', {ok:true, engine:'system'})");
                                            }
                                            @Override public void onError(String utteranceId) {
                                                evalJs("window.__tavernEvent && window.__tavernEvent('ttsDone', {ok:false, engine:'system'})");
                                            }
                                        });
                                    } catch (Throwable ignore) {}
                                    String pending = pendingSystemTtsText; pendingSystemTtsText = null;
                                    if (pending != null) speakSystemNow(pending);
                                } else {
                                    evalJs("window.__tavernEvent && window.__tavernEvent('ttsDone', {ok:false, engine:'system', message:'系统 TTS 引擎不可用'})");
                                }
                            }
                        });
                    } else if (systemTtsReady) {
                        speakSystemNow(t);
                    } else {
                        pendingSystemTtsText = t;
                    }
                } catch (Throwable e) {
                    evalJs("window.__tavernEvent && window.__tavernEvent('ttsDone', {ok:false, engine:'system', message:" + q(String.valueOf(e.getMessage())) + "})");
                }
            }
        });
    }

    private void speakSystemNow(String t) {
        try {
            systemTts.speak(t.length() > 6000 ? t.substring(0, 6000) : t, TextToSpeech.QUEUE_FLUSH, null, "silong_call_" + System.currentTimeMillis());
        } catch (Throwable e) {
            evalJs("window.__tavernEvent && window.__tavernEvent('ttsDone', {ok:false, engine:'system'})");
        }
    }

    private void stopSystemTts() {
        runOnUiThread(new Runnable() { @Override public void run() {
            try { if (systemTts != null) systemTts.stop(); } catch (Throwable ignore) {}
            pendingSystemTtsText = null;
        }});
    }

    @Override
    protected void onDestroy() {
        resumeProbeSeq++;
        try { if (speechRecognizer != null) { speechRecognizer.destroy(); speechRecognizer = null; } } catch (Throwable ignore) {}
        try { if (systemTts != null) { systemTts.stop(); systemTts.shutdown(); systemTts = null; } } catch (Throwable ignore) {}
        try {
            if (filePathCallback != null) { filePathCallback.onReceiveValue(null); filePathCallback = null; }
        } catch (Throwable ignore) {}
        super.onDestroy();
    }

    public class Bridge {
        @JavascriptInterface
        public String getDeviceInfo() {
            try {
                JSONObject o = new JSONObject();
                o.put("brand", Build.BRAND);
                o.put("manufacturer", Build.MANUFACTURER);
                o.put("model", Build.MODEL);
                o.put("board", Build.BOARD);
                o.put("hardware", Build.HARDWARE);
                try { String abi = Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : ""; o.put("abi", abi); } catch (Throwable ignore) {}
                try {
                    if (Build.VERSION.SDK_INT >= 31) {
                        String sm = "", smd = "";
                        try { Object v = Build.class.getField("SOC_MANUFACTURER").get(null); sm = v == null ? "" : String.valueOf(v); } catch (Throwable ignore) {}
                        try { Object v = Build.class.getField("SOC_MODEL").get(null); smd = v == null ? "" : String.valueOf(v); } catch (Throwable ignore) {}
                        o.put("soc", (sm + " " + smd).trim());
                    }
                } catch (Throwable ignore) {}
                o.put("android", Build.VERSION.RELEASE);
                o.put("sdk", Build.VERSION.SDK_INT);
                o.put("cores", Runtime.getRuntime().availableProcessors());
                o.put("memMax", Runtime.getRuntime().maxMemory());
                try {
                    android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
                    if (am != null) {
                        android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
                        am.getMemoryInfo(mi);
                        o.put("totalMem", mi.totalMem); o.put("availMem", mi.availMem);
                    }
                } catch (Throwable ignore) {}
                o.put("port", TavernServer.getPort());
                o.put("version", TavernServer.VERSION);
                o.put("native", true);
                return o.toString();
            } catch (Throwable e) {
                return "{}";
            }
        }

        @JavascriptInterface
        public boolean getResumeLastPage() {
            try {
                return getSharedPreferences("app_prefs", Context.MODE_PRIVATE).getBoolean("resume_last_page", true);
            } catch (Throwable e) { return true; }
        }

        @JavascriptInterface
        public void setResumeLastPage(boolean last) {
            try {
                getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit().putBoolean("resume_last_page", last).apply();
            } catch (Throwable ignore) {}
        }

        @JavascriptInterface
        public void pickModel() {
            runOnUiThread(new Runnable() { @Override public void run() { pickModelFile(); } });
        }

        @JavascriptInterface
        public void toast(String s) { TavernActivity.this.toast(s); }

        @JavascriptInterface
        public void openMain() {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    try {
                        Intent i = new Intent();
                        i.setClassName(TavernActivity.this, "silong.gay.MainActivity");
                        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                        startActivity(i);
                    } catch (Throwable e) { toast("打开主界面失败：" + e.getMessage()); }
                }
            });
        }

        @JavascriptInterface
        public void openAccelerator() {
            runOnUiThread(new Runnable() { @Override public void run() { TavernActivity.this.openAccelerator(); } });
        }

        @JavascriptInterface
        public void openLive2D() {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    try {
                        Intent i = new Intent();
                        i.setClassName(TavernActivity.this, "silong.gay.MainActivity$Live2DActivity");
                        startActivity(i);
                    } catch (Throwable e) {
                        toast("打开 Live2D 失败：" + e.getMessage());
                    }
                }
            });
        }

        @JavascriptInterface
        public boolean runInTermux(final String command) {
            final String cmd = command == null ? "" : command;
            try {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("tavern-term", cmd));
            } catch (Throwable ignore) {}
            boolean installed = false;
            try { installed = getPackageManager().getLaunchIntentForPackage("com.termux") != null; } catch (Throwable ignore) {}
            final boolean hasTermux = installed;
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    if (hasTermux) {
                        try {
                            Intent i = new Intent("com.termux.RUN_COMMAND");
                            i.setPackage("com.termux");
                            i.putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/sh");
                            i.putExtra("com.termux.RUN_COMMAND_ARGUMENTS", new String[]{"-c", cmd});
                            i.putExtra("com.termux.RUN_COMMAND_WORKDIR", "/sdcard");
                            i.putExtra("com.termux.RUN_COMMAND_BACKGROUND", false);
                            i.putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0");
                            startActivity(i);
                            toast("已发送到 Termux 执行；若 Termux 未开启外部调用，命令已复制，请粘贴执行");
                            return;
                        } catch (Throwable ignore) {}
                        try {
                            Intent launch = getPackageManager().getLaunchIntentForPackage("com.termux");
                            if (launch != null) {
                                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(launch);
                            }
                        } catch (Throwable ignore) {}
                        toast("已打开 Termux，启动命令已复制，请粘贴执行");
                    } else {
                        toast("未检测到 Termux：启动命令已复制，请粘贴到终端执行");
                    }
                }
            });
            return hasTermux;
        }

        @JavascriptInterface
        public boolean hasStoragePermission() {
            return storageOk();
        }

        @JavascriptInterface
        public void requestStoragePermission() {
            runOnUiThread(new Runnable() { @Override public void run() { maybeAskStorage(true); } });
        }

        @JavascriptInterface
        public void openExternal(String url) {
            try { if (url != null && (url.startsWith("http://") || url.startsWith("https://"))) openExternal(url); } catch (Throwable ignore) {}
        }

        @JavascriptInterface
        public void shareText(String text) {
            try {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, text == null ? "" : text);
                startActivity(Intent.createChooser(i, "分享"));
            } catch (Throwable ignore) {}
        }

        @JavascriptInterface
        public void copyText(String text) {
            try {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("tavern", text == null ? "" : text));
                toast("已复制");
            } catch (Throwable ignore) {}
        }

        @JavascriptInterface
        public String getMigratedLocalStorage() {
            try {
                return getSharedPreferences("tavern_bridge", Context.MODE_PRIVATE).getString("migrated_ls", "");
            } catch (Throwable t) { return ""; }
        }

        @JavascriptInterface
        public void clearMigratedLocalStorage() {
            try {
                getSharedPreferences("tavern_bridge", Context.MODE_PRIVATE).edit().remove("migrated_ls").apply();
            } catch (Throwable ignore) {}
        }

        @JavascriptInterface
        public void vibrate(int ms) {
            try {
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (v != null) v.vibrate(Math.max(10, Math.min(800, ms)));
            } catch (Throwable ignore) {}
        }

        @JavascriptInterface
        public String getSavedApiConfig() {
            try {
                SharedPreferences p = getSharedPreferences("silong_ai_core", Context.MODE_PRIVATE);
                JSONObject o = new JSONObject();
                o.put("api_base", p.getString("base_url", ""));
                o.put("api_key", p.getString("api_key", ""));
                o.put("api_model", p.getString("model", "deepseek-chat"));
                o.put("system_prompt", p.getString("system_prompt", ""));
                return o.toString();
            } catch (Throwable e) { return "{}"; }
        }

        @JavascriptInterface
        public void saveApiConfig(String base, String key, String model) {
            try {
                SharedPreferences.Editor e = getSharedPreferences("silong_ai_core", Context.MODE_PRIVATE).edit();
                e.putString("base_url", base == null ? "" : base);
                e.putString("api_key", key == null ? "" : key);
                e.putString("model", model == null ? "" : model);
                e.apply();
            } catch (Throwable ignore) {}
        }

        @JavascriptInterface
        public boolean setMode(String mode) {
            final String m = "smart".equals(mode) ? "smart" : "native";
            try {
                getSharedPreferences("hg_mode", Context.MODE_PRIVATE).edit()
                        .putString("mode", m).putBoolean("asked", true).apply();
                if ("native".equals(m)) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            try {
                                Intent i = new Intent();
                                i.setClassName(TavernActivity.this, "silong.gay.MainActivity");
                                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                                startActivity(i);
                                finish();
                            } catch (Throwable ignore) {}
                        }
                    });
                }
                return true;
            } catch (Throwable e) { return false; }
        }

        @JavascriptInterface
        public String ttsVoices() {
            try {
                String[] keys = new String[]{"brian", "yunjhe", "yunxi", "yunjian", "yunyang", "yunxia", "wanlung", "andrew", "william"};
                String[] labels = new String[]{"布莱恩 · 温和男声（默认）", "云哲 · 台湾国语男声", "云希 · 大陆国语男声", "云健 · 沉稳男声", "云扬 · 新闻男声", "云夏 · 清朗男声", "云龙 · 粤语男声", "Andrew · 英语男声", "William · 英语男声"};
                org.json.JSONArray arr = new org.json.JSONArray();
                for (int i = 0; i < keys.length; i++) {
                    org.json.JSONObject o = new org.json.JSONObject();
                    o.put("key", keys[i]); o.put("label", labels[i]);
                    arr.put(o);
                }
                return arr.toString();
            } catch (Throwable e) { return "[]"; }
        }

        @JavascriptInterface
        public void ttsSpeak(final String text, final String voiceKey) {
            try {
                final String t = text == null ? "" : text.trim();
                if (t.isEmpty()) return;
                final String key = (voiceKey == null || voiceKey.isEmpty()) ? "brian" : voiceKey;
                EdgeTtsCore.Preset preset = EdgeTtsClient.byKey(key);
                if (preset == null) preset = EdgeTtsClient.byKey("brian");
                EdgeTtsClient.play(TavernActivity.this, t.length() > 1800 ? t.substring(0, 1800) : t, preset, 1.0f, new EdgeTtsClient.Listener() {
                    @Override public void onDone(final boolean ok, final String msg) {
                        runOnUiThread(new Runnable() { @Override public void run() {
                            try {
                                JSONObject o = new JSONObject();
                                o.put("ok", ok); o.put("msg", msg == null ? "" : msg); o.put("voice", key);
                                evalJs("window.__tavernEvent && window.__tavernEvent('ttsDone', " + o.toString() + ")");
                            } catch (Throwable ignore) {}
                        }});
                    }
                });
            } catch (Throwable e) {
                try { toast("朗读失败：" + e.getMessage()); } catch (Throwable ignore) {}
            }
        }

        @JavascriptInterface
        public void ttsSpeakLocal(final String text, final String modelId) {
            try {
                final String t = text == null ? "" : text.trim();
                if (t.isEmpty()) return;
                final String id = (modelId == null || modelId.isEmpty()) ? "" : modelId;
                if (id.isEmpty()) { toast("本地 TTS 模型为空"); return; }
                if (localTts == null) localTts = new silong.gay.LocalTts();
                try { EdgeTtsClient.stop(); } catch (Throwable ignore) {}
                localTts.speak(TavernActivity.this, t.length() > 1500 ? t.substring(0, 1500) : t, id, "tavern_" + System.currentTimeMillis(), 1.0f, new silong.gay.LocalTts.Listener() {
                    @Override public void onDone(final boolean ok, final String msg) {
                        runOnUiThread(new Runnable() { @Override public void run() {
                            try {
                                JSONObject o = new JSONObject();
                                o.put("ok", ok); o.put("msg", msg == null ? "" : msg); o.put("voice", "local:" + id); o.put("local", true);
                                evalJs("window.__tavernEvent && window.__tavernEvent('ttsDone', " + o.toString() + ")");
                            } catch (Throwable ignore) {}
                        }});
                    }
                });
            } catch (Throwable e) { try { toast("本地朗读失败：" + e.getMessage()); } catch (Throwable ignore) {} }
        }

        @JavascriptInterface
        public void ttsStop() { try { EdgeTtsClient.stop(); } catch (Throwable ignore) {} try { if (localTts != null) localTts.stop(); } catch (Throwable ignore) {} }

        @JavascriptInterface
        public boolean ttsPlaying() { try { return EdgeTtsClient.isPlaying(); } catch (Throwable e) { return false; } }

        @JavascriptInterface
        public String getBridgeStatus() {
            try {
                JSONObject o = new JSONObject();
                int p = TavernServer.getPort();
                o.put("native", true);
                o.put("bridge", "native");
                o.put("port", p);
                o.put("apiBase", p > 0 ? "http://127.0.0.1:" + p + "/v1" : "");
                o.put("appVersion", TavernServer.VERSION);
                o.put("webVersion", TavernServer.WEB_VERSION);
                return o.toString();
            } catch (Throwable e) { return "{}"; }
        }

        @JavascriptInterface
        public boolean beginSaveFile(String filename, String mime) {
            try {
                closeSaveStream(false);
                saveUri = null;
                String safe = safeDownloadName(filename);
                String m = (mime == null || mime.isEmpty()) ? "application/octet-stream" : mime;
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.Downloads.DISPLAY_NAME, safe);
                    cv.put(MediaStore.Downloads.MIME_TYPE, m);
                    cv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SillangTavern");
                    cv.put(MediaStore.Downloads.IS_PENDING, 1);
                    Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                    if (uri == null) throw new RuntimeException("无法创建下载文件");
                    java.io.OutputStream os = getContentResolver().openOutputStream(uri);
                    if (os == null) throw new RuntimeException("无法打开下载文件");
                    saveUri = uri;
                    saveStream = os;
                    saveDisplayPath = "下载/SillangTavern/" + safe;
                    return true;
                }
                File dir = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "SillangTavern");
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, safe);
                saveStream = new java.io.FileOutputStream(f);
                saveDisplayPath = f.getAbsolutePath();
                return true;
            } catch (Throwable e) {
                closeSaveStream(false);
                toast("创建本地文件失败：" + e.getMessage());
                return false;
            }
        }

        @JavascriptInterface
        public boolean appendBase64File(String base64) {
            try {
                if (saveStream == null || base64 == null) return false;
                byte[] data = Base64.decode(base64, Base64.DEFAULT);
                saveStream.write(data);
                return true;
            } catch (Throwable e) {
                return false;
            }
        }

        @JavascriptInterface
        public String finishSaveFile() {
            try {
                closeSaveStream(true);
                if (saveDisplayPath != null && !saveDisplayPath.isEmpty()) {
                    toast("模型已保存到本地：" + saveDisplayPath);
                }
                return saveDisplayPath == null ? "" : saveDisplayPath;
            } catch (Throwable e) {
                return "";
            }
        }

        @JavascriptInterface
        public String saveBase64File(String filename, String mime, String base64) {
            try {
                if (base64 == null || base64.isEmpty()) return "";
                String safe = filename == null ? "sillang-file" : filename.replaceAll("[\\\\/:*?\"<>|]+", "_");
                if (safe.isEmpty()) safe = "sillang-file";
                String m = (mime == null || mime.isEmpty()) ? "application/octet-stream" : mime;
                byte[] data = Base64.decode(base64, Base64.DEFAULT);
                if (Build.VERSION.SDK_INT >= 29) {
                    try {
                        ContentValues cv = new ContentValues();
                        cv.put(MediaStore.Downloads.DISPLAY_NAME, safe);
                        cv.put(MediaStore.Downloads.MIME_TYPE, m);
                        cv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SillangTavern");
                        cv.put(MediaStore.Downloads.IS_PENDING, 1);
                        Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                        if (uri != null) {
                            java.io.OutputStream os = getContentResolver().openOutputStream(uri);
                            if (os != null) { os.write(data); os.flush(); os.close(); }
                            cv.clear();
                            cv.put(MediaStore.Downloads.IS_PENDING, 0);
                            getContentResolver().update(uri, cv, null, null);
                            toast("已保存到 下载/SillangTavern/" + safe);
                            return "Download/SillangTavern/" + safe;
                        }
                    } catch (Throwable ignore) {}
                }
                File dir = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "SillangTavern");
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, safe);
                java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
                fos.write(data); fos.flush(); fos.close();
                toast("已保存到 " + f.getAbsolutePath());
                return f.getAbsolutePath();
            } catch (Throwable e) {
                toast("保存文件失败：" + e.getMessage());
                return "";
            }
        }

        @JavascriptInterface
        public String getRemoteLocalStorage() {
            try { return getSharedPreferences("tavern_bridge", Context.MODE_PRIVATE).getString("remote_pending_ls", ""); }
            catch (Throwable t) { return ""; }
        }

        @JavascriptInterface
        public void clearRemoteLocalStorage() {
            try { getSharedPreferences("tavern_bridge", Context.MODE_PRIVATE).edit().remove("remote_pending_ls").apply(); }
            catch (Throwable ignore) {}
        }

        @JavascriptInterface
        public String deviceAction(String json) {
            try { return SilongAgentBridge.deviceAction(TavernActivity.this, json); }
            catch (Throwable t) { return "{\"ok\":false,\"error\":\"device bridge error\"}"; }
        }

        @JavascriptInterface
        public String fileAction(String json) {
            try { return SilongAgentBridge.fileAction(TavernActivity.this, json); }
            catch (Throwable t) { return "{\"ok\":false,\"error\":\"file bridge error\"}"; }
        }

        @JavascriptInterface
        public boolean isAccessibilityEnabled() { return SilongControlService.isEnabledOrReady(TavernActivity.this); }

        @JavascriptInterface
        public void openAccessibilitySettings() {
            runOnUiThread(new Runnable() { @Override public void run() {
                try {
                    Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Throwable t) { toast("打开无障碍设置失败：" + t.getMessage()); }
            }});
        }

        @JavascriptInterface
        public void requestIgnoreBatteryOptimization() {
            runOnUiThread(new Runnable() { @Override public void run() {
                try {
                    Intent i;
                    if (Build.VERSION.SDK_INT >= 23) {
                        i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()));
                    } else i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Throwable t) {
                    try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
                    catch (Throwable t2) { toast("打开电池优化设置失败：" + t2.getMessage()); }
                }
            }});
        }

        @JavascriptInterface
        public void openUnknownSourcesSettings() {
            runOnUiThread(new Runnable() { @Override public void run() {
                try {
                    Intent i;
                    if (Build.VERSION.SDK_INT >= 26) {
                        i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()));
                    } else i = new Intent(Settings.ACTION_SECURITY_SETTINGS);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Throwable t) { toast("打开安装权限设置失败：" + t.getMessage()); }
            }});
        }

        @JavascriptInterface
        public boolean speechAvailable() {
            try { return SpeechRecognizer.isRecognitionAvailable(TavernActivity.this); } catch (Throwable t) { return false; }
        }

        @JavascriptInterface
        public void speechStart() {
            runOnUiThread(new Runnable() { @Override public void run() { startVoiceListening(); } });
        }

        @JavascriptInterface
        public void speechStop() { stopVoiceListening(); }

        @JavascriptInterface
        public void systemTtsSpeak(String text) { speakSystemTts(text); }

        @JavascriptInterface
        public void systemTtsStop() { stopSystemTts(); }

        @JavascriptInterface
        public void setKv(String key, String value) {
            try {
                if (key == null || key.isEmpty()) return;
                getSharedPreferences("tavern_kv", Context.MODE_PRIVATE).edit().putString(key, value == null ? "" : value).apply();
            } catch (Throwable ignore) {}
        }
        @JavascriptInterface
        public void removeKv(String key) {
            try { if (key != null) getSharedPreferences("tavern_kv", Context.MODE_PRIVATE).edit().remove(key).apply(); } catch (Throwable ignore) {}
        }
        @JavascriptInterface
        public String getKvAll() {
            try { return new JSONObject(getSharedPreferences("tavern_kv", Context.MODE_PRIVATE).getAll()).toString(); }
            catch (Throwable t) { return "{}"; }
        }
        @JavascriptInterface
        public void saveBackupSnapshot(String json) {
            try {
                if (json == null || json.length() < 10) return;
                File f = new File(getFilesDir(), "tavern_backup_latest.json");
                File tmp = new File(getFilesDir(), "tavern_backup_latest.tmp");
                java.io.FileOutputStream fos = new java.io.FileOutputStream(tmp);
                fos.write(json.getBytes("UTF-8")); fos.flush(); fos.close();
                if (f.exists()) f.delete();
                tmp.renameTo(f);
            } catch (Throwable ignore) {}
        }
        @JavascriptInterface
        public String loadBackupSnapshot() {
            try {
                File f = new File(getFilesDir(), "tavern_backup_latest.json");
                if (!f.exists() || f.length() <= 0 || f.length() > 80L * 1024L * 1024L) return "";
                java.io.FileInputStream fis = new java.io.FileInputStream(f);
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192]; int n;
                while ((n = fis.read(buf)) > 0) bos.write(buf, 0, n);
                fis.close();
                return new String(bos.toByteArray(), "UTF-8");
            } catch (Throwable t) { return ""; }
        }
        @JavascriptInterface
        public String webFetch(String url) {
            try { return SilongAgentBridge.webFetch(url); } catch (Throwable t) { return "{\"ok\":false,\"error\":\"web fetch error\"}"; }
        }
        @JavascriptInterface
        public void screenShareStart(String mode) {
            try { startScreenShareFlow(mode == null ? "full" : mode); }
            catch (Throwable t) { evalJs("window.__tavernEvent && window.__tavernEvent('screenShareState', {active:false, error:" + q(String.valueOf(t.getMessage())) + "})"); }
        }
        @JavascriptInterface
        public void screenShareStop() { stopScreenShareFlow(); }
        @JavascriptInterface
        public String screenShareStatus() {
            try {
                String st = SilongScreenService.statusJson();
                org.json.JSONObject o = new org.json.JSONObject(st);
                if (!o.optBoolean("active", false) && !o.optBoolean("running", false)) {
                    String err = screenShareLastError;
                    if ((err == null || err.isEmpty()) && SilongScreenService.lastError() != null) err = SilongScreenService.lastError();
                    if (err != null && !err.isEmpty()) o.put("error", err);
                }
                return o.toString();
            } catch (Throwable t) { return SilongScreenService.statusJson(); }
        }

        @JavascriptInterface
        public void finishActivity() {
            runOnUiThread(new Runnable() { @Override public void run() { finish(); } });
        }
    }
}