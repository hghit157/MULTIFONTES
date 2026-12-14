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
// Um app por fonte (13/12/2026, v1.6.5): cada módulo é uma extensão
// sozinha, modelo das oficiais (a classe da fonte é o ponto de entrada).
// O módulo :app antigo (3 fontes numa APK só, com MultiFontesFactory)
// foi removido — está no histórico do git (último estado na 1.6.5,
// commit 06a4e60 / repo commit 6928356).
include(":mangaflix", ":manhastro", ":animesonline")
