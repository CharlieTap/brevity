package dev.wasmo.brevity

@BrevityInternalApi
class MemoryAllocator internal constructor(
  private val cabiRealloc: GuestFunction,
) {
  /** Invoke `cabi_realloc(originalAddress, originalSize, align, newSize)`. */
  fun allocate(byteCount: Int): Int {
    val words = LongArray(4)
    words[3] = byteCount.toLong()
    cabiRealloc.call(words)
    return words[0].toInt()
  }
}

/** Returns the smallest int greater or equal to this, and that equally divides [alignment]. */
@BrevityInternalApi
fun Int.alignTo(alignment: Int): Int =
  ((this + alignment - 1) / alignment) * alignment
