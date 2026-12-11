package ru.ingroupsts.porog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.ingroupsts.porog.R
import ru.ingroupsts.porog.domain.Axis
import ru.ingroupsts.porog.domain.Confidence
import ru.ingroupsts.porog.domain.NotEstimableReason
import java.util.Locale

@Composable
fun axisLabel(axis: Axis): String = when (axis) {
    Axis.L -> stringResource(R.string.axis_l)
    Axis.S -> stringResource(R.string.axis_s)
    Axis.G -> stringResource(R.string.axis_g)
}

@Composable
fun axisDescription(axis: Axis): String = when (axis) {
    Axis.L -> stringResource(R.string.axis_l_desc)
    Axis.S -> stringResource(R.string.axis_s_desc)
    Axis.G -> stringResource(R.string.axis_g_desc)
}

@Composable
fun confidenceLabel(confidence: Confidence): String = when (confidence) {
    Confidence.LOW -> stringResource(R.string.confidence_low)
    Confidence.MEDIUM -> stringResource(R.string.confidence_medium)
    Confidence.HIGH -> stringResource(R.string.confidence_high)
}

@Composable
fun reasonLabel(reason: NotEstimableReason, minTrials: Int): String = when (reason) {
    NotEstimableReason.TOO_FEW_TRIALS -> stringResource(R.string.reason_too_few_trials, minTrials)
    NotEstimableReason.TOO_FEW_REVERSALS -> stringResource(R.string.reason_too_few_reversals)
    NotEstimableReason.NO_VARIATION -> stringResource(R.string.reason_no_variation)
    NotEstimableReason.INATTENTIVE -> stringResource(R.string.reason_inattentive)
    NotEstimableReason.OUT_OF_RANGE -> stringResource(R.string.reason_out_of_range)
    NotEstimableReason.BANK_EXHAUSTED -> stringResource(R.string.reason_bank_exhausted)
    NotEstimableReason.ABORTED -> stringResource(R.string.reason_aborted)
}

fun formatNumber(value: Double): String = String.format(Locale.ROOT, "%.2f", value)

@Composable
fun ScrollableScreen(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
fun SectionTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium)
}
