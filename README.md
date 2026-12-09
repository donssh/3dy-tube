# 3DY-Tube

A YouTube client for Android TV / Fire TV with an interface modelled on the dark **YouTube TV** app (red accent, original logo).

3DY-Tube is a fork of [SmartTube](https://github.com/yuliskov/SmartTube) by yuliskov. It keeps everything SmartTube does (no ads, SponsorBlock, 4K/HDR, account sign-in…) and only changes the look and a few defaults.

> Not affiliated with YouTube or Google.

## Screenshots

| Home | Player |
|---|---|
| ![Home](images/3dy/home.jpg) | ![Player](images/3dy/player.jpg) |

| Search (on-screen keyboard) | Search results |
|---|---|
| ![Search](images/3dy/search.jpg) | ![Search results](images/3dy/search_results.jpg) |

| Channel |
|---|
| ![Channel](images/3dy/channel.jpg) |

## What changes compared to SmartTube

- **Dark YouTube TV theme**: #0F0F0F background, Roboto font, large cards with rounded thumbnails and a white outline on focus.
- **Left rail**: collapsed icons that expand on focus, YouTube-style section order (Home, Subscriptions, Library, History, Music, Live, Gaming, News, Sports, Settings).
- **Top bar**: "Search" pill, round profile picture, logo on the right.
- **Player**: YouTube TV button row (channel, Description, Subscribe | ⏮ ▶ ⏭ | 👍 👎 comments save | CC ⚙), title and timeline moved up, "Up next" row visible at the bottom. Likes and dislikes use icons, not emoji.
- **Search**: on-screen A–Z / &123 keyboard with live suggestions; channels shown as round avatars in the results.
- **Channel page**: header with avatar, name, subscriber count, Subscribe button and channel search.
- **Side panels** (description, comments, subtitles, settings) restyled.
- **Auto video quality** chosen from the measured bandwidth (4K60 → 480p), capped by what the device supports.
- No screen dimming when idle; logo on the startup screen.

The other SmartTube themes are still available in the settings.

## Installation

Download the APK from the [latest release](https://github.com/donssh/3dy-tube/releases/latest) (`armeabi-v7a` for Fire TV Stick 4K / 4K Max and most TV devices) and sideload it (e.g. with the Downloader app or `adb install`). Package `app.tdytube`, so it installs alongside SmartTube.

### Build from source

```bash
git clone --recurse-submodules -b 3dy-tube https://github.com/donssh/3dy-tube.git
cd 3dy-tube
export JAVA_HOME=/path/to/jdk-17        # JDK 17 required
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleStstableDebug -Dorg.gradle.jvmargs="-Xmx4g -XX:MaxMetaspaceSize=1g"
```

APKs (one per architecture) are generated in `smarttubetv/build/outputs/apk/ststable/debug/`. Fire TV Stick 4K / 4K Max devices are **32-bit**: use the `armeabi-v7a` APK.

```bash
adb connect <TV_IP>:5555
adb install -r smarttubetv/build/outputs/apk/ststable/debug/SmartTube_stable_*_armeabi-v7a.apk
```

## Credits and license

- [SmartTube](https://github.com/yuliskov/SmartTube) © 2020-present yuliskov, MIT license. The original README is in [README_SMARTTUBE.md](README_SMARTTUBE.md).
- Icons: [Material Symbols](https://fonts.google.com/icons) (Apache 2.0). Font: Roboto (Apache 2.0).
- The 3DY-Tube changes are released under the same MIT license (see [LICENSE](LICENSE)).
