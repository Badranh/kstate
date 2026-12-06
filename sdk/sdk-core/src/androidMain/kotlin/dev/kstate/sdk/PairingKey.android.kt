package dev.kstate.sdk

import java.io.File
import java.io.IOException

/** Where the host's `run-as` puts it: `files/kstate-pairing`, readable by this app alone. */
internal actual fun readPairingKey(): String? {
    val file = KstateInitProvider.applicationContext?.filesDir?.let { File(it, "kstate-pairing") }
    return try {
        file
            ?.takeIf { it.isFile }
            ?.readText()
            ?.trim()
            ?.ifEmpty { null }
    } catch (_: IOException) {
        null
    }
}
