package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BookingEntity
import com.example.domain.Validators
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionCard
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevenueDrilldownScreen(
    bookings: List<BookingEntity>,
    onOpenBookingDetail: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var periodTab by rememberSaveable { mutableIntStateOf(1) } // 0 = Сегодня, 1 = Месяц, 2 = Год
    val todayIso = remember { LocalDate.now().toString() }
    val monthPrefix = todayIso.substring(0, 7)
    val yearPrefix = todayIso.substring(0, 4)

    val completedInPeriod = remember(bookings, periodTab) {
        bookings.filter { b ->
            if (b.status != "completed") return@filter false
            when (periodTab) {
                0 -> b.bookingDate == todayIso
                1 -> b.bookingDate.startsWith(monthPrefix)
                else -> b.bookingDate.startsWith(yearPrefix)
            }
        }.sortedByDescending { it.bookingDate + it.bookingTime }
    }

    val totalSum = completedInPeriod.sumOf { it.totalAmount }
    val serviceSum = completedInPeriod.sumOf { it.priceService }
    val partsSum = completedInPeriod.sumOf { it.priceParts }
    val paidSum = completedInPeriod.sumOf { it.paidAmount }
    val avgCheck = if (completedInPeriod.isNotEmpty()) totalSum / completedInPeriod.size else 0

    val byMaster = remember(completedInPeriod) {
        completedInPeriod.groupBy { it.masterName.ifBlank { "Без мастера" } }
            .map { (name, items) -> Triple(name, items.size, items.sumOf { it.totalAmount }) }
            .sortedByDescending { it.third }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Детализация выручки") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("revenue_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                SegmentedButton(
                    selected = periodTab == 0,
                    onClick = { periodTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 3)
                ) { Text("Сегодня") }
                SegmentedButton(
                    selected = periodTab == 1,
                    onClick = { periodTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 3)
                ) { Text("Месяц") }
                SegmentedButton(
                    selected = periodTab == 2,
                    onClick = { periodTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 3)
                ) { Text("Год") }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            label = "Выручка",
                            value = "$totalSum ₽",
                            subtitle = "${completedInPeriod.size} заказ.",
                            accentColor = EmeraldAccent,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            label = "Ср. чек",
                            value = "$avgCheck ₽",
                            subtitle = "Оплачено $paidSum ₽",
                            accentColor = IndigoAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            label = "Работы",
                            value = "$serviceSum ₽",
                            subtitle = "услуги сервиса",
                            accentColor = SkyAccent,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            label = "Запчасти",
                            value = "$partsSum ₽",
                            subtitle = "комплектующие",
                            accentColor = IndigoAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (byMaster.isNotEmpty()) {
                    item {
                        SectionCard(title = "Разбивка по мастерам") {
                            byMaster.forEachIndexed { idx, (masterName, cnt, sum) ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        color = SlateBorder,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$masterName ($cnt)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "$sum ₽",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDark
                                    )
                                }
                            }
                        }
                    }
                }

                if (completedInPeriod.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Default.Payments,
                            title = "Нет завершённых заказов",
                            subtitle = "За выбранный период закрытых заказ-нарядов пока нет"
                        )
                    }
                } else {
                    items(completedInPeriod, key = { it.id }) { b ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { onOpenBookingDetail(b.id) },
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = SlateSurface),
                            border = BorderStroke(1.dp, SlateBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${b.orderNumber.ifBlank { "#${b.id}" }} · ${b.fullName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPrimary
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${Validators.formatDateDisplay(b.bookingDate)} · ${b.vehicleType} ${b.vehicleModel} · ${b.paymentForm.ifBlank { "Без формы" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted
                                    )
                                }
                                Text(
                                    text = "${b.totalAmount} ₽",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDark
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
