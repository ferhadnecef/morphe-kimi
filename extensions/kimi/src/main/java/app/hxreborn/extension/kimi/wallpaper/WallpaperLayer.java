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
package app.hxreborn.extension.kimi.wallpaper;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.ViewTreeObserver;

final class WallpaperLayer extends View {

    private final Bitmap picture;

    private final WallpaperFit fit;

    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);

    private final ViewTreeObserver.OnPreDrawListener baseColorWatcher = () -> {
        if (ChatWallpaper.baseColor() != this.drawnBaseColor) {
            invalidate();
        }
        return true;
    };

    private int drawnBaseColor;

    WallpaperLayer(Context context, Bitmap picture, WallpaperFit fit) {
        super(context);
        this.picture = picture;
        this.fit = fit;
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(this.baseColorWatcher);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(this.baseColorWatcher);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!ChatWallpaper.isChatRouteActive()) {
            return;
        }
        this.paint.setAlpha(Math.round(255f * (ChatWallpaper.visibility() / 100f) * 0.45f));
        this.fit.draw(canvas, this.picture, getWidth(), getHeight(), this.paint);
    }

}
