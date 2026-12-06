package dev.kstate.core.protocol

import kotlinx.serialization.Serializable

/** Wraps every text frame on every socket. */
@Serializable
public data class Envelope(
    /** Protocol major version of the sender. */
    val v: Int = ProtocolVersion.CURRENT.major,
    /** Unique per message; a ULID. */
    val id: String,
    /** Sender's monotonic clock in nanoseconds. Informational: the host clock is authoritative. */
    val ts: Long,
    @Serializable(with = TolerantMsgSerializer::class)
    val msg: Msg,
)

/** WebSocket close codes the protocol defines. */
public object CloseCodes {
    /** The peer speaks a different protocol major version. */
    public const val VERSION_MISMATCH: Short = 4001

    /** The app has no pairing key, or a wrong one: read it again and reconnect at once. */
    public const val PAIRING_REQUIRED: Short = 4010

    /** Kstate can't pair with this app (not debuggable, or not an app id it accepts); the reason says why. */
    public const val PAIRING_FAILED: Short = 4011
}
