package com.proyecto.tgo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.proyecto.tgo.util.SessionManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SessionManager(application)

    // Estado reactivo que Compose observará para saber si debe ir al Home o al Login
    val isLoggedIn = sessionManager.isLoggedIn.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    fun login(email: String) {
        viewModelScope.launch {
            // Aquí luego validaremos con la API o el Backend de Spring Boot.
            // Por ahora, simulamos rol de transportista al ingresar.
            sessionManager.saveSession(email, "transportista")
        }
    }

    fun logout() {
        viewModelScope.launch {
            sessionManager.clearSession()
        }
    }
}