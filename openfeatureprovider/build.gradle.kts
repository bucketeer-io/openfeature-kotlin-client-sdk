import java.util.Properties

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.publish)
    alias(libs.plugins.kotlinter)
}

val customProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    customProperties.load(localPropertiesFile.inputStream())
}

android {
    namespace = "io.bucketeer.openfeatureprovider"
    compileSdk = 35

    defaultConfig {
        minSdk = 21

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")

        // E2E settings, read by the tests through E2EArguments. Passed to the test runner when the
        // tests start, not compiled into BuildConfig: CI saves compiled classes in the Gradle build
        // cache, which pull requests from forks can read.
        val e2eArguments =
            mapOf(
                "apiKey" to (customProperties.getProperty("api_key") ?: System.getenv("API_KEY")),
                "apiEndpoint" to (customProperties.getProperty("api_endpoint") ?: System.getenv("API_ENDPOINT")),
            )
        e2eArguments.forEach { (name, value) ->
            if (!value.isNullOrEmpty()) {
                testInstrumentationRunnerArguments[name] = value
            }
        }

        val versionName = project.properties["VERSION_NAME"].toString()
        buildConfigField("String", "SDK_VERSION", "\"${versionName}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.lifecycle.runtime)
    androidTestImplementation(libs.androidx.lifecycle.process)

    // Available to this module and any module that depends on it
    api(libs.openfeature.android.sdk)
    api(libs.bucketeer.android.sdk)
}

// Records the resolved versions of what the provider ships in gradle.lockfile, so the dependency
// security scan can read them. Gradle fails the build when the lockfile no longer matches:
// after changing a dependency, run
//   ./gradlew :openfeatureprovider:dependencies --configuration releaseRuntimeClasspath --write-locks
configurations.configureEach {
    if (name == "releaseRuntimeClasspath") {
        resolutionStrategy.activateDependencyLocking()
    }
}
