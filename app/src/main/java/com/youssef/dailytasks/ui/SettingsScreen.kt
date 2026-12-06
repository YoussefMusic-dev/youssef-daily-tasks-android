package com.youssef.dailytasks.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.youssef.dailytasks.data.AlarmSettings
import com.youssef.dailytasks.ui.theme.StatusAmber
import com.youssef.dailytasks.ui.theme.StatusGreen
import com.youssef.dailytasks.util.AlarmHealth
import com.youssef.dailytasks.util.SystemIntents
import kotlinx.coroutines.launch

@Composable
fun SettingsRoute(viewModel: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val health by viewModel.health.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refreshHealth()
        onPauseOrDispose { }
    }

    val ringtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == SystemIntents.RESULT_OK) {
            val uri: android.net.Uri? = result.data?.getParcelableExtra(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            scope.launch {
                viewModel.settingsRepository().setRingtone(uri?.toString())
            }
        }
    }

    SettingsScreen(
        health = health,
        settings = settings,
        ringtoneName = SystemIntents.ringtoneName(context, settings.ringtoneUri),
        onBack = onBack,
        onFixNotifications = { SystemIntents.notificationSettings(context) },
        onFixExactAlarms = { SystemIntents.exactAlarmSettings(context) },
        onFixFullScreen = { SystemIntents.fullScreenIntentSettings(context) },
        onFixBattery = { SystemIntents.batteryOptimisationSettings(context) },
        onPickRingtone = { ringtoneLauncher.launch(SystemIntents.ringtonePicker(settings.ringtoneUri)) },
        onVibrationChange = { enabled -> scope.launch { viewModel.settingsRepository().setVibration(enabled) } },
        onRaiseVolumeChange = { enabled -> scope.launch { viewModel.settingsRepository().setRaiseVolumeToMax(enabled) } },
        onSnoozeChange = { minutes -> scope.launch { viewModel.settingsRepository().setSnoozeMinutes(minutes) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    health: AlarmHealth,
    settings: AlarmSettings,
    ringtoneName: String,
    onBack: () -> Unit,
    onFixNotifications: () -> Unit,
    onFixExactAlarms: () -> Unit,
    onFixFullScreen: () -> Unit,
    onFixBattery: () -> Unit,
    onPickRingtone: () -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onRaiseVolumeChange: (Boolean) -> Unit,
    onSnoozeChange: (Int) -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = "Alarm permissions",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (health.everythingReady) {
                                "Everything an alarm needs is allowed on this phone."
                            } else {
                                "Android needs these to let an alarm ring like the Clock app."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))

                        PermissionRow(
                            title = "Notifications",
                            granted = health.notificationsGranted,
                            fixLabel = "Turn on",
                            onFix = onFixNotifications,
                            grantedText = "Allowed",
                            missingText = "Off"
                        )
                        PermissionRow(
                            title = "Exact alarms",
                            granted = health.exactAlarmsAllowed,
                            fixLabel = "Allow",
                            onFix = onFixExactAlarms,
                            grantedText = "Allowed",
                            missingText = "Blocked"
                        )
                        PermissionRow(
                            title = "Full-screen alarms",
                            granted = health.fullScreenAllowed,
                            fixLabel = "Allow",
                            onFix = onFixFullScreen,
                            grantedText = "Allowed",
                            missingText = "Blocked"
                        )
                        PermissionRow(
                            title = "Battery optimisation",
                            granted = health.batteryUnrestricted,
                            fixLabel = "Open",
                            onFix = onFixBattery,
                            grantedText = "Unrestricted",
                            missingText = "Optimised"
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = "Sound and vibration",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Alarm sound",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = ringtoneName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = onPickRingtone) { Text("Change") }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        SwitchRow(
                            title = "Vibrate while ringing",
                            subtitle = "A repeating pattern, independent of the sound.",
                            checked = settings.vibrationEnabled,
                            onCheckedChange = onVibrationChange
                        )
                        SwitchRow(
                            title = "Ring at maximum volume",
                            subtitle = "Raises the phone's alarm volume while ringing and restores it after.",
                            checked = settings.raiseVolumeToMax,
                            onCheckedChange = onRaiseVolumeChange
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Snooze length",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15, 30).forEach { minutes ->
                                FilterChip(
                                    selected = settings.snoozeMinutes == minutes,
                                    onClick = { onSnoozeChange(minutes) },
                                    label = { Text("$minutes min") }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = "What to enable on Android",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        ExplainItem(
                            "1. Notifications",
                            "Android 13 and newer ask once. Without it the alarm can ring but its screen will not appear."
                        )
                        ExplainItem(
                            "2. Alarms and reminders",
                            "Settings > Apps > Youssef Daily Tasks > Alarms and reminders. This is the exact-alarm permission; without it Android may delay an alarm."
                        )
                        ExplainItem(
                            "3. Full-screen notifications",
                            "Android 14 and newer. Settings > Apps > Youssef Daily Tasks > Full-screen notifications, so the alarm takes over the screen when the phone is locked."
                        )
                        ExplainItem(
                            "4. Battery",
                            "Settings > Battery > Battery optimisation > Youssef Daily Tasks > Don't optimise. Some phones (Xiaomi, Samsung, Oppo) also have an 'Autostart' switch that must be on, or the alarm will not wake the app."
                        )
                        ExplainItem(
                            "5. Do Not Disturb",
                            "If Do Not Disturb is on and alarms are not allowed through it, the sound is muted. Allow alarms in DND settings."
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Version 1.0.0  ·  Tasks and history are stored on this phone in a Room database. Nothing is deleted automatically.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    grantedText: String,
    missingText: String,
    fixLabel: String,
    onFix: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = if (granted) StatusGreen else StatusAmber,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (granted) grantedText else missingText,
                style = MaterialTheme.typography.labelMedium,
                color = if (granted) StatusGreen else StatusAmber,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (!granted) {
            TextButton(onClick = onFix) { Text(fixLabel) }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ExplainItem(title: String, body: String) {
    Column(Modifier.padding(vertical = 5.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
