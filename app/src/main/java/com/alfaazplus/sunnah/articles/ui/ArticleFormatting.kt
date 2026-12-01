package com.alfaazplus.sunnah.articles.ui

import java.text.SimpleDateFormat
import java.util.Locale

private val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
private val outputFormat = SimpleDateFormat("d MMM yyyy", Locale("id", "ID"))

fun formatArticleDate(raw: String): String {
    if (raw.isBlank()) return ""

    return runCatching {
        inputFormat.parse(raw)?.let { outputFormat.format(it) } ?: raw
    }.getOrDefault(raw)
}
