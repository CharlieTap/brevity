package dev.wasmo.brevity.kotlin.abi

import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.DOUBLE
import com.squareup.kotlinpoet.FLOAT
import com.squareup.kotlinpoet.INT
import com.squareup.kotlinpoet.LONG
import com.squareup.kotlinpoet.LONG_ARRAY
import com.squareup.kotlinpoet.TypeName
import dev.wasmo.brevity.FunctionName
import dev.wasmo.brevity.kotlin.code.CodeBuilder
import dev.wasmo.brevity.kotlin.encoders.laneName
import dev.wasmo.brevity.kotlin.expressions.CodeBlockExpression
import dev.wasmo.brevity.kotlin.expressions.KtExpression
import dev.wasmo.brevity.kotlin.expressions.KtFunction
import dev.wasmo.brevity.kotlin.expressions.makeImmediate
import dev.wasmo.brevity.kotlin.generator.Symbols
import dev.wasmo.brevity.kotlin.generator.exportFunctionName
import dev.wasmo.brevity.kotlin.generator.refFunctionName
import dev.wasmo.brevity.kotlin.generator.kotlinCoreType

/**
 * The body of a Chasm host function: lifts the parameters off the host lanes, calls
 * [abiFunction], and writes the lowered result to result slot 0.
 */
class ChasmImportFunction(
  private val abiFunction: AbiFunction,
  private val abiLift: KtFunction,
) : KtFunction {
  context(codeBuilder: CodeBuilder)
  override fun call(
    receiver: KtExpression?,
    parameters: List<KtExpression>,
  ): KtExpression {
    check(receiver == null)
    check(parameters.isEmpty())

    val coreValues = abiFunction.loweredParameterTypes.withIndex().map { (index, coreType) ->
      CodeBlockExpression(
        type = coreType.kotlinCoreType,
        nameHint = "p$index",
        code = CodeBlock.of("%N.%M(%L)", "parameters", Symbols.Chasm.read(coreType.laneName), index),
        immediate = true,
      )
    }

    val resultValue = abiLift.call(null, coreValues).makeImmediate()

    val loweredReturnType = abiFunction.loweredReturnType ?: return KtExpression.Unit
    codeBuilder.addStatement(
      "%N.%M(0, %L)",
      "results",
      Symbols.Chasm.write(loweredReturnType.laneName),
      resultValue.code,
    )
    return KtExpression.Unit
  }
}

/**
 * Calls a guest export through its [dev.wasmo.brevity.GuestFunction]: core values go into a
 * [LongArray], and the result comes back in slot 0.
 */
class ChasmExportFunction(
  private val abiFunction: AbiFunction,
) : KtFunction {
  context(codeBuilder: CodeBuilder)
  override fun call(
    receiver: KtExpression?,
    parameters: List<KtExpression>,
  ): KtExpression {
    check(receiver == null)

    val synchronouslyLifted = !abiFunction.isTask &&
      abiFunction.name.transform != FunctionName.Transform.AsyncExportCallback
    if (synchronouslyLifted) {
      codeBuilder.addStatement(
        "%L.wasmTaskHook(%T.LiftedFunctionStart)",
        codeBuilder.bridge,
        Symbols.Brevity.WasmTaskHookLocation,
      )
    }

    val function = abiFunction.name.exportFunctionName
    val loweredReturnType = abiFunction.loweredReturnType
    val slots = maxOf(parameters.size, if (loweredReturnType != null) 1 else 0)
    val words = codeBuilder.newName("words")
    if (slots == 0) {
      codeBuilder.addStatement("%N.call()", function)
    } else {
      codeBuilder.addStatement("val %N = %T(%L)", words, LONG_ARRAY, slots)
      for ((index, parameterValue) in parameters.withIndex()) {
        codeBuilder.addStatement("%N[%L] = %L", words, index, parameterValue.coreValueToLong())
      }
      codeBuilder.addStatement("%N.call(%N)", function, words)
    }

    if (synchronouslyLifted) {
      codeBuilder.addStatement(
        "%L.wasmTaskHook(%T.LiftedFunctionEnd)",
        codeBuilder.bridge,
        Symbols.Brevity.WasmTaskHookLocation,
      )
    }

    if (loweredReturnType == null) {
      return KtExpression.Unit
    }

    return CodeBlockExpression(
      type = loweredReturnType.kotlinCoreType,
      nameHint = "result",
      code = CodeBlock.of("%N[%L]", words, 0).longToCoreValue(loweredReturnType.kotlinCoreType),
      immediate = true,
    )
  }
}

/** Chasm passes every core value as a [Long] lane, so we need to convert core types. */
internal fun KtExpression.coreValueToLong(): CodeBlock = when (type) {
  FLOAT -> CodeBlock.of("%L.toBits().toLong()", code)
  DOUBLE -> CodeBlock.of("%L.toBits()", code)
  INT -> CodeBlock.of("%L.toLong()", code)
  LONG -> code
  else -> error("unexpected type: $type")
}

/** Chasm passes every core value as a [Long] lane, so we need to convert core types. */
internal fun CodeBlock.longToCoreValue(type: TypeName): CodeBlock = when (type) {
  FLOAT -> CodeBlock.of("%T.fromBits(%L.toInt())", FLOAT, this)
  DOUBLE -> CodeBlock.of("%T.fromBits(%L)", DOUBLE, this)
  INT -> CodeBlock.of("%L.toInt()", this)
  LONG -> this
  else -> error("unexpected type: $type")
}

/**
 * Calls the guest's reference-returning export: core values go into a [LongArray], and the
 * guest's own object comes back as a [io.github.charlietap.chasm.reference.StructReference].
 */
class ChasmRefExportFunction(
  private val abiFunction: AbiFunction,
) : KtFunction {
  context(codeBuilder: CodeBuilder)
  override fun call(
    receiver: KtExpression?,
    parameters: List<KtExpression>,
  ): KtExpression {
    check(receiver == null)

    codeBuilder.addStatement(
      "%L.wasmTaskHook(%T.LiftedFunctionStart)",
      codeBuilder.bridge,
      Symbols.Brevity.WasmTaskHookLocation,
    )
    val words = codeBuilder.newName("words")
    val struct = codeBuilder.newName("struct")
    codeBuilder.addStatement("val %N = %T(%L)", words, LONG_ARRAY, maxOf(parameters.size, 1))
    for ((index, parameterValue) in parameters.withIndex()) {
      codeBuilder.addStatement("%N[%L] = %L", words, index, parameterValue.coreValueToLong())
    }
    codeBuilder.addStatement(
      "val %N = %N.callReference(%N) as %T",
      struct,
      abiFunction.name.refFunctionName,
      words,
      Symbols.Chasm.StructReference,
    )
    codeBuilder.addStatement(
      "%L.wasmTaskHook(%T.LiftedFunctionEnd)",
      codeBuilder.bridge,
      Symbols.Brevity.WasmTaskHookLocation,
    )
    return CodeBlockExpression(
      type = Symbols.Chasm.StructReference,
      nameHint = "struct",
      code = CodeBlock.of("%N", struct),
      immediate = true,
    )
  }
}
