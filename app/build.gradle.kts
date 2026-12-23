plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Firebase (Analytics + Crashlytics): os plugins só entram quando app/google-services.json existe.
// Sem o arquivo o projeto compila normalmente, sem Firebase (o app usa NoAnalytics/NoCrashReporter).
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

// ---------------------------------------------------------------------------
// AdMob: preencha com os IDs da sua conta (AdMob > Apps > Pop Tubes).
// Os builds de debug usam sempre os IDs de teste do Google: nunca clique nos seus
// próprios anúncios reais, isso pode suspender a conta.
// ---------------------------------------------------------------------------
val admobAppId = "ca-app-pub-2528240545678093~4227068233"
val admobInterstitialId = "ca-app-pub-2528240545678093/7623387769"   // PopTubes - Entre fases
val admobRewardedId = "ca-app-pub-2528240545678093/5811612646"       // PopTubes - Ajudas (vazio = ajudas sem anúncio)

// IDs de teste oficiais do Google (https://developers.google.com/admob/android/test-ads)
val testAppId = "ca-app-pub-3940256099942544~3347511713"
val testInterstitialId = "ca-app-pub-3940256099942544/1033173712"
val testRewardedId = "ca-app-pub-3940256099942544/5224354917"

// ---------------------------------------------------------------------------
// Play Games (salvamento na nuvem): ID do projeto em Play Console > Play Games Services >
// Configuração e gerenciamento > Configuração (número de ~12 dígitos). Vazio = recurso desligado.
// ---------------------------------------------------------------------------
val playGamesProjectId = "602775728453"

fun quoted(value: String) = "\"$value\""

android {
    namespace = "com.games.poppuzzle"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.games.poppuzzle"
        minSdk = 24
        targetSdk = 37
        versionCode = 5
        versionName = "1.3.0"
        // Play Games: o SDK lê o ID por um recurso de texto (número puro no manifest vira inteiro).
        resValue("string", "game_services_project_id", playGamesProjectId)
        buildConfigField("boolean", "PLAY_GAMES_ENABLED", playGamesProjectId.isNotBlank().toString())

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            manifestPlaceholders["crashlyticsEnabled"] = "false"
            manifestPlaceholders["admobAppId"] = testAppId
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", quoted(testInterstitialId))
            buildConfigField("String", "ADMOB_REWARDED_ID", quoted(testRewardedId))
        }
        release {
            manifestPlaceholders["crashlyticsEnabled"] = "true"
            // Sem o ID do app o SDK não inicia; com IDs vazios o build de publicação é bloqueado (checkAdMobIds).
            manifestPlaceholders["admobAppId"] = admobAppId.ifBlank { testAppId }
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", quoted(admobInterstitialId))
            buildConfigField("String", "ADMOB_REWARDED_ID", quoted(admobRewardedId))
            // Sem otimização R8 nas bibliotecas: com ela o R8 removia o WorkDatabase_Impl (Room, criado por reflexão)
            // que o WorkManager do AdMob usa, e o app fechava ao abrir (InitializationProvider / WorkDatabase).
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true // AGP 9 desliga por padrão; precisamos do game_services_project_id
    }
}

// Impede gerar o APK/AAB de publicação com os IDs do AdMob vazios (o app sairia sem anúncios).
// O valor entra como "input" da tarefa: assim o doLast não referencia o script (exigência do configuration cache).
val checkAdMobIds = tasks.register("checkAdMobIds") {
    inputs.property("admobIdsMissing", admobAppId.isBlank() || admobInterstitialId.isBlank())
    doLast {
        if (inputs.properties["admobIdsMissing"] == true) {
            throw GradleException(
                "Preencha admobAppId e admobInterstitialId no topo de app/build.gradle.kts antes de gerar o build de publicação."
            )
        }
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(checkAdMobIds) }

dependencies {
    implementation(libs.firebase.crashlytics)
    debugImplementation(libs.leakcanary.android)
    implementation(project(":core:game"))
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.play.services.ads)
    implementation(libs.user.messaging.platform)
    implementation(libs.billing)
    implementation(libs.play.services.games.v2)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}