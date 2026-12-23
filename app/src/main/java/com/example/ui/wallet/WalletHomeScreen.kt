package com.example.ui.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.wallet.WalletFormatters
import com.example.wallet.WalletUiState
import com.example.wallet.model.TopUpIntentDto
import com.example.wallet.model.WalletProvider

@Composable
fun WalletHomeScreen(
  uiState: WalletUiState,
  onNavigateTopUp: () -> Unit,
  onNavigatePay: () -> Unit,
  onNavigateLedger: () -> Unit,
  onSelectPendingIntent: (TopUpIntentDto) -> Unit,
  modifier: Modifier = Modifier,
) {
  val pendingOnly = uiState.summary.pendingIntents.filter { it.status == "PENDING" }
  val recentEntries = uiState.summary.ledgerEntries.take(5)

  Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      if (uiState.summaryError != null) {
        item {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.errorContainer)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.ErrorOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = uiState.summaryError,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
          }
        }
      }

      item {
        WalletBalanceHeroCard(
          summary = uiState.summary,
          onTopUpClick = onNavigateTopUp,
          onPayClick = onNavigatePay,
        )
      }

      item {
        ApiRoutePill(
          method = "GET",
          route = "/api/wallet/summary?userId=${uiState.config.userId}",
          modifier = Modifier.fillMaxWidth(),
        )
      }

      // Summary stats row
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MetricMiniCard(
            label = stringResource(R.string.wallet_stat_credits),
            value = "PKR ${WalletFormatters.formatAmount(uiState.summary.totalCreditsPkr)}",
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
          MetricMiniCard(
            label = stringResource(R.string.wallet_stat_debits),
            value = "PKR ${WalletFormatters.formatAmount(uiState.summary.totalDebitsPkr)}",
            accent = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f),
          )
          MetricMiniCard(
            label = stringResource(R.string.wallet_stat_entries),
            value = uiState.summary.ledgerEntries.size.toString(),
            accent = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(0.75f),
          )
        }
      }

      // Pending intents section if any
      if (pendingOnly.isNotEmpty()) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = stringResource(R.string.wallet_pending_intents),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            pendingOnly.forEach { intent ->
              val provider = WalletProvider.fromApiName(intent.provider)
              val accent = providerAccentColor(provider)
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .clickable { onSelectPendingIntent(intent) }
                    .padding(14.dp)
                    .testTag("pending_intent_${intent.intentId}"),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.HourglassTop,
                  contentDescription = null,
                  tint = accent,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${provider.apiName} · PKR ${WalletFormatters.formatAmount(intent.amountPkr)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "${intent.intentId} · +${intent.bonusPoints} pts on webhook",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = "Confirm",
                  style = MaterialTheme.typography.labelLarge,
                  color = accent,
                )
              }
            }
          }
        }
      }

      // Recent activity header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.wallet_recent_activity),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (uiState.summary.ledgerEntries.isNotEmpty()) {
            TextButton(
              onClick = onNavigateLedger,
              modifier = Modifier.testTag("view_all_ledger_button"),
            ) {
              Text(stringResource(R.string.wallet_view_all))
            }
          }
        }
      }

      if (recentEntries.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.AccountBalanceWallet,
            title = stringResource(R.string.wallet_empty_title),
            body = stringResource(R.string.wallet_empty_body),
          )
        }
      } else {
        items(recentEntries, key = { it.id }) { entry ->
          LedgerEntryRow(entry = entry)
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun MetricMiniCard(
  label: String,
  value: String,
  accent: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    tonalElevation = 1.dp,
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        color = accent,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}
