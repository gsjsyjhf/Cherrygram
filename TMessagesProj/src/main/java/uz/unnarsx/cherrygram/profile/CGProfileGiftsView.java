/**
 * This is the source code of Cherrygram for Android.
 * Copyright github.com/arsLan4k1390, 2022-2026.
 * Licensed under the GNU GPL v. 3 or later.
 *
 * [Meero restore] عرض الهدايا بأسلوب Cherrygram في الملف الشخصي — يرث عرض الهدايا الرسمي.
 */
package uz.unnarsx.cherrygram.profile;

import android.content.Context;

import org.telegram.messenger.UserConfig;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.Stars.ProfileGiftsView;

public class CGProfileGiftsView extends ProfileGiftsView {

    public CGProfileGiftsView(Context context, int currentAccount, long dialogId, android.view.View avatarContainer, ProfileActivity.AvatarImageView avatarImage, org.telegram.ui.ActionBar.Theme.ResourcesProvider resourcesProvider) {
        super(context, currentAccount, dialogId, avatarContainer, avatarImage, resourcesProvider);
    }

    public boolean isInCarouselZoneOnScreen(float x, float y) {
        return false;
    }
}
