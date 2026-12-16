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
// release build. Press bounce helper used by the profile gifts view.

package uz.unnarsx.cherrygram.profile;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import org.telegram.ui.Components.CubicBezierInterpolator;

public class CGPressAnimator {

    private Runnable additionalInvalidate;
    private ValueAnimator animator;
    private float bounceScale = 1.0f;
    private final float durationPressMultiplier;
    private final float durationReleaseMultiplier;
    private boolean isPressed;
    private final float overshoot;
    private float pressedT;
    private long releaseDelay = 0L;
    public View view;

    public CGPressAnimator(View view) {
        this(view, 1.0f, 1.0f, 5.0f);
    }

    public CGPressAnimator(View view, float pressMultiplier, float releaseMultiplier, float overshoot) {
        this.view = view;
        this.durationPressMultiplier = pressMultiplier;
        this.durationReleaseMultiplier = releaseMultiplier;
        this.overshoot = overshoot;
    }

    public CGPressAnimator setReleaseDelay(long delay) {
        this.releaseDelay = delay;
        return this;
    }

    public boolean isPressed() {
        return this.isPressed;
    }

    public void setPressed(boolean pressed) {
        if (this.isPressed != pressed) {
            this.isPressed = pressed;
            ValueAnimator previous = this.animator;
            this.animator = null;
            if (previous != null) {
                previous.cancel();
            }
            ValueAnimator animator = ValueAnimator.ofFloat(this.pressedT, pressed ? 1.0f : 0.0f);
            this.animator = animator;
            animator.addUpdateListener(animation -> {
                this.pressedT = (Float) animation.getAnimatedValue();
                invalidateView();
            });
            animator.addListener(new AnimatorListenerAdapter() {
                private final CGPressAnimator outer = CGPressAnimator.this;
                private final boolean endPressed = pressed;

                @Override
                public void onAnimationEnd(Animator animation) {
                    if (animation == outer.animator) {
                        outer.animator = null;
                        outer.pressedT = endPressed ? 1.0f : 0.0f;
                        outer.invalidateView();
                    }
                }
            });
            if (this.isPressed) {
                animator.setInterpolator(CubicBezierInterpolator.DEFAULT);
                animator.setDuration((long) (this.durationPressMultiplier * 60.0f));
                animator.setStartDelay(0L);
            } else {
                animator.setInterpolator(new OvershootInterpolator(this.overshoot));
                animator.setDuration((long) (this.durationReleaseMultiplier * 350.0f));
                animator.setStartDelay(this.releaseDelay);
            }
            animator.start();
        }
    }

    public void setView(View view) {
        this.view = view;
    }

    public void setAdditionalInvalidate(Runnable runnable) {
        this.additionalInvalidate = runnable;
    }

    public float getScale(float progress) {
        return ((1.0f - progress) + (progress * (1.0f - this.pressedT))) * this.bounceScale;
    }

    public void invalidateView() {
        if (view != null) {
            view.invalidate();
        }
        if (additionalInvalidate != null) {
            additionalInvalidate.run();
        }
    }

    public View getView() {
        return view;
    }
}
