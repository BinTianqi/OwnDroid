plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.bintianqi.owndroid.hidden_api"
    compileSdk = 37
    buildToolsVersion = "37.0.0"

    buildTypes {
        debug {
        }
        create("fastDebug") {
            initWith(getByName("debug"))
        }
    }
}

dependencies {
    compileOnly(libs.androidx.annotation)
}