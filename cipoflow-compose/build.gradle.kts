import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.vanniktech.mavenPublish)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.plugin.compose)
}

group = "dev.atlassoftware.libs"
version = "2.0.0"

kotlin {
    android {
        namespace = "dev.atlassoftware.cipoflow.compose"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()

        withHostTest { }

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        androidMain.dependencies {
            implementation(libs.coil.network.okhttp)
        }
        iosMain.dependencies {
            // Coil 3 has no network fetcher by default: iOS uses Ktor + Darwin engine
            implementation(libs.coil.network.ktor3)
            implementation(libs.ktor.client.darwin)
        }
        commonMain.dependencies {
            // Core types (ScreenDefinition, Action, DSL) are part of this module's public API
            api(project(":cipoflow-core"))

            // Compose dependencies
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.material3)
            api(libs.compose.ui)
            implementation(libs.compose.material.icons.core)

            // Navigation Compose
            api(libs.navigation.compose)

            // Coil
            api(libs.coil.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

mavenPublishing {
    publishToMavenCentral()
    // Sign only when the key is available (CI sets ORG_GRADLE_PROJECT_signingInMemoryKey),
    // so publishToMavenLocal works on dev machines
    if (providers.gradleProperty("signingInMemoryKey").isPresent) {
        signAllPublications()
    }
    coordinates(group.toString(), "cipoflow-compose", version.toString())
    pom {
        name = "Cipo Flow compose KMM library"
        description = "A Framework to low-code building apps, with compose support"
        inceptionYear = "2025"
        url = "https://github.com/atlas-software-dev/cipo-flow-kmm"
        licenses {
            license {
                name = "The Apache License, Version 2.0"
                url = "http://www.apache.org/licenses/LICENSE-2.0.txt"
                distribution = "http://www.apache.org/licenses/LICENSE-2.0.txt"
            }
        }
        developers {
            developer {
                id = "albertklik"
                name = "Paulo Figueiro"
                url = "albertklik.github.io"
            }
        }
        scm {
            url = "https://github.com/atlas-software-dev/cipo-flow-kmm"
            connection = "scm:git:git://github.com:atlas-software-dev/cipo-flow-kmm.git"
            developerConnection = "scm:git:ssh://git@github.com/atlas-software-dev/cipo-flow-kmm.git"
        }
    }
}
