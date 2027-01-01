<p align="center"><img src="docs/design/approved-commit-gate.svg" width="112" alt="Kunmit Commit Gate logo"></p>

# Kunmit

**Make progress. Earn a break.** Kunmit gives Android users time in selected apps when they make qualifying GitHub commits. Each valid commit earns 10 minutes, up to 90 minutes a day. The [Daymark interface](docs/design/README.md) and Commit Gate mark were chosen for the project.

[Website](https://alinawazcode.github.io/kunmit/) · [Downloads](https://github.com/alinawazcode/kunmit/releases) · [GitHub App](https://github.com/apps/kunmit-focus) · [Privacy](PRIVACY.md) · [Development plan](PLAN.md)

The owner has tested Kunmit on a OnePlus 8T 5G. CI checks the core rules, app unit tests, and APK build. Android background behavior varies by device, so confirm monitoring and reminders on your phone after installation.

## What it does

- Pick installed apps to limit. A foreground monitor displays a block screen when the shared daily balance reaches zero.
- Sign in through the [Kunmit Focus GitHub App](https://github.com/apps/kunmit-focus) and select repositories. Kunmit reads commits from their branches and gives 10 minutes for each qualifying commit.
- See today's balance, earned and used minutes, qualifying commits, streak, latest work, and last sync.
- Check GitHub on demand or through a periodic online sync. Previously earned time remains usable offline.
- Choose daytime and evening reminders. Notifications are sent when online and skipped once a qualifying commit is rewarded that day.
- Use one five-minute emergency unlock per day.

A qualifying commit must be authored by the signed-in GitHub user, have a committer date of today in the phone's local time, have one parent, and change at least three non-blank lines. A SHA is rewarded once; the same change fingerprint is not rewarded twice in one day. The [full rules](PLAN.md#2-product-rules) explain the daily cap and resets.

## Install

1. On an Android 8.0 or newer phone, download the signed APK from the [latest release](https://github.com/alinawazcode/kunmit/releases/latest). The GitHub Actions debug artifact is for development testing and may not upgrade cleanly to the signed release.
2. Open Kunmit and grant Usage Access, Display over other apps, and notifications when prompted. Pick the apps to limit in **Limits**, then turn on monitoring.
3. In **Work**, connect GitHub, enter the device code on GitHub, and install Kunmit Focus on the repositories you choose. Tap **Check for commits** after pushing.

Android can restrict background activity on some phones, so verify the block screen on your device before relying on it.

## Real device screenshots

<p><img src="docs/screenshots/today.jpg" width="250" alt="Today screen showing earned balance"> <img src="docs/screenshots/work.jpg" width="250" alt="Work screen showing GitHub commits"> <img src="docs/screenshots/limits.jpg" width="250" alt="Limits screen showing app selection"> <img src="docs/screenshots/account.jpg" width="250" alt="Account screen showing permission and GitHub settings"></p>

Captured on the owner's OnePlus 8T 5G. These images show the tested GitHub reward build; the newer dashboard and reminder controls are not visible in them. The [approved design and comparison notes](docs/design/README.md) remain available for contributors.

## Privacy and permissions

Kunmit stores selected apps, time balances, reward records, and encrypted GitHub tokens on your device. It has no Kunmit server, analytics SDK, or advertising SDK. It contacts GitHub to sign in and check repositories. The GitHub App requests read-only repository Contents and Metadata for repositories you select. See [PRIVACY.md](PRIVACY.md) for data handling and [SECURITY.md](SECURITY.md) for reporting issues.

| Android access | Why |
|---|---|
| Usage Access | Detect which app is in the foreground |
| Display over other apps | Show the block screen |
| Foreground service | Keep monitoring while enabled |
| Notifications | Show monitoring and optional work reminders |
| Internet and network state | Check GitHub and send reminders only while online |
| Start after reboot | Restore monitoring and reminder schedules |

Kunmit is a voluntary focus tool. Revoking permissions, uninstalling, or changing the phone clock can affect enforcement.

## Build and test

The project uses Kotlin, Jetpack Compose, Room, DataStore, WorkManager, and a pure Kotlin `:core` module. [Architecture](docs/ARCHITECTURE.md) explains the data flow. Minimum SDK is 26. CI builds the debug APK and runs unit tests in [Android build](.github/workflows/android.yml). GitHub Actions is the recommended build path for laptops with limited storage; Android Studio and an emulator are not required.

Set the public Gradle values `kunmitGithubClientId` and `kunmitGithubAppSlug` (or `KUNMIT_GITHUB_CLIENT_ID` and `KUNMIT_GITHUB_APP_SLUG`) for a local build. The current public values are `Iv23li1KEWM1CashDAqC` and `kunmit-focus`. Do not add a client secret, private key, token, or signing keystore to the repository.

```text
gradle :core:test :app:testDebugUnitTest :app:assembleDebug
```

Read the [phone test checklist](docs/TESTING.md) for the checks behind the release and device-specific follow-up checks.

## Contribute

See [CONTRIBUTING.md](CONTRIBUTING.md) for build and pull request guidance, [CHANGELOG.md](CHANGELOG.md) for changes, and [LICENSE](LICENSE) for the MIT license. Issues and pull requests are welcome.
