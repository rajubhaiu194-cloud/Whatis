package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.wallet.data.SandboxLedgerEngine
import com.example.wallet.data.WalletDatabase
import com.example.wallet.data.WalletRepository
import com.example.wallet.model.CheckoutPayRequest
import com.example.wallet.model.EnvironmentMode
import com.example.wallet.model.TopUpIntentRequest
import com.example.wallet.model.WalletProvider
import com.example.wallet.model.WebhookConfirmRequest
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HybridWalletLedgerTest {

  private lateinit var db: WalletDatabase
  private lateinit var engine: SandboxLedgerEngine

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db =
      Room.inMemoryDatabaseBuilder(context, WalletDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    engine = SandboxLedgerEngine(db)
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `provider bonus points calculation matches tiers`() {
    assertEquals(20L, WalletProvider.JAZZCASH.calculateBonusPoints(1000L))
    assertEquals(25L, WalletProvider.EASYPAISA.calculateBonusPoints(1000L))
    assertEquals(30L, WalletProvider.PAYFAST.calculateBonusPoints(1000L))
  }

  @Test
  fun `duplicate webhook replay does not double credit`() = runTest {
    val userId = "usr_test_01"
    val intentRes =
      engine.createTopUpIntent(
        TopUpIntentRequest(
          userId = userId,
          provider = "PAYFAST",
          amountPkr = 2000L,
          idempotencyKey = "IDEMP-001",
        )
      )

    val webhookReq =
      WebhookConfirmRequest(
        intentId = intentRes.intent.intentId,
        providerTxnId = "TXN-PF-999",
        userId = userId,
        amountPkr = 2000L,
      )

    val first = engine.confirmPaymentWebhook("PAYFAST", webhookReq)
    assertTrue(first.ok)
    assertFalse(first.alreadyProcessed)

    val replay = engine.confirmPaymentWebhook("PAYFAST", webhookReq)
    assertTrue(replay.ok)
    assertTrue(replay.alreadyProcessed)
    assertEquals(0L, replay.creditedPkr)
    assertEquals(0L, replay.creditedPoints)

    val summary = engine.getSummary(userId)
    assertEquals(2000L, summary.balancePkr)
    assertEquals(60L, summary.pointsBalance)
  }

  @Test
  fun `checkout idempotency prevents double debit and failed checkout auto refunds`() = runTest {
    val userId = "usr_test_02"
    val intentRes =
      engine.createTopUpIntent(
        TopUpIntentRequest(
          userId = userId,
          provider = "EASYPAISA",
          amountPkr = 1000L,
          idempotencyKey = "IDEMP-002",
        )
      )
    engine.confirmPaymentWebhook(
      "EASYPAISA",
      WebhookConfirmRequest(
        intentId = intentRes.intent.intentId,
        providerTxnId = "TXN-EP-123",
        userId = userId,
        amountPkr = 1000L,
      ),
    )

    // Pay PKR 400 with 25 points applied -> PKR 375 debited, 25 pts debited
    val payReq =
      CheckoutPayRequest(
        userId = userId,
        orderId = "ORD-1001",
        description = "Test Order",
        amountPkr = 400L,
        pointsToApply = 25L,
        simulateFailure = false,
      )
    val firstPay = engine.checkoutPay(payReq)
    assertEquals("SETTLED", firstPay.status)
    assertFalse(firstPay.idempotentReplay)

    val replayPay = engine.checkoutPay(payReq)
    assertTrue(replayPay.idempotentReplay)

    val afterPay = engine.getSummary(userId)
    assertEquals(625L, afterPay.balancePkr)
    assertEquals(0L, afterPay.pointsBalance)

    // Simulated failure -> automatic REFUND entry keeps balance intact
    val failPay =
      engine.checkoutPay(
        CheckoutPayRequest(
          userId = userId,
          orderId = "ORD-1002",
          description = "Failing Order",
          amountPkr = 200L,
          pointsToApply = 0L,
          simulateFailure = true,
        )
      )
    assertEquals("REFUNDED", failPay.status)
    assertTrue(failPay.refunded)
    assertNotNull(failPay.refundReferenceId)

    val afterRefund = engine.getSummary(userId)
    assertEquals(625L, afterRefund.balancePkr)
    assertTrue(afterRefund.ledgerEntries.any { it.referenceId == "REFUND:ORD-1002" })
  }

  @Test
  fun `production url validation enforces https`() {
    assertNull(
      WalletRepository.normalizeBaseUrl("http://api.example.com", EnvironmentMode.PRODUCTION)
    )
    assertNull(
      WalletRepository.normalizeBaseUrl("http://10.0.2.2:3000", EnvironmentMode.PRODUCTION)
    )
    assertNotNull(
      WalletRepository.normalizeBaseUrl("http://10.0.2.2:3000", EnvironmentMode.SANDBOX)
    )
    assertNotNull(
      WalletRepository.normalizeBaseUrl("https://api.example.com", EnvironmentMode.PRODUCTION)
    )
  }
}
