pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }

    // Settings plugins run before Gradle creates the libs accessors.
    val foojayVersion = settingsDir.resolve("gradle/libs.versions.toml").useLines { lines ->
        lines.single { it.substringBefore('=').trim() == "foojay" }
            .substringAfter('"').substringBefore('"')
    }
    plugins {
        id("org.gradle.toolchains.foojay-resolver-convention") version foojayVersion
    }

    // Resolve the same implementation modules as the old buildscript classpath.
    // Their plugin marker POMs aren't required for offline builds.
    resolutionStrategy {
        eachPlugin {
            val version = requested.version ?: return@eachPlugin
            when (requested.id.id) {
                "com.android.application" -> useModule("com.android.tools.build:gradle:$version")
                "com.android.legacy-kapt" -> useModule("com.android.tools.build:gradle-kotlin:$version")
                "org.jetbrains.kotlin.jvm", "org.jetbrains.kotlin.plugin.parcelize" ->
                    useModule("org.jetbrains.kotlin:kotlin-gradle-plugin:$version")
                "io.github.takahirom.roborazzi" ->
                    useModule("io.github.takahirom.roborazzi:roborazzi-gradle-plugin:$version")
            }
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention")
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

rootProject.name = "Kontinuum"
include(":app", ":lint-checks")
