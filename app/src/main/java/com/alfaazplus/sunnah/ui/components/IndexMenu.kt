package com.alfaazplus.sunnah.ui.components

import com.alfaazplus.sunnah.ui.theme.MarkazShapes

import android.annotation.SuppressLint
import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.LocalNavHostController
import com.alfaazplus.sunnah.ui.components.dialogs.SimpleTooltip
import com.alfaazplus.sunnah.ui.helpers.NavigationHelper
import com.alfaazplus.sunnah.ui.theme.alpha
import com.alfaazplus.sunnah.ui.utils.extension.verticalFadingEdge
import com.alfaazplus.sunnah.ui.utils.keys.Routes
import com.alfaazplus.sunnah.widget.WidgetPinHelper

private data class IndexMenuItemGroup(
    val items: List<IndexMenuItem>,
)

data class IndexMenuItem(
    @param:DrawableRes
    val icon: Int,
    @param:StringRes
    val title: Int,

    val iconTint: Color? = null,
    val textColor: Color? = null,
    val onClick: (ctx: Context) -> Unit,
)

@Composable
private fun getItems(extraItems: List<IndexMenuItem> = emptyList()): List<IndexMenuItemGroup> {
    val navController = LocalNavHostController.current

    val groups = mutableListOf<IndexMenuItemGroup>()

    if (extraItems.isNotEmpty()) {
        groups += IndexMenuItemGroup(extraItems)
    }

    groups += IndexMenuItemGroup(
        listOf(
            IndexMenuItem(
                R.drawable.ic_widget, R.string.widget_home_screen,
                onClick = { WidgetPinHelper.pinOrGuide(it) },
            ),
        )
    )

    groups += listOf(
        IndexMenuItemGroup(
            listOf(
                IndexMenuItem(
                    R.drawable.ic_settings, R.string.settings,
                    onClick = {
                        navController.navigate(route = Routes.SETTINGS.arg(false))
                    },
                ),
            )
        ),
        IndexMenuItemGroup(
            listOf(
                IndexMenuItem(
                    R.drawable.ic_info, R.string.about_us,
                    onClick = {
                        navController.navigate(route = Routes.ABOUT_US)
                    },
                ),
                IndexMenuItem(
                    R.drawable.ic_star, R.string.rate_app,
                    onClick = {
                        NavigationHelper.openPlayStoreListing(it)
                    },
                ),
                IndexMenuItem(
                    R.drawable.ic_share, R.string.share_app,
                    onClick = {
                        NavigationHelper.shareApp(it)
                    },
                ),
                IndexMenuItem(
                    R.drawable.logo_wahdahapp, R.string.install_quranapp, iconTint = colorScheme.onSurface,
                    onClick = {
                        NavigationHelper.openWahdahAppPlayStoreListing(it)
                    },
                ),
                IndexMenuItem(
                    R.drawable.ic_donate, R.string.donate, iconTint = colorScheme.onSurface,
                    onClick = {
                        NavigationHelper.openDonationPage(it)
                    },
                ),
            )
        ),
    )

    return groups.toList()
}

@SuppressLint("ConfigurationScreenWidthHeight")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IndexMenuButton(extraItems: List<IndexMenuItem> = emptyList()) {
    var showMenu by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(true)

    val config = LocalConfiguration.current
    val sheetMaxWidth = config.screenWidthDp.dp * .95f
    val sheetWidthDiff = (config.screenWidthDp.dp - sheetMaxWidth) / 2

    SimpleTooltip(text = stringResource(R.string.menu)) {
        IconButton(
            modifier = Modifier.size(40.dp),
            onClick = {
                showMenu = true
            },
        ) {
            Icon(
                painter = painterResource(
                    R.drawable.ic_hamburger
                ),
                contentDescription = stringResource(R.string.menu),
                tint = androidx.compose.material3.LocalContentColor.current,
            )
        }
    }


    if (!showMenu) return

    ModalBottomSheet(
        modifier = Modifier.padding(
            bottom = sheetWidthDiff
        ),
        onDismissRequest = {
            showMenu = false
        },
        sheetState = sheetState,
        containerColor = Color.Transparent,
        contentColor = colorScheme.onSurface,
        shape = shapes.large,
        scrimColor = colorScheme.scrim.copy(alpha = 0.5f),
        dragHandle = null,
        sheetMaxWidth = minOf(sheetMaxWidth, BottomSheetDefaults.SheetMaxWidth),
        contentWindowInsets = {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical)
        },
    ) {
        IndexMenuContent(extraItems = extraItems) {
            showMenu = false
        }
    }
}


@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun IndexMenuContent(
    extraItems: List<IndexMenuItem> = emptyList(),
    onClose: () -> Unit,
) {
    val config = LocalConfiguration.current

    val maxMenuHeight = config.screenHeightDp.dp * 0.8f
    val scrollState = rememberScrollState()
    val items = getItems(extraItems)

    Column(
        modifier = Modifier
            .heightIn(max = maxMenuHeight)
            .background(colorScheme.surface, MarkazShapes.medium)
            .border(
                1.dp, colorScheme.outlineVariant.alpha(0.5f), shape = MarkazShapes.medium
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_hamburger), contentDescription = null, modifier = Modifier.size(25.dp)
            )

            Text(
                text = stringResource(id = R.string.menu),
                modifier = Modifier
                    .padding(horizontal = 15.dp)
                    .weight(1f),
                style = typography.titleLarge,
            )

            IconButton(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape), onClick = onClose
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_x),
                    contentDescription = stringResource(id = R.string.close),
                )
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = colorScheme.outlineVariant,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .verticalFadingEdge(scrollState, color = colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(scrollState)
                    .padding(top = 12.dp, bottom = 20.dp)
            ) {
                items.forEachIndexed { groupIndex, group ->
                    group.items.forEachIndexed { _, item ->
                        IndexMenuItemRow(item, onClose)
                    }

                    if (groupIndex < items.lastIndex) {
                        HorizontalDivider(
                            thickness = 1.dp, color = colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IndexMenuItemRow(
    item: IndexMenuItem,
    onClose: () -> Unit,
) {
    val context = LocalContext.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = {
                item.onClick(context)
                onClose()
            })
            .padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = item.icon),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = item.iconTint ?: LocalContentColor.current
        )

        Spacer(modifier = Modifier.width(17.dp))

        Text(
            text = stringResource(id = item.title), color = item.textColor ?: colorScheme.onSurface, fontWeight = FontWeight.Medium, maxLines = 1
        )
    }
}
