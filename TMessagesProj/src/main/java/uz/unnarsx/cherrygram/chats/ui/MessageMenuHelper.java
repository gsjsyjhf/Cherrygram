package uz.unnarsx.cherrygram.chats.ui;

import android.app.Activity;
import android.view.Gravity;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.messenger.FileLog;
import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.ActionBarPopupWindow.ActionBarPopupWindowLayout;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ChatScrimPopupContainerLayout;
import org.telegram.ui.Components.ReactionsContainerLayout;

import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;

/**
 * MeeroGram reconstruction of the unpublished Cherrygram MessageMenuHelper.
 * Safe defaults: the iOS-style glass menu visuals that depended on private
 * code are disabled, while the user-facing "open menu by long press" setting
 * keeps working through CherrygramMessagesConfig.
 */
public class MessageMenuHelper {

    private static final MessageMenuHelper[] Instance = new MessageMenuHelper[UserConfig.MAX_ACCOUNT_COUNT];

    public static MessageMenuHelper getInstance(int currentAccount) {
        MessageMenuHelper local = Instance[currentAccount];
        if (local == null) {
            synchronized (MessageMenuHelper.class) {
                local = Instance[currentAccount];
                if (local == null) {
                    local = Instance[currentAccount] = new MessageMenuHelper();
                }
            }
        }
        return local;
    }

    public static final int LONG_PRESS_DURATION = 350;

    public boolean allowNewMessageMenu() {
        return uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig.INSTANCE.getIosMsgMenu();
    }

    /**
     * Upstream 11.6.0 asks the helper about touches that land on the chat list while the
     * message menu is open. The reconstruction keeps the stock behaviour: never consume.
     */
    public boolean onChatListTouchEvent(android.view.MotionEvent ev) {
        return false;
    }

    /** Whether the touch consumed by {@link #onChatListTouchEvent} must also cancel the list gesture. */
    public boolean takeChatListCancel() {
        return false;
    }

    public boolean allowNewMessageMenu(MessageObject messageObject) {
        return false;
    }

    public boolean showDivider() {
        return false;
    }

    public boolean showCustomDivider(boolean value) {
        return false;
    }

    public boolean openMenuByLongPress() {
        // MeeroGram R14.39: long-press opens the menu while the iOS menu style is on;
        // with the switch off the stored Telegram/Cherrygram preference decides.
        return uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig.INSTANCE.getIosMsgMenu()
                || CherrygramMessagesConfig.INSTANCE.getMsgMenuOpenByLongPress();
    }

    public boolean showGap() {
        return false;
    }

    public int getLongPressDuration() {
        return LONG_PRESS_DURATION;
    }

    public int getCloseAnimationDuration() {
        return 200;   // jw5: m494(0.0f, 200L, EASE_OUT)
    }

    public void drawCopyInChat(Canvas canvas, View view) {
    }

    public View createGap(Context context, Theme.ResourcesProvider resourcesProvider) {
        View gap = new View(context);
        gap.setBackgroundColor(Theme.getColor(Theme.key_actionBarDefaultSubmenuSeparator, resourcesProvider));
        return gap;
    }

    public static boolean isMenuOnRight(View view, MessageObject messageObject) {
        return false;
    }

    public static int getMessageMenuBackgroundColor(Theme.ResourcesProvider resourcesProvider) {
        // jw5.m426: blendARGB(windowBackgroundWhite, black, dark ? 0.10 : 0.06)
        return androidx.core.graphics.ColorUtils.blendARGB(
                Theme.getColor(Theme.key_windowBackgroundWhite, resourcesProvider),
                android.graphics.Color.BLACK,
                Theme.isCurrentThemeDark() ? 0.10f : 0.06f);
    }

    public static int getMessageMenuGapColor(Theme.ResourcesProvider resourcesProvider) {
        return Theme.getColor(Theme.key_actionBarDefaultSubmenuSeparator, resourcesProvider);
    }

    // R14.96 - ported from jw5/nw5: the pressed cell is scaled down while the menu opens and
    // applyPressScale() applies the matching canvas transform so the scaled cell is not clipped.
    private final java.util.HashSet<ChatMessageCell> pressedCells = new java.util.HashSet<>();
    private final java.util.HashMap<ChatMessageCell, android.animation.ValueAnimator> pressAnimators = new java.util.HashMap<>();

    public void activatePress(View view) {
        setMessagePressed(view, true);
    }

    public void activatePress(ChatMessageCell cell) {
        setMessagePressed(cell, true);
    }

    private void cgAnimateScale(final ChatMessageCell cell, final float target) {
        try {
            final android.animation.ValueAnimator old = pressAnimators.remove(cell);
            if (old != null) {
                old.cancel();
            }
            final float from = cell.getScaleX();
            if (Math.abs(from - target) < 0.001f) {
                return;
            }
            final android.animation.ValueAnimator anim = android.animation.ValueAnimator.ofFloat(from, target);
            anim.setDuration(target < 1f ? 90 : 190);
            anim.setInterpolator(target < 1f
                    ? new android.view.animation.DecelerateInterpolator()
                    : new android.view.animation.OvershootInterpolator(1.15f));
            anim.addUpdateListener(a -> {
                final float v = (float) a.getAnimatedValue();
                cell.setPivotX(cell.getWidth() / 2f);
                cell.setPivotY(cell.getHeight() / 2f);
                cell.setScaleX(v);
                cell.setScaleY(v);
                cell.invalidate();
            });
            pressAnimators.put(cell, anim);
            anim.start();
        } catch (Throwable ignore) {
        }
    }

    public void releasePress(View view) {
        setMessagePressed(view, false);
    }

    public void releasePress(ChatMessageCell cell) {
        setMessagePressed(cell, false);
    }

    public void setMessagePressed(View view, boolean pressed) {
        if (view instanceof ChatMessageCell) {
            setMessagePressed((ChatMessageCell) view, pressed);
        }
    }

    public void setMessagePressed(ChatMessageCell cell, boolean pressed) {
        if (cell == null) {
            return;
        }
        if (pressed) {
            pressedCells.add(cell);
        } else {
            pressedCells.remove(cell);
        }
        cgAnimateScale(cell, pressed ? 0.97f : 1f);
    }

    /** jw5.m484 - the same transform the cell is drawn with, applied on the parent canvas. */
    public void applyPressScale(Canvas canvas, ChatMessageCell cell) {
        if (cell == null) {
            return;
        }
        final float sx = cell.getScaleX();
        if (sx == 1.0f || !pressedCells.contains(cell)) {
            return;
        }
        canvas.scale(sx, cell.getScaleY(), cell.getX() + cell.getPivotX(), cell.getY() + cell.getPivotY());
    }

    public void hideMessageView(View view, ChatActivity chatActivity, ChatActivity.ChatActivityAdapter adapter, MessageObject message, Activity parentActivity, boolean animated) {
    }

    public void hideMessageView(View view, ChatActivity chatActivity, ChatActivity.ChatActivityAdapter adapter, MessageObject message, Activity parentActivity, boolean animated, boolean fast) {
    }

    public boolean checkMenuTextSelectionTap(android.view.MotionEvent ev) {
        return false;
    }

    public static boolean useNativeBlur() {
        return CherrygramMessagesConfig.INSTANCE.getMsgMenuNativeBlur();
    }

    public void hideMessageView(View view, ChatActivity chatActivity, ChatActivity.ChatActivityAdapter adapter, Activity parentActivity, boolean animated) {
        hideMessageView(view, chatActivity, adapter, null, parentActivity, animated, false);
    }

    public void hideMessageView(View view, ChatActivity chatActivity, ChatActivity.ChatActivityAdapter adapter, Activity parentActivity, boolean animated, boolean fast) {
        hideMessageView(view, chatActivity, adapter, null, parentActivity, animated, fast);
    }

    public void runAfterMenuClosed(Runnable runnable) {
        if (runnable != null) {
            runnable.run();
        }
    }

    public boolean createMenu(ChatActivity chatActivity, View view, ChatScrimPopupContainerLayout scrimContainer, ReactionsContainerLayout reactionsLayout, MessageObject messageObject, ActionBarPopupWindowLayout popupLayout) {
        if (!allowNewMessageMenu() || popupLayout == null || scrimContainer == null) {
            return false;
        }
        try {
            final boolean hasReactions = reactionsLayout != null;
            if (hasReactions) {
                LinearLayout.LayoutParams params = LayoutHelper.createLinear(
                        LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.RIGHT, 0, 50, 0, -20);
                scrimContainer.addView(reactionsLayout, params);
                scrimContainer.setReactionsLayout(reactionsLayout);
                scrimContainer.setClipChildren(false);
            }
            // The stock path adds/links the popup itself and skips that block for the new menu.
            // Without setPopupWindowLayout() ReactionsContainerLayout.setTransitionProgress()
            // NPEs on a null popup while the scrim animator runs.
            scrimContainer.addView(popupLayout, LayoutHelper.createLinearRelatively(
                    LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT,
                    hasReactions ? 16 : 0, 0, hasReactions ? 36 : 0, 0));
            scrimContainer.setPopupWindowLayout(popupLayout);
            MeeroIosMessageMenu.apply(popupLayout, chatActivity != null ? chatActivity.getResourceProvider() : null, null);
            return true;
        } catch (Throwable t) {
            FileLog.e(t);
            return false;
        }
    }

    public static class MaxHeightLinearLayout extends LinearLayout {

        private int maxHeight = AndroidUtilities.dp(320);
        private int maxWidth = Integer.MAX_VALUE;

        public MaxHeightLinearLayout(Context context) {
            super(context);
            setOrientation(LinearLayout.VERTICAL);
        }

        public MaxHeightLinearLayout(Context context, AttributeSet attrs) {
            super(context, attrs);
            setOrientation(LinearLayout.VERTICAL);
        }

        public void setMaxHeight(int maxHeight) {
            this.maxHeight = maxHeight;
            requestLayout();
        }

        public void setMaxWidth(int maxWidth) {
            this.maxWidth = maxWidth;
            requestLayout();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int widthSpec = widthMeasureSpec;
            if (maxWidth != Integer.MAX_VALUE && MeasureSpec.getSize(widthMeasureSpec) > maxWidth) {
                widthSpec = MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.AT_MOST);
            }
            super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST));
        }
    }
}
