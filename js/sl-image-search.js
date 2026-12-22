/* 巳泷资源库 10.6.2 · 站内以图搜图（本地向量库：IndexedDB 持久化 + 208 维图片视觉向量 + 余弦 KNN） */
(function(){
  'use strict';
  if(window.__SL_IMGSEARCH__) return; window.__SL_IMGSEARCH__=true;
  var DIM=208, DB_NAME='sl_img_vector_db', STORE='kv', CACHE_KEY='index_v1', CACHE_VERSION='sl-imgvec-208-v1';
  var state={status:'idle',items:[],vecs:new Map(),sig:'',error:'',progressText:'',listeners:[],indexPromise:null,lastBlob:null,lastResults:null};
  var catNames={}; try{ (SL.data.categories||[]).forEach(function(c){ catNames[c.id]=c.name; }); }catch(e){}

  // ------------------------------------------------------------ 样式
  var css=document.createElement('style'); css.id='sl-ins-style';
  css.textContent=[
    '.sl-ins{margin:2px 0 4px;padding:11px;border:1.4px solid var(--line2,#6f57c9);border-radius:14px;background:var(--solid,#171024);box-shadow:0 6px 18px rgba(0,0,0,.28);color:var(--text-1,#f5f3ff);display:grid;gap:9px;font-family:inherit}',
    '.sl-ins *{box-sizing:border-box}',
    '.sl-ins__head{display:flex;align-items:center;gap:8px;flex-wrap:wrap}',
    '.sl-ins__title{flex:1;min-width:120px;font-size:.92rem;font-weight:900;letter-spacing:.02em;color:var(--text-1,#f5f3ff)}',
    '.sl-ins__badge{font-size:.64rem;font-weight:800;padding:3px 7px;border-radius:999px;border:1px solid var(--line2,#6f57c9);background:var(--accent-soft,rgba(124,58,237,.18));color:var(--accent-text,#ddd2ff);white-space:nowrap}',
    '.sl-ins__sub{font-size:.7rem;line-height:1.5;color:var(--text-3,#a99fc4);margin:0}',
    '.sl-ins__actions{display:flex;gap:7px;flex-wrap:wrap;align-items:center}',
    '.sl-ins__up{appearance:none;border:1.3px solid #ddd6fe;background:linear-gradient(145deg,#9b84f5,#6d28d9);color:#fff;border-radius:10px;padding:8px 12px;font-size:.76rem;font-weight:900;cursor:pointer;box-shadow:0 4px 12px rgba(91,33,182,.45)}',
    '.sl-ins__up:active{transform:translateY(1px)}',
    '.sl-ins__status{font-size:.7rem;font-weight:700;color:var(--text-2,#c4b6e6);line-height:1.4}',
    '.sl-ins__bar{height:6px;border-radius:999px;background:rgba(124,100,210,.25);overflow:hidden;border:1px solid rgba(124,100,210,.35)}',
    '.sl-ins__bar i{display:block;height:100%;width:0;background:linear-gradient(90deg,#7c3aed,#b69cff);transition:width .16s linear}',
    '.sl-ins__query{display:flex;gap:9px;align-items:center;padding:8px;border:1px solid var(--line,#4d3c8c);border-radius:12px;background:var(--surface,#1e1633)}',
    '.sl-ins__qimg{width:58px;height:58px;border-radius:9px;object-fit:cover;border:1px solid var(--line2,#6f57c9);flex:none;background:#0e0a1a}',
    '.sl-ins__qmeta{flex:1;min-width:0;display:grid;gap:4px}',
    '.sl-ins__qname{font-size:.76rem;font-weight:800;color:var(--text-1,#fff);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}',
    '.sl-ins__chips{display:flex;gap:5px;flex-wrap:wrap}',
    '.sl-ins__chip{font-size:.63rem;font-weight:800;padding:3px 7px;border-radius:8px;border:1px solid var(--line,#5a45ad);background:var(--surface-2,#2a1f48);color:var(--text-2,#e0d6ff)}',
    '.sl-ins__res{display:grid;gap:7px;max-height:336px;overflow:auto;padding-right:2px}',
    '.sl-ins__sum{font-size:.7rem;font-weight:800;color:var(--accent-text,#d7c9ff)}',
    '.sl-ins__card{display:flex;align-items:center;gap:9px;padding:8px;border:1.2px solid var(--line,#4d3c8c);border-radius:12px;background:var(--surface,#1e1633);text-decoration:none;color:inherit;transition:border-color .15s,transform .15s}',
    '.sl-ins__card:hover{border-color:var(--line2,#9b84f5);transform:translateY(-1px)}',
    '.sl-ins__thumb{width:52px;height:52px;border-radius:9px;flex:none;object-fit:cover;border:1px solid var(--line2,#6f57c9);background:#0d0918}',
    '.sl-ins__info{flex:1;min-width:0;display:grid;gap:3px}',
    '.sl-ins__row{display:flex;align-items:center;gap:6px}',
    '.sl-ins__name{flex:1;min-width:0;font-size:.8rem;font-weight:900;color:var(--text-1,#fff);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}',
    '.sl-ins__score{flex:none;font-size:.64rem;font-weight:900;padding:2px 6px;border-radius:999px;background:linear-gradient(145deg,#b69cff,#7c3aed);color:#fff;border:1px solid rgba(237,233,254,.55)}',
    '.sl-ins__desc{font-size:.68rem;line-height:1.42;color:var(--text-3,#a99fc4);display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden}',
    '.sl-ins__cat{font-size:.62rem;font-weight:800;color:var(--accent-text,#c9b8ff)}',
    '.sl-ins__empty{font-size:.74rem;color:var(--text-3,#a99fc4);line-height:1.6;padding:9px;text-align:center;border:1px dashed var(--line,#4d3c8c);border-radius:11px}',
    '.sl-ins__hidden{display:none!important}'
  ].join('\n');
  try{ (document.head||document.documentElement).appendChild(css); }catch(e){}

  function hashStr(s){ var h=2166136261>>>0; s=String(s||''); for(var i=0;i<s.length;i++){ h^=s.charCodeAt(i); h=Math.imul(h,16777619); } return h>>>0; }
  function clamp01(x){ return x<0?0:x>1?1:x; }
  function l2norm(v){ var s=0; for(var i=0;i<v.length;i++) s+=v[i]*v[i]; s=Math.sqrt(s)||1; for(var j=0;j<v.length;j++) v[j]/=s; return v; }
  function dot(a,b){ var s=0; for(var i=0;i<a.length;i++) s+=a[i]*b[i]; return s; }

  // ------------------------------------------------------------ 图片 → 208 维视觉向量
  function describeCanvas(cv){
    var w=cv.width,h=cv.height,ctx=cv.getContext('2d',{willReadFrequently:true});
    var data=ctx.getImageData(0,0,w,h).data, N=8;
    var sums=new Float32Array(N*N*3), counts=new Uint16Array(N*N);
    var hueHist=new Float32Array(12), satSum=0,valSum=0, lumSum=0, lumSq=0, colorful=0, total=0;
    for(var y=0;y<h;y++){
      var gy=Math.min(N-1,Math.floor(y*N/h));
      for(var x=0;x<w;x++){
        var gx=Math.min(N-1,Math.floor(x*N/w)), cell=gy*N+gx, i=(y*w+x)*4;
        var r=data[i]/255,g=data[i+1]/255,b=data[i+2]/255,a=data[i+3]/255;
        // 透明像素按深色底处理
        if(a<.98){ r*=a; g*=a; b*=a; }
        sums[cell*3]+=r; sums[cell*3+1]+=g; sums[cell*3+2]+=b; counts[cell]++;
        var mx=Math.max(r,g,b),mn=Math.min(r,g,b),df=mx-mn;
        var hue=0; if(df>1e-5){ if(mx===r) hue=((g-b)/df+6)%6; else if(mx===g) hue=(b-r)/df+2; else hue=(r-g)/df+4; hue*=60; }
        hueHist[Math.min(11,Math.floor(hue/30))]++;
        var sat=mx>1e-5?df/mx:0;
        satSum+=sat; valSum+=mx; var lum=0.2126*r+0.7152*g+0.0722*b; lumSum+=lum; lumSq+=lum*lum; colorful+=df; total++;
      }
    }
    var v=new Float32Array(DIM), p=0;
    for(var c=0;c<N*N;c++){ var cnt=counts[c]||1; v[p++]=sums[c*3]/cnt; v[p++]=sums[c*3+1]/cnt; v[p++]=sums[c*3+2]/cnt; }
    for(var hb=0;hb<12;hb++) v[p++]=total?hueHist[hb]/total:0;
    var meanLum=lumSum/(total||1), stdLum=Math.sqrt(Math.max(0,lumSq/(total||1)-meanLum*meanLum));
    v[p++]=satSum/(total||1); v[p++]=valSum/(total||1); v[p++]=clamp01(stdLum*2.2); v[p++]=clamp01((colorful/(total||1))*1.6);
    return l2norm(v);
  }
  function centerCropDraw(ctx,img,W,H,S){
    var iw=img.width||img.naturalWidth||W, ih=img.height||img.naturalHeight||H;
    var side=Math.min(iw,ih), sx=(iw-side)/2, sy=(ih-side)/2;
    ctx.clearRect(0,0,S,S); ctx.fillStyle='#0b0715'; ctx.fillRect(0,0,S,S);
    try{ ctx.drawImage(img,sx,sy,side,side,0,0,S,S); }catch(e){}
  }
  function vectorFromBlob(blob){
    return new Promise(function(resolve,reject){
      try{
        var url=URL.createObjectURL(blob), img=new Image();
        img.onload=function(){
          try{
            var cv=document.createElement('canvas'); cv.width=32; cv.height=32;
            var ctx=cv.getContext('2d',{willReadFrequently:true});
            centerCropDraw(ctx,img,32,32,32);
            URL.revokeObjectURL(url); resolve(describeCanvas(cv));
          }catch(e){ URL.revokeObjectURL(url); reject(e); }
        };
        img.onerror=function(){ URL.revokeObjectURL(url); reject(new Error('decode')); };
        img.src=url;
      }catch(e){ reject(e); }
    });
  }

  // ------------------------------------------------------------ 资源卡片 → 程序化视觉封面（真实封面优先）
  var PALETTE={feature:[265,.66,.42],magnet:[222,.55,.38],comic:[285,.68,.48],film:[248,.55,.34],novel:[275,.5,.4],game:[265,.7,.45],design:[312,.58,.48],photo:[196,.55,.44],star:[250,.68,.38],furry:[26,.68,.5],ai:[262,.72,.46],model:[232,.58,.42],source:[224,.42,.36],tool:[210,.46,.4],cloud:[204,.55,.42],update:[284,.62,.46],study:[172,.5,.38],life:[18,.58,.5],'u-a':[154,.5,.36],'u-b':[92,.48,.4],'u-c':[34,.5,.42],'u-d':[280,.45,.42],'u-e':[318,.42,.42],'u-f':[198,.46,.42],'u-g':[236,.58,.42],'u-h':[286,.48,.42],'u-i':[322,.62,.46],'u-j':[252,.56,.4],'u-k':[266,.66,.46],'u-l':[300,.6,.44],'u-m':[286,.62,.46],'u-n':[330,.55,.48],'u-o':[150,.45,.42],'u-p':[214,.5,.42],'u-q':[12,.58,.46],'u-r':[224,.48,.42],'u-s':[244,.48,.4]};
  function itemStyle(item){
    var h1=hashStr(item.key||item.title||'x');
    var pal=PALETTE[item.catId]||[h1%360,.5,.43];
    var hue=(pal[0]+((h1>>>8)%31)-15+360)%360;
    var sat=clamp01(pal[1]+(((h1>>>13)%20)-10)/100);
    var lig=clamp01(pal[2]+(((h1>>>17)%16)-8)/100);
    var hue2=(hue+42+((h1>>>20)%70))%360;
    return {hue:hue,hue2:hue2,sat:sat,lig:lig,angle:(h1%140)-70,seed:h1};
  }
  function hsl(h,s,l,a){ h=((h%360)+360)%360; return 'hsla('+h.toFixed(0)+','+(s*100).toFixed(0)+'%,'+(l*100).toFixed(0)+'%,'+(a==null?1:a)+')'; }
  function paintItemVisual(ctx,item,S){
    if(!ctx) return; var st=itemStyle(item), h1=st.seed;
    ctx.clearRect(0,0,S,S);
    var g=ctx.createLinearGradient(0,0,S,S);
    g.addColorStop(0,hsl(st.hue,st.sat,Math.max(.16,st.lig-.1)));
    g.addColorStop(.52,hsl((st.hue+st.hue2)/2,st.sat*.92,st.lig));
    g.addColorStop(1,hsl(st.hue2,Math.min(.95,st.sat*1.04),Math.max(.2,st.lig+.1)));
    ctx.fillStyle=g; ctx.fillRect(0,0,S,S);
    // 光晕与几何纹理：让卡片具备可检索的色块/明暗布局
    var cx=(h1%60+20)/100*S, cy=((h1>>>5)%60+20)/100*S, r=S*(.36+((h1>>>9)%28)/100);
    var rg=ctx.createRadialGradient(cx,cy,0,cx,cy,r);
    rg.addColorStop(0,hsl((st.hue2+40)%360,.78,.72,.72)); rg.addColorStop(1,hsl((st.hue2+40)%360,.78,.72,0));
    ctx.fillStyle=rg; ctx.fillRect(0,0,S,S);
    ctx.save(); ctx.translate(S/2,S/2); ctx.rotate((st.angle*Math.PI)/180); ctx.translate(-S/2,-S/2);
    ctx.fillStyle=hsl((st.hue+200)%360,.55,.12,.28); ctx.fillRect(-S*.2,S*(.58+((h1>>>11)%12)/100),S*1.5,S*.28);
    ctx.fillStyle=hsl((st.hue2+180)%360,.75,.82,.16); ctx.fillRect(-S*.2,S*(.12+((h1>>>15)%20)/100),S*1.5,S*.09);
    ctx.restore();
    // 中心图标/首字，缩略图更清晰
    var ch=(item.title||'?').trim().charAt(0).toUpperCase();
    if(ch){ ctx.save(); ctx.fillStyle='rgba(255,255,255,.86)'; ctx.textAlign='center'; ctx.textBaseline='middle'; ctx.font='900 '+(S*.38)+'px system-ui,-apple-system,"PingFang SC",Arial,sans-serif'; ctx.shadowColor='rgba(0,0,0,.35)'; ctx.shadowBlur=S*.06; ctx.fillText(ch,S*.5,S*.52); ctx.restore(); }
    // 细描边
    ctx.strokeStyle='rgba(255,255,255,.22)'; ctx.lineWidth=Math.max(1,S/48); ctx.strokeRect(ctx.lineWidth/2,ctx.lineWidth/2,S-ctx.lineWidth,S-ctx.lineWidth);
  }
  function describeItem(item){
    var cv=document.createElement('canvas'); cv.width=32; cv.height=32;
    var ctx=cv.getContext('2d',{willReadFrequently:true});
    paintItemVisual(ctx,item,32);
    return describeCanvas(cv);
  }
  function describeCoverData(cover){
    return new Promise(function(resolve){
      try{
        var blob=dataUriToBlob(cover); if(!blob){ resolve(null); return; }
        vectorFromBlob(blob).then(resolve).catch(function(){ resolve(null); });
      }catch(e){ resolve(null); }
    });
  }
  function dataUriToBlob(uri){
    try{
      var m=/^data:([^;,]+)?(;base64)?,(.*)$/i.exec(uri||''); if(!m) return null;
      var mime=m[1]||'application/octet-stream';
      if(m[2]){ var bin=atob(m[3]), len=bin.length, arr=new Uint8Array(len); for(var i=0;i<len;i++) arr[i]=bin.charCodeAt(i); return new Blob([arr],{type:mime}); }
      return new Blob([decodeURIComponent(m[3])],{type:mime});
    }catch(e){ return null; }
  }

  // ------------------------------------------------------------ IndexedDB 向量库存储
  var dbPromise=null;
  function openDB(){
    if(dbPromise) return dbPromise;
    dbPromise=new Promise(function(resolve){
      try{
        if(!window.indexedDB){ resolve(null); return; }
        var req=indexedDB.open(DB_NAME,1);
        req.onupgradeneeded=function(){ try{ req.result.createObjectStore(STORE); }catch(e){} };
        req.onsuccess=function(){ resolve(req.result); };
        req.onerror=function(){ resolve(null); };
        req.onblocked=function(){ resolve(null); };
      }catch(e){ resolve(null); }
    });
    return dbPromise;
  }
  function idbGet(key){
    return openDB().then(function(db){
      if(!db) return null;
      return new Promise(function(resolve){ try{ var tx=db.transaction(STORE,'readonly'), req=tx.objectStore(STORE).get(key); req.onsuccess=function(){ resolve(req.result||null); }; req.onerror=function(){ resolve(null); }; }catch(e){ resolve(null); } });
    });
  }
  function idbPut(key,val){
    return openDB().then(function(db){
      if(!db) return false;
      return new Promise(function(resolve){ try{ var tx=db.transaction(STORE,'readwrite'); tx.objectStore(STORE).put(val,key); tx.oncomplete=function(){ resolve(true); }; tx.onerror=function(){ resolve(false); }; }catch(e){ resolve(false); } });
    });
  }

  // ------------------------------------------------------------ 向量索引构建 / 载入
  function setStatus(s,text){ state.status=s; if(text!=null) state.progressText=text; emit(); }
  function emit(){ state.listeners.forEach(function(fn){ try{ fn(); }catch(e){} }); }
  function whenAllItems(){
    try{
      var p=SL.data.progress?SL.data.progress():null;
      if(p && p.done && p.failed===0 && SL.data.allItems().length>200) return Promise.resolve(SL.data.allItems());
    }catch(e){}
    return Promise.resolve(SL.data.indexAll?SL.data.indexAll():null).then(function(){ try{ return SL.data.allItems(); }catch(e){ return []; } });
  }
  function ensureIndex(){
    if(state.status==='ready') return Promise.resolve(state);
    if(state.indexPromise) return state.indexPromise;
    setStatus('loading','正在加载站内资源...');
    state.indexPromise=(async function(){
      try{
        var items=await whenAllItems();
        items=(items||[]).filter(function(it){ return it && it.key && (it.title||it.url); });
        state.items=items;
        var sig=CACHE_VERSION+'|'+items.length+'|'+hashStr(items.map(function(x){return x.key;}).join('|')).toString(16);
        state.sig=sig;
        var cache=await idbGet(CACHE_KEY);
        if(cache && cache.sig===sig && cache.keys && cache.data && cache.keys.length===items.length){
          var raw=new Uint8Array(cache.data), map=new Map();
          if(raw.length===items.length*DIM){
            for(var i=0;i<items.length;i++){
              var v=new Float32Array(DIM), off=i*DIM;
              for(var j=0;j<DIM;j++) v[j]=raw[off+j]/255;
              map.set(cache.keys[i],l2norm(v));
            }
            state.vecs=map; setStatus('ready','向量库已就绪'); return state;
          }
        }
        // 重新构建
        var n=items.length, vecs=new Map();
        var buf=new Uint8Array(n*DIM), keys=new Array(n);
        for(var k=0;k<n;k++){
          var it=items[k]; keys[k]=it.key;
          var vec=describeItem(it);
          vecs.set(it.key,vec);
          var o=k*DIM; for(var d=0;d<DIM;d++) buf[o+d]=Math.max(0,Math.min(255,Math.round(vec[d]*255)));
          if(k%240===0){ setStatus('loading','正在建立向量索引 '+(k+1)+' / '+n); await new Promise(function(r){ setTimeout(r,0); }); }
        }
        // 有真实封面的资源：用真实封面图替代程序化视觉向量（最多 10 张，避免拖慢）
        var coverItems=items.filter(function(x){ return x.cover && /^data:image\//i.test(x.cover); }).slice(0,10);
        for(var c=0;c<coverItems.length;c++){
          var ci=coverItems[c], cv=await describeCoverData(ci.cover);
          if(cv){ vecs.set(ci.key,cv); var idx=keys.indexOf(ci.key); if(idx>=0){ var oo=idx*DIM; for(var dd=0;dd<DIM;dd++) buf[oo+dd]=Math.max(0,Math.min(255,Math.round(cv[dd]*255))); } }
        }
        state.vecs=vecs;
        await idbPut(CACHE_KEY,{sig:sig,dim:DIM,keys:keys,data:buf.buffer});
        setStatus('ready','向量库已就绪'); return state;
      }catch(e){
        state.error=e&&e.message?e.message:'index error'; setStatus('error','索引建立失败：'+state.error); return state;
      }finally{ state.indexPromise=null; }
    })();
    return state.indexPromise;
  }
  function ensureIndexBackground(){ if(state.status==='idle'||state.status==='error') ensureIndex(); }

  // ------------------------------------------------------------ 搜索与渲染
  function queryColors(vec){
    // 从向量还原主色倾向：8x8 网格 + 12 色相分布 + 4 统计
    var hueHist=vec.slice(192,204), dominant=0,best=-1;
    for(var i=0;i<12;i++) if(hueHist[i]>best){ best=hueHist[i]; dominant=i; }
    var sat=vec[204], val=vec[205], contrast=vec[206];
    var hue=dominant*30+15;
    var tone=val<.32?'暗调':val>.68?'明亮':'柔和';
    var satL=sat<.22?'低饱和':sat>.55?'高饱和':'中饱和';
    var hueName=dominant<=0||dominant>=11?'红橙':dominant<=2?'暖橙':dominant<=3?'黄绿':dominant<=5?'绿色':dominant<=7?'青蓝':dominant<=9?'蓝紫':'紫红';
    return {hue:hue,dominant:dominant,sat:sat,val:val,contrast:contrast,label:hueName,tone:tone,satL:satL};
  }
  function guessCategories(col){
    var c=col, out=[];
    if(c.val<.3 || c.sat<.16) out=out.concat(['novel','u-h','source','tool','cloud','film']);
    if(c.dominant<=1 || c.dominant>=11) out=out.concat(['film','u-j','music','furry','u-m']);
    else if(c.dominant<=2) out=out.concat(['life','photo','design','u-n','u-o']);
    else if(c.dominant<=4) out=out.concat(['u-a','u-b','study','u-p','life']);
    else if(c.dominant<=7) out=out.concat(['ai','tool','game','design','u-g','film','photo']);
    else if(c.dominant<=9) out=out.concat(['comic','game','u-i','u-k','ai','film']);
    else out=out.concat(['comic','u-i','novel','game','furry','u-h']);
    if(c.sat>.55) out=out.concat(['comic','game','photo','design','u-i']);
    var seen={}, uniq=[]; out.forEach(function(id){ if(!seen[id] && catNames[id]){ seen[id]=1; uniq.push(id); } }); return uniq.slice(0,6);
  }
  function searchVector(qv){
    var col=queryColors(qv), cats=guessCategories(col), boost={}; cats.forEach(function(id){ boost[id]=1; });
    var t0=performance.now(), arr=[];
    state.items.forEach(function(item){
      var v=state.vecs.get(item.key); if(!v) return;
      var sim=dot(qv,v);
      if(boost[item.catId]) sim+=.028;
      arr.push({item:item,sim:sim});
    });
    arr.sort(function(a,b){ return b.sim-a.sim; });
    // 让结果类别更均衡：每个分类最多 3 个，优先高分
    var picked=[], count={}, lastCat=null;
    for(var i=0;i<arr.length && picked.length<14;i++){
      var r=arr[i], cid=r.item.catId||'other';
      if((count[cid]||0)>=3) continue;
      count[cid]=(count[cid]||0)+1; picked.push(r);
    }
    return {results:picked,col:col,cats:cats,ms:Math.max(1,Math.round(performance.now()-t0)),total:arr.length};
  }
  function thumbFor(item,size){
    if(item.cover && /^data:image\//i.test(item.cover)){
      var im=document.createElement('img'); im.className='sl-ins__thumb'; im.alt=''; im.src=item.cover; im.width=size; im.height=size; return im;
    }
    var cv=document.createElement('canvas'); cv.className='sl-ins__thumb'; cv.width=size*2; cv.height=size*2; cv.style.width=size+'px'; cv.style.height=size+'px';
    paintItemVisual(cv.getContext('2d'),item,size*2); return cv;
  }

  // ------------------------------------------------------------ 面板 UI
  var panel=null, panelParts={};
  function buildPanel(){
    var root=document.createElement('section'); root.className='sl-ins'; root.id='sl-ins-panel'; root.setAttribute('aria-label','站内以图搜图');
    var head=document.createElement('div'); head.className='sl-ins__head';
    var title=document.createElement('div'); title.className='sl-ins__title'; title.textContent='站内以图搜图';
    var badge=document.createElement('span'); badge.className='sl-ins__badge'; badge.textContent='本地向量库 · '+DIM+' 维';
    head.appendChild(title); head.appendChild(badge); root.appendChild(head);
    var sub=document.createElement('p'); sub.className='sl-ins__sub'; sub.textContent='上传图片，用视觉向量在站内资源里找相似内容；索引保存在本机 IndexedDB。'; root.appendChild(sub);
    var actions=document.createElement('div'); actions.className='sl-ins__actions';
    var upBtn=document.createElement('button'); upBtn.type='button'; upBtn.className='sl-ins__up'; upBtn.textContent='上传图片搜索';
    var file=document.createElement('input'); file.type='file'; file.accept='image/*'; file.hidden=true; file.setAttribute('aria-hidden','true');
    upBtn.addEventListener('click',function(e){ e.preventDefault(); e.stopPropagation(); file.click(); });
    file.addEventListener('change',function(){ var f=file.files&&file.files[0]; file.value=''; if(f) runFile(f); });
    actions.appendChild(upBtn); actions.appendChild(file);
    var status=document.createElement('span'); status.className='sl-ins__status'; status.textContent='首次使用会建立本地向量索引'; actions.appendChild(status);
    root.appendChild(actions);
    var barWrap=document.createElement('div'); barWrap.className='sl-ins__bar'; var barFill=document.createElement('i'); barWrap.appendChild(barFill); root.appendChild(barWrap);
    var query=document.createElement('div'); query.className='sl-ins__query sl-ins__hidden';
    var qimg=document.createElement('img'); qimg.className='sl-ins__qimg'; qimg.alt='查询图片预览'; query.appendChild(qimg);
    var qmeta=document.createElement('div'); qmeta.className='sl-ins__qmeta';
    var qname=document.createElement('div'); qname.className='sl-ins__qname'; qmeta.appendChild(qname);
    var chips=document.createElement('div'); chips.className='sl-ins__chips'; qmeta.appendChild(chips);
    query.appendChild(qmeta); root.appendChild(query);
    var resWrap=document.createElement('div'); resWrap.className='sl-ins__res sl-ins__hidden'; root.appendChild(resWrap);
    var empty=document.createElement('div'); empty.className='sl-ins__empty'; empty.textContent='上传一张图片后，结果会显示在这里。'; root.appendChild(empty);
    panelParts={root:root,status:status,barWrap:barWrap,barFill:barFill,query:query,qimg:qimg,qname:qname,chips:chips,resWrap:resWrap,empty:empty,file:file,upBtn:upBtn};
    state.listeners.push(updatePanelStatus);
    return root;
  }
  function updatePanelStatus(){
    if(!panelParts.root) return;
    var p=panelParts;
    if(state.status==='idle'){ p.status.textContent='首次使用会建立本地向量索引'; p.barWrap.classList.add('sl-ins__hidden'); }
    else if(state.status==='loading'){
      p.status.textContent=state.progressText||'正在建立向量索引...'; p.barWrap.classList.remove('sl-ins__hidden');
      var m=/(\d+)\s*\/\s*(\d+)/.exec(state.progressText||''); var pct=m?Math.round((+m[1])/(+m[2])*100):18;
      if(pct<6) pct=6; p.barFill.style.width=Math.min(100,pct)+'%';
    }else if(state.status==='ready'){
      p.status.textContent='索引就绪：'+state.items.length+' 个资源 · '+DIM+' 维 · 已缓存本地'; p.barWrap.classList.add('sl-ins__hidden');
    }else{
      p.status.textContent=state.progressText||'向量索引不可用'; p.barWrap.classList.add('sl-ins__hidden');
    }
  }
  function closeSearchModal(){
    try{
      var m=document.querySelector('.layer[data-layer="search"] .smodal,.layer--modal.is-open .smodal'); if(!m) return;
      var layer=m.closest('.layer');
      var btn=(layer&&layer.querySelector('.panel__close'))||m.querySelector('.smodal__close,.panel__close,[aria-label="关闭"]');
      if(btn){ btn.click(); return; }
      document.dispatchEvent(new KeyboardEvent('keydown',{key:'Escape',bubbles:true}));
    }catch(e){}
  }
  function renderQuery(blob,name,info){
    var p=panelParts; if(!p.root) return;
    try{ if(p.qimg.dataset.url) URL.revokeObjectURL(p.qimg.dataset.url); }catch(e){}
    var url=URL.createObjectURL(blob); p.qimg.dataset.url=url; p.qimg.src=url;
    p.qname.textContent=name||'查询图片';
    p.chips.innerHTML='';
    if(info){
      [info.col.label, info.col.tone, info.col.satL].forEach(function(t){ var s=document.createElement('span'); s.className='sl-ins__chip'; s.textContent=t; p.chips.appendChild(s); });
      info.cats.forEach(function(id){ var s=document.createElement('span'); s.className='sl-ins__chip'; s.textContent=catNames[id]||id; p.chips.appendChild(s); });
    }
    p.query.classList.remove('sl-ins__hidden');
  }
  function renderResults(blob,name,qv,info){
    var p=panelParts; if(!p.root) return;
    renderQuery(blob,name,info);
    var res=searchVector(qv), list=p.resWrap; list.innerHTML='';
    list.classList.remove('sl-ins__hidden'); p.empty.classList.add('sl-ins__hidden');
    var sum=document.createElement('div'); sum.className='sl-ins__sum'; sum.textContent='找到 '+res.results.length+' 个相似资源 · 用时 '+res.ms+'ms · 已按视觉向量相似度排序'; list.appendChild(sum);
    if(!res.results.length){ p.empty.classList.remove('sl-ins__hidden'); p.empty.textContent='没有找到相似资源，换一张试试。'; return; }
    var min=res.results[res.results.length-1].sim, max=res.results[0].sim, span=Math.max(.001,max-min);
    res.results.forEach(function(r){
      var it=r.item, href=it.safeUrl||it.url||'';
      var card=document.createElement(href?'a':'div'); card.className='sl-ins__card';
      if(href){ card.href=href; try{ card.target='_blank'; card.rel='noopener noreferrer'; }catch(e){} card.addEventListener('click',function(){ setTimeout(closeSearchModal,50); }); }
      card.appendChild(thumbFor(it,52));
      var infoBox=document.createElement('div'); infoBox.className='sl-ins__info';
      var row=document.createElement('div'); row.className='sl-ins__row';
      var nm=document.createElement('div'); nm.className='sl-ins__name'; nm.textContent=it.title||it.key; row.appendChild(nm);
      var pct=Math.round(60+clamp01((r.sim-min)/span)*35);
      var sc=document.createElement('span'); sc.className='sl-ins__score'; sc.textContent=pct+'% 匹配'; row.appendChild(sc);
      infoBox.appendChild(row);
      var cat=document.createElement('div'); cat.className='sl-ins__cat'; cat.textContent=(catNames[it.catId]||it.catId||'资源')+(it.desc?' · ':'');
      infoBox.appendChild(cat);
      var ds=document.createElement('div'); ds.className='sl-ins__desc'; ds.textContent=it.desc||it.url||''; infoBox.appendChild(ds);
      card.appendChild(infoBox); list.appendChild(card);
    });
  }
  function runFile(file){
    if(!file){ return; }
    if(!/^image\//i.test(file.type||'') && !/\.(png|jpe?g|webp|gif|bmp|avif)$/i.test(file.name||'')){ SL.toast&&SL.toast('请选择图片文件',{type:'warn'}); return; }
    if(file.size>25*1024*1024){ SL.toast&&SL.toast('图片超过 25MB，请换小一点的',{type:'warn'}); return; }
    runBlob(file,file.name||'查询图片');
  }
  async function runBlob(blob,name){
    if(!panelParts.root) return;
    state.lastBlob={blob:blob,name:name||'查询图片'};
    panelParts.empty.textContent='正在分析图片并检索向量库...';
    try{
      var qv=await vectorFromBlob(blob);
      await ensureIndex();
      if(state.status!=='ready' || !state.vecs.size){ panelParts.empty.textContent='向量索引暂不可用：'+(state.error||'未知错误'); return; }
      var col=queryColors(qv), cats=guessCategories(col);
      var res=searchVector(qv);
      renderResults(blob,name||'查询图片',qv,{col:col,cats:cats,ms:res.ms,total:res.total});
    }catch(e){
      panelParts.empty.textContent='图片解析失败，请换一张普通 JPG/PNG/WebP 图片。';
    }
  }
  async function fetchUrlBlob(url){
    url=String(url||'').trim(); if(!/^https?:\/\//i.test(url)) return null;
    try{ var r=await fetch(url,{headers:{'Accept':'image/*'}}); if(r.ok) return await r.blob(); }catch(e){}
    try{ var r2=await fetch('https://api.allorigins.win/raw?url='+encodeURIComponent(url)); if(r2.ok){ var b=await r2.blob(); if(b.size>0) return b; } }catch(e){}
    return null;
  }
  async function runUrl(url){
    var blob=await fetchUrlBlob(url); if(!blob || !/^image\//i.test(blob.type||'')){ return; }
    runBlob(blob,url.split('/').pop().split('?')[0]||'网络图片');
  }
  function bindExistingControls(area){
    try{
      if(area.__slInsBound) return; area.__slInsBound=true;
      var fileInputs=area.querySelectorAll('input[type="file"]');
      fileInputs.forEach(function(fi){
        if(fi.__slInsHook) return; fi.__slInsHook=true;
        fi.addEventListener('change',function(){ var f=fi.files&&fi.files[0]; if(f) runFile(f); });
      });
      var urlInput=area.querySelector('input[type="url"]');
      if(urlInput && !urlInput.__slInsHook){
        urlInput.__slInsHook=true;
        urlInput.addEventListener('input',debounce(function(){ var u=normalizeImgUrl(urlInput.value); if(u) runUrl(u); },420));
      }
      var preview=area.querySelector('.smodal__preview');
      if(preview){
        var lastSrc='';
        var mo=new MutationObserver(function(){
          var img=preview.querySelector('img'); if(!img) return;
          var src=img.getAttribute('src')||''; if(!src || src===lastSrc) return; lastSrc=src;
          if(preview.hidden) return;
          if(/^blob:/i.test(src)){ fetch(src).then(function(r){ return r.blob(); }).then(function(b){ runBlob(b,'粘贴 / 选择的图片'); }).catch(function(){}); }
          else if(/^data:image\//i.test(src)){ var b=dataUriToBlob(src); if(b) runBlob(b,'图片'); }
          else if(/^https?:/i.test(src)){ runUrl(src); }
        });
        mo.observe(preview,{childList:true,subtree:true,attributes:true,attributeFilter:['src','hidden']});
        preview.__slInsMo=mo;
      }
    }catch(e){}
  }
  function normalizeImgUrl(v){ v=String(v||'').trim(); if(!v) return ''; if(/^https?:\/\//i.test(v)) return v; if(/^\/\//.test(v)) return 'https:'+v; return ''; }
  function debounce(fn,ms){ var t=null; return function(){ var a=arguments,c=this; clearTimeout(t); t=setTimeout(function(){ fn.apply(c,a); },ms); }; }
  function injectPanel(){
    try{
      var area=document.querySelector('.smodal__image'); if(!area) return;
      if(!area.querySelector('#sl-ins-panel')){
        panel=buildPanel(); area.insertBefore(panel,area.firstChild);
        updatePanelStatus();
        ensureIndexBackground();
      } else { panel=area.querySelector('#sl-ins-panel'); }
      bindExistingControls(area);
      // 面板内支持拖拽 / 粘贴
      if(!area.__slInsDrop){
        area.__slInsDrop=true;
        area.addEventListener('dragover',function(e){ e.preventDefault(); });
        area.addEventListener('drop',function(e){ var f=e.dataTransfer&&e.dataTransfer.files&&e.dataTransfer.files[0]; if(f && /^image\//i.test(f.type)){ e.preventDefault(); e.stopPropagation(); runFile(f); } },true);
      }
    }catch(e){}
  }
  // 自动注入到已存在的弹窗 / 监听弹窗打开
  var obs=new MutationObserver(function(){ if(document.querySelector('.smodal__image')) injectPanel(); });
  try{ obs.observe(document.body,{childList:true,subtree:true}); }catch(e){}
  if(document.readyState==='loading') document.addEventListener('DOMContentLoaded',injectPanel); else injectPanel();
  try{ window.addEventListener('paste',function(e){ if(!document.querySelector('.smodal__image')) return; var items=(e.clipboardData&&e.clipboardData.items)||[]; for(var i=0;i<items.length;i++){ if(items[i].type&&/^image\//.test(items[i].type)){ var f=items[i].getAsFile(); if(f){ runFile(f); break; } } } }); }catch(e){}

  window.SLImageSearch={
    version:'10.6.2', dim:DIM,
    open:function(){ try{ SL.searchUI.openModal('image'); }catch(e){} injectPanel(); },
    ensureIndex:ensureIndex, searchBlob:runBlob, searchFile:runFile, searchUrl:runUrl,
    stats:function(){ return {status:state.status, items:state.items.length, vectors:state.vecs.size, sig:state.sig, error:state.error}; },
    _describeCanvas:describeCanvas
  };
})();
