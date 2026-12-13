plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.respondeia.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.respondeia.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "2.2"

        // ID de la app en AdMob (por defecto el de prueba de Google). Para publicar, definir ADMOB_APP_ID.
        manifestPlaceholders["admobAppId"] = (System.getenv("ADMOB_APP_ID") ?: "ca-app-pub-3940256099942544~3347511713")
        buildConfigField("String", "ADMOB_BANNER_ID", "\"" + (System.getenv("ADMOB_BANNER_ID") ?: "ca-app-pub-3940256099942544/9214589741") + "\"")
    }

    // Firma para Play Store: se activa solo si existen las variables con la clave de subida
    val claveSubida = System.getenv("FIRMA_ARCHIVO")
    signingConfigs {
        if (claveSubida != null) {
            create("subida") {
                storeFile = file(claveSubida)
                storePassword = System.getenv("FIRMA_CLAVE")
                keyAlias = System.getenv("FIRMA_ALIAS")
                keyPassword = System.getenv("FIRMA_CLAVE")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Con clave de subida firma para Play; si no, usa la de depuración para pruebas
            signingConfig = signingConfigs.findByName("subida") ?: signingConfigs.getByName("debug")
            // Solo procesadores de teléfonos (ARM): reduce mucho el tamaño. La versión de prueba conserva x86 para emuladores.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        }
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            // Las pruebas de capturas guardan imágenes PNG de cada pantalla
            all { it.systemProperty("roborazzi.test.record", "true") }
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(bom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    // IA integrada: ejecuta modelos de lenguaje dentro del teléfono
    implementation("com.google.mediapipe:tasks-genai:0.10.35")
    // Anuncios y consentimiento (RGPD)
    implementation("com.google.android.gms:play-services-ads:25.5.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")
    // Compra única para quitar anuncios
    implementation("com.android.billingclient:billing-ktx:9.2.1")

    // Pruebas: capturas de pantalla sin emulador
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.81.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.81.0")
    testImplementation(bom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
