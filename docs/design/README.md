# Approved Kunmit visual direction

The owner approved **Design 03 / Daymark** for the app and **Logo 01 / Commit Gate** for the brand. [The approved four-screen prototype](approved-daymark.png) is the visual reference. [The logo vector study](approved-commit-gate.svg) records the symbol's branching K geometry. Android uses the same geometry as a vector adaptive icon and in the Compose header.

## Screen comparison checklist

Compare the installed APK on the OnePlus 8T 5G against the prototype at the phone's normal display size and font size. Capture screenshots of each screen; do not mark a row verified from code review alone.

| Screen | Prototype elements to compare | Status |
|---|---|---|
| Today | Warm chalk background; plum serif title and large balance; coral time arc; earned and used totals; work action | Initial phone screenshot reviewed; revised palette and navigation await another phone check |
| Work | Clear GitHub account state; today’s repositories and branches; commit rows and reward status | Initial placeholder screenshot reviewed; connected state awaits a configured GitHub App and phone check |
| Block | Quiet zero-time message; arc; emergency action; Go home; Commit Gate mark | Initial phone screenshot reviewed; new sync action awaits another phone check |
| Limits | App selection, monitoring state, reminder area, account access | Initial phone screenshot reviewed; social-app priority, search, and cards await another phone check |
| Account | Permission states and GitHub connection controls | Initial permission screenshot reviewed; connected state awaits another phone check |
| App icon | Commit Gate K readable at launcher size on light and dark wallpaper | Launcher screenshot still needed |

## First phone comparison (1 January 2027)

The owner supplied nine OnePlus 8T screenshots from the first Daymark APK. They show Today, Work, Limits, Account, Block, and the monitoring notification. The supplied images did not show the launcher icon. Compared with the approved prototype, Today and Block preserve the large time display, arc, and primary actions; the actual screens are flatter and cooler, and navigation used dots instead of icons. Work and Account still showed their Phase 2 GitHub placeholders. Limits started with unrelated apps in alphabetical order, placing social apps and the reminder/account areas far down the list. The current revision warms the palette, adds navigation icons, surfaces social apps first with search and an expandable list, and wires the GitHub states. These revisions require a new installed APK comparison; code review is not a phone screenshot verification.

## Comparison criteria

- **Layout:** all primary actions visible without clipping at normal font size; vertical scrolling works at larger system font sizes.
- **Hierarchy:** remaining time is dominant on Today and Block; error and permission states remain explicit.
- **Behavior:** selected apps and monitoring controls still work; no prototype decoration is mistaken for a working feature.
- **Accessibility:** text contrast, 48 dp touch targets, spoken labels, and no information conveyed only by color.
- **Prototype fidelity:** compare type scale, spacing, colors, arc treatment, block-screen tone, and logo shape. Record intentional changes in this document after phone review.

The prototype includes future GitHub and reminder data for product review. Only features explicitly implemented in code should appear as actionable controls in an APK.
