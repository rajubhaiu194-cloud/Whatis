package com.example.ui.wallet

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.EasyPaisaAccent
import com.example.ui.theme.JazzCashAccent
import com.example.ui.theme.PayFastAccent
import com.example.wallet.WalletFormatters
import com.example.wallet.model.EnvironmentMode
import com.example.wallet.model.LedgerEntryDto
import com.example.wallet.model.WalletProvider
import com.example.wallet.model.WalletSummaryResponse

fun providerAccentColor(provider: WalletProvider): Color =
  when (provider) {
    WalletProvider.JAZZCASH -> JazzCashAccent
    WalletProvider.EASYPAISA -> EasyPaisaAccent
    WalletProvider.PAYFAST -> PayFastAccent
  }

@Composable
fun EnvironmentBadge(
  mode: EnvironmentMode,
  isRemote: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accent =
    if (mode == EnvironmentMode.PRODUCTION && isRemote) MaterialTheme.colorScheme.error
    else if (isRemote) MaterialTheme.colorScheme.tertiary
    else MaterialTheme.colorScheme.secondary

  val label =
    when {
      mode == EnvironmentMode.PRODUCTION -> stringResource(R.string.env_production)
      else -> stringResource(R.string.env_sandbox)
    }

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(10.dp))
        .background(accent.copy(alpha = 0.14f))
        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 6.dp)
        .testTag("env_badge_button"),
    contentAlignment = Alignment.Center,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accent))
      Spacer(modifier = Modifier.width(6.dp))
      Text(text = label, style = MaterialTheme.typography.labelSmall, color = accent)
    }
  }
}

@Composable
fun WalletBalanceHeroCard(
  summary: WalletSummaryResponse,
  onTopUpClick: () -> Unit,
  onPayClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val primary = MaterialTheme.colorScheme.primary
  val secondary = MaterialTheme.colorScheme.secondary
  val statusColor =
    if (summary.status.equals("ACTIVE", ignoreCase = true)) primary
    else MaterialTheme.colorScheme.error

  Surface(
    modifier = modifier.fillMaxWidth().testTag("wallet_hero_card"),
    shape = RoundedCornerShape(26.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    tonalElevation = 2.dp,
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.linearGradient(
              colors =
                listOf(
                  primary.copy(alpha = 0.22f),
                  MaterialTheme.colorScheme.surfaceContainer,
                  secondary.copy(alpha = 0.12f),
                )
            )
          )
          .border(1.dp, primary.copy(alpha = 0.30f), RoundedCornerShape(26.dp))
    ) {
      // Subtle geometric background arcs
      Canvas(modifier = Modifier.matchParentSize()) {
        drawCircle(
          color = primary.copy(alpha = 0.08f),
          radius = size.minDimension * 0.65f,
          center = Offset(size.width * 0.92f, size.height * 0.12f),
        )
        drawCircle(
          color = secondary.copy(alpha = 0.08f),
          radius = size.minDimension * 0.40f,
          center = Offset(size.width * 0.1f, size.height * 0.95f),
        )
      }

      Column(modifier = Modifier.fillMaxWidth().padding(22.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = stringResource(R.string.wallet_balance_label),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                stringResource(
                  R.string.wallet_pkr_format,
                  WalletFormatters.formatAmount(summary.balancePkr),
                ),
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Bold,
            )
          }

          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(10.dp))
                .background(statusColor.copy(alpha = 0.15f))
                .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = stringResource(R.string.cd_balance_icon),
                tint = statusColor,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = summary.status.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = statusColor,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Reward points pill row
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(secondary.copy(alpha = 0.12f))
              .border(1.dp, secondary.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
              .padding(horizontal = 14.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Stars,
              contentDescription = null,
              tint = secondary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = stringResource(R.string.wallet_points_label),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text =
                  stringResource(
                    R.string.wallet_points_format,
                    WalletFormatters.formatAmount(summary.pointsBalance),
                  ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = stringResource(R.string.wallet_total_power),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text =
                stringResource(
                  R.string.wallet_pkr_format,
                  WalletFormatters.formatAmount(summary.balancePkr + summary.pointsBalance),
                ),
              style = MaterialTheme.typography.titleSmall,
              color = secondary,
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Button(
            onClick = onTopUpClick,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(50.dp).testTag("quick_topup_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.wallet_quick_topup),
              style = MaterialTheme.typography.labelLarge,
            )
          }

          Button(
            onClick = onPayClick,
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
            modifier =
              Modifier.weight(1f)
                .height(50.dp)
                .border(
                  1.dp,
                  MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                  RoundedCornerShape(14.dp),
                )
                .testTag("quick_pay_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.ShoppingBag,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.wallet_quick_pay),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text =
            "${stringResource(R.string.wallet_ledger_source)} · ${
              stringResource(
                R.string.wallet_last_synced,
                WalletFormatters.formatTimeOnly(summary.syncedAtEpochMs),
              )
            }",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun LedgerEntryRow(
  entry: LedgerEntryDto,
  modifier: Modifier = Modifier,
) {
  val isCredit = entry.type.equals("CREDIT", ignoreCase = true)
  val isRefund =
    entry.reason.contains("REFUND", ignoreCase = true) ||
      entry.referenceId.startsWith("REFUND", ignoreCase = true)
  val isPoints = entry.asset.equals("POINTS", ignoreCase = true)

  val accent =
    when {
      isRefund -> MaterialTheme.colorScheme.tertiary
      isPoints && isCredit -> MaterialTheme.colorScheme.secondary
      isCredit -> MaterialTheme.colorScheme.primary
      else -> MaterialTheme.colorScheme.error
    }

  val icon: ImageVector =
    when {
      isRefund -> Icons.Rounded.Replay
      isCredit -> Icons.Rounded.ArrowDownward
      else -> Icons.Rounded.ArrowUpward
    }

  val amountPrefix = if (isCredit) "+" else "−"
  val amountText =
    if (isPoints) "$amountPrefix${WalletFormatters.formatAmount(entry.amount)} pts"
    else "$amountPrefix PKR ${WalletFormatters.formatAmount(entry.amount)}"

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(MaterialTheme.colorScheme.surfaceContainer)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
        .padding(14.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier.size(40.dp)
          .clip(CircleShape)
          .background(accent.copy(alpha = 0.14f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = stringResource(R.string.cd_ledger_direction),
        tint = accent,
        modifier = Modifier.size(20.dp),
      )
    }

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = entry.reason,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        if (isRefund) {
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(6.dp))
                .background(accent.copy(alpha = 0.16f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
          ) {
            Text(
              text = stringResource(R.string.ledger_refund_badge),
              style = MaterialTheme.typography.labelSmall,
              color = accent,
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = stringResource(R.string.ledger_ref_prefix, entry.referenceId),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = WalletFormatters.formatTimestamp(entry.createdAtEpochMs),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
      )
    }

    Spacer(modifier = Modifier.width(10.dp))

    Column(horizontalAlignment = Alignment.End) {
      Text(
        text = amountText,
        style = MaterialTheme.typography.titleSmall,
        color = accent,
        fontWeight = FontWeight.Bold,
      )
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = entry.type.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun ApiRoutePill(method: String, route: String, modifier: Modifier = Modifier) {
  val accent =
    if (method.equals("GET", ignoreCase = true)) MaterialTheme.colorScheme.tertiary
    else MaterialTheme.colorScheme.primary
  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(8.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerLow)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
        .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = method.uppercase(),
      style = MaterialTheme.typography.labelSmall,
      color = accent,
      fontWeight = FontWeight.Bold,
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = route,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  body: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    tonalElevation = 1.dp,
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier =
          Modifier.size(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(24.dp),
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = body,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
