# Stage 4: updates from GitHub Releases

Both apps offer new versions themselves. A release is a tag: GitHub builds the APKs, the author adds the notes and publishes them, and the apps find the release.

## Constraints

- The signing key and its password never reach the repository, the logs or the APKs
- Nothing is sent to the anime site: the apps only ask GitHub
- At most one automatic check a day, and its failures are silent
- No system notifications and no installing without being asked
- An update never starts while episodes are downloading
- Debug builds have their own app ID and never look for updates

## Release

- [x] Version from the tag: `v1.1` gives version name 1.1, and the version code is derived from it
- [x] Release builds are signed when the key is given in environment variables
- [x] Pushing a tag runs the checks, builds both APKs and puts them into a draft release, which the apps cannot see
- [ ] The first release

[releasing.md](releasing.md) describes the key, the secrets and the steps.

## Checking

- [x] The app asks for the latest release when it opens, if a day has passed since the last answer
- [x] A found version is remembered, so the button is there at the next start without a request
- [x] Each app takes only its own APK from the release

## Screens

| Where | What |
|---|---|
| Phone, Главная | Green arrow icon in the header, beside the downloads |
| Tablet | "Обновить" in the side rail, above Загрузки and Профиль |
| TV | "Обновить" in the menu, above Профиль |
| Профиль, everywhere | The version row: "Проверить обновления", then the result of the check; it opens the dialog when there is a new version |

The buttons appear only when there is a new version. A sideways phone has no room for one more item in the rail, so the update is offered in the profile there.

The dialog shows the version, the notes of the release and the size, then the progress. "Позже" closes it and the button stays. Errors have "Повторить", which continues an interrupted download.

## Installing

- [x] The APK is downloaded to the cache of the app and installed with `PackageInstaller`
- [x] Android 12 and newer may install it without asking, because the app updates itself; older versions always ask
- [x] Android refuses an APK signed with another key or belonging to another app
- [x] The app closes when it is replaced, and the dialog warns about it

## Checks

- [x] 1.0 updates to 1.1 in the emulator, in both apps; the button and the dialog are also checked in the tablet layout
- [x] No internet, an interrupted download, a wrong key, "Позже"
- [x] Test versions update each other on the phone (Android 17) and on the TV box (Android 14)
- [ ] The first update from a real release
