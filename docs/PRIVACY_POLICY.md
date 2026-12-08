# Apex Launcher Privacy Policy (Draft)

Apex Launcher – Developer Edition is designed as an **offline-first** Android launcher.

1. **Local Data Only**: Notes, tasks, workspaces, themes, terminal history, bookmarks, and custom layouts are stored strictly on your device in an encrypted-capable local Room SQLite database and Jetpack DataStore. No telemetry or analytics are transmitted to external servers.
2. **Optional Network Actions**: Network requests are executed **only** when you explicitly trigger them in the API Testing Client or Network Diagnostics (e.g., DNS lookup, HTTP ping, or user-consented Public IP lookup).
3. **Notification Access (Optional)**: When enabled, notification summaries are held transiently in memory with OTP, banking, and private preview redaction enabled by default.
4. **Usage Access (Optional)**: Read locally from Android `UsageStatsManager` solely to render your on-device usage dashboard.
5. **Sensitive Credentials**: API environment secrets are encrypted using Android Keystore AES-256-GCM and are never exported in plaintext backups.
