package com.example.paxik.ui_config.notes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.paxik.data.NodeType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    onClose: () -> Unit,
    onOpenNode: (NodeRef) -> Unit,
    viewModel: NoteEditorViewModel = viewModel()
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var bodyFocused by remember { mutableStateOf(false) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val focusManager = LocalFocusManager.current
    val titleFocus = remember { FocusRequester() }

    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(
        color = MaterialTheme.colorScheme.onSurface
    )
    val doneColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
    val spans = viewModel.spans
    val transformation = remember(spans, doneColor) {
        MarkdownVisualTransformation(spans = spans, doneColor = doneColor)
    }
    // TextLayoutResult reports positions in the visually rendered string; convert them
    // back to the Markdown source before handling taps (e.g. task checkbox toggles).
    val bodyOffsetMapping = remember(transformation, viewModel.body.text) {
        transformation.filter(AnnotatedString(viewModel.body.text)).offsetMapping
    }

    BackHandler { viewModel.close(onClose) }

    LaunchedEffect(viewModel.loaded) {
        if (viewModel.notFound) {
            onClose()
        } else if (viewModel.loaded && viewModel.title.isEmpty() && viewModel.body.text.isEmpty()) {
            titleFocus.requestFocus()
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color(0xFF090A0B),
        topBar = {
            TopAppBar(
                title = {
                    Text("Заметка", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.close(onClose) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    NodeLinksButton(
                        node = NodeRef(NodeType.NOTE, viewModel.noteId),
                        onOpenNode = onOpenNode
                    )
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = androidx.compose.ui.graphics.Color(0xFFB9BEC4))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color(0xFF090A0B),
                    titleContentColor = androidx.compose.ui.graphics.Color(0xFFE8E9EA),
                    navigationIconContentColor = androidx.compose.ui.graphics.Color(0xFFD7D9DB),
                    actionIconContentColor = androidx.compose.ui.graphics.Color(0xFFD7D9DB)
                )
            )
        }
    ) { padding ->
        if (viewModel.loaded && !viewModel.notFound) {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .imePadding()
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp)
                ) {
                    EditorField(
                        value = viewModel.title,
                        onValueChange = { input ->
                            if (input.contains('\n')) {
                                viewModel.title = input.replace("\n", "")
                                focusManager.moveFocus(FocusDirection.Down)
                            } else {
                                viewModel.title = input
                            }
                        },
                        placeholder = "Заголовок",
                        textStyle = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(titleFocus)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    BasicTextField(
                        value = viewModel.body,
                        onValueChange = viewModel::onBodyChange,
                        textStyle = bodyStyle,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        visualTransformation = transformation,
                        onTextLayout = { layout = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 400.dp)
                            .onFocusChanged { bodyFocused = it.isFocused }
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(
                                        requireUnconsumed = false,
                                        pass = PointerEventPass.Initial
                                    )
                                    val up = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                                    if (up != null &&
                                        up.uptimeMillis - down.uptimeMillis <
                                        viewConfiguration.longPressTimeoutMillis &&
                                        (up.position - down.position).getDistance() <
                                        viewConfiguration.touchSlop
                                    ) {
                                        val result = layout
                                        if (result != null) {
                                            val visualOffset = result.getOffsetForPosition(up.position)
                                            val sourceOffset = bodyOffsetMapping.transformedToOriginal(visualOffset)
                                            viewModel.onBodyTap(sourceOffset)
                                        }
                                    }
                                }
                            },
                        decorationBox = { innerTextField ->
                            Box {
                                if (viewModel.body.text.isEmpty()) {
                                    Text(
                                        text = "Начните писать…",
                                        style = bodyStyle,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                }
                AnimatedVisibility(
                    visible = bodyFocused,
                    enter = fadeIn(tween(160)) + slideInVertically(
                        initialOffsetY = { it / 5 }, animationSpec = tween(200)
                    ),
                    exit = fadeOut(tween(120)) + slideOutVertically(
                        targetOffsetY = { it / 6 }, animationSpec = tween(160)
                    )
                ) {
                    FormattingToolbar(viewModel)
                }
            }
        }
    }

    if (showDeleteDialog) {
        ConfirmDeleteDialog(
            title = "Удалить заметку?",
            message = "Заметку нельзя будет восстановить.",
            onConfirm = {
                showDeleteDialog = false
                viewModel.delete(onClose)
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

@Composable
private fun FormattingToolbar(viewModel: NoteEditorViewModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(androidx.compose.ui.graphics.Color(0xFF17191B))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ToolbarButton(
            label = "B",
            active = viewModel.isActive(Fmt.BOLD),
            fontWeight = FontWeight.Bold
        ) { viewModel.toggleMarkdownInline("**") }
        ToolbarButton(
            label = "I",
            active = viewModel.isActive(Fmt.ITALIC),
            fontStyle = FontStyle.Italic
        ) { viewModel.toggleMarkdownInline("*") }
        ToolbarButton(
            label = "U",
            active = viewModel.isActive(Fmt.UNDERLINE),
            decoration = TextDecoration.Underline
        ) { viewModel.toggleInline(Fmt.UNDERLINE) }
        ToolbarButton(
            label = "S",
            active = viewModel.isActive(Fmt.STRIKE),
            decoration = TextDecoration.LineThrough
        ) { viewModel.toggleMarkdownInline("~~") }
        Spacer(modifier = Modifier.width(8.dp))
        ToolbarButton(
            label = "H1",
            active = viewModel.isMarkdownHeadingActive(1),
            fontWeight = FontWeight.Bold
        ) { viewModel.toggleMarkdownHeading(1) }
        ToolbarButton(
            label = "H2",
            active = viewModel.isMarkdownHeadingActive(2),
            fontWeight = FontWeight.Bold
        ) { viewModel.toggleMarkdownHeading(2) }
        ToolbarButton(
            label = "H3",
            active = viewModel.isMarkdownHeadingActive(3),
            fontWeight = FontWeight.Bold
        ) { viewModel.toggleMarkdownHeading(3) }
        Spacer(modifier = Modifier.width(8.dp))
        ToolbarButton(
            label = "•",
            active = viewModel.isMarkdownListActive(MarkdownListKind.BULLET)
        ) { viewModel.toggleMarkdownList(MarkdownListKind.BULLET) }
        ToolbarButton(
            label = "1.",
            active = viewModel.isMarkdownListActive(MarkdownListKind.NUMBERED)
        ) { viewModel.toggleMarkdownList(MarkdownListKind.NUMBERED) }
        ToolbarButton(
            label = "☐",
            active = viewModel.isMarkdownListActive(MarkdownListKind.TASK)
        ) { viewModel.toggleMarkdownList(MarkdownListKind.TASK) }
    }
}

@Composable
private fun ToolbarButton(
    label: String,
    active: Boolean,
    fontWeight: FontWeight? = null,
    fontStyle: FontStyle? = null,
    decoration: TextDecoration? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (active) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            textDecoration = decoration,
            color = if (active) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@Composable
private fun EditorField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    textStyle: TextStyle,
    modifier: Modifier = Modifier
) {
    val style = textStyle.copy(color = MaterialTheme.colorScheme.onSurface)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = style,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = modifier,
        decorationBox = { innerTextField ->
            Box {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = textStyle,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
                innerTextField()
            }
        }
    )
}