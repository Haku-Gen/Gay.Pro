#!/usr/bin/env python3
"""构建热更新制品（ui.zip + 原生 modules DEX + Ed25519 签名 manifest）。
用法：
  python3 scripts/build_hot_update.py --version 1001 --key /path/to/hot_ed25519_priv.pem
  HOT_ED25519_PRIVATE_KEY_FILE=/path/key python3 scripts/build_hot_update.py --version 1001
可选：--skip-dex 只打包 UI、复用已有 modules dex（需传入 --dex-file）。
"""
import argparse, base64, hashlib, json, os, shutil, subprocess, sys, tempfile, zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_BASE = "https://haku-gen.github.io/Gay.Pro/update/"

def run(cmd, cwd=None, env=None):
    print("[run]", " ".join(str(x) for x in cmd))
    r = subprocess.run(cmd, cwd=cwd, env=env)
    if r.returncode != 0:
        raise SystemExit("命令失败: " + " ".join(str(x) for x in cmd))

def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for b in iter(lambda: f.read(65536), b""):
            h.update(b)
    return h.hexdigest()

def build_ui(ui_dir: Path, out_zip: Path, tavern_dir: Path = None):
    files = sorted(p for p in ui_dir.rglob("*") if p.is_file())
    if not files:
        raise SystemExit(f"UI 目录为空: {ui_dir}")
    if not (ui_dir / "index.html").is_file():
        raise SystemExit(f"UI 目录缺少 index.html: {ui_dir}")
    tavern_files = []
    if tavern_dir and tavern_dir.is_dir() and (tavern_dir / "index.html").is_file():
        tavern_files = sorted(p for p in tavern_dir.rglob("*") if p.is_file())
    out_zip.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(out_zip, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        seen = set()
        for base, prefix, items in ((ui_dir, "", files), (tavern_dir, "apps/tavern/", tavern_files)) if tavern_files else ((ui_dir, "", files),):
            for p in items:
                rel = prefix + p.relative_to(base).as_posix()
                if rel.startswith("../") or rel.startswith("/") or rel in seen:
                    continue
                seen.add(rel)
                zi = zipfile.ZipInfo(rel, date_time=(2026, 12, 30, 0, 0, 0))
                zi.compress_type = zipfile.ZIP_DEFLATED
                zi.external_attr = 0o644 << 16
                z.writestr(zi, p.read_bytes())
    print(f"[ui] {out_zip} ({out_zip.stat().st_size} bytes, {len(seen)} files, tavern={len(tavern_files)})")

def build_dex(tools_dir: Path, tmp: Path, out_dex: Path):
    java = os.environ.get("JAVA", "java")
    javac = os.environ.get("JAVAC", "javac")
    android_jar = tools_dir / "android.jar"
    d8_jar = tools_dir / "d8.jar"
    jlt_jar = ROOT / "java-src/libs/jlt.jar"
    libbox_aar = ROOT / "java-src/libs/libbox.aar"
    if not android_jar.is_file() or not d8_jar.is_file():
        raise SystemExit("缺少 tools/android.jar 或 tools/d8.jar")
    libbox_jar = tmp / "libbox-classes.jar"
    with zipfile.ZipFile(libbox_aar) as z:
        with open(libbox_jar, "wb") as f:
            f.write(z.read("classes.jar"))
    kernel_classes = tmp / "kernel-classes"
    hot_classes = tmp / "hot-classes"
    kernel_classes.mkdir(parents=True, exist_ok=True)
    hot_classes.mkdir(parents=True, exist_ok=True)
    kernel_src = [str(p) for p in sorted((ROOT / "kernel-src").rglob("*.java"))]
    kernel_src += [str(p) for p in sorted((ROOT / "java-src/app/stubs").rglob("*.java"))]
    hot_src = [str(p) for p in sorted((ROOT / "hot-src").rglob("*.java"))]
    hot_stubs = [str(p) for p in sorted((ROOT / "hot-stubs").rglob("*.java"))] if (ROOT / "hot-stubs").is_dir() else []
    cp = f"{android_jar}:{libbox_jar}:{jlt_jar}"
    run([javac, "-encoding", "UTF-8", "-source", "8", "-target", "8", "-Xlint:-options", "-nowarn",
         "-classpath", cp, "-d", str(kernel_classes)] + kernel_src)
    aptools_jars = sorted((tools_dir / "aptools").glob("*.jar")) if (tools_dir / "aptools").is_dir() else []
    hot_cp_parts = [cp, str(kernel_classes)] + [str(j) for j in aptools_jars]
    if hot_stubs:
        hot_stub_classes = tmp / "hot-stub-classes"
        hot_stub_classes.mkdir(parents=True, exist_ok=True)
        run([javac, "-encoding", "UTF-8", "-source", "8", "-target", "8", "-Xlint:-options", "-nowarn",
             "-classpath", cp, "-d", str(hot_stub_classes)] + hot_stubs)
        hot_cp_parts.append(str(hot_stub_classes))
    run([javac, "-encoding", "UTF-8", "-source", "8", "-target", "8", "-Xlint:-options", "-nowarn",
         "-classpath", ":".join(hot_cp_parts), "-d", str(hot_classes)] + hot_src)
    kernel_jar = tmp / "kernel-classes.jar"
    with zipfile.ZipFile(kernel_jar, "w", zipfile.ZIP_STORED) as z:
        for p in sorted(kernel_classes.rglob("*.class")):
            z.write(p, p.relative_to(kernel_classes).as_posix())
    dex_dir = tmp / "dex-out"
    dex_dir.mkdir(parents=True, exist_ok=True)
    hot_class_files = [str(p) for p in sorted(hot_classes.rglob("*.class"))]
    d8_inputs = hot_class_files + [str(j) for j in aptools_jars]
    run([java, "-Xmx2g", "-cp", str(d8_jar), "com.android.tools.r8.D8",
         "--release", "--min-api", "24", "--lib", str(android_jar),
         "--classpath", str(kernel_jar), "--output", str(dex_dir)] + d8_inputs)
    dex = dex_dir / "classes.dex"
    if not dex.is_file() or (dex_dir / "classes2.dex").exists():
        raise SystemExit("D8 输出应只包含单个 classes.dex")
    out_dex.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(dex, out_dex)
    print(f"[dex] {out_dex} ({out_dex.stat().st_size} bytes, {len(hot_class_files)} classes)")

def sign_manifest(key_path: Path, payload_obj: dict, out_path: Path):
    payload_bytes = json.dumps(payload_obj, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    payload_b64 = base64.b64encode(payload_bytes).decode("ascii")
    with tempfile.TemporaryDirectory() as td:
        pb = Path(td) / "payload.bin"
        sb = Path(td) / "sig.bin"
        pb.write_bytes(payload_bytes)
        run(["openssl", "pkeyutl", "-sign", "-inkey", str(key_path), "-rawin", "-in", str(pb), "-out", str(sb)])
        sig = sb.read_bytes()
    manifest = {"payload": payload_b64, "signature": base64.b64encode(sig).decode("ascii")}
    out_path.write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"[manifest] {out_path} ({out_path.stat().st_size} bytes)")

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--version", type=int, required=True, help="版本号，必须大于客户端当前版本")
    ap.add_argument("--key", default=os.environ.get("HOT_ED25519_PRIVATE_KEY_FILE", ""))
    ap.add_argument("--out", default=str(ROOT / "dist/hot-update"))
    ap.add_argument("--ui-dir", default="", help="可选：只有显式 --with-ui 时才需要")
    ap.add_argument("--tavern-dir", default="", help="可选：酒馆前端目录（一般不需要，酒馆直接读线上 llamachat/）")
    ap.add_argument("--base-url", default=os.environ.get("HOT_UPDATE_BASE_URL", DEFAULT_BASE))
    ap.add_argument("--dex-file", default="", help="已有 modules dex 路径，提供则不再重新编译")
    ap.add_argument("--skip-dex", action="store_true")
    ap.add_argument("--with-ui", action="store_true", help="额外打 ui.zip 网页快照（默认不做，网页不走包）")
    ap.add_argument("--notes", default="")
    args = ap.parse_args()
    if not args.skip_dex and not args.dex_file and not args.key:
        pass
    if args.skip_dex and not args.dex_file:
        raise SystemExit("--skip-dex 需要同时指定 --dex-file")
    if not args.key:
        raise SystemExit("缺少签名私钥：--key 或 HOT_ED25519_PRIVATE_KEY_FILE")
    key = Path(args.key)
    if not key.is_file():
        raise SystemExit(f"私钥不存在: {key}")
    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    ver = str(args.version)
    ui_zip = out / f"ui-{ver}.zip"
    dex_file = out / f"modules-{ver}.dex"
    if args.with_ui:
        if not args.ui_dir or not Path(args.ui_dir).is_dir():
            raise SystemExit("--with-ui 需要有效的 --ui-dir（网页已不再默认打进安装包）")
        build_ui(Path(args.ui_dir), ui_zip, Path(args.tavern_dir) if args.tavern_dir and Path(args.tavern_dir).is_dir() else None)
    if args.dex_file:
        shutil.copyfile(args.dex_file, dex_file)
        print(f"[dex] 复制 {dex_file}")
    elif not args.skip_dex:
        with tempfile.TemporaryDirectory(prefix="silong-hot-build-") as td:
            build_dex(ROOT / "tools", Path(td), dex_file)
    else:
        raise SystemExit("未生成 DEX")
    base = args.base_url if args.base_url.endswith("/") else args.base_url + "/"
    payload = {
        "dex": {"version": args.version, "url": base + dex_file.name,
                "sha256": sha256(dex_file), "size": dex_file.stat().st_size},
        "notes": args.notes or f"Hot update {ver}",
        "builtAt": "2027-01-02",
    }
    if args.with_ui and ui_zip.is_file():
        payload["ui"] = {"version": args.version, "url": base + ui_zip.name,
                         "sha256": sha256(ui_zip), "size": ui_zip.stat().st_size}
    sign_manifest(key, payload, out / "manifest.json")
    print(json.dumps({"version": args.version, "ui": ui_zip.name if "ui" in payload else None, "dex": dex_file.name, "payload": payload}, ensure_ascii=False, indent=2))

if __name__ == "__main__":
    main()
