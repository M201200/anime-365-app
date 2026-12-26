# Developer documentation

| Document | Read it to |
|---|---|
| This page | Build, run and test the apps |
| [Architecture](architecture.md) | Find the code of a feature and change it |
| [Features](features.md) | Learn what the apps do in unusual cases, and why |
| [Releasing](releasing.md) | Publish a version |

## What you need

- Android Studio with JDK 25 (the bundled one works)
- Android SDK Platform 37.1
- A phone, tablet, TV or emulator with Android 8.0 or newer
- An Anime 365 account; watching video needs a subscription

## Build and run

Open the folder in Android Studio, choose the `mobile` or `tv` configuration and press Run. From a terminal:

```
./gradlew assembleDebug
```

The APKs appear in `mobile/build/outputs/apk/debug/` and `tv/build/outputs/apk/debug/`.

A debug build has its own app ID ending in `.debug`. It is installed beside the released app, needs its own sign-in and never looks for updates.

## Before you push

```
./gradlew spotlessApply
./gradlew spotlessCheck testDebugUnitTest lintDebug assembleDebug
```

The first command formats the code. The second runs the same checks as GitHub Actions.

## Tests

| Tests | Where | What they cover |
|---|---|---|
| Unit | `src/test` of each module | Requests and answers of the site, filters, progress, downloads, subtitles, seeking |
| On a device | `core/src/androidTest` | The encrypted token and the databases |
| Live site | `LiveSiteTest` in `core` | The real API |

Unit tests use saved answers of the site and need no internet.

`LiveSiteTest` is skipped unless the `ANIME365_TOKEN` environment variable holds an access token. One of its tests adds an anime to that account's list and removes it again. Read the [API documentation](https://smotret-anime.com/api-docs) before you add a request, and keep requests few: the site is not ours.

## Rules

- No comments in code: names and structure explain it
- Russian texts are in `strings.xml` of `shared`
- Tokens, passwords and signed video links never appear in code, logs, tests or saved answers. `local.properties` is ignored by Git and is a safe place for a token of your own
