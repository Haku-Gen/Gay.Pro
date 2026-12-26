.class public final Lsilong/gay/TwitterMediaResolver;
.super Ljava/lang/Object;
.source "TwitterMediaResolver.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lsilong/gay/TwitterMediaResolver$Resolved;,
        Lsilong/gay/TwitterMediaResolver$Cached;
    }
.end annotation


# static fields
.field private static final CACHE:Ljava/util/Map;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Lsilong/gay/TwitterMediaResolver$Cached;",
            ">;"
        }
    .end annotation
.end field

.field private static final STATUS_RE:Ljava/util/regex/Pattern;

.field private static final STATUS_RE2:Ljava/util/regex/Pattern;

.field private static final UA_DESKTOP:Ljava/lang/String; = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

.field private static final UA_MOBILE:Ljava/lang/String; = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

.field private static final URL_TWIMG:Ljava/util/regex/Pattern;

.field private static final WEB_BEARER:Ljava/lang/String; = "AAAAAAAAAAAAAAAAAAAAANRILgAAAAAAnNwIzUejRCOuH5E6I8xnZz4puTs%3D1Zv7ttfk8LF81IUq16cHjhLTvJu4FA33AGWWjCpTnA"

.field private static volatile guestToken:Ljava/lang/String;

.field private static volatile guestTokenAt:J


# direct methods
.method static constructor <clinit>()V
    .locals 2

    const-string v0, "(?:x|twitter|fxtwitter|fixupx|vxtwitter)\\.com/[^/?#]+/status(?:es)?/([0-9]{5,25})"

    const/4 v1, 0x2

    .line 46
    invoke-static {v0, v1}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;I)Ljava/util/regex/Pattern;

    move-result-object v0

    sput-object v0, Lsilong/gay/TwitterMediaResolver;->STATUS_RE:Ljava/util/regex/Pattern;

    const-string v0, "/status(?:es)?/([0-9]{5,25})"

    .line 47
    invoke-static {v0, v1}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;I)Ljava/util/regex/Pattern;

    move-result-object v0

    sput-object v0, Lsilong/gay/TwitterMediaResolver;->STATUS_RE2:Ljava/util/regex/Pattern;

    const-string v0, "https?://video\\.twimg\\.com/[^\\s\"\'<>\\\\]+"

    .line 48
    invoke-static {v0, v1}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;I)Ljava/util/regex/Pattern;

    move-result-object v0

    sput-object v0, Lsilong/gay/TwitterMediaResolver;->URL_TWIMG:Ljava/util/regex/Pattern;

    .line 53
    new-instance v0, Lsilong/gay/TwitterMediaResolver$1;

    invoke-direct {v0}, Lsilong/gay/TwitterMediaResolver$1;-><init>()V

    sput-object v0, Lsilong/gay/TwitterMediaResolver;->CACHE:Ljava/util/Map;

    const-string v0, ""

    sput-object v0, Lsilong/gay/TwitterMediaResolver;->guestToken:Ljava/lang/String;

    const-wide/16 v0, 0x0

    sput-wide v0, Lsilong/gay/TwitterMediaResolver;->guestTokenAt:J

    return-void
.end method

.method private constructor <init>()V
    .locals 0

    .line 84
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method private static addMediaUrl(Lsilong/gay/TwitterMediaResolver$Resolved;Ljava/lang/String;)V
    .locals 2

    .line 537
    invoke-static {p1}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    return-void

    .line 538
    :cond_0
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p1

    const-string v0, "http"

    .line 539
    invoke-virtual {p1, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_2

    .line 540
    invoke-virtual {p1, v0}, Ljava/lang/String;->indexOf(Ljava/lang/String;)I

    move-result v0

    if-gez v0, :cond_1

    return-void

    .line 541
    :cond_1
    invoke-virtual {p1, v0}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p1

    :cond_2
    const-string v0, "\\/"

    const-string v1, "/"

    .line 543
    invoke-virtual {p1, v0, v1}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p1

    const-string v0, "&amp;"

    const-string v1, "&"

    invoke-virtual {p1, v0, v1}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p1

    const-string v0, "\\u0026"

    invoke-virtual {p1, v0, v1}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p1

    const-string v0, "video.twimg.com"

    .line 544
    invoke-virtual {p1, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_3

    return-void

    :cond_3
    const-string v0, "init.mp4"

    .line 545
    invoke-virtual {p1, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_4

    return-void

    :cond_4
    const-string v0, "\""

    .line 546
    invoke-virtual {p1, v0}, Ljava/lang/String;->indexOf(Ljava/lang/String;)I

    move-result v0

    if-lez v0, :cond_5

    const/4 v1, 0x0

    .line 547
    invoke-virtual {p1, v1, v0}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p1

    .line 548
    :cond_5
    sget-object v0, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p1, v0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v0

    const-string v1, ".mp4"

    .line 549
    invoke-virtual {v0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_6

    .line 550
    iget-object v0, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {v0, p1}, Ljava/util/List;->contains(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_8

    iget-object p0, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {p0, p1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_0

    :cond_6
    const-string v1, ".m3u8"

    .line 551
    invoke-virtual {v0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_7

    const-string v1, "/pl/"

    invoke-virtual {v0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_8

    .line 552
    :cond_7
    iget-object v0, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    invoke-interface {v0, p1}, Ljava/util/List;->contains(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_8

    iget-object p0, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    invoke-interface {p0, p1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    :cond_8
    :goto_0
    return-void
.end method

.method private static buildRaw(Ljava/lang/String;Ljava/util/List;ZZ)Ljava/lang/String;
    .locals 3
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            "Ljava/util/List<",
            "Ljava/lang/Integer;",
            ">;ZZ)",
            "Ljava/lang/String;"
        }
    .end annotation

    .line 710
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0, p1}, Ljava/util/ArrayList;-><init>(Ljava/util/Collection;)V

    const/4 p1, 0x0

    if-eqz p2, :cond_2

    .line 713
    invoke-interface {v0}, Ljava/util/List;->size()I

    move-result p2

    add-int/lit8 p2, p2, -0x1

    :goto_0
    const/16 v1, 0x24

    if-ltz p2, :cond_1

    .line 715
    invoke-interface {v0, p2}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/lang/Integer;

    invoke-virtual {v2}, Ljava/lang/Integer;->intValue()I

    move-result v2

    add-int/lit8 v2, v2, 0x1

    if-lt v2, v1, :cond_0

    .line 716
    invoke-static {p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v1

    invoke-interface {v0, p2, v1}, Ljava/util/List;->set(ILjava/lang/Object;)Ljava/lang/Object;

    add-int/lit8 p2, p2, -0x1

    goto :goto_0

    :cond_0
    invoke-static {v2}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v2

    invoke-interface {v0, p2, v2}, Ljava/util/List;->set(ILjava/lang/Object;)Ljava/lang/Object;

    :cond_1
    if-gez p2, :cond_2

    .line 718
    new-instance p2, Ljava/math/BigInteger;

    invoke-direct {p2, p0, v1}, Ljava/math/BigInteger;-><init>(Ljava/lang/String;I)V

    sget-object p0, Ljava/math/BigInteger;->ONE:Ljava/math/BigInteger;

    invoke-virtual {p2, p0}, Ljava/math/BigInteger;->add(Ljava/math/BigInteger;)Ljava/math/BigInteger;

    move-result-object p0

    invoke-virtual {p0, v1}, Ljava/math/BigInteger;->toString(I)Ljava/lang/String;

    move-result-object p0

    .line 720
    :cond_2
    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2, p0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 721
    invoke-interface {v0}, Ljava/util/List;->size()I

    move-result p0

    add-int/lit8 p0, p0, -0x1

    if-eqz p3, :cond_3

    :goto_1
    if-ltz p0, :cond_3

    .line 723
    invoke-interface {v0, p0}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object p3

    check-cast p3, Ljava/lang/Integer;

    invoke-virtual {p3}, Ljava/lang/Integer;->intValue()I

    move-result p3

    if-nez p3, :cond_3

    add-int/lit8 p0, p0, -0x1

    goto :goto_1

    :cond_3
    if-ltz p0, :cond_4

    const/16 p3, 0x2e

    .line 726
    invoke-virtual {p2, p3}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    :goto_2
    if-gt p1, p0, :cond_4

    .line 727
    invoke-interface {v0, p1}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object p3

    check-cast p3, Ljava/lang/Integer;

    invoke-virtual {p3}, Ljava/lang/Integer;->intValue()I

    move-result p3

    const-string v1, "0123456789abcdefghijklmnopqrstuvwxyz"

    invoke-virtual {v1, p3}, Ljava/lang/String;->charAt(I)C

    move-result p3

    invoke-virtual {p2, p3}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    add-int/lit8 p1, p1, 0x1

    goto :goto_2

    .line 729
    :cond_4
    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private static cleanList(Ljava/util/List;Z)V
    .locals 7
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;Z)V"
        }
    .end annotation

    .line 173
    new-instance v0, Ljava/util/LinkedHashSet;

    invoke-direct {v0}, Ljava/util/LinkedHashSet;-><init>()V

    .line 174
    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :cond_0
    :goto_0
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_c

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/lang/String;

    if-nez v2, :cond_1

    goto :goto_0

    .line 176
    :cond_1
    invoke-virtual {v2}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v2

    :goto_1
    const-string v3, ")"

    .line 177
    invoke-virtual {v2, v3}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v3

    const/4 v4, 0x1

    const/4 v5, 0x0

    if-nez v3, :cond_b

    const-string v3, ","

    invoke-virtual {v2, v3}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_b

    const-string v3, ";"

    invoke-virtual {v2, v3}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_b

    const-string v3, "."

    invoke-virtual {v2, v3}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_2

    goto/16 :goto_3

    :cond_2
    const-string v3, "http"

    .line 178
    invoke-virtual {v2, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_3

    goto :goto_0

    :cond_3
    const-string v3, "video.twimg.com"

    .line 179
    invoke-virtual {v2, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_4

    goto :goto_0

    .line 180
    :cond_4
    sget-object v3, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v2, v3}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v3

    const-string v6, "init.mp4"

    .line 181
    invoke-virtual {v3, v6}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v6

    if-eqz v6, :cond_5

    goto :goto_0

    :cond_5
    const-string v6, ".m3u8"

    .line 182
    invoke-virtual {v3, v6}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v6

    if-nez v6, :cond_7

    const-string v6, "/pl/"

    invoke-virtual {v3, v6}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v6

    if-eqz v6, :cond_6

    goto :goto_2

    :cond_6
    move v4, v5

    :cond_7
    :goto_2
    if-eqz p1, :cond_8

    if-eqz v4, :cond_8

    goto :goto_0

    :cond_8
    if-nez p1, :cond_9

    if-nez v4, :cond_9

    goto :goto_0

    :cond_9
    if-nez p1, :cond_a

    const-string v4, "/mp4a/"

    .line 187
    invoke-virtual {v3, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_0

    const-string v4, "audio-"

    invoke-virtual {v3, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_0

    const-string v4, "/aud/"

    invoke-virtual {v3, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_0

    const-string v4, "audio."

    invoke-virtual {v3, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_0

    const-string v4, "/audio/"

    invoke-virtual {v3, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_a

    goto/16 :goto_0

    .line 188
    :cond_a
    invoke-virtual {v0, v2}, Ljava/util/LinkedHashSet;->add(Ljava/lang/Object;)Z

    goto/16 :goto_0

    .line 177
    :cond_b
    :goto_3
    invoke-virtual {v2}, Ljava/lang/String;->length()I

    move-result v3

    sub-int/2addr v3, v4

    invoke-virtual {v2, v5, v3}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v2

    goto/16 :goto_1

    .line 190
    :cond_c
    invoke-interface {p0}, Ljava/util/List;->clear()V

    invoke-interface {p0, v0}, Ljava/util/List;->addAll(Ljava/util/Collection;)Z

    return-void
.end method

.method private static collectJson(Ljava/lang/Object;Lsilong/gay/TwitterMediaResolver$Resolved;I)V
    .locals 3

    const-string v0, ""

    if-eqz p0, :cond_8

    const/16 v1, 0xe

    if-gt p2, v1, :cond_8

    .line 508
    iget-object v1, p1, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {v1}, Ljava/util/List;->size()I

    move-result v1

    iget-object v2, p1, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    invoke-interface {v2}, Ljava/util/List;->size()I

    move-result v2

    add-int/2addr v1, v2

    const/16 v2, 0x50

    if-le v1, v2, :cond_0

    goto/16 :goto_2

    .line 510
    :cond_0
    :try_start_0
    instance-of v1, p0, Ljava/lang/String;

    if-eqz v1, :cond_1

    .line 511
    check-cast p0, Ljava/lang/String;

    const-string p2, "video.twimg.com"

    .line 512
    invoke-virtual {p0, p2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p2

    if-eqz p2, :cond_8

    .line 513
    invoke-static {p1, p0}, Lsilong/gay/TwitterMediaResolver;->addMediaUrl(Lsilong/gay/TwitterMediaResolver$Resolved;Ljava/lang/String;)V

    goto/16 :goto_2

    .line 515
    :cond_1
    instance-of v1, p0, Lorg/json/JSONObject;

    if-eqz v1, :cond_7

    .line 516
    check-cast p0, Lorg/json/JSONObject;

    const-string v1, "thumbnail_url"

    .line 518
    invoke-virtual {p0, v1, v0}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 519
    invoke-static {v1}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_2

    const-string v1, "media_url_https"

    invoke-virtual {p0, v1, v0}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 520
    :cond_2
    invoke-static {v1}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_3

    const-string v1, "poster"

    invoke-virtual {p0, v1, v0}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 521
    :cond_3
    iget-object v2, p1, Lsilong/gay/TwitterMediaResolver$Resolved;->poster:Ljava/lang/String;

    invoke-static {v2}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_4

    invoke-static {v1}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_4

    const-string v2, "pbs.twimg.com"

    invoke-virtual {v1, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_4

    iput-object v1, p1, Lsilong/gay/TwitterMediaResolver$Resolved;->poster:Ljava/lang/String;

    .line 522
    :cond_4
    iget-object v1, p1, Lsilong/gay/TwitterMediaResolver$Resolved;->title:Ljava/lang/String;

    invoke-static {v1}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_6

    const-string v1, "full_text"

    .line 523
    invoke-virtual {p0, v1, v0}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 524
    invoke-static {v1}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_5

    const-string v1, "text"

    invoke-virtual {p0, v1, v0}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 525
    :cond_5
    invoke-static {v1}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_6

    invoke-virtual {v1}, Ljava/lang/String;->length()I

    move-result v0

    const/4 v2, 0x4

    if-le v0, v2, :cond_6

    iput-object v1, p1, Lsilong/gay/TwitterMediaResolver$Resolved;->title:Ljava/lang/String;

    .line 527
    :cond_6
    invoke-virtual {p0}, Lorg/json/JSONObject;->keys()Ljava/util/Iterator;

    move-result-object v0

    .line 528
    :goto_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_8

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/lang/String;

    invoke-virtual {p0, v1}, Lorg/json/JSONObject;->opt(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v1

    add-int/lit8 v2, p2, 0x1

    invoke-static {v1, p1, v2}, Lsilong/gay/TwitterMediaResolver;->collectJson(Ljava/lang/Object;Lsilong/gay/TwitterMediaResolver$Resolved;I)V

    goto :goto_0

    .line 529
    :cond_7
    instance-of v0, p0, Lorg/json/JSONArray;

    if-eqz v0, :cond_8

    .line 530
    check-cast p0, Lorg/json/JSONArray;

    const/4 v0, 0x0

    .line 531
    :goto_1
    invoke-virtual {p0}, Lorg/json/JSONArray;->length()I

    move-result v1

    if-ge v0, v1, :cond_8

    invoke-virtual {p0, v0}, Lorg/json/JSONArray;->opt(I)Ljava/lang/Object;

    move-result-object v1

    add-int/lit8 v2, p2, 0x1

    invoke-static {v1, p1, v2}, Lsilong/gay/TwitterMediaResolver;->collectJson(Ljava/lang/Object;Lsilong/gay/TwitterMediaResolver$Resolved;I)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    add-int/lit8 v0, v0, 0x1

    goto :goto_1

    :catchall_0
    :cond_8
    :goto_2
    return-void
.end method

.method private static cookieValue(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    .locals 3

    const-string v0, "(?:^|;\\s*)"

    .line 581
    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v1

    const-string v2, ""

    if-eqz v1, :cond_0

    return-object v2

    .line 583
    :cond_0
    :try_start_0
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {p1}, Ljava/util/regex/Pattern;->quote(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string v0, "=([^;]+)"

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object p1

    invoke-virtual {p1, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object p0

    .line 584
    invoke-virtual {p0}, Ljava/util/regex/Matcher;->find()Z

    move-result p1

    if-eqz p1, :cond_1

    const/4 p1, 0x1

    invoke-virtual {p0, p1}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v2
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :cond_1
    return-object v2
.end method

.method private static varargs cookiesForHosts([Ljava/lang/String;)Ljava/lang/String;
    .locals 6

    .line 567
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    .line 569
    :try_start_0
    invoke-static {}, Landroid/webkit/CookieManager;->getInstance()Landroid/webkit/CookieManager;

    move-result-object v1

    .line 570
    array-length v2, p0

    const/4 v3, 0x0

    :goto_0
    if-ge v3, v2, :cond_2

    aget-object v4, p0, v3

    .line 571
    invoke-virtual {v1, v4}, Landroid/webkit/CookieManager;->getCookie(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    .line 572
    invoke-static {v4}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_0

    goto :goto_1

    .line 573
    :cond_0
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->length()I

    move-result v5

    if-lez v5, :cond_1

    const-string v5, "; "

    invoke-virtual {v0, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 574
    :cond_1
    invoke-virtual {v0, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :goto_1
    add-int/lit8 v3, v3, 0x1

    goto :goto_0

    .line 577
    :catchall_0
    :cond_2
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private static copy(Lsilong/gay/TwitterMediaResolver$Resolved;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 3

    .line 151
    new-instance v0, Lsilong/gay/TwitterMediaResolver$Resolved;

    invoke-direct {v0}, Lsilong/gay/TwitterMediaResolver$Resolved;-><init>()V

    .line 152
    iget-object v1, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    iget-object v2, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {v1, v2}, Ljava/util/List;->addAll(Ljava/util/Collection;)Z

    iget-object v1, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    iget-object v2, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    invoke-interface {v1, v2}, Ljava/util/List;->addAll(Ljava/util/Collection;)Z

    iget-object v1, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->poster:Ljava/lang/String;

    iput-object v1, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->poster:Ljava/lang/String;

    iget-object v1, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->title:Ljava/lang/String;

    iput-object v1, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->title:Ljava/lang/String;

    iget-object p0, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->sourceSummary:Ljava/lang/String;

    iput-object p0, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->sourceSummary:Ljava/lang/String;

    return-object v0
.end method

.method private static enc(Ljava/lang/String;)Ljava/lang/String;
    .locals 1

    :try_start_0
    const-string v0, "UTF-8"

    .line 656
    invoke-static {p0, v0}, Ljava/net/URLEncoder;->encode(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    return-object p0
.end method

.method public static extractTweetId(Ljava/lang/String;)Ljava/lang/String;
    .locals 4

    const-string v0, ""

    if-nez p0, :cond_0

    return-object v0

    :cond_0
    :try_start_0
    sget-object v1, Lsilong/gay/TwitterMediaResolver;->STATUS_RE:Ljava/util/regex/Pattern;

    .line 98
    invoke-virtual {v1, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v1

    .line 99
    invoke-virtual {v1}, Ljava/util/regex/Matcher;->find()Z

    move-result v2

    const/4 v3, 0x1

    if-eqz v2, :cond_1

    invoke-virtual {v1, v3}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_1
    sget-object v1, Lsilong/gay/TwitterMediaResolver;->STATUS_RE2:Ljava/util/regex/Pattern;

    .line 100
    invoke-virtual {v1, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v1

    .line 101
    invoke-virtual {v1}, Ljava/util/regex/Matcher;->find()Z

    move-result v2

    if-eqz v2, :cond_2

    invoke-virtual {v1, v3}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_2
    const-string v1, "^[0-9]{5,25}$"

    .line 102
    invoke-virtual {p0, v1}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v1
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    if-eqz v1, :cond_3

    return-object p0

    :catchall_0
    :cond_3
    return-object v0
.end method

.method private static varargs firstString(Lorg/json/JSONObject;[Ljava/lang/String;)Ljava/lang/String;
    .locals 4

    .line 557
    array-length v0, p1

    const/4 v1, 0x0

    :goto_0
    const-string v2, ""

    if-ge v1, v0, :cond_1

    aget-object v3, p1, v1

    .line 558
    invoke-virtual {p0, v3, v2}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    .line 559
    invoke-static {v2}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_0

    return-object v2

    :cond_0
    add-int/lit8 v1, v1, 0x1

    goto :goto_0

    :cond_1
    return-object v2
.end method

.method private static fromCobalt(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 12

    const-string v0, "picker"

    const-string v1, "application/json"

    const-string v2, ""

    .line 370
    new-instance v3, Lsilong/gay/TwitterMediaResolver$Resolved;

    invoke-direct {v3}, Lsilong/gay/TwitterMediaResolver$Resolved;-><init>()V

    const-string v4, "https://co.eepy.today/"

    const-string v5, "https://cobalt-backend.canine.tools/"

    const-string v6, "https://api.cobalt.tools/"

    const-string v7, "https://cobalt-api.kwiatekmiki.com/"

    .line 371
    filled-new-array {v6, v7, v4, v5}, [Ljava/lang/String;

    move-result-object v4

    .line 377
    new-instance v5, Ljava/lang/StringBuilder;

    const-string v6, "{\"url\":\"https://x.com/i/status/"

    invoke-direct {v5, v6}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v5, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v5, "\",\"videoQuality\":\"2160\",\"filenameStyle\":\"basic\"}"

    invoke-virtual {p0, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    const/4 v5, 0x0

    move v6, v5

    :goto_0
    const/4 v7, 0x4

    if-ge v6, v7, :cond_9

    .line 378
    aget-object v7, v4, v6

    .line 380
    :try_start_0
    new-instance v8, Ljava/util/LinkedHashMap;

    invoke-direct {v8}, Ljava/util/LinkedHashMap;-><init>()V

    const-string v9, "Accept"

    .line 381
    invoke-interface {v8, v9, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v9, "Content-Type"

    .line 382
    invoke-interface {v8, v9, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v9, "User-Agent"

    const-string v10, "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    .line 383
    invoke-interface {v8, v9, v10}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v9, "POST"

    const-string v10, "UTF-8"

    .line 384
    invoke-virtual {p0, v10}, Ljava/lang/String;->getBytes(Ljava/lang/String;)[B

    move-result-object v10

    const/16 v11, 0x1068

    invoke-static {v7, v9, v10, v8, v11}, Lsilong/gay/TwitterMediaResolver;->httpText(Ljava/lang/String;Ljava/lang/String;[BLjava/util/Map;I)Ljava/lang/String;

    move-result-object v7

    .line 385
    invoke-static {v7}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v8

    if-nez v8, :cond_8

    invoke-virtual {v7}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v8

    const-string v9, "{"

    invoke-virtual {v8, v9}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v8

    if-nez v8, :cond_0

    goto/16 :goto_3

    .line 386
    :cond_0
    new-instance v8, Lorg/json/JSONObject;

    invoke-direct {v8, v7}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    const-string v7, "status"

    .line 387
    invoke-virtual {v8, v7, v2}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v7

    const-string v9, "url"

    .line 388
    invoke-virtual {v8, v9, v2}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v9

    .line 389
    invoke-static {v9}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v10

    if-eqz v10, :cond_1

    invoke-virtual {v8, v0}, Lorg/json/JSONObject;->optJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v10

    if-eqz v10, :cond_1

    .line 390
    invoke-virtual {v8, v0}, Lorg/json/JSONObject;->optJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v8

    const-string v10, "urls"

    invoke-virtual {v8, v10}, Lorg/json/JSONObject;->optJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v8

    if-eqz v8, :cond_1

    .line 391
    invoke-virtual {v8}, Lorg/json/JSONArray;->length()I

    move-result v10

    if-lez v10, :cond_1

    invoke-virtual {v8, v5, v2}, Lorg/json/JSONArray;->optString(ILjava/lang/String;)Ljava/lang/String;

    move-result-object v9

    .line 393
    :cond_1
    invoke-static {v9}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v8

    if-nez v8, :cond_8

    const-string v8, "http"

    invoke-virtual {v9, v8}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v8

    if-nez v8, :cond_2

    goto :goto_3

    :cond_2
    const-string v8, "error"

    .line 394
    invoke-virtual {v8, v7}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z

    move-result v8

    if-eqz v8, :cond_3

    goto :goto_3

    .line 395
    :cond_3
    sget-object v8, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v9, v8}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v8

    const-string v10, ".m3u8"

    .line 396
    invoke-virtual {v8, v10}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v10

    if-nez v10, :cond_6

    const-string v10, "/pl/"

    invoke-virtual {v8, v10}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v10

    if-eqz v10, :cond_4

    goto :goto_1

    :cond_4
    const-string v10, ".mp4"

    .line 397
    invoke-virtual {v8, v10}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v10

    if-nez v10, :cond_5

    const-string v10, "video.twimg.com"

    invoke-virtual {v8, v10}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v8

    if-nez v8, :cond_5

    const-string v8, "tunnel"

    invoke-virtual {v8, v7}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z

    move-result v8

    if-nez v8, :cond_5

    const-string v8, "redirect"

    invoke-virtual {v8, v7}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z

    move-result v7

    if-eqz v7, :cond_7

    :cond_5
    iget-object v7, v3, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {v7, v9}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_2

    .line 396
    :cond_6
    :goto_1
    iget-object v7, v3, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    invoke-interface {v7, v9}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 398
    :cond_7
    :goto_2
    invoke-virtual {v3}, Lsilong/gay/TwitterMediaResolver$Resolved;->isEmpty()Z

    move-result v7

    if-nez v7, :cond_8

    const-string v7, "cobalt"

    iput-object v7, v3, Lsilong/gay/TwitterMediaResolver$Resolved;->sourceSummary:Ljava/lang/String;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_4

    :catchall_0
    :cond_8
    :goto_3
    add-int/lit8 v6, v6, 0x1

    goto/16 :goto_0

    :cond_9
    :goto_4
    return-object v3
.end method

.method private static fromEmbed(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 7

    .line 424
    new-instance v0, Lsilong/gay/TwitterMediaResolver$Resolved;

    invoke-direct {v0}, Lsilong/gay/TwitterMediaResolver$Resolved;-><init>()V

    .line 425
    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "https://platform.twitter.com/embed/Tweet.html?id="

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, "&dnt=true&theme=light"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "https://platform.twitter.com/embed/index.html?tweetId="

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v2, "&dnt=true"

    invoke-virtual {p0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    filled-new-array {v1, p0}, [Ljava/lang/String;

    move-result-object p0

    const/4 v1, 0x0

    :goto_0
    const/4 v2, 0x2

    if-ge v1, v2, :cond_2

    .line 429
    aget-object v2, p0, v1

    .line 431
    :try_start_0
    new-instance v3, Ljava/util/LinkedHashMap;

    invoke-direct {v3}, Ljava/util/LinkedHashMap;-><init>()V

    const-string v4, "User-Agent"

    const-string v5, "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    .line 432
    invoke-interface {v3, v4, v5}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v4, "Accept"

    const-string v5, "text/html,application/xhtml+xml,*/*;q=0.8"

    .line 433
    invoke-interface {v3, v4, v5}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v4, "GET"

    const/4 v5, 0x0

    const/16 v6, 0x157c

    .line 434
    invoke-static {v2, v4, v5, v3, v6}, Lsilong/gay/TwitterMediaResolver;->httpText(Ljava/lang/String;Ljava/lang/String;[BLjava/util/Map;I)Ljava/lang/String;

    move-result-object v2

    .line 435
    invoke-static {v2}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_0

    goto :goto_1

    .line 436
    :cond_0
    invoke-static {v2}, Lsilong/gay/TwitterMediaResolver;->parsePayload(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object v2

    invoke-virtual {v0, v2}, Lsilong/gay/TwitterMediaResolver$Resolved;->addAll(Lsilong/gay/TwitterMediaResolver$Resolved;)V

    .line 437
    invoke-virtual {v0}, Lsilong/gay/TwitterMediaResolver$Resolved;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_1

    const-string v2, "embed"

    iput-object v2, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->sourceSummary:Ljava/lang/String;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_2

    :catchall_0
    :cond_1
    :goto_1
    add-int/lit8 v1, v1, 0x1

    goto :goto_0

    :cond_2
    :goto_2
    return-object v0
.end method

.method private static fromFx(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 7

    .line 293
    new-instance v0, Lsilong/gay/TwitterMediaResolver$Resolved;

    invoke-direct {v0}, Lsilong/gay/TwitterMediaResolver$Resolved;-><init>()V

    .line 294
    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "https://api.fxtwitter.com/status/"

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "https://api.fixupx.com/status/"

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    new-instance v3, Ljava/lang/StringBuilder;

    const-string v4, "https://api.fixvx.com/status/"

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    filled-new-array {v1, v2, p0}, [Ljava/lang/String;

    move-result-object p0

    const/4 v1, 0x0

    :goto_0
    const/4 v2, 0x3

    if-ge v1, v2, :cond_2

    .line 295
    aget-object v2, p0, v1

    .line 297
    :try_start_0
    new-instance v3, Ljava/util/LinkedHashMap;

    invoke-direct {v3}, Ljava/util/LinkedHashMap;-><init>()V

    const-string v4, "Accept"

    const-string v5, "application/json"

    .line 298
    invoke-interface {v3, v4, v5}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v4, "User-Agent"

    const-string v5, "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    .line 299
    invoke-interface {v3, v4, v5}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v4, "GET"

    const/4 v5, 0x0

    const/16 v6, 0x157c

    .line 300
    invoke-static {v2, v4, v5, v3, v6}, Lsilong/gay/TwitterMediaResolver;->httpText(Ljava/lang/String;Ljava/lang/String;[BLjava/util/Map;I)Ljava/lang/String;

    move-result-object v2

    .line 301
    invoke-static {v2}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_0

    goto :goto_1

    .line 302
    :cond_0
    invoke-static {v2}, Lsilong/gay/TwitterMediaResolver;->parsePayload(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object v2

    invoke-virtual {v0, v2}, Lsilong/gay/TwitterMediaResolver$Resolved;->addAll(Lsilong/gay/TwitterMediaResolver$Resolved;)V

    .line 303
    invoke-virtual {v0}, Lsilong/gay/TwitterMediaResolver$Resolved;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_1

    const-string v2, "fxtwitter"

    iput-object v2, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->sourceSummary:Ljava/lang/String;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_2

    :catchall_0
    :cond_1
    :goto_1
    add-int/lit8 v1, v1, 0x1

    goto :goto_0

    :cond_2
    :goto_2
    return-object v0
.end method

.method private static fromGraphQL(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 17

    move-object/from16 v0, p0

    move-object/from16 v1, p1

    const-string v2, "GET"

    const-string v3, "&fieldToggles="

    const-string v4, "&features="

    const-string v5, "https://x.com"

    const-string v6, "https://api.x.com/graphql/4Siu98E55GquhG52zHdY5w/TweetDetail?variables="

    const-string v7, "{\"focalTweetId\":\""

    const-string v8, "https://x.com/i/api/graphql/2ICDjqPd81tulZcYrtpTuQ/TweetResultByRestId?variables="

    const-string v9, "{\"tweetId\":\""

    .line 225
    new-instance v10, Lsilong/gay/TwitterMediaResolver$Resolved;

    invoke-direct {v10}, Lsilong/gay/TwitterMediaResolver$Resolved;-><init>()V

    const/4 v11, 0x2

    :try_start_0
    new-array v11, v11, [Ljava/lang/String;

    const/4 v12, 0x0

    aput-object v5, v11, v12

    const-string v13, "https://twitter.com"

    const/4 v14, 0x1

    aput-object v13, v11, v14

    .line 227
    invoke-static {v11}, Lsilong/gay/TwitterMediaResolver;->cookiesForHosts([Ljava/lang/String;)Ljava/lang/String;

    move-result-object v11

    const-string v13, "ct0"

    .line 228
    invoke-static {v11, v13}, Lsilong/gay/TwitterMediaResolver;->cookieValue(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v13

    const-string v15, "auth_token="

    .line 229
    invoke-virtual {v11, v15}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v15

    if-eqz v15, :cond_0

    invoke-virtual {v11}, Ljava/lang/String;->isEmpty()Z

    move-result v15

    if-nez v15, :cond_0

    move v12, v14

    :cond_0
    if-eqz v12, :cond_1

    const-string v14, ""

    goto :goto_0

    .line 230
    :cond_1
    invoke-static {}, Lsilong/gay/TwitterMediaResolver;->guestToken()Ljava/lang/String;

    move-result-object v14

    .line 233
    :goto_0
    new-instance v15, Ljava/lang/StringBuilder;

    invoke-direct {v15, v9}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v15, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v9

    const-string v15, "\",\"withCommunity\":false,\"includePromotedContent\":false,\"withVoice\":false}"

    invoke-virtual {v9, v15}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v9

    invoke-virtual {v9}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v9

    const-string v15, "{\"creator_subscriptions_tweet_preview_api_enabled\":true,\"tweetypie_unmention_optimization_enabled\":true,\"responsive_web_edit_tweet_api_enabled\":true,\"graphql_is_translatable_rweb_tweet_is_translatable_enabled\":true,\"view_counts_everywhere_api_enabled\":true,\"longform_notetweets_consumption_enabled\":true,\"responsive_web_twitter_article_tweet_consumption_enabled\":false,\"tweet_awards_web_tipping_enabled\":false,\"freedom_of_speech_not_reach_fetch_enabled\":true,\"standardized_nudges_misinfo\":true,\"tweet_with_visibility_results_prefer_gql_limited_actions_policy_enabled\":true,\"longform_notetweets_rich_text_read_enabled\":true,\"longform_notetweets_inline_media_enabled\":true,\"responsive_web_graphql_exclude_directive_enabled\":true,\"verified_phone_label_enabled\":false,\"responsive_web_media_download_video_enabled\":false,\"responsive_web_graphql_skip_user_profile_image_extensions_enabled\":false,\"responsive_web_graphql_timeline_navigation_enabled\":true,\"responsive_web_enhance_cards_enabled\":false}"

    move-object/from16 v16, v6

    .line 245
    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6, v8}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {v9}, Lsilong/gay/TwitterMediaResolver;->enc(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v8

    invoke-virtual {v6, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v6

    invoke-virtual {v6, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v6

    invoke-static {v15}, Lsilong/gay/TwitterMediaResolver;->enc(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v8

    invoke-virtual {v6, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v6

    invoke-virtual {v6, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v6

    const-string v8, "{\"withArticleRichContentState\":false}"

    .line 246
    invoke-static {v8}, Lsilong/gay/TwitterMediaResolver;->enc(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v8

    invoke-virtual {v6, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v6

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v6

    .line 247
    new-instance v8, Ljava/util/LinkedHashMap;

    invoke-direct {v8}, Ljava/util/LinkedHashMap;-><init>()V

    const-string v9, "Authorization"

    const-string v15, "Bearer AAAAAAAAAAAAAAAAAAAAANRILgAAAAAAnNwIzUejRCOuH5E6I8xnZz4puTs%3D1Zv7ttfk8LF81IUq16cHjhLTvJu4FA33AGWWjCpTnA"

    .line 248
    invoke-interface {v8, v9, v15}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v9, "Accept"

    const-string v15, "application/json, text/plain, */*"

    .line 249
    invoke-interface {v8, v9, v15}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v9, "x-twitter-auth-type"

    if-eqz v12, :cond_2

    const-string v15, "OAuth2Session"

    goto :goto_1

    :cond_2
    const-string v15, "OAuth2Guest"

    .line 250
    :goto_1
    invoke-interface {v8, v9, v15}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v9, "x-twitter-client-language"

    const-string v15, "en"

    .line 251
    invoke-interface {v8, v9, v15}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v9, "x-twitter-active-user"

    const-string v15, "yes"

    .line 252
    invoke-interface {v8, v9, v15}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v9, "Origin"

    .line 253
    invoke-interface {v8, v9, v5}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v5, "Referer"

    if-eqz v1, :cond_3

    const-string v9, "http"

    .line 254
    invoke-virtual {v1, v9}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v9

    if-eqz v9, :cond_3

    goto :goto_2

    :cond_3
    const-string v1, "https://x.com/"

    :goto_2
    invoke-interface {v8, v5, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    if-eqz v12, :cond_5

    .line 256
    invoke-virtual {v11}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-nez v1, :cond_4

    const-string v1, "Cookie"

    invoke-interface {v8, v1, v11}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 257
    :cond_4
    invoke-static {v13}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_6

    const-string v1, "x-csrf-token"

    invoke-interface {v8, v1, v13}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_3

    .line 258
    :cond_5
    invoke-static {v14}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_6

    const-string v1, "x-guest-token"

    .line 259
    invoke-interface {v8, v1, v14}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_6
    :goto_3
    const/16 v1, 0x1d4c

    const/4 v5, 0x0

    .line 261
    invoke-static {v6, v2, v5, v8, v1}, Lsilong/gay/TwitterMediaResolver;->httpText(Ljava/lang/String;Ljava/lang/String;[BLjava/util/Map;I)Ljava/lang/String;

    move-result-object v1

    .line 262
    invoke-static {v1}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v6

    const/16 v9, 0x64

    if-nez v6, :cond_7

    invoke-virtual {v1}, Ljava/lang/String;->length()I

    move-result v6

    if-le v6, v9, :cond_7

    .line 263
    invoke-static {v1}, Lsilong/gay/TwitterMediaResolver;->parsePayload(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object v1

    invoke-virtual {v10, v1}, Lsilong/gay/TwitterMediaResolver$Resolved;->addAll(Lsilong/gay/TwitterMediaResolver$Resolved;)V

    .line 264
    invoke-virtual {v10}, Lsilong/gay/TwitterMediaResolver$Resolved;->isEmpty()Z

    move-result v1

    if-nez v1, :cond_7

    const-string v0, "graphql"

    iput-object v0, v10, Lsilong/gay/TwitterMediaResolver$Resolved;->sourceSummary:Ljava/lang/String;

    return-object v10

    :cond_7
    const-string v1, "{\"rweb_video_screen_enabled\":false,\"profile_label_improvements_pcf_label_in_profile\":false,\"responsive_web_graphql_timeline_navigation_enabled\":true,\"verified_phone_label_enabled\":false,\"creator_subscriptions_tweet_preview_api_enabled\":true,\"responsive_web_graphql_skip_user_profile_image_extensions_enabled\":false,\"responsive_web_graphql_exclude_directive_enabled\":true,\"tweetypie_unmention_optimization_enabled\":true,\"responsive_web_edit_tweet_api_enabled\":true,\"graphql_is_translatable_rweb_tweet_is_translatable_enabled\":true,\"view_counts_everywhere_api_enabled\":true,\"longform_notetweets_consumption_enabled\":true,\"responsive_web_twitter_article_tweet_consumption_enabled\":false,\"tweet_awards_web_tipping_enabled\":false,\"freedom_of_speech_not_reach_fetch_enabled\":true,\"standardized_nudges_misinfo\":true,\"tweet_with_visibility_results_prefer_gql_limited_actions_policy_enabled\":true,\"longform_notetweets_rich_text_read_enabled\":true,\"longform_notetweets_inline_media_enabled\":true,\"responsive_web_enhance_cards_enabled\":false,\"responsive_web_media_download_video_enabled\":false}"

    .line 278
    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6, v7}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v6, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v6, "\",\"with_rux_injections\":false,\"rankingMode\":\"Relevance\",\"includePromotedContent\":true,\"withCommunity\":true,\"withQuickPromoteEligibilityTweetFields\":true,\"withBirdwatchNotes\":true,\"withVoice\":true}"

    invoke-virtual {v0, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 281
    new-instance v6, Ljava/lang/StringBuilder;

    move-object/from16 v7, v16

    invoke-direct {v6, v7}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {v0}, Lsilong/gay/TwitterMediaResolver;->enc(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v6, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    .line 282
    invoke-static {v1}, Lsilong/gay/TwitterMediaResolver;->enc(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v1, "{\"withArticleRichContentState\":false,\"withArticlePlainText\":false}"

    invoke-static {v1}, Lsilong/gay/TwitterMediaResolver;->enc(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    const/16 v1, 0x1964

    .line 283
    invoke-static {v0, v2, v5, v8, v1}, Lsilong/gay/TwitterMediaResolver;->httpText(Ljava/lang/String;Ljava/lang/String;[BLjava/util/Map;I)Ljava/lang/String;

    move-result-object v0

    .line 284
    invoke-static {v0}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_8

    invoke-virtual {v0}, Ljava/lang/String;->length()I

    move-result v1

    if-le v1, v9, :cond_8

    .line 285
    invoke-static {v0}, Lsilong/gay/TwitterMediaResolver;->parsePayload(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object v0

    invoke-virtual {v10, v0}, Lsilong/gay/TwitterMediaResolver$Resolved;->addAll(Lsilong/gay/TwitterMediaResolver$Resolved;)V

    .line 286
    invoke-virtual {v10}, Lsilong/gay/TwitterMediaResolver$Resolved;->isEmpty()Z

    move-result v0

    if-nez v0, :cond_8

    const-string v0, "graphql-detail"

    iput-object v0, v10, Lsilong/gay/TwitterMediaResolver$Resolved;->sourceSummary:Ljava/lang/String;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :cond_8
    return-object v10
.end method

.method private static fromPageHtml(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 8

    .line 444
    new-instance v0, Lsilong/gay/TwitterMediaResolver$Resolved;

    invoke-direct {v0}, Lsilong/gay/TwitterMediaResolver$Resolved;-><init>()V

    const-string v1, "https://x.com"

    const-string v2, "https://twitter.com"

    .line 445
    filled-new-array {v1, v2}, [Ljava/lang/String;

    move-result-object v1

    invoke-static {v1}, Lsilong/gay/TwitterMediaResolver;->cookiesForHosts([Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    const/4 v2, 0x2

    new-array v3, v2, [Ljava/lang/String;

    const-string v4, "https://x.com/i/status/"

    if-eqz p1, :cond_0

    const-string v5, "http"

    .line 447
    invoke-virtual {p1, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_0

    invoke-static {p1}, Lsilong/gay/TwitterMediaResolver;->isTwitterUrl(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_0

    goto :goto_0

    :cond_0
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    :goto_0
    const/4 v5, 0x0

    aput-object p1, v3, v5

    .line 448
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    const/4 p1, 0x1

    aput-object p0, v3, p1

    :goto_1
    if-ge v5, v2, :cond_4

    .line 449
    aget-object p0, v3, v5

    .line 451
    :try_start_0
    new-instance p1, Ljava/util/LinkedHashMap;

    invoke-direct {p1}, Ljava/util/LinkedHashMap;-><init>()V

    const-string v4, "User-Agent"

    const-string v6, "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    .line 452
    invoke-interface {p1, v4, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v4, "Accept"

    const-string v6, "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8"

    .line 453
    invoke-interface {p1, v4, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 454
    invoke-static {v1}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_1

    const-string v4, "Cookie"

    invoke-interface {p1, v4, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_1
    const-string v4, "GET"

    const/4 v6, 0x0

    const/16 v7, 0x1964

    .line 455
    invoke-static {p0, v4, v6, p1, v7}, Lsilong/gay/TwitterMediaResolver;->httpText(Ljava/lang/String;Ljava/lang/String;[BLjava/util/Map;I)Ljava/lang/String;

    move-result-object p0

    .line 456
    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_2

    goto :goto_2

    .line 457
    :cond_2
    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->parsePayload(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object p0

    invoke-virtual {v0, p0}, Lsilong/gay/TwitterMediaResolver$Resolved;->addAll(Lsilong/gay/TwitterMediaResolver$Resolved;)V

    .line 458
    invoke-virtual {v0}, Lsilong/gay/TwitterMediaResolver$Resolved;->isEmpty()Z

    move-result p0

    if-nez p0, :cond_3

    const-string p0, "page-html"

    iput-object p0, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->sourceSummary:Ljava/lang/String;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_3

    :catchall_0
    :cond_3
    :goto_2
    add-int/lit8 v5, v5, 0x1

    goto :goto_1

    :cond_4
    :goto_3
    return-object v0
.end method

.method private static fromSyndication(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 7

    .line 405
    new-instance v0, Lsilong/gay/TwitterMediaResolver$Resolved;

    invoke-direct {v0}, Lsilong/gay/TwitterMediaResolver$Resolved;-><init>()V

    .line 406
    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->syndicationToken(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 407
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "https://cdn.syndication.twimg.com/tweet-result?id="

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v2, "&lang=en"

    invoke-virtual {p0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-static {v1}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_0

    const-string v1, ""

    goto :goto_0

    :cond_0
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "&token="

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    :goto_0
    invoke-virtual {p0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    const-string v1, "Googlebot"

    const-string v2, "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    .line 408
    filled-new-array {v1, v2}, [Ljava/lang/String;

    move-result-object v1

    const/4 v2, 0x0

    :goto_1
    const/4 v3, 0x2

    if-ge v2, v3, :cond_3

    .line 409
    aget-object v3, v1, v2

    .line 411
    :try_start_0
    new-instance v4, Ljava/util/LinkedHashMap;

    invoke-direct {v4}, Ljava/util/LinkedHashMap;-><init>()V

    const-string v5, "User-Agent"

    .line 412
    invoke-interface {v4, v5, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v3, "Accept"

    const-string v5, "application/json, text/plain, */*"

    .line 413
    invoke-interface {v4, v3, v5}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v3, "GET"

    const/4 v5, 0x0

    const/16 v6, 0x157c

    .line 414
    invoke-static {p0, v3, v5, v4, v6}, Lsilong/gay/TwitterMediaResolver;->httpText(Ljava/lang/String;Ljava/lang/String;[BLjava/util/Map;I)Ljava/lang/String;

    move-result-object v3

    .line 415
    invoke-static {v3}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_2

    const-string v4, "<"

    invoke-virtual {v3, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_1

    goto :goto_2

    .line 416
    :cond_1
    invoke-static {v3}, Lsilong/gay/TwitterMediaResolver;->parsePayload(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object v3

    invoke-virtual {v0, v3}, Lsilong/gay/TwitterMediaResolver$Resolved;->addAll(Lsilong/gay/TwitterMediaResolver$Resolved;)V

    .line 417
    invoke-virtual {v0}, Lsilong/gay/TwitterMediaResolver$Resolved;->isEmpty()Z

    move-result v3

    if-nez v3, :cond_2

    const-string v3, "syndication"

    iput-object v3, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->sourceSummary:Ljava/lang/String;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_3

    :catchall_0
    :cond_2
    :goto_2
    add-int/lit8 v2, v2, 0x1

    goto :goto_1

    :cond_3
    :goto_3
    return-object v0
.end method

.method private static fromTwitterXZ(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 5

    const-string v0, "https://twitterxz.com/parse?url="

    const-string v1, "https://x.com/any/status/"

    .line 331
    new-instance v2, Lsilong/gay/TwitterMediaResolver$Resolved;

    invoke-direct {v2}, Lsilong/gay/TwitterMediaResolver$Resolved;-><init>()V

    .line 333
    :try_start_0
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 334
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const-string v0, "UTF-8"

    invoke-static {p0, v0}, Ljava/net/URLEncoder;->encode(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 335
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    const-string v1, "Accept"

    const-string v3, "text/html,application/xhtml+xml,*/*;q=0.8"

    .line 336
    invoke-interface {v0, v1, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v1, "Accept-Language"

    const-string v3, "zh-CN,zh;q=0.9,en;q=0.7"

    .line 337
    invoke-interface {v0, v1, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v1, "User-Agent"

    const-string v3, "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    .line 338
    invoke-interface {v0, v1, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v1, "GET"

    const/4 v3, 0x0

    const/16 v4, 0x1d4c

    .line 339
    invoke-static {p0, v1, v3, v0, v4}, Lsilong/gay/TwitterMediaResolver;->httpText(Ljava/lang/String;Ljava/lang/String;[BLjava/util/Map;I)Ljava/lang/String;

    move-result-object p0

    .line 340
    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    return-object v2

    .line 341
    :cond_0
    invoke-static {p0}, Lsilong/gay/GenericMediaResolver;->unescape(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    .line 342
    new-instance v0, Ljava/util/LinkedHashSet;

    invoke-direct {v0}, Ljava/util/LinkedHashSet;-><init>()V

    const-string v1, "https?://video\\.twimg\\.com/[^\"\'\\\\\\s<>]+?\\.(?:mp4|m3u8)(?:\\?[^\"\'\\\\\\s<>]*)?"

    .line 343
    invoke-static {v1}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v1

    invoke-virtual {v1, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v1

    .line 344
    :goto_0
    invoke-virtual {v1}, Ljava/util/regex/Matcher;->find()Z

    move-result v3

    if-eqz v3, :cond_2

    .line 345
    invoke-virtual {v1}, Ljava/util/regex/Matcher;->group()Ljava/lang/String;

    move-result-object v3

    const-string v4, "init.mp4"

    .line 346
    invoke-virtual {v3, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-eqz v4, :cond_1

    goto :goto_0

    .line 347
    :cond_1
    invoke-virtual {v0, v3}, Ljava/util/LinkedHashSet;->add(Ljava/lang/Object;)Z

    goto :goto_0

    .line 349
    :cond_2
    invoke-virtual {v0}, Ljava/util/LinkedHashSet;->isEmpty()Z

    move-result v1

    if-eqz v1, :cond_3

    return-object v2

    .line 350
    :cond_3
    invoke-virtual {v0}, Ljava/util/LinkedHashSet;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :goto_1
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_5

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/lang/String;

    .line 351
    sget-object v3, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v1, v3}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v3

    const-string v4, ".m3u8"

    invoke-virtual {v3, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_4

    iget-object v3, v2, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    :goto_2
    invoke-interface {v3, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_1

    :cond_4
    iget-object v3, v2, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_1

    goto :goto_2

    :cond_5
    :try_start_1
    const-string v0, "https?://pbs\\.twimg\\.com/(?:media|amplify_video_thumb|ext_tw_video_thumb)/[^\"\'\\\\\\s<>]+"

    .line 355
    invoke-static {v0}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v0

    invoke-virtual {v0, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v0

    .line 356
    invoke-virtual {v0}, Ljava/util/regex/Matcher;->find()Z

    move-result v1

    if-eqz v1, :cond_6

    invoke-virtual {v0}, Ljava/util/regex/Matcher;->group()Ljava/lang/String;

    move-result-object v0

    iput-object v0, v2, Lsilong/gay/TwitterMediaResolver$Resolved;->poster:Ljava/lang/String;

    :cond_6
    const-string v0, "<title>([^<]{4,120})</title>"

    .line 357
    invoke-static {v0}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v0

    invoke-virtual {v0, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object p0

    .line 358
    invoke-virtual {p0}, Ljava/util/regex/Matcher;->find()Z

    move-result v0

    if-eqz v0, :cond_7

    const/4 v0, 0x1

    .line 359
    invoke-virtual {p0, v0}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    const-string v0, "Twitter"

    .line 360
    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_7

    const-string v0, "\u63a8\u7279"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_7

    iput-object p0, v2, Lsilong/gay/TwitterMediaResolver$Resolved;->title:Ljava/lang/String;
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    .line 363
    :catchall_0
    :cond_7
    :try_start_2
    invoke-virtual {v2}, Lsilong/gay/TwitterMediaResolver$Resolved;->isEmpty()Z

    move-result p0

    if-nez p0, :cond_8

    const-string p0, "twitterxz"

    iput-object p0, v2, Lsilong/gay/TwitterMediaResolver$Resolved;->sourceSummary:Ljava/lang/String;
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    :catchall_1
    :cond_8
    return-object v2
.end method

.method private static fromVx(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 7

    .line 310
    new-instance v0, Lsilong/gay/TwitterMediaResolver$Resolved;

    invoke-direct {v0}, Lsilong/gay/TwitterMediaResolver$Resolved;-><init>()V

    .line 311
    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "https://api.vxtwitter.com/Twitter/status/"

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "https://api.vxtwitter.com/status/"

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    filled-new-array {v1, p0}, [Ljava/lang/String;

    move-result-object p0

    const/4 v1, 0x0

    :goto_0
    const/4 v2, 0x2

    if-ge v1, v2, :cond_2

    .line 312
    aget-object v2, p0, v1

    .line 314
    :try_start_0
    new-instance v3, Ljava/util/LinkedHashMap;

    invoke-direct {v3}, Ljava/util/LinkedHashMap;-><init>()V

    const-string v4, "Accept"

    const-string v5, "application/json"

    .line 315
    invoke-interface {v3, v4, v5}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v4, "User-Agent"

    const-string v5, "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    .line 316
    invoke-interface {v3, v4, v5}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v4, "GET"

    const/4 v5, 0x0

    const/16 v6, 0x1194

    .line 317
    invoke-static {v2, v4, v5, v3, v6}, Lsilong/gay/TwitterMediaResolver;->httpText(Ljava/lang/String;Ljava/lang/String;[BLjava/util/Map;I)Ljava/lang/String;

    move-result-object v2

    .line 318
    invoke-static {v2}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_0

    goto :goto_1

    .line 319
    :cond_0
    invoke-static {v2}, Lsilong/gay/TwitterMediaResolver;->parsePayload(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object v2

    invoke-virtual {v0, v2}, Lsilong/gay/TwitterMediaResolver$Resolved;->addAll(Lsilong/gay/TwitterMediaResolver$Resolved;)V

    .line 320
    invoke-virtual {v0}, Lsilong/gay/TwitterMediaResolver$Resolved;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_1

    const-string v2, "vxtwitter"

    iput-object v2, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->sourceSummary:Ljava/lang/String;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_2

    :catchall_0
    :cond_1
    :goto_1
    add-int/lit8 v1, v1, 0x1

    goto :goto_0

    :cond_2
    :goto_2
    return-object v0
.end method

.method private static declared-synchronized guestToken()Ljava/lang/String;
    .locals 12

    const-class v0, Lsilong/gay/TwitterMediaResolver;

    monitor-enter v0

    .line 589
    :try_start_0
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v1

    sget-object v3, Lsilong/gay/TwitterMediaResolver;->guestToken:Ljava/lang/String;

    .line 590
    invoke-static {v3}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_0

    sget-wide v3, Lsilong/gay/TwitterMediaResolver;->guestTokenAt:J

    sub-long v3, v1, v3

    const-wide/32 v5, 0xdbba0

    cmp-long v3, v3, v5

    if-gez v3, :cond_0

    sget-object v1, Lsilong/gay/TwitterMediaResolver;->guestToken:Ljava/lang/String;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_2

    monitor-exit v0

    return-object v1

    :cond_0
    const/4 v3, 0x2

    :try_start_1
    new-array v4, v3, [Ljava/lang/String;

    const-string v5, "https://api.x.com/1.1/guest/activate.json"

    const/4 v6, 0x0

    aput-object v5, v4, v6

    const-string v5, "https://api.twitter.com/1.1/guest/activate.json"

    const/4 v7, 0x1

    aput-object v5, v4, v7

    move v5, v6

    :goto_0
    if-ge v5, v3, :cond_3

    .line 592
    aget-object v7, v4, v5
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_2

    .line 594
    :try_start_2
    new-instance v8, Ljava/util/LinkedHashMap;

    invoke-direct {v8}, Ljava/util/LinkedHashMap;-><init>()V

    const-string v9, "Authorization"

    const-string v10, "Bearer AAAAAAAAAAAAAAAAAAAAANRILgAAAAAAnNwIzUejRCOuH5E6I8xnZz4puTs%3D1Zv7ttfk8LF81IUq16cHjhLTvJu4FA33AGWWjCpTnA"

    .line 595
    invoke-interface {v8, v9, v10}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v9, "User-Agent"

    const-string v10, "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    .line 596
    invoke-interface {v8, v9, v10}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v9, "Accept"

    const-string v10, "application/json"

    .line 597
    invoke-interface {v8, v9, v10}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v9, "POST"

    new-array v10, v6, [B

    const/16 v11, 0x1388

    .line 598
    invoke-static {v7, v9, v10, v8, v11}, Lsilong/gay/TwitterMediaResolver;->httpText(Ljava/lang/String;Ljava/lang/String;[BLjava/util/Map;I)Ljava/lang/String;

    move-result-object v7

    .line 599
    invoke-static {v7}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v8

    if-eqz v8, :cond_1

    goto :goto_1

    .line 600
    :cond_1
    new-instance v8, Lorg/json/JSONObject;

    invoke-direct {v8, v7}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    const-string v7, "guest_token"

    const-string v9, ""

    .line 601
    invoke-virtual {v8, v7, v9}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v7

    .line 602
    invoke-static {v7}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v8

    if-nez v8, :cond_2

    sput-object v7, Lsilong/gay/TwitterMediaResolver;->guestToken:Ljava/lang/String;

    sput-wide v1, Lsilong/gay/TwitterMediaResolver;->guestTokenAt:J
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    .line 604
    :try_start_3
    invoke-static {}, Landroid/webkit/CookieManager;->getInstance()Landroid/webkit/CookieManager;

    move-result-object v1

    const-string v2, "https://x.com"

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "guest_id=v1%3A"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v1, v2, v3}, Landroid/webkit/CookieManager;->setCookie(Ljava/lang/String;Ljava/lang/String;)V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    .line 605
    :catchall_0
    monitor-exit v0

    return-object v7

    :catchall_1
    :cond_2
    :goto_1
    add-int/lit8 v5, v5, 0x1

    goto :goto_0

    :cond_3
    :try_start_4
    const-string v1, ""
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_2

    .line 609
    monitor-exit v0

    return-object v1

    :catchall_2
    move-exception v1

    monitor-exit v0

    throw v1
.end method

.method private static httpText(Ljava/lang/String;Ljava/lang/String;[BLjava/util/Map;I)Ljava/lang/String;
    .locals 8
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            "[B",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            ">;I)",
            "Ljava/lang/String;"
        }
    .end annotation

    const-string v0, ""

    const/4 v1, 0x0

    .line 616
    :try_start_0
    new-instance v2, Ljava/net/URL;

    invoke-direct {v2, p0}, Ljava/net/URL;-><init>(Ljava/lang/String;)V

    .line 618
    invoke-static {}, Lsilong/gay/TempoRuntime;->httpProxy()Ljava/net/Proxy;

    move-result-object p0

    if-eqz p0, :cond_0

    .line 619
    invoke-virtual {v2, p0}, Ljava/net/URL;->openConnection(Ljava/net/Proxy;)Ljava/net/URLConnection;

    move-result-object p0

    goto :goto_0

    :cond_0
    invoke-virtual {v2}, Ljava/net/URL;->openConnection()Ljava/net/URLConnection;

    move-result-object p0

    .line 620
    :goto_0
    instance-of v2, p0, Ljava/net/HttpURLConnection;

    if-nez v2, :cond_1

    return-object v0

    .line 621
    :cond_1
    check-cast p0, Ljava/net/HttpURLConnection;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_8

    const/4 v2, 0x1

    .line 622
    :try_start_1
    invoke-virtual {p0, v2}, Ljava/net/HttpURLConnection;->setInstanceFollowRedirects(Z)V

    const/16 v3, 0x1964

    .line 623
    invoke-static {v3, p4}, Ljava/lang/Math;->min(II)I

    move-result v3

    invoke-virtual {p0, v3}, Ljava/net/HttpURLConnection;->setConnectTimeout(I)V

    .line 624
    invoke-virtual {p0, p4}, Ljava/net/HttpURLConnection;->setReadTimeout(I)V

    if-nez p1, :cond_2

    const-string p4, "GET"

    goto :goto_1

    :cond_2
    move-object p4, p1

    .line 625
    :goto_1
    invoke-virtual {p0, p4}, Ljava/net/HttpURLConnection;->setRequestMethod(Ljava/lang/String;)V

    const-string p4, "Accept-Language"

    const-string v3, "zh-CN,zh;q=0.9,en;q=0.8"

    .line 626
    invoke-virtual {p0, p4, v3}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    const-string p4, "Accept-Encoding"

    const-string v3, "identity"

    .line 627
    invoke-virtual {p0, p4, v3}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_9

    const-string p4, "User-Agent"

    const/4 v3, 0x0

    if-eqz p3, :cond_6

    .line 629
    :try_start_2
    invoke-interface {p3}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object p3

    invoke-interface {p3}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object p3

    move v4, v3

    :catchall_0
    :cond_3
    :goto_2
    invoke-interface {p3}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_5

    invoke-interface {p3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Ljava/util/Map$Entry;

    .line 630
    invoke-interface {v5}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v6

    check-cast v6, Ljava/lang/String;

    invoke-static {v6}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v6

    if-nez v6, :cond_3

    invoke-interface {v5}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v6
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_9

    if-nez v6, :cond_4

    goto :goto_2

    .line 631
    :cond_4
    :try_start_3
    invoke-interface {v5}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v6

    check-cast v6, Ljava/lang/String;

    invoke-interface {v5}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v7

    check-cast v7, Ljava/lang/String;

    invoke-virtual {p0, v6, v7}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    invoke-interface {v5}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Ljava/lang/String;

    invoke-virtual {p4, v5}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z

    move-result v5
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    if-eqz v5, :cond_3

    move v4, v2

    goto :goto_2

    :cond_5
    if-nez v4, :cond_7

    :cond_6
    :try_start_4
    const-string p3, "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    .line 633
    invoke-virtual {p0, p4, p3}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1

    :catchall_1
    :cond_7
    if-eqz p2, :cond_8

    :try_start_5
    const-string p3, "POST"

    .line 634
    invoke-virtual {p3, p1}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_8

    .line 635
    invoke-virtual {p0, v2}, Ljava/net/HttpURLConnection;->setDoOutput(Z)V

    .line 636
    array-length p1, p2

    invoke-virtual {p0, p1}, Ljava/net/HttpURLConnection;->setFixedLengthStreamingMode(I)V

    .line 637
    invoke-virtual {p0}, Ljava/net/HttpURLConnection;->getOutputStream()Ljava/io/OutputStream;

    move-result-object p1
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_9

    .line 638
    :try_start_6
    invoke-virtual {p1, p2}, Ljava/io/OutputStream;->write([B)V

    invoke-virtual {p1}, Ljava/io/OutputStream;->flush()V
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_2

    :try_start_7
    invoke-virtual {p1}, Ljava/io/OutputStream;->close()V
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_4

    goto :goto_3

    :catchall_2
    move-exception p2

    :try_start_8
    invoke-virtual {p1}, Ljava/io/OutputStream;->close()V
    :try_end_8
    .catchall {:try_start_8 .. :try_end_8} :catchall_3

    :catchall_3
    :try_start_9
    throw p2

    .line 640
    :catchall_4
    :cond_8
    :goto_3
    invoke-virtual {p0}, Ljava/net/HttpURLConnection;->getResponseCode()I

    move-result p1

    const/16 p2, 0xc8

    if-lt p1, p2, :cond_e

    const/16 p2, 0x190

    if-lt p1, p2, :cond_9

    goto :goto_4

    .line 642
    :cond_9
    invoke-virtual {p0}, Ljava/net/HttpURLConnection;->getInputStream()Ljava/io/InputStream;

    move-result-object v1

    .line 643
    new-instance p1, Ljava/io/ByteArrayOutputStream;

    invoke-direct {p1}, Ljava/io/ByteArrayOutputStream;-><init>()V

    const/16 p2, 0x2000

    new-array p2, p2, [B

    .line 645
    :cond_a
    invoke-virtual {v1, p2}, Ljava/io/InputStream;->read([B)I

    move-result p3

    if-lez p3, :cond_b

    invoke-virtual {p1, p2, v3, p3}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    invoke-virtual {p1}, Ljava/io/ByteArrayOutputStream;->size()I

    move-result p3

    const/high16 p4, 0x600000

    if-le p3, p4, :cond_a

    .line 646
    :cond_b
    new-instance p2, Ljava/lang/String;

    invoke-virtual {p1}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object p1

    sget-object p3, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-direct {p2, p1, p3}, Ljava/lang/String;-><init>([BLjava/nio/charset/Charset;)V
    :try_end_9
    .catchall {:try_start_9 .. :try_end_9} :catchall_9

    if-eqz v1, :cond_c

    .line 650
    :try_start_a
    invoke-virtual {v1}, Ljava/io/InputStream;->close()V
    :try_end_a
    .catchall {:try_start_a .. :try_end_a} :catchall_5

    :catchall_5
    :cond_c
    if-eqz p0, :cond_d

    .line 651
    :try_start_b
    invoke-virtual {p0}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_b
    .catchall {:try_start_b .. :try_end_b} :catchall_6

    :catchall_6
    :cond_d
    return-object p2

    :cond_e
    :goto_4
    if-eqz p0, :cond_f

    :try_start_c
    invoke-virtual {p0}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_c
    .catchall {:try_start_c .. :try_end_c} :catchall_7

    :catchall_7
    :cond_f
    return-object v0

    :catchall_8
    move-object p0, v1

    :catchall_9
    if-eqz v1, :cond_10

    .line 650
    :try_start_d
    invoke-virtual {v1}, Ljava/io/InputStream;->close()V
    :try_end_d
    .catchall {:try_start_d .. :try_end_d} :catchall_a

    :catchall_a
    :cond_10
    if-eqz p0, :cond_11

    .line 651
    :try_start_e
    invoke-virtual {p0}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_e
    .catchall {:try_start_e .. :try_end_e} :catchall_b

    :catchall_b
    :cond_11
    return-object v0
.end method

.method public static declared-synchronized invalidate(Ljava/lang/String;)V
    .locals 2

    const-class v0, Lsilong/gay/TwitterMediaResolver;

    monitor-enter v0

    if-eqz p0, :cond_0

    .line 108
    :try_start_0
    invoke-virtual {p0}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-nez v1, :cond_0

    sget-object v1, Lsilong/gay/TwitterMediaResolver;->CACHE:Ljava/util/Map;

    invoke-interface {v1, p0}, Ljava/util/Map;->remove(Ljava/lang/Object;)Ljava/lang/Object;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    .line 109
    :catchall_0
    :cond_0
    monitor-exit v0

    return-void
.end method

.method private static isEmpty(Ljava/lang/String;)Z
    .locals 0

    if-eqz p0, :cond_1

    .line 659
    invoke-virtual {p0}, Ljava/lang/String;->isEmpty()Z

    move-result p0

    if-eqz p0, :cond_0

    goto :goto_0

    :cond_0
    const/4 p0, 0x0

    goto :goto_1

    :cond_1
    :goto_0
    const/4 p0, 0x1

    :goto_1
    return p0
.end method

.method public static isTwitterUrl(Ljava/lang/String;)Z
    .locals 2

    const/4 v0, 0x0

    if-nez p0, :cond_0

    :try_start_0
    const-string p0, ""

    goto :goto_0

    .line 88
    :cond_0
    sget-object v1, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v1}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    :goto_0
    const-string v1, "//x.com/"

    .line 89
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_1

    const-string v1, "//twitter.com/"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_1

    const-string v1, "//mobile.x.com/"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_1

    const-string v1, "//mobile.twitter.com/"

    .line 90
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_1

    const-string v1, "//fxtwitter.com/"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_1

    const-string v1, "//vxtwitter.com/"

    .line 91
    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_1

    const-string v1, "//fixupx.com/"

    invoke-virtual {p0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    if-eqz p0, :cond_2

    :cond_1
    const/4 v0, 0x1

    :catchall_0
    :cond_2
    return v0
.end method

.method static synthetic lambda$resolve$0(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 0
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 119
    invoke-static {p0, p1}, Lsilong/gay/TwitterMediaResolver;->fromGraphQL(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object p0

    return-object p0
.end method

.method static synthetic lambda$resolve$1(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 0
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 120
    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->fromFx(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object p0

    return-object p0
.end method

.method static synthetic lambda$resolve$2(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 0
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 121
    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->fromSyndication(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object p0

    return-object p0
.end method

.method static synthetic lambda$resolve$3(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 0
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 122
    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->fromEmbed(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object p0

    return-object p0
.end method

.method static synthetic lambda$resolve$4(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 0
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 123
    invoke-static {p0, p1}, Lsilong/gay/TwitterMediaResolver;->fromPageHtml(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object p0

    return-object p0
.end method

.method static synthetic lambda$resolve$5(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 0
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 124
    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->fromVx(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object p0

    return-object p0
.end method

.method static synthetic lambda$resolve$6(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 0
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 125
    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->fromCobalt(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object p0

    return-object p0
.end method

.method static synthetic lambda$resolve$7(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 0
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 126
    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->fromTwitterXZ(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object p0

    return-object p0
.end method

.method static synthetic lambda$sortAndClean$8(Ljava/lang/String;Ljava/lang/String;)I
    .locals 2

    .line 159
    invoke-static {p1}, Lsilong/gay/TwitterMediaResolver;->scoreUrl(Ljava/lang/String;)J

    move-result-wide v0

    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->scoreUrl(Ljava/lang/String;)J

    move-result-wide p0

    invoke-static {v0, v1, p0, p1}, Ljava/lang/Long;->compare(JJ)I

    move-result p0

    return p0
.end method

.method static synthetic lambda$sortAndClean$9(Ljava/lang/String;Ljava/lang/String;)I
    .locals 2

    .line 160
    invoke-static {p1}, Lsilong/gay/TwitterMediaResolver;->scoreUrl(Ljava/lang/String;)J

    move-result-wide v0

    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->scoreUrl(Ljava/lang/String;)J

    move-result-wide p0

    invoke-static {v0, v1, p0, p1}, Ljava/lang/Long;->compare(JJ)I

    move-result p0

    return p0
.end method

.method private static mediaSignature(Ljava/lang/String;)Ljava/lang/String;
    .locals 4

    .line 195
    :try_start_0
    sget-object v0, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v0

    const/16 v1, 0x3f

    .line 196
    invoke-virtual {v0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v1

    if-ltz v1, :cond_0

    const/4 v2, 0x0

    invoke-virtual {v0, v2, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v0

    :cond_0
    const-string v1, "/(\\d{2,5})x(\\d{2,5})/"

    .line 197
    invoke-static {v1}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v1

    invoke-virtual {v1, v0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v1

    .line 198
    invoke-virtual {v1}, Ljava/util/regex/Matcher;->find()Z

    move-result v2

    const/4 v3, 0x1

    if-eqz v2, :cond_1

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v1, v3}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v2, "x"

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const/4 v2, 0x2

    invoke-virtual {v1, v2}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_1
    const/16 v1, 0x2f

    .line 199
    invoke-virtual {v0, v1}, Ljava/lang/String;->lastIndexOf(I)I

    move-result v1

    if-ltz v1, :cond_2

    add-int/2addr v1, v3

    .line 200
    invoke-virtual {v0, v1}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :cond_2
    return-object v0

    :catchall_0
    return-object p0
.end method

.method private static parsePayload(Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 8

    .line 467
    new-instance v0, Lsilong/gay/TwitterMediaResolver$Resolved;

    invoke-direct {v0}, Lsilong/gay/TwitterMediaResolver$Resolved;-><init>()V

    .line 468
    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_0

    return-object v0

    :cond_0
    const-string v1, "\\/"

    const-string v2, "/"

    .line 471
    invoke-virtual {p0, v1, v2}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    const-string v1, "&amp;"

    const-string v3, "&"

    invoke-virtual {p0, v1, v3}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    const-string v4, "\\u0026"

    invoke-virtual {p0, v4, v3}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    const-string v4, "\\u003d"

    const-string v5, "="

    invoke-virtual {p0, v4, v5}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    const-string v4, "\\u002F"

    invoke-virtual {p0, v4, v2}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    const/4 v2, 0x0

    .line 475
    :try_start_0
    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v4

    const-string v5, "{"

    .line 476
    invoke-virtual {v4, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_2

    const-string v5, "["

    invoke-virtual {v4, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_1

    goto :goto_0

    :cond_1
    const/4 v4, 0x0

    goto :goto_1

    :cond_2
    :goto_0
    new-instance v5, Lorg/json/JSONTokener;

    invoke-direct {v5, v4}, Lorg/json/JSONTokener;-><init>(Ljava/lang/String;)V

    invoke-virtual {v5}, Lorg/json/JSONTokener;->nextValue()Ljava/lang/Object;

    move-result-object v4

    :goto_1
    if-eqz v4, :cond_3

    .line 478
    invoke-static {v4, v0, v2}, Lsilong/gay/TwitterMediaResolver;->collectJson(Ljava/lang/Object;Lsilong/gay/TwitterMediaResolver$Resolved;I)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :cond_3
    sget-object v4, Lsilong/gay/TwitterMediaResolver;->URL_TWIMG:Ljava/util/regex/Pattern;

    .line 481
    invoke-virtual {v4, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v4

    .line 482
    :cond_4
    :goto_2
    invoke-virtual {v4}, Ljava/util/regex/Matcher;->find()Z

    move-result v5

    if-eqz v5, :cond_5

    iget-object v5, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {v5}, Ljava/util/List;->size()I

    move-result v5

    iget-object v6, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    invoke-interface {v6}, Ljava/util/List;->size()I

    move-result v6

    add-int/2addr v5, v6

    const/16 v6, 0x50

    if-ge v5, v6, :cond_5

    .line 483
    invoke-virtual {v4}, Ljava/util/regex/Matcher;->group()Ljava/lang/String;

    move-result-object v5

    .line 484
    invoke-static {v0, v5}, Lsilong/gay/TwitterMediaResolver;->addMediaUrl(Lsilong/gay/TwitterMediaResolver$Resolved;Ljava/lang/String;)V

    const-string v6, ".mp4"

    .line 486
    invoke-virtual {v5, v6}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v6

    if-nez v6, :cond_4

    const-string v6, ".m3u8"

    invoke-virtual {v5, v6}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v6

    if-nez v6, :cond_4

    const-string v6, "/pl/"

    invoke-virtual {v5, v6}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v6

    if-eqz v6, :cond_4

    invoke-static {v0, v5}, Lsilong/gay/TwitterMediaResolver;->addMediaUrl(Lsilong/gay/TwitterMediaResolver$Resolved;Ljava/lang/String;)V

    goto :goto_2

    :cond_5
    const-string v4, "https?:%2F%2Fvideo\\.twimg\\.com%2F[^\\s\"\'<>]+"

    const/4 v5, 0x2

    .line 489
    invoke-static {v4, v5}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;I)Ljava/util/regex/Pattern;

    move-result-object v4

    invoke-virtual {v4, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v4

    .line 490
    :catchall_1
    :goto_3
    invoke-virtual {v4}, Ljava/util/regex/Matcher;->find()Z

    move-result v6

    if-eqz v6, :cond_6

    .line 491
    :try_start_1
    invoke-virtual {v4}, Ljava/util/regex/Matcher;->group()Ljava/lang/String;

    move-result-object v6

    const-string v7, "UTF-8"

    invoke-static {v6, v7}, Ljava/net/URLDecoder;->decode(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v6

    invoke-static {v0, v6}, Lsilong/gay/TwitterMediaResolver;->addMediaUrl(Lsilong/gay/TwitterMediaResolver$Resolved;Ljava/lang/String;)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    goto :goto_3

    .line 494
    :cond_6
    iget-object v4, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->title:Ljava/lang/String;

    invoke-static {v4}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_7

    .line 496
    :try_start_2
    new-instance v4, Lorg/json/JSONObject;

    invoke-direct {v4, p0}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    const/4 v6, 0x3

    new-array v6, v6, [Ljava/lang/String;

    const-string v7, "text"

    aput-object v7, v6, v2

    const-string v2, "full_text"

    const/4 v7, 0x1

    aput-object v2, v6, v7

    const-string v2, "description"

    aput-object v2, v6, v5

    .line 497
    invoke-static {v4, v6}, Lsilong/gay/TwitterMediaResolver;->firstString(Lorg/json/JSONObject;[Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    iput-object v2, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->title:Ljava/lang/String;
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_2

    .line 500
    :catchall_2
    :cond_7
    iget-object v2, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->poster:Ljava/lang/String;

    invoke-static {v2}, Lsilong/gay/TwitterMediaResolver;->isEmpty(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_8

    const-string v2, "https?://pbs\\.twimg\\.com/(?:media|ext_tw_video_thumb|amplify_video_thumb)/[^\\s\"\'<>\\\\]+"

    .line 501
    invoke-static {v2}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v2

    invoke-virtual {v2, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object p0

    .line 502
    invoke-virtual {p0}, Ljava/util/regex/Matcher;->find()Z

    move-result v2

    if-eqz v2, :cond_8

    invoke-virtual {p0}, Ljava/util/regex/Matcher;->group()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0, v1, v3}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    iput-object p0, v0, Lsilong/gay/TwitterMediaResolver$Resolved;->poster:Ljava/lang/String;

    :cond_8
    return-object v0
.end method

.method private static parsesTo(Ljava/lang/String;D)Z
    .locals 15

    move-object v0, p0

    const/16 v1, 0x2e

    const/4 v2, 0x0

    .line 734
    :try_start_0
    invoke-virtual {p0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result v1

    if-ltz v1, :cond_0

    .line 735
    invoke-virtual {p0, v2, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v3

    goto :goto_0

    :cond_0
    move-object v3, v0

    :goto_0
    const/4 v4, 0x1

    if-ltz v1, :cond_1

    add-int/2addr v1, v4

    .line 736
    invoke-virtual {p0, v1}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    goto :goto_1

    :cond_1
    const-string v0, ""

    :goto_1
    const-wide/16 v5, 0x0

    move v1, v2

    move-wide v7, v5

    .line 738
    :goto_2
    invoke-virtual {v3}, Ljava/lang/String;->length()I

    move-result v9
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    const-wide/high16 v10, 0x4042000000000000L    # 36.0

    const-string v12, "0123456789abcdefghijklmnopqrstuvwxyz"

    if-ge v1, v9, :cond_3

    .line 739
    :try_start_1
    invoke-virtual {v3, v1}, Ljava/lang/String;->charAt(I)C

    move-result v9

    invoke-virtual {v12, v9}, Ljava/lang/String;->indexOf(I)I

    move-result v9

    if-gez v9, :cond_2

    return v2

    :cond_2
    mul-double/2addr v7, v10

    int-to-double v9, v9

    add-double/2addr v7, v9

    add-int/lit8 v1, v1, 0x1

    goto :goto_2

    .line 744
    :cond_3
    invoke-virtual {v0}, Ljava/lang/String;->length()I

    move-result v1

    sub-int/2addr v1, v4

    :goto_3
    if-ltz v1, :cond_5

    .line 745
    invoke-virtual {v0, v1}, Ljava/lang/String;->charAt(I)C

    move-result v3

    invoke-virtual {v12, v3}, Ljava/lang/String;->indexOf(I)I

    move-result v3

    if-gez v3, :cond_4

    return v2

    :cond_4
    int-to-double v13, v3

    add-double/2addr v5, v13

    div-double/2addr v5, v10

    add-int/lit8 v1, v1, -0x1

    goto :goto_3

    :cond_5
    add-double/2addr v7, v5

    .line 749
    invoke-static {v7, v8}, Ljava/lang/Double;->doubleToLongBits(D)J

    move-result-wide v0

    invoke-static/range {p1 .. p2}, Ljava/lang/Double;->doubleToLongBits(D)J

    move-result-wide v5
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    cmp-long v0, v0, v5

    if-nez v0, :cond_6

    move v2, v4

    :catchall_0
    :cond_6
    return v2
.end method

.method public static declared-synchronized resolve(Ljava/lang/String;Ljava/lang/String;)Lsilong/gay/TwitterMediaResolver$Resolved;
    .locals 8

    # 10.9.2: fxtwitter/vxtwitter 快速解析优先，3.6 秒内拿到结果就不再等 9 个慢源
    invoke-static {p0}, Lsilong/gay/SilongFix;->fastTwitterResolve(Ljava/lang/String;)Ljava/lang/Object;
    move-result-object v0
    check-cast v0, Lsilong/gay/TwitterMediaResolver$Resolved;
    if-eqz v0, :cond_slfix_twitter
    return-object v0
    :cond_slfix_twitter

    const-class v0, Lsilong/gay/TwitterMediaResolver;

    monitor-enter v0

    if-eqz p0, :cond_6

    :try_start_0
    const-string v1, "[0-9]{5,25}"

    .line 112
    invoke-virtual {p0, v1}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_0

    goto/16 :goto_4

    :cond_0
    sget-object v1, Lsilong/gay/TwitterMediaResolver;->CACHE:Ljava/util/Map;

    .line 113
    invoke-interface {v1, p0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Lsilong/gay/TwitterMediaResolver$Cached;

    if-eqz v1, :cond_1

    .line 114
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    iget-wide v4, v1, Lsilong/gay/TwitterMediaResolver$Cached;->at:J

    sub-long/2addr v2, v4

    const-wide/32 v4, 0x2bf20

    cmp-long v2, v2, v4

    if-gez v2, :cond_1

    iget-object v2, v1, Lsilong/gay/TwitterMediaResolver$Cached;->value:Lsilong/gay/TwitterMediaResolver$Resolved;

    invoke-virtual {v2}, Lsilong/gay/TwitterMediaResolver$Resolved;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_1

    .line 115
    iget-object p0, v1, Lsilong/gay/TwitterMediaResolver$Cached;->value:Lsilong/gay/TwitterMediaResolver$Resolved;

    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->copy(Lsilong/gay/TwitterMediaResolver$Resolved;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_7

    monitor-exit v0

    return-object p0

    .line 117
    :cond_1
    :try_start_1
    new-instance v1, Lsilong/gay/TwitterMediaResolver$Resolved;

    invoke-direct {v1}, Lsilong/gay/TwitterMediaResolver$Resolved;-><init>()V

    .line 118
    new-instance v2, Ljava/util/ArrayList;

    invoke-direct {v2}, Ljava/util/ArrayList;-><init>()V

    .line 119
    new-instance v3, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda0;

    invoke-direct {v3, p0, p1}, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda0;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    invoke-interface {v2, v3}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 120
    new-instance v3, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda1;

    invoke-direct {v3, p0}, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda1;-><init>(Ljava/lang/String;)V

    invoke-interface {v2, v3}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 121
    new-instance v3, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda2;

    invoke-direct {v3, p0}, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda2;-><init>(Ljava/lang/String;)V

    invoke-interface {v2, v3}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 122
    new-instance v3, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda3;

    invoke-direct {v3, p0}, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda3;-><init>(Ljava/lang/String;)V

    invoke-interface {v2, v3}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 123
    new-instance v3, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda4;

    invoke-direct {v3, p0, p1}, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda4;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    invoke-interface {v2, v3}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 124
    new-instance p1, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda5;

    invoke-direct {p1, p0}, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda5;-><init>(Ljava/lang/String;)V

    invoke-interface {v2, p1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 125
    new-instance p1, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda6;

    invoke-direct {p1, p0}, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda6;-><init>(Ljava/lang/String;)V

    invoke-interface {v2, p1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 126
    new-instance p1, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda7;

    invoke-direct {p1, p0}, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda7;-><init>(Ljava/lang/String;)V

    invoke-interface {v2, p1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 127
    invoke-interface {v2}, Ljava/util/List;->size()I

    move-result p1

    const/4 v3, 0x3

    invoke-static {v3, p1}, Ljava/lang/Math;->max(II)I

    move-result p1

    const/16 v3, 0x9

    invoke-static {v3, p1}, Ljava/lang/Math;->min(II)I

    move-result p1

    invoke-static {p1}, Ljava/util/concurrent/Executors;->newFixedThreadPool(I)Ljava/util/concurrent/ExecutorService;

    move-result-object p1
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_7

    .line 129
    :try_start_2
    sget-object v3, Ljava/util/concurrent/TimeUnit;->MILLISECONDS:Ljava/util/concurrent/TimeUnit;

    const-wide/16 v4, 0x36b0

    invoke-interface {p1, v2, v4, v5, v3}, Ljava/util/concurrent/ExecutorService;->invokeAll(Ljava/util/Collection;JLjava/util/concurrent/TimeUnit;)Ljava/util/List;

    move-result-object v3

    .line 130
    invoke-interface {v3}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v3

    :catchall_0
    :cond_2
    :goto_0
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    if-eqz v4, :cond_3

    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Ljava/util/concurrent/Future;
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    .line 132
    :try_start_3
    invoke-interface {v4}, Ljava/util/concurrent/Future;->isCancelled()Z

    move-result v5

    if-nez v5, :cond_2

    .line 133
    sget-object v5, Ljava/util/concurrent/TimeUnit;->MILLISECONDS:Ljava/util/concurrent/TimeUnit;

    const-wide/16 v6, 0x78

    invoke-interface {v4, v6, v7, v5}, Ljava/util/concurrent/Future;->get(JLjava/util/concurrent/TimeUnit;)Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Lsilong/gay/TwitterMediaResolver$Resolved;

    if-eqz v4, :cond_2

    .line 134
    invoke-virtual {v4}, Lsilong/gay/TwitterMediaResolver$Resolved;->isEmpty()Z

    move-result v5

    if-nez v5, :cond_2

    invoke-virtual {v1, v4}, Lsilong/gay/TwitterMediaResolver$Resolved;->addAll(Lsilong/gay/TwitterMediaResolver$Resolved;)V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    goto :goto_0

    .line 141
    :cond_3
    :try_start_4
    invoke-interface {p1}, Ljava/util/concurrent/ExecutorService;->shutdownNow()Ljava/util/List;
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_3

    goto :goto_2

    .line 139
    :catchall_1
    :try_start_5
    invoke-interface {v2}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v2

    :catchall_2
    :cond_4
    :goto_1
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_3

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/util/concurrent/Callable;
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_5

    :try_start_6
    invoke-interface {v3}, Ljava/util/concurrent/Callable;->call()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Lsilong/gay/TwitterMediaResolver$Resolved;

    if-eqz v3, :cond_4

    invoke-virtual {v1, v3}, Lsilong/gay/TwitterMediaResolver$Resolved;->addAll(Lsilong/gay/TwitterMediaResolver$Resolved;)V
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_2

    goto :goto_1

    .line 143
    :catchall_3
    :goto_2
    :try_start_7
    invoke-static {v1}, Lsilong/gay/TwitterMediaResolver;->sortAndClean(Lsilong/gay/TwitterMediaResolver$Resolved;)V

    .line 144
    invoke-virtual {v1}, Lsilong/gay/TwitterMediaResolver$Resolved;->isEmpty()Z

    move-result p1

    if-nez p1, :cond_5

    const-class p1, Lsilong/gay/TwitterMediaResolver;

    .line 145
    monitor-enter p1
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_7

    :try_start_8
    sget-object v2, Lsilong/gay/TwitterMediaResolver;->CACHE:Ljava/util/Map;

    new-instance v3, Lsilong/gay/TwitterMediaResolver$Cached;

    invoke-static {v1}, Lsilong/gay/TwitterMediaResolver;->copy(Lsilong/gay/TwitterMediaResolver$Resolved;)Lsilong/gay/TwitterMediaResolver$Resolved;

    move-result-object v4

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v5

    invoke-direct {v3, v4, v5, v6}, Lsilong/gay/TwitterMediaResolver$Cached;-><init>(Lsilong/gay/TwitterMediaResolver$Resolved;J)V

    invoke-interface {v2, p0, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    monitor-exit p1

    goto :goto_3

    :catchall_4
    move-exception p0

    monitor-exit p1
    :try_end_8
    .catchall {:try_start_8 .. :try_end_8} :catchall_4

    :try_start_9
    throw p0
    :try_end_9
    .catchall {:try_start_9 .. :try_end_9} :catchall_7

    .line 147
    :cond_5
    :goto_3
    monitor-exit v0

    return-object v1

    :catchall_5
    move-exception p0

    .line 141
    :try_start_a
    invoke-interface {p1}, Ljava/util/concurrent/ExecutorService;->shutdownNow()Ljava/util/List;
    :try_end_a
    .catchall {:try_start_a .. :try_end_a} :catchall_6

    .line 142
    :catchall_6
    :try_start_b
    throw p0

    .line 112
    :cond_6
    :goto_4
    new-instance p0, Lsilong/gay/TwitterMediaResolver$Resolved;

    invoke-direct {p0}, Lsilong/gay/TwitterMediaResolver$Resolved;-><init>()V
    :try_end_b
    .catchall {:try_start_b .. :try_end_b} :catchall_7

    monitor-exit v0

    return-object p0

    :catchall_7
    move-exception p0

    monitor-exit v0

    throw p0
.end method

.method private static scoreUrl(Ljava/lang/String;)J
    .locals 7

    if-nez p0, :cond_0

    const-wide/16 v0, 0x0

    return-wide v0

    .line 206
    :cond_0
    sget-object v0, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {p0, v0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    const-string v0, ".mp4"

    .line 207
    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_2

    const-string v0, "/vid/"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_1

    goto :goto_0

    :cond_1
    const-wide/16 v0, 0x3e8

    goto :goto_1

    :cond_2
    :goto_0
    const-wide/32 v0, 0x186a0

    :goto_1
    const-string v2, "/(\\d{2,5})x(\\d{2,5})/"

    .line 208
    invoke-static {v2}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v2

    invoke-virtual {v2, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v2

    .line 209
    invoke-virtual {v2}, Ljava/util/regex/Matcher;->find()Z

    move-result v3

    if-eqz v3, :cond_3

    const/4 v3, 0x1

    .line 210
    :try_start_0
    invoke-virtual {v2, v3}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v3

    invoke-static {v3}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v3

    int-to-long v3, v3

    const/4 v5, 0x2

    invoke-virtual {v2, v5}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v2

    invoke-static {v2}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v2
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    int-to-long v5, v2

    mul-long/2addr v3, v5

    add-long/2addr v0, v3

    :catchall_0
    :cond_3
    const-string v2, "1280x720"

    .line 212
    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_4

    const-wide/32 v2, 0xc3500

    :goto_2
    add-long/2addr v0, v2

    goto :goto_5

    :cond_4
    const-string v2, "1920x1080"

    .line 213
    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-nez v2, :cond_a

    const-string v2, "1080x1920"

    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_5

    goto :goto_4

    :cond_5
    const-string v2, "720x1280"

    .line 214
    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_6

    const-wide/32 v2, 0xaae60

    goto :goto_2

    :cond_6
    const-string v2, "640x360"

    .line 215
    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-nez v2, :cond_9

    const-string v2, "360x640"

    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_7

    goto :goto_3

    :cond_7
    const-string v2, "480x270"

    .line 216
    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-nez v2, :cond_8

    const-string v2, "270x480"

    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_b

    :cond_8
    const-wide/32 v2, 0x493e0

    goto :goto_2

    :cond_9
    :goto_3
    const-wide/32 v2, 0x7a120

    goto :goto_2

    :cond_a
    :goto_4
    const-wide/32 v2, 0x16e360

    goto :goto_2

    :cond_b
    :goto_5
    const-string v2, "/pl/"

    .line 217
    invoke-virtual {p0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_c

    const-wide/16 v2, 0x7d0

    sub-long/2addr v0, v2

    :cond_c
    return-wide v0
.end method

.method private static sortAndClean(Lsilong/gay/TwitterMediaResolver$Resolved;)V
    .locals 7

    .line 157
    iget-object v0, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    const/4 v1, 0x1

    invoke-static {v0, v1}, Lsilong/gay/TwitterMediaResolver;->cleanList(Ljava/util/List;Z)V

    .line 158
    iget-object v0, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    const/4 v2, 0x0

    invoke-static {v0, v2}, Lsilong/gay/TwitterMediaResolver;->cleanList(Ljava/util/List;Z)V

    .line 159
    iget-object v0, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    new-instance v2, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda8;

    invoke-direct {v2}, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda8;-><init>()V

    invoke-static {v0, v2}, Ljava/util/Collections;->sort(Ljava/util/List;Ljava/util/Comparator;)V

    .line 160
    iget-object v0, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->hls:Ljava/util/List;

    new-instance v2, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda9;

    invoke-direct {v2}, Lsilong/gay/TwitterMediaResolver$$ExternalSyntheticLambda9;-><init>()V

    invoke-static {v0, v2}, Ljava/util/Collections;->sort(Ljava/util/List;Ljava/util/Comparator;)V

    .line 162
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 163
    new-instance v2, Ljava/util/LinkedHashMap;

    invoke-direct {v2}, Ljava/util/LinkedHashMap;-><init>()V

    .line 164
    iget-object v3, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {v3}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v3

    :goto_0
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    if-eqz v4, :cond_1

    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Ljava/lang/String;

    .line 165
    invoke-static {v4}, Lsilong/gay/TwitterMediaResolver;->mediaSignature(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v5

    .line 166
    invoke-interface {v2, v5}, Ljava/util/Map;->containsKey(Ljava/lang/Object;)Z

    move-result v6

    if-eqz v6, :cond_0

    goto :goto_0

    .line 167
    :cond_0
    invoke-static {v1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v6

    invoke-interface {v2, v5, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    invoke-interface {v0, v4}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_0

    .line 169
    :cond_1
    iget-object v1, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {v1}, Ljava/util/List;->clear()V

    iget-object p0, p0, Lsilong/gay/TwitterMediaResolver$Resolved;->mp4s:Ljava/util/List;

    invoke-interface {p0, v0}, Ljava/util/List;->addAll(Ljava/util/Collection;)Z

    return-void
.end method

.method private static stripZeroAndDot(Ljava/lang/String;)Ljava/lang/String;
    .locals 2

    const-string v0, "0"

    const-string v1, ""

    .line 754
    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    const-string v0, "."

    invoke-virtual {p0, v0, v1}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public static syndicationToken(Ljava/lang/String;)Ljava/lang/String;
    .locals 13

    const-string v0, ""

    .line 667
    :try_start_0
    invoke-static {p0}, Ljava/lang/Double;->parseDouble(Ljava/lang/String;)D

    move-result-wide v1

    const-wide v3, 0x430c6bf526340000L    # 1.0E15

    div-double/2addr v1, v3

    const-wide v3, 0x400921fb54442d18L    # Math.PI

    mul-double/2addr v1, v3

    const-wide/16 v3, 0x0

    cmpg-double p0, v1, v3

    if-lez p0, :cond_8

    .line 668
    invoke-static {v1, v2}, Ljava/lang/Double;->isNaN(D)Z

    move-result p0

    if-nez p0, :cond_8

    invoke-static {v1, v2}, Ljava/lang/Double;->isInfinite(D)Z

    move-result p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    if-eqz p0, :cond_0

    goto/16 :goto_3

    :cond_0
    const-wide/high16 v5, 0x3ff0000000000000L    # 1.0

    cmpg-double p0, v1, v5

    const-string v5, "0123456789abcdefghijklmnopqrstuvwxyz"

    const/4 v6, 0x0

    if-gez p0, :cond_2

    .line 671
    :try_start_1
    new-instance p0, Ljava/lang/StringBuilder;

    const-string v7, "0."

    invoke-direct {p0, v7}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    :goto_0
    const/16 v7, 0x28

    if-ge v6, v7, :cond_1

    cmpl-double v7, v1, v3

    if-lez v7, :cond_1

    const-wide/high16 v7, 0x4042000000000000L    # 36.0

    mul-double/2addr v1, v7

    double-to-int v7, v1

    .line 673
    invoke-virtual {v5, v7}, Ljava/lang/String;->charAt(I)C

    move-result v8

    invoke-virtual {p0, v8}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    int-to-double v7, v7

    sub-double/2addr v1, v7

    add-int/lit8 v6, v6, 0x1

    goto :goto_0

    .line 674
    :cond_1
    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    const-string v1, "0+|\\."

    invoke-virtual {p0, v1, v0}, Ljava/lang/String;->replaceAll(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 676
    :cond_2
    new-instance p0, Ljava/math/BigDecimal;

    invoke-direct {p0, v1, v2}, Ljava/math/BigDecimal;-><init>(D)V

    .line 677
    invoke-virtual {p0}, Ljava/math/BigDecimal;->toBigInteger()Ljava/math/BigInteger;

    move-result-object v3

    .line 679
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    .line 680
    invoke-virtual {v3}, Ljava/math/BigInteger;->signum()I

    move-result v7

    if-nez v7, :cond_3

    const/16 v7, 0x30

    invoke-virtual {v4, v7}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 681
    :cond_3
    :goto_1
    invoke-virtual {v3}, Ljava/math/BigInteger;->signum()I

    move-result v7

    const-wide/16 v8, 0x24

    const/4 v10, 0x1

    if-lez v7, :cond_4

    .line 682
    invoke-static {v8, v9}, Ljava/math/BigInteger;->valueOf(J)Ljava/math/BigInteger;

    move-result-object v7

    invoke-virtual {v3, v7}, Ljava/math/BigInteger;->divideAndRemainder(Ljava/math/BigInteger;)[Ljava/math/BigInteger;

    move-result-object v3

    .line 683
    aget-object v7, v3, v10

    invoke-virtual {v7}, Ljava/math/BigInteger;->intValue()I

    move-result v7

    invoke-virtual {v5, v7}, Ljava/lang/String;->charAt(I)C

    move-result v7

    invoke-virtual {v4, v6, v7}, Ljava/lang/StringBuilder;->insert(IC)Ljava/lang/StringBuilder;

    .line 684
    aget-object v3, v3, v6

    goto :goto_1

    .line 686
    :cond_4
    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    .line 687
    new-instance v4, Ljava/math/BigDecimal;

    invoke-virtual {p0}, Ljava/math/BigDecimal;->toBigInteger()Ljava/math/BigInteger;

    move-result-object v5

    invoke-direct {v4, v5}, Ljava/math/BigDecimal;-><init>(Ljava/math/BigInteger;)V

    invoke-virtual {p0, v4}, Ljava/math/BigDecimal;->subtract(Ljava/math/BigDecimal;)Ljava/math/BigDecimal;

    move-result-object p0

    .line 688
    new-instance v4, Ljava/util/ArrayList;

    invoke-direct {v4}, Ljava/util/ArrayList;-><init>()V

    move v5, v6

    :goto_2
    const/16 v7, 0x40

    if-ge v5, v7, :cond_7

    .line 690
    invoke-static {v8, v9}, Ljava/math/BigDecimal;->valueOf(J)Ljava/math/BigDecimal;

    move-result-object v7

    invoke-virtual {p0, v7}, Ljava/math/BigDecimal;->multiply(Ljava/math/BigDecimal;)Ljava/math/BigDecimal;

    move-result-object p0

    .line 691
    invoke-virtual {p0}, Ljava/math/BigDecimal;->intValue()I

    move-result v7

    int-to-long v11, v7

    .line 692
    invoke-static {v11, v12}, Ljava/math/BigDecimal;->valueOf(J)Ljava/math/BigDecimal;

    move-result-object v11

    invoke-virtual {p0, v11}, Ljava/math/BigDecimal;->subtract(Ljava/math/BigDecimal;)Ljava/math/BigDecimal;

    move-result-object p0

    .line 693
    invoke-static {v7}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v7

    invoke-interface {v4, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 695
    new-instance v7, Ljava/math/BigDecimal;

    const-string v11, "0.5"

    invoke-direct {v7, v11}, Ljava/math/BigDecimal;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, v7}, Ljava/math/BigDecimal;->compareTo(Ljava/math/BigDecimal;)I

    move-result v7

    if-ltz v7, :cond_5

    .line 696
    invoke-static {v3, v4, v10, v10}, Lsilong/gay/TwitterMediaResolver;->buildRaw(Ljava/lang/String;Ljava/util/List;ZZ)Ljava/lang/String;

    move-result-object v7

    .line 697
    invoke-static {v7, v1, v2}, Lsilong/gay/TwitterMediaResolver;->parsesTo(Ljava/lang/String;D)Z

    move-result v11

    if-eqz v11, :cond_5

    invoke-static {v7}, Lsilong/gay/TwitterMediaResolver;->stripZeroAndDot(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 699
    :cond_5
    invoke-static {v3, v4, v6, v10}, Lsilong/gay/TwitterMediaResolver;->buildRaw(Ljava/lang/String;Ljava/util/List;ZZ)Ljava/lang/String;

    move-result-object v7

    .line 700
    invoke-static {v7, v1, v2}, Lsilong/gay/TwitterMediaResolver;->parsesTo(Ljava/lang/String;D)Z

    move-result v11

    if-eqz v11, :cond_6

    invoke-static {v7}, Lsilong/gay/TwitterMediaResolver;->stripZeroAndDot(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_6
    add-int/lit8 v5, v5, 0x1

    goto :goto_2

    .line 702
    :cond_7
    invoke-static {v3, v4, v6, v10}, Lsilong/gay/TwitterMediaResolver;->buildRaw(Ljava/lang/String;Ljava/util/List;ZZ)Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lsilong/gay/TwitterMediaResolver;->stripZeroAndDot(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    return-object p0

    :catchall_0
    :cond_8
    :goto_3
    return-object v0
.end method
