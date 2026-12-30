package silong.gay;

/** 内核门面：设置/底栏/弹窗等原生 UI 业务逻辑在可热更 DEX（silong.hot.UiV2Helper）。 */
public final class UiV2Helper {
    private UiV2Helper() {}
    public static void afterDownloadDialog(android.app.Activity a0, android.app.Dialog a1) { HotRuntime.callStatic("UiV2Helper", "afterDownloadDialog", a0, a1); }
    public static void afterMainCreate(android.app.Activity a0) { HotRuntime.callStatic("UiV2Helper", "afterMainCreate", a0); }
    public static void afterSettingsDialog(android.app.Activity a0, android.app.Dialog a1) { HotRuntime.callStatic("UiV2Helper", "afterSettingsDialog", a0, a1); }
    public static void afterTabManager(android.app.Activity a0, android.app.Dialog a1) { HotRuntime.callStatic("UiV2Helper", "afterTabManager", a0, a1); }
    public static void afterToolPanel(android.app.Activity a0, android.app.Dialog a1) { HotRuntime.callStatic("UiV2Helper", "afterToolPanel", a0, a1); }
    public static void captureTabPreviewNow(java.lang.Object a0, java.lang.Object a1) { HotRuntime.callStatic("UiV2Helper", "captureTabPreviewNow", a0, a1); }
    public static android.widget.LinearLayout createNavBar(android.app.Activity a0) { return (android.widget.LinearLayout) HotRuntime.callStatic("UiV2Helper", "createNavBar", a0); }
    public static void injectEnhancements(android.webkit.WebView a0, java.lang.String a1) { HotRuntime.callStatic("UiV2Helper", "injectEnhancements", a0, a1); }
    public static android.webkit.WebResourceResponse interceptHome(android.webkit.WebView a0, android.webkit.WebResourceRequest a1) { return (android.webkit.WebResourceResponse) HotRuntime.callStatic("UiV2Helper", "interceptHome", a0, a1); }
    public static android.webkit.WebResourceResponse interceptHomeUrl(android.webkit.WebView a0, java.lang.String a1) { return (android.webkit.WebResourceResponse) HotRuntime.callStatic("UiV2Helper", "interceptHomeUrl", a0, a1); }
    public static android.webkit.WebResourceResponse interceptMainFrame(android.webkit.WebView a0, android.webkit.WebResourceRequest a1) { return (android.webkit.WebResourceResponse) HotRuntime.callStatic("UiV2Helper", "interceptMainFrame", a0, a1); }
    public static boolean isExtraBlockedHost(java.lang.String a0) { return (Boolean) HotRuntime.callStatic("UiV2Helper", "isExtraBlockedHost", a0); }
    public static void onMainPause(android.app.Activity a0) { HotRuntime.callStatic("UiV2Helper", "onMainPause", a0); }
    public static void onMainResume(android.app.Activity a0) { HotRuntime.callStatic("UiV2Helper", "onMainResume", a0); }
    public static void onPageStarted(android.webkit.WebView a0, java.lang.String a1) { HotRuntime.callStatic("UiV2Helper", "onPageStarted", a0, a1); }
    public static void prepareWebView(android.webkit.WebView a0, android.app.Activity a1) { HotRuntime.callStatic("UiV2Helper", "prepareWebView", a0, a1); }
    public static void restoreInitialScroll(android.app.Activity a0) { HotRuntime.callStatic("UiV2Helper", "restoreInitialScroll", a0); }
    public static void applyWebPadding(android.webkit.WebView a0) { HotRuntime.callStatic("JellyNavBar", "applyWebPadding", a0); }
    public static void styleVioletDialog(android.app.Dialog a0) { HotRuntime.callStatic("UiV2Helper", "styleVioletDialog", a0); }
    public static android.widget.LinearLayout createTavernNavBar(android.app.Activity a0) { return (android.widget.LinearLayout) HotRuntime.callStatic("UiV2Helper", "createTavernNavBar", a0); }
    public static android.widget.LinearLayout createTerminalNavBar(android.app.Activity a0) { return (android.widget.LinearLayout) HotRuntime.callStatic("UiV2Helper", "createTerminalNavBar", a0); }
    public static void openInternalPage(android.app.Activity a0, java.lang.String a1) { HotRuntime.callStatic("UiV2Helper", "openInternalPage", a0, a1); }
    public static android.webkit.WebResourceResponse interceptMainFrameUrl(android.webkit.WebView a0, String a1) { return (android.webkit.WebResourceResponse) HotRuntime.callStatic("UiV2Helper", "interceptMainFrameUrl", a0, a1); }
}
