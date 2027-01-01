import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.chibipet"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.chibipet"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "0.1"
        // This personal build targets the user's 64-bit Android device.
        // Avoid bundling unused 32-bit and emulator native runtimes.
        ndk {
            abiFilters += setOf("arm64-v8a")
        }
        externalNativeBuild {
            cmake {
                arguments += listOf(
                    "-DESPEAK_NG_ROOT=${rootProject.projectDir.resolve("third_party/espeak-ng").absolutePath}",
                    "-DENABLE_TESTS=OFF",
                    "-DCOMPILE_INTONATIONS=OFF",
                    "-DUSE_MBROLA=OFF",
                    "-DUSE_LIBSONIC=OFF",
                    "-DUSE_LIBPCAUDIO=OFF",
                    "-DUSE_SPEECHPLAYER=OFF",
                    "-DUSE_ASYNC=OFF"
                )
            }
        }
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // Fork build with transparent surfaces and VRMA rig diagnostics.
    implementation("com.github.batmanmirror-sys.AIAvatar-SDK:corelib:f51f47f")
    // CPU ONNX inference for the manually installed Nina v3 voice model.
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.26.0")
    testImplementation("junit:junit:4.13.2")
    // Provide a real JSON implementation to local JVM tests (Android stubs throw "not mocked").
    testImplementation("org.json:json:20250517")
}
