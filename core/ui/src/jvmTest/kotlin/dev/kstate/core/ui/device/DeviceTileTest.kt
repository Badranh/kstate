package dev.kstate.core.ui.device

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kstate.core.data.DeviceScreen
import dev.kstate.core.designsystem.theme.KstateTheme
import dev.kstate.core.model.TouchPhase
import dev.kstate.core.model.VideoFrame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class DeviceTileTest {
    private class Widths : DeviceScreen {
        val asked = mutableListOf<Int>()
        val decoded = mutableListOf<Int>()
        override val frames = MutableStateFlow<VideoFrame?>(null)

        /** Like the real decoder: a paused picture comes out at the width last asked for. */
        override fun frameAt(hostTs: Long): VideoFrame {
            val width = asked.lastOrNull() ?: FIRST_WIDTH
            decoded += width
            return VideoFrame(width, width * 2, ByteArray(width * width * 2 * 4), hostTs = hostTs)
        }

        override fun setOutputWidth(width: Int) {
            asked += width
        }

        override fun touch(
            phase: TouchPhase,
            x: Float,
            y: Float,
        ) = Unit

        override fun scroll(
            x: Float,
            y: Float,
            horizontal: Float,
            vertical: Float,
        ) = Unit

        override fun key(
            keycode: Int,
            metaState: Int,
        ) = Unit

        override fun text(text: String) = Unit
    }

    private fun frame(
        width: Int,
        height: Int,
    ) = VideoFrame(width, height, ByteArray(width * height * 4), hostTs = 0)

    /** The decoder is only told a width, so a device that turns needs the tile to ask again. */
    @Test
    fun aDeviceTurnedOnItsSideIsAskedForAtItsNewWidth() =
        runComposeUiTest {
            // The tile shows live pictures once per display frame, forever: step the clock by hand.
            mainClock.autoAdvance = false
            val screen = Widths()
            screen.frames.value = frame(90, 200)
            setContent { KstateTheme { DeviceTile(screen, pausedAt = null, Modifier.size(800.dp, 400.dp)) } }
            mainClock.advanceTimeBy(SETTLE)
            val upright = screen.asked.last()

            screen.frames.value = frame(200, 90)
            mainClock.advanceTimeBy(SETTLE)

            val onItsSide = screen.asked.last()
            assertTrue(onItsSide > 2 * upright, "asked for $onItsSide wide on its side, $upright upright")
        }

    /** A paused picture is decoded once; made bigger or smaller, the tile needs it decoded again. */
    @Test
    fun aPausedPictureIsDecodedAgainAtTheTilesNewWidth() =
        runComposeUiTest {
            val screen = Widths()
            var height by mutableStateOf(400.dp)
            setContent { KstateTheme { DeviceTile(screen, pausedAt = 1L, Modifier.size(800.dp, height)) } }
            waitForIdle()
            val before = screen.asked.last()

            height = 800.dp
            waitForIdle()

            val after = screen.asked.last()
            assertTrue(after > before, "asked for $after wide after growing, $before before")
            assertEquals(after, screen.decoded.last(), "the picture shown was decoded at ${screen.decoded}")
        }

    private companion object {
        const val SETTLE = 160L
        const val FIRST_WIDTH = 100
    }
}
