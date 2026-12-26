package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Person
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.PostItem
import com.example.domain.model.RitualServiceItem
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.domain.model.VerificationStatus
import com.example.domain.model.formatDurationEs
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedProviderBadge
import com.example.ui.components.VigiliaImage
import com.example.ui.components.formatClp
import com.example.ui.theme.LocalVigiliaPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserQuickActionSheet(
    alias: String,
    practice: String,
    role: UserRole,
    bio: String,
    avatarUri: String?,
    showMessageAction: Boolean,
    onViewProfile: () -> Unit,
    onSendMessage: () -> Unit,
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
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                UserAvatar(
                    alias = alias,
                    avatarUri = avatarUri,
                    size = 56.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "@$alias",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        UserRoleBadge(role = role)
                    }
                    if (practice.isNotBlank()) {
                        Text(
                            text = practice,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (bio.isNotBlank()) {
                        Text(
                            text = bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onViewProfile()
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.75.dp, palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_action_view_profile")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Ver perfil")
                }

                if (showMessageAction) {
                    Button(
                        onClick = {
                            onDismiss()
                            onSendMessage()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_action_send_dm")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Enviar mensaje")
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    user: UserProfile,
    currentUserId: String,
    userPosts: List<PostItem>,
    onBack: () -> Unit,
    onSendMessage: () -> Unit,
    onToggleLike: (PostItem) -> Unit,
    onOpenComments: (PostItem) -> Unit,
    onToggleSave: (PostItem) -> Unit,
    onOpenRepost: (PostItem) -> Unit,
    onShareText: (PostItem) -> Unit,
    onOpenImages: (List<String>, Int) -> Unit,
    onEditPost: (PostItem) -> Unit,
    onDeletePost: (PostItem) -> Unit,
    onReportPost: (PostItem) -> Unit,
    onReportUser: () -> Unit,
    onBlockUser: () -> Unit,
    onEmitMessage: (String) -> Unit,
    userServices: List<RitualServiceItem> = emptyList(),
    onRequestService: (RitualServiceItem) -> Unit = {}
) {
    val palette = LocalVigiliaPalette.current
    val context = LocalContext.current
    val isOwn = user.id == currentUserId
    var menuExpanded by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = palette.bg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "@${user.alias}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("public_profile_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                actions = {
                    if (!isOwn) {
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "Más opciones"
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                containerColor = palette.surfaceElevated
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Reportar perfil", color = palette.textPrimary) },
                                    onClick = {
                                        menuExpanded = false
                                        onReportUser()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Bloquear a @${user.alias}", color = palette.danger) },
                                    onClick = {
                                        menuExpanded = false
                                        onBlockUser()
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.bg,
                    titleContentColor = palette.textPrimary,
                    navigationIconContentColor = palette.textPrimary,
                    actionIconContentColor = palette.textPrimary
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(palette.accentMuted, palette.surface)
                                    )
                                )
                        ) {
                            if (!user.coverUri.isNullOrBlank()) {
                                VigiliaImage(
                                    source = user.coverUri,
                                    contentDescription = "Portada de @${user.alias}",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(palette.bg)
                                        .border(2.dp, palette.bg, CircleShape)
                                ) {
                                    UserAvatar(
                                        alias = user.alias,
                                        avatarUri = user.avatarUri,
                                        size = 72.dp
                                    )
                                }

                                if (!isOwn) {
                                    Button(
                                        onClick = onSendMessage,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.accent,
                                            contentColor = palette.onAccent
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("public_profile_send_dm")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ChatBubbleOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Enviar mensaje")
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "@${user.alias}",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary
                                    )
                                    UserRoleBadge(role = user.role)
                                    if (user.isVerifiedPractitioner) {
                                        VerifiedProviderBadge(status = VerificationStatus.VERIFIED)
                                    }
                                }
                                if (user.isVerifiedPractitioner && user.verificationSpecialty.isNotBlank()) {
                                    Text(
                                        text = "Especialidad verificada: ${user.verificationSpecialty}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.accentSecondary
                                    )
                                }
                                if (user.practice.isNotBlank()) {
                                    Text(
                                        text = user.practice,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.accentSecondary
                                    )
                                }
                                if (user.role == UserRole.PRACTITIONER) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (user.availability.acceptingBookings) {
                                            palette.accentMuted.copy(alpha = 0.55f)
                                        } else {
                                            palette.surfaceElevated
                                        },
                                        border = BorderStroke(
                                            0.5.dp,
                                            if (user.availability.acceptingBookings) {
                                                palette.accent.copy(alpha = 0.4f)
                                            } else {
                                                palette.border
                                            }
                                        ),
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .testTag("public_profile_availability_badge")
                                    ) {
                                        Text(
                                            text = if (user.availability.acceptingBookings) {
                                                "Agenda abierta · ${user.availability.summaryLabel}"
                                            } else {
                                                "Agenda en pausa temporalmente"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (user.availability.acceptingBookings) {
                                                palette.accentSecondary
                                            } else {
                                                palette.textSecondary
                                            },
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                if (user.bio.isNotBlank()) {
                                    Text(
                                        text = user.bio,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = user.followersCount.toString(),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "seguidores",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = user.followingCount.toString(),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "siguiendo",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }

                            user.links.forEach { link ->
                                Row(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val normalized = if (link.startsWith("http")) link else "https://$link"
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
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
                                        contentDescription = null,
                                        tint = palette.accentSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = link,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.accentSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (user.role == UserRole.PRACTITIONER && userServices.isNotEmpty()) {
                            HorizontalDivider(color = palette.border, thickness = 0.5.dp)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Servicios ofrecidos (${userServices.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.accentSecondary
                                )

                                userServices.forEach { service ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = palette.surface,
                                        border = BorderStroke(0.5.dp, palette.border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("public_profile_service_${service.id}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = service.title,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = palette.surfaceElevated,
                                                    border = BorderStroke(0.5.dp, palette.border)
                                                ) {
                                                    Text(
                                                        text = service.ritualType.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.textSecondary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = service.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val metaParts = listOfNotNull(
                                                formatDurationEs(service.durationMinutes).takeIf { it.isNotBlank() },
                                                service.modality.takeIf { it.isNotBlank() }
                                            )
                                            if (metaParts.isNotEmpty()) {
                                                Text(
                                                    text = metaParts.joinToString(" · "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textSecondary
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = formatClp(service.priceClp),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.accentSecondary
                                                )
                                                if (!isOwn) {
                                                    Button(
                                                        onClick = { onRequestService(service) },
                                                        shape = RoundedCornerShape(50),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = palette.accent,
                                                            contentColor = palette.onAccent
                                                        ),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("public_profile_request_${service.id}")
                                                    ) {
                                                        Text("Contratar", fontWeight = FontWeight.SemiBold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = palette.border, thickness = 0.5.dp)

                        Text(
                            text = "Apuntes públicos (${userPosts.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }

                if (userPosts.isEmpty()) {
                    item {
                        Text(
                            text = "Todavía no tiene apuntes públicos.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                        )
                    }
                } else {
                    items(userPosts, key = { it.id }) { post ->
                        PostCard(
                            post = post,
                            currentUserId = currentUserId,
                            onToggleLike = onToggleLike,
                            onOpenComments = onOpenComments,
                            onToggleSave = onToggleSave,
                            onOpenRepost = onOpenRepost,
                            onShareText = onShareText,
                            onOpenImages = onOpenImages,
                            onFilterByAuthor = {},
                            onEditPost = onEditPost,
                            onDeletePost = onDeletePost,
                            onReportPost = onReportPost,
                            onBlockUser = { _, _ -> onBlockUser() }
                        )
                    }
                }
            }
        }
    }
}
