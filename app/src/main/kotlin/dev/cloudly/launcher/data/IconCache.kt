package dev.cloudly.launcher.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.drawable.DrawableCompat
import dev.cloudly.launcher.settings.IconShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class IconCache(maxBytes: Int = 8 * 1024 * 1024) {
    private val cache = object : LruCache<String, Bitmap>(maxBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private fun cacheKey(key: String, sizePx: Int, iconPack: String?): String =
        "$key@$sizePx@${iconPack.orEmpty()}"

    fun get(key: String, sizePx: Int, iconPack: String? = null): Bitmap? =
        cache.get(cacheKey(key, sizePx, iconPack))

    fun put(key: String, sizePx: Int, bitmap: Bitmap, iconPack: String? = null) {
        cache.put(cacheKey(key, sizePx, iconPack), bitmap)
    }

    fun clear() {
        cache.evictAll()
    }

    fun trimToHalf() {
        cache.trimToSize(cache.maxSize() / 2)
    }
}

fun Drawable.renderToBitmap(sizePx: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val copy = constantState?.newDrawable() ?: this
    copy.setBounds(0, 0, sizePx, sizePx)
    copy.draw(canvas)
    return bitmap
}

private fun renderThemedIcon(
    monochrome: Drawable,
    sizePx: Int,
    shape: IconShape,
    containerArgb: Int,
    tintArgb: Int,
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val side = sizePx.toFloat()
    val path = Path().apply {
        when (shape) {
            IconShape.CIRCLE -> addCircle(side / 2f, side / 2f, side / 2f, Path.Direction.CW)
            IconShape.SQUIRCLE -> {
                val radius = side * 0.32f
                addRoundRect(RectF(0f, 0f, side, side), radius, radius, Path.Direction.CW)
            }
            IconShape.ORIGINAL -> {
                val radius = side * 0.2f
                addRoundRect(RectF(0f, 0f, side, side), radius, radius, Path.Direction.CW)
            }
        }
    }
    canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = containerArgb })
    canvas.save()
    canvas.clipPath(path)
    val inset = side * 0.22f
    val available = side - inset * 2f
    val half = available * 1.06f / 2f
    val center = side / 2f
    monochrome.setBounds(
        (center - half).roundToInt(),
        (center - half).roundToInt(),
        (center + half).roundToInt(),
        (center + half).roundToInt(),
    )
    DrawableCompat.setTint(monochrome, tintArgb)
    monochrome.draw(canvas)
    canvas.restore()
    return bitmap
}

private fun renderEntryIcon(
    drawable: Drawable,
    sizePx: Int,
    themedIcons: Boolean,
    iconShape: IconShape,
    containerArgb: Int,
    tintArgb: Int,
): Bitmap {
    if (themedIcons && Build.VERSION.SDK_INT >= 33 && drawable is AdaptiveIconDrawable) {
        val monochrome = drawable.monochrome
        if (monochrome != null) {
            return renderThemedIcon(monochrome, sizePx, iconShape, containerArgb, tintArgb)
        }
    }
    return drawable.renderToBitmap(sizePx)
}

@Composable
fun AppIcon(
    entry: AppEntry,
    repository: AppRepository,
    iconCache: IconCache,
    size: Dp,
    modifier: Modifier = Modifier,
    iconPack: String? = null,
    themedIcons: Boolean = false,
    iconShape: IconShape = IconShape.CIRCLE,
) {
    val sizePx = with(LocalDensity.current) { size.roundToPx() }
    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val tintColor = MaterialTheme.colorScheme.primary
    val variant = remember(iconPack, themedIcons, containerColor, tintColor, iconShape) {
        buildString {
            append(iconPack.orEmpty())
            if (themedIcons) {
                append("@themed:")
                append(containerColor.value)
                append(':')
                append(tintColor.value)
                append(':')
                append(iconShape.name)
            }
        }
    }
    val cached = remember(entry.key, sizePx, variant) {
        iconCache.get(entry.key, sizePx, variant)
    }
    val bitmap by produceState(
        initialValue = cached,
        entry.key,
        sizePx,
        variant,
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                iconCache.get(entry.key, sizePx, variant) ?: run {
                    val drawable = repository.loadIcon(entry, iconPack) ?: return@run null
                    val rendered = renderEntryIcon(
                        drawable = drawable,
                        sizePx = sizePx,
                        themedIcons = themedIcons,
                        iconShape = iconShape,
                        containerArgb = containerColor.toArgb(),
                        tintArgb = tintColor.toArgb(),
                    )
                    iconCache.put(entry.key, sizePx, rendered, variant)
                    rendered
                }
            }
        }
    }
    val current = bitmap
    if (current != null) {
        Image(
            bitmap = current.asImageBitmap(),
            contentDescription = entry.label,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size),
        )
    } else {
        Box(modifier.size(size).clip(CircleShape).background(Color.Transparent))
    }
}
