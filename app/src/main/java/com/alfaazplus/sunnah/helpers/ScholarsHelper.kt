package com.alfaazplus.sunnah.helpers

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.theme.LocalMarkazColors

object ScholarsHelper {
    @Composable
    fun getScholarRankName(rank: Int?): String? {
        return when (rank) {
            0 -> stringResource(R.string.scholar_rank_prophet)
            1 -> stringResource(R.string.scholar_rank_companion)
            2 -> stringResource(R.string.scholar_rank_follower)
            3 -> stringResource(R.string.scholar_rank_successor)
            4 -> stringResource(R.string.scholar_rank_3rd_century)
            5 -> stringResource(R.string.scholar_rank_4th_century)
            6 -> stringResource(R.string.scholar_rank_5th_century)
            else -> null
        }
    }

    @Composable
    fun getScholarRankColor(rank: Int?): Color {
        val markaz = LocalMarkazColors.current
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

        return when (rank) {
            0 -> markaz.brandUi
            1 -> if (isDark) markaz.goldBrand else markaz.goldInk
            2 -> markaz.accentUi
            3 -> markaz.success
            else -> markaz.disabledInk
        }
    }

    @Composable
    fun getInterestNames(interests: String?): String {
        val interestIds = interests
            ?.split(",")
            ?.map {
                it
                    .trim()
                    .toInt()
            } ?: return ""

        return interestIds
            .map { id ->
                when (id) {
                    1 -> stringResource(R.string.interest_tafsir)
                    2 -> stringResource(R.string.interest_qiraat)
                    3 -> stringResource(R.string.interest_hadith)
                    4 -> stringResource(R.string.interest_narrator)
                    5 -> stringResource(R.string.interest_fiqh)
                    6 -> stringResource(R.string.interest_aqeedah)
                    7 -> stringResource(R.string.interest_history)
                    8 -> stringResource(R.string.interest_seerah)
                    9 -> stringResource(R.string.interest_theology)
                    10 -> stringResource(R.string.interest_medicine)
                    11 -> stringResource(R.string.interest_science)
                    14 -> stringResource(R.string.interest_art_poetry)
                    16 -> stringResource(R.string.interest_commander)
                    17 -> stringResource(R.string.interest_khalifah)
                    18 -> stringResource(R.string.interest_governor)
                    19 -> stringResource(R.string.interest_qadhi)
                    20 -> stringResource(R.string.interest_reformer)
                    21 -> stringResource(R.string.interest_thinker)
                    22 -> stringResource(R.string.interest_linguistic)
                    else -> ""
                }
            }
            .filter { it.isNotEmpty() }
            .joinToString(", ")
    }
}
