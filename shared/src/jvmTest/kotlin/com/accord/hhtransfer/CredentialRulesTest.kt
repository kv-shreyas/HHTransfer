package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.CredentialProblem
import com.accord.hhtransfer.domain.model.CredentialRules
import com.accord.hhtransfer.domain.model.SmartNavCredential
import com.accord.hhtransfer.domain.usecase.ValidateCredentialsUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The same rules SmartNav V3 applies to its passwords. */
class CredentialRulesTest {
    @Test
    fun `the SmartNav defaults are all accepted`() {
        SmartNavCredential.entries.forEach { assertNull(CredentialRules.problemWith(it.defaultValue), it.name) }
    }

    @Test
    fun `six to fifteen letters, digits or the allowed symbols`() {
        assertNull(CredentialRules.problemWith("Ab1!@#$%^*_"))
        assertNull(CredentialRules.problemWith("a".repeat(15)))
        assertEquals(CredentialProblem.Empty, CredentialRules.problemWith(""))
        assertEquals(CredentialProblem.TooShort, CredentialRules.problemWith("abc12"))
        assertEquals(CredentialProblem.TooLong, CredentialRules.problemWith("a".repeat(16)))
        listOf("abc 123", "abc-123", "abc&123", "abc.123", "pässwort", "abc\n123").forEach {
            assertEquals(CredentialProblem.NotAllowedCharacters, CredentialRules.problemWith(it), it)
        }
    }

    @Test
    fun `typing a character SmartNav does not allow is ignored, and input stops at fifteen`() {
        assertEquals("abc", CredentialRules.acceptInput("abc", "abc-"))
        assertEquals("abc1", CredentialRules.acceptInput("abc", "abc1"))
        assertEquals("a".repeat(15), CredentialRules.acceptInput("", "a".repeat(20)))
        assertEquals("", CredentialRules.acceptInput("abc", ""))
    }

    @Test
    fun `the device takes the last line of its password file, and none from an empty one`() {
        assertEquals("kmm@123", CredentialRules.savedValue("kmm@123"))
        assertEquals("kmm@123", CredentialRules.savedValue("kmm@123\n"))
        assertEquals("kmm@123", CredentialRules.savedValue("kmm@123\r\n"))
        assertEquals("new_pin1", CredentialRules.savedValue("old_pin1\nnew_pin1\n"))
        assertEquals("", CredentialRules.savedValue("pin\n\n"))
        assertNull(CredentialRules.savedValue(""))
    }

    @Test
    fun `only the passwords asked about are checked`() {
        val values = SmartNavCredential.entries.associateWith { it.defaultValue } + (SmartNavCredential.Kmm to "x")
        val validate = ValidateCredentialsUseCase()
        assertEquals(mapOf(SmartNavCredential.Kmm to CredentialProblem.TooShort), validate(values))
        assertTrue(validate(values, listOf(SmartNavCredential.Password)).isEmpty())
    }
}
