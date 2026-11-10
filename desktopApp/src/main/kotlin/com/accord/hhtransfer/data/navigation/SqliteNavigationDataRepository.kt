package com.accord.hhtransfer.data.navigation

import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.MergeSummary
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.NavigationData
import com.accord.hhtransfer.domain.model.NavigationRules
import com.accord.hhtransfer.domain.model.RouteStop
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.domain.repository.NavigationDataRepository
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.sqlite.SQLiteConfig

/**
 * SmartNav's Room database, edited with plain SQL. Only rows are changed: the tables, Room's
 * version (PRAGMA user_version) and its schema fingerprint (room_master_table) stay as SmartNav
 * made them, and a file from any other SmartNav version is refused rather than touched.
 *
 * The workspace copy is kept in rollback-journal mode, as SmartNav keeps its own, so no -wal
 * file can hold changes the main file doesn't.
 */
class SqliteNavigationDataRepository(
    private val now: () -> Long = System::currentTimeMillis,
) : NavigationDataRepository {

    override suspend fun load(dbPath: String): Result<NavigationData> = io { open(dbPath) { db -> db.readData() } }

    private fun Connection.readData(): NavigationData {
        val waypoints = query("SELECT Id, Name, Latitude, Longitude, Altitude, Category, SubCategory, Note, TimeStamp, IsOnMap FROM Waypoint ORDER BY Name COLLATE NOCASE, Id") {
            Waypoint(
                id = getLong(1), name = getString(2).orEmpty(), latitude = getDouble(3), longitude = getDouble(4), altitude = getDouble(5),
                category = WaypointCategory.of(getInt(6)), subCategory = getString(7), note = getString(8), timeStamp = getLong(9), isOnMap = getInt(10) != 0,
            )
        }
        val stops = query("SELECT RouteId, WaypointId FROM RouteWaypointMapping ORDER BY RouteId, WaypointOrder") { getLong(1) to getLong(2) }
            .groupBy({ it.first }, { it.second })
        val routes = query("SELECT Id, Name, Distance, Note, TimeStamp, IsOnMap FROM Route ORDER BY Name COLLATE NOCASE, Id") {
            NavRoute(
                id = getLong(1), name = getString(2).orEmpty(), waypointIds = stops[getLong(1)].orEmpty(), distanceMeters = getDouble(3),
                note = getString(4), timeStamp = getLong(5), isOnMap = getInt(6) != 0,
            )
        }
        return NavigationData(waypoints, routes)
    }

    override suspend fun mergeInto(sourcePath: String, targetPath: String, waypointIds: Collection<Long>, routeIds: Collection<Long>): Result<MergeSummary> = io {
        val source = open(sourcePath) { it.readData() }
        val routes = source.routes.filter { it.id in routeIds }
        // A route needs its waypoints on the phone too.
        val wanted = waypointIds.toSet() + routes.flatMap { it.waypointIds }
        edit(targetPath) { db ->
            var summary = MergeSummary()
            val targetIds = mutableMapOf<Long, Long>()
            for (waypoint in source.waypoints.filter { it.id in wanted }) {
                val match = db.query("SELECT Id FROM Waypoint WHERE LOWER(Name) = LOWER(?) ORDER BY Id LIMIT 1", waypoint.name) { getLong(1) }.firstOrNull()
                val values = arrayOf<Any?>(
                    waypoint.name, waypoint.latitude, waypoint.longitude, waypoint.altitude, waypoint.category.id, waypoint.subCategory, waypoint.note, waypoint.timeStamp, waypoint.isOnMap,
                )
                targetIds[waypoint.id] = if (match != null) {
                    db.update("UPDATE Waypoint SET Name = ?, Latitude = ?, Longitude = ?, Altitude = ?, Category = ?, SubCategory = ?, Note = ?, TimeStamp = ?, IsOnMap = ? WHERE Id = ?", *values, match)
                    summary = summary.copy(waypointsUpdated = summary.waypointsUpdated + 1)
                    match
                } else {
                    summary = summary.copy(waypointsAdded = summary.waypointsAdded + 1)
                    db.insert("INSERT INTO Waypoint (Name, Latitude, Longitude, Altitude, Category, SubCategory, Note, TimeStamp, IsOnMap) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)", *values)
                }
            }
            for (route in routes) {
                val ids = route.waypointIds.map { targetIds.getValue(it) }
                val distance = NavigationRules.routeDistance(db.pointsOf(ids))
                val match = db.query("SELECT Id FROM Route WHERE LOWER(Name) = LOWER(?) ORDER BY Id LIMIT 1", route.name) { getLong(1) }.firstOrNull()
                val id = if (match != null) {
                    db.update("UPDATE Route SET Name = ?, Distance = ?, Note = ?, TimeStamp = ?, IsOnMap = ? WHERE Id = ?", route.name, distance, route.note, route.timeStamp, route.isOnMap, match)
                    db.update("DELETE FROM RouteWaypointMapping WHERE RouteId = ?", match)
                    summary = summary.copy(routesUpdated = summary.routesUpdated + 1)
                    match
                } else {
                    summary = summary.copy(routesAdded = summary.routesAdded + 1)
                    db.insert("INSERT INTO Route (Name, Distance, Note, TimeStamp, IsOnMap) VALUES (?, ?, ?, ?, ?)", route.name, distance, route.note, route.timeStamp, route.isOnMap)
                }
                ids.forEachIndexed { order, waypointId ->
                    db.update("INSERT INTO RouteWaypointMapping (RouteId, WaypointId, WaypointOrder) VALUES (?, ?, ?)", id, waypointId, order)
                }
            }
            // The phone's own routes through a moved waypoint are re-measured.
            if (targetIds.isNotEmpty()) {
                db.query("SELECT DISTINCT RouteId FROM RouteWaypointMapping WHERE WaypointId IN (${targetIds.values.joinToString(",") { "?" }})", *targetIds.values.toTypedArray()) { getLong(1) }
                    .forEach { db.refreshRoute(it) }
            }
            summary
        }
    }

    override suspend fun createEmpty(dbPath: String): Result<Unit> = io {
        val file = File(dbPath)
        if (file.exists()) throw HostError.InvalidInput("${file.name} already exists.")
        file.parentFile?.mkdirs()
        connect(file).use { db ->
            db.autoCommit = false
            db.createStatement().use { statement ->
                RoomSchema.STATEMENTS.forEach(statement::execute)
                statement.execute("INSERT INTO room_master_table (id, identity_hash) VALUES (42, '${RoomSchema.IDENTITY_HASH}')")
                statement.execute("INSERT INTO android_metadata (locale) VALUES ('en_US')")
                statement.execute("PRAGMA user_version = ${RoomSchema.VERSION}")
            }
            db.commit()
        }
    }

    override suspend fun saveWaypoint(dbPath: String, waypoint: Waypoint): Result<Waypoint> = io {
        edit(dbPath) { db ->
            val name = waypoint.name.trim()
            val taken = db.query("SELECT Name FROM Waypoint WHERE Id != ?", waypoint.id) { getString(1).orEmpty() }
            NavigationRules.nameProblem(name, taken)?.let { throw HostError.InvalidInput(it) }
            NavigationRules.coordinateProblem(waypoint.latitude, waypoint.longitude)?.let { throw HostError.InvalidInput(it) }

            val saved = waypoint.copy(name = name, timeStamp = if (waypoint.id == 0L) now() else waypoint.timeStamp)
            if (saved.id == 0L) {
                val id = db.insert(
                    "INSERT INTO Waypoint (Name, Latitude, Longitude, Altitude, Category, SubCategory, Note, TimeStamp, IsOnMap) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    saved.name, saved.latitude, saved.longitude, saved.altitude, saved.category.id, saved.subCategory, saved.note, saved.timeStamp, saved.isOnMap,
                )
                saved.copy(id = id)
            } else {
                val changed = db.update(
                    "UPDATE Waypoint SET Name = ?, Latitude = ?, Longitude = ?, Altitude = ?, Category = ?, SubCategory = ?, Note = ?, TimeStamp = ?, IsOnMap = ? WHERE Id = ?",
                    saved.name, saved.latitude, saved.longitude, saved.altitude, saved.category.id, saved.subCategory, saved.note, saved.timeStamp, saved.isOnMap, saved.id,
                )
                if (changed == 0) throw HostError.InvalidInput("${saved.name} is no longer in the database.")
                // Moving a waypoint changes the length of every route through it.
                db.query("SELECT RouteId FROM RouteWaypointMapping WHERE WaypointId = ?", saved.id) { getLong(1) }.forEach { db.refreshRoute(it) }
                saved
            }
        }
    }

    override suspend fun deleteWaypoints(dbPath: String, ids: Collection<Long>): Result<Unit> = io {
        if (ids.isEmpty()) return@io
        edit(dbPath) { db ->
            val marks = ids.joinToString(",") { "?" }
            val routes = db.query("SELECT DISTINCT RouteId FROM RouteWaypointMapping WHERE WaypointId IN ($marks)", *ids.toTypedArray()) { getLong(1) }
            // Foreign keys take the waypoints out of their routes.
            db.update("DELETE FROM Waypoint WHERE Id IN ($marks)", *ids.toTypedArray())
            routes.forEach { db.refreshRoute(it) }
        }
    }

    override suspend fun saveRoute(dbPath: String, route: NavRoute, stops: List<RouteStop>): Result<NavRoute> = io {
        edit(dbPath) { db ->
            val name = route.name.trim()
            val taken = db.query("SELECT Name FROM Route WHERE Id != ?", route.id) { getString(1).orEmpty() }
            NavigationRules.nameProblem(name, taken)?.let { throw HostError.InvalidInput(it) }
            NavigationRules.routeProblem(stops)?.let { throw HostError.InvalidInput(it) }

            // Points placed on the map become waypoints, named the way SmartNav names them.
            var next = NavigationRules.nextRoutePointNumber(db.query("SELECT Name FROM Waypoint WHERE Name LIKE ?", "${NavigationRules.ROUTE_POINT_PREFIX}%") { getString(1).orEmpty() })
            val time = now()
            val ids = stops.map { stop ->
                when (stop) {
                    is RouteStop.Existing -> stop.waypointId.also {
                        if (db.query("SELECT 1 FROM Waypoint WHERE Id = ?", it) { 1 }.isEmpty()) throw HostError.InvalidInput("A waypoint in this route was deleted.")
                    }
                    is RouteStop.NewPoint -> db.insert(
                        "INSERT INTO Waypoint (Name, Latitude, Longitude, Altitude, Category, SubCategory, Note, TimeStamp, IsOnMap) VALUES (?, ?, ?, 0, ?, ?, NULL, ?, 0)",
                        "${NavigationRules.ROUTE_POINT_PREFIX}${next++}", stop.point.latitude, stop.point.longitude,
                        WaypointCategory.Building.id, NavigationRules.ROUTE_POINT_SUBCATEGORY, time,
                    )
                }
            }
            val distance = NavigationRules.routeDistance(db.pointsOf(ids))
            val saved = route.copy(name = name, waypointIds = ids, distanceMeters = distance, timeStamp = if (route.id == 0L) time else route.timeStamp)
            val id = if (saved.id == 0L) {
                db.insert("INSERT INTO Route (Name, Distance, Note, TimeStamp, IsOnMap) VALUES (?, ?, ?, ?, ?)", saved.name, distance, saved.note, saved.timeStamp, saved.isOnMap)
            } else {
                val changed = db.update("UPDATE Route SET Name = ?, Distance = ?, Note = ?, TimeStamp = ?, IsOnMap = ? WHERE Id = ?", saved.name, distance, saved.note, saved.timeStamp, saved.isOnMap, saved.id)
                if (changed == 0) throw HostError.InvalidInput("${saved.name} is no longer in the database.")
                db.update("DELETE FROM RouteWaypointMapping WHERE RouteId = ?", saved.id)
                saved.id
            }
            ids.forEachIndexed { order, waypointId ->
                db.update("INSERT INTO RouteWaypointMapping (RouteId, WaypointId, WaypointOrder) VALUES (?, ?, ?)", id, waypointId, order)
            }
            saved.copy(id = id)
        }
    }

    override suspend fun deleteRoutes(dbPath: String, ids: Collection<Long>): Result<Unit> = io {
        if (ids.isEmpty()) return@io
        edit(dbPath) { db -> db.update("DELETE FROM Route WHERE Id IN (${ids.joinToString(",") { "?" }})", *ids.toTypedArray()) }
    }

    override suspend fun importDatabase(sourcePath: String, dbPath: String, deleteSource: Boolean): Result<Unit> = io {
        val source = File(sourcePath)
        try {
            open(sourcePath) { db -> db.checkIntegrity(source.name) }
            val target = File(dbPath)
            target.parentFile?.mkdirs()
            if (target.exists()) {
                val backups = File(target.parentFile, "backups").apply { mkdirs() }
                val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"))
                // Never reuse a name: each backup is the only copy of what it replaced.
                val backup = generateSequence(0) { it + 1 }.map { n -> File(backups, if (n == 0) "smartnav-$stamp.db" else "smartnav-$stamp-$n.db") }.first { !it.exists() }
                compactCopy(target, backup)
            }
            val fresh = File(target.parentFile, "${target.name}.importing")
            compactCopy(source, fresh)
            sideFiles(target).forEach { it.delete() }
            if (!fresh.renameTo(target) && !(target.delete() && fresh.renameTo(target))) {
                throw HostError.OperationFailed("replace ${target.name}")
            }
        } finally {
            if (deleteSource) {
                source.delete()
                sideFiles(source).forEach { it.delete() }
            }
        }
    }

    override suspend fun prepareForDevice(dbPath: String): Result<String> = io {
        val source = File(dbPath)
        open(dbPath) { db -> db.checkIntegrity(source.name) }
        val outgoing = File(source.parentFile, "${source.name}.outgoing")
        compactCopy(source, outgoing)
        outgoing.absolutePath
    }

    // ---- SQLite plumbing

    private fun connect(file: File): Connection =
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}", SQLiteConfig().apply { enforceForeignKeys(true) }.toProperties())

    /** Opens an existing SmartNav database and checks it is the version HHTransfer knows. */
    private fun <T> open(path: String, block: (Connection) -> T): T {
        val file = File(path)
        if (!file.isFile) throw HostError.InvalidInput("There is no SmartNav database at $path.")
        return try {
            connect(file).use { db ->
                db.checkSchema(file.name)
                block(db)
            }
        } catch (error: SQLException) {
            throw HostError.InvalidInput("${file.name} couldn't be read as a SmartNav database: ${error.message}")
        }
    }

    /** Runs [block] in one transaction, after making sure no write-ahead log is used. */
    private fun <T> edit(path: String, block: (Connection) -> T): T = open(path) { db ->
        db.createStatement().use { it.execute("PRAGMA journal_mode = DELETE") }
        db.autoCommit = false
        try {
            block(db).also { db.commit() }
        } catch (error: Throwable) {
            db.rollback()
            throw error
        }
    }

    private fun Connection.checkSchema(name: String) {
        val version = query("PRAGMA user_version") { getInt(1) }.firstOrNull()
        val hash = runCatching { query("SELECT identity_hash FROM room_master_table WHERE id = 42") { getString(1) }.firstOrNull() }.getOrNull()
        if (version != RoomSchema.VERSION || hash != RoomSchema.IDENTITY_HASH) {
            throw HostError.InvalidInput(
                "$name is from a SmartNav version HHTransfer doesn't support (database version ${version ?: "unknown"}). " +
                    "It works with SmartNav's database version ${RoomSchema.VERSION}.",
            )
        }
    }

    private fun Connection.checkIntegrity(name: String) {
        val result = query("PRAGMA integrity_check") { getString(1) }.firstOrNull()
        if (result != "ok") throw HostError.InvalidInput("$name is damaged ($result).")
        if (query("PRAGMA foreign_key_check") { 1 }.isNotEmpty()) throw HostError.InvalidInput("$name has routes that point to missing waypoints.")
    }

    /** Re-measures a route, and deletes it if fewer than two points are left, as SmartNav needs at least two. */
    private fun Connection.refreshRoute(routeId: Long) {
        val ids = query("SELECT WaypointId FROM RouteWaypointMapping WHERE RouteId = ? ORDER BY WaypointOrder", routeId) { getLong(1) }
        if (ids.size < NavigationRules.MIN_ROUTE_POINTS) {
            update("DELETE FROM Route WHERE Id = ?", routeId)
            return
        }
        ids.forEachIndexed { order, id -> update("UPDATE RouteWaypointMapping SET WaypointOrder = ? WHERE RouteId = ? AND WaypointId = ?", order, routeId, id) }
        update("UPDATE Route SET Distance = ? WHERE Id = ?", NavigationRules.routeDistance(pointsOf(ids)), routeId)
    }

    private fun Connection.pointsOf(ids: List<Long>): List<GeoPoint> {
        val byId = if (ids.isEmpty()) emptyMap() else query("SELECT Id, Latitude, Longitude FROM Waypoint WHERE Id IN (${ids.joinToString(",") { "?" }})", *ids.toTypedArray()) {
            getLong(1) to GeoPoint(getDouble(2), getDouble(3))
        }.toMap()
        return ids.mapNotNull(byId::get)
    }

    /** A clean, compact copy in rollback-journal mode; it folds in any -wal and keeps Room's version. */
    private fun compactCopy(source: File, target: File) {
        target.delete()
        sideFiles(target).forEach { it.delete() }
        connect(source).use { db -> db.prepareStatement("VACUUM INTO ?").use { it.setString(1, target.absolutePath); it.execute() } }
        connect(target).use { db -> db.createStatement().use { it.execute("PRAGMA journal_mode = DELETE") } }
    }

    private fun sideFiles(file: File) = listOf("-wal", "-shm", "-journal").map { File(file.parentFile, file.name + it) }

    private fun <T> Connection.query(sql: String, vararg args: Any?, row: java.sql.ResultSet.() -> T): List<T> =
        prepareStatement(sql).use { statement ->
            args.forEachIndexed { index, value -> statement.setObject(index + 1, value) }
            statement.executeQuery().use { rows -> buildList { while (rows.next()) add(rows.row()) } }
        }

    private fun Connection.update(sql: String, vararg args: Any?): Int = prepareStatement(sql).use { statement ->
        args.forEachIndexed { index, value -> statement.setObject(index + 1, if (value is Boolean) (if (value) 1 else 0) else value) }
        statement.executeUpdate()
    }

    private fun Connection.insert(sql: String, vararg args: Any?): Long {
        update(sql, *args)
        return query("SELECT last_insert_rowid()") { getLong(1) }.single()
    }

    private suspend fun <T> io(block: () -> T): Result<T> = withContext(Dispatchers.IO) {
        try {
            Result.success(block())
        } catch (error: CancellationException) {
            throw error
        } catch (error: HostError) {
            Result.failure(error)
        } catch (error: Exception) {
            Result.failure(HostError.Unexpected(error))
        }
    }
}
