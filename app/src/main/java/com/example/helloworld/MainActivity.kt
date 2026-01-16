package com.example.helloworld

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.helloworld.ui.screens.AddTaskScreen
import com.example.helloworld.ui.screens.TaskListScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TodoApp()
        }
    }
}

@Composable
fun TodoApp() {
    val navController = rememberNavController()
    val tasks = remember { mutableStateListOf<Task>() }

    NavHost(navController = navController, startDestination = "taskList") {
        composable("taskList") {
            TaskListScreen(
                tasks = tasks,
                onAddTaskClick = { navController.navigate("addTask") }
            )
        }
        composable("addTask") {
            AddTaskScreen(
                onAddTask = { title ->
                    tasks.add(Task(tasks.size + 1, title))
                    navController.popBackStack()
                }
            )
        }
    }
}
