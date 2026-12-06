package dev.kstate.host.server.gateway

import dev.kstate.core.protocol.Hello
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/** Where an app's pairing key lives: in the app's own private storage on the device. */
fun interface AppKeys {
    /** The app's key, made the first time; null when the device won't hand it over (a release build). */
    suspend fun readOrCreate(
        deviceId: String,
        appId: String,
    ): String?
}

sealed interface PairingCheck {
    /** The socket is the app: it showed the key only the app can read. */
    data object Paired : PairingCheck

    /** The app has a key now and should come back with it. */
    data object Required : PairingCheck

    data class Failed(
        val reason: String,
    ) : PairingCheck
}

/**
 * Tells the app from anything else that connects claiming to be it: another app on the device, or a
 * program on this Mac. Only adb, as the app's own user, can read the key from the app's private
 * files, and the app reads it the same way, so a socket that shows it is the app. Keys are kept per
 * device and app once read, so later connects don't touch the device.
 */
class AppPairing(
    private val keys: AppKeys,
) {
    private val known = ConcurrentHashMap<Pair<String, String>, String>()

    suspend fun check(
        deviceId: String,
        hello: Hello,
    ): PairingCheck {
        val appId = hello.appId
        if (!PACKAGE_NAME.matches(appId)) return PairingCheck.Failed("\"$appId\" is not an Android package name")
        val offered = hello.pairingToken
        val slot = deviceId to appId
        val cached = known[slot]
        // A key that doesn't match the cached one may be new: a reinstall makes the app another key.
        val key =
            if (cached != null && offered.shows(cached)) {
                cached
            } else {
                keys.readOrCreate(deviceId, appId)?.also { known[slot] = it }
            }
        return when {
            key == null -> PairingCheck.Failed("Kstate can't read $appId's pairing key. Is it a debuggable build?")
            offered.shows(key) -> PairingCheck.Paired
            else -> PairingCheck.Required
        }
    }

    private fun String?.shows(key: String) = this != null && MessageDigest.isEqual(key.toByteArray(), toByteArray())

    private companion object {
        val PACKAGE_NAME = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")
    }
}
