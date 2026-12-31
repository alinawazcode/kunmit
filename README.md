<p align="center"><img src="docs/design/approved-commit-gate.svg" width="112" alt="Kunmit Commit Gate logo"></p>

# Kunmit

**Make progress. Earn a break.** Kunmit gives Android users time in selected apps when they make qualifying GitHub commits. Each valid commit earns 10 minutes, up to 90 minutes a day. The [Daymark interface](docs/design/README.md) and Commit Gate mark were chosen for the project.

[Website](https://alinawazcode.github.io/kunmit/) · [Downloads](https://github.com/alinawazcode/kunmit/releases) · [GitHub App](https://github.com/apps/kunmit-focus) · [Privacy](PRIVACY.md) · [Development plan](PLAN.md)

> **Preview status:** GitHub sign-in, commit rewards, and the Daymark screens have been checked on a OnePlus 8T 5G. The combined reward and blocking flow, reminder delivery after reboot, private repository access, and seven days of reliability use still need phone testing. Use a preview release for testing, not as a guaranteed lock.

## What it does

- Pick installed apps to limit. A foreground monitor displays a block screen when the shared daily balance reaches zero.
- Sign in through the [Kunmit Focus GitHub App](https://github.com/apps/kunmit-focus) and select repositories. Kunmit reads commits from their branches and gives 10 minutes for each qualifying commit.
- See today's balance, earned and used minutes, qualifying commits, streak, latest work, and last sync.
- Check GitHub on demand or through a periodic online sync. Previously earned time remains usable offline.
- Choose daytime and evening reminders. Notifications are sent when online and skipped once a qualifying commit is rewarded that day.
- Use one five-minute emergency unlock per day.

A qualifying commit must be authored by the signed-in GitHub user, have a committer date of today in the phone's local time, have one parent, and change at least three non-blank lines. A SHA is rewarded once; the same change fingerprint is not rewarded twice in one day. The [full rules](PLAN.md#2-product-rules) explain the daily cap and resets.

## Install

1. On an Android 8.0 or newer phone, open the [Releases page](https://github.com/alinawazcode/kunmit/releases). Install a signed APK when one is available. The GitHub Actions debug artifact is for development testing and may not upgrade cleanly to a signed release.
2. Open Kunmit and grant Usage Access, Display over other apps, and notifications when prompted. Pick the apps to limit in **Limits**, then turn on monitoring.
3. In **Work**, connect GitHub, enter the device code on GitHub, and install Kunmit Focus on the repositories you choose. Tap **Check for commits** after pushing.

If no signed APK is listed yet, the public release is still being prepared. Build instructions are below. Android can restrict background activity on some phones, so verify the block screen on your device before relying on it.

## Design preview

![Approved Daymark design mockup](docs/design/approved-daymark.png)

The image is the **approved design prototype** with sample data. [Phone comparison notes](docs/design/README.md) record which installed screens have been reviewed. User-supplied screenshots are kept out of the public repository.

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

Read the [phone test checklist](docs/TESTING.md) before calling a build stable. The approved screens have been compared with screenshots, but the current build still needs the full blocking and reminder checks.

## Contribute

See [CONTRIBUTING.md](CONTRIBUTING.md) for build and pull request guidance, [CHANGELOG.md](CHANGELOG.md) for changes, and [LICENSE](LICENSE) for the MIT license. Issues and pull requests are welcome.
