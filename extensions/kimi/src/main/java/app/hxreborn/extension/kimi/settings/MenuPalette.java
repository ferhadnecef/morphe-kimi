/*
 * Copyright © 2026 hxreborn
 * https://github.com/hxreborn/morphe-patches
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to
 * this code.
 */
package app.hxreborn.extension.kimi.settings;

import android.content.Context;
import android.content.res.Configuration;

import app.hxreborn.extension.kimi.PatchSettings;

final class MenuPalette {

    private static final int LIGHT_SCREEN_BACKGROUND = 0xFFF8F8F8;

    private static final int DARK_SCREEN_BACKGROUND = 0xFF1E1E1E;

    private static final int AMOLED_SCREEN_BACKGROUND = 0xFF000000;

    private static final int LIGHT_CARD_SURFACE = 0xFFFFFFFF;

    private static final int DARK_CARD_SURFACE = 0xFF292929;

    private static final int LIGHT_DIVIDER = 0xFFEDEDED;

    private static final int DARK_DIVIDER = 0xFF3C3C3D;

    private static final int LIGHT_PRIMARY_TEXT = 0xFF0F0F0F;

    private static final int DARK_PRIMARY_TEXT = 0xFFF8F8F8;

    private static final int SECONDARY_TEXT = 0xFF8E9094;

    final boolean dark;

    final int screenBackground;

    final int cardSurface;

    final int divider;

    final int primaryText;

    final int secondaryText;

    final int accent;

    private MenuPalette(boolean dark, int accent) {
        this.dark = dark;
        this.accent = accent;
        int darkBackground = PatchSettings.amoledTheme() ? AMOLED_SCREEN_BACKGROUND : DARK_SCREEN_BACKGROUND;
        int bg = dark ? darkBackground : LIGHT_SCREEN_BACKGROUND;
        int styleId = AppliedPatches.isApplied(AppliedPatches.GLASS_THEME)
                ? PatchSettings.integer(PatchSettings.GLASS_THEME_STYLE, 0) : 0;
        if (styleId != 0) {
            int transparency = Math.max(10, Math.min(95, PatchSettings.integer(PatchSettings.GLASS_THEME_TRANSPARENCY, 55)));
            int alpha = Math.round(255 * (100 - transparency) / 100f);
            if (styleId == 2) {
                alpha = Math.min(255, Math.round(alpha + 255 * 0.12f));
            }
            alpha = Math.max(12, Math.min(255, alpha));
            bg = (bg & 0x00FFFFFF) | (alpha << 24);
        }
        this.screenBackground = bg;
        this.cardSurface = dark ? DARK_CARD_SURFACE : LIGHT_CARD_SURFACE;
        this.divider = dark ? DARK_DIVIDER : LIGHT_DIVIDER;
        this.primaryText = dark ? DARK_PRIMARY_TEXT : LIGHT_PRIMARY_TEXT;
        this.secondaryText = SECONDARY_TEXT;
    }

    static MenuPalette read(Context context) {
        boolean dark = HostTheme.isDark(context);
        int id = accentColorId();
        int accent = (id != 0) ? themedContext(context, dark).getColor(id) : (dark ? 0xFF38BDF8 : 0xFF0284C7);
        return new MenuPalette(dark, accent);
    }

    private static int accentColorId() {
        return 0;
    }

    private static Context themedContext(Context context, boolean dark) {
        Configuration configuration = new Configuration(context.getResources().getConfiguration());
        int night = dark ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO;
        configuration.uiMode = (configuration.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | night;
        return context.createConfigurationContext(configuration);
    }

}
