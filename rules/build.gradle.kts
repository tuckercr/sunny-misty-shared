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
        commonMain.dependencies {
            implementation(libs.kotlinx.serialization.json)
            api(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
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
