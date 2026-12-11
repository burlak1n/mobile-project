package ru.ingroupsts.porog.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.ingroupsts.porog.R

@Composable
fun MethodScreen(onBack: () -> Unit) {
    ScrollableScreen {
        Text(
            text = stringResource(R.string.method_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(R.string.method_p1),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = stringResource(R.string.method_p2),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = stringResource(R.string.method_p3),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = stringResource(R.string.method_p4),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = stringResource(R.string.method_p5),
            style = MaterialTheme.typography.bodyLarge,
        )
        TextButton(onClick = onBack) {
            Text(stringResource(R.string.method_back))
        }
    }
}
