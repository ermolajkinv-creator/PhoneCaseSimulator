plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
 sourceSets.getByName("main").java.srcDir("../Signal/android/src/main/java")
 namespace = "com.phonesimulator.game"
 compileSdk = 35
 defaultConfig { applicationId = if (providers.gradleProperty("winterSeparate").orNull == "true") "com.phonesimulator.game.winter" else "com.phonesimulator.game"; minSdk = 26; targetSdk = 35; versionCode = 2; versionName = "1.1" }
}