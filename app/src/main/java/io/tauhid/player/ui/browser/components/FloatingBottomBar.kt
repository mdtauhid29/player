package io.tauhid.player.ui.browser.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.tauhid.player.ui.glass.BarGlyphButton
import io.tauhid.player.ui.glass.ChromeCapsule
import io.tauhid.player.ui.glass.Fluid
import io.tauhid.player.ui.glass.glassBar

/**
 * Floating Liquid Glass capsule bar for file/folder selection actions.
 */
@Composable
fun BrowserBottomBar(
  isSelectionMode: Boolean,
  onCopyClick: () -> Unit,
  onMoveClick: () -> Unit,
  onRenameClick: () -> Unit,
  onDeleteClick: () -> Unit,
  onAddToPlaylistClick: () -> Unit,
  modifier: Modifier = Modifier,
  showCopy: Boolean = true,
  showMove: Boolean = true,
  showRename: Boolean = true,
  showDelete: Boolean = true,
  showAddToPlaylist: Boolean = true,
) {
  AnimatedVisibility(
    visible = isSelectionMode,
    modifier = modifier,
    enter = Fluid.enterPop(),
    exit = Fluid.exitPop(),
  ) {
    Row(
      modifier = Modifier
        .windowInsetsPadding(WindowInsets.systemBars)
        .padding(horizontal = 20.dp, vertical = 10.dp)
        .height(54.dp)
        .glassBar(ChromeCapsule)
        .padding(horizontal = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (showCopy) {
        BarGlyphButton(
          onClick = onCopyClick,
          contentDescription = "Copy",
          size = 44.dp,
        ) {
          Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = "Copy",
            modifier = Modifier.size(21.dp),
          )
        }
      }

      if (showMove) {
        BarGlyphButton(
          onClick = onMoveClick,
          contentDescription = "Move",
          size = 44.dp,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.DriveFileMove,
            contentDescription = "Move",
            modifier = Modifier.size(21.dp),
          )
        }
      }

      if (showRename) {
        BarGlyphButton(
          onClick = onRenameClick,
          contentDescription = "Rename",
          size = 44.dp,
        ) {
          Icon(
            imageVector = Icons.Filled.DriveFileRenameOutline,
            contentDescription = "Rename",
            modifier = Modifier.size(21.dp),
          )
        }
      }

      if (showAddToPlaylist) {
        BarGlyphButton(
          onClick = onAddToPlaylistClick,
          contentDescription = "Add to Playlist",
          tint = MaterialTheme.colorScheme.primary,
          size = 44.dp,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
            contentDescription = "Add to Playlist",
            modifier = Modifier.size(22.dp),
          )
        }
      }

      if (showDelete) {
        BarGlyphButton(
          onClick = onDeleteClick,
          contentDescription = "Delete",
          tint = MaterialTheme.colorScheme.error,
          size = 44.dp,
        ) {
          Icon(
            imageVector = Icons.Filled.Delete,
            contentDescription = "Delete",
            modifier = Modifier.size(21.dp),
          )
        }
      }
    }
  }
}
