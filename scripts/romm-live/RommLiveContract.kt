package com.swordfish.lemuroid.app.shared.romm

// Live contract test: OpenNES's own RomM sync code against a real RomM server.
//
// Compiled together with the app's pure RomM sources (see run.sh), so the
// request builder, response parser, decision plan and local-file replacement
// are the exact code that ships. Only the HTTP transport is re-created here,
// with the same paths, query parameters and bodies as RommApiClient.
//
// Two simulated devices share one RomM account: "phone" (OpenNES) and
// "other" (any second client, such as RetroArch). Every scenario checks
// what the phone decides and what the server ends up holding.

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.system.exitProcess

private val server = System.getenv("ROMM_URL") ?: "http://127.0.0.1:8080"
private val token = System.getenv("ROMM_TOKEN") ?: error("ROMM_TOKEN is required")
private val http =
    HttpClient.newBuilder().followRedirects(
        HttpClient.Redirect.NEVER,
    ).connectTimeout(Duration.ofSeconds(10)).build()

private var failures = 0
private val report = StringBuilder()

private fun check(
    name: String,
    ok: Boolean,
    detail: String = "",
) {
    val line = "| $name | ${if (ok) "pass" else "FAIL"} | ${detail.replace("|", "/")} |"
    println(line)
    report.appendLine(line)
    if (!ok) failures++
}

private fun enc(v: String) = URLEncoder.encode(v, Charsets.UTF_8)

private fun url(
    path: String,
    params: List<Pair<String, String>> = emptyList(),
): URI {
    val q = if (params.isEmpty()) "" else "?" + params.joinToString("&") { "${enc(it.first)}=${enc(it.second)}" }
    return URI.create(server.trimEnd('/') + path + q)
}

private fun send(
    method: String,
    uri: URI,
    body: HttpRequest.BodyPublisher? = null,
    contentType: String? = null,
): Pair<Int, ByteArray> {
    val b = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(30)).header("Authorization", "Bearer $token")
    contentType?.let { b.header("Content-Type", it) }
    b.method(method, body ?: HttpRequest.BodyPublishers.noBody())
    val r = http.send(b.build(), HttpResponse.BodyHandlers.ofByteArray())
    return r.statusCode() to r.body()
}

private fun getJson(
    path: String,
    params: List<Pair<String, String>> = emptyList(),
): String {
    val (code, bytes) = send("GET", url(path, params))
    require(code in 200..299) { "GET $path -> $code ${String(bytes).take(300)}" }
    return String(bytes)
}

private fun postJson(
    path: String,
    json: String,
): Pair<Int, String> {
    val (code, bytes) =
        send("POST", url(path), HttpRequest.BodyPublishers.ofString(json), "application/json; charset=utf-8")
    return code to String(bytes)
}

private fun multipart(
    field: String,
    fileName: String,
    content: ByteArray,
): Pair<HttpRequest.BodyPublisher, String> {
    val boundary = "opennes" + System.nanoTime()
    val out = ByteArrayOutputStream()
    out.write("--$boundary\r\n".toByteArray())
    out.write("Content-Disposition: form-data; name=\"$field\"; filename=\"$fileName\"\r\n".toByteArray())
    out.write("Content-Type: application/octet-stream\r\n\r\n".toByteArray())
    out.write(content)
    out.write("\r\n--$boundary--\r\n".toByteArray())
    return HttpRequest.BodyPublishers.ofByteArray(out.toByteArray()) to "multipart/form-data; boundary=$boundary"
}

/** RommApiClient.uploadSyncedSave, same parameters. Returns the HTTP status. */
private fun uploadSave(
    romId: Int,
    fileName: String,
    content: ByteArray,
    deviceId: String,
    sessionId: Long?,
    overwrite: Boolean,
): Int {
    val params =
        mutableListOf(
            "rom_id" to romId.toString(),
            "slot" to RommApiClient.SYNC_SLOT,
            "emulator" to RommApiClient.SYNC_EMULATOR,
            "device_id" to deviceId,
            "content_hash" to RommLocalSaveFiles.md5(content),
            "overwrite" to overwrite.toString(),
        )
    sessionId?.let { params += "session_id" to it.toString() }
    val (body, type) = multipart("saveFile", fileName, content)
    return send("POST", url("/api/saves", params), body, type).first
}

private class Device(val deviceId: String, val savesDir: File) {
    val baselines = HashMap<Int, String>()
    val asideDir = File(savesDir.parentFile, "aside-${savesDir.name}")
    val backups = mutableListOf<ByteArray>()
}

private data class RunResult(
    val steps: Map<Int, RommTwoWaySyncPlan.Step>,
    val actions: Map<Int, RommDeviceSyncProtocol.Action>,
    val uploaded: Int,
    val downloaded: Int,
    val refused: Int,
    val completeStatus: Int,
)

private const val ACCOUNT_PIN = "contract-test-revision"

/** The RommTwoWaySync.run loop for one chunk, with the shipped plan and file code. */
private fun sync(
    device: Device,
    games: Map<Int, String>,
    fingerprint: String,
    accountId: Long,
): RunResult {
    val snapshots =
        games.mapValues {
                (_, file) ->
            RommLocalSaveFiles.snapshot(RommLocalSaveFiles.saveFile(device.savesDir, file))
        }
    val request =
        RommDeviceSyncNegotiationRequest.build(
            deviceId = device.deviceId,
            requestedRomIds = games.keys,
            localSaves =
                games.mapNotNull { (romId, file) ->
                    snapshots[romId]?.let {
                        RommDeviceSyncNegotiationRequest.LocalSave(
                            romId = romId,
                            fileName = RommLocalSaveFiles.saveFileName(file),
                            slot = RommApiClient.SYNC_SLOT,
                            fingerprint = it.fingerprint,
                            updatedAt = it.modifiedUtc,
                            emulator = RommApiClient.SYNC_EMULATOR,
                        )
                    }
                },
            currentServerFingerprint = fingerprint,
            currentCredentialRevision = ACCOUNT_PIN,
            currentAccountId = accountId,
            pinnedServerFingerprint = fingerprint,
            pinnedCredentialRevision = ACCOUNT_PIN,
            pinnedAccountId = accountId,
        )
    val (code, text) = postJson("/api/sync/negotiate", request)
    require(code in 200..299) { "negotiate -> $code $text" }
    val parsed = RommDeviceSyncProtocol.parseNegotiation(text, games.keys)
    val negotiation =
        (parsed as? RommDeviceSyncProtocol.ParseResult.Accepted)?.negotiation
            ?: error("OpenNES rejected RomM's negotiation answer: $parsed\n$text")
    device.savesDir.mkdirs()
    if (System.getenv(
            "ROMM_CONTRACT_DEBUG",
        ) != null
    ) {
        println("negotiate ${device.deviceId.take(8)}: $request\n -> $text")
    }
    File(device.savesDir.parentFile, "last-negotiation.json").writeText(text)

    val steps = HashMap<Int, RommTwoWaySyncPlan.Step>()
    val actions = HashMap<Int, RommDeviceSyncProtocol.Action>()
    var uploaded = 0
    var downloaded = 0
    var refused = 0
    var completed = 0
    var notDone = 0
    for (op in negotiation.operations) {
        val file = games[op.romId] ?: continue
        val local = snapshots[op.romId]
        val step = RommTwoWaySyncPlan.plan(op, local?.md5, device.baselines[op.romId])
        steps[op.romId] = step
        actions[op.romId] = op.action
        when (step) {
            RommTwoWaySyncPlan.Step.Nothing -> completed++
            is RommTwoWaySyncPlan.Step.RecordBaseline -> {
                device.baselines[op.romId] = step.md5
                completed++
            }
            is RommTwoWaySyncPlan.Step.Upload -> {
                val target = RommLocalSaveFiles.saveFile(device.savesDir, file)
                val bytes = RommLocalSaveFiles.readForUpload(target, step.md5)
                val status =
                    uploadSave(
                        op.romId,
                        RommLocalSaveFiles.saveFileName(file),
                        bytes,
                        device.deviceId,
                        negotiation.sessionId,
                        false,
                    )
                when {
                    status == 409 -> {
                        // As RommTwoWaySync does: the server moved on, ask the player.
                        steps[op.romId] =
                            RommTwoWaySyncPlan.Step.Conflict(
                                op.saveId,
                                step.md5,
                                op.serverMd5,
                                RommTwoWaySyncPlan.ConflictReason.SERVER_CHANGED_DURING_UPLOAD,
                            )
                        refused++
                        notDone++
                    }
                    status in 200..299 -> {
                        device.baselines[op.romId] = step.md5
                        uploaded++
                        completed++
                    }
                    else -> error("upload -> $status")
                }
            }
            is RommTwoWaySyncPlan.Step.Download -> {
                val params = listOf("device_id" to device.deviceId, "session_id" to negotiation.sessionId.toString())
                val (c, bytes) = send("GET", url("/api/saves/${step.saveId}/content", params))
                require(c in 200..299 && bytes.isNotEmpty()) { "download -> $c" }
                val target = RommLocalSaveFiles.saveFile(device.savesDir, file)
                RommLocalSaveFiles.replaceWithDownload(
                    target = target,
                    downloaded = bytes,
                    expectedMd5 = step.serverMd5,
                    currentMd5 = local?.md5,
                    autosaveFiles = RommLocalSaveFiles.autosaveFiles(File(device.savesDir.parentFile, "states"), file),
                    asideDirectory = device.asideDir,
                    nowMillis = System.currentTimeMillis(),
                    backup = { device.backups += it.readBytes() },
                )
                val confirm =
                    JSONObject().put(
                        "device_id",
                        device.deviceId,
                    ).put("content_hash", step.serverMd5).toString()
                val (cc, ct) = postJson("/api/saves/${step.saveId}/downloaded", confirm)
                require(cc in 200..299) { "downloaded -> $cc $ct" }
                device.baselines[op.romId] = step.serverMd5
                downloaded++
                completed++
            }
            is RommTwoWaySyncPlan.Step.Conflict -> notDone++
            is RommTwoWaySyncPlan.Step.Skip -> notDone++
        }
    }
    val done = JSONObject().put("operations_completed", completed).put("operations_failed", notDone).toString()
    val (completeCode, _) = postJson("/api/sync/sessions/${negotiation.sessionId}/complete", done)
    return RunResult(steps, actions, uploaded, downloaded, refused, completeCode)
}

private fun register(
    alias: String,
    client: String,
): String {
    val body =
        if (client == "opennes") {
            RommDeviceRegistration.request(hostAlias = alias, version = "0.1.9").toString()
        } else {
            JSONObject()
                .put("name", "Second client")
                .put("platform", "linux")
                .put("client", client)
                .put("client_version", "1.0.0")
                .put("hostname", alias)
                .put("sync_mode", "api")
                .put("allow_existing", true)
                .toString()
        }
    val (code, text) = postJson("/api/devices", body)
    require(code in 200..299) { "register $client -> $code $text" }
    return RommDeviceRegistration.parse(text).deviceId
}

private fun writeSave(
    device: Device,
    file: String,
    bytes: ByteArray,
    minutesAgo: Long = 0,
) {
    // RomM compares whole-second times, and a player saves minutes after a
    // sync, not in the same second. Wait so "later" is later to RomM too.
    if (minutesAgo == 0L) Thread.sleep(1_100)
    val f = RommLocalSaveFiles.saveFile(device.savesDir, file)
    f.parentFile.mkdirs()
    f.writeBytes(bytes)
    f.setLastModified(Instant.now().minus(minutesAgo, ChronoUnit.MINUTES).toEpochMilli())
}

private fun localMd5(
    device: Device,
    file: String,
) = RommLocalSaveFiles.snapshot(RommLocalSaveFiles.saveFile(device.savesDir, file))?.md5

private fun serverSaves(romId: Int): JSONArray = JSONArray(getJson("/api/saves", listOf("rom_id" to romId.toString())))

/** A fresh private alias per run, in the form the app generates. */
private fun alias() = "opennes-" + (1..16).map { "0123456789abcdef".random() }.joinToString("")

private fun save(fill: Int) = ByteArray(8192) { (it * 7 + fill).toByte() }

private fun stepName(s: RommTwoWaySyncPlan.Step?) =
    when (s) {
        null -> "no operation"
        is RommTwoWaySyncPlan.Step.Conflict -> "Conflict(${s.reason})"
        else -> s::class.simpleName ?: s.toString()
    }

fun main() {
    report.appendLine("| Check | Result | Detail |")
    report.appendLine("| --- | --- | --- |")
    val work = Files.createTempDirectory("romm-contract").toFile()

    // 1. Account and server identity, as the app reads them.
    val me = RommAccountIdentity.parseProfile(JSONObject(getJson("/api/users/me")))
    check("account profile parses", me.userId != null, "user ${me.username}")
    val accountId = me.userId ?: exitProcess(1)
    val fingerprint = RommServerIdentity.fingerprint(server) ?: error("server fingerprint")

    // 2. Pair games the way the app does: exact file name, ignoring case.
    val roms = JSONObject(getJson("/api/roms", listOf("limit" to "50"))).getJSONArray("items")
    val byName =
        (0 until roms.length()).associate {
            roms.getJSONObject(it).let {
                    r ->
                r.getString("fs_name").lowercase() to r.getInt("id")
            }
        }
    val lanId = byName["lan master.nes"]
    val tobuId = byName["tobu nes.nes"]
    check("server lists the test games", lanId != null && tobuId != null, byName.keys.joinToString())
    if (lanId == null || tobuId == null) finish(work)
    // The checks assume a fresh server: RomM remembers deleted saves, so a
    // used one cannot be reset. start-romm.sh makes a fresh one.
    require(System.getenv("ROMM_TEST_SERVER") == "throwaway") {
        "Set ROMM_TEST_SERVER=throwaway to confirm this is a fresh test server; the test uploads saves."
    }
    require(serverSaves(lanId).length() == 0 && serverSaves(tobuId).length() == 0) {
        "The server already has saves for the test games. Start a fresh one with start-romm.sh."
    }
    val lan = "LAN Master.nes"
    val tobu = "Tobu NES.nes"

    // 3. Device registration with the app's own request and parser.
    val phoneAlias = alias()
    val phone = Device(register(phoneAlias, "opennes"), File(work, "phone/saves"))
    val other = Device(register("other-" + alias(), "retroarch"), File(work, "other/saves"))
    check("device registration", phone.deviceId != other.deviceId, "phone ${phone.deviceId.take(8)}…")
    val again = register(phoneAlias, "opennes")
    check("registering again reuses the device", again == phone.deviceId)

    // 4. First sync: the phone has a save, the server has none -> upload.
    val a = save(1)
    writeSave(phone, lan, a, minutesAgo = 30)
    var run = sync(phone, mapOf(lanId!! to lan, tobuId!! to tobu), fingerprint, accountId)
    check(
        "new phone save is uploaded",
        run.steps[lanId] is RommTwoWaySyncPlan.Step.Upload && run.uploaded == 1,
        "RomM said ${run.actions[lanId]}, phone did ${stepName(run.steps[lanId])}",
    )
    check(
        "game with no save on either side does nothing",
        run.steps[tobuId] == null || run.steps[tobuId] == RommTwoWaySyncPlan.Step.Nothing,
        stepName(run.steps[tobuId]),
    )
    check("session completes", run.completeStatus in 200..299, "HTTP ${run.completeStatus}")
    val afterUpload = serverSaves(lanId)
    check(
        "server holds the phone's save in the autosave slot",
        (0 until afterUpload.length()).any { afterUpload.getJSONObject(it).optString("slot") == "autosave" },
        "${afterUpload.length()} save record(s)",
    )

    // 5. Nothing changed -> nothing moves.
    run = sync(phone, mapOf(lanId to lan), fingerprint, accountId)
    check(
        "unchanged save stays put",
        run.uploaded == 0 && run.downloaded == 0 && run.steps[lanId] !is RommTwoWaySyncPlan.Step.Conflict,
        "RomM said ${run.actions[lanId]}, phone did ${stepName(run.steps[lanId])}",
    )

    // 6. Another device makes progress; the phone is unchanged -> download.
    writeSave(other, lan, a, minutesAgo = 30)
    val otherFirst = sync(other, mapOf(lanId to lan), fingerprint, accountId)
    check(
        "second device sees the same save",
        otherFirst.steps[lanId] is RommTwoWaySyncPlan.Step.RecordBaseline,
        stepName(otherFirst.steps[lanId]),
    )
    val b = save(2)
    writeSave(other, lan, b)
    val otherRun = sync(other, mapOf(lanId to lan), fingerprint, accountId)
    check(
        "second device uploads its progress",
        otherRun.uploaded == 1,
        "RomM said ${otherRun.actions[lanId]}, did ${stepName(otherRun.steps[lanId])}",
    )
    run = sync(phone, mapOf(lanId to lan), fingerprint, accountId)
    check(
        "phone downloads the newer save",
        run.steps[lanId] is RommTwoWaySyncPlan.Step.Download && localMd5(phone, lan) == RommLocalSaveFiles.md5(b),
        "RomM said ${run.actions[lanId]}, phone did ${stepName(run.steps[lanId])}",
    )
    check(
        "phone's old save was backed up first",
        phone.backups.any {
            it.contentEquals(a)
        },
        "${phone.backups.size} backup(s)",
    )

    // 7. Both sides change -> the phone asks the player, and nothing moves.
    val c = save(3)
    writeSave(other, lan, c)
    val otherAgain = sync(other, mapOf(lanId to lan), fingerprint, accountId)
    check(
        "second device uploads more progress",
        otherAgain.uploaded == 1,
        "RomM said ${otherAgain.actions[lanId]}, did ${stepName(
            otherAgain.steps[lanId],
        )}, refused ${otherAgain.refused}",
    )
    val d = save(4)
    writeSave(phone, lan, d)
    run = sync(phone, mapOf(lanId to lan), fingerprint, accountId)
    check(
        "both changed is asked before any upload",
        run.steps[lanId] is RommTwoWaySyncPlan.Step.Conflict &&
            run.refused == 0 && run.uploaded == 0 && run.downloaded == 0,
        "RomM said ${run.actions[lanId]}, phone did ${stepName(run.steps[lanId])}",
    )
    check("phone kept its own save during the conflict", localMd5(phone, lan) == RommLocalSaveFiles.md5(d))

    // 8. A plain upload over a server that moved on is refused (409), never forced.
    val plain = uploadSave(lanId, RommLocalSaveFiles.saveFileName(lan), d, phone.deviceId, null, overwrite = false)
    check("upload without overwrite is refused when the server moved on", plain == 409, "HTTP $plain")

    // 9. "Keep phone save": explicit overwrite.
    val keep = uploadSave(lanId, RommLocalSaveFiles.saveFileName(lan), d, phone.deviceId, null, overwrite = true)
    check("Keep phone save uploads with overwrite", keep in 200..299, "HTTP $keep")
    phone.baselines[lanId] = RommLocalSaveFiles.md5(d)
    run = sync(phone, mapOf(lanId to lan), fingerprint, accountId)
    check(
        "after Keep phone save, next sync is quiet",
        run.uploaded == 0 && run.downloaded == 0 && run.steps[lanId] !is RommTwoWaySyncPlan.Step.Conflict,
        stepName(run.steps[lanId]),
    )

    // 10. A new phone with a different save and no history must ask.
    val fresh = Device(register(alias(), "opennes"), File(work, "fresh/saves"))
    writeSave(fresh, lan, save(5), minutesAgo = 600)
    run = sync(fresh, mapOf(lanId to lan), fingerprint, accountId)
    val freshStep = run.steps[lanId]
    check(
        "different save with no shared history asks first",
        freshStep is RommTwoWaySyncPlan.Step.Conflict && run.uploaded == 0 && run.downloaded == 0,
        "RomM said ${run.actions[lanId]}, phone did ${stepName(freshStep)}",
    )

    // 11. A new phone with no save at all gets the server's.
    val empty = Device(register(alias(), "opennes"), File(work, "empty/saves"))
    run = sync(empty, mapOf(lanId to lan), fingerprint, accountId)
    check(
        "phone with no save downloads the server's",
        run.steps[lanId] is RommTwoWaySyncPlan.Step.Download && localMd5(empty, lan) == RommLocalSaveFiles.md5(d),
        "RomM said ${run.actions[lanId]}, phone did ${stepName(run.steps[lanId])}",
    )

    // 12. Save-state slots: upload, list and parse with the app's code.
    val stateName = RommStateSlotPlan.remoteFileName(lan, 1)
    val (body, type) = multipart("stateFile", stateName, ByteArray(4096) { it.toByte() })
    val (sc, sb) =
        send(
            "POST",
            url("/api/states", listOf("rom_id" to lanId.toString(), "emulator" to RommApiClient.SYNC_EMULATOR)),
            body,
            type,
        )
    val one = runCatching { RommStateSlotPlan.parseOne(JSONObject(String(sb))) }.getOrNull()
    check("state slot upload", sc in 200..299 && one?.slot == 1, "HTTP $sc, file $stateName, parsed slot ${one?.slot}")
    val listed = RommStateSlotPlan.parseRemote(getJson("/api/states", listOf("rom_ids" to lanId.toString())))
    check("state slot list parses", listed.containsKey(lanId to 1), "${listed.size} slot(s)")

    // 13. A save deleted on the server never deletes the phone's copy.
    val ids = serverSaves(lanId).let { s -> (0 until s.length()).map { s.getJSONObject(it).getLong("id") } }
    val (dc, dt) = postJson("/api/saves/delete", JSONObject().put("saves", JSONArray(ids)).toString())
    require(dc in 200..299) { "delete -> $dc $dt" }
    run = sync(phone, mapOf(lanId to lan), fingerprint, accountId)
    check(
        "a save deleted on the server stays on the phone",
        localMd5(phone, lan) == RommLocalSaveFiles.md5(d) && run.downloaded == 0,
        "RomM said ${run.actions[lanId]}, phone did ${stepName(run.steps[lanId])}",
    )

    finish(work)
}

private fun finish(work: File): Nothing {
    File(System.getenv("REPORT_FILE") ?: "romm-contract-report.md").writeText(report.toString())
    work.deleteRecursively()
    println(if (failures == 0) "All RomM contract checks passed." else "$failures RomM contract check(s) failed.")
    exitProcess(if (failures == 0) 0 else 1)
}
