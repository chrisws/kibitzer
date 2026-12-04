import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jmailen.kotlinter") version("5.7.0")
}

// Load signing config from local.properties
fun localProp(key: String): String {
    val file = rootProject.file("local.properties")
    if (!file.exists()) return ""
        return file.readLines().firstOrNull { it.startsWith("$key=") }?.substringAfter("=") ?: ""
}

android {
    namespace = "com.kibitzer"
    compileSdk = 37

    signingConfigs {
        create("release") {
            storeFile = file(localProp("storeFile"))
            storePassword = localProp("storePassword")
            keyAlias = localProp("keyAlias")
            keyPassword = localProp("keyPassword")
        }
    }

    defaultConfig {
        applicationId = "com.kibitzer"
        minSdk = 24
        targetSdk = 37
        versionCode = 4
        versionName = "0.4.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
    compileSdkMinor = 2
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

tasks.register<JavaExec>("train") {
    val testTask = tasks.named("testDebugUnitTest", Test::class.java).get()
    classpath = testTask.classpath
    mainClass.set("com.kibitzer.game.TrainMainKt")
}

dependencies {
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("com.google.android.material:material:1.14.0")
    implementation("androidx.compose.ui:ui:1.13.0")
    implementation("androidx.compose.ui:ui-tooling-preview:1.13.0")
    implementation("androidx.compose.foundation:foundation:1.13.0")
    implementation("androidx.compose.material3:material3:1.5.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("com.google.code.gson:gson:2.15.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    debugImplementation("androidx.compose.ui:ui-tooling:1.13.0")
}
