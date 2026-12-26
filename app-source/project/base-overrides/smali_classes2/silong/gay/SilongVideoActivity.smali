.class public Lsilong/gay/SilongVideoActivity;
.super Landroid/app/Activity;
.source "SilongVideoActivity.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lsilong/gay/SilongVideoActivity$Bridge;
    }
.end annotation


# instance fields
.field customCb:Landroid/webkit/WebChromeClient$CustomViewCallback;

.field private customFull:Z

.field customView:Landroid/view/View;

.field private sniffBestPending:Ljava/lang/Runnable;

.field private sniffCb:Ljava/lang/String;

.field private sniffDone:Z

.field private final sniffFound:Ljava/util/LinkedHashSet;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/LinkedHashSet<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private sniffPageLoaded:Z

.field private sniffWeb:Landroid/webkit/WebView;

.field vWeb:Landroid/webkit/WebView;

.field videoRoot:Landroid/widget/FrameLayout;


# direct methods
.method static bridge synthetic -$$Nest$fputcustomFull(Lsilong/gay/SilongVideoActivity;Z)V
    .locals 0

    iput-boolean p1, p0, Lsilong/gay/SilongVideoActivity;->customFull:Z

    return-void
.end method

.method static bridge synthetic -$$Nest$fputsniffPageLoaded(Lsilong/gay/SilongVideoActivity;Z)V
    .locals 0

    iput-boolean p1, p0, Lsilong/gay/SilongVideoActivity;->sniffPageLoaded:Z

    return-void
.end method

.method static bridge synthetic -$$Nest$maddSniffCandidate(Lsilong/gay/SilongVideoActivity;Ljava/lang/String;)V
    .locals 0

    invoke-direct {p0, p1}, Lsilong/gay/SilongVideoActivity;->addSniffCandidate(Ljava/lang/String;)V

    return-void
.end method

.method static bridge synthetic -$$Nest$mscheduleSniff(Lsilong/gay/SilongVideoActivity;I)V
    .locals 0

    invoke-direct {p0, p1}, Lsilong/gay/SilongVideoActivity;->scheduleSniff(I)V

    return-void
.end method

.method static bridge synthetic -$$Nest$msetFullscreenUi(Lsilong/gay/SilongVideoActivity;Z)V
    .locals 0

    invoke-direct {p0, p1}, Lsilong/gay/SilongVideoActivity;->setFullscreenUi(Z)V

    return-void
.end method

.method static bridge synthetic -$$Nest$mstartSniff(Lsilong/gay/SilongVideoActivity;Ljava/lang/String;Ljava/lang/String;)V
    .locals 0

    invoke-direct {p0, p1, p2}, Lsilong/gay/SilongVideoActivity;->startSniff(Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

.method public constructor <init>()V
    .locals 3

    .line 54
    invoke-direct {p0}, Landroid/app/Activity;-><init>()V

    const/4 v0, 0x0

    iput-boolean v0, p0, Lsilong/gay/SilongVideoActivity;->customFull:Z

    const/4 v1, 0x0

    iput-object v1, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    const-string v2, ""

    iput-object v2, p0, Lsilong/gay/SilongVideoActivity;->sniffCb:Ljava/lang/String;

    iput-boolean v0, p0, Lsilong/gay/SilongVideoActivity;->sniffDone:Z

    .line 64
    new-instance v2, Ljava/util/LinkedHashSet;

    invoke-direct {v2}, Ljava/util/LinkedHashSet;-><init>()V

    iput-object v2, p0, Lsilong/gay/SilongVideoActivity;->sniffFound:Ljava/util/LinkedHashSet;

    iput-object v1, p0, Lsilong/gay/SilongVideoActivity;->sniffBestPending:Ljava/lang/Runnable;

    iput-boolean v0, p0, Lsilong/gay/SilongVideoActivity;->sniffPageLoaded:Z

    return-void
.end method

.method private static JSON_QUOTE(Ljava/lang/String;)Ljava/lang/String;
    .locals 3

    const-string v0, "\""

    .line 353
    :try_start_0
    invoke-static {p0}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    const-string v1, "\\"

    const-string v2, "\\\\"

    invoke-virtual {p0, v1, v2}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    const-string v1, "\\\""

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    const-string v1, "\n"

    const-string v2, "\\n"

    .line 354
    invoke-virtual {p0, v1, v2}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    const-string v1, "\r"

    const-string v2, "\\r"

    invoke-virtual {p0, v1, v2}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    .line 355
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    return-object p0

    :catchall_0
    const-string p0, "\"\""

    return-object p0
.end method

.method private addSniffCandidate(Ljava/lang/String;)V
    .locals 3

    if-nez p1, :cond_0

    return-void

    .line 256
    :cond_0
    :try_start_0
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p1

    const-string v0, "(?i)^https?://.*"

    .line 257
    invoke-virtual {p1, v0}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_1

    return-void

    .line 258
    :cond_1
    sget-object v0, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p1, v0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v0

    const/16 v1, 0x3f

    .line 259
    invoke-virtual {v0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v1

    if-ltz v1, :cond_2

    const/4 v2, 0x0

    invoke-virtual {v0, v2, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v1

    goto :goto_0

    :cond_2
    move-object v1, v0

    :goto_0
    const-string v2, ".*\\.(m3u8|mp4|webm|flv|mov|mkv|mpd|m4v)$"

    .line 260
    invoke-virtual {v1, v2}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_4

    const-string v1, ".m3u8?"

    invoke-virtual {v0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_4

    const-string v1, ".mp4?"

    invoke-virtual {v0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_4

    const-string v1, "video.twimg.com/"

    .line 261
    invoke-virtual {v0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_4

    const-string v1, "videoplayback"

    invoke-virtual {v0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_4

    const-string v1, "/amplify_video/"

    invoke-virtual {v0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_3

    goto :goto_1

    :cond_3
    return-void

    :cond_4
    :goto_1
    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->sniffFound:Ljava/util/LinkedHashSet;

    .line 263
    monitor-enter v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    :try_start_1
    iget-object v1, p0, Lsilong/gay/SilongVideoActivity;->sniffFound:Ljava/util/LinkedHashSet;

    .line 264
    invoke-virtual {v1}, Ljava/util/LinkedHashSet;->size()I

    move-result v1

    const/16 v2, 0x78

    if-lt v1, v2, :cond_5

    monitor-exit v0

    return-void

    :cond_5
    iget-object v1, p0, Lsilong/gay/SilongVideoActivity;->sniffFound:Ljava/util/LinkedHashSet;

    .line 265
    invoke-virtual {v1, p1}, Ljava/util/LinkedHashSet;->add(Ljava/lang/Object;)Z

    .line 266
    monitor-exit v0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :try_start_2
    iget-object p1, p0, Lsilong/gay/SilongVideoActivity;->sniffBestPending:Ljava/lang/Runnable;

    if-nez p1, :cond_6

    .line 268
    new-instance p1, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda0;

    invoke-direct {p1, p0}, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda0;-><init>(Lsilong/gay/SilongVideoActivity;)V

    iput-object p1, p0, Lsilong/gay/SilongVideoActivity;->sniffBestPending:Ljava/lang/Runnable;

    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    if-eqz v0, :cond_6

    const-wide/16 v1, 0x384

    .line 277
    invoke-virtual {v0, p1, v1, v2}, Landroid/webkit/WebView;->postDelayed(Ljava/lang/Runnable;J)Z
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    goto :goto_2

    :catchall_0
    move-exception p1

    .line 266
    :try_start_3
    monitor-exit v0
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    :try_start_4
    throw p1
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1

    :catchall_1
    :cond_6
    :goto_2
    return-void
.end method

.method private doSniffJs(Landroid/webkit/WebView;)V
    .locals 2

    if-eqz p1, :cond_1

    :try_start_0
    iget-boolean v0, p0, Lsilong/gay/SilongVideoActivity;->sniffDone:Z

    if-eqz v0, :cond_0

    goto :goto_0

    :cond_0
    const-string v0, "(function(){var urls=[];function add(u){if(!u)return;try{u=new URL(String(u),location.href).href}catch(e){return}if(!/^https?:/i.test(u))return;urls.push(u);}try{document.querySelectorAll(\'video,audio,source,iframe,embed\').forEach(function(el){var attrs=[\'src\',\'data-src\',\'data-url\',\'data-video\',\'data-play\',\'data-hls\',\'data-m3u8\'];for(var i=0;i<attrs.length;i++){var v=el.getAttribute(attrs[i]);if(v)add(v);}if(el.currentSrc)add(el.currentSrc);if(el.src)add(el.src);if(el.poster)add(el.poster);var ss=el.querySelectorAll?el.querySelectorAll(\'source\'):[];for(var j=0;j<ss.length;j++){if(ss[j].src)add(ss[j].src);var ds=ss[j].getAttribute(\'src\');if(ds)add(ds);}});}catch(e){}try{performance.getEntriesByType(\'resource\').forEach(function(r){var n=r.name||\'\';if(/\\.(m3u8|mp4|webm|flv|mov|mkv|mpd)(\\?|#|$)/i.test(n)||n.indexOf(\'video.twimg.com/\')>=0||n.indexOf(\'videoplayback\')>=0)add(n);});}catch(e){}try{var html=(document.documentElement&&document.documentElement.innerHTML||\'\').slice(0,900000);var re=/https?:[^\\x22\\x27\\s<>]+?\\.(?:m3u8|mp4|webm|flv|mov|mkv|mpd)[^\\x22\\x27\\s<>]*/gi;var m;var c=0;while((m=re.exec(html))&&c<40){add(m[0]);c++;}}catch(e){}return JSON.stringify(urls);})();"

    .line 317
    new-instance v1, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda3;

    invoke-direct {v1, p0}, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda3;-><init>(Lsilong/gay/SilongVideoActivity;)V

    invoke-virtual {p1, v0, v1}, Landroid/webkit/WebView;->evaluateJavascript(Ljava/lang/String;Landroid/webkit/ValueCallback;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :cond_1
    :goto_0
    return-void
.end method

.method private finishSniff(Ljava/lang/String;)V
    .locals 5

    :try_start_0
    iget-boolean v0, p0, Lsilong/gay/SilongVideoActivity;->sniffDone:Z

    if-eqz v0, :cond_0

    return-void

    :cond_0
    const/4 v0, 0x1

    iput-boolean v0, p0, Lsilong/gay/SilongVideoActivity;->sniffDone:Z
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    const-string v0, ""

    if-nez p1, :cond_1

    move-object p1, v0

    :cond_1
    :try_start_1
    iget-object v1, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    if-eqz v1, :cond_2

    .line 337
    new-instance v2, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda5;

    invoke-direct {v2, p0}, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda5;-><init>(Lsilong/gay/SilongVideoActivity;)V

    const-wide/16 v3, 0x12c

    invoke-virtual {v1, v2, v3, v4}, Landroid/webkit/WebView;->postDelayed(Ljava/lang/Runnable;J)Z
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :catchall_0
    :cond_2
    const/4 v1, 0x0

    :try_start_2
    iput-object v1, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    iget-object v1, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    if-eqz v1, :cond_4

    iget-object v1, p0, Lsilong/gay/SilongVideoActivity;->sniffCb:Ljava/lang/String;

    .line 339
    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-eqz v1, :cond_3

    goto :goto_0

    :cond_3
    iget-object v1, p0, Lsilong/gay/SilongVideoActivity;->sniffCb:Ljava/lang/String;

    const-string v2, "[^a-zA-Z0-9_]"

    .line 340
    invoke-virtual {v1, v2, v0}, Ljava/lang/String;->replaceAll(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    iget-object v1, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    .line 341
    new-instance v2, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda6;

    invoke-direct {v2, p0, v0, p1}, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda6;-><init>(Lsilong/gay/SilongVideoActivity;Ljava/lang/String;Ljava/lang/String;)V

    const-wide/16 v3, 0x0

    invoke-virtual {v1, v2, v3, v4}, Landroid/webkit/WebView;->postDelayed(Ljava/lang/Runnable;J)Z
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    nop

    :catchall_1
    :cond_4
    :goto_0
    return-void
.end method

.method private pickBestSniffCandidate()Ljava/lang/String;
    .locals 3

    .line 283
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    iget-object v1, p0, Lsilong/gay/SilongVideoActivity;->sniffFound:Ljava/util/LinkedHashSet;

    .line 284
    monitor-enter v1

    :try_start_0
    iget-object v2, p0, Lsilong/gay/SilongVideoActivity;->sniffFound:Ljava/util/LinkedHashSet;

    invoke-virtual {v0, v2}, Ljava/util/ArrayList;->addAll(Ljava/util/Collection;)Z

    monitor-exit v1
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    .line 285
    invoke-virtual {v0}, Ljava/util/ArrayList;->isEmpty()Z

    move-result v1

    if-eqz v1, :cond_0

    const-string v0, ""

    return-object v0

    .line 286
    :cond_0
    new-instance v1, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda4;

    invoke-direct {v1, p0}, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda4;-><init>(Lsilong/gay/SilongVideoActivity;)V

    invoke-static {v0, v1}, Ljava/util/Collections;->sort(Ljava/util/List;Ljava/util/Comparator;)V

    const/4 v1, 0x0

    .line 287
    invoke-virtual {v0, v1}, Ljava/util/ArrayList;->get(I)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/lang/String;

    return-object v0

    :catchall_0
    move-exception v0

    .line 284
    :try_start_1
    monitor-exit v1
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    throw v0
.end method

.method private scheduleSniff(I)V
    .locals 4

    :try_start_0
    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    if-eqz v0, :cond_2

    iget-boolean v1, p0, Lsilong/gay/SilongVideoActivity;->sniffDone:Z

    if-eqz v1, :cond_0

    goto :goto_0

    :cond_0
    if-lez p1, :cond_1

    .line 248
    new-instance v1, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda1;

    invoke-direct {v1, p0, v0}, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda1;-><init>(Lsilong/gay/SilongVideoActivity;Landroid/webkit/WebView;)V

    int-to-long v2, p1

    invoke-virtual {v0, v1, v2, v3}, Landroid/webkit/WebView;->postDelayed(Ljava/lang/Runnable;J)Z

    return-void

    .line 249
    :cond_1
    invoke-direct {p0, v0}, Lsilong/gay/SilongVideoActivity;->doSniffJs(Landroid/webkit/WebView;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    nop

    :catchall_0
    :cond_2
    :goto_0
    return-void
.end method

.method private scoreSniff(Ljava/lang/String;)I
    .locals 3

    const/4 v0, 0x0

    .line 292
    :try_start_0
    sget-object v1, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p1, v1}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p1

    const/16 v1, 0x3f

    .line 294
    invoke-virtual {p1, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v1

    if-ltz v1, :cond_0

    invoke-virtual {p1, v0, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v1

    goto :goto_0

    :cond_0
    move-object v1, p1

    :goto_0
    const-string v2, ".m3u8"

    .line 295
    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_1

    const/16 v1, 0x12c

    goto :goto_3

    :cond_1
    const-string v2, ".mp4"

    .line 296
    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_7

    const-string v2, ".m4v"

    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_2

    goto :goto_2

    :cond_2
    const-string v2, ".webm"

    .line 297
    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_3

    const/16 v1, 0xdc

    goto :goto_3

    :cond_3
    const-string v2, ".flv"

    .line 298
    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_6

    const-string v2, ".mkv"

    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_6

    const-string v2, ".mov"

    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_4

    goto :goto_1

    :cond_4
    const-string v2, ".mpd"

    .line 299
    invoke-virtual {v1, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_5

    const/16 v1, 0x96

    goto :goto_3

    :cond_5
    move v1, v0

    goto :goto_3

    :cond_6
    :goto_1
    const/16 v1, 0xc8

    goto :goto_3

    :cond_7
    :goto_2
    const/16 v1, 0x104

    :goto_3
    const-string v2, "video.twimg.com"

    .line 300
    invoke-virtual {p1, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_8

    add-int/lit8 v1, v1, 0x3c

    :cond_8
    const-string v2, "1080"

    .line 301
    invoke-virtual {p1, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_9

    add-int/lit8 v1, v1, 0x28

    goto :goto_4

    :cond_9
    const-string v2, "720"

    invoke-virtual {p1, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_a

    add-int/lit8 v1, v1, 0x19

    :cond_a
    :goto_4
    const-string v2, "preview"

    .line 302
    invoke-virtual {p1, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-nez v2, :cond_b

    const-string v2, "trailer"

    invoke-virtual {p1, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p1
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    if-eqz p1, :cond_c

    :cond_b
    add-int/lit8 v1, v1, -0x1e

    :cond_c
    return v1

    :catchall_0
    return v0
.end method

.method private setFullscreenUi(Z)V
    .locals 1

    if-eqz p1, :cond_0

    const/16 p1, 0x1106

    goto :goto_0

    :cond_0
    const/4 p1, 0x0

    .line 78
    :goto_0
    :try_start_0
    invoke-virtual {p0}, Lsilong/gay/SilongVideoActivity;->getWindow()Landroid/view/Window;

    move-result-object v0

    invoke-virtual {v0}, Landroid/view/Window;->getDecorView()Landroid/view/View;

    move-result-object v0

    invoke-virtual {v0, p1}, Landroid/view/View;->setSystemUiVisibility(I)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    return-void
.end method

.method private startSniff(Ljava/lang/String;Ljava/lang/String;)V
    .locals 2

    :try_start_0
    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_6

    const/4 v1, 0x0

    if-eqz v0, :cond_0

    .line 190
    :try_start_1
    invoke-virtual {v0}, Landroid/webkit/WebView;->destroy()V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :catchall_0
    :try_start_2
    iput-object v1, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    :cond_0
    iput-object p2, p0, Lsilong/gay/SilongVideoActivity;->sniffCb:Ljava/lang/String;

    const/4 p2, 0x0

    iput-boolean p2, p0, Lsilong/gay/SilongVideoActivity;->sniffDone:Z

    iput-boolean p2, p0, Lsilong/gay/SilongVideoActivity;->sniffPageLoaded:Z

    iput-object v1, p0, Lsilong/gay/SilongVideoActivity;->sniffBestPending:Ljava/lang/Runnable;

    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->sniffFound:Ljava/util/LinkedHashSet;

    .line 195
    monitor-enter v0
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_6

    :try_start_3
    iget-object v1, p0, Lsilong/gay/SilongVideoActivity;->sniffFound:Ljava/util/LinkedHashSet;

    invoke-virtual {v1}, Ljava/util/LinkedHashSet;->clear()V

    monitor-exit v0
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_5

    .line 196
    :try_start_4
    new-instance v0, Landroid/webkit/WebView;

    invoke-direct {v0, p0}, Landroid/webkit/WebView;-><init>(Landroid/content/Context;)V

    iput-object v0, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    .line 197
    invoke-virtual {v0}, Landroid/webkit/WebView;->getSettings()Landroid/webkit/WebSettings;

    move-result-object v0

    const/4 v1, 0x1

    .line 198
    invoke-virtual {v0, v1}, Landroid/webkit/WebSettings;->setJavaScriptEnabled(Z)V

    .line 199
    invoke-virtual {v0, v1}, Landroid/webkit/WebSettings;->setDomStorageEnabled(Z)V

    .line 200
    invoke-virtual {v0, v1}, Landroid/webkit/WebSettings;->setAllowFileAccess(Z)V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_6

    .line 201
    :try_start_5
    invoke-virtual {v0, v1}, Landroid/webkit/WebSettings;->setAllowFileAccessFromFileURLs(Z)V
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_1

    .line 202
    :catchall_1
    :try_start_6
    invoke-virtual {v0, v1}, Landroid/webkit/WebSettings;->setAllowUniversalAccessFromFileURLs(Z)V
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_2

    .line 203
    :catchall_2
    :try_start_7
    invoke-virtual {v0, p2}, Landroid/webkit/WebSettings;->setMixedContentMode(I)V
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_3

    .line 204
    :catchall_3
    :try_start_8
    invoke-virtual {v0, p2}, Landroid/webkit/WebSettings;->setMediaPlaybackRequiresUserGesture(Z)V

    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    .line 205
    invoke-virtual {v0, p2}, Landroid/webkit/WebView;->setBackgroundColor(I)V
    :try_end_8
    .catchall {:try_start_8 .. :try_end_8} :catchall_6

    :try_start_9
    iget-object p2, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    .line 208
    new-instance v0, Landroid/widget/FrameLayout$LayoutParams;

    invoke-direct {v0, v1, v1}, Landroid/widget/FrameLayout$LayoutParams;-><init>(II)V

    invoke-virtual {p2, v0}, Landroid/webkit/WebView;->setLayoutParams(Landroid/view/ViewGroup$LayoutParams;)V

    iget-object p2, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    .line 209
    new-instance v0, Landroid/widget/FrameLayout$LayoutParams;

    invoke-direct {v0, v1, v1}, Landroid/widget/FrameLayout$LayoutParams;-><init>(II)V

    invoke-virtual {p0, p2, v0}, Lsilong/gay/SilongVideoActivity;->addContentView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V
    :try_end_9
    .catchall {:try_start_9 .. :try_end_9} :catchall_4

    :catchall_4
    :try_start_a
    iget-object p2, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    .line 211
    new-instance v0, Lsilong/gay/SilongVideoActivity$1;

    invoke-direct {v0, p0}, Lsilong/gay/SilongVideoActivity$1;-><init>(Lsilong/gay/SilongVideoActivity;)V

    invoke-virtual {p2, v0}, Landroid/webkit/WebView;->setWebViewClient(Landroid/webkit/WebViewClient;)V

    iget-object p2, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    .line 231
    invoke-virtual {p2, p1}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;)V

    iget-object p1, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    .line 233
    new-instance p2, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda7;

    invoke-direct {p2, p0}, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda7;-><init>(Lsilong/gay/SilongVideoActivity;)V

    const-wide/16 v0, 0x4e20

    invoke-virtual {p1, p2, v0, v1}, Landroid/webkit/WebView;->postDelayed(Ljava/lang/Runnable;J)Z
    :try_end_a
    .catchall {:try_start_a .. :try_end_a} :catchall_6

    goto :goto_0

    :catchall_5
    move-exception p1

    .line 195
    :try_start_b
    monitor-exit v0
    :try_end_b
    .catchall {:try_start_b .. :try_end_b} :catchall_5

    :try_start_c
    throw p1
    :try_end_c
    .catchall {:try_start_c .. :try_end_c} :catchall_6

    :catchall_6
    const-string p1, ""

    .line 240
    invoke-direct {p0, p1}, Lsilong/gay/SilongVideoActivity;->finishSniff(Ljava/lang/String;)V

    :goto_0
    return-void
.end method

.method private vDp(I)I
    .locals 1

    int-to-float p1, p1

    .line 68
    invoke-virtual {p0}, Lsilong/gay/SilongVideoActivity;->getResources()Landroid/content/res/Resources;

    move-result-object v0

    invoke-virtual {v0}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;

    move-result-object v0

    iget v0, v0, Landroid/util/DisplayMetrics;->density:F

    mul-float/2addr p1, v0

    const/high16 v0, 0x3f000000    # 0.5f

    add-float/2addr p1, v0

    float-to-int p1, p1

    return p1
.end method


# virtual methods
.method synthetic lambda$addSniffCandidate$2$silong-gay-SilongVideoActivity()V
    .locals 2

    .line 0
    const/4 v0, 0x0

    iput-object v0, p0, Lsilong/gay/SilongVideoActivity;->sniffBestPending:Ljava/lang/Runnable;

    :try_start_0
    iget-boolean v0, p0, Lsilong/gay/SilongVideoActivity;->sniffDone:Z

    if-eqz v0, :cond_0

    return-void

    :cond_0
    iget-boolean v0, p0, Lsilong/gay/SilongVideoActivity;->sniffPageLoaded:Z

    if-nez v0, :cond_1

    return-void

    .line 273
    :cond_1
    invoke-direct {p0}, Lsilong/gay/SilongVideoActivity;->pickBestSniffCandidate()Ljava/lang/String;

    move-result-object v0

    if-eqz v0, :cond_2

    .line 274
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-nez v1, :cond_2

    invoke-direct {p0, v0}, Lsilong/gay/SilongVideoActivity;->finishSniff(Ljava/lang/String;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :cond_2
    return-void
.end method

.method synthetic lambda$doSniffJs$4$silong-gay-SilongVideoActivity(Ljava/lang/String;)V
    .locals 3

    .line 0
    const-string v0, "\""

    :try_start_0
    iget-boolean v1, p0, Lsilong/gay/SilongVideoActivity;->sniffDone:Z

    if-nez v1, :cond_2

    if-nez p1, :cond_0

    goto :goto_1

    .line 320
    :cond_0
    invoke-static {p1}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    .line 322
    invoke-virtual {p1}, Ljava/lang/String;->length()I

    move-result v1

    const/4 v2, 0x2

    if-lt v1, v2, :cond_1

    invoke-virtual {p1, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_1

    invoke-virtual {p1, v0}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    if-eqz v0, :cond_1

    .line 323
    :try_start_1
    new-instance v0, Lorg/json/JSONTokener;

    invoke-direct {v0, p1}, Lorg/json/JSONTokener;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Lorg/json/JSONTokener;->nextValue()Ljava/lang/Object;

    move-result-object v0

    invoke-static {v0}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p1
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    .line 325
    :catchall_0
    :cond_1
    :try_start_2
    new-instance v0, Lorg/json/JSONArray;

    invoke-direct {v0, p1}, Lorg/json/JSONArray;-><init>(Ljava/lang/String;)V

    const/4 p1, 0x0

    .line 326
    :goto_0
    invoke-virtual {v0}, Lorg/json/JSONArray;->length()I

    move-result v1

    if-ge p1, v1, :cond_2

    const-string v1, ""

    invoke-virtual {v0, p1, v1}, Lorg/json/JSONArray;->optString(ILjava/lang/String;)Ljava/lang/String;

    move-result-object v1

    invoke-direct {p0, v1}, Lsilong/gay/SilongVideoActivity;->addSniffCandidate(Ljava/lang/String;)V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    add-int/lit8 p1, p1, 0x1

    goto :goto_0

    :catchall_1
    :cond_2
    :goto_1
    return-void
.end method

.method synthetic lambda$finishSniff$5$silong-gay-SilongVideoActivity()V
    .locals 1

    .line 0
    :try_start_0
    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    .line 337
    invoke-virtual {v0}, Landroid/webkit/WebView;->stopLoading()V

    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    invoke-virtual {v0}, Landroid/webkit/WebView;->destroy()V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    return-void
.end method

.method synthetic lambda$finishSniff$6$silong-gay-SilongVideoActivity(Ljava/lang/String;Ljava/lang/String;)V
    .locals 2

    .line 0
    const-string v0, "try{var f=window[\'"

    .line 343
    :try_start_0
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string v0, "\'];if(f)f("

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-static {p2}, Lsilong/gay/SilongVideoActivity;->JSON_QUOTE(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p2

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p2, ");}catch(e){}"

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    iget-object p2, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    const/4 v0, 0x0

    .line 344
    invoke-virtual {p2, p1, v0}, Landroid/webkit/WebView;->evaluateJavascript(Ljava/lang/String;Landroid/webkit/ValueCallback;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    return-void
.end method

.method synthetic lambda$onBackPressed$7$silong-gay-SilongVideoActivity(Ljava/lang/String;)V
    .locals 3

    .line 0
    const-string v0, "\""

    .line 496
    :try_start_0
    invoke-static {p1}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    .line 497
    invoke-virtual {p1}, Ljava/lang/String;->length()I

    move-result v1

    const/4 v2, 0x2

    if-lt v1, v2, :cond_0

    invoke-virtual {p1, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_0

    invoke-virtual {p1, v0}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    invoke-virtual {p1}, Ljava/lang/String;->length()I

    move-result v0

    const/4 v1, 0x1

    sub-int/2addr v0, v1

    invoke-virtual {p1, v1, v0}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p1

    :cond_0
    const-string v0, "handled"

    .line 498
    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-nez p1, :cond_1

    invoke-virtual {p0}, Lsilong/gay/SilongVideoActivity;->finish()V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :cond_1
    return-void
.end method

.method synthetic lambda$onBackPressed$8$silong-gay-SilongVideoActivity()V
    .locals 3

    .line 491
    :try_start_0
    invoke-virtual {p0}, Lsilong/gay/SilongVideoActivity;->isFinishing()Z

    move-result v0

    if-nez v0, :cond_2

    invoke-virtual {p0}, Lsilong/gay/SilongVideoActivity;->isDestroyed()Z

    move-result v0

    if-eqz v0, :cond_0

    goto :goto_0

    :cond_0
    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    if-nez v0, :cond_1

    .line 492
    invoke-virtual {p0}, Lsilong/gay/SilongVideoActivity;->finish()V

    return-void

    :cond_1
    const-string v1, "(window.__backHandled?\'handled\':\'unhandled\')"

    .line 493
    new-instance v2, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda2;

    invoke-direct {v2, p0}, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda2;-><init>(Lsilong/gay/SilongVideoActivity;)V

    invoke-virtual {v0, v1, v2}, Landroid/webkit/WebView;->evaluateJavascript(Ljava/lang/String;Landroid/webkit/ValueCallback;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    nop

    :catchall_0
    :cond_2
    :goto_0
    return-void
.end method

.method synthetic lambda$pickBestSniffCandidate$3$silong-gay-SilongVideoActivity(Ljava/lang/String;Ljava/lang/String;)I
    .locals 0

    .line 286
    invoke-direct {p0, p2}, Lsilong/gay/SilongVideoActivity;->scoreSniff(Ljava/lang/String;)I

    move-result p2

    invoke-direct {p0, p1}, Lsilong/gay/SilongVideoActivity;->scoreSniff(Ljava/lang/String;)I

    move-result p1

    sub-int/2addr p2, p1

    return p2
.end method

.method synthetic lambda$scheduleSniff$1$silong-gay-SilongVideoActivity(Landroid/webkit/WebView;)V
    .locals 0

    .line 248
    invoke-direct {p0, p1}, Lsilong/gay/SilongVideoActivity;->doSniffJs(Landroid/webkit/WebView;)V

    return-void
.end method

.method synthetic lambda$startSniff$0$silong-gay-SilongVideoActivity()V
    .locals 2

    .line 0
    const-string v0, ""

    .line 235
    :try_start_0
    invoke-direct {p0}, Lsilong/gay/SilongVideoActivity;->pickBestSniffCandidate()Ljava/lang/String;

    move-result-object v1

    if-nez v1, :cond_0

    move-object v1, v0

    .line 236
    :cond_0
    invoke-direct {p0, v1}, Lsilong/gay/SilongVideoActivity;->finishSniff(Ljava/lang/String;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_0

    .line 237
    :catchall_0
    invoke-direct {p0, v0}, Lsilong/gay/SilongVideoActivity;->finishSniff(Ljava/lang/String;)V

    :goto_0
    return-void
.end method

.method public onBackPressed()V
    .locals 4

    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->customView:Landroid/view/View;

    const/4 v1, 0x0

    if-eqz v0, :cond_1

    :try_start_0
    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    if-eqz v0, :cond_0

    const-string v2, "try{if(window.PL&&PL.isFull&&PL.isFull())PL.toggleFull();}catch(e){}"

    .line 480
    invoke-virtual {v0, v2, v1}, Landroid/webkit/WebView;->evaluateJavascript(Ljava/lang/String;Landroid/webkit/ValueCallback;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :cond_0
    return-void

    :cond_1
    :try_start_1
    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    if-eqz v0, :cond_2

    const-string v2, "try{window.__backHandled=false;closePanels();}catch(e){window.__backHandled=false;}"

    .line 488
    invoke-virtual {v0, v2, v1}, Landroid/webkit/WebView;->evaluateJavascript(Ljava/lang/String;Landroid/webkit/ValueCallback;)V

    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    .line 489
    new-instance v1, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda8;

    invoke-direct {v1, p0}, Lsilong/gay/SilongVideoActivity$$ExternalSyntheticLambda8;-><init>(Lsilong/gay/SilongVideoActivity;)V

    const-wide/16 v2, 0x96

    invoke-virtual {v0, v1, v2, v3}, Landroid/webkit/WebView;->postDelayed(Ljava/lang/Runnable;J)Z

    goto :goto_0

    .line 503
    :cond_2
    invoke-virtual {p0}, Lsilong/gay/SilongVideoActivity;->finish()V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    goto :goto_0

    .line 505
    :catchall_1
    invoke-super {p0}, Landroid/app/Activity;->onBackPressed()V

    :goto_0
    return-void
.end method

.method protected onCreate(Landroid/os/Bundle;)V
    .locals 7

    const-string v0, "\u5f71\u89c6\u4e50\u56ed\u542f\u52a8\uff1a\u9875\u9762="

    const-string v1, "\u5f71\u89c6\u4e50\u56ed\u6253\u5f00\u5931\u8d25\uff1a"

    .line 361
    invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V

    const/4 p1, 0x0

    .line 363
    :try_start_0
    invoke-virtual {p0}, Lsilong/gay/SilongVideoActivity;->getWindow()Landroid/view/Window;

    move-result-object v2

    const/16 v3, 0x400

    invoke-virtual {v2, v3, v3}, Landroid/view/Window;->setFlags(II)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_6

    .line 364
    :try_start_1
    invoke-virtual {p0}, Lsilong/gay/SilongVideoActivity;->getWindow()Landroid/view/Window;

    move-result-object v2

    const/high16 v3, 0x1000000

    invoke-virtual {v2, v3}, Landroid/view/Window;->addFlags(I)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :catchall_0
    const/4 v2, 0x1

    .line 365
    :try_start_2
    nop
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    .line 367
    :catchall_1
    :try_start_3
    invoke-virtual {p0}, Lsilong/gay/SilongVideoActivity;->getWindow()Landroid/view/Window;

    move-result-object v3

    const/16 v4, 0x80

    invoke-virtual {v3, v4}, Landroid/view/Window;->addFlags(I)V

    .line 368
    new-instance v3, Landroid/widget/FrameLayout;

    invoke-direct {v3, p0}, Landroid/widget/FrameLayout;-><init>(Landroid/content/Context;)V

    const v4, -0xe8e7e6

    .line 369
    invoke-virtual {v3, v4}, Landroid/widget/FrameLayout;->setBackgroundColor(I)V

    iput-object v3, p0, Lsilong/gay/SilongVideoActivity;->videoRoot:Landroid/widget/FrameLayout;

    .line 372
    new-instance v5, Landroid/webkit/WebView;

    invoke-direct {v5, p0}, Landroid/webkit/WebView;-><init>(Landroid/content/Context;)V

    iput-object v5, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    .line 373
    invoke-virtual {v5}, Landroid/webkit/WebView;->getSettings()Landroid/webkit/WebSettings;

    move-result-object v5

    .line 374
    invoke-virtual {v5, v2}, Landroid/webkit/WebSettings;->setJavaScriptEnabled(Z)V

    .line 375
    invoke-virtual {v5, v2}, Landroid/webkit/WebSettings;->setDomStorageEnabled(Z)V

    .line 376
    invoke-virtual {v5, v2}, Landroid/webkit/WebSettings;->setDatabaseEnabled(Z)V

    .line 377
    invoke-virtual {v5, v2}, Landroid/webkit/WebSettings;->setAllowFileAccess(Z)V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_6

    .line 378
    :try_start_4
    invoke-virtual {v5, v2}, Landroid/webkit/WebSettings;->setAllowFileAccessFromFileURLs(Z)V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_2

    .line 380
    :catchall_2
    :try_start_5
    invoke-virtual {v5, v2}, Landroid/webkit/WebSettings;->setAllowUniversalAccessFromFileURLs(Z)V
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_3

    .line 381
    :catchall_3
    :try_start_6
    invoke-virtual {v5, p1}, Landroid/webkit/WebSettings;->setMixedContentMode(I)V
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_4

    .line 382
    :catchall_4
    :try_start_7
    invoke-virtual {v5, p1}, Landroid/webkit/WebSettings;->setMediaPlaybackRequiresUserGesture(Z)V

    const/4 v6, -0x1

    .line 383
    invoke-virtual {v5, v6}, Landroid/webkit/WebSettings;->setCacheMode(I)V

    .line 384
    invoke-virtual {v5, v2}, Landroid/webkit/WebSettings;->setLoadWithOverviewMode(Z)V

    .line 385
    invoke-virtual {v5, v2}, Landroid/webkit/WebSettings;->setUseWideViewPort(Z)V

    iget-object v2, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    .line 386
    invoke-virtual {v2, v4}, Landroid/webkit/WebView;->setBackgroundColor(I)V
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_6

    :try_start_8
    iget-object v2, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    const/4 v4, 0x2

    const/4 v5, 0x0

    .line 387
    invoke-virtual {v2, v4, v5}, Landroid/webkit/WebView;->setLayerType(ILandroid/graphics/Paint;)V
    :try_end_8
    .catchall {:try_start_8 .. :try_end_8} :catchall_5

    :catchall_5
    :try_start_9
    iget-object v2, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    .line 388
    new-instance v4, Lsilong/gay/SilongVideoActivity$Bridge;

    iget-object v5, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    invoke-direct {v4, p0, p0, v5}, Lsilong/gay/SilongVideoActivity$Bridge;-><init>(Lsilong/gay/SilongVideoActivity;Landroid/app/Activity;Landroid/webkit/WebView;)V

    const-string v5, "VideoNative"

    invoke-virtual {v2, v4, v5}, Landroid/webkit/WebView;->addJavascriptInterface(Ljava/lang/Object;Ljava/lang/String;)V

    iget-object v2, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    .line 390
    new-instance v4, Lsilong/gay/SilongVideoActivity$2;

    invoke-direct {v4, p0}, Lsilong/gay/SilongVideoActivity$2;-><init>(Lsilong/gay/SilongVideoActivity;)V

    invoke-virtual {v2, v4}, Landroid/webkit/WebView;->setWebChromeClient(Landroid/webkit/WebChromeClient;)V

    iget-object v2, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    .line 431
    new-instance v4, Lsilong/gay/SilongVideoActivity$3;

    invoke-direct {v4, p0}, Lsilong/gay/SilongVideoActivity$3;-><init>(Lsilong/gay/SilongVideoActivity;)V

    invoke-virtual {v2, v4}, Landroid/webkit/WebView;->setWebViewClient(Landroid/webkit/WebViewClient;)V

    iget-object v2, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    .line 457
    new-instance v4, Landroid/widget/FrameLayout$LayoutParams;

    invoke-direct {v4, v6, v6}, Landroid/widget/FrameLayout$LayoutParams;-><init>(II)V

    invoke-virtual {v3, v2, v4}, Landroid/widget/FrameLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    iget-object v2, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    .line 458
    invoke-static {p0, v2}, Lsilong/gay/MediaDownloadHelper;->attachSimple(Landroid/app/Activity;Landroid/webkit/WebView;)V

    iget-object v2, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    .line 459
    invoke-static {v2}, Lsilong/gay/MediaDownloadHelper;->injectLater(Landroid/webkit/WebView;)V

    .line 463
    invoke-virtual {p0, v3}, Lsilong/gay/SilongVideoActivity;->setContentView(Landroid/view/View;)V

    .line 466
    invoke-static {p0}, Lsilong/gay/ToolVideo;->assetPageUrl(Landroid/app/Activity;)Ljava/lang/String;

    move-result-object v2

    const-string v3, "Video-Boot"

    .line 467
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v3, v0}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    .line 468
    invoke-virtual {v0, v2}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;)V
    :try_end_9
    .catchall {:try_start_9 .. :try_end_9} :catchall_6

    goto :goto_0

    :catchall_6
    move-exception v0

    .line 470
    :try_start_a
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {p0, v0, p1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p1

    invoke-virtual {p1}, Landroid/widget/Toast;->show()V
    :try_end_a
    .catchall {:try_start_a .. :try_end_a} :catchall_7

    .line 471
    :catchall_7
    invoke-virtual {p0}, Lsilong/gay/SilongVideoActivity;->finish()V

    :goto_0
    return-void
.end method

.method protected onDestroy()V
    .locals 3

    :try_start_0
    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_2

    if-eqz v0, :cond_0

    .line 513
    :try_start_1
    invoke-virtual {v0}, Landroid/webkit/WebView;->stopLoading()V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :catchall_0
    :try_start_2
    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    .line 514
    invoke-virtual {v0}, Landroid/webkit/WebView;->removeAllViews()V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    :catchall_1
    :try_start_3
    iget-object v0, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    .line 515
    invoke-virtual {v0}, Landroid/webkit/WebView;->destroy()V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_2

    :catchall_2
    :cond_0
    const/4 v0, 0x0

    iput-object v0, p0, Lsilong/gay/SilongVideoActivity;->sniffWeb:Landroid/webkit/WebView;

    :try_start_4
    iget-object v1, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    if-eqz v1, :cond_1

    const-string v2, "VideoNative"

    .line 521
    invoke-virtual {v1, v2}, Landroid/webkit/WebView;->removeJavascriptInterface(Ljava/lang/String;)V

    iget-object v1, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    .line 522
    invoke-virtual {v1}, Landroid/webkit/WebView;->stopLoading()V

    iget-object v1, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    .line 523
    invoke-virtual {v1}, Landroid/webkit/WebView;->removeAllViews()V

    iget-object v1, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    .line 524
    invoke-virtual {v1}, Landroid/webkit/WebView;->destroy()V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_3

    :catchall_3
    :cond_1
    iput-object v0, p0, Lsilong/gay/SilongVideoActivity;->vWeb:Landroid/webkit/WebView;

    .line 528
    invoke-super {p0}, Landroid/app/Activity;->onDestroy()V

    return-void
.end method
