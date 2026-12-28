# Kunmit: Build Document

Kunmit is an Android app that locks chosen social apps until you commit on GitHub. Each valid commit earns screen time.

## 1. Instructions for the coding agent
1. Build **only the phase you are asked for**, then stop and wait for review.
2. Before coding, list the files you will create or change.
3. Kotlin and Jetpack Compose only. No backend, no iOS, no AccessibilityService.
4. Use current stable library versions in a version catalog (`libs.versions.toml`).
5. Never commit tokens, secrets, keystores or `local.properties`. Never log tokens.
6. Do not add features or permissions that are not in this document. Ask first.
7. Write tests with the code, not later.
8. End each phase by updating `README.md` (what was built, how to test, known problems), then give a commit message.

## 2. Product rules
| Rule | Value |
|---|---|
| Reward | 10 minutes per valid commit |
| Daily cap | 90 minutes earned |
| Spending | Only while a blocked app is in the foreground; all blocked apps share one balance |
| Reset | Balance expires at local midnight |
| Emergency unlock | 5 minutes, once per day, does not count toward the cap |
| Offline | Earned minutes still work; new commits are counted once online |

**A valid commit:**
- is authored by the signed-in user
- has a committer date of today (phone's local time)
- has only one parent (not a merge)
- adds or removes at least 3 non-blank lines
- has a SHA not rewarded before
- has a change fingerprint (hash of its added and removed lines) not rewarded today, so amend or rebase does not pay twice

## 3. Architecture
- `:core`: pure Kotlin. Commit validation, reward ledger, daily reset. No Android imports.
- `:app`: UI, services, database, GitHub client.

Packages in `:app`: `ui/`, `blocking/`, `data/local/`, `data/github/`, `reminders/`.

Use MVVM, coroutines and Flow. `:core` receives the clock as a parameter so tests control time.

**Room tables**
- `blocked_app(packageName, label)`
- `rewarded_commit(sha, fingerprint, repo, rewardedAt, day)`
- `day_ledger(day, earnedSeconds, usedSeconds, emergencyUsed, emergencyRemainingSeconds)`

DataStore holds settings such as reminder times.

## 4. Android permissions
| Need | Permission or API |
|---|---|
| Detect the open app | `PACKAGE_USAGE_STATS`, `UsageStatsManager` events |
| Show the block screen from the background | `SYSTEM_ALERT_WINDOW` |
| Keep watching | Foreground service, type `specialUse` |
| Notifications | `POST_NOTIFICATIONS` |
| Restart after reboot | `RECEIVE_BOOT_COMPLETED` |
| GitHub | `INTERNET` |

List installed apps with a `<queries>` launcher intent, not `QUERY_ALL_PACKAGES`. Minimum SDK 26.

## 5. Phases

### Phase 0: Setup
- Create the project (package `com.alinawazcode.kunmit`) with `:app` and `:core`.
- Add `.gitignore`, README, one sample test, and GitHub Actions that builds and tests.

**Done when:** the app opens on a real phone and CI passes.

### Phase 1: Blocking prototype
- Onboarding screen that explains and requests each permission.
- Let the user pick one installed app.
- Foreground service checks the foreground app about once a second while the screen is on.
- Full-screen block Activity with a "Go home" button.

**Done when:** the block screen appears within 2 seconds; it still works after 30 minutes screen-off, after removing Kunmit from recent apps, and after a reboot.

### Phase 2: Time balance
- Reward ledger in `:core`; save it with Room.
- Block several apps; count down only while one is open; block at zero.
- Emergency unlock. A debug-only button adds a fake commit.

**Done when:** tests cover cap, spending, midnight reset and emergency limit; 1 fake commit gives exactly 10 minutes on the phone.

### Phase 3: GitHub connection
- Use a GitHub App with device flow enabled. Store only the public client ID. Permissions: Contents and Metadata, read-only.
- User signs in and installs the app on chosen repositories.
- Encrypt access and refresh tokens with an Android Keystore key; refresh expired tokens.
- Find repositories through `/user/installations` and their repository lists. Check those pushed today.
- For **every branch**, list commits with `sha`, `author` and `since`. Remove duplicate SHAs.
- Handle pagination, rate limits, no network and revoked access. Add sign out.

**Done when:** today's commits appear, including a private repository and a non-default branch.

### Phase 4: Commits unlock apps
- Fetch each new commit's details and apply every validation rule in `:core`. If a text patch is missing, use the reported changed-line count.
- "I just pushed" button on the block screen.
- WorkManager sync about every 15 minutes when online.
- Remove the fake commit button from release builds.

**Done when:** 2 valid commits give 20 minutes; syncing again adds nothing; merge, tiny and amended duplicate commits add nothing.

### Phase 5: Reminders and dashboard
- Day and night reminder times chosen by the user, using inexact alarms; reschedule after reboot.
- Skip if a valid commit exists today. The reminder names your most recently pushed repository.
- Dashboard: minutes left, today's commits, streak, last sync time.

**Done when:** reminders arrive, are skipped after a commit, and survive a reboot.

### Phase 6: Release
- Clear error and empty states, app icon, privacy explanation.
- Signed APK (keystore kept outside the repository), screenshots, demo video, architecture diagram.

**Done when:** 7 days of daily use with no serious bug.

## 6. Version 2 (do not build yet)
Task suggestions from issues and TODOs, AI suggestions, weekly statistics, rest days.

## 7. Known limits
A user can turn off permissions, uninstall the app or change the phone's clock. Kunmit is a self-discipline tool, not a security lock.

## 8. Report after each phase
Files changed, test results, what was checked on the phone, what was not checked, known problems.
