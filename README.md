# 巳泷资源库

<div align="center">

![平台](https://img.shields.io/badge/平台-Android%20%7C%20HarmonyOS%20%7C%20Windows%20%7C%20Web-blueviolet)
![状态](https://img.shields.io/badge/状态-活跃开发中-orange)
![版本](https://img.shields.io/badge/版本-v10.6.3-brightgreen)

### 一站式网络资源导航平台

![立即下载](https://img.shields.io/badge/立即下载-APK_安装包-brightgreen)

</div>

---

## 📱 软件下载

**⚠️ 重要提示**：手机端支持 Android 与 HarmonyOS；同时提供 Windows 电脑版（单文件 EXE）与网页版。
**🚫 年龄限制**：本应用包含大量成人内容，仅限 18 岁及以上用户使用。

* 🔗 [点击前往发布页下载](https://github.com/Haku-Gen/Gay.Pro/releases/tag/gay)
* 🤖 Android：`SilongResource-10.6.3.apk`（v10.6.3 内置加速器 / sing-box + awesome-vpn / 精简屏蔽持久化 / 网页版复刻 / 以图搜图）
* 🦋 HarmonyOS：`SilongResource-10.6.3.apk`（安卓兼容环境通用）
* 🖥️ Windows / 多端安装包：见 [Releases](https://github.com/Haku-Gen/Gay.Pro/releases)
* 🌐 网页版：[https://haku-gen.github.io/Gay.Pro/](https://haku-gen.github.io/Gay.Pro/)

---

## 📋 整体介绍

巳泷资源库是一款集影视、游戏、音乐、动漫、小说于一体的网络资源导航应用。采用现代化毛玻璃 UI 设计，内置智能管家「玉珩」，多端同源、动态更新。

### ✨ 核心特性

* 🎯 **资源丰富**：全品类资源覆盖，站点数据按分类拆分，按需加载
* 🎨 **界面美观**：毛玻璃设计，日间全蓝白 / 夜间紫罗兰双主题（无黄昏模式）
* 🔍 **智能搜索**：多引擎实时定位，支持历史记录
* 🎵 **媒体音乐**：全网免费音乐搜索与歌单管理
* 🎮 **游戏中心**：Flash 与独立游戏，内置 Ruffle 播放器
* 🎬 **影视乐园**：多源接口 + 每日远程清单 + 手动添加，卡片网格展示
* 🤖 **智能管家玉珩**：聊天、语音朗读、群聊、成员资料、关系绑定
* 🧩 **Live2D**：三种内核（推荐 / 星标最高 / 自动），支持上传 zip / lpk / wpk 模型
* 🖥️ **全平台**：Android、HarmonyOS、Windows 原生壳（单文件 EXE）、iOS 与网页版同源
* 🌐 **动态更新**：网页内容实时更新，无需打包发布

---

## 🆕 v8.0.4 新增与优化

### ⚡ 性能

* 首页移除内嵌 9.2MB 桌宠视频，改为外链懒加载，**index.html 由 9218KB 降至 229KB**，首屏打开速度提升约 40 倍
* 桌宠视频 `preload="none"`，仅在打开小窗时播放，正常浏览不占带宽
* 站点数据按分类拆分成独立文件，避免一次性拉取全部资源
* 失败兜底场景资源改为按需加载，正常浏览不加载 10MB 素材

### 🤖 AI 与管家

* 新增 NVIDIA 内置接口（DeepSeek 模型，4 个隐藏密钥轮换）
* 两个内置 API 自动探测（并行 ping，6 秒），可用优先 DeepSeek/NVIDIA，失败自动回落到原有 API
* 所有 AI 请求加入单次超时（18s / 15s），不再出现"一直转圈"
* 新增手动切换按钮：原有 API / NVIDIA / 自动回落
* 模型列表随输入自动刷新，保存配置后立即重新拉取
* 全局「我的设定 / 关系绑定」写入系统提示词，姐妹 / 恋人 / 兄弟 / 父子 / 母女 / 母子 / 父女 / 主仆 / 自定义
* 群聊读取全局设定，新增成员资料页，群聊内置默认 API

### 🎬 影视乐园

* 布局重构为卡片网格，海报加载更整齐
* 多源接口 + 每日远程清单 + 手动添加接口
* 综合资源首屏不足 8 条时自动切换同分类源，不再只有 4 张海报
* 修复接口跨域（CORS）导致的 "Failed to fetch"

### 🧩 Live2D

* 弃用官方 lpk/web.html，改用第三方查看器
* 三种内核：推荐 / 星标最高 / 自动；修复模型只显示碎片的问题（改用官方 Cubism Core）
* 支持上传 .zip / .lpk / .wpk 模型包，新增解析中 / 载入成功 / 解析失败提示

### 🖥️ 桌面端与主题

* Windows 原生壳（WinForms + WebView2），单文件 EXE，底部五项导航（返回/前进、刷新、首页、标签页、设置），图标与安卓一致
* 恢复小窗「聊天气泡」纯图标入口，点击直达聊天
* 聊天页小人改为透明通道视频，位置再次下移
* 日间全蓝白（含小窗、侧栏、悬浮球），夜间紫罗兰，**彻底移除黄昏模式**

---

## 📚 资源分类

| 分类 | 内容覆盖 |
| :--- | :--- |
| **🎬 影视** | 在线影视、磁力搜索、资源下载 |
| **🎮 游戏** | BL 游戏、Furry 主题、Flash/独立游戏 |
| **🎵 音乐** | 全网免费音乐搜索、歌单管理 |
| **📖 小说** | 耽美/网文在线阅读与下载 |
| **🌐 工具** | 学习、娱乐、社交工具导航、AI 助手 |

---

## 🔧 功能模块

1. **侧边栏导航**：响应式快速切换。
2. **智能搜索系统**：支持历史记录与多引擎切换。
3. **收藏与历史**：支持多设备同步与分类管理。
4. **动态引擎**：实时获取最新站点资源。
5. **智能管家**：聊天 / 朗读 / 群聊 / 关系设定。
6. **桌面小窗与桌宠**：透明视频桌宠、自定义上传。

---

## 🐦 推特只读查看器（首页「推特」入口）

位置：首页搜索栏范围切换「站内 / 图片 / 全站 / **推特**」。点击「推特」后在同一页面内切到推特界面，不跳转、不开新窗口；退出时点界面右上角「返回」或直接点回「站内 / 图片 / 全站」即可。

* **默认账号**：切到「推特」时会自动填入并搜索 `@SI_LONG_NN09`（可在界面「设置」里修改默认 @ID）。
* **支持输入**：`x.com / twitter.com / mobile.twitter.com` 的推文链接（`/user/status/<id>`、`/i/status/<id>`、`/status/<id>`，自动忽略 `?s=20&t=…` 追踪参数）→ 单帖详情（正文、长文、媒体、thread、回复串）；`@ID`、纯作者名/ID 或作者主页链接 → 公开时间线；其他文字 → 关键词提示。
* **媒体下载**：图片/视频各自右上角有下载按钮，按钮颜色、圆角、hover 全部走首页主题 CSS 变量，主题切换时同步变化。图片优先走图片代理（`pbs.twimg.com` 浏览器直连通常不允许跨域 fetch），失败再试原图；视频直连下载失败时会给出「打开原始链接 / 复制链接」，不会静默失败。
* **数据源与匿名**：只读公开内容，不发送 Cookie、不用官方 API Key、不绕过受保护内容、不高频批量抓取。默认直连 `https://api.fxtwitter.com`（不需要加速器）；时间线接口异常或返回混合推荐流时，会自动过滤为只显示作者本人帖子，并用备用公开源 `https://mdfromx.com` 或 fxtwitter 的 media/articles 接口兜底。图片显示/下载默认使用公开图片代理 `https://wsrv.nl/?url={url}`。
* **关键词搜索限制（如实说明）**：fxtwitter 公开搜索端点 `/2/search` 目前被上游禁用（返回 503），所以匿名直连模式下**暂不支持全站关键词搜索**，界面会明确提示，不会伪造结果；同时提供 `site:x.com 关键词` 外部搜索入口，拿到推文链接后贴回来即可查看。搜索能力在 `js/twitter-core.js` 的 `search()` 中单独封装，未来上游恢复后把 `enableKeywordSearch` 改为 `true` 即可接入。
* **请求保护**：默认单次超时 10 秒；429/5xx 指数退避重试；本地缓存单帖 10 分钟、时间线 5 分钟（localStorage `sl.twitter.cache.v1`，自动 LRU）；并发 ≤ 2、请求间隔 ≥ 1 秒，全部参数可配置。

### 本地运行

```bash
# 在仓库的 gh-pages 工作目录（包含 index.html 的目录）执行
python3 -m http.server 8770
# 浏览器打开 http://127.0.0.1:8770/index.html
```

### 修改镜像 / 数据源

所有推特配置集中管理：`js/twitter-core.js` 里的 `DEFAULT_CONFIG` 是默认值，实际可在两处覆盖（优先级从高到低）：

1. **界面设置（推荐）**：推特界面右上角「设置」，可改 `FX_BASE_URL`、`XMD_BASE_URL`、超时、并发、请求间隔、默认 @ID、图片代理、API 代理；保存后写入本机 `localStorage` 的 `sl:twitter:config`，并清空推特缓存。
2. **配置文件**：复制 `twitter-viewer.config.example.js` 为 `twitter-viewer.config.js`，按注释修改 `window.SL_TWITTER_CONFIG`；然后在 `index.html` 里 `js/twitter-viewer.js` 之前引入：
   ```html
   <script src="twitter-viewer.config.js?v=1"></script>
   ```
   镜像地址只在配置里出现一次，代码通过 `FX_BASE_URL` / `FX_BACKUP_BASE_URLS` / `XMD_BASE_URL` 统一读取，不在多处硬编码。

### 测试

```bash
# 需要 Node 22+（使用内置 test runner，无需安装依赖）
node --test tests/twitter-core.test.js
```

测试覆盖：推文链接解析（含追踪参数）、`@handle` 时间线（混合流过滤 / 备用源 / 媒体兜底）、单帖与回复、缓存命中与过期、429 重试、错误信息、关键词搜索禁用提示、配置合并与代理模板、媒体下载按钮渲染及主题变量样式契约、首页接入顺序。

### 代码组织与第三方声明

* 接口层 / 解析层 / 缓存限速层：`js/twitter-core.js`（UMD，浏览器挂 `window.SLTwitterCore`，Node 可直接 `require` 做测试）。
* 渲染与交互层：`js/twitter-viewer.js`（挂载到首页 `twitterBox`，暴露 `SL.twitterUI`）。
* 样式：`js/twitter-viewer.css`（全部引用首页主题变量，无硬编码颜色）。
* 本项目未复制任何第三方项目代码；仅调用公开只读接口（fxtwitter v2 兼容接口、x-md 公开接口、wsrv.nl 图片代理）并借鉴其接口返回结构，接口地址均可在配置中替换。

---

## 🤝 技术支持

* **问题反馈**：应用内反馈模块
* **联系邮箱**：xz35238345yun@163.com
* **QQ 群**：[点击加群]

---

<div align="center">

**感谢使用巳泷资源库！**

如果觉得这个应用对您有帮助，请给个 ⭐ Star 支持一下！

![下载](https://img.shields.io/badge/立即下载-APK_安装包-brightgreen)

</div>
