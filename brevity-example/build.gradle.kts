plugins {
  id("org.jetbrains.kotlin.multiplatform")
  id("dev.wasmo.brevity-build")
  id("dev.wasmo.brevity")
}

brevityBuild {
  wasmExecutable()
  library(jvm = true, wasm = true)
}

brevity {
  worlds.add("chasm:example/example@0.1.0")
  kotlinWasmAbi.set(providers.gradleProperty("example.kotlinWasmAbi").map(String::toBoolean).orElse(true))
}

kotlin {
  sourceSets {
    commonMain {
      dependencies {
        implementation(libs.kotlinx.coroutines.core)
        implementation(libs.okio)
        implementation(projects.brevity)
      }
    }
    jvmTest {
      dependencies {
        implementation(projects.wasi.brevityWasi)
        implementation(projects.wasi.brevityWasiP1)
      }
    }
  }
}

val guest = when (providers.gradleProperty("example.guest").orNull) {
  "production" -> "compileProductionExecutableKotlinWasmWasiOptimize"
  else -> "brevityExportCompileDevelopmentExecutableKotlinWasmWasi"
}

tasks.named<Test>("jvmTest") {
  val guestTask = tasks.named(guest)
  dependsOn(guestTask)
  val directory = guestTask.map { task -> task.outputs.files.files.first { it.isDirectory || !it.exists() } }
  jvmArgumentProviders.add(
    CommandLineArgumentProvider {
      listOf("-Dexample.guest=${directory.get()}/brevity-root-brevity-example.wasm")
    },
  )
}
