package ir.sanway.app.feature.ride.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import java.text.NumberFormat
import java.util.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.sanway.app.R
import ir.sanway.app.core.design.ComponentSize
import ir.sanway.app.core.design.Spacing
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt

@Composable
fun RideRequestRoute(
    onExit: () -> Unit,
    viewModel: RideViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RideRequestScreen(
        uiState = uiState,
        onMarkerMoved = viewModel::onMarkerMoved,
        onConfirm = viewModel::onConfirm,
        onFareDeclined = viewModel::onFareDeclined,
        onCancel = onExit
    )
}

@Composable
fun RideRequestScreen(
    uiState: RideUiState = RideUiState(),
    onMarkerMoved: (RidePoint) -> Unit = {},
    onConfirm: () -> Unit = {},
    onFareDeclined: () -> Unit = {},
    onCancel: () -> Unit = {},
    mapContent: @Composable BoxScope.() -> Unit = { RideStaticMap() }
) {
    when (uiState.step) {
        RideStep.ReviewFare -> {
            RideFareScreen(
                fareToman = uiState.fareToman ?: 0L,
                onConfirm = onConfirm,
                onDecline = onFareDeclined
            )
            return
        }
        RideStep.WaitingForDriver -> {
            RideWaitingScreen(onCancel = onCancel)
            return
        }
        RideStep.ChoosePickup, RideStep.ChooseDestination -> Unit
    }
    val choosingDestination = uiState.step == RideStep.ChooseDestination
    val marker = if (choosingDestination) uiState.destination else uiState.pickup
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(Spacing.lg)
        ) {
            Text(
                text = stringResource(
                    if (choosingDestination) R.string.ride_destination_title
                    else R.string.ride_pickup_title
                ),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (uiState.pickupConfirmed) {
                Text(
                    text = stringResource(R.string.ride_pickup_confirmed),
                    modifier = Modifier.padding(top = Spacing.sm),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = Spacing.lg)
            ) {
                mapContent()
                DraggableRideMarker(
                    point = marker,
                    description = stringResource(
                        if (choosingDestination) R.string.ride_destination_marker
                        else R.string.ride_pickup_marker
                    ),
                    onMoved = onMarkerMoved
                )
            }
            Button(
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            ) {
                Text(
                    stringResource(
                        if (choosingDestination) R.string.ride_confirm_destination
                        else R.string.ride_confirm_pickup
                    )
                )
            }
        }
    }
}

/** Static stand-in for the Phase 2 map. Replace [RideRequestScreen.mapContent] with the real map. */
@Composable
fun RideStaticMap(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ride_map_placeholder),
        contentDescription = stringResource(R.string.ride_map_placeholder),
        modifier = modifier.fillMaxSize(),
        contentScale = ContentScale.Crop
    )
}

@Composable
private fun DraggableRideMarker(
    point: RidePoint,
    description: String,
    onMoved: (RidePoint) -> Unit
) {
    var mapSize by remember { mutableStateOf(IntSize.Zero) }
    var dragPoint by remember { mutableStateOf<RidePoint?>(null) }
    val shown = dragPoint ?: point
    val markerPx = with(LocalDensity.current) { ComponentSize.pickupMarker.toPx() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { mapSize = it }
    ) {
        val travelX = (mapSize.width - markerPx).coerceAtLeast(1f)
        val travelY = (mapSize.height - markerPx).coerceAtLeast(1f)
        Image(
            painter = painterResource(R.drawable.ride_pickup_marker),
            contentDescription = description,
            modifier = Modifier
                .offset {
                    IntOffset(
                        (shown.x * travelX).roundToInt(),
                        (shown.y * travelY).roundToInt()
                    )
                }
                .size(ComponentSize.pickupMarker)
                .pointerInput(mapSize, markerPx) {
                    var current = shown
                    detectDragGestures(
                        onDragStart = { current = shown },
                        onDrag = { change, drag ->
                            change.consume()
                            current = RidePoint(
                                x = (current.x + drag.x / travelX).coerceIn(0f, 1f),
                                y = (current.y + drag.y / travelY).coerceIn(0f, 1f)
                            )
                            dragPoint = current
                        },
                        onDragEnd = {
                            onMoved(current)
                            dragPoint = null
                        },
                        onDragCancel = { dragPoint = null }
                    )
                }
        )
    }
}

@Composable
fun RideFareScreen(
    fareToman: Long,
    onConfirm: () -> Unit,
    onDecline: () -> Unit
) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.ride_fare_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.ride_fare_amount, formatToman(fareToman)),
                modifier = Modifier.padding(top = Spacing.md),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.ride_fare_unit),
                modifier = Modifier.padding(top = Spacing.xs),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Text(stringResource(R.string.ride_fare_confirm))
                }
                OutlinedButton(
                    onClick = onDecline,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Text(stringResource(R.string.ride_cancel))
                }
            }
        }
    }
}

private fun formatToman(amount: Long): String =
    NumberFormat.getIntegerInstance(Locale.getDefault()).format(amount)

@Composable
fun RideWaitingScreen(onCancel: () -> Unit) {
    val pulse = rememberInfiniteTransition(label = "waiting")
    val scale by pulse.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900), RepeatMode.Reverse),
        label = "pulse"
    )
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.scale(scale)) {
                Image(
                    painter = painterResource(R.drawable.ride_pickup_marker),
                    contentDescription = null,
                    modifier = Modifier.size(ComponentSize.brandIcon)
                )
            }
            Text(
                text = stringResource(R.string.ride_waiting_title),
                modifier = Modifier.padding(top = Spacing.xl),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.ride_waiting_message),
                modifier = Modifier.padding(top = Spacing.sm),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            ) {
                Text(stringResource(R.string.ride_cancel))
            }
        }
    }
}
