package es.nebrija.vulnfollowup.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import es.nebrija.vulnfollowup.domain.Role
import es.nebrija.vulnfollowup.domain.Session
import kotlinx.coroutines.flow.first

private val Context.store by preferencesDataStore("session")

/** Sesión en DataStore. Solo guarda el token de sesión del servidor; nunca la contraseña. */
class SessionStore(private val context: Context) {
    private val kToken = stringPreferencesKey("token"); private val kUser = stringPreferencesKey("user")
    private val kName = stringPreferencesKey("name"); private val kRole = stringPreferencesKey("role")

    suspend fun load(): Session? {
        val p = context.store.data.first()
        val t = p[kToken] ?: return null
        return Session(t, p[kUser] ?: "", p[kName] ?: "", runCatching { Role.valueOf(p[kRole] ?: "") }.getOrDefault(Role.VIEWER))
    }
    suspend fun save(s: Session) = context.store.edit { it[kToken] = s.token; it[kUser] = s.username; it[kName] = s.name; it[kRole] = s.role.name }
    suspend fun clear() = context.store.edit { it.clear() }
}
