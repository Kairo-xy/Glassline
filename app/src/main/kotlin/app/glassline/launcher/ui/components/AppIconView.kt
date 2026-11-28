package app.glassline.launcher.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.glassline.core.glass.LocalGlassConfig
import app.glassline.core.glass.toComposeShape
import app.glassline.core.model.IconMaskShape
import app.glassline.launcher.GlasslineApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object AppIconMemoryCache {
    private val cache = object : LruCache<String, ImageBitmap>(220) {}

    fun get(key: String): ImageBitmap? = cache.get(key)
    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }

    fun evictPackage(packageName: String) {
        val prefix = "$packageName/"
        val keys = cache.snapshot().keys.filter { it.startsWith(prefix) }
        keys.forEach { cache.remove(it) }
    }
}

@Composable
fun AppIconTile(
    packageName: String,
    className: String,
    label: String,
    iconPackPackage: String?,
    maskShape: IconMaskShape,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    badgeCount: Int = 0,
    dimmedForFocus: Boolean = false,
) {
    val context = LocalContext.current
    val iconPackManager = remember(context) {
        (context.applicationContext as GlasslineApplication).container.iconPackManager
    }
    val glass = LocalGlassConfig.current
    val cacheKey = "$packageName/$className|${iconPackPackage.orEmpty()}"

    var imageBitmap by remember(cacheKey) {
        mutableStateOf(AppIconMemoryCache.get(cacheKey))
    }

    LaunchedEffect(cacheKey) {
        if (imageBitmap == null) {
            val loaded = withContext(Dispatchers.IO) {
                val drawable = iconPackManager.loadAppIcon(packageName, className, iconPackPackage)
                drawable?.let {
                    val bmp: Bitmap = iconPackManager.drawableToBitmap(it, 144)
                    bmp.asImageBitmap()
                }
            }
            if (loaded != null) {
                AppIconMemoryCache.put(cacheKey, loaded)
                imageBitmap = loaded
            }
        }
    }

    val shape = remember(maskShape) { maskShape.toComposeShape() }
    val rimBrush = remember(glass) {
        Brush.linearGradient(
            colors = listOf(
                glass.specularTopLeft.copy(alpha = 0.40f),
                Color.Transparent,
                glass.specularBottomRight.copy(alpha = 0.25f),
            ),
        )
    }

    val semanticsLabel = if (badgeCount > 0) "$label, $badgeCount notifications" else label

    Box(
        modifier = modifier
            .size(size)
            .alpha(if (dimmedForFocus) 0.28f else 1f)
            .semantics { contentDescription = semanticsLabel },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(glass.surfaceBaseColor.copy(alpha = 0.14f))
                .border(0.6.dp, rimBrush, shape),
            contentAlignment = Alignment.Center,
        ) {
            val bmp = imageBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = label.take(1).uppercase(),
                    color = glass.contentPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        if (badgeCount > 0) {
            val badgeText = if (badgeCount > 99) "99+" else badgeCount.toString()
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
                    .clip(CircleShape)
                    .background(glass.accentColor)
                    .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeText,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = glass.onAccentColor,
                )
            }
        }
    }
}
