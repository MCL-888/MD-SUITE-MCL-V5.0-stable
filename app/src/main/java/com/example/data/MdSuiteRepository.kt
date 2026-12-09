package com.example.data

import com.example.data.db.AppMetadataEntity
import com.example.data.db.ClientEntity
import com.example.data.db.InventoryEntity
import com.example.data.db.MdSuiteDao
import com.example.data.db.ReceivableEntity
import com.example.data.db.SalesDesgloseEntity
import com.example.data.db.SalesEntity
import com.example.data.db.ShipmentEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.util.Locale

object MetaKeys {
    const val SEEDED = "seeded_v4"
    const val EX_META = "ex_meta"
    const val EX_ACT_STAMP = "ex_act_stamp"
    const val COB_META = "cob_meta"
    const val ENV_META = "env_meta"
    const val VEN_META = "ven_meta"
    const val VEN_PERIOD_LABEL = "ven_period_label"
    const val EX_HUB = "ex_hub"
    const val COB_HUB = "cob_hub"
    const val ENV_HUB = "env_hub"
    const val VEN_HUB = "ven_hub"
    const val CLI_UPDATED = "cli_updated"
    const val CLI_LAST_ADDED = "cli_last_added"
    const val EXTRA_COLS_COB = "extra_cols_cob"
    const val EXTRA_COLS_ENV = "extra_cols_env"
    const val EXTRA_COLS_VEN = "extra_cols_ven"
    const val DETECTED_HDRS_COB = "detected_hdrs_cob"
    const val DETECTED_HDRS_ENV = "detected_hdrs_env"
    const val DETECTED_HDRS_VEN = "detected_hdrs_ven"
    const val AUTH_PROFILE_JSON = "auth_profile_v5"
    const val MDUS_SEQ = "mdus_seq_v5"
    const val THEME_MODE = "theme_mode_v5"
}

class MdSuiteRepository(private val dao: MdSuiteDao) {

    val clientsFlow: Flow<List<ClientEntity>> = dao.observeClients()
    val inventoryFlow: Flow<List<InventoryEntity>> = dao.observeInventory()
    val receivablesFlow: Flow<List<ReceivableEntity>> = dao.observeReceivables()
    val shipmentsFlow: Flow<List<ShipmentEntity>> = dao.observeShipments()
    val salesFlow: Flow<List<SalesEntity>> = dao.observeSales()
    val salesDesgloseFlow: Flow<List<SalesDesgloseEntity>> = dao.observeSalesDesglose()
    val metadataFlow: Flow<Map<String, String>> = dao.observeMetadata().map { list ->
        list.associate { it.key to it.value }
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.getMetaValue(MetaKeys.SEEDED) == "1") {
            // Ensure V5 desglose fallback is seeded if upgrading from V4
            if (dao.getMetaValue(MetaKeys.VEN_PERIOD_LABEL).isNullOrBlank()) {
                val fallback = SpreadsheetEngine.buildDesgloseFromFallback(
                    DefaultSeedData.sampleSales,
                    DefaultSeedData.defaultClients
                )
                dao.replaceSalesDesglose(fallback)
                dao.putMeta(AppMetadataEntity(MetaKeys.VEN_PERIOD_LABEL, "Muestra / Base"))
            }
            return@withContext
        }
        val initialDesglose = SpreadsheetEngine.buildDesgloseFromFallback(
            DefaultSeedData.sampleSales,
            DefaultSeedData.defaultClients
        )
        dao.replaceClients(DefaultSeedData.defaultClients)
        dao.replaceInventory(DefaultSeedData.sampleInventory)
        dao.replaceReceivables(DefaultSeedData.sampleReceivables)
        dao.replaceShipments(DefaultSeedData.sampleShipments)
        dao.replaceSales(DefaultSeedData.sampleSales)
        dao.replaceSalesDesglose(initialDesglose)
        dao.putMetaAll(
            listOf(
                AppMetadataEntity(MetaKeys.SEEDED, "1"),
                AppMetadataEntity(MetaKeys.EX_META, "Muestra (12 cód.) · Sube tu .xlsx cada 2 días"),
                AppMetadataEntity(MetaKeys.EX_ACT_STAMP, ""),
                AppMetadataEntity(MetaKeys.COB_META, "Muestra cargada · Sube tu Excel diario"),
                AppMetadataEntity(MetaKeys.ENV_META, "Muestra cargada · Sube reporte diario (último semestre)"),
                AppMetadataEntity(MetaKeys.VEN_META, "Muestra cargada · Sube Avance Diario .xlsx"),
                AppMetadataEntity(MetaKeys.VEN_PERIOD_LABEL, "Muestra / Base"),
                AppMetadataEntity(MetaKeys.EX_HUB, "Muestra inicial (12 códigos)"),
                AppMetadataEntity(MetaKeys.COB_HUB, "Muestra inicial (4 documentos)"),
                AppMetadataEntity(MetaKeys.ENV_HUB, "Muestra inicial (4 guías)"),
                AppMetadataEntity(MetaKeys.VEN_HUB, "Muestra inicial (84 sucursales)"),
                AppMetadataEntity(MetaKeys.CLI_UPDATED, "Precargada (63 clientes)"),
                AppMetadataEntity(MetaKeys.CLI_LAST_ADDED, "—"),
                AppMetadataEntity(MetaKeys.EXTRA_COLS_COB, "Sucursal"),
                AppMetadataEntity(MetaKeys.EXTRA_COLS_ENV, "Sucursal"),
                AppMetadataEntity(MetaKeys.EXTRA_COLS_VEN, "Sucursal")
            )
        )
    }

    suspend fun loadDemoSampleDataset() = withContext(Dispatchers.IO) {
        val sortedClients = DefaultSeedData.defaultClients.sortedBy { it.code }
        val demoDesglose = SpreadsheetEngine.buildDesgloseFromFallback(
            DefaultSeedData.sampleSales,
            sortedClients
        )
        dao.replaceClients(sortedClients)
        dao.replaceInventory(DefaultSeedData.sampleInventory)
        dao.replaceReceivables(DefaultSeedData.sampleReceivables)
        dao.replaceShipments(DefaultSeedData.sampleShipments)
        dao.replaceSales(DefaultSeedData.sampleSales)
        dao.replaceSalesDesglose(demoDesglose)
        dao.putMetaAll(
            listOf(
                AppMetadataEntity(MetaKeys.EX_META, "Modo Demo · Catálogo de muestra"),
                AppMetadataEntity(MetaKeys.COB_META, "Modo Demo · Cobranza de muestra"),
                AppMetadataEntity(MetaKeys.ENV_META, "Modo Demo · Envíos de muestra"),
                AppMetadataEntity(MetaKeys.VEN_META, "Modo Demo · Ventas de muestra"),
                AppMetadataEntity(MetaKeys.VEN_PERIOD_LABEL, "Demo (Muestra)"),
                AppMetadataEntity(MetaKeys.EX_HUB, "Modo Demo · 12 códigos"),
                AppMetadataEntity(MetaKeys.COB_HUB, "Modo Demo · 4 documentos"),
                AppMetadataEntity(MetaKeys.ENV_HUB, "Modo Demo · 4 guías"),
                AppMetadataEntity(MetaKeys.VEN_HUB, "Modo Demo · 84 sucursales")
            )
        )
    }

    // ==================== AUTH & ACTIVATION ====================

    suspend fun getAuthProfile(): AuthProfile = withContext(Dispatchers.IO) {
        AuthSecurityManager.deserializeProfile(dao.getMetaValue(MetaKeys.AUTH_PROFILE_JSON))
    }

    suspend fun saveAuthProfile(profile: AuthProfile) = withContext(Dispatchers.IO) {
        dao.putMeta(AppMetadataEntity(MetaKeys.AUTH_PROFILE_JSON, AuthSecurityManager.serializeProfile(profile)))
    }

    suspend fun getNextMdusConsecutive(currentUsername: String? = null): String = withContext(Dispatchers.IO) {
        var seq = dao.getMetaValue(MetaKeys.MDUS_SEQ)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val existingNum = AuthSecurityManager.extractMdusNumber(currentUsername)
        if (existingNum != null && existingNum >= seq) {
            seq = existingNum + 1
        }
        AuthSecurityManager.formatMdusCode(seq)
    }

    suspend fun advanceMdusConsecutiveAfterIssue(codeStr: String) = withContext(Dispatchers.IO) {
        val issuedNum = AuthSecurityManager.extractMdusNumber(codeStr) ?: return@withContext
        val cur = dao.getMetaValue(MetaKeys.MDUS_SEQ)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val next = maxOf(cur, issuedNum + 1)
        dao.putMeta(AppMetadataEntity(MetaKeys.MDUS_SEQ, next.toString()))
    }

    suspend fun getThemeMode(): String = withContext(Dispatchers.IO) {
        dao.getMetaValue(MetaKeys.THEME_MODE) ?: "AUTO"
    }

    suspend fun saveThemeMode(mode: String) = withContext(Dispatchers.IO) {
        dao.putMeta(AppMetadataEntity(MetaKeys.THEME_MODE, mode))
    }

    // ==================== REPORT IMPORTS ====================

    suspend fun importExistencias(inputStream: InputStream, fileName: String): Int = withContext(Dispatchers.IO) {
        val wb = SpreadsheetEngine.readSpreadsheet(inputStream, fileName)
        val rows = SpreadsheetEngine.parseExistencias(wb)
        dao.replaceInventory(rows)
        val stamp = TextFormatters.nowDisplayStamp()
        val meta = "$fileName · ${rows.size} cód. · Act. $stamp"
        dao.putMetaAll(
            listOf(
                AppMetadataEntity(MetaKeys.EX_META, meta),
                AppMetadataEntity(MetaKeys.EX_ACT_STAMP, stamp),
                AppMetadataEntity(MetaKeys.EX_HUB, "Cargado · $fileName (${rows.size} cód.) · $stamp")
            )
        )
        rows.size
    }

    suspend fun importCobranza(
        inputStream: InputStream,
        fileName: String,
        clientMap: Map<String, String>,
        extraCols: List<String>
    ): Int = withContext(Dispatchers.IO) {
        val wb = SpreadsheetEngine.readSpreadsheet(inputStream, fileName)
        val parsed = SpreadsheetEngine.parseCobranza(wb, clientMap, extraCols)
        dao.replaceReceivables(parsed.rows)
        val stamp = TextFormatters.nowDisplayStamp()
        val meta = "$fileName · ${parsed.rows.size} docs · Act. $stamp"
        dao.putMetaAll(
            listOf(
                AppMetadataEntity(MetaKeys.COB_META, meta),
                AppMetadataEntity(MetaKeys.COB_HUB, "Cargado · $fileName (${parsed.rows.size} docs) · $stamp"),
                AppMetadataEntity(MetaKeys.DETECTED_HDRS_COB, parsed.detectedHeaders.joinToString("\u001E"))
            )
        )
        parsed.rows.size
    }

    suspend fun importEnvios(
        inputStream: InputStream,
        fileName: String,
        clientMap: Map<String, String>,
        extraCols: List<String>
    ): Int = withContext(Dispatchers.IO) {
        val wb = SpreadsheetEngine.readSpreadsheet(inputStream, fileName)
        val parsed = SpreadsheetEngine.parseEnvios(wb, clientMap, extraCols)
        dao.replaceShipments(parsed.rows)
        val stamp = TextFormatters.nowDisplayStamp()
        val meta = "$fileName · ${parsed.rows.size} guías · Act. $stamp"
        dao.putMetaAll(
            listOf(
                AppMetadataEntity(MetaKeys.ENV_META, meta),
                AppMetadataEntity(MetaKeys.ENV_HUB, "Cargado · $fileName (${parsed.rows.size} guías) · $stamp"),
                AppMetadataEntity(MetaKeys.DETECTED_HDRS_ENV, parsed.detectedHeaders.joinToString("\u001E"))
            )
        )
        parsed.rows.size
    }

    suspend fun importVentas(
        inputStream: InputStream,
        fileName: String,
        clients: List<ClientEntity>,
        clientMap: Map<String, String>,
        extraCols: List<String>
    ): Int = withContext(Dispatchers.IO) {
        val wb = SpreadsheetEngine.readSpreadsheet(inputStream, fileName)
        val parsed = SpreadsheetEngine.parseVentas(wb, fileName, clients, clientMap, extraCols)
        dao.replaceSales(parsed.rows)
        dao.replaceSalesDesglose(parsed.desgloseRows)
        val stamp = TextFormatters.nowDisplayStamp()
        val meta = "$fileName · ${parsed.rows.size} suc. · ${parsed.periodLabel} · Act. $stamp"
        dao.putMetaAll(
            listOf(
                AppMetadataEntity(MetaKeys.VEN_META, meta),
                AppMetadataEntity(MetaKeys.VEN_PERIOD_LABEL, parsed.periodLabel),
                AppMetadataEntity(MetaKeys.VEN_HUB, "Cargado · $fileName (${parsed.rows.size} suc.) · $stamp"),
                AppMetadataEntity(MetaKeys.DETECTED_HDRS_VEN, parsed.detectedHeaders.joinToString("\u001E"))
            )
        )
        parsed.rows.size
    }

    suspend fun purgeAllReports() = withContext(Dispatchers.IO) {
        dao.purgeReportsOnly()
        dao.putMetaAll(
            listOf(
                AppMetadataEntity(MetaKeys.EX_META, "Sin catálogo cargado · Depurado"),
                AppMetadataEntity(MetaKeys.EX_ACT_STAMP, ""),
                AppMetadataEntity(MetaKeys.COB_META, "Sin reporte cargado · Depurado"),
                AppMetadataEntity(MetaKeys.ENV_META, "Sin reporte cargado · Depurado"),
                AppMetadataEntity(MetaKeys.VEN_META, "Sin reporte cargado · Depurado"),
                AppMetadataEntity(MetaKeys.VEN_PERIOD_LABEL, "Sin período"),
                AppMetadataEntity(MetaKeys.EX_HUB, "Depurado · Sin información cargada"),
                AppMetadataEntity(MetaKeys.COB_HUB, "Depurado · Sin información cargada"),
                AppMetadataEntity(MetaKeys.ENV_HUB, "Depurado · Sin información cargada"),
                AppMetadataEntity(MetaKeys.VEN_HUB, "Depurado · Sin información cargada")
            )
        )
    }

    suspend fun saveExtraCols(cob: String, env: String, ven: String) = withContext(Dispatchers.IO) {
        dao.putMetaAll(
            listOf(
                AppMetadataEntity(MetaKeys.EXTRA_COLS_COB, cob.ifBlank { "Sucursal" }),
                AppMetadataEntity(MetaKeys.EXTRA_COLS_ENV, env.ifBlank { "Sucursal" }),
                AppMetadataEntity(MetaKeys.EXTRA_COLS_VEN, ven.ifBlank { "Sucursal" })
            )
        )
    }

    suspend fun appendClientWithOptionalName(
        rawCode: String,
        rawName: String,
        existingClients: List<ClientEntity>
    ): Result<Pair<ClientEntity, Boolean>> = withContext(Dispatchers.IO) {
        val code = TextFormatters.normalizeClientCode(rawCode)
        if (code.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Escribe un número o código de cliente"))
        val cleanName = rawName.trim()
        val existing = existingClients.firstOrNull { it.code.equals(code, ignoreCase = true) }
        val stamp = TextFormatters.nowDisplayStamp()
        if (existing != null) {
            if (cleanName.isNotEmpty() && !cleanName.equals(existing.name, ignoreCase = false)) {
                val updated = existing.copy(name = cleanName)
                dao.insertClient(updated)
                dao.putMetaAll(
                    listOf(
                        AppMetadataEntity(MetaKeys.CLI_UPDATED, stamp),
                        AppMetadataEntity(MetaKeys.CLI_LAST_ADDED, "${updated.code} - ${updated.name}")
                    )
                )
                return@withContext Result.success(updated to true)
            }
            return@withContext Result.failure(IllegalStateException("El cliente $code ya está en tu listado"))
        }
        val def = DefaultSeedData.defaultClientMap[code]
        val finalName = cleanName.ifEmpty { def?.name ?: "CLIENTE $code" }
        val newClient = ClientEntity(
            code = code,
            name = finalName,
            clientType = def?.clientType ?: "DEALER",
            state = def?.state ?: "SIN ESTADO",
            municipality = def?.municipality ?: "SIN MUNICIPIO",
            monthlyAvg = def?.monthlyAvg ?: 0.0
        )
        dao.insertClient(newClient)
        dao.putMetaAll(
            listOf(
                AppMetadataEntity(MetaKeys.CLI_UPDATED, stamp),
                AppMetadataEntity(MetaKeys.CLI_LAST_ADDED, "${newClient.code} - ${newClient.name}")
            )
        )
        Result.success(newClient to false)
    }

    suspend fun saveMasterClientsBulk(rawText: String, existingClients: List<ClientEntity>): Result<Int> =
        withContext(Dispatchers.IO) {
            val existingMap = existingClients.associateBy { it.code.uppercase(Locale.ROOT) }
            val prevCodes = existingMap.keys
            val newMap = LinkedHashMap<String, ClientEntity>()
            var lastNewLabel = ""

            rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
                val parts = line.split(Regex("\\s+"))
                val code = TextFormatters.normalizeClientCode(parts.firstOrNull())
                if (code.isEmpty()) return@forEach
                val restName = parts.drop(1).joinToString(" ").trim()
                val prev = existingMap[code]
                val def = DefaultSeedData.defaultClientMap[code]
                val finalName = restName.ifEmpty { prev?.name ?: def?.name ?: "CLIENTE $code" }
                newMap[code] = ClientEntity(
                    code = code,
                    name = finalName,
                    clientType = prev?.clientType ?: def?.clientType ?: "DEALER",
                    state = prev?.state ?: def?.state ?: "SIN ESTADO",
                    municipality = prev?.municipality ?: def?.municipality ?: "SIN MUNICIPIO",
                    monthlyAvg = prev?.monthlyAvg ?: def?.monthlyAvg ?: 0.0
                )
                if (code !in prevCodes) {
                    lastNewLabel = "$code - $finalName"
                }
            }
            if (newMap.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Agrega al menos un código de cliente"))
            }
            val sorted = newMap.values.sortedBy { it.code }
            dao.replaceClients(sorted)
            val stamp = TextFormatters.nowDisplayStamp()
            val metas = mutableListOf(AppMetadataEntity(MetaKeys.CLI_UPDATED, stamp))
            if (lastNewLabel.isNotEmpty()) {
                metas.add(AppMetadataEntity(MetaKeys.CLI_LAST_ADDED, lastNewLabel))
            }
            dao.putMetaAll(metas)
            Result.success(sorted.size)
        }

    suspend fun resetDefaultClients() = withContext(Dispatchers.IO) {
        val sorted = DefaultSeedData.defaultClients.sortedBy { it.code }
        dao.replaceClients(sorted)
        val stamp = TextFormatters.nowDisplayStamp()
        dao.putMetaAll(
            listOf(
                AppMetadataEntity(MetaKeys.CLI_UPDATED, stamp),
                AppMetadataEntity(MetaKeys.CLI_LAST_ADDED, "—")
            )
        )
    }
}
