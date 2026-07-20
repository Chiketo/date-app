package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.DatingRepository
import com.example.ui.DatingViewModel
import com.example.ui.DatingViewModelFactory
import com.example.ui.VeriDateAppContent
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val database = AppDatabase.getDatabase(this)
    val repository = DatingRepository(database.datingDao())
    val viewModelFactory = DatingViewModelFactory(repository)
    val viewModel = ViewModelProvider(this, viewModelFactory)[DatingViewModel::class.java]

    setContent {
      MyApplicationTheme(darkTheme = false, dynamicColor = false) {
        VeriDateAppContent(viewModel = viewModel)
      }
    }
  }
}
