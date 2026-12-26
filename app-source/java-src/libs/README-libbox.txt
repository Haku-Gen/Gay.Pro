libbox.aar 是内置加速器使用的 sing-box v1.14.0 Android 预编译库（io.nekohasekai.libbox）：
- 上游内核：https://github.com/SagerNet/sing-box （GPL-3.0-or-later）
- 该 AAR 中 libbox.so 构建标签未包含 with_quic / with_wireguard，因此应用内仅启用 vless / vmess / trojan / shadowsocks / socks / http 出站，TUIC、Hysteria2 等 QUIC 节点会被自动过滤。
- 如需启用 QUIC 节点，请用 sing-box v1.14.0 源码按官方 BUILD_LIBBOX.md 加上 with_quic 重新生成 libbox.aar，替换本文件并重新编译 Java 层。
