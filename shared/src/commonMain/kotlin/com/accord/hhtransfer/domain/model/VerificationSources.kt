package com.accord.hhtransfer.domain.model

/** Where Verification finds the staged files: the staging folder (maps, passwords) and the work directory (the database). */
data class VerificationSources(val workspacePath: String, val workDirectory: String)
