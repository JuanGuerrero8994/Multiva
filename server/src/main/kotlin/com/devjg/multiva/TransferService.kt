package com.devjg.multiva

import java.util.UUID
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

sealed interface TransferResult {
    data class Success(val receipt: Receipt) : TransferResult
    data object InvalidRequest : TransferResult
    data object InsufficientFunds : TransferResult
    data object KeyReused : TransferResult
}

private object Balances : Table("balances") {
    val currency = enumerationByName<Currency>("currency", 3)
    val minor = long("minor")
    override val primaryKey = PrimaryKey(currency)
}

private object Transfers : Table("transfers") {
    val id = varchar("id", 36)
    val key = varchar("idempotency_key", 64).uniqueIndex()
    val toAccount = varchar("to_account", 100)
    val minor = long("minor")
    val currency = enumerationByName<Currency>("currency", 3)
    val createdAt = long("created_at")
    override val primaryKey = PrimaryKey(id)
}

class TransferService(url: String = "jdbc:sqlite:multiva.db") {
    private val db = Database.connect(url, driver = "org.sqlite.JDBC")

    init {
        transaction(db) {
            SchemaUtils.create(Balances, Transfers)
            if (Balances.selectAll().empty()) {
                seed(Currency.ARS, 15_000_000)
                seed(Currency.USD, 25_050)
            }
        }
    }

    private fun seed(seedCurrency: Currency, amount: Long) {
        Balances.insert {
            it[currency] = seedCurrency
            it[minor] = amount
        }
    }

    fun balances(): List<Money> = transaction(db) {
        Balances.selectAll().map { Money(it[Balances.minor], it[Balances.currency]) }
    }

    fun history(): List<Receipt> = transaction(db) {
        Transfers.selectAll()
            .orderBy(Transfers.createdAt, SortOrder.DESC)
            .map { it.toReceipt() }
    }

    @Synchronized
    fun transfer(request: TransferRequest): TransferResult = transaction(db) {
        val previous = Transfers.selectAll()
            .where { Transfers.key eq request.idempotencyKey }
            .singleOrNull()?.toReceipt()
        if (previous != null) {
            return@transaction if (previous.request == request) TransferResult.Success(previous)
            else TransferResult.KeyReused
        }

        val (amount, currency) = request.amount
        if (request.idempotencyKey.length !in 1..64 ||
            request.toAccountId.isBlank() || request.toAccountId.length > 100 ||
            amount <= 0
        ) return@transaction TransferResult.InvalidRequest

        val balance = Balances.selectAll()
            .where { Balances.currency eq currency }
            .singleOrNull()?.get(Balances.minor) ?: 0L
        if (balance < amount) return@transaction TransferResult.InsufficientFunds

        Balances.update({ Balances.currency eq currency }) { it[minor] = balance - amount }

        val receipt = Receipt(UUID.randomUUID().toString(), request, System.currentTimeMillis())
        Transfers.insert {
            it[id] = receipt.id
            it[key] = request.idempotencyKey
            it[toAccount] = request.toAccountId
            it[minor] = amount
            it[Transfers.currency] = currency
            it[createdAt] = receipt.createdAtEpochMs
        }
        TransferResult.Success(receipt)
    }

    private fun ResultRow.toReceipt() = Receipt(
        id = this[Transfers.id],
        request = TransferRequest(
            this[Transfers.key],
            this[Transfers.toAccount],
            Money(this[Transfers.minor], this[Transfers.currency])
        ),
        createdAtEpochMs = this[Transfers.createdAt]
    )
}