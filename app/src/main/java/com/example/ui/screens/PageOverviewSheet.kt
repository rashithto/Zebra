package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.HomeItemEntity
import com.example.data.WidgetEntity
import com.example.ui.components.MonoPillChip
import com.example.ui.theme.GeistMonoFontFamily
import com.example.ui.theme.LaunchTokens

/** Thumbnail overview screen to jump to, add, reorder, or delete home screen pages. */
@Composable
fun PageOverviewSheet(
    pageCount: Int,
    currentPage: Int,
    homeItems: List<HomeItemEntity>,
    widgets: List<WidgetEntity>,
    perPageGridCols: Map<Int, Int>,
    defaultGridCols: Int,
    onJumpToPage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onDeletePage: (Int) -> Unit,
    onSwapPages: (Int, Int) -> Unit,
    onSetPageGridCols: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val palette = LaunchTokens.palette

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background.copy(alpha = 0.96f))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("PAGES ($pageCount)", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                Row {
                    IconButton(onClick = onAddPage, modifier = Modifier.testTag("overview_add_page")) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add page", tint = palette.onSurface)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("overview_close")) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close overview", tint = palette.onSurface)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(pageCount) { page ->
                    val pageItemsCount = homeItems.count { !it.isDock && it.page == page }
                    val pageWidgetCount = widgets.count { it.page == page }
                    val isSelected = page == currentPage
                    val cols = perPageGridCols[page] ?: defaultGridCols
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = palette.card,
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) palette.accent else palette.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onJumpToPage(page)
                                onDismiss()
                            }
                            .testTag("overview_page_$page")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("PAGE ${page + 1}", style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                                if (isSelected) {
                                    Box(Modifier.size(7.dp).clip(CircleShape).background(palette.accent))
                                }
                            }
                            // Minimal live dot preview of occupied slots
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.elevated,
                                modifier = Modifier.fillMaxWidth().height(84.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(10.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "$pageItemsCount icons · $pageWidgetCount widgets",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = GeistMonoFontFamily,
                                        color = palette.muted
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        repeat(pageItemsCount.coerceAtMost(6)) {
                                            Box(Modifier.size(8.dp).clip(CircleShape).background(palette.onSurface.copy(alpha = 0.7f)))
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { if (page > 0) onSwapPages(page, page - 1) },
                                    enabled = page > 0
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Move left", tint = if (page > 0) palette.onSurface else palette.muted)
                                }
                                IconButton(
                                    onClick = { if (page < pageCount - 1) onSwapPages(page, page + 1) },
                                    enabled = page < pageCount - 1
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Move right", tint = if (page < pageCount - 1) palette.onSurface else palette.muted)
                                }
                                Spacer(Modifier.weight(1f))
                                if (pageCount > 1) {
                                    IconButton(onClick = { onDeletePage(page) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete page", tint = palette.accent)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(4, 5, 6).forEach { c ->
                                    MonoPillChip(
                                        label = "${c}c",
                                        selected = cols == c,
                                        onClick = { onSetPageGridCols(page, c) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
