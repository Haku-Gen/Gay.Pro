import { Wllama } from './vendor/wllama.js';

const CONFIG_PATHS = {
  default: new URL('./vendor/wllama.wasm', window.location.href).href,
};

const KEYS = {
  settings: 'llama_chat_settings_v1',
  legacyMessages: 'llama_chat_messages_v1',
  theme: 'llama_chat_theme_v1',
  activeCharacter: 'llama_chat_active_char_v1',
  activePersona: 'llama_chat_active_persona_v1',
  activeSessions: 'llama_chat_active_sessions_v1',
  cachedRecommended: 'llama_chat_cached_recommended_v1',
  downloadedModels: 'llama_chat_downloaded_models_v1',
  uploadedModels: 'llama_chat_uploaded_models_v1',
};

const OPFS_DOWNLOAD_DIR = 'sillang_model_downloads';
const OPFS_UPLOAD_DIR = 'sillang_uploaded_models';

const DB_NAME = 'llama_chat_fs_v1';
const STORE_NAME = 'models';
const TAVERN_DB = 'sillang_tavern_v1';
const MAX_STORED_MESSAGES = 80;
const MAX_SCAN_DEPTH = 6;
const MAX_SCAN_FILES = 2500;

const DEFAULT_SYSTEM_PROMPT = '你是巳泷酒馆，一个完全在浏览器本地运行的 AI 助手。请使用和用户相同的语言回答，表达自然、直接、准确。';
const DEFAULT_IMAGE_PROMPT = '请查看这张图片。';

function clampThreads(n) {
  const allowed = [1, 2, 3, 4, 6, 8];
  const v = Math.max(1, Math.min(8, Math.round(Number(n) || 4)));
  return allowed.reduce((best, x) => Math.abs(x - v) < Math.abs(best - v) ? x : best, 4);
}

function clampNumber(v, min, max, fallback) {
  const n = Number(v);
  if (!Number.isFinite(n)) return fallback;
  return Math.min(max, Math.max(min, n));
}

function lsGet(key, fallback = '') {
  try {
    const v = localStorage.getItem(key);
    return v == null ? fallback : v;
  } catch (e) { return fallback; }
}

function lsSet(key, value) {
  try { localStorage.setItem(key, String(value)); } catch (e) {}
}

function lsDel(key) {
  try { localStorage.removeItem(key); } catch (e) {}
}

function lsGetJson(key, fallback) {
  try { return JSON.parse(localStorage.getItem(key) || 'null') ?? fallback; }
  catch (e) { return fallback; }
}

const DEFAULT_SETTINGS = {
  systemPrompt: DEFAULT_SYSTEM_PROMPT,
  temperature: 0.7,
  topP: 0.9,
  topK: 40,
  minP: 0.05,
  typicalP: 1.0,
  repeatPenalty: 1.1,
  freqPenalty: 0,
  presencePenalty: 0,
  penaltyLastN: 64,
  maxTokens: 0,
  contextSize: 2048,
  contextCompress: true,
  ttsMode: 'off',
  ttsVoice: '',
  ttsRate: 1,
  ttsPitch: 1,
  ttsApiBase: '',
  ttsApiKey: '',
  ttsApiModel: 'tts-1',
  ttsApiVoice: 'alloy',
  bgmEnabled: false,
  bgmUrl: '',
  bgmUseFile: false,
  bgmVolume: 35,
  bgmName: '',
  threads: clampThreads(navigator.hardwareConcurrency || 4),
  gpuLayers: 'auto',
  nBatch: 256,
  flashAttn: 'false',
  cacheK: 'f16',
  cacheV: 'f16',
  connectionMode: 'local',
  apiBase: 'https://api.openai.com/v1',
  apiKey: '',
  apiModel: '',
  apiStream: 'true',
  seed: -1,
  stop: '',
};

const DEFAULT_GLOBAL = { background: '', dim: 55, blur: 4 };

const SUN_ICON = '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.42 1.42M17.65 17.65l1.42 1.42M2 12h2M20 12h2M4.93 19.07l1.42-1.42M17.65 6.35l1.42-1.42"/>';
const MOON_ICON = '<path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79Z"/>';
const LOGO_SVG = '<svg viewBox="0 0 512 512" aria-hidden="true"><g transform="translate(5.325 -2.048) scale(0.8192)"><path d="M600 392L504.249 558L504.137 557.929C487.252 584.069 458.193 600 426.864 600H120L240 392H600Z" fill="currentColor"/><path d="M240 392H0L199.602 46.0254C216.032 17.5463 246.411 3.25756e-05 279.29 0H466.154L240 392Z" fill="currentColor"/></g></svg>';

const RECOMMENDED_MODELS = [
  {
    id: 'minicpm5-1b-heretic',
    name: 'MiniCPM5 1B Heretic · Q4_K_M',
    icon: '1B',
    cats: ['uncensored', 'mobile', 'lite'],
    badge: '低配首选',
    quant: 'Q4_K_M',
    fit: '低配首选 · 快速回复',
    sizeLabel: '0.69 GB',
    sizeBytes: 688067200,
    desc: '1B 轻量 Heretic 无审查版，体积约 0.69 GB，回复快、占用低；低性能手机 / 平板的首选本地模型。',
    repo: 'saidutta69/MiniCPM5-1B-heretic',
    url: 'https://huggingface.co/saidutta69/MiniCPM5-1B-heretic/resolve/main/MiniCPM5-1B-heretic-Q4_K_M.gguf',
  },
  {
    id: 'minicpm5-1b-thinking-heretic',
    name: 'MiniCPM5 1B Thinking Heretic · Q4_K_M',
    icon: '1B',
    cats: ['uncensored', 'mobile', 'lite'],
    badge: '低配首选',
    quant: 'Q4_K_M',
    fit: '低配首选 · 快速回复',
    sizeLabel: '0.69 GB',
    sizeBytes: 688066528,
    desc: '1B 轻量 Thinking Heretic 无审查版，带思考风格微调，约 0.69 GB；低配设备想要快速回复时优先选它。',
    repo: 'saidutta69/MiniCPM5-1B-Claude-Opus-Fable5-V2-Thinking-heretic',
    url: 'https://huggingface.co/saidutta69/MiniCPM5-1B-Claude-Opus-Fable5-V2-Thinking-heretic/resolve/main/MiniCPM5-1B-Claude-Opus-Fable5-V2-Thinking-heretic-Q4_K_M.gguf',
  },
  {
    id: 'qwen35-2b-unc',
    name: 'Qwen3.5 2B Uncensored · Q4_K_M',
    icon: '2B',
    cats: ['uncensored', 'multimodal', 'mobile'],
    badge: '多模态',
    quant: 'Q4_K_M',
    fit: '手机推荐',
    sizeLabel: '1.27 GB + 视觉 0.67 GB',
    sizeBytes: 1270808032 + 668226688,
    desc: 'HauhauCS 无审查版，支持图片输入；约 2 GB，适合手机 / 平板（建议 4 GB 以上可用内存）。',
    repo: 'tripolskypetr/Qwen3.5-Uncensored-Aggressive-GGUF',
    url: 'https://huggingface.co/tripolskypetr/Qwen3.5-Uncensored-Aggressive-GGUF/resolve/main/Qwen3.5-2B-Uncensored-HauhauCS-Aggressive-Q4_K_M.gguf',
    mmprojUrl: 'https://huggingface.co/tripolskypetr/Qwen3.5-Uncensored-Aggressive-GGUF/resolve/main/mmproj-Qwen3.5-2B-Uncensored-HauhauCS-Aggressive-f16.gguf',
  },
  {
    id: 'qwen35-4b-unc',
    name: 'Qwen3.5 4B Uncensored · Q4_K_M',
    icon: '4B',
    cats: ['uncensored', 'multimodal', 'mobile'],
    badge: '多模态',
    quant: 'Q4_K_M',
    fit: '中端设备',
    sizeLabel: '2.71 GB + 视觉 0.68 GB',
    sizeBytes: 2707513696 + 675568768,
    desc: 'HauhauCS 无审查版，中文与角色扮演表现更稳，支持图片输入；建议 6 GB 以上可用内存。',
    repo: 'tripolskypetr/Qwen3.5-Uncensored-Aggressive-GGUF',
    url: 'https://huggingface.co/tripolskypetr/Qwen3.5-Uncensored-Aggressive-GGUF/resolve/main/Qwen3.5-4B-Uncensored-HauhauCS-Aggressive-Q4_K_M.gguf',
    mmprojUrl: 'https://huggingface.co/tripolskypetr/Qwen3.5-Uncensored-Aggressive-GGUF/resolve/main/mmproj-Qwen3.5-4B-Uncensored-HauhauCS-Aggressive-BF16.gguf',
  },
  {
    id: 'qwen35-4b-heretic',
    name: 'Qwen3.5 4B Heretic · Q4_K_M',
    icon: '4B',
    cats: ['uncensored', 'multimodal', 'mobile'],
    badge: '多模态',
    quant: 'Q4_K_M',
    fit: '中端设备',
    sizeLabel: '2.78 GB + 视觉 0.67 GB',
    sizeBytes: 2783446400 + 672423040,
    desc: 'Heretic 去审查微调版本，风格更自由，支持图片输入；适合 6 GB 以上可用内存的设备。',
    repo: 'darrellbest/Qwen3.5-4B-Heretic-GGUF',
    url: 'https://huggingface.co/darrellbest/Qwen3.5-4B-Heretic-GGUF/resolve/main/Qwen3.5-4B-Heretic-Q4_K_M.gguf',
    mmprojUrl: 'https://huggingface.co/darrellbest/Qwen3.5-4B-Heretic-GGUF/resolve/main/Qwen3.5-4B-Heretic-mmproj-F16.gguf',
  },
  {
    id: 'qwen35-9b-unc',
    name: 'Qwen3.5 9B Uncensored · Q4_K_M',
    icon: '9B',
    cats: ['uncensored', 'multimodal', 'desktop'],
    badge: '多模态',
    quant: 'Q4_K_M',
    fit: '电脑 / 8GB+',
    sizeLabel: '5.63 GB + 视觉 0.92 GB',
    sizeBytes: 5627044224 + 921704448,
    desc: 'HauhauCS 9B 无审查版，角色塑造和长对话更细致，支持图片输入；手机浏览器不建议尝试。',
    repo: 'tripolskypetr/Qwen3.5-Uncensored-Aggressive-GGUF',
    url: 'https://huggingface.co/tripolskypetr/Qwen3.5-Uncensored-Aggressive-GGUF/resolve/main/Qwen3.5-9B-Uncensored-HauhauCS-Aggressive-Q4_K_M.gguf',
    mmprojUrl: 'https://huggingface.co/tripolskypetr/Qwen3.5-Uncensored-Aggressive-GGUF/resolve/main/mmproj-Qwen3.5-9B-Uncensored-HauhauCS-Aggressive-BF16.gguf',
  },
  {
    id: 'qwen35-27b-unc',
    name: 'Qwen3.5 27B Instruct Uncensored · Q4_K_M',
    icon: '27B',
    cats: ['uncensored', 'multimodal', 'desktop'],
    badge: '多模态',
    quant: 'Q4_K_M',
    fit: '电脑大内存',
    sizeLabel: '16.54 GB + 视觉 0.93 GB',
    sizeBytes: 16540271712 + 927606912,
    desc: '27B 无审查指令模型，能力最强但体积很大；仅建议在 24 GB 以上内存的电脑使用。',
    repo: 'n0ctyx/Qwen3.5-27B-Instruct-Uncensored',
    url: 'https://huggingface.co/n0ctyx/Qwen3.5-27B-Instruct-Uncensored/resolve/main/Qwen3.5-27B-Instruct-Uncensored-Q4_K_M.gguf',
    mmprojUrl: 'https://huggingface.co/n0ctyx/Qwen3.5-27B-Instruct-Uncensored/resolve/main/mmproj-Qwen3.5-27B-Instruct-Uncensored-f16.gguf',
  },
  {
    id: 'smolvlm-256m',
    name: 'SmolVLM 256M Instruct · Q8_0',
    icon: '256M',
    cats: ['multimodal', 'mobile'],
    badge: '轻量多模态',
    quant: 'Q8_0',
    fit: '测试 / 手机',
    sizeLabel: '0.18 GB + 视觉 0.10 GB',
    sizeBytes: 175054528 + 103769856,
    desc: '体积很小的视觉语言模型，适合快速验证多模态加载与图片识别；中文能力有限。',
    repo: 'ggml-org/SmolVLM-256M-Instruct-GGUF',
    url: 'https://huggingface.co/ggml-org/SmolVLM-256M-Instruct-GGUF/resolve/main/SmolVLM-256M-Instruct-Q8_0.gguf',
    mmprojUrl: 'https://huggingface.co/ggml-org/SmolVLM-256M-Instruct-GGUF/resolve/main/mmproj-SmolVLM-256M-Instruct-Q8_0.gguf',
  },
];

const $ = (id) => document.getElementById(id);

const els = {
  app: $('app'),
  engineNote: $('engineNote'),
  modelPill: $('modelPill'),
  statusDot: $('statusDot'),
  modelName: $('modelName'),
  charactersBtn: $('charactersBtn'),
  themeBtn: $('themeBtn'),
  themeIcon: $('themeIcon'),
  newChatBtn: $('newChatBtn'),

  characterStrip: $('characterStrip'),
  charCurrentBtn: $('charCurrentBtn'),
  charStripAvatar: $('charStripAvatar'),
  charStripName: $('charStripName'),
  charStripDesc: $('charStripDesc'),
  charEditBtn: $('charEditBtn'),
  charLibraryBtn: $('charLibraryBtn'),
  personaBtn: $('personaBtn'),
  personaAvatar: $('personaAvatar'),

  chatPanel: $('chatPanel'),
  sceneBg: $('sceneBg'),
  chatScroll: $('chatScroll'),
  emptyState: $('emptyState'),
  emptyAvatar: $('emptyAvatar'),
  emptyEyebrow: $('emptyEyebrow'),
  emptyTitle: $('emptyTitle'),
  emptyDesc: $('emptyDesc'),
  emptyTags: $('emptyTags'),
  emptyConnectBtn: $('emptyConnectBtn'),
  emptyEditCharBtn: $('emptyEditCharBtn'),
  emptyLibraryBtn: $('emptyLibraryBtn'),
  emptyTip: $('emptyTip'),
  messages: $('messages'),

  attachmentBar: $('attachmentBar'),
  attachmentThumb: $('attachmentThumb'),
  attachmentName: $('attachmentName'),
  removeAttachmentBtn: $('removeAttachmentBtn'),
  composer: $('composer'),
  input: $('input'),
  attachBtn: $('attachBtn'),
  chatImageInput: $('chatImageInput'),
  settingsBtn: $('settingsBtn'),
  composerCharBtn: $('composerCharBtn'),
  composerHint: $('composerHint'),
  sendBtn: $('sendBtn'),
  stopBtn: $('stopBtn'),
  toast: $('toast'),

  modelModal: $('modelModal'),
  modelCurrent: $('modelCurrent'),
  loadProgress: $('loadProgress'),
  loadProgressLabel: $('loadProgressLabel'),
  loadProgressPct: $('loadProgressPct'),
  loadProgressBar: $('loadProgressBar'),
  loadProgressSub: $('loadProgressSub'),
  scanDeviceBtn: $('scanDeviceBtn'),
  uploadModelBtn: $('uploadModelBtn'),
  modelApiBtn: $('modelApiBtn'),
  clearListBtn: $('clearListBtn'),
  clearCacheBtn: $('clearCacheBtn'),
  fileInput: $('fileInput'),
  folderInput: $('folderInput'),
  dropzone: $('dropzone'),
  scanNote: $('scanNote'),
  recommendList: $('recommendList'),
  recTabs: $('recTabs'),
  recSearchInput: $('recSearchInput'),
  recSearchBtn: $('recSearchBtn'),
  recCountLabel: $('recCountLabel'),
  recentSection: $('recentSection'),
  recentCount: $('recentCount'),
  recentList: $('recentList'),
  scanCount: $('scanCount'),
  modelFilter: $('modelFilter'),
  modelList: $('modelList'),
  modelEmpty: $('modelEmpty'),

  settingsModal: $('settingsModal'),
  settingsTabs: $('settingsTabs'),
  modeLocalBtn: $('modeLocalBtn'),
  modeApiBtn: $('modeApiBtn'),
  localConnPanel: $('localConnPanel'),
  apiConnPanel: $('apiConnPanel'),
  localModelSummary: $('localModelSummary'),
  setLocalModelCurrent: $('setLocalModelCurrent'),
  openModelLibraryBtn: $('openModelLibraryBtn'),
  alwaysModelLibraryBtn: $('alwaysModelLibraryBtn'),
  settingsScanBtn: $('settingsScanBtn'),
  settingsUploadBtn: $('settingsUploadBtn'),
  setCtx: $('setCtx'),
  setMaxTokens: $('setMaxTokens'),
  setThreads: $('setThreads'),
  setGpu: $('setGpu'),
  setNBatch: $('setNBatch'),
  setFlashAttn: $('setFlashAttn'),
  setCacheK: $('setCacheK'),
  setCacheV: $('setCacheV'),
  setApiBase: $('setApiBase'),
  setApiKey: $('setApiKey'),
  toggleApiKeyBtn: $('toggleApiKeyBtn'),
  setApiModel: $('setApiModel'),
  fetchModelsBtn: $('fetchModelsBtn'),
  apiModelList: $('apiModelList'),
  setApiStream: $('setApiStream'),
  testApiBtn: $('testApiBtn'),
  apiTestResult: $('apiTestResult'),
  setSystem: $('setSystem'),
  setTemp: $('setTemp'),
  tempOut: $('tempOut'),
  setTopP: $('setTopP'),
  topPOut: $('topPOut'),
  setTopK: $('setTopK'),
  topKOut: $('topKOut'),
  setMinP: $('setMinP'),
  minPOut: $('minPOut'),
  setTypicalP: $('setTypicalP'),
  typicalPOut: $('typicalPOut'),
  setRepeatPenalty: $('setRepeatPenalty'),
  repeatPenaltyOut: $('repeatPenaltyOut'),
  setFreqPenalty: $('setFreqPenalty'),
  freqPenaltyOut: $('freqPenaltyOut'),
  setPresencePenalty: $('setPresencePenalty'),
  presencePenaltyOut: $('presencePenaltyOut'),
  setPenaltyLastN: $('setPenaltyLastN'),
  penaltyLastNOut: $('penaltyLastNOut'),
  setSeed: $('setSeed'),
  setStop: $('setStop'),
  globalBgState: $('globalBgState'),
  globalBgPreview: $('globalBgPreview'),
  uploadGlobalBgBtn: $('uploadGlobalBgBtn'),
  clearGlobalBgBtn: $('clearGlobalBgBtn'),
  globalBgInput: $('globalBgInput'),
  setDim: $('setDim'),
  dimOut: $('dimOut'),
  setBlur: $('setBlur'),
  blurOut: $('blurOut'),
  openPersonaFromSettings: $('openPersonaFromSettings'),
  clearChatBtn: $('clearChatBtn'),
  resetSettingsBtn: $('resetSettingsBtn'),
  saveSettingsBtn: $('saveSettingsBtn'),

  charactersModal: $('charactersModal'),
  newCharacterBtn: $('newCharacterBtn'),
  aiNewCharacterBtn: $('aiNewCharacterBtn'),
  importCharacterBtn: $('importCharacterBtn'),
  charImportInput: $('charImportInput'),
  characterCount: $('characterCount'),
  charSearch: $('charSearch'),
  characterList: $('characterList'),
  characterEmpty: $('characterEmpty'),

  charEditorModal: $('charEditorModal'),
  charEditorEyebrow: $('charEditorEyebrow'),
  charEditorTitle: $('charEditorTitle'),
  charExportJsonBtn: $('charExportJsonBtn'),
  charExportPngBtn: $('charExportPngBtn'),
  aiAssistBox: $('aiAssistBox'),
  aiIdea: $('aiIdea'),
  aiGenerateBtn: $('aiGenerateBtn'),
  aiStatus: $('aiStatus'),
  aiAssistHint: $('aiAssistHint'),
  charAvatarPickBtn: $('charAvatarPickBtn'),
  charAvatarPreview: $('charAvatarPreview'),
  charAvatarInput: $('charAvatarInput'),
  charName: $('charName'),
  charTags: $('charTags'),
  charEditorTabs: $('charEditorTabs'),
  charDesc: $('charDesc'),
  charDescription: $('charDescription'),
  charPersonality: $('charPersonality'),
  charScenario: $('charScenario'),
  charSystemPrompt: $('charSystemPrompt'),
  charMesExample: $('charMesExample'),
  charNotes: $('charNotes'),
  charFirstMes: $('charFirstMes'),
  charAltGreetings: $('charAltGreetings'),
  charAvatarPickBtn2: $('charAvatarPickBtn2'),
  charAvatarClearBtn: $('charAvatarClearBtn'),
  charBgPreview: $('charBgPreview'),
  charBgPickBtn: $('charBgPickBtn'),
  charBgClearBtn: $('charBgClearBtn'),
  charBgInput: $('charBgInput'),
  charDeleteBtn: $('charDeleteBtn'),
  saveCharacterBtn: $('saveCharacterBtn'),

  personaModal: $('personaModal'),
  personaList: $('personaList'),
  personaAvatarPickBtn: $('personaAvatarPickBtn'),
  personaAvatarPreview: $('personaAvatarPreview'),
  personaAvatarInput: $('personaAvatarInput'),
  personaName: $('personaName'),
  personaDesc: $('personaDesc'),
  personaDeleteBtn: $('personaDeleteBtn'),
  personaNewBtn: $('personaNewBtn'),
  personaSaveBtn: $('personaSaveBtn'),
};

const state = {
  wllama: null,
  loaded: null,
  loading: false,
  loadingName: '',
  scanning: false,
  generating: false,
  abortController: null,
  discovered: new Map(),
  recent: [],
  settings: loadSettings(),
  theme: 'light',
  toastTimer: null,
  streamRaf: null,
  streamIndex: -1,

  characters: [],
  activeCharacterId: 'default',
  personas: [],
  activePersonaId: 'me',
  global: { ...DEFAULT_GLOBAL },
  messages: [],

  editingCharacterId: null,
  editingAvatar: '',
  editingBg: '',
  editorTab: 'basic',
  editingPersonaId: null,
  editingPersonaAvatar: '',

  formMode: 'local',
  formGlobal: { ...DEFAULT_GLOBAL },
  settingsTab: 'connection',
  pendingImage: null,
  pendingFile: null,
  importingBackup: false,
  sessions: [],
  activeSessionId: '',
  sessionsAll: [],
  speakingIndex: -1,
  ttsAudio: null,
  ttsAudioUrl: '',
  bgmAudio: null,
  bgmObjectUrl: '',
  bgmBlobName: '',
  bgmFileBlob: null,
  recommendLoadingId: '',
  recommendProgress: {},
  cachedRecommended: [],
  downloads: new Map(),
  downloaded: {},
  downloadAborts: new Map(),
  downloadErrors: {},
  uploadedManifest: [],
  savingUploads: false,
  recCategory: 'all',
  recQuery: '',
  recOnlineResults: [],
  recOnlineLoading: false,
  recOnlineError: '',
  recOnlineQuery: '',
  recOnlineSeq: 0,
  hfResolvingId: '',
  hfResolveError: {},
  hfApiHost: '',
  auxBusy: false,
  auxAbort: null,
};

const DEFAULT_CHARACTER = {
  id: 'default',
  name: '默认助手',
  desc: '浏览器本地运行的通用 AI 助手，也可以自由创建角色卡。',
  description: '',
  personality: '',
  scenario: '',
  firstMes: '',
  alternateGreetings: [],
  mesExample: '',
  systemPrompt: '',
  creatorNotes: '',
  tags: ['助手'],
  avatar: '',
  background: '',
  builtin: true,
  createdAt: Date.now(),
  updatedAt: Date.now(),
};

const DEFAULT_PERSONA = {
  id: 'me',
  name: '我',
  avatar: '',
  desc: '',
};

/* ============================================================
 * 基础工具
 * ============================================================ */

function escapeHtml(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function escapeAttr(s) {
  return escapeHtml(s).replace(/`/g, '&#96;');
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

function uid(prefix = 'id') {
  return `${prefix}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`;
}

function safeFileName(name) {
  return String(name || 'character').replace(/[\\/:*?"<>|]+/g, '_').trim().slice(0, 60) || 'character';
}

function downloadBlob(blob, filename) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 2500);
}

/* ============================================================
 * 聊天朗读 TTS（离线语音包 / 自定义 API）
 * ============================================================ */

function stopSpeaking() {
  state.speakingIndex = -1;
  if (state.ttsAudio) {
    try { state.ttsAudio.pause(); } catch (e) {}
    state.ttsAudio = null;
  }
  if (state.ttsAudioUrl) {
    try { URL.revokeObjectURL(state.ttsAudioUrl); } catch (e) {}
    state.ttsAudioUrl = '';
  }
  try { if ('speechSynthesis' in window) window.speechSynthesis.cancel(); } catch (e) {}
  refreshSpeakButtons();
}

function refreshSpeakButtons() {
  document.querySelectorAll('[data-speak-index]').forEach(btn => {
    const idx = Number(btn.getAttribute('data-speak-index'));
    const active = state.speakingIndex === idx;
    btn.classList.toggle('is-speaking', active);
    btn.textContent = active ? '停止朗读' : '朗读';
  });
}

function cleanTextForSpeech(text) {
  return String(text || '')
    .replace(/```[\s\S]*?```/g, ' 代码块 ')
    .replace(/`([^`]+)`/g, '$1')
    .replace(/[#*_>`~\[\]()]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

function loadOfflineVoices() {
  const sel = $('setTtsVoice');
  const hint = $('ttsVoiceHint');
  if (!sel) return;
  if (!('speechSynthesis' in window)) {
    sel.innerHTML = '<option value="">当前浏览器不支持系统语音</option>';
    if (hint) hint.textContent = '当前浏览器不支持离线语音朗读；请改用自定义 TTS API。';
    return;
  }
  const voices = window.speechSynthesis.getVoices() || [];
  const cur = sel.value || state.settings.ttsVoice || '';
  sel.innerHTML = '<option value="">系统默认语音</option>' + voices.map((v, i) => {
    const uri = v.voiceURI || v.name || String(i);
    return `<option value="${escapeAttr(uri)}">${escapeHtml(v.name)} · ${escapeHtml(v.lang)}${v.localService ? ' · 离线' : ''}</option>`;
  }).join('');
  if (cur && Array.from(sel.options).some(o => o.value === cur)) sel.value = cur;
  if (hint) hint.textContent = voices.length
    ? `检测到 ${voices.length} 个系统语音${voices.some(v => v.localService) ? '（含本地离线语音包）' : '（部分语音可能需要系统联网）'}`
    : '当前浏览器暂未返回语音列表；请更新 Chrome / Edge，或改用 TTS API。';
}

function updateTtsPanels() {
  const modeEl = $('setTtsMode');
  const mode = modeEl ? modeEl.value : 'off';
  const offline = $('ttsOfflinePanel');
  const api = $('ttsApiPanel');
  if (offline) offline.hidden = mode !== 'offline';
  if (api) api.hidden = mode !== 'api';
}

function speakWithOfflineTts(text, index) {
  if (!('speechSynthesis' in window)) {
    showToast('当前浏览器不支持离线语音朗读，请改用 TTS API', 3600);
    return;
  }
  const voices = window.speechSynthesis.getVoices() || [];
  const u = new SpeechSynthesisUtterance(text);
  const voiceURI = String(state.settings.ttsVoice || '');
  const voice = voices.find(v => (v.voiceURI || v.name) === voiceURI);
  const zh = voices.find(v => /^zh/i.test(v.lang));
  if (voice) u.voice = voice;
  else if (zh) u.voice = zh;
  u.lang = (voice && voice.lang) || (zh && zh.lang) || 'zh-CN';
  u.rate = Number(state.settings.ttsRate) || 1;
  u.pitch = Number(state.settings.ttsPitch) || 1;
  u.onend = () => { if (state.speakingIndex === index) { state.speakingIndex = -1; refreshSpeakButtons(); } };
  u.onerror = () => { if (state.speakingIndex === index) { state.speakingIndex = -1; refreshSpeakButtons(); } };
  window.speechSynthesis.speak(u);
}

async function speakWithTtsApi(text, index) {
  const s = state.settings;
  const base = normalizeApiBase(s.ttsApiBase || s.apiBase);
  if (!base) throw new Error('请先在设置 → 语音里填写 TTS API 地址');
  const key = String(s.ttsApiKey || s.apiKey || '').trim();
  const headers = { 'Content-Type': 'application/json' };
  if (key) headers.Authorization = `Bearer ${key}`;
  let res;
  try {
    res = await fetch(`${base}/audio/speech`, {
      method: 'POST',
      headers,
      body: JSON.stringify({
        model: s.ttsApiModel || 'tts-1',
        input: text.slice(0, 4000),
        voice: s.ttsApiVoice || 'alloy',
        response_format: 'mp3',
      }),
    });
  } catch (e) {
    throw new Error('请求 TTS API 失败：可能是跨域（CORS）或网络不可达');
  }
  if (!res.ok) {
    const detail = await readApiErrorText(res);
    throw new Error(friendlyApiError(res.status, detail));
  }
  const blob = await res.blob();
  if (!blob.size) throw new Error('TTS API 返回空音频');
  if (state.speakingIndex !== index) return;
  const url = URL.createObjectURL(blob);
  state.ttsAudioUrl = url;
  const audio = new Audio(url);
  state.ttsAudio = audio;
  audio.onended = () => { if (state.speakingIndex === index) stopSpeaking(); };
  audio.onerror = () => { if (state.speakingIndex === index) { stopSpeaking(); showToast('音频播放失败', 3000); } };
  await audio.play();
}

async function speakTextForMessage(index) {
  if (state.speakingIndex === index) { stopSpeaking(); return; }
  const msg = state.messages[index];
  if (!msg) return;
  const text = cleanTextForSpeech(msg.content);
  if (!text) { showToast('这条消息没有可朗读的文字'); return; }
  const mode = state.settings.ttsMode || 'off';
  if (mode === 'off') {
    showToast('请先在设置 → 语音里选择离线语音包或配置 TTS API', 3400);
    return;
  }
  stopSpeaking();
  state.speakingIndex = index;
  refreshSpeakButtons();
  try {
    if (mode === 'api') await speakWithTtsApi(text, index);
    else speakWithOfflineTts(text, index);
  } catch (e) {
    if (state.speakingIndex === index) stopSpeaking();
    showToast(`朗读失败：${e && e.message ? e.message : e}`, 3800);
  }
}

function testTtsVoice() {
  const modeEl = $('setTtsMode');
  const mode = modeEl ? modeEl.value : 'off';
  if (mode === 'off') { showToast('请先选择朗读方式（离线语音包或 TTS API）', 3000); return; }
  const sample = '你好，我是巳泷酒馆的朗读语音，这是当前音色试听。';
  stopSpeaking();
  state.speakingIndex = -2;
  if (mode === 'api') {
    const prev = state.settings;
    const testSettings = {
      ...prev,
      ttsMode: 'api',
      ttsApiBase: ($('setTtsApiBase') && $('setTtsApiBase').value.trim()) || prev.ttsApiBase,
      ttsApiKey: ($('setTtsApiKey') && $('setTtsApiKey').value.trim()) || prev.ttsApiKey,
      ttsApiModel: ($('setTtsApiModel') && $('setTtsApiModel').value.trim()) || prev.ttsApiModel,
      ttsApiVoice: ($('setTtsApiVoice') && $('setTtsApiVoice').value.trim()) || prev.ttsApiVoice,
    };
    state.settings = testSettings;
    speakWithTtsApi(sample, -2).catch(e => { state.settings = prev; stopSpeaking(); showToast(`试听失败：${e && e.message ? e.message : e}`, 3800); }).then(() => { state.settings = prev; });
    return;
  }
  const prev = state.settings;
  state.settings = {
    ...prev,
    ttsMode: 'offline',
    ttsVoice: ($('setTtsVoice') && $('setTtsVoice').value) || prev.ttsVoice,
    ttsRate: clampNumber($('setTtsRate') && $('setTtsRate').value, 0.5, 2, prev.ttsRate),
    ttsPitch: clampNumber($('setTtsPitch') && $('setTtsPitch').value, 0.5, 2, prev.ttsPitch),
  };
  speakWithOfflineTts(sample, -2);
  setTimeout(() => { state.settings = prev; }, 300);
}

/* ============================================================
 * 背景音乐
 * ============================================================ */

async function loadBgmFromStore() {
  const rec = await tvGet('meta', 'bgm');
  if (rec && rec.value && rec.value.blob instanceof Blob) {
    state.bgmFileBlob = rec.value.blob;
    state.bgmBlobName = rec.value.name || '背景音乐';
  } else {
    state.bgmFileBlob = null;
    state.bgmBlobName = '';
  }
}

function updateBgmToggleUI() {
  const btn = $('bgmToggleBtn');
  if (!btn) return;
  const playing = !!(state.bgmAudio && state.bgmAudio.src && !state.bgmAudio.paused);
  btn.classList.toggle('is-active', playing);
  btn.title = playing ? '暂停背景音乐' : '播放背景音乐';
}

function updateBgmLabel() {
  const s = state.settings;
  const label = $('bgmStateLabel');
  if (!label) return;
  const hasFile = !!(s.bgmUseFile && (state.bgmFileBlob || state.bgmObjectUrl));
  const hasUrl = !!String(s.bgmUrl || '').trim();
  if (hasFile) label.textContent = `本地文件：${state.bgmBlobName || s.bgmName || '背景音乐'}`;
  else if (hasUrl) label.textContent = s.bgmEnabled ? '链接音乐 · 已启用' : '链接音乐 · 未启用';
  else label.textContent = '未设置';
}

async function applyBgm() {
  const s = state.settings;
  let src = '';
  if (s.bgmUseFile && state.bgmFileBlob) {
    if (!state.bgmObjectUrl) state.bgmObjectUrl = URL.createObjectURL(state.bgmFileBlob);
    src = state.bgmObjectUrl;
  } else if (s.bgmUrl) {
    src = s.bgmUrl;
  }
  const toggle = $('bgmToggleBtn');
  if (toggle) toggle.hidden = !src || !s.bgmEnabled;
  if (!state.bgmAudio) {
    state.bgmAudio = new Audio();
    state.bgmAudio.loop = true;
    state.bgmAudio.preload = 'auto';
    state.bgmAudio.addEventListener('play', updateBgmToggleUI);
    state.bgmAudio.addEventListener('pause', updateBgmToggleUI);
  }
  const audio = state.bgmAudio;
  const oldSrc = audio.getAttribute('data-src') || '';
  if (oldSrc !== src) {
    audio.setAttribute('data-src', src);
    if (src) audio.src = src;
    else audio.removeAttribute('src');
  }
  audio.volume = Math.max(0, Math.min(1, Number(s.bgmVolume) / 100));
  if (!s.bgmEnabled || !src) {
    try { audio.pause(); } catch (e) {}
    updateBgmLabel();
    updateBgmToggleUI();
    return;
  }
  try { await audio.play(); } catch (e) {}
  updateBgmLabel();
  updateBgmToggleUI();
}

function toggleBgmPlayback() {
  if (!state.bgmAudio || !state.bgmAudio.src) {
    showToast('请先在设置 → 外观里配置背景音乐', 3000);
    return;
  }
  if (state.bgmAudio.paused) state.bgmAudio.play().catch(() => showToast('播放失败，请检查音乐链接或文件', 3000));
  else state.bgmAudio.pause();
  setTimeout(updateBgmToggleUI, 80);
}

async function handleBgmFile(file) {
  if (!file) return;
  if (!/^audio\//i.test(file.type || '') && !/\.(mp3|m4a|aac|ogg|wav|flac|opus)$/i.test(file.name || '')) {
    showToast('请选择音频文件（MP3 / M4A / OGG / WAV 等）', 3200);
    return;
  }
  if (file.size > 40 * 1024 * 1024) {
    showToast('音频文件超过 40MB，建议使用较小的音乐文件或填写音乐链接', 3600);
    return;
  }
  state.bgmFileBlob = file;
  state.bgmBlobName = file.name || '背景音乐';
  state.settings.bgmUseFile = true;
  state.settings.bgmName = state.bgmBlobName;
  if (state.bgmObjectUrl) { try { URL.revokeObjectURL(state.bgmObjectUrl); } catch (e) {} state.bgmObjectUrl = ''; }
  const ok = await tvPut('meta', { key: 'bgm', value: { blob: file, name: state.bgmBlobName, type: file.type || '' } });
  if (!ok) { showToast('背景音乐保存失败（可能存储空间不足）', 3600); return; }
  const urlInput = $('setBgmUrl');
  if (urlInput) urlInput.value = '';
  updateBgmLabel();
  showToast('背景音乐文件已保存到本机，点击「保存设置」后按开关启用', 3400);
}

async function clearBgmAll() {
  state.bgmFileBlob = null;
  state.bgmBlobName = '';
  state.settings.bgmUseFile = false;
  state.settings.bgmUrl = '';
  state.settings.bgmName = '';
  state.settings.bgmEnabled = false;
  writeSettings();
  await tvDelete('meta', 'bgm');
  if (state.bgmObjectUrl) { try { URL.revokeObjectURL(state.bgmObjectUrl); } catch (e) {} state.bgmObjectUrl = ''; }
  const urlInput = $('setBgmUrl'); if (urlInput) urlInput.value = '';
  const en = $('setBgmEnabled'); if (en) en.checked = false;
  await applyBgm();
  showToast('已清除背景音乐', 2400);
}

/* ============================================================
 * 设置
 * ============================================================ */

function loadSettings() {
  const saved = lsGetJson(KEYS.settings, {}) || {};
  const s = { ...DEFAULT_SETTINGS, ...saved };
  s.systemPrompt = String(s.systemPrompt || DEFAULT_SYSTEM_PROMPT);
  s.temperature = clampNumber(s.temperature, 0, 2, DEFAULT_SETTINGS.temperature);
  s.topP = clampNumber(s.topP, 0.05, 1, DEFAULT_SETTINGS.topP);
  s.topK = Math.round(clampNumber(s.topK, 0, 200, DEFAULT_SETTINGS.topK));
  s.minP = clampNumber(s.minP, 0, 0.5, DEFAULT_SETTINGS.minP);
  s.typicalP = clampNumber(s.typicalP, 0.1, 1, DEFAULT_SETTINGS.typicalP);
  s.repeatPenalty = clampNumber(s.repeatPenalty, 0.8, 2, DEFAULT_SETTINGS.repeatPenalty);
  s.freqPenalty = clampNumber(s.freqPenalty, 0, 2, DEFAULT_SETTINGS.freqPenalty);
  s.presencePenalty = clampNumber(s.presencePenalty, 0, 2, DEFAULT_SETTINGS.presencePenalty);
  s.penaltyLastN = Math.round(clampNumber(s.penaltyLastN, 0, 512, DEFAULT_SETTINGS.penaltyLastN));
  s.maxTokens = [0, 128, 256, 512, 1024, 2048, 4096, 8192].includes(Number(s.maxTokens))
    ? Number(s.maxTokens) : DEFAULT_SETTINGS.maxTokens;
  s.contextSize = [1024, 2048, 4096, 8192, 16384].includes(Number(s.contextSize))
    ? Number(s.contextSize) : DEFAULT_SETTINGS.contextSize;
  s.contextCompress = !(s.contextCompress === false || String(s.contextCompress) === 'false');
  s.ttsMode = ['off', 'offline', 'api'].includes(String(s.ttsMode)) ? String(s.ttsMode) : 'off';
  s.ttsVoice = String(s.ttsVoice || '');
  s.ttsRate = clampNumber(s.ttsRate, 0.5, 2, 1);
  s.ttsPitch = clampNumber(s.ttsPitch, 0.5, 2, 1);
  s.ttsApiBase = String(s.ttsApiBase || '').trim();
  s.ttsApiKey = String(s.ttsApiKey || '');
  s.ttsApiModel = String(s.ttsApiModel || 'tts-1').trim() || 'tts-1';
  s.ttsApiVoice = String(s.ttsApiVoice || 'alloy').trim() || 'alloy';
  s.bgmEnabled = s.bgmEnabled === true || String(s.bgmEnabled) === 'true';
  s.bgmUrl = String(s.bgmUrl || '').trim();
  s.bgmUseFile = s.bgmUseFile === true || String(s.bgmUseFile) === 'true';
  s.bgmVolume = Math.round(clampNumber(s.bgmVolume, 0, 100, 35));
  s.bgmName = String(s.bgmName || '');
  s.threads = clampThreads(s.threads);
  if (!['auto', '0', '8', '16', '24', '32'].includes(String(s.gpuLayers))) s.gpuLayers = 'auto';
  s.nBatch = [128, 256, 512, 1024].includes(Number(s.nBatch)) ? Number(s.nBatch) : DEFAULT_SETTINGS.nBatch;
  s.flashAttn = String(s.flashAttn) === 'true' ? 'true' : 'false';
  const cacheTypes = ['f16', 'q8_0', 'q4_0', 'q5_0', 'q5_1', 'q4_1', 'f32'];
  s.cacheK = cacheTypes.includes(String(s.cacheK)) ? String(s.cacheK) : 'f16';
  s.cacheV = cacheTypes.includes(String(s.cacheV)) ? String(s.cacheV) : 'f16';
  s.connectionMode = s.connectionMode === 'api' ? 'api' : 'local';
  s.apiBase = String(s.apiBase || DEFAULT_SETTINGS.apiBase).trim();
  s.apiKey = String(s.apiKey || '');
  s.apiModel = String(s.apiModel || '').trim();
  s.apiStream = String(s.apiStream) === 'false' ? 'false' : 'true';
  s.seed = Number.isFinite(Number(s.seed)) ? Math.round(Number(s.seed)) : -1;
  if (s.seed < -1) s.seed = -1;
  s.stop = String(s.stop || '');
  return s;
}

function writeSettings() {
  lsSet(KEYS.settings, JSON.stringify(state.settings));
}


/* ============================================================
 * 备份与恢复（不包含模型文件）
 * ============================================================ */

function blobToDataUrl(blob) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result || ''));
    reader.onerror = () => reject(reader.error || new Error('读取文件失败'));
    reader.readAsDataURL(blob);
  });
}

function dataUrlToBlob(dataUrl) {
  const s = String(dataUrl || '');
  const comma = s.indexOf(',');
  const head = comma >= 0 ? s.slice(0, comma) : '';
  const mime = (head.match(/^data:([^;]+)/) || [])[1] || 'application/octet-stream';
  const b64 = comma >= 0 ? s.slice(comma + 1) : s;
  const bin = atob(b64);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  return new Blob([bytes], { type: mime });
}

async function collectBackupPayload() {
  const [characters, personas, chats, metaRaw, sessionsRaw] = await Promise.all([
    tvGetAll('characters'),
    tvGetAll('personas'),
    tvGetAll('chats'),
    tvGetAll('meta'),
    tvGetAll('sessions'),
  ]);
  const meta = [];
  for (const m of metaRaw) {
    if (m && m.key === 'bgm' && m.value && m.value.blob instanceof Blob) {
      try {
        const dataUrl = await blobToDataUrl(m.value.blob);
        meta.push({ key: 'bgm', value: { name: m.value.name || '背景音乐', type: m.value.type || m.value.blob.type || '', dataUrl } });
      } catch (e) {}
      continue;
    }
    meta.push(m);
  }
  return {
    app: 'sillang-tavern',
    version: 2,
    exportedAt: new Date().toISOString(),
    settings: state.settings,
    theme: lsGet(KEYS.theme, 'light'),
    activeCharacterId: lsGet(KEYS.activeCharacter, 'default'),
    activePersonaId: lsGet(KEYS.activePersona, ''),
    activeSessions: lsGet(KEYS.activeSessions, '{}'),
    legacyMessages: lsGet(KEYS.legacyMessages, ''),
    tavern: { characters, personas, chats, meta, sessions: sessionsRaw },
  };
}

async function exportBackupData() {
  const btn = document.getElementById('exportBackupBtn');
  const statusEl = document.getElementById('backupStatusText');
  try {
    if (btn) { btn.disabled = true; btn.textContent = '正在打包…'; }
    const payload = await collectBackupPayload();
    const json = JSON.stringify(payload);
    const blob = new Blob([json], { type: 'application/json' });
    const d = new Date();
    const stamp = `${d.getFullYear()}${String(d.getMonth() + 1).padStart(2, '0')}${String(d.getDate()).padStart(2, '0')}-${String(d.getHours()).padStart(2, '0')}${String(d.getMinutes()).padStart(2, '0')}`;
    downloadBlob(blob, `sillang-tavern-backup-${stamp}.json`);
    if (statusEl) statusEl.textContent = `已导出备份（${fmtSize(blob.size)}）：包含聊天记录、角色、设置与背景图，不包含模型文件。`;
    showToast(`备份已导出（${fmtSize(blob.size)}），模型文件未包含`, 3600);
  } catch (e) {
    showToast(`备份导出失败：${e && e.message ? e.message : e}`, 3800);
  } finally {
    if (btn) { btn.disabled = false; btn.textContent = '下载备份数据'; }
  }
}

async function importBackupFile(file) {
  if (!file) return;
  let data;
  try {
    const text = await file.text();
    data = JSON.parse(text);
  } catch (e) {
    showToast('备份文件不是有效的 JSON，无法导入', 3600);
    return;
  }
  if (!data || data.app !== 'sillang-tavern' || !data.tavern || !Array.isArray(data.tavern.characters)) {
    showToast('备份文件格式不正确，不是巳泷酒馆的备份', 3800);
    return;
  }
  let when = '';
  try { when = new Date(data.exportedAt || Date.now()).toLocaleString(); } catch (e) {}
  if (!window.confirm(`导入备份${when ? `（${when}）` : ''}会覆盖当前设备上的全部角色、聊天记录、设置与背景图，模型文件保留不动。是否继续？`)) return;

  const btn = document.getElementById('importBackupBtn');
  const statusEl = document.getElementById('backupStatusText');
  try {
    if (btn) { btn.disabled = true; btn.textContent = '正在导入…'; }
    if (statusEl) statusEl.textContent = '正在写入备份数据…';
    const characters = data.tavern.characters.map(c => normalizeCharacter(c));
    const personas = Array.isArray(data.tavern.personas) ? data.tavern.personas.map(p => normalizePersona(p)) : [];
    const chats = Array.isArray(data.tavern.chats) ? data.tavern.chats.filter(c => c && c.charId) : [];
    const metaRaw = Array.isArray(data.tavern.meta) ? data.tavern.meta.filter(m => m && m.key) : [];
    const sessions = Array.isArray(data.tavern.sessions) ? data.tavern.sessions.filter(s => s && s.id && s.charId) : [];
    const meta = [];
    for (const m of metaRaw) {
      if (m.key === 'bgm' && m.value && typeof m.value.dataUrl === 'string') {
        meta.push({ key: 'bgm', value: { name: m.value.name || '背景音乐', type: m.value.type || '', blob: dataUrlToBlob(m.value.dataUrl) } });
      } else {
        meta.push(m);
      }
    }

    await tvClearStore('characters');
    await tvClearStore('personas');
    await tvClearStore('chats');
    await tvClearStore('meta');
    await tvClearStore('sessions');
    for (const c of characters) { if (!(await tvPut('characters', c))) throw new Error('写入角色数据失败（可能存储空间不足）'); }
    for (const p of personas) { if (!(await tvPut('personas', p))) throw new Error('写入人设数据失败（可能存储空间不足）'); }
    for (const c of chats) { if (!(await tvPut('chats', c))) throw new Error('写入聊天记录失败（可能存储空间不足）'); }
    for (const m of meta) { if (!(await tvPut('meta', m))) throw new Error('写入全局设置失败（可能存储空间不足）'); }
    for (const sess of sessions) {
      const rec = normalizeSessionRecord(sess);
      if (!rec) continue;
      if (!(await tvPut('sessions', { ...rec, messages: trimMessagesForStorage(rec.messages) }))) throw new Error('写入历史会话失败（可能存储空间不足）');
    }

    const settings = { ...DEFAULT_SETTINGS, ...(data.settings && typeof data.settings === 'object' ? data.settings : {}) };
    lsSet(KEYS.settings, JSON.stringify(settings));
    if (data.theme === 'dark' || data.theme === 'light') lsSet(KEYS.theme, data.theme);
    if (data.activeCharacterId) lsSet(KEYS.activeCharacter, String(data.activeCharacterId));
    if (data.activePersonaId) lsSet(KEYS.activePersona, String(data.activePersonaId));
    if (typeof data.activeSessions === 'string' && data.activeSessions) lsSet(KEYS.activeSessions, data.activeSessions);
    else lsDel(KEYS.activeSessions);
    if (typeof data.legacyMessages === 'string' && data.legacyMessages) lsSet(KEYS.legacyMessages, data.legacyMessages);
    else lsDel(KEYS.legacyMessages);

    state.settings = loadSettings();
    state.importingBackup = true;
    if (statusEl) statusEl.textContent = `导入完成：${characters.length} 个角色、${chats.length} 份聊天记录，正在刷新界面…`;
    showToast(`导入完成：${characters.length} 个角色、${chats.length} 份聊天记录，正在刷新…`, 2600);
    try { sessionStorage.setItem('sillang_import_done', '1'); } catch (e) {}
    setTimeout(() => window.location.reload(), 700);
  } catch (e) {
    state.importingBackup = false;
    if (btn) { btn.disabled = false; btn.textContent = '导入备份恢复'; }
    if (statusEl) statusEl.textContent = `导入失败：${e && e.message ? e.message : e}`;
    showToast(`导入失败：${e && e.message ? e.message : e}`, 4200);
  }
}

/* ============================================================
 * IndexedDB：酒馆角色 / 人设 / 聊天 / 全局设置
 * ============================================================ */

let tavernDbPromise = null;

function openTavernDb() {
  if (!('indexedDB' in window)) return Promise.reject(new Error('当前浏览器不支持 IndexedDB'));
  if (!tavernDbPromise) {
    tavernDbPromise = new Promise((resolve, reject) => {
      const req = indexedDB.open(TAVERN_DB, 2);
      req.onupgradeneeded = () => {
        const db = req.result;
        if (!db.objectStoreNames.contains('characters')) db.createObjectStore('characters', { keyPath: 'id' });
        if (!db.objectStoreNames.contains('personas')) db.createObjectStore('personas', { keyPath: 'id' });
        if (!db.objectStoreNames.contains('meta')) db.createObjectStore('meta', { keyPath: 'key' });
        if (!db.objectStoreNames.contains('chats')) db.createObjectStore('chats', { keyPath: 'charId' });
        if (!db.objectStoreNames.contains('sessions')) db.createObjectStore('sessions', { keyPath: 'id' });
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error || new Error('IndexedDB 打开失败'));
    });
  }
  return tavernDbPromise;
}

async function tvGetAll(store) {
  try {
    const db = await openTavernDb();
    return await new Promise((resolve, reject) => {
      const tx = db.transaction(store, 'readonly');
      const req = tx.objectStore(store).getAll();
      req.onsuccess = () => resolve(req.result || []);
      req.onerror = () => reject(req.error);
    });
  } catch (e) { return []; }
}

async function tvGet(store, key) {
  try {
    const db = await openTavernDb();
    return await new Promise((resolve, reject) => {
      const tx = db.transaction(store, 'readonly');
      const req = tx.objectStore(store).get(key);
      req.onsuccess = () => resolve(req.result ?? null);
      req.onerror = () => reject(req.error);
    });
  } catch (e) { return null; }
}

async function tvPut(store, value) {
  try {
    const db = await openTavernDb();
    await new Promise((resolve, reject) => {
      const tx = db.transaction(store, 'readwrite');
      tx.objectStore(store).put(value);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
      tx.onabort = () => reject(tx.error || new Error('写入被中止（可能存储空间不足）'));
    });
    return true;
  } catch (e) {
    console.warn('[tavern] put failed', store, e);
    return false;
  }
}

async function tvDelete(store, key) {
  try {
    const db = await openTavernDb();
    await new Promise((resolve, reject) => {
      const tx = db.transaction(store, 'readwrite');
      tx.objectStore(store).delete(key);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  } catch (e) {}
}

async function tvClearStore(store) {
  const db = await openTavernDb();
  await new Promise((resolve, reject) => {
    const tx = db.transaction(store, 'readwrite');
    tx.objectStore(store).clear();
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error || new Error('清空数据失败'));
    tx.onabort = () => reject(tx.error || new Error('清空数据被中止'));
  });
}

/* ============================================================
 * 角色 / 人设 / 聊天数据模型
 * ============================================================ */

function normalizeCharacter(raw, builtin = false) {
  const src = raw && typeof raw === 'object' ? raw : {};
  const alt = Array.isArray(src.alternateGreetings)
    ? src.alternateGreetings
    : (Array.isArray(src.alternate_greetings) ? src.alternate_greetings
      : (typeof src.altGreetings === 'string' ? src.altGreetings.split(/\r?\n/) : []));
  const tags = Array.isArray(src.tags)
    ? src.tags
    : (typeof src.tags === 'string' ? src.tags.split(/[,，]/) : []);
  const id = String(src.id || uid('char'));
  return {
    id,
    name: String(src.name || '未命名角色').trim().slice(0, 60) || '未命名角色',
    desc: String(src.desc || src.descriptionShort || '').trim(),
    description: String(src.description || '').trim(),
    personality: String(src.personality || '').trim(),
    scenario: String(src.scenario || '').trim(),
    firstMes: String(src.firstMes ?? src.first_mes ?? '').trim(),
    alternateGreetings: alt.map(x => String(x || '').trim()).filter(Boolean),
    mesExample: String(src.mesExample ?? src.mes_example ?? '').trim(),
    systemPrompt: String(src.systemPrompt ?? src.system_prompt ?? '').trim(),
    creatorNotes: String(src.creatorNotes ?? src.creator_notes ?? src.notes ?? '').trim(),
    tags: tags.map(x => String(x || '').trim()).filter(Boolean).slice(0, 16),
    avatar: String(src.avatar || ''),
    background: String(src.background || ''),
    builtin: builtin || id === 'default' || src.builtin === true,
    createdAt: Number(src.createdAt) || Date.now(),
    updatedAt: Number(src.updatedAt) || Date.now(),
  };
}

function normalizePersona(raw) {
  const src = raw && typeof raw === 'object' ? raw : {};
  return {
    id: String(src.id || uid('persona')),
    name: String(src.name || '我').trim().slice(0, 40) || '我',
    avatar: String(src.avatar || ''),
    desc: String(src.desc || '').trim(),
  };
}

function normalizeGlobal(raw) {
  const src = raw && typeof raw === 'object' ? raw : {};
  return {
    background: String(src.background || ''),
    dim: Math.round(clampNumber(src.dim, 20, 90, 55)),
    blur: Math.round(clampNumber(src.blur, 0, 18, 4)),
  };
}

function normalizeMessage(m) {
  if (!m || (m.role !== 'user' && m.role !== 'assistant')) return null;
  const swipes = Array.isArray(m.swipes)
    ? m.swipes.map(x => String(x ?? ''))
    : undefined;
  let swipeIndex = Number.isInteger(m.swipeIndex) ? m.swipeIndex : 0;
  if (swipes && swipes.length) {
    swipeIndex = Math.max(0, Math.min(swipes.length - 1, swipeIndex));
  }
  const content = swipes && swipes.length ? swipes[swipeIndex] : String(m.content ?? '');
  return {
    role: m.role,
    content,
    ts: Number(m.ts) || Date.now(),
    stats: m.stats || undefined,
    error: m.error || undefined,
    image: typeof m.image === 'string' ? m.image : undefined,
    imageName: m.imageName ? String(m.imageName) : undefined,
    fileName: m.fileName ? String(m.fileName) : undefined,
    fileType: m.fileType ? String(m.fileType) : undefined,
    fileSize: Number(m.fileSize) || undefined,
    fileText: typeof m.fileText === 'string' ? m.fileText : undefined,
    swipes: swipes && swipes.length > 1 ? swipes : undefined,
    swipeIndex: swipes && swipes.length > 1 ? swipeIndex : undefined,
    isGreeting: m.isGreeting === true ? true : undefined,
  };
}

function activeCharacter() {
  return state.characters.find(c => c.id === state.activeCharacterId)
    || state.characters.find(c => c.id === 'default')
    || state.characters[0]
    || DEFAULT_CHARACTER;
}

function activePersona() {
  return state.personas.find(p => p.id === state.activePersonaId)
    || state.personas[0]
    || DEFAULT_PERSONA;
}

function makeGreetingMessages(char) {
  const swipes = [char.firstMes, ...(char.alternateGreetings || [])]
    .map(s => String(s || '').trim())
    .filter(Boolean);
  if (!swipes.length) return [];
  return [{
    role: 'assistant',
    content: swipes[0],
    swipes: swipes.length > 1 ? swipes : undefined,
    swipeIndex: swipes.length > 1 ? 0 : undefined,
    isGreeting: true,
    ts: Date.now(),
  }];
}

function trimMessagesForStorage(messages) {
  return (messages || [])
    .filter(m => m && (m.role === 'user' || (m.content && m.content.trim()) || m.error))
    .slice(-MAX_STORED_MESSAGES)
    .map(m => {
      const out = {
        role: m.role,
        content: String(m.content || ''),
        ts: m.ts || Date.now(),
      };
      if (m.stats) out.stats = m.stats;
      if (m.error) out.error = m.error;
      if (m.image) out.image = m.image;
      if (m.imageName) out.imageName = m.imageName;
      if (m.fileName) out.fileName = m.fileName;
      if (m.fileType) out.fileType = m.fileType;
      if (m.fileSize) out.fileSize = m.fileSize;
      if (m.fileText) out.fileText = m.fileText;
      if (m.swipes && m.swipes.length > 1) {
        out.swipes = m.swipes;
        out.swipeIndex = m.swipeIndex || 0;
      }
      if (m.isGreeting) out.isGreeting = true;
      return out;
    });
}

async function saveChatFor(charId, messages) {
  if (!charId) return;
  await tvPut('chats', { charId, messages: trimMessagesForStorage(messages), updatedAt: Date.now() });
}

function saveMessages() {
  if (state.importingBackup) return;
  if (!state.activeCharacterId || !state.activeSessionId) return;
  saveActiveSession().catch(() => {});
}

function loadLegacyMessages() {
  const arr = lsGetJson(KEYS.legacyMessages, []);
  if (!Array.isArray(arr)) return [];
  return arr
    .map(m => normalizeMessage({
      role: m && m.role,
      content: m && m.content,
      ts: m && m.ts,
      stats: m && m.stats,
    }))
    .filter(Boolean)
    .slice(-MAX_STORED_MESSAGES);
}

async function loadChatFor(charId) {
  const rec = await tvGet('chats', charId);
  if (rec && Array.isArray(rec.messages)) {
    state.messages = rec.messages.map(normalizeMessage).filter(Boolean);
    return;
  }
  let initial = [];
  if (charId === 'default') {
    const legacy = loadLegacyMessages();
    if (legacy.length) {
      initial = legacy;
      lsDel(KEYS.legacyMessages);
    }
  }
  const char = state.characters.find(c => c.id === charId);
  if (!initial.length && char) initial = makeGreetingMessages(char);
  state.messages = initial;
  if (initial.length) saveChatFor(charId, initial);
}

/* ============================================================
 * 多会话 / 分支 / 历史记录
 * ============================================================ */

function getActiveSessionMap() {
  const m = lsGetJson(KEYS.activeSessions, {});
  return m && typeof m === 'object' ? m : {};
}

function setActiveSessionMap(charId, sessionId) {
  if (!charId || !sessionId) return;
  const m = getActiveSessionMap();
  m[charId] = sessionId;
  try { lsSet(KEYS.activeSessions, JSON.stringify(m)); } catch (e) {}
}

function normalizeSessionRecord(raw) {
  if (!raw || typeof raw !== 'object') return null;
  const charId = String(raw.charId || 'default');
  const messages = (Array.isArray(raw.messages) ? raw.messages : []).map(normalizeMessage).filter(Boolean);
  return {
    id: String(raw.id || uid('sess')),
    charId,
    title: String(raw.title || ''),
    messages,
    createdAt: Number(raw.createdAt) || Date.now(),
    updatedAt: Number(raw.updatedAt) || Date.now(),
    branchOf: raw.branchOf ? String(raw.branchOf) : undefined,
  };
}

function sessionDisplayTitle(rec) {
  if (!rec) return '新对话';
  const t = String(rec.title || '').trim();
  if (t) return t;
  const firstUser = (rec.messages || []).find(m => m && m.role === 'user' && ((m.content || '').trim() || m.image || m.fileName));
  if (firstUser) return ((firstUser.content || '').replace(/\s+/g, ' ').trim() || firstUser.fileName || '文件消息').slice(0, 24);
  const firstAny = (rec.messages || []).find(m => m && ((m.content || '').trim() || m.fileName));
  if (firstAny) return (firstAny.content || firstAny.fileName || '新对话').replace(/\s+/g, ' ').trim().slice(0, 24);
  return '新对话';
}

function fmtSessionTime(ts) {
  const d = new Date(Number(ts) || Date.now());
  const now = new Date();
  const sameDay = d.toDateString() === now.toDateString();
  const hm = `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
  if (sameDay) return `今天 ${hm}`;
  return `${d.getMonth() + 1}/${d.getDate()} ${hm}`;
}

async function saveActiveSession() {
  const charId = state.activeCharacterId;
  const sid = state.activeSessionId;
  if (!charId || !sid) return;
  let rec = state.sessions.find(s => s.id === sid);
  const now = Date.now();
  if (!rec) {
    rec = { id: sid, charId, title: '', messages: [], createdAt: now, updatedAt: now };
    state.sessions.push(rec);
  }
  rec.charId = charId;
  rec.messages = state.messages.map(m => normalizeMessage(m)).filter(Boolean);
  if (!String(rec.title || '').trim()) rec.title = sessionDisplayTitle({ messages: rec.messages });
  rec.updatedAt = now;
  await tvPut('sessions', { ...rec, messages: trimMessagesForStorage(rec.messages) });
  await saveChatFor(charId, state.messages);
}

async function loadSessionsForCharacter(charId) {
  const all = await tvGetAll('sessions');
  let list = all.filter(s => s && s.charId === charId).map(normalizeSessionRecord).filter(Boolean);
  if (!list.length) {
    const char = state.characters.find(c => c.id === charId) || activeCharacter();
    const legacy = await tvGet('chats', charId);
    const legacyMsgs = legacy && Array.isArray(legacy.messages) ? legacy.messages.map(normalizeMessage).filter(Boolean) : [];
    const msgs = legacyMsgs.length ? legacyMsgs : makeGreetingMessages(char);
    const now = Date.now();
    const rec = {
      id: uid('sess'), charId, title: sessionDisplayTitle({ messages: msgs }),
      messages: msgs, createdAt: now, updatedAt: (legacy && legacy.updatedAt) || now,
    };
    list = [rec];
    await tvPut('sessions', { ...rec, messages: trimMessagesForStorage(msgs) });
  }
  list.sort((a, b) => b.updatedAt - a.updatedAt);
  state.sessions = list;
  const map = getActiveSessionMap();
  let saved = map[charId];
  if (!list.some(s => s.id === saved)) saved = list[0].id;
  state.activeSessionId = saved;
  setActiveSessionMap(charId, saved);
  const active = list.find(s => s.id === saved) || list[0];
  state.messages = (active.messages || []).map(normalizeMessage).filter(Boolean);
}

async function createNewSessionForActiveChar(opts = {}) {
  const char = activeCharacter();
  const now = Date.now();
  const greeting = makeGreetingMessages(char);
  const rec = {
    id: uid('sess'), charId: char.id, title: String(opts.title || '').trim(),
    messages: greeting, createdAt: now, updatedAt: now,
  };
  state.sessions.push(rec);
  state.activeSessionId = rec.id;
  setActiveSessionMap(char.id, rec.id);
  state.messages = greeting;
  await tvPut('sessions', { ...rec, messages: trimMessagesForStorage(greeting) });
  saveMessages();
  renderAllChat();
  updateComposerState();
  return rec;
}

async function switchSession(sessionId, charId) {
  if (!sessionId) return;
  if (state.generating) { showToast('正在生成回答，请先停止生成'); return; }
  if (charId && charId !== state.activeCharacterId) {
    await saveActiveSession().catch(() => {});
    if (!state.characters.some(c => c.id === charId)) return;
    state.activeCharacterId = charId;
    lsSet(KEYS.activeCharacter, charId);
    await loadSessionsForCharacter(charId);
    const rec = state.sessions.find(s => s.id === sessionId);
    if (!rec) { closeModal('sessions'); renderAllChat(); updateComposerState(); return; }
    state.activeSessionId = rec.id;
    setActiveSessionMap(charId, rec.id);
    state.messages = (rec.messages || []).map(normalizeMessage).filter(Boolean);
    closeModal('sessions');
    renderAllChat();
    updateComposerState();
    showToast(`已打开会话：${sessionDisplayTitle(rec)}`, 2600);
    return;
  }
  const rec = state.sessions.find(s => s.id === sessionId);
  if (!rec) return;
  await saveActiveSession().catch(() => {});
  state.activeSessionId = rec.id;
  setActiveSessionMap(state.activeCharacterId, rec.id);
  state.messages = (rec.messages || []).map(normalizeMessage).filter(Boolean);
  closeModal('sessions');
  renderAllChat();
  updateComposerState();
  showToast(`已打开会话：${sessionDisplayTitle(rec)}`, 2600);
}

async function collectAllSessionsWithLegacy() {
  const stored = (await tvGetAll('sessions')).map(normalizeSessionRecord).filter(Boolean);
  const map = new Map(stored.map(s => [s.id, s]));
  for (const s of state.sessions) {
    const copy = { ...s, messages: trimMessagesForStorage(s.messages) };
    if (s.id === state.activeSessionId) copy.updatedAt = Date.now();
    map.set(s.id, normalizeSessionRecord(copy));
  }
  for (const c of state.characters) {
    if (Array.from(map.values()).some(s => s.charId === c.id)) continue;
    const legacy = await tvGet('chats', c.id);
    if (legacy && Array.isArray(legacy.messages) && legacy.messages.length) {
      const msgs = legacy.messages.map(normalizeMessage).filter(Boolean);
      const rec = {
        id: uid('sess'), charId: c.id, title: sessionDisplayTitle({ messages: msgs }),
        messages: msgs, createdAt: legacy.updatedAt || Date.now(), updatedAt: legacy.updatedAt || Date.now(),
      };
      await tvPut('sessions', { ...rec, messages: trimMessagesForStorage(msgs) });
      map.set(rec.id, rec);
    }
  }
  const list = Array.from(map.values()).filter(Boolean);
  list.sort((a, b) => b.updatedAt - a.updatedAt);
  state.sessionsAll = list;
  return list;
}

function renderSessionsList() {
  const listEl = $('sessionsList');
  const emptyEl = $('sessionsEmpty');
  const countEl = $('sessionsCount');
  const list = state.sessionsAll || [];
  if (countEl) countEl.textContent = `${list.length} 个会话`;
  if (!listEl) return;
  if (!list.length) {
    listEl.innerHTML = '';
    if (emptyEl) emptyEl.hidden = false;
    return;
  }
  if (emptyEl) emptyEl.hidden = true;
  listEl.innerHTML = list.map(s => {
    const char = state.characters.find(c => c.id === s.charId) || activeCharacter();
    const msgs = s.messages || [];
    const active = s.charId === state.activeCharacterId && s.id === state.activeSessionId;
    const last = [...msgs].reverse().find(m => (m.content || '').trim() || m.fileName || m.image);
    let preview = '还没有消息';
    if (last) {
      const txt = (last.content || '').replace(/\s+/g, ' ').trim();
      preview = txt ? txt.slice(0, 96) : (last.fileName ? `[文件] ${last.fileName}` : '[图片]');
    }
    return `<div class="session-item${active ? ' is-active' : ''}" data-session-id="${escapeAttr(s.id)}" data-session-char="${escapeAttr(s.charId)}">
      <div class="session-avatar">${avatarInner(char, char.id === 'default' ? 'logo' : 'text')}</div>
      <div class="session-info">
        <div class="session-title">${escapeHtml(sessionDisplayTitle(s))}${active ? ' · 当前' : ''}</div>
        <div class="session-meta"><span>${escapeHtml(char.name)}</span><span>${msgs.length} 条消息</span><span>${fmtSessionTime(s.updatedAt)}</span>${s.branchOf ? '<span>分支</span>' : ''}</div>
        <div class="session-preview">${escapeHtml(preview)}</div>
      </div>
      <div class="session-actions">
        <button class="btn btn--sm btn--primary" type="button" data-session-open="${escapeAttr(s.id)}" data-session-char="${escapeAttr(s.charId)}">打开</button>
        <button class="btn btn--sm" type="button" data-session-delete="${escapeAttr(s.id)}" data-session-char="${escapeAttr(s.charId)}">删除</button>
      </div>
    </div>`;
  }).join('');
}

async function openSessionsModal() {
  await saveActiveSession().catch(() => {});
  await collectAllSessionsWithLegacy();
  renderSessionsList();
  const modal = $('sessionsModal');
  if (modal) modal.hidden = false;
}

async function refreshSessionsModal() {
  await collectAllSessionsWithLegacy();
  renderSessionsList();
}

async function deleteSessionById(sessionId, charId) {
  const rec = (state.sessionsAll || []).find(s => s.id === sessionId)
    || state.sessions.find(s => s.id === sessionId);
  if (!rec) return;
  if (!window.confirm(`删除会话「${sessionDisplayTitle(rec)}」及其中的聊天记录？`)) return;
  const targetCharId = charId || rec.charId;
  await tvDelete('sessions', sessionId);
  if (targetCharId === state.activeCharacterId) {
    state.sessions = state.sessions.filter(s => s.id !== sessionId);
    if (state.activeSessionId === sessionId) {
      if (!state.sessions.length) {
        await createNewSessionForActiveChar();
      } else {
        const next = [...state.sessions].sort((a, b) => b.updatedAt - a.updatedAt)[0];
        state.activeSessionId = next.id;
        setActiveSessionMap(targetCharId, next.id);
        state.messages = (next.messages || []).map(normalizeMessage).filter(Boolean);
        saveMessages();
      }
    }
    renderAllChat();
    updateComposerState();
  }
  await refreshSessionsModal();
  showToast('会话已删除', 2200);
}

async function branchChatFrom(index) {
  if (state.generating) { showToast('正在生成回答，请先停止生成'); return; }
  const msg = state.messages[index];
  if (!msg) return;
  await saveActiveSession().catch(() => {});
  const copy = state.messages.slice(0, index + 1).map(m => ({
    ...normalizeMessage(m),
    ...(m.swipes && m.swipes.length > 1 ? { swipes: [...m.swipes], swipeIndex: m.swipeIndex || 0 } : {}),
  })).filter(Boolean);
  try { stopSpeaking(); } catch (e) {}
  const now = Date.now();
  const baseTitle = sessionDisplayTitle({ messages: state.messages }).slice(0, 14);
  const rec = {
    id: uid('sess'), charId: state.activeCharacterId, title: `分支 · ${baseTitle}`,
    messages: copy, createdAt: now, updatedAt: now, branchOf: state.activeSessionId,
  };
  state.sessions.push(rec);
  state.activeSessionId = rec.id;
  setActiveSessionMap(state.activeCharacterId, rec.id);
  state.messages = copy.map(normalizeMessage).filter(Boolean);
  await tvPut('sessions', { ...rec, messages: trimMessagesForStorage(copy) });
  saveMessages();
  renderAllChat();
  updateComposerState();
  updateHeaderUI();
  showToast(`已创建分支会话（${copy.length} 条消息），在「会话」里可随时切回原对话`, 3400);
}

/* ============================================================
 * 图片压缩 / 读取
 * ============================================================ */

function dataUrlToArrayBuffer(dataUrl) {
  const idx = String(dataUrl || '').indexOf(',');
  const b64 = idx >= 0 ? dataUrl.slice(idx + 1) : dataUrl;
  const bin = atob(b64);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  return bytes.buffer;
}

function readFileAsDataURL(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result || ''));
    reader.onerror = () => reject(reader.error || new Error('读取图片失败'));
    reader.readAsDataURL(file);
  });
}

async function compressImageFile(file, maxDim = 1024, quality = 0.86, forcePng = false) {
  const dataUrl = await readFileAsDataURL(file);
  const img = await new Promise((resolve, reject) => {
    const im = new Image();
    im.onload = () => resolve(im);
    im.onerror = () => reject(new Error('图片无法解码'));
    im.src = dataUrl;
  });
  const scale = Math.min(1, maxDim / Math.max(img.naturalWidth || 1, img.naturalHeight || 1));
  const w = Math.max(1, Math.round((img.naturalWidth || 1) * scale));
  const h = Math.max(1, Math.round((img.naturalHeight || 1) * scale));
  const canvas = document.createElement('canvas');
  canvas.width = w;
  canvas.height = h;
  const ctx = canvas.getContext('2d');
  const usePng = forcePng || /image\/png/i.test(file.type || '');
  if (!usePng) {
    ctx.fillStyle = '#ffffff';
    ctx.fillRect(0, 0, w, h);
  }
  ctx.drawImage(img, 0, 0, w, h);
  return usePng ? canvas.toDataURL('image/png') : canvas.toDataURL('image/jpeg', quality);
}

/* ============================================================
 * 主题 / 场景背景
 * ============================================================ */

function applyTheme(theme) {
  const value = theme === 'dark' ? 'dark' : 'light';
  state.theme = value;
  document.documentElement.setAttribute('data-theme', value);
  els.themeIcon.innerHTML = value === 'dark' ? SUN_ICON : MOON_ICON;
  lsSet(KEYS.theme, value);
}

function applyScene() {
  const char = activeCharacter();
  const bg = char.background || state.global.background;
  const dim = clampNumber(state.global.dim, 20, 90, 55);
  const blur = clampNumber(state.global.blur, 0, 18, 4);
  if (bg) {
    els.sceneBg.hidden = false;
    els.sceneBg.style.backgroundImage = `url("${bg.replace(/"/g, '\\"')}")`;
    els.sceneBg.style.setProperty('--scene-blur', `${blur}px`);
    els.chatPanel.style.setProperty('--scene-dim', String(dim / 100));
    els.chatPanel.classList.add('has-scene');
  } else {
    els.sceneBg.hidden = true;
    els.sceneBg.style.backgroundImage = '';
    els.chatPanel.classList.remove('has-scene');
  }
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

    const trimmed = rawLine.trim();
    if (!trimmed) { closeList(); continue; }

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
 * 头像 / 角色条 / 空状态 / 消息渲染
 * ============================================================ */

function avatarInner(entity, fallback = 'text', cls = '') {
  if (entity && entity.avatar) {
    return `<img src="${escapeAttr(entity.avatar)}" alt="">`;
  }
  if (fallback === 'logo') return LOGO_SVG;
  const name = String((entity && (entity.name || entity.id)) || '?').trim();
  return `<span class="${cls}">${escapeHtml(name.charAt(0).toUpperCase() || '?')}</span>`;
}

function renderCharacterStrip() {
  const char = activeCharacter();
  const persona = activePersona();
  els.charStripAvatar.innerHTML = avatarInner(char, 'logo');
  els.charStripName.textContent = char.name;
  els.charStripDesc.textContent = char.desc || (char.description ? char.description.slice(0, 42) : '还没有填写角色简介');
  els.charStripDesc.title = char.desc || char.description || '';
  els.personaAvatar.innerHTML = avatarInner(persona, 'text');
  els.personaAvatar.title = `用户人设：${persona.name}`;
}

function renderEmptyState() {
  const char = activeCharacter();
  const persona = activePersona();
  const isDefault = !char.avatar && char.id === 'default';
  els.emptyAvatar.classList.toggle('is-default', isDefault);
  els.emptyAvatar.innerHTML = avatarInner(char, isDefault ? 'logo' : 'text');
  els.emptyTitle.textContent = char.name;
  els.emptyDesc.textContent = char.desc || char.description || '选择本地 GGUF 模型或填写自己的 API，挑选一张角色卡就能开始对话。';
  els.emptyEyebrow.textContent = char.id === 'default' ? 'CHARACTER CARD · LOCAL & API' : 'CHARACTER CARD';
  const tags = (char.tags || []).slice(0, 8);
  els.emptyTags.innerHTML = tags.map(t => `<span class="tag">${escapeHtml(t)}</span>`).join('');

  const apiMode = state.settings.connectionMode === 'api';
  const hasConn = hasConnection();
  els.emptyConnectBtn.textContent = apiMode
    ? (hasConn ? '修改 API 连接' : '填写 API 连接')
    : (hasConn ? '更换本地模型' : '连接本地模型');
  if (hasConn) {
    els.emptyTip.innerHTML = apiMode
      ? `<strong>${escapeHtml(state.settings.apiModel)}</strong> · 自定义 API 已就绪，发送消息即可开始。`
      : `已连接 <strong>${escapeHtml(shortName(state.loaded.name, 28))}</strong> · ${fmtSize(state.loaded.size)}${state.loaded.multimodal ? ' · 支持图片输入' : ''}`;
  } else {
    els.emptyTip.innerHTML = apiMode
      ? '在「参数 → 连接」里填写 OpenAI 兼容 API 地址、密钥与模型名称。'
      : '推荐使用「模型库 → 推荐下载」里的 Qwen3.5 2B / 4B Q4 无审查模型，支持多模态图片输入；也可以上传或扫描本机 GGUF。';
  }
  els.emptyConnectBtn.dataset.mode = apiMode ? 'api' : 'local';
  els.emptyLibraryBtn.dataset.persona = persona.id;
}

function messageActionButtons(msg, index) {
  const hasText = !!String(msg.content || '').trim();
  const speaking = state.speakingIndex === index;
  return `${hasText ? `<button class="copy-btn${speaking ? ' is-speaking' : ''}" type="button" data-speak-index="${index}">${speaking ? '停止朗读' : '朗读'}</button>` : ''}
    <button class="copy-btn" type="button" data-copy-index="${index}">复制</button>
    <button class="copy-btn" type="button" data-branch-index="${index}">分支</button>`;
}

function messageFileBadge(msg) {
  if (!msg.fileName) return '';
  const size = msg.fileSize ? ` · ${fmtSize(msg.fileSize)}` : '';
  return `<div class="msg-file-badge">文件：${escapeHtml(msg.fileName)}${size}</div>`;
}

function messageRow(msg, index) {
  if (msg.role === 'user') {
    const persona = activePersona();
    const hasImg = !!msg.image;
    const imageHtml = hasImg
      ? `<div class="msg-images"><img src="${escapeAttr(msg.image)}" alt="${escapeAttr(msg.imageName || '用户发送的图片')}"></div>`
      : '';
    const fileHtml = messageFileBadge(msg);
    const textHtml = msg.content ? `<div class="msg-text">${escapeHtml(msg.content)}</div>` : '';
    return `<div class="msg msg--user" data-index="${index}">
      <div class="msg-bubble${hasImg ? ' has-image' : ''}">${imageHtml}${fileHtml}${textHtml}
        <div class="msg-footer">${messageActionButtons(msg, index)}</div>
      </div>
      <div class="msg-avatar${persona.avatar ? ' has-img' : ''}">${avatarInner(persona, 'text')}</div>
    </div>`;
  }

  const char = activeCharacter();
  const isStreaming = state.generating && index === state.messages.length - 1 && msg.role === 'assistant';
  const stat = msg.stats ? `<span class="msg-stat">${escapeHtml(msg.stats)}</span>` : '';
  const swipes = msg.swipes && msg.swipes.length > 1;
  const swipeIndex = msg.swipeIndex || 0;
  const swipeHtml = swipes
    ? `<div class="swipe-controls">
         <button class="swipe-btn" type="button" data-swipe-dir="-1" data-swipe-index="${index}" aria-label="上一张开场白">‹</button>
         <span class="swipe-count">${swipeIndex + 1}/${msg.swipes.length}</span>
         <button class="swipe-btn" type="button" data-swipe-dir="1" data-swipe-index="${index}" aria-label="下一张开场白">›</button>
       </div>`
    : '';
  return `<div class="msg msg--assistant${isStreaming ? ' streaming' : ''}" data-index="${index}">
    <div class="msg-avatar${char.avatar ? ' has-img' : ''}">${avatarInner(char, 'logo')}</div>
    <div class="msg-bubble">
      <div class="msg-meta"><strong>${escapeHtml(char.name)}</strong><span>${fmtTime(msg.ts)}</span>${stat}${swipeHtml}</div>
      <div class="msg-content">${renderMarkdown(msg.content)}</div>
      ${msg.error ? `<div class="msg-error">${escapeHtml(msg.error)}</div>` : ''}
      <div class="msg-footer">
        ${messageActionButtons(msg, index)}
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
    const near = el.scrollHeight - el.scrollTop - el.clientHeight < 180;
    if (!near) return;
  }
  requestAnimationFrame(() => { el.scrollTop = el.scrollHeight; });
}

function renderAllChat() {
  applyScene();
  renderCharacterStrip();
  renderEmptyState();
  renderMessages();
  updateComposerState();
}

/* ============================================================
 * 模型分组 / 扫描 / 本地模型库（沿用旧版逻辑并扩展）
 * ============================================================ */

function splitShardInfo(name) {
  const m = String(name).match(/^(.*)-(\d{5})-of-(\d{5})\.gguf$/i);
  if (!m) return null;
  return { base: m[1], index: Number(m[2]), total: Number(m[3]) };
}

function collectModelGroups(fileItems) {
  const groups = new Map();
  const mmprojItems = [];

  for (const item of fileItems) {
    const file = item.file;
    if (!file || !/\.gguf$/i.test(file.name)) continue;
    if (/mmproj/i.test(file.name)) {
      mmprojItems.push(item);
      continue; // 识别到的视觉编码器会搭配到同目录的主模型上
    }
    const path = item.path || file.name;
    const folder = item.groupPrefix || path.replace(/\/[^/]*$/, '');
    const shard = splitShardInfo(file.name);

    if (shard && shard.total >= 2) {
      const key = `split:${folder}:${shard.base}`;
      let g = groups.get(key);
      if (!g) {
        g = {
          id: key,
          name: shard.base + '.gguf',
          path,
          folder,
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
        folder,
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

  const list = Array.from(groups.values());
  for (const item of mmprojItems) {
    const file = item.file;
    const path = item.path || file.name;
    const folder = item.groupPrefix || path.replace(/\/[^/]*$/, '');
    const candidates = list.filter(g => (g.folder || '') === folder && !g.mmprojFile);
    if (candidates.length === 1) {
      candidates[0].mmprojFile = { file, path, handle: item.handle || null };
      candidates[0].size += file.size;
    }
  }

  return list.map(g => {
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
      : '还没有模型。点击上方「常用模型列表」挑选常用模型，或「上传 GGUF 文件」。';
    return;
  }

  els.modelEmpty.hidden = true;
  els.modelList.innerHTML = all.slice(0, 160).map(g => {
    const loaded = state.loaded && state.loaded.groupId === g.id;
    const loadingThis = state.loading && state.loadingName === g.name;
    const badges = [];
    if (g.mmprojFile) badges.push('<span class="badge badge--ok">多模态</span>');
    if (g.split) badges.push(`<span class="badge">${g.files.length}/${g.totalShards} 分片</span>`);
    if (!g.complete) badges.push('<span class="badge badge--warn">分片不完整</span>');
    if (g.size > 2.2 * 1024 * 1024 * 1024) badges.push('<span class="badge badge--warn">大模型</span>');
    if (loaded) badges.push('<span class="badge badge--ok">已加载</span>');

    return `<div class="model-item${loaded ? ' is-loaded' : ''}">
      <div class="model-badge-icon">${g.split ? `${g.totalShards}<br>分片` : 'GGUF'}</div>
      <div class="model-info">
        <span class="model-name" title="${escapeAttr(g.name)}">${escapeHtml(g.name)}</span>
        <div class="model-meta">
          <span>${fmtSize(g.size)}</span>
          ${badges.join('')}
          <span class="model-path" title="${escapeAttr(g.path)}">${escapeHtml(g.path)}</span>
        </div>
      </div>
      <button class="model-load-btn" type="button" data-load-id="${escapeAttr(g.id)}"
        ${(!g.complete || state.loading || state.generating) ? 'disabled' : ''}>
        ${loadingThis ? '加载中…' : loaded ? '重新加载' : '加载'}
      </button>
    </div>`;
  }).join('');
}

/* ---------- IndexedDB：旧版扫描句柄记忆 ---------- */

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
  } catch (e) { return []; }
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
  } catch (e) {}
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
        <span class="recent-name" title="${escapeAttr(r.name)}">${escapeHtml(r.name)}</span>
        <span class="recent-meta">${fmtSize(r.size)}${r.split ? ` · ${r.handles.length} 分片` : ''} · ${escapeHtml(r.path || '')}</span>
      </div>
      <button class="btn btn--sm" type="button" data-recent-load="${escapeAttr(r.id)}" ${state.loading ? 'disabled' : ''}>加载</button>
      <button class="icon-btn" type="button" data-recent-remove="${escapeAttr(r.id)}" title="移除记录" aria-label="移除记录" style="width:34px;height:34px;box-shadow:none">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6M10 11v5M14 11v5"/></svg>
      </button>
    </div>
  `).join('');
}

/* ---------- 扫描设备 / 上传模型 ---------- */

function isSkippableDir(name) {
  return !name || name.startsWith('.') || name === 'node_modules' || name === 'Android/data' || name === 'Android/obb';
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
        if (/(^|\/)Android\/(data|obb)$/i.test(prefix + '/' + name)) continue;
        await walkDirectory(handle, `${prefix}/${name}`, depth + 1, out, counter);
      }
    }
  } catch (e) {}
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
  const mmprojCount = ggufs.filter(f => /mmproj/i.test(f.name)).length;
  const items = ggufs.map(f => ({
    file: f,
    path: f.name,
    groupPrefix: '',
    source: 'upload',
  }));
  const groups = collectModelGroups(items);
  for (const g of groups) g.skipFastCache = true;
  addDiscovered(groups);
  els.modelFilter.value = '';
  renderModelList();
  const hasMmproj = groups.some(g => g.mmprojFile);
  updateScanNote(`已读取 ${groups.length} 个模型（${ggufs.length} 个 GGUF 文件）${hasMmproj ? '，已自动为模型搭配视觉编码器 mmproj（支持图片输入）' : ''}，点击「加载」即可开始聊天；模型会保存到本地，刷新或重启后仍可直接加载。`);
  if (!groups.length) {
    showToast('只发现 mmproj 视觉编码器文件；请同时选择主模型，或使用推荐下载');
    return;
  }
  persistUploadedGroups(groups).catch(err => {
    console.warn('持久化上传模型失败', err);
    showToast('模型已读取，但保存到本地失败，刷新后需要重新上传', 4000);
  });
  if (groups.length === 1 && groups[0].complete) {
    loadModelGroup(groups[0]);
  } else if (groups.some(g => !g.complete)) {
    showToast('检测到不完整的分片，请一次选中全部分片文件');
  } else {
    showToast(`发现 ${groups.length} 个模型，请选择要加载的一个`);
  }
}

/* ============================================================
 * Wllama 加载：本地模型 + 推荐下载
 * ============================================================ */

async function disposeEngine() {
  if (state.wllama) {
    const old = state.wllama;
    state.wllama = null;
    try { await old.exit(); } catch (e) {}
  }
}

function isAbortLikeError(err) {
  const name = err && err.name ? String(err.name) : '';
  const msg = err && err.message ? String(err.message) : String(err || '');
  return name === 'AbortError' || /\(abort\)|aborted|abort\b/i.test(msg);
}

function explainModelError(err) {
  const msg = (err && err.message) ? String(err.message) : String(err || '未知错误');
  if (/quota|storage is full|quotaexceeded/i.test(msg)) {
    return '浏览器存储空间不足，无法缓存这个模型。请清理站点存储或换一个更小的模型。';
  }
  if (/memory|alloc|out of memory|oom|bad_alloc|rangeerror/i.test(msg)) {
    return '内存不足：这个模型对当前设备太大了，加载被中断。建议换更小的 Q4 量化模型，或在参数里把上下文调到 1024。';
  }
  if (isAbortLikeError(err)) {
    return '模型加载被中断（ABORT）：通常是 WebGPU 或多线程初始化失败。已自动尝试 CPU 兼容模式；如果仍失败，请刷新页面、关闭其他占用内存的页面，或换更小的 Q4 模型。';
  }
  if (/gguf|magic|invalid|version/i.test(msg)) {
    return '模型加载失败：文件可能不是有效的 GGUF，或下载不完整。';
  }
  if (/sharedarraybuffer|thread|jspi|simd|wasm/i.test(msg)) {
    return '当前浏览器运行环境不支持该 WASM 特性，请更新 Chrome / Edge 后重试。';
  }
  if (/fetch|network|failed|cors|opfs|quota/i.test(msg)) {
    return `模型下载/读取失败：${msg}`;
  }
  return `模型加载失败：${msg}`;
}

function buildLocalLoadParams(overrides = {}) {
  const s = state.settings;
  const params = {
    n_ctx: Number(s.contextSize) || 2048,
    n_threads: Number(s.threads) || 4,
    n_batch: Number(s.nBatch) || 256,
    flash_attn: s.flashAttn === 'true',
    cache_type_k: s.cacheK || 'f16',
    cache_type_v: s.cacheV || 'f16',
  };
  if (s.gpuLayers !== 'auto') params.n_gpu_layers = Number(s.gpuLayers) || 0;
  if (overrides.cpuOnly) params.n_gpu_layers = 0;
  if (overrides.singleThread) params.n_threads = 1;
  return params;
}

function makeEngine() {
  return new Wllama(CONFIG_PATHS, {
    logger: {
      debug: () => {},
      log: () => {},
      warn: (...args) => console.warn('[wllama]', ...args),
      error: (...args) => console.error('[wllama]', ...args),
    },
  });
}

function setLoadingUI(loading, name = '') {
  state.loading = loading;
  state.loadingName = loading ? name : '';
  updateHeaderUI();
  renderModelList();
  renderRecent();
  renderRecommended();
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
    els.modelCurrent.textContent = `已加载：${state.loaded.name} · ${fmtSize(state.loaded.size)} · ctx ${info.n_ctx || state.settings.contextSize}${state.loaded.multimodal ? ' · 支持图片' : ''}`;
  } else {
    els.modelCurrent.className = 'model-current';
    els.modelCurrent.textContent = '尚未加载模型';
  }
  updateLocalSummary();
  updateComposerState();
}

function updateHeaderUI() {
  const apiMode = state.settings.connectionMode === 'api';
  if (state.loading) {
    els.modelName.textContent = '加载中…';
    els.statusDot.className = 'status-dot loading';
  } else if (apiMode && state.settings.apiModel) {
    els.modelName.textContent = shortName(state.settings.apiModel, 22);
    els.modelPill.title = `当前 API：${normalizeApiBase(state.settings.apiBase)}（点击修改连接）`;
    els.statusDot.className = 'status-dot loaded';
  } else if (!apiMode && state.loaded) {
    els.modelName.textContent = shortName(state.loaded.name, 22);
    els.modelPill.title = `当前模型：${state.loaded.name}（点击切换）`;
    els.statusDot.className = 'status-dot loaded';
  } else {
    els.modelName.textContent = apiMode ? '填写 API' : '选择模型';
    els.modelPill.title = apiMode ? '填写 OpenAI 兼容 API 连接' : '选择、上传、扫描或下载本地模型';
    els.statusDot.className = 'status-dot';
  }

  if (state.generating) els.engineNote.textContent = '正在生成回答 · 本机 / API';
  else if (apiMode) els.engineNote.textContent = '自定义 OpenAI 兼容 API · 密钥只存本机';
  else if ('gpu' in navigator) els.engineNote.textContent = '本地 GGUF · WebGPU / WASM · 无需终端';
  else els.engineNote.textContent = '本地 GGUF · WASM CPU · 无需终端和端口';
}

const LOCAL_UPLOAD_CACHE_ORIGIN = 'https://sillang.local/upload/';

function canUseOpfs() {
  return !!(navigator.storage && typeof navigator.storage.getDirectory === 'function');
}

async function getOpfsDir(name, create = true) {
  if (!canUseOpfs()) throw new Error('当前浏览器不支持本地文件存储');
  const root = await navigator.storage.getDirectory();
  return root.getDirectoryHandle(name, { create });
}

function safeOpfsName(name) {
  return String(name || 'file.bin').replace(/[^a-zA-Z0-9._-]/g, '_').slice(0, 140) || 'file.bin';
}

function baseFileName(pathOrUrl) {
  try {
    const s = String(pathOrUrl || '');
    if (/^https?:\/\//i.test(s)) {
      const u = new URL(s);
      const parts = u.pathname.split('/').filter(Boolean);
      return decodeURIComponent(parts[parts.length - 1] || 'model.gguf');
    }
    return decodeURIComponent(s.split('?')[0].split('/').filter(Boolean).pop() || 'model.gguf');
  } catch (e) {
    return String(pathOrUrl || 'model.gguf').split('/').pop().split('?')[0] || 'model.gguf';
  }
}

async function ensurePersistentStorage() {
  try {
    if (navigator.storage && typeof navigator.storage.persist === 'function') {
      let already = false;
      if (typeof navigator.storage.persisted === 'function') already = await navigator.storage.persisted();
      if (!already) await navigator.storage.persist();
    }
  } catch (e) {}
}

async function clearOpfsDir(name) {
  if (!canUseOpfs()) return;
  try {
    const root = await navigator.storage.getDirectory();
    await root.removeEntry(name, { recursive: true });
  } catch (e) {}
}

function loadUploadedManifest() {
  const arr = lsGetJson(KEYS.uploadedModels, []);
  state.uploadedManifest = Array.isArray(arr)
    ? arr.filter(r => r && r.id && Array.isArray(r.files) && r.files.length)
    : [];
}

function saveUploadedManifest() {
  try { lsSet(KEYS.uploadedModels, JSON.stringify(state.uploadedManifest)); } catch (e) {}
}

async function copyFileToOpfs(dir, file, opfsName) {
  try { await dir.removeEntry(opfsName); } catch (e) {}
  const handle = await dir.getFileHandle(opfsName, { create: true });
  let writable = null;
  try {
    writable = await handle.createWritable();
    if (typeof file.stream === 'function') {
      const reader = file.stream().getReader();
      while (true) {
        const { done, value } = await reader.read();
        if (done) break;
        await writable.write(value);
      }
    } else {
      await writable.write(file);
    }
    await writable.close();
    writable = null;
    const stored = await handle.getFile();
    if (!stored.size || stored.size !== file.size) throw new Error('保存后的文件不完整');
    return stored;
  } catch (e) {
    try { if (writable) await writable.abort(); } catch (_) {}
    try { await dir.removeEntry(opfsName); } catch (_) {}
    throw e;
  }
}

async function persistUploadedGroups(groups) {
  const list = (groups || []).filter(g => g && g.files && g.files.length && !(g.split && !g.complete));
  if (!list.length) return 0;
  let dir;
  try {
    dir = await getOpfsDir(OPFS_UPLOAD_DIR, true);
  } catch (e) {
    showToast('当前浏览器不支持本地持久化，刷新后需要重新上传模型', 4200);
    return 0;
  }
  const existingFingerprints = new Set(state.uploadedManifest.map(r => r.fingerprint).filter(Boolean));
  let persistedCount = 0;
  for (const g of list) {
    const fingerprint = [
      ...g.files.map(f => `${f.file.name}:${f.file.size}:${f.file.lastModified || 0}`),
      ...(g.mmprojFile && g.mmprojFile.file ? [`${g.mmprojFile.file.name}:${g.mmprojFile.file.size}:${g.mmprojFile.file.lastModified || 0}`] : []),
    ].join('|');
    if (existingFingerprints.has(fingerprint)) continue;
    const recId = uid('up');
    const files = [];
    let ok = true;
    const ordered = [...g.files].sort((a, b) => a.index - b.index);
    for (let i = 0; i < ordered.length; i++) {
      const f = ordered[i].file;
      const opfsName = `${safeOpfsName(recId)}__m${i}__${safeOpfsName(f.name).slice(-70)}`;
      try {
        const stored = await copyFileToOpfs(dir, f, opfsName);
        files.push({ role: 'model', opfsName, origName: f.name, index: ordered[i].index, size: stored.size });
      } catch (e) {
        console.warn('保存上传模型分片失败', e);
        ok = false;
        break;
      }
    }
    if (ok && g.mmprojFile && g.mmprojFile.file) {
      const f = g.mmprojFile.file;
      const opfsName = `${safeOpfsName(recId)}__mmproj__${safeOpfsName(f.name).slice(-70)}`;
      try {
        const stored = await copyFileToOpfs(dir, f, opfsName);
        files.push({ role: 'mmproj', opfsName, origName: f.name, size: stored.size });
      } catch (e) {
        console.warn('保存上传模型视觉编码器失败', e);
        ok = false;
      }
    }
    if (!ok) {
      for (const rf of files) {
        try { await dir.removeEntry(rf.opfsName); } catch (e) {}
      }
      showToast(`模型「${shortName(g.name, 18)}」保存到本地失败，刷新后需要重新上传`, 4200);
      continue;
    }
    const modelCount = files.filter(x => x.role === 'model').length;
    const rec = {
      id: recId,
      name: g.name,
      path: g.path || g.name,
      createdAt: Date.now(),
      size: files.reduce((sum, f) => sum + (Number(f.size) || 0), 0),
      complete: true,
      split: modelCount > 1,
      totalShards: modelCount,
      fingerprint,
      files,
    };
    state.uploadedManifest.push(rec);
    existingFingerprints.add(fingerprint);
    saveUploadedManifest();
    persistedCount++;
  }
  if (persistedCount > 0) {
    showToast(`已把 ${persistedCount} 个模型保存到本地，刷新或重新打开后仍可直接加载`, 3400);
  }
  return persistedCount;
}

async function restorePersistedUploads() {
  loadUploadedManifest();
  if (!state.uploadedManifest.length) return 0;
  let dir;
  try {
    dir = await getOpfsDir(OPFS_UPLOAD_DIR, false);
  } catch (e) {
    state.uploadedManifest = [];
    saveUploadedManifest();
    return 0;
  }
  let restored = 0;
  const kept = [];
  for (const rec of state.uploadedManifest) {
    try {
      const modelEntries = [...rec.files].filter(f => f.role !== 'mmproj').sort((a, b) => (a.index || 0) - (b.index || 0));
      const modelFiles = [];
      let mmprojFile = null;
      let total = 0;
      for (const f of modelEntries) {
        const fh = await dir.getFileHandle(f.opfsName);
        const file = await fh.getFile();
        if (!file.size) throw new Error('empty');
        modelFiles.push({ file, index: f.index ?? modelFiles.length });
        total += file.size;
      }
      const mmEntry = rec.files.find(f => f.role === 'mmproj');
      if (mmEntry) {
        const fh = await dir.getFileHandle(mmEntry.opfsName);
        const file = await fh.getFile();
        if (!file.size) throw new Error('empty');
        mmprojFile = { file, path: mmEntry.origName || mmEntry.opfsName };
        total += file.size;
      }
      if (!modelFiles.length) throw new Error('empty');
      const group = {
        id: `uploaded:${rec.id}`,
        name: rec.name,
        path: rec.path || rec.name,
        files: modelFiles,
        mmprojFile,
        handles: [],
        totalShards: rec.totalShards || modelFiles.length,
        complete: true,
        size: total,
        source: 'upload-persisted',
        split: modelFiles.length > 1,
        skipFastCache: true,
        persisted: true,
        uploadId: rec.id,
      };
      state.discovered.set(group.id, group);
      kept.push(rec);
      restored++;
    } catch (e) {
      console.warn('恢复上传模型失败', rec && rec.name, e);
    }
  }
  if (kept.length !== state.uploadedManifest.length) {
    state.uploadedManifest = kept;
    saveUploadedManifest();
  }
  return restored;
}

function canUseLocalFastCache(group) {
  return !!(group && !group.skipFastCache && !group.split && group.files && group.files.length === 1 &&
    group.files[0].file && typeof group.files[0].file.slice === 'function' &&
    navigator.storage && typeof navigator.storage.getDirectory === 'function');
}

function localUploadCacheUrl(file, kind, hasMmproj) {
  const stamp = `${file.size}-${file.lastModified || 0}`;
  const safeName = String(file.name || 'model.gguf').replace(/[\\/:*?"<>|#%]/g, '_').slice(0, 80);
  const leaf = kind === 'mmproj' ? 'mmproj.gguf' : (hasMmproj ? 'model-v.gguf' : 'model.gguf');
  return `${LOCAL_UPLOAD_CACHE_ORIGIN}${stamp}/${encodeURIComponent(safeName)}/${leaf}`;
}

function makeProgressFileStream(file, onProgress) {
  let offset = 0;
  const CHUNK = 8 * 1024 * 1024;
  return new ReadableStream({
    async pull(controller) {
      if (offset >= file.size) {
        controller.close();
        return;
      }
      const end = Math.min(file.size, offset + CHUNK);
      try {
        const buf = await file.slice(offset, end).arrayBuffer();
        offset = end;
        try { onProgress(offset, file.size); } catch (e) {}
        controller.enqueue(new Uint8Array(buf));
      } catch (e) {
        controller.error(e);
      }
    },
  });
}

async function cacheLocalModelFile(cache, file, url, onProgress) {
  const entries = await cache.list();
  const existing = entries.find(e => e.metadata && e.metadata.originalURL === url);
  if (existing && Number(existing.size) === Number(file.size) && Number(existing.metadata.originalSize) === Number(file.size)) {
    try { onProgress(file.size, file.size, true); } catch (e) {}
    return true;
  }
  if (existing) {
    try { await cache.deleteMany(e => e.name === existing.name); } catch (e) {}
  }
  const name = await cache.getNameFromURL(url);
  try {
    await cache.write(name, makeProgressFileStream(file, onProgress), {
      originalURL: url,
      originalSize: file.size,
      etag: 'sillang-local',
    });
  } catch (e) {
    try { await cache.deleteMany(entry => entry.name === name); } catch (_) {}
    throw e;
  }
  return false;
}

async function pruneOtherUploadCache(cache, keepUrls) {
  try {
    await cache.deleteMany(entry =>
      entry.metadata &&
      String(entry.metadata.originalURL || '').startsWith(LOCAL_UPLOAD_CACHE_ORIGIN) &&
      !keepUrls.includes(entry.metadata.originalURL)
    );
  } catch (e) {}
}

let loadPulseTimer = null;

function setLoadProgress(label, percent, sub) {
  if (!els.loadProgress) return;
  const p = Math.max(0, Math.min(100, Math.round(Number(percent) || 0)));
  els.loadProgress.hidden = false;
  if (els.loadProgressLabel) els.loadProgressLabel.textContent = label || '正在加载模型';
  if (els.loadProgressPct) els.loadProgressPct.textContent = `${p}%`;
  if (els.loadProgressBar) els.loadProgressBar.style.width = `${p}%`;
  if (els.loadProgressSub && sub !== undefined) els.loadProgressSub.textContent = sub || '';
}

function stopLoadProgressPulse() {
  if (loadPulseTimer) {
    clearInterval(loadPulseTimer);
    loadPulseTimer = null;
  }
}

function hideLoadProgress() {
  stopLoadProgressPulse();
  if (els.loadProgress) els.loadProgress.hidden = true;
}

function startLoadProgressPulse(startPct, label) {
  stopLoadProgressPulse();
  const from = Math.max(0, Math.min(98, Number(startPct) || 0));
  const started = performance.now();
  setLoadProgress(label || '正在加载模型', from, '正在初始化模型权重与上下文，请稍候…');
  loadPulseTimer = setInterval(() => {
    const elapsed = (performance.now() - started) / 1000;
    const cur = from + (99 - from) * (1 - Math.pow(0.5, elapsed / 4.2));
    const pct = Math.min(99, Math.max(from, cur));
    setLoadProgress(label || '正在加载模型', pct, `已用时 ${Math.floor(elapsed)} 秒 · 加载完成前请保持页面在前台`);
  }, 250);
}

async function finishLoadProgress(delay = 260) {
  stopLoadProgressPulse();
  setLoadProgress('加载完成', 100, '模型已就绪，可以开始聊天');
  if (delay > 0) await new Promise(r => setTimeout(r, delay));
}

async function loadModelGroupEngine(engine, group, safeMode) {
  const blobs = group.files.map(f => f.file);
  if (group.mmprojFile && group.mmprojFile.file) blobs.push(group.mmprojFile.file);
  if (safeMode) {
    startLoadProgressPulse(12, 'CPU 兼容模式加载中');
    await engine.loadModel(blobs, buildLocalLoadParams({ cpuOnly: true, singleThread: true }));
    return;
  }
  const params = buildLocalLoadParams();
  if (canUseLocalFastCache(group)) {
    const mainFile = group.files[0].file;
    const mmFile = group.mmprojFile && group.mmprojFile.file ? group.mmprojFile.file : null;
    const mainUrl = localUploadCacheUrl(mainFile, 'model', !!mmFile);
    const mmUrl = mmFile ? localUploadCacheUrl(mmFile, 'mmproj', true) : '';
    const cache = engine.cacheManager;
    const total = mainFile.size + (mmFile ? mmFile.size : 0);
    let done = 0;
    let lastPct = -1;
    try {
      if (!cache || typeof cache.write !== 'function' || typeof cache.list !== 'function') {
        throw new Error('当前运行环境不支持本地模型缓存');
      }
      els.modelCurrent.className = 'model-current loading';
      els.modelCurrent.textContent = `正在检查本机模型缓存…`;
      await pruneOtherUploadCache(cache, [mainUrl, mmUrl].filter(Boolean));
      const updateCacheProgress = () => {
        const ratio = total > 0 ? Math.min(1, done / total) : 1;
        const displayed = Math.round(ratio * 70);
        if (displayed === lastPct) return;
        lastPct = displayed;
        const sub = `${fmtSize(done)} / ${fmtSize(total)}`;
        els.modelCurrent.className = 'model-current loading';
        els.modelCurrent.textContent = `正在为本地模型建立快速读取缓存 · ${displayed}%（${sub}）`;
        setLoadProgress('建立快速读取缓存', displayed, sub);
      };
      const hitMain = await cacheLocalModelFile(cache, mainFile, mainUrl, (loaded) => {
        done = loaded;
        updateCacheProgress();
      });
      done = mainFile.size;
      if (mmFile) {
        await cacheLocalModelFile(cache, mmFile, mmUrl, (loaded) => {
          done = mainFile.size + loaded;
          updateCacheProgress();
        });
        done = total;
      }
      updateCacheProgress();
      els.modelCurrent.className = 'model-current loading';
      els.modelCurrent.textContent = hitMain
        ? `已命中本机缓存，正在快速加载 ${group.name}…`
        : `缓存完成，正在加载 ${group.name}…`;
      startLoadProgressPulse(72, hitMain ? '正在从本机缓存加载模型' : '正在加载模型权重');
      await engine.loadModelFromUrl(
        { url: mainUrl, mmprojUrl: mmUrl || undefined },
        { ...params, useCache: true }
      );
    } catch (cacheErr) {
      console.warn('本地模型快速缓存失败，改用直接读取', cacheErr);
      try { await engine.exit(); } catch (e) {}
      if (isAbortLikeError(cacheErr)) throw cacheErr;
      const directEngine = makeEngine();
      els.modelCurrent.className = 'model-current loading';
      els.modelCurrent.textContent = `正在直接加载本地模型（未写入快速缓存）…`;
      startLoadProgressPulse(12, '正在直接加载本地模型');
      await directEngine.loadModel(blobs, params);
      showToast('浏览器存储空间不足，已直接读取本地文件（加载会稍慢）', 3600);
      return directEngine;
    }
    return engine;
  }
  startLoadProgressPulse(12, '正在加载本地模型');
  await engine.loadModel(blobs, params);
  return engine;
}

async function loadModelGroup(group) {
  if (!group || !group.files || !group.files.length || state.loading || state.generating) return;
  if (!group.complete) {
    showToast('分片不完整，请一次选中该模型的全部分片');
    return;
  }
  openModelModal();
  setLoadingUI(true, group.name);
  setLoadProgress('准备本地模型', 2, '正在读取本地 GGUF 文件…');

  try {
    await disposeEngine();
    let engine = null;
    let usedSafe = false;
    let lastErr = null;
    for (let attempt = 0; attempt < 2; attempt++) {
      const safe = attempt === 1;
      engine = makeEngine();
      try {
        if (safe) {
          showToast('检测到加载中断，正在用 CPU 兼容模式重试…', 3200);
          els.modelCurrent.className = 'model-current loading';
          els.modelCurrent.textContent = `加载被中断，正在用 CPU 兼容模式重试 ${group.name}…`;
        }
        const resultEngine = await loadModelGroupEngine(engine, group, safe);
        if (resultEngine && resultEngine !== engine) engine = resultEngine;
        usedSafe = safe;
        lastErr = null;
        break;
      } catch (err) {
        lastErr = err;
        try { await engine.exit(); } catch (e) {}
        engine = null;
        if (!safe && isAbortLikeError(err)) {
          console.warn('本地模型加载出现 ABORT，切换 CPU 兼容模式重试', err);
          continue;
        }
        throw err;
      }
    }
    if (!engine) throw lastErr || new Error('模型加载失败');

    let info = {};
    try { info = engine.getLoadedContextInfo() || {}; } catch (e) {}
    try {
      const trainCtx = Number(engine.metadata && engine.metadata.hparams && engine.metadata.hparams.nCtxTrain);
      if (trainCtx && Number(info.n_ctx) > trainCtx) info.n_ctx = trainCtx;
    } catch (e) {}
    let supportsImage = !!(info && info.has_image_input);
    try {
      if (typeof engine.supportInputModality === 'function') supportsImage = supportsImage || !!engine.supportInputModality('image');
    } catch (e) {}
    if (supportsImage) info.has_image_input = true;
    state.wllama = engine;
    state.loaded = {
      groupId: group.id,
      name: group.name,
      path: group.path,
      size: group.size,
      info,
      multimodal: supportsImage,
      recommendId: group.recommendId || '',
    };
    await finishLoadProgress(280);
    hideLoadProgress();
    setLoadingUI(false);
    updateHeaderUI();
    if (group.source === 'scan') saveRecentHandleGroup(group).catch(() => {});
    if (info && info.has_chat === false) {
      showToast(`模型已加载（无内置对话模板，将使用基础对话格式）${usedSafe ? ' · CPU 兼容模式' : ''}`, 3000);
    } else if (supportsImage) {
      showToast(`已加载 ${shortName(group.name, 24)} · 支持图片输入${usedSafe ? ' · CPU 兼容模式' : ''}`, 3200);
    } else {
      showToast(`已加载 ${shortName(group.name, 24)}${usedSafe ? ' · CPU 兼容模式' : ''}`);
    }
    closeModal('model');
    els.input.focus();
  } catch (err) {
    console.error(err);
    stopLoadProgressPulse();
    hideLoadProgress();
    await disposeEngine();
    state.loaded = null;
    setLoadingUI(false);
    const msg = explainModelError(err);
    els.modelCurrent.className = 'model-current error';
    els.modelCurrent.textContent = msg;
    showToast(msg, 3800);
    updateHeaderUI();
  }
  renderRecommended();
  renderAllChat();
}

function loadCachedRecommended() {
  const arr = lsGetJson(KEYS.cachedRecommended, []);
  state.cachedRecommended = Array.isArray(arr) ? arr.map(String) : [];
}

function saveCachedRecommended() {
  lsSet(KEYS.cachedRecommended, JSON.stringify(Array.from(new Set(state.cachedRecommended))));
}

function loadDownloadedManifest() {
  const arr = lsGetJson(KEYS.downloadedModels, []);
  state.downloaded = {};
  if (Array.isArray(arr)) {
    for (const rec of arr) {
      if (rec && rec.id && Array.isArray(rec.files) && rec.files.length) state.downloaded[rec.id] = rec;
    }
  }
}

function saveDownloadedManifest() {
  try { lsSet(KEYS.downloadedModels, JSON.stringify(Object.values(state.downloaded))); } catch (e) {}
}

function findDownloadedByRepo(repo) {
  if (!repo) return null;
  return Object.values(state.downloaded).find(rec => rec && rec.repo === repo) || null;
}

function findActiveDownloadByRepo(repo) {
  if (!repo) return null;
  for (const entry of state.downloads.values()) {
    if (entry && entry.repo === repo) return entry;
  }
  return null;
}

function itemDownloadFiles(item) {
  if (Array.isArray(item.downloadFiles) && item.downloadFiles.length) return item.downloadFiles;
  const files = [];
  if (item.url) files.push({ role: 'model', name: baseFileName(item.url), url: item.url });
  if (item.mmprojUrl) files.push({ role: 'mmproj', name: baseFileName(item.mmprojUrl), url: item.mmprojUrl });
  return files;
}

function downloadSourceUrls(url, preferMirror = false) {
  const u = String(url || '');
  let intl = u;
  let mirror = u;
  if (u.includes('hf-mirror.com')) {
    intl = u.replace('https://hf-mirror.com', 'https://huggingface.co');
    mirror = u;
  } else if (u.includes('huggingface.co')) {
    intl = u;
    mirror = u.replace('https://huggingface.co', 'https://hf-mirror.com');
  } else {
    return [u];
  }
  return preferMirror ? [mirror, intl] : [intl, mirror];
}

function makeBackgroundOpfsName(id, index, name) {
  return `${safeOpfsName(id).slice(0, 78)}__${index}__${safeOpfsName(name).slice(-70)}`;
}

function downloadStatusText(entry) {
  const pct = Math.floor(entry.pct || 0);
  const src = entry.sourceLabel ? ` · ${entry.sourceLabel}` : '';
  if (!entry.total) return `后台下载 ${fmtSize(entry.loaded || 0)}${src}`;
  return `后台下载 ${pct}% · ${fmtSize(entry.loaded || 0)} / ${fmtSize(entry.total)}${src}`;
}

function updateDownloadCardProgress(entry) {
  if (!entry) return;
  const total = Number(entry.total) || 0;
  const pct = total > 0 ? Math.max(0, Math.min(100, (Number(entry.loaded) || 0) / total * 100)) : 0;
  entry.pct = pct;
  document.querySelectorAll('[data-download-progress]').forEach(el => {
    if (el.getAttribute('data-download-progress') === entry.id) el.style.width = `${pct}%`;
  });
  document.querySelectorAll('[data-rec-status]').forEach(el => {
    if (el.getAttribute('data-rec-status') === entry.id) el.textContent = downloadStatusText(entry);
  });
}

function explainDownloadError(err) {
  const msg = err && err.message ? String(err.message) : String(err || '');
  if (/Abort/i.test(msg)) return '已取消下载';
  if (/quota|storage is full|quotaexceeded/i.test(msg)) return '本地存储空间不足，请清理浏览器空间后重试';
  if (!msg || /failed to fetch|networkerror|network error|load failed/i.test(msg)) {
    return '国际源 huggingface.co 和国内镜像 hf-mirror.com 都下载失败，请检查网络或开启 VPN/加速器后重试';
  }
  return `下载失败：${msg}`;
}

async function downloadFileToOpfs(dir, url, opfsName, opts = {}) {
  try { await dir.removeEntry(opfsName); } catch (e) {}
  const handle = await dir.getFileHandle(opfsName, { create: true });
  let writable = null;
  try {
    const res = await fetch(url, {
      method: 'GET',
      mode: 'cors',
      credentials: 'omit',
      signal: opts.signal,
      headers: { Accept: '*/*' },
    });
    if (!res.ok || !res.body) throw new Error(`HTTP ${res.status}`);
    const contentLength = Number(res.headers.get('content-length')) || 0;
    if (opts.onStart) opts.onStart(contentLength);
    writable = await handle.createWritable();
    const reader = res.body.getReader();
    let loaded = 0;
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      if (opts.signal && opts.signal.aborted) {
        try { await reader.cancel(); } catch (e) {}
        throw new DOMException('Aborted', 'AbortError');
      }
      await writable.write(value);
      loaded += value.byteLength;
      if (opts.onBytes) opts.onBytes(loaded, contentLength);
    }
    await writable.close();
    writable = null;
    const stored = await handle.getFile();
    if (!stored.size) throw new Error('下载文件为空');
    return stored;
  } catch (err) {
    try { if (writable) await writable.abort(); } catch (e) {}
    try { await dir.removeEntry(opfsName); } catch (e) {}
    throw err;
  }
}

async function runBackgroundDownload(entry, ctrl) {
  const item = entry.item;
  const preferMirror = !!(item.apiViaMirror || (state.hfApiHost && state.hfApiHost.includes('hf-mirror.com')));
  let dir;
  try {
    dir = await getOpfsDir(OPFS_DOWNLOAD_DIR, true);
  } catch (e) {
    throw new Error('当前浏览器不支持本地文件存储');
  }
  const storedFiles = [];
  let loadedBefore = 0;
  let usedMirror = false;
  try {
    for (let idx = 0; idx < entry.files.length; idx++) {
      if (ctrl.signal.aborted) throw new DOMException('Aborted', 'AbortError');
      const f = entry.files[idx];
      const opfsName = makeBackgroundOpfsName(entry.id, idx, f.name);
      const urls = downloadSourceUrls(f.url, preferMirror);
      let stored = null;
      let lastErr = null;
      for (let si = 0; si < urls.length; si++) {
        if (ctrl.signal.aborted) throw new DOMException('Aborted', 'AbortError');
        const srcUrl = urls[si];
        const isMirror = srcUrl.includes('hf-mirror.com');
        entry.sourceLabel = isMirror ? '国内镜像' : '国际源';
        entry.loaded = loadedBefore;
        updateDownloadCardProgress(entry);
        try {
          stored = await downloadFileToOpfs(dir, srcUrl, opfsName, {
            signal: ctrl.signal,
            onStart: (contentLength) => {
              if (!entry.total && contentLength > 0) entry.total = loadedBefore + contentLength;
              updateDownloadCardProgress(entry);
            },
            onBytes: (loaded) => {
              entry.loaded = loadedBefore + loaded;
              updateDownloadCardProgress(entry);
            },
          });
          usedMirror = isMirror;
          break;
        } catch (err) {
          if (ctrl.signal.aborted || (err && err.name === 'AbortError')) throw new DOMException('Aborted', 'AbortError');
          console.warn(`后台下载源失败（${isMirror ? '国内镜像' : '国际源'}）：${srcUrl}`, err);
          lastErr = err;
          entry.loaded = loadedBefore;
          updateDownloadCardProgress(entry);
        }
      }
      if (!stored) throw lastErr || new Error('所有下载源均失败');
      storedFiles.push({ role: f.role, name: f.name, opfsName, size: stored.size });
      loadedBefore += stored.size;
      entry.loaded = loadedBefore;
      if (!entry.total) entry.total = loadedBefore;
      updateDownloadCardProgress(entry);
    }
    const record = {
      id: entry.id,
      name: entry.name,
      repo: entry.repo || item.repo || '',
      sizeBytes: loadedBefore,
      files: storedFiles,
      source: usedMirror ? 'mirror' : 'huggingface',
      createdAt: Date.now(),
      recommendId: entry.id,
      mmprojUrl: item.mmprojUrl || '',
    };
    state.downloaded[entry.id] = record;
    saveDownloadedManifest();
    delete state.downloadErrors[entry.id];
    state.downloads.delete(entry.id);
    state.downloadAborts.delete(entry.id);
    renderRecommended();
    showToast(`后台下载完成：${shortName(entry.name, 22)}，点击「加载」即可使用，不影响当前模型`, 4200);
  } catch (err) {
    const aborted = ctrl.signal.aborted || (err && err.name === 'AbortError');
    for (let i = 0; i < entry.files.length; i++) {
      try { await dir.removeEntry(makeBackgroundOpfsName(entry.id, i, entry.files[i].name)); } catch (e) {}
    }
    state.downloads.delete(entry.id);
    state.downloadAborts.delete(entry.id);
    if (aborted) {
      showToast('已取消后台下载', 2400);
    } else {
      const msg = explainDownloadError(err);
      state.downloadErrors[entry.id] = msg;
      showToast(`后台下载失败：${msg}`, 4600);
    }
    renderRecommended();
  }
}

function startBackgroundDownload(item) {
  if (!item) return;
  const existing = state.downloads.get(item.id);
  if (existing && existing.status === 'downloading') {
    showToast('这个模型正在后台下载中');
    return;
  }
  const files = itemDownloadFiles(item);
  if (!files.length) {
    showToast('这个模型没有可下载的文件');
    return;
  }
  delete state.downloadErrors[item.id];
  const entry = {
    id: item.id,
    item,
    repo: item.repo || '',
    name: item.name,
    files,
    status: 'downloading',
    loaded: 0,
    total: Number(item.sizeBytes) || 0,
    pct: 0,
    sourceLabel: '',
    error: '',
  };
  state.downloads.set(item.id, entry);
  const ctrl = new AbortController();
  state.downloadAborts.set(item.id, ctrl);
  renderRecommended();
  showToast(`已开始后台下载：${shortName(item.name, 22)}，可继续用当前模型聊天`, 3200);
  runBackgroundDownload(entry, ctrl).catch(err => {
    console.error('后台下载异常', err);
    if (state.downloads.get(item.id) === entry) state.downloads.delete(item.id);
    state.downloadAborts.delete(item.id);
    const msg = explainDownloadError(err);
    state.downloadErrors[item.id] = msg;
    showToast(`后台下载失败：${msg}`, 4200);
    renderRecommended();
  });
}

function cancelBackgroundDownload(id) {
  const ctrl = state.downloadAborts.get(id);
  if (ctrl) {
    try { ctrl.abort(); } catch (e) {}
  }
}

async function loadDownloadedRecord(record) {
  if (!record) return;
  if (state.loading || state.generating) {
    showToast('正在加载模型或生成回复，请稍候再切换模型', 3000);
    return;
  }
  let dir;
  try {
    dir = await getOpfsDir(OPFS_DOWNLOAD_DIR, false);
  } catch (e) {
    delete state.downloaded[record.id];
    saveDownloadedManifest();
    renderRecommended();
    showToast('下载的模型文件已被清理，请重新下载', 3200);
    return;
  }
  try {
    const modelFiles = [];
    let mmprojFile = null;
    let total = 0;
    const ordered = [...record.files].sort((a, b) => (a.role === 'mmproj' ? 1 : 0) - (b.role === 'mmproj' ? 1 : 0));
    for (const f of ordered) {
      let fh;
      try { fh = await dir.getFileHandle(f.opfsName); } catch (e) { throw new Error('下载的模型文件已丢失，请重新下载'); }
      const file = await fh.getFile();
      if (!file.size) throw new Error('下载的模型文件为空，请重新下载');
      total += file.size;
      if (f.role === 'mmproj') mmprojFile = { file, path: f.name || f.opfsName };
      else modelFiles.push({ file, index: modelFiles.length });
    }
    if (!modelFiles.length) throw new Error('没有可加载的模型文件，请重新下载');
    const group = {
      id: `downloaded:${record.id}`,
      name: record.name,
      path: record.repo || record.name,
      files: modelFiles,
      mmprojFile,
      complete: true,
      size: total || record.sizeBytes,
      source: 'downloaded',
      split: modelFiles.length > 1,
      totalShards: modelFiles.length,
      skipFastCache: true,
      persisted: true,
      recommendId: record.recommendId || record.id,
    };
    await loadModelGroup(group);
  } catch (e) {
    const msg = e && e.message ? e.message : '读取已下载模型失败';
    showToast(`加载失败：${msg}`, 4000);
    if (/丢失|为空|清理|重新下载/.test(msg)) {
      delete state.downloaded[record.id];
      saveDownloadedManifest();
      renderRecommended();
    }
  }
}

function fmtHfCount(n) {
  n = Number(n) || 0;
  if (n >= 1000000) return (n / 1000000).toFixed(1).replace(/\.0$/, '') + 'M';
  if (n >= 1000) return (n / 1000).toFixed(1).replace(/\.0$/, '') + 'k';
  return String(n);
}

function normalizeRecQuery(raw) {
  let q = String(raw || '').trim().replace(/\s+/g, ' ');
  if (!q) return '';
  q = q.replace(/无审查|无限制|不审查|破限/g, ' uncensored ');
  q = q.replace(/多模态|视觉/g, ' vision ');
  q = q.replace(/手机|移动端/g, ' ');
  q = q.replace(/\s+/g, ' ').trim();
  return q;
}

function syncRecTabsUI() {
  if (!els.recTabs) return;
  els.recTabs.querySelectorAll('[data-rec-cat]').forEach(btn => {
    const active = btn.dataset.recCat === state.recCategory;
    btn.classList.toggle('is-active', active);
    btn.setAttribute('aria-selected', active ? 'true' : 'false');
  });
}

function filteredRecommendedModels() {
  const q = String(state.recQuery || '').trim().toLowerCase();
  const cat = state.recCategory === 'all' ? 'all' : state.recCategory;
  return RECOMMENDED_MODELS.filter(item => {
    if (cat !== 'all' && !(item.cats || []).includes(cat)) return false;
    if (!q) return true;
    const hay = [item.name, item.desc, item.badge, item.quant, item.fit, item.repo, (item.cats || []).join(' ')].join(' ').toLowerCase();
    return q.split(/\s+/).filter(Boolean).every(word => hay.includes(word));
  });
}

function recommendedCardHtml(item, busy) {
  const loaded = state.loaded && state.loaded.recommendId === item.id;
  const record = state.downloaded[item.id] || null;
  const dl = state.downloads.get(item.id) || null;
  const downloading = !!(dl && dl.status === 'downloading');
  const dlErr = state.downloadErrors[item.id] || '';
  const pct = downloading ? Math.max(0, Math.min(100, Number(dl.pct) || 0)) : 0;

  let statusText = '';
  if (downloading) statusText = downloadStatusText(dl);
  else if (loaded) statusText = '已加载';
  else if (record) statusText = '已下载，点击加载';
  else if (dlErr) statusText = '下载失败，点击重试';

  let actionHtml = '';
  if (downloading) {
    actionHtml = `<button class="btn btn--sm" type="button" data-download-cancel="${escapeAttr(item.id)}">取消下载</button>`;
  } else if (record) {
    actionHtml = `<button class="btn btn--sm${loaded ? '' : ' btn--primary'}" type="button" data-rec-load="${escapeAttr(item.id)}" ${busy ? 'disabled' : ''}>${loaded ? '重新加载' : '加载模型'}</button>`;
  } else {
    actionHtml = `<button class="btn btn--sm btn--primary" type="button" data-rec-download="${escapeAttr(item.id)}">后台下载</button>`;
  }

  return `<div class="rec-item${downloading ? ' is-loading' : ''}" data-rec-id="${escapeAttr(item.id)}">
    <div class="rec-icon">${escapeHtml(item.icon)}</div>
    <div class="rec-info">
      <span class="rec-name" title="${escapeAttr(item.name)}">${escapeHtml(item.name)}</span>
      <div class="rec-meta">
        <span class="rec-badge hot">${escapeHtml(item.badge)}</span>
        <span class="rec-badge">${escapeHtml(item.quant)}</span>
        <span class="rec-badge">${escapeHtml(item.fit)}</span>
        <span class="rec-badge">${escapeHtml(item.sizeLabel)}</span>
      </div>
      <span class="rec-desc">${escapeHtml(item.desc)}</span>
      ${downloading ? `<div class="rec-progress"><i data-download-progress="${escapeAttr(item.id)}" style="width:${pct}%"></i></div>` : ''}
    </div>
    <div class="rec-actions">
      ${actionHtml}
      ${statusText ? `<span class="rec-status" data-rec-status="${escapeAttr(item.id)}"${dlErr && !downloading ? ` title="${escapeAttr(dlErr)}"` : ''}>${escapeHtml(statusText)}</span>` : ''}
    </div>
  </div>`;
}

function onlineCardHtml(repo, busy) {
  const resolving = state.hfResolvingId === repo.repoId;
  const err = state.hfResolveError[repo.repoId] || '';
  const record = findDownloadedByRepo(repo.repoId);
  const dl = findActiveDownloadByRepo(repo.repoId);
  const downloading = !!(dl && dl.status === 'downloading');
  const loaded = !!(record && state.loaded && state.loaded.recommendId === record.id);
  const disabled = busy || !!state.hfResolvingId || downloading;
  const owner = repo.repoId.includes('/') ? repo.repoId.split('/')[0] : 'Hugging Face';
  const pct = downloading ? Math.max(0, Math.min(100, Number(dl.pct) || 0)) : 0;

  let actionHtml;
  let statusText = '';
  if (downloading) {
    actionHtml = `<button class="btn btn--sm" type="button" data-download-cancel="${escapeAttr(dl.id)}">取消下载</button>`;
    statusText = downloadStatusText(dl);
  } else if (record) {
    actionHtml = `<button class="btn btn--sm${loaded ? '' : ' btn--primary'}" type="button" data-hf-load="${escapeAttr(repo.repoId)}" ${busy ? 'disabled' : ''}>${loaded ? '重新加载' : '加载已下载'}</button>`;
    statusText = loaded ? '已加载' : '已下载，点击加载';
  } else {
    actionHtml = `<button class="btn btn--sm btn--primary" type="button" data-hf-load="${escapeAttr(repo.repoId)}" ${disabled ? 'disabled' : ''}>${resolving ? '解析中…' : '解析并后台下载'}</button>`;
    if (resolving) statusText = '正在解析仓库文件…';
  }

  return `<div class="rec-item${(resolving || downloading) ? ' is-loading' : ''}" data-hf-repo="${escapeAttr(repo.repoId)}">
    <div class="rec-icon">HF</div>
    <div class="rec-info">
      <span class="rec-name" title="${escapeAttr(repo.repoId)}">${escapeHtml(repo.name)}</span>
      <div class="rec-meta">
        <span class="rec-badge hot">${escapeHtml(owner)}</span>
        ${repo.uncensored ? '<span class="rec-badge">无审查</span>' : ''}
        <span class="rec-badge">${fmtHfCount(repo.downloads)} 下载</span>
        ${repo.likes ? `<span class="rec-badge">${fmtHfCount(repo.likes)} 喜欢</span>` : ''}
      </div>
      <span class="rec-desc">${escapeHtml(repo.hint)}</span>
      ${err ? `<span class="rec-error">${escapeHtml(err)}</span>` : ''}
      ${downloading ? `<div class="rec-progress"><i data-download-progress="${escapeAttr(dl.id)}" style="width:${pct}%"></i></div>` : ''}
    </div>
    <div class="rec-actions">
      ${actionHtml}
      ${statusText ? `<span class="rec-status" data-rec-status="${escapeAttr(downloading ? dl.id : (record ? record.id : repo.repoId))}">${escapeHtml(statusText)}</span>` : ''}
    </div>
  </div>`;
}

function renderRecommended() {
  if (!els.recommendList) return;
  syncRecTabsUI();
  const busy = state.loading || state.generating || !!state.hfResolvingId;
  const setLabel = (text) => { if (els.recCountLabel) els.recCountLabel.textContent = text; };

  if (state.recCategory === 'hf') {
    if (state.recOnlineLoading) {
      setLabel('联网搜索 · 搜索中…');
      els.recommendList.innerHTML = `<div class="rec-empty">正在 Hugging Face 搜索「${escapeHtml(state.recQuery || '热门无审查模型')}」…</div>`;
      return;
    }
    if (state.recOnlineError) {
      setLabel('联网搜索');
      els.recommendList.innerHTML = `<div class="rec-empty">${escapeHtml(state.recOnlineError)}<br><button class="btn btn--sm" type="button" data-rec-retry>重新搜索</button></div>`;
      return;
    }
    if (!state.recOnlineResults.length) {
      setLabel('联网搜索');
      els.recommendList.innerHTML = `<div class="rec-empty">输入模型名称、系列或关键词，点击「搜索」在 Hugging Face 上查找更多 GGUF 模型；留空搜索会显示热门无审查模型。</div>`;
      return;
    }
    setLabel(`联网搜索 · ${state.recOnlineResults.length} 个`);
    els.recommendList.innerHTML = state.recOnlineResults.map(repo => onlineCardHtml(repo, busy)).join('');
    return;
  }

  const q = String(state.recQuery || '').trim();
  const list = filteredRecommendedModels();
  if (!list.length) {
    setLabel('0 个');
    els.recommendList.innerHTML = `<div class="rec-empty">当前类型下没有匹配「${escapeHtml(q)}」的常用模型。${q ? `<br><button class="btn btn--sm btn--primary" type="button" data-rec-search-hf="${escapeAttr(q)}">在 Hugging Face 联网搜索</button>` : ''}</div>`;
    return;
  }
  setLabel(q ? `匹配 ${list.length} 个` : `共 ${list.length} 个`);
  els.recommendList.innerHTML = list.map(item => recommendedCardHtml(item, busy)).join('');
}

let commonModelsTimer = null;

function showCommonModels() {
  const sec = document.getElementById('recommendSection');
  if (!sec) return;
  try { sec.scrollIntoView({ behavior: 'smooth', block: 'start' }); } catch (e) { sec.scrollIntoView(); }
  sec.classList.remove('is-attention');
  void sec.offsetWidth;
  sec.classList.add('is-attention');
  clearTimeout(commonModelsTimer);
  commonModelsTimer = setTimeout(() => sec.classList.remove('is-attention'), 2400);
  updateScanNote('已定位到常用模型列表：可切换类型、搜索模型，点击右侧「下载并加载」即可在本机运行。');
}

function openApiConnectionFromModel() {
  if (state.loading || state.generating) {
    showToast('模型加载或生成中，请稍候再切换连接方式', 2800);
    return;
  }
  closeModal('model');
  openSettings('connection');
  updateModeUI('api');
  showToast('已打开自定义 API：填写 API 地址、密钥和模型名称后点击保存', 3600);
  requestAnimationFrame(() => {
    try {
      els.setApiBase.scrollIntoView({ behavior: 'smooth', block: 'center' });
      els.setApiBase.focus({ preventScroll: true });
    } catch (e) {
      try { els.setApiBase.focus(); } catch (err) {}
    }
  });
}

let recOnlineAbort = null;

function hfApiHosts() {
  const primary = 'https://huggingface.co';
  const mirror = 'https://hf-mirror.com';
  return state.hfApiHost === mirror ? [mirror, primary] : [primary, mirror];
}

async function fetchHfJson(path, timeoutMs = 16000, outerSignal = null) {
  let lastErr = null;
  for (const host of hfApiHosts()) {
    const ctrl = new AbortController();
    const onOuterAbort = () => { try { ctrl.abort(); } catch (e) {} };
    if (outerSignal) {
      if (outerSignal.aborted) ctrl.abort();
      else outerSignal.addEventListener('abort', onOuterAbort, { once: true });
    }
    const timer = setTimeout(() => { try { ctrl.abort(); } catch (e) {} }, timeoutMs);
    try {
      const res = await fetch(host + path, {
        signal: ctrl.signal,
        headers: { Accept: 'application/json' },
      });
      if (!res.ok) {
        if (res.status === 401 || res.status === 403) throw new Error('该仓库需要登录或没有访问权限');
        lastErr = new Error(`服务器返回 ${res.status}`);
        continue;
      }
      const data = await res.json();
      state.hfApiHost = host;
      return { data, host };
    } catch (e) {
      if (outerSignal && outerSignal.aborted) throw e;
      lastErr = e && e.name === 'AbortError' ? new Error('请求超时') : (e || new Error('网络错误'));
    } finally {
      clearTimeout(timer);
      if (outerSignal) outerSignal.removeEventListener('abort', onOuterAbort);
    }
  }
  throw lastErr || new Error('网络错误');
}

async function runOnlineRecSearch(force = false) {
  const raw = String(state.recQuery || '').trim();
  if (state.recOnlineLoading) {
    if (!force) return;
    if (recOnlineAbort) { try { recOnlineAbort.abort(); } catch (e) {} }
  }
  if (!force && state.recOnlineQuery === raw && state.recOnlineResults.length) {
    renderRecommended();
    return;
  }
  const query = normalizeRecQuery(raw) || 'uncensored';
  const seq = ++state.recOnlineSeq;
  state.recCategory = 'hf';
  state.recOnlineLoading = true;
  state.recOnlineError = '';
  state.recOnlineQuery = raw;
  state.recOnlineResults = [];
  state.hfResolveError = {};
  renderRecommended();
  const ctrl = new AbortController();
  recOnlineAbort = ctrl;
  try {
    const params = new URLSearchParams({
      search: query,
      filter: 'gguf',
      sort: 'downloads',
      direction: '-1',
      limit: '24',
    });
    const { data } = await fetchHfJson(`/api/models?${params.toString()}`, 16000, ctrl.signal);
    if (seq !== state.recOnlineSeq) return;
    const list = Array.isArray(data) ? data : [];
    state.recOnlineResults = list
      .filter(m => m && m.id && !m.private && !m.gated)
      .map(m => {
        const tags = Array.isArray(m.tags) ? m.tags.map(String) : [];
        const uncensored = /uncensored|abliterat|heretic|uncensor/i.test(`${m.id} ${tags.join(' ')}`);
        const repoName = m.id.split('/').slice(-1)[0].replace(/[-_]+/g, ' ').trim();
        return {
          repoId: m.id,
          name: repoName,
          downloads: Number(m.downloads) || 0,
          likes: Number(m.likes) || 0,
          tags,
          uncensored,
          hint: `仓库 ${m.id}；点击「解析并加载」自动挑选 Q4 量化权重，存在 mmproj 时自动搭配视觉编码器。`,
        };
      });
    if (!state.recOnlineResults.length) {
      state.recOnlineError = `没有找到与「${raw || '热门无审查'}」相关的 GGUF 模型，换个关键词再试。`;
    }
  } catch (e) {
    if (seq !== state.recOnlineSeq) return;
    if (e && e.name === 'AbortError') {
      state.recOnlineError = '联网搜索超时，请检查网络后重试。';
    } else {
      state.recOnlineError = `联网搜索失败：${e && e.message ? e.message : '网络错误'}（需要能访问 huggingface.co 或镜像 hf-mirror.com）`;
    }
  } finally {
    if (seq === state.recOnlineSeq) {
      recOnlineAbort = null;
      state.recOnlineLoading = false;
      renderRecommended();
    }
  }
}

function detectQuantLabel(name) {
  const m = String(name || '').match(/(IQ\d[_A-Z0-9]*|Q\d(?:_[A-Z0-9]+)*|BF16|F16|F32)/i);
  return m ? m[1].toUpperCase() : 'GGUF';
}

function hfFileUrl(repoId, path, host = 'https://huggingface.co') {
  const repo = String(repoId).split('/').map(encodeURIComponent).join('/');
  const file = String(path).split('/').map(encodeURIComponent).join('/');
  return `${host}/${repo}/resolve/main/${file}`;
}

async function resolveHfRepoItem(repoId) {
  const repoPath = String(repoId).split('/').map(encodeURIComponent).join('/');
  let tree;
  let host;
  try {
    const result = await fetchHfJson(`/api/models/${repoPath}/tree/main?recursive=true`, 18000);
    tree = result.data;
    host = result.host;
  } catch (e) {
    throw new Error(e && e.message ? e.message : '读取仓库文件列表失败，请检查网络后重试');
  }
  const files = (Array.isArray(tree) ? tree : []).filter(f => f && f.type === 'file' && /\.gguf$/i.test(f.path || '') && Number(f.size) > 0);
  if (!files.length) throw new Error('这个仓库没有可直接下载的 GGUF 文件（可能只有 safetensors）');
  const mmprojFiles = files.filter(f => /mmproj/i.test(f.path));
  const weightFiles = files.filter(f => !/mmproj/i.test(f.path));
  if (!weightFiles.length) throw new Error('仓库里只有视觉投影文件，没有主模型 GGUF');

  const shardRe = /^(.*)-(\d{5})-of-(\d{5})\.gguf$/i;
  const groups = new Map();
  for (const f of weightFiles) {
    const m = f.path.match(shardRe);
    if (m) {
      const key = m[1];
      let g = groups.get(key);
      if (!g) { g = { key, files: [], total: Number(m[3]) }; groups.set(key, g); }
      g.files.push(f);
      g.total = Number(m[3]);
    } else {
      groups.set(f.path, { key: f.path, files: [f], total: 1 });
    }
  }
  const allGroups = Array.from(groups.values());
  const completeGroups = allGroups.filter(g => g.files.length === g.total);
  const candidates = completeGroups.length ? completeGroups : allGroups;
  const quantPref = ['Q4_K_M', 'Q4_K_S', 'Q4_0', 'Q5_K_M', 'Q5_K_S', 'Q3_K_M', 'Q5_0', 'Q2_K', 'Q6_K', 'Q8_0', 'F16', 'BF16'];
  const score = (g) => {
    const lower = g.key.toLowerCase();
    let qi = quantPref.findIndex(q => lower.includes(q.toLowerCase()));
    if (qi < 0) qi = quantPref.length + 2;
    const incompletePenalty = g.files.length === g.total ? 0 : 100;
    return incompletePenalty + qi;
  };
  candidates.sort((a, b) => score(a) - score(b) || a.key.length - b.key.length);
  const chosen = candidates[0];
  chosen.files.sort((a, b) => String(a.path).localeCompare(String(b.path), undefined, { numeric: true }));
  const mainFile = chosen.files[0];
  const mainDir = mainFile.path.split('/').slice(0, -1).join('/');
  const quant = detectQuantLabel(chosen.key);

  mmprojFiles.sort((a, b) => {
    const da = a.path.split('/').slice(0, -1).join('/');
    const db = b.path.split('/').slice(0, -1).join('/');
    const dirScore = (d) => (d === mainDir ? 0 : 1);
    const quantScore = (p) => {
      const pq = detectQuantLabel(p.path).toLowerCase();
      if (pq === quant.toLowerCase()) return 0;
      if (/f16|bf16/i.test(p.path)) return 1;
      if (/q8/i.test(p.path)) return 2;
      return 3;
    };
    return dirScore(da) - dirScore(db) || quantScore(a) - quantScore(b) || Number(a.size) - Number(b.size);
  });
  const mmproj = mmprojFiles[0] || null;
  const weightSize = chosen.files.reduce((sum, f) => sum + (Number(f.size) || 0), 0);
  const sizeBytes = weightSize + (mmproj ? Number(mmproj.size) || 0 : 0);
  const repoName = String(repoId).split('/').slice(-1)[0].replace(/[-_]+/g, ' ').trim();
  const splitCount = chosen.files.length;
  const id = `hf-${String(repoId).replace(/[^a-zA-Z0-9]+/g, '-').toLowerCase()}-${splitCount > 1 ? `split${splitCount}-` : ''}${quant.toLowerCase()}`;
  const downloadFiles = chosen.files.map(f => ({
    role: 'model',
    name: baseFileName(f.path),
    url: hfFileUrl(repoId, f.path),
  }));
  if (mmproj) {
    downloadFiles.push({
      role: 'mmproj',
      name: baseFileName(mmproj.path),
      url: hfFileUrl(repoId, mmproj.path),
    });
  }
  return {
    id,
    name: `${repoName} · ${quant}${splitCount > 1 ? ` · ${splitCount} 分片` : ''}`,
    icon: 'HF',
    badge: mmproj ? '多模态' : 'GGUF',
    quant,
    fit: fmtSize(sizeBytes),
    sizeLabel: `${fmtSize(sizeBytes)}${mmproj ? ' 含视觉' : ''}`,
    sizeBytes,
    desc: `Hugging Face 仓库 ${repoId}；自动选择 ${quant}${splitCount > 1 ? `（${splitCount} 个分片）` : ''}${mmproj ? '，并搭配视觉投影 ' + String(mmproj.path).split('/').pop() : '，未找到 mmproj 视觉投影'}。`,
    repo: repoId,
    url: hfFileUrl(repoId, mainFile.path),
    mmprojUrl: mmproj ? hfFileUrl(repoId, mmproj.path) : undefined,
    downloadFiles,
    cats: ['hf'],
    source: 'hf',
    apiViaMirror: !!host && host.includes('hf-mirror.com'),
  };
}

async function loadOnlineHfRepo(repoId) {
  if (!repoId || state.hfResolvingId) return;
  const record = findDownloadedByRepo(repoId);
  if (record) {
    await loadDownloadedRecord(record);
    return;
  }
  const active = findActiveDownloadByRepo(repoId);
  if (active) {
    showToast('这个模型正在后台下载中，完成后点击「加载已下载」即可', 3000);
    return;
  }
  state.hfResolvingId = repoId;
  delete state.hfResolveError[repoId];
  renderRecommended();
  try {
    const item = await resolveHfRepoItem(repoId);
    state.hfResolvingId = '';
    renderRecommended();
    startBackgroundDownload(item);
  } catch (e) {
    state.hfResolvingId = '';
    state.hfResolveError[repoId] = e && e.message ? e.message : '解析仓库失败';
    renderRecommended();
    showToast(state.hfResolveError[repoId], 3800);
  }
}

function loadRecommendedModel(item) {
  if (!item) return;
  const record = state.downloaded[item.id];
  if (record) {
    loadDownloadedRecord(record);
    return;
  }
  startBackgroundDownload(item);
}

/* ---------- 最近模型（文件句柄） ---------- */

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
 * 连接状态 / 系统提示词
 * ============================================================ */

function normalizeApiBase(raw) {
  let base = String(raw || '').trim();
  if (!base) return '';
  base = base.replace(/\/+$/, '');
  base = base.replace(/\/chat\/completions$/i, '');
  base = base.replace(/\/models$/i, '');
  return base.replace(/\/+$/, '');
}

function hasConnection() {
  if (state.settings.connectionMode === 'api') {
    return !!(normalizeApiBase(state.settings.apiBase) && String(state.settings.apiModel || '').trim());
  }
  return !!(state.wllama && state.loaded);
}

function localSupportsImage() {
  if (!state.wllama || !state.loaded) return false;
  const info = state.loaded.info || {};
  if (info.has_image_input || state.loaded.multimodal) return true;
  try {
    if (typeof state.wllama.supportInputModality === 'function') return !!state.wllama.supportInputModality('image');
  } catch (e) {}
  return false;
}

function substituteVars(text, char, persona) {
  return String(text || '')
    .replace(/\{\{char\}\}/gi, char.name)
    .replace(/\{\{user\}\}/gi, persona.name)
    .replace(/<BOT>/g, char.name)
    .replace(/<USER>/g, persona.name);
}

function buildSystemPrompt(char, persona) {
  const basePrompt = (char.systemPrompt || '').trim()
    ? substituteVars(char.systemPrompt.trim(), char, persona)
    : substituteVars((state.settings.systemPrompt || DEFAULT_SYSTEM_PROMPT).trim(), char, persona);
  const sections = [basePrompt];
  if (char.description) sections.push(`【角色设定】\n${substituteVars(char.description, char, persona)}`);
  if (char.personality) sections.push(`【性格】\n${substituteVars(char.personality, char, persona)}`);
  if (char.scenario) sections.push(`【当前场景】\n${substituteVars(char.scenario, char, persona)}`);
  if (persona.desc) sections.push(`【用户人设：${persona.name}】\n${substituteVars(persona.desc, char, persona)}`);
  if (char.mesExample) sections.push(`【示例对话】\n${substituteVars(char.mesExample, char, persona)}`);
  sections.push(`【对话规则】\n始终以 ${char.name} 的身份与 ${persona.name} 对话，保持角色设定连贯，使用自然的口语化中文回复。`);
  return sections.join('\n\n');
}

/* ============================================================
 * 消息准备 / API & 本地生成
 * ============================================================ */

function contentToText(content) {
  if (typeof content === 'string') return content;
  if (Array.isArray(content)) {
    return content.map(part => {
      if (!part) return '';
      if (part.type === 'text') return part.text || '';
      if (part.type === 'image' || part.type === 'image_url') return '[图片]';
      return '';
    }).filter(Boolean).join('\n');
  }
  return String(content || '');
}

function effectiveLocalContextSize() {
  const info = (state.loaded && state.loaded.info) || {};
  const n = Number(info.n_ctx) || Number(state.settings.contextSize) || 2048;
  return Math.max(64, n);
}

function effectiveMaxTokens() {
  const raw = Number(state.settings.maxTokens);
  if (state.settings.connectionMode === 'api') {
    if (!Number.isFinite(raw) || raw <= 0) return 0; // 0 = 不传 max_tokens，由模型自行决定何时停止
    return Math.max(16, raw);
  }
  const ctx = effectiveLocalContextSize();
  const maxByCtx = Math.max(32, ctx - 128);
  if (!Number.isFinite(raw) || raw <= 0) return maxByCtx; // 本地：只受上下文窗口限制，不人为截停
  return Math.min(Math.max(16, raw), maxByCtx);
}

function estimateTextTokens(text) {
  const s = String(text || '');
  let cjk = 0;
  for (let i = 0; i < s.length; i++) {
    const c = s.charCodeAt(i);
    if ((c >= 0x3400 && c <= 0x9fff) || (c >= 0xf900 && c <= 0xfaff)) cjk++;
  }
  return Math.ceil(cjk * 0.95 + (s.length - cjk) * 0.3) + 2;
}

function estimateMessageTokens(m) {
  if (!m) return 0;
  if (Array.isArray(m.content)) {
    return m.content.reduce((n, part) => {
      if (!part) return n;
      if (part.type === 'text') return n + estimateTextTokens(part.text);
      if (part.type === 'image' || part.type === 'image_url') return n + 320;
      return n + 4;
    }, 4);
  }
  return estimateTextTokens(m.content) + 4;
}

function trimMessagesForContext(messages) {
  if (!messages || messages.length < 2) return messages;
  const isApi = state.settings.connectionMode === 'api';
  const ctx = isApi ? 32000 : effectiveLocalContextSize();
  const rawMax = Number(state.settings.maxTokens);
  const reserve = isApi
    ? (rawMax > 0 ? Math.min(rawMax, 2048) : 512)
    : Math.min(effectiveMaxTokens(), Math.max(128, Math.floor(ctx * 0.35)));
  const budget = Math.max(32, ctx - reserve - 12);
  const cost = (m) => estimateMessageTokens(m);
  const totalOf = (sys, rest) => cost(sys) + rest.reduce((n, m) => n + cost(m), 0);
  let sys = messages[0];
  if (!sys || sys.role !== 'system') return messages;
  let rest = messages.slice(1);
  if (totalOf(sys, rest) <= budget) return messages;
  const minHistory = rest.length ? Math.min(24, budget * 0.3) : 0;
  if (cost(sys) > budget - minHistory && typeof sys.content === 'string') {
    const allowed = Math.max(12, Math.floor(budget - minHistory));
    const maxChars = Math.max(24, Math.floor(allowed * 1.1));
    if (sys.content.length > maxChars) {
      sys = { ...sys, content: sys.content.slice(0, maxChars) + '…' };
    }
  }
  while (rest.length > 1 && totalOf(sys, rest) > budget) rest.shift();
  return [sys, ...rest];
}

function compressHistoryMessages(messages) {
  if (!messages || messages.length < 2) return messages;
  const isApi = state.settings.connectionMode === 'api';
  const ctx = isApi ? 32000 : effectiveLocalContextSize();
  const compressBudget = Math.max(320, Math.floor(ctx * (isApi ? 0.35 : 0.5)));
  const cost = (m) => estimateMessageTokens(m);
  let sys = messages[0];
  if (!sys || sys.role !== 'system') return trimMessagesForContext(messages);
  let rest = messages.slice(1);
  const total = rest.reduce((n, m) => n + cost(m), 0);
  if (total <= compressBudget) return trimMessagesForContext(messages);
  const keep = [];
  let used = 0;
  const keepBudget = Math.max(160, Math.floor(compressBudget * 0.55));
  for (let i = rest.length - 1; i >= 0; i--) {
    const c = cost(rest[i]);
    if (keep.length >= 4 && used + c > keepBudget) break;
    keep.unshift(rest[i]);
    used += c;
  }
  const old = rest.slice(0, rest.length - keep.length);
  if (!old.length) return trimMessagesForContext(messages);
  let summary = '【上下文压缩 · 早期对话摘要】\n';
  for (const m of old) {
    const who = m.role === 'user' ? '用户' : '角色';
    let txt = contentToText(m.content).replace(/\s+/g, ' ').trim();
    if (m.image && typeof m.content === 'string') txt = `${txt} [图片]`.trim();
    if (m.content && Array.isArray(m.content) && m.content.some(p => p && (p.type === 'image' || p.type === 'image_url'))) txt = `${txt} [图片]`.trim();
    if (!txt) continue;
    summary += `${who}：${txt.length > 220 ? txt.slice(0, 220) + '…' : txt}\n`;
  }
  summary += '（以上是较早对话的压缩摘要，请延续上下文和角色设定继续对话）';
  const maxChars = Math.max(220, Math.floor(compressBudget * 0.35 * 1.15));
  if (summary.length > maxChars) summary = summary.slice(0, maxChars) + '…';
  return trimMessagesForContext([sys, { role: 'system', content: summary }, ...keep]);
}

async function prepareModelMessages() {
  const char = activeCharacter();
  const persona = activePersona();
  const out = [{ role: 'system', content: buildSystemPrompt(char, persona) }];
  let lastUserIndex = -1;
  state.messages.forEach((m, i) => { if (m.role === 'user') lastUserIndex = i; });

  for (let i = 0; i < state.messages.length; i++) {
    const m = state.messages[i];
    if (m.role === 'assistant') {
      if (!m.content || !m.content.trim()) continue;
      out.push({ role: 'assistant', content: m.content });
      continue;
    }
    if (m.role !== 'user') continue;
    let text = (m.content || '').trim() || (m.image ? DEFAULT_IMAGE_PROMPT : '');
    if (m.fileName) {
      const fileHeader = `[用户上传文件：${m.fileName}，${fmtSize(m.fileSize || 0)}${m.fileType ? '，' + m.fileType : ''}]`;
      if (m.fileText) {
        text = `${fileHeader}\n\`\`\`\n${m.fileText}\n\`\`\`\n\n${(m.content || '').trim()}`.trim();
      } else {
        text = `${fileHeader}\n（该文件不是纯文本，当前仅附上文件信息；请结合文件名和用户说明回应）\n\n${(m.content || '').trim()}`.trim();
      }
    }
    if (!text && !m.image) continue;
    const attachHere = !!m.image && i === lastUserIndex;
    if (!attachHere) {
      out.push({ role: 'user', content: m.image && !text ? DEFAULT_IMAGE_PROMPT : (text + (m.image ? '\n[附带图片]' : '')) });
      continue;
    }
    if (state.settings.connectionMode === 'api') {
      out.push({
        role: 'user',
        content: [
          { type: 'text', text },
          { type: 'image_url', image_url: { url: m.image } },
        ],
      });
    } else {
      const buffer = dataUrlToArrayBuffer(m.image);
      out.push({
        role: 'user',
        content: [
          { type: 'text', text },
          { type: 'image', data: buffer },
        ],
      });
    }
  }
  return state.settings.contextCompress !== false ? compressHistoryMessages(out) : trimMessagesForContext(out);
}

function fallbackPromptFromMessages(messages) {
  let out = '';
  for (const m of messages) {
    const text = contentToText(m.content);
    if (m.role === 'system') out += `System: ${text}\n\n`;
    else if (m.role === 'user') out += `User: ${text}\n`;
    else if (m.role === 'assistant') out += `Assistant: ${text}\n`;
  }
  out += 'Assistant: ';
  return out;
}

function buildLocalSampling(overrides = {}) {
  const s = state.settings;
  const sampling = {
    temperature: Number(s.temperature),
    top_p: Number(s.topP),
    top_k: Number(s.topK),
    min_p: Number(s.minP),
    typ_p: Number(s.typicalP),
    penalty_repeat: Number(s.repeatPenalty),
    penalty_freq: Number(s.freqPenalty),
    penalty_present: Number(s.presencePenalty),
    penalty_last_n: Number(s.penaltyLastN),
    max_tokens: Number(s.maxTokens) > 0 ? Number(s.maxTokens) : 2048,
    stream: true,
  };
  if (Number(s.seed) >= 0) sampling.seed = Math.round(Number(s.seed));
  return { ...sampling, ...overrides };
}

async function runLocalCompletion({ messages, maxTokens, temperature, signal, onDelta }) {
  if (!state.wllama || !state.loaded) throw new Error('尚未加载本地模型');
  let content = '';
  let lastMeta = null;
  const sampling = buildLocalSampling({
    max_tokens: Math.max(1, Number(maxTokens) || Number(state.settings.maxTokens) || 512),
    ...(Number.isFinite(Number(temperature)) ? { temperature: Number(temperature) } : {}),
  });
  sampling.stream = true;
  sampling.abortSignal = signal;
  sampling.onData = (chunk) => {
    if (!chunk) return;
    const choice = chunk.choices && chunk.choices[0];
    let delta = '';
    if (choice) {
      if (choice.delta) {
        if (typeof choice.delta.content === 'string') delta = choice.delta.content;
        else if (Array.isArray(choice.delta.content)) delta = choice.delta.content.map(p => p && (p.text || '')).join('');
      } else if (typeof choice.text === 'string') {
        delta = choice.text;
      }
    }
    if (delta) {
      content += delta;
      if (onDelta) onDelta(delta);
    }
    if (chunk.timings) lastMeta = { timings: chunk.timings };
    if (chunk.usage && Number(chunk.usage.completion_tokens)) {
      lastMeta = { ...(lastMeta || {}), completionTokens: chunk.usage.completion_tokens };
    }
  };

  const supportsChat = !state.loaded.info || state.loaded.info.has_chat !== false;
  const callText = () => state.wllama.createCompletion({
    prompt: fallbackPromptFromMessages(messages),
    ...sampling,
  });

  if (supportsChat) {
    try {
      await state.wllama.createChatCompletion({ messages, ...sampling });
    } catch (chatErr) {
      const em = String(chatErr && chatErr.message || chatErr).toLowerCase();
      if (/template|chat format|chat template|no chat/i.test(em) && content === '') {
        await callText();
      } else {
        throw chatErr;
      }
    }
  } else {
    await callText();
  }
  return { content, meta: lastMeta || {} };
}

function apiFormatMessages(messages) {
  return messages.map(m => {
    if (Array.isArray(m.content)) {
      return {
        role: m.role,
        content: m.content.map(part => {
          if (part.type === 'text') return { type: 'text', text: part.text };
          if (part.type === 'image_url') return { type: 'image_url', image_url: part.image_url };
          if (part.type === 'image') return { type: 'text', text: '[图片]' };
          return { type: 'text', text: String(part.text || '') };
        }),
      };
    }
    return { role: m.role, content: String(m.content ?? '') };
  });
}

function friendlyApiError(status, detail) {
  const d = String(detail || '').slice(0, 400);
  if (status === 401) return `API 密钥无效或未授权（401）${d ? `：${d}` : ''}`;
  if (status === 403) return `API 拒绝访问（403）${d ? `：${d}` : ''}`;
  if (status === 404) return `接口地址或模型不存在（404）${d ? `：${d}` : ''}`;
  if (status === 429) return `请求过于频繁或额度不足（429）${d ? `：${d}` : ''}`;
  return `API 请求失败（${status}）${d ? `：${d}` : ''}`;
}

async function readApiErrorText(res) {
  try {
    const text = await res.text();
    if (!text) return '';
    try {
      const data = JSON.parse(text);
      return (data && data.error && (data.error.message || data.error)) || data.message || text;
    } catch (e) {
      return text;
    }
  } catch (e) { return ''; }
}

async function runApiCompletion({ messages, maxTokens, temperature, signal, onDelta, stream }) {
  const s = state.settings;
  const base = normalizeApiBase(s.apiBase);
  if (!base) throw new Error('请先在设置里填写 API 地址');
  if (!String(s.apiModel || '').trim()) throw new Error('请先在设置里填写模型名称');
  const useStream = stream !== undefined ? !!stream : s.apiStream !== 'false';
  const body = {
    model: s.apiModel.trim(),
    messages: apiFormatMessages(messages),
    stream: useStream,
    temperature: Number.isFinite(Number(temperature)) ? Number(temperature) : Number(s.temperature),
    top_p: Number(s.topP),
  };
  const apiMax = Number.isFinite(Number(maxTokens)) ? Number(maxTokens) : Number(s.maxTokens);
  if (apiMax > 0) body.max_tokens = apiMax; // 无上限时完全不传 max_tokens，由模型自行判断停止点
  if (Number(s.freqPenalty)) body.frequency_penalty = Number(s.freqPenalty);
  if (Number(s.presencePenalty)) body.presence_penalty = Number(s.presencePenalty);
  if (Number(s.seed) >= 0) body.seed = Math.round(Number(s.seed));
  const stops = String(s.stop || '').split('|').map(x => x.trim()).filter(Boolean);
  if (stops.length) body.stop = stops;

  const headers = { 'Content-Type': 'application/json' };
  if (String(s.apiKey || '').trim()) headers.Authorization = `Bearer ${s.apiKey.trim()}`;

  let res;
  try {
    res = await fetch(`${base}/chat/completions`, {
      method: 'POST',
      headers,
      body: JSON.stringify(body),
      signal,
    });
  } catch (err) {
    if (err && err.name === 'AbortError') throw err;
    throw new Error('请求失败：可能是 API 地址不允许跨域（CORS），或网络不可达。');
  }
  if (!res.ok) {
    const detail = await readApiErrorText(res);
    const err = new Error(friendlyApiError(res.status, detail));
    err.status = res.status;
    throw err;
  }

  let content = '';
  let meta = {};

  if (!useStream || !res.body) {
    const data = await res.json();
    const choice = data.choices && data.choices[0];
    const txt = (choice && choice.message && contentToText(choice.message.content))
      || (choice && typeof choice.text === 'string' ? choice.text : '');
    if (txt) {
      content += txt;
      if (onDelta) onDelta(txt);
    }
    if (data.usage && Number(data.usage.completion_tokens)) meta.completionTokens = data.usage.completion_tokens;
    return { content, meta };
  }

  const reader = res.body.getReader();
  const decoder = new TextDecoder();
  let buffer = '';
  const handleLine = (line) => {
    const trimmed = line.trim();
    if (!trimmed || trimmed.startsWith(':') || !trimmed.startsWith('data:')) return;
    const payload = trimmed.slice(5).trim();
    if (!payload || payload === '[DONE]') return;
    let data;
    try { data = JSON.parse(payload); } catch (e) { return; }
    const choice = data.choices && data.choices[0];
    let delta = '';
    if (choice) {
      if (choice.delta) {
        if (typeof choice.delta.content === 'string') delta = choice.delta.content;
        else if (Array.isArray(choice.delta.content)) delta = choice.delta.content.map(p => p && (p.text || '')).join('');
      } else if (choice.message && typeof choice.message.content === 'string') {
        delta = choice.message.content;
      } else if (typeof choice.text === 'string') {
        delta = choice.text;
      }
    }
    if (delta) {
      content += delta;
      if (onDelta) onDelta(delta);
    }
    if (data.usage && Number(data.usage.completion_tokens)) meta.completionTokens = data.usage.completion_tokens;
  };

  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });
      let idx;
      while ((idx = buffer.indexOf('\n')) >= 0) {
        const line = buffer.slice(0, idx);
        buffer = buffer.slice(idx + 1);
        handleLine(line);
      }
    }
    buffer += decoder.decode();
    if (buffer.trim()) handleLine(buffer);
  } finally {
    try { reader.releaseLock(); } catch (e) {}
  }
  return { content, meta };
}

async function runCompletion(opts) {
  if (state.settings.connectionMode === 'api') {
    return runApiCompletion(opts);
  }
  return runLocalCompletion(opts);
}

function updateGenerateStats(msg, timings, elapsedMs) {
  if (timings && Number.isFinite(timings.predicted_per_second) && timings.predicted_per_second > 0) {
    msg.stats = `${timings.predicted_per_second.toFixed(1)} tok/s`;
  } else if (timings && Number.isFinite(timings.predicted_n) && elapsedMs > 0) {
    msg.stats = `${(timings.predicted_n / (elapsedMs / 1000)).toFixed(1)} tok/s`;
  }
}

/* ============================================================
 * 发送消息 / 停止生成
 * ============================================================ */

async function sendMessage() {
  if (state.generating || state.loading) return;
  if (!hasConnection()) {
    if (state.settings.connectionMode === 'api') {
      showToast('请先填写 API 地址、密钥与模型名称');
      openSettings('connection');
    } else {
      showToast('先选择并加载一个本地 GGUF 模型');
      openModelModal();
    }
    return;
  }
  const text = els.input.value.trim();
  const pending = state.pendingImage;
  const pendingFile = state.pendingFile;
  if (!text && !pending && !pendingFile) return;
  if (pending && state.settings.connectionMode === 'local' && !localSupportsImage()) {
    showToast('当前本地模型不支持图片输入：请加载带 mmproj 的多模态模型（推荐下载 Qwen3.5 2B/4B）', 4200);
    return;
  }

  const userMsg = {
    role: 'user',
    content: text,
    ts: Date.now(),
  };
  if (pending) {
    userMsg.image = pending.dataUrl;
    userMsg.imageName = pending.name;
  }
  if (pendingFile) {
    userMsg.fileName = pendingFile.name;
    userMsg.fileType = pendingFile.type || '';
    userMsg.fileSize = pendingFile.size || 0;
    userMsg.fileText = pendingFile.isText ? pendingFile.text : '';
  }
  const assistantMsg = { role: 'assistant', content: '', ts: Date.now(), stats: '' };
  state.messages.push(userMsg, assistantMsg);
  const activeSess = state.sessions.find(s => s.id === state.activeSessionId);
  if (activeSess && (!String(activeSess.title || '').trim() || activeSess.title === '新对话')) {
    const titleSrc = (pendingFile ? pendingFile.name : text).replace(/\s+/g, ' ').trim();
    if (titleSrc) activeSess.title = titleSrc.slice(0, 24);
  }
  saveMessages();
  els.input.value = '';
  clearPendingImage();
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

  try {
    const messages = await prepareModelMessages();
    const result = await runCompletion({
      messages,
      maxTokens: effectiveMaxTokens(),
      temperature: Number(state.settings.temperature),
      signal: state.abortController.signal,
      onDelta: (delta) => {
        if (!delta) return;
        assistantMsg.content += delta;
        scheduleStreamUpdate(index);
      },
    });
    const elapsed = performance.now() - startedAt;
    if (result && result.meta) {
      if (result.meta.timings) updateGenerateStats(assistantMsg, result.meta.timings, elapsed);
      else if (result.meta.completionTokens) assistantMsg.stats = `${result.meta.completionTokens} tokens`;
    }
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
 * 图片附件
 * ============================================================ */

function setPendingImage(img) {
  state.pendingImage = img;
  if (img) state.pendingFile = null;
  if (!img) {
    els.attachmentBar.hidden = true;
    els.attachmentThumb.hidden = false;
    els.attachmentThumb.removeAttribute('src');
    els.attachmentName.textContent = '';
    els.chatImageInput.value = '';
  } else {
    els.attachmentBar.hidden = false;
    els.attachmentThumb.hidden = false;
    els.attachmentThumb.src = img.dataUrl;
    els.attachmentName.textContent = `${img.name || '图片'} · ${fmtSize(img.size || 0)}`;
  }
  updateComposerState();
}

function setPendingFile(fileInfo) {
  state.pendingFile = fileInfo;
  state.pendingImage = null;
  if (!fileInfo) {
    els.attachmentBar.hidden = true;
    els.attachmentThumb.hidden = false;
    els.attachmentThumb.removeAttribute('src');
    els.attachmentName.textContent = '';
    els.chatImageInput.value = '';
  } else {
    els.attachmentBar.hidden = false;
    els.attachmentThumb.hidden = true;
    els.attachmentThumb.removeAttribute('src');
    els.attachmentName.textContent = `文件：${fileInfo.name || '未命名'} · ${fmtSize(fileInfo.size || 0)}${fileInfo.isText ? '' : ' · 非文本'}`;
  }
  updateComposerState();
}

function clearPendingImage() {
  state.pendingImage = null;
  state.pendingFile = null;
  els.attachmentBar.hidden = true;
  els.attachmentThumb.hidden = false;
  els.attachmentThumb.removeAttribute('src');
  els.attachmentName.textContent = '';
  els.chatImageInput.value = '';
  updateComposerState();
}

const TEXT_ATTACHMENT_EXT = /\.(txt|md|markdown|json|jsonl|csv|tsv|xml|html?|css|js|mjs|ts|tsx|jsx|py|java|kt|go|rs|c|cpp|h|hpp|cs|php|rb|swift|sh|bat|ps1|yaml|yml|toml|ini|cfg|conf|log|sql|srt|vtt|tex)$/i;

async function readTextAttachment(file) {
  const type = String(file.type || '');
  const name = String(file.name || '');
  const isText = /^text\//i.test(type) || /(json|xml|javascript|typescript|yaml|x-sh|sql|markdown)/i.test(type) || TEXT_ATTACHMENT_EXT.test(name);
  if (!isText) return { isText: false, text: '' };
  try {
    const limit = 200000;
    const slice = file.size > limit ? file.slice(0, limit) : file;
    let text = await slice.text();
    if (file.size > limit) text += '\n…（文件较大，仅读取前 200000 字节）';
    return { isText: true, text };
  } catch (e) {
    return { isText: false, text: '' };
  }
}

async function handleChatAttachmentFile(file) {
  if (!file) return;
  const isImage = /^image\//i.test(file.type || '') || /\.(png|jpe?g|webp|gif|bmp)$/i.test(file.name || '');
  if (isImage) {
    if (!hasConnection()) {
      showToast(state.settings.connectionMode === 'api' ? '请先填写 API 连接' : '请先连接本地模型');
      return;
    }
    if (state.settings.connectionMode === 'local' && !localSupportsImage()) {
      showToast('当前本地模型不支持图片输入，请先在设置里切换支持视觉的 API 或加载含 mmproj 的模型；也可以直接发送普通文件', 4200);
      return;
    }
    try {
      const dataUrl = await compressImageFile(file, 1024, 0.86, false);
      setPendingImage({ dataUrl, name: file.name || '图片', size: file.size });
      showToast('已添加图片，可输入文字后发送');
    } catch (e) {
      showToast('读取图片失败：' + (e && e.message ? e.message : '未知错误'));
    }
    return;
  }
  if (!hasConnection()) {
    showToast(state.settings.connectionMode === 'api' ? '请先填写 API 连接' : '请先加载本地模型');
    return;
  }
  const info = await readTextAttachment(file);
  setPendingFile({ name: file.name || '文件', type: file.type || '', size: file.size || 0, text: info.text || '', isText: !!info.isText });
  showToast(info.isText ? '已添加文件，文件内容会一并发送给 AI' : '已添加文件，将以文件信息形式发送给 AI');
}

/* ============================================================
 * Composer / 弹窗基础
 * ============================================================ */

function autoGrowInput() {
  const ta = els.input;
  ta.style.height = 'auto';
  ta.style.height = Math.min(ta.scrollHeight, 150) + 'px';
}

function updateComposerState() {
  const connected = hasConnection();
  const busy = state.generating || state.loading;
  const canType = connected && !busy;
  els.input.disabled = !canType;
  els.sendBtn.hidden = state.generating;
  els.stopBtn.hidden = !state.generating;
  els.sendBtn.disabled = !canType || (!els.input.value.trim() && !state.pendingImage && !state.pendingFile);
  els.attachBtn.disabled = !canType;
  els.attachBtn.title = '上传任意类型文件发给 AI（文本文件会读取内容，图片按视觉输入，其他文件附上文件信息）';
  const apiMode = state.settings.connectionMode === 'api';

  if (state.loading) {
    els.input.placeholder = '模型加载中…';
  } else if (!connected) {
    els.input.placeholder = apiMode ? '请先在参数里填写 API 连接…' : '选择或下载本地模型后开始聊天…';
  } else if (state.generating) {
    els.input.placeholder = '正在生成回答…';
  } else {
    const char = activeCharacter();
    els.input.placeholder = `以 ${activePersona().name} 身份给 ${char.name} 发消息…`;
  }

  if (state.loading) {
    els.composerHint.textContent = '模型加载中…';
  } else if (state.generating) {
    els.composerHint.textContent = '正在生成，点击停止可中断';
  } else if (apiMode && state.settings.apiModel) {
    els.composerHint.textContent = `API · ${shortName(state.settings.apiModel, 18)}`;
  } else if (connected) {
    const ctx = state.loaded.info && state.loaded.info.n_ctx ? state.loaded.info.n_ctx : state.settings.contextSize;
    els.composerHint.textContent = `${shortName(state.loaded.name, 18)} · ctx ${ctx}${state.loaded.multimodal ? ' · 图片' : ''}`;
  } else {
    els.composerHint.textContent = 'Enter 发送 · Shift+Enter 换行';
  }
  updateHeaderUI();
  renderEmptyState();
}

function openModal(name) {
  if (name === 'model') {
    els.modelModal.hidden = false;
    renderRecommended();
    renderModelList();
    refreshRecent();
    updateModelCurrentUI();
  } else if (name === 'settings') {
    populateSettingsForm();
    els.settingsModal.hidden = false;
  } else if (name === 'characters') {
    els.charactersModal.hidden = false;
    renderCharacterList();
  } else if (name === 'charEditor') {
    els.charEditorModal.hidden = false;
  } else if (name === 'persona') {
    els.personaModal.hidden = false;
  } else if (name === 'sessions') {
    const m = $('sessionsModal');
    if (m) m.hidden = false;
  }
}

function closeModal(name) {
  if (name === 'model') els.modelModal.hidden = true;
  else if (name === 'settings') els.settingsModal.hidden = true;
  else if (name === 'characters') els.charactersModal.hidden = true;
  else if (name === 'charEditor') {
    if (state.auxBusy) abortAuxGeneration();
    els.charEditorModal.hidden = true;
  } else if (name === 'persona') els.personaModal.hidden = true;
  else if (name === 'sessions') { const m = $('sessionsModal'); if (m) m.hidden = true; }
}

function openModelModal() {
  openModal('model');
}

function updateModelCurrentUI() {
  if (state.loading) {
    els.modelCurrent.className = 'model-current loading';
    return;
  }
  if (state.loaded) {
    const info = state.loaded.info || {};
    els.modelCurrent.className = 'model-current loaded';
    els.modelCurrent.textContent = `已加载：${state.loaded.name} · ${fmtSize(state.loaded.size)} · ctx ${info.n_ctx || state.settings.contextSize}${state.loaded.multimodal ? ' · 支持图片' : ''}`;
  } else if (state.settings.connectionMode === 'api' && state.settings.apiModel) {
    els.modelCurrent.className = 'model-current';
    els.modelCurrent.textContent = `当前使用自定义 API：${state.settings.apiModel}（本地模型未加载）`;
  } else {
    els.modelCurrent.className = 'model-current';
    els.modelCurrent.textContent = '尚未加载模型';
  }
}

/* ============================================================
 * 设置表单
 * ============================================================ */

function switchSettingsTab(tab) {
  const allowed = ['connection', 'params', 'appearance', 'voice', 'backup'];
  const next = allowed.includes(tab) ? tab : 'connection';
  state.settingsTab = next;
  els.settingsTabs.querySelectorAll('.seg-tab').forEach(btn => {
    const active = btn.dataset.stab === next;
    btn.classList.toggle('is-active', active);
    btn.setAttribute('aria-selected', active ? 'true' : 'false');
  });
  els.settingsModal.querySelectorAll('.stab-panel[data-sp]').forEach(panel => {
    panel.hidden = panel.dataset.sp !== next;
  });
}

function updateLocalSummary() {
  if (els.localModelSummary) {
    els.localModelSummary.textContent = state.loading
      ? `加载中 · ${shortName(state.loadingName, 18)}`
      : state.loaded ? `${shortName(state.loaded.name, 22)} · ${fmtSize(state.loaded.size)}` : '尚未加载';
  }
  if (els.setLocalModelCurrent) {
    if (state.loading) {
      els.setLocalModelCurrent.className = 'model-current loading';
      els.setLocalModelCurrent.textContent = `正在加载 ${state.loadingName}…`;
    } else if (state.loaded) {
      const info = state.loaded.info || {};
      els.setLocalModelCurrent.className = 'model-current loaded';
      els.setLocalModelCurrent.textContent = `已加载：${state.loaded.name} · ${fmtSize(state.loaded.size)} · ctx ${info.n_ctx || state.settings.contextSize}${state.loaded.multimodal ? ' · 支持图片' : ''}`;
    } else {
      els.setLocalModelCurrent.className = 'model-current';
      els.setLocalModelCurrent.textContent = '尚未加载模型。打开模型库扫描、上传，或从推荐下载列表直接加载。';
    }
  }
}

function updateModeUI(mode) {
  state.formMode = mode === 'api' ? 'api' : 'local';
  els.modeLocalBtn.classList.toggle('is-active', state.formMode === 'local');
  els.modeApiBtn.classList.toggle('is-active', state.formMode === 'api');
  els.localConnPanel.hidden = state.formMode !== 'local';
  els.apiConnPanel.hidden = state.formMode !== 'api';
  els.alwaysModelLibraryBtn.hidden = state.formMode !== 'api';
}

function renderGlobalPreview() {
  const bg = state.formGlobal.background;
  if (bg) {
    els.globalBgState.textContent = '已设置';
    els.globalBgPreview.style.backgroundImage = `url("${bg.replace(/"/g, '\\"')}")`;
    els.globalBgPreview.innerHTML = '';
  } else {
    els.globalBgState.textContent = '未设置';
    els.globalBgPreview.style.backgroundImage = '';
    els.globalBgPreview.innerHTML = '<span>未设置全局背景</span>';
  }
}

function setRangeOutput(id, value, digits = 2) {
  const el = $(id);
  if (el) el.textContent = digits === 0 ? String(Math.round(Number(value))) : Number(value).toFixed(digits);
}

function populateSettingsForm() {
  const s = state.settings;
  els.setSystem.value = s.systemPrompt || '';
  els.setTemp.value = String(s.temperature);
  setRangeOutput('tempOut', s.temperature, 2);
  els.setTopP.value = String(s.topP);
  setRangeOutput('topPOut', s.topP, 2);
  els.setTopK.value = String(s.topK);
  setRangeOutput('topKOut', s.topK, 0);
  els.setMinP.value = String(s.minP);
  setRangeOutput('minPOut', s.minP, 2);
  els.setTypicalP.value = String(s.typicalP);
  setRangeOutput('typicalPOut', s.typicalP, 2);
  els.setRepeatPenalty.value = String(s.repeatPenalty);
  setRangeOutput('repeatPenaltyOut', s.repeatPenalty, 2);
  els.setFreqPenalty.value = String(s.freqPenalty);
  setRangeOutput('freqPenaltyOut', s.freqPenalty, 2);
  els.setPresencePenalty.value = String(s.presencePenalty);
  setRangeOutput('presencePenaltyOut', s.presencePenalty, 2);
  els.setPenaltyLastN.value = String(s.penaltyLastN);
  setRangeOutput('penaltyLastNOut', s.penaltyLastN, 0);
  els.setSeed.value = String(s.seed);
  els.setStop.value = s.stop || '';

  els.setCtx.value = String(s.contextSize);
  els.setMaxTokens.value = String(s.maxTokens);
  els.setThreads.value = String(s.threads);
  els.setGpu.value = String(s.gpuLayers);
  els.setNBatch.value = String(s.nBatch);
  els.setFlashAttn.value = String(s.flashAttn);
  els.setCacheK.value = s.cacheK;
  els.setCacheV.value = s.cacheV;

  els.setApiBase.value = s.apiBase || '';
  els.setApiKey.value = s.apiKey || '';
  els.setApiKey.type = 'password';
  els.toggleApiKeyBtn.textContent = '显示';
  els.setApiModel.value = s.apiModel || '';
  els.setApiStream.value = String(s.apiStream);

  els.apiTestResult.hidden = true;
  els.apiTestResult.className = 'api-result';
  els.apiTestResult.textContent = '';

  state.formGlobal = {
    background: state.global.background,
    dim: state.global.dim,
    blur: state.global.blur,
  };
  renderGlobalPreview();
  els.setDim.value = String(state.formGlobal.dim);
  els.dimOut.textContent = `${state.formGlobal.dim}%`;
  els.setBlur.value = String(state.formGlobal.blur);
  els.blurOut.textContent = `${state.formGlobal.blur}px`;

  const setCtxCompress = $('setContextCompress');
  if (setCtxCompress) setCtxCompress.checked = s.contextCompress !== false;

  const ttsModeEl = $('setTtsMode');
  if (ttsModeEl) ttsModeEl.value = s.ttsMode || 'off';
  const ttsRateEl = $('setTtsRate');
  if (ttsRateEl) { ttsRateEl.value = String(s.ttsRate || 1); setRangeOutput('ttsRateOut', s.ttsRate || 1, 1); }
  const ttsPitchEl = $('setTtsPitch');
  if (ttsPitchEl) { ttsPitchEl.value = String(s.ttsPitch || 1); setRangeOutput('ttsPitchOut', s.ttsPitch || 1, 1); }
  const ttsBaseEl = $('setTtsApiBase'); if (ttsBaseEl) ttsBaseEl.value = s.ttsApiBase || '';
  const ttsKeyEl = $('setTtsApiKey'); if (ttsKeyEl) ttsKeyEl.value = s.ttsApiKey || '';
  const ttsModelEl = $('setTtsApiModel'); if (ttsModelEl) ttsModelEl.value = s.ttsApiModel || 'tts-1';
  const ttsVoiceEl = $('setTtsApiVoice'); if (ttsVoiceEl) ttsVoiceEl.value = s.ttsApiVoice || 'alloy';
  loadOfflineVoices();
  const offlineVoiceEl = $('setTtsVoice');
  if (offlineVoiceEl && s.ttsVoice && Array.from(offlineVoiceEl.options).some(o => o.value === s.ttsVoice)) offlineVoiceEl.value = s.ttsVoice;
  updateTtsPanels();

  const bgmEnabledEl = $('setBgmEnabled'); if (bgmEnabledEl) bgmEnabledEl.checked = !!s.bgmEnabled;
  const bgmUrlEl = $('setBgmUrl'); if (bgmUrlEl) bgmUrlEl.value = s.bgmUseFile ? '' : (s.bgmUrl || '');
  const bgmVolEl = $('setBgmVolume');
  if (bgmVolEl) { bgmVolEl.value = String(s.bgmVolume ?? 35); const out = $('bgmVolumeOut'); if (out) out.textContent = `${s.bgmVolume ?? 35}%`; }
  updateBgmLabel();

  updateModeUI(s.connectionMode);
  updateLocalSummary();
  switchSettingsTab(state.settingsTab || 'connection');
}

function openSettings(tab = 'connection') {
  state.settingsTab = tab;
  populateSettingsForm();
  els.settingsModal.hidden = false;
  switchSettingsTab(tab);
}

function asyncClampNumber(v, min, max, fallback) {
  return clampNumber(v, min, max, fallback);
}

function saveSettingsForm() {
  const prevMode = state.settings.connectionMode;
  const s = {
    systemPrompt: els.setSystem.value.trim() || DEFAULT_SYSTEM_PROMPT,
    temperature: clampNumber(els.setTemp.value, 0, 2, 0.7),
    topP: clampNumber(els.setTopP.value, 0.05, 1, 0.9),
    topK: Math.round(clampNumber(els.setTopK.value, 0, 200, 40)),
    minP: clampNumber(els.setMinP.value, 0, 0.5, 0.05),
    typicalP: clampNumber(els.setTypicalP.value, 0.1, 1, 1),
    repeatPenalty: clampNumber(els.setRepeatPenalty.value, 0.8, 2, 1.1),
    freqPenalty: clampNumber(els.setFreqPenalty.value, 0, 2, 0),
    presencePenalty: clampNumber(els.setPresencePenalty.value, 0, 2, 0),
    penaltyLastN: Math.round(clampNumber(els.setPenaltyLastN.value, 0, 512, 64)),
    maxTokens: (() => {
      const v = Number(els.setMaxTokens.value);
      return v === 0 ? 0 : (v || 0);
    })(),
    contextSize: Number(els.setCtx.value) || 2048,
    contextCompress: $('setContextCompress') ? $('setContextCompress').checked : true,
    ttsMode: ($('setTtsMode') && $('setTtsMode').value) || 'off',
    ttsVoice: ($('setTtsVoice') && $('setTtsVoice').value) || '',
    ttsRate: clampNumber($('setTtsRate') && $('setTtsRate').value, 0.5, 2, 1),
    ttsPitch: clampNumber($('setTtsPitch') && $('setTtsPitch').value, 0.5, 2, 1),
    ttsApiBase: ($('setTtsApiBase') && $('setTtsApiBase').value.trim()) || '',
    ttsApiKey: ($('setTtsApiKey') && $('setTtsApiKey').value.trim()) || '',
    ttsApiModel: ($('setTtsApiModel') && $('setTtsApiModel').value.trim()) || 'tts-1',
    ttsApiVoice: ($('setTtsApiVoice') && $('setTtsApiVoice').value.trim()) || 'alloy',
    bgmEnabled: $('setBgmEnabled') ? $('setBgmEnabled').checked : false,
    bgmUrl: ($('setBgmUrl') && $('setBgmUrl').value.trim()) || '',
    bgmUseFile: !!state.bgmFileBlob && !(($('setBgmUrl') && $('setBgmUrl').value.trim())),
    bgmVolume: Math.round(clampNumber($('setBgmVolume') && $('setBgmVolume').value, 0, 100, 35)),
    bgmName: state.bgmFileBlob ? (state.bgmBlobName || '') : (state.settings.bgmName || ''),
    threads: clampThreads(els.setThreads.value),
    gpuLayers: els.setGpu.value || 'auto',
    nBatch: Number(els.setNBatch.value) || 256,
    flashAttn: els.setFlashAttn.value === 'true' ? 'true' : 'false',
    cacheK: els.setCacheK.value || 'f16',
    cacheV: els.setCacheV.value || 'f16',
    connectionMode: state.formMode === 'api' ? 'api' : 'local',
    apiBase: normalizeApiBase(els.setApiBase.value) || DEFAULT_SETTINGS.apiBase,
    apiKey: els.setApiKey.value.trim(),
    apiModel: els.setApiModel.value.trim(),
    apiStream: els.setApiStream.value === 'false' ? 'false' : 'true',
    seed: (() => {
      const n = Math.round(Number(els.setSeed.value));
      return Number.isFinite(n) && n >= 0 ? n : -1;
    })(),
    stop: els.setStop.value.trim(),
  };
  state.settings = s;
  writeSettings();
  state.global = normalizeGlobal(state.formGlobal);
  tvPut('meta', { key: 'global', value: state.global });

  closeModal('settings');
  applyScene();
  applyBgm();
  renderAllChat();
  if (prevMode !== s.connectionMode) {
    showToast(s.connectionMode === 'api' ? '已切换到自定义 API 模式' : '已切换到本地 GGUF 模式');
  } else {
    showToast('设置已保存');
  }
  if (s.connectionMode === 'local' && state.loaded) {
    els.composerHint.textContent = `${shortName(state.loaded.name, 18)} · 本地参数下次加载模型时生效`;
  }
}

function resetSettingsForm() {
  state.settings = { ...DEFAULT_SETTINGS, threads: clampThreads(navigator.hardwareConcurrency || 4) };
  writeSettings();
  state.global = { ...DEFAULT_GLOBAL };
  tvPut('meta', { key: 'global', value: state.global });
  state.bgmFileBlob = null;
  state.bgmBlobName = '';
  state.bgmObjectUrl = '';
  tvDelete('meta', 'bgm');
  populateSettingsForm();
  applyScene();
  applyBgm();
  renderAllChat();
  showToast('已恢复默认设置、纯色背景与关闭背景音乐');
}

function clearChat() {
  if (state.generating) abortGeneration();
  const char = activeCharacter();
  state.messages = makeGreetingMessages(char);
  saveMessages();
  renderMessages();
  updateComposerState();
  closeModal('settings');
  showToast('当前对话已重置');
}

/* ============================================================
 * API 设置：拉取模型 / 测试连接
 * ============================================================ */

function apiHeadersForForm() {
  const headers = { 'Content-Type': 'application/json' };
  const key = els.setApiKey.value.trim();
  if (key) headers.Authorization = `Bearer ${key}`;
  return headers;
}

function showApiResult(text, cls = '') {
  els.apiTestResult.hidden = false;
  els.apiTestResult.className = `api-result ${cls}`.trim();
  els.apiTestResult.textContent = text;
}

async function fetchModelList() {
  const base = normalizeApiBase(els.setApiBase.value);
  if (!base) {
    showApiResult('请先填写 API 地址', 'err');
    return;
  }
  els.fetchModelsBtn.disabled = true;
  const oldText = els.fetchModelsBtn.textContent;
  els.fetchModelsBtn.textContent = '拉取中…';
  showApiResult('正在请求 /models …', 'waiting');
  try {
    let res;
    try {
      res = await fetch(`${base}/models`, { headers: apiHeadersForForm() });
    } catch (e) {
      throw new Error('请求失败：可能是 API 地址不允许跨域（CORS），或网络不可达。');
    }
    if (!res.ok) {
      const detail = await readApiErrorText(res);
      throw new Error(friendlyApiError(res.status, detail));
    }
    const data = await res.json();
    const arr = Array.isArray(data && data.data) ? data.data : (Array.isArray(data && data.models) ? data.models : []);
    const ids = arr.map(x => x && (x.id || x.name || x.model)).filter(Boolean).map(String);
    els.apiModelList.innerHTML = ids.map(id => `<option value="${escapeAttr(id)}"></option>`).join('');
    if (!ids.length) {
      showApiResult('接口已连通，但没有返回可用模型；可以手动填写模型名称。', 'ok');
      return;
    }
    const chips = ids.slice(0, 24);
    els.apiTestResult.hidden = false;
    els.apiTestResult.className = 'api-result ok';
    els.apiTestResult.innerHTML = `已获取 ${ids.length} 个模型，点击下方模型即可填入：<div class="api-model-chips">${chips.map(id => `<button class="api-model-chip" type="button" data-api-model="${escapeAttr(id)}">${escapeHtml(id)}</button>`).join('')}</div>`;
    if (!els.setApiModel.value.trim() && ids.length === 1) els.setApiModel.value = ids[0];
  } catch (e) {
    showApiResult(e && e.message ? e.message : '拉取模型失败', 'err');
  } finally {
    els.fetchModelsBtn.disabled = false;
    els.fetchModelsBtn.textContent = oldText;
  }
}

async function testApiConnection() {
  const base = normalizeApiBase(els.setApiBase.value);
  if (!base) {
    showApiResult('请先填写 API 地址', 'err');
    return;
  }
  const model = els.setApiModel.value.trim();
  els.testApiBtn.disabled = true;
  const oldText = els.testApiBtn.textContent;
  els.testApiBtn.textContent = '测试中…';
  showApiResult('正在测试 API 连接…', 'waiting');
  const started = performance.now();
  try {
    if (!model) {
      let res;
      try { res = await fetch(`${base}/models`, { headers: apiHeadersForForm() }); }
      catch (e) { throw new Error('请求失败：可能是 API 地址不允许跨域（CORS），或网络不可达。'); }
      if (!res.ok) {
        const detail = await readApiErrorText(res);
        throw new Error(friendlyApiError(res.status, detail));
      }
      const data = await res.json();
      const n = Array.isArray(data && data.data) ? data.data.length : 0;
      showApiResult(`连接成功（${Math.round(performance.now() - started)} ms）· /models 返回 ${n} 个模型。请填写模型名称后再测试对话。`, 'ok');
      return;
    }
    let res;
    try {
      res = await fetch(`${base}/chat/completions`, {
        method: 'POST',
        headers: apiHeadersForForm(),
        body: JSON.stringify({
          model,
          messages: [{ role: 'user', content: '请只回复：OK' }],
          max_tokens: 8,
          stream: false,
          temperature: 0,
        }),
      });
    } catch (e) {
      throw new Error('请求失败：可能是 API 地址不允许跨域（CORS），或网络不可达。');
    }
    if (!res.ok) {
      const detail = await readApiErrorText(res);
      throw new Error(friendlyApiError(res.status, detail));
    }
    const data = await res.json();
    const choice = data.choices && data.choices[0];
    const reply = contentToText(choice && choice.message && choice.message.content).trim();
    showApiResult(`连接成功（${Math.round(performance.now() - started)} ms）· 模型 ${model} 已响应${reply ? `：${shortName(reply, 40)}` : ''}`, 'ok');
  } catch (e) {
    showApiResult(e && e.message ? e.message : '连接测试失败', 'err');
  } finally {
    els.testApiBtn.disabled = false;
    els.testApiBtn.textContent = oldText;
  }
}

/* ============================================================
 * 角色库 / 角色编辑器
 * ============================================================ */

function renderCharacterList() {
  const q = (els.charSearch.value || '').trim().toLowerCase();
  const list = state.characters.filter(c => {
    if (!q) return true;
    const hay = [c.name, c.desc, c.description, ...(c.tags || [])].join(' ').toLowerCase();
    return hay.includes(q);
  });
  els.characterCount.textContent = `${state.characters.length} 个角色`;
  if (!list.length) {
    els.characterList.innerHTML = '';
    els.characterEmpty.hidden = false;
    els.characterEmpty.textContent = state.characters.length ? '没有匹配搜索条件的角色。' : '还没有角色卡。点击「新建角色卡」或「AI 辅助创建」。';
    return;
  }
  els.characterEmpty.hidden = true;
  els.characterList.innerHTML = list.map(c => {
    const active = c.id === state.activeCharacterId;
    const tags = (c.tags || []).slice(0, 5).map(t => `<span class="tag">${escapeHtml(t)}</span>`).join('');
    return `<div class="char-card${active ? ' is-active' : ''}" data-char-id="${escapeAttr(c.id)}">
      <div class="char-card-top">
        <div class="char-card-avatar">${avatarInner(c, c.id === 'default' ? 'logo' : 'text')}</div>
        <div class="char-card-info">
          <span class="char-card-name">${escapeHtml(c.name)}${c.builtin ? ' <span class="char-builtin">· 内置</span>' : ''}</span>
          <span class="char-card-desc">${escapeHtml(c.desc || c.description || '还没有简介')}</span>
        </div>
      </div>
      ${tags ? `<div class="char-card-tags">${tags}</div>` : ''}
      <div class="char-card-actions">
        <button class="btn btn--primary btn--sm" type="button" data-char-use="${escapeAttr(c.id)}">${active ? '当前角色' : '使用'}</button>
        <button class="btn btn--sm" type="button" data-char-newchat="${escapeAttr(c.id)}">新对话</button>
        <button class="btn btn--sm" type="button" data-char-edit="${escapeAttr(c.id)}">编辑</button>
      </div>
    </div>`;
  }).join('');
}

function openCharacterLibrary() {
  renderCharacterList();
  els.charactersModal.hidden = false;
}

async function setActiveCharacter(id) {
  let nextId = state.characters.some(c => c.id === id) ? id : 'default';
  if (!state.characters.some(c => c.id === nextId)) {
    state.characters.unshift({ ...DEFAULT_CHARACTER });
    await tvPut('characters', state.characters[0]);
    nextId = 'default';
  }
  if (state.activeCharacterId && state.activeCharacterId !== nextId) {
    await saveActiveSession().catch(() => {});
  }
  try { stopSpeaking(); } catch (e) {}
  state.activeCharacterId = nextId;
  lsSet(KEYS.activeCharacter, nextId);
  await loadSessionsForCharacter(nextId);
  renderAllChat();
  updateComposerState();
  if (state.settings.connectionMode === 'local' && !state.loaded) {
    // still allow browsing character cards
  }
}

function switchEditorTab(tab) {
  const allowed = ['basic', 'greeting', 'appearance'];
  const next = allowed.includes(tab) ? tab : 'basic';
  state.editorTab = next;
  els.charEditorTabs.querySelectorAll('.seg-tab').forEach(btn => {
    const active = btn.dataset.etab === next;
    btn.classList.toggle('is-active', active);
    btn.setAttribute('aria-selected', active ? 'true' : 'false');
  });
  els.charEditorModal.querySelectorAll('.stab-panel[data-ep]').forEach(panel => {
    panel.hidden = panel.dataset.ep !== next;
  });
}

function renderEditorAvatar() {
  const name = els.charName.value.trim();
  els.charAvatarPreview.innerHTML = state.editingAvatar
    ? `<img src="${escapeAttr(state.editingAvatar)}" alt="">`
    : (name ? `<span>${escapeHtml(name.charAt(0))}</span>` : LOGO_SVG);
  els.charAvatarPickBtn.setAttribute('aria-label', state.editingAvatar ? '更换角色头像' : '上传角色头像');
}

function renderEditorBg() {
  if (state.editingBg) {
    els.charBgPreview.style.backgroundImage = `url("${state.editingBg.replace(/"/g, '\\"')}")`;
    els.charBgPreview.innerHTML = '';
  } else {
    els.charBgPreview.style.backgroundImage = '';
    const globalText = state.global.background ? '未设置专属背景，当前使用全局背景' : '使用全局背景（当前未设置）';
    els.charBgPreview.innerHTML = `<span>${globalText}</span>`;
  }
}

function fillEditorForm(char) {
  els.charName.value = char.name || '';
  els.charDesc.value = char.desc || '';
  els.charDescription.value = char.description || '';
  els.charPersonality.value = char.personality || '';
  els.charScenario.value = char.scenario || '';
  els.charSystemPrompt.value = char.systemPrompt || '';
  els.charMesExample.value = char.mesExample || '';
  els.charNotes.value = char.creatorNotes || '';
  els.charFirstMes.value = char.firstMes || '';
  els.charAltGreetings.value = (char.alternateGreetings || []).join('\n');
  els.charTags.value = (char.tags || []).join(', ');
  renderEditorAvatar();
  renderEditorBg();
}

function collectEditorCharacter() {
  const existing = state.editingCharacterId
    ? state.characters.find(c => c.id === state.editingCharacterId)
    : null;
  const id = existing ? existing.id : uid('char');
  const tags = els.charTags.value.split(/[,，]/).map(x => x.trim()).filter(Boolean).slice(0, 16);
  const alt = els.charAltGreetings.value.split(/\r?\n/).map(x => x.trim()).filter(Boolean);
  return normalizeCharacter({
    id,
    name: els.charName.value.trim(),
    desc: els.charDesc.value.trim(),
    description: els.charDescription.value.trim(),
    personality: els.charPersonality.value.trim(),
    scenario: els.charScenario.value.trim(),
    systemPrompt: els.charSystemPrompt.value.trim(),
    mesExample: els.charMesExample.value.trim(),
    creatorNotes: els.charNotes.value.trim(),
    firstMes: els.charFirstMes.value.trim(),
    alternateGreetings: alt,
    tags,
    avatar: state.editingAvatar,
    background: state.editingBg,
    builtin: existing ? existing.builtin : false,
    createdAt: existing ? existing.createdAt : Date.now(),
    updatedAt: Date.now(),
  }, existing ? existing.builtin : false);
}

function openCharacterEditor(id, opts = {}) {
  let char;
  if (id) {
    char = state.characters.find(c => c.id === id);
    if (!char) return;
    state.editingCharacterId = char.id;
    state.editingAvatar = char.avatar || '';
    state.editingBg = char.background || '';
  } else {
    char = normalizeCharacter({ ...DEFAULT_CHARACTER, id: '', name: '', desc: '', description: '', tags: [], builtin: false });
    state.editingCharacterId = null;
    state.editingAvatar = '';
    state.editingBg = '';
  }
  const isExisting = !!id;
  els.charEditorEyebrow.textContent = isExisting ? 'EDIT CHARACTER CARD' : 'NEW CHARACTER CARD';
  els.charEditorTitle.textContent = isExisting ? '编辑角色卡' : '新建角色卡';
  els.charExportJsonBtn.hidden = !isExisting;
  els.charExportPngBtn.hidden = !isExisting;
  els.charDeleteBtn.hidden = !isExisting || (char && char.builtin);
  els.aiIdea.value = '';
  els.aiStatus.textContent = '会生成名字、人设、开场白、示例对话与标签';
  els.aiGenerateBtn.disabled = false;
  els.aiAssistBox.hidden = false;
  fillEditorForm(char);
  if (!isExisting) {
    els.charName.value = '';
    renderEditorAvatar();
  }
  switchEditorTab('basic');
  els.charactersModal.hidden = true;
  els.charEditorModal.hidden = false;
  if (opts.focusAI) {
    setTimeout(() => {
      try { els.aiIdea.focus(); els.aiAssistBox.scrollIntoView({ block: 'start', behavior: 'smooth' }); } catch (e) {}
    }, 60);
  }
}

async function saveCharacterFromEditor() {
  const name = els.charName.value.trim();
  if (!name) {
    showToast('请填写角色名称');
    switchEditorTab('basic');
    els.charName.focus();
    return;
  }
  const char = collectEditorCharacter();
  const idx = state.characters.findIndex(c => c.id === char.id);
  if (idx >= 0) state.characters[idx] = char;
  else state.characters.push(char);
  const ok = await tvPut('characters', char);
  if (!ok) showToast('角色已加入当前会话，但本地持久化写入失败（可能存储空间不足）', 3600);
  closeModal('charEditor');
  await setActiveCharacter(char.id);
  renderCharacterList();
  showToast(`已保存角色：${char.name}`);
}

async function deleteCurrentEditorCharacter() {
  if (!state.editingCharacterId) return;
  const char = state.characters.find(c => c.id === state.editingCharacterId);
  if (!char) return;
  if (char.builtin || char.id === 'default') {
    showToast('内置默认角色不能删除，可以编辑它的设定');
    return;
  }
  if (!window.confirm(`删除角色「${char.name}」？该角色的聊天记录也会一起删除。`)) return;
  state.characters = state.characters.filter(c => c.id !== char.id);
  await tvDelete('characters', char.id);
  await tvDelete('chats', char.id);
  try {
    const allSessions = await tvGetAll('sessions');
    for (const sess of allSessions) {
      if (sess && sess.charId === char.id) await tvDelete('sessions', sess.id);
    }
  } catch (e) {}
  closeModal('charEditor');
  if (state.activeCharacterId === char.id) {
    await setActiveCharacter('default');
  } else {
    renderCharacterList();
    renderAllChat();
  }
  showToast('角色已删除');
}

/* ---------- 角色卡 JSON / PNG 导入导出 ---------- */

function toSillyTavernV2(char) {
  return {
    spec: 'chara_card_v2',
    spec_version: '2.0',
    data: {
      name: char.name,
      description: char.description,
      personality: char.personality,
      scenario: char.scenario,
      first_mes: char.firstMes,
      mes_example: char.mesExample,
      creator_notes: char.creatorNotes,
      system_prompt: char.systemPrompt,
      alternate_greetings: char.alternateGreetings || [],
      tags: char.tags || [],
      extensions: {
        sillang: {
          desc: char.desc,
          avatar: char.avatar || '',
          background: char.background || '',
        },
      },
    },
  };
}

function fromImportedObject(obj) {
  const src = (obj && (obj.spec === 'chara_card_v2' || obj.spec === 'chara_card_v3') && obj.data) ? obj.data : (obj && obj.data && obj.data.name ? obj.data : obj);
  if (!src || typeof src !== 'object' || !src.name) throw new Error('角色卡缺少 name 字段');
  const extra = (src.extensions && src.extensions.sillang) || (obj && obj.sillang) || {};
  return normalizeCharacter({
    name: src.name,
    desc: src.desc || extra.desc || (src.creator_notes ? String(src.creator_notes).slice(0, 160) : ''),
    description: src.description || '',
    personality: src.personality || '',
    scenario: src.scenario || '',
    firstMes: src.first_mes ?? src.firstMes ?? '',
    alternateGreetings: src.alternate_greetings || src.alternateGreetings || [],
    mesExample: src.mes_example ?? src.mesExample ?? '',
    systemPrompt: src.system_prompt ?? src.systemPrompt ?? '',
    creatorNotes: src.creator_notes ?? src.creatorNotes ?? '',
    tags: src.tags || [],
    avatar: extra.avatar || '',
    background: extra.background || '',
    builtin: false,
  });
}

function exportCharacterJson() {
  const char = collectEditorCharacter();
  if (!char.name) { showToast('先填写角色名称'); return; }
  const payload = toSillyTavernV2(char);
  downloadBlob(new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json;charset=utf-8' }), `${safeFileName(char.name)}.json`);
  showToast('已导出角色卡 JSON');
}

function utf8ToBase64(str) {
  const bytes = new TextEncoder().encode(str);
  let bin = '';
  for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
  return btoa(bin);
}

function base64ToUtf8(b64) {
  const clean = String(b64 || '').replace(/\s+/g, '');
  const bin = atob(clean);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  return new TextDecoder().decode(bytes);
}

function crc32(bytes) {
  let crc = 0xffffffff;
  for (let i = 0; i < bytes.length; i++) {
    crc ^= bytes[i];
    for (let k = 0; k < 8; k++) crc = (crc >>> 1) ^ (0xedb88320 & (-(crc & 1)));
  }
  return (crc ^ 0xffffffff) >>> 0;
}

function u32Bytes(n) {
  const b = new Uint8Array(4);
  new DataView(b.buffer).setUint32(0, n >>> 0);
  return b;
}

function concatBytes(...arrays) {
  const total = arrays.reduce((n, a) => n + a.length, 0);
  const out = new Uint8Array(total);
  let off = 0;
  for (const a of arrays) { out.set(a, off); off += a.length; }
  return out;
}

function makePngChunk(type, data) {
  const typeBytes = new TextEncoder().encode(type);
  const len = u32Bytes(data.length);
  const crc = u32Bytes(crc32(concatBytes(typeBytes, data)));
  return concatBytes(len, typeBytes, data, crc);
}

function parseJsonMaybe(text) {
  const raw = String(text || '').trim();
  if (!raw) return null;
  const candidates = [raw];
  try { candidates.push(base64ToUtf8(raw)); } catch (e) {}
  for (const c of candidates) {
    try {
      const trimmed = c.trim();
      const start = trimmed.indexOf('{');
      const end = trimmed.lastIndexOf('}');
      if (start >= 0 && end > start) return JSON.parse(trimmed.slice(start, end + 1));
    } catch (e) {}
  }
  return null;
}

async function parsePngCharacter(arrayBuffer) {
  const bytes = new Uint8Array(arrayBuffer);
  const sig = [137, 80, 78, 71, 13, 10, 26, 10];
  if (bytes.length < 8 || !sig.every((v, i) => bytes[i] === v)) throw new Error('不是有效的 PNG 文件');
  const view = new DataView(bytes.buffer);
  let offset = 8;
  const decoder = new TextDecoder();
  while (offset + 8 <= bytes.length) {
    const len = view.getUint32(offset);
    const type = decoder.decode(bytes.slice(offset + 4, offset + 8));
    const dataStart = offset + 8;
    const dataEnd = dataStart + len;
    if (dataEnd + 4 > bytes.length) break;
    const data = bytes.slice(dataStart, dataEnd);
    if (type === 'tEXt') {
      const zero = data.indexOf(0);
      if (zero > 0) {
        const keyword = decoder.decode(data.slice(0, zero));
        if (keyword === 'chara' || keyword === 'ccv3') {
          const text = decoder.decode(data.slice(zero + 1));
          const obj = parseJsonMaybe(text);
          if (obj) return obj;
        }
      }
    } else if (type === 'iTXt') {
      const zero = data.indexOf(0);
      if (zero > 0) {
        const keyword = decoder.decode(data.slice(0, zero));
        if (keyword === 'chara' || keyword === 'ccv3') {
          let pos = zero + 1;
          const compFlag = data[pos++];
          data[pos++];
          let z = data.indexOf(0, pos);
          if (z < 0) break;
          pos = z + 1;
          z = data.indexOf(0, pos);
          if (z < 0) break;
          pos = z + 1;
          const textBytes = data.slice(pos);
          let text;
          if (compFlag === 0) text = decoder.decode(textBytes);
          else {
            try {
              const stream = new Blob([textBytes]).stream().pipeThrough(new DecompressionStream('deflate'));
              text = new TextDecoder().decode(new Uint8Array(await new Response(stream).arrayBuffer()));
            } catch (e) { text = decoder.decode(textBytes); }
          }
          const obj = parseJsonMaybe(text);
          if (obj) return obj;
        }
      }
    }
    offset = dataEnd + 4;
  }
  return null;
}

async function exportCharacterPng() {
  const char = collectEditorCharacter();
  if (!char.name) { showToast('先填写角色名称'); return; }
  try {
    const canvas = document.createElement('canvas');
    canvas.width = 512;
    canvas.height = 768;
    const ctx = canvas.getContext('2d');
    const grad = ctx.createLinearGradient(0, 0, 512, 768);
    grad.addColorStop(0, '#f4f4f2');
    grad.addColorStop(1, '#d8d9d5');
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, 512, 768);

    if (state.editingAvatar) {
      try {
        const img = await new Promise((resolve, reject) => {
          const im = new Image();
          im.onload = () => resolve(im);
          im.onerror = reject;
          im.src = state.editingAvatar;
        });
        ctx.drawImage(img, 56, 56, 400, 400);
      } catch (e) {}
    } else {
      ctx.fillStyle = '#111214';
      ctx.fillRect(56, 56, 400, 400);
      ctx.fillStyle = '#ffffff';
      ctx.font = '800 180px -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText(char.name.charAt(0), 256, 256);
    }
    ctx.fillStyle = '#111214';
    ctx.textAlign = 'left';
    ctx.textBaseline = 'alphabetic';
    ctx.font = '800 44px -apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC", sans-serif';
    ctx.fillText(shortName(char.name, 12), 56, 540);
    ctx.fillStyle = '#5b6068';
    ctx.font = '400 22px -apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC", sans-serif';
    const desc = char.desc || char.description || '';
    const line = shortName(desc.replace(/\s+/g, ' '), 24);
    if (line) ctx.fillText(line, 56, 592);
    ctx.strokeStyle = '#b6b9b4';
    ctx.lineWidth = 2;
    ctx.strokeRect(28, 28, 456, 712);

    const pngBlob = await new Promise(resolve => canvas.toBlob(resolve, 'image/png'));
    if (!pngBlob) throw new Error('生成 PNG 失败');
    const bytes = new Uint8Array(await pngBlob.arrayBuffer());
    const payload = utf8ToBase64(JSON.stringify(toSillyTavernV2(char)));
    const chunk = makePngChunk('tEXt', concatBytes(new TextEncoder().encode('chara'), new Uint8Array([0]), new TextEncoder().encode(payload)));
    const iendStart = bytes.length - 12;
    const out = concatBytes(bytes.slice(0, iendStart), chunk, bytes.slice(iendStart));
    downloadBlob(new Blob([out], { type: 'image/png' }), `${safeFileName(char.name)}.png`);
    showToast('已导出带角色卡的 PNG');
  } catch (e) {
    showToast('导出 PNG 失败：' + (e && e.message ? e.message : '未知错误'));
  }
}

async function importCharacterFile(file) {
  if (!file) return;
  try {
    let rawObj;
    let avatar = '';
    if (/\.png$/i.test(file.name) || /image\/png/i.test(file.type || '')) {
      rawObj = await parsePngCharacter(await file.arrayBuffer());
      if (!rawObj) throw new Error('这张 PNG 里没有角色卡数据（chara）');
      try { avatar = await compressImageFile(file, 512, 0.9, true); } catch (e) {}
    } else {
      const text = await file.text();
      rawObj = parseJsonMaybe(text);
      if (!rawObj) throw new Error('JSON 格式不正确');
    }
    const char = fromImportedObject(rawObj);
    char.id = uid('char');
    char.builtin = false;
    char.createdAt = Date.now();
    char.updatedAt = Date.now();
    if (avatar) char.avatar = avatar;
    state.characters.push(char);
    await tvPut('characters', char);
    closeModal('characters');
    await setActiveCharacter(char.id);
    renderCharacterList();
    showToast(`已导入角色：${char.name}`);
  } catch (e) {
    showToast('导入失败：' + (e && e.message ? e.message : '文件无法解析'), 3600);
  }
}

/* ---------- AI 辅助创建角色 ---------- */

function parseJsonLoose(text) {
  const raw = String(text || '').trim();
  if (!raw) return null;
  const cleaned = raw.replace(/```json/gi, '```').replace(/```/g, '').trim();
  const start = cleaned.indexOf('{');
  const end = cleaned.lastIndexOf('}');
  const candidates = [];
  if (start >= 0 && end > start) candidates.push(cleaned.slice(start, end + 1));
  candidates.push(cleaned);
  for (const c of candidates) {
    try { return JSON.parse(c); } catch (e) {}
  }
  return null;
}

function applyAiCharacterToEditor(obj) {
  if (!obj || typeof obj !== 'object') return false;
  if (obj.name) els.charName.value = String(obj.name).slice(0, 60);
  if (obj.desc) els.charDesc.value = String(obj.desc).slice(0, 160);
  if (obj.description) els.charDescription.value = String(obj.description);
  if (obj.personality) els.charPersonality.value = String(obj.personality);
  if (obj.scenario) els.charScenario.value = String(obj.scenario);
  if (obj.systemPrompt) els.charSystemPrompt.value = String(obj.systemPrompt);
  if (obj.mesExample) els.charMesExample.value = String(obj.mesExample);
  if (obj.creatorNotes) els.charNotes.value = String(obj.creatorNotes);
  if (obj.firstMes) els.charFirstMes.value = String(obj.firstMes);
  if (Array.isArray(obj.alternateGreetings)) els.charAltGreetings.value = obj.alternateGreetings.join('\n');
  else if (typeof obj.alternateGreetings === 'string') els.charAltGreetings.value = obj.alternateGreetings;
  if (Array.isArray(obj.tags)) els.charTags.value = obj.tags.join(', ');
  else if (typeof obj.tags === 'string') els.charTags.value = obj.tags;
  renderEditorAvatar();
  switchEditorTab('basic');
  updateAiAssistHint();
  return true;
}

function updateAiAssistHint() {
  const apiMode = state.settings.connectionMode === 'api';
  if (apiMode && hasConnection()) {
    els.aiAssistHint.textContent = `使用 API：${shortName(state.settings.apiModel, 22)}`;
  } else if (!apiMode && state.wllama && state.loaded) {
    els.aiAssistHint.textContent = `使用本地模型：${shortName(state.loaded.name, 22)}`;
  } else {
    els.aiAssistHint.textContent = '使用当前加载的本地模型或已保存的 API';
  }
}

function abortAuxGeneration() {
  state.auxBusy = false;
  try { state.auxAbort && state.auxAbort.abort(); } catch (e) {}
  state.auxAbort = null;
  els.aiGenerateBtn.disabled = false;
}

async function generateCharacterWithAI() {
  if (state.auxBusy) return;
  const idea = els.aiIdea.value.trim();
  if (!idea) {
    els.aiStatus.textContent = '先写一句角色灵感或设定';
    els.aiIdea.focus();
    return;
  }
  if (!hasConnection()) {
    els.aiStatus.textContent = state.settings.connectionMode === 'api'
      ? '请先在设置里填写 API 地址与模型名称'
      : '请先加载一个本地模型，或在设置里切换到 API';
    showToast('AI 辅助创建需要先连接模型或 API', 3200);
    return;
  }
  state.auxBusy = true;
  state.auxAbort = new AbortController();
  els.aiGenerateBtn.disabled = true;
  els.aiStatus.textContent = '正在生成角色设定，请稍候…';
  updateAiAssistHint();

  const prompt = [
    '你是角色卡设计助手。请根据用户的灵感，生成一张适合角色扮演聊天使用的角色卡。',
    '只输出一个 JSON 对象，不要输出 markdown 代码块、解释或其他文字。',
    'JSON 字段必须包含：',
    'name（角色名，简短）、desc（一句话简介，40 字以内）、description（外貌、身份、背景故事、与用户的关系，300 字以内）、personality（性格关键词与行为方式）、scenario（当前场景）、firstMes（角色对用户说的第一条开场白，有画面感）、alternateGreetings（数组，2 条备选开场白）、mesExample（示例对话，使用 <START> 与 {{user}} / {{char}}）、creatorNotes（给创作者的简短备注）、systemPrompt（角色专属系统提示词，保留角色口吻与边界）、tags（数组，4-6 个标签）。',
    '全部使用中文，内容完整、可直接使用，不要空字段。',
  ].join('\n');

  try {
    const result = await runCompletion({
      messages: [
        { role: 'system', content: prompt },
        { role: 'user', content: `角色灵感：${idea}` },
      ],
      maxTokens: Math.max(1200, Math.min(2048, Number(state.settings.maxTokens) || 1200)),
      temperature: 0.9,
      signal: state.auxAbort.signal,
      onDelta: () => {},
    });
    const raw = result && result.content ? result.content : '';
    const obj = parseJsonLoose(raw);
    if (!obj) {
      console.warn('[AI assist] raw:', raw);
      throw new Error('AI 返回的内容不是有效 JSON，请再试一次');
    }
    applyAiCharacterToEditor(obj);
    els.aiStatus.textContent = '已填入角色设定，可以继续修改后保存';
    showToast('AI 已生成角色设定');
  } catch (err) {
    const aborted = err && (err.name === 'AbortError' || /abort/i.test(String(err.message || '')));
    els.aiStatus.textContent = aborted ? '已取消生成' : ('生成失败：' + (err && err.message ? err.message : '未知错误'));
    if (!aborted) console.error(err);
  } finally {
    state.auxBusy = false;
    state.auxAbort = null;
    els.aiGenerateBtn.disabled = false;
  }
}

/* ============================================================
 * 用户人设
 * ============================================================ */

function renderPersonaList() {
  els.personaList.innerHTML = state.personas.map(p => {
    const editing = state.editingPersonaId === p.id;
    return `<button class="persona-chip${editing ? ' is-active' : ''}" type="button" data-persona-id="${escapeAttr(p.id)}">
      <span class="mini-avatar">${p.avatar ? `<img src="${escapeAttr(p.avatar)}" alt="">` : escapeHtml((p.name || '我').charAt(0))}</span>
      <span>${escapeHtml(p.name)}</span>
    </button>`;
  }).join('');
}

function renderPersonaAvatar() {
  const name = els.personaName.value.trim() || '我';
  els.personaAvatarPreview.innerHTML = state.editingPersonaAvatar
    ? `<img src="${escapeAttr(state.editingPersonaAvatar)}" alt="">`
    : `<span>${escapeHtml(name.charAt(0))}</span>`;
}

function fillPersonaForm(persona) {
  els.personaName.value = persona.name || '';
  els.personaDesc.value = persona.desc || '';
  renderPersonaAvatar();
}

function openPersonaModal() {
  const persona = activePersona();
  state.editingPersonaId = persona.id;
  state.editingPersonaAvatar = persona.avatar || '';
  els.personaDeleteBtn.disabled = state.personas.length <= 1;
  renderPersonaList();
  fillPersonaForm(persona);
  els.personaModal.hidden = false;
}

function selectPersonaForEdit(id) {
  const p = state.personas.find(x => x.id === id);
  if (!p) return;
  state.editingPersonaId = p.id;
  state.editingPersonaAvatar = p.avatar || '';
  renderPersonaList();
  fillPersonaForm(p);
}

function newPersonaDraft() {
  state.editingPersonaId = null;
  state.editingPersonaAvatar = '';
  els.personaName.value = '';
  els.personaDesc.value = '';
  renderPersonaAvatar();
  renderPersonaList();
  els.personaName.focus();
}

async function savePersona() {
  const name = els.personaName.value.trim();
  if (!name) {
    showToast('请填写你的称呼');
    els.personaName.focus();
    return;
  }
  const existing = state.editingPersonaId
    ? state.personas.find(p => p.id === state.editingPersonaId)
    : null;
  const persona = normalizePersona({
    id: existing ? existing.id : uid('persona'),
    name,
    avatar: state.editingPersonaAvatar,
    desc: els.personaDesc.value.trim(),
  });
  const idx = state.personas.findIndex(p => p.id === persona.id);
  if (idx >= 0) state.personas[idx] = persona;
  else state.personas.push(persona);
  state.activePersonaId = persona.id;
  lsSet(KEYS.activePersona, persona.id);
  await tvPut('personas', persona);
  closeModal('persona');
  renderCharacterStrip();
  renderMessages();
  updateComposerState();
  showToast(`已保存用户人设：${persona.name}`);
}

async function deleteEditingPersona() {
  if (state.personas.length <= 1) {
    showToast('至少保留一个人设');
    return;
  }
  const id = state.editingPersonaId;
  if (!id) { showToast('当前是未保存的新人设'); return; }
  const p = state.personas.find(x => x.id === id);
  if (!p) return;
  if (!window.confirm(`删除用户人设「${p.name}」？`)) return;
  state.personas = state.personas.filter(x => x.id !== id);
  await tvDelete('personas', id);
  if (state.activePersonaId === id) {
    state.activePersonaId = state.personas[0].id;
    lsSet(KEYS.activePersona, state.activePersonaId);
  }
  const next = state.personas.find(x => x.id === state.activePersonaId) || state.personas[0];
  state.editingPersonaId = next.id;
  state.editingPersonaAvatar = next.avatar || '';
  fillPersonaForm(next);
  els.personaDeleteBtn.disabled = state.personas.length <= 1;
  renderPersonaList();
  renderCharacterStrip();
  renderMessages();
  updateComposerState();
  showToast('人设已删除');
}

/* ============================================================
 * 新建对话
 * ============================================================ */

async function newChat() {
  if (state.generating) {
    showToast('正在生成回答，请先停止生成');
    return;
  }
  try { stopSpeaking(); } catch (e) {}
  const char = activeCharacter();
  const hasRealMessages = state.messages.some(m => !m.isGreeting && ((m.content || '').trim() || m.image || m.fileName));
  if (!hasRealMessages) {
    state.messages = makeGreetingMessages(char);
    saveMessages();
    renderMessages();
    updateComposerState();
    if (hasConnection()) els.input.focus();
    showToast('已开始新对话');
    return;
  }
  await createNewSessionForActiveChar();
  if (hasConnection()) els.input.focus();
  showToast('已新建会话，原对话已保存到「会话」历史', 2800);
}

/* ============================================================
 * 设置里的背景 / 头像上传
 * ============================================================ */

async function handleGlobalBgFile(file) {
  if (!file) return;
  try {
    const dataUrl = await compressImageFile(file, 1600, 0.82, false);
    state.formGlobal.background = dataUrl;
    renderGlobalPreview();
    showToast('背景已选择，点击「保存设置」后生效');
  } catch (e) {
    showToast('读取背景图失败：' + (e && e.message ? e.message : '未知错误'));
  }
}

/* ============================================================
 * 事件绑定
 * ============================================================ */

function bindEvents() {
  /* 顶栏 / 角色条 */
  els.charactersBtn.addEventListener('click', openCharacterLibrary);
  els.charLibraryBtn.addEventListener('click', openCharacterLibrary);
  els.emptyLibraryBtn.addEventListener('click', openCharacterLibrary);
  els.charCurrentBtn.addEventListener('click', openCharacterLibrary);
  els.charEditBtn.addEventListener('click', () => openCharacterEditor(state.activeCharacterId));
  els.emptyEditCharBtn.addEventListener('click', () => openCharacterEditor(state.activeCharacterId));
  els.composerCharBtn.addEventListener('click', openCharacterLibrary);
  els.personaBtn.addEventListener('click', openPersonaModal);

  els.themeBtn.addEventListener('click', () => {
    applyTheme(document.documentElement.getAttribute('data-theme') === 'dark' ? 'light' : 'dark');
  });
  els.newChatBtn.addEventListener('click', newChat);
  const sessionsBtn = $('sessionsBtn');
  if (sessionsBtn) sessionsBtn.addEventListener('click', openSessionsModal);
  const bgmToggleBtn = $('bgmToggleBtn');
  if (bgmToggleBtn) bgmToggleBtn.addEventListener('click', toggleBgmPlayback);
  const sessionsListEl = $('sessionsList');
  if (sessionsListEl) {
    sessionsListEl.addEventListener('click', async (e) => {
      const openBtn = e.target.closest('[data-session-open]');
      if (openBtn) {
        await switchSession(openBtn.getAttribute('data-session-open'), openBtn.getAttribute('data-session-char'));
        return;
      }
      const delBtn = e.target.closest('[data-session-delete]');
      if (delBtn) {
        await deleteSessionById(delBtn.getAttribute('data-session-delete'), delBtn.getAttribute('data-session-char'));
      }
    });
  }
  const sessionsNewBtn = $('sessionsNewBtn');
  if (sessionsNewBtn) {
    sessionsNewBtn.addEventListener('click', async () => {
      closeModal('sessions');
      await newChat();
    });
  }

  els.emptyConnectBtn.addEventListener('click', () => {
    if (state.settings.connectionMode === 'api') openSettings('connection');
    else openModelModal();
  });
  els.modelPill.addEventListener('click', () => {
    if (state.settings.connectionMode === 'api') openSettings('connection');
    else openModelModal();
  });

  /* 聊天输入 */
  els.settingsBtn.addEventListener('click', () => openSettings('connection'));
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

  els.attachBtn.addEventListener('click', () => {
    if (!hasConnection()) {
      showToast(state.settings.connectionMode === 'api' ? '请先填写 API 连接' : '请先加载本地模型');
      return;
    }
    els.chatImageInput.click();
  });
  els.chatImageInput.addEventListener('change', () => {
    const file = els.chatImageInput.files && els.chatImageInput.files[0];
    els.chatImageInput.value = '';
    if (file) handleChatAttachmentFile(file);
  });
  els.removeAttachmentBtn.addEventListener('click', clearPendingImage);

  /* 模型库 */
  els.uploadModelBtn.addEventListener('click', () => els.fileInput.click());
  els.scanDeviceBtn.addEventListener('click', showCommonModels);
  els.modelApiBtn.addEventListener('click', openApiConnectionFromModel);
  let recSearchTimer = null;
  els.recTabs.addEventListener('click', (e) => {
    const btn = e.target.closest('[data-rec-cat]');
    if (!btn) return;
    state.recCategory = btn.dataset.recCat || 'all';
    clearTimeout(recSearchTimer);
    if (state.recCategory === 'hf') {
      runOnlineRecSearch(false);
    } else {
      renderRecommended();
    }
  });
  els.recSearchInput.addEventListener('input', () => {
    state.recQuery = els.recSearchInput.value.trim();
    clearTimeout(recSearchTimer);
    if (state.recCategory === 'hf') {
      recSearchTimer = setTimeout(() => runOnlineRecSearch(true), 650);
    } else {
      renderRecommended();
    }
  });
  const triggerRecSearch = () => {
    state.recQuery = els.recSearchInput.value.trim();
    clearTimeout(recSearchTimer);
    if (!state.recQuery && state.recCategory !== 'hf') {
      renderRecommended();
      return;
    }
    runOnlineRecSearch(true);
  };
  els.recSearchBtn.addEventListener('click', triggerRecSearch);
  els.recSearchInput.addEventListener('keydown', (e) => {
    if (e.key === 'Enter') { e.preventDefault(); triggerRecSearch(); }
  });
  els.clearListBtn.addEventListener('click', () => {
    if (state.loading) return;
    state.discovered.clear();
    els.modelFilter.value = '';
    renderModelList();
    updateScanNote('列表已清空。可以查看常用模型、上传 GGUF 文件，或点击「自定义 API」填写自己的 API。');
    showToast('模型列表已清空');
  });
  els.clearCacheBtn.addEventListener('click', async () => {
    if (state.loading || state.generating) { showToast('当前正在加载或生成，请稍后再清理缓存'); return; }
    if (state.downloads.size) { showToast('有模型正在后台下载，请先取消下载再清理缓存', 3200); return; }
    if (!window.confirm('清理浏览器里保存的模型文件？包括后台下载的模型、上传保存的本地副本和旧缓存。不会删除设备里的原文件；已加载到内存的模型可继续使用。')) return;
    try {
      const engine = state.wllama || makeEngine();
      const cache = engine.cacheManager;
      if (cache && typeof cache.list === 'function' && typeof cache.deleteMany === 'function') {
        const entries = await cache.list();
        if (entries.length) await cache.deleteMany(e => entries.some(x => x.name === e.name));
      }
      await clearOpfsDir(OPFS_DOWNLOAD_DIR);
      await clearOpfsDir(OPFS_UPLOAD_DIR);
      state.downloaded = {};
      saveDownloadedManifest();
      state.uploadedManifest = [];
      saveUploadedManifest();
      state.downloadErrors = {};
      for (const [id, g] of Array.from(state.discovered.entries())) {
        if (g && g.persisted) state.discovered.delete(id);
      }
      state.cachedRecommended = [];
      saveCachedRecommended();
      renderRecommended();
      renderModelList();
      showToast('已清理浏览器保存的模型文件');
    } catch (e) {
      showToast('清理缓存失败：' + (e && e.message ? e.message : '未知错误'), 3200);
    }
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
    else showToast('请拖拽 .gguf 模型文件；上传模型请用「上传 GGUF 文件」');
  });
  els.modelFilter.addEventListener('input', renderModelList);
  els.modelList.addEventListener('click', (e) => {
    const btn = e.target.closest('[data-load-id]');
    if (!btn) return;
    const group = state.discovered.get(btn.dataset.loadId);
    if (group) loadModelGroup(group);
  });
  els.recommendList.addEventListener('click', (e) => {
    const cancelBtn = e.target.closest('[data-download-cancel]');
    if (cancelBtn) {
      cancelBackgroundDownload(cancelBtn.dataset.downloadCancel);
      return;
    }
    const hfBtn = e.target.closest('[data-hf-load]');
    if (hfBtn) {
      loadOnlineHfRepo(hfBtn.dataset.hfLoad);
      return;
    }
    const retryBtn = e.target.closest('[data-rec-retry]');
    if (retryBtn) {
      runOnlineRecSearch(true);
      return;
    }
    const searchHfBtn = e.target.closest('[data-rec-search-hf]');
    if (searchHfBtn) {
      state.recQuery = searchHfBtn.dataset.recSearchHf || state.recQuery;
      if (els.recSearchInput) els.recSearchInput.value = state.recQuery;
      runOnlineRecSearch(true);
      return;
    }
    const dlBtn = e.target.closest('[data-rec-download]');
    if (dlBtn) {
      const item = RECOMMENDED_MODELS.find(x => x.id === dlBtn.dataset.recDownload);
      if (item) startBackgroundDownload(item);
      return;
    }
    const btn = e.target.closest('[data-rec-load]');
    if (!btn) return;
    const id = btn.dataset.recLoad;
    const record = state.downloaded[id];
    if (record) {
      loadDownloadedRecord(record);
      return;
    }
    const item = RECOMMENDED_MODELS.find(x => x.id === id);
    if (item) startBackgroundDownload(item);
  });
  els.recentList.addEventListener('click', async (e) => {
    const loadBtn = e.target.closest('[data-recent-load]');
    if (loadBtn) {
      loadRecentRecord(loadBtn.dataset.recentLoad);
      return;
    }
    const removeBtn = e.target.closest('[data-recent-remove]');
    if (removeBtn) {
      await dbDelete(removeBtn.dataset.recentRemove);
      await refreshRecent();
      showToast('已移除最近记录');
    }
  });

  /* 设置 */
  els.settingsTabs.addEventListener('click', (e) => {
    const tab = e.target.closest('.seg-tab');
    if (tab) switchSettingsTab(tab.dataset.stab);
  });
  const exportBackupBtn = document.getElementById('exportBackupBtn');
  if (exportBackupBtn) exportBackupBtn.addEventListener('click', exportBackupData);
  const importBackupBtn = document.getElementById('importBackupBtn');
  const backupImportInput = document.getElementById('backupImportInput');
  if (importBackupBtn && backupImportInput) {
    importBackupBtn.addEventListener('click', () => backupImportInput.click());
    backupImportInput.addEventListener('change', () => {
      const file = backupImportInput.files && backupImportInput.files[0];
      backupImportInput.value = '';
      if (file) importBackupFile(file);
    });
  }
  els.modeLocalBtn.addEventListener('click', () => updateModeUI('local'));
  els.modeApiBtn.addEventListener('click', () => updateModeUI('api'));
  els.openModelLibraryBtn.addEventListener('click', () => {
    closeModal('settings');
    openModelModal();
  });
  els.alwaysModelLibraryBtn.addEventListener('click', () => {
    closeModal('settings');
    openModelModal();
  });
  els.settingsScanBtn.addEventListener('click', () => {
    closeModal('settings');
    openModelModal();
    scanDevice();
  });
  els.settingsUploadBtn.addEventListener('click', () => {
    closeModal('settings');
    openModelModal();
    els.fileInput.click();
  });
  els.toggleApiKeyBtn.addEventListener('click', () => {
    const show = els.setApiKey.type === 'password';
    els.setApiKey.type = show ? 'text' : 'password';
    els.toggleApiKeyBtn.textContent = show ? '隐藏' : '显示';
  });
  els.fetchModelsBtn.addEventListener('click', fetchModelList);
  els.testApiBtn.addEventListener('click', testApiConnection);
  els.apiTestResult.addEventListener('click', (e) => {
    const chip = e.target.closest('[data-api-model]');
    if (!chip) return;
    els.setApiModel.value = chip.dataset.apiModel;
    showToast(`已填入模型：${chip.dataset.apiModel}`);
  });

  const rangeBindings = [
    ['setTemp', 'tempOut', 2], ['setTopP', 'topPOut', 2], ['setTopK', 'topKOut', 0],
    ['setMinP', 'minPOut', 2], ['setTypicalP', 'typicalPOut', 2], ['setRepeatPenalty', 'repeatPenaltyOut', 2],
    ['setFreqPenalty', 'freqPenaltyOut', 2], ['setPresencePenalty', 'presencePenaltyOut', 2],
    ['setPenaltyLastN', 'penaltyLastNOut', 0],
  ];
  for (const [inputId, outId, digits] of rangeBindings) {
    const input = $(inputId);
    if (!input) continue;
    input.addEventListener('input', () => setRangeOutput(outId, input.value, digits));
  }
  els.setDim.addEventListener('input', () => {
    state.formGlobal.dim = Number(els.setDim.value) || 55;
    els.dimOut.textContent = `${state.formGlobal.dim}%`;
  });
  els.setBlur.addEventListener('input', () => {
    state.formGlobal.blur = Number(els.setBlur.value) || 0;
    els.blurOut.textContent = `${state.formGlobal.blur}px`;
  });
  const ttsModeEl = $('setTtsMode');
  if (ttsModeEl) ttsModeEl.addEventListener('change', updateTtsPanels);
  const ttsRateEl = $('setTtsRate');
  if (ttsRateEl) ttsRateEl.addEventListener('input', () => setRangeOutput('ttsRateOut', ttsRateEl.value, 1));
  const ttsPitchEl = $('setTtsPitch');
  if (ttsPitchEl) ttsPitchEl.addEventListener('input', () => setRangeOutput('ttsPitchOut', ttsPitchEl.value, 1));
  const ttsTestBtn = $('ttsTestBtn');
  if (ttsTestBtn) ttsTestBtn.addEventListener('click', testTtsVoice);
  const ttsStopBtn = $('ttsStopBtn');
  if (ttsStopBtn) ttsStopBtn.addEventListener('click', () => { stopSpeaking(); showToast('已停止朗读', 1800); });
  if ('speechSynthesis' in window) {
    try { window.speechSynthesis.addEventListener('voiceschanged', loadOfflineVoices); } catch (e) {}
  }
  const bgmVolumeEl = $('setBgmVolume');
  if (bgmVolumeEl) {
    bgmVolumeEl.addEventListener('input', () => {
      const out = $('bgmVolumeOut');
      if (out) out.textContent = `${bgmVolumeEl.value}%`;
      if (state.bgmAudio) state.bgmAudio.volume = Math.max(0, Math.min(1, Number(bgmVolumeEl.value) / 100));
    });
  }
  const applyBgmUrlBtn = $('applyBgmUrlBtn');
  if (applyBgmUrlBtn) {
    applyBgmUrlBtn.addEventListener('click', async () => {
      const urlInput = $('setBgmUrl');
      const url = urlInput ? urlInput.value.trim() : '';
      if (!url) { showToast('请先填写音乐源链接', 2800); return; }
      state.settings.bgmUrl = url;
      state.settings.bgmUseFile = false;
      state.settings.bgmEnabled = true;
      state.settings.bgmName = '';
      const en = $('setBgmEnabled'); if (en) en.checked = true;
      writeSettings();
      await applyBgm();
      updateBgmLabel();
      showToast('已应用音乐链接并尝试播放', 2800);
    });
  }
  const uploadBgmBtn = $('uploadBgmBtn');
  const bgmFileInput = $('bgmFileInput');
  if (uploadBgmBtn && bgmFileInput) {
    uploadBgmBtn.addEventListener('click', () => bgmFileInput.click());
    bgmFileInput.addEventListener('change', async () => {
      const file = bgmFileInput.files && bgmFileInput.files[0];
      bgmFileInput.value = '';
      if (file) await handleBgmFile(file);
    });
  }
  const clearBgmBtn = $('clearBgmBtn');
  if (clearBgmBtn) clearBgmBtn.addEventListener('click', clearBgmAll);

  els.uploadGlobalBgBtn.addEventListener('click', () => els.globalBgInput.click());
  els.globalBgInput.addEventListener('change', () => {
    const file = els.globalBgInput.files && els.globalBgInput.files[0];
    els.globalBgInput.value = '';
    if (file) handleGlobalBgFile(file);
  });
  els.clearGlobalBgBtn.addEventListener('click', () => {
    state.formGlobal.background = '';
    renderGlobalPreview();
    showToast('已清空全局背景（保存后生效）');
  });
  els.openPersonaFromSettings.addEventListener('click', () => {
    closeModal('settings');
    openPersonaModal();
  });
  els.clearChatBtn.addEventListener('click', clearChat);
  els.resetSettingsBtn.addEventListener('click', resetSettingsForm);
  els.saveSettingsBtn.addEventListener('click', saveSettingsForm);

  /* 角色库 */
  els.newCharacterBtn.addEventListener('click', () => openCharacterEditor(null));
  els.aiNewCharacterBtn.addEventListener('click', () => openCharacterEditor(null, { focusAI: true }));
  els.importCharacterBtn.addEventListener('click', () => els.charImportInput.click());
  els.charImportInput.addEventListener('change', () => {
    const file = els.charImportInput.files && els.charImportInput.files[0];
    els.charImportInput.value = '';
    if (file) importCharacterFile(file);
  });
  els.charSearch.addEventListener('input', renderCharacterList);
  els.characterList.addEventListener('click', async (e) => {
    const useBtn = e.target.closest('[data-char-use]');
    if (useBtn) {
      const id = useBtn.dataset.charUse;
      if (id === state.activeCharacterId) {
        closeModal('characters');
        return;
      }
      await setActiveCharacter(id);
      closeModal('characters');
      showToast(`已切换到角色：${activeCharacter().name}`);
      return;
    }
    const newBtn = e.target.closest('[data-char-newchat]');
    if (newBtn) {
      const id = newBtn.dataset.charNewchat;
      closeModal('characters');
      if (id !== state.activeCharacterId) await setActiveCharacter(id);
      await newChat();
      return;
    }
    const editBtn = e.target.closest('[data-char-edit]');
    if (editBtn) {
      openCharacterEditor(editBtn.dataset.charEdit);
    }
  });

  /* 角色编辑器 */
  els.charEditorTabs.addEventListener('click', (e) => {
    const tab = e.target.closest('.seg-tab');
    if (tab) switchEditorTab(tab.dataset.etab);
  });
  els.charName.addEventListener('input', renderEditorAvatar);
  els.charAvatarPickBtn.addEventListener('click', () => els.charAvatarInput.click());
  els.charAvatarPickBtn2.addEventListener('click', () => els.charAvatarInput.click());
  els.charAvatarInput.addEventListener('change', async () => {
    const file = els.charAvatarInput.files && els.charAvatarInput.files[0];
    els.charAvatarInput.value = '';
    if (!file) return;
    try {
      state.editingAvatar = await compressImageFile(file, 384, 0.9, /image\/png/i.test(file.type || ''));
      renderEditorAvatar();
      showToast('头像已更新');
    } catch (e) { showToast('头像读取失败'); }
  });
  els.charAvatarClearBtn.addEventListener('click', () => {
    state.editingAvatar = '';
    renderEditorAvatar();
    showToast('已恢复默认图标');
  });
  els.charBgPickBtn.addEventListener('click', () => els.charBgInput.click());
  els.charBgInput.addEventListener('change', async () => {
    const file = els.charBgInput.files && els.charBgInput.files[0];
    els.charBgInput.value = '';
    if (!file) return;
    try {
      state.editingBg = await compressImageFile(file, 1600, 0.82, false);
      renderEditorBg();
      showToast('角色背景已更新');
    } catch (e) { showToast('背景读取失败'); }
  });
  els.charBgClearBtn.addEventListener('click', () => {
    state.editingBg = '';
    renderEditorBg();
    showToast('已切换为使用全局背景');
  });
  els.charExportJsonBtn.addEventListener('click', exportCharacterJson);
  els.charExportPngBtn.addEventListener('click', exportCharacterPng);
  els.charDeleteBtn.addEventListener('click', deleteCurrentEditorCharacter);
  els.saveCharacterBtn.addEventListener('click', saveCharacterFromEditor);
  els.aiGenerateBtn.addEventListener('click', generateCharacterWithAI);

  /* 用户人设 */
  els.personaList.addEventListener('click', (e) => {
    const chip = e.target.closest('[data-persona-id]');
    if (chip) selectPersonaForEdit(chip.dataset.personaId);
  });
  els.personaName.addEventListener('input', renderPersonaAvatar);
  els.personaAvatarPickBtn.addEventListener('click', () => els.personaAvatarInput.click());
  els.personaAvatarInput.addEventListener('change', async () => {
    const file = els.personaAvatarInput.files && els.personaAvatarInput.files[0];
    els.personaAvatarInput.value = '';
    if (!file) return;
    try {
      state.editingPersonaAvatar = await compressImageFile(file, 384, 0.9, /image\/png/i.test(file.type || ''));
      renderPersonaAvatar();
      showToast('用户头像已更新');
    } catch (e) { showToast('头像读取失败'); }
  });
  els.personaNewBtn.addEventListener('click', newPersonaDraft);
  els.personaSaveBtn.addEventListener('click', savePersona);
  els.personaDeleteBtn.addEventListener('click', deleteEditingPersona);

  /* 通用点击委托 */
  document.addEventListener('click', (e) => {
    const closeEl = e.target.closest('[data-close]');
    if (closeEl) {
      closeModal(closeEl.getAttribute('data-close'));
      return;
    }
    const quick = e.target.closest('[data-quick]');
    if (quick) {
      const kind = quick.dataset.quick;
      if (kind === 'ai') openCharacterEditor(null, { focusAI: true });
      else if (kind === 'persona') openPersonaModal();
      else if (kind === 'appearance') openSettings('appearance');
      else if (kind === 'import') els.charImportInput.click();
      return;
    }
    const codeBtn = e.target.closest('.copy-code');
    if (codeBtn) {
      const raw = decodeURIComponent(codeBtn.dataset.code || '');
      copyText(raw).then(() => showToast('代码已复制'));
      return;
    }
    const speakBtn = e.target.closest('[data-speak-index]');
    if (speakBtn) {
      speakTextForMessage(Number(speakBtn.getAttribute('data-speak-index')));
      return;
    }
    const branchBtn = e.target.closest('[data-branch-index]');
    if (branchBtn) {
      branchChatFrom(Number(branchBtn.getAttribute('data-branch-index')));
      return;
    }
    const copyBtn = e.target.closest('[data-copy-index]');
    if (copyBtn) {
      const idx = Number(copyBtn.dataset.copyIndex);
      const msg = state.messages[idx];
      if (msg) copyText(msg.content).then(() => showToast('回答已复制'));
      return;
    }
    const swipeBtn = e.target.closest('[data-swipe-dir]');
    if (swipeBtn) {
      const idx = Number(swipeBtn.dataset.swipeIndex);
      const dir = Number(swipeBtn.dataset.swipeDir);
      const msg = state.messages[idx];
      if (!msg || !msg.swipes || msg.swipes.length < 2) return;
      const cur = msg.swipeIndex || 0;
      const next = (cur + dir + msg.swipes.length) % msg.swipes.length;
      msg.swipeIndex = next;
      msg.content = msg.swipes[next];
      saveMessages();
      renderMessages();
      showToast(`开场白 ${next + 1}/${msg.swipes.length}`);
      return;
    }
  });

  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      const order = ['persona', 'sessions', 'charEditor', 'characters', 'settings', 'model'];
      const map = { persona: els.personaModal, sessions: $('sessionsModal'), charEditor: els.charEditorModal, characters: els.charactersModal, settings: els.settingsModal, model: els.modelModal };
      for (const name of order) {
        if (map[name] && !map[name].hidden) { closeModal(name); break; }
      }
    }
  });

  window.addEventListener('pagehide', () => {
    saveMessages();
  });
  window.addEventListener('beforeunload', () => {
    saveMessages();
  });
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

async function initData() {
  loadCachedRecommended();
  state.characters = (await tvGetAll('characters')).map(c => normalizeCharacter(c));
  if (!state.characters.length) {
    const def = normalizeCharacter({ ...DEFAULT_CHARACTER }, true);
    state.characters.push(def);
    await tvPut('characters', def);
  }
  if (!state.characters.some(c => c.id === 'default')) {
    const def = normalizeCharacter({ ...DEFAULT_CHARACTER }, true);
    state.characters.unshift(def);
    await tvPut('characters', def);
  }

  state.personas = (await tvGetAll('personas')).map(normalizePersona);
  if (!state.personas.length) {
    const p = normalizePersona({ ...DEFAULT_PERSONA });
    state.personas.push(p);
    await tvPut('personas', p);
  }

  const globalRec = await tvGet('meta', 'global');
  state.global = normalizeGlobal(globalRec && globalRec.value ? globalRec.value : DEFAULT_GLOBAL);
  if (!globalRec) tvPut('meta', { key: 'global', value: state.global });

  const savedChar = lsGet(KEYS.activeCharacter, 'default');
  state.activeCharacterId = state.characters.some(c => c.id === savedChar) ? savedChar : 'default';
  const savedPersona = lsGet(KEYS.activePersona, state.personas[0].id);
  state.activePersonaId = state.personas.some(p => p.id === savedPersona) ? savedPersona : state.personas[0].id;

  await loadSessionsForCharacter(state.activeCharacterId);
}

function flushPersistentState() {
  if (state.importingBackup) return;
  try { writeSettings(); } catch (e) {}
  if (state.activeCharacterId && state.activeSessionId && Array.isArray(state.messages) && state.messages.length) {
    try { saveActiveSession().catch(() => {}); } catch (e) {}
  }
}

async function init() {
  let theme = 'light';
  try { theme = lsGet(KEYS.theme, 'light') || 'light'; } catch (e) {}
  applyTheme(theme);
  loadDownloadedManifest();
  bindEvents();
  renderRecommended();
  ensurePersistentStorage();

  await initData();
  await loadBgmFromStore();
  const restoredUploads = await restorePersistedUploads();
  renderModelList();
  renderAllChat();
  await applyBgm();
  document.addEventListener('pointerdown', () => {
    if (state.settings.bgmEnabled && state.bgmAudio && state.bgmAudio.paused) {
      state.bgmAudio.play().catch(() => {});
    }
  }, { once: true });
  updateComposerState();
  if (restoredUploads > 0) {
    updateScanNote(`已从本地恢复 ${restoredUploads} 个上次上传的模型，刷新或重启后仍可直接加载；也可以查看常用模型、上传 GGUF 或使用自定义 API。`);
  } else {
    updateScanNote('模型只在本机浏览器读取与运行，不会上传到服务器。可以查看常用模型、上传 GGUF 文件，或点击「自定义 API」直接填写自己的 API 地址、密钥和模型名称。');
  }
  refreshRecent();

  try {
    if (sessionStorage.getItem('sillang_import_done') === '1') {
      sessionStorage.removeItem('sillang_import_done');
      showToast('备份导入完成，聊天记录、角色与设置已恢复', 3600);
    }
  } catch (e) {}

  window.addEventListener('pagehide', flushPersistentState);
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'hidden') flushPersistentState();
  });

  if (typeof WebAssembly !== 'object') {
    showToast('当前浏览器不支持 WebAssembly，无法运行本地模型', 5200);
  }
}

init();