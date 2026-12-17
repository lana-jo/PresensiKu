package com.presensiku.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.presensiku.app.data.AppContainer
import com.presensiku.app.domain.ThemeMode
import com.presensiku.app.ui.screens.HistoryScreen
import com.presensiku.app.ui.screens.HomeScreen
import com.presensiku.app.ui.screens.SettingsScreen
import com.presensiku.app.ui.theme.PresensiTheme
import com.presensiku.app.ui.theme.localTypography
import com.presensiku.app.ui.theme.presensiColors
import kotlinx.coroutines.launch

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Beranda", Icons.Filled.Home),
    HISTORY("Riwayat", Icons.AutoMirrored.Filled.List),
    SETTINGS("Pengaturan", Icons.Filled.Settings),
}

/**
 * Akar UI PresensiKu: tema dari pengaturan, Scaffold dengan SnackbarHost,
 * dan navigasi tiga tab tanpa library navigasi.
 */
@Composable
fun PresensiApp(
    container: AppContainer,
    viewModel: AppViewModel = viewModel {
        AppViewModel(
            attendance = container.attendanceRepository,
            settings = container.settingsRepository,
            clock = container.clock,
        )
    },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val darkTheme = when (state.settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    PresensiTheme(darkTheme = darkTheme) {
        PresensiRoot(container = container, viewModel = viewModel, state = state)
    }
}

@Composable
private fun PresensiRoot(
    container: AppContainer,
    viewModel: AppViewModel,
    state: AppUiState,
) {
    val colors = presensiColors()
    val typography = localTypography()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var tabName by rememberSaveable { mutableStateOf(AppTab.HOME.name) }
    val tab = AppTab.entries.firstOrNull { it.name == tabName } ?: AppTab.HOME

    val showMessage: (String, Boolean) -> Unit = { message, success ->
        if (message.isNotBlank()) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = message,
                    withDismissAction = true,
                    duration = if (success) SnackbarDuration.Short else SnackbarDuration.Long,
                )
            }
        }
    }

    val refreshData: () -> Unit = {
        scope.launch {
            val outcome = viewModel.refresh()
            if (!outcome.success) showMessage(outcome.message, false)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshData()
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = {
                            tabName = item.name
                            if (item != AppTab.SETTINGS) refreshData()
                        },
                        icon = { Icon(imageVector = item.icon, contentDescription = null) },
                        label = { Text(text = item.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
                if (state.loading) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator(color = colors.primary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Memuat catatan presensi",
                            style = typography.body,
                            color = colors.onSurfaceVariant,
                        )
                    }
                } else {
                    when (tab) {
                        AppTab.HOME -> HomeScreen(
                            state = state,
                            clock = container.clock,
                            viewModel = viewModel,
                            showMessage = showMessage,
                            onOpenHistory = { tabName = AppTab.HISTORY.name },
                        )
                        AppTab.HISTORY -> HistoryScreen(
                            state = state,
                            clock = container.clock,
                            viewModel = viewModel,
                            showMessage = showMessage,
                            onOpenHome = { tabName = AppTab.HOME.name },
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            state = state,
                            viewModel = viewModel,
                            showMessage = showMessage,
                        )
                    }
                }
            }
        }
    }
}
