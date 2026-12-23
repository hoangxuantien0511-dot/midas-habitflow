package com.midas.habitflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.midas.habitflow.ads.LaunchAdCoordinator
import com.midas.habitflow.core.designsystem.HabitFlowTheme
import com.midas.habitflow.navigation.HabitFlowRoot
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var launchAdCoordinator: LaunchAdCoordinator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HabitFlowTheme {
                HabitFlowRoot()
            }
        }
        lifecycleScope.launch {
            launchAdCoordinator.triggerOnce(this@MainActivity, this)
        }
    }
}
