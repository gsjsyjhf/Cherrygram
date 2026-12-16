/**
 * This is the source code of Cherrygram for Android.
 * Copyright github.com/arsLan4k1390, 2022-2026.
 * Licensed under the GNU GPL v. 3 or later.
 *
 * [Meero restore] خلفية زجاجية للوح التفاعلات عند تفعيل القائمة الجديدة.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import org.telegram.ui.ActionBar.Theme;

public class MessageMenuReactionsGlass {

    private final Theme.ResourcesProvider resourcesProvider;
    private final Paint glassPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public MessageMenuReactionsGlass(Theme.ResourcesProvider resourcesProvider) {
        this.resourcesProvider = resourcesProvider;
    }

    public void draw(Canvas canvas, RectF rect, float radius, int alpha, boolean isWindow) {
        if (canvas == null || rect == null) {
            return;
        }
        int baseColor;
        try {
            baseColor = Theme.getColor(Theme.key_dialogBackground, resourcesProvider);
        } catch (Throwable ignore) {
            baseColor = Theme.isCurrentThemeDark() ? 0xFF1F1F1F : 0xFFFFFFFF;
        }
        int a = Math.max(0, Math.min(255, alpha));
        glassPaint.setColor(((baseColor & 0x00FFFFFF) | (a << 24)));
        canvas.drawRoundRect(rect, radius, radius, glassPaint);
    }
}
