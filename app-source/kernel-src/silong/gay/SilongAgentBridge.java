package silong.gay;
import android.content.Context;
public final class SilongAgentBridge {
    private SilongAgentBridge() {}
    public static String deviceAction(Context c, String json) { return (String) HotRuntime.callStatic("SilongAgentBridge", "deviceAction", c, json); }
    public static String fileAction(Context c, String json) { return (String) HotRuntime.callStatic("SilongAgentBridge", "fileAction", c, json); }
    public static String webFetch(String url) { return (String) HotRuntime.callStatic("SilongAgentBridge", "webFetch", url); }
}
