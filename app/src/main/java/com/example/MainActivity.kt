package com.example

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.auth.onGoogleSignInClicked
import com.example.data.ActivationPreferences
import com.example.data.DaftarLedger
import com.example.data.DaftarRepository
import com.example.data.EffectiveAccess
import com.example.data.LicensingConfig
import com.example.data.LicensingConstants
import com.example.data.LicensingRepository
import com.example.data.PendingRegistration
import com.example.data.RedeemResult
import com.example.data.ThemePreferences
import com.example.data.UiState
import com.example.ui.CartUiState
import com.example.ui.DaftarRoute
import com.example.ui.DaftarViewModel
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.OwnerPasswordDialog
import com.example.ui.components.PosIcons
import com.example.ui.components.PosSoundEffects
import com.example.ui.components.ReceiptDialog
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.ActivationAdminScreen
import com.example.ui.screens.ActivationScreen
import com.example.ui.screens.AuditLogScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CompleteRegistrationScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InvoicesScreen
import com.example.ui.screens.NewVoucherDialog
import com.example.ui.screens.PartiesScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.PurchasesScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VouchersScreen
import com.example.ui.theme.AppColorPalette
import com.example.ui.theme.DaftarTheme
import com.example.ui.theme.DaftarThemeTokens
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Prevent restarting from scratch when tapped from launcher after installer / duplicate task
        if (!isTaskRoot &&
            intent?.hasCategory(Intent.CATEGORY_LAUNCHER) == true &&
            intent.action == Intent.ACTION_MAIN
        ) {
            finish()
            return
        }
        enableEdgeToEdge()
        PosSoundEffects.init(applicationContext)
        val themePrefs = ThemePreferences(applicationContext)
        val activationPrefs = ActivationPreferences(applicationContext)
        setContent {
            val themeMode by themePrefs.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val accentPalette by themePrefs.accentPalette.collectAsStateWithLifecycle(initialValue = AppColorPalette.EMERALD)
            val fontScale by themePrefs.fontScale.collectAsStateWithLifecycle(initialValue = 1.0f)
            val cameraFabPosition by themePrefs.cameraFabPosition.collectAsStateWithLifecycle(initialValue = null)
            val bottomBarRoutes by themePrefs.bottomBarRoutes.collectAsStateWithLifecycle(
                initialValue = ThemePreferences.DefaultBottomBarRoutes,
            )
            val scope = rememberCoroutineScope()
            DaftarTheme(themeMode = themeMode, accentPalette = accentPalette, fontScale = fontScale) {
                DaftarAppRoot(
                    themeMode = themeMode,
                    onThemeModeChange = { mode -> scope.launch { themePrefs.setThemeMode(mode) } },
                    accentPalette = accentPalette,
                    onAccentPaletteChange = { palette -> scope.launch { themePrefs.setAccentPalette(palette) } },
                    fontScale = fontScale,
                    onFontScaleChange = { scale -> scope.launch { themePrefs.setFontScale(scale) } },
                    cameraFabPosition = cameraFabPosition,
                    onCameraFabPositionChange = { fx, fy ->
                        scope.launch { themePrefs.setCameraFabPosition(fx, fy) }
                    },
                    bottomBarRoutes = bottomBarRoutes,
                    onBottomBarRoutesChange = { routes ->
                        scope.launch { themePrefs.setBottomBarRoutes(routes) }
                    },
                    onResetBottomBarRoutes = {
                        scope.launch { themePrefs.resetBottomBarRoutes() }
                    },
                    activationPrefs = activationPrefs,
                )
            }
        }
    }
}

@Composable
private fun DaftarAppRoot(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    accentPalette: AppColorPalette,
    onAccentPaletteChange: (AppColorPalette) -> Unit,
    fontScale: Float,
    onFontScaleChange: (Float) -> Unit,
    cameraFabPosition: Pair<Float, Float>?,
    onCameraFabPositionChange: (Float, Float) -> Unit,
    bottomBarRoutes: List<DaftarRoute>,
    onBottomBarRoutesChange: (List<DaftarRoute>) -> Unit,
    onResetBottomBarRoutes: () -> Unit,
    activationPrefs: ActivationPreferences,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isSessionUnlocked by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val auth = Firebase.auth
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null || !isSessionUnlocked) {
        AuthScreen(
            onAuthSuccess = {
                isSessionUnlocked = true
                currentUser = Firebase.auth.currentUser
                scope.launch {
                    activationPrefs.setAppSessionUnlocked(true)
                }
            },
        )
    } else {
        key(user.uid) {
            val databaseId = stringResource(R.string.firestore_database_id)
            val licensingRepo = remember(user.uid, databaseId) {
                LicensingRepository(FirebaseFirestore.getInstance(databaseId))
            }
            val config by remember(licensingRepo) { licensingRepo.observeConfig() }
                .collectAsStateWithLifecycle(initialValue = LicensingConfig())
            val cloudLicense by remember(licensingRepo, user.uid) { licensingRepo.observeMyLicense(user.uid) }
                .collectAsStateWithLifecycle(initialValue = null)
            val localStatus by activationPrefs.status.collectAsStateWithLifecycle(initialValue = null)
            var deviceId by rememberSaveable { mutableStateOf("") }
            var pendingRegState by remember { mutableStateOf<PendingRegistration?>(null) }
            var regCompletedLocally by remember { mutableStateOf(false) }
            var regCheckDone by remember { mutableStateOf(false) }
            var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }

            LaunchedEffect(user.uid) {
                val dev = activationPrefs.getOrCreateDeviceId()
                deviceId = dev
                val pending = activationPrefs.getPendingRegistration()
                val doneLocal = activationPrefs.isRegistrationCompleted(user.uid)
                val isAdmin = LicensingConstants.isAdminEmail(user.email)
                if (pending != null && pending.isComplete) {
                    pendingRegState = pending
                    regCompletedLocally = true
                    activationPrefs.markRegistrationCompleted(user.uid)
                    activationPrefs.saveAccountCredential(
                        uid = user.uid,
                        username = pending.ownerName,
                        passwordHash = pending.passwordHash,
                        shopName = pending.shopName,
                        phone = pending.phone,
                        email = pending.email.ifBlank { user.email.orEmpty() },
                    )
                    activationPrefs.clearPendingRegistration()
                    if (!isAdmin) {
                        activationPrefs.ensureLocalTrialStarted()
                    }
                    // Enter the app immediately without blocking on remote Firestore/Auth network calls
                    regCheckDone = true
                    launch {
                        runCatching {
                            withTimeoutOrNull(10_000L) {
                                user.updateProfile(
                                    userProfileChangeRequest { displayName = pending.ownerName },
                                ).await()
                            }
                        }
                        if (!isAdmin) {
                            withTimeoutOrNull(12_000L) {
                                licensingRepo.ensureLicenseRegistered(
                                    email = pending.email.ifBlank { user.email.orEmpty() },
                                    shopName = pending.shopName,
                                    ownerName = pending.ownerName,
                                    phone = pending.phone,
                                    deviceId = dev,
                                )
                            }
                        }
                    }
                } else {
                    regCompletedLocally = doneLocal
                    if (!isAdmin) {
                        activationPrefs.ensureLocalTrialStarted()
                    }
                    // Enter the app immediately without blocking on remote Firestore network calls
                    regCheckDone = true
                    if (!isAdmin) {
                        launch {
                            withTimeoutOrNull(12_000L) {
                                licensingRepo.ensureLicenseRegistered(
                                    email = user.email.orEmpty(),
                                    shopName = "",
                                    deviceId = dev,
                                )
                            }
                        }
                    }
                }
            }

            val redeemCode: suspend (String) -> String? = { raw ->
                val normalized = raw.trim()
                val reg = pendingRegState
                when (val cloudResult = licensingRepo.tryRedeemCloudCode(
                    plainCode = normalized,
                    email = reg?.email?.ifBlank { user.email.orEmpty() }
                        ?: cloudLicense?.email?.ifBlank { user.email.orEmpty() }
                        ?: user.email.orEmpty(),
                    shopName = reg?.shopName?.ifBlank { cloudLicense?.shopName.orEmpty() }
                        ?: cloudLicense?.shopName.orEmpty(),
                    ownerName = reg?.ownerName?.ifBlank { cloudLicense?.ownerName.orEmpty() }
                        ?: cloudLicense?.ownerName.orEmpty(),
                    phone = reg?.phone?.ifBlank { cloudLicense?.phone.orEmpty() }
                        ?: cloudLicense?.phone.orEmpty(),
                    deviceId = deviceId,
                )) {
                    is RedeemResult.Success -> {
                        activationPrefs.activateWithPlan(cloudResult.plan, cloudResult.expiresAtMillis.takeIf { it > 0L })
                        null
                    }
                    is RedeemResult.Error -> cloudResult.message
                    null -> {
                        val masterHash = config.masterCodeHash
                        if (masterHash.isNotBlank() && activationPrefs.activateWithCode(
                                input = normalized,
                                expectedHash = masterHash,
                                plan = config.defaultPlanEnum,
                            )
                        ) {
                            null
                        } else {
                            "كود التفعيل غير صحيح"
                        }
                    }
                }
            }

            val status = localStatus
            if (status == null || deviceId.isBlank() || !regCheckDone) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                val access = EffectiveAccess.compute(
                    userEmail = user.email,
                    deviceId = deviceId,
                    config = config,
                    cloudLicense = cloudLicense,
                    localStatus = status,
                    nowMillis = nowMillis,
                )

                // Lightweight 1-second ticker only while on active trial so countdown stays live
                LaunchedEffect(access.isTrial, access.expiresAtMillis) {
                    if (access.isTrial && access.expiresAtMillis > 0L) {
                        while (System.currentTimeMillis() <= access.expiresAtMillis + 1500L) {
                            nowMillis = System.currentTimeMillis()
                            delay(1000L)
                        }
                        nowMillis = System.currentTimeMillis()
                    }
                }

                if (!access.allowed) {
                    ActivationScreen(
                        access = access,
                        userEmail = user.email,
                        onActivateCode = redeemCode,
                        onSignOut = { signOutUser(credentialManager, scope) },
                    )
                } else {
                    DaftarShell(
                        currentUserId = user.uid,
                        userEmail = user.email,
                        userDisplayName = user.displayName,
                        initialRegistration = pendingRegState,
                        regCompletedLocally = regCompletedLocally,
                        activationPrefs = activationPrefs,
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                        accentPalette = accentPalette,
                        onAccentPaletteChange = onAccentPaletteChange,
                        fontScale = fontScale,
                        onFontScaleChange = onFontScaleChange,
                        cameraFabPosition = cameraFabPosition,
                        onCameraFabPositionChange = onCameraFabPositionChange,
                        bottomBarRoutes = bottomBarRoutes,
                        onBottomBarRoutesChange = onBottomBarRoutesChange,
                        onResetBottomBarRoutes = onResetBottomBarRoutes,
                        access = access,
                        nowMillis = nowMillis,
                        licensingRepo = licensingRepo,
                        licensingConfig = config,
                        onActivateCode = redeemCode,
                        onLockSession = { isSessionUnlocked = false },
                    )
                }
            }
        }
    }
}

private data class NavMeta(
    val route: DaftarRoute,
    val icon: ImageVector,
    val activeIcon: ImageVector = icon,
)

private val AllNavItems = listOf(
    NavMeta(DaftarRoute.HOME, Icons.Outlined.Home, Icons.Rounded.Home),
    NavMeta(DaftarRoute.POS, PosIcons.ModernCartOutlined, PosIcons.ModernCartFilled),
    NavMeta(DaftarRoute.PRODUCTS, Icons.Outlined.Inventory2, Icons.Rounded.Inventory2),
    NavMeta(DaftarRoute.INVOICES, Icons.Outlined.ReceiptLong, Icons.Rounded.ReceiptLong),
    NavMeta(DaftarRoute.CUSTOMERS, Icons.Outlined.PeopleOutline, Icons.Rounded.People),
    NavMeta(DaftarRoute.SUPPLIERS, Icons.Outlined.LocalShipping, Icons.Rounded.LocalShipping),
    NavMeta(DaftarRoute.PURCHASES, Icons.Outlined.ShoppingBag, Icons.Rounded.ShoppingBag),
    NavMeta(DaftarRoute.VOUCHERS, Icons.Outlined.AccountBalanceWallet, Icons.Rounded.AccountBalanceWallet),
    NavMeta(DaftarRoute.ACCOUNTS, Icons.Outlined.AccountBalance, Icons.Rounded.AccountBalance),
    NavMeta(DaftarRoute.REPORTS, Icons.Outlined.BarChart, Icons.Rounded.BarChart),
    NavMeta(DaftarRoute.AUDIT_LOG, Icons.Outlined.History, Icons.Rounded.History),
    NavMeta(DaftarRoute.SETTINGS, Icons.Outlined.Settings, Icons.Rounded.Settings),
)

private fun navMetaFor(route: DaftarRoute): NavMeta =
    AllNavItems.firstOrNull { it.route == route }
        ?: NavMeta(route, Icons.Outlined.Home, Icons.Rounded.Home)

@Composable
private fun DaftarShell(
    currentUserId: String,
    userEmail: String?,
    userDisplayName: String?,
    initialRegistration: PendingRegistration?,
    regCompletedLocally: Boolean,
    activationPrefs: ActivationPreferences,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    accentPalette: AppColorPalette,
    onAccentPaletteChange: (AppColorPalette) -> Unit,
    fontScale: Float,
    onFontScaleChange: (Float) -> Unit,
    cameraFabPosition: Pair<Float, Float>?,
    onCameraFabPositionChange: (Float, Float) -> Unit,
    bottomBarRoutes: List<DaftarRoute>,
    onBottomBarRoutesChange: (List<DaftarRoute>) -> Unit,
    onResetBottomBarRoutes: () -> Unit,
    access: EffectiveAccess,
    nowMillis: Long,
    licensingRepo: LicensingRepository,
    licensingConfig: LicensingConfig,
    onActivateCode: suspend (String) -> String?,
    onLockSession: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: DaftarViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                DaftarViewModel(DaftarRepository(db), currentUserId, initialRegistration)
            }
        },
    )

    val ledgerState by viewModel.ledgerState.collectAsStateWithLifecycle()
    val auditLogState by viewModel.auditLogState.collectAsStateWithLifecycle()
    val cloudSync by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val carts by viewModel.carts.collectAsStateWithLifecycle()
    val activeCartIndex by viewModel.activeCartIndex.collectAsStateWithLifecycle()
    val totalCartItems = remember(carts) { carts.sumOf { it.itemCount } }
    val hasPurchasesInAnyCart = remember(carts) { carts.any { it.itemCount > 0 } }
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val receiptInvoice by viewModel.lastReceiptInvoice.collectAsStateWithLifecycle()
    val ownerAuthPrompt by viewModel.ownerAuthPrompt.collectAsStateWithLifecycle()
    val isNetworkConnected = rememberIsNetworkConnected()

    var localRegDone by remember(regCompletedLocally) { mutableStateOf(regCompletedLocally) }
    var currentRoute by rememberSaveable { mutableStateOf(DaftarRoute.HOME) }
    var showQuickPosScanner by remember { mutableStateOf(false) }
    var showQuickExpenseDialog by remember { mutableStateOf(false) }
    var showCloudStatusDialog by remember { mutableStateOf(false) }
    var showBottomBarCustomizer by remember { mutableStateOf(false) }
    var contentContainerSize by remember { mutableStateOf(IntSize.Zero) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val tokens = DaftarThemeTokens.colors

    val navigateTo: (DaftarRoute) -> Unit = { target ->
        if (target == DaftarRoute.POS) {
            PosSoundEffects.playCashierOpen()
            currentRoute = target
        } else if (currentRoute != target) {
            PosSoundEffects.playNavTap()
            currentRoute = target
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.toasts.collect { toast ->
            snackbarHostState.showSnackbar(toast.text)
        }
    }

    // Handle Back cleanly: close drawer -> return to Home -> keep app alive in background
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = drawerState.isClosed && currentRoute != DaftarRoute.HOME) {
        navigateTo(DaftarRoute.HOME)
    }
    BackHandler(enabled = drawerState.isClosed && currentRoute == DaftarRoute.HOME) {
        (context as? Activity)?.moveTaskToBack(true)
    }

    val cycleTheme = {
        PosSoundEffects.playNavTap()
        val next = when (themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.SYSTEM
        }
        onThemeModeChange(next)
    }

    val handleSignOut: () -> Unit = {
        PosSoundEffects.playNavTap()
        onLockSession()
        scope.launch {
            activationPrefs.setAppSessionUnlocked(false)
        }
    }

    val handleSwitchGoogleAccount: () -> Unit = {
        PosSoundEffects.playNavTap()
        onLockSession()
        scope.launch {
            activationPrefs.setAppSessionUnlocked(false)
            signOutUser(credentialManager, scope)
        }
    }

    val successLedger = (ledgerState as? UiState.Success)?.data
    val needsRegistration = successLedger != null &&
        !access.isAdmin &&
        !localRegDone &&
        initialRegistration == null &&
        successLedger.settings.ownerName.isBlank() &&
        successLedger.settings.phone.isBlank() &&
        successLedger.products.isEmpty() &&
        successLedger.invoices.isEmpty()

    if (needsRegistration && successLedger != null) {
        CompleteRegistrationScreen(
            initialShopName = successLedger.settings.shopName,
            initialOwnerName = userDisplayName.orEmpty(),
            initialPhone = successLedger.settings.phone,
            initialEmail = successLedger.settings.email.ifBlank { userEmail.orEmpty() },
            isSaving = isBusy,
            onSaveRegistration = { regShop, regOwner, regPhone, regEmail ->
                viewModel.applyRegistrationProfile(regShop, regOwner, regPhone, regEmail) {
                    localRegDone = true
                    scope.launch {
                        activationPrefs.markRegistrationCompleted(currentUserId)
                        activationPrefs.saveAccountCredential(
                            uid = currentUserId,
                            username = regOwner,
                            passwordHash = "",
                            shopName = regShop,
                            phone = regPhone,
                            email = regEmail.ifBlank { userEmail.orEmpty() },
                        )
                        activationPrefs.setAppSessionUnlocked(true)
                        runCatching {
                            Firebase.auth.currentUser?.updateProfile(
                                userProfileChangeRequest { displayName = regOwner },
                            )?.await()
                        }
                        licensingRepo.ensureLicenseRegistered(
                            email = regEmail.ifBlank { userEmail.orEmpty() },
                            shopName = regShop,
                            ownerName = regOwner,
                            phone = regPhone,
                            deviceId = access.deviceId,
                        )
                    }
                }
            },
            onSignOut = handleSwitchGoogleAccount,
        )
        return
    }

    val shopTitle = successLedger?.settings?.shopName ?: "كاشير غزة برو"

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp

        val mainContent: @Composable () -> Unit = {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.dp, tokens.line),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            val showHomeHeaderSub = currentRoute == DaftarRoute.HOME && (shopTitle.isNotBlank() || access.isTrial)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .padding(
                                        start = 10.dp,
                                        end = 10.dp,
                                        top = 8.dp,
                                        bottom = if (showHomeHeaderSub) 0.dp else 8.dp,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                if (!isWide) {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("menu_button"),
                                    ) {
                                        Icon(Icons.Outlined.Menu, contentDescription = "القائمة")
                                    }
                                }
                                Text(
                                    text = currentRoute.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = cycleTheme,
                                    modifier = Modifier.testTag("top_theme_button"),
                                ) {
                                    Icon(
                                        imageVector = if (themeMode == ThemeMode.DARK) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                        contentDescription = "تبديل المظهر",
                                    )
                                }

                                val cloudConnected = isNetworkConnected
                                val cloudPending = cloudConnected && cloudSync.hasPendingWrites
                                val cloudBg = when {
                                    !cloudConnected -> tokens.badSoft
                                    cloudPending -> tokens.warnSoft
                                    else -> tokens.goodSoft
                                }
                                val cloudFg = when {
                                    !cloudConnected -> tokens.bad
                                    cloudPending -> tokens.warn
                                    else -> tokens.good
                                }
                                val cloudIcon = when {
                                    !cloudConnected -> Icons.Outlined.CloudOff
                                    cloudPending -> Icons.Outlined.CloudSync
                                    else -> Icons.Outlined.CloudDone
                                }
                                val cloudLabel = when {
                                    !cloudConnected -> "غير متصل"
                                    cloudPending -> "مزامنة"
                                    else -> "متصل"
                                }
                                Surface(
                                    onClick = { showCloudStatusDialog = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("top_cloud_status_button"),
                                    shape = RoundedCornerShape(99.dp),
                                    color = cloudBg,
                                    border = BorderStroke(1.dp, cloudFg.copy(alpha = 0.35f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = cloudIcon,
                                            contentDescription = "حالة السحابة: $cloudLabel",
                                            tint = cloudFg,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = cloudLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cloudFg,
                                            maxLines = 1,
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { navigateTo(DaftarRoute.AUDIT_LOG) },
                                    modifier = Modifier.testTag("top_audit_log_button"),
                                ) {
                                    Icon(
                                        imageVector = if (currentRoute == DaftarRoute.AUDIT_LOG) Icons.Rounded.History else Icons.Outlined.History,
                                        contentDescription = "سجل الحركات",
                                        tint = if (currentRoute == DaftarRoute.AUDIT_LOG) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                                IconButton(
                                    onClick = { navigateTo(DaftarRoute.SETTINGS) },
                                    modifier = Modifier.testTag("top_settings_button"),
                                ) {
                                    Icon(
                                        imageVector = if (currentRoute == DaftarRoute.SETTINGS) Icons.Rounded.Settings else Icons.Outlined.Settings,
                                        contentDescription = "الإعدادات",
                                        tint = if (currentRoute == DaftarRoute.SETTINGS) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                            if (showHomeHeaderSub) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 22.dp, end = 18.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (shopTitle.isNotBlank()) {
                                        Row(
                                            modifier = Modifier.testTag("home_shop_name"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Storefront,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = shopTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (access.isTrial) {
                                        val isUrgent = (access.expiresAtMillis - nowMillis) < LicensingConstants.DAY_MS
                                        val badgeBg = if (isUrgent) tokens.badSoft else tokens.warnSoft
                                        val badgeFg = if (isUrgent) tokens.bad else tokens.warn
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(badgeBg)
                                                .border(1.dp, badgeFg.copy(alpha = 0.25f), RoundedCornerShape(99.dp))
                                                .padding(horizontal = 10.dp, vertical = 3.dp)
                                                .testTag("trial_countdown_badge"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Timer,
                                                contentDescription = null,
                                                tint = badgeFg,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = LicensingConstants.formatCountdown(access.expiresAtMillis, nowMillis),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = badgeFg,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = tokens.line)
                        }
                    }
                },
                bottomBar = {
                    if (!isWide) {
                        DaftarBottomBar(
                            bottomBarRoutes = bottomBarRoutes,
                            carts = carts,
                            activeCartIndex = activeCartIndex,
                            hasPurchasesInAnyCart = hasPurchasesInAnyCart,
                            currentRoute = currentRoute,
                            onSelect = navigateTo,
                            onOpenCustomizer = { showBottomBarCustomizer = true },
                        )
                    }
                },
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(99.dp),
                            containerColor = MaterialTheme.colorScheme.onSurface,
                            contentColor = MaterialTheme.colorScheme.surface,
                        )
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .onSizeChanged { contentContainerSize = it },
                ) {
                    when (val state = ledgerState) {
                        is UiState.Loading -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("جاري تحميل دفتر المحل...", color = tokens.muted)
                            }
                        }
                        is UiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("تعذّر تحميل البيانات", style = MaterialTheme.typography.titleMedium, color = tokens.bad)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(state.message, style = MaterialTheme.typography.bodyMedium, color = tokens.muted, textAlign = TextAlign.Center)
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(onClick = handleSignOut) { Text("إعادة تسجيل الدخول") }
                            }
                        }
                        is UiState.Success -> {
                            val ledger: DaftarLedger = state.data
                            AnimatedContent(
                                targetState = currentRoute,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(210)) togetherWith fadeOut(animationSpec = tween(150))
                                },
                                label = "route_transition",
                            ) { targetRoute ->
                                when (targetRoute) {
                                    DaftarRoute.HOME -> HomeScreen(
                                        ledger = ledger,
                                        onNavigate = navigateTo,
                                        onOpenReceipt = { viewModel.showReceipt(it) },
                                        onRecordExpense = { showQuickExpenseDialog = true },
                                    )
                                    DaftarRoute.POS -> PosScreen(
                                        ledger = ledger,
                                        cart = cart,
                                        viewModel = viewModel,
                                        isBusy = isBusy,
                                        isExternalOverlayOpen = showQuickPosScanner || showQuickExpenseDialog || showCloudStatusDialog || showBottomBarCustomizer || receiptInvoice != null || ownerAuthPrompt != null,
                                        onGoToProducts = { navigateTo(DaftarRoute.PRODUCTS) },
                                    )
                                    DaftarRoute.PRODUCTS -> ProductsScreen(ledger = ledger, viewModel = viewModel, isBusy = isBusy)
                                    DaftarRoute.INVOICES -> InvoicesScreen(ledger = ledger, viewModel = viewModel, onOpenReceipt = { viewModel.showReceipt(it) })
                                    DaftarRoute.CUSTOMERS -> PartiesScreen(ledger = ledger, viewModel = viewModel, isSupplier = false, isBusy = isBusy)
                                    DaftarRoute.SUPPLIERS -> PartiesScreen(ledger = ledger, viewModel = viewModel, isSupplier = true, isBusy = isBusy)
                                    DaftarRoute.PURCHASES -> PurchasesScreen(ledger = ledger, viewModel = viewModel, isBusy = isBusy)
                                    DaftarRoute.VOUCHERS -> VouchersScreen(ledger = ledger, viewModel = viewModel, isBusy = isBusy)
                                    DaftarRoute.ACCOUNTS -> AccountsScreen(ledger = ledger, viewModel = viewModel, isBusy = isBusy)
                                    DaftarRoute.REPORTS -> ReportsScreen(ledger = ledger)
                                    DaftarRoute.AUDIT_LOG -> AuditLogScreen(
                                        auditLogState = auditLogState,
                                        ledger = ledger,
                                        onNotify = { viewModel.notify(it) },
                                    )
                                    DaftarRoute.SETTINGS -> SettingsScreen(
                                        ledger = ledger,
                                        viewModel = viewModel,
                                        currentUserId = currentUserId,
                                        userDisplayName = userDisplayName,
                                        userEmail = userEmail,
                                        themeMode = themeMode,
                                        onThemeModeChange = onThemeModeChange,
                                        accentPalette = accentPalette,
                                        onAccentPaletteChange = onAccentPaletteChange,
                                        fontScale = fontScale,
                                        onFontScaleChange = onFontScaleChange,
                                        access = access,
                                        licensingRepo = licensingRepo,
                                        onActivateCode = onActivateCode,
                                        onOpenAdminPanel = if (access.isAdmin) {
                                            { navigateTo(DaftarRoute.ADMIN_LICENSES) }
                                        } else null,
                                        onSignOut = handleSignOut,
                                        isBusy = isBusy,
                                    )
                                    DaftarRoute.ADMIN_LICENSES -> if (access.isAdmin) {
                                        ActivationAdminScreen(
                                            licensingRepo = licensingRepo,
                                            config = licensingConfig,
                                            onNotify = { viewModel.notify(it) },
                                        )
                                    } else {
                                        HomeScreen(
                                            ledger = ledger,
                                            onNavigate = navigateTo,
                                            onOpenReceipt = { viewModel.showReceipt(it) },
                                            onRecordExpense = { showQuickExpenseDialog = true },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (ledgerState is UiState.Success && currentRoute != DaftarRoute.ADMIN_LICENSES && currentRoute != DaftarRoute.POS) {
                        DraggableCameraFab(
                            containerSize = contentContainerSize,
                            savedPosition = cameraFabPosition,
                            onPositionSaved = onCameraFabPositionChange,
                            onClick = { showQuickPosScanner = true },
                            modifier = Modifier.align(AbsoluteAlignment.TopLeft),
                        )
                    }
                }
            }
        }

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                SidebarContent(
                    shopTitle = shopTitle,
                    isAdmin = access.isAdmin,
                    currentRoute = currentRoute,
                    onSelect = navigateTo,
                    onOpenBottomBarCustomizer = { showBottomBarCustomizer = true },
                    onToggleTheme = cycleTheme,
                    onSignOut = handleSignOut,
                    onSwitchGoogleAccount = handleSwitchGoogleAccount,
                    modifier = Modifier
                        .width(244.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surface)
                        .border(width = 1.dp, color = tokens.line),
                )
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    mainContent()
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.width(282.dp),
                    ) {
                        SidebarContent(
                            shopTitle = shopTitle,
                            isAdmin = access.isAdmin,
                            currentRoute = currentRoute,
                            onSelect = {
                                navigateTo(it)
                                scope.launch { drawerState.close() }
                            },
                            onOpenBottomBarCustomizer = {
                                scope.launch { drawerState.close() }
                                showBottomBarCustomizer = true
                            },
                            onToggleTheme = cycleTheme,
                            onSignOut = handleSignOut,
                            onSwitchGoogleAccount = handleSwitchGoogleAccount,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                },
            ) {
                mainContent()
            }
        }
    }

    receiptInvoice?.let { inv ->
        val settings = (ledgerState as? UiState.Success)?.data?.settings ?: return@let
        ReceiptDialog(
            invoice = inv,
            settings = settings,
            onDismiss = { viewModel.dismissReceipt() },
            onCopied = { viewModel.notify("تم نسخ نص الفاتورة") },
        )
    }

    if (showQuickPosScanner) {
        val ledger = (ledgerState as? UiState.Success)?.data
        if (ledger != null) {
            BarcodeScannerDialog(
                title = "كاميرا الكاشير — مسح للبيع",
                playSoundOnDetect = false,
                onBarcodeScanned = { code ->
                    showQuickPosScanner = false
                    val match = ledger.products.firstOrNull {
                        it.barcode.trim().equals(code.trim(), ignoreCase = true)
                    }
                    currentRoute = DaftarRoute.POS
                    if (match != null) {
                        PosSoundEffects.playBarcodeBeep()
                        viewModel.addProductToCart(match, ledger, "small", playSound = false)
                        viewModel.notify("تم إضافة «${match.name}» إلى السلة")
                    } else {
                        PosSoundEffects.playBarcodeWarning()
                        viewModel.notify("لم يتم العثور على صنف بالباركود: $code")
                    }
                },
                onDismiss = { showQuickPosScanner = false },
            )
        }
    }

    if (showQuickExpenseDialog) {
        val ledger = (ledgerState as? UiState.Success)?.data
        if (ledger != null) {
            NewVoucherDialog(
                ledger = ledger,
                isBusy = isBusy,
                initialKind = "expense",
                lockKind = true,
                onDismiss = { showQuickExpenseDialog = false },
                onSave = { kind, partyType, partyId, partyName, accId, toAccId, cat, amount, notes ->
                    viewModel.createVoucher(ledger, kind, partyType, partyId, partyName, accId, toAccId, cat, amount, notes) {
                        showQuickExpenseDialog = false
                    }
                },
            )
        }
    }

    if (showCloudStatusDialog) {
        val statusIcon = when {
            !isNetworkConnected -> Icons.Outlined.CloudOff
            cloudSync.hasPendingWrites -> Icons.Outlined.CloudSync
            else -> Icons.Outlined.CloudDone
        }
        val statusTint = when {
            !isNetworkConnected -> tokens.bad
            cloudSync.hasPendingWrites -> tokens.warn
            else -> tokens.good
        }
        val statusTitle = when {
            !isNetworkConnected -> "غير متصل بالسحابة"
            cloudSync.hasPendingWrites -> "جاري المزامنة مع السحابة"
            else -> "متصل بالسحابة"
        }
        val syncSummary = when {
            !isNetworkConnected -> "لا يوجد اتصال بالإنترنت حالياً. يمكنك الاستمرار في العمل وسيتم رفع جميع الفواتير والحركات تلقائياً فور عودة الاتصال."
            cloudSync.hasPendingWrites -> "توجد تغييرات محلية يتم رفعها ومزامنتها الآن مع السحابة."
            cloudSync.isFromCache -> "متصل بالإنترنت — البيانات محدثة من النسخة السحابية."
            else -> "جميع الفواتير والأصناف والحسابات متزامنة ومؤمّنة على السحابة."
        }
        AlertDialog(
            onDismissRequest = { showCloudStatusDialog = false },
            icon = {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = statusTint,
                    modifier = Modifier.size(32.dp),
                )
            },
            title = { Text(statusTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(syncSummary, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "حالة الإنترنت: ${if (isNetworkConnected) "متصل" else "غير متصل"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted,
                    )
                    val s = successLedger?.settings
                    if (s != null) {
                        Text(
                            text = "السوبر ماركت: ${s.shopName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.muted,
                        )
                        if (s.ownerName.isNotBlank()) {
                            Text(
                                text = "اسم المستخدم: ${s.ownerName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.muted,
                            )
                        }
                        if (s.phone.isNotBlank()) {
                            Text(
                                text = "رقم الجوال: ${s.phone}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.muted,
                            )
                        }
                    }
                    val displayEmail = s?.email?.ifBlank { userEmail.orEmpty() } ?: userEmail.orEmpty()
                    if (displayEmail.isNotBlank()) {
                        Text(
                            text = "الإيميل: $displayEmail",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.muted,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showCloudStatusDialog = false },
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("إغلاق")
                }
            },
        )
    }

    if (showBottomBarCustomizer) {
        BottomBarCustomizationDialog(
            currentRoutes = bottomBarRoutes,
            onSave = { updated ->
                PosSoundEffects.playActionSuccess()
                onBottomBarRoutesChange(updated)
                showBottomBarCustomizer = false
                viewModel.notify("تم تحديث أزرار الشريط السفلي")
            },
            onReset = {
                PosSoundEffects.playNavTap()
                onResetBottomBarRoutes()
                showBottomBarCustomizer = false
                viewModel.notify("تمت استعادة الأزرار الافتراضية")
            },
            onDismiss = { showBottomBarCustomizer = false },
        )
    }

    ownerAuthPrompt?.let { prompt ->
        val settings = (ledgerState as? UiState.Success)?.data?.settings
        if (settings != null) {
            OwnerPasswordDialog(
                reason = prompt.reason,
                errorText = prompt.error,
                onVerify = { input ->
                    if (input == "__GOOGLE_SIGNIN__") {
                        viewModel.dismissOwnerAuth()
                        viewModel.notify("جاري التحقق عبر حساب جوجل...")
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                scope.launch {
                                    // Reset owner password hash and disable on successful Google authentication
                                    viewModel.markSessionOwnerVerified()
                                    viewModel.updateOwnerPassword(false, "", "تم التحقق عبر حساب جوجل وإلغاء قفل كلمة السر")
                                    prompt.onApproved()
                                }
                            },
                            onAuthError = { err ->
                                viewModel.notify("فشل التحقق عبر جوجل: $err", isError = true)
                            },
                            scope = scope,
                        )
                    } else {
                        viewModel.submitOwnerAuthPassword(settings, input)
                    }
                },
                onDismiss = { viewModel.dismissOwnerAuth() },
            )
        }
    }
}

@Composable
private fun SidebarContent(
    shopTitle: String,
    isAdmin: Boolean,
    currentRoute: DaftarRoute,
    onSelect: (DaftarRoute) -> Unit,
    onOpenBottomBarCustomizer: () -> Unit,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit,
    onSwitchGoogleAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = DaftarThemeTokens.colors
    val primary = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(lerp(primary, Color.White, 0.2f), primary, lerp(primary, Color.Black, 0.22f)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PointOfSale, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Column {
                Text("كاشير غزة برو", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("الإصدار 2.0 • $shopTitle", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        val navItems = if (isAdmin) {
            AllNavItems + NavMeta(DaftarRoute.ADMIN_LICENSES, Icons.Outlined.AdminPanelSettings, Icons.Rounded.AdminPanelSettings)
        } else AllNavItems
        navItems.forEach { item ->
            val selected = currentRoute == item.route
            NavigationDrawerItem(
                label = {
                    Text(
                        item.route.title,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                },
                icon = {
                    Icon(if (selected) item.activeIcon else item.icon, contentDescription = null)
                },
                selected = selected,
                onClick = { onSelect(item.route) },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = tokens.brandSoft,
                    selectedIconColor = primary,
                    selectedTextColor = primary,
                    unselectedIconColor = tokens.muted,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurface,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(vertical = 1.dp),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = tokens.line)
        Spacer(modifier = Modifier.height(6.dp))
        NavigationDrawerItem(
            label = { Text("تخصيص أزرار الشريط السفلي") },
            icon = { Icon(Icons.Outlined.Tune, contentDescription = null, tint = primary) },
            selected = false,
            onClick = onOpenBottomBarCustomizer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("drawer_customize_bottom_bar_button"),
        )
        NavigationDrawerItem(
            label = { Text("تبديل المظهر") },
            icon = { Icon(Icons.Outlined.DarkMode, contentDescription = null) },
            selected = false,
            onClick = onToggleTheme,
            shape = RoundedCornerShape(12.dp),
        )
        NavigationDrawerItem(
            label = { Text("تبديل حساب Google") },
            icon = { Icon(Icons.Outlined.SwapHoriz, contentDescription = null) },
            selected = false,
            onClick = onSwitchGoogleAccount,
            shape = RoundedCornerShape(12.dp),
        )
        NavigationDrawerItem(
            label = { Text("تسجيل الخروج", color = tokens.bad) },
            icon = { Icon(Icons.Outlined.Logout, contentDescription = null, tint = tokens.bad) },
            selected = false,
            onClick = onSignOut,
            shape = RoundedCornerShape(12.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DaftarBottomBar(
    bottomBarRoutes: List<DaftarRoute>,
    carts: List<CartUiState>,
    activeCartIndex: Int,
    hasPurchasesInAnyCart: Boolean,
    currentRoute: DaftarRoute,
    onSelect: (DaftarRoute) -> Unit,
    onOpenCustomizer: () -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val primary = MaterialTheme.colorScheme.primary
    val centerItem = navMetaFor(DaftarRoute.POS)
    val centerSelected = currentRoute == centerItem.route
    val activeCart = carts.getOrNull(activeCartIndex) ?: CartUiState()
    val activeCartItemCount = activeCart.itemCount

    val badgeScaleAnim = remember { Animatable(1.0f) }
    LaunchedEffect(activeCartIndex, activeCartItemCount) {
        if (activeCartItemCount > 0) {
            badgeScaleAnim.snapTo(0.85f)
            badgeScaleAnim.animateTo(
                targetValue = 1.15f,
                animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium),
            )
        } else {
            badgeScaleAnim.snapTo(1.0f)
        }
    }
    val badgeScale = badgeScaleAnim.value
    val slotItems = remember(bottomBarRoutes) {
        val safe = if (bottomBarRoutes.size == 4) bottomBarRoutes else ThemePreferences.DefaultBottomBarRoutes
        listOf(
            navMetaFor(safe[0]),
            navMetaFor(safe[1]),
            centerItem,
            navMetaFor(safe[2]),
            navMetaFor(safe[3]),
        )
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val barShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = barShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, tokens.line.copy(alpha = 0.65f)),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .height(72.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    slotItems.forEachIndexed { index, item ->
                        if (index == 2) {
                            Spacer(modifier = Modifier.weight(1.22f))
                        } else {
                            val selected = currentRoute == item.route
                            val pillWidth by animateDpAsState(
                                targetValue = if (selected) 54.dp else 36.dp,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                                label = "tab_pill_width",
                            )
                            val pillColor by animateColorAsState(
                                targetValue = if (selected) tokens.brandSoft else Color.Transparent,
                                animationSpec = tween(180),
                                label = "tab_pill_color",
                            )
                            val iconScale by animateFloatAsState(
                                targetValue = if (selected) 1.12f else 1f,
                                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                                label = "tab_icon_scale",
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(14.dp))
                                    .combinedClickable(
                                        onClick = { onSelect(item.route) },
                                        onLongClick = {
                                            PosSoundEffects.playNavTap()
                                            onOpenCustomizer()
                                        },
                                    )
                                    .padding(top = 8.dp, bottom = 6.dp)
                                    .testTag("nav_tab_${item.route.name.lowercase()}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .width(pillWidth)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(pillColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (selected) item.activeIcon else item.icon,
                                        contentDescription = item.route.title,
                                        tint = if (selected) primary else tokens.muted,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            },
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = item.route.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) primary else tokens.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Raised luxury center Cashier (POS) button with live cart badge and dynamic glow
        val highlight = lerp(primary, Color.White, 0.32f)
        val deep = lerp(primary, Color.Black, 0.30f)
        val shouldGlow = !centerSelected && hasPurchasesInAnyCart

        val glowPulse = if (shouldGlow) {
            val infiniteTransition = rememberInfiniteTransition(label = "cashier_glow_loop")
            infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(380, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "glow_pulse",
            ).value
        } else {
            0f
        }
        val glowScale = 1.0f + 0.48f * glowPulse
        val glowAlpha = 0.55f + 0.45f * glowPulse
        val glowRingScale = 1.02f + 0.26f * glowPulse

        val activeScale by animateFloatAsState(
            targetValue = if (centerSelected) 1.08f else 1.0f,
            animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
            label = "cashier_btn_scale",
        )
        val buttonPulseScale = if (shouldGlow) 1.0f + 0.07f * glowPulse else activeScale
        val buttonShape = RoundedCornerShape(22.dp)

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.Center) {
                // Strong, fast radiating glowing aura when away from Cashier with active cart purchases
                if (shouldGlow) {
                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .graphicsLayer {
                                scaleX = glowScale
                                scaleY = glowScale
                                alpha = glowAlpha
                            }
                            .clip(RoundedCornerShape(36.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.55f),
                                        lerp(primary, Color.White, 0.35f).copy(alpha = 0.95f),
                                        primary.copy(alpha = 0.72f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .graphicsLayer {
                                scaleX = glowRingScale
                                scaleY = glowRingScale
                                alpha = glowAlpha
                            }
                            .clip(RoundedCornerShape(28.dp))
                            .border(
                                width = 2.5.dp,
                                color = lerp(primary, Color.White, 0.65f),
                                shape = RoundedCornerShape(28.dp),
                            ),
                    )
                }

                // Ambient halo
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .graphicsLayer {
                            scaleX = buttonPulseScale
                            scaleY = buttonPulseScale
                        }
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    primary.copy(alpha = if (shouldGlow) 0.50f else if (centerSelected) 0.32f else 0.16f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )

                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .graphicsLayer {
                            scaleX = buttonPulseScale
                            scaleY = buttonPulseScale
                        }
                        .shadow(
                            elevation = if (shouldGlow) 24.dp else if (centerSelected) 16.dp else 10.dp,
                            shape = buttonShape,
                            ambientColor = if (shouldGlow) lerp(primary, Color.White, 0.25f) else primary.copy(alpha = 0.50f),
                            spotColor = if (shouldGlow) lerp(primary, Color.White, 0.25f) else primary.copy(alpha = 0.60f),
                        )
                        .clip(buttonShape)
                        .background(
                            Brush.linearGradient(
                                colors = if (centerSelected) {
                                    listOf(highlight, primary, deep)
                                } else if (shouldGlow) {
                                    listOf(
                                        lerp(primary, Color.White, 0.18f + 0.32f * glowPulse),
                                        lerp(primary, Color.White, 0.08f * glowPulse),
                                        primary,
                                    )
                                } else {
                                    listOf(lerp(primary, Color.White, 0.20f), primary, lerp(primary, Color.Black, 0.22f))
                                },
                            ),
                        )
                        .border(
                            width = if (shouldGlow) 2.8.dp else 2.dp,
                            color = if (shouldGlow) Color.White.copy(alpha = (0.65f + 0.35f * glowPulse).coerceIn(0f, 1f)) else MaterialTheme.colorScheme.surface,
                            shape = buttonShape,
                        )
                        .combinedClickable(
                            onClick = { onSelect(centerItem.route) },
                            onLongClick = {
                                PosSoundEffects.playNavTap()
                                onOpenCustomizer()
                            },
                        )
                        .testTag("nav_pos_center_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                            .clip(RoundedCornerShape(19.dp))
                            .border(
                                width = 1.2.dp,
                                color = Color.White.copy(alpha = if (shouldGlow) 0.78f else if (centerSelected) 0.55f else 0.32f),
                                shape = RoundedCornerShape(19.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = centerItem.activeIcon,
                            contentDescription = centerItem.route.title,
                            tint = Color.White,
                            modifier = Modifier.size(31.dp),
                        )
                    }
                }

                if (activeCartItemCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .graphicsLayer {
                                scaleX = badgeScale
                                scaleY = badgeScale
                            }
                            .clip(CircleShape)
                            .background(tokens.warn)
                            .border(1.8.dp, MaterialTheme.colorScheme.surface, CircleShape)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (activeCartItemCount > 9) "9+" else activeCartItemCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (centerSelected) tokens.brandSoft else Color.Transparent)
                    .padding(horizontal = 8.dp, vertical = 1.dp),
            ) {
                Text(
                    text = centerItem.route.title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (centerSelected) primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BottomBarCustomizationDialog(
    currentRoutes: List<DaftarRoute>,
    onSave: (List<DaftarRoute>) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val primary = MaterialTheme.colorScheme.primary
    var draftRoutes by remember(currentRoutes) {
        mutableStateOf(
            if (currentRoutes.size == 4) currentRoutes else ThemePreferences.DefaultBottomBarRoutes,
        )
    }
    var selectedSlot by remember { mutableIntStateOf(0) }
    val slotLabels = listOf("زر 1", "زر 2", "زر 3", "زر 4")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.brandSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = null, tint = primary, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تخصيص أزرار الشريط السفلي",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "اختر الخانة ثم اضغط على الشاشة المطلوب تثبيتها (الضغط المطوّل على الشريط السفلي يفتح هذه النافذة).",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.muted,
                        )
                    }
                }

                // Live 5-slot preview bar
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.surface2,
                    border = BorderStroke(1.dp, tokens.line),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(0, 1, -1, 2, 3).forEach { slotIndex ->
                            if (slotIndex == -1) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(PosIcons.ModernCartFilled, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
                                    }
                                    Text("الكاشير", style = MaterialTheme.typography.labelSmall, color = primary, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                val route = draftRoutes[slotIndex]
                                val meta = navMetaFor(route)
                                val isSlotActive = selectedSlot == slotIndex
                                Surface(
                                    onClick = {
                                        PosSoundEffects.playNavTap()
                                        selectedSlot = slotIndex
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(64.dp)
                                        .testTag("customize_slot_$slotIndex"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSlotActive) tokens.brandSoft else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (isSlotActive) 2.dp else 1.dp,
                                        color = if (isSlotActive) primary else tokens.line,
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = meta.activeIcon,
                                            contentDescription = route.title,
                                            tint = if (isSlotActive) primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = route.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSlotActive) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSlotActive) primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "اختر الشاشة للخانة المحددة (${slotLabels[selectedSlot]}):",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemePreferences.CustomizableBottomBarPool.forEach { candidate ->
                        val meta = navMetaFor(candidate)
                        val existingIdx = draftRoutes.indexOf(candidate)
                        val isCurrentSlot = existingIdx == selectedSlot
                        val isInOtherSlot = existingIdx >= 0 && !isCurrentSlot
                        Surface(
                            onClick = {
                                PosSoundEffects.playNavTap()
                                val mutable = draftRoutes.toMutableList()
                                if (isInOtherSlot) {
                                    val prev = mutable[selectedSlot]
                                    mutable[selectedSlot] = candidate
                                    mutable[existingIdx] = prev
                                } else {
                                    mutable[selectedSlot] = candidate
                                }
                                draftRoutes = mutable
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isCurrentSlot -> primary
                                isInOtherSlot -> tokens.brandSoft
                                else -> tokens.surface2
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isCurrentSlot -> primary
                                    isInOtherSlot -> primary.copy(alpha = 0.45f)
                                    else -> tokens.line
                                },
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("customize_option_${candidate.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (isCurrentSlot) Icons.Rounded.Check else meta.activeIcon,
                                    contentDescription = null,
                                    tint = if (isCurrentSlot) Color.White else if (isInOtherSlot) primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = candidate.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isCurrentSlot) Color.White else if (isInOtherSlot) primary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = tokens.line)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onReset,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("customize_bottom_bar_reset"),
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("افتراضي")
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = { onSave(draftRoutes) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("customize_bottom_bar_save"),
                    ) {
                        Text("حفظ التخصيص", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DraggableCameraFab(
    containerSize: IntSize,
    savedPosition: Pair<Float, Float>?,
    onPositionSaved: (Float, Float) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (containerSize.width <= 0 || containerSize.height <= 0) return

    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val fabSizeDp = 58.dp
    val fabSizePx = with(density) { fabSizeDp.toPx() }
    val marginPx = with(density) { 12.dp.toPx() }
    val defaultStartPx = with(density) { 16.dp.toPx() }
    val defaultBottomPx = with(density) { 206.dp.toPx() }

    val minX = marginPx
    val maxX = (containerSize.width - fabSizePx - marginPx).coerceAtLeast(minX)
    val minY = marginPx
    val maxY = (containerSize.height - fabSizePx - marginPx).coerceAtLeast(minY)
    val spanX = (maxX - minX).coerceAtLeast(1f)
    val spanY = (maxY - minY).coerceAtLeast(1f)

    val currentMinX by rememberUpdatedState(minX)
    val currentMaxX by rememberUpdatedState(maxX)
    val currentMinY by rememberUpdatedState(minY)
    val currentMaxY by rememberUpdatedState(maxY)
    val currentOnSave by rememberUpdatedState(onPositionSaved)

    var isDragging by remember { mutableStateOf(false) }
    var lastDragEndUptime by remember { mutableLongStateOf(0L) }
    var hasInitialized by remember { mutableStateOf(false) }
    var offsetX by remember { mutableFloatStateOf(minX) }
    var offsetY by remember { mutableFloatStateOf(minY) }

    val resolvedX = if (savedPosition != null) {
        (minX + savedPosition.first.coerceIn(0f, 1f) * spanX).coerceIn(minX, maxX)
    } else {
        val dx = if (layoutDirection == LayoutDirection.Rtl) {
            containerSize.width - fabSizePx - defaultStartPx
        } else {
            defaultStartPx
        }
        dx.coerceIn(minX, maxX)
    }
    val resolvedY = if (savedPosition != null) {
        (minY + savedPosition.second.coerceIn(0f, 1f) * spanY).coerceIn(minY, maxY)
    } else {
        (containerSize.height - fabSizePx - defaultBottomPx).coerceIn(minY, maxY)
    }

    if (!hasInitialized && !isDragging) {
        offsetX = resolvedX
        offsetY = resolvedY
        hasInitialized = true
    }

    LaunchedEffect(containerSize, savedPosition) {
        if (!isDragging) {
            offsetX = resolvedX
            offsetY = resolvedY
        }
    }

    val dragScale by animateFloatAsState(
        targetValue = if (isDragging) 1.08f else 1f,
        label = "camera_fab_drag_scale",
    )

    FloatingActionButton(
        onClick = {
            val sinceDrag = SystemClock.uptimeMillis() - lastDragEndUptime
            if (!isDragging && sinceDrag > 250L) {
                onClick()
            }
        },
        modifier = modifier
            .absoluteOffset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .size(fabSizeDp)
            .graphicsLayer {
                scaleX = dragScale
                scaleY = dragScale
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        isDragging = true
                    },
                    onDragEnd = {
                        isDragging = false
                        lastDragEndUptime = SystemClock.uptimeMillis()
                        val fx = if (currentMaxX > currentMinX) {
                            ((offsetX - currentMinX) / (currentMaxX - currentMinX)).coerceIn(0f, 1f)
                        } else 0f
                        val fy = if (currentMaxY > currentMinY) {
                            ((offsetY - currentMinY) / (currentMaxY - currentMinY)).coerceIn(0f, 1f)
                        } else 0f
                        currentOnSave(fx, fy)
                    },
                    onDragCancel = {
                        isDragging = false
                        lastDragEndUptime = SystemClock.uptimeMillis()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x).coerceIn(currentMinX, currentMaxX)
                        offsetY = (offsetY + dragAmount.y).coerceIn(currentMinY, currentMaxY)
                    },
                )
            }
            .testTag("floating_pos_camera_button"),
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = if (isDragging) 10.dp else 6.dp,
            pressedElevation = 10.dp,
        ),
    ) {
        Icon(
            imageVector = Icons.Outlined.QrCodeScanner,
            contentDescription = "كاميرا الكاشير — مسح للبيع (اسحب للتحريك)",
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun rememberIsNetworkConnected(): Boolean {
    val context = LocalContext.current
    val cm = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    fun checkNow(excluding: Network? = null): Boolean {
        if (cm == null) return false
        val active = cm.activeNetwork ?: return false
        if (excluding != null && active == excluding) return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
    var isConnected by remember { mutableStateOf(checkNow()) }
    DisposableEffect(cm) {
        if (cm == null) return@DisposableEffect onDispose {}
        val activeNetworks = mutableSetOf<Network>()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                activeNetworks.add(network)
                isConnected = true
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                    activeNetworks.add(network)
                } else {
                    activeNetworks.remove(network)
                }
                isConnected = activeNetworks.isNotEmpty() || checkNow()
            }

            override fun onLost(network: Network) {
                activeNetworks.remove(network)
                isConnected = activeNetworks.isNotEmpty() || checkNow(excluding = network)
            }
        }
        val registered = runCatching {
            cm.registerDefaultNetworkCallback(callback)
            true
        }.getOrDefault(false)
        isConnected = checkNow()
        onDispose {
            if (registered) {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }
    return isConnected
}


