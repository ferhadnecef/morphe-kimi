package app.morphe.patches.shared.misc.extension

import app.morphe.patcher.patch.patch

internal val kimiSettingsExtensionPatch = patch {
    dependsOn(
        sharedPatchesMenuExtensionPatch,
        sharedPatchesAboutExtensionPatch,
        sharedHostedComponentsExtensionPatch,
        sharedNightModeExtensionPatch,
        sharedDocumentPickerExtensionPatch,
        sharedDimensionsExtensionPatch,
        sharedActivityCallbacksAdapterExtensionPatch,
    )
    extendWithLicensed("extensions/hxreborn/kimi-settings.mpe")
}

internal val kimiTextWaveExtensionPatch = patch {
    dependsOn(kimiSettingsExtensionPatch)
    extendWithLicensed("extensions/hxreborn/kimi-textwave.mpe")
}

internal val kimiWallpaperExtensionPatch = patch {
    dependsOn(kimiSettingsExtensionPatch, sharedPatchesSavedDataExtensionPatch)
    extendWithLicensed("extensions/hxreborn/kimi-wallpaper.mpe")
}
