package dev.kstate.host.server.gateway

import dev.kstate.host.adb.AdbDeviceTools
import dev.kstate.host.adb.AdbException

/**
 * Keeps each app's pairing key in `files/kstate-pairing` inside the app's private storage, reached
 * with `run-as`, which works only for debuggable apps. The key is made on the device, readable by
 * the app alone, and never passes through a command line.
 */
class AdbAppKeys(
    private val adb: AdbDeviceTools,
) : AppKeys {
    /** [appId] must already be a valid package name: it goes into a shell command. */
    override suspend fun readOrCreate(
        deviceId: String,
        appId: String,
    ): String? =
        try {
            adb.shell(deviceId, "run-as $appId sh -c '$READ_OR_CREATE'").trim().takeIf(KEY::matches)
        } catch (_: AdbException) {
            null
        }

    private companion object {
        const val FILE = "files/kstate-pairing"
        const val READ_OR_CREATE =
            "umask 077; mkdir -p files; " +
                "[ -s $FILE ] || od -An -tx1 -N16 /dev/urandom | tr -d \" \\n\" > $FILE; cat $FILE"
        val KEY = Regex("[0-9a-f]{32}")
    }
}
