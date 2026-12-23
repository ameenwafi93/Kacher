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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

@Composable
fun BarcodeScannerDialog(
    title: String = "مسح الباركود بالكاميرا",
    playSoundOnDetect: Boolean = true,
    onBarcodeScanned: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequested by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        permissionRequested = true
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            if (hasPermission) {
                CameraBarcodePreview(
                    title = title,
                    playSoundOnDetect = playSoundOnDetect,
                    onBarcodeScanned = onBarcodeScanned,
                    onDismiss = onDismiss,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .systemBarsPadding()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.CameraAlt,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "يلزم السماح باستخدام الكاميرا",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "نستخدم الكاميرا فقط لقراءة باركود المنتجات بسرعة في الكاشير وشاشة الأصناف.",
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { launcher.launch(Manifest.permission.CAMERA) },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(if (permissionRequested) "إعادة المحاولة" else "السماح بالكاميرا")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = "إغلاق",
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraBarcodePreview(
    title: String,
    playSoundOnDetect: Boolean,
    onBarcodeScanned: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val accentColor = MaterialTheme.colorScheme.primary

    var camera by remember { mutableStateOf<Camera?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var activeAnalysis by remember { mutableStateOf<ImageAnalysis?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    val scannedOnce = remember { AtomicBoolean(false) }
    val disposed = remember { AtomicBoolean(false) }
    val lastWarningTime = remember { AtomicLong(0L) }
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
                    // Close the ML Kit scanner after any in-flight frame on the single-thread executor finishes.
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
                    // Use TextureView inside Dialog windows to avoid SurfaceView/BLASTBufferQueue races on dismissal.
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
                                        if (mediaImage != null && !scannedOnce.get() && !disposed.get()) {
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
                                                    if (!value.isNullOrEmpty() && scannedOnce.compareAndSet(false, true)) {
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
                                                                stopCamera()
                                                                onBarcodeScanned(value)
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
                            Log.e("BarcodeScanner", "Failed to bind camera", e)
                            if (!disposed.get()) {
                                PosSoundEffects.playBarcodeWarning()
                                cameraError = "تعذّر تشغيل الكاميرا على هذا الجهاز."
                            }
                        }
                    },
                    ContextCompat.getMainExecutor(ctx),
                )
                previewView
            },
        )

        // Darkened frame with clear scanning cutout
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.55f))
            val boxW = size.width * 0.78f
            val boxH = (boxW * 0.62f).coerceAtMost(size.height * 0.36f)
            val left = (size.width - boxW) / 2f
            val top = (size.height - boxH) / 2f
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(left, top),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                blendMode = BlendMode.Clear,
            )
            // Corner brackets
            val strokeW = 4.dp.toPx()
            val cLen = 28.dp.toPx()
            val bracketColor = Color(0xFF46C4A2)
            // Top-left
            drawLine(bracketColor, Offset(left, top + cLen), Offset(left, top + 6f), strokeW, StrokeCap.Round)
            drawLine(bracketColor, Offset(left + 6f, top), Offset(left + cLen, top), strokeW, StrokeCap.Round)
            // Top-right
            drawLine(bracketColor, Offset(left + boxW - cLen, top), Offset(left + boxW - 6f, top), strokeW, StrokeCap.Round)
            drawLine(bracketColor, Offset(left + boxW, top + 6f), Offset(left + boxW, top + cLen), strokeW, StrokeCap.Round)
            // Bottom-left
            drawLine(bracketColor, Offset(left, top + boxH - cLen), Offset(left, top + boxH - 6f), strokeW, StrokeCap.Round)
            drawLine(bracketColor, Offset(left + 6f, top + boxH), Offset(left + cLen, top + boxH), strokeW, StrokeCap.Round)
            // Bottom-right
            drawLine(bracketColor, Offset(left + boxW - cLen, top + boxH), Offset(left + boxW - 6f, top + boxH), strokeW, StrokeCap.Round)
            drawLine(bracketColor, Offset(left + boxW, top + boxH - cLen), Offset(left + boxW, top + boxH - 6f), strokeW, StrokeCap.Round)
            // Subtle center guide line
            drawLine(
                color = accentColor.copy(alpha = 0.85f),
                start = Offset(left + 16.dp.toPx(), top + boxH / 2f),
                end = Offset(left + boxW - 16.dp.toPx(), top + boxH / 2f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Top controls (Close & Flash)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .systemBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    stopCamera()
                    onDismiss()
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "إغلاق الكاميرا", tint = Color.White)
            }
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            IconButton(
                onClick = {
                    val hasFlash = camera?.cameraInfo?.hasFlashUnit() == true
                    if (hasFlash) {
                        torchEnabled = !torchEnabled
                        camera?.cameraControl?.enableTorch(torchEnabled)
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
            ) {
                Icon(
                    imageVector = if (torchEnabled) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                    contentDescription = "تشغيل/إيقاف الفلاش",
                    tint = if (torchEnabled) Color(0xFFE5A849) else Color.White,
                )
            }
        }

        // Bottom hint
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color.Black.copy(alpha = 0.6f),
            ) {
                Text(
                    text = cameraError ?: "وجّه الكاميرا نحو الباركود ليتم قراءته تلقائياً",
                    color = if (cameraError != null) Color(0xFFFF8F86) else Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
