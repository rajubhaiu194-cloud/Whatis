package com.example.wallet

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.wallet.data.WalletRepository
import com.example.wallet.model.BackendConfig
import com.example.wallet.model.CheckoutPayRequest
import com.example.wallet.model.CheckoutPayResponse
import com.example.wallet.model.EnvironmentMode
import com.example.wallet.model.LedgerEntryDto
import com.example.wallet.model.LedgerFilter
import com.example.wallet.model.TopUpIntentDto
import com.example.wallet.model.TopUpIntentRequest
import com.example.wallet.model.WalletProvider
import com.example.wallet.model.WalletSummaryResponse
import com.example.wallet.model.WebhookConfirmRequest
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class WalletTab {
  HOME,
  TOP_UP,
  PAY,
  LEDGER,
}

data class TopUpFormState(
  val selectedProvider: WalletProvider = WalletProvider.JAZZCASH,
  val amountInput: String = "1000",
  val isSubmitting: Boolean = false,
  val isConfirmingWebhook: Boolean = false,
  val activeIntent: TopUpIntentDto? = null,
  val lastWebhookMessage: String? = null,
  val lastWebhookWasReplay: Boolean = false,
  val errorMessage: String? = null,
  val currentIdempotencyKey: String = generateKey("IDEMP"),
) {
  val parsedAmount: Long
    get() = amountInput.trim().toLongOrNull() ?: 0L

  val previewBonusPoints: Long
    get() = selectedProvider.calculateBonusPoints(parsedAmount)
}

data class CheckoutFormState(
  val orderId: String = generateOrderId(),
  val description: String = "Marketplace Order",
  val amountInput: String = "500",
  val pointsInput: String = "0",
  val simulateFailure: Boolean = false,
  val isSubmitting: Boolean = false,
  val lastResponse: CheckoutPayResponse? = null,
  val errorMessage: String? = null,
) {
  val parsedAmount: Long
    get() = amountInput.trim().toLongOrNull() ?: 0L

  val parsedPoints: Long
    get() = pointsInput.trim().toLongOrNull() ?: 0L
}

data class WalletUiState(
  val currentTab: WalletTab = WalletTab.HOME,
  val config: BackendConfig = BackendConfig(),
  val isLoadingSummary: Boolean = false,
  val summaryError: String? = null,
  val summary: WalletSummaryResponse =
    WalletSummaryResponse(
      userId = "usr_demo_001",
      status = "ACTIVE",
      balancePkr = 0L,
      pointsBalance = 0L,
    ),
  val topUp: TopUpFormState = TopUpFormState(),
  val checkout: CheckoutFormState = CheckoutFormState(),
  val ledgerFilter: LedgerFilter = LedgerFilter.ALL,
  val showEnvSheet: Boolean = false,
  val snackbarMessage: String? = null,
  val envError: String? = null,
) {
  val filteredLedger: List<LedgerEntryDto>
    get() =
      when (ledgerFilter) {
        LedgerFilter.ALL -> summary.ledgerEntries
        LedgerFilter.CREDIT -> summary.ledgerEntries.filter { it.type == "CREDIT" }
        LedgerFilter.DEBIT -> summary.ledgerEntries.filter { it.type == "DEBIT" }
        LedgerFilter.REFUND ->
          summary.ledgerEntries.filter {
            it.reason.contains("REFUND", ignoreCase = true) ||
              it.referenceId.startsWith("REFUND", ignoreCase = true)
          }
      }
}

private fun generateKey(prefix: String): String =
  "$prefix-${UUID.randomUUID().toString().replace("-", "").take(10).uppercase()}"

private fun generateOrderId(): String =
  "ORD-${UUID.randomUUID().toString().replace("-", "").take(8).uppercase()}"

class WalletViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = WalletRepository(application.applicationContext)

  private val _uiState = MutableStateFlow(WalletUiState())
  val uiState: StateFlow<WalletUiState> = _uiState.asStateFlow()

  init {
    refreshSummary()
  }

  fun selectTab(tab: WalletTab) {
    _uiState.update { it.copy(currentTab = tab) }
  }

  fun setEnvSheetVisible(visible: Boolean) {
    _uiState.update { it.copy(showEnvSheet = visible, envError = null) }
  }

  fun clearSnackbar() {
    _uiState.update { it.copy(snackbarMessage = null) }
  }

  fun refreshSummary(showToast: Boolean = false) {
    val config = _uiState.value.config
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingSummary = true, summaryError = null) }
      runCatching { repository.fetchSummary(config) }
        .onSuccess { summary ->
          _uiState.update {
            it.copy(
              isLoadingSummary = false,
              summary = summary,
              summaryError = null,
              snackbarMessage =
                if (showToast) "Synced ${config.userId} via GET /api/wallet/summary"
                else it.snackbarMessage,
            )
          }
        }
        .onFailure { error ->
          _uiState.update {
            it.copy(
              isLoadingSummary = false,
              summaryError = error.localizedMessage ?: "Failed to reach wallet backend.",
            )
          }
        }
    }
  }

  // --- Environment Configuration ---

  fun applyBackendConfig(
    mode: EnvironmentMode,
    useRemoteApi: Boolean,
    baseUrl: String,
    userId: String,
    bearerToken: String,
  ) {
    val trimmedUserId = userId.trim()
    if (!WalletRepository.isValidIdentifier(trimmedUserId)) {
      _uiState.update {
        it.copy(envError = getApplication<Application>().getString(R.string.env_error_user_id))
      }
      return
    }
    if (useRemoteApi && WalletRepository.normalizeBaseUrl(baseUrl, mode) == null) {
      _uiState.update {
        it.copy(envError = getApplication<Application>().getString(R.string.env_error_url))
      }
      return
    }

    val normalizedUrl =
      if (useRemoteApi) {
        WalletRepository.normalizeBaseUrl(baseUrl, mode) ?: baseUrl.trim()
      } else {
        baseUrl.trim()
      }

    val nextConfig =
      BackendConfig(
        mode = mode,
        useRemoteApi = useRemoteApi,
        baseUrl = normalizedUrl,
        userId = trimmedUserId,
        bearerToken = bearerToken,
      )
    _uiState.update {
      it.copy(
        config = nextConfig,
        showEnvSheet = false,
        envError = null,
        topUp = TopUpFormState(),
        checkout = CheckoutFormState(),
        snackbarMessage =
          if (useRemoteApi) "Connected to Remote Express API (${mode.name})"
          else "Switched to Local Sandbox Engine",
      )
    }
    refreshSummary()
  }

  fun resetSandboxLedger() {
    val userId = _uiState.value.config.userId
    viewModelScope.launch {
      repository.resetSandbox(userId)
      _uiState.update {
        it.copy(
          topUp = TopUpFormState(),
          checkout = CheckoutFormState(),
          showEnvSheet = false,
          snackbarMessage = "Sandbox ledger reset for $userId",
        )
      }
      refreshSummary()
    }
  }

  // --- Top-Up Flow ---

  fun selectProvider(provider: WalletProvider) {
    _uiState.update {
      it.copy(
        topUp =
          it.topUp.copy(
            selectedProvider = provider,
            errorMessage = null,
            currentIdempotencyKey = generateKey("IDEMP"),
          )
      )
    }
  }

  fun updateTopUpAmount(raw: String) {
    val digitsOnly = raw.filter { it.isDigit() }.take(7)
    _uiState.update {
      it.copy(
        topUp =
          it.topUp.copy(
            amountInput = digitsOnly,
            errorMessage = null,
            currentIdempotencyKey = generateKey("IDEMP"),
          )
      )
    }
  }

  fun setQuickTopUpAmount(amount: Long) {
    updateTopUpAmount(amount.toString())
  }

  fun createTopUpIntent() {
    val state = _uiState.value
    val amount = state.topUp.parsedAmount
    if (amount < 100L || amount > 500_000L) {
      _uiState.update {
        it.copy(
          topUp =
            it.topUp.copy(
              errorMessage = getApplication<Application>().getString(R.string.topup_error_amount)
            )
        )
      }
      return
    }

    val req =
      TopUpIntentRequest(
        userId = state.config.userId,
        provider = state.topUp.selectedProvider.apiName,
        amountPkr = amount,
        idempotencyKey = state.topUp.currentIdempotencyKey,
      )

    viewModelScope.launch {
      _uiState.update {
        it.copy(
          topUp =
            it.topUp.copy(
              isSubmitting = true,
              errorMessage = null,
              lastWebhookMessage = null,
            )
        )
      }
      runCatching { repository.createTopUpIntent(state.config, req) }
        .onSuccess { res ->
          _uiState.update {
            it.copy(
              topUp =
                it.topUp.copy(
                  isSubmitting = false,
                  activeIntent = res.intent,
                  errorMessage = null,
                  lastWebhookMessage = null,
                  lastWebhookWasReplay = false,
                  currentIdempotencyKey = generateKey("IDEMP"),
                ),
              snackbarMessage = "Intent ${res.intent.intentId} created (${res.intent.provider})",
            )
          }
          refreshSummary()
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              topUp =
                it.topUp.copy(
                  isSubmitting = false,
                  errorMessage = err.localizedMessage ?: "Failed to create top-up intent.",
                )
            )
          }
        }
    }
  }

  fun selectPendingIntent(intent: TopUpIntentDto) {
    _uiState.update {
      it.copy(
        currentTab = WalletTab.TOP_UP,
        topUp =
          it.topUp.copy(
            selectedProvider = WalletProvider.fromApiName(intent.provider),
            amountInput = intent.amountPkr.toString(),
            activeIntent = intent,
            lastWebhookMessage = null,
            errorMessage = null,
          ),
      )
    }
  }

  fun confirmIntentViaWebhook(intent: TopUpIntentDto? = _uiState.value.topUp.activeIntent) {
    val target = intent ?: return
    val state = _uiState.value
    val txnId =
      target.providerTxnId
        ?: "TXN-${target.provider.take(2)}-${UUID.randomUUID().toString().take(8).uppercase()}"

    val req =
      WebhookConfirmRequest(
        intentId = target.intentId,
        providerTxnId = txnId,
        userId = target.userId,
        amountPkr = target.amountPkr,
        status = "PAID",
      )

    viewModelScope.launch {
      _uiState.update {
        it.copy(topUp = it.topUp.copy(isConfirmingWebhook = true, errorMessage = null))
      }
      runCatching { repository.confirmPaymentWebhook(state.config, target.provider, req) }
        .onSuccess { res ->
          _uiState.update {
            it.copy(
              topUp =
                it.topUp.copy(
                  isConfirmingWebhook = false,
                  activeIntent = res.intent ?: target,
                  lastWebhookMessage = res.message,
                  lastWebhookWasReplay = res.alreadyProcessed,
                ),
              snackbarMessage = res.message,
            )
          }
          refreshSummary()
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              topUp =
                it.topUp.copy(
                  isConfirmingWebhook = false,
                  errorMessage = err.localizedMessage ?: "Webhook confirmation failed.",
                )
            )
          }
        }
    }
  }

  // --- Checkout / Pay Flow ---

  fun updateOrderId(raw: String) {
    _uiState.update {
      it.copy(checkout = it.checkout.copy(orderId = raw.take(48), errorMessage = null))
    }
  }

  fun regenerateOrderId() {
    _uiState.update {
      it.copy(
        checkout =
          it.checkout.copy(
            orderId = generateOrderId(),
            lastResponse = null,
            errorMessage = null,
          )
      )
    }
  }

  fun updateOrderDescription(raw: String) {
    _uiState.update {
      it.copy(checkout = it.checkout.copy(description = raw.take(80), errorMessage = null))
    }
  }

  fun updateOrderAmount(raw: String) {
    val digitsOnly = raw.filter { it.isDigit() }.take(7)
    _uiState.update {
      it.copy(checkout = it.checkout.copy(amountInput = digitsOnly, errorMessage = null))
    }
  }

  fun updatePointsToApply(raw: String) {
    val digitsOnly = raw.filter { it.isDigit() }.take(7)
    _uiState.update {
      it.copy(checkout = it.checkout.copy(pointsInput = digitsOnly, errorMessage = null))
    }
  }

  fun applyMaxPoints() {
    val state = _uiState.value
    val maxUsable = minOf(state.summary.pointsBalance, state.checkout.parsedAmount).coerceAtLeast(0L)
    updatePointsToApply(maxUsable.toString())
  }

  fun toggleSimulateFailure(enabled: Boolean) {
    _uiState.update {
      it.copy(checkout = it.checkout.copy(simulateFailure = enabled, errorMessage = null))
    }
  }

  fun submitCheckout() {
    val state = _uiState.value
    val orderId = state.checkout.orderId.trim()
    val amount = state.checkout.parsedAmount
    val points = state.checkout.parsedPoints
    val app = getApplication<Application>()

    if (!WalletRepository.isValidIdentifier(orderId)) {
      _uiState.update {
        it.copy(
          checkout = it.checkout.copy(errorMessage = app.getString(R.string.pay_error_order_id))
        )
      }
      return
    }
    if (amount <= 0L) {
      _uiState.update {
        it.copy(
          checkout = it.checkout.copy(errorMessage = app.getString(R.string.pay_error_amount))
        )
      }
      return
    }
    if (points > amount) {
      _uiState.update {
        it.copy(
          checkout = it.checkout.copy(errorMessage = app.getString(R.string.pay_error_points))
        )
      }
      return
    }

    val desc =
      state.checkout.description.trim().ifEmpty { app.getString(R.string.pay_description_default) }

    val req =
      CheckoutPayRequest(
        userId = state.config.userId,
        orderId = orderId,
        description = desc,
        amountPkr = amount,
        pointsToApply = points,
        simulateFailure = state.checkout.simulateFailure,
      )

    viewModelScope.launch {
      _uiState.update {
        it.copy(checkout = it.checkout.copy(isSubmitting = true, errorMessage = null))
      }
      runCatching { repository.checkoutPay(state.config, req) }
        .onSuccess { res ->
          _uiState.update {
            it.copy(
              checkout =
                it.checkout.copy(
                  isSubmitting = false,
                  lastResponse = res,
                  errorMessage = null,
                ),
              snackbarMessage = res.message,
            )
          }
          refreshSummary()
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              checkout =
                it.checkout.copy(
                  isSubmitting = false,
                  errorMessage = err.localizedMessage ?: "Checkout request failed.",
                )
            )
          }
        }
    }
  }

  // --- Ledger Filtering ---

  fun selectLedgerFilter(filter: LedgerFilter) {
    _uiState.update { it.copy(ledgerFilter = filter) }
  }
}
