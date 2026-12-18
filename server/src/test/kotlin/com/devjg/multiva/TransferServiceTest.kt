package com.devjg.multiva

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class TransferServiceTest {

    private val ana = "user-ana"
    private val beto = "user-beto"
    private val carla = "user-carla" // sin cuenta abierta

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
        to: String = "MVBETO"
    ) = TransferRequest(key, to, Money(minor, currency))

    private fun TransferService.arsOf(owner: String) =
        balances(owner).firstOrNull { it.currency == Currency.ARS }?.minor ?: 0L

    @Test
    fun transferMovesMoneyFromSenderToRecipient() {
        val service = newService()
        assertIs<TransferResult.Success>(service.transfer(ana, beto, request()))

        assertEquals(100_000_000L - 10_000L, service.arsOf(ana))
        assertEquals(100_000_000L + 10_000L, service.arsOf(beto))
    }

    @Test
    fun recipientWithoutBalanceInThatCurrencyGetsOne() {
        val service = newService()
        assertIs<TransferResult.Success>(service.transfer(ana, carla, request()))

        assertEquals(10_000L, service.arsOf(carla))
    }

    @Test
    fun sameKeyTwiceMovesMoneyOnce() {
        val service = newService()
        val first = assertIs<TransferResult.Success>(service.transfer(ana, beto, request()))
        val second = assertIs<TransferResult.Success>(service.transfer(ana, beto, request()))

        assertEquals(first.receipt.id, second.receipt.id)
        assertEquals(100_000_000L - 10_000L, service.arsOf(ana))
        assertEquals(100_000_000L + 10_000L, service.arsOf(beto))
        assertEquals(1, service.history(ana).size)
    }

    @Test
    fun insufficientFundsChangesNothing() {
        val service = newService()
        val result = service.transfer(ana, beto, request(minor = 200_000_000))

        assertEquals(TransferResult.InsufficientFunds, result)
        assertEquals(100_000_000L, service.arsOf(ana))
        assertEquals(100_000_000L, service.arsOf(beto))
        assertEquals(0, service.history(ana).size)
    }

    @Test
    fun sameKeyWithDifferentDataIsRejected() {
        val service = newService()
        service.transfer(ana, beto, request(minor = 10_000))
        val result = service.transfer(ana, beto, request(minor = 20_000))

        assertEquals(TransferResult.KeyReused, result)
        assertEquals(100_000_000L - 10_000L, service.arsOf(ana))
    }

    @Test
    fun invalidRequestsAreRejected() {
        val service = newService()

        assertEquals(TransferResult.InvalidRequest, service.transfer(ana, beto, request(minor = 0)))
        assertEquals(TransferResult.InvalidRequest, service.transfer(ana, beto, request(minor = -5)))
        assertEquals(TransferResult.InvalidRequest, service.transfer(ana, beto, request(to = " ")))
        assertEquals(TransferResult.InvalidRequest, service.transfer(ana, beto, request(key = "")))
        assertEquals(
            TransferResult.InvalidRequest,
            service.transfer(ana, beto, request(minor = 10_000_000_001L))
        )
    }

    @Test
    fun cannotTransferToYourself() {
        val service = newService()

        assertEquals(TransferResult.InvalidRequest, service.transfer(ana, ana, request()))
        assertEquals(100_000_000L, service.arsOf(ana))
    }

    @Test
    fun currencyWithoutBalanceIsInsufficient() {
        val service = newService()
        val result = service.transfer(ana, beto, request(currency = Currency.EUR))

        assertEquals(TransferResult.InsufficientFunds, result)
    }

    @Test
    fun sameKeyFromDifferentUsersIsIndependent() {
        val service = newService()
        assertIs<TransferResult.Success>(service.transfer(ana, beto, request(key = "shared")))
        assertIs<TransferResult.Success>(service.transfer(beto, ana, request(key = "shared")))
    }

    @Test
    fun recipientSeesTheIncomingTransfer() {
        val service = newService()
        service.transfer(ana, beto, request())

        val entry = service.history(beto).single()
        assertEquals(Direction.RECEIVED, entry.direction)
        assertEquals(ana, entry.otherUserId)
        assertEquals(Direction.SENT, service.history(ana).single().direction)
    }
}