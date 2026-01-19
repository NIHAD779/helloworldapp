package com.example.helloworld

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.helloworld.ui.screens.AddTaskScreen
import com.example.helloworld.ui.screens.CompletedTasksScreen
import com.example.helloworld.ui.screens.LoginScreen
import com.example.helloworld.ui.screens.TaskListScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TodoApp()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TodoApp() {
    val navController = rememberNavController()
    val tasks = remember { mutableStateListOf<Task>() }

    NavHost(navController = navController, startDestination = "login") {
        composable("login") {
            LoginScreen(
                onLoginClick = { username ->
                    if (username == "nihad") {
                        navController.navigate("main")
                    }
                }
            )
        }
        composable("main") {
            val pagerState = rememberPagerState(pageCount = { 2 })
            val scope = rememberCoroutineScope()

            Scaffold(
                topBar = {
                    TopAppBar(title = { Text("To-Do List") })
                },
                floatingActionButton = {
                    FloatingActionButton(onClick = { navController.navigate("addTask") }) {
                        Icon(Icons.Filled.Add, contentDescription = "Add Task")
                    }
                }
            ) { paddingValues ->
                Column(modifier = Modifier.padding(paddingValues)) {
                    TabRow(selectedTabIndex = pagerState.currentPage) {
                        Tab(
                            selected = pagerState.currentPage == 0,
                            onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                            text = { Text("Incomplete") },
                            icon = { Icon(Icons.Default.List, contentDescription = "Incomplete Tasks") }
                        )
                        Tab(
                            selected = pagerState.currentPage == 1,
                            onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                            text = { Text("Completed") },
                            icon = { Icon(Icons.Default.Check, contentDescription = "Completed Tasks") }
                        )
                    }
                    HorizontalPager(state = pagerState) { page ->
                        when (page) {
                            0 -> TaskListScreen(tasks = tasks.filter { !it.isCompleted }) {
                                navController.navigate("addTask")
                            }
                            1 -> CompletedTasksScreen(tasks = tasks.filter { it.isCompleted })
                        }
                    }
                }
            }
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
