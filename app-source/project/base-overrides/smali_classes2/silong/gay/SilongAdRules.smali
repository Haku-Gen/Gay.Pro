.class Lsilong/gay/SilongAdRules;
.super Ljava/lang/Object;
.source "MainActivity.java"


# static fields
.field static final BUILTIN:[Ljava/lang/String;


# direct methods
.method static constructor <clinit>()V
    .locals 44

    const-string v0, "doubleclick.net"

    const-string v1, "googlesyndication.com"

    const-string v2, "googleadservices.com"

    const-string v3, "adsbygoogle.com"

    const-string v4, "adservice.google.com"

    const-string v5, "amazon-adsystem.com"

    const-string v6, "casalemedia.com"

    const-string v7, "criteo.com"

    const-string v8, "criteo.net"

    const-string v9, "rubiconproject.com"

    const-string v10, "pubmatic.com"

    const-string v11, "openx.net"

    const-string v12, "smartadserver.com"

    const-string v13, "33across.com"

    const-string v14, "sharethrough.com"

    const-string v15, "sizmek.com"

    const-string v16, "adform.net"

    const-string v17, "media.net"

    const-string v18, "bidswitch.net"

    const-string v19, "adnxs.com"

    const-string v20, "popads.net"

    const-string v21, "popcash.net"

    const-string v22, "propellerads.com"

    const-string v23, "onclickads.net"

    const-string v24, "adsterra.com"

    const-string v25, "exoclick.com"

    const-string v26, "juicyads.com"

    const-string v27, "trafficjunky.net"

    const-string v28, "mgid.com"

    const-string v29, "zergnet.com"

    const-string v30, "revcontent.com"

    const-string v31, "taboola.com"

    const-string v32, "outbrain.com"

    const-string v33, "yieldmo.com"

    const-string v34, "adcolony.com"

    const-string v35, "applovin.com"

    const-string v36, "inmobi.com"

    const-string v37, "chartboost.com"

    const-string v38, "vungle.com"

    const-string v39, "mopub.com"

    const-string v40, "flurry.com"

    const-string v41, "unityads.unity3d.com"

    const-string v42, "bytedance.com/ad"

    const-string v43, "pangolin-sdk-toutiao.com"

    .line 21802
    filled-new-array/range {v0 .. v43}, [Ljava/lang/String;

    move-result-object v0

    sput-object v0, Lsilong/gay/SilongAdRules;->BUILTIN:[Ljava/lang/String;

    return-void
.end method

.method constructor <init>()V
    .locals 0

    .line 21800
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static hostOf(Ljava/lang/String;)Ljava/lang/String;
    .locals 2

    const/4 v0, 0x0

    .line 21815
    :try_start_0
    invoke-static {p0}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object p0

    invoke-virtual {p0}, Landroid/net/Uri;->getHost()Ljava/lang/String;

    move-result-object p0

    if-nez p0, :cond_0

    return-object v0

    .line 21817
    :cond_0
    invoke-virtual {p0}, Ljava/lang/String;->toLowerCase()Ljava/lang/String;

    move-result-object p0

    const-string v1, "www."

    .line 21818
    invoke-virtual {p0, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_1

    const/4 v1, 0x4

    invoke-virtual {p0, v1}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :cond_1
    return-object p0

    :catchall_0
    return-object v0
.end method

.method static inList(Ljava/lang/String;Ljava/util/Collection;)Z
    .locals 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            "Ljava/util/Collection<",
            "Ljava/lang/String;",
            ">;)Z"
        }
    .end annotation

    const/4 v0, 0x0

    if-eqz p0, :cond_6

    if-nez p1, :cond_0

    goto :goto_1

    .line 21824
    :cond_0
    invoke-interface {p1}, Ljava/util/Collection;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :cond_1
    :goto_0
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_6

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/lang/String;

    if-nez v1, :cond_2

    goto :goto_0

    .line 21826
    :cond_2
    invoke-virtual {v1}, Ljava/lang/String;->toLowerCase()Ljava/lang/String;

    move-result-object v1

    const-string v2, "www."

    .line 21827
    invoke-virtual {v1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_3

    const/4 v2, 0x4

    invoke-virtual {v1, v2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v1

    .line 21828
    :cond_3
    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_4

    goto :goto_0

    .line 21829
    :cond_4
    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_5

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "."

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_1

    :cond_5
    const/4 p0, 0x1

    return p0

    :cond_6
    :goto_1
    return v0
.end method

.method static isBlocked(Ljava/lang/String;Ljava/util/Collection;Ljava/util/Collection;)Z
    .locals 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            "Ljava/util/Collection<",
            "Ljava/lang/String;",
            ">;",
            "Ljava/util/Collection<",
            "Ljava/lang/String;",
            ">;)Z"
        }
    .end annotation

    const/4 v0, 0x0

    # 11.3.9：主站域名 haku-gen.github.io 与 https://github.com/Haku-Gen/ 全仓库路径（含任意后缀）绝不参与广告/拉黑拦截
    invoke-static {p0}, Lsilong/gay/MainActivity;->isSilongProtectedUrl(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_sl_protected_ok

    return v0

    :cond_sl_protected_ok
    .line 21836
    :try_start_0
    invoke-static {p0}, Lsilong/gay/SilongAdRules;->hostOf(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    if-eqz p0, :cond_8

    .line 21837
    invoke-virtual {p0}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-eqz v1, :cond_0

    goto :goto_3

    .line 21838
    :cond_0
    invoke-static {p0, p2}, Lsilong/gay/SilongAdRules;->inList(Ljava/lang/String;Ljava/util/Collection;)Z

    move-result p2

    if-eqz p2, :cond_1

    return v0

    .line 21839
    :cond_1
    invoke-static {p0, p1}, Lsilong/gay/SilongAdRules;->inList(Ljava/lang/String;Ljava/util/Collection;)Z

    move-result p1

    const/4 p2, 0x1

    if-eqz p1, :cond_2

    return p2

    .line 21840
    :cond_2
    invoke-static {p0}, Lsilong/gay/UiV2Helper;->isExtraBlockedHost(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_3

    return p2

    :cond_3
    invoke-static {p0}, Lsilong/gay/AdBlockManager;->isBlockedHost(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_4

    return p2

    :cond_4
    move p1, v0

    :goto_0
    sget-object v1, Lsilong/gay/SilongAdRules;->BUILTIN:[Ljava/lang/String;

    .line 21841
    array-length v2, v1

    if-ge p1, v2, :cond_8

    .line 21842
    aget-object v1, v1, p1

    const/16 v2, 0x2f

    .line 21843
    invoke-virtual {v1, v2}, Ljava/lang/String;->indexOf(I)I

    move-result v2

    if-ltz v2, :cond_5

    goto :goto_1

    .line 21844
    :cond_5
    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_7

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "."

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {p0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    if-eqz v1, :cond_6

    goto :goto_2

    :cond_6
    :goto_1
    add-int/lit8 p1, p1, 0x1

    goto :goto_0

    :cond_7
    :goto_2
    return p2

    :catchall_0
    :cond_8
    :goto_3
    return v0
.end method
