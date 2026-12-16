package uz.unnarsx.cherrygram.profile;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

/** Meerogram: private Cherrygram class, reconstructed for the source build. */
public class CGProfileAvatarEffectsLayout extends FrameLayout {

    public interface MusicCallback {
        void onPlaying(boolean playing);
    }

    public CGProfileAvatarEffectsLayout(Context context) {
        super(context);
    }

    public void setGiftsView(int currentAccount, CGProfileGiftsView giftsView, View avatarGooey, View avatarContainer, View storyView, View topView, MusicCallback callback) {
    }

    public void setStoryRingDim(float dim) {
    }
}
