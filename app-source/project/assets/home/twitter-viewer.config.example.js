/*
 * 巳泷资源库 · 推特只读查看器配置示例
 * ---------------------------------------------------------------------------
 * 用法（任选其一）：
 *  1. 复制本文件为同目录下的 twitter-viewer.config.js，再在 index.html 中
 *     把 <script src="js/twitter-viewer.js?v=..."></script> 之前加一行：
 *       <script src="twitter-viewer.config.js?v=1"></script>
 *  2. 不想改文件：打开资源库首页 → 搜索栏切到「推特」→ 右上角「设置」，
 *     改完保存即可（保存在本机 localStorage 的 sl:twitter:config）。
 *  优先级：设置弹窗保存的值 > 本文件的 window.SL_TWITTER_CONFIG > 代码默认值。
 *
 * 只读公开内容：不发送 Cookie、不用官方 API Key、不绕过受保护内容、不高频批量抓取。
 * 安全提示：不要在这里填写任何账号 Cookie、Token 或私人凭据。
 */
window.SL_TWITTER_CONFIG = {
  /* ---------- 数据源（镜像地址只在这里配置，代码里没有多处硬编码） ---------- */
  // fxtwitter 兼容主接口（默认直连，不需要加速器；末尾不要带 /）
  FX_BASE_URL: "https://api.fxtwitter.com",

  // 可选的更多 fxtwitter 兼容镜像，按顺序在主接口失败时尝试（默认空数组）
  FX_BACKUP_BASE_URLS: [],

  // 备用公开源 2：主时间线接口返回混合推荐流 / 404 / 5xx 时兜底（留空 "" 可关闭）
  XMD_BASE_URL: "https://mdfromx.com",

  // 备用公开源 3：带缓存的中转源，时间线与单帖兜底（留空 "" 可关闭）
  XLOOKUP_BASE_URL: "https://x-lookup.mynameistito.com",

  // 备用公开源 4：作者资料与单帖兜底（留空 "" 可关闭）
  VX_BASE_URL: "https://api.vxtwitter.com",

  // 永久缓存：作者头像 / 名字 / ID / 主页时间线 / 收藏读取结果永久存本机 IndexedDB，除非手动清除
  persistentCache: true,

  /* ---------- 请求参数 ---------- */
  timeoutMs: 10000,        // 单次 API 请求超时（毫秒），默认 10 秒
  downloadTimeoutMs: 60000, // 下载媒体时单个地址的超时（毫秒）
  defaultHandle: "SI_LONG_NN09", // 切换到「推特」时默认搜索的账号（不用写 @）
  defaultLimit: 20,        // 时间线单页条数 1~50
  enableKeywordSearch: false, // 上游 /2/search 目前 503；保持 false 会如实提示不支持关键词搜索

  /* ---------- 限速 / 重试 ---------- */
  rateLimit: {
    concurrency: 2,         // 最大并发（1~2）
    minIntervalMs: 1000,    // 两次请求的最小间隔（毫秒）
    maxRetries: 2,          // 429 / 5xx 指数退避最大重试次数（0~5）
    retryBaseDelayMs: 600,  // 首次退避基准（毫秒）
    retryMaxDelayMs: 5000,  // 退避上限（毫秒）
  },

  /* ---------- 本地缓存 TTL ---------- */
  cache: {
    statusTtlMs: 600000,    // 单帖缓存 10 分钟
    timelineTtlMs: 300000,  // 时间线/资料缓存 5 分钟
    maxEntries: 120,        // 最多缓存条目数（localStorage，自动 LRU 清理）
  },

  /* ---------- 可选代理（默认留空 = 直连） ---------- */
  // API 代理模板：例如 "https://your-proxy.example/?url={url}"，{url} 会被替换为编码后的接口地址
  proxy: "",

  // 图片显示/下载兜底代理：pbs.twimg.com 浏览器直连常被跨域拦截；默认用 wsrv.nl（返回原图）
  // 可换成自己的图片代理，同样支持 {url} 占位符；留空 "" 则只尝试原图地址
  imageProxy: "https://wsrv.nl/?url={url}",
};
