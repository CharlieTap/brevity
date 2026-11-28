@file:OptIn(UnsafeHostApi::class)

package dev.wasmo.brevity

import io.github.charlietap.chasm.embedding.compiled.unsafeBorrowBytes
import io.github.charlietap.chasm.embedding.compiled.unsafeBorrowChars
import io.github.charlietap.chasm.embedding.compiled.unsafeBorrowDoubles
import io.github.charlietap.chasm.embedding.compiled.unsafeBorrowFloats
import io.github.charlietap.chasm.embedding.compiled.unsafeBorrowInts
import io.github.charlietap.chasm.embedding.compiled.unsafeBorrowLongs
import io.github.charlietap.chasm.embedding.compiled.unsafeBorrowReferences
import io.github.charlietap.chasm.embedding.reference.readStructField
import io.github.charlietap.chasm.embedding.reference.readStructFields
import io.github.charlietap.chasm.embedding.reference.readStructReference
import io.github.charlietap.chasm.host.UnsafeHostApi
import io.github.charlietap.chasm.reference.ArrayReference
import io.github.charlietap.chasm.reference.StructReference
import okio.ByteString
import okio.ByteString.Companion.toByteString

/**
 * Builds a host [String] from a Kotlin/Wasm guest's own `String` object.
 *
 * This depends on Kotlin compiler implementation details: the layout of Kotlin/Wasm's `String`
 * (`leftIfInSum`, `length` and `_chars` after the object header) and the guest having folded any
 * rope with `flattened()` before returning it. It is only valid for the Kotlin version pinned by
 * `KOTLIN_WASM_ABI_KOTLIN_VERSION` in Brevity's Gradle plugin.
 */
@BrevityInternalApi
fun liftKotlinString(string: StructReference): String {
  check(readStructReference(string, LEFT_IF_IN_SUM) == null) { "the guest returned an unflattened string" }
  val length = readStructField(string, LENGTH).toInt()
  val chars = unsafeBorrowChars(readStructReference(string, CHARS) as ArrayReference)
  return String(chars, 0, length)
}

/**
 * Reads [count] numeric fields of a Kotlin/Wasm guest's record object, starting at field
 * [offset], with one call into Chasm.
 */
@BrevityInternalApi
fun readRecordFields(record: StructReference, offset: Int, count: Int): LongArray {
  val buffer = LongArray(count)
  readStructFields(record, offset, buffer)
  return buffer
}

/*
 * The array lifts below build host arrays from a Kotlin/Wasm guest's own primitive array objects.
 * Each object holds its elements in a GC array in the field after the object header; the guest's
 * 16-bit arrays arrive as a CharArray and its Boolean and Byte arrays as a ByteArray. Both are
 * Kotlin compiler implementation details, only valid for the Kotlin version pinned by
 * `KOTLIN_WASM_ABI_KOTLIN_VERSION` in Brevity's Gradle plugin. Each lift copies, so the host never
 * shares an array with the guest.
 */

@BrevityInternalApi
fun liftIntArray(array: StructReference): IntArray {
  return unsafeBorrowInts(storage(array)).copyOf()
}

/** Lifts an `IntArray` that WIT requires to hold exactly [size] elements. */
@BrevityInternalApi
fun liftIntArray(array: StructReference, size: Int): IntArray {
  val ints = liftIntArray(array)
  check(ints.size == size) { "expected $size elements, but the guest returned ${ints.size}" }
  return ints
}

@BrevityInternalApi
fun liftLongArray(array: StructReference): LongArray {
  return unsafeBorrowLongs(storage(array)).copyOf()
}

@BrevityInternalApi
fun liftFloatArray(array: StructReference): FloatArray {
  return unsafeBorrowFloats(storage(array)).copyOf()
}

@BrevityInternalApi
fun liftDoubleArray(array: StructReference): DoubleArray {
  return unsafeBorrowDoubles(storage(array)).copyOf()
}

@BrevityInternalApi
fun liftShortArray(array: StructReference): ShortArray {
  val chars = unsafeBorrowChars(storage(array))
  return ShortArray(chars.size) { index -> chars[index].code.toShort() }
}

@BrevityInternalApi
fun liftBooleanArray(array: StructReference): BooleanArray {
  val bytes = unsafeBorrowBytes(storage(array))
  return BooleanArray(bytes.size) { index -> bytes[index] != 0.toByte() }
}

@BrevityInternalApi
fun liftByteString(array: StructReference): ByteString {
  return unsafeBorrowBytes(storage(array)).toByteString()
}

/**
 * Lifts a guest's `Array` of objects, lifting each element with [liftElement]. A Kotlin/Wasm
 * `Array` keeps its elements in a GC array of references after the object header.
 */
@BrevityInternalApi
inline fun <T> liftList(array: StructReference, liftElement: (StructReference) -> T): List<T> {
  val elements = unsafeBorrowReferences(arrayStorage(array))
  return List(elements.size) { index -> liftElement(elements[index] as StructReference) }
}

/** Lifts a guest's `Array` of objects that WIT requires to hold exactly [size] elements. */
@BrevityInternalApi
inline fun <T> liftList(array: StructReference, size: Int, liftElement: (StructReference) -> T): List<T> {
  val elements = liftList(array, liftElement)
  check(elements.size == size) { "expected $size elements, but the guest returned ${elements.size}" }
  return elements
}

@PublishedApi
internal fun arrayStorage(array: StructReference): ArrayReference {
  return storage(array)
}

private fun storage(array: StructReference): ArrayReference {
  return readStructReference(array, STORAGE) as ArrayReference
}

private const val STORAGE = 4
private const val LEFT_IF_IN_SUM = 4
private const val LENGTH = 5
private const val CHARS = 6
