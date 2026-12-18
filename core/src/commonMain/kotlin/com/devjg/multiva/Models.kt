package com.devjg.multiva

import kotlinx.serialization.Serializable


@Serializable
enum class Direction { SENT, RECEIVED }

@Serializable
data class Movement(val receipt: Receipt, val direction: Direction, val counterpart: String)

@Serializable
enum class Currency { ARS, USD, EUR, BRL }

@Serializable
data class Money(val minor: Long, val currency: Currency) {
    fun format(): String {
        val sign = if (minor < 0) "-" else ""
        val value = if (minor < 0) -minor else minor
        val cents = (value % 100).toString().padStart(2, '0')
        return "$currency $sign${value / 100},$cents"
    }
}

@Serializable
data class TransferRequest(
    val idempotencyKey: String,
    val toAccountId: String,
    val amount: Money
)

@Serializable
data class Receipt(
    val id: String,
    val request: TransferRequest,
    val createdAtEpochMs: Long
)

@Serializable
data class Credentials(val email: String, val password: String)

@Serializable
data class AuthToken(val token: String)