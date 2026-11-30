import com.android.build.api.artifact.SingleArtifact

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

abstract class ForbiddenPermissionCheck : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mergedManifest: RegularFileProperty

    @get:Input
    abstract val forbidden: ListProperty<String>

    @TaskAction
    fun check() {
        val file = mergedManifest.get().asFile
        val text = file.readText()
        val found = forbidden.get().filter { "\"$it\"" in text }
        if (found.isNotEmpty()) {
            throw GradleException(
                "Merged manifest requests ${found.joinToString()} (ADR 0002). " +
                    "Remove it with tools:node=\"remove\" in app/src/main/AndroidManifest.xml. See $file"
            )
        }
    }
}

android {
    namespace = "io.github.devinph.timlai"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "io.github.devinph.timlai"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        ndk {
            abiFilters += "arm64-v8a"
        }
        buildConfigField(
            "String",
            "MLKIT_TEXT_RECOGNITION",
            "\"${libs.versions.mlkit.text.recognition.get()}\"",
        )
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

androidComponents {
    onVariants { variant ->
        val name = variant.name.replaceFirstChar { it.uppercase() }
        val permissionCheck = tasks.register<ForbiddenPermissionCheck>("check${name}Permissions") {
            mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
            forbidden.add("android.permission.INTERNET")
        }
        tasks.matching { it.name == "assemble$name" || it.name == "check" }
            .configureEach { dependsOn(permissionCheck) }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.mlkit.text.recognition)
}
