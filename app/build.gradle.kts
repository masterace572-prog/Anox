import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.File

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// --- Developer credential provisioning (M6) -----------------------------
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
val xorKey = 0x5A.toByte() xor 0x3F.toByte()

tasks.register<org.gradle.api.DefaultTask>("generateReleaseCredentials") {
    val outDir = generatedDir.get().asFile
    outDir.mkdirs()
    val outFile = File(outDir, "ReleaseCredentials.kt")

    inputs.file(credentialsFile)
    outputs.file(outFile)

    doLast {
        if (!credentialsFile.exists()) {
            // No credentials file: generate an empty placeholder so the
            // build succeeds. The app will show a clear error if no
            // credentials are available.
            outFile.writeText(
                """package com.anox.ai.core.security

/**
 * Developer-provisioned release credentials (M6).
 *
 * No credentials.properties file was found at build time.
 * The app will not be able to reach Arena or Tavily until the
 * developer provides credentials and rebuilds.
 */
internal object ReleaseCredentials {
    const val ARENA_KEY_OBFUSCATED: String = ""
    const val TAVILY_KEY_OBFUSCATED: String = ""
}
"""
            )
            logger.warn("No credentials.properties found — release will have no credentials.")
            return@doLast
        }

        val props = java.util.Properties()
        credentialsFile.inputStream().use { props.load(it) }
        val arenaKey = props.getProperty("ANOX_ARENA_KEY", "").trim()
        val tavilyKey = props.getProperty("ANOX_TAVILY_KEY", "").trim()

        fun obfuscate(s: String): String {
            if (s.isEmpty()) return ""
            val bytes = s.toByteArray(Charsets.UTF_8)
            val obf = bytes.map { it xor xorKey }
            return obf.joinToString(",") { (it.toInt() and 0xFF).toString() }
        }

        val content = """package com.anox.ai.core.security

/**
 * Developer-provisioned release credentials (M6).
 *
 * Generated at build time from app/credentials.properties (gitignored).
 * Credentials are XOR-obfuscated in this generated source. The app
 * de-obfuscates them on first launch and stores them in Android Keystore.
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
        logger.lifecycle("Generated release credentials (arena: ${if (arenaKey.isNotEmpty()) "present" else "missing"}, tavily: ${if (tavilyKey.isNotEmpty()) "present" else "missing"})")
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

    // --- Release signing (M6) ---
    // Signing material is provided via GitHub Actions Secrets or local
    // gradle.properties. The keystore file itself is never committed.
    signingConfigs {
        create("release") {
            // Read from gradle.properties (local) or environment variables
            // (CI). The keystore path and passwords are never in source.
            val keystorePath = providers.gradleProperty("ANOX_KEYSTORE_PATH")
                .orNull ?: System.getenv("ANOX_KEYSTORE_PATH")
            val keystorePassword = providers.gradleProperty("ANOX_KEYSTORE_PASSWORD")
                .orNull ?: System.getenv("ANOX_KEYSTORE_PASSWORD")
            val keyAlias = providers.gradleProperty("ANOX_KEY_ALIAS")
                .orNull ?: System.getenv("ANOX_KEY_ALIAS") ?: "anox"
            val keyPassword = providers.gradleProperty("ANOX_KEY_PASSWORD")
                .orNull ?: System.getenv("ANOX_KEY_PASSWORD")

            if (keystorePath != null && keystorePassword != null && keyPassword != null) {
                // Decode base64 keystore if provided via CI secret
                val keystoreFile = File(keystorePath)
                if (!keystoreFile.exists()) {
                    // Try base64-decoded from env
                    val decoded = java.util.Base64.getDecoder().decode(keystorePath)
                    keystoreFile.writeBytes(decoded)
                }
                storeFile(keystoreFile)
                storePassword(keystorePassword)
                keyAlias(keyAlias)
                keyPassword(keyPassword)
            }
        }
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
            // Use release signing only when signing material is available.
            // If not provided, the build produces an unsigned APK.
            signingConfig = if (
                providers.gradleProperty("ANOX_KEYSTORE_PATH").isPresent ||
                System.getenv("ANOX_KEYSTORE_PATH") != null
            ) {
                signingConfigs.getByName("release")
            } else {
                null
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
