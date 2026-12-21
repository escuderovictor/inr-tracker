import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val releaseKey = rootProject.file("keystore.properties")

android {
    namespace = "io.github.escuderovictor.inrtracker"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.escuderovictor.inrtracker"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        // --- Tamaño mínimo del APK ---
        // Solo los textos en español de las librerías (la app está en español)
        resourceConfigurations += listOf("es")
        // Código nativo solo para procesadores de móviles reales (ARM); se omiten los de emuladores x86
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    // No incluir en el APK archivos que no se usan en tiempo de ejecución
    packaging {
        resources {
            excludes += listOf(
                "DebugProbesKt.bin",                 // depuración de corrutinas
                "kotlin-tooling-metadata.json",
                "META-INF/*.version",                // versiones de librerías androidx
                "META-INF/**/LICENSE*",
                "kotlin/**.kotlin_builtins"          // solo los usa kotlin-reflect, que no usamos
            )
        }
    }

    // Metadatos de dependencias que solo usa Google Play
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    // Firma de las versiones publicadas. Los datos de la clave están en keystore.properties,
    // en la raíz del proyecto (ver keystore.properties.example); nunca se suben a GitHub.
    signingConfigs {
        if (releaseKey.exists()) {
            val props = Properties().apply { releaseKey.inputStream().use { load(it) } }
            create("release") {
                storeFile = rootProject.file(props.getProperty("storeFile"))
                storePassword = props.getProperty("storePassword")
                keyAlias = props.getProperty("keyAlias")
                keyPassword = props.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Se instala junto a la versión normal sin tocar sus datos
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Clave propia si existe keystore.properties (no se sube al repositorio);
            // si no, la de depuración, para poder compilar igualmente
            signingConfig = if (releaseKey.exists()) signingConfigs.getByName("release")
                            else signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    testImplementation("junit:junit:4.13.2")
}
