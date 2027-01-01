package ir.sanway.app.feature.ride.di

import ir.sanway.app.feature.ride.ui.RideViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val rideModule = module {
    viewModel { RideViewModel() }
}
