package dev.wasmo.brevity.example

/** Median nanoseconds per call over three 50 ms rounds after a 200 ms warm-up. */
fun nanosPerCall(call: () -> Int): Long {
  var sink = 0L
  val warmUpEnd = System.nanoTime() + WARM_UP_NANOS
  while (System.nanoTime() < warmUpEnd) {
    sink += call()
  }
  val rounds = LongArray(ROUNDS) {
    var calls = 0
    val start = System.nanoTime()
    var now = start
    while (now - start < ROUND_NANOS) {
      sink += call()
      calls++
      now = System.nanoTime()
    }
    (now - start) / calls
  }
  check(sink != Long.MIN_VALUE)
  return rounds.sorted()[ROUNDS / 2]
}

private const val WARM_UP_NANOS = 200_000_000L
private const val ROUND_NANOS = 50_000_000L
private const val ROUNDS = 3
