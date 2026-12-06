package dev.own.hooks.core

import dev.own.product.FeatureAssembly

/** Stable facade retained for existing module and script integrations. */
object FeatureRegistry {
    @JvmStatic
    fun createDefaultManager(): FeatureManager = FeatureAssembly.create()
}
