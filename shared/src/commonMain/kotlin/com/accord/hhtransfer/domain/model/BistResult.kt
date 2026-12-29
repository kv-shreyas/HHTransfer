package com.accord.hhtransfer.domain.model

/** One check's [outcome], with what the device read where that helps ([detail]: the GNSS error code, the battery's health, a size). */
data class BistResult(val check: BistCheck, val outcome: BistOutcome, val detail: String? = null)
