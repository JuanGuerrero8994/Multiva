package com.devjg.multiva

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.devjg.multiva.feature.transfer.TransferScreen
import com.devjg.multiva.feature.wallet.WalletApi
import com.devjg.multiva.feature.wallet.WalletScreen
import kotlin.coroutines.cancellation.CancellationException


@Composable
@Preview
fun App() {
    val api = remember { WalletApi("http://localhost:8080") }
    var balances by remember { mutableStateOf(emptyList<Money>()) }

    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableStateOf(0) }
    var transferring by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }

    LaunchedEffect(attempt) {
        error = null
        try {
            balances = api.balances()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = "No se pudo conectar con el server"
            println("Error al cargar saldos: ${e.message}")
        }
    }

    MaterialTheme {
        if (transferring) {
            TransferScreen(
                onConfirm = { account, money ->
                    notice = "Pendiente de envío: ${money.format()} a $account"
                    transferring = false
                },
                onBack = { transferring = false }
            )
        } else {
            Column {
                // acá dejá tu bloque de error, si lo tenés
                if (notice.isNotEmpty()) {
                    Text(notice, Modifier.safeDrawingPadding().padding(16.dp))
                }
                WalletScreen(balances, onTransfer = { transferring = true })
            }
        }
    }
}