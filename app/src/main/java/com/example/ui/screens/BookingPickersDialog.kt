package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.PartEntity
import com.example.data.local.WorkCatalogEntity
import com.example.domain.ServiceConfig
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.SlateBorder

@Composable
fun WorkCatalogPickerDialog(
    works: List<WorkCatalogEntity>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    defaultRate: Int,
    onPickCatalogWork: (WorkCatalogEntity) -> Unit,
    onAddCustomWork: (name: String, normHours: Double, price: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var customMode by rememberSaveable { mutableStateOf(false) }
    var customName by rememberSaveable { mutableStateOf("") }
    var customHours by rememberSaveable { mutableStateOf("1.0") }
    var customPrice by rememberSaveable { mutableStateOf(defaultRate.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (customMode) "Своя работа" else "Добавить работу из каталога") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!customMode) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Поиск работы или модели...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                    ) {
                        items(works, key = { it.code }) { w ->
                            val calcPrice = if (w.normHours > 0) (w.normHours * defaultRate).toInt() else w.price
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onPickCatalogWork(w)
                                        onDismiss()
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(w.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                                Text(
                                    "${w.model} · ${w.normHours} н/ч · $calcPrice ₽",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            HorizontalDivider(color = SlateBorder)
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("Название работы") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customHours,
                            onValueChange = {
                                customHours = it
                                val h = it.replace(',', '.').toDoubleOrNull() ?: 0.0
                                if (h > 0) customPrice = (h * defaultRate).toInt().toString()
                            },
                            label = { Text("н/ч") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = customPrice,
                            onValueChange = { customPrice = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Сумма (₽)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (customMode) {
                Button(
                    onClick = {
                        if (customName.isNotBlank()) {
                            onAddCustomWork(
                                customName.trim(),
                                customHours.replace(',', '.').toDoubleOrNull() ?: 0.0,
                                customPrice.toIntOrNull() ?: 0
                            )
                            onDismiss()
                        }
                    }
                ) { Text("Добавить") }
            } else {
                TextButton(onClick = { customMode = true }) {
                    Text("Ввести вручную")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}

@Composable
fun PartCatalogPickerDialog(
    parts: List<PartEntity>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onPickCatalogPart: (PartEntity) -> Unit,
    onAddCustomPart: (article: String, name: String, qty: Int, price: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var customMode by rememberSaveable { mutableStateOf(false) }
    var customArticle by rememberSaveable { mutableStateOf("") }
    var customName by rememberSaveable { mutableStateOf("") }
    var customQty by rememberSaveable { mutableStateOf("1") }
    var customPrice by rememberSaveable { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (customMode) "Своя запчасть" else "Добавить запчасть из каталога") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!customMode) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Артикул или название...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                    ) {
                        items(parts, key = { it.article }) { p ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onPickCatalogPart(p)
                                        onDismiss()
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(p.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                                Text(
                                    "${p.article} · ${p.category} · ${p.price} ₽ (ост. ${p.stock})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            HorizontalDivider(color = SlateBorder)
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = customArticle,
                        onValueChange = { customArticle = it },
                        label = { Text("Артикул") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("Название") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customQty,
                            onValueChange = { customQty = it.filter { c -> c.isDigit() } },
                            label = { Text("Кол-во") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = customPrice,
                            onValueChange = { customPrice = it.filter { c -> c.isDigit() } },
                            label = { Text("Цена (₽)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (customMode) {
                Button(
                    onClick = {
                        if (customArticle.isNotBlank() || customName.isNotBlank()) {
                            onAddCustomPart(
                                customArticle.trim().ifEmpty { "CUSTOM" },
                                customName.trim().ifEmpty { customArticle.trim() },
                                customQty.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                customPrice.toIntOrNull() ?: 0
                            )
                            onDismiss()
                        }
                    }
                ) { Text("Добавить") }
            } else {
                TextButton(onClick = { customMode = true }) { Text("Ввести вручную") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}

@Composable
fun AddPaymentDialog(
    suggestedAmount: Int,
    onSubmit: (amount: Int, direction: String, method: String, comment: String) -> Unit,
    onDismiss: () -> Unit
) {
    var amountStr by rememberSaveable { mutableStateOf(if (suggestedAmount > 0) suggestedAmount.toString() else "") }
    var direction by rememberSaveable { mutableStateOf("in") }
    var method by rememberSaveable { mutableStateOf("cash") }
    var comment by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Платеж по заказ-наряду") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { direction = "in" }) {
                        Text(if (direction == "in") "● Приход" else "○ Приход")
                    }
                    TextButton(onClick = { direction = "out" }) {
                        Text(if (direction == "out") "● Возврат" else "○ Возврат")
                    }
                }
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Сумма (₽)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Column {
                    Text("Способ оплаты", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                    Spacer(Modifier.height(4.dp))
                    ServiceConfig.PAYMENT_METHODS.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { (key, label) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { method = key }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(if (method == key) "● $label" else "○ $label", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Комментарий") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toIntOrNull() ?: 0
                    if (amt > 0) {
                        onSubmit(amt, direction, method, comment)
                        onDismiss()
                    }
                }
            ) { Text("Провести") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
