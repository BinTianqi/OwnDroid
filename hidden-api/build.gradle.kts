plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.bintianqi.owndroid.hidden_api"
    compileSdk = 37
}

dependencies {
    compileOnly(libs.androidx.annotation)
}