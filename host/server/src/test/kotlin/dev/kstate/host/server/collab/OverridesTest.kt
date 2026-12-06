package dev.kstate.host.server.collab

import dev.kstate.core.model.ApplyMode
import dev.kstate.core.model.CommandOutcome
import dev.kstate.core.session.data.wire.ViewerCommand
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class OverridesTest {
    /** The app: answers every command with [outcome] and remembers what it was sent. */
    private class App(
        var outcome: CommandOutcome = CommandOutcome.Ok,
    ) : ViewerCommands {
        val sent = mutableListOf<Pair<String, ViewerCommand>>()

        override suspend fun command(
            sourceKey: String,
            command: ViewerCommand,
        ): CommandOutcome {
            sent += sourceKey to command
            return outcome
        }
    }

    private var wall = 1_000_000L
    private val collab = CollabSession(hostNow = { 0 }, wallMillis = { wall }, inviteTtlMillis = 60_000L)
    private val app = App()
    private val owner = collab.overrides.commandsFor(CollabSession.OWNER_ID, app)
    private val overlay = ViewerCommand.SetState(JsonPrimitive(1), ApplyMode.OVERLAY)
    private val showingCommands = listOf(overlay, ViewerCommand.Freeze(true), ViewerCommand.Release)

    private fun guest(name: String = "Ada"): String =
        checkNotNull(collab.invites.join(collab.invites.create().token, name)).participantId

    private fun driverWhoMayShowStates(name: String = "Ada"): String =
        guest(name).also {
            collab.drive.request(it)
            collab.drive.answer(it, approve = true)
            collab.drive.allowShowingStates(true)
        }

    private fun mayCommand(
        participantId: String,
        sourceKey: String,
        command: ViewerCommand,
    ) = collab.allows(participantId, Action.Command(sourceKey, command))

    /** Runs the cleanup in the background and returns what it released. */
    private fun TestScope.releasing(): List<String> {
        backgroundScope.launch { OverrideCleanup(collab, app).run() }
        runCurrent()
        return app.sent.filter { it.second == ViewerCommand.Release }.map { it.first }
    }

    @Test
    fun aDriverMayNotTouchAStateTheOwnerIsShowing() =
        runTest {
            val driver = driverWhoMayShowStates()

            owner.command("emu/Checkout", overlay)

            showingCommands.forEach { assertFalse(mayCommand(driver, "emu/Checkout", it), "$it") }
            showingCommands.forEach { assertTrue(mayCommand(driver, "emu/Counter", it), "$it") }
        }

    @Test
    fun aFreezeTheOwnerPutOnIsTheOwnersToo() =
        runTest {
            val driver = driverWhoMayShowStates()

            owner.command("emu/Checkout", ViewerCommand.Freeze(true))

            assertFalse(mayCommand(driver, "emu/Checkout", ViewerCommand.Release))
        }

    @Test
    fun aDriverMayChangeAndReleaseWhatTheyShow() =
        runTest {
            val driver = driverWhoMayShowStates()

            collab.overrides.commandsFor(driver, app).command("emu/Checkout", overlay)

            showingCommands.forEach { assertTrue(mayCommand(driver, "emu/Checkout", it), "$it") }
        }

    @Test
    fun theOwnerMayAlwaysTakeOverWhatTheDriverShows() =
        runTest {
            val driver = driverWhoMayShowStates()
            collab.overrides.commandsFor(driver, app).command("emu/Checkout", overlay)

            assertTrue(mayCommand(CollabSession.OWNER_ID, "emu/Checkout", ViewerCommand.Release))
            owner.command("emu/Checkout", ViewerCommand.Freeze(true))

            assertFalse(mayCommand(driver, "emu/Checkout", ViewerCommand.Release))
        }

    @Test
    fun onceTheOwnerReleasesOrWritesTheDriverMayShowAgain() =
        runTest {
            val driver = driverWhoMayShowStates()

            owner.command("emu/Checkout", overlay)
            owner.command("emu/Checkout", ViewerCommand.Release)
            owner.command("emu/Counter", ViewerCommand.Freeze(true))
            owner.command("emu/Counter", ViewerCommand.Freeze(false))
            owner.command("emu/Profile", overlay)
            owner.command("emu/Profile", ViewerCommand.SetState(JsonPrimitive(2), ApplyMode.WRITE_THROUGH))

            listOf("emu/Checkout", "emu/Counter", "emu/Profile").forEach {
                assertTrue(mayCommand(driver, it, overlay), it)
            }
        }

    @Test
    fun aCommandTheAppDidNotApplyHoldsNothing() =
        runTest {
            val driver = driverWhoMayShowStates()
            app.outcome = CommandOutcome.Refused("no", null)

            owner.command("emu/Checkout", overlay)

            assertTrue(mayCommand(driver, "emu/Checkout", overlay))
        }

    @Test
    fun whenTheOwnerTakesDrivingBackWhatTheDriverShowedIsReleased() =
        runTest {
            val driver = driverWhoMayShowStates()
            collab.overrides.commandsFor(driver, app).command("emu/Checkout", overlay)
            owner.command("emu/Counter", ViewerCommand.Freeze(true))

            collab.drive.revoke()

            assertEquals(listOf("emu/Checkout"), releasing())
        }

    @Test
    fun everyWayOfNoLongerShowingStatesReleasesWhatTheDriverShowed() {
        val endings: Map<String, (driver: String) -> Unit> =
            mapOf(
                "driver gives up" to { driver -> collab.drive.release(driver) },
                "another driver approved" to { _ ->
                    val next = guest("Sam")
                    collab.drive.request(next)
                    collab.drive.answer(next, approve = true)
                },
                "showing no longer allowed" to { _ -> collab.drive.allowShowingStates(false) },
                "invite revoked" to { _ -> collab.invites.active().forEach { collab.invites.revoke(it.id) } },
            )
        endings.forEach { (ending, end) ->
            runTest {
                app.sent.clear()
                val driver = driverWhoMayShowStates()
                collab.overrides.commandsFor(driver, app).command("emu/$ending", overlay)

                end(driver)

                assertEquals(listOf("emu/$ending"), releasing(), ending)
            }
        }
    }

    @Test
    fun whenTheDriversInviteExpiresWhatTheyShowedIsReleasedWithinAMinute() =
        runTest {
            val driver = driverWhoMayShowStates()
            collab.overrides.commandsFor(driver, app).command("emu/Checkout", overlay)
            assertEquals(emptyList(), releasing())

            wall += 60_001L
            advanceTimeBy(1.minutes)
            runCurrent()

            assertEquals(
                listOf("emu/Checkout"),
                app.sent.filter { it.second == ViewerCommand.Release }.map { it.first },
            )
        }

    @Test
    fun aStateShownJustAsTheDriverLostTheRoleIsReleasedAtOnce() =
        runTest {
            val driver = driverWhoMayShowStates()
            val drivers = collab.overrides.commandsFor(driver, app)
            // The Owner takes driving back while the Driver's command is on its way to the app.
            collab.drive.revoke()

            drivers.command("emu/Checkout", overlay)

            assertEquals(listOf("emu/Checkout" to overlay, "emu/Checkout" to ViewerCommand.Release), app.sent)
        }

    @Test
    fun whatTheOwnerShowsIsNeverReleasedForThem() =
        runTest {
            owner.command("emu/Checkout", overlay)
            collab.invites.create()

            assertEquals(emptyList(), releasing())
        }
}
