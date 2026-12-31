# Approved Kunmit visual direction

The owner approved **Design 03 / Daymark** for the app and **Logo 01 / Commit Gate** for the brand. [The approved four-screen prototype](approved-daymark.png) is the visual reference. [The logo vector study](approved-commit-gate.svg) records the symbol's branching K geometry. Android uses the same geometry as a vector adaptive icon and in the Compose header.

## Screen comparison checklist

Compare the installed APK on the OnePlus 8T 5G against the prototype at the phone's normal display size and font size. Capture screenshots of each screen; do not mark a row verified from code review alone.

| Screen | Prototype elements to compare | Status |
|---|---|---|
| Today | Warm chalk background; plum serif title and large balance; coral time arc; earned and used totals; work action | Implemented; phone screenshot pending |
| Work | Clear GitHub account state; today’s repositories and branches; commit rows and reward status | Placeholder; GitHub phases pending |
| Block | Quiet zero-time message; arc; emergency action; Go home; Commit Gate mark | Implemented; phone screenshot pending |
| Limits | App selection, monitoring state, reminder area, account access | App selection implemented; reminders and GitHub pending |
| Account | Permission states and GitHub connection controls | Permission states implemented; GitHub pending |
| App icon | Commit Gate K readable at launcher size on light and dark wallpaper | Implemented; phone screenshot pending |

## Comparison criteria

- **Layout:** all primary actions visible without clipping at normal font size; vertical scrolling works at larger system font sizes.
- **Hierarchy:** remaining time is dominant on Today and Block; error and permission states remain explicit.
- **Behavior:** selected apps and monitoring controls still work; no prototype decoration is mistaken for a working feature.
- **Accessibility:** text contrast, 48 dp touch targets, spoken labels, and no information conveyed only by color.
- **Prototype fidelity:** compare type scale, spacing, colors, arc treatment, block-screen tone, and logo shape. Record intentional changes in this document after phone review.

The prototype includes future GitHub and reminder data for product review. Only features explicitly implemented in code should appear as actionable controls in an APK.
