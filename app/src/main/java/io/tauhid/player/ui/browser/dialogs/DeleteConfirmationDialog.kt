package io.tauhid.player.ui.browser.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.tauhid.player.ui.glass.GlassDialogContainer
import io.tauhid.player.ui.glass.GlassPill
import io.tauhid.player.ui.glass.flatGlassWash
import io.tauhid.player.ui.glass.glassCardShape

@Composable
fun DeleteConfirmationDialog(
  isOpen: Boolean,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
  itemType: String,
  itemCount: Int,
  itemNames: List<String> = emptyList(),
) {
  if (!isOpen) return

  val itemText = if (itemCount == 1) itemType else "${itemType}s"

  GlassDialogContainer(onDismiss = onDismiss) {
    Column(
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text = "Delete $itemCount $itemText?",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .flatGlassWash(shape = glassCardShape(18.dp), isSelected = false)
          .padding(14.dp),
      ) {
        Text(
          text = "This action cannot be undone. The selected item${if (itemCount == 1) "" else "s"} will be permanently deleted.",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.error,
        )
      }

      if (itemNames.isNotEmpty()) {
        val scrollState = rememberScrollState()
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .flatGlassWash(shape = glassCardShape(18.dp), isSelected = false)
            .padding(14.dp)
            .heightIn(max = 200.dp)
            .verticalScroll(scrollState),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          itemNames.forEachIndexed { index, name ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.Start,
            ) {
              Text(
                text = "${index + 1}. ",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
      ) {
        GlassPill(
          onClick = onDismiss,
          height = 40.dp,
          horizontalPadding = 16.dp,
        ) {
          Text(
            text = "Cancel",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
          )
        }
        GlassPill(
          onClick = {
            onConfirm()
            onDismiss()
          },
          height = 40.dp,
          horizontalPadding = 18.dp,
          tint = MaterialTheme.colorScheme.error,
        ) {
          Text(
            text = "Delete",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}
