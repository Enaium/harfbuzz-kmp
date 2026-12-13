plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    wasmJs {
        binaries.executable()
        browser()
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(project(":harfbuzz-kmp"))
                implementation(project(":examples:shape"))
            }
        }
    }
}

// ==================== web assets ====================
val harfbuzzKmpProject = project(":harfbuzz-kmp")
val kotlinWasmOutput = layout.buildDirectory.dir("compileSync/wasmJs/main/developmentExecutable/kotlin").get().asFile
val installedWasmPackage = layout.projectDirectory.dir("node_modules/@enaium/harfbuzz-kmp")

val npmInstall = tasks.register<Exec>("npmInstall") {
    description = "Installs the example's npm dependencies (@enaium/harfbuzz-kmp)."
    dependsOn(harfbuzzKmpProject.tasks.named("assembleWasmNpm"))
    workingDir = layout.projectDirectory.asFile
    commandLine("npm", "install", "--no-audit", "--no-fund")
    inputs.file(layout.projectDirectory.file("package.json"))
    outputs.dir(layout.projectDirectory.dir("node_modules"))
}

val copyWebAssets = tasks.register<Copy>("copyWebAssets") {
    dependsOn("compileDevelopmentExecutableKotlinWasmJs")
    dependsOn(npmInstall)
    from("src/wasmJsMain/resources/web") { include("**") }
    from(layout.projectDirectory) { include("browser-node-test.mjs") }
    from(provider { installedWasmPackage.asFile.canonicalFile }) {
        into("node_modules/@enaium/harfbuzz-kmp")
    }
    from(kotlinWasmOutput) { include("**") }
    into(layout.buildDirectory.dir("browserApp"))
}
