plugins {
    id("com.android.application")
    // The Flutter Gradle Plugin must be applied after the Android and Kotlin Gradle plugins.
    id("dev.flutter.flutter-gradle-plugin")
}

// Camera by Truly Suite (the user asked, 2026-12-27): the One-Time Reel's
// ring camera (packages/truly_ring_camera) as an app of its own. No models,
// so no Play asset pack.
android {
    namespace = "com.trulysuite.camera"
    compileSdk = 37
    ndkVersion = flutter.ndkVersion

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    defaultConfig {
        // Camera Magic's until 2026-12-30 (the user: "so that we dont have to
        // redo this in the app store"); com.trulysuite.quickcamera before.
        applicationId = "com.trulysuite.camera"
        // Only the ABIs asked for (--target-platform), as All In One.
        val abiOf = mapOf(
            "android-arm" to "armeabi-v7a",
            "android-arm64" to "arm64-v8a",
            "android-x64" to "x86_64",
        )
        val askedAbis = (project.findProperty("target-platform") as String?)
            ?.split(",")?.mapNotNull { abiOf[it.trim()] }.orEmpty()
        if (askedAbis.isNotEmpty()) {
            ndk {
                abiFilters.clear()
                abiFilters += askedAbis
            }
        }
        // Android 7 and up, as All In One (CameraX).
        minSdk = maxOf(flutter.minSdkVersion, 24)
        targetSdk = flutter.targetSdkVersion
        versionCode = flutter.versionCode
        versionName = flutter.versionName
    }

    // The Truly release key (the user asked, 2026-10-29, for this app's
    // release, as the Hub's): one keystore for every Truly app, kept
    // outside the repo, named by the user's environment (TRULY_KEYSTORE_PATH,
    // TRULY_KEYSTORE_PASSWORD, TRULY_KEY_ALIAS, TRULY_KEY_PASSWORD, which
    // defaults to the store's). Without them the release build is signed
    // with the debug key, as before, and says so. No signature permission is
    // shared with the other Truly apps (see AndroidManifest.xml), so a key
    // of its own never stops it installing beside them.
    val releaseStore = System.getenv("TRULY_KEYSTORE_PATH")
        ?.takeIf { it.isNotBlank() && file(it).exists() }
    signingConfigs {
        if (releaseStore != null) {
            create("release") {
                storeFile = file(releaseStore)
                storePassword = System.getenv("TRULY_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("TRULY_KEY_ALIAS") ?: "truly"
                keyPassword = System.getenv("TRULY_KEY_PASSWORD")
                    ?: System.getenv("TRULY_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = if (releaseStore != null) {
                signingConfigs.getByName("release")
            } else {
                // A release build never goes out on the debug key (2026-10-29:
                // eight Play bundles were, the variable unseen and this only a
                // warning): it stops. Debug builds and flutter run still go.
                gradle.taskGraph.whenReady {
                    if (allTasks.any { it.name.contains("Release") }) {
                        throw GradleException("TRULY_KEYSTORE_PATH is not set (or its file is missing): no release build on the debug key.")
                    }
                }
                signingConfigs.getByName("debug")
            }
            // No R8 shrinking: shared_preferences_android is called from
            // Dart over JNI by name, and shrinking broke it in the Home
            // Screen (2026-10-20).
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }

    // Release lint (lintVitalAnalyzeRelease) crashes inside lint itself on
    // Kotlin scripts ("findFirCompiledSymbol only works on compiled
    // declarations", a K2 lint bug; Camera Magic's APK build of 2026-12-16
    // failed on it), so it is off; -PreleaseLint=true turns it back on.
    lint {
        checkReleaseBuilds = (project.findProperty("releaseLint") as String?) == "true"
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

flutter {
    source = "../.."
}
