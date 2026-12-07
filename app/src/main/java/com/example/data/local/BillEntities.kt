package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey val id: String,
    val restaurantName: String,
    val notes: String,
    val status: String,
    val actualFinalAmountPaise: Long?,
    val manualGstPaise: Long?,
    val confirmedChargeType: String,
    val customChargeLabel: String,
    val splitMethod: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "bill_participants",
    foreignKeys = [
        ForeignKey(
            entity = BillEntity::class,
            parentColumns = ["id"],
            childColumns = ["billId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["billId"])]
)
data class ParticipantEntity(
    @PrimaryKey val id: String,
    val billId: String,
    val name: String,
    val sortOrder: Int
)

@Entity(
    tableName = "bill_shared_prices",
    primaryKeys = ["billId", "normalizedKey"],
    foreignKeys = [
        ForeignKey(
            entity = BillEntity::class,
            parentColumns = ["id"],
            childColumns = ["billId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["billId"])]
)
data class SharedPriceEntity(
    val billId: String,
    val normalizedKey: String,
    val displayName: String,
    val unitPricePaise: Long?
)

@Entity(
    tableName = "bill_order_items",
    foreignKeys = [
        ForeignKey(
            entity = BillEntity::class,
            parentColumns = ["id"],
            childColumns = ["billId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ParticipantEntity::class,
            parentColumns = ["id"],
            childColumns = ["participantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["billId"]), Index(value = ["participantId"])]
)
data class OrderItemEntity(
    @PrimaryKey val id: String,
    val billId: String,
    val participantId: String,
    val name: String,
    val normalizedKey: String,
    val quantity: Int,
    val overrideUnitPricePaise: Long?,
    val sortOrder: Int
)

data class BillWithDetails(
    @Embedded val bill: BillEntity,
    @Relation(parentColumn = "id", entityColumn = "billId")
    val participants: List<ParticipantEntity>,
    @Relation(parentColumn = "id", entityColumn = "billId")
    val sharedPrices: List<SharedPriceEntity>,
    @Relation(parentColumn = "id", entityColumn = "billId")
    val items: List<OrderItemEntity>
)
