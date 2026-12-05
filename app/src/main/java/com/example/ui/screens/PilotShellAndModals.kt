package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PilotTab
import com.example.data.model.VehicleCatalog
import com.example.data.model.formatLapTime
import com.example.ui.MetropolitanoUiState
import com.example.ui.MetropolitanoViewModel
import com.example.ui.theme.MxBorderSubtle
import com.example.ui.theme.MxCardDark
import com.example.ui.theme.MxCyan
import com.example.ui.theme.MxGold
import com.example.ui.theme.MxGreen
import com.example.ui.theme.MxOrange
import com.example.ui.theme.MxSurfaceDark
import com.example.ui.theme.MxTextSecondary
import com.example.ui.theme.MxVoid
import java.util.Locale

@Composable
fun PilotWorkspaceScreen(
    state: MetropolitanoUiState,
    vm: MetropolitanoViewModel,
    modifier: Modifier = Modifier
) {
    if (state.pocketOledMode) {
        PocketOledOverlay(
            state = state,
            onExitPocketMode = { vm.setPocketOledMode(false) },
            onTapLapPass = { vm.registerFinishLineCross() }
        )
        return
    }

    val tabs = listOf(
        PilotTab.WORKSHOP to Icons.Default.TwoWheeler,
        PilotTab.TRACK to Icons.Default.Flag,
        PilotTab.GARAGE to Icons.Default.Build,
        PilotTab.ENGINEER to Icons.Default.HeadsetMic,
        PilotTab.TIMES to Icons.Default.Timer
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(MxVoid)) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = MxVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Surface(
                    color = MxSurfaceDark,
                    border = BorderStroke(1.dp, MxBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .statusBarsPadding()
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { vm.navigateBack() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("top_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás", tint = Color.White)
                            }
                            Text(
                                text = "PILOTO #${state.profile.dorsal}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MxOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            // Voice status pill
                            OutlinedButton(
                                onClick = { vm.selectPilotTab(PilotTab.ENGINEER) },
                                border = BorderStroke(1.dp, if (state.voiceEnabled) MxGreen else MxBorderSubtle),
                                modifier = Modifier.height(38.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.voiceEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                                    contentDescription = "Estado Voz",
                                    tint = if (state.voiceEnabled) MxGreen else MxTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (state.voiceEnabled) "VOZ ON" else "VOZ OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.voiceEnabled) MxGreen else MxTextSecondary
                                )
                            }

                            IconButton(
                                onClick = { vm.setShowBetaModal(true) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("top_beta_button")
                            ) {
                                Icon(Icons.Default.BugReport, contentDescription = "Buzón Beta", tint = MxCyan)
                            }

                            IconButton(
                                onClick = { vm.setShowTourModal(true) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("top_guide_button")
                            ) {
                                Icon(Icons.Default.HelpOutline, contentDescription = "Guía y Créditos", tint = Color.White)
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MxSurfaceDark,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        tabs.forEach { (tab, icon) ->
                            NavigationBarItem(
                                selected = state.pilotTab == tab,
                                onClick = { vm.selectPilotTab(tab) },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MxOrange,
                                    selectedTextColor = MxOrange,
                                    indicatorColor = Color(0x33FF6600),
                                    unselectedIconColor = MxTextSecondary,
                                    unselectedTextColor = MxTextSecondary
                                ),
                                modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MxSurfaceDark) {
                        tabs.forEach { (tab, icon) ->
                            NavigationRailItem(
                                selected = state.pilotTab == tab,
                                onClick = { vm.selectPilotTab(tab) },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                when (state.pilotTab) {
                    PilotTab.WORKSHOP -> WorkshopTabContent(state = state, vm = vm, modifier = Modifier.weight(1f))
                    PilotTab.TRACK -> TrackTabContent(state = state, vm = vm, modifier = Modifier.weight(1f))
                    PilotTab.GARAGE -> GarageTabContent(state = state, vm = vm, modifier = Modifier.weight(1f))
                    PilotTab.ENGINEER -> EngineerTabContent(state = state, vm = vm, modifier = Modifier.weight(1f))
                    PilotTab.TIMES -> TimesTabContent(state = state, modifier = Modifier.weight(1f))
                }
            }
        }
    }

    // Modals
    if (state.showTourModal) {
        WelcomeTourModal(onDismiss = { vm.dismissTour() })
    }
    if (state.showHistoryModal) {
        VehicleHistoryModal(
            vehicleId = state.selectedVehicleId,
            onDismiss = { vm.setShowHistoryModal(false) }
        )
    }
    if (state.showBetaModal) {
        BetaReportModal(
            onSubmit = { msg -> vm.submitBetaReport(msg) },
            onDismiss = { vm.setShowBetaModal(false) }
        )
    }
    if (state.showRankingModal) {
        WorldRankingModal(
            state = state,
            onDismiss = { vm.setShowRankingModal(false) }
        )
    }
}

@Composable
private fun WelcomeTourModal(onDismiss: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    val steps = listOf(
        "1. Circuito y Sala" to "Elige Metropolitano MX o define tu propio trazado con cuerda en metros y sectores. Al iniciar una tanda, tu cronómetro arranca al cruzar por primera vez la meta.",
        "2. Garaje y Setups" to "Guarda múltiples reglajes (aceites, giroscopio, lean bars o diferenciales Rally), compáralos lado a lado y controla los ciclos de tus baterías LiPo.",
        "3. Ingeniero de Voz y Jefa AI" to "Usa comandos locales instantáneos ('Paso', 'Caída', 'Batería', síntomas) o consulta a la Jefa de Equipo con Gemini AI y foto de neumático.",
        "4. Tiempos y Ranking Mundial" to "Todas tus vueltas se registran siempre (incluso Fuera de tiempo). Genera tu crónica para WhatsApp y compite en el Ranking MX y SM."
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MxCardDark,
        title = { Text("GUÍA RÁPIDA · ${steps[step].first}", color = MxOrange) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(steps[step].second, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                Text("Paso ${step + 1} de 4", style = MaterialTheme.typography.labelSmall, color = MxCyan)
            }
        },
        confirmButton = {
            Button(onClick = { if (step < 3) step++ else onDismiss() }) {
                Text(if (step < 3) "SIGUIENTE" else "EMPEZAR")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("SALTAR") }
        }
    )
}

@Composable
private fun VehicleHistoryModal(vehicleId: String, onDismiss: () -> Unit) {
    val item = VehicleCatalog.byId(vehicleId)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MxCardDark,
        title = { Text(item.brandModel, color = MxOrange) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("FICHA TÉCNICA", style = MaterialTheme.typography.labelLarge, color = MxCyan)
                Text("Motor / Modalidad: ${item.displacementOrPower} (${item.modalidad})", color = Color.White)
                Text("Peso RC: ${item.weightKg}", color = Color.White)
                Text("Notas de Chasis: ${item.rcScaleNote}", color = MxTextSecondary)
                Spacer(Modifier.height(4.dp))
                Text("HISTORIA DEPORTIVA", style = MaterialTheme.typography.labelLarge, color = MxCyan)
                Text(item.history, color = Color.White)
                Spacer(Modifier.height(4.dp))
                Text("CRÉDITOS CREATIVE COMMONS (SKETCHFAB)", style = MaterialTheme.typography.labelLarge, color = MxGold)
                Text(item.sketchfabCredit, style = MaterialTheme.typography.labelSmall, color = MxTextSecondary)
                Text(
                    "Colección completa CC: Suzuki RM-Z 450 (vicky.7774897), Husqvarna FS 450 (OUTPISTON), Stark Varg SM (Hari Yojuta), KTM 250 SX-F (Dakta.Grower.Nzl), KTM 450 EXC (Motocross 3D), Honda CRF 450 (Jacobdesigns), Honda CRF 250 (moto man 135), Travis Pastrana #199 (johnnokomis), Toyota GR Yaris Rally WRC (vecarz).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MxTextSecondary
                )
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("CERRAR") } }
    )
}

@Composable
private fun BetaReportModal(onSubmit: (String) -> Unit, onDismiss: () -> Unit) {
    var msg by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MxCardDark,
        title = { Text("🐞 BUZÓN BETA · REPORTAR FALLO O IDEA", color = MxCyan) },
        text = {
            OutlinedTextField(
                value = msg,
                onValueChange = { msg = it },
                label = { Text("Describe el fallo o sugerencia") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onSubmit(msg) }, enabled = msg.trim().length >= 3) {
                Text("ENVIAR")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCELAR") }
        }
    )
}

@Composable
private fun WorldRankingModal(state: MetropolitanoUiState, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MxCardDark,
        title = { Text("🏆 RANKING MUNDIAL PADDOCK", color = MxGold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.worldRankings.isEmpty()) {
                    Text("Aún no hay récords registrados.", color = MxTextSecondary)
                } else {
                    state.worldRankings.forEachIndexed { idx, r ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MxSurfaceDark),
                            border = BorderStroke(1.dp, MxBorderSubtle),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${idx + 1}. #${r.dorsal} ${r.nombre} (${r.modalidad})", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(r.circuitoNombre, style = MaterialTheme.typography.labelSmall, color = MxTextSecondary)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(formatLapTime(r.bestLapMs), style = MaterialTheme.typography.labelLarge, color = MxGreen)
                                    if (r.speedKmh > 0.0) {
                                        Text(String.format(Locale.US, "%.1f km/h", r.speedKmh), style = MaterialTheme.typography.labelSmall, color = MxCyan)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("CERRAR") } }
    )
}
