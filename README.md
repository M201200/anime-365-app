<img src="docs/logo.svg" width="128" alt="A365">

# Anime 365 for Android

An unofficial Android client for [Anime 365](https://smotret-anime.com), not affiliated with the site. The interface is in Russian. There is one app for phones and tablets and another for Android TV.

- **Both apps:** new episodes and ongoing anime, catalog with filters, your list, video with subtitles, sign-in without a password, updates from inside the app
- **Phone and tablet:** episode downloads, picture-in-picture, screenshots of the video
- **TV:** control with the remote alone, episodes on the TV home screen, screen dimming

## Install

Download the APK from the [latest release](https://github.com/M201200/anime-365-app/releases/latest) and open it on the device: `anime-365-mobile.apk` for a phone or tablet, `anime-365-tv.apk` for Android TV. Android 8.0 or newer is required, and an Anime 365 subscription to watch video.

Android asks to allow installing apps from this source, and Play Protect may offer to scan the app, also when it updates; "Install without scanning" is under "More details". The app finds new versions itself and offers them with a green arrow button.

## Requirements for building

- Android Studio with JDK 25 (the version it bundles works)
- Android SDK Platform 37.1
- A phone, tablet, TV or emulator with Android 8.0 or newer
- An Anime 365 account; watching video needs a subscription

## Build and run

Open the folder in Android Studio, choose the `mobile` or `tv` configuration and press Run. From a terminal:

```
./gradlew assembleDebug
```

The APKs appear in `mobile/build/outputs/apk/debug/` and `tv/build/outputs/apk/debug/`. Debug builds are installed beside the released app and do not update themselves.

## Before you push

```
./gradlew spotlessApply
./gradlew spotlessCheck testDebugUnitTest lintDebug assembleDebug
```

The first command formats the code. The second runs the same checks as GitHub Actions.

### Tests against the live site

`LiveSiteTest` is skipped unless the `ANIME365_TOKEN` environment variable holds an access token. One of its tests adds an anime to that account's list and removes it again.

Keep tokens out of the code. `local.properties` is ignored by Git and is a safe place for one.

## Documentation

- [Architecture](docs/architecture.md): where things are and how to add a screen
- [Releasing](docs/releasing.md): how to publish a version and what the signing key needs
- [Design](docs/v1-design.md): scope, API notes and decisions

## Licence

[MIT](LICENSE). The genre icons, the TV menu icons and the update icon are [Material Design Icons](https://github.com/Templarian/MaterialDesign) by Pictogrammers, some of them combined or changed, under [Apache 2.0](licenses/apache-2.0.txt). The player icons are [Material Symbols](https://github.com/google/material-design-icons) by Google, under the same licence.
