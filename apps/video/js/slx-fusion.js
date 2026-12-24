/* 巳泷影视 10.7 · 短剧专区 / 我的片库 融合层（与资源库 SLXMedia 实时共享） */
(function () {
  'use strict';
  if (window.__slxFusion) return;
  var $ = function (s) { return document.querySelector(s); };
  function esc(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  function toast(t) { var el = document.getElementById('toast'); if (!el) { el = document.createElement('div'); el.id = 'toast'; document.body.appendChild(el); } el.textContent = t; el.classList.add('on'); clearTimeout(el.__t); el.__t = setTimeout(function () { el.classList.remove('on'); }, 2400); }
  function enc(s) { return encodeURIComponent(String(s == null ? '' : s)); }
  function norm(s) { return String(s || '').toLowerCase().replace(/[\s\-_:：·.,，。!！?？\[\]【】()（）'"“”‘’]/g, ''); }
  var M = window.SLXMedia;
  if (!M) return;
  var CSS = [
    ".slxf{position:fixed;inset:0;z-index:9990;display:flex;flex-direction:column;background:linear-gradient(180deg,#0b0618,#07040f 60%,#0b0618);color:#efe9fb;overflow:hidden}",
    ".slxf[hidden]{display:none!important}",
    ".slxf-top{display:flex;align-items:center;gap:8px;padding:12px 14px;border-bottom:1px solid rgba(177,108,255,.2);background:rgba(18,10,38,.85);backdrop-filter:blur(16px);flex:none}",
    ".slxf-top b{font-size:15px;color:#f4eeff;flex:1}",
    ".slxf-x{width:34px;height:34px;border-radius:11px;border:1px solid rgba(177,108,255,.25);background:rgba(255,255,255,.04);color:#e9e2fb;font-size:15px;cursor:pointer}",
    ".slxf-tabs{display:flex;gap:7px;padding:10px 14px 4px;overflow-x:auto;flex:none}",
    ".slxf-tab{flex:none;border:1px solid rgba(177,108,255,.22);background:rgba(255,255,255,.03);color:#cfc2ea;border-radius:999px;padding:7px 13px;font-size:12px;cursor:pointer}",
    ".slxf-tab.on{background:linear-gradient(135deg,#6d28d9,#a78bfa);color:#fff;border-color:transparent}",
    ".slxf-body{flex:1;overflow:auto;padding:8px 14px 30px;-webkit-overflow-scrolling:touch}",
    ".slxf-search{display:flex;gap:7px;margin:8px 0}",
    ".slxf-search input{flex:1;min-width:0;border:1px solid rgba(177,108,255,.26);background:rgba(255,255,255,.045);border-radius:12px;padding:10px 12px;color:#fff;font-size:14px;outline:none}",
    ".slxf-search button{border:none;border-radius:12px;padding:0 15px;font-weight:700;color:#fff;background:linear-gradient(135deg,#7c3aed,#a855f7);cursor:pointer}",
    ".slxf-hot{display:flex;flex-wrap:wrap;gap:7px;margin-bottom:10px}",
    ".slxf-hot button,.slxf-libtab{border:1px solid rgba(177,108,255,.22);background:rgba(177,108,255,.07);color:#e9e2fb;border-radius:999px;padding:6px 11px;font-size:12px;cursor:pointer}",
    ".slxf-libtab.on{background:linear-gradient(135deg,#6d28d9,#a78bfa);border-color:transparent;color:#fff}",
    ".slxf-status{font-size:12px;color:#a99cc6;margin:2px 0 10px}",
    ".slxf-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(132px,1fr));gap:12px}",
    ".slxf-card{border:1px solid rgba(177,108,255,.14);border-radius:14px;overflow:hidden;background:rgba(255,255,255,.035);cursor:pointer;display:flex;flex-direction:column;text-align:left;padding:0;color:#efe9fb}",
    ".slxf-card img,.slxf-card .ph{width:100%;aspect-ratio:2/3;object-fit:cover;background:linear-gradient(135deg,rgba(109,40,217,.35),rgba(15,8,30,.9));display:flex;align-items:center;justify-content:center;color:#c9a7ff;font-size:22px}",
    ".slxf-card b{font-size:12.5px;padding:7px 8px 2px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}",
    ".slxf-card small{font-size:10.5px;color:#a99cc6;padding:0 8px 8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}",
    ".slxf-row{display:flex;gap:10px;align-items:center;border:1px solid rgba(255,255,255,.07);background:rgba(255,255,255,.035);border-radius:14px;padding:8px;margin-bottom:8px;cursor:pointer;width:100%;text-align:left;color:#efe9fb}",
    ".slxf-row img,.slxf-row .ph{width:46px;height:60px;border-radius:9px;object-fit:cover;flex:none;background:rgba(177,108,255,.15);display:flex;align-items:center;justify-content:center;color:#c9a7ff}",
    ".slxf-row div{flex:1;min-width:0;display:flex;flex-direction:column;gap:2px}",
    ".slxf-row b{font-size:13px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}",
    ".slxf-row small{font-size:11px;color:#a99cc6;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}",
    ".slxf-sheet{position:absolute;inset:0;z-index:2;background:rgba(4,2,10,.8);backdrop-filter:blur(10px);display:flex;align-items:flex-end;justify-content:center;padding:12px}",
    ".slxf-sheetin{width:min(680px,100%);max-height:88vh;overflow:auto;border:1px solid rgba(177,108,255,.28);border-radius:22px;background:linear-gradient(180deg,#1a0f36,#0b0618);padding:14px}",
    ".slxf-sheetin h3{margin:0 0 8px;font-size:17px}",
    ".slxf-ep{display:inline-block;margin:4px 5px 0 0;padding:7px 10px;border-radius:9px;border:1px solid rgba(177,108,255,.24);background:rgba(255,255,255,.04);color:#efe9fb;font-size:12px;cursor:pointer}",
    ".slxf-empty{padding:26px 8px;text-align:center;color:#9f93bc;font-size:13px}"
  ].join('');
  function injectCss() { if ($('#slxf-css')) return; var st = document.createElement('style'); st.id = 'slxf-css'; st.textContent = CSS; document.head.appendChild(st); }
  var SOURCES = [];
  function buildSources() {
    var seen = {}, out = [];
    (window.VIDEO_SOURCES || []).forEach(function (s) {
      if (!s || !s.a || s.t === 'x' || /^xpath:|^gae:|^gayagg/i.test(s.a)) return;
      var api = String(s.a).replace(/\/+$/, ''); if (!/^https?:\/\//i.test(api) || seen[api]) return; seen[api] = 1;
      out.push({ n: s.n || '源', a: api, c: s.c || '' });
    });
    return out;
  }
  function itemFromRaw(raw, src) {
    return { id: String(raw.vod_id || raw.id || ''), title: raw.vod_name || raw.name || '未命名', pic: raw.vod_pic || raw.pic || '', typeName: raw.type_name || '', year: raw.vod_year || '', remarks: raw.vod_remarks || '', desc: raw.vod_content || '', api: src.a, source: src.n };
  }
  function callSearch(src, q, signal) {
    return fetch('/api/search?wd=' + enc(q) + '&source=custom&customApi=' + enc(src.a), { signal: signal }).then(function (r) { return r.json(); }).then(function (j) { return (j && j.list || []).map(function (x) { return itemFromRaw(x, src); }); });
  }
  function openSheet(item) {
    var wrap = document.createElement('div'); wrap.className = 'slxf-sheet';
    wrap.innerHTML = '<div class="slxf-sheetin"><h3>' + esc(item.title) + '</h3><div class="slxf-status">' + esc([item.source, item.typeName, item.year, item.remarks].filter(Boolean).join(' · ')) + '</div><div class="slxf-epbox">正在读取剧集…</div><div style="margin-top:10px;display:flex;gap:8px;flex-wrap:wrap"><button class="slxf-ep" data-fav>☆ 收藏</button><button class="slxf-ep" data-close>返回</button></div></div>';
    document.querySelector('.slxf').appendChild(wrap);
    function paintFav() { var b = wrap.querySelector('[data-fav]'); b.textContent = M.has('favs', item) ? '★ 已收藏' : '☆ 收藏'; }
    wrap.querySelector('[data-close]').onclick = function () { wrap.remove(); };
    wrap.querySelector('[data-fav]').onclick = function () { var on = M.toggle('favs', item); toast(on ? '已收藏' : '已取消收藏'); paintFav(); };
    wrap.addEventListener('click', function (e) { if (e.target === wrap) wrap.remove(); });
    paintFav();
    fetch('/api/detail?id=' + enc(item.id) + '&source=custom&customApi=' + enc(item.api)).then(function (r) { return r.json(); }).then(function (j) {
      var d = j.list && j.list[0], box = wrap.querySelector('.slxf-epbox'); if (!d) { box.textContent = '没有可播放线路，换个源试试'; return; }
      var froms = String(d.vod_play_from || '').split('$$$'), urls = String(d.vod_play_url || '').split('$$$');
      var eps = [];
      urls.forEach(function (seg, i) {
        String(seg || '').split('#').forEach(function (pair) {
          pair = String(pair || '').trim(); if (!pair) return;
          var k = pair.lastIndexOf('$'), name = k >= 0 ? pair.slice(0, k) : '正片', u = k >= 0 ? pair.slice(k + 1) : pair;
          if (u) eps.push({ name: name || '正片', url: u, road: froms[i] || '线路' });
        });
      });
      if (!eps.length) { box.textContent = '没有可播放线路'; return; }
      box.innerHTML = '';
      var tip = document.createElement('div'); tip.className = 'slxf-status'; tip.textContent = '共 ' + eps.length + ' 集 · 点击即播'; box.appendChild(tip);
      eps.forEach(function (ep, idx) {
        var b = document.createElement('button'); b.className = 'slxf-ep'; b.textContent = ep.name;
        b.onclick = function () {
          var fav = { id: item.id, title: item.title, source: item.source, api: item.api, typeName: item.typeName, year: item.year, pic: item.pic, episodes: eps.slice(0, 3).map(function (e) { return { name: e.name, url: e.url }; }) };
          M.addHistory(fav);
          var q = 'player.html?url=' + enc(ep.url) + '&title=' + enc(item.title + ' · ' + ep.name) + '&source=' + enc(item.source) + '&sourceName=' + enc(item.source) + '&api=' + enc(item.api) + '&id=' + enc(item.id) + '&index=' + idx + '&ep=' + enc(ep.name) + '&returnUrl=' + enc(location.href);
          location.href = q;
        };
        box.appendChild(b);
      });
    }).catch(function () { var box = wrap.querySelector('.slxf-epbox'); box.textContent = '详情读取失败，换一个源试试'; });
  }
  function mount() {
    if ($('.slxf')) return;
    injectCss();
    SOURCES = buildSources();
    var root = document.createElement('div'); root.className = 'slxf'; root.hidden = true;
    root.innerHTML = '<div class="slxf-top"><b>短剧专区 · 我的片库</b><button class="slxf-x">✕</button></div>' +
      '<div class="slxf-tabs"><button class="slxf-tab on" data-tab="drama">短剧搜索</button><button class="slxf-tab" data-tab="favs">收藏</button><button class="slxf-tab" data-tab="hist">历史</button><button class="slxf-tab" data-tab="progress">继续观看</button></div>' +
      '<div class="slxf-body"></div>';
    document.body.appendChild(root);
    var body = root.querySelector('.slxf-body'), tab = 'drama', st = { q: '', token: 0, ctrl: null, list: [] };
    root.querySelector('.slxf-x').onclick = function () { root.hidden = true; if (st.ctrl) try { st.ctrl.abort(); } catch (e) {} };
    root.querySelectorAll('.slxf-tab').forEach(function (b) { b.onclick = function () { tab = b.getAttribute('data-tab'); root.querySelectorAll('.slxf-tab').forEach(function (x) { x.classList.toggle('on', x === b); }); paint(); }; });
    function card(it) {
      var d = document.createElement('button'); d.className = 'slxf-card';
      d.innerHTML = (it.pic ? '<img src="' + esc(it.pic) + '" loading="lazy" referrerpolicy="no-referrer" onerror="this.outerHTML=\'<div class=ph>▶</div>\'">' : '<div class="ph">▶</div>') + '<b>' + esc(it.title) + '</b><small>' + esc([it.typeName, it.remarks, it.source].filter(Boolean).join(' · ')) + '</small>';
      d.onclick = function () { openSheet(it); };
      return d;
    }
    function row(it, isProg) {
      var d = document.createElement('button'); d.className = 'slxf-row';
      var sub = [it.source, isProg ? (it.epName || ('第 ' + ((it.epIndex || 0) + 1) + '集')) : ((it.episodes && it.episodes.length) ? it.episodes.length + ' 集' : '')].filter(Boolean).join(' · ');
      d.innerHTML = (it.pic ? '<img src="' + esc(it.pic) + '" loading="lazy" referrerpolicy="no-referrer">' : '<span class="ph">▶</span>') + '<div><b>' + esc(it.title || '未命名') + '</b><small>' + esc(sub || '点击恢复片源并续播') + '</small></div><span style="color:#a78bfa;font-size:19px">›</span>';
      d.onclick = function () {
        if (it.episodes && it.episodes.length && !isProg) { openSheet(it); return; }
        openSheet({ id: it.id || it.title, title: it.title, pic: it.pic || '', source: it.source || '', api: it.api || '', typeName: it.typeName || '' });
      };
      return d;
    }
    function paintDrama() {
      body.innerHTML = '<form class="slxf-search"><input placeholder="输入短剧名 / 热词，如：霸总、重生、闪婚"><button type="submit">搜短剧</button></form><div class="slxf-hot"></div><div class="slxf-status">聚合 ' + Math.min(SOURCES.length, 18) + ' 个采集源 · 与资源库短剧收藏/历史同步</div><div class="slxf-grid"></div><div class="slxf-empty" hidden>输入关键词开始搜索</div>';
      var form = body.querySelector('.slxf-search'), inp = form.querySelector('input'), grid = body.querySelector('.slxf-grid'), status = body.querySelector('.slxf-status'), empty = body.querySelector('.slxf-empty'), hot = body.querySelector('.slxf-hot');
      inp.value = st.q;
      (M.SHORT_WORDS || ['短剧', '霸总', '甜宠', '重生', '逆袭', '复仇', '穿越', '战神', '闪婚']).forEach(function (w) { var b = document.createElement('button'); b.type = 'button'; b.textContent = w; b.onclick = function () { inp.value = w; run(w); }; hot.appendChild(b); });
      function run(q) {
        q = String(q || '').trim(); if (!q) { toast('先输入短剧名或热词'); return; }
        st.q = q; st.token++; if (st.ctrl) try { st.ctrl.abort(); } catch (e) {}
        st.ctrl = new AbortController(); var token = st.token, srcs = SOURCES.slice(0, 18), idx = 0, active = 0, done = 0, groups = new Map();
        grid.innerHTML = ''; empty.hidden = true; status.textContent = '正在聚合 ' + srcs.length + ' 个接口…';
        for (var k = 0; k < 6; k++) { var sk = document.createElement('div'); sk.style.cssText = 'height:188px;border-radius:14px;background:rgba(177,108,255,.1)'; grid.appendChild(sk); }
        function next() {
          while (active < 6 && idx < srcs.length) (function (src) {
            active++;
            callSearch(src, q, st.ctrl.signal).then(function (items) {
              if (token !== st.token) return;
              items.forEach(function (it) { var key = norm(it.title); if (!groups.has(key)) groups.set(key, it); });
            }).catch(function () {}).finally(function () {
              if (token !== st.token) return; active--; done++;
              status.textContent = '已扫描 ' + done + '/' + srcs.length + ' 个接口 · 命中 ' + groups.size + ' 部';
              if (done >= srcs.length) { grid.innerHTML = ''; if (!groups.size) { empty.hidden = false; empty.textContent = '没有搜到，换个关键词试试'; return; } groups.forEach(function (it) { grid.appendChild(card(it)); }); }
              else next();
            });
          })(srcs[idx++]);
        }
        next();
      }
      form.onsubmit = function (e) { e.preventDefault(); run(inp.value); };
      if (st.q) run(st.q);
    }
    function paintLib(kind) {
      var arr = kind === 'progress' ? M.progressList() : M.list(kind);
      body.innerHTML = '<div class="slxf-status">共 ' + arr.length + ' 条 · 与资源库影视乐园/短剧专区实时同步</div><div class="slxf-list"></div>' + (arr.length ? '' : '<div class="slxf-empty">还没有记录</div>');
      var box = body.querySelector('.slxf-list');
      arr.slice(0, 100).forEach(function (it) { box.appendChild(row(it, kind === 'progress')); });
    }
    function paint() { if (tab === 'drama') paintDrama(); else paintLib(tab); }
    paint();
    window.__slxFusion = { open: function (t) { root.hidden = false; if (t) { tab = t; root.querySelectorAll('.slxf-tab').forEach(function (x) { x.classList.toggle('on', x.getAttribute('data-tab') === t); }); } paint(); }, root: root };
  }
  function boot() {
    if (!/\/apps\/video\/index\.html/i.test(location.pathname) && !document.getElementById('viewSearch')) return;
    mount();
    var btn = document.createElement('button'); btn.className = 'pill'; btn.id = 'slxFusionBtn'; btn.innerHTML = '短剧 / 我的'; btn.style.cssText = 'cursor:pointer'; btn.onclick = function () { window.__slxFusion.open(); };
    var actions = document.querySelector('.nav-actions'); if (actions) actions.insertBefore(btn, actions.firstChild);
    if (location.hash === '#drama' || location.hash === '#mine' || /[?&]view=(mine|drama|my)/.test(location.search)) window.__slxFusion.open(location.hash === '#drama' ? 'drama' : 'favs');
    M.subscribe(function () { if (!window.__slxFusion.root.hidden) paintSafe(); });
    function paintSafe() { var on = document.querySelector('.slxf-tab.on'); if (on && window.__slxFusion.root && !window.__slxFusion.root.hidden) { var t = on.getAttribute('data-tab'); document.querySelectorAll('.slxf-tab').forEach(function (x) { if (x.getAttribute('data-tab') === t) x.click(); }); } }
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', boot); else boot();
})();
