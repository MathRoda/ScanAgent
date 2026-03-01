plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    id("kotlin-parcelize")
    `maven-publish`
}

val sdkVersion: String = libs.versions.scanagent.get()

kotlin {
    jvmToolchain(11)
}

android {
    namespace = "dev.mathroda.scanagent"
    compileSdk = 36

    defaultConfig {
        minSdk = 28

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")

        buildConfigField("String", "SDK_VERSION", "\"$sdkVersion\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    // Core Android
    implementation(libs.androidx.core.ktx)

    // Activity
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.activity.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // CameraX
    implementation(libs.bundles.camerax)

    // MLKit
    implementation(libs.google.mlkit.barcode)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.io.mockk)
}

afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])

                groupId = "dev.mathroda"
                artifactId = "scan-agent"
                version = sdkVersion

                pom {
                    name.set("ScanAgent")
                    description.set("A barcode and QR code scanner SDK for Android, built on CameraX and ML Kit with Jetpack Compose UI.")
                    url.set("https://github.com/mathroda/ScanAgent")

                    licenses {
                        license {
                            name.set("The Apache License, Version 2.0")
                            url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        }
                    }
                    developers {
                        developer {
                            id.set("mathroda")
                            name.set("MathRoda")
                            url.set("https://github.com/mathroda")
                        }
                    }
                    scm {
                        connection.set("scm:git:git://github.com/mathroda/ScanAgent.git")
                        developerConnection.set("scm:git:ssh://github.com/mathroda/ScanAgent.git")
                        url.set("https://github.com/mathroda/ScanAgent")
                    }
                }
            }
        }
    }
}
