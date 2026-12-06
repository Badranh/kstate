package dev.kstate.host.server.collab

import dev.kstate.core.model.ApplyMode
import dev.kstate.core.model.CommandOutcome
import dev.kstate.core.session.data.wire.ViewerCommand

/**
 * Who put on each override (overlay or freeze) the app is showing, so a Driver touches only their
 * own and gives them all back once they can't show states any more. The Owner, and the agent
 * acting for them, may change any. Thread-safe.
 */
class Overrides internal constructor(
    private val state: CollabState,
) {
    /** [commands] sent as [participantId]: whatever the app applies is recorded as theirs. */
    fun commandsFor(
        participantId: String,
        commands: ViewerCommands,
    ): ViewerCommands =
        ViewerCommands { sourceKey, command ->
            commands.command(sourceKey, command).also { outcome ->
                // They lost the right to show states while the command was on its way: take it back.
                if (outcome == CommandOutcome.Ok && !applied(participantId, sourceKey, command)) {
                    commands.command(sourceKey, ViewerCommand.Release)
                }
            }
        }

    /** Sources held by someone who may no longer show states, forgotten as they are handed out. */
    internal fun takeAbandoned(): List<String> =
        state.quietly {
            overrideHolders
                .filterValues { !mayHoldOverrides(it) }
                .keys
                .toList()
                .onEach(overrideHolders::remove)
        }

    /** Records [command]; false when [participantId] may no longer hold what it put on. */
    private fun applied(
        participantId: String,
        sourceKey: String,
        command: ViewerCommand,
    ): Boolean =
        state.quietly {
            val keeps = command.putsOn() && mayHoldOverrides(participantId)
            if (keeps) overrideHolders[sourceKey] = participantId else overrideHolders.remove(sourceKey)
            keeps || !command.putsOn()
        }

    private fun ViewerCommand.putsOn(): Boolean =
        when (this) {
            is ViewerCommand.Restore -> mode == ApplyMode.OVERLAY
            is ViewerCommand.SetState -> mode == ApplyMode.OVERLAY
            is ViewerCommand.Freeze -> frozen
            ViewerCommand.Release -> false
        }
}
