package app.morphe.patches.kimi.misc

import app.morphe.patcher.patch.Patch
import app.morphe.patcher.patch.patch
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.shared.misc.analytics.disableFirebaseCollectionPatch

@Suppress("unused")
val kimiDisableTelemetryPatch: Patch = patch(
    name = "Disable telemetry and analytics",
    description = "Disables Firebase, Google Analytics, Crashlytics, and Sessions collection in AndroidManifest.xml.",
    default = true,
) {
    compatibleWith(*AppCompatibilities.KIMI_APPS)
    dependsOn(disableFirebaseCollectionPatch)
}
