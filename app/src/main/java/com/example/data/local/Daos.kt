package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BookingDao {
    @Query("SELECT * FROM bookings ORDER BY bookingDate DESC, bookingTime DESC, id DESC")
    fun observeAllBookings(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE phone = :phone ORDER BY bookingDate DESC, bookingTime DESC, id DESC")
    fun observeBookingsByPhone(phone: String): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE id = :id")
    fun observeBookingById(id: Long): Flow<BookingEntity?>

    @Query("SELECT * FROM bookings WHERE id = :id")
    suspend fun getBookingById(id: Long): BookingEntity?

    @Query("SELECT * FROM bookings")
    suspend fun getAllBookingsOnce(): List<BookingEntity>

    @Query("SELECT COUNT(*) FROM bookings")
    suspend fun countBookings(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(booking: BookingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookings(bookings: List<BookingEntity>)

    @Update
    suspend fun updateBooking(booking: BookingEntity)

    @Query("DELETE FROM bookings WHERE id = :id")
    suspend fun deleteBookingById(id: Long)

    @Query("DELETE FROM bookings WHERE phone = :phone")
    suspend fun deleteBookingsByPhone(phone: String)

    // Line-item works
    @Query("SELECT * FROM booking_works WHERE bookingId = :bookingId ORDER BY id ASC")
    fun observeBookingWorks(bookingId: Long): Flow<List<BookingWorkEntity>>

    @Query("SELECT * FROM booking_works WHERE bookingId = :bookingId ORDER BY id ASC")
    suspend fun getBookingWorksOnce(bookingId: Long): List<BookingWorkEntity>

    @Query("SELECT * FROM booking_works")
    fun observeAllBookingWorks(): Flow<List<BookingWorkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookingWorks(items: List<BookingWorkEntity>)

    @Query("DELETE FROM booking_works WHERE bookingId = :bookingId")
    suspend fun deleteBookingWorks(bookingId: Long)

    // Line-item parts
    @Query("SELECT * FROM booking_parts WHERE bookingId = :bookingId ORDER BY id ASC")
    fun observeBookingParts(bookingId: Long): Flow<List<BookingPartEntity>>

    @Query("SELECT * FROM booking_parts WHERE bookingId = :bookingId ORDER BY id ASC")
    suspend fun getBookingPartsOnce(bookingId: Long): List<BookingPartEntity>

    @Query("SELECT * FROM booking_parts")
    fun observeAllBookingParts(): Flow<List<BookingPartEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookingParts(items: List<BookingPartEntity>)

    @Query("DELETE FROM booking_parts WHERE bookingId = :bookingId")
    suspend fun deleteBookingParts(bookingId: Long)
}

@Dao
interface ClientDao {
    @Query("SELECT * FROM clients ORDER BY fullName ASC")
    fun observeAllClients(): Flow<List<ClientEntity>>

    @Query("SELECT * FROM clients WHERE fullName LIKE '%' || :query || '%' OR phone LIKE '%' || :query || '%' OR preferredVehicle LIKE '%' || :query || '%' ORDER BY fullName ASC")
    fun searchClients(query: String): Flow<List<ClientEntity>>

    @Query("SELECT * FROM clients WHERE phone = :phone")
    fun observeClientByPhone(phone: String): Flow<ClientEntity?>

    @Query("SELECT * FROM clients WHERE phone = :phone")
    suspend fun getClientByPhone(phone: String): ClientEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClient(client: ClientEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClients(clients: List<ClientEntity>)

    @Query("DELETE FROM clients WHERE phone = :phone")
    suspend fun deleteClient(phone: String)
}

@Dao
interface MasterDao {
    @Query("SELECT * FROM masters ORDER BY userId ASC")
    fun observeAllMasters(): Flow<List<MasterEntity>>

    @Query("SELECT * FROM masters ORDER BY userId ASC")
    suspend fun getAllMastersOnce(): List<MasterEntity>

    @Query("SELECT * FROM masters WHERE userId = :userId")
    suspend fun getMaster(userId: Long): MasterEntity?

    @Query("SELECT COUNT(*) FROM masters")
    suspend fun countMasters(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMaster(master: MasterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMasters(masters: List<MasterEntity>)

    @Query("DELETE FROM masters WHERE userId = :userId")
    suspend fun deleteMaster(userId: Long)
}

@Dao
interface CatalogDao {
    @Query("SELECT COUNT(*) FROM parts")
    fun observePartsCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM parts")
    suspend fun countPartsOnce(): Int

    @Query("SELECT DISTINCT category FROM parts WHERE category != '' ORDER BY category ASC")
    fun observePartModels(): Flow<List<String>>

    @Query(
        """
        SELECT * FROM parts
        WHERE (:model = '' OR category = :model)
          AND (:search = '' OR article LIKE '%' || :search || '%' OR name LIKE '%' || :search || '%' OR partCategory LIKE '%' || :search || '%')
        ORDER BY
          CASE WHEN :sort = 'price_asc' THEN price END ASC,
          CASE WHEN :sort = 'price_desc' THEN price END DESC,
          CASE WHEN :sort = 'stock' THEN stock END DESC,
          name ASC
        LIMIT 120
        """
    )
    fun searchParts(search: String, model: String, sort: String): Flow<List<PartEntity>>

    @Query("SELECT * FROM parts WHERE article = :article")
    suspend fun getPart(article: String): PartEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPart(part: PartEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPartsBatch(parts: List<PartEntity>)

    @Query("UPDATE parts SET stock = :stock WHERE article = :article")
    suspend fun updatePartStock(article: String, stock: Int)

    @Query("DELETE FROM parts WHERE article = :article")
    suspend fun deletePart(article: String)

    // Works
    @Query("SELECT COUNT(*) FROM works")
    fun observeWorksCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM works")
    suspend fun countWorksOnce(): Int

    @Query("SELECT DISTINCT model FROM works WHERE model != '' ORDER BY model ASC")
    fun observeWorkModels(): Flow<List<String>>

    @Query(
        """
        SELECT * FROM works
        WHERE (:model = '' OR model = :model)
          AND (:search = '' OR code LIKE '%' || :search || '%' OR name LIKE '%' || :search || '%' OR model LIKE '%' || :search || '%')
        ORDER BY
          CASE WHEN :sort = 'norm' THEN normHours END DESC,
          CASE WHEN :sort = 'price' THEN price END DESC,
          name ASC
        LIMIT 120
        """
    )
    fun searchWorks(search: String, model: String, sort: String): Flow<List<WorkCatalogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWork(work: WorkCatalogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorksBatch(works: List<WorkCatalogEntity>)

    @Query("DELETE FROM works WHERE code = :code")
    suspend fun deleteWork(code: String)
}

@Dao
interface OperationsDao {
    // Blocks
    @Query("SELECT * FROM service_blocks ORDER BY blockDate ASC, blockTime ASC")
    fun observeAllBlocks(): Flow<List<ServiceBlockEntity>>

    @Query("SELECT * FROM service_blocks ORDER BY blockDate ASC, blockTime ASC")
    suspend fun getAllBlocksOnce(): List<ServiceBlockEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlock(block: ServiceBlockEntity): Long

    @Query("DELETE FROM service_blocks WHERE id = :id")
    suspend fun deleteBlock(id: Long)

    // Payments
    @Query("SELECT * FROM core_payments WHERE bookingId = :bookingId ORDER BY id DESC")
    fun observePaymentsForBooking(bookingId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM core_payments WHERE bookingId = :bookingId ORDER BY id DESC")
    suspend fun getPaymentsForBookingOnce(bookingId: Long): List<PaymentEntity>

    @Query("SELECT * FROM core_payments ORDER BY id DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<PaymentEntity>)

    @Query("UPDATE core_payments SET status = 'void' WHERE id = :paymentId")
    suspend fun voidPayment(paymentId: Long)

    // Feedback
    @Query("SELECT * FROM feedback ORDER BY id DESC")
    fun observeAllFeedback(): Flow<List<FeedbackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedback(feedback: FeedbackEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedbacks(items: List<FeedbackEntity>)

    // Audit
    @Query("SELECT * FROM audit_events ORDER BY id DESC LIMIT 200")
    fun observeAuditEvents(): Flow<List<AuditEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditEvent(event: AuditEventEntity)

    // Notifications
    @Query("SELECT * FROM notifications WHERE clientPhone = '' OR clientPhone = :phone ORDER BY id DESC LIMIT 50")
    fun observeNotificationsForClient(phone: String): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications ORDER BY id DESC LIMIT 100")
    fun observeAllNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: Long)
}

@Dao
interface StaffDao {
    @Query("SELECT * FROM staff_users ORDER BY CASE role WHEN 'owner' THEN 0 WHEN 'manager' THEN 1 ELSE 2 END, fullName ASC")
    fun observeAllStaffUsers(): Flow<List<StaffUserEntity>>

    @Query("SELECT * FROM staff_users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getStaffByUsername(username: String): StaffUserEntity?

    @Query("SELECT * FROM staff_users WHERE id = :id LIMIT 1")
    suspend fun getStaffById(id: Long): StaffUserEntity?

    @Query("SELECT COUNT(*) FROM staff_users")
    suspend fun countStaffUsers(): Int

    @Query("SELECT COUNT(*) FROM staff_users WHERE role = 'owner' AND isActive = 1")
    suspend fun countActiveOwners(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaffUser(user: StaffUserEntity): Long

    @Query("DELETE FROM staff_users WHERE id = :id")
    suspend fun deleteStaffUser(id: Long)
}

