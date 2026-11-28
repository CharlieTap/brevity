package dev.wasmo.brevity

import io.github.charlietap.chasm.embedding.function
import io.github.charlietap.chasm.embedding.shapes.Import
import io.github.charlietap.chasm.embedding.shapes.Store
import io.github.charlietap.chasm.host.HostFunction
import io.github.charlietap.chasm.type.FunctionType
import io.github.charlietap.chasm.type.NumberType
import io.github.charlietap.chasm.type.ResultType
import io.github.charlietap.chasm.type.ValueType

/** Host functions that worlds offer to the guest, collected before instantiation. */
@BrevityInternalApi
class HostImports internal constructor(
  private val store: Store,
) {
  private val imports = mutableListOf<Import>()

  fun function(
    moduleName: String,
    name: String,
    parameters: List<ValueType>,
    results: List<ValueType>,
    body: HostFunction,
  ) {
    val type = FunctionType(ResultType(parameters), ResultType(results))
    imports += Import(moduleName, name, function(store, type, body))
  }

  internal fun build(): List<Import> = imports
}

@BrevityInternalApi
object CoreType {
  val I32: ValueType = ValueType.Number(NumberType.I32)
  val I64: ValueType = ValueType.Number(NumberType.I64)
  val F32: ValueType = ValueType.Number(NumberType.F32)
  val F64: ValueType = ValueType.Number(NumberType.F64)
}
