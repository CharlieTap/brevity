package dev.wasmo.brevity

import io.github.charlietap.chasm.embedding.shapes.Instance

abstract class World<H, G> {
  abstract val host: H
  abstract val guest: G

  @BrevityInternalApi
  abstract fun initImports(bridge: HostBridge, imports: HostImports)

  @BrevityInternalApi
  abstract fun initExports(instance: Instance)
}
