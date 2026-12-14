import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

fun urlBaseHttps(propiedad: String): String? =
    providers.gradleProperty(propiedad).orNull?.trim()?.takeIf { it.isNotEmpty() }?.let { valor ->
        val uri = URI(valor)
        require(uri.scheme == "https" && uri.host != null && uri.userInfo == null &&
            uri.query == null && uri.fragment == null) {
            "$propiedad debe ser una URL base HTTPS sin credenciales, consultas ni fragmentos."
        }
        uri.toASCIIString().trimEnd('/') + "/"
    }

val catalogoDbtUrl = urlBaseHttps("dailysync.dbtBaseUrl")
val registrosUrl = urlBaseHttps("dailysync.syncBaseUrl")
val servidorDebug = if (providers.gradleProperty("dailysync.devUsb").orNull == "true") {
    "http://127.0.0.1:8080/"
} else {
    "http://10.0.2.2:8080/"
}
val rutaRegistros = "api/v1/registros/sincronizar"
val rutaCatalogoDbt = "api/v1/catalogos/dbt"
val catalogoDbtPublicado =
    "https://raw.githubusercontent.com/Aymwata/DailySync/main/app/src/main/assets/catalogo_dbt.json"
val almacenRelease = providers.environmentVariable("DAILYSYNC_KEYSTORE").orNull
val contrasenaRelease = providers.environmentVariable("DAILYSYNC_STORE_PASSWORD").orNull
require(almacenRelease.isNullOrBlank() == contrasenaRelease.isNullOrBlank()) {
    "Configura DAILYSYNC_KEYSTORE y DAILYSYNC_STORE_PASSWORD juntos."
}

android {
    namespace = "com.kiberkot.dailysync"
    compileSdk = 35

    defaultConfig {
        // Keep the identity of the optimized installation so updates preserve its data.
        applicationId = "com.kiberkot.dailysync.performance"
        minSdk = 24
        targetSdk = 35
        versionCode = 4
        versionName = "1.3"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        val endpointRelease = catalogoDbtUrl?.plus(rutaCatalogoDbt) ?: catalogoDbtPublicado
        buildConfigField("String", "DBT_ENDPOINT", "\"$endpointRelease\"")
        val endpointRegistros = registrosUrl?.plus(rutaRegistros).orEmpty()
        buildConfigField("String", "REGISTROS_ENDPOINT", "\"$endpointRegistros\"")
    }

    signingConfigs {
        if (!almacenRelease.isNullOrBlank()) {
            create("entrega") {
                storeFile = file(almacenRelease)
                storeType = "PKCS12"
                storePassword = contrasenaRelease
                keyAlias = "dailysync-release"
                keyPassword = contrasenaRelease
            }
        }
    }

    buildTypes {
        debug {
            isDefault = false
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-dev"
            resValue("string", "app_name", "DailySync Dev")
            val endpointDebug = (catalogoDbtUrl ?: "http://127.0.0.1:8080/") + rutaCatalogoDbt
            buildConfigField("String", "DBT_ENDPOINT", "\"$endpointDebug\"")
            val endpointRegistros = (registrosUrl ?: servidorDebug) + rutaRegistros
            buildConfigField("String", "REGISTROS_ENDPOINT", "\"$endpointRegistros\"")
        }
        release {
            isDefault = true
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("entrega")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "src/main/keepRules/rules.keep"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.profileinstaller)

    // Room Database con KSP
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room3.common)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.mockito)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
