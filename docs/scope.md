# Kanap project scope

Kanap is based on [Findroid](https://github.com/jarnedemeulemeester/findroid) and started from its project scope. The main difference is Seerr support.

This document defines what Kanap is, what it will become, and — just as importantly — what it will never become.

It is the authoritative reference for:

- **Users**, to decide whether Kanap fits their setup.
- **Contributors**, to see what belongs in this project and what doesn't.
- **Issue triage**: feature requests that fall under "will not be added" are closed as out of scope, with a link to this document.

Kanap is developed in spare time. There are **no timelines or ETAs** — "will be added" below means intent, not a schedule.

## Guiding principles

1. **Simple, and it stays that way.** Kanap does a small number of things well. Every feature has to earn its complexity, and when in doubt the answer is no. For power users the escape hatch is configuration, not more features: the mpv backend can be tuned through the in-app `mpv.conf` and `input.conf` editors instead of Kanap growing a setting for every edge case.
2. **Movies and TV shows only.** Kanap browses and plays movies and series — streamed from the server or played back from Kanap's own downloads. No music, no photos, no books, no Live TV.
3. **Official Jellyfin servers, plus Seerr for requests.** Kanap talks to stock Jellyfin servers using the official API. The one other service is [Seerr](https://github.com/seerr-team/seerr), which is optional and only handles requests. No other media servers, no plugin ecosystems, no third-party content providers.
4. **Native Android.** Real native interfaces on phone and TV, built with Jetpack Compose. No WebView wrappers, no web-app shells.

## Supported media types

Kanap's goal is the best possible experience for watching movies and TV shows. The media types below are the only content in scope — everything else Jellyfin can serve is out of scope, and libraries of unsupported types are not shown in Kanap at all.

| Media type | Status |
| --- | --- |
| Movies | Supported |
| TV shows: series, seasons, episodes | Supported |
| Box sets (collections) | Supported |
| Mixed libraries and generic folders | Supported, as containers for movies and series — other content inside them is ignored |
| Trailers | Open in an external app (e.g. YouTube); in-app playback may be added later |
| Extras — behind the scenes, featurettes and other special features attached to a movie or episode | Not supported yet; in-app playback may be added |

Out of scope — will not be added:

- **Music** — artists, albums, songs, music videos
- **Playlists** — including video playlists
- **Photos** — photo libraries and photo viewing of any kind
- **Home videos** — personal video libraries are not movies or series
- **Books and audiobooks**
- **Live TV** — channels, program guides, tuner and IPTV sources, recordings

## Where Kanap is today

- **Phone app (released).** Server discovery and login (including Quick Connect), multiple servers and users, a home screen (Next Up, Continue Watching, suggestions, latest media), libraries, favorites, search with the last opened titles, actions when you hold a poster, collections, person pages and settings.
- **Playback.** Two interchangeable backends — ExoPlayer (default) and mpv — with chapters, trickplay, media-segment skipping, a card for the next episode at the end credits, audio and subtitle track selection (including external subtitles served by the Jellyfin server), playback speed and picture-in-picture. Direct play only today; transcoding is planned (below).
- **Downloads and offline.** Downloading movies and episodes into storage managed by Kanap (internal or removable, picked per download), selecting several downloads to delete them, deleting one episode of a show, the storage in use, an offline mode, and syncing watch state back to the server. Phone only for now.
- **Seerr requests.** Connecting to a Seerr server with the Jellyfin account (Quick Connect), browsing trending and popular titles in Library, searching together with the library, requesting a movie or chosen seasons, and seeing the status of your recent requests. Phone only.
- **App updates.** The phone app finds new Kanap releases on GitHub, downloads and checks the APK, and opens the Android installer.
- **Android TV app.** Built, not yet released.

## Features that will be added

- **Server-side transcoding.** Today Kanap only direct plays: if a device cannot decode a file, it will not play. Closing that gap is a committed goal — Kanap will send proper device profiles so the server can transcode or remux when direct play is not possible. It is in scope because it removes the biggest practical limitation of direct play, not because Kanap aims to grow playback knobs.
- **Android TV.** The TV app already exists in this repository but has not been released. Shipping and maintaining it is a committed goal. It stays focused: browsing and playback on TV, without phone-only conveniences such as downloads.
- **Syncplay.** Watch-together sessions with other Jellyfin clients, over the Jellyfin websocket API.
- **Casting.** Playback on cast-capable devices and TVs.
- **Completing downloads.** Downloads are core, and the current experience gets finished rather than replaced — including downloading whole seasons. Downloads stay managed by Kanap; they will not turn it into a general-purpose downloader.
- **Media version selection.** Choosing between multiple versions of a movie or episode worked before the Compose rewrite and regressed; restoring it is part of the plan.

## Features that may be added

Everything below fits the principles and is genuinely considered — but nothing here is a promise. Demand, design cost and simplicity decide.

**Player and playback**

- In-app playback of extras and trailers
- External audio files
- Audio and subtitle delay controls
- A default playback speed setting
- Sleep timer
- Better handling of multi-part movies

**Browsing and interface**

- Library filters, e.g. by genre, year or watched state
- Adjustable grid density
- Thumbnails in Continue Watching and Next Up rows
- Clearer handling of specials (season 0)

**Downloads and offline**

- A remembered default storage location for downloads
- Automatic switching to offline mode when the server is unreachable
- Making downloads accessible outside Kanap — undecided; downloads are managed by Kanap today

**Seerr**

- Requests on the TV app
- 4K requests
- Cancelling your own requests

**Connection and login**

- Showing the underlying cause of connection failures
- Entering a Quick Connect code in Kanap to authorize another device

## Features that will not be added

**Other servers, plugins and extensions**

- **Other media servers.** Emby, Plex, or re-implementations of the Jellyfin API. Kanap speaks only to official Jellyfin servers.
- **A plugin or extension system inside Kanap.** No installable themes, scripts or add-ons.
- **Features for third-party server plugins.** Kanap stays compatible with stock Jellyfin servers and will not build client features around specific third-party server plugins.
- **Third-party content providers.** No OpenSubtitles or similar integrations; subtitles and metadata come from the Jellyfin server.

**Beyond a client**

- **Seerr administration** — approving or declining requests, managing users, quotas and Radarr or Sonarr settings. That is what the Seerr web client is for.
- **Server administration and library management** — metadata editing, user management, dashboards. That is what the Jellyfin web client is for.
- **Feature parity with the Jellyfin web client.** Kanap is deliberately not a re-implementation of the web UI. If the web client does it and this document doesn't mention it, assume it is not a goal.
- **Every niche as a setting.** The mpv `mpv.conf` and `input.conf` editors are the escape hatch; Kanap's own settings stay small.

**Media types.** See [Supported media types](#supported-media-types) above — that list is firm.

## Compatibility

- **Jellyfin server.** Official Jellyfin 12.0 or newer. Older versions are out of support.
- **Seerr.** Version 3.4.0 or newer, set up with the same Jellyfin server. Quick Connect must be on in Jellyfin. CSRF protection must be off in the Seerr network settings, because it blocks clients other than the Seerr web page.
- **Android.** The phone app requires Android 10 or newer. The Android TV app targets TV devices.
- **Devices and codecs.** Kanap implements no codecs of its own; decoding depends on the device through ExoPlayer (default) or mpv. See the README for supported codec lists. Planned transcoding support is how files a device cannot decode will still play.

## How this document is used

- Feature requests covered by "will not be added" are closed as out of scope, with a link here — please don't file issues for them.
- "Features that may be added" are open to discussion (issues), but they are not commitments, and repeated requests don't turn a *may* into a *will*.
- Bug fixes, accessibility, polish and restoring regressed functionality are always in scope, regardless of this document.
- This document changes through pull requests and discussions, but "will not be added" is sticky: moving something out of that section means arguing against the simplicity principle, and the bar is high.
