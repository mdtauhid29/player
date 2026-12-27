package io.tauhid.player.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector4D
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.lerp
import kotlinx.coroutines.launch

/**
 * Defines normalized positions and radius for the 5 soft radial blooms on an [AuroraWallpaper].
 */
data class AuroraMood(
  val blobs: List<Offset>,
  val radius: Float = 0.64f,
)

object AuroraMoods {
  val Home = AuroraMood(
    blobs = listOf(
      Offset(0.06f, 0.36f),
      Offset(0.94f, 0.48f),
      Offset(0.90f, 0.08f),
      Offset(0.32f, 1.04f),
      Offset(0.16f, -0.04f),
    ),
    radius = 0.66f,
  )

  val Recents = AuroraMood(
    blobs = listOf(
      Offset(0.12f, 0.28f),
      Offset(0.88f, 0.72f),
      Offset(0.84f, 0.04f),
      Offset(0.24f, 1.04f),
      Offset(0.58f, -0.06f),
    ),
    radius = 0.62f,
  )

  val Playlists = AuroraMood(
    blobs = listOf(
      Offset(0.90f, 0.25f),
      Offset(0.10f, 0.65f),
      Offset(0.02f, 0.08f),
      Offset(0.78f, 1.04f),
      Offset(0.45f, -0.08f),
    ),
    radius = 0.64f,
  )

  val Details = AuroraMood(
    blobs = listOf(
      Offset(0.05f, 0.80f),
      Offset(0.65f, 0.30f),
      Offset(0.95f, 0.16f),
      Offset(0.40f, 1.08f),
      Offset(0.12f, 0.02f),
    ),
    radius = 0.66f,
  )

  val Settings = AuroraMood(
    blobs = listOf(
      Offset(0.15f, 0.15f),
      Offset(0.94f, 0.84f),
      Offset(0.98f, 0.28f),
      Offset(0.10f, 1.00f),
      Offset(0.58f, 0.00f),
    ),
    radius = 0.58f,
  )
}

private val OffsetPairConverter = TwoWayConverter<Pair<Offset, Offset>, AnimationVector4D>(
  convertToVector = { (a, b) -> AnimationVector4D(a.x, a.y, b.x, b.y) },
  convertFromVector = { v -> Offset(v.v1, v.v2) to Offset(v.v3, v.v4) },
)

/**
 * Multi-bloom atmospheric backdrop painted into a 1/8th-scale cached bitmap for smooth 60/120Hz framing.
 * Respects AMOLED pure-black mode and falls back to solid background when [GlassRuntimeSettings.auroraEnabled] is false.
 */
@Composable
fun AuroraWallpaper(
  mood: AuroraMood = AuroraMoods.Home,
  modifier: Modifier = Modifier,
) {
  val isDark = isGlassDarkTheme()
  val isAmoled = LocalAmoledMode.current

  if (isAmoled && isDark) {
    Spacer(modifier.fillMaxSize().background(Color.Black))
    return
  }

  if (!GlassRuntimeSettings.auroraEnabled) {
    Spacer(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
    return
  }

  val colorScheme = MaterialTheme.colorScheme
  val wallColors = remember(isDark, colorScheme.background, colorScheme.primary, colorScheme.secondary) {
    if (isDark) {
      listOf(
        lerp(Color(0xFF0A0B1E), colorScheme.background, 0.35f),
        lerp(Color(0xFF14123A), colorScheme.primaryContainer, 0.18f),
        lerp(Color(0xFF0B1030), colorScheme.background, 0.35f),
      )
    } else {
      listOf(
        lerp(Color(0xFFA6BFE4), colorScheme.primaryContainer, 0.22f),
        lerp(Color(0xFFBACAE9), colorScheme.secondaryContainer, 0.25f),
        lerp(Color(0xFFAFBEE4), colorScheme.background, 0.22f),
      )
    }
  }

  val bloomsSpec = remember(isDark, colorScheme.primary, colorScheme.secondary, colorScheme.tertiary) {
    if (isDark) {
      listOf(
        lerp(Color(0xFF1E6FD9), colorScheme.primary, 0.30f) to 0.44f,
        lerp(Color(0xFF7C3AED), colorScheme.tertiary, 0.28f) to 0.48f,
        lerp(Color(0xFFD62C86), colorScheme.secondary, 0.30f) to 0.24f,
        Color(0xFF3B4FD8) to 0.38f,
        Color(0xFFA5B4FF) to 0.08f,
      )
    } else {
      listOf(
        lerp(Color(0xFFCDF2F3), colorScheme.tertiaryContainer, 0.25f) to 0.62f,
        lerp(Color(0xFFD9C3F4), colorScheme.primaryContainer, 0.30f) to 0.58f,
        lerp(Color(0xFFF7BEDD), colorScheme.secondaryContainer, 0.22f) to 0.38f,
        Color(0xFF8AA4D7) to 0.42f,
        Color(0xFFFFFFFF) to 0.24f,
      )
    }
  }

  val anims = remember {
    List(5) { i ->
      Animatable(mood.blobs[i % mood.blobs.size] to Offset(mood.radius, 0f), OffsetPairConverter)
    }
  }

  LaunchedEffect(mood) {
    mood.blobs.forEachIndexed { i, p ->
      val target = p to Offset(mood.radius, 0f)
      if (anims[i].targetValue != target) {
        launch {
          anims[i].animateTo(
            targetValue = target,
            animationSpec = androidx.compose.animation.core.tween(850, easing = Fluid.Ease),
          )
        }
      }
    }
  }

  val bitmap = remember { arrayOfNulls<ImageBitmap>(1) }

  Box(
    modifier
      .fillMaxSize()
      .drawWithCache {
        val w = (size.width / 8f).toInt().coerceAtLeast(1)
        val h = (size.height / 8f).toInt().coerceAtLeast(1)
        val image = bitmap[0]?.takeIf { it.width == w && it.height == h }
          ?: ImageBitmap(w, h).also { bitmap[0] = it }
        val small = Size(w.toFloat(), h.toFloat())
        val blooms = anims.map { it.value }

        CanvasDrawScope().draw(this, layoutDirection, Canvas(image), small) {
          drawRect(Brush.verticalGradient(wallColors))
          val maxDim = small.maxDimension
          bloomsSpec.forEachIndexed { i, (bloomColor, strength) ->
            val (pos, rad) = blooms.getOrNull(i) ?: return@forEachIndexed
            val radiusPx = maxDim * rad.x
            if (radiusPx <= 1f) return@forEachIndexed
            val center = Offset(pos.x * small.width, pos.y * small.height)
            drawCircle(
              brush = Brush.radialGradient(
                colors = listOf(
                  bloomColor.copy(alpha = strength),
                  bloomColor.copy(alpha = strength * 0.42f),
                  bloomColor.copy(alpha = 0f),
                ),
                center = center,
                radius = radiusPx,
              ),
              radius = radiusPx,
              center = center,
            )
          }
        }

        onDrawBehind {
          drawImage(
            image = image,
            dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt()),
          )
        }
      },
  )
}
