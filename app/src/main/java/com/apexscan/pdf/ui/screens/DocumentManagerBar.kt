package com.apexscan.pdf.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apexscan.pdf.R
import com.apexscan.pdf.data.DocumentFilterMode
import com.apexscan.pdf.data.DocumentSortOption
import com.apexscan.pdf.ui.theme.liquidGlassFill

@Composable
internal fun DocumentManagerControls(
    filterMode: DocumentFilterMode,
    onFilterModeChange: (DocumentFilterMode) -> Unit,
    selectedFolder: String?,
    onSelectFolder: (String?) -> Unit,
    folders: List<String>,
    sortOption: DocumentSortOption,
    onSortChange: (DocumentSortOption) -> Unit,
    isGridView: Boolean,
    onToggleGridView: () -> Unit,
    multiSelectActive: Boolean,
    onToggleMultiSelect: () -> Unit,
    trashCount: Int,
    favoriteCount: Int,
    isDark: Boolean,
    accent: Color,
    borderColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Row 1: Filter chips (All / Favorites / Trash / Folders)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = filterMode == DocumentFilterMode.ALL && selectedFolder == null,
                onClick = {
                    onFilterModeChange(DocumentFilterMode.ALL)
                    onSelectFolder(null)
                },
                label = { Text(stringResource(R.string.dm_filter_all)) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent.copy(alpha = 0.22f))
            )
            FilterChip(
                selected = filterMode == DocumentFilterMode.FAVORITES,
                onClick = {
                    onFilterModeChange(DocumentFilterMode.FAVORITES)
                    onSelectFolder(null)
                },
                leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.dm_filter_favorites, favoriteCount)) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent.copy(alpha = 0.22f))
            )
            FilterChip(
                selected = filterMode == DocumentFilterMode.TRASH,
                onClick = {
                    onFilterModeChange(DocumentFilterMode.TRASH)
                    onSelectFolder(null)
                },
                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.dm_filter_trash, trashCount)) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFFDC2626).copy(alpha = 0.18f))
            )
            folders.forEach { folder ->
                FilterChip(
                    selected = filterMode == DocumentFilterMode.ALL && selectedFolder.equals(folder, ignoreCase = true),
                    onClick = {
                        onFilterModeChange(DocumentFilterMode.ALL)
                        onSelectFolder(if (selectedFolder.equals(folder, ignoreCase = true)) null else folder)
                    },
                    leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text(folder) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent.copy(alpha = 0.22f))
                )
            }
        }

        // Row 2: Sort chips + Grid/List + Multi-select toggles
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    DocumentSortOption.NEWEST to R.string.dm_sort_newest,
                    DocumentSortOption.NAME_ASC to R.string.dm_sort_name,
                    DocumentSortOption.SIZE_DESC to R.string.dm_sort_size,
                    DocumentSortOption.PAGES_DESC to R.string.dm_sort_pages
                ).forEach { (opt, labelRes) ->
                    FilterChip(
                        selected = sortOption == opt,
                        onClick = { onSortChange(opt) },
                        label = { Text(stringResource(labelRes), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = liquidGlassFill(isDark),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleGridView, modifier = Modifier.size(36.dp)) {
                        Icon(
                            if (isGridView) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                            contentDescription = stringResource(R.string.dm_toggle_layout),
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onToggleMultiSelect, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = stringResource(R.string.dm_multi_select),
                            tint = if (multiSelectActive) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BatchActionBar(
    selectedCount: Int,
    inTrash: Boolean,
    accent: Color,
    isDark: Boolean,
    borderColor: Color,
    onClear: () -> Unit,
    onFavorite: () -> Unit,
    onMoveFolder: () -> Unit,
    onTrashOrRestore: () -> Unit,
    onPermanentDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = liquidGlassFill(isDark),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClear, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Text(
                    stringResource(R.string.dm_selected_count, selectedCount),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (inTrash) {
                    IconButton(onClick = onTrashOrRestore, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = stringResource(R.string.dm_restore), tint = accent)
                    }
                    IconButton(onClick = onPermanentDelete, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = stringResource(R.string.dm_delete_forever), tint = Color(0xFFDC2626))
                    }
                } else {
                    IconButton(onClick = onFavorite, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Star, contentDescription = stringResource(R.string.dm_favorite_action), tint = Color(0xFFF59E0B))
                    }
                    IconButton(onClick = onMoveFolder, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Folder, contentDescription = stringResource(R.string.dm_move_folder), tint = accent)
                    }
                    IconButton(onClick = onTrashOrRestore, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.dm_move_trash), tint = Color(0xFFDC2626))
                    }
                }
            }
        }
    }
}

@Composable
internal fun MoveToFolderDialog(
    existingFolders: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var folderName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dm_move_folder)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text(stringResource(R.string.dm_folder_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (existingFolders.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        existingFolders.forEach { f ->
                            FilterChip(
                                selected = folderName.equals(f, ignoreCase = true),
                                onClick = { folderName = f },
                                label = { Text(f) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(R.string.dm_folder_clear_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(folderName.trim()) }) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
