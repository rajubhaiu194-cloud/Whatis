package com.example.wallet.data

import android.content.Context
import com.example.wallet.model.BackendConfig
import com.example.wallet.model.CheckoutPayRequest
import com.example.wallet.model.CheckoutPayResponse
import com.example.wallet.model.EnvironmentMode
import com.example.wallet.model.TopUpIntentRequest
import com.example.wallet.model.TopUpIntentResponse
import com.example.wallet.model.WalletSummaryResponse
import com.example.wallet.model.WebhookConfirmRequest
import com.example.wallet.model.WebhookConfirmResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class WalletRepository(context: Context) {

  private val sandboxEngine = SandboxLedgerEngine(WalletDatabase.getInstance(context))
  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

  @Volatile private var cachedBaseUrl: String? = null
  @Volatile private var cachedToken: String? = null
  @Volatile private var cachedService: WalletApiService? = null

  private fun getApiService(config: BackendConfig): WalletApiService {
    val normalized = normalizeBaseUrl(config.baseUrl, config.mode)
      ?: throw IllegalArgumentException("Invalid API Base URL. Use https:// in Production.")

    val token = config.bearerToken.trim()
    val existing = cachedService
    if (existing != null && cachedBaseUrl == normalized && cachedToken == token) {
      return existing
    }

    val authInterceptor = Interceptor { chain ->
      val reqBuilder =
        chain.request().newBuilder().header("Accept", "application/json")
      if (token.isNotEmpty()) {
        reqBuilder.header("Authorization", "Bearer $token")
      }
      chain.proceed(reqBuilder.build())
    }

    val client =
      OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(authInterceptor)
        .build()

    val service =
      Retrofit.Builder()
        .baseUrl(normalized)
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(WalletApiService::class.java)

    cachedBaseUrl = normalized
    cachedToken = token
    cachedService = service
    return service
  }

  suspend fun fetchSummary(config: BackendConfig): WalletSummaryResponse =
    if (config.useRemoteApi) {
      getApiService(config).getWalletSummary(config.userId)
    } else {
      sandboxEngine.getSummary(config.userId)
    }

  suspend fun createTopUpIntent(
    config: BackendConfig,
    request: TopUpIntentRequest,
  ): TopUpIntentResponse =
    if (config.useRemoteApi) {
      getApiService(config).createTopUpIntent(request)
    } else {
      sandboxEngine.createTopUpIntent(request)
    }

  suspend fun confirmPaymentWebhook(
    config: BackendConfig,
    provider: String,
    request: WebhookConfirmRequest,
  ): WebhookConfirmResponse =
    if (config.useRemoteApi) {
      getApiService(config).confirmPaymentWebhook(provider.lowercase(), request)
    } else {
      sandboxEngine.confirmPaymentWebhook(provider, request)
    }

  suspend fun checkoutPay(
    config: BackendConfig,
    request: CheckoutPayRequest,
  ): CheckoutPayResponse =
    if (config.useRemoteApi) {
      getApiService(config).checkoutPay(request)
    } else {
      sandboxEngine.checkoutPay(request)
    }

  suspend fun resetSandbox(userId: String) {
    sandboxEngine.resetUser(userId)
  }

  companion object {
    private val ID_PATTERN = Regex("^[A-Za-z0-9_-]{3,48}$")

    fun isValidIdentifier(value: String): Boolean = ID_PATTERN.matches(value.trim())

    fun normalizeBaseUrl(raw: String, mode: EnvironmentMode): String? {
      val trimmed = raw.trim()
      if (trimmed.isEmpty()) return null
      val withTrailingSlash = if (trimmed.endsWith("/")) trimmed else "$trimmed/"
      val parsed = withTrailingSlash.toHttpUrlOrNull() ?: return null
      val host = parsed.host.lowercase()
      val isLocalDevHost = host == "localhost" || host == "10.0.2.2" || host == "127.0.0.1"
      val schemeAllowed =
        when {
          parsed.scheme == "https" -> true
          parsed.scheme == "http" && mode == EnvironmentMode.SANDBOX && isLocalDevHost -> true
          else -> false
        }
      return if (schemeAllowed) parsed.toString() else null
    }
  }
}
