package com.devjg.multiva.base.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json

fun createHttpClient() = HttpClient {
    expectSuccess = true
    install(ContentNegotiation) { json() }
}