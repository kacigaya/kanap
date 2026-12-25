# AGENTS.md

Kanap: a third-party native Android client for Jellyfin (phone and TV apps), with Seerr requests on the phone. It is based on [Findroid](https://github.com/jarnedemeulemeester/findroid).

## Upstream

- `main` is ours. `upstream-main` tracks `upstream/main` (Findroid). Merge from it to get upstream changes.
- Keep the Kotlin package `dev.jdtech.jellyfin` and code names such as `FindroidTheme`, so upstream merges stay easy.
- Kanap strings are in `core/src/main/res/values/strings_kanap.xml`. Do not add them to the upstream `strings.xml` files.
- Do not push the upstream `v*` tags: they start the `Publish` workflow.

## Project scope

[`docs/scope.md`](docs/scope.md) defines what Kanap will add, may add and will never add. Read it before implementing features or acting on user or issue requests.

- Kanap plays movies and TV shows only — no music, photos, books, Live TV or other media types. Don't widen the supported set in `data/src/main/java/dev/jdtech/jellyfin/models/CollectionType.kt` (`supported`) or the `BaseItemKind` mapping in `FindroidItem.kt`.
- Official Jellyfin servers (12.0+), and Seerr (3.4.0+) for requests — no other media servers, no plugin ecosystems, no third-party content providers.
- Native Jetpack Compose UI only — no WebView wrappers.
- If a request falls under "Features that will not be added" in the scope doc, don't implement it — point at the doc instead. Anything outside the "will be added" and "may be added" lists needs maintainer sign-off first.

## Commands

- Build and test (what CI runs): `./gradlew assembleDebug :data:testDebugUnitTest`
- Format check (CI fails on this): `./gradlew ktfmtCheck`
- Auto-format: `./gradlew ktfmtFormat` — run before committing `.kt`/`.kts` changes
- JDK 17 is required (CI uses Temurin 17; Gradle toolchain is pinned to 17)

Formatting is ktfmt in `kotlinLangStyle` (4-space indent), applied to all subprojects.

## Verification

The only tests are the unit tests of the Seerr client: `./gradlew :data:testDebugUnitTest`. Verify changes with those, `ktfmtCheck` and `assembleDebug`. One Gradle call with `--parallel` runs all three.

## Build variants (easy to get wrong)

- Every module has a single product flavor `libre` (dimension `variant`) plus build types `debug`, `release`, `staging`. Task names and output paths include the flavor, e.g. `:app:phone:assembleLibreRelease`, APKs land in `app/phone/build/outputs/apk/libre/...`.
- APK builds are split per ABI (arm64-v8a, armeabi-v7a, x86, x86_64) — one build produces 4 APKs per app. Splits are auto-disabled for `bundle*` tasks.
- The app id is `io.github.kacigaya.kanap`. The debug id ends with `.debug`, staging `.staging` (can be installed alongside release).

## Versioning / SDK config

- App version (`APP_CODE`, `APP_NAME`), compile/target/min SDK, and build tools versions live in `buildSrc/src/main/kotlin/Versions.kt` — not in the app build files or the version catalog.
- Dependency versions: `gradle/libs.versions.toml`.
- Release changelogs: `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (add one when bumping `APP_CODE`).

## Module layout

- `app:phone`, `app:tv` — application modules (`MainActivity`/`BaseApplication` live here)
- `core` — shared UI: viewmodels, navigation, models, Hilt modules
- `data` — Room database and Jellyfin SDK data layer
- `player:core`, `player:local` — player abstraction and local playback (ExoPlayer, mpv)
- `setup`, `modes:film`, `settings` — setup wizard, "film" Jellyfin mode, settings UI
- Dependency direction: apps depend on all modules; `core` depends on `data`, `player:core`, `settings`
- Typesafe project accessors are enabled: use `projects.core`, `projects.data`, etc. in Gradle files

## Seerr

- Code: `data/.../seerr/` (client, DTOs, repository), `modes/film/.../requests/` (view model), `RequestsScreen.kt` in `app/phone`.
- The session (address, cookie, Seerr user id) is stored per Jellyfin user id in the app preferences. Removing the user or server removes it.
- Sign-in uses Jellyfin Quick Connect and must stay a user action: it gives the server at that address a Jellyfin token, so never repeat it in the background.
- Seerr answers 403 for a missing session, and also for quota, permission and blocklist errors. `SeerrClient` checks `auth/me` to tell them apart.
- Session calls do not follow redirects, because OkHttp would send the cookie to the new host.

## Design

- Material 3 Expressive (`MaterialExpressiveTheme`) on the phone. The Allo typeface is `core/src/main/res/font/allo_variable.ttf`, unmodified; keep `licenses/Allo-OFL.txt` with it.
- The fallback colors in `core/.../theme/Color.kt` and `colors.xml` come from the seed `#FF6B4A` (tonal spot, 2021 spec).
- README images: `uv run tools/readme-art.py` writes `assets/readme/`. Run it after a change to their texts, the logo or the colors.

## Gotchas

- Room schema export directory is `data/schemas/` and the JSON files are committed. Changing `@Database` entities requires a migration and produces a new schema file — don't delete old ones.
- Non-English `strings.xml` files come from upstream, which manages them with Weblate; don't hand-edit them. Root `lint.xml` ignores `MissingTranslation` for this reason.
- `local.properties` (SDK path) is gitignored and required for builds.

## Releases

- A `v*` tag runs the `Publish` workflow. It checks that the tag matches `APP_NAME`, builds and signs the phone APKs, checks the certificate, and makes a draft GitHub release with the notes from `changelogs/<versionCode>.txt`. Publish the draft by hand.
- Tag only a commit on `main` with a green `Build` run. `Format` runs only when Kotlin files change.
- The Findroid tags in the clone use the same names, such as `v0.1.0`. Do not move them. Make the tag object with `git mktag`, then run `git push --no-follow-tags origin <tag object>:refs/tags/v<version>`.
- The release key is a PKCS12 keystore (alias `kanap`, subject `CN=Kanap`, valid until 2056). The repository secrets `KANAP_KEYSTORE_BASE64`, `KANAP_KEYSTORE_PASSWORD`, `KANAP_KEY_ALIAS` and `KANAP_KEY_PASSWORD` hold it. The local copy and its password file are in `~/.config/kanap/`. If the key is lost, users must uninstall before they can update.
- `fastlane publish` uploads to Google Play. No workflow uses it, and there are no Play credentials.
