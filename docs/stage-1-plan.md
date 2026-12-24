# Stage 1: API layer

Implements stage 1 of [v1-design.md](v1-design.md): the `core` module, without screens.

**Status:** done on 2026-12-24. 46 unit tests and 6 live tests pass, and 2 storage tests pass on both the phone and the Homatics box.

The live tests run only when the `ANIME365_TOKEN` environment variable is set; otherwise they are skipped.

## Constraints

- Minimum SDK 26, compile SDK 37, package `io.github.m201200.anime365.core`
- No comments in code, named declarations only where they are used, no speculative abstractions
- Tokens, passwords and signed links never appear in logs, test files or error messages
- Test responses contain no personal data
- Commits are made only when the owner asks

## Findings that shape the client

Checked on 2026-12-24:

- Login and catalog errors arrive as **HTTP 200** with an `error` body. "My list" errors use the matching HTTP status. The client therefore checks the body first, then the status.
- `/me` answers a guest with `isLogined: false` and HTTP 200, so an invalid token is detected from that field.
- Unknown ratings are `-1`.
- `series` and `episode` are nested inside translations in the ongoing feed.

## Files

| File in `core` | Responsibility |
|---|---|
| `api/ApiModels.kt` | Response and request models |
| `api/AnimeApi.kt` | Retrofit interface, one function per request |
| `api/AnimeApiFactory.kt` | HTTP client: `User-Agent`, timeouts, one retry for `GET` after 5xx |
| `api/ApiException.kt` | Error types and `apiCall`, which unwraps `data` and maps failures |
| `api/Genres.kt` | Genre IDs and names |
| `auth/TokenStore.kt` | Token encrypted with Android Keystore, stored outside backups |
| `auth/Account.kt` | Login, pasted token, logout, current user |
| `AnimeCore.kt` | Creates the parts above and below, and logs out |
| `Catalog.kt` | Search, genre filter, ongoing anime, ongoing feed, series, episode, video links |
| `UserList.kt` | "Серии к просмотру", list entries and their changes |
| `progress/ProgressDatabase.kt` | Room tables: saved positions and the watched queue |
| `progress/Progress.kt` | Resume rule, 90% rule, sending and retrying watched marks |

## Tasks

Each task starts with failing tests and ends with the module's tests passing.

### 1. Modules and versions

- [x] Rename `app` to `mobile`, create `core`, make `mobile` depend on it
- [x] Align Kotlin, the Compose plugin, KSP and the serialization plugin
- [x] The template app still builds

### 2. HTTP client and errors

- [x] `data` is unwrapped
- [x] An `error` body with HTTP 200 and one with HTTP 403 both become the same error type
- [x] A 502 on `GET` is retried once, and a second 502 becomes a server error
- [x] `POST` is never retried
- [x] A lost connection becomes a network error
- [x] Error messages never contain the token

### 3. Account

- [x] Login sends `app`, `email` and `password` and stores the token
- [x] Failed login stores nothing
- [x] A pasted token is kept only if `/me` reports a signed-in user
- [x] The stored token survives a restart and is unreadable in the file (device test)
- [x] Logout removes the token

### 4. Catalog

- [x] Search encodes Cyrillic text correctly
- [x] Several genres produce `genre@=8,35;genre_op=and`
- [x] Series and episodes parse from saved responses, including unknown and missing fields
- [x] A relative subtitle link is resolved against the site
- [x] Video qualities are ordered from highest to lowest

### 5. User list

- [x] "Серии к просмотру" and list entries parse
- [x] Adding, editing and removing send the documented bodies
- [x] Editing sends only the changed fields
- [x] A missing entry is reported as "not in the list"

### 6. Progress

- [x] A position is saved and restored, and an episode past 90% restarts from the beginning
- [x] Reaching 90% marks the episode watched once
- [x] A failed mark is queued and sent later
- [x] HTTP 422 and 404 remove the mark from the queue
- [x] A network or server error keeps it in the queue

### 7. Live check

- [x] Every read request against the site
- [x] On anime 43686 only: add, edit, mark episode 1 watched, remove, then confirm the entry is gone
