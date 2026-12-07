package com.example.domain.logic

import com.example.domain.model.Bill
import com.example.domain.model.ConsolidatedItem
import com.example.domain.model.ConsolidatedParticipantShare
import com.example.domain.model.OrderItem
import java.util.Locale

object OrderConsolidator {
    private val whitespaceRegex = Regex("\\s+")

    /**
     * Normalizes food item names so "Parotta", " parotta ", and "PAROTTA" group cleanly.
     */
    fun normalizeItemName(name: String): String {
        return name.trim().replace(whitespaceRegex, " ").lowercase(Locale.ROOT)
    }

    /**
     * Resolves the effective unit price for a specific order item.
     * Per-item override takes precedence over the shared unit price.
     */
    fun getEffectiveUnitPricePaise(bill: Bill, item: OrderItem): Long? {
        return item.overrideUnitPricePaise
            ?: bill.sharedPrices[item.normalizedKey]?.unitPricePaise
    }

    /**
     * Groups identical food items across all participants while retaining complete
     * individual ownership details for every order line.
     */
    fun consolidateOrders(bill: Bill): List<ConsolidatedItem> {
        val participantMap = bill.participants.associate { it.id to it.name }

        data class MutableGroup(
            val normalizedKey: String,
            val displayName: String,
            var totalQuantity: Int = 0,
            val sharedUnitPricePaise: Long?,
            var hasPriceOverrides: Boolean = false,
            var allPriced: Boolean = true,
            var totalCostPaise: Long = 0L,
            val breakdown: MutableList<ConsolidatedParticipantShare> = mutableListOf()
        )

        val groups = LinkedHashMap<String, MutableGroup>()

        for (item in bill.items) {
            val key = item.normalizedKey.ifBlank { normalizeItemName(item.name) }
            val sharedEntry = bill.sharedPrices[key]
            val effectiveUnitPrice = getEffectiveUnitPricePaise(bill, item)
            val isOverridden = item.overrideUnitPricePaise != null
            val lineTotalPaise = if (effectiveUnitPrice != null) {
                effectiveUnitPrice * item.quantity
            } else {
                0L
            }

            val group = groups.getOrPut(key) {
                MutableGroup(
                    normalizedKey = key,
                    displayName = sharedEntry?.displayName ?: item.name.trim(),
                    sharedUnitPricePaise = sharedEntry?.unitPricePaise
                )
            }

            group.totalQuantity += item.quantity
            if (isOverridden) group.hasPriceOverrides = true
            if (effectiveUnitPrice == null) group.allPriced = false
            group.totalCostPaise += lineTotalPaise

            group.breakdown.add(
                ConsolidatedParticipantShare(
                    orderItemId = item.id,
                    participantId = item.participantId,
                    participantName = participantMap[item.participantId] ?: "Unknown",
                    quantity = item.quantity,
                    effectiveUnitPricePaise = effectiveUnitPrice,
                    isOverridden = isOverridden,
                    lineTotalPaise = lineTotalPaise
                )
            )
        }

        return groups.values.map { g ->
            ConsolidatedItem(
                normalizedKey = g.normalizedKey,
                displayName = g.displayName,
                totalQuantity = g.totalQuantity,
                sharedUnitPricePaise = g.sharedUnitPricePaise,
                hasPriceOverrides = g.hasPriceOverrides,
                allPriced = g.allPriced,
                totalCostPaise = g.totalCostPaise,
                breakdown = g.breakdown.toList()
            )
        }
    }
}
