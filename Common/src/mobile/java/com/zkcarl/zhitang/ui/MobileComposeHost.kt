package com.zkcarl.zhitang.ui

import android.content.Context
import android.view.View
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.zkcarl.zhitang.ui.theme.AppStyle

/**
 * Mobile Compose entry point (plan P1/Q1, category R). Registered from the
 * mobile `Specific.registerBridges`; MainActivity calls it through [ComposeHost]
 * instead of resolving `ComposeHostKt` by name.
 */
object MobileComposeHost : ComposeHost {
    override fun setComposeContent(activity: AppCompatActivity, legacyView: View?) {
        // Hide the native legacy view (histogram/nanovg) to prevent double-rendering,
        // GPU overdraw, and visual glitches (bleeding through navbar).
        legacyView?.visibility = View.GONE
        activity.window.decorView.optOutOfForceDark()

        // Starts reading the saved sensor drawings off the main thread before the first frame.
        com.zkcarl.zhitang.ui.components.SensorImages.attach(activity.applicationContext)
        activity.setContent {
            val prefs = activity.getSharedPreferences(activity.packageName + "_preferences", Context.MODE_PRIVATE)
            val savedTheme = prefs.getString("theme_mode", "DARK") ?: "DARK"
            var themeMode by remember { mutableStateOf(ThemeMode.valueOf(savedTheme)) }
            val savedStyle = prefs.getString("app_style", AppStyle.V3.name)
            var appStyle by remember {
                mutableStateOf(
                    when (savedStyle) {
                        AppStyle.MD.name -> AppStyle.MD
                        AppStyle.APPLE.name -> AppStyle.APPLE
                        AppStyle.LIQUID.name -> AppStyle.LIQUID
                        else -> AppStyle.V3
                    }
                )
            }
            LaunchedEffect(prefs) {
                if (prefs.getString("app_style", null) != appStyle.name) {
                    prefs.edit().putString("app_style", appStyle.name).apply()
                }
            }

            ZhitangTheme(themeMode = themeMode, appStyle = appStyle) {
                MainApp(
                    themeMode = themeMode,
                    onThemeChanged = { newMode ->
                        themeMode = newMode
                        prefs.edit().putString("theme_mode", newMode.name).apply()
                    },
                    appStyle = appStyle,
                    onAppStyleChanged = { newStyle ->
                        val resolved = when (newStyle) {
                            AppStyle.MD -> AppStyle.MD
                            AppStyle.APPLE -> AppStyle.APPLE
                            AppStyle.LIQUID -> AppStyle.LIQUID
                            else -> AppStyle.V3
                        }
                        appStyle = resolved
                        prefs.edit().putString("app_style", resolved.name).apply()
                    },
                )
            }
        }
    }
}
