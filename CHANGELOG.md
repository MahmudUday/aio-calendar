# Changelog

## 1.9.0 — Complete light-theme audit & new launcher icon
- Rebuilt the shared light/dark Material 3 color schemes with explicit foreground, surface, outline and semantic colors so labels, secondary dates, selected states and holiday markers remain readable in both appearances.
- Fixed light-mode contrast across the main calendar, selected-date summary, weekday labels, date tiles, Ramadan timetable, settings sections, chips, buttons, update dialogs, welcome dialog and event dialogs.
- Replaced near-transparent white settings panels and white-on-white borders with clear surface fills and theme-aware outlines; softened excessive card shadows.
- Applied the same selected-state foreground logic to calendar dates, navigation items and appearance buttons, preventing dark text on dark accents.
- Synchronized status and navigation bar colors and icon brightness with the selected app theme.
- Redesigned the adaptive launcher icon as a compact calendar mark with a centered grid, balanced proportions and Android safe-area padding; updated both standard and round adaptive launchers through their shared artwork.
- Preserved the existing dark palette character, offline events, reminders, calendar calculations, update verification and stable signing identity.

## 1.9.0 — Complete light-theme audit & new launcher icon
- Rebuilt the shared light/dark Material 3 color schemes with explicit foreground, surface, outline and semantic colors so labels, secondary dates, selected states and holiday markers remain readable in both appearances.
- Fixed light-mode contrast across the main calendar, selected-date summary, weekday labels, date tiles, Ramadan timetable, settings sections, chips, buttons, update dialogs, welcome dialog and event dialogs.
- Replaced near-transparent white settings panels and white-on-white borders with clear surface fills and theme-aware outlines; softened excessive card shadows.
- Applied the same selected-state foreground logic to calendar dates, navigation items and appearance buttons, preventing dark text on dark accents.
- Synchronized status and navigation bar colors and icon brightness with the selected app theme.
- Redesigned the adaptive launcher icon as a compact calendar mark with a centered grid, balanced proportions and Android safe-area padding; updated both standard and round adaptive launchers through their shared artwork.
- Preserved the existing dark palette character, offline events, reminders, calendar calculations, update verification and stable signing identity.

## 1.8.1 — Reliable public updater
- Added the required GitHub API User-Agent header and pinned the supported GitHub API version header to release checks.
- Made the updater use an explicit GET request and reject incomplete release responses or releases without an APK SHA-256 digest, rather than treating incomplete metadata as an installable update.
- Preserved the existing SHA-256 verification before the Android installer is opened.

## 1.8.0 — Light theme & today-date clarity
- Fixed light-theme calendar date cells showing unwanted shaded/filled backgrounds.
- Restored the earlier clean circular date layout: transparent unselected dates, clear selected-day treatment, and a light today outline; removed the extra tiny companion-date text and per-cell shadows.
- Added a dedicated Today companion-date strip below each calendar: English shows today's Bangla + Hijri dates; Bangla shows today's English + Hijri dates; Hijri shows today's English + Bangla dates.
- Today companion dates always use the device's current date, independent of the date selected in the calendar; Hijri offset applies only to Hijri values.
- Preserved saved events, reminders, calendar navigation, local/offline data and the verified in-app updater.

## 1.7.0 — Cross-calendar clarity & refined premium interface
- English calendar cells now show Bangla and Hijri day numbers beneath the Gregorian date.
- Bangla calendar cells now show Gregorian and Hijri day numbers beneath the Bangla date.
- Hijri calendar cells now show Gregorian and Bangla day numbers beneath the Hijri date; Hijri adjustment remains isolated to Hijri values.
- Selected-date summary now presents both companion calendar dates for the active calendar.
- Added distinct Dark mode and Light mode buttons with a clear active state and immediate saved preference.
- Refined calendar tiles and settings surfaces with restrained depth, softer elevation and improved spacing while retaining the graphite, silver and lavender visual identity.
- Preserved local events, reminders, backup/restore, prayer tools, Ramadan information and the in-app GitHub updater.

## 1.6.0 — Premium graphite calendar redesign
- Replaced the green/sage visual identity with a refined graphite, silver and soft-lavender palette across dark and light themes.
- Redesigned the English, Bangla and Hijri calendar date cells with rounded glass tiles, layered date labels, clear today/selected states and more readable event/holiday markers.
- Added a prominent selected-date summary card with a large date tile and refined month navigation.
- Set Saturday as the default first day of the week for new installs; the week-start preference remains configurable in Settings.
- Refined weekday labels, glass surfaces, settings panels and bottom navigation for a more consistent premium appearance.
- Updated the launcher icon to match the new graphite/lavender identity.
- Kept automatic in-app release checks, APK SHA-256 verification and the established signing identity for compatible in-place updates. Android will still ask the user to confirm installation.

## 1.5.0 — Refined experience, location and Ramadan 1448
- Reworked the visual palette with restrained graphite, sage and warm neutral tones; added consistent modern system typography and a gently animated app header.
- Refined the translucent bottom navigation and calendar surfaces; the welcome message now opens with “Assalamu Alaikum” on each app launch.
- Added optional device-location permission for coordinate-based prayer-time calculations. Cumilla remains the default and fallback when location is unavailable or denied.
- Added the 30-day Cumilla Sehri, Fajr and Iftar schedule for Ramadan 1448 (2027), with location-based calculated estimates when device coordinates are enabled.
- Improved the updater with a background-capable download-completion receiver and SHA-256 verification using the GitHub release asset digest before opening the installer.
- Restored the established signing key before builds and made the release workflow fail closed if that key is missing, preventing silent certificate rotation; a daily cache keepalive helps preserve it. Added a downloadable APK checksum file to releases.
- Kept personal events local and offline; disabled Android cloud backup for app-private data.
- **One-time v1.4.0 migration:** the previous CI run used a different generated debug certificate, so Android cannot install v1.5.0 over v1.4.0. Export the JSON events backup, uninstall v1.4.0, install v1.5.0, then restore the backup. The v1.5.0 signing identity is now restored from the established cache and kept warm daily for future in-place updates.

## 1.4.0 — Accurate calendars & smarter local tools
- Rebuilt the Bangla calendar around its own month grid using the revised Bangladesh month-length rules, including leap-year Falgun handling.
- Corrected the 2027 holiday entries for Jum'atul Bida and Eid-ul-Fitr.
- Added a configurable Hijri date adjustment from -2 to +2 days for local moon-sighting differences; Arabic-script labels remain disabled.
- Added local event editing, notes in the event list, and scheduled 9:00 AM event-day reminders that are restored after device reboot.
- Added versioned JSON backup export with backward-compatible restore, plus ICS calendar export.
- Added selectable Bangladesh prayer-time cities (Dhaka, Savar, Chattogram, Cumilla, Feni and Sylhet) and clarified that mosque timetables take precedence for Sehri/Iftar.
- Fixed Settings to follow the selected light/dark appearance and improved light-theme text contrast.
- Updated release workflow to derive the tag and APK filename from the Gradle version and run the unit-test task before packaging.

## 1.3.0 — Bangladesh holidays & modern experience
- Added Bangladesh government general and executive holidays for 2026 and 2027, with markers and selected-day highlights in English, Bangla and Hijri calendars.
- Replaced the settings popup with a dedicated full-screen settings experience and grouped modern controls.
- Added App Credits with clickable Mahmud Uday website and GitHub links.
- Added in-app update download progress and status tracking with Android installer hand-off.
- Preserved offline personal events, event backup/restore and automatic release checks.

## 1.2.0 — Premium calendar & updater
- Added English and Bangla Hijri date rendering (e.g. 2 Rajab 1448 AH / ২ রজব ১৪৪৮ হিজরি); removed Arabic-script calendar labels.
- Added an automatic release check on app launch with an update-available popup and release notes.
- Added DownloadManager APK download, unknown-app install permission hand-off, and automatic installer launch after download.
- Added richer Settings controls and dynamic page transitions.
- Added a persistent CI signing-key cache so subsequent releases can keep the same APK signing identity.
- Personal events remain local and offline.

## 1.1.0 — Four calendars & refreshed experience
- Added separate English, Bangla, Arabic and Ramadan navigation destinations.
- Replaced the standard bottom bar with a floating Liquid Glass-style navigation dock.
- Added a first-launch welcome intro and matching AIO Calendar launcher/notification icon.
- Added animated page transitions and Settings controls.

## 1.0.1 — Installable APK
- Release APK signed with automatically generated debug key.

## 1.0.0 — Initial release
- English month calendar with selectable dates and event markers.
- Bangladesh Bangla date display and device-provided Hijri date conversion.
- Local date-based events and notes with offline persistence.
- Ramadan / Islamic calendar information page.
- Online refresh for Chattogram prayer times and Bangladesh public-holiday availability.
- Manual refresh with cached offline display.
- No login, account, or upload of personal events.
