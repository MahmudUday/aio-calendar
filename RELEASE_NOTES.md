# AIO CALENDAR v1.8.0

## What's fixed
- Removed unwanted background shades from calendar date cells, especially in Light Mode.
- Restored the clean earlier calendar date display: square grid spacing with simple circular date cells, no per-cell shadow or extra companion-date text; selected date remains highlighted and today is indicated with a subtle outline.
- Added a dedicated Today companion-date strip below all three calendars:
  - English calendar: today's Bangla + Hijri dates.
  - Bangla calendar: today's English + Hijri dates.
  - Hijri calendar: today's English + Bangla dates.
- The Today strip always reflects the actual current date, not the selected calendar date. Hijri adjustment affects only the Hijri date.

## Compatibility
Existing calendar preferences, personal events, reminders and offline data remain intact. The public updater continues to verify the APK SHA-256 before Android installer hand-off. CI must verify the established signing certificate before publishing.
