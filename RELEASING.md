# Releasing BrainTraining

How to cut a release APK and publish it on GitHub. Everything below runs from the repository root.

## Before the first release: protect the signing key

The release key lives at `release-signing/braintraining-release.jks`. It is created automatically on
the first release build and is **not** committed — `.gitignore` excludes `*.jks`.

**Back this file up somewhere outside the repository.** Android identifies an app by its signing
key, so if the keystore is lost, anyone who installed an earlier APK cannot update in place; they
have to uninstall first and lose their app data. There is no way to recover or reissue the key.

The keystore password is currently hardcoded in `scripts/build-release-apk.sh` as
`braintraining-release`. That is workable for a hobby project, but it means the keystore file is
effectively unprotected if it ever leaks. To harden it later, move the password into
`keystore.properties` (already gitignored) or an environment variable and read it from the script.

## 1. Bump the version

`app/build.gradle.kts` hardcodes both version fields:

```kotlin
versionCode = 1
versionName = "1.0.0"
```

- `versionCode` must **increase by at least one** for every published release. Android uses it to
  decide whether an APK is an update.
- `versionName` is what people see. The About screen renders it via `BuildConfig.VERSION_NAME`.

## 2. Release from a clean tree

Build from committed code so the tag matches the artifact:

```bash
git status                 # should be clean
./gradlew test             # 15 tests, all green
git commit -am "Release 1.1.0"
git tag -a v1.1.0 -m "BrainTraining 1.1.0"
git push origin main --follow-tags
```

## 3. Build and sign

```bash
./scripts/build-release-apk.sh
```

The script runs `assembleRelease`, creates the keystore if it does not exist yet, then zipaligns and
signs the APK with `apksigner`. It prints the signer certificate and finishes at:

```
app/build/outputs/apk/release/app-release.apk
```

It needs `ANDROID_SDK_ROOT` or `ANDROID_HOME` set (or `zipalign`/`apksigner` on `PATH`) so it can
find the build tools.

## 4. Verify before publishing

The build script already prints the signature report at the end of step 3 — if it ends with
`Verifies` and both `v2 scheme` and `v3 scheme` are `true`, the APK is signed correctly and there is
nothing more to check.

To re-verify an APK later, note that `apksigner` is not on `PATH`; it ships inside the SDK build
tools, so resolve it first:

```bash
APKSIGNER=$(find "${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}/build-tools" -name apksigner | sort -V | tail -1)
"$APKSIGNER" verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

Also confirm the release build runs — release differs from debug, so a debug smoke test is not
enough:

```bash
./scripts/run-emulator.sh --skip-build          # boot a local emulator
adb -s emulator-5554 uninstall de.moritz.braintraining
adb -s emulator-5554 install app/build/outputs/apk/release/app-release.apk
```

Then open the app and check the version on the About screen.

Give the file a versioned name so the release page is readable:

```bash
cp app/build/outputs/apk/release/app-release.apk BrainTraining-1.1.0.apk
```

## 5. Publish on GitHub

The GitHub remote is `origin` → `https://github.com/VitiateXT/BrainTraining`.

### With the `gh` CLI

`gh` is not installed on this machine yet:

```bash
sudo apt install gh          # or: https://github.com/cli/cli#installation
gh auth login
```

Then create the release and attach the APK in one step:

```bash
gh release create v1.1.0 BrainTraining-1.1.0.apk \
    --title "BrainTraining 1.1.0" \
    --notes "What changed in this release."
```

To attach a rebuilt APK to a release that already exists:

```bash
gh release upload v1.1.0 BrainTraining-1.1.0.apk --clobber
```

### Through the web UI

1. Open <https://github.com/VitiateXT/BrainTraining/releases/new>.
2. Choose the tag you pushed in step 2 (`v1.1.0`).
3. Set the release title and write the notes.
4. Drag `BrainTraining-1.1.0.apk` into the **Attach binaries** area.
5. Publish the release.

## 6. Tell people how to install it

GitHub-hosted APKs are sideloaded, so the download is not an app-store install. Users need to allow
installation from their browser or file manager under
**Settings → Apps → Special app access → Install unknown apps**. Worth stating in the release notes.

## Note on the Codeberg mirror

`git remote -v` also lists `origin-codeberg`. Pushing tags there does not create a GitHub release —
run `git push origin-codeberg --follow-tags` separately if you want the mirror in sync, and upload
the APK to its own release page if you publish binaries there too.
