package dev.kstate.buildlogic

/** Recognises Kstate's debug SDK among resolved dependencies, written as `project :path` or `group:module`. */
object KstateArtifacts {
    /** The Maven group of every published Kstate module: Maven Central's namespace for the owner's GitHub. */
    const val GROUP = "io.github.badranh"

    private val RELEASE_CLASSPATH = Regex("""(^release|Release)\w*(Runtime|Compile)Classpath$""")
    private val PUBLISHED_SDK_CORE = Regex("""^${Regex.escape(GROUP)}:sdk-core(-[a-z0-9]+)?$""")

    fun isSdkCore(component: String): Boolean =
        PUBLISHED_SDK_CORE.matches(component) || (component.startsWith("project ") && component.endsWith(":sdk-core"))

    /**
     * What a release build gets instead of [module] from [group], as `group:module:version`, or null
     * when it isn't sdk-core. A request without a version (it came from a constraint or a platform)
     * gets [fallbackVersion], the guard's own; with neither, nothing is swapped, and the release check
     * then says why the build can't go on.
     */
    fun noopFor(
        group: String,
        module: String,
        version: String,
        fallbackVersion: String?,
    ): String? {
        if (!isSdkCore("$group:$module")) return null
        val noopVersion = version.ifBlank { fallbackVersion } ?: return null
        return "$group:${module.replace("sdk-core", "sdk-noop")}:$noopVersion"
    }

    /** A release build's classpath, with or without flavors in front (`prodReleaseRuntimeClasspath`). */
    fun isReleaseClasspath(configuration: String): Boolean = RELEASE_CLASSPATH.containsMatchIn(configuration)

    /** Why a release classpath is not allowed, or null when it is clean. */
    fun releaseViolation(components: List<String>): String? {
        val offenders = components.filter(::isSdkCore)
        if (offenders.isEmpty()) return null
        return "Kstate's debug SDK (sdk-core) is in the release build's runtime classpath (${offenders.joinToString()}). " +
            "Use sdk-noop for release, or set kstateGuard { releaseUsesNoop = true } to swap it automatically."
    }
}
