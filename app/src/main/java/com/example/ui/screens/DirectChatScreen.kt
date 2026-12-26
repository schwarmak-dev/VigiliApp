package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Schedule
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
import androidx.compose.ui.graphics.compositeOver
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
import com.example.domain.model.DirectMessageItem
import com.example.domain.model.ScheduledMessageItem
import com.example.domain.model.UserProfile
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

private sealed interface DmListEntry {
    val stableKey: String

    data class DayHeader(
        override val stableKey: String,
        val label: String
    ) : DmListEntry

    data class Bubble(
        val message: DirectMessageItem,
        val isFirstInGroup: Boolean,
        val isLastInGroup: Boolean
    ) : DmListEntry {
        override val stableKey: String = message.id
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectChatScreen(
    otherUser: UserProfile,
    currentUserId: String,
    messages: List<DirectMessageItem>,
    scheduledMessages: List<ScheduledMessageItem> = emptyList(),
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onMarkRead: () -> Unit,
    onSendMessage: (
        content: String,
        imageUri: String?,
        replyTo: DirectMessageItem?,
        audioUri: String?,
        audioDurationMs: Long,
        onSent: () -> Unit
    ) -> Unit,
    onScheduleMessage: (
        content: String,
        imageUri: String?,
        audioUri: String?,
        audioDurationMs: Long,
        replyTo: DirectMessageItem?,
        scheduledAtMillis: Long,
        onScheduled: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, onScheduled -> onScheduled() },
    onSendScheduledNow: (String) -> Unit = {},
    onRescheduleMessage: (String, Long) -> Unit = { _, _ -> },
    onCancelScheduled: (String) -> Unit = {},
    onEditMessage: (messageId: String, newContent: String, onDone: () -> Unit) -> Unit,
    onDeleteMessage: (messageId: String) -> Unit,
    onReportMessage: (DirectMessageItem) -> Unit,
    onOpenImages: (List<String>, Int) -> Unit,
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
    var replyingTo by remember { mutableStateOf<DirectMessageItem?>(null) }
    var editingMessage by remember { mutableStateOf<DirectMessageItem?>(null) }
    var activeMessageActions by remember { mutableStateOf<DirectMessageItem?>(null) }
    var highlightedMessageId by remember { mutableStateOf<String?>(null) }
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

    val chatEntries = remember(messages) { buildDmEntries(messages) }
    val matchingIds = remember(messages, searchQuery) {
        findMatchingMessageIds(
            items = messages.map { it.id to it.content },
            query = searchQuery
        )
    }
    val listState = rememberLazyListState()

    val lastMessageId = messages.lastOrNull()?.id
    LaunchedEffect(lastMessageId) {
        onMarkRead()
        if (!isSearchActive && chatEntries.isNotEmpty()) {
            listState.animateScrollToItem(chatEntries.lastIndex)
        }
    }

    val scrollToMessage: (String) -> Unit = { targetId ->
        val entryIndex = chatEntries.indexOfFirst { it is DmListEntry.Bubble && it.message.id == targetId }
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
                                .clickable(onClick = onOpenProfile)
                                .padding(vertical = 4.dp)
                                .testTag("dm_header_profile_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UserAvatar(
                                alias = otherUser.alias,
                                avatarUri = otherUser.avatarUri,
                                size = 36.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "@${otherUser.alias}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    UserRoleBadge(role = otherUser.role)
                                }
                                Text(
                                    text = otherUser.practice.ifBlank { "Toca para ver perfil" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("dm_chat_back_button")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Volver a mensajes"
                            )
                        }
                    },
                    actions = {
                        PendingScheduledPill(
                            count = scheduledMessages.size,
                            onClick = { showPendingSheet = true },
                            testTag = "dm_pending_scheduled_pill"
                        )
                        IconButton(
                            onClick = {
                                if (isSearchActive) closeSearch() else isSearchActive = true
                            },
                            modifier = Modifier.testTag("dm_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Buscar mensajes en el chat"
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
                        testTagPrefix = "dm"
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
                                cancelTestTag = "dm_cancel_edit_button"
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
                                    modifier = Modifier.testTag("dm_cancel_reply_button")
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
                                        .testTag("dm_chat_input")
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
                                        modifier = Modifier.testTag("dm_schedule_button")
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
                                            .testTag("dm_mic_button")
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
                                            .testTag("dm_send_button")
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
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxSize(),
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
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Inicia tu conversación con @${otherUser.alias}",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Tus mensajes quedan en un hilo privado entre ambos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                } else {
                    items(chatEntries, key = { it.stableKey }) { entry ->
                        when (entry) {
                            is DmListEntry.DayHeader -> {
                                DayDividerPill(label = entry.label)
                            }
                            is DmListEntry.Bubble -> {
                                val msg = entry.message
                                val topPad = if (entry.isFirstInGroup) 8.dp else 2.dp
                                Box(modifier = Modifier.padding(top = topPad)) {
                                    DirectMessageBubble(
                                        message = msg,
                                        isMine = msg.senderId == currentUserId,
                                        isFirstInGroup = entry.isFirstInGroup,
                                        isLastInGroup = entry.isLastInGroup,
                                        isHighlighted = highlightedMessageId == msg.id,
                                        searchQuery = if (isSearchActive) searchQuery else "",
                                        onOpenMenu = { activeMessageActions = msg },
                                        onTapQuote = { targetId -> scrollToMessage(targetId) },
                                        onOpenImage = { uri -> onOpenImages(listOf(uri), 0) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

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
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MessageSheetActionRow(
                    icon = Icons.AutoMirrored.Outlined.Reply,
                    label = "Responder",
                    tint = palette.textPrimary,
                    onClick = {
                        replyingTo = targetMsg
                        activeMessageActions = null
                    },
                    testTag = "dm_action_reply"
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
                        testTag = "dm_action_copy"
                    )
                }
                if (isMine) {
                    if (targetMsg.audioUri.isNullOrBlank() || targetMsg.content.isNotBlank()) {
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
                            testTag = "dm_action_edit"
                        )
                    }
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
                        testTag = "dm_action_delete"
                    )
                } else {
                    MessageSheetActionRow(
                        icon = Icons.Outlined.Flag,
                        label = "Reportar mensaje",
                        tint = palette.textSecondary,
                        onClick = {
                            onReportMessage(targetMsg)
                            activeMessageActions = null
                        },
                        testTag = "dm_action_report"
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DirectMessageBubble(
    message: DirectMessageItem,
    isMine: Boolean,
    isFirstInGroup: Boolean,
    isLastInGroup: Boolean,
    isHighlighted: Boolean,
    searchQuery: String = "",
    onOpenMenu: () -> Unit,
    onTapQuote: (String) -> Unit,
    onOpenImage: (String) -> Unit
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
        label = "dmBubbleHighlight"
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
            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
        ) {
            Surface(
                shape = bubbleShape,
                color = animatedBubbleColor,
                border = BorderStroke(
                    width = if (isHighlighted) 0.9.dp else 0.5.dp,
                    color = if (isHighlighted) palette.accentSecondary else palette.border
                ),
                modifier = Modifier
                    .widthIn(max = bubbleMaxWidth)
                    .clip(bubbleShape)
                    .combinedClickable(
                        onClick = onOpenMenu,
                        onLongClick = onOpenMenu
                    )
                    .testTag("dm_bubble_${message.id}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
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
                            contentDescription = "Fotografía en el chat privado",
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
                        isRead = if (isMine) message.isRead else null,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}

private fun buildDmEntries(messages: List<DirectMessageItem>): List<DmListEntry> {
    if (messages.isEmpty()) return emptyList()
    val result = mutableListOf<DmListEntry>()
    val clusterWindowMs = 5 * 60_000L

    for (index in messages.indices) {
        val current = messages[index]
        val prev = messages.getOrNull(index - 1)
        val next = messages.getOrNull(index + 1)

        val currentDayKey = dayKeyFor(current.createdAt)
        val prevDayKey = prev?.let { dayKeyFor(it.createdAt) }
        val nextDayKey = next?.let { dayKeyFor(it.createdAt) }

        if (currentDayKey != prevDayKey) {
            result.add(
                DmListEntry.DayHeader(
                    stableKey = "dm_day_${currentDayKey}_${current.id}",
                    label = formatDayDividerEs(current.createdAt)
                )
            )
        }

        val isFirstInGroup = prev == null ||
            prevDayKey != currentDayKey ||
            prev.senderId != current.senderId ||
            (current.createdAt - prev.createdAt) > clusterWindowMs

        val isLastInGroup = next == null ||
            nextDayKey != currentDayKey ||
            next.senderId != current.senderId ||
            (next.createdAt - current.createdAt) > clusterWindowMs

        result.add(
            DmListEntry.Bubble(
                message = current,
                isFirstInGroup = isFirstInGroup,
                isLastInGroup = isLastInGroup
            )
        )
    }
    return result
}
