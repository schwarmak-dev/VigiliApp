package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.media.VoicePlayerManager
import com.example.data.media.VoiceWaveformExtractor
import com.example.domain.model.ScheduledMessageItem
import com.example.domain.model.ScheduledMessageStatus
import com.example.ui.theme.LocalVigiliaPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun formatVoiceDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

fun formatScheduledTimestamp(millis: Long): String {
    val fmt = SimpleDateFormat("dd MMM · HH:mm", Locale("es", "CL"))
    return fmt.format(Date(millis))
}

@Composable
fun VoiceMessageBubblePlayer(
    messageId: String,
    audioUri: String,
    durationMs: Long,
    isMine: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalVigiliaPalette.current
    val context = LocalContext.current
    val playback by VoicePlayerManager.state.collectAsStateWithLifecycle()

    val isActive = playback.activeMessageId == messageId
    val isPlaying = isActive && playback.isPlaying
    val isBuffering = isActive && playback.isBuffering
    val totalMs = when {
        isActive && playback.durationMs > 0L -> playback.durationMs
        durationMs > 0L -> durationMs
        else -> 0L
    }
    val posMs = if (isActive) playback.positionMs else 0L
    val fraction = if (totalMs > 0L) (posMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f
    val errorText = if (isActive) playback.error else null

    val trackColor = if (isMine) palette.accent else palette.accentSecondary
    val unplayedBarColor = palette.border.copy(alpha = 0.9f)
    val speedLabel = VoicePlayerManager.formatSpeedLabel(playback.speed)

    var waveformBars by remember(messageId) {
        mutableStateOf(VoiceWaveformExtractor.generateFallbackEnvelope(messageId))
    }
    LaunchedEffect(messageId, audioUri) {
        waveformBars = VoiceWaveformExtractor.getWaveform(messageId, audioUri)
    }

    Column(
        modifier = modifier
            .widthIn(min = 212.dp, max = 272.dp)
            .testTag("voice_player_$messageId"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = { VoicePlayerManager.toggle(context, messageId, audioUri, durationMs) },
                modifier = Modifier.testTag("voice_toggle_$messageId")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(trackColor)
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            color = palette.onAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar nota de voz" else "Reproducir nota de voz",
                            tint = palette.onAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // Forma de onda real con toque directo para adelantar/retroceder
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .pointerInput(messageId, isActive, totalMs) {
                            detectTapGestures { offset ->
                                if (size.width > 0 && totalMs > 0L) {
                                    val seekFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    if (!isActive) {
                                        VoicePlayerManager.toggle(context, messageId, audioUri, durationMs)
                                    } else {
                                        VoicePlayerManager.seekTo(messageId, seekFraction)
                                    }
                                }
                            }
                        }
                        .testTag("voice_waveform_$messageId")
                ) {
                    val count = waveformBars.size.coerceAtLeast(1)
                    val gap = 2.5.dp.toPx()
                    val totalGap = gap * (count - 1)
                    val barW = ((size.width - totalGap) / count).coerceAtLeast(1.8.dp.toPx())
                    val maxH = size.height * 0.92f
                    val minH = 4.dp.toPx()

                    waveformBars.forEachIndexed { idx, amp ->
                        val barFraction = idx.toFloat() / count.toFloat()
                        val played = isActive && (isPlaying || posMs > 0L) && barFraction <= fraction
                        val h = (minH + (maxH - minH) * amp.coerceIn(0f, 1f))
                        val x = idx * (barW + gap)
                        drawRoundRect(
                            color = if (played) trackColor else unplayedBarColor,
                            topLeft = Offset(x, (size.height - h) / 2f),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isActive && (isPlaying || posMs > 0L)) {
                            "${formatVoiceDuration(posMs)} / ${formatVoiceDuration(totalMs)}"
                        } else {
                            formatVoiceDuration(totalMs)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = palette.textSecondary
                    )

                    Surface(
                        onClick = { VoicePlayerManager.cycleSpeed() },
                        shape = RoundedCornerShape(50),
                        color = if (playback.speed > 1.05f) trackColor.copy(alpha = 0.16f) else palette.surfaceElevated,
                        border = BorderStroke(
                            0.5.dp,
                            if (playback.speed > 1.05f) trackColor.copy(alpha = 0.55f) else palette.border
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("voice_speed_$messageId")
                    ) {
                        Text(
                            text = speedLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (playback.speed > 1.05f) trackColor else palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.danger,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

@Composable
fun VoiceRecordingInlineBar(
    elapsedMs: Long,
    onCancel: () -> Unit,
    onSend: () -> Unit,
    amplitude: Float = 0f,
    onSchedule: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalVigiliaPalette.current
    val pulse = rememberInfiniteTransition(label = "voiceRecPulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "recDotAlpha"
    )
    val safeAmp = amplitude.coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surface,
        border = BorderStroke(0.75.dp, palette.danger.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_recording_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(palette.danger)
            )
            Text(
                text = formatVoiceDuration(elapsedMs),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )
            // Mini barras reactivas a la amplitud real del micrófono
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
            ) {
                val bars = 12
                val gap = 3.dp.toPx()
                val barW = 2.6.dp.toPx()
                val startX = 2.dp.toPx()
                val timePhase = elapsedMs / 160f
                for (i in 0 until bars) {
                    val x = startX + i * (barW + gap)
                    if (x + barW > size.width) break
                    val wave = kotlin.math.abs(kotlin.math.sin(timePhase + i * 0.65f))
                    val dynamic = (0.18f + (0.28f + 0.72f * safeAmp) * wave).coerceIn(0.16f, 1f)
                    val h = size.height * dynamic
                    drawRoundRect(
                        color = palette.danger.copy(alpha = 0.45f + 0.50f * safeAmp),
                        topLeft = Offset(x, (size.height - h) / 2f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            IconButton(
                onClick = onCancel,
                modifier = Modifier.testTag("voice_cancel_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Cancelar grabación",
                    tint = palette.danger,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (onSchedule != null) {
                IconButton(
                    onClick = onSchedule,
                    modifier = Modifier.testTag("voice_schedule_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = "Programar nota de voz",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            IconButton(
                onClick = onSend,
                modifier = Modifier.testTag("voice_send_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = "Enviar nota de voz",
                        tint = palette.onAccent,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PendingScheduledPill(
    count: Int,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    val palette = LocalVigiliaPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = palette.accentMuted.copy(alpha = 0.65f),
        border = BorderStroke(0.5.dp, palette.accent.copy(alpha = 0.45f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = "Mensajes programados",
                tint = palette.accentSecondary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accentSecondary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleMessageSheet(
    title: String = "Programar envío",
    onSchedule: (scheduledAtMillis: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val context = LocalContext.current
    val now = remember { System.currentTimeMillis() }

    val presets = remember(now) {
        val inOneHour = now + 60 * 60_000L

        val tonight = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 21)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now + 5 * 60_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis

        val tomorrowMorning = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        listOf(
            "En 1 hora" to inOneHour,
            if (tonight - now < 24 * 60 * 60_000L) "Hoy 21:00" to tonight else "Mañana 21:00" to tonight,
            "Mañana 09:00" to tomorrowMorning
        )
    }

    var customMillis by remember { mutableLongStateOf(now + 2 * 60 * 60_000L) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val openCustomPicker = {
        val cal = Calendar.getInstance().apply { timeInMillis = customMillis }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val dateCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    set(Calendar.HOUR_OF_DAY, cal.get(Calendar.HOUR_OF_DAY))
                    set(Calendar.MINUTE, cal.get(Calendar.MINUTE))
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                TimePickerDialog(
                    context,
                    { _, hourOfDay, minute ->
                        dateCal.set(Calendar.HOUR_OF_DAY, hourOfDay)
                        dateCal.set(Calendar.MINUTE, minute)
                        val selected = dateCal.timeInMillis
                        if (selected <= System.currentTimeMillis() + 60_000L) {
                            errorText = "Elige una fecha y hora futura (mín. 1 min)."
                        } else {
                            errorText = null
                            customMillis = selected
                            onSchedule(selected)
                        }
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    true
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = System.currentTimeMillis()
        }.show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = palette.accentSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            presets.forEach { (label, timestamp) ->
                Surface(
                    onClick = { onSchedule(timestamp) },
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(0.5.dp, palette.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("schedule_preset_$label")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.textPrimary
                        )
                        Text(
                            text = formatScheduledTimestamp(timestamp),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = openCustomPicker,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.75.dp, palette.accent.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("schedule_custom_picker_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = palette.accentSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Elegir fecha y hora", color = palette.accentSecondary)
            }

            if (!errorText.isNullOrBlank()) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.danger
                )
            }

            Text(
                text = "Se enviará automáticamente en segundo plano aunque cierres la app.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )

            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingScheduledSheet(
    items: List<ScheduledMessageItem>,
    onSendNow: (String) -> Unit,
    onReschedule: (String, Long) -> Unit,
    onCancel: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    var reschedulingId by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Programados (${items.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Cerrar",
                        tint = palette.textSecondary
                    )
                }
            }

            if (items.isEmpty()) {
                Text(
                    text = "Sin mensajes programados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        val preview = when {
                            item.content.isNotBlank() -> item.content
                            !item.audioUri.isNullOrBlank() -> "Nota de voz (${formatVoiceDuration(item.audioDurationMs)})"
                            !item.imageUri.isNullOrBlank() -> "Foto adjunta"
                            else -> "Mensaje"
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(
                                0.5.dp,
                                if (item.status == ScheduledMessageStatus.FAILED) palette.danger.copy(alpha = 0.5f) else palette.border
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = preview,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (item.status == ScheduledMessageStatus.FAILED) {
                                            "Error · ${item.errorMessage ?: "Reintenta enviar"}"
                                        } else {
                                            formatScheduledTimestamp(item.scheduledAtMillis)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.status == ScheduledMessageStatus.FAILED) palette.danger else palette.accentSecondary
                                    )
                                }

                                IconButton(
                                    onClick = { onSendNow(item.id) },
                                    modifier = Modifier.testTag("scheduled_send_now_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Send,
                                        contentDescription = "Enviar ahora",
                                        tint = palette.accentSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { reschedulingId = item.id },
                                    modifier = Modifier.testTag("scheduled_reschedule_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.EditCalendar,
                                        contentDescription = "Reprogramar",
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { onCancel(item.id) },
                                    modifier = Modifier.testTag("scheduled_cancel_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Cancelar envío",
                                        tint = palette.danger,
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

    reschedulingId?.let { id ->
        ScheduleMessageSheet(
            title = "Reprogramar envío",
            onSchedule = { newMillis ->
                onReschedule(id, newMillis)
                reschedulingId = null
            },
            onDismiss = { reschedulingId = null }
        )
    }
}
