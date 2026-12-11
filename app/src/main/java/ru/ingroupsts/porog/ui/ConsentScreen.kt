package ru.ingroupsts.porog.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.ingroupsts.porog.R

@Composable
fun ConsentScreen(
    state: PorogUiState,
    onConsentChecked: (Boolean) -> Unit,
    onStart: () -> Unit,
    onMethod: () -> Unit,
    onRevoke: () -> Unit,
) {
    ScrollableScreen {
        Text(
            text = stringResource(R.string.consent_title),
            style = MaterialTheme.typography.headlineLarge,
        )
        Text(
            text = stringResource(R.string.consent_lead),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.consent_body),
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = state.consentChecked,
                    role = Role.Checkbox,
                    onValueChange = onConsentChecked,
                )
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = state.consentChecked, onCheckedChange = null)
            Text(
                text = stringResource(R.string.consent_checkbox),
                modifier = Modifier.padding(start = 8.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Button(
            onClick = onStart,
            enabled = state.consentChecked,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(stringResource(R.string.consent_start))
        }
        TextButton(onClick = onMethod) {
            Text(stringResource(R.string.consent_method_link))
        }
        HorizontalDivider()
        TextButton(onClick = onRevoke) {
            Text(stringResource(R.string.consent_revoke))
        }
    }
}
