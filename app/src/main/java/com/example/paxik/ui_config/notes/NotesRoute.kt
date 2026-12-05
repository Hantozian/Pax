package com.example.paxik.ui_config.notes

import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.paxik.data.NodeType
import com.example.paxik.data.Space
import kotlinx.coroutines.launch

@Composable
fun NotesRoute(
    viewModel: NotesViewModel,
    onOpenNote: (Long) -> Unit,
    onOpenNode: (NodeRef) -> Unit,
    onOpenGraph: () -> Unit,
    onOpenTodo: () -> Unit
) {
    val notes by viewModel.notes.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val path by viewModel.path.collectAsState()
    val moveOptions by viewModel.moveOptions.collectAsState()
    val selectedNotes by viewModel.selectedNotes.collectAsState()
    val selectedFolders by viewModel.selectedFolders.collectAsState()
    val currentFolderId by viewModel.currentFolderId.collectAsState()
    val spaces by viewModel.spaces.collectAsState()
    val activeSpaceId by viewModel.activeSpaceId.collectAsState()

    val spaceName = spaces.firstOrNull { it.id == activeSpaceId }?.name ?: ""
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var showNewSpace by remember { mutableStateOf(false) }
    var spaceForActions by remember { mutableStateOf<Space?>(null) }
    var spaceForLinks by remember { mutableStateOf<Space?>(null) }
    var spaceToRename by remember { mutableStateOf<Space?>(null) }
    var spaceToChangeEmoji by remember { mutableStateOf<Space?>(null) }
    var spaceToDelete by remember { mutableStateOf<Space?>(null) }
    var selectedSpaceIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showDeleteSelectedSpaces by remember { mutableStateOf(false) }

    // Keep the temporary selection valid if spaces are removed by another action.
    LaunchedEffect(spaces) {
        val existingIds = spaces.mapTo(mutableSetOf()) { it.id }
        selectedSpaceIds = selectedSpaceIds.intersect(existingIds)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            SpacesDrawerContent(
                spaces = spaces,
                activeSpaceId = activeSpaceId,
                selectedSpaceIds = selectedSpaceIds,
                onSelect = { id ->
                    viewModel.selectSpace(id)
                    selectedSpaceIds = emptySet()
                    scope.launch { drawerState.close() }
                },
                onCreate = {
                    selectedSpaceIds = emptySet()
                    showNewSpace = true
                },
                onStartSelection = { id -> selectedSpaceIds = setOf(id) },
                onToggleSelection = { id ->
                    selectedSpaceIds = if (id in selectedSpaceIds) {
                        selectedSpaceIds - id
                    } else {
                        selectedSpaceIds + id
                    }
                },
                onCancelSelection = { selectedSpaceIds = emptySet() },
                onDeleteSelected = { showDeleteSelectedSpaces = true },
                onActions = { space -> spaceForActions = space }
            )
        }
    ) {
        NotesScreen(
            spaceName = spaceName,
            notes = notes,
            folders = folders,
            path = path,
            moveOptions = moveOptions,
            currentFolderId = currentFolderId,
            selectedNoteIds = selectedNotes,
            selectedFolderIds = selectedFolders,
            spaces = spaces,
            activeSpaceId = activeSpaceId,
            selectedSpaceIds = selectedSpaceIds,
            onSelectSpace = viewModel::selectSpace,
            onStartSpaceSelection = { id -> selectedSpaceIds = setOf(id) },
            onToggleSpaceSelection = { id ->
                selectedSpaceIds = if (id in selectedSpaceIds) {
                    selectedSpaceIds - id
                } else {
                    selectedSpaceIds + id
                }
            },
            onCancelSpaceSelection = { selectedSpaceIds = emptySet() },
            onDeleteSelectedSpaces = { showDeleteSelectedSpaces = true },
            onOpenMenu = { scope.launch { drawerState.open() } },
            onOpenGraph = onOpenGraph,
            onOpenTodo = onOpenTodo,
            onOpenFolder = viewModel::openFolder,
            onCreateNote = { viewModel.createNote(onOpenNote) },
            onOpenNote = onOpenNote,
            onOpenNode = onOpenNode,
            onToggleNote = viewModel::toggleNote,
            onToggleFolder = viewModel::toggleFolder,
            onSelectAll = viewModel::selectAll,
            onClearSelection = viewModel::clearSelection,
            onDeleteSelected = viewModel::deleteSelected,
            onMoveSelected = viewModel::moveSelected,
            onAddFolder = viewModel::addFolder
        )
    }

    if (showNewSpace) {
        NewSpaceSheet(
            onConfirm = { name, emoji ->
                viewModel.addSpace(name, emoji)
                scope.launch { drawerState.close() }
            },
            onDismiss = { showNewSpace = false }
        )
    }

    spaceForActions?.let { space ->
        SpaceActionsSheet(
            space = space,
            canDelete = spaces.size > 1,
            onLinks = { spaceForLinks = space },
            onRename = { spaceToRename = space },
            onChangeEmoji = { spaceToChangeEmoji = space },
            onDelete = { spaceToDelete = space },
            onDismiss = { spaceForActions = null }
        )
    }

    spaceForLinks?.let { space ->
        NodeLinksSheets(
            node = NodeRef(NodeType.SPACE, space.id),
            onOpenNode = { ref ->
                scope.launch { drawerState.close() }
                onOpenNode(ref)
            },
            onDismiss = { spaceForLinks = null }
        )
    }

    spaceToRename?.let { space ->
        NameSheet(
            title = "Переименовать",
            confirmText = "Сохранить",
            initial = space.name,
            onConfirm = { name -> viewModel.renameSpace(space.id, name) },
            onDismiss = { spaceToRename = null }
        )
    }

    spaceToChangeEmoji?.let { space ->
        SpaceEmojiSheet(
            spaceName = space.name,
            initialEmoji = space.emoji,
            onConfirm = { emoji -> viewModel.updateSpaceEmoji(space.id, emoji) },
            onDismiss = { spaceToChangeEmoji = null }
        )
    }

    spaceToDelete?.let { space ->
        ConfirmDeleteDialog(
            title = "Удалить пространство?",
            message = "«${space.name}» будет удалено вместе со всеми папками, заметками и задачами.",
            onConfirm = {
                viewModel.deleteSpace(space.id)
                spaceToDelete = null
            },
            onDismiss = { spaceToDelete = null }
        )
    }

    if (showDeleteSelectedSpaces) {
        val selectedSpaces = spaces.filter { it.id in selectedSpaceIds }
        ConfirmDeleteDialog(
            title = "Удалить пространства?",
            message = "Выбрано пространств: ${selectedSpaces.size}. Все выбранные пространства будут удалены вместе со своими папками, заметками и задачами. Это действие нельзя отменить.",
            onConfirm = {
                viewModel.deleteSpaces(selectedSpaces.mapTo(mutableSetOf()) { it.id })
                selectedSpaceIds = emptySet()
                showDeleteSelectedSpaces = false
            },
            onDismiss = { showDeleteSelectedSpaces = false }
        )
    }
}
