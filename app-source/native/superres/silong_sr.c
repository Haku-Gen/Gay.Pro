// 巳泷资源库超分 JNI 桥：直接复用 ALH Pro 1.1.3 的 libncnn.so（GPL-3.0 上游，见 THIRD_PARTY_NOTICES）。
// 只做单块 RGB 推理；分块、合成、降采样、保存由热更 Java 模块负责。
#include <jni.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <stdio.h>

typedef void* ncnn_net_t;
typedef void* ncnn_option_t;
typedef void* ncnn_mat_t;
typedef void* ncnn_extractor_t;

extern ncnn_net_t ncnn_net_create(void);
extern void ncnn_net_destroy(ncnn_net_t);
extern ncnn_option_t ncnn_net_get_option(ncnn_net_t);
extern int ncnn_net_load_param(ncnn_net_t, const char*);
extern int ncnn_net_load_model(ncnn_net_t, const char*);
extern int ncnn_net_get_input_count(ncnn_net_t);
extern int ncnn_net_get_output_count(ncnn_net_t);
extern const char* ncnn_net_get_input_name(ncnn_net_t, int);
extern const char* ncnn_net_get_output_name(ncnn_net_t, int);
extern void ncnn_option_set_num_threads(ncnn_option_t, int);
extern void ncnn_option_set_use_vulkan_compute(ncnn_option_t, int);
extern int ncnn_option_get_use_vulkan_compute(ncnn_option_t);
extern void ncnn_option_set_use_local_pool_allocator(ncnn_option_t, int);
extern void ncnn_option_set_use_fp16_packed(ncnn_option_t, int);
extern void ncnn_option_set_use_fp16_storage(ncnn_option_t, int);
extern void ncnn_option_set_use_fp16_arithmetic(ncnn_option_t, int);
extern ncnn_mat_t ncnn_mat_create_3d(int, int, int, void*);
extern void ncnn_mat_destroy(ncnn_mat_t);
extern void* ncnn_mat_get_data(ncnn_mat_t);
extern int ncnn_mat_get_w(ncnn_mat_t);
extern int ncnn_mat_get_h(ncnn_mat_t);
extern int ncnn_mat_get_c(ncnn_mat_t);
extern int ncnn_mat_get_elempack(ncnn_mat_t);
extern size_t ncnn_mat_get_cstep(ncnn_mat_t);
extern void ncnn_convert_packing(ncnn_mat_t, ncnn_mat_t*, int, ncnn_option_t);
extern ncnn_extractor_t ncnn_extractor_create(ncnn_net_t);
extern void ncnn_extractor_destroy(ncnn_extractor_t);
extern int ncnn_extractor_input(ncnn_extractor_t, const char*, ncnn_mat_t);
extern int ncnn_extractor_extract(ncnn_extractor_t, const char*, ncnn_mat_t*);

typedef struct {
    ncnn_net_t net;
    ncnn_option_t opt;
    char in_name[128];
    char out_name[128];
    int vulkan;
} SrEngine;

static int clampi(int v, int lo, int hi) { return v < lo ? lo : (v > hi ? hi : v); }

static int reflect101(int i, int n) {
    if (n <= 1) return 0;
    while (i < 0 || i >= n) {
        if (i < 0) i = -i;
        if (i >= n) i = 2 * n - 2 - i;
    }
    return i;
}

static float clamp01(float v) { return v < 0.f ? 0.f : (v > 1.f ? 1.f : v); }

static int round_up(int v, int a) { return a <= 1 ? v : ((v + a - 1) / a) * a; }

JNIEXPORT jlong JNICALL Java_silong_hot_sr_SrNative_nativeCreate
(JNIEnv* env, jclass cls, jstring jparam, jstring jbin, jint threads, jboolean wantVulkan) {
    (void)cls;
    const char* param = (*env)->GetStringUTFChars(env, jparam, NULL);
    const char* bin = (*env)->GetStringUTFChars(env, jbin, NULL);
    if (!param || !bin) return 0;
    SrEngine* e = (SrEngine*)calloc(1, sizeof(SrEngine));
    if (!e) { (*env)->ReleaseStringUTFChars(env, jparam, param); (*env)->ReleaseStringUTFChars(env, jbin, bin); return 0; }
    e->net = ncnn_net_create();
    if (!e->net) { free(e); (*env)->ReleaseStringUTFChars(env, jparam, param); (*env)->ReleaseStringUTFChars(env, jbin, bin); return 0; }
    e->opt = ncnn_net_get_option(e->net);
    if (!e->opt) { ncnn_net_destroy(e->net); free(e); (*env)->ReleaseStringUTFChars(env, jparam, param); (*env)->ReleaseStringUTFChars(env, jbin, bin); return 0; }
    ncnn_option_set_num_threads(e->opt, threads < 1 ? 1 : (threads > 8 ? 8 : threads));
    ncnn_option_set_use_local_pool_allocator(e->opt, 0);
    int useGpu = 0;
    if (wantVulkan) {
        ncnn_option_set_use_vulkan_compute(e->opt, 1);
        useGpu = ncnn_option_get_use_vulkan_compute(e->opt) != 0;
        if (!useGpu) ncnn_option_set_use_vulkan_compute(e->opt, 0);
        else {
            ncnn_option_set_use_fp16_packed(e->opt, 1);
            ncnn_option_set_use_fp16_storage(e->opt, 1);
            ncnn_option_set_use_fp16_arithmetic(e->opt, 1);
        }
    }
    e->vulkan = useGpu;
    int r1 = ncnn_net_load_param(e->net, param);
    int r2 = r1 == 0 ? ncnn_net_load_model(e->net, bin) : -1;
    (*env)->ReleaseStringUTFChars(env, jparam, param);
    (*env)->ReleaseStringUTFChars(env, jbin, bin);
    if (r1 != 0 || r2 != 0) {
        ncnn_net_destroy(e->net); free(e); return 0;
    }
    if (ncnn_net_get_input_count(e->net) < 1 || ncnn_net_get_output_count(e->net) < 1) {
        ncnn_net_destroy(e->net); free(e); return 0;
    }
    const char* in = ncnn_net_get_input_name(e->net, 0);
    const char* out = ncnn_net_get_output_name(e->net, 0);
    if (!in || !out) { ncnn_net_destroy(e->net); free(e); return 0; }
    strncpy(e->in_name, in, sizeof(e->in_name) - 1);
    strncpy(e->out_name, out, sizeof(e->out_name) - 1);
    return (jlong)(intptr_t)e;
}

JNIEXPORT jint JNICALL Java_silong_hot_sr_SrNative_nativeIsVulkan
(JNIEnv* env, jclass cls, jlong handle) {
    (void)env; (void)cls;
    SrEngine* e = (SrEngine*)(intptr_t)handle;
    return e ? e->vulkan : 0;
}

JNIEXPORT void JNICALL Java_silong_hot_sr_SrNative_nativeDestroy
(JNIEnv* env, jclass cls, jlong handle) {
    (void)env; (void)cls;
    SrEngine* e = (SrEngine*)(intptr_t)handle;
    if (!e) return;
    if (e->net) ncnn_net_destroy(e->net);
    free(e);
}

JNIEXPORT jbyteArray JNICALL Java_silong_hot_sr_SrNative_nativeUpscale
(JNIEnv* env, jclass cls, jlong handle, jbyteArray jrgb, jint w, jint h, jint nativeScale,
 jboolean residual, jint prepad, jint align) {
    (void)cls;
    SrEngine* e = (SrEngine*)(intptr_t)handle;
    if (!e || !jrgb || w <= 0 || h <= 0 || nativeScale <= 0 || nativeScale > 8) return NULL;
    if ((jlong)w * h * 3 > 96L * 1024 * 1024 || (jlong)w * h * nativeScale * nativeScale * 3 > 220L * 1024 * 1024) return NULL;
    if (align < 1) align = 1;
    if (prepad < 0) prepad = 0;
    if (!residual) { prepad = 0; }
    int alignedW = round_up(w, align);
    int alignedH = round_up(h, align);
    int padL = residual ? prepad : 0;
    int padT = residual ? prepad : 0;
    int padR = (residual ? prepad : 0) + (alignedW - w);
    int padB = (residual ? prepad : 0) + (alignedH - h);
    int runW = w + padL + padR;
    int runH = h + padT + padB;
    if ((long)runW * runH * 3 > 80L * 1024 * 1024) return NULL;

    jbyte* srcBytes = (*env)->GetByteArrayElements(env, jrgb, NULL);
    if (!srcBytes) return NULL;
    float* in = (float*)malloc((size_t)runW * runH * 3 * sizeof(float));
    if (!in) { (*env)->ReleaseByteArrayElements(env, jrgb, srcBytes, JNI_ABORT); return NULL; }
    int plane = runW * runH;
    for (int y = 0; y < runH; y++) {
        int sy = reflect101(y - padT, h);
        for (int x = 0; x < runW; x++) {
            int sx = reflect101(x - padL, w);
            const jbyte* p = srcBytes + ((size_t)sy * w + sx) * 3;
            int di = y * runW + x;
            in[di] = ((unsigned char)p[0]) / 255.0f;
            in[plane + di] = ((unsigned char)p[1]) / 255.0f;
            in[plane * 2 + di] = ((unsigned char)p[2]) / 255.0f;
        }
    }
    ncnn_mat_t mat = ncnn_mat_create_3d(runW, runH, 3, NULL);
    if (!mat) { free(in); (*env)->ReleaseByteArrayElements(env, jrgb, srcBytes, JNI_ABORT); return NULL; }
    size_t cstep = ncnn_mat_get_cstep(mat);
    float* md = (float*)ncnn_mat_get_data(mat);
    if (!md || cstep < (size_t)plane) { ncnn_mat_destroy(mat); free(in); (*env)->ReleaseByteArrayElements(env, jrgb, srcBytes, JNI_ABORT); return NULL; }
    for (int c = 0; c < 3; c++) {
        memcpy(md + (size_t)c * cstep, in + (size_t)c * plane, (size_t)plane * sizeof(float));
    }
    free(in);
    ncnn_extractor_t ex = ncnn_extractor_create(e->net);
    ncnn_mat_t outMat = NULL;
    ncnn_mat_t unpacked = NULL;
    int ok = 0;
    jbyteArray ret = NULL;
    if (ex) {
        int a = ncnn_extractor_input(ex, e->in_name, mat);
        if (a == 0) {
            int b = ncnn_extractor_extract(ex, e->out_name, &outMat);
            if (b == 0 && outMat) {
                ncnn_mat_t use = outMat;
                if (ncnn_mat_get_elempack(outMat) != 1) {
                    ncnn_convert_packing(outMat, &unpacked, 1, e->opt);
                    if (unpacked) use = unpacked;
                }
                int outW = ncnn_mat_get_w(use);
                int outH = ncnn_mat_get_h(use);
                int outC = ncnn_mat_get_c(use);
                size_t ocstep = ncnn_mat_get_cstep(use);
                float* od = (float*)ncnn_mat_get_data(use);
                int offX = residual ? padL * nativeScale : 0;
                int offY = residual ? padT * nativeScale : 0;
                int outw = w * nativeScale;
                int outh = h * nativeScale;
                if (od && outC == 3 && outW >= offX + outw && outH >= offY + outh && ocstep >= (size_t)outW * outH) {
                    size_t outBytes = (size_t)outw * outh * 3;
                    ret = (*env)->NewByteArray(env, (jsize)outBytes);
                    if (ret) {
                        unsigned char* tmp = (unsigned char*)malloc(outBytes);
                        if (tmp) {
                            long oplane = (long)outW * outH;
                            for (int y = 0; y < outh; y++) {
                                int oy = offY + y;
                                int sy = y / nativeScale;
                                for (int x = 0; x < outw; x++) {
                                    int ox = offX + x;
                                    int sx = x / nativeScale;
                                    long idx = (long)oy * outW + ox;
                                    float r = od[idx];
                                    float g = od[oplane + idx];
                                    float bl = od[oplane * 2 + idx];
                                    if (residual) {
                                        const jbyte* sp = srcBytes + ((size_t)sy * w + sx) * 3;
                                        r += ((unsigned char)sp[0]) / 255.f;
                                        g += ((unsigned char)sp[1]) / 255.f;
                                        bl += ((unsigned char)sp[2]) / 255.f;
                                    }
                                    tmp[((size_t)y * outw + x) * 3] = (unsigned char)(clamp01(r) * 255.f + 0.5f);
                                    tmp[((size_t)y * outw + x) * 3 + 1] = (unsigned char)(clamp01(g) * 255.f + 0.5f);
                                    tmp[((size_t)y * outw + x) * 3 + 2] = (unsigned char)(clamp01(bl) * 255.f + 0.5f);
                                }
                            }
                            (*env)->SetByteArrayRegion(env, ret, 0, (jsize)outBytes, (jbyte*)tmp);
                            free(tmp);
                            ok = 1;
                        }
                    }
                }
            }
        }
    }
    if (unpacked) ncnn_mat_destroy(unpacked);
    if (outMat) ncnn_mat_destroy(outMat);
    if (ex) ncnn_extractor_destroy(ex);
    ncnn_mat_destroy(mat);
    (*env)->ReleaseByteArrayElements(env, jrgb, srcBytes, JNI_ABORT);
    return ret;
}
