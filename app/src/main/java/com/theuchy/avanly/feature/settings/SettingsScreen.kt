package com.theuchy.avanly.feature.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.theuchy.avanly.BuildConfig
import com.theuchy.avanly.R
import com.theuchy.avanly.core.designsystem.components.AvanlyCard
import com.theuchy.avanly.core.designsystem.components.AvanlyConfirmDialog
import com.theuchy.avanly.core.designsystem.components.AvanlyTopBar
import com.theuchy.avanly.core.designsystem.theme.AvanlyDimens

@Composable
fun SettingsScreen(
    onOpenNotifications: () -> Unit,
    onOpenPersonalization: () -> Unit,
    onOpenDataManagement: () -> Unit,
    onClearAllData: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showClearDataDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        AvanlyTopBar(title = "Configuración")

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = AvanlyDimens.ScreenHorizontalPadding,
                vertical = 8.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "notifications") {
                SettingsRowCard(
                    icon = Icons.Outlined.Notifications,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    title = "Notificaciones",
                    subtitle = "Recordatorios, permisos y posposición",
                    onClick = onOpenNotifications
                )
            }
            item(key = "personalization") {
                SettingsRowCard(
                    icon = Icons.Outlined.Palette,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = "Personalización",
                    subtitle = "Color principal, tema y estilo de iconos",
                    onClick = onOpenPersonalization
                )
            }
            item(key = "data_management") {
                SettingsRowCard(
                    icon = Icons.Outlined.Storage,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    title = "Gestión de datos",
                    subtitle = "Copia de seguridad local, restaurar y resumen",
                    onClick = onOpenDataManagement
                )
            }
            item(key = "clear_data") {
                SettingsRowCard(
                    icon = Icons.Outlined.DeleteOutline,
                    iconTint = MaterialTheme.colorScheme.error,
                    title = "Limpiar datos",
                    subtitle = "Eliminar proyectos, tareas, eventos y recordatorios",
                    onClick = { showClearDataDialog = true }
                )
            }
            item(key = "about") {
                SettingsRowCard(
                    icon = Icons.Outlined.Info,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    title = "Acerca de",
                    subtitle = "Versión ${BuildConfig.VERSION_NAME}",
                    onClick = onOpenAbout
                )
            }
        }
    }

    if (showClearDataDialog) {
        AvanlyConfirmDialog(
            title = "Limpiar datos locales",
            message = "Esta acción eliminará permanentemente todos tus proyectos, tareas, eventos de agenda y recordatorios almacenados en este dispositivo. ¿Deseas continuar?",
            confirmText = "Eliminar todo",
            onConfirm = {
                showClearDataDialog = false
                onClearAllData()
            },
            onDismiss = { showClearDataDialog = false }
        )
    }
}

@Composable
private fun SettingsRowCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    AvanlyCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AboutScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        AvanlyTopBar(
            title = "Acerca de",
            onBackClick = onBackClick
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AvanlyDimens.ScreenHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                AvanlyCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(120.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.avanly_logo),
                                contentDescription = "Logotipo completo de Avanly",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(108.dp)
                                    .padding(6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Avanly",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Versión ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Organiza tus proyectos, tareas, agenda y recordatorios de forma privada y 100% local en tu dispositivo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
