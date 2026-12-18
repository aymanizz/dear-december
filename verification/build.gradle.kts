// Verifies the real Android adapter on a plain JVM without configuring AGP or an SDK.
plugins { kotlin("jvm") }
kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
    sourceSets {
        main {
            kotlin.srcDir("../android/app/src/main/java")
            kotlin.include("app/deardecember/Domain.kt")
        }
        test {
            kotlin.srcDir("../android/app/src/test/java")
            kotlin.include("app/deardecember/DomainTest.kt", "app/deardecember/PlannerBridgeTest.kt")
        }
    }
}
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
dependencies {
    implementation(project(":core"))
    testImplementation("junit:junit:4.13.2")
}
