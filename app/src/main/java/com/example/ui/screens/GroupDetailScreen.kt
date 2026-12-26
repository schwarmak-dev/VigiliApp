package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.media.VoicePlayerManager
import com.example.data.media.VoiceRecorderController
import com.example.data.media.VoiceRecordingResult
import com.example.data.media.VoiceRecordingState
import com.example.domain.model.GroupItem
import com.example.domain.model.GroupMemberItem
import com.example.domain.model.GroupMessageItem
import com.example.domain.model.MembershipStatus
import com.example.domain.model.MessageReactionSummary
import com.example.domain.model.ScheduledMessageItem
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.ui.components.PendingScheduledPill
import com.example.ui.components.PendingScheduledSheet
import com.example.ui.components.ScheduleMessageSheet
import com.example.ui.components.UserAvatar
import com.example.ui.components.VigiliaImage
import com.example.ui.components.VoiceMessageBubblePlayer
import com.example.ui.components.VoiceRecordingInlineBar
import com.example.ui.components.rememberMediaPickerController
import com.example.ui.theme.LocalVigiliaPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val QUICK_REACTIONS = listOf("❤️", "🕯️", "🌿", "✨", "🙏")

private sealed interface ChatListEntry {
    val stableKey: String

    data class DayHeader(
        override val stableKey: String,
        val label: String
    ) : ChatListEntry

    data class Bubble(
        val message: GroupMessageItem,
        val isFirstInGroup: Boolean,
        val isLastInGroup: Boolean
    ) : ChatListEntry {
        override val stableKey: String = message.id
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailScreen(
    group: GroupItem,
    currentUserId: String,
    allUsers: List<UserProfile>,
    members: List<GroupMemberItem>,
    messages: List<GroupMessageItem>,
    scheduledMessages: List<ScheduledMessageItem> = emptyList(),
    onBack: () -> Unit,
    onSendMessage: (
        content: String,
        imageUri: String?,
        replyTo: GroupMessageItem?,
        audioUri: String?,
        audioDurationMs: Long,
        onSent: () -> Unit
    ) -> Unit,
    onScheduleMessage: (
        content: String,
        imageUri: String?,
        audioUri: String?,
        audioDurationMs: Long,
        replyTo: GroupMessageItem?,
        scheduledAtMillis: Long,
        onScheduled: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, onScheduled -> onScheduled() },
    onSendScheduledNow: (String) -> Unit = {},
    onRescheduleMessage: (String, Long) -> Unit = { _, _ -> },
    onCancelScheduled: (String) -> Unit = {},
    onToggleReaction: (messageId: String, emoji: String) -> Unit,
    onTogglePin: (messageId: String, currentlyPinned: Boolean) -> Unit,
    onEditMessage: (messageId: String, newContent: String, onDone: () -> Unit) -> Unit,
    onDeleteMessage: (messageId: String) -> Unit,
    onReportMessage: (GroupMessageItem) -> Unit,
    onOpenImages: (List<String>, Int) -> Unit,
    onApproveMember: (userId: String) -> Unit,
    onRejectOrRemoveMember: (userId: String) -> Unit,
    onEditGroup: (name: String, description: String, focus: String, isApprovalRequired: Boolean, onDone: () -> Unit) -> Unit,
    onDeleteGroup: () -> Unit,
    onLeaveGroup: () -> Unit,
    onOpenUserProfile: (userId: String) -> Unit,
    onStartDirectMessage: (userId: String) -> Unit,
    onEmitMessage: (String) -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val recorder = remember { VoiceRecorderController(context.applicationContext) }
    val recordingState by recorder.state.collectAsStateWithLifecycle()
    DisposableEffect(Unit) {
        onDispose {
            recorder.cancel()
            VoicePlayerManager.stop()
        }
    }

    var messageText by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<String?>(null) }
    var replyingTo by remember { mutableStateOf<GroupMessageItem?>(null) }
    var editingMessage by remember { mutableStateOf<GroupMessageItem?>(null) }
    var showPinnedDrawer by remember { mutableStateOf(false) }
    var showMembersSheet by remember { mutableStateOf(false) }
    var showEditGroupDialog by remember { mutableStateOf(false) }
    var showDeleteGroupConfirm by remember { mutableStateOf(false) }
    var memberToRemove by remember { mutableStateOf<GroupMemberItem?>(null) }
    var activeMessageActions by remember { mutableStateOf<GroupMessageItem?>(null) }
    var highlightedMessageId by remember { mutableStateOf<String?>(null) }
    var selectedUserForSheetId by remember { mutableStateOf<String?>(null) }
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var activeSearchIndex by remember { mutableStateOf(-1) }
    var showScheduleSheet by remember { mutableStateOf(false) }
    var showPendingSheet by remember { mutableStateOf(false) }
    var pendingAudioForSchedule by remember { mutableStateOf<VoiceRecordingResult?>(null) }

    val sendAudioResult: (VoiceRecordingResult) -> Unit = { audio ->
        val replyTarget = replyingTo
        onSendMessage("", null, replyTarget, audio.filePath, audio.durationMs) {
            replyingTo = null
        }
    }

    val startRecordingAction: () -> Unit = {
        VoicePlayerManager.stop()
        recorder.start { maxReached ->
            sendAudioResult(maxReached)
        }.onFailure {
            onEmitMessage("No se pudo iniciar la grabación.")
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecordingAction()
        else onEmitMessage("Activa el permiso de micrófono para enviar notas de voz.")
    }

    val onMicTap: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) startRecordingAction()
        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    val usersById = remember(allUsers) { allUsers.associateBy { it.id } }

    val pinnedMessages = remember(messages) { messages.filter { it.isPinned }.reversed() }
    val chatEntries = remember(messages) { buildChatEntries(messages) }
    val matchingIds = remember(messages, searchQuery) {
        findMatchingMessageIds(
            items = messages.map { it.id to it.content },
            query = searchQuery
        )
    }
    val listState = rememberLazyListState()

    val lastMessageId = messages.lastOrNull()?.id
    LaunchedEffect(lastMessageId) {
        if (!isSearchActive && chatEntries.isNotEmpty()) {
            listState.animateScrollToItem(chatEntries.lastIndex)
        }
    }

    val scrollToMessage: (String) -> Unit = { targetId ->
        val entryIndex = chatEntries.indexOfFirst { it is ChatListEntry.Bubble && it.message.id == targetId }
        if (entryIndex >= 0) {
            scope.launch {
                listState.animateScrollToItem(entryIndex)
                highlightedMessageId = targetId
                delay(1200)
                if (highlightedMessageId == targetId) {
                    highlightedMessageId = null
                }
            }
        }
    }

    LaunchedEffect(matchingIds) {
        if (matchingIds.isEmpty()) {
            activeSearchIndex = -1
        } else {
            activeSearchIndex = matchingIds.lastIndex
            scrollToMessage(matchingIds.last())
        }
    }

    val closeSearch = {
        isSearchActive = false
        searchQuery = ""
        activeSearchIndex = -1
    }

    BackHandler {
        when {
            isSearchActive -> closeSearch()
            editingMessage != null -> {
                editingMessage = null
                messageText = ""
            }
            else -> onBack()
        }
    }

    val mediaPicker = rememberMediaPickerController(
        maxItems = 1,
        onImagesAdded = { uris -> attachedImageUri = uris.firstOrNull() },
        onError = onEmitMessage
    )

    val groupMonogram = remember(group.name) {
        group.name
            .trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "VG" }
    }

    Scaffold(
        containerColor = palette.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showMembersSheet = true }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(palette.accentMuted)
                                    .border(0.75.dp, palette.border, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = groupMonogram,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = group.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (group.isApprovalRequired) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = "Grupo privado",
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${group.memberCount} integrantes · Toca para info",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("group_back_button")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Volver a grupos"
                            )
                        }
                    },
                    actions = {
                        PendingScheduledPill(
                            count = scheduledMessages.size,
                            onClick = { showPendingSheet = true },
                            testTag = "group_pending_scheduled_pill"
                        )
                        IconButton(
                            onClick = {
                                if (isSearchActive) closeSearch() else isSearchActive = true
                            },
                            modifier = Modifier.testTag("group_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Buscar mensajes en el grupo"
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showMembersSheet = true },
                                modifier = Modifier.testTag("group_members_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Group,
                                    contentDescription = "Info e integrantes del grupo"
                                )
                            }
                            if (group.isAdmin && group.pendingCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 10.dp, end = 10.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(palette.accentSecondary)
                                )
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
                HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                AnimatedVisibility(
                    visible = isSearchActive,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    ChatSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        matchCount = matchingIds.size,
                        activeMatchIndex = activeSearchIndex,
                        onPrevMatch = {
                            if (matchingIds.isNotEmpty()) {
                                val nextIdx = if (activeSearchIndex <= 0) matchingIds.lastIndex else activeSearchIndex - 1
                                activeSearchIndex = nextIdx
                                scrollToMessage(matchingIds[nextIdx])
                            }
                        },
                        onNextMatch = {
                            if (matchingIds.isNotEmpty()) {
                                val nextIdx = if (activeSearchIndex >= matchingIds.lastIndex) 0 else activeSearchIndex + 1
                                activeSearchIndex = nextIdx
                                scrollToMessage(matchingIds[nextIdx])
                            }
                        },
                        onClose = closeSearch,
                        testTagPrefix = "group"
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = palette.bg,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = palette.border, thickness = 0.5.dp)

                    AnimatedVisibility(
                        visible = editingMessage != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        editingMessage?.let { target ->
                            ChatEditBanner(
                                originalPreview = target.content,
                                onCancel = {
                                    editingMessage = null
                                    messageText = ""
                                },
                                cancelTestTag = "cancel_edit_button"
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = editingMessage == null && replyingTo != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        replyingTo?.let { target ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.surface)
                                    .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(palette.accentSecondary)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = "Respondiendo a @${target.senderAlias}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.accentSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            target.content.isNotBlank() -> target.content
                                            !target.audioUri.isNullOrBlank() -> "Nota de voz"
                                            else -> "Foto"
                                        }.replace("\n", " "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { replyingTo = null },
                                    modifier = Modifier.testTag("cancel_reply_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Cancelar respuesta",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        if (editingMessage == null && attachedImageUri != null) {
                            Box(
                                modifier = Modifier
                                    .padding(bottom = 8.dp)
                                    .size(76.dp)
                            ) {
                                VigiliaImage(
                                    source = attachedImageUri!!,
                                    contentDescription = "Foto adjunta al chat",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(0.75.dp, palette.border, RoundedCornerShape(10.dp))
                                )
                                Surface(
                                    onClick = { attachedImageUri = null },
                                    shape = CircleShape,
                                    color = palette.bg,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .minimumInteractiveComponentSize()
                                        .padding(2.dp)
                                        .size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Quitar foto",
                                            tint = palette.textPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        val currentRec = recordingState
                        if (currentRec is VoiceRecordingState.Recording && editingMessage == null) {
                            VoiceRecordingInlineBar(
                                elapsedMs = currentRec.elapsedMs,
                                amplitude = currentRec.amplitude,
                                onCancel = { recorder.cancel() },
                                onSend = {
                                    val result = recorder.stop()
                                    if (result != null) sendAudioResult(result)
                                    else onEmitMessage("Mantén un poco más para grabar el audio.")
                                },
                                onSchedule = {
                                    val result = recorder.stop()
                                    if (result != null) {
                                        pendingAudioForSchedule = result
                                        showScheduleSheet = true
                                    } else {
                                        onEmitMessage("Mantén un poco más para grabar el audio.")
                                    }
                                }
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (editingMessage == null) {
                                    IconButton(onClick = { mediaPicker.launchGallery() }) {
                                        Icon(
                                            imageVector = Icons.Outlined.PhotoLibrary,
                                            contentDescription = "Adjuntar foto de galería",
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    IconButton(onClick = { mediaPicker.launchCamera() }) {
                                        Icon(
                                            imageVector = Icons.Outlined.CameraAlt,
                                            contentDescription = "Tomar foto",
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                                val activeEdit = editingMessage
                                OutlinedTextField(
                                    value = messageText,
                                    onValueChange = { messageText = it },
                                    placeholder = {
                                        Text(if (activeEdit != null) "Editar mensaje..." else "Escribir...")
                                    },
                                    shape = RoundedCornerShape(24.dp),
                                    maxLines = 4,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("group_chat_input")
                                )
                                val canSend = if (activeEdit != null) {
                                    messageText.isNotBlank() || !activeEdit.imageUri.isNullOrBlank()
                                } else {
                                    messageText.isNotBlank() || attachedImageUri != null
                                }
                                if (activeEdit == null && canSend) {
                                    IconButton(
                                        onClick = {
                                            pendingAudioForSchedule = null
                                            showScheduleSheet = true
                                        },
                                        modifier = Modifier.testTag("group_schedule_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Schedule,
                                            contentDescription = "Programar mensaje",
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.width(4.dp))
                                }
                                if (activeEdit == null && !canSend) {
                                    Surface(
                                        onClick = onMicTap,
                                        shape = CircleShape,
                                        color = palette.surfaceElevated,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(42.dp)
                                            .testTag("group_mic_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Mic,
                                                contentDescription = "Grabar nota de voz",
                                                tint = palette.accentSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        onClick = {
                                            if (canSend) {
                                                if (activeEdit != null) {
                                                    onEditMessage(activeEdit.id, messageText) {
                                                        editingMessage = null
                                                        messageText = ""
                                                    }
                                                } else {
                                                    val replyTarget = replyingTo
                                                    onSendMessage(messageText, attachedImageUri, replyTarget, null, 0L) {
                                                        messageText = ""
                                                        attachedImageUri = null
                                                        replyingTo = null
                                                    }
                                                }
                                            }
                                        },
                                        enabled = canSend,
                                        shape = CircleShape,
                                        color = if (canSend) palette.accent else palette.surfaceElevated,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(42.dp)
                                            .testTag("group_send_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (activeEdit != null) {
                                                    Icons.Outlined.Check
                                                } else {
                                                    Icons.AutoMirrored.Outlined.Send
                                                },
                                                contentDescription = if (activeEdit != null) {
                                                    "Guardar cambios"
                                                } else {
                                                    "Enviar mensaje"
                                                },
                                                tint = if (canSend) palette.onAccent else palette.textSecondary,
                                                modifier = Modifier.size(19.dp)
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
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxSize()
            ) {
                if (pinnedMessages.isNotEmpty()) {
                    val latestPinned = pinnedMessages.first()
                    Surface(
                        color = palette.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showPinnedDrawer = !showPinnedDrawer }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(palette.accentSecondary)
                                )
                                Icon(
                                    imageVector = Icons.Outlined.PushPin,
                                    contentDescription = null,
                                    tint = palette.accentSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (pinnedMessages.size == 1) {
                                            "Apunte fijado"
                                        } else {
                                            "Apuntes fijados (${pinnedMessages.size})"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.accentSecondary
                                    )
                                    Text(
                                        text = "@${latestPinned.senderAlias}: ${when {
                                            latestPinned.content.isNotBlank() -> latestPinned.content
                                            !latestPinned.audioUri.isNullOrBlank() -> "Nota de voz"
                                            else -> "Foto fijada"
                                        }.replace("\n", " ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = if (showPinnedDrawer) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = if (showPinnedDrawer) "Ocultar fijados" else "Mostrar fijados",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            AnimatedVisibility(visible = showPinnedDrawer) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 8.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    pinnedMessages.forEach { pinned ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(palette.surfaceElevated)
                                                .clickable {
                                                    showPinnedDrawer = false
                                                    scrollToMessage(pinned.id)
                                                }
                                                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "@${pinned.senderAlias}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.accentSecondary
                                                )
                                                Text(
                                                    text = when {
                                                        pinned.content.isNotBlank() -> pinned.content
                                                        !pinned.audioUri.isNullOrBlank() -> "Nota de voz"
                                                        else -> "Foto fijada"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (group.isAdmin) {
                                                IconButton(onClick = { onTogglePin(pinned.id, true) }) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Close,
                                                        contentDescription = "Desfijar apunte",
                                                        tint = palette.textSecondary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    if (chatEntries.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Group,
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "Sin mensajes",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Escribe el primer mensaje del grupo abajo.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    } else {
                        items(chatEntries, key = { it.stableKey }) { entry ->
                            when (entry) {
                                is ChatListEntry.DayHeader -> {
                                    DayDividerPill(label = entry.label)
                                }
                                is ChatListEntry.Bubble -> {
                                    val msg = entry.message
                                    val topPad = if (entry.isFirstInGroup) 8.dp else 2.dp
                                    Box(modifier = Modifier.padding(top = topPad)) {
                                        ChatMessageBubble(
                                            message = msg,
                                            isMine = msg.senderId == currentUserId,
                                            isFirstInGroup = entry.isFirstInGroup,
                                            isLastInGroup = entry.isLastInGroup,
                                            isHighlighted = highlightedMessageId == msg.id,
                                            searchQuery = if (isSearchActive) searchQuery else "",
                                            onOpenMenu = { activeMessageActions = msg },
                                            onTapQuote = { targetId -> scrollToMessage(targetId) },
                                            onToggleReaction = { emoji -> onToggleReaction(msg.id, emoji) },
                                            onOpenImage = { uri -> onOpenImages(listOf(uri), 0) },
                                            onTapUser = { uid -> selectedUserForSheetId = uid }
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

    // Hoja de acciones del mensaje (Reacciones rápidas + Responder + Copiar + Fijar/Eliminar/Reportar)
    activeMessageActions?.let { targetMsg ->
        val isMine = targetMsg.senderId == currentUserId
        ModalBottomSheet(
            onDismissRequest = { activeMessageActions = null },
            containerColor = palette.surface,
            contentColor = palette.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Fila rápida de reacciones estilo WhatsApp / Telegram
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QUICK_REACTIONS.forEach { emoji ->
                        val reacted = targetMsg.reactions.any { it.emoji == emoji && it.reactedByMe }
                        Surface(
                            onClick = {
                                onToggleReaction(targetMsg.id, emoji)
                                activeMessageActions = null
                            },
                            shape = CircleShape,
                            color = if (reacted) palette.accentSecondary.copy(alpha = 0.22f) else palette.surfaceElevated,
                            border = BorderStroke(
                                width = if (reacted) 1.dp else 0.5.dp,
                                color = if (reacted) palette.accentSecondary else palette.border
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .testTag("react_quick_$emoji")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 20.sp)
                            }
                        }
                    }
                }

                HorizontalDivider(color = palette.border, thickness = 0.5.dp)

                MessageSheetActionRow(
                    icon = Icons.AutoMirrored.Outlined.Reply,
                    label = "Responder",
                    tint = palette.textPrimary,
                    onClick = {
                        replyingTo = targetMsg
                        activeMessageActions = null
                    },
                    testTag = "action_reply_message"
                )

                if (targetMsg.content.isNotBlank()) {
                    MessageSheetActionRow(
                        icon = Icons.Outlined.ContentCopy,
                        label = "Copiar texto",
                        tint = palette.textPrimary,
                        onClick = {
                            clipboard.setText(AnnotatedString(targetMsg.content))
                            activeMessageActions = null
                            onEmitMessage("Texto copiado")
                        },
                        testTag = "action_copy_message"
                    )
                }

                if (isMine && (targetMsg.audioUri.isNullOrBlank() || targetMsg.content.isNotBlank())) {
                    MessageSheetActionRow(
                        icon = Icons.Outlined.Edit,
                        label = "Editar mensaje",
                        tint = palette.textPrimary,
                        onClick = {
                            replyingTo = null
                            attachedImageUri = null
                            editingMessage = targetMsg
                            messageText = targetMsg.content
                            activeMessageActions = null
                        },
                        testTag = "action_edit_message"
                    )
                }

                if (group.isAdmin) {
                    MessageSheetActionRow(
                        icon = Icons.Outlined.PushPin,
                        label = if (targetMsg.isPinned) "Desfijar apunte" else "Fijar en el banner",
                        tint = palette.accentSecondary,
                        onClick = {
                            onTogglePin(targetMsg.id, targetMsg.isPinned)
                            activeMessageActions = null
                        },
                        testTag = "action_pin_message"
                    )
                }

                if (isMine || group.isAdmin) {
                    MessageSheetActionRow(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "Eliminar mensaje",
                        tint = palette.danger,
                        onClick = {
                            if (editingMessage?.id == targetMsg.id) {
                                editingMessage = null
                                messageText = ""
                            }
                            onDeleteMessage(targetMsg.id)
                            activeMessageActions = null
                        },
                        testTag = "action_delete_message"
                    )
                }

                if (!isMine) {
                    MessageSheetActionRow(
                        icon = Icons.Outlined.Flag,
                        label = "Reportar mensaje",
                        tint = palette.textSecondary,
                        onClick = {
                            onReportMessage(targetMsg)
                            activeMessageActions = null
                        },
                        testTag = "action_report_message"
                    )
                }

                Spacer(Modifier.height(14.dp))
            }
        }
    }

    // Hoja de información, integrantes y administración del grupo
    if (showMembersSheet) {
        val pendingMembers = members.filter { it.status == MembershipStatus.PENDING }
        val activeMembers = members.filter { it.status == MembershipStatus.ACTIVE }
        ModalBottomSheet(
            onDismissRequest = { showMembersSheet = false },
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(palette.accentMuted)
                            .border(0.75.dp, palette.border, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = groupMonogram,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(group.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = "#${group.focus.lowercase().replace(" ", "_")} · ${
                                if (group.isApprovalRequired) "Con aprobación" else "Abierto"
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                    }
                }

                if (group.description.isNotBlank()) {
                    Text(group.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }

                if (group.isAdmin) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                showMembersSheet = false
                                showEditGroupDialog = true
                            },
                            border = BorderStroke(0.75.dp, palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_group_button")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Editar grupo")
                        }
                        OutlinedButton(
                            onClick = {
                                showMembersSheet = false
                                showDeleteGroupConfirm = true
                            },
                            border = BorderStroke(0.75.dp, palette.danger.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("delete_group_button")
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = palette.danger,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Eliminar", color = palette.danger)
                        }
                    }
                }

                HorizontalDivider(color = palette.border, thickness = 0.5.dp)

                if (group.isAdmin && pendingMembers.isNotEmpty()) {
                    Text(
                        text = "Solicitudes pendientes (${pendingMembers.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.accentSecondary
                    )
                    pendingMembers.forEach { pending ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                UserAvatar(alias = pending.alias, avatarUri = pending.avatarUri, size = 32.dp)
                                Text(
                                    text = "@${pending.alias}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = { onRejectOrRemoveMember(pending.userId) }) {
                                    Text("Rechazar", color = palette.danger)
                                }
                                Button(
                                    onClick = { onApproveMember(pending.userId) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent
                                    )
                                ) {
                                    Text("Aprobar")
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                }

                Text(
                    text = "Integrantes (${activeMembers.size})",
                    style = MaterialTheme.typography.titleSmall
                )
                activeMembers.forEach { member ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    showMembersSheet = false
                                    selectedUserForSheetId = member.userId
                                }
                                .padding(vertical = 4.dp, horizontal = 4.dp)
                                .testTag("group_member_row_${member.userId}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UserAvatar(alias = member.alias, avatarUri = member.avatarUri, size = 34.dp)
                            Column {
                                Text("@${member.alias}", style = MaterialTheme.typography.bodyMedium)
                                if (member.practice.isNotBlank()) {
                                    Text(
                                        text = member.practice,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                        when {
                            member.role == "admin" -> {
                                Text(
                                    text = "Admin",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.accentSecondary
                                )
                            }
                            group.isAdmin && member.userId != currentUserId -> {
                                IconButton(
                                    onClick = { memberToRemove = member },
                                    modifier = Modifier.testTag("remove_member_${member.userId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PersonRemove,
                                        contentDescription = "Quitar a @${member.alias} del grupo",
                                        tint = palette.danger,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (!group.isAdmin) {
                    OutlinedButton(
                        onClick = {
                            showMembersSheet = false
                            onLeaveGroup()
                        },
                        border = BorderStroke(1.dp, palette.danger),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Text("Salir del grupo", color = palette.danger)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showEditGroupDialog) {
        GroupEditorDialog(
            initialGroup = group,
            onSave = { name, desc, focus, approval ->
                onEditGroup(name, desc, focus, approval) {
                    showEditGroupDialog = false
                }
            },
            onDismiss = { showEditGroupDialog = false }
        )
    }

    if (showDeleteGroupConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteGroupConfirm = false },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Eliminar grupo") },
            text = {
                Text("Se eliminarán \"${group.name}\" y todos sus mensajes de forma permanente.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteGroupConfirm = false
                        onDeleteGroup()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.danger,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier.testTag("confirm_delete_group")
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteGroupConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    memberToRemove?.let { target ->
        AlertDialog(
            onDismissRequest = { memberToRemove = null },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Quitar integrante") },
            text = { Text("¿Quieres retirar a @${target.alias} de \"${group.name}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        onRejectOrRemoveMember(target.userId)
                        memberToRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.danger,
                        contentColor = palette.onAccent
                    )
                ) {
                    Text("Quitar")
                }
            },
            dismissButton = {
                TextButton(onClick = { memberToRemove = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    selectedUserForSheetId?.let { targetUserId ->
        val fullProfile = usersById[targetUserId]
        val memberInfo = members.firstOrNull { it.userId == targetUserId }
        val msgInfo = messages.firstOrNull { it.senderId == targetUserId }
        val resolvedAlias = fullProfile?.alias ?: memberInfo?.alias ?: msgInfo?.senderAlias
        if (resolvedAlias != null) {
            UserQuickActionSheet(
                alias = resolvedAlias,
                practice = fullProfile?.practice ?: memberInfo?.practice.orEmpty(),
                role = fullProfile?.role ?: UserRole.CLIENT,
                bio = fullProfile?.bio.orEmpty(),
                avatarUri = fullProfile?.avatarUri ?: memberInfo?.avatarUri ?: msgInfo?.senderAvatarUri,
                showMessageAction = targetUserId != currentUserId,
                onViewProfile = { onOpenUserProfile(targetUserId) },
                onSendMessage = { onStartDirectMessage(targetUserId) },
                onDismiss = { selectedUserForSheetId = null }
            )
        }
    }

    if (showScheduleSheet) {
        ScheduleMessageSheet(
            onSchedule = { scheduledAt ->
                val audio = pendingAudioForSchedule
                val replyTarget = replyingTo
                if (audio != null) {
                    onScheduleMessage("", null, audio.filePath, audio.durationMs, replyTarget, scheduledAt) {
                        pendingAudioForSchedule = null
                        replyingTo = null
                        showScheduleSheet = false
                    }
                } else {
                    onScheduleMessage(messageText, attachedImageUri, null, 0L, replyTarget, scheduledAt) {
                        messageText = ""
                        attachedImageUri = null
                        replyingTo = null
                        showScheduleSheet = false
                    }
                }
            },
            onDismiss = {
                pendingAudioForSchedule = null
                showScheduleSheet = false
            }
        )
    }

    if (showPendingSheet) {
        PendingScheduledSheet(
            items = scheduledMessages,
            onSendNow = { id -> onSendScheduledNow(id) },
            onReschedule = { id, millis -> onRescheduleMessage(id, millis) },
            onCancel = { id -> onCancelScheduled(id) },
            onDismiss = { showPendingSheet = false }
        )
    }
}

@Composable
internal fun DayDividerPill(label: String) {
    val palette = LocalVigiliaPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = palette.surface,
            border = BorderStroke(0.5.dp, palette.border)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = palette.textSecondary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
internal fun MessageSheetActionRow(
    icon: ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageBubble(
    message: GroupMessageItem,
    isMine: Boolean,
    isFirstInGroup: Boolean,
    isLastInGroup: Boolean,
    isHighlighted: Boolean,
    searchQuery: String = "",
    onOpenMenu: () -> Unit,
    onTapQuote: (String) -> Unit,
    onToggleReaction: (String) -> Unit,
    onOpenImage: (String) -> Unit,
    onTapUser: (String) -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val outgoingColor = remember(palette) {
        if (palette.isDark) {
            palette.accentSecondary.copy(alpha = 0.13f).compositeOver(palette.surfaceElevated)
        } else {
            palette.accentMuted
        }
    }
    val bubbleBaseColor = if (isMine) outgoingColor else palette.surface
    val animatedBubbleColor by animateColorAsState(
        targetValue = if (isHighlighted) {
            palette.accentSecondary.copy(alpha = 0.24f).compositeOver(bubbleBaseColor)
        } else {
            bubbleBaseColor
        },
        label = "bubbleHighlight"
    )

    val bubbleShape = if (isMine) {
        RoundedCornerShape(
            topStart = 16.dp,
            topEnd = if (isFirstInGroup) 4.dp else 14.dp,
            bottomStart = 16.dp,
            bottomEnd = if (isLastInGroup) 16.dp else 10.dp
        )
    } else {
        RoundedCornerShape(
            topStart = if (isFirstInGroup) 4.dp else 14.dp,
            topEnd = 16.dp,
            bottomStart = if (isLastInGroup) 16.dp else 10.dp,
            bottomEnd = 16.dp
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val bubbleMaxWidth = maxWidth * 0.78f

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Top
        ) {
            if (!isMine) {
                if (isFirstInGroup) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { onTapUser(message.senderId) }
                            .testTag("group_msg_avatar_${message.id}")
                    ) {
                        UserAvatar(
                            alias = message.senderAlias,
                            avatarUri = message.senderAvatarUri,
                            size = 28.dp
                        )
                    }
                } else {
                    Spacer(Modifier.width(28.dp))
                }
                Spacer(Modifier.width(8.dp))
            }

            Column(
                modifier = Modifier.widthIn(max = bubbleMaxWidth),
                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
            ) {
                Surface(
                    shape = bubbleShape,
                    color = animatedBubbleColor,
                    border = BorderStroke(
                        width = if (isHighlighted || message.isPinned) 0.9.dp else 0.5.dp,
                        color = when {
                            isHighlighted -> palette.accentSecondary
                            message.isPinned -> palette.accentSecondary.copy(alpha = 0.55f)
                            else -> palette.border
                        }
                    ),
                    modifier = Modifier
                        .clip(bubbleShape)
                        .combinedClickable(
                            onClick = onOpenMenu,
                            onLongClick = onOpenMenu
                        )
                        .testTag("chat_bubble_${message.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if ((!isMine && isFirstInGroup) || message.isPinned) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!isMine && isFirstInGroup) {
                                    Text(
                                        text = "@${message.senderAlias}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.accentSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable { onTapUser(message.senderId) }
                                            .padding(horizontal = 2.dp, vertical = 1.dp)
                                            .testTag("group_msg_alias_${message.id}")
                                    )
                                }
                                if (message.isPinned) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PushPin,
                                            contentDescription = "Mensaje fijado",
                                            tint = palette.accentSecondary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "Fijado",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = palette.accentSecondary
                                        )
                                    }
                                }
                            }
                        }

                        if (!message.replyToSenderAlias.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.bg.copy(alpha = if (palette.isDark) 0.45f else 0.55f))
                                    .clickable(enabled = !message.replyToMessageId.isNullOrBlank()) {
                                        message.replyToMessageId?.let(onTapQuote)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(26.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(palette.accentSecondary)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = "@${message.replyToSenderAlias}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.accentSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = message.replyToPreview.orEmpty().ifBlank { "Mensaje citado" },
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (!message.imageUri.isNullOrBlank()) {
                            VigiliaImage(
                                source = message.imageUri,
                                contentDescription = "Fotografía en el grupo",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(0.5.dp, palette.border, RoundedCornerShape(10.dp))
                                    .clickable { onOpenImage(message.imageUri) }
                            )
                        }

                        if (!message.audioUri.isNullOrBlank()) {
                            VoiceMessageBubblePlayer(
                                messageId = message.id,
                                audioUri = message.audioUri,
                                durationMs = message.audioDurationMs,
                                isMine = isMine
                            )
                        }

                        if (message.content.isNotBlank()) {
                            val displayContent = remember(message.content, searchQuery, palette) {
                                buildHighlightedMessageText(
                                    text = message.content,
                                    query = searchQuery,
                                    highlightBackground = palette.accentSecondary.copy(alpha = 0.28f)
                                )
                            }
                            Text(
                                text = displayContent,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.5.sp,
                                    lineHeight = 20.sp
                                ),
                                color = palette.textPrimary
                            )
                        }

                        MessageMetaFooter(
                            createdAt = message.createdAt,
                            isEdited = message.editedAt != null,
                            showStatusTick = isMine,
                            isRead = null,
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }

                if (message.reactions.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        message.reactions.forEach { reaction ->
                            ReactionPill(
                                reaction = reaction,
                                onClick = { onToggleReaction(reaction.emoji) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReactionPill(
    reaction: MessageReactionSummary,
    onClick: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val pillScale by animateFloatAsState(
        targetValue = if (reaction.reactedByMe) 1.04f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "reactionPillScale"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (reaction.reactedByMe) {
            palette.accentSecondary.copy(alpha = 0.18f)
        } else {
            palette.surfaceElevated
        },
        border = BorderStroke(
            width = if (reaction.reactedByMe) 0.9.dp else 0.5.dp,
            color = if (reaction.reactedByMe) palette.accentSecondary else palette.border
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .scale(pillScale)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = reaction.emoji, fontSize = 12.sp)
            Text(
                text = reaction.count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (reaction.reactedByMe) palette.accentSecondary else palette.textSecondary
            )
        }
    }
}

private fun buildChatEntries(messages: List<GroupMessageItem>): List<ChatListEntry> {
    if (messages.isEmpty()) return emptyList()
    val result = mutableListOf<ChatListEntry>()
    val groupClusterWindowMs = 5 * 60_000L

    for (index in messages.indices) {
        val current = messages[index]
        val prev = messages.getOrNull(index - 1)
        val next = messages.getOrNull(index + 1)

        val currentDayKey = dayKeyFor(current.createdAt)
        val prevDayKey = prev?.let { dayKeyFor(it.createdAt) }
        val nextDayKey = next?.let { dayKeyFor(it.createdAt) }

        if (currentDayKey != prevDayKey) {
            result.add(
                ChatListEntry.DayHeader(
                    stableKey = "day_${currentDayKey}_${current.id}",
                    label = formatDayDividerEs(current.createdAt)
                )
            )
        }

        val isFirstInGroup = prev == null ||
            prevDayKey != currentDayKey ||
            prev.senderId != current.senderId ||
            (current.createdAt - prev.createdAt) > groupClusterWindowMs

        val isLastInGroup = next == null ||
            nextDayKey != currentDayKey ||
            next.senderId != current.senderId ||
            (next.createdAt - current.createdAt) > groupClusterWindowMs

        result.add(
            ChatListEntry.Bubble(
                message = current,
                isFirstInGroup = isFirstInGroup,
                isLastInGroup = isLastInGroup
            )
        )
    }
    return result
}

internal fun dayKeyFor(timestamp: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
    return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
}

internal fun formatDayDividerEs(timestamp: Long): String {
    val calMsg = Calendar.getInstance().apply { timeInMillis = timestamp }
    val calNow = Calendar.getInstance()
    if (calMsg.get(Calendar.YEAR) == calNow.get(Calendar.YEAR) &&
        calMsg.get(Calendar.DAY_OF_YEAR) == calNow.get(Calendar.DAY_OF_YEAR)
    ) {
        return "Hoy"
    }
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    if (calMsg.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
        calMsg.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)
    ) {
        return "Ayer"
    }
    val pattern = if (calMsg.get(Calendar.YEAR) == calNow.get(Calendar.YEAR)) "d 'de' MMMM" else "d MMM yyyy"
    return SimpleDateFormat(pattern, Locale("es", "ES")).format(Date(timestamp))
}

internal fun formatClockTimeEs(timestamp: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
