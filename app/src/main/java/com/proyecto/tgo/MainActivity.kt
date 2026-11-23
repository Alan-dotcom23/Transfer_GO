package com.proyecto.tgo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.proyecto.tgo.ui.screens.LoginScreen
import com.proyecto.tgo.ui.screens.MainScreen
import com.proyecto.tgo.ui.theme.TransferGOTheme
import com.proyecto.tgo.viewmodel.AuthViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TransferGOTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val authViewModel: AuthViewModel = viewModel()
                    val sesionIniciada by authViewModel.isLoggedIn.collectAsState()

                    if (sesionIniciada) {
                        MainScreen(
                            onCerrarSesion = { authViewModel.logout() },
                            authViewModel = authViewModel // <-- ESTA ES LA LÍNEA CORREGIDA
                        )
                    } else {
                        LoginScreen(
                            onLoginSuccess = { },
                            viewModel = authViewModel
                        )
                    }
                }
            }
        }
    }
}