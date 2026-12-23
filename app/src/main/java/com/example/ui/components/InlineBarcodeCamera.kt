package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

@Composable
fun InlineBarcodeCameraCard(
    isActive: Boolean,
    lastStatusMessage: String?,
    lastStatusSuccess: Boolean,
    playSoundOnDetect: Boolean = true,
    onBarcodeScanned: (String) -> Unit,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequested by rememberSaveable { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        permissionRequested = true
    }

    LaunchedEffect(Unit) {
        if (!hasPermission && !permissionRequested) {
            permissionRequested = true
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(if (hasPermission) 152.dp else 112.dp)
            .testTag("inline_barcode_camera_card"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF101518),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
    ) {
        if (hasPermission) {
            if (isActive) {
                InlineCameraPreview(
                    lastStatusMessage = lastStatusMessage,
                    lastStatusSuccess = lastStatusSuccess,
                    playSoundOnDetect = playSoundOnDetect,
                    onBarcodeScanned = onBarcodeScanned,
                    onCollapse = onCollapse,
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "كاميرا الباركود متوقفة مؤقتاً",
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CameraAlt,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "كاميرا الباركود المباشرة",
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "اسمح بالكاميرا لمسح الأصناف مباشرة إلى السلة",
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Button(
                    onClick = { launcher.launch(Manifest.permission.CAMERA) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text("تشغيل")
                }
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier.testTag("inline_camera_collapse_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowUp,
                        contentDescription = "إخفاء الكاميرا",
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun InlineCameraPreview(
    lastStatusMessage: String?,
    lastStatusSuccess: Boolean,
    playSoundOnDetect: Boolean,
    onBarcodeScanned: (String) -> Unit,
    onCollapse: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val currentOnScanned by rememberUpdatedState(onBarcodeScanned)
    val accentColor = MaterialTheme.colorScheme.primary

    var camera by remember { mutableStateOf<Camera?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var activeAnalysis by remember { mutableStateOf<ImageAnalysis?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val lastScannedCode = remember { AtomicReference<String?>(null) }
    val lastScannedTime = remember { AtomicLong(0L) }
    val lastWarningTime = remember { AtomicLong(0L) }
    val disposed = remember { AtomicBoolean(false) }
    val resourcesClosed = remember { AtomicBoolean(false) }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_CODE_93,
                Barcode.FORMAT_ITF,
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_CODABAR,
            )
            .build()
        BarcodeScanning.getClient(options)
    }

    val stopCamera: () -> Unit = remember(context) {
        {
            try {
                activeAnalysis?.clearAnalyzer()
            } catch (_: Exception) {
            }
            try {
                if (torchEnabled) {
                    camera?.cameraControl?.enableTorch(false)
                }
            } catch (_: Exception) {
            }
            try {
                cameraProvider?.unbindAll()
            } catch (_: Exception) {
            }
            camera = null
            activeAnalysis = null
        }
    }

    val releaseAll: () -> Unit = remember(stopCamera, scanner, analysisExecutor) {
        {
            disposed.set(true)
            stopCamera()
            if (resourcesClosed.compareAndSet(false, true)) {
                try {
                    analysisExecutor.execute {
                        try {
                            scanner.close()
                        } catch (_: Exception) {
                        }
                    }
                } catch (_: Exception) {
                    try {
                        scanner.close()
                    } catch (_: Exception) {
                    }
                }
                analysisExecutor.shutdown()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            releaseAll()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                providerFuture.addListener(
                    {
                        if (disposed.get()) return@addListener
                        try {
                            val provider = providerFuture.get()
                            if (disposed.get()) {
                                provider.unbindAll()
                                return@addListener
                            }
                            cameraProvider = provider

                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { imageAnalysis ->
                                    imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                        val mediaImage = imageProxy.image
                                        if (mediaImage != null && !disposed.get()) {
                                            val inputImage = InputImage.fromMediaImage(
                                                mediaImage,
                                                imageProxy.imageInfo.rotationDegrees,
                                            )
                                            scanner.process(inputImage)
                                                .addOnSuccessListener { barcodes ->
                                                    if (disposed.get()) return@addOnSuccessListener
                                                    val value = barcodes
                                                        .firstOrNull { !it.rawValue.isNullOrBlank() }
                                                        ?.rawValue
                                                        ?.trim()
                                                    if (!value.isNullOrEmpty()) {
                                                        val now = System.currentTimeMillis()
                                                        val prevCode = lastScannedCode.get()
                                                        val prevTime = lastScannedTime.get()
                                                        val cooldownMs = if (value.equals(prevCode, ignoreCase = true)) 1800L else 700L
                                                        if (now - prevTime >= cooldownMs) {
                                                            lastScannedCode.set(value)
                                                            lastScannedTime.set(now)
                                                            view.post {
                                                                if (!disposed.get()) {
                                                                    if (playSoundOnDetect) {
                                                                        PosSoundEffects.playBarcodeBeep()
                                                                    }
                                                                    val feedback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                                                        HapticFeedbackConstants.CONFIRM
                                                                    } else {
                                                                        HapticFeedbackConstants.VIRTUAL_KEY
                                                                    }
                                                                    view.performHapticFeedback(feedback)
                                                                    currentOnScanned(value)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                .addOnFailureListener {
                                                    val now = System.currentTimeMillis()
                                                    if (!disposed.get() && now - lastWarningTime.get() >= 2500L) {
                                                        lastWarningTime.set(now)
                                                        PosSoundEffects.playBarcodeWarning()
                                                    }
                                                }
                                                .addOnCompleteListener {
                                                    imageProxy.close()
                                                }
                                        } else {
                                            imageProxy.close()
                                        }
                                    }
                                }
                            activeAnalysis = analysis

                            provider.unbindAll()
                            camera = provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis,
                            )
                        } catch (e: Exception) {
                            Log.e("InlineBarcodeCamera", "Failed to bind camera", e)
                            if (!disposed.get()) {
                                PosSoundEffects.playBarcodeWarning()
                                cameraError = "تعذّر تشغيل الكاميرا"
                            }
                        }
                    },
                    ContextCompat.getMainExecutor(ctx),
                )
                previewView
            },
        )

        // Subtle dark scrim & center scan laser guide
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = Color.Black.copy(alpha = 0.22f))
            val margin = 28.dp.toPx()
            drawLine(
                color = Color(0xFF46C4A2).copy(alpha = 0.85f),
                start = Offset(margin, size.height / 2f),
                end = Offset(size.width - margin, size.height / 2f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Top overlay row: live badge + flash + collapse
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color.Black.copy(alpha = 0.55f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF46C4A2)),
                    )
                    Text(
                        text = "كاميرا الباركود مباشرة",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        val hasFlash = camera?.cameraInfo?.hasFlashUnit() == true
                        if (hasFlash) {
                            torchEnabled = !torchEnabled
                            camera?.cameraControl?.enableTorch(torchEnabled)
                        }
                    },
                    modifier = Modifier.testTag("inline_camera_flash_button"),
                ) {
                    Icon(
                        imageVector = if (torchEnabled) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                        contentDescription = "تشغيل/إيقاف الفلاش",
                        tint = if (torchEnabled) Color(0xFFE5A849) else Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier.testTag("inline_camera_collapse_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowUp,
                        contentDescription = "إخفاء الكاميرا",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Bottom live status / prompt pill
        val bannerBg = when {
            cameraError != null -> Color(0xFFB3261E).copy(alpha = 0.85f)
            lastStatusMessage != null && lastStatusSuccess -> accentColor.copy(alpha = 0.88f)
            lastStatusMessage != null -> Color(0xFFB3261E).copy(alpha = 0.85f)
            else -> Color.Black.copy(alpha = 0.58f)
        }
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(99.dp),
            color = bannerBg,
        ) {
            Text(
                text = cameraError ?: lastStatusMessage ?: "وجّه الباركود للإضافة مباشرة إلى السلة",
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (lastStatusMessage != null) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }
    }
}
