import java.util.Properties

plugins {
    id("com.android.application")
}

// Единый стандарт версий: последние номера и следующий релиз хранятся в version.properties,
// а меняет их только общий помощник .tools/app-standard/Versioning.psm1.
// Канал передаётся параметром -PversionChannel=beta|release.
val versionFile = rootProject.layout.projectDirectory.file("version.properties")
val versionData = Properties().apply {
    providers.fileContents(versionFile).asText.get().byteInputStream().reader(Charsets.UTF_8).use { load(it) }
}
fun versionNumber(key: String): Int {
    val raw = versionData.getProperty(key) ?: error("В version.properties нет поля $key")
    return raw.toIntOrNull() ?: error("Поле $key должно быть целым числом: $raw")
}

val lastVersionCode = versionNumber("versionCode")
val lastBetaNumber = versionNumber("betaNumber")
val nextReleaseMajor = versionNumber("nextReleaseMajor")
val nextReleaseMinor = versionNumber("nextReleaseMinor")
require(lastVersionCode >= 0) { "versionCode не может быть отрицательным" }
require(lastBetaNumber >= 0) { "betaNumber не может быть отрицательным" }
require(nextReleaseMajor > 0 && nextReleaseMinor in 0..99) {
    "Недопустимая версия релиза: $nextReleaseMajor.$nextReleaseMinor"
}
val versionChannel = (project.findProperty("versionChannel") as String?) ?: "beta"
val appVersionCode = when (versionChannel) {
    "beta" -> lastVersionCode + 1
    "release" -> lastVersionCode
    else -> error("Неизвестный versionChannel: $versionChannel (ожидается beta или release)")
}
val nextBetaNumber = lastBetaNumber + 1
val appVersionName = when (versionChannel) {
    "beta" -> "бета-$nextBetaNumber"
    "release" -> "$nextReleaseMajor.$nextReleaseMinor"
    else -> error("Неизвестный versionChannel: $versionChannel")
}

android {
    namespace = "com.noillicedert.uroven"
    compileSdk {
        version = release(37)
    }
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.noillicedert.uroven"
        minSdk = 29
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = true
        warningsAsErrors = true
        checkReleaseBuilds = true
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("androidx.core:core:1.20.0")
    implementation("com.google.android.material:material:1.14.0")

    testImplementation("junit:junit:4.13.2")

    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.add("-Xlint:deprecation")
}
