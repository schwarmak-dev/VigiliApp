package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.media.ImageHelper
import com.example.ui.components.CompactProviderBar
import com.example.domain.model.PostItem
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.domain.model.VerificationStatus
import com.example.ui.components.AvatarSelectorSection
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.UserRoleSelector
import com.example.ui.components.VerificationRequestDialog
import com.example.ui.components.VerifiedProviderBadge
import com.example.ui.components.VigiliaImage
import com.example.ui.components.rememberMediaPickerController
import com.example.ui.theme.LocalVigiliaPalette
import com.example.ui.theme.vigiliaPressScale
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ProfileScreen(
    user: UserProfile,
    allPosts: List<PostItem>,
    savedPosts: List<PostItem>,
    onUpdateProfile: (
        alias: String,
        bio: String,
        practice: String,
        role: UserRole,
        avatarUri: String?,
        coverUri: String?,
        links: List<String>,
        onDone: () -> Unit
    ) -> Unit,
    onOpenSettings: () -> Unit,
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
    onEmitMessage: (String) -> Unit,
    myServicesCount: Int = 0,
    pendingReceivedRequestsCount: Int = 0,
    onQuickPublishService: () -> Unit = {},
    onOpenRitualRequests: () -> Unit = {},
    onOpenProviderDashboard: () -> Unit = {},
    onSubmitVerification: (specialty: String, note: String, onSubmitted: () -> Unit) -> Unit = { _, _, done -> done() },
    onOpenDailyCard: (() -> Unit)? = null
) {
    val palette = LocalVigiliaPalette.current
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showVerificationDialog by remember { mutableStateOf(false) }

    val myOriginals = remember(allPosts, user.id) {
        allPosts.filter { it.authorId == user.id && it.repostOfPostId == null }
    }
    val myReposts = remember(allPosts, user.id) {
        allPosts.filter { it.authorId == user.id && it.repostOfPostId != null }
    }

    val tabPosts = when (selectedTab) {
        0 -> myOriginals
        1 -> myReposts
        else -> savedPosts
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 660.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Portada compacta + Avatar superpuesto + Estadísticas estilo Instagram
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                    ) {
                        if (!user.coverUri.isNullOrBlank()) {
                            VigiliaImage(
                                source = user.coverUri,
                                contentDescription = "Portada del perfil",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { onOpenImages(listOf(user.coverUri), 0) },
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(palette.surfaceElevated, palette.surface, palette.bg)
                                        )
                                    )
                            )
                        }
                        HorizontalDivider(
                            color = palette.border,
                            thickness = 0.5.dp,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )

                        // Botón de configuraciones arriba a la derecha
                        Surface(
                            onClick = onOpenSettings,
                            shape = CircleShape,
                            color = palette.bg.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(48.dp)
                                .vigiliaPressScale(0.90f)
                                .testTag("profile_settings_icon_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "Configuración",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Fila de Avatar (superpuesto ligeramente) + Contadores tipo Instagram
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(y = (-24).dp)
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(palette.bg)
                                .padding(3.dp)
                        ) {
                            UserAvatar(
                                alias = user.alias,
                                avatarUri = user.avatarUri,
                                size = 74.dp
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 8.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ProfileStatItem(
                                count = myOriginals.size,
                                label = "Publicaciones",
                                onClick = { selectedTab = 0 }
                            )
                            ProfileStatItem(
                                count = user.followersCount,
                                label = "Seguidores"
                            )
                            ProfileStatItem(
                                count = user.followingCount,
                                label = "Siguiendo"
                            )
                        }
                    }

                    // Alias, práctica, bio y links
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "@${user.alias}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.surfaceElevated,
                                border = BorderStroke(0.5.dp, palette.border)
                            ) {
                                Text(
                                    text = user.role.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (user.role == UserRole.PRACTITIONER) palette.accentSecondary else palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            if (user.isVerifiedPractitioner) {
                                VerifiedProviderBadge(status = VerificationStatus.VERIFIED)
                            }
                            if (user.practice.isNotBlank()) {
                                Text(
                                    text = "· ${user.practice}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (user.bio.isNotBlank()) {
                            Text(
                                text = user.bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        if (user.links.isNotEmpty()) {
                            Column(
                                modifier = Modifier.padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                user.links.forEach { rawLink ->
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                val normalized = if (
                                                    rawLink.startsWith("http://", ignoreCase = true) ||
                                                    rawLink.startsWith("https://", ignoreCase = true)
                                                ) {
                                                    rawLink
                                                } else {
                                                    "https://$rawLink"
                                                }
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
                                                    )
                                                }.onFailure {
                                                    onEmitMessage("No se pudo abrir el enlace.")
                                                }
                                            }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Link,
                                            contentDescription = "Enlace",
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = rawLink.removePrefix("https://").removePrefix("http://"),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.accentSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        // Editar perfil + acceso discreto a la Carta del día
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.5.dp, palette.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .vigiliaPressScale(0.965f)
                                    .testTag("edit_profile_button")
                            ) {
                                Text("Editar perfil", color = palette.textPrimary)
                            }
                            if (onOpenDailyCard != null) {
                                Surface(
                                    onClick = onOpenDailyCard,
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.surface,
                                    border = BorderStroke(0.5.dp, palette.accentSecondary.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .vigiliaPressScale(0.92f, enableHaptic = true)
                                        .testTag("profile_daily_card_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Style,
                                            contentDescription = "Carta del día",
                                            tint = palette.accentSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (user.role == UserRole.PRACTITIONER) {
                            Spacer(Modifier.height(8.dp))
                            CompactProviderBar(
                                myServicesCount = myServicesCount,
                                pendingReceivedCount = pendingReceivedRequestsCount,
                                verificationStatus = user.verificationStatus,
                                onPublishClick = onQuickPublishService,
                                onOpenRequestsClick = onOpenRitualRequests,
                                onOpenDashboardClick = onOpenProviderDashboard,
                                onRequestVerificationClick = { showVerificationDialog = true },
                                testTagPrefix = "profile_provider_bar"
                            )
                        }
                    }
                }
            }

            // Pestañas estilo Instagram
            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = palette.bg,
                    contentColor = palette.textPrimary,
                    divider = { HorizontalDivider(color = palette.border, thickness = 0.5.dp) }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.GridOn,
                                contentDescription = "Publicaciones",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Repeat,
                                contentDescription = "Reposts",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkBorder,
                                contentDescription = "Guardados",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )
                }
            }

            if (tabPosts.isEmpty()) {
                item {
                    Text(
                        text = when (selectedTab) {
                            0 -> "Todavía no publicaste apuntes propios."
                            1 -> "Aún no reposteaste ningún apunte."
                            else -> "Todavía no guardaste ningún apunte."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            } else {
                items(tabPosts, key = { "profile_${selectedTab}_${it.id}" }) { post ->
                    PostCard(
                        post = post,
                        currentUserId = user.id,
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
                        onBlockUser = onBlockUser
                    )
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            user = user,
            onSave = { alias, bio, practice, role, avatar, cover, links ->
                onUpdateProfile(alias, bio, practice, role, avatar, cover, links) {
                    showEditDialog = false
                }
            },
            onDismiss = { showEditDialog = false },
            onEmitError = onEmitMessage
        )
    }

    if (showVerificationDialog) {
        VerificationRequestDialog(
            initialSpecialty = user.verificationSpecialty.ifBlank { user.practice },
            initialNote = user.verificationNote,
            isResubmit = user.verificationStatus == VerificationStatus.REJECTED,
            onSubmit = { specialty, note ->
                onSubmitVerification(specialty, note) {
                    showVerificationDialog = false
                }
            },
            onDismiss = { showVerificationDialog = false }
        )
    }
}

@Composable
private fun ProfileStatItem(
    count: Int,
    label: String,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalVigiliaPalette.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
    }
}

@Composable
private fun EditProfileDialog(
    user: UserProfile,
    onSave: (
        alias: String,
        bio: String,
        practice: String,
        role: UserRole,
        avatarUri: String?,
        coverUri: String?,
        links: List<String>
    ) -> Unit,
    onDismiss: () -> Unit,
    onEmitError: (String) -> Unit
) {
    val palette = LocalVigiliaPalette.current
    var alias by remember { mutableStateOf(user.alias) }
    var practice by remember { mutableStateOf(user.practice) }
    var bio by remember { mutableStateOf(user.bio) }
    var role by remember { mutableStateOf(user.role) }
    var avatarUri by remember { mutableStateOf(user.avatarUri) }
    var coverUri by remember { mutableStateOf(user.coverUri) }
    var links by remember { mutableStateOf(user.links) }
    var newLinkInput by remember { mutableStateOf("") }
    var mediaError by remember { mutableStateOf<String?>(null) }
    var pendingCoverCropSource by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberMediaPickerController(
        maxItems = 1,
        onImagesAdded = { uris ->
            mediaError = null
            avatarUri = uris.firstOrNull()
        },
        onError = { msg ->
            mediaError = msg
            onEmitError(msg)
        }
    )

    val coverPicker = rememberMediaPickerController(
        maxItems = 1,
        onImagesAdded = { uris ->
            mediaError = null
            pendingCoverCropSource = uris.firstOrNull()
        },
        onError = { msg ->
            mediaError = msg
            onEmitError(msg)
        }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = { Text("Editar perfil") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!mediaError.isNullOrBlank()) {
                    Text(
                        text = mediaError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.danger
                    )
                }
                // Portada con encuadre y botón basurero
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Foto de portada", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    if (!coverUri.isNullOrBlank()) {
                        IconButton(
                            onClick = { coverUri = null },
                            modifier = Modifier.testTag("delete_cover_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Borrar foto de portada",
                                tint = palette.danger
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(0.75.dp, palette.border, RoundedCornerShape(10.dp))
                ) {
                    if (!coverUri.isNullOrBlank()) {
                        VigiliaImage(
                            source = coverUri!!,
                            contentDescription = "Portada actual",
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { pendingCoverCropSource = coverUri },
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(palette.surfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Sin portada", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { coverPicker.launchGallery() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Galería")
                    }
                    OutlinedButton(
                        onClick = { coverPicker.launchCamera() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cámara")
                    }
                    if (!coverUri.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { pendingCoverCropSource = coverUri },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Crop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Encuadrar")
                        }
                    }
                }

                // Avatar circular (predefinidos o propio)
                AvatarSelectorSection(
                    alias = alias,
                    selectedAvatarUri = avatarUri,
                    onSelectAvatar = { avatarUri = it },
                    onPickGallery = { avatarPicker.launchGallery() },
                    onTakeCamera = { avatarPicker.launchCamera() }
                )

                UserRoleSelector(
                    selectedRole = role,
                    onSelectRole = { role = it }
                )

                OutlinedTextField(
                    value = alias,
                    onValueChange = { alias = it },
                    label = { Text("Alias público") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = practice,
                    onValueChange = { practice = it },
                    label = { Text("Práctica / corriente (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Descripción de bio") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                // Enlaces adjuntos
                Text("Enlaces (${links.size}/5)", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                links.forEachIndexed { idx, link ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = link,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { links = links.toMutableList().also { it.removeAt(idx) } }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Quitar enlace",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (links.size < 5) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = newLinkInput,
                            onValueChange = { newLinkInput = it },
                            placeholder = { Text("https://tu-enlace.com") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val clean = newLinkInput.trim()
                                if (clean.isNotBlank() && !links.contains(clean)) {
                                    links = links + clean
                                    newLinkInput = ""
                                }
                            },
                            enabled = newLinkInput.isNotBlank()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Añadir enlace",
                                tint = if (newLinkInput.isNotBlank()) palette.accent else palette.textSecondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pending = newLinkInput.trim()
                    val finalLinks = if (pending.isNotBlank() && links.size < 5 && !links.contains(pending)) {
                        links + pending
                    } else {
                        links
                    }
                    onSave(alias, bio, practice, role, avatarUri, coverUri, finalLinks)
                },
                enabled = alias.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                )
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )

    pendingCoverCropSource?.let { cropSource ->
        CoverCropDialog(
            source = cropSource,
            onConfirm = { croppedPath ->
                coverUri = croppedPath
                pendingCoverCropSource = null
            },
            onError = { msg ->
                mediaError = msg
                onEmitError(msg)
                pendingCoverCropSource = null
            },
            onDismiss = { pendingCoverCropSource = null }
        )
    }
}

@Composable
private fun CoverCropDialog(
    source: String,
    onConfirm: (String) -> Unit,
    onError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var previewBitmap by remember(source) { mutableStateOf<Bitmap?>(null) }
    var loadFailed by remember(source) { mutableStateOf(false) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember(source) { mutableFloatStateOf(1f) }
    var pan by remember(source) { mutableStateOf(Offset.Zero) }
    var isCropping by remember { mutableStateOf(false) }

    LaunchedEffect(source) {
        val loaded = ImageHelper.loadCropPreviewBitmap(context, source)
        if (loaded == null) {
            loadFailed = true
        } else {
            previewBitmap = loaded
        }
    }

    fun clampPan(rawPan: Offset, currentZoom: Float, bmp: Bitmap?, vp: IntSize): Offset {
        if (bmp == null || vp.width <= 0 || vp.height <= 0) return Offset.Zero
        val imgW = bmp.width.toFloat().coerceAtLeast(1f)
        val imgH = bmp.height.toFloat().coerceAtLeast(1f)
        val vw = vp.width.toFloat()
        val vh = vp.height.toFloat()
        val baseScale = maxOf(vw / imgW, vh / imgH)
        val dispW = imgW * baseScale * currentZoom
        val dispH = imgH * baseScale * currentZoom
        val maxX = ((dispW - vw) / 2f).coerceAtLeast(0f)
        val maxY = ((dispH - vh) / 2f).coerceAtLeast(0f)
        return Offset(
            x = rawPan.x.coerceIn(-maxX, maxX),
            y = rawPan.y.coerceIn(-maxY, maxY)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            border = BorderStroke(0.5.dp, palette.border),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Encuadrar portada",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = "Arrastra la imagen o ajusta el zoom para elegir el recuadro exacto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2.8f)
                        .clip(RoundedCornerShape(12.dp))
                        .clipToBounds()
                        .background(Color.Black)
                        .onSizeChanged { viewportSize = it }
                        .pointerInput(previewBitmap, viewportSize) {
                            detectTransformGestures { _, panDelta, zoomDelta, _ ->
                                val nextZoom = (zoom * zoomDelta).coerceIn(1f, 4f)
                                val nextPan = clampPan(pan + panDelta, nextZoom, previewBitmap, viewportSize)
                                zoom = nextZoom
                                pan = nextPan
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Vista previa para encuadrar portada",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = zoom
                                    scaleY = zoom
                                    translationX = pan.x
                                    translationY = pan.y
                                }
                        )
                    } else if (loadFailed) {
                        Text(
                            text = "No se pudo cargar la imagen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.danger
                        )
                    } else {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = palette.accent,
                            strokeWidth = 2.dp
                        )
                    }

                    // Guías sutiles de encuadre del recuadro activo
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val thirdW = size.width / 3f
                        val thirdH = size.height / 3f
                        val guideColor = Color.White.copy(alpha = 0.25f)
                        drawLine(guideColor, Offset(thirdW, 0f), Offset(thirdW, size.height), strokeWidth = 1.dp.toPx())
                        drawLine(guideColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), strokeWidth = 1.dp.toPx())
                        drawLine(guideColor, Offset(0f, thirdH), Offset(size.width, thirdH), strokeWidth = 1.dp.toPx())
                        drawLine(guideColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), strokeWidth = 1.dp.toPx())
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(1.5.dp, palette.accent, RoundedCornerShape(12.dp))
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1fx", zoom),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                    Slider(
                        value = zoom,
                        onValueChange = { nextZoom ->
                            zoom = nextZoom
                            pan = clampPan(pan, nextZoom, previewBitmap, viewportSize)
                        },
                        valueRange = 1f..4f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.border
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            zoom = 1f
                            pan = Offset.Zero
                        }
                    ) {
                        Text("Centrar", color = palette.textSecondary)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isCropping
                    ) {
                        Text("Cancelar", color = palette.textSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (viewportSize.width <= 0 || viewportSize.height <= 0) return@Button
                            isCropping = true
                            scope.launch {
                                ImageHelper.cropCoverImage(
                                    context = context,
                                    source = source,
                                    viewportWidth = viewportSize.width.toFloat(),
                                    viewportHeight = viewportSize.height.toFloat(),
                                    zoom = zoom,
                                    panX = pan.x,
                                    panY = pan.y
                                ).onSuccess { cropped ->
                                    isCropping = false
                                    onConfirm(cropped)
                                }.onFailure { err ->
                                    isCropping = false
                                    onError(err.message ?: "No se pudo recortar la portada.")
                                }
                            }
                        },
                        enabled = previewBitmap != null && viewportSize.width > 0 && !isCropping,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier.testTag("crop_cover_accept_button")
                    ) {
                        Text(if (isCropping) "Aplicando..." else "Aceptar")
                    }
                }
            }
        }
    }
}

