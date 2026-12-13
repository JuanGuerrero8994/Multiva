package com.devjg.multiva.feature.wallet

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.devjg.multiva.Money
import com.devjg.multiva.Receipt

@Composable
fun WalletScreen(
    balances: List<Money>,
    movements: List<Receipt>,
    onTransfer: () -> Unit,
    onReceipt: (Receipt) -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Multiva", style = MaterialTheme.typography.headlineMedium) }
        items(balances) { balance ->
            Card(Modifier.fillMaxWidth()) {
                Text(balance.format(), Modifier.padding(16.dp))
            }
        }
        item { Button(onClick = onTransfer) { Text("Transferir") } }
        item { Text("Movimientos", style = MaterialTheme.typography.titleMedium) }
        if (movements.isEmpty()) item { Text("Todavía no hay movimientos") }
        items(movements, key = { it.id }) { receipt ->
            Card(onClick = { onReceipt(receipt) }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "${receipt.request.toAccountId}: -${receipt.request.amount.format()}",
                    Modifier.padding(16.dp)
                )
            }
        }
    }
}