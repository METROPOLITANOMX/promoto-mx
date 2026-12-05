package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.SportsMotorsports
import androidx.compose.material.icons.filled.TwoWheeler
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.GoogleSignInButton
import com.example.data.model.AppRole
import com.example.ui.MetropolitanoUiState
import com.example.ui.theme.MxBorderSubtle
import com.example.ui.theme.MxCardDark
import com.example.ui.theme.MxCyan
import com.example.ui.theme.MxGreen
import com.example.ui.theme.MxOrange
import com.example.ui.theme.MxRed
import com.example.ui.theme.MxSurfaceDark
import com.example.ui.theme.MxTextSecondary
import com.example.ui.theme.MxVoid
import com.example.ui.theme.MxYellow

@Composable
fun AccessScreen(
    state: MetropolitanoUiState,
    onGoogleSignInSuccess: () -> Unit,
    onGoogleSignInError: (String) -> Unit,
    onSignOut: () -> Unit,
    onSelectRole: (AppRole) -> Unit,
    onSaveProfile: (String, Long, String, String, String) -> Unit,
    onEnterDemoMoto: () -> Unit,
    onEnterDemoRally: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    var nombre by remember(state.profile.nombre) { mutableStateOf(state.profile.nombre) }
    var dorsalText by remember(state.profile.dorsal) { mutableStateOf(state.profile.dorsal.toString()) }
    var modalidad by remember(state.profile.modalidad) { mutableStateOf(state.profile.modalidad) }
    var colorHex by remember(state.profile.colorHex) { mutableStateOf(state.profile.colorHex) }
    var secColorHex by remember(state.profile.secondaryColorHex) { mutableStateOf(state.profile.secondaryColorHex) }

    val colorPalette = listOf("#FF6600", "#00D2FF", "#00E676", "#FFD600", "#FF3B30", "#FFFFFF")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MxVoid)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, MxBorderSubtle, RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_mx_track_banner),
                    contentDescription = "Circuito Metropolitano MX",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xE6070A10))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "METROPOLITANO MX",
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Telemetría · Visión Óptica · Ingeniero Gemini · Torre de Control",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MxCyan
                    )
                }
            }

            // Auth & Cloud Room Gate
            Card(
                colors = CardDefaults.cardColors(containerColor = MxCardDark),
                border = BorderStroke(1.dp, MxBorderSubtle),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!state.isAuthenticated) {
                        Text(
                            text = "ACCESO EN LA NUBE (FIRESTORE + GEMINI AI)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MxOrange
                        )
                        Text(
                            text = "Inicia sesión con Google para sincronizar tus tandas, setups, cámaras antena y consultas a la Jefa de Equipo en tiempo real.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MxTextSecondary
                        )
                        GoogleSignInButton(
                            onAuthSuccess = onGoogleSignInSuccess,
                            onAuthError = onGoogleSignInError,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SESIÓN ACTIVA · #${state.profile.dorsal} ${state.profile.nombre}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MxGreen
                                )
                                Text(
                                    text = "Sala aislada /mx_v2/ conectada",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MxTextSecondary
                                )
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Logout,
                                    contentDescription = "Cerrar sesión",
                                    tint = MxRed
                                )
                            }
                        }

                        // Pilot Quick Config
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = nombre,
                                onValueChange = { nombre = it },
                                label = { Text("Piloto") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(2f)
                                    .testTag("pilot_name_input")
                            )
                            OutlinedTextField(
                                value = dorsalText,
                                onValueChange = { dorsalText = it.filter { ch -> ch.isDigit() }.take(3) },
                                label = { Text("Dorsal #") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pilot_dorsal_input")
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("MX", "SM").forEach { mod ->
                                FilterChip(
                                    selected = modalidad == mod,
                                    onClick = { modalidad = mod },
                                    label = { Text(mod) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MxOrange,
                                        selectedLabelColor = Color.Black
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Text("Color:", style = MaterialTheme.typography.labelSmall, color = MxTextSecondary)
                            colorPalette.forEach { hex ->
                                val parsed = Color(android.graphics.Color.parseColor(hex))
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(parsed)
                                        .border(
                                            width = if (colorHex == hex) 2.5.dp else 1.dp,
                                            color = if (colorHex == hex) Color.White else MxBorderSubtle,
                                            shape = CircleShape
                                        )
                                        .clickable { colorHex = hex }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val d = dorsalText.toLongOrNull() ?: 1L
                                onSaveProfile(nombre, d, colorHex, secColorHex, modalidad)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_profile_button")
                        ) {
                            Text("GUARDAR PERFIL DE PILOTO")
                        }

                        // Role Launcher Grid
                        Text(
                            text = "SELECCIONAR PUESTO EN CIRCUITO",
                            style = MaterialTheme.typography.labelLarge,
                            color = MxCyan
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RoleCardButton(
                                title = "PILOTO",
                                subtitle = "Taller, Pista, Voz",
                                icon = Icons.Default.SportsMotorsports,
                                accent = MxOrange,
                                tag = "role_pilot_button",
                                onClick = { onSelectRole(AppRole.PILOT) },
                                modifier = Modifier.weight(1f)
                            )
                            RoleCardButton(
                                title = "DIRECTOR",
                                subtitle = "Torre de Control",
                                icon = Icons.Default.Flag,
                                accent = MxYellow,
                                tag = "role_director_button",
                                onClick = { onSelectRole(AppRole.DIRECTOR) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RoleCardButton(
                                title = "CÁMARA ANTENA",
                                subtitle = "Meta / Refuerzo / Radar",
                                icon = Icons.Default.CameraAlt,
                                accent = MxCyan,
                                tag = "role_camera_button",
                                onClick = { onSelectRole(AppRole.CAMERA) },
                                modifier = Modifier.weight(1f)
                            )
                            RoleCardButton(
                                title = "ADMIN GLOBAL",
                                subtitle = "Circuitos y Buzón Beta",
                                icon = Icons.Default.AdminPanelSettings,
                                accent = MxGreen,
                                tag = "role_admin_button",
                                onClick = { onSelectRole(AppRole.ADMIN) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Instant Demo Launchers (?demo=1 & ?demo=rally equivalents)
            Card(
                colors = CardDefaults.cardColors(containerColor = MxSurfaceDark),
                border = BorderStroke(1.dp, MxBorderSubtle),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "MODOS DEMO INSTANTÁNEOS (SIN REGISTRO)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MxCyan
                    )
                    Text(
                        text = "Explora telemetría real, taller, setups y baterías sin tocar Firebase ni consumir cuota de Gemini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MxTextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onEnterDemoMoto,
                            colors = ButtonDefaults.buttonColors(containerColor = MxOrange),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("demo_moto_button")
                        ) {
                            Icon(Icons.Default.TwoWheeler, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("DEMO #22", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onEnterDemoRally,
                            border = BorderStroke(1.dp, MxRed),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("demo_rally_button")
                        ) {
                            Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = MxRed, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("DEMO RALLY", color = MxRed, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun RoleCardButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MxSurfaceDark),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .height(92.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = MxTextSecondary, maxLines = 1)
            }
        }
    }
}
