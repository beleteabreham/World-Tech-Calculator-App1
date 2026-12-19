package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalNovaColors
import com.example.util.LanguageManager
import com.example.util.NotificationHelper
import com.example.util.SampledDrawableImage

private const val TELEGRAM_SUPPORT_URL = "https://t.me/world_technologie"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportScreen(
    currentLanguageCode: String,
    appUpdatesNotifications: Boolean,
    announcementsNotifications: Boolean,
    onSelectLanguage: (String) -> Unit,
    onToggleAppUpdatesNotifications: (Boolean) -> Unit,
    onToggleAnnouncementsNotifications: (Boolean) -> Unit,
    onCopyLink: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val novaColors = LocalNovaColors.current
    val openLinkError = stringResource(R.string.open_link_error)
    val shareFallbackMsg = stringResource(R.string.support_share_fallback)
    val appName = stringResource(R.string.app_name)

    var activeLegalTab by remember { mutableStateOf<LegalPolicyTab?>(null) }
    var showFeedbackDialog by rememberSaveable { mutableStateOf(false) }

    activeLegalTab?.let { tab ->
        LegalPolicyDialog(
            initialTab = tab,
            onDismiss = { activeLegalTab = null }
        )
    }

    if (showFeedbackDialog) {
        FeedbackDialog(
            onDismiss = { showFeedbackDialog = false },
            onShowMessage = onShowMessage
        )
    }

    val launchTelegramSupport: () -> Unit = {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(TELEGRAM_SUPPORT_URL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            onShowMessage(openLinkError)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.support_eyebrow),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.support_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // 1. Clean Telegram Community Card (no raw URL text or Copy Link clutter)
            SupportSectionCard(
                icon = Icons.AutoMirrored.Rounded.Send,
                title = stringResource(R.string.support_telegram_title),
                body = stringResource(R.string.support_telegram_body)
            ) {
                Button(
                    onClick = launchTelegramSupport,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                            )
                        )
                        .testTag("join_telegram_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.support_telegram_join),
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // 2. Dedicated Donation & Support via Telegram
            SupportSectionCard(
                icon = Icons.Rounded.VolunteerActivism,
                title = stringResource(R.string.support_donations_title),
                body = stringResource(R.string.support_donations_body)
            ) {
                OutlinedButton(
                    onClick = launchTelegramSupport,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("support_telegram_donate_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.support_telegram_donate_btn))
                }
            }

            // 3. Language Switcher Card
            SupportSectionCard(
                icon = Icons.Rounded.Language,
                title = stringResource(R.string.support_lang_title),
                body = stringResource(R.string.support_lang_body)
            ) {
                var expanded by remember { mutableStateOf(false) }
                val currentOption = LanguageManager.supportedLanguages
                    .firstOrNull { it.code == currentLanguageCode }
                    ?: LanguageManager.supportedLanguages.first()

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = "${currentOption.nativeName} (${currentOption.englishName})",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("support_language_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        LanguageManager.supportedLanguages.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text("${option.nativeName} • ${option.englishName}")
                                },
                                onClick = {
                                    expanded = false
                                    onSelectLanguage(option.code)
                                }
                            )
                        }
                    }
                }
            }

            // 4. Notifications & Reminders
            SupportSectionCard(
                icon = Icons.Rounded.NotificationsActive,
                title = stringResource(R.string.notifications_title),
                body = stringResource(R.string.notifications_body)
            ) {
                val permissionNeededMsg = stringResource(R.string.notifications_permission_needed)
                val testSentMsg = stringResource(R.string.notifications_test_sent)
                val blockedMsg = stringResource(R.string.notifications_blocked_open_settings)
                var reminderEnabled by remember { mutableStateOf(NotificationHelper.isDailyReminderEnabled(context)) }
                var pendingAction by remember { mutableStateOf<String?>(null) }
                var showNotificationSettingsCta by remember { mutableStateOf(false) }

                val deliverTestNotification: () -> Unit = {
                    val sent = NotificationHelper.showTestNotification(context)
                    if (sent) {
                        showNotificationSettingsCta = false
                        onShowMessage(testSentMsg)
                    } else {
                        showNotificationSettingsCta = true
                        onShowMessage(blockedMsg)
                    }
                }

                val notificationPermLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    val action = pendingAction
                    pendingAction = null
                    if (granted) {
                        if (action == "REMINDER") {
                            reminderEnabled = true
                            NotificationHelper.setDailyReminderEnabled(context, true)
                        } else if (action == "TEST") {
                            deliverTestNotification()
                        }
                    } else {
                        showNotificationSettingsCta = true
                        onShowMessage(permissionNeededMsg)
                    }
                }

                NotificationToggleRow(
                    label = stringResource(R.string.notifications_daily_reminder),
                    checked = reminderEnabled,
                    testTag = "support_reminder_switch",
                    onCheckedChange = { checked ->
                        if (!checked) {
                            reminderEnabled = false
                            NotificationHelper.setDailyReminderEnabled(context, false)
                        } else if (NotificationHelper.hasNotificationPermission(context) || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            reminderEnabled = true
                            NotificationHelper.setDailyReminderEnabled(context, true)
                            if (!NotificationHelper.areSystemNotificationsEnabled(context)) {
                                showNotificationSettingsCta = true
                                onShowMessage(blockedMsg)
                            }
                        } else {
                            pendingAction = "REMINDER"
                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )

                NotificationToggleRow(
                    label = stringResource(R.string.settings_notif_updates),
                    checked = appUpdatesNotifications,
                    testTag = "support_updates_switch",
                    onCheckedChange = onToggleAppUpdatesNotifications
                )

                NotificationToggleRow(
                    label = stringResource(R.string.settings_notif_announcements),
                    checked = announcementsNotifications,
                    testTag = "support_announcements_switch",
                    onCheckedChange = onToggleAnnouncementsNotifications
                )

                OutlinedButton(
                    onClick = {
                        if (NotificationHelper.hasNotificationPermission(context) || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            deliverTestNotification()
                        } else {
                            pendingAction = "TEST"
                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("send_test_notification_button")
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.notifications_test_btn))
                }

                Text(
                    text = stringResource(R.string.notifications_test_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = novaColors.mutedText
                )

                val systemBlockedWithPerm = (NotificationHelper.hasNotificationPermission(context) || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) &&
                    !NotificationHelper.areSystemNotificationsEnabled(context)
                if (showNotificationSettingsCta || systemBlockedWithPerm) {
                    Text(
                        text = blockedMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedButton(
                        onClick = { NotificationHelper.openAppNotificationSettings(context) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("support_open_notif_settings_button")
                    ) {
                        Text(stringResource(R.string.notifications_open_settings_btn))
                    }
                }
            }

            // 5. Clean Share & Feedback Card (no publicly displayed email address)
            SupportSectionCard(
                icon = Icons.Rounded.Share,
                title = stringResource(R.string.support_share_title),
                body = stringResource(R.string.support_share_clean_body)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val ok = shareAppCleanly(context, appName)
                            if (!ok) {
                                onShowMessage(shareFallbackMsg)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_app_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.support_share_btn))
                    }

                    OutlinedButton(
                        onClick = { showFeedbackDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("send_feedback_button")
                    ) {
                        Icon(Icons.Rounded.Feedback, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.support_feedback_btn))
                    }
                }
            }

            // 6. Privacy Policy, Data & Permissions, and Copyright
            LegalPoliciesSectionCard(
                onOpenTab = { tab -> activeLegalTab = tab }
            )

            // 7. About footer with external app icon & copyright notice
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = novaColors.panelInner,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SampledDrawableImage(
                        resId = R.drawable.img_gold_launcher_1797390231844,
                        contentDescription = appName,
                        maxDimension = 192,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.support_about_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.support_about_body),
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 12.sp,
                            color = novaColors.mutedText
                        )
                        Text(
                            text = stringResource(R.string.legal_copyright_footer),
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun NotificationToggleRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SupportSectionCard(
    icon: ImageVector,
    title: String,
    body: String,
    content: @Composable () -> Unit
) {
    val novaColors = LocalNovaColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(novaColors.accentTintBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = novaColors.mutedText
            )

            content()
        }
    }
}

private fun shareAppCleanly(context: Context, appName: String): Boolean {
    val shareMessage = context.getString(R.string.support_share_message, appName)
    return runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, appName)
            putExtra(Intent.EXTRA_TEXT, shareMessage)
        }
        val chooser = Intent.createChooser(intent, appName).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrElse {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(appName, shareMessage))
        }
        false
    }
}
