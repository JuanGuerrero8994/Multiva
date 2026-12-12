package com.devjg.multiva

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import com.devjg.multiva.feature.wallet.WalletApi
import com.devjg.multiva.feature.wallet.WalletScreen
import kotlin.coroutines.cancellation.CancellationException


@Composable
@Preview
fun App() {
    val api = remember { WalletApi("http://localhost:8080") }
    var balances by remember { mutableStateOf(emptyList<Money>()) }

    LaunchedEffect(Unit) {
        try {
            balances = api.balances()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            println("Error al cargar saldos: ${e.message}")
        }
    }

    MaterialTheme { WalletScreen(balances, onTransfer = {}) }
}