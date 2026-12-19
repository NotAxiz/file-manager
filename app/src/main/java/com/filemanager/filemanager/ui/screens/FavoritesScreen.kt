package com.filemanager.filemanager.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.filemanager.filemanager.R
import com.filemanager.filemanager.ui.components.BoldLargeTopBar
import com.filemanager.filemanager.ui.components.LoadingState
import com.filemanager.filemanager.ui.components.EmptyState
import com.filemanager.filemanager.ui.components.FileActionsSheet
import com.filemanager.filemanager.ui.components.FileListItem
import com.filemanager.filemanager.ui.components.LocalBottomBarSpace
import com.filemanager.filemanager.ui.components.SelectionEffects
import com.filemanager.filemanager.ui.components.SelectionTopBar
import com.filemanager.filemanager.ui.components.rememberSelection
import com.filemanager.filemanager.ui.util.rememberHaptics
import com.filemanager.filemanager.ui.model.FileUiItem
import com.filemanager.filemanager.ui.util.formatModified
import com.filemanager.filemanager.ui.util.formatSize
import com.filemanager.filemanager.ui.util.rememberFileOpener
import com.filemanager.filemanager.ui.viewmodel.LocalFileOps

/** Starred files and folders, newest first. */
@Composable
fun FavoritesScreen(onBack: () -> Unit, onOpenFolder: (String) -> Unit) {
    val context = LocalContext.current
    val fileOps = LocalFileOps.current
    val items by fileOps.favoriteItems.collectAsState()
    val open = rememberFileOpener(items.orEmpty())
    val haptics = rememberHaptics()
    var sheetItem by remember { mutableStateOf<FileUiItem?>(null) }
    val selection = rememberSelection()
    SelectionEffects(selection, items)
    // A large bold title that collapses on scroll; selection mode keeps a small pinned bar.
    val largeBar = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val pinnedBar = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val scrollBehavior = if (selection.active) pinnedBar else largeBar

    fun onItemClick(item: FileUiItem) {
        when {
            selection.active -> { haptics.tick(); selection.toggle(item) }
            item.isDirectory -> item.documentId?.let(onOpenFolder)
            else -> open(item)
        }
    }
    val barSpace = LocalBottomBarSpace.current

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            if (selection.active) {
                SelectionTopBar(selection, items.orEmpty(), scrollBehavior)
            } else {
                BoldLargeTopBar(title = stringResource(R.string.favorites_title), onBack = onBack, scrollBehavior = scrollBehavior)
            }
        }
    ) { padding ->
        Column(Modifier.padding(top = padding.calculateTopPadding())) {
            val list = items
            when {
                list == null -> LoadingState(Modifier.padding(bottom = barSpace))
                list.isEmpty() -> EmptyState(
                    icon = Icons.Rounded.StarOutline,
                    title = stringResource(R.string.favorites_empty_title),
                    body = stringResource(R.string.favorites_empty_body),
                    modifier = Modifier.padding(bottom = barSpace)
                )
                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = barSpace + 24.dp)) {
                    items(list, key = { it.uri }) { item ->
                        FileListItem(
                            item = item,
                            supportingText = if (item.isDirectory) {
                                pluralStringResource(R.plurals.item_count, item.childCount, item.childCount)
                            } else {
                                listOfNotNull(item.location, formatSize(context, item.sizeBytes), formatModified(item.modifiedAt))
                                    .filter { it.isNotEmpty() }
                                    .joinToString(" · ")
                            },
                            onClick = { onItemClick(item) },
                            onMore = { sheetItem = item },
                            onLongClick = { selection.toggle(item) },
                            selected = if (selection.active) item in selection else null,
                            onPreview = if (item.isDirectory) null else ({ open(item) }),
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    sheetItem?.let { FileActionsSheet(item = it, onDismiss = { sheetItem = null }) }
}
