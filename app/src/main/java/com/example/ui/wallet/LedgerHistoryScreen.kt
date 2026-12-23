package com.example.ui.wallet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.wallet.WalletUiState
import com.example.wallet.model.LedgerFilter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerHistoryScreen(
  uiState: WalletUiState,
  onSelectFilter: (LedgerFilter) -> Unit,
  modifier: Modifier = Modifier,
) {
  val entries = uiState.filteredLedger

  Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Column {
          Text(
            text = stringResource(R.string.ledger_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.ledger_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          LedgerFilter.entries.forEach { filter ->
            FilterChip(
              selected = uiState.ledgerFilter == filter,
              onClick = { onSelectFilter(filter) },
              label = { Text(stringResource(filter.labelRes)) },
              modifier = Modifier.testTag("ledger_filter_${filter.name.lowercase()}"),
            )
          }
        }
      }

      if (entries.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.ReceiptLong,
            title =
              if (uiState.summary.ledgerEntries.isEmpty()) stringResource(R.string.wallet_empty_title)
              else stringResource(R.string.ledger_empty_filter),
            body = stringResource(R.string.wallet_empty_body),
          )
        }
      } else {
        items(entries, key = { it.id }) { entry ->
          LedgerEntryRow(entry = entry)
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}
