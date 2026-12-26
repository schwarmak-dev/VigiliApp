package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.DirectConversationItem
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalVigiliaPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectMessagesInboxScreen(
    currentUserId: String,
    conversations: List<DirectConversationItem>,
    availableUsers: List<UserProfile>,
    onBack: () -> Unit,
    onOpenConversation: (otherUserId: String) -> Unit
) {
    val palette = LocalVigiliaPalette.current
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showNewChatSheet by remember { mutableStateOf(false) }

    BackHandler {
        if (searchExpanded) {
            searchQuery = ""
            searchExpanded = false
        } else {
            onBack()
        }
    }

    val cleanQuery = searchQuery.trim()
    val filtered = remember(conversations, cleanQuery) {
        if (cleanQuery.isBlank()) conversations
        else conversations.filter { conv ->
            conv.otherAlias.contains(cleanQuery, ignoreCase = true) ||
                conv.otherPractice.contains(cleanQuery, ignoreCase = true) ||
                conv.lastMessagePreview.contains(cleanQuery, ignoreCase = true)
        }
    }

    val totalUnread = remember(conversations) { conversations.sumOf { it.unreadCount } }

    Scaffold(
        containerColor = palette.bg,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Mensajes",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (totalUnread > 0) {
                                    "$totalUnread sin leer · ${conversations.size} chats"
                                } else {
                                    "${conversations.size} conversación${if (conversations.size == 1) "" else "es"}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("dm_inbox_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Volver"
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                if (searchExpanded) {
                                    searchQuery = ""
                                    searchExpanded = false
                                } else {
                                    searchExpanded = true
                                }
                            },
                            modifier = Modifier.testTag("dm_search_toggle")
                        ) {
                            Icon(
                                imageVector = if (searchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                                contentDescription = if (searchExpanded) "Cerrar búsqueda" else "Buscar mensajes"
                            )
                        }
                        IconButton(
                            onClick = { showNewChatSheet = true },
                            modifier = Modifier.testTag("dm_new_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Nuevo mensaje directo"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = palette.bg,
                        titleContentColor = palette.textPrimary,
                        navigationIconContentColor = palette.textPrimary,
                        actionIconContentColor = palette.textPrimary
                    )
                )

                AnimatedVisibility(
                    visible = searchExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar por alias o mensaje...") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("dm_search_clear")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Limpiar búsqueda",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                            .testTag("dm_search_input")
                    )
                }

                HorizontalDivider(color = palette.border, thickness = 0.5.dp)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (cleanQuery.isNotBlank()) Icons.Outlined.Search else Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = if (cleanQuery.isNotBlank()) {
                            "Sin resultados para \"$cleanQuery\""
                        } else {
                            "Aún no tienes mensajes privados"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (cleanQuery.isNotBlank()) {
                            "Prueba con otro alias o palabra."
                        } else {
                            "Toca + arriba o toca un usuario dentro de un grupo para iniciar un chat."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    if (cleanQuery.isNotBlank()) {
                        TextButton(onClick = { searchQuery = "" }) {
                            Text("Limpiar búsqueda", color = palette.accentSecondary)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 660.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filtered, key = { it.conversationKey }) { conv ->
                        DirectConversationRow(
                            conversation = conv,
                            isLastFromMe = conv.lastMessageSenderId == currentUserId,
                            onClick = { onOpenConversation(conv.otherUserId) }
                        )
                    }
                }
            }
        }
    }

    if (showNewChatSheet) {
        val candidates = remember(availableUsers, currentUserId) {
            availableUsers.filter { it.id != currentUserId }.sortedBy { it.alias.lowercase() }
        }
        ModalBottomSheet(
            onDismissRequest = { showNewChatSheet = false },
            containerColor = palette.surface,
            contentColor = palette.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Nuevo mensaje privado",
                    style = MaterialTheme.typography.headlineSmall
                )
                if (candidates.isEmpty()) {
                    Text(
                        text = "No hay otros usuarios disponibles en este momento.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(candidates, key = { it.id }) { user ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        showNewChatSheet = false
                                        onOpenConversation(user.id)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                                    .testTag("dm_pick_user_${user.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                UserAvatar(alias = user.alias, avatarUri = user.avatarUri, size = 42.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "@${user.alias}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        UserRoleBadge(role = user.role)
                                    }
                                    if (user.practice.isNotBlank()) {
                                        Text(
                                            text = user.practice,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun DirectConversationRow(
    conversation: DirectConversationItem,
    isLastFromMe: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val hasUnread = conversation.unreadCount > 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("dm_conversation_${conversation.otherUserId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatar(
                alias = conversation.otherAlias,
                avatarUri = conversation.otherAvatarUri,
                size = 48.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "@${conversation.otherAlias}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        UserRoleBadge(role = conversation.otherRole)
                    }
                    Text(
                        text = formatGroupInboxTimeEs(conversation.lastMessageAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasUnread) palette.accentSecondary else palette.textSecondary,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isLastFromMe) {
                            Icon(
                                imageVector = if (conversation.lastMessageIsRead) {
                                    Icons.Outlined.DoneAll
                                } else {
                                    Icons.Outlined.Done
                                },
                                contentDescription = if (conversation.lastMessageIsRead) "Leído" else "Enviado",
                                tint = if (conversation.lastMessageIsRead) palette.accentSecondary else palette.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (isLastFromMe) "Tú: ${conversation.lastMessagePreview}" else conversation.lastMessagePreview,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (hasUnread) FontWeight.Medium else FontWeight.Normal
                            ),
                            color = if (hasUnread) palette.textPrimary else palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (hasUnread) {
                        Spacer(Modifier.size(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.accentSecondary)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = conversation.unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.bg
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(
            color = palette.border,
            thickness = 0.5.dp,
            modifier = Modifier.padding(start = 76.dp)
        )
    }
}

@Composable
internal fun UserRoleBadge(role: UserRole) {
    val palette = LocalVigiliaPalette.current
    val isPractitioner = role == UserRole.PRACTITIONER
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isPractitioner) palette.accentMuted else palette.surfaceElevated,
        border = BorderStroke(
            width = 0.5.dp,
            color = if (isPractitioner) palette.accent.copy(alpha = 0.45f) else palette.border
        )
    ) {
        Text(
            text = role.badgeLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = if (isPractitioner) palette.accent else palette.textSecondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}
