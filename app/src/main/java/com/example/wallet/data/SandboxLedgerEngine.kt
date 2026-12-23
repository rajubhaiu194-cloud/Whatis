package com.example.wallet.data

import androidx.room.withTransaction
import com.example.wallet.model.CheckoutPayRequest
import com.example.wallet.model.CheckoutPayResponse
import com.example.wallet.model.LedgerEntryDto
import com.example.wallet.model.TopUpIntentDto
import com.example.wallet.model.TopUpIntentRequest
import com.example.wallet.model.TopUpIntentResponse
import com.example.wallet.model.WalletProvider
import com.example.wallet.model.WalletSummaryResponse
import com.example.wallet.model.WebhookConfirmRequest
import com.example.wallet.model.WebhookConfirmResponse
import java.util.UUID

/**
 * Atomic local sandbox engine mirroring the exact Node.js + Express + PostgreSQL rules:
 * - Balances are always derived via SUM(CREDIT) - SUM(DEBIT) from append-only ledger_entries.
 * - Top-up webhooks are strictly idempotent by reference_id = TOPUP:{intentId}.
 * - Checkout payments are strictly idempotent by orderId.
 * - Failed checkouts automatically append a compensating REFUND CREDIT entry.
 */
class SandboxLedgerEngine(private val database: WalletDatabase) {

  private val dao = database.walletDao()

  suspend fun getSummary(userId: String): WalletSummaryResponse {
    val balancePkr = dao.computeBalance(userId, "PKR")
    val pointsBalance = dao.computeBalance(userId, "POINTS")
    val totalCredits = dao.sumPkrByType(userId, "CREDIT")
    val totalDebits = dao.sumPkrByType(userId, "DEBIT")
    val ledger = dao.getLedgerEntries(userId).map { it.toDto() }
    val intents = dao.getIntents(userId).map { it.toDto() }

    return WalletSummaryResponse(
      userId = userId,
      status = "ACTIVE",
      balancePkr = balancePkr,
      pointsBalance = pointsBalance,
      totalCreditsPkr = totalCredits,
      totalDebitsPkr = totalDebits,
      currency = "PKR",
      environment = "SANDBOX",
      ledgerEntries = ledger,
      pendingIntents = intents,
      syncedAtEpochMs = System.currentTimeMillis(),
    )
  }

  suspend fun createTopUpIntent(request: TopUpIntentRequest): TopUpIntentResponse =
    database.withTransaction {
      val existing = dao.findIntentByIdempotencyKey(request.userId, request.idempotencyKey)
      if (existing != null) {
        return@withTransaction TopUpIntentResponse(
          intent = existing.toDto(),
          idempotentReplay = true,
        )
      }

      val provider = WalletProvider.fromApiName(request.provider)
      val bonusPoints = provider.calculateBonusPoints(request.amountPkr)
      val shortCode = UUID.randomUUID().toString().replace("-", "").take(8).uppercase()
      val prefix =
        when (provider) {
          WalletProvider.JAZZCASH -> "JC"
          WalletProvider.EASYPAISA -> "EP"
          WalletProvider.PAYFAST -> "PF"
        }
      val intentId = "INT-$prefix-$shortCode"
      val now = System.currentTimeMillis()
      val entity =
        TopUpIntentEntity(
          intentId = intentId,
          userId = request.userId,
          provider = provider.apiName,
          amountPkr = request.amountPkr,
          bonusPoints = bonusPoints,
          status = "PENDING",
          idempotencyKey = request.idempotencyKey,
          checkoutUrl = "https://sandbox.${provider.apiName.lowercase()}.example/pay/$intentId",
          createdAtEpochMs = now,
        )
      dao.insertIntent(entity)
      TopUpIntentResponse(intent = entity.toDto(), idempotentReplay = false)
    }

  suspend fun confirmPaymentWebhook(
    providerRaw: String,
    request: WebhookConfirmRequest,
  ): WebhookConfirmResponse =
    database.withTransaction {
      val provider = WalletProvider.fromApiName(providerRaw)
      val intent =
        dao.findIntentById(request.intentId)
          ?: return@withTransaction WebhookConfirmResponse(
            ok = false,
            alreadyProcessed = false,
            message = "Top-up intent ${request.intentId} not found.",
          )

      val creditRef = "TOPUP:${intent.intentId}"
      val existingCredit = dao.findLedgerByReference(intent.userId, creditRef)
      if (existingCredit != null || intent.status == "CONFIRMED") {
        return@withTransaction WebhookConfirmResponse(
          ok = true,
          alreadyProcessed = true,
          message = "Webhook ignored (idempotent): $creditRef already credited.",
          intent = intent.toDto(),
          creditedPkr = 0L,
          creditedPoints = 0L,
        )
      }

      val now = System.currentTimeMillis()
      val pkrInserted =
        dao.insertLedgerEntry(
          LedgerEntryEntity(
            id = "LED-${UUID.randomUUID().toString().take(8).uppercase()}",
            userId = intent.userId,
            type = "CREDIT",
            asset = "PKR",
            amount = intent.amountPkr,
            reason = "${provider.apiName} Top-Up (${request.providerTxnId})",
            referenceId = creditRef,
            createdAtEpochMs = now,
          )
        )

      var pointsCredited = 0L
      if (pkrInserted != -1L && intent.bonusPoints > 0L) {
        val bonusRef = "BONUS:${intent.intentId}"
        val ptsInserted =
          dao.insertLedgerEntry(
            LedgerEntryEntity(
              id = "LED-${UUID.randomUUID().toString().take(8).uppercase()}",
              userId = intent.userId,
              type = "CREDIT",
              asset = "POINTS",
              amount = intent.bonusPoints,
              reason = "${provider.apiName} Reward Bonus (${provider.bonusDisplay})",
              referenceId = bonusRef,
              createdAtEpochMs = now + 1L,
            )
          )
        if (ptsInserted != -1L) pointsCredited = intent.bonusPoints
      }

      dao.updateIntentStatus(
        intentId = intent.intentId,
        status = "CONFIRMED",
        providerTxnId = request.providerTxnId,
        confirmedAt = now,
      )

      val updated = dao.findIntentById(intent.intentId)?.toDto()
      WebhookConfirmResponse(
        ok = true,
        alreadyProcessed = pkrInserted == -1L,
        message =
          if (pkrInserted == -1L) "Webhook ignored (idempotent): already processed."
          else "Confirmed PKR ${intent.amountPkr} + $pointsCredited bonus pts.",
        intent = updated,
        creditedPkr = if (pkrInserted != -1L) intent.amountPkr else 0L,
        creditedPoints = pointsCredited,
      )
    }

  suspend fun checkoutPay(request: CheckoutPayRequest): CheckoutPayResponse =
    database.withTransaction {
      val existingOrder = dao.findOrderById(request.orderId)
      if (existingOrder != null) {
        return@withTransaction CheckoutPayResponse(
          status = existingOrder.status,
          orderId = existingOrder.orderId,
          idempotentReplay = true,
          debitedPkr = existingOrder.pkrDebited,
          debitedPoints = existingOrder.pointsApplied,
          refunded = existingOrder.status == "REFUNDED",
          message =
            "Idempotent replay for ${existingOrder.orderId}: original status ${existingOrder.status}.",
          referenceId = existingOrder.referenceId,
          refundReferenceId = existingOrder.refundReferenceId,
        )
      }

      val balancePkr = dao.computeBalance(request.userId, "PKR")
      val balancePts = dao.computeBalance(request.userId, "POINTS")

      val pointsToApply = request.pointsToApply.coerceIn(0L, request.amountPkr)
      val pkrRequired = (request.amountPkr - pointsToApply).coerceAtLeast(0L)

      require(pointsToApply <= balancePts) {
        "Insufficient reward points (available: $balancePts pts)."
      }
      require(pkrRequired <= balancePkr) {
        "Insufficient store credit (need PKR $pkrRequired, available: PKR $balancePkr)."
      }

      val now = System.currentTimeMillis()
      val orderRef = "ORDER:${request.orderId}"
      val pointsRef = "ORDER_PTS:${request.orderId}"

      if (pkrRequired > 0L) {
        dao.insertLedgerEntry(
          LedgerEntryEntity(
            id = "LED-${UUID.randomUUID().toString().take(8).uppercase()}",
            userId = request.userId,
            type = "DEBIT",
            asset = "PKR",
            amount = pkrRequired,
            reason = "Checkout: ${request.description}",
            referenceId = orderRef,
            createdAtEpochMs = now,
          )
        )
      }

      if (pointsToApply > 0L) {
        dao.insertLedgerEntry(
          LedgerEntryEntity(
            id = "LED-${UUID.randomUUID().toString().take(8).uppercase()}",
            userId = request.userId,
            type = "DEBIT",
            asset = "POINTS",
            amount = pointsToApply,
            reason = "Points Applied: ${request.description}",
            referenceId = pointsRef,
            createdAtEpochMs = now + 1L,
          )
        )
      }

      if (request.simulateFailure) {
        val refundRef = "REFUND:${request.orderId}"
        val refundPtsRef = "REFUND_PTS:${request.orderId}"

        if (pkrRequired > 0L) {
          dao.insertLedgerEntry(
            LedgerEntryEntity(
              id = "LED-${UUID.randomUUID().toString().take(8).uppercase()}",
              userId = request.userId,
              type = "CREDIT",
              asset = "PKR",
              amount = pkrRequired,
              reason = "Auto REFUND: Checkout failed (${request.orderId})",
              referenceId = refundRef,
              createdAtEpochMs = now + 2L,
            )
          )
        }
        if (pointsToApply > 0L) {
          dao.insertLedgerEntry(
            LedgerEntryEntity(
              id = "LED-${UUID.randomUUID().toString().take(8).uppercase()}",
              userId = request.userId,
              type = "CREDIT",
              asset = "POINTS",
              amount = pointsToApply,
              reason = "Auto REFUND Points: Checkout failed (${request.orderId})",
              referenceId = refundPtsRef,
              createdAtEpochMs = now + 3L,
            )
          )
        }

        dao.insertOrder(
          CheckoutOrderEntity(
            orderId = request.orderId,
            userId = request.userId,
            description = request.description,
            amountPkr = request.amountPkr,
            pointsApplied = pointsToApply,
            pkrDebited = pkrRequired,
            status = "REFUNDED",
            referenceId = orderRef,
            refundReferenceId = refundRef,
            createdAtEpochMs = now,
          )
        )

        return@withTransaction CheckoutPayResponse(
          status = "REFUNDED",
          orderId = request.orderId,
          idempotentReplay = false,
          debitedPkr = pkrRequired,
          debitedPoints = pointsToApply,
          refunded = true,
          message = "Downstream checkout failed. Automatic REFUND recorded to ledger.",
          referenceId = orderRef,
          refundReferenceId = refundRef,
        )
      }

      dao.insertOrder(
        CheckoutOrderEntity(
          orderId = request.orderId,
          userId = request.userId,
          description = request.description,
          amountPkr = request.amountPkr,
          pointsApplied = pointsToApply,
          pkrDebited = pkrRequired,
          status = "SETTLED",
          referenceId = orderRef,
          refundReferenceId = null,
          createdAtEpochMs = now,
        )
      )

      CheckoutPayResponse(
        status = "SETTLED",
        orderId = request.orderId,
        idempotentReplay = false,
        debitedPkr = pkrRequired,
        debitedPoints = pointsToApply,
        refunded = false,
        message = "Order ${request.orderId} paid (PKR $pkrRequired + $pointsToApply pts).",
        referenceId = orderRef,
      )
    }

  suspend fun resetUser(userId: String) =
    database.withTransaction {
      dao.clearOrders(userId)
      dao.clearIntents(userId)
      dao.clearLedger(userId)
    }

  private fun LedgerEntryEntity.toDto() =
    LedgerEntryDto(
      id = id,
      userId = userId,
      type = type,
      asset = asset,
      amount = amount,
      reason = reason,
      referenceId = referenceId,
      createdAtEpochMs = createdAtEpochMs,
    )

  private fun TopUpIntentEntity.toDto() =
    TopUpIntentDto(
      intentId = intentId,
      userId = userId,
      provider = provider,
      amountPkr = amountPkr,
      bonusPoints = bonusPoints,
      status = status,
      providerTxnId = providerTxnId,
      checkoutUrl = checkoutUrl,
      createdAtEpochMs = createdAtEpochMs,
      confirmedAtEpochMs = confirmedAtEpochMs,
    )
}
