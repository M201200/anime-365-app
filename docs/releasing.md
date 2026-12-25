# Releasing

A tag starts everything: GitHub Actions checks the code, builds both signed APKs and prepares a draft release. The installed apps offer the new version once the draft is published.

## Publishing a version

1. Push the commits and wait for the green check
2. Create a tag with a larger version number and push it:

   ```
   git tag v1.1
   git push origin v1.1
   ```

3. Wait for the `release` workflow. It leaves a draft on the Releases page with `anime-365-mobile.apk` and `anime-365-tv.apk`
4. Write in Russian what is new. The apps show this text as it is, so keep it to plain lines starting with `- `
5. Press **Publish release**. Leave "Set as a pre-release" off: the apps ignore pre-releases

The version is always two numbers, such as `v1.1`. The version code is the first number × 1000 plus the second. The names of the files must stay the same, because the installed apps look for them.

To withdraw a version, delete its release. Apps that have already found it still show the button until their next daily check. Versions cannot go back, so fix a bad version with a newer one.

## The signing key

Android accepts an update only when it is signed with the same key as the installed app. If the key is lost, nobody can update and everyone has to reinstall. If it leaks, somebody else can sign updates.

Create it once, in PowerShell, outside the project folder:

```
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -keystore anime365-release.p12 -storetype PKCS12 -alias anime365 -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Anime 365 client"
```

It asks for a password. Keep the file and the password in two safe places, for example a password manager and a drive that is not connected.

GitHub needs both, as repository secrets under **Settings → Secrets and variables → Actions**:

| Secret | Value |
|---|---|
| `RELEASE_KEY` | The key file as text. This command copies it: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("$pwd\anime365-release.p12")) \| Set-Clipboard` |
| `RELEASE_KEY_PASSWORD` | The password |

## A signed build without GitHub

```
$env:RELEASE_KEY_FILE = "D:\path\to\anime365-release.p12"
$env:RELEASE_KEY_PASSWORD = Read-Host -MaskInput
./gradlew :mobile:assembleRelease :tv:assembleRelease "-PappVersion=1.1" --no-configuration-cache
```

`-MaskInput` needs PowerShell 7. Without the two variables release builds are not signed. Without `-PappVersion` the version comes from `gradle.properties`.

## Debug builds

Debug builds have the app ID with `.debug` at the end, so they are installed beside the released app with their own sign-in and data. They never look for updates.
