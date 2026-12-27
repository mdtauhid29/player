package io.tauhid.player.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/**
 * Provides the cumulative [Backdrop] below the current glass layer.
 */
val LocalBackdrop = staticCompositionLocalOf<Backdrop> { emptyBackdrop() }

/**
 * Tracks whether AMOLED pure-black mode is active.
 */
val LocalAmoledMode = staticCompositionLocalOf { false }

@Stable
class AuroraMoodState(initialMood: AuroraMood = AuroraMoods.Home) {
  var mood by mutableStateOf(initialMood)
}

/**
 * Provides the mutable [AuroraMoodState] so screens/tabs can shift the ambient aurora blooms.
 */
val LocalAuroraMoodState = staticCompositionLocalOf<AuroraMoodState?> { null }

internal class OverlayEntry(
  val key: Any,
  val animatesOut: Boolean,
  val content: @Composable BoxScope.() -> Unit,
) {
  var leaving by mutableStateOf(false)
}

class OverlayPresence internal constructor(
  private val host: GlassOverlayHost,
  private val entry: OverlayEntry,
) {
  val leaving: Boolean get() = entry.leaving

  fun done() {
    host.remove(entry)
  }
}

val LocalOverlayPresence = compositionLocalOf<OverlayPresence?> { null }

class GlassOverlayHost {
  internal val entries = mutableStateListOf<OverlayEntry>()
  var stillHolds by mutableIntStateOf(0)
    private set

  internal fun register(entry: OverlayEntry) {
    entries.removeAll { it.key == entry.key }
    entries.add(entry)
  }

  internal fun unregister(key: Any) {
    val entry = entries.firstOrNull { it.key == key } ?: return
    if (entry.animatesOut) {
      entry.leaving = true
    } else {
      entries.remove(entry)
    }
  }

  internal fun remove(entry: OverlayEntry) {
    entries.remove(entry)
  }
}

val LocalGlassOverlayHost = staticCompositionLocalOf<GlassOverlayHost?> { null }

/**
 * Renders [content] recorded into a [LayerBackdrop], combines it with [LocalBackdrop], and
 * passes the cumulative backdrop to [above] so floating chrome refracts both wallpaper and content.
 */
@Composable
fun GlassLayer(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
  above: @Composable BoxScope.() -> Unit,
) {
  val below = LocalBackdrop.current
  val layer = rememberLayerBackdrop()
  val combined = rememberCombinedBackdrop(below, layer)
  Box(modifier) {
    Box(Modifier.matchParentSize().layerBackdrop(layer), content = content)
    CompositionLocalProvider(LocalBackdrop provides combined) {
      Box(Modifier.matchParentSize(), content = above)
    }
  }
}

/**
 * Root stage stacking wallpaper -> screens -> floating chrome -> overlay portal.
 */
@Composable
fun GlassStage(
  wallpaper: @Composable BoxScope.() -> Unit,
  screens: @Composable BoxScope.() -> Unit,
  modifier: Modifier = Modifier,
  chrome: @Composable BoxScope.() -> Unit = {},
) {
  val providedHost = LocalGlassOverlayHost.current
  val host = providedHost ?: remember { GlassOverlayHost() }
  val wallLayer = rememberLayerBackdrop()
  val screensLayer = rememberLayerBackdrop()
  val chromeLayer = rememberLayerBackdrop()
  val underChrome = rememberCombinedBackdrop(wallLayer, screensLayer)
  val underOverlay = rememberCombinedBackdrop(underChrome, chromeLayer)

  CompositionLocalProvider(LocalGlassOverlayHost provides host) {
    Box(modifier.fillMaxSize()) {
      Box(
        Modifier
          .fillMaxSize()
          .graphicsLayer {
            compositingStrategy = if (host.entries.isEmpty() && host.stillHolds == 0) {
              CompositingStrategy.Auto
            } else {
              CompositingStrategy.Offscreen
            }
          },
      ) {
        Box(Modifier.fillMaxSize().layerBackdrop(wallLayer), content = wallpaper)
        CompositionLocalProvider(LocalBackdrop provides wallLayer) {
          Box(Modifier.fillMaxSize().layerBackdrop(screensLayer), content = screens)
        }
      }

      Box(
        Modifier
          .fillMaxSize()
          .graphicsLayer {
            compositingStrategy = if (host.entries.isEmpty()) {
              CompositingStrategy.Auto
            } else {
              CompositingStrategy.Offscreen
            }
          },
      ) {
        CompositionLocalProvider(LocalBackdrop provides underChrome) {
          Box(Modifier.fillMaxSize().layerBackdrop(chromeLayer), content = chrome)
        }
      }

      CompositionLocalProvider(LocalBackdrop provides underOverlay) {
        GlassOverlayLayer(host)
      }
    }
  }
}

@Composable
private fun GlassOverlayLayer(host: GlassOverlayHost) {
  Box(Modifier.fillMaxSize()) {
    host.entries.forEach { entry ->
      key(entry.key) {
        val presence = remember(entry) { OverlayPresence(host, entry) }
        CompositionLocalProvider(LocalOverlayPresence provides presence) {
          entry.content(this)
        }
        if (entry.leaving) {
          Box(
            Modifier
              .matchParentSize()
              .pointerInput(Unit) {
                awaitPointerEventScope {
                  while (true) {
                    awaitPointerEvent().changes.forEach { it.consume() }
                  }
                }
              },
          )
        }
      }
    }
  }
}

/**
 * Registers [content] inside the nearest [GlassOverlayHost] portal above all floating chrome.
 */
@Composable
fun GlassOverlay(
  animatesOut: Boolean = true,
  content: @Composable BoxScope.() -> Unit,
) {
  val host = LocalGlassOverlayHost.current ?: return
  val latest by rememberUpdatedState(content)
  val entryKey = remember { Any() }
  DisposableEffect(host, entryKey) {
    host.register(OverlayEntry(entryKey, animatesOut) { latest() })
    onDispose { host.unregister(entryKey) }
  }
}

@Composable
fun rememberOverlayAppear(
  enter: AnimationSpec<Float> = Fluid.rise(),
  exit: AnimationSpec<Float> = Fluid.dismiss(),
): Animatable<Float, AnimationVector1D> {
  val presence = LocalOverlayPresence.current
  val anim = remember { Animatable(0f) }
  val leaving = presence?.leaving == true
  LaunchedEffect(leaving) {
    if (!leaving) {
      anim.animateTo(1f, enter)
    } else {
      anim.animateTo(0f, exit)
      presence.done()
    }
  }
  return anim
}

@Composable
fun BoxScope.GlassScrim(
  appear: Animatable<Float, AnimationVector1D>,
  onDismiss: () -> Unit,
) {
  val isDark = isGlassDarkTheme()
  Box(
    Modifier
      .fillMaxSize()
      .graphicsLayer { alpha = appear.value.coerceIn(0f, 1f) }
      .background(Color.Black.copy(alpha = if (isDark) 0.44f else 0.24f))
      .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss),
  )
}
