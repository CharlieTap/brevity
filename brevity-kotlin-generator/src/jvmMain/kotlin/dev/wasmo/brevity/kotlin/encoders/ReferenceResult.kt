package dev.wasmo.brevity.kotlin.encoders

import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.ARRAY
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.TypeName as KtTypeName
import dev.wasmo.brevity.TypeName
import dev.wasmo.brevity.kotlin.generator.Symbols

/**
 * A result that a Kotlin/Wasm guest returns as its own object instead of through linear memory:
 * the type the guest's reference-returning function declares, the value it returns, and how the
 * host lifts that object.
 */
class ReferenceResult(
  val guestType: KtTypeName,
  private val guestValue: (CodeBlock) -> CodeBlock,
  private val hostValue: (CodeBlock) -> CodeBlock,
) {
  fun guestReturn(result: CodeBlock): CodeBlock = guestValue(result)

  fun hostLift(reference: CodeBlock): CodeBlock = hostValue(reference)
}

/** Returns how a result of [encoder] travels by reference, or null if it stays in linear memory. */
fun referenceResult(
  encoder: Encoder,
  kotlinType: KtTypeName,
  depth: Int = 0,
): ReferenceResult? {
  return when (encoder) {
    StringEncoder -> ReferenceResult(
      guestType = kotlinType,
      guestValue = { result -> CodeBlock.of("%L.%M()", result, Symbols.Brevity.Flattened) },
      hostValue = { reference -> CodeBlock.of("%M(%L)", Symbols.Brevity.LiftKotlinString, reference) },
    )

    is RecordEncoder -> if (encoder.fieldTypes.all { type -> type.isScalar }) {
      ReferenceResult(
        guestType = kotlinType,
        guestValue = { result -> result },
        hostValue = encoder::liftStruct,
      )
    } else {
      null
    }

    is ByteStringEncoder -> ReferenceResult(
      guestType = Symbols.Kotlin.ByteArray,
      guestValue = { result -> CodeBlock.of("%L.toByteArray()", result) },
      hostValue = { reference -> CodeBlock.of("%M(%L)", Symbols.Brevity.LiftByteString, reference) },
    )

    is DynamicListEncoder -> primitiveListResult(encoder.elementEncoder.type, kotlinType)
      ?: objectListResult(
        elementEncoder = encoder.elementEncoder,
        elementType = (encoder.listType as ParameterizedTypeName).typeArguments.single(),
        size = null,
        depth = depth,
      )

    is StaticListEncoder -> fixedListResult(encoder, depth)

    else -> null
  }
}

private fun primitiveListResult(
  elementType: TypeName,
  kotlinType: KtTypeName,
): ReferenceResult? {
  return when (elementType) {
    TypeName.S32 -> arrayResult(kotlinType, Symbols.Brevity.LiftIntArray)
    TypeName.U32 -> arrayResult(kotlinType, Symbols.Brevity.LiftIntArray, AS_UINT_ARRAY)
    TypeName.S64 -> arrayResult(kotlinType, Symbols.Brevity.LiftLongArray)
    TypeName.U64 -> arrayResult(kotlinType, Symbols.Brevity.LiftLongArray, AS_ULONG_ARRAY)
    TypeName.F32 -> arrayResult(kotlinType, Symbols.Brevity.LiftFloatArray)
    TypeName.F64 -> arrayResult(kotlinType, Symbols.Brevity.LiftDoubleArray)
    TypeName.S16 -> arrayResult(kotlinType, Symbols.Brevity.LiftShortArray)
    TypeName.U16 -> arrayResult(kotlinType, Symbols.Brevity.LiftShortArray, AS_USHORT_ARRAY)
    TypeName.Bool -> arrayResult(kotlinType, Symbols.Brevity.LiftBooleanArray)
    TypeName.Char -> ReferenceResult(
      guestType = Symbols.Kotlin.IntArray,
      guestValue = { result -> CodeBlock.of("%L.%M()", result, TO_INT_ARRAY) },
      hostValue = { reference -> CodeBlock.of("%M(%L).%M()", Symbols.Brevity.LiftIntArray, reference, AS_LIST) },
    )
    else -> null
  }
}

/**
 * A list of values that travel by reference themselves: the guest copies its list into an
 * `Array`, preparing each element, and the host lifts each element of that array.
 */
private fun objectListResult(
  elementEncoder: Encoder,
  elementType: KtTypeName,
  size: UInt?,
  depth: Int,
): ReferenceResult? {
  val element = referenceResult(elementEncoder, elementType, depth + 1) ?: return null
  val elementName = CodeBlock.of("%N", "element" + if (depth == 0) "" else "$depth")
  val elementGuestValue = element.guestReturn(elementName)
  val elementHostValue = element.hostLift(elementName)
  return ReferenceResult(
    guestType = ARRAY.parameterizedBy(element.guestType),
    guestValue = { result ->
      when (elementGuestValue) {
        elementName -> CodeBlock.of("%L.%M()", result, TO_TYPED_ARRAY)
        else -> CodeBlock.of("%L.%M { %L -> %L }", result, Symbols.Brevity.ToGuestArray, elementName, elementGuestValue)
      }
    },
    hostValue = { reference ->
      when (size) {
        null -> CodeBlock.of("%M(%L) { %L -> %L }", Symbols.Brevity.LiftList, reference, elementName, elementHostValue)
        else -> CodeBlock.of("%M(%L, %L) { %L -> %L }", Symbols.Brevity.LiftList, reference, size.toInt(), elementName, elementHostValue)
      }
    },
  )
}

/** A fixed-size list: Brevity's `List<Int>` for `s32` elements goes as an `IntArray`, other elements as objects. */
private fun fixedListResult(
  encoder: StaticListEncoder,
  depth: Int,
): ReferenceResult? {
  val size = checkNotNull((encoder.type as TypeName.List).size)
  return when (encoder.elementEncoder.type) {
    TypeName.S32 -> ReferenceResult(
      guestType = Symbols.Kotlin.IntArray,
      guestValue = { result -> CodeBlock.of("%L.%M()", result, TO_INT_ARRAY) },
      hostValue = { reference -> CodeBlock.of("%M(%L, %L).%M()", Symbols.Brevity.LiftIntArray, reference, size.toInt(), AS_LIST) },
    )
    else -> objectListResult(encoder.elementEncoder, encoder.elementType, size, depth)
  }
}

private fun arrayResult(
  kotlinType: KtTypeName,
  lift: MemberName,
  view: MemberName? = null,
): ReferenceResult {
  return ReferenceResult(
    guestType = kotlinType,
    guestValue = { result -> result },
    hostValue = { reference ->
      when (view) {
        null -> CodeBlock.of("%M(%L)", lift, reference)
        else -> CodeBlock.of("%M(%L).%M()", lift, reference, view)
      }
    },
  )
}

private val AS_UINT_ARRAY = MemberName("kotlin.collections", "asUIntArray", isExtension = true)
private val AS_ULONG_ARRAY = MemberName("kotlin.collections", "asULongArray", isExtension = true)
private val AS_USHORT_ARRAY = MemberName("kotlin.collections", "asUShortArray", isExtension = true)
private val AS_LIST = MemberName("kotlin.collections", "asList", isExtension = true)
private val TO_INT_ARRAY = MemberName("kotlin.collections", "toIntArray", isExtension = true)
private val TO_TYPED_ARRAY = MemberName("kotlin.collections", "toTypedArray", isExtension = true)

private val TypeName.isScalar: Boolean
  get() = when (this) {
    TypeName.Bool, TypeName.S8, TypeName.S16, TypeName.S32, TypeName.S64,
    TypeName.U8, TypeName.U16, TypeName.U32, TypeName.U64,
    TypeName.F32, TypeName.F64, TypeName.Char,
    -> true

    else -> false
  }
