# Changelog — World Clock App

All notable changes to **World Clock App** are documented chronologically below.

---

## [Dead-Code Removal & Optimization — Phase 3] — 2026-12-23
- Removed 16 unused imports across 9 Kotlin files (`ConverterScreen.kt`, `HomeScreen.kt`, `MeetingPlannerScreen.kt`, `ClockCard.kt`, `ConverterComponents.kt`, `LocalTimeCard.kt`, `SolarAndBadgeComponents.kt`, `WorldDaylightMapCard.kt`, `WidgetDataRepository.kt`), plus 3 `DateTimeFormatter` imports made redundant by formatter caching.
- Removed 7 unused `<color>` entries from `app/src/main/res/values/colors.xml` and 5 unused `<string>` entries (`cd_edit_cities`, `cd_done_editing`, `label_same_time`, `meeting_planner_subtitle`, `converter_subtitle`) from `app/src/main/res/values/strings.xml`.
- Converted `drawable/ic_world_clock_teal_amber_1795766369189.jpg` and all 10 `mipmap-*/ic_launcher*.png` icons to WebP (`quality=90`, `method=6`, RGBA alpha preserved on round icons): **685.52 KB → 80.94 KB** (**604.58 KB saved / −88.2%**).
- Removed unused `secrets` and `google-services` Gradle plugins/blocks from root `build.gradle.kts` and `app/build.gradle.kts`; enabled `isMinifyEnabled = true` and `isShrinkResources = true` on `release` (preserving Glance `ActionCallback` ProGuard rule and `signingConfigs`); added `localeFilters += listOf("en")` and `/META-INF/{AL2.0,LGPL2.1}` packaging excludes.
- Cached all 20 `DateTimeFormatter.ofPattern(...)` sites via thread-safe `TimeZoneUtils.cachedFormatter` (`ConcurrentHashMap`), memoized `TimeZoneUtils.getAvailableCanonicalZoneIds()` with `by lazy`, bucketed `WorldDaylightMapCard` `remember` keys to epoch-minute (`instant.epochSecond / 60L`), and reused a single shared `CoroutineScope` in `WorldClockWidgetReceivers.kt`.
- Updated `.gitignore` to exclude `backup_*/`, `*.bak`, and `*.zip` (alongside existing `Archive/`).
- Backups saved locally in `Archive/dead_code_opt_backup_20261223/` (gitignored).

---

## [Package Rename & Clean Rules] — 2026-12-20
- Renamed `applicationId` and `namespace`/sources from `com.aistudio.worldclock.mzvqkx` / `com.example` → `in.wizhy.worldclock` (55 Kotlin files + 2 widget XMLs + `app/build.gradle.kts`, escaped `` `in` `` keyword in Kotlin).
- Backup saved locally in `Archive/pkg_rename_backup_20261220/` (gitignored; never pushed).
- Synced `.agents/rules/PROJECT_COMMON_RULES.md` (`v1.2`).

---

## [Rules Standardization] — 2026-12-20
- Added standardized root `PROJECT_LANDSCAPE.md` and `CHANGELOG.md`.
- Synced `.agents/rules/PROJECT_COMMON_RULES.md` (`v1.0`) from `4. Apps/PROJECT_COMMON_RULES.md`.
- Cloned from `https://github.com/wizhy-apps/world-clock` (base commit `c9c855b5`).
