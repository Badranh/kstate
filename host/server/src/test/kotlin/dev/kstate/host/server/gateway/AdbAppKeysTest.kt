package dev.kstate.host.server.gateway

import dev.kstate.host.adb.AdbDeviceTools
import dev.kstate.host.adb.AdbException
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AdbAppKeysTest {
    private class Shell(
        private val output: () -> String,
    ) : AdbDeviceTools {
        val commands = mutableListOf<Pair<String, String>>()

        override suspend fun shell(
            serial: String,
            command: String,
        ): String {
            commands += serial to command
            return output()
        }

        override suspend fun push(
            serial: String,
            local: File,
            remote: String,
        ) = error("not used")

        override suspend fun forward(
            serial: String,
            hostPort: Int,
            deviceSocket: String,
        ) = error("not used")

        override suspend fun removeForward(
            serial: String,
            hostPort: Int,
        ) = error("not used")

        override fun shellCommand(
            serial: String,
            command: String,
        ) = error("not used")
    }

    @Test
    fun theKeyIsReadAsTheAppItself() =
        runTest {
            val shell = Shell { "0123456789abcdef0123456789abcdef\n" }

            val key = AdbAppKeys(shell).readOrCreate("emulator-5554", "dev.kstate.sample")

            assertEquals("0123456789abcdef0123456789abcdef", key)
            val (serial, command) = shell.commands.single()
            assertEquals("emulator-5554", serial)
            assertTrue(command.startsWith("run-as dev.kstate.sample "), command)
        }

    @Test
    fun anAppRunAsRefusesHasNoKey() =
        runTest {
            val shell = Shell { "run-as: package not debuggable: com.example.release\n" }

            assertNull(AdbAppKeys(shell).readOrCreate("emulator-5554", "com.example.release"))
        }

    @Test
    fun aFailingAdbMeansNoKey() =
        runTest {
            val shell = Shell { throw AdbException("adb shell failed: device offline") }

            assertNull(AdbAppKeys(shell).readOrCreate("emulator-5554", "dev.kstate.sample"))
        }
}
