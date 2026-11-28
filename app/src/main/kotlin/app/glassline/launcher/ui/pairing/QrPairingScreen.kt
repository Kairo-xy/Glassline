package app.glassline.launcher.ui.pairing

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.glassline.core.data.PairingCrypto
import app.glassline.core.data.QrCodeCodec
import app.glassline.core.glass.LiquidGlassSurface
import app.glassline.core.glass.LocalGlassConfig
import app.glassline.core.model.PairingBundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

@Composable
fun QrPairingScreen(
    onClose: () -> Unit,
    onCreateEncryptedPayload: suspend (pin: String) -> String,
    onDecryptAndApply: suspend (qrPayload: String, pin: String) -> Result<PairingBundle>,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassConfig.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Share, 1 = Scan

    val statusPadding = WindowInsets.statusBars.asPaddingValues()
    val navPadding = WindowInsets.navigationBars.asPaddingValues()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(glass.scrimColor)
            .padding(
                top = statusPadding.calculateTopPadding() + 8.dp,
                bottom = navPadding.calculateBottomPadding() + 12.dp,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiquidGlassSurface(cornerRadius = 18.dp) {
                IconButton(onClick = onClose, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = glass.contentPrimary,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "Encrypted QR Pairing",
                    style = MaterialTheme.typography.headlineSmall,
                    color = glass.contentPrimary,
                )
                Text(
                    text = "Zero-cloud AES-256-GCM layout & theme transfer",
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.contentSecondary,
                )
            }
        }

        // Mode Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PairingModeTab(
                icon = Icons.Rounded.QrCode2,
                label = "Share This Device",
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                modifier = Modifier.weight(1f),
            )
            PairingModeTab(
                icon = Icons.Rounded.QrCodeScanner,
                label = "Scan & Apply",
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                modifier = Modifier.weight(1f),
            )
        }

        if (selectedTab == 0) {
            ShareQrPane(
                onCreateEncryptedPayload = onCreateEncryptedPayload,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
        } else {
            ScanQrPane(
                onDecryptAndApply = onDecryptAndApply,
                onSuccessClose = onClose,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun PairingModeTab(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassConfig.current
    LiquidGlassSurface(
        modifier = modifier.clickable(onClick = onClick),
        cornerRadius = 18.dp,
        elevated = selected,
        borderWidth = if (selected) 1.5.dp else 0.8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) glass.accentColor else glass.contentSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) glass.accentColor else glass.contentPrimary,
            )
        }
    }
}

@Composable
private fun ShareQrPane(
    onCreateEncryptedPayload: suspend (pin: String) -> String,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassConfig.current
    var pairingPin by remember { mutableStateOf(PairingCrypto.generatePairingPin()) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var encodeError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pairingPin) {
        encodeError = null
        val result = withContext(Dispatchers.Default) {
            runCatching {
                val encrypted = onCreateEncryptedPayload(pairingPin)
                QrCodeCodec.encodeToBitmap(encrypted, sizePx = 680)
            }
        }
        result
            .onSuccess { bmp -> qrBitmap = bmp }
            .onFailure { err ->
                qrBitmap = null
                encodeError = err.message ?: "Unable to encode pairing QR"
            }
    }

    LiquidGlassSurface(
        modifier = modifier,
        cornerRadius = 28.dp,
        elevated = true,
        refractContent = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Text(
                text = "1. Scan on your second device\n2. Enter this confirmation PIN to decrypt",
                style = MaterialTheme.typography.bodyMedium,
                color = glass.contentSecondary,
                textAlign = TextAlign.Center,
            )

            Box(
                modifier = Modifier
                    .size(250.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White)
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = qrBitmap
                val err = encodeError
                when {
                    bmp != null -> Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Encrypted Glassline Pairing QR",
                        modifier = Modifier.fillMaxSize(),
                    )
                    err != null -> Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF1F2937),
                        textAlign = TextAlign.Center,
                    )
                    else -> Text(
                        text = "Generating encrypted QR…",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF475569),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = glass.accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Pairing PIN",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.contentSecondary,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${pairingPin.substring(0, 3)} ${pairingPin.substring(3, 6)}",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp,
                    color = glass.contentPrimary,
                )
            }

            OutlinedButton(onClick = { pairingPin = PairingCrypto.generatePairingPin() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Regenerate Key & QR")
            }
        }
    }
}

@Composable
private fun ScanQrPane(
    onDecryptAndApply: suspend (qrPayload: String, pin: String) -> Result<PairingBundle>,
    onSuccessClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glass = LocalGlassConfig.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    var capturedPayload by remember { mutableStateOf<String?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var decryptError by remember { mutableStateOf<String?>(null) }
    var isDecrypting by remember { mutableStateOf(false) }

    LiquidGlassSurface(
        modifier = modifier,
        cornerRadius = 28.dp,
        elevated = true,
    ) {
        if (!hasCameraPermission) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCodeScanner,
                    contentDescription = null,
                    tint = glass.accentColor,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Camera access is required to scan the encrypted pairing QR from your other device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.contentPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Grant Camera Permission")
                }
            }
        } else {
            val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
            val previewView = remember { PreviewView(context) }
            val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

            DisposableEffect(lifecycleOwner, capturedPayload == null) {
                if (capturedPayload != null) {
                    return@DisposableEffect onDispose {}
                }
                cameraError = null
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                val listener = Runnable {
                    val cameraProvider = runCatching { cameraProviderFuture.get() }.getOrNull()
                    if (cameraProvider == null) {
                        cameraError = "Camera service unavailable on this device"
                        return@Runnable
                    }
                    val preview = Preview.Builder().build().apply {
                        setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .apply {
                            setAnalyzer(cameraExecutor) { imageProxy ->
                                try {
                                    val plane = imageProxy.planes.firstOrNull()
                                    if (plane != null) {
                                        val width = imageProxy.width
                                        val height = imageProxy.height
                                        val rowStride = plane.rowStride
                                        val buffer = plane.buffer
                                        val yBytes = ByteArray(width * height)
                                        if (rowStride == width) {
                                            buffer.get(yBytes, 0, width * height)
                                        } else {
                                            val rowBuffer = ByteArray(rowStride)
                                            for (row in 0 until height) {
                                                val toRead = minOf(rowStride, buffer.remaining())
                                                buffer.get(rowBuffer, 0, toRead)
                                                System.arraycopy(rowBuffer, 0, yBytes, row * width, minOf(width, toRead))
                                            }
                                        }
                                        val decoded = QrCodeCodec.decodeFromYuv(yBytes, width, height)
                                        if (decoded != null && PairingCrypto.isValidPairingPayload(decoded)) {
                                            mainExecutor.execute {
                                                if (capturedPayload == null) {
                                                    capturedPayload = decoded
                                                }
                                            }
                                        }
                                    }
                                } finally {
                                    imageProxy.close()
                                }
                            }
                        }

                    val selector = when {
                        runCatching { cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(false) ->
                            CameraSelector.DEFAULT_BACK_CAMERA
                        runCatching { cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(false) ->
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        else -> null
                    }
                    if (selector == null) {
                        cameraError = "No camera detected on this device"
                        return@Runnable
                    }
                    runCatching {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            analysis,
                        )
                    }.onFailure {
                        cameraError = "Unable to start camera preview"
                    }
                }
                cameraProviderFuture.addListener(listener, mainExecutor)

                onDispose {
                    runCatching { cameraProviderFuture.get().unbindAll() }
                }
            }

            DisposableEffect(Unit) {
                onDispose { cameraExecutor.shutdown() }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (cameraError != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = null,
                            tint = glass.contentSecondary,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = cameraError ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.contentPrimary,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(28.dp)),
                    )
                    LiquidGlassSurface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(16.dp),
                        cornerRadius = 18.dp,
                        elevated = true,
                    ) {
                        Text(
                            text = "Point camera at the Glassline QR code",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.contentPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }

    val payload = capturedPayload
    if (payload != null) {
        AlertDialog(
            onDismissRequest = {
                capturedPayload = null
                pinInput = ""
                decryptError = null
            },
            title = { Text("Confirm & Decrypt Pairing") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Encrypted Glassline layout detected. Enter the 6-digit Pairing PIN shown on the sending device to verify and apply its theme & layout.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { next ->
                            if (next.length <= 6 && next.all { it.isDigit() }) {
                                pinInput = next
                                decryptError = null
                            }
                        },
                        label = { Text("6-Digit Pairing PIN") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    )
                    decryptError?.let { err ->
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = pinInput.length == 6 && !isDecrypting,
                    onClick = {
                        isDecrypting = true
                        decryptError = null
                        scope.launch {
                            onDecryptAndApply(payload, pinInput)
                                .onSuccess {
                                    isDecrypting = false
                                    capturedPayload = null
                                    onSuccessClose()
                                }
                                .onFailure {
                                    isDecrypting = false
                                    decryptError = "Incorrect PIN or corrupted pairing code."
                                }
                        }
                    },
                ) {
                    Text(if (isDecrypting) "Decrypting…" else "Confirm & Apply")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        capturedPayload = null
                        pinInput = ""
                        decryptError = null
                    },
                ) {
                    Text("Cancel")
                }
            },
        )
    }
}
