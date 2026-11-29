package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BookingEntity
import com.example.data.local.ClientEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.ServiceBlockEntity
import com.example.domain.OrderStatus
import com.example.domain.ScheduleUtils
import com.example.domain.ServiceConfig
import com.example.domain.Validators
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSoft
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.RoseDark
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SkyDark
import com.example.ui.theme.SkySoft
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceVariant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private fun formatNotificationTime(isoStr: String): String {
    if (isoStr.isBlank()) return ""
    return runCatching {
        val dt = LocalDateTime.parse(isoStr)
        val d = dt.toLocalDate()
        val t = dt.toLocalTime()
        val today = LocalDate.now()
        val timeFormatted = "%02d:%02d".format(t.hour, t.minute)
        when (d) {
            today -> "Сегодня в $timeFormatted"
            today.minusDays(1) -> "Вчера в $timeFormatted"
            else -> "%02d.%02d.%d в %s".format(d.dayOfMonth, d.monthValue, d.year, timeFormatted)
        }
    }.getOrElse { isoStr.take(16).replace("T", " ") }
}

@Composable
fun ClientPortalScreen(
    clientPhone: String,
    currentClient: ClientEntity?,
    bookings: List<BookingEntity>,
    blocks: List<ServiceBlockEntity>,
    notifications: List<NotificationEntity> = emptyList(),
    onMarkNotificationRead: (Long) -> Unit = {},
    onBookOnline: (
        fullName: String,
        phone: String,
        vehicleType: String,
        vehicleModel: String,
        serviceType: String,
        dateIso: String,
        timeStr: String,
        comment: String
    ) -> Unit,
    onReschedule: (Long, String, String) -> Unit,
    onCancelBooking: (Long) -> Unit,
    onSubmitFeedback: (BookingEntity, Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by rememberSaveable { mutableIntStateOf(0) } // 0 = Запись, 1 = Кабинет, 2 = Уведомления, 3 = Контакты
    var notificationFilter by rememberSaveable { mutableStateOf("Все") } // Все, Новые, Статусы, Оплаты

    var vehicleType by rememberSaveable(currentClient?.phone) {
        mutableStateOf(currentClient?.vehicleType?.ifBlank { null } ?: ServiceConfig.VEHICLES.first())
    }
    var vehicleModel by rememberSaveable(currentClient?.phone) {
        mutableStateOf(currentClient?.preferredVehicle ?: "")
    }
    var serviceType by rememberSaveable { mutableStateOf(ServiceConfig.SERVICES.first()) }
    val dates = remember { ScheduleUtils.availableDates(14) }
    var selectedDateIso by rememberSaveable { mutableStateOf(dates.first().toString()) }
    val availableTimes = remember(selectedDateIso, serviceType, bookings, blocks) {
        val d = runCatching { LocalDate.parse(selectedDateIso) }.getOrElse { LocalDate.now() }
        ScheduleUtils.availableTimes(d, serviceType, bookings, blocks, allowPastForToday = true)
            .map { it.format(DateTimeFormatter.ofPattern("HH:mm")) }
    }
    var selectedTime by rememberSaveable(availableTimes) { mutableStateOf(availableTimes.firstOrNull() ?: "") }
    var fullName by rememberSaveable(currentClient?.fullName) { mutableStateOf(currentClient?.fullName ?: "") }
    var comment by rememberSaveable { mutableStateOf("") }

    var rescheduleTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var feedbackTargetId by rememberSaveable { mutableStateOf<Long?>(null) }

    val rescheduleTarget = remember(bookings, rescheduleTargetId) {
        rescheduleTargetId?.let { id -> bookings.firstOrNull { it.id == id } }
    }
    val feedbackTarget = remember(bookings, feedbackTargetId) {
        feedbackTargetId?.let { id -> bookings.firstOrNull { it.id == id } }
    }

    val normPhone = remember(clientPhone) {
        Validators.normalizePhone(clientPhone).ifBlank { clientPhone }
    }
    val myBookings = remember(bookings, normPhone) {
        bookings.filter { it.phone == normPhone }
    }
    val unreadNotificationsCount = remember(notifications) {
        notifications.count { !it.isRead }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            SegmentedButton(
                selected = tab == 0,
                onClick = { tab = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 4)
            ) {
                Text("Запись", maxLines = 1)
            }
            SegmentedButton(
                selected = tab == 1,
                onClick = { tab = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 4)
            ) {
                Text("Кабинет", maxLines = 1)
            }
            SegmentedButton(
                selected = tab == 2,
                onClick = { tab = 2 },
                shape = SegmentedButtonDefaults.itemShape(2, 4)
            ) {
                if (unreadNotificationsCount > 0) {
                    Text("Инфо (${unreadNotificationsCount})", maxLines = 1, fontWeight = FontWeight.Bold)
                } else {
                    Text("Уведомл.", maxLines = 1)
                }
            }
            SegmentedButton(
                selected = tab == 3,
                onClick = { tab = 3 },
                shape = SegmentedButtonDefaults.itemShape(3, 4)
            ) {
                Text("Контакты", maxLines = 1)
            }
        }

        when (tab) {
            // TAB 0: ЗАПИСЬ НА СЕРВИС
            0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(MaterialTheme.shapes.large)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_service_hero),
                                contentDescription = "Сервисный центр мототехники",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            listOf(Color.Transparent, Color(0xCC0B1220))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "Онлайн-запись на сервис",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Квадроциклы, мотоциклы, снегоходы и гидроциклы",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD1D9E6)
                                )
                            }
                        }
                    }

                    item {
                        SectionCard(title = "1. Тип техники") {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ServiceConfig.VEHICLES.forEach { v ->
                                    FilterChip(
                                        selected = vehicleType == v,
                                        onClick = { vehicleType = v },
                                        label = { Text(v) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = vehicleModel,
                                onValueChange = { vehicleModel = it },
                                label = { Text("Модель (например, CFMOTO CFORCE 800 HO)") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("client_book_model"),
                                singleLine = true
                            )
                        }
                    }

                    item {
                        SectionCard(title = "2. Вид услуги") {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ServiceConfig.SERVICES.forEach { s ->
                                    FilterChip(
                                        selected = serviceType == s,
                                        onClick = { serviceType = s },
                                        label = { Text(s) }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SectionCard(title = "3. Дата и время визита") {
                            Text("Выберите удобную дату:", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                dates.forEach { d ->
                                    val iso = d.toString()
                                    FilterChip(
                                        selected = selectedDateIso == iso,
                                        onClick = { selectedDateIso = iso },
                                        label = { Text(Validators.formatDateDisplay(iso)) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("Доступное время:", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                            Spacer(Modifier.height(6.dp))
                            if (availableTimes.isEmpty()) {
                                Text(
                                    "На выбранную дату все слоты заняты. Пожалуйста, выберите другой день.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoseAccent
                                )
                            } else {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    availableTimes.forEach { t ->
                                        FilterChip(
                                            selected = selectedTime == t,
                                            onClick = { selectedTime = t },
                                            label = { Text(t) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionCard(title = "4. Контакты и подтверждение") {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("Ваше имя / ФИО *") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("client_book_name"),
                                singleLine = true
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = normPhone,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Номер телефона") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("client_book_phone"),
                                singleLine = true
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = comment,
                                onValueChange = { comment = it },
                                label = { Text("Пожелания или описание проблемы") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    onBookOnline(
                                        fullName,
                                        normPhone,
                                        vehicleType,
                                        vehicleModel,
                                        serviceType,
                                        selectedDateIso,
                                        selectedTime,
                                        comment
                                    )
                                    tab = 1
                                },
                                enabled = fullName.isNotBlank() && selectedTime.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("client_book_submit")
                            ) {
                                Text("Подтвердить запись на сервис", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // TAB 1: ЛИЧНЫЙ КАБИНЕТ И СТАТУС ТЕХНИКИ
            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Status highlight banner if there is an active ongoing order
                    val activeBooking = myBookings.firstOrNull { it.status in setOf("in_progress", "approved", "confirmed") }
                    if (activeBooking != null) {
                        item {
                            val (bgColor, accentColor, iconVec, titleText, descText) = when (activeBooking.status) {
                                "in_progress" -> Tuple5(
                                    IndigoSoft,
                                    IndigoDeep,
                                    Icons.Default.Build,
                                    "Техника принята в работу",
                                    "Ваша техника находится в ремонтной зоне у мастера ${activeBooking.masterName.ifBlank { "сервиса" }}. Вы получите уведомление по завершении."
                                )
                                "approved" -> Tuple5(
                                    EmeraldSoft,
                                    EmeraldDark,
                                    Icons.Default.CheckCircle,
                                    "Запись подтверждена",
                                    "Запись #${activeBooking.orderNumber} подтверждена на ${Validators.formatDateDisplay(activeBooking.bookingDate)} в ${activeBooking.bookingTime}."
                                )
                                else -> Tuple5(
                                    SkySoft,
                                    SkyDark,
                                    Icons.Default.CalendarMonth,
                                    "Запись ожидает подтверждения",
                                    "Запись #${activeBooking.orderNumber} принята сервисом и ожидает распределения."
                                )
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = bgColor),
                                border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = accentColor,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = iconVec,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = titleText,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "${activeBooking.vehicleType} ${activeBooking.vehicleModel} · ${activeBooking.serviceType}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = InkPrimary
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = descText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = SlateSurface),
                            border = BorderStroke(1.dp, SlateBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Профиль клиента",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = InkPrimary
                                )
                                Text(
                                    text = currentClient?.fullName?.ifBlank { "Клиент" } ?: "Клиент",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Телефон: $normPhone",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                                val techLine = "${currentClient?.vehicleType.orEmpty()} ${currentClient?.preferredVehicle.orEmpty()}".trim()
                                if (techLine.isNotEmpty()) {
                                    Text(
                                        text = "Техника: $techLine",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "История и активные заказы (${myBookings.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                        }
                    }

                    if (myBookings.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                                border = BorderStroke(1.dp, SlateBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = InkMuted,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "У вас пока нет активных записей",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = InkPrimary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Перейдите на вкладку «Запись», чтобы выбрать время",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Button(onClick = { tab = 0 }) {
                                        Text("Записаться на сервис")
                                    }
                                }
                            }
                        }
                    }

                    items(myBookings, key = { it.id }) { b ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = SlateSurface),
                            border = BorderStroke(1.dp, SlateBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = b.orderNumber.ifBlank { "Заказ #${b.id}" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = "${Validators.formatDateDisplay(b.bookingDate)} в ${b.bookingTime}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted
                                        )
                                    }
                                    StatusBadge(b.status)
                                }

                                Text(
                                    text = "${b.vehicleType} ${b.vehicleModel} · ${b.serviceType}",
                                    style = MaterialTheme.typography.bodyMedium
                                )

                                if (b.masterName.isNotBlank()) {
                                    Text(
                                        text = "Мастер: ${b.masterName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted
                                    )
                                }

                                if (b.totalAmount > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Сумма: ${b.totalAmount} ₽",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (b.paidAmount >= b.totalAmount) {
                                            Text(
                                                text = "Оплачено полностью",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = EmeraldDark,
                                                fontWeight = FontWeight.Medium
                                            )
                                        } else if (b.paidAmount > 0) {
                                            Text(
                                                text = "Оплачено: ${b.paidAmount} ₽ (долг ${b.debtAmount} ₽)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AmberDark
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (b.status in setOf("confirmed", "approved")) {
                                        OutlinedButton(
                                            onClick = { rescheduleTargetId = b.id },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Перенести")
                                        }
                                        TextButton(
                                            onClick = { onCancelBooking(b.id) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Отменить", color = RoseDark)
                                        }
                                    }
                                    if (b.status == "completed") {
                                        Button(
                                            onClick = { feedbackTargetId = b.id },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Оставить отзыв о сервисе")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // TAB 2: УВЕДОМЛЕНИЯ О ХОДЕ РАБОТ
            2 -> {
                val filteredNotifications = remember(notifications, notificationFilter) {
                    when (notificationFilter) {
                        "Новые" -> notifications.filter { !it.isRead }
                        "Статусы" -> notifications.filter {
                            it.title in setOf(
                                "Запись подтверждена",
                                "Техника принята в работу",
                                "Завершено",
                                "Запись перенесена",
                                "Запись отменена",
                                "Запись создана"
                            )
                        }
                        "Оплаты" -> notifications.filter {
                            it.type == "payment" || it.title.contains("Оплата", ignoreCase = true)
                        }
                        else -> notifications
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Column {
                            Text(
                                text = "Уведомления о ходе работ",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Следите за подтверждением записей, приемкой техники и завершением работ",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }

                    // Filter chips row
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Все", "Новые", "Статусы", "Оплаты").forEach { f ->
                                val count = when (f) {
                                    "Новые" -> notifications.count { !it.isRead }
                                    "Статусы" -> notifications.count {
                                        it.title in setOf(
                                            "Запись подтверждена",
                                            "Техника принята в работу",
                                            "Завершено",
                                            "Запись перенесена",
                                            "Запись отменена",
                                            "Запись создана"
                                        )
                                    }
                                    "Оплаты" -> notifications.count {
                                        it.type == "payment" || it.title.contains("Оплата", ignoreCase = true)
                                    }
                                    else -> notifications.size
                                }
                                FilterChip(
                                    selected = notificationFilter == f,
                                    onClick = { notificationFilter = f },
                                    label = { Text("$f ($count)") }
                                )
                            }
                        }
                    }

                    if (filteredNotifications.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                                border = BorderStroke(1.dp, SlateBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsNone,
                                        contentDescription = null,
                                        tint = InkMuted,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = if (notificationFilter == "Новые") "Все уведомления прочитаны" else "Нет уведомлений в этой категории",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InkPrimary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Оповещения о статусе записей и выполненных работах появятся здесь",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted
                                    )
                                }
                            }
                        }
                    }

                    items(filteredNotifications, key = { it.id }) { notif ->
                        val (icon, iconBg, iconTint) = when {
                            notif.title.contains("подтверждена", ignoreCase = true) ->
                                Triple(Icons.Default.CheckCircle, EmeraldSoft, EmeraldDark)
                            notif.title.contains("принята в работу", ignoreCase = true) ->
                                Triple(Icons.Default.Build, IndigoSoft, IndigoDeep)
                            notif.title.contains("Завершено", ignoreCase = true) || notif.title.contains("выполнено", ignoreCase = true) ->
                                Triple(Icons.Default.DoneAll, EmeraldSoft, EmeraldDark)
                            notif.title.contains("Оплата", ignoreCase = true) ->
                                Triple(Icons.Default.Payments, AmberSoft, AmberDark)
                            notif.title.contains("перенесена", ignoreCase = true) ->
                                Triple(Icons.Default.Schedule, AmberSoft, AmberDark)
                            notif.title.contains("отменена", ignoreCase = true) ->
                                Triple(Icons.Default.Cancel, RoseSoft, RoseDark)
                            notif.title.contains("создана", ignoreCase = true) ->
                                Triple(Icons.Default.CalendarMonth, SkySoft, SkyDark)
                            else ->
                                Triple(Icons.Default.Notifications, IndigoSoft, IndigoDeep)
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!notif.isRead) onMarkNotificationRead(notif.id)
                                },
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = if (!notif.isRead) SlateSurface else SlateSurfaceVariant.copy(alpha = 0.6f)
                            ),
                            border = BorderStroke(
                                width = if (!notif.isRead) 1.5.dp else 1.dp,
                                color = if (!notif.isRead) MaterialTheme.colorScheme.primary else SlateBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = iconBg,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = iconTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = notif.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = InkPrimary
                                        )
                                        if (!notif.isRead) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(start = 6.dp)
                                            ) {
                                                Text(
                                                    text = "НОВОЕ",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = notif.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkPrimary
                                    )

                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = formatNotificationTime(notif.createdAt),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted
                                        )

                                        if (!notif.isRead) {
                                            TextButton(
                                                onClick = { onMarkNotificationRead(notif.id) },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                            ) {
                                                Text("Прочитано", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // TAB 3: КОНТАКТЫ И ИНФОРМАЦИЯ О СЕРВИСЕ
            3 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionCard(title = ServiceConfig.SERVICE_NAME) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Text(ServiceConfig.SERVICE_ADDRESS, style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Text(ServiceConfig.SERVICE_PHONE, style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Text(ServiceConfig.SERVICE_HOURS, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    item {
                        SectionCard(title = "Специализация сервиса") {
                            Text(
                                text = "Мы выполняем полный комплекс работ для мототехники: ТО, диагностика электронных систем, ремонт двигателей и вариаторов, шиномонтаж, установка дополнительного оборудования и предсезонная подготовка.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted
                            )
                        }
                    }
                }
            }
        }
    }

    rescheduleTarget?.let { target ->
        var newDate by rememberSaveable(target.id) { mutableStateOf(dates.first().toString()) }
        val slots = remember(newDate, bookings, blocks) {
            val d = runCatching { LocalDate.parse(newDate) }.getOrElse { LocalDate.now() }
            ScheduleUtils.availableTimes(d, target.serviceType, bookings, blocks, excludeBookingId = target.id, allowPastForToday = true)
                .map { it.format(DateTimeFormatter.ofPattern("HH:mm")) }
        }
        var newTime by rememberSaveable(slots) { mutableStateOf(slots.firstOrNull() ?: "") }

        AlertDialog(
            onDismissRequest = { rescheduleTargetId = null },
            title = { Text("Перенос записи #${target.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        dates.take(7).forEach { d ->
                            val iso = d.toString()
                            FilterChip(selected = newDate == iso, onClick = { newDate = iso }, label = { Text(Validators.formatDateDisplay(iso).take(5)) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        slots.forEach { t ->
                            FilterChip(selected = newTime == t, onClick = { newTime = t }, label = { Text(t) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = newTime.isNotBlank(),
                    onClick = {
                        onReschedule(target.id, newDate, newTime)
                        rescheduleTargetId = null
                    }
                ) { Text("Перенести") }
            },
            dismissButton = {
                TextButton(onClick = { rescheduleTargetId = null }) { Text("Отмена") }
            }
        )
    }

    feedbackTarget?.let { target ->
        var rating by rememberSaveable(target.id) { mutableIntStateOf(5) }
        var fbComment by rememberSaveable(target.id) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { feedbackTargetId = null },
            title = { Text("Оценка визита") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = "Оценка $star",
                                    tint = if (star <= rating) AmberAccent else InkMuted
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = fbComment,
                        onValueChange = { fbComment = it },
                        label = { Text("Ваш отзыв") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitFeedback(target, rating, fbComment)
                    feedbackTargetId = null
                }) { Text("Отправить") }
            },
            dismissButton = {
                TextButton(onClick = { feedbackTargetId = null }) { Text("Отмена") }
            }
        )
    }
}

private data class Tuple5<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)
