package `in`.wizhy.worldclock.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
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
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import `in`.wizhy.worldclock.MainActivity
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.data.ClockStylePreference

/**
 * Single-city Home Screen Widget powered by Jetpack Glance.
 * Displays local time (Digital or Analog), city/country, date, UTC offset, and day/night indicator.
 */
class WorldClockWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(
    setOf(COMPACT_SIZE, MEDIUM_SIZE, LARGE_SIZE),
  )

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
    val deviceIs24Hour = DateFormat.is24HourFormat(context)
    val deviceIsDark =
      (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES

    val snapshot = WidgetDataRepository(context).loadRenderSnapshot(
      appWidgetId = appWidgetId,
      maxCities = 1,
      deviceIs24Hour = deviceIs24Hour,
      deviceIsDark = deviceIsDark,
    )

    val primaryCity = snapshot.cities.firstOrNull()
    val analogDialBitmap: Bitmap? = if (
      primaryCity != null && snapshot.clockStyle == ClockStylePreference.ANALOG
    ) {
      AnalogWidgetBitmapRenderer.renderDial(
        hour24 = primaryCity.hour24,
        minute = primaryCity.minute,
        isDarkTheme = snapshot.isDarkTheme,
      )
    } else {
      null
    }

    val emptyTitle = context.getString(R.string.widget_empty_title)
    val emptySubtitle = context.getString(R.string.widget_empty_subtitle)
    val refreshCd = context.getString(R.string.cd_refresh_widget)
    val dayLabel = context.getString(R.string.label_day)
    val nightLabel = context.getString(R.string.label_night)

    provideContent {
      SingleCityWidgetContent(
        snapshot = snapshot,
        analogDialBitmap = analogDialBitmap,
        emptyTitle = emptyTitle,
        emptySubtitle = emptySubtitle,
        refreshContentDescription = refreshCd,
        dayLabel = dayLabel,
        nightLabel = nightLabel,
      )
    }
  }

  companion object {
    private val COMPACT_SIZE = DpSize(140.dp, 110.dp)
    private val MEDIUM_SIZE = DpSize(210.dp, 130.dp)
    private val LARGE_SIZE = DpSize(280.dp, 180.dp)
  }
}

class RefreshSingleWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    WorldClockWidget().update(context, glanceId)
  }
}

internal data class WidgetPalette(
  val surface: Color,
  val cardSurface: Color,
  val primaryText: Color,
  val secondaryText: Color,
  val accent: Color,
  val dayBg: Color,
  val dayText: Color,
  val nightBg: Color,
  val nightText: Color,
  val divider: Color,
)

internal fun widgetPalette(isDark: Boolean): WidgetPalette = if (isDark) {
  WidgetPalette(
    surface = Color(0xFF0E252E),
    cardSurface = Color(0xFF163845),
    primaryText = Color(0xFFF7FAFB),
    secondaryText = Color(0xFF9AB4BF),
    accent = Color(0xFFF4A64A),
    dayBg = Color(0xFF362614),
    dayText = Color(0xFFF4A64A),
    nightBg = Color(0xFF184A5A),
    nightText = Color(0xFFFDECDD),
    divider = Color(0xFF244957),
  )
} else {
  WidgetPalette(
    surface = Color(0xFFF5F7F8),
    cardSurface = Color(0xFFFFFFFF),
    primaryText = Color(0xFF133642),
    secondaryText = Color(0xFF5D727B),
    accent = Color(0xFF184A5A),
    dayBg = Color(0xFFFDECDD),
    dayText = Color(0xFFB86612),
    nightBg = Color(0xFFDDECEF),
    nightText = Color(0xFF184A5A),
    divider = Color(0xFFE3EAEB),
  )
}

@Composable
private fun SingleCityWidgetContent(
  snapshot: WidgetRenderSnapshot,
  analogDialBitmap: Bitmap?,
  emptyTitle: String,
  emptySubtitle: String,
  refreshContentDescription: String,
  dayLabel: String,
  nightLabel: String,
) {
  val palette = widgetPalette(snapshot.isDarkTheme)
  val size = LocalSize.current
  val isCompact = size.width < 190.dp || size.height < 120.dp

  Box(
    modifier = GlanceModifier
      .fillMaxSize()
      .background(ColorProvider(palette.surface))
      .cornerRadius(20.dp)
      .clickable(actionStartActivity<MainActivity>())
      .padding(if (isCompact) 12.dp else 16.dp),
  ) {
    val city = snapshot.cities.firstOrNull()
    if (city == null) {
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

    Column(
      modifier = GlanceModifier.fillMaxSize(),
      verticalAlignment = Alignment.Top,
    ) {
      // Top Header: City name + Day/Night pill + Refresh button
      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
          Text(
            text = city.city.name,
            style = TextStyle(
              color = ColorProvider(palette.primaryText),
              fontSize = if (isCompact) 14.sp else 16.sp,
              fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
          )
          if (!isCompact && city.city.country.isNotBlank()) {
            Text(
              text = city.city.country,
              style = TextStyle(
                color = ColorProvider(palette.secondaryText),
                fontSize = 11.sp,
              ),
              maxLines = 1,
            )
          }
        }

        // Day / Night badge
        Box(
          modifier = GlanceModifier
            .background(ColorProvider(if (city.isDaytime) palette.dayBg else palette.nightBg))
            .cornerRadius(10.dp)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        ) {
          Text(
            text = if (city.isDaytime) "☀ $dayLabel" else "☾ $nightLabel",
            style = TextStyle(
              color = ColorProvider(if (city.isDaytime) palette.dayText else palette.nightText),
              fontSize = 10.sp,
              fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
          )
        }

        Spacer(modifier = GlanceModifier.width(6.dp))

        // Refresh tap target
        Box(
          modifier = GlanceModifier
            .background(ColorProvider(palette.cardSurface))
            .cornerRadius(10.dp)
            .semantics { contentDescription = refreshContentDescription }
            .clickable(actionRunCallback<RefreshSingleWidgetAction>())
            .padding(horizontal = 6.dp, vertical = 2.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "↻",
            style = TextStyle(
              color = ColorProvider(palette.secondaryText),
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
          )
        }
      }

      Spacer(modifier = GlanceModifier.defaultWeight())

      // Center Time Display (Digital or Analog)
      if (analogDialBitmap != null) {
        Row(
          modifier = GlanceModifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Image(
            provider = ImageProvider(analogDialBitmap),
            contentDescription = "${city.city.name} ${city.fullFormattedTime}",
            modifier = GlanceModifier.size(if (isCompact) 54.dp else 68.dp),
          )
          Spacer(modifier = GlanceModifier.width(10.dp))
          Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
              text = city.fullFormattedTime,
              style = TextStyle(
                color = ColorProvider(palette.primaryText),
                fontSize = if (isCompact) 16.sp else 20.sp,
                fontWeight = FontWeight.Bold,
              ),
              maxLines = 1,
            )
            Text(
              text = city.shortDate,
              style = TextStyle(
                color = ColorProvider(palette.secondaryText),
                fontSize = 11.sp,
              ),
              maxLines = 1,
            )
            Text(
              text = city.offsetSummary,
              style = TextStyle(
                color = ColorProvider(palette.accent),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
              ),
              maxLines = 1,
            )
          }
        }
      } else {
        Row(
          verticalAlignment = Alignment.Bottom,
          modifier = GlanceModifier.fillMaxWidth(),
        ) {
          Text(
            text = city.timeDigits,
            style = TextStyle(
              color = ColorProvider(palette.primaryText),
              fontSize = if (isCompact) 28.sp else 36.sp,
              fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
          )
          if (city.amPmMarker != null) {
            Spacer(modifier = GlanceModifier.width(4.dp))
            Text(
              text = city.amPmMarker,
              style = TextStyle(
                color = ColorProvider(palette.accent),
                fontSize = if (isCompact) 12.sp else 14.sp,
                fontWeight = FontWeight.Bold,
              ),
              modifier = GlanceModifier.padding(bottom = 4.dp),
              maxLines = 1,
            )
          }
        }

        Spacer(modifier = GlanceModifier.height(4.dp))

        Row(
          modifier = GlanceModifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = city.shortDate,
            style = TextStyle(
              color = ColorProvider(palette.secondaryText),
              fontSize = 11.sp,
            ),
            modifier = GlanceModifier.defaultWeight(),
            maxLines = 1,
          )
          Text(
            text = city.offsetSummary,
            style = TextStyle(
              color = ColorProvider(palette.accent),
              fontSize = 10.sp,
              fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
          )
        }
      }
    }
  }
}
