plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "es.nebrija.vulnfollowup"
    compileSdk = 35
    defaultConfig {
        applicationId = "es.nebrija.vulnfollowup"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        // URL del backend. 10.0.2.2 = el ordenador anfitrión visto desde el emulador. Sobrescribible: -PbackendUrl=http://192.168.1.20:8080/
        buildConfigField("String", "BACKEND_URL", "\"${(project.findProperty("backendUrl") ?: "http://10.0.2.2:8080/")}\"")
    }
    buildTypes {
        release { isMinifyEnabled = true; isShrinkResources = true; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro") }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui); implementation(libs.compose.material3); implementation(libs.compose.icons)
    implementation(libs.activity.compose); implementation(libs.lifecycle.viewmodel); implementation(libs.lifecycle.runtime); implementation(libs.navigation)
    implementation(libs.room.runtime); implementation(libs.room.ktx); ksp(libs.room.compiler)
    implementation(libs.datastore)
    implementation(libs.retrofit); implementation(libs.retrofit.serialization); implementation(libs.okhttp); implementation(libs.okhttp.logging)
    implementation(libs.serialization.json)
    debugImplementation(libs.compose.tooling)
    testImplementation(libs.junit); testImplementation(libs.coroutines.test)
}
