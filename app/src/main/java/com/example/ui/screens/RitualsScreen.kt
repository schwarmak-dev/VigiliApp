package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Spa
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.domain.model.RITUAL_DURATION_PRESETS_MIN
import com.example.domain.model.RITUAL_MODALITY_OPTIONS
import com.example.domain.model.RITUAL_PRICE_PRESETS_CLP
import com.example.domain.model.RITUAL_SERVICE_TEMPLATES
import com.example.domain.model.RitualRequestItem
import com.example.domain.model.RitualRequestStatus
import com.example.domain.model.RitualServiceItem
import com.example.domain.model.RitualSortOption
import com.example.domain.model.RitualType
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.domain.model.VerificationStatus
import com.example.ui.components.CompactProviderBar
import com.example.domain.model.formatDurationEs
import com.example.domain.model.validateRitualServiceDraft
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerificationRequestDialog
import com.example.ui.components.VerifiedProviderBadge
import com.example.ui.components.formatClp
import com.example.ui.components.formatRelativeTimeEs
import com.example.ui.theme.LocalVigiliaPalette
import com.example.ui.theme.VigiliaMotion
import com.example.ui.theme.vigiliaPressScale
import com.example.ui.viewmodel.RitualFilterState

@Composable
fun RitualsScreen(
    currentUser: UserProfile,
    services: List<RitualServiceItem>,
    requests: List<RitualRequestItem>,
    filterState: RitualFilterState,
    onSearchChange: (String) -> Unit,
    onSelectType: (RitualType?) -> Unit,
    onSelectSort: (RitualSortOption) -> Unit,
    onClearFilters: () -> Unit,
    onSaveService: (
        editServiceId: String?,
        title: String,
        ritualType: RitualType,
        description: String,
        priceClp: Int,
        durationMinutes: Int,
        modality: String,
        onSaved: () -> Unit
    ) -> Unit,
    onDeleteService: (String) -> Unit,
    onRequestService: (RitualServiceItem, String, () -> Unit) -> Unit,
    onUpdateRequestStatus: (String, RitualRequestStatus) -> Unit,
    allServices: List<RitualServiceItem> = services,
    onOpenChat: (String) -> Unit = {},
    onOpenPractitionerProfile: (String) -> Unit = {},
    onToggleVerifiedOnly: () -> Unit = {},
    onSubmitVerification: (specialty: String, note: String, onSubmitted: () -> Unit) -> Unit = { _, _, done -> done() },
    onOpenProviderDashboard: () -> Unit = {},
    allUsers: List<UserProfile> = emptyList(),
    openEditorTrigger: Int = 0,
    openRequestsTrigger: Int = 0
) {
    val palette = LocalVigiliaPalette.current
    val isPractitioner = currentUser.role == UserRole.PRACTITIONER

    var searchExpanded by remember { mutableStateOf(filterState.searchQuery.isNotBlank()) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showRequestsSheet by remember { mutableStateOf(false) }
    var showOnlyMyServices by remember { mutableStateOf(false) }
    var showVerificationDialog by remember { mutableStateOf(false) }
    var editorTarget by remember { mutableStateOf<RitualServiceItem?>(null) }
    var editorIsDuplicate by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteConfirmTarget by remember { mutableStateOf<RitualServiceItem?>(null) }
    var requestTarget by remember { mutableStateOf<RitualServiceItem?>(null) }

    LaunchedEffect(openEditorTrigger) {
        if (openEditorTrigger > 0 && isPractitioner) {
            editorTarget = null
            editorIsDuplicate = false
            showEditor = true
        }
    }

    LaunchedEffect(openRequestsTrigger) {
        if (openRequestsTrigger > 0) {
            showRequestsSheet = true
        }
    }

    LaunchedEffect(isPractitioner) {
        if (!isPractitioner) showOnlyMyServices = false
    }

    val myTotalServicesCount = remember(allServices, currentUser.id) {
        allServices.count { it.practitionerId == currentUser.id }
    }
    val pendingReceivedCount = remember(requests, currentUser.id) {
        requests.count {
            it.status == RitualRequestStatus.PENDING && it.practitionerId == currentUser.id
        }
    }
    val activePendingCount = remember(requests, currentUser.id) {
        requests.count {
            it.status == RitualRequestStatus.PENDING &&
                (it.practitionerId == currentUser.id || it.clientId == currentUser.id)
        }
    }
    val displayedServices = remember(services, showOnlyMyServices, currentUser.id, isPractitioner) {
        if (isPractitioner && showOnlyMyServices) {
            services.filter { it.practitionerId == currentUser.id }
        } else {
            services
        }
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
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Servicios y Rituales",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${displayedServices.size} disponibles · Mentorías, lecturas, talleres · CLP",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (searchExpanded) {
                                onSearchChange("")
                                searchExpanded = false
                            } else {
                                searchExpanded = true
                            }
                        },
                        modifier = Modifier.testTag("rituals_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (searchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                            contentDescription = if (searchExpanded) "Cerrar búsqueda" else "Buscar rituales",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showRequestsSheet = true },
                            modifier = Modifier.testTag("rituals_requests_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inbox,
                                contentDescription = "Ver solicitudes de rituales",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        if (activePendingCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 8.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(palette.accentSecondary)
                            )
                        }
                    }

                    if (isPractitioner) {
                        IconButton(
                            onClick = {
                                editorTarget = null
                                editorIsDuplicate = false
                                showEditor = true
                            },
                            modifier = Modifier.testTag("rituals_create_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Publicar ritual",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            if (isPractitioner) {
                CompactProviderBar(
                    myServicesCount = myTotalServicesCount,
                    pendingReceivedCount = pendingReceivedCount,
                    verificationStatus = currentUser.verificationStatus,
                    onPublishClick = {
                        editorTarget = null
                        editorIsDuplicate = false
                        showEditor = true
                    },
                    onOpenRequestsClick = { showRequestsSheet = true },
                    onOpenDashboardClick = onOpenProviderDashboard,
                    onRequestVerificationClick = { showVerificationDialog = true },
                    testTagPrefix = "rituals_provider_bar",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            AnimatedVisibility(
                visible = searchExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Buscar servicio o especialista...") },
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
                        if (filterState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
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
                        .testTag("rituals_search_input")
                )
            }

            val consumeHorizontalLeftover = remember {
                object : NestedScrollConnection {
                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset = Offset(x = available.x, y = 0f)

                    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                        Velocity(x = available.x, y = 0f)
                }
            }

            // Franja única y ordenada de filtros (tipo + verificados + alcance de prestador)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 6.dp)
                    .nestedScroll(consumeHorizontalLeftover),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    RitualTypeChip(
                        label = "Todos",
                        selected = filterState.selectedType == null,
                        onClick = { onSelectType(null) },
                        testTag = "ritual_filter_ALL"
                    )
                }
                items(RitualType.entries) { type ->
                    RitualTypeChip(
                        label = type.label,
                        selected = filterState.selectedType == type,
                        onClick = {
                            onSelectType(if (filterState.selectedType == type) null else type)
                        },
                        testTag = "ritual_filter_${type.name}"
                    )
                }
                item {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(palette.border)
                    )
                }
                item {
                    RitualTypeChip(
                        label = "Verificados",
                        selected = filterState.onlyVerified,
                        onClick = onToggleVerifiedOnly,
                        testTag = "rituals_filter_verified_only"
                    )
                }
                if (isPractitioner) {
                    item {
                        RitualTypeChip(
                            label = "Catálogo (${services.size})",
                            selected = !showOnlyMyServices,
                            onClick = { showOnlyMyServices = false },
                            testTag = "rituals_scope_all"
                        )
                    }
                    item {
                        RitualTypeChip(
                            label = "Míos ($myTotalServicesCount)",
                            selected = showOnlyMyServices,
                            onClick = { showOnlyMyServices = true },
                            testTag = "rituals_scope_mine"
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val countLabel = if (displayedServices.size == 1) "1 servicio" else "${displayedServices.size} servicios"
                Text(
                    text = if (filterState.selectedType == null) {
                        "$countLabel · CLP"
                    } else {
                        "$countLabel · ${filterState.selectedType.label}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )

                Box {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .vigiliaPressScale(0.94f)
                            .clip(RoundedCornerShape(50))
                            .clickable { sortMenuExpanded = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("rituals_sort_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Sort,
                            contentDescription = "Ordenar rituales",
                            tint = palette.accentSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = filterState.sortOption.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accentSecondary
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                        containerColor = palette.surfaceElevated
                    ) {
                        RitualSortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        color = palette.textPrimary
                                    )
                                },
                                leadingIcon = if (filterState.sortOption == option) {
                                    {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = palette.accentSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    onSelectSort(option)
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.border, thickness = 0.5.dp)

            AnimatedContent(
                targetState = displayedServices.isEmpty(),
                transitionSpec = {
                    (fadeIn(tween(220, easing = VigiliaMotion.StandardEasing)) +
                        scaleIn(initialScale = 0.98f, animationSpec = tween(220, easing = VigiliaMotion.StandardEasing)))
                        .togetherWith(fadeOut(tween(150, easing = VigiliaMotion.StandardEasing)))
                },
                label = "ritualsListEmptyTransition"
            ) { isEmpty ->
                if (isEmpty) {
                    val isEmptyMine = isPractitioner && showOnlyMyServices && myTotalServicesCount == 0
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isEmptyMine) Icons.Outlined.AutoAwesome else Icons.Outlined.Spa,
                            contentDescription = null,
                            tint = if (isEmptyMine) palette.accentSecondary else palette.textSecondary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (isEmptyMine) {
                                "Aún no has publicado servicios"
                            } else {
                                "No hay rituales con este filtro"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (isEmptyMine) {
                                "Usa una plantilla rápida para ofrecer tu primer ritual en menos de un minuto."
                            } else {
                                "Prueba cambiando el tipo de ritual o limpia la búsqueda."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                        if (isEmptyMine) {
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    editorTarget = null
                                    editorIsDuplicate = false
                                    showEditor = true
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .vigiliaPressScale(0.96f, enableHaptic = true)
                                    .testTag("rituals_empty_publish_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Publicar mi primer ritual")
                            }
                        } else if (filterState.selectedType != null || filterState.searchQuery.isNotBlank() || showOnlyMyServices || filterState.onlyVerified) {
                            TextButton(
                                onClick = {
                                    showOnlyMyServices = false
                                    onClearFilters()
                                },
                                modifier = Modifier.vigiliaPressScale(0.95f)
                            ) {
                                Text("Ver todos los rituales", color = palette.accentSecondary)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        items(displayedServices, key = { it.id }) { service ->
                            val isOwn = service.practitionerId == currentUser.id
                            RitualServiceCard(
                                service = service,
                                isOwnService = isOwn,
                                onOpenProfile = {
                                    if (!isOwn) onOpenPractitionerProfile(service.practitionerId)
                                },
                                onRequest = { requestTarget = service },
                                onDuplicate = {
                                    editorTarget = service
                                    editorIsDuplicate = true
                                    showEditor = true
                                },
                                onEdit = {
                                    editorTarget = service
                                    editorIsDuplicate = false
                                    showEditor = true
                                },
                                onDelete = { deleteConfirmTarget = service }
                            )
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }

    if (showEditor) {
        val editingId = if (editorIsDuplicate) null else editorTarget?.id
        RitualServiceEditorDialog(
            initialService = editorTarget,
            isDuplicate = editorIsDuplicate,
            onSave = { title, type, description, priceClp, durationMinutes, modality ->
                onSaveService(editingId, title, type, description, priceClp, durationMinutes, modality) {
                    showEditor = false
                    editorTarget = null
                    editorIsDuplicate = false
                }
            },
            onDismiss = {
                showEditor = false
                editorTarget = null
                editorIsDuplicate = false
            }
        )
    }

    if (showVerificationDialog) {
        VerificationRequestDialog(
            initialSpecialty = currentUser.verificationSpecialty.ifBlank { currentUser.practice },
            initialNote = currentUser.verificationNote,
            isResubmit = currentUser.verificationStatus == VerificationStatus.REJECTED,
            onSubmit = { specialty, note ->
                onSubmitVerification(specialty, note) {
                    showVerificationDialog = false
                }
            },
            onDismiss = { showVerificationDialog = false }
        )
    }

    deleteConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmTarget = null },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Eliminar ritual") },
            text = { Text("Se quitará \"${target.title}\" del directorio de servicios.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteService(target.id)
                        deleteConfirmTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.danger,
                        contentColor = palette.onAccent
                    )
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmTarget = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    requestTarget?.let { service ->
        val practitionerAvailability = remember(service.practitionerId, allUsers) {
            allUsers.firstOrNull { it.id == service.practitionerId }?.availability
                ?: com.example.domain.model.ProviderAvailability()
        }
        RequestRitualSheet(
            service = service,
            availability = practitionerAvailability,
            onSubmit = { note ->
                onRequestService(service, note) {
                    requestTarget = null
                }
            },
            onDismiss = { requestTarget = null }
        )
    }

    if (showRequestsSheet) {
        RitualRequestsSheet(
            currentUser = currentUser,
            requests = requests,
            onUpdateStatus = onUpdateRequestStatus,
            onOpenChat = { targetUserId ->
                showRequestsSheet = false
                onOpenChat(targetUserId)
            },
            onDismiss = { showRequestsSheet = false }
        )
    }
}

@Composable
private fun RitualTypeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalVigiliaPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) palette.accent else palette.surface,
        border = BorderStroke(
            width = if (selected) 1.dp else 0.5.dp,
            color = if (selected) palette.accent else palette.border
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .vigiliaPressScale(0.94f)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) palette.onAccent else palette.textPrimary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun RitualServiceCard(
    service: RitualServiceItem,
    isOwnService: Boolean,
    onOpenProfile: () -> Unit,
    onRequest: () -> Unit,
    onDuplicate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val durationLabel = formatDurationEs(service.durationMinutes)
    val metaLine = listOfNotNull(
        service.ritualType.label,
        durationLabel.takeIf { it.isNotBlank() },
        service.modality.takeIf { it.isNotBlank() }
    ).joinToString(" · ")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.bg)
            .testTag("ritual_card_${service.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (!isOwnService) {
                            Modifier.clickable(onClick = onOpenProfile)
                        } else Modifier
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UserAvatar(
                    alias = service.practitionerAlias,
                    avatarUri = service.practitionerAvatarUri,
                    size = 38.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "@${service.practitionerAlias}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (service.isVerifiedPractitioner) {
                            VerifiedProviderBadge(
                                status = VerificationStatus.VERIFIED,
                                compact = true
                            )
                        }
                    }
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = service.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = service.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatClp(service.priceClp),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.accentSecondary
                )

                if (isOwnService) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        OutlinedButton(
                            onClick = onEdit,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.75.dp, palette.border),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .vigiliaPressScale(0.95f)
                                .testTag("edit_ritual_${service.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Editar")
                        }
                        IconButton(
                            onClick = onDuplicate,
                            modifier = Modifier
                                .vigiliaPressScale(0.90f)
                                .testTag("duplicate_ritual_${service.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Duplicar ritual",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .vigiliaPressScale(0.90f)
                                .testTag("delete_ritual_${service.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Eliminar ritual",
                                tint = palette.danger
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = onRequest,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .vigiliaPressScale(0.955f, enableHaptic = true)
                            .testTag("request_ritual_${service.id}")
                    ) {
                        Text("Reservar", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        HorizontalDivider(color = palette.border.copy(alpha = 0.55f), thickness = 0.5.dp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RitualServiceEditorDialog(
    initialService: RitualServiceItem?,
    isDuplicate: Boolean,
    onSave: (
        title: String,
        ritualType: RitualType,
        description: String,
        priceClp: Int,
        durationMinutes: Int,
        modality: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val isEditing = initialService != null && !isDuplicate
    var title by remember(initialService, isDuplicate) {
        mutableStateOf(
            when {
                initialService == null -> ""
                isDuplicate -> "${initialService.title} (variante)"
                else -> initialService.title
            }
        )
    }
    var selectedType by remember(initialService, isDuplicate) {
        mutableStateOf(initialService?.ritualType ?: RitualType.MENTORIA)
    }
    var priceDigits by remember(initialService, isDuplicate) {
        mutableStateOf(initialService?.priceClp?.toString().orEmpty())
    }
    var durationMinutes by remember(initialService, isDuplicate) {
        mutableIntStateOf(initialService?.durationMinutes ?: 60)
    }
    var modality by remember(initialService, isDuplicate) {
        mutableStateOf(initialService?.modality?.ifBlank { "Online" } ?: "Online")
    }
    var description by remember(initialService, isDuplicate) {
        mutableStateOf(initialService?.description.orEmpty())
    }

    val parsedPrice = priceDigits.toIntOrNull() ?: 0
    val validationHint = validateRitualServiceDraft(title, parsedPrice, description)
    val isValid = validationHint == null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = {
            Text(
                when {
                    isEditing -> "Editar servicio"
                    isDuplicate -> "Duplicar servicio"
                    else -> "Publicar servicio"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isEditing && !isDuplicate) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Plantillas rápidas (opcional)",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(RITUAL_SERVICE_TEMPLATES, key = { it.id }) { tpl ->
                                Surface(
                                    onClick = {
                                        title = tpl.title
                                        selectedType = tpl.ritualType
                                        priceDigits = tpl.suggestedPriceClp.toString()
                                        durationMinutes = tpl.durationMinutes
                                        modality = tpl.modality
                                        description = tpl.description
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = palette.surfaceElevated,
                                    border = BorderStroke(0.75.dp, palette.accent.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("ritual_template_${tpl.id}")
                                ) {
                                    Text(
                                        text = tpl.chipLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = palette.accentSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nombre del ritual") },
                    placeholder = { Text("Ej. Limpieza energética de hogar") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ritual_editor_title")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Tipo de ritual",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RitualType.entries.forEach { type ->
                            val selected = selectedType == type
                            Surface(
                                onClick = { selectedType = type },
                                shape = RoundedCornerShape(50),
                                color = if (selected) palette.accentMuted else palette.surfaceElevated,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 0.75.dp,
                                    color = if (selected) palette.accent else palette.border
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = type.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = priceDigits,
                    onValueChange = { raw ->
                        priceDigits = raw.filter { it.isDigit() }.take(8)
                    },
                    label = { Text("Precio en pesos chilenos (CLP)") },
                    prefix = { Text("$") },
                    suffix = { Text("CLP") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        if (parsedPrice > 0) {
                            Text("Se mostrará como ${formatClp(parsedPrice)}")
                        } else {
                            Text("Ingresa un monto entero mayor a 0")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ritual_editor_price")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RITUAL_PRICE_PRESETS_CLP.forEach { preset ->
                        val selected = parsedPrice == preset
                        Surface(
                            onClick = { priceDigits = preset.toString() },
                            shape = RoundedCornerShape(50),
                            color = if (selected) palette.accentMuted else palette.surfaceElevated,
                            border = BorderStroke(
                                width = if (selected) 1.25.dp else 0.5.dp,
                                color = if (selected) palette.accent else palette.border
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("ritual_price_preset_$preset")
                        ) {
                            Text(
                                text = formatClp(preset),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) palette.accent else palette.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Modalidad",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RITUAL_MODALITY_OPTIONS.forEach { option ->
                            val selected = modality == option
                            Surface(
                                onClick = { modality = option },
                                shape = RoundedCornerShape(50),
                                color = if (selected) palette.accentMuted else palette.surfaceElevated,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 0.75.dp,
                                    color = if (selected) palette.accent else palette.border
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Duración estimada",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RITUAL_DURATION_PRESETS_MIN.forEach { mins ->
                            val selected = durationMinutes == mins
                            Surface(
                                onClick = { durationMinutes = mins },
                                shape = RoundedCornerShape(50),
                                color = if (selected) palette.accentMuted else palette.surfaceElevated,
                                border = BorderStroke(
                                    width = if (selected) 1.25.dp else 0.5.dp,
                                    color = if (selected) palette.accent else palette.border
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = formatDurationEs(mins),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) palette.accent else palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Qué incluye el servicio") },
                    placeholder = { Text("Describe materiales, formato, duración y qué recibirá la persona...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ritual_editor_description")
                )

                if (validationHint != null) {
                    Text(
                        text = validationHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentSecondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, selectedType, description, parsedPrice, durationMinutes, modality) },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                modifier = Modifier.testTag("ritual_editor_confirm")
            ) {
                Text(if (isEditing) "Guardar cambios" else "Publicar")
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
internal fun RequestRitualSheet(
    service: RitualServiceItem,
    availability: com.example.domain.model.ProviderAvailability = com.example.domain.model.ProviderAvailability(),
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    var note by remember { mutableStateOf("") }

    // Build next 7 available days from provider's real schedule (fallback: next 7 calendar days)
    val availableDays = remember(availability.days) {
        val allowedDays = if (availability.days.isNotEmpty()) availability.days.toSet() else setOf(1, 2, 3, 4, 5, 6, 7)
        val cal = java.util.Calendar.getInstance()
        val results = mutableListOf<Triple<String, String, String>>() // dayShort, dayNum, fullLabel
        val monthFmt = java.text.SimpleDateFormat("MMM", java.util.Locale("es", "CL"))
        var guard = 0
        while (results.size < 7 && guard < 30) {
            val isoDay = when (cal.get(java.util.Calendar.DAY_OF_WEEK)) {
                java.util.Calendar.MONDAY -> 1
                java.util.Calendar.TUESDAY -> 2
                java.util.Calendar.WEDNESDAY -> 3
                java.util.Calendar.THURSDAY -> 4
                java.util.Calendar.FRIDAY -> 5
                java.util.Calendar.SATURDAY -> 6
                else -> 7
            }
            if (isoDay in allowedDays) {
                val shortLabel = com.example.domain.model.ProviderAvailabilityCodec.dayShortLabel(isoDay)
                val dayNum = cal.get(java.util.Calendar.DAY_OF_MONTH).toString()
                val monthLabel = monthFmt.format(cal.time).replace(".", "")
                results.add(Triple(shortLabel, dayNum, "$shortLabel $dayNum $monthLabel"))
            }
            cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
            guard++
        }
        results
    }

    val availableHours = remember(availability.startHour, availability.endHour) {
        val start = availability.startHour.coerceIn(0, 23)
        val end = availability.endHour.coerceIn(start + 1, 24)
        (start until end).map { com.example.domain.model.ProviderAvailabilityCodec.formatHour(it) }
    }

    var selectedDayIndex by remember { mutableStateOf(0) }
    var selectedHour by remember(availableHours) { mutableStateOf(availableHours.firstOrNull()) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Reservar sesión",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "${service.title} · @${service.practitionerAlias} · ${formatClp(service.priceClp)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }

            if (availableDays.isNotEmpty() && availableHours.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Elige un día",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableDays.forEachIndexed { idx, (dayShort, dayNum, _) ->
                            val isSelected = idx == selectedDayIndex
                            Surface(
                                onClick = { selectedDayIndex = idx },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) palette.accent else palette.surfaceElevated,
                                border = BorderStroke(
                                    0.75.dp,
                                    if (isSelected) palette.accent else palette.border
                                ),
                                modifier = Modifier
                                    .size(width = 56.dp, height = 64.dp)
                                    .testTag("booking_day_$idx")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = dayShort,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) palette.onAccent else palette.textSecondary
                                    )
                                    Text(
                                        text = dayNum,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) palette.onAccent else palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Elige un horario",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableHours.forEach { hour ->
                            val isSelected = hour == selectedHour
                            Surface(
                                onClick = { selectedHour = hour },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) palette.accentMuted else palette.surfaceElevated,
                                border = BorderStroke(
                                    0.75.dp,
                                    if (isSelected) palette.accent else palette.border
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("booking_hour_$hour")
                            ) {
                                Text(
                                    text = hour,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) palette.accent else palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Nota adicional (opcional)") },
                placeholder = { Text("Cuéntale brevemente qué buscas...") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ritual_request_note_input")
            )

            Text(
                text = "El pago se coordina por chat. Vigilia no cobra dentro de la app.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar", color = palette.textSecondary)
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val chosenDay = availableDays.getOrNull(selectedDayIndex)?.third
                        val chosenHour = selectedHour
                        val slotPrefix = if (chosenDay != null && chosenHour != null) {
                            "Horario elegido: $chosenDay · $chosenHour"
                        } else null
                        val finalNote = listOfNotNull(
                            slotPrefix,
                            note.trim().takeIf { it.isNotBlank() }
                        ).joinToString("\n")
                        onSubmit(finalNote)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier.testTag("ritual_request_submit")
                ) {
                    Text("Confirmar reserva")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RitualRequestsSheet(
    currentUser: UserProfile,
    requests: List<RitualRequestItem>,
    onUpdateStatus: (String, RitualRequestStatus) -> Unit,
    onOpenChat: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val sentRequests = remember(requests, currentUser.id) {
        requests.filter { it.clientId == currentUser.id }
    }
    val receivedRequests = remember(requests, currentUser.id) {
        requests.filter { it.practitionerId == currentUser.id }
    }
    val showBothTabs = currentUser.role == UserRole.PRACTITIONER || receivedRequests.isNotEmpty()
    var selectedTab by remember(showBothTabs) {
        mutableIntStateOf(if (showBothTabs && receivedRequests.isNotEmpty()) 1 else 0)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                text = "Solicitudes de rituales",
                style = MaterialTheme.typography.headlineSmall
            )

            if (showBothTabs) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = palette.surface,
                    contentColor = palette.textPrimary
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Enviadas (${sentRequests.size})") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Recibidas (${receivedRequests.size})") }
                    )
                }
            }

            val visibleList = if (!showBothTabs || selectedTab == 0) sentRequests else receivedRequests
            val isReceivedTab = showBothTabs && selectedTab == 1

            if (visibleList.isEmpty()) {
                Text(
                    text = if (isReceivedTab) {
                        "Aún no has recibido solicitudes en tus rituales."
                    } else {
                        "Todavía no has enviado solicitudes de rituales."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visibleList, key = { it.id }) { req ->
                        val targetUserId = if (isReceivedTab) req.clientId else req.practitionerId
                        RitualRequestCard(
                            request = req,
                            isReceivedView = isReceivedTab,
                            onUpdateStatus = { status -> onUpdateStatus(req.id, status) },
                            onOpenChat = { onOpenChat(targetUserId) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun RitualRequestCard(
    request: RitualRequestItem,
    isReceivedView: Boolean,
    onUpdateStatus: (RitualRequestStatus) -> Unit,
    onOpenChat: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val statusColor: Color = when (request.status) {
        RitualRequestStatus.PENDING -> palette.accentSecondary
        RitualRequestStatus.ACCEPTED -> palette.accent
        RitualRequestStatus.COMPLETED -> palette.accent
        RitualRequestStatus.REJECTED -> palette.danger
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(0.5.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = request.serviceTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusColor.copy(alpha = 0.16f),
                    border = BorderStroke(0.5.dp, statusColor.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = request.status.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = if (isReceivedView) {
                    "Solicitado por @${request.clientAlias} · ${formatClp(request.priceClp)} · ${formatRelativeTimeEs(request.createdAt)}"
                } else {
                    "Para @${request.practitionerAlias} · ${formatClp(request.priceClp)} · ${formatRelativeTimeEs(request.createdAt)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            if (request.note.isNotBlank()) {
                Text(
                    text = "\"${request.note}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary
                )
            }

            if (isReceivedView && request.status == RitualRequestStatus.PENDING) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onUpdateStatus(RitualRequestStatus.REJECTED) },
                        border = BorderStroke(0.75.dp, palette.danger),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("Rechazar", color = palette.danger)
                    }
                    Button(
                        onClick = { onUpdateStatus(RitualRequestStatus.ACCEPTED) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("Aceptar")
                    }
                }
            } else if (isReceivedView && request.status == RitualRequestStatus.ACCEPTED) {
                OutlinedButton(
                    onClick = { onUpdateStatus(RitualRequestStatus.COMPLETED) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Text("Marcar como completada")
                }
            }

            if (request.status != RitualRequestStatus.REJECTED) {
                TextButton(
                    onClick = onOpenChat,
                    modifier = Modifier
                        .align(Alignment.End)
                        .minimumInteractiveComponentSize()
                        .testTag("ritual_request_chat_${request.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = palette.accentSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isReceivedView) "Escribir a @${request.clientAlias}" else "Escribir a @${request.practitionerAlias}",
                        color = palette.accentSecondary
                    )
                }
            }
        }
    }
}
