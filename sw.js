/* v8.0.5 智能缓存 Service Worker：
   - HTML / JS / CSS 走网络优先（每次联网都拿仓库最新文件，改完仓库即同步，不残留旧脚本/旧样式），断网才回退缓存；
   - 图片/字体/视频/音频等大资源走缓存优先，减少流量与卡顿。
   v8.0.5：缓存版本升级 + 激活时清空旧版本缓存，并把 JS/CSS 改为网络优先，
   解决旧缓存挡着仓库更新导致网页版和软件版不同步的问题。 */
var CACHE = 'sl-static-v16';
var ASSET_RE = /\.(png|jpe?g|webp|gif|svg|ico|css|js|webm|mp4|woff2?|ttf|mp3|wav|ogg)(\?.*)?$/i;
var CODE_RE = /\.(js|css)(\?.*)?$/i;

self.addEventListener('install', function (e) { self.skipWaiting(); });

self.addEventListener('activate', function (e) {
  e.waitUntil(
    caches.keys().then(function (keys) {
      return Promise.all(keys.map(function (k) {
        if (k !== CACHE) return caches.delete(k);
      }));
    }).then(function () { return self.clients.claim(); })
  );
});

self.addEventListener('fetch', function (e) {
  var req = e.request;
  if (req.method !== 'GET') return;
  var url = new URL(req.url);
  if (url.origin !== self.location.origin) return;

  var isCode = CODE_RE.test(url.pathname) || req.destination === 'style' || req.destination === 'script';
  var isAsset = ASSET_RE.test(url.pathname) || req.destination === 'image' || req.destination === 'font';

  if (isCode) {
    // 代码类（JS/CSS）：网络优先，成功即更新缓存；断网/失败时回退缓存，保证联网时永远跟仓库同步。
    e.respondWith(fetch(req).then(function (res) {
      if (res && res.ok) {
        var copy = res.clone();
        caches.open(CACHE).then(function (c) { c.put(req, copy); });
      }
      return res;
    }).catch(function () {
      return caches.open(CACHE).then(function (c) {
        return c.match(req).then(function (r) { return r || Promise.reject(new Error('offline')); });
      });
    }));
  } else if (isAsset) {
    e.respondWith(caches.open(CACHE).then(function (c) {
      return c.match(req).then(function (r) {
        return r || fetch(req).then(function (res) {
          if (res && res.ok) c.put(req, res.clone());
          return res;
        });
      });
    }));
  } else {
    e.respondWith(fetch(req).then(function (res) {
      if (res && res.ok) {
        var copy = res.clone();
        caches.open(CACHE).then(function (c) { c.put(req, copy); });
      }
      return res;
    }).catch(function () {
      return caches.match(req);
    }));
  }
});
