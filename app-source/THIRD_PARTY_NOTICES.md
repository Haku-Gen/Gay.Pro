# 第三方组件与许可说明

本应用（巳泷资源库 / 巳泷酒馆 11.0.0 起）的超分辨率功能使用了以下开源项目的二进制库与模型权重：

## ALH Pro Mobile

- 项目：AlLHHH/ALH-Pro-Mobile
- 版本：v1.1.3（2026-12-26）
- 官网：https://alhpro.cn/
- 仓库：https://github.com/AlLHHH/ALH-Pro-Mobile
- 许可证：GNU General Public License v3.0（见 `THIRD_PARTY_LICENSES/ALH-Pro-Mobile-GPL-3.0.txt`）
- 使用内容：
  - `libncnn.so`（改造的 ncnn 推理库，arm64-v8a）
  - 8 种超分模型权重文件（NCNN param/bin，运行时由用户按需下载到 `files/sr_models/`，不随 APK 内置）
  - 模型清单、倍率与预处理参数（RealESR General x4v3、Real-ESR AnimeVideo v3、LSDIR Compact r3、Real-CUGAN denoise3x、Real-ESRGAN x4plus、ArtCNN C4F32 DS、NomosUni SPAN、2x NomosUni Compact）
- 修改说明：本应用未修改 `libncnn.so` 二进制；新增了 `libsilongsr.so` JNI 桥（`native/superres/silong_sr.c`）用于从 Java 热更模块调用 ncnn C API，并重写了 Android 界面与任务/下载/保存逻辑。
- GPL-3.0 源码获取：上游完整源码见 https://github.com/AlLHHH/ALH-Pro-Mobile （tag v1.1.3）。本应用对应修改部分源码位于本仓库 `app-source/`（`native/superres/`、`hot-src/silong/hot/sr/`）。

## 其他说明

- `libsilongsr.so` 由本仓库 `native/superres/silong_sr.c` 编译，仅动态依赖 `libncnn.so`、`libc.so`、`libdl.so`。
- 本应用不会将用户的图片/视频上传到任何服务器，超分推理在手机本地完成。
