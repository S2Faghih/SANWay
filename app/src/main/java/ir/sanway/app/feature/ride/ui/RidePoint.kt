package ir.sanway.app.feature.ride.ui

data class RidePoint(val x: Float, val y: Float) {
    companion object {
        val Center = RidePoint(0.5f, 0.5f)
    }
}
