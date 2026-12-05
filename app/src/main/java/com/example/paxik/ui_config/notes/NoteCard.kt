package com.example.paxik.ui_config.notes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.paxik.data.NoteBrief

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(note: NoteBrief, selected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val containerColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        tween(200), label = "note_selection_surface"
    )
    val borderColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        tween(200), label = "note_selection_border"
    )
    val iconColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        tween(200), label = "note_selection_icon"
    )
    Card(
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 15.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.Description, contentDescription = "Заметка", tint = iconColor, modifier = Modifier.padding(top = 2.dp).size(21.dp))
            Column(Modifier.weight(1f).padding(start = 13.dp, end = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedVisibility(visible = selected, enter = fadeIn(tween(160)), exit = fadeOut(tween(120))) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = "Выбрано", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 6.dp).size(16.dp))
                    }
                    Text(note.title.ifBlank { "Без названия" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (note.preview.isNotBlank()) {
                    Text(note.preview.toPlainMarkdownPreview(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
                }
            }
            Spacer(Modifier.size(2.dp))

        }
    }
}

/** Removes Markdown syntax for the compact, non-editable note card preview. */
private fun String.toPlainMarkdownPreview(): String {
    var value = this
    value = Regex("!\\[([^\\]]*)]\\([^)]*\\)").replace(value, "$1")
    value = Regex("\\[([^\\]]+)]\\([^)]*\\)").replace(value, "$1")
    value = Regex("(?m)^\\s{0,3}#{1,6}\\s+").replace(value, "")
    value = Regex("(?m)^\\s*[-+*]\\s+\\[[ xX]]\\s+").replace(value, "")
    value = Regex("(?m)^\\s*[-+*]\\s+").replace(value, "")
    value = Regex("(?m)^\\s*\\d+[.)]\\s+").replace(value, "")
    for (marker in listOf("\\*\\*", "__", "~~", "\\*", "_")) {
        value = Regex("(?s)(?<!\\\\)$marker(.+?)(?<!\\\\)$marker").replace(value) { it.groupValues[1] }
    }
    return value.replace("`", "").trim()
}
