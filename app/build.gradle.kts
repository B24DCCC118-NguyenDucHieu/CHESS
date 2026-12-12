plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.nnk.chessena"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nnk.chessena"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        // ĐỊA CHỈ SERVER:
        //  - Emulator: 10.0.2.2 trỏ về localhost của máy tính
        //  - Điện thoại thật: đổi thành IP LAN của máy tính (vd 192.168.1.10) hoặc domain đã deploy
        buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:8080/\"")
        buildConfigField("String", "SOCKET_URL", "\"http://10.0.2.2:3001\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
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
