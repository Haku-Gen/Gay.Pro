# 巳泷资源库 / 巳泷酒馆 Android APP 源码

这是「巳泷资源库 / 巳泷酒馆」安卓 APP 的可读、可改、可重建源码目录，供其他 AI 或开发者直接查看、修复，并在本目录内改完后直接重新打包 APK。不再需要每次反编译 APK。

- 当前基线版本：**10.9.1**（versionCode **1051**）
- 包名：`silong.gay.pro`
- minSdkVersion：24（Android 7.0），targetSdkVersion：30（Android 11）
- 旧版仓库根目录的 `巳泷资源库.java` 属于旧版历史文件，**与本目录的 APP 源码无关，请勿修改它**。

## 目录结构

```
app-source/
├── build-apk.sh                  # 一键编译、回编、对齐、可选签名脚本
├── java-src/                     # 最新自定义 Java 源码（10.9.1）
│   ├── app/src/silong/gay/       # 业务源码（UI、酒馆、桥接、下载、更新、加速器等）
│   ├── app/src/silong/gay/accel/ # 内置加速器 / VPN 服务源码
│   ├── app/stubs/silong/gay/     # 仅用于编译通过的同名占位类（实现位于基础 smali_classes2）
│   └── libs/
│       ├── libbox.aar            # libbox 依赖，仅取其 classes.jar 参与 javac 编译
│       ├── jlt.jar               # jlibtorrent 1.2.0.18 Java 类库（仅参与 javac 编译，对应 so 在基础 lib/ 中）
│       └── README-libbox.txt
├── project/                      # apktool 工程（可读部分）
│   ├── AndroidManifest.xml       # 清单与组件声明
│   ├── apktool.yml               # apktool 配置与版本号（versionName / versionCode）
│   ├── assets/                   # 内置网页资源：酒馆前端 assets/www/tavern、live2d、插件等
│   ├── res/                      # 资源文件（布局、drawable、values 等）
│   ├── original/ unknown/        # apktool 解码保留的原始元数据
│   └── base-runtime.tar.gz       # 基础工程运行层：smali/ + smali_classes2/ + lib/
├── tools/                        # 自带 Linux x86_64 离线构建工具
│   ├── android.jar               # Android SDK Platform 35 (Android 15, API 35) 的 android.jar
│   ├── apktool.jar               # Apktool 2.11.1（内含 aapt/aapt2）
│   ├── d8.jar                    # D8 8.2.2-dev，把自定义 Java class 转 dex
│   ├── apksigner.jar             # apksigner 0.9
│   ├── zipalign                  # Linux x86_64 zipalign 二进制
│   └── libc++.so                 # zipalign 运行所需动态库（脚本会自动设置 LD_LIBRARY_PATH）
└── dist/                         # 构建产物输出目录（默认不提交）
```

## 源码分工说明

### 1. 自定义 Java（`java-src/`）
这些类会被编译成 **classes3.dex**，叠加在基础 APK 之上（基础工程原有 `classes.dex` / `classes2.dex` 保持不变）：

| 文件 | 作用 |
|---|---|
| `UiV2Helper.java` | 原生 UI 主辅助类：主界面、底部导航/多页菜单、设置页、主题、各类面板与交互核心 |
| `TavernActivity.java` | 「巳泷酒馆」容器 Activity |
| `TavernServer.java` | 酒馆本地 HTTP 服务器（连接前端页面、模型/生成/插件等接口） |
| `SilongNative.java` | WebView 与原生之间的 JS 桥接总入口 |
| `SilongNativeCenter.java` | 原生能力中心（模型、设置、页面入口等原生能力聚合） |
| `SilongAgentBridge.java` | Agent / SkyPhone 设备控制相关桥接 |
| `SilongEdition.java` | 完整版/轻量版、本地镜像同步（mirror）、更新与数据保留逻辑 |
| `SilongFastUpdate.java` / `SilongUpdateHelper.java` | 更新检测、差量/快速更新、下载与安装辅助 |
| `SilongDownloadEngine.java` / `SilongTorrentEngine.java` | 原生 HTTP / 磁力 / BT 下载引擎 |
| `SilongBoost.java` | 性能加速 / 进程与网络优化 |
| `SilongControlService.java` | 前台控制服务（悬浮控制/保活/录屏或远程控制入口） |
| `SilongDawnUi.java` | Dawn 风格界面辅助组件 |
| `SilongPlus.java` | 扩展能力（工具、资源、附加功能） |
| `SilongSecurity.java` | 安全校验（签名/完整性/防护） |
| `SilongTerminalActivity.java` | 内置终端页面与命令执行 |
| `accel/AcceleratorActivity.java` | 加速器控制台 UI |
| `accel/AccelPlatform.java` | 加速器平台与协议适配（基于 libbox） |
| `accel/AccelStore.java` | 加速器配置、节点与状态存储 |
| `accel/AccelLog.java` | 加速器日志 |
| `accel/SilongVpnService.java` | Android VpnService，负责 TUN 与代理接管 |

`app/stubs/` 下 6 个类（`EdgeTtsClient`、`EdgeTtsCore`、`LocalLlm`、`LocalModelStore`、`LocalTts`、`ModelHub`）是**编译占位**：基础 APK 的 `smali_classes2` 内已有同名真实实现，这里只提供最小方法签名让 `javac` 能通过。不要用它们覆盖真实实现；如果改动了与这些类交互的调用，请同步检查 `app/src` 的调用签名与基础 `smali_classes2` 里的真实类是否一致。

### 2. 资源与网页前端（`project/`）
- `project/assets/www/tavern/`：酒馆前端源码（`index.html`、`app.js`、`styles.css`、`tarkh.css`、`resource_data.js`、`vendor/`、Logo 与图标等）。改酒馆界面/样式/交互直接改这里，重新打包即可生效。
- `project/assets/` 其余内容：主网页资源、live2d 模型、插件、输入法等。
- `project/res/`：Android 原生资源。
- `project/AndroidManifest.xml`：组件、权限、intent-filter 等。
- `project/apktool.yml`：版本号（`versionName` / `versionCode`）与 apktool 打包配置；发新版时改这里，`build-apk.sh` 会读取并写入 APK。

### 3. 基础运行层（`project/base-runtime.tar.gz`）
包含体积较大的基础工程部分，默认压缩存放以控制仓库体积：

- `smali/`：基础 APK 主 DEX 的反编译 Smali（主壳、系统组件、第三方库等）
- `smali_classes2/`：基础 APK 第二 DEX 的 Smali（含旧版/原生真实实现类，如本地模型、TTS 等）
- `lib/`：原生 so 库（`arm64-v8a/libbox.so`、`libnetcore.so`、`libsherpa-onnx-jni.so` 等）

查看或修改基础 Smali / so：

```bash
cd app-source/project
tar -xzf base-runtime.tar.gz     # 解压出 smali/ smali_classes2/ lib/
# 可直接查看/编辑 smali，之后直接运行 ../build-apk.sh
```

`build-apk.sh` 会自动判断：如果 `project/smali` 与 `project/smali_classes2` 已经解压存在，就使用解压后的目录；否则自动解压 `base-runtime.tar.gz` 到临时构建目录，不会污染 `project/`。

注意：不要在 `project/` 下保留 `smali_classes3/`；自定义 Java 每次都会由脚本重新编译成 `classes3.dex` 并注入最终 APK。

## 一键构建 APK

### 环境要求
- JDK 11 或 JDK 17（需有 `java` 和 `javac`；可用 `JAVA` / `JAVAC` 指定路径）
- `zip`、`unzip`、`tar`
- 默认构建工具位于 `app-source/tools/`（Linux x86_64）。如果在 macOS / Windows / ARM 上构建，请准备对应平台的 `zipalign` 等工具，并通过环境变量覆盖路径。

### 命令

```bash
cd app-source

# 1) 只生成未签名对齐包（默认）
./build-apk.sh
# 输出：dist/SilongResource-10.9.1-unsigned.apk

# 2) 使用发布签名 keystore 生成可覆盖升级的正式包
KEYSTORE=/path/to/haku-new.keystore ./build-apk.sh
# 输出：dist/SilongResource-10.9.1.apk
```

签名 keystore **不提交进仓库**。正式发布必须使用与线上包相同的 keystore，否则无法覆盖安装；签名证书公开指纹（SHA-256）：
`01e7d1b0b89b27f6bf34e2ea7c8122955097b05cea03173fb2f9999047043466`

可用环境变量：

| 变量 | 默认值 | 说明 |
|---|---|---|
| `JAVA` / `JAVAC` | `java` / `javac` | JDK 可执行文件 |
| `VERSION_NAME` | `project/apktool.yml` 中的 `versionName` | 覆盖版本名 |
| `VERSION_CODE` | `project/apktool.yml` 中的 `versionCode` | 覆盖版本号 |
| `OUT_DIR` | `app-source/dist` | 输出目录 |
| `OUT_NAME` | `SilongResource-<版本>.apk` | 输出文件名 |
| `KEYSTORE` | 空（不签名） | 签名 keystore 路径 |
| `KEY_ALIAS` | `haku` | 签名别名 |
| `KEYSTORE_PASS` | `haku2026` | keystore 密码 |
| `KEY_PASS` | 同 `KEYSTORE_PASS` | key 密码 |
| `ANDROID_JAR` / `APKTOOL_JAR` / `D8_JAR` / `APKSIGNER_JAR` / `ZIPALIGN` / `JLT_JAR` | `tools/` 内对应文件、`java-src/libs/jlt.jar` | 覆盖单个工具/依赖路径 |
| `KEEP_WORK=1` | 空 | 保留临时构建目录用于排查问题 |

### 构建流程（脚本内部步骤）

1. **`javac`**：用 `tools/android.jar`（API 35，匹配 Manifest 的 `compileSdkVersion=35`）、解出的 `libbox.aar/classes.jar` 和 `java-src/libs/jlt.jar` 编译 `java-src/app/src` + `java-src/app/stubs`，输出 Java 8 字节码。
2. **`d8`**：`--release --min-api 24 --lib android.jar` 将编译出的 class 转成单个 dex，再**重命名为 `classes3.dex`**。
3. **`apktool b`**：把 `project/` 的清单、资源、assets 和基础 `smali` / `smali_classes2` 回编成基础 APK（通常含 `classes.dex`、`classes2.dex`）。
4. **注入 `classes3.dex`**：先删掉基础包中可能存在的旧 `classes3.dex`，再把新编译的 `classes3.dex` 放进 APK 根目录。
5. **`zipalign -p -f 4`** 对齐，之后按需 **`apksigner sign`** 签名。

> ⚠️ 关键：`classes3.dex` 绝不能命名为 `classes.dex` 去覆盖基础主 DEX，否则安装后会直接闪退或无法打开。

### 构建后自检

```bash
unzip -l dist/SilongResource-10.9.1.apk | grep -E 'classes[0-9]*\.dex'
# 应看到 classes.dex、classes2.dex、classes3.dex 三个 DEX，且 classes3.dex 只有一份

java -jar tools/apksigner.jar verify --verbose dist/SilongResource-10.9.1.apk
# 已签名包应输出 Verifies；未签名包请用 apksigner 单独校验或跳过
```

## 常见修改指引

- **改菜单/设置/主题/酒馆/下载/更新/加速器等原生逻辑**：改 `java-src/app/src/silong/gay/` 对应 Java 文件 → `./build-apk.sh`。
- **改酒馆前端页面/样式/脚本**：改 `project/assets/www/tavern/` → 重新打包（该目录会随 APK `assets` 一起进入安装包，并由 `TavernServer` 提供访问）。
- **改 Android 权限、Activity、Service、intent-filter**：改 `project/AndroidManifest.xml`。
- **改图标、颜色、字符串、布局资源**：改 `project/res/`。
- **改版本号**：改 `project/apktool.yml` 的 `versionName` / `versionCode`（或构建时用 `VERSION_NAME` / `VERSION_CODE` 覆盖）。
- **改基础 Smali / 原生库**：先解压 `project/base-runtime.tar.gz`，编辑 `project/smali/`、`project/smali_classes2/` 或 `project/lib/` 后重新运行脚本。如修改了 `smali_classes2` 中与 `stubs/` 同名类的真实方法，记得同步更新 `java-src/app/stubs/` 的方法签名，避免编译或运行时 `NoSuchMethodError`。
- **不要修改**：仓库根目录的旧 `巳泷资源库.java`；`project/build/` 之类 apktool 缓存目录（本目录已不包含）。

## 工具来源与许可
`tools/` 中文件为对应上游构建工具的原始分发版本：Apktool（Apache-2.0）、Android SDK Platform 35 `android.jar`（Android SDK License）、R8/D8（Google R8，BSD 风格许可）、apksigner（Android SDK Build Tools）、zipalign 与 `libc++.so`（Android SDK Build Tools）。`java-src/libs/jlt.jar` 为 jlibtorrent 1.2.0.18 的 Java 类库（MIT/Apache-2.0 等上游许可，详见 jlibtorrent 项目）；`libbox.aar` 为 sing-box libbox（GPL-3.0-or-later）。仅用于离线重建本 APP。

## 10.9.2 热修复（2026-12-27）

- `project/base-overrides/smali_classes2/`：对基础 DEX 的 smali 补丁（关闭 WebView 调试、标签页延迟加载 LazyTabs、本地服务 LocalGuard 校验、Twitter 快速解析与原图升级插桩）。`build-apk.sh` 解压 `base-runtime.tar.gz` 后会自动覆盖，再把 `java-src` 编译为 `classes3.dex` 注入。
- `project/assets/home/`：APK 内置优化后的首页 `index.html`、超分页 `apps/superres/index.html` 及首页关键 JS/CSS/图片；`UiV2Helper.interceptHome` 优先读取 `WebSyncManager.overrideFile` 的网页热更覆盖文件，没有覆盖才用内置资源，实现首屏秒开/离线不黑屏，同时支持设置里的网页同步热更新。
- `web_update.json`：补全 WebSyncManager 需要的 `version` / `note` / `files` 字段；网页版更新后点「设置 → 网页同步」即可拉取 `index.html` 与 `apps/superres/index.html`，下次刷新生效。
- 版本号 10.9.2 / 1052，包名保持 `silong.gay.pro`，使用官方 keystore 签名（覆盖安装保留数据）。

