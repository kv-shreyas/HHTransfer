package com.accord.hhtransfer.domain.auth

import com.accord.hhtransfer.domain.model.Feature
import com.accord.hhtransfer.domain.model.UserRole

/** Decides which [Feature]s a [UserRole] may use. */
fun interface AccessPolicy {
    fun allows(role: UserRole, feature: Feature): Boolean
}

/**
 * The app's rules, as one table: each role and the features it may use. To change who can use what,
 * change this table; the screens only ask [allows].
 */
class RoleAccessPolicy(
    private val grants: Map<UserRole, Set<Feature>> = DEFAULT_GRANTS,
) : AccessPolicy {

    override fun allows(role: UserRole, feature: Feature): Boolean = feature in grants[role].orEmpty()

    companion object {
        val DEFAULT_GRANTS: Map<UserRole, Set<Feature>> = mapOf(
            UserRole.User to emptySet(),
            UserRole.Developer to Feature.entries.toSet(),
        )
    }
}
