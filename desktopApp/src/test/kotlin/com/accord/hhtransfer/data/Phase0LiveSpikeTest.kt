package com.accord.hhtransfer.data

import com.accord.hhtransfer.data.repository.SdkConnectionRepository
import com.accord.hhtransfer.domain.model.ConnectionState
import com.example.secureqt.sdk.SecureQtSdk
import com.example.secureqt.sdk.client.ISecureTransferClient
import com.example.secureqt.sdk.createDesktopSessionManager
import com.example.secureqt.sdk.host.DesktopUsbDeviceManager
import java.io.File
import java.security.MessageDigest
import java.sql.DriverManager
import kotlin.test.Test
import org.junit.Assume.assumeTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/**
 * PHASE 0 LIVE SPIKE — temporary, deleted after the run. Replaces smartnav.db on a connected device
 * the way the sync will (upload to smartnav.db.incoming, rename over smartnav.db), then restores the
 * original the same way. The original is backed up locally first.
 */
class Phase0LiveSpikeTest {
    private val out = File(System.getenv("PHASE0_OUT") ?: "/tmp/claude-1000/-home-accord-Documents-Shreyas-Proj-Projects-KMP-HHTransferApp/2d84b420-75f2-4308-b3dc-5070ae5a1438/scratchpad/phase0")
    private val db = "/sdcard/Android/data/com.example.smartnav_v3/files/SmartNavV3/database"

    private fun log(message: String) = println("PHASE0 ${System.currentTimeMillis() % 100_000} $message")

    private fun sha(file: File) = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }.take(16)

    private fun describe(file: File): String = DriverManager.getConnection("jdbc:sqlite:${file.path}").use { c ->
        fun one(sql: String) = c.createStatement().use { s -> s.executeQuery(sql).use { it.next(); it.getString(1) } }
        val header = file.inputStream().use { it.readNBytes(20) }
        "integrity=${one("PRAGMA integrity_check")} version=${one("PRAGMA user_version")} hash=${one("SELECT identity_hash FROM room_master_table")} " +
            "waypoints=${one("SELECT COUNT(*) FROM Waypoint")} routes=${one("SELECT COUNT(*) FROM Route")} " +
            "journalHeader=${header[18]}/${header[19]} size=${file.length()} sha=${sha(file)}"
    }

    private suspend fun ISecureTransferClient.listing(label: String) =
        log("$label: " + listRemoteFiles(db).joinToString { "${it.name}(${it.size})" })

    @Test
    fun replaceDatabaseOnDevice() = runBlocking<Unit> {
        // Only on request (a RUN file in the output folder): it needs a device and changes its database.
        assumeTrue(File(out, "RUN").exists())
        out.mkdirs()
        val deviceManager = DesktopUsbDeviceManager()
        val sessions = SecureQtSdk.createDesktopSessionManager(deviceManager)
        val connections = SdkConnectionRepository(sessions)
        sessions.startPolling()
        try {
            val first = withTimeout(30.seconds) { connections.devices.first { it.isNotEmpty() } }.first()
            log("found ${first.label} aoa=${first.isAccessoryMode}; connecting")
            connections.connect(first.id).onFailure { log("connect failed: ${it.message}") }
            val id = withTimeout(60.seconds) { connections.devices.first { list -> list.any { it.connection == ConnectionState.Connected } } }
                .first { it.connection == ConnectionState.Connected }.id
            val client = connections.client(id)!!
            log("connected $id")
            client.listing("before")

            // 1. Back up the device's database.
            val backupDir = File(out, "backup").apply { deleteRecursively(); mkdirs() }
            check(client.fetchFile("$db/smartnav.db", backupDir) { _, _ -> }) { "fetch failed" }
            val backup = File(backupDir, "smartnav.db")
            log("backup ${describe(backup)}")

            // 2. A changed copy: one test waypoint, rollback-journal mode.
            val workDir = File(out, "work").apply { deleteRecursively(); mkdirs() }
            val changed = File(workDir, "smartnav.db")
            backup.copyTo(changed)
            DriverManager.getConnection("jdbc:sqlite:${changed.path}").use { c ->
                c.createStatement().use {
                    it.execute("PRAGMA foreign_keys=ON")
                    it.execute(
                        "INSERT INTO Waypoint(Name,Latitude,Longitude,Altitude,Category,SubCategory,Note,TimeStamp,IsOnMap) " +
                            "VALUES('HH_PHASE0',28.6139,77.2090,216,1,'Building00','Pushed by HHTransfer Phase 0',${System.currentTimeMillis()},1)",
                    )
                    it.execute("PRAGMA journal_mode=DELETE")
                }
            }
            log("changed ${describe(changed)}")

            // 3. Upload beside the live file, then rename over it.
            check(client.sendFile(changed, db, "smartnav.db.incoming") { _, _ -> }) { "upload failed" }
            client.listing("uploaded")
            val renamed = client.renameFile("$db/smartnav.db.incoming", "smartnav.db")
            log("rename over existing -> $renamed")
            client.listing("after rename")

            // 4. Give SmartNav's watcher time (1.5 s settle, 5 s poll), then read back what is there.
            delay(10.seconds)
            val readBack = File(out, "readback").apply { deleteRecursively(); mkdirs() }
            check(client.fetchFile("$db/smartnav.db", readBack) { _, _ -> }) { "read back failed" }
            log("on device ${describe(File(readBack, "smartnav.db"))}")
            log("PAUSE: check SmartNav's waypoint list for HH_PHASE0 now (30 s)")
            delay(30.seconds)

            // 5. Put the original back the same way.
            val restore = File(workDir, "restore").apply { mkdirs() }
            val original = backup.copyTo(File(restore, "smartnav.db"))
            check(client.sendFile(original, db, "smartnav.db.incoming") { _, _ -> }) { "restore upload failed" }
            log("restore rename -> ${client.renameFile("$db/smartnav.db.incoming", "smartnav.db")}")
            delay(10.seconds)
            val after = File(out, "restored").apply { deleteRecursively(); mkdirs() }
            check(client.fetchFile("$db/smartnav.db", after) { _, _ -> }) { "restore read back failed" }
            log("restored ${describe(File(after, "smartnav.db"))}")
            log("restored identical to backup: ${sha(File(after, "smartnav.db")) == sha(backup)}")
            client.listing("final")
        } finally {
            sessions.close()
            deviceManager.cleanup()
        }
    }
}
