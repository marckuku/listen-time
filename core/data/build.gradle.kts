plugins { alias(libs.plugins.android.library) }

android {
    namespace = "io.github.marckuku.listentime.core.data"
    compileSdk { version = release(37) }
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies { implementation(project(":core:account")) }
