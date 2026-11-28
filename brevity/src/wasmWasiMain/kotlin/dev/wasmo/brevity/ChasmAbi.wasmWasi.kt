package dev.wasmo.brevity

/**
 * Returns this string with any rope folded into a single character array, so a Chasm host can
 * read its characters directly.
 *
 * This depends on a Kotlin compiler implementation detail: reading a character of a Kotlin/Wasm
 * `String` folds a rope in place. It is only valid for the Kotlin version pinned by
 * `KOTLIN_WASM_ABI_KOTLIN_VERSION` in Brevity's Gradle plugin.
 */
@BrevityInternalApi
fun String.flattened(): String {
  if (isEmpty()) return ""
  get(0)
  return this
}

/** Copies this list into an `Array` in one pass, transforming each element, so a Chasm host can read it. */
@BrevityInternalApi
inline fun <T, reified R> List<T>.toGuestArray(transform: (T) -> R): Array<R> {
  val iterator = iterator()
  return Array(size) { transform(iterator.next()) }
}
