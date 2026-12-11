#!/usr/bin/env python3
"""Turns a J2ME Loader checkout into the RAZR V3 Launcher build.

Usage: patch_upstream.py <path-to-J2ME-Loader-checkout>

Each edit must find its anchor exactly once; if upstream changes shape the
build fails here with a clear message instead of producing a broken APK.
"""
import os
import re
import sys

APP_ID = "com.scouted444.razrv3"
APP_NAME = "RAZR V3 Launcher"


def edit(path, func):
    with open(path, encoding="utf-8") as f:
        src = f.read()
    out = func(src)
    if out == src:
        sys.exit(f"patch: nothing changed in {path}")
    with open(path, "w", encoding="utf-8") as f:
        f.write(out)
    print(f"patched {path}")


def sub_once(pattern, repl, src, flags=0, what=""):
    new, n = re.subn(pattern, repl, src, count=1, flags=flags)
    if n != 1:
        sys.exit(f"patch: anchor not found: {what or pattern}")
    return new


def main(root):
    # 1. project name -> app label
    edit(os.path.join(root, "settings.gradle"), lambda s: sub_once(
        r'rootProject\.name\s*=\s*"[^"]*"', f'rootProject.name = "{APP_NAME}"', s, what="rootProject.name"))

    # 2. app id, version from the CI run number, and no release-lint gate
    def gradle(s):
        s = sub_once(r'applicationId\s+"ru\.playsoftware\.j2meloader"', f'applicationId "{APP_ID}"', s,
                     what="applicationId")
        s = sub_once(r'versionCode\s+\d+',
                     'versionCode = 1000 + (System.getenv("GITHUB_RUN_NUMBER") ?: "0").toInteger()', s,
                     what="versionCode")
        s = sub_once(r'versionName\s+"[^"]*"',
                     'versionName = "1.0." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")', s, what="versionName")
        s = sub_once(r'lint\s*\{', 'lint {\n        checkReleaseBuilds false\n        abortOnError false', s,
                     what="lint block")
        return s
    edit(os.path.join(root, "app", "build.gradle"), gradle)

    # 3. the emulator's own screen stops being a separate home-screen icon;
    #    it stays reachable from Java Games > Emulator manager
    def manifest(s):
        return sub_once(
            r'(<activity\s+android:name="\.MainActivity".*?)'
            r'<intent-filter>\s*<action android:name="android\.intent\.action\.MAIN"\s*/>\s*'
            r'<category android:name="android\.intent\.category\.LAUNCHER"\s*/>\s*</intent-filter>',
            r'\1', s, flags=re.S, what="MainActivity launcher intent-filter")
    edit(os.path.join(root, "app", "src", "main", "AndroidManifest.xml"), manifest)


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(sys.argv[1])
