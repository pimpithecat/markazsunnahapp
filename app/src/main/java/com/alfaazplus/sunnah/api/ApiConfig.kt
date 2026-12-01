/*
 * Copyright (c) Faisal Khan (https://github.com/faisalcodes)
 * Created on 2/2/2023.
 * All rights reserved.
 */

package com.alfaazplus.sunnah.api

object ApiConfig {
    const val GH_PROXY_ROOT = "https://gh-proxy.alfaazplus.com/"
    const val JS_DELIVR_ROOT = "https://cdn.jsdelivr.net/gh/"
    const val GH_RAW_ROOT = "https://raw.githubusercontent.com/"
    const val GH_PROXY_BASE_URL = "${GH_PROXY_ROOT}AlfaazPlus/SunnahApp/master/"
    const val JS_DELIVR_BASE_URL = "${JS_DELIVR_ROOT}AlfaazPlus/SunnahApp@latest/"
    const val GH_RAW_BASE_URL = "${GH_RAW_ROOT}AlfaazPlus/SunnahApp/master/"
    const val GITHUB_REPOSITORY_URL = "https://github.com/pimpithecat/markazsunnahapp"
    const val GITHUB_ISSUES_BUG_REPORT_URL = "mailto:info@markazsunnah.com"
    const val GITHUB_ISSUES_HADITH_REPORT_URL = "mailto:info@markazsunnah.com"

    /**
     * Static resources (translation bundles, version manifests) hosted on the
     * `resources` branch of our own fork. Served by GitHub's raw CDN.
     */
    const val MARKAZ_RESOURCES_ROOT =
        "https://raw.githubusercontent.com/pimpithecat/markazsunnahapp/resources/"
    const val MARKAZ_TRANSLATIONS_BASE_URL = "${MARKAZ_RESOURCES_ROOT}translations/"

    const val ALFAAZPLUS_API_ROOT_URL = "https://api.alfaazplus.com"
}
