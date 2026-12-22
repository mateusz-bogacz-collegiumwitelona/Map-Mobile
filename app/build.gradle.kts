import org.jlleitschuh.gradle.ktlint.tasks.KtLintCheckTask
import org.jlleitschuh.gradle.ktlint.tasks.KtLintFormatTask
import java.net.URI
import java.net.URISyntaxException
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.ktlint)
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")

if (localPropertiesFile.isFile) {
    localPropertiesFile.inputStream().use { input ->
        localProperties.load(input)
    }
}

fun readApiBaseUrl(propertyName: String): String {
    val value =
        providers.gradleProperty(propertyName).orNull
            ?: providers.environmentVariable(propertyName).orNull
            ?: localProperties.getProperty(propertyName)
            ?: throw GradleException(
                "Brak $propertyName. Ustaw tę wartość w local.properties, zmiennej środowiskowej albo przez -P.",
            )

    val parsedUrl =
        try {
            URI(value)
        } catch (error: URISyntaxException) {
            throw GradleException(
                "$propertyName nie jest poprawnym adresem URL: $value",
                error,
            )
        }

    check(parsedUrl.scheme == "http" || parsedUrl.scheme == "https") {
        "$propertyName musi zaczynać się od http:// albo https://."
    }
    check(!parsedUrl.host.isNullOrBlank()) {
        "$propertyName musi zawierać nazwę hosta."
    }
    check(value.endsWith("/")) {
        "$propertyName musi kończyć się znakiem /, np. https://api.example.com/."
    }

    if (propertyName == "MAP_API_BASE_URL_PRODUCTION") {
        check(parsedUrl.scheme == "https") {
            "Produkcyjny adres API musi używać HTTPS."
        }
    }

    return value
}

fun asBuildConfigString(value: String): String {
    val escapedValue =
        value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")

    return "\"$escapedValue\""
}

fun readPhotonBaseUrl(): String {
    val value =
        providers.gradleProperty("MAP_PHOTON_BASE_URL").orNull
            ?: providers.environmentVariable("MAP_PHOTON_BASE_URL").orNull
            ?: defaultPhotonBaseUrl

    check(value.startsWith("http://") || value.startsWith("https://")) {
        "MAP_PHOTON_BASE_URL musi zaczynać się od http:// albo https://."
    }
    check(value.endsWith("/")) {
        "MAP_PHOTON_BASE_URL musi kończyć się znakiem /, np. https://photon.komoot.io/."
    }

    return value
}

val defaultPhotonBaseUrl = "https://photon.komoot.io/"

val developmentApiBaseUrl =
    readApiBaseUrl("MAP_API_BASE_URL_DEVELOPMENT")
val productionApiBaseUrl =
    readApiBaseUrl("MAP_API_BASE_URL_PRODUCTION")
val photonBaseUrl = readPhotonBaseUrl()

android {
    namespace = "com.example.map"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.map"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "com.example.map.CustomTestRunner"

        buildConfigField(
            "String",
            "PHOTON_BASE_URL",
            asBuildConfigString(photonBaseUrl),
        )
    }

    flavorDimensions += "environment"

    productFlavors {
        create("development") {
            dimension = "environment"
            buildConfigField(
                "String",
                "API_BASE_URL",
                asBuildConfigString(developmentApiBaseUrl),
            )
        }

        create("production") {
            dimension = "environment"
            buildConfigField(
                "String",
                "API_BASE_URL",
                asBuildConfigString(productionApiBaseUrl),
            )
        }
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        animationsDisabled = true // for faster tests
    }
}

androidComponents {
    onVariants { variant ->
        variant.hostTests.values.forEach { hostTest ->
            hostTest.sources.kotlin?.addStaticSourceDirectory("src/sharedTest/java")
        }
        variant.deviceTests.values.forEach { deviceTest ->
            deviceTest.sources.kotlin?.addStaticSourceDirectory("src/sharedTest/java")
        }
    }
}

dependencies {
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.retrofit)
    implementation(libs.retrofitKotlinxSerialization)
    implementation(libs.okhttp)
    implementation(libs.okhttpLoggingInterceptor)
    implementation(libs.kotlinxSerializationJson)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.security.crypto)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.okhttpMockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.hiltAndroidTesting)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    kspAndroidTest(libs.hilt.compiler)
    implementation(libs.reorderable)
    implementation(libs.maplibre.android)
}

tasks.withType<AbstractTestTask>().configureEach {
    testLogging {
        events("failed")
        showExceptions = true
        showCauses = true
        showStackTraces = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

tasks.register("verifyAll") {
    group = "verification"
    description = "Uruchamia ktlintCheck oraz testy jednostkowe"
    dependsOn("ktlintCheck", "testDevelopmentDebugUnitTest")
}

tasks.register("fixAndVerify") {
    group = "verification"
    description = "Formatuje kod (ktlintFormat), sprawdza styl i uruchamia testy jednostkowe"
    dependsOn("ktlintFormat", "ktlintCheck", "testDevelopmentDebugUnitTest")
}

tasks.matching { it.name == "ktlintCheck" }.configureEach {
    mustRunAfter("ktlintFormat")
}

tasks.matching { it.name == "testDevelopmentDebugUnitTest" }.configureEach {
    mustRunAfter("ktlintCheck")
}

tasks.withType<KtLintCheckTask>().configureEach {
    if (name == "runKtlintCheckOverTestSourceSet") {
        source("src/sharedTest/java")
    }
}
tasks.withType<KtLintFormatTask>().configureEach {
    if (name == "runKtlintFormatOverTestSourceSet") {
        source("src/sharedTest/java")
    }
}
