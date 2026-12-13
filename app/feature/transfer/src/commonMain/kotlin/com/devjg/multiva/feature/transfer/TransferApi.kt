package com.devjg.multiva.feature.transfer

import com.devjg.multiva.Receipt
import com.devjg.multiva.TransferRequest
import com.devjg.multiva.base.network.createHttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*

class TransferApi(private val baseUrl: String) {
    private val client = createHttpClient()

    suspend fun transfer(request: TransferRequest): Receipt =
        client.post("$baseUrl/transfers") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
}