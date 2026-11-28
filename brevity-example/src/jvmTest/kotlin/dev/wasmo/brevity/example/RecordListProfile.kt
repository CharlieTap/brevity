package dev.wasmo.brevity.example

import java.nio.file.Path
import java.time.Duration
import jdk.jfr.Recording
import kotlin.test.Test
import wit.chasm.example.v0_1_0.ExampleScalars

/** Records a JFR profile of `list-record-example` with 16,384 records. Runs only when EXAMPLE_PROFILE names an output file. */
class RecordListProfile {
  @Test
  fun `record list profile`() {
    val output = System.getenv("EXAMPLE_PROFILE") ?: return
    val examples = ExampleTester().world.guest.examples
    val records = List(16_384) { index ->
      ExampleScalars(on = true, byte = 1, short = 2, int = index, long = 4L, ubyte = 5u, ushort = 6u, uint = 7u, ulong = 8u, single = 9.5f, double = 10.5, letter = 'k'.code)
    }
    var sink = 0L

    repeat(200) { sink += examples.listRecordExample(records).size }
    Recording().use { recording ->
      recording.enable("jdk.ExecutionSample").withPeriod(Duration.ofMillis(1))
      recording.start()
      val end = System.nanoTime() + 5_000_000_000L
      var calls = 0
      while (System.nanoTime() < end) {
        sink += examples.listRecordExample(records).size
        calls++
      }
      recording.stop()
      recording.dump(Path.of(output))
      println("RECORD_PROFILE calls=$calls ns/call=${5_000_000_000L / calls}")
    }
    check(sink != 0L)
  }
}
