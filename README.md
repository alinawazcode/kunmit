# Kunmit

Kunmit is an Android app that will earn time in selected social apps from qualifying GitHub commits. The current code is **Phase 1**, a real-device experiment for blocking one selected app. It does not yet connect to GitHub or grant time. The product rules and later phases are in [PLAN.md](PLAN.md).

## What is implemented

- Native Kotlin project with `:app` and pure Kotlin `:core` modules.
- Compose setup screen that explains Usage Access, overlay access, and notification permission; lets a user choose one launchable app; and starts or stops monitoring.
- A user-visible foreground service that checks usage events while the screen is on and opens a Compose block screen for the selected app. The block screen has a **Go home** action.
- Restart request after reboot, provided monitoring was enabled and permissions remain granted.
- Unit tests for the blocking decision and GitHub Actions test/build workflow.

This build uses **no AccessibilityService** and requests no GitHub credentials.

## Low-storage build workflow

The owner's Windows laptop is limited to 5 GB of additional storage for this project. Use VS Code to edit, push to GitHub, then download `kunmit-debug-apk` from the latest successful GitHub Actions run. Install the APK on a real Android phone. Local Android Studio and an emulator are not required. GitHub Actions builds need an available runner and count against the account's applicable usage limits.

The [Phase 1 build and unit tests passed in CI](https://github.com/alinawazcode/kunmit/actions/runs/52341658539). The test device is a **OnePlus 8T 5G**; its Android version still needs to be recorded.

The debug APK is for testing, not public distribution. A signed release and store review are Phase 6.

## Real-phone Phase 1 test

1. Install the debug APK. Open Kunmit and grant Usage Access, Display over other apps, and Notifications (Android 13+).
2. Select a launchable social app and tap **Start monitoring**. Confirm the ongoing notification appears.
3. Open the selected app. Time from tap to block screen; the target is **under two seconds**. Tap **Go home**.
4. Open a different app. Confirm it stays usable. Reopen the selected app and confirm it is blocked again.
5. Turn the screen off for 30 minutes, unlock, and repeat step 3.
6. Remove Kunmit from recent apps, then repeat step 3.
7. Reboot, unlock, wait for the monitor notification, then repeat step 3.
8. Revoke either Usage Access or overlay access. Confirm the app does not claim blocking is active; restore the permission and retry.
9. Tap **Stop monitoring** and confirm the selected app opens normally.

Record the Android version, timings, whether the foreground service survived each scenario, and any system battery restrictions. Phase 1 is not complete until this real-device gate is passed.

## Known problems and release risks

- A user can revoke permissions, force-stop or uninstall the app, or change OS battery settings. This is a voluntary self-discipline tool.
- Android may restrict background activity launches or stop foreground services on some devices. The overlay permission is used for the block Activity; behavior must be measured on the test phone.
- A once-per-second usage query may affect battery life. Measure it during the phone test before treating the design as release-ready.
- Google Play reviews foreground service types and special-use claims. Phase 1's mechanism is a feasibility experiment, not an assertion of store approval. See [foreground service policy](https://support.google.com/googleplay/android-developer/answer/16559646) and [Android activity launch restrictions](https://developer.android.com/guide/components/activities/secure-bal).
- The APK builds, but blocking behavior and Play distribution have not been verified on a phone or by store review.

## Phase 1 handoff

**Files added:** Gradle project files, version catalog, `:app` UI/blocking code and manifest, `:core` blocking rule and tests, CI workflow, `.gitignore`, and this README. Existing `PLAN.md` is preserved.

**Suggested commit message:** `feat: scaffold Kunmit and add Phase 1 Android blocking experiment`
