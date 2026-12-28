package com.alinawazcode.kunmit.core

/** Phase 1 has no earned time. Every selected app is blocked while monitoring is enabled. */
object BlockingPolicy {
    fun shouldBlock(
        selectedPackage: String?,
        foregroundPackage: String?,
        monitoringEnabled: Boolean,
        permissionsGranted: Boolean,
    ): Boolean =
        monitoringEnabled &&
            permissionsGranted &&
            !selectedPackage.isNullOrBlank() &&
            selectedPackage == foregroundPackage
}
