package com.example.domain.logic

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object MoneyUtils {
    private val indianLocale = Locale("en", "IN")

    /**
     * Parses a user-entered rupee string (e.g., "372.75" or "₹15") into integer paise.
     * Returns null if blank or invalid.
     */
    fun rupeesToPaise(input: String?): Long? {
        if (input == null) return null
        val cleaned = input.trim().replace("₹", "").replace(",", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toDoubleOrNull() ?: return null
        if (!parsed.isFinite()) return null
        return (parsed * 100.0).roundToLong()
    }

    /**
     * Formats integer paise into Indian Rupee format (e.g., ₹198.88 or ₹190).
     */
    fun formatInr(paise: Long, alwaysShowDecimals: Boolean = false): String {
        val isNegative = paise < 0L
        val absPaise = abs(paise)
        val rupees = absPaise / 100.0
        val hasDecimals = absPaise % 100L != 0L
        val showDecimals = alwaysShowDecimals || hasDecimals

        val formatter = NumberFormat.getNumberInstance(indianLocale).apply {
            minimumFractionDigits = if (showDecimals) 2 else 0
            maximumFractionDigits = 2
            isGroupingUsed = true
        }
        val formatted = formatter.format(rupees)
        return if (isNegative) "-₹$formatted" else "₹$formatted"
    }

    /**
     * Formats integer paise for editable numeric text fields without currency symbol or commas.
     */
    fun paiseToInputString(paise: Long?): String {
        if (paise == null) return ""
        return if (paise % 100L == 0L) {
            (paise / 100L).toString()
        } else {
            String.format(Locale.US, "%.2f", paise / 100.0)
        }
    }
}
