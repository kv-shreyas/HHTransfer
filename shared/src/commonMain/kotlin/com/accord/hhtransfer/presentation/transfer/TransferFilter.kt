package com.accord.hhtransfer.presentation.transfer

/** Which transfers the Transfers screen lists, by how far they have got. */
enum class TransferFilter {
    All,
    Active,
    Finished,
    ;

    fun accepts(status: TransferStatus): Boolean = when (this) {
        All -> true
        Active -> !status.isFinished
        Finished -> status.isFinished
    }
}
