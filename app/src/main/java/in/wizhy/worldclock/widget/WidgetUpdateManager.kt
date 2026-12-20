package `in`.wizhy.worldclock.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Coordinates event-driven Jetpack Glance widget refreshes whenever the user modifies saved
 * cities/preferences in the app or when system time/time-zone broadcasts are received.
 */
object WidgetUpdateManager {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  fun requestRefresh(context: Context) {
    val appContext = context.applicationContext
    scope.launch {
      refreshAllWidgets(appContext)
    }
  }

  suspend fun refreshAllWidgets(context: Context) {
    val appContext = context.applicationContext
    try {
      WorldClockWidget().updateAll(appContext)
    } catch (_: Exception) {
      // Safe no-op when no AppWidgetHost is active (e.g., Robolectric unit tests)
    }
    try {
      MultiCityClockWidget().updateAll(appContext)
    } catch (_: Exception) {
      // Safe no-op when no AppWidgetHost is active
    }
  }
}
