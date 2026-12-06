package dev.kstate.host.server.collab

import dev.kstate.core.session.data.wire.ViewerCommand
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Gives back what a Driver showed in the app once they can't show states any more: driving revoked,
 * handed to someone else or given up, showing turned off, or their invite revoked or expired. An
 * expiry announces nothing, so it also looks every [recheck].
 */
class OverrideCleanup(
    private val collab: CollabSession,
    private val commands: ViewerCommands,
    private val recheck: Duration = 30.seconds,
) {
    suspend fun run() {
        val ticks =
            flow {
                while (true) {
                    delay(recheck)
                    emit(Unit)
                }
            }
        merge(collab.changes.map { }, ticks).collect {
            collab.overrides.takeAbandoned().forEach { release(it) }
        }
    }

    private suspend fun release(sourceKey: String) {
        try {
            commands.command(sourceKey, ViewerCommand.Release)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            // The app is gone, and what it showed with it.
        }
    }
}
