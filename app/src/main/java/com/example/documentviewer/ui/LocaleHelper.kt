package com.example.documentviewer.ui

import android.content.Context
import android.content.res.Configuration
import android.view.View
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.DialogWindowProvider
import com.example.documentviewer.data.AppLanguage
import java.util.Locale

private val initialSystemLocale: Locale = Locale.getDefault()

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.SYSTEM }

@Composable
fun LocalizedAppContainer(
  appLanguage: AppLanguage,
  content: @Composable (isArabic: Boolean) -> Unit
) {
  val baseContext = LocalContext.current
  val targetLocale = remember(appLanguage) {
    resolveTargetLocale(appLanguage)
  }
  val isArabic = targetLocale.language.equals("ar", ignoreCase = true)
  val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

  val localizedContext = remember(baseContext, targetLocale, appLanguage) {
    syncRuntimeLocale(baseContext, targetLocale)
    createLocalizedContext(baseContext, targetLocale)
  }
  val localizedConfig = remember(localizedContext) {
    Configuration(localizedContext.resources.configuration)
  }

  SideEffect {
    syncRuntimeLocale(baseContext, targetLocale)
  }

  CompositionLocalProvider(
    LocalAppLanguage provides appLanguage,
    LocalContext provides localizedContext,
    LocalConfiguration provides localizedConfig,
    LocalLayoutDirection provides layoutDirection
  ) {
    content(isArabic)
  }
}

/**
 * Material 3 ModalBottomSheet and Dialog open a new Window/AndroidComposeView whose
 * ProvideAndroidCompositionLocals overwrites LocalContext & LocalConfiguration back to the
 * Activity's raw configuration. Re-wrapping sheet/dialog content restores full app localization.
 */
@Composable
fun LocalizedModalContent(
  content: @Composable (isArabic: Boolean) -> Unit
) {
  val appLanguage = LocalAppLanguage.current
  val view = LocalView.current
  LocalizedAppContainer(appLanguage = appLanguage) { isArabic ->
    SideEffect {
      runCatching {
        val window = (view.parent as? DialogWindowProvider)?.window
        window?.decorView?.layoutDirection = if (isArabic) {
          View.LAYOUT_DIRECTION_RTL
        } else {
          View.LAYOUT_DIRECTION_LTR
        }
      }
    }
    content(isArabic)
  }
}

@Composable
fun LocalizedAlertDialog(
  onDismissRequest: () -> Unit,
  confirmButton: @Composable () -> Unit,
  dismissButton: (@Composable () -> Unit)? = null,
  title: (@Composable () -> Unit)? = null,
  text: (@Composable () -> Unit)? = null
) {
  AlertDialog(
    onDismissRequest = onDismissRequest,
    title = title?.let { slot ->
      { LocalizedModalContent { slot() } }
    },
    text = text?.let { slot ->
      { LocalizedModalContent { slot() } }
    },
    confirmButton = {
      LocalizedModalContent { confirmButton() }
    },
    dismissButton = dismissButton?.let { slot ->
      { LocalizedModalContent { slot() } }
    }
  )
}

fun resolveTargetLocale(appLanguage: AppLanguage): Locale {
  return when (appLanguage) {
    AppLanguage.ARABIC -> Locale("ar")
    AppLanguage.ENGLISH -> Locale.ENGLISH
    AppLanguage.SYSTEM -> initialSystemLocale
  }
}

@Suppress("DEPRECATION")
fun syncRuntimeLocale(context: Context, locale: Locale) {
  Locale.setDefault(locale)
  listOfNotNull(context, context.applicationContext).distinct().forEach { ctx ->
    runCatching {
      val res = ctx.resources
      val config = Configuration(res.configuration)
      config.setLocale(locale)
      config.setLayoutDirection(locale)
      res.updateConfiguration(config, res.displayMetrics)
    }
  }
}

fun createLocalizedContext(base: Context, locale: Locale): Context {
  val config = Configuration(base.resources.configuration)
  config.setLocale(locale)
  config.setLayoutDirection(locale)
  return base.createConfigurationContext(config)
}
