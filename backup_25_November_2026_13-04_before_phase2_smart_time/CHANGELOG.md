# Phase 2 Backup Changelog (25 November 2026 13:04)

Backup created prior to implementing Phase 2 (Smart Time Information):
- Feature 6 (Time Difference Indicator): readable ahead/behind formatting (`10h 30m behind`, `3h 30m ahead`, `Same time`) using instant-based comparison + optional Reference City setting persisted in DataStore
- Feature 7 (Yesterday / Today / Tomorrow Indicator): consistent relative-day display on ClockCard based on local calendar date comparison against device or reference city
- Feature 10 (Business Hours Indicator): offline configurable business-hours engine (`BusinessHoursUtils.kt`) with global & per-city overrides, custom working days (including non-Sat/Sun weekends), overnight schedules, and `BusinessHoursDialog.kt`

Backed up original files:
- `strings.xml`
- `TimeZoneUtils.kt`
- `PreferencesRepository.kt`
- `WorldClockViewModel.kt`
- `ClockCard.kt`
- `HomeScreen.kt`
- `SettingsScreen.kt`
- `WorldClockApp.kt`
