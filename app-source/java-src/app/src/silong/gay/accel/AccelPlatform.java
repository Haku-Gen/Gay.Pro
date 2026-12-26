package silong.gay.accel;

import android.content.Context;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.Process;
import android.system.OsConstants;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import io.nekohasekai.libbox.BridgeOptions;
import io.nekohasekai.libbox.BridgeSession;
import io.nekohasekai.libbox.ConnectionOwner;
import io.nekohasekai.libbox.ExchangeContext;
import io.nekohasekai.libbox.InterfaceUpdateListener;
import io.nekohasekai.libbox.Libbox;
import io.nekohasekai.libbox.LocalDNSTransport;
import io.nekohasekai.libbox.NeighborUpdateListener;
import io.nekohasekai.libbox.NetworkInterfaceIterator;
import io.nekohasekai.libbox.Notification;
import io.nekohasekai.libbox.PlatformInterface;
import io.nekohasekai.libbox.PlatformUser;
import io.nekohasekai.libbox.RoutePrefix;
import io.nekohasekai.libbox.RoutePrefixIterator;
import io.nekohasekai.libbox.ShellSession;
import io.nekohasekai.libbox.StringBox;
import io.nekohasekai.libbox.StringIterator;
import io.nekohasekai.libbox.TunOptions;
import io.nekohasekai.libbox.WIFIState;

/** libbox PlatformInterface 的 Android 实现，参考官方 SFA / react-native-singbox 的稳定流程。 */
public final class AccelPlatform implements PlatformInterface {
    private final SilongVpnService service;
    private final ConnectivityManager connectivity;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Object lock = new Object();
    private volatile InterfaceUpdateListener updateListener;
    private ConnectivityManager.NetworkCallback networkCallback;
    private Network defaultNetwork;
    private boolean monitorRegistered = false;
    private String lastInterfaceName = null;
    private int lastInterfaceIndex = -1;

    public AccelPlatform(SilongVpnService service) {
        this.service = service;
        this.connectivity = (ConnectivityManager) service.getSystemService(Context.CONNECTIVITY_SERVICE);
    }

    private static final class StringArray implements StringIterator {
        private final Iterator<String> it;
        StringArray(Iterator<String> it) { this.it = it; }
        @Override public boolean hasNext() { return it != null && it.hasNext(); }
        @Override public int len() { return 0; }
        @Override public String next() { return it.next(); }
    }

    private static final class InterfaceArray implements NetworkInterfaceIterator {
        private final Iterator<io.nekohasekai.libbox.NetworkInterface> it;
        InterfaceArray(List<io.nekohasekai.libbox.NetworkInterface> list) { this.it = list.iterator(); }
        @Override public boolean hasNext() { return it.hasNext(); }
        @Override public io.nekohasekai.libbox.NetworkInterface next() { return it.next(); }
    }

    /** 本地 DNS：本应用已从 VPN 排除，因此 InetAddress 走底层真实网络，不需要 DnsResolver 异步回调。 */
    private final class LocalDns implements LocalDNSTransport {
        @Override public boolean raw() { return false; }
        @Override public void exchange(ExchangeContext ctx, byte[] message) throws Exception {
            throw new Exception("android: raw local DNS is not supported");
        }
        @Override public void lookup(ExchangeContext ctx, String network, String domain) throws Exception {
            try {
                InetAddress[] ans = InetAddress.getAllByName(domain);
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < ans.length; i++) {
                    if (ans[i] == null) continue;
                    String host = ans[i].getHostAddress();
                    if (host == null) continue;
                    int pct = host.indexOf('%');
                    if (pct >= 0) host = host.substring(0, pct);
                    if (sb.length() > 0) sb.append('\n');
                    sb.append(host);
                }
                ctx.success(sb.toString());
            } catch (UnknownHostException e) {
                ctx.errorCode(3);
            }
        }
    }

    private final LocalDns localDns = new LocalDns();

    @Override public LocalDNSTransport localDNSTransport() { return localDns; }

    private boolean isVpnNetwork(Network n) {
        try {
            if (n == null || connectivity == null) return false;
            NetworkCapabilities nc = connectivity.getNetworkCapabilities(n);
            return nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
        } catch (Throwable t) { return false; }
    }

    private Network pickUnderlyingNetwork() {
        try {
            if (connectivity == null) return null;
            Network active = connectivity.getActiveNetwork();
            if (active != null && !isVpnNetwork(active)) return active;
            Network[] all = connectivity.getAllNetworks();
            if (all != null) {
                for (int i = 0; i < all.length; i++) {
                    Network n = all[i];
                    if (n == null || isVpnNetwork(n)) continue;
                    NetworkCapabilities nc = connectivity.getNetworkCapabilities(n);
                    if (nc != null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return n;
                }
            }
            return active != null && !isVpnNetwork(active) ? active : null;
        } catch (Throwable t) { return null; }
    }

    private void updateDefaultNetwork(Network n) {
        if (n != null && isVpnNetwork(n)) return;
        defaultNetwork = n;
        dispatchDefaultInterface();
    }

    private void dispatchDefaultInterface() {
        final InterfaceUpdateListener l = updateListener;
        if (l == null) return;
        final Network n = defaultNetwork != null ? defaultNetwork : pickUnderlyingNetwork();
        if (n == null) {
            safeUpdate(l, "", -1);
            return;
        }
        LinkProperties lp = null;
        try { lp = connectivity.getLinkProperties(n); } catch (Throwable ignore) {}
        String name = lp == null ? null : lp.getInterfaceName();
        if (name == null || name.length() == 0) {
            // 网络刚切换时 LinkProperties 可能还没就绪，短延迟重试几次
            mainHandler.postDelayed(new Runnable() {
                @Override public void run() {
                    if (updateListener == l) dispatchDefaultInterface();
                }
            }, 160);
            return;
        }
        int index = -1;
        try {
            java.net.NetworkInterface jni = java.net.NetworkInterface.getByName(name);
            if (jni != null) index = jni.getIndex();
        } catch (Throwable ignore) {}
        safeUpdate(l, name, index);
    }

    private void safeUpdate(InterfaceUpdateListener l, String name, int index) {
        try {
            synchronized (lock) {
                if (name != null && name.length() > 0) {
                    lastInterfaceName = name;
                    lastInterfaceIndex = index;
                }
                l.updateDefaultInterface(name == null ? "" : name, index, false, false);
            }
        } catch (Throwable t) {
            AccelLog.log(service, "updateDefaultInterface failed: " + t);
        }
    }

    /** 在 startOrReloadService 之前由服务主动调用，与官方流程一致。 */
    public void startDefaultNetworkMonitor() {
        synchronized (lock) {
            if (monitorRegistered) return;
            if (connectivity == null) return;
            networkCallback = new ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(Network network) { updateDefaultNetwork(network); }
                @Override public void onCapabilitiesChanged(Network network, NetworkCapabilities caps) {
                    if (network != null && network.equals(defaultNetwork)) dispatchDefaultInterface();
                }
                @Override public void onLost(Network network) {
                    if (network != null && network.equals(defaultNetwork)) {
                        updateDefaultNetwork(pickUnderlyingNetwork());
                    }
                }
            };
            boolean ok = false;
            try {
                NetworkRequest req = new NetworkRequest.Builder()
                        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED)
                        .build();
                if (Build.VERSION.SDK_INT >= 31) {
                    connectivity.registerBestMatchingNetworkCallback(req, networkCallback, mainHandler);
                } else if (Build.VERSION.SDK_INT >= 26) {
                    connectivity.registerDefaultNetworkCallback(networkCallback, mainHandler);
                } else {
                    connectivity.registerDefaultNetworkCallback(networkCallback);
                }
                ok = true;
            } catch (Throwable t) {
                try { connectivity.registerDefaultNetworkCallback(networkCallback); ok = true; } catch (Throwable ignore) {}
            }
            monitorRegistered = ok;
            defaultNetwork = pickUnderlyingNetwork();
            if (ok) dispatchDefaultInterface();
        }
    }

    @Override public void startDefaultInterfaceMonitor(InterfaceUpdateListener listener) throws Exception {
        // 不再先传 null 抢先注册：这里只登记 libbox 的 listener，并立即回推当前真实默认网卡
        updateListener = listener;
        synchronized (lock) {
            defaultNetwork = pickUnderlyingNetwork();
        }
        dispatchDefaultInterface();
    }

    @Override public void closeDefaultInterfaceMonitor(InterfaceUpdateListener listener) throws Exception {
        updateListener = null;
    }

    private void unregisterMonitor() {
        synchronized (lock) {
            if (!monitorRegistered) return;
            monitorRegistered = false;
            try {
                if (networkCallback != null && connectivity != null) connectivity.unregisterNetworkCallback(networkCallback);
            } catch (Throwable ignore) {}
            networkCallback = null;
            defaultNetwork = null;
        }
    }

    public void stop() {
        updateListener = null;
        unregisterMonitor();
    }

    @Override public void autoDetectInterfaceControl(int fd) throws Exception {
        service.protectSocket(fd);
    }

    @Override public void cancelNotification(String identifier, int typeId) throws Exception {}
    @Override public void checkPlatformShell() throws Exception { throw new Exception("android: platform shell is not enabled"); }
    @Override public void clearDNSCache() {}
    @Override public void closeNeighborMonitor(NeighborUpdateListener listener) throws Exception {}

    @Override public BridgeSession createBridge(BridgeOptions options) throws Exception {
        throw new Exception("android: platform bridge is not enabled");
    }

    @Override public ConnectionOwner findConnectionOwner(int ipProtocol, String sourceAddress, int sourcePort,
                                                         String destinationAddress, int destinationPort) throws Exception {
        if (Build.VERSION.SDK_INT < 29 || connectivity == null) return null;
        InetSocketAddress src = new InetSocketAddress(InetAddress.getByName(sourceAddress), sourcePort);
        InetSocketAddress dst = new InetSocketAddress(InetAddress.getByName(destinationAddress), destinationPort);
        int uid = connectivity.getConnectionOwnerUid(ipProtocol, src, dst);
        if (uid == Process.INVALID_UID) throw new Exception("android: connection owner not found");
        ConnectionOwner owner = new ConnectionOwner();
        owner.setUserId(uid);
        PackageManager pm = service.getPackageManager();
        String[] pkgs = pm != null ? pm.getPackagesForUid(uid) : null;
        owner.setUserName(pkgs != null && pkgs.length > 0 ? pkgs[0] : "");
        List<String> names = new ArrayList<String>();
        if (pkgs != null) Collections.addAll(names, pkgs);
        owner.setAndroidPackageNames(new StringArray(names.iterator()));
        return owner;
    }

    @Override public NetworkInterfaceIterator getInterfaces() throws Exception {
        List<io.nekohasekai.libbox.NetworkInterface> out = new ArrayList<io.nekohasekai.libbox.NetworkInterface>();
        if (connectivity == null) return new InterfaceArray(out);
        try {
            Network[] nets = connectivity.getAllNetworks();
            if (nets == null) return new InterfaceArray(out);
            Enumeration<java.net.NetworkInterface> allEn = java.net.NetworkInterface.getNetworkInterfaces();
            List<java.net.NetworkInterface> jlist = allEn == null ? new ArrayList<java.net.NetworkInterface>()
                    : Collections.list(allEn);
            for (Network net : nets) {
                if (net == null || isVpnNetwork(net)) continue;
                LinkProperties lp = connectivity.getLinkProperties(net);
                NetworkCapabilities nc = connectivity.getNetworkCapabilities(net);
                if (lp == null || nc == null) continue;
                String name = lp.getInterfaceName();
                if (name == null || name.length() == 0 || name.startsWith("tun")) continue;
                java.net.NetworkInterface jni = null;
                for (java.net.NetworkInterface x : jlist) {
                    if (name.equals(x.getName())) { jni = x; break; }
                }
                if (jni == null || !jni.isUp()) continue;
                io.nekohasekai.libbox.NetworkInterface bi = new io.nekohasekai.libbox.NetworkInterface();
                bi.setName(name);
                bi.setIndex(jni.getIndex());
                List<String> dns = new ArrayList<String>();
                if (lp.getDnsServers() != null) {
                    for (InetAddress a : lp.getDnsServers()) if (a != null) dns.add(a.getHostAddress());
                }
                bi.setDNSServer(new StringArray(dns.iterator()));
                int type = Libbox.InterfaceTypeOther;
                if (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) type = Libbox.InterfaceTypeWIFI;
                else if (nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) type = Libbox.InterfaceTypeCellular;
                else if (nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) type = Libbox.InterfaceTypeEthernet;
                bi.setType(type);
                int mtu = 1500;
                try { mtu = jni.getMTU(); } catch (Throwable ignore) {}
                bi.setMTU(mtu > 0 ? mtu : 1500);
                List<String> addrs = new ArrayList<String>();
                if (jni.getInterfaceAddresses() != null) {
                    for (java.net.InterfaceAddress ia : jni.getInterfaceAddresses()) {
                        if (ia == null || ia.getAddress() == null) continue;
                        String host = ia.getAddress().getHostAddress();
                        if (host == null) continue;
                        int slash = host.indexOf('%');
                        if (slash >= 0) host = host.substring(0, slash);
                        addrs.add(host + "/" + ia.getNetworkPrefixLength());
                    }
                }
                bi.setAddresses(new StringArray(addrs.iterator()));
                int flags = 0;
                if (nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) flags |= OsConstants.IFF_UP | OsConstants.IFF_RUNNING;
                try {
                    if (jni.isLoopback()) flags |= OsConstants.IFF_LOOPBACK;
                    if (jni.isPointToPoint()) flags |= OsConstants.IFF_POINTOPOINT;
                    if (jni.supportsMulticast()) flags |= OsConstants.IFF_MULTICAST;
                } catch (Throwable ignore) {}
                bi.setFlags(flags);
                bi.setMetered(!nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED));
                out.add(bi);
            }
        } catch (Throwable t) {
            AccelLog.log(service, "getInterfaces failed: " + t);
        }
        return new InterfaceArray(out);
    }

    @Override public boolean includeAllNetworks() { return false; }
    @Override public String lookupSFTPServer() throws Exception { throw new Exception("android: platform shell is not enabled"); }
    @Override public PlatformUser lookupUser(String username) throws Exception { throw new Exception("android: platform shell is not enabled"); }
    @Override public ShellSession openShellSession(PlatformUser user, String command, StringIterator environ,
                                                   String term, int rows, int cols) throws Exception {
        throw new Exception("android: platform shell is not enabled");
    }

    private static final class Api33 {
        @android.annotation.TargetApi(33)
        static void addRoutes(SilongVpnService service, android.net.VpnService.Builder builder, TunOptions options) throws Exception {
            RoutePrefixIterator r4 = options.getInet4RouteAddress();
            if (r4 != null && r4.hasNext()) {
                while (r4.hasNext()) {
                    RoutePrefix p = r4.next();
                    if (p != null) builder.addRoute(new android.net.IpPrefix(InetAddress.getByName(p.address()), p.prefix()));
                }
            } else {
                builder.addRoute("0.0.0.0", 0);
            }
            RoutePrefixIterator r6 = options.getInet6RouteAddress();
            if (r6 != null && r6.hasNext()) {
                while (r6.hasNext()) {
                    RoutePrefix p = r6.next();
                    if (p != null) builder.addRoute(new android.net.IpPrefix(InetAddress.getByName(p.address()), p.prefix()));
                }
            } else {
                builder.addRoute("::", 0);
            }
            RoutePrefixIterator e4 = options.getInet4RouteExcludeAddress();
            while (e4 != null && e4.hasNext()) {
                RoutePrefix p = e4.next();
                if (p != null) builder.excludeRoute(new android.net.IpPrefix(InetAddress.getByName(p.address()), p.prefix()));
            }
            RoutePrefixIterator e6 = options.getInet6RouteExcludeAddress();
            while (e6 != null && e6.hasNext()) {
                RoutePrefix p = e6.next();
                if (p != null) builder.excludeRoute(new android.net.IpPrefix(InetAddress.getByName(p.address()), p.prefix()));
            }
        }
    }

    @Override public int openTun(TunOptions options) throws Exception {
        if (android.net.VpnService.prepare(service) != null) throw new Exception("android: missing vpn permission");
        android.net.VpnService.Builder builder = service.new Builder()
                .setSession("巳泷加速器")
                .setMtu(Math.max(1280, options.getMTU()));
        if (Build.VERSION.SDK_INT >= 29) builder.setMetered(false);

        RoutePrefixIterator inet4 = options.getInet4Address();
        while (inet4 != null && inet4.hasNext()) {
            RoutePrefix p = inet4.next();
            if (p != null) builder.addAddress(p.address(), p.prefix());
        }
        RoutePrefixIterator inet6 = options.getInet6Address();
        while (inet6 != null && inet6.hasNext()) {
            RoutePrefix p = inet6.next();
            if (p != null) builder.addAddress(p.address(), p.prefix());
        }
        if (options.getAutoRoute()) {
            StringBox dnsMode = options.getDNSMode();
            String dm = dnsMode == null ? null : dnsMode.getValue();
            if (dm != null && !Libbox.DNSModeDisabled.equals(dm)) {
                StringIterator dns = options.getDNSServerAddress();
                while (dns != null && dns.hasNext()) {
                    String s = dns.next();
                    if (s != null && s.length() > 0) builder.addDnsServer(s);
                }
            }
            if (Build.VERSION.SDK_INT >= 33) {
                Api33.addRoutes(service, builder, options);
            } else {
                RoutePrefixIterator r4 = options.getInet4RouteRange();
                boolean any4 = false;
                while (r4 != null && r4.hasNext()) {
                    RoutePrefix p = r4.next();
                    if (p != null) { builder.addRoute(p.address(), p.prefix()); any4 = true; }
                }
                if (!any4) builder.addRoute("0.0.0.0", 0);
                RoutePrefixIterator r6 = options.getInet6RouteRange();
                boolean any6 = false;
                while (r6 != null && r6.hasNext()) {
                    RoutePrefix p = r6.next();
                    if (p != null) { builder.addRoute(p.address(), p.prefix()); any6 = true; }
                }
                if (!any6) builder.addRoute("::", 0);
            }
        }
        // 分应用分流（白名单）：在加速器的「分流设置」勾选应用后，仅勾选的应用走系统 VPN；
        // 未勾选任何应用时保持全局模式：本应用排除，其余所有应用走 VPN。
        int allowedCount = 0;
        try {
            Set<String> allowApps = AccelStore.getAllowApps(service);
            if (!allowApps.isEmpty()) {
                String self = service.getPackageName();
                for (String pkg : allowApps) {
                    if (pkg == null || pkg.length() == 0 || pkg.equals(self)) continue;
                    try {
                        builder.addAllowedApplication(pkg);
                        allowedCount++;
                    } catch (Throwable t) {
                        AccelLog.log(service, "openTun: allow app skipped " + pkg + " : " + t);
                    }
                }
            }
        } catch (Throwable t) {
            AccelLog.log(service, "openTun: read split apps failed: " + t);
        }
        if (allowedCount > 0) {
            AccelLog.log(service, "openTun: split tunneling whitelist apps=" + allowedCount);
        } else {
            try {
                builder.addDisallowedApplication(service.getPackageName());
                AccelLog.log(service, "openTun: global VPN, own package excluded");
            } catch (Throwable t) {
                AccelLog.log(service, "openTun: exclude self failed: " + t);
            }
        }
        try {
            ParcelFileDescriptor pfd = builder.establish();
            if (pfd == null) throw new IllegalStateException("VPN 权限未授予或已被系统撤销");
            service.setTunFd(pfd);
            AccelLog.log(service, "openTun: established fd=" + pfd.getFd());
            return pfd.getFd();
        } catch (IllegalStateException e) {
            throw e;
        } catch (Throwable t) {
            throw new Exception("建立 VPN 隧道失败：" + String.valueOf(t.getMessage()));
        }
    }

    @Override public String readSystemSSHHostKey() throws Exception { throw new Exception("android: platform shell is not enabled"); }
    @Override public WIFIState readWIFIState() { return null; }
    @Override public void registerMyInterface(String name) {}
    @Override public void sendNotification(Notification notification) throws Exception {}
    @Override public void startNeighborMonitor(NeighborUpdateListener listener) throws Exception {}

    @Override public String tailscaleHostname() {
        String model = Build.MODEL;
        return model == null || model.length() == 0 ? "Android" : model;
    }

    @Override public boolean underNetworkExtension() { return false; }
    @Override public boolean usePlatformAutoDetectInterfaceControl() { return true; }
    @Override public boolean usePlatformBridge() { return false; }
    @Override public boolean usePlatformShell() { return false; }
    @Override public boolean useProcFS() { return Build.VERSION.SDK_INT < 29; }
}
