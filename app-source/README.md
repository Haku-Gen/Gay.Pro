# 巳泷资源库 / 巳泷酒馆 Android APP 源码

这是「巳泷资源库 / 巳泷酒馆」安卓 APP 的可读、可改、可重建源码目录，供其他 AI 或开发者直接查看、修复，并在本目录内改完后直接重新打包 APK。不再需要每次反编译 APK。

- 当前基线版本：**11.0.0**（versionCode **1060**）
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



---

## 11.0.0 重构：真·热更新（网页 + 原生 DEX）+ AI 超分引擎

### 1. 目录变化（稳定内核 / 热更模块）

```
app-source/
├── kernel-src/silong/gay/          # 稳定内核：MainActivity 调用的门面、HotRuntime、Ed25519、
│   │                               # 12 个 silong.gay.* 门面（统一转发到热更 DEX）
│   └── accel/、TavernActivity 等   # Android 组件壳（Manifest 注册的 Activity/Service 不能由子 DEX 实例化）
├── hot-src/silong/hot/             # 可远程热更业务层（原 18 个业务类，包名改为 silong.hot）
│   └── sr/                         # 超分 Java 引擎：模型管理、JNI 封装、图片/视频任务、MediaStore 保存
├── native/superres/silong_sr.c     # 自写 JNI 桥：调用 ALH Pro libncnn.so 做 ncnn 推理
├── project/lib/arm64-v8a/          # libncnn.so（来自 ALH Pro 1.1.3）+ libsilongsr.so
├── project/assets/hot/             # bootstrap.dex 构建产物 + update_pub.b64（Ed25519 公钥，只放公钥）
├── project/assets/sr_models/index.json  # 模型清单与 SHA-256（权重不内置，按需从 Release 下载）
├── scripts/build_hot_update.py     # 本地/CI 构建 ui.zip + modules-<ver>.dex + Ed25519 签名 manifest
├── ci/hot-update.yml               # GitHub Actions 工作流源码（启用时复制到仓库根 .github/workflows/hot-update.yml）
└── tools/                          # 原有离线构建工具
```

`build-apk.sh` 现在会：
1. 编译 `kernel-src + stubs` → `classes3.dex`（稳定内核，只保留门面/组件/HotRuntime/Ed25519；**不再把 6 个编译桩打进 DEX**，真实实现留在基础运行时 `classes2.dex`）；
2. 编译 `hot-src` → `assets/hot/bootstrap.dex`（首次安装的离线引导热更模块）；
3. 把 `project/lib/arm64-v8a/libncnn.so`、`libsilongsr.so` 注入 APK。

### 2. 热更新链路与边界

- **不能热更（改这些必须重装 APK）**：`MainActivity`、smali 基础运行时、`HotRuntime`、`Ed25519` 验签、12 个稳定门面、Android 组件壳（`TavernActivity`、`SilongTerminalActivity`、`SilongControlService`、`accel/*`）、`libsilongllama.so` 等 C++ `.so`、`AndroidManifest.xml`、`libncnn.so`/`libsilongsr.so`、`sr_models/index.json` 与 `update_pub.b64`。
- **可热更**：`hot-src/**` 的全部原生 Java 业务层（包含超分引擎、模型管理、图片/视频超分任务、原生设置页、底栏、下载桥、酒馆服务端、更新提醒等）→ `modules-<ver>.dex`；`project/assets/home/**` 的首页/关键 JS/超分页 → `ui-<ver>.zip`。
- **正确链路**：修改 `app-source/hot-src/**` 或 `app-source/project/assets/home/**` → push main → GitHub Actions 构建 `ui-<ver>.zip` / `modules-<ver>.dex` → 用 GitHub Secret `HOT_ED25519_PRIVATE_KEY` 签 `update/manifest.json` → 发布到 gh-pages → 客户端回前台 8 秒后或点「设置 → 同步刷新（网页 + 原生模块）」检查 manifest → Ed25519 验签 payload → 下载 ui.zip / dex → SHA-256 校验 → 安全解压/`DexClassLoader` 切换 → `activity.recreate()` 刷新界面。失败时保留上一版本（manifest 验签失败、哈希不符、DEX 缺关键类都会拒绝切换）。
- 客户端**不会** clone 仓库、读 `.java`、执行 GitHub raw；只下载签名的 zip/dex 制品。GitHub raw 不作为生产 CDN，当前用 GitHub Pages + jsDelivr 兜底；生产可改 `DEFAULT_MANIFEST` 到对象存储/CDN（仍必须 HTTPS）。
- manifest 结构：`{"payload":"<base64(JSON)>","signature":"<base64(Ed25519(payloadBytes))>"}`；payload 含 `ui:{version,url,sha256,size}`、`dex:{version,url,sha256,size}`。公钥在 `project/assets/hot/update_pub.b64`，私钥只在 GitHub Secrets（不进仓库与 APK）。
- **首次安装后**：APK 自带 bootstrap.dex/ui 资源可直接离线运行；首次回前台/点同步会检查线上 manifest 并升级到最新热更版本（不会要求重装 APK）。**只改仓库未 push、或 Actions 尚未跑完时不会生效**。
- **安全说明**：远程 DEX 等同于远程代码执行能力，必须妥善保管 `HOT_ED25519_PRIVATE_KEY`；Android 应用商店政策可能不允许动态加载/热更新原生代码，自行分发需评估；DEX 热更只支持与当前稳定内核门面签名兼容的改动。

### 3. AI 超分（ALH Pro 1.1.3）

- 官网/仓库：https://alhpro.cn/ ，https://github.com/AlLHHH/ALH-Pro-Mobile （v1.1.3，GPL-3.0，详见 `THIRD_PARTY_NOTICES.md`）。
- 引擎内置 **libncnn.so + libsilongsr.so（arm64-v8a）**，模型不内置、按需下载到 `files/sr_models/`，校验大小与 SHA-256；内置 GitHub Release `sr-models-v1` 主源 + gh-proxy / moeyy / ghfast 镜像回退。模型约 49MB（30 文件）。
- 8 种模型（`project/assets/sr_models/index.json`）：
  - 动漫轻量 ArtCNN C4F32 DS（2×/4×，3×由4×缩放，图片+视频）
  - 写实 NomosUni SPAN（2×/4×，3×由4×缩放，图片+视频）
  - 实拍 2x NomosUni Compact（仅 2×，图片+视频）
  - 动漫 Real-ESR AnimeVideo v3（2×/3×/4×，图片+视频）
  - 通用 RealESR General x4v3（2×/3×/4×，图片+视频）
  - 细节 LSDIR Compact r3（2×/3×/4×，图片+视频）
  - 高清修复 Real-CUGAN denoise3x（2×/3×/4×，残差+prepad/align，图片+视频）
  - 超高清 Real-ESRGAN x4plus（32MB，仅图片，2×/3×/4× 由 4× 推理后双线性缩放）
- 图片：EXIF 自动摆正、分块推理+重叠上下文裁剪、PNG/JPG、保留透明通道、保存到相册 `Pictures/巳泷超分` + 缓存副本；页面可预览并通过 `srExportResult` 另存到 `Download/巳泷超分`。单张输出上限 3600 万像素（防 OOM）。
- 视频：2×/3×/4×、模型、自动/128–512 分块、保留音频、自动/H.264/H.265/AV1（设备不支持会明确报错）、画质档位或 0.5–250 Mbps、自动/VBR/CBR/CQ（CQ 在设备支持时生效，否则降级为自动码率）、关键帧 1–10 秒、推理设备自动/GPU/CPU/NPU（NPU 当前为兼容模式，内部走 GPU/CPU）、进度/暂停/继续/停止、保存到相册 `Movies/巳泷超分` 并可导出 `Download/巳泷超分`。输出上限 4K；音频采用原音轨直拷（AAC 等常规轨兼容，失败会在结果中提示）。
- **此前“只增加体积没改善”的根因**：旧超分页只是 Canvas 双线性放大 + 锐化滑杆，不是 AI 模型推理，像素变多但不会补真实细节。11.0.0 起 APP 内改为调用真实 ncnn 模型；浏览器打开网页版时明确标注为 Canvas 降级（非 AI）。
- 注意：本环境没有 Android 真机/模拟器，**原生推理、硬件编解码、MediaStore 保存尚未在真机实测**；已做源码级编译（内核/热更均通过 javac+d8）、APK 结构与签名校验、Ed25519 验签单元验证（openssl 测试向量）、热更 manifest 签名校验、页面 JS 静态检查。请按下方步骤真机测试。
- 暂不包含：补帧、去重、AI 抠图、音频处理、m3u8 流式输入、多轨/字幕保留、非 arm64 ABI、iOS/桌面端。

### 4. 构建与发布（本地 / GitHub Actions）

本地构建 APK：
```bash
cd app-source
JAVA=java JAVAC=javac \
KEYSTORE=/path/haku-new.keystore KEYSTORE_PASS=... KEY_ALIAS=haku \
./build-apk.sh
```
本地构建热更制品（私钥不提交仓库）：
```bash
cd app-source
python3 scripts/build_hot_update.py --version 1002 \
  --key /path/hot_ed25519_priv.pem --out dist/hot-update
```
GitHub Actions（仓库根 `.github/workflows/hot-update.yml`）：
- 注意：提交 `.github/workflows/**` 需要带 `workflow` scope 的 GitHub 令牌；当前环境令牌只有 `repo` 权限，因此工作流源码先归档在 `app-source/ci/hot-update.yml`，首次在 GitHub 网页新建该工作流文件粘贴内容（或授权后复制）即可长期自动运行。
- 需要仓库 Secrets：`HOT_ED25519_PRIVATE_KEY`（Ed25519 私钥 PEM）、`ANDROID_KEYSTORE_BASE64`、`ANDROID_KEYSTORE_PASS`、`ANDROID_KEY_ALIAS`。
- push main（`app-source/**` 变更）或手动 `workflow_dispatch` 后：自动构建 `ui-<ver>.zip`、`modules-<ver>.dex`、签名 `manifest.json` → 提交到 `gh-pages/update/`，并同步 `project/assets/home/` 到 gh-pages 根目录；同时跑 `build-apk.sh` 上传 APK 工件。
- 版本号由 `1000 + GITHUB_RUN_NUMBER` 生成，必须单调递增；客户端只在 `manifest version > 本地版本` 时更新。
- 首次/新机安装后想立即同步：打开 APP → 设置 → 更新与提醒 →「同步刷新（网页 + 原生模块）」，或等待回前台 8 秒自动检查。

### 5. 真机测试步骤与预期

1. 覆盖安装 `SilongResource-11.0.0.apk`（签名证书 SHA-256 `01e7d1b0...7043466`，versionCode 1060），数据保留。
2. 进「AI 超分辨率」→ 模型下拉应列出 8 种模型且提示未下载/大小；点下载「动漫轻量」约 0.6MB，进度完成后提示已校验并变“已下载”；飞行模式下重选该模型应可继续用（已缓存）。
3. 图片：选一张二次元/照片 → 2× → 开始；应看到“上传→超分中 x/y 块→完成”，结果图与相册 `Pictures/巳泷超分` 均生成；对比原图细节应比 Canvas 放大更清楚；点保存/下载在 `Download/巳泷超分` 出现文件。切换 3×/4× 验证模型可用倍率限制（如 Real-ESRGAN 2/3× 为 4× 推理后缩放）。
4. 视频：选 3–5 秒小视频 → 2× → 保留音频开 → H.264 → 开始；进度/暂停/继续/停止可用；完成后 `Movies/巳泷超分`/`Download/巳泷超分` 有 MP4，可播放、有声音。再测 H.265/AV1（不支持时应有明确错误提示）。
5. 热更新：在 GitHub 改 `app-source/hot-src` 某提示文案并 push → Actions 完成后打开 APP 设置 → 同步刷新 → 提示“网页资源已更新/原生模块已更新”或“已是最新版本”，自动重建界面后文案生效，无需重装；断网或篡改 manifest 应提示验签失败并继续使用旧版本。
6. 回归：首页主题/加载无黑屏、X/Twitter 图片与视频下载、下载管理、酒馆、终端、底栏与设置页。
