plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Windows-ongelma: jos projektin polussa on ääkkösiä (esim. OneDrive\...\käytettävyys\
// lopputyö), sovellus kääntyy, mutta yksikkötestit kaatuvat ClassNotFoundExceptioniin,
// koska testiluokkien polku rikkoutuu merkistömuunnoksessa. Silloin build-kansio
// ohjataan kotihakemiston alle ASCII-polkuun. (Samalla OneDrive ei synkronoi
// tuhansia build-tiedostoja.) Ääkköskansiottomassa polussa mikään ei muutu.
if (rootDir.absolutePath.any { it.code > 127 }) {
    layout.buildDirectory.set(file("${System.getProperty("user.home")}/.treenikalenteri-build/app"))
}

android {
    namespace = "com.example.treenikalenteri"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.treenikalenteri"
        minSdk = 27
        // targetSdk 36 eikä 37: Android 17 (API 37) estää sovelluksia, jotka kohdistuvat
        // API 37:ään, ottamasta yhteyttä paikallisverkon osoitteisiin (esim. emulaattorin
        // 10.0.2.2 tai kotiverkon 192.168.x.x) ilman erillistä paikallisverkkolupaa.
        // Kehitysbackend pyörii omalla koneella, joten yhteys aikakatkaistiin.
        // Tuotannossa backend olisi julkisessa osoitteessa HTTPS:llä, jolloin rajoitus
        // ei koskisi sovellusta ja targetSdk voitaisiin nostaa.
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        // ViewModel kutsuu android.util.Log-metodeja. Tavallisissa JUnit-testeissä
        // Android-luokilla ei ole toteutusta, joten ne palauttavat oletusarvon
        // (esim. 0) eivätkä kaada testiä.
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)

    implementation(libs.androidx.navigation.compose)

    // Verkko: Retrofit + kotlinx.serialization (OkHttp tulee Retrofitin mukana)
    implementation(libs.retrofit)
    implementation(libs.retrofit.serialization)
    implementation(libs.kotlinx.serialization.json)

    // Yksikkötestit (ViewModel + fake-repository)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
