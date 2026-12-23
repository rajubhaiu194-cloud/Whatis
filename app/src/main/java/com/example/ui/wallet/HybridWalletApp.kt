package com.example.ui.wallet

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.wallet.WalletTab
import com.example.wallet.WalletViewModel

private data class NavItem(
  val tab: WalletTab,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val navItems =
  listOf(
    NavItem(
      tab = WalletTab.HOME,
      labelRes = R.string.nav_wallet,
      selectedIcon = Icons.Rounded.AccountBalanceWallet,
      unselectedIcon = Icons.Outlined.AccountBalanceWallet,
      testTag = "nav_wallet",
    ),
    NavItem(
      tab = WalletTab.TOP_UP,
      labelRes = R.string.nav_topup,
      selectedIcon = Icons.Rounded.AddCard,
      unselectedIcon = Icons.Outlined.AddCard,
      testTag = "nav_topup",
    ),
    NavItem(
      tab = WalletTab.PAY,
      labelRes = R.string.nav_pay,
      selectedIcon = Icons.Rounded.ShoppingBag,
      unselectedIcon = Icons.Outlined.ShoppingBag,
      testTag = "nav_pay",
    ),
    NavItem(
      tab = WalletTab.LEDGER,
      labelRes = R.string.nav_ledger,
      selectedIcon = Icons.Rounded.ReceiptLong,
      unselectedIcon = Icons.Outlined.ReceiptLong,
      testTag = "nav_ledger",
    ),
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HybridWalletApp(
  viewModel: WalletViewModel,
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(uiState.snackbarMessage) {
    val msg = uiState.snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearSnackbar()
  }

  // Return to Wallet Home on system back when viewing a secondary tab.
  BackHandler(enabled = uiState.currentTab != WalletTab.HOME) {
    viewModel.selectTab(WalletTab.HOME)
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val useRail = maxWidth >= 760.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        TopAppBar(
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
              titleContentColor = MaterialTheme.colorScheme.onBackground,
            ),
          title = {
            Column {
              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
              )
              Text(
                text = stringResource(R.string.app_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
          actions = {
            EnvironmentBadge(
              mode = uiState.config.mode,
              isRemote = uiState.config.useRemoteApi,
              onClick = { viewModel.setEnvSheetVisible(true) },
            )
            Spacer(modifier = Modifier.width(2.dp))
            IconButton(
              onClick = { viewModel.refreshSummary(showToast = true) },
              enabled = !uiState.isLoadingSummary,
              modifier = Modifier.testTag("refresh_wallet_button"),
            ) {
              if (uiState.isLoadingSummary) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.primary,
                )
              } else {
                Icon(
                  imageVector = Icons.Rounded.Refresh,
                  contentDescription = stringResource(R.string.wallet_refresh_cd),
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          },
        )
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ) {
            navItems.forEach { item ->
              val selected = uiState.currentTab == item.tab
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectTab(item.tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = stringResource(item.labelRes),
                  )
                },
                label = { Text(stringResource(item.labelRes)) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        verticalAlignment = Alignment.Top,
      ) {
        if (useRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ) {
            navItems.forEach { item ->
              val selected = uiState.currentTab == item.tab
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(item.tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = stringResource(item.labelRes),
                  )
                },
                label = { Text(stringResource(item.labelRes)) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }

        Crossfade(
          targetState = uiState.currentTab,
          label = "wallet_tab_transition",
          modifier = Modifier.weight(1f),
        ) { tab ->
          when (tab) {
            WalletTab.HOME ->
              WalletHomeScreen(
                uiState = uiState,
                onNavigateTopUp = { viewModel.selectTab(WalletTab.TOP_UP) },
                onNavigatePay = { viewModel.selectTab(WalletTab.PAY) },
                onNavigateLedger = { viewModel.selectTab(WalletTab.LEDGER) },
                onSelectPendingIntent = viewModel::selectPendingIntent,
              )
            WalletTab.TOP_UP ->
              TopUpScreen(
                uiState = uiState,
                onSelectProvider = viewModel::selectProvider,
                onAmountChange = viewModel::updateTopUpAmount,
                onQuickAmount = viewModel::setQuickTopUpAmount,
                onCreateIntent = viewModel::createTopUpIntent,
                onConfirmWebhook = { viewModel.confirmIntentViaWebhook() },
              )
            WalletTab.PAY ->
              CheckoutPayScreen(
                uiState = uiState,
                onOrderIdChange = viewModel::updateOrderId,
                onRegenerateOrderId = viewModel::regenerateOrderId,
                onDescriptionChange = viewModel::updateOrderDescription,
                onAmountChange = viewModel::updateOrderAmount,
                onPointsChange = viewModel::updatePointsToApply,
                onApplyMaxPoints = viewModel::applyMaxPoints,
                onToggleSimulateFailure = viewModel::toggleSimulateFailure,
                onSubmitCheckout = viewModel::submitCheckout,
              )
            WalletTab.LEDGER ->
              LedgerHistoryScreen(
                uiState = uiState,
                onSelectFilter = viewModel::selectLedgerFilter,
              )
          }
        }
      }
    }

    if (uiState.showEnvSheet) {
      EnvironmentConfigSheet(
        config = uiState.config,
        errorMessage = uiState.envError,
        onDismiss = { viewModel.setEnvSheetVisible(false) },
        onApply = viewModel::applyBackendConfig,
        onResetSandbox = viewModel::resetSandboxLedger,
      )
    }
  }
}
