# Contributing

Thanks for helping make Kunmit reliable. Open an issue for behavior changes before a large pull request. Keep changes within the current product rules in [PLAN.md](PLAN.md).

## Build

Use JDK 17 and the Android SDK required by the Gradle build, or rely on GitHub Actions. Run `gradle :core:test :app:testDebugUnitTest :app:assembleDebug`. The debug artifact from CI can be installed on a phone for testing. The public GitHub App client ID and slug can be passed as Gradle properties; no secret is needed to build.

## Pull requests

Describe the behavior, tests run, phone model and Android version for device behavior, and any UI comparison against the [Daymark prototype](docs/design/README.md). Keep tokens, private repository names, personal screenshots, and signing material out of commits and logs. Add focused tests for reward, time, or reminder logic; manual phone checks remain necessary for Android background behavior.

The project is licensed under [MIT](LICENSE). Contributions submitted to this repository are made under that license.
