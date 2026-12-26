plugins {
    alias(libs.plugins.android.application)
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

// Release signing comes from the environment (GitHub secrets in CI), never from the repository.
// With no variable set the release APK is left unsigned; a partial set is a mistake and fails.
val signingEnv: Map<String, String?> = listOf(
    "SIGNING_STORE_FILE",
    "SIGNING_STORE_PASSWORD",
    "SIGNING_KEY_ALIAS",
    "SIGNING_KEY_PASSWORD",
).associateWith { providers.environmentVariable(it).orNull?.takeIf(String::isNotEmpty) }

val missingSigningEnv: List<String> = signingEnv.filterValues { it == null }.keys.toList()
val hasReleaseSigning: Boolean = missingSigningEnv.isEmpty()
if (!hasReleaseSigning && missingSigningEnv.size < signingEnv.size) {
    throw GradleException("Release signing is incomplete, missing: ${missingSigningEnv.joinToString()}")
}

android {
    namespace = "com.tollot.tiketfuel"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.tollot.tiketfuel"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(signingEnv.getValue("SIGNING_STORE_FILE")!!)
                storePassword = signingEnv.getValue("SIGNING_STORE_PASSWORD")
                keyAlias = signingEnv.getValue("SIGNING_KEY_ALIAS")
                keyPassword = signingEnv.getValue("SIGNING_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    sourceSets {
        // Exported Room schemas, read by MigrationTestHelper in the migration test. The unit tests
        // (Robolectric) only see the assets of the app variant, so they go in the debug assets
        // (schema files, no data); the release build does not include them.
        getByName("debug").assets.directories.add("$projectDir/schemas")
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

    // Barcode generation for the tiketfuel code
    implementation(libs.zxing.core)

    // On-device OCR (bundled Latin model, works offline) and text extraction from PDFs
    implementation(libs.mlkit.text.recognition)
    implementation(libs.pdfbox.android)
    constraints {
        listOf(libs.bouncycastle.bcprov, libs.bouncycastle.bcpkix, libs.bouncycastle.bcutil).forEach {
            implementation(it) {
                because("pdfbox-android brings Bouncy Castle 1.72, which has known CVEs")
            }
        }
    }

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    // Real org.json for reading ocr-samples/expected.json on the plain JVM (the android.jar one is a stub).
    testImplementation(libs.org.json)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
