/* 巳泷资源库网页版 · 内嵌页面工具（链接回传 / 跨域桥接 / 精简模式 / 元素屏蔽） */
(function(){
  if(window.__SL_FRAME_TOOLS__) return;
  window.__SL_FRAME_TOOLS__=true;
  var CFG=window.__SL_FRAME_CFG__||{};
  var PARENT=window.parent||window;
  function post(type,data){ try{ PARENT.postMessage({__sl:true,type:type,data:data||{}},'*'); }catch(e){} }
  function sendToast(msg){ post('sl-frame-toast',{msg:String(msg||'')}); }

  // ------------------------------------------------------------ 精简模式
  var jmCss=document.createElement('style'); jmCss.id='sl-frame-compact-css';
  jmCss.textContent=[
    'html.sl-fjm-noimg img,html.sl-fjm-noimg picture,html.sl-fjm-noimg svg,html.sl-fjm-noimg canvas,html.sl-fjm-noimg image{display:none!important}',
    'html.sl-fjm-novideo video,html.sl-fjm-novideo iframe,html.sl-fjm-novideo embed,html.sl-fjm-novideo object{display:none!important}',
    'html.sl-fjm-hidetext .sl-fjm-hide{display:none!important}',
    'html.sl-fjm-cinema,html.sl-fjm-cinema body{background:#000!important}',
    'html.sl-fjm-cinema .sl-fjm-cine-hide{display:none!important}',
    'html.sl-fjm-cinema .sl-fjm-vkeep{background:transparent!important;border-color:transparent!important;box-shadow:none!important}',
    'html.sl-fjm-cinema video{position:relative!important;z-index:5!important;max-width:100vw!important;max-height:78vh!important;margin:0 auto!important;display:block!important}'
  ].join('\n');
  function ensureJmCss(){ try{ if(!jmCss.parentNode){ (document.head||document.documentElement).appendChild(jmCss); } }catch(e){} }
  function isUi(el){ try{ return el && (el.id==='sl-frame-pick-host' || el.id==='sl-frame-done-tip' || el.tagName==='SCRIPT' || el.tagName==='STYLE' || el.tagName==='NOSCRIPT'); }catch(e){ return false; } }
  function applyCompact(mask){
    try{
      ensureJmCss();
      mask=mask|0; var d=document.documentElement;
      d.classList.remove('sl-fjm-noimg','sl-fjm-novideo','sl-fjm-hidetext','sl-fjm-cinema','sl-fjm-text-only');
      var old=document.querySelectorAll('.sl-fjm-hide,.sl-fjm-cine-hide,.sl-fjm-vkeep');
      for(var i=0;i<old.length;i++){ old[i].classList.remove('sl-fjm-hide','sl-fjm-cine-hide','sl-fjm-vkeep'); }
      if(mask<=0 || mask>=7) return;
      if(!(mask&2)) d.classList.add('sl-fjm-noimg');
      if(!(mask&4)) d.classList.add('sl-fjm-novideo');
      if(!(mask&1)) d.classList.add('sl-fjm-hidetext');
      if(mask===1) d.classList.add('sl-fjm-text-only');
      var body=document.body; if(!body) return;
      if(!(mask&1)){
        var tags={P:1,H1:1,H2:1,H3:1,H4:1,H5:1,H6:1,LI:1,TD:1,TH:1,LABEL:1,BLOCKQUOTE:1,FIGCAPTION:1,PRE:1,DT:1,DD:1,CAPTION:1,SUMMARY:1,SPAN:1,A:1,BUTTON:1,STRONG:1,EM:1,SMALL:1,B:1,I:1};
        var all=body.querySelectorAll('*');
        for(var k=0;k<all.length;k++){
          var el=all[k]; if(isUi(el)) continue;
          var tag=el.tagName; var hasMedia=false;
          try{ hasMedia=!!el.querySelector('img,video,picture,canvas,svg,iframe'); }catch(e){}
          if(hasMedia) continue;
          if(tags[tag]){ el.classList.add('sl-fjm-hide'); continue; }
          if(tag==='DIV' && el.children.length<=2){
            var direct=''; for(var n=0;n<el.childNodes.length;n++){ if(el.childNodes[n].nodeType===3) direct+=el.childNodes[n].nodeValue; }
            if(direct.trim().length>0) el.classList.add('sl-fjm-hide');
          }
        }
      }
      if(mask===4){
        d.classList.add('sl-fjm-cinema');
        var vids=body.querySelectorAll('video'); var keep=new Set();
        for(var v=0;v<vids.length;v++){
          var cur=vids[v]; while(cur && cur!==body){ keep.add(cur); cur=cur.parentElement; }
          var desc=vids[v].querySelectorAll('*'); for(var q=0;q<desc.length;q++) keep.add(desc[q]);
        }
        if(!vids.length){ var frames=body.querySelectorAll('iframe'); for(var f=0;f<frames.length;f++){ var c2=frames[f]; while(c2&&c2!==body){ keep.add(c2); c2=c2.parentElement; } } }
        var all2=body.querySelectorAll('*');
        for(var j=0;j<all2.length;j++){
          var e2=all2[j]; if(isUi(e2)) continue;
          if(keep.has(e2)) e2.classList.add('sl-fjm-vkeep'); else e2.classList.add('sl-fjm-cine-hide');
        }
      }
    }catch(e){}
  }

  // ------------------------------------------------------------ 元素屏蔽
  var blockCss=document.createElement('style'); blockCss.id='sl-frame-block-css';
  function ensureBlockCss(){ try{ if(!blockCss.parentNode) (document.head||document.documentElement).appendChild(blockCss); }catch(e){} }
  var blockSelectors=(CFG.selectors&&CFG.selectors.slice)?CFG.selectors.slice():[];
  function applyBlocks(sels){
    try{
      ensureBlockCss();
      var safe=[]; for(var i=0;i<sels.length;i++){ var s=String(sels[i]||'').trim(); if(s) safe.push(s); }
      blockCss.textContent=safe.map(function(s){ return s+'{display:none!important}'; }).join('\n');
      for(var j=0;j<safe.length;j++){
        try{
          var nodes=document.querySelectorAll(safe[j]);
          for(var k=0;k<nodes.length;k++){
            var el=nodes[k]; if(!el || isUi(el)) continue;
            if(el.id==='sl-frame-pick-host') continue;
            if(el.parentNode) el.parentNode.removeChild(el);
          }
        }catch(e){}
      }
    }catch(e){}
  }
  function setBlocks(sels){ blockSelectors=(sels&&sels.slice)?sels.slice():[]; applyBlocks(blockSelectors); }
  function addBlocks(extra){
    var merged=blockSelectors.slice();
    for(var i=0;i<extra.length;i++){ if(merged.indexOf(extra[i])<0) merged.push(extra[i]); }
    blockSelectors=merged; applyBlocks(merged);
    return merged;
  }

  // ------------------------------------------------------------ 元素选择器（iframe 内）
  var picker={active:false,multi:true,parentFirst:true,picked:[],host:null,sh:null,bar:null,modeBtn:null,pfBtn:null,countEl:null,okBtn:null,parentBtn:null,lastPick:0,lpTimer:null,downEl:null,sx:0,sy:0,hl:null,hlPrev:null,suppressUntil:0};
  function inPicker(target,ev){
    try{
      if(ev&&ev.composedPath){ var p=ev.composedPath(); for(var i=0;i<p.length;i++) if(p[i]===picker.host) return true; }
      if(picker.host && target && (target===picker.host || (target.closest && target.closest('#sl-frame-pick-host')))) return true;
    }catch(e){}
    return false;
  }
  function own(el){ return !!(el && (el.id==='sl-frame-pick-host'||el.id==='sl-frame-done-tip')); }
  function saveOut(el){ try{ if(el&&el.style&&!el.__slfPrev) el.__slfPrev={o:el.style.getPropertyValue('outline'),op:el.style.getPropertyPriority('outline'),b:el.style.getPropertyValue('box-shadow'),bp:el.style.getPropertyPriority('box-shadow')}; }catch(e){} }
  function restoreOut(el){ try{ if(!el||!el.style||!el.__slfPrev) return; var v=el.__slfPrev; if(v.o) el.style.setProperty('outline',v.o,v.op||''); else el.style.removeProperty('outline'); if(v.b) el.style.setProperty('box-shadow',v.b,v.bp||''); else el.style.removeProperty('box-shadow'); el.__slfPrev=null; }catch(e){} }
  function mark(el,on){ try{ if(!el||!el.style) return; if(on){ saveOut(el); el.style.setProperty('outline','3px solid #c4b5fd','important'); el.style.setProperty('box-shadow','0 0 0 3px rgba(124,58,237,.42),0 0 18px rgba(167,139,250,.62)','important'); el.__slfChosen=true; } else { restoreOut(el); el.__slfChosen=false; } }catch(e){} }
  function clearPicked(){ for(var i=0;i<picker.picked.length;i++){ try{ mark(picker.picked[i].el,false); }catch(e){} } picker.picked=[]; }
  function clearHl(){ try{ if(picker.hl && !picker.hl.__slfChosen){ if(picker.hlPrev && picker.hlPrev.o) picker.hl.style.setProperty('outline',picker.hlPrev.o,picker.hlPrev.op||''); else picker.hl.style.removeProperty('outline'); } }catch(e){} picker.hl=null; picker.hlPrev=null; }
  function liveHl(el){ try{ if(picker.hl===el) return; clearHl(); if(!el||!el.style||el.nodeType!==1||el.__slfChosen) return; picker.hl=el; picker.hlPrev={o:el.style.getPropertyValue('outline'),op:el.style.getPropertyPriority('outline')}; el.style.setProperty('outline','2px dashed #fbbf24','important'); }catch(e){} }
  function selOf(el){
    try{
      if(!el||el.nodeType!==1) return '';
      var tag=(el.tagName||'').toLowerCase();
      if(tag==='html') return 'html'; if(tag==='body') return 'body';
      if(el.id && /^[A-Za-z][A-Za-z0-9_-]{0,60}$/.test(el.id) && el.id!=='sl-frame-pick-host'){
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
        parts.unshift(cnt>1?(tg+':nth-of-type('+idx+')'):tg);
        cur=p; depth++;
      }
      var sel=parts.join(' > ');
      try{ if(sel&&document.querySelectorAll(sel).length>0) return sel; }catch(e){}
      return sel;
    }catch(e){ return ''; }
  }
  function targetOf(el){
    try{
      if(el.nodeType===3) el=el.parentNode;
      if(!el||el.nodeType!==1) return null;
      if(picker.parentFirst){
        var p=el.parentElement;
        if(p && p!==document.body && p!==document.documentElement && !own(p)) return p;
      }
    }catch(e){}
    return el;
  }
  function renderPicker(){
    try{
      // drop removed elements
      var live=[]; for(var i=0;i<picker.picked.length;i++){ var it=picker.picked[i]; if(it&&it.el&&document.documentElement.contains(it.el)) live.push(it); } picker.picked=live;
      if(picker.modeBtn){ picker.modeBtn.textContent=picker.multi?'多选模式：已开启':'单选模式：已开启'; picker.modeBtn.setAttribute('data-on','1'); }
      if(picker.pfBtn){ picker.pfBtn.textContent=picker.parentFirst?'父级优先：开':'父级优先：关'; picker.pfBtn.setAttribute('data-on',picker.parentFirst?'1':'0'); }
      if(picker.countEl) picker.countEl.textContent='已选 '+picker.picked.length+' 个 · 不限数量';
      if(picker.okBtn){ picker.okBtn.textContent='确认屏蔽 ('+picker.picked.length+')'; picker.okBtn.setAttribute('data-empty',picker.picked.length?'0':'1'); }
      if(picker.parentBtn) picker.parentBtn.setAttribute('data-empty',picker.picked.length?'0':'1');
    }catch(e){}
  }
  function pickerToast(msg){
    try{
      var sh=picker.sh; if(!sh) return;
      var old=sh.querySelector('.sfp-toast'); if(old&&old.parentNode) old.parentNode.removeChild(old);
      var t=document.createElement('div'); t.className='sfp-toast'; t.textContent=String(msg||''); sh.appendChild(t);
      setTimeout(function(){ try{ if(t.parentNode) t.parentNode.removeChild(t); }catch(e){} }, 1900);
    }catch(e){}
  }
  function choose(rawEl,fromLong){
    try{
      if(!picker.active||!rawEl) return;
      var clicked=rawEl; if(clicked.nodeType===3) clicked=clicked.parentNode;
      if(!clicked||clicked.nodeType!==1||inPicker(clicked)||own(clicked)) return;
      var now=Date.now(); if(!fromLong && now-picker.lastPick<180) return; picker.lastPick=now;
      var el=targetOf(clicked); if(!el) return;
      var sel=selOf(el); if(!sel){ pickerToast('这个元素无法定位，请换个位置'); return; }
      try{ if(navigator.vibrate) navigator.vibrate(12); }catch(e){}
      if(!picker.multi){
        if(picker.picked.length===1 && picker.picked[0].el===el){ pickerToast('已选中，点「确认屏蔽」'); return; }
        clearPicked(); mark(el,true); picker.picked=[{el:el,sel:sel}]; renderPicker(); return;
      }
      var idx=-1; for(var i=0;i<picker.picked.length;i++) if(picker.picked[i].el===el){ idx=i; break; }
      if(idx>=0){ mark(el,false); picker.picked.splice(idx,1); renderPicker(); pickerToast('已取消选择，已选 '+picker.picked.length+' 个'); return; }
      mark(el,true); picker.picked.push({el:el,sel:sel}); renderPicker(); pickerToast('已选 '+picker.picked.length+' 个');
    }catch(e){}
  }
  function expandParent(){
    try{
      if(!picker.picked.length){ pickerToast('先点选一个元素'); return; }
      var last=picker.picked[picker.picked.length-1]; var p=last.el.parentElement;
      if(!p||p===document.documentElement||own(p)){ pickerToast('已到最外层'); return; }
      mark(last.el,false); picker.picked.pop();
      var exists=false; for(var i=0;i<picker.picked.length;i++) if(picker.picked[i].el===p) exists=true;
      if(!picker.multi && !exists){ clearPicked(); picker.picked=[{el:p,sel:selOf(p)}]; mark(p,true); }
      else if(!exists){ picker.picked.push({el:p,sel:selOf(p)}); mark(p,true); }
      renderPicker(); pickerToast('已扩大到父级');
    }catch(e){}
  }
  function confirmPicker(){
    try{
      renderPicker();
      if(!picker.picked.length){ pickerToast('请先点击要屏蔽的页面元素'); return; }
      var sels=[]; for(var i=0;i<picker.picked.length;i++){ var s=selOf(picker.picked[i].el)||picker.picked[i].sel; if(s) sels.push(s); }
      if(!sels.length){ pickerToast('没有可屏蔽的元素'); return; }
      var merged=addBlocks(sels);
      var n=sels.length;
      cleanupPicker();
      post('sl-frame-block-save',{selectors:merged,added:sels,count:n});
      showDone('已屏蔽 '+n+' 个元素 · 已立即补位并结束屏蔽');
    }catch(e){}
  }
  function openManagerFromPicker(){ try{ cleanupPicker(); post('sl-frame-open-manager',{}); }catch(e){} }
  function showDone(msg){
    try{
      var old=document.getElementById('sl-frame-done-tip'); if(old&&old.parentNode) old.parentNode.removeChild(old);
      var h=document.createElement('div'); h.id='sl-frame-done-tip'; h.style.cssText='all:initial!important;position:fixed!important;left:50%!important;bottom:'+((pickerBottomBase||70)+90)+'px!important;transform:translateX(-50%)!important;z-index:2147483647!important;pointer-events:none!important;';
      var root=h; try{ if(h.attachShadow) root=h.attachShadow({mode:'open'}); }catch(e){}
      var d=document.createElement('div'); d.textContent=msg; d.style.cssText='background:#1a1026;border:1.5px solid #9b84f5;color:#f5f3ff;border-radius:12px;padding:8px 14px;font-size:12px;font-weight:700;box-shadow:0 6px 20px rgba(0,0,0,.55);font-family:system-ui,-apple-system,"PingFang SC",Arial,sans-serif;white-space:nowrap;';
      root.appendChild(d); document.documentElement.appendChild(h); setTimeout(function(){ try{ if(h.parentNode) h.parentNode.removeChild(h); }catch(e){} },2200);
    }catch(e){}
  }
  var pickerBottomBase=72;
  function cleanupPicker(){
    try{
      picker.active=false; if(picker.lpTimer){ clearTimeout(picker.lpTimer); picker.lpTimer=null; } picker.downEl=null; clearHl(); clearPicked();
      if(picker.host&&picker.host.parentNode) picker.host.parentNode.removeChild(picker.host);
      picker.host=null; picker.sh=null; picker.bar=null; picker.modeBtn=null; picker.pfBtn=null; picker.countEl=null; picker.okBtn=null; picker.parentBtn=null;
      post('sl-frame-picker-state',{active:false});
    }catch(e){}
  }
  function startPicker(msg){
    try{
      if(picker.active) cleanupPicker();
      picker.multi=true; picker.parentFirst=true; picker.picked=[]; picker.active=true;
      var bottom=(msg&&msg.bottomOffset!=null)?Math.max(8,msg.bottomOffset|0):72; pickerBottomBase=bottom;
      var host=document.createElement('div'); host.id='sl-frame-pick-host'; picker.host=host;
      host.style.cssText='all:initial!important;position:fixed!important;left:0!important;right:0!important;bottom:0!important;width:100%!important;height:0!important;z-index:2147483646!important;pointer-events:none!important;';
      var sh=null; try{ sh=host.attachShadow?host.attachShadow({mode:'open'}):host; }catch(e){ sh=host; } picker.sh=sh;
      var st=document.createElement('style'); st.textContent=[
        '.sfp-wrap{position:fixed;left:8px;right:8px;bottom:'+bottom+'px;pointer-events:auto;font-family:system-ui,-apple-system,"PingFang SC","Microsoft YaHei",Arial,sans-serif;color:#f5f3ff;box-sizing:border-box}',
        '.sfp-bar{background:#171024;border:1.5px solid #8b6cf0;border-radius:18px;padding:10px 11px;box-shadow:0 12px 34px rgba(0,0,0,.72),inset 0 1px 0 rgba(255,255,255,.08);box-sizing:border-box}',
        '.sfp-row{display:flex;align-items:center;gap:6px;flex-wrap:wrap}.sfp-row+.sfp-row{margin-top:8px}',
        '.sfp-title{flex:1;min-width:88px;font-size:13px;font-weight:900;color:#fff}',
        '.sfp-btn{border:1.2px solid #6a55bd;background:#261c3e;color:#f5f3ff;border-radius:10px;padding:8px 10px;font-size:11.5px;font-weight:800;white-space:nowrap;line-height:1.1;cursor:pointer;box-shadow:0 2px 7px rgba(0,0,0,.3)}',
        '.sfp-btn.small{padding:7px 9px;font-size:11px}',
        '.sfp-toggle{background:#1b1530;border-color:#58478f;color:#b9aed6}',
        '.sfp-toggle[data-on="1"]{background:linear-gradient(145deg,#a78bfa,#7c3aed 66%,#5b21b6);border-color:#ede9fe;color:#fff;box-shadow:0 4px 14px rgba(109,40,217,.68),0 0 0 1px rgba(221,214,254,.32),inset 0 1px 0 rgba(255,255,255,.3)}',
        '.sfp-go{background:linear-gradient(145deg,#b69cff,#7c3aed 58%,#5b21b6);border-color:#ede9fe;box-shadow:0 4px 16px rgba(91,33,182,.62),inset 0 1px 0 rgba(255,255,255,.3)}',
        '.sfp-btn[data-empty="1"]{opacity:.45}',
        '.sfp-count{flex:1;min-width:108px;align-self:center;font-size:10.5px;color:#b8aecb;line-height:1.35}',
        '.sfp-foot{display:flex;align-items:center;gap:6px;margin-top:8px}.sfp-foot .sfp-btn{flex:1;text-align:center}',
        '.sfp-tip{font-size:10px;line-height:1.45;color:#a99fc4;margin-top:7px}',
        '.sfp-toast{position:fixed;left:50%;bottom:'+(bottom+118)+'px;transform:translateX(-50%);max-width:88vw;background:#1d1430;border:1.5px solid #9b84f5;color:#fff;border-radius:12px;padding:8px 13px;font-size:12px;line-height:1.45;text-align:center;box-shadow:0 6px 20px rgba(0,0,0,.6);pointer-events:none;z-index:2}'
      ].join('\n'); sh.appendChild(st);
      var wrap=document.createElement('div'); wrap.className='sfp-wrap'; var bar=document.createElement('div'); bar.className='sfp-bar'; picker.bar=bar;
      var r1=document.createElement('div'); r1.className='sfp-row';
      var t=document.createElement('div'); t.className='sfp-title'; t.textContent='元素屏蔽'; r1.appendChild(t);
      var mb=document.createElement('button'); mb.type='button'; mb.className='sfp-btn small sfp-toggle'; picker.modeBtn=mb;
      mb.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); picker.multi=!picker.multi; if(!picker.multi&&picker.picked.length>1){ var keep=picker.picked[picker.picked.length-1]; for(var i=0;i<picker.picked.length-1;i++) mark(picker.picked[i].el,false); picker.picked=[keep]; } renderPicker(); pickerToast(picker.multi?'已切到多选':'已切到单选'); });
      r1.appendChild(mb);
      var ex=document.createElement('button'); ex.type='button'; ex.className='sfp-btn small'; ex.textContent='退出'; ex.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); cleanupPicker(); post('sl-frame-picker-state',{active:false,exited:true}); }); r1.appendChild(ex);
      bar.appendChild(r1);
      var r2=document.createElement('div'); r2.className='sfp-row';
      var ce=document.createElement('div'); ce.className='sfp-count'; picker.countEl=ce; r2.appendChild(ce);
      var pf=document.createElement('button'); pf.type='button'; pf.className='sfp-btn small sfp-toggle'; picker.pfBtn=pf;
      pf.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); picker.parentFirst=!picker.parentFirst; renderPicker(); pickerToast(picker.parentFirst?'父级优先已开启':'父级优先已关闭'); });
      r2.appendChild(pf);
      var ok=document.createElement('button'); ok.type='button'; ok.className='sfp-btn sfp-go'; picker.okBtn=ok; ok.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); confirmPicker(); }); r2.appendChild(ok);
      bar.appendChild(r2);
      var r3=document.createElement('div'); r3.className='sfp-foot';
      var pp=document.createElement('button'); pp.type='button'; pp.className='sfp-btn small'; picker.parentBtn=pp; pp.textContent='↑ 扩选父级'; pp.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); expandParent(); }); r3.appendChild(pp);
      var mg=document.createElement('button'); mg.type='button'; mg.className='sfp-btn small'; mg.textContent='屏蔽管理'; mg.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); openManagerFromPicker(); }); r3.appendChild(mg);
      bar.appendChild(r3);
      var tip=document.createElement('div'); tip.className='sfp-tip'; tip.textContent='确认后立即隐藏并自动补位，同时保存到本地；再次屏蔽请重新打开。'; bar.appendChild(tip);
      wrap.appendChild(bar); sh.appendChild(wrap); document.documentElement.appendChild(host);
      renderPicker();
      post('sl-frame-picker-state',{active:true});
    }catch(e){}
  }
  window.addEventListener('message',function(e){
    var d=e.data; if(!d||!d.__sl||d.type!=='sl-frame-msg') return; var m=d.cmd, a=d.data||{};
    if(m==='set-compact'){ applyCompact(a.mask|0); }
    else if(m==='set-blocks'){ setBlocks(a.selectors||[]); }
    else if(m==='pick-start'){ startPicker(a); }
    else if(m==='pick-stop'){ cleanupPicker(); }
  });

  // 触摸长按选择
  function onTouchStart(e){
    if(!picker.active) return;
    if(!e.touches||e.touches.length!==1||inPicker(e.target,e)) return;
    picker.sx=e.touches[0].clientX; picker.sy=e.touches[0].clientY; picker.downEl=e.target; liveHl(targetOf(e.target));
    if(picker.lpTimer) clearTimeout(picker.lpTimer);
    picker.lpTimer=setTimeout(function(){ picker.lpTimer=null; if(picker.downEl){ picker.suppressUntil=Date.now()+520; choose(picker.downEl,true); picker.downEl=null; } },520);
  }
  function onTouchMove(e){
    if(!picker.active||!e.touches||!e.touches.length) return;
    if(Math.abs(e.touches[0].clientX-picker.sx)>12||Math.abs(e.touches[0].clientY-picker.sy)>12){ if(picker.lpTimer){ clearTimeout(picker.lpTimer); picker.lpTimer=null; } picker.downEl=null; clearHl(); }
  }
  function onTouchEnd(){ if(picker.lpTimer){ clearTimeout(picker.lpTimer); picker.lpTimer=null; } clearHl(); }
  document.addEventListener('touchstart',onTouchStart,{capture:true,passive:true});
  document.addEventListener('touchmove',onTouchMove,{capture:true,passive:true});
  document.addEventListener('touchend',onTouchEnd,true);
  document.addEventListener('touchcancel',onTouchEnd,true);

  // 点击拦截：选择器优先，其次链接回传父页面内嵌打开
  function onClick(e){
    try{
      if(picker.active){ if(inPicker(e.target,e)) return; e.preventDefault(); e.stopPropagation(); if(e.stopImmediatePropagation) e.stopImmediatePropagation(); if(Date.now()<picker.suppressUntil) return; choose(e.target,false); return; }
      var a=e.target&&e.target.closest?e.target.closest('a[href]'):null; if(!a) return;
      if(a.hasAttribute('download')) return;
      var raw=a.getAttribute('href')||''; if(!raw||/^(javascript:|mailto:|tel:|magnet:|thunder:|ed2k:|blob:|#)/i.test(raw)) return;
      var abs; try{ abs=new URL(a.href||raw, document.baseURI).href; }catch(err){ return; }
      if(!/^https?:/i.test(abs)) return;
      e.preventDefault(); e.stopPropagation(); if(e.stopImmediatePropagation) e.stopImmediatePropagation();
      post('sl-frame-nav',{url:abs});
    }catch(err){}
  }
  function onContext(e){ if(!picker.active) return; if(inPicker(e.target,e)) return; e.preventDefault(); picker.suppressUntil=Date.now()+520; choose(e.target,true); }
  function onSubmit(e){
    if(picker.active){ if(!inPicker(e.target,e)){ e.preventDefault(); e.stopPropagation(); } return; }
    try{
      var f=e.target; if(!f||f.tagName!=='FORM') return;
      var method=(f.getAttribute('method')||'get').toLowerCase(); if(method!=='get') return;
      var action=f.getAttribute('action')||document.baseURI; var url=new URL(action, document.baseURI.href);
      var fd=new FormData(f); var q=new URLSearchParams(); fd.forEach(function(v,k){ q.append(k,String(v)); });
      url.search=q.toString(); e.preventDefault(); e.stopPropagation(); post('sl-frame-nav',{url:url.href});
    }catch(err){}
  }
  document.addEventListener('click',onClick,true);
  document.addEventListener('contextmenu',onContext,true);
  document.addEventListener('submit',onSubmit,true);

  // 拦截 window.open
  try{
    window.open=function(url){ try{ var abs=new URL(String(url), document.baseURI).href; if(/^https?:/i.test(abs)) post('sl-frame-nav',{url:abs}); }catch(e){} return null; };
  }catch(e){}

  // fetch 跨域桥接（APK 原生 CORS / 网页版代理）
  var origFetch=window.fetch?window.fetch.bind(window):null; var pending={}, timers={};
  window.fetch=function(input,init){
    try{
      var reqUrl=typeof input==='string'?input:(input&&input.url)||String(input);
      var abs=new URL(reqUrl, document.baseURI).href;
      if(!/^https?:/i.test(abs)) return origFetch?origFetch(input,init):Promise.reject(new Error('fetch unavailable'));
      if(location.origin!=='null' && abs.indexOf(location.origin)===0) return origFetch?origFetch(input,init):Promise.reject(new Error('fetch unavailable'));
      var method=((init&&init.method)||(input&&input.method)||'GET').toUpperCase();
      var headers={};
      try{
        var hs=(init&&init.headers)||(input&&input.headers);
        if(hs){ if(hs.forEach){ hs.forEach(function(v,k){ headers[k]=v; }); } else if(Array.isArray(hs)){ hs.forEach(function(x){ headers[x[0]]=x[1]; }); } else { for(var k in hs) headers[k]=hs[k]; } }
      }catch(e){}
      var body=null; try{ if(init&&typeof init.body==='string') body=init.body; }catch(e){}
      var id='f'+Math.random().toString(36).slice(2)+Date.now()+Math.floor(Math.random()*999);
      return new Promise(function(resolve,reject){
        pending[id]={resolve:resolve,reject:reject};
        timers[id]=setTimeout(function(){ try{ delete pending[id]; reject(new TypeError('Failed to fetch')); }catch(e){} },14000);
        post('sl-frame-fetch',{id:id,url:abs,method:method,headers:headers,body:body});
      });
    }catch(e){ return origFetch?origFetch(input,init):Promise.reject(e); }
  };
  window.addEventListener('message',function(e){
    var d=e.data; if(!d||!d.__sl||d.type!=='sl-frame-fetch-res') return; var a=d.data||{}; var id=a.id; var p=pending[id]; if(!p) return;
    delete pending[id]; if(timers[id]) clearTimeout(timers[id]);
    try{
      if(a.ok===false){ p.reject(new TypeError(a.error||'Network error')); return; }
      var hdr=new Headers(); try{ for(var k in (a.headers||{})) hdr.set(k,a.headers[k]); }catch(err){}
      p.resolve(new Response(a.body==null?'':a.body,{status:a.status||200,statusText:a.statusText||'OK',headers:hdr}));
    }catch(err){ p.reject(err); }
  });

  // 定时重扫已屏蔽/精简
  var scanTimer=null;
  function scheduleScan(){ if(scanTimer) return; scanTimer=setTimeout(function(){ scanTimer=null; if(blockSelectors.length) applyBlocks(blockSelectors); if((CFG.mask|0)>0) applyCompact(CFG.mask|0); }, 140); }
  try{
    var mo=new MutationObserver(function(muts){ for(var i=0;i<muts.length;i++){ if(muts[i].addedNodes && muts[i].addedNodes.length){ scheduleScan(); break; } } });
    mo.observe(document.documentElement||document,{childList:true,subtree:true});
  }catch(e){}

  function sendTitle(){ try{ post('sl-frame-title',{title:document.title||'',url:location.href}); }catch(e){} }
  function init(){
    ensureJmCss(); ensureBlockCss();
    var mask=(CFG.mask|0); CFG.mask=mask; if(mask>0) applyCompact(mask);
    if(blockSelectors.length) applyBlocks(blockSelectors);
    sendTitle(); setTimeout(sendTitle,700);
    post('sl-frame-ready',{url:location.href,title:document.title||''});
  }
  if(document.readyState==='loading') document.addEventListener('DOMContentLoaded',init); else init();
  try{ new MutationObserver(function(){ sendTitle(); }).observe(document.querySelector('title')||document.documentElement,{childList:true,subtree:true,characterData:true}); }catch(e){}
  window.addEventListener('message',function(e){
    var d=e.data; if(!d||!d.__sl) return;
    if(d.type==='sl-frame-msg' && d.cmd==='set-compact'){ CFG.mask=d.data&&d.data.mask|0; applyCompact(CFG.mask); }
    if(d.type==='sl-frame-msg' && d.cmd==='set-blocks'){ blockSelectors=(d.data&&d.data.selectors)||[]; applyBlocks(blockSelectors); }
  });
})();
