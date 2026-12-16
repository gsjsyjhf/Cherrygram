/**
 * This is the source code of Cherrygram for Android.
 * Copyright github.com/arsLan4k1390, 2022-2026.
 * Licensed under the GNU GPL v. 3 or later.
 *
 * [Meero restore] حاوية تأثيرات الأفاتار في الملف الشخصي (نبض الموسيقى + طبقات العناوين).
 */
package uz.unnarsx.cherrygram.profile;

import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.util.AttributeSet;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.Components.ProfileGooeyView;
import org.telegram.ui.Stories.ProfileStoriesView;

import java.util.function.Consumer;

public class CGProfileAvatarEffectsLayout extends FrameLayout {

    public CGProfileAvatarEffectsLayout(Context context) {
        super(context);
    }

    public CGProfileAvatarEffectsLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    private ProfileStoriesView storiesView;
    private ProfileActivity.TopView topView;
    private FrameLayout avatarContainer;
    private Consumer<Boolean> onMusicPlaying;
    private CGProfileMusicBeat.BeatListener beatListener;

    public void setGiftsView(int currentAccount, CGProfileGiftsView giftsView, ProfileGooeyView gooeyView, FrameLayout avatarContainer, ProfileStoriesView storiesView, ProfileActivity.TopView topView, Consumer<Boolean> onMusicPlaying) {
        this.avatarContainer = avatarContainer;
        this.storiesView = storiesView;
        this.topView = topView;
        this.onMusicPlaying = onMusicPlaying;

        CGProfileMusicBeat.BeatListener listener = new CGProfileMusicBeat.BeatListener() {
            @Override
            public void onBeat(float intensity) {
                handleBeat(intensity);
            }
        };
        beatListener = listener;
        CGProfileMusicBeat.addListener(listener);
    }

    private void handleBeat(float intensity) {
        if (onMusicPlaying != null) {
            try {
                onMusicPlaying.accept(true);
            } catch (Throwable ignore) {}
        }
        if (avatarContainer != null) {
            float scale = 1f + 0.04f * Math.min(1f, intensity);
            avatarContainer.setScaleX(scale);
            avatarContainer.setScaleY(scale);
            avatarContainer.invalidate();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (beatListener != null) {
            CGProfileMusicBeat.addListener(beatListener);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (beatListener != null) {
            CGProfileMusicBeat.removeListener(beatListener);
        }
        if (avatarContainer != null) {
            avatarContainer.setScaleX(1f);
            avatarContainer.setScaleY(1f);
        }
    }

    // ─── [Meero restore] توابع يستدعيها ProfileActivity ───

    public void applyPatternPulse(Canvas canvas, ProfileActivity.TopView topView) {
    }

    public boolean dispatchGiftTouch(MotionEvent ev) {
        return false;
    }

    public void setStoryRingDim(float dim) {
    }
}
