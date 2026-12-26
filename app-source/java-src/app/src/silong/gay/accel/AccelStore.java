package silong.gay.accel;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

/** 内置加速器：订阅抓取、节点解析与 sing-box 配置生成（awesome-vpn / sing-box 1.14）。 */
public final class AccelStore {
    private AccelStore() {}

    public static final String PREF = "silong_accel";
    public static final String KEY_CONFIG = "raw_config";
    public static final String KEY_SELECTED = "selected_tag";
    public static final String KEY_CUSTOM_SOURCE = "custom_source";
    public static final String KEY_ALLOW_APPS = "allow_apps";
    public static final String KEY_UPDATED = "updated_at";
    public static final String KEY_LAST_SOURCE = "last_source";
    public static final String ASSET_SNAPSHOT = "accel/awesome-sing-box.json";
    public static final String DEFAULT_SOURCE = "https://cdn.jsdelivr.net/gh/awesome-vpn/awesome-vpn@master/sing-box.json";
    public static final String[] BUILTIN_SOURCES = new String[]{
            "https://cdn.jsdelivr.net/gh/awesome-vpn/awesome-vpn@master/sing-box.json",
            "https://raw.githubusercontent.com/awesome-vpn/awesome-vpn/master/sing-box.json",
            "https://fastly.jsdelivr.net/gh/awesome-vpn/awesome-vpn@master/sing-box.json"
    };
    // 当前 libbox 构建不含 with_quic / with_wireguard，仅放出已编译且支持的类型。
    private static final String[] SUPPORTED = new String[]{"vless", "vmess", "trojan", "shadowsocks", "socks", "http"};
    public static final String AUTO_TAG = "Auto";

    public static final class Node {
        public String tag;
        public String rawTag;
        public String type;
        public String server;
        public int port;
        public String title;
        public String code;
        public String source;

        public String describe() {
            return (title == null || title.length() == 0 ? tag : title)
                    + " · " + (type == null ? "" : type.toUpperCase(Locale.US))
                    + " · " + server + ":" + port;
        }
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static String readAsset(Context c) {
        InputStream in = null;
        try {
            in = c.getApplicationContext().getAssets().open(ASSET_SNAPSHOT);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return new String(out.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return "";
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignore) {}
        }
    }

    /** 优先本地已缓存的订阅；没有缓存时退回随包内置快照。 */
    public static String readRaw(Context c) {
        String s = prefs(c).getString(KEY_CONFIG, "");
        if (isUsableConfig(s)) return s;
        return readAsset(c);
    }

    public static boolean isUsableConfig(String s) {
        if (s == null || s.length() < 20) return false;
        try {
            JSONObject o = new JSONObject(s);
            JSONArray arr = o.optJSONArray("outbounds");
            return arr != null && arr.length() > 0;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String getSelectedTag(Context c) {
        return prefs(c).getString(KEY_SELECTED, AUTO_TAG);
    }

    public static void setSelectedTag(Context c, String tag) {
        prefs(c).edit().putString(KEY_SELECTED, tag == null || tag.length() == 0 ? AUTO_TAG : tag).apply();
    }

    public static String getCustomSource(Context c) {
        return prefs(c).getString(KEY_CUSTOM_SOURCE, "");
    }

    public static void setCustomSource(Context c, String url) {
        if (url == null) url = "";
        prefs(c).edit().putString(KEY_CUSTOM_SOURCE, url.trim()).apply();
    }
    /** 分应用分流白名单：空集合表示所有外部应用走全局 VPN；非空表示仅勾选的应用走 VPN。 */
    public static Set<String> getAllowApps(Context c) {
        Set<String> out = new LinkedHashSet<String>();
        try {
            String raw = prefs(c).getString(KEY_ALLOW_APPS, "");
            if (raw != null && raw.length() > 0) {
                String[] parts = raw.split("\\n");
                for (String p : parts) {
                    if (p == null) continue;
                    p = p.trim();
                    if (p.length() > 0) out.add(p);
                }
            }
        } catch (Throwable ignore) {}
        return out;
    }

    public static void setAllowApps(Context c, Set<String> pkgs) {
        StringBuilder sb = new StringBuilder();
        if (pkgs != null) {
            for (String p : pkgs) {
                if (p == null) continue;
                p = p.trim();
                if (p.length() == 0 || p.indexOf('\n') >= 0) continue;
                if (sb.length() > 0) sb.append('\n');
                sb.append(p);
            }
        }
        prefs(c).edit().putString(KEY_ALLOW_APPS, sb.toString()).apply();
    }

    public static long getUpdatedAt(Context c) {
        return prefs(c).getLong(KEY_UPDATED, 0L);
    }

    public static String getLastSource(Context c) {
        return prefs(c).getString(KEY_LAST_SOURCE, "");
    }

    public static String formatTime(long ms) {
        if (ms <= 0) return "内置快照";
        try {
            SimpleDateFormat f = new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA);
            f.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
            return f.format(new Date(ms));
        } catch (Throwable t) {
            return "已更新";
        }
    }

    public static String sourceLabel(Context c, boolean custom) {
        if (custom) return "自定义订阅";
        String src = getLastSource(c);
        if (src == null || src.length() == 0) return "awesome-vpn · 内置快照";
        if (src.contains("jsdelivr")) return "awesome-vpn · jsDelivr";
        if (src.contains("githubusercontent")) return "awesome-vpn · GitHub Raw";
        return "awesome-vpn · 订阅";
    }

    private static boolean isIpLiteral(String s) {
        if (s == null) return false;
        s = s.trim();
        if (s.length() == 0) return false;
        if (s.indexOf(':') >= 0) return true; // IPv6
        String[] p = s.split("\\.");
        if (p.length != 4) return false;
        for (String x : p) {
            try {
                int v = Integer.parseInt(x);
                if (v < 0 || v > 255) return false;
            } catch (Throwable t) {
                return false;
            }
        }
        return true;
    }

    private static boolean supported(String type) {
        if (type == null) return false;
        for (String s : SUPPORTED) if (s.equalsIgnoreCase(type)) return true;
        return false;
    }

    private static String cleanTag(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 0x20 && ch != 0xFE0F && ch != 0x200D && !(ch >= 0xD800 && ch <= 0xDFFF) && ch != 0x2600) {
                sb.append(ch);
            }
        }
        String r = sb.toString();
        while (r.startsWith(" ") || r.startsWith("-") || r.startsWith("|")) r = r.substring(1);
        return r.trim();
    }

    private static final String[][] COUNTRIES = new String[][]{
            {"United States", "美国", "US"}, {"USA", "美国", "US"}, {"Canada", "加拿大", "CA"},
            {"Netherlands", "荷兰", "NL"}, {"Germany", "德国", "DE"}, {"France", "法国", "FR"},
            {"United Kingdom", "英国", "UK"}, {"Japan", "日本", "JP"}, {"Singapore", "新加坡", "SG"},
            {"Hong Kong", "香港", "HK"}, {"Taiwan", "台湾", "TW"}, {"Korea", "韩国", "KR"},
            {"Australia", "澳大利亚", "AU"}, {"Russia", "俄罗斯", "RU"}, {"Finland", "芬兰", "FI"},
            {"Sweden", "瑞典", "SE"}, {"Switzerland", "瑞士", "CH"}, {"Turkey", "土耳其", "TR"},
            {"India", "印度", "IN"}, {"Brazil", "巴西", "BR"}, {"Poland", "波兰", "PL"},
            {"Austria", "奥地利", "AT"}, {"Italy", "意大利", "IT"}, {"Spain", "西班牙", "ES"}
    };

    private static void fillRegion(Node n, String rawTag) {
        String t = rawTag == null ? "" : rawTag;
        String code = "";
        String countryCn = "";
        String rest = t;
        for (String[] c : COUNTRIES) {
            int idx = t.toLowerCase(Locale.US).indexOf(c[0].toLowerCase(Locale.US));
            if (idx >= 0) {
                countryCn = c[1];
                code = c[2];
                rest = t.substring(idx + c[0].length());
                break;
            }
        }
        String src = "";
        int lb = t.indexOf('[');
        if (lb >= 0) {
            src = t.substring(lb).trim();
            if (src.endsWith("]")) src = src.substring(0, src.length() - 1).trim();
        }
        if (countryCn.length() == 0) {
            String left = lb >= 0 ? t.substring(0, lb) : t;
            left = cleanTag(left);
            if (left.length() == 0) left = "节点";
            String[] seg = left.split("/");
            countryCn = seg[0].trim();
            if (countryCn.length() > 12) countryCn = countryCn.substring(0, 12);
            rest = seg.length > 1 ? "/" + seg[1] : "";
            if (code.length() == 0) {
                if (countryCn.equals("节点")) code = "NET";
                else if (countryCn.length() >= 2 && countryCn.charAt(0) < 128) code = countryCn.substring(0, 2).toUpperCase(Locale.US);
                else code = "NET";
            }
        }
        String city = rest == null ? "" : rest.replace("/", " ").replace("#", "").trim();
        n.code = code;
        n.source = src;
        n.title = city.length() > 0 ? countryCn + " · " + city : countryCn;
    }

    public static List<Node> parseNodes(String rawJson) {
        List<Node> list = new ArrayList<Node>();
        if (!isUsableConfig(rawJson)) return list;
        Set<String> used = new HashSet<String>();
        try {
            JSONObject root = new JSONObject(rawJson);
            JSONArray arr = root.optJSONArray("outbounds");
            if (arr == null) return list;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String type = o.optString("type", "");
                if (!supported(type)) continue;
                String server = o.optString("server", "").trim();
                int port = o.optInt("server_port", o.optInt("port", 0));
                if (server.length() == 0 || port <= 0 || port > 65535) continue;
                if (!isIpLiteral(server)) continue; // 节点服务器用 IP，避免代理启动前 DNS 循环依赖
                String rawTag = cleanTag(o.optString("tag", ""));
                if (rawTag.length() == 0) rawTag = "节点 " + (list.size() + 1);
                String tag = rawTag;
                int dup = 2;
                while (used.contains(tag)) tag = rawTag + " #" + (dup++);
                used.add(tag);
                Node n = new Node();
                n.tag = tag;
                n.rawTag = rawTag;
                n.type = type.toLowerCase(Locale.US);
                n.server = server;
                n.port = port;
                fillRegion(n, rawTag);
                list.add(n);
            }
        } catch (Throwable ignore) {}
        return list;
    }

    private static JSONArray copyOutbounds(String rawJson, List<Node> out) throws Exception {
        JSONArray src = new JSONObject(rawJson).optJSONArray("outbounds");
        JSONArray nodes = new JSONArray();
        if (src == null) return nodes;
        Set<String> used = new HashSet<String>();
        for (int i = 0; i < src.length(); i++) {
            JSONObject o = src.optJSONObject(i);
            if (o == null) continue;
            String type = o.optString("type", "");
            if (!supported(type)) continue;
            String server = o.optString("server", "").trim();
            int port = o.optInt("server_port", o.optInt("port", 0));
            if (server.length() == 0 || port <= 0 || port > 65535 || !isIpLiteral(server)) continue;
            JSONObject cp = new JSONObject(o.toString());
            String rawTag = cleanTag(cp.optString("tag", ""));
            if (rawTag.length() == 0) rawTag = "节点 " + (nodes.length() + 1);
            String tag = rawTag;
            int dup = 2;
            while (used.contains(tag)) tag = rawTag + " #" + (dup++);
            used.add(tag);
            cp.put("tag", tag);
            nodes.put(cp);
            if (out != null) {
                Node n = new Node();
                n.tag = tag;
                n.rawTag = rawTag;
                n.type = type.toLowerCase(Locale.US);
                n.server = server;
                n.port = port;
                fillRegion(n, rawTag);
                out.add(n);
            }
        }
        return nodes;
    }

    /** 生成带 tun 入站、自动优选 DNS 与最终出站的 sing-box 1.14 配置。 */
    public static String buildConfig(String rawJson, String selectedTag) throws Exception {
        JSONArray nodes = copyOutbounds(rawJson, null);
        if (nodes.length() == 0) throw new Exception("订阅里没有可用的 vless / shadowsocks 节点");
        JSONArray tags = new JSONArray();
        for (int i = 0; i < nodes.length(); i++) tags.put(nodes.optJSONObject(i).optString("tag"));
        JSONArray outbounds = new JSONArray();
        for (int i = 0; i < nodes.length(); i++) outbounds.put(nodes.get(i));
        JSONObject auto = new JSONObject();
        auto.put("type", "urltest");
        auto.put("tag", AUTO_TAG);
        auto.put("outbounds", tags);
        auto.put("url", "https://www.gstatic.com/generate_204");
        auto.put("interval", "3m");
        auto.put("tolerance", 80);
        outbounds.put(auto);
        JSONObject direct = new JSONObject();
        direct.put("type", "direct");
        direct.put("tag", "direct");
        outbounds.put(direct);

        String finalTag = AUTO_TAG;
        // 用精确匹配确认所选节点仍在订阅中
        if (selectedTag != null && selectedTag.length() > 0 && !AUTO_TAG.equals(selectedTag)) {
            for (int i = 0; i < tags.length(); i++) {
                if (selectedTag.equals(tags.optString(i))) { finalTag = selectedTag; break; }
            }
        }

        JSONObject dns = new JSONObject();
        JSONArray servers = new JSONArray();
        JSONObject remote = new JSONObject();
        remote.put("type", "https");
        remote.put("tag", "dns-remote");
        remote.put("server", "1.1.1.1");
        remote.put("detour", AUTO_TAG);
        servers.put(remote);
        dns.put("servers", servers);
        dns.put("final", "dns-remote");

        JSONArray inbounds = new JSONArray();
        JSONObject tun = new JSONObject();
        tun.put("type", "tun");
        tun.put("tag", "tun-in");
        JSONArray addr = new JSONArray();
        addr.put("172.19.0.1/30");
        addr.put("fdfe:dcba:9876::1/126");
        tun.put("address", addr);
        tun.put("mtu", 9000);
        tun.put("auto_route", true);
        tun.put("strict_route", true);
        tun.put("stack", "system");
        inbounds.put(tun);
        // 本地 mixed 代理：给“标签页独立分流”用，本 App 自身被排除在系统 VPN 外，
        // 开启加速的标签页由 WebView 拦截器经此代理走 sing-box，其余标签页保持直连。
        JSONObject mixed = new JSONObject();
        mixed.put("type", "mixed");
        mixed.put("tag", "local-mixed");
        mixed.put("listen", "127.0.0.1");
        mixed.put("listen_port", 20808);
        inbounds.put(mixed);

        JSONArray rules = new JSONArray();
        JSONObject sniff = new JSONObject();
        sniff.put("action", "sniff");
        rules.put(sniff);
        JSONObject hijack = new JSONObject();
        hijack.put("protocol", "dns");
        hijack.put("action", "hijack-dns");
        rules.put(hijack);
        JSONObject priv = new JSONObject();
        priv.put("ip_is_private", true);
        priv.put("outbound", "direct");
        rules.put(priv);

        JSONObject route = new JSONObject();
        route.put("auto_detect_interface", true);
        route.put("final", finalTag);
        route.put("rules", rules);

        JSONObject log = new JSONObject();
        log.put("level", "warn");
        log.put("timestamp", false);

        JSONObject root = new JSONObject();
        root.put("log", log);
        root.put("dns", dns);
        root.put("inbounds", inbounds);
        root.put("outbounds", outbounds);
        root.put("route", route);
        return root.toString();
    }

    /** 生成并返回当前选中节点对应的最终配置（构建失败抛出异常）。 */
    public static String buildCurrentConfig(Context c) throws Exception {
        return buildConfig(readRaw(c), getSelectedTag(c));
    }

    private static String readStream(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n, total = 0;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > 2 * 1024 * 1024) throw new Exception("订阅内容过大");
            out.write(buf, 0, n);
        }
        return new String(out.toByteArray(), "UTF-8");
    }

    /** 拉取远程 sing-box JSON 订阅；成功后写入本地缓存并记录来源与时间。 */
    public static boolean fetchAndSave(Context c, String url) throws Exception {
        if (url == null || !(url.startsWith("http://") || url.startsWith("https://"))) {
            throw new Exception("订阅地址必须是 http(s) 链接");
        }
        HttpURLConnection conn = null;
        InputStream in = null;
        try {
            URL u = new URL(url);
            conn = (HttpURLConnection) u.openConnection();
            conn.setConnectTimeout(9000);
            conn.setReadTimeout(15000);
            conn.setRequestMethod("GET");
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("Accept", "application/json, text/plain, */*");
            conn.setRequestProperty("User-Agent", "SilongResource/10.6.0");
            conn.setRequestProperty("Cache-Control", "no-cache");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
            in = conn.getInputStream();
            String body = readStream(in);
            if (!isUsableConfig(body)) throw new Exception("返回内容不是 sing-box 配置");
            List<Node> nodes = parseNodes(body);
            if (nodes.size() == 0) throw new Exception("没有可用的 vless / shadowsocks 节点");
            prefs(c).edit()
                    .putString(KEY_CONFIG, body)
                    .putLong(KEY_UPDATED, System.currentTimeMillis())
                    .putString(KEY_LAST_SOURCE, url)
                    .apply();
            return true;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignore) {}
            try { if (conn != null) conn.disconnect(); } catch (Throwable ignore) {}
        }
    }

    /** 依次尝试 awesome-vpn 的官方镜像，返回成功的 URL；全部失败抛出最后错误。 */
    public static String fetchBuiltin(Context c) throws Exception {
        Exception last = null;
        for (String url : BUILTIN_SOURCES) {
            try {
                fetchAndSave(c, url);
                return url;
            } catch (Throwable t) {
                last = t instanceof Exception ? (Exception) t : new Exception(t.getMessage());
            }
        }
        throw last == null ? new Exception("全部订阅镜像均不可用") : last;
    }

    public static String fetchCurrent(Context c) throws Exception {
        String custom = getCustomSource(c);
        if (custom != null && custom.length() > 0) {
            fetchAndSave(c, custom);
            return custom;
        }
        return fetchBuiltin(c);
    }

    public static int countSupportedNodes(Context c) {
        return parseNodes(readRaw(c)).size();
    }
}