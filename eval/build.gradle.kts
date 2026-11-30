plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin {
    jvmToolchain(17)
}

application {
    mainClass = "io.github.devinph.timlai.eval.MainKt"
    applicationName = "timlai-eval"
}

dependencies {
    implementation(project(":core"))
}
