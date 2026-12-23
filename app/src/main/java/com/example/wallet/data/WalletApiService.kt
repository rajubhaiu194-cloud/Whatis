package com.example.wallet.data

import com.example.wallet.model.CheckoutPayRequest
import com.example.wallet.model.CheckoutPayResponse
import com.example.wallet.model.TopUpIntentRequest
import com.example.wallet.model.TopUpIntentResponse
import com.example.wallet.model.WalletSummaryResponse
import com.example.wallet.model.WebhookConfirmRequest
import com.example.wallet.model.WebhookConfirmResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Retrofit contract matching the Node.js + Express + PostgreSQL backend routes.
 */
interface WalletApiService {
  @GET("api/wallet/summary")
  suspend fun getWalletSummary(@Query("userId") userId: String): WalletSummaryResponse

  @POST("api/wallet/topup-intent")
  suspend fun createTopUpIntent(@Body request: TopUpIntentRequest): TopUpIntentResponse

  @POST("api/webhooks/payments/{provider}")
  suspend fun confirmPaymentWebhook(
    @Path("provider") provider: String,
    @Body request: WebhookConfirmRequest,
  ): WebhookConfirmResponse

  @POST("api/checkout/pay")
  suspend fun checkoutPay(@Body request: CheckoutPayRequest): CheckoutPayResponse
}
