/* 巳泷资源库 10.8.1 · 精简模式引擎（文字/图片/视频，可多选；纯视频参考 vivo 观影模式）
 * 修复：不再在 MutationObserver 回调里整页重置样式/浮条，改为只处理新增节点，杜绝无限闪烁重绘。 */
(function(){
  var MASK = __SL_MASK__;
  var applying = false;
  function byId(id){ return document.getElementById(id); }
  function isOwnNode(el){
    try{
      if(!el || el.nodeType!==1) return false;
      var id=el.id||'';
      return id==='sl-jm-bar'||id==='sl-jm-style'||id==='silong-pick-bar-host';
    }catch(e){ return false; }
  }
  function disconnect(){
    try{ if(window.__slJmMO){ window.__slJmMO.disconnect(); window.__slJmMO=null; } }catch(e){}
    try{ if(window.__slJmTimer){ clearTimeout(window.__slJmTimer); window.__slJmTimer=null; } }catch(e){}
    try{ window.__slJmPending=[]; }catch(e){}
  }
  function removeMarksOnly(){
    try{
      var old=document.querySelectorAll('[data-sl-jm-hide],[data-sl-jm-keep]');
      for(var i=0;i<old.length;i++){ old[i].removeAttribute('data-sl-jm-hide'); old[i].removeAttribute('data-sl-jm-keep'); }
    }catch(e){}
  }
  function clearClasses(){
    try{
      var h=document.documentElement;
      if(h && h.classList) h.classList.remove('sl-jm-on','sl-jm-text','sl-jm-img','sl-jm-vid','sl-jm-textonly','sl-jm-imgonly','sl-jm-vidonly','sl-jm-notext','sl-jm-noimg','sl-jm-cinema');
    }catch(e){}
  }
  function removeBarAndStyle(){
    try{ var st=byId('sl-jm-style'); if(st && st.parentNode) st.parentNode.removeChild(st); }catch(e){}
    try{ var b=byId('sl-jm-bar'); if(b && b.parentNode) b.parentNode.removeChild(b); }catch(e){}
  }
  function resetAll(){
    disconnect();
    removeMarksOnly();
    removeBarAndStyle();
    clearClasses();
    try{ window.__slJmMask=0; }catch(e){}
  }
  function maskName(m){
    var a=[]; if(m&1)a.push('文字'); if(m&2)a.push('图片'); if(m&4)a.push('视频');
    return a.join(' + ')||'关闭';
  }
  function skipTag(tag){
    return tag==='script'||tag==='style'||tag==='noscript'||tag==='template'||tag==='link'||tag==='meta'||tag==='br'||tag==='wbr'||tag==='source'||tag==='track'||tag==='param'||tag==='title'||tag==='base';
  }
  function inSvg(el){
    try{ return !!(el && el.namespaceURI && el.namespaceURI.indexOf('svg')>=0); }catch(e){ return false; }
  }
  function isAdLike(el){
    try{
      var c=String(el.className&&typeof el.className==='string'?el.className:'')+' '+String(el.id||'');
      return /(^|[\s_-])(ad|ads|advert|advertisement|adsbygoogle|sponsor|sponsored|banner|ad_slot|ad-slot|ad_box|ad-box|ad_container|ad-container|ad_wrapper|ad-wrapper|popunder|popup_ad)([\s_-]|$)/i.test(c);
    }catch(e){ return false; }
  }
  function ownText(el){
    try{
      if(inSvg(el)) return false;
      var nodes=el.childNodes;
      for(var i=0;i<nodes.length;i++){
        if(nodes[i].nodeType===3){
          var t=String(nodes[i].nodeValue||'').replace(/[\s\u00a0\u200b\ufeff]+/g,'');
          if(t.length>0) return true;
        }
      }
    }catch(e){}
    return false;
  }
  function usableImg(el){
    try{
      var r=el.getBoundingClientRect()||{};
      var nw=+el.naturalWidth||0, nh=+el.naturalHeight||0;
      var w=Math.max(+r.width||0,nw), h=Math.max(+r.height||0,nh);
      var src=String(el.currentSrc||el.src||'');
      var alt=String(el.alt||'');
      if(!src && !nw) return false;
      if(+el.getAttribute('width')===1 || +el.getAttribute('height')===1) return false;
      if(/pixel|track(ing)?|spacer|blank\.(gif|png)|1x1/i.test(src+' '+alt+' '+(el.className||''))) return false;
      if(el.getAttribute('aria-hidden')==='true' && w<80) return false;
      return w>=44 && h>=32;
    }catch(e){ return false; }
  }
  function isImageEl(el){
    try{
      var tag=(el.tagName||'').toUpperCase();
      if(tag==='IMG') return usableImg(el);
      if(tag==='PICTURE') return true;
      if(tag==='DIV'||tag==='SECTION'||tag==='ARTICLE'||tag==='A'||tag==='FIGURE'||tag==='LI'||tag==='SPAN'||tag==='HEADER'){
        var r=el.getBoundingClientRect();
        if(r.width<96 || r.height<64) return false;
        var cs=getComputedStyle(el);
        if(cs && cs.backgroundImage && cs.backgroundImage.indexOf('url(')>=0) return true;
      }
    }catch(e){}
    return false;
  }
  function isVideoEl(el){
    try{
      var tag=(el.tagName||'').toUpperCase();
      if(tag==='VIDEO') return true;
      if(tag==='IFRAME'){
        var src=String(el.getAttribute('src')||'')+' '+String(el.getAttribute('data-src')||'');
        var allow=(el.getAttribute('allowfullscreen')!==null)||String(el.getAttribute('allow')||'').toLowerCase().indexOf('fullscreen')>=0;
        if(/about:blank|javascript:/i.test(src) && allow) return true;
        if(allow) return true;
        return /(video|player|embed|youtube|youtu\.be|bilibili|v\.qq|youku|iqiyi|douyin|xigua|vimeo|dailymotion|twitch|stream|m3u8|mp4)/i.test(src);
      }
      if(tag==='OBJECT'||tag==='EMBED'){
        var s2=String(el.getAttribute('data')||el.getAttribute('src')||'');
        return /(video|player|swf|m3u8|mp4)/i.test(s2);
      }
    }catch(e){}
    return false;
  }
  function makeBar(mask){
    if(byId('sl-jm-bar')) return;
    var host=document.createElement('div');
    host.id='sl-jm-bar';
    host.style.cssText='all:initial!important;position:fixed!important;top:calc(10px + env(safe-area-inset-top,0px))!important;right:10px!important;z-index:2147483646!important;pointer-events:auto!important;';
    var sh=null;
    try{ sh=host.attachShadow?host.attachShadow({mode:'open'}):null; }catch(e){}
    var root=sh||host;
    var css=':host{all:initial} .jm{display:flex;align-items:center;gap:7px;background:#1a1026;border:1.5px solid rgba(167,139,250,.78);border-radius:999px;padding:6px 8px 6px 11px;box-shadow:0 6px 20px rgba(0,0,0,.55);font-family:system-ui,-apple-system,"PingFang SC","Microsoft YaHei",Arial,sans-serif;} .jm-t{font-size:11px;font-weight:800;color:#ede9fe;letter-spacing:.02em;white-space:nowrap;} .jm-x{border:1px solid rgba(196,181,253,.58);background:rgba(124,77,255,.32);color:#fff;font-size:11px;font-weight:700;border-radius:999px;padding:4px 10px;cursor:pointer;}';
    var st=document.createElement('style'); st.textContent=css; root.appendChild(st);
    var box=document.createElement('div'); box.className='jm';
    var tx=document.createElement('div'); tx.className='jm-t'; tx.textContent='精简 · '+maskName(mask);
    var btn=document.createElement('button'); btn.type='button'; btn.className='jm-x'; btn.textContent='退出';
    btn.addEventListener('click',function(e){
      try{ e.preventDefault(); e.stopPropagation(); }catch(_){}
      try{ if(window.__slJmCleanup) window.__slJmCleanup(); }catch(_){}
      try{ if(window.SilongBlock && SilongBlock.setCompact) SilongBlock.setCompact(0); }catch(_){}
    });
    box.appendChild(tx); box.appendChild(btn); root.appendChild(box);
    try{ document.documentElement.appendChild(host); }catch(e){}
  }
  function keepChain(el){
    try{
      var p=el;
      while(p && p.nodeType===1 && p!==document.body && p!==document.documentElement){
        p.setAttribute('data-sl-jm-keep','1');
        if(p.getAttribute('data-sl-jm-hide')==='1') p.removeAttribute('data-sl-jm-hide');
        p=p.parentElement;
      }
    }catch(e){}
  }
  /* 只给指定根节点及其子树打标记；不重建 style / 浮条，不触发整页重排闪烁 */
  function markTree(root, mask){
    if(!root || root.nodeType!==1 || isOwnNode(root)) return;
    var textOn=!!(mask&1), imgOn=!!(mask&2), vidOn=!!(mask&4);
    var els=[];
    if(root!==document.body && root!==document.documentElement) els.push(root);
    try{
      var all=root.querySelectorAll?root.querySelectorAll('*'):null;
      if(all){ for(var i=0;i<all.length;i++) els.push(all[i]); }
    }catch(e){}
    var j, el;
    for(j=0;j<els.length;j++){
      el=els[j];
      if(!el || el.nodeType!==1 || isOwnNode(el)) continue;
      var tag=(el.tagName||'').toLowerCase();
      if(skipTag(tag)) continue;
      var hit=false;
      if(textOn && ownText(el) && !isAdLike(el)) hit=true;
      if(!hit && imgOn && isImageEl(el)) hit=true;
      if(!hit && vidOn && isVideoEl(el)) hit=true;
      if(hit){ el.setAttribute('data-sl-jm-keep','1'); keepChain(el); }
    }
    for(j=0;j<els.length;j++){
      el=els[j];
      if(!el || el.nodeType!==1 || isOwnNode(el)) continue;
      var tag2=(el.tagName||'').toLowerCase();
      if(skipTag(tag2)) continue;
      if(el.getAttribute('data-sl-jm-keep')==='1'){ if(el.getAttribute('data-sl-jm-hide')==='1') el.removeAttribute('data-sl-jm-hide'); }
      else el.setAttribute('data-sl-jm-hide','1');
    }
  }
  function buildCss(mask){
    var textOn=!!(mask&1), imgOn=!!(mask&2), vidOn=!!(mask&4);
    var css=[
      'html.sl-jm-on,html.sl-jm-on body{background:#0b0718!important;color:#f1ecff!important;max-width:100%!important;overflow-x:hidden!important}',
      'html.sl-jm-on [data-sl-jm-hide="1"]{display:none!important}',
      'html.sl-jm-on [data-sl-jm-keep="1"]{max-width:100%!important;box-sizing:border-box!important}',
      'html.sl-jm-on.sl-jm-noimg *{background-image:none!important}',
      'html.sl-jm-on.sl-jm-textonly body *{box-shadow:none!important;text-shadow:none!important}',
      'html.sl-jm-on.sl-jm-textonly [data-sl-jm-keep="1"]{background-color:transparent!important;background-image:none!important;border-color:transparent!important;color:#f1ecff!important;height:auto!important;min-height:0!important;max-height:none!important;box-shadow:none!important}',
      'html.sl-jm-on.sl-jm-textonly [data-sl-jm-keep="1"] a,html.sl-jm-on.sl-jm-textonly [data-sl-jm-keep="1"] a *{color:#c4b5fd!important}',
      'html.sl-jm-on.sl-jm-textonly img,html.sl-jm-on.sl-jm-textonly picture,html.sl-jm-on.sl-jm-textonly video,html.sl-jm-on.sl-jm-textonly iframe,html.sl-jm-on.sl-jm-textonly svg,html.sl-jm-on.sl-jm-textonly canvas{display:none!important}',
      'html.sl-jm-on.sl-jm-notext body,html.sl-jm-on.sl-jm-notext body *{font-size:0!important;line-height:0!important;letter-spacing:0!important}',
      'html.sl-jm-on.sl-jm-notext *{color:transparent!important;-webkit-text-fill-color:transparent!important;text-shadow:none!important;text-decoration-color:transparent!important;caret-color:transparent!important}',
      'html.sl-jm-on.sl-jm-notext *::before,html.sl-jm-on.sl-jm-notext *::after{color:transparent!important;-webkit-text-fill-color:transparent!important}',
      'html.sl-jm-on.sl-jm-imgonly,html.sl-jm-on.sl-jm-vidonly{background:#07050e!important}',
      'html.sl-jm-on.sl-jm-imgonly body,html.sl-jm-on.sl-jm-vidonly body{background:#07050e!important;padding:8px!important;margin:0!important;min-height:100vh!important;overflow-y:auto!important}',
      'html.sl-jm-on.sl-jm-imgonly [data-sl-jm-keep="1"],html.sl-jm-on.sl-jm-vidonly [data-sl-jm-keep="1"]{background:transparent!important;border-color:transparent!important;box-shadow:none!important}',
      'html.sl-jm-on.sl-jm-imgonly img{display:block!important;margin:8px auto!important;max-width:100%!important;height:auto!important;border-radius:8px!important}',
      'html.sl-jm-on img{max-width:100%!important;height:auto!important}',
      'html.sl-jm-on video{max-width:100%!important;height:auto!important}',
      'html.sl-jm-on iframe{max-width:100%!important}',
      'html.sl-jm-on.sl-jm-cinema,html.sl-jm-on.sl-jm-cinema body{background:#000!important}',
      'html.sl-jm-on.sl-jm-cinema body{padding:0!important;margin:0!important;display:flex!important;flex-direction:column!important;align-items:center!important;justify-content:center!important;min-height:100vh!important;gap:10px!important;overflow-y:auto!important}',
      'html.sl-jm-on.sl-jm-cinema [data-sl-jm-keep="1"]{width:100%!important;max-width:100vw!important;margin:0 auto!important;padding:0!important;display:flex!important;align-items:center!important;justify-content:center!important;flex-direction:column!important;flex:0 0 auto!important}',
      'html.sl-jm-on.sl-jm-cinema video{width:100%!important;max-width:100vw!important;max-height:78vh!important;min-height:180px!important;background:#000!important;display:block!important;margin:0 auto!important;border-radius:0!important;object-fit:contain!important}',
      'html.sl-jm-on.sl-jm-cinema iframe{width:100%!important;height:56.25vw!important;max-height:78vh!important;min-height:200px!important;border:0!important;display:block!important;background:#000!important;margin:0 auto!important}'
    ];
    return css.join('\n');
  }
  function ensureObserver(html, mask){
    try{
      var mo=new MutationObserver(function(ms){
        if(applying || !window.__slJmMask) return;
        var p=window.__slJmPending||(window.__slJmPending=[]);
        var count=0;
        for(var i=0;i<ms.length;i++){
          var ns=ms[i].addedNodes;
          if(!ns) continue;
          for(var j=0;j<ns.length;j++){
            var n=ns[j];
            if(!n || n.nodeType!==1 || isOwnNode(n)) continue;
            p.push(n); count++;
          }
        }
        if(!count) return;
        if(window.__slJmTimer) return;
        window.__slJmTimer=setTimeout(function(){
          window.__slJmTimer=null;
          var nodes=window.__slJmPending||[]; window.__slJmPending=[];
          if(!window.__slJmMask || !nodes.length) return;
          applying=true;
          try{
            for(var k=0;k<nodes.length;k++){
              var nd=nodes[k];
              try{ if(nd && nd.parentNode && document.documentElement.contains(nd)) markTree(nd, window.__slJmMask); }catch(e){}
            }
            makeBar(window.__slJmMask);
          }catch(e){}
          applying=false;
        }, 260);
      });
      mo.observe(html,{childList:true,subtree:true});
      window.__slJmMO=mo;
    }catch(e){}
  }
  function doApply(mask, soft){
    disconnect();
    if(!mask){ resetAll(); applying=false; return; }
    var textOn=!!(mask&1), imgOn=!!(mask&2), vidOn=!!(mask&4);
    var html=document.documentElement;
    if(!soft){
      removeMarksOnly();
      removeBarAndStyle();
      clearClasses();
    }
    try{
      html.classList.add('sl-jm-on');
      if(textOn) html.classList.add('sl-jm-text'); else html.classList.remove('sl-jm-text');
      if(imgOn) html.classList.add('sl-jm-img'); else html.classList.remove('sl-jm-img');
      if(vidOn) html.classList.add('sl-jm-vid'); else html.classList.remove('sl-jm-vid');
      if(textOn && !imgOn && !vidOn) html.classList.add('sl-jm-textonly'); else html.classList.remove('sl-jm-textonly');
      if(!textOn) html.classList.add('sl-jm-notext'); else html.classList.remove('sl-jm-notext');
      if(!imgOn) html.classList.add('sl-jm-noimg'); else html.classList.remove('sl-jm-noimg');
      if(imgOn && !textOn && !vidOn) html.classList.add('sl-jm-imgonly'); else html.classList.remove('sl-jm-imgonly');
      if(vidOn && !textOn && !imgOn) html.classList.add('sl-jm-vidonly','sl-jm-cinema'); else html.classList.remove('sl-jm-vidonly','sl-jm-cinema');
    }catch(e){}
    var css=buildCss(mask);
    var st=byId('sl-jm-style');
    if(!st){
      st=document.createElement('style'); st.id='sl-jm-style'; st.type='text/css';
      st.appendChild(document.createTextNode(css));
      try{ (document.head||html).appendChild(st); }catch(e){}
    } else if(st.textContent!==css){
      st.textContent=css;
    }
    if(!soft){
      if(document.body) markTree(document.body, mask);
    }
    makeBar(mask);
    window.__slJmMask=mask;
    window.__slJmPending=[];
    ensureObserver(html, mask);
    applying=false;
  }
  window.__slJmCleanup=function(){
    applying=true;
    resetAll();
    applying=false;
  };
  applying=true;
  doApply(MASK|0, false);
})();
