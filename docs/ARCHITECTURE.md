# Architecture

```mermaid
flowchart LR
  GitHub[GitHub App and API] --> Sync[GitHub manager and WorkManager]
  Sync --> Rules[Pure Kotlin core rules]
  Rules --> Room[(Room: commits and daily ledger)]
  Room --> UI[Compose Daymark screens]
  Room --> Monitor[Foreground app monitor]
  Monitor --> Block[Block screen]
  DataStore[(DataStore: reminder times)] --> Alarm[Inexact Android alarms]
  Room --> Alarm
  Alarm --> Notice[Local notification]
```

The `:core` module validates commits and applies daily time rules without Android dependencies. The `:app` module owns Android UI, usage monitoring, GitHub networking, persistence, and notifications. Room stores ledger and commit facts. DataStore stores chosen reminder times. Android Keystore protects the local GitHub session. WorkManager performs periodic online sync; the user can also sync from Work or the block screen.

The monitor samples foreground app changes while enabled and bills time only while a selected app is in the foreground. It displays the block screen at zero balance. Android vendor restrictions can affect foreground service behavior, so the [phone checklist](TESTING.md) is a release gate.
