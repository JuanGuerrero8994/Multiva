package com.devjg.multiva

import java.util.UUID
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

sealed interface TransferResult {
    data class Success(val receipt: Receipt) : TransferResult
    data object InvalidRequest : TransferResult
    data object InsufficientFunds : TransferResult
    data object KeyReused : TransferResult
}

private const val MAX_AMOUNT_MINOR = 10_000_000_000L

private object Balances : Table("balances") {
    val userId = varchar("user_id", 36)
    val currency = enumerationByName<Currency>("currency", 3)
    val minor = long("minor")
    override val primaryKey = PrimaryKey(userId, currency)
}

private object Transfers : Table("transfers") {
    val id = varchar("id", 36)
    val userId = varchar("user_id", 36)
    val recipientId = varchar("recipient_id", 36)
    val key = varchar("idempotency_key", 64)
    val toAccount = varchar("to_account", 100)
    val minor = long("minor")
    val currency = enumerationByName<Currency>("currency", 3)
    val createdAt = long("created_at")
    override val primaryKey = PrimaryKey(id)

    init {
        uniqueIndex(userId, key)
    }
}

class TransferService(url: String = "jdbc:sqlite:multiva.db") {
    private val db = Database.connect(url, driver = "org.sqlite.JDBC")

    init {
        transaction(db) { SchemaUtils.create(Balances, Transfers) }
    }

    /** Saldo de demostración: se acredita una sola vez al crear la cuenta. */
    fun openAccount(owner: String) = transaction(db) {
        if (Balances.selectAll().where { Balances.userId eq owner }.any()) return@transaction
        listOf(Currency.ARS to 100_000_000L, Currency.USD to 50_000L).forEach { (cur, amount) ->
            Balances.insert {
                it[userId] = owner
                it[currency] = cur
                it[minor] = amount
            }
        }
    }

    fun balances(owner: String): List<Money> = transaction(db) {
        Balances.selectAll()
            .where { Balances.userId eq owner }
            .map { Money(it[Balances.minor], it[Balances.currency]) }
    }

    fun history(owner: String): List<HistoryEntry> = transaction(db) {
        Transfers.selectAll()
            .where { (Transfers.userId eq owner) or (Transfers.recipientId eq owner) }
            .orderBy(Transfers.createdAt, SortOrder.DESC)
            .map { row ->
                val sent = row[Transfers.userId] == owner
                HistoryEntry(
                    receipt = row.toReceipt(),
                    direction = if (sent) Direction.SENT else Direction.RECEIVED,
                    otherUserId = if (sent) row[Transfers.recipientId] else row[Transfers.userId]
                )
            }
    }

    /** Debita a [owner] y acredita a [recipientId] en una sola transacción. */
    @Synchronized
    fun transfer(owner: String, recipientId: String, request: TransferRequest): TransferResult =
        transaction(db) {
            val previous = Transfers.selectAll()
                .where { (Transfers.userId eq owner) and (Transfers.key eq request.idempotencyKey) }
                .singleOrNull()?.toReceipt()
            if (previous != null) {
                return@transaction if (previous.request == request) TransferResult.Success(previous)
                else TransferResult.KeyReused
            }

            val (amount, cur) = request.amount
            if (request.idempotencyKey.length !in 1..64 ||
                request.toAccountId.isBlank() || request.toAccountId.length > 100 ||
                amount <= 0 || amount > MAX_AMOUNT_MINOR ||
                recipientId == owner
            ) return@transaction TransferResult.InvalidRequest

            val balance = Balances.selectAll()
                .where { (Balances.userId eq owner) and (Balances.currency eq cur) }
                .singleOrNull()?.get(Balances.minor) ?: 0L
            if (balance < amount) return@transaction TransferResult.InsufficientFunds

            Balances.update({ (Balances.userId eq owner) and (Balances.currency eq cur) }) {
                it[minor] = balance - amount
            }

            val received = Balances.selectAll()
                .where { (Balances.userId eq recipientId) and (Balances.currency eq cur) }
                .singleOrNull()?.get(Balances.minor)
            if (received == null) {
                Balances.insert {
                    it[userId] = recipientId
                    it[currency] = cur
                    it[minor] = amount
                }
            } else {
                Balances.update({ (Balances.userId eq recipientId) and (Balances.currency eq cur) }) {
                    it[minor] = received + amount
                }
            }

            val receipt = Receipt(UUID.randomUUID().toString(), request, System.currentTimeMillis())
            Transfers.insert {
                it[id] = receipt.id
                it[userId] = owner
                it[Transfers.recipientId] = recipientId
                it[key] = request.idempotencyKey
                it[toAccount] = request.toAccountId
                it[minor] = amount
                it[currency] = cur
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

data class HistoryEntry(val receipt: Receipt, val direction: Direction, val otherUserId: String)