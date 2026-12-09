package com.alfaazplus.sunnah.ui.components.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.components.common.MarkazSegmentedTabs

enum class SearchResultTab(val type: Int) {
    Hadiths(0),
    Books(1),
    Scholars(2);

    companion object {
        fun fromType(type: Int): SearchResultTab {
            return entries.firstOrNull { it.type == type } ?: Hadiths
        }
    }
}

val SearchResultTabSaver: Saver<SearchResultTab, Any> = listSaver(
    save = { listOf(it.type) },
    restore = { SearchResultTab.fromType(it[0]) },
)

@Composable
fun SearchResultTabs(
    renderTabContent: @Composable (tab: SearchResultTab) -> Unit,
) {
    val currentTab = rememberSaveable(stateSaver = SearchResultTabSaver) { mutableStateOf(SearchResultTab.Hadiths) }

    val tabs = mapOf(
        SearchResultTab.Hadiths to R.string.hadiths,
        SearchResultTab.Books to R.string.books,
        SearchResultTab.Scholars to R.string.scholars,
    )

    val entries = tabs.entries.toList()
    Column {
        MarkazSegmentedTabs(
            items = entries.map { stringResource(it.value) },
            selectedIndex = entries.indexOfFirst { it.key == currentTab.value }.coerceAtLeast(0),
            onSelect = { currentTab.value = entries[it].key },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        renderTabContent(currentTab.value)
    }
}
