package com.devjg.multiva.base.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json

/** Sesión en memoria: se pierde al cerrar la app. */
class Session {
    var token: String? = null
}


fun createHttpClient(session: Session? = null) = HttpClient {
    expectSuccess = true
    install(ContentNegotiation) { json() }
    defaultRequest {
        session?.token?.let { header(HttpHeaders.Authorization, "Bearer $it") }
    }
}