package ir.sanway.app.feature.ride.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RideViewModelTest {
    @Test
    fun destinationConfirmShowsAFareBeforeWaiting() {
        val viewModel = RideViewModel(fareToman = { 25_000L })
        viewModel.onMarkerMoved(RidePoint(0.2f, 0.8f))
        viewModel.onConfirm()
        viewModel.onMarkerMoved(RidePoint(0.7f, 0.3f))
        viewModel.onConfirm()

        val fare = viewModel.uiState.value
        assertEquals(RideStep.ReviewFare, fare.step)
        assertEquals(25_000L, fare.fareToman)
        assertEquals(RidePoint(0.7f, 0.3f), fare.destination)

        viewModel.onConfirm()
        assertEquals(RideStep.WaitingForDriver, viewModel.uiState.value.step)
    }

    @Test
    fun decliningTheFareReturnsToDestination() {
        val viewModel = RideViewModel(fareToman = { 18_000L })
        viewModel.onConfirm()
        viewModel.onMarkerMoved(RidePoint(0.4f, 0.6f))
        viewModel.onConfirm()
        viewModel.onFareDeclined()

        val state = viewModel.uiState.value
        assertEquals(RideStep.ChooseDestination, state.step)
        assertEquals(RidePoint(0.4f, 0.6f), state.destination)
    }

    @Test
    fun placeholderFareIsAWholeThousandToman() {
        val amount = placeholderFareToman(kotlin.random.Random(4))
        assertTrue(amount % 1_000L == 0L)
        assertTrue(amount in 12_000L..84_000L)
    }

    @Test
    fun markerDoesNotMoveWhileWaiting() {
        val viewModel = RideViewModel(fareToman = { 12_000L })
        viewModel.onConfirm()
        viewModel.onConfirm()
        viewModel.onConfirm()
        val before = viewModel.uiState.value
        viewModel.onMarkerMoved(RidePoint(0.1f, 0.1f))
        assertEquals(before, viewModel.uiState.value)
    }
}
