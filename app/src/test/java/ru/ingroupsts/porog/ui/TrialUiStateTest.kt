package ru.ingroupsts.porog.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.ingroupsts.porog.domain.Axis

class TrialUiStateTest {
    @Test
    fun trialUiStateDoesNotLeakHiddenMeasurementFields() {
        val names = TrialUiState::class.java.declaredFields.map { it.name.lowercase() }
        assertFalse("dose must not be in UI state: $names", names.any { it.contains("dose") })
        assertFalse("editedSide must not be in UI state: $names", names.any { it.contains("edited") })
        assertFalse("correct must not be in UI state: $names", names.any { it.contains("correct") })
    }

    @Test
    fun trialUiStateKeepsOnlyPresentableFields() {
        val state = TrialUiState(
            axis = Axis.L,
            trialNumber = 3,
            maxTrials = 30,
            textA = "A",
            textB = "B",
        )
        val names = TrialUiState::class.java.declaredFields.map { it.name }.toSet()
        assertTrue(names.contains("axis"))
        assertTrue(names.contains("trialNumber"))
        assertTrue(names.contains("maxTrials"))
        assertTrue(names.contains("textA"))
        assertTrue(names.contains("textB"))
        assertTrue(state.textA == "A" && state.textB == "B")
    }
}
