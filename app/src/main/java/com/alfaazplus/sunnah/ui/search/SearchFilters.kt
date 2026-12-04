package com.alfaazplus.sunnah.ui.search

enum class SearchMatchingStrategy(val value: String) {
    ANY_WORD("any"),
    ALL_WORDS("all"),
    EXACT_PHRASE("exact");

    companion object {
        fun fromValue(value: String?): SearchMatchingStrategy {
            return entries.find { it.value == value } ?: ALL_WORDS
        }
    }
}

data class SearchFilters(
    val selectedCollections: Set<String>? = null,
    val matchingStrategy: SearchMatchingStrategy = SearchMatchingStrategy.ALL_WORDS,
) {
    val isEmpty: Boolean
        get() = selectedCollections.isNullOrEmpty() && matchingStrategy == SearchMatchingStrategy.ALL_WORDS

    val isValid: Boolean
        get() = selectedCollections == null || selectedCollections.isNotEmpty()
}
