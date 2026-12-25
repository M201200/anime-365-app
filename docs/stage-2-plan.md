# Stage 2: phone UI

Implements stage 2 of [v1-design.md](v1-design.md): the `shared` and `mobile` modules.

## Constraints

- All text is Russian and lives in `strings.xml` in `shared`
- Dark Material 3 theme in the greens of the site, with small corners; all colours in one file
- View models in `shared`, screens in `mobile`, one folder per feature
- No comments in code, no speculative abstractions
- Tokens and signed links never appear in logs

## Foundation

- [x] `shared` module with view models, texts and loading logic
- [x] Navigation 3 with a separate stack per tab
- [x] Spotless with ktlint, GitHub Actions
- [x] README and architecture guide
- [x] Previews of the main screens

## Part A: browsing

The code is written and passes the automated checks. A box is ticked once the item has been checked on the phone.

- [ ] Session: login by email and password, logout, return to login when the token is revoked
- [ ] Guest mode: browsing without an account, login offered for the list
- [ ] Профиль: name, ID, subscription, site settings link, app version, logout
- [ ] Bottom navigation: Главная, Каталог, Мой список
- [ ] Главная: "Серии к просмотру", "Новые онгоинги" and "Новые серии" by date, each with numbered pages and a remembered collapsed state; list or card view for each; refresh
- [ ] Каталог: catalog by rating when empty, list or card view, title search, genre filter, loading further pages
- [ ] Аниме: details, list entry, episodes with watched marks
- [ ] Серия: translations by type and author, previous and next episode
- [ ] Мой список: entries by status, editing, removal
- [ ] Loading, error and empty states with "Повторить"

The API ignores the title when a genre filter is present. When both are set, the app searches by title and filters the results by genre itself, pausing after every 200 titles until "Искать дальше" is pressed.

## Part B: player

- [x] Shared playback code in `shared`, reused later by the TV app
- [x] ASS file downloaded first and rendered with `EFFECTS_ATLAS`, VTT as fallback
- [x] Quality selection, next address when a stream fails
- [x] Last quality, translation type and author remembered
- [x] Previous and next episode with the same translation where possible
- [x] Position saved every 10 seconds, on pause and on exit; resume; 90% rule
- [x] Queued watched marks sent at app start
- [x] Picture-in-picture, on leaving the app or sliding the video down
- [x] Screenshot button (Android 10 and newer), folder chosen in the profile
- [ ] Find out why video starts slowly on the Homatics box

## Checks

- [ ] Login screen and home tested on the phone
- [ ] Each screen viewed on the phone
- [ ] Release build starts and works
