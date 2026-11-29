package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MasterEntity
import com.example.domain.DayAvailability
import com.example.domain.OrderStatus
import com.example.domain.UserRole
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
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.RoseDark
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SkyDark
import com.example.ui.theme.SkySoft
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.VioletAccent

@Composable
fun StatusBadge(statusKey: String, modifier: Modifier = Modifier) {
    val st = OrderStatus.fromKey(statusKey)
    val (bg, fg) = when (st) {
        OrderStatus.CONFIRMED -> AmberSoft to AmberDark
        OrderStatus.APPROVED -> EmeraldSoft to EmeraldDark
        OrderStatus.IN_PROGRESS -> SkySoft to SkyDark
        OrderStatus.COMPLETED -> SlateSurfaceVariant to InkMuted
        OrderStatus.CANCELLED -> RoseSoft to RoseDark
        OrderStatus.DRAFT -> SlateSurfaceVariant to InkMuted
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = st.labelRu,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
fun DayAvailabilityBadge(availability: DayAvailability, modifier: Modifier = Modifier) {
    val (bg, fg, dot) = when (availability) {
        DayAvailability.FREE -> Triple(EmeraldSoft, EmeraldDark, EmeraldAccent)
        DayAvailability.PARTIAL -> Triple(AmberSoft, AmberDark, AmberAccent)
        DayAvailability.FULL -> Triple(RoseSoft, RoseDark, RoseAccent)
        DayAvailability.OFF -> Triple(SlateSurfaceVariant, InkMuted, InkMuted)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dot)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = availability.labelRu,
                color = fg,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
fun KpiMetricCard(
    label: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    containerColor: Color = SlateSurface,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, SlateBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, SlateBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (title != null || trailing != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (title != null) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    trailing?.invoke()
                }
                Spacer(Modifier.height(12.dp))
            }
            content()
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = IndigoSoft,
            modifier = Modifier.size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = IndigoAccent,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
        Spacer(Modifier.height(4.dp))
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = InkMuted)
    }
}

@Composable
fun GradientBarChart(
    values: List<Pair<String, Int>>,
    modifier: Modifier = Modifier,
    barColorStart: Color = IndigoAccent,
    barColorEnd: Color = VioletAccent
) {
    val maxVal = (values.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(top = 8.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = values.size.coerceAtLeast(1)
                val slotW = size.width / count
                val barW = (slotW * 0.65f).coerceAtLeast(4f)
                val baselineY = size.height - 6f

                drawLine(
                    color = SlateBorder,
                    start = Offset(0f, baselineY),
                    end = Offset(size.width, baselineY),
                    strokeWidth = 2f
                )

                values.forEachIndexed { idx, (_, v) ->
                    val ratio = (v.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    val barH = (baselineY - 6f) * ratio
                    val x = idx * slotW + (slotW - barW) / 2f
                    if (barH > 2f) {
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(barColorStart, barColorEnd)),
                            topLeft = Offset(x, baselineY - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    } else {
                        drawRoundRect(
                            color = SlateBorder,
                            topLeft = Offset(x, baselineY - 3f),
                            size = Size(barW, 3f),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                    }
                }
            }
        }
        if (values.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val step = (values.size / 5).coerceAtLeast(1)
                values.forEachIndexed { idx, (label, _) ->
                    if (idx % step == 0 || idx == values.lastIndex) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleSwitcherBottomSheet(
    currentRole: UserRole,
    masters: List<MasterEntity>,
    selectedMasterId: Long,
    onSelectRole: (UserRole) -> Unit,
    onSelectMaster: (Long) -> Unit,
    onDismiss: () -> Unit,
    onLogout: () -> Unit = {}
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Режим работы и роль",
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )
            Text(
                text = "Переключайтесь между панелями владельца, менеджера, мастера и клиентской записью.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
            Spacer(Modifier.height(4.dp))

            UserRole.entries.forEach { role ->
                val selected = role == currentRole
                val desc = when (role) {
                    UserRole.OWNER -> "Дашборд, аналитика, каталог, мастера, цены и оплаты"
                    UserRole.MANAGER -> "Календарь постов, офлайн-запись, клиенты и статусы"
                    UserRole.MASTER -> "Мои записи, учёт выполненных работ и запчастей"
                    UserRole.CLIENT -> "Онлайн-запись, личный кабинет, перенос и отзывы"
                }
                val icon = when (role) {
                    UserRole.OWNER -> Icons.Default.CheckCircle
                    UserRole.MANAGER -> Icons.Default.Schedule
                    UserRole.MASTER -> Icons.Default.Build
                    UserRole.CLIENT -> Icons.Default.Person
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("role_option_${role.key}")
                        .clickable {
                            onSelectRole(role)
                            if (role != UserRole.MASTER) onDismiss()
                        },
                    shape = MaterialTheme.shapes.medium,
                    color = if (selected) IndigoSoft else SlateSurface,
                    border = BorderStroke(1.dp, if (selected) IndigoAccent else SlateBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) IndigoDeep else InkMuted
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = role.labelRu,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) IndigoDeep else InkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }
                }
            }

            if (currentRole == UserRole.MASTER && masters.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Активный мастер:",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary
                )
                masters.forEach { m ->
                    val isSel = m.userId == selectedMasterId
                    OutlinedButton(
                        onClick = {
                            onSelectMaster(m.userId)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize(),
                        border = BorderStroke(1.dp, if (isSel) IndigoAccent else SlateBorder)
                    ) {
                        Text(
                            text = if (isSel) "✓ ${m.name}" else m.name,
                            color = if (isSel) IndigoDeep else InkPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("logout_button"),
                border = BorderStroke(1.dp, RoseAccent)
            ) {
                Text("Выйти из системы", color = RoseDark)
            }
        }
    }
}
