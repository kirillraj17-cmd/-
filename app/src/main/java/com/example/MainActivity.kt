package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.OrderStatus
import com.example.domain.UserRole
import com.example.ui.screens.BookingDetailScreen
import com.example.ui.screens.BookingsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.ClientAuthScreen
import com.example.ui.screens.ClientPortalScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OfflineBookingCreateScreen
import com.example.ui.screens.OperationsHubScreen
import com.example.ui.screens.RevenueDrilldownScreen
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.RoseDark
import com.example.ui.theme.ServiceMotoTheme
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateSurface
import com.example.ui.viewmodel.AppScreenState
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.ServiceViewModel
import com.example.ui.viewmodel.SubScreen
import java.time.LocalDate

private fun AppTab.icon(): ImageVector = when (this) {
    AppTab.DASHBOARD -> Icons.Default.Dashboard
    AppTab.CALENDAR -> Icons.Default.CalendarMonth
    AppTab.BOOKINGS -> Icons.Default.DirectionsCar
    AppTab.CATALOG -> Icons.Default.Inventory2
    AppTab.OPERATIONS -> Icons.Default.Hub
    AppTab.CLIENTS -> Icons.Default.People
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
    val appScreen by viewModel.appScreen.collectAsStateWithLifecycle()
    val currentRole by viewModel.currentRole.collectAsStateWithLifecycle()
    val currentStaffUser by viewModel.currentStaffUser.collectAsStateWithLifecycle()
    val currentClient by viewModel.currentClient.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val bookingsStatusFilter by viewModel.bookingsStatusFilter.collectAsStateWithLifecycle()
    val activeSubScreen by viewModel.activeSubScreen.collectAsStateWithLifecycle()

    val selectedMasterId by viewModel.selectedMasterId.collectAsStateWithLifecycle()
    val clientPhone by viewModel.clientPhoneFilter.collectAsStateWithLifecycle()
    val bookings by viewModel.bookings.collectAsStateWithLifecycle()
    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val masters by viewModel.masters.collectAsStateWithLifecycle()
    val staffUsers by viewModel.staffUsers.collectAsStateWithLifecycle()
    val blocks by viewModel.blocks.collectAsStateWithLifecycle()
    val auditEvents by viewModel.auditEvents.collectAsStateWithLifecycle()
    val dashboardSummary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val analyticsSummary by viewModel.analyticsSummary.collectAsStateWithLifecycle()

    val roleTabs = remember(currentRole) {
        viewModel.roleTabs(currentRole)
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    when (appScreen) {
        AppScreenState.CLIENT_AUTH -> {
            ClientAuthScreen(viewModel = viewModel)
        }

        AppScreenState.CLIENT_PORTAL -> {
            val clientNotifications by viewModel.observeClientNotifications(clientPhone).collectAsStateWithLifecycle(emptyList())

            if (activeSubScreen != null) {
                BackHandler { viewModel.closeSubScreen() }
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
                                onBack = { viewModel.closeSubScreen() }
                            )
                        }
                        else -> viewModel.closeSubScreen()
                    }
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                    )
                }
            } else {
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
                                TextButton(
                                    onClick = { viewModel.logout() },
                                    modifier = Modifier.testTag("client_logout_btn")
                                ) {
                                    Text("Выйти")
                                }
                            }
                        )
                    }
                ) { pad ->
                    ClientPortalScreen(
                        clientPhone = clientPhone,
                        currentClient = currentClient,
                        bookings = bookings,
                        blocks = blocks,
                        notifications = clientNotifications,
                        onMarkNotificationRead = viewModel::markNotificationRead,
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
                            viewModel.transitionStatus(id, OrderStatus.CANCELLED)
                        },
                        onSubmitFeedback = viewModel::submitFeedback,
                        modifier = Modifier.padding(pad).fillMaxSize()
                    )
                }
            }
        }

        AppScreenState.ADMIN_DASHBOARD -> {
            if (activeSubScreen != null) {
                BackHandler { viewModel.closeSubScreen() }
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
                                onBack = { viewModel.closeSubScreen() }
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
                                            viewModel.openSubScreen(SubScreen.BookingDetail(createdId))
                                        }
                                    )
                                },
                                onBack = { viewModel.closeSubScreen() }
                            )
                        }
                        is SubScreen.RevenueDrilldown -> {
                            RevenueDrilldownScreen(
                                bookings = bookings,
                                onOpenBookingDetail = { id ->
                                    viewModel.openSubScreen(SubScreen.BookingDetail(id))
                                },
                                onBack = { viewModel.closeSubScreen() }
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
                    val resolvedTab = if (currentTab in roleTabs) currentTab else (roleTabs.firstOrNull() ?: AppTab.BOOKINGS)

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
                                            text = currentStaffUser?.positionTitle?.ifBlank { currentRole.labelRu } ?: currentRole.labelRu,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                },
                                actions = {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = IndigoSoft,
                                        border = BorderStroke(1.dp, IndigoAccent.copy(alpha = 0.35f)),
                                        modifier = Modifier.padding(end = 4.dp)
                                    ) {
                                        Text(
                                            text = currentStaffUser?.fullName ?: currentRole.labelRu,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = IndigoDeep,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.logout() },
                                        modifier = Modifier.testTag("staff_logout_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                            contentDescription = "Выйти",
                                            tint = RoseDark
                                        )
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
                                            selected = resolvedTab == tab,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = { Icon(tab.icon(), contentDescription = tab.label) },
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
                                            selected = resolvedTab == tab,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = { Icon(tab.icon(), contentDescription = tab.label) },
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

                                when (resolvedTab) {
                                    AppTab.DASHBOARD -> DashboardScreen(
                                        summary = dashboardSummary,
                                        onOpenBookingsFiltered = viewModel::openBookingsFiltered,
                                        onOpenBookingDetail = { id ->
                                            viewModel.openSubScreen(SubScreen.BookingDetail(id))
                                        },
                                        onOpenOfflineBooking = {
                                            viewModel.openSubScreen(SubScreen.OfflineBookingCreate(LocalDate.now().toString()))
                                        },
                                        onOpenRevenueDrilldown = {
                                            viewModel.openSubScreen(SubScreen.RevenueDrilldown)
                                        },
                                        onOpenMasterDetail = { masterId ->
                                            viewModel.setSelectedMasterId(masterId)
                                            viewModel.selectTab(AppTab.OPERATIONS)
                                        },
                                        modifier = contentModifier
                                    )
                                    AppTab.CALENDAR -> CalendarScreen(
                                        bookings = bookings,
                                        blocks = blocks,
                                        onOpenBookingDetail = { id ->
                                            viewModel.openSubScreen(SubScreen.BookingDetail(id))
                                        },
                                        onCreateBookingForDate = { dateIso ->
                                            viewModel.openSubScreen(SubScreen.OfflineBookingCreate(dateIso))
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
                                            viewModel.openSubScreen(SubScreen.BookingDetail(id))
                                        },
                                        onOpenNewBooking = {
                                            viewModel.openSubScreen(SubScreen.OfflineBookingCreate(LocalDate.now().toString()))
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
                                        currentStaffUserId = currentStaffUser?.id,
                                        analytics = analyticsSummary,
                                        bookings = bookings,
                                        clients = clients,
                                        masters = masters,
                                        staffUsers = staffUsers,
                                        mastersPerformance = dashboardSummary.mastersPerformance,
                                        auditEvents = auditEvents,
                                        onOpenBookingDetail = { id ->
                                            viewModel.openSubScreen(SubScreen.BookingDetail(id))
                                        },
                                        onSaveClient = viewModel::saveClient,
                                        onSaveMaster = viewModel::saveMaster,
                                        onDeleteMaster = viewModel::deleteMaster,
                                        onSaveStaffUser = viewModel::saveStaffUser,
                                        onDeleteStaffUser = viewModel::deleteStaffUser,
                                        onExportCsv = viewModel::buildBookingsCsv,
                                        modifier = contentModifier
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
