package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.PostCategory
import com.example.domain.model.PostItem
import com.example.domain.model.UserProfile
import com.example.ui.components.UserAvatar
import com.example.ui.components.VigiliaImage
import com.example.ui.components.rememberMediaPickerController
import com.example.ui.theme.LocalVigiliaPalette

@Composable
fun TwitterComposerOverlay(
    user: UserProfile,
    editingPost: PostItem?,
    initialDraftText: String,
    initialDraftCategory: PostCategory,
    onSaveDraft: (String, PostCategory) -> Unit,
    onClearDraft: () -> Unit,
    onPublish: (editPostId: String?, category: PostCategory, content: String, imageUris: List<String>) -> Unit,
    onDismiss: () -> Unit,
    onEmitMessage: (String) -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val isEditing = editingPost != null

    var selectedCategory by remember(editingPost?.id) {
        mutableStateOf(editingPost?.category ?: initialDraftCategory)
    }
    var content by remember(editingPost?.id) {
        mutableStateOf(editingPost?.content ?: initialDraftText)
    }
    var imageUris by remember(editingPost?.id) {
        mutableStateOf(editingPost?.imageUris ?: emptyList())
    }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(editingPost?.id) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(content, selectedCategory, isEditing) {
        if (!isEditing) {
            onSaveDraft(content, selectedCategory)
        }
    }

    BackHandler(onBack = onDismiss)

    val remainingSlots = (4 - imageUris.size).coerceAtLeast(1)
    val mediaPicker = rememberMediaPickerController(
        maxItems = remainingSlots,
        onImagesAdded = { added ->
            imageUris = (imageUris + added).distinct().take(4)
        },
        onError = onEmitMessage
    )

    // Fondo traslúcido sobre la pestaña activa para que siga visible debajo
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg.copy(alpha = 0.62f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.systemBars)
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 14.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            val maxCardHeight = (maxHeight * 0.88f).coerceAtLeast(280.dp)

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface.copy(alpha = 0.96f),
                border = BorderStroke(0.5.dp, palette.border),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Cabecera minimalista estilo Twitter (sin título "Nuevo apunte")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("compose_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Cerrar",
                                    tint = palette.textPrimary
                                )
                            }
                            if (!isEditing && (content.isNotBlank() || imageUris.isNotEmpty())) {
                                IconButton(
                                    onClick = {
                                        content = ""
                                        imageUris = emptyList()
                                        onClearDraft()
                                        onEmitMessage("Borrador limpiado")
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Limpiar borrador",
                                        tint = palette.textSecondary
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onPublish(editingPost?.id, selectedCategory, content, imageUris)
                            },
                            enabled = content.isNotBlank() || imageUris.isNotEmpty(),
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("compose_publish_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                                disabledContainerColor = palette.accentMuted.copy(alpha = 0.5f),
                                disabledContentColor = palette.textSecondary
                            )
                        ) {
                            Text(
                                text = if (isEditing) "Guardar" else "Publicar",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }

                    // Selector superior de categoría estilo hashtag moderno: #general, #información, #rituales, #tarot
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PostCategory.entries.forEach { cat ->
                            val selected = selectedCategory == cat
                            Surface(
                                onClick = { selectedCategory = cat },
                                shape = RoundedCornerShape(50),
                                color = if (selected) palette.accent else palette.surfaceElevated,
                                border = if (selected) null else BorderStroke(0.5.dp, palette.border),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "#${cat.label.lowercase()}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) palette.onAccent else palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = palette.border, thickness = 0.5.dp)

                    // Cuerpo estilo Twitter: Avatar + campo limpio de texto + previsualización responsiva de fotos
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            UserAvatar(
                                alias = user.alias,
                                avatarUri = user.avatarUri,
                                size = 40.dp
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "@${user.alias}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textSecondary
                                )

                                TextField(
                                    value = content,
                                    onValueChange = { content = it },
                                    placeholder = {
                                        Text(
                                            text = "¿Qué está pasando?",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = palette.textSecondary.copy(alpha = 0.75f)
                                        )
                                    },
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                                    minLines = 3,
                                    maxLines = 10,
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        disabledContainerColor = Color.Transparent,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent,
                                        cursorColor = palette.accent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                        .testTag("compose_content_input")
                                )
                            }
                        }

                        // Vista previa responsiva de las fotos adjuntas desde galería o cámara
                        if (imageUris.isNotEmpty()) {
                            ComposerPhotoGrid(
                                imageUris = imageUris,
                                onRemove = { idx ->
                                    imageUris = imageUris.toMutableList().also { it.removeAt(idx) }
                                }
                            )
                        }
                    }

                    HorizontalDivider(color = palette.border.copy(alpha = 0.6f), thickness = 0.75.dp)

                    // Barra inferior de herramientas estilo Twitter
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { mediaPicker.launchGallery() },
                                enabled = imageUris.size < 4,
                                modifier = Modifier.testTag("compose_gallery_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoLibrary,
                                    contentDescription = "Adjuntar fotos de galería",
                                    tint = if (imageUris.size < 4) palette.accent else palette.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { mediaPicker.launchCamera() },
                                enabled = imageUris.size < 4,
                                modifier = Modifier.testTag("compose_camera_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CameraAlt,
                                    contentDescription = "Tomar foto",
                                    tint = if (imageUris.size < 4) palette.accent else palette.textSecondary
                                )
                            }
                            if (imageUris.isNotEmpty()) {
                                Text(
                                    text = "${imageUris.size}/4 fotos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "${content.length} caracteres",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposerPhotoGrid(
    imageUris: List<String>,
    onRemove: (Int) -> Unit
) {
    val palette = LocalVigiliaPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 50.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (imageUris.size == 1) {
            ComposerPhotoTile(
                uri = imageUris[0],
                index = 0,
                onRemove = { onRemove(0) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(188.dp),
                borderColor = palette.border,
                badgeBg = palette.bg.copy(alpha = 0.85f),
                iconTint = palette.textPrimary
            )
        } else {
            val rows = imageUris.chunked(2)
            rows.forEachIndexed { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEachIndexed { colIdx, uri ->
                        val flatIdx = rowIdx * 2 + colIdx
                        ComposerPhotoTile(
                            uri = uri,
                            index = flatIdx,
                            onRemove = { onRemove(flatIdx) },
                            modifier = Modifier
                                .weight(1f)
                                .height(132.dp),
                            borderColor = palette.border,
                            badgeBg = palette.bg.copy(alpha = 0.85f),
                            iconTint = palette.textPrimary
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposerPhotoTile(
    uri: String,
    index: Int,
    onRemove: () -> Unit,
    modifier: Modifier,
    borderColor: Color,
    badgeBg: Color,
    iconTint: Color
) {
    Box(modifier = modifier) {
        VigiliaImage(
            source = uri,
            contentDescription = "Foto adjunta ${index + 1}",
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, borderColor, RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .minimumInteractiveComponentSize()
                .size(28.dp)
                .clip(CircleShape)
                .background(badgeBg)
                .border(1.dp, borderColor, CircleShape)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Quitar foto",
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
