package io.tauhid.player.ui.glass

import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedCornerStyle
import com.kyant.shapes.RoundedRectangle
import com.kyant.shapes.UnevenRoundedRectangle

/**
 * GPU-clipped circular capsule for scrolling chips, badges, and row indicators.
 * Avoids per-frame Skia software path rasterization during scroll.
 */
val GlassCapsule: Shape = Capsule(RoundedCornerStyle.Circular)

/**
 * Continuous-curvature capsule reserved for static floating chrome (bars, tabs, FABs, pills).
 */
val ChromeCapsule: Shape = Capsule(RoundedCornerStyle.Continuous)

/**
 * GPU-clipped circular rounded rectangle for scrolling cards, thumbnails, and grid items.
 */
fun glassCardShape(radius: Dp = 24.dp): Shape =
  RoundedRectangle(cornerRadius = radius, style = RoundedCornerStyle.Circular)

/**
 * Continuous-curvature rounded rectangle for static floating panels, menus, and dialogs.
 */
fun glassPanelShape(radius: Dp = 26.dp): Shape =
  RoundedRectangle(cornerRadius = radius, style = RoundedCornerStyle.Continuous)

/**
 * Top-rounded sheet shape using circular corners for smooth drag-to-dismiss animation.
 */
fun glassSheetShape(topRadius: Dp = 28.dp): Shape =
  UnevenRoundedRectangle(
    topStart = topRadius,
    topEnd = topRadius,
    bottomEnd = 0.dp,
    bottomStart = 0.dp,
    style = RoundedCornerStyle.Circular,
  )
