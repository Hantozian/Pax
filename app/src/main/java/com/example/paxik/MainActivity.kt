package com.example.paxik

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.NavHostController
import androidx.navigation.navOptions
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.paxik.data.NodeType
import com.example.paxik.notifications.TodoReminderScheduler
import com.example.paxik.ui.theme.PaxikTheme
import com.example.paxik.ui_config.notes.GraphScreen
import com.example.paxik.ui_config.notes.NoteEditorScreen
import com.example.paxik.ui_config.notes.NotesRoute
import com.example.paxik.ui_config.notes.NodeRef
import com.example.paxik.ui_config.notes.NotesViewModel
import com.example.paxik.ui_config.notes.TodoRoute
import com.example.paxik.ui_config.notes.TodoViewModel

class MainActivity : ComponentActivity() {
    private var navController: NavHostController? = null

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == TodoReminderScheduler.ACTION_OPEN_TODO) {
            navController?.navigate("todo", navOptions { launchSingleTop = true })
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PaxikTheme {
                val viewModel: NotesViewModel = viewModel()
                val todoViewModel: TodoViewModel = viewModel()
                val spaces by viewModel.spaces.collectAsState()
                val activeSpaceId by viewModel.activeSpaceId.collectAsState()
                val navController = rememberNavController()
                SideEffect { this@MainActivity.navController = navController }
                val startDestination = remember {
                    if (intent?.action == TodoReminderScheduler.ACTION_OPEN_TODO) "todo" else "notes"
                }

                val openNode: (NodeRef) -> Unit = { ref ->
                    when (ref.type) {
                        NodeType.NOTE -> navController.navigate("note/${ref.id}")
                        else -> {
                            viewModel.reveal(ref)
                            navController.popBackStack("notes", false)
                        }
                    }
                }

                NavHost(
                    modifier = Modifier.fillMaxSize().background(Color(0xFF090A0B)),
                    navController = navController,
                    startDestination = startDestination,
                    // A restrained cross-dissolve: both destinations stay visible
			//
//                    
// during the transition, so the dark window background never
                    // flashes through between two screens.
                    enterTransition = {
                        fadeIn(tween(300, easing = FastOutSlowInEasing)) +
                            scaleIn(
                                initialScale = 0.985f,
                                animationSpec = tween(340, easing = FastOutSlowInEasing)
                            )
                    },
                    exitTransition = {
                        fadeOut(tween(260, easing = FastOutSlowInEasing)) +
                            scaleOut(
                                targetScale = 1.012f,
                                animationSpec = tween(300, easing = FastOutSlowInEasing)
                            )
                    },
                    popEnterTransition = {
                        fadeIn(tween(300, easing = FastOutSlowInEasing)) +
                            scaleIn(
                                initialScale = 0.985f,
                                animationSpec = tween(340, easing = FastOutSlowInEasing)
                            )
                    },
                    popExitTransition = {
                        fadeOut(tween(260, easing = FastOutSlowInEasing)) +
                            scaleOut(
                                targetScale = 1.012f,
                                animationSpec = tween(300, easing = FastOutSlowInEasing)
                            )
                    }
                ) {
                    composable("notes") {
                        NotesRoute(
                            viewModel = viewModel,
                            onOpenNote = { id -> navController.navigate("note/$id") },
                            onOpenNode = openNode,
                            onOpenGraph = { navController.navigate("graph") },
                            onOpenTodo = { navController.navigate("todo") }
                        )
                    }
                    composable("todo") {
                        TodoRoute(
                            viewModel = todoViewModel,
                            spaces = spaces,
                            activeSpaceId = activeSpaceId,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("graph") {
                        GraphScreen(
                            activeSpaceId = activeSpaceId,
                            onOpenNode = openNode,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(
                        route = "note/{noteId}",
                        arguments = listOf(navArgument("noteId") { type = NavType.LongType })
                    ) {
                        NoteEditorScreen(
                            onClose = { navController.popBackStack() },
                            onOpenNode = openNode
                        )
                    }
                }
            }
        }
    }
}