/*
 * Copyright © 2026 hxreborn
 * https://github.com/hxreborn/morphe-patches
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */
package app.morphe.patches.shared.misc.patchesmenu

import app.morphe.patcher.patch.Compatibility
import app.morphe.patches.BundlePatches
import app.morphe.patches.shared.compat.AppCompatibilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val MAIL_PACKAGE = "ch.protonmail.android"

internal class PatchCatalogTest {
    private val compatibilities: List<Compatibility> = AppCompatibilities::class.java.declaredFields
        .filter { Compatibility::class.java.isAssignableFrom(it.type) }
        .map { field -> field.isAccessible = true; field.get(AppCompatibilities) as Compatibility }

    private fun declaredNames(packageName: String) = BundlePatches.declared.map { it.patch }
        .filter { patch -> patch.name != null && patch.compatibility.orEmpty().any { it.packageName == packageName } }
        .map { it.name }
        .toSet()

    @Test
    fun `catalog equals the declared named patches of every package`() {
        // given
        val packageNames = compatibilities.mapNotNull { it.packageName }.distinct()

        // then
        packageNames.forEach { packageName ->
            assertEquals(declaredNames(packageName), patchCatalog(packageName).map { it.first }.toSet(), packageName)
        }
    }

    @Test
    fun `catalog lines of other packages and blank names are skipped`() {
        // given
        val lines = listOf("a.b\tFirst\tOne.", "c.d\tOther\tTwo.", "a.b\t\tBlank.", "a.b\tSecond", "a.b\tFirst\tAgain.")

        // when
        val catalog = parseCatalog(lines, "a.b")

        // then
        assertEquals(listOf("First" to "One.", "Second" to ""), catalog)
    }
}
