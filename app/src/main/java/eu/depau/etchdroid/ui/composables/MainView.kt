package eu.depau.etchdroid.ui.composables

import eu.depau.etchdroid.extra.LocalTerminal
import eu.depau.etchdroid.extra.TerminalPrompt
import eu.depau.etchdroid.ui.ConfirmOperationActivityViewModel
import eu.depau.etchdroid.ui.ProgressActivityViewModel
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import eu.depau.etchdroid.ThemeMode
import eu.depau.etchdroid.ui.IThemeViewModel
import eu.depau.etchdroid.ui.theme.EtchDroidTheme


@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun MainView(
    viewModel: IThemeViewModel<*>,
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable () -> Unit
) {
    val uiState by viewModel.state.collectAsState()
    val darkMode by viewModel.darkMode

    EtchDroidTheme(
        darkTheme = darkMode, dynamicColor = uiState.dynamicColors,
        terminal = uiState.themeMode == ThemeMode.TERMINAL // tambahan fork
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .semantics { testTagsAsResourceId = true },
            color = MaterialTheme.colorScheme.background,
        ) {
            Scaffold(snackbarHost = snackbarHost) { contentPadding ->
                contentPadding // silence unused warning
                // tambahan fork: tema Terminal
                val terminal = uiState.themeMode == ThemeMode.TERMINAL
                CompositionLocalProvider(LocalTerminal provides terminal) {
                    Column(Modifier.fillMaxSize()) {
                        if (terminal) TerminalPrompt(
                            if (viewModel is ProgressActivityViewModel || viewModel is ConfirmOperationActivityViewModel) "~/write" else "~",
                            Modifier.statusBarsPadding()
                        )
                        Box(
                            if (terminal) Modifier.weight(1f)
                                .consumeWindowInsets(WindowInsets.statusBars)
                            else Modifier.fillMaxSize()
                        ) {
                            content()
                        }
                    }
                }
            }
        }
    }
}
