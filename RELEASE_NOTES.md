# AIO CALENDAR v1.8.1

## Updater fix
- Fixed GitHub public release checks by sending a valid User-Agent header and the current GitHub REST API version header.
- Uses an explicit GET request to the latest-release endpoint.
- Rejects empty or incomplete release metadata and refuses to offer an APK if its SHA-256 digest is missing.
- APK SHA-256 verification remains mandatory before installation.

## Compatibility
This is a signed in-place update for existing AIO Calendar installations. Personal events, preferences, reminders and offline data remain on the device.
