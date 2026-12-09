# Building against ATAK-CIV 5.9

`main` targets **5.8.0** — that is the TPC submission line. This branch
(`atak-5.9`) carries the single-line bump to `ATAK_VERSION = '5.9.0'`.

The ATAK plugin API version is a hard gate: a plugin built for 5.8.0 will not
load on a 5.9 ATAK, and vice versa. Each ATAK minor needs its own build and its
own TPC submission.

## Build

The 5.9.0.4 SDK is on mapdrive. Nothing in `local.properties` needs editing —
pass the SDK on the command line so the 5.8 setup stays intact:

```sh
cd plugin
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleCivRelease   -Psdk.path=/Volumes/mapdrive/atak/SDKs/ATAK-CIV-5.9.0.4-SDK   -Ptakdev.plugin=/Volumes/mapdrive/atak/SDKs/ATAK-CIV-5.9.0.4-SDK/atak-gradle-takdev.jar
```

SDK build stamp: `ATAK CIV SDK b0a0326 (1796354137)`.

## Verify the gate actually moved

Do not trust the filename — it is built from `ATAK_VERSION`, so a misconfigured
build still *looks* right. Check the manifest:

```sh
aapt2 dump xmltree --file AndroidManifest.xml   app/build/outputs/apk/civ/release/*.apk | grep -A1 plugin-api
```

Expect `com.atakmap.app@5.9.0.CIV`. Confirmed for
`ATAK-Plugin-transit-0.1.1-f64290dc-5.9.0-civ-release.apk`.

## Note on takdev

`sdk.path` is the property takdev reads. Do **not** set `takrepo.url` — it
switches takdev into DevKit mode and then demands tak.gov artifactory
credentials. See the comments in `plugin/local.properties`.
