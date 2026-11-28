package app.glassline.core.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.os.Build
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class IconPackInfo(
    val packageName: String,
    val label: String,
)

class IconPackManager(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val packComponentMaps = ConcurrentHashMap<String, Map<String, String>>()

    fun getInstalledIconPacks(): List<IconPackInfo> {
        val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.teslacoilsw.launcher.THEME",
        )
        val seen = linkedMapOf<String, IconPackInfo>()
        for (action in actions) {
            val intent = Intent(action)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            for (info in resolved) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (!seen.containsKey(pkg)) {
                    seen[pkg] = IconPackInfo(
                        packageName = pkg,
                        label = info.loadLabel(packageManager).toString(),
                    )
                }
            }
        }
        return seen.values.sortedBy { it.label.lowercase() }
    }

    fun loadAppIcon(
        packageName: String,
        className: String,
        iconPackPackage: String?,
    ): Drawable? {
        if (!iconPackPackage.isNullOrBlank()) {
            loadFromIconPack(iconPackPackage, packageName, className)?.let { return it }
        }
        return runCatching {
            val component = android.content.ComponentName(packageName, className)
            packageManager.getActivityIcon(component)
        }.getOrElse {
            runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
        }
    }

    private fun loadFromIconPack(
        packPackage: String,
        targetPackage: String,
        targetClass: String,
    ): Drawable? {
        val packResources = runCatching {
            packageManager.getResourcesForApplication(packPackage)
        }.getOrNull() ?: return null

        val map = packComponentMaps.getOrPut(packPackage) {
            parseAppFilter(packResources, packPackage)
        }
        val key = "ComponentInfo{$targetPackage/$targetClass}"
        val drawableName = map[key] ?: return null
        val resId = packResources.getIdentifier(drawableName, "drawable", packPackage)
        if (resId == 0) return null
        return runCatching { packResources.getDrawable(resId, null) }.getOrNull()
    }

    private fun parseAppFilter(resources: Resources, packPackage: String): Map<String, String> {
        val result = HashMap<String, String>()
        val xmlResId = resources.getIdentifier("appfilter", "xml", packPackage)
        if (xmlResId != 0) {
            runCatching {
                val parser = resources.getXml(xmlResId)
                readAppFilterXml(parser, result)
            }
        } else {
            runCatching {
                resources.assets.open("appfilter.xml").use { stream ->
                    parseAppFilterStream(stream, result)
                }
            }
        }
        return result
    }

    private fun parseAppFilterStream(stream: InputStream, out: MutableMap<String, String>) {
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(stream, "UTF-8")
        readAppFilterXml(parser, out)
    }

    private fun readAppFilterXml(parser: XmlPullParser, out: MutableMap<String, String>) {
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                    out[component] = drawable
                }
            }
            event = parser.next()
        }
    }

    fun drawableToBitmap(drawable: Drawable, sizePx: Int = 144): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bitmap
    }

    companion object {
        fun buildMaskPath(size: Float, shapeName: String): Path {
            val path = Path()
            val rect = RectF(0f, 0f, size, size)
            when (shapeName) {
                "CIRCLE" -> path.addOval(rect, Path.Direction.CW)
                "ROUNDED_SQUARE" -> path.addRoundRect(rect, size * 0.24f, size * 0.24f, Path.Direction.CW)
                "TEARDROP" -> {
                    val r = size * 0.5f
                    val small = size * 0.14f
                    path.addRoundRect(
                        rect,
                        floatArrayOf(r, r, r, r, small, small, r, r),
                        Path.Direction.CW,
                    )
                }
                "HEXAGON" -> {
                    val cx = size / 2f
                    val cy = size / 2f
                    val radius = min(cx, cy) * 0.96f
                    for (i in 0 until 6) {
                        val angle = Math.toRadians((60 * i - 30).toDouble())
                        val x = cx + (radius * cos(angle)).toFloat()
                        val y = cy + (radius * sin(angle)).toFloat()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                }
                else -> {
                    // Squircle approximation
                    path.addRoundRect(rect, size * 0.32f, size * 0.32f, Path.Direction.CW)
                }
            }
            return path
        }
    }
}
