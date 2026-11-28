package com.example.paxik.ui_config.notes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.paxik.data.DEFAULT_SPACE_EMOJI
import com.example.paxik.data.Space

@Composable
fun SpacesDrawerContent(
    spaces: List<Space>,
    activeSpaceId: Long,
    selectedSpaceIds: Set<Long>,
    onSelect: (Long) -> Unit,
    onCreate: () -> Unit,
    onStartSelection: (Long) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onCancelSelection: () -> Unit,
    onDeleteSelected: () -> Unit,
    onActions: (Space) -> Unit
) {
    val selectedCount = spaces.count { it.id in selectedSpaceIds }
    val isSelectionMode = selectedCount > 0
    val canDeleteSelection = selectedCount in 1 until spaces.size

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Text(
            text = "PAX",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.8.sp,
                lineHeight = 32.sp
            ),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )
        Text(
            text = "ПРОСТРАНСТВА",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
        )

        if (isSelectionMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Выбрано: $selectedCount",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onCancelSelection) {
                    Text("Отмена")
                }
                IconButton(
                    onClick = onDeleteSelected,
                    enabled = canDeleteSelection
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Удалить выбранные пространства",
                        tint = if (canDeleteSelection) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        }
                    )
                }
            }
            if (!canDeleteSelection) {
                Text(
                    text = "Оставьте хотя бы одно пространство",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
                )
            }
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(spaces, key = { it.id }) { space ->
                val isMarkedForDeletion = space.id in selectedSpaceIds
                DrawerItem(
                    text = space.name,
                    selected = space.id == activeSpaceId,
                    selectedForDeletion = isMarkedForDeletion,
                    onClick = {
                        if (isSelectionMode) {
                            onToggleSelection(space.id)
                        } else {
                            onSelect(space.id)
                        }
                    },
                    onLongClick = {
                        if (isSelectionMode) {
                            onToggleSelection(space.id)
                        } else {
                            onStartSelection(space.id)
                        }
                    },
                    onActionsClick = if (isSelectionMode) null else ({ onActions(space) }),
                    leadingEmoji = space.emoji.ifBlank { DEFAULT_SPACE_EMOJI }
                )
            }
        }

        HorizontalDivider(modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp))
        DrawerItem(
            text = "Новое пространство",
            selected = false,
            onClick = onCreate,
            onLongClick = null,
            leadingIcon = Icons.Outlined.Add
        )
        Text(
            text = if (isSelectionMode) {
                "Нажмите на пространства, чтобы изменить выбор"
            } else {
                "Удерживайте пространство, чтобы выбрать несколько"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerItem(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    leadingEmoji: String? = null,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Outlined.Folder,
    selectedForDeletion: Boolean = false,
    onActionsClick: (() -> Unit)? = null
) {
    val itemBackground by animateColorAsState(
        targetValue = when {
            selectedForDeletion -> MaterialTheme.colorScheme.errorContainer
            selected -> MaterialTheme.colorScheme.secondaryContainer
            else -> Color.Transparent
        },
        animationSpec = tween(200),
        label = "drawer_item_background"
    )
    val itemForeground by animateColorAsState(
        targetValue = when {
            selectedForDeletion -> MaterialTheme.colorScheme.onErrorContainer
            selected -> MaterialTheme.colorScheme.onSecondaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(200),
        label = "drawer_item_foreground"
    )

    Box(
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(itemBackground)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 16.dp, end = 6.dp, top = 7.dp, bottom = 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingEmoji != null) {
                Text(
                    text = leadingEmoji,
                    fontSize = 20.sp,
                    modifier = Modifier.padding(end = 13.dp).size(24.dp)
                )
            } else {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = itemForeground,
                    modifier = Modifier.padding(end = 13.dp).size(19.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = itemForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selectedForDeletion) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Выбрано для удаления",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 8.dp).size(18.dp)
                )
            } else if (onActionsClick != null) {
                IconButton(onClick = onActionsClick) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Действия с пространством",
                        tint = itemForeground
                    )
                }
            } else {
                Spacer(Modifier.size(40.dp))
            }
        }
    }
}
