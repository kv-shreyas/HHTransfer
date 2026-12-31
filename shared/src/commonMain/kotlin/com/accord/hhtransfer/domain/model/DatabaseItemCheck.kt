package com.accord.hhtransfer.domain.model

/** Of the [staged] items of [kind] (by name), the ones [missing] from the device's database. */
data class DatabaseItemCheck(val kind: DatabaseItemKind, val staged: Int, val missing: List<String>) {
    val passed: Boolean get() = missing.isEmpty()

    companion object {
        /**
         * [staged]'s names against [onDevice]'s, ignoring case and spaces around them, as a push
         * matches them. A blank name, which nothing can be found by, is left out; so is a repeat.
         */
        fun of(kind: DatabaseItemKind, staged: List<String>, onDevice: List<String>): DatabaseItemCheck {
            val there = onDevice.mapTo(HashSet()) { it.key }
            val names = staged.filter { it.isNotBlank() }.distinctBy { it.key }
            return DatabaseItemCheck(kind, names.size, names.filter { it.key !in there })
        }

        private val String.key get() = trim().lowercase()
    }
}
