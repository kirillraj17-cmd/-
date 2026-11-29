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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.AuditEventEntity
import com.example.data.local.BookingEntity
import com.example.data.local.ClientEntity
import com.example.data.local.MasterEntity
import com.example.data.local.StaffUserEntity
import com.example.data.repository.ActionResult
import com.example.domain.ServiceConfig
import com.example.domain.UserRole
import com.example.domain.Validators
import com.example.ui.components.GradientBarChart
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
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
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.RoseDark
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.viewmodel.AnalyticsSummary
import com.example.ui.viewmodel.MasterPerformanceRow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OperationsHubScreen(
    currentRole: UserRole,
    currentStaffUserId: Long?,
    analytics: AnalyticsSummary,
    bookings: List<BookingEntity>,
    clients: List<ClientEntity>,
    masters: List<MasterEntity>,
    staffUsers: List<StaffUserEntity>,
    mastersPerformance: List<MasterPerformanceRow>,
    auditEvents: List<AuditEventEntity>,
    onOpenBookingDetail: (Long) -> Unit,
    onSaveClient: (ClientEntity) -> Unit,
    onSaveMaster: (MasterEntity) -> Unit,
    onDeleteMaster: (Long) -> Unit,
    onSaveStaffUser: suspend (StaffUserEntity) -> ActionResult<StaffUserEntity>,
    onDeleteStaffUser: (Long) -> Unit,
    onExportCsv: () -> String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isOwner = currentRole == UserRole.OWNER
    var selectedTab by rememberSaveable(isOwner) { mutableIntStateOf(if (isOwner) 0 else 1) }

    var clientSearch by rememberSaveable { mutableStateOf("") }
    var selectedClientPhone by rememberSaveable { mutableStateOf<String?>(null) }
    var editingClientPhone by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedMasterPerfId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showAddMaster by rememberSaveable { mutableStateOf(false) }

    var showStaffDialog by rememberSaveable { mutableStateOf(false) }
    var editingStaffId by rememberSaveable { mutableStateOf<Long?>(null) }

    val selectedClient = remember(clients, selectedClientPhone) {
        selectedClientPhone?.let { p -> clients.firstOrNull { it.phone == p } }
    }
    val editingClient = remember(clients, editingClientPhone) {
        editingClientPhone?.let { p -> clients.firstOrNull { it.phone == p } }
    }
    val selectedMasterPerf = remember(mastersPerformance, selectedMasterPerfId) {
        selectedMasterPerfId?.let { id -> mastersPerformance.firstOrNull { it.userId == id } }
    }

    val ownerTabs = listOf("Аналитика", "Клиенты", "Мастера", "Доступ", "Логи")

    Column(modifier = modifier.fillMaxSize()) {
        if (isOwner) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab.coerceIn(0, ownerTabs.lastIndex),
                containerColor = SlateSurface,
                contentColor = IndigoDeep,
                edgePadding = 12.dp
            ) {
                ownerTabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                maxLines = 1,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("ops_tab_$idx")
                    )
                }
            }
        } else {
            Surface(
                color = SlateSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "База клиентов (${clients.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }

        val activeTab = if (isOwner) selectedTab else 1

        when (activeTab) {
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
                        it.fullName.lowercase().contains(q) ||
                            it.phone.lowercase().contains(q) ||
                            it.preferredVehicle.lowercase().contains(q)
                    }
                }
                Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = clientSearch,
                        onValueChange = { clientSearch = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("clients_search_input"),
                        placeholder = { Text("Поиск клиента по ФИО, телефону или технике") },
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
                                    .clickable { selectedClientPhone = client.phone }
                                    .testTag("client_card_${client.phone}"),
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
                                        val vehicleDesc = "${client.vehicleType} ${client.preferredVehicle}".trim()
                                        Text(
                                            if (vehicleDesc.isNotEmpty()) "${client.phone} · $vehicleDesc" else client.phone,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("$cRev ₽", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${cBookings.size} зап.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                    }
                                    if (isOwner) {
                                        Spacer(Modifier.width(4.dp))
                                        IconButton(
                                            onClick = { editingClientPhone = client.phone },
                                            modifier = Modifier.testTag("edit_client_btn_${client.phone}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Редактировать клиента",
                                                tint = IndigoDeep
                                            )
                                        }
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
                                .clickable { if (perf != null) selectedMasterPerfId = perf.userId },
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Служебный доступ", style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    "Сотрудники, должности, логины и пароли",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            Button(
                                onClick = {
                                    editingStaffId = null
                                    showStaffDialog = true
                                },
                                modifier = Modifier.testTag("add_staff_user_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Добавить")
                            }
                        }
                    }

                    items(staffUsers, key = { it.id }) { staff ->
                        val roleEnum = UserRole.entries.firstOrNull { it.key == staff.role } ?: UserRole.MASTER
                        val isSelf = staff.id == currentStaffUserId
                        val (roleBg, roleFg) = when (roleEnum) {
                            UserRole.OWNER -> AmberSoft to AmberDark
                            UserRole.MANAGER -> IndigoSoft to IndigoDeep
                            else -> EmeraldSoft to EmeraldDark
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editingStaffId = staff.id
                                    showStaffDialog = true
                                }
                                .testTag("staff_card_${staff.username}"),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = SlateSurface),
                            border = BorderStroke(1.dp, if (isSelf) IndigoAccent else SlateBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = staff.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = InkPrimary
                                        )
                                        if (isSelf) {
                                            Surface(shape = MaterialTheme.shapes.small, color = IndigoSoft) {
                                                Text(
                                                    text = "Вы",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = IndigoDeep,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${staff.positionTitle} · логин: ${staff.username}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(shape = MaterialTheme.shapes.small, color = roleBg) {
                                            Text(
                                                text = roleEnum.labelRu,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = roleFg,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = if (staff.isActive) EmeraldSoft else RoseSoft
                                        ) {
                                            Text(
                                                text = if (staff.isActive) "Активен" else "Отключён",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (staff.isActive) EmeraldDark else RoseDark,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editingStaffId = staff.id
                                        showStaffDialog = true
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Редактировать сотрудника", tint = IndigoDeep)
                                }
                            }
                        }
                    }
                }
            }

            4 -> {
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
            onDismissRequest = { selectedClientPhone = null },
            title = { Text(client.fullName) },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        Text("Телефон: ${client.phone}", style = MaterialTheme.typography.bodyMedium)
                        val tech = "${client.vehicleType} ${client.preferredVehicle} ${client.vehicleYear}".trim()
                        if (tech.isNotBlank()) {
                            Text("Техника: $tech", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                        if (client.vin.isNotBlank()) Text("VIN: ${client.vin}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        if (client.engineNo.isNotBlank()) Text("№ двигателя: ${client.engineNo}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        if (client.notes.isNotBlank()) Text("Заметки: ${client.notes}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        Spacer(Modifier.height(6.dp))
                        Text("История записей (${cBookings.size}):", style = MaterialTheme.typography.titleSmall)
                    }
                    items(cBookings, key = { it.id }) { b ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedClientPhone = null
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
                if (isOwner) {
                    Button(
                        onClick = {
                            selectedClientPhone = null
                            editingClientPhone = client.phone
                        },
                        modifier = Modifier.testTag("client_detail_edit_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Редактировать")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedClientPhone = null }) { Text("Закрыть") }
            }
        )
    }

    editingClient?.let { client ->
        var fullName by rememberSaveable(client.phone) { mutableStateOf(client.fullName) }
        var vehicleType by rememberSaveable(client.phone) { mutableStateOf(client.vehicleType.ifBlank { ServiceConfig.VEHICLES.first() }) }
        var preferredVehicle by rememberSaveable(client.phone) { mutableStateOf(client.preferredVehicle) }
        var vehicleYear by rememberSaveable(client.phone) { mutableStateOf(client.vehicleYear) }
        var vin by rememberSaveable(client.phone) { mutableStateOf(client.vin) }
        var engineNo by rememberSaveable(client.phone) { mutableStateOf(client.engineNo) }
        var notes by rememberSaveable(client.phone) { mutableStateOf(client.notes) }
        var password by rememberSaveable(client.phone) { mutableStateOf(client.password) }
        var errorText by rememberSaveable(client.phone) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingClientPhone = null },
            title = { Text("Карточка клиента") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Телефон: ${client.phone}", style = MaterialTheme.typography.labelLarge, color = InkMuted)
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; errorText = null },
                        label = { Text("ФИО клиента *") },
                        modifier = Modifier.fillMaxWidth().testTag("edit_client_name_input"),
                        singleLine = true
                    )
                    Text("Тип техники", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ServiceConfig.VEHICLES.forEach { v ->
                            FilterChip(
                                selected = vehicleType == v,
                                onClick = { vehicleType = v },
                                label = { Text(v) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = preferredVehicle,
                            onValueChange = { preferredVehicle = it },
                            label = { Text("Модель") },
                            modifier = Modifier.weight(2f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = vehicleYear,
                            onValueChange = { vehicleYear = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("Год") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = vin,
                        onValueChange = { vin = it },
                        label = { Text("VIN") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = engineNo,
                        onValueChange = { engineNo = it },
                        label = { Text("№ двигателя") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorText = null },
                        label = { Text("Пароль клиента (от 4 знаков)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Заметки по клиенту / технике") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorText != null) {
                        Text(errorText ?: "", color = RoseDark, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanName = fullName.trim()
                        val cleanPass = password.trim()
                        if (cleanName.length < 2) {
                            errorText = "Укажите ФИО клиента"
                            return@Button
                        }
                        if (cleanPass.isNotEmpty() && cleanPass.length < 4) {
                            errorText = "Пароль должен содержать минимум 4 символа"
                            return@Button
                        }
                        onSaveClient(
                            client.copy(
                                fullName = cleanName,
                                vehicleType = vehicleType.trim(),
                                preferredVehicle = preferredVehicle.trim(),
                                vehicleYear = vehicleYear.trim(),
                                vin = vin.trim(),
                                engineNo = engineNo.trim(),
                                notes = notes.trim(),
                                password = cleanPass
                            )
                        )
                        editingClientPhone = null
                    },
                    modifier = Modifier.testTag("save_client_btn")
                ) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { editingClientPhone = null }) { Text("Отмена") }
            }
        )
    }

    selectedMasterPerf?.let { perf ->
        AlertDialog(
            onDismissRequest = { selectedMasterPerfId = null },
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
                TextButton(onClick = { selectedMasterPerfId = null }) { Text("Закрыть") }
            },
            dismissButton = {
                TextButton(onClick = {
                    onDeleteMaster(perf.userId)
                    selectedMasterPerfId = null
                }) { Text("Удалить") }
            }
        )
    }

    if (showAddMaster) {
        var idStr by rememberSaveable { mutableStateOf("") }
        var name by rememberSaveable { mutableStateOf("") }
        var phone by rememberSaveable { mutableStateOf("") }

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

    if (showStaffDialog) {
        val targetStaff = remember(staffUsers, editingStaffId) {
            editingStaffId?.let { id -> staffUsers.firstOrNull { it.id == id } }
        }
        val dialogKey = targetStaff?.id ?: -1L
        var fullName by rememberSaveable(dialogKey) { mutableStateOf(targetStaff?.fullName ?: "") }
        var positionTitle by rememberSaveable(dialogKey) { mutableStateOf(targetStaff?.positionTitle ?: "") }
        var roleKey by rememberSaveable(dialogKey) { mutableStateOf(targetStaff?.role ?: UserRole.MANAGER.key) }
        var username by rememberSaveable(dialogKey) { mutableStateOf(targetStaff?.username ?: "") }
        var password by rememberSaveable(dialogKey) { mutableStateOf(targetStaff?.password ?: "") }
        var isActive by rememberSaveable(dialogKey) { mutableStateOf(targetStaff?.isActive ?: true) }
        var passwordVisible by rememberSaveable(dialogKey) { mutableStateOf(false) }
        var errorText by rememberSaveable(dialogKey) { mutableStateOf<String?>(null) }

        val staffRoles = listOf(UserRole.OWNER, UserRole.MANAGER, UserRole.MASTER)

        AlertDialog(
            onDismissRequest = { showStaffDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = IndigoDeep)
                    Spacer(Modifier.width(8.dp))
                    Text(if (targetStaff == null) "Новый сотрудник" else "Редактировать доступ")
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; errorText = null },
                        label = { Text("Имя сотрудника *") },
                        modifier = Modifier.fillMaxWidth().testTag("staff_fullname_input"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = positionTitle,
                        onValueChange = { positionTitle = it; errorText = null },
                        label = { Text("Должность *") },
                        placeholder = { Text("Например: Старший менеджер") },
                        modifier = Modifier.fillMaxWidth().testTag("staff_position_input"),
                        singleLine = true
                    )
                    Text("Права доступа (роль):", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        staffRoles.forEach { r ->
                            FilterChip(
                                selected = roleKey == r.key,
                                onClick = {
                                    roleKey = r.key
                                    if (positionTitle.isBlank()) positionTitle = r.labelRu
                                },
                                label = { Text(r.labelRu) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.trim(); errorText = null },
                        label = { Text("Логин для входа *") },
                        modifier = Modifier.fillMaxWidth().testTag("staff_username_input"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorText = null },
                        label = { Text("Пароль * (от 4 знаков)") },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Показать/скрыть пароль"
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth().testTag("staff_password_input"),
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Доступ активен", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isActive, onCheckedChange = { isActive = it })
                    }
                    if (errorText != null) {
                        Surface(shape = MaterialTheme.shapes.small, color = RoseSoft) {
                            Text(
                                text = errorText ?: "",
                                color = RoseDark,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val entity = StaffUserEntity(
                                id = targetStaff?.id ?: 0L,
                                username = username.trim(),
                                fullName = fullName.trim(),
                                positionTitle = positionTitle.trim(),
                                role = roleKey,
                                password = password.trim(),
                                masterId = targetStaff?.masterId,
                                isActive = isActive,
                                createdAt = targetStaff?.createdAt ?: ""
                            )
                            when (val res = onSaveStaffUser(entity)) {
                                is ActionResult.Success -> showStaffDialog = false
                                is ActionResult.Error -> errorText = res.message
                            }
                        }
                    },
                    modifier = Modifier.testTag("save_staff_user_btn")
                ) { Text("Сохранить") }
            },
            dismissButton = {
                Row {
                    if (targetStaff != null && targetStaff.id != currentStaffUserId) {
                        IconButton(
                            onClick = {
                                onDeleteStaffUser(targetStaff.id)
                                showStaffDialog = false
                            },
                            modifier = Modifier.testTag("delete_staff_user_btn")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Удалить сотрудника", tint = RoseAccent)
                        }
                    }
                    TextButton(onClick = { showStaffDialog = false }) { Text("Отмена") }
                }
            }
        )
    }
}
