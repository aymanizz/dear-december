plugins { kotlin("multiplatform") }

kotlin {
    // The Android client consumes the pure JVM artifact. No android.* dependencies here.
    jvm {
        compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
    }
    listOf(iosArm64(), iosSimulatorArm64(), iosX64()).forEach { apple ->
        apple.binaries.framework {
            baseName = "DearCore"
            isStatic = true
        }
    }
    // Opt-in Apple Silicon host tests can run without a simulator runtime.
    if (providers.gradleProperty("appleHostCheck").isPresent) {
        macosArm64().binaries.framework {
            baseName = "DearCore"
            isStatic = true
        }
    }
    sourceSets.commonTest.dependencies { implementation(kotlin("test")) }
}
