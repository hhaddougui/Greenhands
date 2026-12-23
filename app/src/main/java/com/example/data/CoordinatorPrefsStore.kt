package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.coordinatorDataStore by preferencesDataStore(name = "coordinator_prefs")

class CoordinatorPrefsStore(private val context: Context) {

    private val pinHashKey = stringPreferencesKey("coordinator_pin_hash")
    private val pinSaltKey = stringPreferencesKey("coordinator_pin_salt")

    val hasPinConfigured: Flow<Boolean> = context.coordinatorDataStore.data.map { prefs ->
        !prefs[pinHashKey].isNullOrBlank() && !prefs[pinSaltKey].isNullOrBlank()
    }

    suspend fun savePin(pin: String) {
        val saltBytes = ByteArray(16).apply { SecureRandom().nextBytes(this) }
        val saltB64 = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hashB64 = hashPin(pin, saltBytes)
        context.coordinatorDataStore.edit { prefs ->
            prefs[pinSaltKey] = saltB64
            prefs[pinHashKey] = hashB64
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.coordinatorDataStore.data.first()
        val storedHash = prefs[pinHashKey] ?: return false
        val storedSaltB64 = prefs[pinSaltKey] ?: return false
        val saltBytes = Base64.decode(storedSaltB64, Base64.NO_WRAP)
        val candidateHash = hashPin(pin, saltBytes)
        return MessageDigest.isEqual(
            storedHash.toByteArray(Charsets.UTF_8),
            candidateHash.toByteArray(Charsets.UTF_8)
        )
    }

    suspend fun clearPin() {
        context.coordinatorDataStore.edit { prefs ->
            prefs.remove(pinHashKey)
            prefs.remove(pinSaltKey)
        }
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        val hashed = digest.digest(pin.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(hashed, Base64.NO_WRAP)
    }
}
