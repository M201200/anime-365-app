# Architecture

## Modules

| Module | Contents | Depends on |
|---|---|---|
| `core` | API client, login, list, watching progress, downloads, releases on GitHub. No UI. | |
| `shared` | View models, Russian texts and everything else both apps need | `core` |
| `mobile` | Phone screens, navigation and theme | `shared` |
| `tv` | TV screens, navigation and theme | `shared` |

## How data reaches the screen

```
site API -> core (Catalog, UserList, Account) -> view model in shared -> screen in mobile
```

- `MobileApp` creates one `AppServices`, which holds `AnimeCore` and `Session`. Screens receive it as a parameter. There is no dependency injection library.
- `Session.isSignedIn` decides whether the login screen or the main screen is shown. "Войти без авторизации" opens the main screen without an account: `MainActivity` keeps that choice, and screens hide or replace what needs an account.
- "Войти через браузер" on the phone and "Войти по QR-коду" on the TV sign in without a password. `BrowserLogin` in `core` uses the QR login of the site, which is not in the API docs: it opens a guest session with its own cookies, asks for a confirmation link and a code, and once the user confirms them in a browser, exchanges the session for a token at `/api/accessToken`. The cookies live only in memory. `BrowserLoginViewModel` checks for the confirmation every 3 seconds while the app is on screen and at once when the user returns to it, and stops when the code expires. The email and password form is hidden behind "Войти по паролю".
- `core` reports every failure as `ApiException` with an `ApiErrorKind`. `errorText` turns it into a Russian message.

## Loading

| Class | Use |
|---|---|
| `Loader` | One value, such as a series page. Its `state` is `Loading`, `Failed` or `Ready`. |
| `Pager` | A long list loaded in pages of 50. |

The home sections are loaded whole with `Loader`, because the API does not report how many items there are. `mobile/home/CardShelf.kt` shows the first 24 titles of a section as a shelf that scrolls sideways: two rows of cards or three rows of the list view, which stops at each column. A longer section ends with the card «Все». `ShelfPull.kt` stretches that card while the finger pulls the row past its end and opens the full list when the finger lets go; a fast flick only stops at the end. The full lists are the pages in `SectionScreens.kt`, which use the `HomeViewModel` of the home screen, so opening one sends no request. Only «Серии к просмотру» loads again when you return to its page from an episode. The home page also loads failed sections again when you return to it. `Settings` remembers which sections are collapsed, and the view (list or cards) of each section and of the catalog. A card shows only the title over the poster and the facts below it.

`Catalog.newOngoing` fills "Новые онгоинги" with the same list as "Рейтинг новых аниме" on the site: airing TV and ONA series of this and last year that have episodes, without the kids genre. The API has no such list, so the filters were worked out by comparing results on 2026-12-24.

"Мой список" is also loaded whole, because the API sorts it only by last update and the app sorts it by title. `UserList.entries` keeps the last result: a refresh stops at the first page that ends with an unchanged entry, so it usually takes one request. An anime removed on the site may stay visible until the app restarts if it is not among the 100 entries updated last. The list has no episode totals, so `Catalog.episodeTotals` asks for them by ID, up to 400 anime per request, once per app start. The `id[]` parameter it uses is not in the API documentation.

`CatalogFilters` in `core` holds the catalog filters. `chips` turns them into the filter text the API understands. The API ignores that text in a title search, so then `matches` filters the results in the app; for "В моём списке" it also loads the user's list. The API accepts a season only together with a year, so a season alone is sent as that season of every year. In a rating range the API reads a whole maximum as the whole point (`8` lets 8.99 through), so the maximum is sent with hundredths (`8.04`), which covers everything shown as 8.0. The studio filter of the site is left out: the API returns neither the list of studios nor the studio of an anime.

The episode page opens with a translation already selected. `preferredType` takes the type chosen for this anime, then the type chosen last in any anime, then the first available in the default order (`typeOrder`). `preferredTranslation` takes the team chosen for this anime in that type, then the first one. Teams are compared by name without the cast in brackets, because the cast changes between episodes. `Settings` keeps these choices on the device for each account. The types are shown as menus with one open at a time; opening a menu changes nothing until a translation is tapped.

`EpisodePlayer` in `shared` plays the selected translation; `mobile/episode/PlayerArea.kt` and `PlayerControls.kt` draw it on the phone, `tv/episode` on the TV. `shared/episode/VideoWithSubtitles.kt` puts the picture and VTT subtitles on the screen in both.

- Video links are signed, so they are requested only for the chosen translation. A signed-in user's phone asks once when the episode page opens or the translation changes, to show the real quality before the start, and play reuses that answer for ten minutes. Nothing is asked for a downloaded translation. The TV starts playing at once, so it asks only then. Changing the quality reuses them.
- The player has no subtitle delay, so the offset is applied by writing a copy of the cached subtitle file with changed times and starting the player again at the same position. The size of ASS subtitles is changed the same way, only in styles whose lines are mostly not positioned, so signs stay in place; VTT is resized by `SubtitleView`. The offset is kept per translation; size and hiding are settings for all videos.
- In fullscreen the player fills the first screen of a scrolling page, with the episode buttons and tracks below it. Choosing either scrolls back to the video.
- On a phone, landscape always means fullscreen for signed-in users. The fullscreen button locks the orientation, and the lock is released once the phone is held that way for a second with auto-rotate on, so turning it back works.
- The phone's fullscreen player has two more buttons. The lock keeps only "Разблокировать" on the screen: taps, seeking, scrolling, sliding down and Back do nothing else. `EpisodeScreen` drops it when fullscreen ends or the video is not ready, so an error can always be left. Filling the screen crops the video, and with it the ASS subtitles drawn into it; the choice is kept in `Settings`.
- "+85" skips an opening. Openings last 90 seconds; the five seconds left out are the time a user needs to press the button. The API does not tell where an opening is, so the button is shown until 85 seconds remain.
- The speed belongs to `EpisodePlayer`, so it stays for the next episode and returns to normal when the player is opened again.
- If an address of the chosen quality fails, the next one is tried. After the last one the player stops and shows an error, so it never retries in a loop.
- ASS subtitles are downloaded to the cache first and kept there for a day, because the player stalls on large files read from the network. `ass-media` draws them with `EFFECTS_ATLAS`. It finds the track by its ID, so the subtitle file must have one: without it playback goes on with no subtitles and no error. If they cannot be loaded or drawn, the player switches to VTT once. If that cannot be loaded either, the video plays without subtitles and "Повторить" over the player loads them again.
- `Progress` in `core` keeps positions in a Room database: every 10 seconds, on pause and on exit. An episode is marked watched on the site at 90%. An unfinished episode starts from the beginning and offers "Продолжить с ..." for 10 seconds of playback. Until the offer is used or gone, the old position is not overwritten. Marks that could not be sent wait in the database until the next app start, sign-in or mark.
- Positions, waiting marks and translation choices are stored with the ID of the account and survive logout, so each account on a shared device sees only its own. The ID is kept in the token file. Data saved by versions without the ID belongs to user 0 until `Session` learns who is signed in and gives it to that account. All other settings are shared by everyone on the device.

`Downloads` in `shared` runs the download queue of the phone app. The queue is a Room table (`core/downloads`) with a row for each quality of a translation, and one file is downloaded at a time to spare the site.

- `DownloadJobService` (a user-initiated job) runs the queue on Android 14 and newer, `DownloadService` (a foreground service) on older versions. The system does not keep these jobs, so the queue also continues whenever the app is opened.
- `EpisodeDownloader` asks for the signed links just before the transfer, saves the subtitles, then the video as `.mp4.part`, which gets its final name when complete. An interrupted transfer continues from the last saved byte. After a failure it is retried up to three times, and the count starts again only after another megabyte has arrived.
- Files go to the app's own storage or to the folder chosen in the profile, and each download remembers its folder. A finished episode whose file is gone disappears from «Загрузки».
- The episode page and the player use a finished download before asking for links. Without internet `Downloads.page` builds the episode page from the downloaded episodes of the anime (`EpisodePage.isOffline`).
- The download icon of a translation opens a panel with its real qualities (`EpisodeViewModel.openDownloadPanel`). Opening it asks the site for the links and for one byte of each file, because that answer contains the file size. Each quality is downloaded, paused and deleted on its own. The `height` that the site gives in its lists of translations is often higher than the real video, so the app does not ask for it. The player starts with the best saved file, and its quality menu marks the saved heights and still offers the others, which are played from the site. Choosing a file does not change the preferred height in the settings.
- «Скачать все» gets the translations of a whole anime from `/api/translations` in pages of 1000. `SeasonPage` picks one for each episode: the chosen author first, then the author with the most episodes. The height chosen there is an upper limit: each episode is downloaded in the best quality not above it. `Download.isHeightExact` is false until the site has named the real quality, and «Загрузки» shows «до 1080p» until then.

While anime cards load, the home sections, the catalog and the list show the skeletons from `components/Skeletons.kt`: a poster block and a bar for each line of text. The anime page (`series/SeriesSkeleton.kt`), the side of the episode page and the account part of Профиль have skeletons of their own. The episode page shows a spinner. `TextSkeleton` in `shared/Skeletons.kt` takes the line height of a text style, so the bars stay in place when the text sizes change. When you change the layout of a card or page, change its skeleton too.

`ListEntryViewModel` holds the list entry of one anime for the anime page and for the side of the episode page. The side is only built in wide windows, so other windows never send its request. Marking an episode watched returns the changed entry, and `Progress.listUpdates` passes it on without another request.

The phone app shows them with `Loaded` and `PagerStatus` from `components/Loading.kt`, including the "Повторить" button.

## Where to find a feature

Each feature has a folder with the same name in `shared` and `mobile`. Screens of the TV app are in the same folders of `tv`.

| Feature | View model | Screen |
|---|---|---|
| Login | `shared/login/LoginViewModel.kt` | `mobile/login/LoginScreen.kt` |
| Home | `shared/home/HomeViewModel.kt` | `mobile/home/HomeScreen.kt` |
| Profile | `shared/profile/ProfileViewModel.kt` | `mobile/profile/ProfileScreen.kt` |
| Catalog and search | `shared/catalog/CatalogViewModel.kt` | `mobile/catalog/CatalogScreen.kt` |
| Anime page | `shared/series/SeriesViewModel.kt` | `mobile/series/SeriesScreen.kt` |
| Episode page | `shared/episode/EpisodeViewModel.kt` | `mobile/episode/EpisodeScreen.kt` |
| My list | `shared/list/ListViewModel.kt` | `mobile/list/ListScreen.kt` |
| Downloads (phone only) | `shared/downloads/Downloads.kt`, `DownloadAllViewModel.kt` | `mobile/downloads/DownloadsScreen.kt`, `DownloadAllScreen.kt` |
| Updates | `shared/updates/Updates.kt` | `mobile/updates/UpdateDialog.kt` |
| TV home screen rows | `core/WatchNext.kt` | `tv/launcher/LauncherRows.kt` |

A screen file has two parts: `HomeScreen` connects the view model, and `HomeContent` draws the values it is given. Previews use the second part with the sample data in `mobile/src/debug`, so they work without the network.

## Updates

Both apps update themselves from GitHub Releases; [releasing.md](releasing.md) tells how to publish a version.

- `Releases` in `core` asks GitHub for the latest release and takes the APK of this app from it. The APK is downloaded with the same `FileTransfer` as episodes, so an interrupted download continues.
- `Updates` belongs to `AppServices` and holds the found version and the stage of the dialog, so both survive a rotation. `checkDaily` runs when the app opens and asks at most once a day; without internet it tries again at the next start. The found version is stored in `Settings`.
- `UpdateInstaller` hands the APK to `PackageInstaller`. Android 12 and newer usually ask only the first time, when the user has to allow installs from this app; older versions ask every time. Play Protect may ask on its own about a build it has not seen. `UpdateDialog` opens the question of Android, so it appears only while the app is on screen. A successful install closes the app.
- An APK that Android refuses is deleted, so "Повторить" downloads it again.

## TV home screen

`tv/launcher` puts episodes on the home screen of Android TV. The user switches the rows on and off in the home screen's own menu, so the app has no setting for them.

- `WatchNext` in `core` reports every loaded "Серии к просмотру" list and signing out. `LauncherRows` copies the list to the row of the app without a request of its own, and empties both rows on signing out.
- The cards of the app's row are published as clips with the second name as the author. The launcher shows the author of a clip between the title and the episode; for the episode type that place only takes numbers, in the language of the TV.
- `WatchNextWorker` loads the list every 6 hours while the app is closed. It is cancelled when the user signs out, or when the app finds the row switched off. A failed request waits for the next turn.
- `EpisodeScreen` reports the position when it is left or changes the episode. `LauncherRows.saveWatched` keeps one entry for each anime in the shared "Продолжить просмотр" row: the same episode after 2 minutes, or the next one after a finished episode.
- A card starts `MainActivity` with the episode ID, and `EpisodeRoute` carries the time of that press, so choosing the episode that is already open resumes it.

## Common changes

- **Change a colour or the corners:** colours for both apps are in `shared/Palette.kt`, corners in `mobile/Theme.kt` and `tv/Theme.kt`. Buttons are in `components/Buttons.kt` of each app, because Material does not take their corners from the theme. The launch screen background is in `shared/src/main/res/values/colors.xml`
- **Change a text:** `shared/src/main/res/values/strings.xml`
- **Change the icon of a TV section or list status:** `tv/components/SectionTitle.kt`; the menu and the headings both use it
- **Change or add a genre icon:** `shared/GenreIcons.kt` and the `genre_*.xml` files in `shared/src/main/res/drawable`
- **Add an API request:** `core/api/AnimeApi.kt`, then a function in `Catalog` or `UserList`, then a test with a saved response. If the app never reads the response, declare it as `JsonObject`: the release build drops unused classes, and the request then crashes
- **Add a screen:** a route in `navigation/Navigator.kt`, a branch in `RouteScreen` (or `TabScreen` for a tab) in `navigation/MainScreen.kt`, a view model in `shared` and a screen in `mobile`

## Navigation

`Navigator` holds the selected bottom tab and one stack of screens over `TabsRoute`. Everything opened from a tab (an anime, an episode, a genre, a season, a full home section, Профиль) covers the bottom bar, so the only way out is Back, which returns to the same tab. Back on a tab returns to Главная. Opening a screen that is already in the stack goes back to it. Only one episode page can be open: opening another episode moves it to the top and reuses it, so the player and fullscreen survive "Следующая". The arrow on the episode page opens the anime page in place of the episode, while the system Back returns to the previous screen. Without internet the arrow works like Back.

A genre or season tapped on an anime page opens a separate catalog screen (`GenreRoute`, `SeasonRoute`), so Back returns to the anime and the filters in the Каталог tab stay as they were.

Screens above the tabs leave room for the system navigation bar themselves.

## Wide windows

Layouts depend on the window size, never on the device type. The limits are in `mobile/components/WindowSize.kt`:

- `hasSideRail` (600 dp wide, so a sideways phone too): the tabs and Профиль move from the bottom bar and the headers to a rail on the left, and the main screens lose their titles; on the anime page the buttons stand beside the poster and episodes go in columns, and a sideways phone shows the title only in the top bar
- `isTabletSize` (also 480 dp high): larger posters and the logo in the rail
- `hasTwoPanes` (840 dp wide and 480 dp high): other titles and links always open beside the description on the anime page, a narrower player with the translations under it and the anime, its list entry and its episodes beside it (`episode/EpisodeSide.kt`) on the episode page

## TV

The screens in `tv` use the same view models as the phone, drawn with `androidx.tv:tv-material`.

- `navigation/Page.kt` lists the menu items. Nested items (sections of Главная, statuses of Мой список) share the view model of their parent, so switching between them sends no requests.
- `navigation/MainScreen.kt` holds the menu and the selected page. The items above the profile scroll when they do not fit. Up and down only move the focus and unfold nested items; OK or right opens the page, so pages that are only passed over send no requests. Only left on the leftmost item and Back open the menu, so it never takes the focus while content is being replaced; left closes it without changing the page. Back in the open menu asks before leaving the app. A section opened with its button on Главная goes back to Главная.
- `components/PosterGrid.kt` draws every full list of posters. The catalog uses its `CardGrid` directly and asks for the next page when the focused card is among the last 10. `home/HomeRow.kt` draws the sideways rows and sets where ↑ and ↓ go between the cards and the header buttons.
- A card (`components/Poster.kt`) shows the title and its facts over the bottom of the poster; a title that does not fit runs sideways three times while the card is focused. `cardFact` marks the main fact of a card, such as the episode or the rating, and leaves the rest grey.
- `components/Skeletons.kt` holds the loading row and grid, and `series/SeriesSkeleton.kt` the loading anime page. One block in each can be focused.
- Something must always be focused. `Loaded` in `components/Loading.kt` moves the focus to the new content when the focused skeleton, error or button disappears. The home screen remembers the last focused row and the last card of each row, because Compose loses them when another screen is opened from the menu.
- The anime page and the player replace the menu and the page: `MainScreen` shows the last screen of a second stack (`navigation/Routes.kt`) over them. Only one episode is in that stack, and Back returns to the screen it was opened from, with the same card focused.
- An episode opens as a fullscreen player and starts at once (`startsPlaying` of `EpisodeViewModel`). `episode/EpisodeScreen.kt` reads every key before the focused element does and decides what it means from what is on the screen: the bare video, the controls, a panel or an error. Each of the four takes the focus when it appears.
- `episode/Seeking.kt` turns presses and holds of the arrows into one jump. A press counts on release, a hold speeds up, and the video moves once, half a second after the last release.
- Changing the offset or size of subtitles restarts the player, so the panel applies both when it closes.
- `dimming/DimmingOverlay.kt` darkens the screen after the time without presses set in the profile. The darkness is a dialog over everything, which takes the button press that brings the picture back. `IdleWatch` counts the presses: `MainActivity` reports those of its own window, and every new dialog has to report its own with `reportPresses`. `KeepScreenBright` holds the darkness off while a video plays or the on-screen keyboard is open. The login screen is never darkened, because its QR code has to stay readable.
- `components/Panel.kt` holds the panel on the right and its rows, used by the player, the catalog filters, the list editor and the links of an anime. It is a dialog, so the focus cannot leave it. The filter panel applies all changes when it closes, so choosing several filters sends one request. The list editor changes the list only with "Сохранить" and "Удалить из списка".
- `PlainButton` keeps its last focus event (`ReplayedInteractions`), because a button that opens with a new screen can get the focus before it starts listening, and would not look focused.
- A genre or season on the anime page opens a separate catalog over the menu (`GenreRoute`, `SeasonRoute`), as on the phone.
- A text field (`components/InputField.kt`) opens the keyboard only on OK, and the arrows move the focus out of it: it gets `showKeyboardOnFocus` at that moment, since Compose starts no input without it.

## Conventions

- No comments in code: names and structure explain it
- `spotlessApply` formats the code with ktlint
- Tokens, passwords and video links never appear in logs, tests or saved responses
