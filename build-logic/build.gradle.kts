plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.gradle.kotlin)
    implementation(libs.gradle.kotlin.compose)
    implementation(libs.gradle.kotlin.serialization)
    implementation(libs.gradle.compose)
    implementation(libs.gradle.android)
    implementation(libs.gradle.detekt)
    implementation(libs.gradle.ktlint)
    implementation(libs.gradle.bcv)
    implementation(libs.gradle.maven.publish)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test { useJUnitPlatform() }

// The guard swaps sdk-core for sdk-noop at its own version when a request has none; see GuardPlugin.
// A resource, not the jar's manifest: Gradle repackages plugin jars and the manifest's version is lost.
val guardVersion =
    tasks.register<WriteProperties>("guardVersion") {
        destinationFile = layout.buildDirectory.file("generated/guard/kstate-guard.properties")
        property("version", libs.versions.kstate)
    }
sourceSets.main {
    resources.srcDir(guardVersion.map { it.destinationFile.get().asFile.parentFile })
}

gradlePlugin {
    plugins {
        register("lint") {
            id = "kstate.lint"
            implementationClass = "dev.kstate.buildlogic.LintPlugin"
        }
        register("kmpLibrary") {
            id = "kstate.kmp-library"
            implementationClass = "dev.kstate.buildlogic.KmpLibraryPlugin"
        }
        register("kmpAndroidLibrary") {
            id = "kstate.kmp-android-library"
            implementationClass = "dev.kstate.buildlogic.KmpAndroidLibraryPlugin"
        }
        register("kmpWeb") {
            id = "kstate.kmp-web"
            implementationClass = "dev.kstate.buildlogic.KmpWebPlugin"
        }
        register("kmpSdk") {
            id = "kstate.kmp-sdk"
            implementationClass = "dev.kstate.buildlogic.KmpSdkPlugin"
        }
        register("compose") {
            id = "kstate.compose"
            implementationClass = "dev.kstate.buildlogic.ComposePlugin"
        }
        register("jvmLibrary") {
            id = "kstate.jvm-library"
            implementationClass = "dev.kstate.buildlogic.JvmLibraryPlugin"
        }
        register("guard") {
            id = "dev.kstate.guard"
            implementationClass = "dev.kstate.buildlogic.GuardPlugin"
        }
        register("jvmApp") {
            id = "kstate.jvm-app"
            implementationClass = "dev.kstate.buildlogic.JvmAppPlugin"
        }
    }
}
