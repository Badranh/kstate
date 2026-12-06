package dev.kstate.sdk

/** A JVM app has no device for Kstate to put a key on. */
internal actual fun readPairingKey(): String? = null
