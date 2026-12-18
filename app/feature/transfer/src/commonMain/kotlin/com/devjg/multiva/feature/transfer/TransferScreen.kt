package com.devjg.multiva.feature.transfer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.devjg.multiva.Currency
import com.devjg.multiva.Money


@Composable
fun TransferScreen(onConfirm: (String, Money) -> Unit, onBack: () -> Unit) {
    var account by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(Currency.ARS) }
    val minor = parseMinor(amount)

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Transferir", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = account,
            onValueChange = { account = it },
            label = { Text("Código de cuenta del destinatario") }
        )
        OutlinedTextField(
            amount, { amount = it },
            label = { Text("Monto") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Currency.entries.forEach {
                FilterChip(currency == it, { currency = it }, label = { Text(it.name) })
            }
        }
        Button(
            onClick = { minor?.let { onConfirm(account.trim(), Money(it, currency)) } },
            enabled = account.isNotBlank() && minor != null
        ) { Text("Continuar") }
        TextButton(onClick = onBack) { Text("Volver") }
    }
}

private fun parseMinor(text: String): Long? {
    val parts = text.trim().replace('.', ',').split(',')
    val whole = parts[0]
    val cents = parts.getOrElse(1) { "" }
    if (parts.size > 2 || whole.length !in 1..12 || cents.length > 2) return null
    if (!(whole + cents).all { it in '0'..'9' }) return null
    return (whole.toLong() * 100 + cents.padEnd(2, '0').toLong()).takeIf { it > 0 }
}
