package com.theuchy.avanly.feature.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.theuchy.avanly.core.designsystem.components.AvanlyCard
import com.theuchy.avanly.core.designsystem.components.AvanlyConfirmDialog
import com.theuchy.avanly.core.designsystem.components.AvanlyPrimaryButton
import com.theuchy.avanly.core.designsystem.components.AvanlyTopBar
import com.theuchy.avanly.core.designsystem.theme.AvanlyDimens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DataManagementScreen(
    uiState: SettingsDataSummaryUiState,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onClearAllData: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showClearConfirm by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = onExportJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    onShowMessage("Copia de seguridad local exportada correctamente.")
                } catch (_: Exception) {
                    onShowMessage("No se pudo guardar el archivo de respaldo.")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val content = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        }
                    }
                    if (!content.isNullOrBlank()) {
                        onImportJson(content)
                    } else {
                        onShowMessage("El archivo seleccionado está vacío.")
                    }
                } catch (_: Exception) {
                    onShowMessage("No se pudo leer el archivo seleccionado.")
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        AvanlyTopBar(
            title = "Gestión de datos",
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
            item(key = "summary") {
                AvanlyCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Registros locales en SQLite",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    DataCountRow("Proyectos", uiState.projectsCount)
                    DataCountRow("Tareas", uiState.tasksCount)
                    DataCountRow("Eventos de agenda", uiState.eventsCount)
                    DataCountRow("Recordatorios", uiState.remindersCount)
                }
            }

            item(key = "backup_actions") {
                AvanlyCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Copia de seguridad local",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Guarda o restaura tus datos en un archivo local de tu dispositivo sin utilizar servidores ni servicios en la nube.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    AvanlyPrimaryButton(
                        text = "Exportar respaldo (.json)",
                        onClick = { exportLauncher.launch("avanly_respaldo.json") }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Restaurar desde archivo")
                    }
                }
            }

            item(key = "danger_zone") {
                AvanlyCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Mantenimiento",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Elimina todos los proyectos, tareas, eventos y recordatorios almacenados localmente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Borrar todos los datos locales", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AvanlyConfirmDialog(
            title = "Borrar todos los datos",
            message = "Esta acción vaciará la base de datos local y cancelará todos los recordatorios activos. ¿Confirmas la eliminación?",
            confirmText = "Sí, borrar todo",
            onConfirm = {
                showClearConfirm = false
                onClearAllData()
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}

@Composable
private fun DataCountRow(label: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
