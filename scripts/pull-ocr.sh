#!/usr/bin/env bash
# Copies the latest OCR export from the phone into ~/timlai-data/ocr/<time>/.
# Uses run-as, so it works only with the debug build.
set -euo pipefail

package=io.github.devinph.timlai
dest=${1:-$HOME/timlai-data/ocr/$(date +%Y%m%d-%H%M%S)}
adb=$(command -v adb || echo "${ANDROID_HOME:-$HOME/Android/Sdk}/platform-tools/adb")

mkdir -p "$(dirname "$dest")"
chmod 700 "$HOME/timlai-data"
work=$(mktemp -d "$(dirname "$dest")/.pull.XXXXXX")
trap 'rm -rf "$work"' EXIT

for file in photos.jsonl run.json; do
    "$adb" exec-out run-as "$package" cat "no_backup/ocr/$file" > "$work/$file"
    if [[ ! -s $work/$file ]]; then
        echo "pull-ocr: no_backup/ocr/$file is missing or empty on the phone" >&2
        exit 1
    fi
done

mv "$work" "$dest"
trap - EXIT
printf '%s: %s photos, %s bytes\n' "$dest" "$(wc -l < "$dest/photos.jsonl")" "$(stat -c %s "$dest/photos.jsonl")"
