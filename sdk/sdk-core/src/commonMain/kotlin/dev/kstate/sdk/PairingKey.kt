package dev.kstate.sdk

/**
 * The key Kstate put in the app's private storage to tell the app from anything else that connects
 * claiming to be it; null until Kstate has paired with the app on this device.
 */
internal expect fun readPairingKey(): String?
