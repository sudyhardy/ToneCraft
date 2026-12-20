import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.parcelize")
}

// xAI Grok for live rewrites (fake offline path is tests-only).
// Prefer local.properties (gitignored), then -P / gradle.properties.
// Accepts XAI_API_KEY or GROK_API_KEY; XAI_MODEL or GROK_MODEL.
val localProps = Properties().also { props ->
    val localFile = rootProject.file("local.properties")
    if (localFile.exists()) {
        localFile.inputStream().use { stream -> props.load(stream) }
    }
}

fun resolveProp(name: String, default: String = ""): String {
    val fromProject = (project.findProperty(name) as? String)?.trim().orEmpty()
    if (fromProject.isNotEmpty()) return fromProject
    return localProps.getProperty(name)?.trim().orEmpty().ifEmpty { default }
}

fun resolveFirst(vararg names: String, default: String = ""): String {
    for (name in names) {
        val value = resolveProp(name)
        if (value.isNotBlank()) return value
    }
    return default
}

val xaiApiKey: String = resolveFirst("XAI_API_KEY", "GROK_API_KEY")
val xaiModel: String = resolveFirst("XAI_MODEL", "GROK_MODEL", default = "grok-3-mini")

android {
    namespace = "com.example.tonecraft"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.tonecraft"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "XAI_API_KEY", "\"$xaiApiKey\"")
        buildConfigField("String", "XAI_MODEL", "\"$xaiModel\"")
        buildConfigField(
            "boolean",
            "HAS_XAI_API_KEY",
            if (xaiApiKey.isNotBlank()) "true" else "false"
        )
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
        viewBinding = true
        buildConfig = true
    }

    testOptions {
        animationsDisabled = true
        unitTests.isIncludeAndroidResources = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    implementation("androidx.coordinatorlayout:coordinatorlayout:1.2.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.test.espresso:espresso-idling-resource:3.6.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("org.json:json:20240303")
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("androidx.test:core:1.6.1")

    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.test.espresso:espresso-intents:3.6.1")
    androidTestImplementation("androidx.test.espresso:espresso-contrib:3.6.1")
    androidTestImplementation("androidx.test.espresso:espresso-idling-resource:3.6.1")
}
