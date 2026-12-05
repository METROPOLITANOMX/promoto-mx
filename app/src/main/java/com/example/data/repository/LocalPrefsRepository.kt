package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mxV2DataStore by preferencesDataStore(name = "mx_v2_prefs")

class LocalPrefsRepository(private val context: Context) {
    private object Keys {
        val TOUR_COMPLETED = booleanPreferencesKey("mx_v2_tour_completed")
        val SELECTED_BIKE_ID = stringPreferencesKey("mx_v2_selected_bike_id")
        val CUSTOM_BIKE_PHOTO_URI = stringPreferencesKey("mx_v2_custom_bike_photo_uri")
        val ACTIVE_CIRCUIT_ID = stringPreferencesKey("mx_v2_active_circuit_id")
        val ZONA_TOP = stringPreferencesKey("mx_v2_zona_top")
        val ZONA_BOTTOM = stringPreferencesKey("mx_v2_zona_bottom")
        val ZONA_LEFT = stringPreferencesKey("mx_v2_zona_left")
        val ZONA_RIGHT = stringPreferencesKey("mx_v2_zona_right")
    }

    val tourCompleted: Flow<Boolean> = context.mxV2DataStore.data.map { prefs ->
        prefs[Keys.TOUR_COMPLETED] ?: false
    }

    val selectedBikeId: Flow<String> = context.mxV2DataStore.data.map { prefs ->
        prefs[Keys.SELECTED_BIKE_ID] ?: "suzuki_rmz_450"
    }

    val customPhotoUri: Flow<String> = context.mxV2DataStore.data.map { prefs ->
        prefs[Keys.CUSTOM_BIKE_PHOTO_URI] ?: ""
    }

    val activeCircuitId: Flow<String> = context.mxV2DataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_CIRCUIT_ID] ?: "metropolitano"
    }

    suspend fun setTourCompleted(completed: Boolean) {
        context.mxV2DataStore.edit { it[Keys.TOUR_COMPLETED] = completed }
    }

    suspend fun setSelectedBikeId(bikeId: String) {
        context.mxV2DataStore.edit { it[Keys.SELECTED_BIKE_ID] = bikeId }
    }

    suspend fun setCustomPhotoUri(uri: String) {
        context.mxV2DataStore.edit { it[Keys.CUSTOM_BIKE_PHOTO_URI] = uri }
    }

    suspend fun setActiveCircuitId(circuitId: String) {
        context.mxV2DataStore.edit { it[Keys.ACTIVE_CIRCUIT_ID] = circuitId }
    }

    suspend fun saveZonaPista(top: Long, bottom: Long, left: Long, right: Long) {
        context.mxV2DataStore.edit {
            it[Keys.ZONA_TOP] = top.toString()
            it[Keys.ZONA_BOTTOM] = bottom.toString()
            it[Keys.ZONA_LEFT] = left.toString()
            it[Keys.ZONA_RIGHT] = right.toString()
        }
    }
}
