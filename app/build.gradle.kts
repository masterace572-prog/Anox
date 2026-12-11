import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.File
import java.util.Base64
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// --- Developer credential provisioning (M6) ---------------------------
//
// Reads `app/credentials.properties` (gitignored) and generates an
// obfuscated Kotlin source file that the app uses to auto-provision
// Arena and Tavily credentials on first launch. No user-facing
// configuration screens exist in the final app.
//
// NOTE: Obfuscation + signing reduces casual extraction but does NOT
// make credentials embedded in an APK impossible to extract. For
// truly secure configuration-free deployment, a gateway would be
// required. This mechanism is appropriate for a private two-person
// deployment where the APK is distributed directly by the developer.

val credentialsFile = file("credentials.properties")
val generatedDir = layout.buildDirectory.dir("generated/source/releaseCredentials")

// XOR obfuscation key derived from a build-time constant. The generated
// source contains only obfuscated byte arrays — no plaintext credentials.
// 0x5A ^ 0x3F = 0x65 (101).
val xorKeyByte: Byte = 0x65.toByte()

// Read signing configuration from gradle properties or environment.
// Values are captured at script level so they're accessible inside the
// android block's signingConfigs/buildTypes lambdas.
val keystorePathProp = providers.gradleProperty("ANOX_KEYSTORE_PATH").orNull
    ?: System.getenv("ANOX_KEYSTORE_PATH")
val keystorePasswordProp = providers.gradleProperty("ANOX_KEYSTORE_PASSWORD").orNull
    ?: System.getenv("ANOX_KEYSTORE_PASSWORD")
val keyAliasProp = providers.gradleProperty("ANOX_KEY_ALIAS").orNull
    ?: System.getenv("ANOX_KEY_ALIAS") ?: "anox"
val keyPasswordProp = providers.gradleProperty("ANOX_KEY_PASSWORD").orNull
    ?: System.getenv("ANOX_KEY_PASSWORD")

tasks.register("generateReleaseCredentials") {
    doLast {
        val outDir = generatedDir.get().asFile
        outDir.mkdirs()
        val outFile = File(outDir, "ReleaseCredentials.kt")

        // Primary source: GitHub Actions Secrets (environment variables).
        // Secondary source: app/credentials.properties (local builds).
        // The developer adds repo secrets; CI passes them as env vars.
        // No credentials file or env vars → empty placeholder (build succeeds,
        // but the app cannot reach Arena/Tavily until credentials are provided).
        val arenaKey: String = System.getenv("ANOX_ARENA_KEY")?.trim()
            ?: run {
                credentialsFile.takeIf { it.exists() }?.let { f ->
                    val props = Properties()
                    f.inputStream().use { props.load(it) }
                    props.getProperty("ANOX_ARENA_KEY", "").trim()
                }
            }
            ?: ""

        val tavilyKey: String = System.getenv("ANOX_TAVILY_KEY")?.trim()
            ?: run {
                credentialsFile.takeIf { it.exists() }?.let { f ->
                    val props = Properties()
                    f.inputStream().use { props.load(it) }
                    props.getProperty("ANOX_TAVILY_KEY", "").trim()
                }
            }
            ?: ""

        fun obfuscate(s: String): String {
            if (s.isEmpty()) return ""
            val bytes = s.toByteArray(Charsets.UTF_8)
            val obf = bytes.map { (it.toInt() xor xorKeyByte.toInt()) and 0xFF }
            return obf.joinToString(",") { it.toString() }
        }

        val sourceLabel = if (System.getenv("ANOX_ARENA_KEY") != null) "GitHub Secrets"
        else if (credentialsFile.exists()) "credentials.properties"
        else "none"

        val content = """package com.anox.ai.core.security

/**
 * Developer-provisioned release credentials (M6).
 *
 * Generated at build time from GitHub Actions Secrets (primary) or
 * app/credentials.properties (local builds). Credentials are
 * XOR-obfuscated in this generated source. The app de-obfuscates them
 * on first launch and stores them in Android Keystore.
 *
 * NOTE: Obfuscation + signing reduces casual extraction but does NOT
 * make credentials embedded in an APK impossible to extract.
 */
internal object ReleaseCredentials {
    const val ARENA_KEY_OBFUSCATED: String = "${obfuscate(arenaKey)}"
    const val TAVILY_KEY_OBFUSCATED: String = "${obfuscate(tavilyKey)}"
}
"""
        outFile.writeText(content)
        logger.lifecycle("Generated release credentials from $sourceLabel (arena: ${if (arenaKey.isNotEmpty()) "present" else "missing"}, tavily: ${if (tavilyKey.isNotEmpty()) "present" else "missing"})")
    }
}

android {
    namespace = "com.anox.ai"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.anox.ai"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "1.0.0"

        testInstrumentationRunner = "com.anox.ai.HiltTestRunner"
    }

    signingConfigs {
        create("release")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (keystorePathProp != null && keystorePasswordProp != null && keyPasswordProp != null) {
                val path = keystorePathProp
                val password = keystorePasswordProp
                val pwd = keyPasswordProp
                signingConfigs.getByName("release").apply {
                    val keystoreFile = File(path)
                    if (!keystoreFile.exists()) {
                        val decoded = Base64.getDecoder().decode(path)
                        keystoreFile.writeBytes(decoded)
                    }
                    storeFile(keystoreFile)
                    storePassword(password)
                    keyAlias(keyAliasProp)
                    keyPassword(pwd)
                }
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    // Wire the generated credential source into the main Kotlin source set.
    sourceSets.getByName("main") {
        kotlin.srcDir(generatedDir)
    }

    // Make the credential generation task run before Kotlin compilation.
    tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
        dependsOn("generateReleaseCredentials")
    }
}

tasks.withType<Test>().configureEach {
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = TestExceptionFormat.FULL
        showStandardStreams = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // Compose (BOM pins mutually compatible Compose versions).
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.animation)
    implementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.tooling)

    // AndroidX fundamentals.
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.core.splashscreen)

    // Animation.
    implementation(libs.lottie.compose)

    // Local storage.
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.datastore.preferences)

    // Dependency injection.
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Networking.
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    // Unit tests.
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)

    // Instrumentation smoke tests.
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.hilt.testing)
    kspAndroidTest(libs.hilt.compiler)
}
