package com.alfaazplus.sunnah.ui.utils.syarah

import android.content.Context
import com.alfaazplus.sunnah.api.ApiConfig
import com.alfaazplus.sunnah.api.models.ResourcesVersions
import com.alfaazplus.sunnah.ui.utils.getOtherDirectory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

@Serializable
data class SyarahLink(
    val id: Int = 0,
    val title: String = "",
    val url: String = "",
)

/**
 * Links a hadith to a MarkazSunnah syarah article.
 *
 * The bundled asset is the offline fallback. When online, [refresh] downloads a
 * versioned `syarah/links.json` from the resource host so new articles do not
 * require an app update.
 */
object SyarahLinkStore {
    private const val CACHE_FILE = "syarah_links.json"
    private const val PREFS_NAME = "syarah_links_meta"
    private const val KEY_VERSION = "version"

    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var links: Map<String, SyarahLink>? = null

    fun get(context: Context, hadithId: String): SyarahLink? {
        val current = links ?: synchronized(this) {
            links ?: load(context.applicationContext).also { links = it }
        }
        return current[hadithId]?.takeIf { it.url.isNotBlank() }
    }

    /**
     * Called on app start. A failed/offline check leaves the bundled/cached map
     * untouched, so reader links keep working without a connection.
     */
    suspend fun refresh(context: Context) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val localVersion = prefs.getInt(KEY_VERSION, 0)

        // Pick the highest version across the primary host and mirrors. A stale
        // primary manifest must not hide a newer mapping already on jsDelivr.
        var bestVersion = localVersion
        var bestLinks: Map<String, SyarahLink>? = null

        for (root in sourceRoots) {
            val manifestBody = fetchText(root + "inventory/versions/resources_versions.json")
                ?: continue
            val manifest = runCatching {
                json.decodeFromString<ResourcesVersions>(manifestBody)
            }.getOrNull() ?: continue
            if (manifest.syarah <= bestVersion) continue

            val linksBody = fetchText(root + "syarah/links.json") ?: continue
            val mapped = runCatching {
                json.decodeFromString<Map<String, SyarahLink>>(linksBody)
            }.getOrNull()?.filterValues { it.url.isNotBlank() }.orEmpty()
            if (mapped.isEmpty()) continue

            bestVersion = manifest.syarah
            bestLinks = mapped
        }

        val remoteLinks = bestLinks ?: return@withContext
        val remoteVersion = bestVersion
        val mapped = remoteLinks

        // Validate before replacing the cache.
        val encoded = json.encodeToString(mapped)
        val validated = runCatching {
            json.decodeFromString<Map<String, SyarahLink>>(encoded)
        }.getOrNull() ?: return@withContext

        runCatching {
            val target = cacheFile(appContext)
            target.parentFile?.mkdirs()
            val temp = File(target.parentFile, "$CACHE_FILE.tmp")
            temp.writeText(encoded)
            if (!temp.renameTo(target)) {
                target.writeText(encoded)
                temp.delete()
            }
        }.onSuccess {
            // The bundled map is curated; remote updates may add new links but
            // must not replace an existing bundled link with a weaker match.
            links = mergeBundled(appContext, validated)
            prefs.edit().putInt(KEY_VERSION, remoteVersion).apply()
        }
    }

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    private fun fetchText(url: String): String? = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "MarkazSunnah-Android")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            response.body?.string()
        }
    }.getOrNull()

    private val sourceRoots = listOf(
        ApiConfig.MARKAZ_RESOURCES_ROOT,
        "https://cdn.jsdelivr.net/gh/pimpithecat/markazsunnahapp@resources/",
        "https://raw.githubusercontent.com/pimpithecat/markazsunnahapp/resources/",
    )

    private fun load(context: Context): Map<String, SyarahLink> {
        val cached = runCatching {
            val file = cacheFile(context)
            if (file.isFile && file.length() > 0L) {
                json.decodeFromString<Map<String, SyarahLink>>(file.readText())
            } else {
                emptyMap()
            }
        }.getOrDefault(emptyMap())

        val bundled = loadBundled(context)
        if (cached.isEmpty()) return bundled

        val merged = bundled.toMutableMap()
        cached.forEach { (hadithId, link) ->
            if (!merged.containsKey(hadithId)) merged[hadithId] = link
        }
        return merged
    }

    private fun mergeBundled(
        context: Context,
        remote: Map<String, SyarahLink>,
    ): Map<String, SyarahLink> {
        val bundled = loadBundled(context)
        if (bundled.isEmpty()) return remote

        val merged = bundled.toMutableMap()
        remote.forEach { (hadithId, link) ->
            if (!merged.containsKey(hadithId)) merged[hadithId] = link
        }
        return merged
    }

    private fun loadBundled(context: Context): Map<String, SyarahLink> = runCatching {
        context.assets.open("syarah_links.json").bufferedReader().use { reader ->
            json.decodeFromString<Map<String, SyarahLink>>(reader.readText())
        }
    }.getOrDefault(emptyMap())

    private fun cacheFile(context: Context): File {
        val dir = getOtherDirectory() ?: context.filesDir
        return File(dir, CACHE_FILE)
    }
}
