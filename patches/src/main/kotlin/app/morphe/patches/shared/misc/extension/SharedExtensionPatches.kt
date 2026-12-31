/*
 * Copyright © 2026 hxreborn
 * https://github.com/hxreborn/morphe-patches
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */
package app.morphe.patches.shared.misc.extension

import app.morphe.patcher.patch.patch
import app.morphe.patches.all.misc.resources.addAppResources
import app.morphe.patches.all.misc.resources.addResourcesPatch
import app.morphe.patches.shared.misc.patchesmenu.managerQueriesPatch


internal val sharedActivityCallbacksAdapterExtensionPatch = patch {
    extendWithLicensed("extensions/hxreborn/shared-activity-callbacks-adapter.mpe")
}

internal val sharedDimensionsExtensionPatch = patch {
    extendWithLicensed("extensions/hxreborn/shared-dimensions.mpe")
}

internal val sharedGmsSignInExtensionPatch = patch {
    extendWithLicensed("extensions/hxreborn/shared-gms-sign-in.mpe")
}

internal val sharedMicroGExtensionPatch = patch {
    extendWithLicensed("extensions/hxreborn/shared-microg.mpe")
}

internal val sharedNightModeExtensionPatch = patch {
    extendWithLicensed("extensions/hxreborn/shared-night-mode.mpe")
}

internal val sharedMicroGStartupExtensionPatch = patch {
    dependsOn(
        sharedMicroGExtensionPatch,
        sharedNightModeExtensionPatch,
        sharedDimensionsExtensionPatch,
        sharedActivityCallbacksAdapterExtensionPatch,
    )
    extendWithLicensed("extensions/hxreborn/shared-microg-startup.mpe")
}

internal val sharedHostedComponentsExtensionPatch = patch {
    extendWithLicensed("extensions/hxreborn/shared-hosted-components.mpe")
}

internal val sharedStreamsExtensionPatch = patch {
    extendWithLicensed("extensions/hxreborn/shared-streams.mpe")
}

internal val sharedVersionCodeExtensionPatch = patch {
    extendWithLicensed("extensions/hxreborn/shared-version-code.mpe")
}

internal val sharedPatchesMenuLayoutExtensionPatch = patch {
    extendWithLicensed("extensions/hxreborn/shared-patches-menu-layout.mpe")
}

internal val sharedPatchesMenuExtensionPatch = patch {
    dependsOn(sharedPatchesMenuLayoutExtensionPatch, morpheLibraryCoreExtensionPatch, addResourcesPatch)
    extendWithLicensed("extensions/hxreborn/shared-patches-menu.mpe")
    execute {
        addAppResources("patchesmenu")
    }
}

internal val sharedLoadingIndicatorShapesExtensionPatch = patch {
    extendWithLicensed("extensions/hxreborn/shared-loading-indicator-shapes.mpe")
}

internal val sharedLoadingIndicatorViewExtensionPatch = patch {
    dependsOn(sharedLoadingIndicatorShapesExtensionPatch)
    extendWithLicensed("extensions/hxreborn/shared-loading-indicator-view.mpe")
}

internal val sharedPatchesAboutExtensionPatch = patch {
    dependsOn(sharedPatchesMenuExtensionPatch, sharedLoadingIndicatorViewExtensionPatch, sharedStreamsExtensionPatch, managerQueriesPatch)
    extendWithLicensed("extensions/hxreborn/shared-patches-about.mpe")
}

internal val sharedDocumentPickerExtensionPatch = patch {
    extendWithLicensed("extensions/hxreborn/shared-document-picker.mpe")
}

internal val sharedPatchesSavedDataExtensionPatch = patch {
    dependsOn(sharedPatchesMenuExtensionPatch, sharedDocumentPickerExtensionPatch)
    extendWithLicensed("extensions/hxreborn/shared-patches-saved-data.mpe")
}
