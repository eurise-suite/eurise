plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "eu.eurise.core.bilancio"
    compileSdk = 37
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Il Bilancio (tavole approvate il 29 novembre 2026): movimenti, categorie, conti del mese e dell'anno, ricorrenti e la
// lettura delle notifiche di banche e pagamenti. Senza interfaccia: la usano le Note (feature:bilancio) e il lettore delle
// notifiche della Scrivania. Tutto sul telefono.
dependencies {
    // Il bilancio di famiglia passa dalla Chat con la porta solo suite (BilancioFamContract).
    implementation(project(":core:suite"))
    testImplementation(libs.junit)
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
