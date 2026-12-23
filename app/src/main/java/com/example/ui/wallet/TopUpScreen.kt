package com.example.ui.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Webhook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.wallet.WalletFormatters
import com.example.wallet.WalletUiState
import com.example.wallet.model.WalletProvider

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopUpScreen(
  uiState: WalletUiState,
  onSelectProvider: (WalletProvider) -> Unit,
  onAmountChange: (String) -> Unit,
  onQuickAmount: (Long) -> Unit,
  onCreateIntent: () -> Unit,
  onConfirmWebhook: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val form = uiState.topUp
  val quickAmounts = listOf(500L, 1000L, 2500L, 5000L)

  Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Column {
          Text(
            text = stringResource(R.string.topup_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.topup_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item {
        ApiRoutePill(
          method = "POST",
          route = "/api/wallet/topup-intent",
          modifier = Modifier.fillMaxWidth(),
        )
      }

      // Gateway Provider Selector
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = stringResource(R.string.topup_choose_provider),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            WalletProvider.entries.forEach { provider ->
              ProviderCard(
                provider = provider,
                selected = form.selectedProvider == provider,
                onClick = { onSelectProvider(provider) },
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // Amount & Preview Card
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          tonalElevation = 1.dp,
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            OutlinedTextField(
              value = form.amountInput,
              onValueChange = onAmountChange,
              label = { Text(stringResource(R.string.topup_amount_label)) },
              placeholder = { Text(stringResource(R.string.topup_amount_hint)) },
              prefix = { Text("PKR ") },
              singleLine = true,
              isError = form.errorMessage != null,
              supportingText = { form.errorMessage?.let { Text(it) } },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("topup_amount_input"),
            )

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              quickAmounts.forEach { amt ->
                FilterChip(
                  selected = form.parsedAmount == amt,
                  onClick = { onQuickAmount(amt) },
                  label = { Text("PKR ${WalletFormatters.formatAmount(amt)}") },
                  modifier = Modifier.testTag("topup_preset_$amt"),
                )
              }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            Text(
              text = stringResource(R.string.topup_preview_title),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(10.dp))

            PreviewRow(
              label = stringResource(R.string.topup_preview_credit),
              value = "PKR ${WalletFormatters.formatAmount(form.parsedAmount)}",
              valueColor = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            PreviewRow(
              label =
                "${stringResource(R.string.topup_preview_points)} (${form.selectedProvider.bonusDisplay})",
              value = "+${WalletFormatters.formatAmount(form.previewBonusPoints)} pts",
              valueColor = MaterialTheme.colorScheme.secondary,
              leadingIcon = Icons.Rounded.Stars,
            )
            Spacer(modifier = Modifier.height(8.dp))
            PreviewRow(
              label = stringResource(R.string.topup_preview_total),
              value =
                "PKR ${WalletFormatters.formatAmount(form.parsedAmount + form.previewBonusPoints)}",
              valueColor = MaterialTheme.colorScheme.onSurface,
              bold = true,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
              onClick = onCreateIntent,
              enabled = !form.isSubmitting,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("create_intent_button"),
            ) {
              if (form.isSubmitting) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(stringResource(R.string.topup_creating_intent))
              } else {
                Text(
                  text = stringResource(R.string.topup_create_intent),
                  style = MaterialTheme.typography.labelLarge,
                )
              }
            }
          }
        }
      }

      // Active Payment Intent & Webhook Confirmation Card
      form.activeIntent?.let { intent ->
        item {
          val isConfirmed = intent.status.equals("CONFIRMED", ignoreCase = true)
          val accent =
            if (isConfirmed) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.secondary

          Surface(
            modifier = Modifier.fillMaxWidth().testTag("active_intent_card"),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 2.dp,
          ) {
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                  .padding(18.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = stringResource(R.string.topup_intent_card_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(8.dp))
                      .background(accent.copy(alpha = 0.16f))
                      .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                  Text(
                    text =
                      stringResource(
                        if (isConfirmed) R.string.topup_intent_status_confirmed
                        else R.string.topup_intent_status_pending
                      ),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                  )
                }
              }

              Spacer(modifier = Modifier.height(10.dp))
              ApiRoutePill(
                method = "POST",
                route = "/api/webhooks/payments/${intent.provider.lowercase()}",
                modifier = Modifier.fillMaxWidth(),
              )
              Spacer(modifier = Modifier.height(10.dp))

              PreviewRow(label = stringResource(R.string.topup_intent_id_label), value = intent.intentId)
              Spacer(modifier = Modifier.height(4.dp))
              PreviewRow(label = "Provider", value = intent.provider)
              Spacer(modifier = Modifier.height(4.dp))
              PreviewRow(
                label = "Credit + Bonus",
                value = "PKR ${WalletFormatters.formatAmount(intent.amountPkr)} + ${intent.bonusPoints} pts",
                valueColor = accent,
              )

              form.lastWebhookMessage?.let { msg ->
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .background(
                        (if (form.lastWebhookWasReplay) MaterialTheme.colorScheme.tertiary
                          else MaterialTheme.colorScheme.primary)
                          .copy(alpha = 0.14f)
                      )
                      .padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector =
                      if (form.lastWebhookWasReplay) Icons.Rounded.Replay
                      else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint =
                      if (form.lastWebhookWasReplay) MaterialTheme.colorScheme.tertiary
                      else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }

              Spacer(modifier = Modifier.height(14.dp))

              if (!isConfirmed) {
                Button(
                  onClick = onConfirmWebhook,
                  enabled = !form.isConfirmingWebhook,
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = accent),
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_webhook_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Webhook,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(stringResource(R.string.topup_confirm_webhook))
                }
              } else {
                OutlinedButton(
                  onClick = onConfirmWebhook,
                  enabled = !form.isConfirmingWebhook,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("replay_webhook_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(stringResource(R.string.topup_replay_webhook))
                }
              }

              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = stringResource(R.string.topup_webhook_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      item {
        Text(
          text = stringResource(R.string.topup_merchant_disclaimer),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun ProviderCard(
  provider: WalletProvider,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accent = providerAccentColor(provider)
  val icon: ImageVector =
    when (provider) {
      WalletProvider.JAZZCASH -> Icons.Rounded.PhoneAndroid
      WalletProvider.EASYPAISA -> Icons.Rounded.AccountBalance
      WalletProvider.PAYFAST -> Icons.Rounded.CreditCard
    }

  Surface(
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .testTag("provider_${provider.apiName.lowercase()}"),
    shape = RoundedCornerShape(16.dp),
    color =
      if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
    tonalElevation = if (selected) 2.dp else 1.dp,
  ) {
    Column(
      modifier =
        Modifier.border(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
            shape = RoundedCornerShape(16.dp),
          )
          .padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(22.dp),
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = stringResource(provider.labelRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = stringResource(R.string.provider_bonus_rate, provider.bonusDisplay),
        style = MaterialTheme.typography.labelSmall,
        color = accent,
      )
    }
  }
}

@Composable
private fun PreviewRow(
  label: String,
  value: String,
  valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
  leadingIcon: ImageVector? = null,
  bold: Boolean = false,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      if (leadingIcon != null) {
        Icon(
          imageVector = leadingIcon,
          contentDescription = null,
          tint = valueColor,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
      }
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Text(
      text = value,
      style =
        if (bold) MaterialTheme.typography.titleSmall
        else MaterialTheme.typography.labelMedium,
      color = valueColor,
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
    )
  }
}
