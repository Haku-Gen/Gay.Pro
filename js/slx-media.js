/* ============================================================
   巳泷资源库 · 10.7 MyDouyin 短剧/影视共享影库
   统一：收藏 / 点赞 / 观看历史 / 续播进度 / 短剧标记
   云端无账号：全部写入 localStorage，随整包备份导出/恢复
   首页搜索「短剧」、影视乐园（neo.js）、Box 单文件与播放器共用同一份数据
   ============================================================ */
(function (w) {
  'use strict';
  var KEYS = { favs: 'sl:pv:favs:v1', likes: 'sl:pv:likes:v1', hist: 'sl:pv:history:v1' };
  var PROG_KEY = 'slx_media_progress_v1', SET_KEY = 'slx_media_settings_v1';
  var MAX_HIST = 120, MAX_FAV = 200;
  var SHORT_WORDS = ['短剧', '霸总', '甜宠', '重生', '逆袭', '复仇', '穿越', '战神', '闪婚'];
  var SHORT_RE = /(短剧|微短剧|爽剧|抖音短剧|红果|快手星芒)/i;

  function readRaw(kind) {
    try {
      var a = JSON.parse(localStorage.getItem(KEYS[kind] || kind) || '[]');
      return Array.isArray(a) ? a : [];
    } catch (e) { return []; }
  }
  function emit(kind) {
    try { w.dispatchEvent(new CustomEvent('slx:media-change', { detail: { kind: kind } })); } catch (e) {}
  }
  function writeRaw(kind, arr) {
    try { localStorage.setItem(KEYS[kind] || kind, JSON.stringify(arr)); } catch (e) {}
    emit(kind);
  }
  function esc(s) { return String(s == null ? '' : s); }
  function keyOf(it) {
    it = it || {};
    return esc(it.api || it.source || '') + '|' + esc(it.id || it.title || it.name || '');
  }
  function slim(it) {
    it = it || {};
    var eps = [];
    if (Array.isArray(it.episodes)) {
      eps = it.episodes.slice(0, 3).map(function (e) {
        return { name: esc(e && e.name), url: esc(e && e.url) };
      });
    }
    var out = {
      id: esc(it.id), title: esc(it.title || it.name || '未命名'),
      source: esc(it.source || it.sourceName || ''), api: esc(it.api || ''),
      typeName: esc(it.typeName || ''), year: esc(it.year || ''),
      remarks: esc(it.remarks || ''), pic: esc(it.pic || ''),
      desc: esc(it.desc || it.content || '').slice(0, 300),
      episodes: eps, updatedAt: Number(it.updatedAt || Date.now())
    };
    if (Array.isArray(it.sources)) out.sources = it.sources.slice(0, 4);
    return out;
  }
  function fromPv(it) { return slim(it); }
  function fromBox(it, api, sourceName) {
    it = it || {};
    return slim({
      id: it.id != null ? it.id : it.vod_id,
      title: it.title || it.name || it.vod_name || '',
      source: it.source || sourceName || it.sourceName || '',
      api: it.api || api || '',
      typeName: it.typeName || it.type_name || it.vod_class || '',
      year: it.year || it.vod_year || '',
      remarks: it.remarks || it.vod_remarks || '',
      pic: it.pic || it.vod_pic || '',
      desc: it.desc || it.content || it.vod_content || '',
      episodes: it.episodes || it.eps || []
    });
  }
  function list(kind) {
    return readRaw(kind).map(function (x) { return slim(x); });
  }
  function set(kind, arr) {
    var out = (arr || []).map(slim);
    if (kind === 'hist') out = out.slice(0, MAX_HIST);
    if (kind === 'favs' || kind === 'likes') out = out.slice(0, MAX_FAV);
    writeRaw(kind, out);
    return out;
  }
  function has(kind, it) {
    var k = keyOf(it);
    return readRaw(kind).some(function (x) { return keyOf(x) === k; });
  }
  function toggle(kind, it) {
    if (kind !== 'favs' && kind !== 'likes') kind = 'favs';
    var k = keyOf(it), arr = list(kind), idx = -1;
    arr.forEach(function (x, i) { if (keyOf(x) === k) idx = i; });
    if (idx >= 0) {
      arr.splice(idx, 1);
      writeRaw(kind, arr);
      return false;
    }
    arr.unshift(slim(it));
    writeRaw(kind, arr.slice(0, MAX_FAV));
    return true;
  }
  function addHistory(it) {
    if (!it) return;
    var k = keyOf(it);
    var arr = list('hist').filter(function (x) { return keyOf(x) !== k; });
    arr.unshift(slim(it));
    writeRaw('hist', arr.slice(0, MAX_HIST));
  }
  function remove(kind, it) {
    var k = typeof it === 'string' ? it : keyOf(it);
    var arr = list(kind).filter(function (x) { return keyOf(x) !== k; });
    writeRaw(kind, arr);
  }
  function readProg() {
    try { var o = JSON.parse(localStorage.getItem(PROG_KEY) || '{}'); return o && typeof o === 'object' ? o : {}; } catch (e) { return {}; }
  }
  function writeProg(o) {
    try { localStorage.setItem(PROG_KEY, JSON.stringify(o)); } catch (e) {}
    emit('progress');
  }
  function setProgress(it, epIndex, epName, pos, dur) {
    if (!it) return;
    var k = keyOf(it), all = readProg();
    var prev = all[k] || {};
    all[k] = {
      key: k, id: esc(it.id), title: esc(it.title || it.name || prev.title || '未命名'),
      source: esc(it.source || it.sourceName || prev.source || ''), api: esc(it.api || prev.api || ''),
      pic: esc(it.pic || prev.pic || ''), typeName: esc(it.typeName || prev.typeName || ''),
      epIndex: Number(epIndex == null ? (prev.epIndex || 0) : epIndex),
      epName: esc(epName || prev.epName || ''),
      position: Number(pos || 0), duration: Number(dur || prev.duration || 0),
      at: Date.now()
    };
    var keys = Object.keys(all);
    if (keys.length > MAX_HIST) {
      keys.sort(function (a, b) { return (all[b].at || 0) - (all[a].at || 0); });
      keys.slice(MAX_HIST).forEach(function (x) { delete all[x]; });
    }
    try { localStorage.setItem(PROG_KEY, JSON.stringify(all)); } catch (e) {}
    emit('progress');
  }
  function getProgress(it) {
    if (!it) return null;
    return readProg()[keyOf(it)] || null;
  }
  function progressList() {
    var all = readProg(), out = [];
    Object.keys(all).forEach(function (k) { out.push(all[k]); });
    out.sort(function (a, b) { return (b.at || 0) - (a.at || 0); });
    return out;
  }
  function clearProgress(it) {
    if (!it) return;
    var all = readProg();
    delete all[keyOf(it)];
    writeProg(all);
  }
  function isShort(it) {
    if (!it) return false;
    return SHORT_RE.test([it.typeName, it.title, it.name, it.remarks, it.desc].join(' '));
  }
  function readSettings() {
    try { return Object.assign({ autoplay: true, danmaku: true, subtitle: true, hardware: true, sync: true }, JSON.parse(localStorage.getItem(SET_KEY) || '{}')); }
    catch (e) { return { autoplay: true, danmaku: true, subtitle: true, hardware: true, sync: true }; }
  }
  function saveSettings(o) {
    try { localStorage.setItem(SET_KEY, JSON.stringify(Object.assign(readSettings(), o || {}))); } catch (e) {}
    emit('settings');
  }
  function subscribe(fn) {
    if (typeof fn !== 'function') return function () {};
    var h = function (e) { fn(e && e.detail ? e.detail.kind : 'all'); };
    w.addEventListener('slx:media-change', h);
    w.addEventListener('storage', function (e) {
      if (!e || !e.key) return;
      if (e.key === PROG_KEY) fn('progress');
      else if (e.key === KEYS.favs) fn('favs');
      else if (e.key === KEYS.likes) fn('likes');
      else if (e.key === KEYS.hist) fn('hist');
    });
    return function () { w.removeEventListener('slx:media-change', h); };
  }
  function exportAll() {
    return { favs: list('favs'), likes: list('likes'), hist: list('hist'), progress: readProg(), settings: readSettings() };
  }
  function importAll(data) {
    if (!data || typeof data !== 'object') return false;
    if (Array.isArray(data.favs)) writeRaw('favs', data.favs.map(slim));
    if (Array.isArray(data.likes)) writeRaw('likes', data.likes.map(slim));
    if (Array.isArray(data.hist)) writeRaw('hist', data.hist.map(slim));
    if (data.progress && typeof data.progress === 'object') writeProg(data.progress);
    if (data.settings && typeof data.settings === 'object') saveSettings(data.settings);
    return true;
  }

  w.SLXMedia = {
    version: '10.7.2', KEYS: KEYS, PROG_KEY: PROG_KEY, SET_KEY: SET_KEY,
    SHORT_WORDS: SHORT_WORDS, SHORT_RE: SHORT_RE,
    list: list, set: set, read: list, write: function (kind, arr) { writeRaw(kind, arr || []); },
    has: has, toggle: toggle, addHistory: addHistory, remove: remove,
    keyOf: keyOf, slim: slim, fromPv: fromPv, fromBox: fromBox,
    setProgress: setProgress, getProgress: getProgress, progressList: progressList, clearProgress: clearProgress,
    isShort: isShort, readSettings: readSettings, saveSettings: saveSettings,
    subscribe: subscribe, exportAll: exportAll, importAll: importAll
  };
})(window);
