package id.web.ilham.tvlauncher

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.util.Locale

data class Ayah(val reference: String, val surah: String, val arabic: String, val translation: String)

/**
 * A short verse for each day. Only verse numbers are kept here: the text comes unchanged from api.alquran.cloud
 * (Uthmani script; Indonesian Ministry of Religious Affairs or Saheeh International translation).
 */
object Ayahs {
    private val references = listOf(
        "2:152", "2:153", "2:186", "3:139", "3:173", "8:46", "9:40", "11:115", "12:87", "13:11",
        "13:28", "14:7", "16:97", "16:128", "17:23", "20:114", "21:87", "25:74", "29:45", "29:69",
        "31:17", "39:10", "39:53", "40:60", "41:34", "47:7", "49:10", "49:13", "50:16", "51:56",
        "55:60", "57:4", "64:11", "65:3", "93:5", "94:5", "94:6", "99:7",
    )

    fun reference(date: LocalDate): String = references[date.toEpochDay().mod(references.size.toLong()).toInt()]

    private fun edition() = if (Locale.getDefault().language in setOf("in", "id")) "id.indonesian" else "en.sahih"

    /** Blocks. Returns the stored copy when there is one, and null when offline without it. */
    fun load(context: Context, date: LocalDate): Ayah? {
        val reference = reference(date)
        val key = "$reference/${edition()}"
        val store = context.getSharedPreferences("ayah", Context.MODE_PRIVATE)
        store.getString(key, null)?.let { saved -> parse(reference, saved)?.let { return it } }
        return runCatching {
            val connection = URL("https://api.alquran.cloud/v1/ayah/$reference/editions/quran-uthmani,${edition()}")
                .openConnection() as HttpURLConnection
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            val body = try {
                connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                connection.disconnect()
            }
            parse(reference, body)?.also { store.edit().putString(key, body).apply() }
        }.getOrNull()
    }

    private fun parse(reference: String, body: String): Ayah? = runCatching {
        val data = JSONObject(body).getJSONArray("data")
        val arabic = data.getJSONObject(0)
        Ayah(
            reference,
            arabic.getJSONObject("surah").getString("englishName"),
            arabic.getString("text").removePrefix("\uFEFF"),
            data.getJSONObject(1).getString("text"),
        )
    }.getOrNull()
}
