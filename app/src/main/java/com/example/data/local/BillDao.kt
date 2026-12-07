package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BillDao {

    @Transaction
    @Query("SELECT * FROM bills ORDER BY updatedAtMillis DESC")
    fun observeAllBills(): Flow<List<BillWithDetails>>

    @Transaction
    @Query("SELECT * FROM bills WHERE id = :billId")
    suspend fun getBillById(billId: String): BillWithDetails?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBill(bill: BillEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParticipants(participants: List<ParticipantEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSharedPrices(sharedPrices: List<SharedPriceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrderItems(items: List<OrderItemEntity>)

    @Query("DELETE FROM bill_order_items WHERE billId = :billId")
    suspend fun deleteOrderItemsForBill(billId: String)

    @Query("DELETE FROM bill_shared_prices WHERE billId = :billId")
    suspend fun deleteSharedPricesForBill(billId: String)

    @Query("DELETE FROM bill_participants WHERE billId = :billId")
    suspend fun deleteParticipantsForBill(billId: String)

    @Query("DELETE FROM bills WHERE id = :billId")
    suspend fun deleteBillById(billId: String)

    @Transaction
    suspend fun saveBillWithDetails(
        bill: BillEntity,
        participants: List<ParticipantEntity>,
        sharedPrices: List<SharedPriceEntity>,
        items: List<OrderItemEntity>
    ) {
        upsertBill(bill)
        deleteOrderItemsForBill(bill.id)
        deleteSharedPricesForBill(bill.id)
        deleteParticipantsForBill(bill.id)
        if (participants.isNotEmpty()) {
            insertParticipants(participants)
        }
        if (sharedPrices.isNotEmpty()) {
            insertSharedPrices(sharedPrices)
        }
        if (items.isNotEmpty()) {
            insertOrderItems(items)
        }
    }
}
