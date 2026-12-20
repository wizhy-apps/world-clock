package `in`.wizhy.worldclock.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders a compact, memory-safe (160x160px) Meridian Horology analog clock dial bitmap
 * for Single City Glance AppWidgets when Analog style is chosen.
 */
object AnalogWidgetBitmapRenderer {

  private const val DEFAULT_SIZE_PX = 160

  fun renderDial(
    hour24: Int,
    minute: Int,
    isDarkTheme: Boolean,
    sizePx: Int = DEFAULT_SIZE_PX,
  ): Bitmap {
    val safeSize = sizePx.coerceIn(96, 220)
    val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val center = safeSize / 2f
    val radius = safeSize * 0.45f

    val faceColor = if (isDarkTheme) Color.parseColor("#163845") else Color.parseColor("#FDF5EE")
    val borderColor = if (isDarkTheme) Color.parseColor("#2A5869") else Color.parseColor("#D6C7BA")
    val majorTickColor = if (isDarkTheme) Color.parseColor("#FDECDD") else Color.parseColor("#184A5A")
    val minorTickColor = if (isDarkTheme) Color.parseColor("#6D8D99") else Color.parseColor("#8CA1A9")
    val hourHandColor = if (isDarkTheme) Color.parseColor("#FFFFFF") else Color.parseColor("#133642")
    val minuteHandColor = if (isDarkTheme) Color.parseColor("#F4A64A") else Color.parseColor("#E08B2B")

    val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = faceColor
    }
    canvas.drawCircle(center, center, radius, facePaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = safeSize * 0.022f
      color = borderColor
    }
    canvas.drawCircle(center, center, radius, borderPaint)

    val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeCap = Paint.Cap.ROUND
    }
    for (i in 0 until 12) {
      val angleRad = (i * 30.0 - 90.0) * PI / 180.0
      val isCardinal = i % 3 == 0
      val outer = radius * 0.87f
      val inner = radius * if (isCardinal) 0.72f else 0.78f
      tickPaint.color = if (isCardinal) majorTickColor else minorTickColor
      tickPaint.strokeWidth = safeSize * if (isCardinal) 0.024f else 0.014f
      canvas.drawLine(
        center + (cos(angleRad) * inner).toFloat(),
        center + (sin(angleRad) * inner).toFloat(),
        center + (cos(angleRad) * outer).toFloat(),
        center + (sin(angleRad) * outer).toFloat(),
        tickPaint,
      )
    }

    val normalizedHour = (hour24 % 12) + (minute / 60.0)
    val hourAngleRad = (normalizedHour * 30.0 - 90.0) * PI / 180.0
    val minuteAngleRad = (minute * 6.0 - 90.0) * PI / 180.0

    val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeCap = Paint.Cap.ROUND
      strokeWidth = safeSize * 0.042f
      color = hourHandColor
    }
    canvas.drawLine(
      center,
      center,
      center + (cos(hourAngleRad) * radius * 0.48f).toFloat(),
      center + (sin(hourAngleRad) * radius * 0.48f).toFloat(),
      hourPaint,
    )

    val minutePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeCap = Paint.Cap.ROUND
      strokeWidth = safeSize * 0.028f
      color = minuteHandColor
    }
    canvas.drawLine(
      center,
      center,
      center + (cos(minuteAngleRad) * radius * 0.70f).toFloat(),
      center + (sin(minuteAngleRad) * radius * 0.70f).toFloat(),
      minutePaint,
    )

    val hubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = minuteHandColor
    }
    canvas.drawCircle(center, center, safeSize * 0.042f, hubPaint)

    return bitmap
  }
}
