plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "eu.eurise.core.pagina"
    compileSdk = 37
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Il foglio nell'inquadratura: trovarlo (EdgeDetector), raddrizzarlo (Pagina) e pulirlo (DocumentFilter), senza librerie.
// Lo usano lo Scanner dell'app Eurise e la Fotocamera (29 novembre 2026): stesso codice, un posto solo.
dependencies {
    testImplementation(libs.junit)
}

// Kotlin 2.3 (AGP 9): il bersaglio Java si indica qui, non più in android { kotlinOptions }.
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
