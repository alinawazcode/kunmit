# Approved Kunmit visual direction

The owner approved **Design 03 / Daymark** for the app and **Logo 01 / Commit Gate** for the brand. [The approved four-screen prototype](approved-daymark.png) is the visual reference. [The logo vector study](approved-commit-gate.svg) records the symbol's branching K geometry. Android uses the same geometry as a vector adaptive icon and in the Compose header.

## Screen comparison checklist

Compare the installed APK on the OnePlus 8T 5G against the prototype at the phone's normal display size and font size. Capture screenshots of each screen; do not mark a row verified from code review alone.

| Screen | Prototype elements to compare | Status |
|---|---|---|
| Today | Warm chalk background; plum serif title and large balance; coral time arc; earned and used totals; work action | Latest supplied capture confirms palette, arc, balance, earned/used totals, streak, and navigation; lower content is below the capture |
| Work | Clear GitHub account state; today’s repositories and branches; commit rows and reward status | Latest supplied capture confirms connected state, sync, commit list, and a merge-commit rejection |
| Block | Quiet zero-time message; arc; emergency action; Go home; Commit Gate mark | Initial phone screenshot reviewed; new sync action awaits another phone check |
| Limits | App selection, monitoring state, reminder area, account access | Latest supplied capture confirms active monitoring, search, three selected social apps, and the beginning of reminders |
| Account | Permission states and GitHub connection controls | Latest supplied capture confirms all three permissions ready and a connected GitHub account |
| App icon | Commit Gate K readable at launcher size on light and dark wallpaper | Launcher screenshot still needed |

## Latest phone captures (1 January 2027)

The owner supplied four more OnePlus 8T captures and a 22-second recording of the released app. The captures replace the earlier public screenshot set: [Today](../screenshots/today.jpg), [Work](../screenshots/work.jpg), [Limits](../screenshots/limits.jpg), and [Account](../screenshots/account.jpg). The recording shows navigation through those screens and a GitHub check. It does not show the block screen or launcher icon, so those two comparisons remain open. The recording has since been replaced by the produced 30-second promo in [`docs/media/kunmit-promo.mp4`](../media/kunmit-promo.mp4). The promo is marketing material, so it does not count as on-device evidence for the block screen or launcher icon either. The transparent [Commit Gate mark](commit-gate-mark.svg) retains the Android icon geometry and is now used by the README and website navigation.

## Second phone comparison (1 January 2027)

The owner supplied six more OnePlus 8T screenshots. The revised Today, Work, Limits and Account screens now show the warmer Daymark palette, GitHub connection, commit list, and social apps above the full installed-app list. Five qualifying commits produced a 50-minute balance. A repeat sync showed zero new rewards, although the Work rows previously said “Rewarded earlier”; the new build shortens that to “Rewarded.” The screenshots show zero selected apps and all monitoring permissions off, so the latest block screen and earned-time opening behavior remain unverified. They also do not include the launcher icon. The new dashboard and reminder controls were added after these screenshots and still need a phone comparison.

## First phone comparison (1 January 2027)

The owner supplied nine OnePlus 8T screenshots from the first Daymark APK. They show Today, Work, Limits, Account, Block, and the monitoring notification. The supplied images did not show the launcher icon. Compared with the approved prototype, Today and Block preserve the large time display, arc, and primary actions; the actual screens are flatter and cooler, and navigation used dots instead of icons. Work and Account still showed their Phase 2 GitHub placeholders. Limits started with unrelated apps in alphabetical order, placing social apps and the reminder/account areas far down the list. The current revision warms the palette, adds navigation icons, surfaces social apps first with search and an expandable list, and wires the GitHub states. These revisions require a new installed APK comparison; code review is not a phone screenshot verification.

## Comparison criteria

- **Layout:** all primary actions visible without clipping at normal font size; vertical scrolling works at larger system font sizes.
- **Hierarchy:** remaining time is dominant on Today and Block; error and permission states remain explicit.
- **Behavior:** selected apps and monitoring controls still work; no prototype decoration is mistaken for a working feature.
- **Accessibility:** text contrast, 48 dp touch targets, spoken labels, and no information conveyed only by color.
- **Prototype fidelity:** compare type scale, spacing, colors, arc treatment, block-screen tone, and logo shape. Record intentional changes in this document after phone review.

The prototype includes future GitHub and reminder data for product review. Only features explicitly implemented in code should appear as actionable controls in an APK.
