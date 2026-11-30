#!/usr/bin/env bash
# Stages sample files in a throwaway repo and checks which ones the hook blocks.
set -euo pipefail

hook="$(cd "$(dirname "$0")/.." && pwd)/.githooks/pre-commit"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cd "$work"
git init -q
git config user.email test@example.com
git config user.name test

png() { printf '\x89PNG\r\n\x1a\n\0\0\0\rIHDR\0\0\0\x01\0\0\0\x01\x08\x02\0\0\0\x90wS\xde' > "$1"; }

pass=0
fail=0
expect() {
    local want=$1 path=$2
    git add -f -- "$path"
    if "$hook" 2>/dev/null; then got=allowed; else got=blocked; fi
    git rm -q --cached -- "$path"
    if [[ $got == "$want" ]]; then
        pass=$((pass + 1))
    else
        fail=$((fail + 1))
        echo "FAIL: $path was $got, expected $want"
    fi
}

mkdir -p fixtures/synthetic src
echo 'fun main() {}' > src/Main.kt
png shot.png
png src/renamed.txt
png fixtures/synthetic/sample.png
echo '{"text":"x"}' > ocr.jsonl
echo '{"text":"x"}' > fixtures/synthetic/queries.jsonl
{ printf 'SQLite format 3\0\x10\0\x01\x01'; head -c 80 /dev/zero; } > index.bin
echo key > release.jks
echo key > fixtures/synthetic/release.jks
echo 'storePassword=x' > keystore.properties
echo '<svg xmlns="http://www.w3.org/2000/svg"/>' > diagram.svg
head -c $((6 * 1024 * 1024)) /dev/zero > fixtures/synthetic/big.bin

expect allowed src/Main.kt
expect allowed diagram.svg
expect allowed fixtures/synthetic/sample.png
expect allowed fixtures/synthetic/queries.jsonl
expect blocked shot.png
expect blocked src/renamed.txt
expect blocked ocr.jsonl
expect blocked index.bin
expect blocked release.jks
expect blocked fixtures/synthetic/release.jks
expect blocked keystore.properties
expect blocked fixtures/synthetic/big.bin

echo "$pass passed, $fail failed"
((fail == 0))
