package id.web.ilham.tvlauncher

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.Bitmap
import android.graphics.Canvas
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class City(val name: String, val latitude: Double, val longitude: Double, val elevation: Double = 0.0)

data class Weather(val temperature: Int, val code: Int)

data class App(val packageName: String, val label: String, val intent: Intent, val image: ImageBitmap, val isBanner: Boolean)

class Prefs(context: Context) {
    private val store = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)

    var city: City
        get() = City(
            store.getString("city", "Kota Salatiga")!!,
            store.getString("lat", "-7.3305")!!.toDouble(),
            store.getString("lon", "110.5084")!!.toDouble(),
            store.getString("elevation", "600")!!.toDouble(),
        )
        set(value) = store.edit().putString("city", value.name)
            .putString("lat", value.latitude.toString()).putString("lon", value.longitude.toString())
            .putString("elevation", value.elevation.toString()).apply()

    var scene: Scene
        get() = Scene.entries.firstOrNull { it.name == store.getString("theme", null) } ?: Scene.HILLS
        set(value) = store.edit().putString("theme", value.name).apply()

    /** Off means the Home button is left to the box's original launcher. */
    var takeHome: Boolean
        get() = store.getBoolean("takeHome", true)
        set(value) = store.edit().putBoolean("takeHome", value).apply()

    var clock24: Boolean
        get() = store.getBoolean("clock24", true)
        set(value) = store.edit().putBoolean("clock24", value).apply()

    var subuhAngle: Int
        get() = store.getInt("subuh", 20)
        set(value) = store.edit().putInt("subuh", value).apply()

    var prayerOffsets: Map<Prayer, Int>
        get() = Prayer.entries.associateWith { store.getInt("offset_${it.name}", 0) }
        set(value) {
            val edit = store.edit()
            value.forEach { (prayer, minutes) -> edit.putInt("offset_${prayer.name}", minutes) }
            edit.apply()
        }

    var showPrayers: Boolean
        get() = store.getBoolean("showPrayers", true)
        set(value) = store.edit().putBoolean("showPrayers", value).apply()

    var showHijri: Boolean
        get() = store.getBoolean("showHijri", true)
        set(value) = store.edit().putBoolean("showHijri", value).apply()

    var showAyah: Boolean
        get() = store.getBoolean("showAyah", true)
        set(value) = store.edit().putBoolean("showAyah", value).apply()

    /** Favourite package names in dock order; null until first chosen. */
    var favourites: List<String>?
        get() = store.getString("favourites", null)?.split(',')?.filter { it.isNotEmpty() }
        set(value) = store.edit().putString("favourites", value?.joinToString(",")).apply()
}

object Apps {
    private val preferred = listOf(
        "io.gh.reisxd.tizentube.cobalt", "com.google.android.youtube.tv", "com.netflix.ninja", "com.vidio.android.tv",
        "com.amazon.amazonvideo.livingroom",
    )

    fun load(context: Context): List<App> {
        val manager = context.packageManager
        val found = LinkedHashMap<String, App>()
        for (category in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            val query = Intent(Intent.ACTION_MAIN).addCategory(category)
            for (info in manager.queryIntentActivities(query, 0)) {
                val name = info.activityInfo.packageName
                if (name == context.packageName || name in found) continue
                val banner = info.activityInfo.loadBanner(manager) ?: info.activityInfo.applicationInfo.loadBanner(manager)
                val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
                    .setClassName(name, info.activityInfo.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                found[name] = App(
                    name, info.loadLabel(manager).toString(), intent,
                    if (banner != null) banner.render(320, 180) else info.loadIcon(manager).render(96, 96),
                    banner != null,
                )
            }
        }
        return found.values.sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    fun defaultFavourites(apps: List<App>): List<String> {
        val installed = apps.map { it.packageName }.toSet()
        return (preferred.filter { it in installed } + apps.map { it.packageName }).distinct().take(5)
    }

    private fun Drawable.render(width: Int, height: Int): ImageBitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        setBounds(0, 0, width, height)
        draw(Canvas(bitmap))
        return bitmap.asImageBitmap()
    }
}

/** Open-Meteo: free, no key. Both calls block and return null when offline or on a bad answer. */
object OpenMeteo {
    fun weather(city: City): Weather? = runCatching {
        val current = get(
            "https://api.open-meteo.com/v1/forecast?latitude=${city.latitude}&longitude=${city.longitude}" +
                "&current=temperature_2m,weather_code",
        ).getJSONObject("current")
        Weather(Math.round(current.getDouble("temperature_2m")).toInt(), current.getInt("weather_code"))
    }.getOrNull()

    fun elevation(latitude: Double, longitude: Double): Double = runCatching {
        get("https://api.open-meteo.com/v1/elevation?latitude=$latitude&longitude=$longitude").getJSONArray("elevation").getDouble(0)
    }.getOrDefault(0.0)

    fun find(name: String): City? = runCatching {
        val first = get(
            "https://geocoding-api.open-meteo.com/v1/search?count=1&language=id&name=" + URLEncoder.encode(name, "UTF-8"),
        ).getJSONArray("results").getJSONObject(0)
        City(first.getString("name"), first.getDouble("latitude"), first.getDouble("longitude"), first.optDouble("elevation", 0.0))
    }.getOrNull()

    private fun get(address: String): JSONObject {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        return try {
            JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }
}
