package retrofit2
/** Sustituto mínimo para compilar VulnRepository en la JVM sin dependencias de Android/Retrofit. */
class HttpException(private val c: Int) : RuntimeException("HTTP $c") { fun code() = c }
