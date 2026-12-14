// MangaFlix — extensão de UMA SÓ fonte para Komikku / Mihon / Tachiyomi.
// Modelo: API de fontes 1.6 (suspend, sem RxJava) — ver BUILD.md.
// Ponto de entrada é a própria classe MangaFlix (modelo oficial Keiyoushi),
// sem factory — ver AndroidManifest.xml.
//
// ⚠️ Kotlin 2.4.21 é OBRIGATÓRIO aqui (não 2.0.21): a extensions-lib 1.6
// foi compilada com metadados Kotlin 2.4.0, e o compilador 2.0.21 recusa-a
// ("module was compiled with an incompatible version of Kotlin"). Verificado
// em 13/12/2026 com kotlinc 2.0.21 (falha) e 2.4.21 (compila).
plugins {
    // Extensões do Komikku/Mihon são instaladas como APK: precisa ser
    // application (não library — library gera só AAR e o upload não achava
    // APK nenhuma, run #3 do Actions em 13/12/2026).
    id("com.android.application")
    id("org.jetbrains.kotlin.android") version "2.4.21"
    id("org.jetbrains.kotlin.plugin.serialization") version "2.4.21"
}

android {
    namespace = "eu.kanade.tachiyomi.extension.pt.multifontes.mangaflix"
    compileSdk = 34

    // Assinatura FIXA: cada build do GitHub Actions gerava um debug.keystore
    // novo (runner efêmero) e a APK saía com certificado diferente — o
    // Android/Komikku recusava atualizar (assinatura diferente) e a fonte
    // nova "não aparecia". O keystore está em debug.keystore.b64 (base64)
    // e o workflow o decodifica antes do build. Atenção: o repositório
    // ficou PÚBLICO em 13/12/2026, por isso esta chave também é pública —
    // é só uma chave de debug, sem identidade real.
    signingConfigs {
        // O AGP já cria um SigningConfig "debug" — só reconfigura ele.
        getByName("debug") {
            storeFile = file("../debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    defaultConfig {
        // Package próprio: NÃO é o da extensão oficial do Keiyoushi
        // (eu.kanade.tachiyomi.extension.pt.mangaflix) para não conflitar
        // com ela se estiver instalada no mesmo celular.
        applicationId = "eu.kanade.tachiyomi.extension.pt.multifontes.mangaflix"
        minSdk = 26
        targetSdk = 34
        // Versionamento (mudar a cada lançamento; cada módulo tem o seu):
        // versionCode 5, versionName "1.6.5" (lib 1.6 + revisão 5).
        // O id da fonte em tempo de execução NÃO depende disto: está fixo
        // em código em MangaFlix.kt (6813136769153267900, igual ao oficial).
        versionCode = 5
        versionName = "1.6.5"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
}

dependencies {
    // API de fontes do Tachiyomi/Mihon — stubs para compilação.
    // A coordenada "eu.kanade.tachiyomi:source-api:1.6" NÃO existe em lado
    // nenhum: a lib real é o fork Keiyoushi de extensions-lib, publicado no
    // JitPack no commit 42255ee5fa (pin "tachiyomi-lib-v16" do Keiyoushi).
    // Verificado em 13/12/2026: o POM existe em
    // https://jitpack.io/com/github/keiyoushi/extensions-lib/42255ee5fa/
    // e o AAR contém HttpSource/Source/modelos da API 1.6.
    // compileOnly porque o app anfitrião (Komikku/Mihon) já traz essas classes.
    compileOnly("com.github.keiyoushi:extensions-lib:42255ee5fa")
    compileOnly("com.squareup.okhttp3:okhttp:4.12.0")
    // kotlinx-serialization-json: o host também já traz (o POM da lib 1.6
    // lista 1.11.0 como runtime); compileOnly para não duplicar classes na APK.
    // O plugin de serialização (acima) é preciso para os @Serializable dos DTOs.
    compileOnly("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")
}
