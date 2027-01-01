package ir.sanway.app.feature.ride.ui

data class RideUiState(
    val step: RideStep = RideStep.ChoosePickup,
    val pickup: RidePoint = RidePoint.Center,
    val destination: RidePoint = RidePoint.Center,
    val pickupConfirmed: Boolean = false,
    val fareToman: Long? = null
)

enum class RideStep {
    ChoosePickup,
    ChooseDestination,
    ReviewFare,
    WaitingForDriver
}
