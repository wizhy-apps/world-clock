package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.example.data.CityRepository
import com.example.data.DataStorePreferencesRepository
import com.example.ui.WorldClockApp
import com.example.ui.WorldClockViewModel
import com.example.ui.WorldClockViewModelFactory
import com.example.widget.WidgetUpdateManager

class MainActivity : ComponentActivity() {

  private val viewModel: WorldClockViewModel by viewModels {
    WorldClockViewModelFactory(
      cityRepository = CityRepository(),
      preferencesRepository = DataStorePreferencesRepository(applicationContext),
      onWidgetDataChanged = { WidgetUpdateManager.requestRefresh(applicationContext) },
    )
  }

  private val systemTimeReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      when (intent?.action) {
        Intent.ACTION_TIME_TICK -> viewModel.refreshTime()
        Intent.ACTION_TIME_CHANGED,
        Intent.ACTION_TIMEZONE_CHANGED,
        -> {
          viewModel.refreshTime()
          WidgetUpdateManager.requestRefresh(applicationContext)
        }
      }
    }
  }

  private var isTimeReceiverRegistered = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      WorldClockApp(
        viewModel = viewModel,
        onDarkThemeResolved = { darkTheme ->
          val barStyle = if (darkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
          }
          enableEdgeToEdge(
            statusBarStyle = barStyle,
            navigationBarStyle = barStyle,
          )
        },
      )
    }
  }

  override fun onStart() {
    super.onStart()
    viewModel.refreshTime()
    WidgetUpdateManager.requestRefresh(applicationContext)
    if (!isTimeReceiverRegistered) {
      val filter = IntentFilter().apply {
        addAction(Intent.ACTION_TIME_TICK)
        addAction(Intent.ACTION_TIME_CHANGED)
        addAction(Intent.ACTION_TIMEZONE_CHANGED)
      }
      ContextCompat.registerReceiver(
        this,
        systemTimeReceiver,
        filter,
        ContextCompat.RECEIVER_NOT_EXPORTED,
      )
      isTimeReceiverRegistered = true
    }
  }

  override fun onStop() {
    if (isTimeReceiverRegistered) {
      unregisterReceiver(systemTimeReceiver)
      isTimeReceiverRegistered = false
    }
    super.onStop()
  }
}
