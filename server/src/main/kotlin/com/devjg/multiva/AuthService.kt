package com.devjg.multiva

import at.favre.lib.crypto.bcrypt.BCrypt
import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import java.security.SecureRandom
import java.util.Base64
import java.util.Date
import java.util.UUID
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

sealed interface AuthResult {
    data class Success(val userId: String) : AuthResult
    data object InvalidInput : AuthResult
    data object EmailTaken : AuthResult
    data object BadCredentials : AuthResult
}

private object Users : Table("users") {
    val id = varchar("id", 36)
    val email = varchar("email", 254).uniqueIndex()
    val passwordHash = varchar("password_hash", 100)
    val accountCode = varchar("account_code", 12).uniqueIndex()
    override val primaryKey = PrimaryKey(id)
}

class AuthService(url: String = "jdbc:sqlite:multiva.db") {
    private val db = Database.connect(url, driver = "org.sqlite.JDBC")
    private val dummyHash = BCrypt.withDefaults().hashToString(12, "not-a-real-password".toCharArray())
    private val random = SecureRandom()

    init {
        transaction(db) { SchemaUtils.create(Users) }
    }

    @Synchronized
    fun register(rawEmail: String, password: String): AuthResult {
        val email = rawEmail.trim().lowercase()
        if (!isValidEmail(email) || password.length !in 8..72) return AuthResult.InvalidInput

        return transaction(db) {
            if (Users.selectAll().where { Users.email eq email }.any()) {
                return@transaction AuthResult.EmailTaken
            }
            var code = newAccountCode()
            while (Users.selectAll().where { Users.accountCode eq code }.any()) {
                code = newAccountCode()
            }
            val id = UUID.randomUUID().toString()
            Users.insert {
                it[Users.id] = id
                it[Users.email] = email
                it[passwordHash] = BCrypt.withDefaults().hashToString(12, password.toCharArray())
                it[accountCode] = code
            }
            AuthResult.Success(id)
        }
    }

    fun login(rawEmail: String, password: String): AuthResult {
        val email = rawEmail.trim().lowercase()
        val user = transaction(db) {
            Users.selectAll().where { Users.email eq email }.singleOrNull()
        }
        val hash = user?.get(Users.passwordHash) ?: dummyHash
        val ok = BCrypt.verifyer().verify(password.toCharArray(), hash).verified
        return if (user != null && ok) AuthResult.Success(user[Users.id]) else AuthResult.BadCredentials
    }

    fun accountCodeOf(userId: String): String? = transaction(db) {
        Users.selectAll().where { Users.id eq userId }.singleOrNull()?.get(Users.accountCode)
    }

    fun userIdOfCode(code: String): String? = transaction(db) {
        Users.selectAll().where { Users.accountCode eq code }.singleOrNull()?.get(Users.id)
    }

    /** Sin 0, O, 1, I ni L, para que nadie confunda letras con números al dictar un código. */
    private fun newAccountCode(): String {
        val alphabet = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
        return "MV" + (1..8).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
    }

    private fun isValidEmail(email: String) =
        email.length <= 254 && email.count { it == '@' } == 1 &&
                email.substringBefore('@').isNotEmpty() && '.' in email.substringAfter('@')
}

class JwtConfig(secret: String = defaultSecret()) {
    private val algorithm = Algorithm.HMAC256(secret)
    val verifier = JWT.require(algorithm).withIssuer(ISSUER).withAudience(AUDIENCE).build()

    fun token(userId: String): String = JWT.create()
        .withIssuer(ISSUER)
        .withAudience(AUDIENCE)
        .withSubject(userId)
        .withExpiresAt(Date(System.currentTimeMillis() + 24 * 60 * 60 * 1000))
        .sign(algorithm)

    companion object {
        const val ISSUER = "multiva"
        const val AUDIENCE = "multiva-app"

        private fun defaultSecret(): String =
            System.getenv("MULTIVA_JWT_SECRET")
                ?: Base64.getEncoder().encodeToString(ByteArray(32).also { SecureRandom().nextBytes(it) })
    }
}