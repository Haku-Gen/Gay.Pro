package com.k2fsa.sherpa.onnx;
import android.content.res.AssetManager;
public class OfflineTts {
    public OfflineTts(AssetManager assetManager, OfflineTtsConfig config) {}
    public int sampleRate() { return 0; }
    public int numSpeakers() { return 0; }
    public GeneratedAudio generate(String text, int sid, float speed) { return null; }
    public void free() {}
}
