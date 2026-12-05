package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.ZonaPista
import com.example.data.model.DemoMode
import com.example.data.model.DemoPresets
import com.example.data.model.PilotTab
import com.example.data.model.RaceRoom
import com.example.data.model.TrainingMode
import com.example.data.model.computeSpeedKmh
import com.example.data.model.formatLapTime
import com.example.data.repository.AiEngineerRepository
import com.example.data.repository.LocalPrefsRepository
import com.example.data.repository.LocalVoiceIntent
import com.example.data.repository.MxRepository
import com.example.ui.MetropolitanoViewModel
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
  }

  @Test
  fun `app name matches Metropolitano MX`() {
    val appName = context.getString(R.string.app_name)
    assertEquals("Metropolitano MX", appName)
  }

  @Test
  fun `demo mode moto and rally presets load cleanly`() {
    val vm = MetropolitanoViewModel(
      appContext = context,
      mxRepo = MxRepository(context),
      aiRepo = AiEngineerRepository(),
      prefsRepo = LocalPrefsRepository(context)
    )

    vm.enterDemoMode(rally = false)
    val motoState = vm.uiState.value
    assertEquals(DemoMode.MOTO_DEMO, motoState.demoMode)
    assertEquals(22L, motoState.profile.dorsal)
    assertEquals("PILOTO DEMO", motoState.profile.nombre)
    assertTrue(motoState.setups.isNotEmpty())
    assertTrue(motoState.lipos.isNotEmpty())

    vm.enterDemoMode(rally = true)
    val rallyState = vm.uiState.value
    assertEquals(DemoMode.RALLY_DEMO, rallyState.demoMode)
    assertEquals("toyota_yaris_rally1", rallyState.selectedVehicleId)
    assertEquals("RALLY", rallyState.profile.modalidad)
    assertTrue(rallyState.setups.any { it.diffFront.isNotBlank() && it.camber.isNotBlank() })
  }

  @Test
  fun `golden timing rule waits for first crossing and guarantees out-of-time laps`() {
    val vm = MetropolitanoViewModel(
      appContext = context,
      mxRepo = MxRepository(context),
      aiRepo = AiEngineerRepository(),
      prefsRepo = LocalPrefsRepository(context)
    )
    vm.enterDemoMode(rally = false)
    vm.selectPilotTab(PilotTab.TRACK)

    // Director opens track / run starts: chronometer MUST NOT start until first crossing
    vm.startRun()
    assertTrue(vm.uiState.value.isRunActive)
    assertFalse(vm.uiState.value.hasFirstCrossOccurred)
    assertEquals(0L, vm.uiState.value.lapStartEpochMs)

    // First crossing starts Lap 1
    vm.registerFinishLineCross(isRemoteAntenna = true)
    assertTrue(vm.uiState.value.hasFirstCrossOccurred)
    assertTrue(vm.uiState.value.lapStartEpochMs > 0L)
    assertEquals(0, vm.uiState.value.activeLaps.size)

    // Configure race duration and state -> any crossing still guarantees lap recording
    vm.directorSetFormat(modo = TrainingMode.NORMAL, durationSeconds = 10L)
    vm.directorSetState("carrera")
    vm.registerFinishLineCross(isRemoteAntenna = true)
    assertEquals(1, vm.uiState.value.activeLaps.size)
  }

  @Test
  fun `voice command parser handles 0ms local intents and rally vocabulary`() {
    val repo = AiEngineerRepository()

    assertTrue(repo.parseLocalVoiceCommand("Paso por meta", isRally = false) is LocalVoiceIntent.LapPass)
    assertTrue(repo.parseLocalVoiceCommand("Me caí en dubbies", isRally = false) is LocalVoiceIntent.SelfCrash)
    assertTrue(repo.parseLocalVoiceCommand("Vuelco en horquilla", isRally = true) is LocalVoiceIntent.SelfCrash)

    val rival = repo.parseLocalVoiceCommand("Caída Richi", isRally = false)
    assertTrue(rival is LocalVoiceIntent.RivalCrash)
    assertEquals("RICHI", (rival as LocalVoiceIntent.RivalCrash).rivalName)

    assertTrue(repo.parseLocalVoiceCommand("Cómo voy de ritmo", isRally = false) is LocalVoiceIntent.PaceStatus)
    assertTrue(repo.parseLocalVoiceCommand("Estado de batería LiPo", isRally = false) is LocalVoiceIntent.BatteryStatus)

    val diag = repo.parseLocalVoiceCommand("La moto rebota mucho en los dubbies", isRally = false)
    assertTrue(diag is LocalVoiceIntent.SetupDiagnostic)
    assertTrue((diag as LocalVoiceIntent.SetupDiagnostic).advice.contains("5wt"))

    val rallyDiag = repo.parseLocalVoiceCommand("El coche se va de delante", isRally = true)
    assertTrue(rallyDiag is LocalVoiceIntent.SetupDiagnostic)
    assertTrue((rallyDiag as LocalVoiceIntent.SetupDiagnostic).advice.contains("diferencial delantero"))
  }

  @Test
  fun `telemetry math and zonaPista bounds validate cleanly`() {
    assertEquals("17.84", formatLapTime(17840L))
    assertEquals("1:05.09", formatLapTime(65090L))
    assertEquals("--.--", formatLapTime(0L))

    val speed = computeSpeedKmh(lapMs = 18500L, lengthMeters = 185.0)
    assertEquals(36.0, speed, 0.05)

    val invalidZona = ZonaPista(topPct = 90, bottomPct = 20, leftPct = 80, rightPct = 10).validated()
    assertEquals(ZonaPista(0, 100, 0, 100), invalidZona)

    val validRoom = RaceRoom(id = "metropolitano")
    assertEquals("entrenamiento", validRoom.estado)
    assertEquals(0L, validRoom.duracionSegundos)
  }
}
