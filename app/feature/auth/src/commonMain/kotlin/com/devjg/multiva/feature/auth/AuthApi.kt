package com.devjg.multiva.feature.auth

import com.devjg.multiva.AuthToken
import com.devjg.multiva.Credentials
import com.devjg.multiva.base.network.createHttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.coroutines.cancellation.CancellationException

sealed interface AuthOutcome {
    data class Success(val token: String) : AuthOutcome
    data class Failure(val message: String) : AuthOutcome
}

class AuthApi(private val baseUrl: String) {
    private val client = createHttpClient()

    suspend fun login(email: String, password: String) = call("/auth/login", email, password)

    suspend fun register(email: String, password: String) = call("/auth/register", email, password)

    private suspend fun call(path: String, email: String, password: String): AuthOutcome = try {
        val response: AuthToken = client.post("$baseUrl$path") {
            contentType(ContentType.Application.Json)
            setBody(Credentials(email, password))
        }.body()
        AuthOutcome.Success(response.token)
    } catch (e: CancellationException) {
        throw e
    } catch (e: ClientRequestException) {
        AuthOutcome.Failure(e.response.bodyAsText())
    } catch (e: Exception) {
        AuthOutcome.Failure("No se pudo conectar con el servidor")
    }
}
