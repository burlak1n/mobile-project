package ru.ingroupsts.porog.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.ingroupsts.porog.R
import ru.ingroupsts.porog.domain.CompletedSession
import ru.ingroupsts.porog.domain.SessionStatus
import kotlin.math.roundToInt

@Composable
fun ResultScreen(
    completed: CompletedSession?,
    onOpenHistory: () -> Unit,
    onNewSession: () -> Unit,
) {
    if (completed == null) return
    val result = completed.result
    ScrollableScreen {
        Text(
            text = stringResource(R.string.result_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
            ) {
                when (val status = result.status) {
                    is SessionStatus.Estimated -> {
                        Text(
                            text = stringResource(
                                R.string.result_estimated,
                                formatNumber(result.threshold ?: 0.0),
                            ),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = stringResource(
                                R.string.result_ci,
                                formatNumber(result.ciLow ?: 0.0),
                                formatNumber(result.ciHigh ?: 0.0),
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    is SessionStatus.NotEstimable -> {
                        Text(
                            text = stringResource(R.string.result_not_estimated),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = stringResource(
                                R.string.result_reason,
                                reasonLabel(status.reason, completed.config.minTrials),
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.result_trials, result.nTrials),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.result_reversals, result.nReversals),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(
                        R.string.result_attention,
                        (result.attentionRate * 100).roundToInt(),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Text(
            text = stringResource(R.string.result_saved),
            style = MaterialTheme.typography.bodySmall,
        )
        Button(
            onClick = onOpenHistory,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(stringResource(R.string.result_to_history))
        }
        OutlinedButton(
            onClick = onNewSession,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(stringResource(R.string.result_new_session))
        }
    }
}
