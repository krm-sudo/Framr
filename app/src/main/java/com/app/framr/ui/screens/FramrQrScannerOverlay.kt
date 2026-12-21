package com.app.framr.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.app.framr.data.AppLockManager
import com.app.framr.ui.components.bouncyClickable
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 100% custom in-app iOS 26/27 Code Scanner powered by CameraX + bundled offline ML Kit.
 * - Zero Google Play Services module download prompts.
 * - Zero redirect to Google Lens.
 * - Authentic iOS rounded corner viewfinder, subtle scan line, Liquid Glass top controls & torch toggle.
 */
@Composable
fun FramrQrScannerOverlay(
    visible: Boolean,
    isId: Boolean,
    onQrDetected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150)),
        modifier = Modifier
            .fillMaxSize()
            .zIndex(120f)
    ) {
        FramrQrScannerContent(
            isId = isId,
            onQrDetected = onQrDetected,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun FramrQrScannerContent(
    isId: Boolean,
    onQrDetected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var torchOn by remember { mutableStateOf(false) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var hasTorch by remember { mutableStateOf(false) }
    val alreadyScanned = remember { AtomicBoolean(false) }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPerm = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPerm) {
            AppLockManager.suppressNextRelock = true
            cameraPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    BackHandler(onBack = onDismiss)

    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember {
        val opts = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(opts)
    }

    val boundProvider = remember { arrayOfNulls<ProcessCameraProvider>(1) }
    val isDisposed = remember { java.util.concurrent.atomic.AtomicBoolean(false) }

    DisposableEffect(Unit) {
        onDispose {
            isDisposed.set(true)
            runCatching { activeCamera?.cameraControl?.enableTorch(false) }
            runCatching { boundProvider[0]?.unbindAll() }
            boundProvider[0] = null
            activeCamera = null
            runCatching { scanner.close() }
            runCatching { executor.shutdown() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (hasCameraPerm) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    val future = ProcessCameraProvider.getInstance(ctx)
                    future.addListener({
                        if (isDisposed.get()) return@addListener
                        val provider = runCatching { future.get() }.getOrNull() ?: return@addListener
                        boundProvider[0] = provider
                        val preview = Preview.Builder().build().apply {
                            setSurfaceProvider(previewView.surfaceProvider)
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setTargetResolution(Size(1280, 720))
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()

                        analysis.setAnalyzer(executor) { imageProxy ->
                            analyzeQrFrame(
                                imageProxy = imageProxy,
                                scanner = scanner,
                                alreadyScanned = alreadyScanned,
                                onRawValue = { raw ->
                                    previewView.post {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onQrDetected(raw)
                                    }
                                }
                            )
                        }

                        runCatching {
                            provider.unbindAll()
                            val cam = provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis
                            )
                            activeCamera = cam
                            hasTorch = cam.cameraInfo.hasFlashUnit()
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                }
            )

            // iOS-style translucent dark scrim with rounded square cutout + animated corner brackets
            val scanAnim = rememberInfiniteTransition(label = "qrScanLine")
            val lineProgress by scanAnim.animateFloat(
                initialValue = 0.08f,
                targetValue = 0.92f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1900, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "lineY"
            )

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            ) {
                val boxSize = (size.minDimension * 0.66f).coerceIn(210.dp.toPx(), 290.dp.toPx())
                val left = (size.width - boxSize) / 2f
                val top = (size.height - boxSize) / 2f - 18.dp.toPx()
                val cr = 30.dp.toPx()

                // Scrim
                drawRect(Color.Black.copy(alpha = 0.56f))

                // Clear cutout
                val cutoutPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(left, top, left + boxSize, top + boxSize),
                            cornerRadius = CornerRadius(cr, cr)
                        )
                    )
                }
                drawPath(cutoutPath, color = Color.Transparent, blendMode = BlendMode.Clear)

                // Soft glass hairline border around cutout
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(boxSize, boxSize),
                    cornerRadius = CornerRadius(cr, cr),
                    style = Stroke(width = 1.dp.toPx())
                )

                // 4 crisp iOS white corner brackets
                val stroke = 4.dp.toPx()
                val arm = 30.dp.toPx()
                val bracketColor = Color.White

                // Top-left
                drawLine(bracketColor, Offset(left + cr * 0.45f, top), Offset(left + arm, top), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(bracketColor, Offset(left, top + cr * 0.45f), Offset(left, top + arm), strokeWidth = stroke, cap = StrokeCap.Round)
                // Top-right
                drawLine(bracketColor, Offset(left + boxSize - arm, top), Offset(left + boxSize - cr * 0.45f, top), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(bracketColor, Offset(left + boxSize, top + cr * 0.45f), Offset(left + boxSize, top + arm), strokeWidth = stroke, cap = StrokeCap.Round)
                // Bottom-left
                drawLine(bracketColor, Offset(left + cr * 0.45f, top + boxSize), Offset(left + arm, top + boxSize), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(bracketColor, Offset(left, top + boxSize - arm), Offset(left, top + boxSize - cr * 0.45f), strokeWidth = stroke, cap = StrokeCap.Round)
                // Bottom-right
                drawLine(bracketColor, Offset(left + boxSize - arm, top + boxSize), Offset(left + boxSize - cr * 0.45f, top + boxSize), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(bracketColor, Offset(left + boxSize, top + boxSize - arm), Offset(left + boxSize, top + boxSize - cr * 0.45f), strokeWidth = stroke, cap = StrokeCap.Round)

                // Subtle animated scan line
                val ly = top + boxSize * lineProgress
                drawLine(
                    color = Color(0xFF0A84FF).copy(alpha = 0.85f),
                    start = Offset(left + 20.dp.toPx(), ly),
                    end = Offset(left + boxSize - 20.dp.toPx(), ly),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        } else {
            // Clean iOS permission fallback inside scanner
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = if (isId) "Izin Kamera Diperlukan" else "Camera Permission Required",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isId) "Untuk memindai kode QR langsung di Framr." else "To scan QR codes directly in Framr.",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF0A84FF))
                        .bouncyClickable(pressedScale = 0.95f) {
                            AppLockManager.suppressNextRelock = true
                            cameraPermLauncher.launch(Manifest.permission.CAMERA)
                        }
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = if (isId) "Izinkan Kamera" else "Allow Camera",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Top Floating Liquid Glass Controls (Close + Flashlight)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.48f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                    .bouncyClickable(pressedScale = 0.90f, onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Tutup",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            if (hasCameraPerm && hasTorch) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (torchOn) Color.White else Color.Black.copy(alpha = 0.48f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                        .bouncyClickable(pressedScale = 0.90f) {
                            torchOn = !torchOn
                            activeCamera?.cameraControl?.enableTorch(torchOn)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        contentDescription = "Lampu",
                        tint = if (torchOn) Color.Black else Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        // Single crisp bottom hint pill
        if (hasCameraPerm) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 42.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.Black.copy(alpha = 0.56f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 20.dp, vertical = 11.dp)
            ) {
                Text(
                    text = if (isId) "Arahkan ke QR Terima" else "Point at Receive QR",
                    color = Color.White,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
private fun analyzeQrFrame(
    imageProxy: androidx.camera.core.ImageProxy,
    scanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    alreadyScanned: AtomicBoolean,
    onRawValue: (String) -> Unit
) {
    if (alreadyScanned.get()) {
        imageProxy.close()
        return
    }
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }
    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    scanner.process(inputImage)
        .addOnSuccessListener { barcodes ->
            val match = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
            if (match != null && alreadyScanned.compareAndSet(false, true)) {
                onRawValue(match)
            }
        }
        .addOnCompleteListener {
            imageProxy.close()
        }
}
