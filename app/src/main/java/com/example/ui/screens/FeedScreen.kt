package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.PostCategory
import com.example.domain.model.PostItem
import com.example.ui.components.PostCard
import com.example.ui.theme.LocalVigiliaPalette
import com.example.ui.theme.vigiliaPressScale
import com.example.ui.viewmodel.FeedFilterState

@Composable
fun FeedScreen(
    posts: List<PostItem>,
    currentUserId: String,
    filterState: FeedFilterState,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (PostCategory?) -> Unit,
    onFilterByAuthor: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onToggleLike: (PostItem) -> Unit,
    onOpenComments: (PostItem) -> Unit,
    onToggleSave: (PostItem) -> Unit,
    onOpenRepost: (PostItem) -> Unit,
    onShareText: (PostItem) -> Unit,
    onOpenImages: (List<String>, Int) -> Unit,
    onEditPost: (PostItem) -> Unit,
    onDeletePost: (PostItem) -> Unit,
    onReportPost: (PostItem) -> Unit,
    onBlockUser: (String, String) -> Unit
) {
    val palette = LocalVigiliaPalette.current
    var filterMenuExpanded by remember { mutableStateOf(false) }
    val hasActiveChip = filterState.selectedCategory != null || !filterState.selectedAuthorAlias.isNullOrBlank()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 660.dp)
                .fillMaxSize()
        ) {
            // Una sola fila compacta: buscador limpio + ícono de categorías (sin "Inicio" repetido ni lista larga de textos)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.surface.copy(alpha = 0.72f),
                    border = BorderStroke(0.5.dp, palette.border.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (filterState.searchQuery.isEmpty()) {
                                Text(
                                    text = "Buscar...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                            BasicTextField(
                                value = filterState.searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = palette.textPrimary
                                ),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("feed_search_input")
                            )
                        }
                        if (filterState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.vigiliaPressScale(0.88f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Limpiar búsqueda",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { filterMenuExpanded = true },
                        modifier = Modifier
                            .vigiliaPressScale(0.90f)
                            .testTag("feed_filter_icon_button")
                    ) {
                        Box {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Filtrar por categoría",
                                tint = if (filterState.selectedCategory != null) palette.accent else palette.textSecondary
                            )
                            if (filterState.selectedCategory != null) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(palette.accentSecondary)
                                )
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = filterMenuExpanded,
                        onDismissRequest = { filterMenuExpanded = false },
                        containerColor = palette.surfaceElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text("Todas", color = palette.textPrimary) },
                            trailingIcon = {
                                if (filterState.selectedCategory == null) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            onClick = {
                                filterMenuExpanded = false
                                onSelectCategory(null)
                            }
                        )
                        PostCategory.entries.forEach { category ->
                            val selected = filterState.selectedCategory == category
                            DropdownMenuItem(
                                text = { Text(category.label, color = palette.textPrimary) },
                                trailingIcon = {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                },
                                onClick = {
                                    filterMenuExpanded = false
                                    onSelectCategory(category)
                                }
                            )
                        }
                    }
                }
            }

            // Solo aparece si el usuario aplicó una categoría o filtro de autor
            AnimatedVisibility(
                visible = hasActiveChip,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    filterState.selectedCategory?.let { category ->
                        ActiveFeedFilterChip(
                            label = category.label,
                            onClear = { onSelectCategory(null) },
                            testTag = "feed_active_category_chip"
                        )
                    }
                    filterState.selectedAuthorAlias?.takeIf { it.isNotBlank() }?.let { alias ->
                        ActiveFeedFilterChip(
                            label = "@$alias",
                            onClear = { onFilterByAuthor(null) },
                            testTag = "feed_active_author_chip"
                        )
                    }
                }
            }

            HorizontalDivider(color = palette.border.copy(alpha = 0.55f), thickness = 0.5.dp)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                if (posts.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 40.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Sin apuntes para mostrar",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Prueba cambiando el filtro o la búsqueda.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                            if (filterState.searchQuery.isNotBlank() ||
                                filterState.selectedCategory != null ||
                                filterState.selectedAuthorAlias != null
                            ) {
                                OutlinedButton(
                                    onClick = onClearFilters,
                                    modifier = Modifier.vigiliaPressScale()
                                ) {
                                    Text("Limpiar filtros")
                                }
                            }
                        }
                    }
                } else {
                    items(posts, key = { it.id }) { post ->
                        PostCard(
                            post = post,
                            currentUserId = currentUserId,
                            onToggleLike = onToggleLike,
                            onOpenComments = onOpenComments,
                            onToggleSave = onToggleSave,
                            onOpenRepost = onOpenRepost,
                            onShareText = onShareText,
                            onOpenImages = onOpenImages,
                            onFilterByAuthor = { alias -> onFilterByAuthor(alias) },
                            onEditPost = onEditPost,
                            onDeletePost = onDeletePost,
                            onReportPost = onReportPost,
                            onBlockUser = onBlockUser,
                            onCategoryClick = { cat ->
                                onSelectCategory(if (filterState.selectedCategory == cat) null else cat)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveFeedFilterChip(
    label: String,
    onClear: () -> Unit,
    testTag: String
) {
    val palette = LocalVigiliaPalette.current
    Surface(
        onClick = onClear,
        shape = RoundedCornerShape(50),
        color = palette.accentMuted.copy(alpha = 0.55f),
        border = BorderStroke(0.5.dp, palette.accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .vigiliaPressScale(0.94f)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Quitar filtro $label",
                tint = palette.textSecondary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

