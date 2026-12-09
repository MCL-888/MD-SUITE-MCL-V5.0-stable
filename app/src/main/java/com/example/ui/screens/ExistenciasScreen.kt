package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.MetaKeys
import com.example.data.TextFormatters
import com.example.data.db.InventoryEntity
import com.example.export.BatchQuotePngItem
import com.example.export.BatchUnavailPngItem
import com.example.export.CardImageRenderer
import com.example.export.PublicOrderPngItem
import com.example.export.ShareExportHelper
import com.example.ui.BatchUnavailItem
import com.example.ui.ExSubTab
import com.example.ui.ImagePreviewDialogState
import com.example.ui.MdSuiteViewModel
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
import java.nio.charset.StandardCharsets

@Composable
fun ExistenciasScreen(
    viewModel: MdSuiteViewModel,
    isWideScreen: Boolean
) {
    val colors = MdSuiteTheme.colors
    val context = LocalContext.current

    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val inventory by viewModel.inventory.collectAsStateWithLifecycle()
    val metadata by viewModel.metadata.collectAsStateWithLifecycle()
    val subTab by viewModel.exSubTab.collectAsStateWithLifecycle()
    val batchResult by viewModel.batchResult.collectAsStateWithLifecycle()
    val publicCart by viewModel.publicCart.collectAsStateWithLifecycle()

    var singleClientCode by rememberSaveable { mutableStateOf("") }
    var singleDiscount by rememberSaveable { mutableStateOf("") }
    var singleQuery by rememberSaveable { mutableStateOf("") }

    var batchClientCode by rememberSaveable { mutableStateOf("") }
    var batchDiscount by rememberSaveable { mutableStateOf("") }
    var batchInput by rememberSaveable { mutableStateOf("") }

    var pubQuery by rememberSaveable { mutableStateOf("") }
    var pubClientName by rememberSaveable { mutableStateOf("") }
    var pubClientPhone by rememberSaveable { mutableStateOf("") }
    var pubComments by rememberSaveable { mutableStateOf("") }

    var showUnavailEmailModal by remember { mutableStateOf(false) }

    val exActLabel = remember(metadata) { viewModel.getExActLabel() }

    val savePublicHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val html = ShareExportHelper.buildStandalonePublicHtml(
                    inventory = inventory,
                    actStamp = metadata[MetaKeys.EX_ACT_STAMP].orEmpty()
                )
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(html.toByteArray(StandardCharsets.UTF_8))
                }
                viewModel.notifyToast("Archivo HTML público guardado")
            }.onFailure {
                viewModel.notifyToast("Error al guardar HTML público")
            }
        }
    }

    if (showUnavailEmailModal && batchResult != null && batchResult!!.unavail.isNotEmpty()) {
        UnavailEmailDialog(
            unavailItems = batchResult!!.unavail,
            userSignature = viewModel.getActiveUserSignature(),
            onCopy = { txt ->
                ShareExportHelper.copyPlainText(context, "Correo No Disponibles", txt)
                viewModel.notifyToast("Correo copiado al portapapeles")
            },
            onSend = { to, subject, body ->
                ShareExportHelper.sendEmail(context, to, subject, body)
                viewModel.notifyToast("Abriendo aplicación de correo...")
            },
            onDismiss = { showUnavailEmailModal = false }
        )
    }

    val legendBanner: @Composable () -> Unit = {
        MdLegendBanner(
            label = "Última carga (Existencias):",
            value = metadata[MetaKeys.EX_META] ?: "Cargando catálogo...",
            accentColor = colors.cyan,
            trailingBadge = exActLabel
        )
    }

    val subTabBar: @Composable () -> Unit = {
        MdSegmentedTabs(
            options = ExSubTab.entries.map { it to it.label },
            selected = subTab,
            onSelect = { viewModel.setExSubTab(it) },
            testTagPrefix = "ex_tab"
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
            ExSubTab.CONSULTA -> {
                val selectedCliLabel = remember(clients, singleClientCode) {
                    clients.firstOrNull { it.code == singleClientCode }?.let { "${it.code} - ${it.name}" } ?: ""
                }
                val discPct = remember(singleDiscount) {
                    val v = singleDiscount.replace(Regex("[^0-9.\\-]"), "").toDoubleOrNull() ?: 0.0
                    if (v > 0) v.coerceAtMost(100.0) else 0.0
                }
                val matches = remember(inventory, singleQuery) {
                    val q = TextFormatters.norm(singleQuery)
                    if (q.isEmpty()) emptyList()
                    else inventory.asSequence().filter { it.normalizedSearch.contains(q) }.take(40).toList()
                }

                val filterCard: @Composable () -> Unit = {
                    MdAccentCard(accentColor = colors.primaryBlue) {
                        MdClientDropdown(
                            label = "Cliente para cotización (A-Z)",
                            clients = clients,
                            selectedCode = singleClientCode,
                            onSelect = { singleClientCode = it },
                            testTag = "ex_single_client_dropdown"
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = singleDiscount,
                            onValueChange = { singleDiscount = it },
                            label = { Text("Descuento sobre precio de lista (%)") },
                            placeholder = { Text("0 (sin descuento)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = mdTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ex_single_discount_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = singleQuery,
                            onValueChange = { singleQuery = it },
                            label = { Text("Buscar código o descripción") },
                            placeholder = { Text("Ej. 01170111, balero, reten, foco...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = if (singleQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { singleQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.cd_clear_search))
                                    }
                                }
                            } else null,
                            singleLine = true,
                            colors = mdTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ex_single_search_input")
                        )
                    }
                }

                if (isWideScreen) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(0.42f).verticalScroll(rememberScrollState())
                        ) { filterCard() }
                        if (singleQuery.isBlank()) {
                            MdEmptyState(
                                icon = Icons.Default.Inventory2,
                                message = "Escribe un código o nombre de refacción para consultar disponibilidad.",
                                subMessage = "Regla activa: Disponible solo con más de 1 pieza · Cliente: ${selectedCliLabel.ifBlank { "Sin cliente asignado" }}",
                                modifier = Modifier.weight(0.58f).fillMaxSize()
                            )
                        } else if (matches.isEmpty()) {
                            MdEmptyState(
                                icon = Icons.Default.Search,
                                message = "Sin coincidencias para \"$singleQuery\"",
                                modifier = Modifier.weight(0.58f).fillMaxSize()
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(0.58f).fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                items(matches, key = { it.code }) { item ->
                                    SingleInventoryResultCard(
                                        item = item,
                                        clientLabel = selectedCliLabel,
                                        discPct = discPct,
                                        onCopy = { txt ->
                                            ShareExportHelper.copyPlainText(context, item.code, txt)
                                            viewModel.notifyToast("Texto con precio copiado")
                                        },
                                        onShare = { txt ->
                                            ShareExportHelper.shareTextViaAndroidMenu(context, txt, "Consulta de refacción · ${item.code}")
                                        }
                                    )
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
                        item(key = "ex_banner") { legendBanner() }
                        item(key = "ex_tabs") { subTabBar() }
                        item(key = "ex_filter") { filterCard() }
                        if (singleQuery.isBlank()) {
                            item(key = "ex_empty_idle") {
                                MdEmptyState(
                                    icon = Icons.Default.Inventory2,
                                    message = "Escribe un código o nombre de refacción para consultar disponibilidad.",
                                    subMessage = "Regla activa: Disponible solo con más de 1 pieza · Cliente: ${selectedCliLabel.ifBlank { "Sin cliente asignado" }}"
                                )
                            }
                        } else if (matches.isEmpty()) {
                            item(key = "ex_empty_nomatch") {
                                MdEmptyState(
                                    icon = Icons.Default.Search,
                                    message = "Sin coincidencias para \"$singleQuery\""
                                )
                            }
                        } else {
                            items(matches, key = { it.code }) { item ->
                                SingleInventoryResultCard(
                                    item = item,
                                    clientLabel = selectedCliLabel,
                                    discPct = discPct,
                                    onCopy = { txt ->
                                        ShareExportHelper.copyPlainText(context, item.code, txt)
                                        viewModel.notifyToast("Texto con precio copiado")
                                    },
                                    onShare = { txt ->
                                        ShareExportHelper.shareTextViaAndroidMenu(context, txt, "Consulta de refacción · ${item.code}")
                                    }
                                )
                            }
                        }
                    }
                }
            }

            ExSubTab.LOTE -> {
                val inputCard: @Composable () -> Unit = {
                    MdAccentCard(accentColor = colors.primaryBlue) {
                        MdClientDropdown(
                            label = "Cliente para cotización (A-Z)",
                            clients = clients,
                            selectedCode = batchClientCode,
                            onSelect = { batchClientCode = it },
                            testTag = "ex_batch_client_dropdown"
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = batchDiscount,
                            onValueChange = { batchDiscount = it },
                            label = { Text("Descuento sobre precio de lista (%)") },
                            placeholder = { Text("0 (sin descuento)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = mdTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ex_batch_discount_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = batchInput,
                            onValueChange = { batchInput = it },
                            label = { Text("Pega hasta 100 códigos (Ej: 01170111 2 o 01160508 x5)") },
                            placeholder = { Text("01170111 2\n01160508 x5\n14151021, 3") },
                            minLines = 4,
                            maxLines = 7,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                            colors = mdTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ex_batch_textarea")
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MdPrimaryButton(
                                text = "Cotizar Lote",
                                onClick = { viewModel.processBatchQuote(batchInput, batchClientCode, batchDiscount) },
                                modifier = Modifier.weight(1f),
                                testTag = "ex_batch_quote_btn"
                            )
                            MdSecondaryButton(
                                text = "Limpiar",
                                onClick = {
                                    batchInput = ""
                                    viewModel.clearBatchResult()
                                },
                                modifier = Modifier.weight(0.75f),
                                testTag = "ex_batch_clear_btn"
                            )
                        }
                    }
                }

                val resultsArea: @Composable () -> Unit = {
                    val res = batchResult
                    if (res == null) {
                        MdEmptyState(
                            icon = Icons.Default.Inventory2,
                            message = "Pega un listado de códigos y pulsa Cotizar Lote.",
                            subMessage = "Soporta formatos: 01170111 2, 01160508 x5 o 14151021, 3."
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (res.clientLabel.isNotBlank()) {
                                MdLegendBanner(
                                    label = "Cliente cotizado:",
                                    value = res.clientLabel,
                                    accentColor = colors.primaryBlue
                                )
                            }
                            MdKpiRow(
                                listOf(
                                    KpiMetric("Disponibles", res.avail.size.toString(), colors.greenText, colors.green),
                                    KpiMetric("No disp.", res.unavail.size.toString(), colors.redText, colors.red),
                                    KpiMetric(
                                        if (res.discPct > 0) "Cotiz. (-${res.discPct.toInt()}%)" else "Cotización",
                                        TextFormatters.money(res.totalCot),
                                        colors.primaryBlue,
                                        colors.primaryBlue
                                    )
                                )
                            )

                            // Disponibles card
                            MdAccentCard(accentColor = colors.green) {
                                MdSectionHeader(
                                    title = "Disponibles (${res.avail.size})",
                                    trailing = {
                                        MdStatusBadge(
                                            if (res.discPct > 0) "Desc. ${res.discPct}% aplicado" else "Calculado s/ existencia",
                                            BadgeTone.OK
                                        )
                                    }
                                )
                                Spacer(Modifier.height(8.dp))
                                if (res.avail.isEmpty()) {
                                    Text("Ningún código disponible.", style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
                                } else {
                                    res.avail.forEach { a ->
                                        MdSubCard(modifier = Modifier.padding(bottom = 8.dp)) {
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
                                                            a.code,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontWeight = FontWeight.Bold,
                                                            color = colors.primaryBlue,
                                                            fontSize = 13.sp
                                                        )
                                                        MdStatusBadge(
                                                            if (a.reqQty > a.stock) "Stock: ${a.stock} (Cot: ${a.billQty})" else "Stock: ${a.stock} pzas",
                                                            if (a.reqQty > a.stock) BadgeTone.WARN else BadgeTone.OK
                                                        )
                                                    }
                                                    Spacer(Modifier.height(3.dp))
                                                    Text(a.desc, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.text)
                                                    val detail = if (a.discPct > 0) {
                                                        "Lista: ${TextFormatters.money(a.listPrice)} → -${a.discPct}%: ${TextFormatters.money(a.discountedPrice)} → c/IVA: ${TextFormatters.money(a.unitPrice)} × ${a.billQty}"
                                                    } else {
                                                        "Lista: ${TextFormatters.money(a.listPrice)} → Unit c/IVA: ${TextFormatters.money(a.unitPrice)} × ${a.billQty}"
                                                    }
                                                    Text(detail, fontSize = 12.sp, color = colors.mutedText)
                                                    if (a.missingQty > 0) {
                                                        Text("Faltan ${a.missingQty} pzas", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.redText)
                                                    }
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    TextFormatters.money(a.subtotal),
                                                    fontFamily = BarlowSemiCondensedFamily,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 19.sp,
                                                    color = colors.text
                                                )
                                            }
                                        }
                                    }
                                    MdSecondaryButton(
                                        text = if (res.avail.size > 20) "Generar Imágenes (20 cód/pág)" else "Generar Imagen de Cotización",
                                        icon = Icons.Default.Image,
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "batch_gen_image_btn",
                                        onClick = {
                                            val pages = CardImageRenderer.renderCotizacionLotePages(
                                                context = context,
                                                clientLabel = res.clientLabel,
                                                discPct = res.discPct,
                                                totalCot = res.totalCot,
                                                items = res.avail.map {
                                                    BatchQuotePngItem(
                                                        it.code, it.desc, it.reqQty, it.billQty,
                                                        it.listPrice, it.discountedPrice, it.unitPrice, it.discPct, it.subtotal
                                                    )
                                                },
                                                unavailItems = res.unavail.map {
                                                    BatchUnavailPngItem(it.code, it.desc, it.reqQty)
                                                },
                                                userSignature = viewModel.getActiveUserSignature(),
                                                chunkSize = 20
                                            )
                                            viewModel.showImagePreview(
                                                ImagePreviewDialogState(
                                                    title = "Cotización por Lote (${pages.size} pág.)",
                                                    fileBaseName = "Cotizacion_Lote_RefaccionesMD",
                                                    bitmaps = pages,
                                                    enablePdfExport = true
                                                )
                                            )
                                        }
                                    )
                                }
                            }

                            // No disponibles card
                            if (res.unavail.isNotEmpty()) {
                                MdAccentCard(accentColor = colors.amber) {
                                    MdSectionHeader(
                                        title = "No Disponibles / Faltantes (${res.unavail.size})",
                                        trailing = { MdStatusBadge("Reporte p/ Correo", BadgeTone.WARN) }
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    res.unavail.forEach { u ->
                                        MdSubCard(modifier = Modifier.padding(bottom = 7.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(u.code, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = colors.primaryBlue, fontSize = 13.sp)
                                                Text("· Cant: ${u.reqQty}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.text)
                                                MdStatusBadge(
                                                    if (u.partial) "Faltante parcial (Stock: ${u.stock})" else "Stock: ${u.stock}",
                                                    if (u.partial) BadgeTone.WARN else BadgeTone.NEUTRAL
                                                )
                                            }
                                            Text(u.desc, fontSize = 12.5.sp, color = colors.mutedText)
                                        }
                                    }
                                    MdPrimaryButton(
                                        text = "Preparar Correo de No Disponibles",
                                        icon = Icons.Default.Email,
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "batch_unavail_mail_btn",
                                        onClick = { showUnavailEmailModal = true }
                                    )
                                }
                            }

                            // V5.0: Listado Simple para Mí (Código y Cantidad)
                            MdAccentCard(accentColor = colors.purple) {
                                MdSectionHeader(
                                    title = "Listado Simple para Mí",
                                    trailing = { MdStatusBadge("Código + Cantidad", BadgeTone.PURPLE) }
                                )
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = res.mySimpleListText,
                                    onValueChange = {},
                                    readOnly = true,
                                    minLines = 3,
                                    maxLines = 7,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    colors = mdTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("batch_my_simple_list_text")
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MdSecondaryButton(
                                        text = "Copiar",
                                        icon = Icons.Default.ContentCopy,
                                        modifier = Modifier.weight(1f),
                                        testTag = "batch_copy_my_list_btn",
                                        onClick = {
                                            ShareExportHelper.copyPlainText(context, "Listado Código y Cantidad", res.mySimpleListText)
                                            viewModel.notifyToast("Listado simple (código y cantidad) copiado")
                                        }
                                    )
                                    MdPrimaryButton(
                                        text = "Compartir",
                                        icon = Icons.Default.Share,
                                        containerColor = colors.purple,
                                        modifier = Modifier.weight(1f),
                                        testTag = "batch_share_my_list_btn",
                                        onClick = {
                                            ShareExportHelper.sharePlainTextChooser(
                                                context,
                                                res.mySimpleListText,
                                                "Listado Códigos · Refacciones MD"
                                            )
                                        }
                                    )
                                }
                            }

                            // Listado simple WhatsApp para Cliente
                            MdAccentCard(accentColor = colors.cyan) {
                                MdSectionHeader(title = "Listado Simple para Cliente")
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = res.simpleWaText,
                                    onValueChange = {},
                                    readOnly = true,
                                    minLines = 4,
                                    maxLines = 8,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    colors = mdTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Las existencias pueden variar.",
                                    color = colors.redText,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MdSecondaryButton(
                                        text = "Copiar Listado",
                                        icon = Icons.Default.ContentCopy,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            ShareExportHelper.copyPlainText(context, "Listado Simple", res.simpleWaText)
                                            viewModel.notifyToast("Listado simple copiado")
                                        }
                                    )
                                    MdPrimaryButton(
                                        text = "Compartir",
                                        icon = Icons.Default.Share,
                                        containerColor = colors.green,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            ShareExportHelper.shareTextViaAndroidMenu(
                                                context,
                                                res.simpleWaText,
                                                "Revisión de códigos · Refacciones MD"
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (isWideScreen) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(0.42f).verticalScroll(rememberScrollState())
                        ) { inputCard() }
                        Column(
                            modifier = Modifier.weight(0.58f).verticalScroll(rememberScrollState())
                        ) { resultsArea() }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        legendBanner()
                        subTabBar()
                        inputCard()
                        resultsArea()
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }

            ExSubTab.PUBLICO -> {
                val pubMatches = remember(inventory, pubQuery) {
                    val q = TextFormatters.norm(pubQuery)
                    if (q.isEmpty()) emptyList()
                    else inventory.asSequence().filter { it.normalizedSearch.contains(q) }.take(30).toList()
                }
                val orderText = remember(publicCart, pubClientName, pubClientPhone, pubComments, metadata) {
                    viewModel.buildPublicOrderText(pubClientName, pubClientPhone, pubComments)
                }

                val searchPanel: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MdAccentCard(accentColor = colors.purple) {
                            MdSectionHeader(
                                title = "Consulta Pública · Refacciones MD",
                                trailing = { MdStatusBadge("Sincronizado", BadgeTone.OK) }
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Busca por código o descripción, suma piezas al listado y envía por WhatsApp al 9616996331 (sin mostrar precios ni stock exacto). También puedes exportar un archivo HTML offline para tus clientes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MdSecondaryButton(
                                    text = "Guardar HTML",
                                    icon = Icons.Default.Download,
                                    modifier = Modifier.weight(1f),
                                    testTag = "pub_save_html_btn",
                                    onClick = { savePublicHtmlLauncher.launch("Consulta_Publica_Existencias_RefaccionesMD.html") }
                                )
                                MdPrimaryButton(
                                    text = "Compartir HTML",
                                    icon = Icons.Default.Share,
                                    containerColor = colors.purple,
                                    modifier = Modifier.weight(1f),
                                    testTag = "pub_share_html_btn",
                                    onClick = {
                                        val html = ShareExportHelper.buildStandalonePublicHtml(
                                            inventory = inventory,
                                            actStamp = metadata[MetaKeys.EX_ACT_STAMP].orEmpty()
                                        )
                                        ShareExportHelper.shareBytesFile(
                                            context = context,
                                            bytes = html.toByteArray(StandardCharsets.UTF_8),
                                            fileName = "Consulta_Publica_Existencias_RefaccionesMD.html",
                                            mimeType = "text/html",
                                            chooserTitle = "Compartir Consulta Pública HTML"
                                        )
                                    }
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = pubQuery,
                                onValueChange = { pubQuery = it },
                                label = { Text("Buscar código o refacción") },
                                placeholder = { Text("Ej. 01170111, balero, reten, foco...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                colors = mdTextFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pub_search_input")
                            )
                        }

                        if (pubQuery.isBlank()) {
                            MdEmptyState(
                                icon = Icons.Default.Search,
                                message = "Escribe un código o refacción para sumar piezas al listado."
                            )
                        } else if (pubMatches.isEmpty()) {
                            MdEmptyState(
                                icon = Icons.Default.Search,
                                message = "Sin coincidencias para \"$pubQuery\""
                            )
                        } else {
                            pubMatches.forEach { item ->
                                PublicInventoryItemRow(
                                    item = item,
                                    onAdd = { qty -> viewModel.addPublicCartItem(item, qty) }
                                )
                            }
                        }
                    }
                }

                val cartPanel: @Composable () -> Unit = {
                    MdAccentCard(accentColor = colors.green) {
                        MdSectionHeader(
                            title = "Listado de Piezas Requeridas (${publicCart.size})",
                            trailing = {
                                TextButton(onClick = { viewModel.clearPublicCart() }) {
                                    Text("Limpiar", fontWeight = FontWeight.Bold)
                                }
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        if (publicCart.isEmpty()) {
                            MdEmptyState(
                                icon = Icons.Default.Inventory2,
                                message = "Aún no has agregado piezas a tu listado."
                            )
                        } else {
                            publicCart.values.forEachIndexed { idx, ci ->
                                if (idx > 0) HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${ci.code} · ${ci.desc}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = colors.text
                                        )
                                        Text(
                                            if (ci.available) "Disponible" else "No disponible por el momento",
                                            fontSize = 12.sp,
                                            color = if (ci.available) colors.greenText else colors.amberText
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { viewModel.updatePublicCartQty(ci.code, -1) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.cd_decrease_qty))
                                        }
                                        Text("${ci.qty}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = colors.text)
                                        IconButton(
                                            onClick = { viewModel.updatePublicCartQty(ci.code, 1) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_increase_qty))
                                        }
                                        IconButton(
                                            onClick = { viewModel.removePublicCartItem(ci.code) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_remove_item), tint = colors.redText)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = pubClientName,
                                onValueChange = { pubClientName = it },
                                label = { Text("Tu nombre") },
                                singleLine = true,
                                colors = mdTextFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = pubClientPhone,
                                onValueChange = { pubClientPhone = it },
                                label = { Text("Contacto") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                colors = mdTextFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = pubComments,
                            onValueChange = { pubComments = it },
                            label = { Text("Comentarios (opcional)") },
                            placeholder = { Text("Modelo de moto, urgencia o notas adicionales...") },
                            minLines = 2,
                            maxLines = 4,
                            colors = mdTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pub_comments_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = orderText,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Resumen del listado") },
                            minLines = 4,
                            maxLines = 7,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            colors = mdTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            exActLabel,
                            color = colors.primaryBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Las existencias pueden variar sin previo aviso.",
                            color = colors.redText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MdSecondaryButton(
                                text = "Imagen",
                                icon = Icons.Default.Image,
                                modifier = Modifier.weight(0.75f),
                                testTag = "pub_gen_image_btn",
                                onClick = {
                                    if (publicCart.isEmpty()) {
                                        viewModel.notifyToast("Agrega al menos una pieza para generar imagen")
                                    } else {
                                        val bmp = CardImageRenderer.renderPublicOrderCard(
                                            context = context,
                                            clientName = pubClientName,
                                            clientPhone = pubClientPhone,
                                            comments = pubComments,
                                            actLabel = exActLabel,
                                            items = publicCart.values.map {
                                                PublicOrderPngItem(it.code, it.desc, it.qty, it.available)
                                            },
                                            userSignature = viewModel.getActiveUserSignature()
                                        )
                                        viewModel.showImagePreview(
                                            ImagePreviewDialogState(
                                                title = "Solicitud de Refacciones",
                                                fileBaseName = "Solicitud_Refacciones_MD",
                                                bitmap = bmp,
                                                enablePdfExport = true
                                            )
                                        )
                                    }
                                }
                            )
                            MdPrimaryButton(
                                text = "Compartir Pedido",
                                icon = Icons.Default.Share,
                                containerColor = colors.green,
                                modifier = Modifier.weight(1.25f),
                                testTag = "pub_send_wa_btn",
                                onClick = {
                                    if (publicCart.isEmpty()) {
                                        viewModel.notifyToast("Agrega al menos una pieza antes de enviar")
                                    } else {
                                        ShareExportHelper.shareTextViaAndroidMenu(
                                            context,
                                            orderText,
                                            "Solicitud de Refacciones · Refacciones MD"
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                if (isWideScreen) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(0.5f).verticalScroll(rememberScrollState())
                        ) { searchPanel() }
                        Column(
                            modifier = Modifier.weight(0.5f).verticalScroll(rememberScrollState())
                        ) { cartPanel() }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        legendBanner()
                        subTabBar()
                        searchPanel()
                        cartPanel()
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleInventoryResultCard(
    item: InventoryEntity,
    clientLabel: String,
    discPct: Double,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit
) {
    val colors = MdSuiteTheme.colors
    val isAvail = item.available > 1
    val discFactor = (100.0 - discPct) / 100.0
    val discountedPrice = item.listPrice * discFactor
    val finalPriceWithIva = discountedPrice * 1.16

    val waText = remember(item, clientLabel, discPct) {
        val cliLine = if (clientLabel.isNotBlank()) "Cliente: *$clientLabel*\n" else ""
        val discLine = if (discPct > 0) {
            "Descuento: *$discPct%*\nPrecio con desc. (s/IVA): *${TextFormatters.money(discountedPrice)}*\nPrecio con desc. e IVA (16%): *${TextFormatters.money(finalPriceWithIva)}*"
        } else {
            "Precio c/IVA (16%): *${TextFormatters.money(finalPriceWithIva)}*"
        }
        "*Consulta de refacción Refacciones MD*\n${cliLine}Código: *${item.code}*\nDescripción: ${item.description}\n$discLine\nEstatus: *${if (isAvail) "DISPONIBLE" else "NO DISPONIBLE POR EL MOMENTO"}*"
    }

    MdAccentCard(accentColor = if (isAvail) colors.green else colors.amber) {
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
                        text = item.code,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = colors.primaryBlue
                    )
                    MdStatusBadge(
                        text = if (isAvail) "DISPONIBLE (${item.available} pzas)" else "NO DISP. (${item.available} pza)",
                        tone = if (isAvail) BadgeTone.OK else BadgeTone.WARN
                    )
                }
                if (clientLabel.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    MdStatusBadge(clientLabel, BadgeTone.INFO)
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text
                )
                Spacer(Modifier.height(3.dp))
                if (discPct > 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            TextFormatters.money(item.listPrice),
                            fontSize = 12.sp,
                            color = colors.mutedText,
                            textDecoration = TextDecoration.LineThrough
                        )
                        Text(
                            "-${discPct.toInt()}%: ${TextFormatters.money(discountedPrice)} · c/IVA: ${TextFormatters.money(finalPriceWithIva)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.mutedText
                        )
                    }
                } else {
                    Text(
                        "P. Lista: ${TextFormatters.money(item.listPrice)} → c/IVA (16%): ${TextFormatters.money(finalPriceWithIva)}",
                        fontSize = 12.sp,
                        color = colors.mutedText
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = TextFormatters.money(if (discPct > 0) discountedPrice else finalPriceWithIva),
                fontFamily = BarlowSemiCondensedFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = colors.text
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MdSecondaryButton(
                text = "Copiar p/ Cliente",
                icon = Icons.Default.ContentCopy,
                onClick = { onCopy(waText) },
                modifier = Modifier.weight(1f)
            )
            MdPrimaryButton(
                text = "Compartir Cliente",
                icon = Icons.Default.Share,
                containerColor = colors.green,
                onClick = { onShare(waText) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PublicInventoryItemRow(
    item: InventoryEntity,
    onAdd: (Int) -> Unit
) {
    val colors = MdSuiteTheme.colors
    val isAvail = item.available > 1
    var qtyText by remember(item.code) { mutableStateOf("1") }

    MdAccentCard(accentColor = if (isAvail) colors.green else colors.amber) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                item.code,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = colors.primaryBlue
            )
            MdStatusBadge(
                if (isAvail) "DISPONIBLE" else "NO DISPONIBLE POR EL MOMENTO",
                if (isAvail) BadgeTone.OK else BadgeTone.WARN
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(item.description, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = colors.text)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = qtyText,
                onValueChange = { qtyText = it.filter { ch -> ch.isDigit() }.take(4) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = mdTextFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.width(84.dp)
            )
            MdPrimaryButton(
                text = "+ Sumar al Listado",
                icon = Icons.Default.Add,
                onClick = { onAdd(qtyText.toIntOrNull()?.coerceAtLeast(1) ?: 1) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun UnavailEmailDialog(
    unavailItems: List<BatchUnavailItem>,
    userSignature: String,
    onCopy: (String) -> Unit,
    onSend: (to: String, subject: String, body: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MdSuiteTheme.colors
    val ts = remember { TextFormatters.nowDisplayStamp() }
    var to by remember { mutableStateOf("") }
    var comments by remember { mutableStateOf("") }
    var annex by remember { mutableStateOf("") }

    val subject = "Códigos No Disponibles - Refacciones MD (${ts.substringBefore(' ')})"
    val body = remember(unavailItems, to, comments, annex, ts, userSignature) {
        buildList {
            add("REPORTE DE CÓDIGOS Y CANTIDADES NO DISPONIBLES - REFACCIONES MD")
            add("Fecha y hora de envío: $ts")
            add("Usuario: $userSignature")
            if (annex.isNotBlank()) add("Anexo: ${annex.trim()}")
            if (comments.isNotBlank()) add("Comentarios: ${comments.trim()}")
            add("")
            add("DETALLE DE CÓDIGOS NO DISPONIBLES:")
            unavailItems.forEach { u ->
                add("Código: ${u.code} | ${u.reqQty.coerceAtLeast(1)}")
            }
        }.joinToString("\n")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "ENVIAR NO DISPONIBLES POR CORREO",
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
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.cyanSoft,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Text(
                        "Fecha y hora automática: $ts · $userSignature",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryBlue,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
                OutlinedTextField(
                    value = to,
                    onValueChange = { to = it },
                    label = { Text("Para (Correo destinatario)") },
                    placeholder = { Text("compras@refaccionesmd.com.mx") },
                    singleLine = true,
                    colors = mdTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = comments,
                    onValueChange = { comments = it },
                    label = { Text("Comentarios") },
                    minLines = 2,
                    colors = mdTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = annex,
                    onValueChange = { annex = it },
                    label = { Text("Anexo / Referencia adjunta") },
                    singleLine = true,
                    colors = mdTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = "Asunto: $subject\n\n$body",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Vista previa del correo") },
                    minLines = 5,
                    maxLines = 8,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    colors = mdTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onCopy("Asunto: $subject\n\n$body") }) {
                    Text("Copiar", fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = { onSend(to.trim(), subject, body) }) {
                    Text("Enviar Correo", fontWeight = FontWeight.Bold, color = colors.primaryBlue)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
