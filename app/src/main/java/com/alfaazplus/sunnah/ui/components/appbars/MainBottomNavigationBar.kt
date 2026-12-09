package com.alfaazplus.sunnah.ui.components.appbars

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alfaazplus.sunnah.ui.theme.LocalMarkazColors
import com.alfaazplus.sunnah.ui.theme.MarkazMetrics
import com.alfaazplus.sunnah.ui.utils.ThemeUtils
import com.alfaazplus.sunnah.ui.screens.main.mainScreens
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Compact bottom bar for the main tabs. Selecting an item scrolls the main pager and the
 * selected state follows the pager, so swiping and tapping stay in sync.
 */
@Composable
fun MainBottomNavigationBar(
    pagerState: PagerState,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val colors = LocalMarkazColors.current
    val isDarkTheme = ThemeUtils.observeDarkTheme()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // Keep a single pager animation so rapid taps replace each other instead of queueing.
    var pagerAnimationJob by remember { mutableStateOf<Job?>(null) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Padding first so the inset is added below the compact bar content,
                // instead of eating into the item height.
                .windowInsetsPadding(
                    WindowInsets.navigationBars.only(
                        WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                    )
                )
                .height(MarkazMetrics.bottomNavHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            mainScreens.forEachIndexed { index, screen ->
                NavigationBarItem(
                    modifier = Modifier.weight(1f),
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = if (isDarkTheme) colors.goldSoft else colors.brandSoft,
                        selectedIconColor = if (isDarkTheme) colors.goldBrand else colors.brandUi,
                        selectedTextColor = if (isDarkTheme) colors.goldBrand else colors.brandUi,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    icon = {
                        Icon(
                            painter = painterResource(id = screen.icon),
                            contentDescription = stringResource(screen.resourceId),
                            modifier = Modifier.size(24.dp),
                        )
                    },
                    label = null,
                    selected = pagerState.targetPage == index,
                    onClick = {
                        pagerAnimationJob?.cancel()
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        pagerAnimationJob = scope.launch {
                            pagerState.animateScrollToPage(index)
                        }
                    },
                )
            }
        }
    }
}
