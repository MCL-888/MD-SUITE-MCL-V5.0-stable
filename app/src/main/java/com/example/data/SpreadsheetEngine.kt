package com.example.data

import android.util.Xml
import com.example.data.db.ClientEntity
import com.example.data.db.InventoryEntity
import com.example.data.db.ReceivableEntity
import com.example.data.db.SalesDesgloseEntity
import com.example.data.db.SalesEntity
import com.example.data.db.ShipmentEntity
import java.text.SimpleDateFormat
import java.util.Date
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ParsedWorkbook(
    val sheets: LinkedHashMap<String, List<List<String>>>
)

data class XlsxCell(
    val value: String,
    val isNumber: Boolean = false,
    val isHeader: Boolean = false,
    val isBold: Boolean = false
)

data class XlsxSheet(
    val name: String,
    val rows: List<List<XlsxCell>>
)

data class CobranzaParseResult(
    val rows: List<ReceivableEntity>,
    val detectedHeaders: List<String>
)

data class EnviosParseResult(
    val rows: List<ShipmentEntity>,
    val detectedHeaders: List<String>
)

data class VentasParseResult(
    val rows: List<SalesEntity>,
    val desgloseRows: List<SalesDesgloseEntity>,
    val periodLabel: String,
    val detectedHeaders: List<String>
)

object SpreadsheetEngine {

    private const val MAX_ZIP_ENTRIES = 128
    private const val MAX_TOTAL_UNCOMPRESSED_BYTES = 35L * 1024L * 1024L // 35 MB safety limit

    fun readSpreadsheet(inputStream: InputStream, fileName: String): ParsedWorkbook {
        val rawBytes = inputStream.readBytes()
        if (rawBytes.size >= 4 && rawBytes[0] == 0x50.toByte() && rawBytes[1] == 0x4B.toByte()) {
            return readXlsx(rawBytes)
        }
        return readCsvOrTsv(rawBytes, fileName)
    }

    private fun readXlsx(zipBytes: ByteArray): ParsedWorkbook {
        val entries = HashMap<String, ByteArray>()
        var totalBytes = 0L
        var entryCount = 0

        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                entryCount++
                if (entryCount > MAX_ZIP_ENTRIES) {
                    throw IllegalArgumentException("Archivo Excel demasiado complejo o inseguro.")
                }
                if (!entry.isDirectory) {
                    val normalizedName = entry.name.replace("\\", "/").trimStart('/')
                    if (
                        normalizedName == "xl/sharedStrings.xml" ||
                        normalizedName == "xl/workbook.xml" ||
                        normalizedName == "xl/_rels/workbook.xml.rels" ||
                        normalizedName.startsWith("xl/worksheets/sheet")
                    ) {
                        val baos = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var n: Int
                        while (zis.read(buf).also { n = it } != -1) {
                            totalBytes += n
                            if (totalBytes > MAX_TOTAL_UNCOMPRESSED_BYTES) {
                                throw IllegalArgumentException("Archivo Excel supera el límite seguro de memoria.")
                            }
                            baos.write(buf, 0, n)
                        }
                        entries[normalizedName] = baos.toByteArray()
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sharedStrings = entries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val rels = entries["xl/_rels/workbook.xml.rels"]?.let { parseWorkbookRels(it) } ?: emptyMap()
        val sheetDefs = entries["xl/workbook.xml"]?.let { parseWorkbookSheets(it, rels) } ?: emptyList()

        val result = LinkedHashMap<String, List<List<String>>>()
        if (sheetDefs.isNotEmpty()) {
            for ((sheetName, targetPath) in sheetDefs) {
                val sheetBytes = entries[targetPath] ?: continue
                result[sheetName] = parseWorksheet(sheetBytes, sharedStrings)
            }
        } else {
            entries.keys.filter { it.startsWith("xl/worksheets/sheet") }.sorted().forEachIndexed { idx, path ->
                val sheetBytes = entries[path] ?: return@forEachIndexed
                result["Hoja${idx + 1}"] = parseWorksheet(sheetBytes, sharedStrings)
            }
        }
        return ParsedWorkbook(result)
    }

    private fun newSafeParser(bytes: ByteArray): XmlPullParser {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        return parser
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val list = ArrayList<String>()
        val parser = newSafeParser(bytes)
        var event = parser.eventType
        var inSi = false
        val sb = StringBuilder()
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = localTag(parser.name)
                    if (tag == "si") {
                        inSi = true
                        sb.setLength(0)
                    } else if (inSi && tag == "t") {
                        sb.append(parser.nextText())
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (localTag(parser.name) == "si" && inSi) {
                        list.add(sb.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorkbookRels(bytes: ByteArray): Map<String, String> {
        val map = HashMap<String, String>()
        val parser = newSafeParser(bytes)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && localTag(parser.name) == "Relationship") {
                val id = parser.getAttributeValue(null, "Id")
                val target = parser.getAttributeValue(null, "Target")
                if (!id.isNullOrBlank() && !target.isNullOrBlank()) {
                    val clean = target.replace("\\", "/").trimStart('/')
                    map[id] = if (clean.startsWith("xl/")) clean else "xl/$clean"
                }
            }
            event = parser.next()
        }
        return map
    }

    private fun parseWorkbookSheets(bytes: ByteArray, rels: Map<String, String>): List<Pair<String, String>> {
        val list = ArrayList<Pair<String, String>>()
        val parser = newSafeParser(bytes)
        var event = parser.eventType
        var fallbackIndex = 1
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && localTag(parser.name) == "sheet") {
                val name = parser.getAttributeValue(null, "name") ?: "Hoja$fallbackIndex"
                val relId = parser.getAttributeValue(null, "r:id")
                    ?: parser.getAttributeValue(null, "id")
                val target = rels[relId] ?: "xl/worksheets/sheet$fallbackIndex.xml"
                list.add(name to target)
                fallbackIndex++
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorksheet(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = ArrayList<List<String>>()
        val parser = newSafeParser(bytes)
        var event = parser.eventType
        var currentRow = ArrayList<String>()
        var inRow = false
        var cellType = ""
        var cellColIdx = -1
        var nextSequentialCol = 0
        var cellValue = StringBuilder()

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localTag(parser.name)) {
                        "row" -> {
                            inRow = true
                            currentRow = ArrayList()
                            nextSequentialCol = 0
                        }
                        "c" -> if (inRow) {
                            cellType = parser.getAttributeValue(null, "t") ?: ""
                            val ref = parser.getAttributeValue(null, "r")
                            cellColIdx = if (!ref.isNullOrBlank()) columnRefToIndex(ref) else nextSequentialCol
                            cellValue.setLength(0)
                        }
                        "v", "t" -> if (inRow && cellColIdx >= 0) {
                            cellValue.append(parser.nextText())
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (localTag(parser.name)) {
                        "c" -> if (inRow && cellColIdx >= 0) {
                            val rawVal = cellValue.toString()
                            val resolved = when (cellType) {
                                "s" -> rawVal.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: ""
                                "b" -> if (rawVal == "1") "TRUE" else "FALSE"
                                else -> rawVal
                            }
                            while (currentRow.size <= cellColIdx) currentRow.add("")
                            currentRow[cellColIdx] = resolved
                            nextSequentialCol = cellColIdx + 1
                            cellColIdx = -1
                        }
                        "row" -> if (inRow) {
                            if (currentRow.any { it.isNotBlank() }) {
                                rows.add(currentRow)
                            }
                            inRow = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun localTag(name: String?): String {
        if (name == null) return ""
        val idx = name.indexOf(':')
        return if (idx >= 0) name.substring(idx + 1) else name
    }

    private fun columnRefToIndex(ref: String): Int {
        var idx = 0
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                idx = idx * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                idx = idx * 26 + (ch - 'a' + 1)
            } else {
                break
            }
        }
        return (idx - 1).coerceAtLeast(0)
    }

    private fun readCsvOrTsv(bytes: ByteArray, fileName: String): ParsedWorkbook {
        val text = String(bytes, StandardCharsets.UTF_8).removePrefix("\uFEFF")
        val firstLine = text.lineSequence().firstOrNull { it.isNotBlank() } ?: ""
        val delimiter = when {
            firstLine.count { it == '\t' } >= firstLine.count { it == ',' } && firstLine.contains('\t') -> '\t'
            firstLine.count { it == ';' } > firstLine.count { it == ',' } -> ';'
            else -> ','
        }
        val rows = parseDelimitedLines(text, delimiter)
        val map = LinkedHashMap<String, List<List<String>>>()
        map[fileName.substringBeforeLast('.').ifBlank { "Datos" }] = rows
        return ParsedWorkbook(map)
    }

    private fun parseDelimitedLines(text: String, delimiter: Char): List<List<String>> {
        val rows = ArrayList<List<String>>()
        val currentRow = ArrayList<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    delimiter -> {
                        currentRow.add(field.toString().trim())
                        field.setLength(0)
                    }
                    '\n' -> {
                        currentRow.add(field.toString().trim())
                        field.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) rows.add(ArrayList(currentRow))
                        currentRow.clear()
                    }
                    '\r' -> { /* skip */ }
                    else -> field.append(c)
                }
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString().trim())
            if (currentRow.any { it.isNotBlank() }) rows.add(ArrayList(currentRow))
        }
        return rows
    }

    // ==================== DOMAIN PARSERS (EXACT MOTODRIVE RULES) ====================

    private fun rowsToObjects(matrix: List<List<String>>, headerRowIdx: Int = 0): Pair<List<String>, List<Map<String, String>>> {
        if (matrix.size <= headerRowIdx) return emptyList<String>() to emptyList()
        val headers = matrix[headerRowIdx].map { it.trim() }
        val objects = ArrayList<Map<String, String>>(matrix.size - headerRowIdx - 1)
        for (i in (headerRowIdx + 1) until matrix.size) {
            val row = matrix[i]
            val map = LinkedHashMap<String, String>()
            headers.forEachIndexed { colIdx, h ->
                if (h.isNotEmpty()) {
                    map[h] = row.getOrNull(colIdx)?.trim() ?: ""
                }
            }
            // Also keep positional fallback keys
            row.forEachIndexed { colIdx, v -> map["__col_$colIdx"] = v.trim() }
            objects.add(map)
        }
        return headers.filter { it.isNotBlank() } to objects
    }

    private fun extractExtraCols(row: Map<String, String>, wantedCols: List<String>): String {
        if (wantedCols.isEmpty()) return ""
        val normEntries = row.entries
            .filter { !it.key.startsWith("__col_") }
            .map { TextFormatters.norm(it.key) to it.value.trim() }
        val extracted = LinkedHashMap<String, String>()
        for (w in wantedCols) {
            val nw = TextFormatters.norm(w)
            if (nw.isEmpty()) continue
            val match = normEntries.firstOrNull { it.first == nw }
                ?: normEntries.firstOrNull { it.first.contains(nw) }
            if (match != null && match.second.isNotEmpty() && !match.second.matches(Regex("^#(N/A|N/D)$", RegexOption.IGNORE_CASE))) {
                extracted[w] = match.second
            }
        }
        return TextFormatters.encodeExtraCols(extracted)
    }

    fun parseExistencias(workbook: ParsedWorkbook): List<InventoryEntity> {
        val matrix = workbook.sheets.values.firstOrNull() ?: return emptyList()
        val (_, objs) = rowsToObjects(matrix, 0)
        val map = LinkedHashMap<String, InventoryEntity>()
        for (r in objs) {
            val code = (r["Número de artículo"] ?: r["Numero de articulo"] ?: r["Codigo"] ?: r["CODIGO"] ?: r["__col_0"] ?: "").trim()
            val desc = (r["Descripción del artículo"] ?: r["Descripcion del articulo"] ?: r["Descripcion"] ?: r["__col_1"] ?: "").trim()
            val dispRaw = r["Disponible"] ?: r["__col_2"] ?: "0"
            val priceRaw = r["Precio de lista"] ?: r["__col_3"] ?: "0"
            if (code.isNotEmpty() && !code.equals("Número de artículo", ignoreCase = true)) {
                val disp = TextFormatters.numVal(dispRaw).toInt()
                val price = TextFormatters.numVal(priceRaw)
                map[code.uppercase(Locale.ROOT)] = InventoryEntity(
                    code = code.uppercase(Locale.ROOT),
                    description = desc,
                    available = disp,
                    listPrice = price,
                    normalizedSearch = TextFormatters.norm("$code $desc")
                )
            }
        }
        return map.values.toList()
    }

    fun parseCobranza(
        workbook: ParsedWorkbook,
        clientMap: Map<String, String>,
        extraCols: List<String>
    ): CobranzaParseResult {
        val sheetEntry = workbook.sheets.entries.firstOrNull { TextFormatters.norm(it.key).contains("partidas") }
            ?: workbook.sheets.entries.firstOrNull { TextFormatters.norm(it.key).contains("documentos") }
            ?: workbook.sheets.entries.firstOrNull()
            ?: return CobranzaParseResult(emptyList(), emptyList())

        val (headers, objs) = rowsToObjects(sheetEntry.value, 0)
        val rows = ArrayList<ReceivableEntity>()
        for (r in objs) {
            val docRaw = (r["Nº documento"] ?: r["N° documento"] ?: r["No documento"] ?: r["Documento"] ?: "").trim()
            if (docRaw.isEmpty() || docRaw.startsWith("subtotal", ignoreCase = true) || docRaw.startsWith("total general", ignoreCase = true)) continue

            val serie = (r["Series de documentos"] ?: r["Serie"] ?: "").trim().uppercase(Locale.ROOT)
            val cli = (r["Código de cliente"] ?: r["Codigo de cliente"] ?: "").trim().uppercase(Locale.ROOT)
            val nom = (r["Nombre del cliente"] ?: r["Nombre"] ?: "").trim()
            val imp = TextFormatters.numVal(r["Importe"] ?: "0")
            val fec = TextFormatters.excelDateToISO(r["Fecha de documento"] ?: r["Fecha de contabilización"] ?: r["Fecha de contabilizacion"])
            val fecVenc = TextFormatters.formatDisplayDateDMY(r["Fecha de vencimiento"] ?: r["Fecha de documento"] ?: r["Fecha de contabilización"])
            val ref = (r["Número de referencia de deudor"] ?: r["Numero de referencia de deudor"] ?: r["Referencia"] ?: r["Deudor"] ?: "").trim()
            val claseDoc = (r["Clase de documento"] ?: "Entregas").trim().ifEmpty { "Entregas" }
            val rawAsesor = (r["ASESOR"] ?: r["Asesor"] ?: "").trim()
            val asesor = if (clientMap.containsKey(cli)) "Alberto Macal" else if (rawAsesor.matches(Regex("^#(N/A|N/D)$", RegexOption.IGNORE_CASE))) "" else rawAsesor
            val rawProf = (r["PROFORMA"] ?: r["Proforma"] ?: "").trim()
            val proforma = if (rawProf.matches(Regex("^#(N/A|N/D)$", RegexOption.IGNORE_CASE))) "" else rawProf

            if (docRaw.isNotEmpty() && cli.isNotEmpty()) {
                rows.add(
                    ReceivableEntity(
                        serie = serie,
                        docNumber = docRaw,
                        clientCode = cli,
                        clientName = nom,
                        amount = imp,
                        docDate = fec,
                        dueDate = fecVenc,
                        reference = ref,
                        docClass = claseDoc,
                        advisor = asesor,
                        proforma = proforma,
                        extraCols = extractExtraCols(r, extraCols)
                    )
                )
            }
        }
        return CobranzaParseResult(rows, headers.take(25))
    }

    fun parseEnvios(
        workbook: ParsedWorkbook,
        clientMap: Map<String, String>,
        extraCols: List<String>
    ): EnviosParseResult {
        val rows = ArrayList<ShipmentEntity>()
        val detectedHeaders = LinkedHashSet<String>()

        workbook.sheets["ESTRELLA"]?.let { sheet ->
            val (hdrs, objs) = rowsToObjects(sheet, headerRowIdx = 1)
            detectedHeaders.addAll(hdrs)
            for (r in objs) {
                val cli = (r["CODIGO DE CLIENTE "] ?: r["CODIGO DE CLIENTE"] ?: "").trim().uppercase(Locale.ROOT)
                if (clientMap.containsKey(cli)) {
                    val guia = (r["Guía"] ?: r["Guia"] ?: "").trim()
                    if (guia.isEmpty()) continue
                    val fec = TextFormatters.excelDateToISO(r["F. Documentación"] ?: r["F. Documentacion"])
                    val ref = "${r["Referencia 1"] ?: ""} ${r["Referencia 2"] ?: ""}".trim()
                    val estTxt = (r["Estatus"] ?: "PENDIENTE").trim().ifEmpty { "PENDIENTE" }
                    val cajasRaw = r["Número de cajas"] ?: r["Numero de cajas"] ?: r["Cajas"] ?: r["Bultos"] ?: r["Piezas"] ?: ""
                    val cajas = cajasRaw.takeIf { it.isNotBlank() }?.let { (TextFormatters.numVal(it).toInt().takeIf { n -> n > 0 } ?: 1).toString() } ?: "1"
                    val dest = (r["Destinatario"] ?: "").trim()
                    rows.add(
                        ShipmentEntity(
                            carrier = "ESTRELLA",
                            guide = guia,
                            tracking = guia,
                            shipDate = fec,
                            clientCode = cli,
                            clientName = clientMap[cli] ?: "",
                            reference = ref,
                            status = estTxt,
                            boxes = cajas,
                            recipient = dest,
                            extraCols = extractExtraCols(r, extraCols)
                        )
                    )
                }
            }
        }

        workbook.sheets["ETAFETA"]?.let { matrix ->
            for (i in 1 until matrix.size) {
                val r = matrix[i]
                val col33 = r.getOrNull(33)?.trim()?.uppercase(Locale.ROOT) ?: ""
                val col9 = r.getOrNull(9)?.trim()?.uppercase(Locale.ROOT) ?: ""
                val is2026 = col33.matches(Regex("^C\\d+.*"))
                val cli = if (is2026) col33 else col9
                if (cli.isEmpty() || !clientMap.containsKey(cli)) continue
                val guia = r.getOrNull(2)?.trim() ?: ""
                if (guia.isEmpty()) continue
                val rast = if (is2026) (r.getOrNull(3)?.trim()?.ifEmpty { guia } ?: guia) else guia
                val fec = TextFormatters.excelDateToISO(if (is2026) r.getOrNull(31) else r.getOrNull(3))
                val ref = if (is2026) (r.getOrNull(4)?.trim() ?: "") else ""
                val destCorto = if (is2026) (r.getOrNull(9)?.trim() ?: "") else (r.getOrNull(4)?.trim() ?: "")
                val destLargo = if (is2026) (r.getOrNull(10)?.trim() ?: "") else ""
                val dest = if (destCorto.isNotEmpty() && destLargo.isNotEmpty() && destCorto != destLargo) {
                    "$destCorto ($destLargo)"
                } else {
                    destCorto.ifEmpty { destLargo }
                }
                rows.add(
                    ShipmentEntity(
                        carrier = "ESTAFETA",
                        guide = guia,
                        tracking = rast,
                        shipDate = fec,
                        clientCode = cli,
                        clientName = clientMap[cli] ?: "",
                        reference = ref,
                        status = "DOCUMENTADO",
                        boxes = "1",
                        recipient = dest
                    )
                )
            }
        }

        workbook.sheets["PAQUETE EXPRESS"]?.let { sheet ->
            val (hdrs, objs) = rowsToObjects(sheet, headerRowIdx = 0)
            detectedHeaders.addAll(hdrs)
            for (r in objs) {
                val cli = (r["ID CLIENTE"] ?: "").trim().uppercase(Locale.ROOT)
                if (clientMap.containsKey(cli)) {
                    val guia = (r["Guía"] ?: r["Guia"] ?: "").trim()
                    if (guia.isEmpty()) continue
                    val rast = (r["Rastreo"] ?: guia).trim().ifEmpty { guia }
                    val fec = TextFormatters.excelDateToISO(r["Fecha emisión"] ?: r["Fecha emision"])
                    val ref = (r["Referencia"] ?: "").trim()
                    val estTxt = (r["Entregada"] ?: "").trim().ifEmpty { "EN RUTA" }
                    val cajasRaw = r["Número de cajas"] ?: r["Numero de cajas"] ?: ""
                    val cajas = cajasRaw.takeIf { it.isNotBlank() }?.let { TextFormatters.numVal(it).toInt().takeIf { n -> n > 0 }?.toString() } ?: ""
                    val dest = (r["Cliente destino"] ?: "").trim()
                    rows.add(
                        ShipmentEntity(
                            carrier = "PAQUETE EXPRESS",
                            guide = guia,
                            tracking = rast,
                            shipDate = fec,
                            clientCode = cli,
                            clientName = clientMap[cli] ?: "",
                            reference = ref,
                            status = estTxt,
                            boxes = cajas,
                            recipient = dest,
                            extraCols = extractExtraCols(r, extraCols)
                        )
                    )
                }
            }
        }

        return EnviosParseResult(rows, detectedHeaders.take(25))
    }

    fun detectPeriodFromMatrixOrFilename(matrix: List<List<String>>, fileName: String): String {
        val monthsRe = Regex(
            "\\b(enero|febrero|marzo|abril|mayo|junio|julio|agosto|septiembre|setiembre|octubre|noviembre|diciembre)\\b(?:\\s+(?:de\\s+)?20\\d\\d)?",
            RegexOption.IGNORE_CASE
        )
        val isoYmRe = Regex("\\b(20\\d\\d[-/]\\d{2})\\b")
        val fnYmRe = Regex("\\b(20\\d\\d[-_]?\\d{2})\\b")
        for (i in 0 until minOf(4, matrix.size)) {
            for (cell in matrix[i]) {
                val s = cell.trim()
                if (s.isEmpty()) continue
                monthsRe.find(s)?.let { return it.value }
                isoYmRe.find(s)?.let { return it.groupValues[1] }
            }
        }
        monthsRe.find(fileName)?.let { return it.value }
        fnYmRe.find(fileName)?.let { return it.groupValues[1] }
        return SimpleDateFormat("MMMM 'de' yyyy", Locale("es", "MX")).format(Date())
    }

    fun buildDesgloseFromFallback(
        salesRows: List<SalesEntity>,
        clients: List<ClientEntity>
    ): List<SalesDesgloseEntity> {
        val clientMetaMap = clients.associateBy { it.code.uppercase(Locale.ROOT) }
        return salesRows.map { r ->
            val cm = clientMetaMap[r.clientCode.uppercase(Locale.ROOT)]
            SalesDesgloseEntity(
                clientCode = r.clientCode,
                clientName = r.clientName,
                branch = r.branch,
                state = cm?.state?.ifBlank { "SIN ESTADO" } ?: "SIN ESTADO",
                bgp2w = r.rRef,
                bgp3w = r.rMan,
                advance = r.rDes,
                bgo = r.rLub
            )
        }
    }

    private fun parseDesgloseFromWorkbook(
        workbook: ParsedWorkbook,
        clients: List<ClientEntity>,
        clientMap: Map<String, String>,
        fallbackRows: List<SalesEntity>
    ): List<SalesDesgloseEntity> {
        val clientMetaMap = clients.associateBy { it.code.uppercase(Locale.ROOT) }
        val desgEntry = workbook.sheets.entries.firstOrNull {
            TextFormatters.norm(it.key).contains("desglose")
        }
        val parsed = ArrayList<SalesDesgloseEntity>()
        if (desgEntry != null) {
            val matrix = desgEntry.value
            var hdrIdx = matrix.indexOfFirst { row ->
                row.any { c ->
                    val nc = TextFormatters.norm(c)
                    nc.contains("bgp 2w") || nc.contains("bgp2w") || nc.contains("bgp 3w") || nc.contains("bgp3w") || nc == "advance" || nc == "bgo"
                }
            }
            if (hdrIdx == -1) hdrIdx = 0
            val hdrRow = matrix.getOrNull(hdrIdx)?.map { TextFormatters.norm(it) } ?: emptyList()
            fun findCol(pats: List<String>, defIdx: Int): Int {
                val idx = hdrRow.indexOfFirst { h -> pats.any { p -> h.contains(p) } }
                return if (idx != -1) idx else defIdx
            }
            val cIdx = findCol(listOf("client", "codigo", "cod"), 0)
            val nIdx = findCol(listOf("nombre", "cliente"), 1)
            val sIdx = findCol(listOf("sucursal", "tienda", "agencia"), 2)
            val i2w = findCol(listOf("bgp 2w", "bgp2w", "2w"), 3)
            val i3w = findCol(listOf("bgp 3w", "bgp3w", "3w"), 4)
            val iAdv = findCol(listOf("advance"), 5)
            val iBgo = findCol(listOf("bgo"), 6)

            for (i in (hdrIdx + 1) until matrix.size) {
                val r = matrix[i]
                val cli = r.getOrNull(cIdx)?.trim()?.uppercase(Locale.ROOT) ?: ""
                if (cli.isEmpty() || !clientMap.containsKey(cli)) continue
                val cm = clientMetaMap[cli]
                parsed.add(
                    SalesDesgloseEntity(
                        clientCode = cli,
                        clientName = clientMap[cli] ?: (r.getOrNull(nIdx)?.trim() ?: ""),
                        branch = (r.getOrNull(sIdx)?.trim() ?: "").ifEmpty { "PRINCIPAL" },
                        state = cm?.state?.ifBlank { "SIN ESTADO" } ?: "SIN ESTADO",
                        bgp2w = TextFormatters.numVal(r.getOrNull(i2w)),
                        bgp3w = TextFormatters.numVal(r.getOrNull(i3w)),
                        advance = TextFormatters.numVal(r.getOrNull(iAdv)),
                        bgo = TextFormatters.numVal(r.getOrNull(iBgo))
                    )
                )
            }
        }
        return if (parsed.isNotEmpty()) parsed else buildDesgloseFromFallback(fallbackRows, clients)
    }

    fun parseVentas(
        workbook: ParsedWorkbook,
        fileName: String,
        clients: List<ClientEntity>,
        clientMap: Map<String, String>,
        extraCols: List<String>
    ): VentasParseResult {
        val sheetEntry = workbook.sheets.entries.firstOrNull {
            val nk = TextFormatters.norm(it.key)
            nk == "dep" || nk.contains("dep")
        } ?: workbook.sheets.entries.firstOrNull()
            ?: return VentasParseResult(emptyList(), emptyList(), detectPeriodFromMatrixOrFilename(emptyList(), fileName), emptyList())

        val matrix = sheetEntry.value
        val periodDetected = detectPeriodFromMatrixOrFilename(matrix, fileName)
        var hdrIdx = matrix.indexOfFirst { row ->
            row.any { it.trim().equals("CLIENT_#", ignoreCase = true) }
        }
        if (hdrIdx == -1) hdrIdx = 2.coerceAtMost((matrix.size - 1).coerceAtLeast(0))
        val hdrRow = matrix.getOrNull(hdrIdx) ?: emptyList()
        var totalFactColIdx = hdrRow.indexOfFirst { it.trim().equals("TOTAL FACT", ignoreCase = true) }
        if (totalFactColIdx == -1) totalFactColIdx = 23

        val detectedHeaders = hdrRow.map { it.trim() }.filter { it.isNotEmpty() }.take(30)

        fun buildRow(r: List<String>, useMapFilter: Boolean): SalesEntity? {
            val cli = r.getOrNull(0)?.trim()?.uppercase(Locale.ROOT) ?: ""
            if (cli.isEmpty()) return null
            if (useMapFilter && !clientMap.containsKey(cli)) return null
            if (!useMapFilter && !cli.matches(Regex("^C\\d+.*"))) return null

            val objMap = LinkedHashMap<String, String>()
            hdrRow.forEachIndexed { idx, h ->
                if (h.isNotBlank()) objMap[h.trim()] = r.getOrNull(idx)?.trim() ?: ""
            }
            return SalesEntity(
                clientCode = cli,
                clientName = clientMap[cli] ?: (r.getOrNull(1)?.trim() ?: ""),
                branch = (r.getOrNull(2)?.trim() ?: "").ifEmpty { "PRINCIPAL" },
                oRef = TextFormatters.numVal(r.getOrNull(9)),
                oMan = TextFormatters.numVal(r.getOrNull(10)),
                oDes = TextFormatters.numVal(r.getOrNull(11)),
                oLub = TextFormatters.numVal(r.getOrNull(12)),
                oTot = TextFormatters.numVal(r.getOrNull(13)),
                rRef = TextFormatters.numVal(r.getOrNull(15)),
                rMan = TextFormatters.numVal(r.getOrNull(17)),
                rDes = TextFormatters.numVal(r.getOrNull(19)),
                rLub = TextFormatters.numVal(r.getOrNull(21)),
                rTot = TextFormatters.numVal(r.getOrNull(totalFactColIdx)),
                pIng = TextFormatters.numVal(r.getOrNull(25)),
                pPrep = TextFormatters.numVal(r.getOrNull(26)),
                pNoPag = TextFormatters.numVal(r.getOrNull(27)),
                extraCols = extractExtraCols(objMap, extraCols)
            )
        }

        val rows = ArrayList<SalesEntity>()
        for (i in (hdrIdx + 1) until matrix.size) {
            buildRow(matrix[i], useMapFilter = true)?.let { rows.add(it) }
        }
        if (rows.isEmpty()) {
            for (i in (hdrIdx + 1) until matrix.size) {
                buildRow(matrix[i], useMapFilter = false)?.let { rows.add(it) }
            }
        }
        val desglose = parseDesgloseFromWorkbook(workbook, clients, clientMap, rows)
        return VentasParseResult(rows, desglose, periodDetected, detectedHeaders)
    }

    fun appendAuditRows(rows: MutableList<List<XlsxCell>>, colCount: Int, userSignature: String) {
        val cols = colCount.coerceAtLeast(1)
        rows.add(List(cols) { XlsxCell("") })
        val stamp = "Generado: ${TextFormatters.nowDisplayStamp()} · Usuario: $userSignature"
        val auditRow = MutableList(cols) { XlsxCell("") }
        auditRow[0] = XlsxCell(stamp, isBold = true)
        rows.add(auditRow)
    }

    // ==================== PURE-KOTLIN OPENXML .XLSX WRITER ====================

    fun writeXlsxBytes(sheets: List<XlsxSheet>): ByteArray {
        val safeSheets = if (sheets.isEmpty()) {
            listOf(XlsxSheet("Datos", emptyList()))
        } else {
            sheets.mapIndexed { idx, s ->
                s.copy(name = TextFormatters.sanitizeSheetTabName(s.name.ifBlank { "Hoja${idx + 1}" }))
            }
        }

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            putZipString(zos, "[Content_Types].xml", buildContentTypesXml(safeSheets.size))
            putZipString(zos, "_rels/.rels", buildRootRelsXml())
            putZipString(zos, "xl/workbook.xml", buildWorkbookXml(safeSheets))
            putZipString(zos, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(safeSheets.size))
            putZipString(zos, "xl/styles.xml", buildStylesXml())
            safeSheets.forEachIndexed { idx, sheet ->
                putZipString(zos, "xl/worksheets/sheet${idx + 1}.xml", buildWorksheetXml(sheet))
            }
        }
        return baos.toByteArray()
    }

    private fun putZipString(zos: ZipOutputStream, name: String, content: String) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(content.toByteArray(StandardCharsets.UTF_8))
        zos.closeEntry()
    }

    private fun xmlEscape(s: String): String {
        val sb = StringBuilder(s.length + 16)
        for (ch in s) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\n' || ch == '\r' || ch == '\t') sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun colIndexToLetters(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, ('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    private fun buildContentTypesXml(sheetCount: Int): String {
        val sheetOverrides = (1..sheetCount).joinToString("") { i ->
            """<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  $sheetOverrides
</Types>"""
    }

    private fun buildRootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun buildWorkbookXml(sheets: List<XlsxSheet>): String {
        val sheetTags = sheets.mapIndexed { idx, s ->
            """<sheet name="${xmlEscape(s.name)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>"""
        }.joinToString("")
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>$sheetTags</sheets>
</workbook>"""
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String {
        val sheetRels = (1..sheetCount).joinToString("") { i ->
            """<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  $sheetRels
  <Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
    }

    private fun buildStylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="3">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF10223B"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF091E3A"/><bgColor indexed="64"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE2E8F0"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="3">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""

    private fun buildWorksheetXml(sheet: XlsxSheet): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        sheet.rows.forEachIndexed { rIdx, row ->
            val rowNum = rIdx + 1
            sb.append("""<row r="$rowNum">""")
            row.forEachIndexed { cIdx, cell ->
                val ref = "${colIndexToLetters(cIdx)}$rowNum"
                val styleAttr = when {
                    cell.isHeader -> """ s="1""""
                    cell.isBold -> """ s="2""""
                    else -> ""
                }
                if (cell.isNumber && cell.value.toDoubleOrNull() != null) {
                    sb.append("""<c r="$ref"$styleAttr><v>${cell.value}</v></c>""")
                } else {
                    val safeText = TextFormatters.sanitizeFormulaCell(cell.value)
                    sb.append("""<c r="$ref" t="inlineStr"$styleAttr><is><t>${xmlEscape(safeText)}</t></is></c>""")
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }
}
