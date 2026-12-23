package com.example.wallet

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WalletFormatters {
  private val numberFormat: NumberFormat
    get() = NumberFormat.getIntegerInstance(Locale.US)

  fun formatAmount(amount: Long): String = numberFormat.format(amount)

  fun formatTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return "—"
    return SimpleDateFormat("dd MMM, HH:mm:ss", Locale.getDefault()).format(Date(epochMs))
  }

  fun formatTimeOnly(epochMs: Long): String {
    if (epochMs <= 0L) return "—"
    return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(epochMs))
  }
}
