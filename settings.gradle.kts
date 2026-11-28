rootProject.name = "brevity-root"

includeBuild("brevity-build")

pluginManagement {
  repositories {
    mavenCentral()
    gradlePluginPortal()
  }
}

dependencyResolutionManagement {
  repositories {
    mavenCentral()
    // TODO: drop when Chasm 3.0.0 is on Maven Central.
    maven("https://central.sonatype.com/repository/maven-snapshots/") {
      content { includeGroup("io.github.charlietap.chasm") }
    }
  }
}

include(":brevity")
include(":brevity-cli")
include(":brevity-example")
include(":brevity-gradle-plugin")
include(":brevity-integration-tests")
include(":brevity-interop-tests")
include(":brevity-kotlin-generator")
include(":brevity-testing")
include(":brevity-wit")
include(":sample")
include(":wasi:brevity-wasi")
include(":wasi:brevity-wasi-p1")
include(":wasi:brevity-wasi-p2")
include(":wasi:brevity-wasi-p3")

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")
