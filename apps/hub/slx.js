/* 巳泷资源库 · 统一功能板块公共脚本 */
(function () {
  'use strict';
  const SLX = window.SLX = window.SLX || {};
  SLX.APP_VERSION = '10.7.1';
  SLX.esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  SLX.$ = (s, r) => (r || document).querySelector(s);
  SLX.$$ = (s, r) => Array.from((r || document).querySelectorAll(s));
  SLX.uid = (p) => (p || 'id') + '_' + Date.now().toString(36) + Math.random().toString(36).slice(2, 7);
  SLX.clamp = (v, a, b, d) => { const n = Number(v); return Number.isFinite(n) ? Math.max(a, Math.min(b, n)) : d; };
  SLX.fmtSize = b => { b = Number(b) || 0; const u = ['B', 'KB', 'MB', 'GB', 'TB']; let i = 0; while (b >= 1024 && i < u.length - 1) { b /= 1024; i++; } return (i ? b.toFixed(1) : b) + ' ' + u[i]; };
  SLX.timeAgo = t => { const d = Math.max(0, Date.now() - (Number(t) || 0)) / 1000; if (d < 60) return '刚刚'; if (d < 3600) return Math.floor(d / 60) + ' 分钟前'; if (d < 86400) return Math.floor(d / 3600) + ' 小时前'; if (d < 2592000) return Math.floor(d / 86400) + ' 天前'; return new Date(Number(t)).toLocaleDateString(); };
  SLX.store = {
    get(k, d) { try { const v = localStorage.getItem(k); return v == null ? d : JSON.parse(v); } catch (e) { return d; } },
    set(k, v) { try { localStorage.setItem(k, JSON.stringify(v)); return true; } catch (e) { SLX.toast('本地存储空间不足'); return false; } },
    del(k) { try { localStorage.removeItem(k); } catch (e) {} },
    keys(prefix) { const out = []; try { for (let i = 0; i < localStorage.length; i++) { const k = localStorage.key(i); if (k && (!prefix || k.indexOf(prefix) === 0)) out.push(k); } } catch (e) {} return out; }
  };
  SLX.toast = function (msg, ms) {
    let t = document.querySelector('.slx-toast');
    if (!t) { t = document.createElement('div'); t.className = 'toast slx-toast'; document.body.appendChild(t); }
    t.textContent = msg; t.classList.add('show');
    clearTimeout(t._tm); t._tm = setTimeout(() => t.classList.remove('show'), ms || 2200);
  };
  SLX.sheet = function (title, html, onMount) {
    const mask = document.createElement('div'); mask.className = 'mask';
    mask.innerHTML = '<div class="sheet" role="dialog" aria-modal="true"><button class="close" aria-label="关闭">✕</button><h3>' + SLX.esc(title) + '</h3><div class="sheet-body">' + html + '</div></div>';
    const close = () => mask.remove();
    mask.addEventListener('click', e => { if (e.target === mask || e.target.closest('.close')) close(); });
    document.body.appendChild(mask);
    if (onMount) onMount(mask.querySelector('.sheet-body'), close, mask);
    return { el: mask, close };
  };
  SLX.confirm = function (title, text, okLabel, onOk, danger) {
    SLX.sheet(title, '<p class="muted" style="margin:0 0 14px;white-space:pre-wrap">' + SLX.esc(text) + '</p><div class="row" style="justify-content:flex-end"><button class="btn" data-a>取消</button><button class="btn ' + (danger ? 'dan' : 'pri') + '" data-b>' + SLX.esc(okLabel || '确定') + '</button></div>', (body, close) => {
      body.querySelector('[data-a]').onclick = close;
      body.querySelector('[data-b]').onclick = () => { close(); onOk && onOk(); };
    });
  };
  SLX.isApp = () => !!(window.Android && typeof window.Android.httpRequest === 'function');
  SLX.native = () => (window.SilongNative && typeof window.SilongNative === 'object') ? window.SilongNative : null;
  SLX.safeJson = (s, d) => { try { return JSON.parse(s); } catch (e) { return d; } };

  SLX.http = async function (method, url, headers, body, timeoutMs) {
    headers = headers || {};
    if (window.Android && typeof window.Android.httpRequest === 'function') {
      try {
        const raw = window.Android.httpRequest(String(method || 'GET').toUpperCase(), String(url), JSON.stringify(headers), typeof body === 'string' ? body : (body == null ? '' : JSON.stringify(body)));
        const o = SLX.safeJson(raw, null) || {};
        const text = o.body != null ? String(o.body) : (o.data != null ? (typeof o.data === 'string' ? o.data : JSON.stringify(o.data)) : '');
        const ok = o.ok === true || (o.status >= 200 && o.status < 300);
        return { ok, status: Number(o.status || (ok ? 200 : 0)), text, json: SLX.safeJson(text, null), error: o.error || '' };
      } catch (e) { return { ok: false, status: 0, text: '', json: null, error: String(e) }; }
    }
    const ctl = new AbortController(); const tm = setTimeout(() => ctl.abort(), timeoutMs || 25000);
    try {
      const r = await fetch(url, { method: method || 'GET', headers, body: body == null ? undefined : (typeof body === 'string' ? body : JSON.stringify(body)), signal: ctl.signal, mode: 'cors', credentials: 'omit' });
      const text = await r.text();
      return { ok: r.ok, status: r.status, text, json: SLX.safeJson(text, null), error: '' };
    } catch (e) { return { ok: false, status: 0, text: '', json: null, error: String(e && e.message || e) }; }
    finally { clearTimeout(tm); }
  };
  SLX.apiConfig = function () {
    const c = SLX.store.get('slx_api_config', {}) || {};
    return { endpoint: c.endpoint || '', key: c.key || '', model: c.model || '', vtKey: c.vtKey || '', gsbKey: c.gsbKey || '' };
  };
  SLX.saveApiConfig = function (c) { SLX.store.set('slx_api_config', Object.assign(SLX.apiConfig(), c || {})); };
  /* OpenAI 兼容接口 / 自建后端统一调用 */
  SLX.aiChat = async function (prompt, opts) {
    opts = opts || {};
    const cfg = SLX.apiConfig();
    const endpoint = (opts.endpoint || cfg.endpoint || '').replace(/\/+$/, '');
    if (!endpoint) return { ok: false, error: '尚未配置 API 地址' };
    const url = /\/chat\/completions$/.test(endpoint) ? endpoint : endpoint + '/chat/completions';
    const headers = { 'Content-Type': 'application/json' };
    if (cfg.key && !opts.noKey) headers.Authorization = 'Bearer ' + cfg.key;
    const payload = { model: opts.model || cfg.model || 'gpt-4o-mini', messages: opts.messages || [{ role: 'user', content: prompt }], temperature: opts.temperature == null ? 0.7 : opts.temperature, stream: false };
    const r = await SLX.http('POST', url, headers, JSON.stringify(payload), opts.timeout || 90000);
    if (!r.ok) return { ok: false, error: r.error || ('HTTP ' + r.status), raw: r.text };
    const j = r.json || {};
    const text = (((j.choices || [])[0] || {}).message || {}).content || j.text || j.output || '';
    return { ok: !!text, text, raw: r.text, json: j };
  };
  SLX.downloadBlob = function (name, blob) {
    try {
      const a = document.createElement('a'); const u = URL.createObjectURL(blob);
      a.href = u; a.download = name; a.style.display = 'none'; document.body.appendChild(a); a.click();
      setTimeout(() => { URL.revokeObjectURL(u); a.remove(); }, 1500);
      SLX.toast('已导出：' + name);
    } catch (e) { SLX.toast('导出失败：' + e.message); }
  };
  SLX.downloadText = (name, text, mime) => SLX.downloadBlob(name, new Blob([text], { type: mime || 'application/json;charset=utf-8' }));
  SLX.pickFile = function (accept, multiple) {
    return new Promise(resolve => {
      const inp = document.createElement('input'); inp.type = 'file'; inp.accept = accept || ''; inp.multiple = !!multiple; inp.style.display = 'none';
      inp.onchange = () => { resolve(multiple ? Array.from(inp.files || []) : (inp.files && inp.files[0]) || null); inp.remove(); };
      document.body.appendChild(inp); inp.click();
    });
  };
  SLX.readDataURL = f => new Promise((res, rej) => { const r = new FileReader(); r.onload = () => res(r.result); r.onerror = rej; r.readAsDataURL(f); });
  SLX.readText = f => new Promise((res, rej) => { const r = new FileReader(); r.onload = () => res(String(r.result || '')); r.onerror = rej; r.readAsText(f); });
  SLX.sha256 = async function (buf) {
    try {
      if (window.crypto && crypto.subtle) { const h = await crypto.subtle.digest('SHA-256', buf); return Array.from(new Uint8Array(h)).map(b => b.toString(16).padStart(2, '0')).join(''); }
    } catch (e) {}
    // 简易回退哈希（非加密，仅用于本地指纹）
    const u = new Uint8Array(buf); let h1 = 0x811c9dc5, h2 = 0x1000193;
    for (let i = 0; i < u.length; i++) { h1 = ((h1 ^ u[i]) * 0x01000193) >>> 0; h2 = ((h2 + u[i] * (i % 251 + 1)) * 0x85ebca6b) >>> 0; }
    return (h1 >>> 0).toString(16).padStart(8, '0') + (h2 >>> 0).toString(16).padStart(8, '0') + (u.length >>> 0).toString(16).padStart(8, '0');
  };
  SLX.copy = async function (text) {
    try { await navigator.clipboard.writeText(text); SLX.toast('已复制'); }
    catch (e) { const t = document.createElement('textarea'); t.value = text; document.body.appendChild(t); t.select(); try { document.execCommand('copy'); SLX.toast('已复制'); } catch (_) {} t.remove(); }
  };
  SLX.openExternal = function (url) {
    url=String(url||'');
    if (!/^(https?:\/\/|magnet:|ed2k:|thunder:)/i.test(url)) { SLX.toast('仅支持 http/https 或 magnet:/ed2k: 链接'); return; }
    try { if (window.SilongNative && typeof window.SilongNative.openExternal === 'function') { window.SilongNative.openExternal(url); return; } } catch (e) {}
    if (window.Android && typeof window.Android.openExternalUrl === 'function') { try { window.Android.openExternalUrl(url); return; } catch (e) {} }
    if (/^https?:\/\//i.test(url)) window.open(url, '_blank', 'noopener'); else { try { location.href = url; } catch (e) {} }
  };
  SLX.back = function () { location.href = '../../index.html'; };

  /* 本地局域网桥：自动调用原生 SilongNative（若存在） */
  SLX.lan = {
    available() { return !!(SLX.native() && typeof SLX.native().getLanInfo === 'function'); },
    start() { try { return SLX.safeJson(SLX.native().startLanHub(), { ok: false }); } catch (e) { return { ok: false, error: String(e) }; } },
    info() { try { return SLX.safeJson(SLX.native().getLanInfo(), { ok: false }); } catch (e) { return { ok: false, error: String(e) }; } },
    discover() { try { return SLX.safeJson(SLX.native().discoverPeers(1800), { ok: false, peers: [] }); } catch (e) { return { ok: false, peers: [], error: String(e) }; } },
    openAccessibility() { try { return SLX.native().openAccessibilitySettings(); } catch (e) { return false; } },
    hasAccessibility() { try { return !!(SLX.native() && SLX.native().isAccessibilityEnabled()); } catch (e) { return false; } }
  };

  /* 通用底部导航（新模块统一体验） */
  SLX.mountBottom = function (items, active) {
    if (document.querySelector('.nav-bottom')) return;
    const nav = document.createElement('div'); nav.className = 'nav-bottom';
    nav.innerHTML = items.map(it => '<button class="' + (it.id === active ? 'on' : '') + '" data-id="' + SLX.esc(it.id) + '">' + SLX.esc(it.label) + '</button>').join('');
    nav.onclick = e => { const b = e.target.closest('button[data-id]'); if (!b) return; const it = items.find(x => x.id === b.dataset.id); if (it && it.onClick) it.onClick(); };
    document.body.appendChild(nav);
  };
})();