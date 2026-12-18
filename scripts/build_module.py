#!/usr/bin/env python3
"""
Builds the standalone RM12 Pro+ GameSpace & Gaming Suite KernelSU / Magisk module ZIP:
- module/ overlay & scripts (LF-only, Unix 0755 on .sh & update-binary)
- All 15 APKs from 4_RM12_GameSpace_Core_Experimental_A16.zip (ZIP_STORED)
- All 4 APKs from 6_RM12_Extra_Gaming_Companions_A16.zip (ZIP_STORED)
- PCGameHub.apk (ZIP_STORED) + 3 arm64 libs (ZIP_DEFLATED) from 3_RM12_Gaming_Companions_PCGameHub_Safe_A16.zip

Outputs exact SHA-256 and per-APK size inventory for docs/INCLUDED_APPS.md.
"""

from __future__ import annotations

import argparse
import hashlib
import os
import sys
import zipfile
from pathlib import Path

DEFAULT_SOURCES_DIR = Path(r"E:\antigravity\03_RM10S_Pro_Mods_And_Ports\RM12_Port_Workspace\07_KernelSU_Modules")
DEFAULT_OUT_ZIP = DEFAULT_SOURCES_DIR / "RM12_GameSpace_Standalone_A16_v12.0.21-r2.zip"

EXEC_PATHS = {
    "META-INF/com/google/android/update-binary",
    "customize.sh",
    "post-fs-data.sh",
    "service.sh",
    "uninstall.sh",
}

LF_PATHS = EXEC_PATHS | {
    "META-INF/com/google/android/updater-script",
    "module.prop",
}

PACK_SOURCES = [
    ("4_RM12_GameSpace_Core_Experimental_A16.zip", lambda p: p.startswith("system/") and p.endswith(".apk")),
    ("6_RM12_Extra_Gaming_Companions_A16.zip", lambda p: p.startswith("system/") and p.endswith(".apk")),
    (
        "3_RM12_Gaming_Companions_PCGameHub_Safe_A16.zip",
        lambda p: p.startswith("system/app/PCGameHub/") and not p.endswith("/"),
    ),
]


def make_info(arcname: str, is_exec: bool, compress_type: int) -> zipfile.ZipInfo:
    zi = zipfile.ZipInfo(arcname, date_time=(2026, 12, 15, 19, 55, 0))
    zi.compress_type = compress_type
    zi.create_system = 3  # Unix
    perm = 0o100755 if is_exec else 0o100644
    zi.external_attr = perm << 16
    return zi


def normalize_lf_on_disk(module_dir: Path) -> None:
    for rel in LF_PATHS:
        fp = module_dir / rel
        if fp.is_file():
            raw = fp.read_bytes().replace(b"\r\n", b"\n")
            fp.write_bytes(raw)


def build_module(repo_root: Path, sources_dir: Path, out_zip: Path, write_docs: bool = True) -> None:
    module_dir = repo_root / "module"
    if not module_dir.is_dir():
        raise FileNotFoundError(f"Missing module directory: {module_dir}")
    normalize_lf_on_disk(module_dir)

    seen: set[str] = set()
    entries_meta: list[tuple[str, str, int, int]] = []  # (source_tag, arcname, size, compress_type)

    out_zip.parent.mkdir(parents=True, exist_ok=True)
    tmp_zip = out_zip.with_suffix(".zip.tmp")

    try:
        with zipfile.ZipFile(tmp_zip, "w", allowZip64=True) as zout:
            # 1. Local module/ files
            for fp in sorted(module_dir.rglob("*")):
                if not fp.is_file():
                    continue
                arc = fp.relative_to(module_dir).as_posix()
                if arc in seen:
                    raise RuntimeError(f"Duplicate archive entry: {arc}")
                seen.add(arc)
                data = fp.read_bytes()
                if arc in LF_PATHS:
                    data = data.replace(b"\r\n", b"\n")
                is_exec = arc in EXEC_PATHS or arc.endswith(".sh")
                zi = make_info(arc, is_exec, zipfile.ZIP_DEFLATED)
                zout.writestr(zi, data)
                entries_meta.append(("template", arc, len(data), zipfile.ZIP_DEFLATED))

            # 2. Gaming APKs + PCGameHub libs from existing RM12 modules
            for src_name, matcher in PACK_SOURCES:
                src_path = sources_dir / src_name
                if not src_path.is_file():
                    raise FileNotFoundError(f"Missing source pack: {src_path}")
                with zipfile.ZipFile(src_path, "r") as zin:
                    for info in zin.infolist():
                        arc = info.filename
                        if not matcher(arc):
                            continue
                        if "/oat/" in arc or arc.endswith((".odex", ".vdex", ".art")):
                            continue
                        if arc in seen:
                            raise RuntimeError(f"Duplicate archive entry across packs: {arc}")
                        seen.add(arc)
                        data = zin.read(arc)
                        comp = zipfile.ZIP_STORED if arc.endswith(".apk") else zipfile.ZIP_DEFLATED
                        zi = make_info(arc, False, comp)
                        zout.writestr(zi, data)
                        entries_meta.append((src_name, arc, len(data), comp))
    except Exception:
        if tmp_zip.exists():
            tmp_zip.unlink()
        raise

    if out_zip.exists():
        out_zip.unlink()
    tmp_zip.replace(out_zip)

    # Strict verification pass
    apk_count = 0
    sh_cr_bugs = 0
    oat_count = 0
    with zipfile.ZipFile(out_zip, "r") as zchk:
        bad = zchk.testzip()
        if bad is not None:
            raise RuntimeError(f"Corrupt ZIP entry: {bad}")
        for info in zchk.infolist():
            if "/oat/" in info.filename:
                oat_count += 1
            if info.filename.endswith(".apk"):
                apk_count += 1
                if info.compress_type != zipfile.ZIP_STORED:
                    raise RuntimeError(f"APK is not ZIP_STORED: {info.filename}")
            if info.filename.endswith(".sh") or info.filename == "META-INF/com/google/android/update-binary":
                if b"\r" in zchk.read(info.filename):
                    sh_cr_bugs += 1

    if oat_count != 0 or sh_cr_bugs != 0 or apk_count != 20:
        raise RuntimeError(f"Sanity check failed: apk_count={apk_count}, oat={oat_count}, cr_bugs={sh_cr_bugs}")

    sha256 = hashlib.sha256()
    with open(out_zip, "rb") as f:
        while chunk := f.read(1024 * 1024):
            sha256.update(chunk)
    digest = sha256.hexdigest()
    total_size = out_zip.stat().st_size

    print(f"BUILT: {out_zip}")
    print(f"SIZE: {total_size} bytes ({total_size / (1024 * 1024):.2f} MB)")
    print(f"SHA256: {digest}")
    print(f"APKS: {apk_count} (all ZIP_STORED), total entries: {len(entries_meta)}, oat={oat_count}, cr={sh_cr_bugs}")

    if write_docs:
        apk_rows = [(src, arc, sz) for src, arc, sz, _ in entries_meta if arc.endswith(".apk")]
        lib_rows = [(src, arc, sz) for src, arc, sz, _ in entries_meta if arc.endswith(".so")]
        doc = [
            "# Included APKs, Native Libraries & Configs (`v12.0.21-r2`)",
            "",
            f"- **Flashable Module ZIP:** `{out_zip.name}`",
            f"- **ZIP Size:** `{total_size:,}` bytes (`{total_size / (1024 * 1024):.2f} MB`, ~`{sum(sz for _, _, sz, _ in entries_meta) / (1024 * 1024):.2f} MB` uncompressed)",
            f"- **ZIP SHA-256:** `{digest}`",
            f"- **Packaged APKs:** `{len(apk_rows)}` (`ZIP_STORED`, zero `oat/` bloat) + `{len(lib_rows)}` `arm64` native libraries for PCGameHub",
            "",
            "## 1. Gaming APKs (`20` apps)",
            "",
            "| # | Install Path | APK Size | Source Module Group |",
            "| :---: | :--- | :---: | :--- |",
        ]
        for idx, (src, arc, sz) in enumerate(apk_rows, 1):
            group = "Core Suite (RM12)" if src.startswith("4_") else ("Extra Companions" if src.startswith("6_") else "PCGameHub")
            doc.append(f"| {idx} | `/{arc}` | `{sz / (1024 * 1024):.2f} MB` (`{sz:,}` B) | {group} |")
        doc.extend([
            "",
            "## 2. PCGameHub Native Libraries (`arm64`)",
            "",
            "| Library Path | Size |",
            "| :--- | :---: |",
        ])
        for _, arc, sz in lib_rows:
            doc.append(f"| `/{arc}` | `{sz / (1024 * 1024):.2f} MB` (`{sz:,}` B) |")
        doc.extend([
            "",
            "## 3. System / Vendor Configs & Feature Bridge",
            "",
            "- `/vendor/etc/perf/qapegameconfig.txt` — SoC-agnostic RM12 QAPE game config table (SELinux `u:object_r:vendor_configs_file:s0` restored in `customize.sh` & `post-fs-data.sh`; NO `SM8850` thermal/powerhint files).",
            "- `/system/etc/zte_power_policy.xml` — RM12 alarm & heartbeat gaming power policies.",
            "- `/system/etc/permissions/privapp-permissions-rm12gamespace.xml` — Native privileged permission allowlist for all 4 bundled `/system/priv-app/` gaming APKs (`cn.nubia.gamelauncher`, `cn.nubia.fan`, `cn.nubia.keymapcenter`, `cn.nubia.virtualgamehandle`), fixing `ro.control_privapp_permissions=enforce` bootloops on RedMagicOS `11.0.5 EU`, `11.0.4 GB`, and `11.0.13 CN`.",
            "- `/system/etc/sysconfig/hiddenapi-package-whitelist-rm12gamespace.xml` — Native hidden-API exemption for all `20` gaming packages.",
            "- `post-fs-data.sh` — `43` verified-safe `ro.vendor.feature.*` gaming flags via `resetprop -n` (explicitly excludes `zte_feature_anti_misoperate_nubia` and non-gaming UI/lockscreen/AOD flags) + automatic **2-bootloop auto-disable guard** (`>= 3` incomplete boots).",
            "",
        ])
        doc_path = repo_root / "docs" / "INCLUDED_APPS.md"
        doc_path.parent.mkdir(parents=True, exist_ok=True)
        doc_path.write_text("\n".join(doc), encoding="utf-8", newline="\n")
        print(f"UPDATED: {doc_path}")


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--sources-dir", type=Path, default=DEFAULT_SOURCES_DIR)
    ap.add_argument("--out", type=Path, default=DEFAULT_OUT_ZIP)
    ap.add_argument("--no-docs", action="store_true")
    args = ap.parse_args()
    repo_root = Path(__file__).resolve().parent.parent
    build_module(repo_root, args.sources_dir, args.out, write_docs=not args.no_docs)
    return 0


if __name__ == "__main__":
    sys.exit(main())
