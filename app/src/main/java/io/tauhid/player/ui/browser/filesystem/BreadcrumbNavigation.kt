package io.tauhid.player.ui.browser.filesystem

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.tauhid.player.domain.browser.PathComponent
import io.tauhid.player.ui.glass.GlassChip

@Composable
fun BreadcrumbNavigation(
  breadcrumbs: List<PathComponent>,
  onBreadcrumbClick: (PathComponent) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()

  // Auto-scroll to end when breadcrumbs change
  LaunchedEffect(breadcrumbs) {
    scrollState.animateScrollTo(scrollState.maxValue)
  }

  Row(
    modifier =
      modifier
        .horizontalScroll(scrollState)
        .padding(horizontal = 12.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    breadcrumbs.forEachIndexed { index, component ->
      if (index > 0) {
        Icon(
          imageVector = Icons.Filled.ChevronRight,
          contentDescription = "Separator",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp),
        )
      }

      GlassChip(
        onClick = { onBreadcrumbClick(component) },
        selected = index == breadcrumbs.lastIndex,
        height = 34.dp,
        contentPadding = PaddingValues(horizontal = 12.dp),
        label = component.name,
      ) {
        Text(
          text = component.name,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = if (index == breadcrumbs.lastIndex) FontWeight.SemiBold else FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
