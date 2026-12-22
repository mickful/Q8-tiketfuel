plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Version comes from VERSION_NAME in gradle.properties (overridable with -PVERSION_NAME=...).
val appVersionName: String = providers.gradleProperty("VERSION_NAME").orNull
    ?: throw GradleException("VERSION_NAME is missing from gradle.properties (expected format X.Y.Z)")

val appVersionCode: Int = run {
    val match = Regex("""^(\d+)\.(\d+)\.(\d+)$""").matchEntire(appVersionName)
        ?: throw GradleException("VERSION_NAME '$appVersionName' is not in the format X.Y.Z")
    val (major, minor, patch) = match.destructured.toList().map { it.toInt() }
    if (minor > 99 || patch > 99) {
        throw GradleException(
            "VERSION_NAME '$appVersionName' is not valid: expected format X.Y.Z with Y and Z between 0 and 99"
        )
    }
    major * 10000 + minor * 100 + patch
}

android {
    namespace = "com.example.tiketfuel"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.tiketfuel"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    sourceSets {
        // Exported Room schemas, read by MigrationTestHelper in the migration test. The unit tests
        // (Robolectric) only see the assets of the app variant, so they go in the debug assets
        // (schema files, no data); the release build does not include them.
        getByName("debug").assets.srcDir("$projectDir/schemas")
    }

    testOptions {
        // Robolectric needs the merged resources and manifest in JVM unit tests.
        unitTests.isIncludeAndroidResources = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Google sign-in (account association, OCR authorization)
    implementation(libs.play.services.auth)

    // Barcode generation for the tiketfuel code
    implementation(libs.zxing.core)

    // On-device OCR (bundled Latin model, works offline) and text extraction from PDFs
    implementation(libs.mlkit.text.recognition)
    implementation(libs.pdfbox.android)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    // Real org.json for reading ocr-samples/expected.json on the plain JVM (the android.jar one is a stub).
    testImplementation(libs.org.json)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
