pluginManagement {
    repositories { mavenCentral(); google(); gradlePluginPortal() }
    plugins {
        kotlin("multiplatform") version "2.2.21"
        kotlin("jvm") version "2.2.21"
        kotlin("android") version "2.2.21"
        id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
        id("com.android.application") version "8.10.1"
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { mavenCentral(); google() }
}
rootProject.name = "DearDecember"
include(":core")
project(":core").projectDir = file("../core")
if (!providers.gradleProperty("coreOnly").isPresent) include(":app")
if (providers.gradleProperty("adapterCheck").isPresent) {
    include(":verification")
    project(":verification").projectDir = file("../verification")
}
if (providers.gradleProperty("coreOnly").isPresent) rootProject.buildFileName = "standalone.gradle.kts"
