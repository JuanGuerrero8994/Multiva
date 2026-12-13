package com.devjg.multiva

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing

fun main() {
    embeddedServer(Netty, port = 8080, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

fun Application.module() {
    install(ContentNegotiation) { json() }
    val service = TransferService()

    routing {
        get("/") { call.respondText(sayHello("Ktor")) }
        get("/wallets") { call.respond(service.balances()) }
        get("/transfers") { call.respond(service.history()) }
        post("/transfers") {
            when (val result = service.transfer(call.receive<TransferRequest>())) {
                is TransferResult.Success -> call.respond(result.receipt)
                TransferResult.InvalidRequest ->
                    call.respond(HttpStatusCode.BadRequest, "Datos inválidos")
                TransferResult.InsufficientFunds ->
                    call.respond(HttpStatusCode.UnprocessableEntity, "Saldo insuficiente")
                TransferResult.KeyReused ->
                    call.respond(HttpStatusCode.Conflict, "La key ya se usó con otros datos")
            }
        }
    }
}