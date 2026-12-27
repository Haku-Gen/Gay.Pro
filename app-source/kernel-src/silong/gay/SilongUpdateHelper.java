package silong.gay;
import android.app.Activity;
public final class SilongUpdateHelper {
    private SilongUpdateHelper() {}
    public static int autoDecision(Activity a) { return (Integer) HotRuntime.callStatic("SilongUpdateHelper", "autoDecision", a); }
    public static void refreshBadge(Activity a) { HotRuntime.callStatic("SilongUpdateHelper", "refreshBadge", a); }
    public static void showWeakBadge(Activity a) { HotRuntime.callStatic("SilongUpdateHelper", "showWeakBadge", a); }
    public static boolean hasPendingUpdate(Activity a) { return (Boolean) HotRuntime.callStatic("SilongUpdateHelper", "hasPendingUpdate", a); }
    public static void openUpdatePanel(Activity a) { HotRuntime.callStatic("SilongUpdateHelper", "openUpdatePanel", a); }
    public static void bindSettingsButton(Activity a, Object d) { HotRuntime.callStatic("SilongUpdateHelper", "bindSettingsButton", a, d); }
    public static void injectSettingsPanel(Activity a, Object d) { HotRuntime.callStatic("SilongUpdateHelper", "injectSettingsPanel", a, d); }
    public static void afterDialogStyled(Object d) { HotRuntime.callStatic("SilongUpdateHelper", "afterDialogStyled", d); }
}
