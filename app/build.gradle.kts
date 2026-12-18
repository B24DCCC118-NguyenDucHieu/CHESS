import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

fun loadProps(file: File): Properties = Properties().apply {
    if (file.exists()) file.inputStream().use { load(it) }
}

// Địa chỉ server và thông tin ký app đọc từ file không commit lên git:
//  - local.properties   : chessena.apiUrl, chessena.socketUrl
//  - keystore.properties: storeFile, storePassword, keyAlias, keyPassword (xem keystore.properties.example)
val localProps = loadProps(rootProject.file("local.properties"))
val keystoreProps = loadProps(rootProject.file("keystore.properties"))

// Mặc định 10.0.2.2 = localhost của máy tính khi chạy trên emulator
val apiUrl = localProps.getProperty("chessena.apiUrl", "http://10.0.2.2:8080/").let { if (it.endsWith("/")) it else "$it/" }
val socketUrl = localProps.getProperty("chessena.socketUrl", "http://10.0.2.2:3001")

android {
    namespace = "com.nnk.chessena"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nnk.chessena"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        // ĐỊA CHỈ SERVER: đổi trong local.properties (xem README), không sửa ở đây
        buildConfigField("String", "API_BASE_URL", "\"$apiUrl\"")
        buildConfigField("String", "SOCKET_URL", "\"$socketUrl\"")
    }

    signingConfigs {
        if (keystoreProps.getProperty("storeFile") != null) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    // Đổi ngôn ngữ ngay trong app -> gói AAB phải chứa đủ mọi ngôn ngữ
    bundle {
        language {
            enableSplit = false
        }
    }
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.livedata)
    implementation(libs.androidx.recyclerview)
    implementation(libs.material)

    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp.logging)
    implementation(libs.socketio.client) {
        // Android đã có sẵn org.json
        exclude(group = "org.json", module = "json")
    }

    testImplementation(libs.junit)
}
