package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.media.ImageHelper
import com.example.domain.model.GroupItem
import com.example.domain.model.MembershipStatus
import com.example.domain.model.PostCategory
import com.example.domain.model.PostCommentItem
import com.example.domain.model.PostItem
import com.example.domain.model.ReportReason
import com.example.domain.model.UserRole
import com.example.domain.model.VerificationStatus
import com.example.domain.model.validateVerificationRequest
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalVigiliaPalette
import kotlinx.coroutines.launch
import java.io.File
import java.text.NumberFormat
import java.util.Locale

class MediaPickerController(
    val launchGallery: () -> Unit,
    val launchCamera: () -> Unit
)

@Composable
fun rememberMediaPickerController(
    maxItems: Int = 4,
    onImagesAdded: (List<String>) -> Unit,
    onError: (String) -> Unit
): MediaPickerController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnImagesAdded by rememberUpdatedState(onImagesAdded)
    val currentOnError by rememberUpdatedState(onError)
    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var showCameraFallbackDialog by remember { mutableStateOf(false) }

    val multiGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems.coerceAtLeast(2))
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = mutableListOf<String>()
            for (uri in uris.take(maxItems)) {
                ImageHelper.compressAndSave(context, uri)
                    .onSuccess { saved.add(it) }
                    .onFailure { currentOnError(it.message ?: "No se pudo procesar la foto.") }
            }
            if (saved.isNotEmpty()) currentOnImagesAdded(saved)
        }
    }

    val singleGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            ImageHelper.compressAndSave(context, uri)
                .onSuccess { currentOnImagesAdded(listOf(it)) }
                .onFailure { currentOnError(it.message ?: "No se pudo procesar la foto.") }
        }
    }

    val getContentFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            ImageHelper.compressAndSave(context, uri)
                .onSuccess { currentOnImagesAdded(listOf(it)) }
                .onFailure { currentOnError(it.message ?: "No se pudo procesar la foto.") }
        }
    }

    val launchGalleryAction = {
        runCatching {
            if (maxItems <= 1) {
                singleGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            } else {
                multiGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }.onFailure {
            runCatching {
                getContentFallbackLauncher.launch("image/*")
            }.onFailure { fallbackErr ->
                currentOnError(fallbackErr.message ?: "No se pudo abrir la galería.")
            }
        }
        Unit
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUriString?.let { Uri.parse(it) }
        pendingCameraUriString = null
        if (success && uri != null) {
            scope.launch {
                ImageHelper.compressAndSave(context, uri)
                    .onSuccess { currentOnImagesAdded(listOf(it)) }
                    .onFailure { currentOnError(it.message ?: "No se pudo comprimir la foto tomada.") }
            }
        }
    }

    val startCameraCapture = {
        try {
            val (uri, _) = ImageHelper.createCameraOutputUri(context)
            pendingCameraUriString = uri.toString()
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            showCameraFallbackDialog = true
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startCameraCapture()
        } else {
            showCameraFallbackDialog = true
        }
    }

    val launchCameraAction = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startCameraCapture()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (showCameraFallbackDialog) {
        val palette = LocalVigiliaPalette.current
        AlertDialog(
            onDismissRequest = { showCameraFallbackDialog = false },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Cámara no disponible") },
            text = {
                Text("No pudimos abrir la cámara porque el permiso está desactivado. Puedes elegir fotos de tu galería sin permisos o habilitar la cámara en Ajustes.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCameraFallbackDialog = false
                        launchGalleryAction()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    )
                ) {
                    Text("Elegir de galería")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        showCameraFallbackDialog = false
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        runCatching { context.startActivity(intent) }
                    }) {
                        Text("Ajustes")
                    }
                    TextButton(onClick = { showCameraFallbackDialog = false }) {
                        Text("Cerrar")
                    }
                }
            }
        )
    }

    return remember { MediaPickerController(launchGalleryAction, launchCameraAction) }
}

@Composable
fun VigiliaImage(
    source: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val drawableRes = ImageHelper.resolveDrawableResId(source)
    if (drawableRes != null) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        val context = LocalContext.current
        val modelData: Any = remember(source) {
            if (source.startsWith("http://") || source.startsWith("https://") || source.startsWith("content://")) {
                source
            } else {
                File(source)
            }
        }
        val request = remember(context, modelData) {
            coil.request.ImageRequest.Builder(context)
                .data(modelData)
                .crossfade(160)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    }
}

@Composable
fun UserAvatar(
    alias: String,
    avatarUri: String?,
    size: Dp = 38.dp
) {
    val palette = LocalVigiliaPalette.current
    if (!avatarUri.isNullOrBlank()) {
        val isPreset = ImageHelper.isPresetAvatar(avatarUri)
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(1.dp, palette.border, CircleShape)
        ) {
            VigiliaImage(
                source = avatarUri,
                contentDescription = "Avatar de @$alias",
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isPreset) Modifier.scale(1.22f) else Modifier),
                contentScale = ContentScale.Crop
            )
        }
    } else {
        val initial = alias.trim().removePrefix("@").firstOrNull()?.uppercase() ?: "V"
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(palette.accentMuted)
                .border(1.dp, palette.border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
        }
    }
}

@Composable
fun AvatarSelectorSection(
    alias: String,
    selectedAvatarUri: String?,
    onSelectAvatar: (String?) -> Unit,
    onPickGallery: () -> Unit,
    onTakeCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVigiliaPalette.current
    val presets = remember {
        listOf(
            ImageHelper.PRESET_AVATAR_GATO_BRUJO to "Gato brujo",
            ImageHelper.PRESET_AVATAR_GATA_BRUJA to "Gata bruja"
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatar(
                alias = alias.ifBlank { "V" },
                avatarUri = selectedAvatarUri,
                size = 58.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Foto de perfil circular",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = "Elige un avatar predefinido o sube tu propia foto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            if (!selectedAvatarUri.isNullOrBlank()) {
                IconButton(
                    onClick = { onSelectAvatar(null) },
                    modifier = Modifier.testTag("delete_avatar_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Borrar foto de perfil",
                        tint = palette.danger
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { (presetUri, label) ->
                val isSelected = selectedAvatarUri == presetUri
                Surface(
                    onClick = { onSelectAvatar(presetUri) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) palette.accentMuted else palette.surfaceElevated,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) palette.accent else palette.border
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(
                            if (presetUri == ImageHelper.PRESET_AVATAR_GATO_BRUJO) {
                                "avatar_preset_gato_brujo"
                            } else {
                                "avatar_preset_gata_bruja"
                            }
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UserAvatar(
                            alias = label,
                            avatarUri = presetUri,
                            size = 48.dp
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onPickGallery,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("avatar_gallery_button")
            ) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tu foto")
            }
            OutlinedButton(
                onClick = onTakeCamera,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("avatar_camera_button")
            ) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Cámara")
            }
        }
    }
}

@Composable
fun PostCard(
    post: PostItem,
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
    onBlockUser: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    onCategoryClick: ((PostCategory) -> Unit)? = null
) {
    val palette = LocalVigiliaPalette.current
    val isOwn = post.authorId == currentUserId
    var menuExpanded by remember { mutableStateOf(false) }

    val likeScale by animateFloatAsState(
        targetValue = if (post.isLiked) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "likeScale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.bg)
            .testTag("post_card_${post.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Crédito explícito estilo retweet arriba del post
            if (post.repostOfPostId != null && !post.originalAuthorAlias.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onFilterByAuthor(post.originalAuthorAlias) }
                        .padding(start = 32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Repeat,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = buildString {
                            append("Reposteado por @${post.authorAlias}")
                            append(" · Original de @${post.originalAuthorAlias}")
                            if (!post.targetGroupName.isNullOrBlank()) {
                                append(" · ${post.targetGroupName}")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Layout tipo Twitter: Avatar a la izquierda + Columna de contenido a la derecha
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier.clickable { onFilterByAuthor(post.authorAlias) }
                ) {
                    UserAvatar(
                        alias = post.authorAlias,
                        avatarUri = post.authorAvatarUri,
                        size = 42.dp
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Cabecera compacta estilo Twitter
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onFilterByAuthor(post.authorAlias) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "@${post.authorAlias}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "· ${formatRelativeTimeEs(post.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 1
                            )
                            Text(
                                text = "#${post.category.label.lowercase()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary.copy(alpha = 0.85f),
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .then(
                                        if (onCategoryClick != null) {
                                            Modifier.clickable { onCategoryClick(post.category) }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 2.dp, vertical = 1.dp)
                            )
                        }

                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.testTag("post_menu_${post.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "Opciones del apunte",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                containerColor = palette.surfaceElevated
                            ) {
                                if (isOwn) {
                                    DropdownMenuItem(
                                        text = { Text("Editar apunte", color = palette.textPrimary) },
                                        onClick = {
                                            menuExpanded = false
                                            onEditPost(post)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Eliminar apunte", color = palette.danger) },
                                        onClick = {
                                            menuExpanded = false
                                            onDeletePost(post)
                                        }
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = { Text("Reportar contenido", color = palette.textPrimary) },
                                        onClick = {
                                            menuExpanded = false
                                            onReportPost(post)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Bloquear a @${post.authorAlias}", color = palette.danger) },
                                        onClick = {
                                            menuExpanded = false
                                            onBlockUser(post.authorId, post.authorAlias)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Comentario del repost si existe
                    if (!post.quoteComment.isNullOrBlank()) {
                        Text(
                            text = post.quoteComment,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                    }

                    // Contenido principal o tarjeta citada si es repost
                    if (post.repostOfPostId != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(palette.accent.copy(alpha = 0.55f))
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!post.originalAuthorAlias.isNullOrBlank()) {
                                    Text(
                                        text = "@${post.originalAuthorAlias}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textSecondary
                                    )
                                }
                                Text(
                                    text = post.content,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textPrimary
                                )
                                if (post.imageUris.isNotEmpty()) {
                                    PostImageGrid(
                                        images = post.imageUris,
                                        onImageClick = { idx -> onOpenImages(post.imageUris, idx) }
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = post.content,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary
                        )
                        if (post.imageUris.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            PostImageGrid(
                                images = post.imageUris,
                                onImageClick = { idx -> onOpenImages(post.imageUris, idx) }
                            )
                        }
                    }

                    // Barra de acciones estilo Twitter: SOLO ICONOS (con conteo discreto si > 0, sin textos)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Comentar
                        TwitterIconAction(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Comentar",
                            count = post.commentCount,
                            tint = palette.textSecondary,
                            onClick = { onOpenComments(post) },
                            testTag = "comment_post_${post.id}"
                        )

                        // Repostear
                        TwitterIconAction(
                            icon = Icons.Outlined.Repeat,
                            contentDescription = "Repostear",
                            count = post.repostCount,
                            tint = if (post.repostOfPostId != null) palette.accentSecondary else palette.textSecondary,
                            onClick = { onOpenRepost(post) },
                            testTag = "repost_post_${post.id}"
                        )

                        // Me gusta
                        TwitterIconAction(
                            icon = if (post.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Me gusta",
                            count = post.likeCount,
                            tint = if (post.isLiked) palette.danger else palette.textSecondary,
                            iconScale = likeScale,
                            onClick = { onToggleLike(post) },
                            testTag = "like_post_${post.id}"
                        )

                        // Guardar
                        TwitterIconAction(
                            icon = if (post.isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Guardar",
                            count = 0,
                            tint = if (post.isSaved) palette.accent else palette.textSecondary,
                            onClick = { onToggleSave(post) },
                            testTag = "save_post_${post.id}"
                        )

                        // Enviar / Compartir
                        TwitterIconAction(
                            icon = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = "Enviar",
                            count = 0,
                            tint = palette.textSecondary,
                            onClick = { onShareText(post) },
                            testTag = "share_post_${post.id}"
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = palette.border.copy(alpha = 0.55f), thickness = 0.5.dp)
    }
}

@Composable
private fun TwitterIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    count: Int,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    testTag: String,
    iconScale: Float = 1f
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(19.dp)
                .scale(iconScale)
        )
        if (count > 0) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = tint
            )
        }
    }
}

@Composable
fun PostImageGrid(
    images: List<String>,
    onImageClick: (Int) -> Unit
) {
    val palette = LocalVigiliaPalette.current
    if (images.size == 1) {
        VigiliaImage(
            source = images.first(),
            contentDescription = "Fotografía del apunte",
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(0.5.dp, palette.border, RoundedCornerShape(14.dp))
                .clickable { onImageClick(0) }
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val rows = images.chunked(2)
            rows.forEachIndexed { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    pair.forEachIndexed { colIdx, uri ->
                        val flatIndex = rowIdx * 2 + colIdx
                        VigiliaImage(
                            source = uri,
                            contentDescription = "Fotografía ${flatIndex + 1} del apunte",
                            modifier = Modifier
                                .weight(1f)
                                .height(148.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(0.5.dp, palette.border, RoundedCornerShape(10.dp))
                                .clickable { onImageClick(flatIndex) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ImageViewerDialog(
    images: List<String>,
    initialIndex: Int,
    onSaveToDevice: (String) -> Unit,
    onShareImage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    var index by remember { mutableIntStateOf(initialIndex.coerceIn(0, (images.size - 1).coerceAtLeast(0))) }
    val current = images.getOrNull(index) ?: return

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = palette.bg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Cerrar visor",
                            tint = palette.textPrimary
                        )
                    }
                    Text(
                        text = "${index + 1} de ${images.size}",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                    Row {
                        IconButton(onClick = { onSaveToDevice(current) }) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = "Guardar imagen en dispositivo",
                                tint = palette.textPrimary
                            )
                        }
                        IconButton(onClick = { onShareImage(current) }) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Compartir imagen",
                                tint = palette.textPrimary
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    VigiliaImage(
                        source = current,
                        contentDescription = "Vista ampliada ${index + 1}",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentScale = ContentScale.Fit
                    )
                    if (images.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { if (index > 0) index-- },
                                enabled = index > 0
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChevronLeft,
                                    contentDescription = "Imagen anterior",
                                    tint = if (index > 0) palette.textPrimary else palette.border
                                )
                            }
                            IconButton(
                                onClick = { if (index < images.lastIndex) index++ },
                                enabled = index < images.lastIndex
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChevronRight,
                                    contentDescription = "Imagen siguiente",
                                    tint = if (index < images.lastIndex) palette.textPrimary else palette.border
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepostSheet(
    post: PostItem,
    joinedGroups: List<GroupItem>,
    onConfirmRepost: (quote: String, targetGroupId: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    var quote by remember { mutableStateOf("") }
    var selectedGroupId by remember { mutableStateOf<String?>(null) }
    val creditAlias = post.originalAuthorAlias ?: post.authorAlias

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Repostear con crédito", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Se conservará el crédito visible a @$creditAlias.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            OutlinedTextField(
                value = quote,
                onValueChange = { quote = it },
                label = { Text("Añadir comentario o nota (opcional)") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )

            Text("Destino", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedGroupId = null }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selectedGroupId == null,
                    onClick = { selectedGroupId = null }
                )
                Text("En mi perfil y feed principal", style = MaterialTheme.typography.bodyMedium)
            }

            joinedGroups.filter { it.membershipStatus == MembershipStatus.ACTIVE }.forEach { group ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedGroupId = group.id }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedGroupId == group.id,
                        onClick = { selectedGroupId = group.id }
                    )
                    Text("Grupo: ${group.name}", style = MaterialTheme.typography.bodyMedium)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar", color = palette.textSecondary)
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onConfirmRepost(quote, selectedGroupId) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    )
                ) {
                    Text("Repostear")
                }
            }
        }
    }
}

@Composable
fun ReportDialog(
    targetLabel: String,
    onSubmit: (ReportReason, String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    var selectedReason by remember { mutableStateOf(ReportReason.DANGEROUS_INGESTION) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = { Text("Reportar $targetLabel") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportReason.entries.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason }
                        )
                        Text(reason.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Detalle breve (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, details) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.danger,
                    contentColor = palette.onAccent
                )
            ) {
                Text("Enviar reporte")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePickerSheet(
    currentTheme: AppThemeMode,
    onSelectTheme: (AppThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Tema visual del cuaderno", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Se aplica de inmediato y se guarda en tu dispositivo.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            AppThemeMode.entries.forEach { mode ->
                val selected = mode == currentTheme
                val modePalette = com.example.ui.theme.paletteFor(mode)
                Surface(
                    onClick = { onSelectTheme(mode) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_option_${mode.id}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) palette.accentMuted else palette.surfaceElevated,
                    border = BorderStroke(1.dp, if (selected) palette.accent else palette.border)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(modePalette.bg)
                                    .border(1.dp, modePalette.border, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(modePalette.accent)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = mode.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Tema activo",
                                tint = palette.accent
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuidelinesSheet(onDismiss: () -> Unit) {
    val palette = LocalVigiliaPalette.current
    val rules = listOf(
        "Cuidado físico y rigor: no recomendamos ingestión de plantas tóxicas, aceites esenciales sin diluir ni sustituir atención médica.",
        "Cero estafas: prohibido vender limpias milagrosas, amenazas de maldición o promesas médicas/financieras.",
        "Privacidad y alias: respeta la identidad de cada integrante. Se prohíbe el doxxing o publicar datos reales sin permiso.",
        "Convivencia: dialoga con respeto entre distintas corrientes. No se tolera acoso ni hostigamiento.",
        "Crédito visible: usa el botón Repostear para compartir apuntes ajenos conservando siempre a su autor original."
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Normas de la comunidad", style = MaterialTheme.typography.headlineSmall)
            rules.forEachIndexed { i, rule ->
                Text(
                    text = "${i + 1}. $rule",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            }
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 16.dp)
            ) {
                Text("Entendido")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(
    post: PostItem,
    comments: List<PostCommentItem>,
    currentUserId: String,
    onAddComment: (String, onAdded: () -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    var commentText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Respuestas a @${post.authorAlias}",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Text(
                text = post.content,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            HorizontalDivider(color = palette.border)

            if (comments.isEmpty()) {
                Text(
                    text = "Sin comentarios. Sé el primero en escribir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(comments, key = { it.id }) { comment ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            UserAvatar(
                                alias = comment.authorAlias,
                                avatarUri = comment.authorAvatarUri,
                                size = 32.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "@${comment.authorAlias}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "· ${formatRelativeTimeEs(comment.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                                Text(
                                    text = comment.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                            }
                            if (comment.authorId == currentUserId) {
                                IconButton(onClick = { onDeleteComment(comment.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Eliminar comentario",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = { Text("Escribe una respuesta...") },
                    maxLines = 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_sheet_input")
                )
                IconButton(
                    onClick = {
                        onAddComment(commentText) { commentText = "" }
                    },
                    enabled = commentText.isNotBlank(),
                    modifier = Modifier.testTag("comment_sheet_send")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = "Publicar respuesta",
                        tint = if (commentText.isNotBlank()) palette.accent else palette.textSecondary
                    )
                }
            }
        }
    }
}

fun formatRelativeTimeEs(timestamp: Long): String {
    val diffMs = (System.currentTimeMillis() - timestamp).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        minutes < 2L -> "Ahora"
        minutes < 60L -> "${minutes}m"
        hours < 24L -> "${hours}h"
        days == 1L -> "1d"
        else -> "${days}d"
    }
}

fun formatClp(amount: Int): String {
    val formatter = NumberFormat.getIntegerInstance(Locale("es", "CL"))
    return "$${formatter.format(amount)} CLP"
}

@Composable
fun UserRoleSelector(
    selectedRole: UserRole,
    onSelectRole: (UserRole) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVigiliaPalette.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Tipo de perfil",
            style = MaterialTheme.typography.labelLarge,
            color = palette.textPrimary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UserRole.entries.forEach { role ->
                val isSelected = selectedRole == role
                Surface(
                    onClick = { onSelectRole(role) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) palette.accentMuted else palette.surfaceElevated,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 0.75.dp,
                        color = if (isSelected) palette.accent else palette.border
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("role_option_${role.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = role.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (role == UserRole.CLIENT) "Busco servicios" else "Ofrezco servicios",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VerifiedProviderBadge(
    status: VerificationStatus = VerificationStatus.VERIFIED,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalVigiliaPalette.current
    val style = when (status) {
        VerificationStatus.VERIFIED -> VerificationBadgeStyle(
            bg = palette.accentMuted,
            border = palette.accentSecondary.copy(alpha = 0.6f),
            fg = palette.accentSecondary,
            label = "Verificado/a"
        )
        VerificationStatus.PENDING -> VerificationBadgeStyle(
            bg = palette.surfaceElevated,
            border = palette.border,
            fg = palette.textSecondary,
            label = "En revisión"
        )
        VerificationStatus.REJECTED -> VerificationBadgeStyle(
            bg = palette.danger.copy(alpha = 0.12f),
            border = palette.danger.copy(alpha = 0.45f),
            fg = palette.danger,
            label = "Rechazada"
        )
        VerificationStatus.NONE -> VerificationBadgeStyle(
            bg = palette.surfaceElevated,
            border = palette.border,
            fg = palette.textSecondary,
            label = "Sin verificar"
        )
    }

    val bg = style.bg
    val border = style.border
    val fg = style.fg
    val textLabel = style.label

    if (compact && status == VerificationStatus.VERIFIED) {
        Icon(
            imageVector = Icons.Outlined.Verified,
            contentDescription = "Prestador verificado",
            tint = fg,
            modifier = modifier.size(16.dp)
        )
        return
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(0.5.dp, border),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (status == VerificationStatus.VERIFIED) {
                Icon(
                    imageVector = Icons.Outlined.Verified,
                    contentDescription = "Prestador verificado",
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = textLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg
            )
        }
    }
}

@Composable
fun VerificationRequestDialog(
    initialSpecialty: String,
    initialNote: String,
    isResubmit: Boolean,
    onSubmit: (specialty: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    var specialty by remember(initialSpecialty) { mutableStateOf(initialSpecialty) }
    var note by remember(initialNote) { mutableStateOf(initialNote) }
    val errorHint = validateVerificationRequest(specialty, note)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Verified,
                    contentDescription = null,
                    tint = palette.accentSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Text(if (isResubmit) "Reenviar verificación" else "Solicitar perfil verificado")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Un moderador revisará tus referencias antes de activar la insignia verificada en tus mentorías, lecturas, talleres y rituales.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                OutlinedTextField(
                    value = specialty,
                    onValueChange = { specialty = it },
                    label = { Text("Especialidad principal") },
                    placeholder = { Text("Ej. Tarot terapéutico, herbolaria, talleres") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("verification_specialty_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Experiencia y referencias") },
                    placeholder = { Text("Trayectoria, formación, enlaces o forma de trabajo ética...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("verification_note_input")
                )
                if (errorHint != null) {
                    Text(
                        text = errorHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentSecondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(specialty.trim(), note.trim()) },
                enabled = errorHint == null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                modifier = Modifier.testTag("verification_submit_button")
            ) {
                Text("Enviar solicitud")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

private data class VerificationBadgeStyle(
    val bg: androidx.compose.ui.graphics.Color,
    val border: androidx.compose.ui.graphics.Color,
    val fg: androidx.compose.ui.graphics.Color,
    val label: String
)


