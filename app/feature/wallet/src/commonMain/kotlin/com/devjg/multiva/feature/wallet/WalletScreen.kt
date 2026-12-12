package com.devjg.multiva.feature.wallet

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.devjg.multiva.Money

@Composable
fun WalletScreen(balances: List<Money>, onTransfer: () -> Unit) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Multiva", style = MaterialTheme.typography.headlineMedium)
        balances.forEach { balance ->
            Card(Modifier.fillMaxWidth()) {
                Text(balance.format(), Modifier.padding(16.dp))
            }
        }
        Button(onClick = onTransfer) { Text("Transferir") }
    }
}