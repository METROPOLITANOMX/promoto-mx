package com.example.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Sensors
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CameraRole
import com.example.data.model.TrainingMode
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
import com.example.ui.theme.MxVoid
import com.example.ui.theme.MxYellow
import java.util.Locale

/**
 * Centralized Race Director Control Tower (Single-Screen Accordion Architecture).
 * Starts by default in ENTRENAMIENTO with 0 (unlimited) duration.
 */
@Composable
fun DirectorControlTowerScreen(
    state: MetropolitanoUiState,
    vm: MetropolitanoViewModel,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    var showManualAdvanced by remember { mutableStateOf(false) }

    // Fullscreen Antenna View
    if (state.isAntenaFullscreen) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MxVoid)
                .navigationBarsPadding()
        ) {
            Surface(color = MxSurfaceDark, border = BorderStroke(1.dp, MxBorderSubtle)) {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Button(
                        onClick = { vm.setAntenaFullscreen(false) },
                        colors = ButtonDefaults.buttonColors(containerColor = MxOrange)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("← VOLVER A DIRECCIÓN")
                    }
                    Text(state.selectedCameraRole.label, style = MaterialTheme.typography.titleMedium, color = MxCyan)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 3 Big Camera Selector Buttons
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CameraRole.entries.forEach { role ->
                        Button(
                            onClick = { vm.setSelectedCameraRole(role) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.selectedCameraRole == role) MxCyan else MxCardDark,
                                contentColor = if (state.selectedCameraRole == role) Color.Black else Color.White
                            ),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(role.label.substringBefore(" ·"), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }

                // Single Large Antenna Feed + ZONA DE PISTA Green Box Preview
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Black),
                    border = BorderStroke(1.dp, MxGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val latestCap = state.roomCaptures.firstOrNull { it.sourceAntenna == state.selectedCameraRole.id }
                        if (latestCap != null && latestCap.thumbnailBase64.isNotBlank()) {
                            val bmp = remember(latestCap.thumbnailBase64) {
                                runCatching {
                                    val bytes = Base64.decode(latestCap.thumbnailBase64, Base64.DEFAULT)
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                }.getOrNull()
                            }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "Última captura de antena",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            Text(
                                text = "Visor ${state.selectedCameraRole.label} · Esperando fotograma...",
                                color = MxTextSecondary,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }

                        // Green Dashed ZONA DE PISTA Overlay
                        val r = state.raceRoom
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val l = (r.zonaLeft / 100f) * size.width
                            val t = (r.zonaTop / 100f) * size.height
                            val w = ((r.zonaRight - r.zonaLeft).coerceAtLeast(5) / 100f) * size.width
                            val h = ((r.zonaBottom - r.zonaTop).coerceAtLeast(5) / 100f) * size.height
                            drawRect(
                                color = MxGreen,
                                topLeft = Offset(l, t),
                                size = Size(w, h),
                                style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f)))
                            )
                        }
                    }
                }

                // Centralized Below Viewer: ZONA DE PISTA 4 Sliders + CALIBRAR + Detection Controls
                Card(
                    colors = CardDefaults.cardColors(containerColor = MxCardDark),
                    border = BorderStroke(1.dp, MxBorderSubtle),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val r = state.raceRoom
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🟩 ZONA DE PISTA (${r.zonaTop}%-${r.zonaBottom}% / ${r.zonaLeft}%-${r.zonaRight}%)", style = MaterialTheme.typography.labelLarge, color = MxGreen)
                            Button(
                                onClick = { vm.directorCalibrateAntenna(state.selectedCameraRole) },
                                colors = ButtonDefaults.buttonColors(containerColor = MxGreen, contentColor = Color.Black)
                            ) {
                                Text("CALIBRAR")
                            }
                        }

                        ZonaSlider("Arriba", r.zonaTop.toFloat(), 0f..90f) { v ->
                            vm.directorUpdateZonaPista(v.toInt(), r.zonaBottom.toInt(), r.zonaLeft.toInt(), r.zonaRight.toInt())
                        }
                        ZonaSlider("Abajo", r.zonaBottom.toFloat(), 10f..100f) { v ->
                            vm.directorUpdateZonaPista(r.zonaTop.toInt(), v.toInt(), r.zonaLeft.toInt(), r.zonaRight.toInt())
                        }
                        ZonaSlider("Izquierda", r.zonaLeft.toFloat(), 0f..90f) { v ->
                            vm.directorUpdateZonaPista(r.zonaTop.toInt(), r.zonaBottom.toInt(), v.toInt(), r.zonaRight.toInt())
                        }
                        ZonaSlider("Derecha", r.zonaRight.toFloat(), 10f..100f) { v ->
                            vm.directorUpdateZonaPista(r.zonaTop.toInt(), r.zonaBottom.toInt(), r.zonaLeft.toInt(), v.toInt())
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🧠 AUTO-ADAPTABLE (CURVA)", style = MaterialTheme.typography.labelLarge, color = MxCyan)
                            Switch(checked = state.isAutoAdaptableCurve, onCheckedChange = { vm.setAutoAdaptableCurve(it) })
                        }

                        if (state.selectedCameraRole == CameraRole.RADAR) {
                            ZonaSlider("Distancia Radar (m)", state.radarDistanceMeters.toFloat(), 2f..50f) {
                                vm.setRadarDistanceMeters(it.toDouble())
                            }
                        }

                        OutlinedButton(onClick = { showManualAdvanced = !showManualAdvanced }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (showManualAdvanced) "OCULTAR AJUSTE MANUAL" else "⚙️ AJUSTE MANUAL AVANZADO")
                        }
                        if (showManualAdvanced) {
                            ZonaSlider("Sensibilidad %", state.manualSensitivityPct.toFloat(), 10f..95f) {
                                vm.setManualSensitivityPct(it.toInt())
                            }
                            ZonaSlider("Match Color %", state.manualColorMatchPct.toFloat(), 25f..95f) {
                                vm.setManualColorMatchPct(it.toInt())
                            }
                        }
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MxVoid)
            .navigationBarsPadding()
    ) {
        // Fixed Top Header (Always Visible)
        Surface(color = MxSurfaceDark, border = BorderStroke(1.dp, MxBorderSubtle)) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { vm.navigateBack() }, modifier = Modifier.testTag("director_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás", tint = Color.White)
                        }
                        Column {
                            Text("TORRE DE CONTROL", style = MaterialTheme.typography.titleMedium, color = MxYellow)
                            Text(
                                "${state.raceRoom.estado.uppercase()} · ${state.raceRoom.modo.uppercase()} · ${if (state.raceRoom.duracionSegundos == 0L) "SIN LÍMITE" else "${state.raceRoom.duracionSegundos}s"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MxCyan
                            )
                        }
                    }
                    if (state.raceRoom.holeshotNombre.isNotBlank()) {
                        Card(colors = CardDefaults.cardColors(containerColor = MxOrange)) {
                            Text(
                                "HOLESHOT: ${state.raceRoom.holeshotNombre}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Start/Stop Controls
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { vm.directorSetState("warmup") },
                        colors = ButtonDefaults.buttonColors(containerColor = MxCyan, contentColor = Color.Black),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) { Text("WARM-UP", style = MaterialTheme.typography.labelSmall) }
                    Button(
                        onClick = { vm.directorSetState("carrera") },
                        colors = ButtonDefaults.buttonColors(containerColor = MxGreen, contentColor = Color.Black),
                        modifier = Modifier.weight(1.2f).height(44.dp)
                    ) { Text("VALLA MX / SALIDA", style = MaterialTheme.typography.labelSmall) }
                    Button(
                        onClick = { vm.directorSetState("parada") },
                        colors = ButtonDefaults.buttonColors(containerColor = MxRed),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) { Text("PARAR", style = MaterialTheme.typography.labelSmall) }
                    OutlinedButton(
                        onClick = { vm.directorSetState("entrenamiento") },
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) { Text("NUEVA", style = MaterialTheme.typography.labelSmall) }
                }

                // Flags Bar
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "amarilla" to MxYellow,
                        "verde" to MxGreen,
                        "ultima_vuelta" to MxOrange,
                        "boxes" to MxRed
                    ).forEach { (flag, color) ->
                        FilterChip(
                            selected = state.raceRoom.bandera == flag,
                            onClick = { vm.directorSetFlag(flag) },
                            label = { Text(flag.replace("_", " ").uppercase(), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }

                // Exclusive Accordion Module Tabs (1 panel open at a time)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        0 to Pair("Pilotos", Icons.Default.Group),
                        1 to Pair("Formato", Icons.Default.Tune),
                        2 to Pair("Capturas", Icons.Default.CameraAlt),
                        3 to Pair("En Vivo", Icons.Default.EmojiEvents),
                        4 to Pair("Antenas", Icons.Default.Sensors)
                    ).forEach { (idx, pair) ->
                        val active = state.directorOpenPanel == idx && idx != 4
                        Button(
                            onClick = {
                                if (idx == 4) vm.setAntenaFullscreen(true)
                                else vm.setDirectorOpenPanel(idx)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) MxOrange else MxCardDark,
                                contentColor = if (active) Color.Black else Color.White
                            ),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text(pair.first, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Single Active Accordion Body
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (state.directorOpenPanel) {
                0 -> {
                    Text("👥 PILOTOS Y SALA EN VIVO", style = MaterialTheme.typography.labelLarge, color = MxCyan)
                    if (state.roomPilots.isEmpty()) {
                        Text("No hay pilotos conectados en la sala.", color = MxTextSecondary)
                    } else {
                        state.roomPilots.forEach { p ->
                            Card(colors = CardDefaults.cardColors(containerColor = MxCardDark), border = BorderStroke(1.dp, MxBorderSubtle)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("#${p.dorsal} ${p.nombre} (${p.modalidad})", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Text("Vueltas: ${p.lapsCount} · PB: ${formatLapTime(p.bestLapMs)}", style = MaterialTheme.typography.labelSmall, color = MxGreen)
                                    }
                                    IconButton(onClick = { vm.directorTogglePilotRadioLock(p) }) {
                                        Icon(
                                            imageVector = if (p.radioLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                            contentDescription = "Bloquear radio",
                                            tint = if (p.radioLocked) MxRed else MxGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Text("⚙️ FORMATO DE MANGA", style = MaterialTheme.typography.labelLarge, color = MxOrange)
                    TrainingMode.entries.forEach { m ->
                        Button(
                            onClick = { vm.directorSetFormat(m, if (m == TrainingMode.LIBRE) 0L else 300L) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.raceRoom.modo == m.id) MxOrange else MxCardDark,
                                contentColor = if (state.raceRoom.modo == m.id) Color.Black else Color.White
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${m.label} — ${m.shortDesc}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                2 -> {
                    Text("📸 CAPTURAS FOTO-FINISH Y HOLESHOT", style = MaterialTheme.typography.labelLarge, color = MxCyan)
                    if (state.roomCaptures.isEmpty()) {
                        Text("Esperando capturas de Antena 1 / Antena 2 / Radar.", color = MxTextSecondary)
                    } else {
                        state.roomCaptures.forEach { cap ->
                            Card(colors = CardDefaults.cardColors(containerColor = MxCardDark), border = BorderStroke(1.dp, MxBorderSubtle)) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            "${cap.sourceAntenna.uppercase()} · Dorsal #${cap.detectedDorsal} (${cap.assignedNombre.ifBlank { "Sin asignar" }})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                        Text("Match ${cap.colorMatchPct}%", style = MaterialTheme.typography.labelSmall, color = MxGreen)
                                    }
                                    if (cap.speedKmh > 0.0) {
                                        Text("Velocidad Radar: ${String.format(Locale.US, "%.1f km/h", cap.speedKmh)}", color = MxCyan)
                                    }
                                    if (cap.assignedPilotoId.isBlank() && state.roomPilots.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            state.roomPilots.take(3).forEach { p ->
                                                OutlinedButton(onClick = { vm.directorAssignCaptureToPilot(cap, p) }) {
                                                    Text("Asignar #${p.dorsal}", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    Text("🏆 CLASIFICACIÓN EN VIVO", style = MaterialTheme.typography.labelLarge, color = MxGold)
                    val sorted = state.roomPilots.sortedWith(
                        compareByDescending<com.example.data.model.RoomPilotState> { it.lapsCount }
                            .thenBy { if (it.totalTimeMs == 0L) Long.MAX_VALUE else it.totalTimeMs }
                    )
                    sorted.forEachIndexed { pos, p ->
                        Card(colors = CardDefaults.cardColors(containerColor = MxCardDark), border = BorderStroke(1.dp, MxBorderSubtle)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${pos + 1}º · #${p.dorsal} ${p.nombre}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(
                                        "Vueltas: ${p.lapsCount} ${if (p.outOfTimeLaps > 0) "(+${p.outOfTimeLaps} Fuera de tiempo)" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MxTextSecondary
                                    )
                                }
                                Text("PB ${formatLapTime(p.bestLapMs)}", style = MaterialTheme.typography.labelLarge, color = MxGreen)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZonaSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Text("$label: ${value.toInt()}", style = MaterialTheme.typography.labelSmall, color = MxTextSecondary)
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

@Composable
fun GlobalAdminScreen(
    state: MetropolitanoUiState,
    vm: MetropolitanoViewModel,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    var jefaLimit by remember(state.globalConfig.jefaLimiteDiario) { mutableStateOf(state.globalConfig.jefaLimiteDiario.toString()) }
    var circuitName by remember(state.globalConfig.officialCircuitName) { mutableStateOf(state.globalConfig.officialCircuitName) }
    var lengthM by remember(state.globalConfig.officialCircuitLengthM) { mutableStateOf(state.globalConfig.officialCircuitLengthM.toInt().toString()) }
    var profile by remember(state.globalConfig.officialCircuitProfile) { mutableStateOf(state.globalConfig.officialCircuitProfile) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MxVoid)
            .navigationBarsPadding()
    ) {
        Surface(color = MxSurfaceDark, border = BorderStroke(1.dp, MxBorderSubtle)) {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { vm.navigateBack() }, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás", tint = Color.White)
                }
                Text("ADMINISTRACIÓN GLOBAL (/mx_v2/)", style = MaterialTheme.typography.titleMedium, color = MxGreen)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = MxCardDark), border = BorderStroke(1.dp, MxBorderSubtle)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CONFIGURACIÓN GLOBAL Y CUOTA IA", style = MaterialTheme.typography.labelLarge, color = MxOrange)
                    OutlinedTextField(value = jefaLimit, onValueChange = { jefaLimit = it.filter(Char::isDigit) }, label = { Text("Límite diario Jefa Gemini") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = circuitName, onValueChange = { circuitName = it }, label = { Text("Circuito oficial") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = lengthM, onValueChange = { lengthM = it.filter(Char::isDigit) }, label = { Text("Cuerda oficial (m)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = profile, onValueChange = { profile = it }, label = { Text("Perfil de sectores") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            vm.updateGlobalConfig(
                                jefaLimit.toLongOrNull() ?: 15L,
                                circuitName,
                                lengthM.toDoubleOrNull() ?: 185.0,
                                profile
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("GUARDAR CONFIGURACIÓN GLOBAL")
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = MxCardDark), border = BorderStroke(1.dp, MxBorderSubtle)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🐞 BUZÓN BETA (REPORTES DE USUARIOS)", style = MaterialTheme.typography.labelLarge, color = MxCyan)
                    if (state.betaReports.isEmpty()) {
                        Text("No hay reportes pendientes en /mx_v2_buzon_beta.", color = MxTextSecondary)
                    } else {
                        state.betaReports.forEach { rep ->
                            Card(colors = CardDefaults.cardColors(containerColor = MxCardElevated)) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("${rep.nombre} · ${rep.vistaActiva}", style = MaterialTheme.typography.labelLarge, color = MxOrange)
                                    Text(rep.mensaje, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                    Text(rep.deviceInfo, style = MaterialTheme.typography.labelSmall, color = MxTextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
