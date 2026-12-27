package silong.gay;
import android.app.Activity;
public final class SilongEdition {
    private SilongEdition() {}
    public static void maybeAskOnFirstRun(Activity a) { HotRuntime.callStatic("SilongEdition", "maybeAskOnFirstRun", a); }
}
