package io.tauhid.player.ui.glass

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.MaterialTheme
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import io.tauhid.player.R

/**
 * Tuning multipliers for Liquid Glass rendering, modeled after Artefact's GlassStyle.
 */
@Immutable
data class GlassStyleConfig(
  val blur: Float = 1f,
  val refractionHeight: Float = 1f,
  val refractionAmount: Float = 1f,
  val depthEffect: Boolean = false,
  val chromaticAberration: Boolean = false,
  val saturation: Float = 1.5f,
  val brightness: Float = 0f,
  val tint: Float = 1f,
  val highlight: Float = 1f,
) {
  companion object {
    val Default = GlassStyleConfig()
    val Frosted = GlassStyleConfig(
      blur = 2.2f,
      tint = 1.65f,
      refractionAmount = 0.7f,
      saturation = 1.3f,
    )
    val Crystal = GlassStyleConfig(
      blur = 0.35f,
      refractionHeight = 1.45f,
      refractionAmount = 1.55f,
      depthEffect = true,
      chromaticAberration = true,
      tint = 0.60f,
      saturation = 1.65f,
    )
    val Lite = GlassStyleConfig(
      blur = 0f,
      refractionHeight = 0f,
      refractionAmount = 0f,
      tint = 1.4f,
    )
    val MenuFrost = GlassStyleConfig(
      blur = 1.5f,
      refractionHeight = 0f,
      refractionAmount = 0f,
      tint = 1f,
      saturation = 1.2f,
      brightness = 0.08f,
    )
    val MenuFrostDark = MenuFrost.copy(brightness = -0.24f)
  }
}

enum class GlassPreset(
  @StringRes val titleRes: Int,
  val config: GlassStyleConfig,
) {
  Crystal(R.string.pref_glass_preset_crystal, GlassStyleConfig.Crystal),
  Default(R.string.pref_glass_preset_default, GlassStyleConfig.Default),
  Frosted(R.string.pref_glass_preset_frosted, GlassStyleConfig.Frosted),
  Lite(R.string.pref_glass_preset_lite, GlassStyleConfig.Lite),
}

@Immutable
data class MotionStyleConfig(
  val bounce: Float = 0.5f,
  val speed: Float = 1f,
  val press: Float = 1f,
  val wobble: Float = 1f,
  val stretch: Float = 1f,
  val bloom: Float = 1f,
) {
  companion object {
    val Calm = MotionStyleConfig(bounce = 0.2f, speed = 1.45f, press = 0.6f, wobble = 0f, stretch = 0.5f, bloom = 0.5f)
    val Normal = MotionStyleConfig()
    val Bouncy = MotionStyleConfig(bounce = 0.75f, speed = 0.92f, press = 1.3f, wobble = 1.6f, stretch = 1.2f, bloom = 1.2f)
    val Jelly = MotionStyleConfig(bounce = 0.95f, speed = 0.82f, press = 1.6f, wobble = 2.2f, stretch = 1.5f, bloom = 1.5f)
  }
}

enum class MotionPreset(
  @StringRes val titleRes: Int,
  val config: MotionStyleConfig,
) {
  Calm(R.string.pref_motion_preset_calm, MotionStyleConfig.Calm),
  Normal(R.string.pref_motion_preset_normal, MotionStyleConfig.Normal),
  Bouncy(R.string.pref_motion_preset_bouncy, MotionStyleConfig.Bouncy),
  Jelly(R.string.pref_motion_preset_jelly, MotionStyleConfig.Jelly),
}

/**
 * Live glass and motion settings read by glass surfaces and animations without extra injection boilerplate.
 */
object GlassRuntimeSettings {
  var style: GlassStyleConfig by mutableStateOf(GlassStyleConfig.Crystal)
  var motion: MotionStyleConfig by mutableStateOf(MotionStyleConfig.Bouncy)
  var auroraEnabled: Boolean by mutableStateOf(true)
  var reduceTransparency: Boolean by mutableStateOf(false)
}

@Composable
fun isGlassDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun glassWashColor(isCard: Boolean = false): Color {
  val isDark = isGlassDarkTheme()
  return when {
    isDark && isCard -> Color(0xFFC9D2FF).copy(alpha = 0.11f)
    isDark -> Color(0xFFC9D2FF).copy(alpha = 0.12f)
    isCard -> Color.White.copy(alpha = 0.30f)
    else -> Color.White.copy(alpha = 0.24f)
  }
}

@Composable
fun glassDimLayer(heavy: Boolean = false): Color {
  val k = if (GlassRuntimeSettings.auroraEnabled) 0.42f * GlassRuntimeSettings.style.tint.coerceIn(0.5f, 1.8f) else 0.7f
  return if (isGlassDarkTheme()) {
    Color(0xFF0A0E1B).copy(alpha = ((if (heavy) 0.42f else 0.24f) * k).coerceIn(0f, 0.75f))
  } else {
    Color.White.copy(alpha = ((if (heavy) 0.48f else 0.28f) * k).coerceIn(0f, 0.75f))
  }
}

@Composable
fun glassSolidFallbackColor(): Color =
  if (isGlassDarkTheme()) {
    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
  } else {
    Color(0xFFF3F6FC).copy(alpha = 0.94f)
  }

@Composable
fun glassRimBrush(isSelected: Boolean = false): Brush {
  val isDark = isGlassDarkTheme()
  return if (isSelected) {
    val accent = MaterialTheme.colorScheme.primary
    Brush.verticalGradient(
      listOf(
        accent.copy(alpha = if (isDark) 0.70f else 0.55f),
        accent.copy(alpha = if (isDark) 0.25f else 0.20f),
      ),
    )
  } else {
    val topAlpha = if (isDark) 0.22f else 0.74f
    val bottomAlpha = if (isDark) 0.05f else 0.20f
    Brush.verticalGradient(
      listOf(
        Color.White.copy(alpha = topAlpha),
        Color.White.copy(alpha = bottomAlpha),
      ),
    )
  }
}

/**
 * Shared Kyant0 backdrop effect pipeline: vibrancy/colorControls -> blur -> optical lens refraction.
 */
fun BackdropEffectScope.glassEffects(
  style: GlassStyleConfig,
  blurPx: Float,
  refractionHeightPx: Float,
  refractionAmountPx: Float,
  depthEffect: Boolean = false,
) {
  if (style.saturation == 1.5f && style.brightness == 0f) {
    vibrancy()
  } else {
    colorControls(brightness = style.brightness, saturation = style.saturation)
  }
  blur(blurPx * style.blur)
  if (refractionHeightPx > 0f && refractionAmountPx > 0f) {
    lens(
      refractionHeight = refractionHeightPx * style.refractionHeight,
      refractionAmount = refractionAmountPx * style.refractionAmount,
      depthEffect = depthEffect || style.depthEffect,
      chromaticAberration = style.chromaticAberration,
    )
  }
}

/**
 * Scales wash opacity according to the active preset and strengthens tint on Android < 12 where RenderEffect blur is unavailable.
 */
fun Color.glassTint(style: GlassStyleConfig): Color {
  val preApi31Boost = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
    1f + 0.65f * (1f + style.blur.coerceIn(0f, 3f))
  } else {
    1f
  }
  val multiplier = style.tint * preApi31Boost
  return if (multiplier == 1f) this else copy(alpha = (alpha * multiplier).coerceIn(0f, 0.92f))
}

fun glassHighlight(style: GlassStyleConfig, base: Highlight = Highlight.Default): Highlight? =
  if (style.highlight <= 0f) null else base.copy(alpha = style.highlight.coerceIn(0f, 1f))
