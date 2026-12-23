#!/usr/bin/env bash
set -e
SDK=$(grep '^sdk.dir=' local.properties | cut -d= -f2-)
M=https://mirrors.cloud.tencent.com/AndroidSDK

has() { curl -fsL -r 0-0 --retry 3 -o /dev/null "$M/$1"; }
get() { # $1=zip  $2=target
  curl -fL -C - --retry 100 --retry-delay 5 --retry-all-errors -o "$HOME/$1" "$M/$1"
  t=$(mktemp -d); unzip -q "$HOME/$1" -d "$t"
  mkdir -p "$(dirname "$2")"; rm -rf "$2"; mv "$t"/* "$2"; rm -rf "$t"
}
use36() { sed -i '/compileSdk {/,/^    }/c\    compileSdk = 36' app/build.gradle.kts; }

P="$SDK/platforms"
if [ -f "$P/android-36.1/source.properties" ]; then echo "OK: 36.1"
elif has platform-36.1_r01.zip; then get platform-36.1_r01.zip "$P/android-36.1"
else
  if [ ! -f "$P/android-36/source.properties" ]; then
    if has platform-36_r02.zip; then get platform-36_r02.zip "$P/android-36"
    else get platform-36_r01.zip "$P/android-36"; fi
  fi
  use36
fi
ls "$SDK/platforms" "$SDK/build-tools"
