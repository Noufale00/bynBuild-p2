#!/usr/bin/env bash
set -euo pipefail

if ! command -v gradle >/dev/null 2>&1; then
  echo "Gradle is not installed. Install Gradle 8.9 and JDK 17, then run this script again." >&2
  exit 1
fi

gradle --no-daemon :app:assembleDebug
printf '\nAPK output: app/build/outputs/apk/debug/app-debug.apk\n'
