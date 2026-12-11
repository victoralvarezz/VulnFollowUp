package es.nebrija.vulnfollowup

import android.app.Application
import androidx.room.Room
import es.nebrija.vulnfollowup.data.*
import es.nebrija.vulnfollowup.domain.Session

/** Contenedor de dependencias manual (sin Hilt para mantener el esqueleto pequeño y legible). */
class AppContainer(app: Application) {
    @Volatile var session: Session? = null
    val counter = RequestCounter()
    private val db = Room.databaseBuilder(app, AppDb::class.java, "vulnfollowup.db").build()
    val api = Network.create({ session?.token }, counter)
    val sessionStore = SessionStore(app)
    val auth = AuthRepository(api, sessionStore)
    val vulns = VulnRepository(RetrofitRemote(api), RoomLocal(db.dao()))
}

class VulnApp : Application() {
    lateinit var container: AppContainer
    override fun onCreate() { super.onCreate(); container = AppContainer(this) }
}
