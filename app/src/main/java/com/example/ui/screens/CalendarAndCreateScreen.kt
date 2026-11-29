package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.BookingEntity
import com.example.data.local.MasterEntity
import com.example.data.local.ServiceBlockEntity
import com.example.domain.ScheduleUtils
import com.example.domain.ServiceConfig
import com.example.domain.Validators
import com.example.ui.components.DayAvailabilityBadge
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.SlateBorder
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun CalendarScreen(
    bookings: List<BookingEntity>,
    blocks: List<ServiceBlockEntity>,
    onOpenBookingDetail: (Long) -> Unit,
    onCreateBookingForDate: (String) -> Unit,
    onAddBlock: (dateIso: String, timeStr: String, durationMin: Int, reason: String) -> Unit,
    onDeleteBlock: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val days = remember { ScheduleUtils.availableDates(14) }
    var showBlockDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Календарь постов", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                    Text("Слоты на 14 дней вперёд", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showBlockDialog = true },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Block, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Блок")
                    }
                    Button(
                        onClick = { onCreateBookingForDate(LocalDate.now().toString()) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Запись")
                    }
                }
            }
        }

        items(days, key = { it.toString() }) { day ->
            val dayIso = day.toString()
            val availability = ScheduleUtils.dayStatus(day, bookings, blocks)
            val (free, total) = ScheduleUtils.dayLoad(day, bookings, blocks)
            val dayBookings = bookings.filter {
                it.bookingDate == dayIso && it.status in setOf("confirmed", "approved", "in_progress")
            }.sortedBy { it.bookingTime }
            val dayBlocks = blocks.filter { it.blockDate == dayIso }

            SectionCard(
                title = "${Validators.weekdayShortRu(day)}, ${Validators.formatDateDisplay(dayIso)}",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayAvailabilityBadge(availability)
                        TextButton(onClick = { onCreateBookingForDate(dayIso) }) {
                            Text("+ Запись")
                        }
                    }
                }
            ) {
                Text(
                    text = "Свободных слотов: $free из $total",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                if (dayBlocks.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    dayBlocks.forEach { blk ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Блок ${blk.blockTime} (${blk.durationMin} мин): ${blk.reason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDeleteBlock(blk.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Снять блок", tint = RoseAccent)
                                }
                            }
                        }
                    }
                }
                if (dayBookings.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    dayBookings.forEachIndexed { idx, b ->
                        if (idx > 0) HorizontalDivider(color = SlateBorder, modifier = Modifier.padding(vertical = 6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { onOpenBookingDetail(b.id) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = b.bookingTime,
                                style = MaterialTheme.typography.titleSmall,
                                color = IndigoAccent,
                                modifier = Modifier.width(56.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${b.vehicleType} ${b.vehicleModel} · ${b.serviceType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            StatusBadge(b.status)
                        }
                    }
                }
            }
        }
    }

    if (showBlockDialog) {
        var blockDate by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
        var blockTime by rememberSaveable { mutableStateOf("09:00") }
        var durationStr by rememberSaveable { mutableStateOf("180") }
        var reason by rememberSaveable { mutableStateOf("Техническое обслуживание поста") }

        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            title = { Text("Блокировка слота") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        days.take(7).forEach { d ->
                            val iso = d.toString()
                            FilterChip(
                                selected = blockDate == iso,
                                onClick = { blockDate = iso },
                                label = { Text(Validators.formatDateDisplay(iso).take(5)) }
                            )
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ServiceConfig.WORK_SLOTS.forEach { h ->
                            val t = "%02d:00".format(h)
                            FilterChip(selected = blockTime == t, onClick = { blockTime = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(
                        value = durationStr,
                        onValueChange = { durationStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Длительность (мин)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Причина") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddBlock(blockDate, blockTime, durationStr.toIntOrNull() ?: 60, reason)
                    showBlockDialog = false
                }) { Text("Заблокировать") }
            },
            dismissButton = {
                TextButton(onClick = { showBlockDialog = false }) { Text("Отмена") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineBookingCreateScreen(
    initialDateIso: String,
    bookings: List<BookingEntity>,
    blocks: List<ServiceBlockEntity>,
    masters: List<MasterEntity>,
    onSubmit: (
        fullName: String,
        phone: String,
        vehicleType: String,
        vehicleModel: String,
        vehicleYear: String,
        serviceType: String,
        dateIso: String,
        timeStr: String,
        comment: String,
        masterId: Long?
    ) -> Unit,
    onBack: () -> Unit
) {
    val dates = remember { ScheduleUtils.availableDates(14) }
    var fullName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("+7") }
    var vehicleType by rememberSaveable { mutableStateOf(ServiceConfig.VEHICLES.first()) }
    var vehicleModel by rememberSaveable { mutableStateOf("") }
    var vehicleYear by rememberSaveable { mutableStateOf("") }
    var serviceType by rememberSaveable { mutableStateOf(ServiceConfig.SERVICES.first()) }
    var selectedDateIso by rememberSaveable { mutableStateOf(initialDateIso.ifBlank { dates.first().toString() }) }
    var selectedMasterId by rememberSaveable { mutableStateOf<Long?>(null) }
    var comment by rememberSaveable { mutableStateOf("") }

    val availableTimes = remember(selectedDateIso, serviceType, bookings, blocks) {
        val d = runCatching { LocalDate.parse(selectedDateIso) }.getOrElse { LocalDate.now() }
        ScheduleUtils.availableTimes(d, serviceType, bookings, blocks, allowPastForToday = true)
            .map { it.format(DateTimeFormatter.ofPattern("HH:mm")) }
    }
    var selectedTime by rememberSaveable(availableTimes) { mutableStateOf(availableTimes.firstOrNull() ?: "") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Офлайн-запись") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionCard(title = "Клиент") {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("ФИО клиента *") },
                        modifier = Modifier.fillMaxWidth().testTag("offline_name_input"),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Телефон (+7...) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth().testTag("offline_phone_input"),
                        singleLine = true
                    )
                }
            }
            item {
                SectionCard(title = "Техника") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ServiceConfig.VEHICLES.forEach { v ->
                            FilterChip(selected = vehicleType == v, onClick = { vehicleType = v }, label = { Text(v) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = vehicleModel,
                            onValueChange = { vehicleModel = it },
                            label = { Text("Модель (напр. CFORCE 800)") },
                            modifier = Modifier.weight(2f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = vehicleYear,
                            onValueChange = { vehicleYear = it },
                            label = { Text("Год") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            }
            item {
                SectionCard(title = "Услуга, дата и время") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ServiceConfig.SERVICES.forEach { s ->
                            val dur = ServiceConfig.serviceDuration(s)
                            FilterChip(
                                selected = serviceType == s,
                                onClick = { serviceType = s },
                                label = { Text("$s ($dur мин)") }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Дата", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dates.forEach { d ->
                            val iso = d.toString()
                            FilterChip(
                                selected = selectedDateIso == iso,
                                onClick = { selectedDateIso = iso },
                                label = { Text("${Validators.weekdayShortRu(d)} ${Validators.formatDateDisplay(iso).take(5)}") }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Доступное время", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                    if (availableTimes.isEmpty()) {
                        Text("На выбранную дату свободных слотов нет", color = RoseAccent, style = MaterialTheme.typography.bodySmall)
                    } else {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            availableTimes.forEach { t ->
                                FilterChip(selected = selectedTime == t, onClick = { selectedTime = t }, label = { Text(t) })
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Мастер (опционально)", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(selected = selectedMasterId == null, onClick = { selectedMasterId = null }, label = { Text("Без мастера") })
                        masters.filter { it.isActive }.forEach { m ->
                            FilterChip(selected = selectedMasterId == m.userId, onClick = { selectedMasterId = m.userId }, label = { Text(m.name) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Комментарий / жалоба") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            item {
                Button(
                    onClick = {
                        onSubmit(
                            fullName, phone, vehicleType, vehicleModel, vehicleYear,
                            serviceType, selectedDateIso, selectedTime, comment, selectedMasterId
                        )
                    },
                    enabled = fullName.isNotBlank() && selectedTime.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("offline_submit_btn")
                ) {
                    Text("Создать запись")
                }
            }
        }
    }
}
