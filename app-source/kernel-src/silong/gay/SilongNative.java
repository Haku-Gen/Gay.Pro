package silong.gay;

import android.app.Activity;
import android.webkit.JavascriptInterface;

/**
 * 内核门面：JSBridge 白名单方法（原业务实现与新增超分接口在可热更 DEX silong.hot.SilongNative）。
 * 门面只持有 Activity，每次调用都通过 HotRuntime 取当前激活版本实例，DEX 切换后无需重启即可生效。
 */
public final class SilongNative {
    private final Activity act;

    public SilongNative(Activity a) { this.act = a; }

    private Object impl() {
        return HotRuntime.getOrCreateInstance("SilongNative", new Class[]{Activity.class},
                new Object[]{act}, this, act);
    }

    private Object call(String method, Object... args) {
        return HotRuntime.callInstance(impl(), method, args);
    }

    @JavascriptInterface public String startLanHub() { return (String) call("startLanHub"); }
    @JavascriptInterface public String getLanInfo() { return (String) call("getLanInfo"); }
    @JavascriptInterface public String stopLanHub() { return (String) call("stopLanHub"); }
    @JavascriptInterface public String discoverPeers(String timeoutMs) { return (String) call("discoverPeers", timeoutMs); }
    @JavascriptInterface public void openAccessibilitySettings() { call("openAccessibilitySettings"); }
    @JavascriptInterface public boolean isAccessibilityEnabled() { return (Boolean) call("isAccessibilityEnabled"); }
    @JavascriptInterface public void openExternal(String url) { call("openExternal", url); }
    @JavascriptInterface public String setSecurity(String json) { return (String) call("setSecurity", json); }
    @JavascriptInterface public String getSecurity() { return (String) call("getSecurity"); }
    @JavascriptInterface public String uploadBase64(String url, String name, String base64, String code) { return (String) call("uploadBase64", url, name, base64, code); }
    @JavascriptInterface public String httpPutBase64(String url, String headersJson, String base64) { return (String) call("httpPutBase64", url, headersJson, base64); }
    @JavascriptInterface public String saveTextFile(String name, String text) { return (String) call("saveTextFile", name, text); }
    @JavascriptInterface public String fetchBase64(String url) { return (String) call("fetchBase64", url); }
    @JavascriptInterface public String downloadUrl(String url, String name, String extra) { return (String) call("downloadUrl", url, name, extra); }
    @JavascriptInterface public void openNativeSettings() { call("openNativeSettings"); }
    @JavascriptInterface public String getDownloadConfig() { return (String) call("getDownloadConfig"); }
    @JavascriptInterface public String setDownloadConfig(String json) { return (String) call("setDownloadConfig", json); }
    @JavascriptInterface public void showToast(String msg) { call("showToast", msg); }
    @JavascriptInterface public String nativeDownloadStart(String url, String name) { return (String) call("nativeDownloadStart", url, name); }
    @JavascriptInterface public String nativeDownloadList() { return (String) call("nativeDownloadList"); }
    @JavascriptInterface public String nativeDownloadAction(String id, String action) { return (String) call("nativeDownloadAction", id, action); }

    // ---- 网盘直链解析 / 多线程下载（夸克、UC、直链）----
    @JavascriptInterface public String panParse(String input, String passcode, String pdirFid) { return (String) call("panParse", input, passcode, pdirFid); }
    @JavascriptInterface public String panDownload(String input, String passcode, String pdirFid, String fid, String token, String name) { return (String) call("panDownload", input, passcode, pdirFid, fid, token, name); }
    @JavascriptInterface public String panDirectDownload(String url, String name) { return (String) call("panDirectDownload", url, name); }
    @JavascriptInterface public String panLogin(String kind) { return (String) call("panLogin", kind); }
    @JavascriptInterface public String panAuthStatus() { return (String) call("panAuthStatus"); }
    @JavascriptInterface public String panLogout(String kind) { return (String) call("panLogout", kind); }
    @JavascriptInterface public String getLlmConfig() { return (String) call("getLlmConfig"); }
    @JavascriptInterface public String setLlmConfig(String json) { return (String) call("setLlmConfig", json); }

    // ---- 超分辨率原生 AI 引擎（图片 + 视频，模型按需下载） ----
    @JavascriptInterface public String srModels() { return (String) call("srModels"); }
    @JavascriptInterface public String srDownloadModel(String key) { return (String) call("srDownloadModel", key); }
    @JavascriptInterface public String srUploadBegin(String name, long size) { return (String) call("srUploadBegin", name, size); }
    @JavascriptInterface public String srUploadChunk(String id, String base64) { return (String) call("srUploadChunk", id, base64); }
    @JavascriptInterface public String srUploadEnd(String id) { return (String) call("srUploadEnd", id); }
    @JavascriptInterface public String srStartJob(String uploadId, String name, String paramsJson) { return (String) call("srStartJob", uploadId, name, paramsJson); }
    @JavascriptInterface public String srStartUrl(String url, String name, String paramsJson) { return (String) call("srStartUrl", url, name, paramsJson); }
    @JavascriptInterface public String srJobStatus(String jobId) { return (String) call("srJobStatus", jobId); }
    @JavascriptInterface public String srPauseJob(String jobId, boolean paused) { return (String) call("srPauseJob", jobId, paused); }
    @JavascriptInterface public String srCancelJob(String jobId) { return (String) call("srCancelJob", jobId); }
    @JavascriptInterface public String srExportResult(String jobId) { return (String) call("srExportResult", jobId); }
    @JavascriptInterface public String srReadResultBase64(String jobId) { return (String) call("srReadResultBase64", jobId); }

    // ---- 热更新内核（网页 ui.zip + 原生 DEX 模块） ----
    @JavascriptInterface public String hotStatus() { return HotRuntime.statusJson(act); }
    @JavascriptInterface public void hotSync() { HotRuntime.checkNow(act, true); }
}