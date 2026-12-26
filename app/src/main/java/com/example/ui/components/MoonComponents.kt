package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.lunar.LunarStatus
import com.example.domain.model.Hemisphere
import com.example.ui.theme.LocalVigiliaPalette
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos

/**
 * Icono lunar geométrico y monocromático dibujado en Canvas.
 * Respeta el Hemisferio Norte (creciente iluminada a la derecha)
 * y Hemisferio Sur (creciente iluminada a la izquierda).
 */
@Composable
fun MoonPhaseCanvas(
    phaseFraction: Double,
    hemisphere: Hemisphere,
    litColor: Color,
    shadowColor: Color,
    strokeColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "Fase lunar ${((1.0 - cos(2.0 * Math.PI * phaseFraction)) / 2.0 * 100).toInt()} por ciento iluminada"
            }
    ) {
        val radius = this.size.minDimension / 2f - 1.5f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        drawCircle(color = shadowColor, radius = radius, center = center)

        val p = phaseFraction.toFloat().coerceIn(0f, 1f)
        val isWaxing = p <= 0.5f
        val k = cos(2.0 * Math.PI * p).toFloat()
        val rx = abs(k) * radius

        val litRight = if (hemisphere == Hemisphere.NORTH) isWaxing else !isWaxing

        if (p in 0.02f..0.98f) {
            val ovalRect = Rect(
                center.x - rx,
                center.y - radius,
                center.x + rx,
                center.y + radius
            )
            val circleRect = Rect(
                center.x - radius,
                center.y - radius,
                center.x + radius,
                center.y + radius
            )

            val litPath = Path()
            if (litRight) {
                litPath.arcTo(circleRect, -90f, 180f, true)
                val crescentShape = p < 0.25f || p > 0.75f
                if (rx > 0.5f) {
                    if (crescentShape) {
                        litPath.arcTo(ovalRect, 90f, -180f, false)
                    } else {
                        litPath.arcTo(ovalRect, 90f, 180f, false)
                    }
                } else {
                    litPath.lineTo(center.x, center.y - radius)
                }
            } else {
                litPath.arcTo(circleRect, 90f, 180f, true)
                val crescentShape = p < 0.25f || p > 0.75f
                if (rx > 0.5f) {
                    if (crescentShape) {
                        litPath.arcTo(ovalRect, -90f, -180f, false)
                    } else {
                        litPath.arcTo(ovalRect, -90f, 180f, false)
                    }
                } else {
                    litPath.lineTo(center.x, center.y + radius)
                }
            }
            litPath.close()
            drawPath(path = litPath, color = litColor)
        }

        drawCircle(
            color = strokeColor,
            radius = radius,
            center = center,
            style = Stroke(width = 1.4.dp.toPx())
        )
    }
}

@Composable
fun LunarHeaderPill(
    lunarStatus: LunarStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVigiliaPalette.current
    Surface(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("lunar_header_pill"),
        shape = RoundedCornerShape(50),
        color = palette.surfaceElevated.copy(alpha = 0.75f),
        border = BorderStroke(0.5.dp, palette.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MoonPhaseCanvas(
                phaseFraction = lunarStatus.phaseFraction,
                hemisphere = lunarStatus.hemisphere,
                litColor = palette.accentSecondary,
                shadowColor = palette.surface,
                strokeColor = palette.accentSecondary.copy(alpha = 0.55f),
                size = 16.dp
            )
            Text(
                text = "${lunarStatus.phaseName} · ${lunarStatus.illuminationPercent}%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.textPrimary,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LunarDetailSheet(
    lunarStatus: LunarStatus,
    onSelectHemisphere: (Hemisphere) -> Unit,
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MoonPhaseCanvas(
                    phaseFraction = lunarStatus.phaseFraction,
                    hemisphere = lunarStatus.hemisphere,
                    litColor = palette.textPrimary,
                    shadowColor = palette.bg,
                    strokeColor = palette.textSecondary,
                    size = 56.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = lunarStatus.phaseName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${lunarStatus.illuminationPercent}% de iluminación · Edad ${
                            String.format(Locale.US, "%.1f", lunarStatus.lunarAgeDays)
                        } días",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }

            Surface(
                color = palette.surfaceElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${lunarStatus.localDateTimeLabel} (${lunarStatus.gmtOffsetLabel})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                    }
                    Text(
                        text = "Zona del dispositivo: ${lunarStatus.timeZoneId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    HorizontalDivider(color = palette.border)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Próxima Luna llena",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                            Text(
                                text = formatDaysLabel(lunarStatus.daysToNextFullMoon),
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Próxima Luna nueva",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                            Text(
                                text = formatDaysLabel(lunarStatus.daysToNextNewMoon),
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Public,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Orientación según tu hemisferio",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Hemisphere.entries.forEach { hemi ->
                        val selected = lunarStatus.hemisphere == hemi
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectHemisphere(hemi) },
                            modifier = Modifier.testTag("hemisphere_chip_${hemi.id}"),
                            label = { Text(hemi.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentMuted,
                                selectedLabelColor = palette.textPrimary,
                                containerColor = palette.surfaceElevated,
                                labelColor = palette.textSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = palette.border,
                                selectedBorderColor = palette.accent
                            )
                        )
                    }
                }
                Text(
                    text = "Cálculo astronómico local sin conexión ni servicios externos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun formatDaysLabel(days: Double): String {
    return if (days < 0.8) "Hoy / < 1 día" else "En ${String.format(Locale.US, "%.1f", days)} días"
}
