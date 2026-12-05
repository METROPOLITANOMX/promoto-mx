package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppRole {
    ACCESS,
    PILOT,
    DIRECTOR,
    CAMERA,
    ADMIN
}

enum class DemoMode {
    NONE,
    MOTO_DEMO,
    RALLY_DEMO
}

enum class PilotTab(val label: String) {
    WORKSHOP("TALLER"),
    TRACK("PISTA"),
    GARAGE("GARAJE"),
    ENGINEER("INGENIERO"),
    TIMES("TIEMPOS")
}

enum class TrainingMode(val id: String, val label: String, val shortDesc: String) {
    LIBRE("libre", "Entrenamiento Libre", "Sin límite ni penalizaciones"),
    NORMAL("normal", "Carrera Normal", "Clasificación oficial por vueltas y tiempo"),
    VIDAS3("vidas3", "3 Vidas (Supervivencia)", "Cada caída resta 1 vida"),
    RACHA("racha", "Racha Limpia", "Multiplicador por giros consecutivos sin caer"),
    PEN10("pen10", "Penalización +10s", "+10.000s sumados por cada caída"),
    CONSISTENCIA("consistencia", "Consistencia", "Premia mínima desviación entre vueltas")
}

enum class CameraRole(val id: String, val label: String) {
    ANTENA_1("ant_1", "ANTENA 1 · META"),
    ANTENA_2("ant_2", "ANTENA 2 · REFUERZO"),
    RADAR("radar", "RADAR VELOCIDAD")
}

data class VehiclePartSpec(
    val name: String,
    val spec: String,
    val offsetX: Float,
    val offsetY: Float
)

data class VehicleCatalogItem(
    val id: String,
    val brandModel: String,
    val modalidad: String, // MX, SM, RALLY
    val displacementOrPower: String,
    val weightKg: String,
    val rcScaleNote: String,
    val history: String,
    val sketchfabCredit: String,
    val isMultiPart: Boolean,
    @DrawableRes val heroRes: Int,
    val explodeParts: List<VehiclePartSpec>
)

object VehicleCatalog {
    val items: List<VehicleCatalogItem> = listOf(
        VehicleCatalogItem(
            id = "suzuki_rmz_450",
            brandModel = "Suzuki RM-Z 450",
            modalidad = "MX",
            displacementOrPower = "449cc 4T · Brushless 3800Kv RC",
            weightKg = "3.45 kg (Promoto MX)",
            rcScaleNote = "Chasis estrecho de aluminio y horquilla invertida de largo recorrido.",
            history = "Icono amarillo del AMA Motocross desde 2005, célebre por su paso por curva preciso y estabilidad en roderas.",
            sketchfabCredit = "\"Suzuki RM-Z 450\" (skfb.ly) by vicky.7774897 — CC-BY-4.0",
            isMultiPart = true,
            heroRes = R.drawable.img_bike_mx_hero,
            explodeParts = listOf(
                VehiclePartSpec("Horquilla Invertida", "Aceite 35wt · Muelle Medio", -0.9f, -0.5f),
                VehiclePartSpec("Chasis & Subchasis", "Aluminio 6061-T6 + Plásticos", 0f, -0.7f),
                VehiclePartSpec("Basculante & Amortiguador", "Pro-Link 40wt · Sag 28%", 0.9f, 0.3f),
                VehiclePartSpec("Volante Inercia / Gyro", "MS6X Alta Estabilidad", 0f, 0.8f),
                VehiclePartSpec("Barras Lean Bar", "14.5 mm · Tope Curva", -0.6f, 0.7f)
            )
        ),
        VehicleCatalogItem(
            id = "husqvarna_fs_450",
            brandModel = "Husqvarna FS 450 SM",
            modalidad = "SM",
            displacementOrPower = "450cc Supermoto · Slicks SM",
            weightKg = "3.40 kg (Promoto SM)",
            rcScaleNote = "Llantas 16.5\" equivalentes con compuesto slick blando y lean bars cortos.",
            history = "Dominadora del Mundial de Supermoto S1GP gracias a su embrague antirrebote y geometría ágil en asfalto.",
            sketchfabCredit = "\"2022 Husqavarna FS 450\" (skfb.ly) by OUTPISTON — CC-BY-NC-SA-4.0",
            isMultiPart = true,
            heroRes = R.drawable.img_bike_sm_hero,
            explodeParts = listOf(
                VehiclePartSpec("Tren Delantero SM", "Aceite 45wt · Recorrido Corto", -0.85f, -0.45f),
                VehiclePartSpec("Subchasis Carbono", "Perfil Bajo Asfalto", 0f, -0.75f),
                VehiclePartSpec("Basculante Trasero", "Aceite 50wt · Rebote Rápido", 0.85f, 0.35f),
                VehiclePartSpec("Giroscopio Trasero", "Modo SM Curva Rápida", 0f, 0.8f),
                VehiclePartSpec("Slicks & Lean Bars", "11.0 mm Máx Inclinación", 0.6f, 0.75f)
            )
        ),
        VehicleCatalogItem(
            id = "stark_varg_sm",
            brandModel = "Stark Varg SM",
            modalidad = "SM",
            displacementOrPower = "80 CV Eléctrica · Par Instantáneo",
            weightKg = "3.35 kg (SM Race)",
            rcScaleNote = "Respuesta lineal sin embrague, perfecta para emular curvas de potencia LiPo 2S/3S.",
            history = "Revolucionó el motocross y supermoto eléctrico con 80 CV configurables y ligereza récord.",
            sketchfabCredit = "\"Stark Varg SM\" (sketchfab.com) by Hari Yojuta — CC-BY-4.0",
            isMultiPart = true,
            heroRes = R.drawable.img_bike_sm_hero,
            explodeParts = listOf(
                VehiclePartSpec("Batería LiPo Central", "5000mAh 2S 100C Hardcase", 0f, -0.65f),
                VehiclePartSpec("Horquilla KYB SM", "42wt · Compresión Firme", -0.9f, -0.4f),
                VehiclePartSpec("Motor Brushless", "Piñón 14T / Corona 48T", 0.75f, 0.4f),
                VehiclePartSpec("Giroscopio Alta Resp.", "85% Velocidad", 0f, 0.8f)
            )
        ),
        VehicleCatalogItem(
            id = "ktm_250_sxf",
            brandModel = "KTM 250 SX-F",
            modalidad = "MX",
            displacementOrPower = "250cc 4T · Alta Rotación",
            weightKg = "3.42 kg (Promoto MX)",
            rcScaleNote = "Agilidad extrema en dubbies y cambios rápidos de dirección.",
            history = "Campeona del mundo MX2 durante más de una década con chasis multitubular cromoly.",
            sketchfabCredit = "\"Motorcycle KTM 250 SX-F\" (skfb.ly) by Dakta.Grower.Nzl — CC-BY-4.0",
            isMultiPart = true,
            heroRes = R.drawable.img_bike_mx_hero,
            explodeParts = listOf(
                VehiclePartSpec("Horquilla WP XACT", "32.5wt · Sensible en Baches", -0.85f, -0.45f),
                VehiclePartSpec("Chasis Naranja", "Subchasis Ligero", 0f, -0.7f),
                VehiclePartSpec("PDS / Bieletas", "37.5wt · Progresivo", 0.85f, 0.35f),
                VehiclePartSpec("Neumáticos Tacos", "Dunlop Geomax MX33 RC", -0.5f, 0.75f)
            )
        ),
        VehicleCatalogItem(
            id = "ktm_450_exc",
            brandModel = "KTM 450 EXC",
            modalidad = "MX",
            displacementOrPower = "449cc Enduro · Tracción Total",
            weightKg = "3.48 kg (Enduro/MX)",
            rcScaleNote = "Suspensiones blandas para terreno roto y máxima tracción en salida de horquilla.",
            history = "Referencia absoluta en EnduroGP y Rally Raid por su entrega noble de potencia.",
            sketchfabCredit = "\"KTM 450 EXC\" (skfb.ly) by Motocross 3D — CC-BY-4.0",
            isMultiPart = false,
            heroRes = R.drawable.img_bike_mx_hero,
            explodeParts = emptyList()
        ),
        VehicleCatalogItem(
            id = "honda_crf_450",
            brandModel = "Honda CRF 450",
            modalidad = "MX",
            displacementOrPower = "449cc Unicam · HRC Factory",
            weightKg = "3.46 kg (Promoto MX)",
            rcScaleNote = "Balance perfecto entre estabilidad en recta y entrada agresiva a curva.",
            history = "Estrella del equipo HRC con títulos consecutivos en AMA Supercross y MXGP.",
            sketchfabCredit = "\"(FREE) Honda CRF 450\" (skfb.ly) by Jacobdesigns — CC-BY-4.0",
            isMultiPart = true,
            heroRes = R.drawable.img_bike_mx_hero,
            explodeParts = listOf(
                VehiclePartSpec("Horquilla Showa", "35wt · Muelle 0.48", -0.9f, -0.45f),
                VehiclePartSpec("Bastidor Twin-Spar", "Rigidez Lateral HRC", 0f, -0.7f),
                VehiclePartSpec("Amortiguador Pro-Link", "40wt · Alta Velocidad", 0.9f, 0.3f),
                VehiclePartSpec("Lean Bars MX", "15.0 mm Tierra Suelta", 0.5f, 0.75f)
            )
        ),
        VehicleCatalogItem(
            id = "honda_crf_250",
            brandModel = "Honda CRF 250",
            modalidad = "MX",
            displacementOrPower = "249cc 4T · Precisión Técnica",
            weightKg = "3.41 kg (Promoto MX)",
            rcScaleNote = "Ideal para circuitos técnicos revirados y trazadas interiores.",
            history = "Base de múltiples campeonatos 250SX gracias a su manejabilidad intuitiva.",
            sketchfabCredit = "\"Honda CRF 250 4 stroke dirt-bike\" (skfb.ly) by moto man 135 — CC-BY-4.0",
            isMultiPart = false,
            heroRes = R.drawable.img_bike_mx_hero,
            explodeParts = emptyList()
        ),
        VehicleCatalogItem(
            id = "travis_pastrana_199",
            brandModel = "Travis Pastrana #199",
            modalidad = "MX",
            displacementOrPower = "Edición Nitro Circus #199",
            weightKg = "3.45 kg (FMX / MX)",
            rcScaleNote = "Configuración equilibrada para saltos dobles, dubbies y aterrizajes suaves.",
            history = "Tributo al legendario #199 de Nitro Circus y los X Games, pionero del doble backflip.",
            sketchfabCredit = "\"Travis Pastrana Nitro Circus Dirt Bike\" (skfb.ly) by johnnokomis — CC-BY-4.0",
            isMultiPart = true,
            heroRes = R.drawable.img_bike_mx_hero,
            explodeParts = listOf(
                VehiclePartSpec("Horquilla FMX", "40wt · Anti-Topes", -0.85f, -0.45f),
                VehiclePartSpec("Decoración #199", "Nitro Circus Special", 0f, -0.7f),
                VehiclePartSpec("Amortiguador Tras.", "45wt · Recepción Saltos", 0.85f, 0.35f),
                VehiclePartSpec("Volante Inercia", "Estabilidad Aérea Max", 0f, 0.8f)
            )
        ),
        VehicleCatalogItem(
            id = "beta_450_rx",
            brandModel = "Beta 450 RX",
            modalidad = "MX",
            displacementOrPower = "449cc Italian Factory MX",
            weightKg = "3.44 kg (Promoto MX)",
            rcScaleNote = "Tracción progresiva italiana y dirección firme en frenadas bacheadas.",
            history = "La entrada oficial de Beta en el Mundial MXGP con chasis específico de motocross.",
            sketchfabCredit = "Modelo técnico de taller Promoto MX · CC-BY-4.0",
            isMultiPart = false,
            heroRes = R.drawable.img_bike_mx_hero,
            explodeParts = emptyList()
        ),
        VehicleCatalogItem(
            id = "sherco_mx",
            brandModel = "Sherco Motocross",
            modalidad = "MX",
            displacementOrPower = "300/450 Factory Racing",
            weightKg = "3.45 kg (Promoto MX)",
            rcScaleNote = "Centro de gravedad bajo para curvas en horquilla y terreno deslizante.",
            history = "Ingeniería francesa y española forjada en los terrenos más exigentes del off-road.",
            sketchfabCredit = "Modelo técnico de taller Promoto MX · CC-BY-4.0",
            isMultiPart = false,
            heroRes = R.drawable.img_bike_mx_hero,
            explodeParts = emptyList()
        ),
        VehicleCatalogItem(
            id = "toyota_yaris_rally1",
            brandModel = "Toyota GR Yaris Rally1 WRC",
            modalidad = "RALLY",
            displacementOrPower = "4WD RC Rally · Diferenciales Activos",
            weightKg = "2.15 kg (1/10 WRC)",
            rcScaleNote = "Tracción integral 4WD con regulación de diferenciales del/central/tras, camber y toe.",
            history = "Campeón del Mundo de Rallies WRC híbrido, adaptado a tramos RC de tierra y asfalto.",
            sketchfabCredit = "\"Toyota GR Yaris Rally WRC | https://vecarz.com\" (skfb.ly) by vecarz — CC-BY-4.0",
            isMultiPart = true,
            heroRes = R.drawable.img_rally_car_hero,
            explodeParts = listOf(
                VehiclePartSpec("Diferencial Delantero", "Silicona 7000cSt · Entrada", -0.85f, -0.4f),
                VehiclePartSpec("Diferencial Central", "Silicona 10000cSt · Reparto", 0f, -0.7f),
                VehiclePartSpec("Diferencial Trasero", "Silicona 3000cSt · Salida", 0.85f, 0.3f),
                VehiclePartSpec("Amortiguación & Altura", "350cSt · Camber -2.0° / Toe 1°", 0f, 0.8f)
            )
        )
    )

    fun bikesOnly(): List<VehicleCatalogItem> = items.filter { it.modalidad != "RALLY" }
    fun rallyItem(): VehicleCatalogItem = items.first { it.id == "toyota_yaris_rally1" }
    fun byId(id: String): VehicleCatalogItem = items.firstOrNull { it.id == id } ?: items.first()
}

@Keep
@IgnoreExtraProperties
data class PilotProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nombre: String = "PILOTO",
    val dorsal: Long = 1L,
    val colorHex: String = "#FF6600",
    val secondaryColorHex: String = "#FFFFFF",
    val modalidad: String = "MX",
    val circuitoId: String = "metropolitano",
    val tourCompleted: Boolean = false,
    val role: String = "PILOT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GarageBike(
    @DocumentId val id: String = "",
    val userId: String = "",
    val brandModel: String = "Suzuki RM-Z 450",
    val modalidad: String = "MX",
    val totalLaps: Long = 0L,
    val maintenanceIntervalLaps: Long = 80L,
    val lastMaintenanceLap: Long = 0L,
    val photoUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val lapsSinceMaintenance: Long get() = (totalLaps - lastMaintenanceLap).coerceAtLeast(0L)
    val needsMaintenance: Boolean get() = lapsSinceMaintenance >= maintenanceIntervalLaps
}

@Keep
@IgnoreExtraProperties
data class SetupSheet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bikeId: String = "suzuki_rmz_450",
    val name: String = "Setup Base",
    val circuitoId: String = "metropolitano",
    val clima: String = "Seco 22°C",
    val modalidad: String = "MX",
    val forkOil: String = "35wt",
    val forkSpring: String = "Medio (Stock)",
    val shockOil: String = "40wt",
    val shockSpring: String = "Progresivo",
    val gyroSetting: String = "80% Estándar",
    val rideHeightMm: Double = 24.0,
    val leanBarsMm: Double = 14.5,
    val gearing: String = "14T / 50T",
    val tires: String = "Dunlop Geomax MX33",
    // Rally fields
    val diffFront: String = "7000 cSt",
    val diffCenter: String = "10000 cSt",
    val diffRear: String = "3000 cSt",
    val camber: String = "-2.0° Del / -1.5° Tras",
    val toe: String = "1.0° Out Del / 2.0° In Tras",
    val bestLapMs: Long = 0L,
    val cleanLapsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LipoBattery(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "LiPo #1",
    val capacityMah: Long = 5000L,
    val cells: Long = 2L,
    val cycles: Long = 0L,
    val dropOffLap: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LapSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val circuitoId: String = "metropolitano",
    val circuitoNombre: String = "Metropolitano MX",
    val cuerdaMetros: Double = 185.0,
    val mode: String = "libre",
    val modalidad: String = "MX",
    val bestLapMs: Long = 0L,
    val top5AvgMs: Long = 0L,
    val consistencyPct: Double = 0.0,
    val crashesCount: Long = 0L,
    val lapTimesMs: List<Long> = emptyList(),
    val lapOutOfTime: List<Boolean> = emptyList(),
    val crashSectorsPct: List<Long> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomCircuit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nombre: String = "Metropolitano MX",
    val cuerdaMetros: Double = 185.0,
    val perfilTrazado: String = "0-25% Curva 1 | 25-55% Dubbies | 55-85% Zona técnica | 85-100% Horquilla meta",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RaceRoom(
    @DocumentId val id: String = "",
    val directorUid: String = "",
    val roomPublic: Boolean = true,
    val nombre: String = "Metropolitano MX",
    val cuerdaMetros: Double = 185.0,
    val perfilTrazado: String = "0-25% Curva 1 | 25-55% Dubbies | 55-85% Zona técnica | 85-100% Horquilla meta",
    val estado: String = "entrenamiento", // entrenamiento | warmup | carrera | parada
    val modo: String = "libre",           // libre | normal | vidas3 | racha | pen10 | consistencia
    val duracionSegundos: Long = 0L,      // 0 = ilimitado
    val bandera: String = "verde",        // verde | amarilla | boxes | ultima_vuelta
    val raceStartEpochMs: Long = 0L,
    val holeshotPilotoId: String = "",
    val holeshotNombre: String = "",
    val zonaTop: Long = 15L,
    val zonaBottom: Long = 85L,
    val zonaLeft: Long = 10L,
    val zonaRight: Long = 90L,
    val ant1Online: Boolean = false,
    val ant1Command: String = "",
    val ant2Online: Boolean = false,
    val ant2Command: String = "",
    val radarOnline: Boolean = false,
    val radarDistanceM: Double = 10.0,
    val radarMaxKmh: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomPilotState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roomPublic: Boolean = true,
    val nombre: String = "PILOTO",
    val dorsal: Long = 1L,
    val colorHex: String = "#FF6600",
    val secondaryColorHex: String = "#FFFFFF",
    val modalidad: String = "MX",
    val lapsCount: Long = 0L,
    val bestLapMs: Long = 0L,
    val lastLapMs: Long = 0L,
    val totalTimeMs: Long = 0L,
    val crashes: Long = 0L,
    val lives: Long = 3L,
    val streak: Long = 0L,
    val pitBoardMsg: String = "",
    val radioLocked: Boolean = false,
    val firstCrossEpochMs: Long = 0L,
    val lastCrossEpochMs: Long = 0L,
    val outOfTimeLaps: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OpticalCapture(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roomPublic: Boolean = true,
    val sourceAntenna: String = "ant_1",
    val detectedDorsal: Long = 0L,
    val assignedPilotoId: String = "",
    val assignedNombre: String = "",
    val colorMatchPct: Long = 0L,
    val lapTimeMs: Long = 0L,
    val speedKmh: Double = 0.0,
    val isHoleshot: Boolean = false,
    val outOfTime: Boolean = false,
    val thumbnailBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorldRankingEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val publicEntry: Boolean = true,
    val nombre: String = "",
    val dorsal: Long = 1L,
    val modalidad: String = "MX",
    val circuitoId: String = "metropolitano",
    val circuitoNombre: String = "Metropolitano MX",
    val bestLapMs: Long = 0L,
    val speedKmh: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BetaReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nombre: String = "",
    val vistaActiva: String = "",
    val mensaje: String = "",
    val deviceInfo: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JefaDailyQuota(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val usedCount: Long = 0L,
    val dailyLimit: Long = 15L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GlobalConfig(
    @DocumentId val id: String = "",
    val jefaLimiteDiario: Long = 15L,
    val officialCircuitName: String = "Metropolitano MX",
    val officialCircuitLengthM: Double = 185.0,
    val officialCircuitProfile: String = "0-25% Curva 1 | 25-55% Dubbies | 55-85% Zona técnica | 85-100% Horquilla meta",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ActiveLapEntry(
    val lapNumber: Int,
    val durationMs: Long,
    val outOfTime: Boolean,
    val incidentMarked: Boolean = false,
    val speedKmh: Double = 0.0
)

data class EngineerMessage(
    val id: String,
    val sender: String, // "PILOTO" | "INGENIERO" | "JEFA"
    val text: String,
    val timestampLabel: String
)

object DemoPresets {
    fun motoProfile(): PilotProfile = PilotProfile(
        id = "demo_moto_22",
        userId = "demo_moto_22",
        nombre = "PILOTO DEMO",
        dorsal = 22L,
        colorHex = "#FF6600",
        secondaryColorHex = "#FFFFFF",
        modalidad = "MX",
        circuitoId = "metropolitano",
        tourCompleted = true
    )

    fun rallyProfile(): PilotProfile = PilotProfile(
        id = "demo_rally_22",
        userId = "demo_rally_22",
        nombre = "PILOTO RALLY",
        dorsal = 22L,
        colorHex = "#E53935",
        secondaryColorHex = "#111111",
        modalidad = "RALLY",
        circuitoId = "tramo_tierra_wrc",
        tourCompleted = true
    )

    fun motoBikes(): List<GarageBike> = listOf(
        GarageBike(
            id = "suzuki_rmz_450",
            userId = "demo_moto_22",
            brandModel = "Suzuki RM-Z 450",
            modalidad = "MX",
            totalLaps = 64L,
            maintenanceIntervalLaps = 80L,
            lastMaintenanceLap = 0L
        ),
        GarageBike(
            id = "husqvarna_fs_450",
            userId = "demo_moto_22",
            brandModel = "Husqvarna FS 450 SM",
            modalidad = "SM",
            totalLaps = 92L,
            maintenanceIntervalLaps = 80L,
            lastMaintenanceLap = 10L
        )
    )

    fun rallyBikes(): List<GarageBike> = listOf(
        GarageBike(
            id = "toyota_yaris_rally1",
            userId = "demo_rally_22",
            brandModel = "Toyota GR Yaris Rally1 WRC",
            modalidad = "RALLY",
            totalLaps = 45L,
            maintenanceIntervalLaps = 60L,
            lastMaintenanceLap = 0L
        )
    )

    fun motoSetups(): List<SetupSheet> = listOf(
        SetupSheet(
            id = "setup_arcilla",
            userId = "demo_moto_22",
            bikeId = "suzuki_rmz_450",
            name = "Arcilla Seca Metropolitano",
            circuitoId = "metropolitano",
            clima = "Soleado 24°C",
            modalidad = "MX",
            forkOil = "35wt",
            forkSpring = "Medio (Stock)",
            shockOil = "40wt",
            shockSpring = "Progresivo",
            gyroSetting = "82% Estable",
            rideHeightMm = 24.0,
            leanBarsMm = 14.5,
            gearing = "14T / 50T",
            tires = "Dunlop Geomax MX33",
            bestLapMs = 17840L,
            cleanLapsCount = 14L
        ),
        SetupSheet(
            id = "setup_mojado",
            userId = "demo_moto_22",
            bikeId = "suzuki_rmz_450",
            name = "Barro / Tracción Blanda",
            circuitoId = "metropolitano",
            clima = "Húmedo 16°C",
            modalidad = "MX",
            forkOil = "30wt",
            forkSpring = "Blando",
            shockOil = "35wt",
            shockSpring = "Lineal Blando",
            gyroSetting = "75% Ágil",
            rideHeightMm = 26.5,
            leanBarsMm = 16.0,
            gearing = "13T / 52T",
            tires = "Taco Alto Arena",
            bestLapMs = 19120L,
            cleanLapsCount = 8L
        )
    )

    fun rallySetups(): List<SetupSheet> = listOf(
        SetupSheet(
            id = "setup_rally_gravel",
            userId = "demo_rally_22",
            bikeId = "toyota_yaris_rally1",
            name = "Grava Rápida WRC",
            circuitoId = "tramo_tierra_wrc",
            clima = "Seco 21°C",
            modalidad = "RALLY",
            shockOil = "350 cSt",
            shockSpring = "Medio Tierra",
            rideHeightMm = 19.0,
            gearing = "21T / 58T",
            tires = "Pirelli Scorpion Gravel RC",
            diffFront = "7000 cSt",
            diffCenter = "10000 cSt",
            diffRear = "3000 cSt",
            camber = "-2.0° Del / -1.5° Tras",
            toe = "1.0° Out Del / 2.0° In Tras",
            bestLapMs = 16450L,
            cleanLapsCount = 11L
        ),
        SetupSheet(
            id = "setup_rally_tarmac",
            userId = "demo_rally_22",
            bikeId = "toyota_yaris_rally1",
            name = "Asfalto Montecarlo",
            circuitoId = "tramo_tierra_wrc",
            clima = "Fresco 12°C",
            modalidad = "RALLY",
            shockOil = "500 cSt",
            shockSpring = "Duro Asfalto",
            rideHeightMm = 9.5,
            gearing = "24T / 54T",
            tires = "Slick Rally Asfalto",
            diffFront = "15000 cSt",
            diffCenter = "20000 cSt",
            diffRear = "5000 cSt",
            camber = "-3.0° Del / -2.0° Tras",
            toe = "0.5° Out Del / 2.5° In Tras",
            bestLapMs = 15210L,
            cleanLapsCount = 9L
        )
    )

    fun demoLipos(): List<LipoBattery> = listOf(
        LipoBattery(
            id = "lipo_1",
            label = "LiPo #1 · GensAce 5000mAh",
            capacityMah = 5000L,
            cells = 2L,
            cycles = 18L,
            dropOffLap = 9L,
            notes = "Empuje estable hasta vuelta 9; cae 0.35s en vuelta 10."
        ),
        LipoBattery(
            id = "lipo_2",
            label = "LiPo #2 · Spektrum G2 5000mAh",
            capacityMah = 5000L,
            cells = 2L,
            cycles = 7L,
            dropOffLap = 12L,
            notes = "Pack nuevo con curva plana hasta el giro 12."
        )
    )

    fun demoSessions(isRally: Boolean): List<LapSession> = listOf(
        LapSession(
            id = "demo_sess_1",
            circuitoId = if (isRally) "tramo_tierra_wrc" else "metropolitano",
            circuitoNombre = if (isRally) "Tramo Tierra WRC" else "Metropolitano MX",
            cuerdaMetros = if (isRally) 210.0 else 185.0,
            mode = "libre",
            modalidad = if (isRally) "RALLY" else "MX",
            bestLapMs = if (isRally) 16450L else 17840L,
            top5AvgMs = if (isRally) 16890L else 18210L,
            consistencyPct = 94.2,
            crashesCount = 1L,
            lapTimesMs = if (isRally) {
                listOf(18200L, 17320L, 16910L, 16450L, 16780L, 17050L, 21400L)
            } else {
                listOf(19420L, 18510L, 18120L, 17840L, 18090L, 18340L, 24100L)
            },
            lapOutOfTime = listOf(false, false, false, false, false, false, true),
            crashSectorsPct = listOf(38L)
        )
    )

    fun demoRankings(): List<WorldRankingEntry> = listOf(
        WorldRankingEntry(
            id = "rank_1",
            nombre = "RICHI #1",
            dorsal = 1L,
            modalidad = "MX",
            circuitoId = "metropolitano",
            circuitoNombre = "Metropolitano MX",
            bestLapMs = 17120L,
            speedKmh = 38.9
        ),
        WorldRankingEntry(
            id = "rank_2",
            nombre = "PILOTO DEMO",
            dorsal = 22L,
            modalidad = "MX",
            circuitoId = "metropolitano",
            circuitoNombre = "Metropolitano MX",
            bestLapMs = 17840L,
            speedKmh = 37.3
        ),
        WorldRankingEntry(
            id = "rank_3",
            nombre = "SUPERMOTO PRO",
            dorsal = 77L,
            modalidad = "SM",
            circuitoId = "metropolitano",
            circuitoNombre = "Metropolitano MX",
            bestLapMs = 15980L,
            speedKmh = 41.7
        )
    )
}

fun formatLapTime(ms: Long): String {
    if (ms <= 0L) return "--.--"
    val totalSeconds = ms / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val millis = (ms % 1000L) / 10L
    return if (minutes > 0L) {
        String.format("%d:%02d.%02d", minutes, seconds, millis)
    } else {
        String.format("%02d.%02d", seconds, millis)
    }
}

fun computeSpeedKmh(lapMs: Long, lengthMeters: Double): Double {
    if (lapMs <= 0L || lengthMeters <= 0.0) return 0.0
    val seconds = lapMs / 1000.0
    return (lengthMeters / seconds) * 3.6
}
