#!/usr/bin/env bash
# Checks that the release branch, app version and release notes belong together, before anything
# is built: the branch release/v1.2.0 must hold version 1.2.0, which must not be released yet.
set -euo pipefail

branch="$1"
fail() { echo "::error::$1"; exit 1; }

gradle=app/build.gradle.kts
version="$(tr -d '\r' < "$gradle" | sed -nE 's/^ *versionName = "([^"]*)".*/\1/p')"
code="$(tr -d '\r' < "$gradle" | sed -nE 's/^ *versionCode = ([0-9]+).*/\1/p')"

[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || fail "The version name should look like 1.2.3, not '$version'"
[ "$branch" = "release/v$version" ] || fail "The branch is $branch, but the app's version is $version"
[ -s "fastlane/metadata/android/en-US/changelogs/$code.txt" ] || fail "Release notes are missing: changelogs/$code.txt"

tags="$(git ls-remote --tags origin "refs/tags/v$version")" || fail "Couldn't read the existing tags"
[ -z "$tags" ] || fail "v$version is already released. Raise versionCode and versionName first."

echo "Releasing ByteWatch $version ($code) from $branch."
if [ -n "${GITHUB_OUTPUT:-}" ]; then
  { echo "version=$version"; echo "code=$code"; } >> "$GITHUB_OUTPUT"
fi
