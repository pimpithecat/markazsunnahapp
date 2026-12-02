package com.alfaazplus.sunnah.api

import androidx.compose.runtime.Composable
import com.alfaazplus.sunnah.ui.utils.preferences.AppPreferences

enum class ResourceDownloadProxy(val value: String) {
    MARKAZ("markaz"),
    ALFAAZ_PLUS("alfaazplus"),
    GITHUB("github"),
    JSDELIVR("jsdelivr");

    companion object {
        val DEFAULT = MARKAZ

        fun fromValue(value: String): ResourceDownloadProxy {
            return ResourceDownloadProxy.entries.firstOrNull { it.value == value } ?: MARKAZ
        }
    }
}

object DownloadSourceUtils {
    @Composable
    fun observeCurrentSourceName(): String {
        return getDownloadSourceName(AppPreferences.observeResourceDownloadProxy())
    }

    fun getDownloadSourceName(src: ResourceDownloadProxy): String {
        return when (src) {
            ResourceDownloadProxy.MARKAZ -> "resources.markazsunnah.com"
            ResourceDownloadProxy.ALFAAZ_PLUS -> "gh-proxy.alfaazplus.com"
            ResourceDownloadProxy.GITHUB -> "raw.githubusercontent.com"
            ResourceDownloadProxy.JSDELIVR -> "cdn.jsdelivr.net"
        }
    }

    fun getDownloadSourceRoot(): String {
        return when (AppPreferences.getResourceDownloadProxy()) {
            ResourceDownloadProxy.MARKAZ -> ApiConfig.MARKAZ_RESOURCES_ROOT
            ResourceDownloadProxy.ALFAAZ_PLUS -> ApiConfig.GH_PROXY_ROOT
            ResourceDownloadProxy.GITHUB -> ApiConfig.GH_RAW_ROOT
            ResourceDownloadProxy.JSDELIVR -> ApiConfig.JS_DELIVR_ROOT
        }
    }

    fun getDownloadSourceBaseUrl(): String {
        return when (AppPreferences.getResourceDownloadProxy()) {
            ResourceDownloadProxy.MARKAZ -> ApiConfig.MARKAZ_RESOURCES_ROOT
            ResourceDownloadProxy.ALFAAZ_PLUS -> ApiConfig.GH_PROXY_BASE_URL
            ResourceDownloadProxy.GITHUB -> ApiConfig.GH_RAW_BASE_URL
            ResourceDownloadProxy.JSDELIVR -> ApiConfig.JS_DELIVR_BASE_URL
        }
    }

    /**
     * Translation bundles live at a different path per host.
     */
    fun getTranslationUrl(translationId: String): String {
        return when (AppPreferences.getResourceDownloadProxy()) {
            ResourceDownloadProxy.MARKAZ ->
                "${ApiConfig.MARKAZ_TRANSLATIONS_BASE_URL}$translationId.pb.gz"

            ResourceDownloadProxy.ALFAAZ_PLUS ->
                "${ApiConfig.GH_PROXY_ROOT}AlfaazPlus/SunnahAppInventory/master/translations/$translationId.pb.gz"

            ResourceDownloadProxy.GITHUB ->
                "${ApiConfig.GH_RAW_ROOT}AlfaazPlus/SunnahAppInventory/master/translations/$translationId.pb.gz"

            ResourceDownloadProxy.JSDELIVR ->
                "${ApiConfig.JS_DELIVR_ROOT}AlfaazPlus/SunnahAppInventory@master/translations/$translationId.pb.gz"
        }
    }

    /**
     * Our own host is the primary source. The fork's resource branch mirrors the
     * same files and keeps downloads working while a new bundle has not been
     * pulled/cached on the host yet.
     */
    fun getTranslationUrls(translationId: String): List<String> {
        val primary = getTranslationUrl(translationId)
        if (AppPreferences.getResourceDownloadProxy() != ResourceDownloadProxy.MARKAZ) {
            return listOf(primary)
        }

        return listOf(
            primary,
            "https://cdn.jsdelivr.net/gh/pimpithecat/markazsunnahapp@resources/translations/$translationId.pb.gz",
            "https://raw.githubusercontent.com/pimpithecat/markazsunnahapp/resources/translations/$translationId.pb.gz",
        )
    }

    suspend fun setDownloadSource(downloadSrc: ResourceDownloadProxy) {
        AppPreferences.setResourceDownloadProxy(downloadSrc)
        resetDownloadSourceBaseUrl()
    }

    @JvmStatic
    fun resetDownloadSourceBaseUrl() {
        RetrofitInstance.githubProxyBaseUrl = getDownloadSourceBaseUrl()
        RetrofitInstance.githubLikeProxyBaseUrl = getDownloadSourceRoot()
        RetrofitInstance.resetGithubApi()
    }
}
