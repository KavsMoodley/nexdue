package com.example.nexdue

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.nexdue.data.AppDatabase
import com.example.nexdue.data.TaskRepository
import com.example.nexdue.ui.TaskListScreen
import com.example.nexdue.ui.theme.NexdueTheme
import com.example.nexdue.viewmodel.TaskViewModel

class MainActivity : ComponentActivity() {

    private val repository by lazy {
        TaskRepository(AppDatabase.get(this).taskDao())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NexdueTheme {
                val factory = viewModelFactory {
                    initializer { TaskViewModel(repository) }
                }
                val viewModel: TaskViewModel = viewModel(factory = factory)
                TaskListScreen(viewModel = viewModel)
            }
        }
    }
}