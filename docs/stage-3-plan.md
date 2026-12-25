# Stage 3: TV UI

Implements stage 3 of [v1-design.md](v1-design.md): the `tv` module. Main device: Homatics Box R 4K Plus (Android 14, 32-bit, 1920×1080 at 320 dpi, so 960×540 dp).

## Constraints

- Screens in `tv`, one folder per feature, built with `androidx.tv:tv-material`; view models, player and texts come from `shared`
- `tv` never depends on `mobile`. Code moves to `shared` only when both apps use it unchanged
- Same colours and small corners as the phone app
- Something is always focused, and the focused item is obvious
- Content keeps 48 dp from the sides and 24 dp from the top and bottom
- No requests for screens the user only passes over in the menu
- No back button on the screen
- No comments in code, no speculative abstractions
- Tokens and signed links never appear in logs

## Remote

| Where | Button | Action |
|---|---|---|
| Menu | ↑ ↓ | Move between items; nested items unfold under the focused one |
| Menu | OK or → | Open the chosen page |
| Menu | ← | Close the menu and stay on the same page |
| Menu | Back | Ask before leaving the app; Back again cancels |
| Main screen | ← on the leftmost item | Menu |
| Section opened with "Перейти к списку" | Back | Главная |
| Any other page | Back | Menu |
| Anime page | Back | Previous screen, on the same card |
| Catalog opened from a genre or season | Back | The anime page, on the same genre or season |
| Text field | OK | Open the keyboard; the arrows move the focus |
| Filter panel | Back | Apply the filters and close; inside a filter, return to the list of filters |
| List editor | ← → | Change the number of episodes or the score |
| List editor | Back | Close without saving; inside the statuses, return to the editor |
| Player, controls hidden | OK | Pause or play, and show the controls with the focus on the time bar |
| Player, controls hidden | ↑ ↓ | Show the controls without pausing, with the focus where it was; the time bar instead of the episode buttons |
| Player, controls hidden | ← → | Seek |
| Player, controls shown | ← → | Move between buttons; seek when the time bar is focused |
| Player, time bar focused | OK | Pause or play |
| Player, seeking | Back | Return to the position before seeking |
| Player, panel or controls open | Back | Close them |
| Player | Back | Leave the player |

Media buttons of the remote (play, pause, rewind, fast forward, next, previous) work everywhere in the player.

### Seeking

- A quick press jumps 15 seconds. It counts on release, which tells it apart from a hold
- A hold moves about 4 steps a second: 2 seconds each at first, then 5, 10 and 30, growing every 1.5 seconds
- 60-second steps only in videos longer than an hour
- Releasing or changing direction starts the next hold from 2 seconds
- The time bar shows the target time; the video jumps once, about half a second after the last press
- Playing or paused stays as it was

The timings are tuned on the box.

## Part A: foundation and Главная

- [x] `tv` module: manifest for TV launchers without a touchscreen requirement, banner, icon, theme
- [x] Вход: email and password with the on-screen keyboard, guest mode
- [x] Menu: Главная, Каталог, Мой список, and Профиль or Вход at the bottom; icons only until focused
- [x] Главная: "Серии к просмотру", "Новые онгоинги" and "Новые серии" as rows that scroll sideways, each with a "Перейти к списку" button that opens it as a grid
- [x] Nested menu items: the three sections under Главная, the statuses under Мой список
- [ ] Skeletons, errors with "Повторить", empty states
- [x] Previews of the screens

## Part B: anime page and player

- [x] Аниме: poster, details, description, watch button, list entry, other titles and links, grid of episodes with watched marks
- [x] An episode opens the player at once with the preferred translation; guests see why it cannot play
- [x] Controls: time bar, play, previous and next episode, and buttons for translations, subtitles and quality; shown when an episode opens and hidden after 5 seconds of playing; the focus starts on "Продолжить с ..." or, without it, on the time bar
- [x] Panel on the right: translations by type, subtitle switch, offset and size, quality
- [x] Seeking as described above, with unit tests for the steps
- [x] "Продолжить с ..." offer that dismisses itself
- [x] Media buttons of the remote
- [x] Find out why video starts slowly on the box: the release build starts an episode in about 2 seconds

`EpisodeViewModel` in `shared` gets a way to start playing as soon as the episode has loaded.

## Part C: the rest

Everything here is built and checked on the TV, including the connection errors. Losing the connection in the middle of a video has not been checked there.

- [x] Каталог: grid of posters, title search, loading further pages
- [x] Filters in a panel on the right: genres and types with include and exclude, seasons, years, rating, list status, airing, available
- [x] Genre and season from the anime page open the catalog with that filter
- [x] Мой список: statuses in the menu, grid of posters without an edit button
- [x] List editor in a panel on the right of the anime page: status, episodes, score, comment, removal
- [x] Профиль: name, ID, subscription, app version, logout, links to the subscription, the site settings and the source code

## Later

- [x] Better-looking skeletons for title cards

## Checks

A box above is ticked once the item has been checked on the TV.

- [x] Every control can be reached with the arrows alone
- [x] Focus returns to the same item after Back
- [x] Scrolling is smooth on the box once Android has compiled the app: 3% of the frames in Каталог are late, against 13% right after installing. A baseline profile would not help the first session: an app installed from an APK file is compiled only by the nightly job, and the profiles of Compose and tv-material are already in the APK
- [x] Release build starts and works on the box
