#!/usr/bin/env bash
# Copy generated shared JSON into every app bundle that needs it.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

mkdir -p "$ROOT/android/app/src/main/assets" "$ROOT/ios/Shared/Resources"
for name in layouts.json themes.json dictionaries.json; do
  cp "$ROOT/shared/$name" "$ROOT/android/app/src/main/assets/$name"
  cp "$ROOT/shared/$name" "$ROOT/ios/Shared/Resources/$name"
done
echo "Synced layouts.json, themes.json, dictionaries.json to Android and iOS."
