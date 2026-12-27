package io.tauhid.player.ui.browser.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.tauhid.player.ui.glass.GlassDialogContainer
import io.tauhid.player.ui.glass.GlassPill
import io.tauhid.player.ui.glass.glassCardShape

@Composable
fun RenameDialog(
  isOpen: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
  currentName: String,
  itemType: String,
  extension: String? = null,
) {
  if (!isOpen) return

  val baseName = remember(currentName) { mutableStateOf(currentName) }
  val isError = remember { mutableStateOf(false) }
  val errorMessage = remember { mutableStateOf("") }
  val focusRequester = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    focusRequester.requestFocus()
  }

  fun validateAndConfirm() {
    when {
      baseName.value.isBlank() -> {
        isError.value = true
        errorMessage.value = "Name cannot be empty"
      }

      baseName.value.contains("/") || baseName.value.contains("\\") -> {
        isError.value = true
        errorMessage.value = "Name cannot contain / or \\"
      }

      else -> {
        onConfirm(baseName.value + (extension ?: ""))
        onDismiss()
      }
    }
  }

  GlassDialogContainer(onDismiss = onDismiss) {
    Column(
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Text(
        text = "Rename $itemType",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )

      OutlinedTextField(
        value = baseName.value,
        onValueChange = {
          baseName.value = it
          isError.value = false
          errorMessage.value = ""
        },
        modifier =
          Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
        label = { Text("New name", fontWeight = FontWeight.Medium) },
        singleLine = false,
        maxLines = 5,
        isError = isError.value,
        supportingText =
          if (isError.value) {
            { Text(errorMessage.value) }
          } else {
            null
          },
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
          ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { validateAndConfirm() }),
        shape = glassCardShape(18.dp),
      )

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
          onClick = { validateAndConfirm() },
          enabled = baseName.value.isNotBlank(),
          height = 40.dp,
          horizontalPadding = 18.dp,
          tint = MaterialTheme.colorScheme.primary,
        ) {
          Text(
            text = "Rename",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}
