package es.nebrija.vulnfollowup.data

import es.nebrija.vulnfollowup.BuildConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/** Contrato HTTP común con el cliente web (apartado 8 del enunciado). */
interface VulnApi {
    @POST("api/auth/login") suspend fun login(@Body body: DtoLogin): DtoSession
    @GET("api/assets") suspend fun assets(): List<DtoAsset>
    @GET("api/vulnerabilities") suspend fun vulnerabilities(
        @Query("severity") severity: String?, @Query("status") status: String?, @Query("assetId") assetId: Long?,
        @Query("owner") owner: String?, @Query("minScore") minScore: Double?, @Query("maxScore") maxScore: Double?,
        @Query("page") page: Int, @Query("size") size: Int,
    ): DtoPage
    @GET("api/vulnerabilities/{id}") suspend fun vulnerability(@Path("id") id: Long): DtoVuln
    @PATCH("api/vulnerabilities/{id}/status") suspend fun changeStatus(@Path("id") id: Long, @Body body: DtoStatusChange): DtoVuln
}

/** Contador de peticiones de red reales: base de la medición de sostenibilidad. */
class RequestCounter { @Volatile var count = 0; fun reset() { count = 0 } }

object Network {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    fun create(tokenProvider: () -> String?, counter: RequestCounter): VulnApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(Interceptor { chain ->
                counter.count++
                val b = chain.request().newBuilder().header("Accept", "application/json").header("Accept-Encoding", "gzip")
                tokenProvider()?.let { b.header("Authorization", "Bearer $it") }   // el token nunca se escribe en logs
                chain.proceed(b.build())
            }).build()
        return Retrofit.Builder().baseUrl(BuildConfig.BACKEND_URL).client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType())).build().create(VulnApi::class.java)
    }
}
