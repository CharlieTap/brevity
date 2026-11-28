@file:OptIn(BrevityInternalApi::class)

package wit.wasi.v0_1

import dev.wasmo.brevity.BrevityInternalApi
import dev.wasmo.brevity.CoreType.I32
import dev.wasmo.brevity.CoreType.I64
import dev.wasmo.brevity.HostBridge
import dev.wasmo.brevity.HostImports
import dev.wasmo.brevity.LinearMemory
import dev.wasmo.brevity.World
import io.github.charlietap.chasm.embedding.shapes.Instance
import io.github.charlietap.chasm.host.HostFunction
import io.github.charlietap.chasm.host.readI32
import io.github.charlietap.chasm.host.writeI32
import okio.Buffer

internal class BridgeWasi(
  override val guest: Wasi.Guest,
  override val host: Wasi.Host,
) : World<Wasi.Host, Wasi.Guest>() {
  override fun initExports(instance: Instance) {
  }

  override fun initImports(bridge: HostBridge, imports: HostImports) {
    imports.function(
      "wasi_snapshot_preview1",
      "random_get",
      listOf(I32, I32),
      listOf(I32),
      HostFunction { parameters, results ->
        val buffer = parameters.readI32(0)
        val bufferLength = parameters.readI32(1)
        val randomBytes = host.randomGet(bufferLength)
        check(randomBytes.size == bufferLength)
        bridge.memory.write(buffer, randomBytes)
        results.writeI32(0, Errno.success.ordinal)
      },
    )
    imports.function(
      "wasi_snapshot_preview1",
      "poll_oneoff",
      listOf(I32, I32, I32, I32),
      listOf(I32),
      HostFunction { parameters, results ->
        val inPointer = parameters.readI32(0)
        val outPointer = parameters.readI32(1)
        val nSubscriptions = parameters.readI32(2)
        val returnPointer = parameters.readI32(3)
        val size = pollOneoff(
          memory = bridge.memory,
          inPointer = inPointer,
          outPointer = outPointer,
          nSubscriptions = nSubscriptions,
        )
        bridge.memory.writeI32(returnPointer, size)
        results.writeI32(0, Errno.success.ordinal)
      },
    )
    imports.function(
      "wasi_snapshot_preview1",
      "clock_time_get",
      listOf(I32, I64, I32),
      listOf(I32),
      HostFunction { parameters, results ->
        val clockId = ClockId.entries[parameters.readI32(0)]
        val returnPointer = parameters.readI32(2)
        val time = host.getTime(clockId)
        bridge.memory.writeLong(returnPointer, time)
        results.writeI32(0, Errno.success.ordinal)
      },
    )
    imports.function(
      "wasi_snapshot_preview1",
      "proc_exit",
      listOf(I32),
      listOf(),
      HostFunction { parameters, _ ->
        host.procExit(parameters.readI32(0))
      },
    )
    imports.function(
      "wasi_snapshot_preview1",
      "fd_write",
      listOf(I32, I32),
      listOf(I32),
      HostFunction { _, _ ->
        error("unexpected call")
      },
    )
    imports.function(
      "wasi_snapshot_preview1",
      "fd_write",
      listOf(I32, I32, I32, I32),
      listOf(I32),
      HostFunction { parameters, results ->
        val fd = parameters.readI32(0)
        val iovs = parameters.readI32(1)
        val iovsSize = parameters.readI32(2)
        val returnPointer = parameters.readI32(3)
        val result = fdWrite(
          memory = bridge.memory,
          fd = fd,
          iovs = iovs,
          iovsSize = iovsSize,
          returnPointer = returnPointer,
        )
        results.writeI32(0, result)
      },
    )
  }

  private fun fdWrite(
    memory: LinearMemory,
    fd: Int,
    iovs: Int,
    iovsSize: Int,
    returnPointer: Int,
  ): Int {
    val buffer = Buffer()

    var iovsAddress = iovs
    for (i in 0 until iovsSize) {
      val sliceAddress = memory.readInt(iovsAddress)
      iovsAddress += 4
      val sliceSize = memory.readInt(iovsAddress)
      iovsAddress += 4

      buffer.write(memory.readBytes(sliceAddress, sliceSize))
    }

    val size = buffer.size.toInt()
    val errno = host.write(fd, buffer)
    memory.writeI32(returnPointer, size)
    return errno.ordinal
  }

  private fun pollOneoff(
    memory: LinearMemory,
    inPointer: Int,
    outPointer: Int,
    nSubscriptions: Int,
  ): Int {
    val subscriptions = List(nSubscriptions) { index ->
      val address = inPointer + 48 * index
      val userData = memory.readLong(address).toULong()

      when (memory.read(address + 8).toInt()) {
        0 -> Subscription.Clock(
          userdata = userData,
          clockId = ClockId.entries[memory.readInt(address + 16)],
          timeout = memory.readLong(address + 24).toULong(),
          precision = memory.readLong(address + 32).toULong(),
          absTime = (memory.readShort(address + 40).toInt() and 0x1) == 0x1,
        )

        1 -> Subscription.Read(
          userdata = userData,
        )

        2 -> Subscription.Write(
          userdata = userData,
        )

        else -> error("unexpected subscription")
      }
    }

    val events = host.poll(subscriptions)

    for ((i, event) in events.withIndex()) {
      val address = outPointer + i * 32
      memory.writeLong(address, event.userdata.toLong())
      memory.writeShort(address + 8, event.errno.ordinal.toShort())
      memory.writeByte(
        address + 10,
        when (event.subscription) {
          is Subscription.Clock -> 0
          is Subscription.Read -> 1
          is Subscription.Write -> 2
        }.toByte(),
      )
      memory.writeLong(address + 16, event.nbytes.toLong())
      memory.writeShort(address + 24, event.flags.toShort())
    }

    return events.size
  }

  internal class BridgeGuest : Wasi.Guest
}
