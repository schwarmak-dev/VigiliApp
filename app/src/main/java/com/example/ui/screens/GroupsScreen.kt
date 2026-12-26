package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.domain.model.GroupItem
import com.example.domain.model.MembershipStatus
import com.example.ui.theme.LocalVigiliaPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun GroupsScreen(
    groups: List<GroupItem>,
    onOpenGroup: (String) -> Unit,
    onJoinOrRequest: (GroupItem) -> Unit,
    onCancelRequest: (GroupItem) -> Unit,
    onCreateGroup: (name: String, description: String, focus: String, isApprovalRequired: Boolean) -> Unit
) {
    val palette = LocalVigiliaPalette.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val cleanQuery = searchQuery.trim()
    val filteredGroups = remember(groups, cleanQuery) {
        if (cleanQuery.isBlank()) {
            groups
        } else {
            groups.filter { group ->
                group.name.contains(cleanQuery, ignoreCase = true) ||
                    group.focus.contains(cleanQuery, ignoreCase = true) ||
                    group.description.contains(cleanQuery, ignoreCase = true) ||
                    group.adminAlias.contains(cleanQuery, ignoreCase = true) ||
                    (group.lastMessagePreview?.contains(cleanQuery, ignoreCase = true) == true)
            }
        }
    }

    val myGroups = remember(filteredGroups) {
        filteredGroups.filter { it.membershipStatus == MembershipStatus.ACTIVE }
    }
    val otherGroups = remember(filteredGroups) {
        filteredGroups.filter { it.membershipStatus != MembershipStatus.ACTIVE }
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Grupos",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${groups.count { it.membershipStatus == MembershipStatus.ACTIVE }} activos · ${groups.size} en la red",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (searchExpanded) {
                                searchQuery = ""
                                searchExpanded = false
                            } else {
                                searchExpanded = true
                            }
                        },
                        modifier = Modifier.testTag("groups_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (searchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                            contentDescription = if (searchExpanded) "Cerrar búsqueda" else "Buscar grupos",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("create_group_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Crear grupo",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = searchExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar grupos, temas o mensajes...") },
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
                            IconButton(onClick = { searchQuery = "" }) {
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
                        .testTag("groups_search_input")
                )
            }

            HorizontalDivider(color = palette.border, thickness = 0.5.dp)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (myGroups.isNotEmpty()) {
                    item {
                        Text(
                            text = "CHATS ACTIVOS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    items(myGroups, key = { "my_${it.id}" }) { group ->
                        GroupRow(
                            group = group,
                            onOpen = { onOpenGroup(group.id) },
                            onJoinOrRequest = { onJoinOrRequest(group) },
                            onCancelRequest = { onCancelRequest(group) }
                        )
                    }
                }

                if (otherGroups.isNotEmpty()) {
                    item {
                        Text(
                            text = "DESCUBRIR CÍRCULOS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    items(otherGroups, key = { "other_${it.id}" }) { group ->
                        GroupRow(
                            group = group,
                            onOpen = { onOpenGroup(group.id) },
                            onJoinOrRequest = { onJoinOrRequest(group) },
                            onCancelRequest = { onCancelRequest(group) }
                        )
                    }
                }

                if (filteredGroups.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (cleanQuery.isNotBlank()) Icons.Outlined.Search else Icons.Outlined.Group,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = if (cleanQuery.isNotBlank()) {
                                    "Sin resultados para \"$cleanQuery\""
                                } else {
                                    "Sin grupos aún"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (cleanQuery.isNotBlank()) {
                                    "Prueba con otro nombre o tema."
                                } else {
                                    "Toca + arriba a la derecha para abrir el primero."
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
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    if (showCreateDialog) {
        GroupEditorDialog(
            initialGroup = null,
            onSave = { name, desc, focus, approval ->
                showCreateDialog = false
                onCreateGroup(name, desc, focus, approval)
            },
            onDismiss = { showCreateDialog = false }
        )
    }
}

@Composable
private fun GroupRow(
    group: GroupItem,
    onOpen: () -> Unit,
    onJoinOrRequest: () -> Unit,
    onCancelRequest: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val isMember = group.membershipStatus == MembershipStatus.ACTIVE
    val isPending = group.membershipStatus == MembershipStatus.PENDING

    val monogram = remember(group.name) {
        group.name
            .trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "VG" }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isMember) Modifier.clickable(onClick = onOpen) else Modifier)
            .testTag("group_card_${group.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(if (isMember) palette.accentMuted else palette.surfaceElevated)
                    .border(
                        width = if (isMember) 1.dp else 0.5.dp,
                        color = if (isMember) palette.accent.copy(alpha = 0.25f) else palette.border,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = monogram,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isMember) palette.textPrimary else palette.textSecondary
                )
            }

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
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = group.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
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
                        if (group.focus.isNotBlank()) {
                            Text(
                                text = "#${group.focus.lowercase().replace(" ", "_")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (isMember) {
                        val activityTime = group.lastMessageAt ?: group.createdAt
                        Text(
                            text = formatGroupInboxTimeEs(activityTime),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }

                if (isMember) {
                    val previewLine = buildAnnotatedString {
                        if (!group.lastMessagePreview.isNullOrBlank()) {
                            if (!group.lastMessageSenderAlias.isNullOrBlank()) {
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = palette.textPrimary)) {
                                    append("@${group.lastMessageSenderAlias}: ")
                                }
                            }
                            append(group.lastMessagePreview)
                        } else {
                            append(group.description.ifBlank { "Toca para iniciar la conversación" })
                        }
                    }
                    Text(
                        text = previewLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (group.description.isNotBlank()) {
                    Text(
                        text = group.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${group.memberCount} miembros · @${group.adminAlias}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (group.isAdmin && group.pendingCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.accentSecondary.copy(alpha = 0.16f),
                            border = BorderStroke(0.5.dp, palette.accentSecondary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "${group.pendingCount} solicitud${if (group.pendingCount == 1) "" else "es"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.accentSecondary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            when {
                isMember -> {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = "Abrir chat",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                isPending -> {
                    OutlinedButton(
                        onClick = onCancelRequest,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.75.dp, palette.border),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(36.dp)
                            .testTag("cancel_request_${group.id}")
                    ) {
                        Text(
                            text = "Cancelar",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                    }
                }
                else -> {
                    Surface(
                        onClick = onJoinOrRequest,
                        shape = RoundedCornerShape(50),
                        color = if (group.isApprovalRequired) palette.surfaceElevated else palette.accent,
                        border = if (group.isApprovalRequired) BorderStroke(0.75.dp, palette.border) else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("join_group_${group.id}")
                    ) {
                        Text(
                            text = if (group.isApprovalRequired) "Solicitar" else "Unirse",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (group.isApprovalRequired) palette.textPrimary else palette.onAccent,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
        HorizontalDivider(
            color = palette.border,
            thickness = 0.5.dp,
            modifier = Modifier.padding(start = 78.dp)
        )
    }
}

@Composable
internal fun GroupEditorDialog(
    initialGroup: GroupItem?,
    onSave: (name: String, description: String, focus: String, isApprovalRequired: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val isEditing = initialGroup != null
    var name by remember(initialGroup) { mutableStateOf(initialGroup?.name.orEmpty()) }
    var description by remember(initialGroup) { mutableStateOf(initialGroup?.description.orEmpty()) }
    var focus by remember(initialGroup) { mutableStateOf(initialGroup?.focus.orEmpty()) }
    var approvalRequired by remember(initialGroup) { mutableStateOf(initialGroup?.isApprovalRequired ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = { Text(if (isEditing) "Editar grupo" else "Crear grupo") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del grupo") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_editor_name")
                )
                OutlinedTextField(
                    value = focus,
                    onValueChange = { focus = it },
                    label = { Text("Tema o corriente (ej. Herbolaria)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_editor_focus")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción breve") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_editor_description")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Requiere aprobación", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Las solicitudes nuevas pasan por revisión del admin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Switch(
                        checked = approvalRequired,
                        onCheckedChange = { approvalRequired = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, description, focus, approvalRequired) },
                enabled = name.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                modifier = Modifier.testTag("group_editor_confirm")
            ) {
                Text(if (isEditing) "Guardar" else "Crear grupo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

internal fun formatGroupInboxTimeEs(timestamp: Long): String {
    val calMsg = Calendar.getInstance().apply { timeInMillis = timestamp }
    val calNow = Calendar.getInstance()
    val sameDay = calMsg.get(Calendar.YEAR) == calNow.get(Calendar.YEAR) &&
        calMsg.get(Calendar.DAY_OF_YEAR) == calNow.get(Calendar.DAY_OF_YEAR)
    if (sameDay) {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
    }
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val isYesterday = calMsg.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
        calMsg.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)
    if (isYesterday) return "Ayer"
    val pattern = if (calMsg.get(Calendar.YEAR) == calNow.get(Calendar.YEAR)) "d MMM" else "d MMM yyyy"
    return SimpleDateFormat(pattern, Locale("es", "ES")).format(Date(timestamp))
}
