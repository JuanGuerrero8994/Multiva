package com.devjg.multiva.feature.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun AuthScreen(
    loading: Boolean,
    error: String?,
    onSubmit: (email: String, password: String, register: Boolean) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var register by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Multiva", style = MaterialTheme.typography.headlineMedium)
        Text(if (register) "Crear cuenta" else "Ingresar")
        OutlinedTextField(
            email, { email = it },
            label = { Text("Email") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        OutlinedTextField(
            password, { password = it },
            label = { Text("Contraseña (mínimo 8)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
            onClick = { onSubmit(email, password, register) },
            enabled = !loading && email.isNotBlank() && password.isNotEmpty()
        ) { Text(if (loading) "Enviando..." else if (register) "Registrarme" else "Ingresar") }
        TextButton(onClick = { register = !register }) {
            Text(if (register) "Ya tengo cuenta" else "No tengo cuenta")
        }
    }
}
