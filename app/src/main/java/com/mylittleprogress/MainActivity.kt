package com.mylittleprogress

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.mylittleprogress.ui.AutoBackup
import com.mylittleprogress.ui.HabitScreen
import com.mylittleprogress.ui.MyLittleProgressTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: HabitViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MyLittleProgressTheme {
                HabitScreen(viewModel)
                UpdatePrompt()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDate()
    }

    override fun onStop() {
        super.onStop()
        // Salin data ke file cadangan otomatis (kalau diaktifkan dan isinya berubah).
        val app = applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { AutoBackup.run(app) }
        }
    }
}
