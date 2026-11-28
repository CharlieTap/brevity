package dev.wasmo.brevity.example

import dev.wasmo.brevity.WasmInstance
import dev.wasmo.brevity.WasmModule
import dev.wasmo.brevity.wasi.p1.RealWasiP1Host
import dev.wasmo.brevity.wasi.p1.wasiP1World
import okio.Path.Companion.toPath
import wit.chasm.example.v0_1_0.Example
import wit.chasm.example.v0_1_0.Types
import wit.chasm.example.v0_1_0.World

class ExampleTester {
  val world = Example.World {
    object : Example.Host {
      override val exampleTypes = object : Types {}
    }
  }

  val wasmInstance = WasmInstance(
    module = exampleModule,
    worlds = listOf(wasiP1World { RealWasiP1Host() }, world),
  )

  private companion object {
    val exampleModule: WasmModule by lazy {
      WasmModule(path = System.getProperty("example.guest").toPath())
    }
  }
}
