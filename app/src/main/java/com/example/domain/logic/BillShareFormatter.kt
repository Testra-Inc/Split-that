package com.example.domain.logic

import com.example.domain.model.Bill
import com.example.domain.model.BillSummary
import com.example.domain.model.ParticipantInvoice

object BillShareFormatter {

    fun formatIndividualInvoiceText(
        bill: Bill,
        invoice: ParticipantInvoice,
        summary: BillSummary
    ): String {
        val title = bill.restaurantName.trim().ifEmpty { "Restaurant Bill" }
        val builder = StringBuilder()
        builder.appendLine("split-that — $title")
        builder.appendLine("Invoice for: ${invoice.participantName}")
        builder.appendLine("────────────────────")
        for (line in invoice.lines) {
            val amountStr = if (line.unitPricePaise != null) {
                MoneyUtils.formatInr(line.lineTotalPaise)
            } else {
                "TBD"
            }
            builder.appendLine("• ${line.itemName} × ${line.quantity} = $amountStr")
        }
        builder.appendLine("────────────────────")
        builder.appendLine("Food Subtotal: ${MoneyUtils.formatInr(invoice.foodSubtotalPaise, alwaysShowDecimals = true)}")
        if (invoice.gstSharePaise != 0L) {
            builder.appendLine("GST Share: ${MoneyUtils.formatInr(invoice.gstSharePaise, alwaysShowDecimals = true)}")
        }
        if (invoice.otherChargesSharePaise != 0L) {
            builder.appendLine(
                "${summary.chargeLabel}: ${MoneyUtils.formatInr(invoice.otherChargesSharePaise, alwaysShowDecimals = true)}"
            )
        }
        builder.append(
            "Final Payable: ${MoneyUtils.formatInr(invoice.finalPayablePaise, alwaysShowDecimals = true)}"
        )
        return builder.toString()
    }

    fun formatFullBillSummaryText(bill: Bill, summary: BillSummary): String {
        val title = bill.restaurantName.trim().ifEmpty { "Restaurant Bill" }
        val builder = StringBuilder()
        builder.appendLine("split-that | $title")
        builder.appendLine("Order together. Split fairly.")
        builder.appendLine("════════════════════")
        builder.appendLine("Food Subtotal: ${MoneyUtils.formatInr(summary.foodSubtotalPaise, alwaysShowDecimals = true)}")
        if (summary.gstPaise != 0L) {
            builder.appendLine("GST: ${MoneyUtils.formatInr(summary.gstPaise, alwaysShowDecimals = true)}")
        }
        if (summary.otherChargesPaise != 0L) {
            builder.appendLine(
                "${summary.chargeLabel}: ${MoneyUtils.formatInr(summary.otherChargesPaise, alwaysShowDecimals = true)}"
            )
        }
        builder.appendLine(
            "Final Total: ${MoneyUtils.formatInr(summary.effectiveFinalAmountPaise, alwaysShowDecimals = true)}"
        )
        builder.appendLine("────────────────────")
        builder.appendLine("Individual Breakdown:")
        for (inv in summary.participantInvoices) {
            builder.appendLine(
                "• ${inv.participantName}: ${MoneyUtils.formatInr(inv.finalPayablePaise, alwaysShowDecimals = true)}"
            )
        }
        return builder.toString().trimEnd()
    }
}
