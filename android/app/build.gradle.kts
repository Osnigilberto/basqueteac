import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// O google-services.json (baixado do Console do Firebase) fica fora do git.
// Sem ele o app compila e abre, mas mostra o aviso de configuração pendente.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

// Chave de release (android/keystore.properties + android/keystore/), fora do git.
// Sem ela o assembleRelease sai sem assinatura; o debug continua normal.
val keystoreProperties = Properties().apply {
    val arq = rootProject.file("keystore.properties")
    if (arq.exists()) arq.inputStream().use { load(it) }
}
val temChaveDeRelease = keystoreProperties.getProperty("storeFile") != null

android {
    namespace = "com.basqueteac.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.basqueteac.app"
        minSdk = 28
        targetSdk = 36
        // Versão nova: suba os dois e o web/public/app-android.json (aviso de atualização).
        versionCode = 10
        versionName = "1.5.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (temChaveDeRelease) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8 tira o que não é usado (ex.: ícones não usados) e deixa o APK bem menor.
            isMinifyEnabled = true
            isShrinkResources = true
            if (temChaveDeRelease) signingConfig = signingConfigs.getByName("release")
            // Só os processadores de celular de verdade (x86 é de emulador): a detecção de pose
            // (ML Kit) leva ~20 MB por tipo.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// Catálogos compartilhados com o web (../shared): entram nos assets do app,
// ex.: assets/catalog/categories.json. Assim o Android e o web nunca divergem.
androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addStaticSourceDirectory(
            rootProject.layout.projectDirectory.dir("../shared").asFile.absolutePath
        )
    }
}

dependencies {
    // AndroidX
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.material) // tema XML (Theme.Material3) do manifest

    // Compose (versões do BOM)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    // Firebase (versões do BOM)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.storage)
    implementation(libs.firebase.messaging)

    // Treino com câmera: CameraX + detecção de pose do ML Kit (no aparelho)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.camera.video)
    implementation(libs.mlkit.pose)

    // Fotos de perfil (URLs do Google e do Firebase Storage)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // Login com Google
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    // Testes
    testImplementation(libs.junit)
    // org.json de verdade nos testes de JVM (o do Android é só um esboço)
    testImplementation("org.json:json:20240303")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
