package com.alfaazplus.sunnah.ui.components.reader.dialogs

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.db.entities.scholars.Scholar
import com.alfaazplus.sunnah.helpers.ScholarsHelper
import com.alfaazplus.sunnah.ui.components.dialogs.BottomSheet
import com.alfaazplus.sunnah.ui.screens.ScholarInfoContent
import com.alfaazplus.sunnah.ui.theme.alpha
import com.alfaazplus.sunnah.ui.viewModels.NarratorsViewModel


@Composable
fun NarratorsChainSheet(
    hadithId: String?,
    onClose: () -> Unit,
) {
    var selectedScholarId by rememberSaveable(hadithId) { mutableStateOf<Int?>(null) }

    BottomSheet(
        isOpen = hadithId != null,
        onDismiss = onClose,
        title = stringResource(
            if (selectedScholarId != null) R.string.scholar_info else R.string.narrators_chain
        ),
        dismissOnBackPress = false,
    ) {
        if (hadithId != null) {
            // The scholar view lives inside the sheet instead of a separate
            // destination, so back returns straight to the narrator chain.
            BackHandler {
                if (selectedScholarId != null) {
                    selectedScholarId = null
                } else {
                    onClose()
                }
            }

            val scholarId = selectedScholarId
            if (scholarId != null) {
                TextButton(
                    onClick = { selectedScholarId = null },
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_left),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(stringResource(R.string.narrators_chain))
                }

                SelectionContainer(modifier = Modifier.weight(1f)) {
                    ScholarInfoContent(
                        scholarId = scholarId,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            } else {
                Content(
                    hadithId = hadithId,
                    onNarratorClick = { selectedScholarId = it },
                )
            }
        }
    }
}

@Composable
private fun Content(
    hadithId: String,
    onNarratorClick: (Int) -> Unit,
    vm: NarratorsViewModel = hiltViewModel(),
) {
    LaunchedEffect(hadithId) {
        if (hadithId.isNotBlank()) {
            vm.setHadithId(hadithId)
        }
    }

    val narrators by vm.narrators.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        if (narrators.isEmpty()) {
            Text(
                text = stringResource(R.string.no_results_found),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(24.dp),
            )
        } else {
            NarratorsList(narrators, onNarratorClick)
        }
    }
}


@Composable
private fun NarratorsList(
    narrators: List<Scholar>,
    onNarratorClick: (Int) -> Unit,
) {
    val totalNarrators = narrators.size

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 50.dp,
            bottom = 50.dp,
        ),
    ) {
        items(
            count = narrators.size,
            key = { "${narrators[it].id}_idx_$it" },
        ) { i ->
            NarratorCard(narrators[i], onNarratorClick)

            if (i < totalNarrators - 1) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_top),
                    contentDescription = null,
                    modifier = Modifier
                        .rotate(180f)
                        .padding(vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun NarratorCard(
    narrator: Scholar,
    onNarratorClick: (Int) -> Unit,
) {
    val rankColor = ScholarsHelper.getScholarRankColor(narrator.rank)

    Card(
        colors = CardDefaults.outlinedCardColors(
            containerColor = rankColor.alpha(0.15f),

            ),
        border = BorderStroke(
            color = rankColor.alpha(0.5f), width = 1.dp
        ),
        onClick = { onNarratorClick(narrator.id) },
    ) {
        Column(
            modifier = Modifier.padding(vertical = 15.dp, horizontal = 25.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = "${narrator.shortName}\n${narrator.arabic}",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                modifier = Modifier.alpha(0.8f),
                text = ScholarsHelper.getScholarRankName(narrator.rank) ?: "",
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
