#!/usr/bin/env bash
# Checks the signed release build, then copies the files to publish into a folder.
# Usage: check-release.sh <folder> <version>
set -euo pipefail

out="$1"
version="$2"
# The SHA-256 of ByteWatch's release certificate. It's public: anyone can read it from the APK.
expected_cert="1c7a639b5d335005ad77ac91945f9540bd721cd838a206e1ce0fc1a0f546d5b2"

fail() { echo "::error::$1"; exit 1; }

apk="app/build/outputs/apk/release/bytewatch_release_$version.apk"
aab=app/build/outputs/bundle/release/app-release.aab
mapping=app/build/outputs/mapping/release/mapping.txt
[ -f "$apk" ] || fail "There is no signed APK. Check the signing secrets."
[ -f "$aab" ] || fail "There is no app bundle."

tools="$(ls -d "$ANDROID_HOME"/build-tools/*/ | sort -V | tail -1)"
apksigner="${tools}apksigner"; [ -f "$apksigner" ] || apksigner="${tools}apksigner.bat"
aapt2="${tools}aapt2"; [ -f "$aapt2" ] || aapt2="${tools}aapt2.exe"

cert="$("$apksigner" verify --print-certs "$apk" | sed -n 's/.*certificate SHA-256 digest: //p' | tr -d '\r' | head -1)"
[ "$cert" = "$expected_cert" ] || fail "The APK is signed with a different key: ${cert:-none}"

package="$("$aapt2" dump badging "$apk" | tr -d '\r' | sed -n '/^package:/p')"
id="$(sed -E "s/.* name='([^']*)'.*/\1/" <<< "$package")"
code="$(sed -E "s/.* versionCode='([^']*)'.*/\1/" <<< "$package")"
name="$(sed -E "s/.* versionName='([^']*)'.*/\1/" <<< "$package")"
[ "$id" = "io.github.ownagebyte.bytewatch" ] || fail "Unexpected app ID: $id"
[ "$name" = "$version" ] || fail "The APK is version $name, not $version"

# The APK records its commit. It must be the commit that gets tagged, or F-Droid can't match it.
commit="$(unzip -p "$apk" META-INF/version-control-info.textproto | sed -n 's/.*revision: "\(.*\)".*/\1/p')"
[ "$commit" = "$(git rev-parse HEAD)" ] || fail "The APK was built from another commit: ${commit:-unknown}"

mkdir -p "$out"
cp "$apk" "$out/"
cp "$aab" "$out/bytewatch_release_$version.aab"
gzip -c "$mapping" > "$out/mapping_$version.txt.gz"
(cd "$out" && sha256sum "bytewatch_release_$version.apk" > SHA256SUMS.txt)

echo "ByteWatch $version ($code) is ready."
