package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.MasterEntity
import com.example.domain.ServiceConfig
import com.example.domain.UserRole
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.viewmodel.LoginViewModel

@Composable
fun LoginScreen(
    masters: List<MasterEntity>,
    loginViewModel: LoginViewModel,
    onLoginSuccess: (UserRole, Long?, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by loginViewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.isAuthenticated) {
        onLoginSuccess(uiState.selectedRole, uiState.selectedMasterId, uiState.username)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        contentPadding = PaddingValues(vertical = 24.dp)
    ) {
        item {
            Surface(
                shape = CircleShape,
                color = IndigoSoft,
                modifier = Modifier.size(72.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp).padding(8.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = ServiceConfig.SERVICE_NAME,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = InkPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Авторизация в системе сервиса",
                style = MaterialTheme.typography.bodyMedium,
                color = InkMuted
            )
            Spacer(Modifier.height(24.dp))
        }

        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Выберите роль:",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary
                )
                UserRole.entries.forEach { role ->
                    val selected = role == uiState.selectedRole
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
                            .testTag("login_role_${role.key}")
                            .clickable { loginViewModel.setRole(role) },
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
                                    text = when (role) {
                                        UserRole.OWNER -> "Полный доступ (владелец сервиса)"
                                        UserRole.MANAGER -> "Управление записями и календарь постов"
                                        UserRole.MASTER -> "Учёт выполненных работ и запчастей"
                                        UserRole.CLIENT -> "Личный кабинет и онлайн-запись"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiState.selectedRole == UserRole.MASTER) {
                        Text(
                            text = "Выберите мастера:",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            masters.forEach { m ->
                                val isSel = m.userId == uiState.selectedMasterId
                                OutlinedButton(
                                    onClick = { loginViewModel.setSelectedMasterId(m.userId) },
                                    modifier = Modifier.weight(1f),
                                    border = BorderStroke(1.dp, if (isSel) IndigoAccent else SlateBorder)
                                ) {
                                    Text(m.name.split(" ").first(), color = if (isSel) IndigoDeep else InkPrimary)
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }

                    // Username text field
                    OutlinedTextField(
                        value = uiState.username,
                        onValueChange = loginViewModel::setUsername,
                        label = {
                            Text(
                                if (uiState.selectedRole == UserRole.CLIENT) "Телефон клиента *"
                                else "Имя пользователя / логин *"
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (uiState.selectedRole == UserRole.CLIENT) KeyboardType.Phone else KeyboardType.Text
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_username_input"),
                        singleLine = true
                    )

                    // Password text field
                    OutlinedTextField(
                        value = uiState.password,
                        onValueChange = loginViewModel::setPassword,
                        label = {
                            Text(
                                when (uiState.selectedRole) {
                                    UserRole.OWNER -> "Пароль / ПИН (демо: 1111)"
                                    UserRole.MANAGER -> "Пароль / ПИН (демо: 2222)"
                                    UserRole.MASTER -> "Пароль / ПИН (демо: 3333)"
                                    UserRole.CLIENT -> "Пароль (опционально)"
                                }
                            )
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input"),
                        singleLine = true
                    )

                    if (uiState.errorMessage != null) {
                        Text(
                            text = uiState.errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = RoseAccent
                        )
                    }

                    Button(
                        onClick = { loginViewModel.login() },
                        enabled = !uiState.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("login_submit_btn")
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Default.Lock, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Войти в систему")
                        }
                    }
                }
            }
        }
    }
}
