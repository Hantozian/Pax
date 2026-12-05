package com.example.paxik.ui_config.notes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.paxik.data.DEFAULT_SPACE_EMOJI
import com.example.paxik.data.Folder
import com.example.paxik.data.NodeType
import com.example.paxik.data.NoteBrief
import com.example.paxik.data.Space

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    spaceName: String,
    notes: List<NoteBrief>,
    folders: List<Folder>,
    path: List<Folder>,
    moveOptions: List<FolderOption>,
    currentFolderId: Long?,
    selectedNoteIds: Set<Long>,
    selectedFolderIds: Set<Long>,
    spaces: List<Space>,
    activeSpaceId: Long,
    selectedSpaceIds: Set<Long>,
    onSelectSpace: (Long) -> Unit,
    onStartSpaceSelection: (Long) -> Unit,
    onToggleSpaceSelection: (Long) -> Unit,
    onCancelSpaceSelection: () -> Unit,
    onDeleteSelectedSpaces: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenGraph: () -> Unit,
    onOpenTodo: () -> Unit,
    onOpenFolder: (Long?) -> Unit,
    onCreateNote: () -> Unit,
    onOpenNote: (Long) -> Unit,
    onOpenNode: (NodeRef) -> Unit,
    onToggleNote: (Long) -> Unit,
    onToggleFolder: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onDeleteSelected: () -> Unit,
    onMoveSelected: (Long?) -> Unit,
    onAddFolder: (String) -> Unit
) {
    var showFolderSheet by remember { mutableStateOf(false) }
    var showMoveSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showLinks by remember { mutableStateOf(false) }
    var showCreateMenu by remember { mutableStateOf(false) }
    var linksTarget by remember { mutableStateOf<NodeRef?>(null) }

    val selectedCount = selectedNoteIds.size + selectedFolderIds.size
    val selecting = selectedCount > 0
    val singleRef = when {
        selectedNoteIds.size == 1 && selectedFolderIds.isEmpty() -> NodeRef(NodeType.NOTE, selectedNoteIds.first())
        selectedFolderIds.size == 1 && selectedNoteIds.isEmpty() -> NodeRef(NodeType.FOLDER, selectedFolderIds.first())
        else -> null
    }
    BackHandler(enabled = currentFolderId != null) { onOpenFolder(path.dropLast(1).lastOrNull()?.id) }
    BackHandler(enabled = selecting) { onClearSelection() }
    BackHandler(enabled = selectedSpaceIds.isNotEmpty()) { onCancelSpaceSelection() }

    Scaffold(
        containerColor = Color(0xFF090A0B),
        topBar = {
            AnimatedVisibility(
                visible = selecting,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(130)) + shrinkVertically(tween(180))
            ) {
                TopAppBar(
                    title = { Text("Выбрано: $selectedCount") },
                    navigationIcon = { IconButton(onClick = onClearSelection) { Icon(Icons.Default.Close, null) } },
                    actions = { if (singleRef != null) TextButton(onClick = { linksTarget = singleRef; showLinks = true }) { Text("Связи") } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF090A0B), titleContentColor = Color(0xFFF1F1F1))
                )
            }
        },
        bottomBar = {
            androidx.compose.animation.AnimatedContent(
                targetState = selecting,
                transitionSpec = {
                    (fadeIn(tween(180)) + expandVertically(tween(220))) togetherWith
                        (fadeOut(tween(130)) + shrinkVertically(tween(180)))
                },
                label = "selection_bottom_bar"
            ) { isSelecting ->
                if (isSelecting) {
                    BottomAppBar(containerColor = Color(0xFF171819), contentColor = Color(0xFFF1F1F1)) {
                        TextButton(onClick = onSelectAll) { Text("Выбрать все") }
                        TextButton(onClick = { showMoveSheet = true }) { Text("Переместить") }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { showDeleteDialog = true }) { Icon(Icons.Default.Delete, "Удалить", tint = Color(0xFFE58B8B)) }
                    }
                } else {
                    PaxBottomBar(onMain = { onOpenFolder(null) }, onSpaces = onOpenMenu, onGraph = onOpenGraph)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 15.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            if (!selecting) {
                item {
                    Row(Modifier.fillMaxWidth().padding(bottom = 27.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                            Text(
                                "PAX",
                                color = Color(0xFFF2F2F2),
                                fontSize = 27.sp,
                                lineHeight = 30.sp,
                                letterSpacing = 3.8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif
                            )
                        }
                        RoundAction(Icons.Outlined.AccountTree, "Граф", onClick = onOpenGraph)
                        Box {
                            RoundAction(Icons.Outlined.Add, "Создать", onClick = { showCreateMenu = true }, emphasized = true)
                            DropdownMenu(expanded = showCreateMenu, onDismissRequest = { showCreateMenu = false }, modifier = Modifier.background(Color(0xFF202123))) {
                                DropdownMenuItem(text = { Text("Новая заметка") }, onClick = { showCreateMenu = false; onCreateNote() })
                                DropdownMenuItem(text = { Text("Новая папка") }, onClick = { showCreateMenu = false; showFolderSheet = true })
                            }
                        }
                    }
                }
                item {
                    SectionTitle("Пространства", if (selectedSpaceIds.isEmpty()) "Удерживайте для выбора" else null)
                    val selectedSpaceCount = spaces.count { it.id in selectedSpaceIds }
                    val canDeleteSelectedSpaces = selectedSpaceCount in 1 until spaces.size
                    if (selectedSpaceCount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Выбрано: $selectedSpaceCount",
                                color = Color(0xFFBFC2C5),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onCancelSpaceSelection) {
                                Text("Отмена")
                            }
                            IconButton(
                                onClick = onDeleteSelectedSpaces,
                                enabled = canDeleteSelectedSpaces
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Удалить выбранные пространства",
                                    tint = if (canDeleteSelectedSpaces) Color(0xFFE58B8B) else Color(0xFF77797C)
                                )
                            }
                        }
                        if (!canDeleteSelectedSpaces) {
                            Text(
                                text = "Оставьте хотя бы одно пространство",
                                color = Color(0xFFE58B8B),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 12.dp, bottom = 27.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        spaces.forEach { space ->
                            val markedForDeletion = space.id in selectedSpaceIds
                            SpaceTile(
                                name = space.name,
                                emoji = space.emoji.ifBlank { DEFAULT_SPACE_EMOJI },
                                count = if (space.id == activeSpaceId) notes.size else 0,
                                selected = space.id == activeSpaceId,
                                selectedForDeletion = markedForDeletion,
                                onClick = {
                                    if (selectedSpaceIds.isNotEmpty()) {
                                        onToggleSpaceSelection(space.id)
                                    } else {
                                        onSelectSpace(space.id)
                                    }
                                },
                                onLongClick = {
                                    if (selectedSpaceIds.isNotEmpty()) {
                                        onToggleSpaceSelection(space.id)
                                    } else {
                                        onStartSpaceSelection(space.id)
                                    }
                                }
                            )
                        }
                    }
                }
                item {
                    SectionTitle("Быстрый доступ", null)
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 27.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        QuickAction(Icons.Outlined.Description, "Новая\nзаметка", onCreateNote, Modifier.weight(1f))
                        QuickAction(Icons.Outlined.Folder, "Новая\nпапка", { showFolderSheet = true }, Modifier.weight(1f))
                        QuickAction(Icons.Outlined.CheckCircle, "Задачи", onOpenTodo, Modifier.weight(1f))
                        QuickAction(Icons.Outlined.Link, "Связи", { linksTarget = NodeRef(NodeType.SPACE, activeSpaceId); showLinks = true }, Modifier.weight(1f))
                    }
                }
            } else {
                item { Spacer(Modifier.height(6.dp)) }
            }

            if (path.isNotEmpty()) item { Breadcrumbs(rootName = spaceName, path = path, onOpenFolder = onOpenFolder) }
            if (folders.isNotEmpty()) {
                item { SectionTitle("Папки", "${folders.size}") ; Spacer(Modifier.height(10.dp)) }
                items(folders, key = { "folder-${it.id}" }) { folder ->
                    Box(Modifier.animateItem()) {
                        FolderCard(folder, folder.id in selectedFolderIds,
                            onClick = { if (selecting) onToggleFolder(folder.id) else onOpenFolder(folder.id) },
                            onLongClick = { onToggleFolder(folder.id) })
                    }
                    Spacer(Modifier.height(9.dp))
                }
            }
            if (notes.isNotEmpty()) {
                item {
                    SectionTitle(if (currentFolderId == null) "Недавние заметки" else "Заметки", null)
                    Spacer(Modifier.height(12.dp))
                }
                items(notes, key = { "note-${it.id}" }) { note ->
                    Box(Modifier.animateItem()) {
                        NoteCard(note, note.id in selectedNoteIds,
                            onClick = { if (selecting) onToggleNote(note.id) else onOpenNote(note.id) },
                            onLongClick = { onToggleNote(note.id) })
                    }
                    Spacer(Modifier.height(9.dp))
                }
            }
            if (folders.isEmpty() && notes.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(top = 54.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = Color(0xFF777A7E), modifier = Modifier.size(38.dp))
                        Spacer(Modifier.height(14.dp))
                        Text("Здесь пока пусто", color = Color(0xFFF0F0F0), style = MaterialTheme.typography.titleMedium)
                        Text("Создайте заметку или папку, чтобы начать", color = Color(0xFF85888C), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 5.dp))
                    }
                }
            }
        }
    }

    if (showFolderSheet) NameSheet(title = "Новая папка", confirmText = "Создать", onConfirm = onAddFolder, onDismiss = { showFolderSheet = false })
    if (showLinks) NodeLinksSheets(
        node = linksTarget ?: singleRef ?: NodeRef(NodeType.SPACE, activeSpaceId),
        onOpenNode = { ref -> onClearSelection(); onOpenNode(ref) },
        onDismiss = { showLinks = false; linksTarget = null }
    )
    if (showMoveSheet) MoveNoteSheet(options = moveOptions, currentFolderId = currentFolderId, onSelect = onMoveSelected, onDismiss = { showMoveSheet = false })
    if (showDeleteDialog) ConfirmDeleteDialog(
        title = "Удалить выбранное?",
        message = buildString {
            append("Выбрано элементов: $selectedCount. Они будут удалены без возможности восстановления.")
            if (selectedFolderIds.isNotEmpty()) append(" Папки удаляются вместе со всеми вложенными папками и заметками.")
        },
        onConfirm = { showDeleteDialog = false; onDeleteSelected() },
        onDismiss = { showDeleteDialog = false }
    )
}

@Composable
private fun SectionTitle(title: String, trailing: String?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color(0xFFF0F0F0), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        Spacer(Modifier.weight(1f))
        trailing?.let { Text(it, color = Color(0xFF9A9DA1), style = MaterialTheme.typography.labelSmall) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpaceTile(
    name: String,
    emoji: String,
    count: Int,
    selected: Boolean,
    selectedForDeletion: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val tileColor by androidx.compose.animation.animateColorAsState(
        targetValue = when {
            selectedForDeletion -> Color(0xFF3A2527)
            selected -> Color(0xFF37393C)
            else -> Color(0xFF191A1C)
        },
        animationSpec = tween(220), label = "space_tile_color"
    )
    val borderColor by androidx.compose.animation.animateColorAsState(
        targetValue = when {
            selectedForDeletion -> Color(0xFF8A494B)
            selected -> Color(0xFF55585C)
            else -> Color(0xFF242629)
        },
        animationSpec = tween(220), label = "space_tile_border"
    )
    Surface(
        modifier = Modifier
            .width(91.dp)
            .height(112.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(17.dp),
        color = tileColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(emoji, fontSize = 22.sp, modifier = Modifier.size(24.dp))
                Spacer(Modifier.weight(1f))
                when {
                    selectedForDeletion -> Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Выбрано для удаления",
                        tint = Color(0xFFF0A0A0),
                        modifier = Modifier.size(18.dp)
                    )
                    selected -> AnimatedVisibility(visible = true, enter = fadeIn(tween(180)), exit = fadeOut(tween(120))) {
                        Text("•", color = Color(0xFFBFC2C5))
                    }
                }
            }
            Column {
                Text(name, color = Color(0xFFF0F0F0), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (selected) {
                    Text("$count заметок", color = Color(0xFF96999D), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickAction(glyph: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick = onClick, modifier = modifier.height(76.dp), shape = RoundedCornerShape(16.dp), color = Color(0xFF191A1C), border = BorderStroke(1.dp, Color(0xFF242629))) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(glyph, contentDescription = null, tint = Color(0xFFD5D7D9), modifier = Modifier.size(21.dp))
            Spacer(Modifier.height(5.dp))
            Text(label, color = Color(0xFFB4B7BA), style = MaterialTheme.typography.labelSmall, lineHeight = MaterialTheme.typography.labelSmall.lineHeight)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoundAction(glyph: ImageVector, description: String, onClick: () -> Unit, emphasized: Boolean = false) {
    Surface(onClick = onClick, modifier = Modifier.padding(start = 8.dp).size(38.dp), shape = RoundedCornerShape(13.dp), color = if (emphasized) Color(0xFFBFC1C4) else Color(0xFF1D1F21), border = BorderStroke(1.dp, Color(0xFF292B2E))) {
        Box(contentAlignment = Alignment.Center) { Icon(glyph, contentDescription = description, tint = if (emphasized) Color(0xFF171819) else Color(0xFFD9DBDD), modifier = Modifier.size(20.dp)) }
    }
}

@Composable
private fun PaxBottomBar(onMain: () -> Unit, onSpaces: () -> Unit, onGraph: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Color(0xFF111213)).navigationBarsPadding().height(62.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        BottomItem(Icons.Outlined.Home, "Главная", true, onMain)
        BottomItem(Icons.Outlined.Folder, "Пространства", false, onSpaces)
        BottomItem(Icons.Outlined.AccountTree, "Граф", false, onGraph)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BottomItem(glyph: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent) {
        Column(Modifier.width(88.dp).padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(glyph, contentDescription = null, tint = if (selected) Color(0xFFE0E2E4) else Color(0xFF85898D), modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, color = if (selected) Color(0xFFE0E2E4) else Color(0xFF85898D), style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun Breadcrumbs(rootName: String, path: List<Folder>, onOpenFolder: (Long?) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(rootName, color = Color(0xFFB8BBC0), style = MaterialTheme.typography.labelLarge)
        path.forEach { folder ->
            Text("  /  ${folder.name}", color = Color(0xFFB8BBC0), style = MaterialTheme.typography.labelLarge)
        }
    }
}
