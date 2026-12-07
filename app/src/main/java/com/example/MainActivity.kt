package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.AppDatabase
import com.example.data.repository.RoomBillRepository
import com.example.data.repository.ThemePreferencesRepository
import com.example.ui.SplitThatApp
import com.example.ui.SplitThatViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val billRepository = RoomBillRepository(database.billDao())
        val themePreferences = ThemePreferencesRepository(applicationContext)
        val viewModelFactory = SplitThatViewModel.Factory(billRepository, themePreferences)
        val viewModel = ViewModelProvider(this, viewModelFactory)[SplitThatViewModel::class.java]

        setContent {
            SplitThatApp(viewModel = viewModel)
        }
    }
}
