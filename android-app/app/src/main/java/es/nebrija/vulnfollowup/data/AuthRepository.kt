package es.nebrija.vulnfollowup.data

import es.nebrija.vulnfollowup.domain.*

/** Autenticación: no se persiste la contraseña. */
class AuthRepository(private val api: VulnApi, private val store: SessionStore) {
    suspend fun login(user: String, pass: String): Result<Session> = try {
        val r = api.login(DtoLogin(user.trim(), pass))
        val s = Session(r.token, r.user.username, r.user.name, runCatching { Role.valueOf(r.user.role) }.getOrDefault(Role.VIEWER))
        store.save(s); Result.success(s)
    } catch (e: java.io.IOException) { Result.failure(Exception("No se pudo conectar con el servicio. Revisa tu conexión.")) }
      catch (e: retrofit2.HttpException) { Result.failure(Exception(if (e.code() == 401) "Usuario o contraseña incorrectos." else "Error del servidor (${e.code()}).")) }
    suspend fun restore() = store.load()
    suspend fun logout() = store.clear()
}
