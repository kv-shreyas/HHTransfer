package com.accord.hhtransfer.domain.model

/**
 * SmartNav V3's rules for a device password, so that every password written here is one the device
 * accepts (its `Constants.SettingsConstants` and the change-password and unlock screens):
 * 6 to 15 characters, each a letter, a digit or one of [SYMBOLS].
 */
object CredentialRules {
    const val MIN_LENGTH = 6
    const val MAX_LENGTH = 15
    const val SYMBOLS = "!@#$%^*_"

    fun isAllowed(c: Char): Boolean = c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c in SYMBOLS

    /**
     * What typing [new] over [old] leaves in the field, as SmartNav's input filter does: a change
     * with a character it does not allow is ignored, and the text stops at [MAX_LENGTH].
     */
    fun acceptInput(old: String, new: String): String = if (new.all(::isAllowed)) new.take(MAX_LENGTH) else old

    /** What is wrong with [value] as a password, or null if the device accepts it. */
    fun problemWith(value: String): CredentialProblem? = when {
        value.isEmpty() -> CredentialProblem.Empty
        !value.all(::isAllowed) -> CredentialProblem.NotAllowedCharacters
        value.length < MIN_LENGTH -> CredentialProblem.TooShort
        value.length > MAX_LENGTH -> CredentialProblem.TooLong
        else -> null
    }

    /**
     * The password SmartNav takes from a password file: its last line, as `readLines().lastOrNull()`
     * reads it. An empty file has none, and SmartNav then accepts no password at all.
     */
    fun savedValue(fileText: String): String? {
        if (fileText.isEmpty()) return null
        val lines = fileText.split("\r\n", "\n", "\r")
        // A line break at the very end does not start another line.
        return (if (fileText.last() == '\n' || fileText.last() == '\r') lines.dropLast(1) else lines).lastOrNull()
    }
}
