/*
 * 巳泷资源库 · 推特只读查看器 — 渲染层 + 界面交互层
 * 依赖：全局 SL（资源库核心）、SLTwitterCore（js/twitter-core.js）
 * 结构：UI state -> view renderers (profile / timeline / detail / states) -> actions (search/download/settings)
 * 所有颜色来自主题 CSS 变量（见 js/twitter-viewer.css），不写死颜色。
 */
(function () {
  "use strict";
  const SL = window.SL;
  const Core = window.SLTwitterCore;
  if (!SL || !Core) return;

  const STORE_KEY = "twitter:config";
  const h = SL.h;
  const cfgWindow = typeof window.SL_TWITTER_CONFIG === "object" && window.SL_TWITTER_CONFIG ? window.SL_TWITTER_CONFIG : {};

  function readStored() {
    const v = SL.store && SL.store.get ? SL.store.get(STORE_KEY, {}) : {};
    return v && typeof v === "object" && !Array.isArray(v) ? v : {};
  }
  function buildConfigInput() {
    const stored = readStored();
    // 旧默认 ID 拼写修正：之前误存了 SI_LONG_NNO9 的配置自动跟随新默认 SI_LONG_NN09
    if (stored && stored.defaultHandle === "SI_LONG_NNO9") delete stored.defaultHandle;
    return Object.assign({}, cfgWindow, stored);
  }

  const api = Core.createAPI({ config: buildConfigInput() });
  api.parseInput = Core.parseInput;
  api.friendlyError = Core.friendlyError;
  api.saveUserConfig = function (patch) {
    const stored = readStored();
    Object.assign(stored, patch || {});
    if (SL.store) SL.store.set(STORE_KEY, stored);
    api.setConfig(Object.assign({}, cfgWindow, stored));
    api.clearCache();
    return api.getConfig();
  };
  api.resetUserConfig = function () {
    if (SL.store && SL.store.remove) SL.store.remove(STORE_KEY);
    api.resetConfig(Object.assign({}, cfgWindow));
    api.clearCache();
    return api.getConfig();
  };
  SL.twitter = api;

  /* ---------------------------------------------------------------------
   * 小型工具
   * ------------------------------------------------------------------- */
  let hostEl = null;
  let mounted = false;
  let opts = {};
  let els = null;
  let seq = 0;
  let abortCtrl = null;
  let current = { raw: "", parsed: null, mode: "idle", source: "" };
  let timelineState = null;
  let detailState = null;
  let lightbox = null;
  const followingState = { open: false, sort: "default", query: "", profiles: {}, pending: {} };

  function extUrl(url) {
    const u = String(url || "");
    if (!u) return "";
    return SL.safeUrl ? SL.safeUrl(u) : /^https?:\/\//i.test(u) ? u : "";
  }
  function extProps(url) {
    const u = extUrl(url);
    return u ? { href: u, target: "_blank", rel: "noopener noreferrer" } : { href: "#", onclick: (e) => e.preventDefault() };
  }
  function imageProxyUrl(url) {
    const raw = String(url || "");
    if (!raw) return "";
    const proxy = (api.getConfig().imageProxy || "").trim();
    if (!proxy) return raw;
    return proxy.indexOf("{url}") >= 0 ? proxy.replace("{url}", encodeURIComponent(raw)) : proxy + encodeURIComponent(raw);
  }
  function makeImg(rawUrl, alt, opts2) {
    const o = opts2 || {};
    const original = extUrl(rawUrl);
    if (!original) return null;
    const display = o.noProxy ? original : imageProxyUrl(original) || original;
    const img = h("img", {
      src: display,
      alt: alt || "",
      loading: o.eager ? "eager" : "lazy",
      decoding: "async",
      referrerpolicy: "no-referrer",
    });
    let triedOriginal = display === original;
    img.addEventListener("error", () => {
      if (triedOriginal) {
        img.style.visibility = "hidden";
        return;
      }
      triedOriginal = true;
      img.src = original;
    });
    return img;
  }
  function safeText(v) {
    return v == null ? "" : String(v);
  }
  function formatCount(n) {
    const v = Number(n) || 0;
    if (v >= 100000000) return (v / 100000000).toFixed(1).replace(/\.0$/, "") + "亿";
    if (v >= 10000) return (v / 10000).toFixed(1).replace(/\.0$/, "") + "万";
    if (v >= 1000) return (v / 1000).toFixed(1).replace(/\.0$/, "") + "k";
    return String(v);
  }
  function formatTime(ts, createdAt) {
    const d = ts ? new Date(ts) : createdAt ? new Date(createdAt) : null;
    if (!d || isNaN(d.getTime())) return createdAt || "";
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, "0");
    const day = String(d.getDate()).padStart(2, "0");
    const hh = String(d.getHours()).padStart(2, "0");
    const mm = String(d.getMinutes()).padStart(2, "0");
    const diff = Date.now() - d.getTime();
    let rel = "";
    if (diff > 0) {
      if (diff < 86400000) rel = Math.max(1, Math.floor(diff / 3600000)) + " 小时前";
      else if (diff < 86400000 * 30) rel = Math.floor(diff / 86400000) + " 天前";
    }
    return `${y}-${m}-${day} ${hh}:${mm}${rel ? " · " + rel : ""}`;
  }
  function formatJoined(str) {
    if (!str) return "";
    const d = new Date(str);
    if (isNaN(d.getTime())) return str;
    return `${d.getFullYear()} 年 ${d.getMonth() + 1} 月加入`;
  }
  function initials(name, handle) {
    const s = String(name || handle || "?").trim();
    return (s[0] || "?").toUpperCase();
  }
  function richText(text) {
    const frag = document.createDocumentFragment();
    const raw = safeText(text);
    const re = /(https?:\/\/[^\s<>"'）)】]+|[@#][A-Za-z0-9_\u00C0-\uFFFF]+)/g;
    let last = 0;
    let m;
    while ((m = re.exec(raw))) {
      if (m.index > last) frag.appendChild(document.createTextNode(raw.slice(last, m.index)));
      const token = m[0];
      if (/^https?:/i.test(token)) {
        const a = h("a", Object.assign({}, extProps(token)), token.length > 48 ? token.slice(0, 45) + "…" : token);
        a.addEventListener("click", (e) => e.stopPropagation());
        frag.appendChild(a);
      } else if (token[0] === "@") {
        const handle = token.slice(1);
        const a = h("a", Object.assign({}, extProps(`https://x.com/${encodeURIComponent(handle)}`)), token);
        a.addEventListener("click", (e) => e.stopPropagation());
        frag.appendChild(a);
      } else {
        const tag = token.slice(1);
        const a = h("a", Object.assign({}, extProps(`https://x.com/hashtag/${encodeURIComponent(tag)}`)), token);
        a.addEventListener("click", (e) => e.stopPropagation());
        frag.appendChild(a);
      }
      last = m.index + token.length;
    }
    if (last < raw.length) frag.appendChild(document.createTextNode(raw.slice(last)));
    return frag;
  }
  function updateSourceBadge(source) {
    if (!els) return;
    const map = {
      fxtwitter: "fxtwitter",
      "x-md": "备用源 x-md",
      "fxtwitter-media": "备用源（媒体）",
      "fxtwitter-articles": "备用源（文章）",
      "fxtwitter-search": "fxtwitter",
      "x-lookup": "备用源 x-lookup",
      vxtwitter: "备用源 vxtwitter",
      "local-cache": "本地永久缓存",
    };
    const label = map[source] || source || "fxtwitter";
    els.sourceBadge.textContent = "数据源：" + label;
    if (source && source !== "fxtwitter") els.sourceBadge.classList.add("sl-tw__badge--warn");
    else els.sourceBadge.classList.remove("sl-tw__badge--warn");
  }
  function setBannerText(t) {
    if (els && els.viewInfo) els.viewInfo.textContent = t || "";
  }
  function clearBody() {
    if (!els) return;
    els.body.replaceChildren();
    setBannerText("");
  }
  function showToast(msg, type) {
    if (SL.toast) SL.toast(msg, { type: type || "info" });
  }
  function abortCurrent() {
    if (abortCtrl) {
      try { abortCtrl.abort(); } catch (_e) {}
    }
    abortCtrl = new AbortController();
    return abortCtrl.signal;
  }

  /* ---------------------------------------------------------------------
   * 渲染层：头像 / 作者 / 正文 / 媒体 / 卡片 / 资料 / 状态
   * ------------------------------------------------------------------- */
  function renderAvatar(author, size) {
    const a = author || {};
    const cls = "sl-tw__avatar" + (size ? " sl-tw__avatar--" + size : "");
    const box = h("div", { class: cls, "aria-hidden": "true" }, initials(a.name, a.handle));
    if (a.avatar) {
      const img = makeImg(a.avatar, "", { eager: !!size });
      if (img) {
        img.addEventListener("load", () => box.classList.add("has-img"));
        box.appendChild(img);
      }
    }
    return box;
  }
  function verifiedMark(author) {
    if (!author || !author.verified) return null;
    return h("span.sl-tw__verified", { title: "已认证账号", "aria-label": "已认证账号" }, SL.icon("check", "ico--sm"));
  }
  function renderTextBlock(text, limit) {
    const raw = safeText(text);
    if (!raw.trim()) return null;
    const wrap = h("div.sl-tw__textwrap");
    const body = h("div.sl-tw__text");
    body.appendChild(richText(raw));
    wrap.appendChild(body);
    const tooLong = raw.length > (limit || 420) || raw.split("\n").length > 8;
    if (!tooLong) return wrap;
    wrap.classList.add("is-collapsed");
    const btn = h("button.sl-tw__more", {
      type: "button",
      onclick: (e) => {
        e.stopPropagation();
        const collapsed = wrap.classList.toggle("is-collapsed");
        btn.textContent = collapsed ? "展开全文" : "收起";
      },
    }, "展开全文");
    wrap.appendChild(btn);
    return wrap;
  }

  function showDownloadMessage(msgBox, originalUrl, prefix) {
    if (!msgBox) return;
    const url = extUrl(originalUrl);
    msgBox.hidden = false;
    msgBox.replaceChildren(document.createTextNode(prefix || "无法直接下载，已提供原始链接："));
    if (url) {
      const a = h("a", Object.assign({}, extProps(url)), "打开原始链接");
      a.addEventListener("click", (e) => e.stopPropagation());
      msgBox.appendChild(a);
      const copyBtn = h("button", {
        type: "button",
        onclick: async (e) => {
          e.stopPropagation();
          if (SL.copyWithToast) await SL.copyWithToast(url, "原始链接");
          else showToast("已复制链接", "success");
        },
      }, "复制链接");
      msgBox.appendChild(copyBtn);
    }
  }

  function fetchBlobWithTimeout(url, ms) {
    return new Promise((resolve, reject) => {
      const ctrl = new AbortController();
      let timer = setTimeout(() => {
        try { ctrl.abort(); } catch (_e) {}
        reject(new Error("timeout"));
      }, ms || 60000);
      fetch(url, { mode: "cors", credentials: "omit", signal: ctrl.signal, cache: "force-cache" })
        .then((res) => {
          if (!res.ok) throw new Error("HTTP " + res.status);
          return res.blob();
        })
        .then((blob) => {
          clearTimeout(timer);
          timer = 0;
          resolve(blob);
        })
        .catch((err) => {
          if (timer) clearTimeout(timer);
          reject(err);
        });
    });
  }
  function probeImageUrl(url, timeoutMs) {
    return new Promise((resolve) => {
      const u = extUrl(url);
      if (!u) { resolve(false); return; }
      let done = false;
      const img = new Image();
      let timer = 0;
      const finish = (ok) => {
        if (done) return;
        done = true;
        try { clearTimeout(timer); } catch (_e) {}
        img.onload = null;
        img.onerror = null;
        resolve(ok);
      };
      timer = setTimeout(() => finish(false), Math.max(1500, timeoutMs || 6000));
      img.onload = () => finish(true);
      img.onerror = () => finish(false);
      try { img.referrerPolicy = "no-referrer"; } catch (_e) {}
      img.src = u;
    });
  }

  function triggerBlobDownload(blob, filename) {
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = filename;
    a.rel = "noopener";
    a.style.display = "none";
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => {
      try { URL.revokeObjectURL(url); } catch (_e) {}
    }, 10000);
  }
  function extFromUrl(url, fallback) {
    const m = String(url || "").match(/\.(jpe?g|png|webp|gif|mp4|webm)(?:$|[?#])/i);
    if (m) return m[1].toLowerCase().replace("jpeg", "jpg");
    return fallback || "jpg";
  }
  function sanitizeFileName(s) {
    return String(s || "twitter").replace(/[\\/:*?"<>|\s]+/g, "_").slice(0, 80);
  }
  function fmtBitrate(bitrate) {
    const n = Number(bitrate) || 0;
    if (!n) return "";
    if (n >= 1e6) return (n / 1e6).toFixed(2).replace(/0+$/, "").replace(/\.$/, "") + " Mbps";
    return Math.round(n / 1000) + " kbps";
  }

  function withTwimgName(url, name) {
    let u = String(url || "").replace(/([?&])name=[^&]*/g, "$1");
    u = u.replace(/[?&]+$/, "");
    u = u.replace(/[?&]{2,}/g, (m) => (m.charAt(0) === "?" ? "?" : "&"));
    return u + (u.indexOf("?") >= 0 ? "&" : "?") + "name=" + name;
  }

  /* 列出可下载的分辨率（从最高清到最低）；只有一档或没有多档时直接下载 */
  function buildDownloadOptions(item) {
    const options = [];
    const seen = Object.create(null);
    const add = (url, label, sub, tag, score) => {
      const u = extUrl(url);
      if (!u || seen[u]) return;
      if (/\.m3u8(?:$|[?#])/i.test(u)) return;
      seen[u] = true;
      options.push({ url: u, label: label, sub: sub || "", tag: tag || "", score: Number(score) || 0 });
    };
    if (!item || !item.url) return options;
    if (item.type === "video") {
      const formats = Array.isArray(item.formats) ? item.formats : [];
      const scored = [];
      formats.forEach((f, i) => {
        const u = String((f && f.url) || "");
        if (!/^https?:\/\//i.test(u) || /\.m3u8(?:$|[?#])/i.test(u)) return;
        const container = String(f.container || "").toLowerCase();
        const codec = String(f.codec || "").toLowerCase();
        const isMp4 = /mp4/i.test(container) || /\.mp4(?:$|[?#])/i.test(u);
        if (!isMp4) return;
        const width = Number(f.width) || 0;
        const height = Number(f.height) || 0;
        const bitrate = Number(f.bitrate) || 0;
        let score = height * 1000 + width / 100 + Math.min(bitrate, 5e7) / 1e6;
        if (/avc|h264/i.test(codec)) score += 5;
        if (/hevc|h265/i.test(codec)) score -= 2;
        scored.push({ url: u, width: width, height: height, bitrate: bitrate, codec: codec, score: score, order: i });
      });
      scored.sort((a, b) => b.score - a.score || a.order - b.order);
      scored.forEach((f, idx) => {
        const label = f.height ? f.height + "p" : (f.width ? f.width + " 宽" : "清晰度 " + (idx + 1));
        const parts = [];
        if (f.width && f.height) parts.push(f.width + "×" + f.height);
        const br = fmtBitrate(f.bitrate);
        if (br) parts.push(br);
        if (/avc|h264/i.test(f.codec)) parts.push("H.264");
        else if (/hevc|h265/i.test(f.codec)) parts.push("H.265");
        else parts.push("MP4");
        const tag = f.height ? f.height + "p" : (f.bitrate ? Math.round(f.bitrate / 1000) + "kbps" : "v" + (idx + 1));
        add(f.url, label, parts.join(" · "), tag, f.score);
      });
      if (!options.length) add(item.url, "原画（最高清）", "MP4", "orig", 1);
      return options;
    }
    // 图片：pbs.twimg.com 的图片支持 name= 参数，orig 为最高清原图
    const rawUrl = String(item.url || "");
    const isTwimg = /^https?:\/\/pbs\.twimg\.com\/media\//i.test(rawUrl);
    const looksImage = /\.(?:jpe?g|png|webp|gif)(?:$|[?#])/i.test(rawUrl) || /[?&]format=(?:jpe?g|png|webp|gif)(?:&|$)/i.test(rawUrl);
    if (isTwimg && looksImage) {
      const tiers = [
        { name: "orig", label: "原图", sub: "最高清 · 原始上传文件" },
        { name: "4096x4096", label: "4096 版", sub: "4096 × 4096 以内" },
        { name: "large", label: "大图", sub: "约 2048 像素宽" },
        { name: "medium", label: "中图", sub: "约 1200 像素宽" },
      ];
      tiers.forEach((t, i) => add(withTwimgName(rawUrl, t.name), t.label, t.sub, t.name, tiers.length - i));
    }
    if (!options.length) add(rawUrl, "原图（最高清）", "", "orig", 1);
    return options;
  }

  function closeDownloadPicker() {
    const nodes = document.querySelectorAll(".sl-tw-dlpick");
    for (let i = 0; i < nodes.length; i += 1) {
      if (nodes[i].parentNode) nodes[i].parentNode.removeChild(nodes[i]);
    }
  }

  function openDownloadPicker(options, onPick) {
    closeDownloadPicker();
    const overlay = h("div.sl-tw-dlpick", { role: "dialog", "aria-modal": "true", "aria-label": "选择下载分辨率" });
    const onKey = (e) => {
      if (e.key === "Escape") close();
    };
    const close = () => {
      document.removeEventListener("keydown", onKey, true);
      if (overlay.parentNode) overlay.parentNode.removeChild(overlay);
    };
    overlay.addEventListener("click", (e) => {
      e.stopPropagation();
      if (e.target === overlay) close();
    });
    const list = h("div.sl-tw-dlpick__list");
    options.forEach((opt, idx) => {
      list.appendChild(h("button", {
        class: "sl-tw-dlpick__opt" + (idx === 0 ? " is-best" : ""),
        type: "button",
        onclick: (e) => {
          e.stopPropagation();
          close();
          onPick(opt);
        },
      },
        h("span.sl-tw-dlpick__label", null, opt.label, idx === 0 ? h("span.sl-tw-dlpick__best", null, "最高清") : null),
        opt.sub ? h("span.sl-tw-dlpick__sub", null, opt.sub) : null
      ));
    });
    const panel = h("div.sl-tw-dlpick__panel", null,
      h("div.sl-tw-dlpick__head", null,
        h("b", null, "选择下载分辨率"),
        h("button.sl-tw-dlpick__close", { type: "button", "aria-label": "关闭", onclick: (e) => { e.stopPropagation(); close(); } }, SL.icon("close", "ico--sm"))
      ),
      h("p.sl-tw-dlpick__hint", null, "按清晰度从高到低排列，点一项开始下载。"),
      list
    );
    overlay.appendChild(panel);
    document.body.appendChild(overlay);
    document.addEventListener("keydown", onKey, true);
  }

  async function downloadMediaItem(item, status, index, btn, msgBox, chosen) {
    if (!item || !item.url) return;
    if (!chosen) {
      const choices = buildDownloadOptions(item);
      if (choices.length > 1) {
        openDownloadPicker(choices, (opt) => {
          downloadMediaItem(item, status, index, btn, msgBox, opt);
        });
        return;
      }
      chosen = choices.length ? choices[0] : { url: item.url, tag: "orig" };
    }
    let original = extUrl(chosen.url || item.url);
    if (!original) {
      showDownloadMessage(msgBox, item.url, "下载地址无效：");
      return;
    }
    const cfg = api.getConfig();
    const isVideo = item.type === "video";
    const handle = status && status.author && status.author.handle ? status.author.handle : "twitter";
    const id = status && status.id ? status.id : "status";
    let tag = chosen.tag || "";

    // 「原图」档先确认原图存在；不存在则自动回退到帖子原本的分辨率（item.url）
    if (!isVideo && tag === "orig") {
      let exists = await probeImageUrl(original, 6000);
      if (!exists) {
        const proxied = imageProxyUrl(original);
        if (proxied && proxied !== original) exists = await probeImageUrl(proxied, 6500);
      }
      if (!exists) {
        let fallback = extUrl(item.url);
        if (!fallback || fallback === original) {
          if (/[?&]name=orig(?:&|$)/i.test(original)) fallback = withTwimgName(original, "large");
        }
        if (fallback && fallback !== original) {
          original = fallback;
          tag = /[?&]name=large(?:&|$)/i.test(original) ? "large" : "";
          showToast("原图不可用，已回退为原始分辨率", "info");
        }
      }
    }

    const ext = isVideo ? "mp4" : extFromUrl(original, "jpg");
    const tagSuffix = tag ? "_" + tag : "";
    const filename = sanitizeFileName(`${handle}_${id}_${index + 1}${tagSuffix}`) + "." + ext;

    // App 内：优先交给原生多线程下载引擎；直接传 URL + 文件名，彻底绕开 blob → dataURL → Base64 的保存链路
    const nativeBridge = (typeof window !== "undefined" && window.SilongNative && typeof window.SilongNative.nativeDownloadStart === "function") ? window.SilongNative : null;
    if (nativeBridge) {
      try {
        const raw = nativeBridge.nativeDownloadStart(original, filename);
        const res = typeof raw === "string" ? JSON.parse(raw) : raw;
        if (res && res.ok !== false) {
          showToast(isVideo ? "视频已开始下载" : "图片已开始下载", "success");
          return;
        }
      } catch (_e) {}
      // 原生桥不可用时继续尝试浏览器 blob 下载
    }

    // 图片：优先走图片代理（pbs.twimg.com 通常不允许浏览器跨域 fetch，直连会失败；代理仍返回原图）
    const candidates = [];
    if (!isVideo) {
      const proxied = imageProxyUrl(original);
      if (proxied && proxied !== original) candidates.push(proxied);
    }
    candidates.push(original);
    if (!isVideo && chosen.tag === "orig") {
      const rawFallback = extUrl(item.url);
      if (rawFallback && rawFallback !== original) {
        const p = imageProxyUrl(rawFallback);
        if (p && p !== original && candidates.indexOf(p) < 0) candidates.push(p);
        if (candidates.indexOf(rawFallback) < 0) candidates.push(rawFallback);
      }
    }
    const perTryTimeout = Math.min(cfg.downloadTimeoutMs, isVideo ? 20000 : 12000);
    btn.disabled = true;
    btn.classList.add("is-busy");
    if (msgBox) msgBox.hidden = true;
    let ok = false;
    let lastErr = null;
    for (const url of candidates) {
      try {
        const blob = await fetchBlobWithTimeout(url, perTryTimeout);
        triggerBlobDownload(blob, filename);
        ok = true;
        break;
      } catch (err) {
        lastErr = err;
        // 尝试下一个候选地址（图片代理 → 原图）
      }
    }
    btn.disabled = false;
    btn.classList.remove("is-busy");
    if (ok) {
      showToast(isVideo ? "视频已开始下载" : "图片已开始下载", "success");
    } else {
      showDownloadMessage(
        msgBox,
        original,
        isVideo
          ? "视频直接下载被拦截或超时，可点原始链接保存（" + (/^HTTP \d+/.test((lastErr && lastErr.message) || "") ? "服务返回 " + String(lastErr.message).replace(/^HTTP\s*/i, "") : "网络受限或跨域限制") + "）："
          : "图片直接下载被拦截或超时，可点原始链接保存："
      );
      showToast("直接下载失败，已给出原始链接", "error");
    }
  }

  /* ---------------------------------------------------------------------
   * 关注列表：读取 twitter-following.js，支持默认顺序 / 拼音升序 / 降序 / 快速搜索
   * ------------------------------------------------------------------- */
  let followingReorderTimer = 0;
  followingState.cardRefs = {};
  followingState.gen = 0;
  followingState.mode = "file";
  followingState.queue = [];
  followingState.active = 0;
  followingState.io = null;
  followingState.paused = false;
  followingState.favGen = 0;
  followingState.freshUntil = 0;
  const FOLLOWING_CONCURRENCY = 4;
  const MY_FOLLOW_KEY = "twitter.myFollowing.v1";
  const FAVORITES_KEY = "twitter.favorites.v1";
  const pinyinCollator = (() => {
    try { return new Intl.Collator("zh-CN-u-co-pinyin", { sensitivity: "base", numeric: true }); }
    catch (_e1) {
      try { return new Intl.Collator("zh-CN", { sensitivity: "base", numeric: true }); }
      catch (_e2) { return null; }
    }
  })();

  function storeGet(key, fallback) {
    try {
      if (SL.store && typeof SL.store.get === "function") {
        const v = SL.store.get(key, fallback);
        return v == null ? fallback : v;
      }
    } catch (_e) {}
    return fallback;
  }
  function storeSet(key, value) {
    try {
      if (SL.store && typeof SL.store.set === "function") {
        SL.store.set(key, value);
        return true;
      }
    } catch (_e) {}
    return false;
  }
  function cleanHandle(raw) {
    return String(raw == null ? "" : raw).trim().replace(/^@+/, "");
  }
  function validHandle(hd) {
    return /^[A-Za-z0-9_]{1,15}$/.test(hd);
  }

  function readFollowingConfig() {
    const raw = window.SL_TWITTER_FOLLOWING;
    const arr = Array.isArray(raw) ? raw : raw && Array.isArray(raw.authors) ? raw.authors : [];
    const seen = Object.create(null);
    const authors = [];
    arr.forEach((entry) => {
      const handleRaw = typeof entry === "string" ? entry : entry && (entry.handle || entry.id || entry.id_str || entry.screen_name);
      const handle = cleanHandle(handleRaw);
      if (!validHandle(handle)) return;
      const key = handle.toLowerCase();
      if (seen[key]) return;
      seen[key] = true;
      authors.push({
        handle: handle,
        name: entry && typeof entry === "object" ? String(entry.name || entry.display_name || "").trim() : "",
        note: entry && typeof entry === "object" ? String(entry.note || "").trim() : "",
      });
    });
    const title = raw && !Array.isArray(raw) && raw.title ? String(raw.title) : "巳泷的关注列表";
    return { title: title, authors: authors };
  }

  /* 11.3.21：补加载关注列表数据。如果 twitter-following.js 因旧缓存/被拦截没执行（window.SL_TWITTER_FOLLOWING 为空），
     自动带随机参数再拉一次，拿到后刷新「巳泷关注」计数和已打开的列表，避免显示 0 位作者。 */
  let followingReloadTried = false;
  function ensureFollowingScript(done) {
    if (readFollowingConfig().authors.length) { if (done) done(); return; }
    if (followingReloadTried) return;
    followingReloadTried = true;
    try {
      const s = document.createElement("script");
      s.src = "twitter-following.js?v=20270102i&_=" + Date.now();
      s.async = true;
      s.onload = () => { followingReloadTried = false; if (done) done(); };
      s.onerror = () => { followingReloadTried = false; };
      (document.head || document.documentElement).appendChild(s);
    } catch (_e) { followingReloadTried = false; }
  }

  /* ---- 本机「我的关注列表」：作者时间线页点关注后保存在这台设备 ---- */
  function readMyFollowing() {
    const arr = storeGet(MY_FOLLOW_KEY, []);
    const list = Array.isArray(arr) ? arr : [];
    const seen = Object.create(null);
    const out = [];
    list.forEach((x) => {
      const handle = cleanHandle(typeof x === "string" ? x : x && x.handle);
      if (!validHandle(handle)) return;
      const key = handle.toLowerCase();
      if (seen[key]) return;
      seen[key] = true;
      out.push({ handle: handle, addedAt: (x && x.addedAt) || 0 });
    });
    return out;
  }
  function saveMyFollowing(list) {
    storeSet(MY_FOLLOW_KEY, (list || []).map((x) => ({ handle: x.handle, addedAt: x.addedAt || Date.now() })));
  }
  function myFollowingEntries() {
    return readMyFollowing().map((x) => ({ handle: x.handle, name: "", note: "" }));
  }
  function isMyFollowing(handle) {
    const k = cleanHandle(handle).toLowerCase();
    if (!k) return false;
    return readMyFollowing().some((x) => x.handle.toLowerCase() === k);
  }
  function toggleMyFollowing(handle) {
    const hd = cleanHandle(handle);
    if (!validHandle(hd)) return false;
    const list = readMyFollowing();
    const idx = list.findIndex((x) => x.handle.toLowerCase() === hd.toLowerCase());
    let added;
    if (idx >= 0) {
      list.splice(idx, 1);
      added = false;
    } else {
      list.push({ handle: hd, addedAt: Date.now() });
      added = true;
    }
    saveMyFollowing(list);
    syncFollowingButtons();
    if (followingState.open && followingState.mode === "mine") renderFollowingGrid();
    return added;
  }

  /* ---- 本机「我的收藏」：帖子卡片点爱心后保存，下次打开按帖子 ID/链接自动读取 ---- */
  function statusSnapshot(status) {
    try {
      return JSON.parse(JSON.stringify({
        id: status.id,
        url: status.url,
        text: status.text,
        createdAt: status.createdAt,
        timestamp: status.timestamp,
        author: status.author ? { name: status.author.name, handle: status.author.handle, avatar: status.author.avatar, verified: status.author.verified } : null,
        likes: status.likes,
        reposts: status.reposts,
        replies: status.replies,
        views: status.views,
        media: status.media || null,
        quote: status.quote || null,
      }));
    } catch (_e) {
      return null;
    }
  }
  function readFavorites() {
    const arr = storeGet(FAVORITES_KEY, []);
    const list = Array.isArray(arr) ? arr : [];
    const seen = Object.create(null);
    const out = [];
    list.forEach((x) => {
      const id = String((x && (x.id || x)) || "").trim();
      if (!/^[0-9]{1,25}$/.test(id) || seen[id]) return;
      seen[id] = true;
      out.push({
        id: id,
        url: (x && x.url) || `https://x.com/i/status/${id}`,
        handle: (x && x.handle) || "",
        savedAt: (x && x.savedAt) || 0,
        snapshot: (x && x.snapshot) || null,
      });
    });
    return out;
  }
  function saveFavorites(list) {
    storeSet(FAVORITES_KEY, (list || []).map((x) => ({
      id: x.id,
      url: x.url || `https://x.com/i/status/${x.id}`,
      handle: x.handle || "",
      savedAt: x.savedAt || Date.now(),
      snapshot: x.snapshot || null,
    })));
  }
  function isFavorite(id) {
    const sid = String(id || "").trim();
    if (!sid) return false;
    return readFavorites().some((x) => x.id === sid);
  }
  function toggleFavorite(status) {
    const sid = String((status && status.id) || "").trim();
    if (!/^[0-9]{1,25}$/.test(sid)) return false;
    const list = readFavorites();
    const idx = list.findIndex((x) => x.id === sid);
    let added;
    if (idx >= 0) {
      list.splice(idx, 1);
      added = false;
    } else {
      list.unshift({
        id: sid,
        url: (status && status.url) || `https://x.com/i/status/${sid}`,
        handle: (status && status.author && status.author.handle) || "",
        savedAt: Date.now(),
        snapshot: statusSnapshot(status),
      });
      added = true;
    }
    saveFavorites(list);
    syncFollowingButtons();
    return added;
  }
  function removeFavorite(id) {
    const sid = String(id || "").trim();
    const list = readFavorites().filter((x) => x.id !== sid);
    saveFavorites(list);
    syncFollowingButtons();
    if (followingState.open && followingState.mode === "fav") renderFollowingGrid();
  }
  function visibleFavorites() {
    return readFavorites().filter((x) => !(x.handle && isBlocked(x.handle)));
  }

  /* ---- 本机黑名单：只在这台设备隐藏，被拉黑账号不参与加载/搜索；可一键复制 @ID 列表 ---- */
  const BLOCKED_KEY = "twitter.blocked.v1";
  function readBlocked() {
    const arr = storeGet(BLOCKED_KEY, []);
    const list = Array.isArray(arr) ? arr : [];
    const seen = Object.create(null);
    const out = [];
    list.forEach((x) => {
      const handle = cleanHandle(typeof x === "string" ? x : x && x.handle);
      if (!validHandle(handle)) return;
      const key = handle.toLowerCase();
      if (seen[key]) return;
      seen[key] = true;
      out.push({ handle: handle, blockedAt: (x && x.blockedAt) || 0 });
    });
    return out;
  }
  function saveBlocked(list) {
    storeSet(BLOCKED_KEY, (list || []).map((x) => ({ handle: x.handle, blockedAt: x.blockedAt || Date.now() })));
  }
  function isBlocked(handle) {
    const k = cleanHandle(handle).toLowerCase();
    if (!k) return false;
    return readBlocked().some((x) => x.handle.toLowerCase() === k);
  }
  function toggleBlocked(handle) {
    const hd = cleanHandle(handle);
    if (!validHandle(hd)) return false;
    const list = readBlocked();
    const idx = list.findIndex((x) => x.handle.toLowerCase() === hd.toLowerCase());
    let added;
    if (idx >= 0) {
      list.splice(idx, 1);
      added = false;
    } else {
      list.push({ handle: hd, blockedAt: Date.now() });
      added = true;
    }
    saveBlocked(list);
    refreshFollowingAfterBlockChange();
    return added;
  }
  function blockedCopyText() {
    return readBlocked().map((x) => "@" + x.handle).join("\n");
  }
  function followingTotalText() {
    const mode = followingState.mode;
    if (mode === "blocked") return readBlocked().length + " 个账号";
    if (mode === "fav") return visibleFavorites().length + " 条帖子";
    if (mode === "mine") return currentFollowingEntries().length + " 位作者";
    return currentFollowingEntries().length + " 位作者";
  }
  function updateFollowingTotal() {
    if (followingState.totalEl) followingState.totalEl.textContent = followingTotalText();
  }
  function refreshFollowingAfterBlockChange() {
    syncFollowingButtons();
    if (!followingState.open) return;
    const scrollTop = hostEl ? hostEl.scrollTop : 0;
    renderFollowingGrid();
    updateFollowingTotal();
    if (hostEl) hostEl.scrollTop = scrollTop;
  }

  function followingProfile(entry) {
    const key = entry.handle.toLowerCase();
    if (!followingState.profiles[key]) {
      followingState.profiles[key] = {
        handle: entry.handle,
        name: entry.name || entry.handle,
        avatar: "",
        _placeholder: true,
      };
    }
    return followingState.profiles[key];
  }

  function followingDisplayName(entry) {
    const prof = followingState.profiles[entry.handle.toLowerCase()];
    return (prof && prof.name) || entry.name || entry.handle;
  }

  function currentFollowingEntries() {
    if (followingState.mode === "mine") return myFollowingEntries().filter((e) => !isBlocked(e.handle));
    if (followingState.mode === "fav" || followingState.mode === "blocked") return [];
    return readFollowingConfig().authors.filter((e) => !isBlocked(e.handle));
  }

  function followingFilteredSorted(authors) {
    const q = followingState.query.trim().toLowerCase();
    let items = (authors || []).slice();
    if (q) {
      items = items.filter((entry) => {
        const text = [followingDisplayName(entry), entry.name, entry.handle, entry.note].join(" ").toLowerCase();
        return text.indexOf(q) >= 0;
      });
    }
    if (followingState.sort === "asc" || followingState.sort === "desc") {
      const dir = followingState.sort === "desc" ? -1 : 1;
      items.sort((a, b) => {
        const na = followingDisplayName(a);
        const nb = followingDisplayName(b);
        let c = pinyinCollator ? pinyinCollator.compare(na, nb) : na.localeCompare(nb);
        if (c === 0) c = a.handle.toLowerCase().localeCompare(b.handle.toLowerCase());
        return c * dir;
      });
    }
    return items;
  }

  /* ---- 按需加载：只读取进入视野的作者卡片，最多 4 个作者同时读取 ---- */
  function followingLoaded(key) {
    const prof = followingState.profiles[key];
    return !!(prof && !prof._placeholder);
  }

  function enqueueFollowingProfile(entry) {
    if (!followingState.open || followingState.paused || followingState.mode === "fav") return;
    const key = entry.handle.toLowerCase();
    if (followingLoaded(key) || followingState.pending[key]) return;
    if (followingState.queue.some((x) => x.handle.toLowerCase() === key)) return;
    followingState.queue.push(entry);
    pumpFollowingQueue();
  }

  function pumpFollowingQueue() {
    if (!followingState.open || followingState.paused) return;
    while (followingState.active < FOLLOWING_CONCURRENCY && followingState.queue.length) {
      const entry = followingState.queue.shift();
      const key = entry.handle.toLowerCase();
      if (followingLoaded(key) || followingState.pending[key]) continue;
      startFollowingProfile(entry);
    }
  }

  function startFollowingProfile(entry) {
    const key = entry.handle.toLowerCase();
    followingState.pending[key] = true;
    followingState.active += 1;
    const gen = followingState.gen;
    const fresh = !!(followingState.freshUntil && Date.now() < followingState.freshUntil);
    Promise.resolve()
      .then(() => api.fetchProfile(entry.handle, { fast: true, fresh: fresh }))
      .then((profile) => {
        if (gen !== followingState.gen) return;
        if (profile && profile.handle) {
          followingState.profiles[key] = Object.assign({}, profile, {
            handle: profile.handle || entry.handle,
            name: profile.name || entry.name || entry.handle,
          });
        } else if (!followingState.profiles[key]) {
          followingState.profiles[key] = { handle: entry.handle, name: entry.name || entry.handle, avatar: "", _placeholder: true };
        }
        if (followingState.open && followingState.mode !== "fav") {
          if (followingState.sort !== "default") {
            clearTimeout(followingReorderTimer);
            followingReorderTimer = setTimeout(() => { if (followingState.open) renderFollowingGrid(); }, 80);
          } else {
            updateFollowingCard(entry);
          }
        }
      })
      .catch(() => {
        if (gen !== followingState.gen) return;
        if (!followingState.profiles[key]) {
          followingState.profiles[key] = { handle: entry.handle, name: entry.name || entry.handle, avatar: "", _placeholder: true };
        }
      })
      .finally(() => {
        if (gen !== followingState.gen) return;
        delete followingState.pending[key];
        followingState.active = Math.max(0, followingState.active - 1);
        pumpFollowingQueue();
      });
  }

  function observeFollowingCards(cards) {
    if (followingState.io) {
      try { followingState.io.disconnect(); } catch (_e) {}
      followingState.io = null;
    }
    if (!followingState.open || followingState.paused || followingState.mode === "fav") return;
    const list = (cards || []).filter(Boolean);
    if (!list.length) return;
    if (typeof IntersectionObserver === "function") {
      const all = currentFollowingEntries();
      const byHandle = Object.create(null);
      all.forEach((e) => { byHandle[e.handle.toLowerCase()] = e; });
      const io = new IntersectionObserver((entries) => {
        entries.forEach((it) => {
          if (!it.isIntersecting) return;
          const node = it.target;
          const handle = node && node.dataset ? node.dataset.handle : "";
          if (!handle) return;
          try { io.unobserve(node); } catch (_e) {}
          enqueueFollowingProfile(byHandle[handle.toLowerCase()] || { handle: handle, name: "", note: "" });
        });
      }, { root: null, rootMargin: "240px 0px", threshold: 0.01 });
      followingState.io = io;
      list.forEach((node) => io.observe(node));
    } else {
      list.slice(0, 10).forEach((node) => {
        const handle = node && node.dataset ? node.dataset.handle : "";
        if (handle) enqueueFollowingProfile({ handle: handle, name: "", note: "" });
      });
    }
  }

  function pauseFollowingLoad() {
    followingState.paused = true;
    followingState.queue = [];
    if (followingState.io) {
      try { followingState.io.disconnect(); } catch (_e) {}
      followingState.io = null;
    }
  }

  function resumeFollowingLoad() {
    followingState.paused = false;
    if (!followingState.open || followingState.mode === "fav") return;
    const nodes = followingState.gridEl ? Array.from(followingState.gridEl.querySelectorAll(".sl-tw__follow-card")) : [];
    observeFollowingCards(nodes);
  }

  function updateFollowingCard(entry) {
    const key = entry.handle.toLowerCase();
    const paint = followingState.cardRefs && followingState.cardRefs[key];
    if (paint) paint();
  }

  function buildFollowingCard(entry) {
    const key = entry.handle.toLowerCase();
    const avatarSlot = h("span.sl-tw__follow-avatar-slot");
    const nameSlot = h("span.sl-tw__follow-name");
    const mainBtn = h("button.sl-tw__follow-main", {
      type: "button",
      title: "查看 @" + entry.handle + " 的公开时间线",
      onclick: () => {
        pauseFollowingLoad();
        toggleFollowing(false);
        selectQuery("@" + entry.handle);
      },
    },
      avatarSlot,
      h("span.sl-tw__follow-info", null,
        nameSlot,
        h("span.sl-tw__follow-handle", null, "@" + entry.handle),
        entry.note ? h("span.sl-tw__follow-note", null, entry.note) : null
      ),
      SL.icon("chevron-right", "ico--sm")
    );
    const card = h("div.sl-tw__follow-card", { dataset: { handle: entry.handle } }, mainBtn);
    if (followingState.mode === "file") {
      card.appendChild(h("button.sl-tw__follow-block", {
        type: "button",
        title: "拉黑 @" + entry.handle + "：只在这台设备隐藏，不再获取其头像、时间线和搜索结果",
        "aria-label": "拉黑 @" + entry.handle,
        onclick: (e) => {
          e.stopPropagation();
          const added = toggleBlocked(entry.handle);
          if (added) showToast("已拉黑 @" + entry.handle + "，已从这台设备的关注列表隐藏", "success");
        },
      }, SL.icon("lock", "ico--sm"), "拉黑"));
    }
    const paint = () => {
      const prof = followingProfile(entry);
      const name = (prof && prof.name) || entry.name || entry.handle;
      avatarSlot.replaceChildren(renderAvatar({ name: name, handle: entry.handle, avatar: prof && prof.avatar }, "md"));
      const nameKids = [document.createTextNode(name)];
      const vm = verifiedMark(prof);
      if (vm) nameKids.push(vm);
      nameSlot.replaceChildren.apply(nameSlot, nameKids);
    };
    followingState.cardRefs[key] = paint;
    paint();
    return card;
  }

  function renderFollowingGrid() {
    const grid = followingState.gridEl;
    if (!grid) return;
    followingState.cardRefs = {};
    if (followingState.io) {
      try { followingState.io.disconnect(); } catch (_e) {}
      followingState.io = null;
    }
    if (followingState.mode === "fav") {
      grid.className = "sl-tw__favlist";
      renderFavoritesGrid(grid);
      return;
    }
    if (followingState.mode === "blocked") {
      renderBlockedGrid(grid);
      return;
    }
    grid.className = "sl-tw__following-grid";
    const entries = currentFollowingEntries();
    const items = followingFilteredSorted(entries);
    grid.replaceChildren();
    if (!entries.length) {
      if (followingState.mode === "mine") {
        grid.appendChild(h("div.sl-tw__following-empty", null,
          SL.icon("users", "ico--sm"),
          h("span", null, "我的关注列表还是空的：去任意作者的主页时间线，点「关注」就会加到这里，只保存在这台设备。")
        ));
      } else if (readFollowingConfig().authors.length) {
        grid.appendChild(h("div.sl-tw__following-empty", null,
          SL.icon("lock", "ico--sm"),
          h("span", null, "巳泷关注列表里的作者都被你在这台设备上拉黑了，可在上方「黑名单」里解除。")
        ));
      } else {
        grid.appendChild(h("div.sl-tw__following-empty", null,
          SL.icon("users", "ico--sm"),
          h("span", null, "关注列表还是空的：打开仓库里的 ", h("code", null, "twitter-following.js"), "，在 authors 里按格式添加作者即可。")
        ));
      }
      return;
    }
    if (!items.length) {
      grid.appendChild(h("div.sl-tw__following-empty", null,
        SL.icon("search", "ico--sm"),
        h("span", null, "没有找到匹配的作者，换个名字或 @ID 搜索试试。")
      ));
      return;
    }
    const cards = [];
    items.forEach((entry) => {
      const card = buildFollowingCard(entry);
      cards.push(card);
      grid.appendChild(card);
    });
    observeFollowingCards(cards);
  }

  /* ---- 黑名单：只在这台设备隐藏，被拉黑账号不参与加载与搜索 ---- */
  function renderBlockedGrid(grid) {
    const blocked = readBlocked();
    grid.className = "sl-tw__blocklist";
    grid.replaceChildren();
    if (!blocked.length) {
      grid.appendChild(h("div.sl-tw__following-empty", null,
        SL.icon("lock", "ico--sm"),
        h("span", null, "黑名单是空的：在巳泷关注列表的作者卡片或作者时间线里点「拉黑」，就会出现在这里，只保存在这台设备。")
      ));
      return;
    }
    blocked.forEach((item) => {
      grid.appendChild(h("div.sl-tw__block-row", { dataset: { handle: item.handle } },
        h("span.sl-tw__block-handle", null, "@" + item.handle),
        h("button.sl-tw__btn", {
          type: "button",
          title: "解除拉黑 @" + item.handle + "（只影响这台设备）",
          onclick: () => {
            toggleBlocked(item.handle);
            showToast("已解除拉黑 @" + item.handle, "success");
          },
        }, SL.icon("close", "ico--sm"), "解除")
      ));
    });
  }

  /* ---- 我的收藏：先展示本地快照，再按帖子 ID 读取最新内容 ---- */
  function buildFavoriteCard(status, fav, offline) {
    const card = renderTweetCard(status, {
      context: true,
      limit: 360,
      clickable: true,
      onOpen: () => {
        toggleFollowing(false);
        openDetail(status.id, false);
      },
    });
    if (offline) {
      const note = h("div.sl-tw__fav-note", null, SL.icon("info", "ico--sm"), "当前是离线快照，联网后会自动读取最新内容");
      card.insertBefore(note, card.firstChild);
    }
    return card;
  }

  function renderFavoritesGrid(grid) {
    const favs = visibleFavorites();
    const gen = ++followingState.favGen;
    grid.replaceChildren();
    if (!favs.length) {
      grid.appendChild(h("div.sl-tw__following-empty", null,
        SL.icon("heart", "ico--sm"),
        h("span", null, "还没有收藏：在帖子卡片上点爱心「收藏」，就会出现在这里，下次打开自动按链接读取。")
      ));
      return;
    }
    const jobs = [];
    favs.forEach((fav) => {
      const slot = h("div.sl-tw__fav-slot", { dataset: { favId: fav.id } });
      if (fav.snapshot) {
        slot.appendChild(buildFavoriteCard(fav.snapshot, fav, true));
      } else {
        slot.appendChild(h("div.sl-tw__fav-loading", { role: "status" },
          h("span.sl-tw__spinner"),
          h("span", null, "正在读取收藏的帖子 " + fav.id + "…")
        ));
      }
      grid.appendChild(slot);
      jobs.push({ slot: slot, fav: fav });
    });
    let active = 0;
    const pump = () => {
      if (gen !== followingState.favGen || !followingState.open || followingState.mode !== "fav") return;
      while (active < 3 && jobs.length) {
        const job = jobs.shift();
        active += 1;
        Promise.resolve()
          .then(() => api.fetchStatus(job.fav.id, { fast: true }))
          .then((res) => {
            if (gen !== followingState.favGen) return;
            const status = res && res.status;
            if (!status) return;
            job.slot.replaceChildren(buildFavoriteCard(status, job.fav, false));
          })
          .catch((err) => {
            if (gen !== followingState.favGen) return;
            if (!job.fav.snapshot) {
              job.slot.replaceChildren(h("div.sl-tw__fav-fail", null,
                SL.icon("alert", "ico--sm"),
                h("span", null, "暂时读不到这条帖子：" + Core.friendlyError(err)),
                h("a.sl-tw__link", Object.assign({ onclick: (e) => e.stopPropagation() }, extProps(job.fav.url)), "在 X 打开"),
                h("button.sl-tw__btn", {
                  type: "button",
                  onclick: (e) => { e.stopPropagation(); removeFavorite(job.fav.id); },
                }, SL.icon("close", "ico--sm"), "移除收藏")
              ));
            }
          })
          .finally(() => {
            active -= 1;
            pump();
          });
      }
    };
    pump();
  }

  function renderFollowingPanel() {
    const panel = els && els.followingPanel;
    if (!panel) return;
    const mode = followingState.mode;
    const cfg = readFollowingConfig();
    const title = mode === "mine" ? "我的关注列表" : mode === "fav" ? "我的收藏" : mode === "blocked" ? "黑名单" : cfg.title;
    const iconName = mode === "fav" ? "heart" : mode === "blocked" ? "lock" : "users";
    const desc = mode === "mine"
      ? "在作者时间线点「关注」就会加到这里；头像和名字自动读取，只保存在这台设备。"
      : mode === "fav"
        ? "收藏的帖子会按保存的链接自动读取，下次打开直接能看到；这里只放收藏的帖子本身，不带作者时间线。"
        : mode === "blocked"
          ? "只保存在这台设备：拉黑的账号不出现在巳泷关注列表里，也不会去获取他们的头像、昵称、时间线和搜索结果；可一键复制全部 @ID 当屏蔽规则。"
          : "点作者头像或名字直接进入 TA 的主页时间线；只加载看到的作者，优先读本地永久缓存；默认按文件顺序，新加的作者排在下面；「拉黑」只在这台设备隐藏。";
    const tabBtn = (m, label) => h("button.sl-tw__sortbtn", {
      type: "button",
      "aria-pressed": String(mode === m),
      onclick: () => {
        if (followingState.mode === m) return;
        followingState.mode = m;
        followingState.query = "";
        followingState.queue = [];
        followingState.paused = false;
        syncFollowingButtons();
        renderFollowingPanel();
      },
      dataset: { mode: m },
    }, label);
    const tools = [];
    if (mode !== "fav" && mode !== "blocked") {
      const queryInput = h("input.sl-tw__follow-input", {
        type: "search",
        value: followingState.query,
        placeholder: "快速找作者：名字 / @ID",
        "aria-label": "搜索关注列表",
        autocomplete: "off",
        spellcheck: "false",
      });
      queryInput.addEventListener("input", () => {
        followingState.query = queryInput.value;
        renderFollowingGrid();
      });
      const sortBtn = (value, label, titleText) => h("button.sl-tw__sortbtn", {
        type: "button",
        "aria-pressed": String(followingState.sort === value),
        title: titleText,
        onclick: () => {
          followingState.sort = value;
          Array.from(sortGroup.children).forEach((b) => b.setAttribute("aria-pressed", String(b.dataset.sort === value)));
          renderFollowingGrid();
        },
        dataset: { sort: value },
      }, label);
      const sortGroup = h("div.sl-tw__sortgroup", { role: "group", "aria-label": "关注列表排序" },
        sortBtn("default", "默认", "按文件顺序：第一位作者排最前，新加的作者排在下面"),
        sortBtn("asc", "名字升序", "按名字拼音 A → Z 排序"),
        sortBtn("desc", "名字降序", "按名字拼音 Z → A 排序")
      );
      tools.push(h("label.sl-tw__follow-search", null, SL.icon("search", "ico--sm"), queryInput));
      tools.push(sortGroup);
    }
    if (mode === "blocked") {
      tools.push(h("button.sl-tw__btn.sl-tw__btn--primary", {
        type: "button",
        title: "一键复制黑名单里所有账号（每行一个 @ID，按拉黑顺序）",
        onclick: async () => {
          const text = blockedCopyText();
          if (!text) {
            showToast("黑名单是空的，没有可复制的账号", "info");
            return;
          }
          if (SL.copyWithToast) await SL.copyWithToast(text, "黑名单（" + readBlocked().length + " 个 @ID）");
          else {
            try {
              await navigator.clipboard.writeText(text);
              showToast("已复制黑名单", "success");
            } catch (_e) {
              showToast("复制失败，请手动长按选择", "error");
            }
          }
        },
      }, SL.icon("copy", "ico--sm"), "复制黑名单"));
    }
    if (mode !== "blocked") {
      const refreshBtn = h("button.sl-tw__btn", {
        type: "button",
        title: mode === "fav" ? "重新读取收藏的帖子" : "重新读取作者头像和昵称",
        onclick: () => {
          if (followingState.mode === "fav") {
            followingState.favGen += 1;
            renderFollowingGrid();
            return;
          }
          followingState.gen += 1;
          followingState.profiles = {};
          followingState.pending = {};
          followingState.queue = [];
          followingState.active = 0;
          followingState.freshUntil = Date.now() + 2500;
          try { api.clearCache(); } catch (_e) {}
          renderFollowingGrid();
        },
      }, SL.icon("refresh", "ico--sm"), "刷新");
      tools.push(refreshBtn);
    }
    const closeBtn = h("button.sl-tw__btn", {
      type: "button",
      title: "收起列表",
      onclick: () => toggleFollowing(false),
    }, SL.icon("close", "ico--sm"), "收起");
    tools.push(closeBtn);
    const totalEl = h("span.sl-tw__follow-total", null, followingTotalText());
    followingState.totalEl = totalEl;
    const head = h("div.sl-tw__following-head", null,
      h("div.sl-tw__following-title", null,
        h("h4", null, SL.icon(iconName, "ico--sm"), title, totalEl),
        h("p", null, desc),
        h("div.sl-tw__follow-tabs", { role: "tablist", "aria-label": "关注与收藏" },
          tabBtn("file", "巳泷关注"),
          tabBtn("mine", "我的关注"),
          tabBtn("fav", "我的收藏"),
          tabBtn("blocked", "黑名单")
        )
      ),
      h("div.sl-tw__following-tools", null, tools)
    );
    const grid = h("div.sl-tw__following-grid");
    followingState.gridEl = grid;
    panel.replaceChildren(head, grid);
    renderFollowingGrid();
  }

  function toggleFollowing(force, mode) {
    const targetMode = mode || followingState.mode || "file";
    let open;
    if (typeof force === "boolean") open = force;
    else open = !(followingState.open && followingState.mode === targetMode);
    if (open && followingState.mode !== targetMode) followingState.query = "";
    followingState.open = open;
    if (open) followingState.mode = targetMode;
    else if (followingState.mode === "fav") followingState.favGen += 1;
    if (!els) return;
    if (els.followingPanel) els.followingPanel.hidden = !followingState.open;
    syncFollowingButtons();
    if (open) {
      followingState.paused = false;
      if (followingState.mode === "fav") followingState.favGen += 1;
      renderFollowingPanel();
    } else {
      pauseFollowingLoad();
    }
  }

  function syncFollowingButtons() {
    if (!els) return;
    [els.followToggle, els.myFollowToggle, els.favToggle].forEach((btn) => {
      if (!btn) return;
      const active = !!followingState.open && btn.dataset && btn.dataset.mode === followingState.mode;
      btn.setAttribute("aria-expanded", String(active));
      btn.classList.toggle("is-open", active);
    });
    if (els.followCount) els.followCount.textContent = String(readFollowingConfig().authors.filter((e) => !isBlocked(e.handle)).length);
    if (els.myFollowCount) els.myFollowCount.textContent = String(readMyFollowing().filter((e) => !isBlocked(e.handle)).length);
    if (els.favCount) els.favCount.textContent = String(visibleFavorites().length);
  }

  /* ---------------------------------------------------------------------
   * 媒体详情查看器（图片全图 / 视频播放，都在当前页面内，不跳转到 X）
   * ------------------------------------------------------------------- */
  function closeMediaLightbox() {
    if (!lightbox) return;
    const lb = lightbox;
    lightbox = null;
    if (lb.keyHandler) document.removeEventListener("keydown", lb.keyHandler);
    if (lb.video) {
      try { lb.video.pause(); } catch (_e) {}
    }
    if (lb.overlay && lb.overlay.parentNode) lb.overlay.parentNode.removeChild(lb.overlay);
    document.body.classList.remove("sl-tw-lb-open");
  }

  function openMediaLightbox(rawItems, startIndex, status) {
    const list = (Array.isArray(rawItems) ? rawItems : [rawItems]).filter(
      (it) => it && (extUrl(it.url) || (it.poster && extUrl(it.poster)))
    );
    if (!list.length) return;
    closeMediaLightbox();
    let index = Math.max(0, Math.min(list.length - 1, Number(startIndex) || 0));
    const author = (status && status.author) || {};
    const overlay = h("div.sl-tw-lb", { role: "dialog", "aria-modal": "true", "aria-label": "媒体详情" });
    const titleEl = h("div.sl-tw-lb__title");
    const counterEl = h("span.sl-tw-lb__counter");
    const msgBox = h("div.sl-tw-lb__msg", { hidden: true });
    const dlBtn = h("button.sl-tw-lb__icon", {
      type: "button",
      title: "下载当前媒体",
      "aria-label": "下载当前媒体",
      onclick: () => downloadMediaItem(list[index], status, index, dlBtn, msgBox),
    }, SL.icon("download"));
    const origLink = h("a.sl-tw-lb__icon", {
      title: "打开原始文件链接",
      "aria-label": "打开原始文件链接",
      target: "_blank",
      rel: "noopener noreferrer",
    }, SL.icon("external"));
    origLink.addEventListener("click", (e) => e.stopPropagation());
    const closeBtn = h("button.sl-tw-lb__icon", {
      type: "button",
      title: "关闭（Esc）",
      "aria-label": "关闭媒体详情",
      onclick: closeMediaLightbox,
    }, SL.icon("close"));
    const top = h("div.sl-tw-lb__top", null,
      h("div.sl-tw-lb__captions", null, titleEl, counterEl),
      h("div.sl-tw-lb__actions", null, origLink, dlBtn, closeBtn)
    );
    const mediaHost = h("div.sl-tw-lb__media");
    const prevBtn = h("button.sl-tw-lb__nav.sl-tw-lb__nav--prev", {
      type: "button", "aria-label": "上一张", title: "上一张（←）",
      onclick: (e) => { e.stopPropagation(); show(index - 1); },
    }, SL.icon("chevron-left"));
    const nextBtn = h("button.sl-tw-lb__nav.sl-tw-lb__nav--next", {
      type: "button", "aria-label": "下一张", title: "下一张（→）",
      onclick: (e) => { e.stopPropagation(); show(index + 1); },
    }, SL.icon("chevron-right"));
    const stage = h("div.sl-tw-lb__stage", null, prevBtn, mediaHost, nextBtn);
    overlay.append(top, stage, msgBox);
    if (list.length <= 1) {
      prevBtn.hidden = true;
      nextBtn.hidden = true;
    }
    function show(i) {
      index = (i + list.length) % list.length;
      const item = list[index];
      if (lightbox && lightbox.video) {
        try { lightbox.video.pause(); } catch (_e) {}
        lightbox.video = null;
      }
      mediaHost.replaceChildren();
      mediaHost.classList.remove("is-zoomed");
      msgBox.hidden = true;
      msgBox.replaceChildren();
      const url = extUrl(item.url);
      origLink.href = url || "#";
      origLink.hidden = !url;
      const kind = item.type === "video" ? "视频" : "图片";
      titleEl.textContent = (author.name ? author.name + " · " : "") + (author.handle ? "@" + author.handle + " · " : "") + (item.alt || kind);
      counterEl.textContent = list.length > 1 ? (index + 1) + " / " + list.length + " · " + kind : kind;
      if (item.type === "video") {
        const video = h("video.sl-tw-lb__video", {
          controls: true,
          playsinline: true,
          autoplay: true,
          preload: "metadata",
          poster: item.poster ? imageProxyUrl(item.poster) : null,
          "aria-label": item.alt || "视频",
        });
        if (item.isGif) {
          video.muted = true;
          video.loop = true;
          video.autoplay = true;
        }
        if (url) video.appendChild(h("source", { src: url }));
        video.addEventListener("error", () => {
          if (lightbox) showDownloadMessage(msgBox, item.url, "视频无法直接播放，可点原始链接打开：");
        });
        video.addEventListener("click", (e) => e.stopPropagation());
        mediaHost.appendChild(video);
        if (lightbox) lightbox.video = video;
        try {
          const p = video.play && video.play();
          if (p && p.catch) p.catch(() => {});
        } catch (_e) {}
      } else {
        const rawUrl = url || extUrl(item.poster);
        const displayUrl = imageProxyUrl(rawUrl) || rawUrl;
        const img = h("img.sl-tw-lb__img", {
          src: displayUrl,
          alt: item.alt || "图片",
          referrerpolicy: "no-referrer",
          title: "点击图片可放大 / 还原",
        });
        let triedOriginal = displayUrl === rawUrl;
        img.addEventListener("error", () => {
          if (!triedOriginal && rawUrl) {
            triedOriginal = true;
            img.src = rawUrl;
          } else {
            showDownloadMessage(msgBox, rawUrl, "图片无法显示，可点原始链接打开：");
          }
        });
        img.addEventListener("click", (e) => {
          e.stopPropagation();
          mediaHost.classList.toggle("is-zoomed");
        });
        mediaHost.appendChild(img);
      }
      prevBtn.hidden = list.length <= 1;
      nextBtn.hidden = list.length <= 1;
    }
    show(index);
    const onKey = (e) => {
      if (e.key === "Escape") { e.preventDefault(); closeMediaLightbox(); }
      else if (e.key === "ArrowLeft" && list.length > 1) { e.preventDefault(); show(index - 1); }
      else if (e.key === "ArrowRight" && list.length > 1) { e.preventDefault(); show(index + 1); }
    };
    overlay.addEventListener("click", (e) => {
      if (e.target === overlay || e.target === stage || e.target === mediaHost) closeMediaLightbox();
    });
    document.body.appendChild(overlay);
    document.body.classList.add("sl-tw-lb-open");
    document.addEventListener("keydown", onKey);
    lightbox = { overlay: overlay, keyHandler: onKey, video: null };
    // show() 在 lightbox 建立前执行了，这里补挂当前视频引用，确保关闭时能停止播放
    const v = mediaHost.querySelector("video");
    if (v) lightbox.video = v;
    if (closeBtn && closeBtn.focus) {
      try { closeBtn.focus(); } catch (_e) {}
    }
  }

  function renderMediaItem(item, status, index, siblings) {
    const list = (Array.isArray(siblings) && siblings.length ? siblings : [item]).filter(
      (it) => it && (extUrl(it.url) || (it.poster && extUrl(it.poster)))
    );
    const safeItems = list.length ? list : [item];
    const safeIndex = typeof index === "number" ? Math.max(0, Math.min(safeItems.length - 1, index)) : 0;
    const fig = h("figure.sl-tw__media", { dataset: { mediaType: item.type || "photo" } });
    const msgBox = h("div.sl-tw__dlmsg", { hidden: true });
    const isVideo = item.type === "video";
    const dlBtn = h("button.sl-tw__dl", {
      type: "button",
      title: isVideo ? "下载视频" : "下载原图",
      "aria-label": isVideo ? "下载视频" : "下载原图",
      dataset: { action: "download", mediaIndex: String(safeIndex) },
      onclick: (e) => {
        e.stopPropagation();
        downloadMediaItem(item, status, safeIndex, dlBtn, msgBox);
      },
    }, SL.icon("download", "ico--sm"));
    const openDetail = (e) => {
      if (e) e.stopPropagation();
      openMediaLightbox(safeItems, safeIndex, status);
    };

    if (isVideo) {
      if (item.poster && extUrl(item.poster)) {
        const poster = makeImg(item.poster, item.alt || "视频封面", { eager: false });
        if (poster) {
          poster.className = "sl-tw__video-poster";
          poster.addEventListener("click", openDetail);
          fig.appendChild(poster);
        }
      } else {
        const video = h("video.sl-tw__video-inline", {
          controls: false,
          playsinline: true,
          preload: "metadata",
          muted: true,
          tabindex: "-1",
          "aria-hidden": "true",
        });
        if (item.url) video.appendChild(h("source", { src: item.url }));
        video.addEventListener("click", openDetail);
        fig.appendChild(video);
      }
      const playBtn = h("button.sl-tw__play", {
        type: "button",
        title: "打开视频详情",
        "aria-label": "打开视频详情",
        onclick: openDetail,
      }, SL.icon("play"));
      fig.appendChild(playBtn);
      fig.addEventListener("click", (e) => {
        if (e.target.closest(".sl-tw__dl, .sl-tw__dlmsg, .sl-tw__play, .sl-tw__video-poster, .sl-tw__video-inline")) return;
        openDetail(e);
      });
    } else {
      const img = makeImg(item.url, item.alt || `图片 ${safeIndex + 1}`);
      if (img) {
        img.addEventListener("click", openDetail);
        fig.appendChild(img);
      }
    }
    fig.appendChild(dlBtn);
    if (msgBox) fig.appendChild(msgBox);
    return fig;
  }

  function renderMedia(status) {
    const wrap = document.createDocumentFragment();
    const media = status && status.media ? status.media : { items: [], external: null };
    const items = Array.isArray(media.items) ? media.items : [];
    if (items.length) {
      const grid = h("div.sl-tw__media-grid", { dataset: { count: String(Math.min(4, items.length)) } });
      items.forEach((item, idx) => grid.appendChild(renderMediaItem(item, status, idx, items)));
      wrap.appendChild(grid);
    }
    if (media.external && media.external.url) {
      const card = h("a.sl-tw__extcard", Object.assign({}, extProps(media.external.url)), SL.icon("video", "ico--sm"),
        h("span", null, media.external.title || "外部视频链接"));
      card.addEventListener("click", (e) => e.stopPropagation());
      wrap.appendChild(card);
    }
    return wrap;
  }

  function renderArticle(status) {
    const a = status && status.article;
    if (!a) return null;
    const box = h("div.sl-tw__article");
    if (a.title) box.appendChild(h("h4.sl-tw__article-title", null, a.title));
    const textNode = renderTextBlock(a.text || a.preview || "", 620);
    if (textNode) box.appendChild(textNode);
    if (a.cover) {
      const coverWrap = h("div.sl-tw__article-cover");
      const coverItem = { type: "photo", url: a.cover, alt: a.title || "文章封面" };
      const fig = renderMediaItem(coverItem, status, 0, [coverItem]);
      coverWrap.appendChild(fig);
      box.appendChild(coverWrap);
    }
    return box;
  }

  function renderQuote(status) {
    const q = status && status.quote;
    if (!q) return null;
    const box = h("div.sl-tw__quote");
    const author = q.author || {};
    const head = h("div.sl-tw__quote-head", null,
      renderAvatar(author, "sm"),
      h("span.sl-tw__name", null, author.name || "未知用户"),
      author.verified ? verifiedMark(author) : null,
      author.handle ? h("span.sl-tw__handle", null, "@" + author.handle) : null,
      q.timestamp ? h("span.sl-tw__time", null, formatTime(q.timestamp, q.createdAt)) : null
    );
    box.appendChild(head);
    const textNode = renderTextBlock(q.text, 300);
    if (textNode) box.appendChild(textNode);
    const mediaNode = renderMedia(q);
    if (mediaNode.childNodes.length) box.appendChild(mediaNode);
    return box;
  }

  function renderPoll(status) {
    const p = status && status.poll;
    if (!p || !p.choices.length) return null;
    const box = h("div.sl-tw__poll");
    p.choices.forEach((c) => {
      const pct = Math.max(0, Math.min(100, Number(c.percentage) || 0));
      const opt = h("div.sl-tw__poll-opt", null,
        h("div.sl-tw__poll-top", null,
          h("span", null, c.label),
          h("span", null, pct.toFixed(1).replace(/\.0$/, "") + "%")
        ),
        h("div.sl-tw__poll-bar", null, h("div.sl-tw__poll-fill", { style: `width:${pct}%` }))
      );
      box.appendChild(opt);
    });
    box.appendChild(h("div.sl-tw__poll-meta", null, `共 ${formatCount(p.totalVotes)} 票${p.timeLeft ? " · " + p.timeLeft : ""}`));
    return box;
  }

  function statNode(iconName, label, value, extraClass) {
    return h("span", { class: "sl-tw__stat" + (extraClass ? " " + extraClass : "") }, SL.icon(iconName, "ico--sm"), formatCount(value), label ? " " + label : "");
  }

  function renderTweetCard(status, options) {
    const o = options || {};
    const author = status.author || { name: "未知用户", handle: "", avatar: "" };
    const cls = "sl-tw__tweet" + (o.focus ? " sl-tw__tweet--focus" : "") + (o.context ? " sl-tw__tweet--context" : "") + (o.clickable ? " sl-tw__tweet--clickable" : "");
    const card = h("article", { class: cls, dataset: { tweetId: status.id || "" } });

    const head = h("div.sl-tw__tweet-head", null,
      renderAvatar(author),
      h("div.sl-tw__tweet-author", null,
        h("div.sl-tw__name-line", null,
          h("span.sl-tw__name", null, author.name || "未知用户"),
          verifiedMark(author),
          author.handle ? h("span.sl-tw__handle", null, "@" + author.handle) : null
        ),
        h("span.sl-tw__time", null, formatTime(status.timestamp, status.createdAt))
      )
    );
    const openLink = h("a.sl-tw__tweet-open", Object.assign({}, extProps(status.url), { title: "在 X 打开原推" }),
      SL.icon("external", "ico--sm"), "原推");
    openLink.addEventListener("click", (e) => e.stopPropagation());
    head.appendChild(openLink);
    card.appendChild(head);

    const textNode = renderTextBlock(status.text, o.limit || (o.context ? 300 : 460));
    if (textNode) card.appendChild(textNode);
    const articleNode = renderArticle(status);
    if (articleNode) card.appendChild(articleNode);
    const quoteNode = renderQuote(status);
    if (quoteNode) card.appendChild(quoteNode);
    card.appendChild(renderMedia(status));
    const pollNode = renderPoll(status);
    if (pollNode) card.appendChild(pollNode);

    const stats = h("div.sl-tw__stats", null,
      statNode("heart", "", status.likes),
      statNode("refresh", "", status.reposts),
      statNode("chat", "", status.replies),
      statNode("eye", "", status.views, "sl-tw__stat--views")
    );
    const actions = h("div.sl-tw__actions");
    const favOn = isFavorite(status.id);
    const favBtn = h("button", {
      class: "sl-tw__btn sl-tw__btn--fav" + (favOn ? " is-fav" : ""),
      type: "button",
      title: favOn ? "已收藏，再点一下取消收藏" : "收藏这条帖子（保存在本机「我的收藏」）",
      "aria-pressed": String(favOn),
      onclick: (e) => {
        e.stopPropagation();
        const added = toggleFavorite(status);
        favBtn.classList.toggle("is-fav", added);
        favBtn.setAttribute("aria-pressed", String(added));
        favBtn.title = added ? "已收藏，再点一下取消收藏" : "收藏这条帖子（保存在本机「我的收藏」）";
        showToast(added ? "已收藏，可在「我的收藏」里查看" : "已取消收藏", added ? "success" : "info");
        if (followingState.open && followingState.mode === "fav") renderFollowingGrid();
      },
    }, SL.icon("heart", "ico--sm"), "收藏");
    actions.appendChild(favBtn);
    const copyBtn = h("button.sl-tw__btn", {
      type: "button",
      title: "复制推文链接",
      onclick: async (e) => {
        e.stopPropagation();
        const url = status.url || `https://x.com/i/status/${status.id}`;
        if (SL.copyWithToast) await SL.copyWithToast(url, "推文链接");
        else showToast("已复制链接", "success");
      },
    }, SL.icon("link", "ico--sm"), "链接");
    actions.appendChild(copyBtn);
    if (o.onOpen) {
      const detailBtn = h("button.sl-tw__btn.sl-tw__btn--primary", {
        type: "button",
        onclick: (e) => {
          e.stopPropagation();
          o.onOpen();
        },
      }, SL.icon("chat", "ico--sm"), "查看详情");
      actions.appendChild(detailBtn);
    }
    card.appendChild(h("div.sl-tw__foot", null, stats, actions));

    if (o.clickable && o.onOpen) {
      card.addEventListener("click", (e) => {
        if (e.target.closest("a,button,video,img")) return;
        o.onOpen();
      });
    }
    return card;
  }

  function renderProfileCard(profile, state) {
    const p = profile || {};
    const card = h("section.sl-tw__profile", { "aria-label": "作者资料" });
    if (p.banner) {
      const banner = makeImg(p.banner, "", { eager: true });
      if (banner) {
        banner.className = "sl-tw__banner";
        banner.addEventListener("error", () => {
          banner.style.display = "none";
        });
        card.appendChild(banner);
      }
    } else {
      card.appendChild(h("div.sl-tw__banner"));
    }
    const inner = h("div.sl-tw__profile-inner");
    const handle = cleanHandle((state && state.handle) || p.handle);
    const profileUrl = extUrl(p.url) || (handle ? `https://x.com/${handle}` : "");
    const actions = h("div.sl-tw__profile-actions", null,
      profileUrl ? h("a.sl-tw__btn", Object.assign({}, extProps(profileUrl), { onclick: (e) => e.stopPropagation() }), SL.icon("external", "ico--sm"), "在 X 打开") : null,
      handle ? makeFollowButton(handle) : null,
      handle ? makeBlockButton(handle) : null,
      h("button.sl-tw__btn", {
        type: "button",
        onclick: (e) => {
          e.stopPropagation();
          if (state && state.handle) loadTimeline(state.handle, { fresh: true, raw: current.raw });
        },
      }, SL.icon("refresh", "ico--sm"), "刷新")
    );
    const top = h("div.sl-tw__profile-top", null, renderAvatar(p, "lg"), actions);
    inner.appendChild(top);
    inner.appendChild(h("div.sl-tw__name-line", null,
      h("span.sl-tw__name.sl-tw__profile-name", null, p.name || (state && state.handle) || "未知用户"),
      verifiedMark(p)
    ));
    if (p.handle) inner.appendChild(h("div.sl-tw__handle", null, "@" + p.handle));
    if (p.description) inner.appendChild(h("p.sl-tw__bio", null, p.description));
    const meta = h("div.sl-tw__profile-meta");
    if (p.location) meta.appendChild(h("span", null, SL.icon("pin", "ico--sm"), p.location));
    if (p.website && extUrl(p.website)) {
      const a = h("a", Object.assign({ class: "sl-tw__link", onclick: (e) => e.stopPropagation() }, extProps(p.website)), p.website.replace(/^https?:\/\//i, "").slice(0, 48));
      meta.appendChild(h("span", null, SL.icon("link", "ico--sm"), a));
    }
    if (p.joined) meta.appendChild(h("span", null, SL.icon("clock", "ico--sm"), formatJoined(p.joined)));
    if (p.protected) meta.appendChild(h("span", null, SL.icon("lock", "ico--sm"), "受保护账号"));
    if (meta.childNodes.length) inner.appendChild(meta);
    inner.appendChild(h("div.sl-tw__profile-stats", null,
      h("span", null, h("b", null, formatCount(p.statuses)), "帖子"),
      h("span", null, h("b", null, formatCount(p.following)), "关注"),
      h("span", null, h("b", null, formatCount(p.followers)), "粉丝")
    ));
    card.appendChild(inner);
    return card;
  }

  function renderNotice(text, variant) {
    if (!text) return null;
    return h("div", { class: "sl-tw__notice sl-tw__notice--" + (variant || "info") }, SL.icon("info", "ico--sm"), h("span", null, text));
  }

  function renderStateBox(kind, title, text, actions, extraNode) {
    const list = (actions || []).filter(Boolean);
    const box = SL.stateBox(kind, title, text || "", "", list);
    box.classList.add("sl-tw__statebox");
    if (extraNode) {
      const act = box.querySelector(".state__actions");
      const wrap = h("div", { class: "sl-tw__state-extra" }, extraNode);
      if (act) box.insertBefore(wrap, act);
      else box.appendChild(wrap);
    }
    return box;
  }

  function renderLoading(kind, label) {
    clearBody();
    const wrap = h("div.sl-tw__sk", { role: "status", "aria-live": "polite" });
    wrap.appendChild(h("div.sl-tw__loading-label", null, h("span.sl-tw__spinner"), label || "正在加载公开内容…"));
    const rows = kind === "timeline" ? 3 : 1;
    for (let i = 0; i < rows; i++) {
      const row = h("div.sl-tw__sk-row", null,
        h("div.sl-tw__sk-avatar"),
        h("div.sl-tw__sk-lines", null,
          h("div.sl-tw__sk-line"),
          h("div.sl-tw__sk-line.sl-tw__sk-line--lg"),
          h("div.sl-tw__sk-line.sl-tw__sk-line--md")
        )
      );
      wrap.appendChild(row);
      if (i === 0 && kind !== "timeline") wrap.appendChild(h("div.sl-tw__sk-block"));
    }
    els.body.appendChild(wrap);
  }

  function renderIdle() {
    clearBody();
    updateSourceBadge("fxtwitter");
    const def = "@" + (api.getConfig().defaultHandle || "SI_LONG_NN09");
    const intro = h("div.sl-tw__intro", null,
      h("div.sl-tw__intro-head", null,
        h("div.sl-tw__intro-icon", null, SL.icon("search", "ico--sm")),
        h("div", null,
          h("h4", null, "搜一条推文，或看某个作者的公开时间线"),
          h("p", null, "输入框里默认填好了 " + def + "，切到「推特」就会自动搜索；也可以直接粘贴推文链接、@ID 或作者名。"),
        ),
      ),
      h("div.sl-tw__intro-grid", null,
        h("div.sl-tw__feature", null, h("b", null, SL.icon("link", "ico--sm"), "推文链接"), h("span", null, "自动识别 x.com / twitter.com 单帖，展示长文、图片、视频、线程和回复。")),
        h("div.sl-tw__feature", null, h("b", null, SL.icon("users", "ico--sm"), "作者 @ID / 名称"), h("span", null, "查看该账号的公开时间线；每条帖子可点开查看线程与评论。")),
        h("div.sl-tw__feature", null, h("b", null, SL.icon("alert", "ico--sm"), "关键词搜索"), h("span", null, "fxtwitter 公开搜索暂不可用，界面会如实说明并提供外部搜索入口。"))
      ),
      h("div.sl-tw__quickrow", null,
        h("button.sl-tw__quick", { type: "button", onclick: () => selectQuery(def) }, SL.icon("spark", "ico--sm"), "看 " + def + " 的时间线"),
        h("button.sl-tw__quick", { type: "button", onclick: () => selectQuery("@jack") }, SL.icon("users", "ico--sm"), "示例 @jack"),
        h("span.sl-tw__hint", null, "也可直接粘贴 https://x.com/…/status/… 链接")
      )
    );
    els.body.appendChild(intro);
  }

  /* ---------------------------------------------------------------------
   * 视图渲染：时间线 / 单帖详情 / 关键词提示 / 错误
   * ------------------------------------------------------------------- */
  function makeFollowButton(handle) {
    const hd = cleanHandle(handle);
    if (!hd) return null;
    const btn = h("button.sl-tw__btn.sl-tw__btn--follow", { type: "button" });
    const paint = () => {
      const on = isMyFollowing(hd);
      btn.classList.toggle("is-following", on);
      btn.setAttribute("aria-pressed", String(on));
      btn.title = on ? "已在我的关注列表，再点一下取消关注" : "把 @" + hd + " 加到我的关注列表";
      btn.replaceChildren(SL.icon(on ? "check" : "users", "ico--sm"), document.createTextNode(on ? "已关注" : "关注"));
    };
    paint();
    btn.addEventListener("click", (e) => {
      e.stopPropagation();
      if (isBlocked(hd)) {
        showToast("已拉黑 @" + hd + "，先在「黑名单」里解除后再关注", "info");
        return;
      }
      const added = toggleMyFollowing(hd);
      paint();
      showToast(added ? "已关注 @" + hd + "，已加入我的关注列表" : "已取消关注 @" + hd, added ? "success" : "info");
    });
    return btn;
  }

  function makeBlockButton(handle) {
    const hd = cleanHandle(handle);
    if (!hd) return null;
    const btn = h("button.sl-tw__btn.sl-tw__btn--block", { type: "button" });
    const paint = () => {
      const on = isBlocked(hd);
      btn.classList.toggle("is-blocked", on);
      btn.setAttribute("aria-pressed", String(on));
      btn.title = on ? "已拉黑（只在这台设备隐藏），点一下解除" : "拉黑 @" + hd + "：只在这台设备隐藏，不再获取其头像、时间线和搜索结果";
      btn.replaceChildren(SL.icon("lock", "ico--sm"), document.createTextNode(on ? "已拉黑" : "拉黑"));
    };
    paint();
    btn.addEventListener("click", (e) => {
      e.stopPropagation();
      const added = toggleBlocked(hd);
      paint();
      showToast(added ? "已拉黑 @" + hd + "，已从这台设备的关注列表隐藏" : "已解除拉黑 @" + hd, added ? "success" : "info");
    });
    return btn;
  }

  function refreshDefaultBadge() {
    if (!els) return;
    const hd = api.getConfig().defaultHandle || "SI_LONG_NN09";
    if (els.defaultLabel) els.defaultLabel.textContent = "默认 @" + hd;
    if (els.defaultBtn) els.defaultBtn.setAttribute("title", "回到 @" + hd + " 的主页时间线");
  }

  function renderTimelineView(options) {
    clearBody();
    if (!timelineState) return renderIdle();
    const st = timelineState;
    updateSourceBadge(st.source);
    const titleText = st.handle ? "作者时间线 · @" + st.handle : "作者时间线";
    const bar = h("div.sl-tw__viewbar", null,
      h("div.sl-tw__viewbar-left", null, h("span.sl-tw__viewtitle", null, titleText))
    );
    els.body.appendChild(bar);
    const profileForCard = st.profile || (st.posts && st.posts[0] && st.posts[0].author) || null;
    if (profileForCard) els.body.appendChild(renderProfileCard(profileForCard, st));
    if (options && options.error) els.body.appendChild(renderNotice("时间线加载失败：" + options.error, "warn"));
    if (st.notice) els.body.appendChild(renderNotice(st.notice, st.partial || st.source !== "fxtwitter" ? "warn" : "info"));

    if (!st.posts.length) {
      els.body.appendChild(renderStateBox(
        "empty",
        st.handle ? "@" + st.handle + " 还没有可显示的公开帖子" : "没有可显示的公开帖子",
        "可能是该账号暂无公开推文、设为受保护，或公开接口当前只返回了空列表。",
        [
          h("button.sl-tw__btn", { type: "button", onclick: () => loadTimeline(st.handle, { fresh: true, raw: current.raw }) }, SL.icon("refresh", "ico--sm"), "重新加载"),
          h("a.sl-tw__btn", Object.assign({}, extProps(`https://x.com/${st.handle}`)), SL.icon("external", "ico--sm"), "在 X 查看主页"),
        ]
      ));
      return;
    }

    const list = h("div.sl-tw__list");
    st.posts.forEach((post) => {
      const card = renderTweetCard(post, {
        clickable: true,
        limit: 320,
        onOpen: () => openDetail(post.id, true),
      });
      list.appendChild(card);
    });
    els.body.appendChild(list);

    const moreWrap = h("div.sl-tw__loadmore");
    const moreBtn = h("button.sl-tw__btn", { type: "button" }, "加载更多");
    const clearMoreNotice = () => {
      const old = moreWrap.querySelector(".sl-tw__notice");
      if (old) old.remove();
    };
    const showNoMore = () => {
      clearMoreNotice();
      moreWrap.insertBefore(renderNotice("没有更多内容", "info"), moreBtn);
      showToast("没有更多内容", "info");
    };
    moreBtn.addEventListener("click", async () => {
      if (moreBtn.disabled) return;
      if (!st.nextCursor) {
        showNoMore();
        return;
      }
      moreBtn.disabled = true;
      moreBtn.textContent = "加载中…";
      try {
        const res = await api.fetchTimeline(st.handle, { cursor: st.nextCursor, limit: 20 });
        const seen = new Set(st.posts.map((p) => p.id));
        const fresh = (res.posts || []).filter((p) => p && p.id && !seen.has(p.id));
        fresh.forEach((post) => {
          st.posts.push(post);
          list.appendChild(renderTweetCard(post, { clickable: true, limit: 320, onOpen: () => openDetail(post.id, true) }));
        });
        st.nextCursor = res.nextCursor || "";
        moreBtn.disabled = false;
        moreBtn.textContent = "加载更多";
        clearMoreNotice();
        if (!st.nextCursor || !fresh.length) showNoMore();
      } catch (err) {
        moreBtn.disabled = false;
        moreBtn.textContent = "加载更多";
        if (err && err.code !== "ABORTED") {
          clearMoreNotice();
          moreWrap.insertBefore(renderNotice("加载更多失败：" + Core.friendlyError(err), "warn"), moreBtn);
          showToast(Core.friendlyError(err), "error");
        }
      }
    });
    moreWrap.appendChild(moreBtn);
    els.body.appendChild(moreWrap);
  }

  function renderDetailView() {
    clearBody();
    if (!detailState) return renderIdle();
    const d = detailState;
    const res = d.res;
    updateSourceBadge(res.source);
    const bar = h("div.sl-tw__viewbar", null,
      h("div.sl-tw__viewbar-left", null,
        d.back ? h("button.sl-tw__btn", {
          type: "button",
          onclick: () => {
            if (d.back) d.back();
          },
        }, SL.icon("arrow-left", "ico--sm"), "返回时间线") : null,
        h("span.sl-tw__viewtitle", null, "推文详情")
      ),
      h("div.sl-tw__viewbar-right", null,
        res.status && res.status.url ? h("a.sl-tw__btn", Object.assign({}, extProps(res.status.url)), SL.icon("external", "ico--sm"), "在 X 打开") : null,
        h("button.sl-tw__btn", { type: "button", onclick: () => openDetail(d.id, !!d.back) }, SL.icon("refresh", "ico--sm"), "刷新")
      )
    );
    els.body.appendChild(bar);
    if (res.source && res.source !== "fxtwitter") {
      els.body.appendChild(renderNotice("主接口暂时不可用，当前内容来自备用公开源（" + res.source + "）。", "warn"));
    }
    if (res.thread && res.thread.length) {
      els.body.appendChild(h("div.sl-tw__section-title", null, "推文串上下文"));
      const threadWrap = h("div.sl-tw__thread");
      res.thread.forEach((item) => {
        threadWrap.appendChild(renderTweetCard(item, { context: true, limit: 320, onOpen: null }));
      });
      els.body.appendChild(threadWrap);
    }
    const focusCard = renderTweetCard(res.status, { focus: true, limit: 900 });
    els.body.appendChild(focusCard);

    const replies = d.replies || [];
    els.body.appendChild(h("div.sl-tw__section-title", null, "回复 · " + formatCount(replies.length)));
    if (!replies.length) {
      els.body.appendChild(h("div.sl-tw__state", null,
        h("p.sl-tw__state-text", null, res.source === "x-md" ? "备用公开源只返回了单帖内容，回复串请点上方「在 X 打开」查看。" : "这条推文暂时没有可见的公开回复。")
      ));
      return;
    }
    const replyList = h("div.sl-tw__replies");
    replies.forEach((r, i) => replyList.appendChild(renderTweetCard(r, { context: true, limit: 260, onOpen: null })));
    // 只显示前 8 条，其余可继续加载/在 X 查看，避免一次渲染过多
    const VISIBLE = 8;
    Array.from(replyList.children).forEach((el, i) => { if (i >= VISIBLE) el.hidden = true; });
    els.body.appendChild(replyList);

    const moreWrap = h("div.sl-tw__loadmore");
    const moreBtn = h("button.sl-tw__btn", { type: "button" }, "显示更多回复");
    let shown = Math.min(VISIBLE, replies.length);
    let fetching = false;
    const refreshBtnLabel = () => {
      if (shown < (d.replies ? d.replies.length : 0)) moreBtn.textContent = "显示更多回复";
      else if (d.cursor) moreBtn.textContent = "加载更多回复";
      else moreWrap.remove();
    };
    if (!(shown < replies.length || d.cursor)) {
      // 没有更多回复，也不追加按钮
      return;
    }
    moreBtn.addEventListener("click", async () => {
      if (fetching) return;
      fetching = true;
      moreBtn.disabled = true;
      moreBtn.textContent = "加载中…";
      try {
        if (shown < d.replies.length) {
          const next = d.replies.slice(shown, shown + 8);
          next.forEach((r) => replyList.appendChild(renderTweetCard(r, { context: true, limit: 260, onOpen: null })));
          shown += next.length;
          refreshBtnLabel();
        } else if (d.cursor) {
          const more = await api.fetchMoreReplies(d.id, d.cursor);
          const seen = new Set(d.replies.map((x) => x.id));
          const fresh = (more.replies || []).filter((x) => x && x.id && !seen.has(x.id));
          fresh.forEach((r) => {
            d.replies.push(r);
            replyList.appendChild(renderTweetCard(r, { context: true, limit: 260, onOpen: null }));
          });
          shown = d.replies.length;
          d.cursor = more.cursor || "";
          if (!fresh.length && d.cursor) showToast("这一页没有新的公开回复", "info");
          refreshBtnLabel();
        }
      } catch (err) {
        if (err && err.code !== "ABORTED") {
          if (!moreWrap.querySelector(".sl-tw__notice")) moreWrap.insertBefore(renderNotice("加载回复失败：" + Core.friendlyError(err), "warn"), moreBtn);
          showToast(Core.friendlyError(err), "error");
        }
      } finally {
        fetching = false;
        moreBtn.disabled = false;
      }
    });
    moreWrap.appendChild(moreBtn);
    els.body.appendChild(moreWrap);
  }

  function renderKeywordNotice(query) {
    clearBody();
    updateSourceBadge("fxtwitter");
    const op = "site:x.com " + query;
    const bing = h("a.sl-tw__btn.sl-tw__btn--primary", Object.assign({}, extProps("https://cn.bing.com/search?q=" + encodeURIComponent(op))), SL.icon("search", "ico--sm"), "用 Bing 搜 site:x.com");
    const baidu = h("a.sl-tw__btn", Object.assign({}, extProps("https://www.baidu.com/s?wd=" + encodeURIComponent(op))), SL.icon("search", "ico--sm"), "用百度搜 site:x.com");
    const copy = h("button.sl-tw__btn", {
      type: "button",
      onclick: async () => {
        if (SL.copyWithToast) await SL.copyWithToast(op, "搜索式");
        else showToast("已复制搜索式", "success");
      },
    }, SL.icon("copy", "ico--sm"), "复制搜索式");
    const box = renderStateBox(
      "empty",
      Core.ERROR_TEXT.SEARCH_DISABLED,
      "fxtwitter 的公开搜索端点 /2/search 目前被上游禁用（返回 503），本页不会伪造结果。你可以先到外部搜索引擎搜下面的搜索式，找到推文链接后再贴回上方输入框查看。",
      [bing, baidu, copy],
      h("code.sl-tw__code", null, op)
    );
    els.body.appendChild(box);
  }

  function renderError(err, meta) {
    clearBody();
    updateSourceBadge(meta && meta.source ? meta.source : current.source || "fxtwitter");
    const m = meta || {};
    const is404 = err && (err.status === 404 || err.code === "NOT_FOUND");
    const title = is404 ? "没有找到内容" : "加载失败";
    const text = is404 && m.handle
      ? `没有找到 @${m.handle}。账号可能改名、设为受保护、尚未公开，或公开接口暂时没有收录；请确认 ID 是否正确。`
      : Core.friendlyError(err);
    const actions = [];
    if (m.retry) {
      actions.push(h("button.sl-tw__btn.sl-tw__btn--primary", { type: "button", onclick: m.retry }, SL.icon("refresh", "ico--sm"), "重试"));
    }
    if (m.handle) {
      actions.push(h("a.sl-tw__btn", Object.assign({}, extProps(`https://x.com/${m.handle}`)), SL.icon("external", "ico--sm"), "在 X 打开 @" + m.handle));
    }
    if (m.id) {
      actions.push(h("a.sl-tw__btn", Object.assign({}, extProps(`https://x.com/i/status/${m.id}`)), SL.icon("external", "ico--sm"), "在 X 打开推文"));
    }
    if (m.back) {
      actions.push(h("button.sl-tw__btn", { type: "button", onclick: m.back }, SL.icon("arrow-left", "ico--sm"), "返回"));
    }
    els.body.appendChild(renderStateBox("error", title, text, actions));
  }

  function renderSearchResults(res) {
    clearBody();
    updateSourceBadge(res.source);
    els.body.appendChild(h("div.sl-tw__viewbar", null,
      h("div.sl-tw__viewbar-left", null, h("span.sl-tw__viewtitle", null, "关键词搜索 · " + res.query))
    ));
    if (!res.posts || !res.posts.length) {
      els.body.appendChild(renderStateBox("empty", "没有搜到相关推文", "当前公开搜索结果为空，可以换个关键词再试。", []));
      return;
    }
    const list = h("div.sl-tw__list");
    res.posts.forEach((p) => list.appendChild(renderTweetCard(p, { clickable: true, limit: 300, onOpen: () => openDetail(p.id, false) })));
    els.body.appendChild(list);
  }

  /* ---------------------------------------------------------------------
   * 搜索动作
   * ------------------------------------------------------------------- */
  function selectQuery(q) {
    if (opts.onSelectQuery) opts.onSelectQuery(q);
    else search(q);
  }

  function renderBlockedView(handle) {
    const hd = cleanHandle(handle);
    clearBody();
    updateSourceBadge("fxtwitter");
    els.body.appendChild(h("div.sl-tw__viewbar", null,
      h("div.sl-tw__viewbar-left", null, h("span.sl-tw__viewtitle", null, "已拉黑 · @" + hd))
    ));
    els.body.appendChild(renderStateBox(
      "empty",
      "已拉黑 @" + hd,
      "这个账号在当前设备的黑名单里：不会去获取 TA 的头像、昵称和主页时间线，搜索也会被拦下。拉黑只影响这台设备，其他用户不受影响。",
      [
        h("button.sl-tw__btn.sl-tw__btn--primary", {
          type: "button",
          onclick: () => {
            toggleBlocked(hd);
            showToast("已解除拉黑 @" + hd, "success");
            loadTimeline(hd, { raw: "@" + hd });
          },
        }, SL.icon("lock", "ico--sm"), "解除拉黑并查看"),
      ]
    ));
  }

  async function loadTimeline(handle, options2) {
    const o = options2 || {};
    const hnd = Core.normalizeHandle(handle);
    if (isBlocked(hnd)) {
      seq += 1;
      abortCurrent();
      current = { raw: o.raw || "@" + hnd, parsed: { type: "profile", handle: hnd }, mode: "blocked", source: "fxtwitter" };
      renderBlockedView(hnd);
      return;
    }
    const raw = o.raw || current.raw || "@" + hnd;
    const mySeq = ++seq;
    const signal = abortCurrent();
    current = { raw: raw, parsed: { type: "profile", handle: hnd }, mode: "timeline", source: "fxtwitter" };
    renderLoading("timeline", "正在读取 @" + hnd + " 的公开时间线…");
    try {
      // 先等时间线本身：时间线结果里通常已带作者资料（author/profile），
      // 不再让可能抖动的资料接口拖住正文渲染；只有确实缺资料时才短暂补取。
      const data = await api.fetchTimeline(hnd, { signal, fresh: !!o.fresh });
      if (mySeq !== seq) return;
      let profile = data.profile || null;
      if (!profile) {
        const prof = await Promise.race([
          api.fetchProfile(hnd, { signal }).catch(() => null),
          new Promise((resolve) => setTimeout(() => resolve(null), 1800)),
        ]);
        if (mySeq !== seq) return;
        profile = prof || null;
      }
      timelineState = {
        handle: data.handle || hnd,
        profile: profile,
        posts: data.posts || [],
        nextCursor: data.nextCursor || "",
        source: data.source || "fxtwitter",
        partial: !!data.partial,
        notice: data.notice || "",
      };
      current = { raw: raw, parsed: { type: "profile", handle: hnd }, mode: "timeline", source: timelineState.source };
      renderTimelineView();
    } catch (err) {
      if (mySeq !== seq || (err && err.code === "ABORTED")) return;
      current.mode = "error";
      renderError(err, {
        handle: hnd,
        source: "fxtwitter",
        retry: () => loadTimeline(hnd, { fresh: true, raw: raw }),
      });
    }
  }

  async function openDetail(id, fromTimeline, options2) {
    const sid = String(id || "");
    const mySeq = ++seq;
    const signal = abortCurrent();
    const back = fromTimeline && timelineState ? () => renderTimelineView() : null;
    renderLoading("detail", "正在读取推文、线程与回复…");
    try {
      const res = await api.fetchStatus(sid, { signal });
      if (mySeq !== seq) return;
      detailState = {
        id: sid,
        res: res,
        replies: (res.replies || []).slice(),
        cursor: res.cursor || "",
        back: back,
      };
      current = { raw: current.raw || "@" + sid, parsed: { type: "status", id: sid }, mode: "detail", source: res.source, id: sid };
      renderDetailView();
    } catch (err) {
      if (mySeq !== seq || (err && err.code === "ABORTED")) return;
      current.mode = "error";
      renderError(err, {
        id: sid,
        source: "fxtwitter",
        retry: () => openDetail(sid, fromTimeline),
        back: back,
      });
    }
  }

  async function search(rawInput) {
    const raw = Core.cleanInput(rawInput);
    if (!raw) {
      renderIdle();
      return;
    }
    const parsed = Core.parseInput(raw);
    current.raw = raw;
    current.parsed = parsed;
    if (parsed.handle && isBlocked(parsed.handle)) {
      seq += 1;
      abortCurrent();
      current = { raw: raw, parsed: parsed, mode: "blocked", source: "fxtwitter" };
      renderBlockedView(parsed.handle);
      return;
    }
    if (parsed.type === "status") {
      loadDetailFromParse(parsed, raw);
      return;
    }
    if (parsed.type === "profile") {
      loadTimeline(parsed.handle, { raw: raw });
      return;
    }
    if (parsed.type === "keyword") {
      const mySeq = ++seq;
      abortCurrent();
      renderLoading("search", "正在检查公开搜索能力…");
      try {
        const res = await api.search(parsed.query);
        if (mySeq !== seq) return;
        current.mode = "search";
        current.source = res.source;
        if (res.disabled) {
          renderKeywordNotice(parsed.query);
        } else {
          renderSearchResults(res);
        }
      } catch (err) {
        if (mySeq !== seq || (err && err.code === "ABORTED")) return;
        if (err && err.code === "SEARCH_DISABLED") {
          current.mode = "keyword-notice";
          renderKeywordNotice(parsed.query);
        } else {
          current.mode = "error";
          renderError(err, { retry: () => search(raw) });
        }
      }
      return;
    }
    renderIdle();
  }

  function loadDetailFromParse(parsed, raw) {
    const mySeq = ++seq;
    const signal = abortCurrent();
    renderLoading("detail", "正在读取推文、线程与回复…");
    api.fetchStatus(parsed.id, { signal }).then((res) => {
      if (mySeq !== seq) return;
      detailState = { id: parsed.id, res: res, replies: (res.replies || []).slice(), cursor: res.cursor || "", back: null };
      current = { raw: raw, parsed: parsed, mode: "detail", source: res.source, id: parsed.id };
      renderDetailView();
    }).catch((err) => {
      if (mySeq !== seq || (err && err.code === "ABORTED")) return;
      current.mode = "error";
      renderError(err, { id: parsed.id, source: "fxtwitter", retry: () => loadDetailFromParse(parsed, raw) });
    });
  }

  /* ---------------------------------------------------------------------
   * 设置弹窗：集中修改镜像地址、超时、限速、图片代理等
   * ------------------------------------------------------------------- */
  function openSettings() {
    if (!SL.layer || !SL.layer.open) {
      showToast("当前页面不支持设置弹窗", "error");
      return;
    }
    const cfg = api.getConfig();
    const field = (labelText, inputEl, hintText) =>
      h("div.sl-tw-set__field", null,
        h("label", null, labelText),
        inputEl,
        hintText ? h("small", null, hintText) : null
      );
    const mkText = (value, placeholder) => h("input", { type: "text", value: value || "", placeholder: placeholder || "", spellcheck: "false", autocomplete: "off" });
    const mkNum = (value, min, max, step) => {
      const input = h("input", { type: "number", value: String(value), min: String(min), max: String(max), step: String(step || 1) });
      return input;
    };
    const fxInput = mkText(cfg.FX_BASE_URL, "https://api.fxtwitter.com");
    const xmdInput = mkText(cfg.XMD_BASE_URL, "https://mdfromx.com");
    const timeoutInput = mkNum(cfg.timeoutMs, 1000, 60000, 500);
    const concurrencyInput = mkNum(cfg.rateLimit.concurrency, 1, 2, 1);
    const intervalInput = mkNum(cfg.rateLimit.minIntervalMs, 0, 10000, 100);
    const imageProxyInput = mkText(cfg.imageProxy, "https://wsrv.nl/?url={url}");
    const proxyInput = mkText(cfg.proxy, "可选：https://proxy.example/?url={url}");
    const handleInput = mkText(cfg.defaultHandle, "SI_LONG_NN09");
    const xlInput = mkText(cfg.XLOOKUP_BASE_URL, "https://x-lookup.mynameistito.com");
    const vxInput = mkText(cfg.VX_BASE_URL, "https://api.vxtwitter.com");
    const persistentInput = h("input", { type: "checkbox" });
    persistentInput.checked = cfg.persistentCache !== false;
    const errEl = h("div.sl-tw-set__err", { role: "alert" });
    const clearBtn = h("button.btn.btn--ghost.btn--sm", {
      type: "button",
      onclick: () => {
        try { api.clearCache(); } catch (_e) {}
        followingState.profiles = {};
        followingState.pending = {};
        followingState.queue = [];
        Promise.resolve()
          .then(() => api.clearPersistentCache())
          .then(() => new Promise((r) => setTimeout(r, 900)))
          .then(() => api.clearPersistentCache())
          .then(() => showToast("已清除本地永久缓存（我的关注与收藏列表保留）", "success"))
          .catch(() => showToast("清除本地缓存失败，请稍后重试", "error"));
      },
    }, SL.icon("close", "ico--sm"), "清除本地永久缓存");

    const body = h("div.sl-tw-set__body", null,
      field("fxtwitter 主数据源（FX_BASE_URL）", fxInput, "默认 https://api.fxtwitter.com，可换成兼容 fxtwitter v2 的镜像/自建地址，末尾不要带 /。"),
      field("备用公开源 2（XMD_BASE_URL）", xmdInput, "默认 https://mdfromx.com；主时间线异常时自动兜底，留空可关闭。"),
      field("备用公开源 3（XLOOKUP_BASE_URL）", xlInput, "默认 https://x-lookup.mynameistito.com；带缓存的中转源，留空可关闭。"),
      field("备用公开源 4（VX_BASE_URL）", vxInput, "默认 https://api.vxtwitter.com；单帖与作者资料兜底，留空可关闭。"),
      h("label.sl-tw-set__check", null,
        persistentInput,
        h("span", null, "永久缓存（默认开启）：作者头像、ID、名字、主页时间线和收藏读取结果永久保存在本机，除非手动清除"),
      ),
      h("div.sl-tw-set__row", null, clearBtn,
        h("small", null, "清除后不会影响「我的关注列表」「我的收藏」里保存的名单与链接。")
      ),
      h("div.sl-tw-set__grid", null,
        field("请求超时（毫秒）", timeoutInput, "默认 10000，即 10 秒。"),
        field("最大并发（1~2）", concurrencyInput, "默认 2，不会超过 2。"),
        field("请求间隔（毫秒）", intervalInput, "默认 1000，两次请求至少间隔 1 秒。"),
        field("默认搜索的 @ID", handleInput, "切换到「推特」时自动搜索的账号，不需要写 @。")
      ),
      field("图片代理模板（可选，可为空）", imageProxyInput, "用于 pbs.twimg.com 直连不了时显示/下载图片；{url} 会被替换成编码后的图片地址。"),
      field("API 代理模板（可选，可为空）", proxyInput, "默认直连、不依赖加速器；只有需要自建代理时才填写，格式同上。"),
      errEl
    );

    const handle = SL.layer.open({
      id: "sl-tw-settings",
      variant: "modal",
      group: "panel",
      panel: h("div.panel.sl-tw-set", { role: "dialog", "aria-label": "推特数据源设置" },
        h("div.sl-tw-set__head", null,
          h("div", null,
            h("h3", null, "推特数据源设置"),
            h("p", null, "只读公开内容，不发送 Cookie，不用官方 API Key。设置保存在本机浏览器，保存后会清空推特缓存。")
          ),
          h("button.btn.btn--ghost.btn--sm", { type: "button", "aria-label": "关闭设置", onclick: () => handle.close() }, SL.icon("close", "ico--sm"))
        ),
        body,
        h("div.sl-tw-set__foot", null,
          h("button.btn.btn--ghost.btn--sm", {
            type: "button",
            onclick: () => {
              api.resetUserConfig();
              handle.close();
              updateSourceBadge("fxtwitter");
              showToast("已恢复默认数据源设置", "success");
              if (current.raw) search(current.raw);
              else renderIdle();
            },
          }, "恢复默认"),
          h("div.sl-tw-set__foot-right", null,
            h("button.btn.btn--sm", { type: "button", onclick: () => handle.close() }, "取消"),
            h("button.btn.btn--primary.btn--sm", {
              type: "button",
              onclick: () => {
                const cleanUrl = (v) => v.trim().replace(/\/+$/, "");
                const fx = cleanUrl(fxInput.value);
                const xmd = cleanUrl(xmdInput.value);
                const xl = cleanUrl(xlInput.value);
                const vx = cleanUrl(vxInput.value);
                if (!fx) {
                  errEl.textContent = "fxtwitter 主数据源不能为空。";
                  fxInput.focus();
                  return;
                }
                if (!/^https?:\/\//i.test(fx)) {
                  errEl.textContent = "主数据源地址需要以 http:// 或 https:// 开头。";
                  fxInput.focus();
                  return;
                }
                if (xmd && !/^https?:\/\//i.test(xmd)) {
                  errEl.textContent = "备用公开源地址需要以 http:// 或 https:// 开头，或者留空。";
                  xmdInput.focus();
                  return;
                }
                if (xl && !/^https?:\/\//i.test(xl)) {
                  errEl.textContent = "备用公开源 3 的地址需要以 http:// 或 https:// 开头，或者留空。";
                  xlInput.focus();
                  return;
                }
                if (vx && !/^https?:\/\//i.test(vx)) {
                  errEl.textContent = "备用公开源 4 的地址需要以 http:// 或 https:// 开头，或者留空。";
                  vxInput.focus();
                  return;
                }
                const imageProxy = imageProxyInput.value.trim();
                if (imageProxy && !/^https?:\/\//i.test(imageProxy)) {
                  errEl.textContent = "图片代理需要以 http:// 或 https:// 开头，或者留空。";
                  imageProxyInput.focus();
                  return;
                }
                const proxy = proxyInput.value.trim();
                if (proxy && !/^https?:\/\//i.test(proxy)) {
                  errEl.textContent = "API 代理需要以 http:// 或 https:// 开头，或者留空。";
                  proxyInput.focus();
                  return;
                }
                const timeoutMs = Number(timeoutInput.value);
                const concurrency = Number(concurrencyInput.value);
                const minIntervalMs = Number(intervalInput.value);
                if (!Number.isFinite(timeoutMs) || timeoutMs < 1000 || timeoutMs > 60000) {
                  errEl.textContent = "超时时间需要在 1000~60000 毫秒之间。";
                  timeoutInput.focus();
                  return;
                }
                if (!Number.isFinite(concurrency) || concurrency < 1 || concurrency > 2) {
                  errEl.textContent = "并发数只能是 1 或 2。";
                  concurrencyInput.focus();
                  return;
                }
                if (!Number.isFinite(minIntervalMs) || minIntervalMs < 0 || minIntervalMs > 10000) {
                  errEl.textContent = "请求间隔需要在 0~10000 毫秒之间。";
                  intervalInput.focus();
                  return;
                }
                const defaultHandle = handleInput.value.trim().replace(/^@+/, "");
                if (!/^[A-Za-z0-9_]{1,15}$/.test(defaultHandle)) {
                  errEl.textContent = "默认 @ID 只能包含字母、数字和下划线，长度 1~15。";
                  handleInput.focus();
                  return;
                }
                api.saveUserConfig({
                  FX_BASE_URL: fx,
                  XMD_BASE_URL: xmd,
                  XLOOKUP_BASE_URL: xl,
                  VX_BASE_URL: vx,
                  timeoutMs: timeoutMs,
                  rateLimit: Object.assign({}, cfg.rateLimit, { concurrency: concurrency, minIntervalMs: minIntervalMs }),
                  imageProxy: imageProxy,
                  proxy: proxy,
                  defaultHandle: defaultHandle,
                  persistentCache: !!persistentInput.checked,
                });
                handle.close();
                updateSourceBadge("fxtwitter");
                refreshDefaultBadge();
                showToast("设置已保存（永久缓存里的头像和时间线会保留）", "success");
                if (current.raw) search(current.raw);
                else renderIdle();
              },
            }, "保存设置")
          )
        )
      ),
    });
  }

  /* ---------------------------------------------------------------------
   * 挂载与对外接口
   * ------------------------------------------------------------------- */
  function mount(host, options2) {
    if (!host) return;
    if (mounted && hostEl !== host) {
      // 重新挂载到新宿主
      mounted = false;
      hostEl = null;
    }
    opts = options2 || {};
    hostEl = host;
    const root = h("section.sl-tw", { "aria-label": "推特只读查看器" });
    const mark = h("div.sl-tw__mark", null, "X");
    const title = h("h3.sl-tw__title", null, "推特只读查看器");
    const sourceBadge = h("span.sl-tw__badge.sl-tw__badge--accent", null, "数据源：fxtwitter");
    const subBadges = h("div.sl-tw__sub-badges", null,
      h("span.sl-tw__badge", null, SL.icon("lock", "ico--sm"), "只读"),
      h("span.sl-tw__badge", null, SL.icon("shield", "ico--sm"), "匿名"),
      sourceBadge
    );
    const headActions = h("div.sl-tw__head-actions", null,
      h("button.sl-tw__btn", { type: "button", title: "数据源与限速设置", onclick: () => openSettings() }, SL.icon("sliders", "ico--sm"), "设置"),
      h("button.sl-tw__btn", { type: "button", title: "返回首页搜索", onclick: () => { if (opts.onBack) opts.onBack(); } }, SL.icon("arrow-left", "ico--sm"), "返回")
    );
    const head = h("header.sl-tw__head", null,
      h("div.sl-tw__brand", null, mark, h("div.sl-tw__brandtext", null, title, subBadges)),
      headActions
    );
    const defaultHandle = api.getConfig().defaultHandle || "SI_LONG_NN09";
    const defaultLabel = h("span", null, "默认 @" + defaultHandle);
    const defaultBtn = h("button.sl-tw__badge.sl-tw__badge--accent.sl-tw__default-btn", {
      type: "button",
      title: "回到 @" + defaultHandle + " 的主页时间线",
      "aria-label": "回到 @" + defaultHandle + " 的主页时间线",
      onclick: () => {
        const hd = api.getConfig().defaultHandle || "SI_LONG_NN09";
        toggleFollowing(false);
        selectQuery("@" + hd);
      },
    }, SL.icon("users", "ico--sm"), defaultLabel);
    const followCfg = readFollowingConfig();
    const followCount = h("span.sl-tw__follow-count", null, String(followCfg.authors.length));
    const followToggle = h("button.sl-tw__badge.sl-tw__follow-toggle", {
      type: "button",
      "aria-expanded": "false",
      title: "打开 " + followCfg.title,
      dataset: { mode: "file" },
      onclick: () => toggleFollowing(undefined, "file"),
    },
      SL.icon("users", "ico--sm"),
      h("span", null, followCfg.title),
      followCount
    );
    const myFollowCount = h("span.sl-tw__follow-count", null, String(readMyFollowing().length));
    const myFollowToggle = h("button.sl-tw__badge.sl-tw__follow-toggle", {
      type: "button",
      "aria-expanded": "false",
      title: "我的关注列表（本机保存）",
      dataset: { mode: "mine" },
      onclick: () => toggleFollowing(undefined, "mine"),
    }, SL.icon("users", "ico--sm"), h("span", null, "我的关注列表"), myFollowCount);
    const favBadgeCount = h("span.sl-tw__follow-count", null, String(readFavorites().length));
    const favToggle = h("button.sl-tw__badge.sl-tw__follow-toggle", {
      type: "button",
      "aria-expanded": "false",
      title: "我的收藏（本机保存）",
      dataset: { mode: "fav" },
      onclick: () => toggleFollowing(undefined, "fav"),
    }, SL.icon("heart", "ico--sm"), h("span", null, "我的收藏"), favBadgeCount);
    const meta = h("div.sl-tw__meta", null,
      defaultBtn,
      followToggle,
      myFollowToggle,
      favToggle,
      h("span.sl-tw__hint", null, "支持：推文链接 / @ID / 作者名")
    );
    const followingPanel = h("section.sl-tw__following", { hidden: true, "aria-label": followCfg.title });
    const body = h("div.sl-tw__body", { "aria-live": "polite" });
    const viewInfo = h("span", null, "");
    const footer = h("footer.sl-tw__footer", null,
      viewInfo,
      "只读公开内容，不保存登录信息、不绕过受保护内容；数据来自 fxtwitter 公开接口及备用公开源，图片代理仅用于显示/下载兜底。"
    );
    root.append(head, meta, followingPanel, body, footer);
    // 避免 viewInfo 与说明文字粘在一起
    footer.replaceChildren(
      h("span", { class: "sl-tw__sub", style: "display:block;margin-bottom:2px" }, "内容版权归原作者所有 · 仅作匿名只读查看"),
      document.createTextNode("数据按顺序来自 fxtwitter → x-md → x-lookup → vxtwitter 公开接口；不发送 Cookie、不用官方 API Key、不绕过受保护内容。")
    );
    host.replaceChildren(root);
    els = {
      root, body, sourceBadge, viewInfo: null, followingPanel,
      followToggle, myFollowToggle, favToggle, defaultBtn, defaultLabel,
      followCount, myFollowCount, favCount: favBadgeCount,
    };
    followingState.open = false;
    followingState.gridEl = null;
    followingState.cardRefs = {};
    followingState.paused = true;
    followingState.queue = [];
    if (followingState.io) {
      try { followingState.io.disconnect(); } catch (_e) {}
      followingState.io = null;
    }
    syncFollowingButtons();
    mounted = true;
    renderIdle();
    ensureFollowingScript(() => {
      if (!els) return;
      try {
        const cfgNow = readFollowingConfig();
        if (els.followToggle) {
          els.followToggle.title = "打开 " + cfgNow.title;
          const nameEl = els.followToggle.querySelector("span");
          if (nameEl) nameEl.textContent = cfgNow.title;
        }
        if (els.followingPanel) els.followingPanel.setAttribute("aria-label", cfgNow.title);
        syncFollowingButtons();
        if (followingState.open && followingState.mode === "file") renderFollowingPanel();
      } catch (_e) {}
    });
  }

  const UI = {
    mount,
    activate(params) {
      const p = params || {};
      if (!mounted) return;
      if (hostEl) hostEl.hidden = false;
      const q = p.query || "";
      if (p.auto && q) search(q);
      else if (!q) renderIdle();
    },
    deactivate() {
      seq += 1;
      if (abortCtrl) {
        try { abortCtrl.abort(); } catch (_e) {}
        abortCtrl = null;
      }
      closeMediaLightbox();
      if (followingState.open) toggleFollowing(false);
      if (hostEl) hostEl.hidden = true;
    },
    search,
    reset() {
      seq += 1;
      if (abortCtrl) {
        try { abortCtrl.abort(); } catch (_e) {}
      }
      closeMediaLightbox();
      current = { raw: "", parsed: null, mode: "idle", source: "" };
      timelineState = null;
      detailState = null;
      renderIdle();
    },
    isMounted() { return mounted; },
    getCurrent() { return current; },
    _els: () => els,
    _followingState: () => followingState,
  };
  SL.twitterUI = UI;
  SL.twitter = api;
})();
