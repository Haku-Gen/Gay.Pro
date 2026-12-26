/* 巳泷资源库 10.5.0 · 元素屏蔽即时生效引擎（无限元素、立即回流补位、无刷新） */
(function(){
  if(window.__slBlockPlus && window.__slBlockPlus.apply){
    window.__slBlockPlusReady = true;
    return;
  }
  var SEL_KEY;
  function isOwnNode(el){
    try{
      if(!el || el.nodeType!==1) return false;
      var id=el.id||'';
      return id==='silong-pick-bar-host'||id==='sl-jm-bar'||id==='silong-blocked-css'||id==='silong-blocked-css-plus'||id==='sl-jm-style'||id==='sl-block-done-tip';
    }catch(e){ return false; }
  }
  function hasVisibleContent(root){
    if(!root) return false;
    var stack=[root];
    var guard=0;
    while(stack.length && guard<2500){
      guard++;
      var n=stack.pop();
      if(!n) continue;
      if(n.nodeType===3){
        var txt=String(n.nodeValue||'').replace(/[\s\u00a0\u200b\ufeff]+/g,'');
        if(txt.length>0) return true;
        continue;
      }
      if(n.nodeType!==1) continue;
      if(isOwnNode(n)) continue;
      if(n.getAttribute && (n.getAttribute('data-sl-block-empty')==='1' || n.getAttribute('data-silong-blocked')==='1')) continue;
      var tag=(n.tagName||'').toUpperCase();
      if(tag==='SCRIPT'||tag==='STYLE'||tag==='NOSCRIPT'||tag==='TEMPLATE'||tag==='LINK'||tag==='META') continue;
      var cs=null;
      try{ cs=getComputedStyle(n); }catch(e){}
      if(cs){
        if(cs.display==='none'||cs.visibility==='hidden') continue;
        if(parseFloat(cs.opacity||'1')===0) continue;
      }
      var r=null;
      try{ r=n.getBoundingClientRect(); }catch(e){}
      if(tag==='IMG'||tag==='VIDEO'||tag==='CANVAS'||tag==='SVG'||tag==='IFRAME'||tag==='AUDIO'||tag==='INPUT'||tag==='BUTTON'||tag==='SELECT'||tag==='TEXTAREA'||tag==='OBJECT'||tag==='EMBED'){
        if(r && r.width>1 && r.height>1) return true;
      }
      if(cs && cs.backgroundImage && cs.backgroundImage.indexOf('url(')>=0 && r && r.width>2 && r.height>2) return true;
      var ch=n.children;
      if(ch && ch.length){
        for(var i=ch.length-1;i>=0;i--) stack.push(ch[i]);
      }
    }
    return false;
  }
  function collapseEl(el){
    try{
      if(!el || el.nodeType!==1) return;
      var tag=(el.tagName||'').toUpperCase();
      if(tag==='HTML'||tag==='BODY') return;
      if(isOwnNode(el)) return;
      if(el.getAttribute('data-sl-block-empty')==='1') return;
      try{ el.__slEmptyPrevStyle = el.getAttribute('style'); }catch(e){ el.__slEmptyPrevStyle = null; }
      el.setAttribute('data-sl-block-empty','1');
      el.style.setProperty('display','none','important');
      el.style.setProperty('height','0','important');
      el.style.setProperty('min-height','0','important');
      el.style.setProperty('max-height','0','important');
      el.style.setProperty('width','0','important');
      el.style.setProperty('min-width','0','important');
      el.style.setProperty('margin','0','important');
      el.style.setProperty('padding','0','important');
      el.style.setProperty('border','0','important');
      el.style.setProperty('overflow','hidden','important');
      el.style.setProperty('position','static','important');
      el.style.setProperty('float','none','important');
      el.style.setProperty('pointer-events','none','important');
    }catch(e){}
  }
  function restoreCollapsed(el){
    try{
      if(!el || el.nodeType!==1 || el.getAttribute('data-sl-block-empty')!=='1') return;
      el.removeAttribute('data-sl-block-empty');
      var prev = el.__slEmptyPrevStyle;
      if(prev===null || prev===undefined) el.removeAttribute('style'); else el.setAttribute('style', prev);
      try{ el.__slEmptyPrevStyle=null; }catch(e){}
    }catch(e){}
  }
  function collapseAround(parent){
    try{
      var p=parent, depth=0;
      while(p && p.nodeType===1 && p!==document.body && p!==document.documentElement && depth<8){
        var tag=(p.tagName||'').toUpperCase();
        if(tag==='HTML'||tag==='BODY') break;
        if(isOwnNode(p)) break;
        if(p.getAttribute('data-silong-blocked')==='1'){ p=p.parentElement; depth++; continue; }
        if(hasVisibleContent(p)){
          // 还有可见内容：只清理过高的固定占位（如广告位容器剩余高度），不动正常排版
          break;
        }
        var next=p.parentElement;
        collapseEl(p);
        p=next; depth++;
      }
    }catch(e){}
  }
  function sweepEmptyAdBoxes(){
    try{
      var all=document.querySelectorAll('[class],[id]');
      var re=/(^|[\s_-])(ad|ads|adbox|adsbox|adunit|adslot|adwrap|adverts?|advertisement|adsbygoogle|sponsor|sponsored|banner|promo|guanggao|广告)([\s_-]|box|s|slot|wrap|wrapper|container|banner|block|area|unit|space|layer|zone|holder|frame|card|item|list|row|top|bottom|$)/i;
      var n=0;
      for(var i=0;i<all.length && n<800;i++){
        var e=all[i];
        if(!e || isOwnNode(e)) continue;
        var tag=(e.tagName||'').toUpperCase();
        if(tag==='HTML'||tag==='BODY'||tag==='SCRIPT'||tag==='STYLE'||tag==='IMG'||tag==='VIDEO'||tag==='IFRAME') continue;
        if(e.getAttribute('data-silong-blocked')==='1'||e.getAttribute('data-sl-block-empty')==='1'||e.getAttribute('data-sl-jm-keep')==='1') continue;
        var c=(typeof e.className==='string'?e.className:'')+' '+String(e.id||'');
        if(!re.test(c)) continue;
        if(hasVisibleContent(e)) continue;
        var r=null; try{ r=e.getBoundingClientRect(); }catch(err){}
        if(r && r.height<=1) continue;
        collapseEl(e); n++;
      }
    }catch(e){}
  }
  function killElement(el, isDirect){
    try{
      if(!el || el.nodeType!==1) return false;
      if(isOwnNode(el)) return false;
      var tag=(el.tagName||'').toUpperCase();
      if(tag==='SCRIPT'||tag==='NOSCRIPT'||tag==='META'||tag==='BASE') return false;
      if(tag==='STYLE'){
        try{ if(el.sheet) el.sheet.disabled=true; }catch(e){}
        try{ el.media='not all'; }catch(e){}
      }
      if(tag==='LINK'){
        try{ if(/stylesheet/i.test(el.rel||'')) el.disabled=true; }catch(e){}
      }
      if(el===document.documentElement || el===document.body){
        el.setAttribute('data-silong-blocked','1');
        el.style.setProperty('display','none','important');
        el.style.setProperty('visibility','hidden','important');
        el.style.setProperty('height','0','important');
        return true;
      }
      var parent=el.parentNode;
      if(tag==='IMG'||tag==='PICTURE'){ try{ el.setAttribute('src',''); }catch(e){} }
      if(tag==='VIDEO'||tag==='AUDIO'){ try{ el.pause(); el.removeAttribute('src'); }catch(e){} }
      if(tag==='IFRAME'){ try{ el.setAttribute('src','about:blank'); }catch(e){} }
      el.setAttribute('data-silong-blocked','1');
      try{
        el.style.setProperty('display','none','important');
        el.style.setProperty('visibility','hidden','important');
        el.style.setProperty('opacity','0','important');
        el.style.setProperty('height','0','important');
        el.style.setProperty('width','0','important');
        el.style.setProperty('margin','0','important');
        el.style.setProperty('padding','0','important');
        el.style.setProperty('pointer-events','none','important');
      }catch(e){}
      if(parent){
        try{ parent.removeChild(el); }catch(e){}
        collapseAround(parent);
      }
      return true;
    }catch(e){ return false; }
  }
  function cssFor(selectors){
    var out=[];
    for(var i=0;i<selectors.length;i++){
      var s=String(selectors[i]||'').trim();
      if(!s) continue;
      out.push(s+','+s+' *,'+s+'::before,'+s+'::after{display:none!important;visibility:hidden!important;opacity:0!important;height:0!important;max-height:0!important;width:0!important;min-width:0!important;margin:0!important;padding:0!important;border:0!important;overflow:hidden!important;pointer-events:none!important;}');
    }
    return out.join('\n');
  }
  function apply(selectors, directEls){
    selectors = selectors || [];
    try{
      if(window.__slBlockPlusMO){ try{window.__slBlockPlusMO.disconnect();}catch(e){} window.__slBlockPlusMO=null; }
    }catch(e){}
    try{
      var oldCss=document.getElementById('silong-blocked-css-plus'); if(oldCss && oldCss.parentNode) oldCss.parentNode.removeChild(oldCss);
    }catch(e){}
    window.__slBlockPlusSels=selectors.slice();
    // 1) 先把当前实际选中的元素逐个立即移除（不依赖选择器路径，保证零延迟生效）
    if(directEls && directEls.length){
      for(var d=0;d<directEls.length;d++){
        killElement(directEls[d], true);
      }
    }
    // 2) 再按选择器逐个清理（覆盖历史选择器 & 重复元素）
    for(var i=0;i<selectors.length;i++){
      var sel=String(selectors[i]||'').trim();
      if(!sel) continue;
      var list=null;
      try{ list=document.querySelectorAll(sel); }catch(e){ list=null; }
      if(list && list.length){
        var arr=[]; for(var j=0;j<list.length;j++) arr.push(list[j]);
        for(var k=0;k<arr.length;k++) killElement(arr[k], false);
      }
    }
    sweepEmptyAdBoxes();
    // 3) 注入 display:none 规则 + 监听后续动态节点
    var css=cssFor(selectors);
    if(css){
      var st=document.createElement('style'); st.id='silong-blocked-css-plus'; st.type='text/css';
      st.appendChild(document.createTextNode(css));
      try{ (document.head||document.documentElement).appendChild(st); }catch(e){}
    }
    if(selectors.length){
      var pending=false;
      function scanNode(node){
        if(!node || node.nodeType!==1) return;
        if(isOwnNode(node)) return;
        for(var s=0;s<selectors.length;s++){
          var sel=String(selectors[s]||'').trim();
          if(!sel) continue;
          try{ if(node.matches && node.matches(sel)){ killElement(node,false); return; } }catch(e){}
          try{
            var hits=node.querySelectorAll(sel);
            for(var h=0;h<hits.length;h++) killElement(hits[h],false);
          }catch(e){}
        }
      }
      function processMutations(ms){
        for(var m=0;m<ms.length;m++){
          var ns=ms[m].addedNodes;
          if(!ns) continue;
          for(var n=0;n<ns.length;n++){
            var nd=ns[n];
            if(nd && nd.nodeType===1){
              scanNode(nd);
              var up=nd.parentElement, dep=0;
              while(up && up!==document.body && up!==document.documentElement && dep<8){
                if(up.getAttribute && up.getAttribute('data-sl-block-empty')==='1'){
                  if(hasVisibleContent(up)) restoreCollapsed(up);
                }
                up=up.parentElement; dep++;
              }
            }
          }
        }
        sweepEmptyAdBoxes();
      }
      try{
        var mo=new MutationObserver(function(ms){
          if(pending) return;
          pending=true;
          setTimeout(function(){
            pending=false;
            try{ processMutations(ms); }catch(e){}
          }, 40);
        });
        mo.observe(document.documentElement||document,{childList:true,subtree:true});
        window.__slBlockPlusMO=mo;
      }catch(e){}
    }
  }
  window.__slBlockPlus={apply:apply, collapseAround:collapseAround, killElement:killElement};
  window.__slBlockPlusReady=true;
})();