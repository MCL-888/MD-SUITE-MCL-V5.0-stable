package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.MetaKeys
import com.example.data.TextFormatters
import com.example.data.db.SalesEntity
import com.example.export.CardImageRenderer
import com.example.export.DesgloseRowPng
import com.example.export.ShareExportHelper
import com.example.export.VentasBranchPngItem
import com.example.export.VentasGroupPngData
import com.example.export.VentasSummaryRowPng
import com.example.ui.DesgloseCatFilter
import com.example.ui.DesgloseClientGroup
import com.example.ui.DesgloseSortField
import com.example.ui.ImagePreviewDialogState
import com.example.ui.MdSuiteViewModel
import com.example.ui.VenAmountFilter
import com.example.ui.VenCustomOp
import com.example.ui.VenSubTab
import com.example.ui.VentasClientGroup
import com.example.ui.components.BadgeTone
import com.example.ui.components.KpiMetric
import com.example.ui.components.MdAccentCard
import com.example.ui.components.MdClientDropdown
import com.example.ui.components.MdEmptyState
import com.example.ui.components.MdKpiRow
import com.example.ui.components.MdLegendBanner
import com.example.ui.components.MdPrimaryButton
import com.example.ui.components.MdSecondaryButton
import com.example.ui.components.MdSectionHeader
import com.example.ui.components.MdSegmentedTabs
import com.example.ui.components.MdStatusBadge
import com.example.ui.components.MdSubCard
import com.example.ui.components.mdTextFieldColors
import com.example.ui.theme.BarlowSemiCondensedFamily
import com.example.ui.theme.MdSuiteTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VentasScreen(
    viewModel: MdSuiteViewModel,
    isWideScreen: Boolean
) {
    val colors = MdSuiteTheme.colors
    val context = LocalContext.current

    val metadata by viewModel.metadata.collectAsStateWithLifecycle()
    val sales by viewModel.sales.collectAsStateWithLifecycle()
    val salesDesglose by viewModel.salesDesglose.collectAsStateWithLifecycle()
    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val subTab by viewModel.venSubTab.collectAsStateWithLifecycle()

    val periodLabel = remember(metadata) { viewModel.getVentasPeriodLabel() }
    val userSignature = viewModel.getActiveUserSignature()

    // Main sub-tab state
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var amtFilter by rememberSaveable { mutableStateOf(VenAmountFilter.ALL) }
    var customOp by rememberSaveable { mutableStateOf(VenCustomOp.LT) }
    var customValText by rememberSaveable { mutableStateOf("10000") }
    var customOpExpanded by remember { mutableStateOf(false) }

    // Desglose sub-tab state
    var dgClientFilter by rememberSaveable { mutableStateOf("ALL") }
    var dgCatFilter by rememberSaveable { mutableStateOf(DesgloseCatFilter.ALL) }
    var dgStateFilter by rememberSaveable { mutableStateOf("ALL") }
    var dgSortField by rememberSaveable { mutableStateOf(DesgloseSortField.TOTAL) }
    var dgSortDesc by rememberSaveable { mutableStateOf(true) }
    var dgExpandBranches by rememberSaveable { mutableStateOf(false) }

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
                viewModel.notifyToast("Error al guardar Excel")
            }
        }
        pendingXlsxBytes = null
    }

    val legendBanner: @Composable () -> Unit = {
        MdLegendBanner(
            label = "Última carga (Ventas):",
            value = metadata[MetaKeys.VEN_META] ?: "Hoja DEP · Objetivos vs Facturación",
            accentColor = colors.amber,
            trailingBadge = "Período: $periodLabel"
        )
    }

    val subTabBar: @Composable () -> Unit = {
        MdSegmentedTabs(
            options = VenSubTab.entries.map { it to it.label },
            selected = subTab,
            onSelect = { viewModel.setVenSubTab(it) },
            testTagPrefix = "ven_tab"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (subTab) {
            VenSubTab.MAIN -> {
                val (totObj, totFac, groups) = remember(sales, clients, searchQuery, amtFilter, customOp, customValText) {
                    viewModel.computeFilteredSalesGroups(searchQuery, amtFilter, customOp, customValText)
                }
                val pctAll = if (totObj > 0.0) ((totFac / totObj) * 100.0).roundToInt() else 0
                val filterDesc = remember(amtFilter, customOp, customValText) {
                    if (amtFilter == VenAmountFilter.CUSTOM) {
                        "${customOp.label} ${TextFormatters.money(TextFormatters.numVal(customValText))}"
                    } else {
                        amtFilter.label
                    }
                }

                val mainFilterCard: @Composable () -> Unit = {
                    MdAccentCard(
                        accentColor = colors.primaryBlue,
                        contentPadding = PaddingValues(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)
                    ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Filtrar cliente o sucursal (de tu cartera)") },
                        placeholder = { Text("Nombre de cliente, código o sucursal...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.cd_clear_search))
                                }
                            }
                        } else null,
                        singleLine = true,
                        colors = mdTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ven_search_input")
                    )

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VenAmountFilter.entries.forEach { f ->
                            FilterChip(
                                selected = amtFilter == f,
                                onClick = { amtFilter = f },
                                label = { Text(f.label, fontSize = 12.sp) },
                                modifier = Modifier.testTag("ven_amt_chip_${f.name.lowercase()}")
                            )
                        }
                    }

                    if (amtFilter == VenAmountFilter.CUSTOM) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExposedDropdownMenuBox(
                                expanded = customOpExpanded,
                                onExpandedChange = { customOpExpanded = !customOpExpanded },
                                modifier = Modifier.weight(1.1f)
                            ) {
                                OutlinedTextField(
                                    value = customOp.label,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Condición") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(customOpExpanded) },
                                    singleLine = true,
                                    colors = mdTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = customOpExpanded,
                                    onDismissRequest = { customOpExpanded = false }
                                ) {
                                    VenCustomOp.entries.forEach { op ->
                                        DropdownMenuItem(
                                            text = { Text(op.label) },
                                            onClick = {
                                                customOp = op
                                                customOpExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = customValText,
                                onValueChange = { customValText = it },
                                label = { Text("Monto ($)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                colors = mdTextFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("ven_custom_amount_input")
                            )
                        }
                    }

                    if (groups.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MdSecondaryButton(
                                text = "Imagen",
                                icon = Icons.Default.Image,
                                modifier = Modifier.weight(1f),
                                testTag = "ven_export_png_btn",
                                onClick = {
                                    val summaryRows = groups.map { g ->
                                        VentasSummaryRowPng(
                                            clientCode = g.clientCode,
                                            clientName = g.clientName,
                                            branchCount = g.branches.size,
                                            rTot = g.rTot,
                                            oTot = g.oTot,
                                            pct = viewModel.pctInt(g.rTot, g.oTot),
                                            falta = (g.oTot - g.rTot).coerceAtLeast(0.0)
                                        )
                                    }
                                    val pages = CardImageRenderer.renderVentasSummaryPages(
                                        context = context,
                                        filterLabel = filterDesc,
                                        periodLabel = periodLabel,
                                        rows = summaryRows,
                                        totalFact = totFac,
                                        totalObj = totObj,
                                        userSignature = userSignature,
                                        chunkSize = 22
                                    )
                                    viewModel.showImagePreview(
                                        ImagePreviewDialogState(
                                            title = "Reporte Ventas (${pages.size} pág.)",
                                            fileBaseName = "Reporte_Ventas_RefaccionesMD",
                                            bitmaps = pages,
                                            enablePdfExport = true
                                        )
                                    )
                                }
                            )
                            MdSecondaryButton(
                                text = "PDF",
                                icon = Icons.Default.PictureAsPdf,
                                borderColor = colors.primaryBlue,
                                textColor = colors.primaryBlue,
                                modifier = Modifier.weight(1f),
                                testTag = "ven_export_pdf_btn",
                                onClick = {
                                    val summaryRows = groups.map { g ->
                                        VentasSummaryRowPng(
                                            clientCode = g.clientCode,
                                            clientName = g.clientName,
                                            branchCount = g.branches.size,
                                            rTot = g.rTot,
                                            oTot = g.oTot,
                                            pct = viewModel.pctInt(g.rTot, g.oTot),
                                            falta = (g.oTot - g.rTot).coerceAtLeast(0.0)
                                        )
                                    }
                                    val pages = CardImageRenderer.renderVentasSummaryPages(
                                        context = context,
                                        filterLabel = filterDesc,
                                        periodLabel = periodLabel,
                                        rows = summaryRows,
                                        totalFact = totFac,
                                        totalObj = totObj,
                                        userSignature = userSignature,
                                        chunkSize = 22
                                    )
                                    ShareExportHelper.sharePdfFromBitmaps(
                                        context = context,
                                        bitmaps = pages,
                                        fileBaseName = "Reporte_Ventas_RefaccionesMD_${TextFormatters.todayISO()}"
                                    )
                                }
                            )
                            MdPrimaryButton(
                                text = "Excel",
                                icon = Icons.Default.Download,
                                modifier = Modifier.weight(1f),
                                testTag = "ven_export_xlsx_btn",
                                onClick = {
                                    pendingXlsxBytes = viewModel.buildVentasReportXlsxBytes(groups, filterDesc)
                                    saveXlsxLauncher.launch("Reporte_Ventas_RefaccionesMD_${TextFormatters.todayISO()}.xlsx")
                                }
                            )
                        }
                    }
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (isWideScreen) 2 else 1),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 18.dp)
                ) {
                    item(key = "ven_banner", span = { GridItemSpan(maxLineSpan) }) { legendBanner() }
                    item(key = "ven_tabs", span = { GridItemSpan(maxLineSpan) }) { subTabBar() }
                    item(key = "ven_filter", span = { GridItemSpan(maxLineSpan) }) { mainFilterCard() }
                    item(key = "ven_kpis", span = { GridItemSpan(maxLineSpan) }) {
                        MdKpiRow(
                            listOf(
                                KpiMetric("Obj. Filtro", TextFormatters.money(totObj), colors.text, colors.primaryBlue),
                                KpiMetric("Facturado", TextFormatters.money(totFac), colors.greenText, colors.green),
                                KpiMetric("Avance (${groups.size})", "$pctAll%", colors.primaryBlue, colors.cyan)
                            )
                        )
                    }
                    if (groups.isEmpty()) {
                        item(key = "ven_empty", span = { GridItemSpan(maxLineSpan) }) {
                            MdEmptyState(
                                icon = Icons.Default.BarChart,
                                message = "Sin datos de avance para ese filtro."
                            )
                        }
                    } else {
                        items(groups, key = { it.clientCode }) { grp ->
                            VentasClientCard(
                                group = grp,
                                periodLabel = periodLabel,
                                onGenerateImage = {
                                    val bmp = CardImageRenderer.renderVentasAvance(
                                        context = context,
                                        g = grp.toPngData(periodLabel),
                                        userSignature = userSignature
                                    )
                                    viewModel.showImagePreview(
                                        ImagePreviewDialogState(
                                            title = "Avance · ${grp.clientCode}",
                                            fileBaseName = "Ventas_${grp.clientCode}",
                                            bitmap = bmp,
                                            enablePdfExport = true
                                        )
                                    )
                                },
                                onSharePdf = {
                                    val bmp = CardImageRenderer.renderVentasAvance(
                                        context = context,
                                        g = grp.toPngData(periodLabel),
                                        userSignature = userSignature
                                    )
                                    ShareExportHelper.sharePdfFromBitmaps(
                                        context = context,
                                        bitmaps = listOf(bmp),
                                        fileBaseName = "Avance_${grp.clientCode}_${TextFormatters.todayISO()}"
                                    )
                                },
                                onBranchImage = { branch ->
                                    val bmp = CardImageRenderer.renderVentasSingleBranch(
                                        context = context,
                                        clientCode = grp.clientCode,
                                        clientName = grp.clientName,
                                        periodLabel = periodLabel,
                                        branch = branch.toBranchPngItem(),
                                        userSignature = userSignature
                                    )
                                    viewModel.showImagePreview(
                                        ImagePreviewDialogState(
                                            title = "Sucursal · ${branch.branch}",
                                            fileBaseName = "Ventas_${grp.clientCode}_${branch.branch}",
                                            bitmap = bmp,
                                            enablePdfExport = true
                                        )
                                    )
                                },
                                onBranchPdf = { branch ->
                                    val bmp = CardImageRenderer.renderVentasSingleBranch(
                                        context = context,
                                        clientCode = grp.clientCode,
                                        clientName = grp.clientName,
                                        periodLabel = periodLabel,
                                        branch = branch.toBranchPngItem(),
                                        userSignature = userSignature
                                    )
                                    ShareExportHelper.sharePdfFromBitmaps(
                                        context = context,
                                        bitmaps = listOf(bmp),
                                        fileBaseName = "Ventas_${grp.clientCode}_${branch.branch}"
                                    )
                                },
                                onShare = { txt ->
                                    ShareExportHelper.shareTextViaAndroidMenu(
                                        context,
                                        txt,
                                        "Avance de ventas · ${grp.clientCode} - ${grp.clientName}"
                                    )
                                }
                            )
                        }
                    }
                }
            }

            VenSubTab.DESGLOSE -> {
                val distinctStates = remember(salesDesglose) {
                    salesDesglose.map { it.state.ifBlank { "SIN ESTADO" } }.distinct().sorted()
                }
                val desgloseGroups = remember(salesDesglose, dgClientFilter, dgCatFilter, dgStateFilter, dgSortField, dgSortDesc) {
                    viewModel.computeDesgloseGroups(
                        clientFilter = dgClientFilter,
                        catFilter = dgCatFilter,
                        stateFilter = dgStateFilter,
                        sortField = dgSortField,
                        sortDesc = dgSortDesc
                    )
                }
                val sum2w = remember(desgloseGroups) { desgloseGroups.sumOf { it.bgp2w } }
                val sum3w = remember(desgloseGroups) { desgloseGroups.sumOf { it.bgp3w } }
                val sumAdv = remember(desgloseGroups) { desgloseGroups.sumOf { it.advance } }
                val sumBgo = remember(desgloseGroups) { desgloseGroups.sumOf { it.bgo } }
                val sumTotal = remember(desgloseGroups) { desgloseGroups.sumOf { it.total } }

                var catExpanded by remember { mutableStateOf(false) }
                var stateExpanded by remember { mutableStateOf(false) }
                var sortExpanded by remember { mutableStateOf(false) }

                val buildDesglosePngRows: () -> List<DesgloseRowPng> = {
                    buildList {
                        desgloseGroups.forEach { g ->
                            add(
                                DesgloseRowPng(
                                    label = "${g.clientCode} · ${g.clientName}",
                                    subLabel = if (g.branches.size > 1) "${g.branches.size} sucursales" else g.branches.firstOrNull()?.branch ?: "PRINCIPAL",
                                    state = g.state,
                                    bgp2w = g.bgp2w,
                                    bgp3w = g.bgp3w,
                                    advance = g.advance,
                                    bgo = g.bgo,
                                    total = g.total,
                                    isBranchRow = false
                                )
                            )
                            if (dgExpandBranches && g.branches.size > 1) {
                                g.branches.forEach { b ->
                                    add(
                                        DesgloseRowPng(
                                            label = "↳ ${b.branch}",
                                            subLabel = g.clientCode,
                                            state = b.state,
                                            bgp2w = b.bgp2w,
                                            bgp3w = b.bgp3w,
                                            advance = b.advance,
                                            bgo = b.bgo,
                                            total = b.bgp2w + b.bgp3w + b.advance + b.bgo,
                                            isBranchRow = true
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                val filterPanel: @Composable () -> Unit = {
                    MdAccentCard(accentColor = colors.purple) {
                        MdSectionHeader(
                            title = "Desglose BGP / BGO",
                            trailing = { MdStatusBadge("${desgloseGroups.size} clientes", BadgeTone.PURPLE) }
                        )
                        Spacer(Modifier.height(8.dp))
                        MdClientDropdown(
                            label = "Cliente",
                            clients = clients,
                            selectedCode = dgClientFilter,
                            onSelect = { dgClientFilter = it },
                            emptyLabel = "Todos mis clientes",
                            emptyValue = "ALL",
                            testTag = "dg_client_dropdown"
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExposedDropdownMenuBox(
                                expanded = catExpanded,
                                onExpandedChange = { catExpanded = !catExpanded },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = dgCatFilter.label,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Categoría") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExpanded) },
                                    singleLine = true,
                                    colors = mdTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = catExpanded,
                                    onDismissRequest = { catExpanded = false }
                                ) {
                                    DesgloseCatFilter.entries.forEach { c ->
                                        DropdownMenuItem(
                                            text = { Text(c.label) },
                                            onClick = {
                                                dgCatFilter = c
                                                catExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            ExposedDropdownMenuBox(
                                expanded = stateExpanded,
                                onExpandedChange = { stateExpanded = !stateExpanded },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = if (dgStateFilter == "ALL") "Todos los estados" else dgStateFilter,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Estado") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(stateExpanded) },
                                    singleLine = true,
                                    colors = mdTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = stateExpanded,
                                    onDismissRequest = { stateExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Todos los estados") },
                                        onClick = {
                                            dgStateFilter = "ALL"
                                            stateExpanded = false
                                        }
                                    )
                                    distinctStates.forEach { st ->
                                        DropdownMenuItem(
                                            text = { Text(st) },
                                            onClick = {
                                                dgStateFilter = st
                                                stateExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExposedDropdownMenuBox(
                                expanded = sortExpanded,
                                onExpandedChange = { sortExpanded = !sortExpanded },
                                modifier = Modifier.weight(1.1f)
                            ) {
                                OutlinedTextField(
                                    value = dgSortField.label,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Ordenar por") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(sortExpanded) },
                                    singleLine = true,
                                    colors = mdTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = sortExpanded,
                                    onDismissRequest = { sortExpanded = false }
                                ) {
                                    DesgloseSortField.entries.forEach { sf ->
                                        DropdownMenuItem(
                                            text = { Text(sf.label) },
                                            onClick = {
                                                dgSortField = sf
                                                sortExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            MdSecondaryButton(
                                text = if (dgSortDesc) "Mayor ↓" else "Menor ↑",
                                onClick = { dgSortDesc = !dgSortDesc },
                                modifier = Modifier.weight(0.75f),
                                testTag = "dg_sort_dir_btn"
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = dgExpandBranches,
                                onCheckedChange = { dgExpandBranches = it },
                                modifier = Modifier.testTag("dg_expand_branches_checkbox")
                            )
                            Text(
                                text = "Desglosar por sucursal en cada cliente",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.text
                            )
                        }

                        if (desgloseGroups.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MdSecondaryButton(
                                    text = "Imagen",
                                    icon = Icons.Default.Image,
                                    modifier = Modifier.weight(0.9f),
                                    onClick = {
                                        val pages = CardImageRenderer.renderDesglosePages(
                                            context = context,
                                            periodLabel = periodLabel,
                                            filterSummary = "${dgCatFilter.label} · ${if (dgStateFilter == "ALL") "Todos los estados" else dgStateFilter}",
                                            rows = buildDesglosePngRows(),
                                            sum2w = sum2w,
                                            sum3w = sum3w,
                                            sumAdv = sumAdv,
                                            sumBgo = sumBgo,
                                            sumTotal = sumTotal,
                                            userSignature = userSignature
                                        )
                                        viewModel.showImagePreview(
                                            ImagePreviewDialogState(
                                                title = "Desglose BGP/BGO (${pages.size} pág.)",
                                                fileBaseName = "Desglose_BGP_BGO",
                                                bitmaps = pages,
                                                enablePdfExport = true
                                            )
                                        )
                                    }
                                )
                                MdSecondaryButton(
                                    text = "PDF",
                                    icon = Icons.Default.PictureAsPdf,
                                    borderColor = colors.primaryBlue,
                                    textColor = colors.primaryBlue,
                                    modifier = Modifier.weight(0.9f),
                                    testTag = "dg_export_pdf_btn",
                                    onClick = {
                                        val pages = CardImageRenderer.renderDesglosePages(
                                            context = context,
                                            periodLabel = periodLabel,
                                            filterSummary = "${dgCatFilter.label} · ${if (dgStateFilter == "ALL") "Todos los estados" else dgStateFilter}",
                                            rows = buildDesglosePngRows(),
                                            sum2w = sum2w,
                                            sum3w = sum3w,
                                            sumAdv = sumAdv,
                                            sumBgo = sumBgo,
                                            sumTotal = sumTotal,
                                            userSignature = userSignature
                                        )
                                        ShareExportHelper.sharePdfFromBitmaps(
                                            context = context,
                                            bitmaps = pages,
                                            fileBaseName = "Desglose_BGP_BGO_${TextFormatters.todayISO()}"
                                        )
                                    }
                                )
                                MdPrimaryButton(
                                    text = "Excel",
                                    icon = Icons.Default.Download,
                                    modifier = Modifier.weight(1f),
                                    testTag = "dg_export_xlsx_btn",
                                    onClick = {
                                        pendingXlsxBytes = viewModel.buildDesgloseXlsxBytes(desgloseGroups, dgExpandBranches)
                                        saveXlsxLauncher.launch("Desglose_BGP_BGO_RefaccionesMD_${TextFormatters.todayISO()}.xlsx")
                                    }
                                )
                            }
                        }
                    }
                }

                if (isWideScreen) {
                    legendBanner()
                    subTabBar()
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(0.42f).verticalScroll(rememberScrollState())
                        ) { filterPanel() }
                        LazyColumn(
                            modifier = Modifier.weight(0.58f).fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 18.dp)
                        ) {
                            item(key = "dg_kpi_top") {
                                MdKpiRow(
                                    listOf(
                                        KpiMetric("BGP 2W", TextFormatters.money(sum2w), colors.primaryBlue, colors.primaryBlue),
                                        KpiMetric("BGP 3W", TextFormatters.money(sum3w), colors.cyan, colors.cyan),
                                        KpiMetric("ADVANCE", TextFormatters.money(sumAdv), colors.purpleText, colors.purple)
                                    )
                                )
                            }
                            item(key = "dg_kpi_bot") {
                                MdKpiRow(
                                    listOf(
                                        KpiMetric("BGO", TextFormatters.money(sumBgo), colors.amberText, colors.amber),
                                        KpiMetric("TOTAL DESGLOSE", TextFormatters.money(sumTotal), colors.greenText, colors.green)
                                    )
                                )
                            }
                            if (desgloseGroups.isEmpty()) {
                                item(key = "dg_empty") {
                                    MdEmptyState(
                                        icon = Icons.Default.TableChart,
                                        message = "Sin registros de desglose BGP / BGO para este filtro.",
                                        subMessage = "Carga tu archivo de Ventas en Cargas para poblar el desglose completo."
                                    )
                                }
                            } else {
                                items(desgloseGroups, key = { it.clientCode }) { grp ->
                                    DesgloseClientCard(group = grp, expandBranches = dgExpandBranches)
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 18.dp)
                    ) {
                        item(key = "dg_banner") { legendBanner() }
                        item(key = "dg_tabs") { subTabBar() }
                        item(key = "dg_filter") { filterPanel() }
                        item(key = "dg_kpi_top") {
                            MdKpiRow(
                                listOf(
                                    KpiMetric("BGP 2W", TextFormatters.money(sum2w), colors.primaryBlue, colors.primaryBlue),
                                    KpiMetric("BGP 3W", TextFormatters.money(sum3w), colors.cyan, colors.cyan),
                                    KpiMetric("ADVANCE", TextFormatters.money(sumAdv), colors.purpleText, colors.purple)
                                )
                            )
                        }
                        item(key = "dg_kpi_bot") {
                            MdKpiRow(
                                listOf(
                                    KpiMetric("BGO", TextFormatters.money(sumBgo), colors.amberText, colors.amber),
                                    KpiMetric("TOTAL DESGLOSE", TextFormatters.money(sumTotal), colors.greenText, colors.green)
                                )
                            )
                        }
                        if (desgloseGroups.isEmpty()) {
                            item(key = "dg_empty") {
                                MdEmptyState(
                                    icon = Icons.Default.TableChart,
                                    message = "Sin registros de desglose BGP / BGO para este filtro.",
                                    subMessage = "Carga tu archivo de Ventas en Cargas para poblar el desglose completo."
                                )
                            }
                        } else {
                            items(desgloseGroups, key = { it.clientCode }) { grp ->
                                DesgloseClientCard(group = grp, expandBranches = dgExpandBranches)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun VentasClientGroup.toPngData(periodLabel: String) = VentasGroupPngData(
    clientCode = clientCode,
    clientName = clientName,
    periodLabel = periodLabel,
    oTot = oTot, rTot = rTot,
    oRef = oRef, rRef = rRef,
    oMan = oMan, rMan = rMan,
    oDes = oDes, rDes = rDes,
    oLub = oLub, rLub = rLub,
    branches = branches.map { it.toBranchPngItem() }
)

private fun SalesEntity.toBranchPngItem() = VentasBranchPngItem(
    branchName = branch,
    oTot = oTot, rTot = rTot,
    oRef = oRef, rRef = rRef,
    oMan = oMan, rMan = rMan,
    oDes = oDes, rDes = rDes,
    oLub = oLub, rLub = rLub
)

@Composable
private fun DesgloseClientCard(
    group: DesgloseClientGroup,
    expandBranches: Boolean
) {
    val colors = MdSuiteTheme.colors
    MdAccentCard(accentColor = colors.purple) {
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
                    Text(group.clientCode, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = colors.primaryBlue, fontSize = 13.sp)
                    MdStatusBadge(group.state, BadgeTone.INFO)
                }
                Spacer(Modifier.height(2.dp))
                Text(group.clientName, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = colors.text)
                Text(
                    if (group.branches.size > 1) "${group.branches.size} sucursales" else group.branches.firstOrNull()?.branch ?: "PRINCIPAL",
                    fontSize = 11.5.sp,
                    color = colors.mutedText
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("TOTAL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.mutedText)
                Text(
                    TextFormatters.money(group.total),
                    fontFamily = BarlowSemiCondensedFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = colors.primaryBlue
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DesgloseMiniMetric("BGP 2W", group.bgp2w, Modifier.weight(1f))
            DesgloseMiniMetric("BGP 3W", group.bgp3w, Modifier.weight(1f))
            DesgloseMiniMetric("ADVANCE", group.advance, Modifier.weight(1f))
            DesgloseMiniMetric("BGO", group.bgo, Modifier.weight(1f))
        }

        if (expandBranches && group.branches.size > 1) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = colors.border)
            Spacer(Modifier.height(6.dp))
            group.branches.forEach { b ->
                val bt = b.bgp2w + b.bgp3w + b.advance + b.bgo
                MdSubCard(
                    modifier = Modifier.padding(bottom = 6.dp),
                    contentPadding = PaddingValues(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "↳ ${b.branch}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = colors.text,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            TextFormatters.money(bt),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            color = colors.primaryBlue
                        )
                    }
                    Text(
                        "2W: ${TextFormatters.money(b.bgp2w)} · 3W: ${TextFormatters.money(b.bgp3w)} · ADV: ${TextFormatters.money(b.advance)} · BGO: ${TextFormatters.money(b.bgo)}",
                        fontSize = 11.sp,
                        color = colors.mutedText
                    )
                }
            }
        }
    }
}

@Composable
private fun DesgloseMiniMetric(label: String, value: Double, modifier: Modifier) {
    val colors = MdSuiteTheme.colors
    MdSubCard(modifier = modifier, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)) {
        Text(label, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = colors.mutedText, maxLines = 1)
        Text(
            TextFormatters.money(value),
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun VentasClientCard(
    group: VentasClientGroup,
    periodLabel: String,
    onGenerateImage: () -> Unit,
    onSharePdf: () -> Unit,
    onBranchImage: (SalesEntity) -> Unit,
    onBranchPdf: (SalesEntity) -> Unit,
    onShare: (String) -> Unit
) {
    val colors = MdSuiteTheme.colors
    val pct = if (group.oTot > 0) ((group.rTot / group.oTot) * 100.0).roundToInt() else 0
    val faltaPct = if (group.oTot > 0) (100 - pct).coerceAtLeast(0) else 0
    val falta = (group.oTot - group.rTot).coerceAtLeast(0.0)
    val accent = when {
        pct >= 80 -> colors.green
        pct >= 40 -> colors.cyan
        else -> colors.amber
    }

    val waText = remember(group, periodLabel) {
        "*Avance de Ventas Refacciones MD ($periodLabel)*\nCliente: *${group.clientCode} - ${group.clientName}*\nObjetivo: ${TextFormatters.money(group.oTot)}\nFacturado: *${TextFormatters.money(group.rTot)}* ($pct%)\nFaltante: *${TextFormatters.money(falta)} ($faltaPct%)*\n\n" +
            group.branches.joinToString("\n") { s ->
                val sp = if (s.oTot > 0) ((s.rTot / s.oTot) * 100.0).roundToInt() else 0
                val sf = if (s.oTot > 0) (100 - sp).coerceAtLeast(0) else 0
                "• ${s.branch}: ${TextFormatters.money(s.rTot)} / ${TextFormatters.money(s.oTot)} ($sp% · Falta $sf%)"
            }
    }

    MdAccentCard(accentColor = accent) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(group.clientCode, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = colors.primaryBlue, fontSize = 13.sp)
                    MdStatusBadge("${group.branches.size} suc.", BadgeTone.NEUTRAL)
                }
                Spacer(Modifier.height(3.dp))
                Text(group.clientName, style = MaterialTheme.typography.titleMedium, color = colors.text)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "$pct%",
                    fontFamily = BarlowSemiCondensedFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    color = colors.primaryBlue
                )
                Text(
                    if (faltaPct > 0) "Falta $faltaPct%" else "Meta cumplida",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (faltaPct > 0) colors.redText else colors.greenText
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Fact: ${TextFormatters.money(group.rTot)}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = colors.text)
            Text("Obj: ${TextFormatters.money(group.oTot)}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = colors.mutedText)
        }
        Spacer(Modifier.height(4.dp))
        MdProgressBar(pct = pct, heightDp = 9)
        Spacer(Modifier.height(4.dp))
        Text(
            "Falta para objetivo: ${TextFormatters.money(falta)} ($faltaPct%)",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (falta > 0) colors.redText else colors.greenText
        )

        Spacer(Modifier.height(8.dp))
        CategoryBreakdown2x2(
            rRef = group.rRef, oRef = group.oRef,
            rMan = group.rMan, oMan = group.oMan,
            rDes = group.rDes, oDes = group.oDes,
            rLub = group.rLub, oLub = group.oLub
        )

        if (group.branches.size > 1) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = colors.border)
            Spacer(Modifier.height(8.dp))
            Text(
                "DESGLOSE POR SUCURSAL (${group.branches.size})",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.mutedText
            )
            Spacer(Modifier.height(6.dp))
            group.branches.forEach { b ->
                val sp = if (b.oTot > 0) ((b.rTot / b.oTot) * 100.0).roundToInt() else 0
                val sfPct = if (b.oTot > 0) (100 - sp).coerceAtLeast(0) else 0
                val sfMny = (b.oTot - b.rTot).coerceAtLeast(0.0)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(11.dp))
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(b.branch, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = colors.text)
                            Text("${TextFormatters.money(b.rTot)} / ${TextFormatters.money(b.oTot)}", fontSize = 11.5.sp, color = colors.mutedText)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("$sp%", fontFamily = BarlowSemiCondensedFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = colors.primaryBlue)
                            Text(
                                if (sfPct > 0) "Falta $sfPct% (${TextFormatters.money(sfMny)})" else "100% OK",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sfPct > 0) colors.redText else colors.greenText
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    MdProgressBar(pct = sp, heightDp = 6)
                    Spacer(Modifier.height(6.dp))
                    CategoryBreakdown2x2(
                        rRef = b.rRef, oRef = b.oRef,
                        rMan = b.rMan, oMan = b.oMan,
                        rDes = b.rDes, oDes = b.oDes,
                        rLub = b.rLub, oLub = b.oLub
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MdSecondaryButton(
                            text = "Imagen Suc.",
                            icon = Icons.Default.Image,
                            onClick = { onBranchImage(b) },
                            modifier = Modifier.weight(1f)
                        )
                        MdSecondaryButton(
                            text = "PDF Suc.",
                            icon = Icons.Default.PictureAsPdf,
                            borderColor = colors.primaryBlue,
                            textColor = colors.primaryBlue,
                            onClick = { onBranchPdf(b) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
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
                onClick = onGenerateImage,
                modifier = Modifier.weight(1f)
            )
            MdSecondaryButton(
                text = "PDF",
                icon = Icons.Default.PictureAsPdf,
                borderColor = colors.primaryBlue,
                textColor = colors.primaryBlue,
                onClick = onSharePdf,
                modifier = Modifier.weight(0.9f)
            )
            MdPrimaryButton(
                text = "Compartir",
                icon = Icons.Default.Share,
                containerColor = colors.green,
                onClick = { onShare(waText) },
                modifier = Modifier.weight(1.1f)
            )
        }
    }
}

@Composable
private fun MdProgressBar(pct: Int, heightDp: Int) {
    val colors = MdSuiteTheme.colors
    val fillCol = when {
        pct >= 80 -> colors.green
        pct >= 40 -> colors.cyan
        else -> colors.amber
    }
    val fraction = (pct.coerceIn(0, 100)) / 100f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(CircleShape)
            .background(colors.border)
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(fillCol)
            )
        }
    }
}

@Composable
private fun CategoryBreakdown2x2(
    rRef: Double, oRef: Double,
    rMan: Double, oMan: Double,
    rDes: Double, oDes: Double,
    rLub: Double, oLub: Double
) {
    val cats = listOf(
        Triple("Refacciones", rRef, oRef),
        Triple("Mantenimiento", rMan, oMan),
        Triple("Desgaste", rDes, oDes),
        Triple("Lubricante", rLub, oLub)
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (rowIdx in 0..1) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (colIdx in 0..1) {
                    val (lbl, r, o) = cats[rowIdx * 2 + colIdx]
                    CategoryMiniBox(lbl, r, o, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CategoryMiniBox(label: String, actual: Double, target: Double, modifier: Modifier) {
    val colors = MdSuiteTheme.colors
    val p = if (target > 0) ((actual / target) * 100.0).roundToInt() else if (actual > 0) 100 else 0
    val fPct = if (target > 0) (100 - p).coerceAtLeast(0) else 0
    val fMny = (target - actual).coerceAtLeast(0.0)

    MdSubCard(modifier = modifier, contentPadding = PaddingValues(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.mutedText)
            Text(
                if (fPct > 0) "Falta $fPct%" else "100% OK",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (fPct > 0) colors.redText else colors.greenText
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            "${TextFormatters.money(actual)} / ${TextFormatters.money(target)}",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = colors.text
        )
        if (fMny > 0) {
            Text("Falta: ${TextFormatters.money(fMny)}", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = colors.redText)
        }
    }
}
