package com.example.wallet.model

import androidx.annotation.StringRes
import com.example.R
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class EnvironmentMode {
  SANDBOX,
  PRODUCTION,
}

data class BackendConfig(
  val mode: EnvironmentMode = EnvironmentMode.SANDBOX,
  val useRemoteApi: Boolean = false,
  val baseUrl: String = "https://wallet-api.example.com/",
  val userId: String = "usr_demo_001",
  // Held strictly in memory; never persisted or logged.
  val bearerToken: String = "",
)

enum class WalletProvider(
  val apiName: String,
  @StringRes val labelRes: Int,
  val bonusPercent: Double,
  val bonusDisplay: String,
) {
  JAZZCASH("JAZZCASH", R.string.provider_jazzcash, 0.02, "2%"),
  EASYPAISA("EASYPAISA", R.string.provider_easypaisa, 0.025, "2.5%"),
  PAYFAST("PAYFAST", R.string.provider_payfast, 0.03, "3%");

  fun calculateBonusPoints(amountPkr: Long): Long {
    if (amountPkr <= 0L) return 0L
    return kotlin.math.floor(amountPkr * bonusPercent).toLong()
  }

  companion object {
    fun fromApiName(raw: String): WalletProvider =
      entries.firstOrNull { it.apiName.equals(raw, ignoreCase = true) } ?: JAZZCASH
  }
}

enum class WalletStatus {
  ACTIVE,
  SUSPENDED,
}

enum class LedgerDirection {
  CREDIT,
  DEBIT,
}

enum class LedgerAsset {
  PKR,
  POINTS,
}

enum class TopUpIntentStatus {
  PENDING,
  CONFIRMED,
  FAILED,
}

enum class LedgerFilter(@StringRes val labelRes: Int) {
  ALL(R.string.ledger_filter_all),
  CREDIT(R.string.ledger_filter_credit),
  DEBIT(R.string.ledger_filter_debit),
  REFUND(R.string.ledger_filter_refund),
}

// --- API Contract DTOs matching Node.js + Express + PostgreSQL ---

@JsonClass(generateAdapter = true)
data class LedgerEntryDto(
  val id: String,
  @Json(name = "user_id") val userId: String,
  val type: String, // "CREDIT" or "DEBIT"
  val asset: String = "PKR", // "PKR" or "POINTS"
  val amount: Long,
  val reason: String,
  @Json(name = "reference_id") val referenceId: String,
  @Json(name = "created_at") val createdAtEpochMs: Long,
)

@JsonClass(generateAdapter = true)
data class TopUpIntentDto(
  @Json(name = "intent_id") val intentId: String,
  @Json(name = "user_id") val userId: String,
  val provider: String,
  @Json(name = "amount_pkr") val amountPkr: Long,
  @Json(name = "bonus_points") val bonusPoints: Long,
  val status: String, // "PENDING", "CONFIRMED", "FAILED"
  @Json(name = "provider_txn_id") val providerTxnId: String? = null,
  @Json(name = "checkout_url") val checkoutUrl: String? = null,
  @Json(name = "created_at") val createdAtEpochMs: Long,
  @Json(name = "confirmed_at") val confirmedAtEpochMs: Long? = null,
)

@JsonClass(generateAdapter = true)
data class WalletSummaryResponse(
  @Json(name = "user_id") val userId: String,
  val status: String = "ACTIVE",
  @Json(name = "balance_pkr") val balancePkr: Long,
  @Json(name = "points_balance") val pointsBalance: Long,
  @Json(name = "total_credits_pkr") val totalCreditsPkr: Long = 0L,
  @Json(name = "total_debits_pkr") val totalDebitsPkr: Long = 0L,
  val currency: String = "PKR",
  val environment: String = "SANDBOX",
  @Json(name = "ledger_entries") val ledgerEntries: List<LedgerEntryDto> = emptyList(),
  @Json(name = "pending_intents") val pendingIntents: List<TopUpIntentDto> = emptyList(),
  @Json(name = "synced_at") val syncedAtEpochMs: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
data class TopUpIntentRequest(
  @Json(name = "userId") val userId: String,
  val provider: String,
  val amountPkr: Long,
  val idempotencyKey: String,
)

@JsonClass(generateAdapter = true)
data class TopUpIntentResponse(
  val intent: TopUpIntentDto,
  val idempotentReplay: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class WebhookConfirmRequest(
  @Json(name = "intentId") val intentId: String,
  @Json(name = "providerTxnId") val providerTxnId: String,
  @Json(name = "userId") val userId: String,
  val amountPkr: Long,
  val status: String = "PAID",
)

@JsonClass(generateAdapter = true)
data class WebhookConfirmResponse(
  val ok: Boolean,
  val alreadyProcessed: Boolean,
  val message: String,
  val intent: TopUpIntentDto? = null,
  val creditedPkr: Long = 0L,
  val creditedPoints: Long = 0L,
)

@JsonClass(generateAdapter = true)
data class CheckoutPayRequest(
  val userId: String,
  val orderId: String,
  val description: String,
  val amountPkr: Long,
  val pointsToApply: Long,
  val simulateFailure: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class CheckoutPayResponse(
  val status: String, // "SETTLED", "REFUNDED"
  val orderId: String,
  val idempotentReplay: Boolean,
  val debitedPkr: Long,
  val debitedPoints: Long,
  val refunded: Boolean,
  val message: String,
  val referenceId: String,
  val refundReferenceId: String? = null,
)
