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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.local.BookingEntity
import com.example.data.local.MasterEntity
import com.example.domain.UserRole
import com.example.domain.Validators
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusBadge
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.RoseDark
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface

@Composable
fun BookingsScreen(
    bookings: List<BookingEntity>,
    masters: List<MasterEntity>,
    currentRole: UserRole,
    selectedMasterId: Long,
    initialStatusFilter: String = "",
    onOpenBookingDetail: (Long) -> Unit,
    onOpenNewBooking: () -> Unit,
    modifier: Modifier = Modifier
) {
    var search by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable(initialStatusFilter) { mutableStateOf(initialStatusFilter) }
    var masterFilterId by rememberSaveable { mutableStateOf<Long?>(null) }

    val statusChips = listOf(
        "" to "Все",
        "confirmed" to "Ожидают",
        "approved" to "Подтверждены",
        "in_progress" to "В работе",
        "completed" to "Завершены",
        "cancelled" to "Отменены"
    )

    val filtered = remember(bookings, search, statusFilter, masterFilterId, currentRole, selectedMasterId) {
        bookings.filter { b ->
            if (currentRole == UserRole.MASTER && b.masterId != selectedMasterId) return@filter false
            if (statusFilter.isNotEmpty() && b.status != statusFilter) return@filter false
            if (masterFilterId != null && b.masterId != masterFilterId) return@filter false
            if (search.isNotBlank()) {
                val q = search.trim().lowercase()
                val match = b.fullName.lowercase().contains(q) ||
                    b.phone.lowercase().contains(q) ||
                    b.id.toString() == q ||
                    b.orderNumber.lowercase().contains(q) ||
                    b.vehicleModel.lowercase().contains(q)
                if (!match) return@filter false
            }
            true
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (currentRole == UserRole.OWNER || currentRole == UserRole.MANAGER) {
                FloatingActionButton(
                    onClick = onOpenNewBooking,
                    modifier = Modifier.testTag("fab_new_booking")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Новая запись")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bookings_search_input"),
                    placeholder = { Text("Поиск: ФИО, телефон, № заказа, модель") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    statusChips.forEach { (key, label) ->
                        FilterChip(
                            selected = statusFilter == key,
                            onClick = { statusFilter = key },
                            label = { Text(label) }
                        )
                    }
                }

                if (currentRole != UserRole.MASTER && masters.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = masterFilterId == null,
                            onClick = { masterFilterId = null },
                            label = { Text("Все мастера") }
                        )
                        masters.forEach { m ->
                            FilterChip(
                                selected = masterFilterId == m.userId,
                                onClick = { masterFilterId = if (masterFilterId == m.userId) null else m.userId },
                                label = { Text(m.name) }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.DirectionsCar,
                    title = "Записи не найдены",
                    subtitle = "Измените фильтры или создайте новую запись"
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { b ->
                        BookingCardItem(
                            booking = b,
                            onClick = { onOpenBookingDetail(b.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BookingCardItem(
    booking: BookingEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("booking_card_${booking.id}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, SlateBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${booking.orderNumber.ifBlank { "#${booking.id}" }} · ${Validators.formatDateDisplay(booking.bookingDate)} ${booking.bookingTime}",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkMuted
                )
                StatusBadge(booking.status)
            }
            Text(
                text = booking.fullName,
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary
            )
            Text(
                text = "${booking.vehicleType}${if (booking.vehicleModel.isNotBlank()) " (${booking.vehicleModel})" else ""} · ${booking.serviceType}",
                style = MaterialTheme.typography.bodyMedium,
                color = InkMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (booking.masterName.isNotBlank()) "Мастер: ${booking.masterName}" else "Мастер не назначен",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (booking.isWarranty) {
                        Surface(shape = MaterialTheme.shapes.small, color = IndigoSoft) {
                            Text(
                                text = "Гарантия",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (booking.debtAmount > 0 && booking.totalAmount > 0) {
                        Surface(shape = MaterialTheme.shapes.small, color = RoseSoft) {
                            Text(
                                text = "Долг ${booking.debtAmount} ₽",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoseDark,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (booking.totalAmount > 0) {
                        Text(
                            text = "${booking.totalAmount} ₽",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                }
            }
        }
    }
}
