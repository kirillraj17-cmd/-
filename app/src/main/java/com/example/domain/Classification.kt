package com.example.domain

object Classification {
    private val KNOWN_CC = listOf(
        110, 125, 150, 200, 250, 300, 350, 400, 450, 500,
        550, 600, 625, 650, 700, 750, 800, 850, 900, 1000, 1100, 1250
    )

    val CC_ORDER = listOf(
        "110", "150", "200", "250", "300", "350", "400", "450", "500",
        "550", "600", "625", "650", "700", "750", "800", "900", "1000",
        "1100", "1250",
        "UTV / Side-by-Side",
        "Мотоциклы",
        "Генераторы / Прочее",
        "Прочее",
        "Прочее / Без модели"
    )

    fun extractCc(modelUpper: String?): Int {
        val m = (modelUpper ?: "").uppercase()
        val nums = Regex("\\b(\\d{2,4})\\b").findAll(m)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .filter { it in KNOWN_CC }
            .toList()
        if (nums.isNotEmpty()) return nums.max()

        val m2 = m.replace(" ", "")
        for (letter in listOf("X", "U", "Z")) {
            val regex = Regex("$letter(\\d+)")
            for (match in regex.findAll(m2)) {
                val ni = match.groupValues[1].toIntOrNull() ?: continue
                when (letter) {
                    "X" -> if (ni in listOf(4, 5, 6, 8, 10)) return ni * 100
                    "U" -> if (ni in listOf(8, 10)) return ni * 100
                    "Z" -> if (ni in listOf(6, 8, 10)) return ni * 100
                }
            }
        }

        val cf = Regex("CF(\\d{2,4})").find(m2)
        if (cf != null) {
            val ni = cf.groupValues[1].toIntOrNull() ?: 0
            if (ni in KNOWN_CC || ni in 100..1250) return ni
        }
        return 0
    }

    fun modelToCcCategory(model: String?): String {
        val m = (model ?: "").uppercase().trim()
        if (m.isEmpty() || m == "БЕЗ МОДЕЛИ" || m == "ОБЩАЯ") return "Прочее / Без модели"
        if (listOf("LH", "SM1000", "SM23", "SM24").any { it in m }) return "Генераторы / Прочее"
        if (listOf("UFORCE", "ZFORCE").any { it in m }) return "UTV / Side-by-Side"
        if (listOf("NK", "MT", "GT", "SR", "CLX", "TRG", "JETMAX", "LEADER", "TK").any { it in m }) {
            return "Мотоциклы"
        }
        val cc = extractCc(m)
        if (cc > 0) {
            return when {
                cc <= 125 -> "110"
                cc <= 175 -> "150"
                cc <= 220 -> "200"
                cc <= 280 -> "250"
                cc <= 330 -> "300"
                cc <= 380 -> "350"
                cc <= 430 -> "400"
                cc <= 480 -> "450"
                cc <= 540 -> "500"
                cc <= 580 -> "550"
                cc <= 620 -> "600"
                cc <= 640 -> "625"
                cc <= 680 -> "650"
                cc <= 730 -> "700"
                cc <= 780 -> "750"
                cc <= 850 -> "800"
                cc <= 950 -> "900"
                cc <= 1050 -> "1000"
                cc <= 1150 -> "1100"
                else -> "1250"
            }
        }
        if (listOf("1250", "800", "700", "650", "450", "400", "300", "250", "150").any { it in m }) {
            return "Мотоциклы"
        }
        return "Прочее"
    }
}
