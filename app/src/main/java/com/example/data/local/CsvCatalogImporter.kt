package com.example.data.local

import android.content.Context
import androidx.room.withTransaction
import com.example.domain.ServiceConfig
import com.example.domain.Validators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.security.MessageDigest

data class CatalogImportState(
    val isImporting: Boolean = false,
    val statusText: String = "",
    val partsImported: Int = 0,
    val worksImported: Int = 0,
    val done: Boolean = false
)

class CsvCatalogImporter(
    private val context: Context,
    private val db: AppDatabase
) {
    private val _state = MutableStateFlow(CatalogImportState())
    val state: StateFlow<CatalogImportState> = _state.asStateFlow()

    suspend fun importIfNeeded() = withContext(Dispatchers.IO) {
        val catalogDao = db.catalogDao()
        val existingWorks = catalogDao.countWorksOnce()
        val existingParts = catalogDao.countPartsOnce()
        if (existingWorks > 100 && existingParts > 1000) {
            _state.value = CatalogImportState(
                isImporting = false,
                statusText = "Каталог загружен",
                partsImported = existingParts,
                worksImported = existingWorks,
                done = true
            )
            return@withContext
        }

        _state.value = CatalogImportState(isImporting = true, statusText = "Импорт работ (works.csv)...")

        var worksCount = existingWorks
        if (existingWorks <= 100) {
            worksCount = importWorksCsv(catalogDao)
        }

        _state.value = _state.value.copy(
            statusText = "Импорт запчастей (parts.csv)...",
            worksImported = worksCount
        )

        var partsCount = existingParts
        if (existingParts <= 1000) {
            partsCount = importPartsCsv(catalogDao)
            importStockCsv(catalogDao)
        }

        _state.value = CatalogImportState(
            isImporting = false,
            statusText = "Импорт завершён: $partsCount запчастей, $worksCount работ",
            partsImported = partsCount,
            worksImported = worksCount,
            done = true
        )
    }

    private suspend fun importWorksCsv(dao: CatalogDao): Int {
        var total = 0
        val batch = ArrayList<WorkCatalogEntity>(600)
        try {
            context.assets.open("works.csv").use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                    var line = reader.readLine() // header: model;name;norm_hours
                    while (true) {
                        line = reader.readLine() ?: break
                        if (line.isBlank()) continue
                        val cols = line.split(';')
                        if (cols.size < 3) continue
                        val model = cols[0].trim().ifEmpty { "Общая" }
                        val name = cols[1].trim()
                        if (name.isEmpty()) continue
                        val normHours = cols[2].trim().replace(',', '.').toDoubleOrNull() ?: 0.0
                        val rate = Validators.defaultHourRate(model, model)
                        val price = (normHours * rate).toInt()
                        val code = shortWorkCode(model, name)
                        batch.add(
                            WorkCatalogEntity(
                                code = code,
                                model = model,
                                name = name,
                                normHours = normHours,
                                price = price,
                                category = if ("CFMOTO" in model.uppercase()) "CFMOTO" else "Общая"
                            )
                        )
                        if (batch.size >= 500) {
                            db.withTransaction { dao.insertWorksBatch(batch) }
                            total += batch.size
                            batch.clear()
                        }
                    }
                }
            }
            if (batch.isNotEmpty()) {
                db.withTransaction { dao.insertWorksBatch(batch) }
                total += batch.size
            }
        } catch (_: Exception) {
        }
        return total
    }

    private suspend fun importPartsCsv(dao: CatalogDao): Int {
        var total = 0
        val batch = ArrayList<PartEntity>(1500)
        try {
            context.assets.open("parts.csv").use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                    var line = reader.readLine() // header: model;category;name;article;price
                    while (true) {
                        line = reader.readLine() ?: break
                        if (line.isBlank()) continue
                        val cols = line.split(';')
                        if (cols.size < 5) continue
                        val model = cols[0].trim()
                        val partCat = cols[1].trim()
                        val name = cols[2].trim()
                        val article = cols[3].trim()
                        val price = cols[4].trim().replace(',', '.').toDoubleOrNull()?.toInt() ?: 0
                        if (article.isEmpty() || name.isEmpty()) continue
                        batch.add(
                            PartEntity(
                                article = article,
                                name = name,
                                price = price,
                                cost = (price * 0.7).toInt(),
                                stock = 0,
                                sold = 0,
                                category = model,
                                partCategory = partCat
                            )
                        )
                        if (batch.size >= 1500) {
                            db.withTransaction { dao.insertPartsBatch(batch) }
                            total += batch.size
                            batch.clear()
                            _state.value = _state.value.copy(partsImported = total)
                        }
                    }
                }
            }
            if (batch.isNotEmpty()) {
                db.withTransaction { dao.insertPartsBatch(batch) }
                total += batch.size
            }
        } catch (_: Exception) {
        }
        return total
    }

    private suspend fun importStockCsv(dao: CatalogDao) {
        try {
            context.assets.open("stock.csv").use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                    val updates = ArrayList<Pair<String, Int>>(256)
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isBlank()) continue
                        val cols = line.split(';')
                        if (cols.size < 16) continue
                        val article = cols[0].trim()
                        if (article.isEmpty() || article == "Артикул" || article == "Склад" || article.startsWith("Розничный")) {
                            continue
                        }
                        // Stock columns: Приход(13), Расход(14), Конечный остаток(15)
                        val endStockStr = cols.getOrNull(15)?.trim()?.replace(',', '.') ?: ""
                        val inStockStr = cols.getOrNull(13)?.trim()?.replace(',', '.') ?: ""
                        val qty = (endStockStr.toDoubleOrNull() ?: inStockStr.toDoubleOrNull() ?: 0.0).toInt()
                        if (qty > 0) {
                            updates.add(article to qty)
                        }
                    }
                    if (updates.isNotEmpty()) {
                        db.withTransaction {
                            for ((art, q) in updates) {
                                dao.updatePartStock(art, q)
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun shortWorkCode(model: String, name: String): String {
        val md = MessageDigest.getInstance("SHA-1")
        val bytes = md.digest("$model|$name".toByteArray(Charsets.UTF_8))
        return "W-" + bytes.take(6).joinToString("") { "%02x".format(it) }
    }
}
