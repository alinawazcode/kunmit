# Kunmit

Kunmit will earn time in selected Android apps from qualifying GitHub commits. The product rules and development phases are in [PLAN.md](PLAN.md).

## Phase status

- **Phase 0:** Kotlin `:app` and pure Kotlin `:core`, GitHub Actions build.
- **Phase 1:** Blocking experiment tested successfully on the owner's OnePlus 8T 5G. Exact Android version and measured timings were not recorded.
- **Phase 2:** Complete. Shared daily time balance, multiple selected apps, emergency unlock, Room persistence, and a debug-only fake commit button. CI passed, and the owner reported that the updated app, including the date-change blocking fix, works on the OnePlus 8T 5G. Exact Android version and measured timings were not recorded.
- **Later phases:** GitHub sign-in and real commit validation are not implemented yet.

The owner approved the [Daymark interface and Commit Gate logo](docs/design/README.md). The visual rollout is in progress; phone screenshots will be compared with the approved prototype before it is marked complete.

## Low-storage build workflow

The owner's Windows laptop has a 5 GB additional-storage budget for this project. Edit in VS Code and use GitHub Actions for builds; Android Studio and an emulator are not required. Download the `kunmit-debug-apk` artifact from the [latest successful Android build](https://github.com/alinawazcode/kunmit/actions/workflows/android.yml), extract it, and install the APK on a real Android phone. This debug APK is for testing; public release signing and store review happen later.

## Phase 2 phone test

1. Install the new debug APK over Phase 1. Open Kunmit. The previously selected app should remain selected. Confirm Usage Access, Display over other apps, and Notifications (Android 13+) are still granted.
2. Select a second app. Tap **Start monitoring**. Both selected apps should immediately show the block screen because the balance starts at zero. Other apps should open normally.
3. In Kunmit, tap **Add test commit (+10 min)** once. The balance should show **10:00**. This button exists only in debug builds.
4. Use the first selected app for about two minutes, then the second for about one minute. Confirm the shared balance is about seven minutes, with time deducted only while a selected app is foregrounded. Leave both apps and confirm the balance stops decreasing.
5. Use selected apps until the balance reaches zero. Confirm the block screen appears. Tap **Use 5-minute emergency unlock**; confirm the app opens and five minutes are available. After spending that time, confirm there is no second emergency unlock that day.
6. Force-close and reopen Kunmit; reboot the phone. Confirm the selected apps, earned amount, used amount, and emergency state persist.
7. At the phone's local midnight, confirm the allowance resets to zero. A test commit on the next day should earn a new ten minutes.
8. Tap the test commit button ten times on a single day. Earned time must stop at **90 minutes**.
9. With monitoring on and no balance, manually move the phone date forward one day. Open Kunmit to confirm the new day shows zero balance, then open each selected app. The block screen must appear. Repeat by moving the date backward. Restore automatic date and time afterward. Confirm the monitoring notification remains visible.

Record phone model, Android version, approximate timings, failures, and battery behavior. Phase 2 is complete only after CI passes and this phone test passes.

## Implementation notes

- `:core` owns the daily ledger rules. It uses a supplied `Clock` in tests and has no Android imports.
- Room stores selected apps, reward records, and one ledger row per local day. Existing Phase 1 app selection is moved from SharedPreferences into Room on first launch after upgrading.
- The monitor samples the foreground app about once a second. It bills elapsed time only when the previous sample was a selected app and the screen was interactive. A delayed sample is capped at two seconds to avoid charging screen-off time.
- Foreground-event queries are limited to the latest minute. If the phone clock jumps, the monitor discards its old query cursor and foreground-app state. Reopening Kunmit also restarts the enabled monitor.
- All selected apps draw from one allowance. Nine 10-minute commits reach the 90-minute daily cap. The five-minute emergency unlock is available once per day and is outside that cap.
- The debug reward is a distinct synthetic commit in Room. It does not contact GitHub. Release builds hide the test button and reject the debug reward method.

## Known limits

- Sampling may differ from exact foreground time by roughly one polling interval when switching apps. A service interruption can miss usage; Phase 6 reliability testing must quantify and address this before public release.
- Phone clock changes and disabled permissions can affect enforcement. Kunmit is a voluntary self-discipline tool.
- Android vendors may restrict background launches or foreground services. Google Play reviews special-use foreground-service claims. The Phase 1 phone test established behavior on one device, not general store acceptance. See [foreground-service policy](https://support.google.com/googleplay/android-developer/answer/16559646).
- No GitHub connection exists yet; real commit eligibility and duplicate detection arrive in Phases 3 and 4.

## Phase 2 handoff

**Changed:** Core ledger rules and tests, Room models and repository, ViewModel, multi-app UI, monitor spending logic, block screen, version catalog, and this README. No new Android permissions were added.

**Suggested commit message:** `feat: add Room-backed daily time balance and multi-app blocking`
