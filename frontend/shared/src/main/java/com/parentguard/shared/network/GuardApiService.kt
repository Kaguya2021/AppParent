package com.parentguard.shared.network

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

data class RegisterRequest(val email: String, val password: String, val fullName: String, val role: String)
data class LoginRequest(val email: String, val password: String)
data class AuthResponse(val token: String, val user: UserDto)
data class UserDto(val id: String, val email: String, val full_name: String, val role: String)
data class FcmRequest(val fcmToken: String)

data class CreateFamilyRequest(val name: String)
data class PairingCodeResponse(val id: String, val code: String, val expires_at: String)
data class PairRequest(val code: String, val deviceName: String = "SAPER Android")
data class PairResponse(val paired: Boolean, val familyId: String)

data class LocationPostRequest(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val gpsEnabled: Boolean,
    val internetConnected: Boolean
)

data class AppUsageItemDto(val packageName: String, val appName: String, val durationMinutes: Int)
data class AppUsagePostRequest(val usageDate: String, val apps: List<AppUsageItemDto>)

data class PermissionsPostRequest(
    val locationGranted: Boolean,
    val backgroundLocationGranted: Boolean,
    val notificationsGranted: Boolean,
    val usageAccessGranted: Boolean,
    val internetConnected: Boolean
)

data class EventPostRequest(
    val eventType: String,
    val title: String,
    val description: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val mediaUrl: String? = null
)

data class SafeZonePostRequest(
    val name: String,
    val zoneType: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Int
)

interface GuardApiService {
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("auth/fcm")
    suspend fun updateFcm(@Body body: FcmRequest): Map<String, Boolean>

    @POST("family")
    suspend fun createFamily(@Body body: CreateFamilyRequest): Map<String, Any>

    @POST("family/pairing-code")
    suspend fun generatePairingCode(): PairingCodeResponse

    @POST("family/pair")
    suspend fun pairChild(@Body body: PairRequest): PairResponse

    @POST("family/revoke/{userId}")
    suspend fun revokeDevice(@Path("userId") userId: String): Map<String, Any>

    @POST("telemetry/location")
    suspend fun postLocation(@Body body: LocationPostRequest): Map<String, Any>

    @POST("telemetry/usage")
    suspend fun postUsage(@Body body: AppUsagePostRequest): Map<String, Any>

    @POST("telemetry/permissions")
    suspend fun postPermissions(@Body body: PermissionsPostRequest): Map<String, Boolean>

    @POST("telemetry/event")
    suspend fun postEvent(@Body body: EventPostRequest): Map<String, Any>

    @GET("parent/location")
    suspend fun getLatestLocation(): Map<String, Any>

    @GET("parent/usage")
    suspend fun getUsage(): Map<String, Any>

    @GET("parent/events")
    suspend fun getEvents(): Map<String, Any>

    @GET("parent/zones")
    suspend fun getSafeZones(): Map<String, Any>

    @POST("parent/zones")
    suspend fun createSafeZone(@Body body: SafeZonePostRequest): Map<String, Any>
}

object ApiClient {
    fun create(sessionManager: SessionManager): GuardApiService {
        val authInterceptor = Interceptor { chain ->
            val reqBuilder = chain.request().newBuilder()
            sessionManager.token?.let { token ->
                reqBuilder.addHeader("Authorization", "Bearer $token")
            }
            chain.proceed(reqBuilder.build())
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(sessionManager.baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GuardApiService::class.java)
    }
}
