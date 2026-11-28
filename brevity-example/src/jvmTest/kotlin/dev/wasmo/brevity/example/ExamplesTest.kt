package dev.wasmo.brevity.example

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import dev.wasmo.brevity.Result
import kotlin.test.Test
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import wit.chasm.example.v0_1_0.ExampleEnum
import wit.chasm.example.v0_1_0.ExampleEverything
import wit.chasm.example.v0_1_0.ExampleFlags
import wit.chasm.example.v0_1_0.ExampleScalars
import wit.chasm.example.v0_1_0.ExampleVariant

@OptIn(ExperimentalUnsignedTypes::class)
class ExamplesTest {
  private val examples = ExampleTester().world.guest.examples

  @Test
  fun scalars() {
    for (value in SCALARS) {
      assertThat(examples.scalarsExample(value)).isEqualTo(value)
    }
  }

  @Test
  fun string() {
    for (value in listOf("hello, chasm", "", "a", "café über straße", "emoji 😀 and 𝄞 clef", "x".repeat(65_536))) {
      assertThat(examples.stringExample(value)).isEqualTo(value)
    }
  }

  @Test
  fun listU8() {
    val value = byteArrayOf(0, 1, -1, Byte.MIN_VALUE, Byte.MAX_VALUE).toByteString()
    assertThat(examples.listU8Example(value)).isEqualTo(value)
  }

  @Test
  fun listS8() {
    val value = byteArrayOf(0, 1, -1, Byte.MIN_VALUE, Byte.MAX_VALUE).toByteString()
    assertThat(examples.listS8Example(value)).isEqualTo(value)
  }

  @Test
  fun listU16() {
    val value = ushortArrayOf(0u, 1u, UShort.MAX_VALUE)
    assertThat(examples.listU16Example(value).toList()).isEqualTo(value.toList())
  }

  @Test
  fun listS16() {
    val value = shortArrayOf(0, -1, Short.MIN_VALUE, Short.MAX_VALUE)
    assertThat(examples.listS16Example(value).toList()).isEqualTo(value.toList())
  }

  @Test
  fun listU32() {
    val value = uintArrayOf(0u, 1u, UInt.MAX_VALUE)
    assertThat(examples.listU32Example(value).toList()).isEqualTo(value.toList())
  }

  @Test
  fun listS32() {
    val value = intArrayOf(0, -2, Int.MIN_VALUE, Int.MAX_VALUE)
    assertThat(examples.listS32Example(value).toList()).isEqualTo(value.toList())
  }

  @Test
  fun listU64() {
    val value = ulongArrayOf(0u, 1u, ULong.MAX_VALUE)
    assertThat(examples.listU64Example(value).toList()).isEqualTo(value.toList())
  }

  @Test
  fun listS64() {
    val value = longArrayOf(0, -2, Long.MIN_VALUE, Long.MAX_VALUE)
    assertThat(examples.listS64Example(value).toList()).isEqualTo(value.toList())
  }

  @Test
  fun listF32() {
    val value = floatArrayOf(0.0f, -0.0f, 1.5f, Float.NaN, Float.MAX_VALUE)
    assertThat(examples.listF32Example(value).map(Float::toRawBits)).isEqualTo(value.map(Float::toRawBits))
  }

  @Test
  fun listF64() {
    val value = doubleArrayOf(0.0, -0.0, 1.5, Double.NaN, Double.MIN_VALUE)
    assertThat(examples.listF64Example(value).map(Double::toRawBits)).isEqualTo(value.map(Double::toRawBits))
  }

  @Test
  fun listBool() {
    val value = booleanArrayOf(true, false, true)
    assertThat(examples.listBoolExample(value).toList()).isEqualTo(value.toList())
  }

  @Test
  fun listChar() {
    val value = listOf('a'.code, 0xE9, 0x1F600, 0x10FFFF)
    assertThat(examples.listCharExample(value)).isEqualTo(value)
  }

  @Test
  fun listString() {
    val value = listOf("a", "", "café", "😀")
    assertThat(examples.listStringExample(value)).isEqualTo(value)
  }

  @Test
  fun listRecord() {
    assertThat(examples.listRecordExample(SCALARS)).isEqualTo(SCALARS)
  }

  @Test
  fun listList() {
    val value = listOf(intArrayOf(1, 2), intArrayOf(), intArrayOf(-3))
    assertThat(examples.listListExample(value).map(IntArray::toList)).isEqualTo(value.map(IntArray::toList))
  }

  @Test
  fun listFixed() {
    val value = listOf(1, -2, 3, Int.MIN_VALUE)
    assertThat(examples.listFixedExample(value)).isEqualTo(value)
  }

  @Test
  fun enum() {
    for (value in ExampleEnum.entries) {
      assertThat(examples.enumExample(value)).isEqualTo(value)
    }
  }

  @Test
  fun flags() {
    val value = ExampleFlags(flag1 = true, flag2 = false, flag3 = true)
    assertThat(examples.flagsExample(value)).isEqualTo(value)
  }

  @Test
  fun variant() {
    val values = listOf(
      ExampleVariant.FloatCase(1.5),
      ExampleVariant.RecordCase(SCALARS.first()),
      ExampleVariant.StringCase("blob"),
      ExampleVariant.EmptyCase,
    )
    for (value in values) {
      assertThat(examples.variantExample(value)).isEqualTo(value)
    }
  }

  @Test
  fun option() {
    assertThat(examples.optionExample("some")).isEqualTo("some")
    assertThat(examples.optionExample(null)).isEqualTo(null)
  }

  @Test
  fun result() {
    assertThat(examples.resultExample(Result.Ok(SCALARS.first()))).isEqualTo(Result.Ok(SCALARS.first()))
    assertThat(examples.resultExample(Result.Error("nope"))).isEqualTo(Result.Error("nope"))
  }

  @Test
  fun tuple() {
    assertThat(examples.tupleExample(7 to "seven")).isEqualTo(7 to "seven")
  }

  @Test
  fun everything() {
    val value = ExampleEverything(
      nested = SCALARS.first(),
      text = "text",
      label = "label",
      enumValue = ExampleEnum.Enum2,
      flagsValue = ExampleFlags(flag1 = true, flag2 = true, flag3 = false),
      variantValue = ExampleVariant.StringCase("variant"),
      bytes = "abc".encodeUtf8(),
      ints = intArrayOf(1, 2),
      doubles = doubleArrayOf(0.5),
      tags = listOf("x", "y"),
      records = SCALARS,
      pair = 1 to "one",
      outcome = Result.Error("bad"),
    )
    val result = examples.everythingExample(value)
    assertThat(result.copy(ints = value.ints, doubles = value.doubles)).isEqualTo(value)
    assertThat(result.ints.toList()).containsExactly(1, 2)
    assertThat(result.doubles.toList()).containsExactly(0.5)
  }

  private companion object {
    val SCALARS = listOf(
      ExampleScalars(on = true, byte = -1, short = -2, int = 3, long = 4L, ubyte = 5u, ushort = 6u, uint = 7u, ulong = 8u, single = 9.5f, double = 10.5, letter = 'k'.code),
      ExampleScalars(on = true, byte = -1, short = -1, int = -1, long = -1L, ubyte = 255u, ushort = 65535u, uint = UInt.MAX_VALUE, ulong = ULong.MAX_VALUE, single = -0.0f, double = Double.MIN_VALUE, letter = 0x10FFFF),
      ExampleScalars(on = false, byte = Byte.MIN_VALUE, short = Short.MIN_VALUE, int = Int.MIN_VALUE, long = Long.MIN_VALUE, ubyte = 0u, ushort = 0u, uint = 0u, ulong = 0u, single = Float.NaN, double = Double.NaN, letter = 0),
    )
  }
}
