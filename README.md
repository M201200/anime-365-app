<img src="docs/logo.svg" width="128" alt="A365">

# Anime 365 for Android

An unofficial Android client for [Anime 365](https://smotret-anime.com), not affiliated with the site. The interface is in Russian. A phone app comes first, then an Android TV app.

**Status:** in development. Browsing, search and list editing are written; video playback and the TV app are not there yet.

## Requirements

- Android Studio with JDK 25 (the version it bundles works)
- Android SDK Platform 37.1
- A device or emulator with Android 8.0 or newer
- An Anime 365 account; watching video needs a subscription

## Build and run

Open the folder in Android Studio, choose the `mobile` configuration and press Run. From a terminal:

```
./gradlew assembleDebug
```

The APK appears in `mobile/build/outputs/apk/debug/`.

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
- [Design](docs/v1-design.md): scope, API notes and decisions

## Licence

[MIT](LICENSE). The genre icons are [Material Design Icons](https://github.com/Templarian/MaterialDesign) by Pictogrammers, some of them combined or changed, under [Apache 2.0](licenses/apache-2.0.txt). The player icons are [Material Symbols](https://github.com/google/material-design-icons) by Google, under the same licence.
