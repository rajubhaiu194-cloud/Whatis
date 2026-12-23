package com.example.wallet.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Append-only ledger table mirroring PostgreSQL:
 * UNIQUE(userId, referenceId) guarantees webhook & checkout idempotency.
 */
@Entity(
  tableName = "ledger_entries",
  indices = [Index(value = ["userId", "referenceId"], unique = true)],
)
data class LedgerEntryEntity(
  @PrimaryKey val id: String,
  val userId: String,
  val type: String, // CREDIT | DEBIT
  val asset: String, // PKR | POINTS
  val amount: Long,
  val reason: String,
  val referenceId: String,
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "topup_intents",
  indices = [Index(value = ["userId", "idempotencyKey"], unique = true)],
)
data class TopUpIntentEntity(
  @PrimaryKey val intentId: String,
  val userId: String,
  val provider: String,
  val amountPkr: Long,
  val bonusPoints: Long,
  val status: String, // PENDING | CONFIRMED | FAILED
  val idempotencyKey: String,
  val providerTxnId: String? = null,
  val checkoutUrl: String? = null,
  val createdAtEpochMs: Long,
  val confirmedAtEpochMs: Long? = null,
)

@Entity(tableName = "checkout_orders")
data class CheckoutOrderEntity(
  @PrimaryKey val orderId: String,
  val userId: String,
  val description: String,
  val amountPkr: Long,
  val pointsApplied: Long,
  val pkrDebited: Long,
  val status: String, // SETTLED | REFUNDED
  val referenceId: String,
  val refundReferenceId: String? = null,
  val createdAtEpochMs: Long,
)

@Dao
interface WalletDao {
  @Query("SELECT * FROM ledger_entries WHERE userId = :userId ORDER BY createdAtEpochMs DESC, id DESC")
  suspend fun getLedgerEntries(userId: String): List<LedgerEntryEntity>

  @Query(
    """
    SELECT COALESCE(SUM(CASE WHEN type = 'CREDIT' THEN amount ELSE -amount END), 0)
    FROM ledger_entries
    WHERE userId = :userId AND asset = :asset
    """
  )
  suspend fun computeBalance(userId: String, asset: String): Long

  @Query(
    """
    SELECT COALESCE(SUM(amount), 0)
    FROM ledger_entries
    WHERE userId = :userId AND asset = 'PKR' AND type = :type
    """
  )
  suspend fun sumPkrByType(userId: String, type: String): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertLedgerEntry(entry: LedgerEntryEntity): Long

  @Query("SELECT * FROM ledger_entries WHERE userId = :userId AND referenceId = :referenceId LIMIT 1")
  suspend fun findLedgerByReference(userId: String, referenceId: String): LedgerEntryEntity?

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIntent(intent: TopUpIntentEntity): Long

  @Query("SELECT * FROM topup_intents WHERE intentId = :intentId LIMIT 1")
  suspend fun findIntentById(intentId: String): TopUpIntentEntity?

  @Query(
    "SELECT * FROM topup_intents WHERE userId = :userId AND idempotencyKey = :key LIMIT 1"
  )
  suspend fun findIntentByIdempotencyKey(userId: String, key: String): TopUpIntentEntity?

  @Query(
    "SELECT * FROM topup_intents WHERE userId = :userId ORDER BY createdAtEpochMs DESC LIMIT 20"
  )
  suspend fun getIntents(userId: String): List<TopUpIntentEntity>

  @Query(
    """
    UPDATE topup_intents
    SET status = :status, providerTxnId = :providerTxnId, confirmedAtEpochMs = :confirmedAt
    WHERE intentId = :intentId
    """
  )
  suspend fun updateIntentStatus(
    intentId: String,
    status: String,
    providerTxnId: String?,
    confirmedAt: Long?,
  )

  @Query("SELECT * FROM checkout_orders WHERE orderId = :orderId LIMIT 1")
  suspend fun findOrderById(orderId: String): CheckoutOrderEntity?

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertOrder(order: CheckoutOrderEntity): Long

  @Query("DELETE FROM ledger_entries WHERE userId = :userId")
  suspend fun clearLedger(userId: String)

  @Query("DELETE FROM topup_intents WHERE userId = :userId")
  suspend fun clearIntents(userId: String)

  @Query("DELETE FROM checkout_orders WHERE userId = :userId")
  suspend fun clearOrders(userId: String)
}

@Database(
  entities = [LedgerEntryEntity::class, TopUpIntentEntity::class, CheckoutOrderEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class WalletDatabase : RoomDatabase() {
  abstract fun walletDao(): WalletDao

  companion object {
    @Volatile private var instance: WalletDatabase? = null

    fun getInstance(context: Context): WalletDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                WalletDatabase::class.java,
                "hybrid_wallet_sandbox.db",
              )
              .build()
              .also { instance = it }
        }
  }
}
