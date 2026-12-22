import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ktlint)
    `maven-publish`
}

group = "com.fangjet.sunnymisty"
// The release workflow passes -PrulesVersion=1.2.3; local builds are a snapshot.
version = providers.gradleProperty("rulesVersion").getOrElse("0.1.0-SNAPSHOT")

// RulesVersion.NAME, from the version being built, so each app can log the rules it runs.
val generateRulesVersion by tasks.registering {
    val outputDir = layout.buildDirectory.dir("generated/rulesVersion/kotlin")
    val rulesVersion = version.toString()
    inputs.property("rulesVersion", rulesVersion)
    outputs.dir(outputDir)
    doLast {
        val file = outputDir.get().file("com/fangjet/weather/domain/RulesVersion.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package com.fangjet.weather.domain
            |
            |/** The shared rules' version, from the build, so each app can log which one it runs. */
            |object RulesVersion {
            |    const val NAME = "$rulesVersion"
            |}
            |
            """.trimMargin(),
        )
    }
}

kotlin {
    // The Android app uses the JVM build: the rules need nothing from Android.
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    // Apple silicon only: the Macs and CI runners are arm64.
    val xcframework = XCFramework("SunnyMistyRules")
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "SunnyMistyRules"
            isStatic = true
            binaryOption("bundleId", "com.fangjet.sunnymisty.rules")
            xcframework.add(this)
        }
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(generateRulesVersion)
        }
        commonMain.dependencies {
            implementation(libs.kotlinx.serialization.json)
            api(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

ktlint {
    filter {
        exclude { it.file.path.contains("/build/generated/") }
    }
}

// Published to GitHub Packages, which the Android app reads (with a token that can read packages).
publishing {
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/tuckercr/sunny-misty-shared")
            credentials {
                username = System.getenv("GITHUB_ACTOR")
                password = System.getenv("GITHUB_TOKEN")
            }
        }
    }
}
