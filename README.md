<div align="center">
  <img src="docs/design/commit-gate-mark.svg" width="76" height="76" alt="Kunmit Commit Gate logo">
  <h1>Kunmit</h1>
  <p><strong>Make progress. Earn a break.</strong></p>
  <p>An open source Android app that turns qualifying GitHub commits into time for the apps you choose to limit.</p>
  <p>
    <a href="https://github.com/alinawazcode/kunmit/releases/latest"><strong>Download for Android</strong></a> ·
    <a href="https://alinawazcode.github.io/kunmit/#demo">Watch the app</a> ·
    <a href="https://alinawazcode.github.io/kunmit/">Website</a> ·
    <a href="PRIVACY.md">Privacy</a>
  </p>
  <p>Android 8.0+ &nbsp;·&nbsp; MIT licensed &nbsp;·&nbsp; No ads or analytics</p>
</div>

---

## Your work earns your time

Choose the apps that tend to pull you away. Connect your GitHub account and authorize the repositories you want Kunmit to check. Every qualifying commit earns **10 minutes** across your selected apps, up to **90 minutes earned per day**. When your balance reaches zero, Kunmit shows a block screen until you earn more time or use your daily emergency unlock.

| Set your limits | Push your work | Take your break |
|:---|:---|:---|
| Select installed apps and start monitoring. | Check GitHub after a push or let Kunmit sync while online. | See your remaining balance and spend it across the apps you selected. |

### The app, on a real phone

The screenshots below are captures from the released app on a OnePlus 8T 5G. The 30-second promo video is produced material that covers the core flow: GitHub rewards, app limits, the pause screen and local-first privacy.

<p align="center"><a href="https://alinawazcode.github.io/kunmit/#demo"><img src="docs/media/kunmit-promo-poster.jpg" width="220" alt="Play the 30-second Kunmit promo video, which opens on the question: what if every commit earned your break?"></a></p>
<p align="center"><a href="https://alinawazcode.github.io/kunmit/#demo"><strong>▶ Watch the 30-second promo</strong></a> · <a href="https://alinawazcode.github.io/kunmit/promo.mp4">Open the MP4</a></p>

| Today | Work | Limits | Account |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/today.jpg" width="185" alt="Today: 80 minutes earned and 8 qualifying commits"> | <img src="docs/screenshots/work.jpg" width="185" alt="Work: GitHub sync and recent commit list"> | <img src="docs/screenshots/limits.jpg" width="185" alt="Limits: monitoring and selected apps"> | <img src="docs/screenshots/account.jpg" width="185" alt="Account: permissions and connected GitHub account"> |

## What Kunmit includes

- **A shared daily balance.** Ten minutes per qualifying commit; at most 90 minutes earned in a local calendar day. Today shows earned, used, remaining, qualifying commits, streak, latest work, and last sync.
- **App limits that you control.** Select any installed apps, switch monitoring on or off, and see a block screen when your time is exhausted. One five-minute emergency unlock is available each day.
- **GitHub rewards with clear rules.** Kunmit checks commits from repositories you authorize through the [Kunmit Focus GitHub App](https://github.com/apps/kunmit-focus). Work shows recent commits and why a commit did or did not qualify.
- **Reminders and offline use.** Set daytime and evening reminders. Kunmit sends them while online if you have not earned a qualifying commit that day. Previously earned time remains usable offline.
- **Local-first privacy.** Your app choices, usage balance, and reward history stay on your phone. GitHub access uses device sign-in and read-only repository permissions. There is no Kunmit server, advertising, or analytics SDK.

To qualify, a commit must be authored by the signed-in GitHub user, have a committer date of today in the phone's local time, have exactly one parent, and change at least three non-blank lines. Each SHA earns time once, and a repeated change fingerprint cannot earn twice in one day. See the [full product rules](PLAN.md#2-product-rules).

## Install and get started

1. Download the **signed APK** from the [latest GitHub release](https://github.com/alinawazcode/kunmit/releases/latest) on an Android 8.0 or newer phone.
2. Open Kunmit and grant **Usage Access**, **Display over other apps**, and **Notifications**. In **Limits**, choose apps and start monitoring.
3. In **Work**, connect GitHub with the device code, install Kunmit Focus for the repositories you choose, then tap **Check for commits** after pushing work.

Check that blocking works on your own phone after setup; Android background restrictions vary by device. The [phone test checklist](docs/TESTING.md) covers monitoring, reward, reminder, and date-change cases.

## Privacy, permissions, and control

Kunmit stores selected apps, daily balances, reward records, and an encrypted GitHub session locally. It contacts GitHub for sign-in and commit checks. You can stop monitoring, sign out, revoke the GitHub App installation, clear app data, or uninstall at any time. See [Privacy](PRIVACY.md) and [Security](SECURITY.md).

| Access | Purpose |
|:---|:---|
| Usage Access | Detect the foreground app and account for time spent |
| Display over other apps | Show the block screen |
| Foreground service and notifications | Keep monitoring visible and deliver optional reminders |
| Internet and network state | Check GitHub and send reminders while online |
| Start after reboot | Restore enabled monitoring and reminder schedules |

## Build and contribute

Kunmit is built with Kotlin, Jetpack Compose, Room, DataStore, and WorkManager. A pure Kotlin `:core` module holds the reward and time rules. Minimum SDK is 26. GitHub Actions builds and tests the app, so an Android emulator is not required for contributors with limited local storage. See the [architecture](docs/ARCHITECTURE.md), [development plan](PLAN.md), and [contribution guide](CONTRIBUTING.md).

For a local build, set the public Gradle values `kunmitGithubClientId` and `kunmitGithubAppSlug`, or the corresponding `KUNMIT_GITHUB_CLIENT_ID` and `KUNMIT_GITHUB_APP_SLUG` environment variables. The public values for this app are `Iv23li1KEWM1CashDAqC` and `kunmit-focus`. Keep tokens, private keys, client secrets, and signing credentials out of the repository.

```text
gradle :core:test :app:testDebugUnitTest :app:assembleDebug
```

Read the [changelog](CHANGELOG.md), open an [issue](https://github.com/alinawazcode/kunmit/issues), or review the [MIT license](LICENSE).
