package io.tauhid.player.ui.browser.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.tauhid.player.ui.glass.BarGlyphButton
import io.tauhid.player.ui.glass.ChromeCapsule
import io.tauhid.player.ui.glass.Fluid
import io.tauhid.player.ui.glass.GlassCircle
import io.tauhid.player.ui.glass.GlassMotion
import io.tauhid.player.ui.glass.GlassPill
import io.tauhid.player.ui.glass.glassBar

/**
 * Floating Liquid Glass search bar used by browser screens during search mode.
 */
@Composable
fun LiquidBrowserSearchBar(
  query: String,
  onQueryChange: (String) -> Unit,
  placeholder: String,
  onClose: () -> Unit,
  focusRequester: FocusRequester,
  modifier: Modifier = Modifier,
) {
  val keyboardController = LocalSoftwareKeyboardController.current

  Row(
    modifier = modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(horizontal = 14.dp, vertical = 8.dp)
      .height(46.dp)
      .glassBar(ChromeCapsule)
      .padding(start = 16.dp, end = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = Icons.Filled.Search,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(20.dp),
    )

    Spacer(modifier = Modifier.width(10.dp))

    Box(
      modifier = Modifier.weight(1f),
      contentAlignment = Alignment.CenterStart,
    ) {
      if (query.isEmpty()) {
        Text(
          text = placeholder,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
      BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
          .fillMaxWidth()
          .focusRequester(focusRequester),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
          color = MaterialTheme.colorScheme.onSurface,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
          onSearch = { keyboardController?.hide() },
        ),
      )
    }

    BarGlyphButton(
      onClick = {
        if (query.isNotEmpty()) {
          onQueryChange("")
        } else {
          onClose()
        }
      },
      contentDescription = if (query.isNotEmpty()) "Clear" else "Close search",
      size = 38.dp,
    ) {
      Icon(
        imageVector = Icons.Filled.Close,
        contentDescription = if (query.isNotEmpty()) "Clear" else "Close search",
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
private fun Modifier.liquidFabPlacement(navigationBarHeight: Dp): Modifier =
  this
    .windowInsetsPadding(WindowInsets.navigationBars)
    .padding(
      end = 16.dp,
      bottom = navigationBarHeight + 16.dp,
    )

/**
 * Floating Liquid Glass circular action button anchored above the bottom bar.
 */
@Composable
fun LiquidGlassFab(
  icon: ImageVector,
  contentDescription: String?,
  onClick: () -> Unit,
  navigationBarHeight: Dp,
  visible: Boolean = true,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = visible,
    enter = Fluid.enterPop(),
    exit = Fluid.exitPop(),
    modifier = modifier.liquidFabPlacement(navigationBarHeight),
  ) {
    GlassCircle(
      onClick = onClick,
      size = 56.dp,
      contentColor = MaterialTheme.colorScheme.primary,
      label = contentDescription,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        modifier = Modifier.size(24.dp),
      )
    }
  }
}

/**
 * Floating Liquid Glass extended pill action button.
 */
@Composable
fun LiquidGlassExtendedFab(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  navigationBarHeight: Dp,
  visible: Boolean = true,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = visible,
    enter = Fluid.enterPop(),
    exit = Fluid.exitPop(),
    modifier = modifier.liquidFabPlacement(navigationBarHeight),
  ) {
    GlassPill(
      onClick = onClick,
      height = 52.dp,
      horizontalPadding = 20.dp,
      contentColor = MaterialTheme.colorScheme.primary,
      label = label,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(22.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

/**
 * Expandable Liquid Glass floating quick-play action menu with pill sub-items.
 */
@Composable
fun LiquidQuickPlayFabMenu(
  visible: Boolean,
  expanded: Boolean,
  onToggle: () -> Unit,
  onOpenFile: () -> Unit,
  onPlayRecent: () -> Unit,
  navigationBarHeight: Dp,
  modifier: Modifier = Modifier,
) {
  val rotation by animateFloatAsState(
    targetValue = if (expanded) 90f else 0f,
    animationSpec = GlassMotion.unfold(),
    label = "liquid_fab_rotation",
  )

  AnimatedVisibility(
    visible = visible,
    enter = Fluid.enterPop(),
    exit = Fluid.exitPop(),
    modifier = modifier.liquidFabPlacement(navigationBarHeight),
  ) {
    Column(
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      AnimatedVisibility(
        visible = expanded,
        enter = fadeIn(Fluid.quick()) + expandVertically(expandFrom = Alignment.Bottom),
        exit = fadeOut(Fluid.quick()) + shrinkVertically(shrinkTowards = Alignment.Bottom),
      ) {
        Column(
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LiquidFabMenuPill(
            icon = Icons.Filled.FileOpen,
            label = "Open File",
            onClick = onOpenFile,
          )
          LiquidFabMenuPill(
            icon = Icons.Filled.History,
            label = "Recently Played",
            onClick = onPlayRecent,
          )
        }
      }

      GlassCircle(
        onClick = onToggle,
        size = 56.dp,
        tint = if (expanded) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Unspecified,
        contentColor = if (expanded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
        label = if (expanded) "Close" else "Play",
      ) {
        Icon(
          imageVector = if (expanded) Icons.Filled.Close else Icons.Filled.PlayArrow,
          contentDescription = if (expanded) "Close" else "Play",
          modifier = Modifier
            .size(26.dp)
            .rotate(rotation),
        )
      }
    }
  }
}

@Composable
private fun LiquidFabMenuPill(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
) {
  GlassPill(
    onClick = onClick,
    height = 44.dp,
    horizontalPadding = 16.dp,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(19.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Medium,
    )
  }
}
