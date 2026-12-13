package com.devjg.multiva

import java.util.UUID

sealed interface TransferResult {
    data class Success(val receipt: Receipt) : TransferResult
    data object InvalidRequest : TransferResult
    data object InsufficientFunds : TransferResult
    data object KeyReused : TransferResult
}

class TransferService {
    private val balances = mutableMapOf(
        Currency.ARS to 100_000_000L, // 1.000.000,00
        Currency.USD to 500_000L,     // 5.000,00
        Currency.EUR to 100_000L,     // 1.000,00
        Currency.BRL to 100_000L      // 1.000,00
    )

    private val receipts = mutableMapOf<String, Receipt>()

    @Synchronized
    fun balances(): List<Money> = balances.map { Money(it.value, it.key) }

    @Synchronized
    fun history(): List<Receipt> = receipts.values.sortedByDescending { it.createdAtEpochMs }
    @Synchronized
    fun transfer(request: TransferRequest): TransferResult {
        receipts[request.idempotencyKey]?.let {
            return if (it.request == request) TransferResult.Success(it)
            else TransferResult.KeyReused
        }

        val (minor, currency) = request.amount
        if (request.idempotencyKey.isBlank() || request.toAccountId.isBlank() || minor <= 0) {
            return TransferResult.InvalidRequest
        }
        val balance = balances[currency] ?: 0L
        if (balance < minor) return TransferResult.InsufficientFunds

        balances[currency] = balance - minor
        val receipt = Receipt(UUID.randomUUID().toString(), request, System.currentTimeMillis())
        receipts[request.idempotencyKey] = receipt
        return TransferResult.Success(receipt)
    }
}