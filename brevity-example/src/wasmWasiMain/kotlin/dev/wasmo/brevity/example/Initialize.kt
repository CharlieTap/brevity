package dev.wasmo.brevity.example

import dev.wasmo.brevity.Result
import okio.ByteString
import wit.chasm.example.v0_1_0.Example
import wit.chasm.example.v0_1_0.ExampleEnum
import wit.chasm.example.v0_1_0.ExampleEverything
import wit.chasm.example.v0_1_0.ExampleFlags
import wit.chasm.example.v0_1_0.ExampleScalars
import wit.chasm.example.v0_1_0.ExampleVariant
import wit.chasm.example.v0_1_0.Examples
import wit.chasm.example.v0_1_0.guest

/**
 * Every function returns its argument, so each WIT type crosses into the guest and back out.
 * [EagerInitialization] triggers the side effect of initializing the exported world.
 */
@OptIn(ExperimentalStdlibApi::class, ExperimentalUnsignedTypes::class)
@EagerInitialization
val actuallyInitialize = run {
  Example.guest = object : Example.Guest {
    override val examples = object : Examples {
      override fun scalarsExample(value_: ExampleScalars) = value_
      override fun stringExample(value_: String): String {
        val middle = value_.length / 2
        return value_.substring(0, middle) + value_.substring(middle)
      }
      override fun listU8Example(value_: ByteString) = value_
      override fun listS8Example(value_: ByteString) = value_
      override fun listU16Example(value_: UShortArray) = value_
      override fun listS16Example(value_: ShortArray) = value_
      override fun listU32Example(value_: UIntArray) = value_
      override fun listS32Example(value_: IntArray) = value_
      override fun listU64Example(value_: ULongArray) = value_
      override fun listS64Example(value_: LongArray) = value_
      override fun listF32Example(value_: FloatArray) = value_
      override fun listF64Example(value_: DoubleArray) = value_
      override fun listBoolExample(value_: BooleanArray) = value_
      override fun listCharExample(value_: List<Int>) = value_
      override fun listStringExample(value_: List<String>) = value_
      override fun listRecordExample(value_: List<ExampleScalars>) = value_
      override fun listListExample(value_: List<IntArray>) = value_
      override fun listFixedExample(value_: List<Int>) = value_
      override fun enumExample(value_: ExampleEnum) = value_
      override fun flagsExample(value_: ExampleFlags) = value_
      override fun variantExample(value_: ExampleVariant) = value_
      override fun optionExample(value_: String?) = value_
      override fun resultExample(value_: Result<ExampleScalars, String>) = value_
      override fun tupleExample(value_: Pair<Int, String>) = value_
      override fun everythingExample(value_: ExampleEverything) = value_
    }
  }
}
