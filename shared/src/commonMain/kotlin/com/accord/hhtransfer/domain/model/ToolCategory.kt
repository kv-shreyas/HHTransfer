package com.accord.hhtransfer.domain.model

/** How the Tools page groups its tools, in the order it shows them. */
enum class ToolCategory {
    /** Tools that work on the ticked devices. */
    Device,

    // Hidden for now: the Calculators and Files tools aren't built yet.
    // /** Tools that work on this computer alone. */
    // Calculators,

    // /** Tools for files, before they are sent. */
    // Files,
}
