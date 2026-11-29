package com.example.data.local

import androidx.room.withTransaction
import com.example.domain.UserRole
import java.time.LocalDate
import java.time.LocalDateTime

object SeedData {
    suspend fun seedIfEmpty(db: AppDatabase) {
        val staffDao = db.staffDao()
        val masterDao = db.masterDao()
        val bookingDao = db.bookingDao()
        val nowIso = LocalDateTime.now().toString()

        if (staffDao.countStaffUsers() == 0) {
            staffDao.upsertStaffUser(
                StaffUserEntity(
                    username = "owner",
                    fullName = "Владелец сервиса",
                    positionTitle = "Владелец",
                    role = UserRole.OWNER.key,
                    password = "1111",
                    masterId = null,
                    isActive = true,
                    createdAt = nowIso
                )
            )
        }

        if (masterDao.countMasters() > 0 && bookingDao.countBookings() > 0) return

        val today = LocalDate.now()

        db.withTransaction {
            if (masterDao.countMasters() == 0) {
                masterDao.insertMasters(
                    listOf(
                        MasterEntity(1L, "Иван Петров", "+79101112233", true),
                        MasterEntity(2L, "Сергей Сидоров", "+79102223344", true),
                        MasterEntity(3L, "Алексей Кузнецов", "+79103334455", true)
                    )
                )
            }

            if (db.catalogDao().countPartsOnce() == 0) {
                db.catalogDao().insertPartsBatch(
                    listOf(
                        PartEntity("0800-011300-0004", "Фильтр масляный CFMOTO", 950, 620, 14, 6, "CFORCE 800 HO EPS", "ДВИГАТЕЛЬ"),
                        PartEntity("0180-055000-0001", "Ремень вариатора CFMOTO X8/U8/Z8", 12900, 9100, 5, 3, "CFORCE 800 HO EPS", "ТРАНСМИССИЯ"),
                        PartEntity("9CR6-081100", "Колодки тормозные задние", 2400, 1500, 8, 4, "CFORCE 500 HO", "ТОРМОЗНАЯ СИСТЕМА"),
                        PartEntity("0JYA-170100", "Свеча зажигания NGK DCPR8E", 780, 490, 22, 11, "CFORCE 1000 EPS", "ЭЛЕКТРИКА")
                    )
                )
            }

            if (db.catalogDao().countWorksOnce() == 0) {
                db.catalogDao().insertWorksBatch(
                    listOf(
                        WorkCatalogEntity("W-TO-CF800", "CFORCE 800 HO EPS", "Плановое ТО-1 (замена масла, фильтров, шприцовка)", 2.0, 6000, "CFMOTO"),
                        WorkCatalogEntity("W-DIAG-GEN", "Общая", "Компьютерная диагностика систем ДВС", 0.5, 1850, "Общая"),
                        WorkCatalogEntity("W-VAR-CF", "CFMOTO U8W EFI&EPS", "Ревизия и очистка вариатора с заменой ремня", 1.5, 4500, "CFMOTO"),
                        WorkCatalogEntity("W-BRK-GEN", "Мотоциклы", "Замена передних и задних тормозных колодок", 0.8, 2960, "Общая")
                    )
                )
            }

            if (bookingDao.countBookings() == 0) {
                val clients = listOf(
                    ClientEntity("+79105550101", "Дмитрий Соколов", "Квадроцикл", "CFMOTO CFORCE 800 HO EPS", "LCELVYZ41N6001245", "2V91W220481", "2023", "", nowIso, "1234"),
                    ClientEntity("+79105550202", "Андрей Волков", "Мотоцикл", "CFMOTO 800MT Touring", "LCEPEWL3XP6000812", "288MW230199", "2024", "", nowIso, "1234"),
                    ClientEntity("+79105550303", "Елена Морозова", "Снегоход", "BRP Ski-Doo Renegade 850", "2BPSM9KA7LV000419", "M850ET9921", "2021", "", nowIso, "1234"),
                    ClientEntity("+79105550404", "Максим Орлов", "Гидроцикл", "Sea-Doo GTX 230", "YDV31245B222", "1630ACE551", "2022", "", nowIso, "1234"),
                    ClientEntity("+79105550505", "Николай Захаров", "Квадроцикл", "CFMOTO ZFORCE 1000 Sport", "LCELV2Z52P6003101", "2V91Y230812", "2023", "", nowIso, "1234")
                )
                db.clientDao().insertClients(clients)

                val dMinus12 = today.minusDays(12).toString()
                val dMinus7 = today.minusDays(7).toString()
                val dMinus3 = today.minusDays(3).toString()
                val dMinus1 = today.minusDays(1).toString()
                val dToday = today.toString()
                val dPlus1 = today.plusDays(1).toString()
                val dPlus2 = today.plusDays(2).toString()

                val b1 = bookingDao.insertBooking(
                    BookingEntity(
                        orderNumber = "ЗН-${dMinus12.replace("-", "")}-0001",
                        fullName = "Дмитрий Соколов",
                        phone = "+79105550101",
                        vehicleType = "Квадроцикл",
                        vehicleModel = "CFMOTO CFORCE 800 HO EPS",
                        vehicleYear = "2023",
                        vin = "LCELVYZ41N6001245",
                        engineNo = "2V91W220481",
                        serviceType = "Техобслуживание",
                        bookingDate = dMinus12,
                        bookingTime = "09:00",
                        durationMin = 60,
                        status = "completed",
                        comment = "Плановое ТО 1500 км, стук в передней подвеске",
                        masterId = 1L,
                        masterName = "Иван Петров",
                        mileage = 1520,
                        workDone = "Плановое ТО-1, Замена ремня вариатора",
                        partsUsed = "0800-011300-0004, 0180-055000-0001",
                        priceService = 10500,
                        priceParts = 13850,
                        paidAmount = 24350,
                        paymentForm = "Карта",
                        workOrderOpenDate = dMinus12,
                        workOrderCloseDate = dMinus12,
                        completedAt = "${dMinus12}T14:30:00",
                        createdAt = "${dMinus12}T08:40:00"
                    )
                )
                bookingDao.insertBookingWorks(
                    listOf(
                        BookingWorkEntity(bookingId = b1, code = "W-TO-CF800", name = "Плановое ТО-1 (замена масла, фильтров)", normHours = 2.0, hourRate = 3000, price = 6000),
                        BookingWorkEntity(bookingId = b1, code = "W-VAR-CF", name = "Ревизия вариатора с заменой ремня", normHours = 1.5, hourRate = 3000, price = 4500)
                    )
                )
                bookingDao.insertBookingParts(
                    listOf(
                        BookingPartEntity(bookingId = b1, article = "0800-011300-0004", name = "Фильтр масляный CFMOTO", qty = 1, price = 950),
                        BookingPartEntity(bookingId = b1, article = "0180-055000-0001", name = "Ремень вариатора CFMOTO X8/U8/Z8", qty = 1, price = 12900)
                    )
                )

                val b2 = bookingDao.insertBooking(
                    BookingEntity(
                        orderNumber = "ЗН-${dMinus7.replace("-", "")}-0002",
                        fullName = "Андрей Волков",
                        phone = "+79105550202",
                        vehicleType = "Мотоцикл",
                        vehicleModel = "CFMOTO 800MT Touring",
                        vehicleYear = "2024",
                        vin = "LCEPEWL3XP6000812",
                        serviceType = "Диагностика",
                        bookingDate = dMinus7,
                        bookingTime = "12:00",
                        durationMin = 30,
                        status = "completed",
                        comment = "Проверка ошибок ABS перед поездкой",
                        masterId = 2L,
                        masterName = "Сергей Сидоров",
                        mileage = 4200,
                        workDone = "Компьютерная диагностика, Протяжка крепежа",
                        partsUsed = "0JYA-170100 x2",
                        priceService = 4500,
                        priceParts = 1560,
                        paidAmount = 4000, // Частичная оплата -> долг 2060 ₽
                        paymentForm = "Наличный",
                        workOrderOpenDate = dMinus7,
                        workOrderCloseDate = dMinus7,
                        completedAt = "${dMinus7}T13:15:00",
                        createdAt = "${dMinus7}T10:00:00"
                    )
                )
                bookingDao.insertBookingWorks(
                    listOf(
                        BookingWorkEntity(bookingId = b2, code = "W-DIAG", name = "Компьютерная диагностика ДВС и ABS", normHours = 1.0, hourRate = 3000, price = 3000),
                        BookingWorkEntity(bookingId = b2, code = "W-CHECK", name = "Протяжка ходовой части", normHours = 0.5, hourRate = 3000, price = 1500)
                    )
                )
                bookingDao.insertBookingParts(
                    listOf(
                        BookingPartEntity(bookingId = b2, article = "0JYA-170100", name = "Свеча зажигания NGK DCPR8E", qty = 2, price = 780)
                    )
                )

                val b3 = bookingDao.insertBooking(
                    BookingEntity(
                        orderNumber = "ЗН-${dMinus3.replace("-", "")}-0003",
                        fullName = "Елена Морозова",
                        phone = "+79105550303",
                        vehicleType = "Снегоход",
                        vehicleModel = "BRP Ski-Doo Renegade 850",
                        vehicleYear = "2021",
                        serviceType = "Ремонт",
                        bookingDate = dMinus3,
                        bookingTime = "15:00",
                        durationMin = 120,
                        status = "completed",
                        comment = "Подготовка к сезону, тормозная система",
                        masterId = 3L,
                        masterName = "Алексей Кузнецов",
                        mileage = 3100,
                        workDone = "Замена тормозных колодок, Регулировка гусеницы",
                        partsUsed = "9CR6-081100",
                        priceService = 7400,
                        priceParts = 2400,
                        paidAmount = 9800,
                        paymentForm = "Безналичный",
                        workOrderOpenDate = dMinus3,
                        workOrderCloseDate = dMinus3,
                        completedAt = "${dMinus3}T18:00:00",
                        createdAt = "${dMinus3}T09:10:00"
                    )
                )
                bookingDao.insertBookingWorks(
                    listOf(
                        BookingWorkEntity(bookingId = b3, name = "Замена задних тормозных колодок", normHours = 1.0, hourRate = 3700, price = 3700),
                        BookingWorkEntity(bookingId = b3, name = "Натяжка и центровка гусеницы", normHours = 1.0, hourRate = 3700, price = 3700)
                    )
                )
                bookingDao.insertBookingParts(
                    listOf(
                        BookingPartEntity(bookingId = b3, article = "9CR6-081100", name = "Колодки тормозные задние", qty = 1, price = 2400)
                    )
                )

                val b4 = bookingDao.insertBooking(
                    BookingEntity(
                        orderNumber = "ЗН-${dMinus1.replace("-", "")}-0004",
                        fullName = "Дмитрий Соколов",
                        phone = "+79105550101",
                        vehicleType = "Квадроцикл",
                        vehicleModel = "CFMOTO CFORCE 800 HO EPS",
                        vehicleYear = "2023",
                        serviceType = "Диагностика",
                        bookingDate = dMinus1,
                        bookingTime = "12:00",
                        durationMin = 30,
                        status = "completed",
                        comment = "Проверка после покатушек",
                        masterId = 1L,
                        masterName = "Иван Петров",
                        mileage = 1850,
                        workDone = "Мойка радиатора, диагностика ходовой",
                        partsUsed = "-",
                        priceService = 3000,
                        priceParts = 0,
                        paidAmount = 3000,
                        paymentForm = "Наличный",
                        workOrderOpenDate = dMinus1,
                        workOrderCloseDate = dMinus1,
                        completedAt = "${dMinus1}T13:00:00",
                        createdAt = "${dMinus1}T09:00:00"
                    )
                )
                bookingDao.insertBookingWorks(
                    listOf(
                        BookingWorkEntity(bookingId = b4, name = "Мойка и продувка радиатора, осмотр ходовой", normHours = 1.0, hourRate = 3000, price = 3000)
                    )
                )

                // Active Today bookings
                val b5 = bookingDao.insertBooking(
                    BookingEntity(
                        orderNumber = "ЗН-${dToday.replace("-", "")}-0005",
                        fullName = "Николай Захаров",
                        phone = "+79105550505",
                        vehicleType = "Квадроцикл",
                        vehicleModel = "CFMOTO ZFORCE 1000 Sport",
                        vehicleYear = "2023",
                        vin = "LCELV2Z52P6003101",
                        serviceType = "Ремонт",
                        bookingDate = dToday,
                        bookingTime = "09:00",
                        durationMin = 120,
                        status = "in_progress",
                        comment = "Посторонний шум в вариаторе под нагрузкой",
                        managerComment = "Проверить грузики и ремень, согласовать с клиентом",
                        masterId = 1L,
                        masterName = "Иван Петров",
                        mileage = 2400,
                        workDone = "Разбор крышки вариатора, дефектовка",
                        partsUsed = "0180-055000-0001",
                        priceService = 3000,
                        priceParts = 12900,
                        paidAmount = 5000,
                        isWarranty = false,
                        workOrderOpenDate = dToday,
                        createdAt = "${dMinus1}T17:20:00"
                    )
                )
                bookingDao.insertBookingWorks(
                    listOf(
                        BookingWorkEntity(bookingId = b5, name = "Дефектовка вариатора", normHours = 1.0, hourRate = 3000, price = 3000)
                    )
                )
                bookingDao.insertBookingParts(
                    listOf(
                        BookingPartEntity(bookingId = b5, article = "0180-055000-0001", name = "Ремень вариатора CFMOTO X8/U8/Z8", qty = 1, price = 12900)
                    )
                )

                bookingDao.insertBooking(
                    BookingEntity(
                        orderNumber = "ЗН-${dToday.replace("-", "")}-0006",
                        fullName = "Максим Орлов",
                        phone = "+79105550404",
                        vehicleType = "Гидроцикл",
                        vehicleModel = "Sea-Doo GTX 230",
                        vehicleYear = "2022",
                        serviceType = "Техобслуживание",
                        bookingDate = dToday,
                        bookingTime = "15:00",
                        durationMin = 60,
                        status = "confirmed",
                        comment = "Консервация на зиму",
                        masterId = null,
                        masterName = "",
                        workOrderOpenDate = dToday,
                        createdAt = nowIso
                    )
                )

                // Tomorrow without master (triggers attention alert)
                bookingDao.insertBooking(
                    BookingEntity(
                        orderNumber = "ЗН-${dPlus1.replace("-", "")}-0007",
                        fullName = "Андрей Волков",
                        phone = "+79105550202",
                        vehicleType = "Мотоцикл",
                        vehicleModel = "CFMOTO 800MT Touring",
                        vehicleYear = "2024",
                        serviceType = "Техобслуживание",
                        bookingDate = dPlus1,
                        bookingTime = "12:00",
                        durationMin = 60,
                        status = "approved",
                        comment = "Замена цепи и звёзд",
                        masterId = null,
                        masterName = "",
                        workOrderOpenDate = dPlus1,
                        createdAt = nowIso
                    )
                )

                // Block slot for maintenance in 2 days
                db.operationsDao().insertBlock(
                    ServiceBlockEntity(
                        blockDate = dPlus2,
                        blockTime = "09:00",
                        durationMin = 180,
                        reason = "Плановое обслуживание подъёмника",
                        createdAt = nowIso
                    )
                )

                // Payments
                db.operationsDao().insertPayments(
                    listOf(
                        PaymentEntity(bookingId = b1, direction = "in", status = "completed", amount = 24350, method = "card", comment = "Полная оплата ТО", actorName = "owner", createdAt = "${dMinus12}T14:35:00"),
                        PaymentEntity(bookingId = b2, direction = "in", status = "completed", amount = 4000, method = "cash", comment = "Аванс при выдаче", actorName = "owner", createdAt = "${dMinus7}T13:20:00"),
                        PaymentEntity(bookingId = b3, direction = "in", status = "completed", amount = 9800, method = "transfer", comment = "Оплата по счёту", actorName = "owner", createdAt = "${dMinus3}T18:05:00"),
                        PaymentEntity(bookingId = b4, direction = "in", status = "completed", amount = 3000, method = "cash", comment = "Оплата", actorName = "owner", createdAt = "${dMinus1}T13:05:00"),
                        PaymentEntity(bookingId = b5, direction = "in", status = "completed", amount = 5000, method = "card", comment = "Предоплата за ремень", actorName = "manager", createdAt = "${dToday}T09:15:00")
                    )
                )

                // Feedback
                db.operationsDao().insertFeedbacks(
                    listOf(
                        FeedbackEntity(bookingId = b1, clientPhone = "+79105550101", clientName = "Дмитрий Соколов", rating = 5, comment = "Быстро нашли причину стука и сразу заменили ремень!", createdAt = "${dMinus12}T19:00:00"),
                        FeedbackEntity(bookingId = b3, clientPhone = "+79105550303", clientName = "Елена Морозова", rating = 5, comment = "Снегоход полностью готов к сезону, спасибо Алексею!", createdAt = "${dMinus3}T20:10:00")
                    )
                )

                db.operationsDao().insertNotification(
                    NotificationEntity(
                        clientPhone = "+79105550101",
                        title = "Завершено",
                        message = "Работы по заказу-наряду ЗН-${dMinus12.replace("-", "")}-0001 успешно завершены. Техника готова к выдаче!",
                        type = "status",
                        bookingId = b1,
                        isRead = true,
                        createdAt = "${dMinus12}T14:35:00"
                    )
                )
                db.operationsDao().insertNotification(
                    NotificationEntity(
                        clientPhone = "+79105550101",
                        title = "Оплата принята",
                        message = "Поступила оплата 24 350 ₽ по заказу ЗН-${dMinus12.replace("-", "")}-0001 (Карта).",
                        type = "payment",
                        bookingId = b1,
                        isRead = true,
                        createdAt = "${dMinus12}T14:36:00"
                    )
                )
                db.operationsDao().insertNotification(
                    NotificationEntity(
                        clientPhone = "+79105550101",
                        title = "Запись подтверждена",
                        message = "Ваша запись на плановое ТО квадроцикла CFMOTO CFORCE 800 HO EPS подтверждена сервисом.",
                        type = "status",
                        bookingId = b1,
                        isRead = true,
                        createdAt = "${dMinus12}T08:45:00"
                    )
                )
                db.operationsDao().insertNotification(
                    NotificationEntity(
                        clientPhone = "+79105550101",
                        title = "Техника принята в работу",
                        message = "Ваш квадроцикл CFMOTO CFORCE 800 HO EPS принят мастером Иван Петров. Начата диагностика и замена расходных материалов.",
                        type = "status",
                        bookingId = b1,
                        isRead = true,
                        createdAt = "${dMinus12}T09:10:00"
                    )
                )
                db.operationsDao().insertNotification(
                    NotificationEntity(
                        clientPhone = "+79105550101",
                        title = "Заказ-наряд обновлен",
                        message = "Согласованы работы (ТО-1) и запчасти (фильтр масляный, ремень вариатора). Итого: 24 350 ₽.",
                        type = "order_update",
                        bookingId = b1,
                        isRead = true,
                        createdAt = "${dMinus12}T11:20:00"
                    )
                )
                db.operationsDao().insertNotification(
                    NotificationEntity(
                        clientPhone = "+79105550505",
                        title = "Техника принята в работу",
                        message = "Ваш CFMOTO ZFORCE 1000 Sport принят мастером Иван Петров в работу.",
                        type = "status",
                        bookingId = b5,
                        isRead = false,
                        createdAt = "${dToday}T09:15:00"
                    )
                )
                db.operationsDao().insertNotification(
                    NotificationEntity(
                        clientPhone = "+79105550101",
                        title = "Запись подтверждена",
                        message = "Ваша запись на предсезонное техобслуживание успешно подтверждена сервисом. Ждем вас!",
                        type = "status",
                        bookingId = b4,
                        isRead = false,
                        createdAt = "${dMinus1}T09:30:00"
                    )
                )

                db.operationsDao().insertAuditEvent(
                    AuditEventEntity(
                        actorRole = "system",
                        actorName = "СЕРВИС",
                        action = "init_seed",
                        entityType = "system",
                        entityId = "1",
                        details = "База данных сервиса инициализирована",
                        createdAt = nowIso
                    )
                )
            }
        }
    }
}
