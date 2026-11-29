package com.example.domain

import com.example.data.local.BookingEntity
import com.example.data.local.BookingPartEntity
import com.example.data.local.BookingWorkEntity
import com.example.data.local.ServiceBlockEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

object Validators {
    private val RU_WEEKDAYS = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    fun normalizePhone(raw: String?): String {
        val digits = (raw ?: "").filter { it.isDigit() }
        return when {
            digits.length == 11 && digits.startsWith("8") -> "+7${digits.substring(1)}"
            digits.length == 11 && digits.startsWith("7") -> "+$digits"
            digits.length == 10 -> "+7$digits"
            digits.length >= 10 -> "+$digits"
            else -> ""
        }
    }

    fun formatDateDisplay(isoDate: String?): String {
        val s = (isoDate ?: "").trim()
        if (s.isEmpty()) return ""
        return try {
            val d = LocalDate.parse(s.take(10))
            d.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
        } catch (_: Exception) {
            s
        }
    }

    fun weekdayShortRu(date: LocalDate): String = RU_WEEKDAYS[(date.dayOfWeek.value - 1).coerceIn(0, 6)]

    fun isCfmotoVehicle(vehicleType: String?, vehicleModel: String?): Boolean {
        val text = "${vehicleType ?: ""} ${vehicleModel ?: ""}".lowercase()
        return "cfmoto" in text || "cf moto" in text || "cf-moto" in text || "cforce" in text || "zforce" in text || "uforce" in text
    }

    fun defaultHourRate(vehicleType: String?, vehicleModel: String?): Int {
        return if (isCfmotoVehicle(vehicleType, vehicleModel)) {
            ServiceConfig.CFMOTO_HOUR_RATE
        } else {
            ServiceConfig.DEFAULT_HOUR_RATE
        }
    }

    fun validateCompletion(
        paymentForm: String?,
        works: List<BookingWorkEntity>,
        parts: List<BookingPartEntity>
    ): String? {
        if (works.isEmpty() && parts.isEmpty()) {
            return "Нельзя завершить: нет работ и запчастей"
        }
        val badWorks = works.any { it.price <= 0 }
        val badParts = parts.any { it.price <= 0 }
        if (badWorks && badParts) return "Нельзя завершить: укажите цены на все работы и запчасти"
        if (badWorks) return "Нельзя завершить: укажите цены на все работы"
        if (badParts) return "Нельзя завершить: укажите цены на все запчасти"
        if (paymentForm.isNullOrBlank()) {
            return "Нельзя завершить: укажите форму оплаты (Наличный / По счёту / Безналичный)"
        }
        return null
    }
}

data class BusyInterval(val start: LocalTime, val durationMin: Int)

object ScheduleUtils {
    fun availableDates(daysAhead: Int = ServiceConfig.BOOKING_DAYS_AHEAD): List<LocalDate> {
        val today = LocalDate.now()
        return (0 until daysAhead).map { today.plusDays(it.toLong()) }
    }

    fun busyIntervalsForDay(
        day: LocalDate,
        bookings: List<BookingEntity>,
        blocks: List<ServiceBlockEntity>,
        excludeBookingId: Long? = null
    ): List<BusyInterval> {
        val dayIso = day.toString()
        val activeStatuses = setOf("confirmed", "approved", "in_progress")
        val bookingIntervals = bookings
            .filter { it.bookingDate == dayIso && it.status in activeStatuses && it.id != excludeBookingId }
            .mapNotNull { b ->
                parseTimeOrNull(b.bookingTime)?.let { BusyInterval(it, b.durationMin.coerceAtLeast(30)) }
            }
        val blockIntervals = blocks
            .filter { it.blockDate == dayIso }
            .mapNotNull { blk ->
                parseTimeOrNull(blk.blockTime)?.let { BusyInterval(it, blk.durationMin.coerceAtLeast(30)) }
            }
        return bookingIntervals + blockIntervals
    }

    fun availableTimes(
        day: LocalDate,
        service: String,
        bookings: List<BookingEntity>,
        blocks: List<ServiceBlockEntity>,
        excludeBookingId: Long? = null,
        allowPastForToday: Boolean = false
    ): List<LocalTime> {
        val duration = ServiceConfig.serviceDuration(service)
        val now = LocalDateTime.now()
        val dayEnd = LocalDateTime.of(day, LocalTime.of(ServiceConfig.WORK_HOUR_END, 0))
        val busy = busyIntervalsForDay(day, bookings, blocks, excludeBookingId)

        return ServiceConfig.WORK_SLOTS.map { LocalTime.of(it, 0) }.filter { slotStart ->
            val startDt = LocalDateTime.of(day, slotStart)
            val endDt = startDt.plusMinutes(duration.toLong())
            if (!allowPastForToday && !startDt.isAfter(now)) return@filter false
            if (endDt.isAfter(dayEnd)) return@filter false

            val overlaps = busy.count { b ->
                val bStart = LocalDateTime.of(day, b.start)
                val bEnd = bStart.plusMinutes(b.durationMin.toLong())
                startDt.isBefore(bEnd) && bStart.isBefore(endDt)
            }
            overlaps < ServiceConfig.SERVICE_POSTS
        }
    }

    fun slotConflicts(
        day: LocalDate,
        time: LocalTime,
        durationMin: Int,
        bookings: List<BookingEntity>,
        blocks: List<ServiceBlockEntity>,
        excludeBookingId: Long? = null
    ): Boolean {
        val startDt = LocalDateTime.of(day, time)
        val endDt = startDt.plusMinutes(durationMin.toLong())
        val busy = busyIntervalsForDay(day, bookings, blocks, excludeBookingId)
        val overlaps = busy.count { b ->
            val bStart = LocalDateTime.of(day, b.start)
            val bEnd = bStart.plusMinutes(b.durationMin.toLong())
            startDt.isBefore(bEnd) && bStart.isBefore(endDt)
        }
        return overlaps >= ServiceConfig.SERVICE_POSTS
    }

    fun dayLoad(
        day: LocalDate,
        bookings: List<BookingEntity>,
        blocks: List<ServiceBlockEntity>
    ): Pair<Int, Int> {
        val busy = busyIntervalsForDay(day, bookings, blocks)
        val total = ServiceConfig.WORK_SLOTS.size
        val free = ServiceConfig.WORK_SLOTS.count { h ->
            val slotStart = LocalDateTime.of(day, LocalTime.of(h, 0))
            val slotEnd = slotStart.plusMinutes(60)
            val overlaps = busy.count { b ->
                val bStart = LocalDateTime.of(day, b.start)
                val bEnd = bStart.plusMinutes(b.durationMin.toLong())
                slotStart.isBefore(bEnd) && bStart.isBefore(slotEnd)
            }
            overlaps < ServiceConfig.SERVICE_POSTS
        }
        return free to total
    }

    fun dayStatus(
        day: LocalDate,
        bookings: List<BookingEntity>,
        blocks: List<ServiceBlockEntity>
    ): DayAvailability {
        val (free, total) = dayLoad(day, bookings, blocks)
        return when {
            total == 0 -> DayAvailability.OFF
            free == 0 -> DayAvailability.FULL
            free == total -> DayAvailability.FREE
            else -> DayAvailability.PARTIAL
        }
    }

    fun parseTimeOrNull(raw: String?): LocalTime? {
        val s = (raw ?: "").trim()
        if (s.isEmpty()) return null
        return try {
            LocalTime.parse(s.take(5))
        } catch (_: Exception) {
            null
        }
    }
}
