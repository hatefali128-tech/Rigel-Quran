#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"
JS=app/src/main/assets/three.min.js
[ -s $JS ] || curl -fL -o $JS https://cdnjs.cloudflare.com/ajax/libs/three.js/r134/three.min.js
[ -f local.properties ] || echo "sdk.dir=${ANDROID_HOME:-$HOME/Android/Sdk}" > local.properties
chmod +x gradlew
./gradlew assembleDebug
find app/build/outputs/apk -name '*.apk'
