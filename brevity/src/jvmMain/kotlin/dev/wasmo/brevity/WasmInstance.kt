@file:OptIn(BrevityInternalApi::class)

package dev.wasmo.brevity

import io.github.charlietap.chasm.compiled.store
import io.github.charlietap.chasm.embedding.instance
import io.github.charlietap.chasm.embedding.shapes.Instance
import io.github.charlietap.chasm.embedding.shapes.Store
import io.github.charlietap.chasm.embedding.shapes.expect
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path

class WasmInstance private constructor(
  val store: Store,
  val module: WasmModule,
  val instance: Instance,
) {
  fun function(name: String): GuestFunction = GuestFunction(instance, name)

  companion object {
    operator fun invoke(
      fileSystem: FileSystem = FileSystem.SYSTEM,
      path: Path,
      worlds: List<World<*, *>>,
    ): WasmInstance = invoke(WasmModule(fileSystem, path), worlds)

    operator fun invoke(
      wasm: ByteArray,
      worlds: List<World<*, *>>,
    ): WasmInstance = invoke(WasmModule(wasm), worlds)

    operator fun invoke(
      module: WasmModule,
      worlds: List<World<*, *>>,
    ): WasmInstance {
      val store = store(module.module)

      val bridge = HostBridge()
      val imports = HostImports(store)
      bridge.initImports(imports)
      for (world in worlds) {
        world.initImports(bridge, imports)
      }

      val instance = runBlocking { instance(store, module.module, imports.build()) }.expect("instantiate")
      bridge.init(instance)
      for (world in worlds) {
        world.initExports(instance)
      }

      return WasmInstance(store, module, instance)
    }
  }
}
