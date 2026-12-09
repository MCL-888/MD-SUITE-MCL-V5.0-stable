package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.MetaKeys
import com.example.data.SpreadsheetEngine
import com.example.data.TextFormatters
import com.example.data.db.ReceivableEntity
import com.example.export.CardImageRenderer
import com.example.export.CobranzaDocPngItem
import com.example.export.ShareExportHelper
import com.example.ui.CobSubTab
import com.example.ui.ImagePreviewDialogState
import com.example.ui.MailPayMode
import com.example.ui.MdSuiteViewModel
import com.example.ui.PeriodFilter
import com.example.ui.components.BadgeTone
import com.example.ui.components.KpiMetric
import com.example.ui.components.MdAccentCard
import com.example.ui.components.MdDatePickerModal
import com.example.ui.components.MdEmptyState
import com.example.ui.components.MdKpiRow
import com.example.ui.components.MdLegendBanner
import com.example.ui.components.MdPrimaryButton
import com.example.ui.components.MdSecondaryButton
import com.example.ui.components.MdSectionHeader
import com.example.ui.components.MdSegmentedTabs
import com.example.ui.components.MdStatusBadge
import com.example.ui.components.mdTextFieldColors
import com.example.ui.theme.BarlowSemiCondensedFamily
import com.example.ui.theme.MdSuiteTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CobranzaScreen(
    viewModel: MdSuiteViewModel,
    isWideScreen: Boolean
) {
    val colors = MdSuiteTheme.colors
    val context = LocalContext.current

    val metadata by viewModel.metadata.collectAsStateWithLifecycle()
    val receivables by viewModel.receivables.collectAsStateWithLifecycle()
    val subTab by viewModel.cobSubTab.collectAsStateWithLifecycle()
    val cobPeriod by viewModel.cobPeriod.collectAsStateWithLifecycle()
    val selectedDays by viewModel.cobSelectedDays.collectAsStateWithLifecycle()
    val filterResult by viewModel.cobFilterResult.collectAsStateWithLifecycle()
    val extraSheets by viewModel.concentradoExtraSheets.collectAsStateWithLifecycle()
    val mailPayMode by viewModel.mailPayMode.collectAsStateWithLifecycle()
    val mailTableResult by viewModel.mailTableResult.collectAsStateWithLifecycle()

    var serieSelected by rememberSaveable { mutableStateOf("ENTREFAC") }
    var serieMenuExpanded by remember { mutableStateOf(false) }
    var clientSearch by rememberSaveable { mutableStateOf("") }
    var dateStart by rememberSaveable { mutableStateOf(TextFormatters.todayISO()) }
    var dateEnd by rememberSaveable { mutableStateOf(TextFormatters.todayISO()) }
    var monthVal by rememberSaveable { mutableStateOf(TextFormatters.currentMonthYM()) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    var mailPasteInput by rememberSaveable { mutableStateOf("") }

    // Email Attachment Table Modal state
    var attachRowsForModal by remember { mutableStateOf<Pair<String, List<ReceivableEntity>>?>(null) }
    var pendingXlsxBytes by remember { mutableStateOf<ByteArray?>(null) }

    val saveXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        val bytes = pendingXlsxBytes
        if (uri != null && bytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                viewModel.notifyToast("Archivo Excel (.xlsx) guardado")
            }.onFailure {
                viewModel.notifyToast("Error al guardar archivo Excel")
            }
        }
        pendingXlsxBytes = null
    }

    if (showStartPicker) {
        MdDatePickerModal(
            title = if (cobPeriod == PeriodFilter.MONTH) "Selecciona cualquier día del mes" else "Fecha inicio",
            onDateSelectedISO = { iso ->
                if (cobPeriod == PeriodFilter.MONTH) monthVal = iso.take(7) else dateStart = iso
            },
            onDismiss = { showStartPicker = false }
        )
    }
    if (showEndPicker) {
        MdDatePickerModal(
            title = "Fecha fin de rango (máx. 6 días)",
            onDateSelectedISO = { iso -> dateEnd = iso },
            onDismiss = { showEndPicker = false }
        )
    }

    attachRowsForModal?.let { (tag, rows) ->
        val (html, plain, excelTsv) = remember(rows) { viewModel.buildCobEmailAttachmentData(rows) }
        val total = remember(rows) { rows.sumOf { it.amount } }
        AlertDialog(
            onDismissRequest = { attachRowsForModal = null },
            title = {
                Text(
                    "TABLA DE COBRANZA · $tag",
                    fontFamily = BarlowSemiCondensedFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "${rows.size} documento(s) · Total: ${TextFormatters.money(total)}",
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryBlue
                    )
                    Text(
                        "6 columnas p/ correo (Serie, Entrega, Cliente, Fecha, Referencia, Monto) o copia 9 columnas tabuladas con Proforma para pegar directo en Excel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                    rows.take(15).forEach { r ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${r.serie} ${r.docNumber} · ${r.docDate}",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = colors.text,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                TextFormatters.money(r.amount),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.text
                            )
                        }
                    }
                    if (rows.size > 15) {
                        Text("... y ${rows.size - 15} documento(s) más.", fontSize = 11.5.sp, color = colors.mutedText)
                    }
                    Spacer(Modifier.height(4.dp))
                    MdPrimaryButton(
                        text = "Copiar Tabla p/ Correo (6 cols)",
                        icon = Icons.Default.ContentCopy,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "cob_modal_copy_html_btn",
                        onClick = {
                            ShareExportHelper.copyHtmlTable(context, "Tabla Cobranza", plain, html)
                            viewModel.notifyToast("Tabla copiada con formato para correo")
                        }
                    )
                    MdSecondaryButton(
                        text = "Copiar p/ Pegar en Excel (9 cols)",
                        icon = Icons.Default.TableChart,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "cob_modal_copy_excel_btn",
                        onClick = {
                            ShareExportHelper.copyPlainText(context, "Cobranza Excel TSV", excelTsv)
                            viewModel.notifyToast("Filas con Proforma copiadas para pegar en Excel")
                        }
                    )
                    MdSecondaryButton(
                        text = "Guardar Archivo .xlsx",
                        icon = Icons.Default.Download,
                        borderColor = colors.primaryBlue,
                        textColor = colors.primaryBlue,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "cob_modal_save_xlsx_btn",
                        onClick = {
                            val sheet = viewModel.buildCobranzaStructuredSheet(rows, tag, "Documentos por cobrar — $tag")
                            val bytes = SpreadsheetEngine.writeXlsxBytes(listOf(sheet))
                            pendingXlsxBytes = bytes
                            saveXlsxLauncher.launch("Cobranza_${tag}_RefaccionesMD_${TextFormatters.todayISO()}.xlsx")
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { attachRowsForModal = null }) { Text("Cerrar", fontWeight = FontWeight.Bold) }
            }
        )
    }

    val quickChips = remember(receivables, cobPeriod) {
        if (cobPeriod == PeriodFilter.ALL) emptyList()
        else receivables.mapNotNull { r ->
            if (r.docDate.isBlank()) null
            else if (cobPeriod == PeriodFilter.DAY) r.docDate else r.docDate.take(7)
        }.distinct().sorted().take(8)
    }

    val legendBanner: @Composable () -> Unit = {
        MdLegendBanner(
            label = "Última carga (Cobranza):",
            value = metadata[MetaKeys.COB_META] ?: "Listo para cargar archivo diario",
            accentColor = colors.primaryBlue
        )
    }

    val subTabBar: @Composable () -> Unit = {
        MdSegmentedTabs(
            options = CobSubTab.entries.map { it to it.label },
            selected = subTab,
            onSelect = { viewModel.setCobSubTab(it) },
            testTagPrefix = "cob_tab"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isWideScreen) {
            legendBanner()
            subTabBar()
        }

        when (subTab) {
            CobSubTab.FILTRO -> {
                val filterCard: @Composable () -> Unit = {
                    MdAccentCard(accentColor = colors.primaryBlue) {
                        MdSegmentedTabs(
                            options = PeriodFilter.entries.map { it to it.label },
                            selected = cobPeriod,
                            onSelect = { viewModel.setCobPeriod(it) },
                            testTagPrefix = "cob_period"
                        )
                        if (cobPeriod != PeriodFilter.ALL) {
                            Spacer(Modifier.height(10.dp))
                            if (cobPeriod == PeriodFilter.DAY) {
                                Text(
                                    "SELECCIONA FECHA O RANGO (HASTA 6 DÍAS)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.mutedText
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = dateStart,
                                        onValueChange = { dateStart = it },
                                        label = { Text("Inicio") },
                                        trailingIcon = {
                                            IconButton(onClick = { showStartPicker = true }) {
                                                Icon(Icons.Default.CalendarToday, contentDescription = stringResource(R.string.cd_pick_date))
                                            }
                                        },
                                        singleLine = true,
                                        colors = mdTextFieldColors(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = dateEnd,
                                        onValueChange = { dateEnd = it },
                                        label = { Text("Fin") },
                                        trailingIcon = {
                                            IconButton(onClick = { showEndPicker = true }) {
                                                Icon(Icons.Default.CalendarToday, contentDescription = stringResource(R.string.cd_pick_date))
                                            }
                                        },
                                        singleLine = true,
                                        colors = mdTextFieldColors(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                MdSecondaryButton(
                                    text = "+ Agregar Día / Rango (máx. 6)",
                                    icon = Icons.Default.Add,
                                    onClick = { viewModel.addCobSelectedDays(dateStart, dateEnd) },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "cob_add_day_btn"
                                )
                                if (selectedDays.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        selectedDays.forEach { d ->
                                            InputChip(
                                                selected = true,
                                                onClick = { viewModel.removeCobSelectedDay(d) },
                                                label = { Text(TextFormatters.formatDisplayDateDMY(d), fontSize = 12.sp) },
                                                trailingIcon = {
                                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_remove_item), modifier = Modifier.size(15.dp))
                                                }
                                            )
                                        }
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = monthVal,
                                    onValueChange = { monthVal = it },
                                    label = { Text("Mes (YYYY-MM)") },
                                    trailingIcon = {
                                        IconButton(onClick = { showStartPicker = true }) {
                                            Icon(Icons.Default.CalendarToday, contentDescription = stringResource(R.string.cd_pick_date))
                                        }
                                    },
                                    singleLine = true,
                                    colors = mdTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (quickChips.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    quickChips.forEach { v ->
                                        AssistChip(
                                            onClick = {
                                                if (cobPeriod == PeriodFilter.DAY) {
                                                    dateStart = v
                                                    dateEnd = v
                                                    viewModel.addCobSelectedDays(v, v)
                                                } else {
                                                    monthVal = v
                                                }
                                            },
                                            label = { Text(if (cobPeriod == PeriodFilter.DAY) "+ $v" else v, fontSize = 12.sp) }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExposedDropdownMenuBox(
                                expanded = serieMenuExpanded,
                                onExpandedChange = { serieMenuExpanded = !serieMenuExpanded },
                                modifier = Modifier.weight(0.95f)
                            ) {
                                OutlinedTextField(
                                    value = if (serieSelected == "ALL") "Todas" else serieSelected,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Serie") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(serieMenuExpanded) },
                                    singleLine = true,
                                    colors = mdTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = serieMenuExpanded,
                                    onDismissRequest = { serieMenuExpanded = false }
                                ) {
                                    listOf("ENTREFAC" to "ENTREFAC", "ALL" to "Todas las series", "ENTREGA" to "ENTREGA", "ENTKTM" to "ENTKTM").forEach { (k, lbl) ->
                                        DropdownMenuItem(
                                            text = { Text(lbl) },
                                            onClick = {
                                                serieSelected = k
                                                serieMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = clientSearch,
                                onValueChange = { clientSearch = it },
                                label = { Text("Cliente") },
                                placeholder = { Text("Cód/Nombre") },
                                singleLine = true,
                                colors = mdTextFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.05f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        MdPrimaryButton(
                            text = "Aplicar Filtro y Generar",
                            onClick = {
                                val dVal = if (cobPeriod == PeriodFilter.MONTH) monthVal else dateStart
                                viewModel.runCobranzaFilter(serieSelected, clientSearch, dVal, dateEnd)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "cob_apply_filter_btn"
                        )
                    }
                }

                val resultsArea: @Composable () -> Unit = {
                    val res = filterResult
                    if (res == null) {
                        MdEmptyState(
                            icon = Icons.Default.ReceiptLong,
                            message = "Configura tus filtros y pulsa Aplicar Filtro y Generar.",
                            subMessage = "Los documentos se ordenan automáticamente de lo más antiguo a lo más nuevo."
                        )
                    } else if (res.allFiltered.isEmpty()) {
                        MdEmptyState(
                            icon = Icons.Default.ReceiptLong,
                            message = "No hay documentos para tus clientes con ese filtro."
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            MdKpiRow(
                                listOf(
                                    KpiMetric("Clientes", res.grouped.size.toString(), colors.text, colors.primaryBlue),
                                    KpiMetric("Documentos", res.allFiltered.size.toString(), colors.text, colors.cyan),
                                    KpiMetric("Total", TextFormatters.money(res.totalAmount), colors.primaryBlue, colors.green)
                                )
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MdSecondaryButton(
                                    text = "Concentrado .xlsx",
                                    icon = Icons.Default.Download,
                                    modifier = Modifier.weight(1f),
                                    testTag = "cob_export_xlsx_btn",
                                    onClick = {
                                        val bytes = viewModel.buildConcentradoXlsxBytes(serieSelected)
                                        if (bytes == null) {
                                            viewModel.notifyToast("No hay documentos para exportar")
                                        } else {
                                            pendingXlsxBytes = bytes
                                            saveXlsxLauncher.launch("Concentrado_PorCobrar_RefaccionesMD_${TextFormatters.todayISO()}.xlsx")
                                        }
                                    }
                                )
                                MdPrimaryButton(
                                    text = "+ Hoja Nueva",
                                    icon = Icons.Default.Add,
                                    modifier = Modifier.weight(1f),
                                    testTag = "cob_add_sheet_btn",
                                    onClick = {
                                        val dVal = if (cobPeriod == PeriodFilter.MONTH) monthVal else dateStart
                                        viewModel.addFilteredDayToConcentrado(serieSelected, dVal)
                                    }
                                )
                            }

                            if (extraSheets.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    extraSheets.forEach { sh ->
                                        InputChip(
                                            selected = true,
                                            onClick = { viewModel.removeConcentradoSheet(sh.tabName) },
                                            label = { Text(sh.tabName, fontSize = 12.sp) },
                                            trailingIcon = {
                                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_remove_item), modifier = Modifier.size(14.dp))
                                            }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MdPrimaryButton(
                                    text = "Tabla p/ Correo",
                                    icon = Icons.Default.TableChart,
                                    modifier = Modifier.weight(1f),
                                    onClick = { attachRowsForModal = "Concentrado" to res.allFiltered }
                                )
                                MdPrimaryButton(
                                    text = "Compartir Listado",
                                    icon = Icons.Default.Share,
                                    containerColor = colors.green,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        ShareExportHelper.shareTextViaAndroidMenu(
                                            context,
                                            res.allWaText,
                                            "Documentos por cobrar · Refacciones MD"
                                        )
                                    }
                                )
                            }

                            res.grouped.forEach { grp ->
                                val waCli = remember(grp) {
                                    "*Estado de entregas por cobrar · Refacciones MD*\nCliente: *${grp.code} - ${grp.name}*\nTotal: *${TextFormatters.money(grp.total)}*\n\n" +
                                        grp.docs.joinToString("\n") { d ->
                                            val refPart = if (d.reference.isNotBlank()) " | Ref: ${d.reference}" else ""
                                            "• ${d.serie} *${d.docNumber}* (${d.docDate}$refPart): ${TextFormatters.money(d.amount)}"
                                        }
                                }
                                MdAccentCard(accentColor = colors.primaryBlue) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(grp.code, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = colors.primaryBlue, fontSize = 13.sp)
                                            Text(grp.name, style = MaterialTheme.typography.titleMedium, color = colors.text)
                                            Text("${grp.docs.size} documento(s) · De lo más antiguo a lo más nuevo", fontSize = 12.sp, color = colors.mutedText)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            TextFormatters.money(grp.total),
                                            fontFamily = BarlowSemiCondensedFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 20.sp,
                                            color = colors.primaryBlue
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    grp.docs.forEach { d ->
                                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 5.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                    Text(d.docNumber, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = colors.text)
                                                    Text("· ${d.docDate}", fontSize = 12.sp, color = colors.mutedText)
                                                }
                                                if (d.reference.isNotBlank()) {
                                                    val isMdv = d.reference.startsWith("MDVOR", ignoreCase = true)
                                                    Text(
                                                        text = if (isMdv) d.reference else "Ref: ${d.reference}",
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = if (isMdv) FontWeight.ExtraBold else FontWeight.Normal,
                                                        fontSize = 12.sp,
                                                        color = if (isMdv) colors.mdvor else colors.mutedText
                                                    )
                                                }
                                                val extraBadge = TextFormatters.formatExtraColsBadge(d.extraCols)
                                                if (extraBadge.isNotEmpty()) {
                                                    Spacer(Modifier.height(3.dp))
                                                    MdStatusBadge(extraBadge, BadgeTone.INFO)
                                                }
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                TextFormatters.money(d.amount),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = colors.text
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        MdSecondaryButton(
                                            text = "Imagen",
                                            icon = Icons.Default.Image,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                val bmp = CardImageRenderer.renderCobranzaCliente(
                                                    context = context,
                                                    code = grp.code,
                                                    title = grp.name,
                                                    totalHighlight = TextFormatters.money(grp.total),
                                                    docs = grp.docs.map { doc ->
                                                        CobranzaDocPngItem(
                                                            serie = doc.serie,
                                                            entrega = doc.docNumber,
                                                            cliente = grp.name,
                                                            monto = TextFormatters.money(doc.amount),
                                                            fecha = doc.docDate,
                                                            referencia = doc.reference
                                                        )
                                                    },
                                                    userSignature = viewModel.getActiveUserSignature()
                                                )
                                                viewModel.showImagePreview(
                                                    ImagePreviewDialogState(
                                                        title = "Cobranza · ${grp.code}",
                                                        fileBaseName = "Cobranza_${grp.code}",
                                                        bitmap = bmp,
                                                        enablePdfExport = true
                                                    )
                                                )
                                            }
                                        )
                                        MdSecondaryButton(
                                            text = "Tabla",
                                            icon = Icons.Default.TableChart,
                                            modifier = Modifier.weight(1f),
                                            onClick = { attachRowsForModal = grp.code to grp.docs }
                                        )
                                        MdPrimaryButton(
                                            text = "Compartir",
                                            icon = Icons.Default.Share,
                                            containerColor = colors.green,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                ShareExportHelper.shareTextViaAndroidMenu(
                                                    context,
                                                    waCli,
                                                    "Cobranza · ${grp.code} - ${grp.name}"
                                                )
                                            }
                                        )
                                    }
                                }
                            }

                            MdAccentCard(accentColor = colors.cyan) {
                                MdSectionHeader(title = "Listado Simple (Más antiguo a más nuevo)")
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = res.simpleListText,
                                    onValueChange = {},
                                    readOnly = true,
                                    minLines = 3,
                                    maxLines = 7,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    colors = mdTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                MdSecondaryButton(
                                    text = "Copiar Listado Simple",
                                    icon = Icons.Default.ContentCopy,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        ShareExportHelper.copyPlainText(context, "Cobranza Simple", res.simpleListText)
                                        viewModel.notifyToast("Listado simple copiado")
                                    }
                                )
                            }
                        }
                    }
                }

                if (isWideScreen) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(0.42f).verticalScroll(rememberScrollState())) { filterCard() }
                        Column(modifier = Modifier.weight(0.58f).verticalScroll(rememberScrollState())) { resultsArea() }
                    }
                } else {
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        legendBanner()
                        subTabBar()
                        filterCard()
                        resultsArea()
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }

            CobSubTab.CORREO -> {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isWideScreen) {
                        legendBanner()
                        subTabBar()
                    }
                    MdAccentCard(accentColor = colors.purple) {
                        MdSectionHeader(
                            title = "Tabla limpia para Outlook / Gmail",
                            trailing = { MdStatusBadge("Sin Fecha vencimiento", BadgeTone.INFO) }
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Pega filas tabuladas desde Excel (sin encabezados). Se omite automáticamente Fecha de vencimiento y se formatea según la modalidad de pago.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "MODALIDAD DE PAGO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.mutedText
                        )
                        Spacer(Modifier.height(4.dp))
                        MdSegmentedTabs(
                            options = MailPayMode.entries.map { it to it.label },
                            selected = mailPayMode,
                            onSelect = { viewModel.setMailPayMode(it, mailPasteInput) },
                            testTagPrefix = "mail_paymode"
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = mailPasteInput,
                            onValueChange = { mailPasteInput = it },
                            label = { Text("Pega las filas desde Excel (tabuladas)") },
                            minLines = 4,
                            maxLines = 7,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            colors = mdTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mail_paste_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MdPrimaryButton(
                                text = "Generar Tabla",
                                onClick = { viewModel.buildMailTableFromPaste(mailPasteInput) },
                                modifier = Modifier.weight(1f),
                                testTag = "mail_generate_btn"
                            )
                            MdSecondaryButton(
                                text = "Limpiar",
                                onClick = {
                                    mailPasteInput = ""
                                    viewModel.clearMailTable()
                                },
                                modifier = Modifier.weight(0.75f)
                            )
                        }
                    }

                    mailTableResult?.let { tbl ->
                        val footerLabel = if (tbl.payMode == MailPayMode.PER_DOC) {
                            "TOTAL GENERAL (${tbl.rows.size} PAGOS)"
                        } else {
                            "TOTAL UN SOLO PAGO"
                        }
                        MdAccentCard(accentColor = colors.green) {
                            MdSectionHeader(
                                title = "Vista Previa (${tbl.rows.size} filas)",
                                trailing = { MdStatusBadge("Total: ${TextFormatters.money(tbl.total)}", BadgeTone.OK) }
                            )
                            Spacer(Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            ) {
                                // Header row
                                Row(modifier = Modifier.background(colors.navyTopBar)) {
                                    tbl.headers.forEachIndexed { ci, h ->
                                        Text(
                                            text = h,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = if (ci == 5) TextAlign.End else TextAlign.Start,
                                            modifier = Modifier.width(if (ci == 1) 170.dp else 115.dp).padding(8.dp)
                                        )
                                    }
                                }
                                // Data rows
                                tbl.rows.forEachIndexed { ri, row ->
                                    Row(
                                        modifier = Modifier.background(
                                            if (tbl.payMode == MailPayMode.SINGLE && ri % 2 == 1) colors.surfaceSubtle else colors.surface
                                        )
                                    ) {
                                        row.forEachIndexed { ci, cell ->
                                            val isMdv = ci == 6 && cell.startsWith("MDVOR", ignoreCase = true)
                                            Text(
                                                text = cell,
                                                color = if (isMdv) colors.mdvor else colors.text,
                                                fontWeight = if (isMdv || ci == 5) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = if (ci == 5) TextAlign.End else TextAlign.Start,
                                                modifier = Modifier.width(if (ci == 1) 170.dp else 115.dp).padding(horizontal = 8.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                    if (tbl.payMode == MailPayMode.PER_DOC) {
                                        val docLbl = tbl.docNumbers.getOrNull(ri)?.ifBlank { "${ri + 1}" } ?: "${ri + 1}"
                                        val amt = tbl.itemAmounts.getOrElse(ri) { 0.0 }
                                        Row(modifier = Modifier.background(colors.surfaceSubtle)) {
                                            Text(
                                                text = "SUBTOTAL PAGO ENTREGA $docLbl",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                color = colors.mutedText,
                                                textAlign = TextAlign.End,
                                                modifier = Modifier.width(115.dp * 4 + 170.dp).padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                            Text(
                                                text = TextFormatters.money(amt),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp,
                                                color = colors.primaryBlue,
                                                textAlign = TextAlign.End,
                                                modifier = Modifier.width(115.dp).padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                            Spacer(Modifier.width(115.dp))
                                        }
                                        if (ri < tbl.rows.lastIndex) {
                                            Box(
                                                modifier = Modifier
                                                    .width(115.dp * 6 + 170.dp)
                                                    .height(8.dp)
                                                    .background(colors.border)
                                            )
                                        }
                                    }
                                }
                                // Footer Total row
                                Row(modifier = Modifier.background(colors.cyanSoft)) {
                                    Text(
                                        text = footerLabel,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        color = colors.text,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.width(115.dp * 4 + 170.dp).padding(8.dp)
                                    )
                                    Text(
                                        text = TextFormatters.money(tbl.total),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.5.sp,
                                        color = colors.primaryBlue,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.width(115.dp).padding(8.dp)
                                    )
                                    Spacer(Modifier.width(115.dp))
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MdPrimaryButton(
                                    text = "Copiar p/ Correo",
                                    icon = Icons.Default.ContentCopy,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        ShareExportHelper.copyHtmlTable(context, "Tabla Correo", tbl.plainText, tbl.htmlTable)
                                        viewModel.notifyToast("Tabla copiada con formato — pégala en tu correo")
                                    }
                                )
                                MdSecondaryButton(
                                    text = "Guardar .xlsx",
                                    icon = Icons.Default.Download,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val bytes = viewModel.buildMailTableXlsxBytes()
                                        if (bytes != null) {
                                            pendingXlsxBytes = bytes
                                            saveXlsxLauncher.launch("Tabla_Correo_RefaccionesMD_${TextFormatters.todayISO()}.xlsx")
                                        }
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}
