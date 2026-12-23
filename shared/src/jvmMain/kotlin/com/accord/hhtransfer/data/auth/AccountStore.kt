package com.accord.hhtransfer.data.auth

import com.accord.hhtransfer.domain.model.UserRole
import java.util.Base64
import java.util.prefs.Preferences

/** An account as kept on this computer: its role and its password's hash. */
class StoredAccount(val role: UserRole, val password: PasswordHash)

/** The name each role's account is stored under: "user" and "developer". */
internal val UserRole.accountName: String get() = name.lowercase()

/** Looks up each role's account. */
fun interface AccountStore {
    fun find(role: UserRole): StoredAccount?
}

/** An [AccountStore] that can also save accounts. */
interface WritableAccountStore : AccountStore {
    fun save(account: StoredAccount)
}

/**
 * The two accounts every installation starts with. Their default passwords are "Accord@User1" and
 * "Accord@Dev1"; replace them on each computer through
 * [com.accord.hhtransfer.domain.usecase.ChangePasswordUseCase].
 */
object BuiltInAccounts : AccountStore {

    /*Close the app, then delete the saved entries on that computer:

- Linux: rm -r ~/.java/.userPrefs/com/accord/hhtransfer/accounts
- Windows: delete the registry key HKEY_CURRENT_USER\Software\JavaSoft\Prefs\com\accord\hhtransfer\accounts
- macOS: the entries are in ~/Library/Preferences/com.apple.java.util.prefs.plist under that node. Remove that node,
    or run a short Java snippet: Preferences.userRoot().node("com/accord/hhtransfer/accounts").removeNode()*/
    private val accounts = mapOf(
        UserRole.User to StoredAccount(
            UserRole.User,
            PasswordHash("V9QC0eANTWI0O3P05iJKdg==".decodeBase64(), "KeMwOIumW3xDOX+Qb6IH8I4Wuf4pqwRXYsY8hoH81nk=".decodeBase64(), 210_000),
        ),
        UserRole.Developer to StoredAccount(
            UserRole.Developer,
            PasswordHash("lVdlpKf0NM8GVx96vJMwww==".decodeBase64(), "9WhhzctvIRII0vsGroz/unxIX62oUUkZKVs3cZtCv7E=".decodeBase64(), 210_000),
        ),
    )

    override fun find(role: UserRole): StoredAccount? = accounts[role]
}

/**
 * Accounts saved in the user's Java preferences. A saved account wins over the same role's in
 * [defaults], so a password set on this computer replaces the built-in one.
 */
class PreferencesAccountStore(
    private val prefs: Preferences? = runCatching { Preferences.userRoot().node(NODE) }.getOrNull(),
    private val defaults: AccountStore = BuiltInAccounts,
) : WritableAccountStore {

    override fun find(role: UserRole): StoredAccount? = saved(role) ?: defaults.find(role)

    override fun save(account: StoredAccount) {
        val node = prefs ?: error("Account storage isn't available on this computer.")
        val username = account.role.accountName
        node.put("$username.$ROLE", account.role.name)
        node.put("$username.$SALT", account.password.salt.encodeBase64())
        node.put("$username.$HASH", account.password.hash.encodeBase64())
        node.putInt("$username.$ITERATIONS", account.password.iterations)
        node.flush()
    }

    private fun saved(role: UserRole): StoredAccount? {
        val node = prefs ?: return null
        val username = role.accountName
        return runCatching {
            // An entry saved for another role under this name is not this role's account.
            if (node.get("$username.$ROLE", null) != role.name) return null
            StoredAccount(
                role,
                PasswordHash(
                    salt = node.get("$username.$SALT", null)!!.decodeBase64(),
                    hash = node.get("$username.$HASH", null)!!.decodeBase64(),
                    iterations = node.getInt("$username.$ITERATIONS", Pbkdf2PasswordHasher.DEFAULT_ITERATIONS),
                ),
            )
        }.getOrNull()
    }

    private companion object {
        const val NODE = "com/accord/hhtransfer/accounts"
        const val ROLE = "role"
        const val SALT = "salt"
        const val HASH = "hash"
        const val ITERATIONS = "iterations"
    }
}

private fun ByteArray.encodeBase64(): String = Base64.getEncoder().encodeToString(this)
private fun String.decodeBase64(): ByteArray = Base64.getDecoder().decode(this)
