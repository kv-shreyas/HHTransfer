package com.accord.hhtransfer.data.navigation

/**
 * SmartNav's database as Room creates it (AppDatabase, version 3), copied from SmartNav's generated
 * AppDatabase_Impl. Room checks [IDENTITY_HASH] when it opens the file, so these must stay exactly as
 * they are; a new SmartNav database version needs a new copy here, and its hash in [SUPPORTED].
 */
internal object RoomSchema {
    const val VERSION = 3
    const val IDENTITY_HASH = "81a05cf5203d69275e351c956280dd9b"

    /**
     * The versions HHTransfer reads and edits, with their identity hashes. Version 2 has every table
     * HHTransfer touches; 3 only adds SmartNav's Note table, and SmartNav moves a version 2 database
     * to 3 itself when it opens it.
     */
    val SUPPORTED: Map<Int, String> = mapOf(
        2 to "fab77aa1337fcc77bed1fae42e74899e",
        VERSION to IDENTITY_HASH,
    )

    val STATEMENTS = listOf(
        """CREATE TABLE `Note` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `date` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`id`))""",
        """CREATE TABLE `Route` (`Id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `Name` TEXT, `Distance` REAL NOT NULL, `Note` TEXT, `TimeStamp` INTEGER NOT NULL, `IsOnMap` INTEGER NOT NULL)""",
        """CREATE TABLE `RouteWaypointMapping` (`RouteId` INTEGER NOT NULL, `WaypointId` INTEGER NOT NULL, `WaypointOrder` INTEGER NOT NULL, PRIMARY KEY(`RouteId`, `WaypointId`), FOREIGN KEY(`RouteId`) REFERENCES `Route`(`Id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`WaypointId`) REFERENCES `Waypoint`(`Id`) ON UPDATE NO ACTION ON DELETE CASCADE )""",
        """CREATE TABLE `Type18Message` (
            `textId` INTEGER NOT NULL,
            `content` TEXT NOT NULL,
            `receivedAt` INTEGER NOT NULL,
            `svid` INTEGER NOT NULL,
            `receivedBlocks` INTEGER NOT NULL,
            `totalBlocks` INTEGER NOT NULL,
            PRIMARY KEY(`textId`)
        )""",
        """CREATE TABLE `UserDefinedIGRSZone` (`Id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `Name` TEXT NOT NULL, `LatitudeOrigin` REAL NOT NULL, `CentralMeridian` REAL NOT NULL, `StandardParallel1` REAL NOT NULL, `StandardParallel2` REAL NOT NULL, `FalseEasting` REAL NOT NULL, `FalseNorthing` REAL NOT NULL, `ScalingFactor` REAL NOT NULL, `LatitudeBoundBoxMin` REAL NOT NULL, `LongitudeBoundBoxMin` REAL NOT NULL, `LatitudeBoundBoxMax` REAL NOT NULL, `LongitudeBoundBoxMax` REAL NOT NULL)""",
        """CREATE TABLE `UserDefinedZone` (`Id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `Name` TEXT NOT NULL, `LatitudeOrigin` REAL NOT NULL, `CentralMeridian` REAL NOT NULL, `StandardParallel1` REAL NOT NULL, `StandardParallel2` REAL NOT NULL, `FalseEasting` REAL NOT NULL, `FalseNorthing` REAL NOT NULL, `ScalingFactor` REAL NOT NULL, `IsSelected` INTEGER NOT NULL)""",
        """CREATE TABLE `Waypoint` (`Id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `Name` TEXT, `Latitude` REAL NOT NULL, `Longitude` REAL NOT NULL, `Altitude` REAL NOT NULL, `Category` INTEGER NOT NULL, `SubCategory` TEXT, `Note` TEXT, `TimeStamp` INTEGER NOT NULL, `IsOnMap` INTEGER NOT NULL)""",
        """CREATE TABLE android_metadata (locale TEXT)""",
        """CREATE TABLE room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)""",
        """CREATE INDEX `idx_category_name_id` ON `Waypoint` (`Category`, `Name`, `Id`)""",
        """CREATE INDEX `idx_category_search` ON `Waypoint` (`Category`)""",
        """CREATE INDEX `idx_location` ON `Waypoint` (`Latitude`, `Longitude`)""",
        """CREATE INDEX `idx_name_id` ON `Waypoint` (`Name`, `Id`)""",
        """CREATE INDEX `idx_name_patterns` ON `Waypoint` (`Name`)""",
        """CREATE INDEX `idx_name_search` ON `Waypoint` (`Name`)""",
        """CREATE INDEX `idx_search_main` ON `Waypoint` (`Name`, `Category`, `SubCategory`)""",
        """CREATE INDEX `idx_subcategory_name_id` ON `Waypoint` (`SubCategory`, `Name`, `Id`)""",
        """CREATE INDEX `idx_subcategory_search` ON `Waypoint` (`SubCategory`)""",
        """CREATE INDEX `idx_timestamp_id` ON `Waypoint` (`TimeStamp`, `Id`)""",
        """CREATE INDEX `idx_waypoint_id` ON `Waypoint` (`Id`)""",
        """CREATE INDEX `index_RouteWaypointMapping_RouteId` ON `RouteWaypointMapping` (`RouteId`)""",
        """CREATE INDEX `index_RouteWaypointMapping_WaypointId` ON `RouteWaypointMapping` (`WaypointId`)""",
    )
}
