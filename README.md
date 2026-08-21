# BrainTraining

BrainTraining is a native Android brain training app built with Kotlin, Gradle, and Jetpack Compose. It focuses on three short-form mini-games that train arithmetic speed, ordered recall, and attention control. The project is inspired by [brainjogging](https://github.com/fkropfhamer/brainjogging) and released under the GNU GPL v3.

## Highlights

- Native Android app built with a modern Kotlin and Compose stack.
- Three fast game modes designed for short daily practice sessions.
- Simple local device-install scripts for repeatable debug builds.
- A dedicated release APK build script for GitHub publishing.
- GPL v3 licensed project suitable for open-source distribution.

## Game Modes

### Calculator Mode

Solve arithmetic tasks up to 1000 using:

- Addition
- Subtraction
- Multiplication
- Division without remainder

### Remembering Mode

Watch five digits flash on screen one by one, then enter the complete sequence in the exact same order.

### Colour Mode

Play a Stroop-style challenge where the displayed word and its ink colour differ. The correct answer is the ink colour, not the written word.

## Running Locally

Try the app on your development machine before putting a build on a phone:

```bash
./scripts/run-emulator.sh
```

The script creates the `braintraining` AVD on first use, boots it, installs the debug build, and
launches the app. Pass `--headless` to run without an emulator window, `--skip-build` to reuse the
existing APK, and `--cold-boot` to discard the saved emulator state. It needs the `emulator` and
`system-images;android-35;google_apis;x86_64` SDK packages plus read/write access to `/dev/kvm`.

To check both themes, toggle the emulator between them:

```bash
adb -s emulator-5554 shell cmd uimode night yes   # dark
adb -s emulator-5554 shell cmd uimode night no    # light
```

## Accessibility

Both themes are defined in `BrainTrainingTheme.kt`, and every container is declared together with
the content colour drawn on it. `ContrastTest` asserts each of those pairs against the WCAG AA
thresholds, so a palette change that makes text unreadable fails `./gradlew test` rather than
shipping.

## Release Builds

Use the release build script when you want a distributable APK instead of a debug APK:

```bash
./scripts/build-release-apk.sh
```

The generated release APK is written to `app/build/outputs/apk/release/app-release.apk`.

See [RELEASING.md](RELEASING.md) for the full flow: bumping the version, signing, verifying, and
publishing the APK on GitHub.

## Helper Scripts

- `./scripts/build-debug-apk.sh`: Builds the current debug APK.
- `./scripts/build-release-apk.sh`: Builds the release APK for publishing.
- `./scripts/run-emulator.sh`: Boots a local emulator and runs the debug build on this machine.
- `./scripts/install-debug-apk.sh`: Builds and installs the debug APK on a connected Android device.
- `./scripts/install-debug-apk.sh --skip-build`: Reuses the existing APK instead of rebuilding.

### License

This project is distributed under the GNU General Public License v3. See [LICENSE](LICENSE) for the full license text.

## Acknowledgements

- Inspired by [brainjogging](https://github.com/fkropfhamer/brainjogging)
- Built as a native Kotlin Android project with Gradle and Compose