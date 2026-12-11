package ru.ingroupsts.porog.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun PorogApp(viewModel: PorogViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PorogTheme {
        Scaffold { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                when (state.screen) {
                PorogScreen.Consent -> ConsentScreen(
                    state = state,
                    onConsentChecked = viewModel::onConsentChecked,
                    onStart = viewModel::onConsentStart,
                    onMethod = { viewModel.onOpenMethod(PorogScreen.Consent) },
                    onRevoke = viewModel::onRevokeConsent,
                )

                PorogScreen.Setup -> SetupScreen(
                    state = state,
                    onAxisSelected = viewModel::onAxisSelected,
                    onCodeChange = viewModel::onParticipantCodeChange,
                    onStart = viewModel::onStartSession,
                    onContinue = viewModel::onContinueSession,
                    onRestart = viewModel::onDiscardActive,
                    onHistory = viewModel::onOpenHistory,
                    onMethod = { viewModel.onOpenMethod(PorogScreen.Setup) },
                )

                PorogScreen.Trial -> {
                    val trial = state.trial
                    if (trial != null) {
                        TrialScreen(
                            state = trial,
                            onChooseSide = viewModel::onChooseSide,
                            onConfidence = viewModel::onConfidenceSelected,
                            onNext = viewModel::onNextTrial,
                            onPause = viewModel::onPauseSession,
                        )
                    } else {
                        SetupScreen(
                            state = state,
                            onAxisSelected = viewModel::onAxisSelected,
                            onCodeChange = viewModel::onParticipantCodeChange,
                            onStart = viewModel::onStartSession,
                            onContinue = viewModel::onContinueSession,
                            onRestart = viewModel::onDiscardActive,
                            onHistory = viewModel::onOpenHistory,
                            onMethod = { viewModel.onOpenMethod(PorogScreen.Setup) },
                        )
                    }
                }

                PorogScreen.Result -> ResultScreen(
                    completed = state.result,
                    onOpenHistory = viewModel::onOpenHistory,
                    onNewSession = viewModel::onNewSession,
                )

                PorogScreen.History -> HistoryScreen(
                    history = state.history,
                    exportJson = viewModel::exportJson,
                    onClear = viewModel::onClearHistory,
                    onBack = viewModel::onBackToSetup,
                )

                    PorogScreen.Method -> MethodScreen(onBack = viewModel::onBackFromMethod)
                }
            }
        }
    }
}
