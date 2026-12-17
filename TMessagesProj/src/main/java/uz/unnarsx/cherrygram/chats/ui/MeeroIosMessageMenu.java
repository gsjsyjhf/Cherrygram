package uz.unnarsx.cherrygram.chats.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import androidx.core.graphics.ColorUtils;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ScaleStateListAnimator;

import java.util.ArrayList;

/**
 * MeeroGram R14.78 - the message context menu, matched to the reference.
 *
 * Numbers, measured on the reference screenshot (1080x2400, density 2.625):
 *   card 242dp . corners 30dp . top pad 22dp . bottom pad 10dp
 *   row 48dp . icon 20dp on the start side . side inset 20dp . label 16sp
 *   soft divider band 9dp under the first row only
 *   bottom bar: round buttons 40dp, 20dp apart, 11dp side pad, caret above them
 *
 * The glass behind the card comes from the blur-3 factory in ChatActivity - the
 * same BlurredBackgroundDrawableViewFactory Niagram uses for its context menu.
 *
 * R14.78 fixes the R14.77 regression: LayoutHelper.createFrame() converts its
 * margin arguments through AndroidUtilities.dp(), so passing pixels inflated every
 * margin ~2.6x and squeezed the labels to "ن...". All geometry is now built with
 * explicit FrameLayout.LayoutParams in pixels. Every child of the popup is also
 * clamped to 242dp, because the card width is driven by its widest child and on
 * channel / bot posts another child used to stretch it past the target.
 */
@SuppressLint("ViewConstructor")
public final class MeeroIosMessageMenu {

    /** R14.96: the round bottom bar, so ChatActivity can fade it in last - jw5: clamp((f-0.6)/0.4). */
    public static View lastBar;

    private static final float CARD_WIDTH_DP = 242f;
    private static final float CORNER_DP = 22f;   // bw5: min(22dp, min(w,h)/2)
    private static final float TOP_PAD_DP = 6f;   // bw5: setPadding(0, 5dp, 0, 5dp)
    private static final float BOTTOM_PAD_DP = 6f;

    private static final float ROW_HEIGHT_DP = 48f;
    private static final float ICON_DP = 20f;
    private static final float SIDE_PAD_DP = 20f;
    private static final float TEXT_SP = 16f;

    private static final float DIVIDER_DP = 9f;
    private static final float CARET_DP = 34f;
    private static final float CARET_INSET_DP = 27f;

    /** shadow inset of the blur-3 glass drawable, kept equal to its setPadding() */
    public static final float GLASS_SHADOW_DP = 8f;
    public static final float GLASS_RADIUS_DP = CORNER_DP;

    private static final float CIRCLE_DP = 44f;
    private static final float BAR_SIDE_PAD_DP = 11f;

    private static final float PRESS_SCALE = 0.03f;
    private static final float DRAG_CLOSE_DP = 90f;

    private static final int CIRCLE_FILL = 0x1AFFFFFF;
    private static final int DIVIDER_COLOR = 0x38FFFFFF;
    private static final int CARET_COLOR = 0x9EFFFFFF;

    /** every view this class adds carries this tag, so the width pass never hides it */
    private static final String MEERO_TAG = "meero_menu_chrome";
    private static final String PRESS_TAG = "meero_menu_press";

    private MeeroIosMessageMenu() {
    }

    public static void apply(ActionBarPopupWindow.ActionBarPopupWindowLayout layout, Theme.ResourcesProvider resourcesProvider, Runnable dismiss) {
        if (layout == null) {
            return;
        }
        try {
            final Context context = layout.getContext();
            final boolean rtl = LocaleController.isRTL;
            final int textColor = Theme.getColor(Theme.key_actionBarDefaultSubmenuItem, resourcesProvider);
            final int iconColor = Theme.getColor(Theme.key_actionBarDefaultSubmenuItemIcon, resourcesProvider);
            int pressColor = Theme.getColor(Theme.key_listSelector, resourcesProvider);
            if (Color.alpha(pressColor) < 0x66) {
                // the ripple colour of most themes is almost clear on its own
                pressColor = ColorUtils.setAlphaComponent(pressColor, 0x66);
            }

            final ArrayList<ActionBarMenuSubItem> sources = new ArrayList<>();
            for (int i = 0, n = layout.getItemsCount(); i < n; i++) {
                final View child = layout.getItemAt(i);
                if (child instanceof ActionBarMenuSubItem) {
                    sources.add((ActionBarMenuSubItem) child);
                }
            }
            if (sources.isEmpty()) {
                return;
            }

            // the rows that move down into the round button bar, in the reference
            // order: reply, copy, pin, edit. Icons decide first because labels follow
            // the locale (and Cherrygram ships a few of its own), labels are the fallback.
            final ArrayList<ActionBarMenuSubItem> bottom = new ArrayList<>();
            final int[] priorityIcons = {
                    R.drawable.msg_reply_small,
                    R.drawable.msg_copy,
                    R.drawable.msg_pin,
                    R.drawable.msg_edit,
                    R.drawable.msg_delete
            };
            // reply is the anchor of the bar - resolve it first so a full icon
            // match never pushes it back into the list
            final String replyLabel = LocaleController.getString(R.string.Reply);
            for (ActionBarMenuSubItem cell : sources) {
                if (!isBarCandidate(cell) || cell.textView == null) {
                    continue;
                }
                if (cell.getIconResId() == R.drawable.msg_reply_small
                        || replyLabel.contentEquals(cell.textView.getText())) {
                    bottom.add(cell);
                    break;
                }
            }
            for (int icon : priorityIcons) {
                if (bottom.size() >= 4) {
                    break;
                }
                if (icon == R.drawable.msg_reply_small) {
                    continue;
                }
                for (ActionBarMenuSubItem cell : sources) {
                    if (bottom.size() >= 4) {
                        break;
                    }
                    if (bottom.contains(cell) || !isBarCandidate(cell)) {
                        continue;
                    }
                    if (cell.getIconResId() == icon) {
                        bottom.add(cell);
                        break;
                    }
                }
            }
            if (bottom.size() < 4) {
                final String[] priorityLabels = {
                        LocaleController.getString(R.string.Reply),
                        LocaleController.getString(R.string.Copy),
                        LocaleController.getString(R.string.PinMessage),
                        LocaleController.getString(R.string.UnpinMessage),
                        LocaleController.getString(R.string.Edit),
                        LocaleController.getString(R.string.Delete)
                };
                for (String label : priorityLabels) {
                    if (bottom.size() >= 4) {
                        break;
                    }
                    for (ActionBarMenuSubItem cell : sources) {
                        if (bottom.size() >= 4) {
                            break;
                        }
                        if (bottom.contains(cell) || !isBarCandidate(cell) || cell.textView == null) {
                            continue;
                        }
                        if (label.contentEquals(cell.textView.getText())) {
                            bottom.add(cell);
                            break;
                        }
                    }
                }
            }

            final MeeroDragTouch touch = new MeeroDragTouch(layout, dismiss);
            final ArrayList<String> rendered = new ArrayList<>();
            for (ActionBarMenuSubItem cell : sources) {
                if (bottom.contains(cell)) {
                    cell.setVisibility(View.GONE);
                    continue;
                }
                final String label = cell.textView == null ? "" : String.valueOf(cell.textView.getText());
                if (!label.isEmpty() && rendered.contains(label)) {
                    // the same action can arrive twice (a fork item plus the stock one)
                    cell.setVisibility(View.GONE);
                    continue;
                }
                if (hasLiveSubtext(cell)) {
                    styleStockRow(cell, textColor, iconColor);
                    continue;
                }
                rendered.add(label);
                final View row = buildRow(context, cell, textColor, iconColor, pressColor, rtl, isSwipeBackRow(cell));
                row.setOnTouchListener(touch);
                final ViewParent parent = cell.getParent();
                if (parent instanceof LinearLayout) {
                    final LinearLayout list = (LinearLayout) parent;
                    final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            AndroidUtilities.dp(CARD_WIDTH_DP), AndroidUtilities.dp(ROW_HEIGHT_DP));
                    list.addView(row, list.indexOfChild(cell), lp);
                    cell.setVisibility(View.GONE);
                }
            }

            if (!bottom.isEmpty()) {
                addBottomBar(layout, context, bottom, iconColor);
            }

            // ---- card geometry ----
            // the blur drawable insets itself by 8dp for its shadow, so the view keeps
            // the same 8dp padding: that way the visible glass is exactly 242dp wide and
            // the rows sit exactly where the reference puts them inside the glass
            final int glassInset = AndroidUtilities.dp(GLASS_SHADOW_DP);
            layout.setPadding(glassInset, AndroidUtilities.dp(TOP_PAD_DP) + glassInset, glassInset, AndroidUtilities.dp(BOTTOM_PAD_DP) + glassInset);
            layout.setClipToOutline(true);
            layout.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), AndroidUtilities.dp(CORNER_DP));
                }
            });

            normalizeWidth(layout);

            // a ViewGroup only gets onTouch when no child consumes it, so the drag
            // listener has to live on every row as well - otherwise the rows swallow
            // the gesture and nothing follows the finger
            layout.setOnTouchListener(touch);
            for (int i = 0, n = layout.getItemsCount(); i < n; i++) {
                final View child = layout.getItemAt(i);
                if (child != null && child.getVisibility() == View.VISIBLE
                        && (MEERO_TAG.equals(child.getTag()) || isMenuRow(child) || child instanceof LinearLayout)) {
                    child.setOnTouchListener(touch);
                }
            }
        } catch (Throwable ignore) {
        }
    }

    /**
     * The popup is as wide as its widest child, so every child is clamped to the
     * card width - otherwise a wide extra view on channel / bot menus stretches it.
     */
    private static void normalizeWidth(ActionBarPopupWindow.ActionBarPopupWindowLayout layout) {
        try {
            final int target = AndroidUtilities.dp(CARD_WIDTH_DP);
            final View swipeBack = layout.getSwipeBack();
            final ViewParent container = layout.getItemsCount() > 0 ? layout.getItemAt(0).getParent() : null;
            if (container instanceof View) {
                ((View) container).setPadding(0, 0, 0, 0);
            }
            for (int i = layout.getItemsCount() - 1; i >= 0; i--) {
                final View child = layout.getItemAt(i);
                if (child == null) {
                    continue;
                }
                final boolean keep = MEERO_TAG.equals(child.getTag()) || isMenuRow(child) || containsView(child, swipeBack);
                if (!keep) {
                    // message-seen avatars, gaps and any other stock extra: the
                    // reference card only holds the rows and the bottom bar
                    child.setVisibility(View.GONE);
                    continue;
                }
                final ViewGroup.LayoutParams lp = child.getLayoutParams();
                if (lp != null && lp.width != target) {
                    lp.width = target;
                    child.setLayoutParams(lp);
                }
                if (child.getMinimumWidth() > target) {
                    child.setMinimumWidth(target);
                }
            }
        } catch (Throwable ignore) {
        }
    }

    /** The pressed-colour overlay a row carries, or null. */
    private static View pressOverlay(View row) {
        if (row instanceof ViewGroup) {
            final ViewGroup group = (ViewGroup) row;
            for (int i = 0; i < group.getChildCount(); i++) {
                final View child = group.getChildAt(i);
                if (PRESS_TAG.equals(child.getTag())) {
                    return child;
                }
            }
        }
        return null;
    }

    private static boolean containsView(View parent, View target) {
        if (parent == null || target == null) {
            return false;
        }
        if (parent == target) {
            return true;
        }
        if (parent instanceof ViewGroup) {
            final ViewGroup group = (ViewGroup) parent;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (containsView(group.getChildAt(i), target)) {
                    return true;
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ rows

    /** A stock row that may be pulled down into the round button bar. */
    private static boolean isBarCandidate(ActionBarMenuSubItem cell) {
        return cell != null
                && cell.getVisibility() == View.VISIBLE
                && cell.getIconResId() != 0
                && cell.textView != null
                && !TextUtils.isEmpty(cell.textView.getText())
                && !hasLiveSubtext(cell)
                && !isSwipeBackRow(cell);
    }

    private static boolean isSwipeBackRow(ActionBarMenuSubItem cell) {
        if (cell.textView == null) {
            return false;
        }
        final String label = String.valueOf(cell.textView.getText());
        return label.equals("ترجمة") || label.equals("Translate") || label.equals("Перевести");
    }

    private static boolean hasLiveSubtext(ActionBarMenuSubItem cell) {
        return cell.subtextView != null
                && cell.subtextView.getVisibility() == View.VISIBLE
                && !TextUtils.isEmpty(cell.subtextView.getText());
    }

    private static View buildRow(Context context, final ActionBarMenuSubItem source, int textColor, int iconColor,
                                 int pressColor, boolean rtl, boolean swipeBackRow) {
        final FrameLayout row = new FrameLayout(context);

        // the pressed colour of the theme (the pink block in the reference): it sits
        // under the label/icon, is invisible until a finger lands, and fades away as
        // the finger travels up or down
        final View press = new View(context);
        press.setBackgroundColor(pressColor);
        press.setAlpha(0f);
        press.setTag(PRESS_TAG);
        row.addView(press, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final int pad = AndroidUtilities.dp(SIDE_PAD_DP);
        final int iconSize = AndroidUtilities.dp(ICON_DP);
        final int iconGap = AndroidUtilities.dp(8);

        // R14.91 - TeleVip: the icon sits on the START side of the row (right in Arabic,
        // left in English) and the label starts right after it, so the pair reads
        // icon -> label exactly like the patch does. The row itself keeps our design.
        final int iconGravity = (rtl ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL;
        final int textGravity = iconGravity;
        final int iconEndGravity = (rtl ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL;

        final TextView label = new TextView(context);
        label.setText(source.textView != null ? source.textView.getText() : "");
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, TEXT_SP);
        label.setTextColor(textColor);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setGravity(textGravity);

        // the space the icon (and the chevron of a swipe-back row) occupies
        final int edgeSpace = pad + iconSize + iconGap;
        final FrameLayout.LayoutParams labelLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        labelLp.gravity = textGravity;
        if (swipeBackRow) {
            // icon on the start side + chevron on the end side: the label clears both
            final int chevronSpace = pad + AndroidUtilities.dp(11) + iconGap;
            labelLp.leftMargin = rtl ? chevronSpace : edgeSpace;
            labelLp.rightMargin = rtl ? edgeSpace : chevronSpace;
        } else {
            // the label begins where the icon ends (start side), the far side stays at `pad`
            labelLp.leftMargin = rtl ? pad : edgeSpace;
            labelLp.rightMargin = rtl ? edgeSpace : pad;
        }
        row.addView(label, labelLp);

        final ImageView icon = new ImageView(context);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        try {
            icon.setImageDrawable(context.getResources().getDrawable(source.getIconResId()).mutate());
            icon.setColorFilter(iconColor);
        } catch (Throwable ignore) {
        }
        final int gravityForIcon = swipeBackRow ? iconEndGravity : iconGravity;
        final FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(iconSize, iconSize, gravityForIcon);
        iconLp.leftMargin = pad;
        iconLp.rightMargin = pad;
        row.addView(icon, iconLp);

        if (swipeBackRow) {
            final ImageView chevron = new ImageView(context);
            chevron.setImageDrawable(new ChevronDrawable(CARET_COLOR));
            final FrameLayout.LayoutParams chevronLp = new FrameLayout.LayoutParams(
                    AndroidUtilities.dp(11), AndroidUtilities.dp(11), iconGravity);
            chevronLp.leftMargin = pad;
            chevronLp.rightMargin = pad;
            row.addView(chevron, chevronLp);
        }

        row.setTag(MEERO_TAG);
        row.setOnClickListener(v -> {
            try {
                source.performClick();
            } catch (Throwable ignore) {
            }
        });
        ScaleStateListAnimator.apply(row, PRESS_SCALE, 1.5f);
        return row;
    }

    /** Kept stock (live countdown) but wears the new metrics. */
    private static void styleStockRow(ActionBarMenuSubItem cell, int textColor, int iconColor) {
        try {
            cell.setItemHeight((int) ROW_HEIGHT_DP);
            if (cell.textView != null) {
                cell.textView.setTextSize(TEXT_SP);
                cell.textView.setTextColor(textColor);
                cell.textView.setSingleLine(true);
            }
            final ImageView icon = cell.getImageView();
            if (icon != null && icon.getLayoutParams() != null) {
                icon.getLayoutParams().width = AndroidUtilities.dp(ICON_DP);
                icon.getLayoutParams().height = AndroidUtilities.dp(ICON_DP);
                icon.setColorFilter(iconColor);
            }
            ScaleStateListAnimator.apply(cell, PRESS_SCALE, 1.5f);
        } catch (Throwable ignore) {
        }
    }

    // ------------------------------------------------------------------ chrome

    private static void addDividerAfterFirstRow(ActionBarPopupWindow.ActionBarPopupWindowLayout layout) {
        try {
            for (int i = 0, n = layout.getItemsCount(); i < n; i++) {
                final View child = layout.getItemAt(i);
                if (child.getVisibility() != View.VISIBLE || !isMenuRow(child)) {
                    continue;
                }
                final ViewParent parent = child.getParent();
                if (!(parent instanceof LinearLayout)) {
                    return;
                }
                final LinearLayout list = (LinearLayout) parent;
                final View band = new View(child.getContext());
                band.setTag(MEERO_TAG);
                band.setBackground(new SoftDividerDrawable(DIVIDER_COLOR));
                list.addView(band, list.indexOfChild(child) + 1,
                        new LinearLayout.LayoutParams(AndroidUtilities.dp(CARD_WIDTH_DP), AndroidUtilities.dp(DIVIDER_DP)));
                return;
            }
        } catch (Throwable ignore) {
        }
    }

    private static boolean isMenuRow(View child) {
        if (child instanceof ActionBarMenuSubItem) {
            return true;
        }
        if (child instanceof FrameLayout) {
            final FrameLayout frame = (FrameLayout) child;
            // rows we build carry the pressed-colour overlay as their first child
            if (frame.getChildCount() > 0 && PRESS_TAG.equals(frame.getChildAt(0).getTag())) {
                return true;
            }
            return frame.getChildCount() >= 2 && frame.getChildAt(0) instanceof TextView;
        }
        return false;
    }

    private static void addBottomBar(ActionBarPopupWindow.ActionBarPopupWindowLayout layout, Context context,
                                     ArrayList<ActionBarMenuSubItem> sources, int iconColor) {
        try {
            final LinearLayout bar = new LinearLayout(context);
            bar.setOrientation(LinearLayout.HORIZONTAL);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            bar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            bar.setPadding(AndroidUtilities.dp(BAR_SIDE_PAD_DP), 0, AndroidUtilities.dp(BAR_SIDE_PAD_DP), 0);

            for (int i = 0; i < sources.size(); i++) {
                final ActionBarMenuSubItem cell = sources.get(i);
                if (i > 0) {
                    final View spacer = new View(context);
                    bar.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
                }
                final ImageView button = new ImageView(context);
                button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                final GradientDrawable circle = new GradientDrawable();
                circle.setShape(GradientDrawable.OVAL);
                circle.setColor(CIRCLE_FILL);
                button.setBackground(circle);
                try {
                    button.setImageDrawable(context.getResources().getDrawable(cell.getIconResId()).mutate());
                    button.setColorFilter(iconColor);
                } catch (Throwable ignore) {
                }
                button.setOnClickListener(v -> {
                    try {
                        cell.performClick();
                    } catch (Throwable ignore) {
                    }
                });
                ScaleStateListAnimator.apply(button, 0.10f, 1.5f);
                bar.addView(button, new LinearLayout.LayoutParams(
                        AndroidUtilities.dp(CIRCLE_DP), AndroidUtilities.dp(CIRCLE_DP)));
            }

            bar.setTag(MEERO_TAG);
            lastBar = bar;
            layout.addView(bar, new LinearLayout.LayoutParams(AndroidUtilities.dp(CARD_WIDTH_DP), AndroidUtilities.dp(CIRCLE_DP + 4)));
            // R14.97 build stamp: if this text is on screen the Cherrygram card path is running.
            final TextView mgStamp = new TextView(context);
            mgStamp.setText("R14.97 \u00b7 22dp \u00b7 CG");
            mgStamp.setTextSize(9f);
            mgStamp.setAlpha(0.55f);
            mgStamp.setGravity(Gravity.CENTER);
            mgStamp.setTextColor(iconColor);
            layout.addView(mgStamp, new LinearLayout.LayoutParams(AndroidUtilities.dp(CARD_WIDTH_DP), AndroidUtilities.dp(12)));
        } catch (Throwable ignore) {
        }
    }

    // ------------------------------------------------------------------ drawing

    private static final class SoftDividerDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int color;

        SoftDividerDrawable(int color) {
            this.color = color;
            paint.setStyle(Paint.Style.FILL);
            paint.setMaskFilter(new BlurMaskFilter(AndroidUtilities.dpf2(1.6f), BlurMaskFilter.Blur.NORMAL));
        }

        @Override
        public void draw(Canvas canvas) {
            final Rect b = getBounds();
            final float band = AndroidUtilities.dpf2(4f);
            final float top = b.exactCenterY() - band / 2f;
            paint.setShader(new LinearGradient(0, top, 0, top + band,
                    new int[]{0x00FFFFFF, color, 0x00FFFFFF},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(b.left, top, b.right, top + band, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    private static final class CaretView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        CaretView(Context context) {
            super(context);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, AndroidUtilities.dpf2(1.7f)));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(CARET_COLOR);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final float cx = AndroidUtilities.dpf2(CARET_INSET_DP);
            final float cy = getHeight() / 2f;
            final float half = AndroidUtilities.dpf2(5.5f);
            canvas.drawLine(cx - half, cy + half / 2f, cx, cy - half / 2f, paint);
            canvas.drawLine(cx, cy - half / 2f, cx + half, cy + half / 2f, paint);
        }
    }

    private static final class ChevronDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int color;

        ChevronDrawable(int color) {
            this.color = color;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, AndroidUtilities.dpf2(1.7f)));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(color);
        }

        @Override
        public void draw(Canvas canvas) {
            final Rect b = getBounds();
            final float cx = b.exactCenterX();
            final float cy = b.exactCenterY();
            final float halfW = b.width() * 0.22f;
            final float halfH = b.height() * 0.28f;
            final float dir = LocaleController.isRTL ? -1f : 1f;
            canvas.drawLine(cx + dir * halfW, cy - halfH, cx - dir * halfW, cy, paint);
            canvas.drawLine(cx - dir * halfW, cy, cx + dir * halfW, cy + halfH, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    // ------------------------------------------------------------------ touch

    private static final class MeeroDragTouch implements View.OnTouchListener {

        private final View card;
        private final Runnable dismiss;
        private float startY;
        private boolean dragging;
        private View activeRow;

        MeeroDragTouch(View card, Runnable dismiss) {
            this.card = card;
            this.dismiss = dismiss;
        }

        @Override
        public boolean onTouch(View v, MotionEvent event) {
            try {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: {
                        final View row = (v != card && isMenuRow(v)) ? v : rowAt(event.getY());
                        if (row == null) {
                            return false;
                        }
                        activeRow = row;
                        startY = event.getY();
                        dragging = false;
                        // the pressed colour appears on touch, like the reference row
                        final View press = pressOverlay(row);
                        if (press != null) {
                            press.animate().cancel();
                            press.animate().alpha(1f).setDuration(70).start();
                        }
                        row.animate().scaleX(1f + PRESS_SCALE * 0.5f).scaleY(1f + PRESS_SCALE * 0.5f).setDuration(90).start();
                        return true;
                    }
                    case MotionEvent.ACTION_MOVE: {
                        if (activeRow == null) {
                            return false;
                        }
                        final float dy = event.getY() - startY;
                        if (Math.abs(dy) > AndroidUtilities.dp(4)) {
                            dragging = true;
                        }
                        if (dragging) {
                            // the label stays exactly where it is - only the pressed
                            // colour travels with the finger and melts away, in both
                            // directions, exactly like the reference row
                            final float k = Math.min(1f, Math.abs(dy) / AndroidUtilities.dp(140));
                            final View press = pressOverlay(activeRow);
                            if (press != null) {
                                press.animate().cancel();
                                // the colour itself travels with the finger (clipped by
                                // the row) and melts away - the label never moves
                                press.setTranslationY(dy);
                                press.setAlpha(1f - k);
                            }
                            card.setAlpha(1f - 0.12f * k);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP: {
                        final float dy = event.getY() - startY;
                        final View row = activeRow;
                        activeRow = null;
                        card.animate().alpha(1f).setDuration(140).start();
                        if (row == null) {
                            return true;
                        }
                        fadePress(row);
                        resetRows();
                        if (dragging && dy > AndroidUtilities.dp(DRAG_CLOSE_DP)) {
                            row.animate().translationY(AndroidUtilities.dp(220)).alpha(0f).setDuration(150)
                                    .withEndAction(() -> {
                                        if (dismiss != null) {
                                            dismiss.run();
                                        }
                                    }).start();
                        } else {
                            row.animate().translationY(0f).alpha(1f)
                                    .scaleX(1f).scaleY(1f).setDuration(150).start();
                            if (!dragging) {
                                row.performClick();
                            }
                        }
                        dragging = false;
                        return true;
                    }
                    case MotionEvent.ACTION_CANCEL: {
                        final View row = activeRow;
                        activeRow = null;
                        dragging = false;
                        card.animate().alpha(1f).setDuration(140).start();
                        if (row != null) {
                            fadePress(row);
                            row.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(150).start();
                        }
                        resetRows();
                        resetRows();
                        return true;
                    }
                }
            } catch (Throwable ignore) {
            }
            return false;
        }

        /** the row never keeps a translation or a faded alpha behind */
        private void resetRows() {
            final ActionBarPopupWindow.ActionBarPopupWindowLayout popup =
                    card instanceof ActionBarPopupWindow.ActionBarPopupWindowLayout
                            ? (ActionBarPopupWindow.ActionBarPopupWindowLayout) card : null;
            if (popup == null) {
                return;
            }
            for (int i = 0, n = popup.getItemsCount(); i < n; i++) {
                final View child = popup.getItemAt(i);
                if (child == null) {
                    continue;
                }
                child.setTranslationY(0f);
                child.setAlpha(1f);
                final View press = pressOverlay(child);
                if (press != null && press.getAlpha() < 1f) {
                    press.animate().cancel();
                    press.animate().alpha(0f).setDuration(120).start();
                    press.setTranslationY(0f);
                }
            }
        }

        private void fadePress(View row) {
            final View press = pressOverlay(row);
            if (press != null) {
                press.animate().cancel();
                press.setTranslationY(0f);
                press.animate().alpha(0f).setDuration(160).start();
            }
        }

        private View rowAt(float y) {
            if (!(card instanceof ActionBarPopupWindow.ActionBarPopupWindowLayout)) {
                return null;
            }
            final ActionBarPopupWindow.ActionBarPopupWindowLayout layout = (ActionBarPopupWindow.ActionBarPopupWindowLayout) card;
            for (int i = 0, n = layout.getItemsCount(); i < n; i++) {
                final View child = layout.getItemAt(i);
                if (child.getVisibility() != View.VISIBLE || !isMenuRow(child)) {
                    continue;
                }
                if (y >= child.getTop() && y <= child.getBottom()) {
                    return child;
                }
            }
            return null;
        }
    }
}
