package com.accord.hhtransfer.client.domain.model.bist

/** One check's [outcome], with what it read where that helps ([detail]: the GNSS error code, the battery's health, a size). */
data class BistResult(val check: BistCheck, val outcome: BistOutcome, val detail: String? = null)
