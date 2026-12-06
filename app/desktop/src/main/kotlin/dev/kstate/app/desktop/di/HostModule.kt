package dev.kstate.app.desktop.di

import dev.kstate.app.desktop.data.AgentTokens
import dev.kstate.app.desktop.data.DesktopSessions
import dev.kstate.app.desktop.data.OwnerCollaboration
import dev.kstate.app.desktop.data.RecordingLibrary
import dev.kstate.app.desktop.domain.AdbAvailability
import dev.kstate.app.desktop.domain.AgentAccess
import dev.kstate.app.desktop.domain.HostCommandRunner
import dev.kstate.app.desktop.domain.HostRuntime
import dev.kstate.app.desktop.domain.Sharing
import dev.kstate.app.desktop.model.HostSessionId
import dev.kstate.core.protocol.Ulid
import dev.kstate.core.session.domain.HostClock
import dev.kstate.core.session.domain.SessionEngine
import dev.kstate.feature.agent.domain.KstateAgent
import dev.kstate.feature.agent.mcp.KstateTools
import dev.kstate.host.adb.AdbLocator
import dev.kstate.host.adb.ProcessAdbClient
import dev.kstate.host.server.collab.CollabSession
import dev.kstate.host.server.collab.OverrideCleanup
import dev.kstate.host.server.collab.SessionLog
import dev.kstate.host.server.collab.ViewServer
import dev.kstate.host.server.collab.ViewerAssets
import dev.kstate.host.server.device.PortAllocator
import dev.kstate.host.server.gateway.AdbAppKeys
import dev.kstate.host.server.gateway.AppKeys
import dev.kstate.host.server.gateway.AppPairing
import dev.kstate.host.server.gateway.CommandBus
import dev.kstate.host.server.gateway.GatewayFactory
import dev.kstate.host.server.gateway.HostCommands
import dev.kstate.host.server.gateway.KtorGatewayFactory
import dev.kstate.host.tunnel.CloudflareTunnel
import dev.kstate.host.tunnel.LanTunnel
import dev.kstate.host.tunnel.NgrokTunnel
import dev.kstate.host.tunnel.TailscaleTunnel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.dsl.module
import java.nio.file.Path

fun hostModule() = module { includes(runtimeModule(), sharingModule(), agentModule()) }

/** The live session: devices, the engine, video and recording. */
private fun runtimeModule() =
    module {
        single { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
        single { HostClock.System }
        single { HostSessionId(Ulid.generate(System.currentTimeMillis())) }
        single { SessionEngine(clock = get()) }
        single { PortAllocator() }
        single { CommandBus() }
        single { HostCommands(get(), get()) }
        single { HostCommandRunner(get(), get()) }
        single<AppKeys> {
            when (val adb = get<AdbAvailability>()) {
                is AdbAvailability.Found -> AdbAppKeys(adb.adb)
                AdbAvailability.Missing -> AppKeys { _, _ -> null }
            }
        }
        single<GatewayFactory> {
            KtorGatewayFactory(
                get(),
                sessionId = get<HostSessionId>().value,
                pairing = AppPairing(get()),
                clock = get(),
                commands = get(),
            )
        }
        single {
            AdbLocator().locate()?.let { AdbAvailability.Found(ProcessAdbClient(it)) } ?: AdbAvailability.Missing
        }
        single {
            HostRuntime(
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                // The Owner's commands, and the agent's, are recorded as the Owner's: no Driver may undo them.
                commands = get<CollabSession>().overrides.commandsFor(CollabSession.OWNER_ID, get<HostCommandRunner>()),
                collaboration = get<OwnerCollaboration>(),
            )
        }
        single {
            val runtime = get<HostRuntime>()
            DesktopSessions(runtime.sessionSource, get(), runtime.videoTimelines, RecordingLibrary(), get())
        }
    }

/** Guests in a browser: who may do what, the viewer server and the tunnels. */
private fun sharingModule() =
    module {
        single { CollabSession(hostNow = get<HostClock>()::nanos) }
        single { SessionLog(get(), get()) }
        single { OverrideCleanup(get(), get<HostCommandRunner>()) }
        single { OwnerCollaboration(get(), get()) }
        single {
            val runtime = get<HostRuntime>()
            ViewServer(
                collab = get(),
                log = get(),
                inputs = runtime.deviceInputs,
                commands = get<HostCommandRunner>(),
                video = runtime.remoteVideos,
                assets = ViewerAssets.fromClasspath(),
                sessionId = get<HostSessionId>().value,
                hostNow = get<HostClock>()::nanos,
            )
        }
        single {
            Sharing(
                get<ViewServer>(),
                get(),
                listOf(NgrokTunnel(), CloudflareTunnel(), TailscaleTunnel(), LanTunnel()),
            )
        }
    }

/** An AI agent testing the app over MCP, off until the Owner turns it on. */
private fun agentModule() =
    module {
        single {
            KstateAgent(
                get<HostRuntime>().sessionSource,
                Path.of(System.getProperty("user.home"), "Documents", "Kstate", "Reports"),
            )
        }
        single {
            val agent = get<KstateAgent>()
            val tools = KstateTools(agent)
            val scope = get<CoroutineScope>()
            AgentAccess(
                tokens =
                    AgentTokens(
                        Path.of(
                            System.getProperty("user.home"),
                            "Library",
                            "Application Support",
                            "Kstate",
                            "agent-token",
                        ),
                    ),
                port = AGENT_PORT,
                serve = { token -> tools.serve(token, AGENT_PORT, KSTATE_VERSION) },
                observe = {
                    val job = scope.launch { agent.map.run() }
                    AutoCloseable { job.cancel() }
                },
            )
        }
    }

private const val AGENT_PORT = 47900
private const val KSTATE_VERSION = "0.1.0"
