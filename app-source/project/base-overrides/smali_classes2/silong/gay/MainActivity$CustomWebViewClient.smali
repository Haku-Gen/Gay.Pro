.class Lsilong/gay/MainActivity$CustomWebViewClient;
.super Landroid/webkit/WebViewClient;
.source "MainActivity.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lsilong/gay/MainActivity;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x2
    name = "CustomWebViewClient"
.end annotation


# instance fields
.field private final tab:Lsilong/gay/MainActivity$TabInfo;

.field final synthetic this$0:Lsilong/gay/MainActivity;


# direct methods
.method constructor <init>(Lsilong/gay/MainActivity;Lsilong/gay/MainActivity$TabInfo;)V
    .locals 0

    iput-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3680
    invoke-direct {p0}, Landroid/webkit/WebViewClient;-><init>()V

    iput-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    return-void
.end method

.method private getRequestHeaders()Ljava/util/Map;
    .locals 3
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation

    .line 3683
    new-instance v0, Ljava/util/HashMap;

    invoke-direct {v0}, Ljava/util/HashMap;-><init>()V

    const-string v1, "Accept-Language"

    const-string v2, "zh-CN,zh;q=0.9,en;q=0.8"

    .line 3684
    invoke-interface {v0, v1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    return-object v0
.end method

.method private handleUrlLoading(Landroid/webkit/WebView;Ljava/lang/String;Ljava/util/Map;)Z
    .locals 3
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Landroid/webkit/WebView;",
            "Ljava/lang/String;",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            ">;)Z"
        }
    .end annotation

    invoke-static {p1, p2}, Lsilong/gay/SilongSecurity;->interceptUrl(Landroid/webkit/WebView;Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    return v0

    :cond_0
    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3702
    invoke-static {p3}, Lsilong/gay/MainActivity;->-$$Nest$fgetisBlockSelectMode(Lsilong/gay/MainActivity;)Z

    move-result p3

    const/4 v0, 0x0

    const/4 v1, 0x1

    if-eqz p3, :cond_1

    .line 3703
    :try_start_0
    invoke-virtual {p1}, Landroid/webkit/WebView;->stopLoading()V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :try_start_1
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    const-string p2, "\u9009\u62e9\u5e7f\u544a\u6a21\u5f0f\uff1a\u5df2\u62e6\u622a\u8df3\u8f6c"

    .line 3704
    invoke-static {p1, p2, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p1

    invoke-virtual {p1}, Landroid/widget/Toast;->show()V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    :catchall_1
    return v1

    .line 3708
    :cond_1
    invoke-direct {p0, p1, p2}, Lsilong/gay/MainActivity$CustomWebViewClient;->silongApplyCacheMode(Landroid/webkit/WebView;Ljava/lang/String;)V

    if-eqz p2, :cond_e

    .line 3709
    invoke-virtual {p2}, Ljava/lang/String;->isEmpty()Z

    move-result p3

    if-eqz p3, :cond_2

    goto/16 :goto_4

    :cond_2
    :try_start_2
    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3713
    invoke-static {p3}, Lsilong/gay/MainActivity;->-$$Nest$fgetclearUrlsEnabled(Lsilong/gay/MainActivity;)Z

    move-result p3

    if-eqz p3, :cond_4

    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p3, p2}, Lsilong/gay/MainActivity;->-$$Nest$misLocalResource(Lsilong/gay/MainActivity;Ljava/lang/String;)Z

    move-result p3

    if-nez p3, :cond_4

    const-string p3, "http://"

    invoke-virtual {p2, p3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p3

    if-nez p3, :cond_3

    const-string p3, "https://"

    invoke-virtual {p2, p3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p3

    if-eqz p3, :cond_4

    .line 3714
    :cond_3
    invoke-static {p2}, Lsilong/gay/UrlCleanManager;->clean(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p3

    if-eqz p3, :cond_4

    .line 3715
    invoke-virtual {p3, p2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_3

    if-nez v2, :cond_4

    .line 3716
    :try_start_3
    invoke-virtual {p1, p3}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;)V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_2

    :catchall_2
    return v1

    .line 3722
    :catchall_3
    :cond_4
    invoke-virtual {p2}, Ljava/lang/String;->toLowerCase()Ljava/lang/String;

    move-result-object p3

    const-string v2, "magnet:"

    .line 3725
    invoke-virtual {p3, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_d

    const-string v2, "ftp://"

    invoke-virtual {p3, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_d

    const-string v2, "ed2k://"

    invoke-virtual {p3, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_d

    const-string v2, "thunder://"

    .line 3726
    invoke-virtual {p3, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_d

    const-string v2, "xunlei://"

    invoke-virtual {p3, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_5

    goto/16 :goto_3

    :cond_5
    const-string v2, "tel:"

    .line 3733
    invoke-virtual {p3, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_c

    const-string v2, "mailto:"

    invoke-virtual {p3, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_c

    const-string v2, "sms:"

    invoke-virtual {p3, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_c

    const-string v2, "weixin://"

    .line 3734
    invoke-virtual {p3, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_c

    const-string v2, "alipays://"

    invoke-virtual {p3, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_c

    const-string v2, "alipay://"

    invoke-virtual {p3, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_c

    const-string v2, "taobao://"

    .line 3735
    invoke-virtual {p3, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_c

    const-string v2, "market://"

    invoke-virtual {p3, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_c

    const-string v2, "intent:"

    invoke-virtual {p3, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p3

    if-eqz p3, :cond_6

    goto :goto_1

    :cond_6
    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3746
    invoke-static {p3, p2}, Lsilong/gay/MainActivity;->-$$Nest$misMediaFileUrl(Lsilong/gay/MainActivity;Ljava/lang/String;)Z

    move-result p3

    if-eqz p3, :cond_7

    return v0

    :cond_7
    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3749
    invoke-static {p3, p2}, Lsilong/gay/MainActivity;->-$$Nest$msilongBlockedGoBack(Lsilong/gay/MainActivity;Ljava/lang/String;)Z

    move-result p3

    if-eqz p3, :cond_8

    return v1

    :cond_8
    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3750
    invoke-static {p3, p2}, Lsilong/gay/MainActivity;->-$$Nest$mneedsRiskWarning(Lsilong/gay/MainActivity;Ljava/lang/String;)Z

    move-result p3

    if-eqz p3, :cond_9

    .line 3751
    invoke-virtual {p1}, Landroid/webkit/WebView;->stopLoading()V

    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3753
    new-instance v0, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda6;

    invoke-direct {v0, p0, p2, p1}, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda6;-><init>(Lsilong/gay/MainActivity$CustomWebViewClient;Ljava/lang/String;Landroid/webkit/WebView;)V

    new-instance p1, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda7;

    invoke-direct {p1, p0}, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda7;-><init>(Lsilong/gay/MainActivity$CustomWebViewClient;)V

    const-string v2, "\u8be5\u57df\u540d\u5728\u60a8\u7684\u9ed1\u540d\u5355\u4e2d"

    invoke-static {p3, p2, v2, v0, p1}, Lsilong/gay/MainActivity;->-$$Nest$mshowRiskDialog(Lsilong/gay/MainActivity;Ljava/lang/String;Ljava/lang/String;Ljava/lang/Runnable;Ljava/lang/Runnable;)V

    return v1

    :cond_9
    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    iget-object v2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    if-eqz v2, :cond_a

    .line 3769
    iget-boolean v2, v2, Lsilong/gay/MainActivity$TabInfo;->isHomeTab:Z

    if-eqz v2, :cond_a

    move v2, v1

    goto :goto_0

    :cond_a
    move v2, v0

    :goto_0
    invoke-static {p3, p1, p2, v2}, Lsilong/gay/MainActivity;->-$$Nest$msilongHandleExternalLink(Lsilong/gay/MainActivity;Landroid/webkit/WebView;Ljava/lang/String;Z)Z

    move-result p1

    if-eqz p1, :cond_b

    return v1

    :cond_b
    return v0

    .line 3737
    :cond_c
    :goto_1
    :try_start_4
    invoke-static {p2, v1}, Landroid/content/Intent;->parseUri(Ljava/lang/String;I)Landroid/content/Intent;

    move-result-object p1

    iget-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3738
    invoke-virtual {p2, p1}, Lsilong/gay/MainActivity;->startActivity(Landroid/content/Intent;)V
    :try_end_4
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_4} :catch_0

    goto :goto_2

    :catch_0
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    const-string p2, "\u65e0\u6cd5\u6253\u5f00\u6b64\u94fe\u63a5"

    .line 3740
    invoke-static {p1, p2, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p1

    invoke-virtual {p1}, Landroid/widget/Toast;->show()V

    :goto_2
    return v1

    .line 3727
    :cond_d
    :goto_3
    :try_start_5
    invoke-virtual {p1}, Landroid/webkit/WebView;->stopLoading()V
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_4

    :catchall_4
    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3728
    invoke-static {p3, p1, p2}, Lsilong/gay/MediaDownloadHelper;->showProtocolDialog(Landroid/app/Activity;Landroid/webkit/WebView;Ljava/lang/String;)V

    return v1

    :cond_e
    :goto_4
    return v0
.end method

.method static synthetic lambda$onPageFinished$2(Landroid/webkit/WebView;)V
    .locals 0

    if-eqz p0, :cond_0

    .line 3973
    :try_start_0
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->inject(Landroid/webkit/WebView;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :cond_0
    return-void
.end method

.method static synthetic lambda$onPageFinished$3(Landroid/webkit/WebView;)V
    .locals 0

    if-eqz p0, :cond_0

    .line 3974
    :try_start_0
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->inject(Landroid/webkit/WebView;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :cond_0
    return-void
.end method

.method static synthetic lambda$onPageFinished$4(Landroid/webkit/WebView;)V
    .locals 0

    if-eqz p0, :cond_0

    .line 3975
    :try_start_0
    invoke-static {p0}, Lsilong/gay/MediaDownloadHelper;->inject(Landroid/webkit/WebView;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :cond_0
    return-void
.end method

.method private proxyLocalApiRequest(Ljava/lang/String;)Landroid/webkit/WebResourceResponse;
    .locals 11

    const-string v0, "http://127.0.0.1:"

    const/4 v1, 0x0

    :try_start_0
    iget-object v2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3881
    invoke-static {v2}, Lsilong/gay/MainActivity;->-$$Nest$fgetlocalServer(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$LocalHttpServer;

    move-result-object v2

    if-eqz v2, :cond_0

    iget-object v2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v2}, Lsilong/gay/MainActivity;->-$$Nest$fgetlocalServer(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$LocalHttpServer;

    move-result-object v2

    invoke-static {v2}, Lsilong/gay/MainActivity$LocalHttpServer;->-$$Nest$fgetrunning(Lsilong/gay/MainActivity$LocalHttpServer;)Ljava/util/concurrent/atomic/AtomicBoolean;

    move-result-object v2

    invoke-virtual {v2}, Ljava/util/concurrent/atomic/AtomicBoolean;->get()Z

    move-result v2

    if-eqz v2, :cond_0

    iget-object v2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v2}, Lsilong/gay/MainActivity;->-$$Nest$fgetactualServerPort(Lsilong/gay/MainActivity;)I

    move-result v2

    if-lez v2, :cond_0

    iget-object v2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v2}, Lsilong/gay/MainActivity;->-$$Nest$fgetactualServerPort(Lsilong/gay/MainActivity;)I

    move-result v2

    goto :goto_0

    :cond_0
    iget-object v2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3882
    invoke-static {v2}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentAccessPort(Lsilong/gay/MainActivity;)I

    move-result v2

    if-lez v2, :cond_1

    iget-object v2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v2}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentAccessPort(Lsilong/gay/MainActivity;)I

    move-result v2

    goto :goto_0

    :cond_1
    const/16 v2, 0x1f90

    .line 3883
    :goto_0
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 3884
    new-instance v0, Ljava/net/URL;

    invoke-direct {v0, p1}, Ljava/net/URL;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/net/URL;->openConnection()Ljava/net/URLConnection;

    move-result-object p1

    check-cast p1, Ljava/net/HttpURLConnection;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_3

    const/4 v0, 0x0

    .line 3885
    :try_start_1
    invoke-virtual {p1, v0}, Ljava/net/HttpURLConnection;->setInstanceFollowRedirects(Z)V

    const/16 v2, 0x2328

    .line 3886
    invoke-virtual {p1, v2}, Ljava/net/HttpURLConnection;->setConnectTimeout(I)V

    const/16 v2, 0x61a8

    .line 3887
    invoke-virtual {p1, v2}, Ljava/net/HttpURLConnection;->setReadTimeout(I)V

    const-string v2, "Accept"

    const-string v3, "application/json, text/plain, */*"

    .line 3888
    invoke-virtual {p1, v2, v3}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 3889
    invoke-virtual {p1}, Ljava/net/HttpURLConnection;->getResponseCode()I

    move-result v7

    const/16 v2, 0x190

    if-lt v7, v2, :cond_2

    .line 3890
    invoke-virtual {p1}, Ljava/net/HttpURLConnection;->getErrorStream()Ljava/io/InputStream;

    move-result-object v3

    goto :goto_1

    :cond_2
    invoke-virtual {p1}, Ljava/net/HttpURLConnection;->getInputStream()Ljava/io/InputStream;

    move-result-object v3
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_4

    :goto_1
    if-nez v3, :cond_4

    if-eqz p1, :cond_3

    .line 3908
    :try_start_2
    invoke-virtual {p1}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    :catchall_0
    :cond_3
    return-object v1

    .line 3892
    :cond_4
    :try_start_3
    new-instance v4, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v4}, Ljava/io/ByteArrayOutputStream;-><init>()V

    const/16 v5, 0x4000

    new-array v5, v5, [B

    .line 3894
    :goto_2
    invoke-virtual {v3, v5}, Ljava/io/InputStream;->read([B)I

    move-result v6

    if-lez v6, :cond_5

    invoke-virtual {v4, v5, v0, v6}, Ljava/io/ByteArrayOutputStream;->write([BII)V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_4

    goto :goto_2

    .line 3895
    :cond_5
    :try_start_4
    invoke-virtual {v3}, Ljava/io/InputStream;->close()V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_1

    .line 3896
    :catchall_1
    :try_start_5
    invoke-virtual {p1}, Ljava/net/HttpURLConnection;->getContentType()Ljava/lang/String;

    move-result-object v3

    if-eqz v3, :cond_6

    .line 3897
    invoke-virtual {v3}, Ljava/lang/String;->isEmpty()Z

    move-result v5

    if-eqz v5, :cond_7

    :cond_6
    const-string v3, "application/json; charset=utf-8"

    :cond_7
    const-string v5, "utf-8"

    const/16 v6, 0x3b

    .line 3899
    invoke-virtual {v3, v6}, Ljava/lang/String;->indexOf(I)I

    move-result v6

    if-lez v6, :cond_9

    .line 3900
    invoke-virtual {v3, v0, v6}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3}, Ljava/lang/String;->toLowerCase()Ljava/lang/String;

    move-result-object v6

    const-string v8, "charset="

    invoke-virtual {v6, v8}, Ljava/lang/String;->indexOf(Ljava/lang/String;)I

    move-result v6

    if-ltz v6, :cond_8

    add-int/lit8 v6, v6, 0x8

    invoke-virtual {v3, v6}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v3

    move-object v5, v0

    move-object v6, v3

    goto :goto_3

    :cond_8
    move-object v6, v5

    move-object v5, v0

    goto :goto_3

    :cond_9
    move-object v6, v5

    move-object v5, v3

    .line 3901
    :goto_3
    new-instance v9, Ljava/util/HashMap;

    invoke-direct {v9}, Ljava/util/HashMap;-><init>()V

    const-string v0, "Access-Control-Allow-Origin"

    const-string v3, "*"

    .line 3902
    invoke-interface {v9, v0, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v0, "Cache-Control"

    const-string v3, "no-store"

    .line 3903
    invoke-interface {v9, v0, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 3904
    new-instance v0, Landroid/webkit/WebResourceResponse;

    if-lt v7, v2, :cond_a

    const-string v2, "ERR"

    goto :goto_4

    :cond_a
    const-string v2, "OK"

    :goto_4
    move-object v8, v2

    new-instance v10, Ljava/io/ByteArrayInputStream;

    invoke-virtual {v4}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v2

    invoke-direct {v10, v2}, Ljava/io/ByteArrayInputStream;-><init>([B)V

    move-object v4, v0

    invoke-direct/range {v4 .. v10}, Landroid/webkit/WebResourceResponse;-><init>(Ljava/lang/String;Ljava/lang/String;ILjava/lang/String;Ljava/util/Map;Ljava/io/InputStream;)V
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_4

    if-eqz p1, :cond_b

    .line 3908
    :try_start_6
    invoke-virtual {p1}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_2

    :catchall_2
    :cond_b
    return-object v0

    :catchall_3
    move-object p1, v1

    :catchall_4
    if-eqz p1, :cond_c

    :try_start_7
    invoke-virtual {p1}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_5

    :catchall_5
    :cond_c
    return-object v1
.end method

.method private silongApplyCacheMode(Landroid/webkit/WebView;Ljava/lang/String;)V
    .locals 1

    if-nez p1, :cond_0

    return-void

    .line 3692
    :cond_0
    :try_start_0
    invoke-virtual {p1}, Landroid/webkit/WebView;->getSettings()Landroid/webkit/WebSettings;

    move-result-object p1

    if-nez p1, :cond_1

    return-void

    :cond_1
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3694
    invoke-static {v0, p2}, Lsilong/gay/MainActivity;->-$$Nest$misLocalResource(Lsilong/gay/MainActivity;Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_2

    if-eqz p2, :cond_3

    const-string v0, "file://"

    invoke-virtual {p2, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_2

    const-string v0, "localhost"

    invoke-virtual {p2, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_2

    const-string v0, "127.0.0.1"

    invoke-virtual {p2, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p2

    if-eqz p2, :cond_3

    :cond_2
    iget-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3695
    invoke-static {p2}, Lsilong/gay/MainActivity;->-$$Nest$fgetnoCacheLocal(Lsilong/gay/MainActivity;)Z

    move-result p2

    if-eqz p2, :cond_3

    const/4 p2, 0x1

    invoke-virtual {p1, p2}, Landroid/webkit/WebSettings;->setCacheMode(I)V

    goto :goto_0

    :cond_3
    const/4 p2, -0x1

    .line 3696
    invoke-virtual {p1, p2}, Landroid/webkit/WebSettings;->setCacheMode(I)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :goto_0
    return-void
.end method


# virtual methods
.method synthetic lambda$handleUrlLoading$0$silong-gay-MainActivity$CustomWebViewClient(Ljava/lang/String;Landroid/webkit/WebView;)V
    .locals 1

    .line 0
    :try_start_0
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3754
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgettempAllowedUrls(Lsilong/gay/MainActivity;)Ljava/util/Set;

    move-result-object v0

    invoke-interface {v0, p1}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    invoke-virtual {p2, p1}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;)V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    :catch_0
    return-void
.end method

.method synthetic lambda$handleUrlLoading$1$silong-gay-MainActivity$CustomWebViewClient()V
    .locals 3

    .line 0
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    const-string v1, "\u5df2\u53d6\u6d88\u8bbf\u95ee"

    const/4 v2, 0x0

    .line 3755
    invoke-static {v0, v1, v2}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    invoke-virtual {v0}, Landroid/widget/Toast;->show()V

    return-void
.end method

.method synthetic lambda$onPageFinished$5$silong-gay-MainActivity$CustomWebViewClient()V
    .locals 2

    .line 0
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    iget-object v1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 3997
    invoke-static {v0, v1}, Lsilong/gay/MainActivity;->-$$Nest$mcaptureTabSnapshot(Lsilong/gay/MainActivity;Lsilong/gay/MainActivity$TabInfo;)V

    return-void
.end method

.method synthetic lambda$onPageFinished$6$silong-gay-MainActivity$CustomWebViewClient(Landroid/webkit/WebView;)V
    .locals 3

    .line 0
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iget-object v1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4000
    invoke-static {v1}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentTab(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object v1

    if-ne v0, v1, :cond_6

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4001
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetprefs(Lsilong/gay/MainActivity;)Landroid/content/SharedPreferences;

    move-result-object v0

    const-string v1, "night_mode"

    const/4 v2, 0x0

    invoke-interface {v0, v1, v2}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v0

    if-eqz v0, :cond_0

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$minjectNightMode(Lsilong/gay/MainActivity;)V

    :cond_0
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4002
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$mapplyTextMode(Lsilong/gay/MainActivity;)V

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4003
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$minjectAntiFlickerCSS(Lsilong/gay/MainActivity;)V

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4004
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$minjectMusicMonitor(Lsilong/gay/MainActivity;)V

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4005
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$minjectSeamlessAutoplay(Lsilong/gay/MainActivity;)V

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    iget-object v1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4006
    invoke-static {v0, v1}, Lsilong/gay/MainActivity;->-$$Nest$minjectMediaDetectorForTab(Lsilong/gay/MainActivity;Lsilong/gay/MainActivity$TabInfo;)V

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4007
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$minjectPlaylistAutoplay(Lsilong/gay/MainActivity;)V

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4008
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetadAutoBlockEnabled(Lsilong/gay/MainActivity;)Z

    move-result v0

    if-eqz v0, :cond_1

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetadAggressive(Lsilong/gay/MainActivity;)Z

    move-result v0

    if-eqz v0, :cond_1

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$minjectAdBlockRules(Lsilong/gay/MainActivity;)V

    :cond_1
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4009
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetisMaliDevice(Lsilong/gay/MainActivity;)Z

    move-result v0

    if-eqz v0, :cond_2

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetprefs(Lsilong/gay/MainActivity;)Landroid/content/SharedPreferences;

    move-result-object v0

    const-string v1, "mali_optimization"

    const/4 v2, 0x1

    invoke-interface {v0, v1, v2}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v0

    if-eqz v0, :cond_2

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$mapplyMaliOptimizations(Lsilong/gay/MainActivity;)V

    :cond_2
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4010
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetadPreventJumpEnabled(Lsilong/gay/MainActivity;)Z

    move-result v0

    if-eqz v0, :cond_3

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$minjectPreventAutomaticJumpJS(Lsilong/gay/MainActivity;)V

    :cond_3
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4011
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetadAutoBlockEnabled(Lsilong/gay/MainActivity;)Z

    move-result v0

    if-eqz v0, :cond_4

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$minjectAutoPopupBlockerJS(Lsilong/gay/MainActivity;)V

    :cond_4
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4012
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetswipeJumpBlockEnabled(Lsilong/gay/MainActivity;)Z

    move-result v0

    if-eqz v0, :cond_5

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$minjectSwipeJumpBlockerJS(Lsilong/gay/MainActivity;)V

    :cond_5
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    iget-object v1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4013
    invoke-static {v0, v1}, Lsilong/gay/MainActivity;->-$$Nest$mapplyBlockedSelectors(Lsilong/gay/MainActivity;Lsilong/gay/MainActivity$TabInfo;)V

    .line 4014
    :try_start_0
    invoke-static {p1}, Lsilong/gay/MediaDownloadHelper;->inject(Landroid/webkit/WebView;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4015
    invoke-static {p1, v0}, Lsilong/gay/MainActivity;->-$$Nest$minjectUserScripts(Lsilong/gay/MainActivity;Lsilong/gay/MainActivity$TabInfo;)V

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4016
    invoke-static {p1, v0}, Lsilong/gay/MainActivity;->-$$Nest$minjectAutoTranslate(Lsilong/gay/MainActivity;Lsilong/gay/MainActivity$TabInfo;)V

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4018
    iget-object v0, v0, Lsilong/gay/MainActivity$TabInfo;->id:Ljava/lang/String;

    invoke-static {p1, v0}, Lsilong/gay/MainActivity;->-$$Nest$mtriggerMediaDetectorNow(Lsilong/gay/MainActivity;Ljava/lang/String;)V

    :cond_6
    return-void
.end method

.method synthetic lambda$onReceivedSslError$7$silong-gay-MainActivity$CustomWebViewClient(Ljava/lang/String;Landroid/webkit/SslErrorHandler;)V
    .locals 1

    .line 0
    :try_start_0
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4085
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgettempAllowedUrls(Lsilong/gay/MainActivity;)Ljava/util/Set;

    move-result-object v0

    invoke-interface {v0, p1}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    invoke-virtual {p2}, Landroid/webkit/SslErrorHandler;->proceed()V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    :catch_0
    return-void
.end method

.method synthetic lambda$onReceivedSslError$8$silong-gay-MainActivity$CustomWebViewClient(Landroid/webkit/SslErrorHandler;)V
    .locals 2

    .line 4086
    :try_start_0
    invoke-virtual {p1}, Landroid/webkit/SslErrorHandler;->cancel()V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    :catch_0
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentTab(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object v0

    if-ne p1, v0, :cond_0

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    const-string v0, "\u5df2\u53d6\u6d88\u8bbf\u95ee\u8be5\u7f51\u7ad9"

    const/4 v1, 0x0

    invoke-static {p1, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p1

    invoke-virtual {p1}, Landroid/widget/Toast;->show()V

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentTab(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object p1

    if-eqz p1, :cond_0

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentTab(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object p1

    iget-object p1, p1, Lsilong/gay/MainActivity$TabInfo;->webView:Landroid/webkit/WebView;

    if-eqz p1, :cond_0

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentTab(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object p1

    iget-object p1, p1, Lsilong/gay/MainActivity$TabInfo;->webView:Landroid/webkit/WebView;

    invoke-virtual {p1}, Landroid/webkit/WebView;->canGoBack()Z

    move-result p1

    if-eqz p1, :cond_0

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentTab(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object p1

    iget-object p1, p1, Lsilong/gay/MainActivity$TabInfo;->webView:Landroid/webkit/WebView;

    invoke-virtual {p1}, Landroid/webkit/WebView;->goBack()V

    :cond_0
    return-void
.end method

.method synthetic lambda$onRenderProcessGone$9$silong-gay-MainActivity$CustomWebViewClient()V
    .locals 2

    .line 0
    :try_start_0
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    iget-object v1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4108
    invoke-virtual {v0, v1}, Lsilong/gay/MainActivity;->wbRebuildTab(Lsilong/gay/MainActivity$TabInfo;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    return-void
.end method

.method public onPageCommitVisible(Landroid/webkit/WebView;Ljava/lang/String;)V
    .locals 0

    .line 3960
    invoke-super {p0, p1, p2}, Landroid/webkit/WebViewClient;->onPageCommitVisible(Landroid/webkit/WebView;Ljava/lang/String;)V

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iget-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3961
    invoke-static {p2}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentTab(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object p2

    if-ne p1, p2, :cond_2

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3962
    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetcenterLoadingView(Lsilong/gay/MainActivity;)Landroid/view/View;

    move-result-object p1

    const/16 p2, 0x8

    if-eqz p1, :cond_0

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetcenterLoadingView(Lsilong/gay/MainActivity;)Landroid/view/View;

    move-result-object p1

    invoke-virtual {p1, p2}, Landroid/view/View;->setVisibility(I)V

    :cond_0
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3963
    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetprogressBar(Lsilong/gay/MainActivity;)Landroid/widget/ProgressBar;

    move-result-object p1

    if-eqz p1, :cond_1

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetprogressBar(Lsilong/gay/MainActivity;)Landroid/widget/ProgressBar;

    move-result-object p1

    invoke-virtual {p1, p2}, Landroid/widget/ProgressBar;->setVisibility(I)V

    :cond_1
    :try_start_0
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3964
    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$mhideLoadMask(Lsilong/gay/MainActivity;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :try_start_1
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3965
    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$mhideRetryOverlay(Lsilong/gay/MainActivity;)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    :catchall_1
    :cond_2
    return-void
.end method

.method public onPageFinished(Landroid/webkit/WebView;Ljava/lang/String;)V
    .locals 4

    .line 3971
    invoke-super {p0, p1, p2}, Landroid/webkit/WebViewClient;->onPageFinished(Landroid/webkit/WebView;Ljava/lang/String;)V

    .line 3972
    :try_start_0
    invoke-static {p1}, Lsilong/gay/MediaDownloadHelper;->inject(Landroid/webkit/WebView;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :try_start_1
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3973
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetmainHandler(Lsilong/gay/MainActivity;)Landroid/os/Handler;

    move-result-object v0

    new-instance v1, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda0;

    invoke-direct {v1, p1}, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda0;-><init>(Landroid/webkit/WebView;)V

    const-wide/16 v2, 0x17c

    invoke-virtual {v0, v1, v2, v3}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    :catchall_1
    :try_start_2
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3974
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetmainHandler(Lsilong/gay/MainActivity;)Landroid/os/Handler;

    move-result-object v0

    new-instance v1, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda1;

    invoke-direct {v1, p1}, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda1;-><init>(Landroid/webkit/WebView;)V

    const-wide/16 v2, 0x44c

    invoke-virtual {v0, v1, v2, v3}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_2

    :catchall_2
    :try_start_3
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3975
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetmainHandler(Lsilong/gay/MainActivity;)Landroid/os/Handler;

    move-result-object v0

    new-instance v1, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda2;

    invoke-direct {v1, p1}, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda2;-><init>(Landroid/webkit/WebView;)V

    const-wide/16 v2, 0xa28

    invoke-virtual {v0, v1, v2, v3}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_3

    :catchall_3
    :try_start_4
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3976
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$mhideRetryOverlay(Lsilong/gay/MainActivity;)V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_4

    :catchall_4
    :try_start_5
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    iget-object v1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 3977
    invoke-static {v0, v1}, Lsilong/gay/MainActivity;->-$$Nest$mapplyTabMute(Lsilong/gay/MainActivity;Lsilong/gay/MainActivity$TabInfo;)V
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_5

    :catchall_5
    :try_start_6
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3978
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$mhideLoadMask(Lsilong/gay/MainActivity;)V
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_6

    :catchall_6
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    const/4 v1, 0x0

    .line 3979
    iput v1, v0, Lsilong/gay/MainActivity$TabInfo;->retryCount:I

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iput-boolean v1, v0, Lsilong/gay/MainActivity$TabInfo;->retryExhausted:Z

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iput v1, v0, Lsilong/gay/MainActivity$TabInfo;->lastErrorCode:I

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iput-boolean v1, v0, Lsilong/gay/MainActivity$TabInfo;->isRetrying:Z

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 3980
    iput-boolean v1, v0, Lsilong/gay/MainActivity$TabInfo;->wbLoading:Z

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    const/16 v2, 0x64

    .line 3981
    iput v2, v0, Lsilong/gay/MainActivity$TabInfo;->wbProgress:I

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 3982
    iput-boolean v1, v0, Lsilong/gay/MainActivity$TabInfo;->wbCrashed:Z

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    const/4 v2, 0x0

    .line 3983
    iput-object v2, v0, Lsilong/gay/MainActivity$TabInfo;->wbLastError:Ljava/lang/String;

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3984
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetworkbench(Lsilong/gay/MainActivity;)Lsilong/gay/WorkbenchController;

    move-result-object v0

    if-eqz v0, :cond_0

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetworkbench(Lsilong/gay/MainActivity;)Lsilong/gay/WorkbenchController;

    move-result-object v0

    invoke-virtual {v0}, Lsilong/gay/WorkbenchController;->isOpen()Z

    move-result v0

    if-eqz v0, :cond_0

    :try_start_7
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetworkbench(Lsilong/gay/MainActivity;)Lsilong/gay/WorkbenchController;

    move-result-object v0

    iget-object v2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iget-object v2, v2, Lsilong/gay/MainActivity$TabInfo;->id:Ljava/lang/String;

    invoke-virtual {v0, v2}, Lsilong/gay/WorkbenchController;->onTaskState(Ljava/lang/String;)V
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_7

    :catchall_7
    :cond_0
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3985
    invoke-static {v0, v1}, Lsilong/gay/MainActivity;->-$$Nest$fputsilongAutoFixCount(Lsilong/gay/MainActivity;I)V

    .line 3986
    invoke-virtual {p1}, Landroid/webkit/WebView;->getTitle()Ljava/lang/String;

    move-result-object v0

    if-eqz v0, :cond_1

    .line 3987
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_1

    iget-object v2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iput-object v0, v2, Lsilong/gay/MainActivity$TabInfo;->title:Ljava/lang/String;

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    const/4 v2, 0x1

    iput-boolean v2, v0, Lsilong/gay/MainActivity$TabInfo;->hasRealTitle:Z

    :cond_1
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iget-object v2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3988
    invoke-static {v2}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentTab(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object v2

    if-ne v0, v2, :cond_3

    :try_start_8
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3991
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetisNavBarHidden(Lsilong/gay/MainActivity;)Z

    move-result v0

    if-eqz v0, :cond_2

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetnavBar(Lsilong/gay/MainActivity;)Landroid/widget/LinearLayout;

    move-result-object v0

    if-eqz v0, :cond_2

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetnavBar(Lsilong/gay/MainActivity;)Landroid/widget/LinearLayout;

    move-result-object v0

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->setVisibility(I)V

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0, v1}, Lsilong/gay/MainActivity;->-$$Nest$fputisNavBarHidden(Lsilong/gay/MainActivity;Z)V
    :try_end_8
    .catchall {:try_start_8 .. :try_end_8} :catchall_8

    :catchall_8
    :cond_2
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3993
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetprogressBar(Lsilong/gay/MainActivity;)Landroid/widget/ProgressBar;

    move-result-object v0

    const/16 v1, 0x8

    invoke-virtual {v0, v1}, Landroid/widget/ProgressBar;->setVisibility(I)V

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3995
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetcenterLoadingView(Lsilong/gay/MainActivity;)Landroid/view/View;

    move-result-object v0

    if-eqz v0, :cond_3

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetcenterLoadingView(Lsilong/gay/MainActivity;)Landroid/view/View;

    move-result-object v0

    invoke-virtual {v0, v1}, Landroid/view/View;->setVisibility(I)V

    :cond_3
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3997
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetmainHandler(Lsilong/gay/MainActivity;)Landroid/os/Handler;

    move-result-object v0

    new-instance v1, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda3;

    invoke-direct {v1, p0}, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda3;-><init>(Lsilong/gay/MainActivity$CustomWebViewClient;)V

    const-wide/16 v2, 0x1f4

    invoke-virtual {v0, v1, v2, v3}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3998
    invoke-static {v0, p2}, Lsilong/gay/MainActivity;->-$$Nest$misLocalResource(Lsilong/gay/MainActivity;Ljava/lang/String;)Z

    move-result p2

    if-eqz p2, :cond_4

    return-void

    :cond_4
    iget-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3999
    invoke-static {p2}, Lsilong/gay/MainActivity;->-$$Nest$fgetmainHandler(Lsilong/gay/MainActivity;)Landroid/os/Handler;

    move-result-object p2

    new-instance v0, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda4;

    invoke-direct {v0, p0, p1}, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda4;-><init>(Lsilong/gay/MainActivity$CustomWebViewClient;Landroid/webkit/WebView;)V

    const-wide/16 v1, 0x64

    invoke-virtual {p2, v0, v1, v2}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    return-void
.end method

.method public onPageStarted(Landroid/webkit/WebView;Ljava/lang/String;Landroid/graphics/Bitmap;)V
    .locals 1

    .line 3778
    :try_start_0
    invoke-static {p1}, Lsilong/gay/MediaDownloadHelper;->clearPage(Landroid/webkit/WebView;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    .line 3779
    :catchall_0
    invoke-direct {p0, p1, p2}, Lsilong/gay/MainActivity$CustomWebViewClient;->silongApplyCacheMode(Landroid/webkit/WebView;Ljava/lang/String;)V

    .line 3780
    invoke-super {p0, p1, p2, p3}, Landroid/webkit/WebViewClient;->onPageStarted(Landroid/webkit/WebView;Ljava/lang/String;Landroid/graphics/Bitmap;)V

    invoke-static {p1, p2}, Lsilong/gay/UiV2Helper;->onPageStarted(Landroid/webkit/WebView;Ljava/lang/String;)V

    :try_start_1
    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3783
    invoke-static {p3}, Lsilong/gay/MainActivity;->-$$Nest$fgetisBlockSelectMode(Lsilong/gay/MainActivity;)Z

    move-result p3

    if-eqz p3, :cond_1

    if-eqz p2, :cond_1

    const-string p3, "about:blank"

    invoke-virtual {p2, p3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p3

    if-nez p3, :cond_1

    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p3}, Lsilong/gay/MainActivity;->-$$Nest$fgetsilongBlockSelectUrl(Lsilong/gay/MainActivity;)Ljava/lang/String;

    move-result-object p3

    if-eqz p3, :cond_1

    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p3}, Lsilong/gay/MainActivity;->-$$Nest$fgetsilongBlockSelectUrl(Lsilong/gay/MainActivity;)Ljava/lang/String;

    move-result-object p3

    .line 3784
    invoke-virtual {p2, p3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p3

    if-nez p3, :cond_1

    .line 3785
    invoke-virtual {p1}, Landroid/webkit/WebView;->stopLoading()V

    .line 3786
    invoke-virtual {p1}, Landroid/webkit/WebView;->canGoBack()Z

    move-result p3

    if-eqz p3, :cond_0

    invoke-virtual {p1}, Landroid/webkit/WebView;->goBack()V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    :cond_0
    return-void

    :catchall_1
    :cond_1
    :try_start_2
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3789
    invoke-static {p1, p2}, Lsilong/gay/MainActivity;->-$$Nest$msilongHandlePreLinkReturn(Lsilong/gay/MainActivity;Ljava/lang/String;)Z

    move-result p1
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_2

    if-eqz p1, :cond_2

    return-void

    :catchall_2
    :cond_2
    :try_start_3
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3790
    invoke-static {p1, p2}, Lsilong/gay/MainActivity;->-$$Nest$msilongBlockedGoBack(Lsilong/gay/MainActivity;Ljava/lang/String;)Z

    move-result p1
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_3

    if-eqz p1, :cond_3

    return-void

    :catchall_3
    :cond_3
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 3791
    iget-boolean p1, p1, Lsilong/gay/MainActivity$TabInfo;->isHomeTab:Z

    if-nez p1, :cond_4

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iput-object p2, p1, Lsilong/gay/MainActivity$TabInfo;->url:Ljava/lang/String;

    :cond_4
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    const/4 p3, 0x0

    .line 3792
    iput-boolean p3, p1, Lsilong/gay/MainActivity$TabInfo;->hasRealTitle:Z

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    const/4 v0, 0x1

    .line 3793
    iput-boolean v0, p1, Lsilong/gay/MainActivity$TabInfo;->wbLoading:Z

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 3794
    iput p3, p1, Lsilong/gay/MainActivity$TabInfo;->wbProgress:I

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    const/4 v0, 0x0

    .line 3795
    iput-object v0, p1, Lsilong/gay/MainActivity$TabInfo;->wbLastError:Ljava/lang/String;

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 3796
    iput-boolean p3, p1, Lsilong/gay/MainActivity$TabInfo;->wbCrashed:Z

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3797
    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetworkbench(Lsilong/gay/MainActivity;)Lsilong/gay/WorkbenchController;

    move-result-object p1

    if-eqz p1, :cond_5

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetworkbench(Lsilong/gay/MainActivity;)Lsilong/gay/WorkbenchController;

    move-result-object p1

    invoke-virtual {p1}, Lsilong/gay/WorkbenchController;->isOpen()Z

    move-result p1

    if-eqz p1, :cond_5

    :try_start_4
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetworkbench(Lsilong/gay/MainActivity;)Lsilong/gay/WorkbenchController;

    move-result-object p1

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iget-object v0, v0, Lsilong/gay/MainActivity$TabInfo;->id:Ljava/lang/String;

    invoke-virtual {p1, v0}, Lsilong/gay/WorkbenchController;->onTaskState(Ljava/lang/String;)V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_4

    :catchall_4
    :cond_5
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3798
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentTab(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object v0

    if-ne p1, v0, :cond_8

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3799
    invoke-static {p1, p2}, Lsilong/gay/MainActivity;->-$$Nest$fputcurrentUrl(Lsilong/gay/MainActivity;Ljava/lang/String;)V

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3800
    invoke-static {p1, p3}, Lsilong/gay/MainActivity;->-$$Nest$fputisPageLoadError(Lsilong/gay/MainActivity;Z)V

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3801
    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetisShowingErrorPage(Lsilong/gay/MainActivity;)Z

    move-result p1

    if-eqz p1, :cond_6

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$mhideCustomError(Lsilong/gay/MainActivity;)V

    :cond_6
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3802
    invoke-static {p1, p2}, Lsilong/gay/MainActivity;->-$$Nest$maddToHistory(Lsilong/gay/MainActivity;Ljava/lang/String;)V

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3805
    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetcenterLoadingView(Lsilong/gay/MainActivity;)Landroid/view/View;

    move-result-object p1

    const/16 p2, 0x8

    if-eqz p1, :cond_7

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetcenterLoadingView(Lsilong/gay/MainActivity;)Landroid/view/View;

    move-result-object p1

    invoke-virtual {p1, p2}, Landroid/view/View;->setVisibility(I)V

    :cond_7
    :try_start_5
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3806
    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$mhideLoadMask(Lsilong/gay/MainActivity;)V
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_5

    :catchall_5
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3807
    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetprogressBar(Lsilong/gay/MainActivity;)Landroid/widget/ProgressBar;

    move-result-object p1

    invoke-virtual {p1, p2}, Landroid/widget/ProgressBar;->setVisibility(I)V

    :cond_8
    return-void
.end method

.method public onReceivedClientCertRequest(Landroid/webkit/WebView;Landroid/webkit/ClientCertRequest;)V
    .locals 0

    const/4 p1, 0x0

    .line 4090
    :try_start_0
    invoke-virtual {p2, p1, p1}, Landroid/webkit/ClientCertRequest;->proceed(Ljava/security/PrivateKey;[Ljava/security/cert/X509Certificate;)V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    :catch_0
    return-void
.end method

.method public onReceivedError(Landroid/webkit/WebView;ILjava/lang/String;Ljava/lang/String;)V
    .locals 4

    if-eqz p4, :cond_0

    :try_start_0
    const-string v0, "https://haku-gen.github.io/Gay.Pro/"

    .line 4047
    invoke-virtual {p4, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4048
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$mgetCurrentHomeUrl(Lsilong/gay/MainActivity;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p1, v0}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    return-void

    .line 4052
    :catchall_0
    :cond_0
    invoke-super {p0, p1, p2, p3, p4}, Landroid/webkit/WebViewClient;->onReceivedError(Landroid/webkit/WebView;ILjava/lang/String;Ljava/lang/String;)V

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4053
    iput p2, p1, Lsilong/gay/MainActivity$TabInfo;->lastErrorCode:I

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4054
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u52a0\u8f7d\u5f02\u5e38\uff1a"

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const-string v1, "\u7f51\u7edc\u5f02\u5e38"

    if-nez p3, :cond_1

    move-object v2, v1

    goto :goto_0

    :cond_1
    move-object v2, p3

    :goto_0
    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v2, "\uff08"

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p2

    const-string v0, "\uff09"

    invoke-virtual {p2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    iput-object p2, p1, Lsilong/gay/MainActivity$TabInfo;->wbLastError:Ljava/lang/String;

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4055
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    iput-wide v2, p1, Lsilong/gay/MainActivity$TabInfo;->wbLastErrorAt:J

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    const/4 p2, 0x0

    .line 4056
    iput-boolean p2, p1, Lsilong/gay/MainActivity$TabInfo;->wbLoading:Z

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4057
    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetworkbench(Lsilong/gay/MainActivity;)Lsilong/gay/WorkbenchController;

    move-result-object p1

    if-eqz p1, :cond_2

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetworkbench(Lsilong/gay/MainActivity;)Lsilong/gay/WorkbenchController;

    move-result-object p1

    invoke-virtual {p1}, Lsilong/gay/WorkbenchController;->isOpen()Z

    move-result p1

    if-eqz p1, :cond_2

    :try_start_1
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetworkbench(Lsilong/gay/MainActivity;)Lsilong/gay/WorkbenchController;

    move-result-object p1

    iget-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iget-object p2, p2, Lsilong/gay/MainActivity$TabInfo;->id:Ljava/lang/String;

    invoke-virtual {p1, p2}, Lsilong/gay/WorkbenchController;->onTaskState(Ljava/lang/String;)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    :catchall_1
    :cond_2
    :try_start_2
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4058
    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$mhideLoadMask(Lsilong/gay/MainActivity;)V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_2

    :catchall_2
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iget-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4059
    invoke-static {p2}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentTab(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object p2

    if-ne p1, p2, :cond_4

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    if-eqz p4, :cond_3

    goto :goto_1

    :cond_3
    iget-object p4, p1, Lsilong/gay/MainActivity$TabInfo;->url:Ljava/lang/String;

    :goto_1
    iput-object p4, p1, Lsilong/gay/MainActivity$TabInfo;->retryUrl:Ljava/lang/String;

    :cond_4
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    iget-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    if-eqz p3, :cond_5

    goto :goto_2

    :cond_5
    move-object p3, v1

    :goto_2
    const/4 p4, 0x1

    .line 4060
    invoke-static {p1, p2, p4, p3}, Lsilong/gay/MainActivity;->-$$Nest$mscheduleAutoRetry(Lsilong/gay/MainActivity;Lsilong/gay/MainActivity$TabInfo;ZLjava/lang/String;)V

    return-void
.end method

.method public onReceivedError(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;Landroid/webkit/WebResourceError;)V
    .locals 4

    .line 4025
    invoke-super {p0, p1, p2, p3}, Landroid/webkit/WebViewClient;->onReceivedError(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;Landroid/webkit/WebResourceError;)V

    .line 4026
    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->isForMainFrame()Z

    move-result p1

    if-eqz p1, :cond_5

    const/4 p1, 0x0

    const-string v0, "\u7f51\u7edc\u5f02\u5e38"

    if-eqz p3, :cond_0

    .line 4029
    invoke-virtual {p3}, Landroid/webkit/WebResourceError;->getErrorCode()I

    move-result v1

    .line 4030
    invoke-virtual {p3}, Landroid/webkit/WebResourceError;->getDescription()Ljava/lang/CharSequence;

    move-result-object p3

    if-eqz p3, :cond_1

    .line 4031
    invoke-virtual {p3}, Ljava/lang/Object;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_0

    :cond_0
    move v1, p1

    :cond_1
    :goto_0
    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4033
    iput v1, p3, Lsilong/gay/MainActivity$TabInfo;->lastErrorCode:I

    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4034
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "\u52a0\u8f7d\u5f02\u5e38\uff1a"

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v3, "\uff08"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, "\uff09"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    iput-object v1, p3, Lsilong/gay/MainActivity$TabInfo;->wbLastError:Ljava/lang/String;

    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4035
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v1

    iput-wide v1, p3, Lsilong/gay/MainActivity$TabInfo;->wbLastErrorAt:J

    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4036
    iput-boolean p1, p3, Lsilong/gay/MainActivity$TabInfo;->wbLoading:Z

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4037
    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetworkbench(Lsilong/gay/MainActivity;)Lsilong/gay/WorkbenchController;

    move-result-object p1

    if-eqz p1, :cond_2

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetworkbench(Lsilong/gay/MainActivity;)Lsilong/gay/WorkbenchController;

    move-result-object p1

    invoke-virtual {p1}, Lsilong/gay/WorkbenchController;->isOpen()Z

    move-result p1

    if-eqz p1, :cond_2

    :try_start_0
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetworkbench(Lsilong/gay/MainActivity;)Lsilong/gay/WorkbenchController;

    move-result-object p1

    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iget-object p3, p3, Lsilong/gay/MainActivity$TabInfo;->id:Ljava/lang/String;

    invoke-virtual {p1, p3}, Lsilong/gay/WorkbenchController;->onTaskState(Ljava/lang/String;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    :cond_2
    :try_start_1
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4038
    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$mhideLoadMask(Lsilong/gay/MainActivity;)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    :catchall_1
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4039
    invoke-static {p3}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentTab(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object p3

    if-ne p1, p3, :cond_4

    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getUrl()Landroid/net/Uri;

    move-result-object p1

    if-eqz p1, :cond_3

    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getUrl()Landroid/net/Uri;

    move-result-object p1

    invoke-virtual {p1}, Landroid/net/Uri;->toString()Ljava/lang/String;

    move-result-object p1

    goto :goto_1

    :cond_3
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iget-object p1, p1, Lsilong/gay/MainActivity$TabInfo;->url:Ljava/lang/String;

    :goto_1
    iget-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iput-object p1, p2, Lsilong/gay/MainActivity$TabInfo;->retryUrl:Ljava/lang/String;

    :cond_4
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    iget-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    const/4 p3, 0x1

    .line 4040
    invoke-static {p1, p2, p3, v0}, Lsilong/gay/MainActivity;->-$$Nest$mscheduleAutoRetry(Lsilong/gay/MainActivity;Lsilong/gay/MainActivity$TabInfo;ZLjava/lang/String;)V

    :cond_5
    return-void
.end method

.method public onReceivedHttpError(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;Landroid/webkit/WebResourceResponse;)V
    .locals 2

    .line 4065
    invoke-super {p0, p1, p2, p3}, Landroid/webkit/WebViewClient;->onReceivedHttpError(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;Landroid/webkit/WebResourceResponse;)V

    .line 4066
    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->isForMainFrame()Z

    move-result p1

    if-eqz p1, :cond_3

    if-eqz p3, :cond_0

    .line 4067
    invoke-virtual {p3}, Landroid/webkit/WebResourceResponse;->getStatusCode()I

    move-result p1

    goto :goto_0

    :cond_0
    const/4 p1, 0x0

    :goto_0
    const/16 p3, 0x1f4

    if-lt p1, p3, :cond_3

    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4071
    iput p1, p3, Lsilong/gay/MainActivity$TabInfo;->lastErrorCode:I

    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4072
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentTab(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object v0

    if-ne p3, v0, :cond_2

    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getUrl()Landroid/net/Uri;

    move-result-object p3

    if-eqz p3, :cond_1

    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getUrl()Landroid/net/Uri;

    move-result-object p2

    invoke-virtual {p2}, Landroid/net/Uri;->toString()Ljava/lang/String;

    move-result-object p2

    goto :goto_1

    :cond_1
    iget-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iget-object p2, p2, Lsilong/gay/MainActivity$TabInfo;->url:Ljava/lang/String;

    :goto_1
    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iput-object p2, p3, Lsilong/gay/MainActivity$TabInfo;->retryUrl:Ljava/lang/String;

    :cond_2
    iget-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4073
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "HTTP "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    const/4 v0, 0x1

    invoke-static {p2, p3, v0, p1}, Lsilong/gay/MainActivity;->-$$Nest$mscheduleAutoRetry(Lsilong/gay/MainActivity;Lsilong/gay/MainActivity$TabInfo;ZLjava/lang/String;)V

    :cond_3
    return-void
.end method

.method public onReceivedSslError(Landroid/webkit/WebView;Landroid/webkit/SslErrorHandler;Landroid/net/http/SslError;)V
    .locals 2

    if-eqz p3, :cond_0

    .line 4080
    invoke-virtual {p3}, Landroid/net/http/SslError;->getUrl()Ljava/lang/String;

    move-result-object p1

    goto :goto_0

    :cond_0
    const/4 p1, 0x0

    :goto_0
    if-nez p1, :cond_1

    .line 4081
    :try_start_0
    invoke-virtual {p2}, Landroid/webkit/SslErrorHandler;->cancel()V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    :catch_0
    return-void

    :cond_1
    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4082
    invoke-static {p3, p1}, Lsilong/gay/MainActivity;->-$$Nest$misDomainWhitelisted(Lsilong/gay/MainActivity;Ljava/lang/String;)Z

    move-result p3

    if-nez p3, :cond_3

    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p3}, Lsilong/gay/MainActivity;->-$$Nest$fgettempAllowedUrls(Lsilong/gay/MainActivity;)Ljava/util/Set;

    move-result-object p3

    invoke-interface {p3, p1}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result p3

    if-eqz p3, :cond_2

    goto :goto_2

    :cond_2
    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4083
    invoke-static {p3, p1}, Lsilong/gay/MainActivity;->-$$Nest$misDomainInRiskList(Lsilong/gay/MainActivity;Ljava/lang/String;)Z

    move-result p3

    goto :goto_1

    :try_start_1
    invoke-virtual {p2}, Landroid/webkit/SslErrorHandler;->proceed()V
    :try_end_1
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_1} :catch_1

    :catch_1
    return-void

    :goto_1
    iget-object p3, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4084
    new-instance v0, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda8;

    invoke-direct {v0, p0, p1, p2}, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda8;-><init>(Lsilong/gay/MainActivity$CustomWebViewClient;Ljava/lang/String;Landroid/webkit/SslErrorHandler;)V

    new-instance v1, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda9;

    invoke-direct {v1, p0, p2}, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda9;-><init>(Lsilong/gay/MainActivity$CustomWebViewClient;Landroid/webkit/SslErrorHandler;)V

    const-string p2, "SSL \u8bc1\u4e66\u65e0\u6548\u6216\u4e0d\u53d7\u4fe1\u4efb"

    invoke-static {p3, p1, p2, v0, v1}, Lsilong/gay/MainActivity;->-$$Nest$mshowRiskDialog(Lsilong/gay/MainActivity;Ljava/lang/String;Ljava/lang/String;Ljava/lang/Runnable;Ljava/lang/Runnable;)V

    return-void

    .line 4082
    :cond_3
    :goto_2
    :try_start_2
    invoke-virtual {p2}, Landroid/webkit/SslErrorHandler;->proceed()V
    :try_end_2
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_2} :catch_2

    :catch_2
    return-void
.end method

.method public onRenderProcessGone(Landroid/webkit/WebView;Landroid/webkit/RenderProcessGoneDetail;)Z
    .locals 4

    const/4 v0, 0x0

    const/4 v1, 0x1

    if-eqz p2, :cond_0

    .line 4097
    :try_start_0
    invoke-virtual {p2}, Landroid/webkit/RenderProcessGoneDetail;->didCrash()Z

    move-result p2
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    if-eqz p2, :cond_0

    :catchall_0
    move p2, v1

    goto :goto_0

    :cond_0
    move p2, v0

    :goto_0
    iget-object v2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4098
    iput-boolean v1, v2, Lsilong/gay/MainActivity$TabInfo;->wbCrashed:Z

    iget-object v2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4099
    iput-boolean v0, v2, Lsilong/gay/MainActivity$TabInfo;->wbLoading:Z

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    const/16 v2, 0x64

    .line 4100
    iput v2, v0, Lsilong/gay/MainActivity$TabInfo;->wbProgress:I

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4101
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "\u6e32\u67d3\u8fdb\u7a0b"

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    if-eqz p2, :cond_1

    const-string p2, "\u5d29\u6e83"

    goto :goto_1

    :cond_1
    const-string p2, "\u5185\u5b58\u4e0d\u8db3"

    :goto_1
    invoke-virtual {v2, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    const-string v2, "\uff0c\u5df2\u9694\u79bb\uff1b\u53ef\u5355\u72ec\u91cd\u542f"

    invoke-virtual {p2, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    iput-object p2, v0, Lsilong/gay/MainActivity$TabInfo;->wbLastError:Ljava/lang/String;

    iget-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4102
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    iput-wide v2, p2, Lsilong/gay/MainActivity$TabInfo;->wbLastErrorAt:J

    :try_start_1
    iget-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4103
    invoke-static {p2}, Lsilong/gay/MainActivity;->-$$Nest$fgetworkbench(Lsilong/gay/MainActivity;)Lsilong/gay/WorkbenchController;

    move-result-object p2

    if-eqz p2, :cond_2

    iget-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p2}, Lsilong/gay/MainActivity;->-$$Nest$fgetworkbench(Lsilong/gay/MainActivity;)Lsilong/gay/WorkbenchController;

    move-result-object p2

    invoke-virtual {p2}, Lsilong/gay/WorkbenchController;->isOpen()Z

    move-result p2

    if-eqz p2, :cond_2

    iget-object p2, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {p2}, Lsilong/gay/MainActivity;->-$$Nest$fgetworkbench(Lsilong/gay/MainActivity;)Lsilong/gay/WorkbenchController;

    move-result-object p2

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iget-object v0, v0, Lsilong/gay/MainActivity$TabInfo;->id:Ljava/lang/String;

    invoke-virtual {p2, v0}, Lsilong/gay/WorkbenchController;->onTaskCrashed(Ljava/lang/String;)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    .line 4104
    :catchall_1
    :cond_2
    :try_start_2
    invoke-virtual {p1}, Landroid/webkit/WebView;->getParent()Landroid/view/ViewParent;

    move-result-object p2

    instance-of p2, p2, Landroid/view/ViewGroup;

    if-eqz p2, :cond_3

    invoke-virtual {p1}, Landroid/webkit/WebView;->getParent()Landroid/view/ViewParent;

    move-result-object p2

    check-cast p2, Landroid/view/ViewGroup;

    invoke-virtual {p2, p1}, Landroid/view/ViewGroup;->removeView(Landroid/view/View;)V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_2

    :catchall_2
    :cond_3
    const/4 p2, 0x0

    .line 4105
    :try_start_3
    invoke-virtual {p1, p2}, Landroid/webkit/WebView;->setWebViewClient(Landroid/webkit/WebViewClient;)V

    invoke-virtual {p1, p2}, Landroid/webkit/WebView;->setWebChromeClient(Landroid/webkit/WebChromeClient;)V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_3

    .line 4106
    :catchall_3
    :try_start_4
    invoke-virtual {p1}, Landroid/webkit/WebView;->destroy()V
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_4

    :catchall_4
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    .line 4107
    iget-object v0, v0, Lsilong/gay/MainActivity$TabInfo;->webView:Landroid/webkit/WebView;

    if-ne v0, p1, :cond_4

    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->tab:Lsilong/gay/MainActivity$TabInfo;

    iput-object p2, p1, Lsilong/gay/MainActivity$TabInfo;->webView:Landroid/webkit/WebView;

    :cond_4
    iget-object p1, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 4108
    invoke-static {p1}, Lsilong/gay/MainActivity;->-$$Nest$fgetmainHandler(Lsilong/gay/MainActivity;)Landroid/os/Handler;

    move-result-object p1

    new-instance p2, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda5;

    invoke-direct {p2, p0}, Lsilong/gay/MainActivity$CustomWebViewClient$$ExternalSyntheticLambda5;-><init>(Lsilong/gay/MainActivity$CustomWebViewClient;)V

    const-wide/16 v2, 0x1f4

    invoke-virtual {p1, p2, v2, v3}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    return v1
.end method

.method public shouldInterceptRequest(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;)Landroid/webkit/WebResourceResponse;
    .locals 7

    invoke-static {p1, p2}, Lsilong/gay/UiV2Helper;->interceptHome(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;)Landroid/webkit/WebResourceResponse;

    move-result-object v0

    if-eqz v0, :cond_0

    return-object v0

    :cond_0
    invoke-static {p1, p2}, Lsilong/gay/UiV2Helper;->interceptMainFrame(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;)Landroid/webkit/WebResourceResponse;

    move-result-object v0

    if-eqz v0, :cond_1

    return-object v0

    :cond_1
    # 11.3.22：主站/仓库全路径直连，跳过无图模式、文字模式、广告拦截等所有本地过滤，保证软件内与网页完全一致
    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getUrl()Landroid/net/Uri;

    move-result-object v0

    invoke-virtual {v0}, Landroid/net/Uri;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lsilong/gay/MainActivity;->isSilongProtectedUrl(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_slmain_protected_pass

    const/4 v0, 0x0

    return-object v0

    :cond_slmain_protected_pass
    const-string v0, "?"

    const-string v1, "\u62e6\u622a\uff1a"

    .line 3914
    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getUrl()Landroid/net/Uri;

    move-result-object v2

    invoke-virtual {v2}, Landroid/net/Uri;->toString()Ljava/lang/String;

    move-result-object v2

    .line 3915
    :try_start_0
    invoke-static {p1, v2}, Lsilong/gay/MediaDownloadHelper;->recordNetworkResource(Landroid/webkit/WebView;Ljava/lang/String;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    .line 3917
    :catchall_0
    :try_start_1
    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getUrl()Landroid/net/Uri;

    move-result-object v3

    invoke-virtual {v3}, Landroid/net/Uri;->getHost()Ljava/lang/String;

    move-result-object v3

    .line 3918
    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getUrl()Landroid/net/Uri;

    move-result-object v4

    invoke-virtual {v4}, Landroid/net/Uri;->getPath()Ljava/lang/String;

    move-result-object v4

    const-string v5, "haku-gen.github.io"

    .line 3919
    invoke-virtual {v5, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_4

    if-eqz v4, :cond_4

    const-string v3, "/api/"

    invoke-virtual {v4, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_2

    const-string v3, "/api"

    invoke-virtual {v4, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_2

    const-string v3, "/localai"

    invoke-virtual {v4, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_4

    .line 3920
    :cond_2
    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getUrl()Landroid/net/Uri;

    move-result-object v3

    invoke-virtual {v3}, Landroid/net/Uri;->getEncodedQuery()Ljava/lang/String;

    move-result-object v3

    .line 3921
    new-instance v5, Ljava/lang/StringBuilder;

    invoke-direct {v5}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v5, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    if-eqz v3, :cond_3

    invoke-virtual {v3}, Ljava/lang/String;->isEmpty()Z

    move-result v5

    if-nez v5, :cond_3

    new-instance v5, Ljava/lang/StringBuilder;

    invoke-direct {v5, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v5, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_0

    :cond_3
    const-string v0, ""

    :goto_0
    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {p0, v0}, Lsilong/gay/MainActivity$CustomWebViewClient;->proxyLocalApiRequest(Ljava/lang/String;)Landroid/webkit/WebResourceResponse;

    move-result-object v0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    if-eqz v0, :cond_4

    return-object v0

    :catchall_1
    :cond_4
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3926
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetadNetBlockEnabled(Lsilong/gay/MainActivity;)Z

    move-result v0

    const-string v3, "text/plain"

    const-string v4, "UTF-8"

    const/4 v5, 0x0

    if-eqz v0, :cond_5

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetadAggressive(Lsilong/gay/MainActivity;)Z

    move-result v0

    if-eqz v0, :cond_5

    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->isForMainFrame()Z

    move-result v0

    if-nez v0, :cond_5

    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetblockedWebsites(Lsilong/gay/MainActivity;)Ljava/util/Set;

    move-result-object v0

    iget-object v6, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v6}, Lsilong/gay/MainActivity;->-$$Nest$fgetadWhitelist(Lsilong/gay/MainActivity;)Ljava/util/Set;

    move-result-object v6

    invoke-static {v2, v0, v6}, Lsilong/gay/SilongAdRules;->isBlocked(Ljava/lang/String;Ljava/util/Collection;Ljava/util/Collection;)Z

    move-result v0

    if-eqz v0, :cond_5

    :try_start_2
    const-string p1, "SilongAdNet"

    .line 3927
    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p2, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-static {p1, p2}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_2

    .line 3928
    :catchall_2
    new-instance p1, Landroid/webkit/WebResourceResponse;

    new-instance p2, Ljava/io/ByteArrayInputStream;

    new-array v0, v5, [B

    invoke-direct {p2, v0}, Ljava/io/ByteArrayInputStream;-><init>([B)V

    invoke-direct {p1, v3, v4, p2}, Landroid/webkit/WebResourceResponse;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/io/InputStream;)V

    return-object p1

    :cond_5
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3930
    invoke-static {v0, v2}, Lsilong/gay/MainActivity;->-$$Nest$misLocalResource(Lsilong/gay/MainActivity;Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_6

    invoke-super {p0, p1, p2}, Landroid/webkit/WebViewClient;->shouldInterceptRequest(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;)Landroid/webkit/WebResourceResponse;

    move-result-object p1

    return-object p1

    :cond_6
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3931
    invoke-static {v0, v2}, Lsilong/gay/MainActivity;->-$$Nest$misDomainInRiskList(Lsilong/gay/MainActivity;Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_7

    new-instance p1, Landroid/webkit/WebResourceResponse;

    new-instance p2, Ljava/io/ByteArrayInputStream;

    new-array v0, v5, [B

    invoke-direct {p2, v0}, Ljava/io/ByteArrayInputStream;-><init>([B)V

    invoke-direct {p1, v3, v4, p2}, Landroid/webkit/WebResourceResponse;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/io/InputStream;)V

    return-object p1

    :cond_7
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3932
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetprefs(Lsilong/gay/MainActivity;)Landroid/content/SharedPreferences;

    move-result-object v0

    const-string v1, "image_loading"

    const/4 v6, 0x1

    invoke-interface {v0, v1, v6}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v0

    if-nez v0, :cond_9

    .line 3933
    invoke-virtual {v2}, Ljava/lang/String;->toLowerCase()Ljava/lang/String;

    move-result-object v0

    const-string v1, ".jpg"

    .line 3934
    invoke-virtual {v0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_8

    const-string v1, ".jpeg"

    invoke-virtual {v0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_8

    const-string v1, ".png"

    invoke-virtual {v0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_8

    const-string v1, ".gif"

    invoke-virtual {v0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_8

    const-string v1, ".bmp"

    .line 3935
    invoke-virtual {v0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_8

    const-string v1, ".webp"

    invoke-virtual {v0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_8

    const-string v1, ".svg"

    invoke-virtual {v0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_8

    const-string v1, ".ico"

    invoke-virtual {v0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_8

    const-string v1, "/image/"

    .line 3936
    invoke-virtual {v0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_8

    const-string v1, "/img/"

    invoke-virtual {v0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_9

    .line 3937
    :cond_8
    new-instance p1, Landroid/webkit/WebResourceResponse;

    new-instance p2, Ljava/io/ByteArrayInputStream;

    new-array v0, v5, [B

    invoke-direct {p2, v0}, Ljava/io/ByteArrayInputStream;-><init>([B)V

    const-string v0, "image/png"

    invoke-direct {p1, v0, v4, p2}, Landroid/webkit/WebResourceResponse;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/io/InputStream;)V

    return-object p1

    :cond_9
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3940
    invoke-static {v0}, Lsilong/gay/MainActivity;->-$$Nest$fgetprefs(Lsilong/gay/MainActivity;)Landroid/content/SharedPreferences;

    move-result-object v0

    const-string v1, "text_mode"

    invoke-interface {v0, v1, v5}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v0

    if-eqz v0, :cond_a

    .line 3941
    invoke-virtual {v2}, Ljava/lang/String;->toLowerCase()Ljava/lang/String;

    move-result-object v0

    const-string v1, ".html"

    .line 3942
    invoke-virtual {v0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_a

    const-string v1, ".htm"

    invoke-virtual {v0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_a

    const-string v1, ".css"

    invoke-virtual {v0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_a

    const-string v1, ".js"

    invoke-virtual {v0, v1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_a

    .line 3943
    new-instance p1, Landroid/webkit/WebResourceResponse;

    new-instance p2, Ljava/io/ByteArrayInputStream;

    new-array v0, v5, [B

    invoke-direct {p2, v0}, Ljava/io/ByteArrayInputStream;-><init>([B)V

    invoke-direct {p1, v3, v4, p2}, Landroid/webkit/WebResourceResponse;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/io/InputStream;)V

    return-object p1

    :cond_a
    iget-object v0, p0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3946
    invoke-static {v0, p1}, Lsilong/gay/MainActivity;->-$$Nest$mfindTabByWebView(Lsilong/gay/MainActivity;Landroid/webkit/WebView;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object v0

    if-eqz v0, :cond_c

    .line 3947
    iget-boolean v0, v0, Lsilong/gay/MainActivity$TabInfo;->acceleratorEnabled:Z

    if-eqz v0, :cond_c

    invoke-static {}, Lsilong/gay/TempoRuntime;->isEnabled()Z

    move-result v0

    if-eqz v0, :cond_c

    if-eqz p2, :cond_c

    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getUrl()Landroid/net/Uri;

    move-result-object v0

    if-eqz v0, :cond_c

    .line 3948
    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getUrl()Landroid/net/Uri;

    move-result-object v0

    invoke-virtual {v0}, Landroid/net/Uri;->toString()Ljava/lang/String;

    move-result-object v0

    const-string v1, "http://"

    .line 3949
    invoke-virtual {v0, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_b

    const-string v1, "https://"

    invoke-virtual {v0, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_c

    .line 3950
    :cond_b
    invoke-static {p2}, Lsilong/gay/TabAcceleratorRouter;->fetchRequest(Landroid/webkit/WebResourceRequest;)Landroid/webkit/WebResourceResponse;

    move-result-object v0

    if-eqz v0, :cond_c

    return-object v0

    .line 3954
    :cond_c
    invoke-super {p0, p1, p2}, Landroid/webkit/WebViewClient;->shouldInterceptRequest(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;)Landroid/webkit/WebResourceResponse;

    move-result-object p1

    return-object p1
.end method

.method public shouldInterceptRequest(Landroid/webkit/WebView;Ljava/lang/String;)Landroid/webkit/WebResourceResponse;
    .locals 23

    move-object/from16 v0, p1

    move-object/from16 v1, p2

    invoke-static {v0, v1}, Lsilong/gay/UiV2Helper;->interceptHomeUrl(Landroid/webkit/WebView;Ljava/lang/String;)Landroid/webkit/WebResourceResponse;

    move-result-object v0

    if-eqz v0, :cond_0

    return-object v0

    :cond_0
    invoke-static/range {p1 .. p2}, Lsilong/gay/UiV2Helper;->interceptMainFrameUrl(Landroid/webkit/WebView;Ljava/lang/String;)Landroid/webkit/WebResourceResponse;

    move-result-object v2

    if-eqz v2, :cond_1

    return-object v2

    :cond_1
    # 11.3.22：主站/仓库全路径直连，跳过所有本地过滤
    move-object/from16 v0, p2

    invoke-static {v0}, Lsilong/gay/MainActivity;->isSilongProtectedUrl(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_slmain_protected_pass_str

    const/4 v0, 0x0

    return-object v0

    :cond_slmain_protected_pass_str
    move-object/from16 v0, p0

    move-object/from16 v1, p2

    const-string v2, "application/json"

    const-string v3, "text/html"

    const-string v4, "application/javascript"

    const-string v5, ".json"

    const-string v6, "text/css"

    const-string v7, ".svg"

    const-string v8, ".png"

    const-string v9, ".htm"

    const-string v10, ".jpeg"

    const-string v11, "image/png"

    const-string v12, ".html"

    const-string v13, ".jpg"

    const-string v14, ".js"

    const-string v15, ".css"

    .line 3813
    :try_start_0
    invoke-static/range {p1 .. p2}, Lsilong/gay/MediaDownloadHelper;->recordNetworkResource(Landroid/webkit/WebView;Ljava/lang/String;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :catchall_0
    move-object/from16 v16, v2

    iget-object v2, v0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3815
    invoke-static {v2}, Lsilong/gay/MainActivity;->-$$Nest$fgetadNetBlockEnabled(Lsilong/gay/MainActivity;)Z

    move-result v2

    move-object/from16 v17, v3

    const-string v3, "text/plain"

    move-object/from16 v18, v4

    const-string v4, "UTF-8"

    if-eqz v2, :cond_4

    iget-object v2, v0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v2}, Lsilong/gay/MainActivity;->-$$Nest$fgetadAggressive(Lsilong/gay/MainActivity;)Z

    move-result v2

    if-eqz v2, :cond_4

    .line 3816
    invoke-static/range {p2 .. p2}, Lsilong/gay/SilongAdRules;->hostOf(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    move-object/from16 v19, v6

    iget-object v6, v0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3817
    invoke-static {v6}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentTab(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object v6

    if-eqz v6, :cond_2

    iget-object v6, v0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v6}, Lsilong/gay/MainActivity;->-$$Nest$fgetcurrentTab(Lsilong/gay/MainActivity;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object v6

    iget-object v6, v6, Lsilong/gay/MainActivity$TabInfo;->url:Ljava/lang/String;

    invoke-static {v6}, Lsilong/gay/SilongAdRules;->hostOf(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v6

    goto :goto_0

    :cond_2
    const/4 v6, 0x0

    :goto_0
    if-eqz v2, :cond_5

    if-eqz v6, :cond_3

    .line 3818
    invoke-virtual {v2, v6}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_5

    :cond_3
    iget-object v2, v0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v2}, Lsilong/gay/MainActivity;->-$$Nest$fgetblockedWebsites(Lsilong/gay/MainActivity;)Ljava/util/Set;

    move-result-object v2

    iget-object v6, v0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v6}, Lsilong/gay/MainActivity;->-$$Nest$fgetadWhitelist(Lsilong/gay/MainActivity;)Ljava/util/Set;

    move-result-object v6

    invoke-static {v1, v2, v6}, Lsilong/gay/SilongAdRules;->isBlocked(Ljava/lang/String;Ljava/util/Collection;Ljava/util/Collection;)Z

    move-result v2

    if-eqz v2, :cond_5

    .line 3819
    new-instance v1, Landroid/webkit/WebResourceResponse;

    new-instance v2, Ljava/io/ByteArrayInputStream;

    const/4 v5, 0x0

    new-array v5, v5, [B

    invoke-direct {v2, v5}, Ljava/io/ByteArrayInputStream;-><init>([B)V

    invoke-direct {v1, v3, v4, v2}, Landroid/webkit/WebResourceResponse;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/io/InputStream;)V

    return-object v1

    :cond_4
    move-object/from16 v19, v6

    :cond_5
    :try_start_1
    const-string v2, "file:///android_asset/www/"

    if-eqz v1, :cond_16

    .line 3824
    invoke-virtual {v1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_16

    const/16 v2, 0x1a

    .line 3825
    invoke-virtual {v1, v2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v2

    const/16 v6, 0x3f

    .line 3826
    invoke-virtual {v2, v6}, Ljava/lang/String;->indexOf(I)I

    move-result v6
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_5

    if-lez v6, :cond_6

    move-object/from16 v20, v11

    const/4 v11, 0x0

    .line 3827
    :try_start_2
    invoke-virtual {v2, v11, v6}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v2
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    goto :goto_1

    :catchall_1
    move-object/from16 v21, v9

    goto/16 :goto_8

    :cond_6
    move-object/from16 v20, v11

    .line 3829
    :goto_1
    :try_start_3
    new-instance v6, Ljava/io/File;

    iget-object v11, v0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    invoke-static {v11}, Lsilong/gay/GuardController;->webDir(Landroid/content/Context;)Ljava/io/File;

    move-result-object v11

    invoke-direct {v6, v11, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 3830
    invoke-virtual {v6}, Ljava/io/File;->isFile()Z

    move-result v11

    if-eqz v11, :cond_12

    .line 3831
    invoke-virtual {v2, v15}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v11

    if-eqz v11, :cond_7

    move-object/from16 v21, v9

    move-object/from16 v11, v19

    goto/16 :goto_6

    .line 3832
    :cond_7
    invoke-virtual {v2, v14}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v11

    if-nez v11, :cond_11

    const-string v11, ".mjs"

    invoke-virtual {v2, v11}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v11

    if-eqz v11, :cond_8

    goto :goto_5

    .line 3833
    :cond_8
    invoke-virtual {v2, v5}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v11

    if-eqz v11, :cond_9

    move-object/from16 v21, v9

    move-object/from16 v11, v16

    goto :goto_6

    .line 3834
    :cond_9
    invoke-virtual {v2, v12}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v11

    if-nez v11, :cond_10

    invoke-virtual {v2, v9}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v11

    if-eqz v11, :cond_a

    goto :goto_4

    .line 3835
    :cond_a
    invoke-virtual {v2, v8}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v11

    if-eqz v11, :cond_b

    move-object/from16 v21, v9

    move-object/from16 v11, v20

    goto :goto_6

    .line 3836
    :cond_b
    invoke-virtual {v2, v13}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v11

    if-nez v11, :cond_f

    invoke-virtual {v2, v10}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v11

    if-eqz v11, :cond_c

    goto :goto_2

    .line 3837
    :cond_c
    invoke-virtual {v2, v7}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v11

    if-eqz v11, :cond_d

    const-string v11, "image/svg+xml"

    goto :goto_3

    :cond_d
    const-string v11, ".woff2"

    .line 3838
    invoke-virtual {v2, v11}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v11

    if-eqz v11, :cond_e

    const-string v11, "font/woff2"

    goto :goto_3

    :cond_e
    const-string v11, "application/octet-stream"

    goto :goto_3

    :cond_f
    :goto_2
    const-string v11, "image/jpeg"
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_2

    :goto_3
    move-object/from16 v21, v9

    goto :goto_6

    :cond_10
    :goto_4
    move-object/from16 v21, v9

    move-object/from16 v11, v17

    goto :goto_6

    :cond_11
    :goto_5
    move-object/from16 v21, v9

    move-object/from16 v11, v18

    .line 3840
    :goto_6
    :try_start_4
    new-instance v9, Landroid/webkit/WebResourceResponse;
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_3

    move-object/from16 v22, v12

    :try_start_5
    new-instance v12, Ljava/io/FileInputStream;

    invoke-direct {v12, v6}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V

    invoke-direct {v9, v11, v4, v12}, Landroid/webkit/WebResourceResponse;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/io/InputStream;)V
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_4

    return-object v9

    :catchall_2
    :cond_12
    move-object/from16 v21, v9

    :catchall_3
    move-object/from16 v22, v12

    :catchall_4
    :try_start_6
    iget-object v6, v0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3843
    invoke-static {v6, v2}, Lsilong/gay/WebSyncManager;->overrideFile(Landroid/content/Context;Ljava/lang/String;)Ljava/io/File;

    move-result-object v6

    if-eqz v6, :cond_17

    .line 3845
    invoke-virtual {v2, v15}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v9

    if-eqz v9, :cond_13

    move-object/from16 v2, v19

    goto :goto_7

    .line 3846
    :cond_13
    invoke-virtual {v2, v14}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v9

    if-eqz v9, :cond_14

    move-object/from16 v2, v18

    goto :goto_7

    .line 3847
    :cond_14
    invoke-virtual {v2, v5}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_15

    move-object/from16 v2, v16

    goto :goto_7

    :cond_15
    move-object/from16 v2, v17

    .line 3849
    :goto_7
    new-instance v5, Landroid/webkit/WebResourceResponse;

    new-instance v9, Ljava/io/FileInputStream;

    invoke-direct {v9, v6}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V

    invoke-direct {v5, v2, v4, v9}, Landroid/webkit/WebResourceResponse;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/io/InputStream;)V
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_6

    return-object v5

    :catchall_5
    :cond_16
    move-object/from16 v21, v9

    move-object/from16 v20, v11

    :goto_8
    move-object/from16 v22, v12

    :catchall_6
    :cond_17
    iget-object v2, v0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3853
    invoke-static {v2, v1}, Lsilong/gay/MainActivity;->-$$Nest$misLocalResource(Lsilong/gay/MainActivity;Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_18

    invoke-super/range {p0 .. p2}, Landroid/webkit/WebViewClient;->shouldInterceptRequest(Landroid/webkit/WebView;Ljava/lang/String;)Landroid/webkit/WebResourceResponse;

    move-result-object v1

    return-object v1

    :cond_18
    iget-object v2, v0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3854
    invoke-static {v2, v1}, Lsilong/gay/MainActivity;->-$$Nest$misDomainInRiskList(Lsilong/gay/MainActivity;Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_19

    new-instance v1, Landroid/webkit/WebResourceResponse;

    new-instance v2, Ljava/io/ByteArrayInputStream;

    const/4 v5, 0x0

    new-array v5, v5, [B

    invoke-direct {v2, v5}, Ljava/io/ByteArrayInputStream;-><init>([B)V

    invoke-direct {v1, v3, v4, v2}, Landroid/webkit/WebResourceResponse;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/io/InputStream;)V

    return-object v1

    :cond_19
    iget-object v2, v0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3855
    invoke-static {v2}, Lsilong/gay/MainActivity;->-$$Nest$fgetprefs(Lsilong/gay/MainActivity;)Landroid/content/SharedPreferences;

    move-result-object v2

    const-string v5, "image_loading"

    const/4 v6, 0x1

    invoke-interface {v2, v5, v6}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v2

    if-nez v2, :cond_1b

    .line 3856
    invoke-virtual/range {p2 .. p2}, Ljava/lang/String;->toLowerCase()Ljava/lang/String;

    move-result-object v2

    .line 3857
    invoke-virtual {v2, v13}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_1a

    invoke-virtual {v2, v10}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_1a

    invoke-virtual {v2, v8}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_1a

    const-string v5, ".gif"

    invoke-virtual {v2, v5}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_1a

    const-string v5, ".bmp"

    .line 3858
    invoke-virtual {v2, v5}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_1a

    const-string v5, ".webp"

    invoke-virtual {v2, v5}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_1a

    invoke-virtual {v2, v7}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_1a

    const-string v5, ".ico"

    invoke-virtual {v2, v5}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_1a

    const-string v5, "/image/"

    .line 3859
    invoke-virtual {v2, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_1a

    const-string v5, "/img/"

    invoke-virtual {v2, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_1b

    .line 3860
    :cond_1a
    new-instance v1, Landroid/webkit/WebResourceResponse;

    new-instance v2, Ljava/io/ByteArrayInputStream;

    const/4 v5, 0x0

    new-array v3, v5, [B

    invoke-direct {v2, v3}, Ljava/io/ByteArrayInputStream;-><init>([B)V

    move-object/from16 v3, v20

    invoke-direct {v1, v3, v4, v2}, Landroid/webkit/WebResourceResponse;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/io/InputStream;)V

    return-object v1

    :cond_1b
    const/4 v5, 0x0

    iget-object v2, v0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    .line 3863
    invoke-static {v2}, Lsilong/gay/MainActivity;->-$$Nest$fgetprefs(Lsilong/gay/MainActivity;)Landroid/content/SharedPreferences;

    move-result-object v2

    const-string v6, "text_mode"

    invoke-interface {v2, v6, v5}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v2

    if-eqz v2, :cond_1c

    .line 3864
    invoke-virtual/range {p2 .. p2}, Ljava/lang/String;->toLowerCase()Ljava/lang/String;

    move-result-object v2

    move-object/from16 v5, v22

    .line 3865
    invoke-virtual {v2, v5}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_1c

    move-object/from16 v5, v21

    invoke-virtual {v2, v5}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_1c

    invoke-virtual {v2, v15}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_1c

    invoke-virtual {v2, v14}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_1c

    .line 3866
    new-instance v1, Landroid/webkit/WebResourceResponse;

    new-instance v2, Ljava/io/ByteArrayInputStream;

    const/4 v5, 0x0

    new-array v5, v5, [B

    invoke-direct {v2, v5}, Ljava/io/ByteArrayInputStream;-><init>([B)V

    invoke-direct {v1, v3, v4, v2}, Landroid/webkit/WebResourceResponse;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/io/InputStream;)V

    return-object v1

    :cond_1c
    iget-object v2, v0, Lsilong/gay/MainActivity$CustomWebViewClient;->this$0:Lsilong/gay/MainActivity;

    move-object/from16 v3, p1

    .line 3869
    invoke-static {v2, v3}, Lsilong/gay/MainActivity;->-$$Nest$mfindTabByWebView(Lsilong/gay/MainActivity;Landroid/webkit/WebView;)Lsilong/gay/MainActivity$TabInfo;

    move-result-object v2

    if-eqz v2, :cond_1e

    .line 3870
    iget-boolean v2, v2, Lsilong/gay/MainActivity$TabInfo;->acceleratorEnabled:Z

    if-eqz v2, :cond_1e

    invoke-static {}, Lsilong/gay/TempoRuntime;->isEnabled()Z

    move-result v2

    if-eqz v2, :cond_1e

    if-eqz v1, :cond_1e

    const-string v2, "http://"

    invoke-virtual {v1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_1d

    const-string v2, "https://"

    invoke-virtual {v1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_1e

    :cond_1d
    const/4 v2, 0x0

    .line 3871
    invoke-static {v1, v2}, Lsilong/gay/TabAcceleratorRouter;->fetch(Ljava/lang/String;Ljava/util/Map;)Landroid/webkit/WebResourceResponse;

    move-result-object v2

    if-eqz v2, :cond_1e

    return-object v2

    .line 3874
    :cond_1e
    invoke-super/range {p0 .. p2}, Landroid/webkit/WebViewClient;->shouldInterceptRequest(Landroid/webkit/WebView;Ljava/lang/String;)Landroid/webkit/WebResourceResponse;

    move-result-object v1

    return-object v1
.end method

.method public shouldOverrideUrlLoading(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;)Z
    .locals 1

    .line 3774
    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getUrl()Landroid/net/Uri;

    move-result-object v0

    invoke-virtual {v0}, Landroid/net/Uri;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getRequestHeaders()Ljava/util/Map;

    move-result-object p2

    invoke-direct {p0, p1, v0, p2}, Lsilong/gay/MainActivity$CustomWebViewClient;->handleUrlLoading(Landroid/webkit/WebView;Ljava/lang/String;Ljava/util/Map;)Z

    move-result p1

    return p1
.end method

.method public shouldOverrideUrlLoading(Landroid/webkit/WebView;Ljava/lang/String;)Z
    .locals 1

    const/4 v0, 0x0

    .line 3773
    invoke-direct {p0, p1, p2, v0}, Lsilong/gay/MainActivity$CustomWebViewClient;->handleUrlLoading(Landroid/webkit/WebView;Ljava/lang/String;Ljava/util/Map;)Z

    move-result p1

    return p1
.end method
