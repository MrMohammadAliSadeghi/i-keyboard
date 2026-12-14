#!/usr/bin/env python3
"""Build and sign the i keyboard APK directly from the repository sources."""

import argparse
import os
import re
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path


def run(cmd):
    print("+", " ".join(str(c) for c in cmd), flush=True)
    subprocess.run([str(c) for c in cmd], check=True)


def find_android_home():
    candidates = [
        os.environ.get("ANDROID_HOME"),
        os.environ.get("ANDROID_SDK_ROOT"),
        "/usr/local/lib/android/sdk",
        str(Path.home() / "android-sdk"),
        str(Path.home() / "Android/Sdk"),
    ]
    for candidate in candidates:
        if candidate and Path(candidate).is_dir():
            return Path(candidate)
    raise RuntimeError("Android SDK not found. Set ANDROID_HOME or ANDROID_SDK_ROOT.")


def parse_api_level(name):
    match = re.match(r"android-(\d+)", name)
    return int(match.group(1)) if match else -1


def find_android_jar(sdk_root):
    preferred = sdk_root / "platforms" / "android-35" / "android.jar"
    if preferred.is_file():
        return preferred

    platforms_dir = sdk_root / "platforms"
    if not platforms_dir.is_dir():
        raise RuntimeError(f"Platforms directory not found under {sdk_root}")

    candidates = []
    for entry in platforms_dir.iterdir():
        jar = entry / "android.jar"
        level = parse_api_level(entry.name)
        if entry.is_dir() and jar.is_file() and level >= 34:
            candidates.append((level, jar))
    if not candidates:
        raise RuntimeError(f"No android.jar (API >= 34) found under {platforms_dir}")
    candidates.sort(key=lambda item: item[0], reverse=True)
    return candidates[0][1]


def parse_version_tuple(name):
    nums = [int(x) for x in re.findall(r"\d+", name)]
    return tuple(nums) if nums else (0,)


def find_build_tools(sdk_root):
    bt_root = sdk_root / "build-tools"
    if not bt_root.is_dir():
        raise RuntimeError(f"build-tools directory not found under {sdk_root}")

    required = ("aapt2", "d8", "zipalign", "apksigner")
    valid_dirs = []
    for entry in bt_root.iterdir():
        if entry.is_dir() and all((entry / tool).exists() for tool in required):
            valid_dirs.append(entry)

    if not valid_dirs:
        raise RuntimeError(f"No valid build-tools directory found under {bt_root}")

    bt_35 = [d for d in valid_dirs if d.name.startswith("35.")]
    pool = bt_35 if bt_35 else valid_dirs
    pool.sort(key=lambda d: parse_version_tuple(d.name), reverse=True)
    return pool[0]


def read_manifest_version(manifest_path):
    text = manifest_path.read_text(encoding="utf-8")
    code_match = re.search(r'android:versionCode="(\d+)"', text)
    name_match = re.search(r'android:versionName="([^"]+)"', text)
    if not code_match or not name_match:
        raise RuntimeError("Could not parse android:versionCode / android:versionName from AndroidManifest.xml")
    return code_match.group(1), name_match.group(1)


def main():
    parser = argparse.ArgumentParser(description="Build i keyboard APK")
    parser.add_argument(
        "--keystore",
        default="keystore/debug.keystore",
        help="Path to signing keystore (default: keystore/debug.keystore)",
    )
    parser.add_argument(
        "--alias",
        default=os.environ.get("KEY_ALIAS", "ios27key"),
        help="Keystore alias (default: ios27key)",
    )
    args = parser.parse_args()

    repo_root = Path(__file__).resolve().parent.parent
    manifest = repo_root / "AndroidManifest.xml"
    res_dir = repo_root / "res"
    src_dir = repo_root / "src"
    assets_dir = repo_root / "assets"

    version_code, version_name = read_manifest_version(manifest)
    sdk_root = find_android_home()
    android_jar = find_android_jar(sdk_root)
    bt_dir = find_build_tools(sdk_root)

    aapt2 = bt_dir / "aapt2"
    d8 = bt_dir / "d8"
    zipalign = bt_dir / "zipalign"
    apksigner = bt_dir / "apksigner"

    keystore_path = (repo_root / args.keystore).resolve() if not Path(args.keystore).is_absolute() else Path(args.keystore)
    if not keystore_path.is_file():
        raise FileNotFoundError(f"Keystore not found: {keystore_path}")

    keystore_pass = os.environ.get("KEYSTORE_PASS") or "android"
    key_pass = os.environ.get("KEY_PASS") or keystore_pass

    build_dir = repo_root / "build"
    dist_dir = repo_root / "dist"
    if build_dir.exists():
        shutil.rmtree(build_dir)
    build_dir.mkdir(parents=True, exist_ok=True)
    dist_dir.mkdir(parents=True, exist_ok=True)

    res_zip = build_dir / "res.zip"
    gen_dir = build_dir / "gen"
    classes_dir = build_dir / "classes"
    dex_dir = build_dir / "dex"
    gen_dir.mkdir(parents=True, exist_ok=True)
    classes_dir.mkdir(parents=True, exist_ok=True)
    dex_dir.mkdir(parents=True, exist_ok=True)

    unsigned_apk = build_dir / "unsigned.apk"
    aligned_apk = build_dir / "aligned.apk"
    out_versioned = dist_dir / f"i-keyboard-v{version_code}.apk"
    out_latest = dist_dir / "i-keyboard-latest.apk"

    print(f"Building i keyboard v{version_code} ({version_name})")
    print(f"Using android.jar: {android_jar}")
    print(f"Using build-tools: {bt_dir}")

    run([aapt2, "compile", "--dir", res_dir, "-o", res_zip])
    run([
        aapt2, "link",
        "-I", android_jar,
        "--manifest", manifest,
        "-A", assets_dir,
        "--java", gen_dir,
        "-o", unsigned_apk,
        res_zip,
        "--auto-add-overlay",
    ])

    java_files = sorted(src_dir.rglob("*.java")) + sorted(gen_dir.rglob("*.java"))
    if not java_files:
        raise RuntimeError("No Java source files found.")
    run([
        "javac",
        "-source", "8",
        "-target", "8",
        "-Xlint:-options",
        "-encoding", "UTF-8",
        "-classpath", android_jar,
        "-d", classes_dir,
        *java_files,
    ])

    class_files = sorted(classes_dir.rglob("*.class"))
    if not class_files:
        raise RuntimeError("No compiled .class files found.")
    run([
        d8,
        "--min-api", "26",
        "--lib", android_jar,
        "--output", dex_dir,
        *class_files,
    ])

    dex_files = sorted(dex_dir.glob("classes*.dex"))
    if not dex_files:
        raise RuntimeError("No classes*.dex generated by d8.")
    with zipfile.ZipFile(unsigned_apk, "a", zipfile.ZIP_DEFLATED) as zf:
        for dex in dex_files:
            zf.write(dex, dex.name)

    run([zipalign, "-p", "-f", "4", unsigned_apk, aligned_apk])
    run([
        apksigner, "sign",
        "--ks", keystore_path,
        "--ks-pass", f"pass:{keystore_pass}",
        "--key-pass", f"pass:{key_pass}",
        "--ks-key-alias", args.alias,
        "--out", out_versioned,
        aligned_apk,
    ])
    run([apksigner, "verify", "--print-certs", out_versioned])

    shutil.copy2(out_versioned, out_latest)
    print(
        f"SUCCESS: v{version_code} ({version_name}) -> "
        f"{out_versioned.name} ({out_versioned.stat().st_size} bytes), "
        f"{out_latest.name} ({out_latest.stat().st_size} bytes)"
    )


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        print(f"BUILD FAILED: {exc}", file=sys.stderr)
        sys.exit(1)
