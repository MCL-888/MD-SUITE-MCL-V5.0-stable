package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.TextFormatters
import com.example.export.AnalyticsPngRow
import com.example.export.CardImageRenderer
import com.example.export.ShareExportHelper
import com.example.ui.CliAnalyticsMode
import com.example.ui.CliPurchaseLevel
import com.example.ui.ImagePreviewDialogState
import com.example.ui.LinkedClientMetric
import com.example.ui.MdSuiteViewModel
import com.example.ui.components.BadgeTone
import com.example.ui.components.KpiMetric
import com.example.ui.components.MdAccentCard
import com.example.ui.components.MdEmptyState
import com.example.ui.components.MdKpiRow
import com.example.ui.components.MdPrimaryButton
import com.example.ui.components.MdSecondaryButton
import com.example.ui.components.MdSectionHeader
import com.example.ui.components.MdStatusBadge
import com.example.ui.components.MdSubCard
import com.example.ui.theme.BarlowSemiCondensedFamily
import com.example.ui.theme.MdSuiteTheme
import kotlin.math.roundToInt

@Composable
fun ClientesScreen(
    viewModel: MdSuiteViewModel,
    isWideScreen: Boolean
) {
    val colors = MdSuiteTheme.colors
    val context = LocalContext.current

    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val sales by viewModel.sales.collectAsStateWithLifecycle()
    val metadata by viewModel.metadata.collectAsStateWithLifecycle()

    val periodLabel = remember(metadata) { viewModel.getVentasPeriodLabel() }
    val userSignature = viewModel.getActiveUserSignature()

    val linkedMetrics = remember(clients, sales) { viewModel.getLinkedClientMetrics() }
    val totalPortfolioFact = remember(linkedMetrics) { linkedMetrics.sumOf { it.facturado } }

    var activeMode by rememberSaveable { mutableStateOf(CliAnalyticsMode.NONE) }
    var selectedType by rememberSaveable { mutableStateOf("ALL") }
    var selectedState by rememberSaveable { mutableStateOf("ALL") }
    var selectedLevel by rememberSaveable { mutableStateOf(CliPurchaseLevel.ALL) }

    val distinctTypes = remember(linkedMetrics) {
        linkedMetrics.map { it.client.clientType.ifBlank { "SIN CLASIFICAR" } }.distinct().sorted()
    }
    val distinctStates = remember(linkedMetrics) {
        linkedMetrics.map { it.client.state.ifBlank { "SIN ESTADO" } }.distinct().sorted()
    }

    val displayedMetrics = remember(linkedMetrics, activeMode, selectedType, selectedState, selectedLevel) {
        when (activeMode) {
            CliAnalyticsMode.NONE -> emptyList()
            CliAnalyticsMode.TOP -> linkedMetrics
                .filter { it.facturado > 50_000.0 }
                .sortedByDescending { it.facturado }
            CliAnalyticsMode.TYPE -> linkedMetrics
                .filter { selectedType == "ALL" || it.client.clientType.ifBlank { "SIN CLASIFICAR" } == selectedType }
                .sortedWith(compareBy<LinkedClientMetric> { it.client.clientType }.thenByDescending { it.facturado })
            CliAnalyticsMode.GEO -> linkedMetrics
                .filter { selectedState == "ALL" || it.client.state.ifBlank { "SIN ESTADO" } == selectedState }
                .sortedWith(compareBy<LinkedClientMetric> { it.client.state }.thenByDescending { it.facturado })
            CliAnalyticsMode.LEVELS -> linkedMetrics
                .filter { m ->
                    when (selectedLevel) {
                        CliPurchaseLevel.ALL -> true
                        CliPurchaseLevel.LT_5K -> m.facturado < 5_000.0
                        CliPurchaseLevel.BETWEEN_5K_50K -> m.facturado in 5_000.0..50_000.0
                        CliPurchaseLevel.GT_50K -> m.facturado > 50_000.0
                    }
                }
                .sortedByDescending { it.facturado }
        }
    }

    val filteredFactSum = remember(displayedMetrics) { displayedMetrics.sumOf { it.facturado } }
    val filteredObjSum = remember(displayedMetrics) { displayedMetrics.sumOf { it.objetivo } }

    val sectionTitle = remember(activeMode, selectedType, selectedState, selectedLevel) {
        when (activeMode) {
            CliAnalyticsMode.NONE -> "Análisis de Cartera"
            CliAnalyticsMode.TOP -> "Clientes Top (> $50,000)"
            CliAnalyticsMode.TYPE -> if (selectedType == "ALL") "Por Tipo de Clientes (Todos)" else "Tipo: $selectedType"
            CliAnalyticsMode.GEO -> if (selectedState == "ALL") "Por Estado y Municipio (Todos)" else "Estado: $selectedState"
            CliAnalyticsMode.LEVELS -> "Niveles: ${selectedLevel.label}"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 18.dp)
    ) {
        item(key = "cli_header_card") {
            MdAccentCard(accentColor = colors.primaryBlue) {
                MdSectionHeader(
                    title = "Análisis de Cartera de Clientes",
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MdStatusBadge("${clients.size} clientes", BadgeTone.OK)
                            MdStatusBadge(periodLabel, BadgeTone.INFO)
                        }
                    }
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Vinculado automáticamente con el reporte de Ventas cargado. El editor de Cartera Asignada se encuentra ahora en la pestaña Cargas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        CliAnalyticsMode.TOP,
                        CliAnalyticsMode.TYPE,
                        CliAnalyticsMode.GEO,
                        CliAnalyticsMode.LEVELS
                    ).forEach { mode ->
                        FilterChip(
                            selected = activeMode == mode,
                            onClick = {
                                activeMode = if (activeMode == mode) CliAnalyticsMode.NONE else mode
                            },
                            label = { Text(mode.label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.testTag("cli_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                // Dynamic secondary filters
                if (activeMode == CliAnalyticsMode.TYPE) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedType == "ALL",
                            onClick = { selectedType = "ALL" },
                            label = { Text("Todos", fontSize = 12.sp) }
                        )
                        distinctTypes.forEach { t ->
                            FilterChip(
                                selected = selectedType == t,
                                onClick = { selectedType = t },
                                label = { Text(t, fontSize = 12.sp) }
                            )
                        }
                    }
                } else if (activeMode == CliAnalyticsMode.GEO) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedState == "ALL",
                            onClick = { selectedState = "ALL" },
                            label = { Text("Todos", fontSize = 12.sp) }
                        )
                        distinctStates.forEach { st ->
                            FilterChip(
                                selected = selectedState == st,
                                onClick = { selectedState = st },
                                label = { Text(st, fontSize = 12.sp) }
                            )
                        }
                    }
                } else if (activeMode == CliAnalyticsMode.LEVELS) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CliPurchaseLevel.entries.forEach { lvl ->
                            FilterChip(
                                selected = selectedLevel == lvl,
                                onClick = { selectedLevel = lvl },
                                label = { Text(lvl.label, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }
        }

        if (activeMode == CliAnalyticsMode.NONE) {
            item(key = "cli_empty_idle") {
                MdEmptyState(
                    icon = Icons.Default.Insights,
                    message = "Selecciona un filtro de análisis arriba para consultar tu cartera.",
                    subMessage = "Puedes filtrar por Cliente Top, Tipo de Cliente, Estado/Municipio o Niveles de Compra con cifras en vivo de Ventas."
                )
            }
        } else {
            item(key = "cli_kpis") {
                MdKpiRow(
                    listOf(
                        KpiMetric("Clientes", displayedMetrics.size.toString(), colors.text, colors.primaryBlue),
                        KpiMetric("Facturado", TextFormatters.money(filteredFactSum), colors.greenText, colors.green),
                        KpiMetric(
                            "Participación",
                            "${if (totalPortfolioFact > 0.0) ((filteredFactSum / totalPortfolioFact) * 100.0).roundToInt() else 0}%",
                            colors.primaryBlue,
                            colors.cyan
                        )
                    )
                )
            }

            if (displayedMetrics.isEmpty()) {
                item(key = "cli_empty_nomatch") {
                    MdEmptyState(
                        icon = Icons.Default.Groups,
                        message = "No hay clientes que coincidan con este filtro."
                    )
                }
            } else {
                item(key = "cli_export_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MdSecondaryButton(
                            text = "Generar Imagen PNG",
                            icon = Icons.Default.Image,
                            modifier = Modifier.weight(1f),
                            testTag = "cli_export_png_btn",
                            onClick = {
                                val pngRows = buildAnalyticsPngRows(
                                    mode = activeMode,
                                    metrics = displayedMetrics,
                                    totalPortfolioFact = totalPortfolioFact
                                )
                                val bmp = CardImageRenderer.renderClientesAnalytics(
                                    context = context,
                                    sectionTitle = sectionTitle,
                                    subtitle = "$periodLabel · ${displayedMetrics.size} clientes",
                                    rows = pngRows,
                                    userSignature = userSignature
                                )
                                viewModel.showImagePreview(
                                    ImagePreviewDialogState(
                                        title = sectionTitle,
                                        fileBaseName = "Clientes_${activeMode.name}",
                                        bitmap = bmp,
                                        enablePdfExport = true
                                    )
                                )
                            }
                        )
                        MdPrimaryButton(
                            text = "Compartir",
                            icon = Icons.Default.Share,
                            containerColor = colors.green,
                            modifier = Modifier.weight(1f),
                            testTag = "cli_share_wa_btn",
                            onClick = {
                                val header = "*$sectionTitle · Refacciones MD ($periodLabel)*\nClientes: *${displayedMetrics.size}* · Total: *${TextFormatters.money(filteredFactSum)}* (Obj: ${TextFormatters.money(filteredObjSum)})\n\n"
                                val body = displayedMetrics.take(40).mapIndexed { idx, m ->
                                    val share = if (totalPortfolioFact > 0) ((m.facturado / totalPortfolioFact) * 100.0).roundToInt() else 0
                                    val av = if (m.objetivo > 0) " · Avance ${m.pct}%" else ""
                                    "${idx + 1}. *${m.client.code} - ${m.client.name}* · ${TextFormatters.money(m.facturado)} ($share%$av)"
                                }.joinToString("\n")
                                ShareExportHelper.shareTextViaAndroidMenu(
                                    context,
                                    header + body,
                                    "$sectionTitle · Refacciones MD"
                                )
                            }
                        )
                    }
                }

                itemsIndexed(displayedMetrics, key = { _, item -> item.client.code }) { idx, m ->
                    LinkedClientMetricCard(
                        rank = idx + 1,
                        metric = m,
                        totalPortfolioFact = totalPortfolioFact,
                        isWideScreen = isWideScreen
                    )
                }
            }
        }
    }
}

private fun buildAnalyticsPngRows(
    mode: CliAnalyticsMode,
    metrics: List<LinkedClientMetric>,
    totalPortfolioFact: Double
): List<AnalyticsPngRow> {
    if (mode == CliAnalyticsMode.TYPE || mode == CliAnalyticsMode.GEO) {
        val grouped = if (mode == CliAnalyticsMode.TYPE) {
            metrics.groupBy { it.client.clientType.ifBlank { "SIN CLASIFICAR" } }
        } else {
            metrics.groupBy { it.client.state.ifBlank { "SIN ESTADO" } }
        }
        return buildList {
            grouped.entries
                .sortedByDescending { e -> e.value.sumOf { it.facturado } }
                .forEach { (grpName, list) ->
                    val grpSum = list.sumOf { it.facturado }
                    add(
                        AnalyticsPngRow(
                            isGroupHeader = true,
                            label = "$grpName (${list.size})",
                            rightVal = TextFormatters.money(grpSum)
                        )
                    )
                    list.sortedByDescending { it.facturado }.forEach { m ->
                        add(
                            AnalyticsPngRow(
                                codeLine = "${m.client.code} · ${if (mode == CliAnalyticsMode.TYPE) m.client.state else m.client.municipality}",
                                nameLine = m.client.name,
                                subLine = if (m.objetivo > 0) "Obj: ${TextFormatters.money(m.objetivo)} · Falta: ${TextFormatters.money(m.falta)}" else m.client.clientType,
                                rightTop = TextFormatters.money(m.facturado),
                                rightMid = if (m.objetivo > 0) "${m.pct}% avance" else ""
                            )
                        )
                    }
                }
        }
    }

    return metrics.mapIndexed { idx, m ->
        val share = if (totalPortfolioFact > 0.0) ((m.facturado / totalPortfolioFact) * 100.0).roundToInt() else 0
        AnalyticsPngRow(
            codeLine = "#${idx + 1} · ${m.client.code} · $share% cartera",
            nameLine = m.client.name,
            subLine = "${m.client.clientType} · ${m.client.state} (${m.client.municipality})",
            rightTop = TextFormatters.money(m.facturado),
            rightMid = if (m.objetivo > 0) "${m.pct}% · Obj ${TextFormatters.money(m.objetivo)}" else "$share% cartera"
        )
    }
}

@Composable
private fun LinkedClientMetricCard(
    rank: Int,
    metric: LinkedClientMetric,
    totalPortfolioFact: Double,
    isWideScreen: Boolean
) {
    val colors = MdSuiteTheme.colors
    val sharePct = if (totalPortfolioFact > 0.0) ((metric.facturado / totalPortfolioFact) * 100.0).roundToInt() else 0
    val accent = when {
        metric.facturado > 50_000.0 -> colors.green
        metric.facturado >= 5_000.0 -> colors.cyan
        else -> colors.amber
    }

    MdAccentCard(accentColor = accent, contentPadding = PaddingValues(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "#$rank · ${metric.client.code}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = colors.primaryBlue
                    )
                    MdStatusBadge("$sharePct% cartera", BadgeTone.INFO)
                    if (metric.branchCount > 1) {
                        MdStatusBadge("${metric.branchCount} suc.", BadgeTone.NEUTRAL)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(metric.client.name, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = colors.text)
                Text(
                    "${metric.client.clientType} · ${metric.client.state} (${metric.client.municipality})",
                    fontSize = 12.sp,
                    color = colors.mutedText
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (metric.hasSalesData) "FACTURADO" else "PROM. BASE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.mutedText
                )
                Text(
                    TextFormatters.money(metric.facturado),
                    fontFamily = BarlowSemiCondensedFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (isWideScreen) 19.sp else 17.5.sp,
                    color = colors.primaryBlue
                )
            }
        }

        if (metric.objetivo > 0.0) {
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = colors.border)
            Spacer(Modifier.height(6.dp))
            MdSubCard(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Objetivo: ${TextFormatters.money(metric.objetivo)}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.mutedText
                    )
                    Text(
                        if (metric.falta > 0) "Falta: ${TextFormatters.money(metric.falta)}" else "Meta alcanzada",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (metric.falta > 0) colors.redText else colors.greenText
                    )
                    Text(
                        "${metric.pct}%",
                        fontFamily = BarlowSemiCondensedFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = colors.primaryBlue
                    )
                }
            }
        }
    }
}
