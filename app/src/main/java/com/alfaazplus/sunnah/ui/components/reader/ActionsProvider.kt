package com.alfaazplus.sunnah.ui.components.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.alfaazplus.sunnah.Logger
import com.alfaazplus.sunnah.helpers.HadithGradeText
import com.alfaazplus.sunnah.ui.LocalNavHostController
import com.alfaazplus.sunnah.ui.components.NoQuranAppAlert
import com.alfaazplus.sunnah.ui.components.library.BookmarkViewerData
import com.alfaazplus.sunnah.ui.components.library.BookmarkViewerSheet
import com.alfaazplus.sunnah.ui.components.library.AddToCollectionSheet
import com.alfaazplus.sunnah.ui.components.reader.dialogs.HadithGradeInfoSheet
import com.alfaazplus.sunnah.ui.components.reader.dialogs.HadithReferenceSheet
import com.alfaazplus.sunnah.ui.components.reader.dialogs.NarratorsChainSheet
import com.alfaazplus.sunnah.ui.components.reader.dialogs.QuickReference
import com.alfaazplus.sunnah.ui.components.reader.dialogs.QuickReferenceData
import com.alfaazplus.sunnah.ui.helpers.NavigationHelper
import com.alfaazplus.sunnah.ui.models.QuranReference
import com.alfaazplus.sunnah.ui.safeNavigate
import com.alfaazplus.sunnah.ui.utils.keys.Routes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class HadithActions(
    val onHadithOption: (hadithId: String) -> Unit,
    val onAddToCollectionRequest: (hadithId: String) -> Unit,
    val onBookmarkViewerRequest: (BookmarkViewerData) -> Unit,
    val onNumberReferenceRequest: (hadithId: String) -> Unit,
    val onQuickReferenceRequest: (hadithId: String) -> Unit,
    val onQuranReferenceRequest: (QuranReference) -> Unit,
    val showGradeInfo: (gradeText: HadithGradeText) -> Unit,
    val showNarratorsChain: (hadithId: String) -> Unit,
)

val LocalHadithActions = staticCompositionLocalOf<HadithActions> {
    error("LocalHadithActions not provided")
}

@Composable
fun ActionsProvider(
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val navController = LocalNavHostController.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var showNoQuranAppBottomSheet by rememberSaveable { mutableStateOf(false) }
    var activeNumberReferenceHadithId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeHadithMenuId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeGradeInfo by rememberSaveable { mutableStateOf<HadithGradeText?>(null) }
    var activeNarratorsChainHadithId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingNarratorsChainHadithId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeQuickReference by remember { mutableStateOf<QuickReferenceData?>(null) }
    var addToCollectionRequest by remember { mutableStateOf<String?>(null) }
    var bookmarkViewerData by remember { mutableStateOf<BookmarkViewerData?>(null) }

    // Returning from a scholar page should bring the narrator chain back, but the
    // tap that started the back gesture can land on a narrator card as the sheet
    // reappears. Reopen it only after the gesture has finished.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val pending = pendingNarratorsChainHadithId
                if (pending != null) {
                    pendingNarratorsChainHadithId = null
                    scope.launch {
                        delay(400)
                        activeNarratorsChainHadithId = pending
                    }
                }
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    CompositionLocalProvider(
        LocalHadithActions provides HadithActions(
            onHadithOption = {
                activeHadithMenuId = it
            },
            onAddToCollectionRequest = {
                addToCollectionRequest = it
            },
            onBookmarkViewerRequest = {
                bookmarkViewerData = it
            },
            onNumberReferenceRequest = {
                activeNumberReferenceHadithId = it
            },
            onQuickReferenceRequest = { id ->
                activeQuickReference = QuickReferenceData(hadithIds = listOf(id))
            },
            onQuranReferenceRequest = { reference ->
                try {
                    NavigationHelper.openQuranReference(context, reference)
                } catch (e: Exception) {
                    Logger.e(e)
                    showNoQuranAppBottomSheet = true
                }
            },
            showGradeInfo = {
                activeGradeInfo = it
            },
            showNarratorsChain = {
                activeNarratorsChainHadithId = it
            },
        )
    ) {
        content()

        HadithReferenceSheet(activeNumberReferenceHadithId) {
            activeNumberReferenceHadithId = null
        }

        HadithGradeInfoSheet(activeGradeInfo) {
            activeGradeInfo = null
        }

        NarratorsChainSheet(
            hadithId = activeNarratorsChainHadithId,
            onClose = {
                activeNarratorsChainHadithId = null
            },
            onNarratorClick = { scholarId ->
                // Close the sheet before navigating. Leaving it open behind the
                // scholar page made the back gesture get consumed by the sheet.
                pendingNarratorsChainHadithId = activeNarratorsChainHadithId
                activeNarratorsChainHadithId = null
                navController.safeNavigate(Routes.SCHOLAR_INFO.arg(scholarId))
            },
        )

        HadithMenu(
            hadithId = activeHadithMenuId,
            onClose = {
                activeHadithMenuId = null
            },
        )

    }

    NoQuranAppAlert(showNoQuranAppBottomSheet) {
        showNoQuranAppBottomSheet = false
    }

    QuickReference(activeQuickReference) {
        activeQuickReference = null
    }

    BookmarkViewerSheet(bookmarkViewerData) {
        bookmarkViewerData = null
    }

    AddToCollectionSheet(addToCollectionRequest) {
        addToCollectionRequest = null
    }
}
