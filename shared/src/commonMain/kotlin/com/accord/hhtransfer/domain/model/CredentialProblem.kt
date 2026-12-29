package com.accord.hhtransfer.domain.model

/** Why SmartNav would not accept a password (see [CredentialRules]). */
enum class CredentialProblem { Empty, TooShort, TooLong, NotAllowedCharacters }
