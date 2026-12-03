package com.example.mustika.data

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import com.example.mustika.data.db.MustikaDatabase
import java.time.LocalDateTime

sealed interface LoginResult {
    data class Success(val user: User) : LoginResult
    data object InvalidCredentials : LoginResult
    data object Inactive : LoginResult
    data class Locked(val until: LocalDateTime) : LoginResult
}

/** Staff accounts. Only the Admin role may change them; the screens enforce that, this class enforces the data rules. */
class UserRepository(private val database: MustikaDatabase) {

    fun authenticate(email: String, password: String, now: LocalDateTime = LocalDateTime.now()): LoginResult {
        val db = database.writableDatabase
        val row = db.rawQuery(
            "SELECT id, password_hash, is_active, failed_attempts, locked_until FROM users WHERE email = ?",
            arrayOf(email.trim()),
        ).use { c ->
            if (!c.moveToFirst()) {
                null
            } else {
                LoginRow(
                    id = c.getLong(0),
                    passwordHash = c.getString(1),
                    isActive = c.getInt(2) == 1,
                    failedAttempts = c.getInt(3),
                    lockedUntil = c.getStringOrNull(4)?.let(LocalDateTime::parse),
                )
            }
        }

        // Hash anyway so an unknown email takes as long as a wrong password.
        if (row == null) {
            PasswordHasher.verify(password, UNKNOWN_USER_HASH)
            return LoginResult.InvalidCredentials
        }

        if (row.lockedUntil != null && row.lockedUntil.isAfter(now)) return LoginResult.Locked(row.lockedUntil)

        if (!PasswordHasher.verify(password, row.passwordHash)) {
            val attempts = row.failedAttempts + 1
            db.update("users", ContentValues().apply {
                if (attempts >= MAX_FAILED_ATTEMPTS) {
                    put("failed_attempts", 0)
                    put("locked_until", now.plusMinutes(LOCK_MINUTES).toString())
                } else {
                    put("failed_attempts", attempts)
                }
            }, "id = ?", arrayOf(row.id.toString()))

            return if (attempts >= MAX_FAILED_ATTEMPTS) LoginResult.Locked(now.plusMinutes(LOCK_MINUTES)) else LoginResult.InvalidCredentials
        }

        if (!row.isActive) return LoginResult.Inactive

        db.update("users", ContentValues().apply {
            put("failed_attempts", 0)
            putNull("locked_until")
            put("last_login_at", now.toString())
        }, "id = ?", arrayOf(row.id.toString()))

        return LoginResult.Success(find(row.id)!!)
    }

    fun all(): List<User> = database.readableDatabase
        .rawQuery("SELECT $COLUMNS FROM users ORDER BY role, name", null)
        .use { c -> buildList { while (c.moveToNext()) add(c.toUser()) } }

    fun find(id: Long): User? = database.readableDatabase
        .rawQuery("SELECT $COLUMNS FROM users WHERE id = ?", arrayOf(id.toString()))
        .use { c -> if (c.moveToFirst()) c.toUser() else null }

    /** @return an error message for the form, or null when saved */
    fun create(name: String, email: String, role: Role, password: String): String? {
        validate(name, email, password, passwordRequired = true)?.let { return it }

        return try {
            database.writableDatabase.insertOrThrow("users", null, ContentValues().apply {
                put("name", name.trim())
                put("email", email.trim().lowercase())
                put("password_hash", PasswordHasher.hash(password))
                put("role", role.value)
                put("created_at", LocalDateTime.now().toString())
            })
            null
        } catch (_: SQLiteConstraintException) {
            "Email ini sudah dipakai akun lain."
        }
    }

    /**
     * @param newPassword leave blank to keep the current password
     * @param actingUserId the admin making the change, who may not lock themselves out
     * @return an error message for the form, or null when saved
     */
    fun update(id: Long, name: String, email: String, role: Role, isActive: Boolean, newPassword: String, actingUserId: Long): String? {
        validate(name, email, newPassword, passwordRequired = false)?.let { return it }

        if (id == actingUserId && (role != Role.ADMIN || !isActive)) {
            return "Anda tidak bisa mengubah peran atau menonaktifkan akun Anda sendiri."
        }

        return try {
            database.writableDatabase.update("users", ContentValues().apply {
                put("name", name.trim())
                put("email", email.trim().lowercase())
                put("role", role.value)
                put("is_active", if (isActive) 1 else 0)
                if (newPassword.isNotEmpty()) {
                    put("password_hash", PasswordHasher.hash(newPassword))
                    put("failed_attempts", 0)
                    putNull("locked_until")
                }
            }, "id = ?", arrayOf(id.toString()))
            null
        } catch (_: SQLiteConstraintException) {
            "Email ini sudah dipakai akun lain."
        }
    }

    /** @return an error message, or null when deleted */
    fun delete(id: Long, actingUserId: Long): String? {
        if (id == actingUserId) return "Anda tidak bisa menghapus akun Anda sendiri."
        database.writableDatabase.delete("users", "id = ?", arrayOf(id.toString()))
        return null
    }

    private fun validate(name: String, email: String, password: String, passwordRequired: Boolean): String? = when {
        name.isBlank() -> "Nama wajib diisi."
        !EMAIL.matches(email.trim()) -> "Format email tidak valid."
        passwordRequired && password.isEmpty() -> "Password wajib diisi."
        password.isNotEmpty() && password.length < MIN_PASSWORD_LENGTH -> "Password minimal $MIN_PASSWORD_LENGTH karakter."
        else -> null
    }

    private fun Cursor.toUser() = User(
        id = getLong(0),
        name = getString(1),
        email = getString(2),
        role = Role.from(getString(3)),
        isActive = getInt(4) == 1,
        lastLoginAt = getStringOrNull(5)?.let(LocalDateTime::parse),
    )

    private class LoginRow(
        val id: Long,
        val passwordHash: String,
        val isActive: Boolean,
        val failedAttempts: Int,
        val lockedUntil: LocalDateTime?,
    )

    companion object {
        const val MAX_FAILED_ATTEMPTS = 5
        const val LOCK_MINUTES = 15L
        const val MIN_PASSWORD_LENGTH = 8

        private const val COLUMNS = "id, name, email, role, is_active, last_login_at"
        private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
        private val UNKNOWN_USER_HASH = PasswordHasher.hash("unknown-user")
    }
}

internal fun Cursor.getStringOrNull(index: Int): String? = if (isNull(index)) null else getString(index)
