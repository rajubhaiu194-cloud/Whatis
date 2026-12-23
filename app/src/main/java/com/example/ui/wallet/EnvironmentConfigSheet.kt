package com.example.ui.wallet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.wallet.model.BackendConfig
import com.example.wallet.model.EnvironmentMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnvironmentConfigSheet(
  config: BackendConfig,
  errorMessage: String?,
  onDismiss: () -> Unit,
  onApply: (EnvironmentMode, Boolean, String, String, String) -> Unit,
  onResetSandbox: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedMode by remember(config) { mutableStateOf(config.mode) }
  var useRemote by remember(config) { mutableStateOf(config.useRemoteApi) }
  var baseUrl by remember(config) { mutableStateOf(config.baseUrl) }
  var userId by remember(config) { mutableStateOf(config.userId) }
  var bearerToken by remember(config) { mutableStateOf(config.bearerToken) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column {
        Text(
          text = stringResource(R.string.env_sheet_title),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = stringResource(R.string.env_sheet_subtitle),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Environment chips
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilterChip(
          selected = selectedMode == EnvironmentMode.SANDBOX,
          onClick = { selectedMode = EnvironmentMode.SANDBOX },
          label = { Text(stringResource(R.string.env_sandbox)) },
          modifier = Modifier.testTag("env_chip_sandbox"),
        )
        FilterChip(
          selected = selectedMode == EnvironmentMode.PRODUCTION,
          onClick = {
            selectedMode = EnvironmentMode.PRODUCTION
            useRemote = true
          },
          label = { Text(stringResource(R.string.env_production)) },
          modifier = Modifier.testTag("env_chip_prod"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text =
              stringResource(
                if (useRemote) R.string.env_mode_remote_title
                else R.string.env_mode_sandbox_title
              ),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              stringResource(
                if (useRemote) R.string.env_mode_remote_desc
                else R.string.env_mode_sandbox_desc
              ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = useRemote,
          onCheckedChange = { useRemote = it },
          modifier = Modifier.testTag("env_remote_switch"),
        )
      }

      OutlinedTextField(
        value = userId,
        onValueChange = { userId = it },
        label = { Text(stringResource(R.string.env_user_id_label)) },
        singleLine = true,
        textStyle = MaterialTheme.typography.labelMedium,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("env_user_id_input"),
      )

      if (useRemote) {
        OutlinedTextField(
          value = baseUrl,
          onValueChange = { baseUrl = it },
          label = { Text(stringResource(R.string.env_backend_url_label)) },
          placeholder = { Text(stringResource(R.string.env_backend_url_hint)) },
          singleLine = true,
          textStyle = MaterialTheme.typography.labelMedium,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("env_url_input"),
        )

        OutlinedTextField(
          value = bearerToken,
          onValueChange = { bearerToken = it },
          label = { Text(stringResource(R.string.env_bearer_token_label)) },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          textStyle = MaterialTheme.typography.labelMedium,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("env_token_input"),
        )
      }

      if (errorMessage != null) {
        Text(
          text = errorMessage,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Button(
        onClick = { onApply(selectedMode, useRemote, baseUrl, userId, bearerToken) },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("env_apply_button"),
      ) {
        Text(stringResource(R.string.env_save_button))
      }

      if (!useRemote) {
        OutlinedButton(
          onClick = onResetSandbox,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("env_reset_sandbox_button"),
        ) {
          Text(stringResource(R.string.env_reset_sandbox))
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Text(
        text = stringResource(R.string.env_routes_title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      ApiRoutePill("GET", "/api/wallet/summary?userId=...", modifier = Modifier.fillMaxWidth())
      ApiRoutePill("POST", "/api/wallet/topup-intent", modifier = Modifier.fillMaxWidth())
      ApiRoutePill("POST", "/api/webhooks/payments/:provider", modifier = Modifier.fillMaxWidth())
      ApiRoutePill("POST", "/api/checkout/pay", modifier = Modifier.fillMaxWidth())

      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = stringResource(R.string.env_webhook_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
