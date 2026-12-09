package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.TextFormatters

data class BatchQuotePngItem(
    val code: String,
    val desc: String,
    val reqQty: Int,
    val billQty: Int,
    val listPrice: Double,
    val discountedPrice: Double,
    val unitPrice: Double,
    val discPct: Double,
    val subtotal: Double
)

data class BatchUnavailPngItem(
    val code: String,
    val desc: String,
    val reqQty: Int
)

data class PublicOrderPngItem(
    val code: String,
    val desc: String,
    val qty: Int,
    val avail: Boolean
)

data class CobranzaDocPngItem(
    val serie: String,
    val entrega: String,
    val cliente: String,
    val monto: String,
    val fecha: String,
    val referencia: String
)

data class VentasBranchPngItem(
    val branchName: String,
    val oTot: Double, val rTot: Double,
    val oRef: Double, val rRef: Double,
    val oMan: Double, val rMan: Double,
    val oDes: Double, val rDes: Double,
    val oLub: Double, val rLub: Double
)

data class VentasGroupPngData(
    val clientCode: String,
    val clientName: String,
    val periodLabel: String = "",
    val oTot: Double, val rTot: Double,
    val oRef: Double, val rRef: Double,
    val oMan: Double, val rMan: Double,
    val oDes: Double, val rDes: Double,
    val oLub: Double, val rLub: Double,
    val branches: List<VentasBranchPngItem>
)

data class VentasSummaryRowPng(
    val clientCode: String,
    val clientName: String,
    val branchCount: Int,
    val rTot: Double,
    val oTot: Double,
    val pct: Int,
    val falta: Double
)

data class DesgloseRowPng(
    val label: String,
    val subLabel: String,
    val state: String,
    val bgp2w: Double,
    val bgp3w: Double,
    val advance: Double,
    val bgo: Double,
    val total: Double,
    val isBranchRow: Boolean = false
)

data class AnalyticsPngRow(
    val isGroupHeader: Boolean = false,
    val label: String = "",
    val rightVal: String = "",
    val codeLine: String = "",
    val nameLine: String = "",
    val subLine: String = "",
    val rightTop: String = "",
    val rightMid: String = ""
)

object CardImageRenderer {

    private const val SCALE = 2f
    private const val CARD_W = 460f
    private const val WIDE_W = 600f
    private const val AUDIT_FOOTER_H = 24f

    private fun loadTypefaces(context: Context): Pair<Typeface, Typeface> {
        val heading = runCatching { ResourcesCompat.getFont(context, R.font.barlow_semi_condensed) }.getOrNull()
            ?: Typeface.DEFAULT_BOLD
        val body = runCatching { ResourcesCompat.getFont(context, R.font.barlow) }.getOrNull()
            ?: Typeface.DEFAULT
        return heading to body
    }

    private fun paint(
        color: Int,
        size: Float,
        typeface: Typeface,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        this.typeface = if (bold) Typeface.create(typeface, Typeface.BOLD) else typeface
        textAlign = align
    }

    private fun fillPaint(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    private fun strokePaint(color: Int, strokeW: Float = 1f): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = strokeW
    }

    private fun drawRoundedBox(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        r: Float,
        fillColor: Int,
        borderColor: Int? = null
    ) {
        val rect = RectF(x, y, x + w, y + h)
        canvas.drawRoundRect(rect, r, r, fillPaint(fillColor))
        if (borderColor != null) {
            canvas.drawRoundRect(rect, r, r, strokePaint(borderColor, 1f))
        }
    }

    private fun drawAuditFooter(
        canvas: Canvas,
        width: Float,
        height: Float,
        tfBody: Typeface,
        userSignature: String
    ) {
        val barTop = height - AUDIT_FOOTER_H
        canvas.drawRect(0f, barTop, width, height, fillPaint(Color.parseColor("#E2E8F0")))
        canvas.drawLine(0f, barTop, width, barTop, strokePaint(Color.parseColor("#CBD5E1"), 1f))
        val stamp = "Exportado: ${TextFormatters.nowDisplayStamp()} · Usuario: ${userSignature.ifBlank { "Refacciones MD" }}"
        canvas.drawText(
            stamp.take(78),
            width / 2f,
            height - 8f,
            paint(Color.parseColor("#334155"), 9.2f, tfBody, true, Paint.Align.CENTER)
        )
    }

    fun renderCotizacionLotePages(
        context: Context,
        clientLabel: String,
        discPct: Double,
        totalCot: Double,
        items: List<BatchQuotePngItem>,
        unavailItems: List<BatchUnavailPngItem>,
        userSignature: String,
        chunkSize: Int = 20
    ): List<Bitmap> {
        val safeChunk = chunkSize.coerceAtLeast(1)
        val itemChunks = if (items.isEmpty()) listOf(emptyList()) else items.chunked(safeChunk)
        val totalPages = itemChunks.size
        return itemChunks.mapIndexed { pageIdx, chunk ->
            val includeUnavail = (pageIdx == totalPages - 1)
            renderCotizacionLoteSinglePage(
                context = context,
                clientLabel = clientLabel,
                discPct = discPct,
                totalCot = totalCot,
                totalAvailCount = items.size,
                totalUnavailCount = unavailItems.size,
                pageItems = chunk,
                pageUnavailItems = if (includeUnavail) unavailItems else emptyList(),
                pageNum = pageIdx + 1,
                totalPages = totalPages,
                userSignature = userSignature
            )
        }
    }

    private fun renderCotizacionLoteSinglePage(
        context: Context,
        clientLabel: String,
        discPct: Double,
        totalCot: Double,
        totalAvailCount: Int,
        totalUnavailCount: Int,
        pageItems: List<BatchQuotePngItem>,
        pageUnavailItems: List<BatchUnavailPngItem>,
        pageNum: Int,
        totalPages: Int,
        userSignature: String
    ): Bitmap {
        val (tfHead, tfBody) = loadTypefaces(context)
        val availCardH = 68f
        val unavailCardH = 44f
        val availSectionH = if (pageItems.isNotEmpty()) 36f + pageItems.size * (availCardH + 8f) else 42f
        val unavailSectionH = if (pageUnavailItems.isNotEmpty()) 38f + pageUnavailItems.size * (unavailCardH + 7f) else 0f
        val midNoticeH = 24f
        val h = (76f + 64f + 14f + availSectionH + midNoticeH +
            (if (unavailSectionH > 0f) 12f + unavailSectionH else 0f) + 16f + AUDIT_FOOTER_H).coerceAtMost(7500f)

        val bmp = Bitmap.createBitmap((CARD_W * SCALE).toInt(), (h * SCALE).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(SCALE, SCALE)

        c.drawColor(Color.parseColor("#EEF2F7"))
        c.drawRect(0f, 0f, CARD_W, 72f, fillPaint(Color.parseColor("#091E3A")))
        val pageTag = if (totalPages > 1) " · PÁG $pageNum/$totalPages" else ""
        val subHdr = (if (clientLabel.isNotBlank()) "${clientLabel.uppercase().take(22)} · " else "REFACCIONES MD · ") +
            (if (discPct > 0) "DESC. ${discPct}% + IVA 16%" else "IVA 16%") + pageTag
        c.drawText(subHdr, 18f, 25f, paint(Color.parseColor("#38BDF8"), 11f, tfHead, true))
        c.drawText("TOTAL COTIZADO: ${TextFormatters.money(totalCot)}", 18f, 52f, paint(Color.WHITE, 17f, tfHead, true))

        var y = 82f
        val kpiGap = 8f
        val kpiW = (CARD_W - 28f - kpiGap * 2) / 3f
        val kpis = listOf(
            Triple("DISPONIBLES", totalAvailCount.toString(), "#15803D"),
            Triple("NO DISPONIBLES", totalUnavailCount.toString(), "#DC2626"),
            Triple(if (discPct > 0) "COTIZACIÓN (-${discPct.toInt()}%)" else "COTIZACIÓN", TextFormatters.money(totalCot), "#10223B")
        )
        kpis.forEachIndexed { idx, (lbl, v, col) ->
            val kx = 14f + idx * (kpiW + kpiGap)
            drawRoundedBox(c, kx, y, kpiW, 56f, 10f, Color.WHITE, Color.parseColor("#D8E2EE"))
            c.drawText(lbl, kx + 9f, y + 18f, paint(Color.parseColor("#5A6E89"), 9.5f, tfBody, true))
            c.drawText(v, kx + 9f, y + 41f, paint(Color.parseColor(col), 14.5f, tfHead, true))
        }
        y += 68f

        drawRoundedBox(c, 14f, y, CARD_W - 28f, availSectionH, 12f, Color.WHITE, Color.parseColor("#D8E2EE"))
        val availTitle = if (totalPages > 1) "DISPONIBLES (PÁG $pageNum/$totalPages · ${pageItems.size} CÓD.)" else "DISPONIBLES (${pageItems.size})"
        c.drawText(availTitle, 26f, y + 22f, paint(Color.parseColor("#10223B"), 13f, tfHead, true))
        c.drawText(
            if (discPct > 0) "Desc. ${discPct}% + IVA 16%" else "Precio c/IVA 16%",
            CARD_W - 26f, y + 22f,
            paint(Color.parseColor("#15803D"), 10.5f, tfBody, true, Paint.Align.RIGHT)
        )

        var iy = y + 32f
        for (it in pageItems) {
            drawRoundedBox(c, 22f, iy, CARD_W - 44f, availCardH, 10f, Color.parseColor("#F6F8FB"), Color.parseColor("#D8E2EE"))
            c.drawText(
                "${it.code} · Solicitado: ${it.reqQty} · Surtir: ${it.billQty} pza",
                32f, iy + 18f, paint(Color.parseColor("#0B5ED7"), 11f, Typeface.MONOSPACE, true)
            )
            c.drawText(
                TextFormatters.money(it.subtotal),
                CARD_W - 32f, iy + 22f, paint(Color.parseColor("#10223B"), 15f, tfHead, true, Paint.Align.RIGHT)
            )
            c.drawText(it.desc.take(36), 32f, iy + 36f, paint(Color.parseColor("#10223B"), 12.5f, tfBody, true))
            val detail = if (it.discPct > 0) {
                "P. Lista: ${TextFormatters.money(it.listPrice)} → -${it.discPct}%: ${TextFormatters.money(it.discountedPrice)} → Unit c/IVA: ${TextFormatters.money(it.unitPrice)}"
            } else {
                "P. Lista: ${TextFormatters.money(it.listPrice)} → Unit c/IVA: ${TextFormatters.money(it.unitPrice)}"
            }
            c.drawText(detail.take(58), 32f, iy + 54f, paint(Color.parseColor("#5A6E89"), 10f, tfBody, false))
            iy += availCardH + 8f
        }
        y += availSectionH + 8f

        c.drawText(
            "Sujeto a disponibilidad y cambio de precios sin previo aviso.",
            CARD_W / 2f, y + 12f, paint(Color.parseColor("#5A6E89"), 9.5f, tfBody, false, Paint.Align.CENTER)
        )
        y += midNoticeH + 6f

        if (pageUnavailItems.isNotEmpty()) {
            drawRoundedBox(c, 14f, y, CARD_W - 28f, unavailSectionH, 12f, Color.WHITE, Color.parseColor("#D8E2EE"))
            c.drawText("NO DISPONIBLES (${pageUnavailItems.size})", 26f, y + 22f, paint(Color.parseColor("#10223B"), 13.5f, tfHead, true))
            var uy = y + 32f
            for (u in pageUnavailItems) {
                drawRoundedBox(c, 22f, uy, CARD_W - 44f, unavailCardH, 9f, Color.parseColor("#F6F8FB"), Color.parseColor("#D8E2EE"))
                c.drawText(
                    "${u.code} · Cant. no disponible: ${u.reqQty}",
                    32f, uy + 18f, paint(Color.parseColor("#0B5ED7"), 11f, Typeface.MONOSPACE, true)
                )
                val cleanDesc = if (u.desc.isBlank() || u.desc.contains("no encontrado", ignoreCase = true)) "No disponible" else u.desc
                c.drawText(cleanDesc.take(44), 32f, uy + 35f, paint(Color.parseColor("#5A6E89"), 11f, tfBody, false))
                uy += unavailCardH + 7f
            }
        }

        drawAuditFooter(c, CARD_W, h, tfBody, userSignature)
        return bmp
    }

    fun renderPublicOrderCard(
        context: Context,
        clientName: String,
        clientPhone: String,
        comments: String,
        actLabel: String,
        items: List<PublicOrderPngItem>,
        userSignature: String
    ): Bitmap {
        val (tfHead, tfBody) = loadTypefaces(context)
        val w = 480f
        val rowH = 54f
        val cleanComments = comments.trim()
        val commentLines = if (cleanComments.isNotEmpty()) {
            cleanComments.chunked(54).take(4)
        } else {
            emptyList()
        }
        val commentBoxH = if (commentLines.isNotEmpty()) 26f + commentLines.size * 15f + 8f else 0f
        val h = (176f + items.size.coerceAtLeast(1) * (rowH + 6f) +
            (if (commentBoxH > 0f) commentBoxH + 10f else 0f) + 26f + AUDIT_FOOTER_H).coerceAtMost(7500f)

        val bmp = Bitmap.createBitmap((w * SCALE).toInt(), (h * SCALE).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(SCALE, SCALE)

        c.drawColor(Color.parseColor("#EEF2F7"))
        c.drawRect(0f, 0f, w, 74f, fillPaint(Color.parseColor("#091E3A")))
        c.drawText("CONSULTA DE DISPONIBILIDAD · REFACCIONES MD", 18f, 25f, paint(Color.parseColor("#38BDF8"), 11.5f, tfHead, true))
        c.drawText("Solicitud de Refacciones", 18f, 52f, paint(Color.WHITE, 17f, tfHead, true))

        drawRoundedBox(c, 14f, 84f, w - 28f, 48f, 10f, Color.WHITE, Color.parseColor("#D8E2EE"))
        c.drawText(
            "Cliente: ${clientName.ifBlank { "No especificado" }.take(42)}",
            24f, 103f, paint(Color.parseColor("#10223B"), 12f, tfBody, true)
        )
        val metaLine = "Solicitud: ${TextFormatters.nowDisplayStamp()}" +
            if (clientPhone.isNotBlank()) " · Tel: ${clientPhone.take(18)}" else ""
        c.drawText(metaLine, 24f, 121f, paint(Color.parseColor("#5A6E89"), 10.8f, tfBody, false))

        var y = 142f
        drawRoundedBox(c, 14f, y, w - 28f, 26f, 7f, Color.parseColor("#0B5ED7"))
        c.drawText("#  CÓDIGO · DESCRIPCIÓN", 24f, y + 17f, paint(Color.WHITE, 10.5f, tfHead, true))
        c.drawText("CANT | ESTATUS", w - 24f, y + 17f, paint(Color.WHITE, 10.5f, tfHead, true, Paint.Align.RIGHT))
        y += 32f

        items.forEachIndexed { idx, it ->
            drawRoundedBox(c, 14f, y, w - 28f, rowH, 9f, Color.WHITE, Color.parseColor("#D8E2EE"))
            c.drawText("${idx + 1}. ${it.code}", 24f, y + 19f, paint(Color.parseColor("#0B5ED7"), 12f, Typeface.MONOSPACE, true))
            val statusColor = if (it.avail) Color.parseColor("#15803D") else Color.parseColor("#92400E")
            val statusTxt = "${it.qty} pza · ${if (it.avail) "DISPONIBLE" else "NO DISPONIBLE"}"
            c.drawText(statusTxt, w - 24f, y + 19f, paint(statusColor, 11f, tfBody, true, Paint.Align.RIGHT))
            c.drawText(it.desc.take(50), 24f, y + 39f, paint(Color.parseColor("#10223B"), 11.5f, tfBody, true))
            y += rowH + 6f
        }

        if (commentLines.isNotEmpty()) {
            drawRoundedBox(c, 14f, y, w - 28f, commentBoxH, 9f, Color.WHITE, Color.parseColor("#D8E2EE"))
            c.drawText("COMENTARIOS:", 24f, y + 16f, paint(Color.parseColor("#5A6E89"), 10.5f, tfHead, true))
            commentLines.forEachIndexed { lIdx, ln ->
                c.drawText(ln, 24f, y + 32f + lIdx * 15f, paint(Color.parseColor("#10223B"), 11f, tfBody, false))
            }
            y += commentBoxH + 8f
        }

        c.drawText(
            actLabel,
            w / 2f,
            h - AUDIT_FOOTER_H - 8f,
            paint(Color.parseColor("#5A6E89"), 10f, tfBody, true, Paint.Align.CENTER)
        )
        drawAuditFooter(c, w, h, tfBody, userSignature)
        return bmp
    }

    fun renderCobranzaCliente(
        context: Context,
        code: String,
        title: String,
        totalHighlight: String,
        docs: List<CobranzaDocPngItem>,
        userSignature: String
    ): Bitmap {
        val (tfHead, tfBody) = loadTypefaces(context)
        val cardH = 88f
        val h = (148f + docs.size.coerceAtLeast(1) * (cardH + 8f) + 12f + AUDIT_FOOTER_H).coerceAtMost(7500f)
        val bmp = Bitmap.createBitmap((CARD_W * SCALE).toInt(), (h * SCALE).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(SCALE, SCALE)

        c.drawColor(Color.parseColor("#EEF2F7"))
        c.drawRect(0f, 0f, CARD_W, 74f, fillPaint(Color.parseColor("#091E3A")))
        c.drawText("REFACCIONES MD · COBRANZA · $code", 18f, 25f, paint(Color.parseColor("#38BDF8"), 12f, tfHead, true))
        c.drawText(title.take(38), 18f, 52f, paint(Color.WHITE, 16.5f, tfHead, true))

        drawRoundedBox(c, 14f, 84f, CARD_W - 28f, 36f, 10f, Color.parseColor("#E0F2FE"))
        c.drawText("TOTAL POR COBRAR: $totalHighlight", 24f, 107f, paint(Color.parseColor("#0B5ED7"), 14.5f, tfHead, true))

        var cy = 130f
        docs.forEachIndexed { idx, doc ->
            drawRoundedBox(c, 14f, cy, CARD_W - 28f, cardH, 11f, Color.WHITE, Color.parseColor("#D8E2EE"))
            c.drawRoundRect(RectF(14f, cy, 20f, cy + cardH), 4f, 4f, fillPaint(Color.parseColor("#0B5ED7")))

            c.drawText(
                "Serie: ${doc.serie.ifEmpty { "-" }} · Entrega: ${doc.entrega.ifEmpty { "-" }} · Fecha: ${doc.fecha.ifEmpty { "-" }}",
                28f, cy + 19f, paint(Color.parseColor("#0B5ED7"), 11f, tfBody, true)
            )
            c.drawText(doc.monto, CARD_W - 24f, cy + 20f, paint(Color.parseColor("#10223B"), 14f, tfHead, true, Paint.Align.RIGHT))
            c.drawText("Cliente: ${doc.cliente.take(44)}", 28f, cy + 39f, paint(Color.parseColor("#10223B"), 12f, tfBody, true))

            val refLabelPaint = paint(Color.parseColor("#5A6E89"), 11f, tfBody, false)
            c.drawText("Referencia: ", 28f, cy + 59f, refLabelPaint)
            val refVal = doc.referencia.trim()
            if (refVal.isNotEmpty()) {
                val lblW = refLabelPaint.measureText("Referencia: ")
                val isMdv = refVal.startsWith("MDVOR", ignoreCase = true)
                val refPaint = paint(
                    if (isMdv) Color.parseColor("#0284C7") else Color.parseColor("#10223B"),
                    if (isMdv) 11.5f else 11f,
                    Typeface.MONOSPACE,
                    isMdv
                )
                c.drawText(refVal.take(36), 28f + lblW, cy + 59f, refPaint)
            }
            c.drawText("#${idx + 1}", CARD_W - 24f, cy + 77f, paint(Color.parseColor("#8FA3BE"), 9.5f, tfBody, false, Paint.Align.RIGHT))
            cy += cardH + 8f
        }
        drawAuditFooter(c, CARD_W, h, tfBody, userSignature)
        return bmp
    }

    fun renderGenericCard(
        context: Context,
        code: String,
        title: String,
        highlight: String,
        lines: List<String>,
        userSignature: String
    ): Bitmap {
        val (tfHead, tfBody) = loadTypefaces(context)
        val h = (156f + lines.size.coerceAtLeast(1) * 26f + 16f + AUDIT_FOOTER_H).coerceAtMost(7500f)
        val bmp = Bitmap.createBitmap((CARD_W * SCALE).toInt(), (h * SCALE).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(SCALE, SCALE)

        c.drawColor(Color.WHITE)
        c.drawRect(0f, 0f, CARD_W, 78f, fillPaint(Color.parseColor("#091E3A")))
        c.drawText("REFACCIONES MD · $code", 20f, 28f, paint(Color.parseColor("#38BDF8"), 12.5f, tfHead, true))
        c.drawText(title.take(36), 20f, 56f, paint(Color.WHITE, 17f, tfHead, true))

        drawRoundedBox(c, 20f, 90f, CARD_W - 40f, 38f, 10f, Color.parseColor("#E0F2FE"))
        c.drawText("RESUMEN: $highlight", 30f, 114f, paint(Color.parseColor("#0B5ED7"), 15f, tfHead, true))

        val linePaint = paint(Color.parseColor("#10223B"), 13f, tfBody, false)
        lines.forEachIndexed { idx, ln ->
            c.drawText(ln.take(54), 22f, 150f + idx * 26f, linePaint)
        }
        drawAuditFooter(c, CARD_W, h, tfBody, userSignature)
        return bmp
    }

    private fun drawCatBoxes(
        c: Canvas,
        tfBody: Typeface,
        x: Float,
        y: Float,
        w: Float,
        cats: List<Triple<String, Double, Double>>
    ): Float {
        val gap = 8f
        val boxW = (w - gap) / 2f
        val boxH = 54f
        cats.forEachIndexed { idx, (lbl, r, o) ->
            val col = idx % 2
            val row = idx / 2
            val bx = x + col * (boxW + gap)
            val by = y + row * (boxH + gap)
            drawRoundedBox(c, bx, by, boxW, boxH, 8f, Color.parseColor("#F6F8FB"), Color.parseColor("#D8E2EE"))
            val p = if (o > 0) Math.round((r / o) * 100).toInt() else if (r > 0) 100 else 0
            val fPct = if (o > 0) (100 - p).coerceAtLeast(0) else 0
            val fMny = (o - r).coerceAtLeast(0.0)

            c.drawText(lbl.uppercase(), bx + 8f, by + 15f, paint(Color.parseColor("#5A6E89"), 10f, tfBody, true))
            c.drawText(
                if (fPct > 0) "Falta $fPct%" else "100% OK",
                bx + boxW - 8f, by + 15f,
                paint(if (fPct > 0) Color.parseColor("#DC2626") else Color.parseColor("#16A34A"), 10f, tfBody, true, Paint.Align.RIGHT)
            )
            c.drawText(
                "${TextFormatters.money(r)} / ${TextFormatters.money(o)}",
                bx + 8f, by + 32f, paint(Color.parseColor("#10223B"), 11f, tfBody, true)
            )
            c.drawText(
                if (fMny > 0) "Falta: ${TextFormatters.money(fMny)}" else "Objetivo alcanzado",
                bx + 8f, by + 47f,
                paint(if (fMny > 0) Color.parseColor("#DC2626") else Color.parseColor("#16A34A"), 10f, tfBody, false)
            )
        }
        return boxH * 2 + gap
    }

    fun renderVentasAvance(
        context: Context,
        g: VentasGroupPngData,
        userSignature: String
    ): Bitmap {
        val (tfHead, tfBody) = loadTypefaces(context)
        val pct = if (g.oTot > 0) Math.round((g.rTot / g.oTot) * 100).toInt() else 0
        val faltaPct = if (g.oTot > 0) (100 - pct).coerceAtLeast(0) else 0
        val falta = (g.oTot - g.rTot).coerceAtLeast(0.0)

        var h = 78f + 86f + 124f + 18f + AUDIT_FOOTER_H
        if (g.branches.isNotEmpty()) h += 32f + g.branches.size * 196f
        h = h.coerceAtMost(7500f)

        val bmp = Bitmap.createBitmap((CARD_W * SCALE).toInt(), (h * SCALE).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(SCALE, SCALE)

        c.drawColor(Color.parseColor("#EEF2F7"))
        c.drawRect(0f, 0f, CARD_W, 74f, fillPaint(Color.parseColor("#091E3A")))
        val periodPart = if (g.periodLabel.isNotBlank()) " · ${g.periodLabel.uppercase().take(16)}" else ""
        c.drawText(
            "REFACCIONES MD · VENTAS · ${g.clientCode} (${g.branches.size} SUC.)$periodPart",
            18f, 26f, paint(Color.parseColor("#38BDF8"), 10.8f, tfHead, true)
        )
        c.drawText(g.clientName.take(38), 18f, 52f, paint(Color.WHITE, 16.5f, tfHead, true))

        var y = 86f
        drawRoundedBox(c, 14f, y, CARD_W - 28f, h - y - AUDIT_FOOTER_H - 12f, 14f, Color.WHITE, Color.parseColor("#D8E2EE"))
        y += 14f

        c.drawText("Facturado: ${TextFormatters.money(g.rTot)}", 28f, y + 12f, paint(Color.parseColor("#10223B"), 13f, tfBody, true))
        c.drawText("$pct%", CARD_W - 28f, y + 14f, paint(Color.parseColor("#0B5ED7"), 20f, tfHead, true, Paint.Align.RIGHT))
        c.drawText(
            if (faltaPct > 0) "Falta $faltaPct%" else "Meta cumplida",
            CARD_W - 28f, y + 30f,
            paint(if (faltaPct > 0) Color.parseColor("#DC2626") else Color.parseColor("#16A34A"), 12f, tfBody, true, Paint.Align.RIGHT)
        )
        c.drawText("Objetivo Total: ${TextFormatters.money(g.oTot)}", 28f, y + 29f, paint(Color.parseColor("#5A6E89"), 12f, tfBody, false))

        val barY = y + 38f
        val barW = CARD_W - 56f
        drawRoundedBox(c, 28f, barY, barW, 9f, 4.5f, Color.parseColor("#D8E2EE"))
        val progCol = when {
            pct >= 80 -> Color.parseColor("#16A34A")
            pct >= 40 -> Color.parseColor("#0096C7")
            else -> Color.parseColor("#D97706")
        }
        val fillW = (barW * (pct.coerceIn(0, 100) / 100f))
        if (fillW > 0f) drawRoundedBox(c, 28f, barY, fillW, 9f, 4.5f, progCol)

        c.drawText(
            "Falta para objetivo: ${TextFormatters.money(falta)} ($faltaPct%)",
            28f, barY + 24f,
            paint(if (falta > 0) Color.parseColor("#DC2626") else Color.parseColor("#16A34A"), 12f, tfBody, true)
        )

        y = barY + 34f
        y += drawCatBoxes(
            c, tfBody, 28f, y, barW,
            listOf(
                Triple("Refacciones", g.rRef, g.oRef),
                Triple("Mantenimiento", g.rMan, g.oMan),
                Triple("Desgaste", g.rDes, g.oDes),
                Triple("Lubricante", g.rLub, g.oLub)
            )
        ) + 14f

        if (g.branches.isNotEmpty()) {
            c.drawLine(28f, y, CARD_W - 28f, y, strokePaint(Color.parseColor("#D8E2EE"), 1f))
            y += 18f
            c.drawText("DESGLOSE POR SUCURSAL (${g.branches.size})", 28f, y, paint(Color.parseColor("#5A6E89"), 11.5f, tfHead, true))
            y += 10f

            for (s in g.branches) {
                val sp = if (s.oTot > 0) Math.round((s.rTot / s.oTot) * 100).toInt() else 0
                val sfPct = if (s.oTot > 0) (100 - sp).coerceAtLeast(0) else 0
                val sfMny = (s.oTot - s.rTot).coerceAtLeast(0.0)
                drawRoundedBox(c, 26f, y, CARD_W - 52f, 184f, 10f, Color.WHITE, Color.parseColor("#CBD5E1"))
                c.drawText(s.branchName.take(30), 36f, y + 19f, paint(Color.parseColor("#10223B"), 13f, tfBody, true))
                c.drawText("${TextFormatters.money(s.rTot)} / ${TextFormatters.money(s.oTot)}", 36f, y + 34f, paint(Color.parseColor("#5A6E89"), 11.5f, tfBody, false))
                c.drawText("$sp%", CARD_W - 36f, y + 19f, paint(Color.parseColor("#0B5ED7"), 13.5f, tfHead, true, Paint.Align.RIGHT))
                c.drawText(
                    if (sfPct > 0) "Falta $sfPct% (${TextFormatters.money(sfMny)})" else "100% OK",
                    CARD_W - 36f, y + 34f,
                    paint(if (sfPct > 0) Color.parseColor("#DC2626") else Color.parseColor("#16A34A"), 11f, tfBody, true, Paint.Align.RIGHT)
                )
                val sBarW = CARD_W - 72f
                drawRoundedBox(c, 36f, y + 41f, sBarW, 6f, 3f, Color.parseColor("#D8E2EE"))
                val sCol = when {
                    sp >= 80 -> Color.parseColor("#16A34A")
                    sp >= 40 -> Color.parseColor("#0096C7")
                    else -> Color.parseColor("#D97706")
                }
                val sFill = sBarW * (sp.coerceIn(0, 100) / 100f)
                if (sFill > 0f) drawRoundedBox(c, 36f, y + 41f, sFill, 6f, 3f, sCol)

                drawCatBoxes(
                    c, tfBody, 36f, y + 54f, sBarW,
                    listOf(
                        Triple("Refacciones", s.rRef, s.oRef),
                        Triple("Mantenimiento", s.rMan, s.oMan),
                        Triple("Desgaste", s.rDes, s.oDes),
                        Triple("Lubricante", s.rLub, s.oLub)
                    )
                )
                y += 194f
            }
        }
        drawAuditFooter(c, CARD_W, h, tfBody, userSignature)
        return bmp
    }

    fun renderVentasSingleBranch(
        context: Context,
        clientCode: String,
        clientName: String,
        periodLabel: String,
        branch: VentasBranchPngItem,
        userSignature: String
    ): Bitmap {
        return renderVentasAvance(
            context = context,
            g = VentasGroupPngData(
                clientCode = clientCode,
                clientName = "${clientName.take(26)} · ${branch.branchName.take(18)}",
                periodLabel = periodLabel,
                oTot = branch.oTot,
                rTot = branch.rTot,
                oRef = branch.oRef,
                rRef = branch.rRef,
                oMan = branch.oMan,
                rMan = branch.rMan,
                oDes = branch.oDes,
                rDes = branch.rDes,
                oLub = branch.oLub,
                rLub = branch.rLub,
                branches = emptyList()
            ),
            userSignature = userSignature
        )
    }

    fun renderVentasSummaryPages(
        context: Context,
        filterLabel: String,
        periodLabel: String,
        rows: List<VentasSummaryRowPng>,
        totalFact: Double,
        totalObj: Double,
        userSignature: String,
        chunkSize: Int = 22
    ): List<Bitmap> {
        val (tfHead, tfBody) = loadTypefaces(context)
        val chunks = if (rows.isEmpty()) listOf(emptyList()) else rows.chunked(chunkSize.coerceAtLeast(1))
        val totalPages = chunks.size
        val pctGlobal = if (totalObj > 0) Math.round((totalFact / totalObj) * 100).toInt() else 0

        return chunks.mapIndexed { pageIdx, chunk ->
            val showKpis = pageIdx == 0
            val kpiBlockH = if (showKpis) 64f else 0f
            val rowH = 44f
            val h = (76f + kpiBlockH + 34f + chunk.size.coerceAtLeast(1) * (rowH + 5f) + 18f + AUDIT_FOOTER_H).coerceAtMost(7500f)
            val bmp = Bitmap.createBitmap((WIDE_W * SCALE).toInt(), (h * SCALE).toInt(), Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.scale(SCALE, SCALE)

            c.drawColor(Color.parseColor("#EEF2F7"))
            c.drawRect(0f, 0f, WIDE_W, 70f, fillPaint(Color.parseColor("#091E3A")))
            val pageTag = if (totalPages > 1) " · PÁG ${pageIdx + 1}/$totalPages" else ""
            c.drawText(
                "REFACCIONES MD · REPORTE DE VENTAS · ${periodLabel.uppercase().take(20)}$pageTag",
                18f, 24f, paint(Color.parseColor("#38BDF8"), 11.5f, tfHead, true)
            )
            c.drawText(
                "$filterLabel (${rows.size} clientes)",
                18f, 50f, paint(Color.WHITE, 16.5f, tfHead, true)
            )

            var y = 80f
            if (showKpis) {
                val gap = 8f
                val kW = (WIDE_W - 28f - gap * 2) / 3f
                val kpis = listOf(
                    Triple("FACTURADO FILTRO", TextFormatters.money(totalFact), "#0B5ED7"),
                    Triple("OBJETIVO FILTRO", TextFormatters.money(totalObj), "#10223B"),
                    Triple("AVANCE GLOBAL", "$pctGlobal%", if (pctGlobal >= 80) "#15803D" else "#D97706")
                )
                kpis.forEachIndexed { idx, (lbl, v, col) ->
                    val kx = 14f + idx * (kW + gap)
                    drawRoundedBox(c, kx, y, kW, 54f, 10f, Color.WHITE, Color.parseColor("#D8E2EE"))
                    c.drawText(lbl, kx + 10f, y + 18f, paint(Color.parseColor("#5A6E89"), 10f, tfBody, true))
                    c.drawText(v, kx + 10f, y + 40f, paint(Color.parseColor(col), 16f, tfHead, true))
                }
                y += 64f
            }

            drawRoundedBox(c, 14f, y, WIDE_W - 28f, 26f, 7f, Color.parseColor("#0B5ED7"))
            c.drawText("CLIENTE / SUCURSALES", 24f, y + 17f, paint(Color.WHITE, 10.5f, tfHead, true))
            c.drawText("FACTURADO / OBJETIVO", WIDE_W - 140f, y + 17f, paint(Color.WHITE, 10.5f, tfHead, true, Paint.Align.RIGHT))
            c.drawText("AVANCE / FALTA", WIDE_W - 24f, y + 17f, paint(Color.WHITE, 10.5f, tfHead, true, Paint.Align.RIGHT))
            y += 32f

            for (r in chunk) {
                drawRoundedBox(c, 14f, y, WIDE_W - 28f, rowH, 9f, Color.WHITE, Color.parseColor("#D8E2EE"))
                c.drawText(
                    "${r.clientCode} · ${r.clientName.take(28)}",
                    24f, y + 18f, paint(Color.parseColor("#10223B"), 12f, tfBody, true)
                )
                c.drawText(
                    "${r.branchCount} ${if (r.branchCount == 1) "sucursal" else "sucursales"}",
                    24f, y + 34f, paint(Color.parseColor("#5A6E89"), 10.5f, tfBody, false)
                )
                c.drawText(
                    TextFormatters.money(r.rTot),
                    WIDE_W - 140f, y + 18f, paint(Color.parseColor("#0B5ED7"), 12.5f, tfHead, true, Paint.Align.RIGHT)
                )
                c.drawText(
                    "Obj: ${TextFormatters.money(r.oTot)}",
                    WIDE_W - 140f, y + 34f, paint(Color.parseColor("#5A6E89"), 10f, tfBody, false, Paint.Align.RIGHT)
                )
                val pctCol = if (r.pct >= 80) Color.parseColor("#15803D") else if (r.pct >= 40) Color.parseColor("#0096C7") else Color.parseColor("#D97706")
                c.drawText(
                    "${r.pct}%",
                    WIDE_W - 24f, y + 18f, paint(pctCol, 13f, tfHead, true, Paint.Align.RIGHT)
                )
                c.drawText(
                    if (r.falta > 0) "Falta ${TextFormatters.money(r.falta)}" else "100% OK",
                    WIDE_W - 24f, y + 34f, paint(if (r.falta > 0) Color.parseColor("#DC2626") else Color.parseColor("#15803D"), 10f, tfBody, true, Paint.Align.RIGHT)
                )
                y += rowH + 5f
            }

            drawAuditFooter(c, WIDE_W, h, tfBody, userSignature)
            bmp
        }
    }

    fun renderDesglosePages(
        context: Context,
        periodLabel: String,
        filterSummary: String,
        rows: List<DesgloseRowPng>,
        sum2w: Double,
        sum3w: Double,
        sumAdv: Double,
        sumBgo: Double,
        sumTotal: Double,
        userSignature: String,
        chunkSize: Int = 20
    ): List<Bitmap> {
        val (tfHead, tfBody) = loadTypefaces(context)
        val chunks = if (rows.isEmpty()) listOf(emptyList()) else rows.chunked(chunkSize.coerceAtLeast(1))
        val totalPages = chunks.size

        return chunks.mapIndexed { pageIdx, chunk ->
            val showKpis = pageIdx == 0
            val kpiBlockH = if (showKpis) 58f else 0f
            val rowH = 38f
            val h = (76f + kpiBlockH + 34f + chunk.size.coerceAtLeast(1) * (rowH + 4f) + 18f + AUDIT_FOOTER_H).coerceAtMost(7500f)
            val bmp = Bitmap.createBitmap((WIDE_W * SCALE).toInt(), (h * SCALE).toInt(), Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.scale(SCALE, SCALE)

            c.drawColor(Color.parseColor("#EEF2F7"))
            c.drawRect(0f, 0f, WIDE_W, 70f, fillPaint(Color.parseColor("#091E3A")))
            val pageTag = if (totalPages > 1) " · PÁG ${pageIdx + 1}/$totalPages" else ""
            c.drawText(
                "REFACCIONES MD · DESGLOSE BGP/BGO · ${periodLabel.uppercase().take(18)}$pageTag",
                18f, 24f, paint(Color.parseColor("#38BDF8"), 11.2f, tfHead, true)
            )
            c.drawText(
                filterSummary.take(46),
                18f, 50f, paint(Color.WHITE, 15.5f, tfHead, true)
            )

            var y = 80f
            if (showKpis) {
                val gap = 6f
                val kW = (WIDE_W - 28f - gap * 4) / 5f
                val kpis = listOf(
                    Triple("BGP 2W", TextFormatters.money(sum2w), "#0B5ED7"),
                    Triple("BGP 3W", TextFormatters.money(sum3w), "#0096C7"),
                    Triple("ADVANCE", TextFormatters.money(sumAdv), "#6D28D9"),
                    Triple("BGO", TextFormatters.money(sumBgo), "#D97706"),
                    Triple("TOTAL", TextFormatters.money(sumTotal), "#15803D")
                )
                kpis.forEachIndexed { idx, (lbl, v, col) ->
                    val kx = 14f + idx * (kW + gap)
                    drawRoundedBox(c, kx, y, kW, 48f, 8f, Color.WHITE, Color.parseColor("#D8E2EE"))
                    c.drawText(lbl, kx + 7f, y + 16f, paint(Color.parseColor("#5A6E89"), 9f, tfBody, true))
                    c.drawText(v, kx + 7f, y + 36f, paint(Color.parseColor(col), 11.8f, tfHead, true))
                }
                y += 58f
            }

            drawRoundedBox(c, 14f, y, WIDE_W - 28f, 26f, 7f, Color.parseColor("#0B5ED7"))
            c.drawText("CLIENTE / SUCURSAL", 22f, y + 17f, paint(Color.WHITE, 9.8f, tfHead, true))
            c.drawText("BGP 2W", 300f, y + 17f, paint(Color.WHITE, 9.5f, tfHead, true, Paint.Align.RIGHT))
            c.drawText("BGP 3W", 374f, y + 17f, paint(Color.WHITE, 9.5f, tfHead, true, Paint.Align.RIGHT))
            c.drawText("ADVANCE", 448f, y + 17f, paint(Color.WHITE, 9.5f, tfHead, true, Paint.Align.RIGHT))
            c.drawText("BGO", 514f, y + 17f, paint(Color.WHITE, 9.5f, tfHead, true, Paint.Align.RIGHT))
            c.drawText("TOTAL", WIDE_W - 20f, y + 17f, paint(Color.WHITE, 9.5f, tfHead, true, Paint.Align.RIGHT))
            y += 32f

            for (r in chunk) {
                val bg = if (r.isBranchRow) Color.parseColor("#F8FAFC") else Color.WHITE
                drawRoundedBox(c, 14f, y, WIDE_W - 28f, rowH, 7f, bg, Color.parseColor("#D8E2EE"))
                val indent = if (r.isBranchRow) 32f else 22f
                c.drawText(
                    r.label.take(28),
                    indent, y + 15f, paint(Color.parseColor("#10223B"), if (r.isBranchRow) 10f else 11f, tfBody, !r.isBranchRow)
                )
                c.drawText(
                    "${r.subLabel.take(18)} · ${r.state.take(12)}",
                    indent, y + 29f, paint(Color.parseColor("#5A6E89"), 9f, tfBody, false)
                )
                val valPaint = paint(Color.parseColor("#10223B"), 9.5f, tfBody, false, Paint.Align.RIGHT)
                c.drawText(TextFormatters.money(r.bgp2w), 300f, y + 23f, valPaint)
                c.drawText(TextFormatters.money(r.bgp3w), 374f, y + 23f, valPaint)
                c.drawText(TextFormatters.money(r.advance), 448f, y + 23f, valPaint)
                c.drawText(TextFormatters.money(r.bgo), 514f, y + 23f, valPaint)
                c.drawText(
                    TextFormatters.money(r.total),
                    WIDE_W - 20f, y + 23f, paint(Color.parseColor("#0B5ED7"), 10.5f, tfHead, true, Paint.Align.RIGHT)
                )
                y += rowH + 4f
            }

            drawAuditFooter(c, WIDE_W, h, tfBody, userSignature)
            bmp
        }
    }

    fun renderClientesAnalytics(
        context: Context,
        sectionTitle: String,
        subtitle: String,
        rows: List<AnalyticsPngRow>,
        userSignature: String
    ): Bitmap {
        val (tfHead, tfBody) = loadTypefaces(context)
        val rowH = 54f
        val h = (86f + rows.size.coerceAtLeast(1) * rowH + 16f + AUDIT_FOOTER_H).coerceAtMost(7500f)
        val bmp = Bitmap.createBitmap((CARD_W * SCALE).toInt(), (h * SCALE).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(SCALE, SCALE)

        c.drawColor(Color.parseColor("#EEF2F7"))
        c.drawRect(0f, 0f, CARD_W, 72f, fillPaint(Color.parseColor("#091E3A")))
        c.drawText("REFACCIONES MD · ${subtitle.uppercase()}", 18f, 25f, paint(Color.parseColor("#38BDF8"), 11f, tfHead, true))
        c.drawText(sectionTitle.take(38), 18f, 51f, paint(Color.WHITE, 16.5f, tfHead, true))

        var y = 82f
        for (rw in rows) {
            if (rw.isGroupHeader) {
                drawRoundedBox(c, 14f, y + 4f, CARD_W - 28f, 36f, 8f, Color.parseColor("#0B5ED7"))
                c.drawText(rw.label.take(34), 24f, y + 26f, paint(Color.WHITE, 12.5f, tfHead, true))
                c.drawText(rw.rightVal, CARD_W - 24f, y + 26f, paint(Color.WHITE, 12.5f, tfHead, true, Paint.Align.RIGHT))
                y += 46f
                continue
            }
            drawRoundedBox(c, 14f, y, CARD_W - 28f, rowH - 6f, 10f, Color.WHITE, Color.parseColor("#D8E2EE"))
            c.drawText(rw.codeLine, 24f, y + 16f, paint(Color.parseColor("#0B5ED7"), 11f, Typeface.MONOSPACE, true))
            c.drawText(rw.nameLine.take(31), 24f, y + 31f, paint(Color.parseColor("#10223B"), 12f, tfBody, true))
            if (rw.subLine.isNotEmpty()) {
                c.drawText(rw.subLine.take(44), 24f, y + 44f, paint(Color.parseColor("#5A6E89"), 10.5f, tfBody, false))
            }
            c.drawText(rw.rightTop, CARD_W - 24f, y + 18f, paint(Color.parseColor("#0B5ED7"), 12.5f, tfHead, true, Paint.Align.RIGHT))
            if (rw.rightMid.isNotEmpty()) {
                c.drawText(rw.rightMid, CARD_W - 24f, y + 34f, paint(Color.parseColor("#16A34A"), 10.5f, tfBody, true, Paint.Align.RIGHT))
            }
            y += rowH
        }
        drawAuditFooter(c, CARD_W, h, tfBody, userSignature)
        return bmp
    }
}
