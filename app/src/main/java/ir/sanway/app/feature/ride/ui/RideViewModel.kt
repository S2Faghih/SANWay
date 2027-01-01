package ir.sanway.app.feature.ride.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random

class RideViewModel(
    private val fareToman: () -> Long = { placeholderFareToman() }
) : ViewModel() {
    private val _uiState = MutableStateFlow(RideUiState())
    val uiState: StateFlow<RideUiState> = _uiState.asStateFlow()

    fun onMarkerMoved(point: RidePoint) {
        _uiState.update { state ->
            when (state.step) {
                RideStep.ChoosePickup -> state.copy(pickup = point)
                RideStep.ChooseDestination -> state.copy(destination = point)
                RideStep.ReviewFare, RideStep.WaitingForDriver -> state
            }
        }
    }

    fun onConfirm() {
        _uiState.update { state ->
            when (state.step) {
                RideStep.ChoosePickup -> state.copy(
                    step = RideStep.ChooseDestination,
                    pickupConfirmed = true
                )
                RideStep.ChooseDestination -> state.copy(
                    step = RideStep.ReviewFare,
                    fareToman = fareToman()
                )
                RideStep.ReviewFare -> state.copy(step = RideStep.WaitingForDriver)
                RideStep.WaitingForDriver -> state
            }
        }
    }

    fun onFareDeclined() {
        _uiState.update { state ->
            if (state.step == RideStep.ReviewFare) {
                state.copy(step = RideStep.ChooseDestination)
            } else {
                state
            }
        }
    }
}

/** Temporary fare in whole thousands of toman. Replace with the real calculation later. */
internal fun placeholderFareToman(random: Random = Random.Default): Long =
    random.nextInt(from = MIN_FARE_THOUSANDS, until = MAX_FARE_THOUSANDS).toLong() * THOUSAND_TOMAN

private const val MIN_FARE_THOUSANDS = 12
private const val MAX_FARE_THOUSANDS = 85
private const val THOUSAND_TOMAN = 1_000L
