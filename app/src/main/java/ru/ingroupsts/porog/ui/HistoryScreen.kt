package ru.ingroupsts.porog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.ingroupsts.porog.R
import ru.ingroupsts.porog.domain.CompletedSession
import ru.ingroupsts.porog.domain.SessionStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    history: List<CompletedSession>,
    exportJson: () -> String,
    onClear: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.history_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.history_back))
            }
        }

        if (history.isEmpty()) {
            Text(
                text = stringResource(R.string.history_empty),
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(history) { session ->
                    HistoryRow(session)
                }
            }
        }

        Button(
            onClick = { shareJson(context, exportJson()) },
            enabled = history.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(stringResource(R.string.history_share))
        }
        OutlinedButton(
            onClick = { copyJson(context, exportJson()) },
            enabled = history.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(stringResource(R.string.history_copy))
        }
        HorizontalDivider()
        TextButton(
            onClick = { showClearDialog = true },
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                text = stringResource(R.string.history_clear),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.history_clear)) },
            text = { Text(stringResource(R.string.history_clear_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClear()
                    },
                ) {
                    Text(stringResource(R.string.history_clear_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.history_clear_no))
                }
            },
        )
    }
}

@Composable
private fun HistoryRow(session: CompletedSession) {
    val result = session.result
    val date = remember(result.startedAt) {
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(result.startedAt))
    }
    val axis = axisLabel(result.axis)
    val outcome = when (val status = result.status) {
        is SessionStatus.Estimated -> stringResource(
            R.string.history_estimated,
            formatNumber(result.threshold ?: 0.0),
            formatNumber(result.ciLow ?: 0.0),
            formatNumber(result.ciHigh ?: 0.0),
        )
        is SessionStatus.NotEstimable -> stringResource(R.string.history_not_estimated)
    }
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(R.string.history_item, date, axis, outcome),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(R.string.result_trials, result.nTrials),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
