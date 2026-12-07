package com.example.domain.logic

import com.example.domain.model.AdditionalChargeConfig
import com.example.domain.model.Bill
import com.example.domain.model.BillStatus
import com.example.domain.model.ChargeSplitMethod
import com.example.domain.model.ChargeType
import com.example.domain.model.OrderItem
import com.example.domain.model.Participant
import com.example.domain.model.SharedItemPrice
import java.util.UUID

object BillMutations {

    private fun newId(): String = UUID.randomUUID().toString()

    private fun touch(bill: Bill): Bill = bill.copy(updatedAtMillis = System.currentTimeMillis())

    fun createEmptyBill(restaurantName: String = ""): Bill {
        val now = System.currentTimeMillis()
        return Bill(
            id = newId(),
            restaurantName = restaurantName,
            notes = "",
            status = BillStatus.DRAFT,
            createdAtMillis = now,
            updatedAtMillis = now
        )
    }

    fun duplicateBill(source: Bill): Bill {
        val now = System.currentTimeMillis()
        val participantIdMap = LinkedHashMap<String, String>()
        val newParticipants = source.participants.map { p ->
            val mappedId = newId()
            participantIdMap[p.id] = mappedId
            Participant(id = mappedId, name = p.name)
        }
        val newItems = source.items.map { item ->
            item.copy(
                id = newId(),
                participantId = participantIdMap[item.participantId] ?: item.participantId
            )
        }
        val copiedName = if (source.restaurantName.isNotBlank()) {
            "${source.restaurantName.trim()} (Copy)"
        } else {
            "Copied Bill"
        }
        return source.copy(
            id = newId(),
            restaurantName = copiedName,
            status = BillStatus.DRAFT,
            createdAtMillis = now,
            updatedAtMillis = now,
            participants = newParticipants,
            items = newItems,
            sharedPrices = source.sharedPrices.toMap(),
            charges = source.charges.copy()
        )
    }

    fun setParticipantCount(bill: Bill, count: Int): Bill {
        val safeCount = count.coerceIn(0, 50)
        val current = bill.participants.toMutableList()

        return when {
            safeCount > current.size -> {
                for (i in current.size until safeCount) {
                    current.add(Participant(id = newId(), name = "Person ${i + 1}"))
                }
                touch(bill.copy(participants = current))
            }
            safeCount < current.size -> {
                val kept = current.take(safeCount)
                val keptIds = kept.map { it.id }.toSet()
                val filteredItems = bill.items.filter { it.participantId in keptIds }
                touch(pruneUnusedSharedPrices(bill.copy(participants = kept, items = filteredItems)))
            }
            else -> bill
        }
    }

    fun addParticipant(bill: Bill, name: String? = null): Bill {
        val label = name?.trim()?.takeIf { it.isNotEmpty() } ?: "Person ${bill.participants.size + 1}"
        return touch(
            bill.copy(
                participants = bill.participants + Participant(id = newId(), name = label)
            )
        )
    }

    fun updateParticipantName(bill: Bill, participantId: String, name: String): Bill {
        return touch(
            bill.copy(
                participants = bill.participants.map { p ->
                    if (p.id == participantId) p.copy(name = name) else p
                }
            )
        )
    }

    fun removeParticipant(bill: Bill, participantId: String): Bill {
        val remainingParticipants = bill.participants.filterNot { it.id == participantId }
        val remainingItems = bill.items.filterNot { it.participantId == participantId }
        return touch(
            pruneUnusedSharedPrices(
                bill.copy(participants = remainingParticipants, items = remainingItems)
            )
        )
    }

    fun addOrderItem(
        bill: Bill,
        participantId: String,
        name: String,
        quantity: Int,
        unitPricePaise: Long? = null
    ): Bill {
        val cleanName = name.trim()
        val normalizedKey = OrderConsolidator.normalizeItemName(cleanName)
        if (cleanName.isEmpty() || quantity < 1) return bill
        if (unitPricePaise != null && unitPricePaise < 0L) return bill

        val sharedPrices = bill.sharedPrices.toMutableMap()
        val existingShared = sharedPrices[normalizedKey]
        var overrideUnitPricePaise: Long? = null

        if (existingShared == null) {
            sharedPrices[normalizedKey] = SharedItemPrice(
                normalizedKey = normalizedKey,
                displayName = cleanName,
                unitPricePaise = unitPricePaise
            )
        } else if (unitPricePaise != null) {
            if (existingShared.unitPricePaise == null) {
                sharedPrices[normalizedKey] = existingShared.copy(unitPricePaise = unitPricePaise)
            } else if (existingShared.unitPricePaise != unitPricePaise) {
                overrideUnitPricePaise = unitPricePaise
            }
        }

        val existingIndex = bill.items.indexOfFirst {
            it.participantId == participantId &&
                it.normalizedKey == normalizedKey &&
                it.overrideUnitPricePaise == overrideUnitPricePaise
        }

        val nextItems = if (existingIndex >= 0) {
            bill.items.mapIndexed { idx, item ->
                if (idx == existingIndex) {
                    item.copy(quantity = (item.quantity + quantity).coerceAtMost(999))
                } else {
                    item
                }
            }
        } else {
            bill.items + OrderItem(
                id = newId(),
                participantId = participantId,
                name = existingShared?.displayName ?: cleanName,
                normalizedKey = normalizedKey,
                quantity = quantity.coerceIn(1, 999),
                overrideUnitPricePaise = overrideUnitPricePaise
            )
        }

        return touch(
            bill.copy(
                items = nextItems,
                sharedPrices = sharedPrices,
                status = if (bill.status == BillStatus.DRAFT) BillStatus.PENDING else bill.status
            )
        )
    }

    fun updateOrderItemQuantity(bill: Bill, orderItemId: String, quantity: Int): Bill {
        if (quantity <= 0) return removeOrderItem(bill, orderItemId)
        val safeQty = quantity.coerceIn(1, 999)
        return touch(
            bill.copy(
                items = bill.items.map { item ->
                    if (item.id == orderItemId) item.copy(quantity = safeQty) else item
                }
            )
        )
    }

    fun removeOrderItem(bill: Bill, orderItemId: String): Bill {
        val remainingItems = bill.items.filterNot { it.id == orderItemId }
        return touch(pruneUnusedSharedPrices(bill.copy(items = remainingItems)))
    }

    fun setSharedItemPrice(bill: Bill, normalizedKey: String, unitPricePaise: Long?): Bill {
        if (unitPricePaise != null && unitPricePaise < 0L) return bill
        val existing = bill.sharedPrices[normalizedKey] ?: return bill
        val nextPrices = bill.sharedPrices.toMutableMap()
        nextPrices[normalizedKey] = existing.copy(unitPricePaise = unitPricePaise)
        return touch(bill.copy(sharedPrices = nextPrices))
    }

    fun setOrderItemPriceOverride(
        bill: Bill,
        orderItemId: String,
        overrideUnitPricePaise: Long?
    ): Bill {
        if (overrideUnitPricePaise != null && overrideUnitPricePaise < 0L) return bill
        return touch(
            bill.copy(
                items = bill.items.map { item ->
                    if (item.id == orderItemId) {
                        item.copy(overrideUnitPricePaise = overrideUnitPricePaise)
                    } else {
                        item
                    }
                }
            )
        )
    }

    fun updateBillMeta(
        bill: Bill,
        restaurantName: String = bill.restaurantName,
        notes: String = bill.notes,
        status: BillStatus = bill.status
    ): Bill {
        return touch(
            bill.copy(
                restaurantName = restaurantName,
                notes = notes,
                status = status
            )
        )
    }

    fun updateBillCharges(
        bill: Bill,
        actualFinalAmountPaise: Long? = bill.charges.actualFinalAmountPaise,
        manualGstPaise: Long? = bill.charges.manualGstPaise,
        confirmedChargeType: ChargeType = bill.charges.confirmedChargeType,
        customChargeLabel: String = bill.charges.customChargeLabel,
        splitMethod: ChargeSplitMethod = bill.charges.splitMethod
    ): Bill {
        if (actualFinalAmountPaise != null && actualFinalAmountPaise < 0L) return bill
        if (manualGstPaise != null && manualGstPaise < 0L) return bill

        val nextStatus = if (actualFinalAmountPaise != null && bill.status == BillStatus.DRAFT) {
            BillStatus.PENDING
        } else {
            bill.status
        }

        return touch(
            bill.copy(
                status = nextStatus,
                charges = AdditionalChargeConfig(
                    actualFinalAmountPaise = actualFinalAmountPaise,
                    manualGstPaise = manualGstPaise,
                    confirmedChargeType = confirmedChargeType,
                    customChargeLabel = customChargeLabel,
                    splitMethod = splitMethod
                )
            )
        )
    }

    private fun pruneUnusedSharedPrices(bill: Bill): Bill {
        val activeKeys = bill.items.map { it.normalizedKey }.toSet()
        return bill.copy(
            sharedPrices = bill.sharedPrices.filterKeys { it in activeKeys }
        )
    }
}
