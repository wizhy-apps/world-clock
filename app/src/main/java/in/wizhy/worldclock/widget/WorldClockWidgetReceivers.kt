package `in`.wizhy.worldclock.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Pure GlanceAppWidgetReceiver for the Single City World Clock widget.
 * Cleans up per-instance widget preferences when removed from the home screen.
 */
class WorldClockWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = WorldClockWidget()

  override fun onDeleted(context: Context, appWidgetIds: IntArray) {
    super.onDeleted(context, appWidgetIds)
    cleanupDeletedConfigs(context, appWidgetIds)
  }
}

/**
 * Pure GlanceAppWidgetReceiver for the Multi-City World Clock widget.
 * Cleans up per-instance widget preferences when removed from the home screen.
 */
class MultiCityClockWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = MultiCityClockWidget()

  override fun onDeleted(context: Context, appWidgetIds: IntArray) {
    super.onDeleted(context, appWidgetIds)
    cleanupDeletedConfigs(context, appWidgetIds)
  }
}

private val widgetReceiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

private fun cleanupDeletedConfigs(context: Context, appWidgetIds: IntArray) {
  if (appWidgetIds.isEmpty()) return
  val appContext = context.applicationContext
  widgetReceiverScope.launch {
    try {
      WidgetDataRepository(appContext).deleteWidgetConfigs(appWidgetIds)
    } catch (_: Exception) {
      // Best-effort cleanup
    }
  }
}

/**
 * Separate BroadcastReceiver for system time, time-zone, date, and package-replace events.
 * Kept distinct from GlanceAppWidgetReceiver so Glance's internal receiver lifecycle is untouched.
 */
class WorldClockTimeChangeReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    when (intent?.action) {
      Intent.ACTION_TIMEZONE_CHANGED,
      Intent.ACTION_TIME_CHANGED,
      Intent.ACTION_DATE_CHANGED,
      Intent.ACTION_MY_PACKAGE_REPLACED,
      -> {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        widgetReceiverScope.launch {
          try {
            WidgetUpdateManager.refreshAllWidgets(appContext)
          } finally {
            pendingResult.finish()
          }
        }
      }
    }
  }
}
