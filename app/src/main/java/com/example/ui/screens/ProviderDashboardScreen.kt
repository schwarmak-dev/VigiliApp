package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ProviderAvailability
import com.example.domain.model.ProviderAvailabilityCodec
import com.example.domain.model.ProviderEarningsSummary
import com.example.domain.model.RitualRequestItem
import com.example.domain.model.RitualRequestStatus
import com.example.domain.model.RitualType
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.domain.model.VerificationStatus
import com.example.domain.model.computeProviderEarnings
import com.example.ui.components.VerifiedProviderBadge
import com.example.ui.components.formatClp
import com.example.ui.theme.LocalVigiliaPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ProviderRequestFilter(val label: String) {
    ALL("Todas"),
    MENTORIAS("Mentorías"),
    PENDING("Pendientes"),
    ACCEPTED("Aceptadas"),
    COMPLETED("Completadas"),
    REJECTED("Rechazadas")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderDashboardScreen(
    currentUser: UserProfile,
    allRequests: List<RitualRequestItem>,
    myServicesCount: Int,
    onBack: () -> Unit,
    onUpdateRequestStatus: (String, RitualRequestStatus) -> Unit,
    onOpenChat: (String) -> Unit,
    onSaveAvailability: (ProviderAvailability, () -> Unit) -> Unit,
    onPublishService: () -> Unit = {},
    onOpenProfile: () -> Unit = {}
) {
    val palette = LocalVigiliaPalette.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var requestFilter by remember { mutableStateOf(ProviderRequestFilter.ALL) }

    val receivedRequests = remember(allRequests, currentUser.id) {
        allRequests
            .filter { it.practitionerId == currentUser.id }
            .sortedByDescending { it.createdAt }
    }
    val earnings = remember(allRequests, currentUser.id) {
        computeProviderEarnings(allRequests, currentUser.id)
    }

    var draftAccepting by remember(currentUser.id) {
        mutableStateOf(currentUser.availability.acceptingBookings)
    }
    var draftDays by remember(currentUser.id) {
        mutableStateOf(currentUser.availability.days.ifEmpty { listOf(1, 3, 5) })
    }
    var draftStartHour by remember(currentUser.id) {
        mutableIntStateOf(currentUser.availability.startHour)
    }
    var draftEndHour by remember(currentUser.id) {
        mutableIntStateOf(currentUser.availability.endHour.coerceAtLeast(currentUser.availability.startHour + 1))
    }
    var draftNote by remember(currentUser.id) {
        mutableStateOf(currentUser.availability.note)
    }
    var isSavingSchedule by remember { mutableStateOf(false) }

    LaunchedEffect(
        currentUser.availability.acceptingBookings,
        currentUser.availability.days,
        currentUser.availability.startHour,
        currentUser.availability.endHour,
        currentUser.availability.note
    ) {
        draftAccepting = currentUser.availability.acceptingBookings
        draftDays = currentUser.availability.days
        draftStartHour = currentUser.availability.startHour
        draftEndHour = currentUser.availability.endHour
        draftNote = currentUser.availability.note
    }

    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = palette.bg,
        topBar = {
            TopAppBar(
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Panel del prestador",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$myServicesCount ${if (myServicesCount == 1) "servicio activo" else "servicios activos"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("provider_dashboard_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                actions = {
                    if (currentUser.isVerifiedPractitioner) {
                        Box(modifier = Modifier.padding(end = 12.dp)) {
                            VerifiedProviderBadge(status = VerificationStatus.VERIFIED)
                        }
                    } else if (currentUser.role == UserRole.PRACTITIONER) {
                        IconButton(
                            onClick = onPublishService,
                            modifier = Modifier.testTag("provider_dashboard_publish_action")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Publicar servicio",
                                tint = palette.accentSecondary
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
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (currentUser.role != UserRole.PRACTITIONER) {
                NonPractitionerNotice(
                    onOpenProfile = onOpenProfile,
                    onBack = onBack,
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .padding(24.dp)
                )
                return@Box
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxSize()
            ) {
                // Quick availability status strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (currentUser.availability.acceptingBookings) {
                        palette.accentMuted.copy(alpha = 0.45f)
                    } else {
                        palette.surfaceElevated
                    },
                    border = BorderStroke(
                        0.75.dp,
                        if (currentUser.availability.acceptingBookings) {
                            palette.accent.copy(alpha = 0.45f)
                        } else {
                            palette.border
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("provider_status_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (currentUser.availability.acceptingBookings) {
                                            palette.accentSecondary
                                        } else {
                                            palette.textSecondary
                                        }
                                    )
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = if (currentUser.availability.acceptingBookings) {
                                        "Aceptando reservas"
                                    } else {
                                        "Agenda en pausa"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = currentUser.availability.summaryLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Switch(
                            checked = currentUser.availability.acceptingBookings,
                            onCheckedChange = { enabled ->
                                val next = currentUser.availability.copy(
                                    acceptingBookings = enabled,
                                    days = if (enabled && currentUser.availability.days.isEmpty()) {
                                        listOf(1, 3, 5)
                                    } else {
                                        currentUser.availability.days
                                    }
                                )
                                onSaveAvailability(next) {}
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.accent,
                                uncheckedThumbColor = palette.textSecondary,
                                uncheckedTrackColor = palette.surface
                            ),
                            modifier = Modifier.testTag("provider_quick_accepting_switch")
                        )
                    }
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = palette.bg,
                    contentColor = palette.textPrimary,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = palette.accentSecondary
                        )
                    },
                    divider = { HorizontalDivider(color = palette.border, thickness = 0.5.dp) }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Ingresos", maxLines = 1) },
                        modifier = Modifier.testTag("provider_tab_earnings")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            val badge = if (earnings.pendingCount > 0) " (${earnings.pendingCount})" else ""
                            Text("Solicitudes$badge", maxLines = 1)
                        },
                        modifier = Modifier.testTag("provider_tab_requests")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Horario", maxLines = 1) },
                        modifier = Modifier.testTag("provider_tab_schedule")
                    )
                }

                AnimatedContent(
                    targetState = selectedTab,
                    label = "provider_dashboard_tab_content",
                    modifier = Modifier.weight(1f)
                ) { tab ->
                    when (tab) {
                        0 -> EarningsOverviewTab(
                            earnings = earnings,
                            availability = currentUser.availability,
                            onViewRequests = {
                                requestFilter = if (earnings.pendingCount > 0) {
                                    ProviderRequestFilter.PENDING
                                } else {
                                    ProviderRequestFilter.ALL
                                }
                                selectedTab = 1
                            },
                            onViewMentorships = {
                                requestFilter = ProviderRequestFilter.MENTORIAS
                                selectedTab = 1
                            },
                            onEditSchedule = { selectedTab = 2 },
                            onPublishService = onPublishService
                        )

                        1 -> ProviderRequestsTab(
                            requests = receivedRequests,
                            selectedFilter = requestFilter,
                            pendingMentorshipsCount = earnings.mentorshipPendingCount,
                            onSelectFilter = { requestFilter = it },
                            onUpdateRequestStatus = onUpdateRequestStatus,
                            onOpenChat = onOpenChat
                        )

                        else -> AvailabilityEditorTab(
                            accepting = draftAccepting,
                            selectedDays = draftDays,
                            startHour = draftStartHour,
                            endHour = draftEndHour,
                            note = draftNote,
                            isSaving = isSavingSchedule,
                            onAcceptingChange = { draftAccepting = it },
                            onToggleDay = { day ->
                                draftDays = if (day in draftDays) {
                                    draftDays - day
                                } else {
                                    (draftDays + day).sorted()
                                }
                            },
                            onSetDaysPreset = { draftDays = it },
                            onStartHourChange = { next ->
                                val clamped = next.coerceIn(0, 23)
                                draftStartHour = clamped
                                if (draftEndHour <= clamped) {
                                    draftEndHour = (clamped + 1).coerceAtMost(24)
                                }
                            },
                            onEndHourChange = { next ->
                                draftEndHour = next.coerceIn(draftStartHour + 1, 24)
                            },
                            onNoteChange = { draftNote = it.take(200) },
                            onSave = {
                                isSavingSchedule = true
                                val payload = ProviderAvailabilityCodec.sanitize(
                                    ProviderAvailability(
                                        acceptingBookings = draftAccepting,
                                        days = draftDays,
                                        startHour = draftStartHour,
                                        endHour = draftEndHour,
                                        note = draftNote
                                    )
                                )
                                onSaveAvailability(payload) {
                                    isSavingSchedule = false
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NonPractitionerNotice(
    onOpenProfile: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVigiliaPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(0.75.dp, palette.border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("provider_non_practitioner_notice")
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = palette.accentSecondary,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = "Panel exclusivo para prestadores",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Text(
                text = "Cambia tu rol a Brujo / Bruja desde Editar perfil para gestionar solicitudes de mentoría, ingresos estimados y disponibilidad horaria.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.75.dp, palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Volver", color = palette.textPrimary)
                }
                Button(
                    onClick = onOpenProfile,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("provider_go_to_profile_button")
                ) {
                    Text("Ir a Perfil")
                }
            }
        }
    }
}

@Composable
private fun EarningsOverviewTab(
    earnings: ProviderEarningsSummary,
    availability: ProviderAvailability,
    onViewRequests: () -> Unit,
    onViewMentorships: () -> Unit,
    onEditSchedule: () -> Unit,
    onPublishService: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Estimated Earnings Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.surface,
                border = BorderStroke(0.75.dp, palette.accent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("provider_earnings_hero_card")
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    palette.accentMuted.copy(alpha = 0.65f),
                                    palette.surface
                                )
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.TrendingUp,
                                contentDescription = null,
                                tint = palette.accentSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Ingresos estimados",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textSecondary
                            )
                        }
                        Text(
                            text = "${earnings.completedCount + earnings.acceptedCount} confirmados",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentSecondary
                        )
                    }

                    Text(
                        text = formatClp(earnings.projectedTotalClp),
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        modifier = Modifier.testTag("provider_projected_earnings_value")
                    )

                    Text(
                        text = "Suma de servicios completados y aceptados (CLP referencial).",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )

                    EarningsBreakdownBar(
                        completedClp = earnings.completedClp,
                        acceptedClp = earnings.acceptedClp,
                        pendingClp = earnings.pendingClp,
                        completedColor = palette.accent,
                        acceptedColor = palette.accentSecondary,
                        pendingColor = palette.textSecondary.copy(alpha = 0.55f),
                        trackColor = palette.surfaceElevated
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LegendDotItem(
                            color = palette.accent,
                            label = "Completado",
                            value = formatClp(earnings.completedClp)
                        )
                        LegendDotItem(
                            color = palette.accentSecondary,
                            label = "En curso",
                            value = formatClp(earnings.acceptedClp)
                        )
                        LegendDotItem(
                            color = palette.textSecondary,
                            label = "Pendiente",
                            value = formatClp(earnings.pendingClp)
                        )
                    }
                }
            }
        }

        // 2x2 KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EarningsKpiCard(
                        title = "Completados",
                        value = formatClp(earnings.completedClp),
                        subtitle = "${earnings.completedCount} ${if (earnings.completedCount == 1) "sesión" else "sesiones"}",
                        icon = Icons.Outlined.Check,
                        accentTint = palette.accent,
                        modifier = Modifier.weight(1f)
                    )
                    EarningsKpiCard(
                        title = "En curso",
                        value = formatClp(earnings.acceptedClp),
                        subtitle = "${earnings.acceptedCount} ${if (earnings.acceptedCount == 1) "aceptada" else "aceptadas"}",
                        icon = Icons.Outlined.Schedule,
                        accentTint = palette.accentSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EarningsKpiCard(
                        title = "Por confirmar",
                        value = formatClp(earnings.pendingClp),
                        subtitle = "${earnings.pendingCount} ${if (earnings.pendingCount == 1) "pendiente" else "pendientes"}",
                        icon = Icons.Outlined.Inbox,
                        accentTint = palette.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    EarningsKpiCard(
                        title = "Ticket promedio",
                        value = formatClp(earnings.averageTicketClp),
                        subtitle = "${earnings.totalRequestsCount} totales",
                        icon = Icons.Outlined.AutoAwesome,
                        accentTint = palette.accentSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Mentorship breakdown card
        item {
            val mentorshipShare = if (earnings.completedClp > 0) {
                (earnings.mentorshipCompletedClp.toFloat() / earnings.completedClp.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                border = BorderStroke(0.75.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.School,
                                contentDescription = null,
                                tint = palette.accentSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Mentorías 1:1",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                        }
                        TextButton(
                            onClick = onViewMentorships,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("provider_view_mentorships_button")
                        ) {
                            Text("Ver mentorías", color = palette.accentSecondary)
                        }
                    }

                    Text(
                        text = "${earnings.mentorshipPendingCount} pendientes · ${earnings.mentorshipTotalCount} recibidas en total",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )

                    LinearProgressIndicator(
                        progress = { mentorshipShare },
                        color = palette.accent,
                        trackColor = palette.surfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Mentorías: ${formatClp(earnings.mentorshipCompletedClp)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Otros servicios: ${formatClp(earnings.otherCompletedClp)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        // Availability preview card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                border = BorderStroke(0.75.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = palette.accentSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Disponibilidad horaria",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = availability.summaryLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            if (availability.note.isNotBlank()) {
                                Text(
                                    text = availability.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    TextButton(
                        onClick = onEditSchedule,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("provider_edit_schedule_shortcut")
                    ) {
                        Text("Editar", color = palette.accentSecondary)
                    }
                }
            }
        }

        // Quick actions row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onViewRequests,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("provider_manage_requests_cta")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inbox,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Gestionar solicitudes", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onPublishService,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.75.dp, palette.border),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("provider_publish_new_cta")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Publicar", color = palette.textPrimary, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun EarningsBreakdownBar(
    completedClp: Int,
    acceptedClp: Int,
    pendingClp: Int,
    completedColor: Color,
    acceptedColor: Color,
    pendingColor: Color,
    trackColor: Color
) {
    val total = (completedClp + acceptedClp + pendingClp).toFloat()
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(50))
    ) {
        drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
        )
        if (total <= 0f) return@Canvas
        var startX = 0f
        val gap = 2.dp.toPx()

        val segments = listOf(
            completedClp.toFloat() to completedColor,
            acceptedClp.toFloat() to acceptedColor,
            pendingClp.toFloat() to pendingColor
        ).filter { it.first > 0f }

        segments.forEachIndexed { index, (amount, color) ->
            val rawWidth = (amount / total) * size.width
            val drawWidth = (rawWidth - if (index < segments.lastIndex) gap else 0f).coerceAtLeast(4f)
            drawRoundRect(
                color = color,
                topLeft = Offset(startX, 0f),
                size = Size(drawWidth.coerceAtMost(size.width - startX), size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
            startX += rawWidth
        }
    }
}

@Composable
private fun LegendDotItem(
    color: Color,
    label: String,
    value: String
) {
    val palette = LocalVigiliaPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary
        )
    }
}

@Composable
private fun EarningsKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentTint: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalVigiliaPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surface,
        border = BorderStroke(0.75.dp, palette.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun ProviderRequestsTab(
    requests: List<RitualRequestItem>,
    selectedFilter: ProviderRequestFilter,
    pendingMentorshipsCount: Int,
    onSelectFilter: (ProviderRequestFilter) -> Unit,
    onUpdateRequestStatus: (String, RitualRequestStatus) -> Unit,
    onOpenChat: (String) -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val filtered = remember(requests, selectedFilter) {
        when (selectedFilter) {
            ProviderRequestFilter.ALL -> requests
            ProviderRequestFilter.MENTORIAS -> requests.filter { it.ritualType == RitualType.MENTORIA }
            ProviderRequestFilter.PENDING -> requests.filter { it.status == RitualRequestStatus.PENDING }
            ProviderRequestFilter.ACCEPTED -> requests.filter { it.status == RitualRequestStatus.ACCEPTED }
            ProviderRequestFilter.COMPLETED -> requests.filter { it.status == RitualRequestStatus.COMPLETED }
            ProviderRequestFilter.REJECTED -> requests.filter { it.status == RitualRequestStatus.REJECTED }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ProviderRequestFilter.entries) { filter ->
                val isSelected = selectedFilter == filter
                val chipLabel = if (filter == ProviderRequestFilter.MENTORIAS && pendingMentorshipsCount > 0) {
                    "${filter.label} ($pendingMentorshipsCount)"
                } else {
                    filter.label
                }
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectFilter(filter) },
                    label = { Text(chipLabel, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentMuted,
                        selectedLabelColor = palette.accentSecondary,
                        containerColor = palette.surface,
                        labelColor = palette.textSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = palette.border,
                        selectedBorderColor = palette.accent.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("provider_filter_${filter.name.lowercase()}")
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inbox,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = if (selectedFilter == ProviderRequestFilter.MENTORIAS) {
                            "Aún no tienes solicitudes de mentoría"
                        } else {
                            "Sin solicitudes en esta vista"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Cuando alguien contrate uno de tus servicios, aparecerá aquí para que lo gestiones y coordines por DM.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { req ->
                    ProviderRequestCard(
                        request = req,
                        onUpdateStatus = { status -> onUpdateRequestStatus(req.id, status) },
                        onOpenChat = { onOpenChat(req.clientId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderRequestCard(
    request: RitualRequestItem,
    onUpdateStatus: (RitualRequestStatus) -> Unit,
    onOpenChat: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val isMentorship = request.ritualType == RitualType.MENTORIA
    val dateLabel = remember(request.createdAt) {
        SimpleDateFormat("d MMM · HH:mm", Locale("es", "CL")).format(Date(request.createdAt))
    }
    val statusColor = when (request.status) {
        RitualRequestStatus.PENDING -> palette.accentSecondary
        RitualRequestStatus.ACCEPTED -> palette.accent
        RitualRequestStatus.COMPLETED -> palette.accent
        RitualRequestStatus.REJECTED -> palette.danger
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(
            width = if (isMentorship && request.status == RitualRequestStatus.PENDING) 1.dp else 0.75.dp,
            color = if (isMentorship && request.status == RitualRequestStatus.PENDING) {
                palette.accent.copy(alpha = 0.55f)
            } else {
                palette.border
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("provider_request_card_${request.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isMentorship) palette.accentMuted else palette.surfaceElevated
                    ) {
                        Text(
                            text = request.ritualType.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isMentorship) palette.accentSecondary else palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusColor.copy(alpha = 0.14f)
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
                    text = formatClp(request.priceClp),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = request.serviceTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Solicita @${request.clientAlias} · $dateLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }

            if (request.note.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surfaceElevated
                ) {
                    Text(
                        text = request.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary.copy(alpha = 0.9f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (request.status) {
                    RitualRequestStatus.PENDING -> {
                        Button(
                            onClick = { onUpdateStatus(RitualRequestStatus.ACCEPTED) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("provider_accept_${request.id}")
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Aceptar", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onUpdateStatus(RitualRequestStatus.REJECTED) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.75.dp, palette.danger.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("provider_reject_${request.id}")
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = null,
                                tint = palette.danger,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Rechazar", color = palette.danger, maxLines = 1)
                        }
                    }

                    RitualRequestStatus.ACCEPTED -> {
                        Button(
                            onClick = { onUpdateStatus(RitualRequestStatus.COMPLETED) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("provider_complete_${request.id}")
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Marcar completada", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    RitualRequestStatus.COMPLETED,
                    RitualRequestStatus.REJECTED -> {
                        OutlinedButton(
                            onClick = onOpenChat,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.75.dp, palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("provider_dm_${request.id}")
                        ) {
                            Icon(
                                Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Escribir a @${request.clientAlias}", color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (request.status == RitualRequestStatus.PENDING || request.status == RitualRequestStatus.ACCEPTED) {
                    IconButton(
                        onClick = onOpenChat,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.surfaceElevated)
                            .testTag("provider_dm_${request.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Enviar mensaje a @${request.clientAlias}",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AvailabilityEditorTab(
    accepting: Boolean,
    selectedDays: List<Int>,
    startHour: Int,
    endHour: Int,
    note: String,
    isSaving: Boolean,
    onAcceptingChange: (Boolean) -> Unit,
    onToggleDay: (Int) -> Unit,
    onSetDaysPreset: (List<Int>) -> Unit,
    onStartHourChange: (Int) -> Unit,
    onEndHourChange: (Int) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val preview = remember(accepting, selectedDays, startHour, endHour, note) {
        ProviderAvailabilityCodec.formatSummary(
            ProviderAvailability(
                acceptingBookings = accepting,
                days = selectedDays,
                startHour = startHour,
                endHour = endHour,
                note = note
            )
        )
    }
    val canSave = !isSaving && (!accepting || selectedDays.isNotEmpty())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Preview & accepting toggle
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                border = BorderStroke(0.75.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Aceptar nuevas reservas",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Visible para quienes visiten tu perfil y servicios.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Switch(
                            checked = accepting,
                            onCheckedChange = onAcceptingChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.accent
                            ),
                            modifier = Modifier.testTag("schedule_accepting_switch")
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.surfaceElevated
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = palette.accentSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = preview,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary,
                                modifier = Modifier.testTag("schedule_summary_preview")
                            )
                        }
                    }
                }
            }
        }

        // Day selector
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                border = BorderStroke(0.75.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Días de atención",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ProviderAvailabilityCodec.ALL_DAYS.forEach { day ->
                            val selected = day in selectedDays
                            Surface(
                                shape = CircleShape,
                                color = if (selected) palette.accent else palette.surfaceElevated,
                                border = BorderStroke(
                                    0.75.dp,
                                    if (selected) palette.accent else palette.border
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable { onToggleDay(day) }
                                    .testTag("schedule_day_$day")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = ProviderAvailabilityCodec.dayLetter(day),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) palette.onAccent else palette.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PresetDayButton(
                            label = "Lun–Vie",
                            onClick = { onSetDaysPreset(listOf(1, 2, 3, 4, 5)) },
                            modifier = Modifier.weight(1f)
                        )
                        PresetDayButton(
                            label = "Todos",
                            onClick = { onSetDaysPreset(ProviderAvailabilityCodec.ALL_DAYS) },
                            modifier = Modifier.weight(1f)
                        )
                        PresetDayButton(
                            label = "Fin de sem.",
                            onClick = { onSetDaysPreset(listOf(6, 7)) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (accepting && selectedDays.isEmpty()) {
                        Text(
                            text = "Selecciona al menos un día o pausa tu agenda para guardar.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.danger
                        )
                    }
                }
            }
        }

        // Hour range
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                border = BorderStroke(0.75.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Franja horaria",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    HourStepperRow(
                        label = "Desde",
                        hour = startHour,
                        canDecrement = startHour > 0,
                        canIncrement = startHour < 23,
                        onDecrement = { onStartHourChange(startHour - 1) },
                        onIncrement = { onStartHourChange(startHour + 1) },
                        tagPrefix = "schedule_start"
                    )
                    HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                    HourStepperRow(
                        label = "Hasta",
                        hour = endHour,
                        canDecrement = endHour > startHour + 1,
                        canIncrement = endHour < 24,
                        onDecrement = { onEndHourChange(endHour - 1) },
                        onIncrement = { onEndHourChange(endHour + 1) },
                        tagPrefix = "schedule_end"
                    )
                }
            }
        }

        // Note
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                border = BorderStroke(0.75.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Nota para tus clientes (opcional)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = onNoteChange,
                        placeholder = { Text("Ej: Hora Chile (CLT) · Cupos online y presenciales") },
                        singleLine = false,
                        maxLines = 3,
                        supportingText = { Text("${note.length}/200") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("schedule_note_input")
                    )
                }
            }
        }

        // Save button
        item {
            Button(
                onClick = onSave,
                enabled = canSave,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("provider_save_availability_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(if (isSaving) "Guardando..." else "Guardar disponibilidad")
            }
        }
    }
}

@Composable
private fun PresetDayButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVigiliaPalette.current
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.75.dp, palette.border),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        modifier = modifier.height(48.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HourStepperRow(
    label: String,
    hour: Int,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    tagPrefix: String
) {
    val palette = LocalVigiliaPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onDecrement,
                enabled = canDecrement,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceElevated)
                    .testTag("${tagPrefix}_minus")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Remove,
                    contentDescription = "Restar una hora a $label",
                    tint = if (canDecrement) palette.textPrimary else palette.textSecondary
                )
            }
            Text(
                text = ProviderAvailabilityCodec.formatHour(hour),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                modifier = Modifier.widthIn(min = 60.dp)
            )
            IconButton(
                onClick = onIncrement,
                enabled = canIncrement,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceElevated)
                    .testTag("${tagPrefix}_plus")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Sumar una hora a $label",
                    tint = if (canIncrement) palette.textPrimary else palette.textSecondary
                )
            }
        }
    }
}
