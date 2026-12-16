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

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LightingColorFilter;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.Utilities;

public abstract class CGProfileAvatarEffectsLayout extends FrameLayout implements CGProfileMusicBeat.Listener, NotificationCenter.NotificationCenterDelegate {

    private static final int[] PLAYER_EVENTS = {NotificationCenter.playerDidStartPlaying};

    private boolean active;
    private float amplitude;
    private final RectF avatarBounds;
    private View avatarContainer;
    private View avatarView;
    private boolean cancellingProfileTouch;
    private int currentAccount;
    private View foregroundAnchor;
    private CGProfileGiftsView giftsView;
    private final Paint haloPaint;
    private float heldPeak;
    private float holdTime;
    private long lastFrameTime;
    private long lastSampleTime;
    private float level;
    private Utilities.Callback<Boolean> onPlayingChanged;
    private View patternView;
    private boolean playing;
    private float presence;
    private final Paint storyDimPaint;
    private float storyRingDim;
    private View storyView;
    private int touchMode;

    public CGProfileAvatarEffectsLayout(Context context) {
        super(context);
        this.touchMode = 0;
        Paint paint = new Paint(1);
        this.haloPaint = paint;
        this.storyDimPaint = new Paint();
        this.avatarBounds = new RectF();
        paint.setShader(new RadialGradient(0.0f, 0.0f, 1.0f, new int[]{1977807103, 1172500735, 383379967, 14281215}, new float[]{0.0f, 0.45f, 0.72f, 1.0f}, Shader.TileMode.CLAMP));
    }

    private void setActiveInternal(boolean value) {
        boolean effective = value && this.giftsView != null;
        if (this.active == effective) {
            return;
        }
        this.active = effective;
        NotificationCenter notificationCenter = NotificationCenter.getInstance(currentAccount);
        for (int event : PLAYER_EVENTS) {
            if (effective) {
                notificationCenter.addObserver(this, event);
            } else {
                notificationCenter.removeObserver(this, event);
            }
        }
        if (!effective) {
            this.amplitude = 0.0f;
            this.presence = 0.0f;
            this.holdTime = 0.0f;
            this.heldPeak = 0.0f;
            this.level = 0.0f;
            this.lastFrameTime = 0L;
            this.lastSampleTime = 0L;
            this.giftsView.setMusicReactivity(0.0f, 0.0f);
        }
        updatePlaying();
        if (effective) {
            this.onPlayingChanged.run(this.playing);
        }
        invalidate();
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        updatePlaying();
        postInvalidateOnAnimation();
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        if (this.giftsView != null) {
            if (this.active) {
                frameUpdate();
            }
            float x = this.avatarView.getX() + this.avatarContainer.getX();
            float y = this.avatarView.getY() + this.avatarContainer.getY();
            float width = this.avatarContainer.getWidth() * this.avatarContainer.getScaleX();
            float height = this.avatarContainer.getHeight() * this.avatarContainer.getScaleY();
            this.avatarBounds.set(x, y, x + width, y + height);
            View storyView = this.storyView;
            this.foregroundAnchor = (storyView == null || indexOfChild(storyView) <= indexOfChild(this.avatarView)) ? this.avatarView : this.storyView;
            float musicVisibility = this.presence * this.giftsView.getMusicVisibility() * this.avatarView.getAlpha() * ((this.level * 0.88f) + 0.12f);
            float halfSize = Math.min(width, height) / 2.0f;
            if (musicVisibility > 0.001f && halfSize > 0.0f) {
                float radius = halfSize * ((this.level * 0.95f) + 1.35f);
                this.haloPaint.setAlpha(Math.round(musicVisibility * 255.0f));
                canvas.save();
                canvas.translate(this.avatarBounds.centerX(), this.avatarBounds.centerY());
                canvas.scale(radius, radius);
                canvas.drawCircle(0.0f, 0.0f, 1.0f, this.haloPaint);
                canvas.restore();
            }
        }
        super.dispatchDraw(canvas);
    }

    @Override
    public boolean drawChild(Canvas canvas, View child, long drawingTime) {
        CGProfileGiftsView giftsView = this.giftsView;
        if (giftsView == null || !(child == this.avatarView || child == this.storyView)) {
            return super.drawChild(canvas, child, drawingTime);
        }
        float musicScale = (this.level * 0.09f * giftsView.getMusicVisibility()) + 1.0f;
        int saved = canvas.save();
        canvas.scale(musicScale, musicScale, this.avatarBounds.centerX(), this.avatarBounds.centerY());
        Canvas drawCanvas;
        if (child != this.storyView || this.storyRingDim <= 0.0f || giftsView.collapseProgress > 0.0f) {
            drawCanvas = canvas;
        } else {
            float pad = AndroidUtilities.dp(12.0f);
            RectF bounds = this.avatarBounds;
            drawCanvas = canvas;
            drawCanvas.saveLayer(bounds.left - pad, bounds.top - pad, bounds.right + pad, bounds.bottom + pad, this.storyDimPaint);
        }
        boolean result = super.drawChild(drawCanvas, child, drawingTime);
        drawCanvas.restoreToCount(saved);
        if (child == this.foregroundAnchor) {
            giftsView.drawFrontOverlay(drawCanvas, musicScale);
        }
        return result;
    }

    @Override
    public void onDetachedFromWindow() {
        this.touchMode = 0;
        super.onDetachedFromWindow();
    }

    @Override
    public void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        setActiveInternal(visibility == 0);
    }

    public void setStoryRingDim(float dim) {
        if (this.storyRingDim == dim) {
            return;
        }
        this.storyRingDim = dim;
        int gray = Math.round((1.0f - dim) * 255.0f);
        this.storyDimPaint.setColorFilter(dim > 0.0f ? new LightingColorFilter(Color.rgb(gray, gray, gray), 0) : null);
        invalidate();
    }

    public void applyPatternPulse(Canvas canvas, View view) {
        if (this.giftsView != null) {
            float level = this.level;
            if (level > 0.0f) {
                float presence = this.presence;
                if (presence > 0.0f) {
                    float scale = (level * 0.08f * presence) + 1.0f;
                    canvas.scale(scale, scale, (getX() + this.avatarBounds.centerX()) - view.getX(), (getY() + this.avatarBounds.centerY()) - view.getY());
                }
            }
        }
    }

    private void cancelProfileTouch(MotionEvent motionEvent) {
        MotionEvent cancelEvent = MotionEvent.obtain(motionEvent);
        cancelEvent.setAction(3);
        this.cancellingProfileTouch = true;
        ((View) getParent()).dispatchTouchEvent(cancelEvent);
        this.cancellingProfileTouch = false;
        cancelEvent.recycle();
    }

    public void setGiftsView(int currentAccount, CGProfileGiftsView giftsView, View avatarView, View avatarContainer, View storyView, View patternView, Utilities.Callback<Boolean> onPlayingChanged) {
        this.currentAccount = currentAccount;
        this.giftsView = giftsView;
        this.avatarView = avatarView;
        this.avatarContainer = avatarContainer;
        this.storyView = storyView;
        this.patternView = patternView;
        this.onPlayingChanged = onPlayingChanged;
        setActiveInternal(isAttachedToWindow() && getWindowVisibility() == 0);
    }

    public boolean dispatchGiftTouch(MotionEvent motionEvent) {
        boolean result;
        if (this.giftsView == null || this.cancellingProfileTouch) {
            return false;
        }
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked != 0 && this.touchMode == 0) {
            return false;
        }
        float offsetX = getScrollX() - getX();
        float offsetY = getScrollY() - getY();
        motionEvent.offsetLocation(offsetX, offsetY);
        if (actionMasked != 0) {
            if (this.touchMode == 1) {
                this.giftsView.onTouchEvent(motionEvent);
                result = true;
            } else {
                if (this.touchMode == 2 && actionMasked == 2) {
                    int direction = this.giftsView.getCarouselDirection(motionEvent);
                    if (direction > 0) {
                        this.touchMode = 3;
                        motionEvent.offsetLocation(-offsetX, -offsetY);
                        cancelProfileTouch(motionEvent);
                        motionEvent.offsetLocation(offsetX, offsetY);
                    } else if (direction < 0) {
                        this.touchMode = 0;
                    }
                }
                if (this.touchMode == 3) {
                    this.giftsView.carouselDrag(motionEvent);
                }
                result = false;
            }
        } else if (this.giftsView.onTouchEvent(motionEvent)) {
            this.touchMode = 1;
            result = true;
        } else {
            this.touchMode = this.giftsView.startCarouselTracking(motionEvent) ? 2 : 0;
            result = false;
        }
        if (actionMasked == 1 || actionMasked == 3) {
            this.touchMode = 0;
        }
        motionEvent.offsetLocation(-offsetX, -offsetY);
        return result;
    }

    private void updatePlaying() {
        MediaController mediaController = MediaController.getInstance();
        MessageObject playingMessage = mediaController.getPlayingMessageObject();
        boolean isPlaying = this.active && playingMessage != null && playingMessage.currentAccount == this.currentAccount && playingMessage.isMusic() && !mediaController.isMessagePaused() && !mediaController.isStreamingCurrentAudio();
        if (this.playing != isPlaying) {
            this.playing = isPlaying;
            if (isPlaying) {
                CGProfileMusicBeat.addListener(this);
            } else {
                CGProfileMusicBeat.removeListener(this);
                this.amplitude = 0.0f;
                this.lastSampleTime = 0L;
            }
            if (this.active) {
                this.onPlayingChanged.run(isPlaying);
            }
        }
    }

    private void frameUpdate() {
        updatePlaying();
        long uptime = SystemClock.uptimeMillis();
        float dt = this.lastFrameTime == 0 ? 0.016666668f : Math.min((uptime - this.lastFrameTime) / 1000.0f, 0.05f);
        this.lastFrameTime = uptime;
        boolean playing = this.playing;
        float presenceTarget = playing ? 1.0f : 0.0f;
        float presence = this.presence;
        float exp = -dt;
        float newPresence = presence + ((presenceTarget - presence) * (1.0f - ((float) Math.exp(exp / (playing ? 0.22f : 0.28f)))));
        this.presence = newPresence;
        if (Math.abs(presenceTarget - newPresence) < 0.001f) {
            this.presence = presenceTarget;
        }
        playing = this.playing;
        float amplitudeValue = (!playing || uptime - this.lastSampleTime >= 350) ? 0.0f : this.amplitude;
        if (!playing) {
            this.holdTime = 0.0f;
            this.heldPeak = 0.0f;
        } else if (amplitudeValue > this.heldPeak) {
            this.heldPeak = amplitudeValue;
            this.holdTime = 0.07f;
        } else {
            float hold = Math.max(0.0f, this.holdTime - dt);
            this.holdTime = hold;
            if (hold == 0.0f) {
                this.heldPeak = amplitudeValue;
            }
        }
        float level = this.level;
        float peak = this.heldPeak;
        float newLevel = ((peak - level) * (1.0f - ((float) Math.exp(exp / (peak > level ? 0.045f : 0.2f))))) + level;
        this.level = newLevel;
        if (this.heldPeak == 0.0f && newLevel < 0.001f) {
            this.level = 0.0f;
            newLevel = 0.0f;
        }
        if (newLevel != level) {
            this.patternView.invalidate();
        }
        this.giftsView.setMusicReactivity(this.level, this.presence);
        if (this.presence != presenceTarget || this.level > 0.0f || this.playing) {
            postInvalidateOnAnimation();
        }
    }

    @Override
    public void onBeat(float beat) {
        if (this.playing) {
            if (beat > this.amplitude + 0.25f) {
                this.giftsView.applyBeatImpulse(beat);
            }
            this.amplitude = beat;
            this.lastSampleTime = SystemClock.uptimeMillis();
            postInvalidateOnAnimation();
        }
    }

    public void applyPatternPulse(android.graphics.Canvas canvas, org.telegram.ui.ProfileActivity.TopView topView) {
    }

    public boolean dispatchGiftTouch(android.view.MotionEvent event) {
        return false;
    }
}
