<div align="center">

<picture><source media="(prefers-color-scheme: dark) and (max-width: 640px)" srcset="assets/readme/dark/banner-m.svg"><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/banner.svg"><source media="(max-width: 640px)" srcset="assets/readme/light/banner-m.svg"><img src="assets/readme/light/banner.svg" alt="Kanap: Jellyfin and Seerr for Android" width="100%"></picture>

<a href="https://github.com/kacigaya/kanap/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/btn-download.svg"><img src="assets/readme/light/btn-download.svg" alt="Download APK"></picture></a>
<a href="docs/scope.md"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/btn-scope.svg"><img src="assets/readme/light/btn-scope.svg" alt="Project scope"></picture></a>

<picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/badge-adfree.svg"><img src="assets/readme/light/badge-adfree.svg" alt="No ads"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/badge-tracking.svg"><img src="assets/readme/light/badge-tracking.svg" alt="No tracking"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/badge-m3e.svg"><img src="assets/readme/light/badge-m3e.svg" alt="Material 3 Expressive"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/badge-gpl.svg"><img src="assets/readme/light/badge-gpl.svg" alt="GPL-3.0"></picture>

</div>

Kanap is a third-party Android app for [Jellyfin](https://jellyfin.org). It plays your movies and shows, and requests new ones through [Seerr](https://github.com/seerr-team/seerr).

> [!NOTE]
> Kanap is a modified version of [Findroid](https://github.com/jarnedemeulemeester/findroid) by Jarne Demeulemeester and contributors. The changes started on December 25, 2026, from Findroid 1.2.1. They include the name, logo, design, and Seerr support.

<h2 id="features"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-features.svg"><img src="assets/readme/light/h-features.svg" alt="Features"></picture></h2>

<picture><source media="(prefers-color-scheme: dark) and (max-width: 640px)" srcset="assets/readme/dark/features-m.svg"><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/features.svg"><source media="(max-width: 640px)" srcset="assets/readme/light/features-m.svg"><img src="assets/readme/light/features.svg" alt="Features: your Jellyfin library, Seerr requests, two players, offline downloads, several servers and users, and private by design" width="100%"></picture>

<details>
<summary><b>All features</b></summary>

- Browse movies, shows, seasons, episodes, collections, and favorites. Home shows Continue Watching, Next Up, suggestions, and the latest media.
- Connect to Seerr with your Jellyfin account. You enter only the Seerr address.
- The Library page starts with your libraries and favorites. With Seerr, it also shows trending and popular titles to request, and the progress of your 20 most recent requests.
- One search covers your library and Seerr. You can play or request the best match at once, and your last five titles stay in the search.
- Hold a poster to play it, mark it as a favorite or watched, or download it.
- Download movies and episodes, and play them in offline mode. A bar shows the space that Kanap uses and the free space. Watch state syncs back to the server.
- Direct play only. Kanap does not ask the server to transcode.
- ExoPlayer
  - Video codecs: H.263, H.264, H.265, VP8, VP9, AV1. Support depends on the device.
  - Audio codecs: Vorbis, Opus, FLAC, ALAC, PCM, MP3, AAC, AC-3, E-AC-3, DTS, DTS-HD, TrueHD, through the ExoPlayer FFmpeg extension.
  - Subtitle codecs: SRT, VTT, SSA/ASS, PGSSUB. SSA/ASS has [limited styling support](https://github.com/google/ExoPlayer/issues/8435).
- mpv
  - Container formats: mkv, mov, mp4, avi.
  - Video codecs: H.264, H.265, H.266, VP8, VP9, AV1.
  - Audio codecs: Opus, FLAC, MP3, AAC, AC-3, E-AC-3, TrueHD, DTS, DTS-HD.
  - Subtitle codecs: SRT, VTT, SSA/ASS, DVDSUB.
  - Software decoding can be forced when hardware decoding has issues.
- Chapters with a list, gaps on the timeline, and gestures, trickplay, and media segments with a skip button or automatic skip. At the end credits, a card shows the next episode.
- Picture-in-picture.
- Light and dark themes, with Material You colors on Android 12 and later.
- An Android TV app, which you can build from source. It has no downloads and no Seerr requests.

</details>

<h2 id="install"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-install.svg"><img src="assets/readme/light/h-install.svg" alt="Install"></picture></h2>

Download the APK for your device from the [website](https://kacigaya.github.io/kanap/) or the [releases](https://github.com/kacigaya/kanap/releases), then open it on your phone. Most phones need the `arm64-v8a` file.

To verify a download, run `apksigner verify --print-certs` and compare the certificate SHA-256: `e24417afd7c28b087a9d8d1bcf6f839294dfe65026cbe18f087c248ae5f254da`.

| Requirement | Version |
|---|---|
| Android | 10 or later |
| Jellyfin server | 12.0 or later |
| Seerr server (optional) | 3.4.0 or later |

<h2 id="seerr"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-seerr.svg"><img src="assets/readme/light/h-seerr.svg" alt="Connect Seerr"></picture></h2>

1. In Jellyfin, check that Quick Connect is on.
2. In Kanap, open **Library**, tap **Connect to Seerr**, and enter the address of your Seerr server.
3. Tap **Connect**. Kanap signs you in with the Jellyfin account that you use in the app.

- This gives the Seerr server an access token for your Jellyfin account, so only connect to a server that you trust.
- Seerr must use the same Jellyfin server as Kanap.
- CSRF protection in the Seerr network settings blocks Kanap. It must be off.
- The session ends after 30 days without use. After that, connect again.
- If you enter an address without `https://` and with a port, Kanap tries `https` first, then `http`.
- Kanap requests the standard version of a title, not the 4K version.

<h2 id="build"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-build.svg"><img src="assets/readme/light/h-build.svg" alt="Build from source"></picture></h2>

Requirements: JDK 21 and the Android SDK with platform `android-37.2` and build-tools `36.0.0`. Set `sdk.dir` in `local.properties`, or set `ANDROID_HOME`.

```sh
git clone https://github.com/kacigaya/kanap.git
cd kanap
./gradlew :app:assembleDebug
./gradlew testDebugUnitTest lintDebug ktfmtCheck
```

The debug APKs are in `app/build/outputs/apk/debug/`, one for each processor type.

<details>
<summary><b>Technical specifications</b></summary>

- **Core platform**: Kotlin 2.5.0, AGP 9.5.3, JDK 21. Compile SDK 37.2, min SDK 29 (Android 10).
- **UI & design**: Jetpack Compose, Material 3 Expressive (`material3` 1.5.0), Navigation 3, a floating navigation bar on phones, and a rail on wide screens. Dynamic color (Material You) on Android 12+, brand colors from the seed `#FF6B4A` otherwise. The theme, the Allo typeface, and the settings and About components come from [kit](https://github.com/kacigaya/kit).
- **Jellyfin**: the official [Jellyfin Kotlin SDK](https://github.com/jellyfin/jellyfin-sdk-kotlin).
- **Seerr**: a small client over OkHttp and kotlinx.serialization.
- **Playback**: Media3 ExoPlayer and libmpv.
- **Storage**: Room, with WorkManager for sync.
- **Images**: Coil 3.

</details>

<details>
<summary><b>Project structure, CI, and releases</b></summary>

- Code: `app` is the phone app and `tv` is the Android TV app. `core` has everything that they share: data, downloads, playback, and view models.
- CI: `ci.yml` checks the format, runs the tests and lint, and builds both apps.
- Releases: a `v*` tag runs `release.yml`. It waits for the green CI run of the commit on `main`, signs the phone APKs with the key in the `KANAP_*` secrets, checks the certificate, and makes a draft release with the notes from `CHANGELOG.md`. The tag must match `kanap.versionName` in `gradle.properties`.
- Website: `site` is the download page. `pages.yml` deploys it to GitHub Pages, on each release too.
- README images: `uv run tools/readme-art.py` builds the images in `assets/readme/`. Run it after a change to their texts.

</details>

<h2 id="privacy"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-privacy.svg"><img src="assets/readme/light/h-privacy.svg" alt="Privacy"></picture></h2>

- No ads, no analytics, and no Kanap account.
- Kanap has no server. It talks only to the Jellyfin and Seerr servers that you enter.
- Seerr posters load through your Seerr server, so your phone does not contact TMDB.
- When you disconnect Seerr, Kanap deletes the session and asks Seerr to sign you out.

The full policy is in [PRIVACY.md](PRIVACY.md).

<h2 id="faq"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-faq.svg"><img src="assets/readme/light/h-faq.svg" alt="FAQ"></picture></h2>

- **Why does a video not play?** Kanap has no transcoding. Your device must support the format, so try the other player in the settings.
- **Why does Kanap say that Quick Connect failed?** Quick Connect is off in Jellyfin, or Seerr uses another Jellyfin server.
- **Can I use Overseerr or Jellyseerr?** No. Kanap needs the Quick Connect sign-in of Seerr 3.4.0.
- **Can I approve requests in Kanap?** No. Use the Seerr website for that.
- **Can I install Kanap next to Findroid?** Yes. The apps have different IDs and share no data.

<h2 id="credits"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-credits.svg"><img src="assets/readme/light/h-credits.svg" alt="Credits"></picture></h2>

Kanap is based on [Findroid](https://github.com/jarnedemeulemeester/findroid), whose authors wrote most of this app. Its translations come from the Findroid Weblate community. The idea of Seerr support in a Jellyfin app comes from [Swiftly](https://github.com/paulherter/swiftly-player).

The app text, the logo, and the README images use the [Allo](https://allo.joshpuckett.me/) typeface by Josh Puckett, under the SIL Open Font License 1.1 ([licenses/Allo-OFL.txt](licenses/Allo-OFL.txt)). The badge glyphs in this README are Material Symbols, under the Apache License 2.0.

Kanap is licensed under the **GNU General Public License v3.0** ([LICENSE](LICENSE)), like Findroid. Kanap is not affiliated with Jellyfin, Seerr, or Findroid.

In the app, Settings > About lists the open-source libraries with their licenses.
