/* 巳泷资源库 10.5.0 · 元素屏蔽选择器（默认父级优先 / 单选多选 / 高亮状态 / 确认即结束 / 屏蔽管理入口） */
(function(){
  try{ if(window.__slBlockPickCleanup){ window.__slBlockPickCleanup(); } }catch(e){}
  window._blockSelectActive=true;
  window._blockSelectMulti=true;
  window._blockParentFirst=true;
  var picked=[];
  var host=null, sh=null, bar=null, btnMode=null, btnConfirm=null, btnParent=null, btnParentFirst=null, btnManage=null, titleEl=null, countEl=null, toastEl=null, toastTimer=null;
  var hlEl=null, liveFrame=null, fxRoot=null, fxRaf=0, lpTimer=null, lastPick=0, sx=0, sy=0, downEl=null, suppressClickUntil=0;
  var origAssign=null, origReplace=null;

  function inBar(target, ev){
    try{
      if(ev && ev.composedPath){
        var path=ev.composedPath();
        for(var i=0;i<path.length;i++){ if(path[i]===host) return true; }
      }
      if(!target) return false;
      if(host && target===host) return true;
      try{ if(target.closest && target.closest('#silong-pick-bar-host')) return true; }catch(e){}
      return false;
    }catch(e){ return false; }
  }
  function ownNode(el){
    try{
      var id=(el&&el.id)||'';
      return id==='silong-pick-bar-host'||id==='silong-pick-fx'||id==='sl-jm-bar'||id==='sl-block-done-tip';
    }catch(e){ return false; }
  }
  function showToast(msg){
    try{
      if(!sh) return;
      if(toastEl){ try{ toastEl.parentNode && toastEl.parentNode.removeChild(toastEl); }catch(e){} toastEl=null; }
      if(toastTimer){ clearTimeout(toastTimer); toastTimer=null; }
      var t=document.createElement('div'); t.className='pk-toast'; t.textContent=String(msg||''); sh.appendChild(t); toastEl=t;
      toastTimer=setTimeout(function(){ try{ if(t.parentNode) t.parentNode.removeChild(t); }catch(e){} if(toastEl===t) toastEl=null; }, 2000);
    }catch(e){}
  }
  function ensureFxRoot(){
    try{
      if(fxRoot && fxRoot.parentNode) return fxRoot;
      fxRoot=document.createElement('div');
      fxRoot.id='silong-pick-fx';
      fxRoot.style.cssText='all:initial!important;position:fixed!important;left:0!important;top:0!important;width:100vw!important;height:100vh!important;pointer-events:none!important;z-index:2147483646!important;overflow:hidden!important;';
      (document.documentElement||document.body).appendChild(fxRoot);
      if(!fxRaf) fxRaf=requestAnimationFrame(tickFxFrames);
      return fxRoot;
    }catch(e){ return null; }
  }
  function makeFrame(el, selected){
    try{
      var root=ensureFxRoot(); if(!root) return null;
      var f=document.createElement('div');
      f.className='pk-fx-frame';
      var radius='0px';
      try{ var cs=window.getComputedStyle(el); if(cs && cs.borderRadius) radius=cs.borderRadius; }catch(e){}
      if(selected){
        f.style.cssText='position:fixed!important;left:0;top:0;box-sizing:border-box!important;pointer-events:none!important;border:3px solid #c4b5fd!important;border-radius:'+radius+'!important;box-shadow:0 0 0 1px rgba(237,233,254,.9),0 0 0 4px rgba(124,58,237,.42),0 0 20px rgba(167,139,250,.68)!important;background:rgba(167,139,250,.07)!important;backdrop-filter:blur(3px) saturate(1.15)!important;-webkit-backdrop-filter:blur(3px) saturate(1.15)!important;will-change:transform,width,height!important;z-index:2!important;';
      }else{
        f.style.cssText='position:fixed!important;left:0;top:0;box-sizing:border-box!important;pointer-events:none!important;border:2px dashed #fbbf24!important;border-radius:'+radius+'!important;box-shadow:0 0 0 1px rgba(0,0,0,.35),0 0 12px rgba(251,191,36,.45)!important;background:rgba(251,191,36,.04)!important;backdrop-filter:blur(1.5px)!important;-webkit-backdrop-filter:blur(1.5px)!important;will-change:transform,width,height!important;z-index:1!important;';
      }
      root.appendChild(f);
      return f;
    }catch(e){ return null; }
  }
  function positionFrame(f, el){
    try{
      if(!f || !el) return;
      if(!document.documentElement.contains(el)){ f.style.display='none'; return; }
      var r=el.getBoundingClientRect();
      var vw=window.innerWidth||document.documentElement.clientWidth||0, vh=window.innerHeight||document.documentElement.clientHeight||0;
      if(r.width<1 || r.height<1 || r.bottom<0 || r.right<0 || r.top>vh || r.left>vw){ f.style.display='none'; return; }
      f.style.display='block';
      f.style.transform='translate3d('+r.left+'px,'+r.top+'px,0)';
      f.style.width=r.width+'px';
      f.style.height=r.height+'px';
    }catch(e){}
  }
  function tickFxFrames(){
    fxRaf=0;
    try{
      if(!window._blockSelectActive) return;
      for(var i=0;i<picked.length;i++){
        var it=picked[i];
        if(it && it.el && it.el.__slPickFrame) positionFrame(it.el.__slPickFrame, it.el);
      }
      if(hlEl && liveFrame) positionFrame(liveFrame, hlEl);
      if(window._blockSelectActive) fxRaf=requestAnimationFrame(tickFxFrames);
    }catch(e){}
  }
  function removeFxFrame(el){
    try{ if(el && el.__slPickFrame){ if(el.__slPickFrame.parentNode) el.__slPickFrame.parentNode.removeChild(el.__slPickFrame); el.__slPickFrame=null; } }catch(e){}
  }
  function markPicked(el,on){
    try{
      if(!el) return;
      if(on){
        if(!el.__slPickFrame) el.__slPickFrame=makeFrame(el,true);
        el.__slPickChosen=true;
        if(el.__slPickFrame) positionFrame(el.__slPickFrame, el);
      }else{
        removeFxFrame(el);
        el.__slPickChosen=false;
      }
    }catch(e){}
  }
  function clearLive(){
    try{
      hlEl=null;
      if(liveFrame && liveFrame.parentNode) liveFrame.parentNode.removeChild(liveFrame);
      liveFrame=null;
    }catch(e){}
  }
  function liveHighlight(el){
    try{
      if(hlEl===el) return;
      clearLive();
      if(!el || el.nodeType!==1 || el.__slPickChosen) return;
      hlEl=el;
      liveFrame=makeFrame(el,false);
      if(liveFrame) positionFrame(liveFrame, el);
    }catch(e){}
  }
  // 读取元素及子元素上的真实颜色，用于粒子消散
  function collectColors(el){
    var out=[];
    function add(c){
      try{
        if(!c) return;
        c=String(c).replace(/\s+/g,' ').trim();
        if(!c || c==='transparent' || /rgba?\(\s*0\s*,\s*0\s*,\s*0\s*,\s*0\s*\)/i.test(c)) return;
        if(out.indexOf(c)<0) out.push(c);
      }catch(e){}
    }
    try{
      var list=[el];
      try{ var subs=el.querySelectorAll('*'); for(var k=0;k<subs.length && k<70;k++) list.push(subs[k]); }catch(e){}
      for(var i=0;i<list.length;i++){
        try{
          var cs=window.getComputedStyle(list[i]);
          if(!cs) continue;
          add(cs.backgroundColor); add(cs.color);
          add(cs.borderTopColor); add(cs.borderBottomColor);
          var bi=cs.backgroundImage;
          if(bi && bi!=='none'){
            var mm=bi.match(/rgba?\([^)]+\)|#[0-9a-fA-F]{3,8}/g);
            if(mm) for(var j=0;j<mm.length;j++) add(mm[j]);
          }
          if(out.length>=12) break;
        }catch(e){}
      }
    }catch(e){}
    if(!out.length) out=['#d9d9d9','#bdbdbd','#eeeeee','#8f8f8f'];
    return out.slice(0,12);
  }
  // 确认屏蔽：按元素自身颜色生成粒子并消散，同时元素立即隐藏/补位
  function startDissolve(items){
    try{
      if(!items || !items.length) return;
      var vw=window.innerWidth||document.documentElement.clientWidth||0, vh=window.innerHeight||document.documentElement.clientHeight||0;
      if(vw<10 || vh<10) return;
      var dpr=Math.min(2, window.devicePixelRatio||1);
      var cv=document.createElement('canvas'); cv.id='silong-dissolve-canvas';
      cv.width=Math.floor(vw*dpr); cv.height=Math.floor(vh*dpr);
      cv.style.cssText='all:initial!important;position:fixed!important;left:0!important;top:0!important;width:100vw!important;height:100vh!important;pointer-events:none!important;z-index:2147483647!important;';
      (document.documentElement||document.body).appendChild(cv);
      var ctx=cv.getContext('2d'); if(!ctx){ if(cv.parentNode) cv.parentNode.removeChild(cv); return; }
      ctx.scale(dpr,dpr);
      var parts=[];
      for(var i=0;i<items.length;i++){
        var it=items[i], r=it.rect;
        if(!r || r.width<2 || r.height<2) continue;
        var area=Math.min(140000, Math.max(1, r.width*r.height));
        var n=Math.round(area/520); if(n<55) n=55; if(n>260) n=260;
        var cols=it.colors && it.colors.length ? it.colors : ['#d9d9d9','#bdbdbd','#eeeeee','#8f8f8f'];
        var cx=r.left+r.width/2, cy=r.top+r.height/2;
        var pix=it.pix || null;
        var gw=pix && pix.w ? (pix.w|0) : 0, gh=pix && pix.h ? (pix.h|0) : 0;
        for(var k=0;k<n && parts.length<900;k++){
          var px=r.left+Math.random()*r.width, py=r.top+Math.random()*r.height;
          var dx=px-cx, dy=py-cy;
          var len=Math.sqrt(dx*dx+dy*dy)||1;
          var sp=0.55+Math.random()*2.2;
          var col=null;
          // 优先按粒子的原始位置从原生截图像素网格取色：红花处出红粒子、绿叶处出绿粒子
          if(pix && pix.g && gw>0 && gh>0 && r.width>0 && r.height>0){
            var gx=Math.min(gw-1, Math.max(0, Math.floor((px-r.left)/r.width*gw)));
            var gy=Math.min(gh-1, Math.max(0, Math.floor((py-r.top)/r.height*gh)));
            var cc=pix.g[gy*gw+gx];
            if(cc && /^#[0-9a-fA-F]{6}$/.test(cc)) col=cc;
          }
          if(!col) col=cols[(Math.random()*cols.length)|0];
          parts.push({
            x:px, y:py,
            vx:dx/len*sp+(Math.random()-.5)*1.15,
            vy:dy/len*sp*0.55-(0.45+Math.random()*1.45),
            g:0.016+Math.random()*0.03,
            size:1.5+Math.random()*4.6,
            color:col,
            life:0.5+Math.random()*0.58,
            age:0, wob:Math.random()*6.28,
            rot:Math.random()*6.28,
            spin:(Math.random()-.5)*0.28,
            rect:Math.random()<0.72
          });
        }
      }
      if(!parts.length){ if(cv.parentNode) cv.parentNode.removeChild(cv); return; }
      var t0=(window.performance && performance.now)?performance.now():Date.now();
      var last=t0;
      function frame(now){
        try{
          var ts=(now && now>0)?now:((window.performance&&performance.now)?performance.now():Date.now());
          var dt=Math.max(0.3, Math.min(2.2, (ts-last)/16.67)); last=ts;
          var elapsed=(ts-t0)/1000;
          ctx.clearRect(0,0,vw,vh);
          var alive=false;
          for(var i=0;i<parts.length;i++){
            var p=parts[i];
            if(p.age>=p.life) continue;
            alive=true;
            p.age+=dt/60;
            p.vy+=p.g*dt;
            p.vx*=0.988;
            p.x+=(p.vx+Math.sin(elapsed*8+p.wob)*0.35)*dt;
            p.y+=p.vy*dt;
            p.vy-=0.018*dt;
            var k=Math.max(0, 1-p.age/p.life);
            var alpha=Math.pow(k,1.15);
            var rad=Math.max(0.6, p.size*(0.55+0.45*k));
            ctx.globalAlpha=alpha*0.96;
            ctx.fillStyle=p.color;
            if(p.rect){
              ctx.save(); ctx.translate(p.x,p.y); ctx.rotate(p.rot+(p.age*6.0+p.wob)*0.25);
              ctx.fillRect(-rad,-rad*0.62,rad*2,rad*1.24); ctx.restore();
            }else{
              ctx.beginPath(); ctx.arc(p.x,p.y,rad,0,6.28318); ctx.fill();
            }
            if(p.size>3.2){
              ctx.globalAlpha=alpha*0.3;
              ctx.beginPath(); ctx.arc(p.x,p.y,rad*1.8,0,6.28318); ctx.fill();
            }
          }
          ctx.globalAlpha=1;
          if(alive || elapsed<0.25){ requestAnimationFrame(frame); }
          else { try{ if(cv.parentNode) cv.parentNode.removeChild(cv); }catch(e){} }
        }catch(e){ try{ if(cv.parentNode) cv.parentNode.removeChild(cv); }catch(e2){} }
      }
      requestAnimationFrame(frame);
    }catch(e){}
  }
  function clearPicked(){
    for(var i=0;i<picked.length;i++){ try{ markPicked(picked[i].el,false); }catch(e){} }
    picked=[];
  }
  function sameEl(a,b){ return !!(a && b && a===b); }
  function findPicked(el){ for(var i=0;i<picked.length;i++){ if(picked[i].el===el) return i; } return -1; }
  function selectorOf(el){
    try{
      if(!el || el.nodeType!==1) return '';
      var tag=(el.tagName||'').toLowerCase();
      if(tag==='html') return 'html';
      if(tag==='body') return 'body';
      if(el.id && /^[A-Za-z][A-Za-z0-9_-]{0,60}$/.test(el.id) && el.id!=='silong-pick-bar-host' && el.id!=='sl-jm-bar'){
        try{ if(document.querySelectorAll('#'+el.id).length===1) return '#'+el.id; }catch(e){}
      }
      var parts=[], cur=el, depth=0;
      while(cur && cur.nodeType===1 && depth<22){
        if(cur===document.body){ parts.unshift('body'); break; }
        if(cur===document.documentElement){ parts.unshift('html'); break; }
        var tg=(cur.tagName||'').toLowerCase();
        if(!tg) break;
        if(cur.id && /^[A-Za-z][A-Za-z0-9_-]{0,60}$/.test(cur.id)){
          try{ if(document.querySelectorAll('#'+cur.id).length===1){ parts.unshift('#'+cur.id); break; } }catch(e){}
        }
        var p=cur.parentNode, idx=1, sibCount=0;
        if(p && p.children){
          for(var i=0;i<p.children.length;i++){
            if(p.children[i].tagName===cur.tagName){ sibCount++; if(p.children[i]===cur) idx=sibCount; }
          }
        }
        parts.unshift(sibCount>1 ? (tg+':nth-of-type('+idx+')') : tg);
        cur=p; depth++;
      }
      var sel=parts.join(' > ');
      try{ if(sel && document.querySelectorAll(sel).length>0) return sel; }catch(e){}
      return sel;
    }catch(e){ return ''; }
  }
  function modeName(){ return window._blockSelectMulti ? '多选模式：已开启' : '单选模式：已开启'; }
  function parentFirstName(){ return window._blockParentFirst ? '父级优先：开' : '父级优先：关'; }
  function updatePickedFromDom(){
    var live=[];
    for(var i=0;i<picked.length;i++){
      var it=picked[i];
      if(it && it.el && document.documentElement.contains(it.el)) live.push(it);
    }
    picked=live;
  }
  function renderBar(){
    try{
      updatePickedFromDom();
      if(btnMode){ btnMode.textContent=modeName(); btnMode.setAttribute('data-on','1'); }
      if(btnParentFirst){ btnParentFirst.textContent=parentFirstName(); btnParentFirst.setAttribute('data-on', window._blockParentFirst?'1':'0'); }
      if(titleEl) titleEl.textContent='元素屏蔽';
      if(countEl) countEl.textContent='已选 '+picked.length+' 个 · 不限数量';
      if(btnConfirm){
        btnConfirm.textContent='确认屏蔽 ('+picked.length+')';
        btnConfirm.setAttribute('data-empty', picked.length?'0':'1');
      }
      if(btnParent) btnParent.setAttribute('data-empty', picked.length?'0':'1');
    }catch(e){}
  }
  function buildBar(){
    try{
      if(host && host.parentNode) host.parentNode.removeChild(host);
      host=document.createElement('div');
      host.id='silong-pick-bar-host'; host.className='__slPickUi';
      host.style.cssText='all:initial!important;position:fixed!important;left:0!important;right:0!important;bottom:0!important;width:100%!important;height:0!important;z-index:2147483647!important;pointer-events:none!important;';
      try{ sh=host.attachShadow ? host.attachShadow({mode:'open'}) : host; }catch(e){ sh=host; }
      var css=[
        ':host{all:initial;}',
        '.pk-wrap{position:fixed;left:8px;right:8px;bottom:calc(10px + env(safe-area-inset-bottom,0px));pointer-events:auto;font-family:system-ui,-apple-system,"PingFang SC","Microsoft YaHei",Arial,sans-serif;color:#f5f3ff;box-sizing:border-box;}',
        '.pk-bar{background:#171024;border:1.5px solid #8b6cf0;border-radius:18px;padding:10px 11px 10px;box-shadow:0 12px 34px rgba(0,0,0,.72), inset 0 1px 0 rgba(255,255,255,.08);box-sizing:border-box;}',
        '.pk-row{display:flex;align-items:center;gap:6px;flex-wrap:wrap;}',
        '.pk-row+.pk-row{margin-top:8px;}',
        '.pk-title{flex:1;min-width:90px;font-size:13px;font-weight:900;color:#ffffff;letter-spacing:.02em;}',
        '.pk-btn{border:1.2px solid #6a55bd;background:#261c3e;color:#f5f3ff;border-radius:10px;padding:8px 10px;font-size:11.5px;font-weight:800;white-space:nowrap;line-height:1.1;cursor:pointer;box-shadow:0 2px 7px rgba(0,0,0,.3);}',
        '.pk-btn.small{padding:7px 9px;font-size:11px;}',
        '.pk-btn.toggle{background:#1b1530;border-color:#58478f;color:#b9aed6;}',
        '.pk-btn.toggle[data-on="1"]{background:linear-gradient(145deg,#a78bfa,#7c3aed 66%,#5b21b6);border-color:#ede9fe;color:#ffffff;box-shadow:0 4px 14px rgba(109,40,217,.68), 0 0 0 1px rgba(221,214,254,.32), inset 0 1px 0 rgba(255,255,255,.3);}',
        '.pk-btn.manage{background:#231a3c;border-color:#7d64d8;color:#e9e2ff;}',
        '.pk-btn.go{background:linear-gradient(145deg,#b69cff,#7c3aed 58%,#5b21b6);border-color:#ede9fe;box-shadow:0 4px 16px rgba(91,33,182,.62), inset 0 1px 0 rgba(255,255,255,.3);}',
        '.pk-btn[data-empty="1"]{opacity:.45;}',
        '.pk-sub{display:flex;align-items:stretch;gap:6px;margin-top:8px;flex-wrap:wrap;}',
        '.pk-count{flex:1;min-width:110px;align-self:center;font-size:10.5px;color:#b8aecb;line-height:1.35;}',
        '.pk-foot{display:flex;align-items:center;gap:6px;margin-top:8px;}',
        '.pk-foot .pk-btn{flex:1;text-align:center;}',
        '.pk-tip{font-size:10px;line-height:1.45;color:#a99fc4;margin-top:7px;}',
        '.pk-toast{position:fixed;left:50%;bottom:176px;transform:translateX(-50%);max-width:88vw;background:#1d1430;border:1.5px solid #9b84f5;color:#fff;border-radius:12px;padding:8px 13px;font-size:12px;line-height:1.45;text-align:center;box-shadow:0 6px 20px rgba(0,0,0,.6);pointer-events:none;z-index:2;}'
      ].join('\n');
      var st=document.createElement('style'); st.textContent=css; sh.appendChild(st);
      var wrap=document.createElement('div'); wrap.className='pk-wrap';
      bar=document.createElement('div'); bar.className='pk-bar';

      var row1=document.createElement('div'); row1.className='pk-row';
      titleEl=document.createElement('div'); titleEl.className='pk-title'; titleEl.textContent='元素屏蔽'; row1.appendChild(titleEl);
      btnMode=document.createElement('button'); btnMode.type='button'; btnMode.className='pk-btn small toggle'; btnMode.textContent=modeName(); btnMode.setAttribute('data-on','1');
      btnMode.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); toggleMode(); }); row1.appendChild(btnMode);
      var btnExit=document.createElement('button'); btnExit.type='button'; btnExit.className='pk-btn small'; btnExit.textContent='退出';
      btnExit.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); exitMode(); }); row1.appendChild(btnExit);
      bar.appendChild(row1);

      var row2=document.createElement('div'); row2.className='pk-sub';
      countEl=document.createElement('div'); countEl.className='pk-count'; countEl.textContent='已选 0 个 · 不限数量'; row2.appendChild(countEl);
      btnParentFirst=document.createElement('button'); btnParentFirst.type='button'; btnParentFirst.className='pk-btn small toggle'; btnParentFirst.textContent=parentFirstName(); btnParentFirst.setAttribute('data-on','1');
      btnParentFirst.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); toggleParentFirst(); }); row2.appendChild(btnParentFirst);
      btnConfirm=document.createElement('button'); btnConfirm.type='button'; btnConfirm.className='pk-btn go'; btnConfirm.textContent='确认屏蔽 (0)'; btnConfirm.setAttribute('data-empty','1');
      btnConfirm.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); confirmBlock(); }); row2.appendChild(btnConfirm);
      bar.appendChild(row2);

      var row3=document.createElement('div'); row3.className='pk-foot';
      btnParent=document.createElement('button'); btnParent.type='button'; btnParent.className='pk-btn small'; btnParent.textContent='↑ 扩选父级'; btnParent.setAttribute('data-empty','1');
      btnParent.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); expandParent(); }); row3.appendChild(btnParent);
      btnManage=document.createElement('button'); btnManage.type='button'; btnManage.className='pk-btn small manage'; btnManage.textContent='屏蔽管理';
      btnManage.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); openManager(); }); row3.appendChild(btnManage);
      bar.appendChild(row3);

      var tip=document.createElement('div'); tip.className='pk-tip'; tip.textContent='确认后立即隐藏并自动补位，同时保存到本地；再次屏蔽请重新打开。';
      bar.appendChild(tip);
      wrap.appendChild(bar); sh.appendChild(wrap);
      (document.documentElement||document.body).appendChild(host);
      renderBar();
    }catch(e){}
  }
  function toggleMode(){
    window._blockSelectMulti=!window._blockSelectMulti;
    if(!window._blockSelectMulti && picked.length>1){
      var keep=picked[picked.length-1];
      for(var i=0;i<picked.length-1;i++){ try{ markPicked(picked[i].el,false); }catch(e){} }
      picked=[keep];
    }
    renderBar();
    showToast(window._blockSelectMulti?'已切到多选：可连续点选多个元素':'已切到单选：每次只保留一个元素');
  }
  function toggleParentFirst(){
    window._blockParentFirst=!window._blockParentFirst;
    renderBar();
    showToast(window._blockParentFirst?'父级优先已开启：点选会选中所在容器':'父级优先已关闭：精确点选当前元素');
  }
  function targetOf(el){
    try{
      if(el.nodeType===3) el=el.parentNode;
      if(!el || el.nodeType!==1) return null;
      if(window._blockParentFirst){
        var p=el.parentElement;
        if(p && p!==document.body && p!==document.documentElement && !ownNode(p)) return p;
      }
    }catch(e){}
    return el;
  }
  function chooseElement(rawEl, fromLong){
    try{
      if(!window._blockSelectActive || !rawEl) return;
      var clicked=rawEl;
      if(clicked.nodeType===3) clicked=clicked.parentNode;
      if(!clicked || clicked.nodeType!==1) return;
      if(inBar(clicked)) return;
      if(ownNode(clicked)) return;
      var now=Date.now(); if(!fromLong && now-lastPick<200) return; lastPick=now;
      var el=targetOf(clicked);
      if(!el) return;
      try{ if(navigator.vibrate) navigator.vibrate(14); }catch(e){}
      var sel=selectorOf(el);
      if(!sel){ showToast('无法定位这个元素，请换个位置点击'); return; }
      if(!window._blockSelectMulti){
        if(picked.length===1 && sameEl(picked[0].el,el)){ showToast('已选中此元素，点「确认屏蔽」立即结束'); return; }
        clearPicked();
        markPicked(el,true);
        picked=[{el:el, sel:sel}];
        renderBar();
        showToast('已选中 '+(el.tagName||'').toLowerCase()+'，点「确认屏蔽」立即生效');
        return;
      }
      var idx=findPicked(el);
      if(idx>=0){
        markPicked(el,false);
        picked.splice(idx,1);
        renderBar();
        showToast('已取消选择，当前已选 '+picked.length+' 个');
        return;
      }
      markPicked(el,true);
      picked.push({el:el, sel:sel});
      renderBar();
      showToast('已选 '+picked.length+' 个，可继续选择或确认屏蔽');
    }catch(e){}
  }
  function expandParent(){
    try{
      renderBar();
      if(!picked.length){ showToast('先点选一个元素，再扩大到父级'); return; }
      var last=picked[picked.length-1];
      var p=last.el.parentElement;
      if(!p || p===document.documentElement || ownNode(p)){ showToast('已经到最外层，无法再扩大'); return; }
      markPicked(last.el,false);
      picked.pop();
      if(window._blockSelectMulti){
        var dup=findPicked(p);
        if(dup<0){ var sel=selectorOf(p); markPicked(p,true); picked.push({el:p, sel:sel}); }
      }else{
        var sel2=selectorOf(p); markPicked(p,true); picked=[{el:p, sel:sel2}];
      }
      renderBar();
      showToast('已扩大到父级：'+((p.tagName||'').toLowerCase()));
    }catch(e){}
  }
  function finishBlock(todo){
    try{
      if(!todo || todo.done) return;
      todo.done=true;
      startDissolve(todo.blooms);
      try{ if(window.__slBlockPlus && window.__slBlockPlus.apply) window.__slBlockPlus.apply(todo.sels, todo.els); }catch(e){}
      try{ if(window.__slBlockPlus && window.__slBlockPlus.reflow) window.__slBlockPlus.reflow(); }catch(e){}
      var bridge=window.SilongBlock;
      if(bridge && bridge.commit){
        try{ bridge.commit(JSON.stringify(todo.sels)); }catch(e){ showToast('保存规则失败，请重试'); }
      }else{
        showToast('原生桥接未就绪，本次仅临时屏蔽');
      }
      showDoneTip('已屏蔽 '+todo.n+' 个元素 · 已立即补位并结束屏蔽');
    }catch(e){}
  }
  window.__silongPixelColors=function(id, jsonStr){
    try{
      var todo=window.__slPendingDissolve;
      if(!todo || todo.done || !todo.cb || todo.cb!==id) return;
      var arr=null;
      try{ arr=JSON.parse(jsonStr); }catch(e){ arr=null; }
      if(arr && arr.length){
        for(var i=0;i<arr.length && i<todo.blooms.length;i++){
          var it=arr[i];
          if(it && it.g){ todo.blooms[i].pix=it; if(it.c && it.c.length) todo.blooms[i].colors=it.c; }
        }
      }
      finishBlock(todo);
    }catch(e){}
  };
  function confirmBlock(){
    try{
      renderBar();
      if(!picked.length){ showToast('请先点击要屏蔽的页面元素'); return; }
      var sels=[], els=[], blooms=[], reqs=[];
      for(var i=0;i<picked.length;i++){
        if(!picked[i] || !picked[i].el) continue;
        var s=selectorOf(picked[i].el)||picked[i].sel;
        if(s){
          sels.push(s); els.push(picked[i].el);
          try{
            var rr=picked[i].el.getBoundingClientRect();
            blooms.push({rect:{left:rr.left,top:rr.top,width:rr.width,height:rr.height},colors:collectColors(picked[i].el)});
            reqs.push({l:rr.left,t:rr.top,w:rr.width,h:rr.height});
          }catch(e){}
        }
      }
      if(!sels.length){ showToast('没有可屏蔽的元素'); return; }
      var n=sels.length;
      // 确认即结束屏蔽模式（只清选中框与监听，元素保持可见以便原生截图取色），
      // 然后读取被屏蔽主体的真实像素颜色，按花/叶等原始颜色生成粉碎粒子并消散。
      cleanup();
      var todo={blooms:blooms,sels:sels,els:els,n:n,done:false,cb:null};
      window.__slPendingDissolve=todo;
      var bridge=window.SilongBlock;
      if(bridge && bridge.sampleColors){
        var cb='slp'+Date.now()+Math.floor(Math.random()*10000);
        todo.cb=cb;
        try{
          bridge.sampleColors(JSON.stringify(reqs), cb);
          setTimeout(function(){ if(!todo.done){ try{ if(!todo.blooms[0].pix){} }catch(e){} finishBlock(todo); } }, 900);
          return;
        }catch(e){}
      }
      finishBlock(todo);
    }catch(e){}
  }
  function openManager(){
    try{
      cleanup();
      var bridge=window.SilongBlock;
      if(bridge && bridge.openManager){ bridge.openManager(); }
      else showToast('屏蔽管理暂不可用');
    }catch(e){}
  }
  function showDoneTip(msg){
    try{
      var old=document.getElementById('sl-block-done-tip'); if(old && old.parentNode) old.parentNode.removeChild(old);
      var h=document.createElement('div'); h.id='sl-block-done-tip';
      h.style.cssText='all:initial!important;position:fixed!important;left:50%!important;bottom:96px!important;transform:translateX(-50%)!important;z-index:2147483647!important;pointer-events:none!important;';
      var sr=null; try{ sr=h.attachShadow?h.attachShadow({mode:'open'}):null; }catch(e){}
      var root=sr||h; var d=document.createElement('div');
      d.textContent=msg; d.style.cssText='background:#1a1026;border:1.5px solid #9b84f5;color:#f5f3ff;border-radius:12px;padding:8px 14px;font-size:12px;font-weight:700;box-shadow:0 6px 20px rgba(0,0,0,.55);font-family:system-ui,-apple-system,"PingFang SC",Arial,sans-serif;white-space:nowrap;';
      root.appendChild(d); document.documentElement.appendChild(h);
      setTimeout(function(){ try{ if(h.parentNode) h.parentNode.removeChild(h); }catch(e){} }, 2300);
    }catch(e){}
  }
  function exitMode(){
    cleanup();
    try{ if(window.SilongBlock && SilongBlock.exitMode) SilongBlock.exitMode(); }catch(e){}
  }
  function cleanup(){
    try{
      window._blockSelectActive=false;
      if(lpTimer){ clearTimeout(lpTimer); lpTimer=null; }
      if(fxRaf){ try{ cancelAnimationFrame(fxRaf); }catch(e){} fxRaf=0; }
      downEl=null;
      clearLive();
      clearPicked();
      try{ if(fxRoot && fxRoot.parentNode) fxRoot.parentNode.removeChild(fxRoot); }catch(e){}
      fxRoot=null; liveFrame=null;
      document.removeEventListener('click', onClick, true);
      document.removeEventListener('touchstart', onTouchStart, true);
      document.removeEventListener('touchmove', onTouchMove, true);
      document.removeEventListener('touchend', onTouchEnd, true);
      document.removeEventListener('touchcancel', onTouchEnd, true);
      document.removeEventListener('contextmenu', onContext, true);
      document.removeEventListener('submit', onSubmit, true);
      try{ if(origAssign) window.location.assign=origAssign; }catch(e){}
      try{ if(origReplace) window.location.replace=origReplace; }catch(e){}
      origAssign=null; origReplace=null;
      if(host && host.parentNode) host.parentNode.removeChild(host);
      host=null; sh=null; bar=null; btnMode=null; btnConfirm=null; btnParent=null; btnParentFirst=null; btnManage=null; titleEl=null; countEl=null; toastEl=null;
      if(toastTimer){ clearTimeout(toastTimer); toastTimer=null; }
    }catch(e){}
  }
  window.__slBlockPickCleanup=cleanup;

  function onTouchStart(e){
    try{
      if(!window._blockSelectActive) return;
      if(!e.touches || e.touches.length!==1) return;
      if(inBar(e.target,e)) return;
      sx=e.touches[0].clientX; sy=e.touches[0].clientY; downEl=e.target;
      liveHighlight(targetOf(e.target));
      if(lpTimer){ clearTimeout(lpTimer); lpTimer=null; }
      lpTimer=setTimeout(function(){
        lpTimer=null;
        if(downEl){ suppressClickUntil=Date.now()+520; chooseElement(downEl,true); downEl=null; }
      }, 560);
    }catch(err){}
  }
  function onTouchMove(e){
    try{
      if(!e.touches || !e.touches.length) return;
      if(Math.abs(e.touches[0].clientX-sx)>12 || Math.abs(e.touches[0].clientY-sy)>12){
        if(lpTimer){ clearTimeout(lpTimer); lpTimer=null; }
        downEl=null; clearLive();
      }
    }catch(err){}
  }
  function onTouchEnd(){
    try{
      if(lpTimer){ clearTimeout(lpTimer); lpTimer=null; }
      if(Date.now()>suppressClickUntil) downEl=null;
      clearLive();
    }catch(e){}
  }
  function onClick(e){
    try{
      if(!window._blockSelectActive) return;
      if(inBar(e.target,e)) return;
      e.preventDefault(); e.stopPropagation(); if(e.stopImmediatePropagation) e.stopImmediatePropagation();
      if(Date.now()<suppressClickUntil) return;
      chooseElement(e.target,false);
    }catch(err){}
  }
  function onContext(e){
    try{
      if(!window._blockSelectActive) return;
      if(inBar(e.target,e)) return;
      e.preventDefault(); e.stopPropagation();
      suppressClickUntil=Date.now()+520;
      chooseElement(e.target,true);
    }catch(err){}
  }
  function onSubmit(e){ try{ if(window._blockSelectActive && !inBar(e.target,e)){ e.preventDefault(); e.stopPropagation(); } }catch(err){} }

  try{
    origAssign=window.location.assign; origReplace=window.location.replace;
    window.location.assign=function(){}; window.location.replace=function(){};
  }catch(e){}
  buildBar();
  document.addEventListener('click', onClick, true);
  document.addEventListener('touchstart', onTouchStart, {capture:true, passive:true});
  document.addEventListener('touchmove', onTouchMove, {capture:true, passive:true});
  document.addEventListener('touchend', onTouchEnd, true);
  document.addEventListener('touchcancel', onTouchEnd, true);
  document.addEventListener('contextmenu', onContext, true);
  document.addEventListener('submit', onSubmit, true);
  showToast('元素屏蔽已开启：点选元素后确认，确认即结束并永久保存');
})();