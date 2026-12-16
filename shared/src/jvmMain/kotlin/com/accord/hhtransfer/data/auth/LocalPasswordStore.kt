package com.accord.hhtransfer.data.auth

import com.accord.hhtransfer.domain.model.UserRole
import com.accord.hhtransfer.domain.repository.PasswordVerifier
import com.accord.hhtransfer.domain.repository.PasswordWriter

/** Role passwords kept in [store] as hashes made by [hasher]. Holds no rules: those are the domain's. */
class LocalPasswordStore(
    private val store: WritableAccountStore,
    private val hasher: PasswordHasher,
) : PasswordVerifier, PasswordWriter {

    override fun matches(role: UserRole, password: String): Boolean = hasher.verify(password, store.find(role)?.password)

    override fun write(role: UserRole, password: String) = store.save(StoredAccount(role, hasher.hash(password)))
}
