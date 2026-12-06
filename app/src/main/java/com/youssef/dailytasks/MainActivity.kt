package com.youssef.dailytasks

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.youssef.dailytasks.ui.AppViewModel
import com.youssef.dailytasks.ui.DashboardRoute
import com.youssef.dailytasks.ui.SettingsRoute
import com.youssef.dailytasks.ui.TaskDetailRoute
import com.youssef.dailytasks.ui.TaskEditorRoute
import com.youssef.dailytasks.ui.theme.DailyTasksTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = appContainer
        val openTaskId = intent?.getLongExtra(EXTRA_OPEN_TASK_ID, -1L) ?: -1L

        setContent {
            DailyTasksTheme {
                val viewModel: AppViewModel = viewModel(factory = AppViewModel.factory(container))
                AppNavigation(viewModel = viewModel, openTaskId = openTaskId)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_TASK_ID = "open_task_id"
    }
}

@Composable
private fun AppNavigation(viewModel: AppViewModel, openTaskId: Long) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "dashboard") {
        composable("dashboard") {
            DashboardRoute(
                viewModel = viewModel,
                onOpenTask = { navController.navigate("task/$it") },
                onNewTask = { navController.navigate("editor/-1") },
                onOpenSettings = { navController.navigate("settings") }
            )
        }
        composable(
            route = "task/{taskId}",
            arguments = listOf(navArgument("taskId") { type = NavType.LongType })
        ) { entry ->
            val taskId = entry.arguments?.getLong("taskId") ?: -1L
            TaskDetailRoute(
                viewModel = viewModel,
                taskId = taskId,
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate("editor/$taskId") },
                onDeleted = { navController.popBackStack() }
            )
        }
        composable(
            route = "editor/{taskId}",
            arguments = listOf(navArgument("taskId") { type = NavType.LongType })
        ) { entry ->
            val taskId = entry.arguments?.getLong("taskId") ?: -1L
            TaskEditorRoute(
                viewModel = viewModel,
                taskId = taskId.takeIf { it > 0 },
                onDone = { navController.popBackStack() }
            )
        }
        composable("settings") {
            SettingsRoute(viewModel = viewModel, onBack = { navController.popBackStack() })
        }
    }
}
