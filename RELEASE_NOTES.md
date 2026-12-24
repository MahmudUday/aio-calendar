# AIO CALENDAR v1.5.0

## IMPORTANT — one-time upgrade from v1.4.0
Android cannot install v1.5.0 over v1.4.0 because the earlier APK used a different temporary CI signing certificate.

1. Open v1.4.0 → Settings → Personal event backup → Export JSON backup.
2. Uninstall AIO Calendar v1.4.0.
3. Install the v1.5.0 APK from this release.
4. Open Settings → Personal event backup → Restore backup.

This preserves your saved personal events. App preferences will need to be selected again. Do not uninstall v1.4.0 before exporting the JSON backup.

## What's new
- Refined graphite, sage and warm-neutral design, modern typography, animated header and translucent navigation.
- Assalamu Alaikum welcome popup on app launch.
- Optional device location for local prayer calculations; Cumilla remains the default and fallback.
- Ramadan 1448 (2027) daily Sehri, Fajr and Iftar schedule for Cumilla, with location-based calculated estimates when GPS is enabled.
- More reliable updater with background download completion and SHA-256 APK verification.
- Personal events remain local and offline.

## Future updates
v1.5.0 is signed with the established cached signing identity. The release workflow restores this key before building and refuses to publish if it is missing; a daily keepalive workflow helps prevent cache expiry. Future updates can install in place while the signing cache remains available.
