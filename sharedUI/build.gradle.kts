import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    android {
        namespace = "io.github.marckuku.listentime.shared"
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = 26
        androidResources.enable = true
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    iosArm64()
    iosSimulatorArm64()

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            api(project(":core:designsystem"))
            api(project(":core:platform"))
            api(project(":core:model"))
            api(project(":core:data"))
            api(project(":core:account"))
            api(project(":core:protocol"))
            api(project(":core:download"))
            api(project(":core:media"))
            api(project(":core:plugin"))
            api(project(":core:ai"))
            api(project(":core:book"))
            implementation(libs.cmp.runtime)
            implementation(libs.cmp.foundation)
            implementation(libs.cmp.ui)
            implementation(libs.cmp.material3)
            api(libs.cmp.components.resources)
            api(libs.coil.compose)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            implementation(libs.coil.network.okhttp)
        }
        getByName("desktopMain").dependencies {
            implementation(libs.coil.network.okhttp)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "io.github.marckuku.listentime.shared.generated.resources"
    generateResClass = auto
}
