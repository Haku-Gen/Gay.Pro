/*
 * 巳泷资源库 · 推特只读查看器 — 核心层（配置 / 解析 / 缓存 / 限速 / 接口）
 * 说明：只调用公开只读接口，不发送 Cookie，不使用官方 API Key，不抓取受保护内容。
 * 结构：Config -> Parse -> Cache / Limiter -> API -> Error helpers
 * 该文件不依赖 DOM，可直接被浏览器 <script> 引入，也可在 Node 中 require 做单元测试。
 */
(function (root, factory) {
  "use strict";
  if (typeof module === "object" && module.exports) module.exports = factory();
  else root.SLTwitterCore = factory();
})(typeof globalThis !== "undefined" ? globalThis : this, function () {
  "use strict";

  const VERSION = "1.0.0";

  /* ---------------------------------------------------------------------
   * 1. 配置层：所有可调参数集中在这里，禁止在其他地方硬编码镜像地址
   * ------------------------------------------------------------------- */
  const DEFAULT_CONFIG = Object.freeze({
    // 固定来源顺序（1→N，不随机打乱；同一轮里按顺序一起发起请求）：
    //   资料：1 fxtwitter → 2 x-md → 3 x-lookup → 4 vxtwitter
    //   时间线：1 fxtwitter → 2 x-md → 3 x-lookup → 4 fxtwitter 媒体/文章
    //   单帖：1 fxtwitter conversation → 2 fxtwitter status → 3 x-md → 4 x-lookup → 5 vxtwitter
    // fxtwitter 兼容的主接口，可改成自建/镜像域名（末尾不要带 /）
    FX_BASE_URL: "https://api.fxtwitter.com",
    // 可选的更多 fxtwitter 兼容镜像（按顺序尝试，默认空）
    FX_BACKUP_BASE_URLS: [],
    // 备用公开源（x-md 兼容接口），时间线异常时兜底
    XMD_BASE_URL: "https://mdfromx.com",
    // 备用公开源（x-lookup：Cloudflare Worker，独立缓存），资料 / 时间线 / 单帖
    XLOOKUP_BASE_URL: "https://x-lookup.mynameistito.com",
    // 备用公开源（vxtwitter），资料 / 单帖
    VX_BASE_URL: "https://api.vxtwitter.com",
    // 永久缓存（默认开启）：头像、昵称、资料、时间线、单帖保存在本机 IndexedDB，除非手动清除否则一直保留
    persistentCache: true,
    timeoutMs: 10000,
    downloadTimeoutMs: 60000,
    rateLimit: {
      concurrency: 2,
      minIntervalMs: 1000,
      maxRetries: 2,
      retryBaseDelayMs: 600,
      retryMaxDelayMs: 5000,
    },
    cache: {
      statusTtlMs: 10 * 60 * 1000,
      timelineTtlMs: 5 * 60 * 1000,
      maxEntries: 120,
    },
    // 可选的 API 代理模板，例如 "https://proxy.example/?url={url}"；留空代表直连
    proxy: "",
    // 图片显示/下载兜底代理，用于 pbs.twimg.com 无法直连时；"{url}" 会被 URL 编码后的地址替换
    imageProxy: "https://wsrv.nl/?url={url}",
    defaultHandle: "SI_LONG_NN09",
    defaultLimit: 20,
    // 上游 fxtwitter /2/search 当前返回 503；保持 false 以诚实提示，未来恢复后可改 true
    enableKeywordSearch: false,
  });

  function isObj(v) {
    return !!v && typeof v === "object" && !Array.isArray(v);
  }

  function clone(v) {
    return JSON.parse(JSON.stringify(v));
  }

  function numOr(v) {
    const n = Number(v);
    return Number.isFinite(n) ? n : 0;
  }

  function normalizeConfig(input) {
    const out = clone(DEFAULT_CONFIG);
    if (!isObj(input)) return out;

    const src = clone(input);
    if (typeof src.timeout === "number" && src.timeoutMs === undefined) src.timeoutMs = src.timeout;
    if (typeof src.proxy === "string") out.proxy = src.proxy.trim();
    if (typeof src.imageProxy === "string") out.imageProxy = src.imageProxy.trim();
    if (typeof src.FX_BASE_URL === "string" && src.FX_BASE_URL.trim()) out.FX_BASE_URL = src.FX_BASE_URL.trim().replace(/\/+$/, "");
    if (Array.isArray(src.FX_BACKUP_BASE_URLS)) {
      out.FX_BACKUP_BASE_URLS = src.FX_BACKUP_BASE_URLS
        .map((x) => String(x || "").trim().replace(/\/+$/, ""))
        .filter(Boolean);
    }
    if (typeof src.XMD_BASE_URL === "string") out.XMD_BASE_URL = src.XMD_BASE_URL.trim().replace(/\/+$/, "");
    if (typeof src.XLOOKUP_BASE_URL === "string") out.XLOOKUP_BASE_URL = src.XLOOKUP_BASE_URL.trim().replace(/\/+$/, "");
    if (typeof src.VX_BASE_URL === "string") out.VX_BASE_URL = src.VX_BASE_URL.trim().replace(/\/+$/, "");
    if (src.persistentCache !== undefined) out.persistentCache = !!src.persistentCache;
    if (src.timeoutMs !== undefined) out.timeoutMs = Math.max(200, numOr(src.timeoutMs));
    if (src.downloadTimeoutMs !== undefined) out.downloadTimeoutMs = Math.max(1000, numOr(src.downloadTimeoutMs));
    if (src.defaultHandle !== undefined) out.defaultHandle = String(src.defaultHandle || "").replace(/^@+/, "").trim();
    if (src.defaultLimit !== undefined) out.defaultLimit = Math.max(1, Math.min(50, Math.round(numOr(src.defaultLimit))));
    if (src.enableKeywordSearch !== undefined) out.enableKeywordSearch = !!src.enableKeywordSearch;

    const rl = isObj(src.rateLimit) ? src.rateLimit : {};
    if (src.concurrency !== undefined && rl.concurrency === undefined) rl.concurrency = src.concurrency;
    if (src.minIntervalMs !== undefined && rl.minIntervalMs === undefined) rl.minIntervalMs = src.minIntervalMs;
    if (src.maxRetries !== undefined && rl.maxRetries === undefined) rl.maxRetries = src.maxRetries;
    if (rl.concurrency !== undefined) out.rateLimit.concurrency = Math.max(1, Math.min(2, Math.round(numOr(rl.concurrency))));
    if (rl.minIntervalMs !== undefined) out.rateLimit.minIntervalMs = Math.max(0, numOr(rl.minIntervalMs));
    if (rl.maxRetries !== undefined) out.rateLimit.maxRetries = Math.max(0, Math.min(5, Math.round(numOr(rl.maxRetries))));
    if (rl.retryBaseDelayMs !== undefined) out.rateLimit.retryBaseDelayMs = Math.max(0, numOr(rl.retryBaseDelayMs));
    if (rl.retryMaxDelayMs !== undefined) out.rateLimit.retryMaxDelayMs = Math.max(0, numOr(rl.retryMaxDelayMs));

    const c = isObj(src.cache) ? src.cache : {};
    if (c.statusTtlMs !== undefined) out.cache.statusTtlMs = Math.max(1000, numOr(c.statusTtlMs));
    if (c.timelineTtlMs !== undefined) out.cache.timelineTtlMs = Math.max(1000, numOr(c.timelineTtlMs));
    if (c.maxEntries !== undefined) out.cache.maxEntries = Math.max(10, Math.round(numOr(c.maxEntries)));
    return out;
  }

  /* ---------------------------------------------------------------------
   * 2. 解析层：输入识别、帖子/用户/媒体/时间线规范化
   * ------------------------------------------------------------------- */
  const RESERVED_PATHS = new Set([
    "home", "explore", "search", "i", "intent", "settings", "login", "logout", "tos", "privacy",
    "share", "messages", "notifications", "compose", "signup", "account", "download", "about",
  ]);

  function cleanInput(raw) {
    return String(raw == null ? "" : raw).replace(/[\u200B-\u200D\uFEFF]/g, "").trim();
  }

  function parseInput(raw) {
    const text = cleanInput(raw).replace(/[＠]/g, "@");
    if (!text) return { type: "empty", query: "" };

    // 推文链接：x.com / twitter.com / mobile.twitter.com，兼容 www./m. 与分享文本里的链接
    // 支持 /user/status/<id>、/i/status/<id>、/i/web/status/<id>、/status/<id>，自动忽略 ?s=20&t=...
    const statusRe = /(?:https?:\/\/)?(?:www\.|mobile\.|m\.)?(?:x\.com|twitter\.com)\/(?:([A-Za-z0-9_]{1,15})\/|i\/web\/)?status\/(\d{1,20})(?:[/?#][^\s]*)?/i;
    const sm = text.match(statusRe);
    if (sm) {
      const id = sm[2];
      const user = sm[1] && sm[1].toLowerCase() !== "i" ? sm[1] : "";
      return {
        type: "status",
        id,
        handle: user,
        url: user ? `https://x.com/${user}/status/${id}` : `https://x.com/i/status/${id}`,
        query: text,
      };
    }

    // 个人主页链接：https://x.com/<handle>
    const profileUrlRe = /^(?:https?:\/\/)?(?:www\.|mobile\.|m\.)?(?:x\.com|twitter\.com)\/([A-Za-z0-9_]{1,15})\/?(?:[?#].*)?$/i;
    const pm = text.match(profileUrlRe);
    if (pm && !RESERVED_PATHS.has(pm[1].toLowerCase())) {
      return { type: "profile", handle: pm[1], url: `https://x.com/${pm[1]}`, query: text };
    }

    // @handle
    if (/^@[A-Za-z0-9_]{1,15}$/.test(text)) {
      const handle = text.slice(1);
      return { type: "profile", handle, url: `https://x.com/${handle}`, query: text };
    }

    // 纯作者名/ID（字母数字下划线，1~15 位）
    if (/^[A-Za-z0-9_]{1,15}$/.test(text)) {
      return { type: "profile", handle: text, url: `https://x.com/${text}`, query: text };
    }

    // 其他文本：关键词（fxtwitter 公开搜索目前 503，界面会如实提示）
    return { type: "keyword", query: text };
  }

  function normalizeHandle(raw) {
    return String(raw == null ? "" : raw).replace(/^@+/, "").trim();
  }

  function normalizeUser(u) {
    if (!isObj(u)) return null;
    const handle = String(u.screen_name || u.username || u.handle || "").replace(/^@+/, "").trim();
    const name = String(u.name || handle || "").trim();
    if (!handle && !name) return null;
    const websiteRaw = u.website;
    const website =
      isObj(websiteRaw) ? String(websiteRaw.url || "").trim()
        : typeof websiteRaw === "string" ? websiteRaw.trim() : "";
    const verification = isObj(u.verification) ? u.verification : {};
    return {
      id: String(u.id || u.id_str || ""),
      name: name || handle,
      handle,
      avatar: String(u.avatar_url || u.profile_image_url_https || u.profile_image_url || ""),
      banner: String(u.banner_url || u.profile_banner_url || ""),
      description: String(u.description || ""),
      location: String(u.location || ""),
      website,
      url: handle ? `https://x.com/${handle}` : "",
      followers: numOr(u.followers !== undefined ? u.followers : u.followers_count),
      following: numOr(u.following !== undefined ? u.following : u.friends_count),
      statuses: numOr(u.statuses !== undefined ? u.statuses : u.statuses_count),
      likes: numOr(u.likes),
      mediaCount: numOr(u.media_count),
      joined: String(u.joined || u.created_at || ""),
      protected: !!u.protected,
      verified: !!u.verified || !!verification.verified,
      verifiedType: String(verification.type || u.verified_type || ""),
    };
  }

  function normalizePoll(poll) {
    if (!isObj(poll) || !Array.isArray(poll.choices) || !poll.choices.length) return null;
    return {
      choices: poll.choices.map((c) => ({
        label: String((c && c.label) || ""),
        count: numOr(c && c.count),
        percentage: Math.max(0, Math.min(100, numOr(c && c.percentage))),
      })),
      totalVotes: numOr(poll.total_votes),
      endsAt: String(poll.ends_at || ""),
      timeLeft: String(poll.time_left_en || ""),
    };
  }

  function normalizeArticle(a) {
    if (!isObj(a)) return null;
    let text = String(a.preview_text || "").trim();
    const blocks = a.content && Array.isArray(a.content.blocks) ? a.content.blocks : [];
    if (blocks.length) {
      const parts = [];
      for (const b of blocks) {
        const data = b && isObj(b.data) ? b.data : {};
        const val = data.text || data.title || "";
        if (val) parts.push(String(val).trim());
      }
      if (parts.join("").trim().length > text.length) text = parts.join("\n\n");
    }
    const coverInfo =
      a.cover_media && a.cover_media.media_info && isObj(a.cover_media.media_info) ? a.cover_media.media_info : {};
    const cover = String(coverInfo.original_img_url || a.cover_url || "");
    const title = String(a.title || "").trim();
    if (!title && !text && !cover) return null;
    return {
      id: String(a.id || ""),
      title,
      text,
      preview: String(a.preview_text || ""),
      cover,
      createdAt: String(a.created_at || ""),
      modifiedAt: String(a.modified_at || ""),
    };
  }

  function pickBestVideoUrl(video) {
    if (!isObj(video)) return "";
    const candidates = [];
    const add = (url, obj, index) => {
      const u = String(url || "");
      if (!/^https?:\/\//i.test(u)) return;
      if (/\.m3u8(?:$|[?#])/i.test(u)) return;
      const container = String((obj && obj.container) || "").toLowerCase();
      const codec = String((obj && obj.codec) || "").toLowerCase();
      const isMp4 = /mp4/i.test(container) || /\.mp4(?:$|[?#])/i.test(u);
      const bitrate = numOr(obj && obj.bitrate);
      const size = numOr(obj && obj.size) || numOr(obj && obj.filesize);
      let score = bitrate || size / 8;
      if (isMp4) score += 1e12;
      if (codec && /avc|h264/i.test(codec)) score += 5e11;
      if (/hevc|h265/i.test(codec)) score -= 5e10;
      candidates.push({ url: u, score: score || 1, index: index || 0 });
    };
    if (Array.isArray(video.formats)) video.formats.forEach((f, i) => add(f && f.url, f, i));
    if (video.url) add(video.url, { container: video.container, codec: video.codec }, 0);
    if (!candidates.length) return String(video.url || "");
    candidates.sort((a, b) => b.score - a.score || a.index - b.index);
    return candidates[0].url;
  }

  function normalizeMedia(media) {
    const result = { items: [], external: null };
    if (!isObj(media)) return result;

    const seen = new Set();
    const pushItem = (raw, fallbackType) => {
      if (!isObj(raw)) return;
      const rawType = String(raw.type || fallbackType || "photo").toLowerCase();
      const isGifType = rawType === "gif" || rawType === "animated_gif";
      const isVideoType = rawType === "video" || isGifType;
      const id = String(raw.id || raw.media_key || "");
      let url = String(raw.url || raw.media_url_https || raw.media_url || "");
      if (!url && isObj(raw.formats)) {
        url = String(raw.formats.jpeg || raw.formats.webp || raw.formats.png || raw.formats.mp4 || "");
      }
      if (!url && isVideoType) url = pickBestVideoUrl(raw);
      if (!url) return;
      const dedupeKey = id || url.replace(/[?&](?:name|format)=[^&]+/g, "");
      if (seen.has(dedupeKey)) return;
      seen.add(dedupeKey);

      if (rawType === "photo" || rawType === "image" || rawType === "mosaic_photo" || rawType === "mosaic") {
        result.items.push({
          type: "photo",
          id,
          url,
          width: numOr(raw.width),
          height: numOr(raw.height),
          alt: String(raw.altText || raw.alt_text || raw.ext_alt_text || ""),
        });
        return;
      }

      const isGif = isGifType;
      if (isVideoType) {
        const playUrl = pickBestVideoUrl(raw);
        const src = playUrl || url;
        if (!src) return;
        result.items.push({
          type: "video",
          id,
          url: src,
          poster: String(raw.thumbnail_url || raw.poster || ""),
          duration: numOr(raw.duration),
          width: numOr(raw.width),
          height: numOr(raw.height),
          isGif: isGif || /\.gif(?:$|[?#])/i.test(src),
          formats: Array.isArray(raw.formats)
            ? raw.formats.map((f) => ({
                url: String((f && f.url) || ""),
                container: String((f && f.container) || ""),
                codec: String((f && f.codec) || ""),
                bitrate: numOr(f && f.bitrate),
                size: numOr(f && f.size),
                width: numOr(f && f.width),
                height: numOr(f && f.height),
              }))
            : [],
          alt: String(raw.altText || raw.alt_text || raw.ext_alt_text || ""),
        });
        return;
      }
      // 未知类型按图片兜底
      result.items.push({ type: "photo", id, url, width: numOr(raw.width), height: numOr(raw.height), alt: String(raw.altText || "") });
    };

    if (Array.isArray(media.all) && media.all.length) {
      media.all.forEach((m) => pushItem(m));
    } else {
      if (Array.isArray(media.photos)) media.photos.forEach((m) => pushItem(m, "photo"));
      if (Array.isArray(media.videos)) media.videos.forEach((m) => pushItem(m, "video"));
      if (isObj(media.mosaic)) pushItem(media.mosaic, "mosaic_photo");
      if (Array.isArray(media.mosaic)) media.mosaic.forEach((m) => pushItem(m, "mosaic_photo"));
    }

    if (isObj(media.external) && media.external.url) {
      result.external = {
        type: "external",
        url: String(media.external.url),
        thumbnail: String(media.external.thumbnail_url || ""),
        title: String(media.external.title || "外部视频"),
      };
    }
    return result;
  }

  function normalizeStatus(raw, depth) {
    if (!isObj(raw)) return null;
    const type = String(raw.type || "status").toLowerCase();
    if (type === "tombstone" && !raw.text) return null;
    const author = normalizeUser(raw.author);
    const id = String(raw.id || raw.id_str || "");
    const text = String(raw.text || (isObj(raw.raw_text) ? raw.raw_text.text : "") || "");
    if (!id && !text) return null;
    const screen = author && author.handle ? author.handle : "";
    const createdAt = String(raw.created_at || "");
    let timestamp = numOr(raw.created_timestamp) * 1000;
    if (!timestamp && createdAt) timestamp = Date.parse(createdAt) || 0;

    const status = {
      id,
      url: String(raw.url || (screen ? `https://x.com/${screen}/status/${id}` : id ? `https://x.com/i/status/${id}` : "")),
      text,
      createdAt,
      timestamp,
      author,
      likes: numOr(raw.likes),
      reposts: numOr(raw.reposts),
      replies: numOr(raw.replies),
      quotes: numOr(raw.quotes),
      views: numOr(raw.views !== undefined ? raw.views : raw.views_count),
      bookmarks: numOr(raw.bookmarks),
      lang: String(raw.lang || ""),
      isNote: !!raw.is_note_tweet,
      replyingTo: raw.replying_to || null,
      media: normalizeMedia(raw.media),
      article: normalizeArticle(raw.article),
      poll: normalizePoll(raw.poll),
      translation: isObj(raw.translation) && raw.translation.text
        ? { text: String(raw.translation.text), targetLang: String(raw.translation.target_lang || "") }
        : null,
      quote: null,
      rawType: type,
      threadCount: numOr(raw._threadCount),
    };
    if (depth !== false && raw.quote) status.quote = normalizeStatus(raw.quote, false);
    return status;
  }

  function normalizeConversation(data, fallbackId) {
    const src = isObj(data) ? data : {};
    let focalRaw = src.status || src.tweet || null;
    let status = normalizeStatus(focalRaw) || null;

    const threadRaw = Array.isArray(src.thread) ? src.thread : [];
    let thread = threadRaw.map((x) => normalizeStatus(x)).filter(Boolean);
    const repliesRaw = Array.isArray(src.replies) ? src.replies : [];
    const replies = repliesRaw.map((x) => normalizeStatus(x)).filter(Boolean);

    if (!status && thread.length) status = thread[thread.length - 1];
    const id = status ? status.id : String(fallbackId || "");
    if (status && !status.id) status.id = id;
    if (!status) {
      return null;
    }
    // 线程里包含焦点帖时去重；回复里去掉焦点帖
    thread = thread.filter((x, i, arr) => x.id !== status.id && arr.findIndex((y) => y.id === x.id) === i);
    const filteredReplies = replies.filter((x, i, arr) => x.id !== status.id && arr.findIndex((y) => y.id === x.id) === i);

    return {
      id,
      status,
      author: normalizeUser(src.author) || status.author,
      thread,
      replies: filteredReplies,
      cursor: src.cursor && src.cursor.bottom ? String(src.cursor.bottom) : "",
      source: String(src.source || "fxtwitter"),
    };
  }

  function normalizeTimeline(data, source, profile, handle) {
    const src = isObj(data) ? data : {};
    const rawList = Array.isArray(src.results) ? src.results : Array.isArray(src.posts) ? src.posts : [];
    const posts = [];
    const seen = new Set();
    for (const entry of rawList) {
      let st = null;
      if (isObj(entry) && String(entry.type || "").toLowerCase() === "thread" && Array.isArray(entry.statuses) && entry.statuses.length) {
        // v2 分组线程：取最新一条展示；其余属同一串
        st = normalizeStatus(entry.statuses[entry.statuses.length - 1]);
        if (st) st.threadCount = entry.statuses.length;
      } else {
        st = normalizeStatus(entry);
      }
      if (st && st.id && !seen.has(st.id)) {
        seen.add(st.id);
        posts.push(st);
      }
    }
    let prof = normalizeUser(profile || src.profile);
    if (!prof && posts.length && posts[0].author) prof = posts[0].author;
    const cursorRaw = src.cursor && (src.cursor.bottom || src.cursor.top) ? src.cursor.bottom || "" : "";
    const nextCursor = String(src.nextCursor || src.next_cursor || cursorRaw || "");
    return {
      handle: normalizeHandle(handle || (prof && prof.handle) || ""),
      profile: prof,
      posts,
      nextCursor,
      source: String(source || "fxtwitter"),
      partial: false,
      notice: "",
    };
  }

  /* ---------------------------------------------------------------------
   * 3. 缓存层：本地 TTL 缓存（单帖 10 分钟 / 时间线 5 分钟）
   * ------------------------------------------------------------------- */
  const CACHE_STORAGE_KEY = "sl.twitter.cache.v1";
  // 过期缓存保留 24 小时：上游所有公开源同时不可用时，用上次成功内容兜底，不误报“没有找到”
  const STALE_WINDOW_MS = 24 * 60 * 60 * 1000;

  function TTLCache(options) {
    const opt = options || {};
    this.ttlStatusMs = opt.statusTtlMs || DEFAULT_CONFIG.cache.statusTtlMs;
    this.ttlTimelineMs = opt.timelineTtlMs || DEFAULT_CONFIG.cache.timelineTtlMs;
    this.maxEntries = opt.maxEntries || DEFAULT_CONFIG.cache.maxEntries;
    this.now = opt.now || (() => Date.now());
    this.storageKey = opt.storageKey || CACHE_STORAGE_KEY;
    let storage = opt.storage;
    if (storage === undefined) {
      try {
        storage = typeof localStorage !== "undefined" ? localStorage : null;
      } catch (_e) {
        storage = null;
      }
    }
    this.storage = storage || null;
    this.map = new Map();
    this._load();
  }

  TTLCache.prototype._load = function () {
    if (!this.storage) return;
    try {
      const raw = this.storage.getItem(this.storageKey);
      if (!raw) return;
      const obj = JSON.parse(raw);
      if (!isObj(obj)) return;
      const now = this.now();
      Object.keys(obj).forEach((k) => {
        const e = obj[k];
        if (isObj(e) && typeof e.e === "number" && e.e > now - STALE_WINDOW_MS) this.map.set(k, e);
      });
      this._prune();
    } catch (_e) {
      this.map.clear();
    }
  };

  TTLCache.prototype._save = function () {
    if (!this.storage) return;
    try {
      const obj = {};
      this.map.forEach((v, k) => { obj[k] = v; });
      this.storage.setItem(this.storageKey, JSON.stringify(obj));
    } catch (_e) {
      // 配额满或隐私模式：退回内存缓存，不影响使用
    }
  };

  TTLCache.prototype._prune = function () {
    const now = this.now();
    const expired = [];
    this.map.forEach((v, k) => { if (!v || typeof v.e !== "number" || v.e <= now - STALE_WINDOW_MS) expired.push(k); });
    expired.forEach((k) => this.map.delete(k));
    while (this.map.size > this.maxEntries) {
      const first = this.map.keys().next();
      if (first.done) break;
      this.map.delete(first.value);
    }
  };

  TTLCache.prototype.get = function (key) {
    const entry = this.map.get(key);
    if (!entry) return undefined;
    if (entry.e <= this.now()) return undefined;
    // 刷新 LRU 顺序
    this.map.delete(key);
    this.map.set(key, entry);
    return entry.v;
  };

  TTLCache.prototype.getStale = function (key) {
    const entry = this.map.get(key);
    if (!entry) return undefined;
    if (typeof entry.e !== "number" || entry.e <= this.now() - STALE_WINDOW_MS) {
      this.map.delete(key);
      return undefined;
    }
    return entry.v;
  };

  TTLCache.prototype.set = function (key, value, ttlMs) {
    if (!key || value === undefined || value === null) return;
    const ttl = typeof ttlMs === "number" && ttlMs > 0 ? ttlMs : this.ttlStatusMs;
    this.map.set(key, { e: this.now() + ttl, v: value });
    this._prune();
    this._save();
  };

  TTLCache.prototype.delete = function (key) {
    if (this.map.delete(key)) this._save();
  };

  TTLCache.prototype.clear = function () {
    this.map.clear();
    if (this.storage) {
      try { this.storage.removeItem(this.storageKey); } catch (_e) {}
    }
  };

  TTLCache.prototype.configure = function (opts) {
    if (!opts) return;
    if (opts.statusTtlMs) this.ttlStatusMs = opts.statusTtlMs;
    if (opts.timelineTtlMs) this.ttlTimelineMs = opts.timelineTtlMs;
    if (opts.maxEntries) this.maxEntries = opts.maxEntries;
    this._prune();
    this._save();
  };

  /* ---------------------------------------------------------------------
   * 3.1 永久缓存（IndexedDB）：头像、昵称、资料、主页时间线、单帖
   *     默认开启；除非用户手动清除，否则一直保留（不受 TTL / 24 小时过期限制）
   * ------------------------------------------------------------------- */
  const PERSIST_DB_NAME = "sl_twitter_cache_v1";
  const PERSIST_STORE_NAME = "kv";

  function createIndexedDBStore() {
    let dbPromise = null;
    function openDB() {
      if (dbPromise) return dbPromise;
      dbPromise = new Promise((resolve, reject) => {
        let req;
        try {
          req = indexedDB.open(PERSIST_DB_NAME, 1);
        } catch (e) {
          reject(e);
          return;
        }
        req.onupgradeneeded = () => {
          try {
            const db = req.result;
            if (db && !db.objectStoreNames.contains(PERSIST_STORE_NAME)) db.createObjectStore(PERSIST_STORE_NAME);
          } catch (_e) {}
        };
        req.onsuccess = () => resolve(req.result);
        req.onerror = () => reject(req.error || new Error("indexedDB open failed"));
        req.onblocked = () => reject(new Error("indexedDB blocked"));
      }).catch((err) => {
        dbPromise = null;
        throw err;
      });
      return dbPromise;
    }
    function run(mode, action) {
      return openDB().then((db) => new Promise((resolve, reject) => {
        let tx;
        try {
          tx = db.transaction(PERSIST_STORE_NAME, mode);
        } catch (e) {
          reject(e);
          return;
        }
        let request;
        try {
          request = action(tx.objectStore(PERSIST_STORE_NAME));
        } catch (e) {
          reject(e);
          return;
        }
        tx.oncomplete = () => resolve(request ? request.result : undefined);
        tx.onerror = () => reject(tx.error || new Error("indexedDB transaction failed"));
        tx.onabort = () => reject(tx.error || new Error("indexedDB transaction aborted"));
      }));
    }
    return {
      get(key) {
        return run("readonly", (store) => store.get(String(key))).then((v) => (v === undefined ? null : v));
      },
      set(key, value) {
        return run("readwrite", (store) => store.put(value, String(key)));
      },
      delete(key) {
        return run("readwrite", (store) => store.delete(String(key)));
      },
      clear() {
        return run("readwrite", (store) => store.clear());
      },
    };
  }

  function resolvePersistentStore(options) {
    const opt = options || {};
    if (Object.prototype.hasOwnProperty.call(opt, "persistentStore")) return opt.persistentStore || null;
    try {
      if (typeof indexedDB !== "undefined") return createIndexedDBStore();
    } catch (_e) {}
    return null;
  }

  /* ---------------------------------------------------------------------
   * 4. 限速层：并发 <= 2，请求间隔 >= minIntervalMs
   * ------------------------------------------------------------------- */
  function Limiter(options) {
    const opt = options || {};
    // maxCap 默认 2（公开接口的保守限速）；关注列表专用限速器可单独放宽到 6
    this.maxCap = Math.max(1, Math.round(numOr(opt.maxCap) || 2));
    this.maxConcurrent = Math.max(1, Math.min(this.maxCap, Math.round(numOr(opt.concurrency) || 2)));
    this.minIntervalMs = Math.max(0, numOr(opt.minIntervalMs));
    this.now = opt.now || (() => Date.now());
    this.setTimer = opt.setTimeout || ((fn, ms) => setTimeout(fn, ms));
    this.active = 0;
    this.nextStart = 0;
    this.queue = [];
    this._timer = null;
  }

  Limiter.prototype.setLimits = function (rateLimit) {
    if (!rateLimit) return;
    if (rateLimit.concurrency !== undefined) this.maxConcurrent = Math.max(1, Math.min(this.maxCap, Math.round(numOr(rateLimit.concurrency) || 1)));
    if (rateLimit.minIntervalMs !== undefined) this.minIntervalMs = Math.max(0, numOr(rateLimit.minIntervalMs));
    this._pump();
  };

  Limiter.prototype.run = function (task) {
    const self = this;
    return new Promise((resolve, reject) => {
      self.queue.push({ task, resolve, reject });
      self._pump();
    });
  };

  Limiter.prototype._pump = function () {
    if (this._timer) {
      clearTimeout(this._timer);
      this._timer = null;
    }
    while (this.active < this.maxConcurrent && this.queue.length) {
      const wait = this.nextStart - this.now();
      if (wait > 0) {
        this._timer = this.setTimer(() => {
          this._timer = null;
          this._pump();
        }, Math.ceil(wait));
        return;
      }
      const job = this.queue.shift();
      this.active += 1;
      this.nextStart = this.now() + this.minIntervalMs;
      Promise.resolve()
        .then(job.task)
        .then(job.resolve, job.reject)
        .finally(() => {
          this.active -= 1;
          this._pump();
        });
    }
  };

  /* ---------------------------------------------------------------------
   * 5. 接口层
   * ------------------------------------------------------------------- */
  function TwitterError(message, info) {
    const i = info || {};
    const e = Error.call(this, message);
    this.name = "TwitterError";
    this.message = message || "请求失败";
    this.code = i.code || "ERR";
    this.status = i.status || 0;
    this.retryable = i.retryable !== undefined ? !!i.retryable : false;
    this.retryAfterMs = i.retryAfterMs || 0;
    this.detail = i.detail || "";
    if (e.stack) this.stack = e.stack;
  }
  TwitterError.prototype = Object.create(Error.prototype);
  TwitterError.prototype.constructor = TwitterError;

  const ERROR_TEXT = {
    NOT_FOUND: "没有找到对应内容（账号或帖子可能不存在、已删除、改名，或设为受保护）",
    TIMEOUT: "请求超时，请检查网络后重试",
    NETWORK: "连不上公开数据源，请检查网络或在设置里切换镜像地址",
    RATE_LIMIT: "请求太频繁，请稍等一会儿再试",
    UPSTREAM: "公开接口暂时不可用，请稍后重试，或切换镜像地址",
    PROTECTED: "该内容可能受保护或未公开，无法只读查看",
    BAD_RESPONSE: "公开接口返回的数据格式异常，请稍后重试",
    ABORTED: "请求已取消",
    SEARCH_DISABLED: "匿名直连模式下暂不支持全站关键词搜索",
  };

  function mapHttpStatus(status, retryAfterMs) {
    if (status === 404) return new TwitterError(ERROR_TEXT.NOT_FOUND, { code: "NOT_FOUND", status: 404 });
    if (status === 401 || status === 403) return new TwitterError(ERROR_TEXT.PROTECTED, { code: "PROTECTED", status });
    if (status === 429) return new TwitterError(ERROR_TEXT.RATE_LIMIT, { code: "RATE_LIMIT", status: 429, retryable: true, retryAfterMs });
    if (status >= 500) return new TwitterError(ERROR_TEXT.UPSTREAM, { code: "UPSTREAM", status, retryable: true });
    return new TwitterError(`公开接口返回错误（${status}），请稍后重试`, { code: "HTTP_" + status, status });
  }

  function friendlyError(err) {
    if (!err) return "加载失败，请稍后重试";
    if (typeof err === "string") return err;
    if (err.code === "SEARCH_DISABLED") return ERROR_TEXT.SEARCH_DISABLED;
    if (err.status === 404 || err.code === "NOT_FOUND") return ERROR_TEXT.NOT_FOUND;
    if (err.code === "PROTECTED") return ERROR_TEXT.PROTECTED;
    if (err.code === "TIMEOUT") return ERROR_TEXT.TIMEOUT;
    if (err.code === "NETWORK") return ERROR_TEXT.NETWORK;
    if (err.status === 429 || err.code === "RATE_LIMIT") return ERROR_TEXT.RATE_LIMIT;
    if (err.status >= 500 || err.code === "UPSTREAM") return ERROR_TEXT.UPSTREAM;
    if (err.code === "BAD_RESPONSE") return ERROR_TEXT.BAD_RESPONSE;
    if (err.code === "ABORTED") return ERROR_TEXT.ABORTED;
    return err.message || "加载失败，请稍后重试";
  }

  function parseRetryAfter(headers) {
    if (!headers || typeof headers.get !== "function") return 0;
    const raw = headers.get("retry-after");
    if (!raw) return 0;
    const sec = Number(raw);
    if (Number.isFinite(sec) && sec > 0) return sec * 1000;
    const date = Date.parse(raw);
    if (Number.isFinite(date)) return Math.max(0, date - Date.now());
    return 0;
  }

  function encodeHandle(h) {
    return encodeURIComponent(normalizeHandle(h));
  }

  function createAPI(options) {
    const opt = options || {};
    let config = normalizeConfig(opt.config || {});
    const fetchImpl = opt.fetch || (typeof fetch === "function" ? (u, init) => fetch(u, init) : null);
    const sleep = opt.sleep || ((ms) => new Promise((r) => setTimeout(r, ms)));
    const now = opt.now || (() => Date.now());
    const random = opt.random || Math.random;
    const cache = opt.cache || new TTLCache({
      statusTtlMs: config.cache.statusTtlMs,
      timelineTtlMs: config.cache.timelineTtlMs,
      maxEntries: config.cache.maxEntries,
      storage: opt.storage,
      now,
    });
    let limiter = new Limiter({
      concurrency: config.rateLimit.concurrency,
      minIntervalMs: config.rateLimit.minIntervalMs,
      now,
      setTimeout: opt.setTimeout,
    });
    // 关注列表的资料批量读取专用：并发最多 4、间隔 120ms，不挤占主接口的保守限速
    const profileLimiter = new Limiter({
      concurrency: 4,
      minIntervalMs: 120,
      maxCap: 6,
      now,
      setTimeout: opt.setTimeout,
    });
    // 永久缓存（IndexedDB）；Node 测试环境没有 indexedDB 时自动退回 null（只用内存 TTL 缓存）
    const persistentStore = resolvePersistentStore(opt);
    const persMemo = new Map();

    function persistentAvailable() {
      return !!(config.persistentCache && persistentStore);
    }
    async function persistentGet(key) {
      if (!persistentAvailable()) return null;
      if (persMemo.has(key)) return persMemo.get(key);
      try {
        const val = await persistentStore.get(key);
        if (val) {
          persMemo.set(key, val);
          return val;
        }
      } catch (_e) {}
      return null;
    }
    function persistentSet(key, value) {
      if (!persistentAvailable() || value === undefined || value === null) return;
      persMemo.set(key, value);
      try {
        Promise.resolve(persistentStore.set(key, value)).catch(() => {});
      } catch (_e) {}
    }
    async function clearPersistentCache() {
      persMemo.clear();
      if (!persistentStore) return;
      try { await persistentStore.clear(); } catch (_e) {}
    }
    const debugStats = { requests: 0, cacheHits: 0, retries: 0, errors: 0 };
    const profileInflight = new Map();


    function getConfig() {
      return clone(config);
    }

    function setConfig(patch) {
      config = normalizeConfig(Object.assign({}, config, patch || {}));
      limiter.setLimits(config.rateLimit);
      cache.configure(config.cache);
      return getConfig();
    }

    function resetConfig(base) {
      config = normalizeConfig(base || config);
      limiter.setLimits(config.rateLimit);
      cache.configure(config.cache);
      return getConfig();
    }

    function buildRequestUrl(rawUrl) {
      if (!config.proxy) return rawUrl;
      const enc = encodeURIComponent(rawUrl);
      return config.proxy.indexOf("{url}") >= 0
        ? config.proxy.replace("{url}", enc)
        : config.proxy + enc;
    }

    function fxBases() {
      return [config.FX_BASE_URL].concat(config.FX_BACKUP_BASE_URLS || []).filter(Boolean);
    }

    async function doFetch(url) {
      if (!fetchImpl) throw new TwitterError(ERROR_TEXT.NETWORK, { code: "NETWORK", retryable: false });
      const ctrl = new AbortController();
      let timedOut = false;
      const timer = setTimeout(() => {
        timedOut = true;
        try { ctrl.abort(); } catch (_e) {}
      }, config.timeoutMs);
      debugStats.requests += 1;
      try {
        let res;
        try {
          res = await fetchImpl(buildRequestUrl(url), {
            method: "GET",
            headers: { Accept: "application/json" },
            credentials: "omit",
            mode: "cors",
            cache: "no-store",
            referrerPolicy: "no-referrer",
            signal: ctrl.signal,
          });
        } catch (e) {
          if (e && e.name === "AbortError" && !timedOut) throw new TwitterError(ERROR_TEXT.ABORTED, { code: "ABORTED" });
          if (timedOut) throw new TwitterError(ERROR_TEXT.TIMEOUT, { code: "TIMEOUT", retryable: true });
          throw new TwitterError(ERROR_TEXT.NETWORK, { code: "NETWORK", retryable: true });
        }
        let text = "";
        try {
          text = await res.text();
        } catch (_e) {
          if (timedOut) throw new TwitterError(ERROR_TEXT.TIMEOUT, { code: "TIMEOUT", retryable: true });
          throw new TwitterError(ERROR_TEXT.NETWORK, { code: "NETWORK", retryable: true });
        }
        if (!res.ok) {
          throw mapHttpStatus(res.status, parseRetryAfter(res.headers));
        }
        let data;
        try {
          data = text ? JSON.parse(text) : null;
        } catch (_e) {
          throw new TwitterError(ERROR_TEXT.BAD_RESPONSE, { code: "BAD_RESPONSE", retryable: false });
        }
        if (data && typeof data.code === "number" && data.code >= 400) {
          const err = mapHttpStatus(data.code, 0);
          // 尽量保留上游对 404 的语义，但不把原始堆栈或无关信息展示给用户
          throw err;
        }
        if (!data || typeof data !== "object") {
          throw new TwitterError(ERROR_TEXT.BAD_RESPONSE, { code: "BAD_RESPONSE", retryable: false });
        }
        return data;
      } finally {
        clearTimeout(timer);
      }
    }

    async function requestJson(url, reqOpts) {
      const ro = reqOpts || {};
      const maxRetries = ro.retries !== undefined ? Math.max(0, Math.min(5, ro.retries)) : config.rateLimit.maxRetries;
      let attempt = 0;
      for (;;) {
        try {
          if (ro.bypassLimiter) {
            return await doFetch(url);
          }
          if (ro.fast) {
            return await profileLimiter.run(() => doFetch(url));
          }
          return await limiter.run(() => doFetch(url));
        } catch (err) {
          debugStats.errors += 1;
          const retryable = !!err.retryable && err.code !== "ABORTED";
          if (!retryable || attempt >= maxRetries || (ro.signal && ro.signal.aborted)) throw err;
          attempt += 1;
          debugStats.retries += 1;
          let delay = Math.min(
            config.rateLimit.retryMaxDelayMs,
            config.rateLimit.retryBaseDelayMs * Math.pow(2, attempt - 1)
          );
          if (err.retryAfterMs) delay = Math.max(delay, Math.min(config.rateLimit.retryMaxDelayMs, err.retryAfterMs));
          if (delay > 0) delay = Math.max(1, Math.round(delay * (0.85 + random() * 0.3)));
          if (delay > 0) await sleep(delay);
        }
      }
    }

    async function tryBases(pathBuilder, reqOpts) {
      const bases = fxBases();
      let lastErr = null;
      for (let i = 0; i < bases.length; i++) {
        try {
          return await requestJson(pathBuilder(bases[i]), reqOpts);
        } catch (err) {
          lastErr = err;
          if (err.code === "ABORTED") throw err;
        }
      }
      throw lastErr || new TwitterError(ERROR_TEXT.NETWORK, { code: "NETWORK" });
    }

    // 只读接口的“抖动重试”：fxtwitter 边缘节点偶尔会对正常账号/正常时间线误返回 404，
    // 除 429/5xx/超时/网络错误外，对只读资料/媒体接口的 404 也做有限次指数退避重试。
    async function readWithFlakyRetry(pathBuilder, reqOpts, options) {
      const ro = reqOpts || {};
      const opt = options || {};
      const retries = ro.retries !== undefined
        ? Math.max(0, Math.min(5, Math.round(numOr(ro.retries))))
        : Math.max(0, Math.min(5, Math.round(numOr(opt.defaultRetries !== undefined ? opt.defaultRetries : config.rateLimit.maxRetries))));
      let lastErr = null;
      for (let attempt = 0; attempt <= retries; attempt += 1) {
        try {
          return await tryBases(pathBuilder, { signal: ro.signal, retries: 0, fast: !!ro.fast });
        } catch (err) {
          if (err && err.code === "ABORTED") throw err;
          lastErr = err;
          const retry404 = opt.retry404 !== false;
          const transient = !!(
            (err && err.retryable) ||
            (retry404 && err && (err.status === 404 || err.code === "NOT_FOUND")) ||
            (err && err.code === "BAD_RESPONSE")
          );
          if (!transient || attempt >= retries || (ro.signal && ro.signal.aborted)) break;
          let delay = Math.min(
            config.rateLimit.retryMaxDelayMs,
            config.rateLimit.retryBaseDelayMs * Math.pow(2, attempt)
          );
          if (err && err.retryAfterMs) delay = Math.max(delay, Math.min(config.rateLimit.retryMaxDelayMs, err.retryAfterMs));
          if (delay > 0) delay = Math.max(1, Math.round(delay * (0.85 + random() * 0.3)));
          debugStats.retries += 1;
          if (delay > 0) await sleep(delay);
        }
      }
      throw lastErr || new TwitterError(ERROR_TEXT.NETWORK, { code: "NETWORK" });
    }

    async function fetchProfile(handle, reqOpts) {
      const h = normalizeHandle(handle);
      if (!h) throw new TwitterError("请输入作者 @ID", { code: "BAD_INPUT" });
      const ro = reqOpts || {};
      const key = "profile:" + h.toLowerCase();
      const cached = cache.get(key);
      if (cached) {
        debugStats.cacheHits += 1;
        return cached;
      }
      if (config.persistentCache && !ro.fresh) {
        const saved = await persistentGet(key);
        if (saved && saved.handle) {
          debugStats.cacheHits += 1;
          return saved;
        }
      }
      if (profileInflight.has(key)) return profileInflight.get(key);
      const p = (async () => {
        const errs = [];
        let abortedErr = null;
        const track = (err) => {
          if (err && err.code === "ABORTED") abortedErr = err;
          else if (err) errs.push(err);
          return null;
        };
        // 固定顺序 1→4，一起发起（不随机）：1 fxtwitter → 2 x-md → 3 x-lookup → 4 vxtwitter
        const fxTask = readWithFlakyRetry((base) => `${base}/2/profile/${encodeHandle(h)}`, {
          signal: ro.signal,
          retries: ro.retries !== undefined ? ro.retries : Math.min(1, config.rateLimit.maxRetries),
          fast: !!ro.fast,
        }, { retry404: true }).then((data) => {
          return normalizeUser(data.user || data.profile || data);
        }).catch(track);
        const xmdTask = config.XMD_BASE_URL
          ? requestJson(`${config.XMD_BASE_URL}/api/v1/profiles/${encodeHandle(h)}?format=json&limit=1`, {
              signal: ro.signal,
              retries: Math.min(1, config.rateLimit.maxRetries),
              fast: !!ro.fast,
            }).then((data) => normalizeUser(data && (data.profile || data.user || data))).catch(track)
          : null;
        const xlTask = config.XLOOKUP_BASE_URL
          ? requestJson(`${config.XLOOKUP_BASE_URL}/${encodeHandle(h)}?format=json&limit=1`, {
              signal: ro.signal,
              retries: 0,
              fast: !!ro.fast,
            }).then((data) => normalizeUser(data && (data.user || data.profile || data))).catch(track)
          : null;
        const vxTask = config.VX_BASE_URL
          ? requestJson(`${config.VX_BASE_URL}/${encodeHandle(h)}`, {
              signal: ro.signal,
              retries: 0,
              fast: !!ro.fast,
            }).then((data) => normalizeVxUser(data)).catch(track)
          : null;
        const tasks = [fxTask];
        if (xmdTask) tasks.push(xmdTask);
        if (xlTask) tasks.push(xlTask);
        if (vxTask) tasks.push(vxTask);
        const winner = await new Promise((resolve) => {
          let pending = tasks.length;
          tasks.forEach((task) => {
            task.then((user) => {
              if (user && user.handle) {
                resolve(user);
                return;
              }
              pending -= 1;
              if (pending <= 0) resolve(null);
            });
          });
        });
        if (winner) {
          cache.set(key, winner, config.cache.timelineTtlMs);
          persistentSet(key, winner);
          return winner;
        }
        if (abortedErr || (ro.signal && ro.signal.aborted)) {
          throw abortedErr || new TwitterError(ERROR_TEXT.ABORTED, { code: "ABORTED" });
        }
        // 5) 最后兜底：从该账号最新的公开媒体帖里取作者资料（头像、昵称等）
        try {
          const mediaData = await readWithFlakyRetry((base) => `${base}/2/profile/${encodeHandle(h)}/media?count=1`, {
            signal: ro.signal,
            retries: Math.min(1, config.rateLimit.maxRetries),
            fast: !!ro.fast,
          }, { retry404: true });
          const first = mediaData && Array.isArray(mediaData.results) && mediaData.results.length ? mediaData.results[0] : null;
          const author = normalizeUser(first && first.author);
          if (author && author.handle) {
            cache.set(key, author, config.cache.timelineTtlMs);
            persistentSet(key, author);
            return author;
          }
        } catch (err) {
          if (err && err.code === "ABORTED") throw err;
        }
        const staleProfile = cache.getStale(key);
        if (staleProfile && staleProfile.handle) return staleProfile;
        const non404 = errs.find((e) => !isNotFoundError(e));
        if (non404) throw non404;
        if (errs.length) throw errs[0];
        throw new TwitterError(ERROR_TEXT.UPSTREAM, { code: "UPSTREAM" });
      })();
      profileInflight.set(key, p);
      p.then(() => profileInflight.delete(key), () => profileInflight.delete(key));
      return p;
    }

    /* ---------------- 备用公开源适配器（固定顺序，不随机） ---------------- */
    function normalizeVxUser(v) {
      if (!isObj(v) || !v.screen_name) return null;
      return normalizeUser({
        id: v.id !== undefined ? v.id : "",
        screen_name: v.screen_name,
        name: v.name || v.screen_name,
        profile_image_url: v.profile_image_url || "",
        description: v.description || "",
        followers_count: v.followers_count,
        friends_count: v.following_count,
        statuses_count: v.tweet_count,
        created_at: v.created_at || "",
        location: v.location || "",
        protected: v.protected,
      });
    }

    function vxToRawStatus(v) {
      if (!isObj(v) || (!v.tweetID && !v.text)) return null;
      const items = [];
      (Array.isArray(v.media_extended) ? v.media_extended : []).forEach((m) => {
        if (!isObj(m)) return;
        const kind = String(m.type || "").toLowerCase();
        const size = isObj(m.size) ? m.size : {};
        const item = {
          type: kind === "image" ? "photo" : kind === "gif" ? "gif" : "video",
          id: String(m.id_str || ""),
          url: String(m.url || m.thumbnail_url || ""),
          width: numOr(size.width),
          height: numOr(size.height),
          altText: String(m.altText || ""),
        };
        if (item.type !== "photo") {
          item.thumbnail_url = String(m.thumbnail_url || "");
          item.duration = numOr(m.duration_millis) ? numOr(m.duration_millis) / 1000 : 0;
        }
        items.push(item);
      });
      return {
        type: "status",
        id: String(v.tweetID || ""),
        url: String(v.tweetURL || (v.user_screen_name ? `https://x.com/${v.user_screen_name}/status/${v.tweetID}` : "")),
        text: String(v.text || ""),
        author: {
          screen_name: v.user_screen_name || "",
          name: v.user_name || v.user_screen_name || "",
          avatar_url: v.user_profile_image_url || "",
        },
        created_at: String(v.date || ""),
        created_timestamp: numOr(v.date_epoch),
        likes: numOr(v.likes),
        reposts: numOr(v.retweets),
        replies: numOr(v.replies),
        quotes: numOr(v.quotes),
        views: v.views !== undefined && v.views !== null ? v.views : undefined,
        lang: String(v.lang || ""),
        media: items.length ? { all: items } : null,
        quote: v.qrt ? vxToRawStatus(v.qrt) : null,
      };
    }

    async function fetchXLookupTimeline(h, ro, limit) {
      const base = config.XLOOKUP_BASE_URL;
      if (!base) return null;
      const url = `${base}/${encodeHandle(h)}?format=json&limit=${Math.max(1, Math.min(50, Math.round(numOr(limit) || config.defaultLimit)))}`;
      const data = await requestJson(url, { signal: ro.signal, retries: 0, fast: !!ro.fast });
      const res = normalizeTimeline(data, "x-lookup", data && data.profile, h);
      res.posts = filterTimelineByAuthor(res.posts, h);
      if (!res.posts.length) return null;
      res.notice = "主时间线接口暂时繁忙，已自动切换到备用公开源（x-lookup）";
      return res;
    }

    async function fetchXLookupStatus(sid, ro) {
      const base = config.XLOOKUP_BASE_URL;
      if (!base) return null;
      const q = new URLSearchParams({
        url: `https://x.com/i/status/${sid}`,
        format: "json",
        full: "true",
        thread: "full",
        context: "full",
        replies: "top",
      }).toString();
      const data = await requestJson(`${base}/api/convert?${q}`, { signal: ro.signal, retries: 0, fast: !!ro.fast });
      const rawList = Array.isArray(data && data.posts) ? data.posts : [];
      const posts = rawList.map((x) => normalizeStatus(x)).filter(Boolean);
      if (!posts.length) return null;
      const focal = posts.find((p) => p.id === sid) || posts[0];
      if (!focal) return null;
      const replies = posts.filter((p) => p !== focal && p.id !== focal.id);
      return { id: focal.id || sid, status: focal, thread: [], replies: replies, cursor: "", source: "x-lookup" };
    }

    async function fetchVxStatus(sid, ro) {
      const base = config.VX_BASE_URL;
      if (!base) return null;
      const data = await requestJson(`${base}/i/status/${encodeURIComponent(sid)}`, { signal: ro.signal, retries: 0, fast: !!ro.fast });
      const status = normalizeStatus(vxToRawStatus(data));
      if (!status) return null;
      if (!status.id) status.id = String(sid);
      return { id: status.id, status: status, thread: [], replies: [], cursor: "", source: "vxtwitter" };
    }

    function normalizeXmdPostData(data, id) {
      const posts = Array.isArray(data.posts) ? data.posts : [];
      const status = normalizeStatus(posts[0] || null);
      if (!status) return null;
      if (!status.id) status.id = String(id || "");
      return {
        id: status.id,
        status,
        thread: [],
        replies: [],
        cursor: "",
        source: String((data && data.source) || "x-md"),
      };
    }

    async function fetchStatus(id, reqOpts) {
      const sid = String(id || "").trim();
      if (!/^\d{1,20}$/.test(sid)) throw new TwitterError("推文链接里的 ID 不正确", { code: "BAD_INPUT" });
      const ro = reqOpts || {};
      const key = "status:" + sid;
      const cached = cache.get(key);
      if (cached) {
        debugStats.cacheHits += 1;
        return cached;
      }
      if (config.persistentCache && !ro.fresh) {
        const saved = await persistentGet(key);
        if (saved && saved.status) {
          debugStats.cacheHits += 1;
          return saved;
        }
      }
      const errors = [];
      const remember = (conv) => {
        cache.set(key, conv, config.cache.statusTtlMs);
        persistentSet(key, conv);
        return conv;
      };
      // 1) fxtwitter v2 conversation：一次拿到焦点帖 + 线程 + 回复
      try {
        const data = await tryBases((base) => `${base}/2/conversation/${sid}?ranking_mode=likes`, { signal: ro.signal, fast: !!ro.fast });
        const conv = normalizeConversation(data, sid);
        if (conv && conv.status) {
          conv.source = "fxtwitter";
          return remember(conv);
        }
        throw new TwitterError(ERROR_TEXT.BAD_RESPONSE, { code: "BAD_RESPONSE" });
      } catch (err) {
        errors.push(err);
        if (err.code === "ABORTED") throw err;
      }
      // 2) fxtwitter v2 status（部分帖子 conversation 不可用）
      try {
        const data = await tryBases((base) => `${base}/2/status/${sid}`, { signal: ro.signal, retries: Math.min(1, config.rateLimit.maxRetries), fast: !!ro.fast });
        const conv = normalizeConversation(data, sid);
        if (conv && conv.status) {
          conv.source = "fxtwitter";
          return remember(conv);
        }
      } catch (err) {
        errors.push(err);
        if (err.code === "ABORTED") throw err;
      }
      // 3) 备用公开源：固定顺序 3 x-md → 4 x-lookup → 5 vxtwitter，三个一起发起
      const backupDefs = [];
      if (config.XMD_BASE_URL) {
        backupDefs.push({
          source: "x-md",
          run: () => {
            const url = `${config.XMD_BASE_URL}/api/v1/posts?` + new URLSearchParams({
              url: `https://x.com/i/status/${sid}`,
              format: "json",
              full: "true",
            }).toString();
            return requestJson(url, { signal: ro.signal, retries: 0, fast: !!ro.fast }).then((data) => normalizeXmdPostData(data, sid));
          },
        });
      }
      backupDefs.push({ source: "x-lookup", run: () => fetchXLookupStatus(sid, ro) });
      backupDefs.push({ source: "vxtwitter", run: () => fetchVxStatus(sid, ro) });
      try {
        const backup = await raceOrdered(backupDefs);
        if (backup && backup.value && backup.value.status) {
          return remember(backup.value);
        }
      } catch (err) {
        errors.push(err);
        if (err.code === "ABORTED") throw err;
      }
      // 404 优先返回 not found
      const notFound = errors.find((e) => e && (e.status === 404 || e.code === "NOT_FOUND"));
      throw notFound || errors[errors.length - 1] || new TwitterError(ERROR_TEXT.UPSTREAM, { code: "UPSTREAM" });
    }

    function filterTimelineByAuthor(posts, handle) {
      const h = normalizeHandle(handle).toLowerCase();
      if (!h) return posts || [];
      return (posts || []).filter((p) => p && p.author && normalizeHandle(p.author.handle).toLowerCase() === h);
    }

    // 固定顺序多源竞速：按数组顺序 1→N 依次发起（不随机打乱），谁先返回有效结果用谁
    function raceOrdered(defs) {
      return new Promise((resolve, reject) => {
        let pending = defs.length;
        let lastErr = null;
        if (!pending) {
          reject(new TwitterError(ERROR_TEXT.UPSTREAM, { code: "UPSTREAM" }));
          return;
        }
        defs.forEach((def) => {
          let p;
          try {
            p = Promise.resolve(def.run());
          } catch (e) {
            p = Promise.reject(e);
          }
          p.then(
            (value) => {
              if (value) {
                resolve({ source: def.source, value: value });
                return;
              }
              pending -= 1;
              if (pending <= 0) reject(lastErr || new TwitterError(ERROR_TEXT.UPSTREAM, { code: "UPSTREAM" }));
            },
            (err) => {
              lastErr = err || lastErr;
              if (err && err.code === "ABORTED") {
                reject(err);
                return;
              }
              pending -= 1;
              if (pending <= 0) reject(lastErr || new TwitterError(ERROR_TEXT.UPSTREAM, { code: "UPSTREAM" }));
            }
          );
        });
      });
    }

    function firstValid(promises) {
      return new Promise((resolve, reject) => {
        let pending = promises.length;
        let lastErr = null;
        if (!pending) {
          reject(new TwitterError(ERROR_TEXT.UPSTREAM, { code: "UPSTREAM" }));
          return;
        }
        promises.forEach((p) => {
          Promise.resolve(p).then(
            (val) => {
              if (val && val.posts && val.posts.length) {
                resolve(val);
                return;
              }
              pending -= 1;
              if (pending <= 0) reject(lastErr || new TwitterError(ERROR_TEXT.NOT_FOUND, { code: "NOT_FOUND", status: 404 }));
            },
            (err) => {
              lastErr = err;
              pending -= 1;
              if (pending <= 0) reject(err || lastErr || new TwitterError(ERROR_TEXT.UPSTREAM, { code: "UPSTREAM" }));
            }
          );
        });
      });
    }

    function isNotFoundError(err) {
      return !!err && (err.status === 404 || err.code === "NOT_FOUND");
    }

    async function fetchProfileTimelineFallback(h, ro) {
      const xmd = config.XMD_BASE_URL;
      if (xmd) {
        try {
          const url = `${xmd}/api/v1/profiles/${encodeHandle(h)}?format=json&limit=${config.defaultLimit}`;
          const data = await requestJson(url, { signal: ro.signal, retries: 0 });
          const res = normalizeTimeline(data, "x-md", data.profile, h);
          if (res.posts.length) {
            res.notice = "主时间线接口暂时繁忙，已自动切换到备用公开源";
            return res;
          }
        } catch (err) {
          if (err.code === "ABORTED" || isNotFoundError(err)) throw err;
        }
      }
      return null;
    }

    async function fetchMediaPage(h, limit, cursor, ro) {
      const q = `count=${limit}${cursor ? `&cursor=${encodeURIComponent(cursor)}` : ""}`;
      return readWithFlakyRetry((base) => `${base}/2/profile/${encodeHandle(h)}/media?${q}`, {
        signal: ro.signal,
        retries: ro.retries !== undefined ? ro.retries : config.rateLimit.maxRetries,
      }, { retry404: true });
    }

    async function fetchMediaFallback(h, ro, cursorRaw) {
      const r = ro || {};
      const cursor = cursorRaw ? String(cursorRaw) : "";
      const limit = Math.max(1, Math.min(50, Math.round(numOr(r.limit) || config.defaultLimit)));
      let combined = [];
      let nextCursor = "";
      let partialNotice = "";
      try {
        const data = await fetchMediaPage(h, limit, cursor, r);
        const res = normalizeTimeline(data, "fxtwitter-media", null, h);
        combined = combined.concat(filterTimelineByAuthor(res.posts, h));
        nextCursor = res.nextCursor;
        if (combined.length) {
          partialNotice = cursor
            ? "备用公开媒体时间线（继续加载）"
            : "时间线接口当前不稳定，已自动改为显示该账号的公开媒体帖（图片/视频帖子）";
        }
      } catch (err) {
        if (err && err.code === "ABORTED") throw err;
        if (cursor) return null;
      }
      if (cursor) {
        if (!combined.length) return null;
        return {
          handle: normalizeHandle(h),
          profile: combined[0].author || null,
          posts: combined,
          nextCursor: nextCursor,
          source: "fxtwitter-media",
          partial: true,
          notice: partialNotice,
        };
      }
      if (!combined.length) {
        try {
          const data = await readWithFlakyRetry((base) => `${base}/2/profile/${encodeHandle(h)}/articles`, {
            signal: r.signal,
            retries: r.retries !== undefined ? r.retries : config.rateLimit.maxRetries,
          }, { retry404: true });
          const res = normalizeTimeline(data, "fxtwitter-articles", null, h);
          res.posts = filterTimelineByAuthor(res.posts, h);
          combined = combined.concat(res.posts);
          nextCursor = res.nextCursor || "";
          if (!partialNotice && res.posts.length) partialNotice = "时间线接口当前只返回了该账号的文章列表（备用公开内容）";
        } catch (err) {
          if (err && err.code === "ABORTED") throw err;
        }
      }
      if (!combined.length) return null;
      combined.sort((a, b) => (b.timestamp || 0) - (a.timestamp || 0));
      return {
        handle: normalizeHandle(h),
        profile: combined[0].author || null,
        posts: combined,
        nextCursor: nextCursor,
        source: "fxtwitter-media",
        partial: true,
        notice: partialNotice || "时间线接口暂时不稳定，当前显示备用公开内容",
      };
    }

    async function fetchTimeline(handle, reqOpts) {
      const h = normalizeHandle(handle);
      if (!h) throw new TwitterError("请输入作者 @ID", { code: "BAD_INPUT" });
      const ro = reqOpts || {};
      const cursor = ro.cursor ? String(ro.cursor) : "";
      const limit = Math.max(1, Math.min(50, Math.round(numOr(ro.limit) || config.defaultLimit)));
      const cacheKey = "timeline:" + h.toLowerCase() + (cursor ? ":more" : "");
      if (!cursor && !ro.fresh) {
        const cached = cache.get(cacheKey);
        if (cached) {
          debugStats.cacheHits += 1;
          return cached;
        }
        const saved = await persistentGet(cacheKey);
        if (saved && saved.posts && saved.posts.length) {
          debugStats.cacheHits += 1;
          return saved;
        }
      }
      const staleTimeline = !cursor ? cache.getStale(cacheKey) : null;
      const rememberTimeline = (res) => {
        if (!cursor && res) {
          cache.set(cacheKey, res, config.cache.timelineTtlMs);
          persistentSet(cacheKey, res);
        }
        return res;
      };
      const errors = [];
      let fxRes = null;
      let fxErr = null;
      const fxPromise = tryBases((base) => {
        const q = `count=${limit}${cursor ? `&cursor=${encodeURIComponent(cursor)}` : ""}`;
        return `${base}/2/profile/${encodeHandle(h)}/statuses?${q}`;
      }, { signal: ro.signal, retries: 0 }).then(
        (data) => {
          const res = normalizeTimeline(data, "fxtwitter", null, h);
          const total = data && Array.isArray(data.results) ? data.results.length : res.posts.length;
          const own = filterTimelineByAuthor(res.posts, h);
          res.filtered = own.length !== total;
          res.posts = own;
          fxRes = res;
          return res;
        },
        (err) => {
          if (err && err.code === "ABORTED") throw err;
          fxErr = err;
          errors.push(err);
          return null;
        }
      );

      // 加载更多：主接口当前页失败或为空时，用同一 cursor 继续读媒体时间线备用页
      if (cursor) {
        const res = await fxPromise;
        if (res && res.posts && res.posts.length) return res;
        const mediaMore = await fetchMediaFallback(h, ro, cursor).catch((err) => {
          if (err && err.code === "ABORTED") throw err;
          return null;
        });
        if (mediaMore && mediaMore.posts && mediaMore.posts.length) return mediaMore;
        return Object.assign({ handle: h, profile: null, posts: [], nextCursor: "", source: "fxtwitter" }, res || {});
      }

      // 备用公开源与主接口并行；不重试，失败马上让位给其他公开源
      let xmdNotFound = false;
      let xmdSettled = false;
      let xmdValue = null;
      const xmdPromise = config.XMD_BASE_URL
        ? fetchProfileTimelineFallback(h, ro).then(
            (val) => {
              xmdSettled = true;
              xmdValue = val;
              return val;
            },
            (err) => {
              xmdSettled = true;
              if (err && err.code === "ABORTED") throw err;
              if (isNotFoundError(err)) xmdNotFound = true;
              errors.push(err);
              return null;
            }
          )
        : null;

      let xlNotFound = false;
      let xlSettled = false;
      let xlValue = null;
      const xlPromise = config.XLOOKUP_BASE_URL
        ? fetchXLookupTimeline(h, ro, limit).then(
            (val) => {
              xlSettled = true;
              xlValue = val;
              return val;
            },
            (err) => {
              xlSettled = true;
              if (err && err.code === "ABORTED") throw err;
              if (isNotFoundError(err)) xlNotFound = true;
              errors.push(err);
              return null;
            }
          )
        : null;

      const never = new Promise(() => {});
      const branches = [];
      // 主接口过滤后仍有 3 条以上本人帖子：可作为完整时间线直接使用
      branches.push(fxPromise.then((res) => (res && res.posts.length >= 3 ? { kind: "fx", value: res } : never)));
      // 备用源一旦返回完整时间线，不等主接口重试，直接采用
      if (xmdPromise) {
        branches.push(xmdPromise.then((val) => (val && val.posts && val.posts.length ? { kind: "xmd", value: val } : never)));
      }
      if (xlPromise) {
        branches.push(xlPromise.then((val) => (val && val.posts && val.posts.length ? { kind: "xl", value: val } : never)));
      }
      // 主接口结束但结果不够/失败，进入兜底竞速
      branches.push(fxPromise.then((res) => ({ kind: "weak", value: res })));

      const first = await Promise.race(branches);
      if (first.kind === "xmd" || first.kind === "xl") {
        return rememberTimeline(first.value);
      }
      if (first.kind === "fx") {
        const res = first.value;
        if (res.filtered) {
          res.partial = true;
          res.notice = "主接口返回了混合推荐内容，已过滤为只显示该账号本人的公开帖子";
        }
        delete res.filtered;
        return rememberTimeline(res);
      }

      const fxValue = first.value;
      const hasFxPosts = !!(fxValue && fxValue.posts && fxValue.posts.length);

      // 确认账号是否存在：只有资料接口明确返回 404 才认定“账号不存在”。
      // fxtwitter 边缘节点偶发对正常账号误返回 404/500，所以资料请求也做有限重试；超时不再误判为不存在。
      const confirmProfile = async () => {
        const TIMEOUT = {};
        let timer = 0;
        let prof = null;
        let profErr = null;
        try {
          const result = await Promise.race([
            fetchProfile(h, {
              signal: ro.signal,
              retries: Math.max(1, Math.min(config.rateLimit.maxRetries, 2)),
            }).catch((err) => {
              if (err && err.code === "ABORTED") throw err;
              profErr = err;
              return null;
            }),
            new Promise((resolve) => {
              timer = setTimeout(() => resolve(TIMEOUT), 3500);
            }),
          ]);
          clearTimeout(timer);
          if (result && result !== TIMEOUT) prof = result;
        } catch (err) {
          clearTimeout(timer);
          if (err && err.code === "ABORTED") throw err;
          profErr = err;
        }
        return { prof, profErr };
      };

      const settleMissingAccount = async (tryMedia) => {
        if (staleTimeline && staleTimeline.posts && staleTimeline.posts.length) {
          return Object.assign({}, staleTimeline, {
            handle: staleTimeline.handle || h,
            partial: true,
            stale: true,
            notice: "公开时间线接口暂时不稳定，当前显示的是上次缓存的内容（可能不是最新），稍后刷新即可更新",
          });
        }
        const checked = await confirmProfile();
        const prof = checked.prof;
        const profErr = checked.profErr;
        if (profErr && isNotFoundError(profErr)) throw profErr;
        if (!prof) throw new TwitterError(ERROR_TEXT.UPSTREAM, { code: "UPSTREAM", status: 503 });
        if (tryMedia) {
          const mediaRes = await fetchMediaFallback(h, ro).catch((err) => {
            if (err && err.code === "ABORTED") throw err;
            return null;
          });
          if (mediaRes && mediaRes.posts && mediaRes.posts.length) {
            return rememberTimeline(mediaRes);
          }
        }
        // 账号资料确认存在，只是公开时间线/媒体接口暂时没给数据：报“上游暂时不可用”，不要误报“账号不存在”
        throw new TwitterError(ERROR_TEXT.UPSTREAM, { code: "UPSTREAM", status: 503 });
      };

      // 主接口明确 404 时先等备用源确认账号是否存在，避免又去请求媒体/文章拖慢 10 多秒
      if (!hasFxPosts && fxErr && isNotFoundError(fxErr) && !xmdSettled && xmdPromise) {
        try {
          await xmdPromise;
        } catch (err) {
          if (err && err.code === "ABORTED") throw err;
        }
      }
      if (xmdSettled && (!xlPromise || xlSettled)) {
        // 固定顺序优先：x-md（2）在 x-lookup（3）前面
        if (xmdValue && xmdValue.posts && xmdValue.posts.length) return rememberTimeline(xmdValue);
        if (xlValue && xlValue.posts && xlValue.posts.length) return rememberTimeline(xlValue);
        if (!hasFxPosts && xmdNotFound && (!xlPromise || xlNotFound)) {
          return await settleMissingAccount(true);
        }
      }

      // 主接口失败或过滤后帖子太少：同时竞速 x-md 完整时间线 与 fxtwitter 媒体/文章兜底
      const mediaPromise = fetchMediaFallback(h, ro).catch((err) => {
        if (err && err.code === "ABORTED") throw err;
        errors.push(err);
        return null;
      });
      const racers = [];
      if (xmdPromise) racers.push(xmdPromise);
      if (xlPromise) racers.push(xlPromise);
      racers.push(mediaPromise);
      let winner = null;
      try {
        winner = await firstValid(racers);
      } catch (err) {
        if (err && err.code === "ABORTED") throw err;
      }
      if (winner) {
        return rememberTimeline(winner);
      }
      if (hasFxPosts) {
        fxValue.partial = true;
        fxValue.notice = fxValue.filtered
          ? "主接口返回了混合推荐内容，已过滤为只显示该账号本人的公开帖子"
          : "当前公开时间线接口只返回了部分帖子，已尽量展示";
        delete fxValue.filtered;
        return rememberTimeline(fxValue);
      }
      // 所有源都没拿到帖子时，用资料接口做最终确认：资料 404 才报账号不存在，否则报上游暂时不可用
      return await settleMissingAccount(false);
    }

    async function fetchMoreReplies(id, cursor, reqOpts) {
      const sid = String(id || "").trim();
      if (!/^\d{1,20}$/.test(sid) || !cursor) return { replies: [], cursor: "" };
      const ro = reqOpts || {};
      const data = await tryBases((base) => `${base}/2/conversation/${sid}?ranking_mode=likes&cursor=${encodeURIComponent(cursor)}`, {
        signal: ro.signal,
      });
      const repliesRaw = Array.isArray(data.replies) ? data.replies : [];
      return {
        replies: repliesRaw.map((x) => normalizeStatus(x)).filter(Boolean),
        cursor: data.cursor && data.cursor.bottom ? String(data.cursor.bottom) : "",
      };
    }

    // 独立封装的搜索能力：上游 /2/search 目前 503；未来可用时把 enableKeywordSearch 设为 true 即可
    async function search(query, reqOpts) {
      const q = String(query || "").trim();
      if (!q) return { query: "", posts: [], nextCursor: "", source: "fxtwitter", disabled: false };
      if (!config.enableKeywordSearch) {
        throw new TwitterError(ERROR_TEXT.SEARCH_DISABLED, {
          code: "SEARCH_DISABLED",
          status: 503,
          retryable: false,
          detail: "fxtwitter 公开搜索端点 /2/search 目前禁用（返回 503）",
        });
      }
      const ro = reqOpts || {};
      const key = "search:" + q.toLowerCase();
      const cached = cache.get(key);
      if (cached) {
        debugStats.cacheHits += 1;
        return cached;
      }
      const data = await tryBases((base) => `${base}/2/search?q=${encodeURIComponent(q)}&feed=latest&count=${config.defaultLimit}`, {
        signal: ro.signal,
      });
      const res = normalizeTimeline(data, "fxtwitter-search", null, "");
      res.query = q;
      res.disabled = false;
      cache.set(key, res, config.cache.timelineTtlMs);
      return res;
    }

    return {
      VERSION,
      getConfig,
      setConfig,
      resetConfig,
      clearCache: () => cache.clear(),
      clearPersistentCache,
      rememberStatus: (conv) => {
        if (!conv || !conv.status || !conv.status.id) return;
        const k = "status:" + conv.status.id;
        cache.set(k, conv, config.cache.statusTtlMs);
        persistentSet(k, conv);
      },
      persistentCacheAvailable: () => !!persistentStore,
      isPersistentCacheOn: () => !!config.persistentCache,
      fetchProfile,
      fetchStatus,
      fetchTimeline,
      fetchMoreReplies,
      search,
      parseInput,
      friendlyError,
      _debug: debugStats,
      _cache: cache,
      _limiter: limiter,
      _profileLimiter: profileLimiter,
    };
  }

  return {
    VERSION,
    DEFAULT_CONFIG,
    ERROR_TEXT,
    normalizeConfig,
    parseInput,
    cleanInput,
    normalizeHandle,
    normalizeUser,
    normalizeStatus,
    normalizeMedia,
    normalizeConversation,
    normalizeTimeline,
    pickBestVideoUrl,
    TTLCache,
    Limiter,
    TwitterError,
    friendlyError,
    createAPI,
  };
});
