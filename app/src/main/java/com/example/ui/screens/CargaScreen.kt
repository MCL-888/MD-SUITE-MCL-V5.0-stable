package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MetaKeys
import com.example.ui.MdSuiteViewModel
import com.example.ui.components.BadgeTone
import com.example.ui.components.MdAccentCard
import com.example.ui.components.MdPrimaryButton
import com.example.ui.components.MdSecondaryButton
import com.example.ui.components.MdSectionHeader
import com.example.ui.components.MdStatusBadge
import com.example.ui.components.MdSubCard
import com.example.ui.components.mdTextFieldColors
import com.example.ui.theme.MdSuiteTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CargaScreen(
    viewModel: MdSuiteViewModel,
    isWideScreen: Boolean
) {
    val colors = MdSuiteTheme.colors
    val metadata by viewModel.metadata.collectAsStateWithLifecycle()
    val clients by viewModel.clients.collectAsStateWithLifecycle()

    var pendingTarget by remember { mutableStateOf("ex") }
    var showPurgeConfirm by remember { mutableStateOf(false) }
    var purgePin by remember { mutableStateOf("") }
    var purgePinError by remember { mutableStateOf("") }

    // V5.0 Cartera Asignada editor moved to Cargas
    var quickCode by rememberSaveable { mutableStateOf("") }
    var quickName by rememberSaveable { mutableStateOf("") }
    var bulkClientsText by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(clients) {
        bulkClientsText = clients.sortedBy { it.code }.joinToString("\n") { "${it.code} ${it.name}" }
    }

    var extraCob by rememberSaveable { mutableStateOf("Sucursal") }
    var extraEnv by rememberSaveable { mutableStateOf("Sucursal") }
    var extraVen by rememberSaveable { mutableStateOf("Sucursal") }

    LaunchedEffect(
        metadata[MetaKeys.EXTRA_COLS_COB],
        metadata[MetaKeys.EXTRA_COLS_ENV],
        metadata[MetaKeys.EXTRA_COLS_VEN]
    ) {
        extraCob = metadata[MetaKeys.EXTRA_COLS_COB] ?: "Sucursal"
        extraEnv = metadata[MetaKeys.EXTRA_COLS_ENV] ?: "Sucursal"
        extraVen = metadata[MetaKeys.EXTRA_COLS_VEN] ?: "Sucursal"
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importFile(pendingTarget, uri)
        }
    }

    fun launchPicker(target: String) {
        pendingTarget = target
        filePicker.launch(
            arrayOf(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.ms-excel",
                "text/csv",
                "text/comma-separated-values",
                "text/plain",
                "*/*"
            )
        )
    }

    if (showPurgeConfirm) {
        AlertDialog(
            onDismissRequest = {
                showPurgeConfirm = false
                purgePin = ""
                purgePinError = ""
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = colors.red
                )
            },
            title = { Text("Autorizar depuración con PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Esta acción limpiará toda la información cargada de Existencias, Cobranza, Envíos y Ventas. Tu cartera de clientes permanecerá intacta.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                    OutlinedTextField(
                        value = purgePin,
                        onValueChange = { next ->
                            if (next.length <= 8 && next.all { it.isDigit() }) {
                                purgePin = next
                                if (purgePinError.isNotEmpty()) purgePinError = ""
                            }
                        },
                        label = { Text("PIN de usuario o Administrador") },
                        placeholder = { Text("••••") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        isError = purgePinError.isNotEmpty(),
                        colors = mdTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("purge_pin_input")
                    )
                    if (purgePinError.isNotEmpty()) {
                        Text(
                            text = purgePinError,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.redText,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("purge_pin_error")
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.verifyPinAndPurgeAllReports(
                            enteredPin = purgePin,
                            onSuccess = {
                                showPurgeConfirm = false
                                purgePin = ""
                                purgePinError = ""
                            },
                            onError = { msg ->
                                purgePinError = msg
                            }
                        )
                    },
                    modifier = Modifier.testTag("purge_confirm_button")
                ) { Text("Depurar", color = colors.redText, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPurgeConfirm = false
                        purgePin = ""
                        purgePinError = ""
                    }
                ) { Text("Cancelar") }
            }
        )
    }

    // 1. Cartera Asignada Card (V5.0: relocated from Clientes to Cargas with Code + Name quick add)
    val carteraCard: @Composable () -> Unit = {
        MdAccentCard(accentColor = colors.green) {
            MdSectionHeader(
                title = "Cartera Asignada (Filtro Único)",
                trailing = { MdStatusBadge("${clients.size} clientes", BadgeTone.OK) }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Última actualización: ${metadata[MetaKeys.CLI_UPDATED] ?: "Precargada"}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText
            )
            Text(
                text = "Último cliente agregado: ${metadata[MetaKeys.CLI_LAST_ADDED] ?: "—"}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Anexar cliente nuevo (Código/Número y Nombre completo)",
                style = MaterialTheme.typography.labelMedium,
                color = colors.mutedText
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = quickCode,
                    onValueChange = { quickCode = it },
                    label = { Text("Código / Núm.") },
                    placeholder = { Text("Ej. C001170") },
                    singleLine = true,
                    colors = mdTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.42f)
                        .testTag("cartera_quick_code_input")
                )
                OutlinedTextField(
                    value = quickName,
                    onValueChange = { quickName = it },
                    label = { Text("Nombre completo") },
                    placeholder = { Text("Nombre del cliente") },
                    singleLine = true,
                    colors = mdTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.58f)
                        .testTag("cartera_quick_name_input")
                )
            }
            Spacer(Modifier.height(8.dp))
            MdPrimaryButton(
                text = "+ Anexar Cliente",
                icon = Icons.Default.Add,
                onClick = {
                    viewModel.appendClientWithOptionalName(quickCode, quickName) {
                        quickCode = ""
                        quickName = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "cartera_quick_add_btn"
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = bulkClientsText,
                onValueChange = { bulkClientsText = it },
                label = { Text("Listado completo (se ordena ascendente al guardar)") },
                minLines = 6,
                maxLines = 10,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                colors = mdTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cartera_bulk_input")
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MdPrimaryButton(
                    text = "Guardar y Ordenar",
                    icon = Icons.Default.Save,
                    onClick = { viewModel.saveMasterClientsBulk(bulkClientsText) },
                    modifier = Modifier.weight(1f),
                    testTag = "cartera_save_btn"
                )
                MdSecondaryButton(
                    text = "Restaurar 63",
                    icon = Icons.Default.Restore,
                    onClick = { viewModel.resetDefaultClients() },
                    modifier = Modifier.weight(1f),
                    testTag = "cartera_reset_btn"
                )
            }
        }
    }

    // 2. Upload Center Card
    val uploadCard: @Composable () -> Unit = {
        MdAccentCard(accentColor = colors.primaryBlue) {
            MdSectionHeader(
                title = "Centro de Carga de Reportes",
                trailing = {
                    MdSecondaryButton(
                        text = "Depurar",
                        icon = Icons.Default.DeleteSweep,
                        borderColor = colors.red,
                        textColor = colors.redText,
                        onClick = {
                            purgePin = ""
                            purgePinError = ""
                            showPurgeConfirm = true
                        },
                        testTag = "carga_purge_button"
                    )
                }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Sube aquí todos los reportes (.xlsx / .csv) usados por las herramientas. Todo se procesa y guarda localmente en Room SQLite sin salir del dispositivo.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText
            )
            Spacer(Modifier.height(12.dp))

            UploadSlotRow(
                title = "1. Catálogo de Existencias (.xlsx)",
                status = metadata[MetaKeys.EX_HUB] ?: "Sin carga registrada",
                onPick = { launchPicker("ex") },
                testTag = "upload_ex_button"
            )
            Spacer(Modifier.height(8.dp))
            UploadSlotRow(
                title = "2. Reporte Por Cobrar (.xlsx)",
                status = metadata[MetaKeys.COB_HUB] ?: "Sin carga registrada",
                onPick = { launchPicker("cob") },
                testTag = "upload_cob_button"
            )
            Spacer(Modifier.height(8.dp))
            UploadSlotRow(
                title = "3. Reporte de Envíos (.xlsx)",
                status = metadata[MetaKeys.ENV_HUB] ?: "Sin carga registrada",
                onPick = { launchPicker("env") },
                testTag = "upload_env_button"
            )
            Spacer(Modifier.height(8.dp))
            UploadSlotRow(
                title = "4. Avance Diario (.xlsx)",
                status = metadata[MetaKeys.VEN_HUB] ?: "Sin carga registrada",
                onPick = { launchPicker("ven") },
                testTag = "upload_ven_button"
            )
        }
    }

    // 3. Extra Columns Card
    val extraColsCard: @Composable () -> Unit = {
        val detCob = remember(metadata[MetaKeys.DETECTED_HDRS_COB]) {
            metadata[MetaKeys.DETECTED_HDRS_COB]?.split("\u001E")?.filter { it.isNotBlank() }.orEmpty()
        }
        val detEnv = remember(metadata[MetaKeys.DETECTED_HDRS_ENV]) {
            metadata[MetaKeys.DETECTED_HDRS_ENV]?.split("\u001E")?.filter { it.isNotBlank() }.orEmpty()
        }
        val detVen = remember(metadata[MetaKeys.DETECTED_HDRS_VEN]) {
            metadata[MetaKeys.DETECTED_HDRS_VEN]?.split("\u001E")?.filter { it.isNotBlank() }.orEmpty()
        }
        val hasAnyDetected = detCob.isNotEmpty() || detEnv.isNotEmpty() || detVen.isNotEmpty()

        MdAccentCard(accentColor = colors.purple) {
            MdSectionHeader(
                title = "Columnas Extra Personalizadas",
                trailing = { MdStatusBadge("Excel .xlsx", BadgeTone.PURPLE) }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Define nombres de columnas adicionales (separados por coma) para mostrarlas como insignias en Cobranza, Envíos y Ventas.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = extraCob,
                onValueChange = { extraCob = it },
                label = { Text("Cobranza (Columnas extra)") },
                placeholder = { Text("Sucursal, Estatus, Asesor") },
                singleLine = true,
                colors = mdTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("extra_cols_cob_input")
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = extraEnv,
                onValueChange = { extraEnv = it },
                label = { Text("Envíos (Columnas extra)") },
                placeholder = { Text("Sucursal, Paquetería, Ciudad") },
                singleLine = true,
                colors = mdTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("extra_cols_env_input")
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = extraVen,
                onValueChange = { extraVen = it },
                label = { Text("Ventas (Columnas extra)") },
                placeholder = { Text("Sucursal, Zona, Asesor") },
                singleLine = true,
                colors = mdTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("extra_cols_ven_input")
            )
            Spacer(Modifier.height(10.dp))
            MdPrimaryButton(
                text = "Guardar Columnas Extra",
                icon = Icons.Default.Save,
                containerColor = colors.purple,
                onClick = { viewModel.saveExtraCols(extraCob, extraEnv, extraVen) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "save_extra_cols_button"
            )

            if (hasAnyDetected) {
                Spacer(Modifier.height(12.dp))
                MdSubCard {
                    Text(
                        text = "ENCABEZADOS DETECTADOS (TOCA PARA ACTIVAR)",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.mutedText
                    )
                    Spacer(Modifier.height(6.dp))
                    DetectedHeadersGroup("Cobranza", "cob", detCob, extraCob, viewModel::toggleDetectedExtraCol)
                    DetectedHeadersGroup("Envíos", "env", detEnv, extraEnv, viewModel::toggleDetectedExtraCol)
                    DetectedHeadersGroup("Ventas", "ven", detVen, extraVen, viewModel::toggleDetectedExtraCol)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isWideScreen) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    carteraCard()
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    uploadCard()
                    extraColsCard()
                }
            }
        } else {
            carteraCard()
            uploadCard()
            extraColsCard()
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun UploadSlotRow(
    title: String,
    status: String,
    onPick: () -> Unit,
    testTag: String
) {
    val colors = MdSuiteTheme.colors
    MdSubCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = colors.text
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText
                )
            }
            Spacer(Modifier.width(10.dp))
            MdPrimaryButton(
                text = "Subir .xlsx",
                icon = Icons.Default.UploadFile,
                onClick = onPick,
                testTag = testTag
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetectedHeadersGroup(
    label: String,
    modKey: String,
    headers: List<String>,
    activeCsv: String,
    onToggle: (String, String) -> Unit
) {
    if (headers.isEmpty()) return
    val colors = MdSuiteTheme.colors
    val activeSet = remember(activeCsv) {
        activeCsv.split(Regex("[,;\\n]+")).map { it.trim().lowercase() }.toSet()
    }
    Text(
        text = label,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        color = colors.text,
        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        headers.take(15).forEach { h ->
            val selected = h.lowercase() in activeSet
            FilterChip(
                selected = selected,
                onClick = { onToggle(modKey, h) },
                label = { Text(h, fontSize = 11.5.sp) },
                border = BorderStroke(1.dp, if (selected) colors.primaryBlue else colors.border),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.primaryBlue,
                    selectedLabelColor = Color.White
                )
            )
        }
    }
}
