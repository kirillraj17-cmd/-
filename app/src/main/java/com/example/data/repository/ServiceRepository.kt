package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.AuditEventEntity
import com.example.data.local.BookingEntity
import com.example.data.local.BookingPartEntity
import com.example.data.local.BookingWorkEntity
import com.example.data.local.CatalogImportState
import com.example.data.local.ClientEntity
import com.example.data.local.CsvCatalogImporter
import com.example.data.local.FeedbackEntity
import com.example.data.local.MasterEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PartEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.SeedData
import com.example.data.local.ServiceBlockEntity
import com.example.data.local.StaffUserEntity
import com.example.data.local.WorkCatalogEntity
import com.example.domain.OrderStatus
import com.example.domain.ScheduleUtils
import com.example.domain.ServiceConfig
import com.example.domain.UserRole
import com.example.domain.Validators
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

sealed class ActionResult<out T> {
    data class Success<T>(val data: T) : ActionResult<T>()
    data class Error(val message: String) : ActionResult<Nothing>()
}

sealed class UnifiedAuthResult {
    data class ClientSuccess(val client: ClientEntity) : UnifiedAuthResult()
    data class StaffSuccess(val staff: StaffUserEntity) : UnifiedAuthResult()
    data class Error(val message: String) : UnifiedAuthResult()
}

class ServiceRepository(
    private val db: AppDatabase,
    private val importer: CsvCatalogImporter
) {
    private val bookingDao = db.bookingDao()
    private val clientDao = db.clientDao()
    private val masterDao = db.masterDao()
    private val catalogDao = db.catalogDao()
    private val opsDao = db.operationsDao()
    private val staffDao = db.staffDao()

    val importState: StateFlow<CatalogImportState> = importer.state

    val allBookings: Flow<List<BookingEntity>> = bookingDao.observeAllBookings()
    val allBookingWorks: Flow<List<BookingWorkEntity>> = bookingDao.observeAllBookingWorks()
    val allBookingParts: Flow<List<BookingPartEntity>> = bookingDao.observeAllBookingParts()
    val allClients: Flow<List<ClientEntity>> = clientDao.observeAllClients()
    val allMasters: Flow<List<MasterEntity>> = masterDao.observeAllMasters()
    val allBlocks: Flow<List<ServiceBlockEntity>> = opsDao.observeAllBlocks()
    val allPayments: Flow<List<PaymentEntity>> = opsDao.observeAllPayments()
    val allFeedback: Flow<List<FeedbackEntity>> = opsDao.observeAllFeedback()
    val auditEvents: Flow<List<AuditEventEntity>> = opsDao.observeAuditEvents()
    val allNotifications: Flow<List<NotificationEntity>> = opsDao.observeAllNotifications()
    val allStaffUsers: Flow<List<StaffUserEntity>> = staffDao.observeAllStaffUsers()

    private val initMutex = Mutex()
    @Volatile
    private var isInitialized = false

    fun observeNotificationsForClient(phone: String): Flow<List<NotificationEntity>> =
        opsDao.observeNotificationsForClient(phone)

    fun observeBookingsForClient(phone: String): Flow<List<BookingEntity>> =
        bookingDao.observeBookingsByPhone(phone)

    fun observeClient(phone: String): Flow<ClientEntity?> =
        clientDao.observeClientByPhone(phone)

    fun searchClients(query: String): Flow<List<ClientEntity>> =
        clientDao.searchClients(query.trim())

    suspend fun markNotificationRead(id: Long) = opsDao.markNotificationRead(id)

    val partsCount: Flow<Int> = catalogDao.observePartsCount()
    val worksCount: Flow<Int> = catalogDao.observeWorksCount()
    val partModels: Flow<List<String>> = catalogDao.observePartModels()
    val workModels: Flow<List<String>> = catalogDao.observeWorkModels()

    suspend fun initialize() {
        if (isInitialized) return
        initMutex.withLock {
            if (!isInitialized) {
                SeedData.seedIfEmpty(db)
                importer.importIfNeeded()
                isInitialized = true
            }
        }
    }

    fun observeBooking(id: Long): Flow<BookingEntity?> = bookingDao.observeBookingById(id)
    fun observeBookingWorks(bookingId: Long): Flow<List<BookingWorkEntity>> = bookingDao.observeBookingWorks(bookingId)
    fun observeBookingParts(bookingId: Long): Flow<List<BookingPartEntity>> = bookingDao.observeBookingParts(bookingId)
    fun observePaymentsForBooking(bookingId: Long): Flow<List<PaymentEntity>> = opsDao.observePaymentsForBooking(bookingId)

    fun searchParts(search: String, model: String, sort: String): Flow<List<PartEntity>> =
        catalogDao.searchParts(search.trim(), model.trim(), sort)

    fun searchWorks(search: String, model: String, sort: String): Flow<List<WorkCatalogEntity>> =
        catalogDao.searchWorks(search.trim(), model.trim(), sort)

    private suspend fun logAudit(
        role: UserRole,
        actorName: String,
        action: String,
        entityType: String,
        entityId: String,
        details: String = ""
    ) {
        opsDao.insertAuditEvent(
            AuditEventEntity(
                actorRole = role.key,
                actorName = actorName,
                action = action,
                entityType = entityType,
                entityId = entityId,
                details = details,
                createdAt = LocalDateTime.now().toString()
            )
        )
    }

    suspend fun createBooking(
        fullName: String,
        rawPhone: String,
        vehicleType: String,
        vehicleModel: String,
        vehicleYear: String,
        serviceType: String,
        dateIso: String,
        timeStr: String,
        comment: String,
        masterId: Long?,
        isOffline: Boolean,
        actorRole: UserRole
    ): ActionResult<Long> {
        val cleanName = fullName.trim()
        if (cleanName.isEmpty()) return ActionResult.Error("Укажите ФИО клиента")
        val phone = Validators.normalizePhone(rawPhone)
        if (phone.isEmpty()) return ActionResult.Error("Укажите корректный телефон (10–11 цифр)")
        val date = try {
            LocalDate.parse(dateIso)
        } catch (_: Exception) {
            return ActionResult.Error("Выберите корректную дату")
        }
        val time = ScheduleUtils.parseTimeOrNull(timeStr)
            ?: return ActionResult.Error("Выберите корректное время")

        initialize()
        val duration = ServiceConfig.serviceDuration(serviceType)
        val existing = bookingDao.getAllBookingsOnce()
        val blocks = opsDao.getAllBlocksOnce()
        if (ScheduleUtils.slotConflicts(date, time, duration, existing, blocks)) {
            return ActionResult.Error("Выбранное время уже занято на этом посту")
        }

        val master = masterId?.let { masterDao.getMaster(it) }
        val status = if (isOffline) OrderStatus.APPROVED.key else OrderStatus.CONFIRMED.key
        val nowIso = LocalDateTime.now().toString()
        val seq = (existing.size + 1).toString().padStart(4, '0')
        val orderNum = "ЗН-${dateIso.replace("-", "")}-$seq"

        var newId = 0L
        db.withTransaction {
            newId = bookingDao.insertBooking(
                BookingEntity(
                    orderNumber = orderNum,
                    fullName = cleanName,
                    phone = phone,
                    vehicleType = vehicleType.ifBlank { "Квадроцикл" },
                    vehicleModel = vehicleModel.trim(),
                    vehicleYear = vehicleYear.trim(),
                    serviceType = serviceType.ifBlank { "Диагностика" },
                    bookingDate = dateIso,
                    bookingTime = time.format(DateTimeFormatter.ofPattern("HH:mm")),
                    durationMin = duration,
                    status = status,
                    comment = comment.trim().ifEmpty { "-" },
                    masterId = master?.userId,
                    masterName = master?.name ?: "",
                    workOrderOpenDate = dateIso,
                    createdAt = nowIso
                )
            )
            val existingClient = clientDao.getClientByPhone(phone)
            clientDao.upsertClient(
                ClientEntity(
                    phone = phone,
                    fullName = cleanName,
                    vehicleType = vehicleType.ifBlank { existingClient?.vehicleType ?: "" },
                    preferredVehicle = vehicleModel.trim().ifEmpty { existingClient?.preferredVehicle ?: "" },
                    vin = existingClient?.vin ?: "",
                    engineNo = existingClient?.engineNo ?: "",
                    vehicleYear = vehicleYear.trim().ifEmpty { existingClient?.vehicleYear ?: "" },
                    notes = existingClient?.notes ?: "",
                    createdAt = existingClient?.createdAt ?: nowIso,
                    password = existingClient?.password ?: ""
                )
            )
            logAudit(
                role = actorRole,
                actorName = actorRole.labelRu,
                action = if (isOffline) "create_offline_booking" else "create_online_booking",
                entityType = "booking",
                entityId = newId.toString(),
                details = "$cleanName · $dateIso $timeStr · $serviceType"
            )
            opsDao.insertNotification(
                NotificationEntity(
                    clientPhone = phone,
                    title = "Запись создана",
                    message = "Запись #${orderNum} на ${Validators.formatDateDisplay(dateIso)} в $timeStr принята в обработку.",
                    bookingId = newId,
                    createdAt = nowIso
                )
            )
        }
        return ActionResult.Success(newId)
    }

    suspend fun transitionBookingStatus(
        bookingId: Long,
        targetStatus: OrderStatus,
        actorRole: UserRole
    ): ActionResult<Unit> {
        val booking = bookingDao.getBookingById(bookingId)
            ?: return ActionResult.Error("Запись #$bookingId не найдена")
        val current = OrderStatus.fromKey(booking.status)
        if (current == targetStatus) return ActionResult.Success(Unit)

        if (!OrderStatus.canTransition(current, targetStatus)) {
            return ActionResult.Error("Нельзя перевести статус из «${current.labelRu}» в «${targetStatus.labelRu}»")
        }

        if (targetStatus == OrderStatus.COMPLETED) {
            val works = bookingDao.getBookingWorksOnce(bookingId)
            val parts = bookingDao.getBookingPartsOnce(bookingId)
            val err = Validators.validateCompletion(booking.paymentForm, works, parts)
            if (err != null) return ActionResult.Error(err)
        }

        val nowIso = LocalDateTime.now().toString()
        val todayIso = LocalDate.now().toString()
        val updated = booking.copy(
            status = targetStatus.key,
            workOrderOpenDate = booking.workOrderOpenDate.ifBlank { booking.bookingDate },
            workOrderCloseDate = if (targetStatus == OrderStatus.COMPLETED) todayIso else booking.workOrderCloseDate,
            completedAt = if (targetStatus == OrderStatus.COMPLETED) nowIso else booking.completedAt
        )
        db.withTransaction {
            bookingDao.updateBooking(updated)
            logAudit(
                role = actorRole,
                actorName = actorRole.labelRu,
                action = "status_${targetStatus.key}",
                entityType = "booking",
                entityId = bookingId.toString(),
                details = "${current.labelRu} → ${targetStatus.labelRu}"
            )
            val (notifTitle, notifMsg) = when (targetStatus) {
                OrderStatus.APPROVED -> "Запись подтверждена" to "Ваша запись #${booking.orderNumber} на ${Validators.formatDateDisplay(booking.bookingDate)} в ${booking.bookingTime} подтверждена сервисом. Будем рады видеть вас!"
                OrderStatus.IN_PROGRESS -> "Техника принята в работу" to "Ваша техника (${booking.vehicleType} ${booking.vehicleModel}) принята мастером ${updated.masterName.ifBlank { "сервиса" }} в работу. Начата диагностика и обслуживание."
                OrderStatus.COMPLETED -> "Завершено" to "Работы по заказу-наряду #${booking.orderNumber} успешно завершены! Техника проверена и готова к выдаче. Итого: ${updated.totalAmount} ₽ (к оплате: ${updated.debtAmount} ₽)."
                OrderStatus.CANCELLED -> "Запись отменена" to "Запись #${booking.orderNumber} была отменена."
                else -> null to null
            }
            if (notifTitle != null && notifMsg != null) {
                opsDao.insertNotification(
                    NotificationEntity(
                        clientPhone = booking.phone,
                        title = notifTitle,
                        message = notifMsg,
                        bookingId = bookingId,
                        createdAt = nowIso
                    )
                )
            }
        }
        return ActionResult.Success(Unit)
    }

    suspend fun rescheduleBooking(
        bookingId: Long,
        newDateIso: String,
        newTimeStr: String,
        actorRole: UserRole
    ): ActionResult<Unit> {
        val booking = bookingDao.getBookingById(bookingId)
            ?: return ActionResult.Error("Запись не найдена")
        val date = try {
            LocalDate.parse(newDateIso)
        } catch (_: Exception) {
            return ActionResult.Error("Некорректная дата")
        }
        val time = ScheduleUtils.parseTimeOrNull(newTimeStr)
            ?: return ActionResult.Error("Некорректное время")
        val all = bookingDao.getAllBookingsOnce()
        val blocks = opsDao.getAllBlocksOnce()
        if (ScheduleUtils.slotConflicts(date, time, booking.durationMin, all, blocks, excludeBookingId = bookingId)) {
            return ActionResult.Error("Выбранное время занято")
        }
        db.withTransaction {
            bookingDao.updateBooking(
                booking.copy(
                    bookingDate = newDateIso,
                    bookingTime = time.format(DateTimeFormatter.ofPattern("HH:mm"))
                )
            )
            logAudit(actorRole, actorRole.labelRu, "reschedule_booking", "booking", bookingId.toString(), "$newDateIso $newTimeStr")
            opsDao.insertNotification(
                NotificationEntity(
                    clientPhone = booking.phone,
                    title = "Запись перенесена",
                    message = "Запись #${booking.orderNumber} перенесена на ${Validators.formatDateDisplay(newDateIso)} в $newTimeStr.",
                    bookingId = bookingId,
                    createdAt = LocalDateTime.now().toString()
                )
            )
        }
        return ActionResult.Success(Unit)
    }

    suspend fun updateBookingDetails(
        booking: BookingEntity,
        works: List<BookingWorkEntity>,
        parts: List<BookingPartEntity>,
        actorRole: UserRole
    ): ActionResult<Unit> {
        val old = bookingDao.getBookingById(booking.id)
            ?: return ActionResult.Error("Запись не найдена")

        val master = booking.masterId?.let { masterDao.getMaster(it) }
        val cleanWorks = works.map { w ->
            val rate = if (w.hourRate > 0) w.hourRate else Validators.defaultHourRate(booking.vehicleType, booking.vehicleModel)
            val norm = if (w.price > 0 && rate > 0) (w.price.toDouble() / rate) else w.normHours
            w.copy(bookingId = booking.id, hourRate = rate, normHours = (norm * 1000).toInt() / 1000.0)
        }
        val cleanParts = parts.map { it.copy(bookingId = booking.id, qty = it.qty.coerceAtLeast(1)) }

        val workDoneText = if (cleanWorks.isNotEmpty()) cleanWorks.joinToString(", ") { it.name } else booking.workDone.ifBlank { "-" }
        val partsUsedText = if (cleanParts.isNotEmpty()) {
            cleanParts.joinToString(", ") { if (it.qty > 1) "${it.article} x${it.qty}" else it.article }
        } else booking.partsUsed.ifBlank { "-" }

        val priceService = if (actorRole == UserRole.MASTER) old.priceService else cleanWorks.sumOf { it.price }
        val priceParts = if (actorRole == UserRole.MASTER) old.priceParts else cleanParts.sumOf { it.lineSum }

        val finalEntity = if (actorRole == UserRole.MASTER) {
            old.copy(
                mileage = booking.mileage,
                vin = booking.vin.trim(),
                engineNo = booking.engineNo.trim(),
                vehicleModel = booking.vehicleModel.trim(),
                vehicleYear = booking.vehicleYear.trim(),
                comment = booking.comment.trim().ifEmpty { "-" },
                workDone = workDoneText,
                partsUsed = partsUsedText
            )
        } else {
            booking.copy(
                masterId = master?.userId,
                masterName = master?.name ?: "",
                workDone = workDoneText,
                partsUsed = partsUsedText,
                priceService = priceService,
                priceParts = priceParts
            )
        }

        db.withTransaction {
            bookingDao.updateBooking(finalEntity)
            bookingDao.deleteBookingWorks(booking.id)
            if (cleanWorks.isNotEmpty()) bookingDao.insertBookingWorks(cleanWorks.map { it.copy(id = 0) })
            bookingDao.deleteBookingParts(booking.id)
            if (cleanParts.isNotEmpty()) bookingDao.insertBookingParts(cleanParts.map { it.copy(id = 0) })
            logAudit(actorRole, actorRole.labelRu, "update_booking", "booking", booking.id.toString(), "Сумма: ${finalEntity.totalAmount} ₽")
            if (finalEntity.totalAmount > 0 && finalEntity.totalAmount != old.totalAmount) {
                opsDao.insertNotification(
                    NotificationEntity(
                        clientPhone = finalEntity.phone,
                        title = "Заказ-наряд обновлен",
                        message = "По заказу #${finalEntity.orderNumber} добавлен расчет: работы ${finalEntity.priceService} ₽, запчасти ${finalEntity.priceParts} ₽. Итого к оплате: ${finalEntity.totalAmount} ₽.",
                        type = "order_update",
                        bookingId = finalEntity.id,
                        createdAt = LocalDateTime.now().toString()
                    )
                )
            }
        }
        return ActionResult.Success(Unit)
    }

    suspend fun deleteBooking(bookingId: Long, actorRole: UserRole) {
        db.withTransaction {
            bookingDao.deleteBookingWorks(bookingId)
            bookingDao.deleteBookingParts(bookingId)
            bookingDao.deleteBookingById(bookingId)
            logAudit(actorRole, actorRole.labelRu, "delete_booking", "booking", bookingId.toString())
        }
    }

    suspend fun addPayment(
        bookingId: Long,
        amount: Int,
        direction: String,
        method: String,
        comment: String,
        actorRole: UserRole
    ): ActionResult<Unit> {
        if (amount <= 0) return ActionResult.Error("Сумма должна быть больше нуля")
        val booking = bookingDao.getBookingById(bookingId) ?: return ActionResult.Error("Запись не найдена")

        db.withTransaction {
            opsDao.insertPayment(
                PaymentEntity(
                    bookingId = bookingId,
                    direction = direction,
                    status = "completed",
                    amount = amount,
                    method = method,
                    comment = comment.trim(),
                    actorName = actorRole.labelRu,
                    createdAt = LocalDateTime.now().toString()
                )
            )
            recalcPaidAmountInternal(booking)
            logAudit(actorRole, actorRole.labelRu, "add_payment", "booking", bookingId.toString(), "$direction $amount ₽ ($method)")
            val methodLabel = when (method) {
                "card" -> "Карта"
                "cash" -> "Наличные"
                "transfer" -> "Перевод"
                else -> method
            }
            opsDao.insertNotification(
                NotificationEntity(
                    clientPhone = booking.phone,
                    title = if (direction == "out") "Возврат средств" else "Оплата принята",
                    message = if (direction == "out") "Оформлен возврат $amount ₽ по заказу #${booking.orderNumber}." else "Поступила оплата $amount ₽ ($methodLabel) по заказу #${booking.orderNumber}. Спасибо!",
                    type = "payment",
                    bookingId = bookingId,
                    createdAt = LocalDateTime.now().toString()
                )
            )
        }
        return ActionResult.Success(Unit)
    }

    suspend fun voidPayment(paymentId: Long, bookingId: Long, actorRole: UserRole) {
        val booking = bookingDao.getBookingById(bookingId) ?: return
        db.withTransaction {
            opsDao.voidPayment(paymentId)
            recalcPaidAmountInternal(booking)
            logAudit(actorRole, actorRole.labelRu, "void_payment", "payment", paymentId.toString())
        }
    }

    private suspend fun recalcPaidAmountInternal(booking: BookingEntity) {
        val payments = opsDao.getPaymentsForBookingOnce(booking.id)
        val netPaid = payments.filter { it.status == "completed" }.sumOf {
            if (it.direction == "out") -it.amount else it.amount
        }.coerceAtLeast(0)
        bookingDao.updateBooking(booking.copy(paidAmount = netPaid))
    }

    // Blocks
    suspend fun addBlock(dateIso: String, timeStr: String, durationMin: Int, reason: String, actorRole: UserRole): ActionResult<Unit> {
        val t = ScheduleUtils.parseTimeOrNull(timeStr) ?: return ActionResult.Error("Укажите корректное время")
        db.withTransaction {
            opsDao.insertBlock(
                ServiceBlockEntity(
                    blockDate = dateIso,
                    blockTime = t.format(DateTimeFormatter.ofPattern("HH:mm")),
                    durationMin = durationMin.coerceIn(30, 720),
                    reason = reason.trim().ifEmpty { "Сервис" },
                    createdAt = LocalDateTime.now().toString()
                )
            )
            logAudit(actorRole, actorRole.labelRu, "create_block", "block", dateIso, "$timeStr ($durationMin мин): $reason")
        }
        return ActionResult.Success(Unit)
    }

    suspend fun deleteBlock(id: Long, actorRole: UserRole) {
        db.withTransaction {
            opsDao.deleteBlock(id)
            logAudit(actorRole, actorRole.labelRu, "delete_block", "block", id.toString())
        }
    }

    // Clients
    suspend fun updateClient(client: ClientEntity, actorRole: UserRole) {
        db.withTransaction {
            clientDao.upsertClient(client)
            logAudit(actorRole, actorRole.labelRu, "update_client", "client", client.phone, client.fullName)
        }
    }

    suspend fun deleteClient(phone: String, deleteBookingsToo: Boolean, actorRole: UserRole) {
        db.withTransaction {
            if (deleteBookingsToo) bookingDao.deleteBookingsByPhone(phone)
            clientDao.deleteClient(phone)
            logAudit(actorRole, actorRole.labelRu, "delete_client", "client", phone)
        }
    }

    // Masters
    suspend fun saveMaster(master: MasterEntity, actorRole: UserRole) {
        db.withTransaction {
            masterDao.upsertMaster(master)
            logAudit(actorRole, actorRole.labelRu, "save_master", "master", master.userId.toString(), master.name)
        }
    }

    suspend fun deleteMaster(userId: Long, actorRole: UserRole) {
        db.withTransaction {
            masterDao.deleteMaster(userId)
            logAudit(actorRole, actorRole.labelRu, "delete_master", "master", userId.toString())
        }
    }

    // Catalog
    suspend fun savePart(part: PartEntity, actorRole: UserRole) {
        db.withTransaction {
            catalogDao.upsertPart(part)
            logAudit(actorRole, actorRole.labelRu, "save_part", "part", part.article, "${part.name} (${part.price} ₽)")
        }
    }

    suspend fun deletePart(article: String, actorRole: UserRole) {
        db.withTransaction {
            catalogDao.deletePart(article)
            logAudit(actorRole, actorRole.labelRu, "delete_part", "part", article)
        }
    }

    suspend fun saveWorkCatalog(work: WorkCatalogEntity, actorRole: UserRole) {
        db.withTransaction {
            catalogDao.upsertWork(work)
            logAudit(actorRole, actorRole.labelRu, "save_work", "work", work.code, "${work.name} (${work.price} ₽)")
        }
    }

    suspend fun deleteWorkCatalog(code: String, actorRole: UserRole) {
        db.withTransaction {
            catalogDao.deleteWork(code)
            logAudit(actorRole, actorRole.labelRu, "delete_work", "work", code)
        }
    }

    // Feedback
    suspend fun submitFeedback(booking: BookingEntity, rating: Int, comment: String) {
        db.withTransaction {
            opsDao.insertFeedback(
                FeedbackEntity(
                    bookingId = booking.id,
                    clientPhone = booking.phone,
                    clientName = booking.fullName,
                    rating = rating.coerceIn(1, 5),
                    comment = comment.trim(),
                    createdAt = LocalDateTime.now().toString()
                )
            )
            logAudit(UserRole.CLIENT, booking.fullName, "submit_feedback", "booking", booking.id.toString(), "Оценка $rating/5")
            opsDao.insertNotification(
                NotificationEntity(
                    clientPhone = booking.phone,
                    title = "Спасибо за отзыв!",
                    message = "Благодарим вас за оценку ($rating/5) сервиса по заказу #${booking.orderNumber}. Ваше мнение помогает нам становиться лучше!",
                    type = "feedback",
                    bookingId = booking.id,
                    createdAt = LocalDateTime.now().toString()
                )
            )
        }
    }

    fun formatWorkOrderText(
        booking: BookingEntity,
        works: List<BookingWorkEntity>,
        parts: List<BookingPartEntity>,
        isWarranty: Boolean
    ): String {
        val sb = StringBuilder()
        val title = if (isWarranty || booking.isWarranty) "ГАРАНТИЙНЫЙ ЗАКАЗ-НАРЯД" else "ЗАКАЗ-НАРЯД"
        sb.appendLine("====================================")
        sb.appendLine("${ServiceConfig.SERVICE_NAME} — $title ${booking.orderNumber.ifBlank { "#${booking.id}" }}")
        sb.appendLine(ServiceConfig.SERVICE_ADDRESS)
        sb.appendLine("Тел.: ${ServiceConfig.SERVICE_PHONE}")
        sb.appendLine("====================================")
        sb.appendLine("Дата открытия: ${Validators.formatDateDisplay(booking.workOrderOpenDate.ifBlank { booking.bookingDate })}")
        if (booking.workOrderCloseDate.isNotBlank()) {
            sb.appendLine("Дата закрытия: ${Validators.formatDateDisplay(booking.workOrderCloseDate)}")
        }
        sb.appendLine("Клиент: ${booking.fullName} (${booking.phone})")
        sb.appendLine("Техника: ${booking.vehicleType} ${booking.vehicleModel} ${booking.vehicleYear}".trim())
        if (booking.vin.isNotBlank()) sb.appendLine("VIN: ${booking.vin}")
        if (booking.engineNo.isNotBlank()) sb.appendLine("Двигатель №: ${booking.engineNo}")
        if (booking.mileage != null) sb.appendLine("Пробег: ${booking.mileage} км")
        if (booking.masterName.isNotBlank()) sb.appendLine("Мастер: ${booking.masterName}")
        sb.appendLine("------------------------------------")
        sb.appendLine("ВЫПОЛНЕННЫЕ РАБОТЫ:")
        if (works.isEmpty()) {
            sb.appendLine("  ${booking.workDone}")
        } else {
            works.forEachIndexed { idx, w ->
                sb.appendLine("  ${idx + 1}. ${w.name} (${w.normHours} н/ч × ${w.hourRate} ₽) = ${w.price} ₽")
            }
        }
        sb.appendLine("Итого работы: ${booking.priceService} ₽")
        sb.appendLine("------------------------------------")
        sb.appendLine("ЗАПЧАСТИ И МАТЕРИАЛЫ:")
        if (parts.isEmpty()) {
            sb.appendLine("  ${booking.partsUsed}")
        } else {
            parts.forEachIndexed { idx, p ->
                sb.appendLine("  ${idx + 1}. [${p.article}] ${p.name} × ${p.qty} = ${p.lineSum} ₽")
            }
        }
        sb.appendLine("Итого запчасти: ${booking.priceParts} ₽")
        sb.appendLine("====================================")
        sb.appendLine("ВСЕГО К ОПЛАТЕ: ${booking.totalAmount} ₽")
        sb.appendLine("Оплачено: ${booking.paidAmount} ₽ | Остаток: ${booking.debtAmount} ₽")
        if (booking.paymentForm.isNotBlank()) sb.appendLine("Форма оплаты: ${booking.paymentForm}")
        return sb.toString()
    }

    fun buildBookingsCsvExport(bookings: List<BookingEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("ID;Номер;Дата;Время;Клиент;Телефон;Техника;Модель;Услуга;Статус;Мастер;Работы_руб;Запчасти_руб;Итого_руб;Оплачено_руб;Долг_руб;Форма_оплаты")
        for (b in bookings) {
            sb.appendLine(
                listOf(
                    b.id,
                    b.orderNumber,
                    b.bookingDate,
                    b.bookingTime,
                    b.fullName.replace(';', ','),
                    b.phone,
                    b.vehicleType,
                    b.vehicleModel.replace(';', ','),
                    b.serviceType,
                    OrderStatus.fromKey(b.status).labelRu,
                    b.masterName.replace(';', ','),
                    b.priceService,
                    b.priceParts,
                    b.totalAmount,
                    b.paidAmount,
                    b.debtAmount,
                    b.paymentForm
                ).joinToString(";")
            )
        }
        return sb.toString()
    }

    suspend fun loginClient(phone: String, password: String): ActionResult<ClientEntity> {
        initialize()
        val normPhone = Validators.normalizePhone(phone)
        if (normPhone.length < 10) {
            return ActionResult.Error("Укажите корректный номер телефона (не менее 10 цифр)")
        }
        val inputPass = password.trim()
        if (inputPass.isEmpty()) {
            return ActionResult.Error("Введите пароль")
        }
        val client = clientDao.getClientByPhone(normPhone)
            ?: return ActionResult.Error("Клиент с номером $normPhone не зарегистрирован. Нажмите «Зарегистрируйтесь» ниже.")

        val storedPass = client.password.trim()
        if (storedPass.isEmpty()) {
            return ActionResult.Error("Для номера $normPhone пароль ещё не задан. Нажмите «Зарегистрируйтесь», чтобы установить пароль.")
        }
        if (storedPass != inputPass) {
            return ActionResult.Error("Неверный пароль. Попробуйте ещё раз.")
        }

        logAudit(
            role = UserRole.CLIENT,
            actorName = client.fullName,
            action = "client_login",
            entityType = "client",
            entityId = normPhone,
            details = "Успешный вход в личный кабинет"
        )
        return ActionResult.Success(client)
    }

    suspend fun loginStaff(username: String, password: String): ActionResult<StaffUserEntity> {
        initialize()
        val cleanUser = username.trim()
        val cleanPass = password.trim()
        if (cleanUser.isEmpty() || cleanPass.isEmpty()) {
            return ActionResult.Error("Введите логин и пароль")
        }
        val staff = staffDao.getStaffByUsername(cleanUser)
            ?: return ActionResult.Error("Неверный логин или пароль")
        if (!staff.isActive) {
            return ActionResult.Error("Учётная запись сотрудника отключена")
        }
        if (staff.password != cleanPass) {
            return ActionResult.Error("Неверный логин или пароль")
        }
        val staffRole = UserRole.entries.firstOrNull { it.key == staff.role } ?: UserRole.MASTER
        logAudit(
            role = staffRole,
            actorName = staff.fullName,
            action = "staff_login",
            entityType = "staff",
            entityId = staff.id.toString(),
            details = "${staff.username} (${staff.positionTitle})"
        )
        return ActionResult.Success(staff)
    }

    suspend fun loginUnified(identifier: String, password: String): UnifiedAuthResult {
        initialize()
        val cleanId = identifier.trim()
        val cleanPass = password.trim()
        if (cleanId.isEmpty() || cleanPass.isEmpty()) {
            return UnifiedAuthResult.Error("Введите телефон или логин и пароль")
        }

        val staff = staffDao.getStaffByUsername(cleanId)
        if (staff != null) {
            if (!staff.isActive) {
                return UnifiedAuthResult.Error("Учётная запись сотрудника отключена")
            }
            if (staff.password != cleanPass) {
                return UnifiedAuthResult.Error("Неверный логин или пароль")
            }
            val staffRole = UserRole.entries.firstOrNull { it.key == staff.role } ?: UserRole.MASTER
            logAudit(
                role = staffRole,
                actorName = staff.fullName,
                action = "staff_login",
                entityType = "staff",
                entityId = staff.id.toString(),
                details = "${staff.username} (${staff.positionTitle})"
            )
            return UnifiedAuthResult.StaffSuccess(staff)
        }

        val normPhone = Validators.normalizePhone(cleanId)
        if (normPhone.length >= 10) {
            return when (val res = loginClient(normPhone, cleanPass)) {
                is ActionResult.Success -> UnifiedAuthResult.ClientSuccess(res.data)
                is ActionResult.Error -> UnifiedAuthResult.Error(res.message)
            }
        }

        return UnifiedAuthResult.Error("Неверный логин/телефон или пароль")
    }

    suspend fun saveStaffUser(
        user: StaffUserEntity,
        actorRole: UserRole,
        actorName: String
    ): ActionResult<StaffUserEntity> {
        initialize()
        val cleanUsername = user.username.trim()
        val cleanFullName = user.fullName.trim()
        val cleanPosition = user.positionTitle.trim()
        val cleanPassword = user.password.trim()
        val roleEnum = UserRole.entries.firstOrNull { it.key == user.role && it != UserRole.CLIENT }
            ?: return ActionResult.Error("Выберите корректную роль доступа")

        if (cleanUsername.length < 3) {
            return ActionResult.Error("Логин должен содержать минимум 3 символа")
        }
        if (cleanUsername.any { it.isWhitespace() }) {
            return ActionResult.Error("Логин не должен содержать пробелы")
        }
        if (cleanFullName.length < 2) {
            return ActionResult.Error("Укажите имя сотрудника")
        }
        if (cleanPosition.length < 2) {
            return ActionResult.Error("Укажите должность сотрудника")
        }
        if (cleanPassword.length < 4) {
            return ActionResult.Error("Пароль должен содержать минимум 4 символа")
        }

        val duplicate = staffDao.getStaffByUsername(cleanUsername)
        if (duplicate != null && duplicate.id != user.id) {
            return ActionResult.Error("Логин «$cleanUsername» уже занят")
        }

        if (user.id != 0L) {
            val existing = staffDao.getStaffById(user.id)
            if (existing != null &&
                existing.role == UserRole.OWNER.key &&
                existing.isActive &&
                (!user.isActive || roleEnum != UserRole.OWNER)
            ) {
                if (staffDao.countActiveOwners() <= 1) {
                    return ActionResult.Error("Нельзя отключить или понизить единственного активного владельца")
                }
            }
        }

        var savedUser = user
        db.withTransaction {
            var linkedMasterId = user.masterId
            if (roleEnum == UserRole.MASTER) {
                val targetMasterId = linkedMasterId ?: ((masterDao.getAllMastersOnce().maxOfOrNull { it.userId } ?: 0L) + 1L)
                val existingMaster = masterDao.getMaster(targetMasterId)
                masterDao.upsertMaster(
                    MasterEntity(
                        userId = targetMasterId,
                        name = cleanFullName,
                        phone = existingMaster?.phone ?: "",
                        isActive = user.isActive
                    )
                )
                linkedMasterId = targetMasterId
            }

            val nowIso = LocalDateTime.now().toString()
            val candidate = user.copy(
                username = cleanUsername,
                fullName = cleanFullName,
                positionTitle = cleanPosition,
                role = roleEnum.key,
                password = cleanPassword,
                masterId = linkedMasterId,
                createdAt = user.createdAt.ifBlank { nowIso }
            )
            val rowId = staffDao.upsertStaffUser(candidate)
            savedUser = if (candidate.id == 0L) candidate.copy(id = rowId) else candidate

            logAudit(
                role = actorRole,
                actorName = actorName,
                action = if (user.id == 0L) "create_staff_user" else "update_staff_user",
                entityType = "staff",
                entityId = savedUser.id.toString(),
                details = "${savedUser.username} · ${savedUser.fullName} (${savedUser.positionTitle})"
            )
        }
        return ActionResult.Success(savedUser)
    }

    suspend fun deleteStaffUser(
        staffId: Long,
        actorRole: UserRole,
        actorName: String
    ): ActionResult<Unit> {
        val existing = staffDao.getStaffById(staffId)
            ?: return ActionResult.Error("Сотрудник не найден")
        if (existing.role == UserRole.OWNER.key && existing.isActive && staffDao.countActiveOwners() <= 1) {
            return ActionResult.Error("Нельзя удалить единственного владельца")
        }
        db.withTransaction {
            staffDao.deleteStaffUser(staffId)
            logAudit(
                role = actorRole,
                actorName = actorName,
                action = "delete_staff_user",
                entityType = "staff",
                entityId = staffId.toString(),
                details = "${existing.username} · ${existing.fullName}"
            )
        }
        return ActionResult.Success(Unit)
    }

    suspend fun registerClient(phone: String, fullName: String, password: String): ActionResult<ClientEntity> {
        initialize()
        val normPhone = Validators.normalizePhone(phone)
        if (normPhone.length < 10) {
            return ActionResult.Error("Укажите корректный номер телефона (не менее 10 цифр)")
        }
        val cleanName = fullName.trim()
        if (cleanName.length < 2) {
            return ActionResult.Error("Укажите ваше имя или ФИО (не менее 2 символов)")
        }
        val cleanPass = password.trim()
        if (cleanPass.length < 4) {
            return ActionResult.Error("Придумайте пароль длиной не менее 4 символов")
        }

        val existing = clientDao.getClientByPhone(normPhone)
        if (existing != null && existing.password.isNotBlank()) {
            return ActionResult.Error("Клиент с номером $normPhone уже зарегистрирован. Выполните вход с паролем.")
        }

        val nowIso = LocalDateTime.now().toString()
        lateinit var savedClient: ClientEntity
        db.withTransaction {
            savedClient = if (existing != null) {
                existing.copy(
                    fullName = cleanName,
                    password = cleanPass
                )
            } else {
                ClientEntity(
                    phone = normPhone,
                    fullName = cleanName,
                    password = cleanPass,
                    createdAt = nowIso
                )
            }
            clientDao.upsertClient(savedClient)

            opsDao.insertNotification(
                NotificationEntity(
                    clientPhone = normPhone,
                    title = "Добро пожаловать в сервис!",
                    message = "Вы успешно зарегистрировались в ${ServiceConfig.SERVICE_NAME}. Здесь вы можете записываться на ТО и ремонт, а также получать уведомления о ходе выполнения работ.",
                    type = "system",
                    createdAt = nowIso
                )
            )

            logAudit(
                role = UserRole.CLIENT,
                actorName = cleanName,
                action = "client_register",
                entityType = "client",
                entityId = normPhone,
                details = "Регистрация нового клиента"
            )
        }

        return ActionResult.Success(savedClient)
    }
}
