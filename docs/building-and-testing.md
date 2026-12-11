# Building and testing

Requires JDK 17 and the Android SDK (platform 35, build-tools 35). Minimum Android 8.0 (API 26).

## Setup (macOS, Homebrew)

```
brew install openjdk@17
brew install --cask android-commandlinetools
export JAVA_HOME=/usr/local/opt/openjdk@17
export ANDROID_HOME=/usr/local/share/android-commandlinetools
sdkmanager --licenses
sdkmanager --install "platform-tools" "platforms;android-35" "build-tools;35.0.0"
echo "sdk.dir=$ANDROID_HOME" > local.properties
```

## Tasks

| Command | Does |
| --- | --- |
| `./gradlew assembleDebug` | Builds `app/build/outputs/apk/debug/app-debug.apk` |
| `./gradlew testDebugUnitTest` | Unit tests across modules |
| `./gradlew :app:installDebug` | Installs on the connected device |
| add `--offline` | When dependencies are already cached |

Domain and presentation logic is covered by JVM unit tests; there are architecture tests for the
module rules. Manual device checks are in QA.md.

## Install on a device

Enable USB debugging, connect, run `./gradlew :app:installDebug`, then set KoLauncher as the
default home app. Developed against a Boox Palma 2 (e-ink) and a Pixel.

## Release facts

Application ID `io.github.woxakv.koreaderlauncher`. No analytics, telemetry or crash reporting,
FOSS dependencies only, distributed via F-Droid.
