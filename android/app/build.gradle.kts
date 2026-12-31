plugins {
    id("com.android.application")
    // The Flutter Gradle Plugin must be applied after the Android and Kotlin Gradle plugins.
    id("dev.flutter.flutter-gradle-plugin")
}

val keystoreFile = System.getenv("KEYSTORE_FILE")?.trim().orEmpty()
val keystorePassword = System.getenv("KEYSTORE_PASSWORD")?.trim().orEmpty()
val keystoreAlias = System.getenv("KEY_ALIAS")?.trim().orEmpty()
val keystoreKeyPassword = System.getenv("KEY_PASSWORD")?.trim().orEmpty()
val hasReleaseSigning = keystoreFile.isNotEmpty() &&
    keystorePassword.isNotEmpty() &&
    keystoreAlias.isNotEmpty() &&
    keystoreKeyPassword.isNotEmpty()

android {
    namespace = "com.kus.jiwei"
    compileSdk = flutter.compileSdkVersion
    ndkVersion = flutter.ndkVersion

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    defaultConfig {
        applicationId = "com.kus.jiwei"
        // The original Jiwei app supported Android 8.0 (API 26).
        minSdk = 26
        targetSdk = flutter.targetSdkVersion
        // Uses the version code from pubspec.yaml. When using split APKs, 1000 * ABI_VERSION
        // is added automatically by Flutter. (https://developer.android.com/studio/build/configure-apk-splits#configure-APK-versions)
        // You can force using the value of versionCode by specifying the `-P force-version-code-ignoring-abi=true`
        // flag during build.
        versionCode = flutter.versionCode
        versionName = flutter.versionName
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(keystoreFile)
                storePassword = keystorePassword
                keyAlias = keystoreAlias
                keyPassword = keystoreKeyPassword
            }
        }
    }

    buildTypes {
        release {
            // Without CI signing secrets, fall back to the debug key so a
            // release APK can still be installed. CI validates secrets first.
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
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
