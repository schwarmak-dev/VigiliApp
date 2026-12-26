package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalVigiliaPalette

/**
 * Finds message IDs whose text contains [query] (case-insensitive, trimmed).
 * Preserves the original chronological ordering of [items].
 */
internal fun findMatchingMessageIds(
    items: List<Pair<String, String>>,
    query: String
): List<String> {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty()) return emptyList()
    return items.mapNotNull { (id, text) ->
        if (text.contains(cleanQuery, ignoreCase = true)) id else null
    }
}

internal fun buildHighlightedMessageText(
    text: String,
    query: String,
    highlightBackground: Color
): AnnotatedString {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        var startIndex = 0
        while (startIndex < text.length) {
            val matchIndex = text.indexOf(cleanQuery, startIndex = startIndex, ignoreCase = true)
            if (matchIndex < 0) break
            val endIndex = matchIndex + cleanQuery.length
            addStyle(
                style = SpanStyle(
                    background = highlightBackground,
                    fontWeight = FontWeight.SemiBold
                ),
                start = matchIndex,
                end = endIndex
            )
            startIndex = endIndex
        }
    }
}

@Composable
internal fun ChatSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    matchCount: Int,
    activeMatchIndex: Int,
    onPrevMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onClose: () -> Unit,
    testTagPrefix: String
) {
    val palette = LocalVigiliaPalette.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Surface(
        color = palette.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = "Buscar mensajes...",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = if (query.isNotBlank()) {
                        {
                            val counterLabel = if (matchCount > 0 && activeMatchIndex >= 0) {
                                "${activeMatchIndex + 1}/$matchCount"
                            } else {
                                "0/0"
                            }
                            Text(
                                text = counterLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (matchCount > 0) palette.accentSecondary else palette.textSecondary,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .testTag("${testTagPrefix}_search_count")
                            )
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .testTag("${testTagPrefix}_search_input")
                )

                IconButton(
                    onClick = onPrevMatch,
                    enabled = matchCount > 0,
                    modifier = Modifier.testTag("${testTagPrefix}_search_prev")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowUp,
                        contentDescription = "Resultado anterior",
                        tint = if (matchCount > 0) palette.textPrimary else palette.textSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onNextMatch,
                    enabled = matchCount > 0,
                    modifier = Modifier.testTag("${testTagPrefix}_search_next")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = "Siguiente resultado",
                        tint = if (matchCount > 0) palette.textPrimary else palette.textSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("${testTagPrefix}_search_close")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Cerrar búsqueda",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            HorizontalDivider(color = palette.border, thickness = 0.5.dp)
        }
    }
}

@Composable
internal fun ChatEditBanner(
    originalPreview: String,
    onCancel: () -> Unit,
    cancelTestTag: String
) {
    val palette = LocalVigiliaPalette.current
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
        Icon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = null,
            tint = palette.accentSecondary,
            modifier = Modifier.size(16.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = "Editando mensaje",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.accentSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = originalPreview.ifBlank { "📷 Foto" }.replace("\n", " "),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onCancel,
            modifier = Modifier.testTag(cancelTestTag)
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Cancelar edición",
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun MessageMetaFooter(
    createdAt: Long,
    isEdited: Boolean,
    showStatusTick: Boolean,
    isRead: Boolean?,
    modifier: Modifier = Modifier
) {
    val palette = LocalVigiliaPalette.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isEdited) {
            Text(
                text = "Editado",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.textSecondary.copy(alpha = 0.85f)
            )
            Text(
                text = "·",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.textSecondary.copy(alpha = 0.6f)
            )
        }
        Text(
            text = formatClockTimeEs(createdAt),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = palette.textSecondary
        )
        if (showStatusTick) {
            val readConfirmed = isRead == true
            Icon(
                imageVector = if (readConfirmed) Icons.Outlined.DoneAll else Icons.Outlined.Done,
                contentDescription = if (readConfirmed) "Leído" else "Enviado",
                tint = if (readConfirmed) palette.accentSecondary else palette.textSecondary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
