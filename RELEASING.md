# Releasing Tacet

Releases are built and published automatically by GitHub Actions when a version
tag is pushed. The workflow lives in `.github/workflows/release.yml`.

## One-time setup

### 1. Generate a signing keystore

Skip this if you already have a `release.jks`.

```sh
keytool -genkeypair \
  -v \
  -keystore release.jks \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias tacet \
  -storepass YOUR_STORE_PASSWORD \
  -keypass YOUR_KEY_PASSWORD \
  -dname "CN=Sara, O=tacet"
```

Back up this file somewhere safe. If you lose it you can never update an app
signed with it.

### 2. Base64-encode the keystore

```sh
base64 -i release.jks | pbcopy
```

This copies the encoded string to your clipboard on macOS.

### 3. Add GitHub Actions secrets

Go to your repository on GitHub:

**Settings > Secrets and variables > Actions > New repository secret**

Add these four secrets:

| Secret              | Value                                          |
|---------------------|-------------------------------------------------|
| `KEYSTORE_BASE64`   | The Base64 string from step 2                  |
| `KEYSTORE_PASSWORD` | The `-storepass` value from step 1             |
| `KEY_ALIAS`         | The `-alias` value from step 1 (e.g. `tacet`)  |
| `KEY_PASSWORD`      | The `-keypass` value from step 1               |

## Creating a release

1. Update `versionCode` and `versionName` in `app/build.gradle.kts`.

2. Commit the version bump:

   ```sh
   git commit -am "chore(release): bump version to 0.2.0"
   ```

3. Tag and push:

   ```sh
   git tag v0.2.0
   git push origin main v0.2.0
   ```

The workflow will build the signed APK, generate a SHA-256 checksum, and create
a GitHub Release with both files attached.

## Retrying after a workflow fix

If the build failed before publication, merge the workflow fix into `main`.
Check that there is no release or draft for the tag, then run the updated
workflow on `main` with the original tag.

```sh
gh workflow run release.yml --ref main -f tag=v0.2.0
```

The workflow checks that the tagged commit is in the history of `main` and
builds that commit. The original tag stays in place.

## Verifying a release

See [BUILD.md](BUILD.md#verify-a-release) for instructions on verifying
reproducible builds with `apksigcopier`.
