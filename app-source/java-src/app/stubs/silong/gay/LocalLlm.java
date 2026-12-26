package silong.gay;
public class LocalLlm {
    public interface Callback { void onToken(String s); void onError(String s); void onDone(int code, boolean cancelled); }
    public LocalLlm() {}
    public boolean isLoaded() { return false; }
    public boolean load(String path, int nCtx, int nThreads) { return false; }
    public void generate(String system, String user, int maxTokens, float temp, float topP, int threads, Callback cb) {}
    public void cancel() {}
    public synchronized void free() {}
}
