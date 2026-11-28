package dev.wasmo.brevity.example

import kotlin.test.Test
import okio.ByteString.Companion.toByteString

/** Per-call time of the primitive list examples by length. Runs only when EXAMPLE_TIMING is set. */
class ListTiming {
  @Test
  fun `per-call time`() {
    if (System.getenv("EXAMPLE_TIMING") == null) return
    val examples = ExampleTester().world.guest.examples

    for (length in listOf(16, 1_024, 65_536)) {
      val ints = IntArray(length) { index -> index * 31 }
      val doubles = DoubleArray(length) { index -> index * 0.5 }
      val bytes = ByteArray(length) { index -> index.toByte() }.toByteString()
      val shorts = ShortArray(length) { index -> index.toShort() }
      val booleans = BooleanArray(length) { index -> index % 3 == 0 }
      val chars = List(length) { index -> 'a'.code + index % 26 }
      val cases = listOf<Pair<String, () -> Int>>(
        "s32" to { examples.listS32Example(ints).size },
        "f64" to { examples.listF64Example(doubles).size },
        "u8" to { examples.listU8Example(bytes).size },
        "s16" to { examples.listS16Example(shorts).size },
        "bool" to { examples.listBoolExample(booleans).size },
        "char" to { examples.listCharExample(chars).size },
      )
      for ((name, call) in cases) {
        println("LIST_TIMING type=$name length=$length ns/call=${nanosPerCall(call)}")
      }
    }
  }
}
