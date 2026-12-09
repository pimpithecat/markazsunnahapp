package com.alfaazplus.sunnah.articles.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WpRendered(
    val rendered: String = "",
)

@Serializable
data class WpPostDto(
    val id: Int = 0,
    val date: String = "",
    val link: String = "",
    val title: WpRendered = WpRendered(),
    val excerpt: WpRendered = WpRendered(),
    val content: WpRendered? = null,
    val author: Int = 0,
    @SerialName("featured_media") val featuredMedia: Int = 0,
    val categories: List<Int> = emptyList(),
    @SerialName("_embedded") val embedded: WpEmbeddedDto? = null,
    @SerialName("yoast_head_json") val yoastHeadJson: WpYoastHeadJsonDto? = null,
)

@Serializable
data class WpYoastHeadJsonDto(
    @SerialName("og_image") val ogImage: List<WpOgImageDto> = emptyList(),
)

@Serializable
data class WpOgImageDto(
    val url: String = "",
)

@Serializable
data class WpEmbeddedDto(
    val author: List<WpAuthorDto> = emptyList(),
    @SerialName("wp:featuredmedia") val featuredMedia: List<WpMediaDto?> = emptyList(),
    @SerialName("wp:term") val terms: List<List<WpTermDto>> = emptyList(),
)

@Serializable
data class WpMediaDto(
    val id: Int = 0,
    @SerialName("source_url") val sourceUrl: String = "",
    @SerialName("alt_text") val altText: String = "",
    @SerialName("media_details") val mediaDetails: WpMediaDetailsDto? = null,
)

@Serializable
data class WpMediaDetailsDto(
    val sizes: Map<String, WpMediaSizeDto> = emptyMap(),
)

@Serializable
data class WpMediaSizeDto(
    @SerialName("source_url") val sourceUrl: String = "",
)

@Serializable
data class WpAuthorDto(
    val id: Int = 0,
    val name: String = "",
)

@Serializable
data class WpTermDto(
    val id: Int = 0,
    val name: String = "",
    val taxonomy: String = "",
)

@Serializable
data class WpCategoryDto(
    val id: Int = 0,
    val name: String = "",
    val parent: Int = 0,
    val count: Int = 0,
)

@Serializable
data class ArticleSummary(
    val id: Int,
    val title: String,
    val excerpt: String,
    val date: String,
    val imageUrl: String?,
    val categories: List<String>,
    val authorName: String? = null,
)

data class ArticleDetail(
    val id: Int,
    val title: String,
    val html: String,
    val date: String,
    val link: String,
    val imageUrl: String?,
    val authorName: String?,
    val categories: List<String>,
    val videoId: String? = null,
)

data class ArticlesPage(
    val articles: List<ArticleSummary>,
    val totalPages: Int,
)
