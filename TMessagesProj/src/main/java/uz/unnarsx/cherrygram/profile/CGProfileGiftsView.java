/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

// [Meerogram transfer] Reconstructed from the official Cherrygram 11.7.0
// release build (the feature class is compiled into the official APK but its
// source is not published). The logic below is a 1:1 port of the release
// implementation, recovered from the official universal APK distributed on
// the author's releases page.

package uz.unnarsx.cherrygram.profile;

import android.animation.TimeInterpolator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedEmojiDrawable;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.Stars.ProfileGiftsView;
import org.telegram.ui.Stars.StarsController;
import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;

import java.util.ArrayList;

public class CGProfileGiftsView extends ProfileGiftsView {

    private final Paint sparklePaint;
    private float touchStartX;
    private final Path blobPath;
    private VelocityTracker velocityTracker;
    public final long dialogId;
    private float touchStartY;
    private boolean active = true;
    private GiftItem pressedItem;
    public final Matrix gradientMatrix;
    private final Paint strokePaint;
    private int pointerId = -1;
    private boolean carouselDragging;
    private float dragOffsetX;
    private long lastDragTime;
    private float expandCoords;
    private final Paint outlinePaint;
    private final ArrayList<GiftItem> items = new ArrayList<>();
    private final ArrayList<GiftItem> sortedItems = new ArrayList<>();
    private final View avatarContainer;
    private float lastDragAngle;
    private final int[] locationOnScreen = new int[2];
    private float touchStartY2;
    private float time;
    private final RectF gradientRect;
    private float centerY;
    private boolean dragging;
    private long lastFrameTime;
    private float carouselTouchY;
    private final RectF boundsRect;
    private float topBoundY;
    private float actionBarProgress;
    private float level;
    private float presence;
    private float orbitRadiusY;
    private float carouselTouchX;
    private float orbitRadiusX;
    private float centerX;
    private float carouselVelocity;
    private float carouselAngle;
    private final float[] matrixValues = new float[]{1.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f, 0.0f, 0.0f, 1.0f};
    private final int currentAccount;
    private final ProfileActivity.AvatarImageView avatarImage;
    private final Paint arcPaint;

    public CGProfileGiftsView(Context context, int currentAccount, long dialogId, View avatarContainer, ProfileActivity.AvatarImageView avatarImage, Theme.ResourcesProvider resourcesProvider) {
        super(context, currentAccount, dialogId, avatarContainer, avatarImage, resourcesProvider);
        this.blobPath = new Path();
        Paint strokePaint = new Paint(1);
        this.strokePaint = strokePaint;
        Paint outlinePaint = new Paint(1);
        this.outlinePaint = outlinePaint;
        Paint sparklePaint = new Paint(1);
        this.sparklePaint = sparklePaint;
        this.boundsRect = new RectF();
        this.gradientRect = new RectF();
        Paint arcPaint = new Paint(1);
        this.arcPaint = arcPaint;
        this.gradientMatrix = new Matrix();
        this.currentAccount = currentAccount;
        this.dialogId = dialogId;
        this.avatarContainer = avatarContainer;
        this.avatarImage = avatarImage;
        Shader.TileMode tileMode = Shader.TileMode.CLAMP;
        strokePaint.setShader(new RadialGradient(-0.38f, -0.55f, 1.65f, new int[]{1442840575, 285212671, 16777215, 822083583}, new float[]{0.0f, 0.25f, 0.65f, 1.0f}, tileMode));
        Paint.Style style = Paint.Style.STROKE;
        outlinePaint.setStyle(style);
        outlinePaint.setStrokeWidth(0.035f);
        outlinePaint.setShader(new LinearGradient(-1.0f, -1.0f, 1.0f, 1.0f, new int[]{-285212673, 905969663, -1143293697, -1593835521}, new float[]{0.0f, 0.4f, 0.75f, 1.0f}, tileMode));
        sparklePaint.setColor(-1);
        sparklePaint.setStrokeWidth(0.012f);
        arcPaint.setStyle(style);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    private static GiftItem findGiftById(ArrayList<GiftItem> items, long id) {
        for (int i = 0; i < items.size(); i++) {
            GiftItem item = items.get(i);
            if (item.giftUniqueId == id) {
                return item;
            }
        }
        return null;
    }

    private void resetTouchState() {
        if (pressedItem != null) {
            pressedItem.press.setPressed(false);
            pressedItem.blob.held = false;
            pressedItem = null;
        }
        if (velocityTracker != null) {
            velocityTracker.recycle();
            velocityTracker = null;
        }
        pointerId = -1;
        dragging = false;
        carouselDragging = false;
        if (getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(false);
        }
    }

    @Override
    public void dispatchDraw(Canvas canvas) {
        float expandFade;
        boolean instant = false;
        int i = 0;
        if (!isVisibleToDraw()) {
            lastFrameTime = 0L;
            for (int size = items.size(); i < size; i++) {
                GiftItem item = items.get(i);
                item.alpha = 0.0f;
                item.bounds.setEmpty();
            }
            return;
        }
        float x = avatarContainer.getX();
        float y = avatarContainer.getY();
        float width = avatarContainer.getWidth() * avatarContainer.getScaleX();
        float height = avatarContainer.getHeight() * avatarContainer.getScaleY();
        float orbSize = AndroidUtilities.dp(96.0f);
        float left = Math.min(x, (getWidth() - orbSize) / 2.0f);
        float top = Math.max(y, (topBoundY - orbSize) / 2.0f);
        float maxWidth = Math.max(width, orbSize);
        float maxHeight = Math.max(height, orbSize);
        float avatarCenterX = x + (width / 2.0f);
        float avatarCenterY = y + (height / 2.0f);
        boundsRect.set(x, y, width + x, height + y);
        centerX = left + (maxWidth / 2.0f);
        centerY = top + (maxHeight / 2.0f);
        expandFade = Utilities.clamp01((expandCoords - (AndroidUtilities.statusBarHeight + ActionBar.getCurrentActionBarHeight())) / AndroidUtilities.dp(50.0f));
        long uptime = SystemClock.uptimeMillis();
        float dt = lastFrameTime == 0 ? 0.0f : Math.min(0.05f, (uptime - lastFrameTime) / 1000.0f);
        lastFrameTime = uptime;
        time += dt;
        if (!carouselDragging) {
            carouselAngle += carouselVelocity * dt;
            float velocity = carouselVelocity * ((float) Math.exp((-dt) / 0.7f));
            carouselVelocity = velocity;
            if (Math.abs(velocity) < 0.01f) {
                carouselVelocity = 0.0f;
            }
        }
        float orbRadius = AndroidUtilities.dp(25.0f);
        float orbitX = Math.max(orbRadius, Math.min(AndroidUtilities.dp(125.0f), (Math.min(centerX, getWidth() - centerX) - orbRadius) - AndroidUtilities.dp(8.0f)));
        float orbitY = Math.min(AndroidUtilities.dp(56.0f), (maxHeight * 0.52f) + AndroidUtilities.dp(8.0f));
        orbitRadiusX = orbitX;
        orbitRadiusY = orbitY;
        float velocityMax = AndroidUtilities.dp(1800.0f);
        for (int size = items.size(); i < size; i++) {
            GiftItem item = items.get(i);
            item.blob.updateOrbitTargets(dt, instant);
            item.blob.updateOrbit(time, carouselVelocity, orbitX, orbitY);
            item.blob.updatePull();
            item.blob.integrate(0.0f, orbRadius, false);
            instant = false;
        }
        boolean interacting = carouselDragging || carouselVelocity != 0.0f;
        boolean collisions = isFullyVisible() && !interacting;
        float remaining = dt;
        while (remaining > 1.0E-6f) {
            float step = Math.min(remaining, 0.004166667f);
            remaining -= step;
            for (int i2 = 0; i2 < items.size(); i2++) {
                CGGiftOrb blob = items.get(i2).blob;
                blob.integrate(step, orbRadius, interacting);
                blob.updatePull();
                blob.clampVelocity(velocityMax);
            }
            if (collisions) {
                for (int i3 = 0; i3 < items.size(); i3++) {
                    CGGiftOrb blob1 = items.get(i3).blob;
                    i3++;
                    for (int i4 = i3; i4 < items.size(); i4++) {
                        CGGiftOrb blob2 = items.get(i4).blob;
                        blob1.collide(blob2, blob1.orbitSize * orbRadius * blob1.scaleSpring, blob2.orbitSize * orbRadius * blob2.scaleSpring, velocityMax);
                    }
                }
            }
            for (int i5 = 0; i5 < items.size(); i5++) {
                CGGiftOrb blob = items.get(i5).blob;
                float margin = blob.orbitSize * orbRadius * blob.scaleSpring * 1.3f;
                blob.applyBounds(margin - centerX, (getWidth() - margin) - centerX, Math.min(margin, expandCoords / 2.0f) - centerY, (expandCoords - margin) - centerY);
            }
        }
        float musicScale = (level * 0.15f * getMusicVisibility()) + 1.0f;
        float frontFade = Utilities.clamp01((expandProgress - 0.25f) / 0.25f) * (1.0f - collapseProgress);
        sortedItems.clear();
        for (int i6 = 0; i6 < items.size(); i6++) {
            GiftItem item = items.get(i6);
            CGGiftOrb blob = item.blob;
            float visibility = item.visibility.set(1.0f, false);
            boolean opening = isOpening;
            float progress = expandProgress;
            if (!opening) {
                progress = Math.min(visibility, progress);
            }
            float interpolation = CubicBezierInterpolator.EASE_OUT_QUINT.getInterpolation(progress);
            item.x = AndroidUtilities.lerp(avatarCenterX, blob.posX + centerX, interpolation);
            item.y = AndroidUtilities.lerp(avatarCenterY, blob.posY + centerY, interpolation);
            item.scale = AndroidUtilities.lerp(0.3f, 1.0f, interpolation) * AndroidUtilities.lerp(0.5f, 1.0f, visibility) * blob.orbitSize * musicScale;
            item.alpha = visibility * (1.0f - collapseProgress) * (1.0f - actionBarProgress) * expandFade;
            item.frontProgress = blob.pull >= 0.0f ? frontFade : 0.0f;
            float radius = item.scale * orbRadius * blob.scaleSpring * (blob.inflate + 1.0f) * 1.07f;
            item.bounds.set(item.x - radius, item.y - radius, item.x + radius, item.y + radius);
            int insertAt = 0;
            while (insertAt < sortedItems.size() && sortedItems.get(insertAt).blob.pull < blob.pull) {
                insertAt++;
            }
            sortedItems.add(insertAt, item);
        }
        drawItems(canvas, false);
        if (expandFade > 0.0f) {
            postInvalidateOnAnimation();
        }
    }

    public float getMusicVisibility() {
        if (active && isShown()) {
            return Utilities.clamp01((expandProgress - 0.5f) / 0.4f) * (1.0f - collapseProgress) * (1.0f - actionBarProgress);
        }
        return 0.0f;
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (getParent() instanceof View) {
            ((View) getParent()).invalidate();
        }
    }

    @Override
    public void onAttachedToWindow() {
        for (int i = 0; i < items.size(); i++) {
            items.get(i).drawable.addView(this);
        }
        super.onAttachedToWindow();
    }

    @Override
    public void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        resetTouchState();
        lastFrameTime = 0L;
        for (int i = 0; i < items.size(); i++) {
            GiftItem item = items.get(i);
            item.drawable.removeView(this);
            item.blob.resetRelease();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent motionEvent) {
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked == 0) {
            resetTouchState();
            GiftItem item = findGiftAt(motionEvent.getX(), motionEvent.getY());
            pressedItem = item;
            if (item == null) {
                return false;
            }
            pointerId = motionEvent.getPointerId(0);
            touchStartX = motionEvent.getX();
            touchStartY2 = motionEvent.getY();
            touchStartY = motionEvent.getY();
            dragOffsetX = touchStartX - pressedItem.x;
            touchStartY = motionEvent.getY() - pressedItem.y;
            pressedItem.press.setPressed(true);
            VelocityTracker tracker = VelocityTracker.obtain();
            velocityTracker = tracker;
            tracker.addMovement(motionEvent);
            getParent().requestDisallowInterceptTouchEvent(true);
            invalidate();
            return true;
        }
        if (pressedItem == null) {
            return false;
        }
        if (!isVisibleToDraw() || collapseProgress > 0.1f || expandProgress < 0.8f) {
            resetTouchState();
            return true;
        }
        velocityTracker.addMovement(motionEvent);
        int pointerIndex = motionEvent.findPointerIndex(pointerId);
        if (actionMasked == 3 || pointerIndex < 0 || (actionMasked == 6 && motionEvent.getPointerId(motionEvent.getActionIndex()) == pointerId)) {
            resetTouchState();
        } else if (actionMasked == 2) {
            float x = motionEvent.getX(pointerIndex);
            float y = motionEvent.getY(pointerIndex);
            if (!dragging && Math.hypot(x - touchStartX, y - touchStartY2) > ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
                dragging = true;
                pressedItem.press.setPressed(false);
            }
            if (dragging) {
                pressedItem.blob.grab((x - centerX) - dragOffsetX, (y - centerY) - touchStartY);
            }
            invalidate();
        } else if (actionMasked == 1) {
            GiftItem item = pressedItem;
            boolean wasDragging = dragging;
            if (wasDragging) {
                velocityTracker.computeCurrentVelocity(1000, AndroidUtilities.dp(1400.0f));
                item.blob.release(velocityTracker.getXVelocity(pointerId), velocityTracker.getYVelocity(pointerId), AndroidUtilities.dp(1400.0f));
            }
            resetTouchState();
            if (!wasDragging) {
                performClick();
                Browser.openUrl(getContext(), "https://t.me/nft/" + item.slug);
            }
            invalidate();
        }
        return true;
    }

    @Override
    public void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        lastFrameTime = 0L;
        if (visibility != 0) {
            resetTouchState();
        } else {
            invalidate();
        }
    }

    @Override
    public void setActionBarActionMode(float progress) {
        this.actionBarProgress = progress;
        super.setActionBarActionMode(progress);
    }

    @Override
    public void setActive(boolean value) {
        super.setActive(value);
        this.active = value;
        lastFrameTime = 0L;
        if (!value) {
            resetTouchState();
        }
        invalidate();
    }

    @Override
    public void setExpandCoords(float y) {
        this.expandCoords = y;
        super.setExpandCoords(y);
    }

    @Override
    public void update() {
        if (CherrygramAppearanceConfig.INSTANCE.getDisablePremiumStatuses() || !MessagesController.getInstance(currentAccount).config.enableGiftsInProfile.get()) {
            resetTouchState();
            for (int i = 0; i < items.size(); i++) {
                items.get(i).drawable.removeView(this);
            }
            items.clear();
            invalidate();
            return;
        }
        int maxGifts = Math.max(0, Math.min(12, MessagesController.getInstance(currentAccount).config.stargiftsPinnedToTopLimit.get()));
        ArrayList<GiftItem> previous = new ArrayList<>(items);
        items.clear();
        long excludeCollectibleId = 0L;
        TLRPC.EmojiStatus emojiStatus = null;
        if (dialogId >= 0) {
            TLRPC.User user = MessagesController.getInstance(currentAccount).getUser(dialogId);
            emojiStatus = user == null ? null : user.emoji_status;
        } else {
            TLRPC.Chat chat = MessagesController.getInstance(currentAccount).getChat(-dialogId);
            emojiStatus = chat == null ? null : chat.emoji_status;
        }
        if (emojiStatus instanceof TLRPC.TL_emojiStatusCollectible) {
            excludeCollectibleId = ((TLRPC.TL_emojiStatusCollectible) emojiStatus).collectible_id;
        }
        StarsController.GiftsList profileGifts = StarsController.getInstance(currentAccount).getProfileGiftsList(dialogId);
        if (profileGifts != null) {
            ArrayList<TL_stars.SavedStarGift> gifts = profileGifts.gifts;
            for (int i = 0; i < gifts.size() && items.size() < maxGifts; i++) {
                TL_stars.SavedStarGift savedGift = gifts.get(i);
                if (!savedGift.unsaved && savedGift.pinned_to_top && savedGift.gift instanceof TL_stars.TL_starGiftUnique) {
                    TL_stars.TL_starGiftUnique uniqueGift = (TL_stars.TL_starGiftUnique) savedGift.gift;
                    GiftItem item = new GiftItem(uniqueGift);
                    long id = item.giftUniqueId;
                    if (id != excludeCollectibleId && findGiftById(items, id) == null) {
                        items.add(item);
                    }
                }
            }
        }
        for (int i = 0; i < items.size(); i++) {
            GiftItem item = items.get(i);
            GiftItem old = findGiftById(previous, item.giftUniqueId);
            if (old != null) {
                item.copyFrom(old);
                item.blob.setup(item.giftUniqueId, i, items.size());
            } else {
                item.blob = new CGGiftOrb(item.giftUniqueId, i, items.size());
                Paint fill = new Paint(1);
                item.fillPaint = fill;
                Shader.TileMode tileMode = Shader.TileMode.CLAMP;
                fill.setShader(new RadialGradient(-0.25f, -0.35f, 1.45f, new int[]{Theme.multAlpha(item.color, 0.45f), Theme.multAlpha(item.color, 0.7f), Theme.multAlpha(item.color, 0.95f)}, new float[]{0.0f, 0.55f, 1.0f}, tileMode));
                Paint glow = new Paint(1);
                item.glowPaint = glow;
                glow.setShader(new RadialGradient(0.0f, 0.0f, 1.45f, new int[]{Theme.multAlpha(item.color, 0.35f), Theme.multAlpha(item.color, 0.12f), Theme.multAlpha(item.color, 0.0f)}, new float[]{0.0f, 0.65f, 1.0f}, tileMode));
                Paint halo = new Paint(1);
                item.haloPaint = halo;
                halo.setShader(new RadialGradient(0.0f, 0.0f, 1.0f, new int[]{Theme.multAlpha(item.color, 0.65f), Theme.multAlpha(item.color, 0.3f), Theme.multAlpha(item.color, 0.0f)}, new float[]{0.0f, 0.48f, 1.0f}, tileMode));
                item.arcGradient = new LinearGradient(0.0f, 0.0f, 1.0f, 0.0f, new int[]{Theme.multAlpha(item.color, 0.0f), Theme.multAlpha(item.color, 0.8f), Theme.multAlpha(Color.rgb(((Color.red(item.color) << 1) + 255) / 3, ((Color.green(item.color) << 1) + 255) / 3, ((Color.blue(item.color) << 1) + 255) / 3), 0.85f), Theme.multAlpha(item.color, 0.0f)}, new float[]{0.0f, 0.35f, 0.65f, 1.0f}, tileMode);
                TLRPC.Document document = item.document;
                if (document != null) {
                    item.drawable = AnimatedEmojiDrawable.make(currentAccount, 0, document);
                } else {
                    item.drawable = AnimatedEmojiDrawable.make(currentAccount, 0, item.documentId);
                }
                CGAnimatedValue animated = new CGAnimatedValue(this, 0L, 320L, (TimeInterpolator) null);
                item.visibility = animated;
                animated.setValue(0.0f);
                if (isAttachedToWindow()) {
                    item.drawable.addView(this);
                }
            }
        }
        for (int i = 0; i < previous.size(); i++) {
            GiftItem item = previous.get(i);
            if (findGiftById(items, item.giftUniqueId) == null) {
                item.drawable.removeView(this);
            }
        }
        if (pressedItem != null) {
            GiftItem item = findGiftById(items, pressedItem.giftUniqueId);
            if (item == null) {
                resetTouchState();
            } else {
                item.press.setPressed(pressedItem.press.isPressed());
                pressedItem = item;
            }
        }
        invalidate();
    }

    private boolean isVisibleToDraw() {
        return active && isShown() && getAlpha() > 0.0f && !items.isEmpty() && collapseProgress < 1.0f && expandProgress > 0.0f && expandCoords > 0.0f;
    }

    public void drawFrontOverlay(Canvas canvas, float scale) {
        if (isVisibleToDraw()) {
            int save = canvas.save();
            canvas.scale(scale, scale, boundsRect.centerX(), boundsRect.centerY());
            drawArcs(canvas);
            canvas.restoreToCount(save);
            drawItems(canvas, true);
        }
    }

    public void applyBeatImpulse(float beat) {
        float musicVisibility = getMusicVisibility();
        if (musicVisibility <= 0.0f || !isFullyVisible()) {
            return;
        }
        float impulse = AndroidUtilities.dp(150.0f) * beat * musicVisibility;
        for (int i = 0; i < items.size(); i++) {
            CGGiftOrb blob = items.get(i).blob;
            if (!blob.held) {
                float hypot = (float) Math.hypot(blob.posX, blob.posY);
                blob.impulse(hypot > 1.0f ? blob.posX / hypot : 0.0f, hypot > 1.0f ? blob.posY / hypot : -1.0f, impulse, beat);
            }
        }
        invalidate();
    }

    private boolean isTouchInCarouselZone(float x, float y) {
        if (isVisibleToDraw() && isFullyVisible() && y <= expandCoords && orbitRadiusX > 0.0f && orbitRadiusY > 0.0f) {
            if (findGiftAt(x, y) != null) {
                return true;
            }
            if (!boundsRect.contains(x, y) && ((float) Math.hypot((x - centerX) / orbitRadiusX, (y - centerY) / orbitRadiusY)) < 2.6f) {
                return true;
            }
        }
        return false;
    }

    private void drawArcs(Canvas canvas) {
        if (collapseProgress > 0.1f || expandProgress < 0.8f) {
            return;
        }
        float scaleX = avatarContainer.getScaleX();
        float width = avatarContainer.getWidth() * scaleX;
        float height = avatarContainer.getHeight() * avatarContainer.getScaleY();
        if (width <= 0.0f || height <= 0.0f) {
            return;
        }
        float cx = width / 2.0f;
        float cy = avatarContainer.getY() + (height / 2.0f);
        boolean hasStories = avatarImage.hasStories;
        float innerRadius = cx - (hasStories ? AndroidUtilities.dpf2(3.5f) * scaleX : 0.0f);
        float outerRadius = (cx - (AndroidUtilities.dpf2(4.0f) * scaleX)) + AndroidUtilities.dpf2(3.775f);
        int save = canvas.save();
        canvas.clipRect(0.0f, 0.0f, getWidth(), expandCoords);
        blobPath.rewind();
        blobPath.addCircle(cx, cy, innerRadius, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(blobPath);
        drawArcSegment(canvas, cx, cy, innerRadius, false);
        canvas.restore();
        if (hasStories) {
            drawArcSegment(canvas, cx, cy, outerRadius, true);
        }
        arcPaint.setShader(null);
        canvas.restoreToCount(save);
    }

    @Override
    public void setBounds(float left, float right, float cy, boolean animated, int maxExpandY) {
        this.topBoundY = maxExpandY + cy;
        super.setBounds(left, right, cy, animated, maxExpandY);
    }

    public boolean isInCarouselZoneOnScreen(float x, float y) {
        getLocationOnScreen(locationOnScreen);
        return isTouchInCarouselZone(x - locationOnScreen[0], y - locationOnScreen[1]);
    }

    private float getTouchAngle(float x, float y) {
        return (float) Math.atan2((y - centerY) / orbitRadiusY, (x - centerX) / orbitRadiusX);
    }

    private GiftItem findGiftAt(float x, float y) {
        if (isVisibleToDraw() && isFullyVisible() && y <= expandCoords) {
            for (int i = sortedItems.size() - 1; i >= 0; i--) {
                GiftItem item = sortedItems.get(i);
                if (item.alpha >= 0.1f && item.bounds.contains(x, y) && ((item.frontProgress >= 0.5f || !boundsRect.contains(x, y)) && Math.hypot(x - item.x, y - item.y) <= item.bounds.width() / 2.0f)) {
                    return item;
                }
            }
        }
        return null;
    }

    public void setMusicReactivity(float level, float presence) {
        if (this.level == level && this.presence == presence) {
            return;
        }
        this.level = level;
        this.presence = presence;
        invalidate();
    }

    public boolean startCarouselTracking(MotionEvent motionEvent) {
        if (!isTouchInCarouselZone(motionEvent.getX(), motionEvent.getY())) {
            return false;
        }
        this.carouselTouchX = motionEvent.getX();
        this.carouselTouchY = motionEvent.getY();
        return true;
    }

    public void carouselDrag(MotionEvent motionEvent) {
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked == 2) {
            float angle = getTouchAngle(motionEvent.getX(), motionEvent.getY());
            float delta = (float) Math.atan2(Math.sin(angle - lastDragAngle), Math.cos(angle - lastDragAngle));
            this.carouselAngle += delta;
            float dt = (motionEvent.getEventTime() - lastDragTime) / 1000.0f;
            if (dt > 0.0f) {
                this.carouselVelocity = AndroidUtilities.lerp(this.carouselVelocity, delta / dt, 0.5f);
            }
            this.lastDragAngle = angle;
            this.lastDragTime = motionEvent.getEventTime();
            invalidate();
            return;
        }
        if (actionMasked == 1 || actionMasked == 3) {
            this.carouselDragging = false;
            if (motionEvent.getEventTime() - lastDragTime > 80) {
                this.carouselVelocity = 0.0f;
            }
            this.carouselVelocity = Math.max(-12.0f, Math.min(12.0f, this.carouselVelocity));
            getParent().requestDisallowInterceptTouchEvent(false);
            invalidate();
        }
    }

    private void drawItems(Canvas canvas, boolean front) {
        canvas.save();
        canvas.clipRect(0.0f, 0.0f, getWidth(), expandCoords);
        int size = sortedItems.size();
        for (int i = 0; i < size; i++) {
            GiftItem item = sortedItems.get(i);
            float alpha = item.frontProgress;
            if (!front) {
                alpha = 1.0f - alpha;
            }
            if (alpha > 0.0f) {
                item.draw(canvas, item.alpha * alpha * (front ? getAlpha() : 1.0f));
            }
        }
        canvas.restore();
    }

    private boolean isFullyVisible() {
        return expandProgress >= 0.8f && collapseProgress <= 0.1f && actionBarProgress <= 0.1f;
    }

    public int getCarouselDirection(MotionEvent motionEvent) {
        float dx = motionEvent.getX() - carouselTouchX;
        float dy = motionEvent.getY() - carouselTouchY;
        if (Math.hypot(dx, dy) < ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
            return 0;
        }
        if (Math.abs(dx) <= Math.abs(dy)) {
            return -1;
        }
        this.carouselDragging = true;
        this.carouselVelocity = 0.0f;
        this.lastDragAngle = getTouchAngle(this.carouselTouchX, this.carouselTouchY);
        this.lastDragTime = motionEvent.getEventTime();
        getParent().requestDisallowInterceptTouchEvent(true);
        return 1;
    }

    private void drawArcSegment(Canvas canvas, float cx, float cy, float radius, boolean story) {
        float fadeDistance = AndroidUtilities.dp(45.0f);
        float alpha = getAlpha() * avatarContainer.getAlpha();
        gradientRect.set(cx - radius, cy - radius, cx + radius, cy + radius);
        int size = sortedItems.size();
        for (int i = 0; i < size; i++) {
            GiftItem item = sortedItems.get(i);
            float dx = item.x - cx;
            double d = dx;
            double d2 = item.y - cy;
            float dist = (((float) Math.hypot(d, d2)) - radius) - ((AndroidUtilities.dp(25.0f) * item.scale) * item.blob.scaleSpring);
            if (dist <= fadeDistance) {
                float fade = 1.0f - (Math.max(0.0f, dist) / fadeDistance);
                float fadeSq = fade * fade;
                float itemAlpha = item.alpha * alpha * fadeSq;
                if (itemAlpha > 0.01f) {
                    float angle = (float) Math.atan2(d2, d);
                    float span = (fadeSq * 8.0f) + 36.0f;
                    float radians = (float) Math.toRadians(span);
                    float degrees = ((float) Math.toDegrees(angle)) - span;
                    double startAngle = angle - radians;
                    float startX = cx + (((float) Math.cos(startAngle)) * radius);
                    float startY = cy + (((float) Math.sin(startAngle)) * radius);
                    double endAngle = angle + radians;
                    float endX = cx + (((float) Math.cos(endAngle)) * radius);
                    float endY = cy + (((float) Math.sin(endAngle)) * radius);
                    float[] values = matrixValues;
                    float diffX = endX - startX;
                    values[0] = diffX;
                    values[1] = startY - endY;
                    values[2] = startX;
                    values[3] = endY - startY;
                    values[4] = diffX;
                    values[5] = startY;
                    gradientMatrix.setValues(values);
                    item.arcGradient.setLocalMatrix(gradientMatrix);
                    arcPaint.setShader(item.arcGradient);
                    if (story) {
                        arcPaint.setStrokeWidth(AndroidUtilities.dpf2(6.0f));
                        arcPaint.setAlpha((int) (76.5f * itemAlpha));
                        float sweep = span * 2.0f;
                        canvas.drawArc(gradientRect, degrees, sweep, false, arcPaint);
                        arcPaint.setStrokeWidth(AndroidUtilities.dpf2(2.5f));
                        arcPaint.setAlpha((int) (229.5f * itemAlpha));
                        canvas.drawArc(gradientRect, degrees, sweep, false, arcPaint);
                        arcPaint.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
                        arcPaint.setAlpha((int) (itemAlpha * 153.0f));
                        canvas.drawArc(gradientRect, degrees, sweep, false, arcPaint);
                    } else {
                        arcPaint.setStrokeWidth(AndroidUtilities.dpf2(4.5f));
                        arcPaint.setAlpha((int) (89.25f * itemAlpha));
                        float sweep = span * 2.0f;
                        canvas.drawArc(gradientRect, degrees, sweep, false, arcPaint);
                        arcPaint.setStrokeWidth(AndroidUtilities.dpf2(2.4f));
                        arcPaint.setAlpha((int) (178.5f * itemAlpha));
                        canvas.drawArc(gradientRect, degrees, sweep, false, arcPaint);
                        arcPaint.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
                        arcPaint.setAlpha((int) (itemAlpha * 127.5f));
                        canvas.drawArc(gradientRect, degrees, sweep, false, arcPaint);
                    }
                }
            }
        }
    }

    public class GiftItem {

        public CGGiftOrb blob;
        public Paint haloPaint;
        public final TLRPC.Document document;
        public final CGPressAnimator press;
        public float frontProgress;
        public CGAnimatedValue visibility;
        public final RectF bounds = new RectF();
        public AnimatedEmojiDrawable drawable;
        public final long documentId;
        public final String slug;
        public float alpha;
        public float scale;
        public float y;
        public final int color;
        public float x;
        public Paint glowPaint;
        public LinearGradient arcGradient;
        public Paint fillPaint;
        public final long giftUniqueId;

        public GiftItem(TL_stars.TL_starGiftUnique uniqueGift) {
            this.press = new CGPressAnimator(CGProfileGiftsView.this);
            this.giftUniqueId = ((TL_stars.StarGift) uniqueGift).id;
            TLRPC.Document document = uniqueGift.getDocument();
            this.document = document;
            this.documentId = document == null ? 0L : document.id;
            TL_stars.starGiftAttributeBackdrop backdrop = findBackdrop(((TL_stars.StarGift) uniqueGift).attributes);
            this.color = backdrop == null ? -7439410 : backdrop.center_color | (-16777216);
            this.slug = ((TL_stars.StarGift) uniqueGift).slug;
        }

        public void draw(Canvas canvas, float alpha) {
            if (alpha <= 0.0f) {
                return;
            }
            float orbRadius = AndroidUtilities.dp(25.0f);
            canvas.save();
            canvas.translate(x, y);
            float scale = this.scale * blob.scaleSpring * press.getScale(0.06f);
            canvas.scale(scale, scale);
            if (CGProfileGiftsView.this.presence > 0.0f) {
                float haloRadius = ((CGProfileGiftsView.this.level * 0.6f) + 1.65f) * orbRadius;
                haloPaint.setAlpha(Math.round(alpha * 255.0f * CGProfileGiftsView.this.getMusicVisibility() * CGProfileGiftsView.this.presence * ((CGProfileGiftsView.this.level * 0.75f) + 0.25f)));
                canvas.save();
                canvas.scale(haloRadius, haloRadius);
                canvas.drawCircle(0.0f, 0.0f, 1.0f, haloPaint);
                canvas.restore();
            }
            canvas.save();
            blob.computeShape(CGProfileGiftsView.this.time);
            canvas.rotate(blob.getRotation(CGProfileGiftsView.this.time));
            float squash = blob.inflate * 0.12f;
            canvas.scale(orbRadius / ((0.65f * squash) + 1.0f), orbRadius * (squash + 1.0f));
            int alphaInt = (int) (255.0f * alpha);
            glowPaint.setAlpha(alphaInt);
            canvas.drawCircle(0.0f, 0.0f, 1.45f, glowPaint);
            float[] shapeX = blob.shapeX;
            float[] shapeY = blob.shapeY;
            blobPath.rewind();
            blobPath.moveTo(shapeX[0], shapeY[0]);
            for (int i = 0; i < 16; i++) {
                int prev = (i + 15) % 16;
                int next = (i + 1) % 16;
                int next2 = (i + 2) % 16;
                float sx = shapeX[i];
                float snx = shapeX[next];
                float cx1 = sx + ((snx - shapeX[prev]) / 6.0f);
                float sy = shapeY[i];
                float sny = shapeY[next];
                blobPath.cubicTo(cx1, sy + ((sny - shapeY[prev]) / 6.0f), snx - ((shapeX[next2] - sx) / 6.0f), sny - ((shapeY[next2] - sy) / 6.0f), snx, sny);
            }
            blobPath.close();
            fillPaint.setAlpha(alphaInt);
            canvas.drawPath(blobPath, fillPaint);
            strokePaint.setAlpha(alphaInt);
            canvas.drawPath(blobPath, strokePaint);
            canvas.save();
            canvas.clipPath(blobPath);
            float time = CGProfileGiftsView.this.time;
            float phaseOffset = (giftUniqueId & 1023) * 0.017f;
            for (int i2 = 0; i2 < 16; i2++) {
                float angle = (i2 * 2.399963f) + phaseOffset;
                float offset = i2 % 2 == 0 ? 0.18f : -0.13f;
                float dist = (((((float) Math.sin((1.7f * angle) + (time * 0.45f))) * 0.5f) + 0.5f) * 0.23f) + 0.62f;
                double d = (offset * time) + angle;
                float px = ((float) Math.cos(d)) * dist;
                float py = ((float) Math.sin(d)) * dist;
                float bright = (((((float) Math.sin((time * 1.9f) + (2.0f * angle))) * 0.5f) + 0.5f) * 0.55f) + 0.45f;
                int kind = i2 % 4;
                float size = (kind == 0 ? 0.043f : 0.026f) * ((0.2f * bright) + 0.8f);
                sparklePaint.setAlpha((int) (45.0f * alpha * bright));
                canvas.drawCircle(px, py, 2.8f * size, sparklePaint);
                sparklePaint.setAlpha((int) (245.0f * alpha * bright));
                canvas.drawCircle(px, py, size, sparklePaint);
                if (kind == 0) {
                    float r = size * 1.9f;
                    canvas.drawLine(px - r, py, px + r, py, sparklePaint);
                    canvas.drawLine(px, py - r, px, py + r, sparklePaint);
                }
            }
            canvas.restore();
            outlinePaint.setAlpha((int) (((CGProfileGiftsView.this.level * 45.0f) + 210.0f) * alpha));
            canvas.drawPath(blobPath, outlinePaint);
            canvas.restore();
            if (drawable != null) {
                canvas.translate(blob.nudgeX, blob.nudgeY);
                canvas.rotate(blob.spin);
                int size = AndroidUtilities.dp(31.0f);
                drawable.setBounds(-size / 2, -size / 2, size / 2, size / 2);
                drawable.setAlpha(alphaInt);
                drawable.draw(canvas);
            }
            canvas.restore();
        }

        public void copyFrom(GiftItem other) {
            fillPaint = other.fillPaint;
            glowPaint = other.glowPaint;
            haloPaint = other.haloPaint;
            arcGradient = other.arcGradient;
            drawable = other.drawable;
            visibility = other.visibility;
            blob = other.blob;
        }
    }

    private static TL_stars.starGiftAttributeBackdrop findBackdrop(ArrayList<TL_stars.StarGiftAttribute> attributes) {
        if (attributes != null) {
            for (int i = 0; i < attributes.size(); i++) {
                TL_stars.StarGiftAttribute attribute = attributes.get(i);
                if (attribute instanceof TL_stars.starGiftAttributeBackdrop) {
                    return (TL_stars.starGiftAttributeBackdrop) attribute;
                }
            }
        }
        return null;
    }
}
