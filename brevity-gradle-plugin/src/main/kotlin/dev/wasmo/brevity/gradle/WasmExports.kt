package dev.wasmo.brevity.gradle

import okio.Buffer
import okio.ByteString
import okio.ByteString.Companion.encodeUtf8

/**
 * Adds function exports to a linked core module. Only the export section changes; every other
 * section is copied byte for byte, so function indices and code offsets stay the same.
 */
internal object WasmExports {
  private const val CUSTOM = 0
  private const val EXPORT = 7
  private const val FUNCTION_NAMES = 1
  private const val FUNCTION_KIND = 0

  /** Adds one export per entry of [exports]: function name in the name section → export name. */
  fun add(wasm: ByteString, exports: Map<String, String>): ByteString {
    val sections = sections(wasm)
    val indices = functionIndices(wasm, sections, exports.keys)
    val exportSection = sections.singleOrNull { section -> section.id == EXPORT }
      ?: error("module has no export section")

    val out = Buffer()
    out.write(wasm, 0, 8)
    for (section in sections) {
      if (section !== exportSection) {
        out.write(wasm, section.start, section.end - section.start)
        continue
      }

      val reader = Reader(wasm, section.payloadStart, section.end)
      val count = reader.u32()
      val existingEntries = reader.position
      repeat(count) {
        val name = reader.name()
        check(name !in exports.values) { "module already exports $name" }
        reader.byte()
        reader.u32()
      }

      val payload = Buffer()
      payload.writeU32(count + exports.size)
      payload.write(wasm, existingEntries, section.end - existingEntries)
      for ((function, export) in exports) {
        val name = export.encodeUtf8()
        payload.writeU32(name.size)
        payload.write(name)
        payload.writeByte(FUNCTION_KIND)
        payload.writeU32(indices.getValue(function))
      }

      out.writeByte(EXPORT)
      out.writeU32(payload.size.toInt())
      out.writeAll(payload)
    }
    return out.readByteString()
  }

  private class Section(val id: Int, val start: Int, val payloadStart: Int, val end: Int)

  private fun sections(wasm: ByteString): List<Section> = buildList {
    val reader = Reader(wasm, 8, wasm.size)
    while (!reader.exhausted()) {
      val start = reader.position
      val id = reader.byte()
      val size = reader.u32()
      add(Section(id, start, reader.position, reader.position + size))
      reader.position += size
    }
  }

  /** Function indices by name. A name held by several functions or by none is an error. */
  private fun functionIndices(
    wasm: ByteString,
    sections: List<Section>,
    wanted: Set<String>,
  ): Map<String, Int> {
    val found = mutableMapOf<String, MutableList<Int>>()
    for (section in sections) {
      if (section.id != CUSTOM) continue
      val reader = Reader(wasm, section.payloadStart, section.end)
      if (reader.name() != "name") continue
      while (!reader.exhausted()) {
        val id = reader.byte()
        val size = reader.u32()
        val end = reader.position + size
        if (id == FUNCTION_NAMES) {
          repeat(reader.u32()) {
            val index = reader.u32()
            val name = reader.name()
            if (name in wanted) found.getOrPut(name) { mutableListOf() } += index
          }
        }
        reader.position = end
      }
    }
    return wanted.associateWith { name ->
      val indices = found[name]
        ?: error("no function named $name; was the module linked without a name section?")
      indices.singleOrNull() ?: error("${indices.size} functions are named $name")
    }
  }

  private class Reader(
    private val bytes: ByteString,
    var position: Int,
    private val limit: Int,
  ) {
    fun exhausted() = position >= limit

    fun byte(): Int = bytes[position++].toInt() and 0xff

    fun u32(): Int {
      var result = 0
      var shift = 0
      while (true) {
        val byte = byte()
        result = result or ((byte and 0x7f) shl shift)
        if (byte and 0x80 == 0) return result
        shift += 7
      }
    }

    fun name(): String {
      val size = u32()
      return bytes.substring(position, position + size).utf8().also { position += size }
    }
  }

  private fun Buffer.writeU32(value: Int) {
    var remaining = value
    while (true) {
      val byte = remaining and 0x7f
      remaining = remaining ushr 7
      if (remaining == 0) {
        writeByte(byte)
        return
      }
      writeByte(byte or 0x80)
    }
  }
}
