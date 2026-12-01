plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("com.google.gms.google-services") apply false
}

if (file("google-services.json").isFile || file("src/debug/google-services.json").isFile ||
    file("src/release/google-services.json").isFile
) {
    apply(plugin = "com.google.gms.google-services")
    // Firebase is optional for a local chat build.
    tasks.configureEach {
        if (name == "processDebugGoogleServices") {
            enabled = file("google-services.json").isFile || file("src/debug/google-services.json").isFile
        } else if (name == "processReleaseGoogleServices") {
            enabled = file("google-services.json").isFile || file("src/release/google-services.json").isFile
        }
    }
}

fun buildConfigString(value: String) =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"")
        .replace("\r", "\\r").replace("\n", "\\n") + "\""

val previewKeystore = providers.environmentVariable("ONECHAT_PREVIEW_KEYSTORE").orNull
val previewKeystorePassword = providers.environmentVariable("ONECHAT_PREVIEW_KEYSTORE_PASSWORD")

android {
    namespace = "com.onechat.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.onechat.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "0.1.0"
        buildConfigField("boolean", "GROUP_INVITES_ENABLED",
            (providers.gradleProperty("onechatGroupInvites").orNull == "true").toString())
        buildConfigField("boolean", "MESSAGE_ACTIONS_ENABLED",
            (providers.gradleProperty("onechatMessageActions").orNull == "true").toString())

        buildConfigField("String", "API_BASE_URL", buildConfigString(providers.gradleProperty("onechatApiBaseUrl").orElse("").get()))
        buildConfigField("String", "WS_BASE_URL", buildConfigString(providers.gradleProperty("onechatWsBaseUrl").orElse("").get()))
    }

    signingConfigs {
        if (previewKeystore != null) {
            create("preview") {
                storeFile = file(previewKeystore)
                storeType = "PKCS12"
                storePassword = previewKeystorePassword.get()
                keyAlias = "onechat-preview"
                keyPassword = storePassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
        debug {
            if (previewKeystore != null) signingConfig = signingConfigs.getByName("preview")
            applicationIdSuffix = ".debug"
            buildConfigField("String", "API_BASE_URL", buildConfigString(providers.gradleProperty("onechatDebugApiBaseUrl").orElse("http://10.0.2.2:8000").get()))
            buildConfigField("String", "WS_BASE_URL", buildConfigString(providers.gradleProperty("onechatDebugWsBaseUrl").orElse("ws://10.0.2.2:8000").get()))
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

val previewBuild = providers.gradleProperty("onechatPreviewBuild").orNull?.toInt()
if (previewBuild != null) {
    require(previewBuild > 0) { "onechatPreviewBuild must be a positive build number" }
    androidComponents.onVariants(androidComponents.selector().withBuildType("debug")) { variant ->
        variant.outputs.forEach { output ->
            output.versionCode.set(output.versionCode.get() + previewBuild)
            output.versionName.set("${output.versionName.get()}-preview.$previewBuild")
        }
    }
}

kotlin {
    compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.05.00"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core:1.7.8")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.room:room-runtime:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")
    implementation(platform("com.google.firebase:firebase-bom:34.7.0"))
    implementation("com.google.firebase:firebase-messaging")
    val media3 = "1.8.1"
    implementation("androidx.media3:media3-exoplayer:$media3")
    implementation("androidx.media3:media3-exoplayer-hls:$media3")
    implementation("androidx.media3:media3-session:$media3")
}
