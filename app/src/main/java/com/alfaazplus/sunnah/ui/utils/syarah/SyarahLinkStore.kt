package com.alfaazplus.sunnah.ui.utils.syarah

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class SyarahLink(
    val title: String = "",
    val url: String = "",
)

/**
 * Links a hadith to a MarkazSunnah syarah article. The map is generated from
 * the MarkazSunnah article database and bundled as an asset, so the reader can
 * show the link without a network lookup.
 */
object SyarahLinkStore {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var links: Map<String, SyarahLink>? = null

    fun get(context: Context, hadithId: String): SyarahLink? {
        val current = links ?: synchronized(this) {
            links ?: load(context.applicationContext).also { links = it }
        }
        return current[hadithId]?.takeIf { it.url.isNotBlank() }
    }

    private fun load(context: Context): Map<String, SyarahLink> = runCatching {
        context.assets.open("syarah_links.json").bufferedReader().use { reader ->
            json.decodeFromString<Map<String, SyarahLink>>(reader.readText())
        }
    }.getOrDefault(emptyMap())
}
