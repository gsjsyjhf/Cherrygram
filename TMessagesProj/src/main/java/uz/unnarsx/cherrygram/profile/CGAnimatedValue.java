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
// release build. Animated value helper used by the profile gifts view.

package uz.unnarsx.cherrygram.profile;

import android.animation.TimeInterpolator;
import android.os.SystemClock;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;

public class CGAnimatedValue {

    private boolean firstSet;
    private Runnable invalidate;
    private View parent;
    private float startValue;
    private float targetValue;
    private boolean transition;
    private long transitionDelay;
    private long transitionDuration = 200L;
    private TimeInterpolator transitionInterpolator;
    private long transitionStart;
    private float value;

    public CGAnimatedValue(View parent, long delay, long duration, TimeInterpolator interpolator) {
        this.parent = parent;
        this.transitionDelay = delay;
        this.transitionDuration = duration;
        this.transitionInterpolator = interpolator;
        this.firstSet = true;
    }

    public CGAnimatedValue(View parent, long duration, TimeInterpolator interpolator) {
        this.parent = parent;
        this.transitionDuration = duration;
        this.transitionInterpolator = interpolator;
        this.firstSet = true;
    }

    public float set(float value, boolean instant) {
        if (instant || transitionDuration <= 0 || firstSet) {
            this.targetValue = value;
            this.value = value;
            this.transition = false;
            this.firstSet = false;
        } else if (Math.abs(this.targetValue - value) > 1.0E-4f) {
            this.transition = true;
            this.targetValue = value;
            this.startValue = this.value;
            this.transitionStart = SystemClock.elapsedRealtime();
        }
        return getValue();
    }

    public float setInstant(boolean flag) {
        return set(flag ? 1.0f : 0.0f, true);
    }

    public float setAnimated(boolean flag) {
        return set(flag ? 1.0f : 0.0f, false);
    }

    public float setAnimated(float value) {
        return set(value, false);
    }

    public void setValue(float value) {
        set(value, true);
    }

    public float getValue() {
        if (transition) {
            long elapsed = SystemClock.elapsedRealtime();
            float progress = clamp(((elapsed - transitionStart) - transitionDelay) / (float) transitionDuration, 0.0f, 1.0f);
            if (elapsed - transitionStart >= transitionDelay) {
                TimeInterpolator interpolator = this.transitionInterpolator;
                if (interpolator == null) {
                    this.value = AndroidUtilities.lerp(startValue, targetValue, progress);
                } else {
                    this.value = AndroidUtilities.lerp(startValue, targetValue, interpolator.getInterpolation(progress));
                }
            }
            if (progress >= 1.0f) {
                this.transition = false;
            } else {
                if (parent != null) {
                    parent.invalidate();
                }
                if (invalidate != null) {
                    invalidate.run();
                }
            }
        }
        return value;
    }

    public float getTarget() {
        return targetValue;
    }

    public boolean isTransitioning() {
        return transition;
    }

    public void setView(View view) {
        this.parent = view;
    }

    public void setInvalidateRunnable(Runnable runnable) {
        this.invalidate = runnable;
    }

    public void setDuration(long duration) {
        this.transitionDuration = duration;
    }

    public void setDelay(long delay) {
        this.transitionDelay = delay;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
