# Anime 365 Android: v1 design

- **Date:** 2026-12-23
- **Status:** approved

## Goal

A native Android client for [Anime 365](https://smotret-anime.com) with a Russian interface. The main target is Android TV (Homatics box). The phone app is built first because its UI is simpler, and the TV app then reuses the shared code.

## Scope

**v1, phone**

- Login
- Home, search with genre filters, series page, my list
- Player with ASS subtitles, quality and translation selection
- Automatic watched marking and resume from the saved position

**After v1, in this order**

1. TV app
2. Features the official API does not cover: comments, "Активные обсуждения", "Моменты" and studio (see "Later: features outside the API")
3. Offline downloads

**Excluded:** uploading translations.

## Project

| Item | Value |
|---|---|
| Package | `io.github.m201200.anime365` |
| Minimum SDK | 26 (Android 8.0) |
| Compile SDK | 37.1 |
| Target SDK | 37 |
| Licence | MIT |
| API client ID (`app`) | `app-16b8a00577ad03aa1f0a9f1a`, public by design |

### Modules

| Module | Contents |
|---|---|
| `core` | API client, login, token storage, list, progress |
| `shared` | View models, player logic, Russian texts |
| `mobile` | Phone UI |
| `tv` | TV UI, added after the phone app works |

How they fit together is described in [architecture.md](architecture.md).

### Libraries

| Purpose | Library |
|---|---|
| Phone UI | Jetpack Compose, Material 3 |
| TV UI | Compose with `androidx.tv:tv-material` |
| Navigation | Navigation 3 |
| Network | Retrofit, OkHttp, kotlinx.serialization |
| Images | Coil |
| Video | Media3 ExoPlayer, own controls on its Compose modules |
| ASS subtitles | `io.github.peerless2012:ass-media` (libass for Media3, MIT) |
| Local data | Room |
| Formatting | Spotless with ktlint |

Objects are passed by hand through `AppServices`, without a dependency injection library.

### Appearance

The phone app uses the stock dark Material 3 theme, with all colours in `Theme.kt`. The final style will be decided later.

Kotlin, the Compose compiler plugin and KSP are updated together when these libraries are added. The Media3 version follows the one `ass-media` is built against: its 0.6.0-rc01 release uses Media3 1.11.1.

## API

Base URL: `https://smotret-anime.com/api/`. Specification: [openapi.yaml](https://smotret-anime.com/api/openapi.yaml).

Rules:

- Successful responses are wrapped in `data`, failures in `error` with `code` and `message`.
- The token is sent as the `access_token` query parameter.
- `User-Agent` contains the app name, as the API asks.
- List requests use `fields` to keep responses small.

| Feature | Request |
|---|---|
| Login | `GET /login?app=&email=&password=` |
| Account and subscription | `GET /me` |
| "Серии к просмотру" | `GET /me/watch-next` |
| New ongoing translations | `GET /translations/?feed=recent` |
| Top ongoing anime | `GET /series?isAiring=1` |
| Search | `GET /series?query=` |
| Genre filter | `GET /series?chips=genre@=8,35;genre_op=and` |
| Series with episodes | `GET /series/{id}` |
| Episode with translations | `GET /episodes/{id}` |
| Video and subtitles | `GET /translations/embed/{id}` |
| Mark watched | `POST /translations/{id}/watched` |
| My list | `GET`, `POST /me/anime-list` and `GET`, `PATCH`, `DELETE /me/anime-list/{seriesId}` |

### Undocumented behaviour the app relies on

Confirmed with live requests on 2026-12-23:

- `/series` returns results in descending rating order in the responses checked.
- Series include `genres`, `descriptions`, `allTitles` and `titleLines`.
- `/translations/embed/{id}` returns `stream` (a `height` and a list of `urls` per quality), `download` (a `height` and `url` per quality), `subtitlesUrl` (ASS) and `subtitlesVttUrl`.
- `subtitlesUrl` can be a relative path and must be resolved against the site's domain. Voiced translations have no subtitle links.
- Login and catalog errors arrive as HTTP 200 with an `error` body.
- `/series` ignores `query` when `chips` is present, so title search and the genre filter are separate requests.

These fields are optional in the data models, so a missing one hides its UI element and the screen still opens.

The API has no genre list. The app ships with the genre IDs and names taken from the site's navigation.

## Screens

| Screen | Contents |
|---|---|
| Вход | Email and password |
| Главная | Rows: "Серии к просмотру", new ongoing translations, top ongoing anime |
| Поиск | Title search and genre filters |
| Аниме | Poster, titles, rating, genres, description, episodes, list status, score, progress and note |
| Серия | Translations grouped by type, then by author |
| Плеер | See below |
| Мой список | Entries by status, with editing and removal |

## Player

- Plays the `stream` URL for the selected quality and tries the next URL in the list if one fails.
- Downloads the ASS file to local storage before playback and gives the player the local copy. The site does not send the file's size, which makes Media3 stall on large files.
- Renders ASS through libass with the `EFFECTS_ATLAS` method and falls back to VTT if the ASS file fails to load or render.
- Remembers the last quality, translation type and author, and preselects them for the next episode.
- Offers previous and next episode, and picture-in-picture on phones.
- Requests fresh video links each time playback starts, because the links are signed and may expire.

## Progress

- The playback position is saved in Room every 10 seconds, on pause and on exit.
- An episode is marked watched once, when playback reaches 90%.
- If marking fails, it is queued in Room and retried at the next app start or successful request.
- HTTP 422 means the episode cannot advance progress (a trailer or a fractional number), so it is dropped from the queue.
- Positions stay on each device because the API does not store them.

## Security

- The token is encrypted with a key held in Android Keystore and excluded from backups.
- The password is sent only to the login endpoint and is never stored.
- Tokens, passwords and signed video links are removed from logs. This matters because the API carries the password and token in the URL.
- The development token lives in `local.properties` under `anime365.token`. Git ignores that file, and no build reads it.

## Errors

| Situation | Behaviour |
|---|---|
| No network, timeout or 5xx | Message with "Повторить" |
| 403 on an account request | Return to login |
| 403 on a video request | Check `/me`: return to login if signed out, otherwise explain that a subscription is needed |
| 404 | "Не найдено" |

A brief 502 was seen while testing the API, so `GET` requests are retried once automatically after a 5xx response.

## Tests

- **Unit:** API parsing from saved responses with tokens and signed links removed, error handling, genre filter strings, the 90% rule, and the watched queue
- **UI:** login and home on the phone
- **Manual:** playback, ASS rendering, quality switching and resume on the phone, then on the Homatics box

## Build order

**Stage 0: player test.** Done on 2026-12-24 with translation 6146474: an 8.9 MB ASS file with embedded fonts and up to 351 subtitle lines at once, played at 1080p with `ass-media` 0.6.0-rc01 and Media3 1.11.1.

| Device | Dropped frames | App memory | Subtitle download |
|---|---|---|---|
| Homatics Box R 4K Plus (Android 14, 32-bit apps) | 0 | 158 MB | 1.2 s |
| Galaxy A25 (Android 17) | 0 | 318 MB | 0.6 s |

- `EFFECTS_ATLAS` keeps subtitles in sync with each video frame. `OVERLAY_OPEN_GL` was also smooth, but its masks were visibly out of step with fading video.
- On the Homatics box, video started 6 to 7 seconds after the subtitles were downloaded. This is investigated together with the player.

**Stage 1: API layer (`core`).** Done on 2026-12-24, see [stage-1-plan.md](stage-1-plan.md). No screens.

1. HTTP client, response wrapper, errors and retry
2. Login, token storage and account
3. Catalog: series, search, genre filter, episodes
4. Translations, ongoing feed, video and subtitle links
5. "Серии к просмотру", my list and watched marking
6. Saved positions and the watched queue

Stage 1 is finished when every request in the API table works, its unit tests pass against saved responses, and the read requests have been checked against the live site. Requests that change the list are checked live only on an anime chosen for testing.

**Stage 2: phone UI (`shared` and `mobile`).** In progress, see [stage-2-plan.md](stage-2-plan.md).

1. Login
2. Home
3. Series and episode pages
4. Player and progress
5. Search and genre filters
6. My list

**Stage 3: TV UI (`tv`).** The same screens adapted to the remote.

## Done when

- A user can log in, find an anime, choose a translation and watch it with correctly styled ASS subtitles.
- Finishing an episode updates the list on the site.
- Reopening an unfinished episode continues from the saved position.

## Later: features outside the API

These come from the site's HTML, so a site redesign can break them. Each one is isolated from the API client, and its section hides itself when parsing fails.

### Comments

Checked on 2026-12-23. Reading works without login.

- **Request:** the translation's `url` with `?ajaxPage=yw0&ajaxPageMode=more&comments-page=N`
- **Response:** HTML with only the comments, 30 per page, newest first
- **Page count:** the `data-total` attribute on the first element. Requests past the last page return the last page again, so loading stops at `data-total`.
- **Each `.m-comment` block:** ID, author, avatar, date, episode and text
- **Open question:** posting needs a website login, and it is unknown whether the API token is accepted

### "Моменты"

- An episode's moments are in the HTML of its translation page (`url` with `?dynpage=1`).
- The site links to a full list at `/moments/listByEpisode/{episodeId}`, which has not been tested.

### "Активные обсуждения" and studio

Shown on the site, but their source in the HTML has not been located yet.
