plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "eu.eurise.feature.bilancio"
    compileSdk = 37
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

// Il Bilancio nelle Note (tavole approvate il 29 novembre 2026): il mese, i grafici a scelta, l'andamento, i ricorrenti,
// l'archivio mensile e annuale e le fonti. I dati e i conti stanno in core:bilancio.
dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:bilancio"))
    // Scontrini fotografati: il testo lo legge Eurise Leggi sul telefono (ReadClient, porta solo suite).
    implementation(project(":core:data"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
