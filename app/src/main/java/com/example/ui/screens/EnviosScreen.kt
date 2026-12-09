package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.MetaKeys
import com.example.data.TextFormatters
import com.example.export.CardImageRenderer
import com.example.export.ShareExportHelper
import com.example.ui.EnvGroupView
import com.example.ui.ImagePreviewDialogState
import com.example.ui.MdSuiteViewModel
import com.example.ui.PeriodFilter
import com.example.ui.components.BadgeTone
import com.example.ui.components.MdAccentCard
import com.example.ui.components.MdDatePickerModal
import com.example.ui.components.MdEmptyState
import com.example.ui.components.MdLegendBanner
import com.example.ui.components.MdPrimaryButton
import com.example.ui.components.MdSecondaryButton
import com.example.ui.components.MdSegmentedTabs
import com.example.ui.components.MdStatusBadge
import com.example.ui.components.mdTextFieldColors
import com.example.ui.theme.MdSuiteTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnviosScreen(
    viewModel: MdSuiteViewModel,
    isWideScreen: Boolean
) {
    val colors = MdSuiteTheme.colors
    val context = LocalContext.current

    val metadata by viewModel.metadata.collectAsStateWithLifecycle()
    val shipments by viewModel.shipments.collectAsStateWithLifecycle()
    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val envPeriod by viewModel.envPeriod.collectAsStateWithLifecycle()
    val envCarrier by viewModel.envCarrier.collectAsStateWithLifecycle()
    val filterApplied by viewModel.envFilterApplied.collectAsStateWithLifecycle()
    val groups by viewModel.envGroups.collectAsStateWithLifecycle()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var dateVal by rememberSaveable { mutableStateOf(TextFormatters.todayISO()) }
    var monthVal by rememberSaveable { mutableStateOf(TextFormatters.currentMonthYM()) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        MdDatePickerModal(
            title = if (envPeriod == PeriodFilter.MONTH) "Selecciona un día del mes" else "Selecciona día de envío",
            onDateSelectedISO = { iso ->
                if (envPeriod == PeriodFilter.MONTH) monthVal = iso.take(7) else dateVal = iso
                viewModel.markEnvFilterDirty()
            },
            onDismiss = { showDatePicker = false }
        )
    }

    val quickChips = remember(shipments, clients, envPeriod) {
        if (envPeriod == PeriodFilter.ALL) emptyList()
        else {
            val clientSet = clients.map { it.code }.toSet()
            viewModel.getSemesterShipments()
                .filter { it.shipDate.isNotBlank() && it.clientCode in clientSet }
                .map { if (envPeriod == PeriodFilter.DAY) it.shipDate else it.shipDate.take(7) }
                .distinct()
                .sortedDescending()
                .take(7)
        }
    }

    val carriers = listOf(
        "ALL" to "Todas",
        "PAQUETE EXPRESS" to "Paquete Express",
        "ESTRELLA" to "Estrella",
        "ESTAFETA" to "Estafeta"
    )

    val filterCard: @Composable () -> Unit = {
        MdAccentCard(accentColor = colors.cyan) {
            Text(
                text = "Solo se procesa información del último semestre. No se genera listado hasta aplicar el filtro.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText
            )
            Spacer(Modifier.height(10.dp))
            MdSegmentedTabs(
                options = listOf(
                    PeriodFilter.ALL to "TODO (SEM.)",
                    PeriodFilter.DAY to "POR DÍA",
                    PeriodFilter.MONTH to "POR MES"
                ),
                selected = envPeriod,
                onSelect = { viewModel.setEnvPeriod(it) },
                testTagPrefix = "env_period"
            )
            if (envPeriod != PeriodFilter.ALL) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = if (envPeriod == PeriodFilter.MONTH) monthVal else dateVal,
                    onValueChange = {
                        if (envPeriod == PeriodFilter.MONTH) monthVal = it else dateVal = it
                        viewModel.markEnvFilterDirty()
                    },
                    label = { Text(if (envPeriod == PeriodFilter.MONTH) "Mes de envío (YYYY-MM)" else "Día de envío (YYYY-MM-DD)") },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.CalendarToday, contentDescription = stringResource(R.string.cd_pick_date))
                        }
                    },
                    singleLine = true,
                    colors = mdTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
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
                                    if (envPeriod == PeriodFilter.MONTH) monthVal = v else dateVal = v
                                    viewModel.markEnvFilterDirty()
                                },
                                label = { Text(v, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    viewModel.markEnvFilterDirty()
                },
                label = { Text("Buscar cliente, destinatario, guía o entrega (PL- / E-)") },
                placeholder = { Text("Ej. C000339, 5151069, 190407, Motoshop...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                colors = mdTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("env_search_input")
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                carriers.forEach { (key, lbl) ->
                    val selected = envCarrier == key
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setEnvCarrier(key) },
                        label = { Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        border = BorderStroke(1.dp, if (selected) colors.primaryBlue else colors.border),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.primaryBlue,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("env_carrier_$key")
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            MdPrimaryButton(
                text = "Aplicar Filtro y Generar Envíos",
                icon = Icons.Default.LocalShipping,
                onClick = {
                    val dVal = if (envPeriod == PeriodFilter.MONTH) monthVal else dateVal
                    viewModel.applyEnviosFilter(searchQuery, dVal)
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "env_apply_filter_btn"
            )
        }
    }

    val resultsArea: @Composable () -> Unit = {
        if (!filterApplied) {
            MdEmptyState(
                icon = Icons.Default.LocalShipping,
                message = "Configura tus filtros y pulsa Aplicar Filtro y Generar Envíos para ver los resultados del último semestre."
            )
        } else if (groups.isEmpty()) {
            MdEmptyState(
                icon = Icons.Default.LocalShipping,
                message = "No se encontraron guías del último semestre con ese filtro."
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                groups.forEach { grp ->
                    EnvGroupCard(
                        group = grp,
                        onImage = { lines, highlight ->
                            val bmp = CardImageRenderer.renderGenericCard(
                                context = context,
                                code = grp.clientCode,
                                title = grp.clientName,
                                highlight = highlight,
                                lines = lines,
                                userSignature = viewModel.getActiveUserSignature()
                            )
                            viewModel.showImagePreview(
                                ImagePreviewDialogState("Envíos · ${grp.clientCode}", "Envios_${grp.clientCode}", bmp)
                            )
                        },
                        onCopy = { txt, isMulti ->
                            ShareExportHelper.copyPlainText(context, "Guía Refacciones MD", txt)
                            viewModel.notifyToast(if (isMulti) "Guías copiadas" else "Guía copiada")
                        },
                        onShare = { txt ->
                            ShareExportHelper.shareTextViaAndroidMenu(
                                context,
                                txt,
                                "Guía de envío · ${grp.clientCode} - ${grp.clientName}"
                            )
                        }
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isWideScreen) {
            MdLegendBanner(
                label = "Última carga (Envíos):",
                value = metadata[MetaKeys.ENV_META] ?: "Estrella · Estafeta · Paquete Express · Último semestre",
                accentColor = colors.cyan
            )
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
                MdLegendBanner(
                    label = "Última carga (Envíos):",
                    value = metadata[MetaKeys.ENV_META] ?: "Estrella · Estafeta · Paquete Express · Último semestre",
                    accentColor = colors.cyan
                )
                filterCard()
                resultsArea()
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EnvGroupCard(
    group: EnvGroupView,
    onImage: (lines: List<String>, highlight: String) -> Unit,
    onCopy: (text: String, isMulti: Boolean) -> Unit,
    onShare: (text: String) -> Unit
) {
    val colors = MdSuiteTheme.colors
    val isMulti = group.items.size > 1

    val waText = remember(group) {
        buildList {
            add("*${if (isMulti) "Guías de envío Refacciones MD" else "Guía de envío Refacciones MD"}*")
            add("Cliente: *${group.clientCode} - ${group.clientName}*")
            if (group.recipients.isNotEmpty()) add("Destinatario: *${group.recipients.joinToString(" / ")}*")
            val boxTxt = if (group.hasBoxes) " · Total: *${group.totalBoxes} ${if (group.totalBoxes == 1) "caja" else "cajas"}*" else ""
            add("Fecha: *${group.date}*$boxTxt")
            add("")
            group.items.forEachIndexed { idx, it ->
                val prefix = if (isMulti) "${idx + 1}. " else "• "
                val parts = mutableListOf("*${it.carrier}*", "Guía: *${it.guide}*")
                if (it.tracking.isNotBlank() && it.tracking != it.guide) parts.add("Rastreo: *${it.tracking}*")
                if (it.dest.isNotBlank() && group.recipients.size > 1) parts.add("Dest: ${it.dest}")
                if (it.entrega.isNotBlank()) parts.add("Entrega: *${it.entrega}*")
                else if (it.ref.isNotBlank()) parts.add("Ref: ${it.ref}")
                if (it.boxes > 0) parts.add("${it.boxes} ${if (it.boxes == 1) "caja" else "cajas"}")
                add(prefix + parts.joinToString(" | "))
            }
        }.joinToString("\n")
    }

    MdAccentCard(accentColor = colors.cyan) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            group.carriers.forEach { c -> MdStatusBadge(c, BadgeTone.INFO) }
            MdStatusBadge(group.date, BadgeTone.NEUTRAL)
            if (isMulti) MdStatusBadge("${group.items.size} guías agrupadas", BadgeTone.WARN)
            if (group.hasBoxes) MdStatusBadge("${group.totalBoxes} ${if (group.totalBoxes == 1) "caja" else "cajas"}", BadgeTone.OK)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${group.clientCode} · ${group.clientName}",
            style = MaterialTheme.typography.titleMedium,
            color = colors.text
        )
        if (group.recipients.isNotEmpty()) {
            Text(
                text = "Destinatario: ${group.recipients.joinToString(" / ")}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText
            )
        }

        Spacer(Modifier.height(8.dp))
        group.items.forEachIndexed { idx, it ->
            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val rastPart = if (it.tracking.isNotBlank() && it.tracking != it.guide) " · Rastreo: ${it.tracking}" else ""
                    Text(
                        text = "${if (isMulti) "${idx + 1}. " else ""}Guía: ${it.guide}$rastPart",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = colors.primaryBlue
                    )
                    val detailParts = buildList {
                        add(it.carrier)
                        if (it.dest.isNotBlank()) add("Dest: ${it.dest}")
                        if (it.entrega.isNotBlank()) add("Entrega: ${it.entrega}")
                        else if (it.ref.isNotBlank()) add("Ref: ${it.ref}")
                        if (it.pl.isNotBlank() && it.entrega.isNotBlank()) add(it.pl)
                        if (it.boxes > 0) add("${it.boxes} ${if (it.boxes == 1) "caja" else "cajas"}")
                    }
                    Text(
                        text = detailParts.joinToString(" · "),
                        fontSize = 12.sp,
                        color = colors.mutedText
                    )
                    if (it.extraBadge.isNotEmpty()) {
                        Spacer(Modifier.height(3.dp))
                        MdStatusBadge(it.extraBadge, BadgeTone.INFO)
                    }
                }
                Spacer(Modifier.width(8.dp))
                MdStatusBadge(it.status, BadgeTone.OK)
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
                    val imgLines = buildList {
                        if (group.recipients.isNotEmpty()) add("Dest: ${group.recipients.joinToString(" / ")}")
                        group.items.forEachIndexed { idx, it ->
                            val numTag = if (isMulti) "#${idx + 1} " else ""
                            val entPart = if (it.entrega.isNotBlank()) " · Ent: ${it.entrega}" else if (it.ref.isNotBlank()) " · ${it.ref}" else ""
                            val cajPart = if (it.boxes > 0) " · ${it.boxes} ${if (it.boxes == 1) "caja" else "cajas"}" else ""
                            add("$numTag${it.carrier}: ${it.guide}$entPart$cajPart")
                            if (it.dest.isNotBlank() && group.recipients.size > 1) add("   Destinatario: ${it.dest}")
                            if (it.tracking.isNotBlank() && it.tracking != it.guide) add("   Rastreo: ${it.tracking} · Estatus: ${it.status}")
                        }
                    }
                    val hl = "${group.date} · ${group.items.size} ${if (group.items.size == 1) "guía" else "guías"}" +
                        if (group.hasBoxes) " (${group.totalBoxes} ${if (group.totalBoxes == 1) "caja" else "cajas"})" else ""
                    onImage(imgLines, hl)
                }
            )
            MdSecondaryButton(
                text = "Copiar",
                icon = Icons.Default.ContentCopy,
                modifier = Modifier.weight(1f),
                onClick = { onCopy(waText, isMulti) }
            )
            MdPrimaryButton(
                text = "Compartir",
                icon = Icons.Default.Share,
                containerColor = colors.green,
                modifier = Modifier.weight(1f),
                onClick = { onShare(waText) }
            )
        }
    }
}
