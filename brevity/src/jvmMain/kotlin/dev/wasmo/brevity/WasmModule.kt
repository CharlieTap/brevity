package dev.wasmo.brevity

import io.github.charlietap.chasm.compiled.ClassInput
import io.github.charlietap.chasm.compiled.module
import io.github.charlietap.chasm.embedding.shapes.Module
import io.github.charlietap.chasm.embedding.shapes.expect
import io.github.charlietap.chasm.jvm.ClassOutput
import io.github.charlietap.chasm.jvm.CompileConfig
import io.github.charlietap.chasm.jvm.compile
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path

/** A guest compiled to JVM classes. Compile once, instantiate any number of times. */
class WasmModule private constructor(
  internal val module: Module,
) {
  companion object {
    operator fun invoke(
      fileSystem: FileSystem = FileSystem.SYSTEM,
      path: Path,
    ): WasmModule = invoke(fileSystem.read(path) { readByteArray() })

    operator fun invoke(wasm: ByteArray): WasmModule {
      val config = CompileConfig(className = "dev.wasmo.brevity.guest.GuestModule")
      val output = ClassOutput.memory()
      runBlocking { compile(wasm, output, config) }.expect("compile")
      val module = module(ClassInput.memory(output.classFiles, output.resources), config.className)
        .expect("load")
      return WasmModule(module)
    }
  }
}
