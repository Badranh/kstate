package dev.kstate.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals

class KstateArtifactsTest {
    @Test
    fun recognisesTheSdkCoreProjectAndItsPublishedArtifacts() {
        assertEquals(
            listOf(true, true, true, true),
            listOf(
                KstateArtifacts.isSdkCore("project :sdk:sdk-core"),
                KstateArtifacts.isSdkCore("io.github.badranh:sdk-core"),
                KstateArtifacts.isSdkCore("io.github.badranh:sdk-core-android"),
                KstateArtifacts.isSdkCore("io.github.badranh:sdk-core-jvm"),
            ),
        )
    }

    @Test
    fun leavesTheNoopAndEverythingElseAlone() {
        assertEquals(
            listOf(false, false, false, false),
            listOf(
                KstateArtifacts.isSdkCore("project :sdk:sdk-noop"),
                KstateArtifacts.isSdkCore("io.github.badranh:sdk-noop-android"),
                KstateArtifacts.isSdkCore("io.github.badranh:adapter-orbit"),
                KstateArtifacts.isSdkCore("com.example:sdk-core"),
            ),
        )
    }

    @Test
    fun explainsWhichDependencyBroughtItIn() {
        assertEquals(
            "Kstate's debug SDK (sdk-core) is in the release build's runtime classpath (project :sdk:sdk-core). " +
                "Use sdk-noop for release, or set kstateGuard { releaseUsesNoop = true } to swap it automatically.",
            KstateArtifacts.releaseViolation(listOf("project :sample:shared", "project :sdk:sdk-core")),
        )
        assertEquals(null, KstateArtifacts.releaseViolation(listOf("project :sdk:sdk-noop")))
    }

    @Test
    fun aReleaseGetsTheNoopAtTheVersionAskedFor() {
        assertEquals(
            "io.github.badranh:sdk-noop-android:0.1.0",
            KstateArtifacts.noopFor(GROUP, "sdk-core-android", version = "0.1.0", fallbackVersion = "9.9.9"),
        )
    }

    @Test
    fun withNoVersionAskedForTheGuardsOwnVersionIsUsed() {
        // A version from a constraint or a platform isn't on the request, and sdk-noop has none of its own.
        assertEquals(
            "io.github.badranh:sdk-noop:0.1.0",
            KstateArtifacts.noopFor(GROUP, "sdk-core", version = "", fallbackVersion = "0.1.0"),
        )
    }

    @Test
    fun withNoVersionAtAllNothingIsSwappedSoTheReleaseCheckSaysWhy() {
        assertEquals(null, KstateArtifacts.noopFor(GROUP, "sdk-core", version = "", fallbackVersion = null))
    }

    @Test
    fun onlySdkCoreIsSwapped() {
        assertEquals(null, KstateArtifacts.noopFor(GROUP, "adapter-orbit", version = "0.1.0", fallbackVersion = null))
        assertEquals(null, KstateArtifacts.noopFor("com.example", "sdk-core", version = "1.0", fallbackVersion = null))
    }

    @Test
    fun everyReleaseClasspathIsSwappedFlavoredOrNot() {
        val names =
            listOf(
                "releaseRuntimeClasspath",
                "releaseCompileClasspath",
                "prodReleaseRuntimeClasspath",
                "freeProdReleaseCompileClasspath",
            )
        assertEquals(names.map { true }, names.map(KstateArtifacts::isReleaseClasspath))
    }

    @Test
    fun debugClasspathsKeepTheSdk() {
        val names = listOf("debugRuntimeClasspath", "prodDebugCompileClasspath", "releaseNotes", "kotlinClasspath")
        assertEquals(names.map { false }, names.map(KstateArtifacts::isReleaseClasspath))
    }

    private companion object {
        const val GROUP = KstateArtifacts.GROUP
    }
}
