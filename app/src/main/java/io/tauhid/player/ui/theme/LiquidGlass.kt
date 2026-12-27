package io.tauhid.player.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import io.tauhid.player.ui.glass.ChromeCapsule
import io.tauhid.player.ui.glass.GlassCapsule
import io.tauhid.player.ui.glass.GlassRuntimeSettings
import io.tauhid.player.ui.glass.InteractiveHighlight
import io.tauhid.player.ui.glass.LocalBackdrop
import io.tauhid.player.ui.glass.glassCardShape
import io.tauhid.player.ui.glass.glassEffects
import io.tauhid.player.ui.glass.glassHighlight
import io.tauhid.player.ui.glass.glassPanelShape
import io.tauhid.player.ui.glass.glassRimBrush
import io.tauhid.player.ui.glass.glassSheetShape
import io.tauhid.player.ui.glass.glassSolidFallbackColor
import io.tauhid.player.ui.glass.glassTint
import io.tauhid.player.ui.glass.glassWashColor
import io.tauhid.player.ui.glass.isGlassDarkTheme
import io.tauhid.player.ui.glass.liquidPressTransform

/**
 * Provides the nearest ancestor [Backdrop] captured behind floating Liquid Glass chrome.
 * Mirrors [LocalBackdrop] for legacy callers.
 */
val LocalLiquidBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/**
 * Measured height (including status bar inset) of the floating top bar in a [LiquidScreenLayout].
 */
val LocalLiquidTopBarHeight = compositionLocalOf { 0.dp }

val LiquidCapsuleShape: Shape = ChromeCapsule
val LiquidCardCapsuleShape: Shape = GlassCapsule

fun liquidRoundedShape(radius: Dp): Shape = glassCardShape(radius)
fun liquidPanelShape(radius: Dp = 26.dp): Shape = glassPanelShape(radius)
fun liquidSheetShape(topRadius: Dp = 28.dp): Shape = glassSheetShape(topRadius)

@Composable
fun isDarkSurface(): Boolean = isGlassDarkTheme()

@Composable
fun liquidGlassTintColor(): Color = glassWashColor()

@Composable
fun liquidGlassFallbackColor(): Color = glassSolidFallbackColor()

@Composable
fun liquidGlassBorderColor(): Color =
  if (isGlassDarkTheme()) {
    Color.White.copy(alpha = 0.22f)
  } else {
    Color.White.copy(alpha = 0.72f)
  }

@Composable
fun liquidGlassCardColor(isSelected: Boolean = false): Color =
  when {
    GlassRuntimeSettings.reduceTransparency ->
      if (isSelected) MaterialTheme.colorScheme.primaryContainer else glassSolidFallbackColor()
    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = if (isGlassDarkTheme()) 0.28f else 0.18f)
    else -> glassWashColor(isCard = true).glassTint(GlassRuntimeSettings.style)
  }

@Composable
fun liquidGlassCardBorderColor(isSelected: Boolean = false): Color =
  when {
    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.60f)
    isGlassDarkTheme() -> Color.White.copy(alpha = 0.12f)
    else -> Color.White.copy(alpha = 0.65f)
  }

/**
 * Dark smoky translucent glass fill for controls floating over [MPVView] SurfaceView.
 */
@Composable
fun playerLiquidGlassColor(
  hideBackground: Boolean = false,
  alpha: Float = 0.34f,
): Color =
  if (hideBackground) {
    Color.Transparent
  } else {
    Color(0xFF0E121D).copy(alpha = alpha)
  }

/**
 * Crisp vertical specular catchlight rim for controls floating over video.
 */
@Composable
fun playerLiquidGlassBorder(hideBackground: Boolean = false): BorderStroke? =
  if (hideBackground) {
    null
  } else {
    BorderStroke(
      width = 0.9.dp,
      brush = Brush.verticalGradient(
        colors = listOf(
          Color.White.copy(alpha = 0.38f),
          Color.White.copy(alpha = 0.10f),
          Color.White.copy(alpha = 0.22f),
        ),
      ),
    )
  }

/**
 * High-contrast light foreground color used across smoky dark glass player HUD surfaces regardless
 * of whether the app theme is Light or Dark.
 */
fun playerHudContentColor(): Color = controlColor

/**
 * Adds interactive liquid glass press swell, directional lean, release wobble, and touch glow
 * to player HUD controls floating over [MPVView] SurfaceView.
 */
@Composable
fun Modifier.playerLiquidPress(
  shape: Shape = CircleShape,
  hideBackground: Boolean = false,
  enabled: Boolean = true,
): Modifier {
  if (!enabled) return clip(shape)
  val scope = rememberCoroutineScope()
  val highlight = remember(scope) { InteractiveHighlight(scope) }
  return this
    .graphicsLayer { liquidPressTransform(highlight) }
    .clip(shape)
    .then(if (!hideBackground) highlight.modifier else Modifier)
    .then(highlight.gestureModifier)
}

/**
 * Applies Kyant0's Liquid Glass effect tuned via [GlassRuntimeSettings.style], falling back cleanly
 * when [backdrop] is unavailable (e.g. Compose previews or SurfaceView overlays).
 */
fun Modifier.liquidGlass(
  backdrop: Backdrop?,
  shape: () -> Shape = { LiquidCapsuleShape },
  surfaceColor: Color,
  fallbackColor: Color = surfaceColor,
  borderColor: Color = Color.White.copy(alpha = 0.26f),
  blurRadius: Dp = 6.dp,
  refractionHeight: Dp = 14.dp,
  refractionAmount: Dp = 22.dp,
  hasShadow: Boolean = false,
): Modifier {
  val style = GlassRuntimeSettings.style
  if (backdrop == null || backdrop == emptyBackdrop() || GlassRuntimeSettings.reduceTransparency) {
    val resolvedShape = shape()
    return this
      .clip(resolvedShape)
      .background(fallbackColor, resolvedShape)
      .border(0.85.dp, borderColor, resolvedShape)
  }

  return this.drawBackdrop(
    backdrop = backdrop,
    shape = shape,
    effects = {
      glassEffects(
        style = style,
        blurPx = blurRadius.toPx(),
        refractionHeightPx = refractionHeight.toPx(),
        refractionAmountPx = refractionAmount.toPx(),
      )
    },
    highlight = { glassHighlight(style) },
    shadow = null,
    onDrawSurface = {
      drawRect(surfaceColor.glassTint(style))
    },
  )
}

/**
 * Convenience container with Liquid Glass background and updated [LocalContentColor].
 */
@Composable
fun LiquidGlassSurface(
  modifier: Modifier = Modifier,
  backdrop: Backdrop? = LocalLiquidBackdrop.current ?: LocalBackdrop.current,
  shape: () -> Shape = { LiquidCapsuleShape },
  surfaceColor: Color = liquidGlassTintColor(),
  fallbackColor: Color = liquidGlassFallbackColor(),
  borderColor: Color = liquidGlassBorderColor(),
  contentColor: Color = MaterialTheme.colorScheme.onSurface,
  blurRadius: Dp = 6.dp,
  refractionHeight: Dp = 14.dp,
  refractionAmount: Dp = 22.dp,
  hasShadow: Boolean = false,
  contentAlignment: Alignment = Alignment.Center,
  content: @Composable BoxScope.() -> Unit,
) {
  CompositionLocalProvider(LocalContentColor provides contentColor) {
    Box(
      modifier = modifier
        .liquidGlass(
          backdrop = backdrop,
          shape = shape,
          surfaceColor = surfaceColor,
          fallbackColor = fallbackColor,
          borderColor = borderColor,
          blurRadius = blurRadius,
          refractionHeight = refractionHeight,
          refractionAmount = refractionAmount,
          hasShadow = hasShadow,
        )
        .then(
          if (GlassRuntimeSettings.reduceTransparency) {
            Modifier.border(0.85.dp, glassRimBrush(), shape())
          } else {
            Modifier
          },
        ),
      contentAlignment = contentAlignment,
      content = content,
    )
  }
}

/**
 * Screen-level glass container that records scrollable [content] into a [LayerBackdrop], combines it
 * with the root [LocalBackdrop] (Aurora wallpaper), and floats [topBar], [floatingActionButton],
 * and [bottomOverlay] on top as true refractive Liquid Glass chrome.
 */
@Composable
fun LiquidScreenLayout(
  topBar: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  floatingActionButton: @Composable () -> Unit = {},
  bottomOverlay: @Composable () -> Unit = {},
  content: @Composable (topBarPadding: Dp) -> Unit,
) {
  val parentBackdrop = LocalBackdrop.current
  val screenBackdrop = rememberLayerBackdrop()
  val combinedBackdrop = rememberCombinedBackdrop(parentBackdrop, screenBackdrop)
  val density = LocalDensity.current
  var topBarHeightPx by remember { mutableIntStateOf(0) }
  val topBarPadding = with(density) { topBarHeightPx.toDp() }

  Box(modifier = modifier.fillMaxSize()) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .layerBackdrop(screenBackdrop),
    ) {
      CompositionLocalProvider(LocalLiquidTopBarHeight provides topBarPadding) {
        content(topBarPadding)
      }
    }

    CompositionLocalProvider(
      LocalBackdrop provides combinedBackdrop,
      LocalLiquidBackdrop provides combinedBackdrop,
    ) {
      Box(
        modifier = Modifier
          .align(Alignment.TopCenter)
          .onSizeChanged { topBarHeightPx = it.height },
      ) {
        topBar()
      }

      Box(
        modifier = Modifier.align(Alignment.BottomEnd),
      ) {
        floatingActionButton()
      }

      Box(
        modifier = Modifier.align(Alignment.BottomCenter),
      ) {
        bottomOverlay()
      }
    }
  }
}
