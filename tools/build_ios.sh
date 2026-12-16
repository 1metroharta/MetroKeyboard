#!/usr/bin/env bash
# Build an UNSIGNED IPA on macOS with Xcode + XcodeGen.
# An unsigned IPA is for CI archives/inspection. To install on an iPhone,
# open ios/MetroKeyboard.xcodeproj in Xcode, set your Team and App Group,
# then Product > Archive and distribute through Xcode.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT/ios"

if ! command -v xcodegen >/dev/null 2>&1; then
  echo "xcodegen is required: brew install xcodegen" >&2
  exit 1
fi

xcodegen generate
xcodebuild \
  -project MetroKeyboard.xcodeproj \
  -scheme MetroKeyboard \
  -configuration Release \
  -destination 'generic/platform=iOS' \
  -sdk iphoneos \
  -derivedDataPath build \
  CODE_SIGNING_ALLOWED=NO \
  CODE_SIGNING_REQUIRED=NO \
  CODE_SIGN_IDENTITY="" \
  build

rm -rf /tmp/MetroKeyboardPayload
mkdir -p /tmp/MetroKeyboardPayload/Payload "$ROOT/dist/ios"
cp -R build/Build/Products/Release-iphoneos/MetroKeyboard.app /tmp/MetroKeyboardPayload/Payload/
(cd /tmp/MetroKeyboardPayload && zip -qry "$ROOT/dist/ios/MetroKeyboard-unsigned.ipa" Payload)
rm -rf /tmp/MetroKeyboardPayload
echo "IPA (unsigned): $ROOT/dist/ios/MetroKeyboard-unsigned.ipa"
