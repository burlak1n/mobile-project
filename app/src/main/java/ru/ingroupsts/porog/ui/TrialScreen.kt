package ru.ingroupsts.porog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.ingroupsts.porog.R
import ru.ingroupsts.porog.domain.Confidence
import ru.ingroupsts.porog.domain.EditedSide

@Composable
fun TrialScreen(
    state: TrialUiState,
    onChooseSide: (EditedSide) -> Unit,
    onConfidence: (Confidence) -> Unit,
    onNext: () -> Unit,
    onPause: () -> Unit,
) {
    var showPauseDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.trial_progress, state.trialNumber, state.maxTrials),
            style = MaterialTheme.typography.titleMedium,
        )
        val axis = axisLabel(state.axis)
        Text(
            text = stringResource(R.string.trial_axis, axis),
            style = MaterialTheme.typography.bodyMedium,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.trial_question, axis),
                style = MaterialTheme.typography.titleLarge,
            )

            TextCard(text = state.textA)
            val chooseA = stringResource(R.string.trial_choose_a)
            Button(
                onClick = { onChooseSide(EditedSide.A) },
                enabled = state.phase == TrialPhase.CHOOSING,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .semantics { contentDescription = chooseA },
            ) {
                Text(stringResource(R.string.trial_text_a))
            }

            TextCard(text = state.textB)
            val chooseB = stringResource(R.string.trial_choose_b)
            Button(
                onClick = { onChooseSide(EditedSide.B) },
                enabled = state.phase == TrialPhase.CHOOSING,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .semantics { contentDescription = chooseB },
            ) {
                Text(stringResource(R.string.trial_text_b))
            }

            if (state.phase == TrialPhase.CONFIDENCE) {
                Text(
                    text = stringResource(R.string.trial_confidence_question),
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Confidence.entries.forEach { confidence ->
                        val selected = state.confidence == confidence
                        if (selected) {
                            Button(
                                onClick = { onConfidence(confidence) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Text(confidenceLabel(confidence))
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onConfidence(confidence) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Text(confidenceLabel(confidence))
                            }
                        }
                    }
                }
                Button(
                    onClick = onNext,
                    enabled = state.confidence != null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) {
                    Text(stringResource(R.string.trial_next))
                }
            } else {
                Text(
                    text = stringResource(R.string.trial_no_back),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        TextButton(onClick = { showPauseDialog = true }) {
            Text(stringResource(R.string.trial_abort))
        }
    }

    if (showPauseDialog) {
        AlertDialog(
            onDismissRequest = { showPauseDialog = false },
            title = { Text(stringResource(R.string.trial_abort)) },
            text = { Text(stringResource(R.string.trial_abort_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPauseDialog = false
                        onPause()
                    },
                ) {
                    Text(stringResource(R.string.trial_abort_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPauseDialog = false }) {
                    Text(stringResource(R.string.trial_abort_no))
                }
            },
        )
    }
}

@Composable
private fun TextCard(text: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = text,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
