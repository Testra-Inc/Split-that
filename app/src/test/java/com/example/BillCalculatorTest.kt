package com.example

import com.example.domain.logic.BillCalculator
import com.example.domain.logic.BillMutations
import com.example.domain.logic.MoneyUtils
import com.example.domain.model.Bill
import com.example.domain.model.ChargeSplitMethod
import com.example.domain.model.ChargeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BillCalculatorTest {

    private fun buildRahulSumitBill(): Bill {
        var bill = BillMutations.createEmptyBill("Malabar Spice")
        bill = BillMutations.addParticipant(bill, "Rahul")
        bill = BillMutations.addParticipant(bill, "Sumit")
        val rahul = bill.participants[0]
        val sumit = bill.participants[1]

        bill = BillMutations.addOrderItem(bill, rahul.id, "Mint Lime", 1, 4000L)
        bill = BillMutations.addOrderItem(bill, rahul.id, "Parotta", 2, 1500L)
        bill = BillMutations.addOrderItem(bill, rahul.id, "Chicken Curry", 1, 12000L)

        bill = BillMutations.addOrderItem(bill, sumit.id, "Lime Tea", 1, 2000L)
        bill = BillMutations.addOrderItem(bill, sumit.id, "  parotta ", 3, null)
        bill = BillMutations.addOrderItem(bill, sumit.id, "Paneer Curry", 1, 10000L)
        return bill
    }

    @Test
    fun consolidatesIdenticalItemsWhilePreservingOwnership() {
        val bill = buildRahulSumitBill()
        val summary = BillCalculator.calculateBillSummary(bill)

        val parotta = summary.consolidatedItems.firstOrNull { it.normalizedKey == "parotta" }
        assertNotNull(parotta)
        assertEquals(5, parotta!!.totalQuantity)
        assertEquals(7500L, parotta.totalCostPaise)
        assertEquals(2, parotta.breakdown.size)
        assertEquals(2, parotta.breakdown.first { it.participantName == "Rahul" }.quantity)
        assertEquals(3, parotta.breakdown.first { it.participantName == "Sumit" }.quantity)

        assertEquals(35500L, summary.foodSubtotalPaise)
        assertEquals(9, summary.totalItemUnits)
        assertTrue(summary.isPricingComplete)
    }

    @Test
    fun reconcilesEqualGstSplitWithExactPaiseRounding() {
        var bill = buildRahulSumitBill()
        bill = BillMutations.updateBillCharges(
            bill,
            actualFinalAmountPaise = 37275L,
            confirmedChargeType = ChargeType.GST,
            splitMethod = ChargeSplitMethod.EQUAL
        )

        val summary = BillCalculator.calculateBillSummary(bill)
        assertEquals(1775L, summary.gstPaise)
        assertTrue(summary.reconciledExactly)
        assertEquals(37275L, summary.sumOfIndividualPayablesPaise)

        val rahulInv = summary.participantInvoices.first { it.participantName == "Rahul" }
        val sumitInv = summary.participantInvoices.first { it.participantName == "Sumit" }

        assertEquals(19000L, rahulInv.foodSubtotalPaise)
        assertEquals(888L, rahulInv.gstSharePaise)
        assertEquals(19888L, rahulInv.finalPayablePaise)

        assertEquals(16500L, sumitInv.foodSubtotalPaise)
        assertEquals(887L, sumitInv.gstSharePaise)
        assertEquals(17387L, sumitInv.finalPayablePaise)
    }

    @Test
    fun neverSilentlyAssumesDifferenceIsGstBeforeConfirmation() {
        var bill = buildRahulSumitBill()
        bill = BillMutations.updateBillCharges(bill, actualFinalAmountPaise = 37275L)

        val summary = BillCalculator.calculateBillSummary(bill)
        assertFalse(summary.isChargeConfirmed)
        assertEquals(0L, summary.gstPaise)
        assertEquals(1775L, summary.unconfirmedDifferencePaise)
        assertEquals("Unconfirmed Additional Charges", summary.chargeLabel)
    }

    @Test
    fun distributesGstProportionallyAndMatchesInvoiceExactly() {
        var bill = buildRahulSumitBill()
        bill = BillMutations.updateBillCharges(
            bill,
            actualFinalAmountPaise = 37275L,
            confirmedChargeType = ChargeType.GST,
            splitMethod = ChargeSplitMethod.PROPORTIONAL
        )

        val summary = BillCalculator.calculateBillSummary(bill)
        val rahulInv = summary.participantInvoices.first { it.participantName == "Rahul" }
        val sumitInv = summary.participantInvoices.first { it.participantName == "Sumit" }

        assertEquals(950L, rahulInv.gstSharePaise)
        assertEquals(825L, sumitInv.gstSharePaise)
        assertEquals(37275L, summary.sumOfIndividualPayablesPaise)
        assertTrue(summary.reconciledExactly)
    }

    @Test
    fun handlesThreeWayOddRoundingDifferencesExactly() {
        var bill = BillMutations.createEmptyBill("Cafe 3")
        bill = BillMutations.addParticipant(bill, "A")
        bill = BillMutations.addParticipant(bill, "B")
        bill = BillMutations.addParticipant(bill, "C")
        for (p in bill.participants) {
            bill = BillMutations.addOrderItem(bill, p.id, "Coffee", 1, 10000L)
        }
        bill = BillMutations.updateBillCharges(
            bill,
            actualFinalAmountPaise = 31000L,
            confirmedChargeType = ChargeType.GST,
            splitMethod = ChargeSplitMethod.EQUAL
        )

        val summary = BillCalculator.calculateBillSummary(bill)
        assertTrue(summary.reconciledExactly)
        assertEquals(31000L, summary.sumOfIndividualPayablesPaise)
        assertEquals(listOf(334L, 333L, 333L), summary.participantInvoices.map { it.gstSharePaise })
    }

    @Test
    fun handlesSingleParticipantBill() {
        var bill = BillMutations.createEmptyBill("Solo Lunch")
        bill = BillMutations.addParticipant(bill, "Anjali")
        bill = BillMutations.addOrderItem(bill, bill.participants[0].id, "Biryani", 1, 22000L)
        bill = BillMutations.updateBillCharges(
            bill,
            actualFinalAmountPaise = 23100L,
            confirmedChargeType = ChargeType.GST
        )

        val summary = BillCalculator.calculateBillSummary(bill)
        assertEquals(23100L, summary.participantInvoices[0].finalPayablePaise)
        assertTrue(summary.reconciledExactly)
    }

    @Test
    fun recalculatesOnQuantityEditAndPriceOverride() {
        var bill = buildRahulSumitBill()
        val rahul = bill.participants.first { it.name == "Rahul" }
        val rahulParotta = bill.items.first {
            it.participantId == rahul.id && it.normalizedKey == "parotta"
        }

        // Rahul orders 1 more Parotta (2 -> 3)
        bill = BillMutations.updateOrderItemQuantity(bill, rahulParotta.id, 3)
        var summary = BillCalculator.calculateBillSummary(bill)
        assertEquals(6, summary.consolidatedItems.first { it.normalizedKey == "parotta" }.totalQuantity)
        assertEquals(37000L, summary.foodSubtotalPaise)

        // Override Rahul's Parotta unit price to ₹20
        bill = BillMutations.setOrderItemPriceOverride(bill, rahulParotta.id, 2000L)
        summary = BillCalculator.calculateBillSummary(bill)
        val rahulInv = summary.participantInvoices.first { it.participantId == rahul.id }
        assertEquals(22000L, rahulInv.foodSubtotalPaise)
    }

    @Test
    fun tracksMissingPricesAndUpdatesWhenSharedPriceSet() {
        var bill = BillMutations.createEmptyBill("Draft")
        bill = BillMutations.addParticipant(bill, "Rahul")
        bill = BillMutations.addOrderItem(bill, bill.participants[0].id, "Masala Dosa", 2, null)

        var summary = BillCalculator.calculateBillSummary(bill)
        assertFalse(summary.isPricingComplete)
        assertEquals(1, summary.unpricedItemCount)
        assertEquals(0L, summary.foodSubtotalPaise)

        bill = BillMutations.setSharedItemPrice(bill, "masala dosa", 8000L)
        summary = BillCalculator.calculateBillSummary(bill)
        assertTrue(summary.isPricingComplete)
        assertEquals(16000L, summary.foodSubtotalPaise)
    }

    @Test
    fun formatsIndianRupeesAccurately() {
        assertEquals("₹190", MoneyUtils.formatInr(19000L))
        assertEquals("₹198.88", MoneyUtils.formatInr(19888L))
        assertEquals("₹190.00", MoneyUtils.formatInr(19000L, alwaysShowDecimals = true))
        assertEquals(37275L, MoneyUtils.rupeesToPaise("372.75"))
    }
}
