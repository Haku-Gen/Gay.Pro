package silong.hot;
import silong.gay.*;

import java.util.Locale;
import java.util.regex.Pattern;

/** 本地服务（Tavern / 模型上传 / 本地镜像）防 DNS rebinding 与跨站请求。 */
public final class LocalGuard {
    private static final Pattern LOCAL_HOST = Pattern.compile("^(127\\.0\\.0\\.1|localhost)(:\\d{1,5})?$");

    private LocalGuard() {}

    private static String authority(String s) {
        if (s == null) return "";
        String v = s.trim().toLowerCase(Locale.US);
        if (v.isEmpty()) return "";
        // 必须是 host 或 host:port；禁止 userinfo / 路径 / 空白
        if (v.indexOf('@') >= 0 || v.indexOf('/') >= 0 || v.indexOf('\\') >= 0 || v.indexOf(' ') >= 0 || v.indexOf('\t') >= 0) return "";
        return v;
    }

    private static boolean localHost(String h) {
        if (h == null) return false;
        String a = authority(h);
        // 拒绝 127.0.0.1:port@evil 之类的畸形 host
        if (!LOCAL_HOST.matcher(a).matches()) return false;
        int c = a.indexOf(':');
        if (c > 0) {
            try { int p = Integer.parseInt(a.substring(c + 1)); return p >= 1 && p <= 65535; }
            catch (Throwable ignore) { return false; }
        }
        return true;
    }

    public static boolean originOk(String origin) {
        if (origin == null) return true; // 无 Origin：顶层导航/普通 GET
        String lower = origin.trim().toLowerCase(Locale.US);
        // 11.2.0：允许巳泷资源库官方网页版连接同一手机上的本机服务（用于网页版接管手机）。
        // 只放行官方 GitHub Pages 源，其他网站依旧被拦截，避免任意网页读取本机无障碍能力。
        if ("https://haku-gen.github.io".equals(lower)) return true;
        if (!lower.startsWith("http://")) return false;
        String rest = lower.substring(7);
        int slash = rest.indexOf('/');
        if (slash >= 0) return false; // Origin 头不允许带路径
        return localHost(rest);
    }

    public static boolean hostOk(String host) {
        return host == null || localHost(host);
    }

    /** 读 HTTP 头时逐行调用：非法 Origin/Host 立即抛 SecurityException 让连接返回错误。 */
    public static void checkHeader(String line) {
        if (line == null) return;
        int i = line.indexOf(':');
        if (i <= 0) return;
        String k = line.substring(0, i).trim();
        String v = line.substring(i + 1).trim();
        if (("origin".equalsIgnoreCase(k) && !originOk(v)) || ("host".equalsIgnoreCase(k) && !hostOk(v))) {
            throw new SecurityException("blocked cross-site request");
        }
    }
}
