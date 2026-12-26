# Stage 5: episodes on the TV home screen

A row "Серии к просмотру" on the Android TV home screen and the last watched episode in the shared "Продолжить просмотр" row.

## Constraints

- The app has no setting for the rows: they are switched on and off in the home screen's own menu, "Customize your Home screen"
- No extra requests while the app is used: the row shows what the app has loaded anyway
- In the background the list is loaded at most every 6 hours, and only while the row is switched on
- A failed background request is not repeated until the next turn
- Signing out empties both rows
- An anime removed from "Продолжить просмотр" returns only after it is watched again

## Steps

- [x] `WatchNext` in `core` reports each loaded list and signing out
- [x] Row "Серии к просмотру": posters, up to 20 episodes, in the order of the app
- [x] "Продолжить просмотр": an episode stopped after 2 minutes, or the next one after a finished episode; one entry for each anime
- [x] An episode chosen on the home screen opens in the player and goes on from the saved position
- [x] A periodic job loads the list for the row

The row exists on the classic Android TV home screen. Google TV shows only "Продолжить просмотр" from other apps.

## Known limits

- "Продолжить просмотр" knows only what was watched on this TV, because the site does not store positions
- New episodes can appear up to 6 hours late when the app is not opened
- A row switched on again is filled the next time the app is opened

## Checks

- [x] Opening an episode from outside: cold start, return to the open player, another episode
- [x] A device without the TV home screen database: the app works as before
- [x] TV: row, "Customize your Home screen", removing by the user, "Продолжить просмотр", signing out
- [x] The background job is scheduled once and cancelled on signing out
- [ ] The background job loads new episodes after 6 hours
- [ ] The next episode in "Продолжить просмотр" after a finished one
