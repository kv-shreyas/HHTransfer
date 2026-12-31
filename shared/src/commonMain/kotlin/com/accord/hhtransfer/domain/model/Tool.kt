package com.accord.hhtransfer.domain.model

/** A tool on the Tools page, with the group it shows in. The order is the page's order. */
enum class Tool(val category: ToolCategory) {
    Bist(ToolCategory.Device),
    Verification(ToolCategory.Device),

    Screenshot(ToolCategory.Device),
    ScreenMirror(ToolCategory.Device),
    BatteryReport(ToolCategory.Device),
    AntennaInfo(ToolCategory.Device),
    Others(ToolCategory.Device),
    Logs(ToolCategory.Device),

    // Hidden for now, with their groups: the Calculators and Files tools aren't built yet.
    // CoordinateConverter(ToolCategory.Calculators),
    // DistanceBearing(ToolCategory.Calculators),
    // Calculator(ToolCategory.Calculators),
    // Area(ToolCategory.Calculators),
    // GridZoneFinder(ToolCategory.Calculators),
    // TimeUtc(ToolCategory.Calculators),
    // FileChecksum(ToolCategory.Files),
    ;

    companion object {
        /** Pinned until someone changes the pins. */
        val DEFAULT_PINNED: Set<Tool> = setOf(Logs)
    }
}
