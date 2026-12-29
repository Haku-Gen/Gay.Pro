package silong.hot;
import silong.gay.*;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * 10.3.0 网络增强核心：
 *  - 解除 WebView 的全部混合内容 / 文件访问 / 第三方 Cookie 限制
 *  - 原生桥接实现 fetch / XMLHttpRequest 跨域绕过（请求由 Java 网络栈发出，不经过浏览器 CORS 校验）
 *  - 主文档 HTML 头部注入 CORS shim 与广告过滤 CSS（脚本执行前即生效）
 *  - 内置 300+ 常见广告 / 追踪域名 + 增强 Cosmetic 规则，离线立即可用
 */
public final class SilongBoost {
    private SilongBoost() {}

    private static final Set<String> EXTRA_HOSTS = new HashSet<String>();
    private static final Set<WebView> PREPARED = Collections.newSetFromMap(new WeakHashMap<WebView, Boolean>());
    private static final ExecutorService EXEC = Executors.newFixedThreadPool(4);

    private static final String[] EXTRA_HOST_ARRAY = new String[]{
            // Google / 全球头部广告与追踪
            "doubleclick.net", "googlesyndication.com", "googleadservices.com", "googleads.g.doubleclick.net",
            "pagead2.googlesyndication.com", "tpc.googlesyndication.com", "adservice.google.com",
            "adsafeprotected.com", "googletagservices.com", "googletagmanager.com",
            "google-analytics.com", "analytics.google.com", "ssl.google-analytics.com",
            "googletagmanager.com/gtm.js", "stats.g.doubleclick.net", "ad.doubleclick.net",
            "2mdn.net", "admob.com", "adsense.com", "adsensecustomsearchads.com", "ampproject.org/v0/amp-ad-",
            // 程序化广告交易平台 / DSP / SSP / DMP
            "adnxs.com", "adsrvr.org", "amazon-adsystem.com", "assoc-amazon.com", "casalemedia.com",
            "criteo.com", "criteo.net", "rubiconproject.com", "pubmatic.com", "openx.net", "openx.com",
            "smartadserver.com", "33across.com", "sharethrough.com", "sizmek.com", "adform.net",
            "media.net", "bidswitch.net", "contextweb.com", "indexww.com", "rtbhouse.com", "bidr.io",
            "lijit.com", "sovrn.com", "gumgum.com", "districtm.io", "adpushup.com", "ezoic.net",
            "mediavine.com", "viant.com", "yieldmanager.com", "advertising.com", "atwola.com",
            "yieldmo.com", "spotx.tv", "spotxchange.com", "freewheel.tv", "beachfront.com",
            "loopme.me", "smaato.net", "inmobi.com", "adcolony.com", "applovin.com", "applvn.com",
            "unityads.unity3d.com", "vungle.com", "chartboost.com", "mopub.com", "tapjoy.com",
            "supersonicads.com", "ironsrc.com", "fyber.com", "startapp.com", "startappservice.com",
            "flurry.com", "appsflyer.com", "adjust.com", "adjust.io", "branch.io", "kochava.com",
            "singular.net", "mixpanel.com", "segment.io", "amplitude.com", "talkingdata.com",
            "talkingdata.net", "growingio.com", "umeng.com", "umengcloud.com", "cnzz.com",
            "flashtalking.com", "serving-sys.com", "doubleverify.com", "moatads.com", "integralads.com",
            "teads.tv", "springserve.com", "innovid.com", "tremorhub.com", "adroll.com",
            "quantserve.com", "scorecardresearch.com", "comscore.com", "imrworldwide.com", "krxd.net",
            "bluekai.com", "demdex.net", "omtrdc.net", "2o7.net", "everesttech.net", "adobedtm.com",
            "adtechus.com", "adtech.de", "neuro-id.com", "permutive.com", "lotame.com", "zeotap.com",
            "id5-sync.com", "crwdcntrl.net", "rlcdn.com", "agkn.com", "mathtag.com", "tapad.com",
            "adsymptotic.com", "turn.com", "thetradedesk.com", "ttd.com", "adzerk.net", "adzerk.com",
            // 内容推荐 / 原生广告
            "taboola.com", "outbrain.com", "mgid.com", "zergnet.com", "revcontent.com", "content.ad",
            "dable.io", "ligatus.com", "plista.com", "adblade.com", "infolinks.com", "intellitxt.com",
            "kontera.com", "vibrantmedia.com", "nativo.com", "polar.me", "powerlinks.com",
            // 弹窗 / Popunder / 恶意跳转广告联盟
            "popads.net", "popcash.net", "propellerads.com", "propellerclick.com", "onclickads.net",
            "adsterra.com", "exoclick.com", "exosrv.com", "juicyads.com", "trafficjunky.net",
            "trafficfactory.biz", "trafficstars.com", "hilltopads.net", "adcash.com", "clickadu.com",
            "a-ads.com", "cointraffic.io", "popunder.ru", "adskeeper.com", "adbooth.com", "adglare.net",
            "adreactor.com", "adsupply.com", "adsupplyads.com", "adtelligent.com", "adxpansion.com",
            "bidvertiser.com", "clicksor.com", "clixgalore.com", "cpmstar.com", "displayadsmedia.com",
            "ero-advertising.com", "etraffic.com", "fastclick.net", "focalex.com", "leadbolt.com",
            "linkbucks.com", "mediaplex.com", "mimoto.com", "mydas.mobi", "paypopup.com", "pointroll.com",
            "revenuepilot.com", "rightmedia.com", "ru4.com", "specificclick.net", "tribalfusion.com",
            "undergone.com", "valueclick.com", "valueclick.net", "zedo.com", "adperium.com",
            "adikteev.com", "adbrau.com", "adglare.net", "clickadu.com", "hilltopads.net", "adscore.com",
            "ad-maven.com", "adnium.com", "adnium.net", "adf.ly", "adfly.com", "shorte.st",
            "popmyads.com", "popads.com", "popcash.com", "popunder.com", "popunder.net",
            // 中文站点 / 百度 / 腾讯 / 阿里 / 京东 / 字节广告
            "pos.baidu.com", "cpro.baidustatic.com", "cbjs.baidu.com", "eclick.baidu.com",
            "hm.baidu.com", "tongji.baidu.com", "dup.baidustatic.com", "mobads.baidu.com",
            "union.baidu.com", "afd.baidu.com", "cpro.baidu.com", "ad.baidu.com", "tu.baidu.com",
            "mi.gdt.qq.com", "gdt.qq.com", "v.gdt.qq.com", "e.qq.com", "l.qq.com", "t.l.qq.com",
            "adsfile.qq.com", "pgdt.gtimg.cn", "mads.qq.com", "ad.qq.com", "ads.tencent.com",
            "vas.l.qq.com", "adsmind.3g.qq.com", "masdk.3g.qq.com", "tanx.com", "alimama.com",
            "adash.m.taobao.com", "adashx.m.taobao.com", "atanx.alicdn.com", "afd.baidu.com",
            "ads.union.jd.com", "u-x.jd.com", "jrclick.jd.com", "click.union.jd.com", "cps.360buy.com",
            "ads.58.com", "ad.360buy.com", "ads.csdn.net", "ad.csdn.net", "adservice.csdn.net",
            "ads.sina.com.cn", "ad.sina.com.cn", "sinaads.sina.com.cn", "ads.sohu.com", "ad.sohu.com",
            "ads.youku.com", "ad.youku.com", "ads.iqiyi.com", "t7z.cupid.iqiyi.com",
            "api.cupid.iqiyi.com", "ads.bilibili.com", "ad.weibo.com", "ads.weibo.com",
            "ads.zhihu.com", "ad.zhihu.com", "ads.douban.com", "ad.douban.com", "ads.163.com",
            "ads.126.com", "ads.17173.com", "ads.4399.com", "ads.duowan.com", "ads.17173.net",
            "ad.4399.com", "ad.duowan.com", "ads.kugou.com", "ads.kuwo.cn", "ads.mgtv.com",
            "ads.pptv.com", "ads.le.com", "ads.tudou.com", "union.macoms.la", "ad.ousns.net",
            "ads.zol.com.cn", "ad.zol.com.cn", "ads.pconline.com.cn", "ads.autohome.com.cn",
            "ad.autohome.com.cn", "ads.feng.com", "ad.ifeng.com", "ads.ifeng.com", "ads.phoenixtv.com",
            "ad.hexun.com", "ads.hexun.com", "ads.eastmoney.com", "ad.eastmoney.com", "ads.cnfol.com",
            "ad.21cn.com", "ads.21cn.com", "ads.mop.com", "ad.mop.com", "ads.hupu.com", "ad.hupu.com",
            "ads.tianya.cn", "ad.tianya.cn", "ads.xunlei.com", "ad.xunlei.com", "ads.2345.com",
            "ad.2345.com", "ads.hao123.com", "ad.hao123.com", "union.hao123.com", "ads.360.cn",
            "ad.360.cn", "ads.so.com", "ad.so.com", "union.so.com", "ads.sogou.com", "ad.sogou.com",
            "ads.uc.cn", "ad.uc.cn", "ads.quark.cn", "ad.quark.cn", "ads.sm.cn", "ad.sm.cn",
            // 追踪 / 统计 / 指纹
            "bat.bing.com", "c.bing.com", "clarity.ms", "c.clarity.ms", "statcounter.com",
            "clicky.com", "getclicky.com", "hotjar.com", "fullstory.com", "inspectlet.com",
            "mouseflow.com", "smartlook.com", "luckyorange.com", "crazyegg.com", "histats.com",
            "addthis.com", "sharethis.com", "disqus.com/embed/comments", "newrelic.com",
            "nr-data.net", "datadoghq.com", "bugsnag.com", "sentry.io", "yandex.ru/metrika",
            "mc.yandex.ru", "top.mail.ru", "vk.com/rtrg", "facebook.com/tr", "connect.facebook.net",
            "pixel.facebook.com", "an.facebook.com", "analytics.tiktok.com", "business-api.tiktok.com",
            "ads.tiktok.com", "ads-api.tiktok.com", "ads-sg.tiktok.com", "pangle.io", "pangolin-sdk-toutiao.com",
            "bytedance.com/ad", "snssdk.com/adsdk", "ad.lkqd.net", "lkqd.net", "concert.io",
            // 站点侧常见广告子域 / 路径型域名
            "adserver.com", "adserver.net", "adserver.org", "adserversolutions.com", "adserve.com",
            "adservice.com", "adservice.net", "adsystem.com", "adsystems.com", "adnetwork.net",
            "adnetwork.com", "adnetwork.org", "adnetworkrevenue.com", "adclick.com", "adclick.net",
            "adclickmedia.com", "ad-delivery.net", "ad-delivery.com", "ad-delivery.org",
            "ad-delivery.net", "ad-delivery.net", "ad-delivery.net", "ad-delivery.net",
            "ad-delivery.net", "ad-delivery.net"
    };

    static {
        for (String h : EXTRA_HOST_ARRAY) {
            if (h == null) continue;
            h = h.trim().toLowerCase(Locale.US);
            if (!h.isEmpty()) EXTRA_HOSTS.add(h);
        }
    }

    private static final String[] AD_IFRAME_SRC_KEYWORDS = new String[]{
            "doubleclick", "googlesyndication", "googleadservices", "adservice.google",
            "adsbygoogle", "amazon-adsystem", "adsterra", "exoclick", "popads", "popcash",
            "propellerads", "onclickads", "hilltopads", "clickadu", "adscore", "ad-maven",
            "taboola", "outbrain", "mgid", "revcontent", "zergnet", "criteo", "taboola",
            "adnxs", "adsrvr", "pubmatic", "rubiconproject", "openx", "casalemedia", "smaato",
            "adcolony", "applovin", "unityads", "vungle", "chartboost", "mopub", "supersonicads",
            "ironsrc", "fyber", "inmobi", "adpushup", "ezoic", "mediavine", "teads", "springserve",
            "innovid", "tremorhub", "serving-sys", "flashtalking", "moatads", "integralads",
            "doubleverify", "adform", "sizmek", "sharethrough", "33across", "yieldmo", "spotx"
    };

    private static final String[] COSMETIC_SELECTORS = new String[]{
            ".adsbygoogle", "ins.adsbygoogle", "[class*=\"adsbygoogle\"]",
            "[id^=\"google_ads\"]", "[id*=\"google_ads\"]", "[id*=\"google_ads_iframe\"]",
            "[data-ad-client]", "[data-ad-slot]", "[data-ad-format]", "[data-adunit]", "[data-google-query-id]",
            "iframe[src*=\"doubleclick\"]", "iframe[src*=\"googlesyndication\"]",
            "iframe[src*=\"googleadservices\"]", "iframe[src*=\"amazon-adsystem\"]",
            "iframe[src*=\"adsterra\"]", "iframe[src*=\"exoclick\"]", "iframe[src*=\"popads\"]",
            "iframe[src*=\"propellerads\"]", "iframe[src*=\"onclickads\"]", "iframe[src*=\"taboola\"]",
            "iframe[src*=\"outbrain\"]", "iframe[src*=\"criteo\"]", "iframe[src*=\"adnxs\"]",
            ".advert", ".advertisement", "[class*=\"advert\"]", "[id*=\"advert\"]",
            ".ad-banner", ".adBanner", ".banner-ad", "[class*=\"banner-ad\"]", "[id*=\"banner-ad\"]",
            ".ad-slot", ".ad_slot", "[class*=\"ad-slot\"]", "[class*=\"ad_slot\"]",
            ".ad-container", ".ad-container-desktop", "[class*=\"ad-container\"]", "[id*=\"ad-container\"]",
            ".ad-wrapper", "[class*=\"ad-wrapper\"]", "[class*=\"ad-box\"]", ".ad-box",
            "[class*=\"ad-placement\"]", ".ad-placement", ".ad-label", "[class*=\"ad-label\"]",
            ".ads-container", ".adsbox", "[class*=\"ads-container\"]", "[class*=\"adsbox\"]",
            ".native-ad", "[class*=\"native-ad\"]", ".sponsored-content", "[class*=\"sponsored-content\"]",
            ".sticky-ad", ".floating-ad", ".interstitial-ad", ".pop-up-ad", ".popunder-ad", ".ad-popup",
            "[class*=\"sticky-ad\"]", "[class*=\"floating-ad\"]", "[class*=\"interstitial-ad\"]",
            "[class*=\"popunder\"]", "[id*=\"popunder\"]", "[class*=\"popup-ad\"]",
            "[class*=\"sponsor\"]", "[id*=\"sponsor\"]", ".sponsor-box", ".sponsored-box",
            ".ads", ".ads-box", ".ads_box", ".ad-unit", ".ad_unit", ".adspace", ".ad-space",
            "[data-ad]", "[data-ad-slot]", "[data-ad-client]", "[data-ad-format]",
            ".ad-728", ".ad-300x250", ".ad-160x600", ".ad-336x280", ".banner_ads", ".banner-ads",
            ".google-auto-placed", ".googlepublisherpluginad", ".adsense-resposive",
            "[aria-label=\"Advertisement\"]", "[aria-label=\"advertisement\"]", "[aria-label=\"广告\"]",
            "[aria-label=\"广告位\"]", ".advertorial", ".sponsored-post", ".paid-content",
            // Cookie / 同意横幅与顽固浮层
            "[class*=\"cookie-banner\"]", "[id*=\"cookie-banner\"]", "[class*=\"cookie-consent\"]",
            "[id*=\"cookie-consent\"]", "[class*=\"consent-banner\"]", "[id*=\"consent-banner\"]",
            ".cc-window", "#onetrust-banner-sdk", ".fc-consent-root", ".cookie-notice",
            ".cookie-law-info-bar", "#cookie-notice", ".gdpr-banner", ".cookie-popup",
            // 常见悬浮推广 / 开屏 / 下载诱导
            "[class*=\"open-app\"]", "[class*=\"openApp\"]", "[class*=\"download-app\"]",
            "[class*=\"downloadApp\"]", ".app-download-banner", ".mobile-ad-overlay",
            ".fixed-ad", ".bottom-ad", ".top-ad", ".header-ad", ".sidebar-ad", ".in-article-ad",
            ".in-content-ad", ".article-ad", ".content-ad", ".adhesive-ad"
    };

    private static String jsQuote(String s) {
        try { return JSONObject.quote(s == null ? "" : s); }
        catch (Throwable t) { return "\"\""; }
    }

    private static String buildCosmeticCss() {
        StringBuilder sb = new StringBuilder();
        Set<String> seen = new HashSet<String>();
        for (String s : COSMETIC_SELECTORS) {
            if (s == null) continue;
            String t = s.trim();
            if (!t.isEmpty() && seen.add(t)) sb.append(t).append(',');
        }
        if (sb.length() > 0) sb.setLength(sb.length() - 1);
        sb.append("{display:none !important;visibility:hidden !important;opacity:0 !important;height:0 !important;min-height:0 !important;max-height:0 !important;width:0 !important;min-width:0 !important;max-width:0 !important;overflow:hidden !important;pointer-events:none !important;margin:0 !important;padding:0 !important;border:0 !important;}");
        return sb.toString();
    }

    private static boolean isAdBlockEnabled(Context c) {
        // 11.2.0：用户要求所有网站无限制正常访问，关闭内置广告/追踪域名拦截与元素隐藏，
        // 避免误伤正常页面导致空白、黑屏或按钮点击失效。
        return false;
    }

    /** 增强版通用广告 CSS + 动态清理 JS，不依赖开源规则同步，离线立即生效。 */
    public static String buildAdBlockPlusJs() {
        String css = jsQuote(buildCosmeticCss());
        StringBuilder ifr = new StringBuilder();
        for (int i = 0; i < AD_IFRAME_SRC_KEYWORDS.length; i++) {
            if (i > 0) ifr.append(',');
            ifr.append(jsQuote(AD_IFRAME_SRC_KEYWORDS[i]));
        }
        return "(function(){try{if(window.__silongAdPlusInstalled)return;window.__silongAdPlusInstalled=true;" +
                "var CSS=" + css + ";" +
                "function ensureCss(){try{var st=document.getElementById('silong-adplus-css');if(!st){st=document.createElement('style');st.id='silong-adplus-css';st.type='text/css';(document.head||document.documentElement).appendChild(st);}if(st.textContent!==CSS)st.textContent=CSS;}catch(e){}}" +
                "var KEYS=[" + ifr + "];" +
                "function clean(){try{ensureCss();var fr=document.querySelectorAll('iframe');for(var i=fr.length-1;i>=0;i--){var s=((fr[i].getAttribute('src')||fr[i].src||'')).toLowerCase();if(!s)continue;for(var k=0;k<KEYS.length;k++){if(s.indexOf(KEYS[k])>=0){try{var p=fr[i].parentNode;fr[i].remove();}catch(e){}break;}}}}catch(e){}}" +
                "clean();setTimeout(clean,400);setTimeout(clean,1500);setTimeout(clean,3500);" +
                "try{var mo=new MutationObserver(function(ms){for(var i=0;i<ms.length;i++){var ns=ms[i].addedNodes;for(var j=0;j<ns.length;j++){var n=ns[j];if(n&&n.nodeType===1){if(n.tagName==='IFRAME'){clean();break;}}}}});mo.observe(document.documentElement,{childList:true,subtree:true});}catch(e){}" +
                "try{setInterval(clean,3500);}catch(e){}" +
                "}catch(e){}})();";
    }

    /** JS 跨域 shim：重写 fetch / XMLHttpRequest，跨域请求全部走原生 SilongCors 桥接（无 CORS 校验）。 */
    public static String buildCorsShimJs() {
        return "(function(){\n" +
                "try{\n" +
                "var H=location.hostname,P=location.protocol;if(!((P==='https:'&&H==='haku-gen.github.io')||H==='127.0.0.1'||H==='localhost'))return;\n" +
                "if(window.__silongCorsInstalled)return;window.__silongCorsInstalled=true;\n" +
                "var pending={},seq=0;\n" +
                "function parseR(x){if(typeof x==='string'){try{return JSON.parse(x);}catch(e){return {ok:false,error:'bad json'};}}return x||{ok:false,error:'empty'};}\n" +
                "window.__silongCorsDone=function(id,res){\n" +
                "  var cb=pending[id];if(!cb)return;delete pending[id];try{cb(parseR(res));}catch(e){try{cb({ok:false,error:String(e)});}catch(e2){}}\n" +
                "};\n" +
                "function isSame(u){try{var a=new URL(u,location.href);return a.origin===location.origin||/^(data|blob|file|about|javascript):/i.test(a.protocol);}catch(e){return true;}}\n" +
                "function bodyStr(b){try{if(b==null)return '';if(typeof b==='string')return b;if(typeof URLSearchParams!=='undefined'&&b instanceof URLSearchParams)return b.toString();if(typeof FormData!=='undefined'&&b instanceof FormData){var p=new URLSearchParams();b.forEach(function(v,k){if(typeof v==='string')p.append(k,v);});return p.toString();}return String(b);}catch(e){return '';}}\n" +
                "function nativeReq(url, method, headers, body, cb){\n" +
                "  var id='c'+(++seq);pending[id]=cb;var hs={};\n" +
                "  try{if(headers){if(headers.forEach)headers.forEach(function(v,k){hs[k]=v;});else if(Array.isArray(headers))headers.forEach(function(h){hs[h[0]]=h[1];});else for(var k in headers)hs[k]=headers[k];}}catch(e){}\n" +
                "  try{if(!window.SilongCors||!SilongCors.request){delete pending[id];cb({ok:false,error:'native bridge unavailable'});return;}SilongCors.request(id,String(method||'GET').toUpperCase(),String(url),JSON.stringify(hs),bodyStr(body));}\n" +
                "  catch(e){delete pending[id];cb({ok:false,error:String(e)});}\n" +
                "}\n" +
                "var origFetch=(typeof window.fetch==='function')?window.fetch.bind(window):null;\n" +
                "window.fetch=function(input,init){\n" +
                "  try{\n" +
                "    var url=(typeof input==='string')?input:((input&&input.url)||'');\n" +
                "    var opts=init||{};\n" +
                "    if(typeof Request!=='undefined'&&input instanceof Request&&!init){opts={method:input.method,headers:input.headers,body:undefined,credentials:input.credentials,mode:input.mode};}\n" +
                "    if(!url||/^(data|blob|file|about|javascript):/i.test(url)){return origFetch?origFetch(input,init):Promise.reject(new TypeError('Failed to fetch'));}\n" +
                "    if(isSame(url)){return origFetch?origFetch(input,init):Promise.reject(new TypeError('Failed to fetch'));}\n" +
                "    var method=(opts.method||(input&&input.method)||'GET').toUpperCase();\n" +
                "    var body=opts.body;var headers=opts.headers||(input&&input.headers)||null;\n" +
                "    return new Promise(function(resolve,reject){\n" +
                "      nativeReq(url,method,headers,body,function(r){\n" +
                "        try{\n" +
                "          if(!r||!r.ok){reject(new TypeError((r&&r.error)||'Network request failed'));return;}\n" +
                "          var hdrs=new Headers();try{(r.headers||[]).forEach(function(h){try{hdrs.append(h[0],h[1]);}catch(e){}});}catch(e){}\n" +
                "          var out=null;var st=r.status||200;\n" +
                "          if(st!==204&&st!==205&&st!==304&&method!=='HEAD'){\n" +
                "            if(r.b64){try{var bin=atob(r.b64);var arr=new Uint8Array(bin.length);for(var i=0;i<bin.length;i++)arr[i]=bin.charCodeAt(i);out=arr;}catch(e){out=r.text||'';}}\n" +
                "            else out=(r.text!=null)?r.text:'';\n" +
                "          }\n" +
                "          if(st<200||st>599)st=200;\n" +
                "          resolve(new Response(out,{status:st,statusText:r.statusText||'',headers:hdrs}));\n" +
                "        }catch(e){reject(e);}\n" +
                "      });\n" +
                "    });\n" +
                "  }catch(e){return origFetch?origFetch(input,init):Promise.reject(e);}\n" +
                "};\n" +
                "try{var origBeacon=navigator.sendBeacon&&navigator.sendBeacon.bind(navigator);if(origBeacon){navigator.sendBeacon=function(url,data){try{if(!isSame(url)){nativeReq(url,'POST',{'Content-Type':'text/plain;charset=UTF-8'},data,function(){});return true;}}catch(e){}return origBeacon(url,data);};}}catch(e){}\n" +
                "var OrigXHR=window.XMLHttpRequest;if(!OrigXHR)return;\n" +
                "function CORSXHR(){\n" +
                "  var self=this,real=null,method='GET',url='',reqHeaders={},aborted=false,state=0,xStatus=0,xStatusText='',xResp='',xRespText='',xRespURL='',xRespType='',xTimeout=0,xWithCred=false,respHeaders=[];\n" +
                "  var listeners={};\n" +
                "  function fire(t,e){e=e||{type:t,target:self};var h=self['on'+t];if(typeof h==='function'){try{h.call(self,e);}catch(x){}}var arr=listeners[t]||[];for(var i=0;i<arr.length;i++){try{arr[i].call(self,e);}catch(x){}}}\n" +
                "  function setStatus(s){state=s;}\n" +
                "  ['readyState','status','statusText','response','responseText','responseURL'].forEach(function(p){Object.defineProperty(self,p,{get:function(){if(real){try{return real[p];}catch(e){return '';}}if(p==='readyState')return state;if(p==='status')return xStatus;if(p==='statusText')return xStatusText;if(p==='response')return xResp||xRespText;if(p==='responseText')return xRespText;if(p==='responseURL')return xRespURL;return '';},set:function(v){if(real){try{real[p]=v;}catch(e){}}else if(p==='responseType')xRespType=v;},configurable:true});});\n" +
                "  Object.defineProperty(self,'responseType',{get:function(){if(real){return real.responseType;}return xRespType;},set:function(v){xRespType=v;if(real){try{real.responseType=v;}catch(e){}}},configurable:true});\n" +
                "  Object.defineProperty(self,'timeout',{get:function(){return real?real.timeout:xTimeout;},set:function(v){xTimeout=v;if(real){try{real.timeout=v;}catch(e){}}},configurable:true});\n" +
                "  Object.defineProperty(self,'withCredentials',{get:function(){return real?real.withCredentials:xWithCred;},set:function(v){xWithCred=v;if(real){try{real.withCredentials=v;}catch(e){}}},configurable:true});\n" +
                "  Object.defineProperty(self,'upload',{get:function(){return real?real.upload:{addEventListener:function(){},removeEventListener:function(){}};},configurable:true});\n" +
                "  self.open=function(m,u,async){method=String(m||'GET').toUpperCase();url=String(u||'');aborted=false;reqHeaders={};\n" +
                "    if(isSame(url)){\n" +
                "      try{real=new OrigXHR();real.onreadystatechange=function(e){fire('readystatechange',e);};real.onload=function(e){fire('load',e);};real.onloadend=function(e){fire('loadend',e);};real.onerror=function(e){fire('error',e);};real.onabort=function(e){fire('abort',e);};real.ontimeout=function(e){fire('timeout',e);};real.onprogress=function(e){fire('progress',e);};real.onloadstart=function(e){fire('loadstart',e);};try{if(xRespType)real.responseType=xRespType;if(xTimeout)real.timeout=xTimeout;if(xWithCred)real.withCredentials=true;}catch(e){}real.open(m,u,async!==false);}catch(e){real=null;fire('error',e);}\n" +
                "    }else{state=1;fire('readystatechange');}\n" +
                "  };\n" +
                "  self.setRequestHeader=function(k,v){if(real){try{real.setRequestHeader(k,v);}catch(e){}}else{reqHeaders[k]=v;}};\n" +
                "  self.getResponseHeader=function(k){if(real){try{return real.getResponseHeader(k);}catch(e){return null;}}k=String(k).toLowerCase();for(var i=0;i<respHeaders.length;i++){if(String(respHeaders[i][0]).toLowerCase()===k)return respHeaders[i][1];}return null;};\n" +
                "  self.getAllResponseHeaders=function(){if(real){try{return real.getAllResponseHeaders();}catch(e){return '';}}var s='';for(var i=0;i<respHeaders.length;i++){s+=respHeaders[i][0]+': '+respHeaders[i][1]+'\\r\\n';}return s;};\n" +
                "  self.abort=function(){aborted=true;if(real){try{real.abort();}catch(e){}}else{state=0;fire('abort');fire('loadend');}};\n" +
                "  self.addEventListener=function(t,fn){(listeners[t]=listeners[t]||[]).push(fn);};\n" +
                "  self.removeEventListener=function(t,fn){if(listeners[t])listeners[t]=listeners[t].filter(function(f){return f!==fn;});};\n" +
                "  self.send=function(body){\n" +
                "    if(real){try{real.send(body);}catch(e){fire('error',e);fire('loadend',e);}return;}\n" +
                "    var rid='x'+(++seq);state=1;fire('readystatechange');\n" +
                "    pending[rid]=function(r){\n" +
                "      if(aborted)return;\n" +
                "      if(!r||!r.ok){xStatus=0;xStatusText='';state=4;fire('readystatechange');fire('error');fire('loadend');return;}\n" +
                "      try{\n" +
                "        xStatus=r.status||200;xStatusText=r.statusText||'';xRespURL=url;respHeaders=r.headers||[];state=4;\n" +
                "        var bytes=null;if(r.b64){var bin=atob(r.b64);bytes=new Uint8Array(bin.length);for(var i=0;i<bin.length;i++)bytes[i]=bin.charCodeAt(i);}else{xRespText=(r.text!=null)?r.text:'';}\n" +
                "        var rt=xRespType||'';\n" +
                "        if(rt==='arraybuffer'){xResp=bytes?bytes.buffer:new ArrayBuffer(0);}\n" +
                "        else if(rt==='blob'){var mime='application/octet-stream';for(var i=0;i<respHeaders.length;i++){if(String(respHeaders[i][0]).toLowerCase()==='content-type')mime=respHeaders[i][1];}xResp=new Blob([bytes||xRespText],{type:mime});}\n" +
                "        else if(rt==='json'){try{xResp=JSON.parse(xRespText);}catch(e){xResp=null;}}\n" +
                "        else if(rt==='document'){xResp=null;}\n" +
                "        else {if(bytes){var dec=new TextDecoder('utf-8');xRespText=dec.decode(bytes);}xResp=xRespText;}\n" +
                "        fire('readystatechange');fire('load');fire('loadend');\n" +
                "      }catch(e){fire('error');fire('loadend');}\n" +
                "    };\n" +
                "    try{if(!window.SilongCors||!SilongCors.request){delete pending[rid];fire('error');fire('loadend');return;}SilongCors.request(rid,method,url,JSON.stringify(reqHeaders),bodyStr(body));}catch(e){delete pending[rid];fire('error');fire('loadend');}\n" +
                "  };\n" +
                "}\n" +
                "CORSXHR.prototype=OrigXHR.prototype;\n" +
                "try{CORSXHR.UNSENT=0;CORSXHR.OPENED=1;CORSXHR.HEADERS_RECEIVED=2;CORSXHR.LOADING=3;CORSXHR.DONE=4;}catch(e){}\n" +
                "window.XMLHttpRequest=CORSXHR;\n" +
                "}catch(e){}\n" +
                "})();";
    }

    /** 准备 WebView：全部放开限制 + 注入 CORS 原生桥。 */
    public static void prepareWebView(WebView wv, Activity activity) {
        if (wv == null) return;
        try {
            WebSettings s = wv.getSettings();
            if (s != null) {
                s.setJavaScriptEnabled(true);
                s.setJavaScriptCanOpenWindowsAutomatically(true);
                s.setSupportMultipleWindows(true);
                s.setDomStorageEnabled(true);
                s.setDatabaseEnabled(true);
                s.setAllowFileAccess(true);
                s.setAllowContentAccess(true);
                try { s.setAllowFileAccessFromFileURLs(true); } catch (Throwable ignore) {}
                try { s.setAllowUniversalAccessFromFileURLs(true); } catch (Throwable ignore) {}
                s.setAllowUniversalAccessFromFileURLs(true);
                s.setLoadsImagesAutomatically(true);
                s.setBlockNetworkImage(false);
                s.setBlockNetworkLoads(false);
                s.setLoadWithOverviewMode(true);
                s.setUseWideViewPort(true);
                s.setSupportZoom(true);
                s.setBuiltInZoomControls(true);
                s.setDisplayZoomControls(false);
                s.setGeolocationEnabled(true);
                s.setMediaPlaybackRequiresUserGesture(false);
                try { s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW); } catch (Throwable ignore) {}
                try { s.setSafeBrowsingEnabled(false); } catch (Throwable ignore) {}
                try { s.setOffscreenPreRaster(true); } catch (Throwable ignore) {}
            }
            CookieManager cm = CookieManager.getInstance();
            if (cm != null) {
                cm.setAcceptCookie(true);
                try { cm.setAcceptThirdPartyCookies(wv, true); } catch (Throwable ignore) {}
            }
            try { wv.setBackgroundColor(0xFF0E0923); } catch (Throwable ignore) {}
            try { s.setCacheMode(WebSettings.LOAD_DEFAULT); } catch (Throwable ignore) {}
            if (PREPARED.add(wv)) {
                wv.addJavascriptInterface(new CorsBridge(wv), "SilongCors");
            }
            WebView.setWebContentsDebuggingEnabled(false);
        } catch (Throwable ignore) {}
    }

    private static boolean looksLikeHtmlUrl(String url) {
        if (url == null) return false;
        String u = url.toLowerCase(Locale.US);
        if (!(u.startsWith("http://") || u.startsWith("https://"))) return false;
        int q = u.indexOf('?');
        String path = q >= 0 ? u.substring(0, q) : u;
        String[] exts = new String[]{".pdf", ".zip", ".rar", ".7z", ".apk", ".exe", ".dmg", ".mp4", ".mp3", ".m3u8", ".ts",
                ".jpg", ".jpeg", ".png", ".gif", ".webp", ".svg", ".ico", ".css", ".js", ".json", ".woff", ".woff2", ".ttf",
                ".eot", ".otf", ".xml", ".txt", ".csv", ".doc", ".docx", ".xls", ".xlsx", ".ppt", ".pptx"};
        for (String e : exts) if (path.endsWith(e)) return false;
        return true;
    }

    public static WebResourceResponse interceptMainFrame(WebView wv, WebResourceRequest req) {
        // 10.8.5：不再同步下载整页 HTML 再回注（会阻塞 WebView 流式渲染，表现为加载极慢/黑屏），让 WebView 原生直连
        return null;
    }

    public static WebResourceResponse interceptMainFrameUrl(WebView wv, String url) {
        return null;
    }

    private static WebResourceResponse interceptHtml(WebView wv, String url) {
        if (wv == null || !looksLikeHtmlUrl(url)) return null;
        String lower = url.toLowerCase(Locale.US);
        if (lower.contains("haku-gen.github.io/gay.pro") || lower.contains("127.0.0.1") || lower.contains("localhost")) return null;
        HttpURLConnection conn = null;
        try {
            String current = url;
            int redirects = 0;
            int code = 0;
            while (redirects < 6) {
                URL u = new URL(current);
                conn = (HttpURLConnection) u.openConnection();
                conn.setInstanceFollowRedirects(false);
                conn.setConnectTimeout(12000);
                conn.setReadTimeout(22000);
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
                conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8");
                conn.setRequestProperty("Accept-Encoding", "identity");
                try {
                    String ua = wv.getSettings().getUserAgentString();
                    if (ua != null && ua.length() > 0) conn.setRequestProperty("User-Agent", ua);
                } catch (Throwable ignore) {}
                try {
                    String cookie = CookieManager.getInstance().getCookie(current);
                    if (cookie != null && cookie.length() > 0) conn.setRequestProperty("Cookie", cookie);
                } catch (Throwable ignore) {}
                code = conn.getResponseCode();
                if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                    String loc = conn.getHeaderField("Location");
                    try { conn.disconnect(); } catch (Throwable ignore) {}
                    conn = null;
                    if (loc == null || loc.isEmpty()) return null;
                    current = new URL(new URL(current), loc).toString();
                    redirects++;
                    continue;
                }
                break;
            }
            if (conn == null) return null;
            if (!url.equals(current)) { try { conn.disconnect(); } catch (Throwable ignore) {} return null; }
            if (code != 200) { try { conn.disconnect(); } catch (Throwable ignore) {} return null; }
            String ct = conn.getContentType();
            if (ct == null) ct = "text/html";
            String ctl = ct.toLowerCase(Locale.US);
            if (!(ctl.contains("text/html") || ctl.contains("application/xhtml+xml"))) { try { conn.disconnect(); } catch (Throwable ignore) {} return null; }
            String enc = conn.getContentEncoding();
            if (enc != null && !enc.isEmpty() && !"identity".equalsIgnoreCase(enc)) {
                // 不自行解压不可靠的压缩内容，交给 WebView 原样加载
                try { conn.disconnect(); } catch (Throwable ignore) {}
                return null;
            }
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n, total = 0;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > 9 * 1024 * 1024) { try { in.close(); } catch (Throwable ignore) {} try { conn.disconnect(); } catch (Throwable ignore) {} return null; }
                bo.write(buf, 0, n);
            }
            try { in.close(); } catch (Throwable ignore) {}
            byte[] data = bo.toByteArray();
            if (data.length < 32) { try { conn.disconnect(); } catch (Throwable ignore) {} return null; }
            // 解析 charset
            String charset = "UTF-8";
            java.util.regex.Matcher mch = java.util.regex.Pattern.compile("charset\\s*=\\s*([\\w\\-]+)", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(ct);
            if (mch.find()) charset = mch.group(1);
            else {
                String head = new String(data, 0, Math.min(data.length, 4096), Charset.forName("ISO-8859-1")).toLowerCase(Locale.US);
                java.util.regex.Matcher mm = java.util.regex.Pattern.compile("charset\\s*=\\s*[\"']?([\\w\\-]+)").matcher(head);
                if (mm.find()) charset = mm.group(1);
            }
            if (charset == null || charset.equalsIgnoreCase("gb2312")) charset = "GBK";
            Charset cs;
            try { cs = Charset.forName(charset); } catch (Throwable t) { cs = Charset.forName("UTF-8"); charset = "UTF-8"; }
            String html = new String(data, cs);
            if (html.length() < 16) { try { conn.disconnect(); } catch (Throwable ignore) {} return null; }
            // 更新 CookieManager 的 Set-Cookie
            try {
                Map<String, List<String>> hf = conn.getHeaderFields();
                if (hf != null) {
                    for (Map.Entry<String, List<String>> e : hf.entrySet()) {
                        if (e.getKey() != null && e.getKey().equalsIgnoreCase("Set-Cookie") && e.getValue() != null) {
                            for (String sc : e.getValue()) { try { CookieManager.getInstance().setCookie(current, sc); } catch (Throwable ignore2) {} }
                        }
                    }
                }
            } catch (Throwable ignore3) {}
            try { conn.disconnect(); } catch (Throwable ignore) {}

            String injected = buildInjectedHtml(wv.getContext(), html, true);
            String outCharset = charset;
            byte[] outBytes = injected.getBytes(cs);
            Map<String, String> rh = new HashMap<String, String>();
            rh.put("Content-Type", "text/html; charset=" + outCharset);
            rh.put("Cache-Control", "no-cache");
            rh.put("Access-Control-Allow-Origin", "*");
            rh.put("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, PATCH, HEAD, OPTIONS");
            rh.put("Access-Control-Allow-Headers", "*");
            WebResourceResponse resp;
            if (Build.VERSION.SDK_INT >= 21) {
                resp = new WebResourceResponse("text/html", outCharset, 200, "OK", rh, new ByteArrayInputStream(outBytes));
            } else {
                resp = new WebResourceResponse("text/html", outCharset, new ByteArrayInputStream(outBytes));
            }
            return resp;
        } catch (Throwable ignore) {
            try { if (conn != null) conn.disconnect(); } catch (Throwable ignore2) {}
            return null;
        }
    }

    private static String buildInjectedHtml(Context ctx, String html, boolean includeScripts) {
        try {
            StringBuilder head = new StringBuilder();
            if (isAdBlockEnabled(ctx)) {
                head.append("<style id=\"silong-adplus-css\" type=\"text/css\">").append(buildCosmeticCss()).append("</style>");
            }
            if (includeScripts) {
                head.append("<script id=\"silong-boost-head\">").append(buildCorsShimJs());
                if (isAdBlockEnabled(ctx)) head.append("\n").append(buildAdBlockPlusJs());
                head.append("</script>");
            }
            String inject = head.toString();
            String lower = html.toLowerCase(Locale.US);
            int idx = lower.indexOf("<head");
            if (idx >= 0) {
                int close = html.indexOf('>', idx);
                if (close >= 0) return html.substring(0, close + 1) + inject + html.substring(close + 1);
            }
            idx = lower.indexOf("<html");
            if (idx >= 0) {
                int close = html.indexOf('>', idx);
                if (close >= 0) return html.substring(0, close + 1) + "<head>" + inject + "</head>" + html.substring(close + 1);
            }
            int first = lower.indexOf("<script");
            if (first > 0) return html.substring(0, first) + inject + html.substring(first);
            return inject + html;
        } catch (Throwable t) { return html; }
    }

    /** 页面加载完成后由 MainActivity.injectAdBlockRules 调用：二次确保 shim / CSS / 增强规则生效。 */
    public static void injectEnhancements(WebView wv, String url) {
        if (wv == null) return;
        try {
            if (url != null && (url.startsWith("file://") || url.startsWith("content://") || url.startsWith("about:"))) return;
            wv.evaluateJavascript(buildCorsShimJs(), null);
            if (isAdBlockEnabled(wv.getContext())) {
                wv.evaluateJavascript(buildAdBlockPlusJs(), null);
            }
            // 记录 blob 下载时页面给出的文件名，避免原生下载保存成随机 blob 名
            wv.evaluateJavascript("(function(){if(window.__slDlName)return;window.__slDlName=1;var names={};function wrap(){var f=window.__slMediaFetch;if(!f||f.__w)return;var g=function(u,n,m){return f(u,names[u]||n,m)};g.__w=1;window.__slMediaFetch=g}function note(a){if(a&&a.download&&String(a.href).indexOf('blob:')===0){names[a.href]=a.download;wrap()}}document.addEventListener('click',function(e){var t=e.target;note(t&&t.closest?t.closest('a[download]'):null)},true);var c=HTMLAnchorElement.prototype.click;HTMLAnchorElement.prototype.click=function(){note(this);return c.apply(this,arguments)}})()", null);
        } catch (Throwable ignore) {}
    }

    public static void onPageStarted(WebView wv, String url) {
        if (wv == null) return;
        try {
            if (!PREPARED.contains(wv)) prepareWebView(wv, null);
        } catch (Throwable ignore) {}
    }

    /** 由 SilongAdRules.isBlocked 调用：补充内置广告域名，离线也立即拦截。 */
    public static boolean isExtraBlockedHost(String host) {
        return false;
        /* 11.2.0：不再按内置广告域名列表拦截网络请求，确保所有网站资源都能加载。
        if (host == null) return false;
        String h = host.trim().toLowerCase(Locale.US);
        if (h.endsWith(".")) h = h.substring(0, h.length() - 1);
        if (h.startsWith("www.")) h = h.substring(4);
        if (h.isEmpty()) return false;
        if (EXTRA_HOSTS.contains(h)) return true;
        for (String d : EXTRA_HOSTS) {
            if (d.indexOf('/') >= 0) continue;
            if (h.endsWith("." + d)) return true;
        }
        return false;
        */
    }

    private static boolean isTrustedUrl(String s) {
        if (s == null) return false;
        try {
            Uri u = Uri.parse(s);
            String scheme = u.getScheme();
            String host = u.getHost();
            if (scheme == null || host == null) return false;
            if ("file".equalsIgnoreCase(scheme)) return true;
            if ("https".equalsIgnoreCase(scheme) && "haku-gen.github.io".equalsIgnoreCase(host)) return true;
            return ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    && ("127.0.0.1".equals(host) || "localhost".equalsIgnoreCase(host));
        } catch (Throwable ignore) { return false; }
    }

    /** 取 WebView 当前 URL 并判断是否可信；注意不能在主线程上等待 post 回来的结果。 */
    public static boolean trustedPage(final WebView wv) {
        if (wv == null) return false;
        try {
            if (Looper.myLooper() == Looper.getMainLooper()) return isTrustedUrl(wv.getUrl());
            final String[] holder = new String[1];
            final CountDownLatch latch = new CountDownLatch(1);
            boolean posted = wv.post(new Runnable() {
                @Override public void run() {
                    try { holder[0] = wv.getUrl(); } catch (Throwable ignore) {}
                    latch.countDown();
                }
            });
            if (!posted) return false;
            latch.await(1500L, TimeUnit.MILLISECONDS);
            return isTrustedUrl(holder[0]);
        } catch (Throwable ignore) { return false; }
    }

    /** 原生 CORS 桥：Java 线程发请求，无 CORS 校验，共享 WebView Cookie。 */
    public static final class CorsBridge {
        private final WeakReference<WebView> wvRef;
        public CorsBridge(WebView wv) { wvRef = new WeakReference<WebView>(wv); }

        private void deliver(WebView wv, final String id, final String out) {
            if (wv == null) return;
            final String js = "window.__silongCorsDone(" + jsQuote(id) + "," + out + ")";
            wv.post(new Runnable() {
                @Override public void run() {
                    try { wv.evaluateJavascript(js, null); } catch (Throwable ignore) {}
                }
            });
        }

        @JavascriptInterface
        public void request(final String id, final String method, final String url, final String headersJson, final String body) {
            try {
                final WebView wv = wvRef.get();
                if (wv == null) return;
                // 安全底线：只有本地/资源库可信页面才允许走无 CORS 的原生请求；不可信页面返回失败而不是静默挂起
                if (!trustedPage(wv)) {
                    deliver(wv, id, "{\"ok\":false,\"error\":\"blocked: untrusted page\"}");
                    return;
                }
                EXEC.execute(new Runnable() {
                    @Override public void run() {
                        String out = doRequest(id, method, url, headersJson, body);
                        final WebView w2 = wvRef.get();
                        deliver(w2, id, out);
                    }
                });
            } catch (Throwable t) {
                // ignore
            }
        }

        @JavascriptInterface
        public String ping() { return "ok"; }
    }

    private static String doRequest(String id, String method, String url, String headersJson, String body) {
        JSONObject res = new JSONObject();
        HttpURLConnection conn = null;
        try {
            if (url == null || url.isEmpty()) throw new Exception("empty url");
            String m = (method == null || method.isEmpty()) ? "GET" : method.toUpperCase(Locale.US);
            if (!("GET".equals(m) || "POST".equals(m) || "PUT".equals(m) || "DELETE".equals(m) || "PATCH".equals(m) || "HEAD".equals(m) || "OPTIONS".equals(m))) {
                throw new Exception("unsupported method " + m);
            }
            JSONObject hdrs = null;
            try { if (headersJson != null && !headersJson.isEmpty()) hdrs = new JSONObject(headersJson); } catch (Throwable ignore) {}
            String current = url;
            int redirects = 0;
            int code = 0;
            String statusText = "";
            byte[] respBytes = new byte[0];
            String respType = "";
            while (redirects < 6) {
                URL u = new URL(current);
                conn = (HttpURLConnection) u.openConnection();
                conn.setInstanceFollowRedirects(false);
                conn.setConnectTimeout(18000);
                conn.setReadTimeout(30000);
                conn.setRequestMethod(m);
                conn.setUseCaches(false);
                conn.setDoInput(true);
                if (!"GET".equals(m) && !"HEAD".equals(m)) conn.setDoOutput(true);
                // 默认头
                try {
                    if (hdrs == null || !hdrs.has("User-Agent")) conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36");
                    if (hdrs == null || !hdrs.has("Accept-Language")) conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8");
                    conn.setRequestProperty("Accept-Encoding", "identity");
                } catch (Throwable ignore) {}
                try {
                    String cookie = CookieManager.getInstance().getCookie(current);
                    if (cookie != null && !cookie.isEmpty()) conn.setRequestProperty("Cookie", cookie);
                } catch (Throwable ignore) {}
                if (hdrs != null) {
                    java.util.Iterator<String> it = hdrs.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        if (k == null) continue;
                        String kl = k.toLowerCase(Locale.US);
                        if (kl.equals("cookie") || kl.equals("host") || kl.equals("content-length") || kl.equals("connection") || kl.equals("accept-encoding")) continue;
                        String v = hdrs.optString(k, "");
                        conn.setRequestProperty(k, v);
                    }
                }
                if (body != null && body.length() > 0 && ("POST".equals(m) || "PUT".equals(m) || "PATCH".equals(m) || "DELETE".equals(m))) {
                    if (hdrs == null || (!hdrs.has("Content-Type") && !hdrs.has("content-type"))) conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                    conn.setFixedLengthStreamingMode(body.getBytes("UTF-8").length);
                    java.io.OutputStream os = conn.getOutputStream();
                    try { os.write(body.getBytes("UTF-8")); os.flush(); } finally { try { os.close(); } catch (Throwable ignore) {} }
                }
                code = conn.getResponseCode();
                statusText = conn.getResponseMessage() == null ? "" : conn.getResponseMessage();
                if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                    String loc = conn.getHeaderField("Location");
                    try {
                        Map<String, List<String>> hf = conn.getHeaderFields();
                        if (hf != null) for (Map.Entry<String, List<String>> e : hf.entrySet()) {
                            if (e.getKey() != null && e.getKey().equalsIgnoreCase("Set-Cookie") && e.getValue() != null)
                                for (String sc : e.getValue()) try { CookieManager.getInstance().setCookie(current, sc); } catch (Throwable ignore2) {}
                        }
                    } catch (Throwable ignore3) {}
                    try { conn.disconnect(); } catch (Throwable ignore) {}
                    conn = null;
                    if (loc == null || loc.isEmpty()) throw new Exception("bad redirect");
                    current = new URL(new URL(current), loc).toString();
                    redirects++;
                    if (code == 303 || ((code == 301 || code == 302) && "POST".equals(m))) { m = "GET"; body = null; }
                    continue;
                }
                break;
            }
            if (conn == null) throw new Exception("no connection");
            respType = conn.getContentType();
            if (respType == null) respType = "";
            InputStream in = null;
            try { in = code >= 200 && code < 400 ? conn.getInputStream() : conn.getErrorStream(); } catch (Throwable ignore) {}
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            if (in != null) {
                byte[] buf = new byte[16384];
                int n, total = 0;
                while ((n = in.read(buf)) > 0) {
                    total += n;
                    if (total > 6 * 1024 * 1024) { bo.write(buf, 0, Math.min(n, 6 * 1024 * 1024 - (total - n))); break; }
                    bo.write(buf, 0, n);
                }
                try { in.close(); } catch (Throwable ignore) {}
            }
            respBytes = bo.toByteArray();
            JSONArray harr = new JSONArray();
            Map<String, List<String>> hf = null;
            try { hf = conn.getHeaderFields(); } catch (Throwable ignoreH) {}
            try {
                if (hf != null) for (Map.Entry<String, List<String>> e : hf.entrySet()) {
                    if (e.getKey() != null && e.getKey().equalsIgnoreCase("Set-Cookie") && e.getValue() != null)
                        for (String sc : e.getValue()) try { CookieManager.getInstance().setCookie(current, sc); } catch (Throwable ignore2) {}
                }
            } catch (Throwable ignore3) {}
            try {
                if (hf != null) {
                    for (Map.Entry<String, List<String>> e : hf.entrySet()) {
                        if (e.getKey() == null || e.getValue() == null) continue;
                        String kl = e.getKey().toLowerCase(Locale.US);
                        if (kl.equals("content-encoding") || kl.equals("transfer-encoding") || kl.equals("content-length")) continue;
                        for (String v : e.getValue()) {
                            JSONArray pair = new JSONArray(); pair.put(e.getKey()); pair.put(v); harr.put(pair);
                        }
                    }
                }
            } catch (Throwable ignore4) {}
            try { conn.disconnect(); } catch (Throwable ignore) {}
            String rt = respType.toLowerCase(Locale.US);
            boolean binary = !(rt.startsWith("text/") || rt.contains("json") || rt.contains("javascript") || rt.contains("ecmascript") || rt.contains("xml") || rt.contains("x-www-form-urlencoded") || rt.contains("graphql") || rt.isEmpty());
            res.put("ok", true);
            res.put("status", code);
            res.put("statusText", statusText);
            res.put("headers", harr);
            if (binary) res.put("b64", Base64.encodeToString(respBytes, Base64.NO_WRAP));
            else res.put("text", new String(respBytes, Charset.forName("UTF-8")));
            res.put("url", current);
            return res.toString();
        } catch (Throwable t) {
            try { if (conn != null) conn.disconnect(); } catch (Throwable ignore) {}
            try {
                JSONObject err = new JSONObject();
                err.put("ok", false);
                err.put("error", t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage()));
                return err.toString();
            } catch (Throwable t2) { return "{\"ok\":false,\"error\":\"request failed\"}"; }
        }
    }

    /** 供标签页缩略图兜底：纯色渐变 + 域名首字，避免空白灰块。 */
    public static Bitmap makeFallbackThumb(Context ctx, String title, String host) {
        int w = 360, h = 720;
        try {
            android.util.DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
            int dw = Math.max(1, dm.widthPixels), dh = Math.max(1, dm.heightPixels);
            float ratio = dh / (float) dw;
            if (ratio >= 1f) {
                if (ratio > 2.25f) ratio = 2.25f;
                w = 360; h = Math.max(480, Math.round(w * ratio));
            } else {
                float inv = dw / (float) dh;
                if (inv > 2.25f) inv = 2.25f;
                h = 360; w = Math.max(480, Math.round(h * inv));
            }
        } catch (Throwable ignore) {}
        int maxDim = 900;
        if (w > maxDim || h > maxDim) {
            float sc = maxDim / (float) Math.max(w, h);
            w = Math.max(180, Math.round(w * sc)); h = Math.max(180, Math.round(h * sc));
        }
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF0E0B17);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        try {
            android.graphics.LinearGradient lg = new android.graphics.LinearGradient(0, 0, w, h,
                    new int[]{0xFF2A1D4D, 0xFF161026, 0xFF231A3D}, null, android.graphics.Shader.TileMode.CLAMP);
            p.setShader(lg); c.drawRect(0, 0, w, h, p); p.setShader(null);
        } catch (Throwable ignore) {}
        float minSide = Math.min(w, h);
        p.setColor(0x339D7BFF); c.drawCircle(w - minSide * 0.16f, minSide * 0.18f, minSide * 0.34f, p);
        p.setColor(0xFF8B5CF6); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(2f, minSide * 0.008f));
        float pad = minSide * 0.055f;
        c.drawRoundRect(new android.graphics.RectF(pad, pad, w - pad, h - pad), pad * 0.9f, pad * 0.9f, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFF3EEFF); p.setTextAlign(Paint.Align.CENTER); p.setFakeBoldText(true);
        String initial = "◈";
        if (host != null && !host.trim().isEmpty()) {
            String hh = host.replace("www.", "");
            if (!hh.isEmpty()) initial = hh.substring(0, 1).toUpperCase(Locale.US);
        }
        p.setTextSize(minSide * 0.30f);
        c.drawText(initial, w / 2f, h * 0.44f + minSide * 0.03f, p);
        p.setFakeBoldText(false);
        p.setTextSize(Math.max(12f, minSide * 0.058f));
        p.setColor(0xFFD7C8FF);
        String t = title == null ? "" : title.trim();
        if (t.length() > 18) t = t.substring(0, 18) + "…";
        if (host != null && !host.trim().isEmpty()) t = t + (t.isEmpty() ? "" : "  ·  ") + host.replace("www.", "");
        if (t.length() > 26) t = t.substring(0, 26) + "…";
        c.drawText(t, w / 2f, h - pad * 1.55f, p);
        return bmp;
    }
}