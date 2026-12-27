# Features

What the apps do in cases that are not obvious from the screen, and why. File names are explained in [architecture.md](architecture.md).

## 1. The site

The apps use the [official API](https://smotret-anime.com/api-docs) of Anime 365. These things are missing from its documentation or differ from it:

| What | What the apps do | Where |
|---|---|---|
| Errors often arrive as HTTP 200 with an `error` body | The body is checked first, then the status | `core/api/ApiException.kt` |
| `/me` answers a guest with HTTP 200 | A token that no longer works is detected by `isLogined: false` | `core/auth/Account.kt` |
| A search text and filters do not work in one request | The apps search by title and filter the results themselves | `CatalogFilters.matches` |
| A season works only together with a year | A season alone is sent as that season of every year | `CatalogFilters.chips` |
| A maximum rating of `8` lets 8.99 through | The maximum is sent as `8.04`, which covers everything shown as 8.0 | `CatalogFilters.chips` |
| The list of anime has no episode totals | They are requested by ID with the undocumented `id[]` parameter, up to 400 at once | `Catalog.episodeTotals` |
| The video height in lists of translations is often higher than the real one | It is not used. Real heights come with the video links | `EpisodePlayer` |
| There is no list of genres or studios | Genres are listed in the code. A new one is shown by the name from the anime page and has no icon. There is no studio filter | `core/api/Genres.kt` |
| The QR sign-in is not documented | See section 2 | `core/auth/BrowserLogin.kt` |
| Comments and «Моменты» are not in the API | The apps leave them out | |

A `GET` request is repeated once, a second after a server error, unless the server is overloaded (HTTP 503). Other requests are never repeated. HTTP 408 and 429 count as server errors, so they never sign the user out or drop a watched mark.

**The site has several addresses, and some of them are blocked from time to time.** Two things depend on them, and neither affects the other:

- **The API** uses any address that works. When a request gets no answer, the app asks all the others from `siteAddresses` at once, repeats a `GET` request at the first that answers and stays with it, also after a restart. The next searches start at least 1, 5 and then 10 minutes after the previous one, so an outage does not bring the site more load. Another network or an hour without searches brings back the shortest pause. No search starts without a network or after a server error. `smotret-anime.app` sends uncompressed answers, so it is asked 3 seconds after the others, and an app that uses it checks the others once a day. `smotretanime.co` is not used, because it redirects every poster to `smotret-anime.co`. The user is not asked, because the answers are the same everywhere (`ApiAddress`).
- **Links to the site** open at the address the user chose in the settings or in the sign-in dialog, even if it does not respond (`siteLink`).

The site lists its current addresses in the profile of a signed-in user. It recommends `smotret-anime.app` in Russia. `hentai365.org` from that list is left out, because it is meant for hentai.

## 2. Sign-in and accounts

**Three ways to sign in.** The phone opens the browser with a code to confirm, the TV shows a QR code, and both accept an email and password. The first two use the QR sign-in of the site: the app opens a guest session, asks every 3 seconds whether the user has confirmed it, and exchanges the session for a token. It stops asking when the code expires and waits while the app is in the background. A code works at every address of the site, so choosing another one in «Войти через» changes only the link.

**The password is never stored.** The token is encrypted with a key from Android Keystore and left out of backups. If Keystore fails for a moment, the app opens signed out and tries the same token at the next start. If the key itself is broken, the next sign-in replaces it.

**Signing out removes only the token.** The rest stays on the device:

| Data | Belongs to |
|---|---|
| Positions, unsent watched marks, chosen translations, seek step | The account. Another account does not see them |
| Quality, subtitle settings, card or list view, folders, dimming, closed TV menu, address of the site | The device |
| Downloaded episodes | The device, but only signed-in users see them |

**Guests** can browse the site, but not watch video or keep a list.

## 3. Home, catalog and list

**«Новые онгоинги»** repeats "Рейтинг новых аниме" of the site: airing TV and ONA series of this and last year that have episodes, without the kids genre. The API has no such list, so the filters were found by comparing results (`Catalog.newOngoing`).

**«Новые серии»** shows each episode once, when its first translation appears. The feed of the site also contains new translations of old episodes, and those are left out (`newEpisodes` in `HomeViewModel.kt`).

**When lists load again:**

| List | Loads again |
|---|---|
| «Серии к просмотру» | Every time its screen is shown |
| Other home sections | When the phone's home screen is pulled down, and on return if they failed |
| «Мой список» | Every time its screen is shown |
| Catalog | When the search text or filters change |

**Without a connection** the home screen is one message for all sections, on the phone with a button to the downloaded episodes. Any other failure is shown in its own section, and sections that are already loaded stay (`connectionFailure` in `Loader.kt`).

**«Мой список»** is loaded whole, because the API sorts it only by last update and the apps sort it by title. A refresh stops at the first page that ends with a known entry, so it usually takes one request. An anime removed on the site may therefore stay visible until the app restarts (`UserList.entries`).

**Search with filters** pauses after every 200 titles until «Искать дальше» is pressed, so a rare combination does not load the whole catalog. The search text and filters come back when Android closes the app in the background.

## 4. Player

### Choosing the translation

The type chosen for this anime comes first, then the type chosen last in any anime, then the default order that starts with Russian subtitles. Within a type, the team chosen for this anime comes first. Teams are compared without the cast in brackets, because the cast changes between episodes. A downloaded translation comes before all of this (`EpisodeViewModel`).

### Playback

- **Video links are signed and expire.** They are requested only for the chosen translation. The phone asks when the episode page opens, to show the real quality, and reuses the answer for ten minutes. The TV starts playing at once and asks then.
- **Resuming.** An unfinished episode starts from the beginning and offers «Продолжить с …» for 10 seconds of playback. The old position is not overwritten until the offer is used or gone. Positions under 10 seconds are not offered.
- **`+85` skips an opening.** Openings last 90 seconds; the five left out are the time a user needs to press the button. The API does not tell where an opening is, so the button is always there until 85 seconds remain.
- **The seek step** is the same for the buttons and the double tap on the phone, picture-in-picture and a press on the TV. The last 10 seconds stay in memory, so short jumps back do not request the video again. While seeking, the time bar appears together with the number of seconds jumped so far. On the phone and tablet the number stands at the side of the screen, or in place of the seek button while the controls are shown.
- **Speed** stays for the next episode and returns to normal when the player is opened again.
- **When an address of the video fails**, the next one is tried. After the last one the player stops with an error, so it never retries in a loop.

### Subtitles

- **ASS files are downloaded before playback**, because the player stalls when it reads large ones from the network. They stay in the cache for a day.
- **ASS is drawn by `ass-media`** in its `EFFECTS_ATLAS` mode, which keeps effects in step with the picture. If the file cannot be loaded, the player switches to plain VTT. A drawing error first restarts the video once at the same position, and only the second one switches. If that fails too, the video plays without subtitles and «Повторить» loads them again.
- **Offset and size** are applied by writing a changed copy of the file and restarting the player at the same position, because the player has no such settings. The size changes only in styles used for speech, so signs stay in place. The offset is kept for each translation, the size for all videos.
- **Subtitles rise while the controls or the seek bar are shown**, so nothing covers them. For ASS the player switches to a second copy of the file with larger bottom margins, and a paused frame is drawn again. Signs and lines at the top stay in place. Screenshots are taken with the subtitles in their usual place.

### Phone only

- **A double tap** on the left or right side seeks. In the middle third it pauses or plays, but only while the controls are hidden, and they stay hidden after it.
- **Landscape means fullscreen** for signed-in users. The fullscreen button locks the orientation until the phone is held that way for a second with auto-rotate on.
- **The lock** ignores everything except «Разблокировать». It goes off when fullscreen ends or the video fails, so an error can always be left.
- **Filling the screen** crops the video. ASS subtitles are part of it, so they are raised into the part that stays visible. The size of the video comes from its format, because Media3 does not report it while subtitles are drawn into the frames.
- **Picture-in-picture** starts when the app is left or the video is slid down, also for a paused video.
- **Screenshots** need Android 10 and go to `Pictures/Anime 365` or the folder chosen in the settings. If that folder is gone, the first one is used. The profile counts them in the folder it opens, by the app's file name pattern, so other pictures there are left out.

## 5. Progress

- The position is saved every 10 seconds, on pause and on exit. It stays on the device, because the site does not store it.
- An episode is marked watched on the site once, at 90%, as the site itself does.
- A mark that could not be sent waits in the database. It is sent at the next app start, sign-in or mark. If the site refuses it, as it does for trailers, it is dropped. An answer the app cannot read leaves that mark in the queue and does not hold up the rest.

## 6. Downloads (phone and tablet)

**The queue** downloads one file at a time to spare the site. Android 14 and newer run it as a user-initiated job, older versions as a foreground service. It also continues when the app is opened. After signing out the current file may still finish, and the rest is paused until «Продолжить» is pressed.

**An interrupted download** continues from the last saved byte. After an error that may pass by itself it is retried three times, after 5, 20 and 60 seconds. The count starts again only when another megabyte has arrived, so a broken file cannot loop. If the site has no subtitle file for the translation, the video is saved without it.

**The download panel** shows the real qualities and sizes. Opening it asks the site for the links and for one byte of each file, because that answer contains the size.

**«Скачать все»** cannot know the real quality of every episode without asking for each, so the chosen height is an upper limit. «Загрузки» shows «до 1080p» until the download starts. An episode without the chosen team gets the team with the most episodes. Failed episodes of the same choice continue from where they stopped. Queued, paused and finished ones cannot be chosen again.

**Files** go to the app's own storage or a chosen folder, and each download remembers its folder. An unfinished video is called `.mp4.part`. A finished episode whose file is gone disappears from «Загрузки». If an unfinished file is removed during the download, only that episode fails. Other files in the folder are ignored.

**Another folder** is used by downloads that have not started yet. For finished ones the app offers to move the files, right after the change and later in the settings. A foreground service copies one file at a time as `.moving`, saves its new place and only then deletes the old one, so a stopped move loses nothing. On the same storage this needs free space for the largest episode only, and between two chosen folders there the system moves the video without copying. The dialog mentions space only when some is missing and says how much to free. Caches the system can clear count as free. An episode being watched switches to the moved file. The folder cannot be changed during a move.

**Watching** prefers the downloaded file. Its quality menu marks the saved heights and offers the others from the site. Without internet the episode page is built from the downloaded episodes of the anime. A saved file that cannot be played or has no video in it is replaced by the video from the site. If the saved subtitles are missing or are not subtitles, «Повторить» loads them from the site.

## 7. Updates

- The apps ask GitHub for the latest release when they open, at most once a day. The version row in the settings asks at any time.
- A found version is offered with a button and never installed by itself. On the phone it waits until no episode is being downloaded or moved.
- The phone app opens the APK in the browser, and the user installs the downloaded file. It has no permission to install apps, because Play Protect blocked version 1.1 as harmful and rated a build without the install permissions safe.
- The TV app downloads and installs the APK itself, because many TVs have no browser. Android asks for permission the first time. Android 12 and newer usually do not ask again; older versions ask every time.
- Android refuses an APK signed with another key. The TV app deletes such a file, so «Повторить» downloads it again.

## 8. TV

### Remote

| Where | Button | Action |
|---|---|---|
| Menu | ↑ ↓ | Move between items without opening pages, so no requests are sent |
| Menu | OK or → | Open the page |
| Menu | ← | Close the menu |
| Menu | Back | Ask before leaving the app |
| Page | Back, or ← on the leftmost item | Open the menu |
| Filters | Back | Apply all changes with one request |
| List editor | Back | Close without saving |
| Player, controls hidden | OK | Pause or play |
| Player, controls hidden | ↑ ↓ | Show the controls |
| Player, controls hidden or time bar focused | ← → | Seek |
| Player, seeking | Back | Return to the old position |
| Player, controls hidden | Back | Open the page of the anime, also when the episode was opened from the home screen or the launcher |
| Player, controls or time bar hidden by themselves less than a second ago | Back | Nothing the first time, so a late press does not close the player |

The media buttons of the remote work everywhere in the player.

### Menu

The closed menu is hidden. The app opens the menu once by itself, so that people know about it. «Показывать свёрнутое меню» in the settings brings back the strip with icons.

### Seeking

A press jumps by the step chosen in the settings: 2, 5, 10, 15 or 30 seconds, 10 by default. A hold moves by 2 seconds at first, then by 5, 10 and 30, and by 60 in videos longer than an hour.

A press inside the loaded part of the video shows the new place at once. Outside it the video jumps once, half a second after the last release, so several presses make one request. After a hold it jumps a quarter of a second after the release. `EpisodePlayer` remembers where the loaded part begins, because Media3 reports only its end. Back returns to the old position while the number of seconds is shown.

### Home screen of Android TV

- **«Серии к просмотру»** is a row of the app with up to 20 episodes. It copies the list whenever the app loads it, and a background job loads the list every 6 hours.
- **«Продолжить просмотр»** is a shared row of the TV. It gets an episode stopped after 2 minutes, or the next one after a finished episode, with one entry for each anime. It knows only what was watched on this TV.
- Both rows are switched on and off in the menu of the home screen, "Customize your Home screen". A row switched on again is filled the next time the app opens. Signing out empties both.
- An episode opened from either row continues from the saved position without asking.
- Google TV shows only «Продолжить просмотр».

### Screen dimming

After some time without presses (5 minutes by default) the screen darkens to protect it. The press that brings the picture back does nothing else. Dimming waits while a video plays or the on-screen keyboard is open, and the login screen is never dimmed, because its QR code has to stay readable.

A new dialog must report its presses with `reportPresses`, or the screen will darken while it is used.
