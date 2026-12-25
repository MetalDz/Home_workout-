package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.UserProfile
import com.example.reminders.SleepReminderScheduler
import com.example.ui.theme.IndigoSleep
import com.example.ui.theme.SolarAmber
import com.example.ui.icons.PulseIcons

@Composable
fun SleepWakeCard(
    profile: UserProfile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sleepTime = SleepReminderScheduler.formatTime12h(
        profile.sleepHour.toInt(),
        profile.sleepMinute.toInt()
    )
    val wakeTime = SleepReminderScheduler.formatTime12h(
        profile.wakeHour.toInt(),
        profile.wakeMinute.toInt()
    )
    val durationText = SleepReminderScheduler.sleepDurationLabel(
        profile.sleepHour.toInt(),
        profile.sleepMinute.toInt(),
        profile.wakeHour.toInt(),
        profile.wakeMinute.toInt()
    )
    val anyActive = profile.sleepReminderEnabled || profile.wakeReminderEnabled

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (anyActive) IndigoSleep.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("sleep_wake_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = PulseIcons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = IndigoSleep,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Sleep & Wake-Up",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = IndigoSleep.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = durationText,
                        style = MaterialTheme.typography.labelSmall,
                        color = IndigoSleep,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (profile.sleepReminderEnabled) {
                        IndigoSleep.copy(alpha = 0.10f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = PulseIcons.Rounded.Bedtime,
                            contentDescription = "Bedtime reminder",
                            tint = if (profile.sleepReminderEnabled) IndigoSleep
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Sleep",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = sleepTime,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = if (profile.sleepReminderEnabled) "Reminder ON" else "Off",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                color = if (profile.sleepReminderEnabled) IndigoSleep
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (profile.wakeReminderEnabled) {
                        SolarAmber.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = PulseIcons.Rounded.WbSunny,
                            contentDescription = "Wake-up reminder",
                            tint = if (profile.wakeReminderEnabled) SolarAmber
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Wake Up",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = wakeTime,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = if (profile.wakeReminderEnabled) "Reminder ON" else "Off",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                color = if (profile.wakeReminderEnabled) SolarAmber
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SleepReminderDialog(
    profile: UserProfile,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSendTestSleepNotification: () -> Unit,
    onSendTestWakeNotification: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        sleepEnabled: Boolean,
        sleepHour: Int,
        sleepMinute: Int,
        wakeEnabled: Boolean,
        wakeHour: Int,
        wakeMinute: Int
    ) -> Unit
) {
    var sleepEnabled by remember { mutableStateOf(profile.sleepReminderEnabled) }
    var sleepHour by remember { mutableIntStateOf(profile.sleepHour.toInt().coerceIn(0, 23)) }
    var sleepMinute by remember { mutableIntStateOf(profile.sleepMinute.toInt().coerceIn(0, 59)) }

    var wakeEnabled by remember { mutableStateOf(profile.wakeReminderEnabled) }
    var wakeHour by remember { mutableIntStateOf(profile.wakeHour.toInt().coerceIn(0, 23)) }
    var wakeMinute by remember { mutableIntStateOf(profile.wakeMinute.toInt().coerceIn(0, 59)) }

    val durationText = SleepReminderScheduler.sleepDurationLabel(sleepHour, sleepMinute, wakeHour, wakeMinute)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep & Wake-Up Schedule") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IndigoSleep.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nightly target: $durationText",
                        style = MaterialTheme.typography.labelLarge,
                        color = IndigoSleep,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }

                if ((sleepEnabled || wakeEnabled) && !hasNotificationPermission) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Allow notifications so bedtime and wake-up alerts can ring on time.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            TextButton(
                                onClick = onRequestNotificationPermission,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Allow Notifications")
                            }
                        }
                    }
                }

                // Bedtime section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            PulseIcons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = IndigoSleep,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Bedtime Reminder",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                SleepReminderScheduler.formatTime12h(sleepHour, sleepMinute),
                                style = MaterialTheme.typography.bodySmall,
                                color = IndigoSleep
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = sleepEnabled,
                        onCheckedChange = {
                            sleepEnabled = it
                            if (it && !hasNotificationPermission) onRequestNotificationPermission()
                        },
                        modifier = Modifier.testTag("sleep_reminder_switch")
                    )
                }

                TimeStepperRow(
                    label = "Hour",
                    value = sleepHour.toString().padStart(2, '0'),
                    onDecrease = { sleepHour = (sleepHour + 23) % 24 },
                    onIncrease = { sleepHour = (sleepHour + 1) % 24 }
                )
                TimeStepperRow(
                    label = "Minute",
                    value = sleepMinute.toString().padStart(2, '0'),
                    onDecrease = { sleepMinute = (sleepMinute + 45) % 60 },
                    onIncrease = { sleepMinute = (sleepMinute + 15) % 60 }
                )

                OutlinedButton(
                    onClick = onSendTestSleepNotification,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("test_sleep_notification_button")
                ) {
                    Icon(PulseIcons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Test Bedtime Alert", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                HorizontalDivider()

                // Wake-up section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            PulseIcons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = SolarAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Wake-Up Reminder",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                SleepReminderScheduler.formatTime12h(wakeHour, wakeMinute),
                                style = MaterialTheme.typography.bodySmall,
                                color = SolarAmber
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = wakeEnabled,
                        onCheckedChange = {
                            wakeEnabled = it
                            if (it && !hasNotificationPermission) onRequestNotificationPermission()
                        },
                        modifier = Modifier.testTag("wake_reminder_switch")
                    )
                }

                TimeStepperRow(
                    label = "Hour",
                    value = wakeHour.toString().padStart(2, '0'),
                    onDecrease = { wakeHour = (wakeHour + 23) % 24 },
                    onIncrease = { wakeHour = (wakeHour + 1) % 24 }
                )
                TimeStepperRow(
                    label = "Minute",
                    value = wakeMinute.toString().padStart(2, '0'),
                    onDecrease = { wakeMinute = (wakeMinute + 45) % 60 },
                    onIncrease = { wakeMinute = (wakeMinute + 15) % 60 }
                )

                OutlinedButton(
                    onClick = onSendTestWakeNotification,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("test_wake_notification_button")
                ) {
                    Icon(PulseIcons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Test Wake-Up Alert", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(sleepEnabled, sleepHour, sleepMinute, wakeEnabled, wakeHour, wakeMinute)
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_sleep_wake_button")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) { Text("Cancel") }
        }
    )
}

@Composable
private fun TimeStepperRow(
    label: String,
    value: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDecrease) {
                Icon(PulseIcons.Rounded.Remove, contentDescription = "Decrease $label")
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            IconButton(onClick = onIncrease) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label")
            }
        }
    }
}
