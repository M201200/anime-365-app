<div align="center">

<img src="docs/logo.svg" width="112" alt="A365">

# Anime 365 for Android

An unofficial [Anime 365](https://smotret-anime.com) client for phones, tablets and Android TV

[Русский](README.md) | **English**

[![Version](https://img.shields.io/github/v/release/M201200/anime-365-app?label=version&color=2E7D32)](https://github.com/M201200/anime-365-app/releases/latest)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-2E7D32)
[![MIT licence](https://img.shields.io/badge/licence-MIT-2E7D32)](LICENSE)

[![Download for phone and tablet](https://img.shields.io/badge/Download-Phone%20and%20tablet-2E7D32?style=for-the-badge&logo=android&logoColor=white)](https://github.com/M201200/anime-365-app/releases/latest/download/anime-365-mobile.apk)
[![Download for Android TV](https://img.shields.io/badge/Download-Android%20TV-2E7D32?style=for-the-badge&logo=android&logoColor=white)](https://github.com/M201200/anime-365-app/releases/latest/download/anime-365-tv.apk)

<img src="docs/images/cover.png" width="900" alt="The app on a TV and on a phone">

</div>

I made this app for myself, but tried to follow best practices along the way. It is an open source project, so you are welcome to contribute: here are the [rules for developers](#for-developers).

Anime 365 is a Russian streaming site, so the interface of the apps is in Russian.

## What the app has

**Catalog and list**

- The home page shows episodes to watch, new episodes and newly airing anime
- A full anime catalog with search and filters (except by studio)
- Your list of anime by status

**Player**

- Subtitles keep all their styles and effects. Their size and timing relative to the video are adjustable
- The chosen translation is remembered for each anime (stored on the device)
- An episode can be continued from where you stopped (stored on the device). Watched episodes are marked on the site automatically
- The `+85` button skips the opening quickly and easily in one click
- A choice of quality and playback speed

**Phone and tablet only**

- Episodes and whole seasons can be downloaded to the app's storage or a folder of your choice, for watching offline or on a weak connection
- The video can shrink to picture-in-picture
- A frame can be saved as an image (Android 10 and newer)
- The player has a fill-screen mode and a lock against accidental touches

**TV only**

- Everything is controlled with the remote. A short press seeks by 10 seconds, and holding the button seeks smoothly to find the exact moment
- Episodes to watch and unfinished episodes can be placed right on the Android TV home screen. Google TV shows only the unfinished ones
- Screen dimming when idle. The delay and strength are adjustable

**Sign-in.** On a phone you can sign in through the browser, on a TV with a QR code. These two ways are not in the official API but taken from the website, so they may break when the site changes. A password works too. It is sent only to the site, and the app never stores it. You can also enter without an account, but watching video and many other things will not be available.

## What it does not have and why

| Missing | Why |
|---|---|
| Comments and «Моменты» (Moments) | They are not in the official API of the site |
| Paying for a subscription, changing the password or avatar | The API does not allow this, so the app simply opens the right page of the site |
| Resuming an episode at the same minute on another device | The site does not remember where you stopped, so the app keeps it only on your device. Watched episodes are marked on the site and visible everywhere |
| A filter by studio | The API has no list of studios |
| Ads and analytics | I do not plan to make money on this project at the moment (or probably ever) and have no need to collect user telemetry |

I may add comments with «Моменты», a studio filter and profile settings later, if the site's administration extends its API or allows me to use the requests of the website.

## Screenshots

<details>
<summary><b>Phone</b></summary>

<p align="center">
  <img src="docs/images/phone-home.jpg" width="31%" alt="Home page">
  <img src="docs/images/phone-title.jpg" width="31%" alt="Anime page">
  <img src="docs/images/phone-downloads.jpg" width="31%" alt="Downloads">
</p>
<p align="center">
  <img src="docs/images/phone-player.jpg" width="94%" alt="Fullscreen player">
</p>

</details>

<details>
<summary><b>TV</b></summary>

<p align="center">
  <img src="docs/images/tv-player.jpg" width="94%" alt="Player">
</p>
<p align="center">
  <img src="docs/images/tv-home.jpg" width="47%" alt="Home page">
  <img src="docs/images/tv-title.jpg" width="47%" alt="Anime page">
</p>

</details>

## Installation

Installing the app requires a device with Android 8.0 or newer. Watching anime requires a [subscription](https://smotret-anime.com/support/index). Without a subscription only the catalog, the anime pages and your list (after signing in) are available. Video playback is not.

**Phone and tablet**

1. Download [anime-365-mobile.apk](https://github.com/M201200/anime-365-app/releases/latest/download/anime-365-mobile.apk) and open the file.
2. Allow installing from this source when Android asks.

**TV**

1. Download [anime-365-tv.apk](https://github.com/M201200/anime-365-app/releases/latest/download/anime-365-tv.apk) in a browser on the TV, or send the file from a phone, for example with Send files to TV.
2. Open the file on the TV and allow installing from this source.

Play Protect may offer to scan the app, because it does not come from Google Play.

**Updates.** The app finds a new version itself and shows a button with a green arrow. On a TV the update is installed right from the app, on a phone and tablet the file is downloaded in the browser. Nothing is installed without your consent.

## Changelog

<details>
<summary><b>All versions</b></summary>

### 1.2 (27 December 2026)

- Phone and tablet: updates are now downloaded in the browser. The app no longer needs the install permission, which may have been why Play Protect blocked version 1.1
- TV: no changes, updates are still installed from the app

### 1.1 (27 December 2026)

- The seek step can be chosen in the settings: 2, 5, 10, 15 or 30 seconds. Each account has its own (stored on the device)
- Seeking inside the loaded part of the video is now instant, and the screen shows how many seconds you have jumped
- When the site's domain is unavailable, the app now switches automatically to the one that answers first. The address for opening the site can be chosen in the settings and in the window for signing in through the browser or by QR code
- Phone and tablet: a double tap in the center of the video pauses it when the player controls are hidden
- TV: Back from the player opens the anime page. If the player controls have just hidden by themselves, an accidental press of Back does not close it
- TV: the closed menu is now hidden. It can be brought back in the settings

### 1.0 (26 December 2026)

- First version for phones, tablets and TV
- In-app updates

</details>

## Feedback

If you have a suggestion or find a bug, report it in the [Issues](https://github.com/M201200/anime-365-app/issues) of this repository.

## How it's built

Kotlin, Jetpack Compose with Material 3, Compose for TV, Media3, Room, Retrofit, WorkManager and Coil.

| Module | Contents |
|---|---|
| `core` | API client, sign-in, progress, downloads. No UI |
| `shared` | View models and the player, used by both apps |
| `mobile` | Phone and tablet screens |
| `tv` | TV screens and home screen rows |

Some of the harder problems:

- **Styled subtitles.** They are drawn into the video frames, so effects stay in step with the picture. While the controls are shown, spoken lines rise above them and on-screen signs stay in place, even on a paused frame.
- **Downloads that survive interruptions.** They continue from the last saved byte. Moving finished episodes to another folder deletes each old file only after the new one is saved, so a stopped move loses nothing.
- **Focus on TV.** Something must always be focused, and Compose does not guarantee it when content loads, fails or is replaced. The apps handle these cases themselves.
- **Updates without a store.** A pushed tag builds two signed APKs on GitHub Actions, and the apps offer the published release from inside.

About 180 unit tests run without the network, and every push is checked for formatting, tests and lint.

## For developers

The [documentation](docs/README.md) covers the architecture, the unusual cases and how to build the apps.

Please write all commits and comments in English. Try not to leave comments in the code: it should be self-documenting.

## Disclaimer

This is an unofficial project, not affiliated with Anime 365. The apps do not distribute video: it comes from the site through your own account.

## Licence

[MIT](LICENSE). The genre icons, the TV menu icons and the update icon are [Material Design Icons](https://github.com/Templarian/MaterialDesign) by Pictogrammers, some of them combined or changed, under [Apache 2.0](licenses/apache-2.0.txt). The player icons are [Material Symbols](https://github.com/google/material-design-icons) by Google, under the same licence.
