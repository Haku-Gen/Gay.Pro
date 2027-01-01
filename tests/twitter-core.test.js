/*
 * 推特只读查看器 · 核心层单元测试
 * 运行：node --test tests/twitter-core.test.js
 * 无第三方依赖，使用 Node 22 内置 test runner；所有网络请求都用 mock fetch。
 */
const test = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const Core = require("../js/twitter-core.js");

const ROOT = path.resolve(__dirname, "..");

function jsonResponse(data, status, headers) {
  const code = status === undefined ? 200 : status;
  const text = JSON.stringify(data === undefined ? {} : data);
  const hdrs = headers || {};
  return {
    ok: code >= 200 && code < 300,
    status: code,
    headers: { get: (k) => hdrs[String(k).toLowerCase()] ?? null },
    text: async () => text,
  };
}

function post(id, handle, extra) {
  return Object.assign(
    {
      type: "status",
      id: String(id),
      url: `https://x.com/${handle}/status/${id}`,
      text: `post ${id} by ${handle}`,
      author: { screen_name: handle, name: handle, id: "100" },
      created_at: "2027-01-01T08:00:00Z",
      likes: 3,
      replies: 1,
      reposts: 2,
      views: 10,
    },
    extra || {}
  );
}

function profile(handle) {
  return { screen_name: handle, name: handle + " name", id: "100", description: "bio", followers: 5 };
}

function makeAPI(handler, overrides) {
  const clock = { t: 1_000_000 };
  const calls = [];
  const opts = Object.assign(
    {
      fetch: async (url, init) => {
        calls.push(String(url));
        const result = await handler(String(url), init, calls.length);
        if (result && typeof result.then === "function") return result;
        return result;
      },
      storage: null,
      sleep: async () => {},
      now: () => clock.t,
      random: () => 0.5,
      config: Object.assign(
        {
          FX_BASE_URL: "https://api.fxtwitter.com",
          XMD_BASE_URL: "https://mdfromx.com",
          timeoutMs: 10000,
          rateLimit: { concurrency: 2, minIntervalMs: 0, maxRetries: 2, retryBaseDelayMs: 1, retryMaxDelayMs: 5 },
          cache: { statusTtlMs: 600000, timelineTtlMs: 300000, maxEntries: 20 },
        },
        (overrides && overrides.config) || {}
      ),
    },
    overrides && overrides.api ? overrides.api : {}
  );
  const api = Core.createAPI(opts);
  return { api, calls, clock };
}

/* ------------------------------------------------------------------ */
/* 解析层                                                              */
/* ------------------------------------------------------------------ */
test("parseInput：x.com 链接 + 追踪参数 → 单帖，并清洗 url", () => {
  const p = Core.parseInput("https://x.com/jack/status/2137710239608942991?s=20&t=abc123");
  assert.equal(p.type, "status");
  assert.equal(p.id, "2137710239608942991");
  assert.equal(p.handle, "jack");
  assert.equal(p.url, "https://x.com/jack/status/2137710239608942991");
});

test("parseInput：mobile.twitter.com / i/status / www.x.com / 分享文本", () => {
  for (const raw of [
    "https://mobile.twitter.com/i/status/12345?s=20&t=x",
    "https://twitter.com/i/web/status/12345?ref=foo",
    "www.x.com/jack/status/12345?t=abc",
    "看看这条 https://x.com/jack/status/12345?s=20 不错",
  ]) {
    const p = Core.parseInput(raw);
    assert.equal(p.type, "status", raw);
    assert.equal(p.id, "12345", raw);
  }
  const p = Core.parseInput("https://mobile.twitter.com/i/status/12345?s=20&t=x");
  assert.equal(p.handle, "");
  assert.equal(p.url, "https://x.com/i/status/12345");
});

test("parseInput：@handle、纯 ID、作者主页链接 → 作者时间线；其他文本 → 关键词", () => {
  assert.deepEqual(
    { type: Core.parseInput("@NASA").type, handle: Core.parseInput("@NASA").handle },
    { type: "profile", handle: "NASA" }
  );
  assert.equal(Core.parseInput("SI_LONG_NN09").type, "profile");
  const link = Core.parseInput("https://x.com/jack?s=20");
  assert.equal(link.type, "profile");
  assert.equal(link.handle, "jack");
  const kw = Core.parseInput("开放AI 新闻");
  assert.equal(kw.type, "keyword");
  assert.equal(kw.query, "开放AI 新闻");
});

test("normalizeMedia / pickBestVideoUrl：图片 + 视频优先 H.264 MP4 高码率", () => {
  const media = {
    all: [
      { type: "photo", id: "p1", url: "https://pbs.twimg.com/media/a.jpg?name=orig", width: 100, height: 200 },
      {
        type: "video",
        id: "v1",
        thumbnail_url: "https://pbs.twimg.com/thumb.jpg",
        formats: [
          { url: "https://video.twimg.com/x.m3u8", container: "m3u8" },
          { url: "https://video.twimg.com/hevc.mp4", container: "mp4", codec: "hevc", bitrate: 5000 },
          { url: "https://video.twimg.com/h264-low.mp4", container: "mp4", codec: "avc1", bitrate: 1000 },
          { url: "https://video.twimg.com/h264-high.mp4", container: "mp4", codec: "avc1", bitrate: 3000 },
        ],
      },
    ],
  };
  const out = Core.normalizeMedia(media);
  assert.equal(out.items.length, 2);
  assert.equal(out.items[0].type, "photo");
  assert.equal(out.items[1].type, "video");
  assert.equal(out.items[1].url, "https://video.twimg.com/h264-high.mp4");
  assert.equal(
    Core.pickBestVideoUrl({
      formats: [
        { url: "https://video.twimg.com/a.m3u8", container: "m3u8" },
        { url: "https://video.twimg.com/b.mp4", container: "mp4", bitrate: 100 },
      ],
    }),
    "https://video.twimg.com/b.mp4"
  );
  assert.equal(Core.pickBestVideoUrl({ formats: [{ url: "https://video.twimg.com/a.m3u8" }] }), "");
});

/* ------------------------------------------------------------------ */
/* 单帖 + 缓存 + 错误处理                                              */
/* ------------------------------------------------------------------ */
test("单帖：conversation 返回焦点帖、thread、replies、cursor，并命中本地缓存", async () => {
  const { api, calls, clock } = makeAPI(
    () =>
      jsonResponse({
        status: post(20, "jack"),
        thread: [post(19, "jack")],
        replies: [post(201, "alice"), post(202, "bob")],
        cursor: { bottom: "next-cursor" },
      }),
    {}
  );
  const r1 = await api.fetchStatus("20");
  assert.equal(r1.status.id, "20");
  assert.equal(r1.thread.length, 1);
  assert.equal(r1.replies.length, 2);
  assert.equal(r1.cursor, "next-cursor");
  assert.equal(r1.source, "fxtwitter");
  assert.equal(calls.length, 1);

  const r2 = await api.fetchStatus("20");
  assert.equal(r2.status.id, "20");
  assert.equal(calls.length, 1, "10 分钟内再次打开应命中缓存，不再请求");
  assert.equal(api._debug.cacheHits, 1);

  clock.t += 10 * 60 * 1000 + 1;
  await api.fetchStatus("20");
  assert.equal(calls.length, 2, "超过 10 分钟缓存过期后重新请求");
});

test("单帖：404 时返回 NOT_FOUND 且错误信息可读", async () => {
  const { api, calls } = makeAPI((url) => {
    if (url.includes("/2/conversation/999")) return jsonResponse({ code: 404, message: "not found" }, 404);
    if (url.includes("/2/status/999")) return jsonResponse({ code: 404, message: "not found" }, 404);
    if (url.includes("mdfromx.com")) return jsonResponse({ title: "Not found" }, 404);
    throw new Error("unexpected url " + url);
  });
  await assert.rejects(
    api.fetchStatus("999"),
    (err) => err.code === "NOT_FOUND" && err.status === 404 && /没有找到/.test(err.message)
  );
  assert.ok(calls.length >= 2);
  assert.equal(api.friendlyError({ code: "NOT_FOUND", status: 404 }).includes("没有找到"), true);
});

test("重试：429 指数退避后再成功，且 debugStats 记录重试", async () => {
  let attempts = 0;
  const { api, calls } = makeAPI((url) => {
    if (url.includes("/2/conversation/77")) {
      attempts += 1;
      if (attempts === 1) return jsonResponse({ code: 429, message: "rate limited" }, 429, { "retry-after": "0" });
      return jsonResponse({ status: post(77, "jack"), thread: [], replies: [], cursor: {} });
    }
    throw new Error("unexpected " + url);
  });
  const r = await api.fetchStatus("77");
  assert.equal(r.status.id, "77");
  assert.equal(attempts, 2);
  assert.equal(calls.length, 2);
  assert.equal(api._debug.retries, 1);
});

/* ------------------------------------------------------------------ */
/* 时间线：过滤混合推荐流 / 备用源 / 媒体兜底                          */
/* ------------------------------------------------------------------ */
test("时间线：主接口返回混合推荐流时只保留本人帖子并如实标注", async () => {
  const { api, calls } = makeAPI((url) => {
    if (url.includes("/2/profile/NASA/statuses")) {
      return jsonResponse({
        code: 200,
        results: [
          post(1, "NASA"),
          post(2, "NASA"),
          post(3, "NASA"),
          post(4, "elonmusk"),
          post(5, "someone_else"),
        ],
        cursor: { bottom: "c1" },
      });
    }
    if (url.includes("mdfromx.com")) return jsonResponse({ title: "unavailable" }, 503);
    throw new Error("unexpected " + url);
  });
  const res = await api.fetchTimeline("NASA");
  assert.equal(res.source, "fxtwitter");
  assert.equal(res.posts.length, 3);
  assert.ok(res.posts.every((p) => p.author.handle === "NASA"));
  assert.equal(res.partial, true);
  assert.match(res.notice, /过滤/);
  assert.ok(calls.some((u) => u.includes("/2/profile/NASA/statuses")));
});

test("时间线：主接口 500 时自动用备用公开源 x-md，且全部为原作者帖子", async () => {
  const { api, calls, clock } = makeAPI((url) => {
    if (url.includes("/2/profile/jack/statuses")) return jsonResponse({ code: 500, message: "upstream" }, 500);
    if (url.includes("mdfromx.com/api/v1/profiles/jack")) {
      return jsonResponse({
        profile: profile("jack"),
        posts: [post(11, "jack"), post(12, "jack"), post(13, "jack")],
        nextCursor: "",
      });
    }
    if (url.includes("/2/profile/jack")) return jsonResponse({ user: profile("jack") });
    throw new Error("unexpected " + url);
  });
  const res = await api.fetchTimeline("jack");
  assert.equal(res.source, "x-md");
  assert.equal(res.posts.length, 3);
  assert.ok(res.posts.every((p) => p.author.handle === "jack"));
  assert.match(res.notice, /备用公开源/);
  const n = calls.length;
  await api.fetchTimeline("jack");
  assert.equal(calls.length, n, "5 分钟内命中时间线缓存");
  clock.t += 5 * 60 * 1000 + 1;
  await api.fetchTimeline("jack");
  assert.ok(calls.length > n, "超过 5 分钟重新请求");
});

test("时间线：主接口和备用源都 404 但资料接口存在 → 用媒体/文章兜底，不误报不存在", async () => {
  const { api } = makeAPI((url) => {
    if (url.includes("/2/profile/NASA/statuses")) return jsonResponse({ code: 404 }, 404);
    if (url.includes("mdfromx.com/api/v1/profiles/NASA")) return jsonResponse({ title: "Not found" }, 404);
    if (url.endsWith("/2/profile/NASA")) return jsonResponse({ user: profile("NASA") });
    if (url.includes("/2/profile/NASA/media")) return jsonResponse({ results: [post(51, "NASA"), post(52, "other")] });
    if (url.includes("/2/profile/NASA/articles")) return jsonResponse({ results: [] });
    throw new Error("unexpected " + url);
  });
  const res = await api.fetchTimeline("NASA");
  assert.equal(res.source, "fxtwitter-media");
  assert.equal(res.posts.length, 1);
  assert.equal(res.posts[0].author.handle, "NASA");
  assert.equal(res.partial, true);
  assert.match(res.notice, /媒体帖|备用/);
});

test("时间线：主接口 500 + 备用源 503 + 媒体接口首次 404 抖动 → 自动重试媒体接口后恢复", async () => {
  let mediaCalls = 0;
  const { api, calls } = makeAPI((url) => {
    if (url.includes("/2/profile/silong/statuses")) return jsonResponse({ code: 500, message: "upstream" }, 500);
    if (url.includes("mdfromx.com")) return jsonResponse({ title: "unavailable" }, 503);
    if (url.includes("/2/profile/silong/media")) {
      mediaCalls += 1;
      if (mediaCalls === 1) return jsonResponse({ code: 404, message: "edge miss" }, 404);
      return jsonResponse({ results: [post(61, "silong"), post(62, "other")], cursor: { bottom: "media-c1" } });
    }
    if (url.endsWith("/2/profile/silong")) return jsonResponse({ user: profile("silong") });
    throw new Error("unexpected " + url);
  });
  const res = await api.fetchTimeline("silong");
  assert.equal(res.source, "fxtwitter-media");
  assert.equal(res.posts.length, 1);
  assert.equal(res.posts[0].id, "61");
  assert.equal(res.nextCursor, "media-c1");
  assert.equal(mediaCalls, 2, "媒体接口 404 抖动应重试一次后成功");
  assert.ok(api._debug.retries >= 1);
  assert.ok(calls.some((u) => u.includes("/2/profile/silong/media")));
});

test("时间线：所有时间线源失败但资料接口正常 → 报 UPSTREAM，不误报账号不存在", async () => {
  const { api } = makeAPI((url) => {
    if (url.includes("/2/profile/silong/statuses")) return jsonResponse({ code: 500 }, 500);
    if (url.includes("mdfromx.com")) return jsonResponse({ title: "unavailable" }, 503);
    if (url.includes("/2/profile/silong/media")) return jsonResponse({ code: 404 }, 404);
    if (url.includes("/2/profile/silong/articles")) return jsonResponse({ results: [] });
    if (url.endsWith("/2/profile/silong")) return jsonResponse({ user: profile("silong") });
    throw new Error("unexpected " + url);
  });
  await assert.rejects(
    api.fetchTimeline("silong"),
    (err) => err.code === "UPSTREAM" && err.status !== 404 && !/没有找到/.test(err.message)
  );
});

test("时间线：媒体兜底的加载更多用同一 cursor 继续取媒体页", async () => {
  const { api, calls } = makeAPI((url) => {
    if (url.includes("/statuses")) return jsonResponse({ code: 500 }, 500);
    if (url.includes("mdfromx.com")) return jsonResponse({ title: "unavailable" }, 503);
    if (url.includes("/2/profile/silong/media") && url.includes("cursor=media-c1")) {
      return jsonResponse({ results: [post(70, "silong"), post(71, "silong")], cursor: { bottom: "media-c2" } });
    }
    if (url.includes("/2/profile/silong/media")) {
      return jsonResponse({ results: [post(69, "silong")], cursor: { bottom: "media-c1" } });
    }
    if (url.endsWith("/2/profile/silong")) return jsonResponse({ user: profile("silong") });
    throw new Error("unexpected " + url);
  });
  await api.fetchTimeline("silong");
  const more = await api.fetchTimeline("silong", { cursor: "media-c1" });
  assert.equal(more.posts.length, 2);
  assert.equal(more.nextCursor, "media-c2");
  assert.ok(calls.some((u) => u.includes("/media") && u.includes("cursor=media-c1")));
});

test("资料接口：偶发 404 时自动重试，关注列表仍能读到名字与头像", async () => {
  let tries = 0;
  const { api } = makeAPI((url) => {
    if (url.endsWith("/2/profile/NaOH2778")) {
      tries += 1;
      if (tries === 1) return jsonResponse({ code: 404 }, 404);
      return jsonResponse({ user: Object.assign(profile("NaOH2778"), { name: "氢氧化钠（哈气版）" }) });
    }
    throw new Error("unexpected " + url);
  });
  const prof = await api.fetchProfile("NaOH2778");
  assert.equal(prof.name, "氢氧化钠（哈气版）");
  assert.equal(tries, 2);
});

test("资料接口：主接口 404 + 备用资料接口 503 时，用最新媒体帖作者资料兜底（关注列表有头像昵称）", async () => {
  const { api, calls } = makeAPI((url) => {
    if (url.endsWith("/2/profile/NaOH2778")) return jsonResponse({ code: 404 }, 404);
    if (url.includes("mdfromx.com/api/v1/profiles/NaOH2778")) return jsonResponse({ title: "unavailable" }, 503);
    if (url.includes("/2/profile/NaOH2778/media")) {
      return jsonResponse({ results: [Object.assign(post(1, "NaOH2778"), {
        author: Object.assign(profile("NaOH2778"), { name: "氢氧化钠（哈气版）", avatar_url: "https://pbs.twimg.com/a_normal.jpg" }),
      })] });
    }
    throw new Error("unexpected " + url);
  });
  const prof = await api.fetchProfile("NaOH2778");
  assert.equal(prof.handle, "NaOH2778");
  assert.equal(prof.name, "氢氧化钠（哈气版）");
  assert.match(prof.avatar, /a_normal\.jpg/);
  assert.ok(calls.some((u) => u.includes("/profile/NaOH2778/media?count=1")));
});

test("资料接口：fxtwitter 资料 404 时，备用公开源 x-md 资料仍可返回名字头像", async () => {
  const { api } = makeAPI((url) => {
    if (url.endsWith("/2/profile/NaOH2778")) return jsonResponse({ code: 404 }, 404);
    if (url.includes("mdfromx.com/api/v1/profiles/NaOH2778")) {
      return jsonResponse({ profile: Object.assign(profile("NaOH2778"), { name: "氢氧化钠（哈气版）", avatar_url: "https://pbs.twimg.com/a_normal.jpg" }) });
    }
    throw new Error("unexpected " + url);
  });
  const prof = await api.fetchProfile("NaOH2778");
  assert.equal(prof.name, "氢氧化钠（哈气版）");
  assert.equal(prof.handle, "NaOH2778");
});

test("缓存兜底：超过 5 分钟且公开源全部失败时，用上次成功的时间线兜底并如实提示", async () => {
  let offline = false;
  const { api, clock } = makeAPI((url) => {
    if (url.includes("/2/profile/silong/statuses")) {
      if (offline) return jsonResponse({ code: 500 }, 500);
      return jsonResponse({ results: [post(81, "silong"), post(82, "silong"), post(83, "silong")], cursor: { bottom: "" } });
    }
    if (url.includes("mdfromx.com")) return jsonResponse({ title: "unavailable" }, 503);
    if (url.includes("/2/profile/silong/media")) return jsonResponse({ code: 404 }, 404);
    if (url.includes("/2/profile/silong/articles")) return jsonResponse({ results: [] });
    if (url.endsWith("/2/profile/silong")) return jsonResponse({ user: profile("silong") });
    throw new Error("unexpected " + url);
  });
  const first = await api.fetchTimeline("silong");
  assert.equal(first.posts.length, 3);
  assert.ok(!first.stale);
  clock.t += 6 * 60 * 1000;
  offline = true;
  const res = await api.fetchTimeline("silong");
  assert.equal(res.stale, true);
  assert.equal(res.posts.length, 3);
  assert.equal(res.source, "fxtwitter");
  assert.match(res.notice, /上次缓存/);
  assert.equal(api._debug.cacheHits, 0, "过期缓存不应冒充正常缓存命中");
});

/* ------------------------------------------------------------------ */
/* 关键词搜索限制                                                      */
/* ------------------------------------------------------------------ */
test("关键词搜索：匿名直连模式下明确返回 SEARCH_DISABLED，不伪造结果", async () => {
  let fetchCalled = 0;
  const { api } = makeAPI(() => {
    fetchCalled += 1;
    return jsonResponse({});
  });
  await assert.rejects(
    api.search("开放AI 新闻"),
    (err) =>
      err instanceof Core.TwitterError &&
      err.code === "SEARCH_DISABLED" &&
      err.message.includes("匿名直连模式下暂不支持全站关键词搜索")
  );
  assert.equal(fetchCalled, 0, "禁用状态下不应发出任何请求或伪造结果");
});

/* ------------------------------------------------------------------ */
/* 配置集中管理                                                        */
/* ------------------------------------------------------------------ */
test("配置：normalizeConfig 合并默认值并把限速/并发夹在安全范围", () => {
  const cfg = Core.normalizeConfig({
    FX_BASE_URL: "https://mirror.example.com/",
    timeoutMs: 15000,
    rateLimit: { concurrency: 99, minIntervalMs: 500 },
    proxy: "https://proxy.example/?url={url}",
  });
  assert.equal(cfg.FX_BASE_URL, "https://mirror.example.com");
  assert.equal(cfg.timeoutMs, 15000);
  assert.equal(cfg.rateLimit.concurrency, 2);
  assert.equal(cfg.rateLimit.minIntervalMs, 500);
  assert.equal(cfg.rateLimit.maxRetries, 2, "未指定的限速字段保留默认值");
  assert.equal(cfg.XMD_BASE_URL, "https://mdfromx.com");
  assert.equal(cfg.proxy, "https://proxy.example/?url={url}");
  assert.equal(Core.DEFAULT_CONFIG.FX_BASE_URL, "https://api.fxtwitter.com");
});

test("配置：proxy 模板只在一处统一拼接，不会重复硬编码镜像", async () => {
  const { api, calls } = makeAPI(
    (url) => {
      assert.ok(url.startsWith("https://proxy.example/?url="), "所有 API 请求应经过统一代理模板");
      return jsonResponse({ status: post(8, "jack"), thread: [], replies: [] });
    },
    {
      config: {
        FX_BASE_URL: "https://api.fxtwitter.com",
        proxy: "https://proxy.example/?url={url}",
      },
    }
  );
  await api.fetchStatus("8");
  assert.equal(calls.length, 1);
});

/* ------------------------------------------------------------------ */
/* 媒体下载按钮 / 主题变量的渲染契约（静态回归检查，无需浏览器）       */
/* ------------------------------------------------------------------ */
test("媒体下载按钮：渲染层创建右上角下载按钮，样式全部走主题变量", () => {
  const viewer = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.js"), "utf8");
  const css = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.css"), "utf8");

  assert.match(viewer, /h\("button\.sl-tw__dl"/);
  assert.match(viewer, /dataset:\s*\{\s*action:\s*"download"/);
  assert.match(viewer, /title:\s*isVideo\s*\?\s*"下载视频"\s*:\s*"下载原图"/);
  assert.match(viewer, /downloadMediaItem\(item, status, safeIndex, dlBtn, msgBox\)/);
  assert.match(viewer, /sl-tw__dlmsg/);
  assert.match(viewer, /打开原始链接/);
  assert.match(viewer, /showDownloadMessage/);

  const block = css.match(/\.sl-tw__dl\s*\{[\s\S]*?\}/);
  assert.ok(block, "CSS 中应有 .sl-tw__dl 规则");
  assert.match(block[0], /position:\s*absolute/);
  assert.match(block[0], /top:\s*\d+px/);
  assert.match(block[0], /right:\s*\d+px/);
  assert.match(block[0], /var\(--line-2\)/);
  assert.match(block[0], /var\(--glass\)/);
  assert.match(block[0], /var\(--text-1\)/);
  const hover = css.match(/\.sl-tw__dl:hover\s*\{[\s\S]*?\}/);
  assert.ok(hover);
  assert.match(hover[0], /var\(--accent\)/);
  assert.doesNotMatch(css, /#[0-9a-fA-F]{3,8}\b/, "样式里不应写死十六进制颜色");
});

test("首页接入：全站旁边有推特入口，默认账号可配置，脚本顺序正确", () => {
  const html = fs.readFileSync(path.join(ROOT, "index.html"), "utf8");
  assert.match(html, /\["twitter",\s*"推特"\]/);
  assert.ok(html.indexOf("js/twitter-core.js") > 0);
  assert.ok(html.indexOf("js/twitter-core.js") < html.indexOf("js/twitter-viewer.js"));
  assert.ok(html.indexOf("js/twitter-viewer.js") < html.indexOf("js/twitter-viewer.css") || html.includes("js/twitter-viewer.css"));
  assert.match(html, /twitterBox/);
  assert.match(html, /is-twitter/);
  const cfgExample = fs.readFileSync(path.join(ROOT, "twitter-viewer.config.example.js"), "utf8");
  assert.match(cfgExample, /FX_BASE_URL/);
  assert.match(cfgExample, /XMD_BASE_URL/);
  assert.match(cfgExample, /defaultHandle:\s*"SI_LONG_NN09"/);
  assert.match(cfgExample, /imageProxy/);
});

test("媒体展示：不裁剪、按原始比例完全展开，点击打开站内详情弹层", () => {
  const viewer = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.js"), "utf8");
  const css = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.css"), "utf8");

  assert.match(viewer, /function openMediaLightbox\(/);
  assert.match(viewer, /openMediaLightbox\(safeItems, safeIndex, status\)/);
  assert.match(viewer, /sl-tw-lb__img/);
  assert.match(viewer, /sl-tw-lb__video/);
  assert.match(viewer, /sl-tw__play/);
  assert.match(viewer, /className = "sl-tw__video-poster"/);
  assert.doesNotMatch(viewer, /window\.open\(u, "_blank", "noopener,noreferrer"\)/, "点击图片不应跳转到 X");

  const mediaBlock = css.match(/\.sl-tw__media img,\s*\.sl-tw__media video\s*\{[\s\S]*?\}/);
  assert.ok(mediaBlock, "应有 .sl-tw__media img/video 规则");
  assert.match(mediaBlock[0], /height:\s*auto/);
  assert.match(mediaBlock[0], /max-height:\s*none/);
  assert.match(mediaBlock[0], /object-fit:\s*contain/);
  assert.doesNotMatch(css, /\.sl-tw__media-grid\[data-count="[234]"\][^{]*\{[^}]*height:\s*\d+px/, "多图网格不应固定高度裁剪");
  assert.doesNotMatch(css, /height:\s*250px|height:\s*290px|height:\s*180px/, "多图不应固定高度裁剪");
  assert.match(css, /\.sl-tw-lb\s*\{[\s\S]*?position:\s*fixed/);
  assert.match(css, /\.sl-tw-lb__img/);
});

test("关注列表：从 twitter-following.js 只填 ID，查看器自动读取名字/头像并按拼音排序搜索", () => {
  const viewer = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.js"), "utf8");
  const html = fs.readFileSync(path.join(ROOT, "index.html"), "utf8");
  const following = fs.readFileSync(path.join(ROOT, "twitter-following.js"), "utf8");
  assert.match(following, /window\.SL_TWITTER_FOLLOWING\s*=/);
  assert.match(following, /authors:\s*\[[\s\S]*"NaOH2778"/);
  assert.match(html, /twitter-following\.js/);
  assert.ok(html.indexOf('<script src="twitter-following.js') < html.indexOf('<script src="js/twitter-viewer.js'), "关注列表文件应在查看器脚本之前加载");
  assert.match(viewer, /function readFollowingConfig\(/);
  assert.match(viewer, /typeof entry === "string"/);
  assert.match(viewer, /api\.fetchProfile\(entry\.handle\)/, "查看器应使用 ID 自动获取作者资料");
  assert.match(viewer, /zh-CN-u-co-pinyin/);
  assert.match(viewer, /sortBtn\("default",\s*"默认"/);
  assert.match(viewer, /sortBtn\("asc",\s*"名字升序"/);
  assert.match(viewer, /sortBtn\("desc",\s*"名字降序"/);
  assert.match(viewer, /aria-pressed/);
  assert.match(viewer, /sl-tw__follow-input/);
  assert.match(viewer, /selectQuery\("@" \+ entry\.handle\)/);
  assert.match(viewer, /sl-tw__follow-toggle/);
});
