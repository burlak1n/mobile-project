package ru.ingroupsts.porog.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.ingroupsts.porog.R
import ru.ingroupsts.porog.domain.Axis

@Composable
fun SetupScreen(
    state: PorogUiState,
    onAxisSelected: (Axis) -> Unit,
    onCodeChange: (String) -> Unit,
    onStart: () -> Unit,
    onContinue: () -> Unit,
    onRestart: () -> Unit,
    onHistory: () -> Unit,
    onMethod: () -> Unit,
) {
    ScrollableScreen {
        Text(
            text = stringResource(R.string.setup_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(R.string.setup_axis_question),
            style = MaterialTheme.typography.titleMedium,
        )
        Axis.entries.forEach { axis ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = state.axis == axis,
                        role = Role.RadioButton,
                        onClick = { onAxisSelected(axis) },
                    )
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = state.axis == axis, onClick = null)
                Column(Modifier.padding(start = 8.dp)) {
                    Text(text = axisLabel(axis), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = axisDescription(axis),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        OutlinedTextField(
            value = state.participantCode,
            onValueChange = onCodeChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.setup_code_label)) },
            placeholder = { Text(stringResource(R.string.setup_code_hint)) },
            singleLine = true,
            isError = state.participantCodeError,
            supportingText = if (state.participantCodeError) {
                { Text(stringResource(R.string.setup_code_error)) }
            } else {
                null
            },
        )
        if (state.bankError) {
            Text(
                text = stringResource(R.string.error_no_bank),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (state.hasActiveSession) {
            Text(
                text = stringResource(R.string.setup_active_found),
                style = MaterialTheme.typography.titleMedium,
            )
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.setup_continue))
            }
            OutlinedButton(
                onClick = onRestart,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.setup_restart))
            }
        } else {
            Button(
                onClick = onStart,
                enabled = !state.bankError,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.setup_start))
            }
        }
        Row {
            TextButton(onClick = onHistory) {
                Text(stringResource(R.string.setup_history))
            }
            TextButton(onClick = onMethod) {
                Text(stringResource(R.string.setup_method))
            }
        }
    }
}
