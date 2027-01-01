package ir.sanway.app.feature.restaurant.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.sanway.app.R
import ir.sanway.app.core.design.Spacing
import ir.sanway.app.feature.restaurant.domain.Food
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/** Feature-level sizes shared by all food screens. */
internal object FoodSize {
    val thumbnail = 96.dp
    val cover = 144.dp
    val restaurantCover = 132.dp
    val statusRadius = 24.dp
}
private const val MAX_PHOTO_BYTES = 4 * 1024 * 1024

/** Bounded, HTTPS-only client image fetch. Bundled demo photos work offline. */
private suspend fun fetchPhoto(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val target = URL(url)
        require(target.protocol == "https")
        val connection = target.openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 4000
            connection.readTimeout = 5000
            connection.instanceFollowRedirects = false
            require(connection.responseCode in 200..299)
            require(connection.contentLengthLong <= MAX_PHOTO_BYTES)
            val bytes = connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    require(out.size() + n <= MAX_PHOTO_BYTES)
                    out.write(buffer, 0, n)
                }
                out.toByteArray()
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            require(bounds.outWidth in 1..8192 && bounds.outHeight in 1..8192)
            val options = BitmapFactory.Options().apply {
                inSampleSize = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / inSampleSize > 768) inSampleSize *= 2
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
        } finally { connection.disconnect() }
    }.getOrNull()
}

private fun demoPhoto(food: Food): Int? {
    // Only built-in seed dish names have matching illustrative photos; new dishes
    // without a URL use an honest neutral placeholder rather than a random photo.
    return when (food.name) {
        "Pizza Margherita | پیتزا مارگاریتا" -> R.drawable.food_photo_pizza
        "Kebab Koobideh | کباب کوبیده" -> R.drawable.food_photo_koobideh
        "Chicken Rice | چلو مرغ" -> R.drawable.food_photo_chicken
        "Falafel Wrap | فلافل" -> R.drawable.food_photo_falafel
        "Mushroom Pizza | پیتزا قارچ" -> R.drawable.food_photo_mushroom
        "Grilled Kebab | کباب گریل" -> R.drawable.food_photo_kebab
        "Caesar Salad | سالاد سزار" -> R.drawable.food_photo_salad
        "Veggie Bowl | بشقاب سبزیجات" -> R.drawable.food_photo_bowl
        else -> null
    }
}

@Composable
internal fun DishPhoto(food: Food, modifier: Modifier = Modifier) {
    val url = food.imageUrl
    val bitmap by produceState<ImageBitmap?>(null, url) {
        value = null
        if (!url.isNullOrBlank() && url.startsWith("https://", ignoreCase = true)) value = fetchPhoto(url)
    }
    val seed = demoPhoto(food)
    val shape = MaterialTheme.shapes.medium
    Surface(modifier.clip(shape), color = MaterialTheme.colorScheme.surfaceVariant, shape = shape) {
        when {
            bitmap != null -> Image(bitmap = checkNotNull(bitmap), contentDescription = null,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            seed != null -> Image(painterResource(seed), contentDescription = null,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.food_no_photo), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun RestaurantCover(modifier: Modifier = Modifier, name: String = "") {
    val photo = when {
        name.startsWith("Purple Table", true) -> R.drawable.food_photo_pizza
        name.startsWith("Urban Grill", true) -> R.drawable.food_photo_koobideh
        name.startsWith("Olive Kitchen", true) -> R.drawable.food_photo_salad
        name.startsWith("Saffron House", true) -> R.drawable.food_photo_chicken
        name.startsWith("Basil Bowl", true) -> R.drawable.food_photo_bowl
        name.startsWith("Night Bites", true) -> R.drawable.food_photo_falafel
        else -> R.drawable.food_photo_restaurant
    }
    Image(painterResource(photo), contentDescription = null,
        contentScale = ContentScale.Crop, modifier = modifier.clip(MaterialTheme.shapes.large))
}

@Composable
internal fun FoodStatusChip(available: Boolean, label: String) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(FoodSize.statusRadius),
        color = if (available) colors.primaryContainer else colors.errorContainer,
        contentColor = if (available) colors.onPrimaryContainer else colors.onErrorContainer) {
        Text(label, modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
            style = MaterialTheme.typography.labelMedium)
    }
}
