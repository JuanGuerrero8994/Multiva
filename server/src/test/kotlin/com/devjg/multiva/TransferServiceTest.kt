package com.devjg.multiva

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class TransferServiceTest {

    private fun newService(): TransferService {
        val file = File.createTempFile("multiva-test", ".db")
        file.deleteOnExit()
        return TransferService("jdbc:sqlite:${file.absolutePath}")
    }

    private fun request(
        key: String = "k1",
        minor: Long = 10_000,
        currency: Currency = Currency.ARS,
        to: String = "juan"
    ) = TransferRequest(key, to, Money(minor, currency))

    private fun TransferService.balance(currency: Currency) =
        balances().first { it.currency == currency }.minor

    @Test
    fun sameKeyTwiceChargesOnce() {
        val service = newService()
        val first = assertIs<TransferResult.Success>(service.transfer(request()))
        val second = assertIs<TransferResult.Success>(service.transfer(request()))

        assertEquals(first.receipt.id, second.receipt.id)
        assertEquals(15_000_000L - 10_000L, service.balance(Currency.ARS))
        assertEquals(1, service.history().size)
    }

    @Test
    fun insufficientFundsLeavesBalanceUntouched() {
        val service = newService()
        val result = service.transfer(request(minor = 20_000_000))

        assertEquals(TransferResult.InsufficientFunds, result)
        assertEquals(15_000_000L, service.balance(Currency.ARS))
        assertEquals(0, service.history().size)
    }

    @Test
    fun sameKeyWithDifferentDataIsRejected() {
        val service = newService()
        service.transfer(request(minor = 10_000))
        val result = service.transfer(request(minor = 20_000))

        assertEquals(TransferResult.KeyReused, result)
        assertEquals(15_000_000L - 10_000L, service.balance(Currency.ARS))
    }

    @Test
    fun invalidRequestsAreRejected() {
        val service = newService()

        assertEquals(TransferResult.InvalidRequest, service.transfer(request(minor = 0)))
        assertEquals(TransferResult.InvalidRequest, service.transfer(request(minor = -5)))
        assertEquals(TransferResult.InvalidRequest, service.transfer(request(to = " ")))
        assertEquals(TransferResult.InvalidRequest, service.transfer(request(key = "")))
    }

    @Test
    fun currencyWithoutBalanceIsInsufficient() {
        val service = newService()
        val result = service.transfer(request(currency = Currency.EUR))

        assertEquals(TransferResult.InsufficientFunds, result)
    }
}