package dev.wasmo.brevity.example

import kotlin.test.Test

/** Per-call time of `string-example` by length and text. Runs only when EXAMPLE_TIMING is set. */
class StringTiming {
  @Test
  fun `per-call time`() {
    if (System.getenv("EXAMPLE_TIMING") == null) return
    val examples = ExampleTester().world.guest.examples

    for ((text, unit) in listOf("ascii" to "a", "latin" to "é", "emoji" to "😀")) {
      for (length in listOf(16, 1_024, 65_536)) {
        val value = unit.repeat(length / unit.length)
        println("STRING_TIMING text=$text length=$length ns/call=${nanosPerCall { examples.stringExample(value).length }}")
      }
    }
  }
}
