package com.devjg.multiva

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class TransferServiceTest {

    private val ana = "user-ana"
    private val beto = "user-beto"

    private fun newService(): TransferService {
        val file = File.createTempFile("multiva-test", ".db")
        file.deleteOnExit()
        return TransferService("jdbc:sqlite:${file.absolutePath}").also {
            it.openAccount(ana)
            it.openAccount(beto)
        }
    }

    private fun request(
        key: String = "k1",
        minor: Long = 10_000,
        currency: Currency = Currency.ARS,
        to: String = "juan"
    ) = TransferRequest(key, to, Money(minor, currency))

    private fun TransferService.arsOf(owner: String) =
        balances(owner).first { it.currency == Currency.ARS }.minor

    @Test
    fun sameKeyTwiceChargesOnce() {
        val service = newService()
        val first = assertIs<TransferResult.Success>(service.transfer(ana, request()))
        val second = assertIs<TransferResult.Success>(service.transfer(ana, request()))

        assertEquals(first.receipt.id, second.receipt.id)
        assertEquals(100_000_000L - 10_000L, service.arsOf(ana))
        assertEquals(1, service.history(ana).size)
    }

    @Test
    fun insufficientFundsLeavesBalanceUntouched() {
        val service = newService()
        val result = service.transfer(ana, request(minor = 200_000_000))

        assertEquals(TransferResult.InsufficientFunds, result)
        assertEquals(100_000_000L, service.arsOf(ana))
        assertEquals(0, service.history(ana).size)
    }

    @Test
    fun sameKeyWithDifferentDataIsRejected() {
        val service = newService()
        service.transfer(ana, request(minor = 10_000))
        val result = service.transfer(ana, request(minor = 20_000))

        assertEquals(TransferResult.KeyReused, result)
        assertEquals(100_000_000L - 10_000L, service.arsOf(ana))
    }

    @Test
    fun invalidRequestsAreRejected() {
        val service = newService()

        assertEquals(TransferResult.InvalidRequest, service.transfer(ana, request(minor = 0)))
        assertEquals(TransferResult.InvalidRequest, service.transfer(ana, request(minor = -5)))
        assertEquals(TransferResult.InvalidRequest, service.transfer(ana, request(to = " ")))
        assertEquals(TransferResult.InvalidRequest, service.transfer(ana, request(key = "")))
    }

    @Test
    fun currencyWithoutBalanceIsInsufficient() {
        val service = newService()
        val result = service.transfer(ana, request(currency = Currency.EUR))

        assertEquals(TransferResult.InsufficientFunds, result)
    }

    @Test
    fun usersDoNotSeeEachOthersMoney() {
        val service = newService()
        service.transfer(ana, request())

        assertEquals(100_000_000L, service.arsOf(beto))
        assertEquals(0, service.history(beto).size)
    }

    @Test
    fun sameKeyFromDifferentUsersIsIndependent() {
        val service = newService()
        assertIs<TransferResult.Success>(service.transfer(ana, request(key = "shared")))
        assertIs<TransferResult.Success>(service.transfer(beto, request(key = "shared")))

        assertEquals(100_000_000L - 10_000L, service.arsOf(ana))
        assertEquals(100_000_000L - 10_000L, service.arsOf(beto))
    }
}