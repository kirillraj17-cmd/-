package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.UserRole
import com.example.ui.components.RoleSwitcherBottomSheet
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.BookingDetailScreen
import com.example.ui.screens.BookingsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.ClientAuthScreen
import com.example.ui.screens.ClientPortalScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.OfflineBookingCreateScreen
import com.example.ui.screens.OperationsHubScreen
import com.example.ui.screens.RevenueDrilldownScreen
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.ServiceMotoTheme
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.viewmodel.LoginViewModel
import com.example.ui.viewmodel.ServiceViewModel
import java.time.LocalDate

private enum class AppState {
    CLIENT_AUTH,
    CLIENT_PORTAL,
    ADMIN_LOGIN,
    ADMIN_DASHBOARD
}

private enum class AppTab(
    val routeKey: String,
    val label: String,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", "Обзор", Icons.Default.Dashboard),
    CALENDAR("calendar", "Календарь", Icons.Default.CalendarMonth),
    BOOKINGS("bookings", "Записи", Icons.Default.DirectionsCar),
    CATALOG("catalog", "Каталог", Icons.Default.Inventory2),
    OPERATIONS("operations", "Управление", Icons.Default.Hub),
    CLIENTS("clients", "Клиенты", Icons.Default.People)
}

private sealed interface SubScreen {
    data class BookingDetail(val bookingId: Long) : SubScreen
    data class OfflineBookingCreate(val initialDateIso: String) : SubScreen
    data object RevenueDrilldown : SubScreen
}

class MainActivity : ComponentActivity() {

    private val viewModel: ServiceViewModel by viewModels {
        ServiceViewModel.Factory((application as ServiceMotoApp).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ServiceMotoTheme {
                ServiceAppRoot(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceAppRoot(viewModel: ServiceViewModel) {
    var appState by remember { mutableStateOf(AppState.CLIENT_AUTH) }
    var currentRole by remember { mutableStateOf(UserRole.OWNER) }

    LaunchedEffect(currentRole) {
        viewModel.setRole(currentRole)
    }

    val selectedMasterId by viewModel.selectedMasterId.collectAsStateWithLifecycle()
    val clientPhone by viewModel.clientPhoneFilter.collectAsStateWithLifecycle()
    val bookings by viewModel.bookings.collectAsStateWithLifecycle()
    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val masters by viewModel.masters.collectAsStateWithLifecycle()
    val blocks by viewModel.blocks.collectAsStateWithLifecycle()
    val auditEvents by viewModel.auditEvents.collectAsStateWithLifecycle()
    val dashboardSummary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val analyticsSummary by viewModel.analyticsSummary.collectAsStateWithLifecycle()

    val roleTabs = remember(currentRole) {
        when (currentRole) {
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
    }

    var currentTab by remember(currentRole) {
        mutableStateOf(roleTabs.firstOrNull() ?: AppTab.BOOKINGS)
    }
    var bookingsStatusFilter by remember { mutableStateOf("") }
    var activeSubScreen by remember { mutableStateOf<SubScreen?>(null) }
    var showRoleSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (appState == AppState.CLIENT_AUTH) {
        ClientAuthScreen(
            viewModel = viewModel,
            onClientLogin = { phone, _ ->
                viewModel.setClientPhone(phone)
                appState = AppState.CLIENT_PORTAL
            },
            onOpenAdminLogin = {
                appState = AppState.ADMIN_LOGIN
            }
        )
        return
    }

    if (appState == AppState.ADMIN_LOGIN) {
        AdminLoginScreen(
            onAdminLoginSuccess = { role ->
                currentRole = role
                appState = AppState.ADMIN_DASHBOARD
            },
            onBack = { appState = AppState.CLIENT_AUTH }
        )
        return
    }

    if (appState == AppState.CLIENT_PORTAL) {
        val clientNotifications by viewModel.observeClientNotifications(clientPhone).collectAsStateWithLifecycle(emptyList())

        if (activeSubScreen != null) {
            BackHandler { activeSubScreen = null }
        }
        val sub = activeSubScreen
        if (sub != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (sub) {
                    is SubScreen.BookingDetail -> {
                        BookingDetailScreen(
                            bookingId = sub.bookingId,
                            viewModel = viewModel,
                            masters = masters,
                            currentRole = UserRole.CLIENT,
                            onBack = { activeSubScreen = null }
                        )
                    }
                    else -> { activeSubScreen = null }
                }
                SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
            }
        } else {
            Scaffold(
                containerColor = SlateBackground,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateSurface, titleContentColor = InkPrimary),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_orange_fruit),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("ORANGE", fontWeight = FontWeight.Black)
                                Spacer(Modifier.width(6.dp))
                                Text("СЕРВИС", fontWeight = FontWeight.Bold, color = Color(0xFFEA580C))
                            }
                        },
                        actions = {
                            androidx.compose.material3.TextButton(
                                onClick = { appState = AppState.CLIENT_AUTH }
                            ) {
                                Text("Выйти")
                            }
                        }
                    )
                }
            ) { pad ->
                ClientPortalScreen(
                    clientPhone = clientPhone,
                    bookings = bookings,
                    blocks = blocks,
                    notifications = clientNotifications,
                    onMarkNotificationRead = viewModel::markNotificationRead,
                    onChangeClientPhone = viewModel::setClientPhone,
                    onBookOnline = { fullName, phone, vehicleType, vehicleModel, serviceType, dateIso, timeStr, comment ->
                        viewModel.createBooking(
                            fullName = fullName,
                            phone = phone,
                            vehicleType = vehicleType,
                            vehicleModel = vehicleModel,
                            vehicleYear = "",
                            serviceType = serviceType,
                            dateIso = dateIso,
                            timeStr = timeStr,
                            comment = comment,
                            masterId = null,
                            isOffline = false
                        )
                    },
                    onReschedule = viewModel::rescheduleBooking,
                    onCancelBooking = { id ->
                        viewModel.transitionStatus(id, com.example.domain.OrderStatus.CANCELLED)
                    },
                    onSubmitFeedback = viewModel::submitFeedback,
                    modifier = Modifier.padding(pad).fillMaxSize()
                )
            }
        }
        return
    }

    // ADMIN_DASHBOARD state
    if (activeSubScreen != null) {
        BackHandler {
            activeSubScreen = null
        }
    }

    val sub = activeSubScreen
    if (sub != null) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (sub) {
                is SubScreen.BookingDetail -> {
                    BookingDetailScreen(
                        bookingId = sub.bookingId,
                        viewModel = viewModel,
                        masters = masters,
                        currentRole = currentRole,
                        onBack = { activeSubScreen = null }
                    )
                }
                is SubScreen.OfflineBookingCreate -> {
                    OfflineBookingCreateScreen(
                        initialDateIso = sub.initialDateIso,
                        bookings = bookings,
                        blocks = blocks,
                        masters = masters,
                        onSubmit = { fullName, phone, vehicleType, vehicleModel, vehicleYear, serviceType, dateIso, timeStr, comment, masterId ->
                            viewModel.createBooking(
                                fullName = fullName,
                                phone = phone,
                                vehicleType = vehicleType,
                                vehicleModel = vehicleModel,
                                vehicleYear = vehicleYear,
                                serviceType = serviceType,
                                dateIso = dateIso,
                                timeStr = timeStr,
                                comment = comment,
                                masterId = masterId,
                                isOffline = true,
                                onCreated = { createdId ->
                                    activeSubScreen = SubScreen.BookingDetail(createdId)
                                }
                            )
                        },
                        onBack = { activeSubScreen = null }
                    )
                }
                is SubScreen.RevenueDrilldown -> {
                    RevenueDrilldownScreen(
                        bookings = bookings,
                        onOpenBookingDetail = { id ->
                            activeSubScreen = SubScreen.BookingDetail(id)
                        },
                        onBack = { activeSubScreen = null }
                    )
                }
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )
        }
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp && roleTabs.isNotEmpty()

            Scaffold(
                containerColor = SlateBackground,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = SlateSurface,
                            titleContentColor = InkPrimary
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_orange_fruit),
                                    contentDescription = "Логотип ORANGE",
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "ORANGE",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Black,
                                    color = InkPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Панель сотрудников",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                        },
                        actions = {
                            val activeMasterName = remember(currentRole, masters, selectedMasterId) {
                                if (currentRole == UserRole.MASTER) {
                                    masters.firstOrNull { it.userId == selectedMasterId }?.name
                                } else null
                            }
                            Surface(
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("role_switcher_chip")
                                    .clickable { showRoleSheet = true },
                                shape = RoundedCornerShape(999.dp),
                                color = IndigoSoft,
                                border = BorderStroke(1.dp, IndigoAccent.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SwapHoriz,
                                        contentDescription = "Сменить роль",
                                        tint = IndigoDeep,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = activeMasterName ?: currentRole.labelRu,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = IndigoDeep
                                    )
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail && roleTabs.isNotEmpty()) {
                        NavigationBar(
                            containerColor = SlateSurface,
                            tonalElevation = 0.dp
                        ) {
                            roleTabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = {
                                        bookingsStatusFilter = ""
                                        currentTab = tab
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_tab_${tab.routeKey}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = SlateSurface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            roleTabs.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentTab == tab,
                                    onClick = {
                                        bookingsStatusFilter = ""
                                        currentTab = tab
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("rail_tab_${tab.routeKey}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val contentModifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1000.dp)

                        when (currentTab) {
                            AppTab.DASHBOARD -> DashboardScreen(
                                summary = dashboardSummary,
                                onOpenBookingsFiltered = { status ->
                                    bookingsStatusFilter = status
                                    currentTab = AppTab.BOOKINGS
                                },
                                onOpenBookingDetail = { id ->
                                    activeSubScreen = SubScreen.BookingDetail(id)
                                },
                                onOpenOfflineBooking = {
                                    activeSubScreen = SubScreen.OfflineBookingCreate(LocalDate.now().toString())
                                },
                                onOpenRevenueDrilldown = {
                                    activeSubScreen = SubScreen.RevenueDrilldown
                                },
                                onOpenMasterDetail = { masterId ->
                                    viewModel.setSelectedMasterId(masterId)
                                    currentTab = AppTab.OPERATIONS
                                },
                                modifier = contentModifier
                            )
                            AppTab.CALENDAR -> CalendarScreen(
                                bookings = bookings,
                                blocks = blocks,
                                onOpenBookingDetail = { id ->
                                    activeSubScreen = SubScreen.BookingDetail(id)
                                },
                                onCreateBookingForDate = { dateIso ->
                                    activeSubScreen = SubScreen.OfflineBookingCreate(dateIso)
                                },
                                onAddBlock = viewModel::addBlock,
                                onDeleteBlock = viewModel::deleteBlock,
                                modifier = contentModifier
                            )
                            AppTab.BOOKINGS -> BookingsScreen(
                                bookings = bookings,
                                masters = masters,
                                currentRole = currentRole,
                                selectedMasterId = selectedMasterId,
                                initialStatusFilter = bookingsStatusFilter,
                                onOpenBookingDetail = { id ->
                                    activeSubScreen = SubScreen.BookingDetail(id)
                                },
                                onOpenNewBooking = {
                                    activeSubScreen = SubScreen.OfflineBookingCreate(LocalDate.now().toString())
                                },
                                modifier = contentModifier
                            )
                            AppTab.CATALOG -> CatalogScreen(
                                viewModel = viewModel,
                                canEdit = currentRole == UserRole.OWNER || currentRole == UserRole.MANAGER,
                                modifier = contentModifier
                            )
                            AppTab.OPERATIONS, AppTab.CLIENTS -> OperationsHubScreen(
                                currentRole = currentRole,
                                analytics = analyticsSummary,
                                bookings = bookings,
                                clients = clients,
                                masters = masters,
                                mastersPerformance = dashboardSummary.mastersPerformance,
                                auditEvents = auditEvents,
                                onOpenBookingDetail = { id ->
                                    activeSubScreen = SubScreen.BookingDetail(id)
                                },
                                onSaveMaster = viewModel::saveMaster,
                                onDeleteMaster = viewModel::deleteMaster,
                                onExportCsv = viewModel::buildBookingsCsv,
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRoleSheet) {
        RoleSwitcherBottomSheet(
            currentRole = currentRole,
            masters = masters,
            selectedMasterId = selectedMasterId,
            onSelectRole = { newRole ->
                currentRole = newRole
                showRoleSheet = false
                activeSubScreen = null
                bookingsStatusFilter = ""
            },
            onSelectMaster = viewModel::setSelectedMasterId,
            onDismiss = { showRoleSheet = false },
            onLogout = {
                showRoleSheet = false
                appState = AppState.CLIENT_AUTH
            }
        )
    }
}
