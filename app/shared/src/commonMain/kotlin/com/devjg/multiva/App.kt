package com.devjg.multiva

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.devjg.multiva.feature.receipt.ReceiptScreen
import com.devjg.multiva.feature.transfer.TransferApi
import com.devjg.multiva.feature.transfer.TransferScreen
import com.devjg.multiva.feature.wallet.WalletApi
import com.devjg.multiva.feature.wallet.WalletScreen
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.statement.bodyAsText
import kotlin.coroutines.cancellation.CancellationException
import kotlin.uuid.Uuid

private const val BASE_URL = "http://localhost:8080"

@OptIn(kotlin.uuid.ExperimentalUuidApi::class)
@Composable
fun App() {
    val walletApi = remember { WalletApi(BASE_URL) }
    val transferApi = remember { TransferApi(BASE_URL) }
    var balances by remember { mutableStateOf(emptyList<Money>()) }
    var movements by remember { mutableStateOf(emptyList<Receipt>()) }
    var transferring by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<TransferRequest?>(null) }
    var lastReceipt by remember { mutableStateOf<Receipt?>(null) }
    var failed by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        try {
            balances = walletApi.balances()
            movements = walletApi.history()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            notice = "No se pudieron cargar los datos"
        }
    }

    LaunchedEffect(pending, failed) {
        val request = pending ?: return@LaunchedEffect
        if (failed) return@LaunchedEffect
        try {
            lastReceipt = transferApi.transfer(request)
            reload++
            pending = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: ClientRequestException) {
            notice = e.response.bodyAsText()
            pending = null
        } catch (e: Exception) {
            failed = true
        }
    }

    MaterialTheme {
        val receipt = lastReceipt
        if (receipt != null) {
            ReceiptScreen(receipt, onDone = { lastReceipt = null })
        } else if (transferring) {
            TransferScreen(
                onConfirm = { account, money ->
                    notice = ""
                    pending = TransferRequest(Uuid.random().toString(), account, money)
                    transferring = false
                },
                onBack = { transferring = false }
            )
        } else if (pending != null) {
            Column(Modifier.safeDrawingPadding().padding(16.dp)) {
                Text(if (failed) "No pudimos confirmar el envío" else "Enviando...")
                if (failed) Button(onClick = { failed = false }) { Text("Reintentar") }
            }
        } else {
            Column(Modifier.safeDrawingPadding()) {
                if (notice.isNotEmpty()) Text(notice, Modifier.padding(16.dp))
                TextButton(onClick = { notice = ""; reload++ }) { Text("Actualizar saldos") }
                WalletScreen(
                    balances = balances,
                    movements = movements,
                    onTransfer = { transferring = true },
                    onReceipt = { lastReceipt = it }
                )
            }
        }
    }
}