@file:OptIn(BrevityInternalApi::class)

package dev.wasmo.brevity.integration

import assertk.assertThat
import assertk.assertions.isEqualTo
import dev.wasmo.brevity.BrevityInternalApi
import dev.wasmo.brevity.WasmInstance
import kotlin.test.Test
import kotlinx.coroutines.test.runTest

class RunWatTest {
  @Test
  fun `run wat`() = runTest {
    // (module
    //   (func (export "addTwo") (param i32 i32) (result i32)
    //     local.get 0
    //     local.get 1
    //     i32.add
    //   )
    // )
    val addTwo = byteArrayOf(
      0x00, 0x61, 0x73, 0x6d, 0x01, 0x00, 0x00, 0x00,
      0x01, 0x07, 0x01, 0x60, 0x02, 0x7f, 0x7f, 0x01, 0x7f,
      0x03, 0x02, 0x01, 0x00,
      0x07, 0x0a, 0x01, 0x06, 0x61, 0x64, 0x64, 0x54, 0x77, 0x6f, 0x00, 0x00,
      0x0a, 0x09, 0x01, 0x07, 0x00, 0x20, 0x00, 0x20, 0x01, 0x6a, 0x0b,
    )
    val wasmInstance = WasmInstance(addTwo, worlds = listOf())

    val words = longArrayOf(40, 2)
    wasmInstance.function("addTwo").call(words)
    assertThat(words[0]).isEqualTo(42L)
  }
}
