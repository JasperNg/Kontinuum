import com.android.build.api.artifact.ArtifactTransformationRequest
import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.FilterConfiguration
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.StandardCopyOption
import java.util.Properties
import javax.inject.Inject
import org.gradle.process.ExecOperations
import org.gradle.workers.WorkAction
import org.gradle.workers.WorkParameters
import org.gradle.workers.WorkerExecutor
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.android.legacy.kapt)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
    alias(libs.plugins.dependencyUpdates)
    alias(libs.plugins.githubRelease)
    alias(libs.plugins.spotless)
    alias(libs.plugins.allure)
}

// Pin both the multiplatform modules and their Android implementations.
val adaptiveModules = (libs.bundles.adaptive.get() + libs.bundles.adaptiveAndroid.get())
    .map { "${it.module}:${it.version}" }
configurations.configureEach {
    exclude(module = "httpclient")
    resolutionStrategy.force(adaptiveModules)
}

fun loadLocalProperties(name: String): Properties? {
    val source = rootProject.file(name)
    if (!source.isFile) return null
    return Properties().apply { source.inputStream().use { load(it) } }
}

val eventBusIndex = "ml.docilealligator.infinityforreddit.EventBusIndex"
val testProperties = loadLocalProperties("test.properties")

android {
    namespace = "ml.docilealligator.infinityforreddit"
    compileSdk { version = release(37) }

    defaultConfig {
        applicationId = "io.github.jasperng.kontinuum"
        minSdk = 24
        targetSdk { version = release(36) }
        versionCode = 238
        versionName = "8.4.1.1-alpha.2"

        javaCompileOptions.annotationProcessorOptions.argument("eventBusIndex", eventBusIndex)
        testInstrumentationRunner = "com.kaspersky.kaspresso.runner.KaspressoRunner"
        // APIKeysTest needs a non-default, 22-character ID to enable the dialog's OK button.
        testInstrumentationRunnerArguments["REDDIT_CLIENT_ID"] =
            testProperties?.getProperty("REDDIT_CLIENT_ID").orEmpty().ifEmpty { "TestClientId0000000000" }
    }

    val releaseSigning = loadLocalProperties("keystore.properties")?.let { keys ->
        signingConfigs.create("release") {
            keyAlias = keys.getProperty("keyAlias")
            keyPassword = keys.getProperty("keyPassword")
            storeFile = file(keys.getProperty("storeFile"))
            storePassword = keys.getProperty("storePassword")
        }
    }

    buildTypes {
        val releaseType = getByName("release") {
            signingConfig = releaseSigning
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            resValue("string", "app_name", "Kontinuum")
        }
        create("minifiedRelease") {
            initWith(releaseType)
            isMinifyEnabled = true
            isShrinkResources = true
        }
        create("beta") {
            initWith(releaseType)
            applicationIdSuffix = ".beta"
            // The launcher label comes from src/beta/res/values/strings.xml.
        }
        getByName("debug") {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            resValue("string", "app_name", "Kontinuum Debug")
        }
    }

    bundle.language.enableSplit = false

    splits {
        abi {
            isEnable = true
            reset()
            include("armeabi-v7a", "arm64-v8a")
            isUniversalApk = false
        }
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
        compose = true
        resValues = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_24
        targetCompatibility = JavaVersion.VERSION_24
        // BackupSettings uses java.time on API 24 and 25.
        isCoreLibraryDesugaringEnabled = true
    }

    testOptions {
        animationsDisabled = true
        unitTests {
            isReturnDefaultValues = true
            isIncludeAndroidResources = true
            all { test ->
                test.useJUnitPlatform()
                // Mockito attaches its agent and Robolectric loads native graphics in the test JVM.
                test.jvmArgs("-XX:+EnableDynamicAgentLoading", "--enable-native-access=ALL-UNNAMED")
                test.maxHeapSize = "4g"
            }
        }
    }

    lint {
        // The baseline is local and gitignored. A fresh checkout should check every issue.
        baseline = file("lint-baseline.xml").takeIf { it.isFile }
        disable += setOf("MissingTranslation", "LogNotTimber")
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_24)
    }
}

// EventBus requires annotation processing. Share the same KAPT pipeline with Room, Dagger and Glide.
kapt {
    correctErrorTypes = true
    arguments {
        arg("eventBusIndex", eventBusIndex)
    }
}

loadLocalProperties("github.properties")?.let { github ->
    val versionName = android.defaultConfig.versionName ?: "default-version"
    val beta = providers.environmentVariable("RELEASE_VARIANT").orNull == "beta"
    val variant = if (beta) "beta" else "release"
    val notes = providers.gradleProperty("releaseNotes")
        .orElse(providers.environmentVariable("RELEASE_NOTES"))
        .getOrElse("").trim().ifEmpty { "Automated release of version $versionName" }
    val apks = fileTree(layout.buildDirectory.dir("outputs/apk/$variant")) {
        include("*.apk")
    }

    githubRelease {
        setToken(github.getProperty("githubToken"))
        owner.set("JasperNg")
        repo.set("Kontinuum")
        tagName.set(versionName)
        targetCommitish.set("main")
        releaseName.set("Release $versionName")
        body.set(notes)
        draft.set(false)
        prerelease.set(true)
        overwrite.set(false)
        releaseAssets.from(apks)
    }
}

allure {
    adapter {
        // The default weaver cannot read Java 25 class files.
        aspectjVersion.set(libs.versions.aspectj)
    }
}

dependencies {
    lintChecks(project(":lint-checks"))

    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.cardview)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.constraintlayoutCompose)
    implementation(libs.androidx.legacy)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.core)
    implementation(libs.bundles.lifecycle)
    implementation(libs.bundles.paging)
    implementation(libs.androidx.preference)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.webkit)
    implementation(libs.bundles.room)
    kapt(libs.androidx.room.compiler)
    implementation(libs.androidx.viewpager2)
    implementation(libs.androidx.work)
    implementation(libs.material)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.bundles.media3)

    implementation(libs.javax.annotation)
    implementation(libs.jsr305)
    implementation(libs.bundles.retrofit)
    implementation(libs.okhttp)
    implementation(libs.dagger.runtime)
    kapt(libs.dagger.compiler)
    compileOnly(libs.android.viewbinding)
    implementation(libs.eventbus.runtime)
    kapt(libs.eventbus.processor)
    implementation(libs.gson)
    implementation(libs.zip4j)
    implementation(libs.commons.io)
    implementation(libs.crashy)

    implementation(libs.glide.core)
    kapt(libs.glide.compiler)
    implementation(libs.glide.transformations)
    implementation(libs.glide.compose)
    implementation(libs.aspectRatioImageView)
    implementation(libs.gifDrawable)
    implementation(libs.glide.apng)
    implementation(libs.bundles.bigImageViewer)

    implementation(libs.bundles.markwon)
    implementation(libs.commonmark.tables)
    implementation(libs.betterLinkMovement)
    implementation(libs.lottie)
    implementation(libs.hauler)
    implementation(libs.flowLayout)
    implementation(libs.fastScroll)
    implementation(libs.zoomLayout)
    implementation(libs.androidx.splashscreen)
    implementation(libs.giphy)
    implementation(libs.zxing)
    implementation(libs.qrGenerator)

    coreLibraryDesugaring(libs.desugar)

    implementation(platform(libs.compose.bom))
    androidTestImplementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.preview)
    debugImplementation(libs.compose.tooling)
    debugImplementation(libs.compose.test.manifest)
    implementation(libs.bundles.adaptive)
    implementation(libs.androidx.activityCompose)
    implementation(libs.compose.livedata)
    implementation(libs.coroutines.android)

    // Jupiter and JUnit 4 Robolectric tests share the JUnit Platform.
    testImplementation(platform(libs.allure.bom))
    testImplementation(libs.allure.junit5)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter.api)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testImplementation(libs.junit4)
    testRuntimeOnly(libs.junit.vintage)
    testImplementation(libs.robolectric)
    testImplementation(libs.bundles.roborazzi)
    testImplementation(libs.mockito.core)
    testImplementation(libs.mockito.kotlin)
    // Keep Mockito's inline mock maker compatible with Java 25 bytecode.
    testImplementation(libs.bundles.byteBuddy)
    testImplementation(libs.androidx.archTesting)

    androidTestImplementation(libs.bundles.androidTest)
    androidTestImplementation(libs.compose.test.junit4)
    androidTestImplementation(libs.mockwebserver)
    androidTestImplementation(libs.bundles.kaspresso)
    androidTestUtil(libs.androidx.test.orchestrator)
}

spotless {
    kotlin {
        target("src/**/*.kt")
        leadingTabsToSpaces(4)
        trimTrailingWhitespace()
    }
    kotlinGradle {
        target("*.gradle.kts")
        leadingTabsToSpaces(4)
        trimTrailingWhitespace()
    }
    format("xml") {
        target("src/**/*.xml")
        leadingTabsToSpaces(4)
        trimTrailingWhitespace()
    }
    format("misc") {
        target("**/*.md", "**/.gitignore")
        targetExclude("build/**")
        leadingTabsToSpaces(4)
        trimTrailingWhitespace()
    }
}

interface CopyApkParameters : WorkParameters {
    val inputApkFile: RegularFileProperty
    val outputApkFile: RegularFileProperty
}

abstract class CopyApkWorkAction : WorkAction<CopyApkParameters> {
    override fun execute() {
        Files.copy(
            parameters.inputApkFile.get().asFile.toPath(),
            parameters.outputApkFile.get().asFile.toPath(),
            StandardCopyOption.REPLACE_EXISTING,
        )
    }
}

abstract class RenameApksTask @Inject constructor(
    private val workerExecutor: WorkerExecutor,
    private val execOps: ExecOperations,
) : DefaultTask() {
    @get:InputDirectory
    abstract val apkFolder: DirectoryProperty

    @get:OutputDirectory
    abstract val outFolder: DirectoryProperty

    @get:Internal
    abstract val transformationRequest: Property<ArtifactTransformationRequest<RenameApksTask>>

    @get:Internal
    abstract val repoRoot: DirectoryProperty

    // Read tracked changes at execution time so configuration cache reuse cannot freeze the suffix.
    private fun gitDirtySuffix(): String = try {
        val stdout = ByteArrayOutputStream()
        val result = execOps.exec {
            workingDir(repoRoot.get().asFile)
            commandLine("git", "status", "--porcelain", "--untracked-files=no")
            standardOutput = stdout
            errorOutput = ByteArrayOutputStream()
            isIgnoreExitValue = true
        }
        if (result.exitValue == 0 && stdout.toString().isNotBlank()) "-dirty" else ""
    } catch (_: Exception) {
        // Git may be unavailable in a source archive.
        ""
    }

    @TaskAction
    fun rename() {
        // Older versions must not get included in the next GitHub release.
        outFolder.get().asFile.listFiles()?.filter { it.extension == "apk" }?.forEach { it.delete() }
        val dirty = gitDirtySuffix()
        transformationRequest.get().submit(
            this,
            workerExecutor.noIsolation(),
            CopyApkWorkAction::class.java,
        ) { artifact, outputLocation, params ->
            val abi = artifact.filters.find { it.filterType == FilterConfiguration.FilterType.ABI }
            val abiPart = abi?.let { "-${it.identifier}" }.orEmpty()
            val name = "kontinuum$abiPart-${artifact.versionName}$dirty.apk"
            params.inputApkFile.set(File(artifact.outputFile))
            params.outputApkFile.set(outputLocation.file(name))
            params.outputApkFile.get().asFile
        }
    }
}

androidComponents {
    onVariants { variant ->
        val variantName = variant.name.replaceFirstChar { it.uppercaseChar() }
        val rename = tasks.register<RenameApksTask>("rename${variantName}Apks") {
            repoRoot.set(rootProject.layout.projectDirectory)
            outputs.upToDateWhen { false }
        }
        val request = variant.artifacts.use(rename)
            .wiredWithDirectories(RenameApksTask::apkFolder, RenameApksTask::outFolder)
            .toTransformMany(SingleArtifact.APK)
        rename.configure { transformationRequest.set(request) }
    }
}

// Run on one device with adb install -r to preserve the signed-in account.
val deviceTests = tasks.register<Exec>("deviceTests") {
    group = "verification"
    description = "Runs the required instrumented tests on one connected device."
    dependsOn("assembleDebug", "assembleDebugAndroidTest")
    workingDir(rootDir)
    commandLine("./scripts/run-device-tests.sh")
    environment("ANDROID_SERIAL", providers.environmentVariable("ANDROID_SERIAL").getOrElse(""))
}

val verifyShippedSubredditLists = tasks.register("verifyShippedSubredditLists") {
    group = "verification"
    description = "Checks that both subreddit lists are available to package in the APK."
    outputs.upToDateWhen { false }

    // Capture only files in the action. Check the symlinks on every run, including cache hits.
    val checkout = rootDir.parentFile.resolve("subreddit-lists")
    val lists = listOf("subreddits-sfw.txt", "subreddits-nsfw.txt").map {
        file("src/main/assets/random_subreddits/$it")
    }
    doLast {
        val problems = lists.mapNotNull { list ->
            val path = list.toPath()
            when {
                !Files.exists(path, LinkOption.NOFOLLOW_LINKS) -> "$list -- not present"
                !Files.exists(path) && Files.isSymbolicLink(path) ->
                    "$list -- dangling symlink to ${Files.readSymbolicLink(path)}"
                !list.isFile || !list.canRead() -> "$list -- unreadable"
                list.length() == 0L -> "$list -- empty"
                else -> null
            }
        }
        if (problems.isNotEmpty()) {
            throw GradleException(
                "The subreddit-name lists that ship in the APK are not readable:\n" +
                    problems.joinToString("\n") { "  $it" } +
                    "\n\nThey are symlinks into a sibling checkout. Clone it and build again:\n" +
                    "  git clone https://github.com/cygnusx-1-org/subreddit-lists.git $checkout\n",
            )
        }
    }
}

// Also guard assemble, install, bundle and instrumented builds that bypass check.
tasks.matching { it.name.startsWith("merge") && it.name.endsWith("Assets") }.configureEach {
    dependsOn(verifyShippedSubredditLists)
}

tasks.named("check") {
    dependsOn("verifyRoborazziDebug", verifyShippedSubredditLists)
    if (providers.gradleProperty("skipDeviceTests").orNull != "true") {
        dependsOn(deviceTests)
    }
}
