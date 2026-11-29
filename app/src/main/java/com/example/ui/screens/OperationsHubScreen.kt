package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AuditEventEntity
import com.example.data.local.BookingEntity
import com.example.data.local.ClientEntity
import com.example.data.local.MasterEntity
import com.example.domain.UserRole
import com.example.domain.Validators
import com.example.ui.components.GradientBarChart
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.viewmodel.AnalyticsSummary
import com.example.ui.viewmodel.MasterPerformanceRow

@Composable
fun OperationsHubScreen(
    currentRole: UserRole,
    analytics: AnalyticsSummary,
    bookings: List<BookingEntity>,
    clients: List<ClientEntity>,
    masters: List<MasterEntity>,
    mastersPerformance: List<MasterPerformanceRow>,
    auditEvents: List<AuditEventEntity>,
    onOpenBookingDetail: (Long) -> Unit,
    onSaveMaster: (MasterEntity) -> Unit,
    onDeleteMaster: (Long) -> Unit,
    onExportCsv: () -> String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isOwner = currentRole == UserRole.OWNER
    var selectedTab by remember(isOwner) { mutableIntStateOf(if (isOwner) 0 else 1) }

    var clientSearch by remember { mutableStateOf("") }
    var selectedClient by remember { mutableStateOf<ClientEntity?>(null) }
    var selectedMasterPerf by remember { mutableStateOf<MasterPerformanceRow?>(null) }
    var showAddMaster by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            if (isOwner) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 4)
                ) { Text("Аналитика", maxLines = 1) }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 4)
                ) { Text("Клиенты", maxLines = 1) }
                SegmentedButton(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 4)
                ) { Text("Мастера", maxLines = 1) }
                SegmentedButton(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    shape = SegmentedButtonDefaults.itemShape(3, 4)
                ) { Text("Логи", maxLines = 1) }
            } else {
                SegmentedButton(
                    selected = true,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(0, 1)
                ) { Text("База клиентов (${clients.size})") }
            }
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Аналитика", style = MaterialTheme.typography.headlineMedium)
                            OutlinedButton(onClick = {
                                val csv = onExportCsv()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "Экспорт записей СЕРВИС")
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                }
                                context.startActivity(Intent.createChooser(intent, "Экспорт CSV"))
                            }) {
                                Icon(Icons.Default.Download, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Экспорт")
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiMetricCard(
                                label = "Выручка",
                                value = "${analytics.totalRevenue} ₽",
                                subtitle = "${analytics.completedBookings} заверш.",
                                accentColor = EmeraldAccent,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                label = "Ср. чек",
                                value = "${analytics.avgCheck} ₽",
                                subtitle = "Отмен ${analytics.cancelRate}%",
                                accentColor = IndigoAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiMetricCard(
                                label = "Возвраты",
                                value = "${analytics.repeatRate}%",
                                subtitle = "Ср. интервал ${analytics.avgDaysBetweenVisits} дн.",
                                accentColor = SkyAccent,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                label = "Рейтинг",
                                value = analytics.avgRating?.toString() ?: "—",
                                subtitle = "Клиентов: ${analytics.clientsCount}",
                                accentColor = EmeraldAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        SectionCard(title = "Записи по дням недели") {
                            GradientBarChart(values = analytics.weekdayCounts)
                        }
                    }

                    item {
                        SectionCard(title = "По типам услуг") {
                            analytics.byService.forEachIndexed { idx, (svc, cnt, rev) ->
                                if (idx > 0) HorizontalDivider(color = SlateBorder, modifier = Modifier.padding(vertical = 6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("$svc ($cnt)", style = MaterialTheme.typography.bodyMedium)
                                    Text("$rev ₽", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (analytics.topClients.isNotEmpty()) {
                        item {
                            SectionCard(title = "Топ клиентов") {
                                analytics.topClients.forEachIndexed { idx, (c, cnt, rev) ->
                                    if (idx > 0) HorizontalDivider(color = SlateBorder, modifier = Modifier.padding(vertical = 6.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(c.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text("${c.phone} · визитов: $cnt", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                        }
                                        Text("$rev ₽", style = MaterialTheme.typography.titleSmall, color = EmeraldDark, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    if (analytics.topWorks.isNotEmpty()) {
                        item {
                            SectionCard(title = "Популярные работы") {
                                analytics.topWorks.forEachIndexed { idx, (name, cnt, rev) ->
                                    if (idx > 0) HorizontalDivider(color = SlateBorder, modifier = Modifier.padding(vertical = 6.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("$name (×$cnt)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        Spacer(Modifier.width(8.dp))
                                        Text("$rev ₽", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                val filteredClients = remember(clients, clientSearch) {
                    val q = clientSearch.trim().lowercase()
                    if (q.isEmpty()) clients else clients.filter {
                        it.fullName.lowercase().contains(q) || it.phone.lowercase().contains(q)
                    }
                }
                Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = clientSearch,
                        onValueChange = { clientSearch = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        placeholder = { Text("Поиск клиента по ФИО или телефону") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true
                    )
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredClients, key = { it.phone }) { client ->
                            val cBookings = bookings.filter { it.phone == client.phone }
                            val cRev = cBookings.filter { it.status == "completed" }.sumOf { it.totalAmount }
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedClient = client },
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                                border = BorderStroke(1.dp, SlateBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(client.fullName, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                        Text(
                                            "${client.phone} · ${client.vehicleType} ${client.preferredVehicle}".trim(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("$cRev ₽", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${cBookings.size} зап.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Мастера (${masters.size})", style = MaterialTheme.typography.headlineSmall)
                            Button(onClick = { showAddMaster = true }) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Добавить")
                            }
                        }
                    }
                    items(masters, key = { it.userId }) { m ->
                        val perf = mastersPerformance.firstOrNull { it.userId == m.userId }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (perf != null) selectedMasterPerf = perf },
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = SlateSurface),
                            border = BorderStroke(1.dp, SlateBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${m.name} (ID: ${m.userId})", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${m.phone.ifBlank { "без телефона" }} · Завершено: ${perf?.completedCount ?: 0}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted
                                    )
                                    if (perf != null) {
                                        Text(
                                            "Выручка: ${perf.revenue} ₽ · Доход мастера (40%): ${perf.earningsAmount} ₽",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EmeraldDark
                                        )
                                    }
                                }
                                Switch(
                                    checked = m.isActive,
                                    onCheckedChange = { active -> onSaveMaster(m.copy(isActive = active)) }
                                )
                            }
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(auditEvents, key = { it.id }) { ev ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small,
                            colors = CardDefaults.cardColors(containerColor = SlateSurface),
                            border = BorderStroke(1.dp, SlateBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${ev.actorName} · ${ev.action}", style = MaterialTheme.typography.titleSmall)
                                    Text(ev.createdAt.take(16).replace("T", " "), style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                }
                                if (ev.details.isNotBlank()) {
                                    Text(ev.details, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedClient?.let { client ->
        val cBookings = bookings.filter { it.phone == client.phone }
        AlertDialog(
            onDismissRequest = { selectedClient = null },
            title = { Text(client.fullName) },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text("Телефон: ${client.phone}", style = MaterialTheme.typography.bodyMedium)
                        Text("Техника: ${client.vehicleType} ${client.preferredVehicle}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        if (client.vin.isNotBlank()) Text("VIN: ${client.vin}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        Spacer(Modifier.height(6.dp))
                        Text("История записей (${cBookings.size}):", style = MaterialTheme.typography.titleSmall)
                    }
                    items(cBookings, key = { it.id }) { b ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedClient = null
                                    onOpenBookingDetail(b.id)
                                }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${Validators.formatDateDisplay(b.bookingDate)} · ${b.serviceType}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("Итого: ${b.totalAmount} ₽", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                            }
                            StatusBadge(b.status)
                        }
                        HorizontalDivider(color = SlateBorder)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedClient = null }) { Text("Закрыть") }
            }
        )
    }

    selectedMasterPerf?.let { perf ->
        AlertDialog(
            onDismissRequest = { selectedMasterPerf = null },
            title = { Text(perf.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Всего записей (30 дн.): ${perf.totalCount}")
                    Text("Завершено: ${perf.completedCount}")
                    Text("Отменено: ${perf.cancelledCount}")
                    Text("Общая выручка: ${perf.revenue} ₽")
                    Text("Выручка по работам: ${perf.serviceRevenue} ₽")
                    Text("Начисление мастеру (40%): ${perf.earningsAmount} ₽", fontWeight = FontWeight.Bold, color = EmeraldDark)
                    Text("Средний чек: ${perf.avgCheck} ₽")
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMasterPerf = null }) { Text("Закрыть") }
            },
            dismissButton = {
                TextButton(onClick = {
                    onDeleteMaster(perf.userId)
                    selectedMasterPerf = null
                }) { Text("Удалить") }
            }
        )
    }

    if (showAddMaster) {
        var idStr by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddMaster = false },
            title = { Text("Добавить мастера") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = idStr,
                        onValueChange = { idStr = it.filter { c -> c.isDigit() } },
                        label = { Text("ID мастера *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Имя и фамилия *") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Телефон") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = idStr.toLongOrNull()
                    if (id != null && name.isNotBlank()) {
                        onSaveMaster(MasterEntity(userId = id, name = name.trim(), phone = phone.trim(), isActive = true))
                        showAddMaster = false
                    }
                }) { Text("Создать") }
            },
            dismissButton = {
                TextButton(onClick = { showAddMaster = false }) { Text("Отмена") }
            }
        )
    }
}
