.class public final Lsilong/gay/MediaDownloadHelper;
.super Ljava/lang/Object;
.source "MediaDownloadHelper.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lsilong/gay/MediaDownloadHelper$PageState;,
        Lsilong/gay/MediaDownloadHelper$AttachInfo;,
        Lsilong/gay/MediaDownloadHelper$Host;,
        Lsilong/gay/MediaDownloadHelper$Bridge;,
        Lsilong/gay/MediaDownloadHelper$MediaItem;,
        Lsilong/gay/MediaDownloadHelper$Sniffed;,
        Lsilong/gay/MediaDownloadHelper$HlsPick;,
        Lsilong/gay/MediaDownloadHelper$HlsMedia;,
        Lsilong/gay/MediaDownloadHelper$HlsSeg;,
        Lsilong/gay/MediaDownloadHelper$DlProbe;,
        Lsilong/gay/MediaDownloadHelper$RangeUnsupported;,
        Lsilong/gay/MediaDownloadHelper$TrackCursor;
    }
.end annotation


# static fields
.field private static final APP_PREFS:Ljava/lang/String; = "app_prefs"

.field private static final ATTACHED:Ljava/util/WeakHashMap;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/WeakHashMap<",
            "Landroid/webkit/WebView;",
            "Lsilong/gay/MediaDownloadHelper$AttachInfo;",
            ">;"
        }
    .end annotation
.end field

.field private static final BRIDGE_NAME:Ljava/lang/String; = "SilongMediaProbe"

.field private static final BRIDGE_REF:Ljava/lang/String; = "window.SilongMediaProbe"

.field private static final HLS_CHANNEL:Ljava/lang/String; = "silong_media_download"

.field private static final HLS_NOTIFY_ID:I = 0x2455

.field private static final JS_HOOK:Ljava/lang/String;

.field private static final JS_HOOK_P1:Ljava/lang/String; = "(function(){if(window.__silongMediaHookV2)return;window.__silongMediaHookV2=true;var B=window.SilongMediaProbe;if(!B){B={onTouchProbe:function(){},clearTouchProbe:function(){},onMediaLongPress:function(){},onBlobDownload:function(){},onMediaQuickDownload:function(){},onLongPressBlock:function(){},onBlockBlank:function(){},setAttachButtons:function(){},onMagnetLink:function(){}};}var OV=false;var OV_MODE=\"buttons\";var OV_ATTACH=true;var OV_TICK=0;var OV_SCROLLING=0;var OV_MAP=null;var OV_ITEMS=[];var OV_LAYER=null;var OV_TIMER=null;var OV_SCAN_TIMER=null;var OV_MUT=null;var OV_LISTEN=false;var OV_RAF=0;var OV_SCAN_DEBOUNCE=null;var BL_HL=null;var BL_HL_T=null;var BL_PREV=null;var SUPPRESS_UNTIL=0;var LAST_LP_EL=null;var LAST_LP_AT=0;var LONG=520;var timer=null;var sx=0,sy=0,lastEl=null,longFired=false;var MEDIA_RE=/\\.(jpg|jpeg|png|gif|webp|bmp|svg|avif|heic|tiff?|ico|mp4|m4v|webm|mkv|mov|avi|flv|wmv|ts|m3u8|mpd|3gp|mp3|m4a|aac|ogg|oga|wav|flac|opus|amr|zip|rar|7z|tar|gz|apk|pdf|docx?|xlsx?|pptx?|epub|txt|torrent)(\\?|#|$)/i;function abs(u){try{return new URL(u,location.href).href}catch(e){return u||\'\'}}function isMediaUrl(u){if(!u)return false;var s=String(u).toLowerCase();return /\\.(m3u8|mpd|mp4|m4v|m4s|webm|mov|mkv|flv|wmv|avi|ts|mp3|m4a|aac|ogg|oga|wav|flac|opus|amr|gif|jpg|jpeg|png|webp|bmp|avif|svg)(\\?|#|$)/.test(s)||s.indexOf(\'.m3u8?\')>=0||s.indexOf(\'.mp4?\')>=0||s.indexOf(\'video.twimg.com/\')>=0||s.indexOf(\'pbs.twimg.com/media/\')>=0||s.indexOf(\'format=jpg\')>=0||s.indexOf(\'format=png\')>=0||s.indexOf(\'format=webp\')>=0||s.indexOf(\'videoplayback\')>=0;}function bgOf(el){try{var st=getComputedStyle(el);var bg=st&&st.backgroundImage;if(!bg||bg===\'none\')return \'\';var i=bg.indexOf(\'url(\');if(i<0)return \'\';var v=bg.slice(i+4).trim();if(v.charAt(v.length-1)===\')\')v=v.slice(0,-1).trim();var q=v.charAt(0);if(q===\'\"\'||q===\"\'\"){var e=v.lastIndexOf(q);if(e>0)v=v.slice(1,e);}v=v.trim();return v;}catch(e){return \'\'}}function videoInfo(n){var u=n.currentSrc||n.src||n.getAttribute(\'src\')||\'\';var arr=[];try{n.querySelectorAll(\'source\').forEach(function(s){var x=s.src||s.getAttribute(\'src\');if(x)arr.push(abs(x))})}catch(e){}return {url:abs(u),sources:arr,type:\'video\',mime:\'\',poster:n.poster||n.getAttribute(\'poster\')||\'\',duration:n.duration||0,width:n.videoWidth||0,height:n.videoHeight||0};}function findNearVideo(el){try{var r=el&&el.getBoundingClientRect?el.getBoundingClientRect():null;var p=el;for(var k=0;k<5&&p;k++,p=p.parentElement){var vs=p.querySelectorAll?p.querySelectorAll(\'video\'):[];for(var i=0;i<vs.length;i++){var v=vs[i];var vr=v.getBoundingClientRect();if(r&&r.width>0&&r.height>0&&vr.width>0&&vr.height>0){var ox=Math.max(0,Math.min(r.right,vr.right)-Math.max(r.left,vr.left));var oy=Math.max(0,Math.min(r.bottom,vr.bottom)-Math.max(r.top,vr.top));if(ox*oy>Math.min(r.width*r.height,vr.width*vr.height)*0.22)return v;}else if(v.currentSrc||v.src)return v;}}return null}catch(e){return null}}function mediaOf(el){ try{if(!el)return null;if(el.nodeType===3)el=el.parentNode;var n=el,up=0; while(n&&n.nodeType===1&&up<7){var tag=(n.tagName||\'\').toLowerCase();  if(tag===\'video\'){return videoInfo(n);}  if(tag===\'audio\'){var au=n.currentSrc||n.src||n.getAttribute(\'src\')||\'\';var a2=[];try{n.querySelectorAll(\'source\').forEach(function(s){var x=s.src||s.getAttribute(\'src\');if(x)a2.push(abs(x))})}catch(e){}return {url:abs(au),sources:a2,type:\'audio\',duration:n.duration||0};}  if(tag===\'source\'){var su=n.src||n.getAttribute(\'src\')||\'\';if(su){var par=n.parentElement;var pt=par?(par.tagName||\'\').toLowerCase():\'\';return {url:abs(su),type:pt===\'audio\'?\'audio\':\'video\',sources:[abs(su)]};}}  if(tag===\'img\'){var nv=findNearVideo(n);if(nv)return videoInfo(nv);var iu=n.currentSrc||n.src||n.getAttribute(\'data-src\')||n.getAttribute(\'data-original\')||n.getAttribute(\'data-url\')||\'\';if(!iu){try{var srcset=n.getAttribute(\'srcset\')||\'\';if(srcset){var p=srcset.split(\',\');iu=(p[p.length-1]||\'\').trim().split(\' \')[0];}}catch(e){}}    if(iu)return {url:abs(iu),type:\'image\',width:n.naturalWidth||0,height:n.naturalHeight||0,alt:n.alt||\'\',srcset:!!n.getAttribute(\'srcset\')};}  if(tag===\'picture\'){var im=n.querySelector(\'img\');if(im)return mediaOf(im);}  if(tag===\'canvas\'){try{var cu=n.toDataURL(\'image/png\');if(cu&&cu.length>30)return {url:\'\',dataUrl:cu,type:\'image\',mime:\'image/png\'}}catch(e){}return null;}  if(tag===\'image\'){var hu=n.getAttribute(\'href\')||n.getAttribute(\'xlink:href\')||\'\';if(hu)return {url:abs(hu),type:\'image\'};}  if(tag===\'a\'){var h=n.href||n.getAttribute(\'href\')||\'\';if(h){var lh=h.toLowerCase();if(lh.indexOf(\'magnet:\')===0||lh.indexOf(\'ftp://\')===0||lh.indexOf(\'ed2k://\')===0||lh.indexOf(\'thunder://\')===0||lh.indexOf(\'xunlei://\')===0||MEDIA_RE.test(lh)){var t=mediaTypeByUrl(h);return {url:abs(h),type:t,name:n.getAttribute(\'download\')||\'\',source:\'\u94fe\u63a5\u76ee\u6807\'};}}}  if((tag===\'div\'||tag===\'section\'||tag===\'span\'||tag===\'button\')&&n.querySelector){var qv=n.querySelector(\'video\');if(qv){var cn=String(n.className||\'\');var vc=String(qv.className||\'\');if(/player|video|media|overlay|cover|poster|shaka|jw|plyr|vjs/i.test(cn+\' \'+vc)||(n.querySelectorAll(\'video\').length===1&&n.querySelectorAll(\'img\').length===0&&n.getBoundingClientRect().height>0))return videoInfo(qv);}}  var bg=bgOf(n);if(bg&&(/^https?:|^data:image|^blob:/i.test(bg)||isMediaUrl(bg))&&!(findNearVideo(n))){return {url:abs(bg),type:\'image\',source:\'\u80cc\u666f\u56fe\'};}  n=n.parentElement;up++; } }catch(e){}return null;}function mediaTypeByUrl(u){var s=String(u||\'\').toLowerCase();if(s.indexOf(\'magnet:\')===0||/\\.torrent(\\?|$)/.test(s))return \'magnet\';if(/\\.(mp3|m4a|aac|ogg|oga|wav|flac|opus|amr)(\\?|#|$)/.test(s))return \'audio\';if(/\\.(mp4|m4v|webm|mkv|mov|avi|flv|wmv|ts|m3u8|mpd|3gp)(\\?|#|$)/.test(s)||s.indexOf(\'video.twimg.com/\')>=0)return \'video\';if(/\\.(jpg|jpeg|png|gif|webp|bmp|svg|avif|heic|tiff?|ico)(\\?|#|$)/.test(s))return \'image\';return \'file\';}function collectResources(){var out=[],imgs=[],seen={};function add(u,isImg){if(!u)return;try{u=abs(u)}catch(e){}if(!u||seen[u])return;if(!/^https?:/i.test(u))return;seen[u]=1;(isImg?imgs:out).push(u);} function isStreamUrl(u){var l=String(u||\'\').toLowerCase();if(/\\.(m4s|ts)(\\?|#|$)/.test(l))return false;if(/\\.(jpg|jpeg|png|webp|gif|bmp|svg|avif|ico)(\\?|#|$)/.test(l)||l.indexOf(\'format=jpg\')>=0||l.indexOf(\'format=png\')>=0||l.indexOf(\'format=webp\')>=0||l.indexOf(\'pbs.twimg.com/media/\')>=0)return false;return /\\.(m3u8|mp4|m4v|webm|mov)(\\?|#|$)/.test(l)||l.indexOf(\'.m3u8?\')>=0||l.indexOf(\'.mp4?\')>=0||l.indexOf(\'video.twimg.com/\')>=0||l.indexOf(\'videoplayback\')>=0||l.indexOf(\'/hls/\')>=0||l.indexOf(\'/m3u8/\')>=0||l.indexOf(\'manifest.mpd\')>=0;} try{performance.getEntriesByType(\'resource\').forEach(function(e){var n=e.name||\'\';if(!isMediaUrl(n))return;add(n,!isStreamUrl(n));});}catch(e){} try{document.querySelectorAll(\'video,audio,source\').forEach(function(v){var x=v.currentSrc||v.src||v.getAttribute(\'src\');if(x)add(x,false);v.querySelectorAll&&v.querySelectorAll(\'source\').forEach(function(s){var y=s.src||s.getAttribute(\'src\');if(y)add(y,false)});});}catch(e){} try{var html=\'\';try{html=document.documentElement?document.documentElement.innerHTML:\'\';}catch(e){}if(html){html=html.replace(/\\\\\\//g,\'/\').replace(/\\\\u0026/g,\'&\').replace(/&amp;/g,\'&\');var re=/https?:\\/\\/[^\\s\"\'<>\\\\]+?\\.(?:m3u8|mp4)(?:\\?[^\\s\"\'<>\\\\]*)?/gi;var mm,guard=0;while((mm=re.exec(html))&&guard<600){guard++;var uu=mm[0];if(/video\\.twimg\\.com/i.test(uu)||/\\/vid\\/avc1\\//i.test(uu)||/amplify_video|ext_tw_video/i.test(uu))add(uu,false);}var tw=/https?:\\/\\/video\\.twimg\\.com\\/[^\\s\"\'<>\\\\]+?(?:\\.mp4|\\.m3u8|\\/pl\\/[^\\s\"\'<>\\\\]+)/gi;var tg=0;while((mm=tw.exec(html))&&tg<300){tg++;add(mm[0],false);}}}catch(e){} try{document.querySelectorAll(\'img\').forEach(function(im){var x=im.currentSrc||im.src;if(x&&isMediaUrl(x))add(x,true);});}catch(e){} return out.concat(imgs).slice(0,80);}function buildInfo(el){var info=mediaOf(el);if(!info)return null;info.page={url:location.href,title:document.title||\'\'};info.resources=collectResources();info.time=Date.now(); if((!info.url||info.url.indexOf(\'blob:\')===0)&&info.type===\'video\'){try{var v=el&&el.tagName&&el.tagName.toLowerCase()===\'video\'?el:(el&&el.closest?el.closest(\'video\'):null);if(v&&v.poster)info.poster=v.poster;}catch(e){}}return info;}function sendProbe(el){try{var info=buildInfo(el);if(info&&info.type){B.onTouchProbe(JSON.stringify(info));}else{B.clearTouchProbe();}}catch(e){}}function dataFromBlobOrData(info,done){var u=info&&info.url||\'\';if(!u)return done(); if(u.indexOf(\'data:\')===0){info.dataUrl=u;return done();} if(info&&(info.type===\'video\'||info.type===\'audio\'))return done(); if(u.indexOf(\'blob:\')===0){try{fetch(u).then(function(r){return r.blob()}).then(function(b){if(b&&b.size>6*1024*1024)return done();var fr=new FileReader();fr.onload=function(){info.dataUrl=String(fr.result||\'\');if(b&&b.type)info.mime=b.type;done();};fr.onerror=function(){done()};fr.readAsDataURL(b);}).catch(function(){done()});}catch(e){done();}return;} done();}function blockSelector(el){try{if(!el||el.nodeType!==1)return \'\';var path=[],cur=el,d=0;while(cur&&cur.nodeType===1&&d<10){if(cur===document.body){path.unshift(\'body\');break;}if(cur===document.documentElement)break;var id=cur.getAttribute?cur.getAttribute(\'id\')||\'\':\'\';if(id&&/^[A-Za-z][A-Za-z0-9_-]{0,40}$/.test(id)){try{if(document.querySelectorAll(\'#\'+id).length===1){path.unshift(\'#\'+id);break;}}catch(e){}}var tag=cur.tagName.toLowerCase();var p=cur.parentNode;if(!p)break;var same=[],all=p.children||[];for(var i=0;i<all.length;i++){if(all[i].tagName===cur.tagName)same.push(all[i]);}var idx=same.indexOf(cur)+1;path.unshift(tag+(same.length>1?\':nth-of-type(\'+idx+\')\':\'\'));cur=p;d++;}return path.join(\'>\');}catch(e){return \'\';}}\nfunction blockLabel(el){try{var tag=(el.tagName||\'div\').toLowerCase();var s=tag;var id=el.id||\'\';if(id)s+=\'#\'+id;var cls=el.className;if(cls&&typeof cls===\'string\'){var c=cls.trim().split(/\\s+/).filter(function(x){return x&&x.length<24}).slice(0,3);if(c.length)s+=\'.\'+c.join(\'.\');}var txt=(el.innerText||el.textContent||\'\').replace(/\\s+/g,\' \').trim();if(txt)s+=\' \u00b7 \'+txt.substring(0,26);return s.substring(0,90);}catch(e){return \'\u9875\u9762\u5143\u7d20\';}}\nfunction blockKind(el){try{var tag=(el.tagName||\'\').toLowerCase();var src=((el.currentSrc||el.src||\'\')+\'\').toLowerCase();if(tag===\'img\')return /\\.gif(\\?|$)|data:image\\/gif/i.test(src)?\'GIF \u52a8\u56fe\':\'\u56fe\u7247\';if(tag===\'video\'||tag===\'source\'||tag===\'picture\')return \'\u89c6\u9891/\u5a92\u4f53\';if(tag===\'svg\'||tag===\'canvas\')return \'\u56fe\u5f62/\u52a8\u56fe\';var cls=((typeof el.className===\'string\'?el.className:\'\')+\' \'+(el.id||\'\')).toLowerCase();if(/ad[-_]|ads|advert|sponsor|banner|promo|popup|modal|recommend/.test(cls))return \'\u5e7f\u544a/\u63a8\u5e7f\';if(el.closest&&el.closest(\'a\'))return \'\u94fe\u63a5\';if((el.children&&el.children.length===0)&&(el.textContent||\'\').trim())return \'\u6587\u5b57\';if(el.querySelector&&el.querySelector(\'img\'))return \'\u56fe\u7247\u533a\u5757\';if(el.querySelector&&el.querySelector(\'video\'))return \'\u89c6\u9891\u533a\u5757\';return \'\u5143\u7d20/\u6837\u5f0f\';}catch(e){return \'\u5143\u7d20\';}}\nfunction clearBlockHighlight(){try{if(BL_HL_T){clearTimeout(BL_HL_T);BL_HL_T=null;}if(BL_HL&&BL_HL.style){if(BL_PREV){if(BL_PREV.outline)BL_HL.style.setProperty(\'outline\',BL_PREV.outline);else BL_HL.style.removeProperty(\'outline\');if(BL_PREV.offset)BL_HL.style.setProperty(\'outline-offset\',BL_PREV.offset);else BL_HL.style.removeProperty(\'outline-offset\');if(BL_PREV.filter)BL_HL.style.setProperty(\'filter\',BL_PREV.filter);else BL_HL.style.removeProperty(\'filter\');}else{BL_HL.style.removeProperty(\'outline\');BL_HL.style.removeProperty(\'outline-offset\');BL_HL.style.removeProperty(\'filter\');}}BL_HL=null;BL_PREV=null;}catch(e){}}\nwindow.__slClearBlockHighlight=clearBlockHighlight;\nfunction fireLongPress(el){try{if(!el)return;if(window._blockSelectActive||window._silongPreOn)return;if(el.nodeType===3)el=el.parentNode;if(LAST_LP_EL===el&&Date.now()-LAST_LP_AT<900)return;LAST_LP_EL=el;LAST_LP_AT=Date.now();if(el.__slOvBtn||(el.closest&&el.closest(\'#__slMediaOverlayLayer\'))||(el.closest&&el.closest(\'#__slReaderHost\')))return;if(el.nodeType===3)el=el.parentNode;if(!el||el.nodeType!==1)return;if(el===document.body||el===document.documentElement){try{if(B.onBlockBlank)B.onBlockBlank();}catch(e){}return;}el.scrollIntoView;clearBlockHighlight();BL_HL=el;try{BL_PREV={outline:el.style.getPropertyValue(\'outline\'),offset:el.style.getPropertyValue(\'outline-offset\'),filter:el.style.getPropertyValue(\'filter\')};el.style.setProperty(\'outline\',\'2px solid rgba(139,92,246,0.96)\',\'important\');el.style.setProperty(\'outline-offset\',\'-1px\',\'important\');el.style.setProperty(\'filter\',\'brightness(0.86)\',\'important\');}catch(e){}BL_HL_T=setTimeout(clearBlockHighlight,6000);var sel=blockSelector(el);if(!sel)return;var label=blockLabel(el);var kind=blockKind(el);try{if(B.onLongPressBlock)B.onLongPressBlock(sel,label,kind);}catch(e){}try{navigator.vibrate&&navigator.vibrate(18);}catch(e){}}catch(e){}}\nfunction __slCheckEmptyBackground(){try{var old=document.getElementById(\'silong-empty-bg\');var any=false;var all=document.querySelectorAll(\'body *\');var vw=window.innerWidth||360,vh=window.innerHeight||640;for(var i=0;i<all.length;i++){var el=all[i];if(!el||el.__slOvBtn||el.id===\'silong-empty-bg\'||el.id===\'__slMediaOverlayLayer\'||el.id===\'__slReaderHost\')continue;if(el.closest&&(el.closest(\'#__slMediaOverlayLayer\')||el.closest(\'#__slReaderHost\')))continue;var tag=(el.tagName||\'\').toLowerCase();if(tag===\'script\'||tag===\'style\'||tag===\'noscript\'||tag===\'meta\'||tag===\'link\'||tag===\'template\'||tag===\'br\')continue;try{if(el.getAttribute(\'data-silong-blocked\')===\'1\')continue;}catch(e){}var cs=null;try{cs=getComputedStyle(el);}catch(e){}if(cs&&(cs.display===\'none\'||cs.visibility===\'hidden\'||parseFloat(cs.opacity||\'1\')===0))continue;var r=null;try{r=el.getBoundingClientRect();}catch(e){}if(!r||r.width<2||r.height<2)continue;if(r.right<=0||r.bottom<=0||r.left>=vw||r.top>=vh)continue;if(tag===\'img\'||tag===\'video\'||tag===\'canvas\'||tag===\'svg\'||tag===\'iframe\'||tag===\'picture\'||tag===\'object\'||tag===\'embed\'){any=true;break;}if(tag===\'input\'||tag===\'textarea\'||tag===\'select\'||tag===\'button\'||tag===\'a\'){any=true;break;}if(el.children.length===0&&(el.textContent||\'\').replace(/[\\s\\u200b\\u200c\\u200d]+/g,\'\').length>0){any=true;break;}if(cs&&cs.backgroundImage&&cs.backgroundImage!==\'none\'&&cs.backgroundImage.indexOf(\'url(\')>=0&&r.width>=40&&r.height>=40){any=true;break;}}if(!any){if(!old){var st=document.createElement(\'style\');st.id=\'silong-empty-bg\';st.textContent=\'html,body{background:#07040e!important;background-image:none!important;color:#07040e!important;}body *:not(#__slMediaOverlayLayer):not(#silong-empty-bg){background:transparent!important;background-image:none!important;box-shadow:none!important;border-color:transparent!important;color:transparent!important;}body::before,body::after,html::before,html::after{display:none!important;}\';try{(document.head||document.documentElement).appendChild(st);}catch(e){}}}else if(old){try{old.remove();}catch(e){}}}catch(e){}}\nwindow.__slCheckEmptyBackground=__slCheckEmptyBackground;\ndocument.addEventListener(\'click\',function(e){try{if(e.target&&e.target.closest&&e.target.closest(\'#__slReaderHost\'))return;if(Date.now()<SUPPRESS_UNTIL){e.preventDefault();e.stopPropagation();e.stopImmediatePropagation();}}catch(x){}},true);\nwindow.__slMediaFetch=function(url,name,mime){ try{fetch(url).then(function(r){return r.blob()}).then(function(b){var fr=new FileReader();fr.onload=function(){var mime2=b.type||mime||\'\';var t=\'file\';if(mime2.indexOf(\'image/\')===0)t=\'image\';else if(mime2.indexOf(\'video/\')===0)t=\'video\';else if(mime2.indexOf(\'audio/\')===0)t=\'audio\';else t=mediaTypeByUrl(name||url);B.onBlobDownload(JSON.stringify({url:\'\',dataUrl:String(fr.result||\'\'),type:t,mime:mime2,name:name||\'\',page:{url:location.href,title:document.title||\'\'}}));};fr.readAsDataURL(b);}).catch(function(e){try{B.onBlobDownload(JSON.stringify({url:url,type:mediaTypeByUrl(url),mime:mime||\'\',name:name||\'\'}));}catch(e2){}});}catch(e){}};function cancel(){if(timer){c"

.field private static final JS_HOOK_P2:Ljava/lang/String; = "learTimeout(timer);timer=null;}}document.addEventListener(\'touchstart\',function(e){try{if(window._blockSelectActive||window._silongPreOn)return;if(e.target&&e.target.closest&&e.target.closest(\'#__slReaderHost\'))return;if(!e.touches||e.touches.length!==1)return;if(e.target&&(e.target.__slOvBtn||(e.target.closest&&e.target.closest(\'#__slMediaOverlayLayer\'))))return;cancel();var t=e.touches[0];sx=t.clientX;sy=t.clientY;lastEl=e.target;longFired=false;if(OV)sendProbe(lastEl);timer=setTimeout(function(){timer=null;try{if(!lastEl)return;longFired=true;SUPPRESS_UNTIL=Date.now()+800;fireLongPress(lastEl);}catch(err){}},LONG);}catch(err){}},true);document.addEventListener(\'touchmove\',function(e){try{if(!e.touches||!e.touches.length)return;var t=e.touches[0];if(Math.abs(t.clientX-sx)>14||Math.abs(t.clientY-sy)>14){cancel();try{B.clearTouchProbe();}catch(e2){}}}catch(err){}},true);document.addEventListener(\'touchend\',function(e){try{cancel();if(longFired){try{e.preventDefault();}catch(e2){}longFired=false;lastEl=null;}}catch(err){}},false);document.addEventListener(\'touchcancel\',function(e){try{cancel();lastEl=null;}catch(err){}},true);document.addEventListener(\'contextmenu\',function(e){try{if(window._blockSelectActive||window._silongPreOn)return;var t=e.target;if(!t)return;if(t.closest&&t.closest(\'#__slReaderHost\'))return;var tn=(t.tagName||\'\').toUpperCase();if(tn===\'INPUT\'||tn===\'TEXTAREA\'||tn===\'SELECT\'||t.isContentEditable)return;try{e.preventDefault();}catch(e2){}fireLongPress(t);}catch(err){}},true);window.__slScanMedia=function(){return JSON.stringify(collectResources());};function ovEnsureLayer(){try{if(OV_LAYER&&OV_LAYER.isConnected)return OV_LAYER;OV_LAYER=document.createElement(\'div\');OV_LAYER.id=\'__slMediaOverlayLayer\';OV_LAYER.style.cssText=\'position:absolute!important;left:0!important;top:0!important;width:100%!important;height:0!important;pointer-events:none!important;z-index:2147483646!important;overflow:visible!important;margin:0!important;padding:0!important;border:0!important;background:transparent!important;display:block!important;opacity:1!important;visibility:visible!important;transform:none!important;\';var host=document.documentElement||document.body;if(host)host.appendChild(OV_LAYER);return OV_LAYER;}catch(e){return null}}function ovRemoveAll(){try{if(window.__slReaderRemove)window.__slReaderRemove();if(OV_TIMER){clearInterval(OV_TIMER);OV_TIMER=null}if(OV_SCAN_TIMER){clearInterval(OV_SCAN_TIMER);OV_SCAN_TIMER=null}if(OV_SCAN_DEBOUNCE){clearTimeout(OV_SCAN_DEBOUNCE);OV_SCAN_DEBOUNCE=null}if(OV_MUT){try{OV_MUT.disconnect()}catch(e){}OV_MUT=null}for(var i=0;i<OV_ITEMS.length;i++){try{OV_ITEMS[i].btn.remove()}catch(e){}}OV_ITEMS=[];OV_MAP=null;if(OV_LAYER){try{OV_LAYER.remove()}catch(e){}OV_LAYER=null}}catch(e){}}\nfunction ovRemoveAttachButtons(){try{if(OV_TIMER){clearInterval(OV_TIMER);OV_TIMER=null}if(OV_SCAN_TIMER){clearInterval(OV_SCAN_TIMER);OV_SCAN_TIMER=null}if(OV_SCAN_DEBOUNCE){clearTimeout(OV_SCAN_DEBOUNCE);OV_SCAN_DEBOUNCE=null}if(OV_MUT){try{OV_MUT.disconnect()}catch(e){}OV_MUT=null}for(var i=0;i<OV_ITEMS.length;i++){try{OV_ITEMS[i].btn.remove()}catch(e){}}OV_ITEMS=[];OV_MAP=null;if(OV_LAYER){try{OV_LAYER.remove()}catch(e){}OV_LAYER=null}}catch(e){}}\nfunction ovDlMiniSvg(){return \'<svg viewBox=\"0 0 24 24\" width=\"11\" height=\"11\" fill=\"none\" stroke=\"#fff\" stroke-width=\"2.8\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M12 3v11\"/><path d=\"M7.4 10.4L12 15l4.6-4.6\"/><path d=\"M4.8 20h14.4\"/></svg>\';}\nfunction ovKindSvg(kind){\n  try{\n    if(kind===\'video\')return \'<svg viewBox=\"0 0 24 24\" width=\"20\" height=\"20\" fill=\"none\" stroke=\"#fff\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><rect x=\"3\" y=\"5\" width=\"12.5\" height=\"14\" rx=\"3\"/><path d=\"M15.5 10.2l5-3v9.6l-5-3z\" fill=\"#fff\" stroke=\"none\"/></svg>\';\n    if(kind===\'audio\')return \'<svg viewBox=\"0 0 24 24\" width=\"20\" height=\"20\" fill=\"none\" stroke=\"#fff\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M9.5 18V6.2l9-1.8v11.4\"/><circle cx=\"6.8\" cy=\"18\" r=\"2.7\" fill=\"#fff\" stroke=\"none\"/><circle cx=\"15.8\" cy=\"15.8\" r=\"2.7\" fill=\"#fff\" stroke=\"none\"/></svg>\';\n    if(kind===\'magnet\')return \'<svg viewBox=\"0 0 24 24\" width=\"20\" height=\"20\" fill=\"none\" stroke=\"#fff\" stroke-width=\"2.2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M6 4v8a6 6 0 0012 0V4h-4v8a2 2 0 01-4 0V4z\"/><path d=\"M6 8h4M14 8h4\"/></svg>\';\n    return \'<svg viewBox=\"0 0 24 24\" width=\"20\" height=\"20\" fill=\"none\" stroke=\"#fff\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><rect x=\"3\" y=\"4\" width=\"18\" height=\"16\" rx=\"3\"/><circle cx=\"8.6\" cy=\"9.4\" r=\"1.7\" fill=\"#fff\" stroke=\"none\"/><path d=\"M4.8 17.2l4.9-4.8 3.8 3.7 2.5-2.4 3.4 3.3\"/></svg>\';\n  }catch(e){return \'<svg viewBox=\"0 0 24 24\" width=\"20\" height=\"20\" fill=\"none\" stroke=\"#fff\" stroke-width=\"2.2\"><path d=\"M12 4v11\"/><path d=\"M7.5 10.5L12 15l4.5-4.5\"/></svg>\';}\n}\nfunction ovMakeBtn(kind){var b=document.createElement(\'button\');b.type=\'button\';b.__slOvBtn=true;b.setAttribute(\'aria-label\',\'\u4fdd\u5b58\u5230\u624b\u673a\');b.title=\'\u4fdd\u5b58\u5230\u624b\u673a\';b.innerHTML=\'<span style=\"position:absolute;inset:0;display:flex;align-items:center;justify-content:center;pointer-events:none;opacity:0.94;\">\'+ovKindSvg(kind)+\'</span><span style=\"position:absolute;top:-3px;right:-3px;width:17px;height:17px;border-radius:50%;background:rgba(76,29,149,0.86);border:1px solid rgba(237,233,254,0.72);display:flex;align-items:center;justify-content:center;pointer-events:none;box-sizing:border-box;\">\'+ovDlMiniSvg()+\'</span>\';b.style.cssText=\'position:absolute!important;display:none!important;width:38px!important;height:38px!important;min-width:38px!important;min-height:38px!important;padding:0!important;margin:0!important;border-radius:50%!important;border:1px solid rgba(221,214,254,0.58)!important;background:rgba(124,77,255,0.52)!important;color:#ffffff!important;box-shadow:0 2px 7px rgba(7,4,14,0.28)!important;pointer-events:auto!important;cursor:pointer!important;z-index:2147483647!important;box-sizing:border-box!important;overflow:visible!important;-webkit-tap-highlight-color:transparent!important;user-select:none!important;-webkit-user-select:none!important;touch-action:manipulation!important;opacity:1!important;visibility:visible!important;transform:none!important;\';return b;}\nfunction ovBindBtn(btn,el){try{btn.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();e.stopImmediatePropagation();}catch(x){}if(!OV)return;var info=buildInfo(el);if(!info||!info.type)return;try{navigator.vibrate&&navigator.vibrate(12);}catch(x){}ovRequestDownload(info,el);});var stop=function(e){try{e.stopPropagation();}catch(x){}};[\'pointerdown\',\'mousedown\',\'touchstart\',\'touchmove\',\'touchend\',\'contextmenu\'].forEach(function(n){btn.addEventListener(n,stop,{passive:n===\'touchstart\'||n===\'touchmove\'||n===\'touchend\'});});}catch(e){}}function ovRate(el){try{var info=mediaOf(el);if(!info||!info.type)return null;if(info.type!==\'image\'&&info.type!==\'video\'&&info.type!==\'audio\'&&info.type!==\'magnet\')return null;if(info.type===\'image\'&&el&&el.tagName&&el.tagName.toLowerCase()===\'img\'&&findNearVideo(el))return null;return info.type;}catch(e){return null}}function ovVisible(r,vh,vw){try{if(!r||r.width<36||r.height<36)return false;return !(r.bottom<=4||r.top>=vh-4||r.right<=4||r.left>=vw-4);}catch(e){return false}}function ovUpdatePositions(){try{if(!OV)return;var sx=window.pageXOffset||document.documentElement.scrollLeft||document.body.scrollLeft||0;var sy=window.pageYOffset||document.documentElement.scrollTop||document.body.scrollTop||0;var vw=window.innerWidth||document.documentElement.clientWidth||360;var vh=window.innerHeight||document.documentElement.clientHeight||640;for(var i=OV_ITEMS.length-1;i>=0;i--){var o=OV_ITEMS[i];if(!o.el||!o.el.isConnected){try{o.btn.remove()}catch(e){}OV_ITEMS.splice(i,1);continue;}var r=o.el.getBoundingClientRect();if(!r||r.width<1||r.height<1){o.btn.style.setProperty(\'display\',\'none\',\'important\');continue;}var size=38;var docLeft=r.right+sx;var docTop=r.top+sy;var left=Math.max(r.left+sx+4,docLeft-size-8);var top=Math.max(r.top+sy+4,docTop+8);if(top>r.bottom+sy-size-6)top=Math.max(r.top+sy+4,r.bottom+sy-size-6);if(o.lx!==undefined&&Math.abs(o.lx-left)<0.5&&Math.abs(o.ly-top)<0.5&&o.lw===Math.round(r.width)&&o.lh===Math.round(r.height)){continue;}o.lx=left;o.ly=top;o.lw=Math.round(r.width);o.lh=Math.round(r.height);o.btn.style.setProperty(\'left\',Math.round(left)+\'px\',\'important\');o.btn.style.setProperty(\'top\',Math.round(top)+\'px\',\'important\');o.btn.style.setProperty(\'display\',\'flex\',\'important\');o.btn.style.setProperty(\'align-items\',\'center\',\'important\');o.btn.style.setProperty(\'justify-content\',\'center\',\'important\');} }catch(e){}}\nfunction ovAddCandidate(el,kind){try{if(!el||!el.isConnected||el.__slOvBtn)return;if(OV_MAP&&OV_MAP.get(el))return;var layer=ovEnsureLayer();if(!layer)return;var btn=ovMakeBtn(kind);layer.appendChild(btn);ovBindBtn(btn,el);if(OV_MAP)OV_MAP.set(el,btn);OV_ITEMS.push({el:el,btn:btn,kind:kind});}catch(e){}}\nfunction ovScan(){try{if(!OV)return;if(window.__slReaderScan)window.__slReaderScan();if(!OV_ATTACH)return;if(Date.now()-(OV_SCROLLING||0)<520)return;if(!document.body&&!document.documentElement)return;var layer=ovEnsureLayer();if(!layer)return;if(!OV_MAP){try{OV_MAP=new WeakMap()}catch(e){OV_MAP=null}}OV_TICK++;var list=document.querySelectorAll(\'img,video\');var n=Math.min(list.length,400);for(var i=0;i<n;i++){var el=list[i];if(!el||!el.isConnected)continue;if(el.id===\'__slMediaOverlayLayer\'||el.__slOvBtn)continue;var r=el.getBoundingClientRect();if(r.width<36||r.height<36)continue;var kind=ovRate(el);if(!kind)continue;if(OV_MAP&&OV_MAP.get(el))continue;ovAddCandidate(el,kind);}try{var auds=document.querySelectorAll(\'audio\');var an2=Math.min(auds.length,80);for(var ai2=0;ai2<an2;ai2++){var ael=auds[ai2];if(!ael||!ael.isConnected)continue;var ar=ael.getBoundingClientRect();if(ar.width<36||ar.height<28)continue;var ak=ovRate(ael);if(!ak)continue;if(OV_MAP&&OV_MAP.get(ael))continue;ovAddCandidate(ael,ak);}}catch(e){}\ntry{var alinks=document.querySelectorAll(\'a[href]\');var alim=Math.min(alinks.length,360);for(var ali=0;ali<alim;ali++){var al=alinks[ali];if(!al||!al.isConnected)continue;var lr=al.getBoundingClientRect();if(lr.width<24||lr.height<18)continue;if(lr.bottom<=0||lr.top>=(window.innerHeight||640)||lr.right<=0||lr.left>=(window.innerWidth||360))continue;var rawHref=al.href||al.getAttribute(\'href\')||\'\';var lowHref=String(rawHref).toLowerCase();var lk=\'\';if(lowHref.indexOf(\'magnet:\')===0||/\\.torrent(\\?|#|$)/.test(lowHref))lk=\'magnet\';else if(/\\.(mp3|m4a|aac|ogg|oga|wav|flac|opus|amr)(\\?|#|$)/.test(lowHref))lk=\'audio\';else if(/\\.(jpg|jpeg|png|gif|webp|bmp|avif)(\\?|#|$)/.test(lowHref))lk=\'image\';else if(/\\.(mp4|m4v|webm|mov|mkv)(\\?|#|$)/.test(lowHref))lk=\'video\';if(!lk)continue;if(OV_MAP&&OV_MAP.get(al))continue;try{if(al.querySelector(\'img,video,audio\')&&lk!==\'magnet\')continue;}catch(e){}ovAddCandidate(al,lk);}}catch(e){}\nif(OV_TICK%3===1){try{var bg=document.querySelectorAll(\'div,span,a,section,article,li\');var lim=Math.min(bg.length,420);for(var j=0;j<lim;j++){var e=bg[j];if(!e||!e.isConnected||e.__slOvBtn||e.id===\'__slMediaOverlayLayer\')continue;if(OV_MAP&&OV_MAP.get(e))continue;if(e.querySelector&&e.querySelector(\'img,video\'))continue;var rr=e.getBoundingClientRect();if(rr.width<40||rr.height<40)continue;if(rr.bottom<=0||rr.top>=(window.innerHeight||640)||rr.right<=0||rr.left>=(window.innerWidth||360))continue;var cs=null;try{cs=getComputedStyle(e);}catch(x){}if(!cs||!cs.backgroundImage||cs.backgroundImage===\'none\'||cs.backgroundImage.indexOf(\'url(\')<0)continue;var kind2=ovRate(e);if(!kind2)continue;ovAddCandidate(e,kind2);}}catch(e){}}ovUpdatePositions();}catch(e){}}\nfunction ovScheduleScan(){try{if(!OV)return;if(OV_SCAN_DEBOUNCE)return;OV_SCAN_DEBOUNCE=setTimeout(function(){OV_SCAN_DEBOUNCE=null;ovScan();},420);}catch(e){}}function ovArm(){try{if(OV_TIMER){clearInterval(OV_TIMER);OV_TIMER=null}if(OV_SCAN_TIMER){clearInterval(OV_SCAN_TIMER)}OV_SCAN_TIMER=setInterval(function(){if(OV)ovScan();},1100);if(!OV_LISTEN){OV_LISTEN=true;window.addEventListener(\'scroll\',function(){OV_SCROLLING=Date.now();},true);window.addEventListener(\'resize\',function(){if(OV)ovScan();},true);window.addEventListener(\'orientationchange\',function(){if(OV)ovScan();},true);window.addEventListener(\'load\',function(){if(OV)ovScan();},true);}if(!OV_MUT){try{OV_MUT=new MutationObserver(function(){ovScheduleScan();});OV_MUT.observe(document.documentElement||document.body,{childList:true,subtree:true,attributes:true,attributeFilter:[\'src\',\'poster\',\'style\',\'class\']});}catch(e){}}}catch(e){}}\n/* ===== \u5df3\u6cf7\u5a92\u4f53\u55c5\u63a2\uff1a\u89c6\u9891\u4e0b\u8f7d\u63d0\u9192 + \u5168\u5c4f\u8bfb\u53d6\u6a21\u5f0f\uff08\u53f3\u4e0b\u89d2\u805a\u5408\u6d6e\u6807\uff09 ===== */\nvar OV_RD={host:null,sh:null,panel:null,modal:null,toast:null,toastTimer:null,open:false,items:[],count:0,sortMode:(function(){try{return localStorage.getItem(\'__slCapSort\')||\'new\';}catch(e){return \'new\';}})(),seenSeq:0,seenMap:{}};\nvar OV_RD_CSS=\':host{all:initial;}.ovr-fab{position:fixed!important;right:14px!important;bottom:20px!important;width:52px!important;height:52px!important;min-width:52px!important;min-height:52px!important;border-radius:50%!important;border:1.5px solid rgba(221,214,254,0.62)!important;background:rgba(124,77,255,0.56)!important;color:#fff!important;box-shadow:0 4px 14px rgba(7,4,14,0.32)!important;display:flex!important;align-items:center!important;justify-content:center!important;font:800 26px/1 Arial,Helvetica,sans-serif!important;padding:0!important;margin:0!important;pointer-events:auto!important;cursor:pointer!important;z-index:2147483647!important;-webkit-tap-highlight-color:transparent!important;touch-action:manipulation!important;}.ovr-badge{position:absolute!important;top:-4px!important;right:-4px!important;min-width:21px!important;height:21px!important;padding:0 5px!important;border-radius:11px!important;background:#2f1b6b!important;border:1.5px solid #ede9fe!important;color:#fff!important;font:700 11px/18px Arial,Helvetica,sans-serif!important;text-align:center!important;box-sizing:border-box!important;display:none;}.ovr-panel{position:fixed!important;inset:0!important;top:0!important;left:0!important;width:100vw!important;height:100vh!important;background:#07040e!important;color:#f5f3ff!important;display:flex!important;flex-direction:column!important;pointer-events:auto!important;z-index:2147483645!important;font-family:system-ui,-apple-system,\"PingFang SC\",\"Microsoft YaHei\",Arial,sans-serif!important;box-sizing:border-box!important;}.ovr-head{padding:14px 14px 8px!important;background:#120c22!important;border-bottom:1px solid rgba(167,139,250,0.2)!important;flex-shrink:0!important;}.ovr-hrow{display:flex!important;align-items:center!important;gap:8px!important;}.ovr-back{background:rgba(124,77,255,0.18)!important;border:1px solid rgba(167,139,250,0.35)!important;color:#c4b5fd!important;border-radius:10px!important;padding:7px 11px!important;font-size:13px!important;font-weight:700!important;cursor:pointer!important;}.ovr-title{flex:1!important;font-size:17px!important;font-weight:800!important;color:#f5f3ff!important;}.ovr-count{font-size:12px!important;color:#c4b5fd!important;background:rgba(124,77,255,0.18)!important;border:1px solid rgba(167,139,250,0.3)!important;border-radius:10px!important;padding:4px 9px!important;font-weight:700!important;}.ovr-note{font-size:11px!important;line-height:1.55!important;color:#9d91b8!important;margin-top:8px!important;}.ovr-grid{flex:1!important;overflow-y:auto!important;display:grid!important;grid-template-columns:repeat(2,minmax(0,1fr))!important;gap:10px!important;padding:10px 10px 26px!important;align-content:start!important;-webkit-overflow-scrolling:touch!important;}.ovr-card{background:#150f24!important;border:1px solid rgba(167,139,250,0.22)!important;border-radius:13px!important;overflow:hidden!important;display:flex!important;flex-direction:column!important;min-width:0!important;}.ovr-thumb{position:relative!important;width:100%!important;height:128px!important;backgr"

.field private static final JS_HOOK_P3:Ljava/lang/String; = "ound:#0c0818!important;display:flex!important;align-items:center!important;justify-content:center!important;overflow:hidden!important;}.ovr-thumb img{width:100%!important;height:100%!important;object-fit:cover!important;display:block!important;}.ovr-vph{color:#a78bfa!important;font-size:14px!important;font-weight:700!important;display:flex!important;flex-direction:column!important;align-items:center!important;gap:6px!important;}.ovr-vph span{font-size:28px!important;}.ovr-tag{position:absolute!important;left:7px!important;top:7px!important;background:rgba(7,4,14,0.72)!important;color:#e9e4ff!important;border:1px solid rgba(221,214,254,0.25)!important;border-radius:7px!important;padding:2px 6px!important;font-size:10px!important;font-weight:700!important;}.ovr-dur{position:absolute!important;right:7px!important;bottom:7px!important;background:rgba(7,4,14,0.72)!important;color:#f5f3ff!important;border-radius:6px!important;padding:2px 5px!important;font-size:10px!important;}.ovr-meta{padding:8px 9px 4px!important;min-width:0!important;}.ovr-dim{font-size:12px!important;font-weight:700!important;color:#ede9fe!important;}.ovr-src{font-size:10px!important;color:#9286ad!important;white-space:nowrap!important;overflow:hidden!important;text-overflow:ellipsis!important;margin-top:3px!important;}.ovr-vtip{font-size:10px!important;color:#c4a7ff!important;margin-top:4px!important;line-height:1.4!important;}.ovr-btn{margin:7px 9px 10px!important;background:rgba(139,92,246,0.86)!important;color:#fff!important;border:1px solid rgba(221,214,254,0.5)!important;border-radius:9px!important;padding:8px 0!important;font-size:12px!important;font-weight:800!important;cursor:pointer!important;text-align:center!important;}.ovr-empty{grid-column:1/-1!important;color:#9d91b8!important;font-size:13px!important;text-align:center!important;padding:60px 20px!important;line-height:1.8!important;}.ovr-modal-back{position:fixed!important;inset:0!important;top:0!important;left:0!important;width:100vw!important;height:100vh!important;z-index:2147483646!important;background:rgba(7,4,14,0.78)!important;display:flex!important;align-items:center!important;justify-content:center!important;padding:22px!important;pointer-events:auto!important;box-sizing:border-box!important;}.ovr-modal{width:100%!important;max-width:360px!important;background:#161026!important;border:1px solid rgba(167,139,250,0.38)!important;border-radius:16px!important;padding:18px 16px 14px!important;box-shadow:0 12px 36px rgba(0,0,0,0.6)!important;box-sizing:border-box!important;}.ovr-mtitle{font-size:16px!important;font-weight:800!important;color:#f5f3ff!important;margin:0 0 10px!important;}.ovr-mbody{font-size:13px!important;line-height:1.72!important;color:#cfc6e4!important;white-space:pre-line!important;margin:0 0 16px!important;}.ovr-mbtns{display:flex!important;gap:9px!important;justify-content:flex-end!important;flex-wrap:wrap!important;}.ovr-mbtn{border-radius:10px!important;padding:9px 12px!important;font-size:12.5px!important;font-weight:700!important;cursor:pointer!important;border:1px solid rgba(167,139,250,0.35)!important;background:rgba(124,77,255,0.14)!important;color:#d8ccff!important;}.ovr-mbtn.pri{background:rgba(124,77,255,0.92)!important;color:#fff!important;border-color:rgba(221,214,254,0.6)!important;}.ovr-toast{position:fixed!important;left:50%!important;bottom:88px!important;transform:translateX(-50%)!important;max-width:86vw!important;background:rgba(30,22,51,0.96)!important;border:1px solid rgba(167,139,250,0.45)!important;color:#f5f3ff!important;border-radius:12px!important;padding:9px 14px!important;font-size:12.5px!important;line-height:1.5!important;z-index:2147483647!important;pointer-events:none!important;box-shadow:0 4px 16px rgba(0,0,0,0.5)!important;text-align:center!important;box-sizing:border-box!important;}.ovr-grid{grid-template-columns:repeat(2,minmax(0,1fr))!important;grid-auto-rows:248px!important;gap:12px!important;padding:12px 12px 28px!important;align-content:start!important;align-items:stretch!important;box-sizing:border-box!important;}.ovr-card{height:248px!important;min-height:248px!important;max-height:248px!important;box-sizing:border-box!important;cursor:pointer!important;display:flex!important;flex-direction:column!important;overflow:hidden!important;}.ovr-thumb{height:132px!important;min-height:132px!important;max-height:132px!important;flex:0 0 132px!important;background:#0c0818!important;border-bottom:1px solid rgba(167,139,250,0.14)!important;}.ovr-thumb img{width:100%!important;height:100%!important;max-width:100%!important;max-height:100%!important;object-fit:contain!important;display:block!important;background:#0c0818!important;}.ovr-meta{padding:8px 10px 2px!important;height:66px!important;min-height:66px!important;max-height:66px!important;flex:0 0 66px!important;overflow:hidden!important;box-sizing:border-box!important;display:flex!important;flex-direction:column!important;}.ovr-dim{white-space:nowrap!important;overflow:hidden!important;text-overflow:ellipsis!important;}.ovr-btn{margin:0 9px 10px!important;flex:0 0 auto!important;padding:8px 0!important;background:rgba(124,77,255,0.9)!important;}.ovr-pv-back{position:fixed!important;inset:0!important;top:0!important;left:0!important;width:100vw!important;height:100vh!important;z-index:2147483647!important;background:rgba(7,4,14,0.9)!important;display:flex!important;align-items:center!important;justify-content:center!important;padding:14px!important;pointer-events:auto!important;box-sizing:border-box!important;}.ovr-pv{width:100%!important;max-width:440px!important;max-height:93vh!important;background:#161026!important;border:1px solid rgba(167,139,250,0.42)!important;border-radius:18px!important;padding:14px!important;display:flex!important;flex-direction:column!important;gap:10px!important;box-shadow:0 14px 40px rgba(0,0,0,0.65)!important;box-sizing:border-box!important;overflow:hidden!important;}.ovr-pv-head{display:flex!important;align-items:center!important;gap:8px!important;flex:0 0 auto!important;}.ovr-pv-title{flex:1!important;font-size:16px!important;font-weight:800!important;color:#f5f3ff!important;}.ovr-pv-close{width:32px!important;height:32px!important;border-radius:10px!important;border:1px solid rgba(167,139,250,0.35)!important;background:rgba(124,77,255,0.16)!important;color:#ddd6fe!important;font-size:18px!important;line-height:1!important;cursor:pointer!important;padding:0!important;}.ovr-pv-stage{width:100%!important;height:min(52vh,360px)!important;min-height:180px!important;background:#07040e!important;border:1px solid rgba(167,139,250,0.22)!important;border-radius:13px!important;display:flex!important;align-items:center!important;justify-content:center!important;overflow:hidden!important;flex:0 0 auto!important;box-sizing:border-box!important;}.ovr-pv-stage img,.ovr-pv-stage video{max-width:100%!important;max-height:100%!important;width:auto!important;height:auto!important;object-fit:contain!important;display:block!important;background:#000!important;}.ovr-pv-stage .ovr-pv-ph{color:#a78bfa!important;font-size:13px!important;line-height:1.7!important;text-align:center!important;padding:18px!important;}.ovr-pv-info{font-size:12px!important;line-height:1.6!important;color:#b9add2!important;overflow-y:auto!important;max-height:74px!important;flex:0 0 auto!important;}.ovr-pv-tip{font-size:11px!important;color:#c4a7ff!important;line-height:1.55!important;flex:0 0 auto!important;}.ovr-pv-btns{display:flex!important;gap:10px!important;flex:0 0 auto!important;}.ovr-pv-btn{flex:1!important;border-radius:12px!important;padding:11px 8px!important;font-size:13px!important;font-weight:800!important;cursor:pointer!important;border:1px solid rgba(167,139,250,0.35)!important;background:rgba(124,77,255,0.16)!important;color:#ddd6fe!important;}.ovr-pv-btn.dl{background:rgba(124,77,255,0.94)!important;color:#fff!important;border-color:rgba(221,214,254,0.65)!important;}\';\nOV_RD_CSS+=\'.ovr-play{position:absolute!important;left:50%!important;top:50%!important;transform:translate(-50%,-50%)!important;width:42px!important;height:42px!important;border-radius:50%!important;background:rgba(7,4,14,0.72)!important;border:1.5px solid rgba(221,214,254,0.9)!important;color:#fff!important;font:700 18px/40px Arial,Helvetica,sans-serif!important;text-align:center!important;pointer-events:none!important;box-shadow:0 3px 12px rgba(0,0,0,0.45)!important;z-index:2!important;}.ovr-play::before{content:\"\\25B6\"!important;margin-left:2px!important;}.ovr-tag.cover{background:rgba(124,77,255,0.9)!important;border-color:rgba(221,214,254,0.75)!important;}.ovr-pv-cover{position:relative!important;width:100%!important;height:100%!important;display:flex!important;align-items:center!important;justify-content:center!important;cursor:pointer!important;}.ovr-pv-cover img{width:100%!important;height:100%!important;max-width:100%!important;max-height:100%!important;object-fit:contain!important;display:block!important;background:#000!important;}.ovr-pv-cover .ovr-play{width:54px!important;height:54px!important;font-size:23px!important;line-height:52px!important;}.ovr-pv-btn.go{background:rgba(124,77,255,0.94)!important;color:#fff!important;border-color:rgba(221,214,254,0.65)!important;}\';\nOV_RD_CSS+=\'.ovr-switch-row{display:flex!important;align-items:center!important;justify-content:space-between!important;gap:10px!important;margin-top:10px!important;padding:9px 10px!important;border-radius:12px!important;background:rgba(124,77,255,0.10)!important;border:1px solid rgba(167,139,250,0.22)!important;}.ovr-switch-text{min-width:0!important;flex:1!important;}.ovr-switch-label{font-size:12.5px!important;font-weight:700!important;color:#ede9fe!important;line-height:1.4!important;}.ovr-switch-hint{font-size:10px!important;color:#9d91b8!important;line-height:1.4!important;margin-top:2px!important;}.ovr-switch{position:relative!important;flex:0 0 auto!important;width:46px!important;height:26px!important;border-radius:13px!important;border:1px solid rgba(167,139,250,0.45)!important;background:rgba(60,42,100,0.9)!important;padding:0!important;margin:0!important;cursor:pointer!important;}.ovr-switch .ovr-knob{position:absolute!important;left:3px!important;top:2px!important;width:20px!important;height:20px!important;border-radius:50%!important;background:#d8ccff!important;transition:left .18s ease,background .18s ease!important;display:block!important;}.ovr-switch.on{background:rgba(124,77,255,0.92)!important;border-color:rgba(221,214,254,0.75)!important;}.ovr-switch.on .ovr-knob{left:21px!important;background:#ffffff!important;}\';\nfunction ovReaderHost(){\n  try{\n    if(OV_RD.host&&OV_RD.host.isConnected)return OV_RD.host;\n    var host=document.createElement(\'div\');host.id=\'__slReaderHost\';host.setAttribute(\'translate\',\'no\');\n    host.style.cssText=\'all:initial!important;position:fixed!important;left:0!important;top:0!important;width:0!important;height:0!important;overflow:visible!important;z-index:2147483647!important;pointer-events:none!important;\';\n    var sh=null;try{sh=host.attachShadow?host.attachShadow({mode:\'open\'}):null;}catch(e){sh=null;}\n    if(sh){var st=document.createElement(\'style\');st.textContent=OV_RD_CSS;sh.appendChild(st);OV_RD.sh=sh;}\n    else{var st2=document.createElement(\'style\');st2.textContent=OV_RD_CSS;host.appendChild(st2);OV_RD.sh=host;}\n    (document.documentElement||document.body).appendChild(host);OV_RD.host=host;\n    var fab=document.createElement(\'button\');fab.type=\'button\';fab.className=\'ovr-fab\';fab.setAttribute(\'aria-label\',\'\u67e5\u770b\u5df2\u8bfb\u53d6\u7684\u5a92\u4f53\');\n    fab.innerHTML=\'<span style=\"pointer-events:none;display:flex;align-items:center;justify-content:center;\"><svg viewBox=\"0 0 24 24\" width=\"25\" height=\"25\" fill=\"none\" stroke=\"#fff\" stroke-width=\"2.3\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M12 3v11\"/><path d=\"M7.4 10.4L12 15l4.6-4.6\"/><path d=\"M4.6 19.5h14.8\"/></svg></span><span class=\"ovr-badge\" style=\"display:none\">0</span>\';\n    fab.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();e.stopImmediatePropagation();}catch(x){}ovReaderOpen();});\n    [\'pointerdown\',\'mousedown\',\'touchstart\',\'touchend\',\'contextmenu\'].forEach(function(n){fab.addEventListener(n,function(e){try{e.stopPropagation();}catch(x){}},true);});\n    fab.style.display=\'none\';\n    OV_RD.sh.appendChild(fab);OV_RD.fab=fab;\n    return host;\n  }catch(e){return null;}\n}\nfunction ovReaderFabBadge(n){\n  try{if(!OV_RD.fab)return;var b=OV_RD.fab.querySelector(\'.ovr-badge\');if(!b)return;var s=n>99?\'99+\':String(n);if(b.textContent!==s)b.textContent=s;b.style.display=n>0?\'block\':\'none\';}catch(e){}\n}\nfunction ovReaderIsDirectVideoUrl(u){\n  try{\n    if(!u) return false;\n    var s=String(u).toLowerCase();\n    if(s.indexOf(\'javascript:\')===0||s.indexOf(\'#\')===0||s.indexOf(\'mailto:\')===0) return false;\n    if(/\\.(mp4|m4v|webm|mkv|mov|m3u8|mpd|flv|ts|3gp)(\\?|#|$)/.test(s)) return true;\n    if(s.indexOf(\'video.twimg.com/\')>=0||s.indexOf(\'videoplayback\')>=0||s.indexOf(\'googlevideo.com/videoplayback\')>=0) return true;\n    if(s.indexOf(\'.m3u8?\')>=0||s.indexOf(\'.mp4?\')>=0) return true;\n    return false;\n  }catch(e){ return false; }\n}\nfunction ovReaderIsVideoLink(u){\n  try{\n    if(!u) return false;\n    var s=String(u).toLowerCase();\n    if(s.indexOf(\'javascript:\')===0||s.indexOf(\'#\')===0||s.indexOf(\'mailto:\')===0) return false;\n    if(ovReaderIsDirectVideoUrl(s)) return true;\n    if(/youtube\\.com\\/(watch|shorts)|youtu\\.be\\/|twitter\\.com\\/[^\\/]+\\/status|(^|\\.)x\\.com\\/[^\\/]+\\/status|tiktok\\.com\\/@[^\\/]+\\/video|douyin\\.com\\/video|iesdouyin\\.com\\/share\\/video|bilibili\\.com\\/video|b23\\.tv\\/|vimeo\\.com\\/|instagram\\.com\\/(reel|p)\\/|dailymotion\\.com\\/video|twitch\\.tv\\/videos|facebook\\.com\\/[^\\/]+\\/videos|weibo\\.com\\/.*\\/[a-z0-9]+\\/show\\//i.test(s)) return true;\n    if(/(\\/|^)(video|videos|watch|play|player|vod|shorts|reel|reels|clips?)\\/[^\\/\\s?#]+/i.test(s)) return true;\n    if(/[?&](vid|video|video_id|vid_id|v|watch)=/i.test(s)) return true;\n    return false;\n  }catch(e){ return false; }\n}\nfunction ovReaderCoverMeta(el){\n  try{\n    var cur=el, anchor=null, box=null, n=0, dataLink=\'\';\n    while(cur && cur.nodeType===1 && n<8){\n      var tg=(cur.tagName||\'\').toLowerCase();\n      if(!anchor && tg===\'a\'){\n        var h=cur.getAttribute(\'href\')||cur.href||\'\';\n        if(h && h!==\'#\') anchor=cur;\n      }\n      var dv=\'\';\n      try{ dv=(cur.getAttribute&&(cur.getAttribute(\'data-video-url\')||cur.getAttribute(\'data-video\')||cur.getAttribute(\'data-mp4\')||cur.getAttribute(\'data-hls\')||cur.getAttribute(\'data-play-url\')||cur.getAttribute(\'data-href\')||\'\'))||\'\'; }catch(e){}\n      if(dv && !dataLink){ dataLink=abs(dv); }\n      if(!box){\n        var cls=((typeof cur.className===\'string\'?cur.className:\'\')+\' \'+(cur.id||\'\')).toLowerCase();\n        if(/video|cover|poster|thumb|play|media|watch|reel|short|player|status|feed/.test(cls)) box=cur;\n      }\n      if(tg===\'body\'||tg===\'html\') break;\n      cur=cur.parentElement; n++;\n    }\n    var link=dataLink||\'\';\n    if(!link && anchor){ var hh=anchor.getAttribute(\'href\')||anchor.href||\'\'; if(hh && hh!==\'#\') link=abs(hh); }\n    if(!link){\n      cur=el; n=0;\n      while(cur && cur.nodeType===1 && n<5 && cur!==document.body){\n        try{ var dv2=(cur.getAttribute&&(cur.getAttribute(\'data-src\')||cur.getAttribute(\'data-video-url\')||cur.getAttribute(\'data-video\')||cur.getAttribute(\'data-href\')||\'\'))||\'\'; if(dv2 && (ovReaderIsDirectVideoUrl(dv2)||ovReaderIsVideoLink(dv2))){ link=abs(dv2); break; } }catch(e){}\n        cur=cur.parentElement; n++;\n      }\n    }\n    var hasPlay=false, hasDur=false;\n    var scope=box||anchor||el;\n    try{\n      var sc=((typeof scope.className===\'string\'?scope.className:\'\')+\' \'+(scope.id||\'\')+\' \'+(scope.getAttribute?String(scope.getAttribute(\'aria-label\')||\'\')+\' \'+String(scope.getAttribute(\'title\')||\'\'):\'\')).toLowerCase();\n      if(/play|video|watch|c"

.field private static final JS_HOOK_P4:Ljava/lang/String; = "over|poster|thumb|reel|short/.test(sc)) hasPlay=true;\n      if(hasPlay===false && scope.querySelectorAll){\n        var cand=scope.querySelectorAll(\'button,span,div,i,svg,a\');\n        var lim=Math.min(cand.length,24);\n        for(var i=0;i<lim;i++){\n          var t=(cand[i].textContent||\'\').trim();\n          if(t.length>0 && t.length<8 && /^[\\u25b6\\u25ba\\u25b7\\u25b8\\u25b9\\uff65\\u25cf]$/.test(t)) hasPlay=true;\n          if(/^\\d{1,2}:\\d{2}(:\\d{2})?$/.test(t)) hasDur=true;\n          var cc=((typeof cand[i].className===\'string\'?cand[i].className:\'\')+\' \'+(cand[i].id||\'\')).toLowerCase();\n          if(/play|video-icon|video-play|cover-play/.test(cc)) hasPlay=true;\n        }\n      }\n    }catch(e){}\n    var elCls=((typeof el.className===\'string\'?el.className:\'\')+\' \'+(el.id||\'\')+\' \'+(el.getAttribute?String(el.getAttribute(\'alt\')||\'\')+\' \'+String(el.getAttribute(\'class\')||\'\'):\'\')).toLowerCase();\n    if(/video|cover|poster|thumb|play/.test(elCls)) hasPlay=true;\n    var boxCls=box?(((typeof box.className===\'string\'?box.className:\'\')+\' \'+(box.id||\'\')).toLowerCase()):\'\';\n    var looksVideo=(link && ovReaderIsVideoLink(link)) || (box && /video|cover|poster|player|watch|reel|short/.test(boxCls)) || hasPlay || hasDur;\n    if(link || looksVideo){\n      if(link && !ovReaderIsDirectVideoUrl(link) && !hasPlay && !hasDur && !(box && /video|cover|poster|player/.test(boxCls)) && !ovReaderIsVideoLink(link)) return null;\n      return {el:anchor||el, link:link, direct:!!(link && ovReaderIsDirectVideoUrl(link)), isCover:true};\n    }\n    return null;\n  }catch(e){ return null; }\n}\nfunction ovReaderCollect(){\n  var out=[],seen={},coverImgs={},coverLinks={};\n  function push(el,info){\n    try{\n      if(!info||(info.type!==\'image\'&&info.type!==\'video\'))return;\n      if(info.type===\'image\'&&!info.url&&!info.dataUrl)return;\n      if(info.type===\'video\'&&!info.isCover&&!info.url)return;\n      if(info.type===\'video\'&&info.isCover&&!info.poster&&!info.link&&!info.url)return;\n      var key;\n      if(info.type===\'video\'&&info.isCover) key=\'cover|\'+(info.link||\'\')+\'|\'+(info.poster||\'\');\n      else if(info.type===\'video\'&&info.isLink) key=\'vlink|\'+(info.link||info.url||\'\');\n      else key=info.type+\'|\'+(info.url||\'\');\n      if(!OV_RD.seenMap)OV_RD.seenMap={};\n      if(!OV_RD.seenMap[key])OV_RD.seenMap[key]=++OV_RD.seenSeq;\n      info._cap=OV_RD.seenMap[key];\n      if(seen[key])return;seen[key]=1;\n      var p=(!info.isCover&&el&&el.querySelector)?el.querySelector(\'video\'):null;\n      if(!p&&!info.isCover&&el&&el.tagName&&el.tagName.toLowerCase()===\'video\')p=el;\n      if(info.type===\'video\'&&!info.isCover&&p&&!info.poster&&p.poster)info.poster=p.poster;\n      var r=null;try{r=el&&el.getBoundingClientRect?el.getBoundingClientRect():null;}catch(e){}\n      if(info.type===\'video\'&&!info.isCover&&!info.width&&r)info.width=Math.round(r.width);\n      if(info.type===\'video\'&&!info.isCover&&!info.height&&r)info.height=Math.round(r.height);\n      info.page={url:location.href,title:document.title||\'\'};\n      out.push({el:el,info:info});\n    }catch(e){}\n  }\n  try{\n    var list=document.querySelectorAll(\'img,video\');var n=Math.min(list.length,400);\n    for(var i=0;i<n;i++){\n      var el=list[i];if(!el||!el.isConnected)continue;var tag=(el.tagName||\'\').toLowerCase();\n      var r=el.getBoundingClientRect();\n      if(tag===\'video\'){\n        var src=el.currentSrc||el.src||\'\';if(!src){try{var ss=el.querySelector(\'source\');if(ss)src=ss.src||ss.getAttribute(\'src\')||\'\';}catch(e){}}\n        if(!src)continue;\n        var vi=videoInfo(el);\n        if(!vi.url)vi.url=abs(src);\n        if(r.width<32||r.height<32)continue;\n        if(!vi.width)vi.width=el.videoWidth||Math.round(r.width);\n        if(!vi.height)vi.height=el.videoHeight||Math.round(r.height);\n        push(el,vi);\n      }else{\n        if(!el.complete||!(el.naturalWidth>0))continue;\n        var iu=el.currentSrc||el.src||\'\';if(!iu)continue;\n        if(r.width<28||r.height<28)continue;\n        if(findNearVideo(el))continue;\n        if((el.naturalWidth<48||el.naturalHeight<48)&&(r.width<44||r.height<44))continue;\n        // \u5148\u5224\u65ad\u662f\u5426\u89c6\u9891\u5c01\u9762\uff1a\u70b9\u51fb\u540e\u8981\u4fdd\u7559\u539f\u7f51\u9875\u7684\u8df3\u8f6c/\u64ad\u653e\u903b\u8f91\uff0c\u4e0d\u5f53\u4f5c\u666e\u901a\u56fe\u7247\n        var cover=ovReaderCoverMeta(el);\n        if(cover){\n          var cEl=cover.el||el;\n          var ctitle=\'\';\n          try{ctitle=(cEl&&cEl.innerText?cEl.innerText:\'\').trim().replace(/\\s+/g,\' \').slice(0,80)||el.alt||el.getAttribute(\'title\')||\'\';}catch(e){}\n          var ci={type:\'video\',isCover:true,isLink:!!cover.link,isDirect:!!cover.direct,url:\'\',poster:abs(iu),link:cover.link||\'\',direct:!!cover.direct,title:ctitle,width:el.naturalWidth||0,height:el.naturalHeight||0};\n          push(cEl,ci);\n          coverImgs[abs(iu)]=1;\n          if(cover.link) coverLinks[cover.link]=1;\n          continue;\n        }\n        var ii=mediaOf(el);if(!ii||ii.type!==\'image\')continue;\n        if(!ii.width)ii.width=el.naturalWidth;if(!ii.height)ii.height=el.naturalHeight;\n        push(el,ii);\n      }\n    }\n  }catch(e){}\n  // \u5355\u72ec\u7684\u7eaf\u89c6\u9891\u94fe\u63a5\uff08<a href=\"...\">\u89c6\u9891\u540d</a> / data-video-url \u6309\u94ae\uff09\n  try{\n    var alist=document.querySelectorAll(\'a[href]\'); var an=Math.min(alist.length,320);\n    for(var ai=0;ai<an;ai++){\n      var a=alist[ai]; if(!a||!a.isConnected)continue;\n      if(a.closest&&(a.closest(\'#__slReaderHost\')||a.closest(\'#__slMediaOverlayLayer\')))continue;\n      var href=a.href||a.getAttribute(\'href\')||\'\'; if(!href)continue;\n      href=abs(href);\n      if(!ovReaderIsVideoLink(href))continue;\n      if(coverLinks[href])continue;\n      var hasImg=a.querySelector&&a.querySelector(\'img\');\n      var hasVid=a.querySelector&&a.querySelector(\'video\');\n      if(hasVid)continue;\n      var atitle=\'\'; try{atitle=(a.innerText||a.textContent||\'\').trim().replace(/\\s+/g,\' \').slice(0,90)||a.getAttribute(\'title\')||a.getAttribute(\'aria-label\')||\'\';}catch(e){}\n      var aposter=\'\';\n      if(hasImg){ try{var aim=a.querySelector(\'img\'); aposter=aim.currentSrc||aim.src||aim.getAttribute(\'data-src\')||\'\'; if(aposter)aposter=abs(aposter);}catch(e){} }\n      var ai2={type:\'video\',isCover:true,isLink:true,isDirect:ovReaderIsDirectVideoUrl(href),url:\'\',poster:aposter,link:href,direct:ovReaderIsDirectVideoUrl(href),title:atitle||href,width:0,height:0};\n      push(a,ai2); coverLinks[href]=1;\n    }\n    var dvs=document.querySelectorAll(\'[data-video-url],[data-mp4],[data-hls],[data-video]\');\n    var dn=Math.min(dvs.length,120);\n    for(var di=0;di<dn;di++){\n      var de=dvs[di]; if(!de||!de.isConnected)continue;\n      if(de.tagName&&de.tagName.toLowerCase()===\'a\')continue;\n      var dl=\'\';\n      try{ dl=de.getAttribute(\'data-video-url\')||de.getAttribute(\'data-mp4\')||de.getAttribute(\'data-hls\')||de.getAttribute(\'data-video\')||\'\'; }catch(e){}\n      if(!dl)continue; dl=abs(dl);\n      if(!ovReaderIsDirectVideoUrl(dl)&&!ovReaderIsVideoLink(dl))continue;\n      if(coverLinks[dl])continue;\n      var dtitle=\'\'; try{dtitle=(de.innerText||de.textContent||\'\').trim().replace(/\\s+/g,\' \').slice(0,80)||de.getAttribute(\'aria-label\')||de.getAttribute(\'title\')||\'\';}catch(e){}\n      var dposter=\'\'; try{var dimg=de.querySelector&&de.querySelector(\'img\'); if(dimg)dposter=abs(dimg.currentSrc||dimg.src||dimg.getAttribute(\'data-src\')||\'\');}catch(e){}\n      push(de,{type:\'video\',isCover:true,isLink:true,isDirect:ovReaderIsDirectVideoUrl(dl),url:\'\',poster:dposter,link:dl,direct:ovReaderIsDirectVideoUrl(dl),title:dtitle||dl,width:0,height:0});\n      coverLinks[dl]=1;\n    }\n  }catch(e){}\n  try{\n    var bg=document.querySelectorAll(\'div,span,a,section,article,li\');var lim=Math.min(bg.length,260);\n    for(var j=0;j<lim;j++){\n      var e=bg[j];if(!e||!e.isConnected)continue;\n      if(e.closest&&e.closest(\'#__slReaderHost\'))continue;\n      if(e.querySelector&&e.querySelector(\'img,video\'))continue;\n      var rr=e.getBoundingClientRect();if(rr.width<52||rr.height<52)continue;\n      var cs=null;try{cs=getComputedStyle(e);}catch(x){}\n      if(!cs||!cs.backgroundImage||cs.backgroundImage===\'none\'||cs.backgroundImage.indexOf(\'url(\')<0)continue;\n      if(findNearVideo(e))continue;\n      var bgI=bgOf(e);if(!bgI)continue;\n      if(coverImgs[abs(bgI)]||coverLinks[abs(bgI)])continue;\n      var bCover=ovReaderCoverMeta(e);\n      if(bCover){\n        var btitle=\'\'; try{btitle=(e.innerText||e.textContent||\'\').trim().replace(/\\s+/g,\' \').slice(0,80)||\'\';}catch(x){}\n        push(bCover.el||e,{type:\'video\',isCover:true,isLink:!!bCover.link,isDirect:!!bCover.direct,url:\'\',poster:abs(bgI),link:bCover.link||\'\',direct:!!bCover.direct,title:btitle,width:0,height:0});\n        if(bCover.link)coverLinks[bCover.link]=1;\n        continue;\n      }\n      var bi=mediaOf(e);if(!bi||bi.type!==\'image\')continue;\n      push(e,bi);\n    }\n  }catch(e){}\n  return out.slice(0,140);\n}\nwindow.__slReaderScan=function(){\n  try{\n    if(!OV_RD.host||!OV_RD.host.isConnected)return;\n    var cnt=ovReaderCollect().length;\n    if(cnt!==OV_RD.count){OV_RD.count=cnt;}\n    ovReaderFabBadge(cnt);\n  }catch(e){}\n};\nwindow.__slReaderArm=function(){\n  try{\n    OV_RD_CSS=OV_RD_CSS;\n    ovReaderHost();if(OV_RD.fab)OV_RD.fab.style.display=\'flex\';window.__slReaderScan();\n    if(OV_ITEMS&&OV_ITEMS.length){for(var i=0;i<OV_ITEMS.length;i++){try{OV_ITEMS[i].btn.remove()}catch(e){}}OV_ITEMS=[];OV_MAP=null;}\n    if(OV_LAYER){try{OV_LAYER.remove()}catch(e){}OV_LAYER=null;}\n  }catch(e){}\n};\nwindow.__slReaderRemove=function(){\n  try{\n    if(OV_RD.toastTimer){clearTimeout(OV_RD.toastTimer);OV_RD.toastTimer=null;}\n    if(OV_RD.host){try{OV_RD.host.remove()}catch(e){}}\n    OV_RD.host=null;OV_RD.sh=null;OV_RD.fab=null;OV_RD.panel=null;OV_RD.modal=null;OV_RD.toast=null;OV_RD.open=false;OV_RD.items=[];OV_RD.count=0;\n  }catch(e){}\n};\nfunction ovReaderToast(msg){\n  try{\n    if(!OV_RD.sh)return;\n    if(OV_RD.toast){try{OV_RD.toast.remove()}catch(e){}OV_RD.toast=null;}\n    if(OV_RD.toastTimer){clearTimeout(OV_RD.toastTimer);OV_RD.toastTimer=null;}\n    var t=document.createElement(\'div\');t.className=\'ovr-toast\';t.textContent=String(msg||\'\');OV_RD.sh.appendChild(t);OV_RD.toast=t;\n    OV_RD.toastTimer=setTimeout(function(){try{if(t.isConnected)t.remove();}catch(e){}if(OV_RD.toast===t)OV_RD.toast=null;},2800);\n  }catch(e){}\n}\nfunction ovReaderCloseModal(){\n  try{if(OV_RD.modal){try{OV_RD.modal.remove()}catch(e){}OV_RD.modal=null;}}catch(e){}\n}\nfunction ovReaderModal(title,body,buttons){\n  try{\n    if(!OV_RD.sh)return;ovReaderCloseModal();\n    var back=document.createElement(\'div\');back.className=\'ovr-modal-back\';\n    var box=document.createElement(\'div\');box.className=\'ovr-modal\';\n    var h=document.createElement(\'div\');h.className=\'ovr-mtitle\';h.textContent=title;box.appendChild(h);\n    var p=document.createElement(\'div\');p.className=\'ovr-mbody\';p.textContent=body;box.appendChild(p);\n    var row=document.createElement(\'div\');row.className=\'ovr-mbtns\';\n    for(var i=0;i<(buttons||[]).length;i++){\n      (function(b){\n        var bt=document.createElement(\'button\');bt.type=\'button\';bt.className=\'ovr-mbtn\'+(b.primary?\' pri\':\'\');bt.textContent=b.label||\'\u597d\u7684\';\n        bt.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderCloseModal();try{if(b.action)b.action();}catch(err){}});\n        row.appendChild(bt);\n      })(buttons[i]);\n    }\n    box.appendChild(row);back.appendChild(box);\n    back.addEventListener(\'click\',function(e){if(e.target===back)ovReaderCloseModal();});\n    OV_RD.sh.appendChild(back);OV_RD.modal=back;\n  }catch(e){}\n}\nfunction ovFindVideoEl(info,el){\n  try{\n    if(el&&el.tagName&&el.tagName.toLowerCase()===\'video\')return el;\n    if(el&&el.closest){var inner=el.closest(\'video\');if(inner)return inner;}\n    if(el&&el.querySelector){var q=el.querySelector(\'video\');if(q)return q;}\n    var url=info&&info.url||\'\';\n    var vids=document.querySelectorAll(\'video\');\n    for(var i=0;i<vids.length;i++){\n      var v=vids[i];var s=v.currentSrc||v.src||\'\';\n      if(s&&(s===url||abs(s)===abs(url)))return v;\n      if(v.paused===false&&v.ended===false&&v.readyState>=2)return v;\n    }\n    if(el&&findNearVideo(el))return findNearVideo(el);\n  }catch(e){}\n  return null;\n}\nfunction ovVideoPlaying(info,el){\n  try{\n    var v=ovFindVideoEl(info,el);\n    if(v&&v.paused===false&&!v.ended&&v.readyState>=2)return true;\n    var vids=document.querySelectorAll(\'video\');\n    for(var i=0;i<vids.length;i++){var x=vids[i];if(x.paused===false&&!x.ended&&x.readyState>=2)return true;}\n  }catch(e){}\n  return false;\n}\nfunction ovStartDownload(info,el){\n  try{\n    if(!info||!info.type)return;\n    info.page=info.page||{url:location.href,title:document.title||\'\'};\n    dataFromBlobOrData(info,function(){try{B.onMediaQuickDownload(JSON.stringify(info));}catch(x){}});\n  }catch(e){}\n}\nfunction ovConfirmThenDownload(info,el,title,body,toastMsg){\n  ovReaderModal(title,body,[\n    {label:\'\u53d6\u6d88\',action:function(){ovReaderToast(\'\u5df2\u53d6\u6d88\u4e0b\u8f7d\');}},\n    {label:\'\u786e\u8ba4\u4e0b\u8f7d\',primary:true,action:function(){if(toastMsg)ovReaderToast(toastMsg);ovStartDownload(info,el);}}\n  ]);\n}\nfunction ovStartMagnetParse(u){\n  try{\n    var s=String(u||\'\');\n    if(!s)return;\n    ovReaderToast(\'\u6b63\u5728\u89e3\u6790 BT \u79cd\u5b50\u94fe\u63a5\uff0c\u89e3\u6790\u7ed3\u679c\u5373\u5c06\u5728\u5f39\u7a97\u4e2d\u663e\u793a\u2026\');\n    try{\n      if(window.SilongMediaProbe&&SilongMediaProbe.onMagnetLink){SilongMediaProbe.onMagnetLink(s);return;}\n      if(B&&B.onMagnetLink){B.onMagnetLink(s);return;}\n    }catch(x){}\n    try{B.onMediaQuickDownload(JSON.stringify({type:\'magnet\',url:s,name:\'\',page:{url:location.href,title:document.title||\'\'}}));}catch(x){}\n  }catch(e){}\n}\nfunction ovIsTorrentUrl(u){try{return /\\.torrent(\\?|#|$)/i.test(String(u||\'\'));}catch(e){return false;}}\nfunction ovRequestDownload(info,el){\n  try{\n    if(!info||!info.type)return;\n    try{navigator.vibrate&&navigator.vibrate(12);}catch(x){}\n    if(info.type===\'magnet\'){\n      var mu=String(info.url||\'\');\n      if(/^https?:/i.test(mu)&&ovIsTorrentUrl(mu)){\n        ovConfirmThenDownload(info,el,\'\u786e\u8ba4\u4e0b\u8f7d\u8fd9\u4e2a BT \u79cd\u5b50\u6587\u4ef6\uff1f\',\n          \'\u8bc6\u522b\u5230 BT \u79cd\u5b50\uff08.torrent\uff09\u6587\u4ef6\u94fe\u63a5\uff0c\u786e\u8ba4\u540e\u5c06\u76f4\u63a5\u4fdd\u5b58\u5230\u624b\u673a\uff0c\u53ef\u5728\u4e0b\u8f7d\u7ba1\u7406\u5668\u67e5\u770b\uff0c\u4e5f\u53ef\u4ee5\u5206\u4eab\u7ed9\u5176\u4ed6\u4e0b\u8f7d\u5de5\u5177\u7ee7\u7eed\u89e3\u6790\u3002\',\n          \'\u5f00\u59cb\u4e0b\u8f7d BT \u79cd\u5b50\u6587\u4ef6\uff0c\u4fdd\u5b58\u540e\u53ef\u5728\u300c\u4e0b\u8f7d\u7ba1\u7406\u300d\u4e2d\u67e5\u770b\u2026\');\n        return;\n      }\n      ovStartMagnetParse(mu);\n      return;\n    }\n    if(info.type===\'video\'){\n      if(ovVideoPlaying(info,el)){\n        ovConfirmThenDownload(info,el,\'\u786e\u8ba4\u4e0b\u8f7d\u8fd9\u4e2a\u89c6\u9891\uff1f\',\n          \'\u68c0\u6d4b\u5230\u89c6\u9891\u6b63\u5728\u64ad\u653e\u3002\\n\u4e3a\u4fdd\u8bc1\u6e05\u6670\u5ea6\u548c\u58f0\u97f3\u5b8c\u6574\uff0c\u5efa\u8bae\u5148\u5207\u5230\u6700\u9ad8\u6e05\u6670\u5ea6\u591a\u64ad\u653e\u51e0\u79d2\uff1b\u4e5f\u53ef\u4ee5\u73b0\u5728\u786e\u8ba4\u4fdd\u5b58\u5f53\u524d\u64ad\u653e\u6e05\u6670\u5ea6\u7684\u89c6\u9891\u3002\',\n          \'\u6b63\u5728\u8bfb\u53d6\u89c6\u9891\uff0c\u8bf7\u5728\u901a\u77e5\u680f\u6216\u4e0b\u8f7d\u7ba1\u7406\u5668\u67e5\u770b\u4fdd\u5b58\u8fdb\u5ea6\u2026\');\n        return;\n      }\n      var continueDownload=function(){\n        ovConfirmThenDownload(info,el,\'\u518d\u6b21\u786e\u8ba4\uff1a\u73b0\u5728\u4e0b\u8f7d\u8fd9\u4e2a\u89c6\u9891\uff1f\',\n          \'\u89c6\u9891\u8fd8\u6ca1\u6709\u5f00\u59cb\u64ad\u653e\uff0c\u73b0\u5728\u4fdd\u5b58\u53ef\u80fd\u53ea\u62ff\u5230\u4f4e\u6e05\u6670\u5ea6\u5c01\u9762\u9884\u89c8\u3001\u7f3a\u5c11\u58f0\u97f3\uff0c\u6216\u8005\u53ea\u80fd\u4fdd\u5b58\u5df2\u52a0\u8f7d\u7247\u6bb5\u3002\\n\u4ecd\u8981\u4fdd\u5b58\u5f53\u524d\u5df2\u52a0\u8f7d\u7684\u5185\u5bb9\u5417\uff1f\',\n          \'\u6b63\u5728\u8bfb\u53d6\u89c6\u9891\uff0c\u8bf7\u5728\u901a\u77e5\u680f\u6216\u4e0b\u8f7d\u7ba1\u7406\u5668\u67e5\u770b\u4fdd\u5b58\u8fdb\u5ea6\u2026\');\n      };\n      ovReaderModal(\'\u4e0b\u8f7d\u89c6\u9891\u524d\uff0c\u8bf7\u5148\u64ad\u653e\u51e0\u79d2\',\n        \'\u89c6\u9891\u9700\u8981\u5904\u4e8e\u64ad\u653e\u72b6\u6001\u3001\u52a0\u8f7d\u51fa\u771f\u5b9e\u89c6\u9891\u6d41\u540e\u624d\u80fd\u5b8c\u6574\u4fdd\u5b58\u3002\\n\u5c01\u9762\u56fe\u901a\u5e38\u53ea\u662f\u4f4e\u5206\u8fa8\u7387\u7f29\u7565\u56fe\uff0c\u672a\u64ad\u653e\u65f6\u8fd8\u53ef\u80fd\u7f3a\u5c11\u58f0\u97f3\u3001\u753b\u8d28\u6a21\u7cca\uff0c\u6216\u8005\u53ea\u80fd\u62ff\u5230\u9884\u89c8\u7247\u6bb5\u3002\\n\\n\u5efa\u8bae\u5148\u70b9\u5f00\u89c6\u9891\u64ad\u653e\u51e0\u79d2\uff08\u6700\u597d\u5207\u5230\u6700\u9ad8\u6e05\u6670\u5ea6\uff09\uff0c\u770b\u5230\u753b\u9762\u6b63\u5e38\u64ad\u653e\u540e\u518d\u56de\u6765\u4e0b\u8f7d\uff1b\u5982\u679c\u73b0\u5728\u7ee7\u7eed\uff0c\u53ea\u80fd\u4fdd\u5b58\u5f53\u524d\u5df2\u52a0\u8f7d\u5230\u7684\u90e8\u5206\u3002\',\n        [\n          {label:\'\u7ee7\u7eed\u4e0b\u8f7d\u5f53\u524d\u5185\u5bb9\',action:continueDownload},\n          {label:\'\u5148\u53bb\u64ad\u653e\uff08\u63a8\u8350\uff09\',primary:true,action:function(){\n            var v=ovFindVideoEl(info,el);\n            if(v){try{v.play&&v.play();}catch(x){}ovReaderToast(\'\u5df2\u5f00\u59cb\u64ad\u653e\u89c6\u9891\uff0c\u8bf7\u64ad\u653e\u51e0\u79d2\u540e\u518d\u70b9\u4e0b\u8f7d\uff0c\u753b\u8d28\u4f1a\u66f4\u6e05\u6670\u3002\');}\n            else{ovReaderToast(\'\u8bf7\u5148\u70b9\u5f00\u8fd9\u4e2a\u89c6\u9891\u64ad\u653e\u51e0\u79d2\uff0c\u518d\u56de\u6765\u70b9\u51fb\u4e0b\u8f7d\uff1b\u5c01\u9762\u56fe\u6e05\u6670\u5ea6\u901a\u5e38\u8f83\u4f4e\u3002\');}\n          }}\n        ]);\n      return;\n    }\n    var isGif=/\\.gif(\\?|#|$)|^data:image\\/gif/i.test(String(info.url||\'\'));\n    var isAudio=info.type===\'audio\';\n    var isFile=info.type===\'file\'||info.type===\'torrent\';\n    ovConfirmThenDownload(info,el,\n      isAudio?\'\u786e\u8ba4\u4e0b\u8f7d\u8fd9\u4e2a\u97f3\u9891\uff1f\':(isFile?\'\u786e\u8ba4\u4e0b\u8f7d\u8fd9\u4e2a\u6587\u4ef6\uff1f\':(isGif?\'\u786e\u8ba4\u4e0b\u8f7d\u8fd9\u5f20\u52a8\u56fe\uff1f\':\'\u786e\u8ba4\u4e0b\u8f7d\u8fd9\u5f20\u56fe\u7247\uff1f\')),\n      isAudio?\'\u786e\u8ba4\u540e\u5c06\u4fdd\u5b58\u5f53\u524d\u8bc6\u522b\u5230\u7684\u97f3\u9891\u6587\u4ef6\uff0c\u53ef\u5728\u4e0b\u8f7d\u7ba1\u7406\u5668\u67e5\u770b\u3002\':(isFile?\'\u786e\u8ba4\u540e\u5c06\u628a\u8be5\u6587\u4ef6\u4fdd\u5b58\u5230\u624b\u673a\uff0c\u53ef\u5728\u4e0b\u8f7d\u7ba1\u7406\u5668\u4e2d\u67e5\u770b\u3002\':(\'\u786e\u8ba4\u540e\u5c06\u628a\u8fd9\u5f20\'+(isGif?\'\u52a8\u56fe\':\'\u56fe\u7247\')+\'\u4fdd\u5b58\u5230\u624b\u673a\uff0c\u53ef\u5728\u300c\u4e0b\u8f7d\u7ba1\u7406\u300d\u91cc\u67e5\u770b\u548c\u9884\u89c8\u3002\')),\n      \'\u5f00\u59cb\u4e0b\u8f7d\uff0c\u4fdd\u5b58\u540e\u53ef\u5728\u300c\u4e0b\u8f7d\u7ba1\u7406\u300d\u4e2d\u67e5\u770b\u2026\');\n  }catch(e){}\n}\nfunction ovFmtDur(d){try{if(!isFinite(d)||d<=0)return \'\';var s=Math.floor(d%60),m=Math.floor(d/60);return m+\':\'+(s<10?\'0\':\'\')+s;}catch(e){return \'\';}}\nfunction ovReaderClosePreview(){\n  try{if(OV_RD.preview){try{OV_RD.preview.remove()}catch(e){}OV_RD.preview=null;}}catch(e){}\n}\nfunction ovReaderOpenNativeVideo(u,t){\n  try{var B=window.SilongMediaProbe;if(B&&B.openReaderVideo&&u){B.openReaderVideo(String(u),String(t||\'\\u89c6\\u9891\\u64ad\\u653e\'));return true;}}catch(e){}\n  return false;\n}\nfunction ovReaderPlayCover(it,idx){\n  try{\n    if(!it||!it.info)return;\n    var info"

.field private static final JS_HOOK_P5:Ljava/lang/String; = "=it.info;\n    if(info.direct && info.link && ovReaderIsDirectVideoUrl(info.link)){\n      ovReaderPreview(it,idx);\n      return;\n    }\n    var target=it.el||null;\n    var a=target&&target.closest?target.closest(\'a\'):null;\n    var link=info.link||(a&&a.href)||\'\';\n    // v9.1.0\uff1a\u4f18\u5148\u6253\u5f00\u72ec\u7acb\u7684\u9605\u8bfb\u89c6\u9891\u8be6\u60c5\u9875\uff0c\u4e0d\u5728\u539f\u9875\u9762\u4e8c\u6b21\u89e6\u53d1\u9605\u8bfb\u6a21\u5f0f\u8fc7\u6ee4\uff1b\u53ea\u6709\u8be6\u60c5\u9875\u91cc\u624b\u52a8\u70b9\u300c\u67e5\u770b\u539f\u7247\u300d\u624d\u770b\u539f\u7f51\u9875\n    if(link && /^https?:/i.test(link) && ovReaderOpenNativeVideo(link, info.title||\'\\u89c6\\u9891\\u8be6\\u60c5\')){\n      return;\n    }\n    // \u5148\u628a\u5168\u5c4f\u9605\u8bfb\u9762\u677f\u6536\u8d77\u6765\uff0c\u9732\u51fa\u539f\u9875\u9762\uff1b\u518d\u89e6\u53d1\u5c01\u9762\u539f\u6765\u7684\u70b9\u51fb/\u8df3\u8f6c\u903b\u8f91\n    ovReaderClose();\n    setTimeout(function(){\n      try{\n        if(target && target.click && target.isConnected){\n          target.click();\n          if(!link) return;\n          // \u6709\u4e9b\u7ad9\u70b9\u7528 a[target=_blank]\uff0c\u82e5\u70b9\u51fb\u540e\u6ca1\u8df3\u8f6c\u5219\u7531\u4e0b\u9762\u515c\u5e95\uff1b\u4f46\u5148\u7ed9\u7ad9\u70b9\u70b9\u51fb\u5904\u7406\u673a\u4f1a\n          return;\n        }\n        if(a && a.click && a.isConnected){ a.click(); return; }\n        if(link){\n          try{ var w=window.open(link,\'_blank\'); if(!w) location.href=link; }catch(e){ location.href=link; }\n        }\n      }catch(e){\n        try{ if(link) location.href=link; }catch(e2){}\n      }\n    },160);\n  }catch(e){}\n}\nfunction ovReaderPreview(it,idx){\n  try{\n    if(!OV_RD.sh||!it)return;ovReaderClosePreview();\n    var info=it.info||{};\n    var isCover=!!(info.isCover||info.isLink);\n    var isDirectCover=isCover&&!!info.direct&&!!info.link&&ovReaderIsDirectVideoUrl(info.link);\n    var back=document.createElement(\'div\');back.className=\'ovr-pv-back\';\n    var box=document.createElement(\'div\');box.className=\'ovr-pv\';\n    var head=document.createElement(\'div\');head.className=\'ovr-pv-head\';\n    var title=document.createElement(\'div\');title.className=\'ovr-pv-title\';\n    title.textContent=isDirectCover?\'\u89c6\u9891\u94fe\u63a5 \u00b7 \u5c55\u5f00\u64ad\u653e\':(isCover?\'\u89c6\u9891\u5c01\u9762\u9884\u89c8\':(info.type===\'video\'?\'\u89c6\u9891\u9884\u89c8\':\'\u56fe\u7247\u9884\u89c8\'));\n    var cls=document.createElement(\'button\');cls.type=\'button\';cls.className=\'ovr-pv-close\';cls.textContent=\'\\u00d7\';\n    cls.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClosePreview();});\n    head.appendChild(title);head.appendChild(cls);box.appendChild(head);\n    var stage=document.createElement(\'div\');stage.className=\'ovr-pv-stage\';\n    if(isDirectCover){\n      var dv=document.createElement(\'video\');dv.controls=true;dv.autoplay=true;dv.playsInline=true;dv.setAttribute(\'playsinline\',\'\');dv.setAttribute(\'webkit-playsinline\',\'\');dv.preload=\'auto\';\n      if(info.poster&&!info.poster.startsWith(\'data:image/svg\'))dv.poster=abs(info.poster);\n      dv.src=abs(info.link);\n      dv.addEventListener(\'error\',function(){\n        try{if(dv.parentNode)dv.parentNode.removeChild(dv);}catch(x){}\n        var ph=document.createElement(\'div\');ph.className=\'ovr-pv-ph\';ph.textContent=\'\u8fd9\u4e2a\u89c6\u9891\u94fe\u63a5\u4e0d\u662f\u53ef\u76f4\u63a5\u64ad\u653e\u7684\u89c6\u9891\u6d41\uff08\u53ef\u80fd\u662f\u9700\u8981\u767b\u5f55\u6216\u9632\u76d7\u94fe\u7684\u9875\u9762\uff09\u3002\\n\u53ef\u70b9\u4e0b\u65b9\u300c\u6253\u5f00\u94fe\u63a5\u300d\u5728\u7f51\u9875\u91cc\u64ad\u653e\uff0c\u6216\u70b9\u300c\u4e0b\u8f7d\u89c6\u9891\u300d\u4fdd\u5b58\u5230\u624b\u673a\u3002\';stage.appendChild(ph);\n      });\n      stage.appendChild(dv);\n      setTimeout(function(){try{dv.play&&dv.play();}catch(x){}},80);\n    }else if(isCover){\n      var wrap=document.createElement(\'div\');wrap.className=\'ovr-pv-cover\';\n      if(info.poster&&!info.poster.startsWith(\'data:image/svg\')){\n        var cim=document.createElement(\'img\');cim.alt=\'\';cim.src=abs(info.poster);\n        cim.addEventListener(\'error\',function(){try{cim.style.display=\'none\';}catch(x){}});wrap.appendChild(cim);\n      }else{\n        var cph=document.createElement(\'div\');cph.className=\'ovr-pv-ph\';cph.textContent=\'\u89c6\u9891\u5c01\u9762\\n\u70b9\u51fb\u8fd9\u91cc\u6253\u5f00\u5bf9\u5e94\u89c6\u9891\';wrap.appendChild(cph);\n      }\n      var cplay=document.createElement(\'div\');cplay.className=\'ovr-play\';wrap.appendChild(cplay);\n      wrap.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClosePreview();ovReaderPlayCover(it,idx);});\n      stage.appendChild(wrap);\n    }else if(info.type===\'video\'){\n      var v=document.createElement(\'video\');v.controls=true;v.autoplay=true;v.playsInline=true;v.setAttribute(\'playsinline\',\'\');v.setAttribute(\'webkit-playsinline\',\'\');v.setAttribute(\'autoplay\',\'\');v.preload=\'metadata\';\n      if(info.poster&&!info.poster.startsWith(\'data:image/svg\'))v.poster=abs(info.poster);\n      var vsrc=info.url||\'\';\n      if(vsrc&&vsrc.indexOf(\'blob:\')!==0)vsrc=abs(vsrc);\n      v.src=vsrc;\n      v.addEventListener(\'error\',function(){\n        try{if(v.parentNode)v.parentNode.removeChild(v);}catch(x){}\n        var ph=document.createElement(\'div\');ph.className=\'ovr-pv-ph\';ph.textContent=\'\u5f53\u524d\u4e3a\u7f51\u9875\u6d41\u5a92\u4f53\u6216\u53d7\u4fdd\u62a4\u89c6\u9891\uff0c\u9884\u89c8\u6682\u65f6\u65e0\u6cd5\u76f4\u63a5\u64ad\u653e\u3002\\n\u53ef\u70b9\u51fb\u4e0b\u65b9\u300c\u76f4\u63a5\u4e0b\u8f7d\u300d\u4fdd\u5b58\u5230\u624b\u673a\u540e\u64ad\u653e\u3002\';stage.appendChild(ph);\n      });\n      stage.appendChild(v);\n      setTimeout(function(){try{v.play&&v.play();}catch(x){}},80);\n    }else{\n      var im=document.createElement(\'img\');im.alt=\'\';\n      var isrc=info.dataUrl||info.url||\'\';\n      if(isrc&&isrc.indexOf(\'blob:\')!==0&&isrc.indexOf(\'data:\')!==0)isrc=abs(isrc);\n      im.src=isrc;\n      im.addEventListener(\'error\',function(){\n        try{if(im.parentNode)im.parentNode.removeChild(im);}catch(x){}\n        var ph=document.createElement(\'div\');ph.className=\'ovr-pv-ph\';ph.textContent=\'\u56fe\u7247\u9884\u89c8\u52a0\u8f7d\u5931\u8d25\uff0c\u53ef\u76f4\u63a5\u70b9\u51fb\u4e0b\u65b9\u300c\u76f4\u63a5\u4e0b\u8f7d\u300d\u4fdd\u5b58\u5230\u624b\u673a\u67e5\u770b\u3002\';stage.appendChild(ph);\n      });\n      stage.appendChild(im);\n    }\n    box.appendChild(stage);\n    var infoRow=document.createElement(\'div\');infoRow.className=\'ovr-pv-info\';\n    if(isCover){\n      var ctitle2=info.title||\'\u89c6\u9891\u5c01\u9762\';\n      var clinkTxt=\'\';\n      try{ if(info.link){var u0=new URL(info.link,location.href);clinkTxt=u0.hostname;} }catch(e){}\n      infoRow.textContent=\'\u70b9\u51fb\u5c01\u9762\u6253\u5f00\u5bf9\u5e94\u89c6\u9891\'+(ctitle2?\' \\u00b7 \'+ctitle2:\'\')+(clinkTxt?\' \\u00b7 \'+clinkTxt:\'\');\n    }else{\n      var dimTxt=(info.width&&info.height)?(info.width+\' \\u00d7 \'+info.height):\'\u5206\u8fa8\u7387\u672a\u77e5\';\n      var srcLabel=\'\';try{var uu=info.url||\'\';if(uu.indexOf(\'blob:\')===0)srcLabel=\'\u9875\u9762\u4e34\u65f6\u5a92\u4f53\u6d41\';else if(uu){var pu=new URL(uu,location.href);srcLabel=decodeURIComponent((pu.pathname.split(\'/\').pop()||pu.hostname));}}catch(e){}\n      infoRow.textContent=dimTxt+(srcLabel?\' \\u00b7 \'+srcLabel:\'\');box.appendChild(infoRow);\n      if(info.type===\'video\'){\n        var tip=document.createElement(\'div\');tip.className=\'ovr-pv-tip\';tip.textContent=\'\u89c6\u9891\u5efa\u8bae\u5148\u5728\u9875\u9762\u91cc\u64ad\u653e\u51e0\u79d2\u518d\u4e0b\u8f7d\uff0c\u753b\u8d28\u66f4\u6e05\u6670\uff1b\u5c01\u9762\u56fe\u5206\u8fa8\u7387\u901a\u5e38\u8f83\u4f4e\u3002\';box.appendChild(tip);\n      }\n    }\n    if(isCover)box.appendChild(infoRow);\n    var btns=document.createElement(\'div\');btns.className=\'ovr-pv-btns\';\n    var cancel=document.createElement(\'button\');cancel.type=\'button\';cancel.className=\'ovr-pv-btn\';cancel.textContent=\'\u5173\u95ed\';\n    cancel.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClosePreview();});\n    btns.appendChild(cancel);\n    if(isCover&&!isDirectCover){\n      var openP=document.createElement(\'button\');openP.type=\'button\';openP.className=\'ovr-pv-btn go\';openP.textContent=\'\u6253\u5f00\u64ad\u653e\';\n      openP.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClosePreview();ovReaderPlayCover(it,idx);});\n      btns.appendChild(openP);\n    }else if(isDirectCover){\n      var openL=document.createElement(\'button\');openL.type=\'button\';openL.className=\'ovr-pv-btn\';openL.textContent=\'\u6253\u5f00\u94fe\u63a5\';\n      openL.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClose();try{location.href=info.link;}catch(e2){}});\n      btns.appendChild(openL);\n      var dlC=document.createElement(\'button\');dlC.type=\'button\';dlC.className=\'ovr-pv-btn dl\';dlC.textContent=\'\u4e0b\u8f7d\u89c6\u9891\';\n      dlC.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClosePreview();var di={type:\'video\',url:abs(info.link),poster:info.poster||\'\',title:info.title||\'\',page:{url:location.href,title:document.title||\'\'}};ovRequestDownload(di,it.el);});\n      btns.appendChild(dlC);\n    }else{\n      var dl=document.createElement(\'button\');dl.type=\'button\';dl.className=\'ovr-pv-btn dl\';dl.textContent=info.type===\'video\'?\'\u76f4\u63a5\u4e0b\u8f7d\u89c6\u9891\':\'\u76f4\u63a5\u4e0b\u8f7d\u56fe\u7247\';\n      dl.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClosePreview();ovRequestDownload(info,it.el);});\n      btns.appendChild(dl);\n    }\n    box.appendChild(btns);\n    back.appendChild(box);\n    back.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}if(e.target===back)ovReaderClosePreview();});\n    [\'pointerdown\',\'mousedown\',\'touchstart\',\'touchend\'].forEach(function(n){back.addEventListener(n,function(e){try{e.stopPropagation();}catch(x){}},true);});\n    OV_RD.sh.appendChild(back);OV_RD.preview=back;\n  }catch(e){}\n}\nfunction ovReaderOpen(){\n  try{\n    if(!OV_RD.sh)return;\n    ovReaderClosePreview();\n    OV_RD.items=ovReaderCollect();OV_RD.open=true;OV_RD.count=OV_RD.items.length;ovReaderFabBadge(OV_RD.count);try{var __sm=OV_RD.sortMode||\'new\';if(__sm===\'new\'||__sm===\'old\'){for(var __i=0;__i<OV_RD.items.length;__i++)OV_RD.items[__i].__i=__i;OV_RD.items.sort(function(a,b){var d=((a.info&&a.info._cap)||0)-((b.info&&b.info._cap)||0);if(d===0)d=(a.__i-b.__i);return __sm===\'new\'?-d:d;});}}catch(e){}\n    if(OV_RD.fab)OV_RD.fab.style.display=\'none\';\n    if(OV_RD.panel){try{OV_RD.panel.remove()}catch(e){}OV_RD.panel=null;}\n    var p=document.createElement(\'div\');p.className=\'ovr-panel\';\n    var head=document.createElement(\'div\');head.className=\'ovr-head\';\n    var row=document.createElement(\'div\');row.className=\'ovr-hrow\';\n    var back=document.createElement(\'button\');back.type=\'button\';back.className=\'ovr-back\';back.textContent=\'\\u2039 \u8fd4\u56de\u9875\u9762\';\n    back.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClose();});\n    var title=document.createElement(\'div\');title.className=\'ovr-title\';title.textContent=\'\u5df2\u8bfb\u53d6\u7684\u56fe\u7247\u3001\u89c6\u9891\u4e0e\u5c01\u9762\';\n    var cnt=document.createElement(\'div\');cnt.className=\'ovr-count\';cnt.textContent=OV_RD.items.length+\' \u4e2a\';\n    row.appendChild(back);row.appendChild(title);row.appendChild(cnt);var sortBtn=document.createElement(\'button\');sortBtn.type=\'button\';sortBtn.className=\'ovr-back ovr-sort\';sortBtn.style.cssText=\'margin-left:6px!important;padding:6px 8px!important;font-size:11px!important;white-space:nowrap!important;flex-shrink:0!important;\';var sortTxt=function(m){return m===\'old\'?\'\u6700\u65e9\u2191\':(m===\'dom\'?\'\u539f\u5e8f\':\'\u6700\u65b0\u2193\');};sortBtn.textContent=sortTxt(OV_RD.sortMode);sortBtn.title=\'\u5207\u6362\u722c\u53d6\u5217\u8868\u6392\u5e8f\';sortBtn.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}var cur=OV_RD.sortMode||\'new\';OV_RD.sortMode=cur===\'new\'?\'old\':(cur===\'old\'?\'dom\':\'new\');try{localStorage.setItem(\'__slCapSort\',OV_RD.sortMode);}catch(x){}ovReaderOpen();});row.appendChild(sortBtn);head.appendChild(row);\n    var swRow=document.createElement(\'div\');swRow.className=\'ovr-switch-row\';\n    var swText=document.createElement(\'div\');swText.className=\'ovr-switch-text\';\n    var swLabel=document.createElement(\'div\');swLabel.className=\'ovr-switch-label\';swLabel.textContent=\'\u56fe\u7247 / \u89c6\u9891\u4e0a\u7684\u4e0b\u8f7d\u6309\u94ae\';\n    var swHint=document.createElement(\'div\');swHint.className=\'ovr-switch-hint\';swHint.textContent=OV_ATTACH?\'\u5df2\u5f00\u542f\uff1a\u9875\u9762\u56fe\u7247 / \u89c6\u9891\u53f3\u4e0a\u89d2\u663e\u793a\u534a\u900f\u660e\u4e0b\u8f7d\u6309\u94ae\':\'\u5df2\u5173\u95ed\uff1a\u9875\u9762\u53ea\u4fdd\u7559\u53f3\u4e0b\u89d2\u6d6e\u6807\uff0c\u9875\u9762\u66f4\u6e05\u723d\';\n    swText.appendChild(swLabel);swText.appendChild(swHint);\n    var swBtn=document.createElement(\'button\');swBtn.type=\'button\';swBtn.className=\'ovr-switch\'+(OV_ATTACH?\' on\':\'\');swBtn.setAttribute(\'aria-label\',\'\u5207\u6362\u9875\u9762\u5185\u56fe\u7247\u89c6\u9891\u4e0b\u8f7d\u6309\u94ae\');swBtn.setAttribute(\'aria-pressed\',OV_ATTACH?\'true\':\'false\');swBtn.innerHTML=\'<span class=\"ovr-knob\"></span>\';\n    swBtn.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}OV_ATTACH=!OV_ATTACH;window.__SL_OV_ATTACH=OV_ATTACH;try{if(window.SilongMediaProbe&&window.SilongMediaProbe.setAttachButtons)window.SilongMediaProbe.setAttachButtons(OV_ATTACH);}catch(x){}if(OV_ATTACH){ovArm();ovScan();}else{ovRemoveAttachButtons();}swBtn.className=\'ovr-switch\'+(OV_ATTACH?\' on\':\'\');swBtn.setAttribute(\'aria-pressed\',OV_ATTACH?\'true\':\'false\');swHint.textContent=OV_ATTACH?\'\u5df2\u5f00\u542f\uff1a\u9875\u9762\u56fe\u7247 / \u89c6\u9891\u53f3\u4e0a\u89d2\u663e\u793a\u534a\u900f\u660e\u4e0b\u8f7d\u6309\u94ae\':\'\u5df2\u5173\u95ed\uff1a\u9875\u9762\u53ea\u4fdd\u7559\u53f3\u4e0b\u89d2\u6d6e\u6807\uff0c\u9875\u9762\u66f4\u6e05\u723d\';ovReaderToast(OV_ATTACH?\'\u5df2\u6062\u590d\uff1a\u9875\u9762\u5185\u56fe\u7247 / \u89c6\u9891\u4e0b\u8f7d\u6309\u94ae\u5df2\u663e\u793a\':\'\u5df2\u5173\u95ed\u9875\u9762\u5185\u4e0b\u8f7d\u6309\u94ae\uff0c\u4ec5\u4fdd\u7559\u53f3\u4e0b\u89d2\u6d6e\u6807\');});\n    swRow.appendChild(swText);swRow.appendChild(swBtn);head.appendChild(swRow);\n    var note=document.createElement(\'div\');note.className=\'ovr-note\';note.textContent=\'\u4ec5\u5305\u542b\u5f53\u524d\u9875\u9762\u5df2\u52a0\u8f7d\u51fa\u6765\u7684\u56fe\u7247\u3001\u89c6\u9891\u548c\u89c6\u9891\u5c01\u9762/\u94fe\u63a5\uff1b\u8fd8\u6ca1\u52a0\u8f7d\u7684\u5185\u5bb9\u4e0d\u4f1a\u8bfb\u53d6\u6216\u4e0b\u8f7d\u3002\u5361\u7247\u56fa\u5b9a\u5c3a\u5bf8\u3001\u4e24\u5217\u6392\u5217\uff1b\u89c6\u9891\u5c01\u9762\u4fdd\u7559\u539f\u7f51\u9875\u7684\u70b9\u51fb\u8df3\u8f6c\u903b\u8f91\uff0c\u70b9\u51fb\u5373\u53ef\u6253\u5f00\u5bf9\u5e94\u89c6\u9891\uff1b\u65e0\u6cd5\u722c\u53d6\u7684\u89c6\u9891\u4ee5\u94fe\u63a5\u5f62\u5f0f\u5c55\u5f00\u64ad\u653e\u3002\u4e0a\u65b9\u5f00\u5173\u53ef\u5173\u95ed\u9875\u9762\u56fe\u7247 / \u89c6\u9891\u4e0a\u7684\u9644\u7740\u4e0b\u8f7d\u6309\u94ae\uff0c\u5173\u95ed\u540e\u53ea\u4fdd\u7559\u53f3\u4e0b\u89d2\u6d6e\u6807\u3002\';\n    head.appendChild(note);p.appendChild(head);\n    var grid=document.createElement(\'div\');grid.className=\'ovr-grid\';\n    if(!OV_RD.items.length){\n      var empty=document.createElement(\'div\');empty.className=\'ovr-empty\';empty.textContent=\'\u5f53\u524d\u9875\u9762\u8fd8\u6ca1\u6709\u5df2\u52a0\u8f7d\u7684\u56fe\u7247\u3001\u89c6\u9891\u6216\u89c6\u9891\u94fe\u63a5\u3002\\n\u56de\u5230\u9875\u9762\u5237\u65b0\u6216\u6ed1\u52a8\u52a0\u8f7d\u51fa\u5185\u5bb9\u540e\uff0c\u53f3\u4e0b\u89d2\u6d6e\u6807\u4e0a\u7684\u6570\u91cf\u4f1a\u81ea\u52a8\u66f4\u65b0\u3002\';grid.appendChild(empty);\n    }else{\n      for(var i=0;i<OV_RD.items.length;i++){(function(it,idx){\n        var info=it.info;var isCover=!!(info.isCover||info.isLink);\n        var card=document.createElement(\'div\');card.className=\'ovr-card\';\n        card.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}if(isCover)ovReaderPlayCover(it,idx);else ovReaderPreview(it,idx);});\n        var th=document.createElement(\'div\');th.className=\'ovr-thumb\';\n        var hasPoster=!!info.poster&&!String(info.poster).startsWith(\'data:image/svg\');\n        if(hasPoster){\n          var pm=document.createElement(\'img\');pm.loading=\'lazy\';pm.alt=\'\';pm.src=abs(info.poster);\n          pm.onerror=function(){try{pm.remove();}catch(e){}};th.appendChild(pm);\n        }else if(info.type===\'image\'&&info.url&&info.url.indexOf(\'blob:\')!==0){\n          var im=document.createElement(\'img\');im.loading=\'lazy\';im.alt=\'\';im.src=abs(info.url);\n          im.onerror=function(){try{im.style.display=\'none\';}catch(e){}};th.appendChild(im);\n        }else{\n          var ph=document.createElement(\'div\');ph.className=\'ovr-vph\';ph.innerHTML=\'<span>\'+(info.type===\'video\'?\'\\u25b6\':\'\\u25a1\')+\'</span>\'+(isCover?(info.direct?\'\u89c6\u9891\u94fe\u63a5\':\'\u89c6\u9891\u5c01\u9762\'):(info.type===\'video\'?\'\u5df2\u52a0\u8f7d\u89c6\u9891\':\'\u5df2\u52a0\u8f7d\u56fe\u7247\'));th.appendChild(ph);\n        }\n        if(info.type===\'video\'){ var po=document.createElement(\'div\');po.className=\'ovr-play\';th.appendChild(po); }\n        var tag=document.createElement(\'div\');tag.className=\'ovr-tag\'+(isCover?\' cover\':\'\');tag.textContent=isCover?(info.direct?\'\u89c6\u9891\u94fe\u63a5\':\'\u89c6\u9891\u5c01\u9762\'):(info.type===\'video\'?\'\u89c6\u9891\':\'\u56fe\u7247\');th.appendChild(tag);\n        var dur=ovFmtDur(info.duration);if(dur){var dd=document.createElement(\'div\');dd.className=\'ovr-dur\';dd.textContent=dur;th.appendChild(dd);}\n        card.appendChild(th);\n        var meta=document.createElement(\'div\');meta.className=\'ovr-meta\';\n        var dim=document.createElement(\'div\');dim.className=\'ovr-dim\';\n        if(isCover) dim.textContent=info.direct?\'\u70b9\u51fb\u5c55\u5f00\u64ad\u653e\u89c6\u9891\':\'\u70b9\u51fb\u5c01\u9762\u6253\u5f00\u89c6\u9891\';\n        else dim.textContent=(info.width&&info.height)?(info.width+\' \\u00d7 \'+info.height):\'\u5206\u8fa8\u7387\u672a\u77e5\';\n        meta.appendChild(dim);\n        var srcLabel=\'\';try{\n          if(isCover){\n            if(info.title) srcLabel=info.title;\n            else if(info.link){var lu=new URL(info.link,location.href);srcLabel=lu.hostname;}\n            else srcLabel=\'\u89c6\u9891\u5c01\u9762\';\n          }else{\n            var uu=info.url||\'\';\n            if(uu.indexOf(\'blob:\')===0)srcLabel=\'\u9875\u9762\u4e34\u65f6\u89c6\u9891\u6d41\';\n            else if(uu){var pu=new URL(uu,location.href);srcLabel=decodeURIComponent((pu.pathname.split(\'/\').pop()||pu.hostname));}\n          }\n        }catch(e){}\n        var src=document.createElement(\'div\');src.className=\'ovr-src\';src.textContent=srcLabel||(isCover?\'\u89c6\u9891\u5c01\u9762\':(info.type===\'video\'?\'\u89c6\u9891\':\'\u56fe\u7247\'));meta.appendChild(src);\n        if(info.type===\'video\'){var vt=document.createElement(\'div\');vt.className=\'ovr-vtip\';vt.textContent=isCover?\'\u70b9\u51fb\u8fdb\u5165\u539f\u7f51\u9875\u64ad\u653e\uff0c\u64ad\u653e\u540e\u518d\u4e0b\u8f7d\u66f4\u6e05\u6670\':\'\u5efa\u8bae\u5148\u64ad\u653e\u51e0\u79d2\u518d\u4e0b\u8f7d\uff0c\u753b\u8d28\u66f4\u6e05\u6670\';meta.appendChild(vt);}\n        card.appendChild(meta);\n        var btn=document.createElement(\'button\');btn.type=\'button\';btn.className=\'ovr-btn\';btn.textContent=isCover?\'\\u25b6 \u6253\u5f00\u64ad\u653e\':\'\u9884\u89c8 / \u4e0b\u8f7d\';\n        btn.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}if(isCover)ovReaderPlayCover(it,idx);else ovReaderPreview(it,idx);});\n        card.appendChild(btn);grid.appendChild(card);\n      })(OV_RD.items[i],i);}\n    }\n    p.appendChild(grid);OV_RD.sh.appendChild(p);OV_RD.panel=p;\n  }catch(e){}\n}\nfunction ovReaderClose(){\n  try{ovReaderClosePreview();ovReaderCloseModal();if(OV_RD.panel){try{OV_RD.panel.remove()}catch(e){}OV_RD.panel=null;}OV_RD.open=false;if(OV_RD.fab)OV_RD.fab.style.display=\'flex\';if(window.__slReaderScan)window.__slReaderScan();}catch(e){}\n}\n\nwindow.__slSetMediaOverlay=function(on,mode,attach){try{OV=!!on;OV_MODE=(mode===\'reader\'||mode===\'full\')?\'reader\':\'buttons\';OV_ATTACH=attach!==false;window.__SL_OV_MODE=OV_MODE;window.__SL_OV_ATTACH=OV_ATTACH;if(!OV){ovRemoveAll();return;}if(window.__slReaderArm)window.__slReaderArm();else{ovReaderHost();if(OV_RD.fab)OV_RD.fab.style.display=OV_RD.open?\'none\':\'flex\';}if(OV_ATTACH){ovArm();ovScan();}else{ovRemoveAttachButtons();if(window.__slReaderScan)window.__slReaderScan();}if(OV_RD.fab)OV_RD.fab.style.display=OV_RD.open?\'none\':\'flex\';setTimeout(function(){if(OV)ovScan();},250);setTimeout(function(){if(OV)ovScan();},700);setTimeout(function(){if(OV)ovScan();},1500);setTimeout(function(){if(OV)ovScan();},3000);}catch(e){}};})();"

.field private static final KEY_MT_THREADS:Ljava/lang/String; = "mt_threads"

.field public static final MT_MAX:I = 0xc

.field public static final MT_MIN:I = 0x2

.field public static final OVERLAY_MODE_BUTTONS:Ljava/lang/String; = "buttons"

.field public static final OVERLAY_MODE_READER:Ljava/lang/String; = "reader"

.field private static final PREF_DL:Ljava/lang/String; = "silong_download_engine"

.field public static final PREF_MEDIA_ATTACH_BUTTONS:Ljava/lang/String; = "pref_media_overlay_attach_buttons"

.field public static final PREF_MEDIA_OVERLAY:Ljava/lang/String; = "pref_media_sniff_overlay_v2"

.field public static final PREF_MEDIA_OVERLAY_MODE:Ljava/lang/String; = "pref_media_overlay_mode"

.field private static final PROBE_TTL_MS:J = 0x9c4L

.field private static final SNIFF_TTL_MS:J = 0x2bf20L

.field private static final STATES:Ljava/util/WeakHashMap;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/WeakHashMap<",
            "Landroid/webkit/WebView;",
            "Lsilong/gay/MediaDownloadHelper$PageState;",
            ">;"
        }
    .end annotation
.end field

.field private static final TAG:Ljava/lang/String; = "SilongMediaDl"


# direct methods
.method static bridge synthetic -$$Nest$smdispatchMediaItem(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;)V
    .locals 0

    invoke-static {p0, p1, p2, p3}, Lsilong/gay/MediaDownloadHelper;->dispatchMediaItem(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;)V

    return-void
.end method

.method static bridge synthetic -$$Nest$smenqueueResolvedTwitter(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z
    .locals 0

    invoke-static/range {p0 .. p6}, Lsilong/gay/MediaDownloadHelper;->enqueueResolvedTwitter(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z

    move-result p0

    return p0
.end method

.method static bridge synthetic -$$Nest$smfetchBytes(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;ILjava/lang/String;)[B
    .locals 0

    invoke-static/range {p0 .. p5}, Lsilong/gay/MediaDownloadHelper;->fetchBytes(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;ILjava/lang/String;)[B

    move-result-object p0

    return-object p0
.end method

.method static bridge synthetic -$$Nest$smhandleDownloadStart(Landroid/webkit/WebView;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;J)V
    .locals 0

    invoke-static/range {p0 .. p6}, Lsilong/gay/MediaDownloadHelper;->handleDownloadStart(Landroid/webkit/WebView;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;J)V

    return-void
.end method

.method static bridge synthetic -$$Nest$smnullToEmpty(Ljava/lang/String;)Ljava/lang/String;
    .locals 0

    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->nullToEmpty(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static bridge synthetic -$$Nest$smparseItemJson(Ljava/lang/String;)Lsilong/gay/MediaDownloadHelper$MediaItem;
    .locals 0

    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->parseItemJson(Ljava/lang/String;)Lsilong/gay/MediaDownloadHelper$MediaItem;

    move-result-object p0

    return-object p0
.end method

.method static bridge synthetic -$$Nest$smparseIv(Ljava/lang/String;)[B
    .locals 0

    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->parseIv(Ljava/lang/String;)[B

    move-result-object p0

    return-object p0
.end method

.method static bridge synthetic -$$Nest$smperformSave(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;)V
    .locals 0

    invoke-static {p0, p1, p2, p3, p4}, Lsilong/gay/MediaDownloadHelper;->performSave(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;)V

    return-void
.end method

.method static bridge synthetic -$$Nest$smresolveFileName(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/lang/String;
    .locals 0

    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->resolveFileName(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static bridge synthetic -$$Nest$smresolveItem(Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;)Lsilong/gay/MediaDownloadHelper$MediaItem;
    .locals 0

    invoke-static {p0, p1}, Lsilong/gay/MediaDownloadHelper;->resolveItem(Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;)Lsilong/gay/MediaDownloadHelper$MediaItem;

    move-result-object p0

    return-object p0
.end method

.method static bridge synthetic -$$Nest$smscoreMedia(Ljava/lang/String;)I
    .locals 0

    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->scoreMedia(Ljava/lang/String;)I

    move-result p0

    return p0
.end method

.method static bridge synthetic -$$Nest$smsequenceIv(I)[B
    .locals 0

    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->sequenceIv(I)[B

    move-result-object p0

    return-object p0
.end method

.method static bridge synthetic -$$Nest$smstate(Landroid/webkit/WebView;)Lsilong/gay/MediaDownloadHelper$PageState;
    .locals 0

    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->state(Landroid/webkit/WebView;)Lsilong/gay/MediaDownloadHelper$PageState;

    move-result-object p0

    return-object p0
.end method

.method static bridge synthetic -$$Nest$smsyncOverlayAll()V
    .locals 0

    invoke-static {}, Lsilong/gay/MediaDownloadHelper;->syncOverlayAll()V

    return-void
.end method

.method static bridge synthetic -$$Nest$smtoast(Landroid/app/Activity;Ljava/lang/String;)V
    .locals 0

    invoke-static {p0, p1}, Lsilong/gay/MediaDownloadHelper;->toast(Landroid/app/Activity;Ljava/lang/String;)V

    return-void
.end method

.method static bridge synthetic -$$Nest$smtrimExt(Ljava/lang/String;)Ljava/lang/String;
    .locals 0

    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->trimExt(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static constructor <clinit>()V
    .locals 1

    .line 155
    new-instance v0, Ljava/util/WeakHashMap;

    invoke-direct {v0}, Ljava/util/WeakHashMap;-><init>()V

    sput-object v0, Lsilong/gay/MediaDownloadHelper;->ATTACHED:Ljava/util/WeakHashMap;

    .line 156
    new-instance v0, Ljava/util/WeakHashMap;

    invoke-direct {v0}, Ljava/util/WeakHashMap;-><init>()V

    sput-object v0, Lsilong/gay/MediaDownloadHelper;->STATES:Ljava/util/WeakHashMap;

    .line 2971
    invoke-static {}, Lsilong/gay/MediaDownloadHelper;->buildJsHook()Ljava/lang/String;

    move-result-object v0

    sput-object v0, Lsilong/gay/MediaDownloadHelper;->JS_HOOK:Ljava/lang/String;

    return-void
.end method

.method private constructor <init>()V
    .locals 0

    .line 107
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static attach(Landroid/app/Activity;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$Host;)V
    .locals 3

    if-eqz p0, :cond_2

    if-eqz p1, :cond_2

    if-nez p2, :cond_0

    goto :goto_0

    :cond_0
    :try_start_0
    sget-object v0, Lsilong/gay/MediaDownloadHelper;->ATTACHED:Ljava/util/WeakHashMap;

    .line 247
    monitor-enter v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    .line 248
    :try_start_1
    invoke-virtual {v0, p1}, Ljava/util/WeakHashMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Lsilong/gay/MediaDownloadHelper$AttachInfo;

    if-eqz v1, :cond_1

    .line 250
    new-instance v2, Ljava/lang/ref/WeakReference;

    invoke-direct {v2, p0}, Ljava/lang/ref/WeakReference;-><init>(Ljava/lang/Object;)V

    iput-object v2, v1, Lsilong/gay/MediaDownloadHelper$AttachInfo;->actRef:Ljava/lang/ref/WeakReference;

    .line 251
    iput-object p2, v1, Lsilong/gay/MediaDownloadHelper$AttachInfo;->host:Lsilong/gay/MediaDownloadHelper$Host;

    .line 252
    invoke-static {p1}, Lsilong/gay/MediaDownloadHelper;->inject(Landroid/webkit/WebView;)V

    .line 253
    monitor-exit v0

    return-void

    .line 255
    :cond_1
    new-instance v1, Lsilong/gay/MediaDownloadHelper$AttachInfo;

    invoke-direct {v1, p0, p2}, Lsilong/gay/MediaDownloadHelper$AttachInfo;-><init>(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;)V

    invoke-virtual {v0, p1, v1}, Ljava/util/WeakHashMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 256
    monitor-exit v0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    .line 257
    :try_start_2
    invoke-static {p1}, Lsilong/gay/MediaDownloadHelper;->state(Landroid/webkit/WebView;)Lsilong/gay/MediaDownloadHelper$PageState;

    .line 258
    new-instance v0, Lsilong/gay/MediaDownloadHelper$Bridge;

    invoke-direct {v0, p0, p1, p2}, Lsilong/gay/MediaDownloadHelper$Bridge;-><init>(Landroid/app/Activity;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$Host;)V

    const-string p0, "SilongMediaProbe"

    invoke-virtual {p1, v0, p0}, Landroid/webkit/WebView;->addJavascriptInterface(Ljava/lang/Object;Ljava/lang/String;)V

    .line 259
    new-instance p0, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda18;

    invoke-direct {p0, p1}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda18;-><init>(Landroid/webkit/WebView;)V

    invoke-virtual {p1, p0}, Landroid/webkit/WebView;->setOnLongClickListener(Landroid/view/View$OnLongClickListener;)V

    .line 260
    new-instance p0, Lsilong/gay/MediaDownloadHelper$1;

    invoke-direct {p0, p1}, Lsilong/gay/MediaDownloadHelper$1;-><init>(Landroid/webkit/WebView;)V

    invoke-virtual {p1, p0}, Landroid/webkit/WebView;->setDownloadListener(Landroid/webkit/DownloadListener;)V

    .line 265
    invoke-static {p1}, Lsilong/gay/MediaDownloadHelper;->inject(Landroid/webkit/WebView;)V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    goto :goto_0

    :catchall_0
    move-exception p0

    .line 256
    :try_start_3
    monitor-exit v0
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    :try_start_4
    throw p0
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1

    :catchall_1
    move-exception p0

    const-string p1, "SilongMediaDl"

    const-string p2, "attach failed"

    .line 266
    invoke-static {p1, p2, p0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    :cond_2
    :goto_0
    return-void
.end method

.method public static attachSimple(Landroid/app/Activity;Landroid/webkit/WebView;)V
    .locals 1

    .line 271
    new-instance v0, Lsilong/gay/MediaDownloadHelper$2;

    invoke-direct {v0, p0}, Lsilong/gay/MediaDownloadHelper$2;-><init>(Landroid/app/Activity;)V

    invoke-static {p0, p1, v0}, Lsilong/gay/MediaDownloadHelper;->attach(Landroid/app/Activity;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$Host;)V

    return-void
.end method

.method private static buildJsHook()Ljava/lang/String;
    .locals 2

    .line 2973
    new-instance v0, Ljava/lang/StringBuilder;

    const v1, 0x128e0

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(I)V

    const-string v1, "(function(){if(window.__silongMediaHookV2)return;window.__silongMediaHookV2=true;var B=window.SilongMediaProbe;if(!B){B={onTouchProbe:function(){},clearTouchProbe:function(){},onMediaLongPress:function(){},onBlobDownload:function(){},onMediaQuickDownload:function(){},onLongPressBlock:function(){},onBlockBlank:function(){},setAttachButtons:function(){},onMagnetLink:function(){}};}var OV=false;var OV_MODE=\"buttons\";var OV_ATTACH=true;var OV_TICK=0;var OV_SCROLLING=0;var OV_MAP=null;var OV_ITEMS=[];var OV_LAYER=null;var OV_TIMER=null;var OV_SCAN_TIMER=null;var OV_MUT=null;var OV_LISTEN=false;var OV_RAF=0;var OV_SCAN_DEBOUNCE=null;var BL_HL=null;var BL_HL_T=null;var BL_PREV=null;var SUPPRESS_UNTIL=0;var LAST_LP_EL=null;var LAST_LP_AT=0;var LONG=520;var timer=null;var sx=0,sy=0,lastEl=null,longFired=false;var MEDIA_RE=/\\.(jpg|jpeg|png|gif|webp|bmp|svg|avif|heic|tiff?|ico|mp4|m4v|webm|mkv|mov|avi|flv|wmv|ts|m3u8|mpd|3gp|mp3|m4a|aac|ogg|oga|wav|flac|opus|amr|zip|rar|7z|tar|gz|apk|pdf|docx?|xlsx?|pptx?|epub|txt|torrent)(\\?|#|$)/i;function abs(u){try{return new URL(u,location.href).href}catch(e){return u||\'\'}}function isMediaUrl(u){if(!u)return false;var s=String(u).toLowerCase();return /\\.(m3u8|mpd|mp4|m4v|m4s|webm|mov|mkv|flv|wmv|avi|ts|mp3|m4a|aac|ogg|oga|wav|flac|opus|amr|gif|jpg|jpeg|png|webp|bmp|avif|svg)(\\?|#|$)/.test(s)||s.indexOf(\'.m3u8?\')>=0||s.indexOf(\'.mp4?\')>=0||s.indexOf(\'video.twimg.com/\')>=0||s.indexOf(\'pbs.twimg.com/media/\')>=0||s.indexOf(\'format=jpg\')>=0||s.indexOf(\'format=png\')>=0||s.indexOf(\'format=webp\')>=0||s.indexOf(\'videoplayback\')>=0;}function bgOf(el){try{var st=getComputedStyle(el);var bg=st&&st.backgroundImage;if(!bg||bg===\'none\')return \'\';var i=bg.indexOf(\'url(\');if(i<0)return \'\';var v=bg.slice(i+4).trim();if(v.charAt(v.length-1)===\')\')v=v.slice(0,-1).trim();var q=v.charAt(0);if(q===\'\"\'||q===\"\'\"){var e=v.lastIndexOf(q);if(e>0)v=v.slice(1,e);}v=v.trim();return v;}catch(e){return \'\'}}function videoInfo(n){var u=n.currentSrc||n.src||n.getAttribute(\'src\')||\'\';var arr=[];try{n.querySelectorAll(\'source\').forEach(function(s){var x=s.src||s.getAttribute(\'src\');if(x)arr.push(abs(x))})}catch(e){}return {url:abs(u),sources:arr,type:\'video\',mime:\'\',poster:n.poster||n.getAttribute(\'poster\')||\'\',duration:n.duration||0,width:n.videoWidth||0,height:n.videoHeight||0};}function findNearVideo(el){try{var r=el&&el.getBoundingClientRect?el.getBoundingClientRect():null;var p=el;for(var k=0;k<5&&p;k++,p=p.parentElement){var vs=p.querySelectorAll?p.querySelectorAll(\'video\'):[];for(var i=0;i<vs.length;i++){var v=vs[i];var vr=v.getBoundingClientRect();if(r&&r.width>0&&r.height>0&&vr.width>0&&vr.height>0){var ox=Math.max(0,Math.min(r.right,vr.right)-Math.max(r.left,vr.left));var oy=Math.max(0,Math.min(r.bottom,vr.bottom)-Math.max(r.top,vr.top));if(ox*oy>Math.min(r.width*r.height,vr.width*vr.height)*0.22)return v;}else if(v.currentSrc||v.src)return v;}}return null}catch(e){return null}}function mediaOf(el){ try{if(!el)return null;if(el.nodeType===3)el=el.parentNode;var n=el,up=0; while(n&&n.nodeType===1&&up<7){var tag=(n.tagName||\'\').toLowerCase();  if(tag===\'video\'){return videoInfo(n);}  if(tag===\'audio\'){var au=n.currentSrc||n.src||n.getAttribute(\'src\')||\'\';var a2=[];try{n.querySelectorAll(\'source\').forEach(function(s){var x=s.src||s.getAttribute(\'src\');if(x)a2.push(abs(x))})}catch(e){}return {url:abs(au),sources:a2,type:\'audio\',duration:n.duration||0};}  if(tag===\'source\'){var su=n.src||n.getAttribute(\'src\')||\'\';if(su){var par=n.parentElement;var pt=par?(par.tagName||\'\').toLowerCase():\'\';return {url:abs(su),type:pt===\'audio\'?\'audio\':\'video\',sources:[abs(su)]};}}  if(tag===\'img\'){var nv=findNearVideo(n);if(nv)return videoInfo(nv);var iu=n.currentSrc||n.src||n.getAttribute(\'data-src\')||n.getAttribute(\'data-original\')||n.getAttribute(\'data-url\')||\'\';if(!iu){try{var srcset=n.getAttribute(\'srcset\')||\'\';if(srcset){var p=srcset.split(\',\');iu=(p[p.length-1]||\'\').trim().split(\' \')[0];}}catch(e){}}    if(iu)return {url:abs(iu),type:\'image\',width:n.naturalWidth||0,height:n.naturalHeight||0,alt:n.alt||\'\',srcset:!!n.getAttribute(\'srcset\')};}  if(tag===\'picture\'){var im=n.querySelector(\'img\');if(im)return mediaOf(im);}  if(tag===\'canvas\'){try{var cu=n.toDataURL(\'image/png\');if(cu&&cu.length>30)return {url:\'\',dataUrl:cu,type:\'image\',mime:\'image/png\'}}catch(e){}return null;}  if(tag===\'image\'){var hu=n.getAttribute(\'href\')||n.getAttribute(\'xlink:href\')||\'\';if(hu)return {url:abs(hu),type:\'image\'};}  if(tag===\'a\'){var h=n.href||n.getAttribute(\'href\')||\'\';if(h){var lh=h.toLowerCase();if(lh.indexOf(\'magnet:\')===0||lh.indexOf(\'ftp://\')===0||lh.indexOf(\'ed2k://\')===0||lh.indexOf(\'thunder://\')===0||lh.indexOf(\'xunlei://\')===0||MEDIA_RE.test(lh)){var t=mediaTypeByUrl(h);return {url:abs(h),type:t,name:n.getAttribute(\'download\')||\'\',source:\'\u94fe\u63a5\u76ee\u6807\'};}}}  if((tag===\'div\'||tag===\'section\'||tag===\'span\'||tag===\'button\')&&n.querySelector){var qv=n.querySelector(\'video\');if(qv){var cn=String(n.className||\'\');var vc=String(qv.className||\'\');if(/player|video|media|overlay|cover|poster|shaka|jw|plyr|vjs/i.test(cn+\' \'+vc)||(n.querySelectorAll(\'video\').length===1&&n.querySelectorAll(\'img\').length===0&&n.getBoundingClientRect().height>0))return videoInfo(qv);}}  var bg=bgOf(n);if(bg&&(/^https?:|^data:image|^blob:/i.test(bg)||isMediaUrl(bg))&&!(findNearVideo(n))){return {url:abs(bg),type:\'image\',source:\'\u80cc\u666f\u56fe\'};}  n=n.parentElement;up++; } }catch(e){}return null;}function mediaTypeByUrl(u){var s=String(u||\'\').toLowerCase();if(s.indexOf(\'magnet:\')===0||/\\.torrent(\\?|$)/.test(s))return \'magnet\';if(/\\.(mp3|m4a|aac|ogg|oga|wav|flac|opus|amr)(\\?|#|$)/.test(s))return \'audio\';if(/\\.(mp4|m4v|webm|mkv|mov|avi|flv|wmv|ts|m3u8|mpd|3gp)(\\?|#|$)/.test(s)||s.indexOf(\'video.twimg.com/\')>=0)return \'video\';if(/\\.(jpg|jpeg|png|gif|webp|bmp|svg|avif|heic|tiff?|ico)(\\?|#|$)/.test(s))return \'image\';return \'file\';}function collectResources(){var out=[],imgs=[],seen={};function add(u,isImg){if(!u)return;try{u=abs(u)}catch(e){}if(!u||seen[u])return;if(!/^https?:/i.test(u))return;seen[u]=1;(isImg?imgs:out).push(u);} function isStreamUrl(u){var l=String(u||\'\').toLowerCase();if(/\\.(m4s|ts)(\\?|#|$)/.test(l))return false;if(/\\.(jpg|jpeg|png|webp|gif|bmp|svg|avif|ico)(\\?|#|$)/.test(l)||l.indexOf(\'format=jpg\')>=0||l.indexOf(\'format=png\')>=0||l.indexOf(\'format=webp\')>=0||l.indexOf(\'pbs.twimg.com/media/\')>=0)return false;return /\\.(m3u8|mp4|m4v|webm|mov)(\\?|#|$)/.test(l)||l.indexOf(\'.m3u8?\')>=0||l.indexOf(\'.mp4?\')>=0||l.indexOf(\'video.twimg.com/\')>=0||l.indexOf(\'videoplayback\')>=0||l.indexOf(\'/hls/\')>=0||l.indexOf(\'/m3u8/\')>=0||l.indexOf(\'manifest.mpd\')>=0;} try{performance.getEntriesByType(\'resource\').forEach(function(e){var n=e.name||\'\';if(!isMediaUrl(n))return;add(n,!isStreamUrl(n));});}catch(e){} try{document.querySelectorAll(\'video,audio,source\').forEach(function(v){var x=v.currentSrc||v.src||v.getAttribute(\'src\');if(x)add(x,false);v.querySelectorAll&&v.querySelectorAll(\'source\').forEach(function(s){var y=s.src||s.getAttribute(\'src\');if(y)add(y,false)});});}catch(e){} try{var html=\'\';try{html=document.documentElement?document.documentElement.innerHTML:\'\';}catch(e){}if(html){html=html.replace(/\\\\\\//g,\'/\').replace(/\\\\u0026/g,\'&\').replace(/&amp;/g,\'&\');var re=/https?:\\/\\/[^\\s\"\'<>\\\\]+?\\.(?:m3u8|mp4)(?:\\?[^\\s\"\'<>\\\\]*)?/gi;var mm,guard=0;while((mm=re.exec(html))&&guard<600){guard++;var uu=mm[0];if(/video\\.twimg\\.com/i.test(uu)||/\\/vid\\/avc1\\//i.test(uu)||/amplify_video|ext_tw_video/i.test(uu))add(uu,false);}var tw=/https?:\\/\\/video\\.twimg\\.com\\/[^\\s\"\'<>\\\\]+?(?:\\.mp4|\\.m3u8|\\/pl\\/[^\\s\"\'<>\\\\]+)/gi;var tg=0;while((mm=tw.exec(html))&&tg<300){tg++;add(mm[0],false);}}}catch(e){} try{document.querySelectorAll(\'img\').forEach(function(im){var x=im.currentSrc||im.src;if(x&&isMediaUrl(x))add(x,true);});}catch(e){} return out.concat(imgs).slice(0,80);}function buildInfo(el){var info=mediaOf(el);if(!info)return null;info.page={url:location.href,title:document.title||\'\'};info.resources=collectResources();info.time=Date.now(); if((!info.url||info.url.indexOf(\'blob:\')===0)&&info.type===\'video\'){try{var v=el&&el.tagName&&el.tagName.toLowerCase()===\'video\'?el:(el&&el.closest?el.closest(\'video\'):null);if(v&&v.poster)info.poster=v.poster;}catch(e){}}return info;}function sendProbe(el){try{var info=buildInfo(el);if(info&&info.type){B.onTouchProbe(JSON.stringify(info));}else{B.clearTouchProbe();}}catch(e){}}function dataFromBlobOrData(info,done){var u=info&&info.url||\'\';if(!u)return done(); if(u.indexOf(\'data:\')===0){info.dataUrl=u;return done();} if(info&&(info.type===\'video\'||info.type===\'audio\'))return done(); if(u.indexOf(\'blob:\')===0){try{fetch(u).then(function(r){return r.blob()}).then(function(b){if(b&&b.size>6*1024*1024)return done();var fr=new FileReader();fr.onload=function(){info.dataUrl=String(fr.result||\'\');if(b&&b.type)info.mime=b.type;done();};fr.onerror=function(){done()};fr.readAsDataURL(b);}).catch(function(){done()});}catch(e){done();}return;} done();}function blockSelector(el){try{if(!el||el.nodeType!==1)return \'\';var path=[],cur=el,d=0;while(cur&&cur.nodeType===1&&d<10){if(cur===document.body){path.unshift(\'body\');break;}if(cur===document.documentElement)break;var id=cur.getAttribute?cur.getAttribute(\'id\')||\'\':\'\';if(id&&/^[A-Za-z][A-Za-z0-9_-]{0,40}$/.test(id)){try{if(document.querySelectorAll(\'#\'+id).length===1){path.unshift(\'#\'+id);break;}}catch(e){}}var tag=cur.tagName.toLowerCase();var p=cur.parentNode;if(!p)break;var same=[],all=p.children||[];for(var i=0;i<all.length;i++){if(all[i].tagName===cur.tagName)same.push(all[i]);}var idx=same.indexOf(cur)+1;path.unshift(tag+(same.length>1?\':nth-of-type(\'+idx+\')\':\'\'));cur=p;d++;}return path.join(\'>\');}catch(e){return \'\';}}\nfunction blockLabel(el){try{var tag=(el.tagName||\'div\').toLowerCase();var s=tag;var id=el.id||\'\';if(id)s+=\'#\'+id;var cls=el.className;if(cls&&typeof cls===\'string\'){var c=cls.trim().split(/\\s+/).filter(function(x){return x&&x.length<24}).slice(0,3);if(c.length)s+=\'.\'+c.join(\'.\');}var txt=(el.innerText||el.textContent||\'\').replace(/\\s+/g,\' \').trim();if(txt)s+=\' \u00b7 \'+txt.substring(0,26);return s.substring(0,90);}catch(e){return \'\u9875\u9762\u5143\u7d20\';}}\nfunction blockKind(el){try{var tag=(el.tagName||\'\').toLowerCase();var src=((el.currentSrc||el.src||\'\')+\'\').toLowerCase();if(tag===\'img\')return /\\.gif(\\?|$)|data:image\\/gif/i.test(src)?\'GIF \u52a8\u56fe\':\'\u56fe\u7247\';if(tag===\'video\'||tag===\'source\'||tag===\'picture\')return \'\u89c6\u9891/\u5a92\u4f53\';if(tag===\'svg\'||tag===\'canvas\')return \'\u56fe\u5f62/\u52a8\u56fe\';var cls=((typeof el.className===\'string\'?el.className:\'\')+\' \'+(el.id||\'\')).toLowerCase();if(/ad[-_]|ads|advert|sponsor|banner|promo|popup|modal|recommend/.test(cls))return \'\u5e7f\u544a/\u63a8\u5e7f\';if(el.closest&&el.closest(\'a\'))return \'\u94fe\u63a5\';if((el.children&&el.children.length===0)&&(el.textContent||\'\').trim())return \'\u6587\u5b57\';if(el.querySelector&&el.querySelector(\'img\'))return \'\u56fe\u7247\u533a\u5757\';if(el.querySelector&&el.querySelector(\'video\'))return \'\u89c6\u9891\u533a\u5757\';return \'\u5143\u7d20/\u6837\u5f0f\';}catch(e){return \'\u5143\u7d20\';}}\nfunction clearBlockHighlight(){try{if(BL_HL_T){clearTimeout(BL_HL_T);BL_HL_T=null;}if(BL_HL&&BL_HL.style){if(BL_PREV){if(BL_PREV.outline)BL_HL.style.setProperty(\'outline\',BL_PREV.outline);else BL_HL.style.removeProperty(\'outline\');if(BL_PREV.offset)BL_HL.style.setProperty(\'outline-offset\',BL_PREV.offset);else BL_HL.style.removeProperty(\'outline-offset\');if(BL_PREV.filter)BL_HL.style.setProperty(\'filter\',BL_PREV.filter);else BL_HL.style.removeProperty(\'filter\');}else{BL_HL.style.removeProperty(\'outline\');BL_HL.style.removeProperty(\'outline-offset\');BL_HL.style.removeProperty(\'filter\');}}BL_HL=null;BL_PREV=null;}catch(e){}}\nwindow.__slClearBlockHighlight=clearBlockHighlight;\nfunction fireLongPress(el){try{if(!el)return;if(window._blockSelectActive||window._silongPreOn)return;if(el.nodeType===3)el=el.parentNode;if(LAST_LP_EL===el&&Date.now()-LAST_LP_AT<900)return;LAST_LP_EL=el;LAST_LP_AT=Date.now();if(el.__slOvBtn||(el.closest&&el.closest(\'#__slMediaOverlayLayer\'))||(el.closest&&el.closest(\'#__slReaderHost\')))return;if(el.nodeType===3)el=el.parentNode;if(!el||el.nodeType!==1)return;if(el===document.body||el===document.documentElement){try{if(B.onBlockBlank)B.onBlockBlank();}catch(e){}return;}el.scrollIntoView;clearBlockHighlight();BL_HL=el;try{BL_PREV={outline:el.style.getPropertyValue(\'outline\'),offset:el.style.getPropertyValue(\'outline-offset\'),filter:el.style.getPropertyValue(\'filter\')};el.style.setProperty(\'outline\',\'2px solid rgba(139,92,246,0.96)\',\'important\');el.style.setProperty(\'outline-offset\',\'-1px\',\'important\');el.style.setProperty(\'filter\',\'brightness(0.86)\',\'important\');}catch(e){}BL_HL_T=setTimeout(clearBlockHighlight,6000);var sel=blockSelector(el);if(!sel)return;var label=blockLabel(el);var kind=blockKind(el);try{if(B.onLongPressBlock)B.onLongPressBlock(sel,label,kind);}catch(e){}try{navigator.vibrate&&navigator.vibrate(18);}catch(e){}}catch(e){}}\nfunction __slCheckEmptyBackground(){try{var old=document.getElementById(\'silong-empty-bg\');var any=false;var all=document.querySelectorAll(\'body *\');var vw=window.innerWidth||360,vh=window.innerHeight||640;for(var i=0;i<all.length;i++){var el=all[i];if(!el||el.__slOvBtn||el.id===\'silong-empty-bg\'||el.id===\'__slMediaOverlayLayer\'||el.id===\'__slReaderHost\')continue;if(el.closest&&(el.closest(\'#__slMediaOverlayLayer\')||el.closest(\'#__slReaderHost\')))continue;var tag=(el.tagName||\'\').toLowerCase();if(tag===\'script\'||tag===\'style\'||tag===\'noscript\'||tag===\'meta\'||tag===\'link\'||tag===\'template\'||tag===\'br\')continue;try{if(el.getAttribute(\'data-silong-blocked\')===\'1\')continue;}catch(e){}var cs=null;try{cs=getComputedStyle(el);}catch(e){}if(cs&&(cs.display===\'none\'||cs.visibility===\'hidden\'||parseFloat(cs.opacity||\'1\')===0))continue;var r=null;try{r=el.getBoundingClientRect();}catch(e){}if(!r||r.width<2||r.height<2)continue;if(r.right<=0||r.bottom<=0||r.left>=vw||r.top>=vh)continue;if(tag===\'img\'||tag===\'video\'||tag===\'canvas\'||tag===\'svg\'||tag===\'iframe\'||tag===\'picture\'||tag===\'object\'||tag===\'embed\'){any=true;break;}if(tag===\'input\'||tag===\'textarea\'||tag===\'select\'||tag===\'button\'||tag===\'a\'){any=true;break;}if(el.children.length===0&&(el.textContent||\'\').replace(/[\\s\\u200b\\u200c\\u200d]+/g,\'\').length>0){any=true;break;}if(cs&&cs.backgroundImage&&cs.backgroundImage!==\'none\'&&cs.backgroundImage.indexOf(\'url(\')>=0&&r.width>=40&&r.height>=40){any=true;break;}}if(!any){if(!old){var st=document.createElement(\'style\');st.id=\'silong-empty-bg\';st.textContent=\'html,body{background:#07040e!important;background-image:none!important;color:#07040e!important;}body *:not(#__slMediaOverlayLayer):not(#silong-empty-bg){background:transparent!important;background-image:none!important;box-shadow:none!important;border-color:transparent!important;color:transparent!important;}body::before,body::after,html::before,html::after{display:none!important;}\';try{(document.head||document.documentElement).appendChild(st);}catch(e){}}}else if(old){try{old.remove();}catch(e){}}}catch(e){}}\nwindow.__slCheckEmptyBackground=__slCheckEmptyBackground;\ndocument.addEventListener(\'click\',function(e){try{if(e.target&&e.target.closest&&e.target.closest(\'#__slReaderHost\'))return;if(Date.now()<SUPPRESS_UNTIL){e.preventDefault();e.stopPropagation();e.stopImmediatePropagation();}}catch(x){}},true);\nwindow.__slMediaFetch=function(url,name,mime){ try{fetch(url).then(function(r){return r.blob()}).then(function(b){var fr=new FileReader();fr.onload=function(){var mime2=b.type||mime||\'\';var t=\'file\';if(mime2.indexOf(\'image/\')===0)t=\'image\';else if(mime2.indexOf(\'video/\')===0)t=\'video\';else if(mime2.indexOf(\'audio/\')===0)t=\'audio\';else t=mediaTypeByUrl(name||url);B.onBlobDownload(JSON.stringify({url:\'\',dataUrl:String(fr.result||\'\'),type:t,mime:mime2,name:name||\'\',page:{url:location.href,title:document.title||\'\'}}));};fr.readAsDataURL(b);}).catch(function(e){try{B.onBlobDownload(JSON.stringify({url:url,type:mediaTypeByUrl(url),mime:mime||\'\',name:name||\'\'}));}catch(e2){}});}catch(e){}};function cancel(){if(timer){clearTimeout(timer);timer=null;}}document.addEventListener(\'touchstart\',function(e){try{if(window._blockSelectActive||window._silongPreOn)return;if(e.target&&e.target.closest&&e.target.closest(\'#__slReaderHost\'))return;if(!e.touches||e.touches.length!==1)return;if(e.target&&(e.target.__slOvBtn||(e.target.closest&&e.target.closest(\'#__slMediaOverlayLayer\'))))return;cancel();var t=e.touches[0];sx=t.clientX;sy=t.clientY;lastEl=e.target;longFired=false;if(OV)sendProbe(lastEl);timer=setTimeout(function(){timer=null;try{if(!lastEl)return;longFired=true;SUPPRESS_UNTIL=Date.now()+800;fireLongPress(lastEl);}catch(err){}},LONG);}catch(err){}},true);document.addEventListener(\'touchmove\',function(e){try{if(!e.touches||!e.touches.length)return;var t=e.touches[0];if(Math.abs(t.clientX-sx)>14||Math.abs(t.clientY-sy)>14){cancel();try{B.clearTouchProbe();}catch(e2){}}}catch(err){}},true);document.addEventListener(\'touchend\',function(e){try{cancel();if(longFired){try{e.preventDefault();}catch(e2){}longFired=false;lastEl=null;}}catch(err){}},false);document.addEventListener(\'touchcancel\',function(e){try{cancel();lastEl=null;}catch(err){}},true);document.addEventListener(\'contextmenu\',function(e){try{if(window._blockSelectActive||window._silongPreOn)return;var t=e.target;if(!t)return;if(t.closest&&t.closest(\'#__slReaderHost\'))return;var tn=(t.tagName||\'\').toUpperCase();if(tn===\'INPUT\'||tn===\'TEXTAREA\'||tn===\'SELECT\'||t.isContentEditable)return;try{e.preventDefault();}catch(e2){}fireLongPress(t);}catch(err){}},true);window.__slScanMedia=function(){return JSON.stringify(collectResources());};function ovEnsureLayer(){try{if(OV_LAYER&&OV_LAYER.isConnected)return OV_LAYER;OV_LAYER=document.createElement(\'div\');OV_LAYER.id=\'__slMediaOverlayLayer\';OV_LAYER.style.cssText=\'position:absolute!important;left:0!important;top:0!important;width:100%!important;height:0!important;pointer-events:none!important;z-index:2147483646!important;overflow:visible!important;margin:0!important;padding:0!important;border:0!important;background:transparent!important;display:block!important;opacity:1!important;visibility:visible!important;transform:none!important;\';var host=document.documentElement||document.body;if(host)host.appendChild(OV_LAYER);return OV_LAYER;}catch(e){return null}}function ovRemoveAll(){try{if(window.__slReaderRemove)window.__slReaderRemove();if(OV_TIMER){clearInterval(OV_TIMER);OV_TIMER=null}if(OV_SCAN_TIMER){clearInterval(OV_SCAN_TIMER);OV_SCAN_TIMER=null}if(OV_SCAN_DEBOUNCE){clearTimeout(OV_SCAN_DEBOUNCE);OV_SCAN_DEBOUNCE=null}if(OV_MUT){try{OV_MUT.disconnect()}catch(e){}OV_MUT=null}for(var i=0;i<OV_ITEMS.length;i++){try{OV_ITEMS[i].btn.remove()}catch(e){}}OV_ITEMS=[];OV_MAP=null;if(OV_LAYER){try{OV_LAYER.remove()}catch(e){}OV_LAYER=null}}catch(e){}}\nfunction ovRemoveAttachButtons(){try{if(OV_TIMER){clearInterval(OV_TIMER);OV_TIMER=null}if(OV_SCAN_TIMER){clearInterval(OV_SCAN_TIMER);OV_SCAN_TIMER=null}if(OV_SCAN_DEBOUNCE){clearTimeout(OV_SCAN_DEBOUNCE);OV_SCAN_DEBOUNCE=null}if(OV_MUT){try{OV_MUT.disconnect()}catch(e){}OV_MUT=null}for(var i=0;i<OV_ITEMS.length;i++){try{OV_ITEMS[i].btn.remove()}catch(e){}}OV_ITEMS=[];OV_MAP=null;if(OV_LAYER){try{OV_LAYER.remove()}catch(e){}OV_LAYER=null}}catch(e){}}\nfunction ovDlMiniSvg(){return \'<svg viewBox=\"0 0 24 24\" width=\"11\" height=\"11\" fill=\"none\" stroke=\"#fff\" stroke-width=\"2.8\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M12 3v11\"/><path d=\"M7.4 10.4L12 15l4.6-4.6\"/><path d=\"M4.8 20h14.4\"/></svg>\';}\nfunction ovKindSvg(kind){\n  try{\n    if(kind===\'video\')return \'<svg viewBox=\"0 0 24 24\" width=\"20\" height=\"20\" fill=\"none\" stroke=\"#fff\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><rect x=\"3\" y=\"5\" width=\"12.5\" height=\"14\" rx=\"3\"/><path d=\"M15.5 10.2l5-3v9.6l-5-3z\" fill=\"#fff\" stroke=\"none\"/></svg>\';\n    if(kind===\'audio\')return \'<svg viewBox=\"0 0 24 24\" width=\"20\" height=\"20\" fill=\"none\" stroke=\"#fff\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M9.5 18V6.2l9-1.8v11.4\"/><circle cx=\"6.8\" cy=\"18\" r=\"2.7\" fill=\"#fff\" stroke=\"none\"/><circle cx=\"15.8\" cy=\"15.8\" r=\"2.7\" fill=\"#fff\" stroke=\"none\"/></svg>\';\n    if(kind===\'magnet\')return \'<svg viewBox=\"0 0 24 24\" width=\"20\" height=\"20\" fill=\"none\" stroke=\"#fff\" stroke-width=\"2.2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M6 4v8a6 6 0 0012 0V4h-4v8a2 2 0 01-4 0V4z\"/><path d=\"M6 8h4M14 8h4\"/></svg>\';\n    return \'<svg viewBox=\"0 0 24 24\" width=\"20\" height=\"20\" fill=\"none\" stroke=\"#fff\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><rect x=\"3\" y=\"4\" width=\"18\" height=\"16\" rx=\"3\"/><circle cx=\"8.6\" cy=\"9.4\" r=\"1.7\" fill=\"#fff\" stroke=\"none\"/><path d=\"M4.8 17.2l4.9-4.8 3.8 3.7 2.5-2.4 3.4 3.3\"/></svg>\';\n  }catch(e){return \'<svg viewBox=\"0 0 24 24\" width=\"20\" height=\"20\" fill=\"none\" stroke=\"#fff\" stroke-width=\"2.2\"><path d=\"M12 4v11\"/><path d=\"M7.5 10.5L12 15l4.5-4.5\"/></svg>\';}\n}\nfunction ovMakeBtn(kind){var b=document.createElement(\'button\');b.type=\'button\';b.__slOvBtn=true;b.setAttribute(\'aria-label\',\'\u4fdd\u5b58\u5230\u624b\u673a\');b.title=\'\u4fdd\u5b58\u5230\u624b\u673a\';b.innerHTML=\'<span style=\"position:absolute;inset:0;display:flex;align-items:center;justify-content:center;pointer-events:none;opacity:0.94;\">\'+ovKindSvg(kind)+\'</span><span style=\"position:absolute;top:-3px;right:-3px;width:17px;height:17px;border-radius:50%;background:rgba(76,29,149,0.86);border:1px solid rgba(237,233,254,0.72);display:flex;align-items:center;justify-content:center;pointer-events:none;box-sizing:border-box;\">\'+ovDlMiniSvg()+\'</span>\';b.style.cssText=\'position:absolute!important;display:none!important;width:38px!important;height:38px!important;min-width:38px!important;min-height:38px!important;padding:0!important;margin:0!important;border-radius:50%!important;border:1px solid rgba(221,214,254,0.58)!important;background:rgba(124,77,255,0.52)!important;color:#ffffff!important;box-shadow:0 2px 7px rgba(7,4,14,0.28)!important;pointer-events:auto!important;cursor:pointer!important;z-index:2147483647!important;box-sizing:border-box!important;overflow:visible!important;-webkit-tap-highlight-color:transparent!important;user-select:none!important;-webkit-user-select:none!important;touch-action:manipulation!important;opacity:1!important;visibility:visible!important;transform:none!important;\';return b;}\nfunction ovBindBtn(btn,el){try{btn.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();e.stopImmediatePropagation();}catch(x){}if(!OV)return;var info=buildInfo(el);if(!info||!info.type)return;try{navigator.vibrate&&navigator.vibrate(12);}catch(x){}ovRequestDownload(info,el);});var stop=function(e){try{e.stopPropagation();}catch(x){}};[\'pointerdown\',\'mousedown\',\'touchstart\',\'touchmove\',\'touchend\',\'contextmenu\'].forEach(function(n){btn.addEventListener(n,stop,{passive:n===\'touchstart\'||n===\'touchmove\'||n===\'touchend\'});});}catch(e){}}function ovRate(el){try{var info=mediaOf(el);if(!info||!info.type)return null;if(info.type!==\'image\'&&info.type!==\'video\'&&info.type!==\'audio\'&&info.type!==\'magnet\')return null;if(info.type===\'image\'&&el&&el.tagName&&el.tagName.toLowerCase()===\'img\'&&findNearVideo(el))return null;return info.type;}catch(e){return null}}function ovVisible(r,vh,vw){try{if(!r||r.width<36||r.height<36)return false;return !(r.bottom<=4||r.top>=vh-4||r.right<=4||r.left>=vw-4);}catch(e){return false}}function ovUpdatePositions(){try{if(!OV)return;var sx=window.pageXOffset||document.documentElement.scrollLeft||document.body.scrollLeft||0;var sy=window.pageYOffset||document.documentElement.scrollTop||document.body.scrollTop||0;var vw=window.innerWidth||document.documentElement.clientWidth||360;var vh=window.innerHeight||document.documentElement.clientHeight||640;for(var i=OV_ITEMS.length-1;i>=0;i--){var o=OV_ITEMS[i];if(!o.el||!o.el.isConnected){try{o.btn.remove()}catch(e){}OV_ITEMS.splice(i,1);continue;}var r=o.el.getBoundingClientRect();if(!r||r.width<1||r.height<1){o.btn.style.setProperty(\'display\',\'none\',\'important\');continue;}var size=38;var docLeft=r.right+sx;var docTop=r.top+sy;var left=Math.max(r.left+sx+4,docLeft-size-8);var top=Math.max(r.top+sy+4,docTop+8);if(top>r.bottom+sy-size-6)top=Math.max(r.top+sy+4,r.bottom+sy-size-6);if(o.lx!==undefined&&Math.abs(o.lx-left)<0.5&&Math.abs(o.ly-top)<0.5&&o.lw===Math.round(r.width)&&o.lh===Math.round(r.height)){continue;}o.lx=left;o.ly=top;o.lw=Math.round(r.width);o.lh=Math.round(r.height);o.btn.style.setProperty(\'left\',Math.round(left)+\'px\',\'important\');o.btn.style.setProperty(\'top\',Math.round(top)+\'px\',\'important\');o.btn.style.setProperty(\'display\',\'flex\',\'important\');o.btn.style.setProperty(\'align-items\',\'center\',\'important\');o.btn.style.setProperty(\'justify-content\',\'center\',\'important\');} }catch(e){}}\nfunction ovAddCandidate(el,kind){try{if(!el||!el.isConnected||el.__slOvBtn)return;if(OV_MAP&&OV_MAP.get(el))return;var layer=ovEnsureLayer();if(!layer)return;var btn=ovMakeBtn(kind);layer.appendChild(btn);ovBindBtn(btn,el);if(OV_MAP)OV_MAP.set(el,btn);OV_ITEMS.push({el:el,btn:btn,kind:kind});}catch(e){}}\nfunction ovScan(){try{if(!OV)return;if(window.__slReaderScan)window.__slReaderScan();if(!OV_ATTACH)return;if(Date.now()-(OV_SCROLLING||0)<520)return;if(!document.body&&!document.documentElement)return;var layer=ovEnsureLayer();if(!layer)return;if(!OV_MAP){try{OV_MAP=new WeakMap()}catch(e){OV_MAP=null}}OV_TICK++;var list=document.querySelectorAll(\'img,video\');var n=Math.min(list.length,400);for(var i=0;i<n;i++){var el=list[i];if(!el||!el.isConnected)continue;if(el.id===\'__slMediaOverlayLayer\'||el.__slOvBtn)continue;var r=el.getBoundingClientRect();if(r.width<36||r.height<36)continue;var kind=ovRate(el);if(!kind)continue;if(OV_MAP&&OV_MAP.get(el))continue;ovAddCandidate(el,kind);}try{var auds=document.querySelectorAll(\'audio\');var an2=Math.min(auds.length,80);for(var ai2=0;ai2<an2;ai2++){var ael=auds[ai2];if(!ael||!ael.isConnected)continue;var ar=ael.getBoundingClientRect();if(ar.width<36||ar.height<28)continue;var ak=ovRate(ael);if(!ak)continue;if(OV_MAP&&OV_MAP.get(ael))continue;ovAddCandidate(ael,ak);}}catch(e){}\ntry{var alinks=document.querySelectorAll(\'a[href]\');var alim=Math.min(alinks.length,360);for(var ali=0;ali<alim;ali++){var al=alinks[ali];if(!al||!al.isConnected)continue;var lr=al.getBoundingClientRect();if(lr.width<24||lr.height<18)continue;if(lr.bottom<=0||lr.top>=(window.innerHeight||640)||lr.right<=0||lr.left>=(window.innerWidth||360))continue;var rawHref=al.href||al.getAttribute(\'href\')||\'\';var lowHref=String(rawHref).toLowerCase();var lk=\'\';if(lowHref.indexOf(\'magnet:\')===0||/\\.torrent(\\?|#|$)/.test(lowHref))lk=\'magnet\';else if(/\\.(mp3|m4a|aac|ogg|oga|wav|flac|opus|amr)(\\?|#|$)/.test(lowHref))lk=\'audio\';else if(/\\.(jpg|jpeg|png|gif|webp|bmp|avif)(\\?|#|$)/.test(lowHref))lk=\'image\';else if(/\\.(mp4|m4v|webm|mov|mkv)(\\?|#|$)/.test(lowHref))lk=\'video\';if(!lk)continue;if(OV_MAP&&OV_MAP.get(al))continue;try{if(al.querySelector(\'img,video,audio\')&&lk!==\'magnet\')continue;}catch(e){}ovAddCandidate(al,lk);}}catch(e){}\nif(OV_TICK%3===1){try{var bg=document.querySelectorAll(\'div,span,a,section,article,li\');var lim=Math.min(bg.length,420);for(var j=0;j<lim;j++){var e=bg[j];if(!e||!e.isConnected||e.__slOvBtn||e.id===\'__slMediaOverlayLayer\')continue;if(OV_MAP&&OV_MAP.get(e))continue;if(e.querySelector&&e.querySelector(\'img,video\'))continue;var rr=e.getBoundingClientRect();if(rr.width<40||rr.height<40)continue;if(rr.bottom<=0||rr.top>=(window.innerHeight||640)||rr.right<=0||rr.left>=(window.innerWidth||360))continue;var cs=null;try{cs=getComputedStyle(e);}catch(x){}if(!cs||!cs.backgroundImage||cs.backgroundImage===\'none\'||cs.backgroundImage.indexOf(\'url(\')<0)continue;var kind2=ovRate(e);if(!kind2)continue;ovAddCandidate(e,kind2);}}catch(e){}}ovUpdatePositions();}catch(e){}}\nfunction ovScheduleScan(){try{if(!OV)return;if(OV_SCAN_DEBOUNCE)return;OV_SCAN_DEBOUNCE=setTimeout(function(){OV_SCAN_DEBOUNCE=null;ovScan();},420);}catch(e){}}function ovArm(){try{if(OV_TIMER){clearInterval(OV_TIMER);OV_TIMER=null}if(OV_SCAN_TIMER){clearInterval(OV_SCAN_TIMER)}OV_SCAN_TIMER=setInterval(function(){if(OV)ovScan();},1100);if(!OV_LISTEN){OV_LISTEN=true;window.addEventListener(\'scroll\',function(){OV_SCROLLING=Date.now();},true);window.addEventListener(\'resize\',function(){if(OV)ovScan();},true);window.addEventListener(\'orientationchange\',function(){if(OV)ovScan();},true);window.addEventListener(\'load\',function(){if(OV)ovScan();},true);}if(!OV_MUT){try{OV_MUT=new MutationObserver(function(){ovScheduleScan();});OV_MUT.observe(document.documentElement||document.body,{childList:true,subtree:true,attributes:true,attributeFilter:[\'src\',\'poster\',\'style\',\'class\']});}catch(e){}}}catch(e){}}\n/* ===== \u5df3\u6cf7\u5a92\u4f53\u55c5\u63a2\uff1a\u89c6\u9891\u4e0b\u8f7d\u63d0\u9192 + \u5168\u5c4f\u8bfb\u53d6\u6a21\u5f0f\uff08\u53f3\u4e0b\u89d2\u805a\u5408\u6d6e\u6807\uff09 ===== */\nvar OV_RD={host:null,sh:null,panel:null,modal:null,toast:null,toastTimer:null,open:false,items:[],count:0,sortMode:(function(){try{return localStorage.getItem(\'__slCapSort\')||\'new\';}catch(e){return \'new\';}})(),seenSeq:0,seenMap:{}};\nvar OV_RD_CSS=\':host{all:initial;}.ovr-fab{position:fixed!important;right:14px!important;bottom:20px!important;width:52px!important;height:52px!important;min-width:52px!important;min-height:52px!important;border-radius:50%!important;border:1.5px solid rgba(221,214,254,0.62)!important;background:rgba(124,77,255,0.56)!important;color:#fff!important;box-shadow:0 4px 14px rgba(7,4,14,0.32)!important;display:flex!important;align-items:center!important;justify-content:center!important;font:800 26px/1 Arial,Helvetica,sans-serif!important;padding:0!important;margin:0!important;pointer-events:auto!important;cursor:pointer!important;z-index:2147483647!important;-webkit-tap-highlight-color:transparent!important;touch-action:manipulation!important;}.ovr-badge{position:absolute!important;top:-4px!important;right:-4px!important;min-width:21px!important;height:21px!important;padding:0 5px!important;border-radius:11px!important;background:#2f1b6b!important;border:1.5px solid #ede9fe!important;color:#fff!important;font:700 11px/18px Arial,Helvetica,sans-serif!important;text-align:center!important;box-sizing:border-box!important;display:none;}.ovr-panel{position:fixed!important;inset:0!important;top:0!important;left:0!important;width:100vw!important;height:100vh!important;background:#07040e!important;color:#f5f3ff!important;display:flex!important;flex-direction:column!important;pointer-events:auto!important;z-index:2147483645!important;font-family:system-ui,-apple-system,\"PingFang SC\",\"Microsoft YaHei\",Arial,sans-serif!important;box-sizing:border-box!important;}.ovr-head{padding:14px 14px 8px!important;background:#120c22!important;border-bottom:1px solid rgba(167,139,250,0.2)!important;flex-shrink:0!important;}.ovr-hrow{display:flex!important;align-items:center!important;gap:8px!important;}.ovr-back{background:rgba(124,77,255,0.18)!important;border:1px solid rgba(167,139,250,0.35)!important;color:#c4b5fd!important;border-radius:10px!important;padding:7px 11px!important;font-size:13px!important;font-weight:700!important;cursor:pointer!important;}.ovr-title{flex:1!important;font-size:17px!important;font-weight:800!important;color:#f5f3ff!important;}.ovr-count{font-size:12px!important;color:#c4b5fd!important;background:rgba(124,77,255,0.18)!important;border:1px solid rgba(167,139,250,0.3)!important;border-radius:10px!important;padding:4px 9px!important;font-weight:700!important;}.ovr-note{font-size:11px!important;line-height:1.55!important;color:#9d91b8!important;margin-top:8px!important;}.ovr-grid{flex:1!important;overflow-y:auto!important;display:grid!important;grid-template-columns:repeat(2,minmax(0,1fr))!important;gap:10px!important;padding:10px 10px 26px!important;align-content:start!important;-webkit-overflow-scrolling:touch!important;}.ovr-card{background:#150f24!important;border:1px solid rgba(167,139,250,0.22)!important;border-radius:13px!important;overflow:hidden!important;display:flex!important;flex-direction:column!important;min-width:0!important;}.ovr-thumb{position:relative!important;width:100%!important;height:128px!important;background:#0c0818!important;display:flex!important;align-items:center!important;justify-content:center!important;overflow:hidden!important;}.ovr-thumb img{width:100%!important;height:100%!important;object-fit:cover!important;display:block!important;}.ovr-vph{color:#a78bfa!important;font-size:14px!important;font-weight:700!important;display:flex!important;flex-direction:column!important;align-items:center!important;gap:6px!important;}.ovr-vph span{font-size:28px!important;}.ovr-tag{position:absolute!important;left:7px!important;top:7px!important;background:rgba(7,4,14,0.72)!important;color:#e9e4ff!important;border:1px solid rgba(221,214,254,0.25)!important;border-radius:7px!important;padding:2px 6px!important;font-size:10px!important;font-weight:700!important;}.ovr-dur{position:absolute!important;right:7px!important;bottom:7px!important;background:rgba(7,4,14,0.72)!important;color:#f5f3ff!important;border-radius:6px!important;padding:2px 5px!important;font-size:10px!important;}.ovr-meta{padding:8px 9px 4px!important;min-width:0!important;}.ovr-dim{font-size:12px!important;font-weight:700!important;color:#ede9fe!important;}.ovr-src{font-size:10px!important;color:#9286ad!important;white-space:nowrap!important;overflow:hidden!important;text-overflow:ellipsis!important;margin-top:3px!important;}.ovr-vtip{font-size:10px!important;color:#c4a7ff!important;margin-top:4px!important;line-height:1.4!important;}.ovr-btn{margin:7px 9px 10px!important;background:rgba(139,92,246,0.86)!important;color:#fff!important;border:1px solid rgba(221,214,254,0.5)!important;border-radius:9px!important;padding:8px 0!important;font-size:12px!important;font-weight:800!important;cursor:pointer!important;text-align:center!important;}.ovr-empty{grid-column:1/-1!important;color:#9d91b8!important;font-size:13px!important;text-align:center!important;padding:60px 20px!important;line-height:1.8!important;}.ovr-modal-back{position:fixed!important;inset:0!important;top:0!important;left:0!important;width:100vw!important;height:100vh!important;z-index:2147483646!important;background:rgba(7,4,14,0.78)!important;display:flex!important;align-items:center!important;justify-content:center!important;padding:22px!important;pointer-events:auto!important;box-sizing:border-box!important;}.ovr-modal{width:100%!important;max-width:360px!important;background:#161026!important;border:1px solid rgba(167,139,250,0.38)!important;border-radius:16px!important;padding:18px 16px 14px!important;box-shadow:0 12px 36px rgba(0,0,0,0.6)!important;box-sizing:border-box!important;}.ovr-mtitle{font-size:16px!important;font-weight:800!important;color:#f5f3ff!important;margin:0 0 10px!important;}.ovr-mbody{font-size:13px!important;line-height:1.72!important;color:#cfc6e4!important;white-space:pre-line!important;margin:0 0 16px!important;}.ovr-mbtns{display:flex!important;gap:9px!important;justify-content:flex-end!important;flex-wrap:wrap!important;}.ovr-mbtn{border-radius:10px!important;padding:9px 12px!important;font-size:12.5px!important;font-weight:700!important;cursor:pointer!important;border:1px solid rgba(167,139,250,0.35)!important;background:rgba(124,77,255,0.14)!important;color:#d8ccff!important;}.ovr-mbtn.pri{background:rgba(124,77,255,0.92)!important;color:#fff!important;border-color:rgba(221,214,254,0.6)!important;}.ovr-toast{position:fixed!important;left:50%!important;bottom:88px!important;transform:translateX(-50%)!important;max-width:86vw!important;background:rgba(30,22,51,0.96)!important;border:1px solid rgba(167,139,250,0.45)!important;color:#f5f3ff!important;border-radius:12px!important;padding:9px 14px!important;font-size:12.5px!important;line-height:1.5!important;z-index:2147483647!important;pointer-events:none!important;box-shadow:0 4px 16px rgba(0,0,0,0.5)!important;text-align:center!important;box-sizing:border-box!important;}.ovr-grid{grid-template-columns:repeat(2,minmax(0,1fr))!important;grid-auto-rows:248px!important;gap:12px!important;padding:12px 12px 28px!important;align-content:start!important;align-items:stretch!important;box-sizing:border-box!important;}.ovr-card{height:248px!important;min-height:248px!important;max-height:248px!important;box-sizing:border-box!important;cursor:pointer!important;display:flex!important;flex-direction:column!important;overflow:hidden!important;}.ovr-thumb{height:132px!important;min-height:132px!important;max-height:132px!important;flex:0 0 132px!important;background:#0c0818!important;border-bottom:1px solid rgba(167,139,250,0.14)!important;}.ovr-thumb img{width:100%!important;height:100%!important;max-width:100%!important;max-height:100%!important;object-fit:contain!important;display:block!important;background:#0c0818!important;}.ovr-meta{padding:8px 10px 2px!important;height:66px!important;min-height:66px!important;max-height:66px!important;flex:0 0 66px!important;overflow:hidden!important;box-sizing:border-box!important;display:flex!important;flex-direction:column!important;}.ovr-dim{white-space:nowrap!important;overflow:hidden!important;text-overflow:ellipsis!important;}.ovr-btn{margin:0 9px 10px!important;flex:0 0 auto!important;padding:8px 0!important;background:rgba(124,77,255,0.9)!important;}.ovr-pv-back{position:fixed!important;inset:0!important;top:0!important;left:0!important;width:100vw!important;height:100vh!important;z-index:2147483647!important;background:rgba(7,4,14,0.9)!important;display:flex!important;align-items:center!important;justify-content:center!important;padding:14px!important;pointer-events:auto!important;box-sizing:border-box!important;}.ovr-pv{width:100%!important;max-width:440px!important;max-height:93vh!important;background:#161026!important;border:1px solid rgba(167,139,250,0.42)!important;border-radius:18px!important;padding:14px!important;display:flex!important;flex-direction:column!important;gap:10px!important;box-shadow:0 14px 40px rgba(0,0,0,0.65)!important;box-sizing:border-box!important;overflow:hidden!important;}.ovr-pv-head{display:flex!important;align-items:center!important;gap:8px!important;flex:0 0 auto!important;}.ovr-pv-title{flex:1!important;font-size:16px!important;font-weight:800!important;color:#f5f3ff!important;}.ovr-pv-close{width:32px!important;height:32px!important;border-radius:10px!important;border:1px solid rgba(167,139,250,0.35)!important;background:rgba(124,77,255,0.16)!important;color:#ddd6fe!important;font-size:18px!important;line-height:1!important;cursor:pointer!important;padding:0!important;}.ovr-pv-stage{width:100%!important;height:min(52vh,360px)!important;min-height:180px!important;background:#07040e!important;border:1px solid rgba(167,139,250,0.22)!important;border-radius:13px!important;display:flex!important;align-items:center!important;justify-content:center!important;overflow:hidden!important;flex:0 0 auto!important;box-sizing:border-box!important;}.ovr-pv-stage img,.ovr-pv-stage video{max-width:100%!important;max-height:100%!important;width:auto!important;height:auto!important;object-fit:contain!important;display:block!important;background:#000!important;}.ovr-pv-stage .ovr-pv-ph{color:#a78bfa!important;font-size:13px!important;line-height:1.7!important;text-align:center!important;padding:18px!important;}.ovr-pv-info{font-size:12px!important;line-height:1.6!important;color:#b9add2!important;overflow-y:auto!important;max-height:74px!important;flex:0 0 auto!important;}.ovr-pv-tip{font-size:11px!important;color:#c4a7ff!important;line-height:1.55!important;flex:0 0 auto!important;}.ovr-pv-btns{display:flex!important;gap:10px!important;flex:0 0 auto!important;}.ovr-pv-btn{flex:1!important;border-radius:12px!important;padding:11px 8px!important;font-size:13px!important;font-weight:800!important;cursor:pointer!important;border:1px solid rgba(167,139,250,0.35)!important;background:rgba(124,77,255,0.16)!important;color:#ddd6fe!important;}.ovr-pv-btn.dl{background:rgba(124,77,255,0.94)!important;color:#fff!important;border-color:rgba(221,214,254,0.65)!important;}\';\nOV_RD_CSS+=\'.ovr-play{position:absolute!important;left:50%!important;top:50%!important;transform:translate(-50%,-50%)!important;width:42px!important;height:42px!important;border-radius:50%!important;background:rgba(7,4,14,0.72)!important;border:1.5px solid rgba(221,214,254,0.9)!important;color:#fff!important;font:700 18px/40px Arial,Helvetica,sans-serif!important;text-align:center!important;pointer-events:none!important;box-shadow:0 3px 12px rgba(0,0,0,0.45)!important;z-index:2!important;}.ovr-play::before{content:\"\\25B6\"!important;margin-left:2px!important;}.ovr-tag.cover{background:rgba(124,77,255,0.9)!important;border-color:rgba(221,214,254,0.75)!important;}.ovr-pv-cover{position:relative!important;width:100%!important;height:100%!important;display:flex!important;align-items:center!important;justify-content:center!important;cursor:pointer!important;}.ovr-pv-cover img{width:100%!important;height:100%!important;max-width:100%!important;max-height:100%!important;object-fit:contain!important;display:block!important;background:#000!important;}.ovr-pv-cover .ovr-play{width:54px!important;height:54px!important;font-size:23px!important;line-height:52px!important;}.ovr-pv-btn.go{background:rgba(124,77,255,0.94)!important;color:#fff!important;border-color:rgba(221,214,254,0.65)!important;}\';\nOV_RD_CSS+=\'.ovr-switch-row{display:flex!important;align-items:center!important;justify-content:space-between!important;gap:10px!important;margin-top:10px!important;padding:9px 10px!important;border-radius:12px!important;background:rgba(124,77,255,0.10)!important;border:1px solid rgba(167,139,250,0.22)!important;}.ovr-switch-text{min-width:0!important;flex:1!important;}.ovr-switch-label{font-size:12.5px!important;font-weight:700!important;color:#ede9fe!important;line-height:1.4!important;}.ovr-switch-hint{font-size:10px!important;color:#9d91b8!important;line-height:1.4!important;margin-top:2px!important;}.ovr-switch{position:relative!important;flex:0 0 auto!important;width:46px!important;height:26px!important;border-radius:13px!important;border:1px solid rgba(167,139,250,0.45)!important;background:rgba(60,42,100,0.9)!important;padding:0!important;margin:0!important;cursor:pointer!important;}.ovr-switch .ovr-knob{position:absolute!important;left:3px!important;top:2px!important;width:20px!important;height:20px!important;border-radius:50%!important;background:#d8ccff!important;transition:left .18s ease,background .18s ease!important;display:block!important;}.ovr-switch.on{background:rgba(124,77,255,0.92)!important;border-color:rgba(221,214,254,0.75)!important;}.ovr-switch.on .ovr-knob{left:21px!important;background:#ffffff!important;}\';\nfunction ovReaderHost(){\n  try{\n    if(OV_RD.host&&OV_RD.host.isConnected)return OV_RD.host;\n    var host=document.createElement(\'div\');host.id=\'__slReaderHost\';host.setAttribute(\'translate\',\'no\');\n    host.style.cssText=\'all:initial!important;position:fixed!important;left:0!important;top:0!important;width:0!important;height:0!important;overflow:visible!important;z-index:2147483647!important;pointer-events:none!important;\';\n    var sh=null;try{sh=host.attachShadow?host.attachShadow({mode:\'open\'}):null;}catch(e){sh=null;}\n    if(sh){var st=document.createElement(\'style\');st.textContent=OV_RD_CSS;sh.appendChild(st);OV_RD.sh=sh;}\n    else{var st2=document.createElement(\'style\');st2.textContent=OV_RD_CSS;host.appendChild(st2);OV_RD.sh=host;}\n    (document.documentElement||document.body).appendChild(host);OV_RD.host=host;\n    var fab=document.createElement(\'button\');fab.type=\'button\';fab.className=\'ovr-fab\';fab.setAttribute(\'aria-label\',\'\u67e5\u770b\u5df2\u8bfb\u53d6\u7684\u5a92\u4f53\');\n    fab.innerHTML=\'<span style=\"pointer-events:none;display:flex;align-items:center;justify-content:center;\"><svg viewBox=\"0 0 24 24\" width=\"25\" height=\"25\" fill=\"none\" stroke=\"#fff\" stroke-width=\"2.3\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M12 3v11\"/><path d=\"M7.4 10.4L12 15l4.6-4.6\"/><path d=\"M4.6 19.5h14.8\"/></svg></span><span class=\"ovr-badge\" style=\"display:none\">0</span>\';\n    fab.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();e.stopImmediatePropagation();}catch(x){}ovReaderOpen();});\n    [\'pointerdown\',\'mousedown\',\'touchstart\',\'touchend\',\'contextmenu\'].forEach(function(n){fab.addEventListener(n,function(e){try{e.stopPropagation();}catch(x){}},true);});\n    fab.style.display=\'none\';\n    OV_RD.sh.appendChild(fab);OV_RD.fab=fab;\n    return host;\n  }catch(e){return null;}\n}\nfunction ovReaderFabBadge(n){\n  try{if(!OV_RD.fab)return;var b=OV_RD.fab.querySelector(\'.ovr-badge\');if(!b)return;var s=n>99?\'99+\':String(n);if(b.textContent!==s)b.textContent=s;b.style.display=n>0?\'block\':\'none\';}catch(e){}\n}\nfunction ovReaderIsDirectVideoUrl(u){\n  try{\n    if(!u) return false;\n    var s=String(u).toLowerCase();\n    if(s.indexOf(\'javascript:\')===0||s.indexOf(\'#\')===0||s.indexOf(\'mailto:\')===0) return false;\n    if(/\\.(mp4|m4v|webm|mkv|mov|m3u8|mpd|flv|ts|3gp)(\\?|#|$)/.test(s)) return true;\n    if(s.indexOf(\'video.twimg.com/\')>=0||s.indexOf(\'videoplayback\')>=0||s.indexOf(\'googlevideo.com/videoplayback\')>=0) return true;\n    if(s.indexOf(\'.m3u8?\')>=0||s.indexOf(\'.mp4?\')>=0) return true;\n    return false;\n  }catch(e){ return false; }\n}\nfunction ovReaderIsVideoLink(u){\n  try{\n    if(!u) return false;\n    var s=String(u).toLowerCase();\n    if(s.indexOf(\'javascript:\')===0||s.indexOf(\'#\')===0||s.indexOf(\'mailto:\')===0) return false;\n    if(ovReaderIsDirectVideoUrl(s)) return true;\n    if(/youtube\\.com\\/(watch|shorts)|youtu\\.be\\/|twitter\\.com\\/[^\\/]+\\/status|(^|\\.)x\\.com\\/[^\\/]+\\/status|tiktok\\.com\\/@[^\\/]+\\/video|douyin\\.com\\/video|iesdouyin\\.com\\/share\\/video|bilibili\\.com\\/video|b23\\.tv\\/|vimeo\\.com\\/|instagram\\.com\\/(reel|p)\\/|dailymotion\\.com\\/video|twitch\\.tv\\/videos|facebook\\.com\\/[^\\/]+\\/videos|weibo\\.com\\/.*\\/[a-z0-9]+\\/show\\//i.test(s)) return true;\n    if(/(\\/|^)(video|videos|watch|play|player|vod|shorts|reel|reels|clips?)\\/[^\\/\\s?#]+/i.test(s)) return true;\n    if(/[?&](vid|video|video_id|vid_id|v|watch)=/i.test(s)) return true;\n    return false;\n  }catch(e){ return false; }\n}\nfunction ovReaderCoverMeta(el){\n  try{\n    var cur=el, anchor=null, box=null, n=0, dataLink=\'\';\n    while(cur && cur.nodeType===1 && n<8){\n      var tg=(cur.tagName||\'\').toLowerCase();\n      if(!anchor && tg===\'a\'){\n        var h=cur.getAttribute(\'href\')||cur.href||\'\';\n        if(h && h!==\'#\') anchor=cur;\n      }\n      var dv=\'\';\n      try{ dv=(cur.getAttribute&&(cur.getAttribute(\'data-video-url\')||cur.getAttribute(\'data-video\')||cur.getAttribute(\'data-mp4\')||cur.getAttribute(\'data-hls\')||cur.getAttribute(\'data-play-url\')||cur.getAttribute(\'data-href\')||\'\'))||\'\'; }catch(e){}\n      if(dv && !dataLink){ dataLink=abs(dv); }\n      if(!box){\n        var cls=((typeof cur.className===\'string\'?cur.className:\'\')+\' \'+(cur.id||\'\')).toLowerCase();\n        if(/video|cover|poster|thumb|play|media|watch|reel|short|player|status|feed/.test(cls)) box=cur;\n      }\n      if(tg===\'body\'||tg===\'html\') break;\n      cur=cur.parentElement; n++;\n    }\n    var link=dataLink||\'\';\n    if(!link && anchor){ var hh=anchor.getAttribute(\'href\')||anchor.href||\'\'; if(hh && hh!==\'#\') link=abs(hh); }\n    if(!link){\n      cur=el; n=0;\n      while(cur && cur.nodeType===1 && n<5 && cur!==document.body){\n        try{ var dv2=(cur.getAttribute&&(cur.getAttribute(\'data-src\')||cur.getAttribute(\'data-video-url\')||cur.getAttribute(\'data-video\')||cur.getAttribute(\'data-href\')||\'\'))||\'\'; if(dv2 && (ovReaderIsDirectVideoUrl(dv2)||ovReaderIsVideoLink(dv2))){ link=abs(dv2); break; } }catch(e){}\n        cur=cur.parentElement; n++;\n      }\n    }\n    var hasPlay=false, hasDur=false;\n    var scope=box||anchor||el;\n    try{\n      var sc=((typeof scope.className===\'string\'?scope.className:\'\')+\' \'+(scope.id||\'\')+\' \'+(scope.getAttribute?String(scope.getAttribute(\'aria-label\')||\'\')+\' \'+String(scope.getAttribute(\'title\')||\'\'):\'\')).toLowerCase();\n      if(/play|video|watch|cover|poster|thumb|reel|short/.test(sc)) hasPlay=true;\n      if(hasPlay===false && scope.querySelectorAll){\n        var cand=scope.querySelectorAll(\'button,span,div,i,svg,a\');\n        var lim=Math.min(cand.length,24);\n        for(var i=0;i<lim;i++){\n          var t=(cand[i].textContent||\'\').trim();\n          if(t.length>0 && t.length<8 && /^[\\u25b6\\u25ba\\u25b7\\u25b8\\u25b9\\uff65\\u25cf]$/.test(t)) hasPlay=true;\n          if(/^\\d{1,2}:\\d{2}(:\\d{2})?$/.test(t)) hasDur=true;\n          var cc=((typeof cand[i].className===\'string\'?cand[i].className:\'\')+\' \'+(cand[i].id||\'\')).toLowerCase();\n          if(/play|video-icon|video-play|cover-play/.test(cc)) hasPlay=true;\n        }\n      }\n    }catch(e){}\n    var elCls=((typeof el.className===\'string\'?el.className:\'\')+\' \'+(el.id||\'\')+\' \'+(el.getAttribute?String(el.getAttribute(\'alt\')||\'\')+\' \'+String(el.getAttribute(\'class\')||\'\'):\'\')).toLowerCase();\n    if(/video|cover|poster|thumb|play/.test(elCls)) hasPlay=true;\n    var boxCls=box?(((typeof box.className===\'string\'?box.className:\'\')+\' \'+(box.id||\'\')).toLowerCase()):\'\';\n    var looksVideo=(link && ovReaderIsVideoLink(link)) || (box && /video|cover|poster|player|watch|reel|short/.test(boxCls)) || hasPlay || hasDur;\n    if(link || looksVideo){\n      if(link && !ovReaderIsDirectVideoUrl(link) && !hasPlay && !hasDur && !(box && /video|cover|poster|player/.test(boxCls)) && !ovReaderIsVideoLink(link)) return null;\n      return {el:anchor||el, link:link, direct:!!(link && ovReaderIsDirectVideoUrl(link)), isCover:true};\n    }\n    return null;\n  }catch(e){ return null; }\n}\nfunction ovReaderCollect(){\n  var out=[],seen={},coverImgs={},coverLinks={};\n  function push(el,info){\n    try{\n      if(!info||(info.type!==\'image\'&&info.type!==\'video\'))return;\n      if(info.type===\'image\'&&!info.url&&!info.dataUrl)return;\n      if(info.type===\'video\'&&!info.isCover&&!info.url)return;\n      if(info.type===\'video\'&&info.isCover&&!info.poster&&!info.link&&!info.url)return;\n      var key;\n      if(info.type===\'video\'&&info.isCover) key=\'cover|\'+(info.link||\'\')+\'|\'+(info.poster||\'\');\n      else if(info.type===\'video\'&&info.isLink) key=\'vlink|\'+(info.link||info.url||\'\');\n      else key=info.type+\'|\'+(info.url||\'\');\n      if(!OV_RD.seenMap)OV_RD.seenMap={};\n      if(!OV_RD.seenMap[key])OV_RD.seenMap[key]=++OV_RD.seenSeq;\n      info._cap=OV_RD.seenMap[key];\n      if(seen[key])return;seen[key]=1;\n      var p=(!info.isCover&&el&&el.querySelector)?el.querySelector(\'video\'):null;\n      if(!p&&!info.isCover&&el&&el.tagName&&el.tagName.toLowerCase()===\'video\')p=el;\n      if(info.type===\'video\'&&!info.isCover&&p&&!info.poster&&p.poster)info.poster=p.poster;\n      var r=null;try{r=el&&el.getBoundingClientRect?el.getBoundingClientRect():null;}catch(e){}\n      if(info.type===\'video\'&&!info.isCover&&!info.width&&r)info.width=Math.round(r.width);\n      if(info.type===\'video\'&&!info.isCover&&!info.height&&r)info.height=Math.round(r.height);\n      info.page={url:location.href,title:document.title||\'\'};\n      out.push({el:el,info:info});\n    }catch(e){}\n  }\n  try{\n    var list=document.querySelectorAll(\'img,video\');var n=Math.min(list.length,400);\n    for(var i=0;i<n;i++){\n      var el=list[i];if(!el||!el.isConnected)continue;var tag=(el.tagName||\'\').toLowerCase();\n      var r=el.getBoundingClientRect();\n      if(tag===\'video\'){\n        var src=el.currentSrc||el.src||\'\';if(!src){try{var ss=el.querySelector(\'source\');if(ss)src=ss.src||ss.getAttribute(\'src\')||\'\';}catch(e){}}\n        if(!src)continue;\n        var vi=videoInfo(el);\n        if(!vi.url)vi.url=abs(src);\n        if(r.width<32||r.height<32)continue;\n        if(!vi.width)vi.width=el.videoWidth||Math.round(r.width);\n        if(!vi.height)vi.height=el.videoHeight||Math.round(r.height);\n        push(el,vi);\n      }else{\n        if(!el.complete||!(el.naturalWidth>0))continue;\n        var iu=el.currentSrc||el.src||\'\';if(!iu)continue;\n        if(r.width<28||r.height<28)continue;\n        if(findNearVideo(el))continue;\n        if((el.naturalWidth<48||el.naturalHeight<48)&&(r.width<44||r.height<44))continue;\n        // \u5148\u5224\u65ad\u662f\u5426\u89c6\u9891\u5c01\u9762\uff1a\u70b9\u51fb\u540e\u8981\u4fdd\u7559\u539f\u7f51\u9875\u7684\u8df3\u8f6c/\u64ad\u653e\u903b\u8f91\uff0c\u4e0d\u5f53\u4f5c\u666e\u901a\u56fe\u7247\n        var cover=ovReaderCoverMeta(el);\n        if(cover){\n          var cEl=cover.el||el;\n          var ctitle=\'\';\n          try{ctitle=(cEl&&cEl.innerText?cEl.innerText:\'\').trim().replace(/\\s+/g,\' \').slice(0,80)||el.alt||el.getAttribute(\'title\')||\'\';}catch(e){}\n          var ci={type:\'video\',isCover:true,isLink:!!cover.link,isDirect:!!cover.direct,url:\'\',poster:abs(iu),link:cover.link||\'\',direct:!!cover.direct,title:ctitle,width:el.naturalWidth||0,height:el.naturalHeight||0};\n          push(cEl,ci);\n          coverImgs[abs(iu)]=1;\n          if(cover.link) coverLinks[cover.link]=1;\n          continue;\n        }\n        var ii=mediaOf(el);if(!ii||ii.type!==\'image\')continue;\n        if(!ii.width)ii.width=el.naturalWidth;if(!ii.height)ii.height=el.naturalHeight;\n        push(el,ii);\n      }\n    }\n  }catch(e){}\n  // \u5355\u72ec\u7684\u7eaf\u89c6\u9891\u94fe\u63a5\uff08<a href=\"...\">\u89c6\u9891\u540d</a> / data-video-url \u6309\u94ae\uff09\n  try{\n    var alist=document.querySelectorAll(\'a[href]\'); var an=Math.min(alist.length,320);\n    for(var ai=0;ai<an;ai++){\n      var a=alist[ai]; if(!a||!a.isConnected)continue;\n      if(a.closest&&(a.closest(\'#__slReaderHost\')||a.closest(\'#__slMediaOverlayLayer\')))continue;\n      var href=a.href||a.getAttribute(\'href\')||\'\'; if(!href)continue;\n      href=abs(href);\n      if(!ovReaderIsVideoLink(href))continue;\n      if(coverLinks[href])continue;\n      var hasImg=a.querySelector&&a.querySelector(\'img\');\n      var hasVid=a.querySelector&&a.querySelector(\'video\');\n      if(hasVid)continue;\n      var atitle=\'\'; try{atitle=(a.innerText||a.textContent||\'\').trim().replace(/\\s+/g,\' \').slice(0,90)||a.getAttribute(\'title\')||a.getAttribute(\'aria-label\')||\'\';}catch(e){}\n      var aposter=\'\';\n      if(hasImg){ try{var aim=a.querySelector(\'img\'); aposter=aim.currentSrc||aim.src||aim.getAttribute(\'data-src\')||\'\'; if(aposter)aposter=abs(aposter);}catch(e){} }\n      var ai2={type:\'video\',isCover:true,isLink:true,isDirect:ovReaderIsDirectVideoUrl(href),url:\'\',poster:aposter,link:href,direct:ovReaderIsDirectVideoUrl(href),title:atitle||href,width:0,height:0};\n      push(a,ai2); coverLinks[href]=1;\n    }\n    var dvs=document.querySelectorAll(\'[data-video-url],[data-mp4],[data-hls],[data-video]\');\n    var dn=Math.min(dvs.length,120);\n    for(var di=0;di<dn;di++){\n      var de=dvs[di]; if(!de||!de.isConnected)continue;\n      if(de.tagName&&de.tagName.toLowerCase()===\'a\')continue;\n      var dl=\'\';\n      try{ dl=de.getAttribute(\'data-video-url\')||de.getAttribute(\'data-mp4\')||de.getAttribute(\'data-hls\')||de.getAttribute(\'data-video\')||\'\'; }catch(e){}\n      if(!dl)continue; dl=abs(dl);\n      if(!ovReaderIsDirectVideoUrl(dl)&&!ovReaderIsVideoLink(dl))continue;\n      if(coverLinks[dl])continue;\n      var dtitle=\'\'; try{dtitle=(de.innerText||de.textContent||\'\').trim().replace(/\\s+/g,\' \').slice(0,80)||de.getAttribute(\'aria-label\')||de.getAttribute(\'title\')||\'\';}catch(e){}\n      var dposter=\'\'; try{var dimg=de.querySelector&&de.querySelector(\'img\'); if(dimg)dposter=abs(dimg.currentSrc||dimg.src||dimg.getAttribute(\'data-src\')||\'\');}catch(e){}\n      push(de,{type:\'video\',isCover:true,isLink:true,isDirect:ovReaderIsDirectVideoUrl(dl),url:\'\',poster:dposter,link:dl,direct:ovReaderIsDirectVideoUrl(dl),title:dtitle||dl,width:0,height:0});\n      coverLinks[dl]=1;\n    }\n  }catch(e){}\n  try{\n    var bg=document.querySelectorAll(\'div,span,a,section,article,li\');var lim=Math.min(bg.length,260);\n    for(var j=0;j<lim;j++){\n      var e=bg[j];if(!e||!e.isConnected)continue;\n      if(e.closest&&e.closest(\'#__slReaderHost\'))continue;\n      if(e.querySelector&&e.querySelector(\'img,video\'))continue;\n      var rr=e.getBoundingClientRect();if(rr.width<52||rr.height<52)continue;\n      var cs=null;try{cs=getComputedStyle(e);}catch(x){}\n      if(!cs||!cs.backgroundImage||cs.backgroundImage===\'none\'||cs.backgroundImage.indexOf(\'url(\')<0)continue;\n      if(findNearVideo(e))continue;\n      var bgI=bgOf(e);if(!bgI)continue;\n      if(coverImgs[abs(bgI)]||coverLinks[abs(bgI)])continue;\n      var bCover=ovReaderCoverMeta(e);\n      if(bCover){\n        var btitle=\'\'; try{btitle=(e.innerText||e.textContent||\'\').trim().replace(/\\s+/g,\' \').slice(0,80)||\'\';}catch(x){}\n        push(bCover.el||e,{type:\'video\',isCover:true,isLink:!!bCover.link,isDirect:!!bCover.direct,url:\'\',poster:abs(bgI),link:bCover.link||\'\',direct:!!bCover.direct,title:btitle,width:0,height:0});\n        if(bCover.link)coverLinks[bCover.link]=1;\n        continue;\n      }\n      var bi=mediaOf(e);if(!bi||bi.type!==\'image\')continue;\n      push(e,bi);\n    }\n  }catch(e){}\n  return out.slice(0,140);\n}\nwindow.__slReaderScan=function(){\n  try{\n    if(!OV_RD.host||!OV_RD.host.isConnected)return;\n    var cnt=ovReaderCollect().length;\n    if(cnt!==OV_RD.count){OV_RD.count=cnt;}\n    ovReaderFabBadge(cnt);\n  }catch(e){}\n};\nwindow.__slReaderArm=function(){\n  try{\n    OV_RD_CSS=OV_RD_CSS;\n    ovReaderHost();if(OV_RD.fab)OV_RD.fab.style.display=\'flex\';window.__slReaderScan();\n    if(OV_ITEMS&&OV_ITEMS.length){for(var i=0;i<OV_ITEMS.length;i++){try{OV_ITEMS[i].btn.remove()}catch(e){}}OV_ITEMS=[];OV_MAP=null;}\n    if(OV_LAYER){try{OV_LAYER.remove()}catch(e){}OV_LAYER=null;}\n  }catch(e){}\n};\nwindow.__slReaderRemove=function(){\n  try{\n    if(OV_RD.toastTimer){clearTimeout(OV_RD.toastTimer);OV_RD.toastTimer=null;}\n    if(OV_RD.host){try{OV_RD.host.remove()}catch(e){}}\n    OV_RD.host=null;OV_RD.sh=null;OV_RD.fab=null;OV_RD.panel=null;OV_RD.modal=null;OV_RD.toast=null;OV_RD.open=false;OV_RD.items=[];OV_RD.count=0;\n  }catch(e){}\n};\nfunction ovReaderToast(msg){\n  try{\n    if(!OV_RD.sh)return;\n    if(OV_RD.toast){try{OV_RD.toast.remove()}catch(e){}OV_RD.toast=null;}\n    if(OV_RD.toastTimer){clearTimeout(OV_RD.toastTimer);OV_RD.toastTimer=null;}\n    var t=document.createElement(\'div\');t.className=\'ovr-toast\';t.textContent=String(msg||\'\');OV_RD.sh.appendChild(t);OV_RD.toast=t;\n    OV_RD.toastTimer=setTimeout(function(){try{if(t.isConnected)t.remove();}catch(e){}if(OV_RD.toast===t)OV_RD.toast=null;},2800);\n  }catch(e){}\n}\nfunction ovReaderCloseModal(){\n  try{if(OV_RD.modal){try{OV_RD.modal.remove()}catch(e){}OV_RD.modal=null;}}catch(e){}\n}\nfunction ovReaderModal(title,body,buttons){\n  try{\n    if(!OV_RD.sh)return;ovReaderCloseModal();\n    var back=document.createElement(\'div\');back.className=\'ovr-modal-back\';\n    var box=document.createElement(\'div\');box.className=\'ovr-modal\';\n    var h=document.createElement(\'div\');h.className=\'ovr-mtitle\';h.textContent=title;box.appendChild(h);\n    var p=document.createElement(\'div\');p.className=\'ovr-mbody\';p.textContent=body;box.appendChild(p);\n    var row=document.createElement(\'div\');row.className=\'ovr-mbtns\';\n    for(var i=0;i<(buttons||[]).length;i++){\n      (function(b){\n        var bt=document.createElement(\'button\');bt.type=\'button\';bt.className=\'ovr-mbtn\'+(b.primary?\' pri\':\'\');bt.textContent=b.label||\'\u597d\u7684\';\n        bt.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderCloseModal();try{if(b.action)b.action();}catch(err){}});\n        row.appendChild(bt);\n      })(buttons[i]);\n    }\n    box.appendChild(row);back.appendChild(box);\n    back.addEventListener(\'click\',function(e){if(e.target===back)ovReaderCloseModal();});\n    OV_RD.sh.appendChild(back);OV_RD.modal=back;\n  }catch(e){}\n}\nfunction ovFindVideoEl(info,el){\n  try{\n    if(el&&el.tagName&&el.tagName.toLowerCase()===\'video\')return el;\n    if(el&&el.closest){var inner=el.closest(\'video\');if(inner)return inner;}\n    if(el&&el.querySelector){var q=el.querySelector(\'video\');if(q)return q;}\n    var url=info&&info.url||\'\';\n    var vids=document.querySelectorAll(\'video\');\n    for(var i=0;i<vids.length;i++){\n      var v=vids[i];var s=v.currentSrc||v.src||\'\';\n      if(s&&(s===url||abs(s)===abs(url)))return v;\n      if(v.paused===false&&v.ended===false&&v.readyState>=2)return v;\n    }\n    if(el&&findNearVideo(el))return findNearVideo(el);\n  }catch(e){}\n  return null;\n}\nfunction ovVideoPlaying(info,el){\n  try{\n    var v=ovFindVideoEl(info,el);\n    if(v&&v.paused===false&&!v.ended&&v.readyState>=2)return true;\n    var vids=document.querySelectorAll(\'video\');\n    for(var i=0;i<vids.length;i++){var x=vids[i];if(x.paused===false&&!x.ended&&x.readyState>=2)return true;}\n  }catch(e){}\n  return false;\n}\nfunction ovStartDownload(info,el){\n  try{\n    if(!info||!info.type)return;\n    info.page=info.page||{url:location.href,title:document.title||\'\'};\n    dataFromBlobOrData(info,function(){try{B.onMediaQuickDownload(JSON.stringify(info));}catch(x){}});\n  }catch(e){}\n}\nfunction ovConfirmThenDownload(info,el,title,body,toastMsg){\n  ovReaderModal(title,body,[\n    {label:\'\u53d6\u6d88\',action:function(){ovReaderToast(\'\u5df2\u53d6\u6d88\u4e0b\u8f7d\');}},\n    {label:\'\u786e\u8ba4\u4e0b\u8f7d\',primary:true,action:function(){if(toastMsg)ovReaderToast(toastMsg);ovStartDownload(info,el);}}\n  ]);\n}\nfunction ovStartMagnetParse(u){\n  try{\n    var s=String(u||\'\');\n    if(!s)return;\n    ovReaderToast(\'\u6b63\u5728\u89e3\u6790 BT \u79cd\u5b50\u94fe\u63a5\uff0c\u89e3\u6790\u7ed3\u679c\u5373\u5c06\u5728\u5f39\u7a97\u4e2d\u663e\u793a\u2026\');\n    try{\n      if(window.SilongMediaProbe&&SilongMediaProbe.onMagnetLink){SilongMediaProbe.onMagnetLink(s);return;}\n      if(B&&B.onMagnetLink){B.onMagnetLink(s);return;}\n    }catch(x){}\n    try{B.onMediaQuickDownload(JSON.stringify({type:\'magnet\',url:s,name:\'\',page:{url:location.href,title:document.title||\'\'}}));}catch(x){}\n  }catch(e){}\n}\nfunction ovIsTorrentUrl(u){try{return /\\.torrent(\\?|#|$)/i.test(String(u||\'\'));}catch(e){return false;}}\nfunction ovRequestDownload(info,el){\n  try{\n    if(!info||!info.type)return;\n    try{navigator.vibrate&&navigator.vibrate(12);}catch(x){}\n    if(info.type===\'magnet\'){\n      var mu=String(info.url||\'\');\n      if(/^https?:/i.test(mu)&&ovIsTorrentUrl(mu)){\n        ovConfirmThenDownload(info,el,\'\u786e\u8ba4\u4e0b\u8f7d\u8fd9\u4e2a BT \u79cd\u5b50\u6587\u4ef6\uff1f\',\n          \'\u8bc6\u522b\u5230 BT \u79cd\u5b50\uff08.torrent\uff09\u6587\u4ef6\u94fe\u63a5\uff0c\u786e\u8ba4\u540e\u5c06\u76f4\u63a5\u4fdd\u5b58\u5230\u624b\u673a\uff0c\u53ef\u5728\u4e0b\u8f7d\u7ba1\u7406\u5668\u67e5\u770b\uff0c\u4e5f\u53ef\u4ee5\u5206\u4eab\u7ed9\u5176\u4ed6\u4e0b\u8f7d\u5de5\u5177\u7ee7\u7eed\u89e3\u6790\u3002\',\n          \'\u5f00\u59cb\u4e0b\u8f7d BT \u79cd\u5b50\u6587\u4ef6\uff0c\u4fdd\u5b58\u540e\u53ef\u5728\u300c\u4e0b\u8f7d\u7ba1\u7406\u300d\u4e2d\u67e5\u770b\u2026\');\n        return;\n      }\n      ovStartMagnetParse(mu);\n      return;\n    }\n    if(info.type===\'video\'){\n      if(ovVideoPlaying(info,el)){\n        ovConfirmThenDownload(info,el,\'\u786e\u8ba4\u4e0b\u8f7d\u8fd9\u4e2a\u89c6\u9891\uff1f\',\n          \'\u68c0\u6d4b\u5230\u89c6\u9891\u6b63\u5728\u64ad\u653e\u3002\\n\u4e3a\u4fdd\u8bc1\u6e05\u6670\u5ea6\u548c\u58f0\u97f3\u5b8c\u6574\uff0c\u5efa\u8bae\u5148\u5207\u5230\u6700\u9ad8\u6e05\u6670\u5ea6\u591a\u64ad\u653e\u51e0\u79d2\uff1b\u4e5f\u53ef\u4ee5\u73b0\u5728\u786e\u8ba4\u4fdd\u5b58\u5f53\u524d\u64ad\u653e\u6e05\u6670\u5ea6\u7684\u89c6\u9891\u3002\',\n          \'\u6b63\u5728\u8bfb\u53d6\u89c6\u9891\uff0c\u8bf7\u5728\u901a\u77e5\u680f\u6216\u4e0b\u8f7d\u7ba1\u7406\u5668\u67e5\u770b\u4fdd\u5b58\u8fdb\u5ea6\u2026\');\n        return;\n      }\n      var continueDownload=function(){\n        ovConfirmThenDownload(info,el,\'\u518d\u6b21\u786e\u8ba4\uff1a\u73b0\u5728\u4e0b\u8f7d\u8fd9\u4e2a\u89c6\u9891\uff1f\',\n          \'\u89c6\u9891\u8fd8\u6ca1\u6709\u5f00\u59cb\u64ad\u653e\uff0c\u73b0\u5728\u4fdd\u5b58\u53ef\u80fd\u53ea\u62ff\u5230\u4f4e\u6e05\u6670\u5ea6\u5c01\u9762\u9884\u89c8\u3001\u7f3a\u5c11\u58f0\u97f3\uff0c\u6216\u8005\u53ea\u80fd\u4fdd\u5b58\u5df2\u52a0\u8f7d\u7247\u6bb5\u3002\\n\u4ecd\u8981\u4fdd\u5b58\u5f53\u524d\u5df2\u52a0\u8f7d\u7684\u5185\u5bb9\u5417\uff1f\',\n          \'\u6b63\u5728\u8bfb\u53d6\u89c6\u9891\uff0c\u8bf7\u5728\u901a\u77e5\u680f\u6216\u4e0b\u8f7d\u7ba1\u7406\u5668\u67e5\u770b\u4fdd\u5b58\u8fdb\u5ea6\u2026\');\n      };\n      ovReaderModal(\'\u4e0b\u8f7d\u89c6\u9891\u524d\uff0c\u8bf7\u5148\u64ad\u653e\u51e0\u79d2\',\n        \'\u89c6\u9891\u9700\u8981\u5904\u4e8e\u64ad\u653e\u72b6\u6001\u3001\u52a0\u8f7d\u51fa\u771f\u5b9e\u89c6\u9891\u6d41\u540e\u624d\u80fd\u5b8c\u6574\u4fdd\u5b58\u3002\\n\u5c01\u9762\u56fe\u901a\u5e38\u53ea\u662f\u4f4e\u5206\u8fa8\u7387\u7f29\u7565\u56fe\uff0c\u672a\u64ad\u653e\u65f6\u8fd8\u53ef\u80fd\u7f3a\u5c11\u58f0\u97f3\u3001\u753b\u8d28\u6a21\u7cca\uff0c\u6216\u8005\u53ea\u80fd\u62ff\u5230\u9884\u89c8\u7247\u6bb5\u3002\\n\\n\u5efa\u8bae\u5148\u70b9\u5f00\u89c6\u9891\u64ad\u653e\u51e0\u79d2\uff08\u6700\u597d\u5207\u5230\u6700\u9ad8\u6e05\u6670\u5ea6\uff09\uff0c\u770b\u5230\u753b\u9762\u6b63\u5e38\u64ad\u653e\u540e\u518d\u56de\u6765\u4e0b\u8f7d\uff1b\u5982\u679c\u73b0\u5728\u7ee7\u7eed\uff0c\u53ea\u80fd\u4fdd\u5b58\u5f53\u524d\u5df2\u52a0\u8f7d\u5230\u7684\u90e8\u5206\u3002\',\n        [\n          {label:\'\u7ee7\u7eed\u4e0b\u8f7d\u5f53\u524d\u5185\u5bb9\',action:continueDownload},\n          {label:\'\u5148\u53bb\u64ad\u653e\uff08\u63a8\u8350\uff09\',primary:true,action:function(){\n            var v=ovFindVideoEl(info,el);\n            if(v){try{v.play&&v.play();}catch(x){}ovReaderToast(\'\u5df2\u5f00\u59cb\u64ad\u653e\u89c6\u9891\uff0c\u8bf7\u64ad\u653e\u51e0\u79d2\u540e\u518d\u70b9\u4e0b\u8f7d\uff0c\u753b\u8d28\u4f1a\u66f4\u6e05\u6670\u3002\');}\n            else{ovReaderToast(\'\u8bf7\u5148\u70b9\u5f00\u8fd9\u4e2a\u89c6\u9891\u64ad\u653e\u51e0\u79d2\uff0c\u518d\u56de\u6765\u70b9\u51fb\u4e0b\u8f7d\uff1b\u5c01\u9762\u56fe\u6e05\u6670\u5ea6\u901a\u5e38\u8f83\u4f4e\u3002\');}\n          }}\n        ]);\n      return;\n    }\n    var isGif=/\\.gif(\\?|#|$)|^data:image\\/gif/i.test(String(info.url||\'\'));\n    var isAudio=info.type===\'audio\';\n    var isFile=info.type===\'file\'||info.type===\'torrent\';\n    ovConfirmThenDownload(info,el,\n      isAudio?\'\u786e\u8ba4\u4e0b\u8f7d\u8fd9\u4e2a\u97f3\u9891\uff1f\':(isFile?\'\u786e\u8ba4\u4e0b\u8f7d\u8fd9\u4e2a\u6587\u4ef6\uff1f\':(isGif?\'\u786e\u8ba4\u4e0b\u8f7d\u8fd9\u5f20\u52a8\u56fe\uff1f\':\'\u786e\u8ba4\u4e0b\u8f7d\u8fd9\u5f20\u56fe\u7247\uff1f\')),\n      isAudio?\'\u786e\u8ba4\u540e\u5c06\u4fdd\u5b58\u5f53\u524d\u8bc6\u522b\u5230\u7684\u97f3\u9891\u6587\u4ef6\uff0c\u53ef\u5728\u4e0b\u8f7d\u7ba1\u7406\u5668\u67e5\u770b\u3002\':(isFile?\'\u786e\u8ba4\u540e\u5c06\u628a\u8be5\u6587\u4ef6\u4fdd\u5b58\u5230\u624b\u673a\uff0c\u53ef\u5728\u4e0b\u8f7d\u7ba1\u7406\u5668\u4e2d\u67e5\u770b\u3002\':(\'\u786e\u8ba4\u540e\u5c06\u628a\u8fd9\u5f20\'+(isGif?\'\u52a8\u56fe\':\'\u56fe\u7247\')+\'\u4fdd\u5b58\u5230\u624b\u673a\uff0c\u53ef\u5728\u300c\u4e0b\u8f7d\u7ba1\u7406\u300d\u91cc\u67e5\u770b\u548c\u9884\u89c8\u3002\')),\n      \'\u5f00\u59cb\u4e0b\u8f7d\uff0c\u4fdd\u5b58\u540e\u53ef\u5728\u300c\u4e0b\u8f7d\u7ba1\u7406\u300d\u4e2d\u67e5\u770b\u2026\');\n  }catch(e){}\n}\nfunction ovFmtDur(d){try{if(!isFinite(d)||d<=0)return \'\';var s=Math.floor(d%60),m=Math.floor(d/60);return m+\':\'+(s<10?\'0\':\'\')+s;}catch(e){return \'\';}}\nfunction ovReaderClosePreview(){\n  try{if(OV_RD.preview){try{OV_RD.preview.remove()}catch(e){}OV_RD.preview=null;}}catch(e){}\n}\nfunction ovReaderOpenNativeVideo(u,t){\n  try{var B=window.SilongMediaProbe;if(B&&B.openReaderVideo&&u){B.openReaderVideo(String(u),String(t||\'\\u89c6\\u9891\\u64ad\\u653e\'));return true;}}catch(e){}\n  return false;\n}\nfunction ovReaderPlayCover(it,idx){\n  try{\n    if(!it||!it.info)return;\n    var info=it.info;\n    if(info.direct && info.link && ovReaderIsDirectVideoUrl(info.link)){\n      ovReaderPreview(it,idx);\n      return;\n    }\n    var target=it.el||null;\n    var a=target&&target.closest?target.closest(\'a\'):null;\n    var link=info.link||(a&&a.href)||\'\';\n    // v9.1.0\uff1a\u4f18\u5148\u6253\u5f00\u72ec\u7acb\u7684\u9605\u8bfb\u89c6\u9891\u8be6\u60c5\u9875\uff0c\u4e0d\u5728\u539f\u9875\u9762\u4e8c\u6b21\u89e6\u53d1\u9605\u8bfb\u6a21\u5f0f\u8fc7\u6ee4\uff1b\u53ea\u6709\u8be6\u60c5\u9875\u91cc\u624b\u52a8\u70b9\u300c\u67e5\u770b\u539f\u7247\u300d\u624d\u770b\u539f\u7f51\u9875\n    if(link && /^https?:/i.test(link) && ovReaderOpenNativeVideo(link, info.title||\'\\u89c6\\u9891\\u8be6\\u60c5\')){\n      return;\n    }\n    // \u5148\u628a\u5168\u5c4f\u9605\u8bfb\u9762\u677f\u6536\u8d77\u6765\uff0c\u9732\u51fa\u539f\u9875\u9762\uff1b\u518d\u89e6\u53d1\u5c01\u9762\u539f\u6765\u7684\u70b9\u51fb/\u8df3\u8f6c\u903b\u8f91\n    ovReaderClose();\n    setTimeout(function(){\n      try{\n        if(target && target.click && target.isConnected){\n          target.click();\n          if(!link) return;\n          // \u6709\u4e9b\u7ad9\u70b9\u7528 a[target=_blank]\uff0c\u82e5\u70b9\u51fb\u540e\u6ca1\u8df3\u8f6c\u5219\u7531\u4e0b\u9762\u515c\u5e95\uff1b\u4f46\u5148\u7ed9\u7ad9\u70b9\u70b9\u51fb\u5904\u7406\u673a\u4f1a\n          return;\n        }\n        if(a && a.click && a.isConnected){ a.click(); return; }\n        if(link){\n          try{ var w=window.open(link,\'_blank\'); if(!w) location.href=link; }catch(e){ location.href=link; }\n        }\n      }catch(e){\n        try{ if(link) location.href=link; }catch(e2){}\n      }\n    },160);\n  }catch(e){}\n}\nfunction ovReaderPreview(it,idx){\n  try{\n    if(!OV_RD.sh||!it)return;ovReaderClosePreview();\n    var info=it.info||{};\n    var isCover=!!(info.isCover||info.isLink);\n    var isDirectCover=isCover&&!!info.direct&&!!info.link&&ovReaderIsDirectVideoUrl(info.link);\n    var back=document.createElement(\'div\');back.className=\'ovr-pv-back\';\n    var box=document.createElement(\'div\');box.className=\'ovr-pv\';\n    var head=document.createElement(\'div\');head.className=\'ovr-pv-head\';\n    var title=document.createElement(\'div\');title.className=\'ovr-pv-title\';\n    title.textContent=isDirectCover?\'\u89c6\u9891\u94fe\u63a5 \u00b7 \u5c55\u5f00\u64ad\u653e\':(isCover?\'\u89c6\u9891\u5c01\u9762\u9884\u89c8\':(info.type===\'video\'?\'\u89c6\u9891\u9884\u89c8\':\'\u56fe\u7247\u9884\u89c8\'));\n    var cls=document.createElement(\'button\');cls.type=\'button\';cls.className=\'ovr-pv-close\';cls.textContent=\'\\u00d7\';\n    cls.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClosePreview();});\n    head.appendChild(title);head.appendChild(cls);box.appendChild(head);\n    var stage=document.createElement(\'div\');stage.className=\'ovr-pv-stage\';\n    if(isDirectCover){\n      var dv=document.createElement(\'video\');dv.controls=true;dv.autoplay=true;dv.playsInline=true;dv.setAttribute(\'playsinline\',\'\');dv.setAttribute(\'webkit-playsinline\',\'\');dv.preload=\'auto\';\n      if(info.poster&&!info.poster.startsWith(\'data:image/svg\'))dv.poster=abs(info.poster);\n      dv.src=abs(info.link);\n      dv.addEventListener(\'error\',function(){\n        try{if(dv.parentNode)dv.parentNode.removeChild(dv);}catch(x){}\n        var ph=document.createElement(\'div\');ph.className=\'ovr-pv-ph\';ph.textContent=\'\u8fd9\u4e2a\u89c6\u9891\u94fe\u63a5\u4e0d\u662f\u53ef\u76f4\u63a5\u64ad\u653e\u7684\u89c6\u9891\u6d41\uff08\u53ef\u80fd\u662f\u9700\u8981\u767b\u5f55\u6216\u9632\u76d7\u94fe\u7684\u9875\u9762\uff09\u3002\\n\u53ef\u70b9\u4e0b\u65b9\u300c\u6253\u5f00\u94fe\u63a5\u300d\u5728\u7f51\u9875\u91cc\u64ad\u653e\uff0c\u6216\u70b9\u300c\u4e0b\u8f7d\u89c6\u9891\u300d\u4fdd\u5b58\u5230\u624b\u673a\u3002\';stage.appendChild(ph);\n      });\n      stage.appendChild(dv);\n      setTimeout(function(){try{dv.play&&dv.play();}catch(x){}},80);\n    }else if(isCover){\n      var wrap=document.createElement(\'div\');wrap.className=\'ovr-pv-cover\';\n      if(info.poster&&!info.poster.startsWith(\'data:image/svg\')){\n        var cim=document.createElement(\'img\');cim.alt=\'\';cim.src=abs(info.poster);\n        cim.addEventListener(\'error\',function(){try{cim.style.display=\'none\';}catch(x){}});wrap.appendChild(cim);\n      }else{\n        var cph=document.createElement(\'div\');cph.className=\'ovr-pv-ph\';cph.textContent=\'\u89c6\u9891\u5c01\u9762\\n\u70b9\u51fb\u8fd9\u91cc\u6253\u5f00\u5bf9\u5e94\u89c6\u9891\';wrap.appendChild(cph);\n      }\n      var cplay=document.createElement(\'div\');cplay.className=\'ovr-play\';wrap.appendChild(cplay);\n      wrap.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClosePreview();ovReaderPlayCover(it,idx);});\n      stage.appendChild(wrap);\n    }else if(info.type===\'video\'){\n      var v=document.createElement(\'video\');v.controls=true;v.autoplay=true;v.playsInline=true;v.setAttribute(\'playsinline\',\'\');v.setAttribute(\'webkit-playsinline\',\'\');v.setAttribute(\'autoplay\',\'\');v.preload=\'metadata\';\n      if(info.poster&&!info.poster.startsWith(\'data:image/svg\'))v.poster=abs(info.poster);\n      var vsrc=info.url||\'\';\n      if(vsrc&&vsrc.indexOf(\'blob:\')!==0)vsrc=abs(vsrc);\n      v.src=vsrc;\n      v.addEventListener(\'error\',function(){\n        try{if(v.parentNode)v.parentNode.removeChild(v);}catch(x){}\n        var ph=document.createElement(\'div\');ph.className=\'ovr-pv-ph\';ph.textContent=\'\u5f53\u524d\u4e3a\u7f51\u9875\u6d41\u5a92\u4f53\u6216\u53d7\u4fdd\u62a4\u89c6\u9891\uff0c\u9884\u89c8\u6682\u65f6\u65e0\u6cd5\u76f4\u63a5\u64ad\u653e\u3002\\n\u53ef\u70b9\u51fb\u4e0b\u65b9\u300c\u76f4\u63a5\u4e0b\u8f7d\u300d\u4fdd\u5b58\u5230\u624b\u673a\u540e\u64ad\u653e\u3002\';stage.appendChild(ph);\n      });\n      stage.appendChild(v);\n      setTimeout(function(){try{v.play&&v.play();}catch(x){}},80);\n    }else{\n      var im=document.createElement(\'img\');im.alt=\'\';\n      var isrc=info.dataUrl||info.url||\'\';\n      if(isrc&&isrc.indexOf(\'blob:\')!==0&&isrc.indexOf(\'data:\')!==0)isrc=abs(isrc);\n      im.src=isrc;\n      im.addEventListener(\'error\',function(){\n        try{if(im.parentNode)im.parentNode.removeChild(im);}catch(x){}\n        var ph=document.createElement(\'div\');ph.className=\'ovr-pv-ph\';ph.textContent=\'\u56fe\u7247\u9884\u89c8\u52a0\u8f7d\u5931\u8d25\uff0c\u53ef\u76f4\u63a5\u70b9\u51fb\u4e0b\u65b9\u300c\u76f4\u63a5\u4e0b\u8f7d\u300d\u4fdd\u5b58\u5230\u624b\u673a\u67e5\u770b\u3002\';stage.appendChild(ph);\n      });\n      stage.appendChild(im);\n    }\n    box.appendChild(stage);\n    var infoRow=document.createElement(\'div\');infoRow.className=\'ovr-pv-info\';\n    if(isCover){\n      var ctitle2=info.title||\'\u89c6\u9891\u5c01\u9762\';\n      var clinkTxt=\'\';\n      try{ if(info.link){var u0=new URL(info.link,location.href);clinkTxt=u0.hostname;} }catch(e){}\n      infoRow.textContent=\'\u70b9\u51fb\u5c01\u9762\u6253\u5f00\u5bf9\u5e94\u89c6\u9891\'+(ctitle2?\' \\u00b7 \'+ctitle2:\'\')+(clinkTxt?\' \\u00b7 \'+clinkTxt:\'\');\n    }else{\n      var dimTxt=(info.width&&info.height)?(info.width+\' \\u00d7 \'+info.height):\'\u5206\u8fa8\u7387\u672a\u77e5\';\n      var srcLabel=\'\';try{var uu=info.url||\'\';if(uu.indexOf(\'blob:\')===0)srcLabel=\'\u9875\u9762\u4e34\u65f6\u5a92\u4f53\u6d41\';else if(uu){var pu=new URL(uu,location.href);srcLabel=decodeURIComponent((pu.pathname.split(\'/\').pop()||pu.hostname));}}catch(e){}\n      infoRow.textContent=dimTxt+(srcLabel?\' \\u00b7 \'+srcLabel:\'\');box.appendChild(infoRow);\n      if(info.type===\'video\'){\n        var tip=document.createElement(\'div\');tip.className=\'ovr-pv-tip\';tip.textContent=\'\u89c6\u9891\u5efa\u8bae\u5148\u5728\u9875\u9762\u91cc\u64ad\u653e\u51e0\u79d2\u518d\u4e0b\u8f7d\uff0c\u753b\u8d28\u66f4\u6e05\u6670\uff1b\u5c01\u9762\u56fe\u5206\u8fa8\u7387\u901a\u5e38\u8f83\u4f4e\u3002\';box.appendChild(tip);\n      }\n    }\n    if(isCover)box.appendChild(infoRow);\n    var btns=document.createElement(\'div\');btns.className=\'ovr-pv-btns\';\n    var cancel=document.createElement(\'button\');cancel.type=\'button\';cancel.className=\'ovr-pv-btn\';cancel.textContent=\'\u5173\u95ed\';\n    cancel.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClosePreview();});\n    btns.appendChild(cancel);\n    if(isCover&&!isDirectCover){\n      var openP=document.createElement(\'button\');openP.type=\'button\';openP.className=\'ovr-pv-btn go\';openP.textContent=\'\u6253\u5f00\u64ad\u653e\';\n      openP.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClosePreview();ovReaderPlayCover(it,idx);});\n      btns.appendChild(openP);\n    }else if(isDirectCover){\n      var openL=document.createElement(\'button\');openL.type=\'button\';openL.className=\'ovr-pv-btn\';openL.textContent=\'\u6253\u5f00\u94fe\u63a5\';\n      openL.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClose();try{location.href=info.link;}catch(e2){}});\n      btns.appendChild(openL);\n      var dlC=document.createElement(\'button\');dlC.type=\'button\';dlC.className=\'ovr-pv-btn dl\';dlC.textContent=\'\u4e0b\u8f7d\u89c6\u9891\';\n      dlC.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClosePreview();var di={type:\'video\',url:abs(info.link),poster:info.poster||\'\',title:info.title||\'\',page:{url:location.href,title:document.title||\'\'}};ovRequestDownload(di,it.el);});\n      btns.appendChild(dlC);\n    }else{\n      var dl=document.createElement(\'button\');dl.type=\'button\';dl.className=\'ovr-pv-btn dl\';dl.textContent=info.type===\'video\'?\'\u76f4\u63a5\u4e0b\u8f7d\u89c6\u9891\':\'\u76f4\u63a5\u4e0b\u8f7d\u56fe\u7247\';\n      dl.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClosePreview();ovRequestDownload(info,it.el);});\n      btns.appendChild(dl);\n    }\n    box.appendChild(btns);\n    back.appendChild(box);\n    back.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}if(e.target===back)ovReaderClosePreview();});\n    [\'pointerdown\',\'mousedown\',\'touchstart\',\'touchend\'].forEach(function(n){back.addEventListener(n,function(e){try{e.stopPropagation();}catch(x){}},true);});\n    OV_RD.sh.appendChild(back);OV_RD.preview=back;\n  }catch(e){}\n}\nfunction ovReaderOpen(){\n  try{\n    if(!OV_RD.sh)return;\n    ovReaderClosePreview();\n    OV_RD.items=ovReaderCollect();OV_RD.open=true;OV_RD.count=OV_RD.items.length;ovReaderFabBadge(OV_RD.count);try{var __sm=OV_RD.sortMode||\'new\';if(__sm===\'new\'||__sm===\'old\'){for(var __i=0;__i<OV_RD.items.length;__i++)OV_RD.items[__i].__i=__i;OV_RD.items.sort(function(a,b){var d=((a.info&&a.info._cap)||0)-((b.info&&b.info._cap)||0);if(d===0)d=(a.__i-b.__i);return __sm===\'new\'?-d:d;});}}catch(e){}\n    if(OV_RD.fab)OV_RD.fab.style.display=\'none\';\n    if(OV_RD.panel){try{OV_RD.panel.remove()}catch(e){}OV_RD.panel=null;}\n    var p=document.createElement(\'div\');p.className=\'ovr-panel\';\n    var head=document.createElement(\'div\');head.className=\'ovr-head\';\n    var row=document.createElement(\'div\');row.className=\'ovr-hrow\';\n    var back=document.createElement(\'button\');back.type=\'button\';back.className=\'ovr-back\';back.textContent=\'\\u2039 \u8fd4\u56de\u9875\u9762\';\n    back.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}ovReaderClose();});\n    var title=document.createElement(\'div\');title.className=\'ovr-title\';title.textContent=\'\u5df2\u8bfb\u53d6\u7684\u56fe\u7247\u3001\u89c6\u9891\u4e0e\u5c01\u9762\';\n    var cnt=document.createElement(\'div\');cnt.className=\'ovr-count\';cnt.textContent=OV_RD.items.length+\' \u4e2a\';\n    row.appendChild(back);row.appendChild(title);row.appendChild(cnt);var sortBtn=document.createElement(\'button\');sortBtn.type=\'button\';sortBtn.className=\'ovr-back ovr-sort\';sortBtn.style.cssText=\'margin-left:6px!important;padding:6px 8px!important;font-size:11px!important;white-space:nowrap!important;flex-shrink:0!important;\';var sortTxt=function(m){return m===\'old\'?\'\u6700\u65e9\u2191\':(m===\'dom\'?\'\u539f\u5e8f\':\'\u6700\u65b0\u2193\');};sortBtn.textContent=sortTxt(OV_RD.sortMode);sortBtn.title=\'\u5207\u6362\u722c\u53d6\u5217\u8868\u6392\u5e8f\';sortBtn.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}var cur=OV_RD.sortMode||\'new\';OV_RD.sortMode=cur===\'new\'?\'old\':(cur===\'old\'?\'dom\':\'new\');try{localStorage.setItem(\'__slCapSort\',OV_RD.sortMode);}catch(x){}ovReaderOpen();});row.appendChild(sortBtn);head.appendChild(row);\n    var swRow=document.createElement(\'div\');swRow.className=\'ovr-switch-row\';\n    var swText=document.createElement(\'div\');swText.className=\'ovr-switch-text\';\n    var swLabel=document.createElement(\'div\');swLabel.className=\'ovr-switch-label\';swLabel.textContent=\'\u56fe\u7247 / \u89c6\u9891\u4e0a\u7684\u4e0b\u8f7d\u6309\u94ae\';\n    var swHint=document.createElement(\'div\');swHint.className=\'ovr-switch-hint\';swHint.textContent=OV_ATTACH?\'\u5df2\u5f00\u542f\uff1a\u9875\u9762\u56fe\u7247 / \u89c6\u9891\u53f3\u4e0a\u89d2\u663e\u793a\u534a\u900f\u660e\u4e0b\u8f7d\u6309\u94ae\':\'\u5df2\u5173\u95ed\uff1a\u9875\u9762\u53ea\u4fdd\u7559\u53f3\u4e0b\u89d2\u6d6e\u6807\uff0c\u9875\u9762\u66f4\u6e05\u723d\';\n    swText.appendChild(swLabel);swText.appendChild(swHint);\n    var swBtn=document.createElement(\'button\');swBtn.type=\'button\';swBtn.className=\'ovr-switch\'+(OV_ATTACH?\' on\':\'\');swBtn.setAttribute(\'aria-label\',\'\u5207\u6362\u9875\u9762\u5185\u56fe\u7247\u89c6\u9891\u4e0b\u8f7d\u6309\u94ae\');swBtn.setAttribute(\'aria-pressed\',OV_ATTACH?\'true\':\'false\');swBtn.innerHTML=\'<span class=\"ovr-knob\"></span>\';\n    swBtn.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}OV_ATTACH=!OV_ATTACH;window.__SL_OV_ATTACH=OV_ATTACH;try{if(window.SilongMediaProbe&&window.SilongMediaProbe.setAttachButtons)window.SilongMediaProbe.setAttachButtons(OV_ATTACH);}catch(x){}if(OV_ATTACH){ovArm();ovScan();}else{ovRemoveAttachButtons();}swBtn.className=\'ovr-switch\'+(OV_ATTACH?\' on\':\'\');swBtn.setAttribute(\'aria-pressed\',OV_ATTACH?\'true\':\'false\');swHint.textContent=OV_ATTACH?\'\u5df2\u5f00\u542f\uff1a\u9875\u9762\u56fe\u7247 / \u89c6\u9891\u53f3\u4e0a\u89d2\u663e\u793a\u534a\u900f\u660e\u4e0b\u8f7d\u6309\u94ae\':\'\u5df2\u5173\u95ed\uff1a\u9875\u9762\u53ea\u4fdd\u7559\u53f3\u4e0b\u89d2\u6d6e\u6807\uff0c\u9875\u9762\u66f4\u6e05\u723d\';ovReaderToast(OV_ATTACH?\'\u5df2\u6062\u590d\uff1a\u9875\u9762\u5185\u56fe\u7247 / \u89c6\u9891\u4e0b\u8f7d\u6309\u94ae\u5df2\u663e\u793a\':\'\u5df2\u5173\u95ed\u9875\u9762\u5185\u4e0b\u8f7d\u6309\u94ae\uff0c\u4ec5\u4fdd\u7559\u53f3\u4e0b\u89d2\u6d6e\u6807\');});\n    swRow.appendChild(swText);swRow.appendChild(swBtn);head.appendChild(swRow);\n    var note=document.createElement(\'div\');note.className=\'ovr-note\';note.textContent=\'\u4ec5\u5305\u542b\u5f53\u524d\u9875\u9762\u5df2\u52a0\u8f7d\u51fa\u6765\u7684\u56fe\u7247\u3001\u89c6\u9891\u548c\u89c6\u9891\u5c01\u9762/\u94fe\u63a5\uff1b\u8fd8\u6ca1\u52a0\u8f7d\u7684\u5185\u5bb9\u4e0d\u4f1a\u8bfb\u53d6\u6216\u4e0b\u8f7d\u3002\u5361\u7247\u56fa\u5b9a\u5c3a\u5bf8\u3001\u4e24\u5217\u6392\u5217\uff1b\u89c6\u9891\u5c01\u9762\u4fdd\u7559\u539f\u7f51\u9875\u7684\u70b9\u51fb\u8df3\u8f6c\u903b\u8f91\uff0c\u70b9\u51fb\u5373\u53ef\u6253\u5f00\u5bf9\u5e94\u89c6\u9891\uff1b\u65e0\u6cd5\u722c\u53d6\u7684\u89c6\u9891\u4ee5\u94fe\u63a5\u5f62\u5f0f\u5c55\u5f00\u64ad\u653e\u3002\u4e0a\u65b9\u5f00\u5173\u53ef\u5173\u95ed\u9875\u9762\u56fe\u7247 / \u89c6\u9891\u4e0a\u7684\u9644\u7740\u4e0b\u8f7d\u6309\u94ae\uff0c\u5173\u95ed\u540e\u53ea\u4fdd\u7559\u53f3\u4e0b\u89d2\u6d6e\u6807\u3002\';\n    head.appendChild(note);p.appendChild(head);\n    var grid=document.createElement(\'div\');grid.className=\'ovr-grid\';\n    if(!OV_RD.items.length){\n      var empty=document.createElement(\'div\');empty.className=\'ovr-empty\';empty.textContent=\'\u5f53\u524d\u9875\u9762\u8fd8\u6ca1\u6709\u5df2\u52a0\u8f7d\u7684\u56fe\u7247\u3001\u89c6\u9891\u6216\u89c6\u9891\u94fe\u63a5\u3002\\n\u56de\u5230\u9875\u9762\u5237\u65b0\u6216\u6ed1\u52a8\u52a0\u8f7d\u51fa\u5185\u5bb9\u540e\uff0c\u53f3\u4e0b\u89d2\u6d6e\u6807\u4e0a\u7684\u6570\u91cf\u4f1a\u81ea\u52a8\u66f4\u65b0\u3002\';grid.appendChild(empty);\n    }else{\n      for(var i=0;i<OV_RD.items.length;i++){(function(it,idx){\n        var info=it.info;var isCover=!!(info.isCover||info.isLink);\n        var card=document.createElement(\'div\');card.className=\'ovr-card\';\n        card.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}if(isCover)ovReaderPlayCover(it,idx);else ovReaderPreview(it,idx);});\n        var th=document.createElement(\'div\');th.className=\'ovr-thumb\';\n        var hasPoster=!!info.poster&&!String(info.poster).startsWith(\'data:image/svg\');\n        if(hasPoster){\n          var pm=document.createElement(\'img\');pm.loading=\'lazy\';pm.alt=\'\';pm.src=abs(info.poster);\n          pm.onerror=function(){try{pm.remove();}catch(e){}};th.appendChild(pm);\n        }else if(info.type===\'image\'&&info.url&&info.url.indexOf(\'blob:\')!==0){\n          var im=document.createElement(\'img\');im.loading=\'lazy\';im.alt=\'\';im.src=abs(info.url);\n          im.onerror=function(){try{im.style.display=\'none\';}catch(e){}};th.appendChild(im);\n        }else{\n          var ph=document.createElement(\'div\');ph.className=\'ovr-vph\';ph.innerHTML=\'<span>\'+(info.type===\'video\'?\'\\u25b6\':\'\\u25a1\')+\'</span>\'+(isCover?(info.direct?\'\u89c6\u9891\u94fe\u63a5\':\'\u89c6\u9891\u5c01\u9762\'):(info.type===\'video\'?\'\u5df2\u52a0\u8f7d\u89c6\u9891\':\'\u5df2\u52a0\u8f7d\u56fe\u7247\'));th.appendChild(ph);\n        }\n        if(info.type===\'video\'){ var po=document.createElement(\'div\');po.className=\'ovr-play\';th.appendChild(po); }\n        var tag=document.createElement(\'div\');tag.className=\'ovr-tag\'+(isCover?\' cover\':\'\');tag.textContent=isCover?(info.direct?\'\u89c6\u9891\u94fe\u63a5\':\'\u89c6\u9891\u5c01\u9762\'):(info.type===\'video\'?\'\u89c6\u9891\':\'\u56fe\u7247\');th.appendChild(tag);\n        var dur=ovFmtDur(info.duration);if(dur){var dd=document.createElement(\'div\');dd.className=\'ovr-dur\';dd.textContent=dur;th.appendChild(dd);}\n        card.appendChild(th);\n        var meta=document.createElement(\'div\');meta.className=\'ovr-meta\';\n        var dim=document.createElement(\'div\');dim.className=\'ovr-dim\';\n        if(isCover) dim.textContent=info.direct?\'\u70b9\u51fb\u5c55\u5f00\u64ad\u653e\u89c6\u9891\':\'\u70b9\u51fb\u5c01\u9762\u6253\u5f00\u89c6\u9891\';\n        else dim.textContent=(info.width&&info.height)?(info.width+\' \\u00d7 \'+info.height):\'\u5206\u8fa8\u7387\u672a\u77e5\';\n        meta.appendChild(dim);\n        var srcLabel=\'\';try{\n          if(isCover){\n            if(info.title) srcLabel=info.title;\n            else if(info.link){var lu=new URL(info.link,location.href);srcLabel=lu.hostname;}\n            else srcLabel=\'\u89c6\u9891\u5c01\u9762\';\n          }else{\n            var uu=info.url||\'\';\n            if(uu.indexOf(\'blob:\')===0)srcLabel=\'\u9875\u9762\u4e34\u65f6\u89c6\u9891\u6d41\';\n            else if(uu){var pu=new URL(uu,location.href);srcLabel=decodeURIComponent((pu.pathname.split(\'/\').pop()||pu.hostname));}\n          }\n        }catch(e){}\n        var src=document.createElement(\'div\');src.className=\'ovr-src\';src.textContent=srcLabel||(isCover?\'\u89c6\u9891\u5c01\u9762\':(info.type===\'video\'?\'\u89c6\u9891\':\'\u56fe\u7247\'));meta.appendChild(src);\n        if(info.type===\'video\'){var vt=document.createElement(\'div\');vt.className=\'ovr-vtip\';vt.textContent=isCover?\'\u70b9\u51fb\u8fdb\u5165\u539f\u7f51\u9875\u64ad\u653e\uff0c\u64ad\u653e\u540e\u518d\u4e0b\u8f7d\u66f4\u6e05\u6670\':\'\u5efa\u8bae\u5148\u64ad\u653e\u51e0\u79d2\u518d\u4e0b\u8f7d\uff0c\u753b\u8d28\u66f4\u6e05\u6670\';meta.appendChild(vt);}\n        card.appendChild(meta);\n        var btn=document.createElement(\'button\');btn.type=\'button\';btn.className=\'ovr-btn\';btn.textContent=isCover?\'\\u25b6 \u6253\u5f00\u64ad\u653e\':\'\u9884\u89c8 / \u4e0b\u8f7d\';\n        btn.addEventListener(\'click\',function(e){try{e.preventDefault();e.stopPropagation();}catch(x){}if(isCover)ovReaderPlayCover(it,idx);else ovReaderPreview(it,idx);});\n        card.appendChild(btn);grid.appendChild(card);\n      })(OV_RD.items[i],i);}\n    }\n    p.appendChild(grid);OV_RD.sh.appendChild(p);OV_RD.panel=p;\n  }catch(e){}\n}\nfunction ovReaderClose(){\n  try{ovReaderClosePreview();ovReaderCloseModal();if(OV_RD.panel){try{OV_RD.panel.remove()}catch(e){}OV_RD.panel=null;}OV_RD.open=false;if(OV_RD.fab)OV_RD.fab.style.display=\'flex\';if(window.__slReaderScan)window.__slReaderScan();}catch(e){}\n}\n\nwindow.__slSetMediaOverlay=function(on,mode,attach){try{OV=!!on;OV_MODE=(mode===\'reader\'||mode===\'full\')?\'reader\':\'buttons\';OV_ATTACH=attach!==false;window.__SL_OV_MODE=OV_MODE;window.__SL_OV_ATTACH=OV_ATTACH;if(!OV){ovRemoveAll();return;}if(window.__slReaderArm)window.__slReaderArm();else{ovReaderHost();if(OV_RD.fab)OV_RD.fab.style.display=OV_RD.open?\'none\':\'flex\';}if(OV_ATTACH){ovArm();ovScan();}else{ovRemoveAttachButtons();if(window.__slReaderScan)window.__slReaderScan();}if(OV_RD.fab)OV_RD.fab.style.display=OV_RD.open?\'none\':\'flex\';setTimeout(function(){if(OV)ovScan();},250);setTimeout(function(){if(OV)ovScan();},700);setTimeout(function(){if(OV)ovScan();},1500);setTimeout(function(){if(OV)ovScan();},3000);}catch(e){}};})();"

    .line 2974
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2979
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    return-object v0
.end method

.method public static clearPage(Landroid/webkit/WebView;)V
    .locals 2

    if-nez p0, :cond_0

    return-void

    .line 311
    :cond_0
    :try_start_0
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->state(Landroid/webkit/WebView;)Lsilong/gay/MediaDownloadHelper$PageState;

    move-result-object p0

    .line 312
    monitor-enter p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    const/4 v0, 0x0

    .line 313
    :try_start_1
    iput-object v0, p0, Lsilong/gay/MediaDownloadHelper$PageState;->lastProbe:Lsilong/gay/MediaDownloadHelper$MediaItem;

    const-wide/16 v0, 0x0

    iput-wide v0, p0, Lsilong/gay/MediaDownloadHelper$PageState;->probeAt:J

    .line 314
    iget-object v0, p0, Lsilong/gay/MediaDownloadHelper$PageState;->sniffed:Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->clear()V

    .line 315
    monitor-exit p0

    goto :goto_0

    :catchall_0
    move-exception v0

    monitor-exit p0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :try_start_2
    throw v0
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    :catchall_1
    :goto_0
    return-void
.end method

.method private static collectCandidateUrls(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/util/List;
    .locals 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Lsilong/gay/MediaDownloadHelper$MediaItem;",
            ")",
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation

    .line 1709
    new-instance v0, Ljava/util/LinkedHashSet;

    invoke-direct {v0}, Ljava/util/LinkedHashSet;-><init>()V

    if-eqz p0, :cond_4

    .line 1711
    iget-object v1, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->candidates:Ljava/util/List;

    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :cond_0
    :goto_0
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_1

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/lang/String;

    invoke-static {v2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_0

    invoke-virtual {v0, v2}, Ljava/util/LinkedHashSet;->add(Ljava/lang/Object;)Z

    goto :goto_0

    .line 1712
    :cond_1
    iget-object v1, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->resources:Ljava/util/List;

    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :cond_2
    :goto_1
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_3

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/lang/String;

    invoke-static {v2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_2

    invoke-virtual {v0, v2}, Ljava/util/LinkedHashSet;->add(Ljava/lang/Object;)Z

    goto :goto_1

    .line 1713
    :cond_3
    iget-object v1, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_4

    iget-object p0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-virtual {v0, p0}, Ljava/util/LinkedHashSet;->add(Ljava/lang/Object;)Z

    .line 1715
    :cond_4
    new-instance p0, Ljava/util/ArrayList;

    invoke-direct {p0, v0}, Ljava/util/ArrayList;-><init>(Ljava/util/Collection;)V

    return-object p0
.end method

.method private static cookieFor(Ljava/lang/String;)Ljava/lang/String;
    .locals 1

    .line 2664
    :try_start_0
    invoke-static {}, Landroid/webkit/CookieManager;->getInstance()Landroid/webkit/CookieManager;

    move-result-object v0

    invoke-virtual {v0, p0}, Landroid/webkit/CookieManager;->getCookie(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    return-object p0

    :catchall_0
    const/4 p0, 0x0

    return-object p0
.end method

.method private static copyToClipboard(Landroid/content/Context;Ljava/lang/String;)V
    .locals 1

    :try_start_0
    const-string v0, "clipboard"

    .line 2658
    invoke-virtual {p0, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/content/ClipboardManager;

    if-eqz p0, :cond_0

    const-string v0, "link"

    .line 2659
    invoke-static {v0, p1}, Landroid/content/ClipData;->newPlainText(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Landroid/content/ClipData;

    move-result-object p1

    invoke-virtual {p0, p1}, Landroid/content/ClipboardManager;->setPrimaryClip(Landroid/content/ClipData;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :cond_0
    return-void
.end method

.method private static defaultUserAgent()Ljava/lang/String;
    .locals 1

    const-string v0, "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    return-object v0
.end method

.method private static describeExt(Ljava/lang/String;)Ljava/lang/String;
    .locals 1

    if-nez p0, :cond_0

    const-string p0, ""

    return-object p0

    .line 2901
    :cond_0
    sget-object v0, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    const-string v0, "jpg|jpeg|png|gif|webp|bmp|svg|avif|heic|tiff?|ico"

    .line 2902
    invoke-virtual {p0, v0}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_1

    const-string p0, " \u56fe\u7247"

    return-object p0

    :cond_1
    const-string v0, "mp4|m4v|webm|mkv|mov|avi|flv|wmv|ts|m3u8|mpd|3gp"

    .line 2903
    invoke-virtual {p0, v0}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_2

    const-string p0, " \u89c6\u9891"

    return-object p0

    :cond_2
    const-string v0, "mp3|m4a|aac|ogg|oga|wav|flac|opus|amr"

    .line 2904
    invoke-virtual {p0, v0}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_3

    const-string p0, " \u97f3\u9891"

    return-object p0

    :cond_3
    const-string v0, "zip|rar|7z|tar|gz"

    .line 2905
    invoke-virtual {p0, v0}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_4

    const-string p0, " \u538b\u7f29\u5305"

    return-object p0

    :cond_4
    const-string v0, "apk"

    .line 2906
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_5

    const-string p0, " \u5b89\u88c5\u5305"

    return-object p0

    :cond_5
    const-string v0, "torrent"

    .line 2907
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_6

    const-string p0, " \u79cd\u5b50"

    return-object p0

    :cond_6
    const-string p0, " \u6587\u4ef6"

    return-object p0
.end method

.method private static dispatchMediaItem(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;)V
    .locals 9

    if-eqz p0, :cond_6

    if-eqz p1, :cond_6

    if-nez p3, :cond_0

    goto/16 :goto_3

    .line 764
    :cond_0
    :try_start_0
    invoke-static {p2, p3}, Lsilong/gay/MediaDownloadHelper;->resolveItem(Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;)Lsilong/gay/MediaDownloadHelper$MediaItem;

    move-result-object p3

    .line 765
    invoke-static {p3}, Lsilong/gay/MediaDownloadHelper;->resolveFileName(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/lang/String;

    move-result-object v0

    .line 766
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    iget-object v2, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    if-nez v2, :cond_1

    const-string v2, ""

    goto :goto_0

    :cond_1
    iget-object v2, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    :goto_0
    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, "|"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    iget-object v2, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    if-nez v2, :cond_2

    const-string v2, ""

    goto :goto_1

    :cond_2
    iget-object v2, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    :goto_1
    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, "|"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    iget-object v2, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    if-nez v2, :cond_3

    const-string v2, ""

    goto :goto_2

    :cond_3
    iget-object v2, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    invoke-virtual {v2}, Ljava/lang/String;->hashCode()I

    move-result v2

    invoke-static {v2}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v2

    :goto_2
    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, "|"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    .line 767
    invoke-static {p2}, Lsilong/gay/MediaDownloadHelper;->state(Landroid/webkit/WebView;)Lsilong/gay/MediaDownloadHelper$PageState;

    move-result-object v2

    .line 768
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v3

    .line 769
    monitor-enter v2
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    .line 770
    :try_start_1
    iget-wide v5, v2, Lsilong/gay/MediaDownloadHelper$PageState;->lastDialogAt:J

    sub-long v5, v3, v5

    const-wide/16 v7, 0x578

    cmp-long v5, v5, v7

    if-gez v5, :cond_4

    iget-object v5, v2, Lsilong/gay/MediaDownloadHelper$PageState;->lastDialogKey:Ljava/lang/String;

    invoke-virtual {v1, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_4

    monitor-exit v2

    return-void

    .line 771
    :cond_4
    iput-wide v3, v2, Lsilong/gay/MediaDownloadHelper$PageState;->lastDialogAt:J

    iput-object v1, v2, Lsilong/gay/MediaDownloadHelper$PageState;->lastDialogKey:Ljava/lang/String;

    .line 772
    monitor-exit v2
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    .line 773
    :try_start_2
    iget-object v1, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_5

    iget-object v1, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_5

    const-string p1, "\u89c6\u9891\u6b63\u5728\u4f7f\u7528 blob \u6d41\u64ad\u653e\uff0c\u6682\u672a\u6355\u83b7\u5230\u76f4\u94fe\uff1b\u8bf7\u64ad\u653e\u51e0\u79d2\u540e\u518d\u957f\u6309\u4e00\u6b21"

    .line 774
    invoke-static {p0, p1}, Lsilong/gay/MediaDownloadHelper;->toast(Landroid/app/Activity;Ljava/lang/String;)V

    return-void

    .line 777
    :cond_5
    invoke-static {p0, p1, p2, p3, v0}, Lsilong/gay/MediaDownloadHelper;->showSaveDialog(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;)V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    goto :goto_3

    :catchall_0
    move-exception p1

    .line 772
    :try_start_3
    monitor-exit v2
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    :try_start_4
    throw p1
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1

    :catchall_1
    move-exception p1

    const-string p2, "SilongMediaDl"

    const-string p3, "dispatchMediaItem"

    .line 779
    invoke-static {p2, p3, p1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 780
    new-instance p2, Ljava/lang/StringBuilder;

    const-string p3, "\u4fdd\u5b58\u9762\u677f\u6253\u5f00\u5931\u8d25\uff1a"

    invoke-direct {p2, p3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p0, p1}, Lsilong/gay/MediaDownloadHelper;->toast(Landroid/app/Activity;Ljava/lang/String;)V

    :cond_6
    :goto_3
    return-void
.end method

.method private static downloadDir(Landroid/content/Context;)Ljava/io/File;
    .locals 2

    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v1, 0x1d

    if-lt v0, v1, :cond_0

    .line 2673
    sget-object v0, Landroid/os/Environment;->DIRECTORY_DOWNLOADS:Ljava/lang/String;

    invoke-virtual {p0, v0}, Landroid/content/Context;->getExternalFilesDir(Ljava/lang/String;)Ljava/io/File;

    move-result-object v0

    goto :goto_0

    :cond_0
    const/4 v0, 0x0

    :goto_0
    if-nez v0, :cond_1

    .line 2674
    new-instance v0, Ljava/io/File;

    invoke-virtual {p0}, Landroid/content/Context;->getFilesDir()Ljava/io/File;

    move-result-object p0

    const-string v1, "downloads"

    invoke-direct {v0, p0, v1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 2675
    :cond_1
    invoke-virtual {v0}, Ljava/io/File;->exists()Z

    move-result p0

    if-nez p0, :cond_2

    invoke-virtual {v0}, Ljava/io/File;->mkdirs()Z

    :cond_2
    return-object v0
.end method

.method private static downloadHlsMedia(Ljava/io/File;Lsilong/gay/MediaDownloadHelper$HlsMedia;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;Ljava/lang/String;[III)J
    .locals 26
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    move-object/from16 v2, p1

    .line 1526
    new-instance v7, Ljava/io/FileOutputStream;

    move-object/from16 v0, p0

    invoke-direct {v7, v0}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V

    .line 1528
    new-instance v6, Ljava/util/LinkedHashMap;

    invoke-direct {v6}, Ljava/util/LinkedHashMap;-><init>()V

    .line 1530
    iget-object v0, v2, Lsilong/gay/MediaDownloadHelper$HlsMedia;->segs:Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->size()I

    move-result v8

    const/4 v1, 0x6

    .line 1531
    invoke-static {v1, v8}, Ljava/lang/Math;->min(II)I

    move-result v0

    const/4 v9, 0x1

    invoke-static {v9, v0}, Ljava/lang/Math;->max(II)I

    move-result v0

    invoke-static {v0}, Ljava/util/concurrent/Executors;->newFixedThreadPool(I)Ljava/util/concurrent/ExecutorService;

    move-result-object v10

    .line 1533
    :try_start_0
    iget-object v0, v2, Lsilong/gay/MediaDownloadHelper$HlsMedia;->initUri:Ljava/lang/String;

    invoke-static {v0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_4

    const/4 v11, 0x0

    if-nez v0, :cond_4

    const/4 v0, 0x0

    move-object v3, v0

    move v4, v11

    :goto_0
    const/4 v5, 0x3

    if-ge v4, v5, :cond_0

    if-nez v3, :cond_0

    .line 1537
    :try_start_1
    iget-object v14, v2, Lsilong/gay/MediaDownloadHelper$HlsMedia;->initUri:Ljava/lang/String;

    const/16 v18, 0x7530

    const/16 v19, 0x0

    move-object/from16 v15, p3

    move-object/from16 v16, p4

    move-object/from16 v17, p5

    invoke-static/range {v14 .. v19}, Lsilong/gay/MediaDownloadHelper;->fetchBytes(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;ILjava/lang/String;)[B

    move-result-object v3
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    goto :goto_1

    :catchall_0
    move-exception v0

    add-int/lit8 v5, v4, 0x1

    mul-int/lit16 v5, v5, 0x15e

    int-to-long v14, v5

    .line 1538
    :try_start_2
    invoke-static {v14, v15}, Ljava/lang/Thread;->sleep(J)V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    :catchall_1
    :goto_1
    add-int/lit8 v4, v4, 0x1

    goto :goto_0

    :cond_0
    if-eqz v3, :cond_2

    .line 1540
    :try_start_3
    array-length v4, v3

    if-nez v4, :cond_1

    goto :goto_2

    .line 1542
    :cond_1
    invoke-virtual {v7, v3}, Ljava/io/FileOutputStream;->write([B)V

    array-length v0, v3

    int-to-long v3, v0

    move-wide v14, v3

    goto :goto_4

    .line 1541
    :cond_2
    :goto_2
    iget-boolean v3, v2, Lsilong/gay/MediaDownloadHelper$HlsMedia;->fmp4:Z

    if-eqz v3, :cond_4

    new-instance v1, Ljava/lang/Exception;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "\u521d\u59cb\u5316\u5206\u7247\u4e0b\u8f7d\u5931\u8d25"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    if-eqz v0, :cond_3

    invoke-virtual {v0}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v3

    if-eqz v3, :cond_3

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "\uff1a"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v0}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_3

    :cond_3
    const-string v0, ""

    :goto_3
    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v1

    :cond_4
    const-wide/16 v14, 0x0

    .line 1544
    :goto_4
    new-instance v0, Ljava/util/ArrayDeque;

    invoke-direct {v0}, Ljava/util/ArrayDeque;-><init>()V

    filled-new-array {v11}, [I

    move-result-object v16

    const/16 v3, 0x10

    .line 1546
    invoke-static {v3, v8}, Ljava/lang/Math;->min(II)I

    move-result v3

    invoke-static {v1, v3}, Ljava/lang/Math;->max(II)I

    move-result v5

    .line 1548
    new-instance v4, Lsilong/gay/MediaDownloadHelper$5;

    move-object v1, v4

    move-object/from16 v2, p1

    move-object/from16 v3, p3

    move-object v12, v4

    move-object/from16 v4, p4

    move v13, v5

    move-object/from16 v5, p5

    invoke-direct/range {v1 .. v6}, Lsilong/gay/MediaDownloadHelper$5;-><init>(Lsilong/gay/MediaDownloadHelper$HlsMedia;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/util/Map;)V

    .line 1588
    :goto_5
    aget v1, v16, v11

    if-ge v1, v8, :cond_5

    invoke-virtual {v0}, Ljava/util/ArrayDeque;->size()I

    move-result v1

    if-ge v1, v13, :cond_5

    .line 1589
    aget v1, v16, v11

    add-int/lit8 v2, v1, 0x1

    aput v2, v16, v11

    invoke-interface {v12, v1}, Ljava/util/function/IntFunction;->apply(I)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/util/concurrent/Callable;

    invoke-interface {v10, v1}, Ljava/util/concurrent/ExecutorService;->submit(Ljava/util/concurrent/Callable;)Ljava/util/concurrent/Future;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/util/ArrayDeque;->add(Ljava/lang/Object;)Z

    goto :goto_5

    :cond_5
    move v1, v11

    const-wide/16 v17, 0x0

    :goto_6
    if-ge v1, v8, :cond_c

    .line 1593
    invoke-virtual {v0}, Ljava/util/ArrayDeque;->poll()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/util/concurrent/Future;

    if-nez v2, :cond_6

    .line 1594
    invoke-interface {v12, v1}, Ljava/util/function/IntFunction;->apply(I)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/util/concurrent/Callable;

    invoke-interface {v10, v2}, Ljava/util/concurrent/ExecutorService;->submit(Ljava/util/concurrent/Callable;)Ljava/util/concurrent/Future;

    move-result-object v2
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_4

    .line 1596
    :cond_6
    :try_start_4
    invoke-interface {v2}, Ljava/util/concurrent/Future;->get()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, [B
    :try_end_4
    .catch Ljava/util/concurrent/ExecutionException; {:try_start_4 .. :try_end_4} :catch_0
    .catchall {:try_start_4 .. :try_end_4} :catchall_4

    .line 1601
    :goto_7
    :try_start_5
    aget v3, v16, v11

    if-ge v3, v8, :cond_7

    invoke-virtual {v0}, Ljava/util/ArrayDeque;->size()I

    move-result v3

    if-ge v3, v13, :cond_7

    .line 1602
    aget v3, v16, v11

    add-int/lit8 v4, v3, 0x1

    aput v4, v16, v11

    invoke-interface {v12, v3}, Ljava/util/function/IntFunction;->apply(I)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/util/concurrent/Callable;

    invoke-interface {v10, v3}, Ljava/util/concurrent/ExecutorService;->submit(Ljava/util/concurrent/Callable;)Ljava/util/concurrent/Future;

    move-result-object v3

    invoke-virtual {v0, v3}, Ljava/util/ArrayDeque;->add(Ljava/lang/Object;)Z

    goto :goto_7

    .line 1604
    :cond_7
    invoke-virtual {v7, v2}, Ljava/io/FileOutputStream;->write([B)V

    .line 1605
    array-length v2, v2

    int-to-long v2, v2

    add-long/2addr v14, v2

    .line 1606
    aget v2, p8, v11

    add-int v3, p10, v1

    add-int/2addr v3, v9

    invoke-static {v2, v3}, Ljava/lang/Math;->max(II)I

    move-result v2

    aput v2, p8, v11

    .line 1607
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    if-eqz v1, :cond_8

    add-int/lit8 v4, v8, -0x1

    if-eq v1, v4, :cond_8

    .line 1608
    div-int/lit8 v4, v8, 0x1e

    invoke-static {v9, v4}, Ljava/lang/Math;->max(II)I

    move-result v4

    rem-int v4, v1, v4

    if-eqz v4, :cond_8

    sub-long v4, v2, v17

    const-wide/16 v19, 0x28a

    cmp-long v4, v4, v19

    if-lez v4, :cond_9

    .line 1610
    :cond_8
    aget v21, p8, v11

    const/16 v25, 0x0

    move-object/from16 v19, p6

    move-object/from16 v20, p7

    move/from16 v22, p9

    move-wide/from16 v23, v14

    invoke-static/range {v19 .. v25}, Lsilong/gay/MediaDownloadHelper;->updateHlsNotification(Landroid/content/Context;Ljava/lang/String;IIJZ)V

    move-wide/from16 v17, v2

    :cond_9
    add-int/lit8 v1, v1, 0x1

    goto :goto_6

    :catch_0
    move-exception v0

    .line 1598
    invoke-virtual {v0}, Ljava/util/concurrent/ExecutionException;->getCause()Ljava/lang/Throwable;

    move-result-object v1

    if-nez v1, :cond_a

    goto :goto_8

    :cond_a
    invoke-virtual {v0}, Ljava/util/concurrent/ExecutionException;->getCause()Ljava/lang/Throwable;

    move-result-object v0

    .line 1599
    :goto_8
    new-instance v1, Ljava/lang/Exception;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "\u5206\u7247\u4e0b\u8f7d\u5931\u8d25\uff1a"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v0}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v3

    if-nez v3, :cond_b

    invoke-virtual {v0}, Ljava/lang/Throwable;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_9

    :cond_b
    invoke-virtual {v0}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v0

    :goto_9
    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v1

    .line 1613
    :cond_c
    invoke-virtual {v7}, Ljava/io/FileOutputStream;->flush()V
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_4

    .line 1615
    :try_start_6
    invoke-interface {v10}, Ljava/util/concurrent/ExecutorService;->shutdownNow()Ljava/util/List;
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_2

    .line 1616
    :catchall_2
    :try_start_7
    invoke-virtual {v7}, Ljava/io/FileOutputStream;->close()V
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_3

    :catchall_3
    return-wide v14

    :catchall_4
    move-exception v0

    .line 1615
    :try_start_8
    invoke-interface {v10}, Ljava/util/concurrent/ExecutorService;->shutdownNow()Ljava/util/List;
    :try_end_8
    .catchall {:try_start_8 .. :try_end_8} :catchall_5

    .line 1616
    :catchall_5
    :try_start_9
    invoke-virtual {v7}, Ljava/io/FileOutputStream;->close()V
    :try_end_9
    .catchall {:try_start_9 .. :try_end_9} :catchall_6

    .line 1617
    :catchall_6
    throw v0
.end method

.method private static downloadSingleStream(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;J)Lsilong/gay/SilongDownloadStore$SaveOut;
    .locals 38
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    move-object/from16 v8, p0

    move-object/from16 v9, p4

    .line 2405
    new-instance v10, Ljava/io/File;

    invoke-virtual/range {p0 .. p0}, Landroid/app/Activity;->getCacheDir()Ljava/io/File;

    move-result-object v0

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "single_"

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Ljava/lang/System;->nanoTime()J

    move-result-wide v2

    invoke-virtual {v1, v2, v3}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, ".part"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-direct {v10, v0, v1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    const/4 v0, 0x0

    const-wide/16 v1, -0x1

    const-wide/16 v3, 0x0

    const/4 v7, 0x0

    :goto_0
    const-string v5, "\uff09\uff0c\u8fde\u63a5\u63d0\u524d\u7ed3\u675f"

    const-string v6, "/"

    const-string v12, "\u4e0b\u8f7d\u4e0d\u5b8c\u6574\uff08"

    const-string v11, "audio/"

    const-string v13, "video/"

    const/4 v14, 0x4

    const/16 v18, 0x0

    if-ge v7, v14, :cond_29

    move-object/from16 v20, p2

    move/from16 v19, v0

    const/4 v0, 0x0

    :goto_1
    const/4 v14, 0x6

    const-wide/16 v21, 0x1f4

    const-string v15, "HTTP "

    move-object/from16 v23, v5

    const-string v5, "\u91cd\u5b9a\u5411\u6b21\u6570\u8fc7\u591a"

    const/16 v24, 0x1

    if-ge v0, v14, :cond_6

    .line 2418
    :try_start_0
    invoke-static/range {v20 .. v20}, Lsilong/gay/MediaDownloadHelper;->openConn(Ljava/lang/String;)Ljava/net/URLConnection;

    move-result-object v14

    check-cast v14, Ljava/net/HttpURLConnection;

    move-object/from16 v25, v6

    const/4 v6, 0x0

    .line 2419
    invoke-virtual {v14, v6}, Ljava/net/HttpURLConnection;->setInstanceFollowRedirects(Z)V

    const/16 v6, 0x4e20

    .line 2420
    invoke-virtual {v14, v6}, Ljava/net/HttpURLConnection;->setConnectTimeout(I)V

    const v6, 0xafc8

    invoke-virtual {v14, v6}, Ljava/net/HttpURLConnection;->setReadTimeout(I)V

    const-string v6, "User-Agent"
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_4

    move/from16 v26, v7

    move-object/from16 v7, p7

    .line 2421
    :try_start_1
    invoke-virtual {v14, v6, v7}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    const-string v6, "Accept"

    const-string v7, "*/*"

    .line 2422
    invoke-virtual {v14, v6, v7}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    const-string v6, "Accept-Encoding"

    const-string v7, "identity"

    .line 2423
    invoke-virtual {v14, v6, v7}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    const-wide/16 v6, 0x0

    cmp-long v27, v3, v6

    if-lez v27, :cond_0

    const-string v6, "Range"

    .line 2424
    new-instance v7, Ljava/lang/StringBuilder;

    invoke-direct {v7}, Ljava/lang/StringBuilder;-><init>()V

    const-string v8, "bytes="

    invoke-virtual {v7, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v7

    invoke-virtual {v7, v3, v4}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v7

    const-string v8, "-"

    invoke-virtual {v7, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v7

    invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v7

    invoke-virtual {v14, v6, v7}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 2425
    :cond_0
    invoke-static/range {p5 .. p5}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v6

    if-nez v6, :cond_1

    const-string v6, "Referer"
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_3

    move-object/from16 v8, p5

    :try_start_2
    invoke-virtual {v14, v6, v8}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    goto :goto_2

    :cond_1
    move-object/from16 v8, p5

    .line 2426
    :goto_2
    invoke-static/range {p6 .. p6}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v6
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_2

    if-nez v6, :cond_2

    :try_start_3
    const-string v6, "Cookie"
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    move-object/from16 v7, p6

    :try_start_4
    invoke-virtual {v14, v6, v7}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    goto :goto_3

    :catchall_0
    move-exception v0

    move-object/from16 v7, p6

    goto/16 :goto_4

    :cond_2
    move-object/from16 v7, p6

    .line 2427
    :goto_3
    invoke-virtual {v14}, Ljava/net/HttpURLConnection;->getResponseCode()I

    move-result v6

    const/16 v7, 0x12d

    if-eq v6, v7, :cond_3

    const/16 v7, 0x12e

    if-eq v6, v7, :cond_3

    const/16 v7, 0x12f

    if-eq v6, v7, :cond_3

    const/16 v7, 0x133

    if-eq v6, v7, :cond_3

    const/16 v7, 0x134

    if-ne v6, v7, :cond_7

    :cond_3
    const-string v7, "Location"

    .line 2429
    invoke-virtual {v14, v7}, Ljava/net/HttpURLConnection;->getHeaderField(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v7

    invoke-virtual {v14}, Ljava/net/HttpURLConnection;->disconnect()V

    .line 2430
    invoke-static {v7}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v14

    if-nez v14, :cond_5

    move-object/from16 v14, v20

    .line 2431
    invoke-static {v14, v7}, Lsilong/gay/MediaDownloadHelper;->resolveUrl(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v20
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_2

    add-int/lit8 v6, v19, 0x1

    const/16 v7, 0xa

    if-gt v6, v7, :cond_4

    add-int/lit8 v0, v0, 0x1

    move-object/from16 v8, p0

    move/from16 v19, v6

    move-object/from16 v5, v23

    move-object/from16 v6, v25

    move/from16 v7, v26

    goto/16 :goto_1

    .line 2432
    :cond_4
    :try_start_5
    new-instance v0, Ljava/lang/Exception;

    invoke-direct {v0, v5}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_1

    :catchall_1
    move-exception v0

    move-object/from16 v5, v18

    move-object v14, v5

    move-object v15, v14

    move/from16 v7, v26

    move/from16 v36, v6

    move-object v6, v0

    move/from16 v0, v36

    goto/16 :goto_16

    .line 2430
    :cond_5
    :try_start_6
    new-instance v0, Ljava/lang/Exception;

    new-instance v5, Ljava/lang/StringBuilder;

    invoke-direct {v5}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v5, v15}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-direct {v0, v5}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_2

    :catchall_2
    move-exception v0

    goto :goto_4

    :catchall_3
    move-exception v0

    move-object/from16 v8, p5

    :goto_4
    move-object v6, v0

    move-object/from16 v5, v18

    move-object v14, v5

    move-object v15, v14

    :goto_5
    move/from16 v0, v19

    move/from16 v7, v26

    goto/16 :goto_16

    :catchall_4
    move-exception v0

    move-object/from16 v8, p5

    move/from16 v26, v7

    move-object v6, v0

    move-object/from16 v5, v18

    move-object v14, v5

    move-object v15, v14

    move/from16 v0, v19

    goto/16 :goto_16

    :cond_6
    move-object/from16 v8, p5

    move-object/from16 v25, v6

    move/from16 v26, v7

    move-object/from16 v14, v18

    :cond_7
    if-eqz v14, :cond_1e

    .line 2438
    :try_start_7
    invoke-virtual {v14}, Ljava/net/HttpURLConnection;->getResponseCode()I

    move-result v0
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_16

    const/16 v5, 0x1a0

    if-ne v0, v5, :cond_9

    const-wide/16 v5, 0x0

    cmp-long v7, v3, v5

    if-lez v7, :cond_9

    cmp-long v7, v1, v5

    if-lez v7, :cond_9

    cmp-long v5, v3, v1

    if-ltz v5, :cond_9

    if-eqz v14, :cond_8

    .line 2498
    :try_start_8
    invoke-virtual {v14}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_8
    .catchall {:try_start_8 .. :try_end_8} :catchall_5

    :catchall_5
    :cond_8
    move-object/from16 v0, v23

    move-object/from16 v5, v25

    goto/16 :goto_1a

    :cond_9
    const/16 v5, 0xc8

    if-lt v0, v5, :cond_1d

    const/16 v5, 0x190

    if-ge v0, v5, :cond_1d

    .line 2441
    :try_start_9
    invoke-virtual {v14}, Ljava/net/HttpURLConnection;->getContentType()Ljava/lang/String;

    move-result-object v5
    :try_end_9
    .catchall {:try_start_9 .. :try_end_9} :catchall_16

    if-nez v5, :cond_a

    :try_start_a
    const-string v5, ""
    :try_end_a
    .catchall {:try_start_a .. :try_end_a} :catchall_6

    goto :goto_6

    :catchall_6
    move-exception v0

    move-object v6, v0

    move-object/from16 v5, v18

    move-object v15, v5

    goto :goto_5

    :cond_a
    :try_start_b
    invoke-virtual {v14}, Ljava/net/HttpURLConnection;->getContentType()Ljava/lang/String;

    move-result-object v5

    sget-object v6, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v5, v6}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v5

    :goto_6
    const-string v6, "text/html"

    .line 2442
    invoke-virtual {v5, v6}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v6
    :try_end_b
    .catchall {:try_start_b .. :try_end_b} :catchall_16

    if-nez v6, :cond_b

    :try_start_c
    const-string v6, "application/json"

    invoke-virtual {v5, v6}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v6

    if-nez v6, :cond_b

    const-string v6, "text/plain"

    invoke-virtual {v5, v6}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v6

    if-nez v6, :cond_b

    const-string v6, "mpegurl"

    invoke-virtual {v5, v6}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v6

    if-eqz v6, :cond_d

    :cond_b
    if-eqz v9, :cond_d

    .line 2443
    invoke-virtual {v9, v13}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v6

    if-nez v6, :cond_c

    invoke-virtual {v9, v11}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v6

    if-nez v6, :cond_c

    goto :goto_7

    .line 2444
    :cond_c
    new-instance v0, Ljava/lang/Exception;

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6}, Ljava/lang/StringBuilder;-><init>()V

    const-string v7, "\u4e0b\u8f7d\u5730\u5740\u8fd4\u56de\u7684\u4e0d\u662f\u5a92\u4f53\u6587\u4ef6\uff08"

    invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v6

    invoke-virtual {v6, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    const-string v6, "\uff09"

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-direct {v0, v5}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0

    :cond_d
    :goto_7
    const/16 v5, 0xce

    if-ne v0, v5, :cond_12

    const-string v6, "Content-Range"

    .line 2447
    invoke-virtual {v14, v6}, Ljava/net/HttpURLConnection;->getHeaderField(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v6

    .line 2448
    invoke-static {v6}, Lsilong/gay/MediaDownloadHelper;->parseTotalFromContentRange(Ljava/lang/String;)J

    move-result-wide v27

    const-wide/16 v16, 0x0

    cmp-long v7, v27, v16

    if-lez v7, :cond_e

    move-wide/from16 v1, v27

    .line 2450
    :cond_e
    invoke-static {v6}, Lsilong/gay/MediaDownloadHelper;->parseStartFromContentRange(Ljava/lang/String;)J

    move-result-wide v29
    :try_end_c
    .catchall {:try_start_c .. :try_end_c} :catchall_6

    cmp-long v6, v29, v16

    if-ltz v6, :cond_11

    cmp-long v6, v29, v3

    if-eqz v6, :cond_11

    if-lez v7, :cond_f

    move-wide/from16 v1, v27

    .line 2454
    :cond_f
    :try_start_d
    invoke-virtual {v10}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_10

    invoke-virtual {v10}, Ljava/io/File;->delete()Z

    .line 2455
    :cond_10
    new-instance v0, Ljava/lang/Exception;

    const-string v3, "\u8303\u56f4\u54cd\u5e94\u9519\u4f4d\uff0c\u91cd\u65b0\u4e0b\u8f7d"

    invoke-direct {v0, v3}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_d
    .catchall {:try_start_d .. :try_end_d} :catchall_7

    :catchall_7
    move-exception v0

    move-object v6, v0

    move-object/from16 v5, v18

    move-object v15, v5

    move/from16 v0, v19

    move/from16 v7, v26

    const-wide/16 v3, 0x0

    goto/16 :goto_16

    :cond_11
    const-wide/16 v6, 0x0

    move-wide/from16 v36, v1

    move-wide v1, v3

    move-wide/from16 v3, v36

    goto :goto_a

    :cond_12
    const-wide/16 v6, 0x0

    cmp-long v15, v3, v6

    if-lez v15, :cond_13

    .line 2459
    :try_start_e
    invoke-virtual {v10}, Ljava/io/File;->exists()Z

    move-result v6

    if-eqz v6, :cond_13

    invoke-virtual {v10}, Ljava/io/File;->delete()Z
    :try_end_e
    .catchall {:try_start_e .. :try_end_e} :catchall_6

    .line 2462
    :cond_13
    :try_start_f
    invoke-virtual {v14}, Ljava/net/HttpURLConnection;->getContentLengthLong()J

    move-result-wide v3
    :try_end_f
    .catchall {:try_start_f .. :try_end_f} :catchall_8

    goto :goto_8

    :catchall_8
    const-wide/16 v3, -0x1

    :goto_8
    const-wide/16 v6, 0x0

    cmp-long v15, v3, v6

    if-lez v15, :cond_14

    goto :goto_9

    :cond_14
    move-wide v3, v1

    :goto_9
    move-wide v1, v6

    .line 2465
    :goto_a
    :try_start_10
    invoke-virtual {v14}, Ljava/net/HttpURLConnection;->getInputStream()Ljava/io/InputStream;

    move-result-object v15
    :try_end_10
    .catchall {:try_start_10 .. :try_end_10} :catchall_15

    .line 2466
    :try_start_11
    new-instance v5, Ljava/io/FileOutputStream;

    cmp-long v27, v1, v6

    if-lez v27, :cond_15

    const/16 v6, 0xce

    if-ne v0, v6, :cond_15

    move/from16 v0, v24

    goto :goto_b

    :cond_15
    const/4 v0, 0x0

    :goto_b
    invoke-direct {v5, v10, v0}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;Z)V
    :try_end_11
    .catchall {:try_start_11 .. :try_end_11} :catchall_14

    const/high16 v0, 0x10000

    :try_start_12
    new-array v7, v0, [B

    const-wide/16 v27, 0x0

    .line 2469
    :goto_c
    invoke-virtual {v15, v7}, Ljava/io/InputStream;->read([B)I

    move-result v0
    :try_end_12
    .catchall {:try_start_12 .. :try_end_12} :catchall_13

    if-lez v0, :cond_18

    const/4 v6, 0x0

    .line 2470
    :try_start_13
    invoke-virtual {v5, v7, v6, v0}, Ljava/io/FileOutputStream;->write([BII)V
    :try_end_13
    .catchall {:try_start_13 .. :try_end_13} :catchall_c

    move-object/from16 v20, v5

    int-to-long v5, v0

    add-long v29, v1, v5

    .line 2471
    :try_start_14
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v31
    :try_end_14
    .catchall {:try_start_14 .. :try_end_14} :catchall_b

    sub-long v0, v31, v27

    const-wide/16 v5, 0x28a

    cmp-long v0, v0, v5

    if-lez v0, :cond_17

    const-wide/16 v1, 0x0

    cmp-long v0, v3, v1

    if-lez v0, :cond_16

    const-wide/16 v0, 0x64

    mul-long v0, v0, v29

    .line 2474
    :try_start_15
    div-long/2addr v0, v3

    const-wide/16 v5, 0x63

    invoke-static {v5, v6, v0, v1}, Ljava/lang/Math;->min(JJ)J

    move-result-wide v0
    :try_end_15
    .catchall {:try_start_15 .. :try_end_15} :catchall_9

    long-to-int v0, v0

    goto :goto_d

    :catchall_9
    move-exception v0

    move-object v6, v0

    move-wide v1, v3

    move/from16 v0, v19

    move-object/from16 v5, v20

    move/from16 v7, v26

    move-wide/from16 v3, v29

    goto/16 :goto_16

    :cond_16
    const/4 v0, 0x0

    :goto_d
    const/16 v5, 0x64

    const/16 v27, 0x0

    move-object/from16 v1, p0

    move-object/from16 v2, p3

    move-wide/from16 v33, v3

    move v3, v0

    move v4, v5

    move-object/from16 v0, v23

    move-object/from16 v35, v25

    move-wide/from16 v5, v29

    move-object/from16 v25, v7

    move/from16 v23, v26

    move/from16 v7, v27

    .line 2475
    :try_start_16
    invoke-static/range {v1 .. v7}, Lsilong/gay/MediaDownloadHelper;->updateHlsNotification(Landroid/content/Context;Ljava/lang/String;IIJZ)V
    :try_end_16
    .catchall {:try_start_16 .. :try_end_16} :catchall_a

    move-wide/from16 v27, v31

    goto :goto_e

    :catchall_a
    move-exception v0

    goto :goto_f

    :cond_17
    move-wide/from16 v33, v3

    move-object/from16 v0, v23

    move-object/from16 v35, v25

    move/from16 v23, v26

    move-object/from16 v25, v7

    :goto_e
    move-object/from16 v5, v20

    move/from16 v26, v23

    move-object/from16 v7, v25

    move-wide/from16 v1, v29

    move-wide/from16 v3, v33

    move-object/from16 v25, v35

    move-object/from16 v23, v0

    goto :goto_c

    :catchall_b
    move-exception v0

    move-wide/from16 v33, v3

    move/from16 v23, v26

    :goto_f
    move-object v6, v0

    move/from16 v0, v19

    move-object/from16 v5, v20

    move/from16 v7, v23

    move-wide/from16 v3, v29

    goto :goto_10

    :catchall_c
    move-exception v0

    move-wide/from16 v33, v3

    move-object/from16 v20, v5

    move/from16 v23, v26

    move-object v6, v0

    move-wide v3, v1

    move/from16 v0, v19

    move/from16 v7, v23

    :goto_10
    move-wide/from16 v1, v33

    goto/16 :goto_16

    :cond_18
    move-wide/from16 v33, v3

    move-object/from16 v20, v5

    move-object/from16 v0, v23

    move-object/from16 v35, v25

    move/from16 v23, v26

    .line 2478
    :try_start_17
    invoke-virtual/range {v20 .. v20}, Ljava/io/FileOutputStream;->flush()V

    invoke-virtual/range {v20 .. v20}, Ljava/io/FileOutputStream;->close()V
    :try_end_17
    .catchall {:try_start_17 .. :try_end_17} :catchall_12

    .line 2479
    :try_start_18
    invoke-virtual {v15}, Ljava/io/InputStream;->close()V
    :try_end_18
    .catchall {:try_start_18 .. :try_end_18} :catchall_11

    move-wide/from16 v3, v33

    const-wide/16 v5, 0x0

    cmp-long v7, v3, v5

    if-lez v7, :cond_1b

    cmp-long v5, v1, v3

    if-gez v5, :cond_1b

    add-int/lit8 v7, v23, 0x1

    const/4 v5, 0x4

    if-ge v7, v5, :cond_1a

    int-to-long v5, v7

    mul-long v5, v5, v21

    .line 2484
    :try_start_19
    invoke-static {v5, v6}, Ljava/lang/Thread;->sleep(J)V
    :try_end_19
    .catchall {:try_start_19 .. :try_end_19} :catchall_d

    :catchall_d
    if-eqz v14, :cond_19

    .line 2498
    :try_start_1a
    invoke-virtual {v14}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_1a
    .catchall {:try_start_1a .. :try_end_1a} :catchall_e

    :catchall_e
    :cond_19
    move-object/from16 v8, p0

    move/from16 v0, v19

    move-wide/from16 v36, v1

    move-wide v1, v3

    move-wide/from16 v3, v36

    goto/16 :goto_0

    .line 2483
    :cond_1a
    :try_start_1b
    new-instance v5, Ljava/lang/Exception;

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v6, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v6

    invoke-virtual {v6, v1, v2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v6

    move-object/from16 v15, v35

    invoke-virtual {v6, v15}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v6

    invoke-virtual {v6, v3, v4}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v6

    invoke-virtual {v6, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v5, v0}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v5
    :try_end_1b
    .catchall {:try_start_1b .. :try_end_1b} :catchall_f

    :catchall_f
    move-exception v0

    move-object v6, v0

    move-object/from16 v5, v18

    move-object v15, v5

    move/from16 v0, v19

    goto :goto_14

    :cond_1b
    move-object/from16 v15, v35

    if-eqz v14, :cond_1c

    .line 2498
    :try_start_1c
    invoke-virtual {v14}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_1c
    .catchall {:try_start_1c .. :try_end_1c} :catchall_10

    :catchall_10
    :cond_1c
    move-wide v1, v3

    move-object v5, v15

    goto/16 :goto_1a

    :catchall_11
    move-exception v0

    move-wide/from16 v3, v33

    goto :goto_11

    :catchall_12
    move-exception v0

    move-wide/from16 v3, v33

    move-object v6, v0

    move/from16 v0, v19

    move-object/from16 v5, v20

    goto :goto_13

    :catchall_13
    move-exception v0

    move-object/from16 v20, v5

    move/from16 v23, v26

    move-object v6, v0

    goto :goto_12

    :catchall_14
    move-exception v0

    move/from16 v23, v26

    :goto_11
    move-object v6, v0

    move-object/from16 v5, v18

    goto :goto_12

    :catchall_15
    move-exception v0

    move/from16 v23, v26

    move-object v6, v0

    move-object/from16 v5, v18

    move-object v15, v5

    :goto_12
    move/from16 v0, v19

    :goto_13
    move/from16 v7, v23

    :goto_14
    move-wide/from16 v36, v1

    move-wide v1, v3

    move-wide/from16 v3, v36

    goto :goto_16

    :cond_1d
    move/from16 v23, v26

    .line 2440
    :try_start_1d
    new-instance v5, Ljava/lang/Exception;

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v6, v15}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v6

    invoke-virtual {v6, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v5, v0}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v5

    :catchall_16
    move-exception v0

    move/from16 v23, v26

    :goto_15
    move-object v6, v0

    move-object/from16 v5, v18

    move-object v15, v5

    move/from16 v0, v19

    move/from16 v7, v23

    goto :goto_16

    :cond_1e
    move/from16 v23, v26

    .line 2437
    new-instance v0, Ljava/lang/Exception;

    invoke-direct {v0, v5}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_1d
    .catchall {:try_start_1d .. :try_end_1d} :catchall_17

    :catchall_17
    move-exception v0

    goto :goto_15

    .line 2489
    :goto_16
    :try_start_1e
    invoke-virtual {v6}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v11

    if-nez v11, :cond_1f

    invoke-virtual {v6}, Ljava/lang/Throwable;->toString()Ljava/lang/String;

    move-result-object v11

    goto :goto_17

    :cond_1f
    invoke-virtual {v6}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v11

    :goto_17
    const-string v12, "HTTP 5"

    .line 2490
    invoke-virtual {v11, v12}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v12

    if-nez v12, :cond_21

    const-string v12, "\u8303\u56f4\u54cd\u5e94\u9519\u4f4d"

    invoke-virtual {v11, v12}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v12

    if-nez v12, :cond_21

    const-string v12, "unexpected end"

    invoke-virtual {v11, v12}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v12

    if-nez v12, :cond_21

    const-string v12, "connection reset"

    .line 2491
    invoke-virtual {v11, v12}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v12

    if-nez v12, :cond_21

    const-string v12, "\u8fde\u63a5\u63d0\u524d\u7ed3\u675f"

    invoke-virtual {v11, v12}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v12

    if-nez v12, :cond_21

    const-string v12, "timeout"

    invoke-virtual {v11, v12}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v11
    :try_end_1e
    .catchall {:try_start_1e .. :try_end_1e} :catchall_1c

    if-eqz v11, :cond_20

    goto :goto_18

    :cond_20
    const/4 v11, 0x0

    goto :goto_19

    :cond_21
    :goto_18
    move/from16 v11, v24

    :goto_19
    add-int/lit8 v7, v7, 0x1

    if-eqz v11, :cond_25

    const/4 v11, 0x4

    if-ge v7, v11, :cond_25

    int-to-long v11, v7

    mul-long v11, v11, v21

    .line 2494
    :try_start_1f
    invoke-static {v11, v12}, Ljava/lang/Thread;->sleep(J)V
    :try_end_1f
    .catchall {:try_start_1f .. :try_end_1f} :catchall_18

    :catchall_18
    if-eqz v5, :cond_22

    .line 2496
    :try_start_20
    invoke-virtual {v5}, Ljava/io/FileOutputStream;->close()V
    :try_end_20
    .catchall {:try_start_20 .. :try_end_20} :catchall_19

    :catchall_19
    :cond_22
    if-eqz v15, :cond_23

    .line 2497
    :try_start_21
    invoke-virtual {v15}, Ljava/io/InputStream;->close()V
    :try_end_21
    .catchall {:try_start_21 .. :try_end_21} :catchall_1a

    :catchall_1a
    :cond_23
    if-eqz v14, :cond_24

    .line 2498
    :try_start_22
    invoke-virtual {v14}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_22
    .catchall {:try_start_22 .. :try_end_22} :catchall_1b

    :catchall_1b
    :cond_24
    move-object/from16 v8, p0

    goto/16 :goto_0

    .line 2493
    :cond_25
    :try_start_23
    throw v6
    :try_end_23
    .catchall {:try_start_23 .. :try_end_23} :catchall_1c

    :catchall_1c
    move-exception v0

    if-eqz v5, :cond_26

    .line 2496
    :try_start_24
    invoke-virtual {v5}, Ljava/io/FileOutputStream;->close()V
    :try_end_24
    .catchall {:try_start_24 .. :try_end_24} :catchall_1d

    :catchall_1d
    :cond_26
    if-eqz v15, :cond_27

    .line 2497
    :try_start_25
    invoke-virtual {v15}, Ljava/io/InputStream;->close()V
    :try_end_25
    .catchall {:try_start_25 .. :try_end_25} :catchall_1e

    :catchall_1e
    :cond_27
    if-eqz v14, :cond_28

    .line 2498
    :try_start_26
    invoke-virtual {v14}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_26
    .catchall {:try_start_26 .. :try_end_26} :catchall_1f

    .line 2499
    :catchall_1f
    :cond_28
    :try_start_27
    throw v0

    :cond_29
    move-object v0, v5

    move-object v5, v6

    .line 2501
    :goto_1a
    invoke-virtual {v10}, Ljava/io/File;->isFile()Z

    move-result v3

    if-eqz v3, :cond_2a

    invoke-virtual {v10}, Ljava/io/File;->length()J

    move-result-wide v6

    move-wide v14, v6

    const-wide/16 v3, 0x0

    goto :goto_1b

    :cond_2a
    const-wide/16 v3, 0x0

    const-wide/16 v14, 0x0

    :goto_1b
    cmp-long v6, v14, v3

    if-lez v6, :cond_34

    cmp-long v3, v1, v3

    if-lez v3, :cond_2c

    cmp-long v3, v14, v1

    if-ltz v3, :cond_2b

    goto :goto_1c

    .line 2503
    :cond_2b
    new-instance v3, Ljava/lang/Exception;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v4, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4, v14, v15}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4, v1, v2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v3, v0}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v3

    :cond_2c
    :goto_1c
    if-eqz v9, :cond_2f

    .line 2504
    invoke-virtual {v9, v13}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_2d

    invoke-virtual {v9, v11}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_2f

    :cond_2d
    invoke-static {v10}, Lsilong/gay/MediaDownloadHelper;->looksLikeMediaFile(Ljava/io/File;)Z

    move-result v0

    if-eqz v0, :cond_2e

    goto :goto_1d

    .line 2505
    :cond_2e
    new-instance v0, Ljava/lang/Exception;

    const-string v1, "\u6587\u4ef6\u5185\u5bb9\u65e0\u6548\uff08\u4e0b\u8f7d\u5230\u7684\u4e0d\u662f\u53ef\u64ad\u653e\u5a92\u4f53\uff0c\u53ef\u80fd\u662f\u5931\u6548\u6216\u9519\u8bef\u9875\u9762\uff09"

    invoke-direct {v0, v1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0

    :cond_2f
    :goto_1d
    if-eqz v9, :cond_31

    .line 2507
    invoke-virtual {v9, v13}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_31

    invoke-static {v10}, Lsilong/gay/MediaDownloadHelper;->isAudioOnlyMediaFile(Ljava/io/File;)Z

    move-result v0

    if-nez v0, :cond_30

    goto :goto_1e

    .line 2508
    :cond_30
    new-instance v0, Ljava/lang/Exception;

    const-string v1, "\u4e0b\u8f7d\u5230\u7684\u6587\u4ef6\u53ea\u6709\u97f3\u9891\u8f68\u3001\u6ca1\u6709\u753b\u9762\uff0c\u5df2\u963b\u6b62\u4fdd\u5b58\u65e0\u6548\u89c6\u9891"

    invoke-direct {v0, v1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0

    :cond_31
    :goto_1e
    move-object/from16 v8, p0

    move-object/from16 v1, p3

    .line 2510
    invoke-static {v8, v1, v9}, Lsilong/gay/MediaDownloadHelper;->openPublicOut(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/SilongDownloadStore$SaveOut;

    move-result-object v11
    :try_end_27
    .catchall {:try_start_27 .. :try_end_27} :catchall_25

    .line 2511
    :try_start_28
    new-instance v1, Ljava/io/FileInputStream;

    invoke-direct {v1, v10}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V
    :try_end_28
    .catchall {:try_start_28 .. :try_end_28} :catchall_24

    const/high16 v0, 0x10000

    :try_start_29
    new-array v0, v0, [B

    .line 2514
    :goto_1f
    invoke-virtual {v1, v0}, Ljava/io/InputStream;->read([B)I

    move-result v2

    if-lez v2, :cond_32

    iget-object v3, v11, Lsilong/gay/SilongDownloadStore$SaveOut;->stream:Ljava/io/OutputStream;

    const/4 v4, 0x0

    invoke-virtual {v3, v0, v4, v2}, Ljava/io/OutputStream;->write([BII)V
    :try_end_29
    .catchall {:try_start_29 .. :try_end_29} :catchall_22

    goto :goto_1f

    .line 2515
    :cond_32
    :try_start_2a
    invoke-virtual {v1}, Ljava/io/InputStream;->close()V
    :try_end_2a
    .catchall {:try_start_2a .. :try_end_2a} :catchall_20

    .line 2516
    :catchall_20
    :try_start_2b
    invoke-virtual {v11}, Lsilong/gay/SilongDownloadStore$SaveOut;->commit()V

    .line 2517
    iget-object v0, v11, Lsilong/gay/SilongDownloadStore$SaveOut;->path:Ljava/lang/String;

    iget-object v12, v11, Lsilong/gay/SilongDownloadStore$SaveOut;->name:Ljava/lang/String;

    .line 2518
    invoke-static {v12, v9}, Lsilong/gay/MediaDownloadHelper;->mimeByName(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v27

    const/16 v3, 0x64

    const/16 v4, 0x64

    const/4 v7, 0x1

    move-object/from16 v1, p0

    move-object v2, v12

    move-wide v5, v14

    .line 2519
    invoke-static/range {v1 .. v7}, Lsilong/gay/MediaDownloadHelper;->updateHlsNotification(Landroid/content/Context;Ljava/lang/String;IIJZ)V

    .line 2520
    invoke-static/range {p0 .. p0}, Lsilong/gay/SilongDownloadStore;->getSaveFolderLabel(Landroid/content/Context;)Ljava/lang/String;

    move-result-object v28

    .line 2521
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v1

    sub-long v1, v1, p8

    const-wide/16 v3, 0x1

    invoke-static {v3, v4, v1, v2}, Ljava/lang/Math;->max(JJ)J

    move-result-wide v1

    .line 2522
    invoke-static {v14, v15, v1, v2}, Lsilong/gay/MediaDownloadHelper;->humanSpeed(JJ)Ljava/lang/String;

    move-result-object v31

    .line 2524
    new-instance v1, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda6;

    move-object/from16 v23, v1

    move-object/from16 v24, p1

    move-object/from16 v25, v0

    move-object/from16 v26, v12

    move-wide/from16 v29, v14

    invoke-direct/range {v23 .. v31}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda6;-><init>(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;JLjava/lang/String;)V

    invoke-virtual {v8, v1}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V
    :try_end_2b
    .catchall {:try_start_2b .. :try_end_2b} :catchall_24

    .line 2533
    :try_start_2c
    invoke-virtual {v10}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_33

    invoke-virtual {v10}, Ljava/io/File;->delete()Z
    :try_end_2c
    .catchall {:try_start_2c .. :try_end_2c} :catchall_21

    :catchall_21
    :cond_33
    return-object v11

    :catchall_22
    move-exception v0

    .line 2515
    :try_start_2d
    invoke-virtual {v1}, Ljava/io/InputStream;->close()V
    :try_end_2d
    .catchall {:try_start_2d .. :try_end_2d} :catchall_23

    :catchall_23
    :try_start_2e
    throw v0
    :try_end_2e
    .catchall {:try_start_2e .. :try_end_2e} :catchall_24

    :catchall_24
    move-exception v0

    move-object/from16 v18, v11

    goto :goto_20

    .line 2502
    :cond_34
    :try_start_2f
    new-instance v0, Ljava/lang/Exception;

    const-string v1, "\u4e0b\u8f7d\u5185\u5bb9\u4e3a\u7a7a"

    invoke-direct {v0, v1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_2f
    .catchall {:try_start_2f .. :try_end_2f} :catchall_25

    :catchall_25
    move-exception v0

    :goto_20
    if-eqz v18, :cond_35

    .line 2530
    :try_start_30
    invoke-virtual/range {v18 .. v18}, Lsilong/gay/SilongDownloadStore$SaveOut;->abort()V

    .line 2531
    :cond_35
    throw v0
    :try_end_30
    .catchall {:try_start_30 .. :try_end_30} :catchall_26

    :catchall_26
    move-exception v0

    .line 2533
    :try_start_31
    invoke-virtual {v10}, Ljava/io/File;->exists()Z

    move-result v1

    if-eqz v1, :cond_36

    invoke-virtual {v10}, Ljava/io/File;->delete()Z
    :try_end_31
    .catchall {:try_start_31 .. :try_end_31} :catchall_27

    .line 2534
    :catchall_27
    :cond_36
    throw v0
.end method

.method private static dp(Landroid/content/Context;I)I
    .locals 0

    int-to-float p1, p1

    .line 239
    invoke-virtual {p0}, Landroid/content/Context;->getResources()Landroid/content/res/Resources;

    move-result-object p0

    invoke-virtual {p0}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;

    move-result-object p0

    iget p0, p0, Landroid/util/DisplayMetrics;->density:F

    mul-float/2addr p1, p0

    const/high16 p0, 0x3f000000    # 0.5f

    add-float/2addr p1, p0

    float-to-int p0, p1

    return p0
.end method

.method private static enqueueResolvedTwitter(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z
    .locals 17

    move-object/from16 v0, p0

    move-object/from16 v1, p2

    move-object/from16 v2, p3

    move-object/from16 v6, p4

    .line 1235
    :try_start_0
    invoke-static {}, Lsilong/gay/MediaDownloadHelper;->defaultUserAgent()Ljava/lang/String;

    move-result-object v3

    .line 1236
    invoke-static/range {p3 .. p4}, Lsilong/gay/TwitterMediaResolver;->resolve(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object v4

    .line 1238
    iget-object v5, v4, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {v5}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v5

    const/4 v7, 0x0

    :goto_0
    invoke-interface {v5}, Ljava/util/Iterator;->hasNext()Z

    move-result v9
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    const-string v10, "twitter_"

    const-string v11, ".mp4"

    const-string v12, "twitter_resolved"

    const-string v13, "video"

    const/4 v14, 0x1

    const-string v15, ""

    if-eqz v9, :cond_6

    :try_start_1
    invoke-interface {v5}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v9

    check-cast v9, Ljava/lang/String;

    add-int/lit8 v16, v7, 0x1

    const/4 v8, 0x6

    if-lt v7, v8, :cond_0

    goto/16 :goto_4

    .line 1240
    :cond_0
    invoke-static {v9}, Lsilong/gay/MediaDownloadHelper;->cookieFor(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v7

    .line 1241
    invoke-static {v9, v6, v7, v3}, Lsilong/gay/MediaDownloadHelper;->validateDirectVideoUrl(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z

    move-result v8

    if-nez v8, :cond_1

    move/from16 v7, v16

    goto :goto_0

    .line 1242
    :cond_1
    new-instance v5, Lsilong/gay/MediaDownloadHelper$MediaItem;

    invoke-direct {v5}, Lsilong/gay/MediaDownloadHelper$MediaItem;-><init>()V

    .line 1243
    iput-object v9, v5, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    iput-object v13, v5, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    const-string v3, "video/mp4"

    iput-object v3, v5, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    .line 1244
    iput-object v6, v5, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    if-eqz v1, :cond_2

    iget-object v3, v1, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    goto :goto_1

    :cond_2
    move-object v3, v15

    :goto_1
    iput-object v3, v5, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    if-eqz v1, :cond_3

    .line 1245
    iget-object v15, v1, Lsilong/gay/MediaDownloadHelper$MediaItem;->pageTitle:Ljava/lang/String;

    :cond_3
    iput-object v15, v5, Lsilong/gay/MediaDownloadHelper$MediaItem;->pageTitle:Ljava/lang/String;

    if-eqz v1, :cond_4

    .line 1246
    iget-object v1, v1, Lsilong/gay/MediaDownloadHelper$MediaItem;->poster:Ljava/lang/String;

    goto :goto_2

    :cond_4
    iget-object v1, v4, Lsilong/gay/TwitterMediaResolver$Resolved;->poster:Ljava/lang/String;

    :goto_2
    iput-object v1, v5, Lsilong/gay/MediaDownloadHelper$MediaItem;->poster:Ljava/lang/String;

    .line 1247
    iput-object v12, v5, Lsilong/gay/MediaDownloadHelper$MediaItem;->source:Ljava/lang/String;

    .line 1248
    iget-object v1, v5, Lsilong/gay/MediaDownloadHelper$MediaItem;->candidates:Ljava/util/List;

    invoke-interface {v1, v9}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 1249
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-static/range {p6 .. p6}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_5

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v3, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    goto :goto_3

    :cond_5
    invoke-static/range {p6 .. p6}, Lsilong/gay/MediaDownloadHelper;->trimExt(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    :goto_3
    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v8

    .line 1250
    new-instance v9, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda15;

    move-object v1, v9

    move-object/from16 v2, p1

    move-object v3, v4

    move-object v4, v5

    move-object v5, v8

    move-object/from16 v6, p4

    invoke-direct/range {v1 .. v7}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda15;-><init>(Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/TwitterMediaResolver$Resolved;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    invoke-virtual {v0, v9}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V

    return v14

    .line 1258
    :cond_6
    :goto_4
    iget-object v3, v4, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    invoke-interface {v3}, Ljava/util/List;->isEmpty()Z

    move-result v3

    if-nez v3, :cond_b

    .line 1259
    new-instance v3, Lsilong/gay/MediaDownloadHelper$MediaItem;

    invoke-direct {v3}, Lsilong/gay/MediaDownloadHelper$MediaItem;-><init>()V

    .line 1260
    iget-object v5, v4, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    const/4 v7, 0x0

    invoke-interface {v5, v7}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Ljava/lang/String;

    iput-object v5, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    iput-object v13, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    const-string v5, "application/vnd.apple.mpegurl"

    iput-object v5, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    .line 1261
    iput-object v6, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    if-eqz v1, :cond_7

    iget-object v5, v1, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    goto :goto_5

    :cond_7
    move-object v5, v15

    :goto_5
    iput-object v5, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    if-eqz v1, :cond_8

    .line 1262
    iget-object v15, v1, Lsilong/gay/MediaDownloadHelper$MediaItem;->pageTitle:Ljava/lang/String;

    :cond_8
    iput-object v15, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->pageTitle:Ljava/lang/String;

    if-eqz v1, :cond_9

    .line 1263
    iget-object v1, v1, Lsilong/gay/MediaDownloadHelper$MediaItem;->poster:Ljava/lang/String;

    goto :goto_6

    :cond_9
    iget-object v1, v4, Lsilong/gay/TwitterMediaResolver$Resolved;->poster:Ljava/lang/String;

    :goto_6
    iput-object v1, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->poster:Ljava/lang/String;

    .line 1264
    iput-object v12, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->source:Ljava/lang/String;

    .line 1265
    iget-object v1, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->candidates:Ljava/util/List;

    iget-object v5, v4, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {v1, v5}, Ljava/util/List;->addAll(Ljava/util/Collection;)Z

    .line 1266
    iget-object v1, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->candidates:Ljava/util/List;

    iget-object v4, v4, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    invoke-interface {v1, v4}, Ljava/util/List;->addAll(Ljava/util/Collection;)Z

    .line 1267
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-static/range {p6 .. p6}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v4

    if-eqz v4, :cond_a

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v4, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    goto :goto_7

    :cond_a
    invoke-static/range {p6 .. p6}, Lsilong/gay/MediaDownloadHelper;->trimExt(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    :goto_7
    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    .line 1268
    new-instance v2, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda16;

    move-object/from16 v4, p1

    invoke-direct {v2, v4, v0, v3, v1}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda16;-><init>(Lsilong/gay/MediaDownloadHelper$Host;Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;)V

    invoke-virtual {v0, v2}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    return v14

    :catchall_0
    move-exception v0

    const-string v1, "SilongMediaDl"

    const-string v2, "enqueueResolvedTwitter"

    .line 1274
    invoke-static {v1, v2, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    :cond_b
    const/4 v1, 0x0

    return v1
.end method

.method public static enqueueSystemDownload(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)J
    .locals 8

    const-string v0, "\u5f00\u59cb\u4fdd\u5b58\u5230\u624b\u673a\u76f8\u518c/\u5b58\u50a8\uff1a"

    const-string v1, "\u4e0b\u8f7d "

    const-string v2, "silong_dl_"

    const-string v3, "\u4e0b\u8f7d\u5931\u8d25\uff1a"

    const/4 v4, 0x1

    :try_start_0
    const-string v5, "download"

    .line 2601
    invoke-virtual {p0, v5}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Landroid/app/DownloadManager;

    if-eqz v5, :cond_7

    .line 2603
    invoke-static {p2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v6

    if-nez v6, :cond_0

    invoke-static {p2}, Lsilong/gay/MediaDownloadHelper;->sanitizeFileName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p2

    goto :goto_0

    :cond_0
    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v6

    invoke-virtual {p2, v6, v7}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    .line 2604
    :goto_0
    new-instance v2, Landroid/app/DownloadManager$Request;

    invoke-static {p1}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v6

    invoke-direct {v2, v6}, Landroid/app/DownloadManager$Request;-><init>(Landroid/net/Uri;)V

    .line 2605
    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v6, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v2, v1}, Landroid/app/DownloadManager$Request;->setTitle(Ljava/lang/CharSequence;)Landroid/app/DownloadManager$Request;

    const-string v1, "\u5df3\u6cf7\u8d44\u6e90\u5e93 \u00b7 \u957f\u6309\u4fdd\u5b58"

    .line 2606
    invoke-virtual {v2, v1}, Landroid/app/DownloadManager$Request;->setDescription(Ljava/lang/CharSequence;)Landroid/app/DownloadManager$Request;

    .line 2607
    invoke-virtual {v2, v4}, Landroid/app/DownloadManager$Request;->setNotificationVisibility(I)Landroid/app/DownloadManager$Request;

    .line 2608
    invoke-virtual {v2, v4}, Landroid/app/DownloadManager$Request;->setAllowedOverMetered(Z)Landroid/app/DownloadManager$Request;

    .line 2609
    invoke-virtual {v2, v4}, Landroid/app/DownloadManager$Request;->setAllowedOverRoaming(Z)Landroid/app/DownloadManager$Request;

    .line 2610
    invoke-static {p3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_1

    invoke-virtual {v2, p3}, Landroid/app/DownloadManager$Request;->setMimeType(Ljava/lang/String;)Landroid/app/DownloadManager$Request;

    .line 2611
    :cond_1
    invoke-static {p4}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_3

    if-nez v1, :cond_2

    :try_start_1
    const-string v1, "Referer"

    invoke-virtual {v2, v1, p4}, Landroid/app/DownloadManager$Request;->addRequestHeader(Ljava/lang/String;Ljava/lang/String;)Landroid/app/DownloadManager$Request;
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    .line 2612
    :catchall_0
    :cond_2
    :try_start_2
    invoke-static {p5}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p4
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_3

    if-nez p4, :cond_3

    :try_start_3
    const-string p4, "Cookie"

    invoke-virtual {v2, p4, p5}, Landroid/app/DownloadManager$Request;->addRequestHeader(Ljava/lang/String;Ljava/lang/String;)Landroid/app/DownloadManager$Request;
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_1

    :catchall_1
    :cond_3
    :try_start_4
    const-string p4, "User-Agent"

    .line 2613
    invoke-static {p6}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p5

    if-eqz p5, :cond_4

    invoke-static {}, Lsilong/gay/MediaDownloadHelper;->defaultUserAgent()Ljava/lang/String;

    move-result-object p6

    :cond_4
    invoke-virtual {v2, p4, p6}, Landroid/app/DownloadManager$Request;->addRequestHeader(Ljava/lang/String;Ljava/lang/String;)Landroid/app/DownloadManager$Request;

    const-string p4, "Accept"

    const-string p5, "*/*"

    .line 2614
    invoke-virtual {v2, p4, p5}, Landroid/app/DownloadManager$Request;->addRequestHeader(Ljava/lang/String;Ljava/lang/String;)Landroid/app/DownloadManager$Request;

    .line 2615
    invoke-static {p0, p2}, Lsilong/gay/MediaDownloadHelper;->uniquePublicDownloadName(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p2

    .line 2616
    sget-object p4, Landroid/os/Environment;->DIRECTORY_DOWNLOADS:Ljava/lang/String;

    invoke-virtual {v2, p4, p2}, Landroid/app/DownloadManager$Request;->setDestinationInExternalPublicDir(Ljava/lang/String;Ljava/lang/String;)Landroid/app/DownloadManager$Request;

    .line 2617
    invoke-virtual {v5, v2}, Landroid/app/DownloadManager;->enqueue(Landroid/app/DownloadManager$Request;)J

    move-result-wide p4
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_3

    const/4 p6, 0x0

    .line 2619
    :try_start_5
    new-instance v1, Lsilong/gay/SilongDownloadStore$Rec;

    invoke-direct {v1}, Lsilong/gay/SilongDownloadStore$Rec;-><init>()V
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_2

    const-string v2, ""

    if-nez p1, :cond_5

    move-object p1, v2

    .line 2620
    :cond_5
    :try_start_6
    iput-object p1, v1, Lsilong/gay/SilongDownloadStore$Rec;->url:Ljava/lang/String;

    iput-object p2, v1, Lsilong/gay/SilongDownloadStore$Rec;->fileName:Ljava/lang/String;

    .line 2621
    invoke-static {p3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p1

    if-eqz p1, :cond_6

    invoke-static {p2, v2}, Lsilong/gay/MediaDownloadHelper;->mimeByName(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p3

    :cond_6
    iput-object p3, v1, Lsilong/gay/SilongDownloadStore$Rec;->mimeType:Ljava/lang/String;

    .line 2622
    iput-wide p4, v1, Lsilong/gay/SilongDownloadStore$Rec;->downloadId:J

    iput p6, v1, Lsilong/gay/SilongDownloadStore$Rec;->progress:I

    iput-boolean p6, v1, Lsilong/gay/SilongDownloadStore$Rec;->completed:Z

    .line 2623
    invoke-static {p0, p2}, Lsilong/gay/SilongDownloadStore;->publicDownloadPath(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    iput-object p1, v1, Lsilong/gay/SilongDownloadStore$Rec;->localPath:Ljava/lang/String;

    .line 2624
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v5

    iput-wide v5, v1, Lsilong/gay/SilongDownloadStore$Rec;->time:J

    .line 2625
    invoke-static {p0, v1}, Lsilong/gay/SilongDownloadStore;->add(Landroid/content/Context;Lsilong/gay/SilongDownloadStore$Rec;)V
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_2

    .line 2627
    :catchall_2
    :try_start_7
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p0, p1, p6}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p1

    invoke-virtual {p1}, Landroid/widget/Toast;->show()V

    return-wide p4

    .line 2602
    :cond_7
    new-instance p1, Ljava/lang/Exception;

    const-string p2, "\u4e0b\u8f7d\u670d\u52a1\u4e0d\u53ef\u7528"

    invoke-direct {p1, p2}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw p1
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_3

    :catchall_3
    move-exception p1

    .line 2630
    :try_start_8
    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p0, p1, v4}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V
    :try_end_8
    .catchall {:try_start_8 .. :try_end_8} :catchall_4

    :catchall_4
    const-wide/16 p0, -0x1

    return-wide p0
.end method

.method private static ensureExt(Ljava/lang/String;Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/lang/String;
    .locals 3

    .line 2763
    sget-object v0, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v0

    const-string v1, ".*\\.(jpg|jpeg|png|gif|webp|bmp|svg|avif|heic|tiff?|mp4|m4v|webm|mkv|mov|avi|flv|wmv|ts|m3u8|mpd|mp3|m4a|aac|ogg|oga|wav|flac|opus|amr|zip|rar|7z|tar|gz|apk|pdf|docx?|xlsx?|pptx?|epub|txt|torrent)$"

    invoke-virtual {v0, v1}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    return-object p0

    :cond_0
    const-string v0, "."

    .line 2764
    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_1

    return-object p0

    .line 2765
    :cond_1
    invoke-static {p1}, Lsilong/gay/MediaDownloadHelper;->resolveMime(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/lang/String;

    move-result-object v1

    invoke-static {v1}, Lsilong/gay/MediaDownloadHelper;->extFromMime(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 2766
    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_2

    iget-object p1, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {p1}, Lsilong/gay/MediaDownloadHelper;->extFromUrl(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 2767
    :cond_2
    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p1

    if-eqz p1, :cond_3

    goto :goto_0

    :cond_3
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    :goto_0
    return-object p0
.end method

.method private static extForDirectVideo(Ljava/lang/String;)Ljava/lang/String;
    .locals 10

    if-nez p0, :cond_0

    const-string p0, ""

    goto :goto_0

    .line 1733
    :cond_0
    sget-object v0, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    :goto_0
    const/16 v0, 0x3f

    .line 1734
    invoke-virtual {p0, v0}, Ljava/lang/String;->indexOf(I)I

    move-result v0

    const/4 v1, 0x0

    if-ltz v0, :cond_1

    invoke-virtual {p0, v1, v0}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    :cond_1
    const/16 v0, 0x23

    .line 1735
    invoke-virtual {p0, v0}, Ljava/lang/String;->indexOf(I)I

    move-result v0

    if-ltz v0, :cond_2

    invoke-virtual {p0, v1, v0}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    :cond_2
    const-string v2, ".mp4"

    const-string v3, ".m4v"

    const-string v4, ".webm"

    const-string v5, ".mov"

    const-string v6, ".mkv"

    const-string v7, ".flv"

    const-string v8, ".avi"

    const-string v9, ".3gp"

    .line 1736
    filled-new-array/range {v2 .. v9}, [Ljava/lang/String;

    move-result-object v0

    :goto_1
    const/16 v2, 0x8

    if-ge v1, v2, :cond_4

    .line 1737
    aget-object v2, v0, v1

    invoke-virtual {p0, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_3

    return-object v2

    :cond_3
    add-int/lit8 v1, v1, 0x1

    goto :goto_1

    :cond_4
    const-string p0, ".mp4"

    return-object p0
.end method

.method private static extFromMime(Ljava/lang/String;)Ljava/lang/String;
    .locals 3

    const-string v0, ""

    if-nez p0, :cond_0

    return-object v0

    .line 2812
    :cond_0
    sget-object v1, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v1}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    const-string v1, "jpeg"

    .line 2813
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_1

    const-string p0, "jpg"

    return-object p0

    :cond_1
    const-string v1, "png"

    .line 2814
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_2

    return-object v1

    :cond_2
    const-string v1, "gif"

    .line 2815
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_3

    return-object v1

    :cond_3
    const-string v1, "webp"

    .line 2816
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_4

    return-object v1

    :cond_4
    const-string v1, "bmp"

    .line 2817
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_5

    return-object v1

    :cond_5
    const-string v1, "svg"

    .line 2818
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_6

    return-object v1

    :cond_6
    const-string v1, "avif"

    .line 2819
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_7

    return-object v1

    :cond_7
    const-string v1, "heic"

    .line 2820
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_8

    return-object v1

    :cond_8
    const-string v1, "mpegurl"

    .line 2821
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_9

    const-string p0, "m3u8"

    return-object p0

    :cond_9
    const-string v1, "mp4"

    .line 2822
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_a

    return-object v1

    :cond_a
    const-string v1, "webm"

    .line 2823
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_b

    return-object v1

    :cond_b
    const-string v1, "quicktime"

    .line 2824
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_c

    const-string p0, "mov"

    return-object p0

    :cond_c
    const-string v1, "matroska"

    .line 2825
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_d

    const-string p0, "mkv"

    return-object p0

    :cond_d
    const-string v1, "mp2t"

    .line 2826
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_e

    const-string p0, "ts"

    return-object p0

    :cond_e
    const-string v1, "mpeg"

    .line 2827
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_f

    const-string v1, "audio"

    invoke-virtual {p0, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_f

    const-string p0, "mp3"

    return-object p0

    :cond_f
    const-string v1, "m4a"

    .line 2828
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-nez v2, :cond_1a

    const-string v2, "mp4a"

    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_10

    goto :goto_0

    :cond_10
    const-string v1, "aac"

    .line 2829
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_11

    return-object v1

    :cond_11
    const-string v1, "ogg"

    .line 2830
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_12

    return-object v1

    :cond_12
    const-string v1, "wav"

    .line 2831
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_13

    return-object v1

    :cond_13
    const-string v1, "flac"

    .line 2832
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_14

    return-object v1

    :cond_14
    const-string v1, "opus"

    .line 2833
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_15

    return-object v1

    :cond_15
    const-string v1, "pdf"

    .line 2834
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_16

    return-object v1

    :cond_16
    const-string v1, "zip"

    .line 2835
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_17

    return-object v1

    :cond_17
    const-string v1, "android.package"

    .line 2836
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_18

    const-string p0, "apk"

    return-object p0

    :cond_18
    const-string v1, "text/plain"

    .line 2837
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_19

    const-string p0, "txt"

    return-object p0

    :cond_19
    return-object v0

    :cond_1a
    :goto_0
    return-object v1
.end method

.method private static extFromUrl(Ljava/lang/String;)Ljava/lang/String;
    .locals 6

    const-string v0, ""

    .line 2875
    :try_start_0
    invoke-static {p0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_0

    return-object v0

    :cond_0
    const/16 v1, 0x3f

    .line 2877
    invoke-virtual {p0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v1

    const/4 v2, 0x0

    const/4 v3, 0x1

    if-ltz v1, :cond_2

    add-int/lit8 v4, v1, 0x1

    .line 2878
    invoke-virtual {p0, v4}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v4

    const-string v5, "(?:^|&)format=([a-zA-Z0-9]{2,5})"

    .line 2879
    invoke-static {v5}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v5

    invoke-virtual {v5, v4}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v4

    .line 2880
    invoke-virtual {v4}, Ljava/util/regex/Matcher;->find()Z

    move-result v5

    if-eqz v5, :cond_1

    invoke-virtual {v4, v3}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object p0

    sget-object v1, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v1}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 2881
    :cond_1
    invoke-virtual {p0, v2, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    :cond_2
    const/16 v1, 0x23

    .line 2883
    invoke-virtual {p0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v1

    if-ltz v1, :cond_3

    invoke-virtual {p0, v2, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    :cond_3
    const-string v1, "magnet:"

    .line 2884
    invoke-virtual {p0, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_4

    const-string p0, "torrent"

    return-object p0

    :cond_4
    const/16 v1, 0x2f

    .line 2885
    invoke-virtual {p0, v1}, Ljava/lang/String;->lastIndexOf(I)I

    move-result v1

    if-ltz v1, :cond_5

    add-int/2addr v1, v3

    .line 2886
    invoke-virtual {p0, v1}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p0

    :cond_5
    const/16 v1, 0x2e

    .line 2887
    invoke-virtual {p0, v1}, Ljava/lang/String;->lastIndexOf(I)I

    move-result v1

    if-lez v1, :cond_6

    .line 2888
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v2

    sub-int/2addr v2, v3

    if-ge v1, v2, :cond_6

    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v2

    sub-int/2addr v2, v1

    const/16 v4, 0x8

    if-gt v2, v4, :cond_6

    add-int/2addr v1, v3

    invoke-virtual {p0, v1}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p0

    sget-object v1, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v1}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    return-object p0

    :catchall_0
    :cond_6
    return-object v0
.end method

.method private static extOf(Ljava/lang/String;)Ljava/lang/String;
    .locals 2

    const-string v0, ""

    if-nez p0, :cond_0

    return-object v0

    :cond_0
    const/16 v1, 0x2e

    .line 2895
    invoke-virtual {p0, v1}, Ljava/lang/String;->lastIndexOf(I)I

    move-result v1

    if-lez v1, :cond_1

    add-int/lit8 v1, v1, 0x1

    .line 2896
    invoke-virtual {p0, v1}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p0

    sget-object v0, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v0

    :cond_1
    return-object v0
.end method

.method static extractTweetId(Ljava/lang/String;)Ljava/lang/String;
    .locals 0

    .line 1213
    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->extractTweetId(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private static fetchBytes(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;ILjava/lang/String;)[B
    .locals 3
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    const-string v0, "HTTP "

    const/4 v1, 0x0

    .line 1803
    :try_start_0
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->openConn(Ljava/lang/String;)Ljava/net/URLConnection;

    move-result-object p0

    .line 1804
    instance-of v2, p0, Ljava/net/HttpURLConnection;

    if-eqz v2, :cond_8

    .line 1805
    check-cast p0, Ljava/net/HttpURLConnection;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_3

    const/4 v2, 0x1

    .line 1806
    :try_start_1
    invoke-virtual {p0, v2}, Ljava/net/HttpURLConnection;->setInstanceFollowRedirects(Z)V

    const/16 v2, 0x3a98

    .line 1807
    invoke-static {p4, v2}, Ljava/lang/Math;->min(II)I

    move-result v2

    invoke-virtual {p0, v2}, Ljava/net/HttpURLConnection;->setConnectTimeout(I)V

    .line 1808
    invoke-virtual {p0, p4}, Ljava/net/HttpURLConnection;->setReadTimeout(I)V

    const-string p4, "User-Agent"

    .line 1809
    invoke-static {p3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_0

    invoke-static {}, Lsilong/gay/MediaDownloadHelper;->defaultUserAgent()Ljava/lang/String;

    move-result-object p3

    :cond_0
    invoke-virtual {p0, p4, p3}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    const-string p3, "Accept"

    const-string p4, "*/*"

    .line 1810
    invoke-virtual {p0, p3, p4}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 1811
    invoke-static {p1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p3

    if-nez p3, :cond_1

    const-string p3, "Referer"

    invoke-virtual {p0, p3, p1}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 1812
    :cond_1
    invoke-static {p2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p1

    if-nez p1, :cond_2

    const-string p1, "Cookie"

    invoke-virtual {p0, p1, p2}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    :cond_2
    if-eqz p5, :cond_3

    const-string p1, "Range"

    .line 1813
    invoke-virtual {p0, p1, p5}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 1814
    :cond_3
    invoke-virtual {p0}, Ljava/net/HttpURLConnection;->getResponseCode()I

    move-result p1

    const/16 p2, 0xc8

    if-lt p1, p2, :cond_7

    const/16 p2, 0x190

    if-ge p1, p2, :cond_7

    .line 1816
    invoke-virtual {p0}, Ljava/net/HttpURLConnection;->getInputStream()Ljava/io/InputStream;

    move-result-object v1

    .line 1817
    new-instance p1, Ljava/io/ByteArrayOutputStream;

    invoke-direct {p1}, Ljava/io/ByteArrayOutputStream;-><init>()V

    const/16 p2, 0x4000

    new-array p2, p2, [B

    .line 1819
    :goto_0
    invoke-virtual {v1, p2}, Ljava/io/InputStream;->read([B)I

    move-result p3

    if-lez p3, :cond_4

    const/4 p4, 0x0

    invoke-virtual {p1, p2, p4, p3}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    goto :goto_0

    .line 1820
    :cond_4
    invoke-virtual {p1}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object p1
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_2

    if-eqz v1, :cond_5

    .line 1822
    :try_start_2
    invoke-virtual {v1}, Ljava/io/InputStream;->close()V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    :catchall_0
    :cond_5
    if-eqz p0, :cond_6

    .line 1823
    :try_start_3
    invoke-virtual {p0}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_1

    :catchall_1
    :cond_6
    return-object p1

    .line 1815
    :cond_7
    :try_start_4
    new-instance p2, Ljava/lang/Exception;

    new-instance p3, Ljava/lang/StringBuilder;

    invoke-direct {p3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p3, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-direct {p2, p1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw p2
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_2

    :catchall_2
    move-exception p1

    goto :goto_1

    .line 1804
    :cond_8
    :try_start_5
    new-instance p0, Ljava/lang/Exception;

    const-string p1, "\u975e HTTP \u8d44\u6e90"

    invoke-direct {p0, p1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw p0
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_3

    :catchall_3
    move-exception p1

    move-object p0, v1

    :goto_1
    if-eqz v1, :cond_9

    .line 1822
    :try_start_6
    invoke-virtual {v1}, Ljava/io/InputStream;->close()V
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_4

    :catchall_4
    :cond_9
    if-eqz p0, :cond_a

    .line 1823
    :try_start_7
    invoke-virtual {p0}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_5

    .line 1824
    :catchall_5
    :cond_a
    throw p1
.end method

.method private static fetchText(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Ljava/lang/String;
    .locals 6
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    const/4 v5, 0x0

    move-object v0, p0

    move-object v1, p1

    move-object v2, p2

    move-object v3, p3

    move v4, p4

    .line 1795
    invoke-static/range {v0 .. v5}, Lsilong/gay/MediaDownloadHelper;->fetchBytes(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;ILjava/lang/String;)[B

    move-result-object p0

    .line 1796
    new-instance p1, Ljava/lang/String;

    sget-object p2, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-direct {p1, p0, p2}, Ljava/lang/String;-><init>([BLjava/nio/charset/Charset;)V

    return-object p1
.end method

.method private static findDirectVideoCandidate(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/lang/String;
    .locals 4

    .line 1719
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 1720
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->collectCandidateUrls(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/util/List;

    move-result-object p0

    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :cond_0
    :goto_0
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_5

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/lang/String;

    .line 1721
    sget-object v2, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v1, v2}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v2

    const-string v3, "http://"

    .line 1722
    invoke-virtual {v2, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_1

    const-string v3, "https://"

    invoke-virtual {v2, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_1

    goto :goto_0

    .line 1723
    :cond_1
    invoke-static {v2}, Lsilong/gay/MediaDownloadHelper;->isImageUrl(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_0

    invoke-static {v2}, Lsilong/gay/MediaDownloadHelper;->isAudioUrl(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_0

    invoke-static {v2}, Lsilong/gay/MediaDownloadHelper;->isHlsUrl(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_2

    goto :goto_0

    :cond_2
    const-string v3, ".m4s"

    .line 1724
    invoke-virtual {v2, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_0

    const-string v3, ".ts"

    invoke-virtual {v2, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_3

    goto :goto_0

    .line 1725
    :cond_3
    invoke-static {v2}, Lsilong/gay/MediaDownloadHelper;->isVideoUrl(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_4

    goto :goto_0

    .line 1726
    :cond_4
    invoke-interface {v0, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_0

    .line 1728
    :cond_5
    invoke-interface {v0}, Ljava/util/List;->isEmpty()Z

    move-result p0

    if-eqz p0, :cond_6

    const-string p0, ""

    return-object p0

    :cond_6
    const-string p0, "video"

    .line 1729
    invoke-static {v0, p0}, Lsilong/gay/MediaDownloadHelper;->pickBest(Ljava/lang/Iterable;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private static findMasterPlaylist(Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)[Ljava/lang/String;
    .locals 11

    const/4 v0, 0x0

    .line 1382
    :try_start_0
    new-instance v1, Ljava/util/LinkedHashSet;

    invoke-direct {v1}, Ljava/util/LinkedHashSet;-><init>()V

    if-eqz p0, :cond_2

    .line 1384
    iget-object v2, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->candidates:Ljava/util/List;

    invoke-interface {v2}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v2

    :cond_0
    :goto_0
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_1

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/lang/String;

    invoke-static {v3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_0

    invoke-virtual {v1, v3}, Ljava/util/LinkedHashSet;->add(Ljava/lang/Object;)Z

    goto :goto_0

    .line 1385
    :cond_1
    iget-object v2, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {v2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-nez v2, :cond_2

    iget-object p0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-virtual {v1, p0}, Ljava/util/LinkedHashSet;->add(Ljava/lang/Object;)Z

    .line 1388
    :cond_2
    invoke-virtual {v1}, Ljava/util/LinkedHashSet;->iterator()Ljava/util/Iterator;

    move-result-object p0

    const-wide/16 v1, -0x1

    const/4 v3, 0x0

    move-object v4, v0

    move-object v5, v4

    :catchall_0
    :goto_1
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v6

    if-eqz v6, :cond_7

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v6

    check-cast v6, Ljava/lang/String;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_2

    .line 1390
    :try_start_1
    sget-object v7, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v6, v7}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v7

    const-string v8, ".m3u8"

    .line 1391
    invoke-virtual {v7, v8}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v8

    if-nez v8, :cond_3

    const-string v8, "m3u8?"

    invoke-virtual {v7, v8}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v7

    if-nez v7, :cond_3

    goto :goto_1

    .line 1392
    :cond_3
    invoke-virtual {v6, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v7
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    if-eqz v7, :cond_4

    goto :goto_1

    :cond_4
    add-int/lit8 v7, v3, 0x1

    const/16 v8, 0xa

    if-lt v3, v8, :cond_5

    goto :goto_2

    :cond_5
    const/16 v3, 0x2ee0

    .line 1394
    :try_start_2
    invoke-static {v6, p2, p3, p4, v3}, Lsilong/gay/MediaDownloadHelper;->fetchText(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v3

    if-eqz v3, :cond_6

    const-string v8, "#EXT-X-STREAM-INF"

    .line 1395
    invoke-virtual {v3, v8}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v8

    if-eqz v8, :cond_6

    .line 1396
    invoke-static {v3}, Lsilong/gay/MediaDownloadHelper;->maxHlsBandwidth(Ljava/lang/String;)J

    move-result-wide v8
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    cmp-long v10, v8, v1

    if-lez v10, :cond_6

    move-object v5, v3

    move-object v4, v6

    move-wide v1, v8

    :catchall_1
    :cond_6
    move v3, v7

    goto :goto_1

    :cond_7
    :goto_2
    if-nez v4, :cond_8

    goto :goto_3

    .line 1401
    :cond_8
    :try_start_3
    filled-new-array {v4, v5}, [Ljava/lang/String;

    move-result-object v0
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_2

    :catchall_2
    :goto_3
    return-object v0
.end method

.method public static getOverlayMode(Landroid/content/Context;)Ljava/lang/String;
    .locals 0

    .line 200
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->isAttachButtonsEnabled(Landroid/content/Context;)Z

    move-result p0

    if-eqz p0, :cond_0

    const-string p0, "buttons"

    goto :goto_0

    :cond_0
    const-string p0, "reader"

    :goto_0
    return-object p0
.end method

.method public static getThreadCount(Landroid/content/Context;)I
    .locals 3

    const/4 v0, 0x6

    .line 1973
    :try_start_0
    invoke-virtual {p0}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object p0

    const-string v1, "silong_download_engine"

    const/4 v2, 0x0

    invoke-virtual {p0, v1, v2}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    const-string v1, "mt_threads"

    invoke-interface {p0, v1, v0}, Landroid/content/SharedPreferences;->getInt(Ljava/lang/String;I)I

    move-result p0

    const/16 v1, 0xc

    .line 1974
    invoke-static {v1, p0}, Ljava/lang/Math;->min(II)I

    move-result p0

    const/4 v1, 0x2

    invoke-static {v1, p0}, Ljava/lang/Math;->max(II)I

    move-result p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    return p0

    :catchall_0
    return v0
.end method

.method private static guessTypeFromUrl(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    .locals 2

    const-string v0, ""

    if-nez p0, :cond_0

    move-object p0, v0

    goto :goto_0

    .line 2921
    :cond_0
    sget-object v1, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v1}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    :goto_0
    if-nez p1, :cond_1

    goto :goto_1

    .line 2922
    :cond_1
    sget-object v0, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p1, v0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v0

    :goto_1
    const-string p1, "magnet:"

    .line 2923
    invoke-virtual {p0, p1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p1

    if-nez p1, :cond_9

    const-string p1, ".*\\.torrent(\\?.*)?$"

    invoke-virtual {p0, p1}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_2

    goto :goto_5

    :cond_2
    const-string p1, "image/"

    .line 2924
    invoke-virtual {v0, p1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p1

    if-nez p1, :cond_8

    const-string p1, "data:image/"

    invoke-virtual {p0, p1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p1

    if-nez p1, :cond_8

    const-string p1, ".*\\.(jpg|jpeg|png|gif|webp|bmp|svg|avif|heic|tiff?)(\\?.*)?$"

    invoke-virtual {p0, p1}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_3

    goto :goto_4

    :cond_3
    const-string p1, "video/"

    .line 2925
    invoke-virtual {v0, p1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p1

    if-nez p1, :cond_7

    const-string p1, "mpegurl"

    invoke-virtual {v0, p1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p1

    if-nez p1, :cond_7

    const-string p1, "data:video/"

    invoke-virtual {p0, p1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p1

    if-nez p1, :cond_7

    const-string p1, ".*\\.(mp4|m4v|webm|mkv|mov|avi|flv|wmv|ts|m3u8|mpd|3gp)(\\?.*)?$"

    invoke-virtual {p0, p1}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_4

    goto :goto_3

    :cond_4
    const-string p1, "audio/"

    .line 2926
    invoke-virtual {v0, p1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p1

    if-nez p1, :cond_6

    const-string p1, "data:audio/"

    invoke-virtual {p0, p1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p1

    if-nez p1, :cond_6

    const-string p1, ".*\\.(mp3|m4a|aac|ogg|oga|wav|flac|opus|amr)(\\?.*)?$"

    invoke-virtual {p0, p1}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result p0

    if-eqz p0, :cond_5

    goto :goto_2

    :cond_5
    const-string p0, "file"

    return-object p0

    :cond_6
    :goto_2
    const-string p0, "audio"

    return-object p0

    :cond_7
    :goto_3
    const-string p0, "video"

    return-object p0

    :cond_8
    :goto_4
    const-string p0, "image"

    return-object p0

    :cond_9
    :goto_5
    const-string p0, "magnet"

    return-object p0
.end method

.method private static handleDownloadStart(Landroid/webkit/WebView;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;J)V
    .locals 2

    const-string p2, ");}else{SilongMediaProbe.onMediaLongPress(JSON.stringify({url:"

    const-string p5, "(function(){try{if(window.__slMediaFetch){window.__slMediaFetch("

    .line 564
    :try_start_0
    invoke-static {p1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p6

    if-eqz p6, :cond_0

    return-void

    :cond_0
    sget-object p6, Lsilong/gay/MediaDownloadHelper;->ATTACHED:Ljava/util/WeakHashMap;

    .line 566
    monitor-enter p6
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    :try_start_1
    invoke-virtual {p6, p0}, Ljava/util/WeakHashMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lsilong/gay/MediaDownloadHelper$AttachInfo;

    monitor-exit p6
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    if-nez v0, :cond_1

    return-void

    .line 568
    :cond_1
    :try_start_2
    iget-object p6, v0, Lsilong/gay/MediaDownloadHelper$AttachInfo;->actRef:Ljava/lang/ref/WeakReference;

    invoke-virtual {p6}, Ljava/lang/ref/WeakReference;->get()Ljava/lang/Object;

    move-result-object p6

    check-cast p6, Landroid/app/Activity;

    if-nez p6, :cond_2

    return-void

    :cond_2
    const-string v1, "blob:"

    .line 570
    invoke-virtual {p1, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_6

    const-string v1, "data:"

    invoke-virtual {p1, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_3

    goto :goto_1

    .line 576
    :cond_3
    new-instance p2, Lsilong/gay/MediaDownloadHelper$MediaItem;

    invoke-direct {p2}, Lsilong/gay/MediaDownloadHelper$MediaItem;-><init>()V

    .line 577
    iput-object p1, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    .line 578
    invoke-static {p1, p4}, Lsilong/gay/MediaDownloadHelper;->guessTypeFromUrl(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    iput-object p1, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    if-nez p4, :cond_4

    const-string p4, ""

    .line 579
    :cond_4
    iput-object p4, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    .line 580
    invoke-static {p3}, Lsilong/gay/MediaDownloadHelper;->parseContentDispositionName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    iput-object p1, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    .line 581
    invoke-virtual {p0}, Landroid/webkit/WebView;->getUrl()Ljava/lang/String;

    move-result-object p1

    if-nez p1, :cond_5

    const-string p1, ""

    goto :goto_0

    :cond_5
    invoke-virtual {p0}, Landroid/webkit/WebView;->getUrl()Ljava/lang/String;

    move-result-object p1

    :goto_0
    iput-object p1, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    const-string p1, "\u9875\u9762\u4e0b\u8f7d\u94fe\u63a5"

    .line 582
    iput-object p1, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->source:Ljava/lang/String;

    .line 583
    new-instance p1, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda26;

    invoke-direct {p1, p6, v0, p0, p2}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda26;-><init>(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$AttachInfo;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;)V

    invoke-virtual {p6, p1}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V

    goto/16 :goto_3

    .line 571
    :cond_6
    :goto_1
    invoke-static {p3}, Lsilong/gay/MediaDownloadHelper;->parseContentDispositionName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p3

    .line 572
    new-instance p6, Ljava/lang/StringBuilder;

    invoke-direct {p6, p5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {p1}, Lsilong/gay/MediaDownloadHelper;->jsQuote(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p5

    invoke-virtual {p6, p5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p5

    const-string p6, ","

    invoke-virtual {p5, p6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p5

    if-nez p3, :cond_7

    const-string p3, ""

    :cond_7
    invoke-static {p3}, Lsilong/gay/MediaDownloadHelper;->jsQuote(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p3

    invoke-virtual {p5, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    const-string p5, ","

    invoke-virtual {p3, p5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    if-nez p4, :cond_8

    const-string p5, ""

    goto :goto_2

    :cond_8
    move-object p5, p4

    :goto_2
    invoke-static {p5}, Lsilong/gay/MediaDownloadHelper;->jsQuote(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p5

    invoke-virtual {p3, p5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    invoke-virtual {p3, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-static {p1}, Lsilong/gay/MediaDownloadHelper;->jsQuote(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p3

    invoke-virtual {p2, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    const-string p3, ",type:"

    invoke-virtual {p2, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-static {p1, p4}, Lsilong/gay/MediaDownloadHelper;->guessTypeFromUrl(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Lsilong/gay/MediaDownloadHelper;->jsQuote(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p2, ",mime:"

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    if-nez p4, :cond_9

    const-string p4, ""

    :cond_9
    invoke-static {p4}, Lsilong/gay/MediaDownloadHelper;->jsQuote(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p2

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p2, "}));}}catch(e){}})();"

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    const/4 p2, 0x0

    .line 573
    invoke-virtual {p0, p1, p2}, Landroid/webkit/WebView;->evaluateJavascript(Ljava/lang/String;Landroid/webkit/ValueCallback;)V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    return-void

    :catchall_0
    move-exception p0

    .line 566
    :try_start_3
    monitor-exit p6
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    :try_start_4
    throw p0
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1

    :catchall_1
    move-exception p0

    const-string p1, "SilongMediaDl"

    const-string p2, "handleDownloadStart"

    .line 584
    invoke-static {p1, p2, p0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    :goto_3
    return-void
.end method

.method private static handleNativeLongClick(Landroid/webkit/WebView;)Z
    .locals 0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    goto :goto_0

    :cond_0
    const/4 p0, 0x0

    :goto_0
    return p0
.end method

.method private static headerSafe(Ljava/lang/String;)Ljava/lang/String;
    .locals 0

    if-nez p0, :cond_0

    const-string p0, ""

    :cond_0
    return-object p0
.end method

.method private static hostOf(Ljava/lang/String;)Ljava/lang/String;
    .locals 2

    const-string v0, ""

    .line 2913
    :try_start_0
    invoke-static {p0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_0

    return-object v0

    .line 2914
    :cond_0
    invoke-static {p0}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object p0

    .line 2915
    invoke-virtual {p0}, Landroid/net/Uri;->getHost()Ljava/lang/String;

    move-result-object p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    if-nez p0, :cond_1

    goto :goto_0

    :cond_1
    move-object v0, p0

    :catchall_0
    :goto_0
    return-object v0
.end method

.method private static humanSize(J)Ljava/lang/String;
    .locals 3

    const-wide/16 v0, 0x400

    cmp-long v0, p0, v0

    if-gez v0, :cond_0

    .line 2937
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v0, p0, p1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string p1, "B"

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_0
    const-wide/32 v0, 0x100000

    cmp-long v0, p0, v0

    if-gez v0, :cond_1

    .line 2938
    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    long-to-double p0, p0

    const-wide/high16 v1, 0x4090000000000000L    # 1024.0

    div-double/2addr p0, v1

    invoke-static {p0, p1}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object p0

    filled-new-array {p0}, [Ljava/lang/Object;

    move-result-object p0

    const-string p1, "%.1fKB"

    invoke-static {v0, p1, p0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_1
    const-wide/32 v0, 0x40000000

    cmp-long v0, p0, v0

    if-gez v0, :cond_2

    .line 2939
    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    long-to-double p0, p0

    const-wide/high16 v1, 0x4130000000000000L    # 1048576.0

    div-double/2addr p0, v1

    invoke-static {p0, p1}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object p0

    filled-new-array {p0}, [Ljava/lang/Object;

    move-result-object p0

    const-string p1, "%.1fMB"

    invoke-static {v0, p1, p0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 2940
    :cond_2
    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    long-to-double p0, p0

    const-wide/high16 v1, 0x41d0000000000000L    # 1.073741824E9

    div-double/2addr p0, v1

    invoke-static {p0, p1}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object p0

    filled-new-array {p0}, [Ljava/lang/Object;

    move-result-object p0

    const-string p1, "%.2fGB"

    invoke-static {v0, p1, p0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private static humanSpeed(JJ)Ljava/lang/String;
    .locals 2

    const-wide/16 v0, 0x0

    cmp-long v0, p2, v0

    if-gtz v0, :cond_0

    const-string p0, "0 B/s"

    return-object p0

    :cond_0
    long-to-double p0, p0

    const-wide v0, 0x408f400000000000L    # 1000.0

    mul-double/2addr p0, v0

    long-to-double p2, p2

    div-double/2addr p0, p2

    const-wide/high16 p2, 0x4130000000000000L    # 1048576.0

    cmpl-double v0, p0, p2

    if-ltz v0, :cond_1

    .line 2080
    sget-object v0, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    div-double/2addr p0, p2

    invoke-static {p0, p1}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object p0

    filled-new-array {p0}, [Ljava/lang/Object;

    move-result-object p0

    const-string p1, "%.1f MB/s"

    invoke-static {v0, p1, p0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_1
    const-wide/high16 p2, 0x4090000000000000L    # 1024.0

    cmpl-double v0, p0, p2

    if-ltz v0, :cond_2

    .line 2081
    sget-object v0, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    div-double/2addr p0, p2

    invoke-static {p0, p1}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object p0

    filled-new-array {p0}, [Ljava/lang/Object;

    move-result-object p0

    const-string p1, "%.0f KB/s"

    invoke-static {v0, p1, p0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 2082
    :cond_2
    sget-object p2, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-static {p0, p1}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object p0

    filled-new-array {p0}, [Ljava/lang/Object;

    move-result-object p0

    const-string p1, "%.0f B/s"

    invoke-static {p2, p1, p0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public static inject(Landroid/webkit/WebView;)V
    .locals 6

    if-nez p0, :cond_0

    return-void

    .line 293
    :cond_0
    :try_start_0
    invoke-virtual {p0}, Landroid/webkit/WebView;->getContext()Landroid/content/Context;

    move-result-object v0

    invoke-static {v0}, Lsilong/gay/MediaDownloadHelper;->isOverlayEnabled(Landroid/content/Context;)Z

    move-result v0

    .line 294
    invoke-virtual {p0}, Landroid/webkit/WebView;->getContext()Landroid/content/Context;

    move-result-object v1

    invoke-static {v1}, Lsilong/gay/MediaDownloadHelper;->isAttachButtonsEnabled(Landroid/content/Context;)Z

    move-result v1

    .line 295
    invoke-virtual {p0}, Landroid/webkit/WebView;->getContext()Landroid/content/Context;

    move-result-object v2

    invoke-static {v2}, Lsilong/gay/MediaDownloadHelper;->getOverlayMode(Landroid/content/Context;)Ljava/lang/String;

    move-result-object v2

    .line 296
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    sget-object v4, Lsilong/gay/MediaDownloadHelper;->JS_HOOK:Ljava/lang/String;

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    const-string v4, ";window.__slSetMediaOverlay&&window.__slSetMediaOverlay("

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    const-string v4, "true"

    const-string v5, "false"

    if-eqz v0, :cond_1

    move-object v0, v4

    goto :goto_0

    :cond_1
    move-object v0, v5

    :goto_0
    :try_start_1
    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v3, ",\'"

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v2, "\',"

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    if-eqz v1, :cond_2

    goto :goto_1

    :cond_2
    move-object v4, v5

    :goto_1
    invoke-virtual {v0, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v1, ");"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    const/4 v1, 0x0

    .line 297
    invoke-virtual {p0, v0, v1}, Landroid/webkit/WebView;->evaluateJavascript(Ljava/lang/String;Landroid/webkit/ValueCallback;)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :catchall_0
    return-void
.end method

.method public static injectLater(Landroid/webkit/WebView;)V
    .locals 3

    if-nez p0, :cond_0

    return-void

    .line 304
    :cond_0
    new-instance v0, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda22;

    invoke-direct {v0, p0}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda22;-><init>(Landroid/webkit/WebView;)V

    const-wide/16 v1, 0x2bc

    invoke-virtual {p0, v0, v1, v2}, Landroid/webkit/WebView;->postDelayed(Ljava/lang/Runnable;J)Z

    .line 305
    new-instance v0, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda27;

    invoke-direct {v0, p0}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda27;-><init>(Landroid/webkit/WebView;)V

    const-wide/16 v1, 0x898

    invoke-virtual {p0, v0, v1, v2}, Landroid/webkit/WebView;->postDelayed(Ljava/lang/Runnable;J)Z

    return-void
.end method

.method public static isAttachButtonsEnabled(Landroid/content/Context;)Z
    .locals 3

    const/4 v0, 0x1

    :try_start_0
    const-string v1, "app_prefs"

    const/4 v2, 0x0

    .line 189
    invoke-virtual {p0, v1, v2}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    const-string v1, "pref_media_overlay_attach_buttons"

    invoke-interface {p0, v1, v0}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    return p0

    :catchall_0
    return v0
.end method

.method private static isAudioOnlyHlsMedia(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$HlsMedia;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z
    .locals 8

    const/4 v0, 0x0

    if-eqz p1, :cond_3

    .line 1696
    :try_start_0
    iget-boolean v1, p1, Lsilong/gay/MediaDownloadHelper$HlsMedia;->fmp4:Z

    if-eqz v1, :cond_3

    iget-boolean v1, p1, Lsilong/gay/MediaDownloadHelper$HlsMedia;->encrypted:Z

    if-nez v1, :cond_3

    iget-object v1, p1, Lsilong/gay/MediaDownloadHelper$HlsMedia;->initUri:Ljava/lang/String;

    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_0

    goto :goto_0

    .line 1697
    :cond_0
    iget-object v2, p1, Lsilong/gay/MediaDownloadHelper$HlsMedia;->initUri:Ljava/lang/String;

    const/16 v6, 0x4e20

    const/4 v7, 0x0

    move-object v3, p2

    move-object v4, p3

    move-object v5, p4

    invoke-static/range {v2 .. v7}, Lsilong/gay/MediaDownloadHelper;->fetchBytes(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;ILjava/lang/String;)[B

    move-result-object p1

    if-eqz p1, :cond_3

    .line 1698
    array-length p2, p1

    if-nez p2, :cond_1

    goto :goto_0

    :cond_1
    const-string p2, "sl_hls_probe_"

    const-string p3, ".mp4"

    .line 1699
    invoke-virtual {p0}, Landroid/app/Activity;->getCacheDir()Ljava/io/File;

    move-result-object p0

    invoke-static {p2, p3, p0}, Ljava/io/File;->createTempFile(Ljava/lang/String;Ljava/lang/String;Ljava/io/File;)Ljava/io/File;

    move-result-object p0

    .line 1700
    new-instance p2, Ljava/io/FileOutputStream;

    invoke-direct {p2, p0}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_4

    .line 1701
    :try_start_1
    invoke-virtual {p2, p1}, Ljava/io/FileOutputStream;->write([B)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_2

    :try_start_2
    invoke-virtual {p2}, Ljava/io/FileOutputStream;->close()V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    .line 1702
    :catchall_0
    :try_start_3
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->probeTrackMask(Ljava/io/File;)I

    move-result p1
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_4

    .line 1703
    :try_start_4
    invoke-virtual {p0}, Ljava/io/File;->delete()Z
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1

    :catchall_1
    if-eqz p1, :cond_2

    const/4 p0, 0x1

    and-int/2addr p1, p0

    if-nez p1, :cond_2

    move v0, p0

    :cond_2
    return v0

    :catchall_2
    move-exception p0

    .line 1701
    :try_start_5
    invoke-virtual {p2}, Ljava/io/FileOutputStream;->close()V
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_3

    :catchall_3
    :try_start_6
    throw p0
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_4

    :catchall_4
    :cond_3
    :goto_0
    return v0
.end method

.method private static isAudioOnlyMediaFile(Ljava/io/File;)Z
    .locals 2

    const/4 v0, 0x0

    .line 2552
    :try_start_0
    invoke-static {p0}, Lsilong/gay/SilongVideoRemuxer;->probeTrackMask(Ljava/io/File;)I

    move-result p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    if-eqz p0, :cond_0

    const/4 v1, 0x1

    and-int/2addr p0, v1

    if-nez p0, :cond_0

    move v0, v1

    :catchall_0
    :cond_0
    return v0
.end method

.method private static isAudioUrl(Ljava/lang/String;)Z
    .locals 2

    const/4 v0, 0x0

    if-nez p0, :cond_0

    return v0

    :cond_0
    const/16 v1, 0x3f

    .line 687
    invoke-virtual {p0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v1

    if-ltz v1, :cond_1

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    :cond_1
    const-string v0, ".*\\.(mp3|m4a|aac|ogg|oga|wav|flac|opus|amr)$"

    .line 688
    invoke-virtual {p0, v0}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result p0

    return p0
.end method

.method private static isHlsUrl(Ljava/lang/String;)Z
    .locals 3

    const/4 v0, 0x0

    if-nez p0, :cond_0

    return v0

    :cond_0
    const/16 v1, 0x3f

    .line 2932
    invoke-virtual {p0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v1

    if-ltz v1, :cond_1

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v1

    goto :goto_0

    :cond_1
    move-object v1, p0

    :goto_0
    const-string v2, ".m3u8"

    .line 2933
    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_2

    const-string v1, ".m3u8?"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_2

    const-string v1, "m3u8"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_3

    :cond_2
    const/4 v0, 0x1

    :cond_3
    return v0
.end method

.method private static isImageUrl(Ljava/lang/String;)Z
    .locals 3

    const/4 v0, 0x0

    if-nez p0, :cond_0

    return v0

    :cond_0
    const/16 v1, 0x3f

    .line 670
    invoke-virtual {p0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v1

    if-ltz v1, :cond_1

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v1

    goto :goto_0

    :cond_1
    move-object v1, p0

    :goto_0
    const-string v2, ".*\\.(jpg|jpeg|png|gif|webp|bmp|avif|svg|ico|heic|tiff?)$"

    .line 671
    invoke-virtual {v1, v2}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_2

    const-string v1, "format=jpg"

    .line 672
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_2

    const-string v1, "format=png"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_2

    const-string v1, "format=webp"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_2

    const-string v1, "pbs.twimg.com/media/"

    .line 673
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_3

    :cond_2
    const/4 v0, 0x1

    :cond_3
    return v0
.end method

.method private static isMediaLikeUrl(Ljava/lang/String;)Z
    .locals 3

    # 10.9.2: 补充识别无扩展名的 pbs.twimg.com / video.twimg.com 媒体链接
    invoke-static {p0}, Lsilong/gay/SilongFix;->isMediaUrlExtra(Ljava/lang/String;)Z
    move-result v0
    if-eqz v0, :cond_slfix_media
    const/4 v0, 0x1
    return v0
    :cond_slfix_media
    const/4 v0, 0x0

    if-nez p0, :cond_0

    return v0

    :cond_0
    const/16 v1, 0x3f

    .line 341
    invoke-virtual {p0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v1

    if-ltz v1, :cond_1

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v1

    goto :goto_0

    :cond_1
    move-object v1, p0

    :goto_0
    const/16 v2, 0x23

    .line 342
    invoke-virtual {v1, v2}, Ljava/lang/String;->indexOf(I)I

    move-result v2

    if-ltz v2, :cond_2

    invoke-virtual {v1, v0, v2}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v1

    :cond_2
    const-string v2, ".*\\.(m3u8|mpd|mp4|m4v|m4s|webm|mov|mkv|flv|wmv|avi|ts|mp3|m4a|aac|ogg|oga|wav|flac|opus|amr|gif|jpg|jpeg|png|webp|bmp|avif|svg)$"

    .line 343
    invoke-virtual {v1, v2}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, ".m3u8?"

    .line 344
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, ".mp4?"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, ".webm?"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, ".ts?"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, ".m4s?"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, "videoplayback"

    .line 345
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, "googlevideo.com/videoplayback"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, "video.twimg.com/"

    .line 346
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, "video.twimg.com/ext_tw_video"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, "pbs.twimg.com/media/"

    .line 347
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, "twimg.com/media/"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, "format=jpg"

    .line 348
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, "format=png"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, "format=webp"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, "name=orig"

    .line 349
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, "name=large"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, "/hls/"

    .line 350
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, "/m3u8/"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_3

    const-string v1, "manifest.mpd"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_4

    :cond_3
    const/4 v0, 0x1

    :cond_4
    return v0
.end method

.method public static isOverlayEnabled(Landroid/content/Context;)Z
    .locals 5

    const-string v0, "pref_media_overlay_default_off_v1"

    const/4 v1, 0x0

    :try_start_0
    const-string v2, "app_prefs"

    .line 169
    invoke-virtual {p0, v2, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    .line 170
    invoke-interface {p0, v0, v1}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v2
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    const-string v3, "pref_media_sniff_overlay_v2"

    if-nez v2, :cond_0

    .line 172
    :try_start_1
    invoke-interface {p0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v2

    invoke-interface {v2, v3, v1}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object v2

    const/4 v4, 0x1

    invoke-interface {v2, v0, v4}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object v0

    invoke-interface {v0}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 174
    :cond_0
    invoke-interface {p0, v3, v1}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result p0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    return p0

    :catchall_0
    return v1
.end method

.method static isTwitterPageUrl(Ljava/lang/String;)Z
    .locals 0

    .line 1211
    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->isTwitterUrl(Ljava/lang/String;)Z

    move-result p0

    return p0
.end method

.method private static isValidDirect(Ljava/lang/String;)Z
    .locals 2

    .line 659
    invoke-static {p0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    const/4 v1, 0x0

    if-eqz v0, :cond_0

    return v1

    .line 660
    :cond_0
    sget-object v0, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    const-string v0, "http://"

    .line 661
    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_1

    const-string v0, "https://"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_1

    const-string v0, "ftp://"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_1

    const-string v0, "magnet:"

    .line 662
    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_1

    const-string v0, "ed2k://"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_1

    const-string v0, "thunder://"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_1

    const-string v0, "xunlei://"

    .line 663
    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_1

    const-string v0, "data:"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_1

    const-string v0, "blob:"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_1

    const-string v0, "mms://"

    .line 664
    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_1

    const-string v0, "rtsp://"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_1

    const-string v0, "rtmp://"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p0

    if-eqz p0, :cond_2

    :cond_1
    const/4 v1, 0x1

    :cond_2
    return v1
.end method

.method private static isValidUrlDirect(Ljava/lang/String;)Z
    .locals 0

    .line 758
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->isValidDirect(Ljava/lang/String;)Z

    move-result p0

    return p0
.end method

.method private static isVideoUrl(Ljava/lang/String;)Z
    .locals 3

    const/4 v0, 0x0

    if-nez p0, :cond_0

    return v0

    :cond_0
    const/16 v1, 0x3f

    .line 678
    invoke-virtual {p0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v1

    if-ltz v1, :cond_1

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v1

    goto :goto_0

    :cond_1
    move-object v1, p0

    :goto_0
    const-string v2, ".*\\.(mp4|m4v|m4s|webm|mov|mkv|flv|wmv|avi|m3u8|mpd|ts|3gp)$"

    .line 679
    invoke-virtual {v1, v2}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_2

    const-string v1, ".m3u8?"

    .line 680
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_2

    const-string v1, ".mp4?"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_2

    const-string v1, ".webm?"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_2

    const-string v1, ".m4s?"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_2

    const-string v1, "video.twimg.com/"

    .line 681
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_2

    const-string v1, "videoplayback"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_2

    const-string v1, "/hls/"

    .line 682
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_2

    const-string v1, "/m3u8/"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_2

    const-string v1, "manifest.mpd"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_3

    :cond_2
    const/4 v0, 0x1

    :cond_3
    return v0
.end method

.method private static jsQuote(Ljava/lang/String;)Ljava/lang/String;
    .locals 5

    if-nez p0, :cond_0

    const-string p0, "\"\""

    return-object p0

    .line 2945
    :cond_0
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\""

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const/4 v1, 0x0

    .line 2946
    :goto_0
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v2

    const/16 v3, 0x22

    if-ge v1, v2, :cond_a

    .line 2947
    invoke-virtual {p0, v1}, Ljava/lang/String;->charAt(I)C

    move-result v2

    const/16 v4, 0x9

    if-eq v2, v4, :cond_9

    const/16 v4, 0xa

    if-eq v2, v4, :cond_8

    const/16 v4, 0xd

    if-eq v2, v4, :cond_7

    if-eq v2, v3, :cond_6

    const/16 v3, 0x26

    if-eq v2, v3, :cond_5

    const/16 v3, 0x3c

    if-eq v2, v3, :cond_4

    const/16 v3, 0x3e

    if-eq v2, v3, :cond_3

    const/16 v3, 0x5c

    if-eq v2, v3, :cond_2

    const/16 v3, 0x20

    if-ge v2, v3, :cond_1

    .line 2958
    invoke-static {v2}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v2

    filled-new-array {v2}, [Ljava/lang/Object;

    move-result-object v2

    const-string v3, "\\u%04x"

    invoke-static {v3, v2}, Ljava/lang/String;->format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_1

    :cond_1
    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    goto :goto_1

    :cond_2
    const-string v2, "\\\\"

    .line 2949
    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_1

    :cond_3
    const-string v2, "\\u003E"

    .line 2955
    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_1

    :cond_4
    const-string v2, "\\u003C"

    .line 2954
    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_1

    :cond_5
    const-string v2, "\\u0026"

    .line 2956
    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_1

    :cond_6
    const-string v2, "\\\""

    .line 2950
    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_1

    :cond_7
    const-string v2, "\\r"

    .line 2952
    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_1

    :cond_8
    const-string v2, "\\n"

    .line 2951
    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_1

    :cond_9
    const-string v2, "\\t"

    .line 2953
    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    :goto_1
    add-int/lit8 v1, v1, 0x1

    goto :goto_0

    .line 2961
    :cond_a
    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static synthetic lambda$attach$0(Landroid/webkit/WebView;Landroid/view/View;)Z
    .locals 0

    .line 259
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->handleNativeLongClick(Landroid/webkit/WebView;)Z

    move-result p0

    return p0
.end method

.method static synthetic lambda$downloadSingleStream$32(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;JLjava/lang/String;)V
    .locals 0

    .line 2525
    invoke-interface {p0, p1, p2, p3}, Lsilong/gay/MediaDownloadHelper$Host;->onFileSaved(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    .line 2526
    new-instance p1, Ljava/lang/StringBuilder;

    const-string p3, "\u5df2\u4fdd\u5b58\u5230 "

    invoke-direct {p1, p3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p3, "\uff1a"

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p2, " \u00b7 "

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-static {p5, p6}, Lsilong/gay/MediaDownloadHelper;->humanSize(J)Ljava/lang/String;

    move-result-object p3

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p0, p1}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$enqueueResolvedTwitter$17(Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/TwitterMediaResolver$Resolved;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    .locals 6

    const-string v0, "\u5df2\u89e3\u6790\u5230 X \u63a8\u6587\u89c6\u9891\uff08"

    .line 1252
    :try_start_0
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object p1, p1, Lsilong/gay/TwitterMediaResolver$Resolved;->title:Ljava/lang/String;

    invoke-static {p1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p1

    if-eqz p1, :cond_0

    const-string p1, "\u9ad8\u6e05 MP4"

    goto :goto_0

    :cond_0
    const-string p1, "\u6700\u9ad8\u6e05 MP4"

    :goto_0
    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string v0, "\uff09\uff0c\u5f00\u59cb\u4fdd\u5b58\u2026"

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p0, p1}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    const-string v3, "video/mp4"

    move-object v0, p0

    move-object v1, p2

    move-object v2, p3

    move-object v4, p4

    move-object v5, p5

    .line 1253
    invoke-interface/range {v0 .. v5}, Lsilong/gay/MediaDownloadHelper$Host;->enqueueDownload(Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_1

    :catchall_0
    move-exception p0

    const-string p1, "SilongMediaDl"

    const-string p2, "X direct enqueue"

    .line 1254
    invoke-static {p1, p2, p0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    :goto_1
    return-void
.end method

.method static synthetic lambda$enqueueResolvedTwitter$18(Lsilong/gay/MediaDownloadHelper$Host;Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;)V
    .locals 1

    const-string v0, "\u5df2\u89e3\u6790\u5230 X \u63a8\u6587\u89c6\u9891\u6d41\uff0c\u6b63\u5728\u4e0b\u8f7d\u5e76\u5408\u5e76\u97f3\u89c6\u9891\u2026"

    .line 1269
    invoke-interface {p0, v0}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    const-string v0, "video/mp4"

    .line 1270
    invoke-static {p1, p0, p2, p3, v0}, Lsilong/gay/MediaDownloadHelper;->startHlsDownload(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$handleDownloadStart$3(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$AttachInfo;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;)V
    .locals 0

    .line 583
    iget-object p1, p1, Lsilong/gay/MediaDownloadHelper$AttachInfo;->host:Lsilong/gay/MediaDownloadHelper$Host;

    invoke-static {p0, p1, p2, p3}, Lsilong/gay/MediaDownloadHelper;->dispatchMediaItem(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;)V

    return-void
.end method

.method static synthetic lambda$injectLater$1(Landroid/webkit/WebView;)V
    .locals 0

    .line 304
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->inject(Landroid/webkit/WebView;)V

    return-void
.end method

.method static synthetic lambda$injectLater$2(Landroid/webkit/WebView;)V
    .locals 0

    .line 305
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->inject(Landroid/webkit/WebView;)V

    return-void
.end method

.method static synthetic lambda$saveDataUrl$10(Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;Ljava/lang/String;Lsilong/gay/MediaDownloadHelper$Host;)V
    .locals 4

    const/16 v0, 0x2c

    .line 954
    :try_start_0
    invoke-virtual {p1, v0}, Ljava/lang/String;->indexOf(I)I

    move-result v0

    const-string v1, "data:"

    .line 955
    invoke-virtual {p1, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    const/4 v2, 0x0

    if-eqz v1, :cond_4

    if-ltz v0, :cond_4

    const/4 v1, 0x5

    .line 956
    invoke-virtual {p1, v1, v0}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v1

    if-eqz p0, :cond_0

    .line 957
    invoke-virtual {p0}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    if-nez v3, :cond_0

    const-string v3, "application/octet-stream"

    invoke-virtual {v3, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_2

    :cond_0
    const/16 p0, 0x3b

    .line 958
    invoke-virtual {v1, p0}, Ljava/lang/String;->indexOf(I)I

    move-result p0

    if-ltz p0, :cond_1

    invoke-virtual {v1, v2, p0}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    goto :goto_0

    :cond_1
    move-object p0, v1

    :cond_2
    :goto_0
    add-int/lit8 v0, v0, 0x1

    .line 960
    invoke-virtual {p1, v0}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p1

    .line 961
    sget-object v0, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v1, v0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v0

    const-string v3, ";base64"

    invoke-virtual {v0, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_3

    const-string v0, "%"

    invoke-virtual {p1, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :sl64_strip

    const-string v0, "UTF-8"

    invoke-static {p1, v0}, Ljava/net/URLDecoder;->decode(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    :sl64_strip
    const-string v0, "\\s+"

    const-string v3, ""

    invoke-virtual {p1, v0, v3}, Ljava/lang/String;->replaceAll(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    const-string v0, "-"

    const-string v3, "+"

    invoke-virtual {p1, v0, v3}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p1

    const-string v0, "_"

    const-string v3, "/"

    invoke-virtual {p1, v0, v3}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p1

    :sl64_pad
    invoke-virtual {p1}, Ljava/lang/String;->length()I

    move-result v0

    and-int/lit8 v0, v0, 0x3

    if-nez v0, :sl64_pad_done

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, "="

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    goto :sl64_pad

    :sl64_pad_done
    goto :goto_1

    .line 962
    :cond_3
    sget-object p1, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-virtual {v1, p1}, Ljava/lang/String;->getBytes(Ljava/nio/charset/Charset;)[B

    move-result-object p1

    const/4 v0, 0x2

    invoke-static {p1, v0}, Landroid/util/Base64;->encodeToString([BI)Ljava/lang/String;

    move-result-object p1

    .line 964
    :cond_4
    :goto_1
    invoke-static {p1, v2}, Landroid/util/Base64;->decode(Ljava/lang/String;I)[B

    move-result-object p1

    if-eqz p1, :cond_5

    .line 965
    array-length v0, p1

    if-eqz v0, :cond_5

    .line 966
    invoke-static {p2, p3, p0}, Lsilong/gay/MediaDownloadHelper;->openPublicOut(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/SilongDownloadStore$SaveOut;

    move-result-object p3
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    .line 968
    :try_start_1
    iget-object v0, p3, Lsilong/gay/SilongDownloadStore$SaveOut;->stream:Ljava/io/OutputStream;

    invoke-virtual {v0, p1}, Ljava/io/OutputStream;->write([B)V

    .line 969
    invoke-virtual {p3}, Lsilong/gay/SilongDownloadStore$SaveOut;->commit()V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    .line 971
    :try_start_2
    iget-object p1, p3, Lsilong/gay/SilongDownloadStore$SaveOut;->path:Ljava/lang/String;

    .line 972
    iget-object p3, p3, Lsilong/gay/SilongDownloadStore$SaveOut;->name:Ljava/lang/String;

    .line 973
    invoke-static {p3, p0}, Lsilong/gay/MediaDownloadHelper;->mimeByName(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    .line 974
    new-instance v0, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda21;

    invoke-direct {v0, p4, p1, p3, p0}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda21;-><init>(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    invoke-virtual {p2, v0}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V

    goto :goto_2

    :catchall_0
    move-exception p0

    .line 970
    invoke-virtual {p3}, Lsilong/gay/SilongDownloadStore$SaveOut;->abort()V

    throw p0

    .line 965
    :cond_5
    new-instance p0, Ljava/lang/Exception;

    const-string p1, "\u6570\u636e\u4e3a\u7a7a"

    invoke-direct {p0, p1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw p0
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    :catchall_1
    move-exception p0

    .line 979
    new-instance p1, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda23;

    invoke-direct {p1, p4, p0}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda23;-><init>(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/Throwable;)V

    invoke-virtual {p2, p1}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V

    :goto_2
    return-void
.end method

.method static synthetic lambda$saveDataUrl$8(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    .locals 0

    .line 975
    invoke-interface {p0, p1, p2, p3}, Lsilong/gay/MediaDownloadHelper$Host;->onFileSaved(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    .line 976
    new-instance p1, Ljava/lang/StringBuilder;

    const-string p3, "\u5df2\u4fdd\u5b58\u5230 "

    invoke-direct {p1, p3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p0, p1}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$saveDataUrl$9(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/Throwable;)V
    .locals 2

    .line 979
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u4fdd\u5b58\u5931\u8d25\uff1a"

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p0, p1}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$showSaveDialog$4(Landroid/app/Dialog;Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Landroid/view/View;)V
    .locals 0

    .line 847
    invoke-virtual {p0}, Landroid/app/Dialog;->dismiss()V

    .line 848
    invoke-static {p1, p2, p3, p4, p5}, Lsilong/gay/MediaDownloadHelper;->performSave(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$showSaveDialog$5(Lsilong/gay/MediaDownloadHelper$MediaItem;Landroid/app/Activity;Landroid/view/View;)V
    .locals 0

    .line 857
    iget-object p2, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {p2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p2

    if-eqz p2, :cond_0

    iget-object p0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    goto :goto_0

    :cond_0
    iget-object p0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    .line 858
    :goto_0
    invoke-static {p1, p0}, Lsilong/gay/MediaDownloadHelper;->copyToClipboard(Landroid/content/Context;Ljava/lang/String;)V

    const-string p0, "\u94fe\u63a5\u5df2\u590d\u5236"

    .line 859
    invoke-static {p1, p0}, Lsilong/gay/MediaDownloadHelper;->toast(Landroid/app/Activity;Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$showSaveDialog$6(ZZLandroid/app/Dialog;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Landroid/view/View;)V
    .locals 0

    if-nez p0, :cond_1

    if-eqz p1, :cond_0

    goto :goto_0

    .line 864
    :cond_0
    invoke-virtual {p2}, Landroid/app/Dialog;->dismiss()V

    goto :goto_2

    .line 863
    :cond_1
    :goto_0
    invoke-virtual {p2}, Landroid/app/Dialog;->dismiss()V

    iget-object p0, p4, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {p0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_2

    iget-object p0, p4, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    goto :goto_1

    :cond_2
    iget-object p0, p4, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    :goto_1
    invoke-interface {p3, p0}, Lsilong/gay/MediaDownloadHelper$Host;->openExternal(Ljava/lang/String;)V

    :goto_2
    return-void
.end method

.method static synthetic lambda$showSaveDialog$7(Landroid/app/Dialog;Landroid/view/View;)V
    .locals 0

    .line 873
    invoke-virtual {p0}, Landroid/app/Dialog;->dismiss()V

    return-void
.end method

.method static synthetic lambda$startCustomDownload$28(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;)V
    .locals 2

    .line 2205
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u4fdd\u5b58\u5931\u8d25\uff1a"

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p0, p1}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$startCustomDownload$29(Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;Ljava/lang/String;Lsilong/gay/MediaDownloadHelper$Host;I)V
    .locals 19

    move-object/from16 v1, p0

    move-object/from16 v13, p1

    move-object/from16 v14, p4

    const-string v0, "\u4e0b\u8f7d\u5730\u5740\u8fd4\u56de\u7684\u4e0d\u662f\u5a92\u4f53\u6587\u4ef6\uff08"

    const-string v2, "silong_dl_"

    const/4 v15, 0x1

    if-eqz v1, :cond_7

    .line 2167
    :try_start_0
    iget-object v3, v1, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {v3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_7

    .line 2168
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v16

    .line 2169
    iget-object v3, v1, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    move-object/from16 v11, p2

    move-object/from16 v12, p3

    invoke-static {v3, v13, v11, v12}, Lsilong/gay/MediaDownloadHelper;->probeDownload(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/MediaDownloadHelper$DlProbe;

    move-result-object v10

    .line 2170
    iget-object v3, v10, Lsilong/gay/MediaDownloadHelper$DlProbe;->contentType:Ljava/lang/String;

    if-nez v3, :cond_0

    const-string v3, ""

    goto :goto_0

    :cond_0
    iget-object v3, v10, Lsilong/gay/MediaDownloadHelper$DlProbe;->contentType:Ljava/lang/String;

    sget-object v4, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v3, v4}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v3

    :goto_0
    const-string v4, "text/html"

    .line 2171
    invoke-virtual {v3, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_1

    const-string v4, "application/json"

    invoke-virtual {v3, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_1

    const-string v4, "text/plain"

    invoke-virtual {v3, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_1

    const-string v4, "mpegurl"

    invoke-virtual {v3, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-eqz v4, :cond_3

    :cond_1
    if-eqz v14, :cond_3

    const-string v4, "video/"

    .line 2172
    invoke-virtual {v14, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_2

    const-string v4, "audio/"

    invoke-virtual {v14, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_2

    const-string v4, "octet-stream"

    invoke-virtual {v14, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_2

    goto :goto_1

    .line 2173
    :cond_2
    new-instance v2, Ljava/lang/Exception;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v3, "\uff09"

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v2, v0}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v2

    .line 2175
    :cond_3
    :goto_1
    invoke-static/range {p5 .. p5}, Lsilong/gay/MediaDownloadHelper;->getThreadCount(Landroid/content/Context;)I

    move-result v0

    .line 2176
    invoke-static/range {p6 .. p6}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_4

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v4

    invoke-virtual {v3, v4, v5}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    move-object/from16 v18, v2

    goto :goto_2

    :cond_4
    move-object/from16 v18, p6

    .line 2179
    :goto_2
    iget-boolean v2, v10, Lsilong/gay/MediaDownloadHelper$DlProbe;->acceptsRange:Z

    if-eqz v2, :cond_5

    iget-wide v2, v10, Lsilong/gay/MediaDownloadHelper$DlProbe;->total:J

    const-wide/32 v4, 0x100000

    cmp-long v2, v2, v4

    if-ltz v2, :cond_5

    if-le v0, v15, :cond_5

    iget-object v2, v10, Lsilong/gay/MediaDownloadHelper$DlProbe;->finalUrl:Ljava/lang/String;

    const-string v3, "ftp"

    invoke-virtual {v2, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_5

    int-to-long v2, v0

    .line 2180
    iget-wide v4, v10, Lsilong/gay/MediaDownloadHelper$DlProbe;->total:J

    const-wide/32 v6, 0x40000

    div-long/2addr v4, v6

    invoke-static {v2, v3, v4, v5}, Ljava/lang/Math;->min(JJ)J

    move-result-wide v2

    const-wide/16 v4, 0x2

    invoke-static {v4, v5, v2, v3}, Ljava/lang/Math;->max(JJ)J

    move-result-wide v2

    long-to-int v0, v2

    move-object/from16 v2, p5

    move-object/from16 v3, p7

    move-object v4, v10

    move-object/from16 v5, v18

    move-object/from16 v6, p4

    move-object/from16 v7, p1

    move-object/from16 v8, p2

    move-object/from16 v9, p3

    move-object v15, v10

    move v10, v0

    move-wide/from16 v11, v16

    .line 2181
    invoke-static/range {v2 .. v12}, Lsilong/gay/MediaDownloadHelper;->trySegmentedDownload(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$DlProbe;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;IJ)Z

    move-result v0

    if-eqz v0, :cond_6

    return-void

    :cond_5
    move-object v15, v10

    .line 2185
    :cond_6
    iget-object v4, v15, Lsilong/gay/MediaDownloadHelper$DlProbe;->finalUrl:Ljava/lang/String;

    move-object/from16 v2, p5

    move-object/from16 v3, p7

    move-object/from16 v5, v18

    move-object/from16 v6, p4

    move-object/from16 v7, p1

    move-object/from16 v8, p2

    move-object/from16 v9, p3

    move-wide/from16 v10, v16

    invoke-static/range {v2 .. v11}, Lsilong/gay/MediaDownloadHelper;->downloadSingleStream(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;J)Lsilong/gay/SilongDownloadStore$SaveOut;

    goto/16 :goto_6

    .line 2167
    :cond_7
    new-instance v0, Ljava/lang/Exception;

    const-string v2, "\u4e0b\u8f7d\u94fe\u63a5\u4e3a\u7a7a"

    invoke-direct {v0, v2}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    move-exception v0

    const-string v2, "fast download failed"

    const-string v3, "SilongMediaDl"

    .line 2188
    invoke-static {v3, v2, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 2189
    invoke-virtual {v0}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v2

    if-nez v2, :cond_8

    invoke-virtual {v0}, Ljava/lang/Throwable;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_3

    :cond_8
    invoke-virtual {v0}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v0

    .line 2190
    :goto_3
    sget-object v2, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v0, v2}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v2

    const-string v4, "http 401"

    .line 2191
    invoke-virtual {v2, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_a

    const-string v4, "http 403"

    invoke-virtual {v2, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_a

    const-string v4, "http 410"

    invoke-virtual {v2, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_a

    const-string v4, "http 404"

    invoke-virtual {v2, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_a

    const-string v4, "http 500"

    .line 2192
    invoke-virtual {v2, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_a

    const-string v4, "http 502"

    invoke-virtual {v2, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_a

    const-string v4, "http 503"

    invoke-virtual {v2, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_a

    const-string v4, "\u4e0d\u662f\u5a92\u4f53\u6587\u4ef6"

    .line 2193
    invoke-virtual {v2, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_a

    const-string v4, "unexpected end"

    invoke-virtual {v2, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_a

    const-string v4, "connection reset"

    invoke-virtual {v2, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_a

    const-string v4, "\u4e0b\u8f7d\u4e0d\u5b8c\u6574"

    .line 2194
    invoke-virtual {v2, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_a

    const-string v4, "\u8fde\u63a5\u63d0\u524d\u7ed3\u675f"

    invoke-virtual {v2, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_a

    const-string v4, "\u6587\u4ef6\u5185\u5bb9\u65e0\u6548"

    invoke-virtual {v2, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_a

    const-string v4, "\u4f53\u79ef\u8fc7\u5c0f"

    invoke-virtual {v2, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_9

    goto :goto_4

    :cond_9
    const/4 v15, 0x0

    goto :goto_5

    :cond_a
    :goto_4
    const/4 v15, 0x1

    :goto_5
    if-nez p8, :cond_c

    if-eqz v15, :cond_c

    .line 2196
    invoke-static/range {p0 .. p1}, Lsilong/gay/MediaDownloadHelper;->resolveFreshDownloadUrl(Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    .line 2197
    invoke-static {v2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_c

    if-eqz v1, :cond_b

    iget-object v1, v1, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-virtual {v2, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_c

    .line 2198
    :cond_b
    new-instance v1, Ljava/lang/StringBuilder;

    const-string v4, "fast download retry with fresh url after: "

    invoke-direct {v1, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v3, v0}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    .line 2199
    new-instance v3, Lsilong/gay/MediaDownloadHelper$MediaItem;

    invoke-direct {v3}, Lsilong/gay/MediaDownloadHelper$MediaItem;-><init>()V

    .line 2200
    iput-object v2, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    const-string v0, "video"

    iput-object v0, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    iput-object v14, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    move-object/from16 v4, p6

    iput-object v4, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    iput-object v13, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    const/4 v8, 0x1

    move-object/from16 v1, p5

    move-object/from16 v2, p7

    move-object/from16 v5, p4

    move-object/from16 v6, p1

    move-object/from16 v7, p2

    .line 2201
    invoke-static/range {v1 .. v8}, Lsilong/gay/MediaDownloadHelper;->startCustomDownload(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)V

    return-void

    .line 2205
    :cond_c
    new-instance v1, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda31;

    move-object/from16 v2, p7

    invoke-direct {v1, v2, v0}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda31;-><init>(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;)V

    move-object/from16 v2, p5

    invoke-virtual {v2, v1}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V

    :goto_6
    return-void
.end method

.method static synthetic lambda$startHlsDownload$11(Lsilong/gay/MediaDownloadHelper$Host;)V
    .locals 1

    const-string v0, "\u6b63\u5728\u89e3\u6790\u89c6\u9891\u6d41\uff0c\u81ea\u52a8\u4e0b\u8f7d\u97f3\u89c6\u9891\u5206\u7247\u5e76\u5408\u5e76\u4e3a MP4\u2026"

    .line 1011
    invoke-interface {p0, v0}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$startHlsDownload$12(Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    .locals 7

    :try_start_0
    const-string v0, "\u5df2\u89e3\u6790\u5230 X \u63a8\u6587\u9ad8\u6e05\u89c6\u9891\u76f4\u94fe\uff0c\u5f00\u59cb\u4fdd\u5b58 MP4\u2026"

    .line 1033
    invoke-interface {p0, v0}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    const-string v4, "video/mp4"

    move-object v1, p0

    move-object v2, p1

    move-object v3, p2

    move-object v5, p3

    move-object v6, p4

    .line 1034
    invoke-interface/range {v1 .. v6}, Lsilong/gay/MediaDownloadHelper$Host;->enqueueDownload(Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_0

    :catchall_0
    move-exception p0

    const-string p1, "SilongMediaDl"

    const-string p2, "X direct enqueue"

    .line 1035
    invoke-static {p1, p2, p0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    :goto_0
    return-void
.end method

.method static synthetic lambda$startHlsDownload$13(I)V
    .locals 0

    return-void
.end method

.method static synthetic lambda$startHlsDownload$14(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;Ljava/lang/String;)V
    .locals 0

    .line 1186
    invoke-interface {p0, p1, p2, p3}, Lsilong/gay/MediaDownloadHelper$Host;->onFileSaved(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    .line 1187
    new-instance p1, Ljava/lang/StringBuilder;

    const-string p3, "\u5df2\u9759\u9ed8\u4fdd\u5b58\u5230 "

    invoke-direct {p1, p3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {p4}, Lsilong/gay/SilongDownloadStore;->getSaveFolderLabel(Landroid/content/Context;)Ljava/lang/String;

    move-result-object p3

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p3, "\uff1a"

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p0, p1}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$startHlsDownload$15(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;)V
    .locals 2

    .line 1193
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u89c6\u9891\u4fdd\u5b58\u5931\u8d25\uff1a"

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p0, p1}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$startHlsDownload$16(Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;)V
    .locals 34

    move-object/from16 v0, p0

    move-object/from16 v12, p1

    move-object/from16 v13, p2

    move-object/from16 v14, p3

    move-object/from16 v15, p4

    move-object/from16 v11, p5

    move-object/from16 v10, p6

    const-string v1, "twitter_resolved"

    const-string v2, "video"

    const-string v9, "SilongMediaDl"

    const-string v8, ".mp4"

    const-string v7, "#EXT-X-STREAM-INF"

    .line 1015
    :try_start_0
    iget-object v3, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    .line 1017
    invoke-static/range {p1 .. p1}, Lsilong/gay/MediaDownloadHelper;->extractTweetId(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    .line 1018
    iget-object v5, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v2, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_23

    const-string v6, "video/mp4"

    move-object/from16 v17, v9

    if-eqz v5, :cond_3

    :try_start_1
    invoke-static {v4}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_3

    invoke-static/range {p1 .. p1}, Lsilong/gay/MediaDownloadHelper;->isTwitterPageUrl(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_3

    iget-object v5, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->source:Ljava/lang/String;

    invoke-virtual {v1, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_3

    .line 1019
    invoke-static {v4, v12}, Lsilong/gay/TwitterMediaResolver;->resolve(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object v4

    .line 1021
    iget-object v5, v4, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {v5}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v5

    const/4 v9, 0x0

    :goto_0
    invoke-interface {v5}, Ljava/util/Iterator;->hasNext()Z

    move-result v19

    if-eqz v19, :cond_2

    invoke-interface {v5}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v19

    move-object/from16 v20, v3

    move-object/from16 v3, v19

    check-cast v3, Ljava/lang/String;

    add-int/lit8 v19, v9, 0x1

    move-object/from16 v21, v5

    const/4 v5, 0x6

    if-lt v9, v5, :cond_0

    goto :goto_1

    .line 1023
    :cond_0
    invoke-static {v3}, Lsilong/gay/MediaDownloadHelper;->cookieFor(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v5

    .line 1024
    invoke-static {v3, v12, v5, v13}, Lsilong/gay/MediaDownloadHelper;->validateDirectVideoUrl(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z

    move-result v9

    if-nez v9, :cond_1

    move/from16 v9, v19

    move-object/from16 v3, v20

    move-object/from16 v5, v21

    goto :goto_0

    .line 1025
    :cond_1
    new-instance v4, Lsilong/gay/MediaDownloadHelper$MediaItem;

    invoke-direct {v4}, Lsilong/gay/MediaDownloadHelper$MediaItem;-><init>()V

    .line 1026
    iput-object v3, v4, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    iput-object v2, v4, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    iput-object v6, v4, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    .line 1027
    iput-object v12, v4, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    iget-object v2, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    iput-object v2, v4, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    iget-object v2, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->pageTitle:Ljava/lang/String;

    iput-object v2, v4, Lsilong/gay/MediaDownloadHelper$MediaItem;->pageTitle:Ljava/lang/String;

    iget-object v0, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->poster:Ljava/lang/String;

    iput-object v0, v4, Lsilong/gay/MediaDownloadHelper$MediaItem;->poster:Ljava/lang/String;

    .line 1028
    iput-object v1, v4, Lsilong/gay/MediaDownloadHelper$MediaItem;->source:Ljava/lang/String;

    .line 1029
    iget-object v0, v4, Lsilong/gay/MediaDownloadHelper$MediaItem;->candidates:Ljava/util/List;

    invoke-interface {v0, v3}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 1030
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v0, v14}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    .line 1031
    new-instance v6, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda32;

    move-object v0, v6

    move-object/from16 v1, p5

    move-object v2, v4

    move-object/from16 v4, p1

    invoke-direct/range {v0 .. v5}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda32;-><init>(Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    invoke-virtual {v15, v6}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V

    return-void

    :cond_2
    move-object/from16 v20, v3

    .line 1039
    :goto_1
    iget-object v1, v4, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    invoke-interface {v1}, Ljava/util/List;->isEmpty()Z

    move-result v1

    if-nez v1, :cond_4

    iget-object v1, v4, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    const/4 v2, 0x0

    invoke-interface {v1, v2}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v1

    move-object v3, v1

    check-cast v3, Ljava/lang/String;
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    goto :goto_2

    :catchall_0
    move-exception v0

    move-object v9, v8

    move-object v13, v11

    move-object/from16 v10, v17

    const/4 v11, 0x0

    const/16 v16, 0x0

    const/16 v20, 0x0

    const/16 v26, 0x0

    goto/16 :goto_28

    :cond_3
    move-object/from16 v20, v3

    :cond_4
    move-object/from16 v3, v20

    .line 1041
    :goto_2
    :try_start_2
    invoke-static {v3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_37

    const/16 v9, 0x4e20

    .line 1042
    invoke-static {v3, v12, v10, v13, v9}, Lsilong/gay/MediaDownloadHelper;->fetchText(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v1

    .line 1044
    invoke-virtual {v1, v7}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_22

    const/16 v19, 0x1

    if-nez v2, :cond_5

    .line 1045
    :try_start_3
    invoke-static {v0, v3, v12, v10, v13}, Lsilong/gay/MediaDownloadHelper;->findMasterPlaylist(Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v2

    if-eqz v2, :cond_5

    const/4 v4, 0x0

    .line 1046
    aget-object v1, v2, v4

    aget-object v2, v2, v19
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    move-object v5, v2

    move-object v2, v1

    goto :goto_3

    :cond_5
    move-object v5, v1

    move-object v2, v3

    .line 1048
    :goto_3
    :try_start_4
    new-instance v1, Lsilong/gay/MediaDownloadHelper$HlsPick;
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_22

    const/4 v4, 0x0

    :try_start_5
    invoke-direct {v1, v2, v4}, Lsilong/gay/MediaDownloadHelper$HlsPick;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    .line 1049
    invoke-virtual {v5, v7}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_20

    if-eqz v3, :cond_7

    const/16 v16, 0x0

    move-object v1, v5

    move-object/from16 v3, p1

    move-object/from16 v20, v4

    move-object/from16 v4, p6

    move-object/from16 v21, v5

    move-object/from16 v5, p2

    move-object/from16 v22, v6

    move/from16 v6, v16

    .line 1050
    :try_start_6
    invoke-static/range {v1 .. v6}, Lsilong/gay/MediaDownloadHelper;->pickHlsVariant(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Lsilong/gay/MediaDownloadHelper$HlsPick;

    move-result-object v1

    if-eqz v1, :cond_6

    .line 1051
    iget-object v2, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->videoUrl:Ljava/lang/String;

    invoke-static {v2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-nez v2, :cond_6

    .line 1052
    iget-object v2, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->videoUrl:Ljava/lang/String;

    goto :goto_4

    .line 1051
    :cond_6
    new-instance v0, Ljava/lang/Exception;

    const-string v1, "\u627e\u4e0d\u5230\u53ef\u7528\u7684\u89c6\u9891\u6e05\u6670\u5ea6"

    invoke-direct {v0, v1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0

    :cond_7
    move-object/from16 v20, v4

    move-object/from16 v21, v5

    move-object/from16 v22, v6

    :goto_4
    move-object v6, v1

    move-object v5, v2

    .line 1054
    iget-object v1, v6, Lsilong/gay/MediaDownloadHelper$HlsPick;->videoUrl:Ljava/lang/String;

    if-eqz v1, :cond_8

    iget-object v1, v6, Lsilong/gay/MediaDownloadHelper$HlsPick;->videoUrl:Ljava/lang/String;

    iget-object v2, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-virtual {v1, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_8

    invoke-static {v5, v12, v10, v13, v9}, Lsilong/gay/MediaDownloadHelper;->fetchText(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v1

    move-object v4, v1

    goto :goto_5

    :cond_8
    move-object/from16 v4, v21

    .line 1055
    :goto_5
    invoke-virtual {v4, v7}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_a

    const/16 v16, 0x0

    move-object v1, v4

    move-object v2, v5

    move-object/from16 v3, p1

    move-object/from16 v21, v4

    move-object/from16 v4, p6

    move-object/from16 v23, v5

    move-object/from16 v5, p2

    move-object/from16 v24, v6

    move/from16 v6, v16

    .line 1056
    invoke-static/range {v1 .. v6}, Lsilong/gay/MediaDownloadHelper;->pickHlsVariant(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Lsilong/gay/MediaDownloadHelper$HlsPick;

    move-result-object v1

    if-eqz v1, :cond_b

    .line 1057
    iget-object v2, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->videoUrl:Ljava/lang/String;

    if-eqz v2, :cond_b

    .line 1058
    iget-object v5, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->videoUrl:Ljava/lang/String;

    .line 1059
    iget-object v2, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->audioUrl:Ljava/lang/String;

    if-eqz v2, :cond_9

    new-instance v2, Lsilong/gay/MediaDownloadHelper$HlsPick;

    iget-object v1, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->audioUrl:Ljava/lang/String;

    invoke-direct {v2, v5, v1}, Lsilong/gay/MediaDownloadHelper$HlsPick;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    move-object v6, v2

    goto :goto_6

    :cond_9
    move-object/from16 v6, v24

    .line 1060
    :goto_6
    invoke-static {v5, v12, v10, v13, v9}, Lsilong/gay/MediaDownloadHelper;->fetchText(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v4

    move-object v1, v6

    move-object v6, v5

    goto :goto_7

    :cond_a
    move-object/from16 v21, v4

    move-object/from16 v23, v5

    move-object/from16 v24, v6

    :cond_b
    move-object/from16 v4, v21

    move-object/from16 v6, v23

    move-object/from16 v1, v24

    .line 1063
    :goto_7
    invoke-static {v4, v6}, Lsilong/gay/MediaDownloadHelper;->parseHlsMedia(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/MediaDownloadHelper$HlsMedia;

    move-result-object v5

    .line 1064
    iget-object v2, v5, Lsilong/gay/MediaDownloadHelper$HlsMedia;->segs:Ljava/util/List;

    invoke-interface {v2}, Ljava/util/List;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_36

    .line 1065
    iget-object v4, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->audioUrl:Ljava/lang/String;

    .line 1067
    invoke-static {v4}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_1f

    if-nez v1, :cond_f

    .line 1069
    :try_start_7
    invoke-static {v4, v12, v10, v13, v9}, Lsilong/gay/MediaDownloadHelper;->fetchText(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v3

    .line 1070
    invoke-virtual {v3, v7}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_2

    if-eqz v1, :cond_c

    const/16 v16, 0x0

    move-object v1, v3

    move-object v2, v4

    move-object/from16 v21, v3

    move-object/from16 v3, p1

    move-object/from16 v23, v4

    move-object/from16 v4, p6

    move-object/from16 v25, v5

    move-object/from16 v5, p2

    move-object/from16 v26, v6

    move/from16 v6, v16

    .line 1071
    :try_start_8
    invoke-static/range {v1 .. v6}, Lsilong/gay/MediaDownloadHelper;->pickHlsVariant(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Lsilong/gay/MediaDownloadHelper$HlsPick;

    move-result-object v1

    if-eqz v1, :cond_d

    .line 1072
    iget-object v2, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->videoUrl:Ljava/lang/String;

    if-eqz v2, :cond_d

    iget-object v4, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->videoUrl:Ljava/lang/String;
    :try_end_8
    .catchall {:try_start_8 .. :try_end_8} :catchall_1

    :try_start_9
    invoke-static {v4, v12, v10, v13, v9}, Lsilong/gay/MediaDownloadHelper;->fetchText(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v3

    goto :goto_8

    :catchall_1
    move-object/from16 v4, v23

    goto :goto_a

    :cond_c
    move-object/from16 v21, v3

    move-object/from16 v23, v4

    move-object/from16 v25, v5

    move-object/from16 v26, v6

    :cond_d
    move-object/from16 v3, v21

    move-object/from16 v4, v23

    .line 1074
    :goto_8
    invoke-static {v3, v4}, Lsilong/gay/MediaDownloadHelper;->parseHlsMedia(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/MediaDownloadHelper$HlsMedia;

    move-result-object v1

    .line 1075
    iget-object v2, v1, Lsilong/gay/MediaDownloadHelper$HlsMedia;->segs:Ljava/util/List;

    invoke-interface {v2}, Ljava/util/List;->isEmpty()Z

    move-result v2
    :try_end_9
    .catchall {:try_start_9 .. :try_end_9} :catchall_3

    if-eqz v2, :cond_e

    move-object/from16 v6, v20

    goto :goto_9

    :cond_e
    move-object v6, v1

    :goto_9
    move-object/from16 v23, v4

    move-object v9, v6

    goto :goto_b

    :catchall_2
    move-object/from16 v23, v4

    move-object/from16 v25, v5

    move-object/from16 v26, v6

    :catchall_3
    :goto_a
    move-object/from16 v23, v4

    move-object/from16 v9, v20

    :goto_b
    move-object/from16 v1, v25

    goto :goto_c

    :cond_f
    move-object/from16 v23, v4

    move-object/from16 v26, v6

    move-object v1, v5

    move-object/from16 v9, v20

    .line 1079
    :goto_c
    :try_start_a
    invoke-static {v15, v1, v12, v10, v13}, Lsilong/gay/MediaDownloadHelper;->isAudioOnlyHlsMedia(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$HlsMedia;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_19

    .line 1081
    invoke-static/range {p0 .. p0}, Lsilong/gay/MediaDownloadHelper;->collectCandidateUrls(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/util/List;

    move-result-object v1

    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v16

    move-object/from16 v21, v20

    move-object/from16 v24, v21

    :goto_d
    invoke-interface/range {v16 .. v16}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_16

    invoke-interface/range {v16 .. v16}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    move-object v2, v1

    check-cast v2, Ljava/lang/String;

    .line 1082
    invoke-static {v2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_14

    iget-object v1, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-virtual {v2, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_14

    move-object/from16 v6, v26

    invoke-virtual {v2, v6}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_10

    :goto_e
    move-object/from16 v27, v6

    goto/16 :goto_f

    .line 1083
    :cond_10
    sget-object v1, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v2, v1}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v1

    .line 1084
    invoke-static {v1}, Lsilong/gay/MediaDownloadHelper;->isHlsUrl(Ljava/lang/String;)Z

    move-result v1
    :try_end_a
    .catchall {:try_start_a .. :try_end_a} :catchall_1f

    if-nez v1, :cond_11

    goto :goto_e

    :cond_11
    const/16 v5, 0x3a98

    .line 1086
    :try_start_b
    invoke-static {v2, v12, v10, v13, v5}, Lsilong/gay/MediaDownloadHelper;->fetchText(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v1

    .line 1087
    invoke-virtual {v1, v7}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3
    :try_end_b
    .catchall {:try_start_b .. :try_end_b} :catchall_7

    if-eqz v3, :cond_13

    const/16 v25, 0x0

    move-object/from16 v3, p1

    move-object/from16 v4, p6

    move-object/from16 v26, v7

    move v7, v5

    move-object/from16 v5, p2

    move-object/from16 v27, v6

    move/from16 v6, v25

    .line 1088
    :try_start_c
    invoke-static/range {v1 .. v6}, Lsilong/gay/MediaDownloadHelper;->pickHlsVariant(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Lsilong/gay/MediaDownloadHelper$HlsPick;

    move-result-object v1

    if-eqz v1, :cond_15

    .line 1089
    iget-object v2, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->videoUrl:Ljava/lang/String;

    if-eqz v2, :cond_15

    .line 1090
    iget-object v2, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->videoUrl:Ljava/lang/String;

    invoke-static {v2, v12, v10, v13, v7}, Lsilong/gay/MediaDownloadHelper;->fetchText(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v2

    .line 1091
    iget-object v3, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->videoUrl:Ljava/lang/String;

    invoke-static {v2, v3}, Lsilong/gay/MediaDownloadHelper;->parseHlsMedia(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/MediaDownloadHelper$HlsMedia;

    move-result-object v2

    .line 1092
    iget-object v3, v2, Lsilong/gay/MediaDownloadHelper$HlsMedia;->segs:Ljava/util/List;

    invoke-interface {v3}, Ljava/util/List;->isEmpty()Z

    move-result v3

    if-nez v3, :cond_15

    invoke-static {v15, v2, v12, v10, v13}, Lsilong/gay/MediaDownloadHelper;->isAudioOnlyHlsMedia(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$HlsMedia;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z

    move-result v3
    :try_end_c
    .catchall {:try_start_c .. :try_end_c} :catchall_8

    if-nez v3, :cond_15

    .line 1093
    :try_start_d
    iget-object v3, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->videoUrl:Ljava/lang/String;
    :try_end_d
    .catchall {:try_start_d .. :try_end_d} :catchall_6

    .line 1094
    :try_start_e
    iget-object v4, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->audioUrl:Ljava/lang/String;

    invoke-static {v4}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v4
    :try_end_e
    .catchall {:try_start_e .. :try_end_e} :catchall_5

    if-nez v4, :cond_12

    .line 1096
    :try_start_f
    iget-object v4, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->audioUrl:Ljava/lang/String;

    invoke-static {v4, v12, v10, v13, v7}, Lsilong/gay/MediaDownloadHelper;->fetchText(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v4

    .line 1097
    iget-object v1, v1, Lsilong/gay/MediaDownloadHelper$HlsPick;->audioUrl:Ljava/lang/String;

    invoke-static {v4, v1}, Lsilong/gay/MediaDownloadHelper;->parseHlsMedia(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/MediaDownloadHelper$HlsMedia;

    move-result-object v1

    .line 1098
    iget-object v4, v1, Lsilong/gay/MediaDownloadHelper$HlsMedia;->segs:Ljava/util/List;

    invoke-interface {v4}, Ljava/util/List;->isEmpty()Z

    move-result v4
    :try_end_f
    .catchall {:try_start_f .. :try_end_f} :catchall_4

    if-nez v4, :cond_12

    move-object v9, v1

    :catchall_4
    :cond_12
    move-object v5, v2

    move-object/from16 v24, v3

    goto :goto_11

    :catchall_5
    move-object/from16 v21, v2

    move-object/from16 v24, v3

    goto :goto_10

    :catchall_6
    move-object/from16 v21, v2

    goto :goto_10

    :cond_13
    move-object/from16 v27, v6

    move-object/from16 v26, v7

    .line 1105
    :try_start_10
    invoke-static {v1, v2}, Lsilong/gay/MediaDownloadHelper;->parseHlsMedia(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/MediaDownloadHelper$HlsMedia;

    move-result-object v1

    .line 1106
    iget-object v3, v1, Lsilong/gay/MediaDownloadHelper$HlsMedia;->segs:Ljava/util/List;

    invoke-interface {v3}, Ljava/util/List;->isEmpty()Z

    move-result v3

    if-nez v3, :cond_15

    invoke-static {v15, v1, v12, v10, v13}, Lsilong/gay/MediaDownloadHelper;->isAudioOnlyHlsMedia(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$HlsMedia;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z

    move-result v3
    :try_end_10
    .catchall {:try_start_10 .. :try_end_10} :catchall_8

    if-nez v3, :cond_15

    move-object v5, v1

    move-object/from16 v24, v2

    goto :goto_11

    :catchall_7
    move-object/from16 v27, v6

    goto :goto_f

    :cond_14
    move-object/from16 v27, v26

    :goto_f
    move-object/from16 v26, v7

    :catchall_8
    :cond_15
    :goto_10
    move-object/from16 v7, v26

    move-object/from16 v26, v27

    goto/16 :goto_d

    :cond_16
    move-object/from16 v5, v21

    :goto_11
    if-eqz v5, :cond_17

    move-object v7, v9

    move-object/from16 v3, v24

    move-object v9, v5

    goto :goto_12

    .line 1116
    :cond_17
    :try_start_11
    invoke-static {v15, v11, v0, v14, v12}, Lsilong/gay/MediaDownloadHelper;->tryEnqueueDirectVideoCandidate(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_18

    return-void

    .line 1117
    :cond_18
    new-instance v0, Ljava/lang/Exception;

    const-string v1, "\u8bc6\u522b\u5230\u7684\u53ea\u6709\u97f3\u9891\u6d41\uff0c\u6ca1\u6709\u627e\u5230\u89c6\u9891\u753b\u9762\uff0c\u5df2\u53d6\u6d88\u4fdd\u5b58\u65e0\u6548\u6587\u4ef6\uff1b\u8bf7\u5148\u64ad\u653e\u89c6\u9891\u51e0\u79d2\u540e\u91cd\u8bd5"

    invoke-direct {v0, v1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0

    :cond_19
    move-object/from16 v27, v26

    move-object v7, v9

    move-object/from16 v3, v27

    move-object v9, v1

    .line 1121
    :goto_12
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "hls_"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-static {}, Ljava/lang/System;->nanoTime()J

    move-result-wide v4

    invoke-virtual {v1, v4, v5}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v6

    .line 1122
    new-instance v5, Ljava/io/File;

    invoke-virtual/range {p4 .. p4}, Landroid/app/Activity;->getCacheDir()Ljava/io/File;

    move-result-object v1

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v2, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    iget-boolean v4, v9, Lsilong/gay/MediaDownloadHelper$HlsMedia;->fmp4:Z

    if-eqz v4, :cond_1a

    const-string v4, "_v.mp4"

    goto :goto_13

    :cond_1a
    const-string v4, "_v.ts"

    :goto_13
    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-direct {v5, v1, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V
    :try_end_11
    .catchall {:try_start_11 .. :try_end_11} :catchall_1f

    if-eqz v7, :cond_1b

    .line 1123
    :try_start_12
    iget-boolean v1, v7, Lsilong/gay/MediaDownloadHelper$HlsMedia;->fmp4:Z

    if-eqz v1, :cond_1b

    const-string v1, "_a.mp4"

    goto :goto_14

    :cond_1b
    const-string v1, "_a.aac"

    :goto_14
    if-eqz v7, :cond_1c

    .line 1124
    new-instance v2, Ljava/io/File;

    invoke-virtual/range {p4 .. p4}, Landroid/app/Activity;->getCacheDir()Ljava/io/File;

    move-result-object v4

    new-instance v10, Ljava/lang/StringBuilder;

    invoke-direct {v10}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v10, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v10

    invoke-virtual {v10, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-direct {v2, v4, v1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V
    :try_end_12
    .catchall {:try_start_12 .. :try_end_12} :catchall_1e

    move-object/from16 v16, v2

    goto :goto_15

    :cond_1c
    move-object/from16 v16, v20

    .line 1126
    :goto_15
    :try_start_13
    iget-object v1, v9, Lsilong/gay/MediaDownloadHelper$HlsMedia;->segs:Ljava/util/List;

    invoke-interface {v1}, Ljava/util/List;->size()I

    move-result v1

    if-nez v7, :cond_1d

    const/4 v2, 0x0

    goto :goto_16

    :cond_1d
    iget-object v2, v7, Lsilong/gay/MediaDownloadHelper$HlsMedia;->segs:Ljava/util/List;

    invoke-interface {v2}, Ljava/util/List;->size()I

    move-result v2

    :goto_16
    add-int v21, v1, v2

    const/4 v10, 0x0

    filled-new-array {v10}, [I

    move-result-object v18

    .line 1128
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v1, v14}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v24
    :try_end_13
    .catchall {:try_start_13 .. :try_end_13} :catchall_1d

    const/16 v25, 0x0

    move-object v1, v5

    move-object v2, v9

    move-object/from16 v4, p1

    move-object/from16 v26, v5

    move-object/from16 v5, p6

    move-object/from16 v28, v6

    move-object/from16 v6, p2

    move-object/from16 v27, v7

    move-object/from16 v7, p4

    move-object/from16 v29, v8

    move-object/from16 v8, v24

    move-object/from16 v30, v9

    move-object/from16 v31, v17

    move-object/from16 v9, v18

    move v13, v10

    move/from16 v10, v21

    move-object v13, v11

    move/from16 v11, v25

    .line 1129
    :try_start_14
    invoke-static/range {v1 .. v11}, Lsilong/gay/MediaDownloadHelper;->downloadHlsMedia(Ljava/io/File;Lsilong/gay/MediaDownloadHelper$HlsMedia;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;Ljava/lang/String;[III)J

    move-result-wide v1
    :try_end_14
    .catchall {:try_start_14 .. :try_end_14} :catchall_1c

    const-wide/16 v32, 0x0

    cmp-long v1, v1, v32

    if-lez v1, :cond_35

    if-eqz v27, :cond_1e

    move-object/from16 v1, v30

    .line 1132
    :try_start_15
    iget-object v1, v1, Lsilong/gay/MediaDownloadHelper$HlsMedia;->segs:Ljava/util/List;

    invoke-interface {v1}, Ljava/util/List;->size()I

    move-result v11

    move-object/from16 v1, v16

    move-object/from16 v2, v27

    move-object/from16 v3, v23

    move-object/from16 v4, p1

    move-object/from16 v5, p6

    move-object/from16 v6, p2

    move-object/from16 v7, p4

    move-object/from16 v8, v24

    move-object/from16 v9, v18

    move/from16 v10, v21

    invoke-static/range {v1 .. v11}, Lsilong/gay/MediaDownloadHelper;->downloadHlsMedia(Ljava/io/File;Lsilong/gay/MediaDownloadHelper$HlsMedia;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;Ljava/lang/String;[III)J

    move-result-wide v1
    :try_end_15
    .catchall {:try_start_15 .. :try_end_15} :catchall_9

    cmp-long v1, v1, v32

    if-gtz v1, :cond_1e

    move-object/from16 v16, v20

    goto :goto_17

    :catchall_9
    move-exception v0

    move-object/from16 v11, v20

    move-object/from16 v9, v29

    move-object/from16 v10, v31

    goto/16 :goto_28

    .line 1136
    :cond_1e
    :goto_17
    :try_start_16
    new-instance v7, Ljava/io/File;

    invoke-virtual/range {p4 .. p4}, Landroid/app/Activity;->getCacheDir()Ljava/io/File;

    move-result-object v1

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    move-object/from16 v3, v28

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v4, "_out.mp4"

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-direct {v7, v1, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V
    :try_end_16
    .catchall {:try_start_16 .. :try_end_16} :catchall_1c

    .line 1140
    :try_start_17
    invoke-virtual {v7}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v1

    invoke-virtual/range {v26 .. v26}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v2

    if-nez v16, :cond_1f

    move-object/from16 v6, v20

    goto :goto_18

    .line 1141
    :cond_1f
    invoke-virtual/range {v16 .. v16}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v6

    .line 1139
    :goto_18
    invoke-static {v1, v2, v6}, Lsilong/gay/SilongVideoRemuxer;->remuxToMp4(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/SilongVideoRemuxer$Result;

    move-result-object v1

    .line 1142
    iget-boolean v2, v1, Lsilong/gay/SilongVideoRemuxer$Result;->ok:Z
    :try_end_17
    .catchall {:try_start_17 .. :try_end_17} :catchall_1a

    if-eqz v2, :cond_20

    :try_start_18
    invoke-virtual {v7}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v2

    invoke-static {v2}, Lsilong/gay/MediaDownloadHelper;->validateVideoFile(Ljava/lang/String;)Z

    move-result v2
    :try_end_18
    .catchall {:try_start_18 .. :try_end_18} :catchall_a

    if-eqz v2, :cond_20

    move/from16 v9, v19

    goto :goto_19

    :catchall_a
    move-exception v0

    move-object/from16 v11, v20

    move-object/from16 v9, v29

    move-object/from16 v10, v31

    goto/16 :goto_24

    :cond_20
    const/4 v9, 0x0

    :goto_19
    if-eqz v27, :cond_21

    move/from16 v2, v19

    goto :goto_1a

    :cond_21
    const/4 v2, 0x0

    .line 1144
    :goto_1a
    :try_start_19
    iget v4, v1, Lsilong/gay/SilongVideoRemuxer$Result;->audioSamples:I

    if-lez v4, :cond_22

    goto :goto_1b

    :cond_22
    const/16 v19, 0x0

    :goto_1b
    const-string v8, ""
    :try_end_19
    .catchall {:try_start_19 .. :try_end_19} :catchall_1a

    if-eqz v9, :cond_25

    if-eqz v2, :cond_23

    if-eqz v19, :cond_25

    :cond_23
    if-eqz v19, :cond_24

    :try_start_1a
    const-string v0, "\uff08\u5df2\u7528 Media3 \u5408\u5e76\u97f3\u89c6\u9891\u4e3a\u6807\u51c6 MP4\uff0c\u53ef\u76f4\u63a5\u64ad\u653e\uff09"

    goto :goto_1c

    :cond_24
    const-string v0, "\uff08\u5df2\u5c01\u88c5\u4e3a\u6807\u51c6 MP4\uff1b\u6e90\u89c6\u9891\u672c\u8eab\u6ca1\u6709\u97f3\u8f68\uff09"
    :try_end_1a
    .catchall {:try_start_1a .. :try_end_1a} :catchall_a

    :goto_1c
    move-object v8, v0

    move-object v6, v7

    move-object/from16 v11, v20

    move-object/from16 v10, v31

    goto/16 :goto_1f

    .line 1155
    :cond_25
    :try_start_1b
    iget-boolean v2, v1, Lsilong/gay/SilongVideoRemuxer$Result;->ok:Z
    :try_end_1b
    .catchall {:try_start_1b .. :try_end_1b} :catchall_1a

    if-nez v2, :cond_26

    :try_start_1c
    iget-object v2, v1, Lsilong/gay/SilongVideoRemuxer$Result;->error:Ljava/lang/String;

    goto :goto_1d

    :cond_26
    if-nez v9, :cond_27

    const-string v2, "\u5c01\u88c5\u540e\u7684\u89c6\u9891\u8f68\u6821\u9a8c\u5931\u8d25"
    :try_end_1c
    .catchall {:try_start_1c .. :try_end_1c} :catchall_a

    goto :goto_1d

    :cond_27
    :try_start_1d
    const-string v2, "\u97f3\u9891\u8f68\u5408\u5e76\u5931\u8d25"

    :goto_1d
    move-object v9, v2

    .line 1156
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "Media3 remux failed: "

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v4, " v="

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    iget v4, v1, Lsilong/gay/SilongVideoRemuxer$Result;->videoSamples:I

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v4, " a="

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    iget v1, v1, Lsilong/gay/SilongVideoRemuxer$Result;->audioSamples:I

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1
    :try_end_1d
    .catchall {:try_start_1d .. :try_end_1d} :catchall_1a

    move-object/from16 v10, v31

    :try_start_1e
    invoke-static {v10, v1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_1e
    .catchall {:try_start_1e .. :try_end_1e} :catchall_19

    if-nez v27, :cond_29

    .line 1159
    :try_start_1f
    new-instance v11, Ljava/io/File;

    invoke-virtual/range {p4 .. p4}, Landroid/app/Activity;->getCacheDir()Ljava/io/File;

    move-result-object v1

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v3, "_conv.mp4"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-direct {v11, v1, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V
    :try_end_1f
    .catchall {:try_start_1f .. :try_end_1f} :catchall_b

    .line 1160
    :try_start_20
    invoke-static/range {v26 .. v26}, Landroid/net/Uri;->fromFile(Ljava/io/File;)Landroid/net/Uri;

    move-result-object v2

    new-instance v4, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda33;

    invoke-direct {v4}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda33;-><init>()V

    const-wide/16 v5, 0x258

    move-object/from16 v1, p4

    move-object v3, v11

    invoke-static/range {v1 .. v6}, Lsilong/gay/SilongVideoConverter;->convertBlocking(Landroid/content/Context;Landroid/net/Uri;Ljava/io/File;Lsilong/gay/SilongVideoConverter$ProgressListener;J)Z

    move-result v1

    if-eqz v1, :cond_28

    .line 1161
    invoke-virtual {v11}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v1

    invoke-static {v1}, Lsilong/gay/MediaDownloadHelper;->validateVideoFile(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_28

    const-string v8, "\uff08\u5df2\u8f6c\u7801\u4e3a\u6807\u51c6\u901a\u7528 MP4\uff1aH.264 + AAC\uff09"

    move-object v6, v11

    goto :goto_1e

    :cond_28
    move-object/from16 v6, v20

    goto :goto_1e

    :catchall_b
    move-exception v0

    move-object/from16 v11, v20

    goto/16 :goto_22

    :cond_29
    move-object/from16 v6, v20

    move-object v11, v6

    :goto_1e
    if-nez v6, :cond_30

    .line 1167
    invoke-static {v15, v13, v0, v14, v12}, Lsilong/gay/MediaDownloadHelper;->tryEnqueueDirectVideoCandidate(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;)Z

    move-result v0
    :try_end_20
    .catchall {:try_start_20 .. :try_end_20} :catchall_10

    if-eqz v0, :cond_2e

    .line 1195
    :try_start_21
    invoke-virtual/range {v26 .. v26}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_2a

    invoke-virtual/range {v26 .. v26}, Ljava/io/File;->delete()Z
    :try_end_21
    .catchall {:try_start_21 .. :try_end_21} :catchall_c

    :catchall_c
    :cond_2a
    if-eqz v16, :cond_2b

    .line 1196
    :try_start_22
    invoke-virtual/range {v16 .. v16}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_2b

    invoke-virtual/range {v16 .. v16}, Ljava/io/File;->delete()Z
    :try_end_22
    .catchall {:try_start_22 .. :try_end_22} :catchall_d

    .line 1197
    :catchall_d
    :cond_2b
    :try_start_23
    invoke-virtual {v7}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_2c

    invoke-virtual {v7}, Ljava/io/File;->delete()Z
    :try_end_23
    .catchall {:try_start_23 .. :try_end_23} :catchall_e

    :catchall_e
    :cond_2c
    if-eqz v11, :cond_2d

    .line 1198
    :try_start_24
    invoke-virtual {v11}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_2d

    invoke-virtual {v11}, Ljava/io/File;->delete()Z
    :try_end_24
    .catchall {:try_start_24 .. :try_end_24} :catchall_f

    :catchall_f
    :cond_2d
    return-void

    .line 1168
    :cond_2e
    :try_start_25
    new-instance v0, Ljava/lang/Exception;

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "\u97f3\u89c6\u9891\u5408\u5e76\u5931\u8d25\uff08"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-static {v9}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_2f

    const-string v9, "\u672a\u68c0\u6d4b\u5230\u6709\u6548\u89c6\u9891\u6216\u97f3\u9891\u8f68"

    :cond_2f
    invoke-virtual {v1, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, "\uff09\uff0c\u5df2\u53d6\u6d88\u4fdd\u5b58\u65e0\u6548\u6587\u4ef6\uff1b\u8bf7\u5148\u64ad\u653e\u89c6\u9891\u51e0\u79d2\u540e\u91cd\u8bd5\uff0c\u6216\u5728\u4e0b\u8f7d\u7ba1\u7406\u5207\u6362\u539f\u751f\u6a21\u5f0f\u540e\u518d\u8bd5"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-direct {v0, v1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_25
    .catchall {:try_start_25 .. :try_end_25} :catchall_10

    :catchall_10
    move-exception v0

    move-object/from16 v20, v7

    move-object/from16 v9, v29

    goto/16 :goto_28

    .line 1172
    :cond_30
    :goto_1f
    :try_start_26
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-static/range {p7 .. p7}, Lsilong/gay/MediaDownloadHelper;->trimExt(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0
    :try_end_26
    .catchall {:try_start_26 .. :try_end_26} :catchall_18

    move-object/from16 v9, v29

    :try_start_27
    invoke-virtual {v0, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    move-object/from16 v1, v22

    .line 1173
    invoke-static {v15, v0, v1}, Lsilong/gay/MediaDownloadHelper;->openPublicOut(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/SilongDownloadStore$SaveOut;

    move-result-object v0

    .line 1174
    new-instance v2, Ljava/io/FileInputStream;

    invoke-direct {v2, v6}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V
    :try_end_27
    .catchall {:try_start_27 .. :try_end_27} :catchall_17

    const/high16 v3, 0x10000

    :try_start_28
    new-array v3, v3, [B

    .line 1177
    :goto_20
    invoke-virtual {v2, v3}, Ljava/io/InputStream;->read([B)I

    move-result v4

    if-lez v4, :cond_31

    iget-object v5, v0, Lsilong/gay/SilongDownloadStore$SaveOut;->stream:Ljava/io/OutputStream;

    const/4 v12, 0x0

    invoke-virtual {v5, v3, v12, v4}, Ljava/io/OutputStream;->write([BII)V
    :try_end_28
    .catchall {:try_start_28 .. :try_end_28} :catchall_15

    goto :goto_20

    .line 1178
    :cond_31
    :try_start_29
    invoke-virtual {v2}, Ljava/io/InputStream;->close()V
    :try_end_29
    .catchall {:try_start_29 .. :try_end_29} :catchall_11

    .line 1179
    :catchall_11
    :try_start_2a
    invoke-virtual {v0}, Lsilong/gay/SilongDownloadStore$SaveOut;->commit()V

    .line 1180
    iget-object v12, v0, Lsilong/gay/SilongDownloadStore$SaveOut;->path:Ljava/lang/String;

    .line 1181
    iget-object v4, v0, Lsilong/gay/SilongDownloadStore$SaveOut;->name:Ljava/lang/String;

    .line 1182
    invoke-static {v4, v1}, Lsilong/gay/MediaDownloadHelper;->mimeByName(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v17

    .line 1183
    invoke-virtual {v6}, Ljava/io/File;->length()J

    move-result-wide v5

    const/16 v18, 0x1

    move-object/from16 v0, p4

    move-object v1, v4

    move/from16 v2, v21

    move/from16 v3, v21

    move-object/from16 v19, v4

    move-wide v4, v5

    move/from16 v6, v18

    invoke-static/range {v0 .. v6}, Lsilong/gay/MediaDownloadHelper;->updateHlsNotification(Landroid/content/Context;Ljava/lang/String;IIJZ)V

    .line 1185
    new-instance v6, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda1;

    move-object v0, v6

    move-object/from16 v1, p5

    move-object v2, v12

    move-object/from16 v3, v19

    move-object/from16 v4, v17

    move-object/from16 v5, p4

    move-object v12, v6

    move-object v6, v8

    invoke-direct/range {v0 .. v6}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda1;-><init>(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;Ljava/lang/String;)V

    invoke-virtual {v15, v12}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V
    :try_end_2a
    .catchall {:try_start_2a .. :try_end_2a} :catchall_17

    .line 1195
    :try_start_2b
    invoke-virtual/range {v26 .. v26}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_32

    invoke-virtual/range {v26 .. v26}, Ljava/io/File;->delete()Z
    :try_end_2b
    .catchall {:try_start_2b .. :try_end_2b} :catchall_12

    :catchall_12
    :cond_32
    if-eqz v16, :cond_33

    .line 1196
    :try_start_2c
    invoke-virtual/range {v16 .. v16}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_33

    invoke-virtual/range {v16 .. v16}, Ljava/io/File;->delete()Z
    :try_end_2c
    .catchall {:try_start_2c .. :try_end_2c} :catchall_13

    .line 1197
    :catchall_13
    :cond_33
    :try_start_2d
    invoke-virtual {v7}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_34

    invoke-virtual {v7}, Ljava/io/File;->delete()Z
    :try_end_2d
    .catchall {:try_start_2d .. :try_end_2d} :catchall_14

    :catchall_14
    :cond_34
    if-eqz v11, :cond_3c

    .line 1198
    :try_start_2e
    invoke-virtual {v11}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_3c

    :goto_21
    invoke-virtual {v11}, Ljava/io/File;->delete()Z
    :try_end_2e
    .catchall {:try_start_2e .. :try_end_2e} :catchall_27

    goto/16 :goto_2a

    :catchall_15
    move-exception v0

    .line 1178
    :try_start_2f
    invoke-virtual {v2}, Ljava/io/InputStream;->close()V
    :try_end_2f
    .catchall {:try_start_2f .. :try_end_2f} :catchall_16

    :catchall_16
    :try_start_30
    throw v0
    :try_end_30
    .catchall {:try_start_30 .. :try_end_30} :catchall_17

    :catchall_17
    move-exception v0

    goto :goto_24

    :catchall_18
    move-exception v0

    :goto_22
    move-object/from16 v9, v29

    goto :goto_24

    :catchall_19
    move-exception v0

    move-object/from16 v9, v29

    goto :goto_23

    :catchall_1a
    move-exception v0

    move-object/from16 v9, v29

    move-object/from16 v10, v31

    :goto_23
    move-object/from16 v11, v20

    :goto_24
    move-object/from16 v20, v7

    goto/16 :goto_28

    :cond_35
    move-object/from16 v9, v29

    move-object/from16 v10, v31

    .line 1130
    :try_start_31
    new-instance v0, Ljava/lang/Exception;

    const-string v1, "\u89c6\u9891\u5206\u7247\u4e0b\u8f7d\u4e3a\u7a7a"

    invoke-direct {v0, v1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_31
    .catchall {:try_start_31 .. :try_end_31} :catchall_1b

    :catchall_1b
    move-exception v0

    goto :goto_25

    :catchall_1c
    move-exception v0

    move-object/from16 v9, v29

    move-object/from16 v10, v31

    goto :goto_25

    :catchall_1d
    move-exception v0

    move-object/from16 v26, v5

    move-object v9, v8

    move-object v13, v11

    move-object/from16 v10, v17

    :goto_25
    move-object/from16 v11, v20

    goto :goto_28

    :catchall_1e
    move-exception v0

    move-object/from16 v26, v5

    move-object v9, v8

    move-object v13, v11

    move-object/from16 v10, v17

    move-object/from16 v11, v20

    move-object/from16 v16, v11

    goto :goto_28

    :cond_36
    move-object v9, v8

    move-object v13, v11

    move-object/from16 v10, v17

    .line 1064
    :try_start_32
    new-instance v0, Ljava/lang/Exception;

    const-string v1, "\u64ad\u653e\u5217\u8868\u91cc\u6ca1\u6709\u89c6\u9891\u5206\u7247"

    invoke-direct {v0, v1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0

    :catchall_1f
    move-exception v0

    goto :goto_26

    :catchall_20
    move-exception v0

    move-object/from16 v20, v4

    :goto_26
    move-object v9, v8

    move-object v13, v11

    move-object/from16 v10, v17

    goto :goto_27

    :cond_37
    move-object v9, v8

    move-object v13, v11

    move-object/from16 v10, v17

    const/16 v20, 0x0

    .line 1041
    new-instance v0, Ljava/lang/Exception;

    const-string v1, "\u6ca1\u6709\u53ef\u7528\u7684\u89c6\u9891\u6d41\u5730\u5740"

    invoke-direct {v0, v1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_32
    .catchall {:try_start_32 .. :try_end_32} :catchall_21

    :catchall_21
    move-exception v0

    goto :goto_27

    :catchall_22
    move-exception v0

    move-object v9, v8

    move-object v13, v11

    move-object/from16 v10, v17

    const/16 v20, 0x0

    goto :goto_27

    :catchall_23
    move-exception v0

    move-object v10, v9

    move-object v13, v11

    const/16 v20, 0x0

    move-object v9, v8

    :goto_27
    move-object/from16 v11, v20

    move-object/from16 v16, v11

    move-object/from16 v26, v16

    :goto_28
    :try_start_33
    const-string v1, "HLS download failed"

    .line 1190
    invoke-static {v10, v1, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 1191
    invoke-virtual {v0}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v1

    if-nez v1, :cond_38

    invoke-virtual {v0}, Ljava/lang/Throwable;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_29

    :cond_38
    invoke-virtual {v0}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v0

    :goto_29
    move-object v7, v0

    .line 1192
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v0, v14}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    const/4 v2, 0x0

    const/4 v3, 0x0

    const-wide/16 v4, 0x0

    const/4 v6, 0x0

    move-object/from16 v0, p4

    invoke-static/range {v0 .. v6}, Lsilong/gay/MediaDownloadHelper;->updateHlsNotification(Landroid/content/Context;Ljava/lang/String;IIJZ)V

    .line 1193
    new-instance v0, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda2;

    invoke-direct {v0, v13, v7}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda2;-><init>(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;)V

    invoke-virtual {v15, v0}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V
    :try_end_33
    .catchall {:try_start_33 .. :try_end_33} :catchall_28

    if-eqz v26, :cond_39

    .line 1195
    :try_start_34
    invoke-virtual/range {v26 .. v26}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_39

    invoke-virtual/range {v26 .. v26}, Ljava/io/File;->delete()Z
    :try_end_34
    .catchall {:try_start_34 .. :try_end_34} :catchall_24

    :catchall_24
    :cond_39
    if-eqz v16, :cond_3a

    .line 1196
    :try_start_35
    invoke-virtual/range {v16 .. v16}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_3a

    invoke-virtual/range {v16 .. v16}, Ljava/io/File;->delete()Z
    :try_end_35
    .catchall {:try_start_35 .. :try_end_35} :catchall_25

    :catchall_25
    :cond_3a
    if-eqz v20, :cond_3b

    .line 1197
    :try_start_36
    invoke-virtual/range {v20 .. v20}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_3b

    invoke-virtual/range {v20 .. v20}, Ljava/io/File;->delete()Z
    :try_end_36
    .catchall {:try_start_36 .. :try_end_36} :catchall_26

    :catchall_26
    :cond_3b
    if-eqz v11, :cond_3c

    .line 1198
    :try_start_37
    invoke-virtual {v11}, Ljava/io/File;->exists()Z

    move-result v0
    :try_end_37
    .catchall {:try_start_37 .. :try_end_37} :catchall_27

    if-eqz v0, :cond_3c

    goto/16 :goto_21

    :catchall_27
    :cond_3c
    :goto_2a
    return-void

    :catchall_28
    move-exception v0

    if-eqz v26, :cond_3d

    .line 1195
    :try_start_38
    invoke-virtual/range {v26 .. v26}, Ljava/io/File;->exists()Z

    move-result v1

    if-eqz v1, :cond_3d

    invoke-virtual/range {v26 .. v26}, Ljava/io/File;->delete()Z
    :try_end_38
    .catchall {:try_start_38 .. :try_end_38} :catchall_29

    :catchall_29
    :cond_3d
    if-eqz v16, :cond_3e

    .line 1196
    :try_start_39
    invoke-virtual/range {v16 .. v16}, Ljava/io/File;->exists()Z

    move-result v1

    if-eqz v1, :cond_3e

    invoke-virtual/range {v16 .. v16}, Ljava/io/File;->delete()Z
    :try_end_39
    .catchall {:try_start_39 .. :try_end_39} :catchall_2a

    :catchall_2a
    :cond_3e
    if-eqz v20, :cond_3f

    .line 1197
    :try_start_3a
    invoke-virtual/range {v20 .. v20}, Ljava/io/File;->exists()Z

    move-result v1

    if-eqz v1, :cond_3f

    invoke-virtual/range {v20 .. v20}, Ljava/io/File;->delete()Z
    :try_end_3a
    .catchall {:try_start_3a .. :try_end_3a} :catchall_2b

    :catchall_2b
    :cond_3f
    if-eqz v11, :cond_40

    .line 1198
    :try_start_3b
    invoke-virtual {v11}, Ljava/io/File;->exists()Z

    move-result v1

    if-eqz v1, :cond_40

    invoke-virtual {v11}, Ljava/io/File;->delete()Z
    :try_end_3b
    .catchall {:try_start_3b .. :try_end_3b} :catchall_2c

    .line 1199
    :catchall_2c
    :cond_40
    throw v0
.end method

.method static synthetic lambda$startStreamDownload$22(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;J)V
    .locals 0

    .line 1952
    invoke-interface {p0, p1, p2, p3}, Lsilong/gay/MediaDownloadHelper$Host;->onFileSaved(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    new-instance p1, Ljava/lang/StringBuilder;

    const-string p3, "\u5df2\u4fdd\u5b58\u5230 "

    invoke-direct {p1, p3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p2, " \u00b7 "

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-static {p4, p5}, Lsilong/gay/MediaDownloadHelper;->humanSize(J)Ljava/lang/String;

    move-result-object p2

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p0, p1}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$startStreamDownload$23(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;)V
    .locals 2

    .line 1955
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u4fdd\u5b58\u5931\u8d25\uff1a"

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p0, p1}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$startStreamDownload$24(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;Ljava/lang/String;Ljava/lang/String;Lsilong/gay/MediaDownloadHelper$Host;)V
    .locals 15

    move-object/from16 v1, p4

    const/4 v2, 0x0

    .line 1930
    :try_start_0
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->openConn(Ljava/lang/String;)Ljava/net/URLConnection;

    move-result-object v0

    const/16 v3, 0x3a98

    .line 1931
    invoke-virtual {v0, v3}, Ljava/net/URLConnection;->setConnectTimeout(I)V

    const/16 v3, 0x7530

    .line 1932
    invoke-virtual {v0, v3}, Ljava/net/URLConnection;->setReadTimeout(I)V

    .line 1933
    instance-of v3, v0, Ljava/net/HttpURLConnection;

    if-eqz v3, :cond_2

    .line 1934
    move-object v3, v0

    check-cast v3, Ljava/net/HttpURLConnection;

    const/4 v4, 0x1

    .line 1935
    invoke-virtual {v3, v4}, Ljava/net/HttpURLConnection;->setInstanceFollowRedirects(Z)V

    .line 1936
    invoke-static/range {p1 .. p1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_0

    const-string v4, "Referer"

    move-object/from16 v5, p1

    invoke-virtual {v3, v4, v5}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 1937
    :cond_0
    invoke-static/range {p2 .. p2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_1

    const-string v4, "Cookie"

    move-object/from16 v5, p2

    invoke-virtual {v3, v4, v5}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 1938
    :cond_1
    invoke-static/range {p3 .. p3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_2

    const-string v4, "User-Agent"

    move-object/from16 v5, p3

    invoke-virtual {v3, v4, v5}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 1941
    :cond_2
    invoke-virtual {v0}, Ljava/net/URLConnection;->getInputStream()Ljava/io/InputStream;

    move-result-object v3
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_2

    .line 1942
    :try_start_1
    invoke-static/range {p4 .. p6}, Lsilong/gay/MediaDownloadHelper;->openPublicOut(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/SilongDownloadStore$SaveOut;

    move-result-object v0

    .line 1943
    iget-object v4, v0, Lsilong/gay/SilongDownloadStore$SaveOut;->stream:Ljava/io/OutputStream;
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    const v5, 0x8000

    :try_start_2
    new-array v5, v5, [B

    const-wide/16 v6, 0x0

    move-wide v13, v6

    .line 1945
    :goto_0
    invoke-virtual {v3, v5}, Ljava/io/InputStream;->read([B)I

    move-result v6

    if-lez v6, :cond_3

    const/4 v7, 0x0

    invoke-virtual {v4, v5, v7, v6}, Ljava/io/OutputStream;->write([BII)V

    int-to-long v6, v6

    add-long/2addr v13, v6

    goto :goto_0

    .line 1946
    :cond_3
    invoke-virtual {v4}, Ljava/io/OutputStream;->flush()V

    invoke-virtual {v4}, Ljava/io/OutputStream;->close()V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    :try_start_3
    iput-object v2, v0, Lsilong/gay/SilongDownloadStore$SaveOut;->stream:Ljava/io/OutputStream;

    invoke-virtual {v3}, Ljava/io/InputStream;->close()V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_1

    .line 1947
    :try_start_4
    invoke-virtual {v0}, Lsilong/gay/SilongDownloadStore$SaveOut;->commit()V

    .line 1948
    iget-object v10, v0, Lsilong/gay/SilongDownloadStore$SaveOut;->path:Ljava/lang/String;

    .line 1949
    iget-object v11, v0, Lsilong/gay/SilongDownloadStore$SaveOut;->name:Ljava/lang/String;

    move-object/from16 v0, p6

    .line 1951
    invoke-static {v11, v0}, Lsilong/gay/MediaDownloadHelper;->mimeByName(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v12

    .line 1952
    new-instance v0, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda12;

    move-object v8, v0

    move-object/from16 v9, p7

    invoke-direct/range {v8 .. v14}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda12;-><init>(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;J)V

    invoke-virtual {v1, v0}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_2

    goto :goto_4

    :catchall_0
    move-exception v0

    goto :goto_1

    :catchall_1
    move-exception v0

    move-object v4, v2

    :goto_1
    move-object v2, v3

    goto :goto_2

    :catchall_2
    move-exception v0

    move-object v4, v2

    .line 1954
    :goto_2
    :try_start_5
    invoke-virtual {v0}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v3

    if-nez v3, :cond_4

    invoke-virtual {v0}, Ljava/lang/Throwable;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_3

    :cond_4
    invoke-virtual {v0}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v0

    .line 1955
    :goto_3
    new-instance v3, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda13;

    move-object/from16 v5, p7

    invoke-direct {v3, v5, v0}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda13;-><init>(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;)V

    invoke-virtual {v1, v3}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_5

    if-eqz v2, :cond_5

    .line 1957
    :try_start_6
    invoke-virtual {v2}, Ljava/io/InputStream;->close()V
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_3

    :catchall_3
    :cond_5
    if-eqz v4, :cond_6

    .line 1958
    :try_start_7
    invoke-virtual {v4}, Ljava/io/OutputStream;->close()V
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_4

    :catchall_4
    :cond_6
    :goto_4
    return-void

    :catchall_5
    move-exception v0

    if-eqz v2, :cond_7

    .line 1957
    :try_start_8
    invoke-virtual {v2}, Ljava/io/InputStream;->close()V
    :try_end_8
    .catchall {:try_start_8 .. :try_end_8} :catchall_6

    :catchall_6
    :cond_7
    if-eqz v4, :cond_8

    .line 1958
    :try_start_9
    invoke-virtual {v4}, Ljava/io/OutputStream;->close()V
    :try_end_9
    .catchall {:try_start_9 .. :try_end_9} :catchall_7

    .line 1959
    :catchall_7
    :cond_8
    throw v0
.end method

.method static synthetic lambda$startToolDownload$25(Lsilong/gay/MediaDownloadHelper$Host;)V
    .locals 1

    const-string v0, "\u4e0b\u8f7d\u94fe\u63a5\u65e0\u6548"

    .line 2100
    invoke-interface {p0, v0}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$startToolDownload$26(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;)V
    .locals 2

    const-string v0, "\u5df3\u6cf7\u6781\u901f\u4e0b\u8f7d\uff1a\u6b63\u5728\u6821\u9a8c\u5e76\u4fdd\u5b58 "

    .line 2121
    :try_start_0
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string v0, "\u2026"

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p0, p1}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    return-void
.end method

.method static synthetic lambda$startToolDownload$27(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;)V
    .locals 2

    .line 2126
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u4fdd\u5b58\u5931\u8d25\uff1a"

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p0, p1}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$startTwitterUpgradeSave$19(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$MediaItem;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Ljava/lang/String;)V
    .locals 1

    :try_start_0
    const-string v0, "X \u89c6\u9891\u76f4\u94fe\u89e3\u6790\u5931\u8d25\uff0c\u5c1d\u8bd5\u6309\u5f53\u524d\u9875\u9762\u5730\u5740\u4e0b\u8f7d\u5e76\u81ea\u52a8\u5408\u5e76\u2026"

    .line 1289
    invoke-static {p0, v0}, Lsilong/gay/MediaDownloadHelper;->toast(Landroid/app/Activity;Ljava/lang/String;)V

    const-string v0, "twitter_resolved"

    .line 1290
    iput-object v0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->source:Ljava/lang/String;

    .line 1291
    invoke-static {p0, p2, p3, p1, p4}, Lsilong/gay/MediaDownloadHelper;->performSave(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_0

    :catchall_0
    move-exception p0

    const-string p1, "SilongMediaDl"

    const-string p2, "twitter fallback save"

    .line 1292
    invoke-static {p1, p2, p0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    :goto_0
    return-void
.end method

.method static synthetic lambda$startTwitterUpgradeSave$20(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Landroid/webkit/WebView;)V
    .locals 7

    .line 1285
    invoke-static {p5}, Lsilong/gay/MediaDownloadHelper;->trimExt(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v5

    move-object v0, p0

    move-object v1, p1

    move-object v2, p2

    move-object v3, p3

    move-object v4, p4

    move-object v6, p6

    invoke-static/range {v0 .. v6}, Lsilong/gay/MediaDownloadHelper;->enqueueResolvedTwitter(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z

    move-result p3

    if-nez p3, :cond_0

    .line 1287
    new-instance p3, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda3;

    move-object v0, p3

    move-object v1, p0

    move-object v2, p2

    move-object v3, p1

    move-object v4, p7

    move-object v5, p5

    invoke-direct/range {v0 .. v5}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda3;-><init>(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$MediaItem;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Ljava/lang/String;)V

    invoke-virtual {p0, p3}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V

    :cond_0
    return-void
.end method

.method static synthetic lambda$tryEnqueueDirectVideoCandidate$21(Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    .locals 1

    :try_start_0
    const-string v0, "\u5df2\u627e\u5230\u539f\u59cb\u89c6\u9891\u6587\u4ef6\u76f4\u94fe\uff0c\u4ea4\u7ed9\u7cfb\u7edf\u4e0b\u8f7d\u5668\u4fdd\u5b58\u2026"

    .line 1772
    invoke-interface {p0, v0}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    .line 1773
    invoke-interface/range {p0 .. p5}, Lsilong/gay/MediaDownloadHelper$Host;->enqueueDownload(Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_0

    :catchall_0
    move-exception p0

    const-string p1, "SilongMediaDl"

    const-string p2, "direct candidate enqueue"

    .line 1774
    invoke-static {p1, p2, p0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    :goto_0
    return-void
.end method

.method static synthetic lambda$trySegmentedDownload$30([JI[J[Ljava/io/File;Lsilong/gay/MediaDownloadHelper$DlProbe;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/util/concurrent/atomic/AtomicLong;JLandroid/app/Activity;Ljava/lang/String;Ljava/util/concurrent/atomic/AtomicBoolean;Ljava/util/concurrent/atomic/AtomicReference;Ljava/util/concurrent/CountDownLatch;)V
    .locals 34

    move-object/from16 v1, p14

    .line 2244
    aget-wide v2, p0, p1

    aget-wide v4, p2, p1

    .line 2245
    aget-object v6, p3, p1

    .line 2246
    invoke-virtual {v6}, Ljava/io/File;->isFile()Z

    move-result v0

    if-eqz v0, :cond_0

    invoke-virtual {v6}, Ljava/io/File;->length()J

    move-result-wide v9

    goto :goto_0

    :cond_0
    const-wide/16 v9, 0x0

    :goto_0
    add-long/2addr v2, v9

    const/4 v10, 0x0

    :goto_1
    cmp-long v0, v2, v4

    if-gtz v0, :cond_14

    const/4 v12, 0x1

    move-object/from16 v14, p4

    .line 2253
    :try_start_0
    iget-object v0, v14, Lsilong/gay/MediaDownloadHelper$DlProbe;->finalUrl:Ljava/lang/String;

    invoke-static {v0}, Lsilong/gay/MediaDownloadHelper;->openConn(Ljava/lang/String;)Ljava/net/URLConnection;

    move-result-object v0

    .line 2254
    instance-of v15, v0, Ljava/net/HttpURLConnection;

    if-eqz v15, :cond_9

    .line 2255
    move-object v15, v0

    check-cast v15, Ljava/net/HttpURLConnection;
    :try_end_0
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_0 .. :try_end_0} :catch_7
    .catchall {:try_start_0 .. :try_end_0} :catchall_c

    .line 2256
    :try_start_1
    invoke-virtual {v15, v12}, Ljava/net/HttpURLConnection;->setInstanceFollowRedirects(Z)V

    const/16 v0, 0x4e20

    .line 2257
    invoke-virtual {v15, v0}, Ljava/net/HttpURLConnection;->setConnectTimeout(I)V

    const v0, 0xafc8

    .line 2258
    invoke-virtual {v15, v0}, Ljava/net/HttpURLConnection;->setReadTimeout(I)V

    const-string v0, "User-Agent"

    move-object/from16 v7, p5

    .line 2259
    invoke-virtual {v15, v0, v7}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    const-string v0, "Accept"

    const-string v8, "*/*"

    .line 2260
    invoke-virtual {v15, v0, v8}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    const-string v0, "Accept-Encoding"

    const-string v8, "identity"

    .line 2261
    invoke-virtual {v15, v0, v8}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    const-string v0, "Range"

    .line 2262
    new-instance v8, Ljava/lang/StringBuilder;

    invoke-direct {v8}, Ljava/lang/StringBuilder;-><init>()V

    const-string v13, "bytes="

    invoke-virtual {v8, v13}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v8

    invoke-virtual {v8, v2, v3}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v8

    const-string v13, "-"

    invoke-virtual {v8, v13}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v8

    invoke-virtual {v8, v4, v5}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v8

    invoke-virtual {v8}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v8

    invoke-virtual {v15, v0, v8}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 2263
    invoke-static/range {p6 .. p6}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0
    :try_end_1
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_1 .. :try_end_1} :catch_5
    .catchall {:try_start_1 .. :try_end_1} :catchall_a

    if-nez v0, :cond_1

    :try_start_2
    const-string v0, "Referer"
    :try_end_2
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_2 .. :try_end_2} :catch_5
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    move-object/from16 v8, p6

    :try_start_3
    invoke-virtual {v15, v0, v8}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V
    :try_end_3
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_3 .. :try_end_3} :catch_5
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    goto :goto_3

    :catchall_0
    move-exception v0

    goto :goto_2

    :catchall_1
    move-exception v0

    move-object/from16 v8, p6

    :goto_2
    move-wide/from16 v25, v4

    move-object/from16 v20, v6

    move v5, v12

    const/4 v9, 0x0

    const/4 v11, 0x0

    move-object/from16 v4, p8

    goto/16 :goto_f

    :cond_1
    move-object/from16 v8, p6

    .line 2264
    :goto_3
    :try_start_4
    invoke-static/range {p7 .. p7}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0
    :try_end_4
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_4 .. :try_end_4} :catch_5
    .catchall {:try_start_4 .. :try_end_4} :catchall_9

    if-nez v0, :cond_2

    :try_start_5
    const-string v0, "Cookie"
    :try_end_5
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_5 .. :try_end_5} :catch_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_2

    move-object/from16 v13, p7

    :try_start_6
    invoke-virtual {v15, v0, v13}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V
    :try_end_6
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_6 .. :try_end_6} :catch_5
    .catchall {:try_start_6 .. :try_end_6} :catchall_0

    goto :goto_4

    :catchall_2
    move-exception v0

    move-object/from16 v13, p7

    goto :goto_2

    :cond_2
    move-object/from16 v13, p7

    .line 2265
    :goto_4
    :try_start_7
    invoke-virtual {v15}, Ljava/net/HttpURLConnection;->getResponseCode()I

    move-result v0

    const/16 v11, 0xc8

    if-eq v0, v11, :cond_8

    const/16 v11, 0xce

    if-ne v0, v11, :cond_7

    .line 2268
    invoke-virtual {v15}, Ljava/net/HttpURLConnection;->getInputStream()Ljava/io/InputStream;

    move-result-object v11
    :try_end_7
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_7 .. :try_end_7} :catch_5
    .catchall {:try_start_7 .. :try_end_7} :catchall_9

    .line 2269
    :try_start_8
    new-instance v9, Ljava/io/FileOutputStream;

    invoke-direct {v9, v6, v12}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;Z)V
    :try_end_8
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_8 .. :try_end_8} :catch_3
    .catchall {:try_start_8 .. :try_end_8} :catchall_7

    const/high16 v0, 0x10000

    :try_start_9
    new-array v0, v0, [B
    :try_end_9
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_9 .. :try_end_9} :catch_2
    .catchall {:try_start_9 .. :try_end_9} :catchall_6

    const-wide/16 v17, 0x0

    :goto_5
    cmp-long v19, v2, v4

    if-gtz v19, :cond_5

    .line 2272
    :try_start_a
    invoke-virtual {v11, v0}, Ljava/io/InputStream;->read([B)I

    move-result v12
    :try_end_a
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_a .. :try_end_a} :catch_1
    .catchall {:try_start_a .. :try_end_a} :catchall_6

    if-lez v12, :cond_5

    move-object/from16 v20, v6

    int-to-long v6, v12

    sub-long v21, v4, v2

    const-wide/16 v23, 0x1

    move-wide/from16 v25, v4

    add-long v4, v21, v23

    .line 2273
    :try_start_b
    invoke-static {v6, v7, v4, v5}, Ljava/lang/Math;->min(JJ)J

    move-result-wide v4

    long-to-int v4, v4

    if-gtz v4, :cond_3

    goto :goto_6

    :cond_3
    const/4 v5, 0x0

    .line 2275
    invoke-virtual {v9, v0, v5, v4}, Ljava/io/FileOutputStream;->write([BII)V
    :try_end_b
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_b .. :try_end_b} :catch_1
    .catchall {:try_start_b .. :try_end_b} :catchall_3

    int-to-long v6, v4

    add-long/2addr v2, v6

    move-object/from16 v4, p8

    .line 2277
    :try_start_c
    invoke-virtual {v4, v6, v7}, Ljava/util/concurrent/atomic/AtomicLong;->addAndGet(J)J

    move-result-wide v31

    .line 2278
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v6

    sub-long v21, v6, v17

    const-wide/16 v23, 0x28a

    cmp-long v12, v21, v23

    if-lez v12, :cond_4

    const-wide/16 v16, 0x64

    mul-long v16, v16, v31

    move-wide/from16 v21, v6

    .line 2281
    div-long v5, v16, p9

    const-wide/16 v12, 0x63

    invoke-static {v12, v13, v5, v6}, Ljava/lang/Math;->min(JJ)J

    move-result-wide v5

    long-to-int v5, v5

    const/16 v30, 0x64

    const/16 v33, 0x0

    move-object/from16 v27, p11

    move-object/from16 v28, p12

    move/from16 v29, v5

    .line 2282
    invoke-static/range {v27 .. v33}, Lsilong/gay/MediaDownloadHelper;->updateHlsNotification(Landroid/content/Context;Ljava/lang/String;IIJZ)V

    move-wide/from16 v17, v21

    :cond_4
    move-object/from16 v7, p5

    move-object/from16 v13, p7

    move-object/from16 v6, v20

    move-wide/from16 v4, v25

    const/4 v12, 0x1

    goto :goto_5

    :catchall_3
    move-exception v0

    goto :goto_7

    :cond_5
    move-wide/from16 v25, v4

    move-object/from16 v20, v6

    :goto_6
    move-object/from16 v4, p8

    .line 2285
    invoke-virtual {v9}, Ljava/io/FileOutputStream;->flush()V

    invoke-virtual {v9}, Ljava/io/FileOutputStream;->close()V
    :try_end_c
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_c .. :try_end_c} :catch_1
    .catchall {:try_start_c .. :try_end_c} :catchall_5

    .line 2286
    :try_start_d
    invoke-virtual {v11}, Ljava/io/InputStream;->close()V
    :try_end_d
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_d .. :try_end_d} :catch_0
    .catchall {:try_start_d .. :try_end_d} :catchall_4

    .line 2287
    :try_start_e
    invoke-virtual {v15}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_e
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_e .. :try_end_e} :catch_4
    .catchall {:try_start_e .. :try_end_e} :catchall_8

    if-gtz v19, :cond_c

    add-int/lit8 v10, v10, 0x1

    const/4 v5, 0x5

    if-ge v10, v5, :cond_6

    const-wide/16 v5, 0x190

    int-to-long v11, v10

    mul-long/2addr v11, v5

    .line 2291
    :try_start_f
    invoke-static {v11, v12}, Ljava/lang/Thread;->sleep(J)V
    :try_end_f
    .catchall {:try_start_f .. :try_end_f} :catchall_10

    goto/16 :goto_10

    .line 2290
    :cond_6
    :try_start_10
    new-instance v0, Ljava/lang/Exception;

    const-string v5, "\u8fde\u63a5\u63d0\u524d\u7ed3\u675f"

    invoke-direct {v0, v5}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_10
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_10 .. :try_end_10} :catch_6
    .catchall {:try_start_10 .. :try_end_10} :catchall_b

    :catchall_4
    move-exception v0

    goto :goto_9

    :catch_0
    move-object/from16 v2, p13

    const/4 v3, 0x1

    goto :goto_a

    :catchall_5
    move-exception v0

    goto :goto_8

    :catch_1
    move-object/from16 v2, p13

    const/4 v3, 0x1

    goto/16 :goto_12

    :catchall_6
    move-exception v0

    move-wide/from16 v25, v4

    move-object/from16 v20, v6

    :goto_7
    move-object/from16 v4, p8

    :goto_8
    const/4 v5, 0x1

    goto/16 :goto_f

    :catch_2
    move-object/from16 v2, p13

    move v3, v12

    goto/16 :goto_12

    :catchall_7
    move-exception v0

    move-wide/from16 v25, v4

    move-object/from16 v20, v6

    move-object/from16 v4, p8

    :goto_9
    const/4 v5, 0x1

    const/4 v9, 0x0

    goto/16 :goto_f

    :catch_3
    move-object/from16 v2, p13

    move v3, v12

    :goto_a
    const/4 v9, 0x0

    goto/16 :goto_12

    :cond_7
    move-wide/from16 v25, v4

    move-object/from16 v20, v6

    move-object/from16 v4, p8

    .line 2267
    :try_start_11
    new-instance v5, Ljava/lang/Exception;

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6}, Ljava/lang/StringBuilder;-><init>()V

    const-string v7, "HTTP "

    invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v6

    invoke-virtual {v6, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v5, v0}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v5

    :cond_8
    move-wide/from16 v25, v4

    move-object/from16 v20, v6

    move-object/from16 v4, p8

    .line 2266
    new-instance v0, Lsilong/gay/MediaDownloadHelper$RangeUnsupported;

    invoke-direct {v0}, Lsilong/gay/MediaDownloadHelper$RangeUnsupported;-><init>()V

    throw v0
    :try_end_11
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_11 .. :try_end_11} :catch_4
    .catchall {:try_start_11 .. :try_end_11} :catchall_8

    :catchall_8
    move-exception v0

    goto :goto_c

    :catch_4
    move-object/from16 v2, p13

    const/4 v3, 0x1

    goto :goto_d

    :catchall_9
    move-exception v0

    goto :goto_b

    :catchall_a
    move-exception v0

    move-object/from16 v8, p6

    :goto_b
    move-wide/from16 v25, v4

    move-object/from16 v20, v6

    move-object/from16 v4, p8

    :goto_c
    const/4 v5, 0x1

    const/4 v9, 0x0

    const/4 v11, 0x0

    goto :goto_f

    :catch_5
    move-object/from16 v2, p13

    move v3, v12

    :goto_d
    const/4 v9, 0x0

    const/4 v11, 0x0

    goto :goto_12

    :cond_9
    move-object/from16 v8, p6

    move-wide/from16 v25, v4

    move-object/from16 v20, v6

    move-object/from16 v4, p8

    .line 2254
    :try_start_12
    new-instance v0, Ljava/lang/Exception;

    const-string v5, "\u975e HTTP \u8d44\u6e90"

    invoke-direct {v0, v5}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_12
    .catch Lsilong/gay/MediaDownloadHelper$RangeUnsupported; {:try_start_12 .. :try_end_12} :catch_6
    .catchall {:try_start_12 .. :try_end_12} :catchall_b

    :catchall_b
    move-exception v0

    goto :goto_e

    :catch_6
    move-object/from16 v2, p13

    const/4 v3, 0x1

    goto :goto_11

    :catchall_c
    move-exception v0

    move-object/from16 v8, p6

    move-wide/from16 v25, v4

    move-object/from16 v20, v6

    move-object/from16 v4, p8

    :goto_e
    const/4 v5, 0x1

    const/4 v9, 0x0

    const/4 v11, 0x0

    const/4 v15, 0x0

    :goto_f
    add-int/2addr v10, v5

    const/4 v5, 0x0

    .line 2298
    :try_start_13
    invoke-static {v1, v5, v0}, Lsilong/gay/ReadabilityExtractor$$ExternalSyntheticBackport0;->m(Ljava/util/concurrent/atomic/AtomicReference;Ljava/lang/Object;Ljava/lang/Object;)Z
    :try_end_13
    .catchall {:try_start_13 .. :try_end_13} :catchall_14

    const/4 v5, 0x5

    if-ge v10, v5, :cond_d

    const-wide/16 v5, 0x1c2

    int-to-long v12, v10

    mul-long/2addr v12, v5

    .line 2300
    :try_start_14
    invoke-static {v12, v13}, Ljava/lang/Thread;->sleep(J)V
    :try_end_14
    .catchall {:try_start_14 .. :try_end_14} :catchall_d

    :catchall_d
    if-eqz v9, :cond_a

    .line 2302
    :try_start_15
    invoke-virtual {v9}, Ljava/io/FileOutputStream;->close()V
    :try_end_15
    .catchall {:try_start_15 .. :try_end_15} :catchall_e

    :catchall_e
    :cond_a
    if-eqz v11, :cond_b

    .line 2303
    :try_start_16
    invoke-virtual {v11}, Ljava/io/InputStream;->close()V
    :try_end_16
    .catchall {:try_start_16 .. :try_end_16} :catchall_f

    :catchall_f
    :cond_b
    if-eqz v15, :cond_c

    .line 2304
    :try_start_17
    invoke-virtual {v15}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_17
    .catchall {:try_start_17 .. :try_end_17} :catchall_10

    :catchall_10
    :cond_c
    :goto_10
    move-object/from16 v6, v20

    move-wide/from16 v4, v25

    goto/16 :goto_1

    .line 2299
    :cond_d
    :try_start_18
    throw v0

    :catch_7
    move-object/from16 v2, p13

    move v3, v12

    :goto_11
    const/4 v9, 0x0

    const/4 v11, 0x0

    const/4 v15, 0x0

    .line 2294
    :goto_12
    invoke-virtual {v2, v3}, Ljava/util/concurrent/atomic/AtomicBoolean;->set(Z)V
    :try_end_18
    .catchall {:try_start_18 .. :try_end_18} :catchall_14

    if-eqz v9, :cond_e

    .line 2302
    :try_start_19
    invoke-virtual {v9}, Ljava/io/FileOutputStream;->close()V
    :try_end_19
    .catchall {:try_start_19 .. :try_end_19} :catchall_11

    :catchall_11
    :cond_e
    if-eqz v11, :cond_f

    .line 2303
    :try_start_1a
    invoke-virtual {v11}, Ljava/io/InputStream;->close()V
    :try_end_1a
    .catchall {:try_start_1a .. :try_end_1a} :catchall_12

    :catchall_12
    :cond_f
    if-eqz v15, :cond_10

    .line 2304
    :try_start_1b
    invoke-virtual {v15}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_1b
    .catchall {:try_start_1b .. :try_end_1b} :catchall_13

    .line 2310
    :catchall_13
    :cond_10
    invoke-virtual/range {p15 .. p15}, Ljava/util/concurrent/CountDownLatch;->countDown()V

    return-void

    :catchall_14
    move-exception v0

    if-eqz v9, :cond_11

    .line 2302
    :try_start_1c
    invoke-virtual {v9}, Ljava/io/FileOutputStream;->close()V
    :try_end_1c
    .catchall {:try_start_1c .. :try_end_1c} :catchall_15

    :catchall_15
    :cond_11
    if-eqz v11, :cond_12

    .line 2303
    :try_start_1d
    invoke-virtual {v11}, Ljava/io/InputStream;->close()V
    :try_end_1d
    .catchall {:try_start_1d .. :try_end_1d} :catchall_16

    :catchall_16
    :cond_12
    if-eqz v15, :cond_13

    .line 2304
    :try_start_1e
    invoke-virtual {v15}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_1e
    .catchall {:try_start_1e .. :try_end_1e} :catchall_17

    .line 2305
    :catchall_17
    :cond_13
    :try_start_1f
    throw v0
    :try_end_1f
    .catchall {:try_start_1f .. :try_end_1f} :catchall_18

    :catchall_18
    move-exception v0

    move-object v2, v0

    const/4 v3, 0x0

    .line 2308
    :try_start_20
    invoke-static {v1, v3, v2}, Lsilong/gay/ReadabilityExtractor$$ExternalSyntheticBackport0;->m(Ljava/util/concurrent/atomic/AtomicReference;Ljava/lang/Object;Ljava/lang/Object;)Z
    :try_end_20
    .catchall {:try_start_20 .. :try_end_20} :catchall_19

    goto :goto_13

    :catchall_19
    move-exception v0

    move-object v1, v0

    .line 2310
    invoke-virtual/range {p15 .. p15}, Ljava/util/concurrent/CountDownLatch;->countDown()V

    .line 2311
    throw v1

    .line 2310
    :cond_14
    :goto_13
    invoke-virtual/range {p15 .. p15}, Ljava/util/concurrent/CountDownLatch;->countDown()V

    return-void
.end method

.method static synthetic lambda$trySegmentedDownload$31(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;JILjava/lang/String;)V
    .locals 0

    .line 2382
    invoke-interface {p0, p1, p2, p3}, Lsilong/gay/MediaDownloadHelper$Host;->onFileSaved(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    .line 2383
    new-instance p1, Ljava/lang/StringBuilder;

    const-string p3, "\u5df2\u9759\u9ed8\u4fdd\u5b58\u5230 "

    invoke-direct {p1, p3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p3, "\uff1a"

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p2, " \u00b7 "

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-static {p5, p6}, Lsilong/gay/MediaDownloadHelper;->humanSize(J)Ljava/lang/String;

    move-result-object p3

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p7}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p2, " \u7ebf\u7a0b \u00b7 "

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p0, p1}, Lsilong/gay/MediaDownloadHelper$Host;->toast(Ljava/lang/String;)V

    return-void
.end method

.method private static looksLikeMediaFile(Ljava/io/File;)Z
    .locals 15

    const/4 v0, 0x0

    if-eqz p0, :cond_1a

    .line 2559
    invoke-virtual {p0}, Ljava/io/File;->isFile()Z

    move-result v1

    if-eqz v1, :cond_1a

    invoke-virtual {p0}, Ljava/io/File;->length()J

    move-result-wide v1

    const-wide/16 v3, 0x40

    cmp-long v1, v1, v3

    if-gez v1, :cond_0

    goto/16 :goto_6

    :cond_0
    const/4 v1, 0x0

    .line 2562
    :try_start_0
    new-instance v2, Ljava/io/RandomAccessFile;

    const-string v3, "r"

    invoke-direct {v2, p0, v3}, Ljava/io/RandomAccessFile;-><init>(Ljava/io/File;Ljava/lang/String;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_12

    const/16 p0, 0x200

    :try_start_1
    new-array p0, p0, [B

    .line 2564
    invoke-virtual {v2, p0}, Ljava/io/RandomAccessFile;->read([B)I

    move-result v1
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_11

    const/16 v3, 0xc

    if-ge v1, v3, :cond_1

    .line 2595
    :try_start_2
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    :catchall_0
    return v0

    :cond_1
    const/16 v4, 0x70

    const/16 v5, 0x79

    const/16 v6, 0x74

    const/4 v7, 0x7

    const/4 v8, 0x6

    const/4 v9, 0x5

    const/4 v10, 0x4

    const/4 v11, 0x1

    if-lt v1, v3, :cond_2

    :try_start_3
    aget-byte v3, p0, v10

    const/16 v12, 0x66

    if-ne v3, v12, :cond_2

    aget-byte v3, p0, v9

    if-ne v3, v6, :cond_2

    aget-byte v3, p0, v8

    if-ne v3, v5, :cond_2

    aget-byte v3, p0, v7
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_11

    if-ne v3, v4, :cond_2

    :try_start_4
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1

    :catchall_1
    return v11

    :cond_2
    const/16 v3, 0x6d

    const/16 v12, 0x8

    if-lt v1, v12, :cond_3

    :try_start_5
    aget-byte v13, p0, v10

    if-ne v13, v3, :cond_3

    aget-byte v13, p0, v9

    const/16 v14, 0x6f

    if-ne v13, v14, :cond_3

    aget-byte v13, p0, v8

    if-ne v13, v14, :cond_3

    aget-byte v13, p0, v7
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_11

    const/16 v14, 0x76

    if-ne v13, v14, :cond_3

    :try_start_6
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_2

    :catchall_2
    return v11

    :cond_3
    if-lt v1, v12, :cond_4

    :try_start_7
    aget-byte v13, p0, v10

    const/16 v14, 0x73

    if-ne v13, v14, :cond_4

    aget-byte v13, p0, v9

    if-ne v13, v6, :cond_4

    aget-byte v13, p0, v8

    if-ne v13, v5, :cond_4

    aget-byte v5, p0, v7
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_11

    if-ne v5, v4, :cond_4

    :try_start_8
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_8
    .catchall {:try_start_8 .. :try_end_8} :catchall_3

    :catchall_3
    return v11

    :cond_4
    if-lt v1, v12, :cond_5

    :try_start_9
    aget-byte v4, p0, v10

    if-ne v4, v3, :cond_5

    aget-byte v3, p0, v9

    const/16 v4, 0x64

    if-ne v3, v4, :cond_5

    aget-byte v3, p0, v8

    const/16 v4, 0x61

    if-ne v3, v4, :cond_5

    aget-byte v3, p0, v7
    :try_end_9
    .catchall {:try_start_9 .. :try_end_9} :catchall_11

    if-ne v3, v6, :cond_5

    :try_start_a
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_a
    .catchall {:try_start_a .. :try_end_a} :catchall_4

    :catchall_4
    return v11

    :cond_5
    :try_start_b
    aget-byte v3, p0, v0

    and-int/lit16 v4, v3, 0xff

    const/16 v5, 0x1a

    const/4 v6, 0x3

    const/4 v7, 0x2

    const/16 v8, 0xff

    if-ne v4, v5, :cond_6

    aget-byte v4, p0, v11

    and-int/2addr v4, v8

    const/16 v5, 0x45

    if-ne v4, v5, :cond_6

    aget-byte v4, p0, v7

    and-int/2addr v4, v8

    const/16 v5, 0xdf

    if-ne v4, v5, :cond_6

    aget-byte v4, p0, v6
    :try_end_b
    .catchall {:try_start_b .. :try_end_b} :catchall_11

    and-int/2addr v4, v8

    const/16 v5, 0xa3

    if-ne v4, v5, :cond_6

    :try_start_c
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_c
    .catchall {:try_start_c .. :try_end_c} :catchall_5

    :catchall_5
    return v11

    :cond_6
    const/16 v4, 0x46

    if-ne v3, v4, :cond_7

    :try_start_d
    aget-byte v5, p0, v11

    const/16 v9, 0x4c

    if-ne v5, v9, :cond_7

    aget-byte v5, p0, v7
    :try_end_d
    .catchall {:try_start_d .. :try_end_d} :catchall_11

    const/16 v9, 0x56

    if-ne v5, v9, :cond_7

    :try_start_e
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_e
    .catchall {:try_start_e .. :try_end_e} :catchall_6

    :catchall_6
    return v11

    :cond_7
    const/16 v5, 0x4f

    if-ne v3, v5, :cond_8

    :try_start_f
    aget-byte v5, p0, v11

    const/16 v9, 0x67

    if-ne v5, v9, :cond_8

    aget-byte v5, p0, v7

    if-ne v5, v9, :cond_8

    aget-byte v5, p0, v6
    :try_end_f
    .catchall {:try_start_f .. :try_end_f} :catchall_11

    const/16 v9, 0x53

    if-ne v5, v9, :cond_8

    :try_start_10
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_10
    .catchall {:try_start_10 .. :try_end_10} :catchall_7

    :catchall_7
    return v11

    :cond_8
    const/16 v5, 0x52

    const/16 v9, 0x49

    if-ne v3, v5, :cond_9

    :try_start_11
    aget-byte v5, p0, v11

    if-ne v5, v9, :cond_9

    aget-byte v5, p0, v7

    if-ne v5, v4, :cond_9

    aget-byte v5, p0, v6
    :try_end_11
    .catchall {:try_start_11 .. :try_end_11} :catchall_11

    if-ne v5, v4, :cond_9

    :try_start_12
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_12
    .catchall {:try_start_12 .. :try_end_12} :catchall_8

    :catchall_8
    return v11

    :cond_9
    if-ne v3, v9, :cond_a

    :try_start_13
    aget-byte v4, p0, v11

    const/16 v5, 0x44

    if-ne v4, v5, :cond_a

    aget-byte v4, p0, v7
    :try_end_13
    .catchall {:try_start_13 .. :try_end_13} :catchall_11

    const/16 v5, 0x33

    if-ne v4, v5, :cond_a

    :try_start_14
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_14
    .catchall {:try_start_14 .. :try_end_14} :catchall_9

    :catchall_9
    return v11

    :cond_a
    and-int/lit16 v4, v3, 0xff

    if-ne v4, v8, :cond_b

    :try_start_15
    aget-byte v4, p0, v11
    :try_end_15
    .catchall {:try_start_15 .. :try_end_15} :catchall_11

    const/16 v5, 0xf0

    and-int/2addr v4, v5

    if-ne v4, v5, :cond_b

    :try_start_16
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_16
    .catchall {:try_start_16 .. :try_end_16} :catchall_a

    :catchall_a
    return v11

    :cond_b
    const/16 v4, 0x47

    if-ne v3, v4, :cond_c

    const/16 v3, 0xbd

    if-lt v1, v3, :cond_c

    const/16 v3, 0xbc

    :try_start_17
    aget-byte v3, p0, v3
    :try_end_17
    .catchall {:try_start_17 .. :try_end_17} :catchall_11

    and-int/2addr v3, v8

    if-ne v3, v4, :cond_c

    :try_start_18
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_18
    .catchall {:try_start_18 .. :try_end_18} :catchall_b

    :catchall_b
    return v11

    :cond_c
    move v3, v0

    :goto_0
    const/16 v4, 0x20

    if-ge v3, v1, :cond_e

    .line 2580
    :try_start_19
    aget-byte v5, p0, v3
    :try_end_19
    .catchall {:try_start_19 .. :try_end_19} :catchall_11

    if-eq v5, v4, :cond_d

    const/16 v6, 0xa

    if-eq v5, v6, :cond_d

    const/16 v6, 0xd

    if-eq v5, v6, :cond_d

    const/16 v6, 0x9

    if-ne v5, v6, :cond_e

    :cond_d
    add-int/lit8 v3, v3, 0x1

    goto :goto_0

    :cond_e
    if-lt v3, v1, :cond_f

    .line 2595
    :try_start_1a
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_1a
    .catchall {:try_start_1a .. :try_end_1a} :catchall_c

    :catchall_c
    return v0

    .line 2582
    :cond_f
    :try_start_1b
    aget-byte v3, p0, v3

    and-int/2addr v3, v8

    const/16 v5, 0x3c

    if-eq v3, v5, :cond_19

    const/16 v5, 0x7b

    if-eq v3, v5, :cond_19

    const/16 v5, 0x5b

    if-eq v3, v5, :cond_19

    const/16 v5, 0x23

    if-ne v3, v5, :cond_10

    goto/16 :goto_5

    .line 2584
    :cond_10
    new-instance v3, Ljava/lang/String;

    invoke-static {v1, v4}, Ljava/lang/Math;->min(II)I

    move-result v5

    sget-object v6, Ljava/nio/charset/StandardCharsets;->ISO_8859_1:Ljava/nio/charset/Charset;

    invoke-direct {v3, p0, v0, v5, v6}, Ljava/lang/String;-><init>([BIILjava/nio/charset/Charset;)V

    sget-object v5, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v3, v5}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v3

    const-string v5, "upstream"

    .line 2585
    invoke-virtual {v3, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_18

    const-string v5, "error"

    invoke-virtual {v3, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_18

    const-string v5, "expired"

    invoke-virtual {v3, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_18

    const-string v5, "forbidden"

    invoke-virtual {v3, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_18

    const-string v5, "not found"

    invoke-virtual {v3, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_11

    goto :goto_4

    :cond_11
    move v3, v0

    :goto_1
    const/16 v5, 0x18

    .line 2587
    invoke-static {v1, v5}, Ljava/lang/Math;->min(II)I

    move-result v5

    if-ge v3, v5, :cond_13

    aget-byte v5, p0, v3
    :try_end_1b
    .catchall {:try_start_1b .. :try_end_1b} :catchall_11

    if-nez v5, :cond_12

    .line 2595
    :try_start_1c
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_1c
    .catchall {:try_start_1c .. :try_end_1c} :catchall_d

    :catchall_d
    return v11

    :cond_12
    add-int/lit8 v3, v3, 0x1

    goto :goto_1

    :cond_13
    move v3, v0

    :goto_2
    const/16 v5, 0x18

    .line 2589
    :try_start_1d
    invoke-static {v1, v5}, Ljava/lang/Math;->min(II)I

    move-result v5

    if-ge v3, v5, :cond_16

    .line 2590
    aget-byte v5, p0, v3
    :try_end_1d
    .catchall {:try_start_1d .. :try_end_1d} :catchall_11

    and-int/2addr v5, v8

    const/16 v6, 0x9

    if-lt v5, v6, :cond_17

    const/16 v6, 0xd

    if-le v5, v6, :cond_14

    if-lt v5, v4, :cond_17

    :cond_14
    const/16 v6, 0x7e

    if-le v5, v6, :cond_15

    goto :goto_3

    :cond_15
    add-int/lit8 v3, v3, 0x1

    goto :goto_2

    :cond_16
    move v0, v11

    :cond_17
    :goto_3
    xor-int/lit8 p0, v0, 0x1

    .line 2595
    :try_start_1e
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_1e
    .catchall {:try_start_1e .. :try_end_1e} :catchall_e

    :catchall_e
    return p0

    :cond_18
    :goto_4
    :try_start_1f
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_1f
    .catchall {:try_start_1f .. :try_end_1f} :catchall_f

    :catchall_f
    return v0

    :cond_19
    :goto_5
    :try_start_20
    invoke-virtual {v2}, Ljava/io/RandomAccessFile;->close()V
    :try_end_20
    .catchall {:try_start_20 .. :try_end_20} :catchall_10

    :catchall_10
    return v0

    :catchall_11
    move-object v1, v2

    :catchall_12
    if-eqz v1, :cond_1a

    :try_start_21
    invoke-virtual {v1}, Ljava/io/RandomAccessFile;->close()V
    :try_end_21
    .catchall {:try_start_21 .. :try_end_21} :catchall_13

    :catchall_13
    :cond_1a
    :goto_6
    return v0
.end method

.method private static makeBtn(Landroid/content/Context;Ljava/lang/String;IIZ)Landroid/widget/Button;
    .locals 3

    .line 896
    new-instance v0, Landroid/widget/Button;

    invoke-direct {v0, p0}, Landroid/widget/Button;-><init>(Landroid/content/Context;)V

    .line 897
    invoke-virtual {v0, p1}, Landroid/widget/Button;->setText(Ljava/lang/CharSequence;)V

    const/4 p1, 0x0

    .line 898
    invoke-virtual {v0, p1}, Landroid/widget/Button;->setAllCaps(Z)V

    const/high16 v1, 0x41600000    # 14.0f

    .line 899
    invoke-virtual {v0, v1}, Landroid/widget/Button;->setTextSize(F)V

    .line 900
    invoke-virtual {v0, p3}, Landroid/widget/Button;->setTextColor(I)V

    const/4 p3, 0x1

    if-eqz p4, :cond_0

    const/4 p4, 0x0

    .line 901
    invoke-virtual {v0, p4, p3}, Landroid/widget/Button;->setTypeface(Landroid/graphics/Typeface;I)V

    .line 902
    :cond_0
    new-instance p4, Landroid/graphics/drawable/GradientDrawable;

    invoke-direct {p4}, Landroid/graphics/drawable/GradientDrawable;-><init>()V

    .line 903
    invoke-virtual {p4, p2}, Landroid/graphics/drawable/GradientDrawable;->setColor(I)V

    const/16 v1, 0xc

    .line 904
    invoke-static {p0, v1}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v2

    int-to-float v2, v2

    invoke-virtual {p4, v2}, Landroid/graphics/drawable/GradientDrawable;->setCornerRadius(F)V

    if-nez p2, :cond_1

    .line 905
    invoke-static {p0, p3}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result p2

    const p3, 0x33ffffff

    invoke-virtual {p4, p2, p3}, Landroid/graphics/drawable/GradientDrawable;->setStroke(II)V

    .line 906
    :cond_1
    invoke-virtual {v0, p4}, Landroid/widget/Button;->setBackground(Landroid/graphics/drawable/Drawable;)V

    .line 907
    invoke-static {p0, v1}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result p2

    invoke-static {p0, v1}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result p0

    invoke-virtual {v0, p2, p1, p0, p1}, Landroid/widget/Button;->setPadding(IIII)V

    return-object v0
.end method

.method private static maxHlsBandwidth(Ljava/lang/String;)J
    .locals 11

    const-wide/16 v0, -0x1

    :try_start_0
    const-string v2, "\\r?\\n"

    .line 1364
    invoke-virtual {p0, v2}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object p0

    array-length v2, p0

    const/4 v3, 0x0

    :goto_0
    if-ge v3, v2, :cond_3

    aget-object v4, p0, v3

    .line 1365
    invoke-virtual {v4}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v4

    const-string v5, "#EXT-X-STREAM-INF"

    .line 1366
    invoke-virtual {v4, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_0

    goto :goto_2

    .line 1367
    :cond_0
    invoke-static {v4}, Lsilong/gay/MediaDownloadHelper;->parseAttrs(Ljava/lang/String;)Ljava/util/Map;

    move-result-object v4
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    :try_start_1
    const-string v5, "BANDWIDTH"

    .line 1369
    invoke-interface {v4, v5}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Ljava/lang/String;

    invoke-static {v5}, Lsilong/gay/MediaDownloadHelper;->nullToEmpty(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v5

    const-string v6, "[^0-9]"

    const-string v7, ""

    invoke-virtual {v5, v6, v7}, Ljava/lang/String;->replaceAll(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v5

    invoke-static {v5}, Ljava/lang/Long;->parseLong(Ljava/lang/String;)J

    move-result-wide v5
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    goto :goto_1

    :catchall_0
    const-wide/16 v5, 0x0

    :goto_1
    :try_start_2
    const-string v7, "RESOLUTION"

    .line 1370
    invoke-interface {v4, v7}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Ljava/lang/String;

    invoke-static {v4}, Lsilong/gay/MediaDownloadHelper;->nullToEmpty(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    const-string v7, "(\\d+)[xX](\\d+)"

    .line 1371
    invoke-static {v7}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v7

    invoke-virtual {v7, v4}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v4

    .line 1372
    invoke-virtual {v4}, Ljava/util/regex/Matcher;->find()Z

    move-result v7

    if-eqz v7, :cond_1

    const/4 v7, 0x1

    invoke-virtual {v4, v7}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v4

    invoke-static {v4}, Lsilong/gay/MediaDownloadHelper;->parseIntSafe(Ljava/lang/String;)I

    move-result v4
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    int-to-long v7, v4

    const-wide/16 v9, 0x3e8

    mul-long/2addr v7, v9

    add-long/2addr v5, v7

    :cond_1
    cmp-long v4, v5, v0

    if-lez v4, :cond_2

    move-wide v0, v5

    :cond_2
    :goto_2
    add-int/lit8 v3, v3, 0x1

    goto :goto_0

    :catchall_1
    :cond_3
    return-wide v0
.end method

.method static mimeByName(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    .locals 3

    const-string v0, ""

    if-nez p0, :cond_0

    move-object p0, v0

    goto :goto_0

    .line 1845
    :cond_0
    :try_start_0
    sget-object v1, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v1}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    :goto_0
    const/16 v1, 0x3f

    .line 1846
    invoke-virtual {p0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v1

    if-ltz v1, :cond_1

    const/4 v2, 0x0

    invoke-virtual {p0, v2, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    :cond_1
    const-string v1, ".mp4"

    .line 1847
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_1c

    const-string v1, ".m4v"

    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_2

    goto/16 :goto_6

    :cond_2
    const-string v1, ".webm"

    .line 1848
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_3

    const-string p0, "video/webm"

    return-object p0

    :cond_3
    const-string v1, ".mkv"

    .line 1849
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_4

    const-string p0, "video/x-matroska"

    return-object p0

    :cond_4
    const-string v1, ".ts"

    .line 1850
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_5

    const-string p0, "video/mp2t"

    return-object p0

    :cond_5
    const-string v1, ".mov"

    .line 1851
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_6

    const-string p0, "video/quicktime"

    return-object p0

    :cond_6
    const-string v1, ".mp3"

    .line 1852
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_7

    const-string p0, "audio/mpeg"

    return-object p0

    :cond_7
    const-string v1, ".m4a"

    .line 1853
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_1b

    const-string v1, ".aac"

    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_8

    goto/16 :goto_5

    :cond_8
    const-string v1, ".wav"

    .line 1854
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_9

    const-string p0, "audio/wav"

    return-object p0

    :cond_9
    const-string v1, ".ogg"

    .line 1855
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_a

    const-string p0, "audio/ogg"

    return-object p0

    :cond_a
    const-string v1, ".flac"

    .line 1856
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_b

    const-string p0, "audio/flac"

    return-object p0

    :cond_b
    const-string v1, ".jpg"

    .line 1857
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_1a

    const-string v1, ".jpeg"

    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_c

    goto/16 :goto_4

    :cond_c
    const-string v1, ".png"

    .line 1858
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_d

    const-string p0, "image/png"

    return-object p0

    :cond_d
    const-string v1, ".gif"

    .line 1859
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_e

    const-string p0, "image/gif"

    return-object p0

    :cond_e
    const-string v1, ".webp"

    .line 1860
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_f

    const-string p0, "image/webp"

    return-object p0

    :cond_f
    const-string v1, ".apk"

    .line 1861
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_10

    const-string p0, "application/vnd.android.package-archive"

    return-object p0

    :cond_10
    const-string v1, ".pdf"

    .line 1862
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_11

    const-string p0, "application/pdf"

    return-object p0

    :cond_11
    const-string v1, ".txt"

    .line 1863
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_19

    const-string v1, ".log"

    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_12

    goto :goto_3

    :cond_12
    const-string v1, ".json"

    .line 1864
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_13

    const-string p0, "application/json"

    return-object p0

    :cond_13
    const-string v1, ".html"

    .line 1865
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_18

    const-string v1, ".htm"

    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_14

    goto :goto_2

    :cond_14
    const-string v1, ".m3u8"

    .line 1866
    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_17

    const-string v1, ".m3u"

    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_15

    goto :goto_1

    :cond_15
    const/16 v1, 0x2e

    .line 1868
    invoke-virtual {p0, v1}, Ljava/lang/String;->lastIndexOf(I)I

    move-result v1

    if-ltz v1, :cond_16

    add-int/lit8 v1, v1, 0x1

    .line 1869
    invoke-virtual {p0, v1}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    .line 1870
    :cond_16
    invoke-static {}, Landroid/webkit/MimeTypeMap;->getSingleton()Landroid/webkit/MimeTypeMap;

    move-result-object p0

    invoke-virtual {p0, v0}, Landroid/webkit/MimeTypeMap;->getMimeTypeFromExtension(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    .line 1871
    invoke-static {p0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_1d

    return-object p0

    :cond_17
    :goto_1
    const-string p0, "application/vnd.apple.mpegurl"

    return-object p0

    :cond_18
    :goto_2
    const-string p0, "text/html"

    return-object p0

    :cond_19
    :goto_3
    const-string p0, "text/plain"

    return-object p0

    :cond_1a
    :goto_4
    const-string p0, "image/jpeg"

    return-object p0

    :cond_1b
    :goto_5
    const-string p0, "audio/mp4"

    return-object p0

    :cond_1c
    :goto_6
    const-string p0, "video/mp4"
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    return-object p0

    .line 1873
    :catchall_0
    :cond_1d
    invoke-static {p1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_1e

    const-string p1, "application/octet-stream"

    :cond_1e
    return-object p1
.end method

.method private static mimeFromUrl(Ljava/lang/String;)Ljava/lang/String;
    .locals 1

    .line 2842
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->extFromUrl(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    .line 2843
    invoke-virtual {p0}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_0

    const-string p0, ""

    return-object p0

    :cond_0
    const-string v0, "jpg"

    .line 2844
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_1d

    const-string v0, "jpeg"

    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_1

    goto/16 :goto_2

    :cond_1
    const-string v0, "png"

    .line 2845
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_2

    const-string p0, "image/png"

    return-object p0

    :cond_2
    const-string v0, "gif"

    .line 2846
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_3

    const-string p0, "image/gif"

    return-object p0

    :cond_3
    const-string v0, "webp"

    .line 2847
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_4

    const-string p0, "image/webp"

    return-object p0

    :cond_4
    const-string v0, "bmp"

    .line 2848
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_5

    const-string p0, "image/bmp"

    return-object p0

    :cond_5
    const-string v0, "svg"

    .line 2849
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_6

    const-string p0, "image/svg+xml"

    return-object p0

    :cond_6
    const-string v0, "avif"

    .line 2850
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_7

    const-string p0, "image/avif"

    return-object p0

    :cond_7
    const-string v0, "mp4"

    .line 2851
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_1c

    const-string v0, "m4v"

    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_8

    goto/16 :goto_1

    :cond_8
    const-string v0, "webm"

    .line 2852
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_9

    const-string p0, "video/webm"

    return-object p0

    :cond_9
    const-string v0, "mov"

    .line 2853
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_a

    const-string p0, "video/quicktime"

    return-object p0

    :cond_a
    const-string v0, "mkv"

    .line 2854
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_b

    const-string p0, "video/x-matroska"

    return-object p0

    :cond_b
    const-string v0, "flv"

    .line 2855
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_c

    const-string p0, "video/x-flv"

    return-object p0

    :cond_c
    const-string v0, "ts"

    .line 2856
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_d

    const-string p0, "video/mp2t"

    return-object p0

    :cond_d
    const-string v0, "m3u8"

    .line 2857
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_e

    const-string p0, "application/vnd.apple.mpegurl"

    return-object p0

    :cond_e
    const-string v0, "mp3"

    .line 2858
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_f

    const-string p0, "audio/mpeg"

    return-object p0

    :cond_f
    const-string v0, "m4a"

    .line 2859
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_10

    const-string p0, "audio/mp4"

    return-object p0

    :cond_10
    const-string v0, "aac"

    .line 2860
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_11

    const-string p0, "audio/aac"

    return-object p0

    :cond_11
    const-string v0, "ogg"

    .line 2861
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_1b

    const-string v0, "oga"

    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_12

    goto :goto_0

    :cond_12
    const-string v0, "wav"

    .line 2862
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_13

    const-string p0, "audio/wav"

    return-object p0

    :cond_13
    const-string v0, "flac"

    .line 2863
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_14

    const-string p0, "audio/flac"

    return-object p0

    :cond_14
    const-string v0, "opus"

    .line 2864
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_15

    const-string p0, "audio/opus"

    return-object p0

    :cond_15
    const-string v0, "apk"

    .line 2865
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_16

    const-string p0, "application/vnd.android.package-archive"

    return-object p0

    :cond_16
    const-string v0, "zip"

    .line 2866
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_17

    const-string p0, "application/zip"

    return-object p0

    :cond_17
    const-string v0, "pdf"

    .line 2867
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_18

    const-string p0, "application/pdf"

    return-object p0

    :cond_18
    const-string v0, "txt"

    .line 2868
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_19

    const-string p0, "text/plain"

    return-object p0

    :cond_19
    const-string v0, "magnet"

    .line 2869
    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_1a

    const-string p0, "application/x-bittorrent"

    return-object p0

    :cond_1a
    const-string p0, "application/octet-stream"

    return-object p0

    :cond_1b
    :goto_0
    const-string p0, "audio/ogg"

    return-object p0

    :cond_1c
    :goto_1
    const-string p0, "video/mp4"

    return-object p0

    :cond_1d
    :goto_2
    const-string p0, "image/jpeg"

    return-object p0
.end method

.method private static mtKey(Ljava/lang/String;JLjava/lang/String;)Ljava/lang/String;
    .locals 7

    const-string v0, "|"

    :try_start_0
    const-string v1, "SHA-1"

    .line 2069
    invoke-static {v1}, Ljava/security/MessageDigest;->getInstance(Ljava/lang/String;)Ljava/security/MessageDigest;

    move-result-object v1

    .line 2070
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, p1, p2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    invoke-virtual {p3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p3

    sget-object v0, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-virtual {p3, v0}, Ljava/lang/String;->getBytes(Ljava/nio/charset/Charset;)[B

    move-result-object p3

    invoke-virtual {v1, p3}, Ljava/security/MessageDigest;->digest([B)[B

    move-result-object p3

    .line 2071
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const/4 v1, 0x0

    move v2, v1

    .line 2072
    :goto_0
    array-length v3, p3

    const/16 v4, 0xc

    invoke-static {v3, v4}, Ljava/lang/Math;->min(II)I

    move-result v3

    if-ge v2, v3, :cond_0

    sget-object v3, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    const-string v4, "%02x"

    const/4 v5, 0x1

    new-array v5, v5, [Ljava/lang/Object;

    aget-byte v6, p3, v2

    and-int/lit16 v6, v6, 0xff

    invoke-static {v6}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v6

    aput-object v6, v5, v1

    invoke-static {v3, v4, v5}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    add-int/lit8 v2, v2, 0x1

    goto :goto_0

    .line 2073
    :cond_0
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    return-object p0

    .line 2074
    :catchall_0
    new-instance p3, Ljava/lang/StringBuilder;

    invoke-direct {p3}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p3, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, p1, p2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->hashCode()I

    move-result p0

    invoke-static {p0}, Ljava/lang/Integer;->toHexString(I)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private static nullToEmpty(Ljava/lang/String;)Ljava/lang/String;
    .locals 0

    if-nez p0, :cond_0

    const-string p0, ""

    :cond_0
    return-object p0
.end method

.method private static openConn(Ljava/lang/String;)Ljava/net/URLConnection;
    .locals 1
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 1303
    new-instance v0, Ljava/net/URL;

    invoke-direct {v0, p0}, Ljava/net/URL;-><init>(Ljava/lang/String;)V

    .line 1304
    invoke-static {}, Lsilong/gay/TempoRuntime;->httpProxy()Ljava/net/Proxy;

    move-result-object p0

    if-eqz p0, :cond_0

    .line 1305
    invoke-virtual {v0, p0}, Ljava/net/URL;->openConnection(Ljava/net/Proxy;)Ljava/net/URLConnection;

    move-result-object p0

    goto :goto_0

    :cond_0
    invoke-virtual {v0}, Ljava/net/URL;->openConnection()Ljava/net/URLConnection;

    move-result-object p0

    :goto_0
    return-object p0
.end method

.method static openConnPublic(Ljava/lang/String;)Ljava/net/URLConnection;
    .locals 0
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 1299
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->openConn(Ljava/lang/String;)Ljava/net/URLConnection;

    move-result-object p0

    return-object p0
.end method

.method public static openDownloadsFolder(Landroid/content/Context;)V
    .locals 0

    .line 2636
    invoke-static {p0}, Lsilong/gay/SilongDownloadStore;->openDownloadsFolder(Landroid/content/Context;)V

    return-void
.end method

.method public static openExternalDownloader(Landroid/app/Activity;Ljava/lang/String;)V
    .locals 3

    .line 2640
    :try_start_0
    new-instance v0, Landroid/content/Intent;

    const-string v1, "android.intent.action.VIEW"

    invoke-static {p1}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v2

    invoke-direct {v0, v1, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V

    const/high16 v1, 0x10000000

    .line 2641
    invoke-virtual {v0, v1}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    const-string v1, "\u9009\u62e9\u4e0b\u8f7d\u5668\u6253\u5f00"

    .line 2642
    invoke-static {v0, v1}, Landroid/content/Intent;->createChooser(Landroid/content/Intent;Ljava/lang/CharSequence;)Landroid/content/Intent;

    move-result-object v0

    invoke-virtual {p0, v0}, Landroid/app/Activity;->startActivity(Landroid/content/Intent;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_0

    :catchall_0
    :try_start_1
    const-string v0, "\u6ca1\u6709\u53ef\u5904\u7406\u6b64\u94fe\u63a5\u7684\u4e0b\u8f7d\u5668\uff0c\u5df2\u590d\u5236\u94fe\u63a5"

    const/4 v1, 0x0

    .line 2644
    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    invoke-virtual {v0}, Landroid/widget/Toast;->show()V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    :catchall_1
    :try_start_2
    const-string v0, "clipboard"

    .line 2646
    invoke-virtual {p0, v0}, Landroid/app/Activity;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/content/ClipboardManager;

    if-eqz p0, :cond_0

    const-string v0, "link"

    .line 2647
    invoke-static {v0, p1}, Landroid/content/ClipData;->newPlainText(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Landroid/content/ClipData;

    move-result-object p1

    invoke-virtual {p0, p1}, Landroid/content/ClipboardManager;->setPrimaryClip(Landroid/content/ClipData;)V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_2

    :catchall_2
    :cond_0
    :goto_0
    return-void
.end method

.method private static openPublicOut(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/SilongDownloadStore$SaveOut;
    .locals 0
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 944
    invoke-static {p0, p1, p2}, Lsilong/gay/SilongDownloadStore;->openSaveOut(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/SilongDownloadStore$SaveOut;

    move-result-object p0

    return-object p0
.end method

.method private static parseAttrs(Ljava/lang/String;)Ljava/util/Map;
    .locals 7
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            ")",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation

    const-string v0, "\""

    .line 1828
    new-instance v1, Ljava/util/LinkedHashMap;

    invoke-direct {v1}, Ljava/util/LinkedHashMap;-><init>()V

    const/16 v2, 0x3a

    .line 1830
    :try_start_0
    invoke-virtual {p0, v2}, Ljava/lang/String;->indexOf(I)I

    move-result v2

    const/4 v3, 0x1

    if-ltz v2, :cond_0

    add-int/2addr v2, v3

    .line 1831
    invoke-virtual {p0, v2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p0

    :cond_0
    const-string v2, "([A-Za-z0-9-]+)=(\"[^\"]*\"|[^,]*)"

    .line 1832
    invoke-static {v2}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v2

    invoke-virtual {v2, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object p0

    .line 1833
    :goto_0
    invoke-virtual {p0}, Ljava/util/regex/Matcher;->find()Z

    move-result v2

    if-eqz v2, :cond_2

    .line 1834
    invoke-virtual {p0, v3}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v2

    const/4 v4, 0x2

    .line 1835
    invoke-virtual {p0, v4}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v5}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v5

    .line 1836
    invoke-virtual {v5, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v6

    if-eqz v6, :cond_1

    invoke-virtual {v5, v0}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v6

    if-eqz v6, :cond_1

    invoke-virtual {v5}, Ljava/lang/String;->length()I

    move-result v6

    if-lt v6, v4, :cond_1

    invoke-virtual {v5}, Ljava/lang/String;->length()I

    move-result v4

    sub-int/2addr v4, v3

    invoke-virtual {v5, v3, v4}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v5

    .line 1837
    :cond_1
    invoke-interface {v1, v2, v5}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_0

    :catchall_0
    :cond_2
    return-object v1
.end method

.method private static parseContentDispositionName(Ljava/lang/String;)Ljava/lang/String;
    .locals 5

    const-string v0, ""

    .line 2710
    :try_start_0
    invoke-static {p0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_0

    return-object v0

    :cond_0
    const-string v1, "filename\\*\\s*=\\s*(?:UTF-8\'\'|utf-8\'\')([^;]+)"

    const/4 v2, 0x2

    .line 2711
    invoke-static {v1, v2}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;I)Ljava/util/regex/Pattern;

    move-result-object v1

    invoke-virtual {v1, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v1

    .line 2712
    invoke-virtual {v1}, Ljava/util/regex/Matcher;->find()Z

    move-result v2
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    const-string v3, "UTF-8"

    const/4 v4, 0x1

    if-eqz v2, :cond_1

    :try_start_1
    invoke-virtual {v1, v4}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object p0

    const-string v1, "\""

    invoke-virtual {p0, v1, v0}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    invoke-static {p0, v3}, Ljava/net/URLDecoder;->decode(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->sanitizeFileName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_1
    const-string v1, "filename\\s*=\\s*\"?([^\";]+)\"?"

    .line 2713
    invoke-static {v1}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v1

    invoke-virtual {v1, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object p0

    .line 2714
    invoke-virtual {p0}, Ljava/util/regex/Matcher;->find()Z

    move-result v1

    if-eqz v1, :cond_2

    invoke-virtual {p0, v4}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object p0

    invoke-static {p0, v3}, Ljava/net/URLDecoder;->decode(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->sanitizeFileName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    return-object p0

    :catchall_0
    :cond_2
    return-object v0
.end method

.method private static parseDataUrlInto(Lsilong/gay/MediaDownloadHelper$MediaItem;)V
    .locals 4

    .line 2772
    :try_start_0
    iget-object v0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    invoke-static {v0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_0

    iget-object v0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    goto :goto_0

    :cond_0
    iget-object v0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    :goto_0
    if-eqz v0, :cond_9

    const-string v1, "data:"

    .line 2773
    invoke-virtual {v0, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_1

    goto :goto_2

    :cond_1
    const/16 v1, 0x2c

    .line 2774
    invoke-virtual {v0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v1

    if-gez v1, :cond_2

    return-void

    :cond_2
    const/4 v2, 0x5

    .line 2776
    invoke-virtual {v0, v2, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v1

    const/16 v2, 0x3b

    .line 2778
    invoke-virtual {v1, v2}, Ljava/lang/String;->indexOf(I)I

    move-result v2

    if-ltz v2, :cond_3

    const/4 v3, 0x0

    .line 2779
    invoke-virtual {v1, v3, v2}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v1

    .line 2780
    :cond_3
    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-nez v2, :cond_4

    iput-object v1, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    .line 2781
    :cond_4
    iget-object v2, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-static {v2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_8

    const-string v2, "image/"

    .line 2782
    invoke-virtual {v1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_5

    const-string v1, "image"

    iput-object v1, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    goto :goto_1

    :cond_5
    const-string v2, "video/"

    .line 2783
    invoke-virtual {v1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_6

    const-string v1, "video"

    iput-object v1, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    goto :goto_1

    :cond_6
    const-string v2, "audio/"

    .line 2784
    invoke-virtual {v1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_7

    const-string v1, "audio"

    iput-object v1, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    goto :goto_1

    :cond_7
    const-string v1, "file"

    .line 2785
    iput-object v1, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    .line 2787
    :cond_8
    :goto_1
    iput-object v0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    nop

    :catchall_0
    :cond_9
    :goto_2
    return-void
.end method

.method private static parseHlsMedia(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/MediaDownloadHelper$HlsMedia;
    .locals 17

    move-object/from16 v0, p0

    move-object/from16 v1, p1

    .line 1466
    new-instance v2, Lsilong/gay/MediaDownloadHelper$HlsMedia;

    const/4 v3, 0x0

    invoke-direct {v2, v3}, Lsilong/gay/MediaDownloadHelper$HlsMedia;-><init>(Lsilong/gay/MediaDownloadHelper$HlsMedia-IA;)V

    if-nez v0, :cond_0

    return-object v2

    :cond_0
    const-string v4, "\ufeff"

    .line 1468
    invoke-virtual {v0, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    const/4 v5, 0x1

    if-eqz v4, :cond_1

    invoke-virtual {v0, v5}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    :cond_1
    const-string v4, "\\r?\\n"

    .line 1469
    invoke-virtual {v0, v4}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v0

    .line 1475
    array-length v4, v0

    const-wide/16 v7, 0x0

    move-object v10, v3

    move-object v11, v10

    move-object v12, v11

    move-object v13, v12

    move-object v15, v13

    const/4 v9, 0x0

    const/4 v14, 0x0

    :goto_0
    if-ge v9, v4, :cond_10

    aget-object v16, v0, v9

    .line 1476
    invoke-virtual/range {v16 .. v16}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v6

    .line 1477
    invoke-virtual {v6}, Ljava/lang/String;->isEmpty()Z

    move-result v16

    if-eqz v16, :cond_2

    goto/16 :goto_2

    :cond_2
    const-string v3, "#EXT-X-MEDIA-SEQUENCE:"

    .line 1478
    invoke-virtual {v6, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    const/16 v5, 0x3a

    if-eqz v3, :cond_3

    .line 1479
    :try_start_0
    invoke-virtual {v6, v5}, Ljava/lang/String;->indexOf(I)I

    move-result v3

    const/4 v5, 0x1

    add-int/2addr v3, v5

    invoke-virtual {v6, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v3

    invoke-static {v3}, Ljava/lang/Long;->parseLong(Ljava/lang/String;)J

    move-result-wide v5
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    move-wide v7, v5

    goto/16 :goto_2

    :cond_3
    const-string v3, "#EXT-X-KEY:"

    .line 1482
    invoke-virtual {v6, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    const-string v5, "URI"

    if-eqz v3, :cond_5

    .line 1483
    invoke-static {v6}, Lsilong/gay/MediaDownloadHelper;->parseAttrs(Ljava/lang/String;)Ljava/util/Map;

    move-result-object v3

    const-string v6, "METHOD"

    .line 1484
    invoke-interface {v3, v6}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v6

    move-object v10, v6

    check-cast v10, Ljava/lang/String;

    .line 1485
    invoke-interface {v3, v5}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Ljava/lang/String;

    .line 1486
    invoke-static {v5}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v6

    if-eqz v6, :cond_4

    const/4 v11, 0x0

    goto :goto_1

    :cond_4
    invoke-static {v1, v5}, Lsilong/gay/MediaDownloadHelper;->resolveUrl(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v5

    move-object v11, v5

    :goto_1
    const-string v5, "IV"

    .line 1487
    invoke-interface {v3, v5}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    move-object v12, v3

    check-cast v12, Ljava/lang/String;

    .line 1488
    invoke-static {v10}, Lsilong/gay/MediaDownloadHelper;->nullToEmpty(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v3

    const-string v5, "NONE"

    invoke-virtual {v5, v3}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_8

    move-object v3, v13

    const/4 v5, 0x1

    const/4 v10, 0x0

    const/4 v11, 0x0

    const/4 v12, 0x0

    goto :goto_3

    :cond_5
    const-string v3, "#EXT-X-MAP:"

    .line 1491
    invoke-virtual {v6, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_6

    .line 1492
    invoke-static {v6}, Lsilong/gay/MediaDownloadHelper;->parseAttrs(Ljava/lang/String;)Ljava/util/Map;

    move-result-object v3

    .line 1493
    invoke-interface {v3, v5}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/lang/String;

    .line 1494
    invoke-static {v3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_8

    invoke-static {v1, v3}, Lsilong/gay/MediaDownloadHelper;->resolveUrl(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v15

    goto :goto_2

    :cond_6
    const-string v3, "#EXT-X-BYTERANGE:"

    .line 1497
    invoke-virtual {v6, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_7

    const/16 v3, 0x3a

    .line 1498
    invoke-virtual {v6, v3}, Ljava/lang/String;->indexOf(I)I

    move-result v3

    const/4 v5, 0x1

    add-int/2addr v3, v5

    invoke-virtual {v6, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v13

    goto :goto_2

    :cond_7
    const-string v3, "#"

    .line 1501
    invoke-virtual {v6, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_9

    :catchall_0
    :cond_8
    :goto_2
    move-object v3, v13

    const/4 v5, 0x1

    :goto_3
    const/4 v13, 0x0

    goto/16 :goto_6

    .line 1502
    :cond_9
    new-instance v3, Lsilong/gay/MediaDownloadHelper$HlsSeg;

    const/4 v5, 0x0

    invoke-direct {v3, v5}, Lsilong/gay/MediaDownloadHelper$HlsSeg;-><init>(Lsilong/gay/MediaDownloadHelper$HlsSeg-IA;)V

    .line 1503
    invoke-static {v1, v6}, Lsilong/gay/MediaDownloadHelper;->resolveUrl(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v6

    iput-object v6, v3, Lsilong/gay/MediaDownloadHelper$HlsSeg;->url:Ljava/lang/String;

    .line 1504
    iput-object v10, v3, Lsilong/gay/MediaDownloadHelper$HlsSeg;->keyMethod:Ljava/lang/String;

    .line 1505
    iput-object v11, v3, Lsilong/gay/MediaDownloadHelper$HlsSeg;->keyUri:Ljava/lang/String;

    .line 1506
    iput-object v12, v3, Lsilong/gay/MediaDownloadHelper$HlsSeg;->keyIv:Ljava/lang/String;

    .line 1507
    invoke-static {v10}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v6

    if-nez v6, :cond_a

    const/4 v6, 0x1

    iput-boolean v6, v2, Lsilong/gay/MediaDownloadHelper$HlsMedia;->encrypted:Z

    :cond_a
    int-to-long v5, v14

    add-long/2addr v5, v7

    .line 1508
    iput-wide v5, v3, Lsilong/gay/MediaDownloadHelper$HlsSeg;->seq:J

    .line 1509
    iput-object v13, v3, Lsilong/gay/MediaDownloadHelper$HlsSeg;->range:Ljava/lang/String;

    .line 1511
    iget-object v5, v2, Lsilong/gay/MediaDownloadHelper$HlsMedia;->initUri:Ljava/lang/String;

    if-nez v5, :cond_b

    if-eqz v15, :cond_b

    iput-object v15, v2, Lsilong/gay/MediaDownloadHelper$HlsMedia;->initUri:Ljava/lang/String;

    :cond_b
    if-eqz v15, :cond_c

    const/4 v5, 0x1

    .line 1512
    iput-boolean v5, v2, Lsilong/gay/MediaDownloadHelper$HlsMedia;->fmp4:Z

    .line 1513
    :cond_c
    iget-object v5, v3, Lsilong/gay/MediaDownloadHelper$HlsSeg;->url:Ljava/lang/String;

    sget-object v6, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v5, v6}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v5

    const/16 v6, 0x3f

    .line 1514
    invoke-virtual {v5, v6}, Ljava/lang/String;->indexOf(I)I

    move-result v6

    const/4 v13, 0x0

    if-ltz v6, :cond_d

    invoke-virtual {v5, v13, v6}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v5

    :cond_d
    const-string v6, ".m4s"

    .line 1515
    invoke-virtual {v5, v6}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v6

    if-nez v6, :cond_f

    const-string v6, ".mp4"

    invoke-virtual {v5, v6}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v6

    if-nez v6, :cond_f

    const-string v6, ".m4a"

    invoke-virtual {v5, v6}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v6

    if-nez v6, :cond_f

    const-string v6, ".cmfv"

    invoke-virtual {v5, v6}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v6

    if-nez v6, :cond_f

    const-string v6, ".cmfa"

    invoke-virtual {v5, v6}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_e

    goto :goto_4

    :cond_e
    const/4 v5, 0x1

    goto :goto_5

    :cond_f
    :goto_4
    const/4 v5, 0x1

    iput-boolean v5, v2, Lsilong/gay/MediaDownloadHelper$HlsMedia;->fmp4:Z

    .line 1516
    :goto_5
    iget-object v6, v2, Lsilong/gay/MediaDownloadHelper$HlsMedia;->segs:Ljava/util/List;

    invoke-interface {v6, v3}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    add-int/lit8 v14, v14, 0x1

    const/4 v3, 0x0

    :goto_6
    add-int/lit8 v9, v9, 0x1

    move-object v13, v3

    const/4 v3, 0x0

    goto/16 :goto_0

    :cond_10
    return-object v2
.end method

.method private static parseIntSafe(Ljava/lang/String;)I
    .locals 0

    .line 1898
    :try_start_0
    invoke-static {p0}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    return p0

    :catchall_0
    const/4 p0, 0x0

    return p0
.end method

.method private static parseItemJson(Ljava/lang/String;)Lsilong/gay/MediaDownloadHelper$MediaItem;
    .locals 8

    const-string v0, "url"

    const-string v1, ""

    const/4 v2, 0x0

    .line 515
    :try_start_0
    invoke-static {p0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_0

    return-object v2

    .line 516
    :cond_0
    new-instance v3, Lorg/json/JSONObject;

    invoke-direct {v3, p0}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    .line 517
    new-instance p0, Lsilong/gay/MediaDownloadHelper$MediaItem;

    invoke-direct {p0}, Lsilong/gay/MediaDownloadHelper$MediaItem;-><init>()V

    .line 518
    invoke-virtual {v3, v0, v1}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    iput-object v4, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    const-string v4, "type"

    .line 519
    invoke-virtual {v3, v4, v1}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    iput-object v4, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    const-string v4, "mime"

    .line 520
    invoke-virtual {v3, v4, v1}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    iput-object v4, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    const-string v4, "name"

    .line 521
    invoke-virtual {v3, v4, v1}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    iput-object v4, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    const-string v4, "poster"

    .line 522
    invoke-virtual {v3, v4, v1}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    iput-object v4, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->poster:Ljava/lang/String;

    const-string v4, "dataUrl"

    .line 523
    invoke-virtual {v3, v4, v1}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    iput-object v4, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    const-string v4, "source"

    .line 524
    invoke-virtual {v3, v4, v1}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    iput-object v4, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->source:Ljava/lang/String;

    const-string v4, "pageTitle"

    .line 525
    invoke-virtual {v3, v4, v1}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    iput-object v4, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->pageTitle:Ljava/lang/String;

    const-string v4, "duration"

    const-wide/16 v5, 0x0

    .line 526
    invoke-virtual {v3, v4, v5, v6}, Lorg/json/JSONObject;->optDouble(Ljava/lang/String;D)D

    move-result-wide v4

    iput-wide v4, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->duration:D

    const-string v4, "width"

    const/4 v5, 0x0

    .line 527
    invoke-virtual {v3, v4, v5}, Lorg/json/JSONObject;->optInt(Ljava/lang/String;I)I

    move-result v4

    iput v4, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->width:I

    const-string v4, "height"

    .line 528
    invoke-virtual {v3, v4, v5}, Lorg/json/JSONObject;->optInt(Ljava/lang/String;I)I

    move-result v4

    iput v4, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->height:I

    const-string v4, "time"

    const-wide/16 v6, 0x0

    .line 529
    invoke-virtual {v3, v4, v6, v7}, Lorg/json/JSONObject;->optLong(Ljava/lang/String;J)J

    move-result-wide v6

    iput-wide v6, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->time:J

    const-string v4, "page"

    .line 530
    invoke-virtual {v3, v4}, Lorg/json/JSONObject;->optJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v4

    if-eqz v4, :cond_1

    .line 532
    invoke-virtual {v4, v0, v1}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    iput-object v0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    .line 533
    iget-object v0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->pageTitle:Ljava/lang/String;

    invoke-static {v0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_1

    const-string v0, "title"

    invoke-virtual {v4, v0, v1}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    iput-object v0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->pageTitle:Ljava/lang/String;

    .line 535
    :cond_1
    iget-object v0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    invoke-static {v0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_2

    const-string v0, "referer"

    invoke-virtual {v3, v0, v1}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    iput-object v0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    :cond_2
    const-string v0, "resources"

    .line 536
    invoke-virtual {v3, v0}, Lorg/json/JSONObject;->optJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v0

    if-eqz v0, :cond_4

    move v4, v5

    .line 538
    :goto_0
    invoke-virtual {v0}, Lorg/json/JSONArray;->length()I

    move-result v6

    if-ge v4, v6, :cond_4

    .line 539
    invoke-virtual {v0, v4, v1}, Lorg/json/JSONArray;->optString(ILjava/lang/String;)Ljava/lang/String;

    move-result-object v6

    .line 540
    invoke-static {v6}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v7

    if-nez v7, :cond_3

    iget-object v7, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->resources:Ljava/util/List;

    invoke-interface {v7, v6}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    :cond_3
    add-int/lit8 v4, v4, 0x1

    goto :goto_0

    :cond_4
    const-string v0, "sources"

    .line 543
    invoke-virtual {v3, v0}, Lorg/json/JSONObject;->optJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v0

    if-eqz v0, :cond_6

    .line 545
    :goto_1
    invoke-virtual {v0}, Lorg/json/JSONArray;->length()I

    move-result v3

    if-ge v5, v3, :cond_6

    .line 546
    invoke-virtual {v0, v5, v1}, Lorg/json/JSONArray;->optString(ILjava/lang/String;)Ljava/lang/String;

    move-result-object v3

    .line 547
    invoke-static {v3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_5

    iget-object v4, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->resources:Ljava/util/List;

    invoke-interface {v4, v3}, Ljava/util/List;->contains(Ljava/lang/Object;)Z

    move-result v4

    if-nez v4, :cond_5

    iget-object v4, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->resources:Ljava/util/List;

    invoke-interface {v4, v3}, Ljava/util/List;->add(Ljava/lang/Object;)Z
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :cond_5
    add-int/lit8 v5, v5, 0x1

    goto :goto_1

    :cond_6
    return-object p0

    :catchall_0
    return-object v2
.end method

.method private static parseIv(Ljava/lang/String;)[B
    .locals 5

    const/16 v0, 0x10

    new-array v1, v0, [B

    const-string v2, "0x"

    .line 1782
    invoke-virtual {p0, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_0

    const-string v2, "0X"

    invoke-virtual {p0, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_1

    :cond_0
    const/4 v2, 0x2

    invoke-virtual {p0, v2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p0

    .line 1783
    :cond_1
    :goto_0
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v2

    const/16 v3, 0x20

    if-ge v2, v3, :cond_2

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "0"

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    goto :goto_0

    :cond_2
    const/4 v2, 0x0

    :goto_1
    if-ge v2, v0, :cond_3

    mul-int/lit8 v3, v2, 0x2

    add-int/lit8 v4, v3, 0x2

    .line 1784
    invoke-virtual {p0, v3, v4}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v3

    invoke-static {v3, v0}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;I)I

    move-result v3

    int-to-byte v3, v3

    aput-byte v3, v1, v2

    add-int/lit8 v2, v2, 0x1

    goto :goto_1

    :cond_3
    return-object v1
.end method

.method private static parseStartFromContentRange(Ljava/lang/String;)J
    .locals 4

    const-wide/16 v0, -0x1

    if-nez p0, :cond_0

    return-wide v0

    .line 2540
    :cond_0
    :try_start_0
    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    sget-object v2, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v2}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    const-string v2, "bytes"

    .line 2541
    invoke-virtual {p0, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_1

    return-wide v0

    :cond_1
    const/4 v2, 0x5

    .line 2542
    invoke-virtual {p0, v2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    const/16 v2, 0x2d

    .line 2543
    invoke-virtual {p0, v2}, Ljava/lang/String;->indexOf(I)I

    move-result v2

    if-gtz v2, :cond_2

    return-wide v0

    :cond_2
    const/4 v3, 0x0

    .line 2545
    invoke-virtual {p0, v3, v2}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Ljava/lang/Long;->parseLong(Ljava/lang/String;)J

    move-result-wide v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    return-wide v0
.end method

.method private static parseTotalFromContentRange(Ljava/lang/String;)J
    .locals 3

    const-wide/16 v0, -0x1

    if-nez p0, :cond_0

    return-wide v0

    :cond_0
    const/16 v2, 0x2f

    .line 2059
    :try_start_0
    invoke-virtual {p0, v2}, Ljava/lang/String;->lastIndexOf(I)I

    move-result v2

    if-gez v2, :cond_1

    return-wide v0

    :cond_1
    add-int/lit8 v2, v2, 0x1

    .line 2061
    invoke-virtual {p0, v2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    const-string v2, "*"

    .line 2062
    invoke-virtual {p0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_2

    return-wide v0

    .line 2063
    :cond_2
    invoke-static {p0}, Ljava/lang/Long;->parseLong(Ljava/lang/String;)J

    move-result-wide v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    return-wide v0
.end method

.method private static performSave(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;)V
    .locals 10

    # 10.9.2: Twitter/X 图片下载前升级为 name=orig 原图，并修正 type/mime
    invoke-static {p3}, Lsilong/gay/SilongFix;->prepareMediaItem(Ljava/lang/Object;)V

    .line 913
    :try_start_0
    iget-object v0, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    const-string v1, ""

    if-nez v0, :cond_0

    move-object v0, v1

    goto :goto_0

    :cond_0
    :try_start_1
    iget-object v0, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    sget-object v2, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v0, v2}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v0

    .line 914
    :goto_0
    invoke-static {p3}, Lsilong/gay/MediaDownloadHelper;->resolveMime(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/lang/String;

    move-result-object v7

    const-string v2, "video"

    .line 915
    iget-object v3, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v2, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    const/4 v3, 0x1

    if-nez v2, :cond_3

    if-eqz v7, :cond_1

    sget-object v2, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v7, v2}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v2

    const-string v4, "video/"

    invoke-virtual {v2, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_3

    :cond_1
    invoke-static {v0}, Lsilong/gay/MediaDownloadHelper;->isHlsUrl(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_3

    const-string v2, ".*\\.(mp4|m4v|webm|mov|ts|m3u8)(\\?|#|$).*"

    invoke-virtual {v0, v2}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v2
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    if-eqz v2, :cond_2

    goto :goto_1

    :cond_2
    const/4 v2, 0x0

    goto :goto_2

    :cond_3
    :goto_1
    move v2, v3

    :goto_2
    if-eqz v2, :cond_4

    :try_start_2
    const-string v4, "\u63d0\u793a\uff1a\u89c6\u9891\u9700\u5728\u64ad\u653e\u72b6\u6001\u4e0b\u624d\u80fd\u8bfb\u53d6\u5b8c\u6574\u6e05\u6670\u6d41\uff0c\u5c01\u9762\u56fe\u5206\u8fa8\u7387\u901a\u5e38\u8f83\u4f4e\uff0c\u5efa\u8bae\u5148\u64ad\u653e\u51e0\u79d2\u518d\u4fdd\u5b58\u3002"

    .line 917
    invoke-static {p0, v4, v3}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v3

    invoke-virtual {v3}, Landroid/widget/Toast;->show()V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    :catchall_0
    :cond_4
    :try_start_3
    const-string v3, "magnet:"

    .line 919
    invoke-virtual {v0, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_5

    iget-object p2, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-interface {p1, p2}, Lsilong/gay/MediaDownloadHelper$Host;->openMagnet(Ljava/lang/String;)V

    return-void

    :cond_5
    const-string v3, "ed2k://"

    .line 920
    invoke-virtual {v0, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_12

    const-string v3, "thunder://"

    invoke-virtual {v0, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_12

    const-string v3, "xunlei://"

    invoke-virtual {v0, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_12

    const-string v3, "mms://"

    invoke-virtual {v0, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_12

    const-string v3, "rtsp://"

    invoke-virtual {v0, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_12

    const-string v3, "rtmp://"

    invoke-virtual {v0, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_6

    goto/16 :goto_6

    .line 921
    :cond_6
    iget-object v3, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    invoke-static {v3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_7

    invoke-static {p0, p1, p3, p4, v7}, Lsilong/gay/MediaDownloadHelper;->saveDataUrl(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;)V

    return-void

    :cond_7
    const-string v3, "data:"

    .line 922
    invoke-virtual {v0, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_8

    invoke-static {p0, p1, p3, p4, v7}, Lsilong/gay/MediaDownloadHelper;->saveDataUrl(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;)V

    return-void

    .line 923
    :cond_8
    iget-object v3, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    invoke-static {v3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_9

    iget-object v1, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    :goto_3
    move-object v6, v1

    goto :goto_4

    :cond_9
    if-nez p2, :cond_a

    goto :goto_3

    :cond_a
    invoke-virtual {p2}, Landroid/webkit/WebView;->getUrl()Ljava/lang/String;

    move-result-object v3

    if-nez v3, :cond_b

    goto :goto_3

    :cond_b
    invoke-virtual {p2}, Landroid/webkit/WebView;->getUrl()Ljava/lang/String;

    move-result-object v1

    goto :goto_3

    .line 924
    :goto_4
    invoke-static {v6}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_c

    move-object v8, v6

    goto :goto_5

    :cond_c
    iget-object v1, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    move-object v8, v1

    .line 925
    :goto_5
    invoke-static {v8}, Lsilong/gay/MediaDownloadHelper;->extractTweetId(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v9

    if-eqz v2, :cond_e

    .line 926
    invoke-static {v9}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_e

    invoke-static {v8}, Lsilong/gay/MediaDownloadHelper;->isTwitterPageUrl(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_e

    const-string v1, "twitter_resolved"

    iget-object v2, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->source:Ljava/lang/String;

    invoke-virtual {v1, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_e

    const-string v1, "http"

    .line 927
    invoke-virtual {v0, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_d

    const-string v1, "blob"

    invoke-virtual {v0, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_e

    :cond_d
    move-object v2, p0

    move-object v3, p1

    move-object v4, p2

    move-object v5, p3

    move-object v6, p4

    .line 928
    invoke-static/range {v2 .. v9}, Lsilong/gay/MediaDownloadHelper;->startTwitterUpgradeSave(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    return-void

    :cond_e
    const-string p2, "ftp://"

    .line 931
    invoke-virtual {v0, p2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p2

    if-eqz p2, :cond_f

    iget-object v4, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    iget-object p2, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    iget-object p3, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {p3}, Lsilong/gay/MediaDownloadHelper;->cookieFor(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v8

    const/4 v9, 0x0

    move-object v2, p0

    move-object v3, p1

    move-object v5, p4

    move-object v6, v7

    move-object v7, p2

    invoke-static/range {v2 .. v9}, Lsilong/gay/MediaDownloadHelper;->startStreamDownload(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    return-void

    .line 932
    :cond_f
    invoke-static {v0}, Lsilong/gay/MediaDownloadHelper;->isHlsUrl(Ljava/lang/String;)Z

    move-result p2

    if-eqz p2, :cond_10

    invoke-static {p0, p1, p3, p4, v7}, Lsilong/gay/MediaDownloadHelper;->startHlsDownload(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;)V

    return-void

    .line 933
    :cond_10
    iget-object p2, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {p2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p2

    if-eqz p2, :cond_11

    const-string p1, "\u6ca1\u6709\u53ef\u4fdd\u5b58\u7684\u76f4\u94fe"

    invoke-static {p0, p1}, Lsilong/gay/MediaDownloadHelper;->toast(Landroid/app/Activity;Ljava/lang/String;)V

    return-void

    .line 934
    :cond_11
    iget-object p2, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {p2}, Lsilong/gay/MediaDownloadHelper;->cookieFor(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p2

    move-object v2, p1

    move-object v3, p3

    move-object v4, p4

    move-object v5, v7

    move-object v7, p2

    .line 935
    invoke-interface/range {v2 .. v7}, Lsilong/gay/MediaDownloadHelper$Host;->enqueueDownload(Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    goto :goto_7

    .line 920
    :cond_12
    :goto_6
    iget-object p2, p3, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-interface {p1, p2}, Lsilong/gay/MediaDownloadHelper$Host;->openExternal(Ljava/lang/String;)V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_1

    return-void

    :catchall_1
    move-exception p1

    const-string p2, "SilongMediaDl"

    const-string p3, "performSave"

    .line 937
    invoke-static {p2, p3, p1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 938
    new-instance p2, Ljava/lang/StringBuilder;

    const-string p3, "\u4fdd\u5b58\u5931\u8d25\uff1a"

    invoke-direct {p2, p3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p0, p1}, Lsilong/gay/MediaDownloadHelper;->toast(Landroid/app/Activity;Ljava/lang/String;)V

    :goto_7
    return-void
.end method

.method private static pickBest(Ljava/lang/Iterable;Ljava/lang/String;)Ljava/lang/String;
    .locals 11
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/Iterable<",
            "Ljava/lang/String;",
            ">;",
            "Ljava/lang/String;",
            ")",
            "Ljava/lang/String;"
        }
    .end annotation

    .line 692
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 693
    new-instance v1, Ljava/util/ArrayList;

    invoke-direct {v1}, Ljava/util/ArrayList;-><init>()V

    const-string v2, "video"

    .line 694
    invoke-virtual {v2, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    const-string v4, "audio"

    .line 695
    invoke-virtual {v4, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    .line 696
    invoke-interface {p0}, Ljava/lang/Iterable;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :cond_0
    :goto_0
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    const/4 v6, 0x0

    if-eqz v5, :cond_d

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Ljava/lang/String;

    .line 697
    invoke-static {v5}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v7

    if-eqz v7, :cond_1

    goto :goto_0

    .line 698
    :cond_1
    sget-object v7, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v5, v7}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v7

    const-string v8, "blob:"

    .line 699
    invoke-virtual {v7, v8}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v8

    if-nez v8, :cond_0

    const-string v8, "data:"

    invoke-virtual {v7, v8}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v8

    if-eqz v8, :cond_2

    goto :goto_0

    :cond_2
    const-string v8, "http://"

    .line 700
    invoke-virtual {v7, v8}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v8

    if-nez v8, :cond_3

    const-string v8, "https://"

    invoke-virtual {v7, v8}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v8

    if-nez v8, :cond_3

    const-string v8, "ftp://"

    invoke-virtual {v7, v8}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v8

    if-nez v8, :cond_3

    goto :goto_0

    .line 701
    :cond_3
    invoke-static {v7}, Lsilong/gay/MediaDownloadHelper;->isImageUrl(Ljava/lang/String;)Z

    move-result v8

    .line 702
    invoke-static {v7}, Lsilong/gay/MediaDownloadHelper;->isVideoUrl(Ljava/lang/String;)Z

    move-result v9

    .line 703
    invoke-static {v7}, Lsilong/gay/MediaDownloadHelper;->isAudioUrl(Ljava/lang/String;)Z

    move-result v10

    if-eqz v3, :cond_5

    if-nez v8, :cond_0

    if-eqz v10, :cond_4

    goto :goto_0

    :cond_4
    if-nez v9, :cond_8

    .line 707
    invoke-virtual {v7, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v8

    if-nez v8, :cond_8

    const-string v8, "stream"

    invoke-virtual {v7, v8}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v8

    if-nez v8, :cond_8

    const-string v8, "m3u8"

    invoke-virtual {v7, v8}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v8

    if-nez v8, :cond_8

    const-string v8, "mp4"

    invoke-virtual {v7, v8}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v8

    if-nez v8, :cond_8

    const-string v8, "m4s"

    invoke-virtual {v7, v8}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v8

    if-nez v8, :cond_8

    goto :goto_0

    :cond_5
    if-eqz p1, :cond_7

    if-eqz v8, :cond_6

    goto/16 :goto_0

    :cond_6
    if-nez v10, :cond_8

    if-nez v9, :cond_8

    .line 710
    invoke-virtual {v7, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v8

    if-nez v8, :cond_8

    const-string v8, "sound"

    invoke-virtual {v7, v8}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v8

    if-nez v8, :cond_8

    const-string v8, "music"

    invoke-virtual {v7, v8}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v8

    if-nez v8, :cond_8

    goto/16 :goto_0

    .line 712
    :cond_7
    invoke-static {v7}, Lsilong/gay/MediaDownloadHelper;->isMediaLikeUrl(Ljava/lang/String;)Z

    move-result v8

    if-nez v8, :cond_8

    goto/16 :goto_0

    :cond_8
    const/16 v8, 0x3f

    .line 714
    invoke-virtual {v7, v8}, Ljava/lang/String;->indexOf(I)I

    move-result v8

    if-ltz v8, :cond_9

    invoke-virtual {v7, v6, v8}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v7

    :cond_9
    const/16 v8, 0x23

    .line 715
    invoke-virtual {v7, v8}, Ljava/lang/String;->indexOf(I)I

    move-result v8

    if-ltz v8, :cond_a

    invoke-virtual {v7, v6, v8}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v7

    :cond_a
    const-string v6, ".*\\.(m4s|ts)$"

    .line 717
    invoke-virtual {v7, v6}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v6

    if-nez v6, :cond_c

    const-string v6, ".aac"

    invoke-virtual {v7, v6}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v6

    if-eqz v6, :cond_b

    goto :goto_1

    .line 718
    :cond_b
    invoke-interface {v0, v5}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_0

    .line 717
    :cond_c
    :goto_1
    invoke-interface {v1, v5}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_0

    .line 720
    :cond_d
    invoke-interface {v0}, Ljava/util/List;->isEmpty()Z

    move-result p0

    if-eqz p0, :cond_e

    move-object v0, v1

    .line 721
    :cond_e
    invoke-interface {v0}, Ljava/util/List;->isEmpty()Z

    move-result p0

    if-eqz p0, :cond_f

    const-string p0, ""

    return-object p0

    .line 722
    :cond_f
    new-instance p0, Lsilong/gay/MediaDownloadHelper$4;

    invoke-direct {p0}, Lsilong/gay/MediaDownloadHelper$4;-><init>()V

    invoke-static {v0, p0}, Ljava/util/Collections;->sort(Ljava/util/List;Ljava/util/Comparator;)V

    .line 725
    invoke-interface {v0, v6}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Ljava/lang/String;

    return-object p0
.end method

.method private static pickHlsVariant(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Lsilong/gay/MediaDownloadHelper$HlsPick;
    .locals 24
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    move-object/from16 v0, p0

    move-object/from16 v1, p1

    move/from16 v2, p5

    if-eqz v0, :cond_16

    const-string v4, "#EXT-X-STREAM-INF"

    .line 1406
    invoke-virtual {v0, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_16

    const/4 v5, 0x2

    if-le v2, v5, :cond_0

    goto/16 :goto_b

    :cond_0
    const-string v6, "\\r?\\n"

    .line 1407
    invoke-virtual {v0, v6}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v0

    .line 1408
    new-instance v6, Ljava/util/LinkedHashMap;

    invoke-direct {v6}, Ljava/util/LinkedHashMap;-><init>()V

    .line 1410
    array-length v7, v0

    const/4 v8, 0x0

    move v9, v8

    const/4 v10, 0x0

    :goto_0
    const-string v11, "AUDIO"

    if-ge v9, v7, :cond_9

    aget-object v12, v0, v9

    .line 1411
    invoke-virtual {v12}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v12

    const-string v13, "#EXT-X-MEDIA:"

    .line 1412
    invoke-virtual {v12, v13}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v13

    if-nez v13, :cond_1

    goto :goto_1

    .line 1413
    :cond_1
    invoke-static {v12}, Lsilong/gay/MediaDownloadHelper;->parseAttrs(Ljava/lang/String;)Ljava/util/Map;

    move-result-object v12

    const-string v13, "TYPE"

    .line 1414
    invoke-interface {v12, v13}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v13

    check-cast v13, Ljava/lang/String;

    invoke-static {v13}, Lsilong/gay/MediaDownloadHelper;->nullToEmpty(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v13

    invoke-virtual {v13}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v13

    invoke-virtual {v11, v13}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z

    move-result v11

    if-nez v11, :cond_2

    goto :goto_1

    :cond_2
    const-string v11, "URI"

    .line 1415
    invoke-interface {v12, v11}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v11

    check-cast v11, Ljava/lang/String;

    .line 1416
    invoke-static {v11}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v13

    if-eqz v13, :cond_3

    goto :goto_1

    .line 1417
    :cond_3
    invoke-static {v1, v11}, Lsilong/gay/MediaDownloadHelper;->resolveUrl(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v11

    const-string v13, "GROUP-ID"

    .line 1418
    invoke-interface {v12, v13}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v13

    check-cast v13, Ljava/lang/String;

    invoke-static {v13}, Lsilong/gay/MediaDownloadHelper;->nullToEmpty(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v13

    .line 1419
    invoke-virtual {v13}, Ljava/lang/String;->isEmpty()Z

    move-result v14

    if-eqz v14, :cond_4

    const-string v13, "audio"

    :cond_4
    const-string v14, "DEFAULT"

    .line 1420
    invoke-interface {v12, v14}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v12

    check-cast v12, Ljava/lang/String;

    invoke-static {v12}, Lsilong/gay/MediaDownloadHelper;->nullToEmpty(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v12

    invoke-virtual {v12}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v12

    const-string v14, "YES"

    invoke-virtual {v14, v12}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z

    move-result v12

    .line 1421
    invoke-interface {v6, v13}, Ljava/util/Map;->containsKey(Ljava/lang/Object;)Z

    move-result v14

    if-eqz v14, :cond_5

    if-eqz v12, :cond_6

    :cond_5
    invoke-interface {v6, v13, v11}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_6
    if-nez v12, :cond_7

    if-nez v10, :cond_8

    :cond_7
    move-object v10, v11

    :cond_8
    :goto_1
    add-int/lit8 v9, v9, 0x1

    goto :goto_0

    :cond_9
    const-wide/16 v12, -0x1

    const/4 v7, 0x0

    const/4 v9, 0x0

    .line 1425
    :goto_2
    array-length v14, v0

    if-ge v8, v14, :cond_11

    .line 1426
    aget-object v14, v0, v8

    invoke-virtual {v14}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v14

    .line 1427
    invoke-virtual {v14, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v16

    if-nez v16, :cond_a

    move-object v15, v4

    move-object/from16 v20, v10

    move-object v3, v11

    goto/16 :goto_9

    .line 1428
    :cond_a
    invoke-static {v14}, Lsilong/gay/MediaDownloadHelper;->parseAttrs(Ljava/lang/String;)Ljava/util/Map;

    move-result-object v14

    :try_start_0
    const-string v3, "BANDWIDTH"

    .line 1430
    invoke-interface {v14, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/lang/String;

    invoke-static {v3}, Lsilong/gay/MediaDownloadHelper;->nullToEmpty(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    const-string v5, "[^0-9]"

    const-string v15, ""

    invoke-virtual {v3, v5, v15}, Ljava/lang/String;->replaceAll(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    invoke-static {v3}, Ljava/lang/Long;->parseLong(Ljava/lang/String;)J

    move-result-wide v18
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_3

    :catchall_0
    const-wide/16 v18, 0x0

    :goto_3
    const-string v3, "RESOLUTION"

    .line 1432
    invoke-interface {v14, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/lang/String;

    invoke-static {v3}, Lsilong/gay/MediaDownloadHelper;->nullToEmpty(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    const-string v5, "(\\d+)[xX](\\d+)"

    .line 1433
    invoke-static {v5}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v5

    invoke-virtual {v5, v3}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v3

    .line 1434
    invoke-virtual {v3}, Ljava/util/regex/Matcher;->find()Z

    move-result v5

    if-eqz v5, :cond_b

    const/4 v5, 0x1

    invoke-virtual {v3, v5}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v5

    invoke-static {v5}, Lsilong/gay/MediaDownloadHelper;->parseIntSafe(Ljava/lang/String;)I

    move-result v5

    move-object v15, v4

    int-to-long v4, v5

    const-wide/16 v20, 0x3e8

    mul-long v4, v4, v20

    move-object/from16 v20, v10

    const/4 v10, 0x2

    invoke-virtual {v3, v10}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v3

    invoke-static {v3}, Lsilong/gay/MediaDownloadHelper;->parseIntSafe(Ljava/lang/String;)I

    move-result v3

    move-object/from16 v17, v11

    int-to-long v10, v3

    const-wide/16 v22, 0x12c

    mul-long v10, v10, v22

    add-long/2addr v4, v10

    add-long v18, v18, v4

    goto :goto_4

    :cond_b
    move-object v15, v4

    move-object/from16 v20, v10

    move-object/from16 v17, v11

    :goto_4
    add-int/lit8 v3, v8, 0x1

    .line 1436
    :goto_5
    array-length v4, v0

    if-ge v3, v4, :cond_d

    .line 1437
    aget-object v4, v0, v3

    invoke-virtual {v4}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v4

    .line 1438
    invoke-virtual {v4}, Ljava/lang/String;->isEmpty()Z

    move-result v5

    if-nez v5, :cond_c

    const-string v5, "#"

    invoke-virtual {v4, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_c

    goto :goto_6

    :cond_c
    add-int/lit8 v3, v3, 0x1

    goto :goto_5

    :cond_d
    const/4 v4, 0x0

    :goto_6
    if-nez v4, :cond_e

    goto :goto_8

    :cond_e
    cmp-long v3, v18, v12

    if-lez v3, :cond_10

    .line 1443
    invoke-static {v1, v4}, Lsilong/gay/MediaDownloadHelper;->resolveUrl(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v7

    move-object/from16 v3, v17

    .line 1444
    invoke-interface {v14, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Ljava/lang/String;

    .line 1445
    invoke-static {v4}, Lsilong/gay/MediaDownloadHelper;->nullToEmpty(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v5}, Ljava/lang/String;->isEmpty()Z

    move-result v5

    if-eqz v5, :cond_f

    const/4 v9, 0x0

    goto :goto_7

    :cond_f
    invoke-virtual {v4}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v4

    invoke-interface {v6, v4}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Ljava/lang/String;

    move-object v9, v4

    :goto_7
    move-wide/from16 v12, v18

    goto :goto_9

    :cond_10
    :goto_8
    move-object/from16 v3, v17

    :goto_9
    add-int/lit8 v8, v8, 0x1

    move-object v11, v3

    move-object v4, v15

    move-object/from16 v10, v20

    const/4 v5, 0x2

    goto/16 :goto_2

    :cond_11
    move-object v15, v4

    move-object/from16 v20, v10

    if-nez v7, :cond_12

    .line 1448
    new-instance v0, Lsilong/gay/MediaDownloadHelper$HlsPick;

    const/4 v1, 0x0

    invoke-direct {v0, v1, v1}, Lsilong/gay/MediaDownloadHelper$HlsPick;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    return-object v0

    :cond_12
    if-nez v9, :cond_13

    move-object/from16 v10, v20

    goto :goto_a

    :cond_13
    move-object v10, v9

    :goto_a
    const/16 v0, 0x4e20

    move-object/from16 v1, p2

    move-object/from16 v3, p3

    move-object/from16 v4, p4

    .line 1451
    :try_start_1
    invoke-static {v7, v1, v3, v4, v0}, Lsilong/gay/MediaDownloadHelper;->fetchText(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v14

    move-object v0, v15

    .line 1452
    invoke-virtual {v14, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_15

    const/4 v0, 0x1

    add-int/lit8 v19, v2, 0x1

    move-object v15, v7

    move-object/from16 v16, p2

    move-object/from16 v17, p3

    move-object/from16 v18, p4

    .line 1453
    invoke-static/range {v14 .. v19}, Lsilong/gay/MediaDownloadHelper;->pickHlsVariant(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)Lsilong/gay/MediaDownloadHelper$HlsPick;

    move-result-object v0

    if-eqz v0, :cond_15

    .line 1455
    iget-object v1, v0, Lsilong/gay/MediaDownloadHelper$HlsPick;->videoUrl:Ljava/lang/String;

    if-eqz v1, :cond_14

    iget-object v7, v0, Lsilong/gay/MediaDownloadHelper$HlsPick;->videoUrl:Ljava/lang/String;

    .line 1456
    :cond_14
    iget-object v1, v0, Lsilong/gay/MediaDownloadHelper$HlsPick;->audioUrl:Ljava/lang/String;

    if-eqz v1, :cond_15

    iget-object v0, v0, Lsilong/gay/MediaDownloadHelper$HlsPick;->audioUrl:Ljava/lang/String;
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    move-object v10, v0

    .line 1460
    :catchall_1
    :cond_15
    new-instance v0, Lsilong/gay/MediaDownloadHelper$HlsPick;

    invoke-direct {v0, v7, v10}, Lsilong/gay/MediaDownloadHelper$HlsPick;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    return-object v0

    .line 1406
    :cond_16
    :goto_b
    new-instance v0, Lsilong/gay/MediaDownloadHelper$HlsPick;

    const/4 v1, 0x0

    invoke-direct {v0, v1, v1}, Lsilong/gay/MediaDownloadHelper$HlsPick;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    return-object v0
.end method

.method private static probeDownload(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/MediaDownloadHelper$DlProbe;
    .locals 7
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    const/4 v0, 0x0

    move v1, v0

    :goto_0
    const/16 v2, 0x8

    if-ge v1, v2, :cond_11

    const/4 v2, 0x0

    .line 2003
    :try_start_0
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->openConn(Ljava/lang/String;)Ljava/net/URLConnection;

    move-result-object v3

    .line 2004
    instance-of v4, v3, Ljava/net/HttpURLConnection;

    if-eqz v4, :cond_f

    .line 2005
    check-cast v3, Ljava/net/HttpURLConnection;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_5

    .line 2006
    :try_start_1
    invoke-virtual {v3, v0}, Ljava/net/HttpURLConnection;->setInstanceFollowRedirects(Z)V

    const/16 v4, 0x3a98

    .line 2007
    invoke-virtual {v3, v4}, Ljava/net/HttpURLConnection;->setConnectTimeout(I)V

    const/16 v4, 0x4e20

    .line 2008
    invoke-virtual {v3, v4}, Ljava/net/HttpURLConnection;->setReadTimeout(I)V

    const-string v4, "User-Agent"

    .line 2009
    invoke-static {p3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_0

    invoke-static {}, Lsilong/gay/MediaDownloadHelper;->defaultUserAgent()Ljava/lang/String;

    move-result-object v5

    goto :goto_1

    :cond_0
    move-object v5, p3

    :goto_1
    invoke-virtual {v3, v4, v5}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    const-string v4, "Accept"

    const-string v5, "*/*"

    .line 2010
    invoke-virtual {v3, v4, v5}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    const-string v4, "Accept-Encoding"

    const-string v5, "identity"

    .line 2011
    invoke-virtual {v3, v4, v5}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    const-string v4, "Range"

    const-string v5, "bytes=0-0"

    .line 2012
    invoke-virtual {v3, v4, v5}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 2013
    invoke-static {p1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_1

    const-string v4, "Referer"

    invoke-virtual {v3, v4, p1}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 2014
    :cond_1
    invoke-static {p2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_2

    const-string v4, "Cookie"

    invoke-virtual {v3, v4, p2}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 2015
    :cond_2
    invoke-virtual {v3}, Ljava/net/HttpURLConnection;->getResponseCode()I

    move-result v4
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_4

    const/16 v5, 0x12d

    const-string v6, "HTTP "

    if-eq v4, v5, :cond_c

    const/16 v5, 0x12e

    if-eq v4, v5, :cond_c

    const/16 v5, 0x12f

    if-eq v4, v5, :cond_c

    const/16 v5, 0x133

    if-eq v4, v5, :cond_c

    const/16 v5, 0x134

    if-ne v4, v5, :cond_3

    goto/16 :goto_4

    :cond_3
    const/16 p1, 0x1a0

    const-wide/16 p2, 0x0

    const-string v1, "Content-Range"

    const/4 v5, 0x1

    if-ne v4, p1, :cond_6

    .line 2024
    :try_start_2
    new-instance p1, Lsilong/gay/MediaDownloadHelper$DlProbe;

    invoke-direct {p1, v2}, Lsilong/gay/MediaDownloadHelper$DlProbe;-><init>(Lsilong/gay/MediaDownloadHelper$DlProbe-IA;)V

    .line 2025
    iput-object p0, p1, Lsilong/gay/MediaDownloadHelper$DlProbe;->finalUrl:Ljava/lang/String;

    .line 2026
    invoke-virtual {v3}, Ljava/net/HttpURLConnection;->getContentType()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->headerSafe(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    sget-object v2, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v2}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    iput-object p0, p1, Lsilong/gay/MediaDownloadHelper$DlProbe;->contentType:Ljava/lang/String;

    .line 2027
    invoke-virtual {v3, v1}, Ljava/net/HttpURLConnection;->getHeaderField(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    .line 2028
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->parseTotalFromContentRange(Ljava/lang/String;)J

    move-result-wide v1

    .line 2029
    iput-wide v1, p1, Lsilong/gay/MediaDownloadHelper$DlProbe;->total:J

    cmp-long p0, v1, p2

    if-lez p0, :cond_4

    move v0, v5

    .line 2030
    :cond_4
    iput-boolean v0, p1, Lsilong/gay/MediaDownloadHelper$DlProbe;->acceptsRange:Z
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_4

    if-eqz v3, :cond_5

    .line 2050
    :try_start_3
    invoke-virtual {v3}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    :catchall_0
    :cond_5
    return-object p1

    :cond_6
    const/16 p1, 0xc8

    if-lt v4, p1, :cond_b

    const/16 p1, 0x190

    if-ge v4, p1, :cond_b

    .line 2034
    :try_start_4
    new-instance p1, Lsilong/gay/MediaDownloadHelper$DlProbe;

    invoke-direct {p1, v2}, Lsilong/gay/MediaDownloadHelper$DlProbe;-><init>(Lsilong/gay/MediaDownloadHelper$DlProbe-IA;)V

    .line 2035
    iput-object p0, p1, Lsilong/gay/MediaDownloadHelper$DlProbe;->finalUrl:Ljava/lang/String;

    .line 2036
    invoke-virtual {v3}, Ljava/net/HttpURLConnection;->getContentType()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->headerSafe(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    sget-object v2, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v2}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    iput-object p0, p1, Lsilong/gay/MediaDownloadHelper$DlProbe;->contentType:Ljava/lang/String;

    const/16 p0, 0xce

    if-ne v4, p0, :cond_8

    .line 2038
    invoke-virtual {v3, v1}, Ljava/net/HttpURLConnection;->getHeaderField(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    .line 2039
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->parseTotalFromContentRange(Ljava/lang/String;)J

    move-result-wide v1

    .line 2040
    iput-wide v1, p1, Lsilong/gay/MediaDownloadHelper$DlProbe;->total:J

    cmp-long p2, v1, p2

    if-lez p2, :cond_7

    if-eqz p0, :cond_7

    .line 2041
    sget-object p2, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, p2}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    const-string p2, "bytes"

    invoke-virtual {p0, p2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p0

    if-eqz p0, :cond_7

    goto :goto_2

    :cond_7
    move v5, v0

    :goto_2
    iput-boolean v5, p1, Lsilong/gay/MediaDownloadHelper$DlProbe;->acceptsRange:Z

    const-string p0, "Accept-Ranges"

    .line 2042
    invoke-virtual {v3, p0}, Ljava/net/HttpURLConnection;->getHeaderField(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    .line 2043
    iget-boolean p2, p1, Lsilong/gay/MediaDownloadHelper$DlProbe;->acceptsRange:Z

    if-eqz p2, :cond_9

    if-eqz p0, :cond_9

    sget-object p2, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, p2}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    const-string p2, "none"

    invoke-virtual {p0, p2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_9

    iput-boolean v0, p1, Lsilong/gay/MediaDownloadHelper$DlProbe;->acceptsRange:Z
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_4

    goto :goto_3

    .line 2045
    :cond_8
    :try_start_5
    invoke-virtual {v3}, Ljava/net/HttpURLConnection;->getContentLengthLong()J

    move-result-wide p2

    iput-wide p2, p1, Lsilong/gay/MediaDownloadHelper$DlProbe;->total:J
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_1

    .line 2046
    :catchall_1
    :try_start_6
    iput-boolean v0, p1, Lsilong/gay/MediaDownloadHelper$DlProbe;->acceptsRange:Z
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_4

    :cond_9
    :goto_3
    if-eqz v3, :cond_a

    .line 2050
    :try_start_7
    invoke-virtual {v3}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_2

    :catchall_2
    :cond_a
    return-object p1

    .line 2033
    :cond_b
    :try_start_8
    new-instance p0, Ljava/lang/Exception;

    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p1, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-direct {p0, p1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw p0

    :cond_c
    :goto_4
    const-string v2, "Location"

    .line 2017
    invoke-virtual {v3, v2}, Ljava/net/HttpURLConnection;->getHeaderField(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    .line 2018
    invoke-static {v2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_e

    .line 2019
    invoke-static {p0, v2}, Lsilong/gay/MediaDownloadHelper;->resolveUrl(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0
    :try_end_8
    .catchall {:try_start_8 .. :try_end_8} :catchall_4

    if-eqz v3, :cond_d

    .line 2050
    :try_start_9
    invoke-virtual {v3}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_9
    .catchall {:try_start_9 .. :try_end_9} :catchall_3

    :catchall_3
    :cond_d
    add-int/lit8 v1, v1, 0x1

    goto/16 :goto_0

    .line 2018
    :cond_e
    :try_start_a
    new-instance p0, Ljava/lang/Exception;

    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p1, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-direct {p0, p1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw p0
    :try_end_a
    .catchall {:try_start_a .. :try_end_a} :catchall_4

    :catchall_4
    move-exception p0

    move-object v2, v3

    goto :goto_5

    .line 2004
    :cond_f
    :try_start_b
    new-instance p0, Ljava/lang/Exception;

    const-string p1, "\u975e HTTP \u8d44\u6e90"

    invoke-direct {p0, p1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw p0
    :try_end_b
    .catchall {:try_start_b .. :try_end_b} :catchall_5

    :catchall_5
    move-exception p0

    :goto_5
    if-eqz v2, :cond_10

    .line 2050
    :try_start_c
    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_c
    .catchall {:try_start_c .. :try_end_c} :catchall_6

    .line 2051
    :catchall_6
    :cond_10
    throw p0

    .line 2053
    :cond_11
    new-instance p0, Ljava/lang/Exception;

    const-string p1, "\u91cd\u5b9a\u5411\u6b21\u6570\u8fc7\u591a"

    invoke-direct {p0, p1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw p0
.end method

.method private static probeTrackMask(Ljava/io/File;)I
    .locals 0

    .line 1690
    invoke-static {p0}, Lsilong/gay/SilongVideoRemuxer;->probeTrackMask(Ljava/io/File;)I

    move-result p0

    return p0
.end method

.method public static recordNetworkResource(Landroid/webkit/WebView;Ljava/lang/String;)V
    .locals 5

    if-eqz p0, :cond_5

    .line 321
    invoke-static {p1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_0

    goto :goto_3

    .line 324
    :cond_0
    :try_start_0
    sget-object v0, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p1, v0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v0

    .line 325
    invoke-static {v0}, Lsilong/gay/MediaDownloadHelper;->isMediaLikeUrl(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_1

    return-void

    .line 326
    :cond_1
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->state(Landroid/webkit/WebView;)Lsilong/gay/MediaDownloadHelper$PageState;

    move-result-object p0

    .line 327
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    .line 328
    monitor-enter p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    const/4 v2, 0x0

    move v3, v2

    .line 329
    :goto_0
    :try_start_1
    iget-object v4, p0, Lsilong/gay/MediaDownloadHelper$PageState;->sniffed:Ljava/util/List;

    invoke-interface {v4}, Ljava/util/List;->size()I

    move-result v4

    if-ge v3, v4, :cond_3

    .line 330
    iget-object v4, p0, Lsilong/gay/MediaDownloadHelper$PageState;->sniffed:Ljava/util/List;

    invoke-interface {v4, v3}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Lsilong/gay/MediaDownloadHelper$Sniffed;

    iget-object v4, v4, Lsilong/gay/MediaDownloadHelper$Sniffed;->url:Ljava/lang/String;

    invoke-virtual {p1, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v4

    if-eqz v4, :cond_2

    iget-object v4, p0, Lsilong/gay/MediaDownloadHelper$PageState;->sniffed:Ljava/util/List;

    invoke-interface {v4, v3}, Ljava/util/List;->remove(I)Ljava/lang/Object;

    goto :goto_1

    :cond_2
    add-int/lit8 v3, v3, 0x1

    goto :goto_0

    .line 332
    :cond_3
    :goto_1
    iget-object v3, p0, Lsilong/gay/MediaDownloadHelper$PageState;->sniffed:Ljava/util/List;

    new-instance v4, Lsilong/gay/MediaDownloadHelper$Sniffed;

    invoke-direct {v4, p1, v0, v1}, Lsilong/gay/MediaDownloadHelper$Sniffed;-><init>(Ljava/lang/String;J)V

    invoke-interface {v3, v2, v4}, Ljava/util/List;->add(ILjava/lang/Object;)V

    .line 333
    :goto_2
    iget-object p1, p0, Lsilong/gay/MediaDownloadHelper$PageState;->sniffed:Ljava/util/List;

    invoke-interface {p1}, Ljava/util/List;->size()I

    move-result p1

    const/16 v0, 0x50

    if-le p1, v0, :cond_4

    iget-object p1, p0, Lsilong/gay/MediaDownloadHelper$PageState;->sniffed:Ljava/util/List;

    iget-object v0, p0, Lsilong/gay/MediaDownloadHelper$PageState;->sniffed:Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->size()I

    move-result v0

    add-int/lit8 v0, v0, -0x1

    invoke-interface {p1, v0}, Ljava/util/List;->remove(I)Ljava/lang/Object;

    goto :goto_2

    .line 334
    :cond_4
    monitor-exit p0

    goto :goto_3

    :catchall_0
    move-exception p1

    monitor-exit p0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :try_start_2
    throw p1
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    :catchall_1
    :cond_5
    :goto_3
    return-void
.end method

.method private static reinjectAll()V
    .locals 3

    :try_start_0
    sget-object v0, Lsilong/gay/MediaDownloadHelper;->ATTACHED:Ljava/util/WeakHashMap;

    .line 210
    monitor-enter v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    :try_start_1
    new-instance v1, Ljava/util/ArrayList;

    invoke-virtual {v0}, Ljava/util/WeakHashMap;->keySet()Ljava/util/Set;

    move-result-object v2

    invoke-direct {v1, v2}, Ljava/util/ArrayList;-><init>(Ljava/util/Collection;)V

    monitor-exit v0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    .line 211
    :try_start_2
    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :goto_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_1

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/webkit/WebView;

    if-nez v1, :cond_0

    goto :goto_0

    .line 213
    :cond_0
    invoke-static {v1}, Lsilong/gay/MediaDownloadHelper;->inject(Landroid/webkit/WebView;)V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    goto :goto_0

    :catchall_0
    move-exception v1

    .line 210
    :try_start_3
    monitor-exit v0
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    :try_start_4
    throw v1
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1

    :catchall_1
    :cond_1
    return-void
.end method

.method private static remuxToMp4(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z
    .locals 2

    const-string v0, "SilongMediaDl"

    const-string v1, "remuxToMp4(Media3) failed: "

    .line 1624
    :try_start_0
    invoke-static {p0, p1, p2}, Lsilong/gay/SilongVideoRemuxer;->remuxToMp4(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/SilongVideoRemuxer$Result;

    move-result-object p1

    .line 1625
    iget-boolean p2, p1, Lsilong/gay/SilongVideoRemuxer$Result;->ok:Z

    if-nez p2, :cond_0

    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object v1, p1, Lsilong/gay/SilongVideoRemuxer$Result;->error:Ljava/lang/String;

    invoke-virtual {p2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    const-string v1, " v="

    invoke-virtual {p2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    iget v1, p1, Lsilong/gay/SilongVideoRemuxer$Result;->videoSamples:I

    invoke-virtual {p2, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p2

    const-string v1, " a="

    invoke-virtual {p2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    iget v1, p1, Lsilong/gay/SilongVideoRemuxer$Result;->audioSamples:I

    invoke-virtual {p2, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-static {v0, p2}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;)I

    .line 1626
    :cond_0
    iget-boolean p0, p1, Lsilong/gay/SilongVideoRemuxer$Result;->ok:Z
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    return p0

    :catchall_0
    move-exception p1

    const-string p2, "remuxToMp4(Media3) exception"

    .line 1628
    invoke-static {v0, p2, p1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 1629
    :try_start_1
    new-instance p1, Ljava/io/File;

    invoke-direct {p1, p0}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/io/File;->delete()Z
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    :catchall_1
    const/4 p0, 0x0

    return p0
.end method

.method private static resolveFileName(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/lang/String;
    .locals 14

    const-string v0, "silong_file_"

    const-string v1, "magnet_"

    const-string v2, "silong_magnet_"

    .line 2721
    :try_start_0
    iget-object v3, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    invoke-static {v3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_0

    .line 2722
    iget-object v3, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    invoke-static {v3}, Lsilong/gay/MediaDownloadHelper;->sanitizeFileName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    .line 2723
    invoke-static {v3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_0

    invoke-static {v3, p0}, Lsilong/gay/MediaDownloadHelper;->ensureExt(Ljava/lang/String;Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 2725
    :cond_0
    iget-object v3, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    const-string v4, ""

    if-nez v3, :cond_1

    move-object v3, v4

    goto :goto_0

    :cond_1
    :try_start_1
    iget-object v3, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    .line 2726
    :goto_0
    iget-object v5, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    invoke-static {v5}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v5
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    const-string v6, "silong_audio_"

    const-string v7, "silong_video_"

    const-string v8, "silong_image_"

    const-string v9, "audio"

    const-string v10, "video"

    const-string v11, "image"

    const-string v12, "."

    if-eqz v5, :cond_11

    :try_start_2
    const-string v5, "data:"

    invoke-virtual {v3, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_2

    goto/16 :goto_5

    :cond_2
    const-string v5, "magnet:"

    .line 2732
    invoke-virtual {v3, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    const-string v13, "UTF-8"

    if-eqz v5, :cond_6

    :try_start_3
    const-string p0, "dn=([^&]+)"

    .line 2733
    invoke-static {p0}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object p0

    invoke-virtual {p0, v3}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object p0

    .line 2734
    invoke-virtual {p0}, Ljava/util/regex/Matcher;->find()Z

    move-result v5
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_1

    const-string v6, ".torrent"

    const/4 v7, 0x1

    if-eqz v5, :cond_4

    :try_start_4
    invoke-virtual {p0, v7}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object p0

    invoke-static {p0, v13}, Ljava/net/URLDecoder;->decode(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->sanitizeFileName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->isEmpty()Z

    move-result v5

    if-nez v5, :cond_4

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {p0, v12}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_3

    goto :goto_1

    :cond_3
    move-object v4, v6

    :goto_1
    invoke-virtual {v1, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_4
    const-string p0, "btih:([a-zA-Z0-9]+)"

    .line 2735
    invoke-static {p0}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object p0

    invoke-virtual {p0, v3}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object p0

    .line 2736
    invoke-virtual {p0}, Ljava/util/regex/Matcher;->find()Z

    move-result v3

    if-eqz v3, :cond_5

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, v7}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {p0, v7}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result p0

    const/16 v3, 0xc

    invoke-static {v3, p0}, Ljava/lang/Math;->min(II)I

    move-result p0

    const/4 v3, 0x0

    invoke-virtual {v1, v3, p0}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 2737
    :cond_5
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v1

    invoke-virtual {p0, v1, v2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1

    return-object p0

    .line 2740
    :cond_6
    :try_start_5
    invoke-static {v3}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v1

    .line 2741
    invoke-virtual {v1}, Landroid/net/Uri;->getLastPathSegment()Ljava/lang/String;

    move-result-object v2

    .line 2742
    invoke-static {v2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_8

    .line 2743
    invoke-static {v2, v13}, Ljava/net/URLDecoder;->decode(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    const-string v5, "format"

    .line 2744
    invoke-virtual {v1, v5}, Landroid/net/Uri;->getQueryParameter(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 2745
    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_7

    const/16 v5, 0x2e

    invoke-virtual {v2, v5}, Ljava/lang/String;->indexOf(I)I

    move-result v5

    if-gez v5, :cond_7

    new-instance v5, Ljava/lang/StringBuilder;

    invoke-direct {v5}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v5, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    .line 2746
    :cond_7
    invoke-static {v2}, Lsilong/gay/MediaDownloadHelper;->sanitizeFileName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 2747
    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-nez v2, :cond_8

    invoke-static {v1, p0}, Lsilong/gay/MediaDownloadHelper;->ensureExt(Ljava/lang/String;Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/lang/String;

    move-result-object p0
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_0

    return-object p0

    .line 2750
    :catchall_0
    :cond_8
    :try_start_6
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->resolveMime(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/lang/String;

    move-result-object v1

    invoke-static {v1}, Lsilong/gay/MediaDownloadHelper;->extFromMime(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 2751
    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_9

    invoke-static {v3}, Lsilong/gay/MediaDownloadHelper;->extFromUrl(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 2752
    :cond_9
    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_c

    .line 2753
    iget-object v2, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v11, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_a

    const-string v1, "jpg"

    goto :goto_2

    .line 2754
    :cond_a
    iget-object v2, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_b

    const-string v1, "mp4"

    goto :goto_2

    .line 2755
    :cond_b
    iget-object v2, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v9, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_c

    const-string v1, "mp3"

    .line 2757
    :cond_c
    :goto_2
    iget-object v2, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v11, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_d

    move-object v6, v8

    goto :goto_3

    :cond_d
    iget-object v2, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_e

    move-object v6, v7

    goto :goto_3

    :cond_e
    iget-object p0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v9, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_f

    goto :goto_3

    :cond_f
    move-object v6, v0

    .line 2758
    :goto_3
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p0, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    invoke-virtual {p0, v2, v3}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_10

    goto :goto_4

    :cond_10
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v12}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    :goto_4
    invoke-virtual {p0, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 2727
    :cond_11
    :goto_5
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->resolveMime(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/lang/String;

    move-result-object v1

    .line 2728
    invoke-static {v1}, Lsilong/gay/MediaDownloadHelper;->extFromMime(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 2729
    iget-object v2, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v11, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_12

    move-object v6, v8

    goto :goto_6

    :cond_12
    iget-object v2, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_13

    move-object v6, v7

    goto :goto_6

    :cond_13
    iget-object p0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v9, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_14

    goto :goto_6

    :cond_14
    move-object v6, v0

    .line 2730
    :goto_6
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p0, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    invoke-virtual {p0, v2, v3}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_15

    goto :goto_7

    :cond_15
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v12}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    :goto_7
    invoke-virtual {p0, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_1

    return-object p0

    .line 2759
    :catchall_1
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    invoke-virtual {p0, v0, v1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private static resolveFreshDownloadUrl(Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;)Ljava/lang/String;
    .locals 6

    const-string v0, ""

    const-string v1, "https://x.com/i/status/"

    if-eqz p0, :cond_0

    .line 2134
    :try_start_0
    iget-object v2, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {v2}, Lsilong/gay/TwitterMediaResolver;->isTwitterUrl(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_0

    iget-object v2, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {v2}, Lsilong/gay/TwitterMediaResolver;->extractTweetId(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    goto :goto_0

    :cond_0
    move-object v2, v0

    .line 2135
    :goto_0
    invoke-virtual {v2}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    if-eqz v3, :cond_1

    invoke-static {p1}, Lsilong/gay/TwitterMediaResolver;->isTwitterUrl(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_1

    invoke-static {p1}, Lsilong/gay/TwitterMediaResolver;->extractTweetId(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    .line 2136
    :cond_1
    invoke-virtual {v2}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    const/4 v4, 0x0

    if-nez v3, :cond_7

    .line 2137
    invoke-static {v2}, Lsilong/gay/TwitterMediaResolver;->invalidate(Ljava/lang/String;)V

    .line 2138
    invoke-static {p1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_2

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    goto :goto_1

    :cond_2
    move-object v1, p1

    :goto_1
    invoke-static {v2, v1}, Lsilong/gay/TwitterMediaResolver;->resolve(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object v1

    if-eqz v1, :cond_6

    .line 2139
    invoke-virtual {v1}, Lsilong/gay/TwitterMediaResolver$Resolved;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_6

    iget-object v2, v1, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {v2}, Ljava/util/List;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_6

    .line 2140
    iget-object p1, v1, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {p1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :cond_3
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_5

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/lang/String;

    if-eqz p0, :cond_4

    .line 2141
    iget-object v3, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-virtual {v2, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_3

    :cond_4
    return-object v2

    .line 2143
    :cond_5
    iget-object p0, v1, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {p0, v4}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Ljava/lang/String;

    return-object p0

    :cond_6
    if-eqz v1, :cond_7

    .line 2145
    iget-object v2, v1, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    invoke-interface {v2}, Ljava/util/List;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_7

    iget-object p0, v1, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    invoke-interface {p0, v4}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Ljava/lang/String;

    return-object p0

    .line 2147
    :cond_7
    invoke-static {p1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    const-string v2, "https://"

    const-string v3, "http://"

    if-nez v1, :cond_9

    :try_start_1
    invoke-virtual {p1, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_8

    invoke-virtual {p1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_9

    .line 2148
    :cond_8
    invoke-static {p1}, Lsilong/gay/GenericMediaResolver;->resolve(Ljava/lang/String;)Lsilong/gay/GenericMediaResolver$Result;

    move-result-object v1

    if-eqz v1, :cond_9

    .line 2149
    invoke-virtual {v1}, Lsilong/gay/GenericMediaResolver$Result;->isEmpty()Z

    move-result v5

    if-nez v5, :cond_9

    iget-object p0, v1, Lsilong/gay/GenericMediaResolver$Result;->videos:Ljava/util/List;

    invoke-interface {p0, v4}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Ljava/lang/String;

    return-object p0

    :cond_9
    if-eqz p0, :cond_d

    .line 2151
    iget-object v1, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_d

    iget-object v1, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-virtual {v1, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_a

    iget-object v1, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-virtual {v1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_d

    .line 2152
    :cond_a
    iget-object p0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    const-string v1, "video.twimg.com"

    .line 2153
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_b

    const-string v1, "twimg.com"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_d

    .line 2154
    :cond_b
    invoke-static {p1}, Lsilong/gay/TwitterMediaResolver;->extractTweetId(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-static {p0, p1}, Lsilong/gay/TwitterMediaResolver;->resolve(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object p0

    if-eqz p0, :cond_d

    .line 2155
    invoke-virtual {p0}, Lsilong/gay/TwitterMediaResolver$Resolved;->isEmpty()Z

    move-result p1

    if-nez p1, :cond_d

    iget-object p1, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {p1}, Ljava/util/List;->isEmpty()Z

    move-result p1

    if-nez p1, :cond_c

    iget-object p0, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    :goto_2
    invoke-interface {p0, v4}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Ljava/lang/String;

    goto :goto_3

    :cond_c
    iget-object p0, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    goto :goto_2

    :goto_3
    return-object p0

    :catchall_0
    :cond_d
    return-object v0
.end method

.method private static resolveItem(Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;)Lsilong/gay/MediaDownloadHelper$MediaItem;
    .locals 10

    .line 611
    iget-object v0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-static {v0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_0

    iget-object v0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    iget-object v1, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    invoke-static {v0, v1}, Lsilong/gay/MediaDownloadHelper;->guessTypeFromUrl(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    iput-object v0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    .line 612
    :cond_0
    iget-object v0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    invoke-static {v0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_2

    if-eqz p0, :cond_2

    invoke-virtual {p0}, Landroid/webkit/WebView;->getUrl()Ljava/lang/String;

    move-result-object v0

    if-nez v0, :cond_1

    const-string v0, ""

    goto :goto_0

    :cond_1
    invoke-virtual {p0}, Landroid/webkit/WebView;->getUrl()Ljava/lang/String;

    move-result-object v0

    :goto_0
    iput-object v0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    .line 613
    :cond_2
    iget-object v0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    invoke-static {v0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_3

    .line 614
    invoke-static {p1}, Lsilong/gay/MediaDownloadHelper;->parseDataUrlInto(Lsilong/gay/MediaDownloadHelper$MediaItem;)V

    return-object p1

    .line 617
    :cond_3
    iget-object v0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    if-nez v0, :cond_4

    const-string v0, ""

    goto :goto_1

    :cond_4
    iget-object v0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    sget-object v1, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v0, v1}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v0

    :goto_1
    const-string v1, "blob:"

    .line 618
    invoke-virtual {v0, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    const-string v2, "data:"

    .line 619
    invoke-virtual {v0, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_5

    .line 620
    invoke-static {p1}, Lsilong/gay/MediaDownloadHelper;->parseDataUrlInto(Lsilong/gay/MediaDownloadHelper$MediaItem;)V

    return-object p1

    :cond_5
    const-string v0, "video"

    .line 623
    iget-object v2, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_6

    const-string v0, "audio"

    iget-object v2, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_6

    if-eqz v1, :cond_13

    .line 624
    :cond_6
    new-instance v0, Ljava/util/LinkedHashSet;

    invoke-direct {v0}, Ljava/util/LinkedHashSet;-><init>()V

    if-nez v1, :cond_7

    .line 625
    iget-object v2, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {v2}, Lsilong/gay/MediaDownloadHelper;->isValidDirect(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_7

    iget-object v2, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-virtual {v0, v2}, Ljava/util/LinkedHashSet;->add(Ljava/lang/Object;)Z

    .line 627
    :cond_7
    iget-object v2, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->resources:Ljava/util/List;

    invoke-interface {v2}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v2

    :cond_8
    :goto_2
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_9

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/lang/String;

    invoke-static {v3}, Lsilong/gay/MediaDownloadHelper;->isValidDirect(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_8

    invoke-virtual {v0, v3}, Ljava/util/LinkedHashSet;->add(Ljava/lang/Object;)Z

    goto :goto_2

    :cond_9
    if-eqz p0, :cond_c

    .line 629
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->state(Landroid/webkit/WebView;)Lsilong/gay/MediaDownloadHelper$PageState;

    move-result-object p0

    .line 630
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    .line 631
    monitor-enter p0

    .line 632
    :try_start_0
    iget-object v4, p0, Lsilong/gay/MediaDownloadHelper$PageState;->sniffed:Ljava/util/List;

    invoke-interface {v4}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v4

    :cond_a
    :goto_3
    invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_b

    invoke-interface {v4}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Lsilong/gay/MediaDownloadHelper$Sniffed;

    .line 633
    iget-wide v6, v5, Lsilong/gay/MediaDownloadHelper$Sniffed;->at:J

    sub-long v6, v2, v6

    const-wide/32 v8, 0x2bf20

    cmp-long v6, v6, v8

    if-gtz v6, :cond_a

    iget-object v5, v5, Lsilong/gay/MediaDownloadHelper$Sniffed;->url:Ljava/lang/String;

    invoke-virtual {v0, v5}, Ljava/util/LinkedHashSet;->add(Ljava/lang/Object;)Z

    goto :goto_3

    .line 635
    :cond_b
    monitor-exit p0

    goto :goto_4

    :catchall_0
    move-exception p1

    monitor-exit p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    throw p1

    .line 638
    :cond_c
    :goto_4
    iget-object p0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->candidates:Ljava/util/List;

    invoke-interface {p0}, Ljava/util/List;->clear()V

    .line 639
    iget-object p0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->candidates:Ljava/util/List;

    invoke-interface {p0, v0}, Ljava/util/List;->addAll(Ljava/util/Collection;)Z

    .line 642
    iget-object p0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-static {v0, p0}, Lsilong/gay/MediaDownloadHelper;->pickBest(Ljava/lang/Iterable;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    .line 643
    invoke-static {p0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_12

    .line 644
    iput-object p0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    .line 645
    iget-object v0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    invoke-static {p0, v0}, Lsilong/gay/MediaDownloadHelper;->guessTypeFromUrl(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    const-string v2, "video"

    .line 647
    iget-object v3, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v2, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_e

    const-string v2, "audio"

    iget-object v3, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v2, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_d

    goto :goto_5

    .line 648
    :cond_d
    iput-object v0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    goto :goto_6

    .line 647
    :cond_e
    :goto_5
    iget-object v0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    iput-object v0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    .line 649
    :goto_6
    iget-object v0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    invoke-static {v0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_f

    const-string v0, "application/octet-stream"

    iget-object v2, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    invoke-virtual {v0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_10

    :cond_f
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->mimeFromUrl(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    iput-object p0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    .line 650
    :cond_10
    iget-object p0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->source:Ljava/lang/String;

    invoke-static {p0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_13

    if-eqz v1, :cond_11

    const-string p0, "\u6d41\u5a92\u4f53\u55c5\u63a2\uff08blob \u5df2\u8fd8\u539f\uff09"

    goto :goto_7

    :cond_11
    const-string p0, "\u5a92\u4f53\u55c5\u63a2"

    :goto_7
    iput-object p0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->source:Ljava/lang/String;

    goto :goto_8

    :cond_12
    if-eqz v1, :cond_13

    const-string p0, ""

    .line 652
    iput-object p0, p1, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    :cond_13
    :goto_8
    return-object p1
.end method

.method private static resolveMime(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/lang/String;
    .locals 4

    .line 2792
    iget-object v0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    if-nez v0, :cond_0

    const-string v0, ""

    goto :goto_0

    :cond_0
    iget-object v0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    sget-object v1, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v0, v1}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v0

    .line 2793
    :goto_0
    invoke-static {v0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    const-string v2, "application/octet-stream"

    if-nez v1, :cond_1

    invoke-virtual {v2, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_1

    const-string v1, "text/plain"

    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_1

    iget-object p0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    return-object p0

    .line 2794
    :cond_1
    iget-object v0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    invoke-static {v0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_3

    iget-object v0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    const-string v1, "data:"

    invoke-virtual {v0, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_3

    .line 2795
    iget-object v0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    const/16 v1, 0x2c

    invoke-virtual {v0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v0

    const/4 v1, 0x5

    if-le v0, v1, :cond_3

    .line 2797
    iget-object v3, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    invoke-virtual {v3, v1, v0}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v0

    const/16 v1, 0x3b

    .line 2798
    invoke-virtual {v0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v1

    if-ltz v1, :cond_2

    const/4 v3, 0x0

    invoke-virtual {v0, v3, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v0

    .line 2799
    :cond_2
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-nez v1, :cond_3

    return-object v0

    .line 2802
    :cond_3
    iget-object v0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {v0}, Lsilong/gay/MediaDownloadHelper;->mimeFromUrl(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    .line 2803
    invoke-static {v0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_4

    return-object v0

    :cond_4
    const-string v0, "image"

    .line 2804
    iget-object v1, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_5

    const-string p0, "image/jpeg"

    return-object p0

    :cond_5
    const-string v0, "video"

    .line 2805
    iget-object v1, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_6

    const-string p0, "video/mp4"

    return-object p0

    :cond_6
    const-string v0, "audio"

    .line 2806
    iget-object p0, p0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_7

    const-string p0, "audio/mpeg"

    return-object p0

    :cond_7
    return-object v2
.end method

.method private static resolveUrl(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    .locals 2

    .line 1895
    :try_start_0
    new-instance v0, Ljava/net/URL;

    new-instance v1, Ljava/net/URL;

    invoke-direct {v1, p0}, Ljava/net/URL;-><init>(Ljava/lang/String;)V

    invoke-direct {v0, v1, p1}, Ljava/net/URL;-><init>(Ljava/net/URL;Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/net/URL;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    return-object p0

    :catchall_0
    return-object p1
.end method

.method public static sanitizeFileName(Ljava/lang/String;)Ljava/lang/String;
    .locals 5

    .line 2696
    :try_start_0
    invoke-static {p0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_0

    const-string p0, ""

    return-object p0

    .line 2697
    :cond_0
    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    const/16 v0, 0x5c

    const/16 v1, 0x5f

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->replace(CC)Ljava/lang/String;

    move-result-object p0

    const/16 v0, 0x2f

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->replace(CC)Ljava/lang/String;

    move-result-object p0

    const/16 v0, 0x3a

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->replace(CC)Ljava/lang/String;

    move-result-object p0

    const/16 v0, 0x2a

    .line 2698
    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->replace(CC)Ljava/lang/String;

    move-result-object p0

    const/16 v0, 0x3f

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->replace(CC)Ljava/lang/String;

    move-result-object p0

    const/16 v0, 0x22

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->replace(CC)Ljava/lang/String;

    move-result-object p0

    const/16 v0, 0x3c

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->replace(CC)Ljava/lang/String;

    move-result-object p0

    const/16 v0, 0x3e

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->replace(CC)Ljava/lang/String;

    move-result-object p0

    const/16 v0, 0x7c

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->replace(CC)Ljava/lang/String;

    move-result-object p0

    .line 2699
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    const/16 v1, 0x78

    if-le v0, v1, :cond_2

    const/16 v0, 0x2e

    .line 2700
    invoke-virtual {p0, v0}, Ljava/lang/String;->lastIndexOf(I)I

    move-result v0

    const/4 v2, 0x0

    if-lez v0, :cond_1

    .line 2701
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v3

    sub-int/2addr v3, v0

    const/16 v4, 0xa

    if-gt v3, v4, :cond_1

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const/16 v3, 0x73

    invoke-virtual {p0, v2, v3}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {p0, v0}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    goto :goto_0

    .line 2702
    :cond_1
    invoke-virtual {p0, v2, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :cond_2
    :goto_0
    return-object p0

    :catchall_0
    const-string p0, "silong_file"

    return-object p0
.end method

.method private static saveDataUrl(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;)V
    .locals 7

    .line 949
    iget-object v0, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    invoke-static {v0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_0

    iget-object p2, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    goto :goto_0

    :cond_0
    iget-object p2, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    :goto_0
    move-object v2, p2

    .line 950
    new-instance p2, Ljava/lang/Thread;

    new-instance v6, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda11;

    move-object v0, v6

    move-object v1, p4

    move-object v3, p0

    move-object v4, p3

    move-object v5, p1

    invoke-direct/range {v0 .. v5}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda11;-><init>(Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;Ljava/lang/String;Lsilong/gay/MediaDownloadHelper$Host;)V

    const-string p0, "silong-save-data"

    invoke-direct {p2, v6, p0}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    .line 981
    invoke-virtual {p2}, Ljava/lang/Thread;->start()V

    return-void
.end method

.method private static scoreMedia(Ljava/lang/String;)I
    .locals 6

    const/4 v0, 0x0

    .line 730
    :try_start_0
    sget-object v1, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v1}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    const/16 v1, 0x3f

    .line 733
    invoke-virtual {p0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v1

    if-ltz v1, :cond_0

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v1

    goto :goto_0

    :cond_0
    move-object v1, p0

    .line 734
    :goto_0
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->isImageUrl(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_1

    const/16 p0, -0x2710

    return p0

    :cond_1
    const-string v2, ".mp4"

    .line 735
    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_b

    const-string v2, ".m4v"

    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_2

    goto/16 :goto_3

    :cond_2
    const-string v2, ".m3u8"

    .line 736
    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_3

    const/16 v1, 0xf0

    goto/16 :goto_4

    :cond_3
    const-string v2, ".webm"

    .line 737
    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_4

    const/16 v1, 0xdc

    goto :goto_4

    :cond_4
    const-string v2, ".mov"

    .line 738
    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_5

    const/16 v1, 0xc8

    goto :goto_4

    :cond_5
    const-string v2, ".mkv"

    .line 739
    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_a

    const-string v2, ".flv"

    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_6

    goto :goto_2

    :cond_6
    const-string v2, ".mp3"

    .line 740
    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_9

    const-string v2, ".m4a"

    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_9

    const-string v2, ".aac"

    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_9

    const-string v2, ".ogg"

    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_9

    const-string v2, ".wav"

    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_9

    const-string v2, ".flac"

    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_7

    goto :goto_1

    :cond_7
    const-string v2, ".ts"

    .line 741
    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_8

    const/16 v1, 0x28

    goto :goto_4

    :cond_8
    move v1, v0

    goto :goto_4

    :cond_9
    :goto_1
    const/16 v1, 0x104

    goto :goto_4

    :cond_a
    :goto_2
    const/16 v1, 0xb4

    goto :goto_4

    :cond_b
    :goto_3
    const/16 v1, 0x12c

    :goto_4
    const-string v2, "video.twimg.com"

    .line 742
    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_c

    add-int/lit8 v1, v1, 0x3c

    :cond_c
    const-string v2, "/amplify_video/"

    .line 743
    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-nez v2, :cond_d

    const-string v2, "/ext_tw_video/"

    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_e

    :cond_d
    add-int/lit8 v1, v1, 0x28

    :cond_e
    const-string v2, "videoplayback"

    .line 744
    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_f

    add-int/lit8 v1, v1, 0x32

    :cond_f
    const-string v2, "(\\d{3,4})[xX](\\d{3,4})"

    .line 745
    invoke-static {v2}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v2

    invoke-virtual {v2, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v2

    .line 746
    invoke-virtual {v2}, Ljava/util/regex/Matcher;->find()Z

    move-result v3

    const/4 v4, 0x1

    if-eqz v3, :cond_10

    .line 747
    invoke-virtual {v2, v4}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v3

    invoke-static {v3}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v3

    const/4 v5, 0x2

    invoke-virtual {v2, v5}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v2

    invoke-static {v2}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v2

    const/16 v5, 0xf00

    .line 748
    invoke-static {v3, v5}, Ljava/lang/Math;->min(II)I

    move-result v3

    div-int/lit8 v3, v3, 0xa

    const/16 v5, 0x870

    invoke-static {v2, v5}, Ljava/lang/Math;->min(II)I

    move-result v2

    div-int/lit8 v2, v2, 0xa

    add-int/2addr v3, v2

    add-int/2addr v1, v3

    :cond_10
    const-string v2, "(\\d{3,4})p"

    .line 750
    invoke-static {v2}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v2

    invoke-virtual {v2, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v2

    .line 751
    invoke-virtual {v2}, Ljava/util/regex/Matcher;->find()Z

    move-result v3

    if-eqz v3, :cond_11

    invoke-virtual {v2, v4}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v2

    invoke-static {v2}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v2

    div-int/lit8 v2, v2, 0xa

    add-int/2addr v1, v2

    :cond_11
    const-string v2, "1080"

    .line 752
    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_12

    add-int/lit8 v1, v1, 0x2d

    goto :goto_5

    :cond_12
    const-string v2, "720"

    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_13

    add-int/lit8 v1, v1, 0x1e

    goto :goto_5

    :cond_13
    const-string v2, "480"

    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_14

    add-int/lit8 v1, v1, 0xa

    :cond_14
    :goto_5
    const-string v2, "low"

    .line 753
    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-nez v2, :cond_15

    const-string v2, "preview"

    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-nez v2, :cond_15

    const-string v2, "thumb"

    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    if-eqz p0, :cond_16

    :cond_15
    add-int/lit8 v1, v1, -0x50

    :cond_16
    return v1

    :catchall_0
    return v0
.end method

.method private static sequenceIv(I)[B
    .locals 3

    const/16 v0, 0x10

    new-array v0, v0, [B

    const/16 v1, 0xf

    :goto_0
    if-ltz v1, :cond_0

    and-int/lit16 v2, p0, 0xff

    int-to-byte v2, v2

    .line 1790
    aput-byte v2, v0, v1

    shr-int/lit8 p0, p0, 0x8

    add-int/lit8 v1, v1, -0x1

    goto :goto_0

    :cond_0
    return-object v0
.end method

.method public static setAttachButtonsEnabled(Landroid/content/Context;Z)V
    .locals 2

    :try_start_0
    const-string v0, "app_prefs"

    const/4 v1, 0x0

    .line 194
    invoke-virtual {p0, v0, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    invoke-interface {p0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    const-string v0, "pref_media_overlay_attach_buttons"

    invoke-interface {p0, v0, p1}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    invoke-interface {p0}, Landroid/content/SharedPreferences$Editor;->apply()V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    .line 195
    :catchall_0
    invoke-static {}, Lsilong/gay/MediaDownloadHelper;->syncOverlayAll()V

    return-void
.end method

.method public static setOverlayEnabled(Landroid/content/Context;Z)V
    .locals 2

    :try_start_0
    const-string v0, "app_prefs"

    const/4 v1, 0x0

    .line 180
    invoke-virtual {p0, v0, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    invoke-interface {p0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    const-string v0, "pref_media_sniff_overlay_v2"

    .line 181
    invoke-interface {p0, v0, p1}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    const-string p1, "pref_media_overlay_default_off_v1"

    const/4 v0, 0x1

    .line 182
    invoke-interface {p0, p1, v0}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    invoke-interface {p0}, Landroid/content/SharedPreferences$Editor;->apply()V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    .line 184
    :catchall_0
    invoke-static {}, Lsilong/gay/MediaDownloadHelper;->reinjectAll()V

    return-void
.end method

.method public static setOverlayMode(Landroid/content/Context;Ljava/lang/String;)V
    .locals 1

    const-string v0, "reader"

    .line 204
    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    xor-int/lit8 p1, p1, 0x1

    invoke-static {p0, p1}, Lsilong/gay/MediaDownloadHelper;->setAttachButtonsEnabled(Landroid/content/Context;Z)V

    return-void
.end method

.method public static setThreadCount(Landroid/content/Context;I)V
    .locals 2

    const/16 v0, 0xc

    .line 1979
    :try_start_0
    invoke-static {v0, p1}, Ljava/lang/Math;->min(II)I

    move-result p1

    const/4 v0, 0x2

    invoke-static {v0, p1}, Ljava/lang/Math;->max(II)I

    move-result p1

    .line 1980
    invoke-virtual {p0}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object p0

    const-string v0, "silong_download_engine"

    const/4 v1, 0x0

    invoke-virtual {p0, v0, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    invoke-interface {p0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    const-string v0, "mt_threads"

    invoke-interface {p0, v0, p1}, Landroid/content/SharedPreferences$Editor;->putInt(Ljava/lang/String;I)Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    invoke-interface {p0}, Landroid/content/SharedPreferences$Editor;->apply()V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    return-void
.end method

.method public static showProtocolDialog(Landroid/app/Activity;Landroid/webkit/WebView;Ljava/lang/String;)V
    .locals 4

    if-eqz p0, :cond_6

    .line 589
    invoke-static {p2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_0

    goto :goto_5

    :cond_0
    sget-object v0, Lsilong/gay/MediaDownloadHelper;->ATTACHED:Ljava/util/WeakHashMap;

    .line 591
    monitor-enter v0

    const/4 v1, 0x0

    if-nez p1, :cond_1

    move-object v2, v1

    goto :goto_0

    :cond_1
    :try_start_0
    invoke-virtual {v0, p1}, Ljava/util/WeakHashMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Lsilong/gay/MediaDownloadHelper$AttachInfo;

    :goto_0
    monitor-exit v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    if-eqz v2, :cond_2

    .line 592
    iget-object v0, v2, Lsilong/gay/MediaDownloadHelper$AttachInfo;->host:Lsilong/gay/MediaDownloadHelper$Host;

    goto :goto_1

    :cond_2
    new-instance v0, Lsilong/gay/MediaDownloadHelper$3;

    invoke-direct {v0, p0}, Lsilong/gay/MediaDownloadHelper$3;-><init>(Landroid/app/Activity;)V

    .line 600
    :goto_1
    new-instance v2, Lsilong/gay/MediaDownloadHelper$MediaItem;

    invoke-direct {v2}, Lsilong/gay/MediaDownloadHelper$MediaItem;-><init>()V

    .line 601
    iput-object p2, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    const-string v3, ""

    invoke-static {p2, v3}, Lsilong/gay/MediaDownloadHelper;->guessTypeFromUrl(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p2

    iput-object p2, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    if-nez p1, :cond_3

    :goto_2
    const-string p2, ""

    goto :goto_3

    :cond_3
    invoke-virtual {p1}, Landroid/webkit/WebView;->getUrl()Ljava/lang/String;

    move-result-object p2

    if-nez p2, :cond_4

    goto :goto_2

    :cond_4
    invoke-virtual {p1}, Landroid/webkit/WebView;->getUrl()Ljava/lang/String;

    move-result-object p2

    :goto_3
    iput-object p2, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    const-string p2, "\u5916\u90e8\u534f\u8bae\u94fe\u63a5"

    .line 602
    iput-object p2, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->source:Ljava/lang/String;

    if-eqz p1, :cond_5

    .line 604
    invoke-static {p0, v0, p1, v2}, Lsilong/gay/MediaDownloadHelper;->dispatchMediaItem(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;)V

    goto :goto_4

    .line 605
    :cond_5
    invoke-static {v1, v2}, Lsilong/gay/MediaDownloadHelper;->resolveItem(Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;)Lsilong/gay/MediaDownloadHelper$MediaItem;

    move-result-object p1

    invoke-static {v2}, Lsilong/gay/MediaDownloadHelper;->resolveFileName(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/lang/String;

    move-result-object p2

    invoke-static {p0, v0, v1, p1, p2}, Lsilong/gay/MediaDownloadHelper;->showSaveDialog(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;)V

    :goto_4
    return-void

    :catchall_0
    move-exception p0

    .line 591
    :try_start_1
    monitor-exit v0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    throw p0

    :cond_6
    :goto_5
    return-void
.end method

.method private static showSaveDialog(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;)V
    .locals 22

    move-object/from16 v8, p0

    move-object/from16 v0, p3

    const-string v1, "  \u00b7  "

    .line 786
    :try_start_0
    iget-object v2, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    const-string v3, ""

    if-nez v2, :cond_0

    move-object v2, v3

    goto :goto_0

    :cond_0
    :try_start_1
    iget-object v2, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    sget-object v4, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v2, v4}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v2

    :goto_0
    const-string v4, "magnet:"

    .line 787
    invoke-virtual {v2, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_2

    iget-object v4, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    if-eqz v4, :cond_1

    iget-object v4, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    const-string v5, "magnet"

    invoke-virtual {v4, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v4

    if-eqz v4, :cond_1

    goto :goto_1

    :cond_1
    const/4 v11, 0x0

    goto :goto_2

    :cond_2
    :goto_1
    const/4 v11, 0x1

    :goto_2
    const-string v4, "ed2k://"

    .line 788
    invoke-virtual {v2, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_4

    const-string v4, "thunder://"

    invoke-virtual {v2, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_4

    const-string v4, "xunlei://"

    invoke-virtual {v2, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_4

    const-string v4, "mms://"

    invoke-virtual {v2, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_4

    const-string v4, "rtsp://"

    invoke-virtual {v2, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_4

    const-string v4, "rtmp://"

    invoke-virtual {v2, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_3

    goto :goto_3

    :cond_3
    const/4 v12, 0x0

    goto :goto_4

    :cond_4
    :goto_3
    const/4 v12, 0x1

    :goto_4
    const-string v4, "ftp://"

    .line 789
    invoke-virtual {v2, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    .line 790
    invoke-static {v2}, Lsilong/gay/MediaDownloadHelper;->isHlsUrl(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_6

    iget-object v5, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    if-eqz v5, :cond_5

    iget-object v5, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    sget-object v6, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v5, v6}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v5

    const-string v6, "mpegurl"

    invoke-virtual {v5, v6}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_5

    goto :goto_5

    :cond_5
    const/4 v5, 0x0

    goto :goto_6

    :cond_6
    :goto_5
    const/4 v5, 0x1

    .line 791
    :goto_6
    iget-object v6, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->dataUrl:Ljava/lang/String;

    invoke-static {v6}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v6

    if-eqz v6, :cond_8

    const-string v6, "data:"

    invoke-virtual {v2, v6}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v6

    if-eqz v6, :cond_7

    goto :goto_7

    :cond_7
    const/4 v6, 0x0

    goto :goto_8

    :cond_8
    :goto_7
    const/4 v6, 0x1

    :goto_8
    const-string v7, ".*\\.torrent(\\?.*)?$"

    .line 792
    invoke-virtual {v2, v7}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    const-string v7, "file"

    .line 793
    iget-object v13, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v7, v13}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v7
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    const-string v13, "video"

    const-string v14, "\u6587\u4ef6"

    if-eqz v7, :cond_9

    goto :goto_9

    :cond_9
    :try_start_2
    const-string v7, "image"

    iget-object v15, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v7, v15}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v7

    if-eqz v7, :cond_a

    const-string v14, "\u56fe\u7247"

    goto :goto_9

    :cond_a
    iget-object v7, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v13, v7}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v7

    if-eqz v7, :cond_b

    const-string v14, "\u89c6\u9891"

    goto :goto_9

    :cond_b
    const-string v7, "audio"

    iget-object v15, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    invoke-virtual {v7, v15}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v7

    if-eqz v7, :cond_c

    const-string v14, "\u97f3\u9891"

    goto :goto_9

    :cond_c
    if-eqz v11, :cond_d

    const-string v14, "\u78c1\u529b\u94fe\u63a5"
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    :cond_d
    :goto_9
    const-string v7, "\u4fdd\u5b58"

    if-eqz v11, :cond_e

    :try_start_3
    const-string v14, "\u591a\u534f\u8bae\u4e0b\u8f7d \u00b7 \u78c1\u529b\u94fe\u63a5"

    goto :goto_a

    :cond_e
    if-eqz v12, :cond_f

    const-string v14, "\u591a\u534f\u8bae\u4e0b\u8f7d \u00b7 \u5916\u90e8\u534f\u8bae"

    goto :goto_a

    .line 794
    :cond_f
    invoke-virtual {v7, v14}, Ljava/lang/String;->concat(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v14

    .line 795
    :goto_a
    invoke-static/range {p3 .. p3}, Lsilong/gay/MediaDownloadHelper;->resolveMime(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/lang/String;

    move-result-object v15

    .line 796
    invoke-static/range {p4 .. p4}, Lsilong/gay/MediaDownloadHelper;->extOf(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v10

    .line 797
    new-instance v9, Ljava/lang/StringBuilder;

    invoke-direct {v9}, Ljava/lang/StringBuilder;-><init>()V

    invoke-static {v10}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v16

    if-eqz v16, :cond_10

    const-string v16, "\u672a\u77e5\u683c\u5f0f"

    move-object/from16 v21, v16

    move-object/from16 v16, v3

    move-object/from16 v3, v21

    goto :goto_b

    :cond_10
    move-object/from16 v16, v3

    sget-object v3, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v10, v3}, Ljava/lang/String;->toUpperCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v3

    :goto_b
    invoke-virtual {v9, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-static {v10}, Lsilong/gay/MediaDownloadHelper;->describeExt(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v9

    invoke-virtual {v3, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    if-eqz v11, :cond_11

    const-string v2, "MAGNET / BitTorrent"

    goto :goto_c

    :cond_11
    if-eqz v4, :cond_12

    const-string v2, "FTP"

    goto :goto_c

    :cond_12
    if-eqz v12, :cond_13

    const-string v2, "ED2K / \u8fc5\u96f7\u534f\u8bae"

    goto :goto_c

    :cond_13
    if-eqz v5, :cond_14

    const-string v2, "M3U8 / HLS"

    goto :goto_c

    :cond_14
    if-eqz v6, :cond_15

    const-string v2, "DATA / \u9875\u9762\u5185\u5d4c"

    goto :goto_c

    :cond_15
    const-string v9, "https://"

    .line 798
    invoke-virtual {v2, v9}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v9

    if-eqz v9, :cond_16

    const-string v2, "HTTPS"

    goto :goto_c

    :cond_16
    const-string v9, "http://"

    invoke-virtual {v2, v9}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_17

    const-string v2, "HTTP"

    goto :goto_c

    :cond_17
    const-string v2, "\u5176\u4ed6\u534f\u8bae"

    .line 799
    :goto_c
    iget-object v9, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    invoke-static {v9}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v9

    if-eqz v9, :cond_18

    iget-object v9, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    goto :goto_d

    :cond_18
    iget-object v9, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    :goto_d
    invoke-static {v9}, Lsilong/gay/MediaDownloadHelper;->hostOf(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v9

    .line 800
    iget-object v10, v0, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {v10}, Lsilong/gay/MediaDownloadHelper;->hostOf(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v10

    .line 801
    invoke-static {v10}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v17

    if-eqz v17, :cond_19

    goto :goto_e

    :cond_19
    move-object v9, v10

    .line 803
    :goto_e
    new-instance v10, Landroid/app/Dialog;

    invoke-direct {v10, v8}, Landroid/app/Dialog;-><init>(Landroid/content/Context;)V

    move-object/from16 v17, v7

    const/4 v7, 0x1

    .line 804
    invoke-virtual {v10, v7}, Landroid/app/Dialog;->requestWindowFeature(I)Z

    .line 805
    new-instance v7, Landroid/widget/LinearLayout;

    invoke-direct {v7, v8}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    move-object/from16 v18, v10

    const/4 v10, 0x1

    .line 806
    invoke-virtual {v7, v10}, Landroid/widget/LinearLayout;->setOrientation(I)V

    .line 807
    new-instance v10, Landroid/graphics/drawable/GradientDrawable;

    invoke-direct {v10}, Landroid/graphics/drawable/GradientDrawable;-><init>()V

    move-object/from16 v19, v15

    const v15, -0xde8ecda

    .line 808
    invoke-virtual {v10, v15}, Landroid/graphics/drawable/GradientDrawable;->setColor(I)V

    const/16 v15, 0x12

    move-object/from16 v20, v13

    .line 809
    invoke-static {v8, v15}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v13

    int-to-float v13, v13

    invoke-virtual {v10, v13}, Landroid/graphics/drawable/GradientDrawable;->setCornerRadius(F)V

    const/4 v13, 0x1

    .line 810
    invoke-static {v8, v13}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v15

    const v13, 0x33ffffff

    invoke-virtual {v10, v15, v13}, Landroid/graphics/drawable/GradientDrawable;->setStroke(II)V

    .line 811
    invoke-virtual {v7, v10}, Landroid/widget/LinearLayout;->setBackground(Landroid/graphics/drawable/Drawable;)V

    const/16 v10, 0x14

    .line 812
    invoke-static {v8, v10}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v13

    const/16 v15, 0x12

    invoke-static {v8, v15}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v15

    invoke-static {v8, v10}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v10

    const/16 v0, 0x10

    invoke-static {v8, v0}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v0

    invoke-virtual {v7, v13, v15, v10, v0}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    .line 814
    new-instance v0, Landroid/widget/TextView;

    invoke-direct {v0, v8}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    .line 815
    invoke-virtual {v0, v14}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    const/4 v10, -0x1

    .line 816
    invoke-virtual {v0, v10}, Landroid/widget/TextView;->setTextColor(I)V

    const/high16 v13, 0x41980000    # 19.0f

    .line 817
    invoke-virtual {v0, v13}, Landroid/widget/TextView;->setTextSize(F)V

    const/4 v13, 0x0

    const/4 v14, 0x1

    .line 818
    invoke-virtual {v0, v13, v14}, Landroid/widget/TextView;->setTypeface(Landroid/graphics/Typeface;I)V

    .line 819
    invoke-virtual {v7, v0}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    .line 821
    new-instance v0, Landroid/widget/TextView;

    invoke-direct {v0, v8}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    .line 822
    new-instance v13, Ljava/lang/StringBuilder;

    invoke-direct {v13}, Ljava/lang/StringBuilder;-><init>()V

    move-object/from16 v14, p4

    invoke-virtual {v13, v14}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v13

    const-string v15, "\n"

    invoke-virtual {v13, v15}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v13

    invoke-virtual {v13, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-static {v9}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_1a

    move-object/from16 v3, v16

    goto :goto_f

    :cond_1a
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    :goto_f
    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    const v1, -0x272f10

    .line 823
    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setTextColor(I)V

    const/high16 v1, 0x41500000    # 13.0f

    .line 824
    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setTextSize(F)V

    const/16 v9, 0x8

    .line 825
    invoke-static {v8, v9}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v1

    invoke-static {v8, v9}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v2

    const/4 v3, 0x0

    invoke-virtual {v0, v3, v1, v3, v2}, Landroid/widget/TextView;->setPadding(IIII)V

    .line 826
    invoke-virtual {v7, v0}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    .line 828
    new-instance v0, Landroid/widget/TextView;

    invoke-direct {v0, v8}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    if-eqz v11, :cond_1b

    const-string v1, "\u652f\u6301\u78c1\u529b / \u79cd\u5b50\u89e3\u6790\uff1a\u53ef\u8c03\u7528\u5185\u7f6e\u78c1\u529b\u89e3\u6790\u63d0\u53d6\u6587\u4ef6\u76f4\u94fe\uff0c\u4e5f\u53ef\u4ea4\u7ed9 Gopeed\u3001\u8fc5\u96f7\u7b49\u5176\u4ed6\u4e0b\u8f7d\u5668\u63a5\u7ba1\u3002"

    :goto_10
    move-object/from16 v13, p3

    goto :goto_12

    :cond_1b
    if-eqz v12, :cond_1c

    const-string v1, "\u5df2\u8bc6\u522b\u8be5\u4e0b\u8f7d\u534f\u8bae\uff0c\u53ef\u4ea4\u7ed9\u652f\u6301\u6b64\u534f\u8bae\u7684\u5916\u90e8\u4e0b\u8f7d\u5668\uff08\u5982 Gopeed\u3001\u8fc5\u96f7\u3001ADM \u7b49\uff09\u7ee7\u7eed\u4e0b\u8f7d\u3002"

    goto :goto_10

    :cond_1c
    if-eqz v4, :cond_1d

    const-string v1, "FTP \u534f\u8bae\u5c06\u4f7f\u7528\u5e94\u7528\u5185\u4e0b\u8f7d\u7ebf\u7a0b\u76f4\u63a5\u4fdd\u5b58\u5230\u672c\u5730\uff0c\u652f\u6301\u65ad\u70b9\u5f0f\u987a\u5e8f\u4e0b\u8f7d\u3002"

    goto :goto_10

    :cond_1d
    if-eqz v5, :cond_1e

    const-string v1, "\u5df2\u8bc6\u522b HLS \u89c6\u9891\u6d41\uff1a\u81ea\u52a8\u9009\u62e9\u6700\u9ad8\u6e05\u6670\u5ea6\uff0c\u4e0b\u8f7d\u5168\u90e8\u89c6\u9891\u5206\u7247\u5e76\u5408\u5e76\u72ec\u7acb\u97f3\u9891\u8f68\uff0c\u5c01\u88c5\u6210\u6807\u51c6 MP4 \u4fdd\u5b58\u3002\n\u63d0\u793a\uff1a\u89c6\u9891\u9700\u5148\u64ad\u653e\u52a0\u8f7d\u51fa\u6e05\u6670\u89c6\u9891\u6d41\uff0c\u5c01\u9762\u56fe\u5206\u8fa8\u7387\u901a\u5e38\u8f83\u4f4e\uff1b\u5efa\u8bae\u5148\u64ad\u653e\u51e0\u79d2\u518d\u4fdd\u5b58\u3002"

    goto :goto_10

    :cond_1e
    if-eqz v6, :cond_1f

    const-string v1, "\u5df2\u4ece\u9875\u9762\u5185\u5d4c\u5185\u5bb9\uff08data:/blob:\uff09\u6355\u83b7\u5230\u5b8c\u6574\u6570\u636e\uff0c\u65e0\u9700\u8054\u7f51\u5373\u53ef\u76f4\u63a5\u4fdd\u5b58\u3002"

    goto :goto_10

    :cond_1f
    move-object/from16 v13, p3

    .line 835
    iget-object v1, v13, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    move-object/from16 v2, v20

    invoke-virtual {v2, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_21

    sget-object v1, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    move-object/from16 v2, v19

    invoke-virtual {v2, v1}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v1

    const-string v2, "video/"

    invoke-virtual {v1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_20

    goto :goto_11

    :cond_20
    const-string v1, "\u5168\u683c\u5f0f\u76f4\u4e0b\uff1a\u56fe\u7247 / GIF / \u89c6\u9891 / MP4 / MP3 / \u97f3\u9891 / \u6587\u6863 / \u538b\u7f29\u5305\u7b49\u5747\u652f\u6301\uff0c\u4e0b\u8f7d\u8bb0\u5f55\u4f1a\u8fdb\u5165\u300c\u4e0b\u8f7d\u7ba1\u7406\u300d\u3002"

    goto :goto_12

    :cond_21
    :goto_11
    const-string v1, "\u89c6\u9891\u9700\u5728\u64ad\u653e\u72b6\u6001\u4e0b\u624d\u80fd\u8bfb\u53d6\u5b8c\u6574\u6e05\u6670\u6d41\uff0c\u5c01\u9762\u56fe\u5206\u8fa8\u7387\u901a\u5e38\u8f83\u4f4e\u3002\n\u5efa\u8bae\u5148\u70b9\u5f00\u89c6\u9891\u64ad\u653e\u51e0\u79d2\uff0c\u518d\u56de\u6765\u4fdd\u5b58\uff0c\u753b\u8d28\u4f1a\u66f4\u6e05\u6670\u3002"

    .line 837
    :goto_12
    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    const v1, -0x555f38

    .line 838
    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setTextColor(I)V

    const/high16 v1, 0x41400000    # 12.0f

    .line 839
    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setTextSize(F)V

    const/4 v1, 0x2

    .line 840
    invoke-static {v8, v1}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v1

    int-to-float v1, v1

    const/high16 v15, 0x3f800000    # 1.0f

    invoke-virtual {v0, v1, v15}, Landroid/widget/TextView;->setLineSpacing(FF)V

    const/16 v1, 0xc

    .line 841
    invoke-static {v8, v1}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v1

    const/4 v2, 0x0

    invoke-virtual {v0, v2, v2, v2, v1}, Landroid/widget/TextView;->setPadding(IIII)V

    .line 842
    invoke-virtual {v7, v0}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    if-eqz v11, :cond_22

    const-string v0, "\u89e3\u6790\u4e0b\u8f7d"

    goto :goto_13

    :cond_22
    if-eqz v12, :cond_23

    const-string v0, "\u7528\u5176\u4ed6\u5e94\u7528\u4e0b\u8f7d"

    goto :goto_13

    :cond_23
    if-eqz v5, :cond_24

    const-string v0, "\u4fdd\u5b58\u89c6\u9891"

    goto :goto_13

    :cond_24
    move-object/from16 v0, v17

    :goto_13
    const v1, -0x83b201

    const/4 v2, 0x1

    .line 845
    invoke-static {v8, v0, v1, v10, v2}, Lsilong/gay/MediaDownloadHelper;->makeBtn(Landroid/content/Context;Ljava/lang/String;IIZ)Landroid/widget/Button;

    move-result-object v0

    .line 846
    new-instance v6, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda7;

    move-object v1, v6

    move-object/from16 v2, v18

    move-object/from16 v3, p0

    move-object/from16 v4, p1

    move-object/from16 v5, p2

    move-object v15, v6

    move-object/from16 v6, p3

    move-object v9, v7

    move-object/from16 v7, p4

    invoke-direct/range {v1 .. v7}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda7;-><init>(Landroid/app/Dialog;Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;)V

    invoke-virtual {v0, v15}, Landroid/widget/Button;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    .line 850
    new-instance v1, Landroid/widget/LinearLayout$LayoutParams;

    const/16 v2, 0x2e

    invoke-static {v8, v2}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v2

    invoke-direct {v1, v10, v2}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    invoke-virtual {v9, v0, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 852
    new-instance v0, Landroid/widget/LinearLayout;

    invoke-direct {v0, v8}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    const/4 v1, 0x0

    .line 853
    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->setOrientation(I)V

    const/16 v2, 0x8

    .line 854
    invoke-static {v8, v2}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v3

    invoke-virtual {v0, v1, v3, v1, v1}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    const-string v2, "\u590d\u5236\u94fe\u63a5"

    const v3, -0xd1301

    const v4, -0xd4dbbc

    .line 855
    invoke-static {v8, v2, v4, v3, v1}, Lsilong/gay/MediaDownloadHelper;->makeBtn(Landroid/content/Context;Ljava/lang/String;IIZ)Landroid/widget/Button;

    move-result-object v7

    .line 856
    new-instance v1, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda8;

    invoke-direct {v1, v13, v8}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda8;-><init>(Lsilong/gay/MediaDownloadHelper$MediaItem;Landroid/app/Activity;)V

    invoke-virtual {v7, v1}, Landroid/widget/Button;->setOnClickListener(Landroid/view/View$OnClickListener;)V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    const-string v14, "\u53d6\u6d88"

    if-nez v11, :cond_26

    if-eqz v12, :cond_25

    goto :goto_14

    :cond_25
    move-object v1, v14

    goto :goto_15

    :cond_26
    :goto_14
    :try_start_4
    const-string v1, "\u5176\u4ed6\u4e0b\u8f7d\u5668"

    :goto_15
    const/4 v2, 0x0

    .line 861
    invoke-static {v8, v1, v4, v3, v2}, Lsilong/gay/MediaDownloadHelper;->makeBtn(Landroid/content/Context;Ljava/lang/String;IIZ)Landroid/widget/Button;

    move-result-object v15

    .line 862
    new-instance v6, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda9;

    move-object v1, v6

    move v2, v11

    move v3, v12

    move-object/from16 v4, v18

    move-object/from16 v5, p1

    move-object v11, v6

    move-object/from16 v6, p3

    invoke-direct/range {v1 .. v6}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda9;-><init>(ZZLandroid/app/Dialog;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;)V

    invoke-virtual {v15, v11}, Landroid/widget/Button;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    .line 866
    new-instance v1, Landroid/widget/LinearLayout$LayoutParams;

    const/16 v2, 0x2a

    invoke-static {v8, v2}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v3

    const/high16 v4, 0x3f800000    # 1.0f

    const/4 v5, 0x0

    invoke-direct {v1, v5, v3, v4}, Landroid/widget/LinearLayout$LayoutParams;-><init>(IIF)V

    invoke-virtual {v0, v7, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 867
    new-instance v1, Landroid/widget/LinearLayout$LayoutParams;

    const/16 v3, 0x8

    invoke-static {v8, v3}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v3

    invoke-static {v8, v2}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v4

    invoke-direct {v1, v3, v4}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    .line 868
    new-instance v3, Landroid/view/View;

    invoke-direct {v3, v8}, Landroid/view/View;-><init>(Landroid/content/Context;)V

    invoke-virtual {v0, v3, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 869
    new-instance v1, Landroid/widget/LinearLayout$LayoutParams;

    invoke-static {v8, v2}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v2

    const/high16 v3, 0x3f800000    # 1.0f

    const/4 v4, 0x0

    invoke-direct {v1, v4, v2, v3}, Landroid/widget/LinearLayout$LayoutParams;-><init>(IIF)V

    invoke-virtual {v0, v15, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 870
    invoke-virtual {v9, v0}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    const v0, -0x414928

    .line 872
    invoke-static {v8, v14, v4, v0, v4}, Lsilong/gay/MediaDownloadHelper;->makeBtn(Landroid/content/Context;Ljava/lang/String;IIZ)Landroid/widget/Button;

    move-result-object v0

    .line 873
    new-instance v1, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda10;

    move-object/from16 v2, v18

    invoke-direct {v1, v2}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda10;-><init>(Landroid/app/Dialog;)V

    invoke-virtual {v0, v1}, Landroid/widget/Button;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    .line 874
    new-instance v1, Landroid/widget/LinearLayout$LayoutParams;

    const/16 v3, 0x26

    invoke-static {v8, v3}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v3

    invoke-direct {v1, v10, v3}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    const/4 v3, 0x4

    .line 875
    invoke-static {v8, v3}, Lsilong/gay/MediaDownloadHelper;->dp(Landroid/content/Context;I)I

    move-result v3

    iput v3, v1, Landroid/widget/LinearLayout$LayoutParams;->topMargin:I

    .line 876
    invoke-virtual {v9, v0, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 878
    new-instance v0, Landroid/widget/ScrollView;

    invoke-direct {v0, v8}, Landroid/widget/ScrollView;-><init>(Landroid/content/Context;)V

    .line 879
    invoke-virtual {v0, v9}, Landroid/widget/ScrollView;->addView(Landroid/view/View;)V

    .line 880
    invoke-virtual {v2, v0}, Landroid/app/Dialog;->setContentView(Landroid/view/View;)V

    .line 881
    invoke-virtual {v2}, Landroid/app/Dialog;->getWindow()Landroid/view/Window;

    move-result-object v0

    if-eqz v0, :cond_27

    .line 883
    new-instance v1, Landroid/graphics/drawable/ColorDrawable;

    const/4 v3, 0x0

    invoke-direct {v1, v3}, Landroid/graphics/drawable/ColorDrawable;-><init>(I)V

    invoke-virtual {v0, v1}, Landroid/view/Window;->setBackgroundDrawable(Landroid/graphics/drawable/Drawable;)V

    .line 884
    invoke-virtual/range {p0 .. p0}, Landroid/app/Activity;->getResources()Landroid/content/res/Resources;

    move-result-object v1

    invoke-virtual {v1}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;

    move-result-object v1

    iget v1, v1, Landroid/util/DisplayMetrics;->widthPixels:I

    int-to-double v3, v1

    const-wide v5, 0x3fec28f5c28f5c29L    # 0.88

    mul-double/2addr v3, v5

    double-to-int v1, v3

    const/4 v3, -0x2

    invoke-virtual {v0, v1, v3}, Landroid/view/Window;->setLayout(II)V

    const/16 v1, 0x11

    .line 885
    invoke-virtual {v0, v1}, Landroid/view/Window;->setGravity(I)V

    :cond_27
    const/4 v0, 0x1

    .line 887
    invoke-virtual {v2, v0}, Landroid/app/Dialog;->setCancelable(Z)V

    .line 888
    invoke-virtual {v2}, Landroid/app/Dialog;->show()V

    invoke-static {v2}, Lsilong/gay/UiV2Helper;->styleVioletDialog(Landroid/app/Dialog;)V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_0

    goto :goto_16

    :catchall_0
    move-exception v0

    const-string v1, "SilongMediaDl"

    const-string v2, "showSaveDialog"

    .line 890
    invoke-static {v1, v2, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 891
    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\u5f39\u7a97\u5931\u8d25\uff1a"

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v8, v0}, Lsilong/gay/MediaDownloadHelper;->toast(Landroid/app/Activity;Ljava/lang/String;)V

    :goto_16
    return-void
.end method

.method public static startCustomDownload(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    .locals 8

    const/4 v7, 0x0

    move-object v0, p0

    move-object v1, p1

    move-object v2, p2

    move-object v3, p3

    move-object v4, p4

    move-object v5, p5

    move-object v6, p6

    .line 2090
    invoke-static/range {v0 .. v7}, Lsilong/gay/MediaDownloadHelper;->startCustomDownload(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)V

    return-void
.end method

.method private static startCustomDownload(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)V
    .locals 12

    .line 2163
    invoke-static {}, Lsilong/gay/MediaDownloadHelper;->defaultUserAgent()Ljava/lang/String;

    move-result-object v4

    .line 2164
    new-instance v10, Ljava/lang/Thread;

    new-instance v11, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda19;

    move-object v0, v11

    move-object v1, p2

    move-object/from16 v2, p5

    move-object/from16 v3, p6

    move-object/from16 v5, p4

    move-object v6, p0

    move-object v7, p3

    move-object v8, p1

    move/from16 v9, p7

    invoke-direct/range {v0 .. v9}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda19;-><init>(Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;Ljava/lang/String;Lsilong/gay/MediaDownloadHelper$Host;I)V

    const-string v0, "silong-fast-download"

    invoke-direct {v10, v11, v0}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    .line 2207
    invoke-virtual {v10}, Ljava/lang/Thread;->start()V

    return-void
.end method

.method private static startHlsDownload(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;)V
    .locals 10

    .line 1007
    invoke-static {}, Lsilong/gay/MediaDownloadHelper;->defaultUserAgent()Ljava/lang/String;

    move-result-object v3

    .line 1008
    iget-object p4, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    invoke-static {p4}, Lsilong/gay/MediaDownloadHelper;->cookieFor(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v7

    .line 1009
    iget-object p4, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    invoke-static {p4}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p4

    if-nez p4, :cond_0

    iget-object p4, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    goto :goto_0

    :cond_0
    iget-object p4, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    :goto_0
    move-object v2, p4

    .line 1010
    invoke-static {p3}, Lsilong/gay/MediaDownloadHelper;->trimExt(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    .line 1011
    new-instance p4, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda24;

    invoke-direct {p4, p1}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda24;-><init>(Lsilong/gay/MediaDownloadHelper$Host;)V

    invoke-virtual {p0, p4}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V

    .line 1012
    new-instance p4, Ljava/lang/Thread;

    new-instance v9, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda25;

    move-object v0, v9

    move-object v1, p2

    move-object v5, p0

    move-object v6, p1

    move-object v8, p3

    invoke-direct/range {v0 .. v8}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda25;-><init>(Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;)V

    const-string p0, "silong-hls-download"

    invoke-direct {p4, v9, p0}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    .line 1200
    invoke-virtual {p4}, Ljava/lang/Thread;->start()V

    return-void
.end method

.method private static startStreamDownload(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    .locals 11

    .line 1927
    new-instance v0, Ljava/lang/Thread;

    new-instance v10, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda20;

    move-object v1, v10

    move-object v2, p2

    move-object/from16 v3, p5

    move-object/from16 v4, p6

    move-object/from16 v5, p7

    move-object v6, p0

    move-object v7, p3

    move-object v8, p4

    move-object v9, p1

    invoke-direct/range {v1 .. v9}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda20;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;Ljava/lang/String;Ljava/lang/String;Lsilong/gay/MediaDownloadHelper$Host;)V

    const-string v1, "silong-stream-download"

    invoke-direct {v0, v10, v1}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    .line 1960
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    return-void
.end method

.method public static startToolDownload(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    .locals 8

    const-string v0, "silong_dl_"

    .line 2099
    :try_start_0
    invoke-static {p2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_9

    const-string v1, "http://"

    invoke-virtual {p2, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_0

    const-string v1, "https://"

    invoke-virtual {p2, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_0

    goto/16 :goto_2

    .line 2103
    :cond_0
    sget-object v1, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p2, v1}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v1

    .line 2104
    invoke-static {p5}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_1

    const-string p5, ""

    .line 2105
    :cond_1
    invoke-static {p5}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_2

    const-string v2, "video.twimg.com"

    invoke-virtual {v1, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_2

    const-string p5, "https://x.com/"

    :cond_2
    move-object v5, p5

    .line 2106
    invoke-static {p3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p5

    if-eqz p5, :cond_3

    new-instance p3, Ljava/lang/StringBuilder;

    invoke-direct {p3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    invoke-virtual {p3, v2, v3}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object p3

    invoke-virtual {p3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p3

    :cond_3
    move-object v3, p3

    .line 2107
    invoke-static {p4}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p3

    if-eqz p3, :cond_4

    invoke-static {p2}, Lsilong/gay/MediaDownloadHelper;->mimeFromUrl(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p3

    invoke-static {v3, p3}, Lsilong/gay/MediaDownloadHelper;->mimeByName(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p4

    :cond_4
    move-object v4, p4

    .line 2108
    invoke-static {p2}, Lsilong/gay/MediaDownloadHelper;->cookieFor(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v6

    .line 2109
    new-instance v2, Lsilong/gay/MediaDownloadHelper$MediaItem;

    invoke-direct {v2}, Lsilong/gay/MediaDownloadHelper$MediaItem;-><init>()V

    .line 2110
    iput-object p2, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    .line 2111
    iput-object v3, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    .line 2112
    iput-object v5, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;

    const-string p3, "audio/"

    .line 2113
    invoke-virtual {v4, p3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p3

    if-eqz p3, :cond_5

    const-string p3, "audio"

    goto :goto_0

    :cond_5
    const-string p3, "video/"

    invoke-virtual {v4, p3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p3

    if-eqz p3, :cond_6

    const-string p3, "video"

    goto :goto_0

    :cond_6
    const-string p3, "file"

    :goto_0
    iput-object p3, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    .line 2114
    iput-object v4, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    .line 2115
    iget-object p3, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->candidates:Ljava/util/List;

    invoke-interface {p3, p2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    const-string p2, ".m3u8"

    .line 2116
    invoke-virtual {v1, p2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p2

    if-nez p2, :cond_8

    const-string p2, "m3u8?"

    invoke-virtual {v1, p2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p2

    if-eqz p2, :cond_7

    goto :goto_1

    .line 2120
    :cond_7
    new-instance p2, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda29;

    invoke-direct {p2, p1, v3}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda29;-><init>(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;)V

    invoke-virtual {p0, p2}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V

    const/4 v7, 0x0

    move-object v0, p0

    move-object v1, p1

    .line 2123
    invoke-static/range {v0 .. v7}, Lsilong/gay/MediaDownloadHelper;->startCustomDownload(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;I)V

    goto :goto_4

    .line 2117
    :cond_8
    :goto_1
    invoke-static {p0, p1, v2, v3, v4}, Lsilong/gay/MediaDownloadHelper;->startHlsDownload(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;)V

    return-void

    .line 2100
    :cond_9
    :goto_2
    new-instance p2, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda28;

    invoke-direct {p2, p1}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda28;-><init>(Lsilong/gay/MediaDownloadHelper$Host;)V

    invoke-virtual {p0, p2}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    return-void

    :catchall_0
    move-exception p2

    .line 2125
    invoke-virtual {p2}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object p3

    if-nez p3, :cond_a

    invoke-virtual {p2}, Ljava/lang/Throwable;->toString()Ljava/lang/String;

    move-result-object p2

    goto :goto_3

    :cond_a
    invoke-virtual {p2}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object p2

    .line 2126
    :goto_3
    :try_start_1
    new-instance p3, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda30;

    invoke-direct {p3, p1, p2}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda30;-><init>(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;)V

    invoke-virtual {p0, p3}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    :catchall_1
    :goto_4
    return-void
.end method

.method private static startTwitterUpgradeSave(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Landroid/webkit/WebView;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    .locals 11

    move-object v3, p3

    const-string v0, "\u6b63\u5728\u89e3\u6790 X \u63a8\u6587\u89c6\u9891\uff08\u652f\u6301\u767b\u5f55\u6001 / \u591a\u8def\u955c\u50cf / \u9875\u9762\u55c5\u63a2\uff09\u2026"

    move-object v1, p0

    .line 1282
    invoke-static {p0, v0}, Lsilong/gay/MediaDownloadHelper;->toast(Landroid/app/Activity;Ljava/lang/String;)V

    .line 1283
    iget-object v0, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    invoke-static {v0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_0

    iget-object v0, v3, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    move-object v7, v0

    goto :goto_0

    :cond_0
    move-object v7, p4

    .line 1284
    :goto_0
    new-instance v9, Ljava/lang/Thread;

    new-instance v10, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda14;

    move-object v0, v10

    move-object v1, p0

    move-object v2, p1

    move-object v3, p3

    move-object/from16 v4, p7

    move-object/from16 v5, p6

    move-object v6, p4

    move-object v8, p2

    invoke-direct/range {v0 .. v8}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda14;-><init>(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Landroid/webkit/WebView;)V

    const-string v0, "silong-x-save"

    invoke-direct {v9, v10, v0}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    .line 1295
    invoke-virtual {v9}, Ljava/lang/Thread;->start()V

    return-void
.end method

.method private static state(Landroid/webkit/WebView;)Lsilong/gay/MediaDownloadHelper$PageState;
    .locals 3

    const/4 v0, 0x0

    if-nez p0, :cond_0

    .line 159
    new-instance p0, Lsilong/gay/MediaDownloadHelper$PageState;

    invoke-direct {p0, v0}, Lsilong/gay/MediaDownloadHelper$PageState;-><init>(Lsilong/gay/MediaDownloadHelper$PageState-IA;)V

    return-object p0

    :cond_0
    sget-object v1, Lsilong/gay/MediaDownloadHelper;->STATES:Ljava/util/WeakHashMap;

    .line 160
    monitor-enter v1

    .line 161
    :try_start_0
    invoke-virtual {v1, p0}, Ljava/util/WeakHashMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Lsilong/gay/MediaDownloadHelper$PageState;

    if-nez v2, :cond_1

    .line 162
    new-instance v2, Lsilong/gay/MediaDownloadHelper$PageState;

    invoke-direct {v2, v0}, Lsilong/gay/MediaDownloadHelper$PageState;-><init>(Lsilong/gay/MediaDownloadHelper$PageState-IA;)V

    invoke-virtual {v1, p0, v2}, Ljava/util/WeakHashMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 163
    :cond_1
    monitor-exit v1

    return-object v2

    :catchall_0
    move-exception p0

    .line 164
    monitor-exit v1
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    throw p0
.end method

.method private static syncOverlay(Landroid/webkit/WebView;)V
    .locals 6

    const-string v0, "window.__slSetMediaOverlay&&window.__slSetMediaOverlay("

    if-nez p0, :cond_0

    return-void

    .line 222
    :cond_0
    :try_start_0
    invoke-virtual {p0}, Landroid/webkit/WebView;->getContext()Landroid/content/Context;

    move-result-object v1

    .line 223
    invoke-static {v1}, Lsilong/gay/MediaDownloadHelper;->isOverlayEnabled(Landroid/content/Context;)Z

    move-result v2

    .line 224
    invoke-static {v1}, Lsilong/gay/MediaDownloadHelper;->isAttachButtonsEnabled(Landroid/content/Context;)Z

    move-result v3

    .line 225
    invoke-static {v1}, Lsilong/gay/MediaDownloadHelper;->getOverlayMode(Landroid/content/Context;)Ljava/lang/String;

    move-result-object v1

    .line 226
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    const-string v0, "true"

    const-string v5, "false"

    if-eqz v2, :cond_1

    move-object v2, v0

    goto :goto_0

    :cond_1
    move-object v2, v5

    :goto_0
    :try_start_1
    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v4, ",\'"

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, "\',"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    if-eqz v3, :cond_2

    goto :goto_1

    :cond_2
    move-object v0, v5

    :goto_1
    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v1, ");"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    const/4 v1, 0x0

    invoke-virtual {p0, v0, v1}, Landroid/webkit/WebView;->evaluateJavascript(Ljava/lang/String;Landroid/webkit/ValueCallback;)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :catchall_0
    return-void
.end method

.method private static syncOverlayAll()V
    .locals 3

    :try_start_0
    sget-object v0, Lsilong/gay/MediaDownloadHelper;->ATTACHED:Ljava/util/WeakHashMap;

    .line 233
    monitor-enter v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    :try_start_1
    new-instance v1, Ljava/util/ArrayList;

    invoke-virtual {v0}, Ljava/util/WeakHashMap;->keySet()Ljava/util/Set;

    move-result-object v2

    invoke-direct {v1, v2}, Ljava/util/ArrayList;-><init>(Ljava/util/Collection;)V

    monitor-exit v0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    .line 234
    :try_start_2
    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :goto_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_0

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/webkit/WebView;

    invoke-static {v1}, Lsilong/gay/MediaDownloadHelper;->syncOverlay(Landroid/webkit/WebView;)V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    goto :goto_0

    :catchall_0
    move-exception v1

    .line 233
    :try_start_3
    monitor-exit v0
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    :try_start_4
    throw v1
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1

    :catchall_1
    :cond_0
    return-void
.end method

.method private static toast(Landroid/app/Activity;Ljava/lang/String;)V
    .locals 1

    const/4 v0, 0x0

    .line 2653
    :try_start_0
    invoke-static {p0, p1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    return-void
.end method

.method private static trimExt(Ljava/lang/String;)Ljava/lang/String;
    .locals 2

    .line 1204
    invoke-static {p0}, Lsilong/gay/SilongDownloadStore;->sanitizeFileName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    .line 1205
    invoke-static {p0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_0

    new-instance p0, Ljava/lang/StringBuilder;

    const-string v0, "silong_video_"

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    invoke-virtual {p0, v0, v1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    :cond_0
    const/16 v0, 0x2e

    .line 1206
    invoke-virtual {p0, v0}, Ljava/lang/String;->lastIndexOf(I)I

    move-result v0

    if-lez v0, :cond_1

    const/4 v1, 0x0

    .line 1207
    invoke-virtual {p0, v1, v0}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    :cond_1
    return-object p0
.end method

.method private static tryEnqueueDirectVideoCandidate(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;)Z
    .locals 10

    const-string v1, "video"

    const/4 v7, 0x0

    .line 1743
    :try_start_0
    invoke-static {}, Lsilong/gay/MediaDownloadHelper;->defaultUserAgent()Ljava/lang/String;

    move-result-object v2

    .line 1744
    new-instance v3, Ljava/util/ArrayList;

    invoke-direct {v3}, Ljava/util/ArrayList;-><init>()V

    .line 1745
    invoke-static {p2}, Lsilong/gay/MediaDownloadHelper;->collectCandidateUrls(Lsilong/gay/MediaDownloadHelper$MediaItem;)Ljava/util/List;

    move-result-object v4

    invoke-interface {v4}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v4

    :cond_0
    :goto_0
    invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z

    move-result v6

    if-eqz v6, :cond_5

    invoke-interface {v4}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v6

    check-cast v6, Ljava/lang/String;

    .line 1746
    sget-object v8, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v6, v8}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v8

    const-string v9, "http://"

    .line 1747
    invoke-virtual {v8, v9}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v9

    if-nez v9, :cond_1

    const-string v9, "https://"

    invoke-virtual {v8, v9}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v9

    if-nez v9, :cond_1

    goto :goto_0

    .line 1748
    :cond_1
    invoke-static {v8}, Lsilong/gay/MediaDownloadHelper;->isImageUrl(Ljava/lang/String;)Z

    move-result v9

    if-nez v9, :cond_0

    invoke-static {v8}, Lsilong/gay/MediaDownloadHelper;->isAudioUrl(Ljava/lang/String;)Z

    move-result v9

    if-nez v9, :cond_0

    invoke-static {v8}, Lsilong/gay/MediaDownloadHelper;->isHlsUrl(Ljava/lang/String;)Z

    move-result v9

    if-eqz v9, :cond_2

    goto :goto_0

    :cond_2
    const-string v9, ".m4s"

    .line 1749
    invoke-virtual {v8, v9}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v9

    if-nez v9, :cond_0

    const-string v9, ".ts"

    invoke-virtual {v8, v9}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v9

    if-eqz v9, :cond_3

    goto :goto_0

    .line 1750
    :cond_3
    invoke-static {v8}, Lsilong/gay/MediaDownloadHelper;->isVideoUrl(Ljava/lang/String;)Z

    move-result v8

    if-nez v8, :cond_4

    goto :goto_0

    .line 1751
    :cond_4
    invoke-interface {v3, v6}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_0

    .line 1753
    :cond_5
    invoke-interface {v3}, Ljava/util/List;->isEmpty()Z

    move-result v4

    if-eqz v4, :cond_6

    return v7

    .line 1754
    :cond_6
    invoke-static {v3, v1}, Lsilong/gay/MediaDownloadHelper;->pickBest(Ljava/lang/Iterable;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    .line 1755
    invoke-static {v3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v4

    if-eqz v4, :cond_7

    return v7

    .line 1756
    :cond_7
    invoke-static {v3}, Lsilong/gay/MediaDownloadHelper;->cookieFor(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v6

    .line 1757
    invoke-static {v3, p4, v6, v2}, Lsilong/gay/MediaDownloadHelper;->validateDirectVideoUrl(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z

    move-result v2
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    if-nez v2, :cond_8

    :try_start_1
    const-string v0, "SilongMediaDl"

    .line 1759
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "direct video candidate rejected by validation: "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-static {v0, v1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :catchall_0
    return v7

    .line 1762
    :cond_8
    :try_start_2
    new-instance v2, Lsilong/gay/MediaDownloadHelper$MediaItem;

    invoke-direct {v2}, Lsilong/gay/MediaDownloadHelper$MediaItem;-><init>()V

    .line 1763
    iput-object v3, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->url:Ljava/lang/String;

    iput-object v1, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->type:Ljava/lang/String;

    iput-object p4, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->referer:Ljava/lang/String;
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    const-string v1, ""

    if-eqz p2, :cond_9

    :try_start_3
    iget-object v4, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    goto :goto_1

    :cond_9
    move-object v4, v1

    :goto_1
    iput-object v4, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->name:Ljava/lang/String;

    if-eqz p2, :cond_a

    iget-object v4, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->pageTitle:Ljava/lang/String;

    goto :goto_2

    :cond_a
    move-object v4, v1

    :goto_2
    iput-object v4, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->pageTitle:Ljava/lang/String;

    if-eqz p2, :cond_b

    iget-object v1, p2, Lsilong/gay/MediaDownloadHelper$MediaItem;->poster:Ljava/lang/String;

    :cond_b
    iput-object v1, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->poster:Ljava/lang/String;

    .line 1764
    invoke-static {v3}, Lsilong/gay/MediaDownloadHelper;->mimeFromUrl(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    iput-object v0, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    .line 1765
    iget-object v0, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    invoke-static {v0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_1

    const-string v1, "video/mp4"

    if-eqz v0, :cond_c

    :try_start_4
    iput-object v1, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    .line 1766
    :cond_c
    iget-object v0, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->candidates:Ljava/util/List;

    invoke-interface {v0, v3}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 1767
    invoke-static {v3}, Lsilong/gay/MediaDownloadHelper;->extForDirectVideo(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    .line 1768
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v3, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    .line 1769
    iget-object v0, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    invoke-static {v0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_d

    move-object v4, v1

    goto :goto_3

    :cond_d
    iget-object v0, v2, Lsilong/gay/MediaDownloadHelper$MediaItem;->mime:Ljava/lang/String;

    move-object v4, v0

    .line 1770
    :goto_3
    new-instance v8, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda17;

    move-object v0, v8

    move-object v1, p1

    move-object v5, p4

    invoke-direct/range {v0 .. v6}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda17;-><init>(Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$MediaItem;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    invoke-virtual {p0, v8}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1

    const/4 v0, 0x1

    return v0

    :catchall_1
    return v7
.end method

.method private static tryResolveTwitterDirectMp4(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    .locals 4

    .line 1218
    :try_start_0
    invoke-static {p0, p1}, Lsilong/gay/TwitterMediaResolver;->resolve(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object p0

    .line 1220
    iget-object p0, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    const/4 v0, 0x0

    :goto_0
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_2

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/lang/String;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    add-int/lit8 v2, v0, 0x1

    const/4 v3, 0x6

    if-lt v0, v3, :cond_0

    goto :goto_1

    .line 1223
    :cond_0
    :try_start_1
    invoke-static {v1}, Lsilong/gay/MediaDownloadHelper;->cookieFor(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-static {v1, p1, v0, p2}, Lsilong/gay/MediaDownloadHelper;->validateDirectVideoUrl(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z

    move-result v0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    if-eqz v0, :cond_1

    return-object v1

    :catchall_0
    :cond_1
    move v0, v2

    goto :goto_0

    :catchall_1
    move-exception p0

    const-string p1, "SilongMediaDl"

    const-string p2, "tryResolveTwitterDirectMp4"

    .line 1226
    invoke-static {p1, p2, p0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    :cond_2
    :goto_1
    const-string p0, ""

    return-object p0
.end method

.method private static trySegmentedDownload(Landroid/app/Activity;Lsilong/gay/MediaDownloadHelper$Host;Lsilong/gay/MediaDownloadHelper$DlProbe;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;IJ)Z
    .locals 37

    move-object/from16 v0, p0

    move-object/from16 v15, p2

    move-object/from16 v14, p3

    move-object/from16 v13, p4

    move/from16 v11, p8

    .line 2214
    new-instance v12, Ljava/io/File;

    invoke-virtual/range {p0 .. p0}, Landroid/app/Activity;->getCacheDir()Ljava/io/File;

    move-result-object v1

    const-string v2, "mtparts"

    invoke-direct {v12, v1, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 2215
    invoke-virtual {v12}, Ljava/io/File;->exists()Z

    move-result v1

    const/4 v10, 0x0

    if-nez v1, :cond_0

    invoke-virtual {v12}, Ljava/io/File;->mkdirs()Z

    move-result v1

    if-nez v1, :cond_0

    return v10

    .line 2216
    :cond_0
    iget-object v1, v15, Lsilong/gay/MediaDownloadHelper$DlProbe;->finalUrl:Ljava/lang/String;

    iget-wide v2, v15, Lsilong/gay/MediaDownloadHelper$DlProbe;->total:J

    invoke-static {v1, v2, v3, v14}, Lsilong/gay/MediaDownloadHelper;->mtKey(Ljava/lang/String;JLjava/lang/String;)Ljava/lang/String;

    move-result-object v9

    .line 2217
    new-array v8, v11, [Ljava/io/File;

    .line 2218
    new-array v7, v11, [J

    .line 2219
    new-array v5, v11, [J

    .line 2220
    new-instance v6, Ljava/util/concurrent/atomic/AtomicLong;

    const-wide/16 v3, 0x0

    invoke-direct {v6, v3, v4}, Ljava/util/concurrent/atomic/AtomicLong;-><init>(J)V

    .line 2221
    new-instance v2, Ljava/util/concurrent/atomic/AtomicBoolean;

    invoke-direct {v2, v10}, Ljava/util/concurrent/atomic/AtomicBoolean;-><init>(Z)V

    .line 2222
    new-instance v18, Ljava/util/concurrent/atomic/AtomicReference;

    invoke-direct/range {v18 .. v18}, Ljava/util/concurrent/atomic/AtomicReference;-><init>()V

    .line 2223
    new-instance v1, Ljava/util/concurrent/CountDownLatch;

    invoke-direct {v1, v11}, Ljava/util/concurrent/CountDownLatch;-><init>(I)V

    .line 2224
    invoke-static/range {p8 .. p8}, Ljava/util/concurrent/Executors;->newFixedThreadPool(I)Ljava/util/concurrent/ExecutorService;

    move-result-object v3

    move-object/from16 v19, v5

    .line 2225
    iget-wide v4, v15, Lsilong/gay/MediaDownloadHelper$DlProbe;->total:J

    const-wide/16 v20, 0x0

    :goto_0
    const-string v15, "SilongMediaDl"

    move-object/from16 v23, v15

    if-ge v10, v11, :cond_4

    int-to-long v14, v10

    mul-long/2addr v14, v4

    move-object/from16 v27, v1

    move-object/from16 v26, v2

    int-to-long v1, v11

    .line 2229
    :try_start_0
    div-long/2addr v14, v1
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    move-object/from16 v28, v3

    add-int/lit8 v3, v11, -0x1

    if-ne v10, v3, :cond_1

    const-wide/16 v24, 0x1

    sub-long v1, v4, v24

    move-object/from16 v29, v12

    goto :goto_1

    :cond_1
    const-wide/16 v24, 0x1

    add-int/lit8 v3, v10, 0x1

    move-object/from16 v29, v12

    int-to-long v11, v3

    mul-long/2addr v11, v4

    .line 2230
    :try_start_1
    div-long/2addr v11, v1

    sub-long v1, v11, v24

    .line 2231
    :goto_1
    aput-wide v14, v7, v10

    aput-wide v1, v19, v10

    .line 2232
    new-instance v3, Ljava/io/File;

    new-instance v11, Ljava/lang/StringBuilder;

    invoke-direct {v11}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v11, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v11

    const-string v12, "_"

    invoke-virtual {v11, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v11

    invoke-virtual {v11, v10}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v11

    const-string v12, ".part"

    invoke-virtual {v11, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v11

    invoke-virtual {v11}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v11

    move-object/from16 v12, v29

    invoke-direct {v3, v12, v11}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    aput-object v3, v8, v10

    .line 2233
    invoke-virtual {v3}, Ljava/io/File;->isFile()Z

    move-result v3

    if-eqz v3, :cond_2

    aget-object v3, v8, v10

    invoke-virtual {v3}, Ljava/io/File;->length()J

    move-result-wide v29
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1f

    goto :goto_2

    :cond_2
    const-wide/16 v29, 0x0

    :goto_2
    sub-long/2addr v1, v14

    const-wide/16 v14, 0x1

    add-long/2addr v1, v14

    cmp-long v1, v29, v1

    if-lez v1, :cond_3

    .line 2235
    :try_start_2
    aget-object v1, v8, v10

    invoke-virtual {v1}, Ljava/io/File;->delete()Z
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    :catchall_0
    move-wide/from16 v2, v20

    const-wide/16 v29, 0x0

    goto :goto_3

    :cond_3
    move-wide/from16 v2, v20

    :goto_3
    add-long v20, v2, v29

    add-int/lit8 v10, v10, 0x1

    move-object/from16 v14, p3

    move/from16 v11, p8

    move-object/from16 v2, v26

    move-object/from16 v1, v27

    move-object/from16 v3, v28

    goto/16 :goto_0

    :catchall_1
    move-exception v0

    move-object/from16 v28, v3

    goto/16 :goto_16

    :cond_4
    move-object/from16 v27, v1

    move-object/from16 v26, v2

    move-object/from16 v28, v3

    move-wide/from16 v2, v20

    const-wide/16 v14, 0x1

    .line 2239
    :try_start_3
    invoke-virtual {v6, v2, v3}, Ljava/util/concurrent/atomic/AtomicLong;->set(J)V

    const-wide/16 v10, 0x0

    cmp-long v20, v4, v10

    if-lez v20, :cond_5

    const-wide/16 v10, 0x64

    mul-long v24, v2, v10

    .line 2240
    div-long v14, v24, v4

    invoke-static {v10, v11, v14, v15}, Ljava/lang/Math;->min(JJ)J

    move-result-wide v10
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_1f

    long-to-int v1, v10

    move v10, v1

    goto :goto_4

    :cond_5
    const/4 v10, 0x0

    :goto_4
    const/16 v11, 0x64

    const/4 v14, 0x0

    move-object/from16 v21, v27

    move-object/from16 v1, p0

    move-object/from16 v24, v26

    move-wide/from16 v25, v2

    move-object/from16 v2, p3

    move-object/from16 v15, v28

    const-wide/16 v27, 0x0

    move v3, v10

    move-wide/from16 v31, v4

    move v4, v11

    move-object/from16 v33, v6

    move-wide/from16 v5, v25

    move-object/from16 v25, v7

    move v7, v14

    :try_start_4
    invoke-static/range {v1 .. v7}, Lsilong/gay/MediaDownloadHelper;->updateHlsNotification(Landroid/content/Context;Ljava/lang/String;IIJZ)V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1e

    move/from16 v11, p8

    const/4 v14, 0x0

    :goto_5
    if-ge v14, v11, :cond_6

    .line 2243
    :try_start_5
    new-instance v10, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda4;
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_3

    move-object v1, v10

    move-object/from16 v2, v25

    move v3, v14

    move-object/from16 v4, v19

    move-object v5, v8

    move-object/from16 v6, p2

    move-object/from16 v7, p7

    move-object/from16 v26, v8

    move-object/from16 v8, p5

    move-object v0, v9

    move-object/from16 v9, p6

    move-object/from16 v22, v0

    move-object v0, v10

    move-object/from16 v10, v33

    move-object/from16 v34, v12

    move-wide/from16 v11, v31

    move-object/from16 v13, p0

    move/from16 v29, v14

    move-object/from16 v14, p3

    move-object/from16 v35, v15

    move-object/from16 v36, v23

    move-object/from16 v15, v24

    move-object/from16 v16, v18

    move-object/from16 v17, v21

    :try_start_6
    invoke-direct/range {v1 .. v17}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda4;-><init>([JI[J[Ljava/io/File;Lsilong/gay/MediaDownloadHelper$DlProbe;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/util/concurrent/atomic/AtomicLong;JLandroid/app/Activity;Ljava/lang/String;Ljava/util/concurrent/atomic/AtomicBoolean;Ljava/util/concurrent/atomic/AtomicReference;Ljava/util/concurrent/CountDownLatch;)V
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_2

    move-object/from16 v11, v35

    :try_start_7
    invoke-interface {v11, v0}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_1b

    add-int/lit8 v14, v29, 0x1

    move-object/from16 v0, p0

    move-object/from16 v13, p4

    move-object v15, v11

    move-object/from16 v9, v22

    move-object/from16 v8, v26

    move-object/from16 v12, v34

    move-object/from16 v23, v36

    move/from16 v11, p8

    goto :goto_5

    :catchall_2
    move-exception v0

    move-object/from16 v11, v35

    goto/16 :goto_14

    :catchall_3
    move-exception v0

    move-object/from16 v26, v8

    move-object v11, v15

    move-object/from16 v36, v23

    goto/16 :goto_14

    :cond_6
    move-object/from16 v26, v8

    move-object/from16 v22, v9

    move-object/from16 v34, v12

    move-object v11, v15

    move-object/from16 v36, v23

    .line 2314
    :try_start_8
    invoke-virtual/range {v21 .. v21}, Ljava/util/concurrent/CountDownLatch;->await()V
    :try_end_8
    .catch Ljava/lang/InterruptedException; {:try_start_8 .. :try_end_8} :catch_0
    .catchall {:try_start_8 .. :try_end_8} :catchall_1b

    .line 2315
    :try_start_9
    invoke-virtual/range {v24 .. v24}, Ljava/util/concurrent/atomic/AtomicBoolean;->get()Z

    move-result v0
    :try_end_9
    .catchall {:try_start_9 .. :try_end_9} :catchall_1b

    if-eqz v0, :cond_9

    move/from16 v12, p8

    const/4 v10, 0x0

    :goto_6
    if-ge v10, v12, :cond_8

    .line 2316
    :try_start_a
    aget-object v0, v26, v10
    :try_end_a
    .catchall {:try_start_a .. :try_end_a} :catchall_8

    if-eqz v0, :cond_7

    :try_start_b
    invoke-virtual {v0}, Ljava/io/File;->delete()Z
    :try_end_b
    .catchall {:try_start_b .. :try_end_b} :catchall_4

    :catchall_4
    :cond_7
    add-int/lit8 v10, v10, 0x1

    goto :goto_6

    .line 2391
    :cond_8
    :try_start_c
    invoke-interface {v11}, Ljava/util/concurrent/ExecutorService;->shutdownNow()Ljava/util/List;
    :try_end_c
    .catchall {:try_start_c .. :try_end_c} :catchall_5

    :catchall_5
    const/4 v13, 0x0

    return v13

    :cond_9
    move/from16 v12, p8

    const/4 v13, 0x0

    move v10, v13

    :goto_7
    if-ge v10, v12, :cond_f

    .line 2321
    :try_start_d
    aget-object v0, v26, v10

    invoke-virtual {v0}, Ljava/io/File;->isFile()Z

    move-result v0

    if-eqz v0, :cond_b

    aget-object v0, v26, v10

    invoke-virtual {v0}, Ljava/io/File;->length()J

    move-result-wide v0

    aget-wide v2, v19, v10

    aget-wide v4, v25, v10

    sub-long/2addr v2, v4

    const-wide/16 v4, 0x1

    add-long/2addr v2, v4

    cmp-long v0, v0, v2

    if-gez v0, :cond_a

    goto :goto_8

    :cond_a
    add-int/lit8 v10, v10, 0x1

    goto :goto_7

    :cond_b
    :goto_8
    move v10, v13

    :goto_9
    if-ge v10, v12, :cond_d

    .line 2325
    aget-object v0, v26, v10
    :try_end_d
    .catchall {:try_start_d .. :try_end_d} :catchall_8

    if-eqz v0, :cond_c

    :try_start_e
    invoke-virtual {v0}, Ljava/io/File;->delete()Z
    :try_end_e
    .catchall {:try_start_e .. :try_end_e} :catchall_6

    :catchall_6
    :cond_c
    add-int/lit8 v10, v10, 0x1

    goto :goto_9

    .line 2326
    :cond_d
    :try_start_f
    invoke-virtual/range {v18 .. v18}, Ljava/util/concurrent/atomic/AtomicReference;->get()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/lang/Throwable;

    .line 2327
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "segmented download failed: "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    if-nez v0, :cond_e

    const-string v0, "unknown"

    goto :goto_a

    :cond_e
    invoke-virtual {v0}, Ljava/lang/Throwable;->toString()Ljava/lang/String;

    move-result-object v0

    :goto_a
    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0
    :try_end_f
    .catchall {:try_start_f .. :try_end_f} :catchall_8

    move-object/from16 v14, v36

    :try_start_10
    invoke-static {v14, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_10
    .catchall {:try_start_10 .. :try_end_10} :catchall_1d

    .line 2391
    :try_start_11
    invoke-interface {v11}, Ljava/util/concurrent/ExecutorService;->shutdownNow()Ljava/util/List;
    :try_end_11
    .catchall {:try_start_11 .. :try_end_11} :catchall_7

    :catchall_7
    return v13

    :catchall_8
    move-exception v0

    goto/16 :goto_15

    :cond_f
    move-object/from16 v14, v36

    const-wide/16 v4, 0x1

    const-string v0, "audio/"

    const-string v1, "video/"

    move-object/from16 v2, p4

    if-eqz v2, :cond_13

    .line 2330
    :try_start_12
    invoke-virtual {v2, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_10

    invoke-virtual {v2, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_13

    :cond_10
    aget-object v3, v26, v13

    invoke-static {v3}, Lsilong/gay/MediaDownloadHelper;->looksLikeMediaFile(Ljava/io/File;)Z

    move-result v3

    if-nez v3, :cond_13

    const-string v0, "segmented download rejected: invalid media header"

    .line 2331
    invoke-static {v14, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;)I

    move v10, v13

    :goto_b
    if-ge v10, v12, :cond_12

    .line 2332
    aget-object v0, v26, v10
    :try_end_12
    .catchall {:try_start_12 .. :try_end_12} :catchall_1d

    if-eqz v0, :cond_11

    :try_start_13
    invoke-virtual {v0}, Ljava/io/File;->delete()Z
    :try_end_13
    .catchall {:try_start_13 .. :try_end_13} :catchall_9

    :catchall_9
    :cond_11
    add-int/lit8 v10, v10, 0x1

    goto :goto_b

    .line 2391
    :cond_12
    :try_start_14
    invoke-interface {v11}, Ljava/util/concurrent/ExecutorService;->shutdownNow()Ljava/util/List;
    :try_end_14
    .catchall {:try_start_14 .. :try_end_14} :catchall_a

    :catchall_a
    return v13

    .line 2337
    :cond_13
    :try_start_15
    new-instance v3, Ljava/io/File;

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6}, Ljava/lang/StringBuilder;-><init>()V

    move-object/from16 v7, v22

    invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v6

    const-string v7, "_merged.tmp"

    invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v6

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v6

    move-object/from16 v7, v34

    invoke-direct {v3, v7, v6}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V
    :try_end_15
    .catchall {:try_start_15 .. :try_end_15} :catchall_1d

    .line 2339
    :try_start_16
    new-instance v6, Ljava/io/FileOutputStream;

    invoke-direct {v6, v3}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V
    :try_end_16
    .catchall {:try_start_16 .. :try_end_16} :catchall_18

    move v10, v13

    :goto_c
    const/high16 v7, 0x10000

    if-ge v10, v12, :cond_15

    .line 2342
    :try_start_17
    new-instance v8, Ljava/io/FileInputStream;

    aget-object v9, v26, v10

    invoke-direct {v8, v9}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V
    :try_end_17
    .catchall {:try_start_17 .. :try_end_17} :catchall_16

    :try_start_18
    new-array v7, v7, [B

    .line 2345
    :goto_d
    invoke-virtual {v8, v7}, Ljava/io/FileInputStream;->read([B)I

    move-result v9

    if-lez v9, :cond_14

    invoke-virtual {v6, v7, v13, v9}, Ljava/io/FileOutputStream;->write([BII)V
    :try_end_18
    .catchall {:try_start_18 .. :try_end_18} :catchall_c

    goto :goto_d

    .line 2346
    :cond_14
    :try_start_19
    invoke-virtual {v8}, Ljava/io/FileInputStream;->close()V
    :try_end_19
    .catchall {:try_start_19 .. :try_end_19} :catchall_b

    :catchall_b
    add-int/lit8 v10, v10, 0x1

    goto :goto_c

    :catchall_c
    move-exception v0

    :try_start_1a
    invoke-virtual {v8}, Ljava/io/FileInputStream;->close()V
    :try_end_1a
    .catchall {:try_start_1a .. :try_end_1a} :catchall_d

    :catchall_d
    :try_start_1b
    throw v0

    .line 2348
    :cond_15
    invoke-virtual {v6}, Ljava/io/FileOutputStream;->flush()V
    :try_end_1b
    .catchall {:try_start_1b .. :try_end_1b} :catchall_16

    .line 2349
    :try_start_1c
    invoke-virtual {v6}, Ljava/io/FileOutputStream;->close()V
    :try_end_1c
    .catchall {:try_start_1c .. :try_end_1c} :catchall_e

    .line 2350
    :catchall_e
    :try_start_1d
    invoke-virtual {v3}, Ljava/io/File;->length()J

    move-result-wide v8

    cmp-long v6, v8, v27

    if-lez v6, :cond_21

    move-wide/from16 v4, v31

    if-lez v20, :cond_17

    cmp-long v6, v8, v4

    if-ltz v6, :cond_16

    goto :goto_e

    .line 2352
    :cond_16
    new-instance v0, Ljava/lang/Exception;

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "\u5408\u5e76\u7ed3\u679c\u4e0d\u5b8c\u6574\uff08"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v8, v9}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, "/"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v4, v5}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, "\uff09"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-direct {v0, v1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0

    :cond_17
    :goto_e
    if-eqz v2, :cond_1a

    .line 2353
    invoke-virtual {v2, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v6

    if-nez v6, :cond_18

    invoke-virtual {v2, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_1a

    :cond_18
    invoke-static {v3}, Lsilong/gay/MediaDownloadHelper;->looksLikeMediaFile(Ljava/io/File;)Z

    move-result v0

    if-eqz v0, :cond_19

    goto :goto_f

    .line 2354
    :cond_19
    new-instance v0, Ljava/lang/Exception;

    const-string v1, "\u6587\u4ef6\u5185\u5bb9\u65e0\u6548\uff08\u4e0d\u662f\u53ef\u64ad\u653e\u5a92\u4f53\uff09"

    invoke-direct {v0, v1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0

    :cond_1a
    :goto_f
    if-eqz v2, :cond_1c

    .line 2356
    invoke-virtual {v2, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_1c

    invoke-static {v3}, Lsilong/gay/MediaDownloadHelper;->isAudioOnlyMediaFile(Ljava/io/File;)Z

    move-result v0

    if-nez v0, :cond_1b

    goto :goto_10

    .line 2357
    :cond_1b
    new-instance v0, Ljava/lang/Exception;

    const-string v1, "\u5408\u5e76\u7ed3\u679c\u53ea\u6709\u97f3\u9891\u8f68\u3001\u6ca1\u6709\u753b\u9762"

    invoke-direct {v0, v1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_1d
    .catchall {:try_start_1d .. :try_end_1d} :catchall_18

    :cond_1c
    :goto_10
    move-object/from16 v0, p0

    move-object/from16 v1, p3

    .line 2364
    :try_start_1e
    invoke-static {v0, v1, v2}, Lsilong/gay/MediaDownloadHelper;->openPublicOut(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/SilongDownloadStore$SaveOut;

    move-result-object v1
    :try_end_1e
    .catchall {:try_start_1e .. :try_end_1e} :catchall_1d

    .line 2366
    :try_start_1f
    new-instance v6, Ljava/io/FileInputStream;

    invoke-direct {v6, v3}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V
    :try_end_1f
    .catchall {:try_start_1f .. :try_end_1f} :catchall_15

    :try_start_20
    new-array v7, v7, [B

    .line 2369
    :goto_11
    invoke-virtual {v6, v7}, Ljava/io/FileInputStream;->read([B)I

    move-result v8

    if-lez v8, :cond_1d

    iget-object v9, v1, Lsilong/gay/SilongDownloadStore$SaveOut;->stream:Ljava/io/OutputStream;

    invoke-virtual {v9, v7, v13, v8}, Ljava/io/OutputStream;->write([BII)V
    :try_end_20
    .catchall {:try_start_20 .. :try_end_20} :catchall_13

    goto :goto_11

    .line 2370
    :cond_1d
    :try_start_21
    invoke-virtual {v6}, Ljava/io/FileInputStream;->close()V
    :try_end_21
    .catchall {:try_start_21 .. :try_end_21} :catchall_f

    .line 2371
    :catchall_f
    :try_start_22
    invoke-virtual {v1}, Lsilong/gay/SilongDownloadStore$SaveOut;->commit()V
    :try_end_22
    .catchall {:try_start_22 .. :try_end_22} :catchall_15

    move v10, v13

    :goto_12
    if-ge v10, v12, :cond_1f

    .line 2373
    :try_start_23
    aget-object v6, v26, v10
    :try_end_23
    .catchall {:try_start_23 .. :try_end_23} :catchall_1d

    if-eqz v6, :cond_1e

    :try_start_24
    invoke-virtual {v6}, Ljava/io/File;->delete()Z
    :try_end_24
    .catchall {:try_start_24 .. :try_end_24} :catchall_10

    :catchall_10
    :cond_1e
    add-int/lit8 v10, v10, 0x1

    goto :goto_12

    .line 2374
    :cond_1f
    :try_start_25
    invoke-virtual {v3}, Ljava/io/File;->exists()Z

    move-result v6

    if-eqz v6, :cond_20

    invoke-virtual {v3}, Ljava/io/File;->delete()Z
    :try_end_25
    .catchall {:try_start_25 .. :try_end_25} :catchall_11

    .line 2375
    :catchall_11
    :cond_20
    :try_start_26
    iget-object v8, v1, Lsilong/gay/SilongDownloadStore$SaveOut;->path:Ljava/lang/String;

    iget-object v9, v1, Lsilong/gay/SilongDownloadStore$SaveOut;->name:Ljava/lang/String;

    .line 2376
    invoke-static {v9, v2}, Lsilong/gay/MediaDownloadHelper;->mimeByName(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v10

    .line 2377
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v1

    sub-long v1, v1, p9

    const-wide/16 v6, 0x1

    invoke-static {v6, v7, v1, v2}, Ljava/lang/Math;->max(JJ)J

    move-result-wide v1

    .line 2378
    invoke-static {v4, v5, v1, v2}, Lsilong/gay/MediaDownloadHelper;->humanSpeed(JJ)Ljava/lang/String;

    move-result-object v15

    const/16 v3, 0x64

    const/16 v6, 0x64

    const/4 v7, 0x1

    move-object/from16 v1, p0

    move-object v2, v9

    move-wide/from16 v16, v4

    move v4, v6

    move-wide/from16 v5, v16

    .line 2379
    invoke-static/range {v1 .. v7}, Lsilong/gay/MediaDownloadHelper;->updateHlsNotification(Landroid/content/Context;Ljava/lang/String;IIJZ)V

    .line 2380
    invoke-static/range {p0 .. p0}, Lsilong/gay/SilongDownloadStore;->getSaveFolderLabel(Landroid/content/Context;)Ljava/lang/String;

    move-result-object v6

    .line 2381
    new-instance v7, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda5;

    move-object v1, v7

    move-object/from16 v2, p1

    move-object v3, v8

    move-object v4, v9

    move-object v5, v10

    move-object v10, v7

    move-wide/from16 v7, v16

    move/from16 v9, p8

    move-object v13, v10

    move-object v10, v15

    invoke-direct/range {v1 .. v10}, Lsilong/gay/MediaDownloadHelper$$ExternalSyntheticLambda5;-><init>(Lsilong/gay/MediaDownloadHelper$Host;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;JILjava/lang/String;)V

    invoke-virtual {v0, v13}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V
    :try_end_26
    .catchall {:try_start_26 .. :try_end_26} :catchall_1d

    .line 2391
    :try_start_27
    invoke-interface {v11}, Ljava/util/concurrent/ExecutorService;->shutdownNow()Ljava/util/List;
    :try_end_27
    .catchall {:try_start_27 .. :try_end_27} :catchall_12

    :catchall_12
    const/4 v0, 0x1

    return v0

    :catchall_13
    move-exception v0

    .line 2370
    :try_start_28
    invoke-virtual {v6}, Ljava/io/FileInputStream;->close()V
    :try_end_28
    .catchall {:try_start_28 .. :try_end_28} :catchall_14

    :catchall_14
    :try_start_29
    throw v0
    :try_end_29
    .catchall {:try_start_29 .. :try_end_29} :catchall_15

    :catchall_15
    move-exception v0

    .line 2372
    :try_start_2a
    invoke-virtual {v1}, Lsilong/gay/SilongDownloadStore$SaveOut;->abort()V

    throw v0
    :try_end_2a
    .catchall {:try_start_2a .. :try_end_2a} :catchall_1d

    .line 2351
    :cond_21
    :try_start_2b
    new-instance v0, Ljava/lang/Exception;

    const-string v1, "\u5408\u5e76\u7ed3\u679c\u4e3a\u7a7a"

    invoke-direct {v0, v1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_2b
    .catchall {:try_start_2b .. :try_end_2b} :catchall_18

    :catchall_16
    move-exception v0

    .line 2349
    :try_start_2c
    invoke-virtual {v6}, Ljava/io/FileOutputStream;->close()V
    :try_end_2c
    .catchall {:try_start_2c .. :try_end_2c} :catchall_17

    :catchall_17
    :try_start_2d
    throw v0
    :try_end_2d
    .catchall {:try_start_2d .. :try_end_2d} :catchall_18

    :catchall_18
    move-exception v0

    .line 2360
    :try_start_2e
    invoke-virtual {v3}, Ljava/io/File;->exists()Z

    move-result v1

    if-eqz v1, :cond_22

    invoke-virtual {v3}, Ljava/io/File;->delete()Z
    :try_end_2e
    .catchall {:try_start_2e .. :try_end_2e} :catchall_19

    :catchall_19
    :cond_22
    const/4 v10, 0x0

    :goto_13
    if-ge v10, v12, :cond_24

    .line 2361
    :try_start_2f
    aget-object v1, v26, v10
    :try_end_2f
    .catchall {:try_start_2f .. :try_end_2f} :catchall_1d

    if-eqz v1, :cond_23

    :try_start_30
    invoke-virtual {v1}, Ljava/io/File;->delete()Z
    :try_end_30
    .catchall {:try_start_30 .. :try_end_30} :catchall_1a

    :catchall_1a
    :cond_23
    add-int/lit8 v10, v10, 0x1

    goto :goto_13

    .line 2362
    :cond_24
    :try_start_31
    throw v0

    :catchall_1b
    move-exception v0

    :goto_14
    move/from16 v12, p8

    :goto_15
    move-object/from16 v14, v36

    goto :goto_17

    :catch_0
    move/from16 v12, p8

    move-object/from16 v14, v36

    .line 2314
    invoke-static {}, Ljava/lang/Thread;->currentThread()Ljava/lang/Thread;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/Thread;->interrupt()V
    :try_end_31
    .catchall {:try_start_31 .. :try_end_31} :catchall_1d

    .line 2391
    :try_start_32
    invoke-interface {v11}, Ljava/util/concurrent/ExecutorService;->shutdownNow()Ljava/util/List;
    :try_end_32
    .catchall {:try_start_32 .. :try_end_32} :catchall_1c

    :catchall_1c
    const/4 v1, 0x0

    return v1

    :catchall_1d
    move-exception v0

    goto :goto_17

    :catchall_1e
    move-exception v0

    move/from16 v12, p8

    move-object/from16 v26, v8

    move-object v11, v15

    move-object/from16 v14, v23

    goto :goto_17

    :catchall_1f
    move-exception v0

    :goto_16
    move/from16 v12, p8

    move-object/from16 v26, v8

    move-object/from16 v14, v23

    move-object/from16 v11, v28

    :goto_17
    :try_start_33
    const-string v1, "trySegmentedDownload"

    .line 2387
    invoke-static {v14, v1, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    const/4 v10, 0x0

    :goto_18
    if-ge v10, v12, :cond_26

    .line 2388
    aget-object v0, v26, v10
    :try_end_33
    .catchall {:try_start_33 .. :try_end_33} :catchall_22

    if-eqz v0, :cond_25

    :try_start_34
    invoke-virtual {v0}, Ljava/io/File;->delete()Z
    :try_end_34
    .catchall {:try_start_34 .. :try_end_34} :catchall_20

    :catchall_20
    :cond_25
    add-int/lit8 v10, v10, 0x1

    goto :goto_18

    .line 2391
    :cond_26
    :try_start_35
    invoke-interface {v11}, Ljava/util/concurrent/ExecutorService;->shutdownNow()Ljava/util/List;
    :try_end_35
    .catchall {:try_start_35 .. :try_end_35} :catchall_21

    :catchall_21
    const/4 v1, 0x0

    return v1

    :catchall_22
    move-exception v0

    :try_start_36
    invoke-interface {v11}, Ljava/util/concurrent/ExecutorService;->shutdownNow()Ljava/util/List;
    :try_end_36
    .catchall {:try_start_36 .. :try_end_36} :catchall_23

    .line 2392
    :catchall_23
    throw v0
.end method

.method private static uniqueName(Ljava/io/File;Ljava/lang/String;)Ljava/lang/String;
    .locals 5

    .line 2680
    invoke-static {p1}, Lsilong/gay/MediaDownloadHelper;->sanitizeFileName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    .line 2681
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_0

    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "silong_dl_"

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    invoke-virtual {p1, v0, v1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 2682
    :cond_0
    new-instance v0, Ljava/io/File;

    invoke-direct {v0, p0, p1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 2683
    invoke-virtual {v0}, Ljava/io/File;->exists()Z

    move-result v0

    if-nez v0, :cond_1

    return-object p1

    :cond_1
    const/16 v0, 0x2e

    .line 2684
    invoke-virtual {p1, v0}, Ljava/lang/String;->lastIndexOf(I)I

    move-result v0

    if-lez v0, :cond_2

    const/4 v1, 0x0

    .line 2685
    invoke-virtual {p1, v1, v0}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v1

    goto :goto_0

    :cond_2
    move-object v1, p1

    :goto_0
    if-lez v0, :cond_3

    .line 2686
    invoke-virtual {p1, v0}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    goto :goto_1

    :cond_3
    const-string v0, ""

    :goto_1
    const/4 v2, 0x1

    :goto_2
    const/16 v3, 0x2710

    if-ge v2, v3, :cond_5

    .line 2688
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    const-string v4, " ("

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v3

    const-string v4, ")"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    .line 2689
    new-instance v4, Ljava/io/File;

    invoke-direct {v4, p0, v3}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-virtual {v4}, Ljava/io/File;->exists()Z

    move-result v4

    if-nez v4, :cond_4

    return-object v3

    :cond_4
    add-int/lit8 v2, v2, 0x1

    goto :goto_2

    .line 2691
    :cond_5
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    invoke-virtual {p0, v0, v1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v0, "_"

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static uniquePublicDownloadName(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;
    .locals 5

    .line 1877
    invoke-static {p1}, Lsilong/gay/SilongDownloadStore;->sanitizeFileName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    .line 1878
    invoke-static {p0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result p1

    if-eqz p1, :cond_0

    new-instance p0, Ljava/lang/StringBuilder;

    const-string p1, "silong_dl_"

    invoke-direct {p0, p1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    invoke-virtual {p0, v0, v1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 1880
    :cond_0
    :try_start_0
    sget-object p1, Landroid/os/Environment;->DIRECTORY_DOWNLOADS:Ljava/lang/String;

    invoke-static {p1}, Landroid/os/Environment;->getExternalStoragePublicDirectory(Ljava/lang/String;)Ljava/io/File;

    move-result-object p1

    .line 1881
    new-instance v0, Ljava/io/File;

    invoke-direct {v0, p1, p0}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 1882
    invoke-virtual {v0}, Ljava/io/File;->exists()Z

    move-result v0

    if-nez v0, :cond_1

    return-object p0

    :cond_1
    const-string v0, ""

    const/16 v1, 0x2e

    .line 1884
    invoke-virtual {p0, v1}, Ljava/lang/String;->lastIndexOf(I)I

    move-result v1

    if-lez v1, :cond_2

    const/4 v0, 0x0

    .line 1885
    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p0, v1}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v1

    goto :goto_0

    :cond_2
    move-object v1, v0

    move-object v0, p0

    :goto_0
    const/4 v2, 0x1

    :goto_1
    const/16 v3, 0x3e8

    if-ge v2, v3, :cond_4

    .line 1887
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    const-string v4, " ("

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v3

    const-string v4, ")"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    .line 1888
    new-instance v4, Ljava/io/File;

    invoke-direct {v4, p1, v3}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-virtual {v4}, Ljava/io/File;->exists()Z

    move-result v4
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    if-nez v4, :cond_3

    return-object v3

    :cond_3
    add-int/lit8 v2, v2, 0x1

    goto :goto_1

    :catchall_0
    :cond_4
    return-object p0
.end method

.method private static updateHlsNotification(Landroid/content/Context;Ljava/lang/String;IIJZ)V
    .locals 9

    const-string v0, "\u4fdd\u5b58\u5b8c\u6210\uff1a"

    :try_start_0
    const-string v1, "notification"

    .line 1902
    invoke-virtual {p0, v1}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/app/NotificationManager;

    if-nez v1, :cond_0

    return-void

    :cond_0
    sget v2, Landroid/os/Build$VERSION;->SDK_INT:I
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    const/16 v3, 0x1a

    const-string v4, "silong_media_download"

    if-lt v2, v3, :cond_1

    .line 1905
    :try_start_1
    invoke-virtual {v1, v4}, Landroid/app/NotificationManager;->getNotificationChannel(Ljava/lang/String;)Landroid/app/NotificationChannel;

    move-result-object v2

    if-nez v2, :cond_1

    .line 1906
    new-instance v2, Landroid/app/NotificationChannel;

    const-string v3, "\u5a92\u4f53\u4e0b\u8f7d"

    const/4 v5, 0x2

    invoke-direct {v2, v4, v3, v5}, Landroid/app/NotificationChannel;-><init>(Ljava/lang/String;Ljava/lang/CharSequence;I)V

    const-string v3, "\u5a92\u4f53\u4fdd\u5b58 / HLS \u89c6\u9891\u5408\u5e76\u8fdb\u5ea6"

    .line 1907
    invoke-virtual {v2, v3}, Landroid/app/NotificationChannel;->setDescription(Ljava/lang/String;)V

    .line 1908
    invoke-virtual {v1, v2}, Landroid/app/NotificationManager;->createNotificationChannel(Landroid/app/NotificationChannel;)V

    :cond_1
    const/4 v2, 0x0

    if-gtz p3, :cond_2

    move v3, v2

    goto :goto_0

    :cond_2
    int-to-long v5, p2

    const-wide/16 v7, 0x64

    mul-long/2addr v5, v7

    int-to-long v7, p3

    .line 1911
    div-long/2addr v5, v7

    long-to-int v3, v5

    .line 1912
    :goto_0
    new-instance v5, Landroidx/core/app/NotificationCompat$BigTextStyle;

    invoke-direct {v5}, Landroidx/core/app/NotificationCompat$BigTextStyle;-><init>()V

    const/16 v5, 0x64

    if-eqz p6, :cond_3

    .line 1913
    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    :goto_1
    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    goto :goto_3

    :cond_3
    const-string p1, "\u6b63\u5728\u4fdd\u5b58 "

    if-ne p3, v5, :cond_4

    :try_start_2
    new-instance p3, Ljava/lang/StringBuilder;

    invoke-direct {p3, p1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {v5, p2}, Ljava/lang/Math;->min(II)I

    move-result p1

    invoke-static {v2, p1}, Ljava/lang/Math;->max(II)I

    move-result p1

    invoke-virtual {p3, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p2, "% \u00b7 "

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-static {p4, p5}, Lsilong/gay/MediaDownloadHelper;->humanSize(J)Ljava/lang/String;

    move-result-object p2

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    goto :goto_1

    :cond_4
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0, p1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    if-lez p3, :cond_5

    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p2, "/"

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p2, " \u4e2a\u5206\u7247 \u00b7 "

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p2, "%"

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    goto :goto_2

    :cond_5
    invoke-static {p4, p5}, Lsilong/gay/MediaDownloadHelper;->humanSize(J)Ljava/lang/String;

    move-result-object p1

    :goto_2
    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    goto :goto_1

    .line 1914
    :goto_3
    new-instance p2, Landroidx/core/app/NotificationCompat$Builder;

    invoke-direct {p2, p0, v4}, Landroidx/core/app/NotificationCompat$Builder;-><init>(Landroid/content/Context;Ljava/lang/String;)V

    if-eqz p6, :cond_6

    const p0, 0x1080082

    goto :goto_4

    :cond_6
    const p0, 0x1080081

    .line 1915
    :goto_4
    invoke-virtual {p2, p0}, Landroidx/core/app/NotificationCompat$Builder;->setSmallIcon(I)Landroidx/core/app/NotificationCompat$Builder;

    move-result-object p0

    if-eqz p6, :cond_7

    const-string p2, "\u4fdd\u5b58\u5b8c\u6210"

    goto :goto_5

    :cond_7
    const-string p2, "\u6b63\u5728\u4fdd\u5b58"

    .line 1916
    :goto_5
    invoke-virtual {p0, p2}, Landroidx/core/app/NotificationCompat$Builder;->setContentTitle(Ljava/lang/CharSequence;)Landroidx/core/app/NotificationCompat$Builder;

    move-result-object p0

    .line 1917
    invoke-virtual {p0, p1}, Landroidx/core/app/NotificationCompat$Builder;->setContentText(Ljava/lang/CharSequence;)Landroidx/core/app/NotificationCompat$Builder;

    move-result-object p0

    const/4 p1, 0x1

    .line 1918
    invoke-virtual {p0, p1}, Landroidx/core/app/NotificationCompat$Builder;->setOnlyAlertOnce(Z)Landroidx/core/app/NotificationCompat$Builder;

    move-result-object p0

    .line 1919
    invoke-virtual {p0, p6}, Landroidx/core/app/NotificationCompat$Builder;->setAutoCancel(Z)Landroidx/core/app/NotificationCompat$Builder;

    move-result-object p0

    if-nez p6, :cond_8

    .line 1920
    invoke-virtual {p0, v5, v3, v2}, Landroidx/core/app/NotificationCompat$Builder;->setProgress(IIZ)Landroidx/core/app/NotificationCompat$Builder;

    move-result-object p2

    invoke-virtual {p2, p1}, Landroidx/core/app/NotificationCompat$Builder;->setOngoing(Z)Landroidx/core/app/NotificationCompat$Builder;

    .line 1921
    :cond_8
    invoke-virtual {p0}, Landroidx/core/app/NotificationCompat$Builder;->build()Landroid/app/Notification;

    move-result-object p0

    const/16 p1, 0x2455

    invoke-virtual {v1, p1, p0}, Landroid/app/NotificationManager;->notify(ILandroid/app/Notification;)V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    :catchall_0
    return-void
.end method

.method private static validateDirectVideoUrl(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z
    .locals 16

    .line 1310
    invoke-static/range {p0 .. p0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    const/4 v1, 0x0

    if-eqz v0, :cond_0

    return v1

    .line 1311
    :cond_0
    sget-object v0, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    move-object/from16 v2, p0

    invoke-virtual {v2, v0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v0

    const-string v3, "http://"

    .line 1312
    invoke-virtual {v0, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_1

    const-string v3, "https://"

    invoke-virtual {v0, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_1

    return v1

    .line 1313
    :cond_1
    invoke-static {v0}, Lsilong/gay/MediaDownloadHelper;->isHlsUrl(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_29

    const-string v3, ".m3u8"

    invoke-virtual {v0, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_29

    const-string v3, ".mpd"

    invoke-virtual {v0, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_29

    const-string v3, ".m4s"

    invoke-virtual {v0, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_2

    goto/16 :goto_d

    :cond_2
    const/4 v0, 0x0

    .line 1317
    :try_start_0
    invoke-static/range {p0 .. p0}, Lsilong/gay/MediaDownloadHelper;->openConn(Ljava/lang/String;)Ljava/net/URLConnection;

    move-result-object v2

    .line 1318
    instance-of v3, v2, Ljava/net/HttpURLConnection;

    if-nez v3, :cond_3

    return v1

    .line 1319
    :cond_3
    check-cast v2, Ljava/net/HttpURLConnection;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_8

    const/4 v3, 0x1

    .line 1320
    :try_start_1
    invoke-virtual {v2, v3}, Ljava/net/HttpURLConnection;->setInstanceFollowRedirects(Z)V

    const/16 v4, 0x1b58

    .line 1321
    invoke-virtual {v2, v4}, Ljava/net/HttpURLConnection;->setConnectTimeout(I)V

    const/16 v4, 0x2328

    .line 1322
    invoke-virtual {v2, v4}, Ljava/net/HttpURLConnection;->setReadTimeout(I)V

    const-string v4, "User-Agent"

    .line 1323
    invoke-static/range {p3 .. p3}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_4

    invoke-static {}, Lsilong/gay/MediaDownloadHelper;->defaultUserAgent()Ljava/lang/String;

    move-result-object v5

    goto :goto_0

    :cond_4
    move-object/from16 v5, p3

    :goto_0
    invoke-virtual {v2, v4, v5}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    const-string v4, "Accept"

    const-string v5, "video/*,*/*;q=0.8"

    .line 1324
    invoke-virtual {v2, v4, v5}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    const-string v4, "Accept-Encoding"

    const-string v5, "identity"

    .line 1325
    invoke-virtual {v2, v4, v5}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    const-string v4, "Range"

    const-string v5, "bytes=0-2047"

    .line 1326
    invoke-virtual {v2, v4, v5}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 1327
    invoke-static/range {p1 .. p1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_5

    const-string v4, "Referer"

    move-object/from16 v5, p1

    invoke-virtual {v2, v4, v5}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 1328
    :cond_5
    invoke-static/range {p2 .. p2}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_6

    const-string v4, "Cookie"

    move-object/from16 v5, p2

    invoke-virtual {v2, v4, v5}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 1329
    :cond_6
    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->getResponseCode()I

    move-result v4
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_9

    const/16 v5, 0xc8

    if-eq v4, v5, :cond_8

    const/16 v5, 0xce

    if-eq v4, v5, :cond_8

    if-eqz v2, :cond_7

    .line 1357
    :try_start_2
    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    :catchall_0
    :cond_7
    return v1

    .line 1331
    :cond_8
    :try_start_3
    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->getContentType()Ljava/lang/String;

    move-result-object v4

    if-nez v4, :cond_9

    const-string v4, ""

    goto :goto_1

    :cond_9
    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->getContentType()Ljava/lang/String;

    move-result-object v4

    sget-object v5, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v4, v5}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v4

    :goto_1
    const-string v5, "text/html"

    .line 1332
    invoke-virtual {v4, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_25

    const-string v5, "application/json"

    invoke-virtual {v4, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_25

    const-string v5, "text/plain"

    invoke-virtual {v4, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_25

    const-string v5, "mpegurl"

    .line 1333
    invoke-virtual {v4, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_25

    const-string v5, "dash+xml"

    invoke-virtual {v4, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_25

    const-string v5, "xml"

    invoke-virtual {v4, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_a

    goto/16 :goto_c

    .line 1334
    :cond_a
    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->getInputStream()Ljava/io/InputStream;

    move-result-object v0

    const/16 v5, 0x800

    new-array v6, v5, [B

    move v7, v1

    :goto_2
    if-ge v7, v5, :cond_b

    rsub-int v8, v7, 0x800

    .line 1337
    invoke-virtual {v0, v6, v7, v8}, Ljava/io/InputStream;->read([BII)I

    move-result v8
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_9

    if-lez v8, :cond_b

    add-int/2addr v7, v8

    goto :goto_2

    :cond_b
    const/16 v5, 0x8

    if-ge v7, v5, :cond_e

    if-eqz v0, :cond_c

    .line 1356
    :try_start_4
    invoke-virtual {v0}, Ljava/io/InputStream;->close()V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1

    :catchall_1
    :cond_c
    if-eqz v2, :cond_d

    .line 1357
    :try_start_5
    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_2

    :catchall_2
    :cond_d
    return v1

    :cond_e
    const/16 v8, 0x70

    const/16 v9, 0x74

    const/16 v10, 0x66

    const/4 v11, 0x4

    const/4 v12, 0x7

    const/4 v13, 0x6

    const/4 v14, 0x5

    if-lt v7, v5, :cond_f

    :try_start_6
    aget-byte v15, v6, v11

    if-ne v15, v10, :cond_f

    aget-byte v15, v6, v14

    if-ne v15, v9, :cond_f

    aget-byte v15, v6, v13

    const/16 v3, 0x79

    if-ne v15, v3, :cond_f

    aget-byte v3, v6, v12

    if-eq v3, v8, :cond_14

    :cond_f
    if-lt v7, v5, :cond_15

    aget-byte v3, v6, v11

    const/16 v11, 0x6d

    if-ne v3, v11, :cond_10

    aget-byte v15, v6, v14

    const/16 v5, 0x6f

    if-ne v15, v5, :cond_10

    aget-byte v15, v6, v13

    if-ne v15, v5, :cond_10

    aget-byte v5, v6, v12

    const/16 v15, 0x76

    if-eq v5, v15, :cond_14

    :cond_10
    const/16 v5, 0x65

    if-ne v3, v10, :cond_11

    aget-byte v10, v6, v14

    const/16 v15, 0x72

    if-ne v10, v15, :cond_11

    aget-byte v10, v6, v13

    if-ne v10, v5, :cond_11

    aget-byte v10, v6, v12

    if-eq v10, v5, :cond_14

    :cond_11
    const/16 v10, 0x77

    const/16 v15, 0x64

    const/16 v1, 0x69

    if-ne v3, v10, :cond_12

    aget-byte v10, v6, v14

    if-ne v10, v1, :cond_12

    aget-byte v10, v6, v13

    if-ne v10, v15, :cond_12

    aget-byte v10, v6, v12

    if-eq v10, v5, :cond_14

    :cond_12
    const/16 v5, 0x73

    if-ne v3, v5, :cond_13

    aget-byte v5, v6, v14

    const/16 v10, 0x6b

    if-ne v5, v10, :cond_13

    aget-byte v5, v6, v13

    if-ne v5, v1, :cond_13

    aget-byte v1, v6, v12

    if-eq v1, v8, :cond_14

    :cond_13
    if-ne v3, v11, :cond_15

    aget-byte v1, v6, v14

    if-ne v1, v15, :cond_15

    aget-byte v1, v6, v13

    const/16 v3, 0x61

    if-ne v1, v3, :cond_15

    aget-byte v1, v6, v12

    if-ne v1, v9, :cond_15

    :cond_14
    const/4 v1, 0x1

    goto :goto_3

    :cond_15
    const/4 v1, 0x0

    :goto_3
    const/4 v3, 0x0

    aget-byte v5, v6, v3

    and-int/lit16 v3, v5, 0xff

    const/16 v8, 0x1a

    const/4 v9, 0x3

    const/16 v10, 0x45

    const/4 v11, 0x2

    if-ne v3, v8, :cond_16

    const/4 v3, 0x1

    aget-byte v8, v6, v3

    and-int/lit16 v3, v8, 0xff

    if-ne v3, v10, :cond_16

    aget-byte v3, v6, v11

    and-int/lit16 v3, v3, 0xff

    const/16 v8, 0xdf

    if-ne v3, v8, :cond_16

    aget-byte v3, v6, v9

    and-int/lit16 v3, v3, 0xff

    const/16 v8, 0xa3

    if-ne v3, v8, :cond_16

    const/4 v3, 0x1

    goto :goto_4

    :cond_16
    const/4 v3, 0x0

    :goto_4
    and-int/lit16 v8, v5, 0xff

    const/16 v12, 0x47

    if-ne v8, v12, :cond_18

    const/16 v8, 0xbd

    if-lt v7, v8, :cond_17

    const/16 v8, 0xbc

    aget-byte v8, v6, v8

    and-int/lit16 v8, v8, 0xff

    if-ne v8, v12, :cond_18

    :cond_17
    const/4 v8, 0x1

    goto :goto_5

    :cond_18
    const/4 v8, 0x0

    :goto_5
    const/16 v12, 0x46

    if-ne v5, v12, :cond_19

    const/4 v13, 0x1

    aget-byte v14, v6, v13

    const/16 v13, 0x4c

    if-ne v14, v13, :cond_19

    aget-byte v13, v6, v11

    const/16 v14, 0x56

    if-ne v13, v14, :cond_19

    const/4 v13, 0x1

    goto :goto_6

    :cond_19
    const/4 v13, 0x0

    :goto_6
    const/16 v14, 0xc

    if-lt v7, v14, :cond_1a

    const/16 v14, 0x52

    if-ne v5, v14, :cond_1a

    const/4 v14, 0x1

    aget-byte v15, v6, v14

    const/16 v14, 0x49

    if-ne v15, v14, :cond_1a

    aget-byte v11, v6, v11

    if-ne v11, v12, :cond_1a

    aget-byte v9, v6, v9

    if-ne v9, v12, :cond_1a

    const/16 v9, 0x8

    aget-byte v9, v6, v9

    const/16 v11, 0x41

    if-ne v9, v11, :cond_1a

    const/16 v9, 0x9

    aget-byte v9, v6, v9

    const/16 v11, 0x56

    if-ne v9, v11, :cond_1a

    const/16 v9, 0xa

    aget-byte v9, v6, v9

    const/16 v11, 0x49

    if-ne v9, v11, :cond_1a

    const/4 v9, 0x1

    goto :goto_7

    :cond_1a
    const/4 v9, 0x0

    :goto_7
    const/16 v11, 0x3c

    if-eq v5, v11, :cond_1c

    const/16 v11, 0x7b

    if-eq v5, v11, :cond_1c

    const/16 v11, 0x5b

    if-eq v5, v11, :cond_1c

    const/16 v11, 0x23

    if-ne v5, v11, :cond_1b

    const/4 v5, 0x1

    if-le v7, v5, :cond_1b

    aget-byte v6, v6, v5

    if-ne v6, v10, :cond_1b

    goto :goto_8

    :cond_1b
    const/4 v5, 0x0

    goto :goto_9

    :cond_1c
    :goto_8
    const/4 v5, 0x1

    :goto_9
    if-nez v1, :cond_22

    if-nez v3, :cond_22

    if-nez v8, :cond_22

    if-nez v13, :cond_22

    if-eqz v9, :cond_1d

    goto :goto_b

    :cond_1d
    const-string v1, "video/"

    .line 1352
    invoke-virtual {v4, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_1e

    const-string v1, "octet-stream"

    invoke-virtual {v4, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_9

    if-eqz v1, :cond_1f

    :cond_1e
    if-nez v5, :cond_1f

    const/4 v1, 0x1

    goto :goto_a

    :cond_1f
    const/4 v1, 0x0

    :goto_a
    if-eqz v0, :cond_20

    .line 1356
    :try_start_7
    invoke-virtual {v0}, Ljava/io/InputStream;->close()V
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_3

    :catchall_3
    :cond_20
    if-eqz v2, :cond_21

    .line 1357
    :try_start_8
    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_8
    .catchall {:try_start_8 .. :try_end_8} :catchall_4

    :catchall_4
    :cond_21
    return v1

    :cond_22
    :goto_b
    if-eqz v0, :cond_23

    .line 1356
    :try_start_9
    invoke-virtual {v0}, Ljava/io/InputStream;->close()V
    :try_end_9
    .catchall {:try_start_9 .. :try_end_9} :catchall_5

    :catchall_5
    :cond_23
    if-eqz v2, :cond_24

    .line 1357
    :try_start_a
    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_a
    .catchall {:try_start_a .. :try_end_a} :catchall_6

    :catchall_6
    :cond_24
    const/4 v0, 0x1

    return v0

    :cond_25
    :goto_c
    if-eqz v2, :cond_26

    :try_start_b
    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_b
    .catchall {:try_start_b .. :try_end_b} :catchall_7

    :catchall_7
    :cond_26
    const/4 v0, 0x0

    return v0

    :catchall_8
    move-object v2, v0

    :catchall_9
    if-eqz v0, :cond_27

    .line 1356
    :try_start_c
    invoke-virtual {v0}, Ljava/io/InputStream;->close()V
    :try_end_c
    .catchall {:try_start_c .. :try_end_c} :catchall_a

    :catchall_a
    :cond_27
    if-eqz v2, :cond_28

    .line 1357
    :try_start_d
    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_d
    .catchall {:try_start_d .. :try_end_d} :catchall_b

    :catchall_b
    :cond_28
    const/4 v0, 0x0

    return v0

    :cond_29
    :goto_d
    move v0, v1

    return v0
.end method

.method private static validateVideoFile(Ljava/lang/String;)Z
    .locals 6

    .line 1658
    invoke-static {p0}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v0

    const/4 v1, 0x0

    if-eqz v0, :cond_0

    return v1

    :cond_0
    const/4 v0, 0x0

    .line 1661
    :try_start_0
    new-instance v2, Ljava/io/File;

    invoke-direct {v2, p0}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    .line 1662
    invoke-virtual {v2}, Ljava/io/File;->exists()Z

    move-result v3

    if-eqz v3, :cond_8

    invoke-virtual {v2}, Ljava/io/File;->length()J

    move-result-wide v2

    const-wide/16 v4, 0x80

    cmp-long v2, v2, v4

    if-gez v2, :cond_1

    goto :goto_4

    .line 1663
    :cond_1
    new-instance v2, Landroid/media/MediaExtractor;

    invoke-direct {v2}, Landroid/media/MediaExtractor;-><init>()V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_4

    .line 1664
    :try_start_1
    invoke-virtual {v2, p0}, Landroid/media/MediaExtractor;->setDataSource(Ljava/lang/String;)V

    move p0, v1

    .line 1666
    :goto_0
    invoke-virtual {v2}, Landroid/media/MediaExtractor;->getTrackCount()I

    move-result v0

    if-ge p0, v0, :cond_3

    .line 1667
    invoke-virtual {v2, p0}, Landroid/media/MediaExtractor;->getTrackFormat(I)Landroid/media/MediaFormat;

    move-result-object v0

    const-string v3, "mime"

    .line 1668
    invoke-virtual {v0, v3}, Landroid/media/MediaFormat;->getString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    if-eqz v0, :cond_2

    const-string v3, "video/"

    .line 1669
    invoke-virtual {v0, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_3

    if-eqz v0, :cond_2

    goto :goto_1

    :cond_2
    add-int/lit8 p0, p0, 0x1

    goto :goto_0

    :cond_3
    const/4 p0, -0x1

    :goto_1
    if-gez p0, :cond_4

    .line 1684
    :try_start_2
    invoke-virtual {v2}, Landroid/media/MediaExtractor;->release()V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    :catchall_0
    return v1

    .line 1672
    :cond_4
    :try_start_3
    invoke-virtual {v2, p0}, Landroid/media/MediaExtractor;->selectTrack(I)V

    const/high16 p0, 0x200000

    .line 1673
    invoke-static {p0}, Ljava/nio/ByteBuffer;->allocateDirect(I)Ljava/nio/ByteBuffer;

    move-result-object p0

    move v0, v1

    :goto_2
    const/4 v3, 0x4

    if-ge v0, v3, :cond_7

    .line 1675
    invoke-virtual {v2, p0, v1}, Landroid/media/MediaExtractor;->readSampleData(Ljava/nio/ByteBuffer;I)I

    move-result v3
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_3

    if-lez v3, :cond_5

    .line 1684
    :try_start_4
    invoke-virtual {v2}, Landroid/media/MediaExtractor;->release()V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1

    :catchall_1
    const/4 p0, 0x1

    return p0

    .line 1677
    :cond_5
    :try_start_5
    invoke-virtual {v2}, Landroid/media/MediaExtractor;->advance()Z

    move-result v3
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_3

    if-nez v3, :cond_6

    goto :goto_3

    :cond_6
    add-int/lit8 v0, v0, 0x1

    goto :goto_2

    .line 1684
    :cond_7
    :goto_3
    :try_start_6
    invoke-virtual {v2}, Landroid/media/MediaExtractor;->release()V
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_2

    :catchall_2
    return v1

    :catchall_3
    move-exception p0

    move-object v0, v2

    goto :goto_5

    :cond_8
    :goto_4
    return v1

    :catchall_4
    move-exception p0

    :goto_5
    :try_start_7
    const-string v2, "SilongMediaDl"

    const-string v3, "validateVideoFile failed"

    .line 1681
    invoke-static {v2, v3, p0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_6

    if-eqz v0, :cond_9

    .line 1684
    :try_start_8
    invoke-virtual {v0}, Landroid/media/MediaExtractor;->release()V
    :try_end_8
    .catchall {:try_start_8 .. :try_end_8} :catchall_5

    :catchall_5
    :cond_9
    return v1

    :catchall_6
    move-exception p0

    if-eqz v0, :cond_a

    :try_start_9
    invoke-virtual {v0}, Landroid/media/MediaExtractor;->release()V
    :try_end_9
    .catchall {:try_start_9 .. :try_end_9} :catchall_7

    .line 1685
    :catchall_7
    :cond_a
    throw p0
.end method
