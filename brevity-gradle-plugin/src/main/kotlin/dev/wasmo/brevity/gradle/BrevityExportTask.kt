package dev.wasmo.brevity.gradle

import okio.ByteString.Companion.toByteString
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Exports the guest functions that return Kotlin objects by reference, which `@WasmExport` can't
 * declare, by editing the linked module before any Binaryen step.
 */
@CacheableTask
abstract class BrevityExportTask : DefaultTask() {
  @get:InputFiles
  @get:PathSensitive(PathSensitivity.NAME_ONLY)
  abstract val inputWasm: ConfigurableFileCollection

  /** Lines of `<Kotlin function name>\t<export name>`. */
  @get:InputFile
  @get:PathSensitive(PathSensitivity.NONE)
  abstract val guestExports: RegularFileProperty

  @get:OutputDirectory
  abstract val outputDirectory: DirectoryProperty

  @TaskAction
  fun execute() {
    val exports = guestExports.get().asFile.readLines()
      .filter { line -> line.isNotBlank() }
      .associate { line -> line.substringBefore('\t') to line.substringAfter('\t') }

    val output = outputDirectory.get().asFile
    output.deleteRecursively()
    output.mkdirs()
    for (file in inputWasm) {
      val edited = WasmExports.add(file.readBytes().toByteString(), exports)
      output.resolve(file.name).writeBytes(edited.toByteArray())
    }
  }
}
