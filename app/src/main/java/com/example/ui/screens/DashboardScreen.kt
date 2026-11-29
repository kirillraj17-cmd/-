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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.ServiceConfig
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GradientBarChart
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.RoseDark
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SlateBorder
import com.example.ui.viewmodel.DashboardSummary

@Composable
fun DashboardScreen(
    summary: DashboardSummary,
    onOpenBookingsFiltered: (String) -> Unit,
    onOpenBookingDetail: (Long) -> Unit,
    onOpenOfflineBooking: () -> Unit,
    onOpenRevenueDrilldown: () -> Unit,
    onOpenMasterDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Обзор сервиса",
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = ServiceConfig.SERVICE_ADDRESS,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                Button(
                    onClick = onOpenOfflineBooking,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_offline_booking_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Запись")
                }
            }
        }

        // Row 1 KPI: Operational counts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    label = "Сегодня",
                    value = "${summary.todayCount}",
                    subtitle = "активных",
                    accentColor = SkyAccent,
                    onClick = { onOpenBookingsFiltered("") },
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    label = "Ожидают",
                    value = "${summary.pendingCount}",
                    subtitle = "подтв.",
                    accentColor = AmberAccent,
                    onClick = { onOpenBookingsFiltered("confirmed") },
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    label = "В работе",
                    value = "${summary.inProgressCount}",
                    subtitle = "постов: ${ServiceConfig.SERVICE_POSTS}",
                    accentColor = EmeraldAccent,
                    onClick = { onOpenBookingsFiltered("in_progress") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Row 2 KPI: Revenue & Debts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    label = "Месяц",
                    value = "${summary.revMonth} ₽",
                    subtitle = "${summary.revMonthCount} заверш.",
                    accentColor = IndigoAccent,
                    onClick = onOpenRevenueDrilldown,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    label = "Год",
                    value = "${summary.revYear} ₽",
                    subtitle = "${summary.revYearCount} заверш.",
                    accentColor = EmeraldAccent,
                    onClick = onOpenRevenueDrilldown,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    label = "Долги",
                    value = "${summary.debtsSum} ₽",
                    subtitle = "${summary.debtsCount} заказ.",
                    accentColor = if (summary.debtsSum > 0) RoseAccent else EmeraldAccent,
                    onClick = { onOpenBookingsFiltered("") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Attention block
        if (summary.tomorrowNoMasterCount > 0 || summary.completedNoPriceCount > 0 || summary.overdueCount > 0 || summary.debtsCount > 0) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = AmberSoft),
                    border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = AmberDark)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Требуют внимания",
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberDark
                            )
                        }
                        if (summary.overdueCount > 0) {
                            Text("• Просроченные активные записи: ${summary.overdueCount}", style = MaterialTheme.typography.bodyMedium, color = AmberDark)
                        }
                        if (summary.tomorrowNoMasterCount > 0) {
                            Text("• На завтра без назначенного мастера: ${summary.tomorrowNoMasterCount}", style = MaterialTheme.typography.bodyMedium, color = AmberDark)
                        }
                        if (summary.completedNoPriceCount > 0) {
                            Text("• Завершены без указания стоимости: ${summary.completedNoPriceCount}", style = MaterialTheme.typography.bodyMedium, color = AmberDark)
                        }
                        if (summary.debtsCount > 0) {
                            Text("• Неоплаченный остаток по заказ-нарядам: ${summary.debtsSum} ₽ (${summary.debtsCount})", style = MaterialTheme.typography.bodyMedium, color = RoseDark)
                        }
                    }
                }
            }
        }

        // 30-day revenue chart
        item {
            SectionCard(
                title = "Выручка за 30 дней",
                trailing = {
                    OutlinedButton(
                        onClick = onOpenRevenueDrilldown,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Детали")
                    }
                }
            ) {
                GradientBarChart(
                    values = summary.chart30Days.map { it.shortLabel to it.revenue }
                )
            }
        }

        // Today's bookings
        item {
            SectionCard(title = "Записи на сегодня") {
                if (summary.todayBookings.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Default.CalendarToday,
                        title = "На сегодня записей нет",
                        subtitle = "Создайте офлайн-запись или откройте календарь"
                    )
                } else {
                    summary.todayBookings.forEachIndexed { idx, b ->
                        if (idx > 0) HorizontalDivider(color = SlateBorder, modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { onOpenBookingDetail(b.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = b.bookingTime,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.fullName, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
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

        // Masters 30-day performance
        if (summary.mastersPerformance.isNotEmpty()) {
            item {
                SectionCard(title = "Мастера за 30 дней") {
                    summary.mastersPerformance.forEachIndexed { idx, m ->
                        if (idx > 0) HorizontalDivider(color = SlateBorder, modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { onOpenMasterDetail(m.userId) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.name, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                Text(
                                    "Завершено: ${m.completedCount}/${m.totalCount} · Загрузка ${m.utilizationPercent}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "${m.revenue} ₽",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDark
                                )
                                Text(
                                    "ЗП ${m.earningsAmount} ₽",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
