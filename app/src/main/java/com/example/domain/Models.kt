package com.example.domain

enum class UserRole(val key: String, val labelRu: String) {
    OWNER("owner", "Владелец"),
    MANAGER("manager", "Менеджер"),
    MASTER("master", "Мастер"),
    CLIENT("client", "Клиент")
}

enum class OrderStatus(val key: String, val labelRu: String) {
    DRAFT("draft", "Черновик"),
    CONFIRMED("confirmed", "Ожидает"),
    APPROVED("approved", "Подтверждена"),
    IN_PROGRESS("in_progress", "В работе"),
    COMPLETED("completed", "Завершена"),
    CANCELLED("cancelled", "Отменена");

    companion object {
        private val allowedTransitions: Map<OrderStatus, Set<OrderStatus>> = mapOf(
            DRAFT to setOf(CONFIRMED, CANCELLED),
            CONFIRMED to setOf(APPROVED, IN_PROGRESS, CANCELLED),
            APPROVED to setOf(IN_PROGRESS, CANCELLED),
            IN_PROGRESS to setOf(COMPLETED, CANCELLED),
            COMPLETED to emptySet(),
            CANCELLED to emptySet()
        )

        fun fromKey(key: String?): OrderStatus {
            val normalized = key?.trim()?.lowercase() ?: return CONFIRMED
            return entries.firstOrNull { it.key == normalized } ?: CONFIRMED
        }

        fun canTransition(from: OrderStatus, to: OrderStatus): Boolean {
            if (from == to) return true
            return allowedTransitions[from]?.contains(to) == true
        }
    }
}

enum class DayAvailability(val labelRu: String) {
    FREE("Свободно"),
    PARTIAL("Частично"),
    FULL("Занято"),
    OFF("Выходной")
}
