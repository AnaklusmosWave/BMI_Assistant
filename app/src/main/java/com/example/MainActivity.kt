package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.WeightViewModel

enum class MainTab {
    DASHBOARD, HISTORY, SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                BmiAppMainContainer()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BmiAppMainContainer() {
    val viewModel: WeightViewModel = viewModel()
    val profile = viewModel.userProfile.collectAsStateWithLifecycle().value
    if (profile == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    } else if (!profile.isOnboarded) {
        OnboardingScreen(profile, onComplete = viewModel::completeOnboarding)
    } else {
        var activeTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
        val tabStates = rememberSaveableStateHolder()
        var isDevModeUnlockedThisSession by rememberSaveable { mutableStateOf(false) }
        var settingsClickCount by remember { mutableIntStateOf(0) }
        var lastSettingsClickTime by remember { mutableLongStateOf(0L) }
        val context = androidx.compose.ui.platform.LocalContext.current

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = when (activeTab) {
                                MainTab.DASHBOARD -> com.example.ui.components.Localization.get("app_title_dashboard", profile.language)
                                MainTab.HISTORY -> com.example.ui.components.Localization.get("app_title_history", profile.language)
                                MainTab.SETTINGS -> com.example.ui.components.Localization.get("app_title_settings", profile.language)
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    NavigationBarItem(
                        selected = activeTab == MainTab.DASHBOARD,
                        onClick = { activeTab = MainTab.DASHBOARD },
                        label = { Text(com.example.ui.components.Localization.get("home", profile.language), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        icon = { Icon(imageVector = Icons.Default.Home, contentDescription = null) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    NavigationBarItem(
                        selected = activeTab == MainTab.HISTORY,
                        onClick = { activeTab = MainTab.HISTORY },
                        label = { Text(com.example.ui.components.Localization.get("history", profile.language), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        icon = { Icon(imageVector = Icons.Default.List, contentDescription = null) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    NavigationBarItem(
                        selected = activeTab == MainTab.SETTINGS,
                        onClick = { 
                            activeTab = MainTab.SETTINGS
                            val currentTime = System.currentTimeMillis()
                            if (currentTime - lastSettingsClickTime > 2000L) {
                                settingsClickCount = 1
                            } else {
                                settingsClickCount++
                            }
                            lastSettingsClickTime = currentTime

                            if (settingsClickCount >= 5) {
                                isDevModeUnlockedThisSession = true
                                val activatedMsg = if (profile.language == "en-US") "🧪 Developer mode unlocked!" else "🧪 開發者模式已顯示！"
                                android.widget.Toast.makeText(context, activatedMsg, android.widget.Toast.LENGTH_SHORT).show()
                                settingsClickCount = 0
                            }
                        },
                        label = { Text(com.example.ui.components.Localization.get("settings", profile.language), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        icon = { Icon(imageVector = Icons.Default.Settings, contentDescription = null) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                tabStates.SaveableStateProvider(activeTab.name) {
                    when (activeTab) {
                        MainTab.DASHBOARD -> DashboardScreen(
                            profile, viewModel.dashboardLogs.collectAsStateWithLifecycle().value,
                            onSaveLog = viewModel::saveLog
                        )
                        MainTab.HISTORY -> HistoryScreen(
                            profile, viewModel.allLogs.collectAsStateWithLifecycle().value,
                            onSaveLog = viewModel::saveLog,
                            onDeleteLog = viewModel::deleteLog
                        )
                        MainTab.SETTINGS -> SettingsScreen(
                            viewModel = viewModel,
                            profile = profile,
                            isDevModeUnlockedThisSession = isDevModeUnlockedThisSession
                        )
                    }
                }
            }
        }
    }
}
