package io.tauhid.player.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.tauhid.player.R
import io.tauhid.player.ui.glass.GlassDialogContainer
import io.tauhid.player.ui.glass.GlassPill

@Composable
fun ConfirmDialog(
  title: String,
  subtitle: String,
  onConfirm: () -> Unit,
  onCancel: () -> Unit,
  modifier: Modifier = Modifier,
  customContent: (@Composable () -> Unit)? = null,
) {
  GlassDialogContainer(
    onDismiss = onCancel,
    modifier = modifier,
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Text(
        title,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        subtitle,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (customContent != null) {
        customContent()
      }
      Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, androidx.compose.ui.Alignment.End),
      ) {
        GlassPill(
          onClick = onCancel,
          height = 40.dp,
          horizontalPadding = 16.dp,
        ) {
          Text(
            stringResource(R.string.generic_cancel),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
          )
        }
        GlassPill(
          onClick = onConfirm,
          height = 40.dp,
          horizontalPadding = 18.dp,
          tint = MaterialTheme.colorScheme.primary,
        ) {
          Text(
            stringResource(R.string.generic_confirm),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}
