package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CameraRole
import com.example.core.DetectionEvent
import com.example.core.TransponderFeedback
import com.example.core.VoiceManager
import com.example.core.ZonaPista
import com.example.data.model.ActiveLapEntry
import com.example.data.model.AppRole
import com.example.data.model.BetaReport
import com.example.data.model.CustomCircuit
import com.example.data.model.DemoMode
import com.example.data.model.DemoPresets
import com.example.data.model.EngineerMessage
import com.example.data.model.GarageBike
import com.example.data.model.GlobalConfig
import com.example.data.model.JefaDailyQuota
import com.example.data.model.LapSession
import com.example.data.model.LipoBattery
import com.example.data.model.OpticalCapture
import com.example.data.model.PilotProfile
import com.example.data.model.PilotTab
import com.example.data.model.RaceRoom
import com.example.data.model.RoomPilotState
import com.example.data.model.SetupSheet
import com.example.data.model.TrainingMode
import com.example.data.model.VehicleCatalog
import com.example.data.model.WorldRankingEntry
import com.example.data.model.computeSpeedKmh
import com.example.data.model.formatLapTime
import com.example.data.repository.AiEngineerRepository
import com.example.data.repository.LocalPrefsRepository
import com.example.data.repository.LocalVoiceIntent
import com.example.data.repository.MxRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class MetropolitanoUiState(
    val activeRole: AppRole = AppRole.ACCESS,
    val demoMode: DemoMode = DemoMode.NONE,
    val isAuthenticated: Boolean = false,
    val currentUserId: String = "",
    val isAdminUser: Boolean = false,
    val pilotTab: PilotTab = PilotTab.WORKSHOP,
    val profile: PilotProfile = PilotProfile(),
    val selectedVehicleId: String = "suzuki_rmz_450",
    val showRealPhoto: Boolean = false,
    val realPhotoUri: String = "",
    val is3dAutoRotate: Boolean = false,
    val is3dExploded: Boolean = false,
    val isCleanWorkshopView: Boolean = false,
    val showTourModal: Boolean = false,
    val showHistoryModal: Boolean = false,
    val showBetaModal: Boolean = false,
    val showRankingModal: Boolean = false,
    val pocketOledMode: Boolean = false,
    // Track & Timing state
    val activeCircuit: CustomCircuit = CustomCircuit(
        id = "metropolitano",
        nombre = "Metropolitano MX",
        cuerdaMetros = 185.0,
        perfilTrazado = "0-25% Curva 1 | 25-55% Dubbies | 55-85% Zona técnica | 85-100% Horquilla meta"
    ),
    val customCircuits: List<CustomCircuit> = emptyList(),
    val trainingMode: TrainingMode = TrainingMode.LIBRE,
    val isRunActive: Boolean = false,
    val hasFirstCrossOccurred: Boolean = false,
    val lapStartEpochMs: Long = 0L,
    val currentChronoMs: Long = 0L,
    val activeLaps: List<ActiveLapEntry> = emptyList(),
    val activeCrashes: Int = 0,
    val livesRemaining: Int = 3,
    val cleanStreak: Int = 0,
    val crashSectorsPct: List<Int> = emptyList(),
    val pitBoardBanner: String = "",
    // Garage & LiPo
    val bikes: List<GarageBike> = emptyList(),
    val setups: List<SetupSheet> = emptyList(),
    val activeSetupId: String = "",
    val compareSetupAId: String = "",
    val compareSetupBId: String = "",
    val lipos: List<LipoBattery> = emptyList(),
    val activeLipoId: String = "",
    // Sessions & World Ranking
    val pastSessions: List<LapSession> = emptyList(),
    val worldRankings: List<WorldRankingEntry> = emptyList(),
    // Engineer & Jefa AI
    val voiceEnabled: Boolean = false,
    val isMicListening: Boolean = false,
    val continuousVoice: Boolean = true,
    val engineerMessages: List<EngineerMessage> = emptyList(),
    val isAiBusy: Boolean = false,
    val weatherReport: String = "",
    val jefaQuota: JefaDailyQuota = JefaDailyQuota(usedCount = 0L, dailyLimit = 15L),
    // Live Room & Director
    val raceRoom: RaceRoom = RaceRoom(id = "metropolitano"),
    val roomPilots: List<RoomPilotState> = emptyList(),
    val roomCaptures: List<OpticalCapture> = emptyList(),
    val directorOpenPanel: Int = 0, // 0=Pilotos, 1=Formato, 2=Capturas, 3=Clasificacion, 4=Antenas
    val isAntenaFullscreen: Boolean = false,
    val selectedCameraRole: CameraRole = CameraRole.ANTENA_1,
    val isAutoAdaptableCurve: Boolean = true,
    val manualSensitivityPct: Int = 65,
    val manualColorMatchPct: Int = 55,
    val radarDistanceMeters: Double = 10.0,
    val radarPointACrossMs: Long = 0L,
    val liveMotionPct: Float = 0f,
    val liveColorMatchPct: Int = 0,
    // Admin
    val globalConfig: GlobalConfig = GlobalConfig(id = "global"),
    val betaReports: List<BetaReport> = emptyList(),
    // Status / Snackbars
    val toastMessage: String? = null,
    val errorMessage: String? = null
)

class MetropolitanoViewModel(
    private val appContext: Context,
    private val mxRepo: MxRepository,
    private val aiRepo: AiEngineerRepository,
    private val prefsRepo: LocalPrefsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MetropolitanoUiState())
    val uiState: StateFlow<MetropolitanoUiState> = _uiState.asStateFlow()

    private var chronoJob: Job? = null
    private var firestoreJobs: MutableList<Job> = mutableListOf()
    private var voiceManager: VoiceManager? = null
    private var sectorWarningDispatchedForLap = false

    val isRallyMode: Boolean
        get() = _uiState.value.demoMode == DemoMode.RALLY_DEMO || _uiState.value.profile.modalidad == "RALLY"

    init {
        viewModelScope.launch {
            prefsRepo.tourCompleted.collect { completed ->
                if (!completed && _uiState.value.isAuthenticated && _uiState.value.demoMode == DemoMode.NONE) {
                    _uiState.update { it.copy(showTourModal = true) }
                }
            }
        }
        viewModelScope.launch {
            prefsRepo.selectedBikeId.collect { bikeId ->
                if (_uiState.value.demoMode == DemoMode.NONE) {
                    _uiState.update { it.copy(selectedVehicleId = bikeId) }
                }
            }
        }
        viewModelScope.launch {
            prefsRepo.customPhotoUri.collect { uri ->
                _uiState.update { it.copy(realPhotoUri = uri) }
            }
        }
    }

    fun onSignedIn(uid: String, email: String?, displayName: String?) {
        val isAdmin = email.equals("richibikergsx@gmail.com", ignoreCase = true)
        _uiState.update {
            it.copy(
                isAuthenticated = true,
                currentUserId = uid,
                isAdminUser = isAdmin,
                demoMode = DemoMode.NONE,
                profile = it.profile.copy(
                    userId = uid,
                    nombre = it.profile.nombre.takeIf { n -> n != "PILOTO" }
                        ?: displayName?.substringBefore(" ")?.uppercase()?.take(20)
                        ?: "PILOTO"
                )
            )
        }
        startFirestoreListeners(uid, isAdmin)
    }

    fun onSignedOut() {
        stopFirestoreListeners()
        stopChronoLoop()
        voiceManager?.release()
        voiceManager = null
        _uiState.value = MetropolitanoUiState()
    }

    fun enterDemoMode(rally: Boolean) {
        stopFirestoreListeners()
        val mode = if (rally) DemoMode.RALLY_DEMO else DemoMode.MOTO_DEMO
        val profile = if (rally) DemoPresets.rallyProfile() else DemoPresets.motoProfile()
        val bikes = if (rally) DemoPresets.rallyBikes() else DemoPresets.motoBikes()
        val setups = if (rally) DemoPresets.rallySetups() else DemoPresets.motoSetups()
        val lipos = DemoPresets.demoLipos()
        val sessions = DemoPresets.demoSessions(rally)
        val circuit = if (rally) {
            CustomCircuit(
                id = "tramo_tierra_wrc",
                nombre = "Tramo Tierra WRC",
                cuerdaMetros = 210.0,
                perfilTrazado = "0-25% Rasante Salida | 25-55% Enlazadas Grava | 55-85% Horquilla Mano | 85-100% Meta"
            )
        } else {
            CustomCircuit(
                id = "metropolitano",
                nombre = "Metropolitano MX",
                cuerdaMetros = 185.0,
                perfilTrazado = "0-25% Curva 1 | 25-55% Dubbies | 55-85% Zona técnica | 85-100% Horquilla meta"
            )
        }
        val demoPilots = listOf(
            RoomPilotState(
                id = profile.userId,
                userId = profile.userId,
                nombre = profile.nombre,
                dorsal = profile.dorsal,
                colorHex = profile.colorHex,
                secondaryColorHex = profile.secondaryColorHex,
                modalidad = profile.modalidad,
                lapsCount = 6,
                bestLapMs = sessions.first().bestLapMs,
                lastLapMs = 17120L,
                totalTimeMs = 104200L
            ),
            RoomPilotState(
                id = "rival_1",
                userId = "rival_1",
                nombre = "RICHI #1",
                dorsal = 1L,
                colorHex = "#00D2FF",
                secondaryColorHex = "#000000",
                modalidad = profile.modalidad,
                lapsCount = 6,
                bestLapMs = 17120L,
                lastLapMs = 17300L,
                totalTimeMs = 103100L
            )
        )

        _uiState.update {
            it.copy(
                activeRole = AppRole.PILOT,
                demoMode = mode,
                isAuthenticated = false,
                pilotTab = PilotTab.WORKSHOP,
                profile = profile,
                selectedVehicleId = bikes.first().id,
                activeCircuit = circuit,
                bikes = bikes,
                setups = setups,
                activeSetupId = setups.first().id,
                compareSetupAId = setups.first().id,
                compareSetupBId = setups.getOrNull(1)?.id ?: setups.first().id,
                lipos = lipos,
                activeLipoId = lipos.first().id,
                pastSessions = sessions,
                worldRankings = DemoPresets.demoRankings(),
                roomPilots = demoPilots,
                raceRoom = RaceRoom(
                    id = circuit.id,
                    nombre = circuit.nombre,
                    cuerdaMetros = circuit.cuerdaMetros,
                    perfilTrazado = circuit.perfilTrazado
                ),
                toastMessage = if (rally) {
                    "Modo Demo RC Rally activo (Toyota GR Yaris Rally1 WRC). Firebase y Gemini en modo local."
                } else {
                    "Modo Demo Motos activo (#22 PILOTO DEMO). Escrituras en nube bloqueadas."
                }
            )
        }
    }

    fun selectRole(role: AppRole) {
        _uiState.update { it.copy(activeRole = role) }
        if (role == AppRole.DIRECTOR && _uiState.value.demoMode == DemoMode.NONE && _uiState.value.isAuthenticated) {
            viewModelScope.launch {
                mxRepo.claimDirectorRole(_uiState.value.activeCircuit.id)
            }
        }
    }

    fun navigateBack(): Boolean {
        val state = _uiState.value
        return when {
            state.pocketOledMode -> {
                _uiState.update { it.copy(pocketOledMode = false) }
                true
            }
            state.showTourModal -> {
                dismissTour()
                true
            }
            state.showHistoryModal -> {
                _uiState.update { it.copy(showHistoryModal = false) }
                true
            }
            state.showBetaModal -> {
                _uiState.update { it.copy(showBetaModal = false) }
                true
            }
            state.showRankingModal -> {
                _uiState.update { it.copy(showRankingModal = false) }
                true
            }
            state.isAntenaFullscreen -> {
                _uiState.update { it.copy(isAntenaFullscreen = false) }
                true
            }
            state.activeRole == AppRole.PILOT && state.pilotTab != PilotTab.WORKSHOP -> {
                selectPilotTab(PilotTab.WORKSHOP)
                true
            }
            state.activeRole != AppRole.ACCESS -> {
                stopChronoLoop()
                _uiState.update { it.copy(activeRole = AppRole.ACCESS) }
                true
            }
            else -> false
        }
    }

    fun selectPilotTab(tab: PilotTab) {
        _uiState.update {
            it.copy(
                pilotTab = tab,
                // GPU optimization: pause 3D auto-rotate when leaving Workshop
                is3dAutoRotate = if (tab != PilotTab.WORKSHOP) false else it.is3dAutoRotate
            )
        }
    }

    // --- Workshop Controls ---
    fun cycleVehicle(delta: Int) {
        val list = if (_uiState.value.demoMode == DemoMode.RALLY_DEMO) {
            listOf(VehicleCatalog.rallyItem())
        } else {
            VehicleCatalog.bikesOnly()
        }
        val currentIdx = list.indexOfFirst { it.id == _uiState.value.selectedVehicleId }.coerceAtLeast(0)
        val nextIdx = (currentIdx + delta + list.size) % list.size
        val nextItem = list[nextIdx]
        _uiState.update { it.copy(selectedVehicleId = nextItem.id, is3dExploded = false) }
        viewModelScope.launch { prefsRepo.setSelectedBikeId(nextItem.id) }
    }

    fun toggleRealPhoto() {
        _uiState.update {
            val next = !it.showRealPhoto
            it.copy(
                showRealPhoto = next,
                is3dAutoRotate = if (next) false else it.is3dAutoRotate
            )
        }
    }

    fun setRealPhotoUri(uri: String) {
        _uiState.update { it.copy(realPhotoUri = uri, showRealPhoto = true, is3dAutoRotate = false) }
        viewModelScope.launch { prefsRepo.setCustomPhotoUri(uri) }
    }

    fun toggle3dRotate() {
        _uiState.update { it.copy(is3dAutoRotate = !it.is3dAutoRotate, showRealPhoto = false) }
    }

    fun toggle3dExplode() {
        val vehicle = VehicleCatalog.byId(_uiState.value.selectedVehicleId)
        if (!vehicle.isMultiPart) {
            showToast("Este modelo (${vehicle.brandModel}) es de pieza única y no tiene despiece interno.")
            return
        }
        _uiState.update { it.copy(is3dExploded = !it.is3dExploded, showRealPhoto = false) }
    }

    fun toggleCleanWorkshopView() {
        _uiState.update { it.copy(isCleanWorkshopView = !it.isCleanWorkshopView) }
    }

    fun setShowHistoryModal(show: Boolean) = _uiState.update { it.copy(showHistoryModal = show) }
    fun setShowBetaModal(show: Boolean) = _uiState.update { it.copy(showBetaModal = show) }
    fun setShowRankingModal(show: Boolean) = _uiState.update { it.copy(showRankingModal = show) }
    fun setShowTourModal(show: Boolean) = _uiState.update { it.copy(showTourModal = show) }

    fun dismissTour() {
        _uiState.update { it.copy(showTourModal = false) }
        viewModelScope.launch { prefsRepo.setTourCompleted(true) }
    }

    fun updatePilotProfile(
        nombre: String,
        dorsal: Long,
        colorHex: String,
        secondaryColorHex: String,
        modalidad: String
    ) {
        val updated = _uiState.value.profile.copy(
            nombre = nombre.trim().ifBlank { "PILOTO" },
            dorsal = dorsal.coerceIn(0L, 999L),
            colorHex = colorHex,
            secondaryColorHex = secondaryColorHex,
            modalidad = modalidad
        )
        _uiState.update { it.copy(profile = updated) }
        if (_uiState.value.demoMode != DemoMode.NONE) {
            showToast("Perfil actualizado localmente (Modo Demo).")
            return
        }
        viewModelScope.launch {
            mxRepo.saveProfile(updated)
                .onSuccess { showToast("Perfil guardado en Metropolitano MX.") }
                .onFailure { _uiState.update { s -> s.copy(errorMessage = it.localizedMessage) } }
        }
    }

    // --- Circuit & Track Controls ---
    fun selectOrSaveCircuit(name: String, lengthMeters: Double, profile: String) {
        val id = name.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "circuito" }
        val circuit = CustomCircuit(
            id = id,
            userId = _uiState.value.currentUserId,
            nombre = name.ifBlank { "Metropolitano MX" },
            cuerdaMetros = lengthMeters.coerceIn(0.0, 10000.0),
            perfilTrazado = profile.ifBlank { "0-100% Trazado completo" }
        )
        _uiState.update { it.copy(activeCircuit = circuit) }
        if (_uiState.value.demoMode == DemoMode.NONE && _uiState.value.isAuthenticated) {
            viewModelScope.launch {
                mxRepo.saveCustomCircuit(circuit)
                prefsRepo.setActiveCircuitId(id)
                mxRepo.ensureOrUpdateRoom(
                    id,
                    mapOf(
                        "nombre" to circuit.nombre,
                        "cuerdaMetros" to circuit.cuerdaMetros,
                        "perfilTrazado" to circuit.perfilTrazado
                    )
                )
            }
        }
    }

    fun setTrainingMode(mode: TrainingMode) {
        _uiState.update {
            it.copy(
                trainingMode = mode,
                livesRemaining = 3,
                cleanStreak = 0
            )
        }
    }

    fun setPocketOledMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                pocketOledMode = enabled,
                is3dAutoRotate = if (enabled) false else it.is3dAutoRotate
            )
        }
    }

    // --- GOLDEN TIMING ENGINE ---
    fun startRun() {
        _uiState.update {
            it.copy(
                isRunActive = true,
                hasFirstCrossOccurred = false,
                lapStartEpochMs = 0L,
                currentChronoMs = 0L,
                activeLaps = emptyList(),
                activeCrashes = 0,
                livesRemaining = 3,
                cleanStreak = 0,
                crashSectorsPct = emptyList(),
                pitBoardBanner = "PISTA ABIERTA · ESPERANDO 1er PASO POR META"
            )
        }
        syncPilotRoomState()
    }

    fun stopAndSaveRun() {
        stopChronoLoop()
        val state = _uiState.value
        _uiState.update { it.copy(isRunActive = false, pitBoardBanner = "TANDA FINALIZADA") }
        if (state.activeLaps.isNotEmpty()) {
            val times = state.activeLaps.map { it.durationMs }
            val outFlags = state.activeLaps.map { it.outOfTime }
            val best = times.minOrNull() ?: 0L
            val top5 = times.sorted().take(5)
            val top5Avg = if (top5.isNotEmpty()) top5.average().toLong() else 0L
            val consistency = computeConsistencyPct(times)
            val session = LapSession(
                id = "sess_${System.currentTimeMillis()}",
                userId = state.currentUserId,
                circuitoId = state.activeCircuit.id,
                circuitoNombre = state.activeCircuit.nombre,
                cuerdaMetros = state.activeCircuit.cuerdaMetros,
                mode = state.trainingMode.id,
                modalidad = state.profile.modalidad,
                bestLapMs = best,
                top5AvgMs = top5Avg,
                consistencyPct = consistency,
                crashesCount = state.activeCrashes.toLong(),
                lapTimesMs = times,
                lapOutOfTime = outFlags,
                crashSectorsPct = state.crashSectorsPct.map { it.toLong() }
            )
            _uiState.update { it.copy(pastSessions = listOf(session) + it.pastSessions) }
            if (state.demoMode == DemoMode.NONE && state.isAuthenticated) {
                viewModelScope.launch {
                    mxRepo.saveSession(session)
                    if (best > 0L) {
                        val speed = computeSpeedKmh(best, state.activeCircuit.cuerdaMetros)
                        mxRepo.publishWorldRecord(
                            WorldRankingEntry(
                                userId = state.currentUserId,
                                nombre = state.profile.nombre,
                                dorsal = state.profile.dorsal,
                                modalidad = state.profile.modalidad,
                                circuitoId = state.activeCircuit.id,
                                circuitoNombre = state.activeCircuit.nombre,
                                bestLapMs = best,
                                speedKmh = speed
                            )
                        )
                    }
                    // Increment bike total laps
                    val bikeId = state.selectedVehicleId
                    val currentBike = state.bikes.firstOrNull { it.id == bikeId }
                        ?: GarageBike(
                            id = bikeId,
                            userId = state.currentUserId,
                            brandModel = VehicleCatalog.byId(bikeId).brandModel,
                            modalidad = VehicleCatalog.byId(bikeId).modalidad
                        )
                    mxRepo.upsertBike(currentBike.copy(totalLaps = currentBike.totalLaps + times.size))
                }
            }
        }
    }

    /**
     * Golden Timing Rule:
     * First crossing after gate open/start begins Lap 1 (crono starts here).
     * Every subsequent crossing guarantees lap recording, including "Fuera de tiempo" if race time expired.
     * Fires transponder Pii (1800 Hz, 140 ms) + [180, 70, 180] vibration immediately.
     */
    fun registerFinishLineCross(isRemoteAntenna: Boolean = false) {
        val now = System.currentTimeMillis()
        val state = _uiState.value

        // Always trigger acoustic + haptic transponder feedback on pass
        TransponderFeedback.triggerLapCross(appContext)

        if (!state.isRunActive) {
            _uiState.update {
                it.copy(
                    isRunActive = true,
                    hasFirstCrossOccurred = true,
                    lapStartEpochMs = now,
                    currentChronoMs = 0L,
                    pitBoardBanner = "L1 EN CURSO"
                )
            }
            startChronoLoop()
            if (!isRemoteAntenna) speakIfEngineerActive("Salida lanzada. Vuelta uno en marcha.")
            syncPilotRoomState(firstCross = now, lastCross = now)
            return
        }

        if (!state.hasFirstCrossOccurred) {
            _uiState.update {
                it.copy(
                    hasFirstCrossOccurred = true,
                    lapStartEpochMs = now,
                    currentChronoMs = 0L,
                    pitBoardBanner = "L1 CRONO INICIADO"
                )
            }
            sectorWarningDispatchedForLap = false
            startChronoLoop()
            if (!isRemoteAntenna) speakIfEngineerActive("Crono en marcha. Vuelta uno.")
            syncPilotRoomState(firstCross = now, lastCross = now)
            return
        }

        val rawLapMs = (now - state.lapStartEpochMs).coerceAtLeast(1000L)
        val penaltyMs = if (state.trainingMode == TrainingMode.PEN10 && state.activeCrashes > 0) 0L else 0L
        val lapDurationMs = rawLapMs + penaltyMs

        // Check race time expiration -> still record lap, marked Fuera de tiempo
        val room = state.raceRoom
        val isOutOfTime = room.duracionSegundos > 0L && room.raceStartEpochMs > 0L &&
            (now - room.raceStartEpochMs) > room.duracionSegundos * 1000L

        // Auto incident detection if lap > +35% longer than average
        val prevAvg = state.activeLaps.map { it.durationMs }.takeIf { it.isNotEmpty() }?.average()
        val isIncident = prevAvg != null && lapDurationMs > prevAvg * 1.35

        val speedKmh = computeSpeedKmh(lapDurationMs, state.activeCircuit.cuerdaMetros)
        val newEntry = ActiveLapEntry(
            lapNumber = state.activeLaps.size + 1,
            durationMs = lapDurationMs,
            outOfTime = isOutOfTime,
            incidentMarked = isIncident,
            speedKmh = speedKmh
        )
        val updatedLaps = state.activeLaps + newEntry
        val prevBest = state.activeLaps.minOfOrNull { it.durationMs } ?: Long.MAX_VALUE
        val isPb = lapDurationMs < prevBest
        val deltaMs = if (prevBest < Long.MAX_VALUE) lapDurationMs - prevBest else 0L
        val deltaText = when {
            isOutOfTime -> "FUERA DE TIEMPO"
            isPb -> "PB ${formatLapTime(lapDurationMs)}"
            deltaMs >= 0 -> "+${String.format(Locale.US, "%.2f", deltaMs / 1000.0)}s"
            else -> "${String.format(Locale.US, "%.2f", deltaMs / 1000.0)}s"
        }

        val nextStreak = if (isIncident) 0 else state.cleanStreak + 1
        sectorWarningDispatchedForLap = false

        _uiState.update {
            it.copy(
                activeLaps = updatedLaps,
                lapStartEpochMs = now,
                currentChronoMs = 0L,
                cleanStreak = nextStreak,
                pitBoardBanner = "L${newEntry.lapNumber} · $deltaText"
            )
        }

        val spoken = if (isOutOfTime) {
            "Vuelta ${newEntry.lapNumber} fuera de tiempo: ${formatLapTime(lapDurationMs)}."
        } else if (isPb) {
            "Récord personal: ${formatLapTime(lapDurationMs)}."
        } else {
            "Vuelta ${newEntry.lapNumber}: ${formatLapTime(lapDurationMs)}."
        }
        speakIfEngineerActive(spoken)
        syncPilotRoomState(lastCross = now)
    }

    fun registerSelfCrash() {
        val state = _uiState.value
        val now = System.currentTimeMillis()
        val refLapMs = state.activeLaps.minOfOrNull { it.durationMs } ?: 20_000L
        val elapsedInLap = if (state.hasFirstCrossOccurred && state.lapStartEpochMs > 0L) {
            now - state.lapStartEpochMs
        } else {
            0L
        }
        val sectorPct = ((elapsedInLap.toDouble() / refLapMs) * 100.0).roundToInt().coerceIn(0, 99)
        val nextSectors = state.crashSectorsPct + sectorPct
        val nextLives = if (state.trainingMode == TrainingMode.VIDAS3) (state.livesRemaining - 1).coerceAtLeast(0) else state.livesRemaining

        val label = if (isRallyMode) "Salida/Vuelco en $sectorPct%" else "Caída en $sectorPct% del trazado"
        _uiState.update {
            it.copy(
                activeCrashes = it.activeCrashes + 1,
                livesRemaining = nextLives,
                cleanStreak = 0,
                crashSectorsPct = nextSectors,
                pitBoardBanner = label
            )
        }
        appendEngineerMessage("INGENIERO", "$label registrada. En la próxima vuelta te aviso 2s antes.")
        speakIfEngineerActive("Registrado en el sector del $sectorPct por ciento.")
        syncPilotRoomState()
    }

    fun registerRivalCrash(rivalName: String) {
        val msg = if (isRallyMode) "Incidente de $rivalName anotado." else "Caída de $rivalName anotada."
        _uiState.update { it.copy(pitBoardBanner = msg) }
        appendEngineerMessage("INGENIERO", msg)
        speakIfEngineerActive(msg)
    }

    fun registerLipoSwap() {
        val state = _uiState.value
        val lipos = state.lipos
        val nextLipo = if (lipos.isNotEmpty()) {
            val idx = lipos.indexOfFirst { it.id == state.activeLipoId }
            lipos[(idx + 1) % lipos.size]
        } else null

        if (nextLipo != null) {
            val updated = nextLipo.copy(cycles = nextLipo.cycles + 1)
            _uiState.update {
                it.copy(
                    activeLipoId = updated.id,
                    lipos = it.lipos.map { l -> if (l.id == updated.id) updated else l },
                    pitBoardBanner = "BATERÍA: ${updated.label}"
                )
            }
            if (state.demoMode == DemoMode.NONE && state.isAuthenticated) {
                viewModelScope.launch { mxRepo.saveLipo(updated) }
            }
            speakIfEngineerActive("Cambio a ${updated.label}, ciclo ${updated.cycles}.")
        } else {
            showToast("Cambio de LiPo registrado.")
        }
    }

    // --- Garage, Setups & LiPo ---
    fun saveSetupSheet(setup: SetupSheet) {
        val state = _uiState.value
        val withId = if (setup.id.isBlank()) setup.copy(id = "setup_${System.currentTimeMillis()}", userId = state.currentUserId) else setup
        _uiState.update { s ->
            val exists = s.setups.any { it.id == withId.id }
            val nextList = if (exists) s.setups.map { if (it.id == withId.id) withId else it } else listOf(withId) + s.setups
            s.copy(setups = nextList, activeSetupId = withId.id)
        }
        if (state.demoMode != DemoMode.NONE) {
            showToast("Setup guardado localmente (Modo Demo).")
            return
        }
        viewModelScope.launch {
            mxRepo.saveSetup(withId)
                .onSuccess { showToast("Reglaje '${withId.name}' guardado.") }
                .onFailure { _uiState.update { s -> s.copy(errorMessage = it.localizedMessage) } }
        }
    }

    fun setCompareSetups(aId: String, bId: String) {
        _uiState.update { it.copy(compareSetupAId = aId, compareSetupBId = bId) }
    }

    fun saveLipoBattery(lipo: LipoBattery) {
        val state = _uiState.value
        val withId = if (lipo.id.isBlank()) lipo.copy(id = "lipo_${System.currentTimeMillis()}", userId = state.currentUserId) else lipo
        _uiState.update { s ->
            val exists = s.lipos.any { it.id == withId.id }
            val nextList = if (exists) s.lipos.map { if (it.id == withId.id) withId else it } else listOf(withId) + s.lipos
            s.copy(lipos = nextList, activeLipoId = withId.id)
        }
        if (state.demoMode != DemoMode.NONE) {
            showToast("Batería guardada localmente (Modo Demo).")
            return
        }
        viewModelScope.launch {
            mxRepo.saveLipo(withId)
                .onSuccess { showToast("Batería ${withId.label} guardada.") }
        }
    }

    fun resetBikeMaintenance(bike: GarageBike) {
        val updated = bike.copy(lastMaintenanceLap = bike.totalLaps)
        _uiState.update { s -> s.copy(bikes = s.bikes.map { if (it.id == updated.id) updated else it }) }
        if (_uiState.value.demoMode == DemoMode.NONE && _uiState.value.isAuthenticated) {
            viewModelScope.launch { mxRepo.upsertBike(updated) }
        }
        showToast("Mantenimiento reseteado en ${bike.brandModel}.")
    }

    // --- Voice & Gemini Engineer + Jefa de Equipo ---
    private fun ensureVoiceManager() {
        if (voiceManager == null) {
            voiceManager = VoiceManager(
                context = appContext,
                onTranscript = { text, isSingleShotJefa ->
                    if (isSingleShotJefa) {
                        consultJefaText(text, speakReply = true)
                    } else {
                        handleEngineerVoiceTranscript(text)
                    }
                },
                onListeningStateChanged = { listening ->
                    _uiState.update { it.copy(isMicListening = listening) }
                },
                onVoiceError = { err -> showToast(err) }
            )
        }
    }

    fun toggleVoiceEngineer() {
        ensureVoiceManager()
        val next = !_uiState.value.voiceEnabled
        _uiState.update { it.copy(voiceEnabled = next) }
        if (next) {
            voiceManager?.startEngineerContinuous()
            appendEngineerMessage("INGENIERO", "Radio abierta. Escuchando órdenes locales (paso, caída, batería, síntomas).")
        } else {
            voiceManager?.stopEngineerContinuous()
        }
    }

    fun triggerJefaWalkieTalkie() {
        ensureVoiceManager()
        voiceManager?.triggerJefaSingleShot()
        showToast("Walkie-Talkie Jefa: di tu consulta...")
    }

    fun handleEngineerVoiceTranscript(transcript: String) {
        appendEngineerMessage("PILOTO", transcript)
        when (val intent = aiRepo.parseLocalVoiceCommand(transcript, isRallyMode)) {
            is LocalVoiceIntent.LapPass -> registerFinishLineCross()
            is LocalVoiceIntent.SelfCrash -> registerSelfCrash()
            is LocalVoiceIntent.RivalCrash -> registerRivalCrash(intent.rivalName)
            is LocalVoiceIntent.BatteryStatus -> {
                val lipo = _uiState.value.lipos.firstOrNull { it.id == _uiState.value.activeLipoId }
                    ?: _uiState.value.lipos.firstOrNull()
                val msg = if (lipo != null) {
                    "${lipo.label}: ${lipo.cycles} ciclos, caída de empuje en vuelta ${lipo.dropOffLap}."
                } else "Sin baterías LiPo registradas en garaje."
                appendEngineerMessage("INGENIERO", msg)
                speakIfEngineerActive(msg)
            }
            is LocalVoiceIntent.PaceStatus -> {
                val laps = _uiState.value.activeLaps
                val msg = if (laps.isEmpty()) {
                    "Aún no hay vueltas completadas en esta tanda."
                } else {
                    val best = laps.minOf { it.durationMs }
                    val last = laps.last().durationMs
                    "Llevas ${laps.size} vueltas. Última ${formatLapTime(last)}, mejor ${formatLapTime(best)}."
                }
                appendEngineerMessage("INGENIERO", msg)
                speakIfEngineerActive(msg)
            }
            is LocalVoiceIntent.SetupDiagnostic -> {
                appendEngineerMessage("INGENIERO", intent.advice)
                speakIfEngineerActive(intent.advice)
            }
            is LocalVoiceIntent.FreeTalk -> {
                viewModelScope.launch {
                    _uiState.update { it.copy(isAiBusy = true) }
                    val ctx = buildPilotSummaryContext()
                    aiRepo.askConversationalEngineer(transcript, ctx, _uiState.value.demoMode != DemoMode.NONE)
                        .onSuccess { reply ->
                            appendEngineerMessage("INGENIERO", reply)
                            speakIfEngineerActive(reply)
                        }
                        .onFailure {
                            val err = "Hay interferencias en la radio."
                            appendEngineerMessage("INGENIERO", err)
                            speakIfEngineerActive(err)
                        }
                    _uiState.update { it.copy(isAiBusy = false) }
                }
            }
        }
    }

    fun queryTrackWeather(lat: Double?, lon: Double?) {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isAiBusy = true) }
            aiRepo.fetchTrackWeather(lat, lon, state.activeCircuit.nombre, state.demoMode != DemoMode.NONE)
                .onSuccess { report ->
                    _uiState.update { it.copy(weatherReport = report, isAiBusy = false) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isAiBusy = false, errorMessage = e.localizedMessage ?: "Error al consultar clima") }
                }
        }
    }

    fun consultJefaText(query: String, speakReply: Boolean = false, tireBitmap: Bitmap? = null) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        val state = _uiState.value
        val isDemo = state.demoMode != DemoMode.NONE

        viewModelScope.launch {
            _uiState.update { it.copy(isAiBusy = true) }
            if (!isDemo && state.isAuthenticated) {
                val quotaRes = mxRepo.consumeJefaQuota(state.globalConfig.jefaLimiteDiario)
                if (quotaRes.isFailure) {
                    _uiState.update {
                        it.copy(
                            isAiBusy = false,
                            errorMessage = quotaRes.exceptionOrNull()?.message ?: "Cuota diaria agotada"
                        )
                    }
                    return@launch
                }
                quotaRes.getOrNull()?.let { q -> _uiState.update { it.copy(jefaQuota = q) } }
            }

            appendEngineerMessage("PILOTO", trimmed)
            aiRepo.askJefaDeEquipo(trimmed, buildPilotSummaryContext(), tireBitmap, isDemo)
                .onSuccess { reply ->
                    appendEngineerMessage("JEFA", reply)
                    if (speakReply) {
                        ensureVoiceManager()
                        voiceManager?.speak(reply)
                    }
                }
                .onFailure { e ->
                    appendEngineerMessage("JEFA", "Error Gemini AI: ${e.localizedMessage ?: "No disponible"}")
                }
            _uiState.update { it.copy(isAiBusy = false) }
        }
    }

    fun analyzeLastSessionWritten() {
        val session = _uiState.value.pastSessions.firstOrNull()
        val prompt = if (session != null) {
            "Analiza por escrito mi última tanda en ${session.circuitoNombre}: vueltas=${session.lapTimesMs.map { formatLapTime(it) }}, mejor=${formatLapTime(session.bestLapMs)}, consistencia=${session.consistencyPct.roundToInt()}%, caídas=${session.crashesCount}."
        } else {
            "Analiza mi tanda actual con ${ _uiState.value.activeLaps.size } vueltas."
        }
        consultJefaText(prompt, speakReply = false)
    }

    fun analyzeLipoWearWritten() {
        val liposDesc = _uiState.value.lipos.joinToString(" | ") {
            "${it.label}: ${it.cycles} ciclos, caída en vuelta ${it.dropOffLap}"
        }
        consultJefaText("Analiza el desgaste de mi parque de baterías LiPo: $liposDesc", speakReply = false)
    }

    fun analyzeTirePhoto(bitmap: Bitmap) {
        consultJefaText(
            "Analiza el desgaste, taqueado o cristalización de este neumático RC y dime si toca rotarlo, cambiar compuesto o ajustar suspensión.",
            speakReply = false,
            tireBitmap = bitmap
        )
    }

    // --- Race Director Controls ---
    fun setDirectorOpenPanel(idx: Int) = _uiState.update { it.copy(directorOpenPanel = idx) }
    fun setAntenaFullscreen(full: Boolean) = _uiState.update { it.copy(isAntenaFullscreen = full) }
    fun setSelectedCameraRole(role: CameraRole) = _uiState.update { it.copy(selectedCameraRole = role) }
    fun setAutoAdaptableCurve(enabled: Boolean) = _uiState.update { it.copy(isAutoAdaptableCurve = enabled) }
    fun setManualSensitivityPct(pct: Int) = _uiState.update { it.copy(manualSensitivityPct = pct) }
    fun setManualColorMatchPct(pct: Int) = _uiState.update { it.copy(manualColorMatchPct = pct) }
    fun setRadarDistanceMeters(m: Double) {
        _uiState.update { it.copy(radarDistanceMeters = m.coerceIn(1.0, 200.0)) }
        updateRoomFields(mapOf("radarDistanceM" to m.coerceIn(1.0, 200.0)))
    }

    fun directorSetState(estado: String) {
        val now = System.currentTimeMillis()
        val updates = mutableMapOf<String, Any>("estado" to estado)
        if (estado == "warmup" || estado == "carrera") {
            updates["raceStartEpochMs"] = now
            updates["holeshotPilotoId"] = ""
            updates["holeshotNombre"] = ""
        }
        updateRoomFields(updates)
        showToast("Dirección: estado cambiado a ${estado.uppercase()}")
    }

    fun directorSetFlag(bandera: String) {
        updateRoomFields(mapOf("bandera" to bandera))
        showToast("Bandera: ${bandera.uppercase()}")
    }

    fun directorSetFormat(modo: TrainingMode, durationSeconds: Long) {
        updateRoomFields(mapOf("modo" to modo.id, "duracionSegundos" to durationSeconds.coerceAtLeast(0L)))
        showToast("Formato: ${modo.label}")
    }

    fun directorUpdateZonaPista(top: Int, bottom: Int, left: Int, right: Int) {
        val validated = ZonaPista(top, bottom, left, right).validated()
        _uiState.update {
            it.copy(
                raceRoom = it.raceRoom.copy(
                    zonaTop = validated.topPct.toLong(),
                    zonaBottom = validated.bottomPct.toLong(),
                    zonaLeft = validated.leftPct.toLong(),
                    zonaRight = validated.rightPct.toLong()
                )
            )
        }
        viewModelScope.launch {
            prefsRepo.saveZonaPista(
                validated.topPct.toLong(),
                validated.bottomPct.toLong(),
                validated.leftPct.toLong(),
                validated.rightPct.toLong()
            )
        }
        updateRoomFields(
            mapOf(
                "zonaTop" to validated.topPct.toLong(),
                "zonaBottom" to validated.bottomPct.toLong(),
                "zonaLeft" to validated.leftPct.toLong(),
                "zonaRight" to validated.rightPct.toLong()
            )
        )
    }

    fun directorCalibrateAntenna(role: CameraRole) {
        val cmdKey = if (role == CameraRole.ANTENA_2) "ant2Command" else "ant1Command"
        updateRoomFields(mapOf(cmdKey to "CALIBRAR_${System.currentTimeMillis()}"))
        showToast("Orden de calibración enviada a ${role.label}.")
    }

    fun directorTogglePilotRadioLock(pilot: RoomPilotState) {
        val next = !pilot.radioLocked
        _uiState.update { s ->
            s.copy(roomPilots = s.roomPilots.map { if (it.id == pilot.id) it.copy(radioLocked = next) else it })
        }
        if (_uiState.value.demoMode == DemoMode.NONE && _uiState.value.isAuthenticated) {
            viewModelScope.launch {
                mxRepo.directorUpdatePilot(
                    _uiState.value.activeCircuit.id,
                    pilot.id,
                    mapOf("radioLocked" to next)
                )
            }
        }
    }

    fun directorAssignCaptureToPilot(capture: OpticalCapture, pilot: RoomPilotState) {
        _uiState.update { s ->
            s.copy(
                roomCaptures = s.roomCaptures.map {
                    if (it.id == capture.id) it.copy(assignedPilotoId = pilot.id, assignedNombre = pilot.nombre, detectedDorsal = pilot.dorsal)
                    else it
                }
            )
        }
        if (_uiState.value.demoMode == DemoMode.NONE && _uiState.value.isAuthenticated) {
            viewModelScope.launch {
                mxRepo.assignCapturePilot(
                    _uiState.value.activeCircuit.id,
                    capture.id,
                    pilot.id,
                    pilot.nombre,
                    pilot.dorsal
                )
            }
        }
    }

    // --- Optical Camera Events ---
    fun onOpticalMetrics(motionPct: Float, matchPct: Int) {
        _uiState.update { it.copy(liveMotionPct = motionPct, liveColorMatchPct = matchPct) }
    }

    fun onOpticalDetection(event: DetectionEvent) {
        val state = _uiState.value
        val role = state.selectedCameraRole
        val room = state.raceRoom

        if (role == CameraRole.RADAR) {
            if (state.radarPointACrossMs == 0L) {
                _uiState.update { it.copy(radarPointACrossMs = event.timestampMs) }
                showToast("Radar Punto A cortado. Esperando Punto B...")
                return
            } else {
                val deltaMs = (event.timestampMs - state.radarPointACrossMs).coerceAtLeast(50L)
                val speedKmh = (state.radarDistanceMeters / (deltaMs / 1000.0)) * 3.6
                _uiState.update { it.copy(radarPointACrossMs = 0L) }
                val cap = OpticalCapture(
                    id = "rad_${event.timestampMs}",
                    userId = state.currentUserId,
                    sourceAntenna = "radar",
                    detectedDorsal = event.detectedDorsalGuess,
                    assignedPilotoId = event.matchedPilot?.id.orEmpty(),
                    assignedNombre = event.matchedPilot?.nombre ?: "RADAR",
                    colorMatchPct = event.colorMatchPct.toLong(),
                    speedKmh = speedKmh,
                    thumbnailBase64 = event.croppedJpegBase64
                )
                saveOpticalCaptureLocalAndCloud(cap)
                if (speedKmh > room.radarMaxKmh) {
                    updateRoomFields(mapOf("radarMaxKmh" to speedKmh))
                }
                showToast("Radar: ${String.format(Locale.US, "%.1f", speedKmh)} km/h")
                return
            }
        }

        // Antena 1 (Meta) or Antena 2 (Refuerzo ±0.5s cross-confirmation)
        if (role == CameraRole.ANTENA_2) {
            val recentAnt1 = state.roomCaptures.firstOrNull {
                it.sourceAntenna == "ant_1" && abs((it.createdAt?.toDate()?.time ?: event.timestampMs) - event.timestampMs) <= 500L
            }
            if (recentAnt1 != null && event.matchedPilot != null && recentAnt1.assignedPilotoId.isBlank()) {
                directorAssignCaptureToPilot(recentAnt1, event.matchedPilot)
                showToast("Antena 2 confirmó a #${event.matchedPilot.dorsal} ${event.matchedPilot.nombre}")
                return
            }
        }

        val matched = event.matchedPilot
        val isHoleshot = (room.estado == "carrera" && room.holeshotPilotoId.isBlank() && matched != null)
        if (isHoleshot && matched != null) {
            updateRoomFields(mapOf("holeshotPilotoId" to matched.id, "holeshotNombre" to matched.nombre))
        }

        val outOfTime = room.duracionSegundos > 0L && room.raceStartEpochMs > 0L &&
            (event.timestampMs - room.raceStartEpochMs) > room.duracionSegundos * 1000L

        // If matched pilot is local user, trigger their transponder pass
        if (matched?.userId == state.currentUserId || state.roomPilots.isEmpty()) {
            registerFinishLineCross(isRemoteAntenna = true)
        } else {
            TransponderFeedback.triggerLapCross(appContext)
        }

        val cap = OpticalCapture(
            id = "cap_${event.timestampMs}",
            userId = state.currentUserId,
            sourceAntenna = role.id,
            detectedDorsal = matched?.dorsal ?: event.detectedDorsalGuess,
            assignedPilotoId = matched?.id.orEmpty(),
            assignedNombre = matched?.nombre.orEmpty(),
            colorMatchPct = event.colorMatchPct.toLong(),
            lapTimeMs = matched?.lastLapMs ?: 0L,
            isHoleshot = isHoleshot,
            outOfTime = outOfTime,
            thumbnailBase64 = event.croppedJpegBase64
        )
        saveOpticalCaptureLocalAndCloud(cap)
    }

    private fun saveOpticalCaptureLocalAndCloud(cap: OpticalCapture) {
        _uiState.update { it.copy(roomCaptures = listOf(cap) + it.roomCaptures.take(29)) }
        if (_uiState.value.demoMode == DemoMode.NONE && _uiState.value.isAuthenticated) {
            viewModelScope.launch {
                mxRepo.saveOpticalCapture(_uiState.value.activeCircuit.id, cap)
            }
        }
    }

    // --- Beta & Admin ---
    fun submitBetaReport(message: String) {
        val state = _uiState.value
        if (message.trim().length < 3) {
            showToast("Escribe al menos 3 caracteres en tu reporte.")
            return
        }
        val deviceInfo = "${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})"
        val viewLabel = "${state.activeRole.name}/${state.pilotTab.name}"
        if (state.demoMode != DemoMode.NONE) {
            _uiState.update {
                it.copy(
                    showBetaModal = false,
                    betaReports = listOf(
                        BetaReport(
                            id = "demo_rep_${System.currentTimeMillis()}",
                            nombre = state.profile.nombre,
                            vistaActiva = viewLabel,
                            mensaje = message,
                            deviceInfo = deviceInfo
                        )
                    ) + it.betaReports,
                    toastMessage = "Reporte guardado en Modo Demo."
                )
            }
            return
        }
        viewModelScope.launch {
            mxRepo.submitBetaReport(state.profile.nombre, viewLabel, message, deviceInfo)
                .onSuccess {
                    _uiState.update { it.copy(showBetaModal = false) }
                    showToast("¡Gracias! Reporte enviado a Buzón Beta.")
                }
                .onFailure { _uiState.update { s -> s.copy(errorMessage = it.localizedMessage) } }
        }
    }

    fun updateGlobalConfig(jefaLimit: Long, circuitName: String, lengthM: Double, profile: String) {
        val cfg = GlobalConfig(
            id = "global",
            jefaLimiteDiario = jefaLimit.coerceIn(1L, 500L),
            officialCircuitName = circuitName.ifBlank { "Metropolitano MX" },
            officialCircuitLengthM = lengthM.coerceIn(0.0, 10000.0),
            officialCircuitProfile = profile.ifBlank { "0-100% Trazado" }
        )
        _uiState.update { it.copy(globalConfig = cfg) }
        if (_uiState.value.demoMode == DemoMode.NONE && _uiState.value.isAuthenticated) {
            viewModelScope.launch {
                mxRepo.saveGlobalConfig(cfg)
                    .onSuccess { showToast("Configuración global guardada.") }
                    .onFailure { _uiState.update { s -> s.copy(errorMessage = it.localizedMessage) } }
            }
        }
    }

    fun clearToast() = _uiState.update { it.copy(toastMessage = null) }
    fun clearError() = _uiState.update { it.copy(errorMessage = null) }
    private fun showToast(msg: String) = _uiState.update { it.copy(toastMessage = msg) }

    // --- Internal Helpers ---
    private fun updateRoomFields(fields: Map<String, Any>) {
        _uiState.update { s ->
            var r = s.raceRoom
            (fields["estado"] as? String)?.let { r = r.copy(estado = it) }
            (fields["modo"] as? String)?.let { r = r.copy(modo = it) }
            (fields["bandera"] as? String)?.let { r = r.copy(bandera = it) }
            (fields["duracionSegundos"] as? Long)?.let { r = r.copy(duracionSegundos = it) }
            (fields["raceStartEpochMs"] as? Long)?.let { r = r.copy(raceStartEpochMs = it) }
            (fields["holeshotPilotoId"] as? String)?.let { r = r.copy(holeshotPilotoId = it) }
            (fields["holeshotNombre"] as? String)?.let { r = r.copy(holeshotNombre = it) }
            (fields["radarMaxKmh"] as? Double)?.let { r = r.copy(radarMaxKmh = it) }
            s.copy(raceRoom = r)
        }
        if (_uiState.value.demoMode == DemoMode.NONE && _uiState.value.isAuthenticated) {
            viewModelScope.launch {
                mxRepo.ensureOrUpdateRoom(_uiState.value.activeCircuit.id, fields)
            }
        }
    }

    private fun syncPilotRoomState(firstCross: Long? = null, lastCross: Long? = null) {
        val state = _uiState.value
        val times = state.activeLaps.map { it.durationMs }
        val roomState = RoomPilotState(
            id = state.currentUserId,
            userId = state.currentUserId,
            roomPublic = true,
            nombre = state.profile.nombre,
            dorsal = state.profile.dorsal,
            colorHex = state.profile.colorHex,
            secondaryColorHex = state.profile.secondaryColorHex,
            modalidad = state.profile.modalidad,
            lapsCount = times.size.toLong(),
            bestLapMs = times.minOrNull() ?: 0L,
            lastLapMs = times.lastOrNull() ?: 0L,
            totalTimeMs = times.sum(),
            crashes = state.activeCrashes.toLong(),
            lives = state.livesRemaining.toLong(),
            streak = state.cleanStreak.toLong(),
            pitBoardMsg = state.pitBoardBanner,
            firstCrossEpochMs = firstCross ?: 0L,
            lastCrossEpochMs = lastCross ?: 0L,
            outOfTimeLaps = state.activeLaps.count { it.outOfTime }.toLong()
        )
        _uiState.update { s ->
            val others = s.roomPilots.filterNot { it.id == roomState.id }
            s.copy(roomPilots = listOf(roomState) + others)
        }
        if (state.demoMode == DemoMode.NONE && state.isAuthenticated) {
            viewModelScope.launch {
                mxRepo.syncPilotInRoom(state.activeCircuit.id, roomState)
            }
        }
    }

    private fun startChronoLoop() {
        chronoJob?.cancel()
        chronoJob = viewModelScope.launch {
            while (true) {
                delay(50L)
                val s = _uiState.value
                if (!s.isRunActive || !s.hasFirstCrossOccurred || s.lapStartEpochMs <= 0L) break
                val elapsed = System.currentTimeMillis() - s.lapStartEpochMs
                _uiState.update { it.copy(currentChronoMs = elapsed) }

                // Proactive sector crash warning ~2s before entering danger zone
                if (!sectorWarningDispatchedForLap && s.crashSectorsPct.isNotEmpty()) {
                    val refMs = s.activeLaps.minOfOrNull { it.durationMs } ?: 20_000L
                    val currentPct = ((elapsed.toDouble() / refMs) * 100.0).roundToInt()
                    val dangerPct = s.crashSectorsPct.groupingBy { (it / 10) * 10 }.eachCount()
                        .entries.firstOrNull { it.value >= 2 }?.key
                    if (dangerPct != null && currentPct in (dangerPct - 12)..(dangerPct - 6)) {
                        sectorWarningDispatchedForLap = true
                        speakIfEngineerActive("Ojo en el sector del $dangerPct por ciento, zona de caídas.")
                    }
                }
            }
        }
    }

    private fun stopChronoLoop() {
        chronoJob?.cancel()
        chronoJob = null
    }

    private fun speakIfEngineerActive(text: String) {
        if (_uiState.value.voiceEnabled) {
            voiceManager?.speak(text)
        }
    }

    private fun appendEngineerMessage(sender: String, text: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val msg = EngineerMessage(
            id = "msg_${System.nanoTime()}",
            sender = sender,
            text = text,
            timestampLabel = time
        )
        _uiState.update { it.copy(engineerMessages = (it.engineerMessages + msg).takeLast(30)) }
    }

    private fun buildPilotSummaryContext(): String {
        val s = _uiState.value
        val setup = s.setups.firstOrNull { it.id == s.activeSetupId } ?: s.setups.firstOrNull()
        val lipo = s.lipos.firstOrNull { it.id == s.activeLipoId } ?: s.lipos.firstOrNull()
        return buildString {
            append("Piloto: #${s.profile.dorsal} ${s.profile.nombre} (${s.profile.modalidad}). ")
            append("Circuito: ${s.activeCircuit.nombre} (${s.activeCircuit.cuerdaMetros}m, ${s.activeCircuit.perfilTrazado}). ")
            append("Vueltas actuales: ${s.activeLaps.map { formatLapTime(it.durationMs) }}. ")
            append("Caídas: ${s.activeCrashes}. ")
            if (setup != null) {
                append("Setup activo (${setup.name}): horquilla=${setup.forkOil}, amort=${setup.shockOil}, gyro=${setup.gyroSetting}, leanBars=${setup.leanBarsMm}mm, desarrollo=${setup.gearing}. ")
            }
            if (lipo != null) {
                append("Batería: ${lipo.label} (${lipo.cycles} ciclos, caída vuelta ${lipo.dropOffLap}).")
            }
        }
    }

    private fun computeConsistencyPct(times: List<Long>): Double {
        if (times.size < 2) return 100.0
        val mean = times.average()
        if (mean <= 0.0) return 0.0
        val variance = times.map { (it - mean) * (it - mean) }.average()
        val cv = sqrt(variance) / mean
        return ((1.0 - cv) * 100.0).coerceIn(0.0, 100.0)
    }

    private fun startFirestoreListeners(uid: String, isAdmin: Boolean) {
        stopFirestoreListeners()

        fun <T> launchStream(flow: kotlinx.coroutines.flow.Flow<T>, onEach: (T) -> Unit) {
            val job = viewModelScope.launch {
                flow.catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val root = fsErr ?: error
                    Log.w("MetropolitanoVM", "Firestore stream error", root)
                }.collect { onEach(it) }
            }
            firestoreJobs.add(job)
        }

        launchStream(mxRepo.observeProfile(uid)) { profile ->
            if (profile != null) _uiState.update { it.copy(profile = profile) }
        }
        launchStream(mxRepo.observeBikes(uid)) { bikes ->
            _uiState.update { it.copy(bikes = bikes) }
        }
        launchStream(mxRepo.observeSetups(uid)) { setups ->
            _uiState.update { s ->
                s.copy(
                    setups = setups,
                    activeSetupId = s.activeSetupId.ifBlank { setups.firstOrNull()?.id.orEmpty() },
                    compareSetupAId = s.compareSetupAId.ifBlank { setups.firstOrNull()?.id.orEmpty() },
                    compareSetupBId = s.compareSetupBId.ifBlank { setups.getOrNull(1)?.id ?: setups.firstOrNull()?.id.orEmpty() }
                )
            }
        }
        launchStream(mxRepo.observeLipos(uid)) { lipos ->
            _uiState.update { s ->
                s.copy(
                    lipos = lipos,
                    activeLipoId = s.activeLipoId.ifBlank { lipos.firstOrNull()?.id.orEmpty() }
                )
            }
        }
        launchStream(mxRepo.observeSessions(uid)) { sessions ->
            _uiState.update { it.copy(pastSessions = sessions) }
        }
        launchStream(mxRepo.observeCircuits(uid)) { circuits ->
            _uiState.update { it.copy(customCircuits = circuits) }
        }
        launchStream(mxRepo.observeWorldRankings()) { rankings ->
            _uiState.update { it.copy(worldRankings = rankings) }
        }
        launchStream(mxRepo.observeTodayQuota()) { quota ->
            if (quota != null) _uiState.update { it.copy(jefaQuota = quota) }
        }
        launchStream(mxRepo.observeGlobalConfig()) { cfg ->
            if (cfg != null) _uiState.update { it.copy(globalConfig = cfg) }
        }
        launchStream(mxRepo.observeBetaReports(uid, isAdmin)) { reports ->
            _uiState.update { it.copy(betaReports = reports) }
        }
        launchStream(mxRepo.observeRaceRoom(_uiState.value.activeCircuit.id)) { room ->
            if (room != null) _uiState.update { it.copy(raceRoom = room) }
        }
        launchStream(mxRepo.observeRoomPilots(_uiState.value.activeCircuit.id)) { pilots ->
            _uiState.update { it.copy(roomPilots = pilots) }
        }
        launchStream(mxRepo.observeRoomCaptures(_uiState.value.activeCircuit.id)) { captures ->
            _uiState.update { it.copy(roomCaptures = captures) }
        }
    }

    fun stopFirestoreListeners() {
        firestoreJobs.forEach { it.cancel() }
        firestoreJobs.clear()
    }

    override fun onCleared() {
        super.onCleared()
        stopFirestoreListeners()
        stopChronoLoop()
        voiceManager?.release()
    }
}
