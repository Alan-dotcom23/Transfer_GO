package com.proyecto.tgo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.proyecto.tgo.model.RolUsuario
import com.proyecto.tgo.util.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SessionManager(application)

    val isLoggedIn = sessionManager.isLoggedIn.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    private val _rolActual = MutableStateFlow(RolUsuario.TRANSFER)
    val rolActual: StateFlow<RolUsuario> = _rolActual.asStateFlow()

    fun login(email: String, rol: RolUsuario = RolUsuario.TRANSFER) {
        viewModelScope.launch {
            _rolActual.value = rol
            sessionManager.saveSession(email, rol.name)
        }
    }

    fun cambiarRolDemo(rol: RolUsuario) {
        _rolActual.value = rol
    }

    fun logout() {
        viewModelScope.launch {
            sessionManager.clearSession()
        }
    }
}