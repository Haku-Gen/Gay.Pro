package silong.gay;
import android.content.Context;
public class EdgeTtsClient {
    public interface Listener { void onDone(boolean ok, String msg); }
    public static EdgeTtsCore.Preset byKey(String key) { return null; }
    public static String[] labels() { return null; }
    public static EdgeTtsCore.Preset preset(int i) { return null; }
    public static void play(Context c, String text, EdgeTtsCore.Preset p, float rate, Listener l) {}
    public static boolean isPlaying() { return false; }
    public static void stop() {}
}
