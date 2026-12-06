package dev.kstate.feature.inspector.domain

import dev.kstate.core.model.CommandOutcome
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

class EditBaseTest {
    private val started = JsonPrimitive(1)
    private val live = JsonPrimitive(2)

    @Test
    fun anUntouchedEditorFollowsTheApp() {
        assertEquals(live, EditBase.next(base = started, live = live, touched = false))
    }

    @Test
    fun onceSomethingIsTypedTheBaseStaysWhereTheEditStarted() {
        assertEquals(started, EditBase.next(base = started, live = live, touched = true))
    }

    @Test
    fun theAppMovedOnOnlyWhenTheBaseIsBehind() {
        assertEquals(true, EditBase.behind(base = started, live = live))
        assertEquals(false, EditBase.behind(base = live, live = live))
    }

    @Test
    fun aSentEditIsDoneSoTheEditorFollowsTheAppAgain() {
        // The app now shows what was sent (or what it made of it), not something that moved on.
        assertEquals(live, EditBase.afterSend(base = started, live = live, outcome = CommandOutcome.Ok))
    }

    @Test
    fun aRefusedOrLostEditKeepsWhatWasTyped() {
        val refused = CommandOutcome.Refused("no", "/count")
        assertEquals(started, EditBase.afterSend(base = started, live = live, outcome = refused))
        assertEquals(started, EditBase.afterSend(base = started, live = live, outcome = CommandOutcome.TimedOut))
    }
}
