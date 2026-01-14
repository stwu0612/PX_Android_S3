package com.ezcaring.px.ui.screens.device

import android.Manifest
import android.util.Size
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.ezcaring.px.ui.components.*
import com.ezcaring.px.ui.theme.*

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun QRCodeScannerScreen(
    onQRCodeScanned: (String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (cameraPermissionState.status.isGranted) {
            CameraPreview(
                onQRCodeScanned = onQRCodeScanned
            )
        } else {
            // 請求權限
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(all = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "需要相機權限",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "請允許相機權限以掃描 QR Code",
                    color = Color.Gray,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                PrimaryButton(
                    text = "開啟相機權限",
                    onClick = { cameraPermissionState.launchPermissionRequest() }
                )
            }
        }
        
        // Overlay
        ScannerOverlay()
        
        // Back Button
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(all = 16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "關閉",
                tint = Color.White
            )
        }
        
        // Title
        Text(
            text = "掃描裝置 QR Code",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp)
        )
        
        // Hint
        Text(
            text = "將 QR Code 放入框內即可自動掃描",
            color = Color.Gray,
            fontSize = 14.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 100.dp)
        )
    }
}

@Composable
private fun CameraPreview(
    onQRCodeScanned: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    
    var isScanned by remember { mutableStateOf(false) }
    
    val previewView = remember { PreviewView(context) }
    
    LaunchedEffect(Unit) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            
            val preview = Preview.Builder()
                .build()
                .also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
            
            val imageAnalyzer = ImageAnalysis.Builder()
                .setTargetResolution(Size(1280, 720))
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(ContextCompat.getMainExecutor(context)) { imageProxy ->
                        if (!isScanned) {
                            processImage(imageProxy) { qrCode ->
                                isScanned = true
                                onQRCodeScanned(qrCode)
                            }
                        } else {
                            imageProxy.close()
                        }
                    }
                }
            
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageAnalyzer
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
            
        }, ContextCompat.getMainExecutor(context))
    }
    
    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private fun processImage(
    imageProxy: ImageProxy,
    onQRCodeFound: (String) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage != null) {
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        val scanner = BarcodeScanning.getClient()
        
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                for (barcode in barcodes) {
                    if (barcode.valueType == Barcode.TYPE_TEXT || 
                        barcode.valueType == Barcode.TYPE_URL) {
                        barcode.rawValue?.let { value ->
                            onQRCodeFound(value)
                            return@addOnSuccessListener
                        }
                    }
                }
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    } else {
        imageProxy.close()
    }
}

@Composable
private fun ScannerOverlay() {
    val scanAreaSize = 250.dp
    
    Box(modifier = Modifier.fillMaxSize()) {
        // Semi-transparent background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
        )
        
        // Scan area (transparent with border)
        Box(
            modifier = Modifier
                .size(scanAreaSize)
                .align(Alignment.Center)
                .clip(RoundedCornerShape(size = 16.dp))
                .background(Color.Transparent)
                .border(
                    width = 3.dp,
                    color = Primary600,
                    shape = RoundedCornerShape(size = 16.dp)
                )
        )
        
        // Corner decorations
        val cornerSize = 24.dp
        val cornerWidth = 4.dp
        
        // Top-left corner
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(x = -scanAreaSize / 2, y = -scanAreaSize / 2)
        ) {
            Box(
                modifier = Modifier
                    .size(cornerSize, cornerWidth)
                    .background(Primary600)
            )
            Box(
                modifier = Modifier
                    .size(cornerWidth, cornerSize)
                    .background(Primary600)
            )
        }
        
        // Top-right corner
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(x = scanAreaSize / 2 - cornerSize, y = -scanAreaSize / 2)
        ) {
            Box(
                modifier = Modifier
                    .size(cornerSize, cornerWidth)
                    .background(Primary600)
            )
            Box(
                modifier = Modifier
                    .offset(x = cornerSize - cornerWidth)
                    .size(cornerWidth, cornerSize)
                    .background(Primary600)
            )
        }
        
        // Bottom-left corner
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(x = -scanAreaSize / 2, y = scanAreaSize / 2 - cornerSize)
        ) {
            Box(
                modifier = Modifier
                    .offset(y = cornerSize - cornerWidth)
                    .size(cornerSize, cornerWidth)
                    .background(Primary600)
            )
            Box(
                modifier = Modifier
                    .size(cornerWidth, cornerSize)
                    .background(Primary600)
            )
        }
        
        // Bottom-right corner
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(x = scanAreaSize / 2 - cornerSize, y = scanAreaSize / 2 - cornerSize)
        ) {
            Box(
                modifier = Modifier
                    .offset(y = cornerSize - cornerWidth)
                    .size(cornerSize, cornerWidth)
                    .background(Primary600)
            )
            Box(
                modifier = Modifier
                    .offset(x = cornerSize - cornerWidth)
                    .size(cornerWidth, cornerSize)
                    .background(Primary600)
            )
        }
    }
}
