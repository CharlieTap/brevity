package dev.wasmo.brevity.example

import kotlin.test.Test
import wit.chasm.example.v0_1_0.ExampleScalars

/** Per-call time of `scalars-example`. Runs only when EXAMPLE_TIMING is set. */
class ScalarsTiming {
  @Test
  fun `per-call time`() {
    if (System.getenv("EXAMPLE_TIMING") == null) return
    val examples = ExampleTester().world.guest.examples
    val value = ExampleScalars(on = true, byte = -1, short = -2, int = 3, long = 4L, ubyte = 5u, ushort = 6u, uint = 7u, ulong = 8u, single = 9.5f, double = 10.5, letter = 'k'.code)

    println("SCALARS_TIMING ns/call=${nanosPerCall { examples.scalarsExample(value).int }}")
  }
}
