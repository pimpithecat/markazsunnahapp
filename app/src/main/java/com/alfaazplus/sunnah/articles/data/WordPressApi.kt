package com.alfaazplus.sunnah.articles.data

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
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
        @Query("_fields") fields: String = "id,source_url,alt_text",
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

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .callTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request()
            try {
                chain.proceed(
                    request.newBuilder()
                        .addHeader("Accept", "application/json")
                        .addHeader("User-Agent", "MarkazSunnah-Android")
                        .build()
                )
            } catch (e: Exception) {
                android.util.Log.e("WpArticle", "ERR ${request.url}", e)
                throw e
            }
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
}
