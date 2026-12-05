package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.OpticalVisionAnalyzer
import com.example.core.ZonaPista
import com.example.data.model.CameraRole
import com.example.ui.MetropolitanoUiState
import com.example.ui.MetropolitanoViewModel
import com.example.ui.theme.MxBorderSubtle
import com.example.ui.theme.MxCardDark
import com.example.ui.theme.MxCyan
import com.example.ui.theme.MxGreen
import com.example.ui.theme.MxOrange
import com.example.ui.theme.MxSurfaceDark
import com.example.ui.theme.MxTextSecondary
import com.example.ui.theme.MxVoid
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/**
 * Clean Optical Camera Antenna Screen (Antena 1 Meta, Antena 2 Refuerzo, Radar).
 * Respects object-fit: contain (FIT_CENTER) and silently applies ZonaPista controlled by Race Director.
 */
@Composable
fun CameraAntennaScreen(
    state: MetropolitanoUiState,
    vm: MetropolitanoViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPerm = granted }

    val latestState by rememberUpdatedState(state)
    var calibratedNotice by remember { mutableStateOf(false) }

    val analyzer = remember {
        OpticalVisionAnalyzer(
            getZonaPista = {
                val r = latestState.raceRoom
                ZonaPista(r.zonaTop.toInt(), r.zonaBottom.toInt(), r.zonaLeft.toInt(), r.zonaRight.toInt())
            },
            getRegisteredPilots = { latestState.roomPilots },
            isAutoAdaptable = { latestState.isAutoAdaptableCurve },
            getManualSensitivityPct = { latestState.manualSensitivityPct },
            getManualColorMatchPct = { latestState.manualColorMatchPct },
            isAntiGarbageEnabled = {
                latestState.selectedCameraRole != CameraRole.RADAR &&
                    latestState.raceRoom.modo != "libre" &&
                    latestState.raceRoom.estado != "warmup"
            },
            onCalibrationDone = { calibratedNotice = true },
            onLiveMetrics = { motion, match -> vm.onOpticalMetrics(motion, match) },
            onDetection = { event -> vm.onOpticalDetection(event) }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MxVoid)
    ) {
        // Top Bar
        Surface(color = MxSurfaceDark, border = BorderStroke(1.dp, MxBorderSubtle)) {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.navigateBack() }, modifier = Modifier.testTag("camera_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás", tint = Color.White)
                    }
                    Text("CÁMARA ANTENA · ${state.selectedCameraRole.label}", style = MaterialTheme.typography.titleMedium, color = MxCyan)
                }
                Button(
                    onClick = { analyzer.requestCalibration() },
                    colors = ButtonDefaults.buttonColors(containerColor = MxGreen, contentColor = Color.Black),
                    modifier = Modifier.testTag("camera_calibrate_button")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("CALIBRAR")
                }
            }
        }

        // Role Selector (Ant 1, Ant 2, Radar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CameraRole.entries.forEach { role ->
                FilterChip(
                    selected = state.selectedCameraRole == role,
                    onClick = { vm.setSelectedCameraRole(role) },
                    label = { Text(role.label.substringBefore(" ·"), style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MxCyan,
                        selectedLabelColor = Color.Black
                    )
                )
            }
        }

        // Clean Camera Preview (FIT_CENTER = faithful full sensor FOV, no crop controls over camera view)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        ) {
            if (!hasCameraPerm) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MxCardDark),
                    border = BorderStroke(1.dp, MxCyan),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = MxCyan, modifier = Modifier.size(40.dp))
                        Text("Permiso de cámara necesario para detección óptica 30 FPS", color = Color.White)
                        Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }) {
                            Text("ACTIVAR CÁMARA")
                        }
                    }
                }
            } else {
                CameraXPreviewWithZonaOverlay(
                    analyzer = analyzer,
                    zona = ZonaPista(
                        state.raceRoom.zonaTop.toInt(),
                        state.raceRoom.zonaBottom.toInt(),
                        state.raceRoom.zonaLeft.toInt(),
                        state.raceRoom.zonaRight.toInt()
                    ).validated(),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Telemetry Footer
        Card(
            colors = CardDefaults.cardColors(containerColor = MxSurfaceDark),
            border = BorderStroke(1.dp, MxBorderSubtle),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (calibratedNotice) "✅ Antena calibrada · Zona ${state.raceRoom.zonaTop}-${state.raceRoom.zonaBottom}%" else "Listo para calibrar fondo",
                        style = MaterialTheme.typography.labelLarge,
                        color = MxGreen
                    )
                    Text(
                        text = "Movimiento: ${state.liveMotionPct.roundToInt()}% · Match Color: ${state.liveColorMatchPct}% · Malla Ancha 30FPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MxTextSecondary
                    )
                }
                OutlinedButton(onClick = { vm.registerFinishLineCross(isRemoteAntenna = true) }) {
                    Text("TEST PASO")
                }
            }
        }
    }
}

@Composable
fun CameraXPreviewWithZonaOverlay(
    analyzer: OpticalVisionAnalyzer,
    zona: ZonaPista,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    Box(modifier = modifier.background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FIT_CENTER // Faithful full-sensor framing (object-fit: contain)
                }
                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                providerFuture.addListener({
                    try {
                        val cameraProvider = providerFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                            .build()
                            .also { it.setAnalyzer(executor, analyzer) }

                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis
                        )
                    } catch (_: Exception) {
                        // Graceful handling when running on headless emulator without camera hardware
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Green dashed ZONA DE PISTA overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val left = (zona.leftPct / 100f) * size.width
            val top = (zona.topPct / 100f) * size.height
            val w = ((zona.rightPct - zona.leftPct) / 100f) * size.width
            val h = ((zona.bottomPct - zona.topPct) / 100f) * size.height

            drawRect(
                color = MxGreen,
                topLeft = Offset(left, top),
                size = Size(w, h),
                style = Stroke(
                    width = 3.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                )
            )
        }
    }
}
