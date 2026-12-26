package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.VerificationStatus
import com.example.ui.theme.LocalVigiliaPalette
import com.example.ui.theme.vigiliaPressScale

@Composable
fun CompactProviderBar(
    myServicesCount: Int,
    pendingReceivedCount: Int,
    verificationStatus: VerificationStatus,
    onPublishClick: () -> Unit,
    onOpenRequestsClick: () -> Unit,
    onOpenDashboardClick: () -> Unit,
    onRequestVerificationClick: () -> Unit,
    testTagPrefix: String = "provider_bar",
    modifier: Modifier = Modifier
) {
    val palette = LocalVigiliaPalette.current
    val needsVerification = verificationStatus == VerificationStatus.NONE ||
        verificationStatus == VerificationStatus.REJECTED

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.accentMuted.copy(alpha = 0.42f),
        border = BorderStroke(0.75.dp, palette.accent.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .testTag(testTagPrefix)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = palette.accentSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (myServicesCount == 1) "1 activo" else "$myServicesCount activos",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                when (verificationStatus) {
                    VerificationStatus.VERIFIED -> Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Prestador verificado",
                        tint = palette.accentSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    VerificationStatus.PENDING -> Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = "Verificación en revisión",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    else -> Unit
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onPublishClick,
                    modifier = Modifier
                        .vigiliaPressScale(0.90f)
                        .testTag("${testTagPrefix}_publish_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Publicar servicio",
                        tint = palette.accentSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onOpenRequestsClick,
                    modifier = Modifier
                        .vigiliaPressScale(0.90f)
                        .testTag("${testTagPrefix}_requests_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Inbox,
                            contentDescription = if (pendingReceivedCount > 0) {
                                "Solicitudes ($pendingReceivedCount pendientes)"
                            } else {
                                "Solicitudes"
                            },
                            tint = if (pendingReceivedCount > 0) palette.accentSecondary else palette.textPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                        if (pendingReceivedCount > 0) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(palette.accent)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = if (pendingReceivedCount > 9) "9+" else pendingReceivedCount.toString(),
                                    color = palette.onAccent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (needsVerification) {
                    IconButton(
                        onClick = onRequestVerificationClick,
                        modifier = Modifier
                            .vigiliaPressScale(0.90f)
                            .testTag("${testTagPrefix}_verify_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = if (verificationStatus == VerificationStatus.REJECTED) {
                                "Reenviar verificación"
                            } else {
                                "Solicitar verificación"
                            },
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onOpenDashboardClick,
                    modifier = Modifier
                        .vigiliaPressScale(0.90f)
                        .testTag("${testTagPrefix}_dashboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BarChart,
                        contentDescription = "Panel de prestador",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}
