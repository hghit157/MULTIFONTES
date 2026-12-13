pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // JitPack: é daqui que vem a extensions-lib 1.6 (Keiyoushi).
        maven { url = uri("https://jitpack.io") }
    }
}
rootProject.name = "multifontes"
include(":app")
