package dev.wasmo.brevity.kotlin.encoders

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.DOUBLE
import com.squareup.kotlinpoet.FLOAT
import com.squareup.kotlinpoet.buildCodeBlock
import dev.wasmo.brevity.TypeName
import dev.wasmo.brevity.ir.IrField
import dev.wasmo.brevity.kotlin.generator.Symbols
import dev.wasmo.brevity.kotlin.generator.kotlinName

class RecordEncoder(
  override val type: TypeName,
  private val kotlinType: ClassName,
  override val instanceNameHint: String,
  private val fields: List<IrField>,
  fieldEncoders: List<Encoder>,
) : AbstractRecordEncoder(fieldEncoders) {
  override fun fieldValuesToInstance(
    fieldValues: List<CodeBlock>,
  ) = buildCodeBlock {
    add("%T(⇥\n", kotlinType)
    for ((i, fieldValue) in fieldValues.withIndex()) {
      add("%N = %L,\n", fields[i].kotlinName, fieldValue)
    }
    add("⇤)")
  }

  override fun instanceToFieldValues(
    record: CodeBlock,
  ) = fields.map { field ->
    CodeBlock.of("%L.%N", record, field.kotlinName)
  }

  val fieldTypes: List<TypeName>
    get() = fields.map { it.type }

  /**
   * Builds the record from a Kotlin/Wasm object: declared field i is struct field header + i, all
   * read with one call into Chasm.
   */
  fun liftStruct(struct: CodeBlock): CodeBlock = CodeBlock.of(
    "%M(%L, %L, %L).let { fields -> %L }",
    Symbols.Brevity.ReadRecordFields,
    struct,
    KOTLIN_WASM_HEADER_FIELDS,
    fields.size,
    liftFields(CodeBlock.of("fields")),
  )

  private fun liftFields(values: CodeBlock): CodeBlock = fieldValuesToInstance(
    fields.mapIndexed { index, field ->
      val bits = CodeBlock.of("%L[%L]", values, index)
      when (field.type) {
        TypeName.Bool -> CodeBlock.of("(%L.toByte() != 0.toByte())", bits)
        TypeName.S8 -> CodeBlock.of("%L.toByte()", bits)
        TypeName.S16 -> CodeBlock.of("%L.toShort()", bits)
        TypeName.S32, TypeName.Char -> CodeBlock.of("%L.toInt()", bits)
        TypeName.S64 -> bits
        TypeName.U8 -> CodeBlock.of("%L.toUByte()", bits)
        TypeName.U16 -> CodeBlock.of("%L.toUShort()", bits)
        TypeName.U32 -> CodeBlock.of("%L.toUInt()", bits)
        TypeName.U64 -> CodeBlock.of("%L.toULong()", bits)
        TypeName.F32 -> CodeBlock.of("%T.fromBits(%L.toInt())", FLOAT, bits)
        TypeName.F64 -> CodeBlock.of("%T.fromBits(%L)", DOUBLE, bits)
        else -> error("not a scalar: ${field.type}")
      }
    },
  )
}

/**
 * Kotlin/Wasm's object header: vtable, itable, rtti, _hashCode.
 *
 * The header size and the declared-order fields after it are Kotlin compiler implementation
 * details, valid only for the Kotlin version pinned by `KOTLIN_WASM_ABI_KOTLIN_VERSION` in Brevity's
 * Gradle plugin.
 */
const val KOTLIN_WASM_HEADER_FIELDS = 4
