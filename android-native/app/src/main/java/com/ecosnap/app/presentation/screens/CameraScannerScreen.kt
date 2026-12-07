package com.ecosnap.app.presentation.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.ecosnap.app.camera.BarcodeScanOutcome
import com.ecosnap.app.core.theme.EcoColors
import com.ecosnap.app.domain.model.WasteCategory
import com.ecosnap.app.presentation.components.DetectionResultSection
import com.ecosnap.app.presentation.components.EcoCard
import com.ecosnap.app.presentation.viewmodel.ScannerUiState
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.io.File
import java.util.concurrent.Executors

@Composable
fun CameraScannerScreen(
    state: ScannerUiState,
    onAnalyzeUri: (Uri) -> Unit,
    onLiveBarcodeDetected: (BarcodeScanOutcome) -> Unit,
    onDismissBarcode: () -> Unit,
    onResetScan: () -> Unit,
    onNavigateToPickup: (String, WasteCategory) -> Unit,
    onNavigateCenter: (com.ecosnap.app.domain.model.RecyclingCenter) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scrollState = rememberScrollState()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAnalyzeUri(uri)
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("AI Waste Scanner", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Point camera or pick a gallery photo", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(shape = RoundedCornerShape(16.dp), color = EcoColors.SoftGreenBg) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Memory, contentDescription = null, tint = EcoColors.PrimaryGreen, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("LiteRT On-Device", color = EcoColors.PrimaryGreen, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                }
            }
        }

        // Barcode Banner if scanned
        if (state.barcodeResult != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = EcoColors.BlueInfoBg,
                border = BorderStroke(1.dp, EcoColors.BlueInfo.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.QrCode, contentDescription = null, tint = EcoColors.BlueInfo)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${state.barcodeResult.formatLabel} Detected", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EcoColors.BlueInfo)
                        Text(state.barcodeResult.rawValue, fontSize = 12.sp)
                    }
                    IconButton(onClick = onDismissBarcode) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss")
                    }
                }
            }
        }

        // Camera / Captured Preview Card
        EcoCard {
            if (state.capturedUri == null) {
                if (hasCameraPermission) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black)
                    ) {
                        CameraXPreviewBox(
                            lifecycleOwner = lifecycleOwner,
                            onImageCaptureReady = { imageCapture = it },
                            onBarcodeFound = { raw ->
                                if (state.barcodeResult == null) {
                                    onLiveBarcodeDetected(BarcodeScanOutcome("Barcode / QR", raw))
                                }
                            }
                        )

                        // Viewfinder Guide Box
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(210.dp)
                                .border(2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                        )

                        // Bottom Controls: Gallery + Shutter
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.size(48.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Color.White.copy(alpha = 0.9f))
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = "Upload from Gallery", tint = EcoColors.PrimaryGreen)
                            }

                            Surface(
                                onClick = {
                                    val cap = imageCapture ?: return@Surface
                                    val photoFile = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
                                    val outOpts = ImageCapture.OutputFileOptions.Builder(photoFile).build()
                                    cap.takePicture(
                                        outOpts,
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                                onAnalyzeUri(Uri.fromFile(photoFile))
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                Log.e("CameraScanner", "Capture failed", exception)
                                            }
                                        }
                                    )
                                },
                                modifier = Modifier.size(68.dp),
                                shape = CircleShape,
                                color = EcoColors.PrimaryGreen,
                                border = BorderStroke(3.dp, Color.White),
                                shadowElevation = 6.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = "Capture Waste", tint = Color.White, modifier = Modifier.size(30.dp))
                                }
                            }

                            Spacer(Modifier.size(48.dp))
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = EcoColors.PrimaryGreen, modifier = Modifier.size(48.dp))
                        Text("Camera permission helps scan waste live", fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = EcoColors.PrimaryGreen)
                            ) {
                                Text("Grant Camera")
                            }
                            OutlinedButton(
                                onClick = {
                                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pick Photo")
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    AsyncImage(
                        model = state.capturedUri,
                        contentDescription = "Captured waste item",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Button(
                        onClick = onResetScan,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Black.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retake")
                    }
                }
            }
        }

        if (state.isAnalyzing) {
            EcoCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = EcoColors.PrimaryGreen, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Classifying waste with LiteRT...", fontWeight = FontWeight.Medium)
                }
            }
        }

        if (!state.errorMessage.isNullOrBlank()) {
            EcoCard(containerColor = Color(0xFFFFEBEE)) {
                Text("Classification Error", fontWeight = FontWeight.Bold, color = EcoColors.RedError)
                Spacer(Modifier.height(4.dp))
                Text(state.errorMessage, fontSize = 13.sp)
            }
        }

        state.detectionResponse?.let { response ->
            DetectionResultSection(
                response = response,
                recommendedCenters = state.recommendedCenters,
                onNavigateCenter = onNavigateCenter,
                onSchedulePickup = {
                    onNavigateToPickup(
                        state.recordedItemId ?: "manual-${System.currentTimeMillis()}",
                        response.result.primaryCategory
                    )
                },
                onScanAnother = onResetScan
            )
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraXPreviewBox(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onImageCaptureReady: (ImageCapture) -> Unit,
    onBarcodeFound: (String) -> Unit
) {
    val context = LocalContext.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember { BarcodeScanning.getClient() }
    val currentOnBarcode by rememberUpdatedState(onBarcodeFound)

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
            barcodeScanner.close()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                val provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()
                onImageCaptureReady(capture)

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analyzer ->
                        var lastScanMs = 0L
                        analyzer.setAnalyzer(cameraExecutor) { imageProxy ->
                            val now = System.currentTimeMillis()
                            val mediaImage = imageProxy.image
                            if (mediaImage != null && now - lastScanMs > 1800L) {
                                lastScanMs = now
                                val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                barcodeScanner.process(input)
                                    .addOnSuccessListener { list ->
                                        list.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue?.let { code ->
                                            currentOnBarcode(code)
                                        }
                                    }
                                    .addOnCompleteListener { imageProxy.close() }
                            } else {
                                imageProxy.close()
                            }
                        }
                    }

                runCatching {
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        capture,
                        analysis
                    )
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}
