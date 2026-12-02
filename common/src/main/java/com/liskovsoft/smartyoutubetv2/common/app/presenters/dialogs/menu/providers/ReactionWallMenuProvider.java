package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers;

import android.content.Context;
import android.content.Intent;

import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.VideoMenuPresenter.VideoMenuCallback;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;

/** Opens the reaction wall only for the video that is currently the master source. */
public final class ReactionWallMenuProvider extends ContextMenuProvider {
    private static final String ACTIVITY =
            "com.liskovsoft.smartyoutubetv2.tv.ui.wall.ReactionWallActivity";

    public ReactionWallMenuProvider(Context context, int idx) {
        super(context, idx);
    }

    @Override
    public int getTitleResId() {
        return R.string.reaction_wall;
    }

    @Override
    public void onClicked(Video item, VideoMenuCallback callback) {
        Context context = getContext();
        if (context == null || item == null || item.videoId == null) return;

        Intent intent = new Intent();
        intent.setClassName(context, ACTIVITY);
        intent.putExtra("reaction_wall_video_id", item.videoId);
        intent.putExtra("reaction_wall_video_title", item.title == null ? "" : item.title);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        context.startActivity(intent);
    }

    @Override
    public boolean isEnabled(Video item) {
        Context context = getContext();
        if (context == null || item == null || item.videoId == null) return false;
        Intent intent = new Intent();
        intent.setClassName(context, ACTIVITY);
        if (intent.resolveActivity(context.getPackageManager()) == null) return false;
        PlaybackView master = PlaybackPresenter.getCurrentPlayerView();
        return master != null && master.containsMedia() && master.getVideo() != null
                && item.videoId.equals(master.getVideo().videoId);
    }

    @Override
    public int getMenuType() {
        return MENU_TYPE_VIDEO;
    }
}
