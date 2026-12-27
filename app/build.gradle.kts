plugins {
 id("com.android.application")
 id("org.jetbrains.kotlin.android")
 id("org.jetbrains.kotlin.plugin.compose")
 id("com.google.devtools.ksp")
}
android {
 namespace = "com.personaltracker"
 compileSdk = 35
 defaultConfig { applicationId = "com.personaltracker"; minSdk = 26; targetSdk = 35; versionCode = 2; versionName = "1.0.1" }
 val releaseStoreFile = providers.environmentVariable("LIORA_KEYSTORE_FILE").orNull
 val releaseStorePassword = providers.environmentVariable("LIORA_KEYSTORE_PASSWORD").orNull
 val releaseKeyAlias = providers.environmentVariable("LIORA_KEY_ALIAS").orNull
 val releaseKeyPassword = providers.environmentVariable("LIORA_KEY_PASSWORD").orNull
 signingConfigs {
  create("lioraRelease") {
   if (!releaseStoreFile.isNullOrBlank() && !releaseStorePassword.isNullOrBlank() &&
       !releaseKeyAlias.isNullOrBlank() && !releaseKeyPassword.isNullOrBlank()) {
    storeFile = file(releaseStoreFile)
    storePassword = releaseStorePassword
    keyAlias = releaseKeyAlias
    keyPassword = releaseKeyPassword
   }
  }
 }
 buildTypes {
  getByName("release") {
   isMinifyEnabled = false
   if (!releaseStoreFile.isNullOrBlank() && !releaseStorePassword.isNullOrBlank() &&
       !releaseKeyAlias.isNullOrBlank() && !releaseKeyPassword.isNullOrBlank()) {
    signingConfig = signingConfigs.getByName("lioraRelease")
   }
  }
 }
 buildFeatures { compose = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 val bom = platform("androidx.compose:compose-bom:2024.12.01")
 implementation(bom)
 implementation("androidx.core:core-ktx:1.15.0")
 implementation("androidx.activity:activity-compose:1.10.0")
 implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
 implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
 implementation("androidx.compose.ui:ui")
 implementation("androidx.compose.ui:ui-tooling-preview")
 implementation("androidx.compose.material3:material3")
 implementation("androidx.compose.material:material-icons-extended")
 implementation("androidx.room:room-runtime:2.6.1")
 implementation("androidx.room:room-ktx:2.6.1")
 implementation("androidx.work:work-runtime-ktx:2.10.0")
 implementation("androidx.appcompat:appcompat:1.7.0")
 implementation("androidx.security:security-crypto:1.1.0-alpha06")
 implementation("com.journeyapps:zxing-android-embedded:4.3.0")
 ksp("androidx.room:room-compiler:2.6.1")
 debugImplementation("androidx.compose.ui:ui-tooling")
}
