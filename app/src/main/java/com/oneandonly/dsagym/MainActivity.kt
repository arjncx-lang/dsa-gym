package com.oneandonly.dsagym


import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.oneandonly.dsagym.data.repo.TrainingRepository
import com.oneandonly.dsagym.notif.scheduleStreakReminder
import com.oneandonly.dsagym.ui.nav.AppNavGraph
import com.oneandonly.dsagym.ui.theme.DSAGymTheme
import com.oneandonly.dsagym.ui.theme.ThemeMode
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        scheduleStreakReminder(applicationContext)

        val themeFlow = TrainingRepository.get(applicationContext).profileFlow()
            .map { runCatching { ThemeMode.valueOf(it.themeMode) }.getOrDefault(ThemeMode.SYSTEM) }

        setContent {
            val themeMode by themeFlow.collectAsState(initial = ThemeMode.SYSTEM)
            DSAGymTheme(themeMode = themeMode) {
                AppNavGraph(application = application)
            }
        }
    }
}
