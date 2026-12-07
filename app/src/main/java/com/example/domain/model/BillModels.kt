package com.example.domain.model

enum class BillStatus(val label: String) {
    DRAFT("Draft"),
    PENDING("Pending"),
    FINALIZED("Finalized")
}

enum class ChargeType(val label: String) {
    UNCONFIRMED("Unconfirmed Additional Charges"),
    GST("GST"),
    SERVICE_CHARGE("Service Charge"),
    PACKAGING_DELIVERY("Delivery & Packaging"),
    OTHER("Other Charges")
}

enum class ChargeSplitMethod(val label: String) {
    EQUAL("Equal Split"),
    PROPORTIONAL("Proportional")
}

data class Participant(
    val id: String,
    val name: String
)

data class OrderItem(
    val id: String,
    val participantId: String,
    val name: String,
    val normalizedKey: String,
    val quantity: Int,
    val overrideUnitPricePaise: Long? = null
)

data class SharedItemPrice(
    val normalizedKey: String,
    val displayName: String,
    val unitPricePaise: Long? = null
)

data class AdditionalChargeConfig(
    val actualFinalAmountPaise: Long? = null,
    val manualGstPaise: Long? = null,
    val confirmedChargeType: ChargeType = ChargeType.UNCONFIRMED,
    val customChargeLabel: String = "",
    val splitMethod: ChargeSplitMethod = ChargeSplitMethod.EQUAL
)

data class Bill(
    val id: String,
    val restaurantName: String = "",
    val notes: String = "",
    val status: BillStatus = BillStatus.DRAFT,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val participants: List<Participant> = emptyList(),
    val items: List<OrderItem> = emptyList(),
    val sharedPrices: Map<String, SharedItemPrice> = emptyMap(),
    val charges: AdditionalChargeConfig = AdditionalChargeConfig()
)

data class ConsolidatedParticipantShare(
    val orderItemId: String,
    val participantId: String,
    val participantName: String,
    val quantity: Int,
    val effectiveUnitPricePaise: Long?,
    val isOverridden: Boolean,
    val lineTotalPaise: Long
)

data class ConsolidatedItem(
    val normalizedKey: String,
    val displayName: String,
    val totalQuantity: Int,
    val sharedUnitPricePaise: Long?,
    val hasPriceOverrides: Boolean,
    val allPriced: Boolean,
    val totalCostPaise: Long,
    val breakdown: List<ConsolidatedParticipantShare>
)

data class IndividualInvoiceLine(
    val orderItemId: String,
    val itemName: String,
    val normalizedKey: String,
    val quantity: Int,
    val unitPricePaise: Long?,
    val isOverridden: Boolean,
    val lineTotalPaise: Long
)

data class ParticipantInvoice(
    val participantId: String,
    val participantName: String,
    val lines: List<IndividualInvoiceLine>,
    val totalItemUnits: Int,
    val foodSubtotalPaise: Long,
    val gstSharePaise: Long,
    val otherChargesSharePaise: Long,
    val totalAdditionalSharePaise: Long,
    val exactAdditionalSharePaise: Double,
    val roundingAdjustmentPaise: Double,
    val finalPayablePaise: Long,
    val unpricedItemCount: Int
)

data class BillSummary(
    val foodSubtotalPaise: Long,
    val gstPaise: Long,
    val otherChargesPaise: Long,
    val totalAdditionalChargesPaise: Long,
    val unconfirmedDifferencePaise: Long,
    val effectiveFinalAmountPaise: Long,
    val actualInvoiceEntered: Boolean,
    val chargeLabel: String,
    val isChargeConfirmed: Boolean,
    val totalParticipants: Int,
    val totalUniqueItems: Int,
    val totalItemUnits: Int,
    val unpricedItemCount: Int,
    val isPricingComplete: Boolean,
    val consolidatedItems: List<ConsolidatedItem>,
    val participantInvoices: List<ParticipantInvoice>,
    val sumOfIndividualPayablesPaise: Long,
    val reconciledExactly: Boolean
)
