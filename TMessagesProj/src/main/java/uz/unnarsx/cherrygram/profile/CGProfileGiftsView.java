package uz.unnarsx.cherrygram.profile;

import android.content.Context;
import android.view.View;

import androidx.annotation.NonNull;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.Stars.ProfileGiftsView;

/** Meerogram: private Cherrygram class, reconstructed for the source build. */
public class CGProfileGiftsView extends ProfileGiftsView {

    public CGProfileGiftsView(Context context, int currentAccount, long dialogId, @NonNull View avatarContainer, ProfileActivity.AvatarImageView avatarImage, Theme.ResourcesProvider resourcesProvider) {
        super(context, currentAccount, dialogId, avatarContainer, avatarImage, resourcesProvider);
    }

    public boolean isInCarouselZoneOnScreen(float x, float y) {
        return false;
    }
}
