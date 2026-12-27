package io.tauhid.player

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideIn
import androidx.compose.animation.slideOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import io.tauhid.player.preferences.AppearancePreferences
import io.tauhid.player.preferences.preference.collectAsState
import io.tauhid.player.presentation.Screen
import io.tauhid.player.ui.browser.MainScreen
import io.tauhid.player.ui.glass.AuroraMoodState
import io.tauhid.player.ui.glass.AuroraMoods
import io.tauhid.player.ui.glass.AuroraWallpaper
import io.tauhid.player.ui.glass.Fluid
import io.tauhid.player.ui.glass.GlassStage
import io.tauhid.player.ui.glass.LocalAuroraMoodState
import io.tauhid.player.ui.theme.DarkMode
import io.tauhid.player.ui.theme.PlayerTheme
import io.tauhid.player.ui.utils.LocalBackStack
import io.tauhid.player.utils.permission.PermissionUtils
import org.koin.android.ext.android.inject

/**
 * Main entry point for the application
 */
class MainActivity : ComponentActivity() {
  private val appearancePreferences by inject<AppearancePreferences>()

  // Register the ActivityResultLauncher at class level
  private val mediaAccessLauncher = registerForActivityResult(
    ActivityResultContracts.StartIntentSenderForResult()
  ) { result ->
    PermissionUtils.handleMediaAccessResult(result.resultCode)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    
    PermissionUtils.setMediaAccessLauncher(mediaAccessLauncher)

    setContent {
      // Set up theme and edge-to-edge display
      val dark by appearancePreferences.darkMode.collectAsState()
      val isSystemInDarkTheme = isSystemInDarkTheme()
      val isDarkMode = dark == DarkMode.Dark || (dark == DarkMode.System && isSystemInDarkTheme)
      enableEdgeToEdge(
        SystemBarStyle.auto(
          lightScrim = Color.White.toArgb(),
          darkScrim = Color.Transparent.toArgb(),
        ) { isDarkMode },
      )

      PlayerTheme {
        val auroraMoodState = androidx.compose.runtime.remember { AuroraMoodState(AuroraMoods.Home) }
        CompositionLocalProvider(LocalAuroraMoodState provides auroraMoodState) {
          GlassStage(
            wallpaper = { AuroraWallpaper(mood = auroraMoodState.mood) },
            screens = { Navigator() },
          )
        }
      }
    }
  }

  override fun onDestroy() {
    try {
      super.onDestroy()
    } catch (e: Exception) {
      Log.e("MainActivity", "Error during onDestroy", e)
    }
  }

  /**
   * Navigator that handles screen transitions and provides shared states
   */
  @Composable
  fun Navigator() {
    val backstack = rememberNavBackStack(MainScreen)

    @Suppress("UNCHECKED_CAST")
    val typedBackstack = backstack as NavBackStack<Screen>

    // Provide both LocalBackStack and the LazyList/Grid states to all screens
    CompositionLocalProvider(
      LocalBackStack provides typedBackstack
    ) {
      NavDisplay(
        backStack = typedBackstack,
        onBack = { typedBackstack.removeLastOrNull() },
        entryProvider = { route -> NavEntry(route) { route.Content() } },
        popTransitionSpec = {
          (
            fadeIn(animationSpec = Fluid.fade()) +
              slideIn(animationSpec = Fluid.pop()) { IntOffset(-it.width / 3, 0) }
          ) togetherWith (
              fadeOut(animationSpec = Fluid.fade()) +
                slideOut(animationSpec = Fluid.pop()) { IntOffset(it.width / 2, 0) }
          )
        },
        transitionSpec = {
          (
            fadeIn(animationSpec = Fluid.fade()) +
              slideIn(animationSpec = Fluid.push()) { IntOffset(it.width / 2, 0) }
          ) togetherWith (
              fadeOut(animationSpec = Fluid.fade()) +
                slideOut(animationSpec = Fluid.push()) { IntOffset(-it.width / 3, 0) }
          )
        },
        predictivePopTransitionSpec = {
          (
            fadeIn(animationSpec = Fluid.fade()) +
              scaleIn(
                animationSpec = Fluid.pop(),
                initialScale = .92f,
                TransformOrigin(-1f, .5f),
              )
          ) togetherWith (
              fadeOut(animationSpec = Fluid.fade()) +
                scaleOut(
                  animationSpec = Fluid.pop(),
                  targetScale = .92f,
                  TransformOrigin(-1f, .5f),
                )
          )
        },
      )
    }
  }
}
