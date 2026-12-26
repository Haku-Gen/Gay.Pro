package silong.gay;
import android.content.Context;
public class LocalTts {
    public interface Listener { void onDone(boolean ok, String msg); }
    public LocalTts() {}
    public void speak(Context c, String text, String modelId, String requestId, float speed, Listener l) {}
    public void stop() {}
    public void shutdown() {}
    public void release() {}
}
