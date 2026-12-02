plugins {
    id("com.android.application") version "8.7.3"
    id("org.jetbrains.kotlin.android") version "2.1.21"
}

android {
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    namespace = "games.signal.collection"
    compileSdk = 35
    if (providers.gradleProperty("lightArt").orNull == "true") {
        sourceSets.getByName("main").assets.setSrcDirs(listOf(layout.buildDirectory.dir("light-assets")))
        for (variant in listOf("debug", "release")) {
            sourceSets.getByName(variant).manifest.srcFile("src/light/AndroidManifest.xml")
        }
    } else if (providers.gradleProperty("compactArt").orNull == "true") {
        sourceSets.getByName("main").assets.setSrcDirs(listOf(layout.buildDirectory.dir("compact-assets")))
    } else {
        sourceSets.getByName("main").assets.setSrcDirs(listOf(layout.buildDirectory.dir("offline-assets")))
        val prepareOfflineAssets = tasks.register<Exec>("prepareOfflineAssets") {
            val script = rootProject.file("tools/build-offline.py")
            inputs.file(script)
            inputs.dir("src/main/assets")
            outputs.dir(layout.buildDirectory.dir("offline-assets"))
            commandLine("python3", script.absolutePath)
        }
        tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(prepareOfflineAssets) }
    }
    androidResources.noCompress += "pack"
    defaultConfig {
        val preview = providers.gradleProperty("signalPreview").orNull == "true"
        val winterEdition = providers.gradleProperty("winterSeparate").orNull == "true"
        applicationId = if (winterEdition) "games.signal.collection.winter" else if (preview) "games.signal.collection.beta" else "games.signal.collection"
        resValue("string", "signal_app_name", if (winterEdition) "Сигнал · Winter" else if (preview) "Сигнал · Preview" else "Сигнал")
        minSdk = 23
        targetSdk = if (winterEdition) 34 else 32
        versionCode = 27
        versionName = "2.7.0"
    }
}
