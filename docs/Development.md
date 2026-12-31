# Build and test Tindahan

Run the scripts from the repository root. Use Linux with Bash, JDK 21, Android SDK Platform 36, Build Tools 36.0.0, Python 3 and zip. The signing files belong outside the checkout. Set these paths to your own local files.

```bash
export TOOLS="$ANDROID_HOME/build-tools/36.0.0"
export SDK_JAR="$ANDROID_HOME/platforms/android-36/android.jar"
export KEY_FILE="$HOME/.tindahan/development.jks"
export PASS_FILE="$HOME/.tindahan/development.password"
bash build.sh
```

The result is `build/Tindahan.apk`. Use a separate development device or emulator for your own signed build. For tests, obtain [android-json from Maven Central](https://repo.maven.apache.org/maven2/com/vaadin/external/google/android-json/0.0.20131108.vaadin1/android-json-0.0.20131108.vaadin1.jar) and verify the checksum below. Run the host tests independently of the SDK and signing setup.

## Source and build

This is an original Java app using Android framework views, an app-private AtomicFile and an offline scanner. Build scripts use JDK 21, Android platform 36 and build tools 36.0.0 on Linux. Set TOOLS to the build-tools directory, SDK_JAR to android.jar, KEY_FILE to a single-entry keystore and PASS_FILE to its password file outside the source. Keep your own key for later updates. The local pilot signing key is excluded. A differently signed APK will not update this installation. Export test data before changing installations.

    bash build.sh
    bash check.sh /path/to/android-json.jar
    python3 tests/mutations.py /path/to/android-json.jar
    python3 tests/new_mutations.py /path/to/android-json.jar
    python3 tests/dish_mutations.py /path/to/android-json.jar
    python3 tests/batch_mutations.py /path/to/android-json.jar

Host test dependency com.vaadin.external.google:android-json (SHA-256 dfb7bae2f404cfe0b72b4d23944698cb716b7665171812a0a4d0f5926c0fac79) is not included. ZXing Core 3.5.3 from Maven Central is included unchanged under Apache 2.0. See lib/LICENSE-ZXing.txt and lib/NOTICE.txt.

The optional live product test is enabled by appending --live to the CatalogCheck command in check.sh. It sends two sample product codes. The default host tests simulate HTTP outcomes offline.

### Testing an upgrade

Use a disposable English-language Android emulator with an empty test installation. The 1.2 app, 1.3.1 app and 1.3.1 harness must be signed with the same key. For local reproduction, build the 1.2 source release with the same local test key. Do not run the harness on a working store.

    bash build.sh qa
    adb install /path/to/1.2/Tindahan.apk
    adb install build/Harness.apk
    adb shell am instrument -w -e phase seed ph.tapat.test/.Run
    adb install -r build/Tindahan.apk
    adb shell am instrument -w ph.tapat.test/.Run
    adb pull /sdcard/Android/data/ph.tapat.pos/files ./screens

Both runs should report PASS and INSTRUMENTATION_CODE 0. Run on the same calendar day. The seed creates a fictional store with a grocery and a recipe. The upgrade test temporarily changes the data and restores the fixture. The main APK excludes the test harness. Check the two instrumentation runs for failures.
