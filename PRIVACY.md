# Kunmit privacy

Kunmit has no Kunmit account, server, advertising SDK, or analytics SDK. The Android app stores selected app names, daily balances, commit reward identifiers and statuses, reminder settings, and an encrypted GitHub session locally on your phone. Android Keystore protects the token encryption key. Clearing app data removes these local records; signing out removes the GitHub session and discovered commit list but keeps already earned time.

Kunmit contacts GitHub for device sign-in and to read repositories you explicitly select when installing the [Kunmit Focus GitHub App](https://github.com/apps/kunmit-focus). That App requests repository Contents and Metadata read access. Kunmit reads branch and commit information to determine rewards. GitHub handles the authorization page and its own data processing. No commit contents are sent to a Kunmit service.

Usage Access is used to identify the foreground app for local blocking and time accounting. Display over other apps supports the block screen. Notification access supports the ongoing monitor notification and optional reminders. Network state is used to avoid sending work reminders while offline. Kunmit does not upload app usage records.

You can revoke GitHub repository access in GitHub's installed app settings, sign out within Kunmit, turn off monitoring or reminders, or uninstall the app. The public source code is available in this repository. Privacy questions can be opened as a [GitHub issue](https://github.com/alinawazcode/kunmit/issues); please do not post tokens or private repository data in an issue.
