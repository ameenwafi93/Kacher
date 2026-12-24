package com.example.ui.screens

import android.app.Activity
import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.DeviceAuthCapabilities
import com.example.auth.attemptAutoSignIn
import com.example.auth.authenticateWithBiometricOrDeviceLock
import com.example.auth.createDeviceCredentialIntent
import com.example.auth.findActivity
import com.example.auth.getDeviceAuthCapabilities
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.data.ActivationPreferences
import com.example.ui.components.PillTone
import com.example.ui.components.PosSoundEffects
import com.example.ui.components.SegmentedTabs
import com.example.ui.components.StatusPill
import com.example.ui.theme.DaftarThemeTokens
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AuthTab(val label: String) {
    SIGN_IN("تسجيل الدخول"),
    REGISTER("تسجيل حساب جديد"),
}

internal fun validateRegistrationFields(
    shopName: String,
    ownerName: String,
    phone: String,
    email: String,
): String? {
    val cleanShop = shopName.trim()
    val cleanOwner = ownerName.trim()
    val cleanPhone = phone.trim()
    val cleanEmail = email.trim()
    val phoneDigits = cleanPhone.count { it.isDigit() }
    return when {
        cleanShop.isEmpty() -> "يرجى إدخال اسم السوبر ماركت"
        cleanOwner.isEmpty() -> "يرجى إدخال اسم المالك"
        phoneDigits < 6 -> "يرجى إدخال رقم جوال صحيح"
        cleanEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() ->
            "يرجى إدخال إيميل صحيح"
        else -> null
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val activationPrefs = remember(context) { ActivationPreferences(context) }
    val savedAccounts by activationPrefs.savedAccounts.collectAsStateWithLifecycle(initialValue = emptyList())
    val biometricLoginEnabled by activationPrefs.biometricLoginEnabled.collectAsStateWithLifecycle(initialValue = false)

    var selectedTab by remember { mutableStateOf(AuthTab.SIGN_IN) }
    var showNewAccountFlow by remember { mutableStateOf(false) }

    // Registration state (no password required)
    var shopName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var quickStatusMessage by remember { mutableStateOf<String?>(null) }
    var quickErrorMsg by remember { mutableStateOf<String?>(null) }

    val tokens = DaftarThemeTokens.colors
    val primary = MaterialTheme.colorScheme.primary
    val lifecycleOwner = LocalLifecycleOwner.current
    var activeFirebaseUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var deviceAuth by remember { mutableStateOf(DeviceAuthCapabilities.Default) }

    DisposableEffect(Unit) {
        val auth = Firebase.auth
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            activeFirebaseUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(context) {
        deviceAuth = withContext(Dispatchers.IO) { getDeviceAuthCapabilities(context) }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    deviceAuth = withContext(Dispatchers.IO) { getDeviceAuthCapabilities(context) }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hasActiveFirebaseSession = activeFirebaseUser != null
    val activeEmail = activeFirebaseUser?.email.orEmpty()
    val registeredAccount = remember(savedAccounts, activeFirebaseUser?.uid) {
        savedAccounts.firstOrNull { it.uid == activeFirebaseUser?.uid }
            ?: savedAccounts.firstOrNull()
    }
    val hasRegisteredAccount = hasActiveFirebaseSession || registeredAccount != null
    val registeredShopName = registeredAccount?.shopName?.takeIf { it.isNotBlank() } ?: "متجرك المسجّل"
    val registeredOwnerName = registeredAccount?.username?.takeIf { it.isNotBlank() }
        ?: activeFirebaseUser?.displayName?.takeIf { it.isNotBlank() }.orEmpty()
    val registeredEmail = activeEmail.ifBlank { registeredAccount?.email.orEmpty() }

    val completeBiometricUnlock: () -> Unit = {
        quickErrorMsg = null
        if (Firebase.auth.currentUser != null) {
            scope.launch {
                activationPrefs.setAppSessionUnlocked(true)
                PosSoundEffects.playActionSuccess()
                isLoading = false
                onAuthSuccess()
            }
        } else {
            isLoading = true
            quickStatusMessage = "تم التحقق — جاري ربط حسابك عبر Google..."
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    scope.launch {
                        activationPrefs.setAppSessionUnlocked(true)
                        PosSoundEffects.playActionSuccess()
                        isLoading = false
                        onAuthSuccess()
                    }
                },
                onUnauthenticated = {
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            scope.launch {
                                activationPrefs.setAppSessionUnlocked(true)
                                PosSoundEffects.playActionSuccess()
                                isLoading = false
                                onAuthSuccess()
                            }
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            quickStatusMessage = null
                            quickErrorMsg = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isLoading = false
                            quickStatusMessage = null
                        },
                    )
                },
                scope = scope,
            )
        }
    }

    val deviceCredentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            completeBiometricUnlock()
        } else {
            isLoading = false
        }
    }

    val startBiometricOrDeviceLock: () -> Unit = {
        PosSoundEffects.playNavTap()
        errorMsg = null
        quickErrorMsg = null
        quickStatusMessage = null
        val activity = context.findActivity()
        if (activity == null) {
            quickErrorMsg = "تعذّر فتح نافذة البصمة أو رمز الجوال."
        } else {
            val subtitleText = if (registeredEmail.isNotBlank()) {
                "تأكيد الهوية لفتح حساب $registeredEmail"
            } else {
                "استخدم بصمة الإصبع أو رمز/نمط قفل الجوال للدخول"
            }
            authenticateWithBiometricOrDeviceLock(
                activity = activity,
                title = "تأكيد الدخول — كاشير غزة برو",
                subtitle = subtitleText,
                onSuccess = completeBiometricUnlock,
                onCancel = { isLoading = false },
                onError = { msg ->
                    PosSoundEffects.playBarcodeWarning()
                    isLoading = false
                    quickErrorMsg = msg
                },
                onFallbackDeviceCredential = {
                    val intent = createDeviceCredentialIntent(
                        context = context,
                        title = "تأكيد الدخول — كاشير غزة برو",
                        subtitle = subtitleText,
                    )
                    if (intent != null) {
                        deviceCredentialLauncher.launch(intent)
                    } else {
                        PosSoundEffects.playBarcodeWarning()
                        isLoading = false
                        quickErrorMsg = "لم يتم تفعيل البصمة أو رمز قفل الشاشة على هذا الجوال. يمكنك الدخول بحساب Google."
                    }
                },
            )
        }
    }

    val startGoogleEmailSignIn: () -> Unit = {
        PosSoundEffects.playNavTap()
        errorMsg = null
        quickErrorMsg = null
        quickStatusMessage = null
        isLoading = true
        scope.launch {
            activationPrefs.clearPendingRegistration()
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    scope.launch {
                        activationPrefs.setAppSessionUnlocked(true)
                        PosSoundEffects.playActionSuccess()
                        isLoading = false
                        onAuthSuccess()
                    }
                },
                onAuthError = { msg ->
                    isLoading = false
                    quickErrorMsg = msg
                    errorMsg = msg
                },
                scope = scope,
                onAuthCancelled = { isLoading = false },
            )
        }
    }

    BackHandler(enabled = showNewAccountFlow && hasRegisteredAccount) {
        PosSoundEffects.playNavTap()
        showNewAccountFlow = false
        errorMsg = null
        quickErrorMsg = null
        quickStatusMessage = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.width * 0.72f,
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.09f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.92f),
                        radius = size.width * 0.65f,
                    ),
                )
            }
            .systemBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 470.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Luxury Brand Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val badgeShape = RoundedCornerShape(18.dp)
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .shadow(8.dp, badgeShape, ambientColor = primary.copy(alpha = 0.3f), spotColor = primary.copy(alpha = 0.4f))
                        .clip(badgeShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    lerp(primary, Color.White, 0.22f),
                                    primary,
                                    lerp(primary, Color.Black, 0.22f),
                                ),
                            ),
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.35f), badgeShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PointOfSale,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "كاشير غزة برو",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        StatusPill(text = "2.0", tone = PillTone.BRAND)
                    }
                    Text(
                        text = "نظام إدارة السوبر ماركت والمحلات الذكي",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted,
                    )
                }
            }

            if (hasRegisteredAccount && !showNewAccountFlow) {
                RegisteredAccountGate(
                    shopName = registeredShopName,
                    ownerName = registeredOwnerName,
                    email = registeredEmail,
                    hasActiveFirebaseSession = hasActiveFirebaseSession,
                    biometricLoginEnabled = biometricLoginEnabled,
                    deviceAuth = deviceAuth,
                    isLoading = isLoading,
                    statusMessage = quickStatusMessage,
                    errorMessage = quickErrorMsg,
                    onBiometricUnlockClick = startBiometricOrDeviceLock,
                    onContinueWithoutLockClick = {
                        PosSoundEffects.playActionSuccess()
                        scope.launch {
                            activationPrefs.setAppSessionUnlocked(true)
                            onAuthSuccess()
                        }
                    },
                    onGoogleSignInClick = startGoogleEmailSignIn,
                    onOpenNewAccountClick = {
                        quickErrorMsg = null
                        quickStatusMessage = null
                        errorMsg = null
                        selectedTab = AuthTab.REGISTER
                        showNewAccountFlow = true
                    },
                )
            } else {
                if (hasRegisteredAccount) {
                    TextButton(
                        onClick = {
                            PosSoundEffects.playNavTap()
                            showNewAccountFlow = false
                            errorMsg = null
                            quickErrorMsg = null
                            quickStatusMessage = null
                        },
                        modifier = Modifier
                            .align(Alignment.Start)
                            .height(48.dp)
                            .testTag("back_to_registered_account_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "العودة إلى الحساب المسجّل",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                SegmentedTabs(
                    items = AuthTab.entries,
                    selected = selectedTab,
                    labelOf = { it.label },
                    onSelect = {
                        PosSoundEffects.playNavTap()
                        selectedTab = it
                        errorMsg = null
                        quickErrorMsg = null
                        quickStatusMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        (fadeIn() + slideInHorizontally { it / 12 }) togetherWith
                            (fadeOut() + slideOutHorizontally { -it / 12 })
                    },
                    label = "auth_tab_switch",
                ) { tab ->
                    if (tab == AuthTab.REGISTER) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.dp, tokens.line),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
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
                                        Icon(
                                            imageVector = Icons.Rounded.Storefront,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "إنشاء حساب سوبر ماركت",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "سجّل عبر حساب Google، ويمكنك تفعيل البصمة أو الرمز/النمط من الإعدادات.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.muted,
                                        )
                                    }
                                }

                                // Quick direct registration via Google
                                Button(
                                    onClick = startGoogleEmailSignIn,
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("quick_register_google_button"),
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp,
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("جاري فتح حساب Google...")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "التسجيل السريع عبر حساب Google",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    HorizontalDivider(modifier = Modifier.weight(1f), color = tokens.line)
                                    Text(
                                        text = "أو أدخل البيانات ثم سجّل عبر Google",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.muted,
                                    )
                                    HorizontalDivider(modifier = Modifier.weight(1f), color = tokens.line)
                                }

                                RegistrationFormFields(
                                    shopName = shopName,
                                    onShopNameChange = { shopName = it; errorMsg = null },
                                    ownerName = ownerName,
                                    onOwnerNameChange = { ownerName = it; errorMsg = null },
                                    phone = phone,
                                    onPhoneChange = { phone = it; errorMsg = null },
                                    email = email,
                                    onEmailChange = { email = it; errorMsg = null },
                                )

                                if (errorMsg != null) {
                                    AuthErrorBanner(errorMsg ?: "")
                                }

                                OutlinedButton(
                                    onClick = {
                                        val validationErr = validateRegistrationFields(
                                            shopName = shopName,
                                            ownerName = ownerName,
                                            phone = phone,
                                            email = email,
                                        )
                                        if (validationErr != null) {
                                            PosSoundEffects.playBarcodeWarning()
                                            errorMsg = validationErr
                                            return@OutlinedButton
                                        }
                                        errorMsg = null
                                        isLoading = true
                                        scope.launch {
                                            activationPrefs.savePendingRegistration(
                                                shopName = shopName,
                                                ownerName = ownerName,
                                                phone = phone,
                                                email = email,
                                                passwordHash = "",
                                            )
                                            onGoogleSignInClicked(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onAuthSuccess = {
                                                    scope.launch {
                                                        activationPrefs.setAppSessionUnlocked(true)
                                                        PosSoundEffects.playActionSuccess()
                                                        isLoading = false
                                                        onAuthSuccess()
                                                    }
                                                },
                                                onAuthError = { msg ->
                                                    isLoading = false
                                                    errorMsg = msg
                                                },
                                                scope = scope,
                                                onAuthCancelled = { isLoading = false },
                                            )
                                        }
                                    },
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.2.dp, primary.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("register_google_button"),
                                ) {
                                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "تسجيل السوبر ماركت عبر Google",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 2.dp,
                                border = BorderStroke(1.dp, tokens.line),
                            ) {
                                val heroBitmap = rememberAuthHeroBitmap()
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(132.dp)
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(primary.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.88f)),
                                            ),
                                        ),
                                ) {
                                    if (heroBitmap != null) {
                                        Image(
                                            bitmap = heroBitmap,
                                            contentDescription = "متجر صغير مع دفتر محاسبة وكاشير",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Black.copy(alpha = 0.15f),
                                                        Color.Black.copy(alpha = 0.72f),
                                                    ),
                                                ),
                                            )
                                            .padding(16.dp),
                                        contentAlignment = Alignment.BottomStart,
                                    ) {
                                        Column {
                                            Text(
                                                text = "أهلاً بك في كاشير غزة برو",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = Color.White,
                                            )
                                            Text(
                                                text = "سجّل الدخول بحساب Google أو أنشئ حساباً جديداً",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.88f),
                                            )
                                        }
                                    }
                                }
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 3.dp,
                                border = BorderStroke(1.dp, tokens.line),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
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
                                            Icon(
                                                imageVector = Icons.Rounded.AccountCircle,
                                                contentDescription = null,
                                                tint = primary,
                                                modifier = Modifier.size(23.dp),
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "الدخول عبر Google",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = if (activeEmail.isNotBlank()) {
                                                    "الحساب الحالي: $activeEmail"
                                                } else {
                                                    "دخول آمن وسريع بدون الحاجة لكلمة سر"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.muted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = startGoogleEmailSignIn,
                                        enabled = !isLoading,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("google_sign_in_button"),
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp,
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text("جاري تسجيل الدخول...")
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.AccountCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "الدخول بالإيميل / حساب Google",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }

                                    if (biometricLoginEnabled && hasActiveFirebaseSession) {
                                        OutlinedButton(
                                            onClick = startBiometricOrDeviceLock,
                                            enabled = !isLoading,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.2.dp, primary.copy(alpha = 0.45f)),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surface,
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .testTag("biometric_device_lock_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Fingerprint,
                                                contentDescription = null,
                                                tint = primary,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = deviceAuth.buttonLabel,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            PosSoundEffects.playNavTap()
                                            errorMsg = null
                                            quickErrorMsg = null
                                            quickStatusMessage = null
                                            selectedTab = AuthTab.REGISTER
                                        },
                                        enabled = !isLoading,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, tokens.line),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("go_to_register_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PersonAdd,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "تسجيل حساب جديد",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }

                                    Text(
                                        text = "لتفعيل الدخول بالبصمة أو الرمز أو النمط بعد تسجيل الدخول: افتح الإعدادات ← الحساب السحابي.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.muted,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    if (quickStatusMessage != null) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = tokens.brandSoft,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = quickStatusMessage ?: "",
                                                color = primary,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(10.dp),
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }

                                    if (quickErrorMsg != null) {
                                        AuthErrorBanner(quickErrorMsg ?: "")
                                    }

                                    if (hasActiveFirebaseSession) {
                                        TextButton(
                                            onClick = {
                                                signOutUser(credentialManager, scope) {
                                                    quickErrorMsg = null
                                                    quickStatusMessage = "تم فصل حساب Google — يمكنك الآن اختيار إيميل آخر"
                                                }
                                            },
                                            modifier = Modifier
                                                .align(Alignment.CenterHorizontally)
                                                .height(48.dp)
                                                .testTag("switch_google_account_button"),
                                        ) {
                                            Icon(Icons.Outlined.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("تبديل الإيميل / حساب Google", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompleteRegistrationScreen(
    initialShopName: String,
    initialOwnerName: String,
    initialPhone: String,
    initialEmail: String,
    isSaving: Boolean,
    onSaveRegistration: (shopName: String, ownerName: String, phone: String, email: String) -> Unit,
    onSignOut: () -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    var shopName by remember(initialShopName) {
        mutableStateOf(if (initialShopName == "محلي") "" else initialShopName)
    }
    var ownerName by remember(initialOwnerName) { mutableStateOf(initialOwnerName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var email by remember(initialEmail) { mutableStateOf(initialEmail) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, tokens.line),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "إكمال تسجيل السوبر ماركت",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "أدخل بيانات السوبر ماركت الأساسية لبدء الاستخدام.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted,
                    )

                    RegistrationFormFields(
                        shopName = shopName,
                        onShopNameChange = { shopName = it; errorMsg = null },
                        ownerName = ownerName,
                        onOwnerNameChange = { ownerName = it; errorMsg = null },
                        phone = phone,
                        onPhoneChange = { phone = it; errorMsg = null },
                        email = email,
                        onEmailChange = { email = it; errorMsg = null },
                    )

                    if (errorMsg != null) {
                        AuthErrorBanner(errorMsg ?: "")
                    }

                    Button(
                        onClick = {
                            val err = validateRegistrationFields(
                                shopName = shopName,
                                ownerName = ownerName,
                                phone = phone,
                                email = email,
                            )
                            if (err != null) {
                                PosSoundEffects.playBarcodeWarning()
                                errorMsg = err
                            } else {
                                PosSoundEffects.playActionSuccess()
                                onSaveRegistration(
                                    shopName.trim(),
                                    ownerName.trim(),
                                    phone.trim(),
                                    email.trim(),
                                )
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("complete_registration_submit_button"),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("جاري الحفظ...")
                        } else {
                            Text(
                                text = "حفظ وبدء الاستخدام",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تبديل الحساب")
                    }
                }
            }
        }
    }
}

@Composable
private fun RegistrationFormFields(
    shopName: String,
    onShopNameChange: (String) -> Unit,
    ownerName: String,
    onOwnerNameChange: (String) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = shopName,
            onValueChange = onShopNameChange,
            label = { Text("اسم السوبر ماركت *") },
            placeholder = { Text("مثال: سوبر ماركت البركة") },
            leadingIcon = { Icon(Icons.Outlined.Storefront, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_shop_name_input"),
        )
        OutlinedTextField(
            value = ownerName,
            onValueChange = onOwnerNameChange,
            label = { Text("اسم المالك *") },
            placeholder = { Text("مثال: أحمد محمد") },
            leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_user_name_input"),
        )
        OutlinedTextField(
            value = phone,
            onValueChange = onPhoneChange,
            label = { Text("رقم الجوال *") },
            placeholder = { Text("+972 59 XXX XXXX") },
            leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_phone_input"),
        )
        OutlinedTextField(
            value = email,
            onValueChange = onEmailChange,
            label = { Text("الإيميل *") },
            placeholder = { Text("example@gmail.com") },
            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_email_input"),
        )
    }
}

@Composable
private fun AuthErrorBanner(message: String) {
    val tokens = DaftarThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tokens.badSoft,
        border = BorderStroke(1.dp, tokens.bad.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            color = tokens.bad,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp),
            textAlign = TextAlign.Center,
        )
    }
}
