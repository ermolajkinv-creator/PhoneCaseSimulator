plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
 namespace = "com.phonesimulator.game"
 compileSdk = 35
 compileOptions {
     sourceCompatibility = JavaVersion.VERSION_17
     targetCompatibility = JavaVersion.VERSION_17
 }
 defaultConfig { applicationId = "com.phonesimulator.game"; minSdk = 26; targetSdk = 35; versionCode = 2; versionName = "1.1" }
}