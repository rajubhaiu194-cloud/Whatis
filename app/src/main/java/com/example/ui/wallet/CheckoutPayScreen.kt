package com.example.ui.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.wallet.WalletFormatters
import com.example.wallet.WalletUiState

@Composable
fun CheckoutPayScreen(
  uiState: WalletUiState,
  onOrderIdChange: (String) -> Unit,
  onRegenerateOrderId: () -> Unit,
  onDescriptionChange: (String) -> Unit,
  onAmountChange: (String) -> Unit,
  onPointsChange: (String) -> Unit,
  onApplyMaxPoints: () -> Unit,
  onToggleSimulateFailure: (Boolean) -> Unit,
  onSubmitCheckout: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val form = uiState.checkout
  val maxUsablePoints = minOf(uiState.summary.pointsBalance, form.parsedAmount).coerceAtLeast(0L)
  val effectivePoints = form.parsedPoints.coerceIn(0L, form.parsedAmount)
  val pkrToDebit = (form.parsedAmount - effectivePoints).coerceAtLeast(0L)

  Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Column {
          Text(
            text = stringResource(R.string.pay_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.pay_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item {
        ApiRoutePill(
          method = "POST",
          route = "/api/checkout/pay",
          modifier = Modifier.fillMaxWidth(),
        )
      }

      // Available balance bar
      item {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(MaterialTheme.colorScheme.surfaceContainer)
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
              .padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = stringResource(R.string.wallet_balance_label),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "PKR ${WalletFormatters.formatAmount(uiState.summary.balancePkr)}",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = stringResource(R.string.wallet_points_label),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "${WalletFormatters.formatAmount(uiState.summary.pointsBalance)} pts",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.secondary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // Order form
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          tonalElevation = 1.dp,
        ) {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
              value = form.orderId,
              onValueChange = onOrderIdChange,
              label = { Text(stringResource(R.string.pay_order_id_label)) },
              singleLine = true,
              textStyle = MaterialTheme.typography.labelMedium,
              trailingIcon = {
                IconButton(
                  onClick = onRegenerateOrderId,
                  modifier = Modifier.testTag("regenerate_order_id_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.AutoMode,
                    contentDescription = stringResource(R.string.pay_new_order_cd),
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("checkout_order_id_input"),
            )

            OutlinedTextField(
              value = form.description,
              onValueChange = onDescriptionChange,
              label = { Text(stringResource(R.string.pay_description_label)) },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("checkout_desc_input"),
            )

            OutlinedTextField(
              value = form.amountInput,
              onValueChange = onAmountChange,
              label = { Text(stringResource(R.string.pay_amount_label)) },
              prefix = { Text("PKR ") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("checkout_amount_input"),
            )

            Column {
              OutlinedTextField(
                value = form.pointsInput,
                onValueChange = onPointsChange,
                label = { Text(stringResource(R.string.pay_points_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                trailingIcon = {
                  TextButton(
                    onClick = onApplyMaxPoints,
                    modifier = Modifier.testTag("apply_max_points_button"),
                  ) {
                    Text(stringResource(R.string.pay_use_all_points))
                  }
                },
                supportingText = {
                  Text(
                    stringResource(
                      R.string.pay_points_max,
                      WalletFormatters.formatAmount(maxUsablePoints),
                    )
                  )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("checkout_points_input"),
              )
            }

            if (form.errorMessage != null) {
              Text(
                text = form.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Payment Split Preview
            Text(
              text = stringResource(R.string.pay_breakdown_title),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = stringResource(R.string.pay_breakdown_points),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "−${WalletFormatters.formatAmount(effectivePoints)} pts",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = stringResource(R.string.pay_breakdown_pkr),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "−PKR ${WalletFormatters.formatAmount(pkrToDebit)}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
              )
            }

            // Simulate downstream failure switch
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .background(MaterialTheme.colorScheme.surfaceContainerLow)
                  .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                  .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                  text = stringResource(R.string.pay_simulate_failure_title),
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.pay_simulate_failure_desc),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = form.simulateFailure,
                onCheckedChange = onToggleSimulateFailure,
                modifier = Modifier.testTag("simulate_failure_switch"),
              )
            }

            Button(
              onClick = onSubmitCheckout,
              enabled = !form.isSubmitting,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_checkout_button"),
            ) {
              if (form.isSubmitting) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(stringResource(R.string.pay_processing_button))
              } else {
                Icon(
                  imageVector = Icons.Rounded.ShoppingBag,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = stringResource(R.string.pay_submit_button),
                  style = MaterialTheme.typography.labelLarge,
                )
              }
            }
          }
        }
      }

      // Checkout Response Card
      form.lastResponse?.let { res ->
        item {
          val accent =
            when {
              res.refunded -> MaterialTheme.colorScheme.tertiary
              res.idempotentReplay -> MaterialTheme.colorScheme.secondary
              else -> MaterialTheme.colorScheme.primary
            }
          val headline =
            when {
              res.idempotentReplay -> stringResource(R.string.pay_result_idempotent)
              res.refunded -> stringResource(R.string.pay_result_refunded)
              else -> stringResource(R.string.pay_result_success)
            }

          Surface(
            modifier = Modifier.fillMaxWidth().testTag("checkout_result_card"),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 2.dp,
          ) {
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                  .padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector =
                    if (res.refunded || res.idempotentReplay) Icons.Rounded.Replay
                    else Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = accent,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = headline,
                  style = MaterialTheme.typography.titleMedium,
                  color = accent,
                  fontWeight = FontWeight.Bold,
                )
              }
              Text(
                text = res.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "ref: ${res.referenceId}" +
                  (res.refundReferenceId?.let { " · refund_ref: $it" } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              OutlinedButton(
                onClick = onSubmitCheckout,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("retry_same_order_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Replay,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.pay_replay_button))
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}
