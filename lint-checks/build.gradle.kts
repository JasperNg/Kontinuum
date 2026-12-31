import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `java-library`
    alias(libs.plugins.kotlin.jvm)
}

// The lint JVM loads this jar separately from the app.
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    compileOnly(libs.android.lint.api)
}

tasks.jar {
    manifest {
        attributes["Lint-Registry-v2"] = "ml.docilealligator.infinityforreddit.lint.KontinuumIssueRegistry"
    }
}
