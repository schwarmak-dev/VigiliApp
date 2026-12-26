package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.PostCategory
import com.example.domain.model.PostItem
import com.example.ui.components.PostCard
import com.example.ui.theme.LocalVigiliaPalette

@Composable
fun SavedScreen(
    savedPosts: List<PostItem>,
    currentUserId: String,
    onToggleLike: (PostItem) -> Unit,
    onOpenComments: (PostItem) -> Unit,
    onToggleSave: (PostItem) -> Unit,
    onOpenRepost: (PostItem) -> Unit,
    onShareText: (PostItem) -> Unit,
    onOpenImages: (List<String>, Int) -> Unit,
    onFilterByAuthor: (String) -> Unit,
    onEditPost: (PostItem) -> Unit,
    onDeletePost: (PostItem) -> Unit,
    onReportPost: (PostItem) -> Unit,
    onBlockUser: (String, String) -> Unit
) {
    val palette = LocalVigiliaPalette.current
    var selectedCategory by remember { mutableStateOf<PostCategory?>(null) }
    var filterMenuExpanded by remember { mutableStateOf(false) }

    val visiblePosts = remember(savedPosts, selectedCategory) {
        if (selectedCategory == null) savedPosts
        else savedPosts.filter { it.category == selectedCategory }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 660.dp)
                .fillMaxSize()
        ) {
            // Cabecera moderna y limpia: título + conteo sutil e icono único de filtrar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Guardados",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = buildString {
                            append("${visiblePosts.size} ")
                            append(if (visiblePosts.size == 1) "publicación" else "publicaciones")
                            selectedCategory?.let { append(" · ${it.label}") }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                }

                Box {
                    IconButton(
                        onClick = { filterMenuExpanded = true },
                        modifier = Modifier.testTag("saved_filter_icon_button")
                    ) {
                        Box {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Filtrar guardados",
                                tint = if (selectedCategory != null) palette.accent else palette.textSecondary
                            )
                            if (selectedCategory != null) {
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
                                if (selectedCategory == null) {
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
                                selectedCategory = null
                            }
                        )
                        PostCategory.entries.forEach { category ->
                            val selected = selectedCategory == category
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
                                    selectedCategory = if (selected) null else category
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.border, thickness = 0.5.dp)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (visiblePosts.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp, vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkBorder,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = if (selectedCategory == null) {
                                    "Tu archivo está vacío"
                                } else {
                                    "Sin guardados en ${selectedCategory?.label}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (selectedCategory == null) {
                                    "Guarda cualquier publicación para tenerla siempre a mano."
                                } else {
                                    "Prueba cambiando o limpiando el filtro para ver tus demás guardados."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                            if (selectedCategory != null) {
                                TextButton(onClick = { selectedCategory = null }) {
                                    Text("Ver todos", color = palette.accent)
                                }
                            }
                        }
                    }
                } else {
                    items(visiblePosts, key = { "saved_${it.id}" }) { post ->
                        PostCard(
                            post = post,
                            currentUserId = currentUserId,
                            onToggleLike = onToggleLike,
                            onOpenComments = onOpenComments,
                            onToggleSave = onToggleSave,
                            onOpenRepost = onOpenRepost,
                            onShareText = onShareText,
                            onOpenImages = onOpenImages,
                            onFilterByAuthor = onFilterByAuthor,
                            onEditPost = onEditPost,
                            onDeletePost = onDeletePost,
                            onReportPost = onReportPost,
                            onBlockUser = onBlockUser,
                            onCategoryClick = { cat ->
                                selectedCategory = if (selectedCategory == cat) null else cat
                            }
                        )
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
