package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AuditEventEntity
import com.example.data.local.BookingEntity
import com.example.data.local.BookingPartEntity
import com.example.data.local.BookingWorkEntity
import com.example.data.local.CatalogImportState
import com.example.data.local.ClientEntity
import com.example.data.local.FeedbackEntity
import com.example.data.local.MasterEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PartEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.ServiceBlockEntity
import com.example.data.local.StaffUserEntity
import com.example.data.local.WorkCatalogEntity
import com.example.data.repository.ActionResult
import com.example.data.repository.ServiceRepository
import com.example.data.repository.UnifiedAuthResult
import com.example.domain.Classification
import com.example.domain.OrderStatus
import com.example.domain.ServiceConfig
import com.example.domain.UserRole
import com.example.domain.Validators
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class AppScreenState {
    CLIENT_AUTH,
    CLIENT_PORTAL,
    ADMIN_DASHBOARD
}

enum class AppTab(
    val routeKey: String,
    val label: String
) {
    DASHBOARD("dashboard", "Обзор"),
    CALENDAR("calendar", "Календарь"),
    BOOKINGS("bookings", "Записи"),
    CATALOG("catalog", "Каталог"),
    OPERATIONS("operations", "Управление"),
    CLIENTS("clients", "Клиенты")
}

sealed interface SubScreen {
    data class BookingDetail(val bookingId: Long) : SubScreen
    data class OfflineBookingCreate(val initialDateIso: String) : SubScreen
    data object RevenueDrilldown : SubScreen
}

data class DayRevenuePoint(
    val dateIso: String,
    val shortLabel: String,
    val revenue: Int,
    val count: Int
)

data class MasterPerformanceRow(
    val userId: Long,
    val name: String,
    val isActive: Boolean,
    val totalCount: Int,
    val completedCount: Int,
    val cancelledCount: Int,
    val revenue: Int,
    val serviceRevenue: Int,
    val avgCheck: Int,
    val utilizationPercent: Int,
    val earningsAmount: Int
)

data class DashboardSummary(
    val todayCount: Int = 0,
    val pendingCount: Int = 0,
    val inProgressCount: Int = 0,
    val overdueCount: Int = 0,
    val revToday: Int = 0,
    val revTodayCount: Int = 0,
    val revMonth: Int = 0,
    val revMonthCount: Int = 0,
    val revYear: Int = 0,
    val revYearCount: Int = 0,
    val debtsCount: Int = 0,
    val debtsSum: Int = 0,
    val tomorrowNoMasterCount: Int = 0,
    val completedNoPriceCount: Int = 0,
    val chart30Days: List<DayRevenuePoint> = emptyList(),
    val todayBookings: List<BookingEntity> = emptyList(),
    val mastersPerformance: List<MasterPerformanceRow> = emptyList()
)

data class AnalyticsSummary(
    val totalBookings: Int = 0,
    val completedBookings: Int = 0,
    val cancelRate: Double = 0.0,
    val totalRevenue: Int = 0,
    val avgCheck: Int = 0,
    val avgRating: Double? = null,
    val clientsCount: Int = 0,
    val repeatRate: Double = 0.0,
    val avgDaysBetweenVisits: Double = 0.0,
    val visitsOnce: Int = 0,
    val visitsTwice: Int = 0,
    val visitsThreePlus: Int = 0,
    val byService: List<Triple<String, Int, Int>> = emptyList(),
    val topClients: List<Triple<ClientEntity, Int, Int>> = emptyList(),
    val topWorks: List<Triple<String, Int, Int>> = emptyList(),
    val topParts: List<Triple<String, Int, Int>> = emptyList(),
    val weekdayCounts: List<Pair<String, Int>> = emptyList()
)

data class CatalogFilterState(
    val search: String = "",
    val ccCategory: String = "",
    val model: String = "",
    val sort: String = "name"
)

@OptIn(ExperimentalCoroutinesApi::class)
class ServiceViewModel(private val repo: ServiceRepository) : ViewModel() {

    private val _appScreen = MutableStateFlow(AppScreenState.CLIENT_AUTH)
    val appScreen: StateFlow<AppScreenState> = _appScreen.asStateFlow()

    private val _currentStaffUser = MutableStateFlow<StaffUserEntity?>(null)
    val currentStaffUser: StateFlow<StaffUserEntity?> = _currentStaffUser.asStateFlow()

    private val _role = MutableStateFlow(UserRole.CLIENT)
    val currentRole: StateFlow<UserRole> = _role.asStateFlow()

    private val _selectedMasterId = MutableStateFlow(1L)
    val selectedMasterId: StateFlow<Long> = _selectedMasterId.asStateFlow()

    private val _clientPhoneFilter = MutableStateFlow("")
    val clientPhoneFilter: StateFlow<String> = _clientPhoneFilter.asStateFlow()

    private val _currentTab = MutableStateFlow(AppTab.DASHBOARD)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _bookingsStatusFilter = MutableStateFlow("")
    val bookingsStatusFilter: StateFlow<String> = _bookingsStatusFilter.asStateFlow()

    private val _activeSubScreen = MutableStateFlow<SubScreen?>(null)
    val activeSubScreen: StateFlow<SubScreen?> = _activeSubScreen.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repo.initialize()
        }
    }

    val importState: StateFlow<CatalogImportState> = repo.importState

    val currentClient: StateFlow<ClientEntity?> = _clientPhoneFilter
        .flatMapLatest { phone ->
            if (phone.isBlank()) flowOf(null) else repo.observeClient(phone)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val bookings: StateFlow<List<BookingEntity>> = repo.allBookings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBookingWorks: StateFlow<List<BookingWorkEntity>> = repo.allBookingWorks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBookingParts: StateFlow<List<BookingPartEntity>> = repo.allBookingParts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val clients: StateFlow<List<ClientEntity>> = repo.allClients
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val masters: StateFlow<List<MasterEntity>> = repo.allMasters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val staffUsers: StateFlow<List<StaffUserEntity>> = repo.allStaffUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blocks: StateFlow<List<ServiceBlockEntity>> = repo.allBlocks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val payments: StateFlow<List<PaymentEntity>> = repo.allPayments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val feedbackList: StateFlow<List<FeedbackEntity>> = repo.allFeedback
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditEvents: StateFlow<List<AuditEventEntity>> = repo.auditEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = repo.allNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun observeClientNotifications(phone: String): Flow<List<NotificationEntity>> =
        repo.observeNotificationsForClient(phone)

    fun markNotificationRead(id: Long) {
        viewModelScope.launch {
            repo.markNotificationRead(id)
        }
    }

    fun roleTabs(role: UserRole): List<AppTab> = when (role) {
        UserRole.OWNER -> listOf(
            AppTab.DASHBOARD,
            AppTab.CALENDAR,
            AppTab.BOOKINGS,
            AppTab.CATALOG,
            AppTab.OPERATIONS
        )
        UserRole.MANAGER -> listOf(
            AppTab.CALENDAR,
            AppTab.BOOKINGS,
            AppTab.CLIENTS
        )
        UserRole.MASTER -> listOf(
            AppTab.BOOKINGS,
            AppTab.CATALOG
        )
        UserRole.CLIENT -> emptyList()
    }

    suspend fun loginUnified(identifier: String, password: String): UnifiedAuthResult {
        val result = repo.loginUnified(identifier, password)
        when (result) {
            is UnifiedAuthResult.ClientSuccess -> onClientAuthenticated(result.client)
            is UnifiedAuthResult.StaffSuccess -> onStaffAuthenticated(result.staff)
            is UnifiedAuthResult.Error -> Unit
        }
        return result
    }

    suspend fun loginClient(phone: String, password: String): ActionResult<ClientEntity> {
        val result = repo.loginClient(phone, password)
        if (result is ActionResult.Success) {
            onClientAuthenticated(result.data)
        }
        return result
    }

    suspend fun registerClient(phone: String, fullName: String, password: String): ActionResult<ClientEntity> {
        val result = repo.registerClient(phone, fullName, password)
        if (result is ActionResult.Success) {
            onClientAuthenticated(result.data)
        }
        return result
    }

    suspend fun loginStaff(username: String, password: String): ActionResult<StaffUserEntity> {
        val result = repo.loginStaff(username, password)
        if (result is ActionResult.Success) {
            onStaffAuthenticated(result.data)
        }
        return result
    }

    private fun onClientAuthenticated(client: ClientEntity) {
        _currentStaffUser.value = null
        _role.value = UserRole.CLIENT
        _clientPhoneFilter.value = client.phone
        _bookingsStatusFilter.value = ""
        _activeSubScreen.value = null
        _appScreen.value = AppScreenState.CLIENT_PORTAL
    }

    private fun onStaffAuthenticated(staff: StaffUserEntity) {
        val role = UserRole.entries.firstOrNull { it.key == staff.role && it != UserRole.CLIENT }
            ?: UserRole.MASTER
        _currentStaffUser.value = staff
        _role.value = role
        _clientPhoneFilter.value = ""
        if (role == UserRole.MASTER && staff.masterId != null) {
            _selectedMasterId.value = staff.masterId
        }
        _currentTab.value = roleTabs(role).firstOrNull() ?: AppTab.BOOKINGS
        _bookingsStatusFilter.value = ""
        _activeSubScreen.value = null
        _appScreen.value = AppScreenState.ADMIN_DASHBOARD
    }

    fun logout() {
        _currentStaffUser.value = null
        _clientPhoneFilter.value = ""
        _role.value = UserRole.CLIENT
        _bookingsStatusFilter.value = ""
        _activeSubScreen.value = null
        _appScreen.value = AppScreenState.CLIENT_AUTH
    }

    fun selectTab(tab: AppTab) {
        _bookingsStatusFilter.value = ""
        _currentTab.value = tab
    }

    fun openBookingsFiltered(status: String) {
        _bookingsStatusFilter.value = status
        _currentTab.value = AppTab.BOOKINGS
    }

    fun openSubScreen(sub: SubScreen) {
        _activeSubScreen.value = sub
    }

    fun closeSubScreen() {
        _activeSubScreen.value = null
    }

    suspend fun saveStaffUser(user: StaffUserEntity): ActionResult<StaffUserEntity> {
        val actorName = _currentStaffUser.value?.fullName ?: _role.value.labelRu
        val res = repo.saveStaffUser(user, _role.value, actorName)
        if (res is ActionResult.Success) {
            val saved = res.data
            if (_currentStaffUser.value?.id == saved.id) {
                _currentStaffUser.value = saved
                val newRole = UserRole.entries.firstOrNull { it.key == saved.role && it != UserRole.CLIENT }
                    ?: _role.value
                _role.value = newRole
                if (newRole == UserRole.MASTER && saved.masterId != null) {
                    _selectedMasterId.value = saved.masterId
                }
            }
            _messages.tryEmit("Сотрудник ${saved.fullName} сохранён")
        }
        return res
    }

    fun deleteStaffUser(staffId: Long) {
        viewModelScope.launch {
            if (_currentStaffUser.value?.id == staffId) {
                _messages.tryEmit("Нельзя удалить текущую активную учётную запись")
                return@launch
            }
            val actorName = _currentStaffUser.value?.fullName ?: _role.value.labelRu
            when (val res = repo.deleteStaffUser(staffId, _role.value, actorName)) {
                is ActionResult.Success -> _messages.tryEmit("Сотрудник удалён")
                is ActionResult.Error -> _messages.tryEmit(res.message)
            }
        }
    }

    val partsCount: StateFlow<Int> = repo.partsCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val worksCount: StateFlow<Int> = repo.worksCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val partModels: StateFlow<List<String>> = repo.partModels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workModels: StateFlow<List<String>> = repo.workModels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _partFilter = MutableStateFlow(CatalogFilterState())
    val partFilter: StateFlow<CatalogFilterState> = _partFilter.asStateFlow()

    private val _workFilter = MutableStateFlow(CatalogFilterState())
    val workFilter: StateFlow<CatalogFilterState> = _workFilter.asStateFlow()

    val filteredParts: StateFlow<List<PartEntity>> = _partFilter
        .flatMapLatest { f -> repo.searchParts(f.search, f.model, f.sort) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredWorks: StateFlow<List<WorkCatalogEntity>> = _workFilter
        .flatMapLatest { f -> repo.searchWorks(f.search, f.model, f.sort) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardSummary: StateFlow<DashboardSummary> = combine(bookings, masters) { list, masterList ->
        computeDashboard(list, masterList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    val analyticsSummary: StateFlow<AnalyticsSummary> = combine(
        bookings, clients, feedbackList, allBookingWorks, allBookingParts
    ) { bList, cList, fList, wList, pList ->
        computeAnalytics(bList, cList, fList, wList, pList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSummary())

    fun setRole(role: UserRole) {
        _role.value = role
    }

    fun setSelectedMasterId(masterId: Long) {
        _selectedMasterId.value = masterId
    }

    fun setClientPhone(phone: String) {
        _clientPhoneFilter.value = phone
    }

    fun updatePartFilter(transform: (CatalogFilterState) -> CatalogFilterState) {
        _partFilter.value = transform(_partFilter.value)
    }

    fun updateWorkFilter(transform: (CatalogFilterState) -> CatalogFilterState) {
        _workFilter.value = transform(_workFilter.value)
    }

    fun observeBooking(id: Long): Flow<BookingEntity?> = repo.observeBooking(id)
    fun observeBookingWorks(id: Long): Flow<List<BookingWorkEntity>> = repo.observeBookingWorks(id)
    fun observeBookingParts(id: Long): Flow<List<BookingPartEntity>> = repo.observeBookingParts(id)
    fun observePayments(id: Long): Flow<List<PaymentEntity>> = repo.observePaymentsForBooking(id)

    fun createBooking(
        fullName: String,
        phone: String,
        vehicleType: String,
        vehicleModel: String,
        vehicleYear: String,
        serviceType: String,
        dateIso: String,
        timeStr: String,
        comment: String,
        masterId: Long?,
        isOffline: Boolean,
        onCreated: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            when (
                val res = repo.createBooking(
                    fullName = fullName,
                    rawPhone = phone,
                    vehicleType = vehicleType,
                    vehicleModel = vehicleModel,
                    vehicleYear = vehicleYear,
                    serviceType = serviceType,
                    dateIso = dateIso,
                    timeStr = timeStr,
                    comment = comment,
                    masterId = masterId,
                    isOffline = isOffline,
                    actorRole = _role.value
                )
            ) {
                is ActionResult.Success -> {
                    _messages.tryEmit("Запись #${res.data} создана")
                    onCreated(res.data)
                }
                is ActionResult.Error -> _messages.tryEmit(res.message)
            }
        }
    }

    fun transitionStatus(bookingId: Long, target: OrderStatus) {
        viewModelScope.launch {
            when (val res = repo.transitionBookingStatus(bookingId, target, _role.value)) {
                is ActionResult.Success -> _messages.tryEmit("Статус обновлён: ${target.labelRu}")
                is ActionResult.Error -> _messages.tryEmit(res.message)
            }
        }
    }

    fun rescheduleBooking(bookingId: Long, newDateIso: String, newTimeStr: String) {
        viewModelScope.launch {
            when (val res = repo.rescheduleBooking(bookingId, newDateIso, newTimeStr, _role.value)) {
                is ActionResult.Success -> _messages.tryEmit("Запись перенесена на $newDateIso $newTimeStr")
                is ActionResult.Error -> _messages.tryEmit(res.message)
            }
        }
    }

    fun saveBookingDetails(
        booking: BookingEntity,
        works: List<BookingWorkEntity>,
        parts: List<BookingPartEntity>
    ) {
        viewModelScope.launch {
            when (val res = repo.updateBookingDetails(booking, works, parts, _role.value)) {
                is ActionResult.Success -> _messages.tryEmit("Изменения по записи #${booking.id} сохранены")
                is ActionResult.Error -> _messages.tryEmit(res.message)
            }
        }
    }

    fun deleteBooking(bookingId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteBooking(bookingId, _role.value)
            _messages.tryEmit("Запись #$bookingId удалена")
            onDeleted()
        }
    }

    fun addPayment(bookingId: Long, amount: Int, direction: String, method: String, comment: String) {
        viewModelScope.launch {
            when (val res = repo.addPayment(bookingId, amount, direction, method, comment, _role.value)) {
                is ActionResult.Success -> _messages.tryEmit(
                    if (direction == "out") "Возврат $amount ₽ оформлен" else "Оплата $amount ₽ добавлена"
                )
                is ActionResult.Error -> _messages.tryEmit(res.message)
            }
        }
    }

    fun voidPayment(paymentId: Long, bookingId: Long) {
        viewModelScope.launch {
            repo.voidPayment(paymentId, bookingId, _role.value)
            _messages.tryEmit("Платёж аннулирован")
        }
    }

    fun addBlock(dateIso: String, timeStr: String, durationMin: Int, reason: String) {
        viewModelScope.launch {
            when (val res = repo.addBlock(dateIso, timeStr, durationMin, reason, _role.value)) {
                is ActionResult.Success -> _messages.tryEmit("Блокировка слота добавлена")
                is ActionResult.Error -> _messages.tryEmit(res.message)
            }
        }
    }

    fun deleteBlock(id: Long) {
        viewModelScope.launch {
            repo.deleteBlock(id, _role.value)
            _messages.tryEmit("Блокировка снята")
        }
    }

    fun saveClient(client: ClientEntity) {
        viewModelScope.launch {
            repo.updateClient(client, _role.value)
            _messages.tryEmit("Данные клиента сохранены")
        }
    }

    fun deleteClient(phone: String, deleteBookings: Boolean) {
        viewModelScope.launch {
            repo.deleteClient(phone, deleteBookings, _role.value)
            _messages.tryEmit("Клиент удалён")
        }
    }

    fun saveMaster(master: MasterEntity) {
        viewModelScope.launch {
            repo.saveMaster(master, _role.value)
            _messages.tryEmit("Мастер ${master.name} сохранён")
        }
    }

    fun deleteMaster(userId: Long) {
        viewModelScope.launch {
            repo.deleteMaster(userId, _role.value)
            _messages.tryEmit("Мастер удалён")
        }
    }

    fun savePart(part: PartEntity) {
        viewModelScope.launch {
            repo.savePart(part, _role.value)
            _messages.tryEmit("Запчасть ${part.article} сохранена")
        }
    }

    fun deletePart(article: String) {
        viewModelScope.launch {
            repo.deletePart(article, _role.value)
            _messages.tryEmit("Запчасть удалена")
        }
    }

    fun saveWorkCatalog(work: WorkCatalogEntity) {
        viewModelScope.launch {
            repo.saveWorkCatalog(work, _role.value)
            _messages.tryEmit("Работа сохранена")
        }
    }

    fun deleteWorkCatalog(code: String) {
        viewModelScope.launch {
            repo.deleteWorkCatalog(code, _role.value)
            _messages.tryEmit("Работа удалена")
        }
    }

    fun submitFeedback(booking: BookingEntity, rating: Int, comment: String) {
        viewModelScope.launch {
            repo.submitFeedback(booking, rating, comment)
            _messages.tryEmit("Спасибо за отзыв!")
        }
    }

    fun buildWorkOrderText(
        booking: BookingEntity,
        works: List<BookingWorkEntity>,
        parts: List<BookingPartEntity>,
        isWarranty: Boolean
    ): String = repo.formatWorkOrderText(booking, works, parts, isWarranty)

    fun buildBookingsCsv(): String = repo.buildBookingsCsvExport(bookings.value)

    fun ccCategoriesForModels(models: List<String>): List<String> {
        val present = models.map { Classification.modelToCcCategory(it) }.toSet()
        return Classification.CC_ORDER.filter { it in present }
    }

    fun modelsInCcCategory(models: List<String>, ccCategory: String): List<String> {
        if (ccCategory.isBlank()) return models
        return models.filter { Classification.modelToCcCategory(it) == ccCategory }
    }

    private fun computeDashboard(list: List<BookingEntity>, masterList: List<MasterEntity>): DashboardSummary {
        val today = LocalDate.now()
        val todayIso = today.toString()
        val tomorrowIso = today.plusDays(1).toString()
        val monthPrefix = todayIso.substring(0, 7)
        val yearPrefix = todayIso.substring(0, 4)
        val activeStatuses = setOf("confirmed", "approved", "in_progress")

        val todayActive = list.filter { it.bookingDate == todayIso && it.status in activeStatuses }
            .sortedBy { it.bookingTime }
        val completed = list.filter { it.status == "completed" }

        val revTodayList = completed.filter { it.bookingDate == todayIso }
        val revMonthList = completed.filter { it.bookingDate.startsWith(monthPrefix) }
        val revYearList = completed.filter { it.bookingDate.startsWith(yearPrefix) }

        val debtOrders = list.filter {
            it.status in setOf("completed", "in_progress", "approved") && it.debtAmount > 0
        }

        val overdue = list.count { b ->
            b.status in activeStatuses && b.bookingDate < todayIso
        }

        val chart = (29 downTo 0).map { daysAgo ->
            val d = today.minusDays(daysAgo.toLong())
            val iso = d.toString()
            val dayDone = completed.filter { it.bookingDate == iso }
            DayRevenuePoint(
                dateIso = iso,
                shortLabel = iso.substring(5),
                revenue = dayDone.sumOf { it.totalAmount },
                count = dayDone.size
            )
        }

        val monthAgoIso = today.minusDays(30).toString()
        val mastersPerf = masterList.map { m ->
            val mBookings = list.filter { it.masterId == m.userId && it.bookingDate >= monthAgoIso }
            val mComp = mBookings.filter { it.status == "completed" }
            val mCanc = mBookings.count { it.status == "cancelled" }
            val rev = mComp.sumOf { it.totalAmount }
            val svcRev = mComp.sumOf { it.priceService }
            val avg = if (mComp.isNotEmpty()) rev / mComp.size else 0
            val util = if (mBookings.isNotEmpty()) (mComp.size * 100 / mBookings.size) else 0
            val earn = svcRev * ServiceConfig.MASTER_PERCENT / 100
            MasterPerformanceRow(
                userId = m.userId,
                name = m.name,
                isActive = m.isActive,
                totalCount = mBookings.size,
                completedCount = mComp.size,
                cancelledCount = mCanc,
                revenue = rev,
                serviceRevenue = svcRev,
                avgCheck = avg,
                utilizationPercent = util,
                earningsAmount = earn
            )
        }.sortedByDescending { it.revenue }

        return DashboardSummary(
            todayCount = todayActive.size,
            pendingCount = list.count { it.status == "confirmed" },
            inProgressCount = list.count { it.status == "in_progress" },
            overdueCount = overdue,
            revToday = revTodayList.sumOf { it.totalAmount },
            revTodayCount = revTodayList.size,
            revMonth = revMonthList.sumOf { it.totalAmount },
            revMonthCount = revMonthList.size,
            revYear = revYearList.sumOf { it.totalAmount },
            revYearCount = revYearList.size,
            debtsCount = debtOrders.size,
            debtsSum = debtOrders.sumOf { it.debtAmount },
            tomorrowNoMasterCount = list.count { it.bookingDate == tomorrowIso && it.status in activeStatuses && it.masterId == null },
            completedNoPriceCount = completed.count { it.totalAmount <= 0 },
            chart30Days = chart,
            todayBookings = todayActive.take(6),
            mastersPerformance = mastersPerf
        )
    }

    private fun computeAnalytics(
        bList: List<BookingEntity>,
        cList: List<ClientEntity>,
        fList: List<FeedbackEntity>,
        wList: List<BookingWorkEntity>,
        pList: List<BookingPartEntity>
    ): AnalyticsSummary {
        val completed = bList.filter { it.status == "completed" }
        val cancelled = bList.count { it.status == "cancelled" }
        val cancelRate = if (bList.isNotEmpty()) ((cancelled * 1000.0) / bList.size).toInt() / 10.0 else 0.0
        val totalRev = completed.sumOf { it.totalAmount }
        val avgCheck = if (completed.isNotEmpty()) totalRev / completed.size else 0
        val avgRating = if (fList.isNotEmpty()) ((fList.map { it.rating }.average() * 100).toInt() / 100.0) else null

        val completedByPhone = completed.groupBy { it.phone }
        val once = completedByPhone.count { it.value.size == 1 }
        val twice = completedByPhone.count { it.value.size == 2 }
        val threePlus = completedByPhone.count { it.value.size >= 3 }
        val repeatRate = if (completedByPhone.isNotEmpty()) {
            ((completedByPhone.count { it.value.size >= 2 } * 1000.0) / completedByPhone.size).toInt() / 10.0
        } else 0.0

        val intervals = mutableListOf<Long>()
        completedByPhone.values.forEach { items ->
            val dates = items.mapNotNull { runCatching { LocalDate.parse(it.bookingDate) }.getOrNull() }.sorted()
            for (i in 1 until dates.size) {
                intervals.add(ChronoUnit.DAYS.between(dates[i - 1], dates[i]))
            }
        }
        val avgDays = if (intervals.isNotEmpty()) ((intervals.average() * 10).toInt() / 10.0) else 0.0

        val byService = completed.groupBy { it.serviceType }.map { (svc, items) ->
            Triple(svc, items.size, items.sumOf { it.totalAmount })
        }.sortedByDescending { it.third }

        val topClients = cList.map { c ->
            val cComp = completed.filter { it.phone == c.phone }
            Triple(c, cComp.size, cComp.sumOf { it.totalAmount })
        }.filter { it.second > 0 || it.third > 0 }.sortedByDescending { it.third }.take(10)

        val completedIds = completed.map { it.id }.toSet()
        val topWorks = wList.filter { it.bookingId in completedIds }
            .groupBy { it.name }
            .map { (name, items) -> Triple(name, items.size, items.sumOf { it.price }) }
            .sortedByDescending { it.third }
            .take(10)

        val topParts = pList.filter { it.bookingId in completedIds }
            .groupBy { "${it.article} · ${it.name}" }
            .map { (label, items) -> Triple(label, items.sumOf { it.qty }, items.sumOf { it.lineSum }) }
            .sortedByDescending { it.second }
            .take(10)

        val weekdayNames = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
        val weekdayCountsMap = IntArray(7)
        bList.forEach { b ->
            runCatching { LocalDate.parse(b.bookingDate) }.getOrNull()?.let { d ->
                weekdayCountsMap[(d.dayOfWeek.value - 1).coerceIn(0, 6)]++
            }
        }
        val weekdayCounts = weekdayNames.mapIndexed { idx, name -> name to weekdayCountsMap[idx] }

        return AnalyticsSummary(
            totalBookings = bList.size,
            completedBookings = completed.size,
            cancelRate = cancelRate,
            totalRevenue = totalRev,
            avgCheck = avgCheck,
            avgRating = avgRating,
            clientsCount = cList.size,
            repeatRate = repeatRate,
            avgDaysBetweenVisits = avgDays,
            visitsOnce = once,
            visitsTwice = twice,
            visitsThreePlus = threePlus,
            byService = byService,
            topClients = topClients,
            topWorks = topWorks,
            topParts = topParts,
            weekdayCounts = weekdayCounts
        )
    }

    class Factory(private val repo: ServiceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ServiceViewModel(repo) as T
        }
    }
}
