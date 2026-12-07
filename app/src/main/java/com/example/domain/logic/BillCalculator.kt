package com.example.domain.logic

import com.example.domain.model.Bill
import com.example.domain.model.BillSummary
import com.example.domain.model.ChargeSplitMethod
import com.example.domain.model.ChargeType
import com.example.domain.model.IndividualInvoiceLine
import com.example.domain.model.ParticipantInvoice
import kotlin.math.abs
import kotlin.math.floor

data class DistributionSlot(
    val id: String,
    val weight: Long,
    val tieBreakerSubtotal: Long,
    val originalIndex: Int
)

data class DistributionResult(
    val allocatedPaise: Long,
    val exactPaise: Double
)

object BillCalculator {

    /**
     * Distributes an integer paise amount across participants using Hamilton's Largest
     * Remainder Method. Guarantees sum(allocatedPaise) == totalPaise for positive charges
     * and negative discounts alike.
     */
    fun distributePaise(
        totalPaise: Long,
        slots: List<DistributionSlot>
    ): Map<String, DistributionResult> {
        if (slots.isEmpty()) return emptyMap()

        if (totalPaise == 0L) {
            return slots.associate { it.id to DistributionResult(0L, 0.0) }
        }

        val sign = if (totalPaise < 0L) -1L else 1L
        val absTotal = abs(totalPaise)

        val totalWeight = slots.sumOf { it.weight.coerceAtLeast(0L) }
        val useEqualFallback = totalWeight <= 0L
        val denominator = if (useEqualFallback) slots.size.toDouble() else totalWeight.toDouble()

        data class WorkingSlot(
            val slot: DistributionSlot,
            val exactAbs: Double,
            val baseAbs: Long,
            val remainder: Double,
            var extra: Long = 0L
        )

        val working = slots.map { s ->
            val effectiveWeight = if (useEqualFallback) 1.0 else s.weight.coerceAtLeast(0L).toDouble()
            val exactAbs = (absTotal.toDouble() * effectiveWeight) / denominator
            val baseAbs = floor(exactAbs).toLong()
            val remainder = exactAbs - baseAbs.toDouble()
            WorkingSlot(
                slot = s,
                exactAbs = exactAbs,
                baseAbs = baseAbs,
                remainder = remainder
            )
        }

        val allocatedBase = working.sumOf { it.baseAbs }
        val remainingPaise = (absTotal - allocatedBase).toInt()

        val ranked = working.sortedWith { a, b ->
            when {
                abs(b.remainder - a.remainder) > 1e-12 -> b.remainder.compareTo(a.remainder)
                b.slot.tieBreakerSubtotal != a.slot.tieBreakerSubtotal ->
                    b.slot.tieBreakerSubtotal.compareTo(a.slot.tieBreakerSubtotal)
                else -> a.slot.originalIndex.compareTo(b.slot.originalIndex)
            }
        }

        for (i in 0 until remainingPaise) {
            ranked[i % ranked.size].extra += 1L
        }

        return working.associate { w ->
            w.slot.id to DistributionResult(
                allocatedPaise = sign * (w.baseAbs + w.extra),
                exactPaise = sign.toDouble() * w.exactAbs
            )
        }
    }

    fun getChargeLabel(chargeType: ChargeType, customLabel: String = ""): String {
        return when (chargeType) {
            ChargeType.GST -> "GST"
            ChargeType.SERVICE_CHARGE -> "Service Charge"
            ChargeType.PACKAGING_DELIVERY -> "Delivery & Packaging"
            ChargeType.OTHER -> customLabel.trim().ifEmpty { "Other Charges" }
            ChargeType.UNCONFIRMED -> "Unconfirmed Additional Charges"
        }
    }

    /**
     * Computes consolidated items, individual itemized invoices, GST / additional charge
     * allocation, and exact final invoice reconciliation.
     */
    fun calculateBillSummary(bill: Bill): BillSummary {
        val consolidatedItems = OrderConsolidator.consolidateOrders(bill)

        val linesMap = LinkedHashMap<String, MutableList<IndividualInvoiceLine>>()
        val subtotalMap = LinkedHashMap<String, Long>()
        val unitsMap = LinkedHashMap<String, Int>()
        val unpricedMap = LinkedHashMap<String, Int>()

        for (p in bill.participants) {
            linesMap[p.id] = mutableListOf()
            subtotalMap[p.id] = 0L
            unitsMap[p.id] = 0
            unpricedMap[p.id] = 0
        }

        var totalItemUnits = 0
        var unpricedItemCount = 0

        for (item in bill.items) {
            val unitPricePaise = OrderConsolidator.getEffectiveUnitPricePaise(bill, item)
            val isOverridden = item.overrideUnitPricePaise != null
            val lineTotalPaise = if (unitPricePaise != null) unitPricePaise * item.quantity else 0L

            totalItemUnits += item.quantity
            if (unitPricePaise == null) {
                unpricedItemCount += 1
                unpricedMap[item.participantId] = (unpricedMap[item.participantId] ?: 0) + 1
            }

            linesMap[item.participantId]?.let { lines ->
                lines.add(
                    IndividualInvoiceLine(
                        orderItemId = item.id,
                        itemName = bill.sharedPrices[item.normalizedKey]?.displayName ?: item.name,
                        normalizedKey = item.normalizedKey,
                        quantity = item.quantity,
                        unitPricePaise = unitPricePaise,
                        isOverridden = isOverridden,
                        lineTotalPaise = lineTotalPaise
                    )
                )
                subtotalMap[item.participantId] = (subtotalMap[item.participantId] ?: 0L) + lineTotalPaise
                unitsMap[item.participantId] = (unitsMap[item.participantId] ?: 0) + item.quantity
            }
        }

        val foodSubtotalPaise = subtotalMap.values.sum()

        val charges = bill.charges
        val actualFinalAmount = charges.actualFinalAmountPaise
        val manualGst = charges.manualGstPaise

        var gstPaise = 0L
        var otherChargesPaise = 0L
        var unconfirmedDifferencePaise = 0L
        var effectiveFinalAmountPaise = foodSubtotalPaise

        val actualInvoiceEntered = actualFinalAmount != null
        val hasManualGst = manualGst != null

        if (actualFinalAmount != null) {
            effectiveFinalAmountPaise = actualFinalAmount
            val differencePaise = actualFinalAmount - foodSubtotalPaise

            if (manualGst != null) {
                gstPaise = manualGst
                otherChargesPaise = differencePaise - manualGst
                if (otherChargesPaise != 0L && charges.confirmedChargeType == ChargeType.UNCONFIRMED) {
                    unconfirmedDifferencePaise = otherChargesPaise
                }
            } else if (charges.confirmedChargeType == ChargeType.GST) {
                gstPaise = differencePaise
                otherChargesPaise = 0L
            } else {
                gstPaise = 0L
                otherChargesPaise = differencePaise
                if (charges.confirmedChargeType == ChargeType.UNCONFIRMED) {
                    unconfirmedDifferencePaise = differencePaise
                }
            }
        } else if (manualGst != null) {
            gstPaise = manualGst
            otherChargesPaise = 0L
            effectiveFinalAmountPaise = foodSubtotalPaise + manualGst
        }

        val totalAdditionalChargesPaise = gstPaise + otherChargesPaise
        val isChargeConfirmed =
            totalAdditionalChargesPaise == 0L ||
                charges.confirmedChargeType != ChargeType.UNCONFIRMED ||
                (hasManualGst && otherChargesPaise == 0L)

        val slots = bill.participants.mapIndexed { index, p ->
            val subtotal = subtotalMap[p.id] ?: 0L
            DistributionSlot(
                id = p.id,
                weight = if (charges.splitMethod == ChargeSplitMethod.PROPORTIONAL) subtotal else 1L,
                tieBreakerSubtotal = subtotal,
                originalIndex = index
            )
        }

        val gstDistribution = distributePaise(gstPaise, slots)
        val otherDistribution = distributePaise(otherChargesPaise, slots)

        val participantInvoices = bill.participants.map { p ->
            val foodSub = subtotalMap[p.id] ?: 0L
            val gstRes = gstDistribution[p.id] ?: DistributionResult(0L, 0.0)
            val otherRes = otherDistribution[p.id] ?: DistributionResult(0L, 0.0)

            val totalAdditional = gstRes.allocatedPaise + otherRes.allocatedPaise
            val exactAdditional = gstRes.exactPaise + otherRes.exactPaise
            val roundingAdjustment = totalAdditional.toDouble() - exactAdditional

            ParticipantInvoice(
                participantId = p.id,
                participantName = p.name,
                lines = linesMap[p.id]?.toList() ?: emptyList(),
                totalItemUnits = unitsMap[p.id] ?: 0,
                foodSubtotalPaise = foodSub,
                gstSharePaise = gstRes.allocatedPaise,
                otherChargesSharePaise = otherRes.allocatedPaise,
                totalAdditionalSharePaise = totalAdditional,
                exactAdditionalSharePaise = exactAdditional,
                roundingAdjustmentPaise = roundingAdjustment,
                finalPayablePaise = foodSub + totalAdditional,
                unpricedItemCount = unpricedMap[p.id] ?: 0
            )
        }

        val sumOfIndividualPayablesPaise = participantInvoices.sumOf { it.finalPayablePaise }
        val reconciledExactly = if (bill.participants.isEmpty()) {
            effectiveFinalAmountPaise == 0L
        } else {
            sumOfIndividualPayablesPaise == effectiveFinalAmountPaise
        }

        return BillSummary(
            foodSubtotalPaise = foodSubtotalPaise,
            gstPaise = gstPaise,
            otherChargesPaise = otherChargesPaise,
            totalAdditionalChargesPaise = totalAdditionalChargesPaise,
            unconfirmedDifferencePaise = unconfirmedDifferencePaise,
            effectiveFinalAmountPaise = effectiveFinalAmountPaise,
            actualInvoiceEntered = actualInvoiceEntered,
            chargeLabel = getChargeLabel(charges.confirmedChargeType, charges.customChargeLabel),
            isChargeConfirmed = isChargeConfirmed,
            totalParticipants = bill.participants.size,
            totalUniqueItems = consolidatedItems.size,
            totalItemUnits = totalItemUnits,
            unpricedItemCount = unpricedItemCount,
            isPricingComplete = bill.items.isNotEmpty() && unpricedItemCount == 0,
            consolidatedItems = consolidatedItems,
            participantInvoices = participantInvoices,
            sumOfIndividualPayablesPaise = sumOfIndividualPayablesPaise,
            reconciledExactly = reconciledExactly
        )
    }
}
