package com.alinawazcode.kunmit.core

object BlockingPolicy {
    fun shouldBlock(
        selectedPackages: Set<String>,
        foregroundPackage: String?,
        remainingSeconds: Int,
        monitoringEnabled: Boolean,
        permissionsGranted: Boolean,
    ): Boolean =
        monitoringEnabled &&
            permissionsGranted &&
            remainingSeconds <= 0 &&
            foregroundPackage != null &&
            foregroundPackage in selectedPackages
}
