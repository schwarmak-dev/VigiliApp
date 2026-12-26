package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ModerationReportItem
import com.example.domain.model.ReportStatus
import com.example.domain.model.UserProfile
import com.example.domain.model.VerificationStatus
import com.example.ui.components.VerifiedProviderBadge
import com.example.ui.theme.LocalVigiliaPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModerationScreen(
    currentUserId: String,
    reports: List<ModerationReportItem>,
    onBack: () -> Unit,
    onResolveReport: (reportId: String, status: ReportStatus, note: String) -> Unit,
    onApplyReportAction: (reportId: String, removeContent: Boolean, blockAuthor: Boolean, note: String) -> Unit,
    verificationRequests: List<UserProfile> = emptyList(),
    onReviewVerification: (targetUserId: String, approve: Boolean, note: String) -> Unit = { _, _, _ -> },
    isAdminAuthorized: Boolean = true
) {
    val palette = LocalVigiliaPalette.current
    var activeTab by remember { mutableIntStateOf(0) }
    var selectedStatus by remember { mutableStateOf<ReportStatus?>(ReportStatus.PENDING) }
    var activeReport by remember { mutableStateOf<ModerationReportItem?>(null) }

    val pendingCount = remember(reports) { reports.count { it.status == ReportStatus.PENDING } }
    val pendingVerificationCount = remember(verificationRequests) {
        verificationRequests.count { it.verificationStatus == VerificationStatus.PENDING }
    }
    val actionedCount = remember(reports) { reports.count { it.status == ReportStatus.ACTIONED } }
    val dismissedCount = remember(reports) { reports.count { it.status == ReportStatus.DISMISSED } }

    val filteredReports = remember(reports, selectedStatus) {
        if (selectedStatus == null) reports
        else reports.filter { it.status == selectedStatus }
    }

    BackHandler(onBack = onBack)

    if (!isAdminAuthorized) {
        Scaffold(
            containerColor = palette.bg,
            topBar = {
                TopAppBar(
                    title = { Text("Moderación y verificación") },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("moderation_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Volver"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = palette.bg,
                        titleContentColor = palette.textPrimary,
                        navigationIconContentColor = palette.textPrimary
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("moderation_access_denied")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Acceso restringido",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Solo las cuentas de administración verificadas pueden revisar reportes y aprobar prestadores.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(onClick = onBack) {
                        Text("Volver")
                    }
                }
            }
        }
        return
    }

    Scaffold(
        containerColor = palette.bg,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Moderación y verificación",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "$pendingCount reporte(s) · $pendingVerificationCount verificación(es) pendientes",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("moderation_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Volver a configuración"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = palette.bg,
                        titleContentColor = palette.textPrimary,
                        navigationIconContentColor = palette.textPrimary
                    )
                )
                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = palette.bg,
                    contentColor = palette.textPrimary
                ) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("Reportes ($pendingCount)") },
                        modifier = Modifier.testTag("moderation_tab_reports")
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("Verificaciones ($pendingVerificationCount)") },
                        modifier = Modifier.testTag("moderation_tab_verifications")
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activeTab == 1) {
                    if (verificationRequests.isEmpty()) {
                        item(key = "empty_verifications") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Verified,
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "Sin solicitudes de verificación",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Cuando un prestador solicite su insignia verificada aparecerá aquí para aprobación.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    } else {
                        items(verificationRequests, key = { "ver_${it.id}" }) { practitioner ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.surface,
                                border = BorderStroke(0.5.dp, palette.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("moderation_verification_card_${practitioner.id}")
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "@${practitioner.alias}",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = practitioner.verificationSpecialty.ifBlank { practitioner.practice },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.accentSecondary
                                            )
                                        }
                                        VerifiedProviderBadge(status = practitioner.verificationStatus)
                                    }
                                    if (practitioner.verificationNote.isNotBlank()) {
                                        Text(
                                            text = practitioner.verificationNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textPrimary
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (practitioner.verificationStatus != VerificationStatus.REJECTED) {
                                            OutlinedButton(
                                                onClick = {
                                                    onReviewVerification(
                                                        practitioner.id,
                                                        false,
                                                        "No se pudo confirmar la información enviada."
                                                    )
                                                },
                                                border = BorderStroke(0.75.dp, palette.danger),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("verification_reject_${practitioner.id}")
                                            ) {
                                                Text("Rechazar", color = palette.danger)
                                            }
                                        }
                                        if (practitioner.verificationStatus != VerificationStatus.VERIFIED) {
                                            Button(
                                                onClick = {
                                                    onReviewVerification(
                                                        practitioner.id,
                                                        true,
                                                        practitioner.verificationNote
                                                    )
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = palette.accent,
                                                    contentColor = palette.onAccent
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("verification_approve_${practitioner.id}")
                                            ) {
                                                Text("Aprobar")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                item(key = "stats_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModerationStatTile(
                            label = "Pendientes",
                            value = pendingCount,
                            highlight = pendingCount > 0,
                            modifier = Modifier.weight(1f)
                        )
                        ModerationStatTile(
                            label = "Con acción",
                            value = actionedCount,
                            highlight = false,
                            modifier = Modifier.weight(1f)
                        )
                        ModerationStatTile(
                            label = "Descartados",
                            value = dismissedCount,
                            highlight = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item(key = "filter_chips") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedStatus == null,
                            onClick = { selectedStatus = null },
                            label = { Text("Todos (${reports.size})") },
                            modifier = Modifier.testTag("moderation_filter_all")
                        )
                        FilterChip(
                            selected = selectedStatus == ReportStatus.PENDING,
                            onClick = { selectedStatus = ReportStatus.PENDING },
                            label = { Text("Pendientes ($pendingCount)") },
                            modifier = Modifier.testTag("moderation_filter_pending")
                        )
                        FilterChip(
                            selected = selectedStatus == ReportStatus.ACTIONED,
                            onClick = { selectedStatus = ReportStatus.ACTIONED },
                            label = { Text("Con acción") },
                            modifier = Modifier.testTag("moderation_filter_actioned")
                        )
                        FilterChip(
                            selected = selectedStatus == ReportStatus.REVIEWED,
                            onClick = { selectedStatus = ReportStatus.REVIEWED },
                            label = { Text("Revisados") },
                            modifier = Modifier.testTag("moderation_filter_reviewed")
                        )
                        FilterChip(
                            selected = selectedStatus == ReportStatus.DISMISSED,
                            onClick = { selectedStatus = ReportStatus.DISMISSED },
                            label = { Text("Descartados") },
                            modifier = Modifier.testTag("moderation_filter_dismissed")
                        )
                    }
                }

                if (filteredReports.isEmpty()) {
                    item(key = "empty_reports") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = when (selectedStatus) {
                                    ReportStatus.PENDING -> "No hay reportes pendientes"
                                    null -> "No hay reportes registrados"
                                    else -> "Sin reportes en esta categoría"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Cuando alguien reporte una publicación, mensaje, ritual o cuenta aparecerá aquí para revisión.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                } else {
                    items(filteredReports, key = { it.id }) { report ->
                        ModerationReportCard(
                            report = report,
                            onReview = { activeReport = report },
                            onDismiss = {
                                onResolveReport(report.id, ReportStatus.DISMISSED, "Descartado tras revisión")
                            },
                            onReopen = {
                                onResolveReport(report.id, ReportStatus.PENDING, "")
                            }
                        )
                    }
                }
                }
            }
        }
    }

    activeReport?.let { target ->
        ReviewReportDialog(
            report = target,
            currentUserId = currentUserId,
            onDismiss = { activeReport = null },
            onApply = { removeContent, blockAuthor, note ->
                onApplyReportAction(target.id, removeContent, blockAuthor, note)
                activeReport = null
            },
            onDismissReport = { note ->
                onResolveReport(target.id, ReportStatus.DISMISSED, note)
                activeReport = null
            }
        )
    }
}

@Composable
private fun ModerationStatTile(
    label: String,
    value: Int,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalVigiliaPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlight) palette.accentMuted else palette.surface,
        border = BorderStroke(
            width = 0.5.dp,
            color = if (highlight) palette.accentSecondary.copy(alpha = 0.6f) else palette.border
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (highlight) palette.accentSecondary else palette.textPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ModerationReportCard(
    report: ModerationReportItem,
    onReview: () -> Unit,
    onDismiss: () -> Unit,
    onReopen: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val statusColor = when (report.status) {
        ReportStatus.PENDING -> palette.accentSecondary
        ReportStatus.ACTIONED -> palette.danger
        ReportStatus.REVIEWED -> palette.accent
        ReportStatus.DISMISSED -> palette.textSecondary
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surface,
        border = BorderStroke(0.5.dp, palette.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("moderation_report_card_${report.id}")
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
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = report.status.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "${report.targetTypeLabel} · ${formatGroupInboxTimeEs(report.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }

            Text(
                text = report.reason.label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(0.5.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (!report.targetAuthorAlias.isNullOrBlank()) {
                        Text(
                            text = "Autor: @${report.targetAuthorAlias}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.accentSecondary
                        )
                    }
                    Text(
                        text = report.targetPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (report.targetExists) palette.textPrimary else palette.textSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = "Reportado por @${report.reporterAlias}" +
                    if (report.details.isNotBlank()) " · \"${report.details}\"" else "",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            if (report.resolutionNote.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.accentMuted.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = report.resolutionNote +
                            (report.resolvedByAlias?.let { " (@$it)" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textPrimary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (report.status == ReportStatus.PENDING) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("moderation_dismiss_${report.id}")
                    ) {
                        Text("Descartar", color = palette.textSecondary)
                    }
                    Button(
                        onClick = onReview,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier.testTag("moderation_review_${report.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Gavel,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text("Revisar")
                    }
                } else {
                    OutlinedButton(
                        onClick = onReopen,
                        border = BorderStroke(0.75.dp, palette.border),
                        modifier = Modifier.testTag("moderation_reopen_${report.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text("Reabrir")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewReportDialog(
    report: ModerationReportItem,
    currentUserId: String,
    onDismiss: () -> Unit,
    onApply: (removeContent: Boolean, blockAuthor: Boolean, note: String) -> Unit,
    onDismissReport: (note: String) -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val canDeleteContent = report.targetExists && report.targetType != "user"
    val canBlockAuthor = report.targetAuthorId != null && report.targetAuthorId != currentUserId

    var removeContent by remember(report.id) { mutableStateOf(false) }
    var blockAuthor by remember(report.id) { mutableStateOf(false) }
    var note by remember(report.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = { Text("Revisar reporte") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${report.targetTypeLabel}: ${report.reason.label}",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary
                )
                Text(
                    text = report.targetPreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )

                if (canDeleteContent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = removeContent,
                            onCheckedChange = { removeContent = it },
                            modifier = Modifier.testTag("moderation_action_remove_content")
                        )
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = palette.danger,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = "Eliminar contenido reportado",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                    }
                }

                if (canBlockAuthor) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = blockAuthor,
                            onCheckedChange = { blockAuthor = it },
                            modifier = Modifier.testTag("moderation_action_block_author")
                        )
                        Icon(
                            imageVector = Icons.Outlined.Block,
                            contentDescription = null,
                            tint = palette.danger,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = "Bloquear a @${report.targetAuthorAlias ?: "autor"} en toda la app",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota de resolución (opcional)") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("moderation_resolution_note")
                )

                Spacer(Modifier.height(2.dp))
                TextButton(
                    onClick = { onDismissReport(note.ifBlank { "Sin infracción encontrada" }) },
                    modifier = Modifier
                        .align(Alignment.Start)
                        .testTag("moderation_action_dismiss")
                ) {
                    Text("Descartar sin acción", color = palette.textSecondary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(removeContent, blockAuthor, note) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (removeContent || blockAuthor) palette.danger else palette.accent,
                    contentColor = palette.onAccent
                ),
                modifier = Modifier.testTag("moderation_action_apply")
            ) {
                Text(if (removeContent || blockAuthor) "Aplicar acción" else "Marcar revisado")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
