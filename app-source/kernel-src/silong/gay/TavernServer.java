package silong.gay;
import android.content.Context;
public final class TavernServer {
    public static final String VERSION = "11.0.0";
    public static final String WEB_VERSION = "2026.12.27.2";
    private TavernServer() {}
    public static void ensure(Context c) { HotRuntime.callStatic("TavernServer", "ensure", c); }
    public static int getPort() { return (Integer) HotRuntime.callStatic("TavernServer", "getPort"); }
    public static String statusJsonText() { return (String) HotRuntime.callStatic("TavernServer", "statusJsonText"); }
}
