#!/usr/bin/env bash
# Writes the Markdown notes for a SnapBack release.
# Usage: release_notes.sh <version> <apk> <out.md>
# Needs the full git history and tags (actions/checkout with fetch-depth: 0).
set -euo pipefail
VERSION="$1"; APK="$2"; OUT="$3"
REPO="${GITHUB_REPOSITORY:-Scouted444/SnapBack}"
SHA="${GITHUB_SHA:-$(git rev-parse HEAD)}"
RUN_URL="${GITHUB_SERVER_URL:-https://github.com}/${REPO}/actions/runs/${GITHUB_RUN_ID:-0}"
UPSTREAM="$(cat UPSTREAM_COMMIT)"
PREV="$(git describe --tags --abbrev=0 "${SHA}^" 2>/dev/null || true)"
APK_NAME="$(basename "$APK")"
SIZE_MB="$(awk -v b="$(stat -c %s "$APK")" 'BEGIN{printf "%.1f", b/1048576}')"
SHA256="$(sha256sum "$APK" | cut -d' ' -f1)"
HEADLINE="$(git log -1 --format=%s "$SHA")"
DATE="$(date -u '+%B %-d, %Y')"

{
  echo "<p align=\"center\"><img src=\"https://raw.githubusercontent.com/${REPO}/${SHA}/docs/banner.png\" alt=\"SnapBack\" width=\"100%\"></p>"
  echo
  echo "## 📱 SnapBack ${VERSION}"
  echo
  echo "> **${HEADLINE}**"
  echo
  echo "### ✨ What's new"
  echo
  if [ -n "$PREV" ]; then
    git log --no-merges --format="- %s ([\`%h\`](https://github.com/${REPO}/commit/%H))" "${PREV}..${SHA}"
    echo
    echo "<sub>Changes since [${PREV}](https://github.com/${REPO}/releases/tag/${PREV}) · [full diff](https://github.com/${REPO}/compare/${PREV}...${SHA})</sub>"
  else
    echo "- First release 🎉"
  fi
  echo
  echo "### 📲 Install"
  echo
  echo "1. Download **\`${APK_NAME}\`** below and open it on the phone (allow installs from this source)."
  echo "2. Press **Home** and choose **SnapBack → Always**."
  echo "3. Updating? Just install over the old version. Settings, skin and games stay."
  echo
  echo "### 📦 Download"
  echo
  echo "| File | Size | SHA-256 |"
  echo "|---|---|---|"
  echo "| \`${APK_NAME}\` | ${SIZE_MB} MB | \`${SHA256}\` |"
  if [ -f dist/skin-template.zip ]; then
    echo "| \`skin-template.zip\` | $(awk -v b="$(stat -c %s dist/skin-template.zip)" 'BEGIN{printf "%.1f", b/1048576}') MB | starter kit for your own skin |"
  fi
  echo
  echo "### 🎨 Skins included"
  echo
  line=""
  for d in skins/*/; do
    n="$(basename "$d" | sed -E 's/(^|-)([a-z])/ \U\2/g; s/^ //')"
    line="${line}${line:+ · }**${n}**"
  done
  echo "${line} — pick one in **Settings → Skins**."
  echo
  echo "<details><summary>🔧 Build details</summary>"
  echo
  echo "| | |"
  echo "|---|---|"
  echo "| Built | ${DATE} |"
  echo "| Source | [\`${SHA:0:7}\`](https://github.com/${REPO}/commit/${SHA}) |"
  echo "| Java engine | [J2ME Loader \`${UPSTREAM:0:7}\`](https://github.com/nikita36078/J2ME-Loader/commit/${UPSTREAM}) (Apache-2.0) |"
  echo "| Minimum Android | 5.0, made for Android 11 Go |"
  echo "| Build log | [GitHub Actions run](${RUN_URL}) |"
  echo
  echo "</details>"
} > "$OUT"
