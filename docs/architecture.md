# Architecture

## Modules

| Module | Contents | Depends on |
|---|---|---|
| `core` | API client, login, list, watching progress. No UI. | |
| `shared` | View models, Russian texts and everything else both apps need | `core` |
| `mobile` | Phone screens, navigation and theme | `shared` |
| `tv` | TV screens (planned) | `shared` |

## How data reaches the screen

```
site API -> core (Catalog, UserList, Account) -> view model in shared -> screen in mobile
```

- `MobileApp` creates one `AppServices`, which holds `AnimeCore` and `Session`. Screens receive it as a parameter. There is no dependency injection library.
- `Session.isSignedIn` decides whether the login screen or the main screen is shown. "Войти без авторизации" opens the main screen without an account: `MainActivity` keeps that choice, and screens hide or replace what needs an account.
- `core` reports every failure as `ApiException` with an `ApiErrorKind`. `errorText` turns it into a Russian message.

## Loading

| Class | Use |
|---|---|
| `Loader` | One value, such as a series page. Its `state` is `Loading`, `Failed` or `Ready`. |
| `Pager` | A long list loaded in pages of 50. |

The home sections are loaded whole with `Loader`, because the API does not report how many items there are. `mobile/home/PagedSection.kt` splits them into numbered pages. `Settings` remembers which sections are collapsed, and the view (list or cards) of each section and of the catalog.

`Catalog.newOngoing` fills "Новые онгоинги" with the same list as "Рейтинг новых аниме" on the site: airing TV and ONA series of this and last year that have episodes, without the kids genre. The API has no such list, so the filters were worked out by comparing results on 2026-12-24.

"Мой список" is also loaded whole, because the API sorts it only by last update and the app sorts it by title. `UserList.entries` keeps the last result: a refresh stops at the first page that ends with an unchanged entry, so it usually takes one request. An anime removed on the site may stay visible until the app restarts if it is not among the 100 entries updated last. The list has no episode totals, so `Catalog.episodeTotals` asks for them by ID, up to 400 anime per request, once per app start. The `id[]` parameter it uses is not in the API documentation.

`CatalogFilters` in `core` holds the catalog filters. `chips` turns them into the filter text the API understands. The API ignores that text in a title search, so then `matches` filters the results in the app; for "В моём списке" it also loads the user's list. The API accepts a season only together with a year, so a season alone is sent as that season of every year. In a rating range the API reads a whole maximum as the whole point (`8` lets 8.99 through), so the maximum is sent with hundredths (`8.04`), which covers everything shown as 8.0. The studio filter of the site is left out: the API returns neither the list of studios nor the studio of an anime.

While anime cards load, the home sections, the catalog and the list show the skeletons from `components/Skeletons.kt`, sized like the real cards. The anime page (`series/SeriesSkeleton.kt`) and the account part of Профиль have skeletons of their own. The episode page shows a spinner.

The phone app shows them with `Loaded` and `PagerStatus` from `components/Loading.kt`, including the "Повторить" button.

## Where to find a feature

Each feature has a folder with the same name in `shared` and `mobile`:

| Feature | View model | Screen |
|---|---|---|
| Login | `shared/login/LoginViewModel.kt` | `mobile/login/LoginScreen.kt` |
| Home | `shared/home/HomeViewModel.kt` | `mobile/home/HomeScreen.kt` |
| Profile | `shared/profile/ProfileViewModel.kt` | `mobile/profile/ProfileScreen.kt` |
| Catalog and search | `shared/catalog/CatalogViewModel.kt` | `mobile/catalog/CatalogScreen.kt` |
| Anime page | `shared/series/SeriesViewModel.kt` | `mobile/series/SeriesScreen.kt` |
| Episode page | `shared/episode/EpisodeViewModel.kt` | `mobile/episode/EpisodeScreen.kt` |
| My list | `shared/list/ListViewModel.kt` | `mobile/list/ListScreen.kt` |

A screen file has two parts: `HomeScreen` connects the view model, and `HomeContent` draws the values it is given. Previews use the second part with the sample data in `mobile/src/debug`, so they work without the network.

## Common changes

- **Change a colour or the theme:** `mobile/Theme.kt`
- **Change a text:** `shared/src/main/res/values/strings.xml`
- **Change or add a genre icon:** `shared/GenreIcons.kt` and the `genre_*.xml` files in `shared/src/main/res/drawable`
- **Add an API request:** `core/api/AnimeApi.kt`, then a function in `Catalog` or `UserList`, then a test with a saved response
- **Add a screen:** a route in `navigation/Navigator.kt`, a branch in `RouteScreen` (or `TabScreen` for a tab) in `navigation/MainScreen.kt`, a view model in `shared` and a screen in `mobile`

## Navigation

`Navigator` holds the selected bottom tab and one stack of screens over `TabsRoute`. Everything opened from a tab (an anime, an episode, a genre, a season, Профиль) covers the bottom bar, so the only way out is Back, which returns to the same tab. Back on a tab returns to Главная. Opening a screen that is already in the stack goes back to it.

A genre or season tapped on an anime page opens a separate catalog screen (`GenreRoute`, `SeasonRoute`), so Back returns to the anime and the filters in the Каталог tab stay as they were.

Screens above the tabs leave room for the system navigation bar themselves.

## Conventions

- No comments in code: names and structure explain it
- `spotlessApply` formats the code with ktlint
- Tokens, passwords and video links never appear in logs, tests or saved responses
