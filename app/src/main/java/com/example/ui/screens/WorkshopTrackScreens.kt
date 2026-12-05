package com.example.ui.screens

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.TrainingMode
import com.example.data.model.VehicleCatalog
import com.example.data.model.computeSpeedKmh
import com.example.data.model.formatLapTime
import com.example.ui.MetropolitanoUiState
import com.example.ui.MetropolitanoViewModel
import com.example.ui.theme.MxBorderSubtle
import com.example.ui.theme.MxCardDark
import com.example.ui.theme.MxCardElevated
import com.example.ui.theme.MxCyan
import com.example.ui.theme.MxGold
import com.example.ui.theme.MxGreen
import com.example.ui.theme.MxOledBlack
import com.example.ui.theme.MxOrange
import com.example.ui.theme.MxRed
import com.example.ui.theme.MxSurfaceDark
import com.example.ui.theme.MxTextMuted
import com.example.ui.theme.MxTextSecondary
import com.example.ui.theme.MxYellow
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WorkshopTabContent(
    state: MetropolitanoUiState,
    vm: MetropolitanoViewModel,
    modifier: Modifier = Modifier
) {
    val vehicle = VehicleCatalog.byId(state.selectedVehicleId)
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) vm.setRealPhotoUri(uri.toString())
    }

    val explodeProgress by animateFloatAsState(
        targetValue = if (state.is3dExploded) 1f else 0f,
        label = "explodeAnim"
    )

    val rotationYaw = if (state.is3dAutoRotate) {
        val transition = rememberInfiniteTransition(label = "yaw")
        val angle by transition.animateFloat(
            initialValue = -16f,
            targetValue = 16f,
            animationSpec = infiniteRepeatable(
                animation = tween(3200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "yawVal"
        )
        angle
    } else 0f

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        // Workshop Mat & 3D Showcase / Real Photo Stage
        Card(
            colors = CardDefaults.cardColors(containerColor = MxCardDark),
            border = BorderStroke(1.dp, MxBorderSubtle),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Telemetry workshop mat grid
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 48.dp.toPx()
                    var x = 0f
                    while (x < size.width) {
                        drawLine(Color(0x18FFFFFF), Offset(x, 0f), Offset(x, size.height), 1f)
                        x += step
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(Color(0x18FFFFFF), Offset(0f, y), Offset(size.width, y), 1f)
                        y += step
                    }
                }

                // Real Photo vs 3D Model Showcase (strictly mutually exclusive)
                if (state.showRealPhoto && state.realPhotoUri.isNotBlank()) {
                    AsyncImage(
                        model = state.realPhotoUri,
                        contentDescription = "Foto real de mi moto",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    )
                } else {
                    Image(
                        painter = painterResource(id = vehicle.heroRes),
                        contentDescription = vehicle.brandModel,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                            .graphicsLayer {
                                rotationY = rotationYaw
                                scaleX = 1f - explodeProgress * 0.12f
                                scaleY = 1f - explodeProgress * 0.12f
                            }
                    )
                }

                // Radial Explode Sub-parts Overlay
                if (state.is3dExploded && vehicle.explodeParts.isNotEmpty() && !state.showRealPhoto) {
                    vehicle.explodeParts.forEach { part ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xEC0C1018)),
                            border = BorderStroke(1.dp, MxOrange),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset {
                                    IntOffset(
                                        x = (part.offsetX * 125.dp.toPx() * explodeProgress).roundToInt(),
                                        y = (part.offsetY * 145.dp.toPx() * explodeProgress).roundToInt()
                                    )
                                }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                Text(part.name, style = MaterialTheme.typography.labelSmall, color = MxOrange)
                                Text(part.spec, style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }

                // HUD overlays (hidden when Clean View active in landscape)
                if (!state.isCleanWorkshopView) {
                    // Compact Top-Left Vehicle Carousel (no native select)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xEE0C1018))
                            .border(1.dp, MxBorderSubtle, RoundedCornerShape(12.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = { vm.cycleVehicle(-1) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("vehicle_prev_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Anterior", tint = MxOrange)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(vehicle.brandModel, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("${vehicle.modalidad} · ${vehicle.weightKg}", style = MaterialTheme.typography.labelSmall, color = MxCyan)
                        }
                        IconButton(
                            onClick = { vm.cycleVehicle(1) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("vehicle_next_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Siguiente", tint = MxOrange)
                        }
                    }

                    // Controls: Top-Right in Landscape, Bottom in Portrait
                    val controlsModifier = if (isLandscape) {
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    } else {
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                            .fillMaxWidth()
                    }

                    Column(
                        modifier = controlsModifier,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = if (isLandscape) Modifier else Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (state.realPhotoUri.isBlank()) {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    } else {
                                        vm.toggleRealPhoto()
                                    }
                                },
                                border = BorderStroke(1.dp, if (state.showRealPhoto) MxGreen else MxBorderSubtle),
                                modifier = Modifier
                                    .then(if (isLandscape) Modifier else Modifier.weight(1f))
                                    .height(48.dp)
                                    .testTag("toggle_real_photo_button")
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (state.showRealPhoto) "VER 3D" else "MI FOTO REAL", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { vm.toggle3dRotate() },
                                border = BorderStroke(1.dp, if (state.is3dAutoRotate) MxCyan else MxBorderSubtle),
                                modifier = Modifier
                                    .then(if (isLandscape) Modifier else Modifier.weight(1f))
                                    .height(48.dp)
                                    .testTag("toggle_3d_rotate_button")
                            ) {
                                Icon(Icons.Default.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("GIRAR 3D", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = if (isLandscape) Modifier else Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { vm.toggle3dExplode() },
                                border = BorderStroke(1.dp, if (state.is3dExploded) MxOrange else MxBorderSubtle),
                                modifier = Modifier
                                    .then(if (isLandscape) Modifier else Modifier.weight(1f))
                                    .height(48.dp)
                                    .testTag("toggle_explode_button")
                            ) {
                                Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("DESPIECE 3D", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                            Button(
                                onClick = { vm.setShowHistoryModal(true) },
                                colors = ButtonDefaults.buttonColors(containerColor = MxOrange),
                                modifier = Modifier
                                    .then(if (isLandscape) Modifier else Modifier.weight(1f))
                                    .height(48.dp)
                                    .testTag("open_history_button")
                            ) {
                                Icon(Icons.Default.HistoryEdu, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("FICHA E HISTORIA", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    // Pilot Card Bottom-Left in Landscape (or Top-Right Pill in Portrait)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xEE0C1018)),
                        border = BorderStroke(1.dp, Color(android.graphics.Color.parseColor(state.profile.colorHex))),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(if (isLandscape) Alignment.BottomStart else Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                text = "#${state.profile.dorsal} ${state.profile.nombre}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            Text(
                                text = "${state.activeCircuit.nombre} · ${state.profile.modalidad}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MxCyan
                            )
                        }
                    }
                }

                // Clean View Toggle Bottom-Right (for landscape unobstructed view)
                IconButton(
                    onClick = { vm.toggleCleanWorkshopView() },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color(0xEE0C1018))
                        .border(1.dp, MxBorderSubtle, CircleShape)
                        .size(48.dp)
                        .testTag("clean_view_button")
                ) {
                    Icon(
                        imageVector = if (state.isCleanWorkshopView) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Limpiar Vista",
                        tint = MxOrange
                    )
                }
            }
        }
    }
}

@Composable
fun TrackTabContent(
    state: MetropolitanoUiState,
    vm: MetropolitanoViewModel,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    var showCircuitEditor by remember { mutableStateOf(false) }
    var circuitName by remember(state.activeCircuit.nombre) { mutableStateOf(state.activeCircuit.nombre) }
    var circuitLength by remember(state.activeCircuit.cuerdaMetros) { mutableStateOf(state.activeCircuit.cuerdaMetros.toInt().toString()) }
    var circuitProfile by remember(state.activeCircuit.perfilTrazado) { mutableStateOf(state.activeCircuit.perfilTrazado) }
    var rivalName by remember { mutableStateOf("RIVAL #1") }

    val crashLabel = if (vm.isRallyMode) "SALIDA / VUELCO" else "CAÍDA"
    val bestMs = state.activeLaps.minOfOrNull { it.durationMs } ?: 0L

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Pit Board Banner + World Ranking Shortcut
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MxCardElevated),
                border = BorderStroke(1.dp, MxOrange),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Flag, contentDescription = null, tint = MxYellow, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = state.pitBoardBanner.ifBlank { "PIZARRA: ${state.raceRoom.bandera.uppercase()} · ${state.raceRoom.estado.uppercase()}" },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
            OutlinedButton(
                onClick = { vm.setShowRankingModal(true) },
                border = BorderStroke(1.dp, MxGold),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("open_ranking_button")
            ) {
                Icon(Icons.Default.EmojiEvents, contentDescription = "Ranking Mundial", tint = MxGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("TOP", color = MxGold, style = MaterialTheme.typography.labelLarge)
            }
        }

        // Circuit & Length Selector
        Card(
            colors = CardDefaults.cardColors(containerColor = MxCardDark),
            border = BorderStroke(1.dp, MxBorderSubtle),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.activeCircuit.nombre, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            "Cuerda: ${state.activeCircuit.cuerdaMetros.toInt()} m · ${state.activeCircuit.perfilTrazado}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MxTextSecondary
                        )
                    }
                    OutlinedButton(onClick = { showCircuitEditor = !showCircuitEditor }) {
                        Text(if (showCircuitEditor) "CERRAR" else "EDITAR")
                    }
                }
                if (showCircuitEditor) {
                    OutlinedTextField(
                        value = circuitName,
                        onValueChange = { circuitName = it },
                        label = { Text("Nombre del Circuito") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = circuitLength,
                        onValueChange = { circuitLength = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Cuerda en metros (para km/h)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = circuitProfile,
                        onValueChange = { circuitProfile = it },
                        label = { Text("Perfil de sectores (% vuelta)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            vm.selectOrSaveCircuit(circuitName, circuitLength.toDoubleOrNull() ?: 185.0, circuitProfile)
                            showCircuitEditor = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("GUARDAR CIRCUITO Y SALA")
                    }
                }
            }
        }

        // Training Modes Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(TrainingMode.LIBRE, TrainingMode.VIDAS3, TrainingMode.RACHA, TrainingMode.CONSISTENCIA).forEach { mode ->
                FilterChip(
                    selected = state.trainingMode == mode,
                    onClick = { vm.setTrainingMode(mode) },
                    label = { Text(mode.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MxOrange,
                        selectedLabelColor = Color.Black
                    )
                )
            }
        }

        // Live Chrono Display
        Card(
            colors = CardDefaults.cardColors(containerColor = MxSurfaceDark),
            border = BorderStroke(1.5.dp, if (state.hasFirstCrossOccurred) MxGreen else MxBorderSubtle),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = when {
                        !state.isRunActive -> "CRONO LISTO"
                        !state.hasFirstCrossOccurred -> "ESPERANDO 1er PASO POR META"
                        else -> "VUELTA ${state.activeLaps.size + 1} EN CURSO"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (state.hasFirstCrossOccurred) MxGreen else MxYellow
                )
                Text(
                    text = formatLapTime(state.currentChronoMs),
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text("PB: ${formatLapTime(bestMs)}", style = MaterialTheme.typography.labelSmall, color = MxCyan)
                    Text("VUELTAS: ${state.activeLaps.size}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    Text("VIDAS: ${state.livesRemaining} · RACHA: ${state.cleanStreak}", style = MaterialTheme.typography.labelSmall, color = MxOrange)
                }
            }
        }

        // Huge Tactile Track Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { if (state.isRunActive) vm.stopAndSaveRun() else vm.startRun() },
                colors = ButtonDefaults.buttonColors(containerColor = if (state.isRunActive) MxRed else MxGreen),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("start_stop_run_button")
            ) {
                Icon(if (state.isRunActive) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (state.isRunActive) "PARAR Y GUARDAR" else "ABRIR PISTA", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { vm.setPocketOledMode(true) },
                border = BorderStroke(1.dp, MxCyan),
                modifier = Modifier
                    .height(54.dp)
                    .testTag("pocket_oled_button")
            ) {
                Icon(Icons.Default.DarkMode, contentDescription = "Modo Bolsillo OLED", tint = MxCyan)
                Spacer(Modifier.width(4.dp))
                Text("BOLSILLO", color = MxCyan, style = MaterialTheme.typography.labelLarge)
            }
        }

        // Primary Finish Line Cross Button (1800Hz Pii + Vibration)
        Button(
            onClick = { vm.registerFinishLineCross() },
            colors = ButtonDefaults.buttonColors(containerColor = MxOrange),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .testTag("finish_line_cross_button")
        ) {
            Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(10.dp))
            Text("🏁 PASO POR META (PII + VIBRACIÓN)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { vm.registerSelfCrash() },
                colors = ButtonDefaults.buttonColors(containerColor = MxRed),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .testTag("self_crash_button")
            ) {
                Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("💥 $crashLabel", style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = { vm.registerLipoSwap() },
                colors = ButtonDefaults.buttonColors(containerColor = MxCardElevated),
                border = BorderStroke(1.dp, MxGreen),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .testTag("lipo_swap_button")
            ) {
                Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = MxGreen, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("CAMBIO LIPO", color = MxGreen, style = MaterialTheme.typography.labelLarge)
            }
        }

        // Rival Crash Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = rivalName,
                onValueChange = { rivalName = it },
                label = { Text("Otro piloto") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = { vm.registerRivalCrash(rivalName) },
                modifier = Modifier.height(54.dp)
            ) {
                Text("⚠️ CAÍDA RIVAL")
            }
        }

        // Active Session Laps
        if (state.activeLaps.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MxCardDark),
                border = BorderStroke(1.dp, MxBorderSubtle),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("VUELTAS EN CURSO", style = MaterialTheme.typography.labelLarge, color = MxCyan)
                    state.activeLaps.reversed().take(6).forEach { lap ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Vuelta ${lap.lapNumber}", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            val speedTxt = if (lap.speedKmh > 0.0) String.format(Locale.US, "%.1f km/h", lap.speedKmh) else ""
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (lap.outOfTime) {
                                    Text("Fuera de tiempo", style = MaterialTheme.typography.labelSmall, color = MxRed)
                                }
                                if (lap.incidentMarked) {
                                    Text("Incidente +35%", style = MaterialTheme.typography.labelSmall, color = MxYellow)
                                }
                                if (speedTxt.isNotEmpty()) {
                                    Text(speedTxt, style = MaterialTheme.typography.labelSmall, color = MxTextSecondary)
                                }
                                Text(
                                    formatLapTime(lap.durationMs),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (lap.durationMs == bestMs) MxGreen else Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PocketOledOverlay(
    state: MetropolitanoUiState,
    onExitPocketMode: () -> Unit,
    onTapLapPass: () -> Unit
) {
    val view = LocalView.current
    // Keep screen awake (WakeLock equivalent) so Android does not sleep Bluetooth mic during Pocket OLED Mode
    DisposableEffect(view) {
        val prev = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MxOledBlack)
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onExitPocketMode() },
                    onLongPress = { onTapLapPass() }
                )
            }
            .testTag("pocket_oled_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "MODO BOLSILLO OLED · WAKE LOCK ACTIVO",
                style = MaterialTheme.typography.labelSmall,
                color = MxTextMuted
            )
            Text(
                text = formatLapTime(state.currentChronoMs),
                style = MaterialTheme.typography.displayLarge,
                color = Color(0xFF4A5568)
            )
            Text(
                text = "Vueltas: ${state.activeLaps.size} · Voz: ${if (state.voiceEnabled) "ON" else "OFF"}",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF374151)
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Doble toque para desbloquear · Pulsación larga para paso",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF2D3748)
            )
        }
    }
}
