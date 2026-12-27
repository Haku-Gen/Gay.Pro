package silong.gay;
import android.content.Context;
public final class SilongFastUpdate {
    private SilongFastUpdate() {}
    public static void run(Context c, String a, String b) { HotRuntime.callStatic("SilongFastUpdate", "run", c, a, b); }
}
