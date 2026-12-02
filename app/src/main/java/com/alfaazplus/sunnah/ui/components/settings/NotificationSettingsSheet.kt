package com.alfaazplus.sunnah.ui.components.settings

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.components.dialogs.AlertDialog
import com.alfaazplus.sunnah.ui.components.dialogs.AlertDialogAction
import com.alfaazplus.sunnah.ui.components.dialogs.AlertDialogActionStyle
import com.alfaazplus.sunnah.ui.components.dialogs.BottomSheet
import com.alfaazplus.sunnah.ui.helpers.NavigationHelper
import com.alfaazplus.sunnah.ui.utils.keys.Keys
import com.alfaazplus.sunnah.ui.utils.message.MessageUtils
import com.alfaazplus.sunnah.ui.utils.shared_preference.DataStoreManager
import com.alfaazplus.sunnah.ui.utils.workers.HadithOfTheDayScheduler
import com.alfaazplus.sunnah.ui.utils.workers.NewArticleNotificationScheduler
import com.alfaazplus.sunnah.ui.viewModels.AppViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.launch

private enum class NotificationToggle {
    NEW_ARTICLES,
    DAILY_HADITH,
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun NotificationSettingsSheet(
    isOpen: Boolean,
    onClose: () -> Unit,
    vm: AppViewModel = hiltViewModel(),
) {
    val dailyEnabled = DataStoreManager.observe(booleanPreferencesKey(Keys.DAILY_REMINDER), false)
    val articlesEnabled = DataStoreManager.observe(
        booleanPreferencesKey(Keys.NEW_ARTICLE_NOTIFICATIONS),
        true,
    )

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val permissionState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        null
    }

    var showPermissionDialog by remember { mutableStateOf(false) }
    var pendingToggle by remember { mutableStateOf<NotificationToggle?>(null) }

    fun canNotifyNow(): Boolean {
        val permissionGranted = permissionState == null || permissionState.status.isGranted
        return permissionGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    suspend fun applyToggle(toggle: NotificationToggle, enabled: Boolean) {
        when (toggle) {
            NotificationToggle.NEW_ARTICLES -> {
                DataStoreManager.write(
                    booleanPreferencesKey(Keys.NEW_ARTICLE_NOTIFICATIONS),
                    enabled,
                )
                if (enabled) {
                    NewArticleNotificationScheduler.enqueuePeriodic(context)
                    NewArticleNotificationScheduler.enqueueImmediate(context)
                } else {
                    NewArticleNotificationScheduler.cancel(context)
                }
            }

            NotificationToggle.DAILY_HADITH -> {
                if (enabled && !vm.repo.isAnyCollectionDownloaded()) {
                    MessageUtils.showToast(
                        context,
                        R.string.download_collection_first,
                        Toast.LENGTH_LONG,
                    )
                    return
                }

                DataStoreManager.write(booleanPreferencesKey(Keys.DAILY_REMINDER), enabled)
                if (enabled) {
                    HadithOfTheDayScheduler.scheduleDailyNotification(context)
                } else {
                    HadithOfTheDayScheduler.cancelDailyNotification(context)
                }
            }
        }
    }

    fun toggle(toggle: NotificationToggle, enabled: Boolean) {
        coroutineScope.launch {
            if (!enabled) {
                applyToggle(toggle, false)
                return@launch
            }

            if (!canNotifyNow()) {
                pendingToggle = toggle
                showPermissionDialog = true
                return@launch
            }

            applyToggle(toggle, true)
        }
    }

    // Apply the toggle the user tried to enable once the permission is granted.
    LaunchedEffect(permissionState?.status?.isGranted, showPermissionDialog) {
        val pending = pendingToggle
        if (pending != null && !showPermissionDialog && canNotifyNow()) {
            pendingToggle = null
            applyToggle(pending, true)
        }
    }

    // If permission was revoked from system settings, keep switches honest.
    LaunchedEffect(permissionState?.status?.isGranted) {
        if (permissionState != null && !permissionState.status.isGranted && dailyEnabled) {
            DataStoreManager.write(booleanPreferencesKey(Keys.DAILY_REMINDER), false)
            HadithOfTheDayScheduler.cancelDailyNotification(context)
        }
        if (permissionState != null && !permissionState.status.isGranted && articlesEnabled) {
            DataStoreManager.write(booleanPreferencesKey(Keys.NEW_ARTICLE_NOTIFICATIONS), false)
            NewArticleNotificationScheduler.cancel(context)
        }
    }

    BottomSheet(
        isOpen = isOpen,
        onDismiss = onClose,
        icon = R.drawable.bell,
        title = stringResource(R.string.notifications),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            NotificationToggleRow(
                title = stringResource(R.string.new_article_notifications),
                description = stringResource(R.string.new_article_notifications_desc),
                checked = articlesEnabled,
                onCheckedChange = { toggle(NotificationToggle.NEW_ARTICLES, it) },
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            NotificationToggleRow(
                title = stringResource(R.string.daily_reminder),
                description = stringResource(R.string.daily_reminder_desc),
                checked = dailyEnabled,
                onCheckedChange = { toggle(NotificationToggle.DAILY_HADITH, it) },
            )
        }
    }

    AlertDialog(
        isOpen = showPermissionDialog,
        onClose = {
            showPermissionDialog = false
            pendingToggle = null
        },
        title = stringResource(R.string.notification_permission),
        actions = listOf(
            AlertDialogAction(
                text = stringResource(R.string.cancel),
                onClick = {
                    showPermissionDialog = false
                    pendingToggle = null
                },
            ),
            AlertDialogAction(
                text = stringResource(R.string.allow),
                style = AlertDialogActionStyle.Primary,
                onClick = {
                    showPermissionDialog = false
                    if (permissionState != null && !permissionState.status.isGranted) {
                        permissionState.launchPermissionRequest()
                    } else {
                        NavigationHelper.openAppSettings(context)
                    }
                },
            ),
        ),
        content = {
            Text(
                text = stringResource(R.string.notification_permission_desc),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
    )
}

@Composable
private fun NotificationToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = null,
        )
    }
}
