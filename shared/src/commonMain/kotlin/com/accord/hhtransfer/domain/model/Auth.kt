package com.accord.hhtransfer.domain.model

/**
 * Who is using the app. Each role is one account with its own password, and the password typed at
 * sign-in alone decides which one it is. What each role may use is decided by an
 * [com.accord.hhtransfer.domain.auth.AccessPolicy].
 */
enum class UserRole(val label: String) {
    User("User"),
    Developer("Developer"),
}

/** A signed-in account. */
data class Session(val role: UserRole) {
    val isDeveloper: Boolean get() = role == UserRole.Developer
}

/**
 * The parts of the app that not every role may use. Gate a feature with
 * `if (canUse(Feature.X)) ...` and give it to roles in [com.accord.hhtransfer.domain.auth.RoleAccessPolicy].
 */
enum class Feature {
    /** Developer-only tools and diagnostics. */
    DeveloperTools,

    /** The Files screen: browsing a phone's files and moving them to and from this computer. */
    FileExplorer,

    /** Setting another role's password, not only one's own. */
    ManagePasswords,
}
