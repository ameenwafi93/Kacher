package com.example.ui.screens

import android.util.Patterns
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.data.ActivationPreferences
import com.example.data.LicensingConstants
import com.example.ui.components.PillTone
import com.example.ui.components.PosSoundEffects
import com.example.ui.components.SegmentedTabs
import com.example.ui.components.StatusPill
import com.example.ui.theme.DaftarThemeTokens
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private enum class AuthTab(val label: String) {
    SIGN_IN("تسجيل الدخول"),
    REGISTER("تسجيل حساب جديد"),
}

internal fun validateRegistrationFields(
    shopName: String,
    ownerName: String,
    phone: String,
    email: String,
    password: String,
    confirmPassword: String,
): String? {
    val cleanShop = shopName.trim()
    val cleanOwner = ownerName.trim()
    val cleanPhone = phone.trim()
    val cleanEmail = email.trim()
    val cleanPassword = password.trim()
    val cleanConfirm = confirmPassword.trim()
    val phoneDigits = cleanPhone.count { it.isDigit() }
    return when {
        cleanShop.isEmpty() -> "يرجى إدخال اسم السوبر ماركت"
        cleanOwner.isEmpty() -> "يرجى إدخال اسم المستخدم"
        phoneDigits < 6 -> "يرجى إدخال رقم جوال صحيح"
        cleanEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() ->
            "يرجى إدخال إيميل صحيح"
        cleanPassword.length < 4 -> "كلمة السر يجب أن لا تقل عن 4 أحرف أو أرقام"
        cleanPassword != cleanConfirm -> "كلمتا السر غير متطابقتين"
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

    var selectedTab by remember { mutableStateOf(AuthTab.SIGN_IN) }

    // Registration state
    var shopName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }

    // Username + Password login state
    var loginUsername by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var showLoginPassword by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val tokens = DaftarThemeTokens.colors
    val primary = MaterialTheme.colorScheme.primary
    val hasActiveFirebaseSession = Firebase.auth.currentUser != null

    LaunchedEffect(savedAccounts) {
        if (loginUsername.isBlank() && savedAccounts.isNotEmpty()) {
            loginUsername = savedAccounts.first().username
        }
    }

    LaunchedEffect(Unit) {
        if (activationPrefs.isAppSessionUnlocked()) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope,
            )
        }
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

            SegmentedTabs(
                items = AuthTab.entries,
                selected = selectedTab,
                labelOf = { it.label },
                onSelect = {
                    PosSoundEffects.playNavTap()
                    selectedTab = it
                    errorMsg = null
                    statusMessage = null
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
                                        text = "أدخل البيانات وكلمة السر ثم فعّل الربط عبر Google.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.muted,
                                    )
                                }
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
                                password = regPassword,
                                onPasswordChange = { regPassword = it; errorMsg = null },
                                confirmPassword = regConfirmPassword,
                                onConfirmPasswordChange = { regConfirmPassword = it; errorMsg = null },
                            )

                            if (errorMsg != null) {
                                AuthErrorBanner(errorMsg ?: "")
                            }

                            Button(
                                onClick = {
                                    val validationErr = validateRegistrationFields(
                                        shopName = shopName,
                                        ownerName = ownerName,
                                        phone = phone,
                                        email = email,
                                        password = regPassword,
                                        confirmPassword = regConfirmPassword,
                                    )
                                    if (validationErr != null) {
                                        PosSoundEffects.playBarcodeWarning()
                                        errorMsg = validationErr
                                        return@Button
                                    }
                                    errorMsg = null
                                    isLoading = true
                                    scope.launch {
                                        val pwHash = LicensingConstants.sha256Hex(regPassword.trim())
                                        activationPrefs.savePendingRegistration(
                                            shopName = shopName,
                                            ownerName = ownerName,
                                            phone = phone,
                                            email = email,
                                            passwordHash = pwHash,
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("register_google_button"),
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("جاري تسجيل الحساب...")
                                } else {
                                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "تسجيل السوبر ماركت عبر Google",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Compact atmospheric showcase banner
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, tokens.line),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_auth_hero),
                                    contentDescription = "متجر صغير مع دفتر محاسبة وكاشير",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                )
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
                                            text = "أهلاً بعودتك إلى متجرك",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = "اختر الدخول باسم المستخدم وكلمة السر أو بحساب Google",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.88f),
                                        )
                                    }
                                }
                            }
                        }

                        // Option 1: Username + Password Login Card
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
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(tokens.brandSoft),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Key,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "الدخول باسم المستخدم وكلمة السر",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "للحسابات المسجلة مسبقاً على هذا الجهاز",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.muted,
                                        )
                                    }
                                }

                                if (savedAccounts.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        savedAccounts.forEach { acc ->
                                            val isSelected = loginUsername.trim().equals(acc.username, ignoreCase = true)
                                            Surface(
                                                onClick = {
                                                    loginUsername = acc.username
                                                    errorMsg = null
                                                },
                                                shape = RoundedCornerShape(99.dp),
                                                color = if (isSelected) tokens.brandSoft else tokens.surface2,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isSelected) primary else tokens.line,
                                                ),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Person,
                                                        contentDescription = null,
                                                        tint = if (isSelected) primary else tokens.muted,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Text(
                                                        text = if (acc.shopName.isNotBlank()) "${acc.username} (${acc.shopName})" else acc.username,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (isSelected) primary else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = loginUsername,
                                    onValueChange = { loginUsername = it; errorMsg = null; statusMessage = null },
                                    label = { Text("اسم المستخدم أو الإيميل") },
                                    placeholder = { Text("أدخل اسم المستخدم") },
                                    leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_username_input"),
                                )

                                OutlinedTextField(
                                    value = loginPassword,
                                    onValueChange = { loginPassword = it; errorMsg = null; statusMessage = null },
                                    label = { Text("كلمة السر") },
                                    placeholder = { Text("أدخل كلمة السر") },
                                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                    trailingIcon = {
                                        IconButton(onClick = { showLoginPassword = !showLoginPassword }) {
                                            Icon(
                                                imageVector = if (showLoginPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                contentDescription = if (showLoginPassword) "إخفاء كلمة السر" else "إظهار كلمة السر",
                                            )
                                        }
                                    },
                                    visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_password_input"),
                                )

                                if (statusMessage != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = tokens.brandSoft,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = statusMessage ?: "",
                                            color = primary,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp),
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }

                                if (errorMsg != null) {
                                    AuthErrorBanner(errorMsg ?: "")
                                }

                                Button(
                                    onClick = {
                                        val cleanUser = loginUsername.trim()
                                        val cleanPass = loginPassword.trim()
                                        if (cleanUser.isEmpty() || cleanPass.isEmpty()) {
                                            PosSoundEffects.playBarcodeWarning()
                                            errorMsg = "يرجى إدخال اسم المستخدم وكلمة السر"
                                            return@Button
                                        }
                                        errorMsg = null
                                        statusMessage = null
                                        isLoading = true
                                        scope.launch {
                                            val matched = activationPrefs.verifyLocalAccountCredential(cleanUser, cleanPass)
                                            if (matched == null) {
                                                PosSoundEffects.playBarcodeWarning()
                                                isLoading = false
                                                errorMsg = if (savedAccounts.isEmpty()) {
                                                    "لا يوجد حساب محفوظ بكلمة سر على هذا الجهاز بعد. يرجى الدخول عبر Google أو تسجيل حساب جديد."
                                                } else {
                                                    "اسم المستخدم أو كلمة السر غير صحيحة"
                                                }
                                                return@launch
                                            }
                                            val activeUid = Firebase.auth.currentUser?.uid
                                            if (activeUid == matched.uid) {
                                                activationPrefs.setAppSessionUnlocked(true)
                                                PosSoundEffects.playActionSuccess()
                                                isLoading = false
                                                onAuthSuccess()
                                            } else {
                                                statusMessage = "تم التحقق من كلمة السر — جاري ربط الجلسة السحابية..."
                                                attemptAutoSignIn(
                                                    context = context,
                                                    credentialManager = credentialManager,
                                                    onAuthSuccess = {
                                                        scope.launch {
                                                            val restoredUid = Firebase.auth.currentUser?.uid
                                                            if (restoredUid == matched.uid) {
                                                                activationPrefs.setAppSessionUnlocked(true)
                                                                PosSoundEffects.playActionSuccess()
                                                                isLoading = false
                                                                onAuthSuccess()
                                                            } else {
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
                                                                        statusMessage = null
                                                                        errorMsg = msg
                                                                    },
                                                                    scope = scope,
                                                                    onAuthCancelled = {
                                                                        isLoading = false
                                                                        statusMessage = null
                                                                    },
                                                                )
                                                            }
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
                                                                statusMessage = null
                                                                errorMsg = msg
                                                            },
                                                            scope = scope,
                                                            onAuthCancelled = {
                                                                isLoading = false
                                                                statusMessage = null
                                                            },
                                                        )
                                                    },
                                                    scope = scope,
                                                )
                                            }
                                        }
                                    },
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("username_password_sign_in_button"),
                                ) {
                                    if (isLoading && statusMessage != null) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp,
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("جاري فتح الحساب...")
                                    } else {
                                        Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "تسجيل الدخول باسم المستخدم",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }

                        // Divider
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = tokens.line)
                            Text(
                                text = "أو عبر حساب Google",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.muted,
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = tokens.line)
                        }

                        // Option 2: Google Sign-In Button
                        OutlinedButton(
                            onClick = {
                                errorMsg = null
                                statusMessage = null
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
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_sign_in_button"),
                        ) {
                            if (isLoading && statusMessage == null) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = primary,
                                    strokeWidth = 2.dp,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("جاري تسجيل الدخول...")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "تسجيل الدخول بحساب Google",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        if (hasActiveFirebaseSession) {
                            TextButton(
                                onClick = {
                                    signOutUser(credentialManager, scope) {
                                        statusMessage = "تم فصل حساب Google — يمكنك الآن اختيار حساب آخر"
                                    }
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally).height(48.dp),
                            ) {
                                Icon(Icons.Outlined.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تبديل حساب Google المحفوظ", style = MaterialTheme.typography.labelMedium)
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
    onSaveRegistration: (shopName: String, ownerName: String, phone: String, email: String, passwordHash: String) -> Unit,
    onSignOut: () -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    var shopName by remember(initialShopName) {
        mutableStateOf(if (initialShopName == "محلي") "" else initialShopName)
    }
    var ownerName by remember(initialOwnerName) { mutableStateOf(initialOwnerName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var email by remember(initialEmail) { mutableStateOf(initialEmail) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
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
                        text = "يرجى إدخال بيانات السوبر ماركت وكلمة السر للدخول السريع مستقبلاً.",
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
                        password = password,
                        onPasswordChange = { password = it; errorMsg = null },
                        confirmPassword = confirmPassword,
                        onConfirmPasswordChange = { confirmPassword = it; errorMsg = null },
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
                                password = password,
                                confirmPassword = confirmPassword,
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
                                    LicensingConstants.sha256Hex(password.trim()),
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
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
) {
    var showPw by remember { mutableStateOf(false) }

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
            label = { Text("اسم المستخدم *") },
            placeholder = { Text("اسم الدخول أو المالك") },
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
                imeAction = ImeAction.Next,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_email_input"),
        )
        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text("كلمة السر *") },
            placeholder = { Text("4 أحرف أو أرقام على الأقل") },
            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { showPw = !showPw }) {
                    Icon(
                        imageVector = if (showPw) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (showPw) "إخفاء كلمة السر" else "إظهار كلمة السر",
                    )
                }
            },
            visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_password_input"),
        )
        OutlinedTextField(
            value = confirmPassword,
            onValueChange = onConfirmPasswordChange,
            label = { Text("تأكيد كلمة السر *") },
            placeholder = { Text("أعد إدخال كلمة السر") },
            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
            visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_confirm_password_input"),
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
