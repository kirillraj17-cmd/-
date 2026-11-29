package com.example.domain

object ServiceConfig {
    const val CURRENCY = "₽"
    const val SERVICE_NAME = "ORANGE СЕРВИС"
    const val BRAND_NAME = "ORANGE"
    const val SERVICE_ADDRESS = "г. Липецк, ул. Московская 79В (ОРАНЖ-МОТО)"
    const val SERVICE_PHONE = "+7 (910) 739-22-32"
    const val SERVICE_HOURS = "Ежедневно 9:00–19:00"
    const val SERVICE_MAP_URL = "https://yandex.ru/profile/31466789792"

    const val WORK_HOUR_START = 9
    const val WORK_HOUR_END = 21
    const val BOOKING_DAYS_AHEAD = 14
    const val SERVICE_POSTS = 1
    const val MASTER_PERCENT = 40

    const val CFMOTO_HOUR_RATE = 3000
    const val DEFAULT_HOUR_RATE = 3700

    val WORK_SLOTS = listOf(9, 12, 15, 18)

    val VEHICLES = listOf("Квадроцикл", "Мотоцикл", "Гидроцикл", "Снегоход")

    val SERVICES = listOf("Диагностика", "Техобслуживание", "Ремонт")

    val SERVICE_DURATIONS = mapOf(
        "Диагностика" to 30,
        "Техобслуживание" to 60,
        "Ремонт" to 120
    )

    val SERVICE_BASE_PRICES = mapOf(
        "Диагностика" to 1500,
        "Техобслуживание" to 5000,
        "Ремонт" to 10000
    )

    val PAYMENT_FORMS = listOf("Наличный", "По счёту", "Безналичный")

    val PAYMENT_METHODS = listOf(
        "cash" to "Наличные",
        "card" to "Карта",
        "transfer" to "Перевод",
        "online" to "Онлайн",
        "other" to "Другое"
    )

    fun serviceDuration(service: String): Int = SERVICE_DURATIONS[service] ?: 60
    fun serviceBasePrice(service: String): Int = SERVICE_BASE_PRICES[service] ?: 0
}
