# Architecture

Where the code is and how the parts work together. What the apps do and why is in [features.md](features.md).

## Modules

| Module | Contents | Depends on |
|---|---|---|
| `core` | API client, sign-in, list, progress, downloads, releases on GitHub. No UI | |
| `shared` | View models, player, Russian texts, colours | `core` |
| `mobile` | Phone and tablet screens, navigation, theme | `shared` |
| `tv` | TV screens, navigation, theme, home screen rows | `shared` |

`tv` and `mobile` never depend on each other. Code moves to `shared` when both apps use it unchanged.

## How data reaches the screen

```
site API -> core (Catalog, UserList, Account) -> view model in shared -> screen in mobile or tv
```

- The application class of each app creates one `AppServices`, which holds `AnimeCore`, `Session`, `Settings`, `Downloads` and `Updates`. Screens receive it as a parameter. There is no dependency injection library.
- `Session.isSignedIn` decides between the login screen and the main screen. A guest passes through «Войти без авторизации», which only `MainActivity` remembers.
- `core` reports failures of the site as `ApiException` with an `ApiErrorKind`. `errorText` turns it into a Russian message.
- `Loader` loads one value; its `state` is `Loading`, `Failed` or `Ready`. `Pager` loads a long list in pages of 50. `Loaded` in `components/Loading.kt` of each app draws the state, with «Повторить» after a failure.
- `Settings` keeps the choices of the user in shared preferences. Positions, unsent watched marks and the download queue are in Room databases in `core`.

A screen file has two parts: `HomeScreen` connects the view model, and `HomeContent` draws the values it is given. Previews in `src/debug` use the second part with sample data, so they work without the network.

## Where to find a feature

A feature has a folder with the same name in `shared`, `mobile` and `tv`.

| Feature | Logic | Phone | TV |
|---|---|---|---|
| Sign-in | `shared/login`, `core/auth` | `login/LoginScreen.kt` | `login/LoginScreen.kt` |
| Home | `shared/home/HomeViewModel.kt` | `home/HomeScreen.kt` | `home/HomeScreen.kt` |
| Catalog and search | `shared/catalog/CatalogViewModel.kt`, `core/CatalogFilters.kt` | `catalog/CatalogScreen.kt` | `catalog/CatalogScreen.kt` |
| Anime page | `shared/series/SeriesViewModel.kt` | `series/SeriesScreen.kt` | `series/SeriesScreen.kt` |
| My list | `shared/list`, `core/UserList.kt` | `list/ListScreen.kt` | `list/ListScreen.kt` |
| Episode page | `shared/episode/EpisodeViewModel.kt` | `episode/EpisodeScreen.kt` | |
| Player | `shared/episode/EpisodePlayer.kt` | `episode/PlayerArea.kt`, `PlayerControls.kt` | `episode/EpisodeScreen.kt`, `PlayerControls.kt` |
| Progress | `core/progress/Progress.kt` | | |
| Downloads | `shared/downloads`, `core/downloads` | `downloads` | |
| Updates | `shared/updates`, `core/updates` | `updates/UpdateDialog.kt` | `updates/UpdateDialog.kt` |
| Profile | `shared/profile/ProfileViewModel.kt` | `profile/ProfileScreen.kt` | `profile/ProfileScreen.kt` |
| Settings | `shared/Settings.kt` | `settings/SettingsScreen.kt` | `settings/SettingsScreen.kt` |
| Home screen rows | `core/WatchNext.kt` | | `launcher/LauncherRows.kt` |
| Screen dimming | | | `dimming/DimmingOverlay.kt` |

## Common changes

- **A text:** `shared/src/main/res/values/strings.xml`
- **A colour:** `shared/Palette.kt` for both apps; the launch screen background is in `shared/src/main/res/values/colors.xml`
- **Corners:** `Theme.kt` of each app, and `components/Buttons.kt` for buttons, because Material does not take their corners from the theme
- **A genre:** the name in `core/api/Genres.kt`, the icon in `shared/GenreIcons.kt` and `genre_*.xml` in `shared/src/main/res/drawable`. The API has no list of genres
- **The icon of a TV section or list status:** `components/SectionTitle.kt` in `tv`
- **An address of the site:** `siteAddresses` in `core/api/SiteAddresses.kt`. The access token is sent to every address there, so it must belong to the site
- **An API request:** `core/api/AnimeApi.kt`, then a function in `Catalog` or `UserList`, then a test with a saved answer. If the app never reads the answer, declare it as `JsonObject`: the release build drops unused classes, and the request would crash
- **A phone screen:** a route in `navigation/Navigator.kt`, a branch in `RouteScreen` (or `TabScreen` for a tab) in `navigation/MainScreen.kt`, a view model in `shared` and a screen in `mobile`
- **A TV screen:** an item in `navigation/Page.kt` for the menu, or a route in `navigation/Routes.kt` for a screen over it, then a branch in `navigation/MainScreen.kt`
- **The layout of a card or page:** change its skeleton too, in `components/Skeletons.kt` or `series/SeriesSkeleton.kt`. `TextSkeleton` takes the line height of a text style, so it follows the text sizes by itself

## Phone and tablet

### Navigation

`Navigator` holds the selected tab and one stack of screens over the tabs.

- A screen opened from a tab covers the bottom bar, and Back returns to that tab. Back on a tab returns to Главная.
- Opening a screen that is already in the stack goes back to it.
- The stack holds one episode page. Another episode reuses it, so the player and fullscreen survive «Следующая».
- The arrow on the episode page opens the anime page in place of the episode. The system Back returns to the previous screen.
- A genre or season tapped on an anime page opens a separate catalog, so the filters of the Каталог tab stay as they were.

### Wide windows

Layouts depend on the window size, never on the device type. The limits are in `components/WindowSize.kt`:

| Function | Window | Changes |
|---|---|---|
| `hasSideRail` | 600 dp wide | Tabs in a rail on the left, episodes in columns |
| `isTabletSize` | also 480 dp high | Larger posters, the logo in the rail |
| `hasTwoPanes` | 840 dp wide and 480 dp high | A side column on the anime and episode pages |

The side of the episode page (`episode/EpisodeSide.kt`) is built only with two panes, so other windows never send its request.

## TV

### Navigation

- `navigation/Page.kt` lists the menu items. Nested items share the view model of their parent, so switching between them sends no requests.
- The anime page, the player and a catalog opened from a genre are a second stack (`navigation/Routes.kt`) that replaces the menu and the page. It holds one episode at most.
- Only ← on the leftmost item and Back open the menu, so it never takes the focus while content is being replaced. When the closed menu is hidden, a focus search does not always find it, so `MainScreen` opens it itself if ← has nowhere to go. `contentStart` is the left margin of every page and depends on whether the closed menu is shown.

### Focus

Something must always be focused, and Compose does not guarantee it.

- `Loaded` moves the focus to the new content when the focused skeleton, error or button disappears.
- The home screen remembers the last row and the last card of each row, because Compose loses them when another screen opens.
- `PlainButton` keeps its last focus event: a button can get the focus before it starts listening, and would not look focused.
- `components/Panel.kt` draws the panel on the right in a dialog, so the focus cannot leave it.
- `InputField` opens the keyboard only on OK, so the arrows can leave the field.

### Player keys

`episode/EpisodeScreen.kt` reads every key before the focused element does. What the key means depends on what is on the screen: the bare video, the controls, a panel or an error. `episode/Seeking.kt` turns presses and holds into one jump.
