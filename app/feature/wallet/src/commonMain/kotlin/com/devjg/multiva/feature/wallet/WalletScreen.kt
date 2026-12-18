package com.devjg.multiva.feature.wallet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.devjg.multiva.Direction
import com.devjg.multiva.Money
import com.devjg.multiva.Movement
import com.devjg.multiva.Receipt

@Composable
fun WalletScreen(
    accountCode: String,
    balances: List<Money>,
    movements: List<Movement>,
    onTransfer: () -> Unit,
    onReceipt: (Receipt) -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Multiva", style = MaterialTheme.typography.headlineMedium) }
        item { Text("Tu código de cuenta: $accountCode") }
        items(balances) { balance ->
            Card(Modifier.fillMaxWidth()) {
                Text(balance.format(), Modifier.padding(16.dp))
            }
        }
        item { Button(onClick = onTransfer) { Text("Transferir") } }
        item { Text("Movimientos", style = MaterialTheme.typography.titleMedium) }
        if (movements.isEmpty()) item { Text("Todavía no hay movimientos") }
        items(movements, key = { it.receipt.id + it.direction.name }) { movement ->
            val sent = movement.direction == Direction.SENT
            val amount = movement.receipt.request.amount.format()
            Card(
                Modifier.fillMaxWidth().let {
                    if (sent) it.clickable { onReceipt(movement.receipt) } else it
                }
            ) {
                Text(
                    if (sent) "Enviado a ${movement.counterpart}: -$amount"
                    else "Recibido de ${movement.counterpart}: +$amount",
                    Modifier.padding(16.dp)
                )
            }
        }
    }
}