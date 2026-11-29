package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.BookingPartEntity
import com.example.data.local.BookingWorkEntity
import com.example.data.local.MasterEntity
import com.example.domain.OrderStatus
import com.example.domain.ServiceConfig
import com.example.domain.UserRole
import com.example.domain.Validators
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.RoseDark
import com.example.ui.theme.SlateBorder
import com.example.ui.viewmodel.ServiceViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingDetailScreen(
    bookingId: Long,
    viewModel: ServiceViewModel,
    masters: List<MasterEntity>,
    currentRole: UserRole,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val booking by viewModel.observeBooking(bookingId).collectAsStateWithLifecycle(initialValue = null)
    val dbWorks by viewModel.observeBookingWorks(bookingId).collectAsStateWithLifecycle(initialValue = emptyList())
    val dbParts by viewModel.observeBookingParts(bookingId).collectAsStateWithLifecycle(initialValue = emptyList())
    val payments by viewModel.observePayments(bookingId).collectAsStateWithLifecycle(initialValue = emptyList())
    val catalogWorks by viewModel.filteredWorks.collectAsStateWithLifecycle()
    val catalogParts by viewModel.filteredParts.collectAsStateWithLifecycle()
    val workFilter by viewModel.workFilter.collectAsStateWithLifecycle()
    val partFilter by viewModel.partFilter.collectAsStateWithLifecycle()

    val currentBooking = booking
    if (currentBooking == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Запись #$bookingId") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                        }
                    }
                )
            }
        ) { pad ->
            Column(modifier = Modifier.padding(pad).padding(20.dp)) {
                Text("Запись не найдена", style = MaterialTheme.typography.titleMedium)
            }
        }
        return
    }

    val isMasterReadonlyPrices = currentRole == UserRole.MASTER
    val canEditFields = currentRole == UserRole.OWNER || currentRole == UserRole.MANAGER

    var fullName by rememberSaveable(currentBooking.id) { mutableStateOf(currentBooking.fullName) }
    var phone by rememberSaveable(currentBooking.id) { mutableStateOf(currentBooking.phone) }
    var vehicleType by rememberSaveable(currentBooking.id) { mutableStateOf(currentBooking.vehicleType) }
    var vehicleModel by rememberSaveable(currentBooking.id) { mutableStateOf(currentBooking.vehicleModel) }
    var vehicleYear by rememberSaveable(currentBooking.id) { mutableStateOf(currentBooking.vehicleYear) }
    var vin by rememberSaveable(currentBooking.id) { mutableStateOf(currentBooking.vin) }
    var engineNo by rememberSaveable(currentBooking.id) { mutableStateOf(currentBooking.engineNo) }
    var mileageStr by rememberSaveable(currentBooking.id) { mutableStateOf(currentBooking.mileage?.toString() ?: "") }
    var serviceType by rememberSaveable(currentBooking.id) { mutableStateOf(currentBooking.serviceType) }
    var paymentForm by rememberSaveable(currentBooking.id) { mutableStateOf(currentBooking.paymentForm) }
    var isWarranty by rememberSaveable(currentBooking.id) { mutableStateOf(currentBooking.isWarranty) }
    var selectedMasterId by rememberSaveable(currentBooking.id) { mutableStateOf(currentBooking.masterId) }
    var comment by rememberSaveable(currentBooking.id) { mutableStateOf(currentBooking.comment) }
    var managerComment by rememberSaveable(currentBooking.id) { mutableStateOf(currentBooking.managerComment) }

    val editWorks = remember(currentBooking.id) { mutableStateListOf<BookingWorkEntity>() }
    val editParts = remember(currentBooking.id) { mutableStateListOf<BookingPartEntity>() }

    LaunchedEffect(dbWorks) {
        editWorks.clear()
        editWorks.addAll(dbWorks)
    }
    LaunchedEffect(dbParts) {
        editParts.clear()
        editParts.addAll(dbParts)
    }

    val defaultRate = Validators.defaultHourRate(vehicleType, vehicleModel)
    val liveWorksTotal = editWorks.sumOf { it.price }
    val livePartsTotal = editParts.sumOf { it.price * it.qty }
    val liveGrandTotal = liveWorksTotal + livePartsTotal
    val liveDebt = (liveGrandTotal - currentBooking.paidAmount).coerceAtLeast(0)

    var showWorkPicker by rememberSaveable { mutableStateOf(false) }
    var showPartPicker by rememberSaveable { mutableStateOf(false) }
    var showPaymentDialog by rememberSaveable { mutableStateOf(false) }
    var workOrderPreviewText by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var masterDropdownOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(currentBooking.orderNumber.ifBlank { "Запись #${currentBooking.id}" })
                        Text(
                            "${Validators.formatDateDisplay(currentBooking.bookingDate)} ${currentBooking.bookingTime} · ${currentBooking.fullName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    if (canEditFields) {
                        IconButton(onClick = {
                            workOrderPreviewText = viewModel.buildWorkOrderText(
                                currentBooking.copy(
                                    fullName = fullName, phone = phone, vehicleType = vehicleType,
                                    vehicleModel = vehicleModel, vehicleYear = vehicleYear, vin = vin,
                                    engineNo = engineNo, mileage = mileageStr.toIntOrNull(),
                                    paymentForm = paymentForm, isWarranty = isWarranty,
                                    priceService = liveWorksTotal, priceParts = livePartsTotal
                                ),
                                editWorks.toList(),
                                editParts.toList(),
                                isWarranty
                            )
                        }) {
                            Icon(Icons.Default.Print, contentDescription = "Заказ-наряд")
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = RoseAccent)
                        }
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
            // Status & Transitions
            item {
                SectionCard(
                    title = "Статус заказ-наряда",
                    trailing = { StatusBadge(currentBooking.status) }
                ) {
                    val status = OrderStatus.fromKey(currentBooking.status)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (canEditFields && status == OrderStatus.CONFIRMED) {
                            Button(onClick = { viewModel.transitionStatus(bookingId, OrderStatus.APPROVED) }) {
                                Text("Подтвердить")
                            }
                        }
                        if (status in listOf(OrderStatus.CONFIRMED, OrderStatus.APPROVED)) {
                            Button(onClick = { viewModel.transitionStatus(bookingId, OrderStatus.IN_PROGRESS) }) {
                                Text("Взять в работу")
                            }
                        }
                        if (status == OrderStatus.IN_PROGRESS) {
                            Button(onClick = { viewModel.transitionStatus(bookingId, OrderStatus.COMPLETED) }) {
                                Text("Завершить")
                            }
                        }
                        if (canEditFields && status !in listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED)) {
                            OutlinedButton(
                                onClick = { viewModel.transitionStatus(bookingId, OrderStatus.CANCELLED) },
                                border = BorderStroke(1.dp, RoseAccent)
                            ) {
                                Text("Отменить", color = RoseDark)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Ставка н/ч: ${if (Validators.isCfmotoVehicle(vehicleType, vehicleModel)) "CFMOTO — 3000 ₽" else "Стандарт — 3700 ₽"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }

            // Financials & Core Payments (Owner/Manager)
            if (!isMasterReadonlyPrices) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        KpiMetricCard(
                            label = "Итого",
                            value = "$liveGrandTotal ₽",
                            subtitle = "Работы $liveWorksTotal + Запч. $livePartsTotal",
                            accentColor = IndigoAccent,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            label = "Оплачено",
                            value = "${currentBooking.paidAmount} ₽",
                            subtitle = if (liveDebt > 0) "Долг $liveDebt ₽" else "Оплачено полностью",
                            accentColor = if (liveDebt > 0) RoseAccent else EmeraldAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Client & Vehicle
            item {
                SectionCard(title = "Клиент и техника") {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { if (canEditFields) fullName = it },
                        readOnly = !canEditFields,
                        label = { Text("ФИО клиента") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { if (canEditFields) phone = it },
                        readOnly = !canEditFields,
                        label = { Text("Телефон") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ServiceConfig.VEHICLES.forEach { v ->
                            FilterChip(
                                selected = vehicleType == v,
                                onClick = { if (canEditFields) vehicleType = v },
                                label = { Text(v) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = vehicleModel,
                            onValueChange = { vehicleModel = it },
                            label = { Text("Модель") },
                            modifier = Modifier.weight(2f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = vehicleYear,
                            onValueChange = { vehicleYear = it },
                            label = { Text("Год") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = vin,
                            onValueChange = { vin = it },
                            label = { Text("VIN") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = mileageStr,
                            onValueChange = { mileageStr = it.filter { c -> c.isDigit() } },
                            label = { Text("Пробег (км)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = engineNo,
                        onValueChange = { engineNo = it },
                        label = { Text("№ двигателя") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    if (canEditFields) {
                        Spacer(Modifier.height(8.dp))
                        ExposedDropdownMenuBox(
                            expanded = masterDropdownOpen,
                            onExpandedChange = { masterDropdownOpen = it }
                        ) {
                            val mName = masters.firstOrNull { it.userId == selectedMasterId }?.name ?: "— не назначен —"
                            OutlinedTextField(
                                value = mName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Мастер") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = masterDropdownOpen) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = masterDropdownOpen,
                                onDismissRequest = { masterDropdownOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("— не назначен —") },
                                    onClick = {
                                        selectedMasterId = null
                                        masterDropdownOpen = false
                                    }
                                )
                                masters.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(m.name) },
                                        onClick = {
                                            selectedMasterId = m.userId
                                            masterDropdownOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Гарантийный ремонт", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = isWarranty, onCheckedChange = { isWarranty = it })
                        }

                        Spacer(Modifier.height(6.dp))
                        Text("Форма оплаты (обязательна для завершения)", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ServiceConfig.PAYMENT_FORMS.forEach { pf ->
                                FilterChip(
                                    selected = paymentForm == pf,
                                    onClick = { paymentForm = pf },
                                    label = { Text(pf) }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Комментарий клиента / неисправность") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (canEditFields) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = managerComment,
                            onValueChange = { managerComment = it },
                            label = { Text("Комментарий менеджера") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Line-item Works
            item {
                SectionCard(
                    title = "Работы (${editWorks.size})",
                    trailing = {
                        TextButton(onClick = { showWorkPicker = true }) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Добавить")
                        }
                    }
                ) {
                    if (editWorks.isEmpty()) {
                        Text("Работы не добавлены", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    } else {
                        editWorks.forEachIndexed { idx, w ->
                            if (idx > 0) HorizontalDivider(color = SlateBorder, modifier = Modifier.padding(vertical = 8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(w.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    val nh = if (!isMasterReadonlyPrices && w.price > 0) {
                                        String.format("%.2f", w.price.toDouble() / defaultRate)
                                    } else w.normHours.toString()
                                    Text(
                                        if (isMasterReadonlyPrices) "$nh н/ч" else "$nh н/ч × $defaultRate ₽",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted
                                    )
                                }
                                if (!isMasterReadonlyPrices) {
                                    OutlinedTextField(
                                        value = w.price.toString(),
                                        onValueChange = { raw ->
                                            val p = raw.filter { it.isDigit() }.toIntOrNull() ?: 0
                                            editWorks[idx] = w.copy(price = p, hourRate = defaultRate)
                                        },
                                        label = { Text("₽") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.width(105.dp),
                                        singleLine = true
                                    )
                                }
                                IconButton(onClick = { editWorks.removeAt(idx) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Удалить работу", tint = RoseAccent)
                                }
                            }
                        }
                    }
                }
            }

            // Line-item Parts
            item {
                SectionCard(
                    title = "Запчасти (${editParts.size})",
                    trailing = {
                        TextButton(onClick = { showPartPicker = true }) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Добавить")
                        }
                    }
                ) {
                    if (editParts.isEmpty()) {
                        Text("Запчасти не добавлены", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    } else {
                        editParts.forEachIndexed { idx, p ->
                            if (idx > 0) HorizontalDivider(color = SlateBorder, modifier = Modifier.padding(vertical = 8.dp))
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(p.name.ifBlank { p.article }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text("Арт.: ${p.article}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                    }
                                    IconButton(onClick = { editParts.removeAt(idx) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Удалить запчасть", tint = RoseAccent)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = p.qty.toString(),
                                        onValueChange = { raw ->
                                            val q = raw.filter { it.isDigit() }.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                            editParts[idx] = p.copy(qty = q)
                                        },
                                        label = { Text("Кол-во") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    if (!isMasterReadonlyPrices) {
                                        OutlinedTextField(
                                            value = p.price.toString(),
                                            onValueChange = { raw ->
                                                val pr = raw.filter { it.isDigit() }.toIntOrNull() ?: 0
                                                editParts[idx] = p.copy(price = pr)
                                            },
                                            label = { Text("Цена ₽") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1.4f),
                                            singleLine = true
                                        )
                                        Text(
                                            "= ${p.price * p.qty} ₽",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Save button
            item {
                Button(
                    onClick = {
                        viewModel.saveBookingDetails(
                            currentBooking.copy(
                                fullName = fullName,
                                phone = phone,
                                vehicleType = vehicleType,
                                vehicleModel = vehicleModel,
                                vehicleYear = vehicleYear,
                                vin = vin,
                                engineNo = engineNo,
                                mileage = mileageStr.toIntOrNull(),
                                serviceType = serviceType,
                                paymentForm = paymentForm,
                                isWarranty = isWarranty,
                                masterId = selectedMasterId,
                                comment = comment,
                                managerComment = managerComment
                            ),
                            editWorks.toList(),
                            editParts.toList()
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_booking_btn")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Сохранить изменения")
                }
            }

            // Payments History (Owner/Manager)
            if (canEditFields) {
                item {
                    SectionCard(
                        title = "Платежи (core)",
                        trailing = {
                            OutlinedButton(onClick = { showPaymentDialog = true }) {
                                Icon(Icons.Default.Payments, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Внести")
                            }
                        }
                    ) {
                        if (payments.isEmpty()) {
                            Text("Платежей пока нет", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        } else {
                            payments.forEachIndexed { idx, pay ->
                                if (idx > 0) HorizontalDivider(color = SlateBorder, modifier = Modifier.padding(vertical = 6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val sign = if (pay.direction == "out") "-" else "+"
                                        Text(
                                            "$sign${pay.amount} ₽ (${pay.method})${if (pay.status == "void") " · АННУЛИРОВАН" else ""}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (pay.status == "void") InkMuted else if (pay.direction == "out") RoseDark else InkPrimary
                                        )
                                        if (pay.comment.isNotBlank()) {
                                            Text(pay.comment, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                        }
                                    }
                                    if (pay.status == "completed") {
                                        TextButton(onClick = { viewModel.voidPayment(pay.id, bookingId) }) {
                                            Text("Отменить", color = RoseDark)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWorkPicker) {
        WorkCatalogPickerDialog(
            works = catalogWorks,
            searchQuery = workFilter.search,
            onSearchChange = { q -> viewModel.updateWorkFilter { it.copy(search = q) } },
            defaultRate = defaultRate,
            onPickCatalogWork = { w ->
                val price = if (w.normHours > 0) (w.normHours * defaultRate).toInt() else w.price
                editWorks.add(
                    BookingWorkEntity(
                        bookingId = bookingId,
                        code = w.code,
                        name = w.name,
                        normHours = w.normHours,
                        hourRate = defaultRate,
                        price = price
                    )
                )
            },
            onAddCustomWork = { name, norm, price ->
                editWorks.add(
                    BookingWorkEntity(
                        bookingId = bookingId,
                        code = "",
                        name = name,
                        normHours = norm,
                        hourRate = defaultRate,
                        price = price
                    )
                )
            },
            onDismiss = { showWorkPicker = false }
        )
    }

    if (showPartPicker) {
        PartCatalogPickerDialog(
            parts = catalogParts,
            searchQuery = partFilter.search,
            onSearchChange = { q -> viewModel.updatePartFilter { it.copy(search = q) } },
            onPickCatalogPart = { p ->
                editParts.add(
                    BookingPartEntity(
                        bookingId = bookingId,
                        article = p.article,
                        name = p.name,
                        qty = 1,
                        price = p.price
                    )
                )
            },
            onAddCustomPart = { art, name, qty, price ->
                editParts.add(
                    BookingPartEntity(
                        bookingId = bookingId,
                        article = art,
                        name = name,
                        qty = qty,
                        price = price
                    )
                )
            },
            onDismiss = { showPartPicker = false }
        )
    }

    if (showPaymentDialog) {
        AddPaymentDialog(
            suggestedAmount = liveDebt,
            onSubmit = { amount, dir, method, payComment ->
                viewModel.addPayment(bookingId, amount, dir, method, payComment)
            },
            onDismiss = { showPaymentDialog = false }
        )
    }

    if (workOrderPreviewText != null) {
        val text = workOrderPreviewText ?: ""
        AlertDialog(
            onDismissRequest = { workOrderPreviewText = null },
            title = { Text(if (isWarranty) "Гарантийный заказ-наряд" else "Заказ-наряд") },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    item {
                        Text(text, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Заказ-наряд ${currentBooking.orderNumber}")
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Отправить заказ-наряд"))
                    }
                ) { Text("Поделиться") }
            },
            dismissButton = {
                TextButton(onClick = { workOrderPreviewText = null }) { Text("Закрыть") }
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить запись?") },
            text = { Text("Запись #${currentBooking.id} (${currentBooking.fullName}) будет удалена безвозвратно.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = RoseAccent),
                    onClick = {
                        confirmDelete = false
                        viewModel.deleteBooking(bookingId, onDeleted = onBack)
                    }
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
            }
        )
    }
}
