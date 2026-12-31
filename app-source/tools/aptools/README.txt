APK 工坊依赖的开源库（随热更 DEX 打包，运行时无需单独安装）：
- APKEditor / ARSCLib 1.4.8 — Apache License 2.0（AndroidManifest 编辑、AXML/ARSC 解析）
- apksig 8.7.3 — Apache License 2.0（APK v2 签名）
- smali / baksmali / dexlib2 / util 3.0.9 — BSD 3-Clause（DEX 反编译与汇编）
- Guava 31.1-android / failureaccess 1.0.1 — Apache License 2.0
- ANTLR runtime 3.5.2 — BSD 3-Clause
签名使用内置测试证书 assets/silong-sign.p12（CN=Silong Repack），仅用于自行修改后重打包测试。
