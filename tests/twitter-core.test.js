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
  assert.match(viewer, /api\.fetchProfile\(entry\.handle,\s*\{/, "查看器应使用 ID 自动获取作者资料（带 fast/fresh 参数）");
  assert.match(viewer, /zh-CN-u-co-pinyin/);
  assert.match(viewer, /sortBtn\("default",\s*"默认"/);
  assert.match(viewer, /sortBtn\("asc",\s*"名字升序"/);
  assert.match(viewer, /sortBtn\("desc",\s*"名字降序"/);
  assert.match(viewer, /aria-pressed/);
  assert.match(viewer, /sl-tw__follow-input/);
  assert.match(viewer, /selectQuery\("@" \+ entry\.handle\)/);
  assert.match(viewer, /sl-tw__follow-toggle/);
});

/* ------------------------------------------------------------------ */
/* 多备用源（固定顺序 1→N）+ 永久缓存                                  */
/* ------------------------------------------------------------------ */
test("备用源：主接口与 x-md 都失败时自动用 x-lookup 时间线，来源标注 x-lookup", async () => {
  const { api, calls } = makeAPI((url) => {
    if (url.includes("/2/profile/jack/statuses")) return jsonResponse({ code: 500 }, 500);
    if (url.includes("mdfromx.com")) return jsonResponse({ error: "busy" }, 503);
    if (url.includes("x-lookup.mynameistito.com/jack?")) {
      return jsonResponse({ profile: profile("jack"), posts: [post(31, "jack"), post(32, "jack")], nextCursor: "c1" });
    }
    if (url.includes("/2/profile/jack")) return jsonResponse({ user: profile("jack") });
    throw new Error("unexpected " + url);
  });
  const res = await api.fetchTimeline("jack");
  assert.equal(res.source, "x-lookup");
  assert.equal(res.posts.length, 2);
  assert.equal(res.nextCursor, "c1");
  assert.ok(calls.some((u) => u.includes("x-lookup.mynameistito.com/jack?format=json")));
});

test("备用源：资料按固定顺序 1 fxtwitter → 2 x-md → 3 x-lookup → 4 vxtwitter 一起请求", async () => {
  const { api, calls } = makeAPI((url) => {
    if (url.includes("/2/profile/order1")) return jsonResponse({ code: 500 }, 500);
    if (url.includes("mdfromx.com/api/v1/profiles/order1")) return jsonResponse({ error: "x" }, 503);
    if (url.includes("x-lookup.mynameistito.com/order1")) return jsonResponse({ error: "x" }, 502);
    if (url.includes("api.vxtwitter.com/order1")) {
      return jsonResponse({ id: 42, screen_name: "order1", name: "Order One", profile_image_url: "https://pbs.twimg.com/a.jpg", followers_count: 9 });
    }
    throw new Error("unexpected " + url);
  });
  const prof = await api.fetchProfile("order1", { retries: 0 });
  assert.equal(prof.handle, "order1");
  assert.equal(prof.name, "Order One");
  assert.equal(prof.avatar, "https://pbs.twimg.com/a.jpg");
  const idx = (part) => calls.findIndex((u) => u.includes(part));
  assert.ok(idx("/2/profile/order1") >= 0, "应请求 1 fxtwitter");
  assert.ok(idx("mdfromx.com") > idx("/2/profile/order1"), "2 x-md 应在 fxtwitter 之后发起");
  assert.ok(idx("x-lookup") > idx("mdfromx.com"), "3 x-lookup 应在 x-md 之后发起");
  assert.ok(idx("api.vxtwitter.com") > idx("x-lookup"), "4 vxtwitter 应在 x-lookup 之后发起");
});

test("备用源：vxtwitter 资料兜底（头像/昵称/ID 自动读取）", async () => {
  const { api } = makeAPI((url) => {
    if (url.includes("/2/profile/va")) return jsonResponse({ code: 500 }, 500);
    if (url.includes("mdfromx.com")) return jsonResponse({}, 503);
    if (url.includes("x-lookup.mynameistito.com")) return jsonResponse({}, 502);
    if (url.includes("api.vxtwitter.com/va")) {
      return jsonResponse({ id: 42, screen_name: "va", name: "VA 作者", profile_image_url: "https://pbs.twimg.com/x.jpg", description: "bio", followers_count: 10, following_count: 2, tweet_count: 5 });
    }
    throw new Error("unexpected " + url);
  });
  const p = await api.fetchProfile("va", { retries: 0 });
  assert.equal(p.handle, "va");
  assert.equal(p.name, "VA 作者");
  assert.equal(p.avatar, "https://pbs.twimg.com/x.jpg");
  assert.equal(p.followers, 10);
  assert.equal(p.following, 2);
});

test("备用源：vxtwitter 单帖兜底并还原图片/视频", async () => {
  const { api } = makeAPI((url) => {
    if (url.includes("/2/conversation/") || url.includes("/2/status/")) return jsonResponse({ code: 500 }, 500);
    if (url.includes("mdfromx.com")) return jsonResponse({}, 503);
    if (url.includes("x-lookup")) return jsonResponse({}, 502);
    if (url.includes("api.vxtwitter.com/i/status/777")) {
      return jsonResponse({
        tweetID: "777",
        tweetURL: "https://x.com/va/status/777",
        text: "hello vx",
        user_name: "VA 作者",
        user_screen_name: "va",
        user_profile_image_url: "https://pbs.twimg.com/va.jpg",
        likes: 3,
        retweets: 1,
        replies: 2,
        date: "Fri Dec 25 04:33:27 +0000 2026",
        date_epoch: 1798173207,
        lang: "zh",
        media_extended: [
          { type: "image", url: "https://pbs.twimg.com/media/a.jpg", thumbnail_url: "https://pbs.twimg.com/media/a.jpg", size: { width: 1200, height: 1600 } },
          { type: "video", url: "https://video.twimg.com/v.mp4", thumbnail_url: "https://pbs.twimg.com/media/t.jpg", size: { width: 720, height: 1280 }, duration_millis: 12000 },
        ],
      });
    }
    throw new Error("unexpected " + url);
  });
  const res = await api.fetchStatus("777");
  assert.equal(res.source, "vxtwitter");
  assert.equal(res.status.text, "hello vx");
  assert.equal(res.status.author.handle, "va");
  assert.equal(res.status.author.name, "VA 作者");
  assert.equal(res.status.media.items.length, 2);
  assert.equal(res.status.media.items[0].type, "photo");
  assert.equal(res.status.media.items[0].width, 1200);
  assert.equal(res.status.media.items[1].type, "video");
  assert.equal(res.status.media.items[1].url, "https://video.twimg.com/v.mp4");
  assert.equal(res.status.media.items[1].poster, "https://pbs.twimg.com/media/t.jpg");
  assert.equal(res.status.media.items[1].isGif, false);
});

test("备用源：x-lookup 单帖兜底，返回焦点帖与回复", async () => {
  const { api } = makeAPI((url) => {
    if (url.includes("/2/conversation/") || url.includes("/2/status/")) return jsonResponse({ code: 500 }, 500);
    if (url.includes("mdfromx.com")) return jsonResponse({}, 503);
    if (url.includes("x-lookup") && url.includes("/api/convert")) {
      return jsonResponse({ posts: [post(888, "jack"), post(889, "alice", { replying_to: "jack" })] });
    }
    throw new Error("unexpected " + url);
  });
  const res = await api.fetchStatus("888");
  assert.equal(res.source, "x-lookup");
  assert.equal(res.status.id, "888");
  assert.equal(res.replies.length, 1);
  assert.equal(res.replies[0].id, "889");
});

test("永久缓存：默认开启，资料/时间线/单帖写入本地持久缓存，重启后离线也能读", async () => {
  const saved = new Map();
  const persistentStore = {
    get: async (k) => (saved.has(k) ? saved.get(k) : null),
    set: async (k, v) => { saved.set(k, JSON.parse(JSON.stringify(v))); },
    clear: async () => { saved.clear(); },
  };
  const handler = (url) => {
    if (url.includes("/2/profile/persist1/statuses")) {
      return jsonResponse({ results: [post(91, "persist1"), post(92, "persist1"), post(93, "persist1")] });
    }
    if (url.includes("/2/profile/persist1")) return jsonResponse({ user: profile("persist1") });
    if (url.includes("/2/conversation/99")) return jsonResponse({ status: post(99, "persist1") });
    throw new Error("unexpected " + url);
  };
  const api1 = makeAPI(handler, { api: { persistentStore } }).api;
  const tl = await api1.fetchTimeline("persist1");
  const pf = await api1.fetchProfile("persist1");
  const st = await api1.fetchStatus("99");
  assert.equal(tl.posts.length, 3);
  assert.equal(pf.handle, "persist1");
  assert.equal(st.status.id, "99");
  assert.ok(saved.has("timeline:persist1"), "时间线应写入永久缓存");
  assert.ok(saved.has("profile:persist1"), "资料应写入永久缓存");
  assert.ok(saved.has("status:99"), "单帖应写入永久缓存");

  // 模拟重启（新的 API 实例，内存 TTL 缓存为空）并且断网：仍能从本地永久缓存读到
  const offline = () => { throw new Error("offline"); };
  const api2 = makeAPI(offline, { api: { persistentStore } }).api;
  const tl2 = await api2.fetchTimeline("persist1");
  const pf2 = await api2.fetchProfile("persist1");
  const st2 = await api2.fetchStatus("99");
  assert.equal(tl2.posts.length, 3);
  assert.equal(pf2.handle, "persist1");
  assert.equal(st2.status.id, "99");
  assert.equal(api2.isPersistentCacheOn(), true);

  // 关掉永久缓存后不再读取本地持久缓存
  api2.setConfig({ persistentCache: false });
  await assert.rejects(() => api2.fetchTimeline("persist1"));
  // 手动清除后，即使再打开也读不到
  api2.setConfig({ persistentCache: true });
  await api2.clearPersistentCache();
  await assert.rejects(() => api2.fetchTimeline("persist1"));
  assert.equal(saved.size, 0);
});

test("配置：新增 x-lookup / vxtwitter 备用源与永久缓存开关，来源顺序固定不随机", () => {
  const cfg = Core.normalizeConfig({});
  assert.equal(cfg.XLOOKUP_BASE_URL, "https://x-lookup.mynameistito.com");
  assert.equal(cfg.VX_BASE_URL, "https://api.vxtwitter.com");
  assert.equal(cfg.persistentCache, true);
  const c2 = Core.normalizeConfig({ persistentCache: false, XLOOKUP_BASE_URL: "https://x.example.com/", VX_BASE_URL: "" });
  assert.equal(c2.persistentCache, false);
  assert.equal(c2.XLOOKUP_BASE_URL, "https://x.example.com");
  assert.equal(c2.VX_BASE_URL, "");
  const src = fs.readFileSync(path.join(ROOT, "js/twitter-core.js"), "utf8");
  assert.doesNotMatch(src, /shuffle/i, "来源顺序不应随机打乱");
});


/* ------------------------------------------------------------------ */
/* 关注列表按需加载 + 我的关注 + 我的收藏 + 永久缓存开关                 */
/* ------------------------------------------------------------------ */
test("关注列表：按需懒加载（可见才读）、最多 4 个并发、点击作者后暂停、返回列表继续", () => {
  const viewer = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.js"), "utf8");
  assert.match(viewer, /new IntersectionObserver\(/, "应使用 IntersectionObserver 只加载进入视野的作者");
  assert.match(viewer, /rootMargin:\s*"240px 0px"/);
  assert.match(viewer, /const FOLLOWING_CONCURRENCY = 4;/);
  assert.match(viewer, /followingState\.active < FOLLOWING_CONCURRENCY/);
  assert.match(viewer, /function pauseFollowingLoad\(/);
  assert.match(viewer, /function resumeFollowingLoad\(/);
  assert.match(viewer, /pauseFollowingLoad\(\);\s*\n\s*toggleFollowing\(false\);\s*\n\s*selectQuery\("@" \+ entry\.handle\)/);
  assert.doesNotMatch(viewer, /function loadFollowingProfiles\(/, "不应再打开列表就全量拉全部作者");
  assert.match(viewer, /api\.fetchProfile\(entry\.handle,\s*\{\s*fast:\s*true,\s*fresh:\s*fresh\s*\}\)/);
  assert.match(viewer, /if \(open\) \{\s*\n\s*followingState\.paused = false;/);
});

test("默认账号按钮：点击回到自己的时间线，不是摆设", () => {
  const viewer = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.js"), "utf8");
  assert.match(viewer, /const defaultBtn = h\("button\.sl-tw__badge\.sl-tw__badge--accent\.sl-tw__default-btn"/);
  assert.match(viewer, /const hd = api\.getConfig\(\)\.defaultHandle \|\| "SI_LONG_NN09";\s*\n\s*toggleFollowing\(false\);\s*\n\s*selectQuery\("@" \+ hd\);/);
  assert.match(viewer, /function refreshDefaultBadge\(/);
});

test("我的关注列表：作者时间线页可关注/取消关注，保存在本机并出现在我的关注列表", () => {
  const viewer = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.js"), "utf8");
  assert.match(viewer, /const MY_FOLLOW_KEY = "twitter\.myFollowing\.v1";/);
  assert.match(viewer, /function makeFollowButton\(/);
  assert.match(viewer, /handle \? makeFollowButton\(handle\) : null,/);
  assert.match(viewer, /handle \? makeBlockButton\(handle\) : null,/);
  assert.match(viewer, /function toggleMyFollowing\(/);
  assert.match(viewer, /h\("span", null, "我的关注列表"\), myFollowCount\)/);
});

test("我的收藏：帖子卡片爱心收藏、本地保存链接、打开列表自动读取", () => {
  const viewer = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.js"), "utf8");
  assert.match(viewer, /const FAVORITES_KEY = "twitter\.favorites\.v1";/);
  assert.match(viewer, /function toggleFavorite\(status\)/);
  assert.match(viewer, /sl-tw__btn--fav/);
  assert.match(viewer, /const added = toggleFavorite\(status\);/);
  assert.match(viewer, /api\.fetchStatus\(job\.fav\.id, \{ fast: true \}\)/);
  assert.match(viewer, /function renderFavoritesGrid\(/);
  assert.match(viewer, /h\("span", null, "我的收藏"\), favBadgeCount\)/);
  assert.match(viewer, /function buildFavoriteCard\(/);
});

test("设置：永久缓存默认开启可关闭，可手动清除永久缓存", () => {
  const viewer = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.js"), "utf8");
  assert.match(viewer, /persistentInput\.checked = cfg\.persistentCache !== false;/);
  assert.match(viewer, /永久缓存（默认开启）/);
  assert.match(viewer, /persistentCache: !!persistentInput\.checked/);
  assert.match(viewer, /api\.clearPersistentCache\(\)/);
  assert.match(viewer, /清除本地永久缓存/);
  assert.match(viewer, /XLOOKUP_BASE_URL: xl/);
  assert.match(viewer, /VX_BASE_URL: vx/);
  const css = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.css"), "utf8");
  assert.match(css, /\.sl-tw-set__check/);
  assert.match(css, /\.sl-tw__favlist/);
  assert.match(css, /\.sl-tw__btn--fav\.is-fav/);
  const html = fs.readFileSync(path.join(ROOT, "index.html"), "utf8");
  assert.match(html, /twitter-core\.js\?v=20270102h/);
  assert.match(html, /twitter-viewer\.js\?v=20270102h/);
  assert.match(html, /twitter-viewer\.css\?v=20270102h/);
});

test("时间线页按钮整理：删掉顶部三按钮，关注/拉黑挪到资料卡「在 X 打开」旁边", () => {
  const viewer = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.js"), "utf8");
  assert.match(viewer, /"在 X 打开"\) : null,\n\s*handle \? makeFollowButton\(handle\) : null,\n\s*handle \? makeBlockButton\(handle\) : null,/);
  // 资料卡没有「打开主页」旧文案，但有兜底资料（st.profile 缺失用首帖作者）
  assert.doesNotMatch(viewer, /"打开主页"\) : null,/);
  assert.match(viewer, /const profileForCard = st\.profile \|\| \(st\.posts && st\.posts\[0\] && st\.posts\[0\]\.author\) \|\| null;/);
  // 时间线 viewbar 只剩标题，不再有右侧重复按钮，也不再直接挂关注/拉黑
  const tv = viewer.slice(viewer.indexOf("function renderTimelineView"), viewer.indexOf("function renderDetailView"));
  assert.doesNotMatch(tv, /sl-tw__viewbar-right/);
  assert.doesNotMatch(tv, /makeFollowButton/);
  assert.doesNotMatch(tv, /makeBlockButton/);
  assert.match(tv, /"作者时间线 · @" \+ st\.handle/);
});

test("加载更多：按钮一直显示，没内容时提示「没有更多内容」而不是消失", () => {
  const viewer = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.js"), "utf8");
  const tv = viewer.slice(viewer.indexOf("function renderTimelineView"), viewer.indexOf("function renderDetailView"));
  assert.doesNotMatch(tv, /moreWrap\.remove\(\)/);
  assert.doesNotMatch(tv, /if \(st\.nextCursor\) \{/);
  assert.match(tv, /if \(!st\.nextCursor\) \{\n\s*showNoMore\(\);\n\s*return;\n\s*\}/);
  assert.match(tv, /moreWrap\.insertBefore\(renderNotice\("没有更多内容", "info"\), moreBtn\)/);
  assert.match(tv, /showToast\("没有更多内容", "info"\)/);
  assert.match(tv, /moreBtn\.disabled = false;\n\s*moreBtn\.textContent = "加载更多";\n\s*clearMoreNotice\(\);/);
  assert.match(tv, /moreWrap\.appendChild\(moreBtn\);\n\s*els\.body\.appendChild\(moreWrap\);/);
});

test("拉黑与黑名单：只在本机隐藏、拦截获取与搜索、可一键复制 @账号 列表", () => {
  const viewer = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.js"), "utf8");
  assert.match(viewer, /function readBlocked\(/);
  assert.match(viewer, /function toggleBlocked\(/);
  assert.match(viewer, /function blockedCopyText\(/);
  assert.match(viewer, /return readBlocked\(\)\.map\(\(x\) => "@" \+ x\.handle\)\.join\("\\n"\);/);
  assert.match(viewer, /function renderBlockedGrid\(/);
  assert.match(viewer, /tabBtn\("blocked", "黑名单"\)/);
  assert.match(viewer, /"复制黑名单"/);
  // 拉黑拦截：loadTimeline 与 search 开头都会检查
  assert.match(viewer, /const hnd = Core\.normalizeHandle\(handle\);\n\s*if \(isBlocked\(hnd\)\) \{/);
  assert.match(viewer, /if \(parsed\.handle && isBlocked\(parsed\.handle\)\) \{/);
  assert.match(viewer, /function renderBlockedView\(/);
  // 作者卡片的「拉黑」按钮
  const card = viewer.slice(viewer.indexOf("function buildFollowingCard"), viewer.indexOf("function renderFollowingGrid"));
  assert.match(card, /h\("button\.sl-tw__follow-main", \{/);
  assert.match(card, /h\("button\.sl-tw__follow-block", \{/);
  assert.match(card, /"拉黑"\)\);/);
  // 巳泷关注 tab 改名；卡片容器是 div + 内部两个按钮
  assert.match(viewer, /"巳泷关注"/);
  assert.match(viewer, /h\("div\.sl-tw__follow-card", \{ dataset: \{ handle: entry\.handle \} \}, mainBtn\)/);
  const css = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.css"), "utf8");
  assert.match(css, /\.sl-tw__follow-main \{/);
  assert.match(css, /\.sl-tw__follow-block \{/);
  assert.match(css, /\.sl-tw__blocklist \{/);
  assert.match(css, /\.sl-tw__block-handle \{/);
  assert.match(css, /\.sl-tw__btn--block\.is-blocked \{/);
});

test("头部徽标：副标题整串移除，只读/匿名/数据源挪到标题下方，默认账号排最前", () => {
  const viewer = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.js"), "utf8");
  assert.doesNotMatch(viewer, /只读公开内容 · 匿名直连 · 无 Cookie/);
  assert.match(viewer, /h\("div\.sl-tw__sub-badges", null,/);
  assert.match(viewer, /h\("h3\.sl-tw__title", null, "推特只读查看器"\);/);
  assert.match(viewer, /h\("div\.sl-tw__brandtext", null, title, subBadges\)/);
  // meta 行以默认账号按钮打头
  const meta = viewer.slice(viewer.indexOf('const meta = h("div.sl-tw__meta"'), viewer.indexOf('const sourceBadge', viewer.indexOf('const meta = h("div.sl-tw__meta"')));
  assert.match(meta, /const meta = h\("div\.sl-tw__meta", null,\n\s*defaultBtn,\n\s*followToggle,\n\s*myFollowToggle,\n\s*favToggle,/);
  const css = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.css"), "utf8");
  assert.match(css, /\.sl-tw__sub-badges \{/);
});

test("我的收藏：只展示收藏的帖子本身，不再混入作者时间线", () => {
  const viewer = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.js"), "utf8");
  const fav = viewer.slice(viewer.indexOf("function buildFavoriteCard"), viewer.indexOf("function renderFollowingPanel"));
  assert.doesNotMatch(fav, /renderProfileCard/);
  assert.doesNotMatch(fav, /fetchTimeline/);
  assert.match(viewer, /function visibleFavorites\(/);
});

test("下载分辨率：有多档时弹层选择（最高清排第一），只有一档直接下载", () => {
  const viewer = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.js"), "utf8");
  assert.match(viewer, /function buildDownloadOptions\(item\)/);
  assert.match(viewer, /function openDownloadPicker\(options, onPick\)/);
  assert.match(viewer, /async function downloadMediaItem\(item, status, index, btn, msgBox, chosen\)/);
  assert.match(viewer, /downloadMediaItem\(item, status, safeIndex, dlBtn, msgBox\)/);
  assert.match(viewer, /downloadMediaItem\(list\[index\], status, index, dlBtn, msgBox\)/);
  // 图片四档：orig 在最前
  assert.match(viewer, /\{ name: "orig", label: "原图", sub: "最高清 · 原始上传文件" \}/);
  assert.match(viewer, /\{ name: "medium", label: "中图"/);
  // 视频 mp4 按高度/码率/h264 偏好排序，跳过 m3u8
  assert.match(viewer, /if \(\/avc\|h264\/i\.test\(codec\)\) score \+= 5;/);
  assert.match(viewer, /if \(\/hevc\|h265\/i\.test\(codec\)\) score -= 2;/);
  assert.match(viewer, /scored\.sort\(\(a, b\) => b\.score - a\.score \|\| a\.order - b\.order\)/);
  assert.match(viewer, /if \(choices\.length > 1\) \{\n\s*openDownloadPicker\(choices, \(opt\) => \{/);
  // 弹层标记与最高清标签
  assert.match(viewer, /"最高清"/);
  assert.match(viewer, /class: "sl-tw-dlpick__opt" \+ \(idx === 0 \? " is-best" : ""\)/);
  assert.match(viewer, /选择下载分辨率/);
  const css = fs.readFileSync(path.join(ROOT, "js/twitter-viewer.css"), "utf8");
  assert.match(css, /\.sl-tw-dlpick \{[\s\S]*?z-index: 2100;/);
  assert.match(css, /\.sl-tw-dlpick__opt\.is-best \{/);
  assert.match(css, /\.sl-tw-dlpick__best \{/);
});
