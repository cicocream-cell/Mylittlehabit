package com.mylittleprogress

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.saveable.rememberSaveable
import com.mylittleprogress.ui.OnboardingScreen
import com.mylittleprogress.ui.OnboardingState
import com.mylittleprogress.ui.RankUpCelebration
import com.mylittleprogress.ui.RevealOnStart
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
import androidx.lifecycle.Lifecycle
import com.mylittleprogress.ui.AchievementCelebration
import com.mylittleprogress.ui.AppBackground
import com.mylittleprogress.ui.AutoBackup
import com.mylittleprogress.ui.HabitScreen
import com.mylittleprogress.ui.LockedIntro
import com.mylittleprogress.ui.StartupSplash
import com.mylittleprogress.ui.MyLittleProgressTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val viewModel: HabitViewModel by viewModels()

    private var locked by mutableStateOf(false)
    private var splashDone by mutableStateOf(false)
    private var prompting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Putar layar membuat Activity dibuat ulang; jangan minta buka kunci lagi kalau sudah terbuka.
        locked = lockActive() && !sessionUnlocked
        splashDone = sessionSplashDone || locked
        com.mylittleprogress.ui.A11y.init(this)
        setContent {
            MyLittleProgressTheme {
                var onboarding by rememberSaveable {
                    mutableStateOf(OnboardingState.shouldShow(this@MainActivity))
                }
                AppBackground {
                if (locked) {
                    LockedIntro(onUnlock = { promptUnlock() })
                } else if (!splashDone) {
                    StartupSplash(onFinish = {
                        sessionSplashDone = true
                        splashDone = true
                    })
                } else if (onboarding) {
                    OnboardingScreen(onFinish = {
                        OnboardingState.setDone(this@MainActivity)
                        onboarding = false
                    })
                } else {
                    RevealOnStart {
                        HabitScreen(viewModel)
                        AchievementCelebration(viewModel)
                        RankUpCelebration(viewModel)
                        UpdatePrompt()
                    }
                }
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
        if (locked) {
            // Beri waktu animasi layar kunci terlihat dulu sebelum sidik jari diminta.
            Handler(Looper.getMainLooper()).postDelayed({
                if (locked && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    promptUnlock()
                }
            }, PROMPT_DELAY_MS)
        }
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
        const val PROMPT_DELAY_MS = 900L

        // Disimpan di level proses supaya selamat dari putar layar, dan otomatis
        // kembali terkunci kalau proses aplikasi dimatikan sistem.
        var sessionUnlocked = false
        var sessionSplashDone = false
        var stoppedAt = 0L
    }
}
