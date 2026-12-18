package com.devjg.multiva

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.auth.principal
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
    val auth = AuthService()
    val jwt = JwtConfig()

    install(Authentication) {
        jwt("auth") {
            realm = "multiva"
            verifier(jwt.verifier)
            validate { credential ->
                if (credential.payload.subject != null) JWTPrincipal(credential.payload) else null
            }
        }
    }

    routing {
        get("/") { call.respondText(sayHello("Ktor")) }

        post("/auth/register") {
            val credentials = call.receive<Credentials>()
            when (val result = auth.register(credentials.email, credentials.password)) {
                is AuthResult.Success -> {
                    service.openAccount(result.userId)
                    call.respond(HttpStatusCode.Created, AuthToken(jwt.token(result.userId)))
                }
                AuthResult.InvalidInput -> call.respond(HttpStatusCode.BadRequest, "Email o contraseña inválidos")
                AuthResult.EmailTaken -> call.respond(HttpStatusCode.Conflict, "Ese email ya está registrado")
                AuthResult.BadCredentials -> call.respond(HttpStatusCode.BadRequest, "Datos inválidos")
            }
        }

        post("/auth/login") {
            val credentials = call.receive<Credentials>()
            when (val result = auth.login(credentials.email, credentials.password)) {
                is AuthResult.Success -> call.respond(AuthToken(jwt.token(result.userId)))
                else -> call.respond(HttpStatusCode.Unauthorized, "Credenciales inválidas")
            }
        }

        authenticate("auth") {
            get("/me") { call.respondText(call.userId()) }
            get("/wallets") { call.respond(service.balances(call.userId())) }
            get("/transfers") {
                call.respond(
                    service.history(call.userId()).map {
                        Movement(it.receipt, it.direction, auth.accountCodeOf(it.otherUserId) ?: "?")
                    }
                )
            }
            get("/account") { call.respondText(auth.accountCodeOf(call.userId()) ?: "") }
            post("/transfers") {
                val raw = call.receive<TransferRequest>()
                val request = raw.copy(toAccountId = raw.toAccountId.trim().uppercase())
                val recipient = auth.userIdOfCode(request.toAccountId)
                if (recipient == null) {
                    call.respond(HttpStatusCode.NotFound, "Destinatario inexistente")
                    return@post
                }
                when (val result = service.transfer(call.userId(), recipient, request)) {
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
}

private fun ApplicationCall.userId(): String = principal<JWTPrincipal>()!!.payload.subject
