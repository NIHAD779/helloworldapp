package com.example.helloworld.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.helloworld.Task

@Composable
fun CompletedTasksScreen(
    tasks: List<Task>
) {
    Scaffold { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues)) {
            Text(
                text = "Congratulations on completing these tasks:",
                modifier = Modifier.padding(16.dp)
            )
            LazyColumn {
                items(tasks) { task ->
                    Text(text = task.title, modifier = Modifier.padding(16.dp))
                }
            }
        }
    }
}
