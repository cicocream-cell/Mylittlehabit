package com.mylittleprogress

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.saveable.rememberSaveable
import com.mylittleprogress.ui.OnboardingScreen
import com.mylittleprogress.ui.OnboardingState
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.mylittleprogress.ui.AchievementCelebration
import com.mylittleprogress.ui.AutoBackup
import com.mylittleprogress.ui.HabitScreen
import com.mylittleprogress.ui.MyLittleProgressTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val viewModel: HabitViewModel by viewModels()

    private var locked by mutableStateOf(false)
    private var prompting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Putar layar membuat Activity dibuat ulang; jangan minta buka kunci lagi kalau sudah terbuka.
        locked = lockActive() && !sessionUnlocked
        setContent {
            MyLittleProgressTheme {
                var onboarding by rememberSaveable {
                    mutableStateOf(OnboardingState.shouldShow(this@MainActivity))
                }
                if (locked) {
                    LockedScreen(onUnlock = { promptUnlock() })
                } else if (onboarding) {
                    OnboardingScreen(onFinish = {
                        OnboardingState.setDone(this@MainActivity)
                        onboarding = false
                    })
                } else {
                    HabitScreen(viewModel)
                    AchievementCelebration(viewModel)
                    UpdatePrompt()
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (!lockActive()) {
            locked = false
            return
        }
        // Kunci lagi kalau aplikasi ditinggal lebih dari jeda singkat.
        if (!locked && stoppedAt != 0L &&
            SystemClock.elapsedRealtime() - stoppedAt > GRACE_MS
        ) {
            locked = true
            sessionUnlocked = false
        }
        if (locked) promptUnlock()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDate()
    }

    override fun onStop() {
        super.onStop()
        if (!locked) stoppedAt = SystemClock.elapsedRealtime()
        // Salin data ke file cadangan otomatis (kalau diaktifkan dan isinya berubah).
        val app = applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { AutoBackup.run(app) }
        }
    }

    private fun lockActive(): Boolean =
        AppLock.isEnabled(this) && AppLock.isAvailable(this)

    private fun promptUnlock() {
        if (prompting) return
        prompting = true
        AppLock.authenticate(
            activity = this,
            title = "Buka My Little Progress",
            onSuccess = {
                prompting = false
                stoppedAt = 0L
                sessionUnlocked = true
                locked = false
            },
            onFail = { prompting = false }
        )
    }

    private companion object {
        const val GRACE_MS = 30_000L

        // Disimpan di level proses supaya selamat dari putar layar, dan otomatis
        // kembali terkunci kalau proses aplikasi dimatikan sistem.
        var sessionUnlocked = false
        var stoppedAt = 0L
    }
}

@Composable
private fun LockedScreen(onUnlock: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Aplikasi terkunci", style = MaterialTheme.typography.titleLarge)
            Button(onClick = onUnlock, modifier = Modifier.padding(top = 16.dp)) {
                Text("Buka kunci")
            }
        }
    }
}
