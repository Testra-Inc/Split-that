package com.example.data.repository

import com.example.data.local.BillDao
import com.example.data.local.BillEntity
import com.example.data.local.BillWithDetails
import com.example.data.local.OrderItemEntity
import com.example.data.local.ParticipantEntity
import com.example.data.local.SharedPriceEntity
import com.example.domain.model.AdditionalChargeConfig
import com.example.domain.model.Bill
import com.example.domain.model.BillStatus
import com.example.domain.model.ChargeSplitMethod
import com.example.domain.model.ChargeType
import com.example.domain.model.OrderItem
import com.example.domain.model.Participant
import com.example.domain.model.SharedItemPrice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Storage contract decoupled from UI & domain logic so cloud sync adapters
 * (e.g., Firestore/Supabase) can be swapped in later without changing calculations.
 */
interface BillRepository {
    fun observeBills(): Flow<List<Bill>>
    suspend fun getBill(billId: String): Bill?
    suspend fun saveBill(bill: Bill)
    suspend fun deleteBill(billId: String)
}

class RoomBillRepository(private val billDao: BillDao) : BillRepository {

    override fun observeBills(): Flow<List<Bill>> {
        return billDao.observeAllBills().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun getBill(billId: String): Bill? {
        return billDao.getBillById(billId)?.toDomain()
    }

    override suspend fun saveBill(bill: Bill) {
        val billEntity = BillEntity(
            id = bill.id,
            restaurantName = bill.restaurantName,
            notes = bill.notes,
            status = bill.status.name,
            actualFinalAmountPaise = bill.charges.actualFinalAmountPaise,
            manualGstPaise = bill.charges.manualGstPaise,
            confirmedChargeType = bill.charges.confirmedChargeType.name,
            customChargeLabel = bill.charges.customChargeLabel,
            splitMethod = bill.charges.splitMethod.name,
            createdAtMillis = bill.createdAtMillis,
            updatedAtMillis = bill.updatedAtMillis
        )

        val participantEntities = bill.participants.mapIndexed { index, p ->
            ParticipantEntity(
                id = p.id,
                billId = bill.id,
                name = p.name,
                sortOrder = index
            )
        }

        val sharedPriceEntities = bill.sharedPrices.values.map { sp ->
            SharedPriceEntity(
                billId = bill.id,
                normalizedKey = sp.normalizedKey,
                displayName = sp.displayName,
                unitPricePaise = sp.unitPricePaise
            )
        }

        val validParticipantIds = bill.participants.map { it.id }.toSet()
        val itemEntities = bill.items
            .filter { it.participantId in validParticipantIds }
            .mapIndexed { index, item ->
                OrderItemEntity(
                    id = item.id,
                    billId = bill.id,
                    participantId = item.participantId,
                    name = item.name,
                    normalizedKey = item.normalizedKey,
                    quantity = item.quantity,
                    overrideUnitPricePaise = item.overrideUnitPricePaise,
                    sortOrder = index
                )
            }

        billDao.saveBillWithDetails(
            bill = billEntity,
            participants = participantEntities,
            sharedPrices = sharedPriceEntities,
            items = itemEntities
        )
    }

    override suspend fun deleteBill(billId: String) {
        billDao.deleteBillById(billId)
    }

    private fun BillWithDetails.toDomain(): Bill {
        val status = runCatching { BillStatus.valueOf(bill.status) }.getOrDefault(BillStatus.DRAFT)
        val chargeType = runCatching { ChargeType.valueOf(bill.confirmedChargeType) }
            .getOrDefault(ChargeType.UNCONFIRMED)
        val splitMethod = runCatching { ChargeSplitMethod.valueOf(bill.splitMethod) }
            .getOrDefault(ChargeSplitMethod.EQUAL)

        return Bill(
            id = bill.id,
            restaurantName = bill.restaurantName,
            notes = bill.notes,
            status = status,
            createdAtMillis = bill.createdAtMillis,
            updatedAtMillis = bill.updatedAtMillis,
            participants = participants
                .sortedBy { it.sortOrder }
                .map { Participant(id = it.id, name = it.name) },
            items = items
                .sortedBy { it.sortOrder }
                .map {
                    OrderItem(
                        id = it.id,
                        participantId = it.participantId,
                        name = it.name,
                        normalizedKey = it.normalizedKey,
                        quantity = it.quantity,
                        overrideUnitPricePaise = it.overrideUnitPricePaise
                    )
                },
            sharedPrices = sharedPrices.associate {
                it.normalizedKey to SharedItemPrice(
                    normalizedKey = it.normalizedKey,
                    displayName = it.displayName,
                    unitPricePaise = it.unitPricePaise
                )
            },
            charges = AdditionalChargeConfig(
                actualFinalAmountPaise = bill.actualFinalAmountPaise,
                manualGstPaise = bill.manualGstPaise,
                confirmedChargeType = chargeType,
                customChargeLabel = bill.customChargeLabel,
                splitMethod = splitMethod
            )
        )
    }
}
