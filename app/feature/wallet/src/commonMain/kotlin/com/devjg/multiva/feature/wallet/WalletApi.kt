package com.devjg.multiva.feature.wallet

import com.devjg.multiva.Money
import com.devjg.multiva.Receipt
import com.devjg.multiva.base.network.Session
import com.devjg.multiva.base.network.createHttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get

class WalletApi(private val baseUrl: String, session: Session) {
    private val client = createHttpClient(session)

    suspend fun balances(): List<Money> = client.get("$baseUrl/wallets").body()

    suspend fun history(): List<Receipt> = client.get("$baseUrl/transfers").body()
}