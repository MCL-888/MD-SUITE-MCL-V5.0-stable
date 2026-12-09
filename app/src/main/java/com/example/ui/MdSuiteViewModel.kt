package com.example.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthProfile
import com.example.data.AuthSecurityManager
import com.example.data.MdSuiteRepository
import com.example.data.MetaKeys
import com.example.data.SpreadsheetEngine
import com.example.data.TextFormatters
import com.example.data.XlsxCell
import com.example.data.XlsxSheet
import com.example.data.db.AppDatabase
import com.example.data.db.ClientEntity
import com.example.data.db.InventoryEntity
import com.example.data.db.ReceivableEntity
import com.example.data.db.SalesDesgloseEntity
import com.example.data.db.SalesEntity
import com.example.data.db.ShipmentEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

class MdSuiteViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = MdSuiteRepository(AppDatabase.getInstance(application).mdSuiteDao())

    val clients: StateFlow<List<ClientEntity>> = repo.clientsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inventory: StateFlow<List<InventoryEntity>> = repo.inventoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val receivables: StateFlow<List<ReceivableEntity>> = repo.receivablesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shipments: StateFlow<List<ShipmentEntity>> = repo.shipmentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sales: StateFlow<List<SalesEntity>> = repo.salesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val salesDesglose: StateFlow<List<SalesDesgloseEntity>> = repo.salesDesgloseFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val metadata: StateFlow<Map<String, String>> = repo.metadataFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // --- Auth & Session state (V5.0) ---
    private val _authProfile = MutableStateFlow(AuthProfile())
    val authProfile: StateFlow<AuthProfile> = _authProfile.asStateFlow()

    private val _authLoaded = MutableStateFlow(false)
    val authLoaded: StateFlow<Boolean> = _authLoaded.asStateFlow()

    private val _suggestedNextMdus = MutableStateFlow("MDUS-001")
    val suggestedNextMdus: StateFlow<String> = _suggestedNextMdus.asStateFlow()

    private val _demoRemainingMinutes = MutableStateFlow(0)
    val demoRemainingMinutes: StateFlow<Int> = _demoRemainingMinutes.asStateFlow()

    private var demoWatcherJob: Job? = null

    private val _selectedTab = MutableStateFlow(MdTab.EXISTENCIAS)
    val selectedTab: StateFlow<MdTab> = _selectedTab.asStateFlow()

    private val _themeMode = MutableStateFlow(AppThemeMode.AUTO)
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    // --- Existencias state ---
    private val _exSubTab = MutableStateFlow(ExSubTab.CONSULTA)
    val exSubTab: StateFlow<ExSubTab> = _exSubTab.asStateFlow()

    private val _batchResult = MutableStateFlow<BatchQuoteResult?>(null)
    val batchResult: StateFlow<BatchQuoteResult?> = _batchResult.asStateFlow()

    private val _publicCart = MutableStateFlow<Map<String, PublicCartItem>>(emptyMap())
    val publicCart: StateFlow<Map<String, PublicCartItem>> = _publicCart.asStateFlow()

    // --- Cobranza state ---
    private val _cobSubTab = MutableStateFlow(CobSubTab.FILTRO)
    val cobSubTab: StateFlow<CobSubTab> = _cobSubTab.asStateFlow()

    private val _cobPeriod = MutableStateFlow(PeriodFilter.ALL)
    val cobPeriod: StateFlow<PeriodFilter> = _cobPeriod.asStateFlow()

    private val _cobSelectedDays = MutableStateFlow<List<String>>(emptyList())
    val cobSelectedDays: StateFlow<List<String>> = _cobSelectedDays.asStateFlow()

    private val _cobFilterResult = MutableStateFlow<CobFilterResult?>(null)
    val cobFilterResult: StateFlow<CobFilterResult?> = _cobFilterResult.asStateFlow()

    private val _concentradoExtraSheets = MutableStateFlow<List<ConcentradoExtraSheet>>(emptyList())
    val concentradoExtraSheets: StateFlow<List<ConcentradoExtraSheet>> = _concentradoExtraSheets.asStateFlow()

    private val _mailPayMode = MutableStateFlow(MailPayMode.SINGLE)
    val mailPayMode: StateFlow<MailPayMode> = _mailPayMode.asStateFlow()

    private val _mailTableResult = MutableStateFlow<MailTableResult?>(null)
    val mailTableResult: StateFlow<MailTableResult?> = _mailTableResult.asStateFlow()

    // --- Envíos state ---
    private val _envPeriod = MutableStateFlow(PeriodFilter.ALL)
    val envPeriod: StateFlow<PeriodFilter> = _envPeriod.asStateFlow()

    private val _envCarrier = MutableStateFlow("ALL")
    val envCarrier: StateFlow<String> = _envCarrier.asStateFlow()

    private val _envFilterApplied = MutableStateFlow(false)
    val envFilterApplied: StateFlow<Boolean> = _envFilterApplied.asStateFlow()

    private val _envGroups = MutableStateFlow<List<EnvGroupView>>(emptyList())
    val envGroups: StateFlow<List<EnvGroupView>> = _envGroups.asStateFlow()

    // --- Ventas state (V5.0) ---
    private val _venSubTab = MutableStateFlow(VenSubTab.MAIN)
    val venSubTab: StateFlow<VenSubTab> = _venSubTab.asStateFlow()

    // --- Dialogs ---
    private val _imagePreview = MutableStateFlow<ImagePreviewDialogState?>(null)
    val imagePreview: StateFlow<ImagePreviewDialogState?> = _imagePreview.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
            var profile = repo.getAuthProfile()
            val now = System.currentTimeMillis()
            if (profile.isDemo && profile.loggedIn) {
                if (now >= profile.demoExpiresAt) {
                    profile = profile.copy(isDemo = false, loggedIn = false, demoExpiresAt = 0L)
                    repo.saveAuthProfile(profile)
                } else {
                    _demoRemainingMinutes.value = profile.demoRemainingMinutes(now)
                    startDemoWatcher()
                }
            }
            _authProfile.value = profile
            _suggestedNextMdus.value = repo.getNextMdusConsecutive(profile.username)
            val savedTheme = repo.getThemeMode()
            _themeMode.value = runCatching { AppThemeMode.valueOf(savedTheme) }.getOrDefault(AppThemeMode.AUTO)
            _authLoaded.value = true
        }
    }

    // ==================== AUTH & ACTIVATION ====================

    fun getActiveUserSignature(): String = _authProfile.value.activeUserSignature()

    fun getVentasPeriodLabel(): String =
        metadata.value[MetaKeys.VEN_PERIOD_LABEL]?.ifBlank { "Muestra / Base" } ?: "Muestra / Base"

    fun getExActLabel(): String {
        val stamp = metadata.value[MetaKeys.EX_ACT_STAMP].orEmpty().trim()
        return if (stamp.isNotEmpty()) "ACT: $stamp" else "ACT: No Actualizado"
    }

    private fun startDemoWatcher() {
        demoWatcherJob?.cancel()
        demoWatcherJob = viewModelScope.launch {
            while (isActive) {
                val p = _authProfile.value
                if (!p.isDemo || !p.loggedIn) break
                val now = System.currentTimeMillis()
                if (now >= p.demoExpiresAt) {
                    val expired = p.copy(isDemo = false, loggedIn = false, demoExpiresAt = 0L)
                    _authProfile.value = expired
                    _demoRemainingMinutes.value = 0
                    repo.saveAuthProfile(expired)
                    notifyToast("El Modo Demo de 2 horas ha finalizado")
                    break
                } else {
                    _demoRemainingMinutes.value = p.demoRemainingMinutes(now)
                }
                delay(15_000L)
            }
        }
    }

    fun startDemoSession2Hours() {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repo.loadDemoSampleDataset()
                val expiresAt = System.currentTimeMillis() + AuthSecurityManager.DEMO_DURATION_MS
                val updated = _authProfile.value.copy(
                    loggedIn = true,
                    isDemo = true,
                    demoExpiresAt = expiresAt,
                    username = "DEMO",
                    fullName = "Usuario Demo"
                )
                repo.saveAuthProfile(updated)
                _authProfile.value = updated
                _demoRemainingMinutes.value = updated.demoRemainingMinutes()
                startDemoWatcher()
                notifyToast("Modo Demo activo por 2 horas con datos de muestra")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun submitUserPinLogin(rawUser: String, rawPin: String) {
        val normUser = AuthSecurityManager.normalizeMdUserCode(rawUser)
        val pin = rawPin.trim()
        if (normUser.isEmpty() || pin.isEmpty()) {
            notifyToast("Ingresa tu Usuario y tu PIN")
            return
        }
        viewModelScope.launch {
            if (AuthSecurityManager.isMasterLogin(normUser, pin)) {
                val cur = _authProfile.value
                val hashed = withContext(Dispatchers.Default) {
                    AuthSecurityManager.hashPinSecure(AuthSecurityManager.ADMIN_MASTER_PIN)
                }
                val next = cur.copy(
                    activated = true,
                    loggedIn = true,
                    isDemo = false,
                    demoExpiresAt = 0L,
                    username = AuthSecurityManager.ADMIN_MASTER_USER,
                    fullName = cur.fullName.ifBlank { "Alberto Macal (Master)" },
                    email = cur.email.ifBlank { AuthSecurityManager.ADMIN_CONTACT_EMAIL },
                    pinHash = hashed
                )
                demoWatcherJob?.cancel()
                repo.saveAuthProfile(next)
                _authProfile.value = next
                notifyToast("Sesión Master iniciada (AMACAL)")
                return@launch
            }

            val cur = _authProfile.value
            if (!cur.activated || cur.username.isBlank()) {
                notifyToast("Usa AMACAL con PIN 9937, activa tu llave MDUS o entra en Modo Demo")
                return@launch
            }
            if (normUser != AuthSecurityManager.normalizeMdUserCode(cur.username)) {
                notifyToast("El usuario no coincide con el usuario registrado")
                return@launch
            }
            val verified = withContext(Dispatchers.Default) {
                AuthSecurityManager.verifyPinSecure(pin, cur.pinHash)
            }
            if (!verified) {
                notifyToast("PIN incorrecto")
                return@launch
            }
            demoWatcherJob?.cancel()
            val next = cur.copy(loggedIn = true, isDemo = false, demoExpiresAt = 0L)
            repo.saveAuthProfile(next)
            _authProfile.value = next
            notifyToast("Bienvenido, ${next.fullName.ifBlank { next.username }}")
        }
    }

    fun completeInitialActivation(
        fullName: String,
        email: String,
        rawUsername: String,
        keyEntered: String,
        pin1: String,
        pin2: String
    ) {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim()
        val normUser = AuthSecurityManager.normalizeMdUserCode(rawUsername)
        val cleanKey = keyEntered.trim().uppercase(Locale.ROOT)
        val p1 = pin1.trim()
        val p2 = pin2.trim()

        if (cleanName.isEmpty() || cleanEmail.isEmpty() || normUser.isEmpty()) {
            notifyToast("Ingresa Nombre completo, Correo y Usuario (Ej. MDUS-001)")
            return
        }
        if (cleanKey.isEmpty()) {
            notifyToast("Ingresa la llave de activación")
            return
        }
        if (!AuthSecurityManager.isValidActivationKey(cleanKey, cleanName, cleanEmail, normUser)) {
            notifyToast("Llave de activación no válida para este usuario y correo")
            return
        }
        if (!AuthSecurityManager.isValidPinFormat(p1)) {
            notifyToast("El PIN debe tener entre 4 y 8 dígitos numéricos")
            return
        }
        if (p1 != p2) {
            notifyToast("La confirmación del PIN no coincide")
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            try {
                val hashed = withContext(Dispatchers.Default) {
                    AuthSecurityManager.hashPinSecure(p1)
                }
                val activatedProfile = AuthProfile(
                    activated = true,
                    loggedIn = true,
                    isDemo = false,
                    demoExpiresAt = 0L,
                    fullName = cleanName,
                    email = cleanEmail,
                    username = normUser,
                    pinHash = hashed,
                    activationKey = cleanKey
                )
                demoWatcherJob?.cancel()
                repo.advanceMdusConsecutiveAfterIssue(normUser)
                repo.saveAuthProfile(activatedProfile)
                _authProfile.value = activatedProfile
                _suggestedNextMdus.value = repo.getNextMdusConsecutive(normUser)
                notifyToast("Aplicación activada para $normUser")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun logoutCurrentUserSession() {
        viewModelScope.launch {
            demoWatcherJob?.cancel()
            _demoRemainingMinutes.value = 0
            val next = _authProfile.value.copy(
                loggedIn = false,
                isDemo = false,
                demoExpiresAt = 0L
            )
            repo.saveAuthProfile(next)
            _authProfile.value = next
            notifyToast("Sesión cerrada · Ingresa con tu Usuario y PIN")
        }
    }

    fun generateAdminActivationKey(
        fullName: String,
        email: String,
        rawUsername: String,
        onGenerated: (normalizedUser: String, key: String, shareMsg: String) -> Unit
    ) {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim()
        val normUser = AuthSecurityManager.normalizeMdUserCode(rawUsername).ifBlank { _suggestedNextMdus.value }
        if (cleanName.isEmpty() || cleanEmail.isEmpty() || normUser.isEmpty()) {
            notifyToast("Completa Nombre, Correo y Usuario del nuevo usuario")
            return
        }
        val key = AuthSecurityManager.computeUserActivationKey(cleanName, cleanEmail, normUser)
        val msg = AuthSecurityManager.buildGeneratedKeyShareMessage(cleanName, cleanEmail, normUser, key)
        viewModelScope.launch {
            repo.advanceMdusConsecutiveAfterIssue(normUser)
            _suggestedNextMdus.value = repo.getNextMdusConsecutive(_authProfile.value.username)
        }
        onGenerated(normUser, key, msg)
    }

    // ==================== NAVIGATION & UI STATE ====================

    fun selectTab(tab: MdTab) {
        _selectedTab.value = tab
    }

    fun setThemeMode(mode: AppThemeMode) {
        _themeMode.value = mode
        viewModelScope.launch {
            repo.saveThemeMode(mode.name)
        }
        notifyToast("Tema cambiado a ${mode.label}")
    }

    fun toggleLightDark(currentlyDark: Boolean) {
        setThemeMode(if (currentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK)
    }

    fun setExSubTab(tab: ExSubTab) {
        _exSubTab.value = tab
    }

    fun setCobSubTab(tab: CobSubTab) {
        _cobSubTab.value = tab
    }

    fun setCobPeriod(period: PeriodFilter) {
        _cobPeriod.value = period
    }

    fun setMailPayMode(mode: MailPayMode, currentPaste: String = "") {
        _mailPayMode.value = mode
        if (currentPaste.isNotBlank()) {
            buildMailTableFromPaste(currentPaste)
        }
    }

    fun setEnvPeriod(period: PeriodFilter) {
        _envPeriod.value = period
        markEnvFilterDirty()
    }

    fun setEnvCarrier(carrier: String) {
        _envCarrier.value = carrier
        markEnvFilterDirty()
    }

    fun markEnvFilterDirty() {
        _envFilterApplied.value = false
    }

    fun setVenSubTab(tab: VenSubTab) {
        _venSubTab.value = tab
    }

    fun showImagePreview(state: ImagePreviewDialogState) {
        _imagePreview.value = state
    }

    fun dismissImagePreview() {
        _imagePreview.value = null
    }

    fun notifyToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    private fun resolveFileName(uri: Uri): String {
        val resolver = getApplication<Application>().contentResolver
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "archivo.xlsx"
    }

    private fun parseExtraColsMeta(key: String): List<String> {
        val raw = metadata.value[key].orEmpty()
        val parsed = raw.split(Regex("[,;\\n]+")).map { it.trim() }.filter { it.isNotEmpty() }
        return parsed.ifEmpty { listOf("Sucursal") }
    }

    fun importFile(target: String, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val fileName = resolveFileName(uri)
                val currentClients = clients.value
                val clientMap = currentClients.associate { it.code.uppercase(Locale.ROOT) to it.name }
                val resolver = getApplication<Application>().contentResolver
                val count = withContext(Dispatchers.IO) {
                    resolver.openInputStream(uri)?.use { stream ->
                        when (target) {
                            "ex" -> repo.importExistencias(stream, fileName)
                            "cob" -> repo.importCobranza(stream, fileName, clientMap, parseExtraColsMeta(MetaKeys.EXTRA_COLS_COB))
                            "env" -> repo.importEnvios(stream, fileName, clientMap, parseExtraColsMeta(MetaKeys.EXTRA_COLS_ENV))
                            "ven" -> repo.importVentas(stream, fileName, currentClients, clientMap, parseExtraColsMeta(MetaKeys.EXTRA_COLS_VEN))
                            else -> 0
                        }
                    } ?: throw IllegalStateException("No se pudo abrir el archivo seleccionado")
                }
                val label = when (target) {
                    "ex" -> "Existencias actualizadas: $count artículos"
                    "cob" -> "Cobranza actualizada: $count documentos"
                    "env" -> {
                        _envFilterApplied.value = false
                        "Cargadas $count guías de envío"
                    }
                    "ven" -> "Avance actualizado: $count sucursales"
                    else -> "Archivo importado"
                }
                notifyToast(label)
            } catch (e: Exception) {
                notifyToast("Error al leer archivo: ${e.message ?: "formato no compatible"}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun verifyPinAndPurgeAllReports(
        enteredPin: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val pin = enteredPin.trim()
        if (pin.isEmpty()) {
            onError("Ingresa tu PIN para autorizar la depuración")
            return
        }
        viewModelScope.launch {
            val profile = _authProfile.value
            val isAuthorized = withContext(Dispatchers.Default) {
                AuthSecurityManager.isMasterAdminPin(pin) ||
                    (profile.pinHash.isNotBlank() && AuthSecurityManager.verifyPinSecure(pin, profile.pinHash))
            }
            if (!isAuthorized) {
                onError("PIN incorrecto. No se depuraron los datos.")
                return@launch
            }
            onSuccess()
            purgeAllReports()
        }
    }

    fun purgeAllReports() {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repo.purgeAllReports()
                _batchResult.value = null
                _cobFilterResult.value = null
                _concentradoExtraSheets.value = emptyList()
                _mailTableResult.value = null
                _envFilterApplied.value = false
                _envGroups.value = emptyList()
                _publicCart.value = emptyMap()
                notifyToast("Toda la información cargada fue depurada")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveExtraCols(cob: String, env: String, ven: String) {
        viewModelScope.launch {
            repo.saveExtraCols(cob, env, ven)
            notifyToast("Columnas extra guardadas")
        }
    }

    fun toggleDetectedExtraCol(modKey: String, colName: String) {
        val metaKey = when (modKey) {
            "cob" -> MetaKeys.EXTRA_COLS_COB
            "env" -> MetaKeys.EXTRA_COLS_ENV
            else -> MetaKeys.EXTRA_COLS_VEN
        }
        val current = parseExtraColsMeta(metaKey).toMutableSet()
        if (current.any { it.equals(colName, ignoreCase = true) }) {
            current.removeAll { it.equals(colName, ignoreCase = true) }
        } else {
            current.add(colName)
        }
        val nextCsv = current.ifEmpty { setOf("Sucursal") }.joinToString(", ")
        val cob = if (modKey == "cob") nextCsv else (metadata.value[MetaKeys.EXTRA_COLS_COB] ?: "Sucursal")
        val env = if (modKey == "env") nextCsv else (metadata.value[MetaKeys.EXTRA_COLS_ENV] ?: "Sucursal")
        val ven = if (modKey == "ven") nextCsv else (metadata.value[MetaKeys.EXTRA_COLS_VEN] ?: "Sucursal")
        saveExtraCols(cob, env, ven)
    }

    // ==================== 1. EXISTENCIAS LOGIC ====================

    fun processBatchQuote(rawInput: String, selectedClientCode: String, discountText: String) {
        val lines = rawInput.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(100)
        if (lines.isEmpty()) {
            notifyToast("Pega al menos un código")
            return
        }
        val rawDisc = discountText.replace(Regex("[^0-9.\\-]"), "").toDoubleOrNull() ?: 0.0
        val discPct = if (rawDisc > 0) rawDisc.coerceAtMost(100.0) else 0.0
        val discFactor = (100.0 - discPct) / 100.0
        val ivaFactor = 1.16

        val clientMap = clients.value.associate { it.code.uppercase(Locale.ROOT) to it.name }
        val cliLabel = if (selectedClientCode.isNotBlank()) {
            val nm = clientMap[selectedClientCode.uppercase(Locale.ROOT)] ?: ""
            if (nm.isNotEmpty()) "$selectedClientCode - $nm" else selectedClientCode
        } else ""

        val invMap = inventory.value.associateBy { it.code.uppercase(Locale.ROOT) }
        val agg = LinkedHashMap<String, Int>()
        val reX = Regex("^([A-Za-z0-9\\-]+)\\s*[xX*]\\s*(\\d+)$")
        val reSp = Regex("^([A-Za-z0-9\\-]+)\\s+(\\d+)$")

        for (line in lines) {
            val clean = line.replace(Regex("[,;\\t]+"), " ").trim()
            val mX = reX.matchEntire(clean)
            val mSp = reSp.matchEntire(clean)
            val (code, qty) = when {
                mX != null -> mX.groupValues[1].uppercase(Locale.ROOT) to (mX.groupValues[2].toIntOrNull()?.coerceAtLeast(1) ?: 1)
                mSp != null -> mSp.groupValues[1].uppercase(Locale.ROOT) to (mSp.groupValues[2].toIntOrNull()?.coerceAtLeast(1) ?: 1)
                else -> clean.split(Regex("\\s+")).first().uppercase(Locale.ROOT) to 1
            }
            agg[code] = (agg[code] ?: 0) + qty
        }

        val avail = ArrayList<BatchAvailItem>()
        val unavail = ArrayList<BatchUnavailItem>()
        val availWa = ArrayList<String>()
        val unavailWa = ArrayList<String>()
        var totalCot = 0.0

        for ((code, reqQty) in agg) {
            val item = invMap[code]
            val stock = item?.available ?: 0
            val listPrice = item?.listPrice ?: 0.0
            val discountedPrice = listPrice * discFactor
            val unitPrice = discountedPrice * ivaFactor
            val desc = item?.description ?: "No disponible"

            if (item != null && stock > 1) {
                val billQty = min(reqQty, stock)
                val missingQty = (reqQty - stock).coerceAtLeast(0)
                val sub = billQty * unitPrice
                totalCot += sub
                avail.add(
                    BatchAvailItem(code, desc, reqQty, stock, billQty, missingQty, listPrice, discountedPrice, unitPrice, discPct, sub)
                )
                availWa.add("$code - $desc - DISPONIBLE - Precio c/IVA: ${TextFormatters.money(unitPrice)}")
                if (missingQty > 0) {
                    unavail.add(BatchUnavailItem(code, desc, missingQty, stock, partial = true))
                    unavailWa.add("$code - $desc - NO DISPONIBLE (Faltan $missingQty)")
                }
            } else {
                unavail.add(BatchUnavailItem(code, desc, reqQty, stock, partial = false))
                val descSuffix = if (desc.isNotBlank() && desc != "No disponible") " - $desc" else ""
                unavailWa.add("$code$descSuffix - NO DISPONIBLE")
            }
        }

        val orderedWa = (availWa + unavailWa).mapIndexed { i, ln -> "${i + 1}. $ln" }
        val discHeader = if (discPct > 0) " (Desc. $discPct% sobre precio lista)" else ""
        val cliWaHeader = if (cliLabel.isNotEmpty()) "\nCliente: *$cliLabel*" else ""
        val formalNote = "\n\nPrecios calculados con descuento e IVA del 16% incluido. Las existencias pueden variar."
        val simpleWa = "*Revisión de códigos Refacciones MD$discHeader*$cliWaHeader\n\n${orderedWa.joinToString("\n")}$formalNote"

        val mySimpleLines = avail.map { "${it.code} ${it.billQty}" }.ifEmpty {
            agg.entries.map { "${it.key} ${it.value}" }
        }
        val mySimpleList = mySimpleLines.joinToString("\n")

        _batchResult.value = BatchQuoteResult(
            clientLabel = cliLabel,
            discPct = discPct,
            totalCot = totalCot,
            avail = avail,
            unavail = unavail,
            simpleWaText = simpleWa,
            mySimpleListText = mySimpleList
        )
    }

    fun clearBatchResult() {
        _batchResult.value = null
    }

    fun addPublicCartItem(item: InventoryEntity, addQty: Int) {
        val qty = addQty.coerceAtLeast(1)
        val next = LinkedHashMap(_publicCart.value)
        val cur = next[item.code]
        val totalQty = (cur?.qty ?: 0) + qty
        next[item.code] = PublicCartItem(
            code = item.code,
            desc = item.description,
            qty = totalQty,
            available = item.available > 1
        )
        _publicCart.value = next
        notifyToast("Agregado: ${item.code} ($totalQty pza${if (totalQty == 1) "" else "s"})")
    }

    fun updatePublicCartQty(code: String, delta: Int) {
        val next = LinkedHashMap(_publicCart.value)
        val cur = next[code] ?: return
        val updated = cur.qty + delta
        if (updated <= 0) next.remove(code) else next[code] = cur.copy(qty = updated)
        _publicCart.value = next
    }

    fun removePublicCartItem(code: String) {
        val next = LinkedHashMap(_publicCart.value)
        next.remove(code)
        _publicCart.value = next
    }

    fun clearPublicCart() {
        _publicCart.value = emptyMap()
    }

    fun buildPublicOrderText(clientName: String, clientPhone: String, comments: String): String {
        val items = _publicCart.value.values.toList()
        val lines = mutableListOf(
            "*Solicitud de Refacciones - Refacciones MD*",
            "Fecha y hora de solicitud: ${TextFormatters.nowDisplayStamp()}"
        )
        if (clientName.isNotBlank()) lines.add("Nombre: ${clientName.trim()}")
        if (clientPhone.isNotBlank()) lines.add("Contacto: ${clientPhone.trim()}")
        lines.add("")
        if (items.isEmpty()) {
            lines.add("(Sin piezas agregadas)")
        } else {
            items.forEachIndexed { idx, it ->
                val st = if (it.available) "Disponible" else "No disponible por el momento"
                lines.add("${idx + 1}. Código: *${it.code}* · ${it.desc} | Cant: *${it.qty}* | $st")
            }
        }
        if (comments.isNotBlank()) {
            lines.add("")
            lines.add("Comentarios: ${comments.trim()}")
        }
        lines.add("")
        lines.add(getExActLabel())
        return lines.joinToString("\n")
    }

    // ==================== 2. COBRANZA LOGIC ====================

    fun addCobSelectedDays(startISO: String, endISO: String) {
        if (_cobPeriod.value != PeriodFilter.DAY) return
        if (startISO.isBlank()) {
            notifyToast("Selecciona una fecha primero")
            return
        }
        val expanded = TextFormatters.expandDateRangeISO(startISO, endISO)
        if (expanded == null) {
            notifyToast("El rango máximo permitido es de 6 días")
            return
        }
        val combined = LinkedHashSet(_cobSelectedDays.value)
        for (d in expanded) {
            if (!combined.contains(d) && combined.size >= 6) {
                notifyToast("Máximo 6 días permitidos en el filtro")
                return
            }
            combined.add(d)
        }
        _cobSelectedDays.value = combined.sorted()
        notifyToast("Días seleccionados (${_cobSelectedDays.value.size}/6)")
    }

    fun removeCobSelectedDay(dayISO: String) {
        _cobSelectedDays.value = _cobSelectedDays.value.filter { it != dayISO }
    }

    private fun compareOverdueAsc(a: ReceivableEntity, b: ReceivableEntity): Int {
        val fa = a.docDate.ifBlank { "9999-99-99" }
        val fb = b.docDate.ifBlank { "9999-99-99" }
        val cmp = fa.compareTo(fb)
        if (cmp != 0) return cmp
        return a.docNumber.compareTo(b.docNumber)
    }

    fun runCobranzaFilter(serieF: String, searchRaw: String, dateVal: String, dateEndVal: String) {
        val clientMap = clients.value.associate { it.code.uppercase(Locale.ROOT) to it.name }
        val searchN = TextFormatters.norm(searchRaw)
        val period = _cobPeriod.value

        val activeDays = LinkedHashSet(_cobSelectedDays.value.take(6))
        if (period == PeriodFilter.DAY && activeDays.isEmpty() && dateVal.isNotBlank()) {
            val expanded = TextFormatters.expandDateRangeISO(dateVal, dateEndVal)
            if (expanded == null) {
                notifyToast("El rango máximo permitido es de 6 días")
                return
            }
            activeDays.addAll(expanded.take(6))
        }

        val periodLabel = when (period) {
            PeriodFilter.DAY -> when {
                activeDays.size == 1 -> TextFormatters.formatDisplayDateDMY(activeDays.first())
                activeDays.size > 1 -> "${TextFormatters.formatDisplayDateDMY(activeDays.first())} al ${TextFormatters.formatDisplayDateDMY(activeDays.last())}"
                dateVal.isNotBlank() -> TextFormatters.formatDisplayDateDMY(dateVal)
                else -> "Día seleccionado"
            }
            PeriodFilter.MONTH -> dateVal.take(7).ifBlank { "Mes seleccionado" }
            PeriodFilter.ALL -> "Todas las fechas"
        }

        val filtered = receivables.value.filter { r ->
            if (!clientMap.containsKey(r.clientCode)) return@filter false
            if (serieF != "ALL" && !r.serie.equals(serieF, ignoreCase = true)) return@filter false
            if (period == PeriodFilter.DAY && activeDays.isNotEmpty() && !activeDays.contains(r.docDate)) return@filter false
            if (period == PeriodFilter.MONTH && dateVal.isNotBlank() && !r.docDate.startsWith(dateVal.take(7))) return@filter false
            if (searchN.isNotEmpty()) {
                val hay = TextFormatters.norm("${r.clientCode} ${r.clientName} ${clientMap[r.clientCode].orEmpty()}")
                if (!hay.contains(searchN)) return@filter false
            }
            true
        }.sortedWith { a, b ->
            val cmp = compareOverdueAsc(a, b)
            if (cmp != 0) cmp else a.clientCode.compareTo(b.clientCode)
        }

        if (filtered.isEmpty()) {
            _cobFilterResult.value = CobFilterResult(emptyList(), emptyList(), 0.0, "", "", periodLabel)
            return
        }

        val groupedMap = LinkedHashMap<String, MutableList<ReceivableEntity>>()
        for (r in filtered) {
            groupedMap.getOrPut(r.clientCode) { ArrayList() }.add(r)
        }
        val groupedList = groupedMap.map { (code, docs) ->
            val sortedDocs = docs.sortedWith(::compareOverdueAsc)
            CobClientGroup(
                code = code,
                name = clientMap[code] ?: sortedDocs.first().clientName,
                docs = sortedDocs,
                total = sortedDocs.sumOf { it.amount }
            )
        }
        val totalAmount = filtered.sumOf { it.amount }
        val simpleBody = filtered.joinToString("\n") { r ->
            val cliName = clientMap[r.clientCode] ?: r.clientName
            "${r.docNumber} | $cliName | ${TextFormatters.money(r.amount)}"
        }
        val simpleList = "Entregas de $periodLabel\n$simpleBody"
        val allWaText = "*Documentos por cobrar Refacciones MD ($periodLabel)*\nTotal: ${TextFormatters.money(totalAmount)}\n\n$simpleList"

        _cobFilterResult.value = CobFilterResult(
            grouped = groupedList,
            allFiltered = filtered,
            totalAmount = totalAmount,
            simpleListText = simpleList,
            allWaText = allWaText,
            periodLabel = periodLabel
        )
    }

    fun buildCobranzaStructuredSheet(rows: List<ReceivableEntity>, tabName: String, titleLabel: String): XlsxSheet {
        val clientMap = clients.value.associate { it.code.uppercase(Locale.ROOT) to it.name }
        val sorted = rows.sortedWith(::compareOverdueAsc)
        val headers = listOf(
            "Código de cliente", "Nombre del cliente", "Serie", "Nº documento",
            "Fecha de documento", "Fecha de vencimiento", "Importe", "Referencia",
            "Clase de documento", "Asesor", "Proforma"
        )
        val sheetRows = ArrayList<List<XlsxCell>>()
        sheetRows.add(listOf(XlsxCell(titleLabel, isBold = true)))
        sheetRows.add(emptyList())
        sheetRows.add(headers.map { XlsxCell(it, isHeader = true) })

        val grouped = LinkedHashMap<String, MutableList<ReceivableEntity>>()
        sorted.forEach { grouped.getOrPut(it.clientCode) { ArrayList() }.add(it) }

        var grandTotal = 0.0
        var totalDocs = 0
        for ((cli, docs) in grouped) {
            val name = clientMap[cli] ?: docs.first().clientName
            var subSum = 0.0
            for (d in docs) {
                subSum += d.amount
                grandTotal += d.amount
                totalDocs++
                val fDoc = TextFormatters.formatDisplayDateDMY(d.docDate)
                val fVen = d.dueDate.ifBlank { fDoc }
                sheetRows.add(
                    listOf(
                        XlsxCell(cli),
                        XlsxCell(name),
                        XlsxCell(d.serie),
                        XlsxCell(d.docNumber, isNumber = d.docNumber.matches(Regex("^\\d+$"))),
                        XlsxCell(fDoc),
                        XlsxCell(fVen),
                        XlsxCell(String.format(Locale.US, "%.2f", d.amount), isNumber = true),
                        XlsxCell(d.reference),
                        XlsxCell(d.docClass.ifBlank { "Entregas" }),
                        XlsxCell(d.advisor),
                        XlsxCell(d.proforma, isNumber = d.proforma.matches(Regex("^\\d+$")))
                    )
                )
            }
            sheetRows.add(
                listOf(
                    XlsxCell(cli, isBold = true),
                    XlsxCell(name, isBold = true),
                    XlsxCell("", isBold = true),
                    XlsxCell("Subtotal (${docs.size} ${if (docs.size == 1) "documento" else "documentos"})", isBold = true),
                    XlsxCell("", isBold = true),
                    XlsxCell("", isBold = true),
                    XlsxCell(String.format(Locale.US, "%.2f", subSum), isNumber = true, isBold = true),
                    XlsxCell("", isBold = true),
                    XlsxCell("", isBold = true),
                    XlsxCell("", isBold = true),
                    XlsxCell("", isBold = true)
                )
            )
        }
        sheetRows.add(
            listOf(
                XlsxCell("", isBold = true),
                XlsxCell("", isBold = true),
                XlsxCell("", isBold = true),
                XlsxCell("TOTAL GENERAL ($totalDocs ${if (totalDocs == 1) "documento" else "documentos"})", isBold = true),
                XlsxCell("", isBold = true),
                XlsxCell("", isBold = true),
                XlsxCell(String.format(Locale.US, "%.2f", grandTotal), isNumber = true, isBold = true),
                XlsxCell("", isBold = true),
                XlsxCell("", isBold = true),
                XlsxCell("", isBold = true),
                XlsxCell("", isBold = true)
            )
        )
        SpreadsheetEngine.appendAuditRows(sheetRows, headers.size, getActiveUserSignature())
        return XlsxSheet(TextFormatters.sanitizeSheetTabName(tabName), sheetRows)
    }

    fun addFilteredDayToConcentrado(serieF: String, dateVal: String) {
        val current = _cobFilterResult.value?.allFiltered.orEmpty()
        if (current.isEmpty()) {
            notifyToast("Primero aplica un filtro y genera resultados")
            return
        }
        val dayLabel = when {
            _cobSelectedDays.value.isNotEmpty() ->
                _cobSelectedDays.value.joinToString("_") { TextFormatters.formatDisplayDateDMY(it).replace("/", "-") }
            dateVal.isNotBlank() ->
                TextFormatters.formatDisplayDateDMY(dateVal).replace("/", "-")
            else -> if (_cobPeriod.value == PeriodFilter.ALL) "Todos" else _cobPeriod.value.label
        }
        val tabName = TextFormatters.sanitizeSheetTabName("Día $dayLabel")
        val title = "Documentos por cobrar — $dayLabel — Serie $serieF"
        val sheet = buildCobranzaStructuredSheet(current, tabName, title)
        val updated = _concentradoExtraSheets.value.filterNot { it.tabName == tabName } + ConcentradoExtraSheet(tabName, sheet)
        _concentradoExtraSheets.value = updated
        notifyToast("Agregado en hoja nueva: \"$tabName\"")
    }

    fun removeConcentradoSheet(tabName: String) {
        _concentradoExtraSheets.value = _concentradoExtraSheets.value.filterNot { it.tabName == tabName }
        notifyToast("Hoja \"$tabName\" quitada del concentrado")
    }

    fun buildConcentradoXlsxBytes(serieF: String): ByteArray? {
        val clientMap = clients.value.associate { it.code.uppercase(Locale.ROOT) to it.name }
        val baseRows = _cobFilterResult.value?.allFiltered?.takeIf { it.isNotEmpty() }
            ?: receivables.value.filter { clientMap.containsKey(it.clientCode) }
        if (baseRows.isEmpty() && _concentradoExtraSheets.value.isEmpty()) return null

        val sheets = ArrayList<XlsxSheet>()
        sheets.add(
            buildCobranzaStructuredSheet(
                baseRows,
                "Concentrado",
                "Documentos por cobrar — Concentrado — Serie $serieF"
            )
        )
        _concentradoExtraSheets.value.forEach { sheets.add(it.sheet) }
        return SpreadsheetEngine.writeXlsxBytes(sheets)
    }

    /**
     * Returns Triple(htmlTable6Cols, plainText6Cols, excelTsv9ColsWithProforma).
     */
    fun buildCobEmailAttachmentData(rows: List<ReceivableEntity>): Triple<String, String, String> {
        val clientMap = clients.value.associate { it.code.uppercase(Locale.ROOT) to it.name }
        val sorted = rows.sortedWith(::compareOverdueAsc)
        val total = sorted.sumOf { it.amount }
        val htmlRows = sorted.mapIndexed { idx, r ->
            val bg = if (idx % 2 == 1) "#f8fafc" else "#ffffff"
            val refStr = r.reference.trim()
            val refCell = if (refStr.startsWith("MDVOR", ignoreCase = true)) {
                """<span style="color:#0284c7;font-weight:bold">${TextFormatters.escapeHtml(refStr)}</span>"""
            } else {
                TextFormatters.escapeHtml(refStr)
            }
            val cliName = clientMap[r.clientCode] ?: r.clientName
            """<tr style="background:$bg">
              <td style="padding:6px 9px;border:1px solid #cbd5e1">${TextFormatters.escapeHtml(r.serie)}</td>
              <td style="padding:6px 9px;border:1px solid #cbd5e1"><b>${TextFormatters.escapeHtml(r.docNumber)}</b></td>
              <td style="padding:6px 9px;border:1px solid #cbd5e1"><b>${TextFormatters.escapeHtml(r.clientCode)}</b> · ${TextFormatters.escapeHtml(cliName)}</td>
              <td style="padding:6px 9px;border:1px solid #cbd5e1">${TextFormatters.escapeHtml(r.docDate)}</td>
              <td style="padding:6px 9px;border:1px solid #cbd5e1">$refCell</td>
              <td style="padding:6px 9px;border:1px solid #cbd5e1;text-align:right;font-weight:bold">${TextFormatters.money(r.amount)}</td>
            </tr>"""
        }.joinToString("")

        val html = """<table style="border-collapse:collapse;width:100%;font-family:Arial,sans-serif;font-size:12.5px">
          <thead><tr>
            <th style="background:#091e3a;color:#fff;padding:7px 9px;border:1px solid #cbd5e1;text-align:left">Serie</th>
            <th style="background:#091e3a;color:#fff;padding:7px 9px;border:1px solid #cbd5e1;text-align:left">Entrega</th>
            <th style="background:#091e3a;color:#fff;padding:7px 9px;border:1px solid #cbd5e1;text-align:left">Cliente</th>
            <th style="background:#091e3a;color:#fff;padding:7px 9px;border:1px solid #cbd5e1;text-align:left">Fecha</th>
            <th style="background:#091e3a;color:#fff;padding:7px 9px;border:1px solid #cbd5e1;text-align:left">Referencia</th>
            <th style="background:#091e3a;color:#fff;padding:7px 9px;border:1px solid #cbd5e1;text-align:right">Monto</th>
          </tr></thead>
          <tbody>$htmlRows</tbody>
          <tfoot><tr>
            <td colspan="5" style="padding:7px 9px;border:1px solid #cbd5e1;font-weight:bold;text-align:right;background:#e2e8f0">TOTAL</td>
            <td style="padding:7px 9px;border:1px solid #cbd5e1;font-weight:bold;text-align:right;background:#e2e8f0">${TextFormatters.money(total)}</td>
          </tr></tfoot>
        </table>"""

        val plain6 = buildString {
            appendLine("Serie\tEntrega\tCliente\tFecha\tReferencia\tMonto")
            sorted.forEach { r ->
                val cliName = clientMap[r.clientCode] ?: r.clientName
                appendLine("${r.serie}\t${r.docNumber}\t${r.clientCode} - $cliName\t${r.docDate}\t${r.reference}\t${TextFormatters.money(r.amount)}")
            }
            append("\t\t\t\tTOTAL\t${TextFormatters.money(total)}")
        }

        val excelTsv9 = buildString {
            appendLine("Código de cliente\tNombre del cliente\tSerie\tNº documento\tFecha de documento\tFecha de vencimiento\tImporte\tReferencia\tProforma")
            sorted.forEach { r ->
                val cliName = clientMap[r.clientCode] ?: r.clientName
                val fDoc = TextFormatters.formatDisplayDateDMY(r.docDate)
                val fVen = r.dueDate.ifBlank { fDoc }
                appendLine("${r.clientCode}\t$cliName\t${r.serie}\t${r.docNumber}\t$fDoc\t$fVen\t${String.format(Locale.US, "%.2f", r.amount)}\t${r.reference}\t${r.proforma}")
            }
        }
        return Triple(html, plain6, excelTsv9)
    }

    fun buildMailTableFromPaste(rawInput: String) {
        val raw = rawInput.trim()
        if (raw.isEmpty()) {
            notifyToast("Pega las filas primero")
            return
        }
        val expectedHeaders = listOf(
            "Código de cliente", "Nombre del cliente", "Serie", "Nº documento",
            "Fecha de documento", "Fecha de vencimiento", "Importe", "Referencia"
        )
        val allLines = raw.lines().map { it.split('\t') }.filter { row -> row.any { it.isNotBlank() } }
        if (allLines.isEmpty()) {
            notifyToast("No se detectaron filas válidas")
            return
        }
        // V5.0: Always Sin encabezados; auto-skip accidental header row if col 0 literally says "codigo de cliente"
        val dataRows = if (TextFormatters.norm(allLines.first().firstOrNull()).contains("codigo de cliente")) {
            allLines.drop(1)
        } else {
            allLines
        }
        if (dataRows.isEmpty()) {
            notifyToast("Pega al menos una fila de datos")
            return
        }

        val outputIndices = listOf(0, 1, 2, 3, 4, 6, 7) // Omit Fecha de vencimiento (5)
        val outputHeaders = outputIndices.map { expectedHeaders[it] }
        val payMode = _mailPayMode.value
        var sum = 0.0
        val docNumbers = ArrayList<String>()
        val itemAmounts = ArrayList<Double>()

        val normalizedRows = dataRows.map { r ->
            val rawImp = (r.getOrNull(6) ?: "0").replace(Regex("[$,\\s]"), "")
            val numImp = rawImp.toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0
            sum += numImp
            docNumbers.add(r.getOrNull(3)?.trim().orEmpty())
            itemAmounts.add(numImp)
            outputIndices.map { origIdx ->
                val v = r.getOrNull(origIdx)?.trim() ?: ""
                if (origIdx == 6) TextFormatters.money(numImp) else v
            }
        }

        val htmlHead = outputHeaders.mapIndexed { ci, h ->
            """<th style="background:#0a2342;color:#fff;padding:8px 10px;border:1px solid #cbd5e1;text-align:${if (ci == 5) "right" else "left"};white-space:nowrap">${TextFormatters.escapeHtml(h)}</th>"""
        }.joinToString("")

        val htmlBody = if (payMode == MailPayMode.PER_DOC) {
            normalizedRows.mapIndexed { ri, row ->
                val cells = row.mapIndexed { ci, cell ->
                    val isMdv = ci == 6 && cell.startsWith("MDVOR", ignoreCase = true)
                    val content = if (isMdv) """<span style="color:#0284c7;font-weight:bold">${TextFormatters.escapeHtml(cell)}</span>""" else TextFormatters.escapeHtml(cell)
                    """<td style="padding:7px 10px;border:1px solid #cbd5e1;text-align:${if (ci == 5) "right" else "left"}">$content</td>"""
                }.joinToString("")
                val docLbl = docNumbers[ri].ifBlank { (ri + 1).toString() }
                val subRow = """<tr style="background:#f1f5f9">
                  <td colspan="5" style="padding:6px 10px;border:1px solid #cbd5e1;font-weight:bold;text-align:right;color:#334155">SUBTOTAL PAGO ENTREGA ${TextFormatters.escapeHtml(docLbl)}</td>
                  <td style="padding:6px 10px;border:1px solid #cbd5e1;font-weight:bold;text-align:right;color:#0b5ed7">${TextFormatters.money(itemAmounts[ri])}</td>
                  <td style="padding:6px 10px;border:1px solid #cbd5e1"></td>
                </tr>"""
                val sepRow = if (ri < normalizedRows.lastIndex) {
                    """<tr><td colspan="7" style="height:10px;background:#cbd5e1;border-top:2px solid #64748b;border-bottom:2px solid #64748b;padding:0"></td></tr>"""
                } else ""
                """<tr style="background:#ffffff">$cells</tr>$subRow$sepRow"""
            }.joinToString("")
        } else {
            normalizedRows.mapIndexed { ri, row ->
                val bg = if (ri % 2 == 1) "#f8fafc" else "#ffffff"
                val cells = row.mapIndexed { ci, cell ->
                    val isMdv = ci == 6 && cell.startsWith("MDVOR", ignoreCase = true)
                    val content = if (isMdv) """<span style="color:#0284c7;font-weight:bold">${TextFormatters.escapeHtml(cell)}</span>""" else TextFormatters.escapeHtml(cell)
                    """<td style="padding:7px 10px;border:1px solid #cbd5e1;text-align:${if (ci == 5) "right" else "left"}">$content</td>"""
                }.joinToString("")
                """<tr style="background:$bg">$cells</tr>"""
            }.joinToString("")
        }

        val totalFooterLbl = if (payMode == MailPayMode.PER_DOC) {
            "TOTAL GENERAL (${normalizedRows.size} PAGOS)"
        } else {
            "TOTAL UN SOLO PAGO"
        }

        val html = """<table style="border-collapse:collapse;width:100%;font-family:Arial,sans-serif;font-size:13px">
          <thead><tr>$htmlHead</tr></thead>
          <tbody>$htmlBody</tbody>
          <tfoot><tr>
            <td colspan="5" style="padding:8px 10px;border:1px solid #cbd5e1;font-weight:bold;text-align:right;background:#e2e8f0">$totalFooterLbl</td>
            <td style="padding:8px 10px;border:1px solid #cbd5e1;font-weight:bold;text-align:right;background:#e2e8f0">${TextFormatters.money(sum)}</td>
            <td style="padding:8px 10px;border:1px solid #cbd5e1;background:#e2e8f0"></td>
          </tr></tfoot>
        </table>"""

        val plain = buildString {
            appendLine(outputHeaders.joinToString("\t"))
            normalizedRows.forEachIndexed { ri, row ->
                appendLine(row.joinToString("\t"))
                if (payMode == MailPayMode.PER_DOC) {
                    val docLbl = docNumbers[ri].ifBlank { (ri + 1).toString() }
                    appendLine("\t\t\t\tSUBTOTAL PAGO ENTREGA $docLbl\t${TextFormatters.money(itemAmounts[ri])}\t")
                }
            }
            append("\t\t\t\t$totalFooterLbl\t${TextFormatters.money(sum)}\t")
        }

        _mailTableResult.value = MailTableResult(
            headers = outputHeaders,
            rows = normalizedRows,
            docNumbers = docNumbers,
            itemAmounts = itemAmounts,
            total = sum,
            payMode = payMode,
            htmlTable = html,
            plainText = plain
        )
    }

    fun clearMailTable() {
        _mailTableResult.value = null
    }

    fun buildMailTableXlsxBytes(): ByteArray? {
        val d = _mailTableResult.value ?: return null
        val rows = ArrayList<List<XlsxCell>>()
        rows.add(d.headers.map { XlsxCell(it, isHeader = true) })
        d.rows.forEachIndexed { idx, r ->
            rows.add(r.map { XlsxCell(it) })
            if (d.payMode == MailPayMode.PER_DOC) {
                val docLbl = d.docNumbers.getOrNull(idx)?.ifBlank { (idx + 1).toString() } ?: "${idx + 1}"
                rows.add(
                    listOf(
                        XlsxCell("", isBold = true), XlsxCell("", isBold = true), XlsxCell("", isBold = true),
                        XlsxCell("", isBold = true), XlsxCell("SUBTOTAL PAGO ENTREGA $docLbl", isBold = true),
                        XlsxCell(TextFormatters.money(d.itemAmounts.getOrElse(idx) { 0.0 }), isBold = true),
                        XlsxCell("", isBold = true)
                    )
                )
            }
        }
        val footerLbl = if (d.payMode == MailPayMode.PER_DOC) "TOTAL GENERAL (${d.rows.size} PAGOS)" else "TOTAL UN SOLO PAGO"
        rows.add(
            listOf(
                XlsxCell("", isBold = true), XlsxCell("", isBold = true), XlsxCell("", isBold = true),
                XlsxCell("", isBold = true), XlsxCell(footerLbl, isBold = true),
                XlsxCell(TextFormatters.money(d.total), isBold = true), XlsxCell("", isBold = true)
            )
        )
        SpreadsheetEngine.appendAuditRows(rows, d.headers.size, getActiveUserSignature())
        return SpreadsheetEngine.writeXlsxBytes(listOf(XlsxSheet("TablaCorreo", rows)))
    }

    // ==================== 3. ENVÍOS LOGIC ====================

    fun getSemesterShipments(): List<ShipmentEntity> {
        val all = shipments.value
        if (all.isEmpty()) return emptyList()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        var maxTime = 0L
        for (r in all) {
            val t = runCatching { sdf.parse(r.shipDate)?.time }.getOrNull() ?: 0L
            if (t > maxTime) maxTime = t
        }
        val refTime = if (maxTime > 0L) maxTime else System.currentTimeMillis()
        return all.filter { TextFormatters.isWithinLastSemester(it.shipDate, refTime) }
    }

    fun applyEnviosFilter(searchRaw: String, dateVal: String) {
        val clientMap = clients.value.associate { it.code.uppercase(Locale.ROOT) to it.name }
        val q = TextFormatters.norm(searchRaw)
        val period = _envPeriod.value
        val carrierF = _envCarrier.value
        val semRows = getSemesterShipments()

        val filtered = semRows.filter { r ->
            if (!clientMap.containsKey(r.clientCode)) return@filter false
            if (carrierF != "ALL" && !r.carrier.equals(carrierF, ignoreCase = true)) return@filter false
            if (period == PeriodFilter.DAY && dateVal.isNotBlank() && r.shipDate != dateVal) return@filter false
            if (period == PeriodFilter.MONTH && dateVal.isNotBlank() && !r.shipDate.startsWith(dateVal.take(7))) return@filter false
            if (q.isNotEmpty()) {
                val hay = TextFormatters.norm("${r.carrier} ${r.guide} ${r.tracking} ${r.clientCode} ${clientMap[r.clientCode] ?: r.clientName} ${r.reference} ${r.recipient}")
                if (!hay.contains(q)) return@filter false
            }
            true
        }

        val grouped = LinkedHashMap<String, MutableList<ShipmentEntity>>()
        filtered.forEach { r ->
            val key = "${r.clientCode}__${r.shipDate.ifBlank { "SIN_FECHA" }}"
            grouped.getOrPut(key) { ArrayList() }.add(r)
        }

        val groups = grouped.values.map { list ->
            val first = list.first()
            var totalBoxes = 0
            var hasBoxes = false
            val items = list.map { r ->
                val refs = TextFormatters.parseEnvRefs(r.reference)
                val bNum = r.boxes.replace(Regex("[^0-9]"), "").toIntOrNull() ?: 0
                if (bNum > 0) {
                    totalBoxes += bNum
                    hasBoxes = true
                }
                EnvItemView(
                    carrier = r.carrier,
                    guide = r.guide,
                    tracking = r.tracking,
                    ref = r.reference,
                    dest = r.recipient.trim(),
                    entrega = refs.entrega,
                    pl = refs.pl,
                    status = r.status.ifBlank { "EN RUTA" },
                    boxes = bNum,
                    extraBadge = TextFormatters.formatExtraColsBadge(r.extraCols)
                )
            }
            EnvGroupView(
                clientCode = first.clientCode,
                clientName = clientMap[first.clientCode] ?: first.clientName,
                date = first.shipDate.ifBlank { "Sin fecha" },
                items = items,
                carriers = items.map { it.carrier }.distinct(),
                recipients = items.map { it.dest }.filter { it.isNotBlank() }.distinct(),
                totalBoxes = totalBoxes,
                hasBoxes = hasBoxes
            )
        }.sortedWith(compareByDescending<EnvGroupView> { it.date }.thenBy { it.clientCode }).take(60)

        _envGroups.value = groups
        _envFilterApplied.value = true
    }

    // ==================== 4. VENTAS & DESGLOSE BGP/BGO LOGIC ====================

    fun computeFilteredSalesGroups(
        queryRaw: String,
        amtFilter: VenAmountFilter,
        customOp: VenCustomOp,
        customValText: String
    ): Triple<Double, Double, List<VentasClientGroup>> {
        val currentClients = clients.value
        val clientMap = currentClients.associate { it.code.uppercase(Locale.ROOT) to it.name }
        val q = TextFormatters.norm(queryRaw)
        val customVal = TextFormatters.numVal(customValText)

        // Group all sales rows for portfolio clients
        val salesByClient = LinkedHashMap<String, MutableList<SalesEntity>>()
        for (r in sales.value) {
            if (!clientMap.containsKey(r.clientCode)) continue
            salesByClient.getOrPut(r.clientCode) { ArrayList() }.add(r)
        }

        val allGroups = ArrayList<VentasClientGroup>()
        for ((code, rows) in salesByClient) {
            allGroups.add(
                VentasClientGroup(
                    clientCode = code,
                    clientName = clientMap[code] ?: rows.first().clientName,
                    oTot = rows.sumOf { it.oTot }, rTot = rows.sumOf { it.rTot },
                    oRef = rows.sumOf { it.oRef }, rRef = rows.sumOf { it.rRef },
                    oMan = rows.sumOf { it.oMan }, rMan = rows.sumOf { it.rMan },
                    oDes = rows.sumOf { it.oDes }, rDes = rows.sumOf { it.rDes },
                    oLub = rows.sumOf { it.oLub }, rLub = rows.sumOf { it.rLub },
                    branches = rows
                )
            )
        }

        // Include portfolio clients with $0 sales when filtering zero/low/custom
        val includeZeroClients = amtFilter in setOf(
            VenAmountFilter.ZERO, VenAmountFilter.LT_5K, VenAmountFilter.LT_10K, VenAmountFilter.CUSTOM
        )
        if (includeZeroClients) {
            for (cl in currentClients) {
                val code = cl.code.uppercase(Locale.ROOT)
                if (!salesByClient.containsKey(code)) {
                    allGroups.add(
                        VentasClientGroup(
                            clientCode = code,
                            clientName = cl.name,
                            oTot = 0.0, rTot = 0.0,
                            oRef = 0.0, rRef = 0.0,
                            oMan = 0.0, rMan = 0.0,
                            oDes = 0.0, rDes = 0.0,
                            oLub = 0.0, rLub = 0.0,
                            branches = emptyList()
                        )
                    )
                }
            }
        }

        val filtered = allGroups.filter { g ->
            val matchesQuery = q.isEmpty() || TextFormatters.norm(
                "${g.clientCode} ${g.clientName} ${g.branches.joinToString(" ") { it.branch }}"
            ).contains(q)
            if (!matchesQuery) return@filter false

            when (amtFilter) {
                VenAmountFilter.ALL -> true
                VenAmountFilter.ZERO -> g.rTot <= 0.001
                VenAmountFilter.LT_5K -> g.rTot < 5_000.0
                VenAmountFilter.LT_10K -> g.rTot < 10_000.0
                VenAmountFilter.GT_50K -> g.rTot > 50_000.0
                VenAmountFilter.CUSTOM -> when (customOp) {
                    VenCustomOp.LT -> g.rTot < customVal
                    VenCustomOp.LTE -> g.rTot <= customVal
                    VenCustomOp.GT -> g.rTot > customVal
                    VenCustomOp.GTE -> g.rTot >= customVal
                }
            }
        }.sortedByDescending { it.rTot }

        val totObj = filtered.sumOf { it.oTot }
        val totFac = filtered.sumOf { it.rTot }
        return Triple(totObj, totFac, filtered)
    }

    fun buildVentasReportXlsxBytes(groups: List<VentasClientGroup>, filterLabel: String): ByteArray {
        val period = getVentasPeriodLabel()
        val sig = getActiveUserSignature()

        val resumenHeaders = listOf(
            "Código", "Cliente", "Sucursales", "Facturado", "Objetivo", "Avance %", "Falta",
            "Refacciones", "Mantenimiento", "Desgaste", "Lubricante"
        )
        val resumenRows = ArrayList<List<XlsxCell>>()
        resumenRows.add(listOf(XlsxCell("Reporte de Ventas · $filterLabel · Período: $period", isBold = true)))
        resumenRows.add(emptyList())
        resumenRows.add(resumenHeaders.map { XlsxCell(it, isHeader = true) })
        groups.forEach { g ->
            val pct = pctInt(g.rTot, g.oTot)
            val falta = (g.oTot - g.rTot).coerceAtLeast(0.0)
            resumenRows.add(
                listOf(
                    XlsxCell(g.clientCode),
                    XlsxCell(g.clientName),
                    XlsxCell(g.branches.size.toString(), isNumber = true),
                    XlsxCell(String.format(Locale.US, "%.2f", g.rTot), isNumber = true),
                    XlsxCell(String.format(Locale.US, "%.2f", g.oTot), isNumber = true),
                    XlsxCell("$pct%"),
                    XlsxCell(String.format(Locale.US, "%.2f", falta), isNumber = true),
                    XlsxCell(String.format(Locale.US, "%.2f", g.rRef), isNumber = true),
                    XlsxCell(String.format(Locale.US, "%.2f", g.rMan), isNumber = true),
                    XlsxCell(String.format(Locale.US, "%.2f", g.rDes), isNumber = true),
                    XlsxCell(String.format(Locale.US, "%.2f", g.rLub), isNumber = true)
                )
            )
        }
        val totFac = groups.sumOf { it.rTot }
        val totObj = groups.sumOf { it.oTot }
        resumenRows.add(
            listOf(
                XlsxCell("TOTAL", isBold = true),
                XlsxCell("${groups.size} clientes", isBold = true),
                XlsxCell(groups.sumOf { it.branches.size }.toString(), isNumber = true, isBold = true),
                XlsxCell(String.format(Locale.US, "%.2f", totFac), isNumber = true, isBold = true),
                XlsxCell(String.format(Locale.US, "%.2f", totObj), isNumber = true, isBold = true),
                XlsxCell("${pctInt(totFac, totObj)}%", isBold = true),
                XlsxCell(String.format(Locale.US, "%.2f", (totObj - totFac).coerceAtLeast(0.0)), isNumber = true, isBold = true),
                XlsxCell(String.format(Locale.US, "%.2f", groups.sumOf { it.rRef }), isNumber = true, isBold = true),
                XlsxCell(String.format(Locale.US, "%.2f", groups.sumOf { it.rMan }), isNumber = true, isBold = true),
                XlsxCell(String.format(Locale.US, "%.2f", groups.sumOf { it.rDes }), isNumber = true, isBold = true),
                XlsxCell(String.format(Locale.US, "%.2f", groups.sumOf { it.rLub }), isNumber = true, isBold = true)
            )
        )
        SpreadsheetEngine.appendAuditRows(resumenRows, resumenHeaders.size, sig)

        val detHeaders = listOf("Código", "Cliente", "Sucursal", "Facturado", "Objetivo", "Avance %", "Refacciones", "Mantenimiento", "Desgaste", "Lubricante")
        val detRows = ArrayList<List<XlsxCell>>()
        detRows.add(detHeaders.map { XlsxCell(it, isHeader = true) })
        groups.forEach { g ->
            g.branches.forEach { b ->
                detRows.add(
                    listOf(
                        XlsxCell(g.clientCode),
                        XlsxCell(g.clientName),
                        XlsxCell(b.branch),
                        XlsxCell(String.format(Locale.US, "%.2f", b.rTot), isNumber = true),
                        XlsxCell(String.format(Locale.US, "%.2f", b.oTot), isNumber = true),
                        XlsxCell("${pctInt(b.rTot, b.oTot)}%"),
                        XlsxCell(String.format(Locale.US, "%.2f", b.rRef), isNumber = true),
                        XlsxCell(String.format(Locale.US, "%.2f", b.rMan), isNumber = true),
                        XlsxCell(String.format(Locale.US, "%.2f", b.rDes), isNumber = true),
                        XlsxCell(String.format(Locale.US, "%.2f", b.rLub), isNumber = true)
                    )
                )
            }
        }
        SpreadsheetEngine.appendAuditRows(detRows, detHeaders.size, sig)

        return SpreadsheetEngine.writeXlsxBytes(
            listOf(
                XlsxSheet("Resumen_Clientes", resumenRows),
                XlsxSheet("Detalle_Sucursales", detRows)
            )
        )
    }

    fun computeDesgloseGroups(
        clientFilter: String,
        catFilter: DesgloseCatFilter,
        stateFilter: String,
        sortField: DesgloseSortField,
        sortDesc: Boolean
    ): List<DesgloseClientGroup> {
        val rawRows = salesDesglose.value
        val byClient = LinkedHashMap<String, MutableList<SalesDesgloseEntity>>()
        for (r in rawRows) {
            if (clientFilter != "ALL" && !r.clientCode.equals(clientFilter, ignoreCase = true)) continue
            if (stateFilter != "ALL" && !r.state.equals(stateFilter, ignoreCase = true)) continue
            byClient.getOrPut(r.clientCode) { ArrayList() }.add(r)
        }
        val groups = byClient.mapNotNull { (code, rows) ->
            val v2w = rows.sumOf { it.bgp2w }
            val v3w = rows.sumOf { it.bgp3w }
            val vAdv = rows.sumOf { it.advance }
            val vBgo = rows.sumOf { it.bgo }
            val filteredTotal = when (catFilter) {
                DesgloseCatFilter.ALL -> v2w + v3w + vAdv + vBgo
                DesgloseCatFilter.BGP2W -> v2w
                DesgloseCatFilter.BGP3W -> v3w
                DesgloseCatFilter.ADVANCE -> vAdv
                DesgloseCatFilter.BGO -> vBgo
            }
            if (catFilter != DesgloseCatFilter.ALL && filteredTotal <= 0.001) return@mapNotNull null
            DesgloseClientGroup(
                clientCode = code,
                clientName = rows.first().clientName,
                state = rows.first().state.ifBlank { "SIN ESTADO" },
                bgp2w = v2w,
                bgp3w = v3w,
                advance = vAdv,
                bgo = vBgo,
                total = v2w + v3w + vAdv + vBgo,
                branches = rows
            )
        }

        val comparator = compareBy<DesgloseClientGroup> { g ->
            when (sortField) {
                DesgloseSortField.TOTAL -> g.total
                DesgloseSortField.BGP2W -> g.bgp2w
                DesgloseSortField.BGP3W -> g.bgp3w
                DesgloseSortField.ADVANCE -> g.advance
                DesgloseSortField.BGO -> g.bgo
            }
        }
        return if (sortDesc) groups.sortedWith(comparator.reversed()) else groups.sortedWith(comparator)
    }

    fun buildDesgloseXlsxBytes(groups: List<DesgloseClientGroup>, expandBranches: Boolean): ByteArray {
        val headers = listOf("Código", "Cliente", "Sucursal", "Estado", "BGP 2W", "BGP 3W", "ADVANCE", "BGO", "Total")
        val rows = ArrayList<List<XlsxCell>>()
        rows.add(listOf(XlsxCell("Desglose BGP / BGO · Período: ${getVentasPeriodLabel()}", isBold = true)))
        rows.add(emptyList())
        rows.add(headers.map { XlsxCell(it, isHeader = true) })

        groups.forEach { g ->
            rows.add(
                listOf(
                    XlsxCell(g.clientCode, isBold = expandBranches && g.branches.size > 1),
                    XlsxCell(g.clientName, isBold = expandBranches && g.branches.size > 1),
                    XlsxCell(if (g.branches.size > 1) "${g.branches.size} sucursales" else g.branches.firstOrNull()?.branch ?: "PRINCIPAL"),
                    XlsxCell(g.state),
                    XlsxCell(String.format(Locale.US, "%.2f", g.bgp2w), isNumber = true),
                    XlsxCell(String.format(Locale.US, "%.2f", g.bgp3w), isNumber = true),
                    XlsxCell(String.format(Locale.US, "%.2f", g.advance), isNumber = true),
                    XlsxCell(String.format(Locale.US, "%.2f", g.bgo), isNumber = true),
                    XlsxCell(String.format(Locale.US, "%.2f", g.total), isNumber = true, isBold = true)
                )
            )
            if (expandBranches && g.branches.size > 1) {
                g.branches.forEach { b ->
                    val bt = b.bgp2w + b.bgp3w + b.advance + b.bgo
                    rows.add(
                        listOf(
                            XlsxCell(g.clientCode),
                            XlsxCell("  ↳ ${g.clientName}"),
                            XlsxCell(b.branch),
                            XlsxCell(b.state),
                            XlsxCell(String.format(Locale.US, "%.2f", b.bgp2w), isNumber = true),
                            XlsxCell(String.format(Locale.US, "%.2f", b.bgp3w), isNumber = true),
                            XlsxCell(String.format(Locale.US, "%.2f", b.advance), isNumber = true),
                            XlsxCell(String.format(Locale.US, "%.2f", b.bgo), isNumber = true),
                            XlsxCell(String.format(Locale.US, "%.2f", bt), isNumber = true)
                        )
                    )
                }
            }
        }
        rows.add(
            listOf(
                XlsxCell("TOTAL", isBold = true),
                XlsxCell("${groups.size} clientes", isBold = true),
                XlsxCell("", isBold = true),
                XlsxCell("", isBold = true),
                XlsxCell(String.format(Locale.US, "%.2f", groups.sumOf { it.bgp2w }), isNumber = true, isBold = true),
                XlsxCell(String.format(Locale.US, "%.2f", groups.sumOf { it.bgp3w }), isNumber = true, isBold = true),
                XlsxCell(String.format(Locale.US, "%.2f", groups.sumOf { it.advance }), isNumber = true, isBold = true),
                XlsxCell(String.format(Locale.US, "%.2f", groups.sumOf { it.bgo }), isNumber = true, isBold = true),
                XlsxCell(String.format(Locale.US, "%.2f", groups.sumOf { it.total }), isNumber = true, isBold = true)
            )
        )
        SpreadsheetEngine.appendAuditRows(rows, headers.size, getActiveUserSignature())
        return SpreadsheetEngine.writeXlsxBytes(listOf(XlsxSheet("Desglose_BGP_BGO", rows)))
    }

    // ==================== 5. CLIENTES (LINKED TO VENTAS) ====================

    fun getLinkedClientMetrics(): List<LinkedClientMetric> {
        val salesByCode = sales.value.groupBy { it.clientCode.uppercase(Locale.ROOT) }
        return clients.value.map { cl ->
            val rows = salesByCode[cl.code.uppercase(Locale.ROOT)].orEmpty()
            val hasSales = rows.isNotEmpty()
            val fact = if (hasSales) rows.sumOf { it.rTot } else cl.monthlyAvg
            val obj = if (hasSales) rows.sumOf { it.oTot } else 0.0
            val falta = (obj - fact).coerceAtLeast(0.0)
            val pct = if (obj > 0.0) pctInt(fact, obj) else 0
            LinkedClientMetric(
                client = cl,
                facturado = fact,
                objetivo = obj,
                falta = falta,
                pct = pct,
                branchCount = rows.size,
                hasSalesData = hasSales
            )
        }
    }

    fun appendClientWithOptionalName(rawCode: String, rawName: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repo.appendClientWithOptionalName(rawCode, rawName, clients.value)
            res.onSuccess { (c, wasUpdate) ->
                notifyToast(if (wasUpdate) "Nombre actualizado: ${c.code} - ${c.name}" else "Anexado y ordenado: ${c.code} - ${c.name}")
                onSuccess()
            }.onFailure { err ->
                notifyToast(err.message ?: "No se pudo anexar el cliente")
            }
        }
    }

    fun saveMasterClientsBulk(rawText: String) {
        viewModelScope.launch {
            val res = repo.saveMasterClientsBulk(rawText, clients.value)
            res.onSuccess { count ->
                notifyToast("Guardados y ordenados: $count clientes")
            }.onFailure { err ->
                notifyToast(err.message ?: "No se pudo guardar el listado")
            }
        }
    }

    fun resetDefaultClients() {
        viewModelScope.launch {
            repo.resetDefaultClients()
            notifyToast("Restaurados 63 clientes de Alberto")
        }
    }

    fun pctInt(actual: Double, target: Double): Int =
        if (target > 0.0) ((actual / target) * 100.0).roundToInt() else 0
}
