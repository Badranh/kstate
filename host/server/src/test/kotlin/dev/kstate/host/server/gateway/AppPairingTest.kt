package dev.kstate.host.server.gateway

import dev.kstate.core.protocol.Hello
import dev.kstate.core.protocol.Platform
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class AppPairingTest {
    /** The device side: one key per app, made the first time it is asked for. */
    private class DeviceKeys(
        private val failFor: Set<String> = emptySet(),
    ) : AppKeys {
        val keys = mutableMapOf<String, String>()
        val asked = mutableListOf<String>()

        override suspend fun readOrCreate(
            deviceId: String,
            appId: String,
        ): String? {
            asked += appId
            if (appId in failFor) return null
            return keys.getOrPut(appId) { "key-${keys.size + 1}" }
        }
    }

    private fun hello(
        appId: String = "dev.kstate.sample",
        key: String? = null,
    ) = Hello(appId, "0.1.0", Platform.ANDROID, "16", "Pixel", "0.1.0", pairingToken = key)

    @Test
    fun anAppWithoutItsKeyGetsOneAndIsAskedToComeBackWithIt() =
        runTest {
            val device = DeviceKeys()
            val pairing = AppPairing(device)

            assertEquals(PairingCheck.Required, pairing.check("emulator-5554", hello(key = null)))
            assertEquals("key-1", device.keys["dev.kstate.sample"])
        }

    @Test
    fun anAppThatReadItsKeyIsPaired() =
        runTest {
            val pairing = AppPairing(DeviceKeys())
            pairing.check("emulator-5554", hello(key = null))

            assertEquals(PairingCheck.Paired, pairing.check("emulator-5554", hello(key = "key-1")))
        }

    @Test
    fun anAppThatAlreadyHasItsKeyIsPairedAtOnceAfterKstateRestarts() =
        runTest {
            val device = DeviceKeys().apply { keys["dev.kstate.sample"] = "key-from-last-run" }

            val check = AppPairing(device).check("emulator-5554", hello(key = "key-from-last-run"))

            assertEquals(PairingCheck.Paired, check)
        }

    @Test
    fun aKnownKeyIsCheckedWithoutTheDevice() =
        runTest {
            val device = DeviceKeys()
            val pairing = AppPairing(device)
            pairing.check("emulator-5554", hello(key = null))
            device.asked.clear()

            pairing.check("emulator-5554", hello(key = "key-1"))

            assertEquals(emptyList(), device.asked)
        }

    @Test
    fun anImpostorWithAWrongKeyIsSentAwayAndTheRealKeyStaysTheSame() =
        runTest {
            val device = DeviceKeys()
            val pairing = AppPairing(device)
            pairing.check("emulator-5554", hello(key = null))

            assertEquals(PairingCheck.Required, pairing.check("emulator-5554", hello(key = "guess")))
            assertEquals(PairingCheck.Paired, pairing.check("emulator-5554", hello(key = "key-1")))
        }

    @Test
    fun keysAreKeptPerDevice() =
        runTest {
            val pairing = AppPairing(DeviceKeys())
            pairing.check("emulator-5554", hello(key = null))

            assertEquals(PairingCheck.Required, pairing.check("emulator-5556", hello(key = "key-2")))
        }

    @Test
    fun anAppIdThatIsNotAPackageNameNeverReachesTheDevice() =
        runTest {
            val device = DeviceKeys()
            val pairing = AppPairing(device)

            listOf("dev.kstate.sample; rm -rf /", "sample", "../etc", "dev.kstate.sample'", "").forEach {
                assertIs<PairingCheck.Failed>(pairing.check("emulator-5554", hello(appId = it)), it)
            }
            assertEquals(emptyList(), device.asked)
        }

    @Test
    fun anAppTheDeviceCantGiveAKeyToFailsWithAReason() =
        runTest {
            val pairing = AppPairing(DeviceKeys(failFor = setOf("com.example.release")))

            val check = pairing.check("emulator-5554", hello(appId = "com.example.release"))

            assertIs<PairingCheck.Failed>(check)
            assertEquals(true, "com.example.release" in check.reason)
        }
}
