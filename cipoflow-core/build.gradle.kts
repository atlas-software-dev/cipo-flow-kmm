import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.vanniktech.mavenPublish)
}

group = "dev.atlassoftware.libs"
version = "2.0.0"

kotlin {
    android {
        namespace = "dev.atlassoftware.cipoflow.core"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()

        // Runs commonTest on the JVM: ./gradlew :cipoflow-core:testAndroidHostTest
        withHostTest { }

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonTest.dependencies {
            implementation(libs.kotlin.test)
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

    coordinates(group.toString(), "cipoflow-core", version.toString())


    pom {
        name = "Cipo Flow KMM library"
        description = "A Framework to low-code building apps"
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
