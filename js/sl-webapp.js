/* 巳泷资源库网页版 10.6.3 · 应用外壳：底部导航 / 标签页 / 收藏 / 设置 / 精简模式 / 元素屏蔽 / 内嵌浏览 / 全屏 / 内置加速器入口 */
(function(){
  'use strict';
  if(window.__SL_WEBAPP__) return;
  window.__SL_WEBAPP__=true;

  var BASE=new URL('./', location.href).href;
  var FRAME_TOOLS_URL=new URL('js/sl-frame-tools.js?v=10.6.3', BASE).href;
  var IS_APP=!!(window.Android || window.SilongBlock || window.SilongCors || /SilongResource|silong\.gay/i.test(navigator.userAgent||''));
  var NATIVE_OPEN=window.open ? window.open.bind(window) : null;
  var PREFIX='sl_web_v105_';
  var K_TABS=PREFIX+'tabs', K_FAVS=PREFIX+'favs', K_BLOCKS=PREFIX+'blocks', K_SITE_BLOCKS=PREFIX+'site_blocks', K_COMPACT=PREFIX+'compact', K_NAV=PREFIX+'nav_on';
  var COLORS={bg:'#130e21',panel:'#191127',panel2:'#221838',btn:'#281c44',line:'#5a45ad',text:'#f5f3ff',sub:'#b9aed6',accent:'#7c3aed'};

  // ------------------------------------------------------------ 工具
  function lsGet(k,def){ try{ var v=localStorage.getItem(k); return v==null?def:JSON.parse(v); }catch(e){ return def; } }
  function lsSet(k,v){ try{ localStorage.setItem(k,JSON.stringify(v)); }catch(e){} }
  function uid(){ return 't'+Date.now().toString(36)+Math.random().toString(36).slice(2,7); }
  function esc(s){ return String(s==null?'':s).replace(/[&<>"']/g,function(c){ return ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'})[c]; }); }
  function h(tag,attrs,children){
    var e=document.createElement(tag);
    if(attrs){ for(var k in attrs){ if(k==='class') e.className=attrs[k]; else if(k==='style') e.style.cssText=attrs[k]; else if(k==='text') e.textContent=attrs[k]; else if(k.indexOf('on')===0 && typeof attrs[k]==='function') e.addEventListener(k.slice(2),attrs[k]); else if(attrs[k]!=null) e.setAttribute(k,attrs[k]); } }
    if(children){ if(!Array.isArray(children)) children=[children]; children.forEach(function(c){ if(c==null) return; if(typeof c==='string') e.appendChild(document.createTextNode(c)); else e.appendChild(c); }); }
    return e;
  }
  function absUrl(raw){
    try{
      var s=String(raw||'').trim(); if(!s) return '';
      if(/^https?:\/\//i.test(s)) return new URL(s).href;
      if(/^\/\//.test(s)) return new URL('https:'+s).href;
      if(/^[a-z][a-z0-9+.-]*:/i.test(s)) return '';
      return new URL(s, location.href).href;
    }catch(e){ return ''; }
  }
  function normalizeUrl(raw){
    var s=String(raw||'').trim(); if(!s) return '';
    if(/^https?:\/\//i.test(s)) return absUrl(s);
    if(/^[^\s]+\.[a-z]{2,}(\/.*)?$/i.test(s)) return absUrl('https://'+s);
    return absUrl(s);
  }
  function basePath(){ return location.pathname.replace(/index\.html?$/i,''); }
  function isHomeUrl(url){
    try{
      var u=new URL(url, location.href), l=new URL(location.href);
      if(u.origin!==l.origin) return false;
      var p=u.pathname.replace(/index\.html?$/i,''), bp=l.pathname.replace(/index\.html?$/i,'');
      return p===bp;
    }catch(e){ return false; }
  }
  function hostOf(url){ try{ return new URL(url).hostname.replace(/^www\./,''); }catch(e){ return String(url||''); } }
  function mainRuleKey(){ return 'main:'+location.pathname; }
  function siteRuleKey(url){ try{ var u=new URL(url); return 'site:'+u.origin+u.pathname; }catch(e){ return 'site:'+String(url||''); } }
  function fmtMask(mask){
    var a=[]; if(mask&1) a.push('文字'); if(mask&2) a.push('图片'); if(mask&4) a.push('视频'); return a.join('+')||'未选择';
  }
  var toastTimer=null;
  function toast(msg,ms){
    try{
      var old=document.getElementById('sl-web-toast'); if(old&&old.parentNode) old.parentNode.removeChild(old);
      var t=document.getElementById('sl-web-toast')||document.createElement('div'); t.id='sl-web-toast'; t.className='sl-toast'; t.textContent=String(msg||'');
      document.body.appendChild(t);
      if(toastTimer) clearTimeout(toastTimer);
      toastTimer=setTimeout(function(){ try{ if(t.parentNode) t.parentNode.removeChild(t); }catch(e){} }, ms||2200);
    }catch(e){}
  }
  function svg(paths){ return '<svg viewBox="0 0 24 24" aria-hidden="true">'+paths+'</svg>'; }
  var ICONS={
    fav:svg('<path d="M12 3.6l2.6 5.3 5.9.86-4.25 4.14 1 5.86L12 17l-5.25 2.76 1-5.86L3.5 9.76l5.9-.86z"/>'),
    menu:svg('<path d="M4 7h16M4 12h16M4 17h16"/>'),
    home:svg('<path d="M3.5 11.2L12 4l8.5 7.2"/><path d="M5.6 9.8V20h12.8V9.8"/><path d="M9.8 20v-6.1h4.4V20"/>'),
    tabs:svg('<rect x="3.5" y="6.5" width="12" height="12" rx="2.2"/><path d="M8 4.5h10.2a2 2 0 012 2V17"/>'),
    settings:svg('<circle cx="12" cy="12" r="3.1"/><path d="M19.4 13.5a7.8 7.8 0 000-3l1.6-1.2-1.6-2.8-1.9.7a7.4 7.4 0 00-2.6-1.5L14.6 3h-3.2l-.3 2.7a7.4 7.4 0 00-2.6 1.5l-1.9-.7-1.6 2.8 1.6 1.2a7.8 7.8 0 000 3l-1.6 1.2 1.6 2.8 1.9-.7a7.4 7.4 0 002.6 1.5l.3 2.7h3.2l.3-2.7a7.4 7.4 0 002.6-1.5l1.9.7 1.6-2.8z"/>')
  };

  // ------------------------------------------------------------ 状态
  var HOME_TAB={id:'home',home:true,title:'首页',url:''};
  var state={
    tabs:[], activeId:'home', favorites:[], blocks:{}, siteBlocks:{}, compactMask:0, navHidden:false,
    sheetBuilder:null, sheetEl:null, embed:null, fullscreen:false, mainPickerActive:false, framePickerActive:false,
    scrollY:0
  };

  function loadState(){
    var raw=lsGet(K_TABS,null), tabs=[];
    if(Array.isArray(raw)){
      raw.forEach(function(t){
        if(!t||typeof t!=='object') return;
        if(t.home){ if(!tabs.some(function(x){return x.home;})) tabs.unshift(Object.assign({},HOME_TAB,{id:t.id||'home'})); return; }
        var u=absUrl(t.url); if(!u) return;
        var hist=[]; if(Array.isArray(t.history)){ t.history.forEach(function(x){ var a=absUrl(x); if(a) hist.push(a); }); }
        if(!hist.length) hist=[u];
        var hi=typeof t.hi==='number'?Math.max(0,Math.min(hist.length-1,t.hi|0)):hist.length-1;
        tabs.push({id:t.id||uid(),home:false,title:String(t.title||hostOf(u)),url:hist[hi],history:hist,hi:hi});
      });
    }
    if(!tabs.some(function(x){return x.home;})) tabs.unshift(Object.assign({},HOME_TAB));
    state.tabs=tabs; state.activeId=tabs.find(function(x){return x.home;}).id;
    var favs=lsGet(K_FAVS,null);
    if(!Array.isArray(favs)){
      favs=[
        {id:'f_home',title:'资源库首页',url:new URL('./',location.href).href},
        {id:'f_l2d',title:'L2D 工坊',url:new URL('live2d/index.html',BASE).href},
        {id:'f_music',title:'音律',url:new URL('music/index.html',BASE).href},
        {id:'f_gif',title:'动图制作',url:new URL('apps/live2d/index.html',BASE).href}
      ];
    }
    state.favorites=favs.filter(function(f){ return f&&f.url; }).map(function(f){ return {id:f.id||uid(),title:String(f.title||hostOf(f.url)),url:absUrl(f.url)||f.url}; });
    state.blocks=lsGet(K_BLOCKS,{})||{};
    state.siteBlocks=lsGet(K_SITE_BLOCKS,{})||{};
    state.compactMask=Number(lsGet(K_COMPACT,0))||0;
    state.navHidden=false;
    var navOn=lsGet(K_NAV,true); state.navHidden=(navOn===false);
  }
  function saveTabs(){
    try{
      var out=state.tabs.map(function(t){ if(t.home) return {id:t.id,home:true,title:'首页'}; return {id:t.id,home:false,title:t.title,url:t.url,history:t.history,hi:t.hi}; });
      lsSet(K_TABS,out);
    }catch(e){}
  }
  function saveFavs(){ lsSet(K_FAVS,state.favorites); }
  function saveBlocks(){ lsSet(K_BLOCKS,state.blocks); }
  function saveSiteBlocks(){ lsSet(K_SITE_BLOCKS,state.siteBlocks); }
  function homeTab(){ return state.tabs.find(function(t){return t.home;})||state.tabs[0]; }
  function activeTab(){ return state.tabs.find(function(t){return t.id===state.activeId;})||homeTab(); }
  function activeEmbedTab(){ var t=activeTab(); return t&&!t.home?t:null; }

  // ------------------------------------------------------------ 底部导航
  var navEl=null;
  function buildNav(){
    navEl=document.createElement('nav'); navEl.className='sl-app-nav'; navEl.id='sl-app-nav'; navEl.setAttribute('aria-label','巳泷资源库导航');
    var items=[
      {id:'fav',label:'收藏',icon:ICONS.fav,click:function(){ openFavSheet(); }},
      {id:'menu',label:'菜单',icon:ICONS.menu,click:function(){ openMenuSheet(); }},
      {id:'home',label:'首页',icon:ICONS.home,home:true,click:function(){ goHome(); }},
      {id:'tabs',label:'标签',icon:ICONS.tabs,click:function(){ openTabSheet(); }},
      {id:'settings',label:'设置',icon:ICONS.settings,click:function(){ openSettingsSheet(); }}
    ];
    items.forEach(function(it){
      var b=document.createElement('button'); b.type='button'; b.dataset.nav=it.id; if(it.home) b.classList.add('is-home');
      b.innerHTML=it.icon+'<span>'+it.label+'</span>'; b.setAttribute('aria-label',it.label);
      b.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); it.click(); });
      navEl.appendChild(b);
    });
    document.body.appendChild(navEl);
    renderNav();
  }
  function renderNav(){
    if(!navEl) return;
    var active=state.embed?'embed':(state.sheetEl?'':(activeTab().home?'home':'home'));
    var btns=navEl.querySelectorAll('button');
    for(var i=0;i<btns.length;i++){
      var id=btns[i].dataset.nav; btns[i].classList.remove('is-active');
      if(id==='home' && !state.embed && !state.sheetEl && activeTab().home) btns[i].classList.add('is-active');
    }
    var tabBtn=navEl.querySelector('[data-nav="tabs"]'); if(tabBtn){ var old=tabBtn.querySelector('.sl-nav-badge'); if(old) old.remove(); var n=state.tabs.length; if(n>1){ var b=document.createElement('span'); b.className='sl-nav-badge'; b.textContent=n; tabBtn.appendChild(b); } }
  }

  // ------------------------------------------------------------ 弹层
  function closeSheet(){
    if(state.sheetEl){ try{ state.sheetEl.remove(); }catch(e){} }
    state.sheetEl=null; state.sheetBuilder=null; renderNav();
  }
  function openSheet(title,builder){
    if(state.mainPickerActive) cleanupMainPicker();
    if(state.framePickerActive) stopFramePicker();
    closeSheet();
    var mask=document.createElement('div'); mask.className='sl-sheet-mask';
    var sheet=document.createElement('div'); sheet.className='sl-sheet'; sheet.setAttribute('role','dialog'); sheet.setAttribute('aria-label',title);
    var head=document.createElement('div'); head.className='sl-sheet-h';
    var tt=document.createElement('div'); tt.className='sl-sheet-title'; tt.textContent=title;
    var x=document.createElement('button'); x.type='button'; x.className='sl-sheet-x'; x.textContent='关闭'; x.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); closeSheet(); });
    head.appendChild(tt); head.appendChild(x); sheet.appendChild(head);
    var body=document.createElement('div'); body.className='sl-sheet-body'; sheet.appendChild(body);
    mask.appendChild(sheet);
    mask.addEventListener('click',function(e){ if(e.target===mask){ e.preventDefault(); closeSheet(); } });
    document.body.appendChild(mask); state.sheetEl=mask; state.sheetBuilder=builder;
    builder(body,sheet);
    renderNav();
  }

  // ------------------------------------------------------------ 内嵌浏览器
  var embedRoot=null, embedIframe=null, embedLoading=null, embedFail=null;
  function ensureEmbedDom(){
    if(embedRoot) return;
    embedRoot=document.createElement('div'); embedRoot.id='sl-embed-root'; embedRoot.className='sl-embed-root';
    embedLoading=document.createElement('div'); embedLoading.className='sl-embed-loading';
    embedLoading.innerHTML='<div class="sl-spinner"></div><div class="sl-embed-txt">正在加载页面...</div>';
    embedFail=document.createElement('div'); embedFail.className='sl-embed-fail hidden';
    embedRoot.appendChild(embedLoading); embedRoot.appendChild(embedFail);
    document.body.appendChild(embedRoot);
  }
  function setLoader(on,txt){
    try{ if(!embedLoading) return; embedLoading.classList.toggle('off',!on); if(txt){ var t=embedLoading.querySelector('.sl-embed-txt'); if(t) t.textContent=txt; } }catch(e){}
  }
  function showEmbedFail(url){
    try{
      if(!embedFail) return; embedFail.classList.remove('hidden');
      embedFail.innerHTML='';
      embedFail.appendChild(h('h3',{text:'页面加载受限'}));
      embedFail.appendChild(h('p',{text:'该站点可能禁止内嵌或代理暂时不可用。可以重试，或在外部浏览器打开。'}));
      var row=h('div',{class:'sl-input-row',style:'gap:8px;flex-wrap:wrap;justify-content:center'});
      var retry=h('button',{class:'sl-btn accent small',type:'button',text:'重试加载'}); retry.addEventListener('click',function(){ reloadEmbed(); });
      var ext=h('button',{class:'sl-btn small',type:'button',text:'外部打开'}); ext.addEventListener('click',function(){ openExternalTab(url); });
      row.appendChild(retry); row.appendChild(ext); embedFail.appendChild(row);
    }catch(e){}
  }
  function hideEmbedFail(){ try{ if(embedFail){ embedFail.classList.add('hidden'); embedFail.innerHTML=''; } }catch(e){} }
  function openExternalTab(url){ try{ if(NATIVE_OPEN) NATIVE_OPEN(url,'_blank','noopener,noreferrer'); else location.href=url; }catch(e){ location.href=url; } }

  function buildEmbedHtml(html, url){
    var cfg={mask:state.compactMask|0, selectors:getSiteRules(url), toolsUrl:FRAME_TOOLS_URL};
    var cfgJson=JSON.stringify(cfg).replace(/</g,'\\u003c').replace(/>/g,'\\u003e');
    var inject='<base href="'+esc(url)+'"><meta name="referrer" content="no-referrer"><script>window.__SL_FRAME_CFG__='+cfgJson+';<\/script><script src="'+FRAME_TOOLS_URL+'"><\/script>';
    var out=String(html||'');
    out=out.replace(/<base\b[^>]*>/gi,'');
    out=out.replace(/<meta\b[^>]*http-equiv\s*=\s*["']?content-security-policy["']?[^>]*>/gi,'');
    if(/<head[^>]*>/i.test(out)) out=out.replace(/<head([^>]*)>/i,'<head$1>'+inject);
    else if(/<html[^>]*>/i.test(out)) out=out.replace(/<html([^>]*)>/i,'<html$1><head>'+inject+'</head>');
    else out=inject+out;
    return out;
  }
  function textToReaderHtml(md, url){
    var title=esc(hostOf(url));
    var body=String(md||'').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;');
    body=body.replace(/\[([^\]]+)\]\((https?:\/\/[^)\s]+)\)/g,'<a href="$2">$1</a>');
    body=body.replace(/^#{1,3}\s*(.+)$/gm,'<strong style="font-size:1.05em">$1</strong>');
    return '<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>'+title+'</title><style>body{margin:0;background:#f7f5f0;color:#1e1b2e;font-family:system-ui,-apple-system,"PingFang SC",Arial,sans-serif;padding:16px 15px 44px;line-height:1.72;font-size:15px}pre{white-space:pre-wrap;word-break:break-word;font:inherit;margin:0}.tip{background:#fff4d6;border:1px solid #f1cf7a;color:#66470b;border-radius:10px;padding:8px 10px;margin-bottom:12px;font-size:12px;line-height:1.5}a{color:#6d28d9}</style></head><body><div class="tip">已通过阅读代理载入，跨域受限时仍可查看正文。</div><pre>'+body+'</pre></body></html>';
  }

  async function fetchWithTimeout(url, opts, ms){
    var ctl=new AbortController(); var tid=setTimeout(function(){ try{ ctl.abort(); }catch(e){} }, ms||7000);
    try{ var o=Object.assign({},opts||{},{signal:ctl.signal,redirect:'follow'}); return await fetch(url,o); }
    finally{ clearTimeout(tid); }
  }
  function proxyCandidates(url){
    return [
      {url:'https://api.allorigins.win/raw?url='+encodeURIComponent(url),type:'raw'},
      {url:'https://api.codetabs.com/v1/proxy/?quest='+encodeURIComponent(url),type:'raw'},
      {url:'https://corsproxy.io/?url='+encodeURIComponent(url),type:'raw'},
      {url:'https://api.allorigins.win/get?url='+encodeURIComponent(url),type:'json'}
    ];
  }
  async function fetchViaProxies(url, ms){
    var list=proxyCandidates(url);
    return await new Promise(function(resolve,reject){
      var left=list.length, done=false;
      var timer=setTimeout(function(){ if(!done){ done=true; reject(new Error('proxy timeout')); } }, ms||7500);
      list.forEach(function(p){
        fetchWithTimeout(p.url,{headers:{'Accept':'text/html,application/json,text/plain,*/*'}}, Math.min(ms||7500,6500)).then(async function(r){
          if(!r.ok) throw new Error('http '+r.status);
          var text=await r.text();
          if(p.type==='json'){ try{ var j=JSON.parse(text); if(j&&typeof j.contents==='string') text=j.contents; }catch(e){} }
          if(!text || text.length<60) throw new Error('empty');
          return text;
        }).then(function(text){ if(done) return; done=true; clearTimeout(timer); resolve(text); }).catch(function(){ left--; if(left<=0 && !done){ done=true; clearTimeout(timer); reject(new Error('all proxies failed')); } });
      });
    });
  }
  async function fetchDirect(url,opts){
    var r=await fetchWithTimeout(url,opts,9000);
    if(!r.ok) throw new Error('http '+r.status);
    return await r.text();
  }
  async function fetchPageHtml(url){
    // 1) 直连（APK 内 window.fetch 已被原生 CORS 桥接管，跨域可直通；同源也直通）
    try{
      var html=await fetchDirect(url,{headers:{'Accept':'text/html,application/xhtml+xml,text/plain,*/*'}});
      if(html && html.length>40) return {html:html,mode:IS_APP?'native':'direct'};
    }catch(e){}
    // 2) CORS 公共代理并发竞速
    try{
      var h2=await fetchViaProxies(url,7500);
      if(h2 && h2.length>40) return {html:h2,mode:'proxy'};
    }catch(e){}
    // 3) 阅读代理兜底（至少保证能看正文）
    try{
      var md=await fetchDirect('https://r.jina.ai/'+url,{headers:{'Accept':'text/plain'}});
      if(md && md.length>60) return {html:textToReaderHtml(md,url),mode:'reader'};
    }catch(e){}
    return null;
  }
  async function fetchAny(url, opts){
    opts=opts||{};
    try{
      var r=await fetchWithTimeout(url,{method:opts.method||'GET',headers:opts.headers||{},body:opts.body||undefined},9000);
      var text=await r.text();
      return {ok:true,status:r.status,statusText:r.statusText,headers:{'content-type':r.headers.get('content-type')||'text/plain;charset=utf-8'},body:text};
    }catch(e){}
    var ms=opts.method&&opts.method!=='GET'?null:7500;
    if(ms){
      try{
        var client=null;
        var list=proxyCandidates(url);
        // 并发，直接返回第一份成功响应
        var res=await Promise.any(list.map(async function(p){
          var r=await fetchWithTimeout(p.url,{headers:{'Accept':'*/*'}},6500);
          if(!r.ok) throw new Error('http '+r.status);
          var t=await r.text();
          if(p.type==='json'){ try{ var j=JSON.parse(t); if(j&&typeof j.contents==='string') t=j.contents; }catch(e){} }
          return {ok:true,status:200,statusText:'OK',headers:{'content-type':'text/plain;charset=utf-8'},body:t};
        }));
        if(res) return res;
      }catch(e){}
    }
    return {ok:false,error:'CORS blocked'};
  }

  function setFrameAttrs(iframe, external, srcdoc){
    if(external){
      iframe.setAttribute('sandbox','allow-scripts allow-forms allow-modals allow-downloads allow-popups');
    }else{
      iframe.removeAttribute('sandbox');
    }
    iframe.setAttribute('allow','autoplay; fullscreen; encrypted-media; picture-in-picture; clipboard-read; clipboard-write');
    iframe.setAttribute('referrerpolicy','no-referrer');
    iframe.setAttribute('title','内嵌网页');
  }
  function injectFrameTools(iframe,url){
    try{
      var doc=iframe.contentDocument, win=iframe.contentWindow;
      if(!doc||!win) return false;
      if(win.__SL_FRAME_TOOLS__) return true;
      win.__SL_FRAME_CFG__={mask:state.compactMask|0,selectors:getSiteRules(url)};
      var sc=doc.createElement('script'); sc.src=FRAME_TOOLS_URL+'&t='+Date.now();
      (doc.head||doc.documentElement).appendChild(sc);
      return true;
    }catch(e){ return false; }
  }
  function showEmbed(url){
    var target=absUrl(url); if(!target){ toast('网址无效'); return; }
    if(isHomeUrl(target)){ goHome(); return; }
    var u; try{ u=new URL(target); }catch(e){ toast('网址无效'); return; }
    try{
      var siteLayer=document.querySelector('.layer[data-layer="search"]');
      if(siteLayer){ var closeSite=siteLayer.querySelector('.panel__close'); if(closeSite) closeSite.click(); }
    }catch(e){}
    ensureEmbedDom(); closeSheet(); hideEmbedFail();
    try{ document.body.classList.remove('sl-site-modal'); }catch(e){}
    var same=u.origin===location.origin;
    var token=Date.now()+Math.random();
    state.embed={url:target,sameOrigin:same,token:token,hasTools:false,iframe:null};
    try{ if(embedIframe && embedIframe.parentNode) embedIframe.parentNode.removeChild(embedIframe); }catch(e){}
    embedIframe=document.createElement('iframe'); embedIframe.id='sl-embed-frame';
    if(same){
      // 同源页面直接内嵌，加载后注入工具脚本
      setFrameAttrs(embedIframe,false,false);
      embedIframe.addEventListener('load',function(){
        if(!state.embed || state.embed.token!==token) return;
        var ok=injectFrameTools(embedIframe,target);
        state.embed.hasTools=!!ok; setLoader(false); hideEmbedFail();
      });
      embedIframe.src=target;
    }else{
      // 外部网站：先走跨域桥/代理取 HTML 改写为 srcdoc，避免 X-Frame-Options / CSP 限制；失败再退回直连 iframe
      setLoader(true,'正在加载页面...'); hideEmbedFail();
      (async function(){
        var got=await Promise.race([fetchPageHtml(target), new Promise(function(r){ setTimeout(function(){ r(null); },8500); })]);
        if(!state.embed || state.embed.token!==token) return;
        if(got && got.html){
          setFrameAttrs(embedIframe,true,true);
          var docHtml=buildEmbedHtml(got.html,target);
          embedIframe.addEventListener('load',function(){
            if(!state.embed || state.embed.token!==token) return;
            state.embed.hasTools=true; setLoader(false); hideEmbedFail();
          },{once:true});
          embedIframe.srcdoc=docHtml;
        }else{
          // 直连兜底：若站点允许被 iframe 嵌入也能显示
          setFrameAttrs(embedIframe,true,false);
          var loaded=false;
          embedIframe.addEventListener('load',function(){ if(!state.embed||state.embed.token!==token) return; loaded=true; state.embed.hasTools=false; setLoader(false); },{once:true});
          embedIframe.src=target;
          setTimeout(function(){ if(state.embed && state.embed.token===token && !loaded){ setLoader(false); showEmbedFail(target); } }, 7000);
        }
      })();
    }
    embedRoot.insertBefore(embedIframe,embedFail);
    embedRoot.classList.add('on');
    document.body.classList.add('sl-embed-open');
    state.embed.iframe=embedIframe;
    renderNav();
  }
  function hideEmbed(){
    if(embedRoot) embedRoot.classList.remove('on');
    document.body.classList.remove('sl-embed-open');
    try{ if(embedIframe){ embedIframe.src='about:blank'; embedIframe.removeAttribute('srcdoc'); if(embedIframe.parentNode) embedIframe.parentNode.removeChild(embedIframe); } }catch(e){}
    embedIframe=null; state.embed=null; state.framePickerActive=false; hideEmbedFail(); setLoader(false); renderNav();
  }
  function reloadEmbed(){
    var tab=activeEmbedTab(); if(!tab){ location.reload(); return; }
    showEmbed(tab.url);
  }
  function goHome(){
    closeSheet(); hideEmbed();
    var ht=homeTab(); state.activeId=ht.id; saveTabs();
    if(state.mainPickerActive) cleanupMainPicker();
    try{ window.scrollTo(0,0); }catch(e){}
    renderNav();
  }
  function openUrl(raw,opt){
    opt=opt||{}; var url=absUrl(raw); if(!url){ toast('网址无效'); return; }
    if(isHomeUrl(url)){ goHome(); return; }
    closeSheet();
    var tab=opt.reuseActive?activeEmbedTab():null;
    if(!tab){
      tab={id:uid(),home:false,title:hostOf(url),url:url,history:[url],hi:0};
      state.tabs.push(tab);
    }else{
      tab.history=tab.history.slice(0,tab.hi+1); tab.history.push(url); tab.hi=tab.history.length-1; tab.url=url;
      if(!tab.title || tab.title===hostOf(tab.history[tab.hi-1]||'')) tab.title=hostOf(url);
    }
    state.activeId=tab.id; saveTabs(); showEmbed(url);
  }
  function navigateActiveTo(url){
    var url2=absUrl(url); if(!url2) return;
    if(isHomeUrl(url2)){ goHome(); return; }
    var tab=activeEmbedTab(); if(!tab){ openUrl(url2); return; }
    tab.history=tab.history.slice(0,tab.hi+1); tab.history.push(url2); tab.hi=tab.history.length-1; tab.url=url2; tab.title=hostOf(url2);
    saveTabs(); showEmbed(url2);
  }
  function goBackTab(){
    var tab=activeEmbedTab(); if(!tab||tab.hi<=0){ toast('没有上一页了'); return; }
    tab.hi--; tab.url=tab.history[tab.hi]; saveTabs(); closeSheet(); showEmbed(tab.url);
  }
  function goForwardTab(){
    var tab=activeEmbedTab(); if(!tab||tab.hi>=tab.history.length-1){ toast('没有下一页了'); return; }
    tab.hi++; tab.url=tab.history[tab.hi]; saveTabs(); closeSheet(); showEmbed(tab.url);
  }
  function updateTabTitle(title,url){
    var tab=activeEmbedTab(); if(!tab) return;
    if(title && title.trim()){ tab.title=title.trim().slice(0,80); saveTabs(); }
  }
  function sendFrameCmd(cmd,data){
    try{ if(state.embed && state.embed.iframe && state.embed.iframe.contentWindow){ state.embed.iframe.contentWindow.postMessage({__sl:true,type:'sl-frame-msg',cmd:cmd,data:data||{}},'*'); return true; } }catch(e){}
    return false;
  }
  function stopFramePicker(){ state.framePickerActive=false; sendFrameCmd('pick-stop',{}); }
  function currentBottomOffset(){
    var hidden=IS_APP||state.fullscreen||state.navHidden;
    return hidden?12:14;
  }
  function frameNavBottom(){ return IS_APP||state.fullscreen||state.navHidden?10:64+22; }

  // ------------------------------------------------------------ 跨 frame 消息
  window.addEventListener('message',function(ev){
    var d=ev.data; if(!d||d.__sl!==true) return;
    var a=d.data||{};
    if(!state.embed) return;
    try{ if(ev.source && state.embed.iframe && ev.source!==state.embed.iframe.contentWindow) return; }catch(e){}
    switch(d.type){
      case 'sl-frame-ready':
        setLoader(false); hideEmbedFail(); break;
      case 'sl-frame-title':
        updateTabTitle(a.title,a.url); break;
      case 'sl-frame-nav':
        navigateActiveTo(a.url); break;
      case 'sl-frame-toast':
        if(a.msg) toast(a.msg); break;
      case 'sl-frame-block-save':
        saveEmbedBlocks(a.selectors||[]);
        state.framePickerActive=false;
        toast('已屏蔽 '+(a.count||0)+' 个元素 · 已保存'); break;
      case 'sl-frame-open-manager':
        state.framePickerActive=false; openManagerSheet(); break;
      case 'sl-frame-picker-state':
        state.framePickerActive=!!a.active; break;
      case 'sl-frame-fetch':
        (async function(){
          var res=await fetchAny(a.url,{method:a.method,headers:a.headers,body:a.body});
          try{ if(state.embed && state.embed.iframe && state.embed.iframe.contentWindow){ state.embed.iframe.contentWindow.postMessage({__sl:true,type:'sl-frame-fetch-res',data:{id:a.id,ok:res.ok!==false,status:res.status||200,statusText:res.statusText||'OK',headers:res.headers||{},body:res.body||'',error:res.error||''}},'*'); } }catch(e){}
        })(); break;
    }
  });

  // ------------------------------------------------------------ 收藏
  function favExists(url){ return state.favorites.some(function(f){ return f.url===url; }); }
  function addFav(url,title){
    var u=absUrl(url); if(!u){ toast('当前没有可收藏的页面'); return; }
    if(isHomeUrl(u)){ toast('首页已在导航中'); return; }
    if(favExists(u)){ toast('已经收藏过了'); return; }
    state.favorites.unshift({id:uid(),title:(title||hostOf(u)).slice(0,60),url:u}); saveFavs(); toast('已加入收藏');
  }
  function addFavoriteCurrent(){
    var tab=activeEmbedTab(); if(!tab){ toast('打开内嵌网页后再收藏'); return; }
    addFav(tab.url,tab.title); renderSheetIfOpen();
  }
  function openFavSheet(){
    openSheet('收藏',function(body){
      var top=h('div',{style:'margin-bottom:10px'});
      var add=h('button',{class:'sl-btn accent',type:'button',style:'width:100%',text:'收藏当前页'});
      add.addEventListener('click',addFavoriteCurrent); top.appendChild(add); body.appendChild(top);
      if(!state.favorites.length){ body.appendChild(h('div',{class:'sl-empty',text:'还没有收藏，打开网页后点这里收藏'})); return; }
      var list=h('div',{class:'sl-list'});
      state.favorites.forEach(function(f){
        var item=h('div',{class:'sl-item'});
        var main=h('div',{class:'sl-item-main'});
        main.appendChild(h('div',{class:'sl-item-title',text:f.title||hostOf(f.url)}));
        main.appendChild(h('div',{class:'sl-item-url',text:f.url}));
        main.addEventListener('click',function(){ if(isHomeUrl(f.url)) goHome(); else { closeSheet(); openUrl(f.url,{newTab:true}); } });
        var btns=h('div',{class:'sl-item-btns'});
        var del=h('button',{class:'sl-chip danger',type:'button',text:'移除'}); del.addEventListener('click',function(e){ e.stopPropagation(); state.favorites=state.favorites.filter(function(x){return x.id!==f.id;}); saveFavs(); openFavSheet(); });
        btns.appendChild(del); item.appendChild(main); item.appendChild(btns); list.appendChild(item);
      });
      body.appendChild(list);
    });
  }

  // ------------------------------------------------------------ 标签页
  function openTabFromInput(raw){
    var u=normalizeUrl(raw); if(!u){ toast('请输入正确网址'); return; }
    if(isHomeUrl(u)){ goHome(); return; }
    var tab={id:uid(),home:false,title:hostOf(u),url:u,history:[u],hi:0}; state.tabs.push(tab); state.activeId=tab.id; saveTabs(); showEmbed(u);
  }
  function openTabSheet(){
    openSheet('标签页',function(body){
      var inputRow=h('div',{class:'sl-input-row'});
      var inp=h('input',{class:'sl-input',type:'url',placeholder:'输入网址，例如 example.com',autocomplete:'off',spellcheck:'false'});
      var go=h('button',{class:'sl-btn accent',type:'button',style:'min-width:68px',text:'新标签'});
      function submit(){ var v=inp.value.trim(); if(!v) return; openTabFromInput(v); }
      go.addEventListener('click',submit); inp.addEventListener('keydown',function(e){ if(e.key==='Enter') submit(); });
      inputRow.appendChild(inp); inputRow.appendChild(go);
      body.appendChild(inputRow);
      body.appendChild(h('div',{class:'sl-sheet-sub',style:'margin-top:8px',text:'点卡片切换，关闭后页面仍保留在列表里'}));
      var list=h('div',{class:'sl-list'});
      state.tabs.forEach(function(t){
        var item=h('div',{class:'sl-item'+(t.id===state.activeId?' active':'')});
        var main=h('div',{class:'sl-item-main'});
        main.appendChild(h('div',{class:'sl-item-title',text:t.home?'首页':(t.title||hostOf(t.url))}));
        main.appendChild(h('div',{class:'sl-item-url',text:t.home?'巳泷资源库主页':t.url}));
        main.addEventListener('click',function(){
          closeSheet();
          if(state.mainPickerActive) cleanupMainPicker();
          state.activeId=t.id; saveTabs();
          if(t.home){ hideEmbed(); window.scrollTo(0,0); renderNav(); }
          else { showEmbed(t.url); }
        });
        item.appendChild(main);
        var btns=h('div',{class:'sl-item-btns'});
        if(!t.home){
          var close=h('button',{class:'sl-chip danger',type:'button',text:'关闭'});
          close.addEventListener('click',function(e){
            e.stopPropagation();
            var wasActive=t.id===state.activeId;
            state.tabs=state.tabs.filter(function(x){return x.id!==t.id;});
            saveTabs();
            if(wasActive){
              var next=state.tabs[state.tabs.length-1]; state.activeId=next.id;
              if(next.home){ hideEmbed(); } else showEmbed(next.url);
            }
            openTabSheet();
          });
          btns.appendChild(close);
        }
        item.appendChild(btns); list.appendChild(item);
      });
      body.appendChild(list);
    });
  }
  function switchActiveById(id){
    var t=state.tabs.find(function(x){return x.id===id;}); if(!t) return;
    state.activeId=id; saveTabs(); closeSheet();
    if(t.home){ hideEmbed(); window.scrollTo(0,0); renderNav(); }
    else showEmbed(t.url);
  }

  // ------------------------------------------------------------ 元素屏蔽（主页）
  var blockStyleEl=null;
  function ensureMainBlockStyle(){
    if(blockStyleEl) return blockStyleEl;
    blockStyleEl=document.getElementById('sl-web-block-css')||document.createElement('style'); blockStyleEl.id='sl-web-block-css'; (document.head||document.documentElement).appendChild(blockStyleEl); return blockStyleEl;
  }
  function getMainRules(){ return (state.blocks[mainRuleKey()]||[]).slice(); }
  function getSiteRules(url){ var k=siteRuleKey(url); return ((state.siteBlocks[k]||[]).slice()); }
  function saveEmbedBlocks(selectors){
    var tab=activeEmbedTab(); if(!tab) return;
    var k=siteRuleKey(tab.url); state.siteBlocks[k]=selectors.slice(); saveSiteBlocks();
  }
  function isAppUi(el){
    try{ return !!(el && el.closest && el.closest('.sl-app-nav,.sl-sheet-mask,#sl-embed-root,#sl-web-jm-bar,#sl-web-picker-host,#sl-fs-exit,#sl-web-toast,.slwp-bar-host')); }catch(e){ return false; }
  }
  function applyMainBlockRules(){
    var rules=getMainRules(); var st=ensureMainBlockStyle();
    st.textContent=rules.map(function(s){ return s+'{display:none!important}'; }).join('\n');
    for(var i=0;i<rules.length;i++){
      try{
        var nodes=document.querySelectorAll(rules[i]);
        for(var j=0;j<nodes.length;j++){
          var el=nodes[j]; if(!el || isAppUi(el)) continue;
          if(el && el.parentNode) el.parentNode.removeChild(el);
        }
      }catch(e){}
    }
  }
  function applyMainBlocksImmediate(extra){
    var key=mainRuleKey(); var merged=(state.blocks[key]||[]).slice();
    for(var i=0;i<extra.length;i++){ if(merged.indexOf(extra[i])<0) merged.push(extra[i]); }
    state.blocks[key]=merged; saveBlocks();
    applyMainBlockRules();
  }
  function addSiteRulesFromPicker(selectors){
    var tab=activeEmbedTab(); if(!tab) return;
    var k=siteRuleKey(tab.url); var merged=(state.siteBlocks[k]||[]).slice();
    for(var i=0;i<selectors.length;i++){ if(merged.indexOf(selectors[i])<0) merged.push(selectors[i]); }
    state.siteBlocks[k]=merged; saveSiteBlocks();
  }
  function startBlockForCurrent(){
    closeSheet();
    if(state.embed){
      if(state.embed.hasTools){ state.framePickerActive=true; sendFrameCmd('pick-start',{bottomOffset:12}); }
      else toast('这个站点禁止脚本注入，可改用精简模式');
      return;
    }
    startMainPicker();
  }
  // 主页选择器
  var mp={active:false,multi:true,parentFirst:true,picked:[],host:null,sh:null,modeBtn:null,pfBtn:null,countEl:null,okBtn:null,parentBtn:null,hl:null,liveFrame:null,fxRoot:null,fxRaf:0,lastPick:0,lpTimer:null,downEl:null,sx:0,sy:0,suppressUntil:0};
  function mpInUi(target,ev){
    try{
      if(ev&&ev.composedPath){ var p=ev.composedPath(); for(var i=0;i<p.length;i++){ if(p[i]===mp.host || (p[i].classList && (p[i].classList.contains('sl-app-nav')||p[i].classList.contains('sl-sheet-mask')||p[i].id==='sl-fs-exit'||p[i].id==='sl-web-jm-bar'))) return true; } }
      if(!target) return false;
      return !!(target.closest && target.closest('#sl-web-picker-host,.sl-app-nav,.sl-sheet-mask,#sl-fs-exit,#sl-web-jm-bar,#sl-web-toast'));
    }catch(e){ return false; }
  }
  function mpEnsureFxRoot(){
    try{
      if(mp.fxRoot && mp.fxRoot.parentNode) return mp.fxRoot;
      var r=document.createElement('div'); r.id='sl-web-pick-fx';
      r.style.cssText='all:initial!important;position:fixed!important;left:0!important;top:0!important;width:100vw!important;height:100vh!important;pointer-events:none!important;z-index:2147483644!important;overflow:hidden!important;';
      (document.documentElement||document.body).appendChild(r); mp.fxRoot=r;
      if(!mp.fxRaf) mp.fxRaf=requestAnimationFrame(mpTickFx);
      return r;
    }catch(e){ return null; }
  }
  function mpMakeFrame(el, selected){
    try{
      var root=mpEnsureFxRoot(); if(!root) return null;
      var f=document.createElement('div'); var radius='0px';
      try{ var cs=window.getComputedStyle(el); if(cs&&cs.borderRadius) radius=cs.borderRadius; }catch(e){}
      if(selected){
        f.style.cssText='position:fixed!important;left:0;top:0;box-sizing:border-box!important;pointer-events:none!important;border:3px solid #c4b5fd!important;border-radius:'+radius+'!important;box-shadow:0 0 0 1px rgba(237,233,254,.9),0 0 0 4px rgba(124,58,237,.42),0 0 20px rgba(167,139,250,.68)!important;background:rgba(167,139,250,.07)!important;backdrop-filter:blur(3px) saturate(1.15)!important;-webkit-backdrop-filter:blur(3px) saturate(1.15)!important;will-change:transform,width,height!important;z-index:2!important;';
      }else{
        f.style.cssText='position:fixed!important;left:0;top:0;box-sizing:border-box!important;pointer-events:none!important;border:2px dashed #fbbf24!important;border-radius:'+radius+'!important;box-shadow:0 0 0 1px rgba(0,0,0,.35),0 0 12px rgba(251,191,36,.45)!important;background:rgba(251,191,36,.04)!important;backdrop-filter:blur(1.5px)!important;-webkit-backdrop-filter:blur(1.5px)!important;will-change:transform,width,height!important;z-index:1!important;';
      }
      root.appendChild(f); return f;
    }catch(e){ return null; }
  }
  function mpPositionFrame(f, el){
    try{
      if(!f||!el) return;
      if(!document.documentElement.contains(el)){ f.style.display='none'; return; }
      var r=el.getBoundingClientRect();
      var vw=window.innerWidth||document.documentElement.clientWidth||0, vh=window.innerHeight||document.documentElement.clientHeight||0;
      if(r.width<1||r.height<1||r.bottom<0||r.right<0||r.top>vh||r.left>vw){ f.style.display='none'; return; }
      f.style.display='block';
      f.style.transform='translate3d('+r.left+'px,'+r.top+'px,0)';
      f.style.width=r.width+'px'; f.style.height=r.height+'px';
    }catch(e){}
  }
  function mpTickFx(){
    mp.fxRaf=0;
    try{
      if(!mp.active) return;
      for(var i=0;i<mp.picked.length;i++){
        var it=mp.picked[i];
        if(it && it.el && it.el.__slwFrame) mpPositionFrame(it.el.__slwFrame, it.el);
      }
      if(mp.hl && mp.liveFrame) mpPositionFrame(mp.liveFrame, mp.hl);
      if(mp.active) mp.fxRaf=requestAnimationFrame(mpTickFx);
    }catch(e){}
  }
  function mpRemoveFrame(el){
    try{ if(el && el.__slwFrame){ if(el.__slwFrame.parentNode) el.__slwFrame.parentNode.removeChild(el.__slwFrame); el.__slwFrame=null; } }catch(e){}
  }
  function mpMark(el,on){
    try{
      if(!el) return;
      if(on){
        if(!el.__slwFrame) el.__slwFrame=mpMakeFrame(el,true);
        el.__slwChosen=true;
        if(el.__slwFrame) mpPositionFrame(el.__slwFrame, el);
      }else{
        mpRemoveFrame(el); el.__slwChosen=false;
      }
    }catch(e){}
  }
  function mpClearHl(){
    try{
      mp.hl=null;
      if(mp.liveFrame && mp.liveFrame.parentNode) mp.liveFrame.parentNode.removeChild(mp.liveFrame);
      mp.liveFrame=null;
    }catch(e){}
  }
  function mpLiveHl(el){
    try{
      if(mp.hl===el) return;
      mpClearHl();
      if(!el||el.nodeType!==1||el.__slwChosen) return;
      mp.hl=el; mp.liveFrame=mpMakeFrame(el,false);
      if(mp.liveFrame) mpPositionFrame(mp.liveFrame, el);
    }catch(e){}
  }
  function mpClearPicked(){ for(var i=0;i<mp.picked.length;i++){ try{ mpMark(mp.picked[i].el,false); }catch(e){} } mp.picked=[]; }
  function mpCollectColors(el){
    var out=[];
    function add(c){
      try{
        if(!c) return; c=String(c).replace(/\s+/g,' ').trim();
        if(!c || c==='transparent' || /rgba?\(\s*0\s*,\s*0\s*,\s*0\s*,\s*0\s*\)/i.test(c)) return;
        if(out.indexOf(c)<0) out.push(c);
      }catch(e){}
    }
    try{
      var list=[el];
      try{ var subs=el.querySelectorAll('*'); for(var k=0;k<subs.length&&k<70;k++) list.push(subs[k]); }catch(e){}
      for(var i=0;i<list.length;i++){
        try{
          var cs=window.getComputedStyle(list[i]); if(!cs) continue;
          add(cs.backgroundColor); add(cs.color); add(cs.borderTopColor); add(cs.borderBottomColor);
          var bi=cs.backgroundImage;
          if(bi&&bi!=='none'){ var mm=bi.match(/rgba?\([^)]+\)|#[0-9a-fA-F]{3,8}/g); if(mm) for(var j=0;j<mm.length;j++) add(mm[j]); }
          if(out.length>=12) break;
        }catch(e){}
      }
    }catch(e){}
    if(!out.length) out=['#a78bfa','#7c3aed','#ede9fe','#ffffff'];
    return out.slice(0,12);
  }
  function mpStartDissolve(items){
    try{
      if(!items||!items.length) return;
      var vw=window.innerWidth||document.documentElement.clientWidth||0, vh=window.innerHeight||document.documentElement.clientHeight||0;
      if(vw<10||vh<10) return;
      var dpr=Math.min(2, window.devicePixelRatio||1);
      var cv=document.createElement('canvas'); cv.id='sl-web-dissolve-canvas';
      cv.width=Math.floor(vw*dpr); cv.height=Math.floor(vh*dpr);
      cv.style.cssText='all:initial!important;position:fixed!important;left:0!important;top:0!important;width:100vw!important;height:100vh!important;pointer-events:none!important;z-index:2147483645!important;';
      (document.documentElement||document.body).appendChild(cv);
      var ctx=cv.getContext('2d'); if(!ctx){ if(cv.parentNode) cv.parentNode.removeChild(cv); return; }
      ctx.scale(dpr,dpr);
      var parts=[];
      for(var i=0;i<items.length;i++){
        var it=items[i], r=it.rect; if(!r||r.width<2||r.height<2) continue;
        var area=Math.min(140000, Math.max(1, r.width*r.height));
        var n=Math.round(area/520); if(n<55) n=55; if(n>260) n=260;
        var cols=it.colors&&it.colors.length?it.colors:['#a78bfa','#7c3aed','#ede9fe','#ffffff'];
        var cx=r.left+r.width/2, cy=r.top+r.height/2;
        for(var k=0;k<n && parts.length<900;k++){
          var px=r.left+Math.random()*r.width, py=r.top+Math.random()*r.height;
          var dx=px-cx, dy=py-cy; var len=Math.sqrt(dx*dx+dy*dy)||1; var sp=0.35+Math.random()*1.7;
          parts.push({x:px,y:py,vx:dx/len*sp+(Math.random()-.5)*0.9,vy:dy/len*sp*0.6-(0.35+Math.random()*1.25),g:0.012+Math.random()*0.025,size:1.6+Math.random()*4.2,color:cols[(Math.random()*cols.length)|0],life:0.45+Math.random()*0.5,age:0,wob:Math.random()*6.28});
        }
      }
      if(!parts.length){ if(cv.parentNode) cv.parentNode.removeChild(cv); return; }
      var t0=(window.performance&&performance.now)?performance.now():Date.now(), last=t0;
      function frame(now){
        try{
          var ts=(now&&now>0)?now:((window.performance&&performance.now)?performance.now():Date.now());
          var dt=Math.max(0.3, Math.min(2.2, (ts-last)/16.67)); last=ts;
          var elapsed=(ts-t0)/1000; ctx.clearRect(0,0,vw,vh); var alive=false;
          for(var i=0;i<parts.length;i++){
            var p=parts[i]; if(p.age>=p.life) continue; alive=true;
            p.age+=dt/60; p.vy+=p.g*dt; p.vx*=0.988;
            p.x+=(p.vx+Math.sin(elapsed*8+p.wob)*0.35)*dt; p.y+=p.vy*dt; p.vy-=0.018*dt;
            var k=Math.max(0,1-p.age/p.life), alpha=Math.pow(k,1.15), rad=Math.max(0.6,p.size*(0.55+0.45*k));
            ctx.globalAlpha=alpha*0.92; ctx.fillStyle=p.color; ctx.beginPath(); ctx.arc(p.x,p.y,rad,0,6.28318); ctx.fill();
            if(p.size>3.2){ ctx.globalAlpha=alpha*0.28; ctx.beginPath(); ctx.arc(p.x,p.y,rad*2.1,0,6.28318); ctx.fill(); }
          }
          ctx.globalAlpha=1;
          if(alive||elapsed<0.25) requestAnimationFrame(frame);
          else { try{ if(cv.parentNode) cv.parentNode.removeChild(cv); }catch(e){} }
        }catch(e){ try{ if(cv.parentNode) cv.parentNode.removeChild(cv); }catch(e2){} }
      }
      requestAnimationFrame(frame);
    }catch(e){}
  }
  function mpSelector(el){
    try{
      if(!el||el.nodeType!==1) return '';
      var tag=(el.tagName||'').toLowerCase(); if(tag==='html') return 'html'; if(tag==='body') return 'body';
      if(el.id && /^[A-Za-z][A-Za-z0-9_-]{0,60}$/.test(el.id) && el.id!=='sl-web-picker-host'){
        try{ if(document.querySelectorAll('#'+el.id).length===1) return '#'+el.id; }catch(e){}
      }
      var parts=[],cur=el,depth=0;
      while(cur&&cur.nodeType===1&&depth<22){
        if(cur===document.body){ parts.unshift('body'); break; }
        if(cur===document.documentElement){ parts.unshift('html'); break; }
        var tg=(cur.tagName||'').toLowerCase(); if(!tg) break;
        if(cur.id && /^[A-Za-z][A-Za-z0-9_-]{0,60}$/.test(cur.id)){
          try{ if(document.querySelectorAll('#'+cur.id).length===1){ parts.unshift('#'+cur.id); break; } }catch(e){}
        }
        var p=cur.parentNode, idx=1, cnt=0;
        if(p&&p.children){ for(var i=0;i<p.children.length;i++){ if(p.children[i].tagName===cur.tagName){ cnt++; if(p.children[i]===cur) idx=cnt; } } }
        parts.unshift(cnt>1?(tg+':nth-of-type('+idx+')'):tg); cur=p; depth++;
      }
      var sel=parts.join(' > ');
      try{ if(sel&&document.querySelectorAll(sel).length>0) return sel; }catch(e){}
      return sel;
    }catch(e){ return ''; }
  }
  function mpTarget(el){
    try{
      if(el.nodeType===3) el=el.parentNode; if(!el||el.nodeType!==1) return null;
      if(mp.parentFirst){ var p=el.parentElement; if(p && p!==document.body && p!==document.documentElement && !isAppUi(p)) return p; }
    }catch(e){}
    return el;
  }
  function mpToast(msg){
    try{ if(!mp.sh) return; var old=mp.sh.querySelector('.slwp-toast'); if(old&&old.parentNode) old.parentNode.removeChild(old); var t=document.createElement('div'); t.className='slwp-toast'; t.textContent=msg; mp.sh.appendChild(t); setTimeout(function(){ try{ if(t.parentNode) t.parentNode.removeChild(t); }catch(e){} },1800); }catch(e){}
  }
  function mpRender(){
    try{
      var live=[]; for(var i=0;i<mp.picked.length;i++){ var it=mp.picked[i]; if(it&&it.el&&document.documentElement.contains(it.el)) live.push(it); } mp.picked=live;
      if(mp.modeBtn){ mp.modeBtn.textContent=mp.multi?'多选模式：已开启':'单选模式：已开启'; mp.modeBtn.setAttribute('data-on','1'); }
      if(mp.pfBtn){ mp.pfBtn.textContent=mp.parentFirst?'父级优先：开':'父级优先：关'; mp.pfBtn.setAttribute('data-on',mp.parentFirst?'1':'0'); }
      if(mp.countEl) mp.countEl.textContent='已选 '+mp.picked.length+' 个 · 不限数量';
      if(mp.okBtn){ mp.okBtn.textContent='确认屏蔽 ('+mp.picked.length+')'; mp.okBtn.setAttribute('data-empty',mp.picked.length?'0':'1'); }
      if(mp.parentBtn) mp.parentBtn.setAttribute('data-empty',mp.picked.length?'0':'1');
    }catch(e){}
  }
  function mpChoose(rawEl,fromLong){
    try{
      if(!mp.active||!rawEl) return;
      var clicked=rawEl; if(clicked.nodeType===3) clicked=clicked.parentNode;
      if(!clicked||clicked.nodeType!==1||mpInUi(clicked)) return;
      var now=Date.now(); if(!fromLong && now-mp.lastPick<180) return; mp.lastPick=now;
      var el=mpTarget(clicked); if(!el||isAppUi(el)) return;
      var sel=mpSelector(el); if(!sel){ mpToast('这个元素无法定位，请换个位置'); return; }
      try{ if(navigator.vibrate) navigator.vibrate(12); }catch(e){}
      if(!mp.multi){
        if(mp.picked.length===1 && mp.picked[0].el===el){ mpToast('已选中，点「确认屏蔽」立即生效'); return; }
        mpClearPicked(); mpMark(el,true); mp.picked=[{el:el,sel:sel}]; mpRender(); return;
      }
      var idx=-1; for(var i=0;i<mp.picked.length;i++) if(mp.picked[i].el===el){ idx=i; break; }
      if(idx>=0){ mpMark(el,false); mp.picked.splice(idx,1); mpRender(); mpToast('已取消选择，当前已选 '+mp.picked.length+' 个'); return; }
      mpMark(el,true); mp.picked.push({el:el,sel:sel}); mpRender(); mpToast('已选 '+mp.picked.length+' 个，可继续选择或确认屏蔽');
    }catch(e){}
  }
  function mpExpand(){
    try{
      mpRender(); if(!mp.picked.length){ mpToast('先点选一个元素'); return; }
      var last=mp.picked[mp.picked.length-1], p=last.el.parentElement;
      if(!p||p===document.documentElement||isAppUi(p)){ mpToast('已到最外层'); return; }
      mpMark(last.el,false); mp.picked.pop();
      var exists=false; for(var i=0;i<mp.picked.length;i++) if(mp.picked[i].el===p) exists=true;
      if(!mp.multi && !exists){ mpClearPicked(); mp.picked=[{el:p,sel:mpSelector(p)}]; mpMark(p,true); }
      else if(!exists){ mp.picked.push({el:p,sel:mpSelector(p)}); mpMark(p,true); }
      mpRender(); mpToast('已扩大到父级');
    }catch(e){}
  }
  function mpConfirm(){
    try{
      mpRender(); if(!mp.picked.length){ mpToast('请先点击要屏蔽的页面元素'); return; }
      var sels=[], blooms=[];
      for(var i=0;i<mp.picked.length;i++){
        var s=mpSelector(mp.picked[i].el)||mp.picked[i].sel;
        if(s){ sels.push(s); try{ var rr=mp.picked[i].el.getBoundingClientRect(); blooms.push({rect:{left:rr.left,top:rr.top,width:rr.width,height:rr.height},colors:mpCollectColors(mp.picked[i].el)}); }catch(e){} }
      }
      if(!sels.length){ mpToast('没有可屏蔽的元素'); return; }
      var n=sels.length;
      cleanupMainPicker();
      mpStartDissolve(blooms);
      applyMainBlocksImmediate(sels);
      toast('已屏蔽 '+n+' 个元素 · 已保存并自动补位');
    }catch(e){}
  }
  function cleanupMainPicker(){
    try{
      mp.active=false; state.mainPickerActive=false; if(mp.lpTimer){ clearTimeout(mp.lpTimer); mp.lpTimer=null; } mp.downEl=null;
      if(mp.fxRaf){ try{ cancelAnimationFrame(mp.fxRaf); }catch(e){} mp.fxRaf=0; }
      mpClearHl(); mpClearPicked();
      try{ if(mp.fxRoot&&mp.fxRoot.parentNode) mp.fxRoot.parentNode.removeChild(mp.fxRoot); }catch(e){}
      mp.fxRoot=null; mp.liveFrame=null;
      document.removeEventListener('click',mpOnClick,true);
      document.removeEventListener('touchstart',mpTouchStart,true);
      document.removeEventListener('touchmove',mpTouchMove,true);
      document.removeEventListener('touchend',mpTouchEnd,true);
      document.removeEventListener('touchcancel',mpTouchEnd,true);
      document.removeEventListener('contextmenu',mpOnContext,true);
      if(mp.host&&mp.host.parentNode) mp.host.parentNode.removeChild(mp.host);
      mp.host=null; mp.sh=null; mp.modeBtn=null; mp.pfBtn=null; mp.countEl=null; mp.okBtn=null; mp.parentBtn=null;
    }catch(e){}
  }
  function startMainPicker(){
    try{
      if(mp.active) cleanupMainPicker();
      closeSheet();
      mp.multi=true; mp.parentFirst=true; mp.picked=[]; mp.active=true; state.mainPickerActive=true;
      var host=document.createElement('div'); host.id='sl-web-picker-host'; host.className='slwp-bar-host'; mp.host=host;
      var sh=null; try{ sh=host.attachShadow?host.attachShadow({mode:'open'}):host; }catch(e){ sh=host; } mp.sh=sh;
      var hidden=IS_APP||state.fullscreen||state.navHidden; var bottom=hidden?12:84;
      var st=document.createElement('style'); st.textContent=[
        '.slwp-wrap{position:fixed;left:8px;right:8px;bottom:'+bottom+'px;pointer-events:auto;font-family:system-ui,-apple-system,"PingFang SC","Microsoft YaHei",Arial,sans-serif;color:#f5f3ff;box-sizing:border-box}',
        '.slwp-bar{background:#171024;border:1.5px solid #8b6cf0;border-radius:18px;padding:10px 11px;box-shadow:0 12px 34px rgba(0,0,0,.72),inset 0 1px 0 rgba(255,255,255,.08);box-sizing:border-box}',
        '.slwp-row{display:flex;align-items:center;gap:6px;flex-wrap:wrap}.slwp-row+.slwp-row{margin-top:8px}',
        '.slwp-title{flex:1;min-width:88px;font-size:13px;font-weight:900;color:#fff}',
        '.slwp-btn{border:1.2px solid #6a55bd;background:#261c3e;color:#f5f3ff;border-radius:10px;padding:8px 10px;font-size:11.5px;font-weight:800;white-space:nowrap;line-height:1.1;cursor:pointer;box-shadow:0 2px 7px rgba(0,0,0,.3)}',
        '.slwp-btn.small{padding:7px 9px;font-size:11px}',
        '.slwp-toggle{background:#1b1530;border-color:#58478f;color:#b9aed6}',
        '.slwp-toggle[data-on="1"]{background:linear-gradient(145deg,#a78bfa,#7c3aed 66%,#5b21b6);border-color:#ede9fe;color:#fff;box-shadow:0 4px 14px rgba(109,40,217,.68),0 0 0 1px rgba(221,214,254,.32),inset 0 1px 0 rgba(255,255,255,.3)}',
        '.slwp-go{background:linear-gradient(145deg,#b69cff,#7c3aed 58%,#5b21b6);border-color:#ede9fe;box-shadow:0 4px 16px rgba(91,33,182,.62),inset 0 1px 0 rgba(255,255,255,.3)}',
        '.slwp-btn[data-empty="1"]{opacity:.45}',
        '.slwp-count{flex:1;min-width:108px;align-self:center;font-size:10.5px;color:#b8aecb;line-height:1.35}',
        '.slwp-foot{display:flex;align-items:center;gap:6px;margin-top:8px}.slwp-foot .slwp-btn{flex:1;text-align:center}',
        '.slwp-tip{font-size:10px;line-height:1.45;color:#a99fc4;margin-top:7px}',
        '.slwp-toast{position:fixed;left:50%;bottom:'+(bottom+125)+'px;transform:translateX(-50%);max-width:88vw;background:#1d1430;border:1.5px solid #9b84f5;color:#fff;border-radius:12px;padding:8px 13px;font-size:12px;line-height:1.45;text-align:center;box-shadow:0 6px 20px rgba(0,0,0,.6);pointer-events:none;z-index:2}'
      ].join('\n'); sh.appendChild(st);
      var wrap=document.createElement('div'); wrap.className='slwp-wrap'; var bar=document.createElement('div'); bar.className='slwp-bar';
      var r1=document.createElement('div'); r1.className='slwp-row';
      r1.appendChild(h('div',{class:'slwp-title',text:'元素屏蔽'}));
      mp.modeBtn=h('button',{class:'slwp-btn small slwp-toggle',type:'button'}); mp.modeBtn.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); mp.multi=!mp.multi; if(!mp.multi&&mp.picked.length>1){ var keep=mp.picked[mp.picked.length-1]; for(var i=0;i<mp.picked.length-1;i++) mpMark(mp.picked[i].el,false); mp.picked=[keep]; } mpRender(); mpToast(mp.multi?'已切到多选：可连续点选多个元素':'已切到单选：每次只保留一个元素'); }); r1.appendChild(mp.modeBtn);
      var ex=h('button',{class:'slwp-btn small',type:'button',text:'退出'}); ex.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); cleanupMainPicker(); }); r1.appendChild(ex);
      bar.appendChild(r1);
      var r2=document.createElement('div'); r2.className='slwp-row';
      mp.countEl=h('div',{class:'slwp-count'}); r2.appendChild(mp.countEl);
      mp.pfBtn=h('button',{class:'slwp-btn small slwp-toggle',type:'button'}); mp.pfBtn.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); mp.parentFirst=!mp.parentFirst; mpRender(); mpToast(mp.parentFirst?'父级优先已开启：点选会选中所在容器':'父级优先已关闭：精确点选当前元素'); }); r2.appendChild(mp.pfBtn);
      mp.okBtn=h('button',{class:'slwp-btn slwp-go',type:'button'}); mp.okBtn.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); mpConfirm(); }); r2.appendChild(mp.okBtn);
      bar.appendChild(r2);
      var r3=document.createElement('div'); r3.className='slwp-foot';
      mp.parentBtn=h('button',{class:'slwp-btn small',type:'button',text:'↑ 扩选父级'}); mp.parentBtn.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); mpExpand(); }); r3.appendChild(mp.parentBtn);
      var mg=h('button',{class:'slwp-btn small',type:'button',text:'屏蔽管理'}); mg.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); cleanupMainPicker(); openManagerSheet(); }); r3.appendChild(mg);
      bar.appendChild(r3);
      bar.appendChild(h('div',{class:'slwp-tip',text:'确认后立即隐藏并自动补位，同时保存到本地；再次屏蔽请重新打开。'}));
      wrap.appendChild(bar); sh.appendChild(wrap); document.documentElement.appendChild(host);
      mpRender();
      document.addEventListener('click',mpOnClick,true);
      document.addEventListener('touchstart',mpTouchStart,{capture:true,passive:true});
      document.addEventListener('touchmove',mpTouchMove,{capture:true,passive:true});
      document.addEventListener('touchend',mpTouchEnd,true);
      document.addEventListener('touchcancel',mpTouchEnd,true);
      document.addEventListener('contextmenu',mpOnContext,true);
    }catch(e){}
  }
  function mpTouchStart(e){ try{ if(!mp.active||!e.touches||e.touches.length!==1||mpInUi(e.target,e)) return; mp.sx=e.touches[0].clientX; mp.sy=e.touches[0].clientY; mp.downEl=e.target; mpLiveHl(mpTarget(e.target)); if(mp.lpTimer) clearTimeout(mp.lpTimer); mp.lpTimer=setTimeout(function(){ mp.lpTimer=null; if(mp.downEl){ mp.suppressUntil=Date.now()+520; mpChoose(mp.downEl,true); mp.downEl=null; } },540); }catch(err){} }
  function mpTouchMove(e){ try{ if(!mp.active||!e.touches||!e.touches.length) return; if(Math.abs(e.touches[0].clientX-mp.sx)>12||Math.abs(e.touches[0].clientY-mp.sy)>12){ if(mp.lpTimer){ clearTimeout(mp.lpTimer); mp.lpTimer=null; } mp.downEl=null; mpClearHl(); } }catch(err){} }
  function mpTouchEnd(){ try{ if(mp.lpTimer){ clearTimeout(mp.lpTimer); mp.lpTimer=null; } mpClearHl(); }catch(e){} }
  function mpOnClick(e){ try{ if(!mp.active) return; if(mpInUi(e.target,e)) return; e.preventDefault(); e.stopPropagation(); if(e.stopImmediatePropagation) e.stopImmediatePropagation(); if(Date.now()<mp.suppressUntil) return; mpChoose(e.target,false); }catch(err){} }
  function mpOnContext(e){ try{ if(!mp.active||mpInUi(e.target,e)) return; e.preventDefault(); e.stopPropagation(); mp.suppressUntil=Date.now()+520; mpChoose(e.target,true); }catch(err){} }

  // 屏蔽管理弹层（主页 + 内嵌站点规则）
  function openManagerSheet(){
    closeSheet();
    openSheet('屏蔽管理',function(body){
      body.appendChild(h('div',{class:'sl-sheet-sub',text:'删除规则后刷新页面即可恢复被屏蔽的元素'}));
      var mainKey=mainRuleKey(), mainRules=(state.blocks[mainKey]||[]).slice();
      if(mainRules.length){
        body.appendChild(h('div',{class:'sl-sheet-label',text:'当前页面（'+mainRules.length+'）'}));
        var list=h('div',{class:'sl-list'});
        mainRules.forEach(function(sel,idx){
          var it=h('div',{class:'sl-item'});
          var mn=h('div',{class:'sl-item-main'}); mn.appendChild(h('div',{class:'sl-item-title',text:sel})); mn.appendChild(h('div',{class:'sl-item-url',text:'主页规则'})); it.appendChild(mn);
          var del=h('button',{class:'sl-chip danger',type:'button',text:'取消'}); del.addEventListener('click',function(){ state.blocks[mainKey]=mainRules.filter(function(_,i){return i!==idx;}); saveBlocks(); closeSheet(); location.reload(); }); it.appendChild(del); list.appendChild(it);
        });
        body.appendChild(list);
      }
      var siteKeys=Object.keys(state.siteBlocks).filter(function(k){ return (state.siteBlocks[k]||[]).length; });
      if(siteKeys.length){
        body.appendChild(h('div',{class:'sl-sheet-label',style:'margin-top:12px',text:'内嵌站点（'+siteKeys.length+'）'}));
        var slist=h('div',{class:'sl-list'});
        siteKeys.forEach(function(k){
          var arr=state.siteBlocks[k]||[];
          arr.forEach(function(sel,idx){
            var it=h('div',{class:'sl-item'});
            var mn=h('div',{class:'sl-item-main'}); mn.appendChild(h('div',{class:'sl-item-title',text:sel})); mn.appendChild(h('div',{class:'sl-item-url',text:k.replace(/^site:/,'')})); it.appendChild(mn);
            var del=h('button',{class:'sl-chip danger',type:'button',text:'取消'}); del.addEventListener('click',function(){ state.siteBlocks[k]=arr.filter(function(_,i){return i!==idx;}); if(!state.siteBlocks[k].length) delete state.siteBlocks[k]; saveSiteBlocks(); var tab=activeEmbedTab(); closeSheet(); if(tab && siteRuleKey(tab.url)===k) showEmbed(tab.url); else openManagerSheet(); }); it.appendChild(del); slist.appendChild(it);
          });
        });
        body.appendChild(slist);
      }
      if(!mainRules.length && !siteKeys.length){
        body.appendChild(h('div',{class:'sl-empty',text:'还没有屏蔽规则。打开菜单里的「元素屏蔽」即可开始。'}));
      }
    });
  }

  // ------------------------------------------------------------ 精简模式（主页 + 内嵌页面）
  var jmStyleEl=null;
  function ensureJmStyle(){
    if(jmStyleEl) return jmStyleEl;
    jmStyleEl=document.getElementById('sl-web-jm-style')||document.createElement('style'); jmStyleEl.id='sl-web-jm-style';
    jmStyleEl.textContent=[
      'html.sl-jm-no-img img,html.sl-jm-no-img picture,html.sl-jm-no-img svg,html.sl-jm-no-img canvas,html.sl-jm-no-img image{display:none!important}',
      'html.sl-jm-no-video video,html.sl-jm-no-video iframe,html.sl-jm-no-video embed,html.sl-jm-no-video object{display:none!important}',
      'html.sl-jm-hide-text .sl-jm-hide{display:none!important}',
      'html.sl-jm-cinema,html.sl-jm-cinema body{background:#000!important}',
      'html.sl-jm-cinema .sl-jm-cine-hide{display:none!important}',
      'html.sl-jm-cinema .sl-jm-vkeep{background:transparent!important;border-color:transparent!important;box-shadow:none!important}',
      'html.sl-jm-cinema video{position:relative!important;z-index:5!important;max-width:100vw!important;max-height:78vh!important;margin:0 auto!important;display:block!important}'
    ].join('\n');
    (document.head||document.documentElement).appendChild(jmStyleEl); return jmStyleEl;
  }
  function jmSkip(el){ try{ return isAppUi(el)||el.id==='sl-jm-style'||el.tagName==='SCRIPT'||el.tagName==='STYLE'||el.tagName==='NOSCRIPT'; }catch(e){ return true; } }
  function applyMainCompact(mask){
    try{
      ensureJmStyle(); mask=mask|0;
      var d=document.documentElement;
      d.classList.remove('sl-jm-no-img','sl-jm-no-video','sl-jm-hide-text','sl-jm-cinema','sl-jm-text-only');
      var old=document.querySelectorAll('.sl-jm-hide,.sl-jm-cine-hide,.sl-jm-vkeep'); for(var i=0;i<old.length;i++) old[i].classList.remove('sl-jm-hide','sl-jm-cine-hide','sl-jm-vkeep');
      var bar=document.getElementById('sl-web-jm-bar');
      if(mask<=0 || mask>=7){ document.body.classList.remove('sl-jm-on'); return; }
      document.body.classList.add('sl-jm-on');
      if(!(mask&2)) d.classList.add('sl-jm-no-img');
      if(!(mask&4)) d.classList.add('sl-jm-no-video');
      if(!(mask&1)) d.classList.add('sl-jm-hide-text');
      if(mask===1) d.classList.add('sl-jm-text-only');
      if(bar){ var lb=bar.querySelector('.sl-jm-label'); if(lb) lb.textContent='精简：'+fmtMask(mask); }
      var body=document.body; if(!body) return;
      if(!(mask&1)){
        var tags={P:1,H1:1,H2:1,H3:1,H4:1,H5:1,H6:1,LI:1,TD:1,TH:1,LABEL:1,BLOCKQUOTE:1,FIGCAPTION:1,PRE:1,DT:1,DD:1,CAPTION:1,SUMMARY:1,SPAN:1,A:1,BUTTON:1,STRONG:1,EM:1,SMALL:1,B:1,I:1};
        var all=body.querySelectorAll('*');
        for(var k=0;k<all.length;k++){
          var el=all[k]; if(jmSkip(el)) continue; var tag=el.tagName; var hasMedia=false; try{ hasMedia=!!el.querySelector('img,video,picture,canvas,svg,iframe'); }catch(e){}
          if(hasMedia) continue;
          if(tags[tag]){ el.classList.add('sl-jm-hide'); continue; }
          if(tag==='DIV' && el.children.length<=2){ var direct=''; for(var n=0;n<el.childNodes.length;n++){ if(el.childNodes[n].nodeType===3) direct+=el.childNodes[n].nodeValue; } if(direct.trim().length>0) el.classList.add('sl-jm-hide'); }
        }
      }
      if(mask===4){
        d.classList.add('sl-jm-cinema');
        var vids=body.querySelectorAll('video'); var keep=new Set();
        for(var v=0;v<vids.length;v++){ var cur=vids[v]; while(cur&&cur!==body){ keep.add(cur); cur=cur.parentElement; } var desc=vids[v].querySelectorAll('*'); for(var q=0;q<desc.length;q++) keep.add(desc[q]); }
        var all2=body.querySelectorAll('*');
        for(var j=0;j<all2.length;j++){ var e2=all2[j]; if(jmSkip(e2)) continue; if(keep.has(e2)) e2.classList.add('sl-jm-vkeep'); else e2.classList.add('sl-jm-cine-hide'); }
      }
    }catch(e){}
  }
  function buildJmBar(){
    if(document.getElementById('sl-web-jm-bar')) return;
    var bar=document.createElement('div'); bar.id='sl-web-jm-bar';
    var lb=document.createElement('span'); lb.className='sl-jm-label'; lb.textContent='精简';
    var btn=document.createElement('button'); btn.type='button'; btn.textContent='退出'; btn.setAttribute('aria-label','退出精简模式');
    btn.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); setCompact(0); toast('已退出精简模式，刷新后不会恢复'); });
    bar.appendChild(lb); bar.appendChild(btn); document.body.appendChild(bar);
  }
  function setCompact(mask){
    mask=mask|0; state.compactMask=mask; lsSet(K_COMPACT,mask);
    applyMainCompact(mask);
    sendFrameCmd('set-compact',{mask:mask});
    var bar=document.getElementById('sl-web-jm-bar'); if(bar){ var lb=bar.querySelector('.sl-jm-label'); if(lb) lb.textContent='精简：'+fmtMask(mask); }
    if(mask>0 && !state.embed) buildJmBar();
  }
  function openCompactDialog(){
    if(state.mainPickerActive) cleanupMainPicker();
    if(state.framePickerActive) stopFramePicker();
    closeSheet();
    openSheet('精简模式',function(body){
      body.appendChild(h('div',{class:'sl-sheet-sub',text:'勾选要显示的内容，可多选'}));
      var cur=state.compactMask||0; var temp={mask:cur};
      var grid=h('div',{class:'sl-jm-opts'});
      var defs=[{bit:1,label:'文字',sub:'只看文字'},{bit:2,label:'图片',sub:'只看图片'},{bit:4,label:'视频',sub:'只看视频'}];
      var btns=[];
      function paint(){ btns.forEach(function(b){ b.el.classList.toggle('on',!!(temp.mask&b.bit)); }); }
      defs.forEach(function(d){
        var b=document.createElement('button'); b.type='button'; b.className='sl-jm-opt'; b.innerHTML=esc(d.label)+'<small>'+esc(d.sub)+'</small>';
        b.addEventListener('click',function(){ temp.mask^=d.bit; paint(); }); grid.appendChild(b); btns.push({el:b,bit:d.bit});
      });
      body.appendChild(grid); paint();
      var row=h('div',{class:'sl-input-row',style:'margin-top:12px'});
      var ok=h('button',{class:'sl-btn accent',type:'button',style:'flex:1',text:'确认'});
      ok.addEventListener('click',function(){ if(!temp.mask){ toast('请至少选择文字、图片或视频中的一项'); return; } setCompact(temp.mask); closeSheet(); toast('精简模式已开启：仅显示 '+fmtMask(temp.mask)); });
      row.appendChild(ok);
      if(state.compactMask>0){ var off=h('button',{class:'sl-btn danger',type:'button',text:'退出精简'}); off.addEventListener('click',function(){ setCompact(0); closeSheet(); toast('已退出精简模式'); }); row.appendChild(off); }
      body.appendChild(row);
    });
  }

  // ------------------------------------------------------------ 菜单 / 设置
  function openMenuSheet(){
    openSheet('菜单',function(body){
      var isEmbed=!!state.embed;
      var addrRow=h('div',{class:'sl-input-row'});
      var inp=h('input',{class:'sl-input',type:'url',placeholder:'输入网址打开内嵌浏览',autocomplete:'off',spellcheck:'false'});
      if(isEmbed){ try{ inp.value=state.embed.url; }catch(e){} }
      var go=h('button',{class:'sl-btn accent',type:'button',style:'min-width:58px',text:'打开'});
      go.addEventListener('click',function(){ var u=normalizeUrl(inp.value); if(!u){ toast('请输入正确网址'); return; } var t=activeEmbedTab(); if(t){ var hist=t.history.slice(0,t.hi+1); hist.push(u); t.history=hist; t.hi=hist.length-1; t.url=u; t.title=hostOf(u); saveTabs(); closeSheet(); showEmbed(u); } else openUrl(u,{newTab:true}); });
      inp.addEventListener('keydown',function(e){ if(e.key==='Enter') go.click(); });
      addrRow.appendChild(inp); addrRow.appendChild(go); body.appendChild(addrRow);
      var grid=h('div',{class:'sl-grid',style:'margin-top:10px'});
      var tab=activeEmbedTab();
      function addBtn(label,cls,fn){ var b=h('button',{class:'sl-btn '+(cls||''),type:'button',text:label}); b.addEventListener('click',function(e){ e.preventDefault(); fn(); }); grid.appendChild(b); }
      if(isEmbed){
        if(tab && tab.hi>0) addBtn('后退','small',goBackTab);
        if(tab && tab.hi<tab.history.length-1) addBtn('前进','small',goForwardTab);
        addBtn('刷新','small',function(){ closeSheet(); reloadEmbed(); toast('已刷新内嵌页面'); });
        addBtn('回到主页','small accent',function(){ goHome(); });
        addBtn('全屏','small',function(){ toggleFullscreen(); });
        addBtn('收藏当前页','small',function(){ addFavoriteCurrent(); });
        addBtn('元素屏蔽','small',function(){ startBlockForCurrent(); });
        addBtn('屏蔽管理','small',function(){ openManagerSheet(); });
        addBtn('开启VPN','small accent',function(){ openAccelWebSheet(); });
        addBtn('精简模式','small',function(){ openCompactDialog(); });
        var extB=h('button',{class:'sl-btn small',type:'button',text:'外部打开'}); extB.addEventListener('click',function(){ var u=state.embed?state.embed.url:''; if(u) openExternalTab(u); }); grid.appendChild(extB);
      }else{
        addBtn('刷新','small',function(){ closeSheet(); location.reload(); });
        addBtn('精简模式','small',function(){ openCompactDialog(); });
        addBtn('元素屏蔽','small',function(){ startBlockForCurrent(); });
        addBtn('屏蔽管理','small',function(){ openManagerSheet(); });
        addBtn('开启VPN','small accent',function(){ openAccelWebSheet(); });
        addBtn('全屏','small',function(){ toggleFullscreen(); });
        addBtn('收藏','small',function(){ openFavSheet(); });
      }
      body.appendChild(grid);
      if(!isEmbed) body.appendChild(h('div',{class:'sl-sheet-sub',style:'margin-top:9px',text:'点击资源卡片会在本页内嵌打开，其他元素自动隐藏'}));
    });
  }
  function openSettingsSheet(){
    openSheet('设置',function(body,sheet){
      body.appendChild(h('div',{class:'sl-sheet-label',text:'主题'}));
      var themes=[]; try{ if(window.SL&&SL.theme&&typeof SL.theme.list==='function') themes=SL.theme.list()||[]; }catch(e){}
      var curTheme=''; try{ curTheme=SL.theme.current(); }catch(e){}
      var tg=h('div',{class:'sl-theme-grid'});
      themes.filter(function(t){ return !t.custom; }).forEach(function(t){
        var card=h('button',{class:'sl-theme-card'+(t.id===curTheme?' on':''),type:'button'});
        card.appendChild(h('div',{class:'sl-theme-name',text:t.name||t.id}));
        card.appendChild(h('div',{class:'sl-theme-desc',text:t.family||''}));
        var sw=h('div',{class:'sl-theme-sw'}); (t.preview||[]).forEach(function(c){ sw.appendChild(h('i',{style:'background:'+c})); }); card.appendChild(sw);
        card.addEventListener('click',function(){ try{ SL.theme.apply(t.id); }catch(e){ toast('主题切换失败'); return; } toast('已切换主题：'+(t.name||t.id)); openSettingsSheet(); });
        tg.appendChild(card);
      });
      body.appendChild(tg);
      if(themes.length){
        var todayStr=''; try{ todayStr=new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Shanghai'}).format(new Date()); }catch(e){}
        var themeNote=todayStr==='2026-12-22'?'今日默认：冬至（12 月 22 日）':(themes.some(function(t){return t.id==='dongzhi';})?'冬至主题已保留可选':'');
        if(themeNote) body.appendChild(h('div',{class:'sl-sheet-sub',style:'margin-top:7px',text:themeNote}));
      }

      var grid=h('div',{class:'sl-grid',style:'margin-top:12px'});
      function gb(label,cls,fn){ var b=h('button',{class:'sl-btn small '+(cls||''),type:'button',text:label}); b.addEventListener('click',fn); grid.appendChild(b); }
      gb('精简模式','',function(){ openCompactDialog(); });
      gb('开启VPN','accent',function(){ openAccelWebSheet(); });
      gb('元素屏蔽','',function(){ startBlockForCurrent(); });
      gb('屏蔽管理','',function(){ openManagerSheet(); });
      gb('全屏显示','',function(){ toggleFullscreen(); });
      gb((state.navHidden?'显示底部导航':'隐藏底部导航'),'',function(){ state.navHidden=!state.navHidden; lsSet(K_NAV,!state.navHidden); document.body.classList.toggle('sl-nav-hidden',state.navHidden); toast(state.navHidden?'底部导航已隐藏':'底部导航已显示'); openSettingsSheet(); });
      gb('清除本地数据','danger',function(){ try{ Object.keys(localStorage).forEach(function(k){ if(k.indexOf('sl_web_v105_')===0) localStorage.removeItem(k); }); }catch(e){} closeSheet(); location.reload(); });
      body.appendChild(grid);
      body.appendChild(h('div',{class:'sl-sheet-sub',style:'margin-top:12px;text-align:center',text:'巳泷资源库网页版 10.6.3 · 全设备自适应'}));
    });
  }

  function openAccelWebSheet(){
    openSheet('开启VPN',function(body){
      var card=h('div',{style:'border:1px solid rgba(155,132,245,.55);border-radius:16px;padding:14px;background:linear-gradient(135deg,rgba(124,58,237,.22),rgba(23,16,42,.9));box-shadow:0 6px 18px rgba(0,0,0,.28)'});
      card.appendChild(h('div',{style:'font-weight:700;font-size:15px;color:var(--sl-text,#f5f3ff);margin-bottom:6px',text:'Sing-box 内核 · awesome-vpn 节点源'}));
      card.appendChild(h('div',{class:'sl-sheet-sub',style:'margin:0;line-height:1.65',text:'安卓 APP 内运行：全局 VPN 加速 / 分应用分流（扫描本机应用勾选），支持自动优选、节点选择、订阅更新、自定义订阅与 TCP 测速；标签页窗口可单独开启加速，开启后自动走独立通道，其余窗口直连。网页版受浏览器限制无法建立 VPN。'}));
      var row=h('div',{class:'sl-grid',style:'margin-top:12px'});
      var dl=h('a',{class:'sl-btn accent',href:'https://github.com/Haku-Gen/Gay.Pro/releases/download/v10.6.3/SilongResource-10.6.3.apk',target:'_blank',rel:'noopener',text:'下载 10.6.3 APK'});
      row.appendChild(dl);
      var src=h('a',{class:'sl-btn',href:'https://github.com/awesome-vpn/awesome-vpn',target:'_blank',rel:'noopener',text:'节点源仓库'});
      row.appendChild(src);
      body.appendChild(card);
      body.appendChild(row);
      body.appendChild(h('div',{class:'sl-sheet-sub',style:'margin-top:10px;text-align:center',text:'APP 路径：菜单 → 开启VPN，或 设置 → 开启VPN'}));
    });
  }

  // ------------------------------------------------------------ 全屏
  function toggleFullscreen(){
    closeSheet();
    var on=!document.body.classList.contains('sl-fullscreen');
    document.body.classList.toggle('sl-fullscreen',on); state.fullscreen=on;
    try{
      if(on){
        if(document.documentElement.requestFullscreen) { var p=document.documentElement.requestFullscreen({navigationUI:'hide'}); if(p&&p.catch) p.catch(function(){}); }
      }else{
        if(document.fullscreenElement && document.exitFullscreen){ var p2=document.exitFullscreen(); if(p2&&p2.catch) p2.catch(function(){}); }
      }
    }catch(e){}
    toast(on?'已进入全屏，底部导航自动隐藏':'已退出全屏');
    renderNav();
  }
  document.addEventListener('fullscreenchange',function(){
    if(!document.fullscreenElement && document.body.classList.contains('sl-fullscreen')){
      // 用户按系统返回/ESC 退出原生全屏时同步退出
      document.body.classList.remove('sl-fullscreen'); state.fullscreen=false; renderNav();
    }
  });

  // ------------------------------------------------------------ 主页面初始化 & 全局事件
  var scanTimer=null;
  function scheduleMainScan(){
    if(scanTimer) return;
    scanTimer=setTimeout(function(){ scanTimer=null; if(getMainRules().length) applyMainBlockRules(); if(state.compactMask>0) applyMainCompact(state.compactMask); }, 160);
  }
  function initObservers(){
    try{
      var mo=new MutationObserver(function(muts){
        for(var i=0;i<muts.length;i++){ if(muts[i].addedNodes&&muts[i].addedNodes.length){ scheduleMainScan(); break; } }
      });
      mo.observe(document.body,{childList:true,subtree:true});
    }catch(e){}
    // 站点自带弹窗打开时自动让位，避免挡住“我已成年/公告”按钮
    try{
      var checkModal=function(){ document.body.classList.toggle('sl-site-modal', !!document.querySelector('.layer--modal.is-open')); };
      checkModal();
      var mo2=new MutationObserver(checkModal); mo2.observe(document.body,{childList:true,subtree:true,attributes:true,attributeFilter:['class']});
    }catch(e){}
  }
  function initLinkInterception(){
    document.addEventListener('click',function(e){
      try{
        if(e.defaultPrevented) return;
        if(typeof e.button==='number' && e.button!==0) return;
        if(state.mainPickerActive) return;
        var t=e.target; if(!t || !t.closest) return;
        if(t.closest('.sl-app-nav,.sl-sheet-mask,#sl-embed-root,#sl-web-jm-bar,#sl-web-picker-host,#sl-fs-exit,#sl-web-toast')) return;
        var a=t.closest('a[href]'); if(!a) return;
        if(a.hasAttribute('download')) return;
        var raw=a.getAttribute('href')||''; if(!raw || raw.charAt(0)==='#' || /^(javascript:|mailto:|tel:|magnet:|thunder:|ed2k:|blob:)/i.test(raw)) return;
        var abs; try{ abs=new URL(a.href||raw, location.href).href; }catch(err){ return; }
        if(!/^https?:/i.test(abs)) return;
        e.preventDefault(); e.stopPropagation(); if(e.stopImmediatePropagation) e.stopImmediatePropagation();
        if(isHomeUrl(abs)) goHome(); else openUrl(abs,{newTab:true});
      }catch(err){}
    },true);
  }
  function wrapSiteOpen(){
    try{
      if(window.SL && typeof SL.openExternal==='function'){
        var orig=SL.openExternal;
        SL.openExternal=function(url){
          var a=absUrl(url);
          if(a && /^https?:/i.test(a) && !/\.(torrent|magnet)(\?|$)/i.test(a)){ if(isHomeUrl(a)) goHome(); else openUrl(a,{newTab:true}); return true; }
          return orig.apply(SL,arguments);
        };
      }
    }catch(e){}
    try{
      window.open=function(url){
        var a=absUrl(url);
        if(a && /^https?:/i.test(a)){ if(isHomeUrl(a)) goHome(); else openUrl(a,{newTab:true}); return null; }
        return NATIVE_OPEN?NATIVE_OPEN.apply(window,arguments):null;
      };
    }catch(e){}
  }

  function init(){
    loadState();
    document.body.classList.add('sl-webapp-ready');
    if(IS_APP) document.body.classList.add('sl-app-embedded');
    if(state.navHidden) document.body.classList.add('sl-nav-hidden');
    buildNav();
    buildJmBar();
    // 全屏退出胶囊
    if(!document.getElementById('sl-fs-exit')){
      var fs=document.createElement('button'); fs.id='sl-fs-exit'; fs.className='sl-fs-exit'; fs.type='button'; fs.textContent='退出全屏';
      fs.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); toggleFullscreen(); }); document.body.appendChild(fs);
    }
    ensureJmStyle();
    if(state.compactMask>0) applyMainCompact(state.compactMask);
    applyMainBlockRules();
    initObservers();
    initLinkInterception();
    wrapSiteOpen();
    // 页面已加载后再次包一层（防其他脚本后置覆盖）
    setTimeout(wrapSiteOpen,800);
    renderNav();
  }
  if(document.readyState==='loading') document.addEventListener('DOMContentLoaded',init); else init();
})();
