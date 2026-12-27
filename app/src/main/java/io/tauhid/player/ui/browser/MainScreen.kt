package io.tauhid.player.ui.browser

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.tauhid.player.presentation.Screen
import io.tauhid.player.ui.browser.folderlist.FolderListScreen
import io.tauhid.player.ui.browser.playlist.PlaylistScreen
import io.tauhid.player.ui.browser.recentlyplayed.RecentlyPlayedScreen
import io.tauhid.player.ui.glass.AuroraMoods
import io.tauhid.player.ui.glass.Fluid
import io.tauhid.player.ui.glass.GlassLayer
import io.tauhid.player.ui.glass.GlassTabItem
import io.tauhid.player.ui.glass.GlassTabs
import io.tauhid.player.ui.glass.LocalAuroraMoodState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

@Serializable
object MainScreen : Screen {
  private var persistentSelectedTab: Int = 0

  private val _isInSelectionMode = MutableStateFlow(false)
  val isInSelectionMode: StateFlow<Boolean> = _isInSelectionMode.asStateFlow()

  private val _shouldHideNavigationBar = MutableStateFlow(false)
  val shouldHideNavigationBar: StateFlow<Boolean> = _shouldHideNavigationBar.asStateFlow()

  private val _sharedVideoSelectionManager = MutableStateFlow<Any?>(null)
  val sharedVideoSelectionManager: StateFlow<Any?> = _sharedVideoSelectionManager.asStateFlow()

  private val _isPermissionDenied = MutableStateFlow(false)

  fun updateSelectionState(
    isInSelectionMode: Boolean,
    isOnlyVideosSelected: Boolean,
    selectionManager: Any?,
  ) {
    _isInSelectionMode.value = isInSelectionMode
    _sharedVideoSelectionManager.value = selectionManager
    _shouldHideNavigationBar.value = isInSelectionMode && isOnlyVideosSelected
  }

  fun updatePermissionState(isDenied: Boolean) {
    _isPermissionDenied.value = isDenied
  }

  fun getPermissionDeniedState(): Boolean = _isPermissionDenied.value

  fun updateBottomBarVisibility(shouldShow: Boolean) {
    _shouldHideNavigationBar.value = !shouldShow
  }

  @Composable
  @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
  override fun Content() {
    var selectedTab by remember {
      mutableIntStateOf(persistentSelectedTab)
    }

    val density = LocalDensity.current
    val hideNavigationBar by _shouldHideNavigationBar.collectAsState()
    val auroraMoodState = LocalAuroraMoodState.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fabBottomPadding = navBottomInset + 84.dp

    LaunchedEffect(selectedTab) {
      persistentSelectedTab = selectedTab
      auroraMoodState?.mood = when (selectedTab) {
        0 -> AuroraMoods.Home
        1 -> AuroraMoods.Recents
        else -> AuroraMoods.Playlists
      }
    }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val tabs = remember(primary, secondary, tertiary) {
      listOf(
        GlassTabItem("Home", Icons.Filled.Home, primary),
        GlassTabItem("Recents", Icons.Filled.History, tertiary),
        GlassTabItem("Playlists", Icons.AutoMirrored.Filled.PlaylistPlay, secondary),
      )
    }

    GlassLayer(
      modifier = Modifier.fillMaxSize(),
      content = {
        AnimatedContent(
          targetState = selectedTab,
          transitionSpec = {
            val slideDistance = with(density) { 40.dp.roundToPx() }
            if (targetState > initialState) {
              (slideInHorizontally(
                animationSpec = tween(durationMillis = 240, easing = Fluid.Ease),
                initialOffsetX = { slideDistance },
              ) + fadeIn(animationSpec = Fluid.fade())) togetherWith (
                slideOutHorizontally(
                  animationSpec = tween(durationMillis = 240, easing = Fluid.Ease),
                  targetOffsetX = { -slideDistance },
                ) + fadeOut(animationSpec = tween(durationMillis = 120, easing = Fluid.Soft))
              )
            } else {
              (slideInHorizontally(
                animationSpec = tween(durationMillis = 240, easing = Fluid.Ease),
                initialOffsetX = { -slideDistance },
              ) + fadeIn(animationSpec = Fluid.fade())) togetherWith (
                slideOutHorizontally(
                  animationSpec = tween(durationMillis = 240, easing = Fluid.Ease),
                  targetOffsetX = { slideDistance },
                ) + fadeOut(animationSpec = tween(durationMillis = 120, easing = Fluid.Soft))
              )
            }
          },
          label = "tab_animation",
        ) { targetTab ->
          CompositionLocalProvider(
            LocalNavigationBarHeight provides fabBottomPadding,
          ) {
            when (targetTab) {
              0 -> FolderListScreen.Content()
              1 -> RecentlyPlayedScreen.Content()
              2 -> PlaylistScreen.Content()
            }
          }
        }
      },
      above = {
        AnimatedVisibility(
          visible = !hideNavigationBar,
          modifier = Modifier.align(Alignment.BottomCenter),
          enter = slideInVertically(
            animationSpec = Fluid.rise(),
            initialOffsetY = { fullHeight -> fullHeight },
          ) + fadeIn(animationSpec = Fluid.fade()),
          exit = slideOutVertically(
            animationSpec = Fluid.dismiss(),
            targetOffsetY = { fullHeight -> fullHeight },
          ) + fadeOut(animationSpec = Fluid.fade()),
        ) {
          GlassTabs(
            tabs = tabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier
              .windowInsetsPadding(WindowInsets.navigationBars)
              .padding(horizontal = 24.dp, vertical = 12.dp)
              .widthIn(max = 360.dp)
              .fillMaxWidth(),
          )
        }
      },
    )
  }
}

val LocalNavigationBarHeight = compositionLocalOf { 0.dp }
