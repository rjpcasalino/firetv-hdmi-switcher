#!/usr/bin/env bash
set -euo pipefail

DIR="$(cd "$(dirname "$0")" && pwd)"
FIRETV_ADDR="${FIRETV_ADDR:-192.168.12.15:5555}"

docker run --rm -v "$DIR:/work" -w /work ghcr.io/cirruslabs/android-sdk:35 bash -c '
set -e
BT=$(ls -d /opt/android-sdk-linux/build-tools/* | sort -V | tail -n1)
PLAT=$(ls -d /opt/android-sdk-linux/platforms/android-* | sort -V | tail -n1)
rm -rf build && mkdir -p build/res build/gen build/obj build/dex

"$BT/aapt2" compile --dir res -o build/res/
"$BT/aapt2" link -o build/unsigned.apk \
  -I "$PLAT/android.jar" \
  --manifest AndroidManifest.xml \
  --java build/gen \
  build/res/*.flat

javac -source 11 -target 11 -cp "$PLAT/android.jar" -d build/obj \
  src/net/rjpc/hdmiswitcher/MainActivity.java build/gen/net/rjpc/hdmiswitcher/R.java

"$BT/d8" --lib "$PLAT/android.jar" --output build/dex $(find build/obj -name "*.class")
cp build/unsigned.apk build/withdex.apk
(cd build/dex && zip -q ../withdex.apk classes.dex)
"$BT/zipalign" -f 4 build/withdex.apk build/aligned.apk

if [ ! -f debug.keystore ]; then
  keytool -genkeypair -v -keystore debug.keystore -storepass android -alias debug -keypass android \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=HDMI Inputs,O=Homelab,C=US" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
  --out hdmi-switcher.apk build/aligned.apk
'

echo "Built $DIR/hdmi-switcher.apk"

if [[ "${1:-}" == "--install" ]]; then
  nix shell nixpkgs#android-tools -c bash -c "
    adb connect '$FIRETV_ADDR'
    adb -s '$FIRETV_ADDR' install -r '$DIR/hdmi-switcher.apk'
    adb -s '$FIRETV_ADDR' shell am start -n net.rjpc.hdmiswitcher/.MainActivity
  "
fi
