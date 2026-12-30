#!/bin/bash
# Compila sin Android Studio. Necesita: apt install aapt apksigner zipalign dalvik-exchange, JDK 17+
# y ANDROID_JAR apuntando a un android.jar (API 34).
set -euo pipefail
cd "$(dirname "$0")"
J=${ANDROID_JAR:-/opt/androidlib/android-all-34.jar}
rm -rf build; mkdir -p build/clases build/gen
aapt2 compile --dir res -o build/res.zip
aapt2 link -I "$J" --manifest AndroidManifest.xml --java build/gen -o build/base.apk build/res.zip
javac -nowarn --release 8 -Xlint:-options -encoding UTF-8 -cp "$J" -d build/clases $(find src build/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/clases
(cd build && zip -q base.apk classes.dex)
zipalign -f 4 build/base.apk build/alineado.apk
# clave.jks y clave.txt (su contraseña) son privados y no se suben al repositorio.
# Consérvalos: sin ellos no se pueden instalar actualizaciones encima.
[ -f clave.txt ] || (umask 077; head -c 24 /dev/urandom | base64 | tr -d '\n' > clave.txt)
[ -f clave.jks ] || keytool -genkeypair -keystore clave.jks -storepass:file clave.txt -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname CN=Pestanas
apksigner sign --v2-signing-enabled true --ks clave.jks --ks-pass file:clave.txt --min-sdk-version 28 --out EdgeFlick.apk build/alineado.apk
apksigner verify --verbose --min-sdk-version 28 EdgeFlick.apk | head -5
