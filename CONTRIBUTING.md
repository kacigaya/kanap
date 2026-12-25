# Contributing to Kanap

Kanap has a phone app in `:app`, an Android TV app in `:tv`, and their shared code in `:core`. Read [docs/scope.md](docs/scope.md) before you propose a feature.

## Set up

1. Install JDK 21.
2. Install the Android SDK with the platform `android-37.2` and build-tools `36.0.0`.
3. Clone with `git clone --recursive`, or run `git submodule update --init`.
4. Set `sdk.dir` in `local.properties` and copy the file to `kit/`, or set `ANDROID_HOME`. Do not commit `local.properties`.

## Make a change

1. Branch from `main`.
2. Keep one topic per pull request.
3. Write commit messages as Conventional Commits, for example `fix(player): keep the position after a restart`.
4. Add tests for parsers, validation, state changes, and other non-trivial logic. Tests never use the network.
5. For a Room schema change, raise the database version, add a migration, and commit the new schema file.
6. For an intended visual change, record the screenshots again and explain each changed image in the pull request.
7. Ask before you add a new production dependency.

## Verify

Run the same checks as CI:

```sh
./gradlew --parallel ktfmtCheck testDebugUnitTest lintDebug :app:assembleDebug :tv:assembleDebug
```

To record new screenshots after an intended visual change:

```sh
./gradlew :app:testDebugUnitTest --tests 'app.kanap.ui.ScreenshotTest' -Proborazzi.test.record=true
```

Then run the normal checks again. Never record screenshots to hide an unexplained failure.

## License

Kanap is under the GNU GPL v3.0. Your contribution is under the same license.
