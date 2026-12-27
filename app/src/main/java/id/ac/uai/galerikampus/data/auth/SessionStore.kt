package id.ac.uai.galerikampus.data.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONObject

/** Tempat menyimpan session agar tetap masuk setelah aplikasi ditutup (cold launch). */
interface SessionStore {
    suspend fun load(): Session?
    suspend fun save(session: Session)
    suspend fun clear()
}

private val Context.secureSessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "secure_session")

/**
 * Session disimpan di DataStore dalam bentuk TERENKRIPSI (AES-GCM, kunci di Android Keystore).
 * File DataStore tidak pernah berisi token dalam bentuk teks biasa.
 */
class EncryptedSessionStore(
    private val context: Context,
    private val cipher: KeystoreCipher = KeystoreCipher(),
) : SessionStore {

    override suspend fun load(): Session? {
        val encrypted = context.secureSessionDataStore.data.first()[KEY_SESSION] ?: return null
        val json = cipher.decrypt(encrypted) ?: return null // kunci hilang/data rusak -> anggap tidak ada session
        return runCatching {
            val obj = JSONObject(json)
            Session(
                userName = obj.getString("userName"),
                accessToken = obj.getString("accessToken"),
                refreshToken = obj.getString("refreshToken"),
            )
        }.getOrNull()
    }

    override suspend fun save(session: Session) {
        val json = JSONObject()
            .put("userName", session.userName)
            .put("accessToken", session.accessToken)
            .put("refreshToken", session.refreshToken)
            .toString()
        val encrypted = cipher.encrypt(json)
        context.secureSessionDataStore.edit { prefs -> prefs[KEY_SESSION] = encrypted }
    }

    override suspend fun clear() {
        context.secureSessionDataStore.edit { prefs -> prefs.remove(KEY_SESSION) }
    }

    private companion object {
        val KEY_SESSION = stringPreferencesKey("session_encrypted")
    }
}
