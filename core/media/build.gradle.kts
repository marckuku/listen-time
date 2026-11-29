plugins { alias(libs.plugins.android.library) }

android {
    namespace = "io.github.marckuku.listentime.core.media"
    compileSdk { version = release(37) }
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core:account"))
    implementation(project(":core:protocol"))
    implementation(project(":core:download"))
    api(libs.androidx.media3.session)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.datasource.okhttp)
}
