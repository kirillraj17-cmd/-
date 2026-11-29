package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.UserRole
import com.example.domain.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val selectedRole: UserRole = UserRole.OWNER,
    val username: String = "admin",
    val password: String = "",
    val clientPhone: String = "+79105550101",
    val selectedMasterId: Long = 1L,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isAuthenticated: Boolean = false
)

class LoginViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun setRole(role: UserRole) {
        _uiState.update {
            it.copy(
                selectedRole = role,
                errorMessage = null,
                password = "",
                username = when (role) {
                    UserRole.OWNER -> "owner"
                    UserRole.MANAGER -> "manager"
                    UserRole.MASTER -> "master"
                    UserRole.CLIENT -> "+79105550101"
                }
            )
        }
    }

    fun setUsername(username: String) {
        _uiState.update { it.copy(username = username, errorMessage = null) }
    }

    fun setPassword(password: String) {
        _uiState.update { it.copy(password = password, errorMessage = null) }
    }

    fun setClientPhone(phone: String) {
        _uiState.update { it.copy(clientPhone = phone, username = phone, errorMessage = null) }
    }

    fun setSelectedMasterId(masterId: Long) {
        _uiState.update { it.copy(selectedMasterId = masterId) }
    }

    fun login() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val state = _uiState.value
            val valid = when (state.selectedRole) {
                UserRole.OWNER -> {
                    state.username.isNotBlank() && (state.password.isBlank() || state.password == "1111" || state.password.length >= 4)
                }
                UserRole.MANAGER -> {
                    state.username.isNotBlank() && (state.password.isBlank() || state.password == "2222" || state.password.length >= 4)
                }
                UserRole.MASTER -> {
                    state.username.isNotBlank() && (state.password.isBlank() || state.password == "3333" || state.password.length >= 4)
                }
                UserRole.CLIENT -> {
                    val phoneToCheck = if (state.clientPhone.isNotBlank()) state.clientPhone else state.username
                    val norm = Validators.normalizePhone(phoneToCheck)
                    norm.length >= 10
                }
            }

            if (valid) {
                _uiState.update { it.copy(isLoading = false, isAuthenticated = true) }
            } else {
                val errorMsg = when (state.selectedRole) {
                    UserRole.CLIENT -> "Укажите корректный номер телефона (не менее 10 цифр)"
                    else -> "Неверный логин или пароль/ПИН-код (попробуйте 1111 / 2222 / 3333)"
                }
                _uiState.update { it.copy(isLoading = false, errorMessage = errorMsg) }
            }
        }
    }

    fun logout() {
        _uiState.update {
            LoginUiState(
                selectedRole = it.selectedRole,
                isAuthenticated = false
            )
        }
    }

    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LoginViewModel() as T
        }
    }
}
