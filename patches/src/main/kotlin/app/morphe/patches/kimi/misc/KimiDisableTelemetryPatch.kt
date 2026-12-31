package app.morphe.patches.kimi.misc

import app.morphe.patcher.patch.Patch
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.shared.misc.analytics.disableFirebaseCollectionPatch

private val TELEMETRY_INIT_CLASSES = listOf(
    "Lcom/apm/insight/Npth;",
    "Lcom/bytedance/apm/insight/ApmInsight;",
)

@Suppress("unused")
val kimiDisableTelemetryPatch: Patch = patch(
    name = "Disable telemetry and analytics",
    description = "Disables Firebase, Google Analytics, Crashlytics, Sessions, and APMPlus/Npth telemetry.",
    default = true,
) {
    compatibleWith(*AppCompatibilities.KIMI_APPS)
    dependsOn(disableFirebaseCollectionPatch)

    execute {
        TELEMETRY_INIT_CLASSES.forEach { type ->
            mutableClassDefByOrNull(type)?.methods
                ?.filter { it.name == "init" && it.returnType == "V" }
                ?.forEach { it.returnEarly() }
        }
    }
}
