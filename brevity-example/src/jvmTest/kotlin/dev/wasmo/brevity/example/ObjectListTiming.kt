package dev.wasmo.brevity.example

import kotlin.test.Test
import wit.chasm.example.v0_1_0.ExampleScalars

/** Per-call time of the lists of objects and the fixed list by length. Runs only when EXAMPLE_TIMING is set. */
class ObjectListTiming {
  @Test
  fun `per-call time`() {
    if (System.getenv("EXAMPLE_TIMING") == null) return
    val examples = ExampleTester().world.guest.examples

    for (length in listOf(16, 1_024, 16_384)) {
      val strings = List(length) { index -> "element $index" }
      val records = List(length) { index ->
        ExampleScalars(on = true, byte = 1, short = 2, int = index, long = 4L, ubyte = 5u, ushort = 6u, uint = 7u, ulong = 8u, single = 9.5f, double = 10.5, letter = 'k'.code)
      }
      val lists = List(length) { index -> IntArray(8) { element -> index + element } }
      val cases = listOf<Pair<String, () -> Int>>(
        "string" to { examples.listStringExample(strings).size },
        "record" to { examples.listRecordExample(records).size },
        "list" to { examples.listListExample(lists).size },
      )
      for ((name, call) in cases) {
        println("OBJECT_LIST_TIMING type=$name length=$length ns/call=${nanosPerCall(call)}")
      }
    }
    val fixed = listOf(1, -2, 3, 4)
    println("OBJECT_LIST_TIMING type=fixed length=4 ns/call=${nanosPerCall { examples.listFixedExample(fixed).size }}")
  }
}
