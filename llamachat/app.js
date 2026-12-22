import { Wllama } from './vendor/wllama.js';

const CONFIG_PATHS = {
  default: new URL('./vendor/wllama.wasm', window.location.href).href,
};

const KEYS = {
  settings: 'llama_chat_settings_v1',
  messages: 'llama_chat_messages_v1',
  theme: 'llama_chat_theme_v1',
};

const DB_NAME = 'llama_chat_fs_v1';
const STORE_NAME = 'models';
const MAX_STORED_MESSAGES = 80;
const MAX_SCAN_DEPTH = 6;
const MAX_SCAN_FILES = 2500;

const DEFAULT_SETTINGS = {
  systemPrompt: '你是巳泷酒馆，一个完全在浏览器本地运行的 AI 助手。请使用和用户相同的语言回答，表达自然、直接、准确。',
  temperature: 0.7,
  topP: 0.9,
  maxTokens: 512,
  contextSize: 2048,
  threads: clampThreads(navigator.hardwareConcurrency || 4),
  gpuLayers: 'auto',
};

function clampThreads(n) {
  const allowed = [1, 2, 3, 4, 6, 8];
  const v = Math.max(1, Math.min(8, Math.round(Number(n) || 4)));
  return allowed.reduce((best, x) => Math.abs(x - v) < Math.abs(best - v) ? x : best, 4);
}

const $ = (id) => document.getElementById(id);

const els = {
  app: $('app'),
  engineNote: $('engineNote'),
  modelPill: $('modelPill'),
  statusDot: $('statusDot'),
  modelName: $('modelName'),
  themeBtn: $('themeBtn'),
  themeIcon: $('themeIcon'),
  newChatBtn: $('newChatBtn'),
  chatScroll: $('chatScroll'),
  emptyState: $('emptyState'),
  messages: $('messages'),
  emptyPickBtn: $('emptyPickBtn'),
  emptyUploadBtn: $('emptyUploadBtn'),
  input: $('input'),
  composer: $('composer'),
  settingsBtn: $('settingsBtn'),
  composerHint: $('composerHint'),
  sendBtn: $('sendBtn'),
  stopBtn: $('stopBtn'),
  modelModal: $('modelModal'),
  modelCurrent: $('modelCurrent'),
  scanDeviceBtn: $('scanDeviceBtn'),
  uploadModelBtn: $('uploadModelBtn'),
  clearListBtn: $('clearListBtn'),
  fileInput: $('fileInput'),
  folderInput: $('folderInput'),
  dropzone: $('dropzone'),
  scanNote: $('scanNote'),
  recentSection: $('recentSection'),
  recentList: $('recentList'),
  recentCount: $('recentCount'),
  scanCount: $('scanCount'),
  modelFilter: $('modelFilter'),
  modelList: $('modelList'),
  modelEmpty: $('modelEmpty'),
  settingsModal: $('settingsModal'),
  setSystem: $('setSystem'),
  setTemp: $('setTemp'),
  tempOut: $('tempOut'),
  setTopP: $('setTopP'),
  topPOut: $('topPOut'),
  setMaxTokens: $('setMaxTokens'),
  setCtx: $('setCtx'),
  setThreads: $('setThreads'),
  setGpu: $('setGpu'),
  clearChatBtn: $('clearChatBtn'),
  resetSettingsBtn: $('resetSettingsBtn'),
  saveSettingsBtn: $('saveSettingsBtn'),
  toast: $('toast'),
};

const state = {
  wllama: null,
  loaded: null,          // { name, size, info, groupId }
  loading: false,
  loadingName: '',
  generating: false,
  abortController: null,
  messages: loadMessages(),
  discovered: new Map(),
  recent: [],
  settings: loadSettings(),
  scanning: false,
  toastTimer: null,
  streamRaf: null,
  streamIndex: -1,
};

/* ============================================================
 * 基础工具
 * ============================================================ */

function escapeHtml(s) {
  return String(s)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function fmtSize(bytes) {
  const n = Number(bytes) || 0;
  if (n < 1024) return `${n} B`;
  if (n < 1024 * 1024) return `${(n / 1024).toFixed(1)} KB`;
  if (n < 1024 * 1024 * 1024) return `${(n / 1024 / 1024).toFixed(n < 10 * 1024 * 1024 ? 1 : 0)} MB`;
  return `${(n / 1024 / 1024 / 1024).toFixed(2)} GB`;
}

function fmtTime(ts) {
  if (!ts) return '';
  const d = new Date(ts);
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
}

function shortName(name, max = 26) {
  const s = String(name || '');
  return s.length > max ? s.slice(0, max - 1) + '…' : s;
}

function showToast(text, ms = 2600) {
  clearTimeout(state.toastTimer);
  els.toast.textContent = text;
  els.toast.hidden = false;
  state.toastTimer = setTimeout(() => { els.toast.hidden = true; }, ms);
}

function loadSettings() {
  let saved = {};
  try { saved = JSON.parse(localStorage.getItem(KEYS.settings) || '{}') || {}; } catch (e) {}
  const s = { ...DEFAULT_SETTINGS, ...saved };
  s.temperature = clampNumber(s.temperature, 0, 1.5, DEFAULT_SETTINGS.temperature);
  s.topP = clampNumber(s.topP, 0.1, 1, DEFAULT_SETTINGS.topP);
  s.maxTokens = [128, 256, 512, 1024, 2048, 4096].includes(Number(s.maxTokens))
    ? Number(s.maxTokens) : DEFAULT_SETTINGS.maxTokens;
  s.contextSize = [1024, 2048, 4096, 8192].includes(Number(s.contextSize)) ? Number(s.contextSize) : 2048;
  s.threads = clampThreads(s.threads);
  if (!['auto', '0', '8', '16', '24', '32'].includes(String(s.gpuLayers))) {
    s.gpuLayers = 'auto';
  }
  return s;
}

function clampNumber(v, min, max, fallback) {
  const n = Number(v);
  if (!Number.isFinite(n)) return fallback;
  return Math.min(max, Math.max(min, n));
}

function saveSettings() {
  try { localStorage.setItem(KEYS.settings, JSON.stringify(state.settings)); } catch (e) {}
}

function loadMessages() {
  try {
    const arr = JSON.parse(localStorage.getItem(KEYS.messages) || '[]');
    if (!Array.isArray(arr)) return [];
    return arr
      .filter(m => m && (m.role === 'user' || m.role === 'assistant') && typeof m.content === 'string')
      .slice(-MAX_STORED_MESSAGES);
  } catch (e) {
    return [];
  }
}

function saveMessages() {
  try {
    const trimmed = state.messages
      .filter(m => m.role === 'user' || (m.content && m.content.trim()))
      .slice(-MAX_STORED_MESSAGES)
      .map(m => ({
        role: m.role,
        content: m.content,
        ts: m.ts || Date.now(),
        stats: m.stats || undefined,
      }));
    localStorage.setItem(KEYS.messages, JSON.stringify(trimmed));
  } catch (e) {
    // 存储满时忽略，不影响当前对话
  }
}

/* ============================================================
 * 主题
 * ============================================================ */

const SUN_ICON = '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.42 1.42M17.65 17.65l1.42 1.42M2 12h2M20 12h2M4.93 19.07l1.42-1.42M17.65 6.35l1.42-1.42"/>';
const MOON_ICON = '<path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79Z"/>';

function applyTheme(theme) {
  const value = theme === 'dark' ? 'dark' : 'light';
  document.documentElement.setAttribute('data-theme', value);
  els.themeIcon.innerHTML = value === 'dark' ? SUN_ICON : MOON_ICON;
  try { localStorage.setItem(KEYS.theme, value); } catch (e) {}
}

/* ============================================================
 * Markdown 渲染（安全转义，无外部依赖）
 * ============================================================ */

function inlineMd(escaped) {
  return escaped
    .replace(/`([^`\n]+)`/g, '<code>$1</code>')
    .replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
    .replace(/(^|[^*])\*([^*\n]+)\*(?!\*)/g, '$1<em>$2</em>')
    .replace(/\[([^\]]+)\]\((https?:\/\/[^\s)]+)\)/g, '<a href="$2" target="_blank" rel="noopener noreferrer">$1</a>');
}

function renderMarkdown(src) {
  let text = String(src || '');
  if (!text) return '';

  const codeBlocks = [];
  text = text.replace(/```([^\n`]*)\n?([\s\S]*?)```/g, (m, lang, code) => {
    const idx = codeBlocks.length;
    codeBlocks.push({ lang: String(lang || '').trim(), code });
    return `\u0000CB${idx}\u0000`;
  });

  const lines = escapeHtml(text).split('\n');
  const out = [];
  let listType = null;

  const closeList = () => {
    if (listType) { out.push(`</${listType}>`); listType = null; }
  };

  for (const rawLine of lines) {
    const cbMatch = rawLine.match(/^\u0000CB(\d+)\u0000$/);
    if (cbMatch) {
      closeList();
      const { lang, code } = codeBlocks[Number(cbMatch[1])];
      const encoded = encodeURIComponent(code);
      out.push(
        `<div class="code-block"><div class="code-head"><span>${escapeHtml(lang || 'code')}</span>` +
        `<button class="copy-code" type="button" data-code="${encoded}">复制</button></div>` +
        `<pre><code>${escapeHtml(code)}</code></pre></div>`
      );
      continue;
    }

    const line = rawLine;
    const trimmed = line.trim();

    if (!trimmed) {
      closeList();
      continue;
    }

    const h = trimmed.match(/^(#{1,3})\s+(.+)$/);
    if (h) {
      closeList();
      const level = h[1].length;
      out.push(`<h${level}>${inlineMd(h[2])}</h${level}>`);
      continue;
    }

    const quote = trimmed.match(/^&gt;\s?(.*)$/);
    if (quote) {
      closeList();
      out.push(`<blockquote>${inlineMd(quote[1])}</blockquote>`);
      continue;
    }

    const ul = trimmed.match(/^[-*]\s+(.+)$/);
    if (ul) {
      if (listType !== 'ul') { closeList(); out.push('<ul>'); listType = 'ul'; }
      out.push(`<li>${inlineMd(ul[1])}</li>`);
      continue;
    }

    const ol = trimmed.match(/^\d+[.)]\s+(.+)$/);
    if (ol) {
      if (listType !== 'ol') { closeList(); out.push('<ol>'); listType = 'ol'; }
      out.push(`<li>${inlineMd(ol[1])}</li>`);
      continue;
    }

    closeList();
    out.push(`<p>${inlineMd(trimmed)}</p>`);
  }
  closeList();
  return out.join('');
}

/* ============================================================
 * 消息渲染
 * ============================================================ */

const LOGO_SVG = '<svg viewBox="0 0 512 512" aria-hidden="true"><g transform="translate(5.325 -2.048) scale(0.8192)"><path d="M600 392L504.249 558L504.137 557.929C487.252 584.069 458.193 600 426.864 600H120L240 392H600Z" fill="currentColor"/><path d="M240 392H0L199.602 46.0254C216.032 17.5463 246.411 3.25756e-05 279.29 0H466.154L240 392Z" fill="currentColor"/></g></svg>';

function messageRow(msg, index) {
  if (msg.role === 'user') {
    return `<div class="msg msg--user" data-index="${index}">
      <div class="msg-bubble">${escapeHtml(msg.content)}</div>
    </div>`;
  }
  const isStreaming = state.generating && index === state.messages.length - 1 && msg.role === 'assistant';
  const stat = msg.stats ? `<span class="msg-stat">${escapeHtml(msg.stats)}</span>` : '';
  return `<div class="msg msg--assistant${isStreaming ? ' streaming' : ''}" data-index="${index}">
    <div class="msg-avatar">${LOGO_SVG}</div>
    <div class="msg-bubble">
      <div class="msg-meta"><strong>巳泷酒馆</strong><span>${fmtTime(msg.ts)}</span>${stat}</div>
      <div class="msg-content">${renderMarkdown(msg.content)}</div>
      ${msg.error ? `<div class="msg-error">${escapeHtml(msg.error)}</div>` : ''}
      <div class="msg-footer">
        <button class="copy-btn" type="button" data-copy-index="${index}">复制</button>
      </div>
    </div>
  </div>`;
}

function renderMessages() {
  els.emptyState.hidden = state.messages.length > 0;
  els.messages.innerHTML = state.messages.map(messageRow).join('');
  scrollToBottom(false);
}

function updateStreamingNode(index) {
  const msg = state.messages[index];
  const node = els.messages.querySelector(`.msg[data-index="${index}"]`);
  if (!msg || !node) return;
  const content = node.querySelector('.msg-content');
  if (content) content.innerHTML = renderMarkdown(msg.content);
  const stat = node.querySelector('.msg-stat');
  if (stat && msg.stats) stat.textContent = msg.stats;
  const errorEl = node.querySelector('.msg-error');
  if (msg.error && !errorEl) {
    const div = document.createElement('div');
    div.className = 'msg-error';
    div.textContent = msg.error;
    const bubble = node.querySelector('.msg-bubble');
    const footer = node.querySelector('.msg-footer');
    if (bubble && footer) bubble.insertBefore(div, footer);
  } else if (errorEl && !msg.error) {
    errorEl.remove();
  }
  if (!state.generating || index !== state.messages.length - 1) node.classList.remove('streaming');
}

function scheduleStreamUpdate(index) {
  if (state.streamRaf) return;
  state.streamIndex = index;
  state.streamRaf = requestAnimationFrame(() => {
    state.streamRaf = null;
    updateStreamingNode(state.streamIndex);
    scrollToBottom(true);
  });
}

function scrollToBottom(ifNearBottom = true) {
  const el = els.chatScroll;
  if (ifNearBottom) {
    const near = el.scrollHeight - el.scrollTop - el.clientHeight < 160;
    if (!near) return;
  }
  requestAnimationFrame(() => { el.scrollTop = el.scrollHeight; });
}

/* ============================================================
 * 模型分组 / 发现
 * ============================================================ */

function splitShardInfo(name) {
  const m = String(name).match(/^(.*)-(\d{5})-of-(\d{5})\.gguf$/i);
  if (!m) return null;
  return { base: m[1], index: Number(m[2]), total: Number(m[3]) };
}

function collectModelGroups(fileItems) {
  const groups = new Map();

  for (const item of fileItems) {
    const file = item.file;
    if (!file || !/\.gguf$/i.test(file.name)) continue;
    const path = item.path || file.name;
    const shard = splitShardInfo(file.name);

    if (shard && shard.total >= 2) {
      const key = `split:${item.groupPrefix || path.replace(/\/[^/]*$/, '')}:${shard.base}`;
      let g = groups.get(key);
      if (!g) {
        g = {
          id: key,
          name: shard.base + '.gguf',
          path,
          files: [],
          handles: item.handle ? [item.handle] : [],
          totalShards: shard.total,
          complete: false,
          size: 0,
          source: item.source || 'upload',
          split: true,
        };
        groups.set(key, g);
      }
      g.files.push({ file, index: shard.index, handle: item.handle });
      if (item.handle) g.handles.push(item.handle);
      g.size += file.size;
      g.complete = g.files.length === g.totalShards &&
        new Set(g.files.map(x => x.index)).size === g.totalShards;
    } else {
      const key = `single:${path}`;
      if (groups.has(key)) continue;
      groups.set(key, {
        id: key,
        name: file.name,
        path,
        files: [{ file, index: 0, handle: item.handle }],
        handles: item.handle ? [item.handle] : [],
        totalShards: 1,
        complete: true,
        size: file.size,
        source: item.source || 'upload',
        split: false,
      });
    }
  }

  return Array.from(groups.values()).map(g => {
    if (g.split) {
      g.files.sort((a, b) => a.index - b.index);
      g.handles = g.files.map(x => x.handle).filter(Boolean);
    }
    return g;
  });
}

function addDiscovered(groups) {
  let added = 0;
  for (const g of groups) {
    state.discovered.set(g.id, g);
    added++;
  }
  renderModelList();
  return added;
}

function updateScanNote(text, active = false) {
  els.scanNote.textContent = text;
  els.scanNote.classList.toggle('active', active);
}

function renderModelList() {
  const filter = (els.modelFilter.value || '').trim().toLowerCase();
  const all = Array.from(state.discovered.values())
    .filter(g => !filter || (g.path + ' ' + g.name).toLowerCase().includes(filter))
    .sort((a, b) => {
      if (a.complete !== b.complete) return a.complete ? -1 : 1;
      return a.size - b.size;
    });

  els.scanCount.textContent = `${state.discovered.size} 个`;

  if (!all.length) {
    els.modelList.innerHTML = '';
    els.modelEmpty.hidden = false;
    els.modelEmpty.textContent = state.discovered.size
      ? '没有匹配筛选条件的模型。'
      : '还没有模型。点击上方「扫描设备模型」选择模型文件夹，或「上传 GGUF 文件」。';
    return;
  }

  els.modelEmpty.hidden = true;
  els.modelList.innerHTML = all.slice(0, 160).map(g => {
    const loaded = state.loaded && state.loaded.groupId === g.id;
    const loadingThis = state.loading && state.loadingName === g.name;
    const badges = [];
    if (g.split) badges.push(`<span class="badge">${g.files.length}/${g.totalShards} 分片</span>`);
    if (!g.complete) badges.push('<span class="badge badge--warn">分片不完整</span>');
    if (g.size > 2.2 * 1024 * 1024 * 1024) badges.push('<span class="badge badge--warn">大模型</span>');
    if (loaded) badges.push('<span class="badge badge--ok">已加载</span>');

    return `<div class="model-item${loaded ? ' is-loaded' : ''}">
      <div class="model-badge-icon">${g.split ? `${g.totalShards}<br>分片` : 'GGUF'}</div>
      <div class="model-info">
        <span class="model-name" title="${escapeHtml(g.name)}">${escapeHtml(g.name)}</span>
        <div class="model-meta">
          <span>${fmtSize(g.size)}</span>
          ${badges.join('')}
          <span class="model-path" title="${escapeHtml(g.path)}">${escapeHtml(g.path)}</span>
        </div>
      </div>
      <button class="model-load-btn" type="button" data-load-id="${escapeHtml(g.id)}"
        ${(!g.complete || state.loading || state.generating) ? 'disabled' : ''}>
        ${loadingThis ? '加载中…' : loaded ? '重新加载' : '加载'}
      </button>
    </div>`;
  }).join('');
}

/* ============================================================
 * IndexedDB：记住扫描到文件的句柄
 * ============================================================ */

let dbPromise = null;

function openDb() {
  if (!('indexedDB' in window)) return Promise.reject(new Error('当前浏览器不支持 IndexedDB'));
  if (!dbPromise) {
    dbPromise = new Promise((resolve, reject) => {
      const req = indexedDB.open(DB_NAME, 1);
      req.onupgradeneeded = () => {
        const db = req.result;
        if (!db.objectStoreNames.contains(STORE_NAME)) {
          db.createObjectStore(STORE_NAME, { keyPath: 'id' });
        }
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error || new Error('IndexedDB 打开失败'));
    });
  }
  return dbPromise;
}

async function dbGetAll() {
  try {
    const db = await openDb();
    return await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readonly');
      const req = tx.objectStore(STORE_NAME).getAll();
      req.onsuccess = () => resolve(req.result || []);
      req.onerror = () => reject(req.error);
    });
  } catch (e) {
    return [];
  }
}

async function dbPut(record) {
  try {
    const db = await openDb();
    await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readwrite');
      tx.objectStore(STORE_NAME).put(record);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  } catch (e) {
    // 有些浏览器不允许持久化句柄，不影响本次加载
  }
}

async function dbDelete(id) {
  try {
    const db = await openDb();
    await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readwrite');
      tx.objectStore(STORE_NAME).delete(id);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  } catch (e) {}
}

async function dbClear() {
  try {
    const db = await openDb();
    await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readwrite');
      tx.objectStore(STORE_NAME).clear();
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  } catch (e) {}
}

async function saveRecentHandleGroup(group) {
  if (group.source !== 'scan' || !group.handles || !group.handles.length) return;
  // 将同一目录下最近使用的记录限制在 12 条
  const all = await dbGetAll();
  const record = {
    id: group.id,
    name: group.name,
    path: group.path,
    size: group.size,
    totalShards: group.totalShards,
    split: group.split,
    handles: group.handles,
    updatedAt: Date.now(),
  };
  await dbPut(record);
  const merged = [record, ...all.filter(x => x.id !== record.id)]
    .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0));
  for (const old of merged.slice(12)) await dbDelete(old.id);
  await refreshRecent();
}

async function refreshRecent() {
  const all = await dbGetAll();
  state.recent = all
    .filter(r => r && Array.isArray(r.handles) && r.handles.length)
    .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0));
  renderRecent();
}

function renderRecent() {
  if (!state.recent.length) {
    els.recentSection.hidden = true;
    els.recentList.innerHTML = '';
    return;
  }
  els.recentSection.hidden = false;
  els.recentCount.textContent = `${state.recent.length} 个`;
  els.recentList.innerHTML = state.recent.map(r => `
    <div class="recent-item">
      <div class="recent-info">
        <span class="recent-name" title="${escapeHtml(r.name)}">${escapeHtml(r.name)}</span>
        <span class="recent-meta">${fmtSize(r.size)}${r.split ? ` · ${r.handles.length} 分片` : ''} · ${escapeHtml(r.path || '')}</span>
      </div>
      <button class="btn btn--sm" type="button" data-recent-load="${escapeHtml(r.id)}" ${state.loading ? 'disabled' : ''}>加载</button>
      <button class="icon-btn" type="button" data-recent-remove="${escapeHtml(r.id)}" title="移除记录" aria-label="移除记录" style="width:34px;height:34px;box-shadow:none">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6M10 11v5M14 11v5"/></svg>
      </button>
    </div>
  `).join('');
}

/* ============================================================
 * 扫描设备 / 上传模型
 * ============================================================ */

function isSkippableDir(name) {
  return !name ||
    name.startsWith('.') ||
    name === 'node_modules' ||
    name === 'Android/data' ||
    name === 'Android/obb';
}

async function walkDirectory(dirHandle, prefix, depth, out, counter) {
  if (depth > MAX_SCAN_DEPTH || out.length >= MAX_SCAN_FILES) return;
  let entries;
  try { entries = dirHandle.entries(); } catch (e) { return; }
  try {
    for await (const [name, handle] of entries) {
      if (out.length >= MAX_SCAN_FILES) break;
      if (isSkippableDir(name)) continue;
      counter.scanned++;
      if (counter.scanned % 40 === 0) {
        updateScanNote(`正在扫描… 已检查 ${counter.scanned} 项，发现 ${out.length} 个 GGUF 模型`, true);
        await new Promise(r => setTimeout(r, 0));
      }
      if (handle.kind === 'file') {
        if (/\.gguf$/i.test(name)) {
          try {
            const file = await handle.getFile();
            out.push({
              file,
              path: `${prefix}/${name}`,
              handle,
              groupPrefix: prefix,
              source: 'scan',
            });
          } catch (e) {}
        }
      } else if (handle.kind === 'directory') {
        if (depth + 1 > MAX_SCAN_DEPTH) continue;
        // 跳过 Android 系统数据目录，避免整机扫描卡住
        if (/(^|\/)Android\/(data|obb)$/i.test(prefix + '/' + name)) continue;
        await walkDirectory(handle, `${prefix}/${name}`, depth + 1, out, counter);
      }
    }
  } catch (e) {
    // 某些目录无权限，跳过即可
  }
}

async function scanDevice() {
  if (state.loading || state.scanning) return;
  if (typeof window.showDirectoryPicker !== 'function') {
    updateScanNote('当前浏览器不支持直接扫描文件夹，请在文件选择器里多选 GGUF 文件（推荐 Chrome / Edge）。', true);
    showToast('当前浏览器不支持扫描文件夹，请多选 GGUF 文件', 3200);
    try { els.folderInput.click(); } catch (e) {}
    return;
  }

  try {
    const dir = await window.showDirectoryPicker({ mode: 'read' });
    state.scanning = true;
    els.scanDeviceBtn.disabled = true;
    updateScanNote(`正在扫描「${dir.name}」中的 GGUF 模型…`, true);
    const out = [];
    const counter = { scanned: 0 };
    await walkDirectory(dir, dir.name, 0, out, counter);
    if (!out.length) {
      updateScanNote(`扫描完成：在「${dir.name}」里没有找到 .gguf 模型文件。`, true);
      showToast('没有找到 GGUF 模型，请换一个文件夹试试');
      return;
    }
    const groups = collectModelGroups(out);
    addDiscovered(groups);
    updateScanNote(`扫描完成：找到 ${groups.length} 个模型（共 ${out.length} 个 GGUF 文件）。点击列表里的「加载」即可开始聊天。`);
    showToast(`找到 ${groups.length} 个 GGUF 模型`);
    if (groups.length === 1 && groups[0].complete && !state.loaded && !state.generating) {
      loadModelGroup(groups[0]);
    }
  } catch (e) {
    if (e && e.name === 'AbortError') {
      updateScanNote('已取消扫描。你仍然可以点击「上传 GGUF 文件」选择模型。');
    } else {
      updateScanNote('无法读取该文件夹：' + (e && e.message ? e.message : '权限被拒绝'), true);
    }
  } finally {
    state.scanning = false;
    els.scanDeviceBtn.disabled = state.loading;
  }
}

function handleFolderInput() {
  if (state.loading) { showToast('模型正在加载中，请稍候'); return; }
  const files = Array.from(els.folderInput.files || []);
  els.folderInput.value = '';
  if (!files.length) return;
  const items = files
    .filter(f => /\.gguf$/i.test(f.name))
    .map(f => ({
      file: f,
      path: f.webkitRelativePath || f.name,
      groupPrefix: (f.webkitRelativePath || f.name).replace(/\/[^/]*$/, ''),
      source: 'folder-input',
    }));
  if (!items.length) {
    updateScanNote('所选文件夹里没有 .gguf 模型文件。', true);
    showToast('没有找到 GGUF 模型');
    return;
  }
  const groups = collectModelGroups(items);
  addDiscovered(groups);
  updateScanNote(`已从文件夹扫描到 ${groups.length} 个模型（${items.length} 个 GGUF 文件）。点击列表里的「加载」即可开始聊天。`);
  showToast(`找到 ${groups.length} 个 GGUF 模型`);
  if (groups.length === 1 && groups[0].complete && !state.loaded && !state.generating) {
    loadModelGroup(groups[0]);
  }
}

function handleUploadedFiles(fileList) {
  if (state.loading) { showToast('模型正在加载中，请稍候'); return; }
  const files = Array.from(fileList || []);
  if (!files.length) return;
  const ggufs = files.filter(f => /\.gguf$/i.test(f.name));
  if (!ggufs.length) {
    showToast('请选择 .gguf 模型文件');
    return;
  }
  const items = ggufs.map(f => ({
    file: f,
    path: f.name,
    groupPrefix: '',
    source: 'upload',
  }));
  const groups = collectModelGroups(items);
  addDiscovered(groups);
  els.modelFilter.value = '';
  renderModelList();
  updateScanNote(`已读取 ${groups.length} 个模型（${ggufs.length} 个 GGUF 文件），点击「加载」即可开始聊天。`);
  if (groups.length === 1 && groups[0].complete) {
    loadModelGroup(groups[0]);
  } else if (groups.some(g => !g.complete)) {
    showToast('检测到不完整的分片，请一次选中全部分片文件');
  } else {
    showToast(`发现 ${groups.length} 个模型，请选择要加载的一个`);
  }
}

/* ============================================================
 * 加载模型
 * ============================================================ */

async function disposeEngine() {
  if (state.wllama) {
    const old = state.wllama;
    state.wllama = null;
    try { await old.exit(); } catch (e) {}
  }
}

function explainModelError(err) {
  const msg = (err && err.message) ? String(err.message) : String(err || '未知错误');
  if (/memory|alloc|out of memory|oom|bad_alloc/i.test(msg)) {
    return '内存不足：这个模型对当前设备太大了。建议换更小的 Q4 量化模型，或在参数里把上下文调到 1024。';
  }
  if (/gguf|magic|invalid|version/i.test(msg)) {
    return '模型加载失败：文件可能不是有效的 GGUF，或下载不完整。';
  }
  if (/sharedarraybuffer|thread|jspi|simd|wasm/i.test(msg)) {
    return '当前浏览器运行环境不支持该 WASM 特性，请更新 Chrome / Edge 后重试。';
  }
  return `模型加载失败：${msg}`;
}

function setLoadingUI(loading, name = '') {
  state.loading = loading;
  state.loadingName = loading ? name : '';
  updateHeaderUI();
  renderModelList();
  renderRecent();
  els.scanDeviceBtn.disabled = loading || state.scanning;
  if (els.recentList) {
    els.recentList.querySelectorAll('button').forEach(b => {
      if (b.dataset.recentLoad) b.disabled = loading;
    });
  }
  if (loading) {
    els.modelCurrent.className = 'model-current loading';
    els.modelCurrent.textContent = `正在加载 ${name} … 请稍候，模型只在本机内存中加载`;
  } else if (state.loaded) {
    els.modelCurrent.className = 'model-current loaded';
    const info = state.loaded.info || {};
    els.modelCurrent.textContent = `已加载：${state.loaded.name} · ${fmtSize(state.loaded.size)} · ctx ${info.n_ctx || state.settings.contextSize}`;
  } else {
    els.modelCurrent.className = 'model-current';
    els.modelCurrent.textContent = '尚未加载模型';
  }
  updateComposerState();
}

function updateHeaderUI() {
  if (state.loading) {
    els.modelName.textContent = '加载中…';
    els.statusDot.className = 'status-dot loading';
  } else if (state.loaded) {
    els.modelName.textContent = shortName(state.loaded.name, 22);
    els.modelPill.title = `当前模型：${state.loaded.name}（点击切换）`;
    els.statusDot.className = 'status-dot loaded';
  } else {
    els.modelName.textContent = '选择模型';
    els.modelPill.title = '选择、上传或扫描本地模型';
    els.statusDot.className = 'status-dot';
  }

  const gpu = ('gpu' in navigator);
  if (state.generating) els.engineNote.textContent = '正在生成回答 · 本机推理';
  else if (gpu) els.engineNote.textContent = '本地 GGUF · WebGPU / WASM · 无需终端';
  else els.engineNote.textContent = '本地 GGUF · WASM CPU · 无需终端和端口';
}

async function loadModelGroup(group) {
  if (!group || !group.files || !group.files.length || state.loading || state.generating) return;
  if (!group.complete) {
    showToast('分片不完整，请一次选中该模型的全部分片');
    return;
  }
  openModelModal();
  setLoadingUI(true, group.name);

  try {
    await disposeEngine();
    const engine = new Wllama(CONFIG_PATHS, {
      logger: {
        debug: () => {},
        log: () => {},
        warn: (...args) => console.warn('[wllama]', ...args),
        error: (...args) => console.error('[wllama]', ...args),
      },
    });
    const params = {
      n_ctx: Number(state.settings.contextSize) || 2048,
      n_threads: Number(state.settings.threads) || 4,
    };
    if (state.settings.gpuLayers !== 'auto') {
      params.n_gpu_layers = Number(state.settings.gpuLayers) || 0;
    }
    const blobs = group.files.map(f => f.file);
    await engine.loadModel(blobs, params);
    let info = {};
    try { info = engine.getLoadedContextInfo() || {}; } catch (e) {}
    state.wllama = engine;
    state.loaded = {
      groupId: group.id,
      name: group.name,
      path: group.path,
      size: group.size,
      info,
    };
    setLoadingUI(false);
    updateHeaderUI();
    if (group.source === 'scan') {
      saveRecentHandleGroup(group).catch(() => {});
    }
    if (info && info.has_chat === false) {
      showToast('模型已加载（无内置对话模板，将使用基础对话格式）', 3000);
    } else {
      showToast(`已加载 ${shortName(group.name, 24)}`);
    }
    closeModal('model');
    els.input.focus();
  } catch (err) {
    console.error(err);
    await disposeEngine();
    state.loaded = null;
    setLoadingUI(false);
    const msg = explainModelError(err);
    els.modelCurrent.className = 'model-current error';
    els.modelCurrent.textContent = msg;
    showToast(msg, 3800);
    updateHeaderUI();
  }
}

/* ============================================================
 * 最近模型（文件句柄）
 * ============================================================ */

async function ensureHandlePermission(handle) {
  if (!handle) throw new Error('句柄不存在');
  if (typeof handle.queryPermission === 'function') {
    const p = await handle.queryPermission({ mode: 'read' });
    if (p === 'granted') return true;
  }
  if (typeof handle.requestPermission === 'function') {
    const p = await handle.requestPermission({ mode: 'read' });
    return p === 'granted';
  }
  return true;
}

async function loadRecentRecord(id) {
  if (state.loading || state.generating) return;
  const record = state.recent.find(r => r.id === id);
  if (!record) return;
  try {
    const handles = record.handles || [];
    if (!handles.length) throw new Error('没有可用的文件句柄');
    const files = [];
    for (const handle of handles) {
      const ok = await ensureHandlePermission(handle);
      if (!ok) throw new Error('未获得文件读取权限');
      const file = await handle.getFile();
      files.push({ file, handle });
    }
    const group = {
      id: record.id,
      name: record.name,
      path: record.path,
      files: files.map((f, i) => ({ file: f.file, index: i, handle: f.handle })),
      handles,
      totalShards: record.totalShards || files.length,
      complete: true,
      size: record.size || files.reduce((n, f) => n + f.file.size, 0),
      source: 'scan',
      split: !!record.split,
    };
    loadModelGroup(group);
  } catch (e) {
    if (e && e.name === 'AbortError') return;
    showToast('无法读取这个模型：' + (e && e.message ? e.message : '权限已失效'));
  }
}

/* ============================================================
 * 对话生成
 * ============================================================ */

function buildApiMessages() {
  const list = [];
  const sys = (state.settings.systemPrompt || '').trim();
  if (sys) list.push({ role: 'system', content: sys });
  for (const m of state.messages) {
    if (m.role === 'user' || m.role === 'assistant') {
      if (m.content && m.content.trim()) list.push({ role: m.role, content: m.content });
    }
  }
  return list;
}

function fallbackPrompt() {
  let out = '';
  const sys = (state.settings.systemPrompt || '').trim();
  if (sys) out += `System: ${sys}\n\n`;
  for (const m of state.messages) {
    if (m.role === 'user') out += `User: ${m.content}\n`;
    else if (m.role === 'assistant') out += `Assistant: ${m.content}\n`;
  }
  out += 'Assistant: ';
  return out;
}

function updateGenerateStats(msg, timings, elapsedMs) {
  if (timings && Number.isFinite(timings.predicted_per_second) && timings.predicted_per_second > 0) {
    msg.stats = `${timings.predicted_per_second.toFixed(1)} tok/s`;
  } else if (timings && Number.isFinite(timings.predicted_n) && elapsedMs > 0) {
    msg.stats = `${(timings.predicted_n / (elapsedMs / 1000)).toFixed(1)} tok/s`;
  }
}

async function sendMessage() {
  if (state.generating || state.loading) return;
  if (!state.wllama || !state.loaded) {
    showToast('先选择并加载一个本地 GGUF 模型');
    openModelModal();
    return;
  }
  const text = els.input.value.trim();
  if (!text) return;

  const userMsg = { role: 'user', content: text, ts: Date.now() };
  const assistantMsg = { role: 'assistant', content: '', ts: Date.now(), stats: '' };
  state.messages.push(userMsg, assistantMsg);
  saveMessages();
  els.input.value = '';
  autoGrowInput();
  renderMessages();
  updateComposerState();

  const index = state.messages.length - 1;
  state.generating = true;
  state.abortController = new AbortController();
  updateHeaderUI();
  updateComposerState();
  renderMessages();
  scrollToBottom(false);

  const startedAt = performance.now();
  let lastTimings = null;

  try {
    const messages = buildApiMessages();
    const sampling = {
      temperature: Number(state.settings.temperature),
      top_p: Number(state.settings.topP),
      max_tokens: Number(state.settings.maxTokens),
      stream: true,
      abortSignal: state.abortController.signal,
      onData: (chunk) => {
        if (!chunk) return;
        const choice = chunk.choices && chunk.choices[0];
        let delta = '';
        if (choice) {
          if (choice.delta && typeof choice.delta.content === 'string') delta = choice.delta.content;
          else if (typeof choice.text === 'string') delta = choice.text;
        }
        if (delta) {
          assistantMsg.content += delta;
          scheduleStreamUpdate(index);
        }
        if (chunk.timings) lastTimings = chunk.timings;
        if (chunk.usage && chunk.usage.completion_tokens) {
          assistantMsg._completionTokens = chunk.usage.completion_tokens;
        }
      },
    };

    const supportsChat = !state.loaded.info || state.loaded.info.has_chat !== false;
    if (supportsChat) {
      try {
        await state.wllama.createChatCompletion({ messages, ...sampling });
      } catch (chatErr) {
        // 个别 GGUF 缺少 chat template，自动退回基础文本补全
        const em = String(chatErr && chatErr.message || chatErr).toLowerCase();
        if (/template|chat format|chat template|no chat/i.test(em)) {
          await state.wllama.createCompletion({ prompt: fallbackPrompt(), ...sampling });
        } else {
          throw chatErr;
        }
      }
    } else {
      await state.wllama.createCompletion({ prompt: fallbackPrompt(), ...sampling });
    }

    const elapsed = performance.now() - startedAt;
    updateGenerateStats(assistantMsg, lastTimings, elapsed);
    if (!assistantMsg.content.trim()) assistantMsg.content = '（模型没有返回内容）';
  } catch (err) {
    const aborted = err && (err.name === 'AbortError' || /abort/i.test(String(err.message || '')));
    if (aborted) {
      if (!assistantMsg.content.trim()) assistantMsg.content = '（已停止生成）';
    } else {
      console.error(err);
      assistantMsg.error = '生成失败：' + (err && err.message ? err.message : '未知错误');
      if (!assistantMsg.content.trim()) assistantMsg.content = '';
    }
  } finally {
    state.generating = false;
    state.abortController = null;
    saveMessages();
    renderMessages();
    updateHeaderUI();
    updateComposerState();
    scrollToBottom(false);
    if (!state.generating) els.input.focus();
  }
}

function abortGeneration() {
  if (!state.generating) return;
  try { state.abortController && state.abortController.abort(); } catch (e) {}
  showToast('正在停止生成…', 1200);
}

/* ============================================================
 * Composer / modal UI
 * ============================================================ */

function autoGrowInput() {
  const ta = els.input;
  ta.style.height = 'auto';
  ta.style.height = Math.min(ta.scrollHeight, 150) + 'px';
}

function updateComposerState() {
  const hasModel = !!(state.wllama && state.loaded);
  const busy = state.generating || state.loading;
  els.input.disabled = !hasModel || busy;
  els.sendBtn.hidden = state.generating;
  els.stopBtn.hidden = !state.generating;
  els.sendBtn.disabled = !hasModel || busy || !els.input.value.trim();
  els.input.placeholder = hasModel
    ? (state.loading ? '模型加载中…' : state.generating ? '正在生成回答…' : '给模型发消息…')
    : '选择模型后开始聊天…';

  if (state.loading) {
    els.composerHint.textContent = '模型加载中…';
  } else if (state.generating) {
    els.composerHint.textContent = '正在生成，点击停止可中断';
  } else if (hasModel) {
    const ctx = state.loaded.info && state.loaded.info.n_ctx ? state.loaded.info.n_ctx : state.settings.contextSize;
    els.composerHint.textContent = `${shortName(state.loaded.name, 18)} · ctx ${ctx}`;
  } else {
    els.composerHint.textContent = 'Enter 发送 · Shift+Enter 换行';
  }
  updateHeaderUI();
}

function openModal(name) {
  if (name === 'model') {
    els.modelModal.hidden = false;
    renderModelList();
    refreshRecent();
  } else if (name === 'settings') {
    populateSettingsForm();
    els.settingsModal.hidden = false;
  }
}

function closeModal(name) {
  if (name === 'model') els.modelModal.hidden = true;
  else if (name === 'settings') els.settingsModal.hidden = true;
}

function openModelModal() {
  openModal('model');
}

function populateSettingsForm() {
  const s = state.settings;
  els.setSystem.value = s.systemPrompt || '';
  els.setTemp.value = String(s.temperature);
  els.tempOut.textContent = Number(s.temperature).toFixed(2);
  els.setTopP.value = String(s.topP);
  els.topPOut.textContent = Number(s.topP).toFixed(2);
  els.setMaxTokens.value = String(s.maxTokens);
  els.setCtx.value = String(s.contextSize);
  els.setThreads.value = String(s.threads);
  els.setGpu.value = String(s.gpuLayers);
}

function saveSettingsForm() {
  state.settings = {
    systemPrompt: els.setSystem.value.trim() || DEFAULT_SETTINGS.systemPrompt,
    temperature: clampNumber(els.setTemp.value, 0, 1.5, 0.7),
    topP: clampNumber(els.setTopP.value, 0.1, 1, 0.9),
    maxTokens: clampNumber(els.setMaxTokens.value, 64, 4096, 512),
    contextSize: clampNumber(els.setCtx.value, 1024, 8192, 2048),
    threads: clampThreads(els.setThreads.value),
    gpuLayers: els.setGpu.value,
  };
  saveSettings();
  closeModal('settings');
  updateComposerState();
  showToast('参数已保存');
}

function resetSettingsForm() {
  state.settings = { ...DEFAULT_SETTINGS };
  populateSettingsForm();
  saveSettings();
  showToast('已恢复默认参数');
}

function clearChat() {
  if (state.generating) abortGeneration();
  state.messages = [];
  saveMessages();
  renderMessages();
  updateComposerState();
  closeModal('settings');
  showToast('聊天记录已清除');
}

function newChat() {
  if (!state.messages.length) {
    if (!state.loaded) openModelModal();
    return;
  }
  if (state.generating) {
    showToast('正在生成回答，请先停止生成');
    return;
  }
  if (!window.confirm('清空当前对话并新建？')) return;
  state.messages = [];
  saveMessages();
  renderMessages();
  updateComposerState();
  if (state.loaded) els.input.focus();
}

/* ============================================================
 * 事件绑定
 * ============================================================ */

function bindEvents() {
  els.modelPill.addEventListener('click', openModelModal);
  els.emptyPickBtn.addEventListener('click', openModelModal);
  els.emptyUploadBtn.addEventListener('click', () => {
    openModelModal();
    els.fileInput.click();
  });
  els.uploadModelBtn.addEventListener('click', () => els.fileInput.click());
  els.scanDeviceBtn.addEventListener('click', scanDevice);
  els.clearListBtn.addEventListener('click', () => {
    if (state.loading) return;
    state.discovered.clear();
    els.modelFilter.value = '';
    renderModelList();
    updateScanNote('列表已清空。点击「扫描设备模型」或「上传 GGUF 文件」重新添加模型。');
    showToast('模型列表已清空');
  });

  els.fileInput.addEventListener('change', () => {
    handleUploadedFiles(els.fileInput.files);
    els.fileInput.value = '';
  });
  els.folderInput.addEventListener('change', handleFolderInput);

  els.dropzone.addEventListener('click', () => els.fileInput.click());
  els.dropzone.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); els.fileInput.click(); }
  });
  ['dragenter', 'dragover'].forEach(evt => {
    els.dropzone.addEventListener(evt, (e) => {
      e.preventDefault();
      e.stopPropagation();
      els.dropzone.classList.add('dragover');
    });
  });
  ['dragleave', 'drop'].forEach(evt => {
    els.dropzone.addEventListener(evt, (e) => {
      e.preventDefault();
      e.stopPropagation();
      els.dropzone.classList.remove('dragover');
    });
  });
  els.dropzone.addEventListener('drop', (e) => {
    const files = e.dataTransfer && e.dataTransfer.files ? e.dataTransfer.files : null;
    if (files && files.length) handleUploadedFiles(files);
    else showToast('请拖拽 .gguf 模型文件；文件夹请用「扫描设备模型」');
  });

  els.modelFilter.addEventListener('input', renderModelList);

  els.modelList.addEventListener('click', (e) => {
    const btn = e.target.closest('[data-load-id]');
    if (!btn) return;
    const group = state.discovered.get(btn.dataset.loadId);
    if (group) loadModelGroup(group);
  });

  els.recentList.addEventListener('click', async (e) => {
    const loadBtn = e.target.closest('[data-recent-load]');
    if (loadBtn) {
      loadRecentRecord(loadBtn.dataset.recentLoad);
      return;
    }
    const removeBtn = e.target.closest('[data-recent-remove]');
    if (removeBtn) {
      const id = removeBtn.dataset.recentRemove;
      await dbDelete(id);
      await refreshRecent();
      showToast('已移除最近记录');
    }
  });

  els.themeBtn.addEventListener('click', () => {
    const next = document.documentElement.getAttribute('data-theme') === 'dark' ? 'light' : 'dark';
    applyTheme(next);
  });
  els.newChatBtn.addEventListener('click', newChat);
  els.settingsBtn.addEventListener('click', () => openModal('settings'));
  els.sendBtn.addEventListener('click', sendMessage);
  els.stopBtn.addEventListener('click', abortGeneration);

  els.input.addEventListener('input', () => {
    autoGrowInput();
    updateComposerState();
  });
  els.input.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
      e.preventDefault();
      if (!els.sendBtn.disabled) sendMessage();
    }
  });

  document.addEventListener('click', (e) => {
    const closeEl = e.target.closest('[data-close]');
    if (closeEl) {
      const kind = closeEl.getAttribute('data-close');
      if (kind === 'model' && state.loading) {
        // 加载过程中允许关闭弹窗，后台继续加载
      }
      closeModal(kind);
      return;
    }
    const codeBtn = e.target.closest('.copy-code');
    if (codeBtn) {
      const raw = decodeURIComponent(codeBtn.dataset.code || '');
      copyText(raw).then(() => showToast('代码已复制'));
      return;
    }
    const copyBtn = e.target.closest('[data-copy-index]');
    if (copyBtn) {
      const idx = Number(copyBtn.dataset.copyIndex);
      const msg = state.messages[idx];
      if (msg) copyText(msg.content).then(() => showToast('回答已复制'));
    }
  });

  els.settingsModal.addEventListener('click', (e) => {
    if (e.target === els.settingsModal) closeModal('settings');
  });
  els.modelModal.addEventListener('click', (e) => {
    if (e.target === els.modelModal) closeModal('model');
  });

  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      if (!els.settingsModal.hidden) closeModal('settings');
      else if (!els.modelModal.hidden) closeModal('model');
    }
  });

  els.setTemp.addEventListener('input', () => { els.tempOut.textContent = Number(els.setTemp.value).toFixed(2); });
  els.setTopP.addEventListener('input', () => { els.topPOut.textContent = Number(els.setTopP.value).toFixed(2); });
  els.saveSettingsBtn.addEventListener('click', saveSettingsForm);
  els.resetSettingsBtn.addEventListener('click', resetSettingsForm);
  els.clearChatBtn.addEventListener('click', clearChat);

  window.addEventListener('pagehide', () => { saveMessages(); });
  window.addEventListener('beforeunload', () => { saveMessages(); });
}

async function copyText(text) {
  try {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      await navigator.clipboard.writeText(text);
      return;
    }
  } catch (e) {}
  const ta = document.createElement('textarea');
  ta.value = text;
  ta.style.position = 'fixed';
  ta.style.opacity = '0';
  document.body.appendChild(ta);
  ta.select();
  try { document.execCommand('copy'); } catch (e) {}
  ta.remove();
}

/* ============================================================
 * 启动
 * ============================================================ */

function init() {
  let theme = 'light';
  try { theme = localStorage.getItem(KEYS.theme) || 'light'; } catch (e) {}
  applyTheme(theme);
  bindEvents();
  renderMessages();
  updateComposerState();
  updateScanNote('模型只在本机浏览器读取与运行，不会上传到服务器。点击「扫描设备模型」选择手机里的模型文件夹。');
  refreshRecent();

  const hasWasm = typeof WebAssembly === 'object';
  if (!hasWasm) {
    showToast('当前浏览器不支持 WebAssembly，无法运行本地模型', 5200);
  }
  if (!window.isSecureContext) {
    updateScanNote('提示：当前不是 HTTPS/安全上下文，扫描设备文件夹可能需要 HTTPS 才能授权。', true);
  }
}

init();