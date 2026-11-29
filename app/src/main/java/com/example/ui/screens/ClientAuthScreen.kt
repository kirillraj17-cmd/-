package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.ActionResult
import com.example.domain.ServiceConfig
import com.example.domain.Validators
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.RoseAccent
import com.example.ui.viewmodel.ServiceViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientAuthScreen(
    viewModel: ServiceViewModel,
    onClientLogin: (phone: String, fullName: String) -> Unit,
    onOpenAdminLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isRegisterMode by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf("+7") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val glassFillBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.26f),
            Color.White.copy(alpha = 0.10f)
        )
    )
    val glassBorderBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.60f),
            Color.White.copy(alpha = 0.16f)
        )
    )
    val cardBackground = Color(0xF2000000) // Black login window background

    Box(modifier = modifier.fillMaxSize()) {
        // High-quality background photo of CFMOTO ATV in forest
        Image(
            painter = painterResource(id = R.drawable.bg_client_auth),
            contentDescription = "Фон сервиса мототехники",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Gradient dark scrim overlay for readability while keeping the ATV visible
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x660B1220),
                            Color(0x990F172A),
                            Color(0xDC0B1220)
                        )
                    )
                )
        )

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = Color.White
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_orange_fruit),
                                contentDescription = "Логотип апельсин",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, Color(0xFFF97316), CircleShape)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "ORANGE",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "СЕРВИС",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFD8A8)
                            )
                        }
                    },
                    actions = {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            IconButton(
                                onClick = onOpenAdminLogin,
                                modifier = Modifier.testTag("admin_settings_gear_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Вход для сотрудников сервиса",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                )
            }
        ) { pad ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                // Top Hero with Orange Logo & ORANGE title
                item {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_orange_fruit),
                            contentDescription = "Логотип спелый апельсин",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .border(2.dp, Color(0xFFFFA94D), CircleShape)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "ORANGE",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "СЕРВИС",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFB366)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isRegisterMode) {
                            "Регистрация: укажите телефон и придумайте пароль"
                        } else {
                            "Личный кабинет: вход по телефону и паролю"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFE2E8F0)
                    )
                    Spacer(Modifier.height(18.dp))
                }

                // Black Card: "фон окошка логирования чёрный"
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = cardBackground
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isRegisterMode) "Регистрация" else "Авторизация",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFEA580C).copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, Color(0xFFF97316).copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = if (isRegisterMode) "Новый клиент" else "Клиент",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFD8A8),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            val fieldColors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFF141418),
                                unfocusedContainerColor = Color(0xFF0E0E12),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = Color(0xFFF97316),
                                focusedBorderColor = Color(0xFFF97316),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                                focusedLabelColor = Color(0xFFFFB366),
                                unfocusedLabelColor = Color(0xFF94A3B8),
                                focusedLeadingIconColor = Color(0xFFFFB366),
                                unfocusedLeadingIconColor = Color(0xFF94A3B8),
                                focusedTrailingIconColor = Color.White,
                                unfocusedTrailingIconColor = Color(0xFF94A3B8)
                            )

                            if (isRegisterMode) {
                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = {
                                        fullName = it
                                        errorMessage = null
                                    },
                                    label = { Text("Ваше Имя / ФИО *") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Person, contentDescription = null)
                                    },
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("client_auth_name_input"),
                                    singleLine = true
                                )
                            }

                            OutlinedTextField(
                                value = phone,
                                onValueChange = {
                                    phone = it
                                    errorMessage = null
                                },
                                label = { Text("Номер телефона (+7...) *") },
                                leadingIcon = {
                                    Icon(Icons.Default.Phone, contentDescription = null)
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("client_auth_phone_input"),
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    errorMessage = null
                                },
                                label = {
                                    Text(if (isRegisterMode) "Придумайте пароль * (от 4 знаков)" else "Пароль *")
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = null)
                                },
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (passwordVisible) "Скрыть пароль" else "Показать пароль"
                                        )
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("client_auth_password_input"),
                                singleLine = true
                            )

                            if (errorMessage != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF7F1D1D)
                                ) {
                                    Text(
                                        text = errorMessage ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFFECACA),
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("client_auth_error_text")
                                    )
                                }
                            }

                            // Frosted glass button ("полупрозрачная как стекло")
                            Button(
                                onClick = {
                                    errorMessage = null
                                    val normPhone = Validators.normalizePhone(phone)
                                    if (normPhone.length < 10) {
                                        errorMessage = "Укажите корректный номер телефона (не менее 10 цифр)"
                                        return@Button
                                    }
                                    if (password.trim().isEmpty()) {
                                        errorMessage = "Введите пароль"
                                        return@Button
                                    }
                                    if (isRegisterMode && fullName.trim().length < 2) {
                                        errorMessage = "Укажите ваше имя или ФИО"
                                        return@Button
                                    }
                                    if (isRegisterMode && password.trim().length < 4) {
                                        errorMessage = "Пароль должен содержать минимум 4 символа"
                                        return@Button
                                    }

                                    isLoading = true
                                    scope.launch {
                                        if (isRegisterMode) {
                                            when (val res = viewModel.registerClient(normPhone, fullName.trim(), password.trim())) {
                                                is ActionResult.Success -> {
                                                    isLoading = false
                                                    onClientLogin(res.data.phone, res.data.fullName)
                                                }
                                                is ActionResult.Error -> {
                                                    isLoading = false
                                                    errorMessage = res.message
                                                }
                                            }
                                        } else {
                                            when (val res = viewModel.loginClient(normPhone, password.trim())) {
                                                is ActionResult.Success -> {
                                                    isLoading = false
                                                    onClientLogin(res.data.phone, res.data.fullName)
                                                }
                                                is ActionResult.Error -> {
                                                    isLoading = false
                                                    errorMessage = res.message
                                                }
                                            }
                                        }
                                    }
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Transparent,
                                    contentColor = Color.White,
                                    disabledContainerColor = Color.Transparent,
                                    disabledContentColor = Color.White.copy(alpha = 0.6f)
                                ),
                                contentPadding = PaddingValues(0.dp),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(glassFillBrush, RoundedCornerShape(14.dp))
                                    .border(1.2.dp, glassBorderBrush, RoundedCornerShape(14.dp))
                                    .testTag("client_auth_submit_btn")
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            color = Color.White
                                        )
                                    } else {
                                        Text(
                                            text = if (isRegisterMode) "Зарегистрироваться" else "Войти",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            // Clickable text under the button: "Ещё не были у нас? Зарегистрируйтесь"
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!isRegisterMode) {
                                    TextButton(
                                        onClick = {
                                            isRegisterMode = true
                                            errorMessage = null
                                        },
                                        modifier = Modifier.testTag("toggle_register_mode_btn")
                                    ) {
                                        Text(
                                            text = "Ещё не были у нас? Зарегистрируйтесь",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color(0xFFFFB366),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                } else {
                                    TextButton(
                                        onClick = {
                                            isRegisterMode = false
                                            errorMessage = null
                                        },
                                        modifier = Modifier.testTag("toggle_login_mode_btn")
                                    ) {
                                        Text(
                                            text = "Уже зарегистрированы? Войти",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color(0xFFFFB366),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Convenient 1-tap demo test card
                item {
                    Spacer(Modifier.height(16.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                phone = "+79105550101"
                                password = "1234"
                                isRegisterMode = false
                                errorMessage = null
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xCC0F172A)
                        ),
                        border = BorderStroke(1.dp, Color(0xFFF97316).copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_orange_fruit),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Быстрый демо-вход ORANGE СЕРВИС",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFD8A8)
                                )
                                Text(
                                    text = "Нажмите здесь: телефон +79105550101, пароль 1234",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
