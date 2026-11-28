package dev.wasmo.brevity

import io.github.charlietap.chasm.embedding.memory.readByte
import io.github.charlietap.chasm.embedding.memory.readBytes
import io.github.charlietap.chasm.embedding.memory.readInt
import io.github.charlietap.chasm.embedding.memory.readLong
import io.github.charlietap.chasm.embedding.memory.readShort
import io.github.charlietap.chasm.embedding.memory.readUtf8String
import io.github.charlietap.chasm.embedding.memory.writeByte
import io.github.charlietap.chasm.embedding.memory.writeBytes
import io.github.charlietap.chasm.embedding.memory.writeInt
import io.github.charlietap.chasm.embedding.memory.writeLong
import io.github.charlietap.chasm.embedding.memory.writeShort
import io.github.charlietap.chasm.embedding.shapes.Memory

/** The guest's exported linear memory. */
@BrevityInternalApi
class LinearMemory internal constructor(
  private val memory: Memory,
) {
  fun read(address: Int): Byte = readByte(memory, address)

  fun readShort(address: Int): Short = readShort(memory, address)

  fun readInt(address: Int): Int = readInt(memory, address)

  fun readLong(address: Int): Long = readLong(memory, address)

  fun readBytes(address: Int, byteCount: Int): ByteArray =
    readBytes(memory, ByteArray(byteCount), address, byteCount)

  fun readString(address: Int, byteCount: Int): String = readUtf8String(memory, address, byteCount)

  fun write(address: Int, bytes: ByteArray) = writeBytes(memory, address, bytes)

  fun writeByte(address: Int, value: Byte) = writeByte(memory, address, value)

  fun writeShort(address: Int, value: Short) = writeShort(memory, address, value)

  fun writeI32(address: Int, value: Int) = writeInt(memory, address, value)

  fun writeLong(address: Int, value: Long) = writeLong(memory, address, value)
}
