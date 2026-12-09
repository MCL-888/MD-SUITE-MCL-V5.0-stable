package com.example

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.export.ShareExportHelper
import com.example.ui.AppThemeMode
import com.example.ui.MdSuiteViewModel
import com.example.ui.MdTab
import com.example.ui.components.AppInfoDialog
import com.example.ui.components.ImagePreviewModal
import com.example.ui.components.MdSuiteTopBar
import com.example.ui.screens.CargaScreen
import com.example.ui.screens.ClientesScreen
import com.example.ui.screens.CobranzaScreen
import com.example.ui.screens.EnviosScreen
import com.example.ui.screens.ExistenciasScreen
import com.example.ui.screens.LoginGateScreen
import com.example.ui.screens.VentasScreen
import com.example.ui.theme.MdSuiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val vm: MdSuiteViewModel = viewModel()
            val themeMode by vm.themeMode.collectAsStateWithLifecycle()
            val isDarkTheme = when (themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.AUTO -> isSystemInDarkTheme()
            }
            DisposableEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
                onDispose {}
            }
            MdSuiteTheme(darkTheme = isDarkTheme) {
                MdSuiteApp(
                    viewModel = vm,
                    themeMode = themeMode,
                    isDarkTheme = isDarkTheme
                )
            }
        }
    }
}

private data class NavDest(
    val tab: MdTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val MD_DESTINATIONS = listOf(
    NavDest(MdTab.EXISTENCIAS, Icons.Filled.Search, Icons.Outlined.Search),
    NavDest(MdTab.COBRANZA, Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    NavDest(MdTab.ENVIOS, Icons.Filled.LocalShipping, Icons.Outlined.LocalShipping),
    NavDest(MdTab.VENTAS, Icons.Filled.BarChart, Icons.Outlined.BarChart),
    NavDest(MdTab.CLIENTES, Icons.Filled.Groups, Icons.Outlined.Groups),
    NavDest(MdTab.CARGAS, Icons.Filled.CloudUpload, Icons.Outlined.CloudUpload)
)

@Composable
fun MdSuiteApp(
    viewModel: MdSuiteViewModel = viewModel(),
    themeMode: AppThemeMode = AppThemeMode.AUTO,
    isDarkTheme: Boolean = isSystemInDarkTheme()
) {
    val colors = MdSuiteTheme.colors
    val context = LocalContext.current

    val authLoaded by viewModel.authLoaded.collectAsStateWithLifecycle()
    val authProfile by viewModel.authProfile.collectAsStateWithLifecycle()
    val suggestedNextMdus by viewModel.suggestedNextMdus.collectAsStateWithLifecycle()
    val demoRemMinutes by viewModel.demoRemainingMinutes.collectAsStateWithLifecycle()

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val inventory by viewModel.inventory.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val imagePreview by viewModel.imagePreview.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showAppInfo by remember { mutableStateOf(false) }
    var pendingSavePageIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isAuthenticated = authProfile.isSessionActive()

    // Gate behind Login / Activation / Demo 2h when not signed in
    if (!authLoaded) {
        Box(modifier = Modifier.fillMaxSize().background(colors.bg))
        return
    }

    if (!isAuthenticated) {
        Scaffold(
            containerColor = colors.bg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                LoginGateScreen(viewModel = viewModel)
            }
        }
        return
    }

    // System Back returns to default Existencias tab from any secondary tab
    BackHandler(enabled = selectedTab != MdTab.EXISTENCIAS) {
        viewModel.selectTab(MdTab.EXISTENCIAS)
    }

    val savePngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val bmp = imagePreview?.bitmaps?.getOrNull(pendingSavePageIndex)
        if (uri != null && bmp != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                viewModel.notifyToast("Imagen PNG guardada")
            }.onFailure {
                viewModel.notifyToast("Error al guardar imagen PNG")
            }
        }
    }

    imagePreview?.let { imgState ->
        ImagePreviewModal(
            state = imgState,
            onShareAllPng = {
                ShareExportHelper.shareMultipleBitmapsPng(context, imgState.bitmaps, imgState.fileBaseName)
            },
            onSharePdf = {
                ShareExportHelper.sharePdfFromBitmaps(context, imgState.bitmaps, imgState.fileBaseName)
            },
            onSavePagePng = { pageIdx ->
                pendingSavePageIndex = pageIdx
                val suffix = if (imgState.bitmaps.size > 1) "_P${pageIdx + 1}" else ""
                savePngLauncher.launch("${imgState.fileBaseName}$suffix.png")
            },
            onDismiss = { viewModel.dismissImagePreview() }
        )
    }

    if (showAppInfo) {
        AppInfoDialog(
            clientCount = clients.size,
            inventoryCount = inventory.size,
            authProfile = authProfile,
            suggestedNextMdus = suggestedNextMdus,
            themeMode = themeMode,
            onThemeModeChange = { viewModel.setThemeMode(it) },
            onLogout = { viewModel.logoutCurrentUserSession() },
            onGenerateKey = { name, email, user, onResult ->
                viewModel.generateAdminActivationKey(name, email, user, onResult)
            },
            onCopyText = { text, toastMsg ->
                ShareExportHelper.copyPlainText(context, "Llave Refacciones MD", text)
                viewModel.notifyToast(toastMsg)
            },
            onShareWa = { text ->
                ShareExportHelper.shareTextViaAndroidMenu(context, text, "Llave de Activación · Refacciones MD")
            },
            onToast = { viewModel.notifyToast(it) },
            onDismiss = { showAppInfo = false }
        )
    }

    val activeUserBadge = remember(authProfile, demoRemMinutes) {
        when {
            authProfile.isDemo -> "DEMO · $demoRemMinutes min"
            authProfile.username.isNotBlank() -> authProfile.username
            else -> "Local"
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            containerColor = colors.bg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column {
                    MdSuiteTopBar(
                        clientCount = clients.size,
                        activeUserBadge = activeUserBadge,
                        isWideScreen = isWideScreen,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = { viewModel.toggleLightDark(isDarkTheme) },
                        onClientsClick = { viewModel.selectTab(MdTab.CLIENTES) },
                        onInfoClick = { showAppInfo = true }
                    )
                    if (isBusy) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.cyan,
                            trackColor = colors.navySecondary
                        )
                    }
                }
            },
            bottomBar = {
                if (!isWideScreen) {
                    Column {
                        HorizontalDivider(color = colors.border, thickness = 1.dp)
                        NavigationBar(
                            containerColor = colors.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            MD_DESTINATIONS.forEach { dest ->
                                val selected = selectedTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.tab.label,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.tab.label,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = colors.primaryBlue,
                                        selectedTextColor = colors.primaryBlue,
                                        indicatorColor = colors.cyanSoft,
                                        unselectedIconColor = colors.mutedText,
                                        unselectedTextColor = colors.mutedText
                                    ),
                                    modifier = Modifier.testTag("nav_bar_${dest.tab.routeId}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = colors.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        MD_DESTINATIONS.forEach { dest ->
                            val selected = selectedTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.tab.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colors.primaryBlue,
                                    selectedTextColor = colors.primaryBlue,
                                    indicatorColor = colors.cyanSoft,
                                    unselectedIconColor = colors.mutedText,
                                    unselectedTextColor = colors.mutedText
                                ),
                                modifier = Modifier.testTag("nav_rail_${dest.tab.routeId}")
                            )
                        }
                    }
                    VerticalDivider(color = colors.border, thickness = 1.dp)
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (selectedTab) {
                        MdTab.EXISTENCIAS -> ExistenciasScreen(viewModel, isWideScreen)
                        MdTab.COBRANZA -> CobranzaScreen(viewModel, isWideScreen)
                        MdTab.ENVIOS -> EnviosScreen(viewModel, isWideScreen)
                        MdTab.VENTAS -> VentasScreen(viewModel, isWideScreen)
                        MdTab.CLIENTES -> ClientesScreen(viewModel, isWideScreen)
                        MdTab.CARGAS -> CargaScreen(viewModel, isWideScreen)
                    }
                }
            }
        }
    }
}
