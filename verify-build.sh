#!/bin/sh
# Verify a Tacet release APK is reproducible.
# Usage: ./verify-build.sh tacet-v0.1.0.apk

set -eu

if [ $# -ne 1 ]; then
	echo "Usage: $0 <release-apk>" >&2
	exit 1
fi

RELEASE_APK="$1"

if ! command -v apksigcopier >/dev/null 2>&1; then
	echo "Error: apksigcopier is required. Install via: pip install apksigcopier" >&2
	exit 1
fi

echo "Building local APK..."
./gradlew assembleRelease

LOCAL_APK="app/build/outputs/apk/release/app-release.apk"

TMPDIR=$(mktemp -d)
trap 'rm -rf "$TMPDIR"' EXIT

echo "Copying signature from release APK to local build..."
apksigcopier copy-sig "$RELEASE_APK" "$LOCAL_APK" "$TMPDIR/resigned.apk"

RELEASE_SHA=$(sha256sum "$RELEASE_APK" | cut -d' ' -f1)
LOCAL_SHA=$(sha256sum "$TMPDIR/resigned.apk" | cut -d' ' -f1)

echo ""
echo "Release:  $RELEASE_SHA"
echo "Local:    $LOCAL_SHA"
echo ""

if [ "$RELEASE_SHA" = "$LOCAL_SHA" ]; then
	echo "PASS: Build is reproducible."
else
	echo "FAIL: Builds differ."
	exit 1
fi
