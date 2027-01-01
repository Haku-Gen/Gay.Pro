#!/usr/bin/env python3
"""main → gh-pages 同步后的收尾脚本（由 .github/workflows/publish-pages.yml 调用）。

只做一件事：重新生成 mirror.json。
完整版 / 轻量版客户端读 mirror.json 的 version 判断仓库有没有新内容，
完整版再按 files 清单逐个下载整站文件（按 sha256 只补变化的文件）。
update/ 是历史热更产物，保持不动。

用法：python3 publish_post.py <pages_dir> [main_sha]
"""
import hashlib
import json
import sys
from datetime import datetime, timedelta, timezone
from pathlib import Path

root = Path(sys.argv[1]).resolve()
sha = (sys.argv[2] if len(sys.argv) > 2 else "local")[:7]

EXCLUDE_TOP = {".git", ".github", "update"}


def is_excluded(rel: Path) -> bool:
    return bool(rel.parts) and rel.parts[0] in EXCLUDE_TOP


def sha256_file(p: Path) -> str:
    h = hashlib.sha256()
    with p.open("rb") as f:
        for b in iter(lambda: f.read(1 << 16), b""):
            h.update(b)
    return h.hexdigest()


def refresh_mirror() -> dict:
    files = []
    digest = hashlib.sha256()
    for p in sorted(root.rglob("*")):
        rel = p.relative_to(root)
        if not p.is_file() or is_excluded(rel):
            continue
        if rel.as_posix() == "mirror.json":
            continue
        h = sha256_file(p)
        digest.update(f"{rel.as_posix()}:{h}\n".encode("utf-8"))
        files.append({"path": rel.as_posix(), "size": p.stat().st_size, "sha256": h})
    tz = timezone(timedelta(hours=8))
    ver = f"web-{datetime.now(tz).strftime('%Y%m%d')}-{digest.hexdigest()[:7]}"
    try:
        old = json.loads((root / "mirror.json").read_text(encoding="utf-8"))
    except Exception:
        old = {}
    if (old.get("version") == ver
            and isinstance(old.get("files"), list) and len(old["files"]) == len(files)):
        return {"version": ver, "changed": False}
    mirror = {
        "version": ver,
        "note": f"由 main@{sha} 自动发布：网页版与 App 在线/完整版同源，共 {len(files)} 个文件。",
        "files": files,
    }
    (root / "mirror.json").write_text(json.dumps(mirror, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    return {"version": ver, "changed": True}


if __name__ == "__main__":
    m = refresh_mirror()
    print(f"[publish_post] mirror: {m['version']} changed={m['changed']}")
