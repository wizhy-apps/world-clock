# Phase 5 Backup — Copy/Share City Time (Feature 11) & Android Home Screen Widget (Feature 12)

Date: 25 November 2026, 13:30
Scope: Backup of existing files prior to implementing Phase 5 (Copy/Share city time actions and Jetpack Glance Home Screen Widgets).

## Files backed up (existing files to be modified)
- `gradle/libs.versions.toml`
- `app/build.gradle.kts`
- `app/proguard-rules.pro`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/example/util/TimeZoneUtils.kt`
- `app/src/main/java/com/example/ui/components/ClockCard.kt`
- `app/src/main/java/com/example/ui/HomeScreen.kt`
- `app/src/main/java/com/example/ui/WorldClockViewModel.kt`
- `app/src/main/java/com/example/MainActivity.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/test/java/com/example/TimeZoneUtilsTest.kt`
- `app/src/test/java/com/example/WorldClockRobolectricTest.kt`

## Planned new files
- `app/src/main/java/com/example/widget/WidgetDataRepository.kt`
- `app/src/main/java/com/example/widget/AnalogWidgetBitmapRenderer.kt`
- `app/src/main/java/com/example/widget/WorldClockWidget.kt`
- `app/src/main/java/com/example/widget/MultiCityClockWidget.kt`
- `app/src/main/java/com/example/widget/WorldClockWidgetReceivers.kt`
- `app/src/main/java/com/example/widget/WorldClockWidgetConfigActivity.kt`
- `app/src/main/java/com/example/widget/WidgetUpdateManager.kt`
- `app/src/main/res/xml/world_clock_single_widget_info.xml`
- `app/src/main/res/xml/world_clock_multi_widget_info.xml`
- `app/src/test/java/com/example/WidgetDataRepositoryTest.kt`
