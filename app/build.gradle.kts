import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// local.properties (sdk.dir, google.webClientId) e keystore.properties (firma di release)
// non sono versionati: ognuno ha i propri. Vedi CLAUDE.md § Rilascio.
fun loadProperties(name: String): Properties = Properties().apply {
    rootProject.file(name).takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

val localProps = loadProperties("local.properties")
val keystoreProps = loadProperties("keystore.properties")

android {
    namespace = "com.michele.eurocoins"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.michele.eurocoins"
        minSdk = 26
        targetSdk = 37
        versionCode = 7
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // ID client OAuth "Web application" della Google Cloud Console, letto da
        // local.properties (non versionato): google.webClientId=xxxx.apps.googleusercontent.com
        // Vuoto = il login Google resta disabilitato e la UI lo segnala.
        val webClientId = localProps.getProperty("google.webClientId").orEmpty()
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$webClientId\"")

        // Prodotto in-app del Pro (acquisto una tantum, non consumabile): l'ID va creato uguale in Play Console.
        buildConfigField("String", "PRO_PRODUCT_ID", "\"euro_coins_pro\"")
    }

    // Firma di release con la chiave di UPLOAD letta da keystore.properties (storeFile, storePassword,
    // keyAlias, keyPassword). Senza il file la release resta non firmata: per le prove sul telefono si
    // firma a mano con la chiave di debug (CLAUDE.md § Rilascio).
    signingConfigs {
        if (keystoreProps.getProperty("storeFile") != null) {
            create("upload") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8: riduzione del codice, delle risorse e offuscamento. Le regole per kotlinx.serialization,
            // Room e le altre librerie sono in proguard-rules.pro.
            optimization {
                enable = true
            }
            proguardFiles("proguard-rules.pro")
            signingConfigs.findByName("upload")?.let { signingConfig = it }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    // Le lingue dell'app: senza, le librerie (Material, Play Services) porterebbero i loro testi in decine di lingue
    // e un telefono tedesco vedrebbe "Abbrechen" in mezzo all'inglese. Una lingua nuova si aggiunge anche qui.
    androidResources {
        localeFilters += listOf("en", "it")
    }
    // Google Play manderebbe al telefono solo i testi della SUA lingua: su un telefono inglese "Italiano" nelle Impostazioni
    // non cambierebbe niente. Vale solo per il .aab, quindi con un APK locale il difetto non si vedrebbe.
    bundle {
        language { enableSplit = false }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// I test leggono gli asset e gli strings.xml veri dal disco: se cambiano si rilanciano da soli, senza cleanTestDebugUnitTest.
tasks.withType<Test>().configureEach {
    inputs.dir("src/main/assets").withPropertyName("assetVeri").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir("src/main/res").withPropertyName("risorseVere").withPathSensitivity(PathSensitivity.RELATIVE)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    implementation(libs.kotlinx.serialization.json)

    // Backdrop blur ("vetro") della barra di ricerca flottante
    implementation(libs.haze)

    // Login Google (Credential Manager) + autorizzazione Drive per il backup
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.id)
    implementation(libs.play.services.auth)

    // Pro: acquisto in-app una tantum che sblocca le funzioni in più (l'app non ha pubblicità)
    implementation(libs.billing.ktx)

    testImplementation(libs.junit)
    // SQLite vero nei test JVM, per provare le migrazioni (stessa versione che usa il compilatore di Room, già in cache)
    testImplementation(libs.sqlite.jdbc)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
