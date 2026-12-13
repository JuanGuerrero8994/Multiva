package com.devjg.multiva.feature.receipt

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.devjg.multiva.Receipt
import kotlin.time.Instant
@OptIn(kotlin.time.ExperimentalTime::class)
@Composable
fun ReceiptScreen(receipt: Receipt, onDone: () -> Unit) {
    val date = Instant.fromEpochMilliseconds(receipt.createdAtEpochMs)
        .toString().take(16).replace('T', ' ')

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Transferencia enviada", style = MaterialTheme.typography.titleLarge)
        Text(receipt.request.amount.format(), style = MaterialTheme.typography.displaySmall)
        Text("Para: ${receipt.request.toAccountId}")
        Text("Fecha: $date UTC")
        Text("Comprobante: ${receipt.id.take(8).uppercase()}")
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Listo") }
    }
}
