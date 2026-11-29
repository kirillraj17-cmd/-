package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bookings",
    indices = [
        Index(value = ["bookingDate"]),
        Index(value = ["status"]),
        Index(value = ["phone"]),
        Index(value = ["masterId"])
    ]
)
data class BookingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderNumber: String = "",
    val fullName: String,
    val phone: String,
    val vehicleType: String,
    val vehicleModel: String = "",
    val vehicleYear: String = "",
    val vin: String = "",
    val engineNo: String = "",
    val serviceType: String,
    val bookingDate: String, // yyyy-MM-dd
    val bookingTime: String, // HH:mm
    val durationMin: Int = 60,
    val status: String = "confirmed", // confirmed, approved, in_progress, completed, cancelled
    val comment: String = "-",
    val managerComment: String = "",
    val masterId: Long? = null,
    val masterName: String = "",
    val mileage: Int? = null,
    val workDone: String = "-",
    val partsUsed: String = "-",
    val priceService: Int = 0,
    val priceParts: Int = 0,
    val paidAmount: Int = 0,
    val paymentForm: String = "", // Наличный, По счёту, Безналичный
    val isWarranty: Boolean = false,
    val workOrderOpenDate: String = "",
    val workOrderCloseDate: String = "",
    val completedAt: String = "",
    val createdAt: String = ""
) {
    val totalAmount: Int get() = priceService + priceParts
    val debtAmount: Int get() = (totalAmount - paidAmount).coerceAtLeast(0)
}

@Entity(
    tableName = "booking_works",
    indices = [Index(value = ["bookingId"])]
)
data class BookingWorkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingId: Long,
    val code: String = "",
    val name: String,
    val normHours: Double = 0.0,
    val hourRate: Int = 3700,
    val price: Int = 0
)

@Entity(
    tableName = "booking_parts",
    indices = [Index(value = ["bookingId"])]
)
data class BookingPartEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingId: Long,
    val article: String,
    val name: String,
    val qty: Int = 1,
    val price: Int = 0
) {
    val lineSum: Int get() = price * qty
}

@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey val phone: String,
    val fullName: String,
    val vehicleType: String = "",
    val preferredVehicle: String = "",
    val vin: String = "",
    val engineNo: String = "",
    val vehicleYear: String = "",
    val notes: String = "",
    val createdAt: String = "",
    val password: String = ""
)

@Entity(tableName = "masters")
data class MasterEntity(
    @PrimaryKey val userId: Long,
    val name: String,
    val phone: String = "",
    val isActive: Boolean = true
)

@Entity(
    tableName = "parts",
    indices = [
        Index(value = ["category"]),
        Index(value = ["name"])
    ]
)
data class PartEntity(
    @PrimaryKey val article: String,
    val name: String,
    val price: Int = 0,
    val cost: Int = 0,
    val stock: Int = 0,
    val sold: Int = 0,
    val category: String = "", // Vehicle model name (matches Python db/parts.py)
    val partCategory: String = "" // Component group (e.g. БАМПЕР)
)

@Entity(
    tableName = "works",
    indices = [
        Index(value = ["model"]),
        Index(value = ["name"])
    ]
)
data class WorkCatalogEntity(
    @PrimaryKey val code: String,
    val model: String,
    val name: String,
    val normHours: Double = 0.0,
    val price: Int = 0,
    val category: String = ""
)

@Entity(
    tableName = "service_blocks",
    indices = [Index(value = ["blockDate"])]
)
data class ServiceBlockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val blockDate: String, // yyyy-MM-dd
    val blockTime: String, // HH:mm
    val durationMin: Int = 60,
    val reason: String = "Сервис",
    val createdAt: String = ""
)

@Entity(
    tableName = "core_payments",
    indices = [Index(value = ["bookingId"])]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingId: Long,
    val direction: String = "in", // in, out
    val status: String = "completed", // completed, void
    val amount: Int,
    val method: String = "cash", // cash, card, transfer, online, other
    val comment: String = "",
    val actorName: String = "",
    val createdAt: String = ""
)

@Entity(
    tableName = "feedback",
    indices = [Index(value = ["bookingId"])]
)
data class FeedbackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingId: Long,
    val clientPhone: String,
    val clientName: String,
    val rating: Int,
    val comment: String = "",
    val createdAt: String = ""
)

@Entity(tableName = "audit_events")
data class AuditEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actorRole: String,
    val actorName: String,
    val action: String,
    val entityType: String = "",
    val entityId: String = "",
    val details: String = "",
    val createdAt: String = ""
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["clientPhone"]), Index(value = ["bookingId"])]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientPhone: String = "",
    val title: String,
    val message: String,
    val type: String = "status", // status, reminder, system
    val bookingId: Long = 0,
    val isRead: Boolean = false,
    val createdAt: String = ""
)

@Entity(
    tableName = "staff_users",
    indices = [Index(value = ["username"], unique = true)]
)
data class StaffUserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val fullName: String,
    val positionTitle: String,
    val role: String, // owner, manager, master
    val password: String,
    val masterId: Long? = null,
    val isActive: Boolean = true,
    val createdAt: String = ""
)

