package `in`.wizhy.worldclock.widget

import android.content.Context
import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import `in`.wizhy.worldclock.MainActivity
import `in`.wizhy.worldclock.R

/**
 * Multi-city Home Screen Widget powered by Jetpack Glance.
 * Shows 2 to 4 selected world cities with local time, date, and day/night indicator.
 */
class MultiCityClockWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(
    setOf(COMPACT_SIZE, MEDIUM_SIZE, TALL_SIZE),
  )

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
    val deviceIs24Hour = DateFormat.is24HourFormat(context)
    val deviceIsDark =
      (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES

    val snapshot = WidgetDataRepository(context).loadRenderSnapshot(
      appWidgetId = appWidgetId,
      maxCities = MAX_CITIES,
      deviceIs24Hour = deviceIs24Hour,
      deviceIsDark = deviceIsDark,
    )

    val appTitle = context.getString(R.string.app_name)
    val emptyTitle = context.getString(R.string.widget_empty_title)
    val emptySubtitle = context.getString(R.string.widget_empty_subtitle)
    val refreshCd = context.getString(R.string.cd_refresh_widget)

    provideContent {
      MultiCityWidgetContent(
        snapshot = snapshot,
        appTitle = appTitle,
        emptyTitle = emptyTitle,
        emptySubtitle = emptySubtitle,
        refreshContentDescription = refreshCd,
      )
    }
  }

  companion object {
    const val MAX_CITIES = 4
    private val COMPACT_SIZE = DpSize(220.dp, 130.dp)
    private val MEDIUM_SIZE = DpSize(280.dp, 190.dp)
    private val TALL_SIZE = DpSize(320.dp, 260.dp)
  }
}

class RefreshMultiWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    MultiCityClockWidget().update(context, glanceId)
  }
}

@Composable
private fun MultiCityWidgetContent(
  snapshot: WidgetRenderSnapshot,
  appTitle: String,
  emptyTitle: String,
  emptySubtitle: String,
  refreshContentDescription: String,
) {
  val palette = widgetPalette(snapshot.isDarkTheme)
  val size = LocalSize.current
  val maxVisibleRows = when {
    size.height < 155.dp -> 2
    size.height < 210.dp -> 3
    else -> 4
  }

  Box(
    modifier = GlanceModifier
      .fillMaxSize()
      .background(ColorProvider(palette.surface))
      .cornerRadius(20.dp)
      .clickable(actionStartActivity<MainActivity>())
      .padding(14.dp),
  ) {
    if (snapshot.isEmpty) {
      Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = emptyTitle,
          style = TextStyle(
            color = ColorProvider(palette.primaryText),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
          ),
          maxLines = 2,
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
          text = emptySubtitle,
          style = TextStyle(
            color = ColorProvider(palette.accent),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
          ),
          maxLines = 1,
        )
      }
      return@Box
    }

    val visibleCities = snapshot.cities.take(maxVisibleRows)

    Column(modifier = GlanceModifier.fillMaxSize()) {
      // Header bar
      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = appTitle,
          style = TextStyle(
            color = ColorProvider(palette.secondaryText),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
          ),
          modifier = GlanceModifier.defaultWeight(),
          maxLines = 1,
        )
        Box(
          modifier = GlanceModifier
            .background(ColorProvider(palette.cardSurface))
            .cornerRadius(10.dp)
            .semantics { contentDescription = refreshContentDescription }
            .clickable(actionRunCallback<RefreshMultiWidgetAction>())
            .padding(horizontal = 6.dp, vertical = 2.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "↻",
            style = TextStyle(
              color = ColorProvider(palette.secondaryText),
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
          )
        }
      }

      Spacer(modifier = GlanceModifier.height(8.dp))

      visibleCities.forEachIndexed { index, city ->
        Row(
          modifier = GlanceModifier
            .fillMaxWidth()
            .background(ColorProvider(palette.cardSurface))
            .cornerRadius(12.dp)
            .padding(horizontal = 10.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Day / Night marker
          Box(
            modifier = GlanceModifier
              .background(ColorProvider(if (city.isDaytime) palette.dayBg else palette.nightBg))
              .cornerRadius(8.dp)
              .padding(horizontal = 5.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (city.isDaytime) "☀" else "☾",
              style = TextStyle(
                color = ColorProvider(if (city.isDaytime) palette.dayText else palette.nightText),
                fontSize = 11.sp,
              ),
              maxLines = 1,
            )
          }

          Spacer(modifier = GlanceModifier.width(8.dp))

          // City + Date
          Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
              text = city.city.name,
              style = TextStyle(
                color = ColorProvider(palette.primaryText),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              ),
              maxLines = 1,
            )
            Text(
              text = "${city.shortDate} · ${city.offsetSummary}",
              style = TextStyle(
                color = ColorProvider(palette.secondaryText),
                fontSize = 10.sp,
              ),
              maxLines = 1,
            )
          }

          Spacer(modifier = GlanceModifier.width(8.dp))

          // Right-aligned Time
          Row(verticalAlignment = Alignment.Bottom) {
            Text(
              text = city.timeDigits,
              style = TextStyle(
                color = ColorProvider(palette.primaryText),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
              ),
              maxLines = 1,
            )
            if (city.amPmMarker != null) {
              Spacer(modifier = GlanceModifier.width(2.dp))
              Text(
                text = city.amPmMarker,
                style = TextStyle(
                  color = ColorProvider(palette.accent),
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                ),
                modifier = GlanceModifier.padding(bottom = 2.dp),
                maxLines = 1,
              )
            }
          }
        }

        if (index < visibleCities.lastIndex) {
          Spacer(modifier = GlanceModifier.height(6.dp))
        }
      }
    }
  }
}
