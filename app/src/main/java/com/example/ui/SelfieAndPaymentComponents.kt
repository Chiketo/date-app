package com.example.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.R
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import java.io.ByteArrayOutputStream
import java.io.File

// --- CAMERA PREVIEW COMPONENT ---
@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    cameraSelector: CameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA,
    onImageCaptureCreated: (ImageCapture) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            val executor = ContextCompat.getMainExecutor(ctx)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().apply {
                    setSurfaceProvider(previewView.surfaceProvider)
                }
                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                onImageCaptureCreated(imageCapture)

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageCapture
                    )
                } catch (e: Exception) {
                    Log.e("CameraPreview", "Camera binding failed", e)
                }
            }, executor)
            previewView
        },
        modifier = modifier
    )
}

// --- SELFIE VERIFICATION DIALOG ---
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun SelfieVerificationDialog(
    viewModel: DatingViewModel,
    poseInstruction: String,
    isVerifying: Boolean,
    selfieResult: com.example.data.SelfieVerificationResult?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }
    val cameraPermissionState = rememberPermissionState(permission = android.Manifest.permission.CAMERA)
    var useSimulatorFallback by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { onDismiss() }) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MidnightCard)
                .border(1.dp, SleekBorder, RoundedCornerShape(24.dp))
                .padding(24.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Title & Subtitle
                Text(
                    text = "Liveness Scan Shield",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = SleekTextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Biometric liveness verification protocol",
                    fontSize = 11.sp,
                    color = SleekTextPrimary.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Camera Preview or Permission State Frame
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clip(CircleShape)
                        .background(ComposeColor.Black)
                        .border(3.dp, if (selfieResult?.isMatching == true) SecureGreen else AmethystNeon, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isVerifying) {
                        // Matrix scanning lines
                        val transition = rememberInfiniteTransition(label = "scan")
                        val rotation by transition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1500, easing = LinearEasing)
                            ),
                            label = "rot"
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = AmethystNeon,
                                startAngle = rotation,
                                sweepAngle = 270f,
                                useCenter = false,
                                style = Stroke(width = 6f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "SCANNING",
                                fontWeight = FontWeight.Bold,
                                color = AmethystNeon,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Evaluating liveness...",
                                fontSize = 10.sp,
                                color = ComposeColor.White.copy(0.7f)
                            )
                        }
                    } else if (selfieResult?.isMatching == true) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Success",
                            tint = SecureGreen,
                            modifier = Modifier.size(64.dp)
                        )
                    } else if (cameraPermissionState.status.isGranted && !useSimulatorFallback) {
                        // Camera live preview
                        CameraPreview(
                            modifier = Modifier.fillMaxSize(),
                            onImageCaptureCreated = { capture ->
                                imageCapture = capture
                            }
                        )
                        // Scanner reticle
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(1.dp, AmethystNeon.copy(alpha = 0.3f), CircleShape)
                        )
                    } else {
                        // Simulated scan fallback visualizer
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = AmethystNeon.copy(alpha = 0.08f),
                                radius = size.width / 2.2f
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                            Icon(
                                imageVector = Icons.Default.Face,
                                contentDescription = "Camera Permission Required",
                                tint = AmethystNeon.copy(alpha = 0.7f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (useSimulatorFallback) "Simulation Camera Active" else "Camera Permission Required",
                                fontSize = 11.sp,
                                color = ComposeColor.White.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Required Pose Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MidnightBg)
                        .border(1.dp, SleekBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "MIMIC THIS REQUIRED POSE:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = AmethystNeon,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = poseInstruction,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SleekTextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Generate Pose",
                                tint = AmethystNeon,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { viewModel.generateRandomPose() }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Results Feedback block
                if (selfieResult != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selfieResult.isMatching) SecureGreen.copy(0.12f) else CoralPink.copy(0.12f))
                            .border(1.dp, if (selfieResult.isMatching) SecureGreen.copy(0.3f) else CoralPink.copy(0.3f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (selfieResult.isMatching) Icons.Default.Verified else Icons.Default.Error,
                            contentDescription = "Status",
                            tint = if (selfieResult.isMatching) SecureGreen else CoralPink,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = selfieResult.feedback,
                            fontSize = 11.sp,
                            color = if (selfieResult.isMatching) SecureGreen else CoralPink,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Control Action Buttons
                Row(modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onDismiss() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MidnightBg,
                            contentColor = SleekTextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                    ) {
                        Text(text = "Close", fontSize = 13.sp)
                    }

                    if (cameraPermissionState.status.isGranted && !useSimulatorFallback) {
                        // Action button to capture photo using CameraX
                        Button(
                            onClick = {
                                val cap = imageCapture
                                if (cap != null) {
                                    val cacheFile = File(context.cacheDir, "temp_selfie_${System.currentTimeMillis()}.jpg")
                                    val options = ImageCapture.OutputFileOptions.Builder(cacheFile).build()
                                    cap.takePicture(
                                        options,
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                                try {
                                                    val bitmap = BitmapFactory.decodeFile(cacheFile.absolutePath)
                                                    if (bitmap != null) {
                                                        val bos = ByteArrayOutputStream()
                                                        bitmap.compress(Bitmap.CompressFormat.JPEG, 60, bos)
                                                        val base64 = Base64.encodeToString(bos.toByteArray(), Base64.DEFAULT)
                                                        viewModel.executeSelfieCheck(base64)
                                                    } else {
                                                        viewModel.executeSelfieCheck(null)
                                                    }
                                                } catch (e: Exception) {
                                                    Log.e("SelfieDialog", "Error compression", e)
                                                    viewModel.executeSelfieCheck(null)
                                                } finally {
                                                    cacheFile.delete()
                                                }
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                Log.e("SelfieDialog", "Image save error", exception)
                                                viewModel.executeSelfieCheck(null)
                                            }
                                        }
                                    )
                                } else {
                                    viewModel.executeSelfieCheck(null)
                                }
                            },
                            enabled = !isVerifying && selfieResult?.isMatching != true,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmethystNeon,
                                contentColor = ComposeColor.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("selfie_scan_button")
                        ) {
                            Text(
                                text = if (isVerifying) "Verifying..." else "Capture Pose",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        // Grant Permission or Simulate Capture if unavailable
                        Column(modifier = Modifier.weight(1.2f)) {
                            Button(
                                onClick = {
                                    if (!cameraPermissionState.status.isGranted) {
                                        cameraPermissionState.launchPermissionRequest()
                                    } else {
                                        useSimulatorFallback = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmethystNeon,
                                    contentColor = ComposeColor.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(text = "Grant Camera", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Or use emulator fallback:",
                                fontSize = 8.sp,
                                color = SleekTextPrimary.copy(alpha = 0.5f),
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Button(
                                onClick = {
                                    useSimulatorFallback = true
                                    viewModel.executeSelfieCheck(null)
                                },
                                enabled = !isVerifying && selfieResult?.isMatching != true,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SecureGreen,
                                    contentColor = ComposeColor.White
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().height(30.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(text = "Simulate Scan", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- ID VERIFICATION DIALOG ---
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun IDVerificationDialog(
    viewModel: DatingViewModel,
    isScanning: Boolean,
    idResult: String?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedIdType by remember { mutableStateOf("Passport") }
    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }
    val cameraPermissionState = rememberPermissionState(permission = android.Manifest.permission.CAMERA)
    var useSimulatorFallback by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { onDismiss() }) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MidnightCard)
                .border(1.dp, SleekBorder, RoundedCornerShape(24.dp))
                .padding(24.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Title & Subtitle
                Text(
                    text = "Document Laser Scanner",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = SleekTextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Government Database Validation Scan",
                    fontSize = 11.sp,
                    color = SleekTextPrimary.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                // ID Selection Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("Passport", "Driver's Lic", "National ID").forEach { type ->
                        val active = selectedIdType == type
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) AmethystDeep.copy(0.3f) else MidnightBg)
                                .border(
                                    1.dp,
                                    if (active) AmethystNeon else ComposeColor.White.copy(0.1f),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedIdType = type }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = type,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) AmethystNeon else DarkTextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // ID Scanning Frame Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ComposeColor.Black)
                        .border(1.dp, if (idResult != null) SecureGreen else AmethystNeon.copy(0.3f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isScanning) {
                        // Laser Sweeping Line Animation
                        val infiniteTransition = rememberInfiniteTransition(label = "laser")
                        val laserOffsetY by infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 140f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1200, easing = EaseInOutQuad),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "laser_y"
                        )

                        // Draw scanning laser beam
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .offset(y = (laserOffsetY - 70).dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            ComposeColor.Transparent,
                                            CoralPink,
                                            ComposeColor.Transparent
                                        )
                                    )
                                )
                        )

                        Text(
                            text = "Optical OCR scanning...",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = CoralPink
                        )
                    } else if (idResult != null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Verified ID",
                                tint = SecureGreen,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = idResult,
                                fontSize = 11.sp,
                                color = SecureGreen,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (cameraPermissionState.status.isGranted && !useSimulatorFallback) {
                        // BACK Camera Preview
                        CameraPreview(
                            modifier = Modifier.fillMaxSize(),
                            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA,
                            onImageCaptureCreated = { capture ->
                                imageCapture = capture
                            }
                        )

                        // Overlaid Reticle frame simulating ID outline scan area
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                                .border(1.dp, AmethystNeon.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        )
                    } else {
                        // Simulated preview fallback
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                            Icon(
                                imageVector = Icons.Default.CreditCard,
                                contentDescription = "ID Scanner",
                                tint = AmethystNeon.copy(alpha = 0.4f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (useSimulatorFallback) "Simulation Scanner Active" else "Camera Permission Required",
                                fontSize = 11.sp,
                                color = ComposeColor.White.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Control Action Buttons
                Row(modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onDismiss() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MidnightBg,
                            contentColor = SleekTextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                    ) {
                        Text(text = "Close", fontSize = 13.sp)
                    }

                    if (cameraPermissionState.status.isGranted && !useSimulatorFallback) {
                        Button(
                            onClick = {
                                val cap = imageCapture
                                if (cap != null) {
                                    val cacheFile = File(context.cacheDir, "temp_id_${System.currentTimeMillis()}.jpg")
                                    val options = ImageCapture.OutputFileOptions.Builder(cacheFile).build()
                                    cap.takePicture(
                                        options,
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                                try {
                                                    val bitmap = BitmapFactory.decodeFile(cacheFile.absolutePath)
                                                    if (bitmap != null) {
                                                        val bos = ByteArrayOutputStream()
                                                        bitmap.compress(Bitmap.CompressFormat.JPEG, 60, bos)
                                                        val base64 = Base64.encodeToString(bos.toByteArray(), Base64.DEFAULT)
                                                        viewModel.executeIDCheck(selectedIdType, base64)
                                                    } else {
                                                        viewModel.executeIDCheck(selectedIdType, null)
                                                    }
                                                } catch (e: Exception) {
                                                    Log.e("IDDialog", "Error compressing", e)
                                                    viewModel.executeIDCheck(selectedIdType, null)
                                                } finally {
                                                    cacheFile.delete()
                                                }
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                Log.e("IDDialog", "Image save error", exception)
                                                viewModel.executeIDCheck(selectedIdType, null)
                                            }
                                        }
                                    )
                                } else {
                                    viewModel.executeIDCheck(selectedIdType, null)
                                }
                            },
                            enabled = !isScanning && idResult == null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmethystNeon,
                                contentColor = MidnightBg
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("id_scan_trigger")
                        ) {
                            Text(
                                text = if (isScanning) "Scanning..." else "Capture ID",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        Column(modifier = Modifier.weight(1.5f)) {
                            Button(
                                onClick = {
                                    if (!cameraPermissionState.status.isGranted) {
                                        cameraPermissionState.launchPermissionRequest()
                                    } else {
                                        useSimulatorFallback = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmethystNeon,
                                    contentColor = MidnightBg
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(text = "Grant Camera", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Or use emulator fallback:",
                                fontSize = 8.sp,
                                color = SleekTextPrimary.copy(alpha = 0.5f),
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Button(
                                onClick = {
                                    useSimulatorFallback = true
                                    viewModel.executeIDCheck(selectedIdType, null)
                                },
                                enabled = !isScanning && idResult == null,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SecureGreen,
                                    contentColor = ComposeColor.White
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().height(30.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(text = "Simulate Scan", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- ZIMPAYMENTS DIALOG ---
@Composable
fun ZimPaymentsDialog(
    viewModel: DatingViewModel,
    onDismiss: () -> Unit
) {
    var currencyByUSD by remember { mutableStateOf(true) } // true for USD, false for ZiG
    var paymentMethod by remember { mutableStateOf("ecocash") } // ecocash, onemoney, telecash, zipit, card
    var phoneNumber by remember { mutableStateOf("") }
    var cardNumber by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }
    var cardCvv by remember { mutableStateOf("") }
    var accountReference by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var hasPaidSuccess by remember { mutableStateOf(false) }

    val softwareKeyboardController = LocalSoftwareKeyboardController.current

    val costAmountString = if (currencyByUSD) "$4.99 USD" else "135.00 ZiG"

    Dialog(onDismissRequest = { if (!isProcessing) onDismiss() }) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MidnightCard)
                .border(1.dp, SleekBorder, RoundedCornerShape(24.dp))
                .padding(24.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (hasPaidSuccess) {
                    // Success Transaction Screen
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(SecureGreen.copy(0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Success check",
                            tint = SecureGreen,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Premium Activated!",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = SecureGreen
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Thank you for upgrading. Your VeriDate Safe Enclave premium credentials have been locked. Full communication and unlimited verification is now live.",
                        fontSize = 12.sp,
                        color = SleekTextPrimary.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            viewModel.activatePremium()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SecureGreen,
                            contentColor = ComposeColor.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("payment_complete_done")
                    ) {
                        Text(text = "Done", fontWeight = FontWeight.Bold)
                    }
                } else if (isProcessing) {
                    // Transaction Processing Loader
                    CircularProgressIndicator(
                        color = AmethystNeon,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "Processing Transaction...",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SleekTextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = when (paymentMethod) {
                            "ecocash" -> "Initiating EcoCash USSD push notification for $costAmountString to phone $phoneNumber..."
                            "onemoney" -> "Pinging NetOne OneMoney mobile wallet platform for $costAmountString..."
                            "telecash" -> "Sending Telecash voucher instructions to $phoneNumber..."
                            "zipit" -> "Validating instant ZIPIT bank transfer reference..."
                            else -> "Authorizing secure card debit transaction via ZimSwitch gateway..."
                        },
                        fontSize = 11.sp,
                        color = SleekTextPrimary.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    // Auto transition simulation
                    LaunchedEffect(Unit) {
                        kotlinx.coroutines.delay(4000)
                        isProcessing = false
                        hasPaidSuccess = true
                    }
                } else {
                    // Main Payment Menu
                    Text(
                        text = "ZimPayments Enclave Upgrade",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SleekTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Unlock complete communication logs",
                        fontSize = 11.sp,
                        color = SleekTextPrimary.copy(alpha = 0.6f)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Currency Switcher Row
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MidnightBg)
                            .padding(4.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (currencyByUSD) MidnightCard else ComposeColor.Transparent)
                                    .clickable { currencyByUSD = true }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "USD ($4.99)",
                                    fontSize = 12.sp,
                                    fontWeight = if (currencyByUSD) FontWeight.Bold else FontWeight.Medium,
                                    color = if (currencyByUSD) AmethystNeon else SleekTextPrimary.copy(alpha = 0.7f)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (!currencyByUSD) MidnightCard else ComposeColor.Transparent)
                                    .clickable { currencyByUSD = false }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "ZiG (135 ZiG)",
                                    fontSize = 12.sp,
                                    fontWeight = if (!currencyByUSD) FontWeight.Bold else FontWeight.Medium,
                                    color = if (!currencyByUSD) AmethystNeon else SleekTextPrimary.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Payment Method Tabs Selection (Horizontal Scroll/Row)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("ecocash", "onemoney", "zipit", "card").forEach { method ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (paymentMethod == method) AmethystDeep else MidnightBg)
                                    .border(1.dp, if (paymentMethod == method) AmethystNeon else ComposeColor.Transparent, RoundedCornerShape(8.dp))
                                    .clickable { paymentMethod = method }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = when (method) {
                                            "ecocash" -> Icons.Default.PhoneAndroid
                                            "onemoney" -> Icons.Default.DialerSip
                                            "zipit" -> Icons.Default.AccountBalance
                                            else -> Icons.Default.CreditCard
                                        },
                                        contentDescription = method,
                                        tint = if (paymentMethod == method) AmethystNeon else SleekTextPrimary.copy(alpha = 0.6f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = when (method) {
                                            "ecocash" -> "EcoCash"
                                            "onemoney" -> "OneMoney"
                                            "zipit" -> "ZIPIT"
                                            else -> "Card"
                                        },
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (paymentMethod == method) AmethystNeon else SleekTextPrimary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Context-Specific Forms
                    when (paymentMethod) {
                        "ecocash", "onemoney" -> {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Mobile Wallet Number",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SleekTextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = phoneNumber,
                                    onValueChange = { phoneNumber = it },
                                    placeholder = { Text("e.g. 0771234567") },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Phone,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { softwareKeyboardController?.hide() }
                                    ),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AmethystNeon,
                                        unfocusedBorderColor = SleekBorder,
                                        focusedContainerColor = MidnightBg,
                                        unfocusedContainerColor = MidnightBg,
                                        focusedTextColor = SleekTextPrimary,
                                        unfocusedTextColor = SleekTextPrimary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("payment_phone_input")
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Enter your Econet/NetOne registered mobile number. A secure USSD push request will trigger automatically on your device.",
                                    fontSize = 9.sp,
                                    color = SleekTextPrimary.copy(alpha = 0.5f)
                                )
                            }
                        }
                        "zipit" -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MidnightBg)
                                    .border(1.dp, SleekBorder, RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Transfer Bank:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SleekTextPrimary)
                                    Text("CABS / Steward Bank", fontSize = 11.sp, color = SleekTextPrimary)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("ZIPIT Code / Acc:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SleekTextPrimary)
                                    Text("1009-8827-1192", fontSize = 11.sp, color = SleekTextPrimary)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Recipient Name:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SleekTextPrimary)
                                    Text("VeriDate Dating Enclave", fontSize = 11.sp, color = SleekTextPrimary)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = accountReference,
                                    onValueChange = { accountReference = it },
                                    placeholder = { Text("Transfer Reference Number") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AmethystNeon,
                                        unfocusedBorderColor = SleekBorder,
                                        focusedContainerColor = MidnightCard,
                                        unfocusedContainerColor = MidnightCard,
                                        focusedTextColor = SleekTextPrimary,
                                        unfocusedTextColor = SleekTextPrimary
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        "card" -> {
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = cardNumber,
                                    onValueChange = { cardNumber = it },
                                    placeholder = { Text("Card Number (ZimSwitch / Visa)") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AmethystNeon,
                                        unfocusedBorderColor = SleekBorder,
                                        focusedContainerColor = MidnightBg,
                                        unfocusedContainerColor = MidnightBg,
                                        focusedTextColor = SleekTextPrimary,
                                        unfocusedTextColor = SleekTextPrimary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = cardExpiry,
                                        onValueChange = { cardExpiry = it },
                                        placeholder = { Text("MM/YY") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = AmethystNeon,
                                            unfocusedBorderColor = SleekBorder,
                                            focusedContainerColor = MidnightBg,
                                            unfocusedContainerColor = MidnightBg,
                                            focusedTextColor = SleekTextPrimary,
                                            unfocusedTextColor = SleekTextPrimary
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = cardCvv,
                                        onValueChange = { cardCvv = it },
                                        placeholder = { Text("CVV") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = AmethystNeon,
                                            unfocusedBorderColor = SleekBorder,
                                            focusedContainerColor = MidnightBg,
                                            unfocusedContainerColor = MidnightBg,
                                            focusedTextColor = SleekTextPrimary,
                                            unfocusedTextColor = SleekTextPrimary
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Trigger Transaction Actions
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onDismiss() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MidnightBg,
                                contentColor = SleekTextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 6.dp)
                        ) {
                            Text(text = "Cancel", fontSize = 13.sp)
                        }

                        Button(
                            onClick = {
                                if (paymentMethod == "zipit" && accountReference.isBlank()) return@Button
                                if ((paymentMethod == "ecocash" || paymentMethod == "onemoney") && phoneNumber.isBlank()) return@Button
                                isProcessing = true
                            },
                            enabled = when (paymentMethod) {
                                "ecocash", "onemoney" -> phoneNumber.isNotBlank()
                                "zipit" -> accountReference.isNotBlank()
                                else -> cardNumber.isNotBlank()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmethystNeon,
                                contentColor = ComposeColor.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("payment_submit_button")
                        ) {
                            Text(
                                text = "Pay $costAmountString",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
