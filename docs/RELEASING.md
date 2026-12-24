# Releasing ByteWatch

Every version has its own branch, such as `release/v1.2.0`. Pushing it starts the pipeline in `.github/workflows/release.yml`:

1. **Check the version**: the branch name must match `versionName`, the release notes must exist, and the version must not be released already.
2. **Test and lint**: the same checks that run for every push to `main` and every pull request.
3. **Build and sign**: a signed APK and app bundle, built from scratch. `.github/scripts/check-release.sh` then checks the signing key, app ID, version and commit.
4. **Draft the GitHub release**: `v1.2.0` with `bytewatch_release_1.2.0.apk`, its checksum and the R8 mapping file. It stays private until you publish it.
5. **Upload to Google Play**: a draft in internal testing, sent by fastlane. Off by default.

Without the signing secrets, for example on F-Droid or in a fork, `./gradlew assembleRelease` makes an unsigned APK.

## Making a release

1. On `main`, raise `versionCode` by 1 and update `versionName` in `app/build.gradle.kts`.
2. Add release notes in `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`.
3. Commit and push `main`, then create the release branch from it:

   ```
   git push origin main:release/v1.2.0
   ```

4. Approve the build in the **Actions** tab, if the `release` environment asks for it.
5. Install the APK from the draft on a phone and try it.
6. Publish the draft in **Releases**. That creates the `v1.2.0` tag. Never move a published tag.

If something is wrong before publishing, fix it on `main` and run the same push again; the draft is replaced. After publishing, fixes need a new version.

## First-time setup

In the repository's **Settings > Environments**, create an environment called `release`:

- Under **Deployment branches and tags**, add the branch rule `release/v*`.
- Under **Required reviewers**, add yourself, so nothing is signed without your approval.
- Add these environment secrets:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | The keystore file as base64 text |
| `KEYSTORE_PASSWORD` | The keystore's password |
| `KEY_ALIAS` | The key's alias |
| `KEY_PASSWORD` | The key's password (the same as the keystore's for PKCS12 files) |

In PowerShell, this copies the keystore to the clipboard as base64:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\path\to\keystore")) | Set-Clipboard
```

If the signing key ever changes before the first release, update `expected_cert` in `.github/scripts/check-release.sh`.

### Google Play

1. Create the app in Play Console and upload the first app bundle there by hand.
2. Create a Google Cloud service account, make a JSON key for it, and invite it in Play Console with permission to release to testing tracks.
3. Create an environment called `play` with the same branch limit, and add the JSON as the secret `PLAY_SERVICE_ACCOUNT_JSON`.
4. Add a repository variable `PLAY_UPLOAD` with the value `true`.
