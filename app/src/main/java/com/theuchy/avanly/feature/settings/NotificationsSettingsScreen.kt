package com.theuchy.avanly.feature.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.theuchy.avanly.core.designsystem.components.AvanlyCard
import com.theuchy.avanly.core.designsystem.components.AvanlyFilterPill
import com.theuchy.avanly.core.designsystem.components.AvanlyPrimaryButton
import com.theuchy.avanly.core.designsystem.components.AvanlyTopBar
import com.theuchy.avanly.core.designsystem.theme.AvanlyDimens
import com.theuchy.avanly.domain.model.UserPreferences

@Composable
fun NotificationsSettingsScreen(
    preferences: UserPreferences,
    hasNotificationPermissionProvider: () -> Boolean,
    canScheduleExactAlarmsProvider: () -> Boolean,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetDefaultSnoozeMinutes: (Int) -> Unit,
    onOpenRemindersList: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var permissionRefreshTrigger by remember { mutableIntStateOf(0) }
    val hasNotifPerm = remember(permissionRefreshTrigger) { hasNotificationPermissionProvider() }
    val canExactAlarm = remember(permissionRefreshTrigger) { canScheduleExactAlarmsProvider() }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        permissionRefreshTrigger++
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        AvanlyTopBar(
            title = "Notificaciones",
            onBackClick = onBackClick
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = AvanlyDimens.ScreenHorizontalPadding,
                vertical = 10.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "global_switch") {
                AvanlyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Activar notificaciones",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Recibir avisos locales de recordatorios, tareas y eventos",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.notificationsEnabled,
                            onCheckedChange = onSetNotificationsEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            item(key = "permissions_status") {
                AvanlyCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Permisos del sistema",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (hasNotifPerm) {
                            "Permiso de notificaciones: Concedido"
                        } else {
                            "Permiso de notificaciones: No concedido"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasNotifPerm) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                    if (!hasNotifPerm) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    }
                                    context.startActivity(intent)
                                } else {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null)
                                    )
                                    context.startActivity(intent)
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Conceder permiso de notificaciones")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (canExactAlarm) {
                            "Alarmas exactas: Activas"
                        } else {
                            "Alarmas exactas: Modo estándar de ahorro de batería"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!canExactAlarm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                                permissionRefreshTrigger++
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Habilitar alarmas exactas")
                        }
                    }
                }
            }

            item(key = "snooze_duration") {
                AvanlyCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Tiempo de posposición predeterminado",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10, 15, 30, 60).forEach { mins ->
                            AvanlyFilterPill(
                                label = "$mins min",
                                selected = preferences.defaultSnoozeMinutes == mins,
                                onClick = { onSetDefaultSnoozeMinutes(mins) }
                            )
                        }
                    }
                }
            }

            item(key = "manage_reminders") {
                AvanlyPrimaryButton(
                    text = "Gestionar mis recordatorios",
                    onClick = onOpenRemindersList
                )
            }
        }
    }
}
