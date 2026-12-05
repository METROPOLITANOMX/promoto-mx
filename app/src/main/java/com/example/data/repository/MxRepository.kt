package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.BetaReport
import com.example.data.model.CustomCircuit
import com.example.data.model.GarageBike
import com.example.data.model.GlobalConfig
import com.example.data.model.JefaDailyQuota
import com.example.data.model.LapSession
import com.example.data.model.LipoBattery
import com.example.data.model.OpticalCapture
import com.example.data.model.PilotProfile
import com.example.data.model.RaceRoom
import com.example.data.model.RoomPilotState
import com.example.data.model.SetupSheet
import com.example.data.model.WorldRankingEntry
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MxRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para sincronizar en mx_v2.")

    fun currentUserIdOrNull(): String? = auth.currentUser?.uid
    fun currentUserEmail(): String? = auth.currentUser?.email

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "default_id" }

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // --- Pilot Profile ---
    fun observeProfile(userId: String): Flow<PilotProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "mx_v2_users/$userId"
        emitAll(
            db.collection("mx_v2_users").document(userId)
                .snapshots()
                .map { it.toObject(PilotProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveProfile(profile: PilotProfile): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "mx_v2_users/$uid"
        return try {
            val docRef = db.collection("mx_v2_users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "nombre" to profile.nombre.trim().take(40).ifBlank { "PILOTO" },
                    "dorsal" to profile.dorsal.coerceIn(0L, 999L),
                    "colorHex" to profile.colorHex.take(16),
                    "secondaryColorHex" to profile.secondaryColorHex.take(16),
                    "modalidad" to profile.modalidad.takeIf { it in listOf("MX", "SM", "RALLY") }.orEmpty().ifBlank { "MX" },
                    "circuitoId" to sanitizeId(profile.circuitoId),
                    "tourCompleted" to profile.tourCompleted,
                    "role" to "PILOT",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "nombre" to profile.nombre.trim().take(40).ifBlank { "PILOTO" },
                        "dorsal" to profile.dorsal.coerceIn(0L, 999L),
                        "colorHex" to profile.colorHex.take(16),
                        "secondaryColorHex" to profile.secondaryColorHex.take(16),
                        "modalidad" to profile.modalidad.takeIf { it in listOf("MX", "SM", "RALLY") }.orEmpty().ifBlank { "MX" },
                        "circuitoId" to sanitizeId(profile.circuitoId),
                        "tourCompleted" to profile.tourCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Garage Bikes ---
    fun observeBikes(userId: String): Flow<List<GarageBike>> = flow {
        val uid = requireUserId()
        val path = "mx_v2_users/$userId/bikes"
        emitAll(
            db.collection("mx_v2_users").document(userId).collection("bikes")
                .snapshots()
                .map { it.toObjects(GarageBike::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun upsertBike(bike: GarageBike): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = sanitizeId(bike.id.ifBlank { bike.brandModel })
        val path = "mx_v2_users/$uid/bikes/$docId"
        return try {
            val ref = db.collection("mx_v2_users").document(uid).collection("bikes").document(docId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "brandModel" to bike.brandModel.take(64),
                        "modalidad" to bike.modalidad.takeIf { it in listOf("MX", "SM", "RALLY") }.orEmpty().ifBlank { "MX" },
                        "totalLaps" to bike.totalLaps.coerceAtLeast(0L),
                        "maintenanceIntervalLaps" to bike.maintenanceIntervalLaps.coerceIn(1L, 10000L),
                        "lastMaintenanceLap" to bike.lastMaintenanceLap.coerceAtLeast(0L),
                        "photoUri" to bike.photoUri.take(500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "brandModel" to bike.brandModel.take(64),
                        "modalidad" to bike.modalidad.takeIf { it in listOf("MX", "SM", "RALLY") }.orEmpty().ifBlank { "MX" },
                        "totalLaps" to bike.totalLaps.coerceAtLeast(0L),
                        "maintenanceIntervalLaps" to bike.maintenanceIntervalLaps.coerceIn(1L, 10000L),
                        "lastMaintenanceLap" to bike.lastMaintenanceLap.coerceAtLeast(0L),
                        "photoUri" to bike.photoUri.take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Setups ---
    fun observeSetups(userId: String): Flow<List<SetupSheet>> = flow {
        val uid = requireUserId()
        val path = "mx_v2_users/$userId/setups"
        emitAll(
            db.collection("mx_v2_users").document(userId).collection("setups")
                .snapshots()
                .map { it.toObjects(SetupSheet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveSetup(setup: SetupSheet): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = sanitizeId(setup.id.ifBlank { "setup_${System.currentTimeMillis()}" })
        val path = "mx_v2_users/$uid/setups/$docId"
        return try {
            val ref = db.collection("mx_v2_users").document(uid).collection("setups").document(docId)
            val snap = ref.get().await()
            val commonFields = mapOf(
                "bikeId" to sanitizeId(setup.bikeId),
                "name" to setup.name.take(64).ifBlank { "Setup" },
                "circuitoId" to sanitizeId(setup.circuitoId),
                "clima" to setup.clima.take(40).ifBlank { "Seco" },
                "modalidad" to setup.modalidad.takeIf { it in listOf("MX", "SM", "RALLY") }.orEmpty().ifBlank { "MX" },
                "forkOil" to setup.forkOil.take(40),
                "forkSpring" to setup.forkSpring.take(40),
                "shockOil" to setup.shockOil.take(40),
                "shockSpring" to setup.shockSpring.take(40),
                "gyroSetting" to setup.gyroSetting.take(40),
                "rideHeightMm" to setup.rideHeightMm.coerceIn(0.0, 200.0),
                "leanBarsMm" to setup.leanBarsMm.coerceIn(0.0, 100.0),
                "gearing" to setup.gearing.take(40),
                "tires" to setup.tires.take(64),
                "diffFront" to setup.diffFront.take(40),
                "diffCenter" to setup.diffCenter.take(40),
                "diffRear" to setup.diffRear.take(40),
                "camber" to setup.camber.take(40),
                "toe" to setup.toe.take(40),
                "bestLapMs" to setup.bestLapMs.coerceIn(0L, 3600000L),
                "cleanLapsCount" to setup.cleanLapsCount.coerceIn(0L, 10000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                ref.set(commonFields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                ref.update(commonFields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- LiPo Batteries ---
    fun observeLipos(userId: String): Flow<List<LipoBattery>> = flow {
        val uid = requireUserId()
        val path = "mx_v2_users/$userId/lipos"
        emitAll(
            db.collection("mx_v2_users").document(userId).collection("lipos")
                .snapshots()
                .map { it.toObjects(LipoBattery::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveLipo(lipo: LipoBattery): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = sanitizeId(lipo.id.ifBlank { "lipo_${System.currentTimeMillis()}" })
        val path = "mx_v2_users/$uid/lipos/$docId"
        return try {
            val ref = db.collection("mx_v2_users").document(uid).collection("lipos").document(docId)
            val snap = ref.get().await()
            val fields = mapOf(
                "label" to lipo.label.take(48).ifBlank { "LiPo" },
                "capacityMah" to lipo.capacityMah.coerceIn(500L, 25000L),
                "cells" to lipo.cells.coerceIn(1L, 8L),
                "cycles" to lipo.cycles.coerceIn(0L, 10000L),
                "dropOffLap" to lipo.dropOffLap.coerceIn(0L, 500L),
                "notes" to lipo.notes.take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                ref.set(fields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                ref.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Sessions ---
    fun observeSessions(userId: String): Flow<List<LapSession>> = flow {
        val uid = requireUserId()
        val path = "mx_v2_users/$userId/sessions"
        emitAll(
            db.collection("mx_v2_users").document(userId).collection("sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(LapSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveSession(session: LapSession): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = sanitizeId(session.id.ifBlank { "sess_${System.currentTimeMillis()}" })
        val path = "mx_v2_users/$uid/sessions/$docId"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "circuitoId" to sanitizeId(session.circuitoId),
                "circuitoNombre" to session.circuitoNombre.take(64).ifBlank { "Metropolitano MX" },
                "cuerdaMetros" to session.cuerdaMetros.coerceIn(0.0, 10000.0),
                "mode" to session.mode.take(32).ifBlank { "libre" },
                "modalidad" to session.modalidad.takeIf { it in listOf("MX", "SM", "RALLY") }.orEmpty().ifBlank { "MX" },
                "bestLapMs" to session.bestLapMs.coerceIn(0L, 3600000L),
                "top5AvgMs" to session.top5AvgMs.coerceIn(0L, 3600000L),
                "consistencyPct" to session.consistencyPct.coerceIn(0.0, 100.0),
                "crashesCount" to session.crashesCount.coerceIn(0L, 1000L),
                "lapTimesMs" to session.lapTimesMs.take(200),
                "lapOutOfTime" to session.lapOutOfTime.take(200),
                "crashSectorsPct" to session.crashSectorsPct.take(50),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("mx_v2_users").document(uid).collection("sessions").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Custom Circuits ---
    fun observeCircuits(userId: String): Flow<List<CustomCircuit>> = flow {
        val uid = requireUserId()
        val path = "mx_v2_users/$userId/circuits"
        emitAll(
            db.collection("mx_v2_users").document(userId).collection("circuits")
                .snapshots()
                .map { it.toObjects(CustomCircuit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveCustomCircuit(circuit: CustomCircuit): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = sanitizeId(circuit.id.ifBlank { circuit.nombre })
        val path = "mx_v2_users/$uid/circuits/$docId"
        return try {
            val ref = db.collection("mx_v2_users").document(uid).collection("circuits").document(docId)
            val snap = ref.get().await()
            val fields = mapOf(
                "nombre" to circuit.nombre.take(64).ifBlank { "Circuito" },
                "cuerdaMetros" to circuit.cuerdaMetros.coerceIn(0.0, 10000.0),
                "perfilTrazado" to circuit.perfilTrazado.take(400).ifBlank { "0-100% Circuito completo" },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                ref.set(fields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                ref.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Live Race Room (/mx_v2_salas/{circuitoId}) ---
    fun observeRaceRoom(circuitoId: String): Flow<RaceRoom?> = flow {
        val uid = requireUserId()
        val safeId = sanitizeId(circuitoId)
        val path = "mx_v2_salas/$safeId"
        emitAll(
            db.collection("mx_v2_salas").document(safeId)
                .snapshots()
                .map { it.toObject(RaceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeRoomPilots(circuitoId: String): Flow<List<RoomPilotState>> = flow {
        val uid = requireUserId()
        val safeId = sanitizeId(circuitoId)
        val path = "mx_v2_salas/$safeId/pilotos"
        emitAll(
            db.collection("mx_v2_salas").document(safeId).collection("pilotos")
                .whereEqualTo("roomPublic", true)
                .snapshots()
                .map { it.toObjects(RoomPilotState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRoomCaptures(circuitoId: String): Flow<List<OpticalCapture>> = flow {
        val uid = requireUserId()
        val safeId = sanitizeId(circuitoId)
        val path = "mx_v2_salas/$safeId/capturas"
        emitAll(
            db.collection("mx_v2_salas").document(safeId).collection("capturas")
                .whereEqualTo("roomPublic", true)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { it.toObjects(OpticalCapture::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureOrUpdateRoom(circuitoId: String, updateMap: Map<String, Any>): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val safeId = sanitizeId(circuitoId)
        val path = "mx_v2_salas/$safeId"
        return try {
            val ref = db.collection("mx_v2_salas").document(safeId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val base = mutableMapOf<String, Any>(
                    "directorUid" to uid,
                    "roomPublic" to true,
                    "nombre" to "Metropolitano MX",
                    "cuerdaMetros" to 185.0,
                    "perfilTrazado" to "0-25% Curva 1 | 25-55% Dubbies | 55-85% Zona técnica | 85-100% Horquilla meta",
                    "estado" to "entrenamiento",
                    "modo" to "libre",
                    "duracionSegundos" to 0L,
                    "bandera" to "verde",
                    "raceStartEpochMs" to 0L,
                    "holeshotPilotoId" to "",
                    "holeshotNombre" to "",
                    "zonaTop" to 15L,
                    "zonaBottom" to 85L,
                    "zonaLeft" to 10L,
                    "zonaRight" to 90L,
                    "ant1Online" to false,
                    "ant1Command" to "",
                    "ant2Online" to false,
                    "ant2Command" to "",
                    "radarOnline" to false,
                    "radarDistanceM" to 10.0,
                    "radarMaxKmh" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                base.putAll(updateMap)
                ref.set(base).await()
            } else {
                val existingDirector = snap.getString("directorUid").orEmpty()
                val fullUpdate = updateMap.toMutableMap()
                fullUpdate["updatedAt"] = FieldValue.serverTimestamp()
                if (existingDirector == uid || existingDirector.isBlank()) {
                    ref.update(fullUpdate).await()
                } else {
                    val allowedPublicKeys = setOf(
                        "holeshotPilotoId", "holeshotNombre",
                        "ant1Online", "ant1Command", "ant2Online", "ant2Command",
                        "radarOnline", "radarMaxKmh", "updatedAt"
                    )
                    val filtered = fullUpdate.filterKeys { it in allowedPublicKeys }
                    if (filtered.size > 1) {
                        ref.update(filtered).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDirectorRole(circuitoId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val safeId = sanitizeId(circuitoId)
        val path = "mx_v2_salas/$safeId"
        return try {
            val ref = db.collection("mx_v2_salas").document(safeId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ensureOrUpdateRoom(safeId, mapOf("directorUid" to uid))
            } else if (snap.getString("directorUid") == uid) {
                Result.success(Unit)
            } else {
                // Only existing director or admin can reassign directorUid per security rules
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncPilotInRoom(circuitoId: String, state: RoomPilotState): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val safeId = sanitizeId(circuitoId)
        val path = "mx_v2_salas/$safeId/pilotos/$uid"
        return try {
            val ref = db.collection("mx_v2_salas").document(safeId).collection("pilotos").document(uid)
            val snap = ref.get().await()
            val fields = mapOf(
                "nombre" to state.nombre.take(40).ifBlank { "PILOTO" },
                "dorsal" to state.dorsal.coerceIn(0L, 999L),
                "colorHex" to state.colorHex.take(16),
                "secondaryColorHex" to state.secondaryColorHex.take(16),
                "modalidad" to state.modalidad.takeIf { it in listOf("MX", "SM", "RALLY") }.orEmpty().ifBlank { "MX" },
                "lapsCount" to state.lapsCount.coerceIn(0L, 1000L),
                "bestLapMs" to state.bestLapMs.coerceIn(0L, 3600000L),
                "lastLapMs" to state.lastLapMs.coerceIn(0L, 3600000L),
                "totalTimeMs" to state.totalTimeMs.coerceAtLeast(0L),
                "crashes" to state.crashes.coerceIn(0L, 1000L),
                "lives" to state.lives.coerceIn(0L, 99L),
                "streak" to state.streak.coerceIn(0L, 1000L),
                "pitBoardMsg" to state.pitBoardMsg.take(64),
                "firstCrossEpochMs" to state.firstCrossEpochMs.coerceAtLeast(0L),
                "lastCrossEpochMs" to state.lastCrossEpochMs.coerceAtLeast(0L),
                "outOfTimeLaps" to state.outOfTimeLaps.coerceIn(0L, 1000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                ref.set(
                    fields + mapOf(
                        "userId" to uid,
                        "roomPublic" to true,
                        "radioLocked" to state.radioLocked,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun directorUpdatePilot(
        circuitoId: String,
        targetPilotoUid: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val safeRoom = sanitizeId(circuitoId)
        val safePilot = sanitizeId(targetPilotoUid)
        val path = "mx_v2_salas/$safeRoom/pilotos/$safePilot"
        return try {
            val payload = updates.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("mx_v2_salas").document(safeRoom)
                .collection("pilotos").document(safePilot)
                .update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOpticalCapture(circuitoId: String, capture: OpticalCapture): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val safeRoom = sanitizeId(circuitoId)
        val capId = sanitizeId(capture.id.ifBlank { "cap_${System.currentTimeMillis()}" })
        val path = "mx_v2_salas/$safeRoom/capturas/$capId"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "roomPublic" to true,
                "sourceAntenna" to capture.sourceAntenna.takeIf { it in listOf("ant_1", "ant_2", "radar") }.orEmpty().ifBlank { "ant_1" },
                "detectedDorsal" to capture.detectedDorsal.coerceIn(0L, 999L),
                "assignedPilotoId" to capture.assignedPilotoId.take(128),
                "assignedNombre" to capture.assignedNombre.take(40),
                "colorMatchPct" to capture.colorMatchPct.coerceIn(0L, 100L),
                "lapTimeMs" to capture.lapTimeMs.coerceIn(0L, 3600000L),
                "speedKmh" to capture.speedKmh.coerceIn(0.0, 500.0),
                "isHoleshot" to capture.isHoleshot,
                "outOfTime" to capture.outOfTime,
                "thumbnailBase64" to capture.thumbnailBase64.take(119000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("mx_v2_salas").document(safeRoom).collection("capturas").document(capId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun assignCapturePilot(
        circuitoId: String,
        captureId: String,
        pilotoId: String,
        nombre: String,
        dorsal: Long
    ): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val safeRoom = sanitizeId(circuitoId)
        val safeCap = sanitizeId(captureId)
        val path = "mx_v2_salas/$safeRoom/capturas/$safeCap"
        return try {
            db.collection("mx_v2_salas").document(safeRoom)
                .collection("capturas").document(safeCap)
                .update(
                    mapOf(
                        "assignedPilotoId" to pilotoId.take(128),
                        "assignedNombre" to nombre.take(40),
                        "detectedDorsal" to dorsal.coerceIn(0L, 999L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- World Ranking ---
    fun observeWorldRankings(): Flow<List<WorldRankingEntry>> = flow {
        val uid = requireUserId()
        val path = "mx_v2_ranking_mundial"
        emitAll(
            db.collection("mx_v2_ranking_mundial")
                .whereEqualTo("publicEntry", true)
                .orderBy("bestLapMs", Query.Direction.ASCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(WorldRankingEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun publishWorldRecord(entry: WorldRankingEntry): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = sanitizeId("${uid}_${entry.circuitoId}_${entry.modalidad}")
        val path = "mx_v2_ranking_mundial/$docId"
        return try {
            val ref = db.collection("mx_v2_ranking_mundial").document(docId)
            val snap = ref.get().await()
            val clampedLap = entry.bestLapMs.coerceIn(1000L, 3600000L)
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "publicEntry" to true,
                        "nombre" to entry.nombre.take(40).ifBlank { "PILOTO" },
                        "dorsal" to entry.dorsal.coerceIn(0L, 999L),
                        "modalidad" to entry.modalidad.takeIf { it in listOf("MX", "SM", "RALLY") }.orEmpty().ifBlank { "MX" },
                        "circuitoId" to sanitizeId(entry.circuitoId),
                        "circuitoNombre" to entry.circuitoNombre.take(64).ifBlank { "Metropolitano MX" },
                        "bestLapMs" to clampedLap,
                        "speedKmh" to entry.speedKmh.coerceIn(0.0, 500.0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val existingBest = snap.getLong("bestLapMs") ?: Long.MAX_VALUE
                if (clampedLap < existingBest) {
                    ref.update(
                        mapOf(
                            "nombre" to entry.nombre.take(40).ifBlank { "PILOTO" },
                            "dorsal" to entry.dorsal.coerceIn(0L, 999L),
                            "bestLapMs" to clampedLap,
                            "speedKmh" to entry.speedKmh.coerceIn(0.0, 500.0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Jefa Shared Daily Quota ---
    fun observeTodayQuota(): Flow<JefaDailyQuota?> = flow {
        val uid = requireUserId()
        val key = todayDateKey()
        val path = "mx_v2_jefa_quota/$key"
        emitAll(
            db.collection("mx_v2_jefa_quota").document(key)
                .snapshots()
                .map { it.toObject(JefaDailyQuota::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun consumeJefaQuota(defaultLimit: Long = 15L): Result<JefaDailyQuota> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val key = todayDateKey()
        val path = "mx_v2_jefa_quota/$key"
        return try {
            val ref = db.collection("mx_v2_jefa_quota").document(key)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to key,
                        "usedCount" to 1L,
                        "dailyLimit" to defaultLimit.coerceIn(1L, 500L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(JefaDailyQuota(id = key, userId = uid, dateKey = key, usedCount = 1L, dailyLimit = defaultLimit))
            } else {
                val used = snap.getLong("usedCount") ?: 0L
                val limit = snap.getLong("dailyLimit") ?: defaultLimit
                if (used >= limit) {
                    Result.failure(IllegalStateException("Cuota diaria de la Jefa de Equipo agotada ($used/$limit)."))
                } else {
                    val next = used + 1L
                    ref.update(
                        mapOf(
                            "userId" to uid,
                            "usedCount" to next,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    Result.success(JefaDailyQuota(id = key, userId = uid, dateKey = key, usedCount = next, dailyLimit = limit))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Beta Reports ---
    fun observeBetaReports(userId: String, isAdminUser: Boolean): Flow<List<BetaReport>> = flow {
        val uid = requireUserId()
        val path = "mx_v2_buzon_beta"
        val query = if (isAdminUser) {
            db.collection("mx_v2_buzon_beta").orderBy("createdAt", Query.Direction.DESCENDING).limit(50)
        } else {
            db.collection("mx_v2_buzon_beta").whereEqualTo("userId", userId).orderBy("createdAt", Query.Direction.DESCENDING).limit(20)
        }
        emitAll(
            query.snapshots()
                .map { it.toObjects(BetaReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun submitBetaReport(nombre: String, vistaActiva: String, mensaje: String, deviceInfo: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = "rep_${System.currentTimeMillis()}"
        val path = "mx_v2_buzon_beta/$docId"
        return try {
            db.collection("mx_v2_buzon_beta").document(docId).set(
                mapOf(
                    "userId" to uid,
                    "nombre" to nombre.take(40).ifBlank { "PILOTO" },
                    "vistaActiva" to vistaActiva.take(64).ifBlank { "GENERAL" },
                    "mensaje" to mensaje.trim().take(500),
                    "deviceInfo" to deviceInfo.take(200),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Global Config ---
    fun observeGlobalConfig(): Flow<GlobalConfig?> = flow {
        val uid = requireUserId()
        val path = "mx_v2_config/global"
        emitAll(
            db.collection("mx_v2_config").document("global")
                .snapshots()
                .map { it.toObject(GlobalConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveGlobalConfig(config: GlobalConfig): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "mx_v2_config/global"
        return try {
            val ref = db.collection("mx_v2_config").document("global")
            val snap = ref.get().await()
            val fields = mapOf(
                "jefaLimiteDiario" to config.jefaLimiteDiario.coerceIn(1L, 500L),
                "officialCircuitName" to config.officialCircuitName.take(64).ifBlank { "Metropolitano MX" },
                "officialCircuitLengthM" to config.officialCircuitLengthM.coerceIn(0.0, 10000.0),
                "officialCircuitProfile" to config.officialCircuitProfile.take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                ref.set(fields + mapOf("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                ref.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun unwrapAndLog(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
