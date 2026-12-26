package silong.gay;
import android.content.Context; import android.net.Uri; import org.json.JSONArray; import java.io.File; import java.util.List;
public class LocalModelStore {
    public interface Progress { void onProgress(long done, long total); }
    public static File llmDir(Context c) { return null; }
    public static File ttsDir(Context c) { return null; }
    public static JSONArray list(Context c, File dir) { return null; }
    public static File findById(File dir, String id) { return null; }
    public static File copyUri(Context c, Uri uri, File dir, String name, Progress p) { return null; }
    public static boolean delete(File f) { return false; }
    public static List<File> scanExternalModels(Context c) { return null; }
    public static boolean isGguf(File f) { return false; }
    public static long sizeOf(File f) { return 0; }
    public static File uniqueFile(File dir, String name) { return null; }
}
