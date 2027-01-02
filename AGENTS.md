# AGENTS.md

Kanap: a third-party native Android client for Jellyfin (phone and TV apps), with Seerr requests on the phone. It is based on [Findroid](https://github.com/jarnedemeulemeester/findroid).

## Upstream

- Kanap no longer merges from Findroid. The layout and the packages follow [Muzik](https://github.com/kacigaya/muzik), so port an upstream fix by hand.
- Do not push the upstream `v*` tags: they start the `Release` workflow.

## Project scope

[`docs/scope.md`](docs/scope.md) defines what Kanap will add, may add and will never add. Read it before implementing features or acting on user or issue requests.

- Kanap plays movies and TV shows only — no music, photos, books, Live TV or other media types. Don't widen the supported set in `CollectionType` (`supported`) or the `BaseItemKind` mapping, in `core/src/main/kotlin/app/kanap/data/model/Items.kt` and `core/src/main/kotlin/app/kanap/data/jellyfin/ItemMappers.kt`.
- Official Jellyfin servers (12.0+), and Seerr (3.4.0+) for requests — no other media servers, no plugin ecosystems, no third-party content providers.
- Native Jetpack Compose UI only — no WebView wrappers.
- If a request falls under "Features that will not be added" in the scope doc, don't implement it — point at the doc instead. Anything outside the "will be added" and "may be added" lists needs maintainer sign-off first.

## Toolchain

- Gradle wrapper, AGP 9.5.3 (built-in Kotlin), Kotlin 2.5.0, JDK 21. The apps compile against `android-37.2`. Min SDK 29.
- `local.properties` (SDK path) is not committed. Without it, set `ANDROID_HOME`.
- kit (https://github.com/kacigaya/kit), the shared Compose UI library, comes from Maven Central as `io.github.kacigaya:kit-ui` and `kit-update` (`kit` in `gradle/libs.versions.toml`). `core` exposes `kit-ui` to both apps, and only the phone app has `kit-update`. Dependabot updates it. Its README has the API and rules.

## Commands

```sh
./gradlew testDebugUnitTest                        # unit and screenshot tests
./gradlew lintDebug                                # lint
./gradlew ktfmtCheck                               # format check, ktfmtFormat fixes it
./gradlew :app:assembleDebug :tv:assembleDebug     # debug APKs
```

CI (`.github/workflows/ci.yml`) runs all of them. One Gradle call with `--parallel` does the same locally.

To record the screenshots again after an intended visual change, run `./gradlew :app:testDebugUnitTest --tests '*ScreenshotTest' -Proborazzi.test.record=true`. Never record them to hide an unexplained failure.

To record them on GitHub instead, once `ci.yml` is on `main`, run `gh workflow run ci.yml --ref <branch> -f record=true` and copy the images from the `screenshots` artifact. On a pull request, a failed run uploads each new image in the `reports` artifact as `<name>_actual.png`.

## Layout

- `app/`: the phone app, package `app.kanap`. `ui/` has one folder for each feature (`setup`, `home`, `library`, `explore`, `search`, `detail`, `downloads`, `player`, `settings`), plus `navigation/`, `theme/`, and `components/`.
- `tv/`: the Android TV app, package `app.kanap.tv`. `ui/` has `setup`, `home`, `library`, `detail`, `player` and `settings`, and its theme is in `components/`.
- `core/`: the library that both apps share.
  - `data/model/`: the records that all code uses. It imports no other data folder.
  - `data/database/`: Room. `data/jellyfin/`: the Jellyfin client and the repositories. `data/seerr/`: the Seerr client. `AppPreferences` is in `data/`.
  - `download/`: the downloader and the WorkManager workers.
  - `playback/`: the playlist and the mpv player.
  - `viewmodel/`: one file for each screen, with its actions, events, and state, in the feature folders of `ui/`. A feature with one file stays in `viewmodel/`. `settings/SettingsCatalog.kt` has the list of all settings.
  - `util/` and `preview/`: helpers, and sample data for previews and tests.
- Tests use the folders of the source. `app/src/test/kotlin/app/kanap/fixtures/` has `ScreenshotTestBase` and the shared sample data. Each `*ScreenshotTest` writes to its own folder in `app/src/test/screenshots/`.
- `components/` never imports a feature folder of `ui/`. Code that several features use goes there.
- Do not rename or move these classes, because Android, WorkManager or the saved state stores their full names: `MainActivity`, `PlayerActivity`, `PhoneApp`, `KanapApp`, `DownloadReceiver`, the workers in `download/`, `ExploreList`, and everything in both `ui/Routes.kt` files. An enum in `rememberSaveable` is saved with its full name too, so `SearchFilter` is in `ui/Routes.kt`. A route saves its enums by position, so never remove or reorder an entry of `CollectionType` or `ExploreList`, not even one that is not supported.
- After a move of `CollectionType` or `ServerDatabase`, change `core/consumer-rules.pro` or the folder name in `core/schemas/`.
- `site/`: the download website. See "Website".
- `docs/`, `assets/`, `tools/`, `fastlane/`: the scope, the logo, README images and their script, and the Google Play listing.

## Architecture

- There is no dependency injection framework. `KanapApp` in `core` holds the shared objects as lazy properties, and code reads them with `context.kanap`. The phone app uses its subclass `PhoneApp`.
- Each view model is an `AndroidViewModel` that takes only the `Application`, so `viewModel()` creates it without a factory. `ViewModelTest` creates all of them.
- `KanapApp.repository` returns the online or the offline repository from the offline mode setting at each read. Do not cache it in a new long-lived object: `downloader` already keeps the one from its first use.
- The `Kanap` prefix on models, such as `KanapMovie`, avoids clashes with the Jellyfin SDK names.

## Build facts

- `kanap.versionCode` and `kanap.versionName` in `gradle.properties` set the version of both apps. Dependency versions are in `gradle/libs.versions.toml`.
- The app id is `io.github.kacigaya.kanap`. The debug id ends with `.debug`.
- APK builds are split per ABI (arm64-v8a, armeabi-v7a, x86, x86_64): one build makes 4 APKs per app. Splits are off for `bundle*` tasks.

## Updates

- `PhoneApp.updates` is the `UpdateController` of `kit-update`. It needs `SHA256SUMS.txt` and `kanap-<version>-<abi>.apk` in each GitHub release, so do not rename them.
- Debug builds have no update check, because their app id differs from the release.

## Seerr

- Code: `data/seerr/` and `viewmodel/ExploreViewModel.kt` in `core`, and `ui/explore/` in `app`. The Library page (`ui/library/MediaScreen.kt`) shows your libraries, then the lists of `SeerrDiscovery` (`discover/trending`, `discover/movies`, `discover/tv`) and your requests. Without a session, it ends with a row that opens `SeerrConnectRoute`.
- Seerr sends no title logos. `SeerrMedia.jellyfinId` (`mediaInfo.jellyfinMediaId`) gives the logo of a title on the server, and lets the search hide a Seerr result that the library already shows.
- The session (address, cookie, Seerr user id) is stored per Jellyfin user id in the app preferences. Removing the user or server removes it.
- Sign-in uses Jellyfin Quick Connect and must stay a user action: it gives the server at that address a Jellyfin token, so never repeat it in the background.
- Seerr answers 403 for a missing session, and also for quota, permission and blocklist errors. `SeerrClient` checks `auth/me` to tell them apart.
- Session calls do not follow redirects, because OkHttp would send the cookie to the new host.

## Design

- The phone navigation bar is `KanapNavBar` (`ui/navigation/NavBar.kt`), a copy of the one in Muzik, because `FloatingNavBar` of kit has no compact mode. A scroll down keeps only the current tab and Search, except while TalkBack touch exploration is on. It covers the content, so each tab screen adds `LocalBarSpace` to its bottom padding. The rail has the search button in its header. From 600 dp, a rail stays beside every page except the file editor, whose unsaved text a tab tap would discard, and `LocalNavigationRail` removes the start inset. `AdaptiveNavigation` from kit cannot hide its bar on detail pages while TalkBack is on, so Kanap does not use it.
- Use few containers: no filled cards behind rows, statuses, or seasons. The approved design is `docs/mockups/depth/index.html`, then `docs/mockups/kit-0.5.0/index.html`, then `docs/mockups/consistent-ui/index.html`, then `docs/mockups/ux-improvements/index.html`. Where they differ, the first one applies.
- Show messages in `LocalSnackbar`, which `KanapRoot` places above the navigation bar.
- The phone uses `KitTheme(KanapBrand)` from kit, through `KanapTheme`. Spacing uses the kit `Space` tokens. Settings, server addresses, About and the license screens use kit components and `KitScreen`. Use the kit `ConfirmDialog`, `ActionSheet`, `Banner`, `RefreshBox` and `ChoiceMenu` instead of new copies. The licenses come from the AboutLibraries plugin, and a license without a text opens its web page. `PageTopBar` draws the large page titles, and `CollapsingTopBar` the ones that shrink on scroll. `SectionHeader` draws every section title (`headlineSmallEmphasized`, because the emphasized title styles of kit are not bold). The TV app uses the dark scheme of the same brand with `androidx.tv.material3`.
- `ItemTitle` shows the logo of a movie or show, and the bold title if there is no logo or it does not load. The logo URL of a season has the tag of the poster, so a missing logo is only known from the failed request.
- The Resume button builds its own split button, because `SplitButton` of kit 0.5.0 cannot fill the width.
- A theme change must not recreate `MainActivity` (`configChanges="uiMode"`), so that `KitTheme` can fade. `MainState.themeMode` sets the theme. On Android 10 and 11, a change to System recreates it, because AppCompat does not send the new configuration to Compose.
- The predictive back card comes from kit (`BackCard`). `withBackCard` in `KanapRoot.kt` adds it to both back stacks, and `NavigationState.depth` tells it that a pop happened.
- `SearchRoute` is the only search. It asks the library and Seerr at the same time, and its filter shows only with a Seerr session. `bestMatchFirst` puts the best title first. `AppPreferences.recentSearches` keeps the last five opened titles for each user, and removing the user or server removes them.
- Depth: `ItemHeader`, `ItemSheet` and `ItemTopBar` draw the layers of the detail pages. `ItemPage` puts them together for movies, shows and episodes. `HeroDeck` is the card stack of Suggested and Trending below 600 dp. `artworkColor` samples the loaded picture for the color behind them, so it needs no data from the server. Only shows and collections on browse pages have `posterStack`.
- Shared pictures: each card has its own key from `rememberArtworkToken`, because one title can show in several rows. A tap stores the key and the item in `ArtworkTransitions.opened`, so the detail page shows the item before it loads. The picture of the page that closes flies in the overlay, then fades out over the finished new page. A back gesture uses `BackCard` instead, and `TrackBackGesture` turns the shared pictures off until it settles.
- Hold a card: `LiftMenu` runs its actions through `ItemActionsViewModel`. `LocalItemChanges` holds the new state until the page loads again.
- A swiped download is deleted when the Undo message closes or the page goes away (`DownloadsAction.OnSwipeCommit`).
- Button texts are bold through `KanapTheme`, and the icons are lines of 2.75 dp. The icons and buttons inside kit follow the theme of kit.
- The player keeps `PlayerView` and `PlayerControlView` from media3, which own the visibility, the timeout and the gestures. The controls (`PlayerControls.kt`) are a Compose view inside `PlayerControlView`, and everything else (`PlayerFeedback.kt` and `PlayerPanel.kt`) is a Compose view above the `PlayerView`, always with the dark scheme. `PlayerOverlayState` connects both views and the gestures. The approved design is `docs/mockups/player/index.html`.
- The player panel opens beside the picture from 720 dp, and as a bottom sheet below that. `PlayerActivity.movePicture` scales the video and subtitle views, because a scaled `SurfaceView` keeps playing. A parent cannot clip that surface, so `PlayerScrim` draws black around it.
- `PlayerPane` fits only the video in the space beside the panel, not the whole window. `PlayerScrim` covers the bars around the video, so `keepSubtitlesInside` adds padding to the subtitle view while the panel is open. mpv draws the bars inside a surface as large as the window, so `visiblePicture` takes the size of its video. `MPVPlayer` keeps mpv subtitles out of these bars (`sub-use-margins`), except while the picture is zoomed.
- While the panel is open beside the picture, nothing covers the picture: the play and jump buttons shrink and move below it, and the top bar goes away. The panel has its title at the top, named tabs at the bottom, and a slider for the speed. Here the app replaces the approved player mockup.
- The next-episode card needs an outro segment from the server. `PlayerViewModel` uses the text "Next episode" only if the outro ends near the end of the file.
- Form inputs are filled `TextField`s with `TextFieldDefaults.roundedShape` and `tonalColors()`.
- `KanapBrand.kt` is generated. Regenerate it instead of editing it: `uv run https://raw.githubusercontent.com/kacigaya/kit/v0.4.0/tools/gen_color_schemes.py "#FF6B4A" core/src/main/kotlin/app/kanap/KanapBrand.kt`, then run `./gradlew ktfmtFormat`. The colors in `colors.xml` come from the same seed.
- `core/src/main/res/font/allo_variable.ttf` replaces the kit font of the same name in the APKs. It is kit's Allo with the `ROND` axis fixed at 50, which cuts it from 2.4 MB to 1 MB. Build it as Muzik's `AGENTS.md` says. Keep `licenses/Allo-OFL.txt`.
- README images: `uv run tools/readme-art.py` writes `assets/readme/`. Run it after a change to their texts, the logo or the colors.

## Website

- `site/` is a Next.js static export (npm, Node 24 or later), made with the `android-site` skill. Per app: `app/config.ts` (the text), `app/tokens.css` (the 18 `KanapBrand` colors for light and dark), and `public/`. A template update replaces the other files, and `.template-version` records its version.
- Commands, in `site/`: `npm ci`, `npm test`, and `PAGES_BASE_PATH=/kanap npm run build`, which writes `out/`. Set `GITHUB_TOKEN` to avoid the API rate limit.
- The build and the browser read the newest published GitHub release, prereleases included. The Download button uses its universal APK, or the `arm64-v8a` APK if there is none, as in Kanap releases. The build fails if both are missing, so keep `-<abi>.apk` at the end of the APK names.
- "What's new" (`News` in `app/download.tsx`) shows the `- ` items of the newest release notes, so it updates with each release. The first six show at once: put the most important changes first in `CHANGELOG.md`. The section is not in the `android-site` template, so keep it (`page.tsx`, `download.tsx`, `release.ts`, `globals.css`) in a template update. The feature texts in `config.ts` are written by hand.
- `next dev` writes `site/AGENTS.md`. Do not commit it.
- `.github/workflows/pages.yml` deploys to https://kacigaya.github.io/kanap/ on a push to `main` that changes the site or the logo, on release events, and after the `Release` workflow. On a pull request, it only tests and builds. The Pages source of the repository must be "GitHub Actions".
- A `release` event runs on its tag, which cannot deploy, so the `redeploy` job starts the workflow again on `main`. Do not remove it.
- `ic_logo_glyph.xml` is the shape of `ic_logo.xml` in one color and without a margin, for the About page.
- `assets/logo.svg` is the shape and colors of `ic_logo.xml` on the launcher background. The build copies it to `site/public/`.
- `site/public/screen.jpg` is Home in `docs/mockups/depth/index.html` with the dark theme, not a capture of the app. It is rendered at 392 x 872 without the panel, the frame and the status bar, with the gradient logo and the "Latest Movies" arrow of the app, then scaled to 564 px wide. If Home changes, render it again. Its artwork comes from https://demo.jellyfin.org/stable (user `demo`, no password). Use that server for new pictures, because its media is free to show.
- The social preview image is `og.png`. It uses the dark colors (`preview` in `config.ts`).
- If `KanapBrand` changes, update `tokens.css` and `themeColor` in `config.ts`.

## Gotchas

- Never use `Modifier.recalculateWindowInsets()` in a page. The shared pictures place each page twice per frame, and while the page is scaled (back card, push, pop) the two positions differ, so the layout never finishes and the app freezes. `NavigationSuiteScaffold` already consumes the inset of the rail.
- Room schemas are in `core/schemas/` and are committed. A change to an entity needs a new database version, a migration, and a new schema file. Do not delete old ones.
- Translations came from Findroid and have no Weblate project now. Root `lint.xml` ignores `MissingTranslation`.
- All strings are in `core/src/main/res/values/strings.xml`.

## Releases

- To prepare a release, raise `kanap.versionCode` and `kanap.versionName`, and add a `## <version>` section to `CHANGELOG.md`.
- A `v*` tag runs `release.yml`. It checks the version and the notes, waits for the green `CI` run of the commit on `main`, signs the phone APKs, checks the certificate, and makes a draft GitHub release. Publish the draft by hand.
- The Findroid tags in the clone use the same names, such as `v0.1.0`. Do not move them. Make the tag object with `git mktag`, then run `git push --no-follow-tags origin <tag object>:refs/tags/v<version>`.
- The release key is a PKCS12 keystore (alias `kanap`, subject `CN=Kanap`, valid until 2056). The repository secrets `KANAP_KEYSTORE_BASE64`, `KANAP_KEYSTORE_PASSWORD`, `KANAP_KEY_ALIAS` and `KANAP_KEY_PASSWORD` hold it. The local copy and its password file are in `~/.config/kanap/`. If the key is lost, users must uninstall before they can update.
- `fastlane publish` uploads to Google Play. No workflow uses it, and there are no Play credentials.
