package silong.hot.sr;

/** JNI 桥：加载 libsilongsr.so（依赖 ALH Pro 的 libncnn.so）。 */
final class SrNative {
    static {
        System.loadLibrary("silongsr");
    }
    private SrNative() {}
    static native long nativeCreate(String param, String bin, int threads, boolean vulkan);
    static native int nativeIsVulkan(long handle);
    static native void nativeDestroy(long handle);
    static native byte[] nativeUpscale(long handle, byte[] rgb, int w, int h, int nativeScale,
                                       boolean residual, int prepad, int align);
}
