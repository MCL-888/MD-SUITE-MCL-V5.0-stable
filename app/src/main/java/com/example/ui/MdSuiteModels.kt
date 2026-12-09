package com.example.ui

import android.graphics.Bitmap
import com.example.data.XlsxSheet
import com.example.data.db.ClientEntity
import com.example.data.db.ReceivableEntity
import com.example.data.db.SalesDesgloseEntity
import com.example.data.db.SalesEntity

enum class AppThemeMode(val label: String) {
    AUTO("Auto"),
    LIGHT("Claro"),
    DARK("Oscuro")
}

enum class MdTab(val label: String, val routeId: String) {
    EXISTENCIAS("Existencias", "existencias"),
    COBRANZA("Cobranza", "cobranza"),
    ENVIOS("Envíos", "envios"),
    VENTAS("Ventas", "ventas"),
    CLIENTES("Clientes", "clientes"),
    CARGAS("Cargas", "cargas")
}

enum class ExSubTab(val label: String) {
    CONSULTA("Consulta"),
    LOTE("Por Lote (100)"),
    PUBLICO("Link Clientes")
}

enum class CobSubTab(val label: String) {
    FILTRO("Documentos por Cobrar"),
    CORREO("Tabla para Correo")
}

enum class MailPayMode(val label: String) {
    SINGLE("Un solo pago (varias entregas)"),
    PER_DOC("Un pago por cada entrega")
}

enum class PeriodFilter(val label: String) {
    ALL("TODO"),
    DAY("POR DÍA"),
    MONTH("POR MES")
}

enum class VenSubTab(val label: String) {
    MAIN("Avance y Reportes"),
    DESGLOSE("Desglose BGP / BGO")
}

enum class VenAmountFilter(val label: String) {
    ALL("Todos"),
    ZERO("Sin compra ($0)"),
    LT_5K("Menores a $5,000"),
    LT_10K("Menores a $10,000"),
    GT_50K("Superiores a $50,000"),
    CUSTOM("Monto personalizado")
}

enum class VenCustomOp(val label: String) {
    LT("Menor a (<)"),
    LTE("Menor o igual (≤)"),
    GT("Superior a (>)"),
    GTE("Mayor o igual (≥)")
}

enum class DesgloseCatFilter(val label: String) {
    ALL("Todas las categorías"),
    BGP2W("BGP 2W"),
    BGP3W("BGP 3W"),
    ADVANCE("ADVANCE"),
    BGO("BGO")
}

enum class DesgloseSortField(val label: String) {
    TOTAL("Total categoría(s)"),
    BGP2W("BGP 2W"),
    BGP3W("BGP 3W"),
    ADVANCE("ADVANCE"),
    BGO("BGO")
}

enum class CliAnalyticsMode(val label: String) {
    NONE("Sin selección"),
    TOP("Cliente Top"),
    TYPE("Por Tipo de Clientes"),
    GEO("Por Estado y Municipio"),
    LEVELS("Por Niveles de Compra")
}

enum class CliPurchaseLevel(val label: String) {
    ALL("Todos los niveles"),
    LT_5K("Menores a $5,000"),
    BETWEEN_5K_50K("$5,000 a $50,000"),
    GT_50K("Mayores a $50,000")
}

data class BatchAvailItem(
    val code: String,
    val desc: String,
    val reqQty: Int,
    val stock: Int,
    val billQty: Int,
    val missingQty: Int,
    val listPrice: Double,
    val discountedPrice: Double,
    val unitPrice: Double,
    val discPct: Double,
    val subtotal: Double
)

data class BatchUnavailItem(
    val code: String,
    val desc: String,
    val reqQty: Int,
    val stock: Int,
    val partial: Boolean
)

data class BatchQuoteResult(
    val clientLabel: String,
    val discPct: Double,
    val totalCot: Double,
    val avail: List<BatchAvailItem>,
    val unavail: List<BatchUnavailItem>,
    val simpleWaText: String,
    val mySimpleListText: String
)

data class PublicCartItem(
    val code: String,
    val desc: String,
    val qty: Int,
    val available: Boolean
)

data class CobClientGroup(
    val code: String,
    val name: String,
    val docs: List<ReceivableEntity>,
    val total: Double
)

data class CobFilterResult(
    val grouped: List<CobClientGroup>,
    val allFiltered: List<ReceivableEntity>,
    val totalAmount: Double,
    val simpleListText: String,
    val allWaText: String,
    val periodLabel: String
)

data class MailTableResult(
    val headers: List<String>,
    val rows: List<List<String>>,
    val docNumbers: List<String>,
    val itemAmounts: List<Double>,
    val total: Double,
    val payMode: MailPayMode,
    val htmlTable: String,
    val plainText: String
)

data class EnvItemView(
    val carrier: String,
    val guide: String,
    val tracking: String,
    val ref: String,
    val dest: String,
    val entrega: String,
    val pl: String,
    val status: String,
    val boxes: Int,
    val extraBadge: String
)

data class EnvGroupView(
    val clientCode: String,
    val clientName: String,
    val date: String,
    val items: List<EnvItemView>,
    val carriers: List<String>,
    val recipients: List<String>,
    val totalBoxes: Int,
    val hasBoxes: Boolean
)

data class VentasClientGroup(
    val clientCode: String,
    val clientName: String,
    val oTot: Double, val rTot: Double,
    val oRef: Double, val rRef: Double,
    val oMan: Double, val rMan: Double,
    val oDes: Double, val rDes: Double,
    val oLub: Double, val rLub: Double,
    val branches: List<SalesEntity>
)

data class DesgloseClientGroup(
    val clientCode: String,
    val clientName: String,
    val state: String,
    val bgp2w: Double,
    val bgp3w: Double,
    val advance: Double,
    val bgo: Double,
    val total: Double,
    val branches: List<SalesDesgloseEntity>
)

data class LinkedClientMetric(
    val client: ClientEntity,
    val facturado: Double,
    val objetivo: Double,
    val falta: Double,
    val pct: Int,
    val branchCount: Int,
    val hasSalesData: Boolean
)

data class ImagePreviewDialogState(
    val title: String,
    val fileBaseName: String,
    val bitmaps: List<Bitmap>,
    val enablePdfExport: Boolean = false
) {
    constructor(title: String, fileBaseName: String, bitmap: Bitmap, enablePdfExport: Boolean = false) :
        this(title, fileBaseName, listOf(bitmap), enablePdfExport)
}

data class ConcentradoExtraSheet(
    val tabName: String,
    val sheet: XlsxSheet
)
