package dev.wasmo.brevity

import io.github.charlietap.chasm.ExperimentalChasmApi
import io.github.charlietap.chasm.embedding.invokeUnboxed
import io.github.charlietap.chasm.embedding.prepareFunction
import io.github.charlietap.chasm.embedding.shapes.Instance
import io.github.charlietap.chasm.embedding.shapes.PreparedFunction
import io.github.charlietap.chasm.embedding.shapes.expect
import io.github.charlietap.chasm.embedding.shapes.getOrNull
import io.github.charlietap.chasm.reference.StructReference

/** A function exported by the guest, prepared once and called with core values in a [LongArray]. */
@BrevityInternalApi
class GuestFunction(
  instance: Instance,
  private val name: String,
) {
  private val prepared: PreparedFunction? = prepareFunction(instance, name).getOrNull()

  val exists: Boolean
    get() = prepared != null

  /** Parameters go in from slot 0; results come back from slot 0. */
  @OptIn(ExperimentalChasmApi::class)
  fun call(words: LongArray = NO_WORDS) {
    val prepared = prepared ?: error("guest does not export $name")
    val lanes = if (words.size >= prepared.slots) words else words.copyOf(prepared.slots)
    prepared.invokeUnboxed(lanes, NO_REFERENCES).expect(name)
    if (lanes !== words) lanes.copyInto(words, endIndex = words.size)
  }

  /** Calls a function whose single result is a Kotlin object, and returns the guest's struct. */
  @OptIn(ExperimentalChasmApi::class)
  fun callReference(words: LongArray = NO_WORDS): StructReference {
    val prepared = prepared ?: error("guest does not export $name")
    val lanes = if (words.size >= prepared.slots) words else words.copyOf(prepared.slots)
    val references = arrayOfNulls<Any>(prepared.slots)
    prepared.invokeUnboxed(lanes, references).expect(name)
    return references[0] as? StructReference ?: error("$name did not return a struct")
  }

  private companion object {
    val NO_WORDS = LongArray(0)
    val NO_REFERENCES = arrayOfNulls<Any>(0)
  }
}
