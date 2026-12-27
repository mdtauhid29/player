package io.tauhid.player.ui.browser.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ViewComfy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.tauhid.player.R
import io.tauhid.player.preferences.AppearancePreferences
import io.tauhid.player.preferences.preference.collectAsState
import io.tauhid.player.ui.glass.BarGlyphButton
import io.tauhid.player.ui.glass.ChromeCapsule
import io.tauhid.player.ui.glass.GlassCircle
import io.tauhid.player.ui.glass.GlassMenuCard
import io.tauhid.player.ui.glass.GlassOverlay
import io.tauhid.player.ui.glass.GlassPill
import io.tauhid.player.ui.glass.glassBar
import io.tauhid.player.ui.theme.DarkMode
import io.tauhid.player.ui.theme.LocalThemeTransitionState
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Unified floating Liquid Glass top bar for browser and settings screens,
 * switching cleanly between split normal headers and selection mode chrome.
 */
@Composable
fun BrowserTopBar(
  title: String,
  isInSelectionMode: Boolean,
  selectedCount: Int,
  totalCount: Int,
  onCancelSelection: () -> Unit,
  modifier: Modifier = Modifier,
  onBackClick: (() -> Unit)? = null,
  onSortClick: (() -> Unit)? = null,
  onSearchClick: (() -> Unit)? = null,
  onSettingsClick: (() -> Unit)? = null,
  onDeleteClick: (() -> Unit)? = null,
  onRenameClick: (() -> Unit)? = null,
  isSingleSelection: Boolean = false,
  onInfoClick: (() -> Unit)? = null,
  onShareClick: (() -> Unit)? = null,
  onPlayClick: (() -> Unit)? = null,
  onBlacklistClick: (() -> Unit)? = null,
  onSelectAll: (() -> Unit)? = null,
  onInvertSelection: (() -> Unit)? = null,
  onDeselectAll: (() -> Unit)? = null,
  additionalActions: @Composable RowScope.() -> Unit = { },
  onTitleLongPress: (() -> Unit)? = null,
  useRemoveIcon: Boolean = false,
  onAddToPlaylistClick: (() -> Unit)? = null,
) {
  if (isInSelectionMode) {
    SelectionTopBar(
      selectedCount = selectedCount,
      totalCount = totalCount,
      onCancel = onCancelSelection,
      onDelete = onDeleteClick,
      onRename = onRenameClick,
      isSingleSelection = isSingleSelection,
      onInfo = onInfoClick,
      onShare = onShareClick,
      onPlay = onPlayClick,
      onBlacklist = onBlacklistClick,
      onSelectAll = onSelectAll,
      onInvertSelection = onInvertSelection,
      onDeselectAll = onDeselectAll,
      modifier = modifier,
      useRemoveIcon = useRemoveIcon,
      onAddToPlaylist = onAddToPlaylistClick,
    )
  } else {
    NormalTopBar(
      title = title,
      onBackClick = onBackClick,
      onSortClick = onSortClick,
      onSearchClick = onSearchClick,
      onSettingsClick = onSettingsClick,
      additionalActions = additionalActions,
      modifier = modifier,
      onTitleLongPress = onTitleLongPress,
    )
  }
}

@Composable
private fun NormalTopBar(
  title: String,
  onBackClick: (() -> Unit)?,
  onSortClick: (() -> Unit)?,
  onSearchClick: (() -> Unit)?,
  onSettingsClick: (() -> Unit)?,
  additionalActions: @Composable RowScope.() -> Unit,
  modifier: Modifier = Modifier,
  onTitleLongPress: (() -> Unit)?,
) {
  val preferences = koinInject<AppearancePreferences>()
  val darkMode by preferences.darkMode.collectAsState()
  val darkTheme = isSystemInDarkTheme()
  val themeTransition = LocalThemeTransitionState.current
  val coroutineScope = rememberCoroutineScope()
  val titleBounds = remember { mutableStateOf(Rect.Zero) }

  fun toggleDarkMode() {
    when (darkMode) {
      DarkMode.System -> preferences.darkMode.set(if (darkTheme) DarkMode.Light else DarkMode.Dark)
      DarkMode.Light -> preferences.darkMode.set(if (darkTheme) DarkMode.System else DarkMode.Dark)
      DarkMode.Dark -> preferences.darkMode.set(if (darkTheme) DarkMode.Light else DarkMode.System)
    }
  }

  val onTitleTap = {
    if (themeTransition?.isAnimating != true) {
      themeTransition?.startTransition(titleBounds.value.center)
      coroutineScope.launch { toggleDarkMode() }
    }
  }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(horizontal = 14.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    if (onBackClick != null) {
      GlassCircle(
        onClick = onBackClick,
        size = 42.dp,
        label = stringResource(R.string.back),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = stringResource(R.string.back),
          modifier = Modifier.size(20.dp),
        )
      }

      Box(
        modifier = Modifier.weight(1f),
        contentAlignment = Alignment.Center,
      ) {
        GlassPill(
          onClick = onTitleTap,
          onLongClick = onTitleLongPress,
          height = 42.dp,
          horizontalPadding = 16.dp,
          modifier = Modifier.onGloballyPositioned { coordinates ->
            titleBounds.value = coordinates.boundsInWindow()
          },
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    } else {
      GlassPill(
        onClick = onTitleTap,
        onLongClick = onTitleLongPress,
        height = 44.dp,
        horizontalPadding = 18.dp,
        modifier = Modifier
          .weight(1f, fill = false)
          .onGloballyPositioned { coordinates ->
            titleBounds.value = coordinates.boundsInWindow()
          },
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.weight(1f))
    }

    val singleSettingsOnly =
      onSearchClick == null && onSortClick == null && onSettingsClick != null
    NonEmptyGlassBar(
      preferCircleWhenSingle = singleSettingsOnly,
      onSingleClick = onSettingsClick,
      singleContentDescription = stringResource(R.string.pref_preferences),
    ) {
      additionalActions()
      if (onSearchClick != null) {
        BarGlyphButton(
          onClick = onSearchClick,
          contentDescription = "Search",
          size = 38.dp,
        ) {
          Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = "Search",
            modifier = Modifier.size(20.dp),
          )
        }
      }
      if (onSortClick != null) {
        BarGlyphButton(
          onClick = onSortClick,
          contentDescription = stringResource(R.string.sort),
          size = 38.dp,
        ) {
          Icon(
            imageVector = Icons.Default.ViewComfy,
            contentDescription = stringResource(R.string.sort),
            modifier = Modifier.size(20.dp),
          )
        }
      }
      if (onSettingsClick != null) {
        BarGlyphButton(
          onClick = onSettingsClick,
          contentDescription = stringResource(R.string.pref_preferences),
          size = 38.dp,
        ) {
          Icon(
            imageVector = Icons.Filled.Settings,
            contentDescription = stringResource(R.string.pref_preferences),
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

/**
 * Wraps trailing actions inside a floating [glassBar] only when at least one child is emitted,
 * preventing an empty pill on screens with no trailing actions.
 */
@Composable
private fun NonEmptyGlassBar(
  preferCircleWhenSingle: Boolean = false,
  onSingleClick: (() -> Unit)? = null,
  singleContentDescription: String? = null,
  content: @Composable RowScope.() -> Unit,
) {
  SubcomposeLayout { constraints ->
    val probe = subcompose("probe") {
      Row { content() }
    }
    val hasChildren = probe.isNotEmpty() && probe.first().measure(constraints).width > 0
    if (!hasChildren) {
      return@SubcomposeLayout layout(0, 0) {}
    }
    val rendered = subcompose("rendered") {
      if (preferCircleWhenSingle && onSingleClick != null) {
        GlassCircle(
          onClick = onSingleClick,
          size = 42.dp,
          label = singleContentDescription,
        ) {
          Icon(
            imageVector = Icons.Filled.Settings,
            contentDescription = singleContentDescription,
            modifier = Modifier.size(20.dp),
          )
        }
      } else {
        Row(
          modifier = Modifier
            .height(42.dp)
            .glassBar(ChromeCapsule)
            .padding(horizontal = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
          content = content,
        )
      }
    }
    val placeables = rendered.map { it.measure(constraints) }
    val width = placeables.maxOfOrNull { it.width } ?: 0
    val height = placeables.maxOfOrNull { it.height } ?: 0
    layout(width, height) {
      placeables.forEach { it.placeRelative(0, 0) }
    }
  }
}

@Composable
private fun SelectionTopBar(
  selectedCount: Int,
  totalCount: Int,
  onCancel: () -> Unit,
  onDelete: (() -> Unit)?,
  onRename: (() -> Unit)?,
  isSingleSelection: Boolean,
  onInfo: (() -> Unit)?,
  onShare: (() -> Unit)?,
  onPlay: (() -> Unit)?,
  onBlacklist: (() -> Unit)?,
  onSelectAll: (() -> Unit)?,
  onInvertSelection: (() -> Unit)?,
  onDeselectAll: (() -> Unit)?,
  modifier: Modifier = Modifier,
  useRemoveIcon: Boolean = false,
  onAddToPlaylist: (() -> Unit)? = null,
) {
  var showDropdown by remember { mutableStateOf(false) }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(horizontal = 14.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    GlassCircle(
      onClick = onCancel,
      size = 42.dp,
      label = stringResource(R.string.generic_cancel),
    ) {
      Icon(
        imageVector = Icons.Filled.Close,
        contentDescription = stringResource(R.string.generic_cancel),
        modifier = Modifier.size(20.dp),
      )
    }

    GlassPill(
      onClick = { showDropdown = true },
      height = 42.dp,
      horizontalPadding = 12.dp,
      tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
    ) {
      Text(
        text = stringResource(R.string.selected_items, selectedCount, totalCount),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Icon(
        imageVector = Icons.Filled.ArrowDropDown,
        contentDescription = stringResource(R.string.selection_options),
        modifier = Modifier.size(18.dp),
      )
    }

    Box(
      modifier = Modifier.weight(1f),
      contentAlignment = Alignment.CenterEnd,
    ) {
      val hasAnyAction =
        onPlay != null ||
          onAddToPlaylist != null ||
          (isSingleSelection && onRename != null) ||
          (isSingleSelection && onInfo != null) ||
          onShare != null ||
          onBlacklist != null ||
          onDelete != null

      if (hasAnyAction) {
        Row(
          modifier = Modifier
            .height(42.dp)
            .glassBar(ChromeCapsule)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          if (onPlay != null) {
            BarGlyphButton(
              onClick = onPlay,
              contentDescription = "Play",
              size = 38.dp,
            ) {
              Icon(Icons.Filled.PlayArrow, contentDescription = "Play", modifier = Modifier.size(20.dp))
            }
          }
          if (onAddToPlaylist != null) {
            BarGlyphButton(
              onClick = onAddToPlaylist,
              contentDescription = "Add to playlist",
              size = 38.dp,
            ) {
              Icon(
                Icons.AutoMirrored.Filled.PlaylistAdd,
                contentDescription = "Add to playlist",
                modifier = Modifier.size(20.dp),
              )
            }
          }
          if (isSingleSelection && onRename != null) {
            BarGlyphButton(
              onClick = onRename,
              contentDescription = stringResource(R.string.rename),
              size = 38.dp,
            ) {
              Icon(
                Icons.Filled.DriveFileRenameOutline,
                contentDescription = stringResource(R.string.rename),
                modifier = Modifier.size(19.dp),
              )
            }
          }
          if (isSingleSelection && onInfo != null) {
            BarGlyphButton(
              onClick = onInfo,
              contentDescription = stringResource(R.string.info),
              size = 38.dp,
            ) {
              Icon(
                Icons.Filled.Info,
                contentDescription = stringResource(R.string.info),
                modifier = Modifier.size(19.dp),
              )
            }
          }
          if (onShare != null) {
            BarGlyphButton(
              onClick = onShare,
              contentDescription = stringResource(R.string.generic_share),
              size = 38.dp,
            ) {
              Icon(
                Icons.Filled.Share,
                contentDescription = stringResource(R.string.generic_share),
                modifier = Modifier.size(19.dp),
              )
            }
          }
          if (onBlacklist != null) {
            BarGlyphButton(
              onClick = onBlacklist,
              contentDescription = stringResource(R.string.pref_folders_blacklist),
              size = 38.dp,
            ) {
              Icon(
                Icons.Filled.Block,
                contentDescription = stringResource(R.string.pref_folders_blacklist),
                modifier = Modifier.size(19.dp),
              )
            }
          }
          if (onDelete != null) {
            BarGlyphButton(
              onClick = onDelete,
              contentDescription = stringResource(R.string.delete),
              tint = MaterialTheme.colorScheme.error,
              size = 38.dp,
            ) {
              Icon(
                imageVector = if (useRemoveIcon) Icons.Filled.RemoveCircle else Icons.Filled.Delete,
                contentDescription = stringResource(R.string.delete),
                modifier = Modifier.size(19.dp),
              )
            }
          }
        }
      }
    }
  }

  if (showDropdown) {
    GlassOverlay(animatesOut = true) {
      GlassMenuCard(
        modifier = Modifier
          .align(Alignment.TopStart)
          .statusBarsPadding()
          .padding(start = 60.dp, top = 56.dp),
        onDismiss = { showDropdown = false },
      ) {
        if (onSelectAll != null) {
          GlassSelectionMenuItem(
            label = stringResource(R.string.select_all),
            icon = Icons.Filled.SelectAll,
            onClick = {
              onSelectAll()
              showDropdown = false
            },
          )
        }
        if (onInvertSelection != null) {
          GlassSelectionMenuItem(
            label = stringResource(R.string.invert_selection),
            icon = Icons.Filled.SwapHoriz,
            onClick = {
              onInvertSelection()
              showDropdown = false
            },
          )
        }
        if (onDeselectAll != null) {
          GlassSelectionMenuItem(
            label = stringResource(R.string.deselect_all),
            icon = Icons.Filled.Deselect,
            onClick = {
              onDeselectAll()
              showDropdown = false
            },
          )
        }
      }
    }
  }
}

@Composable
private fun GlassSelectionMenuItem(
  label: String,
  icon: ImageVector,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(44.dp)
      .clickable(onClick = onClick)
      .padding(horizontal = 18.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Medium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.width(16.dp))
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(19.dp),
    )
  }
}
