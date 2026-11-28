package dev.wasmo.brevity.kotlin.encoders

import com.squareup.kotlinpoet.CodeBlock
import dev.wasmo.brevity.kotlin.generator.Symbols

/** The suffix of Chasm's lane readers and writers for this core type, such as `readI32`. */
val CoreType.laneName: String
  get() = when (this) {
    CoreType.F32 -> "F32"
    CoreType.F64 -> "F64"
    CoreType.I32 -> "I32"
    CoreType.I64 -> "I64"
    CoreType.Pointer -> "I32"
  }

val CoreType.valType: CodeBlock
  get() = CodeBlock.of("%T.%L", Symbols.Brevity.CoreType, laneName)
