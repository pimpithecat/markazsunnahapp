package com.alfaazplus.sunnah.articles.data

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface WordPressApi {
    @GET("posts")
    suspend fun getPosts(
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
        @Query("search") search: String? = null,
        @Query("categories") categories: String? = null,
        @Query("orderby") orderBy: String? = null,
        @Query("_fields") fields: String = LIST_FIELDS,
    ): Response<List<WpPostDto>>

    @GET("posts/{id}")
    suspend fun getPost(
        @Path("id") id: Int,
        @Query("_embed") embed: Int = 1,
    ): Response<WpPostDto>

    @GET("media")
    suspend fun getMedia(
        @Query("include") include: String,
        @Query("per_page") perPage: Int = 100,
        @Query("_fields") fields: String = "id,source_url,alt_text,media_details",
    ): Response<List<WpMediaDto>>

    @GET("categories")
    suspend fun getCategories(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 100,
        @Query("orderby") orderBy: String = "count",
        @Query("order") order: String = "desc",
        @Query("_fields") fields: String = "id,name,parent,count",
    ): Response<List<WpCategoryDto>>

    companion object {
        const val LIST_FIELDS = "id,date,link,title,excerpt,author,featured_media,categories"
    }
}

object WordPressApiClient {
    private const val BASE_URL = "https://markazsunnah.com/wp-json/wp/v2/"

    @Volatile
    private var cacheDir: java.io.File? = null

    fun init(context: android.content.Context) {
        if (cacheDir == null) {
            cacheDir = java.io.File(context.applicationContext.cacheDir, "wp_http")
        }
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    private val client = OkHttpClient.Builder()
        // Some mobile networks/emulators stall on HTTP/2 header frames from
        // markazsunnah.com; HTTP/1.1 is reliable and fast enough here.
        .protocols(listOf(Protocol.HTTP_1_1))
        .retryOnConnectionFailure(true)
        .cache(cacheDir?.let { okhttp3.Cache(it, 20L * 1024 * 1024) })
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
        .callTimeout(45, java.util.concurrent.TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request()
            val builder = request.newBuilder()

            // Page HTML requests set their own headers; do not duplicate them.
            if (request.header("Accept") == null) {
                builder.addHeader("Accept", "application/json")
            }
            if (request.header("User-Agent") == null) {
                builder.addHeader("User-Agent", "MarkazSunnah-Android")
            }

            val finalRequest = builder.build()
            var lastError: java.io.IOException? = null
            for (attempt in 1..3) {
                try {
                    return@addInterceptor chain.proceed(finalRequest)
                } catch (e: java.io.IOException) {
                    lastError = e
                    if (attempt == 3 || finalRequest.method != "GET") {
                        android.util.Log.e("WpArticle", "ERR ${request.url}", e)
                        throw e
                    }
                    Thread.sleep(250L * attempt)
                }
            }
            throw lastError ?: java.io.IOException("Request failed")
        }
        .build()

    val api: WordPressApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(WordPressApi::class.java)
    }

    /**
     * Downloads a rendered WordPress page (not the REST JSON) so page-builder
     * only content, such as the YouTube iframe of video posts, can be inspected.
     */
    suspend fun fetchPageHtml(url: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "text/html,application/xhtml+xml")
                .header("User-Agent", PAGE_USER_AGENT)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                response.body?.string()
            }
        }.getOrNull()
    }

    private const val PAGE_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36 MarkazSunnah-Android"
}
