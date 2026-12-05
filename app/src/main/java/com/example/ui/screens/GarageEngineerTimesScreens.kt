package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.LipoBattery
import com.example.data.model.SetupSheet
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
import com.example.ui.theme.MxOrange
import com.example.ui.theme.MxRed
import com.example.ui.theme.MxSurfaceDark
import com.example.ui.theme.MxTextSecondary
import com.example.ui.theme.MxYellow
import com.google.android.gms.location.LocationServices
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun GarageTabContent(
    state: MetropolitanoUiState,
    vm: MetropolitanoViewModel,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    val isRally = vm.isRallyMode
    val activeSetup = state.setups.firstOrNull { it.id == state.activeSetupId } ?: state.setups.firstOrNull()

    var setupName by remember(activeSetup?.id) { mutableStateOf(activeSetup?.name ?: "Nuevo Reglaje") }
    var forkOil by remember(activeSetup?.id) { mutableStateOf(activeSetup?.forkOil ?: "35wt") }
    var shockOil by remember(activeSetup?.id) { mutableStateOf(activeSetup?.shockOil ?: if (isRally) "350 cSt" else "40wt") }
    var gyro by remember(activeSetup?.id) { mutableStateOf(activeSetup?.gyroSetting ?: "80% Estándar") }
    var leanBars by remember(activeSetup?.id) { mutableStateOf((activeSetup?.leanBarsMm ?: 14.5).toString()) }
    var rideHeight by remember(activeSetup?.id) { mutableStateOf((activeSetup?.rideHeightMm ?: 24.0).toString()) }
    var gearing by remember(activeSetup?.id) { mutableStateOf(activeSetup?.gearing ?: "14T / 50T") }
    var tires by remember(activeSetup?.id) { mutableStateOf(activeSetup?.tires ?: "Dunlop Geomax MX33") }
    var diffFront by remember(activeSetup?.id) { mutableStateOf(activeSetup?.diffFront ?: "7000 cSt") }
    var diffCenter by remember(activeSetup?.id) { mutableStateOf(activeSetup?.diffCenter ?: "10000 cSt") }
    var diffRear by remember(activeSetup?.id) { mutableStateOf(activeSetup?.diffRear ?: "3000 cSt") }
    var camber by remember(activeSetup?.id) { mutableStateOf(activeSetup?.camber ?: "-2.0° Del / -1.5° Tras") }
    var toe by remember(activeSetup?.id) { mutableStateOf(activeSetup?.toe ?: "1.0° Out / 2.0° In") }
    var showComparator by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Track & Weather Memory Recommendation
        val bestTrackSetup = state.setups
            .filter { it.circuitoId == state.activeCircuit.id && it.bestLapMs > 0L }
            .minByOrNull { it.bestLapMs }
        if (bestTrackSetup != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MxCardElevated),
                border = BorderStroke(1.dp, MxCyan),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("MEMORIA DE CIRCUITO Y CLIMA", style = MaterialTheme.typography.labelLarge, color = MxCyan)
                    Text(
                        "Mejor setup limpio en ${state.activeCircuit.nombre}: ${bestTrackSetup.name} (${bestTrackSetup.clima}) · PB ${formatLapTime(bestTrackSetup.bestLapMs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
            }
        }

        // Bike Maintenance Counters
        Card(
            colors = CardDefaults.cardColors(containerColor = MxCardDark),
            border = BorderStroke(1.dp, MxBorderSubtle),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MANTENIMIENTO POR VUELTAS", style = MaterialTheme.typography.labelLarge, color = MxOrange)
                if (state.bikes.isEmpty()) {
                    Text("Completa una tanda para acumular vueltas en tu moto.", style = MaterialTheme.typography.bodyMedium, color = MxTextSecondary)
                } else {
                    state.bikes.forEach { bike ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bike.brandModel, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    "Total: ${bike.totalLaps} v · Desde revisión: ${bike.lapsSinceMaintenance}/${bike.maintenanceIntervalLaps}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (bike.needsMaintenance) MxRed else MxGreen
                                )
                            }
                            OutlinedButton(onClick = { vm.resetBikeMaintenance(bike) }) {
                                Text(if (bike.needsMaintenance) "REVISAR YA" else "RESET")
                            }
                        }
                    }
                }
            }
        }

        // Setup Sheet (Promoto MX/SM vs RC Rally 4WD)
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
                    Text(
                        if (isRally) "HOJA DE SETUP RC RALLY 4WD" else "HOJA DE SETUP PROMOTO MX / SM",
                        style = MaterialTheme.typography.labelLarge,
                        color = MxOrange
                    )
                    OutlinedButton(onClick = { showComparator = !showComparator }) {
                        Icon(Icons.Default.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("COMPARAR")
                    }
                }

                OutlinedTextField(
                    value = setupName,
                    onValueChange = { setupName = it },
                    label = { Text("Nombre del Reglaje") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isRally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = forkOil, onValueChange = { forkOil = it }, label = { Text("Aceite Horquilla") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = shockOil, onValueChange = { shockOil = it }, label = { Text("Aceite Amort.") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = gyro, onValueChange = { gyro = it }, label = { Text("Giroscopio") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = leanBars, onValueChange = { leanBars = it }, label = { Text("Lean Bars (mm)") }, modifier = Modifier.weight(1f))
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = diffFront, onValueChange = { diffFront = it }, label = { Text("Dif. Delantero") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = diffCenter, onValueChange = { diffCenter = it }, label = { Text("Dif. Central") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = diffRear, onValueChange = { diffRear = it }, label = { Text("Dif. Trasero") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = shockOil, onValueChange = { shockOil = it }, label = { Text("Amortiguadores") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = camber, onValueChange = { camber = it }, label = { Text("Camber") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = toe, onValueChange = { toe = it }, label = { Text("Toe") }, modifier = Modifier.weight(1f))
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rideHeight, onValueChange = { rideHeight = it }, label = { Text("Altura (mm)") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = gearing, onValueChange = { gearing = it }, label = { Text("Desarrollo") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = tires, onValueChange = { tires = it }, label = { Text("Neumáticos") }, modifier = Modifier.fillMaxWidth())

                Button(
                    onClick = {
                        vm.saveSetupSheet(
                            SetupSheet(
                                id = "",
                                userId = state.currentUserId,
                                bikeId = state.selectedVehicleId,
                                name = setupName,
                                circuitoId = state.activeCircuit.id,
                                clima = "Seco 22°C",
                                modalidad = state.profile.modalidad,
                                forkOil = forkOil,
                                shockOil = shockOil,
                                gyroSetting = gyro,
                                rideHeightMm = rideHeight.toDoubleOrNull() ?: 24.0,
                                leanBarsMm = leanBars.toDoubleOrNull() ?: 14.5,
                                gearing = gearing,
                                tires = tires,
                                diffFront = diffFront,
                                diffCenter = diffCenter,
                                diffRear = diffRear,
                                camber = camber,
                                toe = toe
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_setup_button")
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("GUARDAR COMO NUEVO SETUP")
                }

                // Side-by-Side Comparator
                if (showComparator && state.setups.size >= 2) {
                    val sA = state.setups.firstOrNull { it.id == state.compareSetupAId } ?: state.setups[0]
                    val sB = state.setups.firstOrNull { it.id == state.compareSetupBId } ?: state.setups[1]
                    HorizontalDivider(color = MxBorderSubtle)
                    Text("COMPARADOR LADO A LADO + TEST A/B", style = MaterialTheme.typography.labelLarge, color = MxCyan)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sA.name, style = MaterialTheme.typography.titleMedium, color = MxOrange)
                            Text("PB: ${formatLapTime(sA.bestLapMs)}", style = MaterialTheme.typography.labelSmall, color = MxGreen)
                            Text("Horq/Amort: ${sA.forkOil} / ${sA.shockOil}", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Text("Lean/Alt: ${sA.leanBarsMm}mm / ${sA.rideHeightMm}mm", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sB.name, style = MaterialTheme.typography.titleMedium, color = MxCyan)
                            Text("PB: ${formatLapTime(sB.bestLapMs)}", style = MaterialTheme.typography.labelSmall, color = MxGreen)
                            Text("Horq/Amort: ${sB.forkOil} / ${sB.shockOil}", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Text("Lean/Alt: ${sB.leanBarsMm}mm / ${sB.rideHeightMm}mm", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                    }
                }
            }
        }

        // LiPo Battery Fleet & Voltage Drop-off Curve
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
                    Text("PARQUE DE BATERÍAS LIPO", style = MaterialTheme.typography.labelLarge, color = MxGreen)
                    OutlinedButton(onClick = {
                        val idx = state.lipos.size + 1
                        vm.saveLipoBattery(
                            LipoBattery(
                                label = "LiPo #$idx · 5000mAh",
                                capacityMah = 5000L,
                                cells = 2L,
                                cycles = 0L,
                                dropOffLap = 10L
                            )
                        )
                    }) {
                        Text("+ AÑADIR LIPO")
                    }
                }
                state.lipos.forEach { lipo ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lipo.label, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                "Ciclos: ${lipo.cycles} · Caída de empuje: Vuelta ${lipo.dropOffLap}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (lipo.dropOffLap in 1..8) MxYellow else MxCyan
                            )
                        }
                        Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = MxGreen)
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun EngineerTabContent(
    state: MetropolitanoUiState,
    vm: MetropolitanoViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scroll = rememberScrollState()
    var jefaInput by remember { mutableStateOf("") }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.toggleVoiceEngineer()
    }

    val jefaVoicePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.triggerJefaWalkieTalkie()
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val ok = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            val client = LocationServices.getFusedLocationProviderClient(context)
            client.lastLocation.addOnSuccessListener { loc ->
                vm.queryTrackWeather(loc?.latitude, loc?.longitude)
            }.addOnFailureListener {
                vm.queryTrackWeather(null, null)
            }
        } else {
            vm.queryTrackWeather(null, null)
        }
    }

    val tirePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bmp = BitmapFactory.decodeStream(stream)
                if (bmp != null) vm.analyzeTirePhoto(bmp)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // BLOCK 1 (TOP): 🎧 INGENIERO DE PISTA
        Card(
            colors = CardDefaults.cardColors(containerColor = MxCardDark),
            border = BorderStroke(1.dp, MxCyan),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("🎧 INGENIERO DE PISTA (VOZ Y COMANDOS 0 MS)", style = MaterialTheme.typography.labelLarge, color = MxCyan)

                // GPS Weather Button (no mic)
                OutlinedButton(
                    onClick = {
                        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        if (hasFine) {
                            LocationServices.getFusedLocationProviderClient(context).lastLocation
                                .addOnSuccessListener { loc -> vm.queryTrackWeather(loc?.latitude, loc?.longitude) }
                                .addOnFailureListener { vm.queryTrackWeather(null, null) }
                        } else {
                            locationPermLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("gps_weather_button")
                ) {
                    Icon(Icons.Default.WbSunny, contentDescription = null, tint = MxYellow, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("CLIMA EN CIRCUITO POR GPS", color = MxYellow)
                }

                if (state.weatherReport.isNotBlank()) {
                    Card(colors = CardDefaults.cardColors(containerColor = MxSurfaceDark)) {
                        Text(
                            text = state.weatherReport,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Voice Switch
                Button(
                    onClick = {
                        val hasAudio = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (state.voiceEnabled || hasAudio) {
                            vm.toggleVoiceEngineer()
                        } else {
                            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (state.voiceEnabled) MxGreen else MxCardElevated),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("engineer_voice_toggle")
                ) {
                    Icon(if (state.voiceEnabled) Icons.Default.Mic else Icons.Default.MicOff, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (state.voiceEnabled) {
                            if (state.isMicListening) "RADIO ON · ESCUCHANDO..." else "RADIO ON · MODO CONTINUO"
                        } else "ACTIVAR INGENIERO POR VOZ",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                // Instant 0ms Local Command Chips
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Paso", "Caída", "Batería", "Cómo voy").forEach { cmd ->
                        OutlinedButton(
                            onClick = { vm.handleEngineerVoiceTranscript(cmd) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(cmd, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Rebota", "Se va de delante", "Nerviosa").forEach { symptom ->
                        OutlinedButton(
                            onClick = { vm.handleEngineerVoiceTranscript(symptom) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(symptom, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        }

        // BLOCK 2 (BELOW): 👑 DESPACHO DE LA JEFA DE EQUIPO
        Card(
            colors = CardDefaults.cardColors(containerColor = MxCardDark),
            border = BorderStroke(1.dp, MxGold),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val remaining = (state.jefaQuota.dailyLimit - state.jefaQuota.usedCount).coerceAtLeast(0L)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("👑 DESPACHO DE LA JEFA DE EQUIPO", style = MaterialTheme.typography.labelLarge, color = MxGold)
                    Text(
                        "📋 Hoy: $remaining/${state.jefaQuota.dailyLimit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (remaining > 0) MxGreen else MxRed
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = jefaInput,
                        onValueChange = { jefaInput = it },
                        label = { Text("Consulta técnica a la Jefa") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("jefa_text_input")
                    )
                    Button(
                        onClick = {
                            vm.consultJefaText(jefaInput)
                            jefaInput = ""
                        },
                        enabled = !state.isAiBusy && jefaInput.isNotBlank(),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("jefa_send_button")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Consultar por texto")
                    }
                }

                // Walkie-Talkie Single-Shot
                Button(
                    onClick = {
                        val hasAudio = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (hasAudio) vm.triggerJefaWalkieTalkie()
                        else jefaVoicePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MxGold, contentColor = Color.Black),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("jefa_walkie_button")
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("🎙️ HABLAR CON LA JEFA (1 CONSULTA)", style = MaterialTheme.typography.labelLarge)
                }

                // Written-only Analysis Buttons (no mic)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { vm.analyzeLastSessionWritten() },
                        enabled = !state.isAiBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("TANDA", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = { vm.analyzeLipoWearWritten() },
                        enabled = !state.isAiBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("LIPO", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            tirePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !state.isAiBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("NEUMÁTICO", style = MaterialTheme.typography.labelSmall)
                    }
                }

                if (state.isAiBusy) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MxGold, strokeWidth = 2.dp)
                        Text("Consultando Gemini AI...", style = MaterialTheme.typography.labelSmall, color = MxGold)
                    }
                }
            }
        }

        // Message Feed
        if (state.engineerMessages.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MxSurfaceDark),
                border = BorderStroke(1.dp, MxBorderSubtle),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("HISTORIAL DE RADIO Y DESPACHO", style = MaterialTheme.typography.labelSmall, color = MxTextSecondary)
                    state.engineerMessages.reversed().take(8).forEach { msg ->
                        val senderColor = when (msg.sender) {
                            "JEFA" -> MxGold
                            "INGENIERO" -> MxCyan
                            else -> MxOrange
                        }
                        Column {
                            Text("${msg.sender} · ${msg.timestampLabel}", style = MaterialTheme.typography.labelSmall, color = senderColor)
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimesTabContent(
    state: MetropolitanoUiState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scroll = rememberScrollState()
    val latest = state.pastSessions.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (latest == null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MxCardDark),
                border = BorderStroke(1.dp, MxBorderSubtle),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("SIN TANDAS REGISTRADAS TODAVÍA", style = MaterialTheme.typography.titleMedium, color = MxOrange)
                    Text("Ve a PISTA y pulsa ABRIR PISTA + PASO POR META para guardar tus primeros giros.", style = MaterialTheme.typography.bodyMedium, color = MxTextSecondary)
                }
            }
        } else {
            // Summary Cards
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricTile("RÉCORD PB", formatLapTime(latest.bestLapMs), MxGreen, Modifier.weight(1f))
                MetricTile("TOP-5 RITMO", formatLapTime(latest.top5AvgMs), MxCyan, Modifier.weight(1f))
                MetricTile("CONSISTENCIA", "${latest.consistencyPct.roundToInt()}%", MxGold, Modifier.weight(1f))
            }

            // WhatsApp Chronicle Generator
            Button(
                onClick = {
                    val chronicle = buildString {
                        appendLine("🏁 CRÓNICA METROPOLITANO MX — #${state.profile.dorsal} ${state.profile.nombre} (${state.profile.modalidad})")
                        appendLine("📍 Circuito: ${latest.circuitoNombre} (${latest.cuerdaMetros.toInt()}m)")
                        appendLine("⏱️ Mejor vuelta (PB): ${formatLapTime(latest.bestLapMs)}")
                        appendLine("🔥 Ritmo Top-5: ${formatLapTime(latest.top5AvgMs)} | Consistencia: ${latest.consistencyPct.roundToInt()}%")
                        appendLine("💥 Incidentes: ${latest.crashesCount} | Vueltas totales: ${latest.lapTimesMs.size}")
                    }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, chronicle)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Compartir Crónica Deportiva"))
                },
                colors = ButtonDefaults.buttonColors(containerColor = MxGreen, contentColor = Color.Black),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("share_chronicle_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("COMPARTIR CRÓNICA (WHATSAPP)", style = MaterialTheme.typography.labelLarge)
            }

            // Sessions Table
            state.pastSessions.forEach { sess ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MxCardDark),
                    border = BorderStroke(1.dp, MxBorderSubtle),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${sess.circuitoNombre} (${sess.modalidad})", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("PB ${formatLapTime(sess.bestLapMs)}", style = MaterialTheme.typography.labelLarge, color = MxGreen)
                        }
                        sess.lapTimesMs.forEachIndexed { idx, ms ->
                            val isOut = sess.lapOutOfTime.getOrNull(idx) == true
                            val speed = computeSpeedKmh(ms, sess.cuerdaMetros)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Vuelta ${idx + 1}", style = MaterialTheme.typography.bodyMedium, color = MxTextSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (isOut) {
                                        Text("Fuera de tiempo", style = MaterialTheme.typography.labelSmall, color = MxRed)
                                    }
                                    if (speed > 0.0) {
                                        Text(String.format(Locale.US, "%.1f km/h", speed), style = MaterialTheme.typography.labelSmall, color = MxCyan)
                                    }
                                    Text(
                                        formatLapTime(ms),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (ms == sess.bestLapMs) MxGreen else Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MxCardDark),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MxTextSecondary, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
        }
    }
}
