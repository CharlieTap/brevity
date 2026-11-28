@file:OptIn(BrevityInternalApi::class)

package dev.wasmo.brevity

import dev.wasmo.brevity.CoreType.I32
import io.github.charlietap.chasm.host.HostFunction
import io.github.charlietap.chasm.host.readI32
import io.github.charlietap.chasm.host.writeI32

/**
 * Standard APIs to host components.
 */
@BrevityInternalApi
internal fun HostBridge.initImports(imports: HostImports) {
  imports.function(
    $$"$root",
    "[waitable-join]",
    listOf(I32, I32),
    listOf(),
    HostFunction { parameters, _ ->
      val waitableIndex = parameters.readI32(0)
      val waitableSetIndex = parameters.readI32(1)

      val waitable = getImportedResource<Waitable>(waitableIndex)
      waitable.join(
        waitableSet = when {
          waitableSetIndex == 0 -> null
          else -> getImportedResource(waitableSetIndex)
        },
      )
    },
  )
  imports.function(
    $$"$root",
    "[waitable-set-poll]",
    listOf(I32, I32),
    listOf(I32),
    HostFunction { parameters, results ->
      val waitableSet = getImportedResource<WaitableSet>(parameters.readI32(0))
      val payloadAddress = parameters.readI32(1)
      val event = waitableSet.poll()
      memory.writeI32(payloadAddress, event.p1)
      memory.writeI32(payloadAddress + 4, event.p2)
      results.writeI32(0, event.code)
    },
  )
  imports.function(
    $$"$root",
    "[waitable-set-wait]",
    listOf(I32, I32),
    listOf(I32),
    HostFunction { parameters, results ->
      val waitableSet = getImportedResource<WaitableSet>(parameters.readI32(0))
      val payloadAddress = parameters.readI32(1)
      val event = waitableSet.wait()
      memory.writeI32(payloadAddress, event.p1)
      memory.writeI32(payloadAddress + 4, event.p2)
      results.writeI32(0, event.code)
    },
  )

  // Context get + set functions are imported with two names each.
  addStackPointerFunctions(imports, $$"$root", "[context-get-0]", "[context-set-0]")
  addStackPointerFunctions(imports, "env", "__wasm_get_stack_pointer", "__wasm_set_stack_pointer")
  addTlsBaseFunctions(imports, $$"$root", "[context-get-1]", "[context-set-1]")
  addTlsBaseFunctions(imports, "env", "__wasm_get_tls_base", "__wasm_set_tls_base")

  imports.function(
    $$"$root",
    "[waitable-set-new]",
    listOf(),
    listOf(I32),
    HostFunction { _, results ->
      val waitableSet = WaitableSet()
      waitableSet.rep = putImportedResource(waitableSet)
      waitableSet.hasRep = true
      results.writeI32(0, waitableSet.rep)
    },
  )
  imports.function(
    $$"$root",
    "[waitable-set-drop]",
    listOf(I32),
    listOf(),
    HostFunction { _, _ ->
      // TODO: implement this.
      // val result = bridge.drop<WaitableSet>(args[0].toInt())
      // result.close()
    },
  )
  imports.function(
    $$"[export]$root",
    "[task-cancel]",
    listOf(),
    listOf(),
    HostFunction { _, _ ->
      taskCancel()
    },
  )
  imports.function(
    $$"$root",
    "[subtask-cancel]",
    listOf(I32),
    listOf(I32),
    HostFunction { parameters, results ->
      val subtaskStateOrNone = subtaskCancel(parameters.readI32(0))
      results.writeI32(0, subtaskStateOrNone)
    },
  )
  imports.function(
    $$"$root",
    "[subtask-drop]",
    listOf(I32),
    listOf(),
    HostFunction { parameters, _ ->
      subtaskDrop(parameters.readI32(0))
    },
  )
}

private fun HostBridge.addStackPointerFunctions(
  imports: HostImports,
  moduleName: String,
  getSymbolName: String,
  setSymbolName: String,
) {
  imports.function(
    moduleName,
    getSymbolName,
    listOf(),
    listOf(I32),
    HostFunction { _, results ->
      results.writeI32(0, currentThread.stackPointer)
    },
  )
  imports.function(
    moduleName,
    setSymbolName,
    listOf(I32),
    listOf(),
    HostFunction { parameters, _ ->
      currentThread.stackPointer = parameters.readI32(0)
    },
  )
}

private fun HostBridge.addTlsBaseFunctions(
  imports: HostImports,
  moduleName: String,
  getSymbolName: String,
  setSymbolName: String,
) {
  imports.function(
    moduleName,
    getSymbolName,
    listOf(),
    listOf(I32),
    HostFunction { _, results ->
      results.writeI32(0, currentThread.tlsBase)
    },
  )
  imports.function(
    moduleName,
    setSymbolName,
    listOf(I32),
    listOf(),
    HostFunction { parameters, _ ->
      currentThread.tlsBase = parameters.readI32(0)
    },
  )
}
