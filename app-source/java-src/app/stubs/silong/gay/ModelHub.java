package silong.gay;
import java.io.File; import java.util.List;
public class ModelHub {
    public interface Progress { void onProgress(long done, long total); void onStatus(String s); }
    public static class Hit { public String id; public long downloads; }
    public static final String BASE_HF = "https://huggingface.co";
    public static final String BASE_MIRROR = "https://hf-mirror.com";
    public static String[] bases(boolean mirrorFirst) { return null; }
    public static File download(String repo, String file, File dir, boolean mirror, Progress p, boolean[] cancel) { return null; }
    public static List<Hit> search(String q, String base) { return null; }
    public static List<String> listGguf(String repo, String base) { return null; }
    public static String url(String base, String repo, String file) { return null; }
    public static String fmtSize(long n) { return ""; }
}
