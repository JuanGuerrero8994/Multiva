package com.devjg.multiva

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.devjg.multiva.base.network.Session
import com.devjg.multiva.feature.auth.AuthApi
import com.devjg.multiva.feature.auth.AuthOutcome
import com.devjg.multiva.feature.auth.LoginScreen
import com.devjg.multiva.feature.receipt.ReceiptScreen
import com.devjg.multiva.feature.transfer.TransferApi
import com.devjg.multiva.feature.transfer.TransferScreen
import com.devjg.multiva.feature.wallet.WalletApi
import com.devjg.multiva.feature.wallet.WalletScreen
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlin.coroutines.cancellation.CancellationException
import kotlin.uuid.Uuid
import kotlinx.coroutines.launch

private const val BASE_URL = "http://localhost:8080"

@OptIn(kotlin.uuid.ExperimentalUuidApi::class)
@Composable
fun App() {
    val session = remember { Session() }
    val authApi = remember { AuthApi(BASE_URL) }
    val walletApi = remember { WalletApi(BASE_URL, session) }
    val transferApi = remember { TransferApi(BASE_URL, session) }
    val scope = rememberCoroutineScope()

    var loggedIn by remember { mutableStateOf(false) }
    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    var balances by remember { mutableStateOf(emptyList<Money>()) }
    var movements by remember { mutableStateOf(emptyList<Movement>()) }
    var accountCode by remember { mutableStateOf("") }

    var transferring by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<TransferRequest?>(null) }
    var lastReceipt by remember { mutableStateOf<Receipt?>(null) }
    var failed by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    fun logout() {
        session.token = null
        loggedIn = false
        balances = emptyList()
        movements = emptyList()
        accountCode = ""
        transferring = false
        pending = null
        lastReceipt = null
        failed = false
        notice = ""
    }

    fun authenticate(email: String, password: String, register: Boolean) {
        scope.launch {
            authLoading = true
            authError = null

            val outcome = if (register) {
                authApi.register(email, password)
            } else {
                authApi.login(email, password)
            }

            when (outcome) {
                is AuthOutcome.Success -> {
                    session.token = outcome.token
                    loggedIn = true
                    reload++
                }
                is AuthOutcome.Failure -> {
                    authError = outcome.message
                }
            }

            authLoading = false
        }
    }

    LaunchedEffect(reload, loggedIn) {
        if (!loggedIn) return@LaunchedEffect

        try {
            balances = walletApi.balances()
            movements = walletApi.history()
            accountCode = walletApi.account()

        } catch (e: CancellationException) {
            throw e
        } catch (e: ClientRequestException) {
            if (e.response.status == HttpStatusCode.Unauthorized) {
                logout()
            } else {
                notice = "No se pudieron cargar los datos"
            }
        } catch (e: Exception) {
            notice = "No se pudieron cargar los datos"
            println("Error al cargar datos: ${e.message}")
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
            if (e.response.status == HttpStatusCode.Unauthorized) {
                logout()
            } else {
                notice = e.response.bodyAsText()
                pending = null
            }
        } catch (e: Exception) {
            failed = true
        }
    }

    MaterialTheme {
        val receipt = lastReceipt

        if (!loggedIn) {
            LoginScreen(
                loading = authLoading,
                error = authError,
                onLogin = { email, password ->
                    authenticate(email, password, register = false)
                },
                onRegister = { email, password ->
                    authenticate(email, password, register = true)
                }
            )

        } else if (receipt != null) {
            ReceiptScreen(
                receipt,
                onDone = { lastReceipt = null }
            )

        } else if (transferring) {
            TransferScreen(
                onConfirm = { account, money ->
                    notice = ""
                    pending = TransferRequest(
                        Uuid.random().toString(),
                        account,
                        money
                    )
                    transferring = false
                },
                onBack = { transferring = false }
            )

        } else if (pending != null) {
            Column(
                Modifier
                    .safeDrawingPadding()
                    .padding(16.dp)
            ) {
                Text(
                    if (failed) "No pudimos confirmar el envío"
                    else "Enviando..."
                )

                if (failed) {
                    Button(onClick = { failed = false }) {
                        Text("Reintentar")
                    }
                }
            }

        } else {
            Column(Modifier.safeDrawingPadding()) {
                if (notice.isNotEmpty()) {
                    Text(
                        notice,
                        Modifier.padding(16.dp)
                    )
                }

                Row {
                    TextButton(
                        onClick = {
                            notice = ""
                            reload++
                        }
                    ) {
                        Text("Actualizar saldos")
                    }

                    TextButton(onClick = { logout() }) {
                        Text("Salir")
                    }
                }

                WalletScreen(
                    accountCode = accountCode,
                    balances = balances,
                    movements = movements,
                    onTransfer = { transferring = true },
                    onReceipt = { lastReceipt = it }
                )
            }
        }
    }
}